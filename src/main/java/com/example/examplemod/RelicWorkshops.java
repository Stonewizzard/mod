package com.example.examplemod;

/** The three sources and three readers. Coordinates in sixteenths looking in from the tray.
 * The actual water, control dial, tray and chain are still blocks in the world. */
final class RelicWorkshops {
  private static final int WHITE = 0xffffff;
  private final WorkshopGeometry mesh;
  private final float time;
  private final boolean active;

  private RelicWorkshops(WorkshopGeometry mesh, float time, boolean active) {
    this.mesh = mesh;
    this.time = time;
    this.active = active;
  }

  static void build(WorkshopGeometry mesh, WorkshopKind kind, float time, boolean active) {
    var model = new RelicWorkshops(mesh, time, active);
    int variant = mesh.design();
    if (kind == WorkshopKind.BATH) {
      switch (variant) {
        case 0 -> model.spring();
        case 1 -> model.lock();
        default -> model.frostwell();
      }
      if (active) model.rinse();
    } else {
      switch (variant) {
        case 0 -> model.owl();
        case 1 -> model.loom();
        default -> model.codex();
      }
    }
  }

  private void use(String block) { mesh.material(block); }

  private void cut(float x, float y, float z, float x1, float y1, float z1) {
    mesh.box(WHITE, x, y, z, x1, y1, z1);
  }

  /** Carve matching pieces on either side of the centreline. */
  private void pair(float x, float y, float z, float x1, float y1, float z1) {
    cut(x, y, z, x1, y1, z1);
    cut(-x1, y, z, -x, y1, z1);
  }

  // Leave x=-24..24, z=24..40, y=16..32 for three live source blocks.
  // A notch through the front dam carries the return to the rune.
  private void trough(String lining, String dam, String lip) {
    use(lining);
    cut(-24, 0, 8, 24, 16, 54);
    use(dam);
    cut(-24, 16, 40, 24, 32, 54);
    cut(-24, 16, 9, 24, 25, 24);
    pair(4, 25, 15, 24, 29, 24);
    use(lip);
    pair(4, 29, 14, 24, 31, 24);
    pair(4, 25, 8, 6, 28, 15);
    cut(-4, 23, 8, 4, 25, 9);
    use("prismarine_bricks");
    mesh.box(0x62ccff, -4, 25, active ? 8 : 10, 4, 26, 24);
    if (!active) {
      use(lip);
      cut(-4, 25, 8, 4, 28, 10);
    }
  }

  private void rinse() {
    // Fall across the required air above the component, sweeping the tray from behind.
    use("packed_ice");
    for (int i = 0; i < 8; i++) {
      int top = 26 - i*i/6;
      int bottom = 25 - (i+1)*(i+1)/6;
      int tint = ((int)(time*.5F) + 8 - i) % 6 == 0 ? 0xc2fcff : 0x419eff;
      mesh.glow(tint, -2, bottom, 7-i, 2, top, 8-i);
    }
    mesh.glow(0x419eff, -2, 14, -1, 2, 16, 0);
  }

