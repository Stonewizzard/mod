package com.example.examplemod;

/**
 * Three ways of moving the strength of a sacrificed component into another.
 * Dimensions are in texels, measured from the foot of the receiving rune.
 * The donor, selector and pull still occupy their own individual frame cells.
 */
final class TransferDesigns {
  private static final String ROCK = "polished_blackstone", BRICK = "polished_blackstone_bricks",
      STEEL = "netherite_block", COPPER = "copper_block", GOLD = "gold_block",
      BRONZE = "workshop/forge_bronze_scale", HEAT = "lava_flow", COAL = "lava_still",
      SAND = "cut_sandstone", CARVED = "workshop/forge_reed", BLUE = "lapis_block",
      TEAL = "dark_prismarine", PEARL = "quartz_block_top", INK = "black_terracotta",
      BARK = "dark_oak_log", GILL = "mushroom_stem", RED = "red_mushroom_block",
      SPORE = "workshop/forge_mycelium", MOSS = "moss_block";
  private final WorkshopGeometry m;
  private final boolean active, annul;
  private final float t, clock;
  private final int mark;

  static void build(WorkshopGeometry m, float time, boolean active) {
    var forge = new TransferDesigns(m, time, active);
    switch (m.design()) {
      case 0 -> forge.smith();
      case 1 -> forge.balance();
      case 2 -> forge.colony();
    }
  }

  private TransferDesigns(WorkshopGeometry m, float time, boolean active) {
    this.m = m;
    this.active = active;
    this.annul = m.choice() == 16;
    this.t = active ? m.progress() : 0;
    this.clock = time;
    this.mark = annul ? 0xff3829 : m.choice() >= 8 ? 0xffd458 : 0x79ffe0;
  }

  private void part(String material, float x, float y, float z, float X, float Y, float Z) {
    m.material(material);
    m.box(0xffffff, x,y,z, X,Y,Z);
  }

  private void lit(String material, int rgb, float x, float y, float z, float X, float Y, float Z) {
    m.material(material);
    m.glow(rgb, x,y,z, X,Y,Z);
  }

  private void glow(int rgb, float x, float y, float z, float X, float Y, float Z) {
    lit("white_concrete", rgb, x,y,z, X,Y,Z);
  }

  private static float sin(float radians) { return (float)Math.sin(radians); }
  private float pulse() { return Math.max(0, sin(t*3.1415927F)); }

  // Symmetry about the middle of the whole build, one block left of the rune.
  private void pair(String material, int x, int y, int z, int X, int Y, int Z) {
    part(material, -16+x,y,z, -16+X,Y,Z);
    part(material, -16-X,y,z, -16-x,Y,Z);
  }

  // Eight positions around a recessed square. The center goes red for annulment.
  private void index(float front) {
    int i = m.choice()%8;
    int x = annul ? 16 : i < 3 ? 13+3*i : i <= 4 ? 19 : i == 5 ? 16 : 13;
    int y = annul ? 24 : i < 3 ? 27 : i == 3 || i == 7 ? 24 : 21;
    for (int row = 21; row <= 27; row += 3)
      for (int column = 13; column <= 19; column += 3) {
        boolean lit = x == column && y == row;
        if (lit) glow(mark, x-1,y-1,front-1, x+1,y+1,front);
        else if (row != 24 || column != 16)
          part(m.design()==2 ? GILL : m.design()==1 ? SAND : COPPER,
              column-1,row-1,front-1, column+1,row+1,front);
      }
  }

