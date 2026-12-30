package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/** Hopper crystals on a tilted slate shelf. A hammer follows the selected seam through rock only. */
final class HaliteFormation extends StratifiedFormation {
  private static final HaliteFormation[] BEDS = {
    new HaliteFormation(1), new HaliteFormation(2), new HaliteFormation(3)
  };

  static HaliteFormation size(int span) {
    return BEDS[span - 1];
  }

  private HaliteFormation(int span) {
    super("halite", span, Deposit.SHALE, List.of(SALT),
        new Stage(SALT, Tool.BRUSH, 1, "Brush the white edges of the pink salt crystals"));
    int w = grid.width();
    for (int x = 0; x < w; x++)
      for (int z = 0; z < w; z++) {
        int edge = Math.min(z, w - 1 - z);
        if (Math.min(x, w - 1 - x) + edge < 3 * span) continue;
        int h = 6 * span + 2 + (w - x) / 3;
        if (span == 2 && z > w / 2) h += 4;
        if (span == 3 && z > w / 2) h += 6;
        if (span == 3 && Math.abs(z - w / 2) < 3 && x > w / 2) h -= 10;
        for (int y = 0; y < h; y++) {
          int layer = (y + x / 3) % 3;
          put(x, y, z, 0, false, layer == 0 ? 0xbccce4 : layer == 1 ? 0x38344e : 0x695876);
        }
      }
    switch (span) {
      case 1 -> crystal(8, 8, 4, 3);
      case 2 -> {
        crystal(9, 21, 6, 8);
        crystal(18, 10, 5, 5);
        crystal(25, 21, 4, 3);
      }
      case 3 -> {
        crystal(12, 32, 8, 13);
        crystal(31, 35, 6, 8);
        crystal(38, 12, 6, 7);
        crystal(24, 10, 5, 3);
        crystal(9, 14, 4, 6);
      }
    }
    checkKeys();
  }

  private void crystal(int cx, int cz, int radius, int rise) {
    int top = Math.min(grid.height(), surface(cx, cz) + rise);
    for (int x = cx - radius; x <= cx + radius; x++)
      for (int z = cz - radius; z <= cz + radius; z++) {
        int edge = radius - Math.max(Math.abs(x - cx), Math.abs(z - cz));
        int bottom = surface(x, z);
        if (bottom == 0) continue;
        int high = Math.max(bottom + 1, top - edge / 2);
        for (int y = bottom; y < high; y++) {
          boolean rim = y == high - 1 && edge % 2 == 0;
          put(x, y, z, 1, rim, rim ? 0xfff8e7 : y == high - 1 ? 0xf4a1a1
              : x == cx + radius ? 0xaf5875 : 0xe3879b);
        }
      }
  }

  @Override
  String hint(int stage) {
    return stage > 0 ? super.hint(stage) : "Hammer a pale diagonal seam or drill a narrow bore";
  }

  @Override
  Stroke excavate(SpecimenVolume v, int i, Direction face, Tool tool) {
    int seam = y(i) + x(i) / 3;
    if (tool != Tool.HAMMER || seam % 3 != 0 || v.material(i) != Material.ROCK)
      return v.ordinary(i, face, tool);
    var cuts = new BitSet();
    for (int x = 0; x < grid.width(); x++)
      for (int z = 0; z < grid.width(); z++) {
        int j = grid.at(x, seam - x / 3, z);
        if (v.material(j) == Material.ROCK) cuts.set(j);
      }
    return new Stroke(cuts, 0);
  }
}
