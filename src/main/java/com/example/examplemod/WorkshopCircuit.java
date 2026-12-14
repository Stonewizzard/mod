package com.example.examplemod;

/** Rune of Resonance. The four panes always have their active surfaces at y=14, and the
 * central tray and the pull at (16,24,-16) are actual blocks with their own models. */
final class WorkshopCircuit {
  private static final int WHITE = 0xffffff;
  private static final String GOLD = "gold_block", IRON = "iron_block", INK = "polished_blackstone";
  private static final String JADE = "dark_prismarine", PEARL = "quartz_block_top";
  private static final String BRASS = "cut_copper", SHALE = "polished_deepslate";

  private WorkshopCircuit() {}

  static void build(WorkshopGeometry m, boolean ring, float time, boolean active) {
    int design = m.design();
    for (int side = 0; side < 4; side++) {
      var q = new Quarter(m, side, active);
      // The inlays share the same 15px walking surface as the rune. Mark suction
      // toward the center on the ring; the repair arms carry a literal plus.
      if (ring) {
        q.put(PEARL, q.light(0x78ff98), -1,14,29, 1,15,35);
        q.pair(PEARL, q.light(0x59ee7b), 1,14,30, 2,15,32);
        q.pair(PEARL, q.light(0x59ee7b), 2,14,31, 3,15,33);
      } else {
        q.put(PEARL, q.light(0xffec80), -1,14,29, 1,15,35);
        q.pair(PEARL, q.light(0xffec80), 1,14,31, 3,15,33);
      }
      if (ring) {
        switch (design) {
          case 0 -> garland(q);
          case 1 -> ward(q);
          case 2 -> scarab(q);
        }
      } else {
        switch (design) {
          case 0 -> jaws(q);
          case 1 -> blades(q);
          case 2 -> kiln(q);
        }
      }
    }
    var rig = new Rig(m, active);
    if (ring) collector(rig, design);
    else hoist(rig, design);
  }

  // Model the far side once, from left to right. Z is distance away from the tray.
  // The ring owns z=24..40 only. A cross arm owns x=-8..8 plus its right-hand corner.
  private record Quarter(WorkshopGeometry m, int side, boolean active) {
    void put(String tile, int tint, int x, int y, int z, int X, int Y, int Z) {
      m.material(tile);
      switch (side) {
        case 0 -> m.box(tint, x, y, z, X, Y, Z);
        case 1 -> m.box(tint, z, y, -X, Z, Y, -x);
        case 2 -> m.box(tint, -X, y, -Z, -x, Y, -z);
        case 3 -> m.box(tint, -Z, y, x, -z, Y, X);
      }
    }

    void pair(String tile, int tint, int x, int y, int z, int X, int Y, int Z) {
      put(tile, tint, x, y, z, X, Y, Z);
      put(tile, tint, -X, y, z, -x, Y, Z);
    }

    // Handedness of the corner is important: leave the other corner to the next arm.
    void corner(String tile, int tint, int x, int y, int z, int X, int Y, int Z) {
      put(tile, tint, x, y, z, X, Y, Z);
      put(tile, tint, z, y, x, Z, Y, X);
    }

    int light(int color) {
      return active ? -WHITE : -color;
    }
  }

