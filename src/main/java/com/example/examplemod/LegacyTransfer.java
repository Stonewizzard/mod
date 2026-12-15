package com.example.examplemod;

/**
 * Transfer Forge. Keep the real donor cup, the two sluices, the dial, the pull and the
 * receiving rune clear. The single block behind the sluices is a ground-level sill.
 * The working space above it belongs to the player, even while the forge is running.
 */
final class LegacyTransfer {
  private static final String BASALT = "polished_basalt_side", CHAR = "polished_blackstone",
      SCALE = "polished_blackstone_bricks", COPPER = "copper_block", BRASS = "gold_block",
      IRON = "iron_block",
      TIMBER = "stripped_spruce_log", PLANK = "spruce_planks", BELT = "netherite_block";
  private static final int WHITE = 0xffffff;

  static void build(WorkshopGeometry m, float time, boolean active) {
    cinderMaw(m, time, active);
  }

  private static void part(WorkshopGeometry m, String material,
      float x, float y, float z, float X, float Y, float Z) {
    m.material(material);
    m.box(WHITE, x, y, z, X, Y, Z);
  }

  private static void light(WorkshopGeometry m, int color,
      float x, float y, float z, float X, float Y, float Z) {
    m.material("white_concrete");
    m.glow(color, x, y, z, X, Y, Z);
  }

  // A coiled blackstone drake. The pull hangs from its teeth. Orange furnace
  // light glows through the ridges on its back and flares at the nostrils.
  private static void cinderMaw(WorkshopGeometry m, float time, boolean active) {
    int core = active ? 0xffd259 : 0xff7021;
    int edge = active ? 0xff6727 : 0xba3518;
    part(m, SCALE, -70,0,-4, -26,10,23);
    part(m, SCALE, 9,0,-4, 39,10,23);
    part(m, SCALE, -8,0,9, 9,10,23);
    part(m, CHAR, -26,0,11, -8,5,21);
    // Interlocking scutes above the low ridge which crosses behind the channel.
    for (int x = -26; x < -8; x += 6) {
      part(m, "red_nether_bricks", x,5,12, x+6,7,20);
      part(m, BASALT, x,7,10, x+4,10,22);
    }
    part(m, CHAR, -56,10,-7, -40,16,8);
    part(m, BRASS, -55,10,-8, -41,11,-7);
    part(m, CHAR, 8,10,-6, 24,16,8);
    // Splayed feet, three brass talons each. The inner paw supports the feed.
    for (int x : new int[]{-64,-32,32}) {
      part(m, BASALT, x-6,0,-7, x+6,6,-4);
      part(m, CHAR, x-5,6,-6, x+5,10,-4);
      part(m, BASALT, x-6,10,-5, x+6,13,9);
      part(m, CHAR, x-5,13,-4, x+5,15,8);
      for (int t = -4; t <= 4; t += 4) {
        part(m, BRASS, x+t-1,0,-8, x+t+1,3,-7);
        part(m, COPPER, x+t-1,3,-8, x+t+1,5,-7);
      }
      if (x == -32) part(m, CHAR, -36,15,-4, -28,16,4);
    }
    // Furnace mouth under the intake and a carved stone arch behind it.
    light(m, edge, -54,2,-5, -42,7,-4);
    light(m, core, -52,3,-6, -44,6,-5);
    for (int x = -52; x <= -44; x += 4)
      part(m, CHAR, x-1,2,-7, x+1,7,-6);
    part(m, BASALT, -56,7,-6, -40,10,-4);
    part(m, "red_nether_bricks", -69,10,9, -27,20,22);
    part(m, SCALE, -66,20,10, -30,24,21);
    part(m, BASALT, -56,24,10, -40,31,22);
    for (int s = -1; s <= 1; s += 2) {
      int x = -48+13*s;
      part(m, CHAR, x-4,24,11, x+4,27,20);
      part(m, COPPER, x-3,27,12, x+3,29,19);
      part(m, CHAR, x-2,29,13, x+2,32,18);
      light(m, edge, x-3,13,8, x-1,18,9);
      light(m, edge, x+1,13,8, x+3,18,9);
      light(m, core, x-1,13,8, x+1,18,9);
    }
    // Split flue with an open, glowing central seam.
    part(m, CHAR, -55,31,11, -41,35,21);
    part(m, "red_nether_bricks", -52,35,12, -44,42,20);
    light(m, edge, -51,35,11, -45,42,12);
    light(m, core, -49,35,10, -47,41,11);
    for (int x : new int[]{-54,-42}) {
      part(m, BASALT, x-2,35,9, x+2,43,22);
      part(m, COPPER, x-2,43,9, x+2,45,22);
      part(m, BRASS, x-1,45,11, x+1,47,18);
    }
    // A second set of scales climbs behind the target and becomes the neck.
    part(m, SCALE, 9,10,8, 23,32,22);
    for (int x : new int[]{0,32}) {
      part(m, CHAR, x-6,10,10, x+6,26,21);
      part(m, BASALT, x-4,26,10, x+4,38,20);
      for (int i=0; i<3; i++) {
        int y = 21+i*7;
        int h = i == 2 ? 3 : 4;
        part(m, "red_nether_bricks", x-6,y,9, x+6,y+h,10);
        light(m, (int)(time*.2F)%3 == i ? core : edge, x-4,y+1,8, x+4,y+h-1,9);
      }
      part(m, CHAR, x-5,38,10, x+5,41,21);
      part(m, COPPER, x-3,41,12, x+3,43,19);
      part(m, BRASS, x-2,43,13, x+2,45,18);
    }
    part(m, CHAR, 9,32,-9, 23,40,21);
    part(m, SCALE, 11,40,-9, 21,43,19);
    for (int z = -8; z <= 16; z += 6) {
      part(m, COPPER, 13,43,z, 19,45,z+3);
      part(m, BRASS, 15,45,z, 17,47,z+2);
    }
    // Cheek plates and ember eyes occupy the block directly over the valve.
    part(m, CHAR, 8,32,-18, 24,42,-9);
    part(m, BASALT, 14,42,-17, 18,44,-10);
    part(m, "red_nether_bricks", 10,32,-21, 22,35,-18);
    part(m, CHAR, 11,35,-24, 21,38,-18);
    part(m, COPPER, 14,38,-21, 18,42,-18);
    for (int s = -1; s <= 1; s += 2) {
      int eye = 16+s*5;
      part(m, "bone_block_side", eye-1,32,-23, eye+1,35,-21);
      part(m, CHAR, eye-3,42,-14, eye+3,45,-10);
      part(m, BRASS, eye-1,45,-13, eye+1,48,-10);
      light(m, edge, eye-2,38,-19, eye+2,41,-18);
      light(m, core, eye-1,38,-20, eye+1,40,-19);
      part(m, COPPER, eye-3,41,-20, eye+3,43,-18);
      int nostril = 16+s*3;
      light(m, core, nostril-1,38,-23, nostril+1,39,-21);
    }
  }
}
