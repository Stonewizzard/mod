package com.example.examplemod;

/**
 * Restoration springs. All three take water from the three real source blocks at
 * z=24..40. The lower bowl at the very front is the rune and holds the item.
 */
final class RelicWorkshops {
  private static final int[] FACETS = {2,5,8,11,9,6,3};
  private static final String
      FLOW = "water_flow", POOL = "water_still", SNOW = "snow", ICE = "packed_ice",
      BLUE = "blue_ice", NIGHT = "polished_blackstone", ROCK = "polished_deepslate",
      COPPER = "workshop/frost_bronze", IRON = "deepslate_tiles", GOLD = "gold_block",
      TIMBER = "stripped_dark_oak_log", WOOD = "spruce_planks", CALCITE = "calcite",
      RIME = "workshop/spring3_rime", TIDE = "workshop/spring3_tide",
      RED = "workshop/spring3_lacquer", PAPER = "workshop/spring3_paper",
      PINE = "workshop/spring3_pine",
      CRYSTAL = "workshop/spring3_glacier", FLUTE = "workshop/spring3_marble",
      FRIEZE = "workshop/spring3_meander";
  private final WorkshopGeometry mesh;
  private final float time, pulse;
  private final boolean active;

  private RelicWorkshops(WorkshopGeometry mesh, float time, boolean active) {
    this.mesh = mesh;
    this.time = time;
    this.active = active;
    pulse = active ? (float)Math.sin(Math.PI * mesh.progress()) : 0;
  }

  static void build(WorkshopGeometry mesh, WorkshopKind kind, float time, boolean active) {
    var spring = new RelicWorkshops(mesh, time, active);
    switch (mesh.design()) {
      case 0 -> spring.bluefall();
      case 1 -> spring.snowmelt();
      default -> spring.heart();
    }
  }

  private void block(String tile, float x, float y, float z, float X, float Y, float Z) {
    mesh.material(tile);
    mesh.box(0xffffff, x,y,z, X,Y,Z);
  }

  private void pair(String tile, float x, float y, float z, float X, float Y, float Z) {
    block(tile, x,y,z, X,Y,Z);
    block(tile, -X,y,z, -x,Y,Z);
  }

  private void glow(String tile, int tint, float x, float y, float z, float X, float Y, float Z) {
    mesh.material(tile);
    mesh.glow(tint, x,y,z, X,Y,Z);
  }

  private void flow(float x, float y, float z, float X, float Y, float Z) {
    mesh.material(FLOW);
    mesh.box(0x529fff, x,y,z, X,Y,Z);
  }

  private float fill(int y, int color) {
    float top = y + 1 + pulse*2;
    mesh.material(POOL);
    mesh.box(color, -5,y,-5, 5,top,5);
    return top;
  }

  // A column of water falls into the front bowl when the valve opens.
  private void pour(float spout, float surface) {
    if (!active) return;
    for (int i=0; i<8; i++) {
      float hi = spout-(spout-surface)*i*i/64;
      float lo = i==7 ? surface : spout-(spout-surface)*(i+1)*(i+1)/64;
      flow(-2,lo,7-i, 2,hi+1,8-i);
    }
  }

