package com.example.examplemod;

/**
 * Soul Willow and Ember Mill. Origin at the foot of the rune, with +X to the
 * operator's right and +Z towards the back. The right lantern operates the array.
 */
final class SpiritArray {
  private static final String
      BARK = "workshop/willow_trunk", WOOD = "stripped_dark_oak_log",
      LEAF = "workshop/willow_bough", MOSS = "moss_block", ROOT = "rooted_dirt",
      BONE = "bone_block_side", GEM = "quartz_block_top", COPPER = "cut_copper",
      SHALE = "deepslate_bricks", IRON = "polished_blackstone", BRASS = "gold_block",
      STEEL = "iron_block", JADE = "dark_prismarine";
  private static final String
      SPRAY = "workshop/willow3_spray", TIP = "workshop/willow3_tips",
      MIST = "workshop/willow3_mist", RIBBON = "workshop/willow3_ribbon",
      GNARL = "workshop/willow3_bark", BRONZE = "workshop/willow3_bronze",
      FRET = "workshop/willow3_stone", EMBER = "workshop/willow3_ember";
  private static final int WHITE = 0xffffff;
  private final WorkshopGeometry mesh;
  private final float time, tick;
  private final boolean active;

  private SpiritArray(WorkshopGeometry mesh, float time, boolean active) {
    this.mesh = mesh;
    this.time = time;
    this.active = active;
    tick = active ? 24 * mesh.progress() : 0;
  }

  static void build(WorkshopGeometry mesh, boolean ring, float time, boolean active) {
    if (ring) willow(mesh, time, active);
    else new SpiritArray(mesh, time, active).mill();
  }

