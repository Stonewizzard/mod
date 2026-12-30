package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

abstract class AmberFormation extends StratifiedFormation {
  AmberFormation(String name, int span, Deposit deposit, List<GeodeShell> layers, Stage... stages) {
    super(name, span, deposit, layers, stages);
  }

  static Stage resin() {
    return new Stage(AMBER, Tool.BRUSH, 2, "Brush the two golden resin bands");
  }

  final void drop(int x, int z, int length) {
    int h = surface(x, z);
    if (h == 0) return;
    int peak = Math.min(grid.height(), h + length);
    for (int y = h; y < peak; y++)
      put(x, y, z, x < 8 * span ? 1 : 2, true, y == peak - 1 ? 0xffdc52
          : y > h + 1 ? 0xff9327 : 0xc8551c);
  }

  static final class Sunstone extends AmberFormation {
    private static final Sunstone[] BEDS = {new Sunstone(1), new Sunstone(2), new Sunstone(3)};
    static Sunstone size(int span) { return BEDS[span - 1]; }

    private static Stage petal() {
      return new Stage(MICA, Tool.BRUSH, 1, "Brush the bright mica petals from the outside in");
    }

    private Sunstone(int span) {
      super("sunstone", span, Deposit.MICA, List.of(AMBER), resin(), petal(), petal(), petal(), petal());
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double r = Math.hypot(u, v), angle = Math.atan2(u, v);
          double petal = Math.cos((span == 3 ? 12 : 8) * angle);
          if (r > (span == 1 ? 8.65 : 7.4 + .62 * petal)) continue;
          int h = span * 5 + 3;
          if (span > 1 && r > 6.2) h -= (int) (span * (r - 6.2));
          for (int y = 0; y < h; y++) {
            int band = (y + (int) (r * .55)) % 6;
            put(x, y, z, 0, false, band == 1 ? 0xbd4f3d : band < 4 ? 0x6f2741 : 0x47243f);
          }
          int n = Math.min(3, (int) (r / 2));
          int rise = span == 1 ? 1 : span == 2 ? 2 + 2 * (3 - n)
              : 2 + (int) (Math.max(0, petal) * (n + 1) * 3);
          for (int k = 0; k < rise; k++) {
            boolean edge = k == rise - 1;
            int c = edge ? n % 2 == 0 ? 0xff92a0 : 0xffb276 : 0xce495b;
            put(x, h + k, z, 6 - n, edge, c);
          }
          if (r < 2.3 || r > 3.6 && r < 5.1 && Math.abs(u) > .45)
            drop(x, z, r < 2.3 ? (int) ((2.7 - r) * span) + span : span);
        }
      checkKeys();
    }