  /** Gleaner's Garland. Two leaves curl around a pale flower with an XP-green seed. */
  private static void garland(Quarter q) {
    q.put("rooted_dirt", 0xd8e2cb, -8,0,25, 8,6,39);
    q.pair("oak_log", WHITE, 8,0,26, 18,5,37);
    q.pair("oak_log", WHITE, 18,0,24, 24,4,32);
    q.put("moss_block", 0xc3efe7, -8,6,24, 8,8,40);
    q.pair("moss_block", 0xb2d5db, 8,5,25, 18,7,38);
    q.pair("moss_block", 0xb2d5db, 18,4,24, 24,6,34);
    // Sawtooth margins and a continuous, stepped midrib.
    q.pair(JADE, WHITE, 8,7,26, 18,9,37);
    q.pair(JADE, WHITE, 18,6,24, 22,8,33);
    q.pair("moss_block", 0xc1ffac, 8,9,28, 15,11,36);
    q.pair("moss_block", 0xb0f9c1, 15,9,27, 18,11,34);
    q.pair("moss_block", 0x9decbd, 18,8,25, 21,10,32);
    q.pair("moss_block", 0x9decbd, 21,8,24, 23,10,28);
    q.pair(PEARL, 0xacff74, 8,11,31, 13,12,33);
    q.pair(PEARL, 0x9ce06b, 13,11,29, 17,12,31);
    q.pair(PEARL, 0x8bc862, 17,11,27, 18,12,29);
    q.pair(PEARL, 0x8bc862, 18,10,27, 20,11,29);
    // Lower petals are pink under the white ones. The stamen carries the live cross.
    q.put("pink_terracotta", WHITE, -7,8,25, 7,10,39);
    q.pair("pink_concrete", WHITE, 4,10,25, 7,12,28);
    q.pair("pink_concrete", WHITE, 4,10,36, 7,12,39);
    q.put(PEARL, 0xffebe1, -4,10,24, 4,12,40);
    q.pair(PEARL, 0xffebe1, 4,10,28, 8,12,36);
    q.put(PEARL, WHITE, -2,12,25, 2,13,39);
    q.pair(PEARL, WHITE, 2,12,30, 7,13,34);
    q.put(GOLD, WHITE, -5,13,28, 5,14,36);
    q.pair(PEARL, q.light(0xfbff81), 3,14,30, 4,15,34);
  }

  /** Soul Ward. Little guardians face inwards; the green light is trapped behind their jaws. */
  private static void ward(Quarter q) {
    q.put("deepslate_bricks", WHITE, -24,0,24, 24,4,36);
    q.put(JADE, 0xc9efef, -8,4,24, 8,6,39);
    q.pair(INK, WHITE, 8,4,24, 24,6,38);
    q.pair("prismarine_bricks", 0xc4efe0, 9,6,25, 23,9,37);
    q.pair(JADE, WHITE, 9,9,25, 23,14,39);
    q.pair("prismarine_bricks", WHITE, 10,14,34, 22,15,38);
    q.pair(INK, WHITE, 10,14,29, 22,15,34);
    // The masks gaze up. Their ivory fangs turn down over the inside lip.
    for (int x = 10; x <= 17; x += 7) {
      q.pair(PEARL, q.light(0x3effc8), x+1,15,30, x+4,16,32);
      q.pair("prismarine_bricks", WHITE, x,15,32, x+5,16,34);
      q.pair("bone_block_side", WHITE, x+1,6,24, x+4,15,25);
      q.pair(PEARL, 0xeaffdc, x+1,14,25, x+4,15,29);
    }
    q.pair(PEARL, q.light(0x70ffee), 15,15,34, 17,16,37);
    q.pair(INK, WHITE, 8,6,33, 9,15,38);
    q.pair(INK, WHITE, 23,6,33, 24,15,38);
    // Recessed prismarine well with a bright vertical slit on the outward face.
    q.put(INK, WHITE, -7,6,25, 7,8,39);
    q.put("emerald_block", q.light(0x9cfff8), -5,8,27, 5,12,37);
    q.pair(JADE, WHITE, 5,8,25, 7,12,39);
    q.pair(JADE, WHITE, 2,8,37, 5,12,39);
    q.put("oxidized_cut_copper", WHITE, -7,12,25, 7,13,39);
    q.put(JADE, WHITE, -5,13,27, 5,14,37);
  }