  // Bluefall. Exposed slate, progressively higher blue shafts and an ancient
  // floodgate. The water pours out of the split between two overhanging ledges.
  private void bluefall() {
    block(ROCK, -24,0,10, 24,10,54);
    block(TIDE, -24,10,10, 24,16,54);
    block(ROCK, -24,16,40, 24,32,54);
    pair(ROCK, 24,0,10, 34,24,52);
    pair(BLUE, 24,24,10, 34,29,52);
    pair(ICE, 24,29,16, 32,31,40);
    pair(SNOW, 25,31,18, 32,32,38);
    pair(IRON, 34,0,15, 39,16,31);
    pair(RIME, 34,16,17, 38,24,30);
    pair(ICE, 34,24,18, 39,28,26);
    pair(SNOW, 34,28,18, 38,30,24);
    block(ROCK, -40,0,33, -34,26,49);
    block(RIME, -39,26,40, -34,36,48);
    block(ROCK, 34,0,34, 38,23,49);
    block(BLUE, 34,23,37, 37,32,47);

    // Six individual spires with bright flanks and ragged snow caps.
    cliff(-34,29,40, -24,65,53);
    cliff(-24,32,40, -12,78,55);
    cliff(-12,32,41, 2,63,54);
    cliff(2,32,41, 13,68,55);
    cliff(13,32,40, 24,56,54);
    cliff(24,29,43, 34,67,53);
    // Jagged lower shelves on the exposed sides of the ice sheet.
    block(BLUE, -38,36,41, -34,48,48);
    block(ICE, -37,48,41, -34,53,47);
    block(SNOW, -37,53,41, -34,55,46);
    block(ROCK, 34,32,41, 38,43,47);
    block(RIME, 34,43,41, 37,50,47);
    block(ICE, 34,50,42, 36,54,46);
    block(SNOW, 34,54,42, 36,55,46);
    block(ICE, 24,29,40, 33,38,43);
    block(RIME, 24,38,40, 29,55,43);
    block(ICE, 24,55,40, 27,58,43);
    block(SNOW, 24,58,40, 27,60,43);
    block(RIME, 29,38,42, 33,46,43);
    block(SNOW, 29,46,41, 33,48,43);
    block(ICE, -24,44,26, -21,55,28);
    block(SNOW, -24,55,26, -21,57,28);
    block(BLUE, -24,32,33, -17,60,40);
    block(RIME, -17,32,33, -13,58,40);
    block(ICE, -24,60,34, -19,63,40);
    block(SNOW, -23,63,35, -20,64,39);
    block(ROCK, -24,32,26, -13,42,33);
    block(ICE, -24,42,28, -16,50,33);
    block(SNOW, -23,50,28, -16,52,33);
    block(TIDE, -23,32,25, -14,42,26);
    block(RIME, 14,32,35, 23,46,40);
    block(CALCITE, 15,46,35, 22,49,40);
    block(ICE, 18,32,28, 22,37,35);
    block(SNOW, 18,37,29, 22,39,35);

    // Old piping is half buried in the glacier. A copper hood forms the source.
    block(ROCK, -12,52,34, 13,60,41);
    block(COPPER, -13,52,33, 13,56,34);
    block(TIDE, -12,56,32, 12,60,34);
    block(ICE, -11,60,34, 12,62,41);
    block(SNOW, -10,62,35, 5,64,41);
    block(SNOW, 6,62,37, 11,63,40);
    block(IRON, -10,46,39, 10,52,41);
    pair(COPPER, 8,46,34, 10,52,39);
    block(RIME, -11,32,29, 11,34,41);
    pair(ICE, 7,34,30, 11,36,41);
    flow(-8,48,33, 8,52,39);
    flow(-7,34,33, 7,48,38);
    flow(-5,34,31, 4,49,33);
    flow(-7,34,29, 7,35,31);
    for (int i=0; i<5; i++) {
      float x=-6+i*2.5F;
      float y=35+(time*.13F + i*2)%5;
      glow("white_concrete", 0x9eeaff, x,y,28, x+1,y+1,29);
    }
    // Creeping ice on one edge makes the fall asymmetric. Flecks of foam
    // run down both faces, interrupting the blue sheet.
    flow(-13,33,30, -11,39,33);
    flow(-13,32,28, -11,33,33);
    flow(-13,39,31, -11,41,33);
    block(ICE, 7,36,31, 10,39,33);
    block(RIME, 10,36,32, 11,42,33);
    block(RIME, 11,32,32, 13,42,33);
    block(SNOW, 10,42,32, 13,43,33);
    for (int i=0; i<3; i++) {
      float y=46-(time*.5F+i*4)%11;
      glow("white_concrete", 0x9cdffe, -5+3*i,y,30, -3+3*i,y+1,31);
    }
    // A few uneven teeth break up the cornice.
    for (int x : new int[]{-12,-10,9,11}) {
      int y=43+Math.floorMod(x,5);
      block(RIME, x,y,33, x+2,52,34);
      block(ICE, x,y-2,33, x+1,y,34);
    }

    // Cut spillway feeding a much smaller pool between the boulders.
    block(IRON, -24,16,12, 24,23,24);
    pair(TIDE, 5,23,13, 24,27,24);
    pair(ICE, 6,27,16, 23,29,24);
    block(SNOW, -21,29,17, -11,31,24);
    pair(ROCK, 8,0,-3, 33,10,10);
    pair(RIME, 8,10,-4, 36,15,10);
    pair(ROCK, 11,15,0, 24,20,10);
    pair(TIDE, 10,20,3, 24,23,10);
    pair(ROCK, 12,16,10, 23,23,12);
    pair(COPPER, 8,1,-6, 14,9,-3);
    pair(ROCK, 17,1,-5, 31,7,-3);
    pair(IRON, 15,7,-5, 34,10,-3);
    pair(TIDE, 18,1,-6, 30,7,-5);
    pair(ICE, 16,6,-6, 18,14,-5);
    pair(ICE, 15,10,-5, 19,13,-4);
    block(BLUE, -34,15,1, -24,21,8);
    block(ROCK, -22,23,3, -14,26,9);
    block(ICE, -21,26,3, -16,32,7);
    block(ICE, -16,26,4, -14,29,8);
    block(SNOW, -30,21,1, -25,23,6);
    block(ICE, 25,15,0, 33,20,8);

    block(BLUE, -35,15,-4, -23,18,0);
    block(ICE, -33,18,-4, -26,22,0);
    block(ICE, -32,22,-4, -28,28,0);
    block(SNOW, -32,28,-3, -29,30,0);
    block(SNOW, -35,18,-4, -33,20,0);
    block(ICE, -27,18,0, -24,20,1);
    block(SNOW, 27,20,1, 33,22,7);
    block(COPPER, 27,16,-2, 32,19,0);

    block(ROCK, -5,21,8, 5,23,12);
    pair(COPPER, 3,23,8, 5,27,14);
    flow(-3,23,active ? 8 : 11, 3,25,24);
    float gate = active ? 25 + pulse*2 : 23;
    block(COPPER, -3,gate,8, 3,gate+3,11);
    block(IRON, -8,0,-6, 8,7,8);
    block(TIDE, -8,7,-7, 8,11,8);
    pair(ICE, 5,11,-6, 8,15,7);
    block(RIME, -5,11,-7, 5,14,-5);
    block(COPPER, -5,11,5, 5,14,7);
    glow("white_concrete", 0x83edff, -2,8,-8, 2,10,-7);
    pour(24, fill(11,0x69d5ff));

    // The valve hangs on the broken iron brace of a lift.
    block(IRON, 12,23,3, 21,36,8);
    block(COPPER, 11,26,1, 22,29,3);
    block(ROCK, 13,32,-20, 20,36,3);
    block(TIDE, 11,32,-22, 21,38,-20);
    block(ICE, 12,36,-19, 20,39,-12);
    block(SNOW, 13,39,-19, 19,41,-13);
    block(COPPER, 14,33,-23, 18,37,-22);
  }

