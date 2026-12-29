package com.example.examplemod;

/** The altar opens to the sky between two realms. The chamber encloses the same work
 * surface on three sides. Far Kingdoms uses the two controls in the front plinth. */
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
        case 1 -> model.harbour();
        default -> model.wilds();
      }
      model.seal();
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
    float t = active ? m.progress() : 0;
    float gate = chosen(-1) ? ease(t,0,.08F) - ease(t,.78F,.90F) : 0;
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
      if (s < 0) molten("lava_still", x-5,22,-4,x+5,23,5);
      else tint("crying_obsidian", 0xefaaff, x-5,22,-4,x+5,23,5);
      for (int j = -1; j <= 1; j += 2) {
        if (gate > 0 && s < 0 && j > 0) {
          // Lower the middle of the inner rim flush with the sill.
          block(GOLD, -26,22,-5, -25,24,-2);
          block(GOLD, -26,22,2, -25,24,6);
          if (gate < 1) block(GOLD, -26,22,-2, -25,24-2*gate,2);
        } else block(GOLD, x+j*6, 22, -5, x+j*7, 24, 6);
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
      lit(chosen(s) ? energy : s < 0 ? 0x953917 : 0x75459a, s*13, 8, -7, s*17, 10, -6);
    }
    // Lava river in the cut between the tower and the open aqueduct.
    block("netherrack", -36, 18, 9, -11, 26, 21);
    block("netherrack", -39, 26, 8, -8, 32, 23);
    block("netherrack", -38, 32, 2, -25, 36, 20);
    block(WALL, -25, 32, 9, -12, 36, 22);
    block(SCARLET, -37, 36, 2, -26, 39, 20);
    // The spill runs out of the tower mouth over the projecting lip.
    molten("lava_still", -35,36,-2,-29,39,2);
    molten("lava_flow", -35,23,-2,-29,36,2);
    block("polished_blackstone", -37,36,-2,-35,40,2);
    block("polished_blackstone", -29,36,-2,-27,40,2);
    block(WALL, -36,39,2,-29,41,5);
    block("gilded_blackstone", -35,41,3,-29,43,5);
    // Fragments of the End drift up from the island just across the channel.
    for (int i=0; i<3; i++) {
      float y = 24 + ((time*.15F+3*i)%8);
      float x = 28+3*i;
      tint("purpur_block", 0xffd7ff,x,y,0,x+2,y+2,2);
    }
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
    molten("lava_flow", -39,26,7,-37,30,8);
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
    // The right-hand bridge extends toward the player.
    block(DARK, 13, 16, -3, 19, 32, 5);
    block(PURPUR, 11, 32, -13, 21, 36, 8);
    block(END, 12, 36, -18, 20, 40, 10);
    block(PURPUR, 10, 40, -21, 22, 42, 8);
    block(DARK, 10, 32, -21, 22, 36, -13);
    lit(VOID, 15, 37, -19, 17, 39, -18);
    if (t > 0) {
      if (chosen(-1)) netherSpill(t);
      else endPulse(t);
    }
  }

  private static float ease(float t, float start, float end) {
    float f = Math.clamp((t-start)/(end-start), 0F, 1F);
    return f*f*(3-2*f);
  }

  // Keep the existing release and contact clock. The stream clears the
  // lowered rim, falls into the recess and spreads along the shelf.
  private void netherSpill(float t) {
    float tail = 33.5F*ease(t,.72F,.96F);
    float head = Math.min(34.5F*ease(t,.08F,.60F), 67-tail);
    m.material("lava_flow");
    if (head > 0 && tail < 5)
      m.luminousEffect(0xffffff, spillEdge(tail),22,-2, spillEdge(Math.min(5,head)),23,2);
    if (head > 5 && tail < 9.5F)
      m.luminousEffect(0xffffff, -24,fallHeight(head),-1.5F, -23,fallHeight(tail),1.5F);

    // Carry the full footprint down to the paving before fanning out.
    float left = tail-33.5F, right = head-33.5F;
    if (right > -24 && left < -23) {
      float floor = 17.5F - 2.5F*Math.min(1,right+24);
      m.luminousEffect(0xffffff, Math.max(left,-24),floor,-1.5F, -23,17.5F,1.5F);
    }
    // A narrow tongue arrives first. Follow it with two swells along
    // the paving. Flatten both before the lava touches the offering.
    float front = -23 + 65*(t-.30F);
    for (int i=-23; i<1; i++) {
      float x = Math.max(left,i), X = Math.min(right,i+1);
      if (X <= x) continue;
      float d = (x+X)*.5F;
      float fill = ease(right-d,0,5)*ease(d-left,0,5);
      float distance = Math.min(Math.abs(front-d),Math.abs(front-13-d));
      float swell = 1-ease(distance,0,6);
      float width = .75F + (1 + .25F*swell)*fill;
      float top = 17.5F + ease(-d,1,5)*((.5F + .95F*swell)*fill - .85F);
      m.luminousEffect(0xffffff, x,i < -10 ? 16 : 15,-width, X,top,width);
    }
  }

  private static float spillEdge(float distance) {
    // Keep the original speed through the gate, then gather at the lip.
    return -27 + distance - .5F*Math.max(0,distance-3);
  }

  private static float fallHeight(float distance) {
    float f = Math.clamp((distance-5)/4.5F,0F,1F);
    return 22 - f*(1.5F + 3*f);
  }

  // Draw a fine level thread under the city bridge. Two bright pulses
  // travel along it from the well to the seal, twelve model pixels apart.
  private void endPulse(float t) {
    float tail = 32*ease(t,.73F,.96F);
    float head = Math.min(32.5F*ease(t,.03F,.63F), 64-tail);
    float lead = 60*t - 6;
    m.material("white_concrete");
    for (int i=0; i<33; i++) {
      float start = Math.max(tail,i), end = Math.min(head,i+1);
      if (end <= start) continue;
      float d = (start+end)*.5F;
      float distance = Math.min(Math.abs(lead-d),Math.abs(lead-12-d));
      float pulse = 1-ease(distance, .8F, 2);
      // Pull the light in as it enters the back of the offering.
      float radius = .25F + 1.25F*pulse*(1-ease(d,25,31)) + .425F*ease(d,29,32);
      float r = radius*Math.min(1,32-tail);
      int color = pulse > .66F ? 0xffefff : pulse > .1F ? VOID : 0x9749da;
      // Cover both ends of each step so even the thin sections meet
      // while rounding the pier and descending to the tilted component.
      float a = endHeight(start), b = endHeight(end);
      float z = endDepth(start), Z = endDepth(end);
      float bottom = Math.min(a,b)-r;
      m.luminousEffect(color, 32-end, i < 5 ? Math.max(23,bottom) : bottom, Math.min(z,Z)-r,
          32-start, Math.max(a,b)+r, Math.max(z,Z)+r);
    }
  }

  private static float endHeight(float d) {
    return 23 + 3*ease(d,0,4) - 9*ease(d,22,32);
  }

  private static float endDepth(float d) {
    return -2 - 3.5F*ease(d,0,6) + 7.5F*ease(d,22,28) - 2*ease(d,28,32);
  }

  private void molten(String material, int x,int y,int z,int X,int Y,int Z) {
    m.material(material);
    m.glow(0xffffff,x,y,z,X,Y,Z);
  }

  // The socket is a fault between the two islands. At a distance it reads as
  // part of the base. The two halves of the seal become legible from above.
  private void seal() {
    if (m.design() == 0) {
      block(SLATE,-8,0,-7,8,5,8);
      block(BRICK,-8,5,-5,8,12,8);
      block(TILE,-8,12,-7,8,14,8);
      block("workshop/realm_seal",-8,14,-8,8,15,8);
      block("polished_blackstone",-4,5,-6,4,12,-5);
      block(SLATE,-2,6,-7,2,11,-6);
      lit(chosen(-1) ? FIRE : VOID,-1,7,-8,1,10,-7);
    } else if (m.design()==1) {
      block("polished_blackstone_bricks",-8,0,-8,8,4,8);
      block("gilded_blackstone",-7,4,-5,7,10,8);
      block("polished_blackstone",-8,10,-7,8,13,8);
      block("workshop/realm_compass",-8,13,-8,8,15,8);
      for(int s : new int[]{-1,1}) {
        block(GOLD,s*5,4,-7,s*7,10,-5);
        block(s<0 ? SCARLET : PURPUR, s*1,6,-6,s*5,8,-5);
      }
    } else {
      // Two fossil roots meet below a broken tablet.
      block("soul_soil",-8,0,-4,0,8,8);
      block(END,0,0,-4,8,8,8);
      block("crimson_planks",-8,4,-6,-5,10,-4);
      block("purple_terracotta",5,3,-6,8,10,-4);
      block("crying_obsidian",-8,8,-4,8,12,8);
      block(DARK,-8,12,-6,8,14,8);
      block("workshop/realm_seal",-8,14,-8,8,15,8);
      lit(chosen(-1) ? FIRE : VOID,-2,9,-5,2,11,-4);
    }
  }

  // A cutaway bastion and a miniature End ship in dry dock. The forecastle
  // points towards the operator. The bow carries the valve like an anchor.
  private void harbour() {
    String ash="polished_blackstone_bricks", basalt="basalt_side", trim="gilded_blackstone";
    block(ash,-39,0,8,39,12,23);
    block("polished_blackstone",-40,12,8,40,16,23);
    for (int s : new int[]{-1,1}) {
      int x=32*s;
      block(ash,s*8,0,-8,s*40,4,8);
      block(trim,s*8,4,-5,s*40,10,8);
      block("polished_blackstone",s*8,10,-7,s*40,13,8);
      block(s<0 ? WALL : DARK,s*8,13,-8,s*40,16,8);
      for (int i=0; i<3; i++) {
        block(basalt,s*(11+i*10),4,-7,s*(14+i*10),10,-5);
        lit(chosen(s) ? (s<0 ? FIRE:VOID) : 0x604331,s*(11+i*10),7,-8,s*(14+i*10),8,-7);
      }
      block(s<0 ? ash : PURPUR,x-8,16,-7,x+8,20,8);
      for(int j : new int[]{-1,1}) block(GOLD,x+j*6,20,-5,x+j*7,23,6);
    }
    molten("lava_still",-38,20,-5,-26,22,6);
    block(basalt,-40,16,8,-8,30,23);
    block(ash,-40,30,8,-8,35,23);
    block(ash,-40,35,0,-24,54,21);
    block(trim,-40,54,-2,-24,57,23);
    block(ash,-39,57,0,-25,60,20);
    for(int x=-39;x<-25;x+=5) block(ash,x,60,0,x+3,63,4);
    // Gilded tusks either side of the molten stream.
    block(trim,-39,35,-3,-25,39,0);
    molten("lava_flow",-35,22,-3,-29,35,1);
    block(ash,-39,24,-2,-36,35,8);
    block(ash,-28,24,-2,-25,35,8);
    for (int x : new int[]{-39,-28}) {
      block(GOLD,x,35,-5,x+3,42,-3);
      block("bone_block_side",x,39,-3,x+3,42,0);
      block("bone_block_side",x,42,-4,x+3,45,0);
    }
    block("polished_blackstone",-38,45,-2,-26,52,0);
    lit(0xffb633,-37,46,-3,-34,48,-2);
    lit(0xffb633,-30,46,-3,-27,48,-2);
    // A lower watchtower with a heap of spoils.
    block(ash,-24,35,10,-9,42,21);
    block(trim,-24,42,9,-9,44,22);
    for(int x=-23;x<-12;x+=5) block(GOLD,x,44,11,x+4,47,18);
    block(GOLD,-20,47,13,-13,50,19);
    block("blackstone",-12,44,18,-9,54,21);
    lit(0xffdc61,-12,54,18,-9,57,21);

    block(DARK,26,20,-5,38,23,7);
    for (int a=0;a<3;a++) {
      float y=23+(time*.13F+5*a)%12;
      lit(VOID,28+a*3,y,1,30+a*3,y+2,3);
    }
    block(END,14,16,10,31,22,21);
    block(END,9,22,8,39,27,23);
    block(END,10,27,-5,22,30,8);
    block(PURPUR,13,16,-4,19,27,5);
    block(PURPUR,10,30,-6,22,32,8);
    block(PURPUR,11,27,9,34,32,20);
    // Undercut hull. The side platforms turn up at the prow.
    block(DARK,10,32,-22,22,35,7);
    block(DARK,10,32,7,37,35,22);
    block(PURPUR,8,35,-23,24,38,9);
    block(PURPUR,8,35,9,39,38,23);
    block(END,8,38,-21,24,41,8);
    block(END,8,38,8,39,41,23);
    block(PURPUR,10,41,-23,22,45,-17);
    block(DARK,13,45,-22,19,48,-18);
    lit(VOID,14,46,-23,18,47,-22);
    for (int x : new int[]{8,22}) {
      block(PURPUR,x,41,-16,x+2,43,8);
      block(PURPUR,x,43,-16,x+2,46,-12);
    }
    // Tall masts with two asymmetric billowing sails.
    block(PURPUR,15,41,9,18,63,12);
    block(PURPUR,9,56,12,30,58,14);
    block("magenta_wool",12,59,10,15,62,12);
    block(END,10,51,14,29,56,16);
    block("purpur_block",10,49,14,29,51,16);
    block(END,11,45,13,28,49,15);
    block(PURPUR,31,41,10,37,54,19);
    block(END,30,54,9,38,58,20);
    block(PURPUR,29,58,8,39,60,21);
    block(PURPUR,32,60,11,36,62,18);
    lit(0xfce3ff,33,46,9,35,52,10);
    // A projecting lantern hangs from the roof of the stern cabin.
    block(PURPUR,31,55,3,37,57,9);
    block(DARK,33,52,4,35,55,6);
    lit(0xfad9ff,32,48,3,36,52,7);
    block(PURPUR,32,47,3,36,48,7);
    // An elytra-shaped ornament under the stern.
    for(int s : new int[]{-1,1}) {
      block(PURPUR,32+s,30,5,32+s*6,34,7);
      lit(chosen(1) ? 0xeaaaff : 0x814da6,32+s*3,30,4,32+s*5,32,5);
    }
  }

  // A Nether forest growing out of cracked lava, facing an End island with
  // obsidian spires. Separate living landscapes grow around the offerings.
  private void wilds() {
    String bark="crimson_planks", cap="nether_wart_block", soil="soul_soil";
    block(TILE,-39,0,8,39,6,23);
    block(soil,-39,6,8,0,16,23);
    block(END,0,6,8,39,16,23);
    for(int s : new int[]{-1,1}) {
      block(TILE,s*8,0,-6,s*39,4,8);
      block(s<0 ? soil : END,s*8,4,-5,s*38,12,8);
      block(s<0 ? WALL : DARK,s*8,12,-7,s*40,15,8);
      block(s<0 ? SCARLET : PURPUR,s*9,15,-6,s*23,16,7);
      for (int x : new int[]{13,21,30}) {
        block(s<0 ? bark : PURPUR,s*x,6,-6,s*(x+2),12,-5);
        block(s<0 ? bark : PURPUR,s*(x+2),4,-7,s*(x+5),10,-5);
        lit(chosen(s) ? (s<0 ? FIRE:VOID) : 0x755968,s*(x+2),6,-8,s*(x+4),8,-7);
      }
    }
    molten("lava_still",-39,15,-6,-25,17,7);
    block("netherrack",-38,16,8,-9,25,21);
    block("magma",-40,25,8,-8,29,22);
    block("netherrack",-40,29,8,-8,31,22);
    block(bark,-39,17,2,-34,31,8);
    block(bark,-37,31,4,-31,53,14);
    block(bark,-31,37,10,-25,41,14);
    block(bark,-25,37,10,-22,47,14);
    block(cap,-40,53,-5,-24,60,22);
    block(cap,-38,60,1,-27,63,18);
    block(cap,-24,53,8,-17,58,22);
    block("shroomlight",-40,49,-5,-35,53,2);
    block("shroomlight",-29,48,8,-24,53,13);
    block(cap,-26,47,13,-18,53,21);
    block(cap,-31,50,-5,-24,53,2);
    // The second squat mushroom and its illuminated gills.
    block(bark,-17,31,11,-13,40,18);
    block(cap,-21,40,8,-8,45,22);
    block("shroomlight",-19,38,8,-16,40,11);
    block(cap,-18,45,11,-11,47,20);
    block("netherrack",-33,25,2,-25,31,8);
    molten("lava_flow",-32,17,-1,-26,31,2);
    for (int i : new int[]{-39,-36,-26}) {
      int tip = 33+Math.floorMod(i,5);
      block("red_nether_bricks",i,tip,-5,i+1,i == -26 ? 50 : 49,-4);
      lit(0xff6321,i,tip-2,-5,i+1,tip,-4);
    }
    // Obsidian towers with independently floating End crystals.
    block("purpur_block",24,15,-5,39,19,7);
    block("end_stone_bricks",8,16,8,39,24,22);
    for(int i=0;i<3;i++) {
      int x = 13+i*10, top = new int[]{46,33,53}[i];
      block(DARK,x-4,24,10,x+4,top,20);
      block("bedrock",x-3,top,11,x+3,top+2,19);
      float y=top+4+wave(i)*.9F;
      tint("pink_wool",0xffddff,x-2,y,13,x+2,y+4,17);
      lit(0xf578ff,x-1,y+1,12,x+1,y+3,13);
      lit(0xffe8ff,x-1,y+4,14,x+1,y+5,16);
    }
    // A forked chorus shoot reaches up in front of the tallest pillar.
    block("purple_terracotta",35,40,4,38,49,7);
    block("purple_terracotta",29,43,4,35,46,7);
    block("purple_terracotta",29,46,4,32,51,7);
    block(PURPUR,28,51,3,33,55,8);
    lit(0xffdcff,29,52,2,32,54,3);
    block(END,34,49,3,39,52,8);
    block(PURPUR,28,19,2,34,32,7);
    block(PURPUR,34,26,2,39,30,7);
    block(PURPUR,35,30,2,38,36,7);
    block(END,34,36,1,39,40,8);
    block(END,27,32,1,33,36,8);
    block(DARK,11,16,-2,21,32,6);
    block("end_stone_bricks",10,32,-22,22,35,8);
    block(PURPUR,11,35,-20,21,38,7);
    block(PURPUR,12,38,-15,15,42,-9);
    block(PURPUR,17,38,-15,20,42,-9);
    lit(0xf6aaff,14,35,-21,18,37,-20);
    for (int a = 0; a<5; a++) {
      float h = (time*(active ? .42F : .15F) + a*3)%12;
      float x = 26+a*3;
      lit(VOID,x,20+h,-4,x+1,21+h,-3);
    }
  }
}
