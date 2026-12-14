package com.example.examplemod;

/**
 * Soul Willow and Ember Mill. Origin at the foot of the rune, with +X to the
 * operator's right and +Z towards the back. The real hanging valve is directly under the right lantern.
 */
final class SpiritArray {
  private static final String
      BARK = "workshop/willow_trunk", WOOD = "stripped_dark_oak_log",
      LEAF = "workshop/willow_bough", MOSS = "moss_block", ROOT = "rooted_dirt",
      BONE = "bone_block_side", GEM = "quartz_block_top", COPPER = "cut_copper",
      SHALE = "deepslate_bricks", IRON = "polished_blackstone", BRASS = "gold_block",
      STEEL = "iron_block", JADE = "dark_prismarine";
  private static final String
      MAPLE = "workshop/fox_canopy", SUN = "workshop/fox_gold", CEDAR = "dark_oak_log",
      LILAC = "workshop/moon_leaf", BUD = "workshop/moon_bloom", SILVER = "workshop/moon_trunk";
  private static final int WHITE = 0xffffff;
  private final WorkshopGeometry mesh;
  private final float time;
  private final boolean active;

  private SpiritArray(WorkshopGeometry mesh, float time, boolean active) {
    this.mesh = mesh;
    this.time = time;
    this.active = active;
  }

  static void build(WorkshopGeometry mesh, boolean ring, float time, boolean active) {
    if (ring) willow(mesh, time, active);
    else new SpiritArray(mesh, time, active).mill();
  }

  static void willow(WorkshopGeometry mesh, float time, boolean active) {
    var tree = new SpiritArray(mesh, time, active);
    switch (mesh.design()) {
      case 1 -> tree.foxfire();
      case 2 -> tree.moonwell();
      default -> tree.lanternheart();
    }
    if (active) tree.gather();
  }

  private void block(String tile, int x, int y, int z, int X, int Y, int Z) {
    mesh.material(tile);
    mesh.box(WHITE, x,y,z, X,Y,Z);
  }

  private void pair(String tile, int x, int y, int z, int X, int Y, int Z) {
    block(tile, x,y,z, X,Y,Z);
    block(tile, -X,y,z, -x,Y,Z);
  }

  private void glow(int tint, float x, float y, float z, float X, float Y, float Z) {
    mesh.material(GEM);
    mesh.glow(tint, x,y,z, X,Y,Z);
  }

  /** The roots leave the centre clear for XP. The gold-capped soul lantern
   * carries the real pull, and the three other lights channel the charge. */
  private void lanternheart() {
    roots();
    heartCup();
    heartwood();
    crown();

    // Four differently hung lights, each on the end of an actual bough.
    lantern(-30, 33, 0, 54, false);
    lantern(34, 39, 0, 53, false);
    lantern(-18, 35, -16, 56, false);
    lantern(16, 32, -16, 51, true);
  }

  // Form a pair of descending spirals only during the 24-tick XP transfer.
  // Keep the lights inside the clear space above the socket, including at full radius.
  private void gather() {
    for (int i = 0; i < 7; i++) {
      float t = (mesh.progress()*1.75F - .125F*i);
      if (t < 0 || t > 1) continue;
      float r = 6*(1-t);
      float angle = 9*t + (i%2)*(float)Math.PI;
      float x = r*(float)Math.cos(angle), z = r*(float)Math.sin(angle);
      float y = 30-14*t;
      float w = .65F + .175F*(float)Math.sin(t*Math.PI);
      glow(i%2 == 0 ? 0xa5ff45 : 0xfffc71, x-w,y,z-w, x+w,y+2*w,z+w);
    }
  }

  /** A hollowed knot with four living prongs enclosing the luminous heart. */
  private void heartCup() {
    block(BARK, -7,0,-6, 7,4,8);
    block(BARK, -5,4,-5, 5,8,8);
    block(JADE, -7,8,-6, 7,10,8);
    pair(BARK, 5,4,-2, 8,8,7);
    pair(BARK, 6,10,-5, 8,13,6);
    pair(BONE, 5,10,-6, 6,14,-3);
    pair(BONE, 4,10,4, 6,15,7);
    block(BRASS, -5,10,-6, 5,11,4);
    glow(active ? 0xffff97 : 0x64ebbb, -4,11,-5, 4,12,3);
    glow(active ? 0xb4ff43 : 0x29876f, -2,12,-3, 2,13,1);
    block(JADE, -3,4,-6, 3,8,-5);
    glow(0x91ffd3, -1,4,-7, 1,8,-6);
    glow(0x91ffd3, -2,6,-7, -1,7,-6);
    glow(0x91ffd3, 1,6,-7, 2,7,-6);
  }

