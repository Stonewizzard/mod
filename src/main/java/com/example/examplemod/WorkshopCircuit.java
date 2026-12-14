package com.example.examplemod;

/** A uses the original, low set of stones. The central tray and the valve are real blocks.
 * One unit here is one pixel. The operator stands on the negative Z side. */
final class WorkshopCircuit {
  private static final String POND = "workshop/array_pond", PAD = "workshop/array_pad",
      FROG = "workshop/array_frog", PINK = "workshop/array_petal", STEEL = "workshop/array_steel",
      COALS = "workshop/array_coals", MOSS = "moss_block", DARK = "polished_blackstone",
      JADE = "dark_prismarine", STONE = "mossy_stone_bricks", WHITE = "quartz_block_top",
      WOOD = "stripped_spruce_log", PLANK = "spruce_planks", BRONZE = "cut_copper",
      GOLD = "gold_block", IRON = "iron_block";
  private final WorkshopGeometry m;
  private final float time;
  private final boolean active;

  static void build(WorkshopGeometry m, boolean ring, float time, boolean active) {
    switch (m.design()) {
      case 1 -> SpiritArray.build(m, ring, time, active);
      case 2 -> ArtisanArray.build(m, ring, time, active);
      default -> {
        var model = new WorkshopCircuit(m, time, active);
        if (ring) model.pond();
        else model.smithy();
      }
    }
  }

  private WorkshopCircuit(WorkshopGeometry m, float time, boolean active) {
    this.m = m;
    this.time = time;
    this.active = active;
  }

  private void block(String tile, int x, int y, int z, int X, int Y, int Z) {
    paint(tile, 0xffffff, x,y,z, X,Y,Z);
  }

  private void paint(String tile, int color, int x, int y, int z, int X, int Y, int Z) {
    m.material(tile);
    m.box(color, x,y,z, X,Y,Z);
  }

  private void light(int color, int x, int y, int z, int X, int Y, int Z) {
    m.material(WHITE);
    m.glow(color, x,y,z, X,Y,Z);
  }

  // The four runs of stone only touch at their corners. Keep the middle eight
  // spaces free, even when a player has built another machine inside the circle.
  private void pond() {
    for (int side = 0; side < 4; side++) bank(side);
    blossom();
    // North bank to the right of the bloom.
    lilyPad(16, 32, false);
    // The open cut in each leaf points toward the sunlit side of the pond.
    lilyPad(-16, -32, true);
    lilyPad(-32, 11, false);
    lilyPad(32, -12, true);
    spawn();
    tadpole(-4, -32);
    tadpole(8, -34);
    // Reflections brighten across the channel before the dew settles.
    int ripple = active ? (int)(m.progress()*10) : (int)(time*.15F) % 6;
    light(0x67cfde, -6+ripple,6,-37, -2+ripple,7,-36);
    light(0xbaf5f6, 5+ripple,6,-29, 8+ripple,7,-28);
    light(0x76d8ec, -36,6,-11+ripple, -35,7,-9+ripple);
    bullfrog();
    dew();
  }

  // In local coordinates the pool extends outward from z=24. The notches at
  // each end of the rim leave room for the leaf tips without borrowing a cell.
  private void edge(int side, String tile, int x, int y, int z, int X, int Y, int Z) {
    switch (side) {
      case 0 -> block(tile, x,y,z, X,Y,Z);
      case 1 -> block(tile, z,y,-X, Z,Y,-x);
      case 2 -> block(tile, -X,y,-Z, -x,Y,-z);
      case 3 -> block(tile, -Z,y,x, -z,Y,X);
    }
  }

  private void bank(int side) {
    edge(side, STONE, -24,0,24, 24,4,37);
    edge(side, STONE, -18,0,37, 18,4,39);
    edge(side, JADE, -24,4,24, 24,6,25);
    edge(side, POND, -23,4,25, 23,6,36);
    edge(side, POND, -18,4,36, 18,6,38);
    edge(side, MOSS, -18,4,38, 18,6,40);
    edge(side, MOSS, -24,4,25, -23,6,36);
    edge(side, MOSS, 23,4,25, 24,6,36);
    edge(side, MOSS, -23,4,36, -18,6,38);
    edge(side, MOSS, 18,4,36, 23,6,38);
  }

