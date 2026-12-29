package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/** Starfall casts over a bed of Orbit stone. Hammer contact on a side stays strictly local. */
final class MoonstoneFormation extends PhysicalFormation {
  static MoonstoneFormation size(int span) {
    return MOONS[span - 1];
  }

  private final BitSet track = new BitSet();

  private MoonstoneFormation(int span) {
    super("moonstone", span, 4, Deposit.ORBIT, List.of(GeodeShell.STARFALL));
    bed();
    switch (span) {
      case 1 -> sliver();
      case 2 -> grotto();
      case 3 -> basin();
    }
    for (int j = 1; j <= 3; j++)
      if (!keys.intersects(parts[j])) throw new IllegalStateException("Missing star " + j);
  }

  // The top of the inner Orbit ledge survives the cuts. On large beds the side walls
  // split along two inclined planes and a cleft. Its dark and pale halves face each other.
  private int facet(double u, double v, double h, double r, double bevel) {
    double t = h - 3;
    double sky, root, seam, notch;
    switch (span) {
      case 1 -> {
        sky = Math.max(-u - .31 * v, .89 * v + .42 * u) + .53 * t;
        root = Math.max(u - .36 * v, -v + .23 * u) - .59 * t;
        seam = u - 2.7 + .56 * t;
        notch = -v + 1.7 - Math.abs(seam);
      }
      case 2 -> {
        sky = Math.max(-v + .38 * u, u + .42 * v) + .78 * t;
        root = Math.max(-u - .48 * v, v - .29 * u) - .51 * t;
        seam = u + 2.6 - .97 * t;
        notch = -v + 2.4 - .84 * Math.abs(seam) - .37 * Math.abs(t);
      }
      default -> {
        sky = Math.max(-u + .56 * v, v + .24 * u) + .71 * t;
        root = Math.max(-v - .46 * u, u - .29 * v) - .62 * t;
        seam = v < 0 ? u - 1.8 + .82 * t : -u - 3.5 + .36 * t;
        notch = Math.abs(v) + (v < 0 ? 2.6 : 2.2) - .78 * Math.abs(seam) - .28 * Math.abs(t);
      }
    }
    double plane = Math.max(Math.max(sky, root), notch);
    // The ordinary bed needs its full core to fit a tilted native tip at 1:1 scale.
    if (span > 1 && r > 5.75 && (plane > 7.65 || bevel + .23 * Math.abs(t) > 7.93))
      return -1;
    if (r > 5.2 && plane > 5.6) {
      if (notch == plane) {
        if (seam < 0) return h + seam > 1 ? 0x423a7b : 0x2b2852;
        return seam + .63 * t > 1.9 ? 0x6657b5 : 0x2b2852;
      }
      if (sky == plane) return sky > 7.18 && t + .31 * u > 1.7 ? 0x6657b5 : 0x423a7b;
      return t < .22 * u + .35 * v ? 0x1c1934 : 0x2b2852;
    }
    return h + .31 * u - .44 * v < 3.8 ? 0x2b2852 : 0x393368;
  }

  // Flat concentric terraces allow a crown hammer blow to strike matching heights at quarter turns.
  // Below that orbit the rim steps back in oblique, dark facets.
  private void bed() {
    int width = grid.width();
    for (int x = 0; x < width; x++)
      for (int z = 0; z < width; z++) {
        double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
        double a = Math.abs(u), b = Math.abs(v);
        double r = Math.max(Math.max(a, b), .72 * (a + b));
        double bevel = Math.max(Math.max(a, b), .88 * Math.max(a, b) + .43 * Math.min(a, b));
        if (bevel > 7.96) continue;
        int foot = (int) Math.floor(Math.max(0, (bevel - 6.3) * 1.45 * span));
        double shoulder = r > 7.6 ? 4.8 : r >= 6.5 ? 6 : r >= 5.5 ? 6.75 : 6;
        int height = (int) Math.round(shoulder * span);
        for (int y = foot; y < height; y++) {
          double h = (y + .5) / span;
          int i = grid.at(x, y, z);
          boolean top = y == height - 1;
          boolean lip = top && r >= 5.5 && r < 6.5;
          int color = facet(u, v, h, r, bevel);
          if (color < 0 && !lip) continue;
          if (top && r >= 5.5 && r < 7.6) track.set(i);
          if (lip) color = r < 6 ? 0xb79fea : 0x8274cd;
          else if (top) color = r > 5.9 ? 0x544593 : r > 3 ? 0x44377c : 0x302558;
          put(x, y, z, 0, false, color);
        }
      }
  }

