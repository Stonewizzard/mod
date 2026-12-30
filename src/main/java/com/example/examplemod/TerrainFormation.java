package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/** Surface-directed cuts in the final ten regional deposits. */
final class TerrainFormation extends ReefEdgeFormation {
  private static final java.util.Map<Deposit,TerrainFormation[]> BEDS = new java.util.EnumMap<>(Deposit.class);
  static {
    for (var d : List.of(Deposit.REEDED, Deposit.CORAL, Deposit.HONEYCOMB, Deposit.TUFA,
        Deposit.DRIPSTONE, Deposit.BOG, Deposit.PETRIFIED, Deposit.FULGURITE, Deposit.LODESTONE, Deposit.MYCELIAL))
      BEDS.put(d,new TerrainFormation[]{new TerrainFormation(d,1), new TerrainFormation(d,2), new TerrainFormation(d,3)});
  }

  static TerrainFormation ofDeposit(String name,int span) {
    for (var e : BEDS.entrySet()) if (e.getKey().name().equals(name)) return e.getValue()[span-1];
    return null;
  }

  static TerrainFormation named(String kind,int span) {
    for (var beds : BEDS.values()) if (beds[0].kind.equals(kind)) return beds[span-1];
    return null;
  }

  private static Stage[] stages(Deposit d) {
    return switch (d) {
      case CORAL -> new Stage[]{fans()};
      case DRIPSTONE -> new Stage[]{new Stage(DRIPSTONE,Tool.HAMMER,4,"Hammer the pale necks from the side")};
      case BOG -> new Stage[]{new Stage(BOG,Tool.DRILL,1,"Drill the low turquoise outlet"),
          new Stage(BOG,Tool.BRUSH,1,"Brush the top mud layer"),
          new Stage(BOG,Tool.BRUSH,1,"Brush the middle mud layer"),
          new Stage(BOG,Tool.BRUSH,1,"Brush the last mud layer")};
      case MYCELIAL -> new Stage[]{new Stage(MYCELIAL,Tool.BRUSH,12,"Brush the pale wall spores below the caps")};
      default -> new Stage[0];
    };
  }

  private final BitSet marks = new BitSet();

