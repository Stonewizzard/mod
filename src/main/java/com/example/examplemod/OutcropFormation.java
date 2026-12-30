package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;

/** Stand-alone regional deposits. Opening actions belong to the deposit itself.
 * The original sealed recipe has no overlay and remains free of extra layers. */
final class OutcropFormation extends StratifiedFormation {
  private static final java.util.Map<Deposit, OutcropFormation[]> BEDS = new java.util.EnumMap<>(Deposit.class);
  static {
    for (var deposit : List.of(Deposit.PLAIN, Deposit.ERODED, Deposit.DESERT, Deposit.WOODED, Deposit.SALT, Deposit.SHALE))
      BEDS.put(deposit,new OutcropFormation[]{new OutcropFormation(deposit,1),
          new OutcropFormation(deposit,2),new OutcropFormation(deposit,3)});
  }

  static boolean enabled(String name) {
    for (var deposit : BEDS.keySet()) if (deposit.name().equals(name)) return true;
    return MineralFormation.ofDeposit(name,1) != null || TerrainFormation.ofDeposit(name,1) != null;
  }

  static PhysicalFormation named(String kind, int span) {
    for (var beds : BEDS.values()) if (beds[0].kind.equals(kind)) return beds[span-1];
    var bed = MineralFormation.named(kind,span);
    return bed == null ? TerrainFormation.named(kind,span) : bed;
  }

  static PhysicalFormation ofDeposit(String name, int span) {
    for (var entry : BEDS.entrySet())
      if (entry.getKey().name().equals(name)) return entry.getValue()[span-1];
    var bed = MineralFormation.ofDeposit(name,span);
    return bed == null ? TerrainFormation.ofDeposit(name,span) : bed;
  }

  private final BitSet salt = new BitSet();
  private final BitSet loose = new BitSet();
  private final BitSet dense = new BitSet();