  /** Sun Scarab. The wing tips step in toward the next carving, leaving the corners open. */
  private static void scarab(Quarter q) {
    q.put("cut_sandstone", 0xe1bc87, -24,0,24, 24,3,33);
    q.put("sandstone_top", 0xffeabe, -20,0,33, 20,3,36);
    q.put("cut_sandstone", WHITE, -16,3,24, 16,6,38);
    q.pair("cut_sandstone", WHITE, 16,3,24, 24,6,33);
    q.put("red_sandstone_top", WHITE, -8,6,24, 8,9,40);
    q.pair("red_sandstone_top", WHITE, 8,6,25, 16,8,38);
    q.pair("red_sandstone_top", WHITE, 16,6,24, 23,8,33);
    q.pair(GOLD, WHITE, 8,8,25, 16,9,37);
    q.pair(GOLD, WHITE, 16,8,24, 23,9,33);
    // Three flights of feathers terminate in a hooked golden primary.
    q.pair("lapis_block", WHITE, 8,9,25, 11,11,36);
    q.pair("lapis_block", WHITE, 12,9,25, 15,11,34);
    q.pair("lapis_block", WHITE, 16,9,24, 19,11,32);
    q.pair("oxidized_cut_copper", WHITE, 8,11,26, 11,12,32);
    q.pair("oxidized_cut_copper", WHITE, 12,11,26, 15,12,30);
    q.pair("oxidized_cut_copper", WHITE, 16,11,25, 19,12,28);
    q.pair(GOLD, WHITE, 19,9,24, 22,12,30);
    q.pair(GOLD, WHITE, 22,9,24, 24,11,27);
    q.put("lapis_block", 0xeceeff, -7,9,26, 7,11,38);
    q.put(GOLD, WHITE, -5,11,26, 5,12,38);
    q.put(GOLD, WHITE, -3,9,24, 3,12,26);
    q.put(JADE, WHITE, -4,12,28, 4,14,36);
    q.pair(PEARL, q.light(0xa3ff6b), 1,12,25, 2,13,26);
    q.pair("lapis_block", WHITE, 2,9,38, 4,11,40);
  }

  /** Tempering Jaws. Bright cores, pleated bellows and four iron jaws grip the work. */
  private static void jaws(Quarter q) {
    q.put("spruce_planks", WHITE, -8,0,8, 8,6,38);
    q.put("stripped_dark_oak_log", WHITE, 8,0,8, 22,5,22);
    q.put(BRASS, WHITE, 8,5,8, 21,6,21);
    q.put("spruce_planks", WHITE, 8,6,8, 19,8,19);
    q.corner(INK, WHITE, 8,8,10, 10,10,19);
    q.put(IRON, 0xaab6c6, 13,8,13, 18,9,18);
    q.put(INK, WHITE, -8,6,8, 8,8,40);
    q.pair(IRON, 0x9da5ab, 6,8,8, 8,11,36);
    q.put("red_terracotta", WHITE, -6,8,13, 6,10,26);
    for (int z = 14; z < 26; z += 3) {
      q.put("dark_oak_planks", WHITE, -6,10,z, 6,13,z+2);
      q.put(BRASS, WHITE, -5,13,z, 5,14,z+2);
    }
    q.put(INK, WHITE, -6,8,8, 6,12,13);
    q.put(IRON, 0xacbec5, -7,12,8, 7,15,13);
    q.put(IRON, WHITE, -5,15,8, 5,16,11);
    q.put(BRASS, WHITE, -6,8,26, 6,12,38);
    q.put(INK, WHITE, -7,12,25, 7,13,39);
    q.put("red_terracotta", WHITE, -5,13,27, 5,14,37);
    for (int x = -4; x <= 4; x += 4)
      q.put(PEARL, q.light(0xff7b36), x-1,9,38, x+1,11,39);
    q.pair(IRON, 0xc1c7db, 5,13,27, 7,15,37);
    if (q.side == 1) q.put(INK, WHITE, -8,11,13, -6,16,21);
  }

