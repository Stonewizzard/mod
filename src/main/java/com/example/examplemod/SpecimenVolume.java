package com.example.examplemod;

import java.util.BitSet;
import net.minecraft.core.Direction;

/**
 * One Minecraft texture pixel is one cell on each axis. The layout is fixed for this sample, so
 * saving the removed cells (at most 512 bytes) is enough to restore every cut.
 */
public final class SpecimenVolume {
  public enum Material {
    AIR,
    ROCK,
    DUST,
    BRONZE,
    GOLD,
    CRYSTAL;

    public boolean relic() {
      return this == BRONZE || this == GOLD || this == CRYSTAL;
    }
  }

  public enum Tool {
    NONE,
    DRILL,
    BRUSH,
    HAMMER,
    LENS;

    public static Tool of(int role) {
      return switch (role) {
        case 1 -> DRILL;
        case 2 -> BRUSH;
        case 3 -> HAMMER;
        case 4 -> LENS;
        default -> NONE;
      };
    }
  }

  public static final int SIZE = 16, CELLS = SIZE * SIZE * SIZE;
  public static final int OUTSIDE = -1;
  private static final Direction[] SIDES = Direction.values();
  private static final Material[] LAYOUT = new Material[CELLS];
  private static final BitSet COVER = new BitSet(CELLS);

  public static int cell(int x, int y, int z) {
    if (x < 0 || x >= SIZE || y < 0 || y >= SIZE || z < 0 || z >= SIZE) return OUTSIDE;
    return x | y << 4 | z << 8;
  }

  public static int x(int i) {
    return i & 15;
  }

  public static int y(int i) {
    return i >> 4 & 15;
  }

  public static int z(int i) {
    return i >> 8 & 15;
  }

  public static int step(int i, Direction d) {
    return i == OUTSIDE
        ? OUTSIDE
        : cell(x(i) + d.getStepX(), y(i) + d.getStepY(), z(i) + d.getStepZ());
  }

  static {
    for (int i = 0; i < CELLS; i++) LAYOUT[i] = sample(x(i), y(i), z(i));
    for (int i = 0; i < CELLS; i++)
      if (LAYOUT[i] == Material.ROCK) {
        COVER.set(i);
        for (var d : SIDES) {
          int neighbor = step(i, d);
          if (neighbor != OUTSIDE && LAYOUT[neighbor].relic()) {
            LAYOUT[i] = Material.DUST;
            break;
          }
        }
      }
  }

  // A freestanding resonant core in a stepped socket. Keep the foot on the ground, including
  // when the last grain is brushed away. Horizontal slices can be cleared without digging below.
  private static Material sample(int x, int y, int z) {
    int a = Math.max(7 - x, x - 8), b = Math.max(7 - z, z - 8);
    int r = Math.max(a, b), diagonal = a + b;
    if (y <= 1 && r <= 4 && diagonal <= 6) return y == 0 ? Material.BRONZE : Material.GOLD;
    if (y == 2 && r <= 3 && diagonal <= 5) return Material.BRONZE;
    if (y >= 3 && y <= 12) {
      int radius =
          switch (y) {
            case 3, 10 -> 2;
            case 11 -> 1;
            case 12 -> 0;
            default -> 3;
          };
      if (r <= radius && diagonal <= radius + radius / 2) {
        if (y == 3 || y == 4 + Math.min(a, b)) return Material.GOLD;
        if (y < 4 + Math.min(a, b)) return Material.BRONZE;
        return Material.CRYSTAL;
      }
    }
    int bevel = Math.max(0, y - 13) + (y == 0 ? 1 : 0);
    if (r > 7 - bevel || diagonal > 12 - bevel * 2) return Material.AIR;
    return Material.ROCK;
  }

  private final BitSet removed;
  private final int damage;
  private final boolean hardened;

  public SpecimenVolume() {
    this(new byte[0], 0, false);
  }

  public SpecimenVolume(byte[] cuts, int damage, boolean hardened) {
    this.removed = cuts.length <= CELLS / 8 ? BitSet.valueOf(cuts) : new BitSet();
    removed.and(COVER);
    this.damage = Math.clamp(damage, 0, 100);
    this.hardened = hardened;
  }

  public byte[] cuts() {
    return removed.toByteArray();
  }

  public int condition() {
    return 100 - damage;
  }

  public int cleared() {
    return removed.cardinality();
  }

  public int percent() {
    return 100 * cleared() / COVER.cardinality();
  }

  public int remaining() {
    return COVER.cardinality() - cleared();
  }