  /** Axolotl Spring. Carved cherry gills and a breathing mouth above a moss-lined spring. */
  private void spring() {
    trough("mossy_stone_bricks", "prismarine_bricks", "dark_prismarine");
    use("mossy_stone_bricks");
    pair(24, 0, 8, 39, 24, 54);
    pair(8, 0, -4, 39, 14, 8);
    pair(9, 2, -6, 20, 13, -4);
    pair(22, 1, -5, 37, 12, -4);
    use("dark_prismarine");
    pair(24, 24, 13, 39, 28, 54);
    pair(8, 14, -7, 39, 17, 8);
    pair(8, 17, -3, 24, 21, 9);
    use("moss_block");
    pair(24, 28, 13, 38, 30, 53);
    pair(24, 17, -5, 38, 20, 8);
    pair(25, 24, 8, 33, 28, 13);
    pair(27, 20, 3, 37, 24, 8);
    pair(31, 30, 44, 38, 31, 51);
    pair(11, 21, 0, 23, 23, 9);

    // Moss creeps down to the waterline between the masonry joints.
    cut(-36, 9, -7, -33, 14, -5);
    cut(-33, 12, -7, -29, 14, -5);
    cut(-32, 5, -6, -30, 12, -5);
    cut(27, 10, -6, 32, 14, -5);
    cut(29, 7, -6, 31, 10, -5);
    cut(13, 10, -7, 16, 14, -6);
    cut(11, 8, -7, 13, 12, -6);
    // Small blossoms act as highlights. Keep the spring water visible.
    bloom(-32, 20, -1);
    bloom(-28, 30, 19);
    bloom(30, 30, 34);
    use("cherry_planks");
    cut(-13, 32, 42, 13, 45, 53);
    cut(-10, 45, 43, 10, 46, 51);
    // Carved forepaws clutch the lip on either side of the spout.
    pair(10, 23, -2, 21, 27, 0);
    pair(12, 27, -1, 21, 29, 1);
    pair(10, 23, 0, 20, 26, 5);
    use("pink_wool");
    pair(11, 22, -5, 13, 26, -2);
    pair(15, 21, -6, 17, 26, -2);
    pair(19, 22, -5, 21, 26, -2);
    pair(5, 33, 41, 11, 35, 42);
    cut(-4, 35, 41, 4, 36, 42);
    use("black_concrete");
    pair(8, 37, 41, 11, 40, 42);
    use("calcite");
    pair(8, 39, 40, 9, 40, 41);
    use("crimson_planks");
    // Three branching external gills per side.
    pair(13, 35, 44, 17, 42, 48);
    pair(17, 37, 44, 23, 40, 47);
    pair(15, 42, 44, 18, 46, 48);
    pair(16, 32, 44, 19, 35, 48);
    use("pink_wool");
    pair(18, 43, 44, 21, 47, 47);
    pair(19, 32, 44, 22, 34, 47);
    float drop = active ? 0 : 1;
    use("packed_ice");
    mesh.glow(0x62dcff, -3, 32+drop, 40, 3, 35, 42);
    // Raised sluice lever over the chain. A carved flower marks the working end.
    use("dark_prismarine");
    cut(12, 26, 1, 20, 34, 6);
    cut(11, 32, -21, 21, 37, 1);
    cut(10, 37, -20, 22, 39, 0);
    use("moss_block");
    cut(10, 39, -19, 22, 41, -8);
    bloom(16, 41, -14);
  }

  private void bloom(int x, int y, int z) {
    use("pink_wool");
    cut(x-4, y, z-2, x+4, y+1, z+2);
    cut(x-2, y, z-4, x+2, y+2, z-2);
    cut(x-2, y, z+2, x+2, y+2, z+4);
    use("yellow_wool");
    cut(x-2, y+1, z-2, x+2, y+2, z+2);
  }