  // The Last Forgemaster. An enormous bronze smith leans over two open
  // hands. Molten ore pours through the parted moustache into a fire trench.
  private void smith() {
    part(BRICK, -43,0,8, 11,9,36);
    part(ROCK, -44,9,10, 12,15,34);
    pair(BRONZE,24,15,24, 32,26,33);
    part(STEEL, -40,15,11, 8,26,36);
    part(BRICK, -36,26,10, 4,54,34);
    part(ROCK, -31,54,12, 0,64,31);
    // Pauldrons project well beyond the beard and support the helmet wings.
    for (int x : new int[]{-56, 24}) {
      part(BRICK, x-13,0,8, x+13,8,24);
      part(ROCK, x-12,8,10, x+12,25,22);
      part(BRONZE, x-14,25,9, x+14,31,23);
      part(STEEL, x-12,31,10, x+12,38,22);
      part(COPPER, x-13,38,9, x+13,41,23);
      part(BRONZE, x-10,41,11, x+10,46,21);
      part(GOLD, x-7,46,12, x+7,48,20);
      part(ROCK, x-6,48,11, x+6,57,21);
      part(COPPER, x-4,57,13, x+4,62,19);
      for (int i=-1; i<=1; i++)
        lit(HEAT,0xffffff, x+i*6-1,32,9, x+i*6+1,37,10);
    }
    // A squared helm with a split brow, beaten bands and a stepped crest.
    part(STEEL, -36,54,0, 4,64,12);
    part(BRONZE, -38,57,-3, 6,64,0);
    part(BRONZE, -36,64,8, 4,69,24);
    part(COPPER, -30,69,9, -2,72,23);
    part(STEEL, -23,72,10, -9,76,22);
    part(GOLD, -19,76,12, -13,80,20);
    part(COPPER, -19,57,-5, -13,64,-3);
    part(GOLD, -17,59,-6, -15,63,-5);
    for (int x : new int[]{-34,-26,-8,0})
      part(GOLD, x,60,-4, x+2,62,-3);
    pair(STEEL,20,48,3, 32,59,10);
    pair(BRONZE,22,49,10, 34,60,21);
    pair(COPPER,27,60,11, 36,64,20);
    pair(GOLD,32,53,9, 34,56,10);
    part(ROCK, -36,39,0, 4,54,10);
    pair(BRONZE,5,43,-4, 20,48,0);
    pair(STEEL,5,48,-2, 20,53,0);
    pair(COPPER,5,53,-5, 13,56,0);
    pair(COPPER,13,54,-5, 20,57,0);
    for (int x : new int[]{-29,-3}) {
      lit(HEAT,0xffffff, x-5,49,-3, x+5,52,-2);
      glow(active ? 0xfffbd7 : 0xffbb36, x-1,49,-4, x+1,52,-3);
    }
    part(COPPER, -21,41,-6, -11,54,0);
    part(BRONZE, -22,39,-8, -10,43,-6);
    // Side braids wrap behind the donor and selector. The actual lava
    // surface runs in front of the chin down to the blackstone lip.
    pair(BRONZE,6,39,-6, 22,43,0);
    pair(COPPER,16,36,-5, 23,39,0);
    pair(STEEL,20,39,0, 28,48,3);
    pair(BRONZE,20,21,8, 26,38,10);
    pair(GOLD,20,19,8, 26,21,10);
    pair(ROCK,9,32,0, 16,39,8);
    part(ROCK, -32,20,0, -25,32,8);
    pair(COPPER,9,32,-2, 15,39,0);
    part(BRONZE, -29,22,-3, -25,32,0);
    part(ROCK, -25,18,0, -8,39,10);
    lit(HEAT,0xffffff, -24,16,-3, -10,39,0);
    part(STEEL, -19,32,-4, -15,39,-3);
    part(BRONZE, -18,26,-4, -16,32,-3);
    part(GOLD, -19,24,-4, -15,26,-3);
    part(BRONZE, -26,18,-5, -23,34,-3);
    part(BRONZE, -11,18,-5, -8,34,-3);
    for (int y : new int[]{20,28}) {
      part(GOLD, -26,y,-6, -23,y+2,-5);
      part(GOLD, -11,y,-6, -8,y+2,-5);
    }
    part(BRICK, -38,0,-6, -8,10,8);
    part(ROCK, -38,10,5, -8,18,8);
    part(BRONZE, -38,10,-7, -8,15,-4);
    lit(COAL,0xffffff, -38,10,-4, -8,16,5);
    // Left gauntlet. The intake sits in the palm, with the fingers curving
    // under its outer edge. The right hand cups the receiving rune lower down.
    part(ROCK, -68,0,-4, -38,9,8);
    part(BRONZE, -65,9,-6, -40,15,8);
    part(STEEL, -55,15,-5, -41,21,7);
    part(COPPER, -56,21,-6, -40,25,8);
    part(STEEL, -55,25,-5, -41,27,6);
    for (int x=-55; x<=-43; x+=4) {
      part(BRONZE, x,16,-7, x+3,21,-5);
      part(GOLD, x,21,-8, x+3,24,-6);
    }
    part(ROCK, -8,0,-6, 37,6,8);
    part(BRONZE, -8,6,-5, 10,11,8);
    part(COPPER, -8,11,-6, 8,14,8);
    part(STEEL, -7,14,-5, 7,15,7);
    for (int x=-8; x<8; x+=4)
      part(BRONZE, x,6,-8, x+3,11,-5);
    glow(mark, -3,11,-7, 3,12,-6);
    glow(mark, -5,12,-7, -2,14,-6);
    glow(mark, 2,12,-7, 5,14,-6);
    glow(mark, -1,12,-7, 1,13,-6);
    // Selector in a wrist cuff. A smith's hammer serves as the pull.
    part(STEEL, 10,6,-5, 34,14,8);
    part(BRONZE, 10,14,-4, 22,31,8);
    part(STEEL, 11,19,-6, 21,29,-4);
    index(-6);
    part(BRONZE, 10,32,-20, 22,38,8);
    part(STEEL, 11,38,-16, 21,42,0);
    part(GOLD, 13,32,-21, 19,36,-20);
    float drop = 2*pulse();
    part("stripped_dark_oak_log", 14,23-drop,-18, 18,32,-14);
    part(STEEL, 10,20-drop,-20, 22,23-drop,-12);
    part(COPPER, 13,19-drop,-21, 19,20-drop,-11);
    if (annul) glow(mark, 14,20-drop,-21, 18,23-drop,-20);
    if (active && !annul) {
      // Liquid escapes the donor at the high end and joins the beard.
      float h = 16+9*pulse();
      lit(HEAT,0xffffff, -40,16,-3, -38,h+.25F,3);
      lit(HEAT,0xffffff, -38,16,-3, -32,h+.25F,4);
    }
  }