  static void willow(WorkshopGeometry mesh, float time, boolean active) {
    var tree = new SpiritArray(mesh, time, active);
    switch (mesh.design()) {
      case 1 -> tree.twinroot();
      case 2 -> tree.ghostwater();
      default -> tree.lanternheart();
    }
    if (active && mesh.design() != 0) tree.gather();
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

  /** The roots leave the centre clear for XP. The gold-capped lantern accepts a linked rod. */
  private void lanternheart() {
    roots();
    heartCup();
    heartwood();
    crown();

    // Four differently hung lights, each on the end of an actual bough.
    lantern(-34, 37, 3, 54, false);
    lantern(34, 39, 0, 53, false);
    lantern(-15, 38, -16, 56, false);
    lantern(16, 32, -16, 51, true);
    if (active) conduct();
  }

  // The bank has already accepted the orb. Follow that single server pulse,
  // including after a reload, rather than starting another on a rod swing.
  private int sap(float peak, int rest, int lit) {
    float strength = 1 - Math.abs(tick-peak)/2;
    if (strength <= 0) return rest;
    return net.minecraft.util.ARGB.srgbLerp(strength*strength*(3-2*strength), rest, lit);
  }

  private void conduct() {
    // Leave the root cup, then climb the exposed sap scar into the mask.
    // The eyes and forehead carry the light through the solid knot.
    if (tick > 3 && tick < 10) {
      float inward = Math.clamp((tick-3)/2, 0, 1);
      float rise = Math.clamp((tick-5)/5, 0, 1);
      float x = .5F + 2*(1-Math.abs(2*rise-1));
      spark(x, 13+4*inward+13*rise, 6.6F*inward, Math.min(tick-3,10-tick));
    }
    // Under the right bough, turn toward the player and follow the iron
    // hanger down to the working lantern. Keep the rod's hit area clear.
    if (tick > 12 && tick < 20) {
      float across = Math.clamp((tick-12)/3, 0, 1);
      float forward = Math.clamp((tick-15)/3.5F, 0, 1);
      float down = Math.clamp((tick-18.5F)/1.5F, 0, 1);
      spark(2+11.6F*across, 49.6F-5.6F*down, 6.6F-22.6F*forward, Math.min(tick-12,20-tick));
    }
  }

  private void spark(float x, float y, float z, float size) {
    float r = 1.4F*Math.min(1, size);
    mesh.material(GEM);
    mesh.luminousEffect(0xfffa86, x-r,y-r,z-r, x+r,y+r,z+r);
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
      mesh.material(GEM);
      mesh.luminousEffect(i%2 == 0 ? 0xa5ff45 : 0xfffc71, x-w,y,z-w, x+w,y+2*w,z+w);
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
    glow(sap(3,0x64ebbb,0xcaff5b), -4,11,-5, 4,12,3);
    glow(sap(4,0x29876f,0xffffa1), -2,12,-3, 2,13,1);
    block(JADE, -3,4,-6, 3,8,-5);
    int root = sap(2,0x91ffd3,0xffffa1);
    glow(root, -1,4,-7, 1,8,-6);
    glow(root, -2,6,-7, -1,7,-6);
    glow(root, 1,6,-7, 2,7,-6);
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
      glow(0x62ff9e, x-2,12,-3, x+3,14,2);
    }

    // A second shoot curls around each buried seed.
    pair(BARK, 36,5,-5, 39,9,3);
    pair(GNARL, 32,9,-10, 38,12,-5);
    pair(MOSS, 36,6,-17, 39,9,-11);
    pair(TIP, 30,9,-14, 36,11,-10);
    pair(SPRAY, 24,9,-22, 28,11,-18);
    pair(BONE, 27,12,-4, 29,14,3);
    pair(GNARL, 35,12,-3, 37,14,2);
    pair(BONE, 29,12,3, 34,14,5);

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
    glow(0x67e584, -4,8,-34, 4,9,-27);
    glow(0xabff7b, -3,9,-33, 3,11,-28);
    glow(0xe6ff8a, -2,11,-32, 2,12,-29);
    pair(GNARL, 7,7,-35, 8,11,-28);
    pair(BONE, 3,9,-32, 5,12,-28);
    pair(BARK, 16,9,-33, 20,11,-26);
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
      int tint = (i+(int)(time*.08F))%8;
      glow(sap(3+i, tint < 2 ? 0xedff88 : 0x53efa2, 0xffffa1), x-1,y,8, x+2,y+3,9);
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
    int eyes = sap(11,0x69ffbd,0xf3ff90);
    glow(eyes, -4,36,9, -1,39,10);
    glow(eyes, 3,36,9, 6,39,10);
    block(BARK, -8,43,10, -4,49,15);
    block(BARK, 6,43,10, 10,49,13);
    block(BONE, -8,47,8, -4,49,10);
    block(BONE, 6,47,8, 10,49,10);
    block(BONE, -5,49,8, -1,51,11);
    block(BONE, 3,49,8, 7,51,11);
    block(JADE, -4,43,10, 6,47,13);
    glow(sap(12.5F,0x47e9ac,0xffed79), -1,43,9, 3,47,10);
    // The white antlers grow from the mask into crooked branches.
    block(BONE, -8,43,8, -6,47,10);
    block(BONE, -13,48,8, -10,52,10);
    block(BONE, -10,48,8, -8,50,10);
    block(BONE, 10,43,8, 13,49,10);
    block(BONE, 13,48,8, 16,51,10);
    block(BONE, 16,46,8, 18,49,10);
    block(GNARL, -13,26,10, -9,31,14);
    block(BARK, -8,31,11, -6,36,16);
    block(GNARL, -8,36,12, -6,43,16);
    block(BARK, 8,22,9, 13,34,11);
    block(GNARL, 13,23,10, 16,29,11);
    block(MOSS, 9,35,11, 14,42,13);
    block(LEAF, 11,38,10, 15,41,11);
    block(SPRAY, -12,26,9, -8,30,10);
    block(TIP, 9,17,9, 16,19,10);
    block(JADE, -6,21,8, -3,24,9);
    block(JADE, 4,24,8, 6,28,9);
    block(BONE, -5,25,8, -4,28,9);
    block(BONE, 5,28,8, 6,30,9);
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
    block(SPRAY, -39,62,-21, -20,64,-6);
    block(LEAF, -20,62,-16, 3,68,5);
    block(LEAF, -18,59,5, -5,66,12);
    block(LEAF, -18,57,12, -5,66,24);
    block(LEAF, -24,60,24, -5,67,36);
    block(LEAF, -5,56,28, 12,66,38);
    block(LEAF, 13,56,10, 30,66,23);
    block(LEAF, 13,59,-5, 30,66,10);
    block(LEAF, 30,60,-5, 39,67,15);
    block(LEAF, 39,56,-3, 51,64,6);
    block(SPRAY, 10,56,-20, 28,62,-5);
    block(LEAF, 28,57,-13, 38,60,-5);
    block(LEAF, 3,58,-11, 10,66,13);
    block(LEAF, -5,64,13, 13,69,28);
    block(LEAF, 13,59,23, 21,66,33);
    block(SPRAY, -34,68,-5, -5,74,15);
    block(SPRAY, -22,68,-19, 6,73,-5);
    block(SPRAY, -5,68,-5, 21,76,13);
    block(LEAF, -5,69,13, 23,74,21);
    block(SPRAY, 21,67,-3, 33,72,13);
    block(LEAF, -13,66,15, -5,73,24);
    block(SPRAY, -22,74,-5, -5,79,11);
    block(SPRAY, -5,76,-5, 11,78,13);
    block(SPRAY, -13,73,20, -5,76,26);
    block(LEAF, -5,66,28, 12,71,34);

    // Long hanging tendrils and seed lights at the tips.
    vine(-49, 48, 56, -1);
    vine(-39, 34, 61, -5);
    vine(-36, 48, 54, -3);
    vine(-35, 50, 62, -19);
    vine(-27, 54, 62, -13);
    vine(-11, 51, 62, -16);
    vine(-4, 50, 62, -14);
    vine(21, 34, 56, -21);
    vine(29, 50, 57, -12);
    vine(43, 49, 56, 1);
    vine(37, 35, 56, -8);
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
    block(SPRAY, -17,62,-21, -8,66,-16);
    block(TIP, -24,64,-19, -20,67,-14);
    block(SPRAY, 19,62,-17, 24,65,-8);
    block(TIP, 24,62,-8, 30,65,-5);
    block(MOSS, -45,54,-4, -41,56,1);
    block(MOSS, -39,51,13, -36,57,19);
    block(MOSS, 38,55,6, 40,60,10);

    // The weeping crown falls lower around the two outer lanterns.
    block(SPRAY, -51,54,-7, -42,56,-4);
    block(LEAF, -41,49,-6, -39,56,0);
    block(TIP, -49,49,-6, -44,54,-3);
    block(SPRAY, -38,49,-16, -32,57,-8);
    block(LEAF, -29,53,-10, -23,59,-7);
    block(SPRAY, -24,55,-20, -19,61,-14);
    block(SPRAY, -14,57,-22, -7,60,-19);
    block(TIP, -17,67,-20, -11,70,-19);
    block(SPRAY, -8,64,-18, -2,68,-16);
    block(SPRAY, 3,52,-14, 8,58,-8);
    block(SPRAY, 12,50,-22, 19,56,-19);
    block(SPRAY, 29,53,-18, 36,57,-12);
    block(TIP, 25,62,-10, 30,64,-8);
    block(SPRAY, 40,51,-6, 46,56,-2);
    block(LEAF, 46,53,-6, 51,56,-3);
    drape(-39,39,45,-8,3,0);
    drape(-35,33,54,-8,4,2);
    drape(-29,48,53,-8,4,4);
    drape(-24,44,55,-19,3,6);
    drape(-19,50,60,-23,3,7);
    drape(-14,54,57,-23,3,9);
    drape(-10,38,62,-12,3,8);
    drape(8,39,56,-12,3,11);
    drape(32,39,53,-8,3,10);
    drape(36,48,57,-13,3,0);
    drape(46,48,53,-5,4,2);
    drape(-30,48,57,20,4,3);
    drape(23,48,56,21,4,4);
  }

