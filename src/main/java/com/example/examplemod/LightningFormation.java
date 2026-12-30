package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/** A single hammer discharge frees the entire fused strand, including its side branches. */
abstract class LightningFormation extends StratifiedFormation {
  static Stage flash() {
    return new Stage(FULGURITE, Tool.HAMMER, 1, "Hammer the yellow lightning fork");
  }

  LightningFormation(String kind, int span, Deposit deposit, List<GeodeShell> layers, Stage... stages) {
    super(kind, span, deposit, layers, stages);
  }

  // Connect the glass across steps in the underlying bed. The spine follows local height.
  final void bolt(int... path) {
    int x = path[0] * span, z = path[1] * span;
    int y = surface(x, z);
    for (int k = 2; k < path.length; k += 2) {
      int tx = path[k] * span, tz = path[k + 1] * span;
      while (x != tx || z != tz) {
        if (Math.abs(tx - x) >= Math.abs(tz - z)) x += Integer.signum(tx - x);
        else z += Integer.signum(tz - z);
        int h = under(x, z);
        for (int a = -span; a <= span; a++)
          for (int b = -span; b <= span; b++) {
            int base = under(x + a, z + b);
            if (base <= 0 || a * a + b * b > span * span) continue;
            int top = Math.min(grid.height() - 1, Math.max(Math.max(h, y), base) + span);
            for (int j = base; j <= top; j++)
              put(x + a, j, z + b, 1, true, j == top ? 0xffffab : j >= top - span ? 0xffc533 : 0xee7530);
          }
        y = h;
      }
    }
  }

  private int under(int x, int z) {
    int y = surface(x, z);
    while (y > 0 && group(grid.at(x,y-1,z)) == 1) y--;
    return y;
  }

  static final class Thunderhead extends LightningFormation {
    private static final Thunderhead[] BEDS = {new Thunderhead(1), new Thunderhead(2), new Thunderhead(3)};
    static Thunderhead size(int span) { return BEDS[span - 1]; }

    private Thunderhead(int span) {
      super("thunderhead", span, Deposit.LODESTONE, List.of(FULGURITE), flash());
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double a = Math.abs((x + .5) / span - 8), b = Math.abs((z + .5) / span - 8);
          if (a + b > 12.7) continue;
          double peak = span == 1 ? 3 - a * .5 - b * .35 : span == 2 ?
              6 - Math.abs(a - 4) - b : 8 - Math.abs(a - 5) * 1.5 - Math.abs(b - 3) * 1.4;
          int h = 5 * span + 3 + (int) (Math.max(0, peak) * span);
          for (int y = 0; y < h; y++)
            put(x, y, z, 0, false, a > 5.6 && b < 3.8 ? y % 4 == 0 ? 0xfd9361 : 0xb04648
                : (y + (int) b) % 5 == 0 ? 0x815a98 : y >= h - span ? 0x564679 : 0x272139);
        }
      bolt(1,8, 6,7, 5,10, 10,6, 9,9, 15,8);
      if (span > 1) bolt(6,7, 4,5, 2,5);
      if (span == 3) bolt(9,9, 12,12, 14,11);
      checkKeys();
    }

    @Override String hint(int stage) {
      return stage > 0 ? super.hint(stage) : "Drill toward a red pole • Drill its end for a straight cut";
    }

