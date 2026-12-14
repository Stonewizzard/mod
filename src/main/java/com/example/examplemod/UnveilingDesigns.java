package com.example.examplemod;

/** Three ways to read an inscription. The controller is the plinth at the origin.
 * Keep the real selector on the left and the pull beneath the right-hand cantilever. */
final class UnveilingDesigns {
  private static final String BLACK = "polished_blackstone";
  private static final String GOLD = "gold_block";
  private static final String LAPIS = "lapis_block";
  private static final String SAND = "cut_sandstone";
  private static final String COPPER = "copper_block";
  private static final String GREEN = "oxidized_copper";
  private static final String JADE = "dark_prismarine";
  private static final String SLATE = "polished_deepslate";
  private static final String WOOD = "stripped_dark_oak_log";
  private static final String MOSS = "moss_block";
  private static final String VEIN = "workshop/reader_leaf";
  private static final String ROSE = "workshop/reader_petal";
  private static final String ROYAL = "workshop/reader_royal";
  private static final String BRASS = "workshop/reader_brass";

  private final WorkshopGeometry m;
  private final float time, progress;
  private final boolean working, lock;
  private final int accent;

  static void build(WorkshopGeometry m,float time,boolean active) {
    var reader = new UnveilingDesigns(m,time,active);
    switch (m.design()) {
      case 0 -> reader.tomb();
      case 1 -> reader.observatory();
      case 2 -> reader.lily();
    }
  }

  private UnveilingDesigns(WorkshopGeometry m,float time,boolean active) {
    this.m = m;
    this.time = time;
    this.progress = m.progress();
    this.working = active;
    this.lock = m.choice() >= 8;
    this.accent = lock ? 0xffb943 : 0x69f8d5;
  }

  private void box(String texture,float x,float y,float z,float X,float Y,float Z) {
    m.material(texture);
    m.box(0xffffff,x,y,z,X,Y,Z);
  }

  private void light(int color,float x,float y,float z,float X,float Y,float Z) {
    m.material("metal");
    m.glow(color,x,y,z,X,Y,Z);
  }

  private void pair(String texture,float x,float y,float z,float X,float Y,float Z) {
    box(texture,x,y,z,X,Y,Z);
    box(texture,-X,y,z,-x,Y,Z);
  }

  private float stroke(float start, float end) {
    float f = Math.clamp((progress-start)/(end-start),0F,1F);
    return f*f*(3-2*f);
  }