  // Coordinates follow the changing cross-section of the pale mineral, in world pixels.
  private record Knot(int x, int y, int z, double radius) {}

  private void sliver() {
    crest(new Knot(10, 15, 10, .62), new Knot(6, 14, 10, 1.1), new Knot(3, 12, 9, 1.5),
        new Knot(2, 9, 8, 1.8), new Knot(4, 7, 6, 1.9), new Knot(8, 6, 5, 1.7),
        new Knot(12, 7, 5, 1.3), new Knot(14, 10, 6, .63));
    heart(8, 10, 9, 2, 3);
    star(1, 8, 3, 1);
    star(2, 4, 7, 1);
    star(3, 12, 5, 1);
  }

  private void grotto() {
    // A low crescent with both horns sweeping back. The heart rises above the near rim.
    crest(new Knot(3, 25, 21, .71), new Knot(3, 21, 18, 1.95),
        new Knot(6, 17, 15, 3.1), new Knot(11, 14, 11, 3.2), new Knot(17, 13, 9, 3.6),
        new Knot(23, 15, 11, 3.5), new Knot(27, 21, 14, 3.1), new Knot(28, 26, 19, 2.1),
        new Knot(26, 30, 23, .72));
    heart(15, 21, 17, 4, 6);
    star(1, 10, 6, 2);
    star(2, 4, 17, 3);
    star(3, 24, 14, 3);
  }

  private void basin() {
    // A split between the upright crescent and a broken foreground horn opens the basin.
    crest(new Knot(38, 40, 31, .76), new Knot(31, 45, 31, 2.1), new Knot(22, 44, 30, 3.6),
        new Knot(14, 43, 31, 3.2), new Knot(8, 38, 30, 4.2), new Knot(5, 31, 26, 5.15),
        new Knot(7, 25, 22, 5.8), new Knot(14, 20, 18, 6.1), new Knot(21, 18, 17, 5.05),
        new Knot(30, 19, 17, 3.5), new Knot(35, 21, 19, 1.3));
    crest(new Knot(28, 17, 9, 2.65), new Knot(34, 20, 11, 4.5),
        new Knot(39, 24, 14, 3.8), new Knot(42, 30, 18, 2.4), new Knot(42, 35, 22, .84));
    heart(24, 29, 24, 5, 8);
    star(1, 19, 10, 4);
    star(2, 7, 24, 4);
    star(3, 36, 16, 4);
  }

  /** Join hand-drawn knots with octagonal facets. Each cell keeps its closest ridge sample. */
  private void crest(Knot... path) {
    var field = new double[grid.limit()];
    java.util.Arrays.fill(field, Double.POSITIVE_INFINITY);
    for (int n = 1; n < path.length; n++) {
      var a = path[n - 1];
      var b = path[n];
      int dx = b.x - a.x, dy = b.y - a.y, dz = b.z - a.z;
      double length = StrictMath.hypot(dx, dy);
      int steps = (int) Math.ceil(4 * Math.max(length, Math.abs(dz)));
      for (int step = 0; step <= steps; step++) {
        double t = (double) step / steps;
        double r = a.radius + t * (b.radius - a.radius);
        double cx = a.x + t * dx, cy = a.y + t * dy, cz = a.z + t * dz;
        for (int x = (int) Math.ceil(cx - r); x <= cx + r; x++)
          for (int y = (int) Math.ceil(cy - r); y <= cy + r; y++)
            for (int z = (int) Math.ceil(cz - r); z <= cz + r; z++) {
              int i = grid.at(x, y, z);
              if (i < 0) continue;
              double u = (x - cx) / r, v = (y - cy) / r, w = (z - cz) / r;
              double radius = Math.max(Math.max(Math.abs(u), Math.abs(v)), Math.abs(w));
              double bevel = (Math.abs(u) + Math.abs(v) + Math.abs(w)) * .59;
              double d = Math.max(bevel, radius);
              if (d > 1 || field[i] <= d) continue;
              field[i] = d;
              double edge = (u * dy - v * dx) / length;
              int color = edge > .73 ? 0x8e81d1 : edge > .46 ? 0xbda9ec
                  : edge > -.07 ? 0xe4faff : edge > -.55 ? 0x9dd1ee : 0x8276d2;
              if (v < -.6 && edge < -.1) color = 0x554992;
              put(x, y, z, 0, false, color);
            }
      }
    }
  }