  // Feather of Judgment. The emptied left pan pays for the rise of a
  // feather behind the tool. The piece itself stays on a low carved rest.
  private void balance() {
    part(SAND, -56,0,10, 24,4,38);
    part(CARVED, -54,4,13, 22,8,35);
    part(SAND, -39,0,-4, 6,4,10);
    part(BLUE, -35,4,-2, -11,6,10);
    part(CARVED, -32,6,-1, -16,9,12);
    part(GOLD, -30,9,0, -18,11,11);
    // The river cuts into the funerary pavement under the balance.
    part(TEAL, -69,0,-5, -39,4,10);
    part(CARVED, -65,4,-4, -58,9,10);
    part(CARVED, -44,4,-4, -39,9,11);
    lit("water_still",0x62d9ff, -58,4,-4, -44,6,9);
    part(GOLD, -59,4,-6, -43,7,-4);
    // Two small offering bowls and the folded counterweight behind the feather.
    part(TEAL, -53,8,16, -42,14,32);
    part(GOLD, -54,14,15, -41,18,33);
    part(INK, -52,18,16, -43,20,32);
    part(TEAL, 11,8,24, 21,15,32);
    part(GOLD, 10,15,23, 22,18,33);
    part(INK, 12,18,24, 20,20,32);
    part(BLUE, -8,8,25, 6,12,34);
    part(CARVED, -6,12,26, 4,31,33);
    part(GOLD, -6,31,25, 4,34,34);
    part(BLUE, -4,34,26, 2,56,32);
    part(TEAL, -17,51,24, -4,56,32);
    part(GOLD, -4,56,22, 2,60,32);
    part(PEARL, -4,45,24, 2,49,26);
    // A narrow gilt plinth under the fulcrum. Openings either side of
    // this column make the travel of both pans legible from the ground.
    part(CARVED, -39,8,13, -10,15,35);
    part(SAND, -36,15,14, -13,21,34);
    part(BLUE, -33,21,16, -15,25,32);
    part(TEAL, -31,25,17, -17,59,31);
    part(SAND, -29,59,17, -19,68,24);
    part(INK, -30,11,0, -18,22,11);
    part(CARVED, -30,22,0, -18,28,15);
    part(GOLD, -29,28,2, -19,30,14);
    part(BLUE, -27,30,3, -21,52,12);
    part(TEAL, -29,38,12, -19,46,17);
    part(GOLD, -27,51,1, -21,55,3);
    // The central plume is built from individual white and blue barbs.
    // The long ones bend outwards and then step back to a gilded tip.
    part(GOLD, -25,52,9, -23,78,13);
    for (int i=0; i<6; i++) {
      int y = 53+4*i;
      int span = 5+Math.min(i,5-i)*4;
      int far = i == 3 ? 17 : span;
      part(i%2==0 ? BLUE : TEAL, -25-span,y,10, -25,y+3,13);
      part(PEARL, -23,y,10, -23+far,y+3,13);
      part(GOLD, -25-span,y+3,10, -23-span,y+4,13);
      part(GOLD, -25+far,y+3,10, -23+far,y+4,13);
    }
    part(PEARL, -26,78,9, -22,80,13);
    // The center of the feather is joined to the crown from behind.
    part(GOLD, -25,59,13, -23,68,17);
    // The jackal faces inwards over the donor. A long snout and two
    // pointed ears are readable against the sky even from the far side.
    part(SAND, -71,0,10, -56,7,23);
    part(BLUE, -70,7,11, -56,11,23);
    part(INK, -68,11,12, -56,32,22);
    part(GOLD, -69,30,10, -56,32,12);
    part(CARVED, -69,32,10, -55,37,22);
    part(BLUE, -70,37,10, -54,40,22);
    part(INK, -69,40,9, -55,51,23);
    part(INK, -55,40,10, -46,46,19);
    part(ROCK, -46,44,9, -42,48,17);
    part(GOLD, -54,41,9, -46,42,10);
    glow(mark, -62,45,8, -57,48,9);
    part(GOLD, -63,48,8, -57,49,9);
    for (int x : new int[]{-68,-60}) {
      part(INK, x,51,12, x+5,59,21);
      part(INK, x+1,59,13, x+4,64,20);
      part(BLUE, x+1,53,11, x+4,58,12);
    }
    // The stepped beam is six blocks of lapis, with a brass shoulder
    // continuing up to each chain. Each section keeps its cuboid outline.
    float tip = 5*pulse();
    for (int i=0; i<6; i++) {
      int x = -54+i*10;
      float y = 49+tip*(i-2.5F)/2.5F;
      part(BLUE, x,y,-5, x+10,y+4,1);
      part(GOLD, x,y+4,-4, x+10,y+5,0);
      if (i > 0 && i < 5) part(TEAL, x+1,y-1,-4, x+9,y,0);
      glow(active ? mark : 0xffcd60, x+4,y+1,-6, x+6,y+2,-5);
    }
    part(GOLD, -28,47,-7, -20,55,-5);
    part(TEAL, -27,48,-8, -21,54,-7);
    // Slack is taken up at the end links. The physical cup is directly
    // under the donor and leaves the front unobstructed for insertion.
    part(GOLD, -52,45-tip,-4, -45,49-tip,1);
    part(BLUE, -54,43-tip,-3, -43,45-tip,3);
    for (int x : new int[]{-54,-45}) {
      part(GOLD, x,26-tip,1, x+2,43-tip,3);
      part(TEAL, x-1,36-tip,0, x+3,39-tip,1);
    }
    part(GOLD, -56,24-tip,-6, -40,26-tip,6);
    part(BLUE, -55,22-tip,-5, -41,24-tip,5);
    part(TEAL, -52,21-tip,-4, -44,22-tip,4);
    part(INK, -53,26-tip,-5, -45,27-tip,1);
    part(GOLD, -4,45+tip,-4, 4,49+tip,1);
    part(BLUE, -6,43+tip,-3, 6,45+tip,13);
    for (int x : new int[]{-6,4})
      part(GOLD, x,22+tip,10, x+2,43+tip,12);
    part(GOLD, -7,20+tip,9, 7,22+tip,20);
    part(BLUE, -6,17+tip,10, 6,20+tip,19);
    part(GOLD, -1,22+tip,13, 1,35+tip,15);
    for (int i=0; i<3; i++) {
      float h = 24+tip+i*3;
      part(PEARL, -4,h,13, -1,h+2,15);
      part(PEARL, 1,h+1,13, 4,h+3,15);
    }
    // Low reed boat under the receiving rune. The transfer sign is
    // picked out as two bright feathers on its turquoise hull.
    part(BLUE, -8,4,-5, 9,8,8);
    part(CARVED, -8,8,-7, 9,12,8);
    part(GOLD, -8,12,-7, 8,13,7);
    part(TEAL, -7,13,-5, 7,15,6);
    glow(mark, -5,11,-8, 5,12,-7);
    glow(mark, -1,8,-8, 1,11,-7);
    glow(mark, -5,9,-8, -3,10,-7);
    glow(mark, 3,9,-8, 5,10,-7);
    // Tall papyrus under the chain. Lotus leaves surround the choice tile.
    part(SAND, 6,0,-5, 37,4,10);
    part(SAND, 24,0,10, 37,6,22);
    part(CARVED, 10,4,-4, 34,10,10);
    part(TEAL, 12,10,-3, 20,18,9);
    part(BLUE, 9,18,-4, 23,31,9);
    part(GOLD, 10,18,-5, 22,30,-4);
    part(TEAL, 11,19,-6, 21,29,-5);
    index(-6);
    part(TEAL, 25,6,11, 34,50,20);
    part(GOLD, 24,46,10, 35,48,11);
    part(BLUE, 23,50,10, 36,55,22);
    part(PEARL, 25,55,11, 34,59,21);
    part(GOLD, 28,59,13, 31,64,19);
    part(BLUE, 13,34,11, 25,40,19);
    part(TEAL, 12,35,-16, 19,39,11);
    part(GOLD, 10,32,-21, 22,35,-11);
    part(BLUE, 11,35,-20, 21,40,-16);
    part(PEARL, 13,40,-19, 19,44,-16);
    part(GOLD, 15,23,-17, 17,32,-15);
    part(TEAL, 11,20,-18, 21,23,-14);
    part(GOLD, 14,18,-19, 18,20,-13);
    if (annul) glow(mark, 14,20,-19, 18,23,-18);
    part(BLUE, 11,48,10, 23,53,17);
    part(TEAL, 12,49,3, 19,52,10);
    part(GOLD, 13,48,1, 18,53,3);
    part(BLUE, -3,33,5, 3,36,8);
    part(GOLD, -1,36,6, 1,43+tip,8);
    part(TEAL, -4,48,20, 2,50,24);
    part(PEARL, 13,53,11, 19,58,16);
    if (active && !annul) {
      for (int i=0; i<5; i++) {
        float x = -44 + 38*((t+i*.2F)%1);
        glow(mark, x,42,-5, x+1,44,-3);
      }
    }
  }