  private void vine(int x, int y, int top, int z) {
    int mid = (top+y+3)/2;
    block(SPRAY, x,mid,z, x+3,top,z+3);
    block(TIP, x,y+3,z, x+3,mid,z+3);
    int heartbeat = Math.floorMod((int)(time*.17F) + x - z, 13);
    glow(heartbeat < 2 ? 0xe2ff86 : 0x83d87b, x+1,y,z+1, x+3,y+3,z+3);
  }

  private void lantern(int x, int y, int z, int height, boolean pull) {
    block(IRON, x-1,y+12,z-1, x+1,height,z+1);
    block(pull ? BRASS : JADE, x-5,y,z-5, x+5,y+2,z+5);
    block(IRON, x-5,y+9,z-5, x+5,y+11,z+5);
    block(COPPER, x-3,y+11,z-3, x+3,y+12,z+3);
    for (int i = -5; i <= 3; i += 8) for (int j = -5; j <= 3; j += 8)
      block(JADE, x+i,y+2,z+j, x+i+2,y+9,z+j+2);
    // A pear-shaped flame inside the cage. The gold base wraps the working lamp.
    glow(pull ? sap(20,0x3df3be,0xcaff44) : 0x3df3be, x-3,y+2,z-3, x+3,y+7,z+3);
    glow(pull ? sap(19,0x48fcbd,0xd2ff57) : 0x48fcbd, x-2,y+7,z-2, x+2,y+9,z+2);
    glow(pull ? sap(20,0xc2fff5,0xffffaa) : 0xc2fff5, x-1,y+3,z-4, x+1,y+7,z-3);
    if (pull) {
      // Lower the casing into the valve cell. The whole lamp responds to the rod.
      block(BRONZE, x-4,y-2,z-4, x+4,y,z+4);
      block(JADE, x-3,y-3,z-3, x+3,y-2,z+3);
      glow(sap(21,0x89ffc4,0xffffa1), x-2,y-4,z-2, x+2,y-3,z+2);
    } else {
      block(COPPER, x-2,y-1,z-2, x+2,y,z+2);
      block(GNARL, x-1,y-3,z-1, x+1,y-1,z+1);
      glow(0x89ffc4, x-1,y-5,z-1, x+1,y-3,z+1);
    }
  }

  // A wave of yellow-green light travels down the roots as the bank accepts XP.
  private int surge(float station, int rest) {
    if (!active) return rest;
    float distance = Math.abs(mesh.progress() - station);
    return distance < .085F ? 0xffffa1 : distance < .21F ? 0x9eff4f : rest;
  }

  /** Twinroot. A storm split this willow down to a stump. Two new trunks
   * have grown around a captive soul flame in the hollow between them. */
  private void twinroot() {
    burrow();
    forks();
    heartFire();
    twinCrown();
    fireCage(-33,33,0,51,false);
    fireCage(-18,39,-16,57,false);
    fireCage(16,32,-16,51,true);
    fireCage(34,37,0,54,false);
  }

