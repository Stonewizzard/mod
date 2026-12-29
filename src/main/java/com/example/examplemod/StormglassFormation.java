package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/** A forked fulgurite grown vertically from one windward dune. */
final class StormglassFormation extends PhysicalFormation {
  static final StormglassFormation TALL = new StormglassFormation();
  private final BitSet drift = new BitSet();

  private StormglassFormation() {
    super("stormglass", 1, 2, 2, Deposit.DESERT, List.of(GeodeShell.FULGURITE));
    sand();
    // The two fused glass roots survive the first strike, leaving the upper section tangible.
    root(3, 9, 18, 0x305358);
    root(10, 7, 16, 0x313754);
    branch(new Point(3, 17, 9, 2), new Point(6, 20, 8, 3),
        new Point(5, 22, 8, 3), new Point(8, 24, 8, 3),
        new Point(4, 28, 9, 2), new Point(3, 31, 10, 0));
    branch(new Point(5, 20, 8, 2), new Point(10, 21, 7, 2),
        new Point(13, 24, 6, 2), new Point(14, 25, 5, 0));
    branch(new Point(10, 16, 7, 1), new Point(11, 20, 7, 1));
    // The vein starts at the horns. Narrow, stepped runs follow the face instead of forming a band.
    flash(new int[][] {{3,31}, {3,29}, {7,25}, {7,24}, {5,22}, {6,21}, {3,18}});
    flash(new int[][] {{14,25}, {13,23}, {11,21}, {6,21}});
    if (keys.isEmpty()) throw new IllegalStateException("Missing lightning vein");
  }

  private void sand() {
    for (int x = 0; x < SIZE; x++)
      for (int z = 0; z < SIZE; z++) {
        double u = Math.abs(x - 7.5), v = Math.abs(z - 7.5);
        double r = Math.max(Math.max(u, v), .73 * (u + v));
        if (r > 8.9) continue;
        int lip = RegionalCover.ripple(x, z);
        int height = 12 + Math.min(lip, 5 - lip) - (int) Math.max(0, (r - 5) * 1.5);
        for (int y = Math.max(0, (int) (r - 6)); y <= height; y++) {
          int i = grid.at(x, y, z);
          boolean loose = y == height || z < 2 && y > 5 + lip / 2;
          if (loose) drift.set(i);
          double seam = x * .34 - z * .46 + y;
          int amber = loose ? lip < 2 ? 0xffebb4 : 0xffc673
              : seam > 11 ? 0xb66d39 : seam > 7 ? 0xe2964a
              : seam > 5 ? 0xf3bd6b : seam > 1 ? 0xb46c41 : 0x6b3c37;
          put(x, y, z, 0, false, amber);
        }
      }
  }

  private void root(int x, int z, int top, int shadow) {
    for (int dx = -3; dx <= 3; dx++)
      for (int dz = -3; dz <= 3; dz++) {
        int d = Math.abs(dx) + Math.abs(dz);
        int max = top - d;
        int bottom = surface(x + dx, z + dz);
        if (bottom == 0 || max < bottom) continue;
        drift.clear(grid.at(x + dx, bottom - 1, z + dz));
        for (int j = bottom - 1; j <= max; j++) {
          int color = dx < 0 && dz <= 0 ? 0x58aa9d : dz < 0 ? 0x316772 : shadow;
          put(x + dx, j, z + dz, 0, false, color);
        }
      }
  }

  private record Point(int x, int y, int z, int radius) {}

  private void branch(Point... path) {
    for (int n = 1; n < path.length; n++) {
      var a = path[n - 1];
      var b = path[n];
      int dx = b.x - a.x, dy = b.y - a.y, dz = b.z - a.z;
      int steps = 2 * Math.max(Math.abs(dx), dy);
      for (int t = 0; t <= steps; t++) {
        double f = (double) t / steps;
        int x = a.x + (int) Math.round(f * dx), y = a.y + (int) Math.round(f * dy);
        int z = a.z + (int) Math.round(f * dz), r = a.radius + (int) Math.round(f * (b.radius - a.radius));
        for (int i = -r; i <= r; i++)
          for (int j = -r; j <= r; j++) {
            if (Math.abs(i) + Math.abs(j) > r + r / 2) continue;
            int color = i == -r ? 0x79e8c5 : j < 0 && i < 0 ? 0x36ad9c
                : j <= 0 && i <= 0 ? 0x35778a : i > 1 ? 0x26203d : 0x3e4063;
            put(x + i, y, z + j, 1, false, color);
          }
      }
    }
  }

  private void flash(int[][] line) {
    for (int n = 1; n < line.length; n++) {
      int x = line[n - 1][0], y = line[n - 1][1];
      int dx = line[n][0] - x, dy = line[n][1] - y;
      int steps = Math.max(Math.abs(dx), Math.abs(dy));
      for (int t = 0; t <= steps; t++) {
        double f = (double) t / steps;
        int u = x + (int) Math.round(f * dx), v = y + (int) Math.round(f * dy);
        for (int z = 0; z < SIZE; z++) {
          int i = grid.at(u, v, z);
          if (i >= 0 && group[i] == 1) {
            put(u, v, z, 1, true, n % 2 == 0 ? 0xffef87 : 0xffcf57);
            for (int rear = SIZE - 1; rear > z; rear--) {
              if (group[grid.at(u, v, rear)] != 1) continue;
              put(u, v, rear, 1, true, 0xffe971);
              break;
            }
            break;
          }
        }
      }
    }
  }

  @Override Material material(int i) {
    return drift.get(i) ? Material.DRIFT : Material.ROCK;
  }

  @Override float phase(SpecimenVolume v, int i, int stage) {
    return stage > 0 && keys.get(i) ? (31 - y(i)) / 24f : -1;
  }

  @Override int color(int i, int stage, BitSet removed) {
    return tint[i];
  }

  @Override int stage(BitSet removed) {
    return removed.get(parts[1].nextSetBit(0)) ? 0 : 1;
  }

  @Override boolean valid(BitSet removed) {
    if (removed.isEmpty()) return true;
    var branch = (BitSet) parts[1].clone();
    branch.andNot(removed);
    return branch.isEmpty();
  }

  @Override GeodeShell shell(int stage) {
    return stage > 0 ? GeodeShell.FULGURITE : null;
  }

  @Override String hint(int stage) {
    return stage > 0 ? "Hammer the fork of lightning" : "Brush the ripples • Drill the stone ribs";
  }

  @Override boolean brushTarget(int stage, int i) {
    return false;
  }

  @Override Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
    return new Stroke(tool == Tool.HAMMER && keys.get(i) ? (BitSet) parts[1].clone()
        : new BitSet(), 0);
  }
}
