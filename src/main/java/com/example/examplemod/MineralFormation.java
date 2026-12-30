package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/** Deposits whose removable surface is part of the original regional puzzle. */
final class MineralFormation extends StratifiedFormation {
  private static final java.util.Map<Deposit,MineralFormation[]> BEDS = new java.util.EnumMap<>(Deposit.class);
  static {
    for (var deposit : List.of(Deposit.MICA,Deposit.FAULTED,Deposit.FROSTBOUND,Deposit.RIVERBED,
        Deposit.AMBER,Deposit.BASALT,Deposit.CINDER,Deposit.WHISPERING,Deposit.BROOD,
        Deposit.MIRROR,Deposit.ORBIT,Deposit.VOID,Deposit.STARFALL))
      BEDS.put(deposit,new MineralFormation[]{new MineralFormation(deposit,1),
          new MineralFormation(deposit,2),new MineralFormation(deposit,3)});
  }

  static MineralFormation ofDeposit(String name, int span) {
    for (var entry : BEDS.entrySet())
      if (entry.getKey().name().equals(name)) return entry.getValue()[span-1];
    return null;
  }

  static MineralFormation named(String kind, int span) {
    for (var beds : BEDS.values()) if (beds[0].kind.equals(kind)) return beds[span-1];
    return null;
  }

  private static Stage[] stages(Deposit d) {
    var mica = new Stage(MICA,Tool.BRUSH,1,"Brush the bright ring from the outside in");
    var bank = BrineFormation.bend();
    return switch (d) {
      case MIRROR, ORBIT, VOID -> new Stage[0];
      case STARFALL -> new Stage[]{new Stage(STARFALL,Tool.HAMMER,3,"Hammer the three linked stars"),
          new Stage(STARFALL,Tool.NONE,1,"Orbit ray ready • Creative empty hand stands in")};
      case MICA -> new Stage[]{mica,mica,mica,mica};
      case FAULTED -> new Stage[]{new Stage(FAULTED,Tool.HAMMER,4,"Hammer a gold key or a glowing bridge")};
      case FROSTBOUND -> new Stage[]{new Stage(FROSTBOUND,Tool.DRILL,4,"Drill the four bubbles horizontally")};
      case RIVERBED -> new Stage[]{bank,bank,bank,new Stage(RIVERBED,Tool.BRUSH,1,"Brush the last bank")};
      case AMBER -> new Stage[]{new Stage(AMBER,Tool.BRUSH,2,"Brush both golden resin bands"),
          new Stage(AMBER,Tool.NONE,1,"Sapwing landing ready • Creative empty hand stands in")};
      case BASALT -> new Stage[]{new Stage(BASALT,Tool.DRILL,8,"Drill hot cores from above • Hammer silver collars")};
      case CINDER -> new Stage[]{new Stage(CINDER,Tool.HAMMER,4,"Hammer a rim • Drill its floor to cool the far side")};
      case WHISPERING -> new Stage[]{new Stage(WHISPERING,Tool.HAMMER,3,"Hammer the glowing pipe from low to high")};
      case BROOD -> new Stage[]{new Stage(BROOD,Tool.DRILL,1,"Drill down into the gold nest"),
          new Stage(BROOD,Tool.DRILL,3,"Drill a gold side vent • Creative can lift the open lip")};
      default -> throw new IllegalArgumentException(d.name());
    };
  }