  private void roots() {
    // Old logs twist around the open rune. White tips trace the root ends.
    block("mossy_cobblestone", -22,0,8, 22,5,38);
    pair(MOSS, 24,0,-24, 37,3,20);
    pair(ROOT, 22,0,9, 24,4,19);
    pair(BARK, 27,3,-21, 36,6,8);
    pair(MOSS, 24,3,-23, 27,6,-11);
    pair(MOSS, 24,6,-23, 27,9,-17);
    pair(BARK, 27,3,-24, 31,6,-21);
    pair(MOSS, 36,3,-12, 39,5,3);
    pair(BARK, 25,3,8, 37,7,19);
    pair(BARK, 23,4,10, 25,8,18);
    pair(BARK, 17,5,9, 23,11,20);
    pair(MOSS, 26,7,10, 39,10,17);
    pair(BARK, 20,11,12, 31,14,16);
    pair(BARK, 23,10,12, 28,11,16);
    pair(MOSS, 17,5,20, 22,8,24);
    pair(MOSS, 15,5,35, 20,10,38);
    pair(MOSS, 29,6,-6, 36,9,8);
    pair(LEAF, 25,6,-17, 31,8,-6);
    pair(LEAF, 31,6,-20, 36,8,-14);
    pair(BONE, 27,6,-22, 31,9,-17);
    pair(JADE, 28,9,-5, 37,11,5);
    pair(BRASS, 29,11,-4, 36,12,4);
    for (int s = -1; s <= 1; s += 2) {
      int x = 32*s;
      glow(active ? 0xfbff85 : 0x62ff9e, x-2,12,-3, x+3,14,2);
    }

    // A broken root at the front has sprouted around an exposed seed.
    block(MOSS, -19,0,-37, 19,3,-26);
    block(BARK, -22,3,-33, 22,6,-26);
    pair(MOSS, 8,6,-34, 18,9,-25);
    pair(LEAF, 18,6,-31, 24,8,-24);
    pair(BARK, 19,0,-34, 24,3,-24);
    pair(BARK, 22,3,-32, 24,6,-24);
    pair(MOSS, 13,3,-37, 18,6,-33);
    block(JADE, -8,6,-35, 8,7,-25);
    block(COPPER, -6,7,-34, 6,8,-27);
    glow(active ? 0xfffd94 : 0x8dff62, -4,8,-34, 4,9,-27);
    pair(BONE, 5,8,-34, 7,10,-28);
    pair(LEAF, 8,5,-37, 13,10,-34);
  }

  private void heartwood() {
    // A wide, hollow trunk. The scar below the mask conducts the captured XP.
    block(BARK, -17,5,10, 17,13,35);
    block(WOOD, -13,13,10, 15,22,33);
    block(BARK, -9,22,11, 15,30,32);
    block(BARK, -6,30,13, 20,42,30);
    block(WOOD, -2,42,13, 17,49,28);
    block(BARK, -11,49,12, 17,56,29);
    block(BARK, -5,56,13, 13,64,28);
    // Raised ridges on the two buttress roots spiral in opposite directions.
    block(BARK, -18,13,12, -13,21,22);
    block(BARK, -14,22,14, -9,30,23);
    block(BARK, -9,30,18, -6,32,26);
    block(BARK, 15,13,18, 20,28,26);
    block(WOOD, 15,28,20, 23,30,29);
    block(WOOD, 20,30,18, 23,39,29);
    block(BARK, -7,5,35, 15,12,38);
    block(BARK, -5,13,33, 12,20,36);
    block(BARK, -4,22,32, 8,29,34);
    block(BARK, 4,30,30, 16,40,33);
    block(LEAF, -16,11,9, -10,13,10);
    block(LEAF, -13,13,8, -8,17,10);
    block(MOSS, 11,13,8, 17,17,10);
    // Sap runs in a shallow zigzag below the knot in the bark.
    block(JADE, -5,6,9, 6,22,10);
    block(JADE, -4,22,9, 7,30,11);
    for (int i = 0; i < 8; i++) {
      int x = i < 3 ? -1 : i < 6 ? 1 : 0;
      int y = 6+3*i;
      int tint = (i+(int)(time*(active ? .42F : .08F)))%8;
      glow(tint < 2 ? 0xedff88 : 0x53efa2, x-1,y,8, x+2,y+3,9);
    }
    // The mask is let into the heartwood. Roots form the two inward-turning antlers.
    block(IRON, -6,30,10, 8,43,13);
    block(BONE, -7,34,9, -5,43,10);
    block(BONE, 7,34,9, 9,43,10);
    block(BONE, -5,40,9, 7,43,10);
    block(BONE, 0,35,9, 2,40,10);
    block(BONE, -4,33,9, 6,35,10);
    block(BONE, -3,30,9, -1,33,10);
    block(BONE, 3,30,9, 5,33,10);
    glow(active ? 0xf3ff90 : 0x69ffbd, -4,36,9, -1,39,10);
    glow(active ? 0xf3ff90 : 0x69ffbd, 3,36,9, 6,39,10);
    block(BARK, -8,43,10, -4,49,15);
    block(BARK, 6,43,10, 10,49,13);
    block(BONE, -8,47,8, -4,49,10);
    block(BONE, 6,47,8, 10,49,10);
    block(BONE, -5,49,8, -1,51,11);
    block(BONE, 3,49,8, 7,51,11);
    block(JADE, -4,43,10, 6,47,13);
    glow(active ? 0xffed79 : 0x47e9ac, -1,43,9, 3,47,10);
    block(MOSS, 9,35,11, 14,42,13);
    block(LEAF, 11,38,10, 15,41,11);
  }

