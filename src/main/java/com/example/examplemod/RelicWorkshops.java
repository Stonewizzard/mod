package com.example.examplemod;

/**
 * Restoration springs. All three take water from the three real source blocks at
 * z=24..40. The lower bowl at the very front is the rune and holds the item.
 */
final class RelicWorkshops {
  private static final String
      FLOW = "water_flow", POOL = "water_still", SNOW = "snow", ICE = "packed_ice",
      BLUE = "blue_ice", ROCK = "polished_deepslate",
      COPPER = "workshop/frost_bronze", IRON = "deepslate_tiles",
      TIMBER = "stripped_dark_oak_log", WOOD = "spruce_planks", CALCITE = "calcite",
      RIME = "workshop/spring3_rime", TIDE = "workshop/spring3_tide",
      CREST = "workshop/ice4_crest", VANE = "workshop/ice4_lintel",
      PINE = "workshop/spring3_pine", SHALE = "workshop/ice4_slate",
      AURORA = "workshop/ice4_aurora", BASALT = "workshop/ice4_basalt",
      BRONZE = "workshop/ice4_bronze";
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
      case 1 -> spring.twinSprings();
      default -> spring.gorge();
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
    if (mesh.design() == 0) mesh.flowToFront(0x529fff, x,y,z, X,Y,Z);
    else mesh.box(0x529fff, x,y,z, X,Y,Z);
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

  // Bluefall Weir. Exposed slate, progressively higher blue shafts and an ancient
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
    block(SHALE, -23,32,25, -14,42,26);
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
    // The bronze snowflake wakes as the upper pool feeds the channel.
    float tick = active ? 50 * mesh.progress() : 0;
    float supply = surge(tick);
    block(ROCK, -8,50,31, 8,61,32);
    block(CREST, -8,48,29, 8,64,31);
    block(ICE, -8,62,31, 8,64,34);
    glow("white_concrete", supply > 0 ? 0xd1feff : 0x42abbf, -1,55,28, 1,57,29);
    if (supply > 0) {
      int arm = 1 + Math.round(5*supply);
      for (int i=-1; i<=1; i+=2) {
        glow(RIME, 0xdbffff, i<0 ? -arm-1 : 1,55,28, i<0 ? -1 : arm+1,57,29);
        glow(RIME, 0xdbffff, -1,i<0 ? 55-arm : 57,28, 1,i<0 ? 55 : 57+arm,29);
      }
    }
    // The water_flow strip runs down the sheet and folds over the lower lip.
    // Tint the thin edge and the eddies where it breaks against the ice.
    flow(-8,48,33, 8,52,39);
    flow(-7,34,33, 7,48,38);
    flow(-5-2*supply,34,31, -4,49,33);
    mesh.flowToFront(0x60b6ff, -4,34,31, 3,49,33);
    mesh.flowToFront(0x84ceff, 3,34,31, 4+2*supply,49,33);
    mesh.flowToFront(0x83cfff, -7,34,29, 7,35,31);
    // The real pool surface can sit at y=28.91 where the water meets the frame.
    mesh.flowToFront(0x58adf7, -6,28.75F,28, 6,35,29);
    // Foam clings to the spillway. None of it contributes to the outline.
    mesh.flowToFront(0xbbf3ff, -6,35,29, -3,36,31);
    mesh.flowToFront(0xf1ffff, -4,36,30, -3,37,31);
    mesh.flowToFront(0xe6ffff, -3,35,28, 0,36,30);
    mesh.flowToFront(0x8edcff, -3,35,30, 2,36,31);
    mesh.flowToFront(0xaffaff, 2,35,29, 5,36,31);
    mesh.flowToFront(0xddffff, 2,36,30, 4,37,31);
    // Creeping ice on one edge makes the fall asymmetric.
    block(ICE, -13,33,30, -11,39,33);
    block(ICE, -13,32,28, -11,33,33);
    block(ICE, -13,39,31, -11,41,33);
    block(ICE, 7,36,31, 10,39,33);
    block(RIME, 10,36,32, 11,42,33);
    block(RIME, 11,32,32, 13,42,33);
    block(SNOW, 10,42,32, 13,43,33);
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
    pair(BRONZE, 18,1,-6, 30,7,-5);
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
    block(IRON, -8,0,-6, 8,7,8);
    block(SHALE, -8,7,-7, 8,11,8);
    pair(ICE, 5,11,-6, 8,15,7);
    block(RIME, -5,11,-7, 5,14,-5);
    block(COPPER, -5,11,5, 5,14,7);
    glow("white_concrete", 0x83edff, -2,8,-8, 2,10,-7);
    wash(tick);

