package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/** The horizontal white line ends at the four vents. What supports the ice varies by deposit. */
abstract class IceFormation extends StratifiedFormation {
  IceFormation(String name, int span, Deposit deposit, List<GeodeShell> layers, Stage... stages) {
    super(name, span, deposit, layers, stages);
  }

  static Stage vents() {
    return new Stage(FROSTBOUND, Tool.DRILL, 4, "Drill the four white vents along the ice edge");
  }

  final void ice(int x, int z, int h, int height) {
    int w = grid.width();
    double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
    double along = Math.abs(u) > Math.abs(v) ? v : u;
    double across = Math.max(Math.abs(u), Math.abs(v));
    int group = Math.abs(u) > Math.abs(v) ? u < 0 ? 1 : 2 : v < 0 ? 3 : 4;
    int peak = Math.min(w, h + height);
    for (int y = h; y < peak; y++) {
      boolean vent = across > 5.7 && Math.abs(along) < 1.2 && (y == peak - 1 || across > 6.75);
      int tone = y == peak - 1 ? 0x9bddff : (x + 2 * z + y / 2) % 9 < 3 ? 0x446acf : 0x3854a2;
      put(x, y, z, group, vent, vent ? 0xfffefb : tone);
    }
  }

  static final class Rime extends IceFormation {
    private static final Rime[] BEDS = {new Rime(1), new Rime(2), new Rime(3)};
    static Rime size(int span) { return BEDS[span - 1]; }

    static final Rime FIRST = new Rime(3, true);

    private Rime(int span) { this(span, false); }

    private final boolean oldCaps;

    private Rime(int span, boolean first) {
      super("rime", span, Deposit.DRIPSTONE, List.of(FROSTBOUND), vents(),
          new Stage(DRIPSTONE, Tool.HAMMER, 4, "Hammer each pale neck from the side"));
      int floor = span * 5 + 3;
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double a = Math.abs(u), b = Math.abs(v);
          if (a + b > 12.9 || span == 3 && a < 2 && v < -3 && v > -5) continue;
          int h = floor;
          if (span > 1 && v > 2) h += 2 * span;
          for (int y = 0; y < h; y++)
            put(x, y, z, 0, false, y > h - span ? 0x947895 : (y + x / 3) % 6 < 2 ? 0x634967 : 0x42334d);
          if (Math.min(a,b) < 1.6 && Math.max(a,b) > 4.6)
            ice(x, z, h, 2 * span);
        }
      oldCaps = first;
      tooth(5, 4, 4, span == 1 ? 5 : 6 * span);
      tooth(6, 12, 4, span == 1 ? 4 : 4 * span);
      tooth(7, 4, 12, span == 1 ? 6 : span == 2 ? 12 : first ? 15 : 18);
      tooth(8, 12, 12, span == 1 ? 5 : span == 2 ? 8 : first ? 21 : 18);
      if (span == 3 && !first) {
        // Each side of the frozen arch stays on its own tooth when the other vent opens.
        for (int x = 10; x <= 37; x++)
          for (int z = 33; z <= 38; z++) {
            int reach = Math.min(x - 10, 37 - x);
            int low = 42 - Math.max(0, 3 - reach) - (z == 34 ? (x % 7 == 0 ? 7 : x % 3) : 0);
            for (int y = low; y <= 44 + reach / 5; y++)
              put(x, y, z, x < 24 ? 1 : 2, false, y == 44 + reach / 5 ? 0xe2faff
                  : y < 42 ? 0x72c8ff : 0x4788cc);
          }
      }
      checkKeys();
    }

    private void tooth(int g, int cx, int cz, int rise) {
      int base = surface(cx * span, cz * span);
      for (int y = 0; y < rise; y++) {
        boolean neck = y >= span && y < 2 * span;
        int width = neck ? span : Math.max(1, (int) (span * 2.4 * (1 - .7 * y / rise)));
        for (int dx = -width; dx < width; dx++)
          for (int dz = -width; dz < width; dz++) {
            if (Math.abs(dx + .5) + Math.abs(dz + .5) > width * 1.5) continue;
            int x = cx * span + dx, z = cz * span + dz;
            if (surface(x, z) == 0) continue;
            put(x, base + y, z, g, neck, neck ? 0xffd18d : y < span ? 0x915845 : 0xb67958);
            if (y == rise - 1 && (span < 3 || g < 7 || oldCaps)) ice(x, z, base + y + 1, span);
          }
      }
    }

