package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.GeodeShell.*;

import java.util.List;

/** A crater, a split vent and a breached horseshoe with a lava spill. */
final class CalderaFormation extends FaultBasin {
  private static final CalderaFormation[] BEDS = {
    new CalderaFormation(1), new CalderaFormation(2), new CalderaFormation(3)
  };

  static CalderaFormation size(int span) {
    return BEDS[span - 1];
  }

  private CalderaFormation(int span) {
    super("caldera", span, Deposit.ERODED, List.of(CINDER, BASALT, FAULTED),
        new Stage(CINDER, Tool.HAMMER, 2, "Hammer both orange lips of the crater"),
        new Stage(BASALT, Tool.DRILL, 4, "Drill the four glowing basalt cores"), faults());
    int floor = 5 * span + 3;
    for (int x = 0; x < grid.width(); x++)
      for (int z = 0; z < grid.width(); z++) {
        double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
        double a = Math.abs(u), b = Math.abs(v), r = Math.hypot(u, v);
        boolean spill = span == 3 && v < -3 && a < 1.8;
        double edge = span == 1 ? 7.92 : span == 2 ? 7.6 + .52 * Math.cos(u)
            : 7.35 + .65 * Math.sin(v + u * .6);
        if (r > edge && !spill) continue;
        int h = floor;
        if (r > 6.6 && !spill) h -= (int) ((r - 6.6) * span * 1.6);
        for (int y = 0; y < h; y++) {
          double band = y / (double) span - .45 * Math.sin(u + v * .6);
          int color = lane(x, z) ? 0xc47950 : band < 2 ? 0x211a30 : band < 2.7 ? 0x8e3842
              : band < 4 ? 0x3c2945 : 0x59415f;
          put(x, y, z, 0, false, color);
        }
        if (h == floor) fault(x, z, floor);
        int top = surface(x, z);
        int g = 3 + (u < 0 ? 0 : 1) + (v < 0 ? 0 : 2);
        double pillar = Math.max(Math.abs(a - 3.5), Math.abs(b - 3.5));
        if (pillar < 1.7 && Math.abs(a - 3.5) + Math.abs(b - 3.5) < 2.6) {
          int peak = top + (span == 1 ? 2 : span == 2 ? (u > 0 ? 9 : 4)
              : (v > 0 ? u < 0 ? 18 : 12 : 5));
          for (int y = top; y < peak; y++) {
            boolean core = y == peak - 1 && pillar < .9;
            put(x, y, z, g, core, core ? 0xffe477 : y == peak - 1 ? 0x847292
                : Math.abs(a - 3.5) > 1 ? 0x443652 : 0x271e38);
          }
          top = peak;
        }
        boolean split = span == 2 && a < 1.1;
        if (!spill && (split || r < 4.85 || r > 6.55)) continue;
        int peak = top + (spill ? 1 : span == 1 ? 2 : span == 2 ? 4
            : 2 + (int) ((v + 7) * .5));
        for (int y = top; y < peak; y++) {
          boolean hot = y == peak - 1 || r < 5.35;
          put(x, y, z, u < 0 ? 1 : 2, hot, hot ? (spill ? a : Math.abs(r - 5.65)) < .39
              ? 0xffe363 : 0xff691e : y == peak - 2 ? 0xb72c31 : 0x581e35);
        }
      }
    checkKeys();
  }

  boolean lane(int x, int z) {
    return RegionalCover.lane(x / span, z / span);
  }

  @Override
  String hint(int stage) {
    return stage > 0 ? super.hint(stage) : "Drill the copper lanes • Dark basalt resists the drill";
  }
}
