package com.example.examplemod;

/**
 * Three frozen springs on the original Bath frame. Each well leaves the actual
 * three water sources at x=-24..24, z=24..40, y=16..32 in place. The tray is
 * part of the model, and the player's chain hangs from the right-hand jib.
 */
final class RelicWorkshops {
  private static final int WHITE = 0xffffff, STREAM = 0x63adff;
  private static final String SLATE = "workshop/frost_slate", BRONZE = "workshop/frost_bronze",
      KNOT = "workshop/frost_knot", GLASS = "workshop/frost_glass", IVORY = "bone_block_side";
  private final WorkshopGeometry mesh;
  private final float time;
  private final boolean active;

  private RelicWorkshops(WorkshopGeometry mesh, float time, boolean active) {
    this.mesh = mesh;
    this.time = time;
    this.active = active;
  }

  static void build(WorkshopGeometry mesh, WorkshopKind kind, float time, boolean active) {
    var bath = new RelicWorkshops(mesh, time, active);
    switch (mesh.design()) {
      case 0 -> bath.winterfang();
      case 1 -> bath.stair();
      default -> bath.frostwell();
    }
  }

  private void use(String block) { mesh.material(block); }

  private void cut(float x, float y, float z, float x1, float y1, float z1) {
    mesh.box(WHITE, x, y, z, x1, y1, z1);
  }

  private void pair(float x, float y, float z, float x1, float y1, float z1) {
    cut(x, y, z, x1, y1, z1);
    cut(-x1, y, z, -x, y1, z1);
  }

  private void water(float x, float y, float z, float X, float Y, float Z) {
    use("water_flow");
    mesh.box(STREAM, x,y,z, X,Y,Z);
  }

  private void mirrorWater(float x, float y, float z, float X, float Y, float Z) {
    water(x,y,z, X,Y,Z);
    water(-X,y,z, -x,Y,Z);
  }

  // The bath fills over the tool but leaves the upper part of its silhouette visible.
  private float fill(int bottom) {
    float wave = active ? (float)Math.sin(mesh.progress()*Math.PI) : 0;
    use("water_still");
    float surface = bottom+1+2*wave;
    mesh.box(0x569bfd, -5,bottom,-5, 5,surface,5);
    return surface;
  }

  private void rinse(int spout, float surface) {
    if (!active) return;
    // Contiguous steps describe a falling jet inside the required air above the tray.
    float drop = spout-surface;
    for (int i = 0; i < 8; i++) {
      float top = spout+1 - drop*i*i/64;
      float bottom = i == 7 ? surface : spout - drop*(i+1)*(i+1)/64;
      water(-2,bottom,7-i, 2,top,8-i);
    }
  }

