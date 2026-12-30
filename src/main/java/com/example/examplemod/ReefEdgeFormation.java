package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

abstract class ReefEdgeFormation extends StratifiedFormation {
  ReefEdgeFormation(String kind, int span, Deposit deposit, List<GeodeShell> layers, Stage... stages) {
    super(kind,span,deposit,layers,stages);
  }

  static Stage fans() {
    return new Stage(CORAL, Tool.BRUSH, 2, "Brush the two pink fan tips");
  }

  final void fan(int g, int cx, int cz, int height, int lean) {
    int root = surface(cx * span,cz * span);
    for (int dy = 0; dy < height; dy++) {
      int radius = 1 + dy * 3 * span / height;
      int tip = cx * span + lean * dy / 4;
      for (int x = tip - radius; x <= tip + radius; x++) {
        boolean cleft = dy > height * .53 && (Math.abs(x-tip) + span/2) % (2*span) == span;
        if (cleft) continue;
        for (int z = cz * span - span; z < cz * span + span; z++) {
          int y = root + dy;
          boolean key = dy >= height - span;
          int base = dy == 0 ? surface(x,z) : y;
          for (int j = base; j <= y; j++)
            put(x,j,z,g,key,key ? 0xffc5e6 : dy > height/2 ? 0xf8578f : 0xb64577);
        }
      }
    }
  }

  static final class Atoll extends ReefEdgeFormation {
    private static final Atoll[] BEDS = {new Atoll(1), new Atoll(2), new Atoll(3)};
    static Atoll size(int span) { return BEDS[span - 1]; }
    private final BitSet salt = new BitSet();

    private Atoll(int span) {
      super("atoll",span,Deposit.SALT,List.of(CORAL),fans());
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
          double r = Math.hypot(u,v);
          if (r > (span == 1 ? 8.65 : 7.95)) continue;
          int h = 5 * span + 3;
          if (span > 1 && r < 3.5) h -= span;
          if (r > 4.5 && (span < 3 || v > -3 || Math.abs(u) > 3))
            h += span == 1 ? 1 : span == 2 ? 4 : (int) (8 + v * .85);
          for (int y = 0; y < h; y++) {
            boolean white = r > 5.9 || r > 4 && y >= h - span;
            if (white) salt.set(grid.at(x,y,z));
            put(x,y,z,0,false,white ? (x+y+z)%6 == 0 ? 0xbdeaff : 0xf3ffff
                : y == h-1 ? 0x29ded9 : y%4 == 0 ? 0x338590 : 0x28516b);
          }
        }
      fan(1,3,9,span == 3 ? 14 : 4*span,1);
      fan(2,13,9,span == 2 ? 5 : 4*span,-1);
      checkKeys();
    }

    @Override String hint(int stage) {
      return stage > 0 ? super.hint(stage) : "Brush white salt from each visible face";
    }

    @Override boolean brushStone(int i) { return salt.get(i); }

    @Override Stroke excavate(SpecimenVolume v, int i, Direction face, Tool tool) {
      if (v.material(i) != Material.ROCK || !salt.get(i)) return v.ordinary(i,face,tool);
      var cut = new BitSet();
      if (tool == Tool.BRUSH)
        for (int j = salt.nextSetBit(0); j >= 0; j = salt.nextSetBit(j+1))
          if (v.material(j) == Material.ROCK && (j == i || v.visibleFrom(j, face))) cut.set(j);
      return new Stroke(cut,0);
    }
  }

  static final class Lagoon extends ReefEdgeFormation {
    private static final Lagoon[] BEDS = {new Lagoon(1), new Lagoon(2), new Lagoon(3)};
    static Lagoon size(int span) { return BEDS[span - 1]; }

    private Lagoon(int span) {
      super("lagoon",span,Deposit.RIVERBED,List.of(CORAL),fans(),
          BrineFormation.bend(),BrineFormation.bend(),BrineFormation.bend(),BrineFormation.bend());
      for (int g = 3; g < 6; g++) partner[g] = g + 1;
      for (int z = 0; z < grid.width(); z++) {
        int bank = z / (4*span);
        double v = (z+.5)/span - 8;
        int shore = (int) (v*v*.054*span);
        int far = grid.width()-1-shore;
        for (int x = shore; x <= far; x++) {
          double u = (x+.5)/span - 8;
          int h = 5*span + 3;
          if (span == 2) h += (int) Math.max(0, 7 - Math.abs(u+4-v*.4)*2);
          if (span == 3) h += (int) Math.max(0,(Math.abs(u)-3)*2.5+v*.55);
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false, y%4 == 0 ? 0x2f4675 : y < h/2 ? 0x216181 : 0x1687aa);
          int along = bank % 2 == 0 ? x-shore : far-x;
          boolean wide = along < span*2;
          boolean end = wide || along > far-shore-span;
          for (int k = 0; k < span; k++) {
            put(x,h+k,z,3+bank,end,end ? 0x97ffdb : bank%2 == 0 ? 0x36bebe : 0x467ea4);
            if (wide && bank < 3) junctions.set(grid.at(x,h+k,z));
          }
        }
      }
      fan(1,4,6,span*4,span == 3 ? -1 : 0);
      fan(2,12,11,span*5,span == 3 ? 1 : 0);
      checkKeys();
    }
  }

  static final class Nacre extends ReefEdgeFormation {
    private static final Nacre[] BEDS = {new Nacre(1), new Nacre(2), new Nacre(3)};
    static Nacre size(int span) { return BEDS[span - 1]; }

    private static Stage band() {
      return new Stage(MICA,Tool.BRUSH,1,"Brush the bright pearl rings from outside inward");
    }

    private Nacre(int span) {
      super("nacre",span,Deposit.MIRROR,List.of(CORAL,MICA),fans(),band(),band(),band(),band());
      int[] colors = {0xe979ac,0xf5d7fb,0x7cdbf9,0xfff6dc};
      for (int x = 0; x < grid.width(); x++)
        for (int z = 0; z < grid.width(); z++) {
          double u = (x+.5)/span-8, v = (z+.5)/span-8;
          double r = Math.hypot(u,v);
          double flute = Math.cos(Math.atan2(u,v) * 12);
          if (r > (span == 1 ? 8.65 : 7.55 + flute*.44)) continue;
          int h = 5*span + 3;
          if (span == 2) h += (int) Math.max(0, v + 2 + flute*2);
          if (span == 3) h += (int) Math.max(0, (Math.abs(u)-3)*3 + v + flute*2);
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false, y%4 == 0 ? 0xb685ca : y%4 == 1 ? 0x453668 : 0x695c99);
          int n = Math.max(0,3-(int)(r/2));
          int rise = 1 + (int) Math.max(0,(2-r)*span);
          for (int k = 0; k < rise; k++) put(x,h+k,z,3+n,true,colors[n]);
        }
      fan(1,4,9,span*4,1);
      fan(2,12,9,span*4,-1);
      checkKeys();
    }

    @Override String hint(int stage) {
      return stage > 0 ? super.hint(stage) : "Drill the shell • Check the reflected cut";
    }

    @Override Stroke excavate(SpecimenVolume v, int i, Direction face, Tool tool) {
      return mirrorStrike(v,i,face,tool);
    }
  }
}