  private void crown() {
    // Four bent limbs. The canopy bridges the gaps between their tips.
    block(BARK, -36,50,11, -11,57,20);
    block(BARK, -35,54,-3, -28,61,11);
    block(BARK, -20,53,0, -13,59,11);
    block(BARK, -19,56,-19, -13,62,0);
    block(BARK, 17,49,10, 37,55,21);
    block(BARK, 30,53,-4, 38,60,10);
    block(BARK, 13,51,-19, 19,56,10);
    block(BARK, 10,51,10, 17,56,12);

    // Crown silhouette. Deliberately heavier on the left, with a split in the rear.
    block(LEAF, -50,56,-5, -39,64,8);
    block(LEAF, -39,57,11, -18,64,23);
    block(LEAF, -39,61,-6, -20,68,11);
    block(LEAF, -39,62,-21, -20,64,-6);
    block(LEAF, -20,62,-16, 3,68,5);
    block(LEAF, -18,59,5, -5,66,12);
    block(LEAF, -18,57,12, -5,66,24);
    block(LEAF, -24,60,24, -5,67,36);
    block(LEAF, -5,56,28, 12,66,38);
    block(LEAF, 13,56,10, 30,66,23);
    block(LEAF, 13,59,-5, 30,66,10);
    block(LEAF, 30,60,-5, 39,67,15);
    block(LEAF, 39,56,-3, 51,64,6);
    block(LEAF, 10,56,-20, 28,62,-5);
    block(LEAF, 28,57,-13, 38,60,-5);
    block(LEAF, 3,58,-11, 10,66,13);
    block(LEAF, -5,64,13, 13,69,28);
    block(LEAF, 13,59,23, 21,66,33);
    block(LEAF, -34,68,-5, -5,74,15);
    block(LEAF, -22,68,-19, 6,73,-5);
    block(LEAF, -5,68,-5, 21,76,13);
    block(LEAF, -5,69,13, 23,74,21);
    block(LEAF, 21,67,-3, 33,72,13);
    block(LEAF, -13,66,15, -5,73,24);
    block(LEAF, -22,74,-5, -5,79,11);
    block(LEAF, -5,76,-5, 11,78,13);
    block(LEAF, -13,73,20, -5,76,26);
    block(LEAF, -5,66,28, 12,71,34);

    // Long hanging tendrils and seed lights at the tips.
    vine(-49, 48, 56, -1);
    vine(-39, 34, 61, -5);
    vine(-36, 45, 54, -3);
    vine(-35, 50, 62, -19);
    vine(-27, 54, 62, -13);
    vine(-11, 53, 62, -16);
    vine(-4, 54, 62, -14);
    vine(21, 44, 56, -21);
    vine(29, 50, 57, -12);
    vine(43, 49, 56, 1);
    vine(37, 38, 56, -8);
    vine(-23, 35, 62, -11);
    vine(-19, 49, 60, 30);
    vine(18, 48, 59, 26);
    block(LEAF, -39,54,-8, -35,61,-5);
    block(LEAF, 36,56,-8, 40,57,-5);
    // Drooping leaf clusters turn from blue at the bough to green over the seed.
    block(LEAF, -48,52,2, -40,56,7);
    block(LEAF, -36,51,0, -35,58,4);
    block(LEAF, -39,45,-6, -36,53,-5);
    block(LEAF, 20,50,-22, 21,56,-16);
    block(LEAF, 40,53,-2, 49,56,1);
    block(LEAF, -32,54,-20, -28,62,-15);
    block(LEAF, 24,48,-19, 28,56,-13);
    block(LEAF, -15,60,-21, -8,62,-19);
    block(MOSS, -17,62,-21, -8,66,-16);
    block(MOSS, -24,64,-19, -20,67,-14);
    block(MOSS, 19,62,-17, 24,65,-8);
    block(MOSS, 24,62,-8, 30,65,-5);
    block(MOSS, -45,54,-4, -41,56,1);
    block(MOSS, -39,51,13, -36,57,19);
    block(MOSS, 38,55,6, 40,60,10);
  }

  private void vine(int x, int y, int top, int z) {
    int mid = (top+y+3)/2;
    block(LEAF, x,mid,z, x+3,top,z+3);
    block(MOSS, x,y+3,z, x+3,mid,z+3);
    glow(active ? 0xfffe90 : 0xadff72, x+1,y,z+1, x+3,y+3,z+3);
  }

  private void lantern(int x, int y, int z, int height, boolean pull) {
    block(IRON, x-1,y+12,z-1, x+1,height,z+1);
    block(pull ? BRASS : JADE, x-5,y,z-5, x+5,y+2,z+5);
    block(IRON, x-5,y+9,z-5, x+5,y+11,z+5);
    block(COPPER, x-3,y+11,z-3, x+3,y+12,z+3);
    for (int i = -5; i <= 3; i += 8) for (int j = -5; j <= 3; j += 8)
      block(JADE, x+i,y+2,z+j, x+i+2,y+9,z+j+2);
    // A pear-shaped flame inside the cage. Only the front lamp carries a chain.
    glow(active ? 0x9eff44 : 0x3df3be, x-3,y+2,z-3, x+3,y+7,z+3);
    glow(active ? 0xd2ff57 : 0x48fcbd, x-2,y+7,z-2, x+2,y+9,z+2);
    glow(active ? 0xffffaa : 0xc2fff5, x-1,y+3,z-4, x+1,y+7,z-3);
    if (!pull) {
      block(COPPER, x-2,y-1,z-2, x+2,y,z+2);
    }
  }