  private void cliff(int x, int y, int z, int X, int Y, int Z) {
    block(BLUE, x,y,z, X,Y-11,Z);
    block(RIME, x,Y-11,z, X,Y-5,Z);
    block(ICE, x+1,Y-5,z, X,Y-1,Z-1);
    block(SNOW, x+1,Y-1,z+1, X-1,Y+1,Z-2);
    if (x<0) block(SNOW, x+2,Y+1,z+3, X-3,Y+2,Z-4);
  }

  // Snowmelt Shrine. A mountain onsen set into a shrine courtyard. Snow
  // gathers on the raised ends of the torii. Two paper lanterns face the bath.
  private void snowmelt() {
    block("stone_bricks", -25,0,13, 25,9,55);
    block(ROCK, -25,9,13, 25,16,55);
    block("stone_bricks", -24,16,40, 24,27,55);
    block(TIMBER, -24,27,40, 24,32,54);
    pair(ROCK, 25,0,11, 38,13,54);
    pair(TIMBER, 25,13,11, 39,17,55);
    pair("stone_bricks", 24,17,24, 36,25,53);
    pair(TIMBER, 24,25,24, 37,30,53);
    pair("stone_bricks", 24,16,24, 25,17,55);
    pair(SNOW, 29,30,25, 37,31,38);
    pair(ROCK, 28,31,30, 33,32,36);
    pair(ROCK, 29,30,40, 36,33,49);
    pair(SNOW, 29,33,41, 36,35,48);
    pair(SNOW, 26,30,41, 29,32,49);
    // Planks made damp by the warm water. Alternate lengths break up the edge.
    pair(TIMBER, 8,0,-3, 37,5,11);
    pair(TIMBER, 8,5,-4, 39,10,11);
    pair(WOOD, 8,10,-5, 38,13,0);
    pair(WOOD, 8,10,0, 39,13,6);
    pair(WOOD, 8,10,6, 40,13,11);
    pair(ROCK, 8,0,11, 25,13,13);
    block(TIMBER, -24,16,15, 24,21,24);
    block(WOOD, -24,21,19, 24,27,24);
    pair(TIMBER, 8,13,8, 24,16,13);
    pair(WOOD, 8,16,9, 24,19,15);
    pair(TIMBER, 8,19,12, 24,21,15);
    pair(ROCK, 24,17,16, 37,23,24);
    pair(SNOW, 26,23,17, 37,25,23);
    pair(TIMBER, 4,27,19, 26,31,24);
    pair(SNOW, 8,31,20, 21,32,24);

    // Branches and snow drift between the bath stones.
    block(PINE, -40,25,18, -30,28,24);
    block(PINE, -34,25,17, -29,29,18);
    block(SNOW, -39,28,19, -35,29,24);
    block(PINE, 33,31,28, 39,32,37);
    block(PINE, 29,28,16, 36,32,22);
    block(PINE, 28,25,16, 34,28,21);
    block(ICE, 34,25,18, 37,28,23);
    block(SNOW, 34,28,22, 37,29,23);
    block(PINE, -39,35,40, -30,42,51);
    block(PINE, -35,42,41, -27,45,49);
    block(SNOW, -34,45,42, -27,47,48);
    block(PINE, 30,35,41, 37,39,49);
    block(SNOW, 29,39,41, 37,40,49);
    pair(TIMBER, 11,0,-6, 16,10,-4);
    pair(COPPER, 11,4,-7, 16,6,-6);
    pair(TIMBER, 32,0,-5, 37,10,-4);
    pair(NIGHT, 32,1,-6, 37,4,-5);

    // Load-bearing pillars, black collars and projecting bronze joinery.
    pair(NIGHT, 15,32,39, 24,39,53);
    pair(RED, 16,39,40, 23,65,50);
    pair(GOLD, 16,39,38, 23,42,40);
    pair(NIGHT, 16,42,38, 23,44,40);
    pair(NIGHT, 14,65,40, 25,69,52);
    pair(RED, 23,56,41, 32,61,48);
    block(RED, -16,56,41, 16,61,48);
    block(RED, -4,61,43, 4,69,47);
    block(NIGHT, -4,58,40, 4,69,41);
    block(GOLD, -3,59,39, 3,64,40);
    block(RED, -2,60,38, 2,63,39);
    block(NIGHT, -23,69,40, 23,73,53);
    block(RED, -26,73,40, 26,75,53);
    block(SNOW, -26,75,41, 26,77,52);
    pair(NIGHT, 23,70,40, 26,73,53);
    pair(NIGHT, 26,71,40, 35,75,53);
    pair(RED, 26,75,40, 35,77,53);
    pair(SNOW, 27,77,40, 36,79,52);
    pair(NIGHT, 35,73,40, 40,77,53);
    pair(SNOW, 36,77,40, 40,80,53);
    pair(GOLD, 33,69,43, 35,71,48);

    // Shimenawa rope and folded paper streamers hanging across the gate.
    pair(WOOD, 11,53,38, 16,55,41);
    pair(WOOD, 5,52,38, 11,54,40);
    block(WOOD, -5,51,38, 5,53,40);
    for (int x : new int[]{-10,-2,7}) {
      int y = x==-2 ? 51 : 52;
      block("quartz_block_top", x,y-4,38, x+3,y,39);
      block(PAPER, x+1,y-6,38, x+4,y-4,39);
      block("quartz_block_top", x,y-9,38, x+2,y-6,39);
    }
    pair(NIGHT, 16,59,27, 22,62,40);
    pair(COPPER, 18,57,30, 20,59,33);
    pair(NIGHT, 14,55,27, 24,57,36);
    pair(RED, 14,46,28, 24,55,35);
    pair(NIGHT, 14,44,27, 24,46,36);
    for (int x : new int[]{-19,19}) {
      glow(PAPER, active ? 0xffedaf : 0xffcc70, x-4,46,27, x+4,55,28);
      block(COPPER, x-1,42,30, x+1,44,33);
      block(RED, x-1,37,30, x+1,42,33);
    }

    // A stone offering stand in the space beneath the gate.
    block(ROCK, -7,32,42, 7,34,52);
    block(NIGHT, -4,34,44, 4,37,50);
    block(RED, -7,37,42, 7,39,52);
    block(GOLD, -4,39,44, 4,40,50);
    glow(PAPER, 0xffd372, -2,40,45, 2,44,49);

    // White wisps rise from the spring between the streamers and the bather.
    for (int i=0; i<7; i++) {
      float x = -13+4*i;
      float h = (time*(active ? .23F : .1F)+6*i+18)%18;
      float z = 27+i%3*3;
      float r = h>14 ? .5F : 1;
      glow("white_concrete", 0xc4dcef, x-r,32+h,z, x+r,32+h+2,z+1);
      if(h>7 && h<15)
        glow("white_concrete", 0xe7f5ff, x-r+1,34+h,z, x+r+2,35+h,z+1);
    }

    // A stone lantern left of the wash basin, a folded towel beside it.
    block(ROCK, -34,13,-3, -20,15,8);
    block("stone_bricks", -30,15,-1, -24,18,6);
    block(ROCK, -33,18,-4, -21,20,8);
    glow(PAPER, 0xffb747, -31,20,-2, -23,26,6);
    for(int x : new int[]{-32,-23}) {
      block(NIGHT, x,20,-3, x+1,26,7);
    }
    block(ROCK, -35,26,-5, -19,28,8);
    block(SNOW, -34,28,-4, -20,29,7);
    block(ROCK, -31,29,-1, -23,31,5);
    block(SNOW, -30,31,0, -24,32,4);
    block(RED, -17,13,1, -12,21,6);
    block(CALCITE, -17,21,0, -12,22,6);
    block(CALCITE, -17,16,0, -12,21,1);
    block(RED, -17,17,-1, -12,18,0);
    block("white_wool", -17,13,-2, -11,14,0);
    block("white_wool", -17,13,0, -12,16,1);
    block("white_wool", -17,13,-6, -11,14,-2);
    block("white_wool", -17,7,-7, -11,14,-6);
    block(RED, -17,9,-8, -11,10,-7);
    // A cedar scoop and small wash pail.
    block(TIMBER, 25,13,-3, 35,15,7);
    block(WOOD, 25,15,-3, 35,17,7);
    block(NIGHT, 25,17,-3, 35,18,7);
    block(WOOD, 25,18,-3, 35,20,7);
    block(TIMBER, 26,20,0, 38,22,2);
    block(WOOD, 24,20,-1, 26,23,3);

    // The small post that holds the valve echoes the gate.
    block(TIMBER, 12,13,-3, 21,17,7);
    block(RED, 14,17,0, 19,37,5);
    block(NIGHT, 11,32,-20, 21,35,0);
    block(RED, 12,35,-20, 20,38,0);
    block(GOLD, 14,33,-21, 18,37,-20);
    block(NIGHT, 11,38,-22, 21,40,7);
    block(SNOW, 12,40,-21, 20,41,4);

    // A bamboo spillpipe fills the smaller cedar basin.
    block(TIMBER, -4,20,8, 4,24,15);
    block(TIMBER, -4,21,15, 4,24,19);
    block(TIMBER, -4,24,8, 4,26,19);
    pair(WOOD, 2,26,8, 4,29,19);
    block(WOOD, -4,27,19, 4,28,24);
    pair(TIMBER, 2,28,19, 4,30,24);
    flow(-2,26,active ? 8 : 10, 2,28,19);
    flow(-2,28,18, 2,29,24);
    block(RED, -2,active ? 28 : 26,8, 2,active ? 31 : 29,10);
    block(TIMBER, -8,0,-5, 8,4,8);
    block(WOOD, -8,4,-6, 8,9,8);
    block(NIGHT, -8,9,-7, 8,10,8);
    block(WOOD, -8,10,-6, 8,11,8);
    pair(WOOD, 5,11,-5, 8,15,5);
    block(TIMBER, -8,11,-7, 8,15,-5);
    block(TIMBER, -8,11,5, 8,15,8);
    block(RED, -4,6,-7, 4,9,-6);
    block(COPPER, -2,6,-8, 2,9,-7);
    pour(27,fill(11,0x5495bd));
  }