  /** One broad flower spread over the rear bank. Each tier turns between the
   * previous petals. The pale flame at the heart flares with the XP pulse. */
  private void blossom() {
    block(PAD, -20,6,28, 7,7,36);
    block(PAD, -16,6,26, 3,7,28);
    block(PAD, -14,6,36, 5,7,38);
    block(PINK, -15,7,29, 2,9,35);
    block(PINK, -12,7,26, -1,9,29);
    block(PINK, -13,7,35, 0,9,38);
    // Wide outer petals with white tips.
    block(PINK, -19,8,30, -15,11,34);
    block(PINK, 2,8,30, 6,11,34);
    paint(WHITE, 0xffc2cc, -21,10,31, -19,12,34);
    paint(WHITE, 0xffc2cc, 6,10,30, 8,12,33);
    block(PINK, -9,8,24, -4,11,26);
    block(PINK, -9,8,38, -4,12,40);
    paint(WHITE, 0xffdad3, -8,11,24, -5,12,26);
    paint(WHITE, 0xffdad3, -8,12,38, -5,13,40);
    // Back row stands upright, front row curls out to expose the gold.
    for (int x : new int[]{-14, -3}) {
      block(PINK, x,9,34, x+4,12,37);
      block(PINK, x,12,36, x+4,14,39);
      paint(WHITE, 0xffc4d4, x+1,14,37, x+3,15,39);
      block(PINK, x,9,27, x+4,11,30);
      paint(WHITE, 0xffbfd2, x+1,10,25, x+3,12,27);
    }
    block(PINK, -10,9,35, -3,13,38);
    block(PINK, -9,13,36, -4,15,38);
    paint(WHITE, 0xffd4d0, -8,15,36, -5,16,38);
    block(PINK, -10,9,26, -3,11,29);
    paint(WHITE, 0xffdbcc, -9,11,26, -4,12,28);
    block(PINK, -13,9,30, -10,12,34);
    block(PINK, -3,9,30, 0,12,34);
    paint(WHITE, 0xffccd7, -13,12,31, -11,13,33);
    paint(WHITE, 0xffccd7, -2,12,31, 0,13,33);
    block(GOLD, -10,9,29, -3,12,35);
    light(active ? 0xfeff8d : 0xffb43c, -9,12,30, -4,13,34);
    light(active ? 0x9eff72 : 0xffec74, -8,13,31, -6,15,33);
    light(0xffe557, -5,13,32, -4,14,33);
  }

  private void lilyPad(int x, int z, boolean cutLeft) {
    block(PAD, x-7,6,z-2, x+7,7,z+3);
    block(PAD, x-5,6,z+3, x+5,7,z+5);
    block(PAD, x-3,6,z+5, x+3,7,z+6);
    if (cutLeft) {
      block(PAD, x-6,6,z-4, x-3,7,z-2);
      block(PAD, x-1,6,z-5, x+6,7,z-2);
    } else {
      block(PAD, x-6,6,z-5, x+1,7,z-2);
      block(PAD, x+3,6,z-4, x+6,7,z-2);
    }
    paint(WHITE, 0xb4d65e, x-1,7,z-2, x+1,8,z+2);
    light(0xb0fbea, x-4,7,z+1, x-2,8,z+3);
  }

  private void spawn() {
    // Spawn and three lengths of reed on the marsh bank.
    for (int i = 0; i < 3; i++) {
      int z = -16 + i*4, height = i == 1 ? 14 : 10+i;
      block("bamboo_planks", -39,6,z, -38,height,z+1);
      block("brown_terracotta", -40,height,z, -38,height+2,z+2);
      block(PAD, -38,6,z+1, -37,height-1,z+2);
    }
    for (int i = 0; i < 5; i++) {
      int x = -34 + 3*(i%3) - i/3, z = -6 + 3*(i/3);
      paint(WHITE, 0xa4cac4, x,6,z, x+2,7,z+2);
      block(DARK, x,7,z, x+1,8,z+1);
    }
    block(PAD, -35,6,-21, -29,7,-16);
    block(PAD, -33,6,-16, -27,7,-14);
    block(PAD, -32,6,-14, -28,7,-12);
    block(STONE, 25,6,11, 36,9,21);
    block(MOSS, 25,9,12, 34,10,20);
    block(STONE, 32,6,5, 37,8,11);
    block(MOSS, 32,8,5, 36,9,11);
    block("bamboo_planks", 36,6,15, 37,13,16);
    block("brown_terracotta", 36,13,15, 38,16,17);
    block(PAD, 37,6,13, 38,11,15);
    block(PAD, 36,6,18, 37,11,20);
    block(PAD, 24,6,0, 31,7,9);
    block(PAD, 24,7,2, 28,9,8);
    // A little jet carries the frog in a leap above the right bank.
    light(0x67cbea, 24,9,3, 27,13,6);
    light(0xb9fbff, 24,13,3, 26,16,5);
    light(0x7dcbe6, 28,9,1, 30,11,3);
    light(0x7dcbe6, 31,11,3, 32,12,4);
  }