  /** Foxfire. A lacquered mask guards a small votive brazier. The wind
   * has bent the main limb to the left, taking most of the canopy with it. */
  private void foxfire() {
    foxGarden();
    block(CEDAR, -19,8,10, 20,13,34);
    block(CEDAR, -16,13,15, 18,19,32);
    block(CEDAR, -5,19,17, 19,27,34);
    block(CEDAR, 2,27,16, 21,42,31);
    block(CEDAR, 9,42,15, 23,53,27);
    block(WOOD, 4,53,15, 19,62,26);
    block(CEDAR, -13,62,12, 17,68,23);
    // Two roots curl over the foundation and climb the side of the trunk.
    block(WOOD, -22,13,17, -16,17,24);
    block(WOOD, -16,19,19, -5,24,27);
    block(CEDAR, -19,17,20, -16,21,26);
    block(WOOD, -9,24,20, -5,28,26);
    block(WOOD, 18,13,21, 23,19,30);
    block(WOOD, 19,19,24, 23,27,33);
    block(WOOD, 11,28,31, 19,43,35);
    block(WOOD, 15,43,27, 22,55,32);
    block(CEDAR, 9,55,26, 17,63,31);
    block(MAPLE, -21,13,26, -16,18,30);
    block(SUN, -14,24,21, -9,26,25);
    // Scarlet ropes and the braided knot behind the mask.
    block("red_terracotta", -12,13,10, 16,16,15);
    block(WOOD, -10,16,11, 12,19,15);
    block("stripped_mangrove_log", -5,19,12, 14,23,17);
    block(CEDAR, -6,23,12, 14,27,17);
    block("red_terracotta", -5,27,12, 15,30,16);
    block(CEDAR, -4,30,12, 9,45,16);
    block(WOOD, -4,45,13, 9,52,17);
    pair(BRASS, 2,20,10, 4,30,12);
    for (int i = 0; i < 5; i++) {
      int tint = (i + (int)(time*(active ? .34F : .08F)))%5;
      glow(tint == 0 ? 0xfffea5 : 0xff8034, -1,14+3*i,9, 1,17+3*i,10);
    }
    foxMask();
    autumn();
    paperLamp(-32,34,0,51,false);
    paperLamp(-18,37,-16,55,false);
    paperLamp(16,32,-16,54,true);
    paperLamp(32,35,0,58,false);
  }

  private void foxGarden() {
    block("tuff_bricks", -22,0,8, 22,5,37);
    block(WOOD, -22,5,10, 22,8,35);
    pair("tuff_bricks", 22,0,9, 37,5,21);
    pair("tuff_bricks", 25,0,-24, 37,4,9);
    pair(WOOD, 22,5,11, 35,8,19);
    pair(WOOD, 26,4,-21, 34,7,9);
    pair(MAPLE, 30,7,-21, 37,10,-9);
    pair(SUN, 24,7,-22, 30,9,-15);
    pair(SUN, 26,7,5, 36,9,9);
    pair("stripped_mangrove_log", 25,7,-6, 38,9,5);
    pair(IRON, 26,9,-5, 37,11,4);
    pair(BRASS, 29,11,-3, 34,12,2);
    for (int side = -1; side <= 1; side += 2) {
      int x = side*31;
      glow(active ? 0xfffb8f : 0xff9235, x-1,12,-2, x+2,15,1);
    }
    block("tuff_bricks", -23,0,-35, 23,3,-25);
    pair(SUN, 13,3,-32, 24,5,-24);
    pair(MAPLE, 7,3,-37, 16,6,-32);
    block(WOOD, -7,3,-35, 7,5,-25);
    block("stripped_mangrove_log", -6,5,-34, 6,6,-26);
    block(BRASS, -1,6,-33, 1,7,-27);
    pair(BRASS, 1,6,-30, 4,7,-29);
    // The opening in the lacquered cup looks straight down into the coals.
    block(IRON, -8,0,-7, 8,3,8);
    pair(CEDAR, 3,3,-5, 6,8,6);
    block(CEDAR, -3,4,1, 3,7,5);
    block("stripped_mangrove_log", -8,8,-6, 8,10,7);
    block(BRASS, -6,10,-5, 6,11,6);
    glow(active ? 0xfffaa2 : 0xff9226, -4,11,-3, 4,12,4);
    pair(IRON, 5,11,-5, 7,13,6);
    pair(BRASS, 6,13,-5, 8,15,-3);
    pair(BRASS, 6,13,4, 8,15,6);
    block(IRON, -5,11,-5, 5,12,-3);
    block(IRON, -5,11,4, 5,12,6);
    block(BRASS, -1,5,-6, 1,8,-4);
    glow(0xffb738, -2,4,-6, 2,5,-4);
  }

  private void foxMask() {
    String red = "red_wool";
    block(BONE, -8,36,11, 8,44,12);
    block(BONE, -6,33,11, 6,36,12);
    block(BONE, -4,30,11, 4,33,12);
    block(BONE, -2,28,11, 2,30,12);
    // Raised cheeks, copper brows, bright inward-facing eyes and a narrow muzzle.
    pair(red, 5,41,10, 8,43,11);
    pair(red, 3,40,10, 5,42,11);
    pair(red, 5,34,10, 6,36,11);
    pair(red, 6,36,10, 8,37,11);
    pair(IRON, 4,37,10, 7,40,11);
    pair(IRON, 2,36,10, 4,39,11);
    glow(active ? 0xfffe91 : 0xff9331, -5,37,9, -3,39,10);
    glow(active ? 0xfffe91 : 0xff9331, 3,37,9, 5,39,10);
    block(GEM, -2,32,10, 2,39,11);
    block(IRON, -2,32,9, 2,34,10);
    block(red, -1,30,10, 1,32,11);
    block(red, -1,40,10, 1,44,11);
    pair(red, 1,41,10, 2,43,11);
    pair(BONE, 3,44,11, 8,47,12);
    pair(BONE, 5,47,11, 8,50,12);
    pair(BONE, 6,50,11, 8,52,12);
    pair(red, 5,44,10, 7,47,11);
    pair(red, 6,47,10, 7,49,11);
  }

