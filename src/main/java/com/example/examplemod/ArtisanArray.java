package com.example.examplemod;

/**
 * The Sunwell Gate and Iron Mantis have independent frames. The front of each
 * model is -Z. Leave the full block above the Resonance rune and the chain
 * at (+1,+1,-1) free for the player's hand.
 */
final class ArtisanArray {
  private static final String GOLD = "gold_block", SUN = "red_sandstone_top",
      FLAME = "orange_terracotta", WINE = "red_nether_bricks", HONEY = "cut_sandstone",
      SHADE = "brown_terracotta", LAPIS = "lapis_block", JADE = "emerald_block",
      PLATE = "netherite_block", RUST = "copper_block", HINGE = "iron_block",
      CARAPACE = "workshop/mantis_chitin", SLATE = "polished_deepslate", EDGE = "smooth_stone",
      OCHRE = "workshop/sunwell_ochre";

  private ArtisanArray() {}

  static void build(WorkshopGeometry m, boolean ring, float time, boolean active) {
    if (ring) sunwell(m, time, active);
    else mantis(m, active);
  }

  private static void stone(WorkshopGeometry m, String texture,
      float x, float y, float z, float X, float Y, float Z) {
    m.material(texture);
    m.box(0xffffff, x,y,z, X,Y,Z);
  }

  private static void fire(WorkshopGeometry m, int tint,
      float x, float y, float z, float X, float Y, float Z) {
    m.material("white_concrete");
    m.glow(tint, x,y,z, X,Y,Z);
  }

  private static void wings(WorkshopGeometry m, String texture,
      float x, float y, float z, float X, float Y, float Z) {
    stone(m, texture, x,y,z, X,Y,Z);
    stone(m, texture, -X,y,z, -x,Y,Z);
  }

  private static void rays(WorkshopGeometry m, int tint,
      float x, float y, float z, float X, float Y, float Z) {
    fire(m, tint, x,y,z, X,Y,Z);
    fire(m, tint, -X,y,z, -x,Y,Z);
  }

  // A vertically mounted sun disc. Its opening frames an XP orb against the
  // world behind it. The two low flights of steps point back to the bank.
  private static void sunwell(WorkshopGeometry m, float time, boolean active) {
    int rim = active ? 0xfffee2 : 0xffba3d;
    int glow = active ? 0xb6ff54 : 0xff6624;
    stone(m, SHADE, -39,0,8, 39,4,24);
    stone(m, SUN, -38,4,8, 38,9,24);
    stone(m, HONEY, -36,9,9, 36,13,23);
    stone(m, WINE, -35,13,10, 35,16,22);
    stone(m, SUN, -23,0,24, 23,5,37);
    stone(m, HONEY, -20,5,24, 20,9,32);
    stone(m, SUN, -16,9,23, 16,12,28);
    wings(m, SHADE, 24,0,-22, 39,4,8);
    wings(m, OCHRE, 25,4,-21, 38,9,8);
    wings(m, HONEY, 26,9,-20, 36,13,9);
    wings(m, WINE, 27,13,-18, 35,16,10);
    wings(m, SHADE, 8,0,-7, 24,4,8);
    wings(m, SUN, 8,4,-6, 25,7,8);
    wings(m, HONEY, 8,7,-5, 25,9,8);
    wings(m, WINE, 8,9,-4, 26,11,8);
    for (int i=0; i<4; i++) {
      int x = 21 - i*4;
      int color = i == (int)(time*(active ? .4F : .1F))%4 ? 0xe6ff74 : 0x8abc24;
      rays(m, color, x,11,-2, x+2,12,4);
      rays(m, color, x-1,11,-1, x,12,3);
    }
    // A crown of rays with a negative-space stair cut into the inner edge.
    // The pale carrier stone is visible behind the gold inlay from either side.
    stone(m, OCHRE, -19,16,10, 19,21,22);
    stone(m, HONEY, -13,21,11, 13,28,21);
    stone(m, GOLD, -7,23,9, 7,28,11);
    stone(m, WINE, -9,18,9, 9,23,10);
    stone(m, WINE, -9,21,10, 9,23,11);
    fire(m, glow, -6,20,8, 6,21,9);
    wings(m, HONEY, 13,21,11, 22,31,21);
    wings(m, HONEY, 18,31,11, 27,53,21);
    wings(m, HONEY, 13,53,11, 22,61,21);
    wings(m, HONEY, 8,28,11, 13,31,21);
    wings(m, HONEY, 13,31,11, 18,35,21);
    wings(m, HONEY, 13,49,11, 18,53,21);
    wings(m, HONEY, 8,53,11, 13,57,21);
    wings(m, GOLD, 8,28,9, 13,31,11);
    wings(m, GOLD, 13,28,9, 18,35,11);
    wings(m, GOLD, 18,35,9, 22,49,11);
    wings(m, GOLD, 13,49,9, 18,56,11);
    wings(m, GOLD, 8,53,9, 13,57,11);
    stone(m, HONEY, -13,57,11, 13,61,21);
    stone(m, GOLD, -8,57,9, 8,61,11);
    stone(m, OCHRE, -19,61,10, 19,65,22);
    // Paired flames lean away from the portal. A lapis arrow carries the
    // eye along the rising stroke from red stone into gold.
    wings(m, WINE, 22,53,12, 32,57,20);
    wings(m, FLAME, 27,47,13, 34,53,19);
    wings(m, SUN, 27,53,10, 35,57,12);
    wings(m, SUN, 29,57,10, 35,61,15);
    wings(m, GOLD, 32,61,11, 35,64,14);
    wings(m, LAPIS, 18,53,9, 24,58,11);
    wings(m, GOLD, 22,58,10, 26,61,13);
    wings(m, FLAME, 27,39,12, 33,46,21);
    wings(m, GOLD, 33,41,14, 39,44,19);
    rays(m, rim, 23,39,9, 27,46,11);
    rays(m, rim, 27,41,9, 30,44,12);
    // Three tall center plumes with a descending row of scales on each side.
    stone(m, WINE, -5,65,11, 5,73,21);
    stone(m, SUN, -4,73,12, 4,77,20);
    stone(m, GOLD, -2,77,13, 2,80,19);
    stone(m, GOLD, -3,65,9, 3,70,11);
    fire(m, rim, -1,69,8, 1,75,9);
    wings(m, FLAME, 5,65,12, 12,70,20);
    wings(m, GOLD, 8,70,13, 12,75,19);
    wings(m, WINE, 12,65,13, 19,68,19);
    wings(m, SUN, 16,68,14, 21,71,18);
    wings(m, GOLD, 19,71,14, 22,73,18);
    wings(m, LAPIS, 6,61,9, 14,65,10);
    wings(m, GOLD, 9,62,8, 11,64,9);
    falcons(m, rim);
    seed(m, time, active);
  }