  private void burrow() {
    // The burnt log has collapsed into the mud. Its two thick roots
    // curve around the opening, gradually dwindling to fingernails.
    block(ROOT, -23,0,8, 23,4,37);
    block(GNARL, -20,4,9, 20,10,36);
    pair(BARK, 20,4,10, 24,8,22);
    block(WOOD, -21,8,11, -20,11,22);
    pair(MOSS, 17,4,36, 23,6,38);
    pair(BARK, 23,0,10, 34,4,22);
    pair(GNARL, 24,4,10, 32,10,20);
    pair(BARK, 25,0,-8, 37,5,10);
    pair(GNARL, 24,5,0, 34,9,10);
    pair(GNARL, 30,5,-13, 37,8,0);
    pair(BARK, 26,0,-18, 36,5,-8);
    pair(BARK, 25,0,-23, 32,4,-18);
    pair(BONE, 24,4,-22, 29,7,-18);
    pair(MOSS, 25,5,-13, 30,8,-3);
    pair(SPRAY, 32,8,-11, 38,12,-4);
    pair(MOSS, 34,5,1, 39,10,14);
    pair(TIP, 34,10,4, 38,13,8);
    pair(MOSS, 22,8,16, 24,11,21);
    pair(SPRAY, 20,10,22, 22,13,29);

    // Three seeds protected by curved husks. Light runs from the front
    // through the long side roots before reaching the hollow.
    pair(JADE, 26,9,0, 33,10,9);
    pair(BRONZE, 26,10,0, 28,13,8);
    pair(BRONZE, 32,10,0, 34,13,8);
    for (int side : new int[]{-1,1}) {
      int x = 30*side;
      glow(surge(.28F,0x4dffb9), x-2,10,1, x+2,14,7);
      glow(surge(.31F,0xd2ff9d), x-1,14,3, x+1,15,6);
      glow(surge(.16F,0x40a881), x-1,8,-9, x+1,9,-4);
      glow(surge(.42F,0x40a881), x-1,10,11, x+1,11,17);
    }
    block(BARK, -23,0,-33, 23,4,-25);
    block(GNARL, -9,4,-36, 9,7,-26);
    pair(GNARL, 9,4,-32, 17,6,-25);
    pair(MOSS, 17,4,-32, 23,7,-24);
    pair(SPRAY, 9,6,-34, 13,10,-27);
    pair(TIP, 13,6,-30, 17,8,-25);
    pair(BONE, 5,7,-34, 7,10,-27);
    block(BRONZE, -5,7,-35, 5,9,-26);
    glow(surge(.05F,0x6dffae), -4,9,-34, 4,11,-27);
    glow(surge(.10F,0xeaffc3), -2,11,-33, 2,13,-29);

    // Exposed roots clasp a bronze wick directly under the flame.
    block(GNARL, -7,0,-5, 7,5,8);
    pair(BARK, 4,5,-5, 8,10,7);
    block(BARK, -4,5,-3, 4,8,8);
    block(BRONZE, -4,8,-6, 4,10,6);
    block(JADE, -6,10,-6, 6,11,7);
    pair(BRASS, 5,11,-5, 7,13,6);
    pair(BONE, 4,13,-2, 6,15,3);
    glow(surge(.86F,0x059f99), -5,11,-5, 5,12,6);
    glow(surge(.94F,0x47f6ce), -3,12,-3, 3,13,4);
    glow(surge(.98F,0xffffcc), -1,13,-1, 1,15,2);
  }

  private void forks() {
    // Both trunks are the same living stump below the hollow.
    block(GNARL, -20,10,11, 18,15,34);
    block(BARK, -14,15,13, 14,19,31);
    block(GNARL, -21,15,12, -14,24,28);
    block(BARK, -14,19,14, -10,27,29);
    block(GNARL, -18,24,19, -14,32,33);
    block(GNARL, -14,27,20, -6,32,36);
    block(WOOD, -10,19,23, 3,27,34);
    block(GNARL, -6,27,26, 4,35,37);
    block(BARK, -8,32,20, -6,43,34);
    block(BARK, -6,32,20, 0,35,26);
    block(GNARL, -6,35,21, 1,43,37);
    block(GNARL, -8,43,17, 2,52,32);
    block(WOOD, -8,48,10, 0,56,17);
    block(BARK, -19,48,11, -8,58,22);
    block(GNARL, -25,51,9, -19,61,19);
    block(GNARL, -19,58,13, -8,64,20);
    block(BARK, -13,56,22, -6,63,31);

    block(BARK, 14,15,12, 21,22,29);
    block(GNARL, 11,19,14, 14,23,31);
    block(GNARL, 14,22,14, 22,34,32);
    block(BARK, 11,23,19, 14,38,33);
    block(WOOD, 14,34,15, 21,46,30);
    block(GNARL, 10,38,19, 14,46,35);
    block(BARK, 8,46,16, 21,55,32);
    block(GNARL, 14,55,14, 23,63,26);
    block(GNARL, 9,55,19, 14,62,32);
    block(BARK, 21,48,11, 28,55,21);
    block(GNARL, 13,26,11, 19,35,14);
    block(BRONZE, 14,35,13, 20,40,15);
    block(GNARL, 14,40,11, 19,46,15);
    block(SPRAY, -23,20,9, -16,24,12);
    block(TIP, -23,24,12, -18,27,17);
    block(MOSS, -16,24,12, -11,27,14);
    block(MOSS, 14,17,9, 19,21,12);
    // Two shelves of luminous bracket fungi follow the bark seam.
    for (int i=0; i<2; i++) {
      int x=14+i*4, y=29+i*3;
      block(BRONZE, x-3,y,8, x+3,y+1,11);
      glow(surge(.51F,0x35c0a4), x-2,y+1,9, x+2,y+2,11);
    }
  }

