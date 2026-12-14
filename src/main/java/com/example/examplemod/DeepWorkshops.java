package com.example.examplemod;

/** The altar opens to the sky between two realms. The chamber encloses the same work
 * surface on three sides. Each one keeps the real valve hanging from its own bracket. */
final class DeepWorkshops {
  private static final String
      SLATE = "polished_deepslate", TILE = "deepslate_tiles", BRICK = "deepslate_bricks",
      SCULK = "sculk", BONE = "bone_block_side", PATINA = "oxidized_copper",
      ABYSS = "black_concrete", WARP = "warped_wart_block",
      WALL = "nether_bricks", SCARLET = "red_nether_bricks", END = "end_stone",
      PURPUR = "purpur_block", DARK = "obsidian", GOLD = "gold_block";
  private static final int SOUL = 0x24e7da, ICE = 0xb0fff1, FIRE = 0xff6b20, VOID = 0xd78aff;
  private final WorkshopGeometry m;
  private final float time;
  private final boolean active;

  private DeepWorkshops(WorkshopGeometry m, float time, boolean active) {
    this.m = m;
    this.time = time;
    this.active = active;
  }

  static void build(WorkshopGeometry m, WorkshopKind kind, float time, boolean active) {
    var model = new DeepWorkshops(m, time, active);
    if (kind == WorkshopKind.SCULK) {
      switch (m.design()) {
        case 0 -> model.choir();
        case 1 -> model.reliquary();
        default -> model.bloom();
      }
    } else {
      switch (m.design()) {
        case 0 -> model.kingdoms();
        case 1 -> model.witnesses();
        default -> model.oath();
      }
    }
  }

  // Accept either X order so pairs can share the same chisel cuts.
  private void block(String material, float x, float y, float z, float X, float Y, float Z) {
    tint(material, 0xffffff, x, y, z, X, Y, Z);
  }

  private void tint(String material, int color, float x, float y, float z, float X, float Y, float Z) {
    m.material(material);
    m.box(color, Math.min(x, X), y, z, Math.max(x, X), Y, Z);
  }

  private void lit(int color, float x, float y, float z, float X, float Y, float Z) {
    m.material("white_concrete");
    m.glow(color, Math.min(x, X), y, z, Math.max(x, X), Y, Z);
  }

  private float wave(float phase) {
    return (float) Math.sin(time * (active ? .28F : .065F) + phase);
  }