  // Heart of Winter. An enormous levitating glacier shard hangs between the
  // remains of a marble colonnade. When lowered, its meltwater cascades into the pool.
  private void heart() {
    block(NIGHT, -24,0,15, 24,5,55);
    block("dark_prismarine", -24,5,16, 24,14,54);
    block(FRIEZE, -24,14,14, 24,16,55);
    block(FLUTE, -24,16,40, 24,26,55);
    block("dark_prismarine", -24,26,40, 24,31,55);
    block(FRIEZE, -24,31,40, 24,32,54);
    // A socket underneath the drifting point catches the meltwater.
    pair(GOLD, 4,32,40, 9,33,54);
    block(GOLD, -4,32,50, 4,33,54);
    pair(GOLD, 2,32,40, 4,33,43);
    mesh.material(POOL);
    mesh.box(0x7fe5ff, -4,32,43, 4,32.875F,50);
    flow(-2,32,40, 2,32.875F,43);
    pair(NIGHT, 24,0,14, 39,6,55);
    pair(CALCITE, 24,6,17, 37,14,53);
    pair(FRIEZE, 24,14,15, 39,18,55);
    pair(FLUTE, 24,18,16, 37,26,54);
    pair("dark_prismarine", 24,26,15, 39,29,55);
    pair(FRIEZE, 24,29,16, 38,32,54);

    // Fluted columns, each split at a different seam in the stone.
    pair(CALCITE, 21,32,40, 39,36,55);
    pair(NIGHT, 22,36,41, 38,39,54);
    pair(GOLD, 24,39,42, 36,41,53);
    pair(FLUTE, 25,41,43, 35,60,52);
    pair(CALCITE, 24,41,42, 26,60,43);
    pair(CRYSTAL, 29,45,42, 31,56,43);
    pair(GOLD, 28,48,41, 32,53,42);
    pair(CRYSTAL, 29,49,40, 31,52,41);
    pair(CALCITE, 34,41,42, 36,60,43);
    pair(FRIEZE, 24,60,42, 36,63,53);
    pair(CALCITE, 22,63,40, 38,66,55);
    pair("dark_prismarine", 22,66,40, 39,70,55);
    pair(GOLD, 23,70,41, 37,71,53);
    block(FLUTE, -36,71,41, -24,74,53);
    block(FLUTE, -33,74,41, -24,77,53);
    block(ICE, -36,74,42, -33,76,51);
    block(SNOW, -33,77,42, -26,79,51);
    block(CALCITE, 23,71,42, 33,74,52);
    block(CALCITE, 23,74,42, 28,76,52);
    block(ICE, 28,74,43, 32,75,50);

    // The fractured ends of the temple arch still cradle the frozen heart.
    pair("dark_prismarine", 18,36,41, 22,43,53);
    pair(GOLD, 16,40,42, 18,45,51);
    pair(FLUTE, 16,45,42, 19,54,51);
    pair(GOLD, 17,54,42, 20,58,51);
    pair(GOLD, 18,58,42, 22,63,51);
    pair("dark_prismarine", 16,63,41, 22,69,53);
    pair("dark_prismarine", 12,68,42, 16,72,52);
    pair(GOLD, 8,70,43, 12,73,51);
    pair(GOLD, 14,64,42, 16,68,51);
    pair(ICE, 16,69,43, 21,72,52);

    // Two horned bowls catch droplets on either side of the crystal.
    pair("dark_prismarine", 14,32,35, 21,36,48);
    pair(GOLD, 12,36,32, 22,38,40);
    pair(NIGHT, 13,38,33, 21,41,39);
    pair(CRYSTAL, 15,41,34, 19,45,38);
    pair(ICE, 16,45,35, 18,48,37);
    for(int s : new int[]{-1,1}) {
      for(int i=0; i<3; i++) {
        float h = 48 + (12+i*4+time*(active ? .27F : .09F))%12;
        float x = s*17+i-1;
        glow("white_concrete", 0xa6edff, x,h,35, x+1,h+1,36);
      }
    }
    float sway = (float)Math.sin(time*.07F)*1.25F;
    float y = 40 + sway - 5*pulse;
    glacier(y);
    if (active) {
      float width = .5F+pulse;
      flow(-width,32.875F,45, width,y,47);
    } else {
      float drop = 32.875F+(y-33.875F)*(1-(time/22)%1);
      glow(CRYSTAL, 0xccffff, -.5F,drop,46, .5F,drop+1,47);
    }

    // An inlaid runnel lets water into the front basin. Striped stone
    // profiles descend toward carved outlets just behind the offering.
    block("dark_prismarine", -24,16,17, 24,26,24);
    block(FLUTE, -24,26,18, 24,30,24);
    block(GOLD, -24,30,20, 24,31,24);
    pair(CALCITE, 10,31,20, 22,32,24);
    block(FLUTE, -8,16,10, 8,23,17);
    block(FRIEZE, -8,23,9, 8,26,17);
    block(GOLD, -7,26,8, 7,28,18);
    pair(FLUTE, 2,28,8, 7,31,18);
    block(CALCITE, -8,30,18, 8,31,20);
    pair("dark_prismarine", 3,31,18, 8,32,24);
    flow(-3,31,18, 3,32,24);
    flow(-2,28,active ? 8 : 11, 2,30,18);
    flow(-2,30,16, 2,32,18);
    block(CRYSTAL, -2,active ? 30 : 28,8, 2,active ? 32 : 31,11);

    // Broken colonnade mirrored on the near shore.
    pair(NIGHT, 8,0,-6, 27,6,14);
    pair(NIGHT, 27,0,-3, 38,6,14);
    pair(FLUTE, 9,6,-5, 37,11,16);
    pair(CALCITE, 8,11,-7, 39,14,16);
    pair(FRIEZE, 8,14,-6, 39,16,14);
    pair(CALCITE, 24,14,14, 38,16,15);
    pair("dark_prismarine", 9,16,-4, 37,18,14);
    pair(CALCITE, 25,18,-3, 36,21,9);
    pair(FLUTE, 26,21,-2, 35,27,7);
    pair(GOLD, 26,27,-2, 35,29,7);
    pair(ICE, 27,29,0, 33,31,6);
    pair("dark_prismarine", 12,7,-6, 21,11,-5);
    pair(GOLD, 14,9,-7, 19,11,-6);
    pair("dark_prismarine", 27,6,-6, 34,11,-5);
    pair(FLUTE, 25,0,-7, 32,6,-6);
    pair(CALCITE, 11,18,0, 21,21,10);
    pair(FRIEZE, 12,21,2, 20,24,9);
    block(CRYSTAL, -19,24,4, -14,29,8);
    block(ICE, -18,29,5, -15,32,7);
    block(FLUTE, 12,24,2, 20,36,8);
    block(GOLD, 12,32,-19, 20,34,2);
    block(FLUTE, 10,34,-21, 22,38,2);
    block("dark_prismarine", 9,38,-22, 23,41,4);
    block(GOLD, 13,34,-22, 19,38,-21);
    block(CRYSTAL, 14,35,-23, 18,39,-22);
    block(ICE, 12,41,-20, 20,44,-12);

    // The front of the carved vessel repeats the crystal's pointed silhouette.
    block(NIGHT, -8,0,-6, 8,4,15);
    block(FLUTE, -7,4,-5, 7,9,15);
    block(FRIEZE, -8,9,-6, 8,11,15);
    block(GOLD, -8,11,-7, 8,12,15);
    pair(CALCITE, 5,12,-5, 8,15,5);
    block("dark_prismarine", -8,12,-7, 8,14,-5);
    block("dark_prismarine", -8,12,5, 8,14,15);
    block(NIGHT, -5,4,-6, 5,9,-5);
    block(GOLD, -3,5,-7, 3,9,-6);
    glow(CRYSTAL, 0x92ffff, -2,6,-8, 2,10,-7);
    glow(CRYSTAL, 0x92ffff, -1,4,-8, 1,6,-7);
    pour(28,fill(12,0x76eaff));
  }

