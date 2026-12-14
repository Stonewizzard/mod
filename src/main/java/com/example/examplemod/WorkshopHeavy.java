package com.example.examplemod;

/** Formed refinery frames. All distances are pixels relative to the center of the tray floor.
 * The front is negative z. Leave the sluices, bowl mouths, hanging grips and tool tray clear. */
final class WorkshopHeavy {
  private static final int SOOT = 0x25212a, FRAME = 0x3a3b43, IRON = 0x65656b, EDGE = 0x969086;
  private static final int UMBER = 0x683827, COPPER = 0xb86134, BRONZE = 0xd38842, GOLD = 0xf2be68;
  private static final int TEAL = 0x24565a, MINT = 0x8bc2a0, IVORY = 0xffdd92;

  private WorkshopHeavy() {}

  static void build(WorkshopGeometry m, WorkshopKind kind, boolean hot, boolean cold, float time) {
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
  private static void reservoir(WorkshopGeometry m, int side, boolean charged, float time) {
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

  private static void hearth(WorkshopGeometry m, boolean hot) {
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

  private static void bridge(WorkshopGeometry m, int x, int side, boolean charged, float time) {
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

  private static void gear(WorkshopGeometry m, int x, int y, float angle) {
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

  // The furnace end uses warm copper. Verdigris builds up around the cold side.
  private static final int PATINA = 0x448173, SHALE = 0x393339, BRASS = 0xce9951;

  /** A squat firepot feeds the exposed vapor riser. Copper tubing winds continuously
   * around the riser, leaving a viewing slot between each of the three turns. */
  private static void retort(WorkshopGeometry m) {
    for (int x : new int[] {48, 80}) {
      m.box(SOOT, x - 7, 0, -7, x + 7, 3, 23);
      m.box(IRON, x - 6, 3, -5, x + 6, 5, 22);
      m.drum(COPPER, x, 2, 5, 20, 6.5F);
      m.drum(SHALE, x, 2, 9, 11, 7);
      m.drum(COPPER, x, 2, 20, 24, 5.5F);
      m.drum(BRASS, x, 2, 24, 25, 4.5F);
      m.drum(TEAL, x, 2, 25, 28, 3.4F);
      m.beam(BRONZE, x, 27, 2, x, 27, 16, 3);
      m.beam(COPPER, x, 27, 16, 64, 27, 16, 3);
    }
    m.drum(FRAME, 64, 8, 1, 5, 14);
    m.drum(SHALE, 64, 8, 5, 13, 15.6F);
    m.drum(BRASS, 64, 8, 13, 15, 16);
    m.drum(TEAL, 64, 8, 15, 16, 14);
    // A stepped kiln mouth recessed between two stone jambs.
    m.box(SOOT, 57, 4, -7.7F, 71, 13, -5);
    m.glow(0xe34e1d, 59, 6, -7.8F, 69, 10, -7.7F);
    m.glow(0xe34e1d, 61, 10, -7.8F, 67, 12, -7.7F);
    m.glow(0xff9b27, 59, 6, -7.9F, 69, 8, -7.8F);
    m.glow(0xff9b27, 62, 8, -7.9F, 66, 10, -7.8F);
    m.glow(IVORY, 61, 6, -8, 67, 7, -7.9F);
    for (int x : new int[] {60, 67}) m.box(UMBER, x, 5, -8, x + 1, 11, -7.9F);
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
      m.beam(z < 0 ? 0xe3985c : COPPER, x, y, z, X, y + .84F, Z, 1.6F);
    }
  }

  /** The main cylinder stays open around the animated volume and the pressure jet. */
  private static void column(WorkshopGeometry m, float time) {
    m.box(SOOT, -23, 0, 8, 23, 4, 24);
    m.box(TEAL, -20, 4, 10, 20, 15, 21);
    m.drum(SHALE, 0, 16, 15, 72, 7.7F);
    // A dark glass backing keeps the level readable even against a busy wall.
    m.box(0x183036, -7, 33, 6.2F, 7, 77, 8);
    for (int side : new int[] {-1, 1}) {
      int x = 16 * side;
      m.box(SOOT, x - 8, 0, -8, x + 8, 3, 22);
      m.box(SHALE, x - 7, 3, -7, x + 7, 13, 21);
      m.box(TEAL, x - 8, 13, -8, x + 8, 15, 22);
      m.box(BRASS, x - 8, 15, -8, x + 8, 16, 22);
      // Inlaid stairs run into the controller rune. No dummy controls on the plinth.
      for (int i = 0; i < 3; ++i) {
        int u = x + side * (4 - 4 * i);
        m.box(TEAL, u - 2, 9 - 2 * i, -7.6F, u + 2, 13, -7);
        m.box(BRASS, u - 2, 8 - 2 * i, -7.8F, u + 2, 9 - 2 * i, -7);
      }

      m.drum(UMBER, x, 16, 16, 21, 6);
      m.drum(TEAL, x, 16, 21, 70, 5.5F);
      for (int y : new int[] {22, 66}) m.drum(BRASS, x, 16, y, y + 2, 6);
      m.drum(COPPER, x, 16, 70, 74, 4.8F);
      m.beam(BRONZE, x, 72, 16, 5 * side, 76, 16, 3.4F);
      m.beam(TEAL, x, 41, 15, x, 41, 2, 5);
      m.beam(COPPER, x, 57, 15, x, 57, 1, 3);
      // The horizontal feed must remain visible at the right shoulder.
      float top = side < 0 ? 80 : 62;
      m.drum(FRAME, x, 0, 32, 35, 6);
      m.drum(0xa65b3c, x, 0, 35, top, 4);
      m.drum(PATINA, x, 0, 35, 40, 4.1F);
      m.drum(BRASS, x, 0, top, top + 1, 4.75F);
      m.drum(TEAL, x, 0, 40, 43, 5);


      float rail = side * 7;
      for (float z : new float[] {-6.75F, 6.75F}) {
        m.box(TEAL, rail - .92F, 33, z - .9F, rail + .92F, 78, z + .9F);
        m.box(MINT, rail - .4F, 33, z - 1, rail + .4F, 78, z - .9F);
        for (int y : new int[] {34, 75})
          m.box(BRONZE, rail - 1.4F, y, z - 1.15F, rail + 1.4F, y + 2, z + 1.2F);
      }
    }
    // An offset pump drives the valve. Its bridge joins the right column behind the grip.
    m.drum(IRON, 16, 0, 16, 32, 5);
    m.drum(BRONZE, 16, 0, 20, 22, 6);
    m.drum(BRONZE, 16, 0, 28, 30, 6);
    m.box(TEAL, 11, 32, -19, 21, 38, 0);
    m.beam(BRONZE, 16, 43, -16, 16, 39, 0, 4);
    handwheel(m, time * .015F);

    m.drum(UMBER, 0, 0, 32, 33.3F, 8);
    m.drum(BRASS, 0, 0, 76.5F, 78, 8);
    m.drum(TEAL, 0, 0, 78, 81, 8);
    crown(m);
  }

  /** Carved Runestone lintel. The two steps echo the hearth on the donor side.
   * A single cut hourglass on the keystone identifies the still from across the room. */
  private static void crown(WorkshopGeometry m) {
    m.box(SHALE, -22, 81, -5, 22, 86, 6);
    m.box(TEAL, -23, 86, -6, 23, 89, 7);
    m.box(BRASS, -23, 89, -6, 23, 90, 7);
    m.box(PATINA, -18, 90, -5, 18, 92, 6);
    m.box(TEAL, -12, 92, -4, 12, 94, 5);
    for (int s : new int[] {-1, 1}) {
      int x = s * 17;
      m.box(TEAL, x - 4, 80, -5.5F, x + 4, 85, 6);
      m.box(BRASS, x - 2, 81, -5.7F, x + 2, 83, -5.5F);
      m.beam(BRASS, s * 8, 82, -5.3F, s * 13, 87, -5.3F, 1.6F);
    }
    m.box(BRASS, -8, 80, -7, 8, 95, 6);
    m.box(SOOT, -7, 81, -7.5F, 7, 94, -7);
    for (int i = 0; i < 4; i++) {
      int w = 5 - i;
      m.box(MINT, -w, 92 - i, -7.9F, 1 - w, 93 - i, -7.5F);
      m.box(MINT, w - 1, 92 - i, -7.9F, w, 93 - i, -7.5F);
      m.glow(0x83d99a, -w, 82 + i, -7.9F, w, 83 + i, -7.5F);
    }
    m.box(MINT, -4, 92, -7.9F, 4, 93, -7.5F);
    m.glow(0xd3f6a1, -1, 87, -7.9F, 1, 89, -7.5F);
  }

  /** Open spokes show the chain shaft behind the rotating bronze rim. */
  private static void handwheel(WorkshopGeometry m, float angle) {
    m.wheel(SHALE, 16, 40, -21, -14, 3);
    for (int i = 0; i < 12; i++) {
      double a = angle + i * Math.PI / 6, b = a + Math.PI / 6;
      float x = 16 + 6.1F * (float) Math.cos(a), y = 40 + 6.1F * (float) Math.sin(a);
      m.beam(BRASS, x, y, -21, 16 + 6.1F * (float) Math.cos(b),
          40 + 6.1F * (float) Math.sin(b), -21, 1.8F);
      if (i % 3 == 0) m.beam(TEAL, x, y, -21, 16, 40, -21, 2.1F);
    }
    m.wheel(UMBER, 16, 40, -22.7F, -21.3F, 2.8F);
    m.wheel(BRASS, 16, 40, -23.4F, -22.7F, 1.7F);
  }
}