  private void heartFire() {
    // The flame forks and gutters, collapsing inward on a pull.
    float breath = (float)Math.cos(time*.19F);
    float scale = active ? 1 - .62F*(float)Math.sin(mesh.progress()*Math.PI) : 1;
    block(BRONZE,-8,15,9, 10,19,13);
    block(IRON,-9,19,10, 11,21,19);
    pair(BRONZE, 7,21,10, 10,24,17);
    pair(BONE, 8,24,11, 10,27,14);
    glow(surge(.65F,0x138c96), -7,21,11, 7,22,16);
    float h = 22 + 8*scale;
    mesh.material(EMBER);
    mesh.glow(0xffffff, -7,22,11, 7,h,17);
    mesh.glow(0xffffff, -8,h,11, 8,h+6*scale,17);
    mesh.glow(0xffffff, -6,h+6*scale,11, 7,h+(11+breath)*scale,17);
    mesh.glow(0xffffff, 0,h+(11+breath)*scale,11, 5,h+(15+2*breath)*scale,17);
    mesh.glow(0xffffff, -8,h+6*scale,12, -6,h+(9-breath)*scale,16);
    glow(surge(.67F,0x63edca), -5,22,10, 5,h+3*scale,11);
    glow(surge(.66F,0xdeffbf), -3,22,9, 3,h+scale,10);
    glow(surge(.72F,0x61f8d1), -1,h+3*scale,10, 3,h+(8+breath)*scale,11);
  }

  private void twinCrown() {
    // The split in the wood carries all the way through the crown.
    block(GNARL,-35,51,-3, -28,56,15);
    block(BARK,-28,51,9, -25,56,16);
    block(BARK,-21,57,-18, -15,61,9);
    block(BARK,13,51,-20, 20,55,16);
    block(GNARL,28,54,-4, 37,59,14);

    // High, windswept western fan.
    block(LEAF,-54,50,-5, -40,59,7);
    block(SPRAY,-50,59,-7, -40,64,6);
    block(SPRAY,-40,56,-7, -27,66,8);
    block(LEAF,-40,56,8, -25,63,19);
    block(SPRAY,-38,63,8, -28,72,23);
    block(TIP,-38,66,-5, -27,72,8);
    block(LEAF,-36,52,-21, -27,56,-7);
    block(SPRAY,-39,56,-21, -27,64,-7);
    block(LEAF,-27,56,-16, -21,64,8);
    block(SPRAY,-27,64,-6, -21,74,8);
    block(SPRAY,-27,61,-21, -15,64,-16);
    block(SPRAY,-21,61,-16, -15,71,9);
    block(TIP,-24,71,-16, -15,76,-6);
    block(LEAF,-15,59,-17, -10,67,9);
    block(SPRAY,-15,67,-17, -10,73,-6);
    block(SPRAY,-18,71,-6, -6,77,9);
    block(LEAF,-10,59,-17, -6,71,7);
    block(LEAF,-15,64,9, -6,71,20);
    block(SPRAY,-24,64,9, -15,74,21);
    block(SPRAY,-23,57,22, -13,68,37);
    block(SPRAY,-13,63,20, -6,72,33);
    block(TIP,-20,74,9, -11,79,17);
    block(LEAF,-6,61,14, 5,66,32);
    block(SPRAY,-6,66,28, 7,69,37);

    // Lower eastern fan, with branches dipping over the bank.
    block(SPRAY,2,57,-17, 13,67,10);
    block(LEAF,7,55,10, 13,63,19);
    block(LEAF,13,55,-22, 23,61,14);
    block(SPRAY,13,61,-20, 23,70,6);
    block(SPRAY,13,63,6, 23,70,20);
    block(TIP,8,70,-14, 20,74,10);
    block(LEAF,23,55,9, 28,59,14);
    block(LEAF,23,54,-16, 36,62,-4);
    block(SPRAY,23,59,-4, 39,68,9);
    block(SPRAY,25,59,9, 39,67,20);
    block(TIP,28,56,-20, 37,60,-16);
    block(SPRAY,37,51,-7, 50,59,7);
    block(LEAF,40,59,-4, 47,64,6);
    block(TIP,50,50,-5, 55,55,3);
    block(SPRAY,9,63,20, 23,71,37);
    block(TIP,17,55,26, 24,63,35);
    block(TIP,2,67,-11, 12,70,7);
    block(LEAF,5,62,21, 9,66,33);

    // Weeping sprays at the extremities, with small buds at the tips.
    drape(-49,48,50,-4,3,0);
    drape(-40,35,56,-8,3,1);
    drape(-37,48,52,-20,4,2);
    drape(-31,48,52,-11,3,3);
    drape(-25,50,56,-16,3,4);
    drape(-15,54,59,-16,4,5);
    drape(-10,49,59,-14,4,6);
    drape(-16,50,57,31,3,7);
    drape(3,52,57,-16,3,8);
    drape(8,36,57,-16,3,9);
    drape(21,44,55,-22,4,10);
    drape(26,48,54,-11,5,11);
    drape(37,33,51,-8,3,12);
    drape(46,48,51,-6,4,13);
    drape(28,48,59,17,4,14);
    drape(12,49,63,32,3,15);
  }