  /** Winterfang. A ruined wolf fountain. The jaws feed the rear basin and
   * the component rests between two forepaws, below a raised bronze sluice. */
  private void winterfang() {
    use(SLATE);
    cut(-24,0,8, 24,16,54);
    cut(-24,16,40, 24,32,54);
    cut(-24,16,10, 24,27,24);
    pair(24,0,8, 39,25,54);
    pair(8,0,-6, 39,7,8);
    use(KNOT);
    pair(8,7,-7, 39,10,8);
    pair(24,25,8, 39,28,54);
    pair(6,27,12, 24,30,24);
    use(BRONZE);
    pair(4,27,8, 6,31,24);
    cut(-4,25,8, 4,27,10);
    use("packed_ice");
    pair(24,28,9, 38,31,54);
    pair(6,30,15, 24,31,24);
    use("snow");
    pair(25,31,16, 37,32,37);
    pair(26,31,42, 38,32,53);
    use(GLASS);
    pair(39,11,16, 40,26,23);
    pair(39,16,34, 40,26,48);
    // Snowy paws with engraved cuffs and individually cut claws.
    use(SLATE);
    pair(9,10,-4, 36,18,8);
    pair(10,18,-1, 35,22,8);
    pair(12,22,3, 34,25,8);
    use("calcite");
    pair(25,18,-3, 33,21,-1);
    pair(14,22,0, 32,24,3);
    use(IVORY);
    for (int i = 0; i < 3; i++) {
      int x = 19 + i*6;
      pair(x,12,-7, x+4,18,-4);
      pair(x+1,10,-8, x+3,12,-5);
    }
    use(BRONZE);
    pair(11,14,-5, 16,18,-4);
    pair(11,18,-3, 16,21,-1);
    use("snow");
    pair(22,25,3, 32,26,7);

    // A stepped wolf mask. The open mouth is a functioning spillway.
    use("polished_deepslate");
    cut(-15,32,45, 15,44,53);
    pair(15,32,43, 20,39,51);
    pair(20,32,44, 23,36,49);
    pair(10,44,45, 16,48,51);
    use(KNOT);
    pair(6,36,43, 15,43,45);
    use(GLASS);
    pair(5,42,42, 14,45,43);
    pair(1,41,42, 5,44,43);
    pair(11,45,44, 15,47,45);
    use("quartz_block_top");
    for (int s = -1; s <= 1; s += 2)
      mesh.glow(active ? 0xffed90 : 0x80eeff, 9*s-2,39,42, 9*s+2,41,43);
    use("calcite");
    cut(-6,36,41, 6,40,45);
    pair(5,32,41, 7,36,45);
    pair(12,32,42, 15,36,45);
    pair(7,37,42, 12,38,43);
    use("packed_ice");
    pair(15,36,42, 19,37,43);
    pair(16,37,42, 18,38,43);
    pair(7,36,42, 9,37,43);
    use("polished_blackstone");
    cut(-4,39,40, 4,42,41);
    cut(-2,37,40, 2,39,41);
    use(BRONZE);
    cut(-3,42,43, 3,45,45);
    pair(17,39,44, 19,40,50);
    use("snow");
    pair(16,40,45, 19,41,50);
    cut(-10,44,45, 10,46,52);
    water(-4,32,40, 4,36,45);

    use("polished_deepslate");
    cut(12,24,0, 20,35,3);
    cut(12,25,3, 20,35,7);
    cut(12,32,-19, 20,37,0);
    use(BRONZE);
    cut(11,32,-22, 21,39,-19);
    cut(11,37,-19, 21,39,-11);
    use(GLASS);
    cut(14,34,-23, 18,38,-22);
    use("snow");
    cut(12,39,-20, 20,40,-13);

    // Open gate at the front. Its face rises above the advancing water.
    water(-4,27,active ? 8 : 10, 4,29,24);
    use(BRONZE);
    float gate = active ? 29 : 27;
    cut(-4,gate,8, 4,gate+3,10);

    // The receiving rune is carved into the tusks of the small basin.
    use(SLATE);
    cut(-8,0,-7, 8,7,8);
    use(KNOT);
    cut(-8,7,-7, 8,10,8);
    use(IVORY);
    pair(5,10,-6, 7,14,6);
    use(BRONZE);
    cut(-5,10,-7, 5,12,-5);
    cut(-5,10,5, 5,12,7);
    use("quartz_block_top");
    mesh.glow(0x86f7ff, -1,7,-8, 1,10,-7);
    rinse(28,fill(10));
  }