  // Tomb of Seals. A split funerary mask slides into the jambs to expose an ankh.
  // Selecting a permanent lock starts with the chamber open and seals it instead.
  private void tomb() {
    // Carved steps and two low incense bowls flanking the scarab altar.
    pair("sandstone",8,0,-6,39,3,7);
    pair(SAND,8,3,-5,37,6,7);
    pair("chiseled_sandstone",8,6,-5,24,13,7);
    pair(LAPIS,8,13,-6,24,15,8);
    pair(GOLD,8,15,-5,24,16,8);
    for (int x : new int[]{-31,31}) {
      box(BLACK,x-4,6,-3,x+4,8,5);
      box(BRASS,x-5,8,-4,x+5,10,6);
      box(BLACK,x-4,10,-3,x+4,11,5);
      light(0xff7627,x-3,11,-2,x+3,12,4);
      int flame = (int)(time/3 + x + 31) % 3;
      light(0xffcc52,x-2,12,-1,x+1,14+flame,2);
      light(0xff9531,x+1,12,1,x+2,15-flame,3);
    }
    box(LAPIS,-8,0,-6,8,12,8);
    box("workshop/reader_scarab",-8,0,-8,8,14,-6);
    box(BRASS,-8,12,-6,8,14,8);
    box(JADE,-8,14,-8,8,15,8);
    // A continuous niche remains behind the moving doors, including the dial back.
    box(SAND,-23,0,8,23,16,23);
    box("chiseled_sandstone",-23,16,15,23,35,23);
    box(JADE,-19,35,15,19,52,23);
    box(BLACK,-14,52,15,14,57,23);
    box(SAND,-9,57,15,9,61,22);
    box(LAPIS,-14,19,14,14,51,15);
    box(BLACK,-9,20,13,9,49,14);
    box(LAPIS,-22,18,8,-11,30,9);
    box(SAND,-22,30,8,-18,34,9);
    box(SAND,12,16,-2,21,32,8);
    box(ROYAL,13,17,-3,20,31,-2);
    box(SAND,16,18,8,21,31,9);
    box(GOLD,-21,16,8,21,18,15);

    // A winged solar crown sits above the opening, forward of both panels.
    box(ROYAL,-13,55,9,13,59,15);
    box(BRASS,-7,54,4,7,60,9);
    box(GOLD,-4,52,2,4,62,4);
    box("red_terracotta",-3,54,1,3,60,2);
    light(0xff9248,-2,55,0,2,59,1);
    pair(LAPIS,10,32,1,23,36,8);
    pair(BRASS,11,36,2,23,38,8);
    for (int i=0;i<3;i++) {
      int x=13+3*i;
      pair(LAPIS,x,38,3,x+3,40+3*i,8);
      pair(GOLD,x,40+3*i,4,x+3,41+3*i,7);
    }
    box(LAPIS,14,32,-13,18,35,1);
    box(BRASS,12,32,-21,20,37,-13);
    box(ROYAL,13,33,-22,19,36,-21);
    box(GOLD,15,34,-23,17,36,-22);

    float opening = working ? stroke(.04F,.37F)-stroke(.72F,.98F) : 0;
    if (lock) opening = 1-opening;
    float d = Math.round(56*opening)/8F;
    // The striped nemes, kohl, eyelids and beard all part at the same vertical seam.
    box(BRASS,-16,54,11,16,55,15);
    pair(BRASS,d,18,11,d+12,30,12);
    pair(LAPIS,d,30,11,d+15,38,12);
    pair("yellow_terracotta",d,38,11,d+15,54,12);
    pair(ROYAL,d+8,38,9,d+15,54,11);
    pair(GOLD,d,38,10,d+8,52,11);
    pair(GOLD,d,36,10,d+6,38,11);
    pair(BRASS,d,35,10,d+4,36,11);
    pair(BRASS,d,52,10,d+8,54,11);
    pair(BLACK,d+2,47,9,d+6,48,10);
    pair(BLACK,d+6,48,9,d+8,49,10);
    pair(BLACK,d+1,44,9,d+7,46,10);
    pair(BLACK,d+6,43,9,d+8,44,10);
    for (int side : new int[]{-1,1}) {
      float x = side*(d+4);
      light(working ? accent : 0x65c8d2,x-1,44,8,x+1,46,9);
    }
    pair(BRASS,d,41,8,d+1,46,10);
    pair("brown_terracotta",d,39,9,d+3,40,10);
    pair(ROYAL,d,30,9,d+2,35,11);
    pair(BRASS,d,29,9,d+2,30,11);
    // Crossed ceremonial staves across the chest.
    for (int i=0;i<4;i++) {
      int x=2*i;
      pair(GOLD,d+x,23+2*i,10,d+x+2,27+2*i,11);
    }
    pair(BLACK,d+8,29,10,d+10,34,11);
    pair(GOLD,d+7,33,9,d+11,35,10);
    pair(LAPIS,d+2,19,10,d+11,21,11);
    pair(GOLD,d+3,19,9,d+5,21,10);
    pair(GOLD,d+8,19,9,d+10,21,10);

    int ink = working ? accent : 0xffdf7b;
    light(ink,-3,44,12,3,46,13);
    light(ink,-4,39,12,-2,44,13);
    light(ink,2,39,12,4,44,13);
    light(ink,-2,38,12,2,40,13);
    light(ink,-6,35,12,6,37,13);
    light(ink,-1,26,12,1,35,13);
    light(ink,-1,37,12,1,38,13);
    if (working && progress>.35F && progress<.75F) {
      float cast = stroke(.35F,.75F);
      if (lock) cast = 1-cast;
      float y=27-8*cast, z=9-8*cast;
      light(0xffefbd,-1,y,z,1,y+2,z+1);
      light(accent,-3,y+1,z,-1,y+2,z+1);
      light(accent,1,y+1,z,3,y+2,z+1);
    }
  }

