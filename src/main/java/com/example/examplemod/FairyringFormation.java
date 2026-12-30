package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/** Four flushes around an open ring. The three streams are part of the *front*
 * pockets. A back pocket can still be emptied separately, breaking that link. */
final class FairyringFormation extends StratifiedFormation {
  private static final FairyringFormation[] RINGS = {
    new FairyringFormation(1), new FairyringFormation(2), new FairyringFormation(3)
  };

  static FairyringFormation size(int span) {
    return RINGS[span - 1];
  }

  private final BitSet orbit = new BitSet();

  private FairyringFormation(int span) {
    super("fairyring", span, Deposit.ORBIT, List.of(MYCELIAL, HONEYCOMB, AMBER),
        new Stage(MYCELIAL, Tool.BRUSH, 4, "Brush the cream spores on each pink cap"),
        new Stage(HONEYCOMB, Tool.BRUSH, 6, "Brush a mint inlet for two pockets or gold for one"),
        new Stage(AMBER, Tool.BRUSH, 2, "Brush both golden crescents to free the Orbit stone"));
    basin();
    for (int n = 0; n < 3; n++) channel(n);
    // A small broken circle, a rising spiral of paired caps, then two mushroom groves
    // around a walkable gap. Positions, stem heights and overhangs are in world cells.
    switch (span) {
      case 1 -> {
        cap(1, 3, 5, 2, 2);
        cap(2, 5, 11, 4, 3);
        cap(3, 11, 11, 3, 2);
        cap(4, 12, 5, 1, 2);
      }
      case 2 -> {
        cap(1, 5, 10, 3, 4);
        cap(2, 7, 21, 7, 5);
        cap(2, 11, 25, 3, 3);
        cap(3, 19, 26, 10, 5);
        cap(4, 26, 17, 6, 4);
        cap(4, 26, 11, 2, 3);
      }
      case 3 -> {
        cap(1, 7, 15, 6, 6);
        cap(1, 11, 9, 2, 4);
        cap(2, 8, 30, 16, 8);
        cap(2, 15, 37, 10, 6);
        cap(2, 6, 23, 5, 4);
        cap(3, 30, 39, 8, 6);
        cap(3, 24, 40, 3, 3);
        cap(4, 39, 26, 12, 7);
        cap(4, 40, 17, 3, 5);
        cap(4, 36, 33, 5, 4);
      }
    }
    checkKeys();
  }

  private void basin() {
    int w = grid.width();
    for (int x = 0; x < w; x++)
      for (int z = 0; z < w; z++) {
        double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
        double a = Math.abs(u), b = Math.abs(v);
        double d = Math.max(Math.max(a, b), .72 * (a + b));
        double r = StrictMath.hypot(u, v);
        if (d > 7.82 || span > 1 && r > 7.85 + .35 * Math.sin(v + u * .5)) continue;
        int floor = span == 1 ? 8 : span == 2 ? 14 : 19;
        int rim = r >= 5.4 && r < 6.6 ? 1 : 0;
        int h = floor + rim;
        if (span > 1 && r >= 6.6) h -= (int) ((r - 6.6) * 1.8 * span);
        if (span == 3 && v < -5 && a < 2.5) h = 15;
        for (int y = 0; y < h; y++) {
          double fold = Math.sin(.9 * u + .6 * v) + Math.cos(v - .31 * u);
          if (r > 6.9 && y < (r - 6.9) * span * 1.3) continue;
          double vein = y / (double) span + fold * .76 + .19 * u;
          int c = vein < 2.4 ? 0x261d42 : vein < 3.3 ? 0x5c3779 : vein < 4.8 ? 0x392555 : 0x62367b;
          if (y == h - 1) {
            c = rim > 0 ? 0xd296ed : r < 3.3 ? 0x302044 : r < 5.4 ? 0x543069 : 0x814886;
            if (rim > 0) orbit.set(grid.at(x, y, z));
          }
          put(x, y, z, 0, false, c);
        }
        if (r > 3.65 && r < 5.36 && (v > -3.8 || a > 1.75)) {
          for (int y = h; y < h + span; y++)
            put(x, y, z, u < 0 ? 11 : 12, true, r < 4.2 ? 0xffd870 : u < 0 ? 0xdd7529 : 0xff9e36);
        }
        if (Math.abs(u + .25) + Math.abs(v - .8) < 1.6) {
          int tip = (int) ((2.2 - Math.abs(u + .25) - .65 * Math.abs(v - .8)) * span);
          for (int j = 0; j < tip; j++)
            put(x, h + j, z, 0, false, j == tip - 1 ? 0xaafee2 : u > 0 ? 0x196665 : 0x32bbaa);
        }
      }
  }