  /** Pilgrim's Stair. Two narrow aqueducts descend from a ruined ice arch.
   * Both return the water to the rune from the sides instead of the back. */
  private void stair() {
    use("dark_prismarine");
    cut(-24,0,8, 24,16,54);
    cut(-24,16,40, 24,32,54);
    cut(-24,16,19, 24,28,24);
    pair(24,0,8, 40,12,54);
    pair(8,0,-5, 40,6,8);
    use("oxidized_cut_copper");
    cut(-24,28,18, 24,30,24);
    cut(-24,16,12, 24,21,19);
    pair(8,6,-6, 40,9,8);
    use(GLASS);
    cut(-23,21,14, 23,24,19);
    cut(-22,24,17, 22,26,19);
    pair(24,12,38, 39,24,54);
    use("packed_ice");
    cut(-22,30,19, 22,31,24);
    pair(24,24,38, 39,28,54);
    use("snow");
    cut(-20,31,19, 16,32,24);
    pair(24,28,40, 37,30,53);
    use(SLATE);
    pair(8,9,-5, 39,13,8);
    pair(24,12,8, 39,16,38);
    // Each drop spills from one stone stair to the next. The narrow rails
    // bridge the whole way back to the real sources, just above water level.
    for (int i = 0; i < 4; i++) {
      int z = 8+i*6, bed = 16+i*3;
      use("dark_prismarine");
      if (i > 0) pair(24,16,z, 39,bed,z+6);
      use(KNOT);
      pair(24,bed,z, 28,bed+4,z+6);
      pair(35,bed,z, 39,bed+4,z+6);
      mirrorWater(28,bed,z, 35,bed+2,z+6);
      if (i < 3) mirrorWater(28,bed+2,z+5, 35,bed+5,z+6);
    }
    use(SLATE);
    pair(24,16,32, 39,27,38);
    use(KNOT);
    pair(35,27,32, 39,31,38);
    mirrorWater(24,27,32, 35,29,38);
    mirrorWater(28,27,31, 35,29,32);
    // Copper channels turn inward along the front edge of the bath.
    use(BRONZE);
    pair(8,13,-6, 38,16,-4);
    pair(8,13,3, 27,16,8);
    pair(35,13,-4, 39,17,8);
    mirrorWater(active ? 8 : 12,13,-4, 35,15,3);
    mirrorWater(28,13,3, 35,15,8);
    mirrorWater(28,15,7, 35,18,8);
    use("cut_copper");
    pair(10,active ? 15 : 13,-4, 12,active ? 18 : 16,3);
    // Worn capitals under the winter sky.
    use(SLATE);
    pair(11,32,41, 22,35,53);
    pair(13,35,43, 20,43,51);
    pair(11,43,41, 22,45,53);
    use(KNOT);
    cut(-11,42,43, 11,45,51);
    pair(10,39,43, 13,42,51);
    pair(7,41,44, 10,42,50);
    use(BRONZE);
    cut(-3,41,41, 3,46,43);
    use("packed_ice");
    cut(-20,45,43, 4,47,52);
    cut(4,45,44, 18,46,50);
    use("snow");
    cut(-18,47,44, 1,48,51);
    cut(5,46,45, 18,47,49);
    use(GLASS);
    pair(11,35,42, 13,39,51);
    pair(20,35,42, 22,40,51);
    use("quartz_block_top");
    mesh.glow(active ? 0xcdffff : 0x2890f9, -1,42,40, 1,45,41);
    // Ice hangs from the underside of the arch. Its edges have thawed unevenly.
    use("packed_ice");
    cut(-7,37,44, -4,42,47);
    cut(-6,35,45, -5,37,46);
    cut(4,39,46, 6,42,49);
    cut(6,40,45, 7,42,48);
    cut(4,38,46, 5,39,48);
    cut(-3,40,46, 3,42,49);
    use(GLASS);
    cut(-2,38,47, 1,40,49);
    // Remains of a collapsed left-hand pillar. The right carries the pull.
    use(SLATE);
    pair(13,16,3, 21,22,8);
    cut(-21,22,3, -15,26,8);
    cut(13,22,3, 21,34,8);
    cut(12,32,-21, 20,37,3);
    use(KNOT);
    cut(10,32,-22, 22,37,-21);
    cut(12,37,-21, 20,39,-15);
    use("packed_ice");
    cut(13,39,-20, 19,40,-13);
    cut(-20,26,4, -16,31,7);
    use("snow");
    cut(11,40,-19, 20,41,-14);
    cut(-20,31,4, -17,32,7);
    use(KNOT);
    pair(13,16,2, 21,21,3);
    cut(13,27,2, 21,30,3);
    use(BRONZE);
    pair(13,21,2, 21,23,3);
    pair(39,12,9, 40,18,12);
    pair(39,12,34, 40,29,37);

    use("dark_prismarine");
    cut(-8,0,-5, 8,6,8);
    use("oxidized_cut_copper");
    cut(-8,6,-7, 8,9,8);
    use(SLATE);
    cut(-8,9,-6, 8,11,8);
    use(BRONZE);
    cut(-8,11,-7, 8,14,-5);
    cut(-8,11,5, 8,14,7);
    pair(5,11,-5, 8,13,5);
    use("quartz_block_top");
    mesh.glow(0x72d4ff, -4,11,-8, 4,12,-7);
    mesh.glow(0xa8e7ff, -2,12,-8, 2,13,-7);
    float surface = fill(11);
    if (active) {
      mirrorWater(5,13,-4, 8,15,3);
      // Both sheets meet the rising bath without intersecting its surface.
      mirrorWater(3,surface,-4, 5,15,3);
    }
  }

