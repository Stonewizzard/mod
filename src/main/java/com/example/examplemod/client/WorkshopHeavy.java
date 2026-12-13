package com.example.examplemod.client;

import com.example.examplemod.WorkshopKind;

/** Formed refinery frames. All distances are pixels relative to the center of the tray floor.
 * The front is negative z. Leave the sluices, bowl mouths, hanging grips and tool tray clear. */
final class WorkshopHeavy {
  private static final int SOOT = 0x25212a, FRAME = 0x3a3b43, IRON = 0x65656b, EDGE = 0x969086;
  private static final int UMBER = 0x683827, COPPER = 0xb86134, BRONZE = 0xd38842, GOLD = 0xf2be68;
  private static final int TEAL = 0x24565a, JADE = 0x48867d, MINT = 0x8bc2a0, IVORY = 0xffdd92;

  private WorkshopHeavy() {}

  static void build(WorkshopMesh m, WorkshopKind kind, boolean hot, boolean cold, float time) {
    if (kind == WorkshopKind.FOUNDRY) {
      hearth(m, hot);
      reservoir(m, -1, hot, time);
      reservoir(m, 1, cold, time);
    } else if (kind == WorkshopKind.STILL) {
      retort(m);
      column(m, time);
    }
  }

  /** A stepped plinth on four boots. The lower hot and cold jackets are visible in gaps
   * between the staves. Each carries its own smaller, independently framed header tank. */
  private static void reservoir(WorkshopMesh m, int side, boolean charged, float time) {
    int x = side * 80;
    int shell = side < 0 ? COPPER : TEAL;
    int lip = side < 0 ? BRONZE : MINT;
    int glass = side < 0 ? 0xa44123 : 0x216aa4;
    int liquid = side < 0 ? 0xff6318 : 0x389fdf;
    int glint = side < 0 ? 0xffd554 : 0x9ff7ff;
    for (int a : new int[] {-1, 1}) {
      for (int b : new int[] {-1, 1}) {
        int fx = x + 16 * a, fz = 16 * b;
        m.box(SOOT, fx - 6, 0, fz - 6, fx + 6, 2, fz + 6);
        m.box(IRON, fx - 5, 2, fz - 5, fx + 5, 4, fz + 5);
        m.box(FRAME, fx - 4, 4, fz - 4, fx + 4, 7, fz + 4);
        m.beam(shell, fx, 5, fz, x + a * 12, 14, b * 12, 4);
      }
    }
    m.drum(FRAME, x, 0, 2, 5, 22);
    m.drum(BRONZE, x, 0, 5, 6, 21.5F);
    m.drum(charged ? glass : SOOT, x, 0, 6, 12, 20);
    if (charged) {
      m.drum(liquid, x, 0, 6, 10, 20.2F);
      m.glow(glint, x - 8, 9, -20.4F, x + 8, 10, -20);
    }
    m.drum(SOOT, x, 0, 12, 13, 21.5F);
    m.drum(shell, x, 0, 13, 15, 22);
    m.drum(lip, x, 0, 15, 15.7F, 20);
    m.drum(FRAME, x, 0, 15.7F, 16, 17);
    for (int a : new int[] {-1, 1}) {
      for (int b : new int[] {-1, 1}) {
        float fx = x + 9 * a, fz = b * 19;
        m.box(FRAME, fx - 1.5F, 4, fz - 2, fx + 1.5F, 15.2F, fz + 2);
        m.box(BRONZE, fx - 1, 6, fz - 2.25F, fx + 1, 12, fz + 2.25F);
      }
    }
    // A small sight gauge projects from the face of the main vessel.
    m.wheel(SOOT, x, 9, -22, -20, 5.7F);
    m.wheel(BRONZE, x, 9, -22.7F, -22, 4.8F);
    m.wheel(TEAL, x, 9, -23, -22.7F, 3.8F);
    m.beam(IVORY, x, 9, -23.3F, x + (charged ? 2 : -2), 11, -23.3F, .9F);
    m.wheel(GOLD, x, 9, -23.9F, -23.4F, 1.1F);

    // Rear vertical tank with a tiered pressure cap and side-mounted return lines.
    m.drum(SOOT, x, 16, 15.7F, 19, 8);
    m.drum(shell, x, 16, 19, 22, 7.6F);
    m.drum(BRONZE, x, 16, 22, 23, 8);
    m.drum(charged ? glass : FRAME, x, 16, 23, 40, 6.65F);
    if (charged) {
      float fill = 35 + .45F * (float) Math.sin(time * .12 + side);
      m.drum(liquid, x, 16, 23, fill, 6.8F);
      m.drum(glint, x, 16, fill, fill + .8F, 6.84F);
      m.glow(liquid, x - 2.6F, 24, 9.08F, x + 2.6F, fill, 9.2F);
    }
    for (int a : new int[] {-1, 1}) {
      for (int b : new int[] {-1, 1}) {
        float fx = x + a * 5.4F, fz = 16 + b * 5.4F;
        m.box(UMBER, fx - 1, 23, fz - 1, fx + 1, 40, fz + 1);
        m.box(GOLD, fx - .6F, 23, fz - 1.1F, fx + .6F, 40, fz + 1.1F);
      }
      // U-shaped copper pipes step from the upper jacket into vertical piston housings.
      int bx = x + 15 * a;
      m.drum(FRAME, bx, 16, 16, 20, 5);
      m.drum(shell, bx, 16, 20, 25, 4);
      m.drum(GOLD, bx, 16, 25, 26, 4.3F);
      m.drum(IRON, bx, 16, 26, 29, 2.1F);
      m.beam(BRONZE, bx, 28, 16, x + 12 * a, 30, 16, 3.5F);
      m.beam(COPPER, x + 12 * a, 30, 16, x + 6 * a, 30, 16, 3.5F);
    }
    m.drum(FRAME, x, 16, 39.7F, 41, 8);
    m.drum(shell, x, 16, 41, 43, 7.5F);
    m.drum(lip, x, 16, 43, 44, 6);
    m.drum(FRAME, x, 16, 44, 46, 4.6F);
    m.drum(BRONZE, x, 16, 46, 48, 2.9F);
    bridge(m, side * 32, side, charged, time);
  }

