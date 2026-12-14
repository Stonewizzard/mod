package com.example.examplemod;

/**
 * Soul Willow and Ember Mill. Origin at the foot of the rune, with +X to the
 * operator's right and +Z towards the back. The chain and rune are real blocks.
 */
final class SpiritArray {
  private static final String
      BARK = "workshop/willow_trunk", WOOD = "stripped_dark_oak_log",
      LEAF = "workshop/willow_bough", MOSS = "moss_block", ROOT = "rooted_dirt",
      BONE = "bone_block_side", GEM = "quartz_block_top", COPPER = "cut_copper",
      SHALE = "deepslate_bricks", IRON = "polished_blackstone", BRASS = "gold_block",
      STEEL = "iron_block", JADE = "dark_prismarine";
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
    var model = new SpiritArray(mesh, time, active);
    if (ring) model.willow();
    else model.mill();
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
  private void willow() {
    roots();
    heartwood();
    crown();

    // Four differently hung lights, each on the end of an actual bough.
    lantern(-30, 33, 0, 54, false);
    lantern(34, 39, 0, 53, false);
    lantern(-16, 37, -16, 56, false);
    lantern(16, 32, -16, 51, true);
    if (active) {
      // A spiral of XP motes collapses over the empty receiving rune.
      for (int i = 0; i < 7; i++) {
        float t = (mesh.progress() + i / 7F) % 1;
        float r = 6*(1-t);
        float x = r*(float)Math.cos(8*t);
        float z = r*(float)Math.sin(8*t);
        float y = 30-14*t;
        glow((i&1)==0 ? 0xa5ff45 : 0xfffc71, x-.85F,y,z-.85F, x+.85F,y+1.7F,z+.85F);
      }
    }
  }

  private void roots() {
    // Old logs twist around the open rune. White tips trace the root ends.
    block(ROOT, -22,0,8, 22,5,38);
    pair(ROOT, 24,0,-23, 37,3,20);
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
    block(ROOT, -19,0,-37, 19,3,-26);
    block(BARK, -22,3,-33, 22,6,-26);
    pair(MOSS, 8,6,-34, 18,9,-25);
    pair(LEAF, 18,6,-31, 24,8,-24);
    pair(BARK, 19,1,-34, 24,3,-25);
    pair(BARK, 22,3,-32, 24,6,-24);
    pair(MOSS, 13,3,-37, 18,6,-33);
    block(JADE, -8,6,-35, 8,9,-25);
    block(COPPER, -6,9,-34, 6,10,-27);
    glow(active ? 0xfffd94 : 0x8dff62, -4,10,-34, 4,13,-27);
    glow(0xe7ff86, -2,13,-32, 2,15,-29);
    pair(BONE, 5,10,-34, 7,14,-28);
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
    vine(-39, 37, 61, -5);
    vine(-35, 50, 62, -19);
    vine(-27, 54, 62, -13);
    vine(-11, 53, 62, -16);
    vine(-4, 54, 62, -14);
    vine(21, 44, 56, -21);
    vine(29, 50, 57, -12);
    vine(43, 49, 56, 1);
    vine(-19, 49, 60, 30);
    vine(18, 48, 59, 26);
    // Drooping leaf clusters turn from blue at the bough to green over the seed.
    block(LEAF, -48,52,2, -40,56,7);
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
