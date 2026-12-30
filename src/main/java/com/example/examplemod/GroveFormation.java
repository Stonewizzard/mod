package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

abstract class GroveFormation extends StratifiedFormation {
  GroveFormation(String kind, int span, Deposit deposit, List<GeodeShell> layers, Stage... stages) {
    super(kind, span, deposit, layers, stages);
  }

  static Stage spores() {
    return new Stage(MYCELIAL, Tool.BRUSH, 4, "Brush the four pale spore clusters");
  }

  static final class Morel extends GroveFormation {
    private static final Morel[] BEDS = {new Morel(1), new Morel(2), new Morel(3)};
    static Morel size(int span) { return BEDS[span - 1]; }

    private Morel(int span) {
      super("morel", span, Deposit.REEDED, List.of(MYCELIAL), spores());
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          if (Math.abs(u) + Math.abs(v) > 12.85) continue;
          int g = 1 + (u > 0 ? 1 : 0) + (v > 0 ? 2 : 0);
          double r = Math.hypot(Math.abs(u) - 3.85,Math.abs(v) - 3.85);
          int h = 5 * span + 3;
          if (span == 3 && Math.abs(u) < .42) h -= 5;
          if (span == 2 && v > 0) h += 4;
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false, reed(x,z) ? 0xffda75 : y % 4 == 0 ? 0x744333 : 0x795045);
          int stalk = span == 1 ? 1 : span == 2 ? g : g == 4 ? 12 : g == 2 ? 7 : 2;
          int rise = span == 1 ? 4 : span == 2 ? 5 + g : 6 + g * 2;
          if (r < 1.65)
            for (int y = 0; y < stalk; y++) put(x,h+y,z,g,false,0xffdb9e);
          for (int k = 0; k < rise; k++) {
            double width = 3.5 * Math.sqrt(1 - Math.pow((k - .28 * rise) / (.78 * rise), 2));
            if (r > width) continue;
            int y = h + stalk + k;
            boolean pit = ((x + z + k / 3 * 2) & 3) < 2 && k % 4 < 3;
            boolean key = r + .55 > width || k >= rise - 2;
            put(x,y,z,g,key,pit ? 0x843d30 : key ? 0xffebaa : 0xe38150);
          }
        }
      checkKeys();
    }

    private static boolean reed(int x, int z) {
      return (x % 4 == 1 || x % 4 == 2) && (z % 4 == 1 || z % 4 == 2);
    }

    @Override String hint(int stage) {
      return stage > 0 ? super.hint(stage) : "Drill a golden reed from above for a deep bore";
    }

    @Override Stroke excavate(SpecimenVolume v, int i, Direction face, Tool tool) {
      if (tool != Tool.DRILL || face != Direction.UP || v.material(i) != Material.ROCK || !reed(x(i),z(i)))
        return v.ordinary(i,face,tool);
      var cut = new BitSet();
      for (int x = x(i)/4*4; x < x(i)/4*4 + 4; x++)
        for (int z = z(i)/4*4; z < z(i)/4*4 + 4; z++) {
          int j = grid.at(x,y(i),z);
          if (!v.visibleFrom(j,face)) continue;
          while (v.material(j) == Material.ROCK) {
            cut.set(j);
            j = v.adjacent(j, Direction.DOWN);
          }
        }
      return new Stroke(cut,0);
    }
  }

  static final class Truffle extends GroveFormation {
    private static final Truffle[] BEDS = {new Truffle(1), new Truffle(2), new Truffle(3)};
    static Truffle size(int span) { return BEDS[span - 1]; }

    private Truffle(int span) {
      super("truffle", span, Deposit.BOG, List.of(MYCELIAL), spores(),
          new Stage(BOG, Tool.DRILL, 1, "Follow the widening trail to the low green drain"),
          new Stage(BOG, Tool.BRUSH, 1, "Brush the drained mud"));
      for (int x = 0; x < grid.width(); x++)
        for (int z = span; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double a = Math.abs(u), b = Math.abs(v);
          if (a + b > 12.8) continue;
          int h = 5 * span + 3;
          double r = Math.hypot(a - 3.6, b - 3.6);
          if (span == 2) h += (int) Math.max(0, 7 - Math.hypot(u + 2,v));
          if (span == 3) h += (int) (Math.max(0,4.5-r) * (v > 0 ? 3 : 1.2));
          boolean trail = a < 1.1 - v / 10;
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false,trail && z == span ? 0x94bb66
                : (x + z + y / 2) % 7 == 1 ? 0xb27558 : y % 5 == 0 ? 0x522d36 : 0x733f43);
          put(x,h,z,6,true,trail ? (z / span % 2 == 0 ? 0xc4e675 : 0x70be76) : 0x47313a);
          int g = 1 + (u > 0 ? 1 : 0) + (v > 0 ? 2 : 0);
          if (!trail && r < 3.6) {
            int rise = 1 + (int) (Math.sqrt(13 - r*r) * span);
            for (int dy = 1; dy <= rise; dy++) {
              boolean spore = dy == rise && (r < 1.3 || (x + z + dy) % 5 == 0);
              put(x,h+dy,z,g,spore,spore ? 0xffdda0 : dy == rise ? 0xad6553 : 0x803d45);
            }
          }
        }
      for (int x = 6 * span; x < 10 * span; x++)
        for (int z = 0; z < span; z++)
          for (int y = 1; y < 4 * span; y++)
            put(x,y,z,5,z == 0,0x41efba);
      checkKeys();
    }

    @Override Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
      if (stage == 2 && face != Direction.NORTH || stage == 3 && face != Direction.UP)
        return new Stroke(new BitSet(),0);
      return super.preview(stage,removed,i,face,tool);
    }
  }

  static final class Lichen extends GroveFormation {
    private static final Lichen[] BEDS = {new Lichen(1), new Lichen(2), new Lichen(3)};
    static Lichen size(int span) { return BEDS[span - 1]; }

    private Lichen(int span) {
      super("lichen", span, Deposit.SHALE, List.of(MYCELIAL, MOSSY), spores(),
          new Stage(MOSSY, Tool.BRUSH, 4, "Brush a mint junction for two roots or a yellow edge for one"));
      join(5,6);
      join(7,8);
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double a = Math.abs(u), b = Math.abs(v);
          if (a + b > 12.7) continue;
          int h = 5 * span + 3;
          if (span == 2) h += 3 * (x / 9);
          if (span == 3) h += a > 2.5 ? (int) ((a - 2.5) * (u > 0 ? 3.3 : 1.6)) : 0;
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false,(y + x/3) % 3 == 0 ? 0xbcac80 : 0x48485a);
          int g = 5 + z / (4 * span);
          boolean link = Math.abs(b - 4) < 1.2 && a < 1.1;
          boolean end = a > 5 && (z / span % 4 == 1 || z / span % 4 == 2);
          int rise = 1 + (int) (span * Math.max(0,1.6 - Math.abs(b % 4 - 2)));
          for (int k = 0; k < rise; k++) {
            put(x,h+k,z,g,link || end, link ? 0x6affcc : end ? 0xffd068 : 0x618543);
            if (link) junctions.set(grid.at(x,h+k,z));
          }
          h += rise;
          double r = Math.hypot(a - 4.2,b - 4);
          if (r > 3.1) continue;
          int cap = 1 + (int) (span * (2 + Math.cos(5 * Math.atan2(b - 4,a - 4.2))));
          for (int k = 0; k < cap; k++) {
            boolean tip = k == cap - 1;
            put(x,h+k,z,1+(u > 0 ? 1 : 0)+(v > 0 ? 2 : 0),tip,
                tip ? r < 1.4 ? 0xffaf5e : 0xd6ed72 : 0x84a63d);
          }
        }
      checkKeys();
    }

    @Override String hint(int stage) {
      return stage > 0 ? super.hint(stage) : "Hammer the pale sloping shale seams";
    }

    @Override Stroke excavate(SpecimenVolume v, int i, Direction face, Tool tool) {
      return shaleStrike(v,i,face,tool);
    }
  }
}