  // Twin falcons look into the disc. The right beak holds the chain. The
  // red flight feathers are terraced in depth, so they read from the side.
  private static void falcons(WorkshopGeometry m, int rim) {
    wings(m, OCHRE, 26,16,-18, 36,27,11);
    wings(m, WINE, 26,16,11, 36,24,21);
    wings(m, HONEY, 25,27,-19, 37,32,8);
    wings(m, SHADE, 26,27,8, 36,31,11);
    wings(m, WINE, 25,32,-20, 37,42,-5);
    wings(m, WINE, 27,32,-5, 36,38,8);
    wings(m, HONEY, 26,42,-18, 36,45,-8);
    wings(m, GOLD, 26,35,-22, 36,39,-20);
    wings(m, LAPIS, 28,36,-23, 34,39,-22);
    rays(m, rim, 29,37,-24, 31,39,-23);
    wings(m, HONEY, 25,39,-21, 37,42,-20);
    stone(m, GOLD, 12,32,-20, 25,36,-12);
    stone(m, SUN, 19,36,-19, 25,38,-13);
    stone(m, GOLD, -34,32,-23, -28,35,-20);
    stone(m, SUN, -33,29,-23, -29,32,-20);
    wings(m, WINE, 27,38,-5, 35,42,8);
    wings(m, LAPIS, 27,19,-19, 35,25,-18);
    wings(m, GOLD, 29,20,-20, 33,24,-19);
    for (int i = 0; i<3; i++) {
      int z = -8+5*i;
      wings(m, FLAME, 27,42,z, 35,46+i*3,z+4);
      wings(m, GOLD, 28,46+i*3,z, 34,49+i*3,z+3);
      wings(m, WINE, 36,18,z, 38,26,z+3);
    }
  }

