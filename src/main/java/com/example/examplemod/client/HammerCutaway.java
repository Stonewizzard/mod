package com.example.examplemod.client;

import com.example.examplemod.FieldGuideNavigation;
import com.example.examplemod.HammerLesson;
import com.example.examplemod.SpecimenVolume;
import net.minecraft.core.Direction;

/** Two overhead sections through the same ledge. Each tint is the hammer's actual cut mask. */
final class HammerCutaway {
  private static final int WHITE = 0xfffff6db;
  private static final SpecimenVolume.Stroke FRONT = preview(Direction.NORTH);
  private static final SpecimenVolume.Stroke SIDE = preview(Direction.EAST);

  static boolean visible(FieldGuideNavigation nav) {
    return nav.selected() != null && nav.selected().id().equals("read_the_edge") && nav.section() == 0;
  }

  private static SpecimenVolume.Stroke preview(Direction face) {
    return HammerLesson.EXAMPLE.preview(HammerLesson.EDGE, face, SpecimenVolume.Tool.HAMMER);
  }

  static void draw(ExcavationScreenView.Canvas c) {
    panel(c, 116, "Front", FRONT, true);
    panel(c, 249, "Side", SIDE, false);
  }

  private static void panel(ExcavationScreenView.Canvas c, int left, String label,
      SpecimenVolume.Stroke stroke, boolean front) {
    boolean risky = stroke.damage() > 0;
    int accent = risky ? 0xffee704d : 0xffffd66a;
    int shaded = risky ? 0xffa93f2a : 0xffc18a29;
    c.fill(left, 96, 128, 67, 0xff463628);
    c.fill(left + 1, 97, 126, 65, 0xff252728);
    c.fill(left + 1, 97, 126, 13, risky ? 0xff702e26 : 0xff205046);
    c.fill(left + 1, 97, 3, 13, accent);
    c.text(label, left + 9, 100, WHITE);
    String cost = risky ? "-" + stroke.damage() + " condition" : "Safe";
    c.text(cost, left + 122 - c.textWidth(cost), 100, WHITE);

    int origin = left + 9;
    for (int z = 0; z <= 5; z++) {
      for (int x = 2; x <= 12; x++) {
        int cell = SpecimenVolume.cell(x, SpecimenVolume.y(HammerLesson.EDGE), z);
        var material = HammerLesson.EXAMPLE.material(cell);
        if (material == SpecimenVolume.Material.AIR) continue;
        int u = origin + (x - 2) * 10;
        int v = 112 + z * 8;
        boolean hit = stroke.cells().get(cell);
        int color = hit ? shaded : switch (material) {
          case ROCK -> (x + z) % 3 == 0 ? 0xffa5744c : 0xff966844;
          case DUST -> 0xfff6d491;
          case CRYSTAL -> 0xff4d98a9;
          default -> 0xffd78f43;
        };
        c.fill(u, v, 10, 8, 0xff563d2c);
        c.fill(u, v, 9, 7, color);
        c.fill(u, v, 9, 1, hit ? accent : 0x52fff2c9);
        if (material == SpecimenVolume.Material.DUST) {
          c.fill(u + 2, v + 2, 2, 1, 0xffbb8445);
          c.fill(u + 6, v + 4, 1, 2, 0xffd89f59);
          // The first pale grain on this row is just behind the red overhang.
          if (risky && x == 6 && z == 3) {
            c.fill(u + 3, v, 3, 4, 0xff83291c);
            c.fill(u + 3, v + 5, 3, 2, 0xff83291c);
          }
        }
        if (hit) c.fill(u + 2, v + 2, 5, 3, accent);
      }
    }

    // Arrow and white rim meet on exactly one face, even in the narrowest GUI.
    int x = origin + (SpecimenVolume.x(HammerLesson.EDGE) - 2) * 10;
    int y = 112 + SpecimenVolume.z(HammerLesson.EDGE) * 8;
    if (front) {
      c.fill(x, y - 1, 10, 2, WHITE);
      c.fill(x + 4, y - 15, 2, 8, accent);
      for (int i = 0; i < 5; i++) c.fill(x + i, y - 8 + i, 10 - i * 2, 1, accent);
    } else {
      c.fill(x + 8, y, 2, 8, WHITE);
      c.fill(x + 16, y + 3, 11, 2, accent);
      for (int i = 0; i < 4; i++) c.fill(x + 12 + i, y + 3 - i, 1, 2 + i * 2, accent);
    }
  }

  private HammerCutaway() {}
}