  /** Frostwell Reliquary. The old snow ledges and icicles remain.
   * A bronze cage has split apart beneath the levitating ice. */
  private void frostwell() {
    use(SLATE);
    cut(-24, 0, 8, 24, 16, 54);
    use("blue_ice");
    cut(-24, 16, 40, 24, 32, 54);
    cut(-24, 16, 9, 24, 25, 24);
    pair(4, 25, 15, 24, 29, 24);
    use("calcite");
    pair(4, 29, 14, 24, 31, 24);
    pair(4, 25, 8, 6, 28, 15);
    cut(-4, 23, 8, 4, 25, 9);
    water(-4,25,active ? 8 : 10, 4,26,24);
    if (!active) {
      use("calcite");
      cut(-4, 25, 8, 4, 28, 10);
    }

    use(SLATE);
    pair(24, 0, 8, 39, 6, 54);
    pair(24, 6, 8, 37, 15, 54);
    use(KNOT);
    pair(24, 15, 8, 39, 18, 54);
    use(BRONZE);
    pair(37, 6, 12, 38, 15, 16);
    pair(37, 6, 42, 38, 15, 46);
    use(SLATE);
    pair(8, 0, -3, 39, 9, 8);
    pair(8, 0, -5, 39, 2, -3);
    pair(8, 2, -5, 14, 9, -3);
    pair(34, 2, -5, 39, 9, -3);
    use(GLASS);
    pair(24, 18, 8, 37, 26, 54);
    pair(8, 9, -6, 38, 13, 8);
    pair(8, 13, -3, 24, 17, 8);
    use("packed_ice");
    pair(24, 26, 10, 36, 29, 52);
    pair(8, 17, -4, 24, 19, 8);
    pair(8, 19, 3, 24, 22, 8);
    use("snow");
    pair(24, 29, 12, 35, 30, 31);
    pair(25, 29, 38, 36, 30, 52);
    pair(25, 13, -6, 37, 14, 8);
    pair(10, 19, -2, 21, 20, 3);
    // A curtain of tapering icicles hangs over the sill.
    for (int index = 0; index < 5; index++) {
      int x = 15 + 4*index;
      int y = 5 + (index*3)%4;
      use("packed_ice");
      pair(x, y, -6, x+3, 9, -3);
      use("snow");
      pair(x+1, y-2, -5, x+2, y, -4);
    }
    // Thin bands of snow collect on the basin steps.
    pair(12, 31, 16, 23, 32, 23);
    pair(4, 31, 16, 12, 32, 20);
    cut(-38, 18, 8, -37, 21, 23);
    cut(37, 18, 33, 38, 20, 54);
    use("packed_ice");
    pair(37, 18, 23, 38, 25, 33);
    pair(38, 18, 26, 39, 22, 30);
    shard(-33, 14, 1, 18);
    shard(-27, 14, -3, 10);
    shard(33, 14, 1, 12);
    shard(27, 14, -3, 7);
    shard(-17, 32, 47, 16);
    shard(-10, 32, 45, 9);
    shard(15, 32, 47, 12);
    shard(21, 32, 45, 8);
    use(KNOT);
    cut(-19, 20, -3, -11, 24, 3);
    cut(11, 20, -2, 21, 32, 3);
    use("calcite");
    cut(10, 32, -20, 22, 36, 5);
    cut(12, 36, -17, 20, 39, 3);
    use(KNOT);
    cut(11, 32, -22, 21, 39, -20);
    cut(-7, 32, 42, 7, 34, 52);
    use(BRONZE);
    pair(5,34,43, 7,43,50);
    pair(4,43,44, 6,46,49);
    use("gold_block");
    pair(4,46,44, 6,47,49);
    cut(13,33,-23, 19,39,-22);
    use("diamond_block");
    float bob = (float)Math.sin(time*(active ? .24F : .06F));
    cut(-3, 37+bob, 44, 3, 45+bob, 50);
    cut(-1, 35+bob, 46, 1, 37+bob, 48);
    cut(-1, 45+bob, 46, 1, 47+bob, 48);
    cut(14, 34, -24, 18, 38, -23);
    use("packed_ice");
    // Pointed gem on the overhanging lip echoes the one above the pedestal.
    cut(-19, 22, -4, -11, 24, -3);
    mesh.glow(0x74caff, -17, 20, -4, -13, 22, -3);
    mesh.glow(0x74caff, -16, 18, -5, -14, 21, -4);
    shard(16, 39, -12, 9);
    // The engraved feet and drain cradle belong to the same inlaid plinth.
    use(KNOT);
    pair(8,2,-6, 14,9,-5);
    pair(34,2,-6, 39,9,-5);
    use(BRONZE);
    pair(8,11,-7, 15,13,-6);
    pair(31,11,-7, 38,13,-6);
    use(SLATE);
    cut(-8,0,-6, 8,3,8);
    cut(-6,3,-5, 6,9,8);
    use(KNOT);
    cut(-7,3,-6, 7,9,-5);
    use(BRONZE);
    cut(-8,9,-7, 8,11,8);
    use(GLASS);
    pair(5,11,-6, 8,14,7);
    cut(-5,11,-7, 5,13,-5);
    cut(-5,11,5, 5,14,7);
    use("quartz_block_top");
    mesh.glow(active ? 0xffed9e : 0x80ebff, -1,4,-7, 1,8,-6);
    mesh.glow(0x80ebff, -3,5,-7, -1,7,-6);
    mesh.glow(0x80ebff, 1,5,-7, 3,7,-6);
    rinse(25,fill(11));
  }

  private void shard(int x, int y, int z, int height) {
    use("blue_ice");
    cut(x-3, y, z-3, x+3, y+height-5, z+3);
    use("packed_ice");
    cut(x-2, y+height-5, z-2, x+2, y+height-2, z+2);
    use("snow");
    cut(x-1, y+height-2, z-1, x+1, y+height, z+1);
  }

}