  /** Choir of Teeth. The ribs turn in over the exposed heart. Cream tips, green roots,
   * a blind brow and a double row of teeth frame the open bite below the hanging arch. */
  private void choir() {
    block(BRICK, -38, 0, 8, 38, 10, 23);
    block(SCULK, -36, 10, 9, 36, 16, 22);
    block(SCULK, -22, 16, 14, 22, 56, 23);
    block(ABYSS, -12, 21, 12, 12, 48, 14);
    // Two lobes, a narrow root and a single bright glint.
    int beat = wave(0) > .35F ? ICE : SOUL;
    for (int s = -1; s <= 1; s += 2) {
      block(TILE, s*8, 0, -6, s*40, 8, 8);
      block(SCULK, s*8, 8, -7, s*40, 14, 8);
      block(SCULK, s*10, 14, -4, s*25, 16, 6);
      block(WARP, s*25, 14, -6, s*38, 19, 7);
      block(SCULK, s*26, 19, -4, s*37, 43, 8);
      block(SCULK, s*24, 16, 8, s*36, 47, 21);
      block(WARP, s*22, 19, 14, s*24, 46, 20);
      // A broken bone seam climbing from the floor into the roots of the tusks.
      tint(BONE, 0x88a697, s*28, 4, -7, s*34, 8, -6);
      tint(BONE, 0x9aaf9c, s*29, 8, -8, s*33, 14, -7);
      block(SCULK, s*14, 4, -7, s*23, 8, -6);
      lit(0x048985, s*22, 9, -8, s*25, 11, -7);
      lit(0x21cfc5, s*20, 11, -8, s*22, 12, -7);

      // The tusks curl outward before growing back toward the roof.
      tint(BONE, 0x98b79d, s*29, 19, -7, s*36, 26, -4);
      tint(BONE, 0xceceb1, s*33, 26, -7, s*39, 39, -4);
      block(BONE, s*34, 39, -7, s*38, 48, -4);
      block(BONE, s*31, 48, -7, s*36, 52, -4);
      block(BONE, s*30, 52, -7, s*33, 56, -5);
      block(SCULK, s*24, 43, -4, s*39, 48, 8);
      block(SCULK, s*19, 48, -2, s*32, 54, 7);
      block(WARP, s*23, 54, 0, s*29, 58, 5);
      lit(SOUL, s*26, 32, -5, s*28, 39, -4);
      lit(ICE, s*28, 34, -5, s*29, 36, -4);
      for (int i = 0; i < 3; i++) {
        int y = 22 + 9*i;
        tint(BONE, 0x90b49a, s*19, y+2, 10, s*24, y+7, 14);
        tint(BONE, 0xd5d4bc, s*12, y+2, 9, s*19, y+6, 14);
        block(BONE, s*(8+i), y, 8, s*12, y+4, 12);
        block(BONE, s*(8+i), y-2, 8, s*(10+i), y, 10);
      }
      lit(0x087c87, s, 35, 11, s*8, 40, 12);
      lit(beat, s, 35, 10, s*7, 39, 11);
      if (s < 0) lit(ICE, -6, 36, 9, -4, 38, 10);
      lit(0x127e80, s*4, 29, 10, s*6, 31, 12);
      block(BONE, s*11, 48, -6, s*15, 53, -1);
      block(BONE, s*4, 50, -5, s*8, 53, -1);
      block(BONE, s*8, 51, -6, s*10, 53, -4);
      block(BONE, s, 49, -6, s*3, 53, -1);
      // Worn, split brow on the blind upper jaw.
      block(WARP, s*6, 54, -8, s*15, 56, -7);
      block(SCULK, s*13, 57, -6, s*18, 59, -5);
      block(SCULK, s*11, 59, -6, s*15, 63, -5);
      lit(SOUL, s*11, 63, -6, s*13, 64, -5);
      block(BONE, s*25, 19, -7, s*29, 23, -4);
      block(BONE, s*25, 23, -7, s*27, 28, -4);
    }
    lit(SOUL, -8, 31, 10, 8, 35, 12);
    lit(beat, -4, 28, 10, 4, 31, 12);
    lit(0x0c9699, -2, 26, 10, 2, 28, 12);
    // Split the heart like a damaged item. The silhouette alone can suggest healing.
    block(ABYSS, 0, 34, 9, 2, 36, 10);
    block(ABYSS, -1, 32, 9, 1, 34, 10);
    block(ABYSS, 1, 30, 9, 3, 32, 10);
    block(ABYSS, 0, 28, 9, 2, 30, 10);
    block(SCULK, -19, 53, -7, 19, 57, 14);
    block(SCULK, -15, 57, -5, 15, 61, 17);
    lit(ICE, -5, 34, 9, -2, 35, 10);
    lit(0x0e9999, -1, 25, 10, 1, 26, 12);
    block(WARP, -8, 61, -1, 8, 63, 12);
    // From one corner of the jaw a sculk root reaches forward and carries the pull.
    block(SCULK, 12, 16, -1, 19, 37, 7);
    block(WARP, 19, 25, 1, 26, 33, 6);
    block(SCULK, 13, 37, -13, 21, 41, 8);
    block(WARP, 11, 36, -21, 21, 40, -13);
    block(SCULK, 10, 32, -22, 22, 36, -10);
    lit(SOUL, 14, 34, -23, 18, 36, -22);
  }