  private void tadpole(int x, int z) {
    int tail = Math.sin(time*.28 + x) > 0 ? 0 : 1;
    block(DARK, x,6,z, x+4,7,z+3);
    block(DARK, x+4,6,z+1, x+6,7,z+2);
    block(DARK, x+6,6,z+tail, x+8,7,z+1+tail);
    light(0xadddb5, x,7,z, x+1,8,z+1);
    light(0xadddb5, x,7,z+2, x+1,8,z+3);
  }

  /** A leaping marsh frog. The real brass grip hangs from its pink tongue.
   * The lids blink at rest. The throat lights on a successful collection. */
  private void bullfrog() {
    block(FROG, 10,32,-13, 22,40,4);
    paint(WHITE, 0xf6df94, 11,29,-8, 21,32,2);
    block(FROG, 9,34,-21, 23,41,-13);
    block(FROG, 11,40,-13, 21,42,-6);
    paint(WHITE, 0xffe998, 10,32,-21, 22,34,-13);
    block(PINK, 13,32,-22, 19,34,-21);
    block("brown_terracotta", 9,34,-22, 23,35,-21);
    block(FROG, 10,35,-23, 22,38,-21);
    block("green_terracotta", 13,37,-24, 14,38,-23);
    block("green_terracotta", 18,37,-24, 19,38,-23);
    if (active) light(0xfeff90, 13,35,-24, 19,36,-23);
    // Two splayed legs, tucked forefeet and gold eyes.
    boolean blink = time % 91 >= 87;
    for (int i = 0; i < 2; i++) {
      int x = i == 0 ? 8 : 19;
      block(FROG, x,41,-21, x+5,46,-14);
      if (blink) {
        block(FROG, x+1,46,-20, x+4,47,-15);
        block(FROG, x,41,-22, x+5,45,-21);
        block(DARK, x,41,-23, x+5,42,-22);
      } else {
        block(GOLD, x,46,-21, x+5,47,-16);
        block(DARK, x+1,47,-21, x+4,48,-18);
        light(0xf8ffe3, x+1,47,-18, x+2,48,-17);
        block(GOLD, x,41,-22, x+5,45,-21);
        block("black_concrete", x+1,41,-23, x+4,45,-22);
        light(0xf8ffe3, x+1,44,-24, x+2,45,-23);
      }
      int leg = i == 0 ? 8 : 20;
      block(FROG, leg,27,2, leg+4,32,7);
      block(FROG, leg,32,4, leg+4,37,7);
      block(FROG, leg,24,3, leg+4,27,6);
      paint(FROG, 0xe8ffcc, leg,22,4, leg+4,24,8);
      int foot = i == 0 ? 8 : 22;
      block(FROG, foot,32,-12, foot+2,36,-7);
      paint(WHITE, 0xf6df94, foot,32,-15, foot+2,34,-12);
    }
    paint(FROG, 0x9fbc45, 12,40,-6, 16,41,-2);
    paint(FROG, 0x9fbc45, 17,40,-1, 20,41,2);
    paint(FROG, 0x9fbc45, 18,42,-11, 20,43,-8);
    light(0x6cd9ff, 21,19,3, 24,22,6);
    light(0xd0f9fd, 22,16,3, 24,19,5);
    light(0x7bffbd, 10,19,5, 12,21,7);
  }

  // A droplet sinks into the rune over the duration of a successful pull.
  // Keep all motes in its reserved air cell even when the player builds nearby.
  private void dew() {
    int y = active ? 26 - Math.round(8*m.progress())
        : 23 + (int)Math.round(2*Math.sin(time*.10));
    light(0x3fb379, -2,y-2,-2, 2,y-1,2);
    light(active ? 0xefffaa : 0x6be85b, -3,y-1,-3, 3,y+2,3);
    light(0xaaff7a, -2,y+2,-2, 2,y+3,2);
    light(0xeaffc1, -1,y+3,-1, 1,y+5,1);
    light(0xebfff0, -2,y,-4, 0,y+2,-3);
    for (int i = 0; i < 4; i++) {
      int height = 18 + (int)(time * (active ? .6 : .14) + 3*i) % 12;
      int x = i == 0 ? -6 : i == 2 ? 5 : 0;
      int z = i == 1 ? -6 : i == 3 ? 5 : 0;
      light(0xcdff67, x,height,z, x+1,height+1,z+1);
    }
    // Petal-shaped sparks where the returning dew touches the rune.
    light(0xffbca4, -7,16,-2, -4,17,2);
    light(0xffbca4, 4,16,-2, 7,17,2);
    light(0xffbca4, -2,16,4, 2,17,7);
    light(0xffbca4, -2,16,-7, 2,17,-4);
  }

