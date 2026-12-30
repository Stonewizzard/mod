package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

abstract class SkyFormation extends StratifiedFormation {
  SkyFormation(String kind, int span, Deposit deposit, List<GeodeShell> layers, Stage... stages) {
    super(kind, span, deposit, layers, stages);
  }

  static Stage stars() {
    return new Stage(STARFALL, Tool.HAMMER, 3, "Hammer the three golden stars");
  }

  final void star(int g, int cx, int cz) {
    for (int dx = -2 * span; dx <= 2 * span; dx++)
      for (int dz = -2 * span; dz <= 2 * span; dz++) {
        int x = cx * span + dx, z = cz * span + dz;
        int h = surface(x,z);
        int d = Math.abs(dx) + Math.abs(dz) + Math.min(Math.abs(dx), Math.abs(dz));
        if (h == 0 || d > 2 * span) continue;
        int peak = Math.min(grid.height(), h + 1 + (2 * span - d));
        for (int y = h; y < peak; y++)
          put(x,y,z,g,true,y == peak - 1 ? 0xfff781 : y == h ? 0xe04e31 : 0xff932c);
      }
  }

  static final class Eclipse extends SkyFormation {
    private static final Eclipse[] BEDS = {new Eclipse(1), new Eclipse(2), new Eclipse(3)};
    static Eclipse size(int span) { return BEDS[span - 1]; }

    static final Eclipse FIRST = new Eclipse(3, true);
    private Eclipse(int span) { this(span, false); }

    private Eclipse(int span, boolean first) {
      super("eclipse", span, Deposit.VOID, List.of(STARFALL), stars());
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double r = Math.hypot(u,v);
          if (r > (span == 1 ? 8.65 : 7.96)) continue;
          int h = 5 * span + 3;
          if (r > 5.1 && r < 7.3)
            h += span == 1 ? 2 : span == 2 ? (int) (8 + v) : (int) (5 + 18 * Math.max(0, v / 7));
          if (span == 3 && !first) {
            // Two thin horns on a broken annulus frame the center from ground level.
            double peak = Math.max(0, 1 - Math.abs(r-6.25)*.52 - Math.abs(v-2.7)*.17);
            h = 18 + (int) (peak * (u < 0 ? 20 : 26));
            if (v < 0 && Math.abs(u) < 2.8) h -= 9;
          }
          for (int y = 0; y < h; y++) {
            int i = grid.at(x,y,z);
            put(x,y,z,0,false,island(i) ? y == h-1 ? 0x64e4df : y % 4 == 3 ? 0x437ba5 : 0x263763
                : y == h - 1 && r > 5 ? 0x9e6eda : y % 5 == 1 ? 0x453163 : 0x15152e);
          }
        }
      star(1,8,2);
      star(2,3,11);
      star(3,13,11);
      checkKeys();
    }

    @Override boolean brushStone(int i) { return island(i); }

    private static boolean island(int i) {
      return (x(i) / 4 + y(i) / 4 + z(i) / 4) % 2 == 0;
    }

    @Override String hint(int stage) {
      return stage > 0 ? super.hint(stage) : "Brush turquoise islands • Drill the dark gaps";
    }

    @Override Stroke excavate(SpecimenVolume v, int i, Direction face, Tool tool) {
      if (v.material(i) != Material.ROCK || !island(i)) return v.ordinary(i,face,tool);
      var cut = new BitSet();
      if (tool == Tool.BRUSH)
        for (int x = x(i) / 4 * 4; x < x(i) / 4 * 4 + 4; x++)
          for (int y = y(i) / 4 * 4; y < y(i) / 4 * 4 + 4; y++)
            for (int z = z(i) / 4 * 4; z < z(i) / 4 * 4 + 4; z++) {
              int cell = grid.at(x,y,z);
              if (v.material(cell) == Material.ROCK) cut.set(cell);
            }
      return new Stroke(cut,0);
    }
  }

  static final class Aurora extends SkyFormation {
    private static final Aurora[] BEDS = {new Aurora(1), new Aurora(2), new Aurora(3)};
    static Aurora size(int span) { return BEDS[span - 1]; }

    private Aurora(int span) {
      super("aurora", span, Deposit.FROSTBOUND, List.of(STARFALL,MICA,LODESTONE), stars(),
          new Stage(MICA, Tool.BRUSH, 1, "Brush the bright outer ribbon"),
          new Stage(MICA, Tool.BRUSH, 1, "Brush the next blue ribbon"),
          new Stage(MICA, Tool.BRUSH, 1, "Brush the next pink ribbon"),
          new Stage(MICA, Tool.BRUSH, 1, "Brush the central green ribbon"),
          new Stage(LODESTONE, Tool.DRILL, 2, "Drill both red poles and follow the white lines"),
          new Stage(FROSTBOUND, Tool.DRILL, 4, "Drill white bubbles from the side"));
      int[] ribbons = {0x85faff,0x6c88ff,0xff78e5,0x62ffc9};
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double a = Math.abs(u), b = Math.abs(v);
          if (a + b > 12.8) continue;
          double r = Math.max(a,b);
          int h = 5 * span + 3;
          if (span == 2) h += (int) Math.max(0, 3 + v * .6);
          if (span == 3) h += (int) Math.max(0, (a - 2) * 1.6);
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false,y % 5 == 0 ? 0x573e92 : 0x25295d);
          int vent = a > b ? u < 0 ? 10 : 11 : v < 0 ? 12 : 13;
          int thick = span + 1;
          for (int y = h; y < h + thick; y++) {
            boolean trail = Math.min(a,b) < .95;
            boolean bubble = trail && r > 6;
            put(x,y,z,vent,bubble,bubble ? 0xffffff : trail ? 0x7fffff : 0x376bbe);
          }
          h += thick;
          if (a > 5 && b < 2.5) {
            for (int y = h; y < h + span; y++)
              put(x,y,z,u < 0 ? 8 : 9,true,b < .5 ? 0xfffaf4 : 0xee5359);
            h += span;
          }
          int n = Math.max(0,3 - (int) (r / 2));
          double wave = Math.abs(v - 2.7 * Math.sin(.56 * u) - (span == 3 && v > 1 ? 3 : 0));
          int rise = span == 1 ? 1 : 1 + (int) (Math.max(0, 1 - wave * .6) * (span == 2 ? 7 : 14));
          for (int y = h; y < h + rise; y++)
            put(x,y,z,4+n,y == h+rise-1,y == h+rise-1 ? ribbons[n] : (y+x) % 4 == 0 ? 0x4fded9 : 0x784ab2);
        }
      star(1,8,4);
      star(2,4,11);
      star(3,12,11);
      checkKeys();
    }

    @Override Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
      if (stage == 7 && face.getAxis() == Direction.Axis.Y) return new Stroke(new BitSet(),0);
      return super.preview(stage,removed,i,face,tool);
    }
  }
}