  /** Four Blades. A complete pointed sword on each arm. The glass is its pommel. */
  private static void blades(Quarter q) {
    q.put(INK, WHITE, -6,0,8, 6,5,39);
    q.put("deepslate_tiles", WHITE, 8,0,8, 15,4,15);
    q.corner(SHALE, WHITE, 8,0,15, 12,4,20);
    q.put("diamond_block", 0x8cdadf, 9,4,9, 14,6,14);
    q.put("deepslate_tiles", WHITE, -8,5,8, 8,8,26);
    q.put(SHALE, WHITE, -6,5,26, 6,8,39);
    q.put("blue_terracotta", WHITE, -6,8,8, 6,9,24);
    q.put(INK, WHITE, -2,9,8, 2,11,10);
    q.put(INK, WHITE, -4,9,10, 4,11,12);
    q.put(INK, WHITE, -5,9,12, 5,11,22);
    q.put("diamond_block", WHITE, -1,11,9, 1,13,11);
    q.put("diamond_block", WHITE, -2,11,11, 2,13,13);
    q.put("diamond_block", WHITE, -4,11,13, 0,13,22);
    q.put("diamond_block", 0x66aebb, 0,11,13, 4,13,22);
    q.put(PEARL, q.light(0xc1ffff), -1,13,12, 0,14,21);
    q.put(GOLD, WHITE, -8,9,22, 8,14,25);
    q.pair(GOLD, WHITE, 6,9,19, 8,14,22);
    q.put("dark_oak_planks", WHITE, -2,8,25, 2,13,29);
    q.put(GOLD, WHITE, -5,8,29, 5,12,37);
    q.put("red_terracotta", WHITE, -4,12,29, 4,14,36);
    if (q.side == 1) q.put("oxidized_cut_copper", WHITE, -8,8,13, -6,16,19);
  }

  /** Phoenix Kiln. Fireboxes vent beneath four broken white steps. Feather tips glow
   * when a tool receives the bank's charge. */
  private static void kiln(Quarter q) {
    q.put("nether_bricks", WHITE, -8,0,8, 8,3,39);
    q.put("red_nether_bricks", WHITE, 8,0,8, 23,6,23);
    q.put("nether_bricks", WHITE, 8,6,8, 21,8,21);
    q.put("red_terracotta", WHITE, 9,8,9, 19,9,19);
    // Golden tail feathers fan into each corner, split by a live coal.
    q.corner("red_sandstone_top", WHITE, 9,9,13, 12,11,19);
    q.corner(GOLD, WHITE, 10,11,15, 12,12,19);
    q.put(PEARL, q.light(0xff8641), 12,9,12, 15,10,15);
    q.put("red_sandstone_top", WHITE, 15,9,15, 18,11,18);
    q.put(GOLD, WHITE, 16,11,16, 18,12,18);
    q.put("nether_bricks", WHITE, -8,3,8, 8,8,28);
    q.pair("red_nether_bricks", WHITE, 5,3,28, 8,8,39);
    q.put(PEARL, -0xff5d12, -5,3,28, 5,8,36);
    q.put(PEARL, q.light(0xffcb45), -3,3,36, 3,6,37);
    q.pair(INK, WHITE, 2,3,37, 3,8,38);
    q.put("red_sandstone_top", WHITE, -8,8,8, 8,10,40);
    q.put("red_terracotta", WHITE, -5,10,8, 5,11,29);
    q.put(PEARL, q.light(0xff7131), -1,11,8, 1,12,28);
    for (int z = 9; z < 26; z += 6) {
      q.pair(PEARL, 0xffe7aa, 1,11,z, 5,13,z+4);
      q.pair("quartz_bricks", WHITE, 5,10,z+2, 8,15,z+6);
    }
    q.put(INK, WHITE, -6,10,29, 6,12,39);
    q.put(GOLD, WHITE, -5,12,29, 5,13,37);
    q.put("red_terracotta", WHITE, -4,13,29, 4,14,36);
    if (q.side == 1) q.put(PEARL, WHITE, -8,15,17, -5,16,21);
  }