  private static void hearth(WorkshopMesh m, boolean hot) {
    // Open front for the tray. The rear firebox is visible through a cast iron grate.
    m.box(SOOT, -40, 0, 8, 40, 4, 24);
    m.box(FRAME, -37, 4, 9, 37, 13, 23);
    m.box(TEAL, -34, 13, 8, 34, 16, 24);
    m.box(UMBER, -18, 16, 10, 18, 27, 23);
    m.box(FRAME, -15, 27, 10, 15, 30, 23);
    m.box(BRONZE, -11, 30, 11, 11, 31, 22);
    m.box(SOOT, -12, 17, 9, 12, 27, 10);
    if (hot) {
      m.glow(0xff6818, -10, 18, 8.85F, 10, 26, 9);
      m.glow(0xffc03c, -10, 18, 8.8F, 10, 21, 8.85F);
    }
    for (int x = -10; x <= 10; x += 4) m.box(IRON, x - 1, 17, 8, x + 1, 27, 8.85F);
    for (int s : new int[] {-1, 1}) {
      float x = 24 * s;
      m.box(SOOT, x - 16, 0, -8, x + 16, 3, 8);
      m.box(FRAME, x - 15, 3, -7, x + 15, 13, 8);
      m.box(IRON, x - 16, 13, -8, x + 16, 15, 8);
      m.box(BRONZE, x - 16, 15, -8, x + 16, 16, 8);
      for (int i = -10; i <= 10; i += 5) {
        m.box(TEAL, x + i - 1, 5, -7.4F, x + i + 1, 11, -7);
        m.box(GOLD, x + i - 1, 10, -7.6F, x + i + 1, 11, -7.4F);
      }
      m.drum(TEAL, 18 * s, 16, 16, 28, 5);
      m.drum(GOLD, 18 * s, 16, 28, 29, 5.5F);
      m.drum(IRON, 18 * s, 16, 29, 32, 3.5F);
    }
  }

  private static void bridge(WorkshopMesh m, int x, int side, boolean charged, float time) {
    m.drum(SOOT, x, 16, 16, 19, 8);
    m.drum(TEAL, x, 16, 19, 34, 6.5F);
    m.drum(BRONZE, x, 16, 30, 32, 7.7F);
    m.drum(IRON, x, 16, 34, 40, 5.5F);
    m.box(FRAME, x - 6, 32, -20, x + 6, 36, 21);
    m.box(TEAL, x - 5, 36, -18, x + 5, 39, 22);
    for (int s : new int[] {-1, 1}) {
      m.beam(BRONZE, x + s * 5, 35, -15, x + s * 5, 45, 17, 2.6F);
      m.beam(COPPER, x + s * 5, 45, 17, x + s * 5, 34, 2, 2);
    }
    m.box(FRAME, x - 7, 39, 14, x + 7, 46, 21);
    m.box(GOLD, x - 6, 46, 14, x + 6, 47, 21);
    gear(m, x, 40, side * (charged ? time * .032F : .25F));
  }

