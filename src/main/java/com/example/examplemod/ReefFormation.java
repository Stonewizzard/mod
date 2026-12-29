package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/**
 * A reef grows from its bed, with branches and chimneys made of the very same cells that block
 * the player's tool. Geometry is fixed for a format version and shared between identical sizes.
 * Group zero is ordinary stone. The other groups are individual, detachable mineral formations.
 */
final class ReefFormation {
  static final List<GeodeShell> LAYERS =
      List.of(GeodeShell.CORAL, GeodeShell.SALT, GeodeShell.DRIPSTONE);
  private static final int SALT = 6, TOOTH = 7, CAP = 11, COLLAR = 15, END = 19;
  private static final ReefFormation[] REEFS = {
    new ReefFormation(1), new ReefFormation(2), new ReefFormation(3)
  };

  static ReefFormation size(int span) {
    return REEFS[span - 1];
  }

  final StudyGrid grid;
  final BitSet rock = new BitSet();
  private final int span;
  private final byte[] group;
  private final int[] tint;
  private final BitSet[] parts = new BitSet[END];
  private final BitSet keys = new BitSet();

  private ReefFormation(int span) {
    this.span = span;
    grid = new StudyGrid(span * SIZE, span * SIZE);
    group = new byte[grid.limit()];
    tint = new int[grid.limit()];
    for (int j = 1; j < END; j++) parts[j] = new BitSet();
    bed();
    for (int j = 0; j < 4; j++)
      chimney(j, (j % 2 == 0 ? 4 : 12) * span, (j < 2 ? 4 : 12) * span);
    salt();
    // Different sight lines at each size. Leave the center open from the north.
    fan(1, 3.3, 7, -1, .15, 14.7, .90);
    fan(2, 12.1, 8.8, 1, -.25, 15.9, 1.02);
    fan(3, 7.8, 12.6, -.52, .54, 13.5, .72);
    if (span > 1) fan(4, 11.6, 2.4, .6, -.4, 11.2, .64);
    if (span == 3) fan(5, 3.8, 3.1, -.42, -.5, 12.5, .68);
    for (int j = 1; j < END; j++)
      if (!parts[j].isEmpty() && !keys.intersects(parts[j]))
        throw new IllegalStateException("Missing reef target " + j);
  }

  // A compact broken bowl, a shelf raised at one side, then a deep two-lobed ravine.
  private void bed() {
    int w = grid.width();
    for (int x = 0; x < w; x++)
      for (int z = 0; z < w; z++) {
        double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
        double a = Math.abs(u), b = Math.abs(v);
        double r = Math.max(Math.max(a, b), (a + b) * .69);
        double ledge = span == 2 ? (u + v * .32) * .29 : 0;
        double split = span == 3 ? Math.max(0, 1 - Math.abs(u + v * .21) / 2.9) : 0;
        double lip = (r > 5.5 && (b < 3.5 || v > 0) ? 1.2 : 0)
            + (v > 2 ? .8 : 0) + ((x / 3 + z / 4) % 3) * .28;
        int top = (int) (span * (6.6 + lip + ledge - 4.7 * split));
        for (int y = 0; y < top; y++) {
          double rise = (y + .5) / span;
          double edge = 8.2 - Math.max(0, 1.6 - rise) * .74 - Math.max(0, rise - 5.8) * .42;
          if (r > edge) continue;
          int j = grid.at(x, y, z);
          rock.set(j);
          int plane = (x / (2 * span) + 5 * (z / (2 * span)) + y / (3 * span)) % 5;
          boolean rim = y >= top - 1 || r > edge - .5 && rise > 4.4;
          boolean seam = Math.abs(rise - 3.6 - (u > 1 ? .6 : -.15) - (v < -5 ? .6 : 0)) < .48;
          tint[j] = seam && plane != 0 ? (plane < 3 ? 0x7b629f : 0x54427a)
              : rim ? (plane < 2 ? 0x9a89c5 : plane == 2 ? 0x65548d : 0x4e4779)
              : rise < 1.4 ? 0x28213f : switch (plane) {
                case 0 -> 0x453963;
                case 1, 2 -> 0x302b53;
                default -> 0x39375b;
              };
        }
      }
  }

  private int surface(int x, int z) {
    for (int y = grid.height() - 1; y >= 0; y--) {
      int i = grid.at(x, y, z);
      if (i >= 0 && rock.get(i)) return y + 1;
    }
    return 0;
  }

  private void put(int x, int y, int z, int part, boolean key, int color) {
    int i = grid.at(x, y, z);
    if (i < 0 || rock.get(i) && group[i] != part) return;
    rock.set(i);
    group[i] = (byte) part;
    parts[part].set(i);
    if (key) keys.set(i);
    tint[i] = color;
  }

  private void chimney(int q, int x0, int z0) {
    int floor = surface(x0, z0);
    int radius = span + 1;
    for (int x = x0 - radius; x < x0 + radius; x++)
      for (int z = z0 - radius; z < z0 + radius; z++) {
        double r = Math.abs(x + .5 - x0) + Math.abs(z + .5 - z0);
        if (r > radius) continue;
        int y = surface(x, z);
        int base = Math.max(y, floor) + span;
        for (; y < base; y++)
          put(x, y, z, COLLAR + q, true, (x + z) % 3 == 0 ? 0xaaa8c7 : 0xf4e5d6);
        put(x, y++, z, CAP + q, true, r < radius ? 0xffb34d : 0xf0634d);
        put(x, y, z, TOOTH + q, r <= span, r <= span ? 0xffdd98 : 0x553755);
        if (r <= span)
          put(x, y + 1, z, TOOTH + q, true, (x + z) % 2 == 0 ? 0xe09666 : 0xffc381);
      }
  }