  private void glacier(float y) {
    // Each successive facet has one bright face and a deeply shaded return.
    for (int i=0; i<FACETS.length; i++) {
      int r = FACETS[i];
      int z = 46 - r/2;
      float bottom = y+5*i;
      block(BLUE, -r,bottom,z, r,y+5*(i+1),47+r/2);
      block(RIME, -r,bottom,z-2, -r+2,y+5*(i+1),z);
      block(CRYSTAL, -r+2,bottom,z-2, r,y+5*(i+1),z);
      if (i>0 && i<4) {
        block(CRYSTAL, -r+2,bottom,z-5, r-2,y+5*(i+1),z-2);
      }
    }
    glow("white_concrete", 0xb6faff, -1,y+7,35, 1,y+22,36);
    glow(RIME, 0xffffff, -6,y+15,34, 6,y+17,35);
    glow(CRYSTAL, 0x81ffff, -3,y+13,34, 3,y+15,35);
    glow(CRYSTAL, 0x81ffff, -3,y+17,34, 3,y+19,35);
    glow("white_concrete", 0xfeffff, -1,y+11,33, 1,y+21,34);
    glow("white_concrete", 0xd6feff, -3,y+15,33, -1,y+17,34);
    glow("white_concrete", 0xd6feff, 1,y+15,33, 3,y+17,34);
  }
}