  /** Echo Reliquary. A free hanging soul catches in the remains of a city gate.
   * The three slots in each jamb light in sequence. */
  private void reliquary() {
    block(TILE, -40, 0, 8, 40, 9, 24);
    block(SLATE, -35, 9, 9, 35, 16, 23);
    block(SCULK, -19, 16, 10, 19, 21, 22);
    block(SCULK, -7, 21, 11, 7, 25, 20);
    block(TILE, -11, 48, -4, 11, 59, 19);
    block(SLATE, -8, 59, -2, 8, 63, 15);
    block(PATINA, -5, 50, -5, 5, 58, -4);
    block(ABYSS, -3, 51, -6, 3, 56, -5);
    lit(SOUL, -1, 52, -7, 1, 55, -6);
    float h = 33 + wave(0);
    block(WARP, -6, h, 10, 6, h+9, 19);
    lit(SOUL, -5, h, 9, 5, h+8, 10);
    lit(ICE, -4, h+9, 10, 4, h+10, 16);
    lit(SOUL, -3, h-3, 11, 2, h, 15);
    // The soul leaves a ragged tail between the broken steps.
    lit(0x0da69e, -4, h-2, 10, -3, h, 13);
    lit(SOUL, 3, h-4, 11, 5, h, 14);
    lit(ICE, 1, h-5, 12, 2, h-3, 14);
    block(ABYSS, -2, h, 8, 2, h+2, 9);
    block(PATINA, -9, 48, -5, -6, 51, -4);
    block(PATINA, 6, 56, -5, 10, 58, -4);
    for (int s = -1; s <= 1; s += 2) {
      block(ABYSS, s, h+3, 8, s*4, h+5, 9);
      block(ABYSS, s*3, h+5, 8, s*4, h+6, 9);
      lit(ICE, s*4, h+9, 10, s*6, h+11, 11);
      block(BRICK, s*8, 0, -6, s*39, 8, 8);
      block(SLATE, s*8, 8, -7, s*39, 11, 8);
      block(SCULK, s*9, 11, -5, s*38, 15, 7);
      block(TILE, s*24, 15, -7, s*40, 20, 8);
      block(BRICK, s*26, 20, -5, s*38, 26, 6);
      block(SCULK, s*25, 26, -6, s*39, 31, 7);
      block(WARP, s*30, 31, -3, s*33, 32, 4);
      // Carved binding with a narrow vertical break across the masonry courses.
      block(PATINA, s*27, 18, -8, s*30, 20, -7);
      block(PATINA, s*27, 20, -6, s*30, 24, -5);
      block(PATINA, s*30, 23, -6, s*36, 26, -5);
      block(SCULK, s*12, 6, -7, s*17, 8, -6);
      block(SCULK, s*9, 7, -7, s*12, 8, -6);
      block(SCULK, s*28, 9, -8, s*33, 11, -7);
      block(SCULK, s*33, 10, -8, s*37, 11, -7);
      // Branching sensor shoots, growing at different heights.
      for (int k = 0; k < 2; k++) {
        int x = s*(26+7*k), y = 37 + s + 3*k;
        block(SCULK, x, 31, -3, x+s*4, y, 2);
        block(WARP, x+s, y, -3, x+s*5, y+4, 1);
        lit(wave(s+k) > 0 ? SOUL : 0x0c9992, x+s*2, y+4, -3, x+s*5, y+8, 0);
        lit(ICE, x+s*3, y+8, -3, x+s*5, y+9, -1);
      }
      block("cracked_deepslate_bricks", s*25, 16, 10, s*34, 29, 23);
      block(TILE, s*24, 29, 10, s*31, 39, 22);
      block(BRICK, s*13, 21, 11, s*24, 48, 23);
      block(SLATE, s*12, 21, 9, s*19, 46, 11);
      for (int i = 0; i < 3; i++) {
        int y = 22+8*i;
        block(ABYSS, s*14, y, 8.5F, s*17, y+7, 9);
        lit(wave(i*1.4F) > .4F ? ICE : 0x00a5a4, s*15, y+1, 8, s*16, y+6, 8.5F);
      }
      block(TILE, s*11, 48, -2, s*23, 58, 21);
      block(SLATE, s*23, 48, -3, s*35, 53, 7);
      block(SCULK, s*15, 58, 0, s*24, 61, 13);
      block(BRICK, s*24, 53, -2, s*32, 60, 6);
      block(PATINA, s*26, 60, -1, s*30, 63, 4);
      block(SLATE, s*13, 46, 8, s*19, 48, 11);
      block(SCULK, s*18, 53, -3, s*23, 58, -2);
      block(SCULK, s*14, 51, -3, s*19, 53, -2);
      block(SCULK, s*24, 54, -3, s*26, 58, -2);
    }
    block(TILE, 10, 15, -5, 22, 34, 8);
    block(SLATE, 11, 34, -12, 21, 40, 8);
    block(PATINA, 13, 40, -18, 19, 44, 6);
    block(TILE, 9, 32, -20, 23, 39, -12);
    block(SCULK, 12, 34, -21, 20, 38, -20);
    lit(ICE, 14, 35, -22, 18, 37, -21);
  }