  private TerrainFormation(Deposit d,int span) {
    super(GeodeShell.regional(d).name().toLowerCase(java.util.Locale.ROOT),span,d,List.of(),stages(d));
    for (int x = 0; x < grid.width(); x++)
      for (int z = 0; z < grid.width(); z++) {
        double u = (x+.5)/span-8, v = (z+.5)/span-8;
        double a = Math.abs(u), b = Math.abs(v), r = Math.hypot(u,v);
        if (a+b > 12.9) continue;
        int h = 5*span+3;
        if (d == Deposit.REEDED) {
          int row = z/4, col = x/4;
          int rise = span == 1 ? 2+(row+col)%3 : span == 2 ? 2+row*2
              : 2+Math.abs(col-5)*3+row/2;
          boolean tube = reed(x,z);
          h += rise + (tube ? 1 : -1);
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false,tube ? y == h-1 ? 0xffff95 : 0xead04e : y%5 == 0 ? 0x9bb737 : 0x566427);
        }
        if (d == Deposit.CORAL) {
          if (span == 2) h += v > 3 ? 7 : 0;
          if (span == 3 && b > 2.5) h += (int)(4+Math.max(0,v)*1.2);
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false,a < 1.6 ? 0x4aa9c8 : y%5==2 ? 0x6a67b9 : 0x43447d);
        }
        if (d == Deposit.HONEYCOMB) {
          boolean comb = RegionalChallenge.comb(x,z);
          int column = column(x,z);
          int tiers = span == 1 ? 0 : span == 2 ? column%2 : Math.abs(column-4)/2;
          h = (span+tiers)*6 + (comb ? 3 : 5);
          for (int y = 0; y < h; y++) {
            int i = grid.at(x,y,z);
            boolean honey = RegionalChallenge.nectar(i);
            if (honey) marks.set(i);
            put(x,y,z,0,false,honey ? y%3 == 2 ? 0xffff80 : 0xffc028 : comb ? 0x753624
                : y%6 == 4 ? 0xffb331 : 0xbc5c1b);
          }
        }
        if (d == Deposit.TUFA) {
          if (span > 1 && r > 7.8) continue;
          double peak = span == 1 ? 5-.65*r : span == 2 ? 13-3*Math.hypot(u-2,v+2) :
              22-4*Math.hypot(a-4,v+2);
          h += (int)Math.max(0,peak) + (x/5+z/5)%3;
          for (int y = 0; y < h; y++) {
            int i = grid.at(x,y,z);
            put(x,y,z,0,false,pore(i) ? 0x1d3a3d : y == h-1 ? 0xdbfc9f : y%5==1 ? 0x559275 : 0x91b887);
          }
        }
        if (d == Deposit.DRIPSTONE) {
          int g = 1+(u>0 ? 1 : 0)+(v>0 ? 2 : 0);
          double radius = Math.hypot(a-4,b-4);
          if (span == 3 && a < 1.6) h -= 6;
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false,y%5==1 ? 0xcf835a : 0x774139);
          int rise = span == 1 ? 4+g : span == 2 ? (g%2==0 ? 9 : 17) : 11+g*4;
          for (int k = 0; k < rise; k++) {
            boolean neck = k < span;
            double width = neck ? 1.3 : 2.9*(rise-k)/(rise-span)+.25;
            if (radius <= width)
              put(x,h+k,z,g,neck,neck ? 0xfff4af : k%4==1 ? 0xf8bb85 : 0xb26146);
          }
        }
        if (d == Deposit.BOG) {
          if (z < span) {
            if (a < 1.8) for (int y = 1; y < 4*span; y++) put(x,y,z,1,z==0,0x63ffda);
            continue;
          }
          boolean creek = Math.abs(u - Math.sin((v+7)*.6)) < 1.25;
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false,creek && z == span ? 0x60b6a3 : y%4 == 1 ? 0x595535 : 0x36322b);
          int bank = span == 1 ? (a>5 ? 3 : 0) : span == 2 ? (int)Math.max(0,(u-3)*2) :
              (int)Math.max(0, (a-3)*3 + v*.6);
          for (int k = 0; k < 3+bank; k++)
            put(x,h+k,z,k < 2 ? 4-k : 2,true,creek ? 0x6eceaf : k==2+bank ? 0xa5a849 :
                k%4 == 0 ? 0x787133 : 0x4d482e);
        }
        if (d == Deposit.PETRIFIED) {
          if (span > 1 && a+b > 11.5) continue;
          h += span == 1 ? (r<5 ? 5 : 2) : span == 2 ? (int)(12-a*1.4)
              : b < 1 ? 0 : v > 0 ? 10 : 21;
          for (int y = 0; y < h; y++) {
            boolean alongX = y/3%2==0;
            double end = alongX ? a : b;
            int band = (int)((alongX ? b : a)*span)%4;
            put(x,y,z,0,false,end>5.3 ? band==0 ? 0xc16a38 : 0xffc671 :
                y%3 == 0 ? 0x5c2925 : band == 0 ? 0xaf5835 : 0x863121);
          }
        }
        if (d == Deposit.FULGURITE) {
          h += span == 1 ? (int)(7-a*.8) : span == 2 ? (int)(16-b*1.6) :
              (int)(24-2*Math.hypot(a,b-5));
          for (int y = 0; y < h; y++) {
            int fork = Math.abs(3-y%7);
            int offset = Math.min(x,grid.width()-1-x);
            int axis = 8*span-1-offset;
            boolean bolt = (z%8==0 || z==grid.width()-1) && (axis==fork || y%7==3 && axis<4);
            if (bolt) marks.set(grid.at(x,y,z));
            put(x,y,z,0,false,bolt ? 0xfffc7d : y%7==3 ? 0x8469af : 0x4c4467);
          }
        }
        if (d == Deposit.LODESTONE) {
          int rise = span == 1 ? 5 : span == 2 ? (u < 0 ? 16 : 10) : (int)(26-2*b);
          boolean pole = a > 4.5 && (span < 3 || b > 1.4);
          if (pole) h += rise;
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false,a > 7 || pole && y > h-2*span ? 0xf57562 :
                y%6 == 1 ? 0x84879d : y==h-1 ? 0xb1acbb : 0x363450);
        }
        if (d == Deposit.MYCELIAL) {
          int g = 1+(u>0 ? 1 : 0)+(v>0 ? 2 : 0);
          int dx = Math.min(x,grid.width()-1-x), dz = Math.min(z,grid.width()-1-z);
          int center = 4*span;
          double radius = Math.hypot(dx-center,dz-center);
          for (int y = 0; y < h; y++) {
            boolean spore = dz == 0 && Math.abs(dx-center) < 2*span && y >= h-3*span;
            put(x,y,z,spore ? g : 0,spore,spore ? 0xfff3ca : y%5==1 ? 0x8a4a65 : 0x532838);
          }
          int stem = span==1 ? 4 : span==2 ? (g%2==0 ? 10 : 6) : 4*g+2;
          if (dx == center && dz < center) {
            int high = dz == 0 ? h : h+2;
            for (int y = h; y <= high; y++) {
              int part = dz == 0 || y == h && dz == 1 ? g : dz == 1 && y == h+1 ? g+4 : g+8;
              put(x,y,z,part,part==g+4,0xffdfb7);
            }
          }
          if (radius < span*.8)
            for (int k = 0; k < stem; k++) put(x,h+k,z,g+8,false,0xe1bcad);
          if (radius < span*3.2) {
            int high = h+stem+(int)(Math.sqrt(10.24*span*span-radius*radius)*.8);
            for (int y = h+stem; y<=high; y++)
              put(x,y,z,g+8,dx==center && dz==center && y==high,
                  y==high && (dx==center && dz==center || (dx*3+dz*5)%11==0) ? 0xffefe0 : y==h+stem ? 0x9f415e : 0xe386a4);
          }
        }
      }
    if (d == Deposit.CORAL) {
      fan(1,span==1 ? 6 : 5,2,span==1 ? 6 : span==2 ? 14 : 19,-1);
      fan(2,span==1 ? 10 : 11,14,span==1 ? 8 : span==2 ? 11 : 17,1);
    }
    checkKeys();
  }

  @Override Stroke preview(int stage,BitSet removed,int i,Direction face,Tool tool) {
    var cut = new BitSet();
    if (deposit == Deposit.DRIPSTONE && face.getAxis() == Direction.Axis.Y ||
        deposit == Deposit.BOG && face != (stage==1 ? Direction.NORTH : Direction.UP))
      return new Stroke(cut,0);
    if (deposit != Deposit.MYCELIAL) return super.preview(stage,removed,i,face,tool);
    if (!target(stage,i)) return new Stroke(cut,0);
    int g = group(i);
    if (g <= 4 && tool==Tool.BRUSH) {
      cut.or(parts[g]);
      if (!gone(removed,g+4)) {
        cut.or(parts[g+4]);
        cut.or(parts[g+8]);
      }
    } else if (g>4 && g<=8 && tool==Tool.DRILL && face==(g<7 ? Direction.NORTH : Direction.SOUTH))
      cut.or(parts[g]);
    else if (g>8 && tool==Tool.BRUSH && gone(removed,g-4)) cut.or(parts[g]);
    return new Stroke(cut,0);
  }

  @Override boolean valid(BitSet removed) {
    if (!super.valid(removed)) return false;
    if (deposit==Deposit.MYCELIAL)
      for (int g=1;g<=4;g++)
        if ((gone(removed,g) || gone(removed,g+8)) && !gone(removed,g+4)) return false;
    return true;
  }

  private static int column(int x,int z) { return (x+3*(z/6%2))/6; }

  @Override boolean brushStone(int i) { return deposit==Deposit.HONEYCOMB && marks.get(i); }

  @Override Stroke excavate(SpecimenVolume v,int i,Direction face,Tool tool) {
    if (v.material(i)==Material.ROCK && marks.get(i)) {
      if (deposit==Deposit.HONEYCOMB) {
        var cells = new BitSet();
        if (tool==Tool.BRUSH)
          for (int j=marks.nextSetBit(0);j>=0;j=marks.nextSetBit(j+1))
            if (v.material(j)==Material.ROCK && y(j)/3<=y(i)/3 && z(i)/6==z(j)/6 &&
                column(x(i),z(i))==column(x(j),z(j))) cells.set(j);
        return new Stroke(cells,0);
      }
      if (deposit==Deposit.FULGURITE && tool==Tool.HAMMER) return discharge(v,i);
    }
    return switch (deposit) {
      case REEDED -> reedStrike(v,i,face,tool);
      case TUFA -> poreStrike(v,i,face,tool);
      case PETRIFIED -> grainStrike(v,i,face,tool);
      case LODESTONE -> poleStrike(v,i,face,tool);
      default -> v.ordinary(i,face,tool);
    };
  }

  private Stroke discharge(SpecimenVolume v,int start) {
    var cuts = new BitSet();
    var queue = new ArrayDeque<Integer>();
    queue.add(start);
    while (!queue.isEmpty()) {
      int i = queue.removeFirst();
      if (i<0 || cuts.get(i) || !marks.get(i) || v.material(i)!=Material.ROCK) continue;
      cuts.set(i);
      for (var side : Direction.Plane.HORIZONTAL) queue.add(v.adjacent(i,side));
      for (int dx=-1;dx<=1;dx++) queue.add(grid.at(x(i)+dx,y(i)-1,z(i)));
    }
    return new Stroke(cuts,0);
  }

  @Override String hint(int stage) {
    return switch (deposit) {
      case REEDED -> "Drill down the yellow tubes for a deep bore";
      case HONEYCOMB -> "Brush high honey pockets • Drill dark wax";
      case TUFA -> "Drill dark pores for crossing tunnels";
      case PETRIFIED -> "Drill the pale ends • Grain turns every three pixels";
      case FULGURITE -> "Hammer high on a yellow vein • Gaps stop the flash";
      case LODESTONE -> "Drill from east or west for a straight bore • Other faces fork";
      default -> super.hint(stage);
    };
  }
}