  private static void gear(WorkshopMesh m, int x, int y, float angle) {
    m.wheel(SOOT, x, y, -20, -14, 7);
    m.wheel(COPPER, x, y, -21, -20, 6.3F);
    m.wheel(TEAL, x, y, -21.5F, -21, 5.2F);
    for (int i = 0; i < 8; i++) {
      float a = angle + i * .7853982F;
      float dx = (float) Math.sin(a), dy = (float) Math.cos(a);
      m.beam(GOLD, x + dx * 5.7F, y + dy * 5.7F, -21.4F,
          x + dx * 7.2F, y + dy * 7.2F, -21.4F, 1.6F);
      if (i % 2 == 0) m.beam(BRONZE, x, y, -22, x + dx * 5, y + dy * 5, -22, 1.15F);
    }
    m.wheel(UMBER, x, y, -22.7F, -21.6F, 2.8F);
    m.wheel(EDGE, x, y, -23.4F, -22.7F, 1.7F);
  }

  /** A squat firepot feeds the exposed vapor riser. Copper tubing winds continuously
   * around the riser, leaving a viewing slot between each of the three turns. */
  private static void retort(WorkshopMesh m) {
    for (int x : new int[] {48, 80}) {
      m.box(SOOT, x - 7, 0, -7, x + 7, 3, 23);
      m.box(IRON, x - 6, 3, -5, x + 6, 5, 22);
      m.drum(UMBER, x, 2, 5, 20, 6.5F);
      m.drum(BRONZE, x, 2, 9, 11, 7);
      m.drum(COPPER, x, 2, 20, 24, 5.5F);
      m.drum(GOLD, x, 2, 24, 25, 4.5F);
      m.drum(TEAL, x, 2, 25, 28, 3.4F);
      m.beam(BRONZE, x, 27, 2, x, 27, 16, 3);
      m.beam(COPPER, x, 27, 16, 64, 27, 16, 3);
    }
    m.drum(FRAME, 64, 8, 1, 5, 14);
    m.drum(UMBER, 64, 8, 5, 13, 15.6F);
    m.drum(BRONZE, 64, 8, 13, 15, 16);
    m.drum(TEAL, 64, 8, 15, 16, 14);
    for (int x = 59; x <= 69; x += 2) {
      m.glow(0xff7633, x - .65F, 6, -7.9F, x + .65F, 11, -7.3F);
      m.glow(IVORY, x - .65F, 6, -8, x + .65F, 7, -7.9F);
    }
    m.drum(COPPER, 64, 16, 16, 30, 6);
    m.drum(GOLD, 64, 16, 22, 23, 6.5F);
    m.drum(TEAL, 64, 16, 30, 31, 5);
    m.drum(UMBER, 64, 0, 31, 32, 7.8F);
    m.drum(BRONZE, 64, 0, 32, 33, 7);
    m.drum(TEAL, 64, 0, 63, 66, 7);
    m.drum(GOLD, 64, 0, 66, 67, 6);
    m.drum(FRAME, 64, 0, 67, 68, 4);
    for (int side : new int[] {-1, 1}) {
      float x = 64 + side * 6.5F;
      m.box(TEAL, x - .75F, 33, -.75F, x + .75F, 63, .75F);
      m.box(MINT, x - .75F, 35, -.9F, x + .75F, 61, -.75F);
    }
    for (int i = 0; i < 36; i++) {
      double a = i * Math.PI / 6, b = (i + 1) * Math.PI / 6;
      float x = 64 + 5.4F * (float) Math.cos(a), z = 5.4F * (float) Math.sin(a);
      float X = 64 + 5.4F * (float) Math.cos(b), Z = 5.4F * (float) Math.sin(b);
      float y = 32.7F + i * .84F;
      m.beam(i % 6 == 0 ? GOLD : z < 0 ? BRONZE : COPPER, x, y, z, X, y + .84F, Z, 1.6F);
    }
  }