  private OutcropFormation(Deposit deposit, int span) {
    super(GeodeShell.regional(deposit).name().toLowerCase(java.util.Locale.ROOT),span,deposit,List.of(),
        deposit == Deposit.WOODED ? new Stage[]{
            new Stage(MOSSY,Tool.BRUSH,1,"Brush a bright root to reveal the braid"),
            new Stage(MOSSY,Tool.NONE,1,"Use a brush or empty hand to call a nearby Rootsnout")
        } : new Stage[0]);
    for (int x = 0; x < grid.width(); x++)
      for (int z = 0; z < grid.width(); z++) {
        double u = (x+.5)/span-8, v = (z+.5)/span-8;
        double a = Math.abs(u), b = Math.abs(v);
        if (a+b > 12.9) continue;
        if (deposit == Deposit.SALT) {
          double r = Math.hypot(u,v);
          if (span > 1 && r > 7.95) continue;
          int h = 5*span+3;
          if (span == 1 && r > 4.6) h += 2;
          if (span == 2 && r > 4.6) h += (int) (7 + 4*Math.cos(Math.atan2(u,v)*6));
          if (span == 3 && r > 4.6 && (a > 3 || v > 0)) h += 4 + (int) (Math.max(0, v+3)*1.7);
          for (int y = 0; y < h; y++) {
            boolean crust = r > 6.6 || y >= h - span || z < span;
            if (crust) salt.set(grid.at(x,y,z));
            put(x,y,z,0,false,crust ? y == h-1 ? 0xfefeff : y%4 == 0 ? 0xa3c5ed : 0xd7f2ff
                : y%5 == 1 ? 0x436ebb : 0x1c4b75);
          }
        }
        if (deposit == Deposit.SHALE) {
          int h = 5*span+3 + (int) ((8-u)*span/3);
          if (span == 2) h += (int) (Math.max(0,6-b));
          if (span == 3) h += b < 1.5 ? -6 : (int) Math.max(0,(b-3)*2);
          for (int y = 0; y < h; y++)
            put(x,y,z,0,false,(y+x/3)%3 == 0 ? 0xd4bee7 : (y+x/3)%3 == 1 ? 0x332e50 : 0x6b6680);
        }
        if (deposit == Deposit.WOODED) {
          int h = 5*span+3;
          if (span == 2) h += (int) Math.max(0, 8 - Math.hypot(u+3,v+1)*1.6);
          if (span == 3) h += (int) Math.max(0, 18 - Math.hypot(a-4,v-2)*4);
          for (int y = 0; y < h; y++) {
            if (y%6 == 5 || a >= 5 || b >= 5) dense.set(grid.at(x,y,z));
            put(x,y,z,0,false,y%6 == 5 ? 0x512d31 : y%3 == 0 ? 0xc27045 : 0x8f4835);
          }
          boolean strand = Math.abs(u-1.5*Math.sin(v)) < 1 || Math.abs(v-1.5*Math.sin(u)) < 1;
          for (int y = h; y <= h + span; y++)
            put(x,y,z,2,true,strand ? 0xe7af58 : y == h+span ? 0x6b953a : 0x496335);
          if (a < 1.6 || Math.abs(v + 2*Math.sin(u)) < 1)
            for (int k = 0; k < span; k++) put(x,h+span+1+k,z,1,true,0xcded6d);
        }
        if (deposit == Deposit.ERODED) {
          boolean lane = RegionalCover.lane(x/span,z/span);
          double r = Math.hypot(a-4.8,b-4.8);
          int peak = span == 1 ? (u < 0 ? 5 : 3) : span == 2 ?
              (u < 0 ? 7 : 15) : (v < 0 ? 7 : u < 0 ? 26 : 17);
          int rise = lane ? 0 : (int) (peak * Math.max(0,Math.min(1,(3.4-r)*.62)));
          int h = span*5 + 3 + rise;
          for (int y = 0; y < h; y++) {
            if (!lane) dense.set(grid.at(x,y,z));
            put(x,y,z,0,false,lane ? 0xf9cf89 : y == h-1 ? 0xe69c71 : y%5 == 1 ? 0x713544
                : y%5 == 2 ? 0xd6805d : 0xb84b39);
          }
        }
        if (deposit == Deposit.DESERT) {
          double wave = u + 1.5 * Math.sin(v*.5);
          double dune = span == 1 ? 2 + Math.cos(wave*1.6)*1.65 :
              span == 2 ? 5 + 4.5 * Math.cos(wave*.88) :
              1 + 18 * Math.max(0,1-Math.abs(v-u*.55+1)/5) + 3*Math.cos(wave*1.2);
          int h = span*5 + 3 + (int) Math.max(0,dune);
          for (int y = 0; y < h; y++) {
            boolean sand = z == 0 && y > 2 || y == h-1 && Math.cos(wave*1.6) > -.36;
            if (sand) loose.set(grid.at(x,y,z));
            put(x,y,z,0,false,sand ? 0xffe5a5 : y%5 == 1 ? 0x974f40 : y%5 == 2 ? 0xe89357 : 0xbc6f45);
          }
        }
        if (deposit == Deposit.PLAIN) {
          double r = Math.hypot(u+1,v-1);
          int h = 5*span+3;
          if (span == 1) h += r < 4 ? 5 : r < 6 ? 3 : 0;
          if (span == 2) h += r < 3 ? 13 : r < 5 ? 8 : r < 7 ? 4 : 0;
          if (span == 3) h += a < 1.8 ? -5 : u < 0 ? (b < 5 ? 11 : 4) : (v > -3 ? 21 : 7);
          for (int y = 0; y < h; y++) {
            boolean hard = a >= 5 || b >= 5 || y >= h-2;
            if (hard) dense.set(grid.at(x,y,z));
            int band = (y + (int) (r*.7)) % 8;
            put(x,y,z,0,false, band == 0 ? 0xffc566 : band <= 2 ? 0xb04431
                : band < 5 ? 0xdc7038 : 0x793132);
          }
        }
      }
    if (deposit == Deposit.WOODED)
      for (int x = 6*span; x < 10*span; x++)
        for (int z = 0; z < span; z++)
          for (int y = 3*span; y < 5*span+2; y++) {
            int i = grid.at(x,y,z);
            // The north fringe is pulled away with the roots.
            if (rock.get(i) && group(i) == 0) {
              group[i] = 1;
              parts[1].set(i);
              keys.set(i);
              tint[i] = 0xcde464;
            }
          }
    checkKeys();
  }

  @Override Stroke preview(int stage, BitSet removed, int i, net.minecraft.core.Direction face, Tool tool) {
    if (deposit == Deposit.WOODED && stage == 2) return new Stroke(new BitSet(),0);
    return super.preview(stage,removed,i,face,tool);
  }

  @Override boolean brushStone(int i) { return salt.get(i); }

  @Override Stroke excavate(SpecimenVolume v, int i, net.minecraft.core.Direction face, Tool tool) {
    return switch (deposit) {
      case SALT -> saltStrike(v,i,face,tool,salt);
      case SHALE -> shaleStrike(v,i,face,tool);
      default -> v.ordinary(i,face,tool);
    };
  }

  boolean compacted(int i) { return dense.get(i); }
  @Override Material material(int i) { return loose.get(i) ? Material.DRIFT : Material.ROCK; }
  @Override String hint(int stage) {
    return switch (deposit) {
      case SALT -> "Brush the white face • Turn to reach more salt";
      case SHALE -> "Hammer the pale seams • Drill for a local cut";
      case PLAIN -> "Hammer compacted clay • Drill beneath the bands";
      case ERODED -> "Drill pale lanes • Hammer the clay spires";
      case DESERT -> "Brush loose crests • Drill the exposed ribs";
      default -> super.hint(stage);
    };
  }
}