    @Override Stroke excavate(SpecimenVolume v, int i, Direction face, Tool tool) {
      var cut = v.ordinary(i, face, tool);
      if (tool != Tool.DRILL || face.getAxis() == Direction.Axis.X || v.material(i) != Material.ROCK) return cut;
      var turn = x(i) < 8 * span ? Direction.WEST : Direction.EAST;
      for (int a = -1; a <= 1; a++)
        for (int b = -1; b <= 1; b++) {
          int j = face.getAxis() == Direction.Axis.Y ? grid.at(x(i)+a,y(i),z(i)+b)
              : grid.at(x(i)+a,y(i)+b,z(i));
          if (j < 0 || !v.visibleFrom(j, face)) continue;
          for (int n = 0; n < 2 && v.material(j) == Material.ROCK; n++) j = v.adjacent(j, face.getOpposite());
          while (v.material(j) == Material.ROCK) {
            cut.cells().set(j);
            j = v.adjacent(j, turn);
          }
        }
      return cut;
    }
  }

  static final class Stormglass extends LightningFormation {
    private static final Stormglass[] BEDS = {new Stormglass(1), new Stormglass(2), new Stormglass(3)};
    static Stormglass size(int span) { return BEDS[span - 1]; }

    private final BitSet loose = new BitSet();

    private Stormglass(int span) {
      super("stormglass_regular", span, Deposit.DESERT, List.of(FULGURITE), flash());
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          if (Math.abs(u) + Math.abs(v) > 12.8) continue;
          double crest = span == 1 ? 2.8 - Math.abs(v - u / 3) : span == 2 ?
              6 - Math.abs(u + 3 - v * .45) * 1.45 : 7 - Math.abs(Math.hypot(u,v - 1.5) - 5) * 2.2 + v * .42;
          int h = 5 * span + 3 + (int) (Math.max(0, crest) * span);
          for (int y = 0; y < h; y++) {
            boolean sand = y >= Math.max(5 * span + 3, h - span - 1) && (x + z / 2) % 6 != 1;
            if (sand) loose.set(grid.at(x,y,z));
            put(x, y, z, 0, false, sand ? 0xffce80 : y >= h - span ? 0x56ccd0
                : (y + z / 3) % 5 == 1 ? 0x9e583d : 0xc58a54);
          }
        }
      bolt(3,2, 8,7, 5,8, 12,14);
      bolt(8,7, 12,6, 13,3);
      if (span == 3) bolt(7,10, 4,11, 3,13);
      checkKeys();
    }

    @Override Material material(int i) { return loose.get(i) ? Material.DRIFT : Material.ROCK; }
    @Override String hint(int stage) {
      return stage > 0 ? super.hint(stage) : "Brush the dune • Drill the glass ribs";
    }
  }

  static final class Aftershock extends LightningFormation {
    private static final Aftershock[] BEDS = {new Aftershock(1), new Aftershock(2), new Aftershock(3)};
    static Aftershock size(int span) { return BEDS[span - 1]; }

    private Aftershock(int span) {
      super("aftershock", span, Deposit.FAULTED, List.of(FULGURITE, SPIRED), flash(),
          new Stage(SPIRED, Tool.DRILL, 4, "Drill the blue crossing or the four silver ribs"),
          new Stage(FAULTED, Tool.HAMMER, 4, "Hammer a bright seam for two plates or a gold key for one"));
      join(3,4);
      join(6,7);
      join(8,9);
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double a = Math.abs(u), b = Math.abs(v);
          if (a + b > 13) continue;
          int h = 5 * span + 3;
          if (span == 2 && v > 1) h += 6;
          if (span == 3) h += a < 1.5 ? -7 : u < 0 ? 4 : v > 0 ? 13 : 0;
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false, (y + x / 2) % 6 == 0 ? 0xb55443 : 0x492436);
          boolean seam = a < 1.4 && Math.abs(b - 4) < 1;
          boolean key = Math.abs(a - 4) + Math.abs(b - 4) < 2;
          for (int y = h; y < h + span; y++) {
            put(x,y,z,6 + (u > 0 ? 1 : 0) + (v > 0 ? 2 : 0), seam || key,
                seam ? 0xfcffae : key ? 0xffb431 : 0x9e3830);
            if (seam) junctions.set(grid.at(x,y,z));
          }
          h += span;
          boolean cross = a < 1.6 && b < 1.6;
          int g = cross ? (u < 0 ? 3 : 4) : Math.abs(u - v) < 1.5 ? 3
              : Math.abs(u + v) < 1.5 ? 4 : a > 5 && b < 2 ? u < 0 ? 2 : 5 : 0;
          if (g == 0) continue;
          int rise = span == 1 ? 2 : (g == 2 || g == 5 ? 4 : cross ? 3 : 2) * span;
          for (int y = h; y < h + rise; y++) {
            boolean tip = y == h + rise - 1;
            put(x,y,z,g,tip, tip ? cross ? 0x54edff : 0xdde1ff : 0x573455);
            if (cross && tip) junctions.set(grid.at(x,y,z));
          }
        }
      bolt(3,3, 8,8, 6,9, 13,13);
      bolt(8,8, 12,4);
      checkKeys();
    }
  }

  static final class Tempest extends LightningFormation {
    private static final Tempest[] BEDS = {new Tempest(1), new Tempest(2), new Tempest(3)};
    static Tempest size(int span) { return BEDS[span - 1]; }

    private Tempest(int span) {
      super("tempest", span, Deposit.WHISPERING, List.of(FULGURITE, FROSTBOUND, RIVERBED), flash(),
          new Stage(FROSTBOUND, Tool.DRILL, 4, "Drill the four white ice vents"),
          new Stage(RIVERBED, Tool.BRUSH, 4, "Brush the glowing ends from bank to bank"),
          new Stage(WHISPERING, Tool.HAMMER, 3, "Hammer the glowing pipes from low to high"));
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double a = Math.abs(u), b = Math.abs(v);
          if (a + b > 12.8) continue;
          int h = 5 * span + 3;
          if (span == 2) h += (int) Math.max(0, v + 2);
          if (span == 3) h += (int) (Math.sin(.6 * u + .4 * v) * 4 + v * .6);
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false, (y + (int) (Math.sin(u) * 2)) % 5 == 0 ? 0x7567af : 0x352d57);
          int n = Math.min(2, (int) ((u + 7.5) / 5));
          double pipe = Math.hypot(u + 5 - 5 * n, v);
          if (pipe < 2) {
            int rise = (n + 1) * span + (span == 3 ? n * 2 : 0);
            for (int dy = 0; dy < rise; dy++)
              put(x,h+dy,z,10+n,dy == rise-1,pipe < .85 ? 0x2c1d4d : 0xddab89);
            h += rise;
          }
          int bank = z / (4 * span);
          boolean end = (bank % 2 == 0 ? -u : u) > 5;
          for (int dy = 0; dy < span; dy++)
            put(x,h+dy,z,6+bank,end, end ? 0x86d6ff : bank % 2 == 0 ? 0x516aab : 0x41518c);
          h += span;
          int vent = a > b ? u < 0 ? 2 : 3 : v < 0 ? 4 : 5;
          if (Math.max(a,b) > 4 && Math.min(a,b) < 2) {
            int height = span == 1 ? 1 : span == 2 ? 3 : 4 + (vent == 5 ? 9 : 0);
            for (int dy = 0; dy < height; dy++)
              put(x,h+dy,z,vent,dy == height-1,dy == height-1 ? 0xebffff : 0x3e9cfa);
          }
        }
      bolt(1,8, 8,6, 6,10, 14,8);
      if (span > 1) bolt(8,6, 9,2);
      if (span == 3) bolt(6,10, 8,14);
      checkKeys();
    }

    private int next(BitSet removed) {
      int g = 6;
      while (g < 13 && gone(removed,g)) g++;
      return g;
    }

    @Override boolean valid(BitSet removed) {
      if (!super.valid(removed)) return false;
      for (int g = next(removed) + 1; g < 13; g++) if (gone(removed,g)) return false;
      return true;
    }

    @Override int color(int i, int stage, BitSet removed) {
      return stage >= 3 && target(stage,i) && group(i) == next(removed) ? 0x78ffff : tint[i];
    }

    @Override float phase(SpecimenVolume v, int i, int stage) {
      if (!target(stage,i)) return -1;
      if (stage >= 3)
        for (int g = start[stage]; g < group(i); g++)
          if (v.material(parts[g].nextSetBit(0)) != Material.AIR) return -1;
      return super.phase(v,i,stage);
    }

    @Override Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
      if (stage >= 3 && group(i) != next(removed)) return new Stroke(new BitSet(),0);
      return super.preview(stage, removed, i, face, tool);
    }
  }
}