  private void drape(int x, int y, int top, int z, int width, int phase) {
    int dz = z == -8 ? 3 : 3 + (phase & 1);
    int mid = y+(top-y+1)/2;
    if (top-y > 4) {
      block(mesh.design()==2 ? MIST : SPRAY, x,mid,z, x+width,top,z+dz);
      block(mesh.design()==2 ? RIBBON : TIP, x,y+2,z, x+width-1,mid,z+dz-1);
    } else {
      block(mesh.design()==2 ? RIBBON : TIP, x,y+1,z, x+width,top,z+dz);
    }
    int pulse = ((int)(time*.18F) + phase*3) % 11;
    int rest = pulse<2 ? 0xe2ff8c : 0x87dd83;
    glow(mesh.design() == 0 ? rest : surge(.05F + phase%3*.09F, rest),
        x,y,z, x+2,y+(top-y > 4 ? 2 : 1),z+2);
  }

  // A shallow bronze lantern built around a flickering flame. The
  // openwork casing leaves the colour of the captured soul visible.
  private void fireCage(int x, int y, int z, int height, boolean pull) {
    block(IRON, x-1,y+13,z-1, x+1,height,z+1);
    block(BRONZE, x-3,y+11,z-3, x+3,y+13,z+3);
    block(BRONZE, x-5,y+9,z-5, x+5,y+11,z+5);
    block(pull ? BRASS : BRONZE, x-5,y,z-5, x+5,y+2,z+5);
    for (int i=-4;i<4;i+=7) for (int j=-4;j<4;j+=7)
      block(IRON, x+i,y+2,z+j, x+i+1,y+9,z+j+1);
    mesh.material(EMBER);
    mesh.glow(0xffffff, x-3,y+2,z-3, x+3,y+9,z+3);
    glow(surge(.17F,0xabffce), x-1,y+3,z-4, x+1,y+7,z-3);
    if (!pull) block(COPPER, x-2,y-1,z-2, x+2,y,z+2);
  }

  /** Ghostwater. An old spillway runs through the crooked trunk. The
   * drooping leaves have gone silver above the fallen gate stones. */
  private void ghostwater() {
    shore();
    gate();
    overhang();
    votive(-33,34,0,52,false);
    votive(-16,33,-15,51,false);
    votive(16,32,-16,54,true);
    votive(33,34,0,53,false);
  }

  private void flow(boolean still, int x, int y, int z, int X, int Y, int Z) {
    mesh.material(still ? "water_still" : "water_flow");
    mesh.box(surge(.71F,still ? 0x327982 : 0x49c9bc),x,y,z,X,Y,Z);
  }