  // Build the vanilla-scale orb as a little floating, stepped jewel. Lime
  // outer facets surround a pale yellow core and a single high glint.
  private static void seed(WorkshopGeometry m, float time, boolean active) {
    float y = 42+(float)Math.sin(time*.16F);
    if (active) y -= 3*(float)Math.sin(m.progress()*Math.PI);
    stone(m, JADE, -8,y-4,13, 8,y+4,19);
    stone(m, JADE, -6,y-6,14, 6,y-4,18);
    stone(m, JADE, -6,y+4,14, 6,y+6,18);
    stone(m, JADE, -4,y-8,15, 4,y-6,17);
    stone(m, JADE, -4,y+6,15, 4,y+8,17);
    int lime = active ? 0xddff31 : 0x88e62e;
    fire(m, lime, -6,y-4,12, 6,y+4,13);
    fire(m, lime, -4,y-6,12, 4,y-4,14);
    fire(m, lime, -4,y+4,12, 4,y+6,14);
    fire(m, 0xe7ff48, -4,y-3,11, 4,y+3,12);
    fire(m, 0xfffeb7, -5,y+1,10, -2,y+4,11);
    // Two paths of sparks part at the crown and run down to the ledge.
    for (int i=0; i<4; i++) {
      float t = (time*(active ? .05F : .013F)+i*.25F)%1;
      float x = 3 + 12*(float)Math.sin(t*Math.PI);
      float h = 55-25*t;
      rays(m, i%2==0 ? 0xd3ff43 : 0x72ff88, x-1,h-1,8, x+1,h+1,9);
    }
  }