  private void salt() {
    int cx = 8 * span, cz = 6 * span;
    int top = 10 * span;
    for (int x = cx - 2 * span; x < cx + 2 * span; x++)
      for (int z = cz - 2 * span; z < cz + 2 * span; z++) {
        double a = (x + .5 - cx) / span, b = (z + .5 - cz) / span;
        double r = Math.max(Math.max(Math.abs(a), Math.abs(b)), (Math.abs(a) + Math.abs(b)) * .73);
        if (r > 1.9) continue;
        int ceiling = top - (int) (Math.max(0, r - .8) * 1.5 * span);
        for (int y = surface(x, z); y < ceiling; y++) {
          boolean glint = y == ceiling - 1 && a < .3 && b <= .3;
          put(x, y, z, SALT, true, glint ? 0xd8fff1 : y >= ceiling - span ? 0x61ffda
              : a < 0 ? 0x18c9ab : 0x097976);
        }
      }
  }

  /** Branches are tapered strokes in three dimensions. The fourth coordinate is the radius. */
  private void fan(int part, double x, double z, double dx, double dz, double top, double thickness) {
    double[] foot = {x, 5, z, 1.4 * thickness};
    double[] joint = {x + dx * .35, top - 4.6, z + dz, 1.24 * thickness};
    double[] elbow = {x + dx * 1.25, top - 2.7, z + dz * 2.0, 1.12 * thickness};
    branch(part, foot, joint, false);
    branch(part, joint, elbow, false);
    branch(part, elbow, new double[] {x + dx * 1.05, top - .45, z + dz * 2.0, .73 * thickness}, true);
    double[] fork = {x - dx * 1.95, top - 3.5, z + dz - 1.1, .92 * thickness};
    branch(part, joint, fork, false);
    branch(part, fork, new double[] {x - dx * 2.2, top - 1.9, z + dz - .7, .66 * thickness}, true);
    double[] outer = {x + dx * 2.65, top - 3.5, z - dz * 3, .91 * thickness};
    branch(part, joint, outer, false);
    branch(part, outer, new double[] {x + dx * 2.8, top - 2.3, z - dz * 3, .55 * thickness}, true);
  }

  private void branch(int part, double[] a, double[] b, boolean tip) {
    double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
    int steps = (int) Math.ceil(4 * span * Math.sqrt(dx * dx + dy * dy + dz * dz));
    for (int k = 0; k <= steps; k++) {
      double t = (double) k / steps;
      double cx = (a[0] + t * dx) * span, cy = (a[1] + t * dy) * span, cz = (a[2] + t * dz) * span;
      double radius = Math.max(.88, (a[3] + t * (b[3] - a[3])) * span);
      for (int x = (int) (cx - radius); x <= cx + radius; x++)
        for (int z = (int) (cz - radius); z <= cz + radius; z++)
          for (int y = (int) (cy - radius); y <= cy + radius; y++) {
            double u = x + .5 - cx, v = y + .5 - cy, w = z + .5 - cz;
            if (u * u + v * v + w * w > radius * radius) continue;
            boolean ripe = tip && t > .72;
            boolean lit = u + w < -.26 * radius;
            int color = ripe ? (lit || v > 0 ? 0xffd899 : 0xff955f)
                : tip ? (lit ? 0xff806c : 0xf95162)
                : y < 8 * span ? (lit ? 0xca3556 : 0x7e254d)
                : lit ? 0xff5264 : u + w > .4 * radius ? 0x991d46 : 0xde294f;
            put(x, y, z, part, ripe, color);
          }
    }
  }

  int color(int i) {
    return tint[i];
  }

  int group(int i) {
    return group[i];
  }

  int stage(BitSet removed) {
    for (int j = 1; j < END; j++) {
      int first = parts[j].nextSetBit(0);
      if (first >= 0 && !removed.get(first))
        return j < SALT ? 1 : j < TOOTH ? SALT : j < CAP ? TOOTH : CAP;
    }
    return 0;
  }

  boolean valid(BitSet removed) {
    for (int j = 1; j < END; j++) {
      if (!parts[j].intersects(removed)) continue;
      var remaining = (BitSet) parts[j].clone();
      remaining.andNot(removed);
      if (!remaining.isEmpty()) return false;
    }
    return true;
  }

  GeodeShell shell(int stage) {
    return switch (stage) {
      case 1 -> GeodeShell.CORAL;
      case SALT -> GeodeShell.SALT;
      case TOOTH -> GeodeShell.DRIPSTONE;
      case CAP -> GeodeShell.BASALT;
      default -> null;
    };
  }

  String hint(int stage) {
    return switch (stage) {
      case 1 -> "Brush the peach tips • Follow the current up each coral fan";
      case SALT -> "Brush the white glint on the turquoise salt crystal";
      case TOOTH -> "Hammer the four amber teeth above the vents";
      case CAP -> "Drill each orange vent from above • Hammer the silver ring beneath it";
      default -> "Drill into the reef • Brush the sand around each find";
    };
  }

  boolean brushTarget(int stage, int i) {
    int j = group[i];
    return keys.get(i) && (stage == 1 && j < SALT || stage == SALT && j == SALT);
  }

  Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
    int j = group[i];
    boolean release = switch (tool) {
      case BRUSH -> brushTarget(stage, i);
      case HAMMER -> keys.get(i) && (stage == TOOTH && j >= TOOTH && j < CAP
          || stage == CAP && j >= COLLAR && removed.get(parts[j - 4].nextSetBit(0)));
      case DRILL -> stage == CAP && j >= CAP && j < COLLAR && face == Direction.UP;
      default -> false;
    };
    return new Stroke(release ? (BitSet) parts[j].clone() : new BitSet(), 0);
  }
}
