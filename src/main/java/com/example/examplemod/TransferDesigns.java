package com.example.examplemod;

/**
 * Transfer Forge. Keep the real donor cup, the two sluices, the dial, the pull and the
 * receiving rune clear. The single block behind the sluices is a ground-level sill.
 * The working space above it belongs to the player, even while the forge is running.
 */
final class TransferDesigns {
  private static final String BASALT = "polished_basalt_side", CHAR = "polished_blackstone",
      SCALE = "polished_blackstone_bricks", COPPER = "copper_block", BRASS = "gold_block",
      IRON = "iron_block",
      TIMBER = "stripped_spruce_log", PLANK = "spruce_planks", BELT = "netherite_block";
  private static final int WHITE = 0xffffff;

  static void build(WorkshopGeometry m, float time, boolean active) {
    switch (m.design()) {
      case 0 -> cinderMaw(m, time, active);
      case 1 -> echoBloom(m, time, active);
      case 2 -> triphammer(m, time, active);
    }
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

  // Split a geode around the intake and let the cut faces rise out of the
  // earth. A freed amethyst answers a second, inverted one above the rune.
  // Their pulse travels below the open sluice to the flowering chorus root.
  private static void echoBloom(WorkshopGeometry m, float time, boolean active) {
    String shell = "smooth_basalt", seam = "calcite", gem = "amethyst_block";
    int spark = active ? 0xffedcc : 0xbaffff;
    int glow = active ? 0xff8e8f : 0xcc70ff;
    part(m, shell, -55,0,3, -42,3,16);
    part(m, shell, -58,3,-4, -38,5,18);
    part(m, shell, -67,5,-5, -31,9,21);
    part(m, seam, -64,9,-3, -32,11,18);
    part(m, gem, -62,11,-2, -35,13,17);
    part(m, CHAR, -56,13,-6, -40,16,7);
    // Broken, stepped rim. Leave a fissure in front to show the crown of
    // small crystals growing beneath the bowl rather than concealing it.
    for (int side = -1; side <= 1; side += 2) {
      int x = -48 + side*14;
      part(m, shell, x-4,2,2, x+4,5,17);
      part(m, shell, x-4,2,-7, x+4,5,2);
      part(m, shell, x-5,5,-8, x+5,9,-5);
      part(m, seam, x-4,9,-7, x+4,12,-3);
      part(m, gem, x-3,12,-6, x+3,15,-3);
      int edge = -48+side*21;
      part(m, shell, edge-2,9,8, edge+2,19,21);
      part(m, shell, edge-2,5,2, edge+2,9,21);
      part(m, shell, x-4,9,18, x+4,22,22);
      part(m, seam, x-3,13,9, x+3,23,18);
      part(m, gem, x-3,14,8, x+3,24,9);
      part(m, gem, x-3,23,10, x+3,27,18);
      part(m, "purpur_block", x-2,27,11, x+2,30,16);
      light(m, glow, x-1,30,12, x+1,32,15);
      int ax = -48+side*9;
      part(m, gem, ax-2,13,10, ax+2,20,16);
      light(m, glow, ax-1,20,12, ax+1,22,15);
    }
    part(m, gem, -54,13,10, -42,16,18);
    part(m, "budding_amethyst", -52,16,11, -44,20,17);
    light(m, glow, -50,20,12, -46,23,16);
    light(m, spark, -49,23,13, -47,25,15);
    // The seam descends into a pointed keystone, mirroring the shard above.
    part(m, gem, -55,5,-7, -41,10,-5);
    part(m, gem, -53,3,-6, -43,5,-4);
    part(m, gem, -51,1,-6, -45,3,-3);
    light(m, glow, -53,7,-8, -43,9,-7);
    light(m, spark, -50,5,-8, -46,7,-7);
    light(m, glow, -49,3,-7, -47,5,-6);
    // Offset the two halves of the cut to give the floating shard a light
    // side and a dark side. The live crystal dips towards the donor.
    float y = 37 + (float)Math.sin(time*.11F) - 2*(float)Math.sin(m.progress()*Math.PI);
    part(m, gem, -54,y-3,11, -48,y+4,20);
    part(m, "purpur_block", -48,y-3,11, -42,y+4,20);
    part(m, gem, -52,y-6,12, -44,y-3,19);
    part(m, gem, -52,y+4,12, -44,y+7,19);
    light(m, glow, -50,y-9,14, -46,y-6,17);
    light(m, glow, -50,y+7,14, -46,y+10,17);
    light(m, spark, -49,y-3,10, -47,y+4,11);
    light(m, spark, -52,y,10, -49,y+2,11);
    light(m, spark, -47,y,10, -44,y+2,11);

    // A shattered ribbon crosses the single low sill. Nothing intrudes
    // into the player's free space between donor and receiving rune.
    part(m, "obsidian", -30,2,14, -21,5,20);
    part(m, gem, -25,5,15, -20,9,19);
    part(m, gem, -13,2,14, -7,6,20);
    for (int i = 0; i < 4; i++) {
      int x = -23+i*4;
      float h = 12+2*(float)Math.sin(i+time*.12F);
      light(m, i == (int)(time*(active ? .45F : .1F))%4 ? spark : glow,
          x,h-1,16, x+2,h+1,18);
    }

    // A displaced patch of pale End stone. The high stem is deliberately
    // off center so the two islands have radically different weight.
    String rock = "end_stone", bark = "purple_terracotta", bud = "purpur_block";
    part(m, rock, -7,0,12, 7,6,22);
    part(m, rock, 7,0,10, 26,7,21);
    part(m, rock, 26,0,9, 33,7,19);
    part(m, rock, 16,3,4, 26,8,10);
    part(m, rock, 10,8,-4, 23,12,10);
    part(m, rock, 23,8,-2, 26,11,10);
    part(m, rock, 26,7,-4, 36,12,10);
    part(m, rock, 36,9,3, 39,12,10);
    // The stepped root curls under the floating island and flowers downwards.
    part(m, bark, 19,5,-2, 26,8,4);
    part(m, bark, 26,4,0, 32,7,4);
    part(m, bud, 29,2,-1, 34,4,5);
    light(m, spark, 30,1,1, 33,2,4);
    part(m, bark, 29,7,-6, 33,12,-4);
    part(m, bark, 31,12,-4, 33,14,0);
    part(m, gem, 28,5,-6, 34,7,-3);
    light(m, glow, 30,4,-5, 32,5,-4);
    part(m, bark, 10,12,-3, 22,16,7);
    part(m, bud, 9,12,-5, 23,15,-3);
    part(m, bark, 24,7,10, 35,17,19);
    part(m, bark, 23,17,11, 33,25,20);
    part(m, bark, 13,19,12, 23,25,19);
    part(m, bark, 12,25,11, 20,37,19);
    part(m, bark, 10,33,3, 20,39,11);
    part(m, bark, 12,35,-13, 18,40,3);
    part(m, bark, 30,12,0, 35,14,10);
    part(m, bud, 29,14,0, 36,16,6);
    // One branch curls towards the rune and arrests an inverted shard.
    // The other reaches upwards with a half-open chorus flower.
    part(m, bark, 4,29,12, 12,34,18);
    part(m, bark, -4,29,12, 4,38,18);
    part(m, bud, -6,31,11, 6,35,12);
    part(m, bud, -6,34,12, -4,40,19);
    part(m, bud, 4,34,12, 6,40,19);
    part(m, gem, -3,38,13, 3,42,17);
    light(m, glow, -2,42,14, 2,45,16);
    part(m, gem, -3,23,13, 3,29,17);
    light(m, glow, -2,20,14, 2,23,16);
    for (int i=0; i<3; i++) {
      float drop = (time*(active ? .085F : .023F)+i/3F)%1;
      float h = 19 - 12*drop;
      light(m, spark, -1,h-1,14, 1,h,16);
    }
    part(m, bark, 27,25,12, 34,32,19);
    part(m, bark, 31,32,13, 37,38,19);
    part(m, bud, 28,38,10, 39,43,21);
    part(m, rock, 30,43,12, 37,46,19);
    part(m, gem, 29,36,9, 33,42,10);
    part(m, gem, 34,36,9, 38,42,10);
    light(m, spark, 32,40,8, 35,43,9);
    light(m, spark, 32,46,14, 35,48,17);
    // The fully open blossom holds the pull between its lower petals.
    part(m, bud, 11,32,-20, 21,42,-13);
    part(m, rock, 13,35,-22, 19,41,-20);
    light(m, spark, 14,36,-23, 18,40,-22);
    part(m, bud, 12,42,-20, 20,46,-16);
    part(m, gem, 14,46,-19, 18,48,-16);
    for (int x : new int[]{8,21}) {
      part(m, bud, x,34,-21, x+3,42,-14);
      part(m, gem, x,35,-23, x+3,40,-21);
      light(m, glow, x,40,-22, x+3,41,-21);
    }
  }

  // An older smithy. Leather bellows squeeze on either side of the flue,
  // then the redstone latch lets go and the hammer falls in its guides.
  private static void triphammer(WorkshopGeometry m, float time, boolean active) {
    // The bounds sampler sees the raised rest pose and the bottom
    // pose at tick 16. Keep both ends of the moving head within that sweep.
    float cycle = (time % 16) / 16;
    float lift = active ? Math.min(1, Math.min(cycle*1.6F,(1-cycle)*5F)) : 1;
    int fire = active ? 0xffd25d : 0xff7824;
    // A brick hearth, ash door and exposed coals below the cup.
    part(m, "deepslate_bricks", -71,0,-6, -25,4,23);
    part(m, "bricks", -70,4,-5, -26,12,22);
    part(m, "smooth_stone", -71,12,-6, -25,14,23);
    part(m, BELT, -56,14,-7, -40,16,7);
    part(m, BASALT, -36,14,-4, -28,16,4);
    part(m, BELT, -58,4,-6, -38,12,-5);
    light(m, 0xcc3621, -56,5,-7, -40,11,-6);
    light(m, fire, -55,6,-8, -41,8,-7);
    for (int x = -54; x <= -42; x += 4)
      part(m, BELT, x,8,-8, x+2,11,-7);
    part(m, "bricks", -57,14,9, -39,29,22);
    part(m, BELT, -57,29,8, -39,32,23);
    part(m, "bricks", -54,32,10, -42,43,21);
    // The flue cap is hollow so the coals read from above, too.
    part(m, BASALT, -56,43,8, -40,46,11);
    part(m, BASALT, -56,43,20, -40,46,23);
    part(m, BASALT, -56,43,11, -53,46,20);
    part(m, BASALT, -43,43,11, -40,46,20);
    part(m, CHAR, -53,43,11, -43,44,20);
    light(m, fire, -51,44,14, -45,45,17);
    // Bellows concertina between wooden platens. Copper nozzles meet the
    // centre stack through the ash chamber behind the donor cup.
    part(m, COPPER, -58,17,13, -57,24,18);
    part(m, COPPER, -39,17,13, -38,24,18);
    for (int x : new int[]{-64,-32}) {
      part(m, PLANK, x-6,14,9, x+6,17,22);
      float fold = active ? 2.5F + lift : 3.5F;
      for (int i=0; i<3; i++) {
        float y = 17+i*fold, next = 17+(i+1)*fold;
        part(m, "brown_terracotta", x-5,y,11, x+5,next-1,20);
        part(m, "red_terracotta", x-6,next-1,10, x+6,next,21);
      }
      float top = 17+3*fold;
      part(m, PLANK, x-6,top,9, x+6,top+2,22);
      part(m, BELT, x-2,top+2,10, x+2,top+4,21);
      part(m, COPPER, x-1,top+4,12, x+1,top+4.5F,19);
      part(m, "dark_oak_planks", x-4,4,-6, x+4,12,-5);
      part(m, BELT, x-3,7,-7, x+3,9,-6);
      part(m, IRON, x-1,7,-8, x+1,9,-7);
    }
    // A narrow timber rack runs beneath the channel, carrying the redstone
    // signal from the controller back to the bellows.
    part(m, TIMBER, -25,3,15, 10,7,19);
    part(m, BELT, -25,7,14, 9,9,18);
    for (int i=0; i<8; i++) {
      int x = -24+i*4;
      light(m, active && i == 7-(int)(8*cycle) ? 0xff592f : 0x961e19,
          x,9,15, x+3,10,17);
    }
    // The right half is open under the counter. Paired bands hold the timber feet.
    for (int x : new int[]{13,34}) {
      part(m, BELT, x-4,0,-6, x+4,3,22);
      for (int z : new int[]{-5,15}) {
        part(m, TIMBER, x-3,3,z, x+3,7,z+6);
        part(m, TIMBER, x-3,9,z, x+3,11,z+6);
        part(m, BELT, x-4,7,z-1, x+4,9,z+7);
      }
    }
    part(m, PLANK, 8,11,-7, 40,14,23);
    part(m, PLANK, -7,11,9, 8,14,23);
    part(m, BELT, 8,14,-7, 24,16,8);
    part(m, "smooth_stone", -7,14,9, 7,18,23);
    part(m, BELT, -6,18,8, 6,21,22);
    // The moving hammer and catch stay behind the item. A short red pulse
    // announces the end of the lift just before the head drops.
    part(m, TIMBER, 10,14,9, 22,35,22);
    part(m, TIMBER, 28,14,10, 36,35,21);
    part(m, PLANK, 22,17,13, 28,23,18);
    part(m, TIMBER, -7,35,9, 39,41,22);
    part(m, BELT, -6,41,10, 6,45,21);
    part(m, BELT, -7,33,9, 7,35,22);
    part(m, IRON, -3,28+4*lift,12, 3,33,19);
    part(m, BELT, -6,23+4*lift,9, 6,28+4*lift,22);
    part(m, IRON, -5,21+4*lift,10, 5,23+4*lift,21);
    part(m, COPPER, -3,24+4*lift,8, 3,28+4*lift,9);
    part(m, BELT, 27,41,9, 37,44,22);
    part(m, COPPER, 29,44,11, 35,46,20);
    for (int i=0; i<4; i++) {
      int y = 18+4*i;
      part(m, BELT, 27,y,9, 37,y+3,10);
      light(m, lift*4 > i && active ? 0xff462e : 0x821b14, 29,y+1,8, 35,y+2,9);
    }
    // A thin redstone return is let into the counter directly under the
    // rising indicator. One line of power, from the pull to the drop weight.
    part(m, BELT, 26,14,-5, 38,15,7);
    part(m, COPPER, 26,15,-5, 28,16,7);
    part(m, COPPER, 36,15,-5, 38,16,7);
    light(m, active ? 0xf4422e : 0x881c19, 31,15,-5, 33,16,7);
    part(m, BELT, 29,14,-8, 35,16,-5);
    light(m, active ? 0xff772d : 0x881c19, 31,12,-8, 33,14,-7);
    // The pull-operated redstone latch slides in an open iron fork.
    part(m, TIMBER, 12,35,-20, 20,41,9);
    for (int z : new int[]{-17,-3,5}) {
      part(m, BELT, 11,33,z, 21,35,z+3);
      part(m, BELT, 11,41,z, 21,43,z+3);
      part(m, BELT, 11,35,z, 12,41,z+3);
      part(m, BELT, 20,35,z, 21,41,z+3);
    }
    part(m, TIMBER, 11,32,-20, 21,35,-17);
    part(m, BELT, 11,32,-21, 21,34,-20);
    part(m, BELT, 11,34,-21, 12,40,-20);
    part(m, BELT, 20,34,-21, 21,40,-20);
    part(m, COPPER, 11,40,-21, 12,42,-19);
    part(m, COPPER, 20,40,-21, 21,42,-19);
    part(m, IRON, 12,36,-21, 20,40,-20);
    float latch = 2*(1-lift);
    part(m, BELT, 15,34,-23, 17,37-latch,-21);
    part(m, "redstone_block", 14,37-latch,-23, 18,41-latch,-21);
    light(m, active && lift > .85F ? 0xffb366 : 0xea3322,
        15,38-latch,-24, 17,40-latch,-23);
  }

  private TransferDesigns() {}
}