  // A six-legged sharpening automaton. Its two whetstones are the forelimbs.
  // They are drawn back into their slides until a repair has been paid for.
  private static void mantis(WorkshopGeometry m, boolean active) {
    int lens = active ? 0xd8ffdf : 0x5af7c9;
    // Tail skid under a divided wing case. A relieved spine gives the two
    // plates a seam all the way down to the rear drive.
    stone(m, SLATE, -13,0,26, 13,5,37);
    stone(m, PLATE, -11,5,27, 11,10,36);
    stone(m, RUST, -7,10,28, 7,15,35);
    stone(m, PLATE, -6,15,27, 6,20,36);
    stone(m, SLATE, -14,20,21, 14,26,37);
    stone(m, PLATE, -17,26,22, 17,42,37);
    stone(m, CARAPACE, -8,42,23, 8,49,34);
    stone(m, RUST, -6,49,24, 6,53,32);
    wings(m, CARAPACE, 17,28,24, 22,39,34);
    wings(m, WINE, 12,26,37, 17,37,39);
    for (int i=0; i<3; i++) {
      int x = i*4+1;
      wings(m, "mangrove_planks", x,28,37, x+3,40,40);
      wings(m, RUST, x,40,37, x+3,42,39);
    }
    // Split crimson hood, rose-gold leading edges and dark inner cheeks.
    stone(m, PLATE, -16,24,10, 16,42,21);
    stone(m, SLATE, -13,21,11, 13,24,21);
    stone(m, PLATE, -15,26,21, 15,42,22);
    stone(m, WINE, -15,42,10, 15,48,23);
    wings(m, CARAPACE, 1,48,11, 15,54,22);
    wings(m, CARAPACE, 1,54,12, 12,57,21);
    wings(m, RUST, 1,49,10, 15,53,11);
    wings(m, HINGE, 8,50,9, 12,52,10);
    wings(m, PLATE, 1,47,9, 5,49,10);
    wings(m, PLATE, 3,45,9, 7,47,10);
    rays(m, lens, 1,45,8, 3,47,10);
    wings(m, PLATE, 10,57,14, 12,60,18);
    wings(m, HINGE, 10,60,15, 14,62,17);
    wings(m, RUST, 14,60,14, 17,64,18);
    // Large compound eyes above two smaller work lights. Keep all four
    // on the camera-facing side of the hood, clear of the valve's silhouette.
    wings(m, SLATE, 2,32,9, 14,41,10);
    wings(m, RUST, 1,41,8, 13,44,10);
    rays(m, lens, 4,33,8, 8,39,9);
    rays(m, 0x218979, 8,33,8, 11,39,9);
    rays(m, 0xeffffc, 4,39,8, 6,41,9);
    wings(m, RUST, 10,25,9, 14,29,10);
    rays(m, active ? 0xfffadc : 0xffad4b, 11,26,8, 13,28,9);
    wings(m, HINGE, 3,25,8, 7,31,10);
    wings(m, EDGE, 1,22,8, 5,25,10);
    // Rear legs. The hip plates are locked to the body at shoulder height,
    // with each heel planted separately behind the grinding bed.
    wings(m, SLATE, 27,0,10, 37,4,22);
    wings(m, PLATE, 28,4,12, 36,10,20);
    wings(m, RUST, 29,10,13, 35,14,19);
    wings(m, PLATE, 30,14,14, 34,28,18);
    wings(m, SLATE, 28,28,12, 36,33,20);
    wings(m, RUST, 26,33,11, 38,39,21);
    wings(m, CARAPACE, 28,39,12, 36,43,20);
    wings(m, HINGE, 22,34,13, 26,38,19);
    wings(m, PLATE, 16,31,12, 22,41,20);
    wings(m, RUST, 17,41,12, 21,44,20);
    wings(m, CARAPACE, 15,44,12, 21,51,20);
    wings(m, HINGE, 16,51,13, 20,53,19);
    // Paired sliding stones flank the tool. A diamond grit stripe on each
    // inner edge passes up and down as the rams move inwards.
    wings(m, SLATE, 8,0,-6, 34,4,6);
    wings(m, PLATE, 11,4,-5, 31,8,5);
    wings(m, RUST, 12,8,-5, 30,10,5);
    wings(m, PLATE, 14,10,-4, 29,14,4);
    wings(m, SLATE, 24,14,-6, 33,25,6);
    wings(m, HINGE, 25,25,-4, 32,27,4);
    wings(m, RUST, 26,17,-7, 31,22,-6);
    wings(m, HINGE, 27,18,-8, 30,21,-7);
    wings(m, PLATE, 30,16,6, 33,20,14);
    float t = active ? m.progress() : 0;
    // Four ticks to close, four opposed sharpening passes, four ticks to retract.
    float stroke = Math.min(1, Math.min(6*t, 6*(1-t)));
    float sweep = 2*stroke*(float)Math.sin(t*6*Math.PI);
    for (int side = -1; side <= 1; side += 2) {
      float x = 12 - stroke*4;
      float y = 19 + side*sweep;
      float l = side == 1 ? x : -x-6;
      float r = l+6;
      stone(m, PLATE, side == 1 ? r : -24,17,-3, side == 1 ? 24 : l,22,3);
      float inner = side == 1 ? l : r-2;
      stone(m, "andesite", inner,y-3,-6, inner+2,y+5,6);
      float carrier = side == 1 ? l+2 : l;
      stone(m, RUST, carrier,y-2,-5, carrier+4,y+4,5);
      stone(m, HINGE, carrier,y+4,-4, carrier+4,y+5,4);
      fire(m, active ? 0xffc258 : 0x66c9de, carrier+1,y,-6, carrier+3,y+2,-5);
    }
    // Sparks escape the two contact faces on alternating strokes.
    if (active && t > .16F && t < .84F) {
      for (int i = 0; i < 3; i++) {
        float h = (t*5+i/3F)%1;
        rays(m, i == 1 ? 0xff8623 : 0xffef8e, 9+7*h,24+4*h,-8,
            10+7*h,25+4*h,-7);
      }
    }
    // Front stride. The right claw operates the actual hanging pull. The
    // matching left claw is free, with a yellow status light at the joint.
    wings(m, SLATE, 27,0,-23, 39,4,-10);
    wings(m, PLATE, 28,4,-21, 37,8,-11);
    wings(m, RUST, 29,8,-20, 36,12,-12);
    wings(m, PLATE, 31,12,-19, 36,29,-13);
    wings(m, CARAPACE, 29,26,-21, 31,32,-11);
    wings(m, RUST, 31,29,-21, 38,32,-11);
    wings(m, PLATE, 26,32,-22, 38,40,-10);
    wings(m, CARAPACE, 24,40,-20, 36,45,-12);
    wings(m, RUST, 24,34,-19, 26,40,-13);
    wings(m, CARAPACE, 15,33,-20, 24,40,-12);
    wings(m, PLATE, 12,33,-19, 15,36,-13);
    wings(m, RUST, 16,35,-21, 22,38,-20);
    wings(m, HINGE, 18,36,-22, 20,38,-21);
    wings(m, SLATE, 11,32,-20, 22,33,-12);
    wings(m, HINGE, 15,40,-18, 24,42,-14);
    wings(m, RUST, 28,35,-23, 35,38,-22);
    rays(m, active ? 0xfff7be : 0xec8738, 30,35,-24, 33,38,-23);
    wings(m, PLATE, 14,34,-12, 20,39,10);
    for (int z = -8; z<=4; z+=6) {
      wings(m, RUST, 14,39,z, 20,41,z+2);
      wings(m, RUST, 14,32,z, 20,34,z+2);
    }
  }
}