  private void heart(int x, int y, int z, int width, int height) {
    for (int xx = -width; xx <= width; xx++)
      for (int zz = -width; zz <= width; zz++) {
        double distance = (Math.abs(xx) + Math.abs(zz)) / (double) width;
        if (distance > 1) continue;
        int foot = y;
        while (foot > 0 && !rock.get(grid.at(x + xx, foot - 1, z + zz))) foot--;
        int low = y - (int) Math.round((1 - distance) * height);
        int high = y + (int) Math.round((1 - distance) * height);
        for (int j = foot; j <= high; j++) {
          if (j < low && distance > .45) continue;
          int color = j < low ? 0x252039 : xx > 0 ? 0x144b50 : j > y && zz <= 0 ? 0xa5ffdf
              : j >= y || xx < 0 ? 0x3eafa3 : 0x1d7577;
          put(x + xx, j, z + zz, 0, false, color);
        }
      }
  }

  private void star(int group, int x, int z, int radius) {
    int y = surface(x, z) + radius;
    for (int u = -radius; u <= radius; u++)
      for (int v = -radius; v <= radius; v++)
        for (int w = -radius; w <= radius; w++) {
          int a = Math.abs(u), b = Math.abs(v), c = Math.abs(w);
          int d = a + b + c, r = Math.max(a, Math.max(b, c));
          if (d > radius || d >= radius && d != r) continue;
          int color = v > 0 || d == 0 ? 0xfffecd : v < 0 ? 0xe69651
              : u > 0 ? 0xf9b251 : 0xffda77;
          put(x + u, y + v, z + w, group, true, color);
        }
  }

  @Override
  int color(int i, int stage, BitSet removed) {
    return tint[i];
  }

  private int quarter(int i) {
    return grid.at(grid.width() - 1 - z(i), y(i), x(i));
  }

  @Override
  float phase(SpecimenVolume v, int i, int stage) {
    if (stage > 0) return keys.get(i) ? (group[i] - 1) / 3f : -1;
    if (!track.get(i) || !v.visibleFrom(i, Direction.UP)) return -1;
    // Stop announcing a full orbit as soon as any contact is covered or dug away.
    int other = i;
    for (int n = 0; n < 3; n++) {
      other = quarter(other);
      if (v.material(other) != Material.ROCK || !v.visibleFrom(other, Direction.UP)) return -1;
    }
    double center = .5 * (grid.width() - 1);
    // Fold the four quadrants together. Every quarter-turn partner shines at once.
    double angle = StrictMath.atan2(z(i) - center, x(i) - center);
    return (float) ((2 + 4 * angle / Math.TAU) % 1);
  }

  @Override
  int stage(BitSet removed) {
    for (int j = 1; j <= 3; j++)
      if (!removed.get(parts[j].nextSetBit(0))) return 1;
    return 0;
  }

  @Override
  boolean valid(BitSet removed) {
    var left = (BitSet) removed.clone();
    for (int j = 1; j <= 3; j++) {
      if (!parts[j].intersects(removed)) continue;
      var unbroken = (BitSet) parts[j].clone();
      unbroken.andNot(removed);
      if (!unbroken.isEmpty()) return false;
      left.andNot(parts[j]);
    }
    return stage(removed) == 0 || left.isEmpty();
  }

  @Override
  GeodeShell shell(int stage) {
    return stage > 0 ? GeodeShell.STARFALL : null;
  }

  @Override
  String hint(int stage) {
    return stage > 0 ? "Hammer the three gold stars in any order"
        : "Hammer the crown for up to four shocks • Strike the side for one";
  }

  @Override
  boolean brushTarget(int stage, int i) {
    return false;
  }

  @Override
  Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
    return new Stroke(tool == Tool.HAMMER && keys.get(i)
        ? (BitSet) parts[group[i]].clone() : new BitSet(), 0);
  }

  @Override
  Stroke excavate(SpecimenVolume v, int hit, Direction face, Tool tool) {
    var cut = v.ordinary(hit, face, tool);
    if (tool != Tool.HAMMER || face != Direction.UP || v.material(hit) != Material.ROCK) return cut;
    int other = hit, risk = cut.riskMask(), damage = cut.damage();
    for (int n = 0; n < 3; n++) {
      other = quarter(other);
      if (v.material(other) != Material.ROCK || !v.visibleFrom(other, face)) continue;
      var echo = v.ordinary(other, face, tool);
      cut.cells().or(echo.cells());
      risk |= echo.riskMask();
      damage = Math.max(damage, echo.damage());
    }
    return new Stroke(cut.cells(), damage, risk);
  }

  private static final MoonstoneFormation[] MOONS = {
    new MoonstoneFormation(1), new MoonstoneFormation(2), new MoonstoneFormation(3)
  };
}