  /** The main cylinder stays open around the animated volume and the pressure jet. */
  private static void column(WorkshopMesh m, float time) {
    m.box(SOOT, -23, 0, 8, 23, 4, 24);
    m.box(TEAL, -20, 4, 10, 20, 15, 21);
    m.drum(FRAME, 0, 16, 15, 72, 7.7F);
    for (int y = 16; y <= 72; y += 14) m.drum(COPPER, 0, 16, y, y + 2, 8);
    for (int side : new int[] {-1, 1}) {
      int x = 16 * side;
      m.box(SOOT, x - 8, 0, -8, x + 8, 3, 22);
      m.box(FRAME, x - 7, 3, -7, x + 7, 13, 21);
      m.box(TEAL, x - 8, 13, -8, x + 8, 15, 22);
      m.box(BRONZE, x - 8, 15, -8, x + 8, 16, 22);
      m.wheel(UMBER, x, 8, -7.4F, -7, 4.5F);
      m.wheel(BRONZE, x, 8, -7.75F, -7.4F, 3.5F);
      m.wheel(TEAL, x, 8, -8, -7.75F, 2.6F);

      m.drum(UMBER, x, 16, 16, 21, 6);
      m.drum(TEAL, x, 16, 21, 70, 5.5F);
      for (int y : new int[] {22, 45, 66}) m.drum(GOLD, x, 16, y, y + 2, 6);
      m.drum(COPPER, x, 16, 70, 74, 4.8F);
      m.beam(BRONZE, x, 72, 16, 5 * side, 76, 16, 3.4F);
      m.beam(TEAL, x, 41, 15, x, 41, 2, 5);
      m.beam(COPPER, x, 57, 15, x, 57, 1, 3);
      // The horizontal feed must remain visible at the right shoulder.
      float top = side < 0 ? 79 : 62;
      m.drum(FRAME, x, 0, 32, 35, 6);
      m.drum(COPPER, x, 0, 35, top, 4);
      m.drum(GOLD, x, 0, top, top + 1, 4.75F);
      for (int y : new int[] {38, 53}) m.drum(TEAL, x, 0, y, y + 3, 5);
      if (side < 0) m.beam(BRONZE, x, 78, 0, -5, 82, 0, 3.6F);

      float rail = side * 7;
      for (float z : new float[] {-6.75F, 6.75F}) {
        m.box(TEAL, rail - .92F, 33, z - .9F, rail + .92F, 78, z + .9F);
        m.box(MINT, rail - .4F, 33, z - 1, rail + .4F, 78, z - .9F);
        for (int y : new int[] {34, 48, 64, 75})
          m.box(BRONZE, rail - 1.4F, y, z - 1.15F, rail + 1.4F, y + 2, z + 1.2F);
      }
    }
    // An offset pump drives the valve. Its bridge joins the right column behind the grip.
    m.drum(IRON, 16, 0, 16, 32, 5);
    m.drum(BRONZE, 16, 0, 20, 22, 6);
    m.drum(BRONZE, 16, 0, 28, 30, 6);
    m.box(TEAL, 11, 32, -19, 21, 38, 0);
    m.beam(BRONZE, 16, 43, -16, 16, 39, 0, 4);
    gear(m, 16, 40, time * .015F);

    // Cast compression rings and a crowned return bend over the tall viewing chamber.
    m.drum(UMBER, 0, 0, 32, 33.3F, 8);
    m.drum(BRONZE, 0, 0, 76.5F, 78, 8);
    m.drum(TEAL, 0, 0, 78, 81, 8);
    m.drum(GOLD, 0, 0, 81, 82, 7.6F);
    m.drum(COPPER, 0, 0, 82, 85, 7);
    m.drum(BRONZE, 0, 0, 85, 87, 6);
    m.drum(GOLD, 0, 0, 87, 88, 5);
    m.drum(TEAL, 0, 0, 88, 91, 3.8F);
    m.drum(BRONZE, 0, 0, 91, 92, 3);
    m.drum(IRON, 0, 0, 92, 95, 1.8F);

    // A spring relief on the left return and a gauge on the high-pressure shoulder.
    m.drum(UMBER, -16, 0, 80, 83, 4.4F);
    m.drum(BRONZE, -16, 0, 83, 84, 4.8F);
    m.drum(IRON, -16, 0, 84, 90, 2.1F);
    for (int y : new int[] {85, 87, 89}) m.drum(GOLD, -16, 0, y, y + .75F, 3);
    m.drum(TEAL, -16, 0, 90, 92, 3.6F);
    m.beam(BRONZE, 4, 83, 0, 16, 86, 0, 3.5F);
    m.wheel(TEAL, 16, 87, -2, 3, 6.3F);
    m.wheel(GOLD, 16, 87, -3, -2, 5.9F);
    m.wheel(SOOT, 16, 87, -3.5F, -3, 4.9F);
    m.wheel(IVORY, 16, 87, -3.85F, -3.5F, 4.2F);
    m.beam(UMBER, 16, 87, -4.3F, 17.5F, 90, -4.3F, .8F);
    m.wheel(TEAL, 16, 87, -5, -4, 1);
  }
}