  private void autumn() {
    block(CEDAR, -35,52,9, -4,56,18);
    block(CEDAR, -29,56,10, 4,62,18);
    block(CEDAR, -3,52,11, 4,56,16);
    block(WOOD, -36,51,-4, -29,57,9);
    block(WOOD, -20,55,-19, -14,60,9);
    block(CEDAR, 13,54,-19, 19,59,15);
    block(CEDAR, 19,53,9, 32,58,18);
    block(WOOD, 28,58,-5, 35,62,12);
    // Low branch points to the west. The top spray is blown across the trunk.
    block(MAPLE, -54,52,-6, -36,60,8);
    block(SUN, -48,60,-7, -28,64,8);
    block(MAPLE, -36,57,-8, -22,60,10);
    block(SUN, -39,51,-16, -29,57,-6);
    block(MAPLE, -39,56,10, -29,63,23);
    block(SUN, -35,63,10, -22,68,20);
    block(MAPLE, -39,64,-6, -18,71,10);
    block(SUN, -28,60,-18, -13,64,9);
    block(SUN, -27,56,-20, -20,60,-12);
    block(MAPLE, -23,64,-20, -2,71,-6);
    block(MAPLE, -18,64,-6, -6,71,12);
    block(SUN, -18,61,23, 4,67,32);
    block(MAPLE, -22,67,23, 15,73,36);
    block(MAPLE, -22,71,-12, 7,77,13);
    block(SUN, -20,77,-4, -1,80,13);
    block(MAPLE, -18,68,13, 17,75,21);
    block(SUN, -13,60,-12, 10,64,8);
    block(MAPLE, -6,66,-5, 18,71,12);
    block(MAPLE, 10,59,-20, 23,65,-5);
    block(SUN, 10,59,-5, 23,65,12);
    block(MAPLE, 23,62,-7, 37,69,17);
    block(SUN, 17,62,17, 30,68,23);
    block(SUN, 13,63,23, 21,67,33);
    block(MAPLE, 35,56,-4, 49,62,6);
    block(SUN, 38,53,-3, 54,56,7);
    block(SUN, 27,56,-15, 36,62,-5);
    block(MAPLE, 31,51,-16, 39,56,-8);
    // Tips, paired and staggered like a maple's palmate leaves.
    block(SUN, -53,49,-4, -47,52,-1);
    block(MAPLE, -40,48,-17, -34,51,-10);
    block(MAPLE, -36,52,-20, -30,55,-16);
    block(MAPLE, -34,51,18, -30,56,22);
    block(SUN, -22,60,-22, -12,64,-18);
    block(MAPLE, -7,57,-14, 1,60,-7);
    block(SUN, -5,55,-11, -1,57,-6);
    block(MAPLE, 6,61,-18, 10,64,-12);
    block(SUN, 35,60,8, 39,62,16);
    block(MAPLE, 42,50,-4, 49,53,1);
  }

  private void paperLamp(int x, int y, int z, int height, boolean pull) {
    block(CEDAR, x-1,y+14,z-1, x+1,height,z+1);
    block(CEDAR, x-4,y+12,z-4, x+4,y+14,z+4);
    block(pull ? BRASS : CEDAR, x-5,y,z-5, x+5,y+2,z+5);
    block("red_terracotta", x-5,y+2,z-5, x+5,y+4,z+5);
    block("red_terracotta", x-5,y+10,z-5, x+5,y+12,z+5);
    glow(active ? 0xfff9b4 : 0xffba50, x-5,y+4,z-5, x+5,y+10,z+5);
    block("red_terracotta", x-1,y+4,z-6, x+1,y+10,z-5);
    block("red_terracotta", x-3,y+6,z-6, x-1,y+8,z-5);
    block("red_terracotta", x+1,y+6,z-6, x+3,y+8,z-5);
    glow(0xfff7be, x-1,y+6,z-7, x+1,y+8,z-6);
    if (!pull) {
      block(BRASS, x-1,y-2,z-1, x+1,y,z+1);
    }
  }

  /** Moonwell. The boughs grow in two directions, leaving an opening
   * for a crescent above a shallow spring. The roots cradle a lotus. */
  private void moonwell() {
    spring();
    moonBranches();
    moon();
    flowers();
  }

  private void spring() {
    block("polished_basalt_side", -24,0,8, 24,4,38);
    block(IRON, -24,4,8, 24,6,38);
    block(JADE, -20,6,10, 20,7,35);
    // Dark water catches the moonlight between the two old roots.
    mesh.material("packed_ice");
    mesh.box(0x4851af, -14,7,10, 14,8,32);
    block(SILVER, -22,6,8, -7,10,10);
    block(SILVER, 7,6,8, 23,10,10);
    pair(SILVER, 14,7,10, 20,11,35);
    pair(SILVER, 9,8,13, 14,11,31);
    pair(SILVER, 14,6,35, 21,9,38);
    pair(LILAC, 15,11,28, 20,14,34);
    pair("polished_basalt_side", 24,0,-24, 37,4,20);
    pair(IRON, 24,4,-23, 37,6,17);
    pair(SILVER, 24,6,9, 34,9,16);
    pair(SILVER, 26,6,-1, 34,9,9);
    pair(SILVER, 24,6,-16, 31,9,-1);
    pair(LILAC, 27,6,-23, 38,8,-16);
    pair(BUD, 28,8,-20, 35,10,-16);
    pair(LILAC, 30,9,5, 36,12,15);
    pair(SILVER, 24,9,-8, 28,12,0);
    pair(LILAC, 28,9,-7, 37,11,3);
    pair(BUD, 30,11,-5, 35,13,1);
    for (int side = -1; side <= 1; side += 2) {
      int x = 32*side;
      glow(active ? 0xe9ff96 : 0x9df7ff, x-1,13,-3, x+2,15,0);
    }
    block("polished_basalt_side", -24,0,-35, 24,3,-24);
    block(IRON, -22,3,-34, 22,4,-25);
    block(JADE, -18,4,-33, 18,5,-26);
    pair(SILVER, 5,5,-30, 22,7,-26);
    pair(LILAC, 9,5,-34, 18,7,-30);
    pair(BUD, 14,7,-31, 21,8,-25);
    block(SILVER, -5,5,-30, 5,6,-26);
    glow(0xb199ff, -3,6,-30, 3,7,-26);

    // Four petals unfold around the centre. Their tips light inwards during collection.
    block(IRON, -7,0,-6, 7,3,8);
    block(SILVER, -4,3,-3, 4,6,8);
    block(LILAC, -6,6,-6, 6,8,6);
    pair(BUD, 4,8,-4, 7,11,5);
    block(BUD, -4,8,4, 4,11,7);
    block(BUD, -4,8,-7, 4,10,-4);
    pair(GEM, 5,11,-2, 7,13,3);
    block(GEM, -3,11,5, 3,13,7);
    block(GEM, -2,10,-7, 2,11,-5);
    glow(active ? 0xeaff7e : 0x85e9ff, -4,8,-4, 4,10,4);
    glow(active ? 0xffffa4 : 0xd7feff, -2,10,-2, 2,12,2);
  }

