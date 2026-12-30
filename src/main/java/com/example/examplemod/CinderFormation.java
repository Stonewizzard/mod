package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

abstract class CinderFormation extends StratifiedFormation {
  CinderFormation(String name, int span, Deposit deposit, List<GeodeShell> layers, Stage... stages) {
    super(name, span, deposit, layers, stages);
  }

  static Stage rim() {
    return new Stage(CINDER, Tool.HAMMER, 2, "Hammer the two burning rims");
  }

  final void ember(int x, int z, int length) {
    int h = surface(x, z);
    if (h == 0) return;
    int peak = Math.min(grid.height(), h + length);
    for (int y = h; y < peak; y++) {
      boolean hot = y == peak - 1 || y == h;
      put(x, y, z, x < 8 * span ? 1 : 2, hot, y == peak - 1 ? 0xffbd38 : hot ? 0xd93414 : 0xff6819);
    }
  }

  static final class Obsidian extends CinderFormation {
    private static final Obsidian[] BEDS = {new Obsidian(1), new Obsidian(2), new Obsidian(3)};
    static Obsidian size(int span) { return BEDS[span - 1]; }

    private Obsidian(int span) {
      super("obsidian", span, Deposit.MIRROR, List.of(CINDER), rim());
      int w = grid.width();
      for (int x = 0; x < w; x++)
        for (int z = 0; z < w; z++) {
          double u = Math.abs((x + .5) / span - 8), v = Math.abs((z + .5) / span - 8);
          if (u + v > 12.8) continue;
          double ridge = span == 1 ? 2.3 - Math.abs(u - 3) :
              span == 2 ? 5.8 - Math.abs(u - 4) * 2.3 - v * .6 :
              7.2 - Math.abs(u - 4.7) * 2 - Math.abs(v - 3.3) * 1.8;
          int h = 5 * span + 3 + (int) (Math.max(0, ridge) * span);
          for (int y = 0; y < h; y++) {
            int shine = (int) (u + v + y / (double) span) % 7;
            put(x, y, z, 0, false, shine == 1 ? 0x735397 : shine == 2 ? 0x392d60
                : y == h - 1 ? 0x42325f : 0x19162e);
          }
          if (Math.abs(u - (span == 3 ? 4.7 : 3.6)) < 1 || u > 2 && u + v > 10.5)
            ember(x, z, 1 + span);
        }
      checkKeys();
    }

    @Override String hint(int stage) {
      return stage > 0 ? super.hint(stage) : "Drill both mirror faces • Check the far side";
    }

    @Override Stroke excavate(SpecimenVolume v, int i, Direction face, Tool tool) {
      var cut = v.ordinary(i, face, tool);
      if (tool != Tool.DRILL || v.material(i) != Material.ROCK) return cut;
      int end = grid.width() - 1;
      int other = switch (face.getAxis()) {
        case X -> grid.at(end - x(i), y(i), z(i));
        case Y -> grid.at(x(i), end - y(i), z(i));
        case Z -> grid.at(x(i), y(i), end - z(i));
      };
      var opposite = face.getOpposite();
      if (v.material(other) == Material.ROCK && v.visibleFrom(other, opposite))
        cut.cells().or(v.ordinary(other, opposite, tool).cells());
      return cut;
    }
  }

  static final class Scoria extends CinderFormation {
    private static final Scoria[] BEDS = {new Scoria(1), new Scoria(2), new Scoria(3)};
    static Scoria size(int span) { return BEDS[span - 1]; }

    private Scoria(int span) {
      super("scoria", span, Deposit.TUFA, List.of(CINDER), rim());
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double r = Math.hypot(u, v);
          if (r > (span == 1 ? 8.65 : 7.7 + .38 * Math.sin(u + v))) continue;
          double vent = Math.hypot(Math.abs(u) - 3.6, v - (u < 0 ? -1 : 2));
          if (span == 3) vent = Math.min(vent, Math.hypot(u + 2, v - 4.8));
          int rise = span == 1 ? 2 : span == 2 ? (u < 0 ? 4 : 10) : v > 3 ? 20 : u < 0 ? 7 : 13;
          boolean cone = vent < 2.55 && vent > .92;
          int h = 5 * span + 3 + (cone ? rise : 0);
          for (int y = 0; y < h; y++) {
            int i = grid.at(x, y, z);
            put(x, y, z, 0, false, pore(i) ? 0x271b2b : y < h / 2 ? 0x783433
                : (x + z + y / 2) % 6 == 0 ? 0xe6633a : 0xa74030);
          }
          if (cone) ember(x, z, span);
        }
      checkKeys();
    }