  /** Abyssal Bloom. A saprophyte has taken over the shrine. Light descends from the
   * exposed gills, drops from the fruit and reappears in the colony on the ground. */
  private void bloom() {
    block("cracked_deepslate_bricks", -39, 0, 8, 39, 6, 23);
    block(SCULK, -38, 6, 9, 38, 14, 22);
    block(SCULK, -17, 14, 11, 15, 24, 23);
    block(SCULK, -13, 24, 13, 10, 33, 22);
    block(SCULK, -8, 33, 14, 11, 48, 23);
    for (int s = -1; s <= 1; s += 2) {
      block(SLATE, s*8, 0, -5, s*39, 4, 8);
      block(SCULK, s*8, 4, -6, s*39, 11, 8);
      block(SCULK, s*19, 11, -4, s*36, 16, 5);
      block(SCULK, s*18, 14, 10, s*29, 29, 20);
      block(WARP, s*20, 29, 12, s*25, 39, 17);
      block(SCULK, s*16, 39, 11, s*22, 48, 17);
      block(WARP, s*11, 41, 12, s*16, 48, 16);
      block(WARP, s*19, 19, 9, s*22, 27, 10);
      // A broken ribbon of light in the stalk.
      for (int i = 0; i < 5; i++) {
        int x = s*(3+Math.abs(2-i)), y = 16 + 6*i;
        lit(wave(i) > .4F ? ICE : 0x07918a, x, y, i < 2 ? 10 : 12, x+2*s, y+5, i < 2 ? 11 : 13);
      }

      int x = s*32, y = 28 + (s < 0 ? 8 : 0);
      block("stripped_warped_stem", x-4, 16, -2, x+4, y, 5);
      block(PATINA, x-5, y, -3, x+5, y+2, 6);
      lit(SOUL, x-6, y+2, -4, x+6, y+4, 7);
      block(SCULK, x-8, y+4, -6, x+8, y+9, 8);
      block(WARP, x-5, y+9, -4, x+5, y+11, 6);
      lit(ICE, x-5, y+6, -7, x-2, y+8, -6);
      lit(SOUL, x+3, y+5, -7, x+5, y+7, -6);
    }
    // The two older patches on the ground have started to fruit.
    block(WARP, -13, 11, -2, -11, 15, 2);
    block(SCULK, -16, 15, -3, -9, 16, 4);
    block(WARP, 22, 16, -2, 24, 21, 0);
    block(SCULK, 20, 21, -4, 27, 24, 2);
    lit(ICE, 21, 22, -5, 24, 23, -4);

    // A scalloped cap with a lighter underside. Stagger both its crown and the veil.
    block(WARP, -34, 48, -4, 29, 51, 8);
    block(SCULK, -39, 51, -7, 33, 55, 8);
    block(SCULK, -33, 55, -6, 27, 59, 8);
    block(SCULK, -20, 59, -4, 20, 63, 8);
    block(SCULK, -24, 48, 8, 24, 59, 21);
    block(WARP, -15, 59, 8, 17, 62, 17);
    // Different spore patches have joined up, leaving the younger edge dark.
    lit(0x26bdb6, -34, 53, -8, -31, 55, -7);
    lit(ICE, -30, 52, -8, -28, 54, -7);
    lit(0x13a9b8, -22, 52, -8, -16, 54, -7);
    lit(SOUL, -18, 54, -8, -15, 55, -7);
    lit(0x26bdb6, -7, 53, -8, -5, 54, -7);
    lit(SOUL, 11, 52, -8, 16, 55, -7);
    lit(ICE, 17, 53, -8, 19, 55, -7);
    lit(0x13a9b8, 29, 51, -8, 31, 53, -7);
    lit(SOUL, -22, 56, -7, -19, 58, -6);
    lit(ICE, -13, 57, -7, -9, 59, -6);
    lit(0x13a9b8, -1, 56, -7, 3, 58, -6);
    lit(SOUL, 3, 57, -7, 6, 58, -6);
    lit(ICE, 19, 56, -7, 22, 59, -6);
    lit(0x13a9b8, -15, 59, -5, -10, 61, -4);
    lit(SOUL, 8, 60, -5, 11, 62, -4);
    for (int x = -30; x <= 26; x += 7) lit(SOUL, x-2, 48, -5, x+1, 50, -4);
    for (int i = -2; i <= 2; i++) {
      int x = i*5, y = 33 + Math.floorMod(i*13, 9);
      block(WARP, x, y+4, 9, x+2, 48, 12);
      lit(ICE, x-1, y, 8, x+3, y+4, 12);
      float fall = (time * (active ? .75F : .24F) + 5*i + 30) % 13;
      lit(SOUL, x, y-2-fall, 8, x+1, y-fall, 9);
    }
    block(SCULK, 13, 11, -4, 19, 39, 6);
    block(WARP, 12, 33, -11, 20, 39, -4);
    block(SCULK, 13, 39, 0, 18, 48, 7);
    block(SCULK, 10, 39, -22, 22, 43, -8);
    block(SCULK, 10, 32, -21, 22, 36, -11);
    lit(SOUL, 13, 36, -21, 19, 39, -19);
  }

  private boolean chosen(int side) {
    return (side < 0) == (m.choice() == 0);
  }