  /** Tidal Lock. Heavy timber staves, sliding gate, twin reciprocating bilge pumps. */
  private void lock() {
    trough("deepslate_bricks", "spruce_planks", "copper_block");
    use("stripped_dark_oak_log");
    pair(24, 0, 8, 38, 28, 54);
    pair(9, 0, -6, 38, 4, 8);
    pair(9, 7, -6, 38, 11, 8);
    pair(14, 32, 41, 21, 43, 53);
    use("stripped_spruce_log");
    pair(11, 13, -5, 23, 22, 8);
    pair(26, 13, -5, 37, 22, 8);
    pair(24, 28, 8, 39, 30, 54);
    for (int i = 0; i < 5; i++) {
      int z = 10 + 9*i;
      pair(38, 2, z, 39, 27, z+7);
    }
    use("copper_block");
    pair(8, 4, -7, 39, 7, 8);
    pair(24, 15, -1, 26, 19, 3);
    pair(23, 16, 0, 24, 18, 2);
    pair(10, 11, -7, 39, 13, 8);
    pair(10, 22, -6, 24, 24, 8);
    pair(25, 22, -6, 38, 24, 8);
    pair(14, 43, 40, 21, 47, 54);
    pair(24, 30, 9, 38, 32, 14);
    pair(24, 30, 48, 38, 32, 53);
    use("polished_blackstone");
    pair(39, 4, 9, 40, 7, 53);
    pair(39, 22, 9, 40, 25, 53);
    pair(11, 24, -5, 22, 26, 6);
    pair(26, 24, -4, 37, 26, 7);
    cut(-14, 39, 45, 14, 43, 49);
    // Recessed inspection ports show the water level between the copper straps.
    pair(13, 14, -6, 21, 21, -5);
    pair(28, 14, -6, 35, 21, -5);
    pair(26, 7, -7, 28, 11, -6);
    pair(17, 7, -7, 19, 11, -6);
    pair(24, 30, 22, 38, 32, 26);
    pair(24, 30, 35, 38, 32, 39);
    use("packed_ice");
    for (int side = -1; side <= 1; side += 2) {
      float fill = active ? 3 - 2*side*(float)Math.sin(time*.36F) : 3;
      int dial = side*17;
      mesh.glow(0x40ccff, dial-2, 15, -7, dial+2, 15+fill, -6);
    }
    use("iron_block");
    for (int i = 0; i < 3; i++) pair(29+2*i, 15, -7, 30+2*i, 20, -6);
    pair(10, 5, -8, 12, 6, -7);
    pair(35, 5, -8, 37, 6, -7);
    // Two visible drums along the lifting axle.
    pair(4, 38, 45, 7, 39, 49);
    pair(4, 43, 45, 7, 44, 49);
    pair(4, 38, 44, 7, 44, 45);

    // Hoist cables and the staved floodgate they lift.
    float rise = active ? 3 + (float)Math.sin(time*.19F) : 0;
    use("iron_block");
    pair(8, 37+rise, 42, 10, 44, 44);
    pair(8, 42, 44, 10, 44, 45);
    use("spruce_planks");
    cut(-13, 32+rise, 41, 13, 37+rise, 44);
    use("gold_block");
    pair(7, 33+rise, 40, 11, 36+rise, 41);
    for (int side = -1; side <= 1; side += 2) {
      int x = side*31;
      float lift = active ? 2 + 2*side*(float)Math.sin(time*.36F) : 2;
      use("iron_block");
      cut(x-2, 26, -1, x+2, 26+lift+.5F, 3);
      use("cut_copper");
      cut(x-5, 26+lift+.5F, -3, x+5, 28+lift, 5);
    }
    use("stripped_dark_oak_log");
    cut(13, 26, -3, 20, 41, 5);
    cut(12, 32, -11, 20, 39, -3);
    use("polished_blackstone");
    cut(10, 32, -22, 22, 41, -11);
    use("cut_copper");
    cut(11, 34, -23, 21, 40, -22);
    cut(11, 41, -21, 21, 43, -12);
    use("iron_block");
    cut(14, 35, -24, 18, 39, -23);
  }

  /** Frostwell. The drip from a suspended shard feeds an asymmetric ring of blue ice. */
  private void frostwell() {
    trough("dark_prismarine", "blue_ice", "calcite");
    use("dark_prismarine");
    pair(24, 0, 8, 39, 18, 54);
    pair(8, 0, -3, 39, 9, 8);
    pair(8, 0, -5, 39, 2, -3);
    pair(8, 2, -5, 14, 9, -3);
    pair(34, 2, -5, 39, 9, -3);
    use("blue_ice");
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
    use("packed_ice");
    cut(-19, 20, -3, -11, 24, 3);
    cut(11, 20, -2, 21, 32, 3);
    use("calcite");
    cut(10, 32, -20, 22, 36, 5);
    cut(12, 36, -17, 20, 39, 3);
    use("dark_prismarine");
    cut(11, 32, -22, 21, 39, -20);
    cut(-6, 32, 42, 6, 34, 52);
    use("diamond_block");
    float bob = (float)Math.sin(time*(active ? .24F : .06F));
    cut(-3, 37+bob, 44, 3, 45+bob, 50);
    cut(-1, 35+bob, 46, 1, 37+bob, 48);
    cut(-1, 45+bob, 46, 1, 47+bob, 48);
    cut(14, 34, -23, 18, 38, -22);
    use("packed_ice");
    // Pointed gem on the overhanging lip echoes the one above the pedestal.
    cut(-19, 22, -4, -11, 24, -3);
    mesh.glow(0x74caff, -17, 20, -4, -13, 22, -3);
    mesh.glow(0x74caff, -16, 18, -5, -14, 21, -4);
    shard(16, 39, -12, 9);
  }