  private MineralFormation(Deposit d, int span) {
    super(GeodeShell.regional(d).name().toLowerCase(java.util.Locale.ROOT),span,d,List.of(),stages(d));
    if (d == Deposit.FAULTED) { join(1,2); join(3,4); }
    if (d == Deposit.RIVERBED) for (int g = 1; g < 4; g++) partner[g] = g+1;
    for (int x = 0; x < grid.width(); x++)
      for (int z = 0; z < grid.width(); z++) {
        double u = (x+.5)/span-8, v = (z+.5)/span-8;
        double a = Math.abs(u), b = Math.abs(v), r = Math.hypot(a,b);
        if (a+b > 12.8) continue;
        int h = 5*span+3;
        if (d == Deposit.MIRROR) {
          if (span > 1 && r > 7.9) continue;
          double rim = Math.max(0,1-Math.abs(r-6)/2);
          h += span == 1 ? (int)(4*rim) : span == 2 ? (int)(rim*(5+10*a/6))
              : (int)(rim*(a > 2 ? 12 + 12*b/6 : 0));
          for (int y = 0; y < h; y++) {
            boolean glass = r < 4 || b >= 6 && a < 2 || a >= 6 && b < 2;
            put(x,y,z,0,false,glass ? y%6 == 2 ? 0xb2ffff : 0x3895ad
                : y == h-1 ? 0xe4cdff : y%6 == 2 ? 0x9958b8 : 0x423267);
          }
        }
        if (d == Deposit.ORBIT) {
          if (span > 1 && r > 7.9) continue;
          boolean halo = r > 5.25 && r < 7.25;
          if (r < 3) h += (int)((3-r)*span*1.6);
          if (halo) h += span == 1 ? 2 : span == 2 ? (a < 1 || b < 1 ? 0 : 9)
              : (int)(4+17*Math.pow(Math.cos(2*Math.atan2(u,v)),2));
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false,y == h-1 && r < 2 ? 0x87ffef : halo && y == h-1 ? 0xf5baff
                : y%6 == 0 ? 0xb064cd : halo ? 0x79359d : 0x332451);
        }
        if (d == Deposit.VOID) {
          int dx = x/4, dz = z/4;
          int lift = span == 1 ? (dx==1 || dx==2 ? 1 : 0) : span == 2 ? Math.abs(dx-dz)/2 :
              Math.min(6,Math.max(0,Math.abs(dx-5)+Math.abs(dz-5)-3));
          h += 4*lift;
          for (int y = 0; y < h; y++) {
            int i = grid.at(x,y,z);
            put(x,y,z,0,false,island(i) ? y%4 == 3 ? 0xadffdc : 0x579a99
                : y%4 == 3 ? 0x67467b : 0x271e42);
          }
        }
        if (d == Deposit.STARFALL) {
          if (span > 1 && r > 7.9) continue;
          rock(x,z,h,0x242240,0x413d75);
          double north = Math.hypot(u,v+4), south = Math.hypot(a-4,v-3);
          int g = north < south ? 1 : u < 0 ? 2 : 3;
          double delta = g == 1 ? a : Math.abs(a-4), along = g == 1 ? Math.abs(v+4) : Math.abs(v-3);
          int roof = h + span + (int)(span==1 ? r*.3 : span==2 ? Math.max(0,5+v) : Math.max(0,2.2*(v+4)+a*.55));
          boolean line = Math.abs(a-(v+4)*4/7)<.45 && v<3 || Math.abs(v-3)<.45 && a<4;
          for (int y = h; y < roof; y++)
            put(x,y,z,4,true,y == roof-1 && line ? 0x66beff : y%4 == 0 ? 0x704598 : 0x41346d);
          if (delta+along < 2.6 && Math.min(delta,along)<.88)
            for (int k = 0; k < span + (int)(span*Math.max(0,2-delta-along)); k++)
              put(x,roof+k,z,g,true,k < span ? 0xffb349 : 0xfffbaa);
        }
        if (d == Deposit.AMBER) {
          if (span > 1 && r > 7.8) continue;
          rock(x,z,h,0x7a3635,0x9d4931);
          int landing = 14*span;
          int edge = a < 2.6 && b < 2.6 ? landing : Math.max(h+1,landing-(int)(Math.max(0,r-2.5)*span));
          for (int y = h; y < edge; y++)
            put(x,y,z,3,true,y == edge-1 ? 0xffaf45 : y%4 == 1 ? 0xe98523 : 0xb55221);
          double arc = a - 4 - .8*Math.sin(v);
          if (Math.abs(arc) < 1.38 && b < 5.7) {
            int top = Math.min(16*span,edge + (span == 1 ? 2 : span == 2 ? 4 : (int)(5 + b*2)));
            for (int y = edge; y < top; y++)
              put(x,y,z,u < 0 ? 1 : 2,true,y == top-1 ? 0xfff49e : 0xf48820);
          }
        }
        if (d == Deposit.BASALT) {
          int g = 1 + (u > 0 ? 1 : 0) + (v > 0 ? 2 : 0);
          double dist = Math.max(Math.abs(a-4),Math.abs(b-4));
          if (span == 3 && a < 1) h -= 5;
          rock(x,z,h,0x242436,0x443952);
          if (dist > 3.1 || Math.abs(a-4)+Math.abs(b-4) > 4.6) continue;
          int high = h + (span == 1 ? g : span == 2 ? (g%2==0 ? 5 : 12) : g*5);
          for (int y = h; y < high; y++)
            put(x,y,z,g+4,y == high-1,y == high-1 ? 0xc1d3ee : y%5 == 0 ? 0x5c566a : 0x333044);
          for (int k = 0; k < span; k++)
            put(x,high+k,z,g,dist < 1.65,dist < .8 ? 0xffec73 : dist < 1.65 ? 0xff6c20 : 0x776783);
        }
        if (d == Deposit.CINDER) {
          if (span > 1 && r > 7.8) continue;
          if (span == 3 && u > 2) h += 6;
          rock(x,z,h,0x442437,0xa64430);
          int g = u < 0 ? 1 : 2;
          for (int dy = 0; dy < span; dy++)
            put(x,h+dy,z,g+2,true,r < 3 ? 0xff8e34 : 0xc24428);
          if (r > 4) {
            int rise = span == 1 ? 3 : span == 2 ? (int) (8 + v*.8)
                : (int) (4 + 15*Math.max(0,Math.cos(Math.atan2(u,v)*5)));
            for (int k = 0; k < rise; k++)
              put(x,h+span+k,z,g,true,k == rise-1 ? 0xffcc3a : k%5 == 1 ? 0xff611e : 0x8a2430);
          }
        }
        if (d == Deposit.WHISPERING) {
          if (span == 3 && b > 3) h -= 5;
          rock(x,z,h,0x453449,0x84646b);
          int g = Math.min(3,1 + (int)((u+7.5)/5));
          double pipe = Math.hypot(u+10-5*g, v - (span==1 ? 0 : span==2 ? (g-2)*3 : g==2 ? -3 : 3));
          if (pipe < 2.4) {
            int rise = span == 1 ? g*2 : span == 2 ? g*5 : g*8;
            for (int k = 0; k < rise; k++)
              put(x,h+k,z,g,k == rise-1,pipe < .9 ? 0x33283d :
                  k == rise-1 ? 0x76e2e9 : k%4 == 0 ? 0xc89475 : 0xeac49a);
          }
        }
        if (d == Deposit.BROOD) {
          int lip = 12*span;
          rock(x,z,h,0x4f2432,0x823438);
          boolean mouth = a > 5 && b < 2;
          int height = lip + (r < 2 ? 1 : r < 5 ? 3*span : 2*span);
          if (span == 2 && v > 3) height += 2;
          if (span == 3 && v > 3 && a < 4) height += 3;
          boolean throat = v < -1.5 && a < 1.6 - v*.38;
          if (throat) height = Math.max(h+1,lip+(int)((v+1.5)*span));
          if (span == 3 && v < -3 && !throat) height -= (int)(span*(a-2));
          for (int y = h; y < height; y++) {
            int g = r < 2 && y >= lip ? 1 : mouth && y >= lip ? u < 0 ? 2 : 3 : 4;
            boolean key = g == 1 ? y == height-1 : mouth && a > 7 && y >= lip-1;
            put(x,y,z,g,key,key ? 0xffd04f : throat && (y==height-1 || a<.9) ? 0xff9634 : y == height-1 ? 0xde5033 : y%4 == 0 ? 0x722c34 : 0x96382c);
          }
        }
        if (d == Deposit.MICA) {
          double scallop = Math.cos(8*Math.atan2(u,v));
          if (r > (span == 1 ? 8.8 : 7.55 + .42*scallop)) continue;
          int g = Math.max(1,4-(int)(r/2));
          if (span == 3) h += (int) Math.max(0, v*1.7);
          rock(x,z,h,0x572854,0x9c437c);
          int rise = span == 1 ? g : span == 2 ? 1 + g*3 : 4 + (int) ((1+scallop)*(5-g)*1.6);
          for (int k = 0; k < rise; k++)
            put(x,h+k,z,g,k == rise-1,k == rise-1 ? g%2 == 1 ? 0xe85f99 : 0xffbfa6 : 0xa74581);
        }
        if (d == Deposit.FAULTED) {
          int g = 1 + (u > 0 ? 1 : 0) + (v > 0 ? 2 : 0);
          if (span == 2) h += 4*(g-1);
          if (span == 3) h += u*v > 0 ? 13 : 0;
          int line = (int) (Math.abs(u + v*.35)*span);
          int depth = line <= span && a > 1 ? 4*span : 0;
          if (span == 1) h += 4;
          rock(x,z,h-depth,0x632f30,0xb25437);
          boolean bridge = a < 1.4 && Math.abs(b-4) < 1.2;
          double dist = Math.hypot(a-4,b-4);
          int top = h + span + (int) Math.max(0,(2.3-dist)*span);
          for (int y = h-depth; y < top; y++) {
            boolean key = y == top-1 && (dist < 1.6 || bridge);
            put(x,y,z,g,key,key ? bridge ? 0xfffc9a : 0xffab21 : y < h ? 0xff5f23 : 0x8f443d);
            if (key && bridge) junctions.set(grid.at(x,y,z));
          }
        }
        if (d == Deposit.FROSTBOUND) {
          int g = a > b ? u < 0 ? 1 : 2 : v < 0 ? 3 : 4;
          boolean vent = Math.max(a,b) > 6 && Math.min(a,b) < 1.4;
          if (span == 3 && b > 3 && a > 2) h += 6;
          rock(x,z,h,0x123164,0x345ba5);
          double spire = span == 1 ? 5-r*.55 : span == 2 ? 12-2*Math.hypot(a-3,v)
              : 19-3*Math.hypot(a-4,b-3);
          int rise = 2*span + (int) Math.max(0,spire);
          for (int k = 0; k < rise; k++)
            put(x,h+k,z,g,vent,vent ? 0xedffff : k == rise-1 ? 0x85d9ff :
                k%4 == 0 ? 0x2c6fcf : 0x389aeb);
        }
        if (d == Deposit.RIVERBED) {
          int g = 1 + z/(4*span);
          if (span == 1) h += g;
          if (span == 2) h += Math.abs(g-2)*5;
          if (span == 3) h += (int) Math.max(0, (a-2)*3 + v*.6);
          rock(x,z,h,0x394760,0x947c64);
          double along = g%2 == 1 ? u : -u;
          boolean end = along < -3.7 || along > 4.5;
          boolean link = along < -3.7 && g < 4;
          int rise = 1 + (int) (span * (1+Math.sin(u+g)));
          for (int k = 0; k < rise; k++) {
            put(x,h+k,z,g,end,end ? link ? 0x53ffda : 0x74b8db : (z/span)%4 == 2 ? 0x35b7ca : 0x857562);
            if (link) junctions.set(grid.at(x,h+k,z));
          }
        }
      }
    checkKeys();
  }

  private void rock(int x, int z, int h, int base, int stripe) {
    for (int y = 0; y < h; y++) put(x,y,z,0,false,y%5 == 0 ? stripe : base);
  }

  @Override int color(int i, int stage, BitSet removed) {
    if (deposit == Deposit.WHISPERING && target(stage,i))
      return group(i) == note(removed) ? 0x97ffff : 0x835f63;
    if (deposit == Deposit.CINDER && group(i) >= 1 && group(i) <= 2 && gone(removed,5-group(i))) return 0x71ccff;
    if (target(stage,i) && (deposit == Deposit.RIVERBED || deposit == Deposit.MICA)) return 0xfffbae;
    return tint[i];
  }

  @Override Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
    if (deposit == Deposit.FROSTBOUND && face.getAxis() == Direction.Axis.Y)
      return new Stroke(new BitSet(),0);
    int g = group(i);
    if (!target(stage,i) || tool == Tool.NONE) return new Stroke(new BitSet(),0);
    boolean hit = switch (deposit) {
      case BASALT -> g <= 4 ? tool == Tool.DRILL && face == Direction.UP : tool == Tool.HAMMER && gone(removed,g-4);
      case CINDER -> g <= 2 ? tool == Tool.HAMMER : tool == Tool.DRILL && gone(removed,g-2);
      case WHISPERING -> tool == Tool.HAMMER && note(removed) == g;
      case BROOD -> tool == Tool.DRILL && (g == 1 && face == Direction.UP
          || g == 2 && face == Direction.WEST || g == 3 && face == Direction.EAST);
      default -> false;
    };
    if (hit) {
      var cuts = (BitSet)parts[g].clone();
      if (deposit == Deposit.CINDER && g <= 2 && gone(removed,5-g)) cuts.or(parts[g+2]);
      return new Stroke(cuts,0);
    }
    return switch (deposit) {
      case BASALT, CINDER, WHISPERING, BROOD -> new Stroke(new BitSet(),0);
      default -> super.preview(stage,removed,i,face,tool);
    };
  }

  private int note(BitSet removed) { return !gone(removed,1) ? 1 : !gone(removed,2) ? 2 : 3; }

  @Override boolean valid(BitSet removed) {
    if (!super.valid(removed)) return false;
    if (deposit == Deposit.BASALT || deposit == Deposit.CINDER) {
      int count = deposit == Deposit.BASALT ? 4 : 2;
      for (int g = 1; g <= count; g++) if (gone(removed,g+count) && !gone(removed,g)) return false;
    }
    if (deposit == Deposit.BROOD && gone(removed,4) && (!gone(removed,2) || !gone(removed,3))) return false;
    return deposit != Deposit.WHISPERING || ((!gone(removed,2) || gone(removed,1))
        && (!gone(removed,3) || gone(removed,2)));
  }

  @Override float phase(SpecimenVolume v,int i,int stage) {
    if (deposit == Deposit.ORBIT) return orbitPhase(v,i);
    if (deposit == Deposit.WHISPERING && stage > 0)
      for (int g = 1; g < group(i); g++)
        if (v.material(parts[g].nextSetBit(0)) != Material.AIR) return -1;
    return super.phase(v,i,stage);
  }

  @Override boolean brushStone(int i) { return deposit == Deposit.VOID && island(i); }

  @Override String hint(int stage) {
    return switch (deposit) {
      case MIRROR -> "Drill opposite exposed faces together";
      case ORBIT -> "Hammer the top for echoes • Side blows stay local";
      case VOID -> "Brush mint islands • Drill the dark gaps";
      default -> super.hint(stage);
    };
  }

  @Override Stroke excavate(SpecimenVolume v,int i,Direction face,Tool tool) {
    return switch (deposit) {
      case MIRROR -> mirrorStrike(v,i,face,tool);
      case ORBIT -> orbitStrike(v,i,face,tool);
      case VOID -> islandStrike(v,i,face,tool);
      default -> v.ordinary(i,face,tool);
    };
  }

  boolean ready(SpecimenVolume v) {
    if (!v.layerActive()) return false;
    var removed = BitSet.valueOf(v.cuts());
    return switch (deposit) {
      case STARFALL -> gone(removed,1) && gone(removed,2) && gone(removed,3);
      case AMBER -> gone(removed,1) && gone(removed,2);
      case BROOD -> gone(removed,1) && (gone(removed,2) || gone(removed,3));
      default -> false;
    };
  }

  boolean lip(SpecimenVolume v,int i,Direction side) {
    if (side.getAxis() != Direction.Axis.X || group(i) != 4 || !keys.get(i)) return false;
    boolean west = side == Direction.WEST;
    return (west ? x(i) == 0 : x(i) == grid.width()-1)
        && gone(BitSet.valueOf(v.cuts()),west ? 2 : 3);
  }

  SpecimenVolume release(SpecimenVolume v) {
    if (!ready(v)) return v;
    var removed = BitSet.valueOf(v.cuts());
    for (int g = 1; g < parts.length; g++) removed.or(parts[g]);
    return new SpecimenVolume(v.physical,removed);
  }
}
