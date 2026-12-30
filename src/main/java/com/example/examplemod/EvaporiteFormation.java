package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/** Salt flowers above converging dunes and intersecting tufa channels. */
final class EvaporiteFormation extends StratifiedFormation {
  private static final EvaporiteFormation[] BEDS = {
    new EvaporiteFormation(1), new EvaporiteFormation(2), new EvaporiteFormation(3)
  };
  private final BitSet sand = new BitSet();

  static EvaporiteFormation size(int span) {
    return BEDS[span - 1];
  }

  private EvaporiteFormation(int span) {
    super("evaporite", span, Deposit.DESERT, List.of(SALT, RIPPLED, TUFA),
        new Stage(SALT, Tool.BRUSH, 1, "Brush the white salt flowers"),
        new Stage(RIPPLED, Tool.BRUSH, 4, "Brush the blue saddles for pairs or a golden crest for one"),
        new Stage(TUFA, Tool.DRILL, 4, "Drill a dark pore to open its row and column"));
    join(2, 3);
    join(4, 5);
    for (int x = 0; x < grid.width(); x++)
      for (int z = 0; z < grid.width(); z++) {
        double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
        double r = Math.hypot(u, v);
        if (r > (span == 1 ? 8.65 : 7.8)) continue;
        int h = 5 * span + 3;
        if (span == 2 && u > 1) h += 4;
        if (span == 3 && r > 5 && (v > 0 || Math.abs(u) > 4)) h += (int) ((r - 5) * 3.4);
        for (int y = 0; y < h; y++) {
          boolean loose = y == h - 1 && (z / span + x / (3 * span)) % 4 == 1
              || z < 2 * span && y > 2 && y % 4 == 0;
          if (loose) sand.set(grid.at(x, y, z));
          put(x, y, z, 0, false, loose ? 0xffe5a5 : (y + x / 4) % 5 < 2 ? 0xa34f35 : 0xd68647);
        }
        int g = 6 + (u < 0 ? 0 : 1) + (v < 0 ? 0 : 2);
        double a = Math.abs(Math.abs(u) - 4), b = Math.abs(Math.abs(v) - 4);
        boolean pore = a + b < 1.5;
        for (int k = 0; k < span; k++)
          put(x, h + k, z, g, pore, pore ? 0x48353c : a < 1 || b < 1 ? 0xfbd08b : 0xa96840);
        h += span;
        double ridge = Math.abs(Math.abs(v) - 4);
        boolean crest = Math.abs(ridge - 2) < .9;
        boolean saddle = Math.abs(u) < 1.5 && ridge < .9;
        int high = h + (int) (span * (crest ? 1.8 : 1));
        for (int y = h; y < high; y++) {
          boolean top = y == high - 1;
          put(x, y, z, 2 + z / (4 * span), top && (crest || saddle),
              top && saddle ? 0x56e4ec : crest ? 0xffca63 : 0xec9041);
          if (top && saddle) junctions.set(grid.at(x, y, z));
        }
      }
    if (span == 1) bloom(8, 8, 5);
    else if (span == 2) {
      bloom(10, 11, 7);
      bloom(20, 20, 9);
    } else {
      bloom(11, 25, 9);
      bloom(25, 36, 10);
      bloom(36, 20, 8);
      bloom(24, 10, 5);
    }
    checkKeys();
  }

  private void bloom(int cx, int cz, int radius) {
    for (int x = cx - radius; x <= cx + radius; x++)
      for (int z = cz - radius; z <= cz + radius; z++) {
        double angle = Math.atan2(x - cx, z - cz);
        double d = Math.hypot(x - cx, z - cz) / radius;
        double limit = .83 + .17 * Math.cos(6 * angle);
        int h = surface(x, z);
        if (h == 0 || d > limit || d < .26) continue;
        int top = Math.min(grid.height(), h + 1 + (int) (span * 2.5 * d * limit));
        for (int y = h; y < top; y++)
          put(x, y, z, 1, true, y == top - 1 ? 0xfff8ed : 0xf5adb0);
      }
  }

  @Override Material material(int i) { return sand.get(i) ? Material.DRIFT : Material.ROCK; }

  @Override String hint(int stage) {
    return stage > 0 ? super.hint(stage) : "Brush the loose sand • Drill the ribs";
  }

  @Override
  Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
    var cut = super.preview(stage, removed, i, face, tool);
    if (stage == 3 && cut.changes()) {
      for (int g = 6; g < 10; g++)
        if ((group(i) - 6 ^ g - 6) != 3 && !gone(removed, g)) cut.cells().or(parts[g]);
    }
    return cut;
  }
}