  private void shard(int x, int y, int z, int height) {
    use("blue_ice");
    cut(x-3, y, z-3, x+3, y+height-5, z+3);
    use("packed_ice");
    cut(x-2, y+height-5, z-2, x+2, y+height-2, z+2);
    use("snow");
    cut(x-1, y+height-2, z-1, x+1, y+height, z+1);
  }

  /** Watchful Owl. A pair of brass shutters blink under the feathered brow.
   * The talons grip the ends of the bench. The right wing supports the pull chain. */
  private void owl() {
    use("polished_blackstone_bricks");
    pair(8, 0, -6, 37, 5, 8);
    cut(-23, 0, 8, 23, 13, 22);
    use("stripped_dark_oak_log");
    pair(10, 5, -5, 35, 10, 8);
    pair(8, 10, -7, 38, 12, 8);
    cut(-18, 13, 11, 18, 32, 21);
    cut(12, 12, -3, 21, 32, 8);
    cut(-22, 18, 8, -10, 30, 11);
    use("stripped_spruce_log");
    cut(-19, 32, 11, 19, 53, 22);
    cut(-15, 53, 12, 15, 57, 22);
    pair(12, 52, 10, 19, 55, 11);
    pair(15, 53, 11, 19, 59, 18);
    pair(19, 52, 12, 22, 60, 17);
    use("stripped_dark_oak_log");
    pair(20, 60, 11, 23, 64, 18);
    pair(17, 55, 10, 20, 60, 11);
    pair(15, 57, 9, 18, 60, 10);
    pair(18, 58, 9, 21, 62, 10);
    pair(16, 56, 9, 19, 57, 10);
    use("birch_planks");
    // Stepped heart-shaped facial disk and three tiers of breast plumage.
    pair(2, 36, 10, 15, 52, 11);
    pair(15, 39, 10, 17, 50, 11);
    pair(2, 33, 10, 10, 36, 11);
    for (int i = 0; i < 3; i++) {
      int y = 18 + 5*i;
      pair(3, y, 9, 7, y+3, 11);
      cut(-3, y-2, 9, 3, y+1, 11);
    }
    use("stripped_dark_oak_log");
    pair(3, 39, 9, 14, 50, 10);
    pair(8, 51, 8, 15, 54, 10);
    pair(2, 49, 8, 8, 52, 9);
    cut(-2, 36, 9, 2, 53, 11);
    use("gold_block");
    float blink = active ? 2 + 2*(float)Math.sin(.28F*time) : 0;
    pair(4, 40, 8.5F, 13, 49-blink, 9);
    cut(-3, 37, 8, 3, 42, 9);
    cut(-1, 34, 8, 1, 37, 9);
    use("black_concrete");
    pair(6, 41, 8.25F, 10, 48-blink, 8.5F);
    use("calcite");
    mesh.glow(WHITE, -8, 46-blink, 8, -6, 48-blink, 8.25F);
    mesh.glow(WHITE, 8, 46-blink, 8, 10, 48-blink, 8.25F);

    use("cut_copper");
    pair(17, 45, 10, 19, 47, 11);
    // Crown runs out from the centre to shade the workpiece.
    cut(-6, 53, 5, 6, 57, 12);
    cut(-4, 51, 3, 4, 53, 8);
    use("gold_block");
    cut(-2, 49, 3, 2, 51, 6);
    pair(26, 12, -2, 35, 15, 5);
    for (int i = 0; i < 3; i++) pair(26+3*i, 12, -8, 28+3*i, 15, -2);

    use("stripped_dark_oak_log");
    pair(17, 33, -2, 22, 42, 11);
    pair(14, 32, 1, 17, 37, 10);
    cut(12, 32, -14, 20, 37, -5);
    use("cut_copper");
    for (int i = 0; i < 3; i++) {
      int x = 15 + 3*i;
      pair(x, 33+i, -5, x+3, 40+i, -2);
    }
    cut(11, 32, -22, 22, 39, -14);
    use("gold_block");
    cut(14, 33, -23, 19, 36, -22);
  }