  // Redcap Colony. A young bracket holds the sacrifice in the shade of
  // the parent mushroom. Charged spores wake the fruiting bodies in order.
  private void colony() {
    int green = active ? 0xe1ff72 : 0x88fbc9;
    String soil = "rooted_dirt", pale = "bone_block_side";
    part(soil, -65,0,8, 30,6,23);
    part(soil, -52,0,23, 20,5,37);
    part(MOSS, -56,5,23, 23,9,35);
    part(MOSS, -63,6,9, 29,10,23);
    part(BARK, -48,9,24, 12,16,35);
    part(MOSS, -49,16,25, 14,19,34);
    // A fallen trunk links the two work surfaces. Mycelial threads cross
    // the exposed heartwood. The rune is a live growth in the cut end.
    part(soil, -57,0,-2, -37,6,8);
    part(soil, -7,0,-3, 34,6,8);
    part(BARK, -68,6,-4, -8,12,8);
    part(SPORE, -64,7,-6, -9,11,-4);
    part(MOSS, -59,12,-4, -9,15,8);
    part(BARK, -8,6,-5, 12,12,8);
    part(SPORE, -7,5,-7, 7,12,-5);
    part(MOSS, -8,12,-6, 10,14,8);
    part(GILL, -6,14,-5, 6,15,6);
    glow(mark, -5,8,-8, 5,9,-7);
    glow(mark, 2,9,-8, 4,10,-7);
    glow(mark, -4,7,-8, -2,8,-7);
    for (int i=0; i<8; i++) {
      int x = -48+5*i;
      glow(active && Math.abs(8*t-i)<1 ? mark : 0x5cb7a7, x,8,-7, x+3,9,-6);
    }
    // Broad ear fungus at the left. The small shelves leave the open
    // top clear: the donor is always visible throughout the sacrifice.
    part(GILL, -53,15,-2, -45,20,7);
    part(pale, -52,20,-4, -43,23,5);
    part(SPORE, -56,23,-6, -40,26,7);
    part(GILL, -54,26,-5, -42,27,6);
    for (int x=-55; x<=-43;x+=3)
      part(GILL, x,21,-6, x+1,23,-4);
    part(BARK, -63,10,10, -51,24,20);
    part(SPORE, -71,18,9, -63,23,19);
    part(MOSS, -68,23,10, -63,25,18);
    part(GILL, -62,24,12, -55,40,19);
    part(pale, -66,36,10, -62,40,20);
    part(RED, -71,40,8, -51,44,22);
    part(RED, -68,44,10, -53,49,21);
    part(RED, -65,49,11, -56,52,19);
    // The old stipe twists back, then towards the player. These steps
    // and the lighter inner stripes show its continuous growth direction.
    part(GILL, -38,10,9, -15,20,23);
    part(GILL, -36,19,24, -14,29,33);
    part(pale, -34,20,9, -10,27,24);
    part(GILL, -31,27,9, -8,34,24);
    part(GILL, -29,29,24, -8,42,31);
    part(pale, -26,34,7, -6,42,24);
    part(GILL, -28,42,4, -4,48,26);
    part(GILL, -24,48,8, -6,52,24);
    part(SPORE, -30,15,7, -23,20,9);
    part(SPORE, -25,20,6, -21,27,9);
    part(SPORE, -23,27,6, -20,34,9);
    part(SPORE, -20,34,5, -17,42,7);
    // Full stepped canopy, with gills as thin ridges recessed into the
    // underside. Smaller fungi grow on the old stem and under the rim.
    part(pale, -49,52,-2, 7,56,24);
    part(pale, -38,52,24, 6,56,29);
    part(SPORE, -55,43,4, -51,49,8);
    glow(green, -54,41,5, -52,43,7);
    part(RED, -55,56,-7, 14,60,24);
    part(RED, -40,56,24, 8,60,37);
    part(RED, -47,60,-4, 10,64,24);
    part(RED, -38,60,24, 5,64,32);
    part(RED, -40,64,8, 8,69,24);
    part(RED, -36,69,9, 3,74,23);
    part(RED, -30,74,10, -3,78,21);
    part(GILL, -25,78,12, -13,80,19);
    // Wide, uneven cream spots interrupt the cap's terraced edge.
    part(GILL, -44,60,-5, -36,64,-4);
    part(GILL, -18,60,-5, -12,64,-4);
    part(GILL, -34,69,8, -29,73,9);
    part(GILL, -24,56,-8, -18,59,-7);
    part(GILL, -2,60,-5, 4,63,-4);
    for (int x=-48;x<=4;x+=4) {
      part(GILL, x,49,-2, x+2,52,7);
      part(SPORE, x,50,-4, x+2,52,-2);
    }
    part(GILL, -48,48,8, -38,52,21);
    part(GILL, -2,46,8, 8,52,20);
    // Two broken chains of glow berries hang clear of the smaller fungi.
    for (int x : new int[]{-36,-31}) {
      int h = x == -36 ? 35 : 41;
      part("green_terracotta", x,h,-5, x+2,56,-4);
      part(MOSS, x-1,h,-6, x+2,h+4,-5);
      glow(0xff9d2a, x,h-2,-5, x+2,h,-3);
    }
    // Smaller emerald fruiting bodies pulse from the donor up the stipe.
    for (int i=0; i<3; i++) {
      int x = -39+8*i;
      int y = 16+4*i;
      part(GILL, x,15,0, x+2,y+4,2);
      part(SPORE, x-1,y+4,-2, x+4,y+6,4);
      glow(i == (int)(t*4) ? green : 0x39ab87, x,y+6,-1, x+3,y+7,3);
    }
    // Hanging flowers filter the falling light over the receiver.
    part(MOSS, -4,41,9, 6,46,20);
    part(SPORE, -3,38,10, 5,41,17);
    for (int i=0; i<5; i++) {
      float u = (i*.2F + clock*(active ? .057F : .011F))%1;
      float x = -1 + 4*sin(5*u+i);
      float y = 36-23*u;
      glow(active ? mark : green, x,y,11, x+1,y+1,12);
    }
    // A second stalk grows forward. The dial is a sliced bracket fungus
    // and the stem ending at the pull has a cluster of drooping berries.
    part(BARK, 12,6,-3, 32,13,8);
    part(MOSS, 14,13,-5, 33,15,8);
    part(GILL, 14,15,-1, 20,33,8);
    part(SPORE, 10,18,-4, 22,30,-1);
    part(BARK, 11,19,-5, 21,29,-4);
    index(-5);
    part(pale, 13,33,-14, 20,40,8);
    part(SPORE, 10,32,-21, 22,38,-14);
    part(MOSS, 13,38,-20, 20,42,-14);
    part("green_terracotta", 15,22,-18, 17,32,-16);
    part(SPORE, 12,19,-20, 20,23,-18);
    if (annul) glow(mark, 14,20,-21, 18,23,-20);
    glow(0xffab33, 13,17,-21, 16,19,-18);
    glow(0xffd653, 17,18,-21, 20,19,-18);
    part(GILL, 18,10,10, 26,28,20);
    part(pale, 12,28,9, 23,38,21);
    part(GILL, 8,38,8, 20,45,20);
    part(SPORE, 10,45,8, 34,50,21);
    part(SPORE, 14,50,10, 30,54,20);
    part(MOSS, 16,54,11, 25,56,18);
    part(pale, 28,10,11, 34,30,18);
    part(GILL, 26,30,10, 36,33,20);
    part(RED, 24,33,9, 39,37,22);
    part(RED, 27,37,10, 37,41,20);
  }
}