  /** The forge is oriented left to right. A slab of iron widens into the striking face
   * beside the rune. The tongs lie across the lip of the smith's block nearest the player. */
  private void smithy() {
    // Solid end-grain stump with a pair of broad retaining straps.
    block("dark_oak_log_top", -24,0,-21, -8,5,21);
    block("dark_oak_log_top", 8,0,-21, 24,5,21);
    block("dark_oak_log_top", -8,0,-24, 8,5,-8);
    block("dark_oak_log_top", -8,0,8, 8,5,24);
    for (int x : new int[]{-19, 9}) {
      block(WOOD, x,0,-23, x+10,5,-21);
      block(WOOD, x,0,21, x+10,5,23);
      block(STEEL, x,5,-23, x+10,7,23);
    }
    block(PLANK, -23,7,-23, 23,8,-8);
    block(PLANK, -23,7,8, 23,8,23);
    block(PLANK, -23,7,-8, -8,8,8);
    block(PLANK, 8,7,-8, 23,8,8);
    // Front whetstone. The lower stone is rough, the top carries bands of bright oil.
    block("stone_bricks", -7,0,-39, 7,5,-24);
    block(DARK, -7,5,-40, 7,8,-23);
    block("polished_andesite", -6,8,-40, 6,11,-25);
    block(STEEL, -5,11,-40, 5,12,-25);
    block(IRON, -3,12,-37, -2,13,-27);
    block(IRON, -1,12,-38, 0,13,-29);
    if (active) {
      int z = -38 + Math.round(m.progress()*10);
      light(0xffd05e, 1,12,z, 4,13,z+1);
      light(0xfff8c0, 3,13,z-1, 4,14,z);
      light(0xf49543, 0,14,z-2, 1,15,z-1);
    }
    block(BRONZE, -7,8,-26, -6,12,-23);
    block(BRONZE, 6,8,-26, 7,12,-23);
    block(BRONZE, -7,8,-40, -6,12,-37);
    block(BRONZE, 6,8,-40, 7,12,-37);
    iron();
    hearth();
    tongs();
    maul();
  }

  private void iron() {
    // The horn narrows by steps to a bright point.
    block(DARK, -24,8,-7, -8,10,7);
    block(STEEL, -21,10,-5, -8,13,5);
    block(DARK, -27,13,-7, -8,14,7);
    block(STEEL, -27,14,-7, -8,16,7);
    paint(IRON, 0xc6d2da, -27,15,-8, -8,16,-7);
    block(STEEL, -30,12,-6, -27,16,6);
    block(STEEL, -34,13,-4, -30,16,4);
    paint(IRON, 0xb0bac9, -37,14,-3, -34,16,3);
    paint(IRON, 0xc6d2da, -40,15,-1, -37,16,1);
    // Flattened glowing stock on the heel. The exposed edge flares during a repair.
    block(DARK, 8,8,-7, 23,11,7);
    block(STEEL, 9,11,-8, 23,14,8);
    block(IRON, 10,14,-6, 22,16,6);
    block("deepslate_tiles", 24,0,-7, 38,6,7);
    block(STEEL, 24,6,-8, 40,10,8);
    block(IRON, 23,10,-7, 38,12,7);
    block(DARK, 23,12,-5, 38,13,5);
    block(BRONZE, 23,13,-3, 33,14,3);
    light(active ? 0xffef93 : 0xff6826, 25,14,-3, 33,15,3);
    light(active ? 0xfcffdb : 0xffbd44, 33,13,-2, 36,15,2);
    light(active ? 0xfaffc1 : 0xffbd44, 36,13,-1, 38,15,1);
    block(STEEL, 25,10,-8, 28,14,-7);
    block(STEEL, 25,10,7, 28,14,8);
    block(STEEL, 35,10,-8, 38,14,-7);
    block(STEEL, 35,10,7, 38,14,8);
  }