    @Override
    Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
      if (stage == 2 && face.getAxis() == Direction.Axis.Y) return new Stroke(new BitSet(), 0);
      return super.preview(stage, removed, i, face, tool);
    }
  }

  static final class Iceberg extends IceFormation {
    private static final Iceberg[] BEDS = {new Iceberg(1), new Iceberg(2), new Iceberg(3)};
    static Iceberg size(int span) { return BEDS[span - 1]; }

    private Iceberg(int span) {
      super("iceberg", span, Deposit.CORAL, List.of(FROSTBOUND), vents(),
          new Stage(CORAL, Tool.BRUSH, 2, "Brush the pink tips at the front and back"));
      int floor = span * 5 + 3;
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          if (Math.abs(u) + Math.abs(v) > 12 || span > 1 && Math.abs(u - v) > 10) continue;
          int h = floor;
          if (span == 3 && u + v > 6) h += 5;
          for (int y = 0; y < h; y++)
            put(x, y, z, 0, false, y == h - 1 ? 0x308eba : y < h / 2 ? 0x171c49 : 0x213e77);
          if (Math.abs(Math.abs(v) - 4) < 1 && Math.abs(u) < 5) continue;
          double peak = switch (span) {
            case 1 -> 4 - Math.abs(u + 1) * .6 - Math.abs(v) * .4;
            case 2 -> 8 - Math.abs(u - 2) * 1.5 - Math.abs(v) * .9;
            default -> 9 - Math.abs(Math.abs(u) - 3.2) * 2 - Math.abs(v - 1) * 1.3;
          };
          ice(x, z, h, (int) (span * Math.max(1.3, peak)));
        }
      for (int n = 0; n < 2; n++) {
        int cz = (n == 0 ? 4 : 12) * span;
        int height = 4 * span;
        for (int y = 0; y < height; y++)
          for (int arm = -2; arm <= 2; arm++)
            for (int w = -span; w < span; w++) {
              int x = 8 * span + arm * y / 2 + w;
              boolean tip = y >= height - span;
              put(x, floor + y, cz, 5 + n, tip, tip ? 0xff86a9 : 0xb83967);
            }
      }
      checkKeys();
    }
  }

  static final class Snowfield extends IceFormation {
    private static final Snowfield[] BEDS = {
      new Snowfield(1), new Snowfield(2), new Snowfield(3)
    };
    static Snowfield size(int span) { return BEDS[span - 1]; }

    private Snowfield(int span) {
      super("snowfield", span, Deposit.PLAIN, List.of(FROSTBOUND, SANDSTONE), vents(),
          new Stage(SANDSTONE, Tool.BRUSH, 4, "Brush the cyan wind channels for pairs or gold sand for singles"));
      join(5, 6);
      join(7, 8);
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double a = Math.abs(u), b = Math.abs(v);
          if (a + b > 12.7 || span == 3 && u < -3 && v > 2 && v < 4) continue;
          int h = 5 * span + 3;
          if (span == 2) h += u > 2 ? 5 : 0;
          if (span == 3) h += (int) (Math.max(0, a - 2) * 1.4);
          for (int y = 0; y < h; y++) {
            int line = (y + (int) (2 * Math.sin(u * .6))) % 7;
            put(x, y, z, 0, false, line < 2 ? 0x843435 : line < 4 ? 0xda6136 : 0xe69a59);
          }
          boolean link = Math.abs(b - 4 - .55 * Math.sin(u)) < .85;
          int high = h + span + (link ? 0 : 1);
          for (int y = h; y < high; y++) {
            put(x, y, z, 5 + z / (4 * span), y == high - 1, link ? 0x45d5ee : 0xffd480);
            if (link && y == high - 1) junctions.set(grid.at(x, y, z));
          }
          int rise = span == 1 ? 1 : span == 2 ? (int) Math.max(0, u + 1) :
              (int) (Math.max(0, a - 1) * 1.8 * (.7 + .3 * Math.sin(v)));
          ice(x, z, high, span + rise);
        }
      checkKeys();
    }
  }

  static final class Permafrost extends IceFormation {
    private static final Permafrost[] BEDS = {
      new Permafrost(1), new Permafrost(2), new Permafrost(3)
    };
    static Permafrost size(int span) { return BEDS[span - 1]; }

    static final Permafrost FIRST = new Permafrost(3, true);

    private Permafrost(int span) { this(span, false); }

    private Permafrost(int span, boolean first) {
      super("permafrost", span, Deposit.PETRIFIED, List.of(FROSTBOUND, MOSSY, BOG),
          vents(), new Stage(MOSSY, Tool.BRUSH, 4, "Brush the four roots toward the turquoise drain"),
          new Stage(BOG, Tool.DRILL, 1, "Drill the turquoise outlet at the end of the roots"));
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double a = Math.abs(u), b = Math.abs(v);
          if (a + b > 12.7 || span > 1 && v > 4 && a < .65) continue;
          int h = 5 * span + 3;
          if (span == 2 && v > 2) h += 5;
          if (span == 3 && first) {
            if (v > 0 && a > 2) h += u > 0 ? 11 : 6;
          } else if (span == 3) {
            if (a < 2.4) h -= 9;
            else h += u > 0 ? (v > 0 ? 11 : 6) : (v > 0 ? 6 : 1);
          }
          for (int y = 0; y < h; y++) {
            boolean end = y / 3 % 2 == 0 ? a > 6 : b > 6;
            int stripe = (y / 3 % 2 == 0 ? z : x) % 4;
            put(x, y, z, 0, false, end ? 0xffbe72 : stripe == 0 ? 0x593337 : 0x974d39);
          }
          boolean outlet = a < 1.65 && v < -6;
          put(x, h, z, 9, outlet, outlet ? 0x37fbe5 : 0x4b695b);
          int g = 5 + x / (4 * span);
          double root = Math.abs(u - (g - 6.5) * (3.1 + .12 * v));
          int top = h + 1;
          if (root < .75 || root < 1.55 && (z / span) % 4 == 1) {
            for (int k = 0; k < span; k++)
              put(x, top++, z, g, true, root < .55 ? 0xbad764 : 0x6e964e);
          }
          int rise = 1 + span + (int) (Math.max(0, 2 - root) * (span - 1) * 1.4);
          ice(x, z, top, rise);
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
}