  private void shore() {
    // The fragments of the gate lie half sunk in the silt. Little
    // clipped pond plants light up in succession across the water.
    String base = "mossy_cobblestone";
    block(base,-24,0,8,24,4,38);
    block(SHALE,-23,4,9,23,6,37);
    flow(true,-12,6,9,12,8,24);
    pair(FRET,12,6,9,22,13,26);
    block(MOSS, -23,6,26, 23,9,36);
    block(SHALE,-12,6,24,12,10,26);
    pair(MOSS,17,13,10,22,16,17);
    pair(JADE,12,13,9,17,14,15);
    block(MIST,-23,9,27,-14,12,34);
    block(BARK,13,9,27,21,13,35);
    pair(JADE,9,8,11,12,11,17);
    pair(MOSS,7,8,12,9,10,16);
    pair(base,24,0,-21,37,4,20);
    pair(SHALE,24,4,-20,36,6,20);
    pair(FRET,24,6,7,36,9,19);
    pair(FRET,24,6,-21,36,10,-14);
    pair(JADE,24,6,-12,26,8,7);
    pair(JADE,34,6,-14,36,8,7);
    for (int s : new int[]{-1,1}) {
      int x = 30*s;
      flow(true,x-4,6,-14,x+4,8,7);
      block(JADE,x-4,8,-4,x+4,9,4);
      block(MOSS,x-3,9,-3,x+3,10,3);
      lily(x,10,0,.20F);
    }
    pair(BARK,26,9,12,35,12,16);
    pair(GNARL,31,12,9,35,14,15);
    pair(MIST,24,9,7,31,12,12);
    pair(MOSS,24,10,-22,32,12,-17);
    pair(TIP,30,12,-23,35,14,-17);
    block(base,-23,0,-38,23,4,-25);
    block(SHALE,-22,4,-37,22,6,-26);
    pair(FRET,8,6,-37,22,9,-26);
    block(JADE,-8,6,-37,8,9,-34);
    block(JADE,-8,6,-26,8,9,-25);
    flow(true,-8,6,-34,8,8,-26);
    block(MOSS,-5,8,-34,5,9,-26);
    lily(0,9,-30,.08F);
    pair(BARK,16,9,-35,22,11,-25);
    pair(MIST,13,11,-31,21,13,-25);
    pair(TIP,10,9,-36,16,10,-31);

    // The rune is the carved stone mouth of the spring.
    block(SHALE,-8,0,-6,8,5,8);
    block(FRET,-8,5,-7,8,8,8);
    pair(JADE,6,8,-7,8,11,8);
    block(JADE,-6,8,-7,6,11,-5);
    flow(true,-6,8,-5,6,10,8);
    block(MIST,-5,10,-4,5,11,6);
    glow(surge(.94F,0x65ffc8),-2,5,-8,2,7,-7);
    lily(0,11,0,.88F);
  }

  private void lily(int x, int y, int z, float beat) {
    block(RIBBON,x-3,y,z-3,x+3,y+1,z+3);
    block(BONE,x-4,y+1,z-2,x-2,y+3,z+2);
    block(BONE,x+2,y+1,z-2,x+4,y+3,z+2);
    block(GEM,x-2,y+1,z+2,x+2,y+3,z+4);
    block(GEM,x-2,y+1,z-4,x+2,y+2,z-2);
    glow(surge(beat,0x72ffd3),x-2,y+1,z-2,x+2,y+3,z+2);
    glow(surge(beat,0xfff5ac),x-1,y+3,z-1,x+1,y+4,z+1);
  }

  private void gate() {
    String stone = "tuff_bricks";
    // A lone gatepost still stands, gripped by the spreading roots.
    block(stone,-21,13,17,-12,24,26);
    block(FRET,-23,24,14,-10,27,28);
    block(JADE,-21,27,16,-12,29,26);
    block(stone,-23,29,14,-8,31,28);
    block(MOSS,-20,31,15,-10,32,25);
    block(BARK,-14,9,27,-6,17,35);
    block(BARK,-21,12,28,-14,16,34);
    block(GNARL,-14,17,28,-10,23,32);
    block(GNARL,-10,17,26,-6,21,31);
    block(BARK,-14,14,10,-11,24,17);
    block(GNARL,-20,16,12,-14,21,17);
    block(BARK,-20,21,14,-14,24,17);
    block(BARK,-11,14,15,-8,19,19);
    block(MIST,-22,20,9,-18,23,12);
    block(RIBBON,-23,23,10,-19,25,14);

    // The right-hand trunk leans over the fall, then flattens under its own weight.
    block(BARK,12,13,17,21,24,26);
    block(GNARL,12,13,26,21,25,35);
    block(GNARL,11,14,13,16,28,17);
    block(BARK,9,24,18,22,33,26);
    block(BARK,8,25,26,20,34,34);
    block(GNARL,7,33,14,20,43,26);
    block(BARK,6,34,26,16,43,37);
    block(GNARL,16,34,26,22,38,32);
    block(BARK,-6,43,12,15,51,30);
    block(BARK,-3,43,30,10,50,35);
    block(GNARL,-8,48,10,0,55,12);
    block(GNARL,-18,48,12,-6,57,24);
    block(BARK,-12,51,24,11,59,30);
    block(GNARL,15,43,16,23,51,29);
    block(BARK,19,51,12,28,58,22);
    block(MIST,16,39,11,23,42,14);
    block(MOSS,10,27,10,15,32,13);
    block(BONE,16,19,15,19,22,17);
    block(BRASS,16,22,15,19,23,17);
    // The three weathered lintels rise to meet the mouth of the spring.
    block(stone,-9,10,24,11,16,26);
    block(stone,-8,16,21,10,24,26);
    block(FRET,-8,24,19,9,29,26);
    block(stone,-8,29,20,7,35,26);
    block(FRET,-8,35,17,7,40,26);
    block(IRON,-6,40,19,7,43,25);
    pair(COPPER,5,37,12,7,40,17);
    block(JADE,-6,35,12,6,37,17);
    flow(false,-5,35,11,5,40,12);
    flow(true,-5,37,12,5,39,17);
    flow(false,-5,8,11,5,35,14);
    glow(surge(.73F,0xb3ffef),-5,8,10,5,9,11);
    glow(surge(.72F,0x7deed3),-3,9,10,4,10,11);
    pair(FRET,5,21,13,8,27,17);
    pair(IRON,5,22,17,8,25,19);
    // Side splashes rise higher during collection.
    for (int i=0;i<4;i++) {
      float age = (time*.0625F+1+i*.25F)%1;
      int x = (i<2 ? 5 : -6), z = (i%2==0 ? 10 : 12);
      float y = 8 + (active ? 24 : 10)*age*(1-age);
      glow(0xd3faff,x,y,z,x+1,y+1,z+1);
    }
  }