  private void hearth() {
    // Firebrick hood and a channel of hot coals to the rear.
    block("bricks", -8,0,24, 8,9,40);
    block(DARK, -8,8,9, 8,9,23);
    block(DARK, -8,8,23, 8,9,24);
    block(STEEL, -8,9,10, 8,11,39);
    block("bricks", -8,11,14, -5,15,39);
    block("bricks", 5,11,14, 8,15,39);
    block("bricks", -5,11,35, 5,15,39);
    block("bricks", -5,11,11, 5,14,14);
    block(DARK, -8,15,31, 8,16,40);
    m.material(COALS);
    m.glow(0xffffff, -5,11,14, 5,13,35);
    for (int i = 0; i < 4; i++) {
      int z = 15 + 4*i;
      boolean flare = active || Math.sin(time*.18 + i*2.6) > .15;
      light(flare ? 0xffc24e : 0xe53e18, -3,13,z, 4,14,z+1);
      block(DARK, -5,13,z+2, 5,15,z+3);
    }
    // Left: stacked blanks and a single copper binding. Right: folded bellows.
    block(STEEL, -21,8,11, -10,11,17);
    block(STEEL, -21,8,18, -10,11,21);
    block(IRON, -20,11,12, -11,13,16);
    block(BRONZE, -17,13,12, -14,14,16);
    block(BRONZE, -17,8,10, -14,13,11);
    block("dark_oak_planks", 9,8,10, 22,10,22);
    block("red_terracotta", 10,10,11, 21,12,21);
    for (int x = 10; x <= 19; x += 3)
      block("dark_oak_planks", x,12,11, x+2,14,21);
    block(BRONZE, 8,10,14, 10,12,18);
  }

  private void tongs() {
    // One pair laid open. The left handles are wrapped in leather. The jaws at
    // the right grasp the hot end of a flat wedge, with a brass pivot between.
    for (int i = 0; i < 4; i++) {
      int x = -20 + 5*i;
      block(STEEL, x,8,-22+i, x+5,11,-19+i);
      block(STEEL, x,8,-13-i, x+5,11,-10-i);
      if (i < 2) {
        block("red_terracotta", x,11,-22+i, x+5,12,-19+i);
        block("red_terracotta", x,11,-13-i, x+5,12,-10-i);
      } else {
        paint(IRON, 0xa9b0c1, x,11,-21+i, x+5,12,-20+i);
        paint(IRON, 0xa9b0c1, x,11,-12-i, x+5,12,-11-i);
      }
    }
    block(STEEL, 0,8,-19, 5,12,-13);
    block(BRONZE, 0,12,-19, 5,13,-13);
    block(GOLD, 1,13,-18, 4,14,-15);
    block(STEEL, 5,8,-20, 10,11,-17);
    block(STEEL, 5,8,-15, 10,11,-12);
    block(STEEL, 10,8,-21, 15,11,-18);
    block(STEEL, 10,8,-14, 15,11,-11);
    paint(IRON, 0xa3acba, 15,8,-21, 18,12,-18);
    paint(IRON, 0xa3acba, 15,8,-14, 18,12,-11);
    block(BRONZE, 12,8,-18, 22,10,-14);
    light(active ? 0xfff2a0 : 0xe97035, 12,10,-18, 17,11,-14);
    light(active ? 0xffffff : 0xffc85a, 17,10,-18, 22,11,-14);
  }

  private void maul() {
    // The pull hangs from the square striking face of a giant smith's hammer.
    // Its handle stands in a socket on the heel and tapers toward the eye.
    block(STEEL, 11,16,-6, 21,19,6);
    block(BRONZE, 12,19,-5, 20,21,5);
    block(WOOD, 13,21,-4, 19,29,4);
    block("dark_oak_planks", 12,29,-5, 20,31,5);
    block(BRONZE, 12,31,-6, 20,34,5);
    block(STEEL, 10,34,-19, 22,45,4);
    block(DARK, 9,33,-21, 23,46,-19);
    block(IRON, 8,32,-23, 24,47,-21);
    block("workshop/array_anvil", 8,32,-24, 24,48,-23);
    block("polished_andesite", 11,35,4, 21,44,6);
    block(STEEL, 12,37,6, 20,42,8);
    block(BRONZE, 9,33,-9, 10,46,-4);
    block(BRONZE, 22,33,-9, 23,46,-4);
    block(BRONZE, 10,45,-9, 22,46,-4);
    block(BRONZE, 10,33,-9, 12,34,-4);
    block(BRONZE, 20,33,-9, 22,34,-4);
    block(GOLD, 13,46,-10, 19,47,-3);
    block(WOOD, 14,47,-8, 18,48,-5);
    block(DARK, 10,32,-19, 22,34,-11);
    // Glowing temper lines run along the hammer toward the handgrip.
    for (int i = 0; i < 3; i++) {
      int z = -17 + 3*i;
      int color = active && Math.sin(m.progress()*12 + i) > 0 ? 0xffe98a : 0xf56e23;
      light(color, 9,37,z, 10,42,z+1);
      light(color, 22,37,z, 23,42,z+1);
      light(color, 13,45,z, 19,46,z+1);
    }
  }
}