  private void moonBranches() {
    // The roots climb the back of the spring. A narrow window remains between the trunks.
    block(SILVER, -21,11,12, -10,21,28);
    block(SILVER, -17,21,15, -6,27,31);
    block(SILVER, -13,27,18, -2,32,30);
    block(SILVER, -8,32,20, -1,42,30);
    block(SILVER, -8,42,17, -3,49,27);
    block(SILVER, -18,49,15, -4,56,25);
    block(SILVER, -26,54,7, -19,66,19);
    block(SILVER, -22,56,19, -14,64,23);
    block(SILVER, 12,11,11, 21,21,28);
    block(SILVER, 7,21,14, 18,28,34);
    block(SILVER, 10,28,17, 20,39,31);
    block(SILVER, 14,39,16, 22,53,27);
    block(SILVER, 18,53,12, 26,60,23);
    block(SILVER, 19,60,8, 26,68,18);
    // Branches reaching forward under the two banks of blossoms.
    block(SILVER, -35,50,10, -18,54,17);
    block(SILVER, -34,50,-3, -28,56,10);
    block(SILVER, -19,54,-19, -14,58,14);
    block(SILVER, 26,55,9, 35,60,17);
    block(SILVER, 29,51,-4, 35,57,9);
    block(SILVER, 13,52,-18, 18,58,16);
    block(SILVER, 13,53,16, 18,59,19);
    // The arch is highest at the outside tips, framing the moon.
    block(SILVER, -19,58,10, -10,63,14);
    block(SILVER, -10,60,9, 8,64,14);
    block(SILVER, 8,58,9, 18,63,14);
    block(SILVER, -4,60,-11, 4,64,9);
    block(SILVER, -3,55,-3, 3,60,2);
    block(SILVER, -2,54,2, 2,57,10);
    // Glowing paths follow the hollow on either side of the water.
    for (int s = -1; s <= 1; s += 2) {
      int x = s*14;
      for (int i = 0; i < 4; i++) {
        int tint = (i + (int)(time*.14F))%4;
        int z = s > 0 ? 10 : 11;
        glow(tint == 0 ? 0xf4edff : 0x998aff, x-1,12+2*i,z, x+1,14+2*i,z+1);
      }
    }
  }

  /** A crescent in the actual open space between the limbs, with one suspended star. */
  private void moon() {
    int moon = active ? 0xfffead : 0xffcf6f;
    glow(moon, -8,35,10, -3,47,15);
    glow(moon, -6,47,10, 0,51,15);
    glow(moon, -3,51,10, 5,54,15);
    glow(moon, 5,51,10, 9,53,15);
    glow(moon, 9,49,10, 11,52,15);
    glow(moon, -6,31,10, 0,35,15);
    glow(moon, -3,28,10, 6,31,15);
    glow(moon, 6,29,10, 10,31,15);
    glow(moon, 10,30,10, 12,33,15);
    glow(moon, 4,37,10, 6,45,13);
    glow(moon, 1,40,10, 4,42,13);
    glow(moon, 6,40,10, 9,42,13);
    // The silvered lip catches the daylight along the dark side of the moon.
    glow(0xfff9e0, -8,36,9, -7,46,10);
    glow(0xfff9e0, -6,47,9, -4,50,10);
    glow(0xfff9e0, -6,32,9, -5,35,10);
    glow(0xfff9e0, -2,28,9, 5,29,10);
    glow(0xfff9e0, 4,40,9, 6,42,10);
    // Droplets fall from the lower point into the pool behind the lotus.
    for (int i = 0; i < 3; i++) {
      float y = 9 + (i*6 + 18 - (time*(active ? .72F : .21F))%18)%18;
      glow(i%2 == 0 ? 0xa3eaff : 0xb998ff, 0,y,11, 2,y+1,13);
    }
  }