  /** The bracket is centered over the real hanging valve at x=16. */
  private record Rig(WorkshopGeometry m, boolean active) {
    void put(String tile, int color, int halfWidth, int y, int z, int Y, int Z) {
      m.material(tile);
      m.box(color, 16-halfWidth,y,z, 16+halfWidth,Y,Z);
    }

    void pair(String tile, int color, int x, int y, int z, int X, int Y, int Z) {
      m.material(tile);
      m.box(color, 16-X,y,z, 16-x,Y,Z);
      m.box(color, 16+x,y,z, 16+X,Y,Z);
    }

    int light(int color) {
      return active ? -WHITE : -color;
    }
  }

  // No floor cell is owned under the ring's valve. Suspend it from a luminous charm,
  // with a distinct lower point in the support cell, never a post that stops in mid-air.
  private static void collector(Rig r, int design) {
    switch (design) {
      case 0 -> {
        // Hanging seedpod with trailing roots and a flowering bough.
        r.put(PEARL, r.light(0xdfff82), 1,17,-2, 21,1);
        r.put("moss_block", WHITE, 3,21,-3, 25,3);
        r.put("moss_block", WHITE, 5,25,-4, 30,5);
        r.put("oak_log", WHITE, 3,30,-4, 38,3);
        r.put("oak_log", WHITE, 3,34,-14, 38,-4);
        r.put("moss_block", 0xdeffce, 5,32,-21, 34,-11);
        r.put("moss_block", WHITE, 5,34,-21, 38,-14);
        r.put("moss_block", WHITE, 4,38,-13, 40,4);
        r.pair("moss_block", 0xa7ffad, 3,30,-8, 6,34,-2);
        r.put("pink_concrete", WHITE, 3,38,-20, 41,-14);
        r.pair(PEARL, WHITE, 3,38,-20, 6,42,-14);
        r.put(PEARL, WHITE, 3,38,-23, 42,-20);
        r.put(PEARL, WHITE, 3,40,-14, 42,-11);
        r.put(GOLD, WHITE, 2,41,-19, 43,-15);
        r.put(PEARL, r.light(0xdfff82), 1,43,-18, 44,-16);
      }
      case 1 -> {
        // A soul lantern beneath a pair of inward-facing horns.
        r.put(PEARL, r.light(0x99ffe1), 1,17,-1, 20,1);
        r.put(JADE, WHITE, 3,20,-3, 22,3);
        r.put(INK, WHITE, 5,22,-5, 24,5);
        r.put("diamond_block", r.light(0x87ffcc), 3,24,-3, 31,3);
        r.pair(JADE, WHITE, 3,24,-5, 5,31,-3);
        r.pair(JADE, WHITE, 3,24,3, 5,31,5);
        r.put(INK, WHITE, 6,31,-5, 34,6);
        r.put(JADE, WHITE, 4,34,-17, 38,4);
        r.put(INK, WHITE, 6,32,-22, 34,-11);
        r.put(INK, WHITE, 6,34,-22, 38,-17);
        r.pair("bone_block_side", WHITE, 4,38,-20, 7,43,-15);
        r.pair("bone_block_side", WHITE, 2,43,-19, 6,45,-16);
        r.put("oxidized_cut_copper", WHITE, 3,38,-22, 41,-17);
        r.put(PEARL, r.light(0x3dffca), 1,37,-23, 40,-22);
        r.put(INK, WHITE, 3,38,-14, 39,2);
      }
      case 2 -> {
        // A lapis falcon, from stepped tail feathers to the golden beak.
        r.put(GOLD, WHITE, 1,18,-2, 22,2);
        r.put("lapis_block", WHITE, 3,22,-3, 26,3);
        r.pair("lapis_block", WHITE, 3,24,-2, 5,29,4);
        r.put(GOLD, WHITE, 3,26,-3, 29,3);
        r.put("lapis_block", WHITE, 6,29,-5, 33,5);
        r.put(GOLD, WHITE, 6,33,-5, 35,5);
        r.put("lapis_block", WHITE, 4,35,-11, 39,3);
        r.put(GOLD, WHITE, 5,32,-20, 34,-11);
        r.put("lapis_block", WHITE, 6,34,-20, 40,-11);
        r.put("sandstone_top", WHITE, 5,40,-19, 43,-12);
        r.put(GOLD, WHITE, 3,36,-23, 40,-20);
        r.put(GOLD, WHITE, 2,34,-24, 36,-22);
        r.pair(INK, WHITE, 6,36,-19, 7,40,-12);
        r.pair(PEARL, r.light(0x56ffb8), 7,37,-18, 8,39,-16);
      }
    }
  }