    private static boolean pore(int i) {
      return (x(i) % 5 / 2 == 1 ? 1 : 0) + (y(i) % 5 / 2 == 1 ? 1 : 0)
          + (z(i) % 5 / 2 == 1 ? 1 : 0) >= 2;
    }

    @Override String hint(int stage) {
      return stage > 0 ? super.hint(stage) : "Drill a dark pore for crossing channels";
    }

    @Override Stroke excavate(SpecimenVolume v, int i, Direction face, Tool tool) {
      var cut = v.ordinary(i, face, tool);
      int hub = v.adjacent(i, face.getOpposite());
      if (tool == Tool.DRILL && v.material(i) == Material.ROCK && pore(i) && v.material(hub) == Material.ROCK)
        for (var side : Direction.values())
          for (int j = hub; v.material(j) == Material.ROCK; j = v.adjacent(j, side)) cut.cells().set(j);
      return cut;
    }
  }

  static final class Kiln extends CinderFormation {
    private static final Kiln[] BEDS = {new Kiln(1), new Kiln(2), new Kiln(3)};
    static Kiln size(int span) { return BEDS[span - 1]; }

    private Kiln(int span) {
      super("kiln", span, Deposit.BASALT, List.of(CINDER, HARDENED), rim(),
          new Stage(HARDENED, Tool.HAMMER, 4, "Hammer a cyan seam for two plates or a cracked edge for one"),
          new Stage(BASALT, Tool.DRILL, 8, "Drill a hot core from above • Hammer its silver collar"));
      join(3,4);
      join(5,6);
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double a = Math.abs(u), b = Math.abs(v);
          if (a + b > 13.8) continue;
          int h = 5 * span + 3;
          int g = (u < 0 ? 0 : 1) + (v < 0 ? 0 : 2);
          if (span == 3 && a < 2 && v < 0) h -= 6;
          for (int y = 0; y < h; y++)
            put(x, y, z, 0, false, y % 4 == 0 ? 0x492838 : (x + z + y / 4 * 3) % 7 == 0 ? 0x69303e : 0x934031);
          double d = Math.max(Math.abs(a - 4), Math.abs(b - 4));
          if (d < 2.5) {
            int rise = span == 1 ? 1 : span == 2 ? 3 + (u < 0 ? 5 : 0) : v > 0 ? 14 : 4;
            for (int k = 0; k < rise; k++)
              put(x, h + k, z, g + 11, k == rise - 1, k == rise - 1 ? 0xc1cced : 0x373047);
            h += rise;
            for (int k = 0; k < span; k++)
              put(x, h + k, z, g + 7, d < 1.3, d < 1.3 ? 0xff7a23 : 0x564866);
            h += span;
          }
          if (a < 6.6 && Math.abs(b - 4) < 2.5) {
            boolean link = a < 1.5 && Math.abs(b - 4) < 1;
            boolean crack = Math.abs(a - 5) + Math.abs(b - 4) < 2;
            for (int k = 0; k < span; k++) {
              put(x, h + k, z, g + 3, link || crack, link ? 0x66e9fb : crack ? 0xffcb73 : 0x76463c);
              if (link) junctions.set(grid.at(x,h+k,z));
            }
          }
          if (d >= 1.4 && d < 2.6) ember(x, z, 1 + span);
        }
      checkKeys();
    }

    @Override
    boolean valid(BitSet removed) {
      if (!super.valid(removed)) return false;
      for (int g = 11; g <= 14; g++) if (gone(removed,g) && !gone(removed,g-4)) return false;
      return true;
    }

    @Override
    Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
      if (stage != 3) return super.preview(stage, removed, i, face, tool);
      int g = group(i);
      boolean allowed = target(stage, i) && (g < 11 ? face == Direction.UP && tool == Tool.DRILL
          : gone(removed, g - 4) && tool == Tool.HAMMER);
      return new Stroke(allowed ? (BitSet) parts[g].clone() : new BitSet(), 0);
    }
  }
}
