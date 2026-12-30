package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

/** Keep the draw in RegionalStudies. The immutable caps use the original 16-column
 * pattern coordinates over the actual deposit skyline, up to the section ceiling. */
final class RolledFormation extends PhysicalFormation {
  static final String MARKER = "examplemod:rolled_geode";
  private static final int CAP = 32;
  final PhysicalFormation base;
  private final int first;
  private final BitSet sheets = new BitSet();

  static boolean eligible(Deposit deposit) {
    return switch (deposit) {
      case AMBER, BROOD, WOODED, STARFALL -> false;
      default -> true;
    };
  }

  static RolledFormation load(CompoundTag data,int span) {
    var layers=RegionalStudies.parseLayers(data.getStringOr("Layers",""));
    var base=OutcropFormation.ofDeposit(data.getStringOr("Deposit","PLAIN"),span);
    if (layers.isEmpty() || base==null || !eligible(base.deposit)) return null;
    return new RolledFormation(base,layers);
  }

  RolledFormation(PhysicalFormation base,List<GeodeShell> layers) {
    super("layered",base.span,base.parts.length+8*layers.size(),base.deposit,layers);
    this.base=base;
    first=base.parts.length;
    rock.or(base.rock);
    keys.or(base.keys);
    System.arraycopy(base.group,0,group,0,group.length);
    System.arraycopy(base.tint,0,tint,0,tint.length);
    for (int g=1;g<first;g++) parts[g].or(base.parts[g]);
    for (int x=0;x<grid.width();x++)
      for (int z=0;z<grid.width();z++) {
        int bottom=base.surface(x,z);
        if (bottom==0 || bottom+layers.size()>grid.height()) continue;
        int u=x/span,w=z/span;
        for (int n=layers.size()-1;n>=0;n--) {
          var shell=layers.get(n);
          int g=first+8*n+GeodeLayers.group(shell,u,w);
          boolean key=GeodeLayers.key(shell,u,w);
          int y=bottom+layers.size()-1-n;
          int tone=key ? 3 : (u/3+w/3+g)%3==0 ? 0 : 1;
          put(x,y,z,g,key,shell.bandColor(tone));
          sheets.set(grid.at(x,y,z));
        }
      }
    // A peak or a notch can remove the normal key. Mark a surviving patch instead.
    for (int g=first;g<parts.length;g++)
      if (!parts[g].isEmpty() && !parts[g].intersects(keys)) {
        int i=parts[g].nextSetBit(0);
        keys.set(i);
        tint[i]=layers.get((g-first)/8).bandColor(3);
      }
  }

  private int level(int g) {
    int n=(g-first)/8;
    return CAP+8*n+switch (layers.get(n)) {
      case MICA, RIVERBED, WHISPERING -> (g-first)%8;
      default -> 0;
    };
  }

  boolean capped(BitSet removed) { return stage(removed)>=CAP; }

  @Override int stage(BitSet removed) {
    for (int g=first;g<parts.length;g++)
      if (!parts[g].isEmpty() && !removed.get(parts[g].nextSetBit(0))) return level(g);
    return base.stage(removed);
  }

  @Override boolean valid(BitSet removed) {
    int active=stage(removed);
    for (int g=first;g<parts.length;g++) {
      if (!parts[g].intersects(removed)) continue;
      if (active>=CAP && level(g)>active) return false;
      var left=(BitSet)parts[g].clone();
      left.andNot(removed);
      if (!left.isEmpty()) return false;
    }
    var lower=(BitSet)removed.clone();
    lower.andNot(sheets);
    return active>=CAP ? lower.isEmpty() : base.valid(lower);
  }

  @Override GeodeShell shell(int stage) {
    return stage<CAP ? base.shell(stage) : layers.get((stage-CAP)/8);
  }

  @Override String hint(int stage) {
    return stage<CAP ? base.hint(stage) : "Layer "+(1+(stage-CAP)/8)+"/"+layers.size()+" • "+
        GeodeLayers.pattern(shell(stage)).hint();
  }

  private boolean target(int stage,int i) {
    return sheets.get(i) && keys.get(i) && level(group(i))==stage;
  }

  @Override boolean brushTarget(int stage,int i) {
    return stage<CAP ? base.brushTarget(stage,i) : target(stage,i) && GeodeLayers.pattern(shell(stage)).tool()==Tool.BRUSH;
  }

  @Override Stroke preview(int stage,BitSet removed,int i,Direction face,Tool tool) {
    if (stage<CAP) return base.preview(stage,removed,i,face,tool);
    var cuts=new BitSet();
    if (target(stage,i) && GeodeLayers.pattern(shell(stage)).tool()==tool) {
      int g=group(i);
      cuts.or(parts[g]);
      if (shell(stage)==GeodeShell.TUFA) {
        int q=(g-first)%8;
        cuts.or(parts[g-q+(q^1)]);
        cuts.or(parts[g-q+(q^2)]);
        cuts.andNot(removed);
      }
    }
    return new Stroke(cuts,0);
  }

  @Override float phase(SpecimenVolume v,int i,int stage) {
    return stage<CAP ? base.phase(v,i,stage) : target(stage,i) ? (group(i)-first)%8/8f : -1;
  }
  @Override int color(int i,int stage,BitSet removed) {
    if (!sheets.get(i)) return base.color(i,stage<CAP ? stage : 0,removed);
    return target(stage,i) ? 0xfff2ab : keys.get(i) ? layers.get((group(i)-first)/8).bandColor(2) : tint[i];
  }
  @Override Material material(int i) { return sheets.get(i) ? Material.ROCK : base.material(i); }
  @Override boolean brushStone(int i) { return !sheets.get(i) && base.brushStone(i); }
  @Override Stroke excavate(SpecimenVolume v,int i,Direction face,Tool tool) {
    return base.excavate(v,i,face,tool);
  }
}
