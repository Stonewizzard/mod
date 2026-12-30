package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/** The low plug projects from the front wall. A top bore cannot open it. */
final class MarshFormation extends StratifiedFormation {
  private static final MarshFormation[] MARSH = {
    new MarshFormation(1), new MarshFormation(2), new MarshFormation(3)
  };

  static MarshFormation size(int span) {
    return MARSH[span - 1];
  }

  private MarshFormation(int span) {
    super("saltmarsh", span, Deposit.BOG, List.of(SALT, REEDED),
        new Stage(SALT, Tool.BRUSH, 1, "Brush white salt from the reed heads"),
        new Stage(REEDED, Tool.DRILL, 4, "Drill down the yellow stalks • Follow the leaves to the drain"),
        new Stage(BOG, Tool.DRILL, 1, "Drill the low turquoise outlet from the bank"),
        new Stage(BOG, Tool.BRUSH, 1, "Brush the top layer of mud"),
        new Stage(BOG, Tool.BRUSH, 1, "Brush away the last silt"));
    for (int x = 0; x < grid.width(); x++)
      for (int z = span; z < grid.width(); z++) {
        double u = Math.abs((x + .5) / span - 8), v = (z + .5) / span;
        if (u + Math.abs(v - 8) > 12.8) continue;
        int floor = 6 * span + 2;
        if (span > 1 && v > 7 && u > 2) floor += (int) ((v - 7) * .4 * span);
        if (span == 3 && v > 9 && u < 1.7) continue;
        for (int y = 0; y < floor; y++) {
          boolean vein = z == span && u < .7 || y == floor - 2 && u > 6;
          put(x, y, z, 0, false, vein ? 0x8fca64 : y < floor / 2 ? 0x303541 : 0x495443);
        }
        put(x, floor, z, 8, true, 0x70482d);
        boolean leaf = u < .65 || Math.abs(v - 2 - u) < .65 || Math.abs(v - 7 - u) < .65;
        put(x, floor + 1, z, 7, true, leaf ? 0xbbe05d : 0x397568);
      }
    for (int x = 6 * span; x < 10 * span; x++)
      for (int z = 0; z < span; z++)
        for (int y = span; y < 4 * span; y++)
          put(x, y, z, 6, z == 0, y == 2 * span ? 0x93fff6 : 0x13aaa9);
    for (int k = 0; k < 4; k++) {
      int x = (2 + k * 4) * span, z = (k == 0 || k == 3 ? 6 : 10) * span;
      reed(k + 2, x, z, span == 1 ? 3 + k % 2 : span * (3 + (k * 3) % 4));
      if (span > 1) reed(k + 2, x - span, z + 2 * span, 3 * span);
      if (span == 3) reed(k + 2, x + span, z - 2 * span, k == 1 ? 20 : 7);
    }
    checkKeys();
  }

  private void reed(int g, int x, int z, int rise) {
    int floor = surface(x, z);
    if (floor == 0) return;
    int top = Math.min(grid.height() - 2, floor + rise);
    for (int dx = 0; dx < span; dx++)
      for (int dz = 0; dz < span; dz++) {
        for (int y = surface(x + dx, z + dz); y < top; y++)
          put(x + dx, y, z + dz, g, y == top - 1, y >= top - span ? 0xffcc47
              : y % 4 == 0 ? 0x456430 : 0x8da838);
        put(x + dx, top, z + dz, 1, true, 0xf6fff2);
      }
    for (int n = 1; n <= 2 * span; n++) {
      int y = floor + 1 + n / 2;
      put(x, y, z - n, g, false, 0xbed854);
      put(x, y + 1, z - n, g, false, 0x679644);
    }
  }

  @Override
  Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
    if (stage == 2 && face != Direction.UP || stage == 3 && face != Direction.NORTH
        || stage >= 4 && face != Direction.UP) return new Stroke(new BitSet(), 0);
    return super.preview(stage, removed, i, face, tool);
  }
}
