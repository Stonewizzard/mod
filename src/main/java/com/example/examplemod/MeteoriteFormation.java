package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/** Three fallen stars over a faulted impact basin. The cinder halves cool independently. */
final class MeteoriteFormation extends FaultBasin {
  private static final MeteoriteFormation[] BEDS = {
    new MeteoriteFormation(1), new MeteoriteFormation(2), new MeteoriteFormation(3)
  };

  static MeteoriteFormation size(int span) {
    return BEDS[span - 1];
  }

  private MeteoriteFormation(int span) {
    super("meteorite", span, Deposit.CINDER, List.of(STARFALL, FAULTED),
        new Stage(STARFALL, Tool.HAMMER, 3, "Hammer the three fallen stars"), faults(),
        new Stage(CINDER, Tool.HAMMER, 4, "Hammer a rim • Drill its gold floor to cool the opposite rim"));
    int floor = span * 5 + 3;
    for (int x = 0; x < grid.width(); x++)
      for (int z = 0; z < grid.width(); z++) {
        double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
        double r = Math.hypot(u, v);
        if (span == 1 ? r > 8.65 : r > 7.76 + .28 * Math.sin(u * 1.4 + v)) continue;
        int h = floor - (int) (Math.max(0, r - 6.6) * span * 1.6);
        for (int y = 0; y < h; y++) {
          double band = y / (double) span + .4 * u + .6 * Math.sin(v);
          put(x, y, z, 0, false, band < 2 ? 0x211a35 : band < 2.8 ? 0xa83433
              : band < 4.3 ? 0x41203e : 0x342a50);
        }
        if (h != floor) continue;
        int bank = u < 0 ? 0 : 1;
        for (int y = h; y < h + span; y++)
          put(x, y, z, 10 + bank, y == h + span - 1, Math.abs(v) < 1 ? 0xffe779 : 0xe58132);
        h += span;
        if (r >= 4.46) {
          for (int y = h; y < h + span; y++)
            put(x, y, z, 8 + bank, true, r < 5.3 ? 0xff5c24 : 0x9d2732);
          h += span;
        }
        fault(x, z, h);
      }
    star(1, 8, 5, span == 1 ? 2 : span == 2 ? 7 : 5);
    star(2, 4, 10, span == 1 ? 3 : span == 2 ? 5 : 12);
    star(3, 11, 11, span == 1 ? 2 : span == 2 ? 11 : 20);
    checkKeys();
  }

  private void star(int g, int x, int z, int length) {
    int cx = x * span, cz = z * span;
    int y0 = surface(cx, cz);
    for (int dy = 0; dy <= length; dy++) {
      int bend = span == 1 ? 0 : (int) (.31 * dy) * (g == 2 ? -1 : 1);
      int radius = Math.max(0, 2 * span - dy * 2 * span / length);
      for (int dx = -radius; dx <= radius; dx++)
        for (int dz = -radius; dz <= radius; dz++) {
          if (Math.abs(dx) + Math.abs(dz) > radius) continue;
          int xx = cx + bend + dx, zz = cz + dz;
          int base = dy == 0 ? surface(xx, zz) : y0 + dy;
          if (base == 0) continue;
          for (int y = base; y <= y0 + dy; y++) {
            boolean key = dy == length || dy <= length / 2 && (dx == 0 || dz == 0);
            put(xx, y, zz, g, key, key ? 0xffed88 : dy > length / 2 ? 0xff7620
                : Math.abs(dx) + Math.abs(dz) == radius ? 0xbf303c : 0x674786);
          }
        }
    }
  }

  @Override
  boolean valid(BitSet removed) {
    if (!super.valid(removed)) return false;
    for (int g = 8; g <= 9; g++)
      if (gone(removed, g + 2) && !gone(removed, g)) return false;
    return true;
  }

  @Override
  int color(int i, int stage, BitSet removed) {
    int g = group(i);
    if (stage == 3 && (g == 8 || g == 9) && gone(removed, 19 - g)) return 0x95eaff;
    return super.color(i, stage, removed);
  }

  @Override
  Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
    if (stage != 3) return super.preview(stage, removed, i, face, tool);
    var cells = new BitSet();
    int g = group(i);
    if (target(stage, i)) {
      if (g >= 10 && tool == Tool.DRILL && gone(removed, g - 2)) cells.or(parts[g]);
      if (g < 10 && tool == Tool.HAMMER) {
        cells.or(parts[g]);
        if (gone(removed, 19 - g)) cells.or(parts[g + 2]);
      }
    }
    return new Stroke(cells, 0);
  }
}