  private void overhang() {
    block(GNARL,-24,51,9,-18,60,19);
    block(BARK,-37,52,-4,-29,57,16);
    block(GNARL,-29,52,10,-24,58,16);
    block(BARK,-18,51,-18,-13,57,12);
    block(BARK,12,54,-20,19,60,13);
    block(GNARL,28,53,-6,36,58,16);
    block(BARK,10,51,13,19,57,22);

    // Broad pale fronds cascading over the ruined post.
    block(MIST,-55,48,-4,-41,57,7);
    block(RIBBON,-52,57,-6,-37,64,6);
    block(SPRAY,-41,50,-4,-37,57,8);
    block(MIST,-39,57,9,-29,65,23);
    block(RIBBON,-35,65,10,-25,69,19);
    block(MIST,-37,57,-8,-23,68,9);
    block(SPRAY,-37,53,-21,-23,61,-8);
    block(RIBBON,-36,61,-21,-23,64,-8);
    block(RIBBON,-39,51,-16,-32,53,-9);
    block(MIST,-23,57,-21,-13,68,8);
    block(RIBBON,-33,68,-5,-16,76,10);
    block(MIST,-22,68,-17,-10,73,-5);
    block(RIBBON,-17,73,-16,0,77,-5);
    block(MIST,-21,76,-5,-7,80,11);
    block(SPRAY,-13,57,-15,-4,64,9);
    block(MIST,-20,60,10,-5,69,23);
    block(SPRAY,-20,58,23,-12,67,36);
    block(RIBBON,-20,69,12,-7,73,26);
    block(MIST,-12,59,24,0,65,38);
    block(MIST,-4,63,-14,12,73,10);
    block(RIBBON,-10,64,-9,-4,73,9);
    block(MIST,-5,60,10,17,67,24);
    block(SPRAY,0,57,-14,12,63,9);
    block(RIBBON,2,53,-17,12,57,-7);
    block(RIBBON,0,59,24,21,68,36);
    block(MIST,0,68,24,15,71,33);
    block(SPRAY,12,60,-17,24,65,8);
    block(MIST,15,65,-15,24,69,10);
    block(RIBBON,24,58,-5,38,65,6);
    block(MIST,24,58,6,36,65,20);
    block(SPRAY,17,60,11,24,68,22);
    block(MIST,23,50,-21,35,60,-6);
    block(RIBBON,36,51,-6,49,58,7);
    block(SPRAY,38,58,-6,53,62,7);

    drape(-49,48,57,-8,5,0);
    drape(-40,33,50,-8,5,1);
    drape(-35,49,53,-20,4,2);
    drape(-30,48,53,-19,4,3);
    drape(-26,49,53,-16,4,4);
    drape(-23,34,57,-21,3,5);
    drape(-11,39,57,-17,3,6);
    drape(-7,50,57,-15,4,7);
    drape(-5,53,57,-11,3,8);
    drape(6,48,53,-16,4,9);
    drape(21,35,50,-14,3,10);
    drape(27,36,50,-8,4,11);
    drape(36,42,51,-8,4,12);
    drape(42,48,51,-6,4,13);
    drape(34,48,58,16,4,14);
    drape(-34,49,57,17,4,15);
    drape(-16,48,58,32,4,16);
    drape(16,48,58,29,5,17);
  }

  // Folded paper charms point to the soul light inside each lantern.
  private void votive(int x, int y, int z, int high, boolean pull) {
    block(WOOD,x-1,y+13,z-1,x+1,high,z+1);
    block(JADE,x-5,y+11,z-5,x+5,y+13,z+5);
    block(pull ? BRASS : BRONZE,x-5,y,z-5,x+5,y+2,z+5);
    block(IRON,x-4,y+2,z-4,x+4,y+11,z+4);
    glow(surge(.23F,0x68f2d6),x-3,y+3,z-5,x+3,y+10,z-4);
    glow(surge(.23F,0x54dfce),x-5,y+3,z-3,x-4,y+10,z+3);
    glow(surge(.23F,0x54dfce),x+4,y+3,z-3,x+5,y+10,z+3);
    block(BRASS,x-1,y+9,z-6,x+1,y+12,z-5);
    block(BONE,x-2,y+5,z-6,x+1,y+9,z-5);
    block(BONE,x,y+3,z-6,x+2,y+5,z-5);
    if (!pull) block(BRONZE,x-2,y-1,z-2,x+2,y,z+2);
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