  // On the cross a solid foot fits behind the eastern arm, leaving its pattern visible.
  private static void hoist(Rig r, int design) {
    switch (design) {
      case 0 -> {
        r.put(INK, WHITE, 4,16,6, 19,8);
        r.put("stripped_spruce_log", WHITE, 3,19,3, 36,8);
        r.put(IRON, 0x868591, 4,28,0, 32,3);
        r.put(IRON, 0x868591, 3,32,-6, 36,3);
        r.put("spruce_planks", WHITE, 4,36,-21, 41,8);
        r.put(INK, WHITE, 5,32,-21, 36,-11);
        r.pair(INK, WHITE, 4,36,-21, 5,42,-11);
        r.pair(BRASS, WHITE, 5,35,-18, 6,39,-14);
        r.put(INK, WHITE, 4,41,-21, 42,-11);
        r.put(IRON, WHITE, 3,35,-22, 39,-21);
        r.put(PEARL, r.light(0xff9354), 1,36,-23, 38,-22);
      }
      case 1 -> {
        // Sword pommel mounted above the valve, diamond fuller running along the spine.
        r.put(INK, WHITE, 3,16,6, 31,8);
        r.put("diamond_block", WHITE, 2,18,4, 31,6);
        r.put(GOLD, WHITE, 5,31,2, 34,8);
        r.put(INK, WHITE, 4,34,-18, 37,7);
        r.put("diamond_block", WHITE, 2,37,-12, 39,5);
        r.put(GOLD, WHITE, 7,32,-21, 34,-11);
        r.put("dark_oak_planks", WHITE, 3,34,-21, 40,-18);
        r.put("dark_oak_planks", WHITE, 3,37,-18, 40,-12);
        r.put(GOLD, WHITE, 4,40,-21, 43,-12);
        r.put("diamond_block", WHITE, 2,43,-19, 45,-14);
        r.put(PEARL, r.light(0xffde61), 2,36,-22, 40,-21);
      }
      case 2 -> {
        // Vented firebrick chimney with a white ceramic arch.
        r.put("quartz_bricks", WHITE, 2,16,5, 20,8);
        r.put("red_nether_bricks", WHITE, 4,20,0, 29,8);
        r.put(PEARL, r.light(0xff9732), 2,23,-1, 28,0);
        r.put("quartz_bricks", WHITE, 5,29,-3, 32,8);
        r.put("quartz_bricks", WHITE, 5,32,-8, 36,7);
        r.put("red_nether_bricks", WHITE, 6,32,-21, 36,-8);
        r.put("quartz_bricks", WHITE, 5,36,-19, 39,6);
        r.put("red_nether_bricks", WHITE, 4,39,-3, 45,5);
        r.put("red_sandstone_top", WHITE, 5,45,-4, 47,6);
        r.put(INK, WHITE, 3,47,-2, 48,4);
        r.pair(GOLD, WHITE, 4,36,-20, 6,40,-19);
        r.put(PEARL, r.light(0xffbe5b), 2,36,-20, 39,-19);
      }
    }
  }
}
