package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;

/** A bridge ends at two independent gold keys. Removing either bank breaks the link. */
abstract class FaultBasin extends StratifiedFormation {
  FaultBasin(String name, int span, Deposit deposit, List<GeodeShell> layers, Stage... stages) {
    super(name, span, deposit, layers, stages);
    int g = start[faultStage()];
    join(g, g + 1);
    join(g + 2, g + 3);
  }

  private int faultStage() { return deposit == Deposit.CINDER ? 2 : 3; }

  static Stage faults() {
    return new Stage(FAULTED, Tool.HAMMER, 4, "Hammer the cyan bridges for pairs or gold keys for singles");
  }

  final void fault(int x, int z, int floor) {
    int half = 8 * span;
    int g = start[faultStage()] + (x < half ? 0 : 1) + (z < half ? 0 : 2);
    double u = Math.abs(x + .5 - half) / span, v = Math.abs(z + .5 - half) / span;
    if (u > 5.8 || Math.abs(v - 3.5) > 2.25 || u + v > 9.5) return;
    boolean bridge = u <= 2.5 && Math.abs(v - 3.5) <= .8;
    boolean gold = Math.abs(u - 3.5) + Math.abs(v - 3.5) < 1.6;
    for (int y = floor; y < floor + span; y++) {
      boolean top = y == floor + span - 1;
      put(x, y, z, g, top && (bridge || gold), top && gold ? 0xffbd36
          : !top ? 0x37233e : bridge ? 0x417085 : u < 1 ? 0x33273e : 0x695169);
      if (top && bridge) junctions.set(grid.at(x, y, z));
    }
  }

  @Override
  int color(int i, int stage, BitSet removed) {
    if (stage == faultStage() && junctions.get(i) && !gone(removed, partner[group(i)]))
      return 0x57dcff;
    return tint[i];
  }
}