  /** Far Kingdoms. A fortress and an End city grow from two model landscapes.
   * Small details like the interrupted bridge and the crooked chorus plant are
   * landmarks. Only the selected island sends sparks from its well. */
  private void kingdoms() {
    block(SLATE, -38, 0, 8, 38, 5, 23);
    block(BRICK, -36, 5, 9, 36, 12, 21);
    block(TILE, -39, 12, 8, 39, 15, 23);
    for (int s = -1; s <= 1; s += 2) {
      int x = s*32;
      block(SLATE, s*8, 0, -7, s*38, 5, 8);
      block(BRICK, s*9, 5, -5, s*36, 12, 9);
      block(TILE, s*8, 12, -7, s*39, 15, 8);
      block(s < 0 ? WALL : DARK, s*8, 15, 8, s*39, 18, 22);
      block(s < 0 ? SCARLET : PURPUR, s*10, 15, -5, s*23, 16, 6);
      // Tiny front shrines each receive a distinct glowing substance.
      block(s < 0 ? WALL : DARK, x-7, 15, -6, x+7, 20, 7);
      block(s < 0 ? SCARLET : PURPUR, x-8, 20, -7, x+8, 22, 8);
      int energy = s < 0 ? FIRE : VOID;
      lit(chosen(s) ? energy : (s < 0 ? 0xb83b20 : 0x754496), x-5, 22, -4, x+5, 23, 5);
      for (int j = -1; j <= 1; j += 2) {
        block(GOLD, x+j*6, 22, -5, x+j*7, 24, 6);
        block(SLATE, x+j*7, 5, -7, x+j*4, 12, -5);
      }
      if (chosen(s)) {
        for (int j = 0; j < 4; j++) {
          float r = (time * (active ? .6F : .16F) + j*4) % 16;
          float u = x + wave(j)*3;
          lit(energy, u, 24+r, -5, u+1, 25+r, -4);
        }
      }
      block(s < 0 ? WALL : DARK, s*11, 6, -6, s*19, 11, -5);
      lit(chosen(s) ? energy : 0x685667, s*13, 8, -7, s*17, 10, -6);
    }
    // Lava river in the cut between the tower and the open aqueduct.
    block("netherrack", -36, 18, 9, -11, 26, 21);
    block("netherrack", -39, 26, 8, -8, 32, 23);
    block("netherrack", -38, 32, 2, -25, 36, 20);
    block(WALL, -25, 32, 9, -12, 36, 22);
    block(SCARLET, -37, 36, 2, -26, 39, 20);
    lit(FIRE, -35, 36, 0, -29, 39, 2);
    lit(FIRE, -34, 23, -2, -30, 36, 2);
    lit(0xffb825, -33, 24, -3, -31, 36, -2);
    block(WALL, -38, 39, 5, -28, 53, 18);
    block(SCARLET, -40, 53, 3, -26, 55, 19);
    block(WALL, -38, 55, 5, -28, 57, 18);
    block(WALL, -39, 57, 4, -27, 60, 19);
    for (int x = -39; x <= -29; x += 5) {
      block(WALL, x, 60, 4, x+2, 63, 6);
      block(WALL, x, 60, 17, x+2, 63, 19);
    }
    for (int x = -37; x <= -31; x += 3) {
      lit(chosen(-1) ? 0xffc246 : FIRE, x, 45, 4, x+1, 50, 5);
    }
    block(WALL, -28, 45, 12, -8, 48, 19);
    block(SCARLET, -28, 48, 11, -8, 50, 20);
    block(WALL, -25, 36, 13, -21, 43, 18);
    block(WALL, -17, 36, 13, -13, 43, 18);
    block(WALL, -27, 43, 13, -19, 45, 18);
    block(WALL, -19, 43, 13, -11, 45, 18);
    for (int x = -26; x < -9; x += 4) {
      block(WALL, x, 50, 11, x+2, 52, 13);
    }
    block(WALL, -14, 52, 11, -12, 55, 13);
    lit(0xffc246, -14, 55, 11, -12, 57, 13);
    block(SCARLET, -39, 40, 4, -37, 51, 5);
    block(SCARLET, -29, 40, 4, -27, 51, 5);
    block("netherrack", -39, 21, 11, -36, 26, 18);
    lit(FIRE, -39, 26, 7, -37, 30, 8);
    // The city has an undercut island, a narrow tower and an overhanging roof.
    block(END, 20, 18, 10, 29, 24, 18);
    block(END, 13, 24, 9, 37, 29, 21);
    block(END, 8, 29, 8, 39, 34, 23);
    block(END, 25, 34, -1, 37, 37, 17);
    block(END, 21, 34, 9, 25, 37, 16);
    block(PURPUR, 26, 37, 3, 35, 48, 14);
    block(PURPUR, 24, 48, 1, 37, 51, 16);
    block(END, 25, 51, 2, 36, 57, 15);
    block(PURPUR, 24, 57, 1, 37, 59, 16);
    block(PURPUR, 26, 59, 3, 35, 61, 14);
    block(PURPUR, 28, 61, 5, 33, 63, 12);
    for (int x = 26; x <= 34; x += 4) {
      block(PURPUR, x, 51, 1, x+1, 57, 2);
      lit(chosen(1) ? 0xffe2ff : VOID, x+1, 53, 1, x+2, 56, 2);
    }
    block(PURPUR, 13, 34, 11, 18, 42, 17);
    block(PURPUR, 10, 42, 9, 21, 44, 19);
    block(END, 11, 44, 10, 20, 49, 18);
    block(PURPUR, 10, 49, 9, 21, 51, 19);
    block(PURPUR, 12, 51, 11, 19, 53, 17);
    block(PURPUR, 21, 42, 11, 26, 44, 14);
    block(PURPUR, 14, 53, 12, 17, 57, 15);
    lit(0xffe0f3, 15, 57, 13, 16, 61, 14);
    block(PURPUR, 26, 37, 2, 28, 48, 3);
    block(PURPUR, 33, 37, 2, 35, 48, 3);
    lit(VOID, 29, 39, 2, 32, 45, 3);
    block("purple_terracotta", 35, 37, 0, 37, 43, 2);
    block("purple_terracotta", 35, 43, 0, 40, 45, 2);
    block("purple_terracotta", 38, 45, 0, 40, 49, 2);
    lit(VOID, 37, 49, -1, 40, 51, 3);
    // The right-hand bridge extends toward the player and carries the valve.
    block(DARK, 13, 16, -3, 19, 32, 5);
    block(PURPUR, 11, 32, -13, 21, 36, 8);
    block(END, 12, 36, -18, 20, 40, 10);
    block(PURPUR, 10, 40, -21, 22, 42, 8);
    block(DARK, 10, 32, -21, 22, 36, -13);
    lit(VOID, 15, 37, -19, 17, 39, -18);
  }