  // Starcut Observatory. The slanted spyglass feeds a descending prism.
  // The eight facets above the selector follow the chosen modifier index.
  private void observatory() {
    String iron = "iron_block", stone = "tuff_bricks", crystal = "amethyst_block";
    String rim = "weathered_cut_copper";
    // The side rails cantilever from the back legs, leaving the floor open.
    box(SLATE,-22,0,11,-11,18,23);
    box(stone,11,0,10,22,20,23);
    box(WOOD,-19,7,13,17,12,21);
    box(COPPER,-9,8,10,10,11,13);
    pair(SLATE,9,0,-3,16,8,8);
    pair(BLACK,24,0,-4,34,3,7);
    pair(WOOD,25,3,-2,32,8,6);
    pair(SLATE,8,8,-4,37,12,8);
    pair(COPPER,8,9,-5,37,11,-4);
    box(GREEN,-23,12,-5,-10,16,8);
    box(JADE,-22,16,8,-10,32,11);
    box(rim,10,12,-3,22,17,8);
    box(iron,12,17,-2,20,21,8);

    // Quartz calibration combs. A light traverses the selected band when the glass lowers.
    int chosen = m.choice() & 7;
    for (int i=0; i<8; i++) {
      int x = i < 4 ? -37+3*i : 26+3*(i-4);
      int height = i < 4 ? 13+i : 16-(i-4);
      box(crystal,x,12,-2,x+2,height,6);
      if (chosen == i) light(accent,x,height-1,-3,x+2,height,-2);
    }
    // The optical socket is held in a pair of copper jaws.
    box(BLACK,-7,0,-5,7,4,7);
    box(BRASS,-6,4,-5,6,10,6);
    box("workshop/reader_diamond",-6,2,-6,6,12,-5);
    box(SLATE,-8,10,-5,8,13,7);
    box(crystal,-5,13,-5,5,15,5);
    pair(GREEN,5,13,-6,8,15,6);
    pair(COPPER,6,9,-7,8,13,-5);
    pair(iron,10,5,-4,14,8,-3);
    box(GREEN,9,13,-6,23,14,-3);
    box(BLACK,13,9,-6,20,11,-5);
    box(COPPER,15,9,-7,18,11,-6);

    // Exposed cradle for the inclined scope. Copper cladding breaks at each joint.
    box(WOOD,-21,18,11,-14,42,20);
    box(GREEN,-23,32,-2,-10,38,10);
    box(BRASS,-22,33,-3,-11,37,-2);
    box(COPPER,-20,35,10,-12,45,22);
    box(BLACK,-21,45,12,-13,49,20);
    box(iron,-19,38,-1,-16,45,10);
    box(iron,-14,38,1,-11,44,10);
    box(BRASS,-21,41,-2,-15,45,-1);
    box(JADE,-21,49,12,-13,54,21);
    // Hinged receiver at the focus. Stepped shoulders read as a diagonal barrel.
    box(BLACK,-23,57,12,-16,63,21);
    box(BRASS,-24,55,10,-13,58,23);
    box(COPPER,-17,51,11,-9,55,22);
    box(JADE,-13,47,12,-6,51,21);
    box(COPPER,-10,44,11,-3,47,22);
    box(BRASS,-9,42,9,6,44,23);
    box(JADE,-3,44,13,4,47,21);
    box(GREEN,-13,49,9,-7,54,12);
    // A stepped brass sight carries the star chart. The narrow opening separates
    // the telescope from the crystal, even at floor level.
    box("workshop/reader_sky",-8,49,5,6,61,6);
    box(BLACK,-8,49,6,6,61,9);
    box(BRASS,-6,61,5,4,63,9);
    box(GREEN,-3,63,5,1,64,9);
    box(BRASS,-8,48,5,6,49,9);
    box(COPPER,-6,49,9,-3,53,12);
    box(iron,-2,46,8,1,48,13);
    box(BLACK,-3,44,8,2,46,13);
    box(BRASS,-8,50,4,-6,53,5);
    box(BRASS,4,58,4,6,61,5);
    light(0xfdc276,-5,48,4,3,49,5);
    box(BRASS,-22,47,11,-14,48,19);
    box(BLACK,-20,50,10,-14,54,11);
    for (int x=-20;x<=-16;x+=2) box(GOLD,x,51,9,x+1,53,10);
    // A single hand-cut crystal supplies the illumination from the right.
    box(BLACK,10,21,1,21,34,15);
    box(GREEN,11,22,0,20,32,1);
    box("budding_amethyst",14,23,-1,18,32,0);
    box(COPPER,12,27,-2,20,29,-1);
    box(BRASS,10,34,2,22,38,17);
    box("calcite",11,38,10,22,44,20);
    box(crystal,12,44,11,20,53,19);
    box("purple_wool",13,53,12,19,57,18);
    box(crystal,15,57,14,17,60,16);
    box("magenta_wool",13,45,10,15,52,11);
    light(0xffbaf9,14,49,9,15,52,10);
    box(crystal,8,38,4,12,46,10);
    box("purple_wool",9,46,5,11,48,8);
    box(BLACK,10,38,11,11,42,18);
    box(COPPER,6,42,10,10,44,19);
    box(BLACK,13,32,-17,19,35,1);
    box(COPPER,14,35,-18,18,37,2);
    box(GREEN,12,32,-20,20,36,-17);
    box(BRASS,13,33,-21,19,35,-20);
    for (int i=0; i<4; i++) box(COPPER,12,33,-15+4*i,13,35,-13+4*i);
    box(crystal,15,34,-22,17,37,-21);
    box(GREEN,13,37,-17,19,39,-14);
    box(iron,14,39,-16,18,40,-15);

    // The rack drops six pixels to focus a reflected ray through the workpiece.
    float down = working ? 6*(stroke(.07F,.43F)-stroke(.70F,.93F)) : 0;
    float base = 26-down;
    if (down>0) box(iron,-6,base+16,13,-3,42,17);
    if (down>0) box(iron,3,base+16,13,6,42,17);
    box(GREEN,-8,base,10,8,base+16,19);
    box("workshop/reader_lens",-8,base,9,8,base+16,10);
    pair(BRASS,8,base+4,10,10,base+12,16);
    box(BLACK,-5,base-2,11,5,base,17);
    box(crystal,-3,base-3,12,3,base-2,16);
    pair(BLACK,5,base+5,8,6,base+10,9);
    pair(COPPER,6,base+6,8,8,base+9,9);
    if (working && progress>.33F && progress<.8F) {
      float travel = stroke(.33F,.8F);
      if (lock) travel = 1-travel;
      int scan = Math.round(9*travel);
      for (int i=0;i<10;i++) {
        int x = i-5, h = i==scan ? 2 : 1;
        int color = i==scan ? 0xfff5de : i<scan ? accent : 0xad73ef;
        light(color,x,base+7,8,x+1,base+7+h,9);
      }
      for(int i=0;i<8;i++) {
        int y=17+i;
        light(i+1<scan ? accent : 0xaa75fa,-1,y,i,1,y+2,i+1);
      }
    }
  }

