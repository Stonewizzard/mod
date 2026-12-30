package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.List;

/** Four gravel bars winding around a salt pan, stepped cascade and split falls. */
final class BrineFormation extends StratifiedFormation {
  private static final BrineFormation[] BEDS = {
    new BrineFormation(1), new BrineFormation(2), new BrineFormation(3)
  };

  static BrineFormation size(int span) {
    return BEDS[span - 1];
  }

  private static Stage bend() {
    return new Stage(RIVERBED, Tool.BRUSH, 1, "Brush the wide turquoise inlet for two bars or the thin end for one");
  }

  private BrineFormation(int span) {
    super("brine", span, Deposit.RIVERBED, List.of(SALT),
        new Stage(SALT, Tool.BRUSH, 1, "Brush the white salt crust"),
        bend(), bend(), bend(), new Stage(RIVERBED, Tool.BRUSH, 1, "Brush either end of the last bank"));
    for (int g = 2; g <= 4; g++) partner[g] = g + 1;
    for (int z = 0; z < grid.width(); z++) {
      int bar = z / (4 * span);
      double v = (z + .5) / span - 8;
      int inset = (int) (span * (.4 + .065 * v * v));
      int left = inset, right = grid.width() - 1 - inset;
      for (int x = left; x <= right; x++) {
        double u = (x + .5) / span - 8;
        int bank = Math.min(x - left, right - x);
        int rise = span == 1 ? bar : span == 2 ? bar * 3 : bar * 5;
        int h = 5 * span + 3 + rise;
        if (span == 3 && Math.abs(u) < 1.6 && v > 0) h -= bar * 4;
        if (bank < span) h -= span;
        for (int y = 0; y < h; y++) {
          int line = (y + (int) (1.3 * Math.sin(u) + v * .3) + 10) % 10;
          put(x, y, z, 0, false, line < 2 ? 0x318b94 : line < 6 ? 0x193c59 : 0x245e74);
        }
        int along = bar % 2 == 0 ? x - left : right - x;
        boolean inlet = along < 2 * span;
        boolean key = inlet || along >= right - left - span + 1;
        int top = h + span + (bank < span ? span : 0);
        for (int y = h; y < top; y++) {
          boolean end = y == top - 1 && key;
          put(x, y, z, 2 + bar, end, end ? 0x43ffed : (z / span) % 4 == 1 ? 0x3fc1d2
              : (x / 3 + z / 2) % 2 == 0 ? 0x52698a : 0x394a60);
          if (end && inlet && bar < 3) junctions.set(grid.at(x, y, z));
        }
        int crust = bank < 2 * span ? span + 1 : z % (4 * span) == 0 ? 1 : 0;
        if (span == 3 && v > 3 && bank < 3 * span) crust += bank / 3 + 3;
        for (int dy = 0; dy < crust; dy++)
          put(x, top + dy, z, 1, true, dy == crust - 1 ? 0xf4ffff : 0x9be1ee);
      }
    }
    checkKeys();
  }
}