  private void channel(int n) {
    int g = 5 + n;
    join(g, g + 3);
    int front = (n == 1 ? 4 : 5) * span, end = (n == 1 ? 11 : 10) * span;
    int x = (4 + 4 * n) * span - 1;
    int offset = (n == 0 ? 1 : -1) * span;
    // Start on the resin floor and run continuously under both pockets.
    for (int z = front; z <= end; z++) {
      int bend = (z - front) * offset / (end - front);
      int cx = x + bend;
      for (int dx = -span; dx <= span; dx++) {
        int xx = cx + dx;
        int bottom = surface(xx, z);
        int high = (span == 1 ? 10 : span == 2 ? 18 : 25);
        boolean inlet = z <= front + span && Math.abs(dx) < span;
        for (int y = bottom; y < high; y++) {
          boolean top = y == high - 1;
          put(xx, y, z, z < end - span ? g : g + 3, top,
              top && inlet ? 0x85ffde : top && dx == 0 ? 0xffef95 : top ? 0xffae34 : 0xa65529);
          if (top && inlet) junctions.set(grid.at(xx, y, z));
        }
      }
    }
  }

  private void cap(int g, int x, int z, int stem, int radius) {
    int foot = surface(x, z);
    int base = Math.min(grid.height() - 3, foot + stem);
    int thick = Math.max(1, radius / 3);
    for (int dx = -thick + 1; dx <= thick - 1; dx++)
      for (int dz = -thick + 1; dz <= thick - 1; dz++)
        for (int y = surface(x + dx, z + dz); y < base; y++)
          put(x + dx, y, z + dz, g, false, dx < 0 ? 0xffc3a8 : dz < 0 ? 0xd98a8c : 0x984d6d);
    for (int dx = -radius; dx <= radius; dx++)
      for (int dz = -radius; dz <= radius; dz++) {
        double d = StrictMath.hypot(dx, dz) / radius;
        if (d > 1.06) continue;
        int top = Math.min(grid.height() - 1, base + 1 + (int) ((1 - d * d) * radius * .67));
        boolean dot = Math.abs(dx) + Math.abs(dz) < Math.max(1, radius / 3)
            || Math.abs(dx + radius / 2) + Math.abs(dz + radius / 2) <= radius / 5
            || Math.abs(dx - radius / 2) + Math.abs(dz - radius / 3) <= radius / 5;
        for (int y = base; y <= top; y++) {
          boolean spore = dot && y >= top - (d > .4 ? 1 : 0);
          int color = spore ? 0xfff1bd : y == base ? 0xa43b67
              : d > .82 ? 0xf26982 : dx - dz > 0 ? 0xde4574 : 0xff94a0;
          put(x + dx, y, z + dz, g, spore, color);
        }
      }
  }

  @Override
  String hint(int stage) {
    return stage > 0 ? super.hint(stage) : "Hammer the violet ring for four shocks • Hit sides for one";
  }

  @Override
  float phase(SpecimenVolume v, int i, int stage) {
    if (stage > 0) return super.phase(v, i, stage);
    return orbit.get(i) ? orbitPhase(v, i) : -1;
  }

  @Override
  Stroke excavate(SpecimenVolume v, int i, Direction face, Tool tool) {
    return orbitStrike(v, i, face, tool);
  }
}