  // Lantern Lily. A root grows through the steps and curls over the real pull.
  // Its two pairs of petals part in succession to release pollen onto the relic.
  private void lily() {
    String bark = "stripped_mangrove_log", ruin = "mossy_stone_bricks";
    String shade = "green_terracotta", stem = "lime_terracotta";
    String blush = "pink_wool", tip = "calcite";

    // Scattered foundation stones leave gaps where the two roots reach the soil.
    box(ruin,-22,0,8,21,9,21);
    box("cracked_stone_bricks",-24,0,-6,-9,12,8);
    box("mossy_cobblestone",-39,0,-3,-24,6,6);
    box(MOSS,-38,6,-4,-24,8,7);
    box(MOSS,-23,12,-5,-10,16,8);
    box(ruin,8,0,-4,28,6,7);
    box("mossy_cobblestone",28,0,-6,38,4,6);
    box(MOSS,28,4,-4,38,6,5);
    box(MOSS,10,6,-5,27,8,8);
    box(bark,-20,3,-7,-16,10,-6);
    box(VEIN,-23,9,-7,-20,15,-5);
    box(VEIN,-19,7,-8,-16,10,-7);
    box(VEIN,22,5,-6,25,9,-5);
    box(VEIN,25,2,-6,27,6,-5);
    box(bark,-16,9,10,7,15,20);
    box(bark,-19,15,8,-12,21,17);
    box(shade,-18,21,8,-12,32,10);

    // The seed socket is borne by roots, with a split rim of flower petals.
    box(bark,-8,0,-5,8,6,7);
    box(shade,-7,6,-6,7,11,7);
    box("workshop/reader_seed",-6,1,-7,6,11,-6);
    box(VEIN,-8,11,-7,8,13,8);
    box("yellow_wool",-5,13,-4,5,15,5);
    pair(ROSE,5,13,-5,8,15,6);
    pair(ROSE,1,13,-6,5,15,-4);
    pair(tip,4,13,-7,7,15,-6);
    // A few smaller blooms show which way the pollen moves.
    sprout(-31,8,1);
    sprout(32,6,0);

    // A single hooked flower stalk, distinct from the vine holding the bell pull.
    box(JADE,-8,15,14,3,21,20);
    box(VEIN,-11,21,14,-2,29,20);
    box(shade,-9,29,15,0,34,21);
    box(stem,-6,21,13,-4,29,14);
    box(VEIN,-4,34,17,4,42,22);
    box(shade,-5,42,18,5,50,22);
    // Left leaf curls over the dial and down to the first root.
    box(shade,-15,24,14,-11,31,19);
    box(VEIN,-19,31,13,-10,35,19);
    box(VEIN,-21,32,2,-13,36,10);
    box(VEIN,-20,34,10,-17,36,14);
    box(VEIN,-23,36,0,-16,40,10);
    box(stem,-22,40,1,-19,43,6);
    box(shade,-17,33,0,-13,35,2);
    // Right branch carries a hanging bud. The gold chain grows from its calyx.
    box(bark,13,8,-2,21,17,8);
    box(VEIN,14,17,1,21,25,9);
    box(shade,16,25,3,22,36,10);
    box(stem,16,19,0,19,25,1);
    box(VEIN,11,22,12,20,27,17);
    box(VEIN,17,22,9,20,26,12);
    box(VEIN,7,27,12,14,31,18);
    box(shade,1,28,14,9,33,20);
    box(VEIN,13,32,-5,18,37,3);
    box(shade,14,34,-15,17,38,-5);
    box(stem,15,37,-12,16,39,-6);
    box(VEIN,13,35,-18,19,39,-15);
    box(ROSE,12,32,-20,20,35,-13);
    box(blush,14,32,-21,18,35,-20);
    light(0xffcb68,15,33,-22,17,35,-21);

    float bloom = working ? stroke(.04F,.4F)-stroke(.7F,.97F) : 0;
    if (lock) bloom = 1-bloom;
    float spread = Math.round(32*bloom)/8F;
    // Upright petal. Pale tips are separated by notches of sky.
    box(ROSE,-6,49,11,6,59,18);
    box(blush,-4,59,12,4,62,17);
    box(tip,-2,62,13,2,64,16);
    box(blush,-3,52,10,3,59,11);
    box(blush,-1,53,6,1,57,10);
    box(ROSE,-3,49,10,3,52,11);
    // Outer pair parts first. Their roots stay in the calyx.
    pair(ROSE,6,49,14,11+spread,55,18);
    pair(ROSE,8+spread,55,14,14+spread,58,18);
    pair(blush,10+spread,58,14,15+spread,60,18);
    pair(tip,13+spread,60,15,15+spread,61,17);
    pair("pink_terracotta",6,50,13,9+spread,53,14);
    // Broad whiskered side petals extend further than the upper diagonal pair.
    pair(ROSE,7,42,12,15+spread,50,14);
    pair(blush,15+spread,43,12,18+spread,49,14);
    pair(tip,18+spread,45,12,20+spread,48,14);
    pair(blush,9,46,11,14+spread,48,12);
    pair("pink_terracotta",7,42,11,12,44,12);
    // The lower two petals bow as pollen falls.
    pair(ROSE,4,36-spread,10,11,41,12);
    pair(blush,11,34-spread,10,15,40-spread,12);
    pair(tip,12,32-spread,10,14,34-spread,12);
    box(ROSE,-4,34-spread,11,4,40,13);
    box(blush,-3,31-spread,11,3,34-spread,13);
    box(tip,-2,30-spread,11,2,31-spread,13);
    // Pollen forms a luminous seed with six anthers, facing the workpiece.
    box("red_wool",-7,40,12,7,49,18);
    box("orange_wool",-6,41,10,6,49,12);
    box(GOLD,-4,41,9,4,49,10);
    light(working ? accent : 0xffd155,-3,42,8,3,48,9);
    light(0xffefa4,-1,48,8,1,51,9);
    light(0xffefa4,-1,39,8,1,42,9);
    for(int s : new int[]{-1,1}) {
      float x=s*(4+spread/4);
      light(0xfff0a2,x-1,47,8,x+1,49,9);
      light(0xffef98,x-1,41,8,x+1,43,9);
    }
    if (working) {
      for(int i=0;i<6;i++) {
        float t=(progress-.2F-.055F*i)*2;
        if(t>0 && t<1) {
          if (lock) t=1-t;
          float x=4*(float)Math.sin(t*4+i*1.7F)*(1-t);
          float y=38-20*t, z=8-8*strokeAt(t);
          light(i%2==0 ? accent : 0xfff6bd,x-1,y,z,x+1,y+1,z+1);
        }
      }
    }
  }

  // Keep motes behind the gap above the tray until they reach the open air cell.
  private static float strokeAt(float t) {
    return Math.max(0,2*t-1);
  }

  private void sprout(int x,int y,int z) {
    box(VEIN,x-4,y,z-2,x+5,y+2,z+3);
    box(ROSE,x-3,y+2,z-2,x+3,y+4,z+3);
    pairBud(x,y,z,-4);
    pairBud(x,y,z,2);
    light(0xffeda1,x-1,y+4,z-1,x+1,y+6,z+1);
  }

  private void pairBud(int x,int y,int z,int d) {
    box("pink_wool",x+d,y+4,z-1,x+d+2,y+5,z+2);
  }
}