  /** Two Witnesses. A basalt furnace-mask weeps fire into the left bowl. The floating
   * crystal on the right sends light up to an obsidian oracle. These are carved faces
   * with different silhouettes, different materials and opposite directions of flow. */
  private void witnesses() {
    block(DARK, -35, 0, 8, 35, 8, 23);
    block("blackstone", -28, 8, 10, 28, 15, 22);
    for (int s = -1; s <= 1; s += 2) {
      boolean hot = s < 0;
      String base = hot ? WALL : DARK, edge = hot ? SCARLET : PURPUR;
      int x = 32*s;
      block(base, s*8, 0, -6, s*40, 5, 8);
      block(edge, s*9, 5, -5, s*39, 8, 8);
      block(base, s*10, 8, -4, s*37, 13, 8);
      block(edge, s*8, 13, -7, s*40, 16, 8);
      block(base, x-5, 16, -4, x+5, 21, 6);
      block(GOLD, x-6, 21, -5, x+6, 22, 7);
      block(base, x-8, 22, -7, x+8, 25, 8);
      lit(hot ? FIRE : VOID, x-6, 25, -5, x+6, 26, 6);
      block(edge, s*10, 15, 10, s*23, 22, 22);
      block(base, s*13, 22, 11, s*22, 36, 21);
      block(base, s*28, 8, 10, s*37, 36, 21);
      block(GOLD, s*15, 25, 10, s*17, 35, 11);
      block(GOLD, s*31, 18, 9, s*34, 29, 10);
      block(edge, s*10, 36, 9, s*38, 41, 23);
      block(base, s*8, 41, 10, s*40, 57, 22);
      block(GOLD, s*27, 6, -6, s*31, 8, -5);
      block(GOLD, s*29, 8, -5, s*31, 12, -4);
      block(GOLD, s*31, 11, -5, s*35, 13, -4);
      block(GOLD, s*13, 8, -5, s*16, 10, -4);
      block(GOLD, s*16, 10, -5, s*21, 13, -4);
    }
    // Split, chipped crown and stepped horns over a projecting jaw.
    block("basalt_side", -36, 57, 11, -14, 61, 21);
    block(SCARLET, -39, 47, 8, -9, 56, 10);
    block("blackstone", -38, 49, 0, -25, 58, 8);
    block(SCARLET, -35, 39, -5, -26, 49, 8);
    block(WALL, -38, 39, -3, -35, 48, 8);
    block("basalt_side", -40, 58, -2, -36, 63, 4);
    block("basalt_side", -28, 58, 0, -24, 64, 6);
    block("basalt_side", -14, 57, 11, -10, 63, 17);
    block(DARK, -35, 44, -6, -26, 47, -5);
    block(DARK, -21, 44, 9, -12, 47, 10);
    lit(chosen(-1) ? 0xffff92 : FIRE, -32, 44, -7, -26, 46, -6);
    lit(chosen(-1) ? 0xffff92 : FIRE, -21, 44, 8, -15, 46, 9);
    block(GOLD, -26, 42, 8, -21, 47, 10);
    block(WALL, -36, 36, -6, -25, 39, 7);
    lit(FIRE, -34, 26, -4, -30, 36, 0);
    float y = 30 + wave(0)*3;
    lit(0xffcf35, -33, y, -5, -31, y+3, -4);
    block("basalt_side", -35, 48, -6, -27, 49, -5);
    block("basalt_side", -28, 47, -6, -25, 48, -5);
    block("basalt_side", -35, 40, -6, -33, 44, -5);
    block(GOLD, -35, 37, -7, -33, 39, -6);
    block(GOLD, -29, 37, -7, -27, 39, -6);
    lit(FIRE, -36, 51, -1, -33, 53, 0);
    lit(0xffcf35, -33, 53, -1, -30, 55, 0);
    // Floating keystone in the throat of the oracle.
    block(PURPUR, 14, 57, 11, 36, 59, 20);
    block(DARK, 19, 59, 12, 31, 63, 18);
    block(DARK, 25, 42, 0, 39, 57, 10);
    block(PURPUR, 26, 57, 1, 38, 60, 11);
    block(DARK, 29, 60, 2, 35, 63, 8);
    block("purple_terracotta", 27, 43, -2, 37, 55, 0);
    block(PURPUR, 25, 48, -4, 39, 51, -2);
    block(PURPUR, 29, 45, -4, 35, 48, -2);
    block(PURPUR, 29, 51, -4, 35, 54, -2);
    block(ABYSS, 27, 48, -5, 37, 51, -4);
    lit(VOID, 29, 48, -6, 35, 51, -5);
    lit(chosen(1) ? 0xfffffa : VOID, 31, 47, -7, 33, 52, -6);
    for (int i = 0; i < 3; i++) {
      int x = 10 + i*4;
      block(PURPUR, x, 41 + i, 9, x+2, 55-i, 10);
      lit(VOID, x, 45, 8, x+2, 48, 9);
    }
    float h = 33 + wave(1);
    block("amethyst_block", 28, h-3, -3, 36, h+3, 5);
    lit(VOID, 30, h-5, -1, 34, h-3, 3);
    lit(VOID, 30, h+3, -1, 34, h+5, 3);
    lit(0xffdcff, 29, h, -4, 31, h+2, -3);
    block(GOLD, 26, 55, -1, 30, 57, 0);
    block(GOLD, 34, 55, -1, 38, 57, 0);
    block(PURPUR, 30, 57, 0, 34, 59, 1);
    block(PURPUR, 26, 42, -1, 29, 43, 0);
    block(PURPUR, 35, 42, -1, 38, 43, 0);
    // The altar's arm is a forked support for the eye.
    block(DARK, 13, 16, -5, 20, 35, 6);
    block(PURPUR, 11, 35, -10, 21, 39, 9);
    block(GOLD, 12, 39, -16, 20, 40, 9);
    block(DARK, 10, 32, -20, 22, 39, -10);
    block(PURPUR, 13, 33, -21, 19, 38, -20);
    lit(VOID, 15, 34, -22, 17, 37, -21);
  }