    @Override int color(int i, int stage, BitSet removed) {
      return stage >= 2 && target(stage, i) ? 0xfff8a0 : tint[i];
    }
  }

  static final class Copal extends AmberFormation {
    private static final Copal[] BEDS = {new Copal(1), new Copal(2), new Copal(3)};
    static Copal size(int span) { return BEDS[span - 1]; }

    static final Copal FIRST = new Copal(3, true);

    private Copal(int span) { this(span, false); }

    private Copal(int span, boolean first) {
      super("copal", span, Deposit.HONEYCOMB, List.of(AMBER), resin(),
          new Stage(HONEYCOMB, Tool.BRUSH, 12, "Brush the high pockets to drain the honey below"));
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          if (Math.abs(u) + Math.abs(v) > 12.85) continue;
          int h = 5 * span + 3;
          if (span > 1 && v > 1) h += 2 * span;
          if (span == 3 && Math.abs(u) < 2 && v < -1) h -= 5;
          for (int y = 0; y < h; y++) {
            int shade = (y + x / 3 + z / 4) % 8;
            put(x, y, z, 0, false, shade == 1 ? 0xb7552a : shade < 5 ? 0x71312a : 0x4e2433);
          }
        }
      for (int n = 0; n < 6; n++) {
        int cx = (3 + 5 * (n % 3) + (n >= 3 ? -1 : 0)) * span;
        int cz = (n < 3 ? 5 : 11) * span;
        int length = span == 1 ? 2 : span == 2 ? 3 + n % 3 : 3 + (n > 2 ? n + 1 : n);
        if (span == 3 && !first) {
          // A single high reservoir feeds a descending comb on either side.
          length = switch (n) { case 1 -> 7; case 4 -> 10; case 3, 5 -> 3; default -> 1; };
        }
        for (int dx = -2 * span; dx < 2 * span; dx++)
          for (int dz = -2 * span; dz < 2 * span; dz++) {
            int x = cx + dx, z = cz + dz;
            int base = surface(x, z);
            if (base == 0) continue;
            double r = Math.abs(dx + .5) + Math.abs(dz + .5);
            if (r > 3.25 * span) continue;
            boolean lip = r > 2.5 * span;
            int high = base + 2 * length;
            for (int y = base; y < high; y++) {
              boolean upper = y >= base + length || r <= span;
              boolean key = !lip && (y == high - 1 || !upper && y == base + length - 1);
              put(x, y, z, 3 + 2 * n + (upper ? 1 : 0), key,
                  key ? 0xffce47 : lip ? 0x9c471d : upper ? 0xea7920 : 0xc0531c);
            }
            if (Math.abs(dx) <= span) drop(x, z, span + (n % 2));
          }
      }
      checkKeys();
    }

    @Override
    Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
      var cut = super.preview(stage, removed, i, face, tool);
      if (stage == 2 && cut.changes() && group(i) % 2 == 0 && !gone(removed, group(i) - 1))
        cut.cells().or(parts[group(i) - 1]);
      return cut;
    }
  }

  static final class Rosin extends AmberFormation {
    private static final Rosin[] BEDS = {new Rosin(1), new Rosin(2), new Rosin(3)};
    static Rosin size(int span) { return BEDS[span - 1]; }

    private Rosin(int span) {
      super("rosin", span, Deposit.PETRIFIED, List.of(AMBER, MYCELIAL), resin(),
          new Stage(MYCELIAL, Tool.BRUSH, 4, "Brush the pale spores on the four bracket fungi"));
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double r = Math.hypot(u,v);
          if (r > 8.65 || span == 3 && Math.abs(u) < 1 && v < -3) continue;
          int height = 5 * span + 3;
          if (span == 2 && u < 1) height += 8;
          if (span == 3 && v > 1) height += u < 0 ? 16 : 8;
          for (int y = 0; y < height; y++) {
            boolean end = (y / 3 % 2 == 0 ? Math.abs(u) : Math.abs(v)) > 5.8;
            int band = (int) (r * 2) % 3;
            put(x, y, z, 0, false, end ? 0xffca74 : band == 0 ? 0x652c2b : 0xaf533a);
          }
        }
      for (int g = 3; g <= 6; g++) {
        int cx = (g % 2 == 0 ? 12 : 4) * span, cz = (g <= 4 ? 5 : 11) * span;
        int base = surface(cx, cz);
        int high = base + (g - 2) * span / 2 + 1;
        for (int dx = -3 * span; dx <= 3 * span; dx++)
          for (int dz = -2 * span; dz <= 2 * span; dz++) {
            int x = cx + dx, z = cz + dz;
            double d = Math.hypot(dx, dz * 1.4) / span;
            if (d > 3 || surface(x,z) == 0) continue;
            int start = d < 1.3 ? surface(x,z) : high;
            for (int y = start; y <= high + span; y++) {
              boolean spore = y == high + span && (d > 2.5 || d < .75);
              put(x, y, z, g, spore, spore ? 0xffdbaf : d > 1.7 ? 0xba5250 : 0x863644);
            }
            if (Math.abs(dx) < span || d < 1.7) drop(x, z, 1 + span);
          }
      }
      checkKeys();
    }

    @Override String hint(int stage) {
      return stage > 0 ? super.hint(stage) : "Drill pale end grain sideways • Grain turns every three rows";
    }

    @Override
    Stroke excavate(SpecimenVolume v, int i, Direction face, Tool tool) {
      return grainStrike(v, i, face, tool);
    }
  }

  static final class Sundew extends AmberFormation {
    private static final Sundew[] BEDS = {new Sundew(1), new Sundew(2), new Sundew(3)};
    static Sundew size(int span) { return BEDS[span - 1]; }

    static final Sundew FIRST = new Sundew(3, true);

    private Sundew(int span) { this(span, false); }

    private Sundew(int span, boolean first) {
      super("sundew", span, Deposit.BOG, List.of(AMBER, CORAL, REEDED), resin(),
          new Stage(CORAL, Tool.BRUSH, 2, "Brush both pink fan tips"),
          new Stage(REEDED, Tool.DRILL, 4, "Drill cyan forks for pairs or gold stems for singles"),
          new Stage(BOG, Tool.DRILL, 1, "Drill the turquoise outlet low on the bank"),
          new Stage(BOG, Tool.BRUSH, 1, "Brush away the drained mud"));
      join(5,6);
      join(7,8);
      boolean cascade = span == 3 && !first;
      int h = 5 * span + 3;
      for (int x = 0; x < grid.width(); x++)
        for (int z = span; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          if (Math.abs(u) + Math.abs(v) > 12.8) continue;
          int bank = cascade ? h + (int) Math.max(-5, Math.min(6, u * 2)) - (int) Math.max(0, -v - 3) : h;
          for (int y = 0; y < bank; y++)
            put(x, y, z, 0, false, y < h / 2 ? 0x4a2744 : y % 3 == 0 ? 0x903346 : 0x773443);
          put(x, bank, z, 10, true, Math.abs(u) < 1 ? 0x98d458 : 0x426541);
        }
      for (int x = 6 * span; x < 10 * span; x++)
        for (int y = 1; y <= 3 * span; y++)
          for (int z = 0; z < span; z++)
            put(x, y, z, 9, z == 0, 0x4ae5c5);
      for (int n = 0; n < 2; n++) {
        int cx = (4 + n * 8) * span;
        int cz = (span == 1 ? 8 : n == 0 ? 6 : 10) * span;
        int fork = h + 1 + (span == 1 ? 1 : (n == 0 ? 2 : 4) * span);
        if (cascade) fork = n == 0 ? 16 : 33;
        int high = Math.min(grid.height() - 3, fork + 2 * span + (span == 3 ? 3 : 0));
        int radius = cascade ? 4 * span : 3 * span;
        for (int dx = -radius; dx < radius; dx++)
          for (int dz = -span; dz < span; dz++) {
            int x = cx + dx, z = cz + dz;
            double a = Math.abs(dx + .5) / span;
            int g = 5 + 2 * n + (dx < 0 ? 0 : 1);
            for (int y = surface(x, z); y < high; y++) {
              boolean link = y == fork && a < 1;
              boolean stem = a > 1 && a < 2.7;
              if (!stem && !(y == fork && a <= 1)) continue;
              put(x, y, z, g, link || y == high - 1, link ? 0x42f9ea : y == high - 1 ? 0xffbd3d : 0x7eac40);
              if (link) junctions.set(grid.at(x, y, z));
            }
            int top = Math.min(grid.height() - 1, high + (int) (cascade ? a * a * .33 : a * span * .6));
            for (int y = high; y <= top; y++) put(x, y, z, n + 3, y == top, y == top ? 0xff95a0 : 0xab3249);
            if (a > 1.6 || a < .75) drop(x, z, span + 1);
          }
      }
      checkKeys();
    }

    @Override
    Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
      if (stage == 4 && face != Direction.NORTH) return new Stroke(new BitSet(), 0);
      return super.preview(stage, removed, i, face, tool);
    }
  }
}