  /** Rune Loom. A travelling shuttle draws a gold sigil through the warp.
   * Two spools of thread sit below the stiles, one still wound and one nearly spent. */
  private void loom() {
    use("stripped_spruce_log");
    pair(9, 0, -6, 15, 12, 8);
    pair(29, 0, -6, 35, 12, 8);
    pair(15, 5, -3, 29, 9, 4);
    cut(-22, 0, 8, 22, 15, 21);
    pair(16, 15, 11, 22, 51, 19);
    pair(16, 57, 11, 22, 61, 19);
    cut(13, 16, -4, 19, 32, 7);
    cut(-22, 17, 8, -10, 27, 11);
    use("dark_oak_planks");
    pair(8, 12, -7, 39, 14, 8);
    pair(10, 14, -5, 22, 16, 8);
    cut(-16, 15, 11, 16, 22, 20);
    pair(15, 33, -2, 21, 37, 11);
    cut(-15, 54, 13, 15, 60, 18);
    cut(-16, 22, 12, 16, 26, 18);
    cut(14, 32, -16, 20, 36, -6);
    use("copper_block");
    pair(15, 51, 10, 23, 57, 20);
    pair(17, 61, 12, 21, 63, 18);
    pair(14, 32, -6, 22, 38, -2);
    cut(11, 32, -22, 21, 36, -16);
    cut(-4, 54, 2, 4, 58, 13);
    use("yellow_wool");
    mesh.glow(0xffea87, -2, 51, 3, 2, 54, 6);
    use("red_wool");
    cut(-14, 34, 12, 14, 54, 14);
    // Yarn runs from one wooden spindle to the opposing spindle over the heddle.
    cut(-16, 41, -2, -12, 45, 10);
    cut(14, 40, -2, 18, 44, 10);
    use("birch_planks");
    cut(-17, 40, 10, -11, 46, 11);
    cut(-17, 40, -3, -11, 46, -2);
    cut(13, 38, 10, 19, 45, 11);
    cut(13, 38, -3, 19, 45, -2);
    use("cut_copper");
    cut(-15, 42, -4, -13, 44, -3);
    cut(15, 40, -4, 17, 42, -3);
    use("stripped_spruce_log");
    cut(-19, 37, 5, -13, 40, 11);
    cut(13, 37, 6, 19, 38, 11);
    // Hem, selvedges and the gold sunburst woven through the centre.
    use("yellow_wool");
    pair(11, 34, 11, 13, 54, 12);
    pair(8, 44, 11, 10, 46, 12);
    pair(5, 48, 11, 7, 50, 12);
    pair(5, 40, 11, 7, 42, 12);
    cut(-1, 38, 11, 1, 52, 12);
    pair(1, 41, 11, 3, 49, 12);
    pair(3, 43, 11, 5, 47, 12);
    use("orange_wool");
    cut(-2, 43, 10, 2, 47, 11);
    use("white_wool");
    for (int i = -6; i <= 6; i++) {
      int x = i*2;
      mesh.box(i%2 == 0 ? 0xfadf9c : 0xc68c5e, x, 26, 13, x+1, 34, 14);
    }
    float x = active ? (float)Math.sin(.22F*time)*9 : -8;
    use("cut_copper");
    cut(x-6, 28, 9, x+6, 32, 13);
    use("red_wool");
    cut(x-4, 29, 8, x+4, 31, 9);
    use("stripped_spruce_log");
    pair(26, 14, -5, 36, 15, 5);
    use("red_wool");
    cut(-35, 15, -4, -27, 16, 4);
    use("yellow_wool");
    cut(29, 15, -2, 33, 16, 2);
  }