  private void flowers() {
    // Two sloping masses separated over the centre of the arch.
    block(LILAC, -49,55,-6, -35,63,6);
    block(BUD, -53,51,-5, -46,55,5);
    block(LILAC, -40,57,6, -26,67,19);
    block(BUD, -34,54,19, -26,61,22);
    block(BUD, -35,56,-12, -27,64,6);
    block(LILAC, -35,64,-7, -18,73,6);
    block(BUD, -27,58,-19, -12,64,-6);
    block(LILAC, -18,64,-16, -7,73,6);
    block(BUD, -23,73,-3, -12,80,8);
    block(BUD, -22,66,7, -12,72,16);
    block(LILAC, -22,64,19, -7,74,33);
    block(BUD, -17,56,25, -7,64,36);
    block(LILAC, -7,62,14, 7,68,25);
    block(BUD, -7,64,25, 7,68,34);
    block(BUD, -7,64,-18, 7,68,8);
    block(LILAC, 9,58,-20, 24,67,7);
    block(BUD, 7,67,-18, 24,75,7);
    block(BUD, 7,64,7, 19,71,18);
    block(LILAC, 14,75,0, 24,79,14);
    block(BUD, 26,57,-14, 37,64,9);
    block(LILAC, 24,64,-7, 37,72,8);
    block(BUD, 26,60,9, 38,67,20);
    block(LILAC, 37,54,-6, 52,61,7);
    block(BUD, 41,49,-3, 47,54,6);
    block(BUD, 12,60,18, 24,70,27);
    block(LILAC, 8,55,27, 17,65,36);

    // Long blossoms trail down the outside. At the front the right one is the pull.
    bloom(-30,35,0,50,false);
    bloom(-18,35,-16,54,false);
    bloom(16,32,-16,52,true);
    bloom(30,36,0,51,false);
    tassel(-40,34,55,-6);
    tassel(-31,48,56,-12);
    tassel(-12,49,58,-13);
    tassel(-7,53,64,-17);
    tassel(20,46,58,-17);
    tassel(36,34,54,-7);
    tassel(48,48,54,2);
    tassel(-16,49,56,28);
    tassel(11,48,55,30);
  }

  private void bloom(int x, int y, int z, int top, boolean pull) {
    block(SILVER, x-1,y+13,z-1, x+1,top,z+1);
    block(LILAC, x-4,y+10,z-4, x+4,y+13,z+4);
    block(BUD, x-6,y+7,z-6, x+6,y+10,z+6);
    block(BUD, x-4,y+5,z-4, x+4,y+7,z+4);
    glow(active ? 0xc2ff8a : 0xb0f0ff, x-3,y+2,z-3, x+3,y+5,z+3);
    if (pull) block(BRASS, x-5,y,z-5, x+5,y+2,z+5);
    else glow(0xffffff, x-1,y,z-1, x+1,y+2,z+1);
  }

  private void tassel(int x, int low, int high, int z) {
    int mid = (low+high)/2;
    block(LILAC, x,mid,z, x+4,high,z+4);
    block(BUD, x,low+2,z, x+3,mid,z+3);
    glow(0xefd6ff, x+1,low,z+1, x+3,low+2,z+3);
  }

  /** A furnace-driven mill. The front arm catches filings, the left side
   * is a quench trough and a live furnace drives the stone from the right. */
  private void mill() {
    block(SHALE, -39,0,8, 39,7,23);
    block(IRON, -8,0,23, 8,6,37);
    block(COPPER, -6,6,23, 6,9,37);
    block(IRON, -5,9,23, 5,11,36);
    pair(WOOD, 8,0,-6, 39,6,8);
    pair(IRON, 8,6,-7, 39,8,8);
    pair(WOOD, 9,8,-6, 25,13,8);
    pair(COPPER, 9,13,-6, 25,16,8);
    pair(IRON, 10,0,-7, 14,6,-6);
    pair(IRON, 33,0,-7, 37,6,-6);
    pair(COPPER, 11,2,-8, 13,4,-7);
    pair(COPPER, 34,2,-8, 36,4,-7);
    pair(IRON, 12,8,-7, 23,13,-6);
    pair(STEEL, 14,10,-8, 21,11,-7);

    // A cast-iron bed below the rotating stone. The bottom of the wheel clears it by a pixel.
    block(IRON, -22,7,9, 22,10,23);
    block(COPPER, -12,10,9, 12,11,23);
    block(IRON, -5,11,22, 5,39,24);
    pair(IRON, 22,7,10, 39,10,22);
    // The inner cheeks of the bearing blocks are kept back from the moving face.
    pair(IRON, 17,16,2, 23,38,8);
    pair(COPPER, 16,32,0, 23,41,2);
    pair(IRON, 17,38,2, 23,41,8);
    pair(STEEL, 17,41,0, 22,43,7);
    pair(IRON, 22,22,8, 27,38,21);
    pair(COPPER, 22,38,8, 27,42,21);
    pair(STEEL, 19,33,-1, 21,36,0);

    // Exposed counterweight and ram above the trough.
    block(COPPER, -38,10,9, -24,15,23);
    block(IRON, -37,15,10, -28,17,22);
    block(IRON, -36,37,11, -27,41,21);
    block(STEEL, -33,17,14, -31,37,18);
    float lift = 4 + 4*(float)Math.sin(2*angle());
    mesh.material("raw_iron_block");
    mesh.box(WHITE, -37,17+lift,10, -28,27+lift,14);
    mesh.box(WHITE, -37,17+lift,18, -28,27+lift,22);
    mesh.material(COPPER);
    mesh.box(WHITE, -37,17+lift,14, -33,27+lift,18);
    mesh.box(WHITE, -31,17+lift,14, -28,27+lift,18);
    block(IRON, -35,41,13, -27,44,20);
    block(COPPER, -34,44,14, -29,46,19);
    block(IRON, -36,37,10, -28,41,11);
    block(STEEL, -33,38,9, -31,40,10);
    mesh.material(IRON);
    mesh.box(WHITE, -36,20+lift,9, -29,24+lift,10);
    mesh.material(STEEL);
    mesh.box(WHITE, -34,21+lift,8, -31,23+lift,9);

    block(COPPER, -39,8,-7, -25,10,8);
    block(COPPER, -39,10,-7, -37,15,8);
    block(COPPER, -27,10,-7, -25,15,8);
    block(COPPER, -37,10,-7, -27,12,-5);
    block(COPPER, -37,12,-7, -34,14,-5);
    block(COPPER, -30,12,-7, -27,14,-5);
    block(COPPER, -37,10,6, -27,15,8);
    mesh.material("packed_ice");
    mesh.box(0x529af1, -37,10,-5, -27,13,6);
    glow(0x7cceff, -35,13,-3, -32,14,-2);
    glow(0x4596fa, -34,12,-7, -30,13,-5);

    // Front catch pan. A pair of brass runners frame the slatted grate.
    block(SHALE, -8,0,-38, 8,5,-8);
    block(IRON, -8,5,-39, 8,7,-8);
    pair(COPPER, 6,7,-39, 8,11,-8);
    block(IRON, -6,7,-39, 6,10,-36);
    glow(active ? 0xff851f : 0xd33b11, -6,7,-36, 6,8,-9);
    for (int z = -35; z < -9; z += 4)
      block(IRON, -6,8,z, 6,10,z+2);

    stoker();
    abrasive();
    if (active) {
      // Scatter chips into the empty space over the tray, clear of the stone and fingers.
      for (int i = 0; i < 6; i++) {
        float u = (time*.12F + i/6F) % 1;
        float x = (i%2 == 0 ? 1 : -1)*(1 + 5*u);
        float y = 17 + (i%3+2)*7*u*(1-u);
        float z = 7 - 14*u;
        glow(u < .5F ? 0xfffa90 : 0xff751c, x-.75F,y,z-.75F, x+.75F,y+1.5F,z+.75F);
      }
    }
  }