  private static final String[] FLAME = {
      "    +   ", "   ++   ", "   ++   ", " + +++ +", " +++++ +",
      "+++*++++", "++***+++", " +***++ ", "  ++++  ", "   ++   "
  };
  private static final String[] STAR = {
      "   ++   ", "   ++   ", "  ++++  ", " ++**++ ", "++****++",
      "++****++", " ++**++ ", "  ++++  ", "   ++   ", "   ++   "
  };

  /** The Binary Oath. A pair of embroidered temple banners carries a fire and a
   * falling star. The chosen crest catches light down to the foot of its standard. */
  private void oath() {
    block("polished_blackstone_bricks", -39, 0, 8, 39, 7, 24);
    block("polished_blackstone", -37, 7, 9, 37, 11, 23);
    block(GOLD, -35, 11, 10, 35, 12, 22);
    block("polished_blackstone", -39, 12, 8, 39, 16, 24);
    for (int s = -1; s <= 1; s += 2) {
      boolean hot = s < 0;
      int x = s*33;
      String fabric = hot ? "red_wool" : "purple_wool";
      String trim = hot ? "orange_wool" : "magenta_wool";
      int energy = hot ? FIRE : VOID;
      block("polished_blackstone_bricks", s*8, 0, -7, s*39, 7, 8);
      block("polished_blackstone", s*10, 7, -5, s*37, 11, 8);
      block(GOLD, s*12, 11, -5, s*35, 12, 8);
      block("polished_blackstone", s*8, 12, -7, s*39, 16, 8);
      // Two fluted shafts and a projecting timber crosspiece.
      block(SLATE, s*9, 16, 9, s*39, 19, 23);
      for (int u = 14; u <= 34; u += 20) {
        int p = s*u;
        block("sandstone", p-4, 19, 11, p+4, 53, 21);
        block("sandstone_top", p-3, 19, 10, p-1, 53, 11);
        block("sandstone_top", p+1, 19, 10, p+3, 53, 11);
        block(GOLD, p-5, 53, 10, p+5, 55, 22);
      }
      block("stripped_dark_oak_log", s*8, 55, 9, s*40, 60, 23);
      block("stripped_dark_oak_log", x-4, 55, -2, x+4, 60, 9);
      block(GOLD, x-5, 54, -5, x+5, 61, -2);
      block("dark_oak_planks", s*11, 60, 10, s*38, 63, 22);
      block("stripped_dark_oak_log", s*10, 52, 9, s*37, 55, 10);
      block("dark_oak_planks", s*9, 60, 9, s*13, 62, 10);
      block("dark_oak_planks", s*35, 63, 11, s*38, 64, 16);
      block("dark_oak_planks", s*9, 62, 9, s*11, 64, 15);
      block(GOLD, s*12, 53, 8, s*14, 55, 9);
      block(GOLD, s*31, 53, 8, s*33, 55, 9);
      block(fabric, s*14, 26, 8, s*34, 30, 9);
      block(fabric, s*14, 50, 8, s*34, 52, 10);
      block(trim, s*14, 30, 8, s*16, 50, 9);
      block(trim, s*32, 30, 8, s*34, 50, 9);
      block(fabric, s*16, 23, 8, s*32, 26, 9);
      block(fabric, s*20, 20, 8, s*28, 23, 9);
      // The front of the cloth sits on the near edge of its owned rear cell.
      // Inlay motifs by replacing strips of the backing with coloured threads.
      crest(s, fabric, trim, energy);

      // Heavy counterweight, lifted when its realm is chosen.
      int h = chosen(s) ? 36 : 30;
      int bob = active && chosen(s) ? Math.round(wave(0)*2) : 0;
      block(GOLD, x-1, h+bob+5, -3, x+1, 54, -1);
      block(hot ? SCARLET : PURPUR, x-4, h+bob-2, -6, x+4, h+bob+5, 4);
      block(GOLD, x-5, h+bob-4, -7, x+5, h+bob-2, 5);
      lit(chosen(s) ? 0xfff2b2 : energy, x-2, h+bob-1, -7, x+2, h+bob+3, -6);
      block("sandstone", x-7, 16, -6, x+7, 19, 7);
      block(GOLD, x-6, 19, -5, x+6, 21, 6);
      block("polished_blackstone", x-7, 21, -6, x+7, 24, 7);
      lit(chosen(s) ? energy : 0x665046, x-4, 24, -3, x+4, 25, 4);
    }
    block("stripped_dark_oak_log", 13, 16, -4, 19, 34, 5);
    block("stripped_dark_oak_log", 12, 34, -21, 20, 41, 8);
    block(GOLD, 11, 32, -20, 21, 34, -12);
    block("dark_oak_planks", 10, 41, -22, 22, 43, 7);
    block("sandstone", 13, 35, -22, 19, 40, -21);
    block(GOLD, 15, 36, -23, 17, 39, -22);
  }

  private void crest(int s, String fabric, String trim, int color) {
    String[] cloth = s < 0 ? FLAME : STAR;
    for (int row = 0; row < cloth.length; row++) {
      int y = 48 - 2*row;
      String line = cloth[row];
      for (int start = 0; start < line.length();) {
        char stitch = line.charAt(start);
        int end = start+1;
        while (end < line.length() && line.charAt(end) == stitch) end++;
        int x = s*24 + 2*start - 8, X = x + 2*(end-start);
        if (stitch == '*') lit(0xfff8cb, x, y, 8, X, y+2, 9);
        else if (stitch == '+' && chosen(s)) lit(color, x, y, 8, X, y+2, 9);
        else block(stitch == '+' ? trim : fabric, x, y, 8, X, y+2, 9);
        start = end;
      }
    }
  }
}