  /** The Living Codex. A gilded folio on a stepped lectern, ink, feather and a wax seal.
   * The two incantations are written from top to bottom as the table scans the relic. */
  private void codex() {
    use("dark_oak_planks");
    pair(9, 0, -6, 37, 4, 8);
    pair(10, 4, -3, 36, 10, 8);
    cut(-22, 0, 8, 22, 12, 22);
    cut(-22, 12, 9, 22, 21, 22);
    cut(10, 12, -4, 22, 34, 9);
    cut(-20, 17, 8, -12, 28, 9);
    cut(-22, 21, 10, 22, 24, 23);
    cut(13, 34, -14, 19, 40, 10);
    use("stripped_mangrove_log");
    pair(8, 10, -7, 38, 12, 8);
    pair(11, 4, -5, 35, 10, -3);
    pair(2, 24, 17, 17, 59, 21);
    pair(17, 28, 17, 22, 56, 21);
    cut(-2, 24, 14, 2, 59, 22);
    cut(11, 32, -22, 21, 41, -14);
    use("gold_block");
    pair(21, 6, -6, 25, 8, -5);
    pair(17, 56, 17, 23, 60, 22);
    pair(17, 24, 17, 23, 28, 22);
    cut(-3, 59, 13, 3, 61, 23);
    cut(13, 35, -23, 19, 38, -22);
    use("birch_planks");
    pair(2, 26, 13, 20, 57, 17);
    use("calcite");
    pair(2, 26, 12, 5, 57, 13);
    pair(5, 27, 11, 16, 58, 13);
    pair(16, 26, 12, 20, 56, 13);
    // A hooked initial and broken lines of ink at the scale of the vanilla font.
    use("red_wool");
    cut(-15, 49, 10, -13, 55, 11);
    cut(-13, 53, 10, -10, 55, 11);
    cut(-11, 50, 10, -9, 53, 11);
    cut(12, 25, 10, 15, 40, 11);
    use("black_concrete");
    for (int row = 0; row < 7; row++) {
      int y = 54-4*row;
      boolean reading = active && (int)(time*.18F)%7 == row;
      if (reading) use("yellow_wool");
      if (row > 1) cut(-15, y, 10, row%2 == 0 ? -9 : -11, y+1, 11);
      cut(-8, y, 10, -6, y+1, 11);
      cut(6, y, 10, row%3 == 0 ? 10 : 8, y+1, 11);
      if (row < 4) cut(11, y, 10, 15, y+1, 11);
      if (reading) use("black_concrete");
    }
    use("gold_block");
    cut(-2, 50, 4, 2, 55, 12);
    cut(-2, 50, 12, 2, 55, 14);
    cut(-2, 48, 1, 2, 55, 4);
    use("red_wool");
    cut(-3, 50, 0, 3, 56, 1);
    use("yellow_wool");
    mesh.glow(active ? 0xfff7b0 : 0xf7a14a, -1, 51, -1, 1, 55, 0);

    // Ink bottle, quill and two closed journals beside the dial.
    use("polished_blackstone");
    cut(-21, 33, -3, -12, 37, 7);
    cut(-19, 37, -1, -14, 39, 4);
    cut(-20, 33, 7, -14, 36, 10);
    use("gold_block");
    cut(-19, 39, -1, -14, 40, 4);
    use("calcite");
    for (int i = 0; i < 4; i++) {
      int x = -17-i;
      cut(x-2, 40+2*i, 0, x+2, 42+2*i, 2);
    }
    use("warped_planks");
    pair(25, 12, -5, 37, 13, 5);
    pair(25, 15, -5, 37, 16, 5);
    pair(25, 13, -5, 27, 15, 5);
    use("birch_planks");
    pair(27, 13, -4, 36, 15, 4);
  }
}