  public boolean finishing() {
    return !complete() && percent() >= 95;
  }

  public boolean complete() {
    return remaining() == 0;
  }

  public boolean hardened() {
    return hardened;
  }

  public Material material(int i) {
    return i < 0 || i >= CELLS || removed.get(i) ? Material.AIR : LAYOUT[i];
  }

  public boolean exposed(int i, Direction face) {
    return material(i) != Material.AIR && material(step(i, face)) == Material.AIR;
  }

  /** Depth in pixels from the picked surface to the first inclusion along this face normal. */
  public int depth(int i, Direction face) {
    for (int n = 0; i != OUTSIDE; n++, i = step(i, face.getOpposite()))
      if (material(i).relic()) return n;
    return -1;
  }

  /** A preview and a server stroke use the same calculation, always against the current volume. */
  public record Stroke(BitSet cells, int damage) {
    public boolean changes() {
      return !cells.isEmpty();
    }
  }

  public Stroke preview(int hit, Direction face, Tool tool) {
    var cuts = new BitSet(CELLS);
    if (hardened || !exposed(hit, face)) return new Stroke(cuts, 0);
    var at = material(hit);
    boolean drill = tool == Tool.DRILL;
    boolean risk = false;
    if ((drill || tool == Tool.HAMMER) && at == Material.ROCK) {
      // The bit bores a narrow square. The hammer spreads over the face, transmitting
      // shock to nearby exposed sand or relic, but never through intact cover.
      int radius = drill ? 1 : 4;
      for (int u = -radius; u <= radius; u++)
        for (int v = -radius; v <= radius; v++) {
          int d = u * u + v * v;
          if (d > 20) continue;
          int i =
              switch (face.getAxis()) {
                case X -> cell(x(hit), y(hit) + u, z(hit) + v);
                case Y -> cell(x(hit) + u, y(hit), z(hit) + v);
                case Z -> cell(x(hit) + u, y(hit) + v, z(hit));
              };
          if (i == OUTSIDE) continue;
          int reach = drill ? 2 : d <= 5 ? 4 : d <= 13 ? 3 : 2;
          // Account for the uneven silhouette left by earlier strokes.
          if (u != 0 || v != 0) while (step(i, face) != OUTSIDE) i = step(i, face);
          while (i != OUTSIDE && material(i) == Material.AIR) i = step(i, face.getOpposite());
          if (i == OUTSIDE) continue;
          int gap =
              (x(hit) - x(i)) * face.getStepX()
                  + (y(hit) - y(i)) * face.getStepY()
                  + (z(hit) - z(i)) * face.getStepZ();
          if (Math.abs(gap) > reach) continue;
          if (!drill && d <= 9 && Math.abs(gap) <= 2 && material(i) != Material.ROCK) risk = true;
          int depth = drill ? 10 : reach;
          for (int n = 0;
              n < depth && material(i) == Material.ROCK;
              n++, i = step(i, face.getOpposite())) cuts.set(i);
        }
    } else if ((tool == Tool.BRUSH && (at == Material.DUST || at.relic()))
        || (tool == Tool.HAMMER && at == Material.DUST)) {
      // Follow exposed grains around a curved edge. Never sweep through solid stone.
      risk = tool == Tool.HAMMER;
      int radius = tool == Tool.BRUSH ? 4 : 1;
      for (int dx = -radius; dx <= radius; dx++)
        for (int dy = -radius; dy <= radius; dy++)
          for (int dz = -radius; dz <= radius; dz++) {
            if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
            int i = cell(x(hit) + dx, y(hit) + dy, z(hit) + dz);
            if (material(i) != Material.DUST) continue;
            // Limit the sweep to the picked side. The tip is only two pixels wide, so a
            // distance check alone would also brush the hidden back of the crystal.
            if (i == hit || visibleFrom(i, face)) cuts.set(i);
          }
    }
    return new Stroke(cuts, risk && !cuts.isEmpty() ? 4 : 0);
  }

  public boolean visibleFrom(int i, Direction face) {
    if (!exposed(i, face)) return false;
    for (int j = step(i, face); j != OUTSIDE; j = step(j, face))
      if (material(j) != Material.AIR) return false;
    return true;
  }

  public SpecimenVolume work(int hit, Direction face, Tool tool) {
    var stroke = preview(hit, face, tool);
    if (!stroke.changes()) return this;
    var next = (BitSet) removed.clone();
    next.or(stroke.cells());
    return new SpecimenVolume(next.toByteArray(), damage + stroke.damage(), false);
  }
}