  private float angle() {
    // Exactly one revolution per repair, with no change of pose when the pulse ends.
    float t = active ? mesh.progress() : 0;
    return t*t*(3-2*t) * (float)(2*Math.PI);
  }

  private void stoker() {
    block("red_nether_bricks", 25,8,-6, 39,31,8);
    block("red_nether_bricks", 27,10,8, 39,32,22);
    block(IRON, 25,31,-6, 39,34,8);
    block(COPPER, 27,32,8, 38,34,21);
    block(IRON, 28,34,0, 38,44,19);
    block(COPPER, 27,44,-1, 39,46,20);
    block(IRON, 28,46,1, 38,48,19);
    block(COPPER, 29,35,-1, 37,37,0);
    block(IRON, 29,38,-2, 37,43,0);
    for (int x = 30; x <= 35; x += 2)
      glow(active ? 0xffd669 : 0xff7828, x,39,-3, x+1,42,-2);
    // A recessed firebox, bright slots behind the iron bars.
    block(IRON, 26,13,-7, 38,27,-6);
    glow(active ? 0xffb626 : 0xe3440a, 27,15,-7.5F, 37,23,-7);
    mesh.material(IRON);
    for (int i = 0; i < 3; i++) mesh.box(WHITE, 29+3*i,14,-8, 30+3*i,24,-7.5F);
    block(COPPER, 27,25,-8, 37,27,-7);
    // Side vents at the chimney's base.
    for (int i = 0; i < 3; i++) {
      int z = 2+6*i;
      glow(active ? 0xff9e2e : 0xdd4216, 38,36,z, 39,41,z+3);
    }

    // Mantle and linkage above the operating pull.
    block(WOOD, 14,32,-15, 19,40,0);
    block(IRON, 11,32,-22, 21,42,-15);
    block(COPPER, 11,42,-21, 21,44,-15);
    block(COPPER, 12,35,-23, 20,41,-22);
    block(STEEL, 14,36,-24, 18,40,-23);
  }

  /**
   * A 44-pixel abrasive. Each stone tile samples the angular position of the
   * advancing dark seams. The four bronze dogs travel with the wheel around
   * a stationary square bearing. The profile stays entirely on the voxel grid.
   */
  private void abrasive() {
    float phase = angle();
    float sine = (float)Math.sin(phase), cosine = (float)Math.cos(phase);
    mesh.material("workshop/millstone");
    for (int i = -5; i <= 5; i++) {
      int half = switch (Math.abs(i)) {
        case 5 -> 2;
        case 4 -> 3;
        case 3 -> 4;
        default -> 5;
      };
      for (int j = -half; j <= half; j++) {
        int x = 4*j, y = 34+4*i;
        float u = i*cosine - j*sine, v = i*sine + j*cosine;
        float seam = Math.min(Math.abs(u), Math.abs(v));
        // Fade the seam across the stone instead of snapping adjacent tiles on and off.
        int edge = i*i+j*j > 17 ? 255 : 192;
        int light = 119 + Math.round((edge-119)*Math.min(1, seam));
        int shade = light << 16 | (light-6) << 8 | (light-14);
        mesh.box(shade, x-2,y-2,12, x+2,y+2,22);
      }
    }
    // Square hub face and the four keys which secure the grinding surface.
    block(IRON, -6,28,10, 6,40,12);
    block(COPPER, -4,30,9, 4,38,10);
    block(STEEL, -2,32,8, 2,36,9);
    for (int i = 0; i < 4; i++) {
      float x = 14*cosine, y = 34+14*sine;
      mesh.material(COPPER);
      mesh.box(WHITE, x-3,y-3,10, x+3,y+3,12);
      mesh.material(STEEL);
      mesh.box(WHITE, x-1,y-1,9, x+1,y+1,10);
      float old = cosine;
      cosine = -sine;
      sine = old;
    }
  }
}