    // Step the ice back from the bowl, clear of the copper valve farther right.
    block(BLUE, 11,15,-7, 22,20,0);
    block(ICE, 13,17,-9, 21,20,-7);
    block(RIME, 11,20,-10, 22,23,3);
    block(ICE, 12,23,-10, 22,26,6);
    block(SNOW, 12,26,-10, 16,27,-3);
    block(RIME, 22,20,-8, 24,25,0);
    block(RIME, 16,26,-9, 22,30,4);
    block(ICE, 18,30,-9, 22,33,3);
    block(SNOW, 18,33,-9, 22,34,2);
  }

  private static float ease(float t) {
    t = Math.clamp(t, 0, 1);
    return t*t*(3-2*t);
  }

  // Sample the same release progressively later down the channel. Closing the
  // gate cuts off the head of the jet while the water in flight keeps falling.
  private static float surge(float age) {
    return ease(age/3) * ease((22-age)/4);
  }

  private void wash(float tick) {
    flow(-3,23,11, 3,25,24);
    // The three real source blocks end at z=24. Skim the pool, spill over
    // its edge, then run between the banks toward the closed gate at z=11.
    for (int i=0; i<2; i++) {
      float h = surge(tick-i);
      // Root the crest in the pool and bring its leading edge to the spill at tick 2.
      float crest = 28.75F + 1.25F*ease(4*h) + 2*h;
      if (h > 0) mesh.flowToFront(0x84ceff, -4,28.75F,26-2*i, 4,crest,28-2*i);
    }
    // Both edges travel down. Lifting the lower edge on shutoff would pull
    // the last of the water back into the upper pool.
    float bottom = 30.5F - 5.5F*ease((tick-2)/3);
    float top = 30.5F - 5.5F*ease((tick-20)/3);
    if (top > bottom) mesh.flowToFront(0x60b6ff, -3,bottom,23, 3,top,24);
    for (int i=0; i<6; i++) {
      float h = surge(tick-5-i);
      if (h > 0) mesh.flowToFront(0x84ceff, -3,25,21-2*i, 3,25+1.5F*h,23-2*i);
    }
    float gate = 23 + 4*surge(tick-11);
    block(COPPER, -3,gate,8, 3,gate+3,11);
    if (gate > 23) flow(-3,23,8, 3,Math.min(gate,25),11);

    // Drop behind the tilted part over seven steps. The eighth carries
    // a shallow sheet forward across the center before the water splits.
    mesh.material(FLOW);
    for (int i=0; i<8; i++) {
      float h = surge(tick-12-i);
      if (h <= 0) continue;
      float w = (2.75F-.2F*i)*h;
      float rear = i/7F, front = Math.min(i+1,7)/7F;
      float hi = 25 - rear*(3 + 4*rear);
      float lo = 23 - front*(3 + 3*front);
      mesh.flowToFront(0x60b6ff, -w,lo,7-i, w,hi,8-i);
    }

    // Split around the part, then drain below the front rim after the last
    // of the falling water has reached the bowl.
    float surface = 12 + 2*ease((tick-24)/8)*ease((49-tick)/6);
    float edge = 4*ease((tick-19)/3), tail = 4*ease((tick-41)/2);
    float lower = 16 - (16-surface)*ease((tick-22)/2);
    float upper = 16 - (16-surface)*ease((tick-43)/2);
    for (int side = -1; side <= 1; side += 2) {
      if (edge > tail) mesh.flowToFront(0xaffaff, side < 0 ? -edge : tail,16,0,
          side < 0 ? -tail : edge,17,1);
      float x = side*3.5F;
      if (upper > lower) mesh.flowToFront(0x84ceff, x-1,lower,-1, x+1,upper,1);
      // The first impact throws two drops. A smaller pair follows as the gate closes.
      float age = tick - (side < 0 ? 20 : 21.5F);
      splash(side, age, surface, .5F);
      splash(side, age-12, surface, .38F);
    }
    mesh.material(POOL);
    mesh.box(0x69d5ff, -5,11,-5, 5,surface,5);
  }

  private void splash(int side, float age, float surface, float radius) {
    if (age < 0 || age >= 12.5F) return;
    if (age < 6) {
      // Leave the front of the jet and descend just ahead of the side runoff.
      float t = age/6;
      float x = side*(.5F + 2.75F*t);
      float z = -radius - (1.9F-radius)*t;
      float y = 17.25F + 20*radius*t*(1-t) + (surface-17.25F)*t*t;
      mesh.flowToFront(0xddffff, x-radius,y,z-radius, x+radius,y+2*radius,z+radius);
    } else {
      float t = (age-6)/6.5F;
      float x = side*3.25F, z = -1.9F-2.3F*t;
      float width = radius + t, depth = radius*(1-t);
      mesh.flowToFront(0xaffaff, x-width,surface,z-depth, x+width,surface+.5F*depth,z+depth);
    }
  }

  private void cliff(int x, int y, int z, int X, int Y, int Z) {
    block(BLUE, x,y,z, X,Y-11,Z);
    block(RIME, x,Y-11,z, X,Y-5,Z);
    block(ICE, x+1,Y-5,z, X,Y-1,Z-1);
    block(SNOW, x+1,Y-1,z+1, X-1,Y+1,Z-2);
    if (x<0) block(SNOW, x+2,Y+1,z+3, X-3,Y+2,Z-4);
  }

  // Twin Springs. Water is drawn from both sides of a high aqueduct.
  // Its tooth-shaped keystone drops as the weir opens the two outlets.
  private void twinSprings() {
    block(IRON, -24,0,8, 24,11,55);
    block(SHALE, -24,11,8, 24,16,55);
    block(ROCK, -24,16,40, 24,29,55);
    block(VANE, -24,29,40, 24,32,55);
    pair(ROCK, 24,0,8, 38,7,55);
    pair(IRON, 24,7,8, 37,17,55);
    pair(SHALE, 24,17,10, 38,24,55);
    pair(COPPER, 24,24,14, 39,26,55);
    pair(ROCK, 24,26,16, 37,31,55);
    pair(ICE, 24,31,18, 38,32,40);
    pair(SNOW, 24,31,41, 38,32,54);
    pair(ICE, 37,10,20, 39,17,32);
    pair(RIME, 38,17,21, 40,23,29);
    pair(SNOW, 38,23,21, 40,24,27);

    // A pair of freeze-cracked buttresses and their bronze conduit bands.
    pair(ROCK, 21,32,40, 39,37,55);
    block(ICE, 36,59,43, 38,63,49);
    pair(IRON, 23,37,41, 37,41,54);
    pair(BRONZE, 23,41,40, 37,43,54);
    pair(BASALT, 24,43,41, 36,63,54);
    pair(VANE, 25,43,40, 34,61,41);
    pair(IRON, 22,46,42, 24,60,51);
    pair(ICE, 36,43,42, 39,57,52);
    pair(SNOW, 36,57,42, 39,59,50);
    pair(ICE, 37,37,42, 39,43,49);
    pair(BRONZE, 21,63,40, 37,67,54);
    pair(ROCK, 20,67,40, 38,70,54);
    pair(ICE, 24,70,40, 36,74,53);
    pair(SNOW, 25,74,40, 36,76,52);
    block(RIME, -31,76,42, -25,78,50);
    block(ICE, 18,74,44, 24,78,51);
    block(SNOW, 19,78,44, 24,79,49);
    block(RIME, 11,72,44, 14,75,52);
    block(ICE, 11,75,44, 13,79,51);
    block(SNOW, 11,79,45, 13,80,51);
    block(SNOW, -30,78,43, -25,79,50);
    // The arch steps inward over a pocket of open sky.
    pair(ROCK, 17,56,43, 22,63,52);
    pair(VANE, 16,58,41, 22,63,43);
    pair(IRON, 14,63,40, 21,67,54);
    pair(ROCK, 10,67,40, 20,70,54);
    pair(ICE, 11,70,41, 24,72,53);
    pair(SNOW, 14,72,41, 24,74,52);
    pair(VANE, 12,63,40, 14,67,52);
    pair(COPPER, 10,65,40, 12,67,53);
    block(IRON, -10,66,41, 10,74,53);
    block(SHALE, -10,66,40, -5,74,41);
    block(SHALE, 5,66,40, 10,74,41);
    block(BRONZE, -5,66,40, 5,74,41);
    block(ROCK, -9,74,40, 9,77,53);
    block(SNOW, -8,77,41, 8,79,52);
    block(BRONZE, -8,60,40, 8,66,53);
    block(CREST, -8,60,53, 8,76,55);
    block(VANE, -9,61,37, 9,64,40);
    block(BRONZE, -6,59,37, 6,61,40);

    // The inset carved in the front of the keystone is crowned in snow.
    // Narrow ice teeth are frozen into the arch, each at a different height.
    block(IRON, -5,50,34, 5,64,37);
    pair(SHALE, 5,55,34, 8,64,37);
    pair(COPPER, 5,55,33, 8,62,34);
    block(BRONZE, -9,62,32, 9,64,34);
    block(AURORA, -2,59,32, 2,62,34);
    block(RIME, -4,57,32, 4,59,34);
    block(AURORA, -5,53,32, 5,57,34);
    block(RIME, -4,51,32, 4,53,34);
    block(AURORA, -2,49,32, 2,51,34);
    block(COPPER, -4,48,33, 4,49,37);
    pair(BRONZE, 4,50,33, 5,53,34);
    // A carved channel returns the melting ice into the spindle.
    block(ICE, -5,49,34, 5,50,37);
    pair(COPPER, 2,49,33, 5,50,34);
    block(IRON, -4,59,33, -2,62,34);
    block(IRON, 2,59,33, 4,62,34);
    block(RIME, -4,49,37, 4,59,40);
    for (int x : new int[]{-16,-12,-10,8,11,14}) {
      int low = 53 + Math.floorMod(x,4);
      int high = x==-16 || x==14 ? 58 : x==-10 || x==8 ? 64 : 63;
      // High parts behind the keystone belong to the rear wall.
      block(RIME, x,low,40, x+2,high,41);
      block(ICE, x,low-3,40, x+1,low,41);
    }
    for (int s : new int[]{-1,1}) {
      // Glacial gleam on the edges of the tall arch.
      int x = s*22;
      block(BLUE, x-2,32,35, x+2,48,40);
      block(ICE, x-2,48,36, x+2,56,40);
      block(SNOW, x-2,56,36, x+2,58,40);
      block(RIME, x-2,32,28, x+2,39,35);
      block(ICE, x-2,39,30, x+2,43,35);
      block(SNOW, x-2,43,30, x+2,44,35);

      // Projecting spouts. Each water sheet straightens as the pressure builds.
      int u = s*14;
      block(IRON, u-5,54,32, u+5,58,40);
      block(COPPER, u-6,53,30, u+6,56,32);
      block(RIME, u-5,56,30, u+5,58,32);
      block(ICE, u-4,58,31, u+4,60,40);
      block(SNOW, u-4,60,31, u+2,61,38);
      block(BRONZE, u-4,51,32, u+4,54,37);
      int w=3+Math.round(2*pulse);
      flow(u-w,32,28, u+w,53,32);
      flow(u-3,32,27, u+3,37,28);
      flow(u-2,37,27, u+2,45,28);
      for(int j=0; j<4; j++) {
        int x0 = u-2+j;
        float y = 33+(time*.6F+j*5)%17;
        glow("white_concrete",0xc4faff,x0,y,26,x0+1,y+2,27);
      }
      for(int j=0; j<5; j++) {
        float x0 = u-4+j*2;
        float y=32+(time*.23F+j*1.3F)%3;
        glow(ICE, 0xcafaff, x0,y,25, x0+1,y+1,26);
      }
    }
    block(RIME, -8,32,41, 8,34,54);
    block(ICE, -7,34,42, -1,36,52);
    block(SNOW, -7,36,43, -2,37,51);
    block(BRONZE, -6,47,34, 6,48,38);
    int key = 42 - Math.round(pulse*6);
    block(RIME, -3,key,35, 3,47,37);
    block(AURORA, -2,key-2,35, 2,key,37);
    glow("white_concrete",0xa7faff, -1,key-3,35, 1,key-2,37);
    if (active) {
      glow(AURORA, 0xd5ffff,-1,32,35,1,key-3,37);
      int length = Math.round(3*pulse);
      glow("white_concrete", 0xf6ffff, -1,54-length,31,1,57+length,32);
      glow(RIME, 0xbaffff, -4,55,31,-1,56,32);
      glow(RIME, 0xbaffff, 1,55,31,4,56,32);
    } else {
      float drop=32+6*(1-(time/26F)%1);
      glow("white_concrete",0xbafffa,-.5F,drop,35,.5F,drop+1,36);
    }

    // Ice has almost swallowed the lower arcade.
    block(ROCK, -24,16,12, 24,24,24);
    pair(VANE, 6,24,13, 24,28,24);
    pair(IRON, 9,28,16, 24,31,24);
    block(ICE, -24,31,16, -15,32,24);
    block(ICE, 19,31,18, 24,32,24);
    pair(IRON, 8,0,-4, 39,5,8);
    pair(BASALT, 8,5,-5, 37,10,8);
    pair(COPPER, 8,10,-6, 39,12,8);
    pair(ROCK, 8,12,-6, 38,16,8);
    pair(SHALE, 10,16,-5, 24,22,11);
    pair(IRON, 13,16,11, 22,21,12);
    pair(VANE, 26,0,-6, 36,10,-5);
    pair(COPPER, 24,0,-5, 39,5,-4);
    pair(ROCK, 9,1,-6, 13,9,-5);
    pair(BRONZE, 21,3,-6, 25,7,-5);
    pair(BLUE, 16,8,-6, 19,10,-5);
    pair(ICE, 16,5,-6, 18,8,-5);
    block(ICE, -25,12,-7, -14,18,-6);
    block(SNOW, -22,18,-7, -15,19,-6);
    pair(BLUE, 25,16,-4, 37,21,8);
    pair(ICE, 26,21,0, 36,26,9);
    pair(SNOW, 26,26,1, 35,28,9);
    block(BLUE, -23,22,0, -12,25,10);
    block(RIME, -30,21,-4, -26,29,0);
    block(ICE, -29,29,-4, -27,32,-1);
    block(SNOW, -26,21,-4, -25,23,-1);
    block(ICE, -25,22,-2, -20,26,0);
    block(ICE, -15,22,-4, -11,24,0);
    block(SNOW, -15,24,-4, -12,25,0);
    block(RIME, 26,21,-4, 34,23,0);
    block(SNOW, 31,23,-4, 33,24,0);
    block(RIME, -22,25,1, -16,30,9);
    block(SNOW, -22,30,1, -17,31,8);
    block(ICE, -16,25,3, -13,27,9);
    block(COPPER, 11,22,-4, 22,24,9);
    block(BASALT, 13,24,-3, 20,36,8);
    block(IRON, 11,32,-21, 21,36,-3);
    block(VANE, 10,36,-22, 22,40,8);
    block(COPPER, 13,33,-22, 19,36,-21);
    block(ICE, 14,40,-21, 19,44,-8);
    block(SNOW, 14,44,-20, 18,45,-9);

    // A double runnel fills the actual rune between the braces.
    block(ROCK, -8,19,8, 8,24,12);
    block(BRONZE, -6,24,8, 6,26,24);
    pair(COPPER, 5,26,8, 6,30,24);
    block(COPPER, -1,26,8, 1,29,24);
    block(IRON, -8,0,-5, 8,5,8);
    block(BASALT, -8,5,-6, 8,10,8);
    block(BRONZE, -8,10,-7, 8,11,8);
    pair(ICE, 5,11,-5, 8,15,5);
    block(VANE, -8,11,-7, 8,15,-5);
    block(ROCK, -8,11,5, 8,15,8);
    float surface = fill(11,0x5ce4e2);
    pair(COPPER, 1,active ? 28 : 26,8, 5,active ? 31 : 29,10);
    for (int x : new int[]{-3,3}) {
      flow(x-2,26,active ? 8 : 10, x+2,28,24);
      if (active) for (int i=0; i<8; i++) {
        float hi = 27-(27-surface)*i*i/64;
        float lo = i==7 ? surface : 27-(27-surface)*(i+1)*(i+1)/64;
        flow(x-1,lo,7-i, x+1,hi+1,8-i);
      }
    }
  }

  // Aurora Gorge. The source is high on the right. Follow the three falls
  // across the face of the glacier, down through an abandoned timber race.
  private void gorge() {
    block(BASALT, -24,0,12, 24,11,55);
    block(ROCK, -24,11,12, 24,16,55);
    block(BASALT, -24,16,40, 24,32,55);
    pair(IRON, 24,0,11, 34,12,55);
    pair(BASALT, 24,12,10, 35,21,55);
    pair(ROCK, 24,21,16, 36,28,55);
    pair(BLUE, 24,28,17, 34,31,55);
    pair(ICE, 24,31,19, 37,32,54);
    pair(ROCK, 34,1,8, 39,12,26);
    pair(IRON, 35,12,15, 39,18,25);
    pair(ICE, 36,18,18, 38,24,23);
    pair(SNOW, 36,24,19, 38,25,23);
    block(BASALT, -40,0,27, -34,12,52);
    block(ROCK, -39,12,28, -35,21,48);
    block(BLUE, -38,21,31, -36,29,48);
    block(SNOW, -38,29,40, -36,31,47);
    block(IRON, 34,0,29, 38,12,52);
    block(ROCK, 35,12,31, 39,21,52);
    block(RIME, 36,21,38, 40,31,50);
    block(ICE, 37,31,40, 40,35,49);
    block(SNOW, 38,35,41, 40,36,49);

    // A crooked ridge, cut through by veins of deep green ice.
    block(BLUE, 27,32,41, 37,57,54);
    block(RIME, 28,57,41, 37,67,54);
    block(AURORA, 28,32,40, 33,52,41);
    block(ICE, 29,67,42, 36,70,54);
    block(SNOW, 30,70,43, 36,72,53);
    block(BASALT, 21,32,40, 27,52,56);
    block(BLUE, 21,52,41, 27,68,55);
    block(AURORA, 21,52,40, 27,63,41);
    block(ICE, 22,68,42, 27,75,53);
    block(SNOW, 22,75,42, 27,76,52);
    block(IRON, 10,32,43, 21,48,55);
    block(BASALT, 10,48,47, 21,58,56);
    block(BLUE, 9,58,48, 21,75,55);
    block(RIME, 10,66,44, 13,78,48);
    block(ICE, 13,66,44, 21,77,48);
    block(ICE, 9,75,48, 21,78,54);
    block(SNOW, 10,78,45, 19,80,54);
    block(SNOW, 13,77,45, 20,78,48);
    block(RIME, 9,66,41, 10,75,48);
    block(SNOW, 9,75,41, 10,76,48);
    block(ROCK, -4,32,44, 10,54,55);
    block(BLUE, -4,54,44, 9,60,55);
    block(ICE, 1,60,45, 9,66,54);
    block(SNOW, 2,66,46, 9,68,54);
    block(SNOW, -4,60,46, 1,62,54);
    block(ICE, -11,32,44, -4,48,55);
    block(AURORA, -9,48,46, -4,54,54);
    block(SNOW, -9,54,46, -4,56,53);
    block(BLUE, -17,32,40, -11,46,55);
    block(RIME, -20,32,40, -17,52,53);
    block(ICE, -20,52,41, -17,55,53);
    block(RIME, -17,49,41, -13,66,49);
    block(ICE, -16,66,42, -13,69,49);
    block(SNOW, -16,69,42, -13,70,48);
    block(RIME, -17,45,37, -13,58,40);
    block(ICE, -16,58,37, -14,61,40);
    block(SNOW, -16,61,38, -14,62,40);
    block(SNOW, -19,55,42, -17,56,51);
    block(ICE, -17,46,40, -11,49,52);
    block(SNOW, -13,49,41, -11,51,52);

    // First fall. Cold light drips out of the fracture inside the ice.
    block(SHALE, 10,58,40, 21,62,47);
    block(BRONZE, 9,62,40, 21,63,48);
    block(AURORA, 18,63,40, 21,66,48);
    block(ICE, 9,63,40, 12,66,48);
    stream(0, 12,63,40, 18,66,48);
    stream(0, 12,54,36, 18,64,40);
    stream(0, 13,54,35, 17,60,36);
    block(RIME, 18,55,36, 21,63,40);
    block(ICE, 18,63,37, 21,64,40);
    block(BASALT, 21,32,35, 24,56,40);
    block(RIME, 21,56,35, 24,61,40);
    block(SNOW, 21,61,35, 24,63,40);
    block(RIME, 20,32,28, 24,45,35);
    block(AURORA, 21,45,30, 24,51,35);
    block(SNOW, 22,51,31, 24,53,34);
    block(ICE, 18,32,26, 23,36,28);

    // The middle race runs behind the second fall. Large icicles hang from
    // the abandoned girders and narrow to a single texel at their tips.
    block(BASALT, 5,32,39, 18,48,43);
    block(IRON, -4,48,35, 20,51,43);
    block(TIMBER, -4,51,35, 20,52,43);
    block(COPPER, 5,52,34, 20,54,35);
    block(SHALE, -4,52,35, -2,54,43);
    block(ICE, 18,52,35, 20,54,43);
    stream(1, -2,52,35, 18,54,43);
    stream(1, -2,42,31, 5,53,35);
    stream(1, -1,42,30, 4,49,31);
    block(ICE, -7,41,36, -4,53,44);
    block(SNOW, -7,53,37, -4,55,43);
    block(BLUE, -7,32,41, 5,41,44);
    block(AURORA, -4,41,39, 5,48,44);
    block(ROCK, 11,32,32, 19,38,39);
    block(ICE, 12,38,33, 18,40,39);
    block(SNOW, 13,40,34, 18,41,38);
    for (int x : new int[]{5,8,10,14,17}) {
      int low = x==5 ? 36 : x==10 ? 39 : x==14 ? 44 : 46;
      block(RIME, x,low,35, x+2,48,38);
      block(ICE, x,low-2,35, x+1,low,36);
    }
    block(ICE, 7,32,28, 11,35,39);
    block(SNOW, 7,35,29, 10,36,36);

    // The last fall splashes directly above the source blocks.
    block(IRON, -16,35,31, 5,39,40);
    block(TIMBER, -16,39,31, 5,40,40);
    block(BRONZE, -9,40,30, 5,42,31);
    block(ICE, -17,40,31, -15,42,40);
    stream(2, -15,40,31, 5,42,36);
    stream(2, -15,32,27, -9,41,31);
    stream(2, -14,32,26, -10,36,27);
    block(RIME, -8,32,27, -5,35,32);
    block(BLUE, -19,32,26, -16,40,32);
    block(ICE, -18,40,27, -16,43,31);
    block(SNOW, -18,43,28, -16,44,31);
    block(BASALT, -24,32,30, -20,42,40);
    block(PINE, -24,37,24, -21,42,27);
    block(SNOW, -24,42,24, -22,44,27);
    block(PINE, -24,40,27, -22,43,30);
    block(ICE, -24,42,31, -20,45,40);
    block(SNOW, -24,45,32, -20,47,39);

    // One wave carries a streak of foam along each plummet.
    for(int i = 0; i < 3; i++) {
      int x = 14-13*i;
      int z = i==0 ? 34 : i==1 ? 29 : 25;
      float speed = active ? .52F : .32F;
      float h = 54 - 11*i + (9-2*i) - (time*speed)%(9-2*i);
      glow("white_concrete", 0x9aeefa, x,h,z, x+1,h+1,z+1);
      for(int j=0; j<4; j++) {
        float y = 54 - 11*i + (time*.16F+j*.9F)%3;
        glow("white_concrete",0xbafaff,x+j*2-3,y,z-1,x+j*2-2,y+1,z);
      }
    }

    // Snow-heavy boughs encroach from the opposite bank. Keep a gap
    // between the trunk and the ice to show the sky right through.
    block(ROCK, -37,32,41, -22,38,53);
    block(ICE, -37,38,41, -22,41,53);
    block(SNOW, -36,41,42, -22,43,53);
    block(TIMBER, -32,43,44, -27,71,50);
    boughs(50,10);
    boughs(58,8);
    boughs(66,6);
    block(PINE, -36,48,41, -33,50,48);
    block(PINE, -40,48,42, -38,50,47);
    block(PINE, -30,46,40, -25,48,42);
    block(PINE, -28,47,42, -23,50,44);
    block(PINE, -22,50,40, -20,54,41);
    block(SNOW, -22,54,40, -20,55,41);
    block(PINE, -36,56,41, -32,58,51);
    block(PINE, -27,56,42, -24,58,50);
    block(PINE, -32,64,41, -26,66,44);
    block(PINE, -34,64,41, -32,66,49);
    block(PINE, -27,64,44, -24,66,53);
    block(PINE, -31,71,41, -29,73,43);
    block(SNOW, -31,73,41, -29,74,43);
    block(PINE, -32,71,43, -27,77,51);
    block(SNOW, -32,77,43, -26,79,51);
    block(AURORA, -24,32,27, -19,37,30);
    block(ICE, -24,37,28, -19,39,30);
    block(SNOW, -24,39,28, -19,40,30);

    // At the near end, an old wooden flume brings water to a copper kettle.
    pair(TIMBER, 8,0,-5, 35,6,8);
    pair(ROCK, 8,6,-4, 36,10,8);
    pair(WOOD, 8,10,-6, 37,13,8);
    pair(BRONZE, 11,0,-6, 15,6,-5);
    pair(BASALT, 28,0,-6, 35,6,-5);
    pair(COPPER, 10,6,-5, 16,10,-4);
    pair(WOOD, 30,13,-5, 39,15,7);
    pair(ICE, 32,15,-3, 38,19,8);
    pair(SNOW, 32,19,-2, 38,20,7);

    block(BASALT, -24,16,13, 24,23,24);
    block(TIMBER, -24,23,13, 24,26,24);
    pair(BLUE, 5,26,16, 24,29,24);
    pair(ICE, 7,29,17, 23,31,24);
    block(SNOW, -15,31,18, -7,32,24);
    pair(ROCK, 9,13,-1, 24,18,12);
    pair(TIMBER, 12,18,1, 23,24,12);
    pair(COPPER, 14,18,0, 21,21,1);
    block(IRON, 25,13,-2, 30,19,9);
    block(ICE, 25,19,-2, 28,24,9);
    block(SNOW, 26,24,-1, 28,26,8);
    block(IRON, 13,24,1, 20,35,8);
    block(TIMBER, 12,32,-21, 21,36,1);
    block(ICE, 11,32,-16, 12,36,-10);
    block(RIME, 20,27,2, 22,32,6);
    block(ICE, 20,32,2, 21,35,6);
    block(ICE, 11,27,1, 13,33,7);
    block(SNOW, 11,33,1, 13,34,7);
    block(BRONZE, 12,33,-22, 21,37,-21);
    block(IRON, 11,36,-21, 22,38,6);
    block(SNOW, 11,38,-20, 21,40,-10);

    // A low branch nearly hides a warm amber lamp on the near bank.
    block(TIMBER, -23,24,2, -12,26,12);
    block(SNOW, -21,24,1, -14,25,2);
    block(RIME, -22,13,-4, -19,21,-1);
    block(ICE, -21,21,-4, -19,23,0);
    block(SNOW, -21,23,-4, -19,24,0);
    block(ICE, -13,13,-3, -10,16,-1);
    block(SNOW, -13,16,-3, -11,17,-1);
    block(ICE, 23,13,-5, 28,17,-2);
    block(SNOW, 24,17,-5, 27,19,-2);
    block(PINE, 26,19,-5, 33,22,-2);
    block(PINE, 29,21,-2, 33,24,2);
    block(SNOW, 27,22,-4, 31,23,-2);
    block(SNOW, 29,24,-2, 33,25,1);
    block(IRON, -21,26,2, -14,27,9);
    glow("workshop/spring3_paper",active ? 0xffedad : 0xffb85a,-20,27,3,-15,31,8);
    block(IRON, -21,31,2, -14,32,9);
    block(PINE, -34,20,2, -24,24,10);
    block(PINE, -32,24,2, -26,27,10);
    block(SNOW, -31,27,3, -27,29,9);
    block(PINE, -35,20,-3, -32,23,2);
    block(SNOW, -35,23,-3, -32,24,0);
    block(PINE, -34,19,7, -31,20,10);
    block(PINE, -32,24,0, -28,26,2);
    block(ICE, -32,19,0, -30,20,2);
    block(BASALT, -30,13,0, -25,20,10);
    block(TIMBER, -6,16,8, 6,26,13);
    block(COPPER, -5,26,8, 5,27,24);
    pair(TIMBER, 3,27,8, 5,30,24);
    flow(-3,27,active ? 8 : 10, 3,29,24);
    block(BRONZE,-3,active ? 29 : 27,8,3,active ? 32 : 30,10);
    block(IRON,-8,0,-5,8,5,12);
    block(COPPER,-8,5,-6,8,9,12);
    block(BRONZE,-8,9,-7,8,12,12);
    block(IRON,-8,12,-7,8,15,-5);
    pair(COPPER,5,12,-5,8,15,6);
    block(COPPER,-5,12,5,5,15,11);
    block(BRONZE,-6,12,11,6,16,12);
    glow(AURORA,0xceffff,-3,6,-7,3,9,-6);
    pour(28,fill(12,0x72ffe6));
  }

  private void stream(int step, int x, int y, int z, int X, int Y, int Z) {
    float t = mesh.progress() - step*.17F;
    mesh.material(FLOW);
    if (active && t>.03F && t<.5F) mesh.glow(0x84ffef, x,y,z, X,Y,Z);
    else mesh.box(0x43bce2, x,y,z, X,Y,Z);
  }

  private void boughs(int y, int radius) {
    int left = -30-radius, right = -30+radius;
    block(PINE, left,y,41, -32,y+4,53);
    block(PINE, -27,y,41, right,y+4,53);
    block(PINE, -32,y,41, -27,y+4,44);
    block(PINE, -32,y,50, -27,y+4,53);
    block(PINE, left+2,y-2,40, right-2,y+3,41);
    block(SNOW, left+1,y+4,41, -32,y+6,52);
    block(SNOW, -27,y+4,42, right,y+6,51);
    block(SNOW, -32,y+4,41, -27,y+5,44);
  }
}
