package com.example.examplemod;

/**
 * The donor's heat travels from the high socket at (-48, 0) to the lower
 * receiving anvil at (0, 0). The adjacent eyelets select a roll and the
 * projecting grip confirms it. Red on the grip itself warns of annulment.
 */
final class TransferDesigns {
  private static final String
      ROCK = "polished_blackstone", BRICK = "polished_blackstone_bricks",
      SLATE = "polished_deepslate", BASALT = "polished_basalt_side",
      COPPER = "copper_block", STEEL = "netherite_block", BONE = "bone_block_side",
      DARK = "stripped_dark_oak_log", TIMBER = "stripped_spruce_log",
      BELL = "workshop/smith3_brass", HEARTH = "workshop/smith3_kiln",
      STRAP = "workshop/smith3_rivet", CLOTH = "workshop/smith3_cobalt",
      ECHO = "workshop/smith3_echo", FISSURE = "workshop/smith3_fissure",
      SOUL = "soul_soil", VOID = "obsidian", TEAL = "dark_prismarine",
      PATINA = "oxidized_copper", ASH = "coal_block",
      FLOW = "lava_flow", POOL = "lava_still";
  private final WorkshopGeometry m;
  private final float t, clock;
  private final boolean active, annul;
  private final int mark;

  static void build(WorkshopGeometry m, float time, boolean active) {
    var forge = new TransferDesigns(m, time, active);
    switch (m.design()) {
      case 0 -> forge.stamp();
      case 1 -> forge.yard();
      case 2 -> forge.shade();
    }
  }

  private TransferDesigns(WorkshopGeometry m, float time, boolean active) {
    this.m = m;
    this.clock = time;
    this.t = active ? m.progress() : 0;
    this.active = active;
    this.annul = m.choice() == 16;
    this.mark = annul ? 0xff4020 : m.choice() >= 8 ? 0xffdf57 : 0x6dfff4;
  }

  private void part(String material, float x, float y, float z, float X, float Y, float Z) {
    m.material(material);
    m.box(0xffffff, x,y,z, X,Y,Z);
  }

  private void light(String material, int color,
      float x, float y, float z, float X, float Y, float Z) {
    m.material(material);
    m.glow(color, x,y,z, X,Y,Z);
  }

  private void glow(int color, float x, float y, float z, float X, float Y, float Z) {
    light("white_concrete", color, x,y,z, X,Y,Z);
  }

  private float ramp(float from, float to) {
    float u = Math.clamp((t-from)/(to-from), 0, 1);
    return u*u*(3-2*u);
  }

  // The selector is a pair of vertical rows visible either side of the grip.
  // Read across the top, then down, one light for the selected modifier.
  private void control(String surround, String stud, int z) {
    part(surround, 9,17,z, 23,31,z+2);
    for (int i=0; i<8; i++) {
      int x = i%2==0 ? 10 : 20, y = 27 - 3*(i/2);
      if (i == m.choice()%8 && !annul) glow(mark, x,y,z-1, x+2,y+2,z);
      else part(stud, x,y,z-1, x+2,y+2,z);
    }
    if (annul) glow(mark, 14,22,z-1, 18,26,z);
    else part(stud, 15,19,z-1, 17,29,z);
  }

  /**
   * Cinderstamp. The paired flues draw the fire across the donor. A run of
   * molten metal trips the ram, which stamps the trait into the far end of
   * the anvil. The two halves have independent brick and iron foundations.
   */
  private void stamp() {
    part(BRICK, -69,0,8, 38,9,24);
    part(BRICK, -56,0,24, 24,9,38);
    part(ROCK, -71,0,-6, -23,6,8);
    part(HEARTH, -56,6,-3, -26,19,8);
    part(BRICK, -56,19,-2, -26,26,8);
    part(STRAP, -71,5,-7, -23,6,-6);
    part(STRAP, -56,19,-6, -26,22,-2);
    part(COPPER, -55,22,-5, -28,23,-2);
    // A grated firebox under the donor. The cup is right above the coals.
    light(POOL, 0xffffff, -55,8,-5, -38,17,-3);
    part(STEEL, -56,7,-6, -36,8,-3);
    part(STEEL, -56,17,-6, -36,19,-3);
    for (int x=-56; x<=-37; x+=5)
      part(ROCK, x,8,-7, x+2,17,-5);
    part(BRICK, -69,6,-5, -56,13,8);
    part(STRAP, -70,13,-6, -56,16,8);
    part(BRICK, -34,6,-6, -28,19,-3);
    part(STRAP, -34,8,-7, -28,11,-6);
    part(STRAP, -34,15,-7, -28,18,-6);
    part(STEEL, -56,26,-7, -40,28,8);
    part(BELL, -56,28,-7, -40,29,-5);
    part(STRAP, -56,28,-5, -54,31,8);
    part(STRAP, -42,28,-5, -40,31,8);
    light(POOL, 0xffffff, -54,28,-5, -42,29,8);

    // Courses over the fire arch step inward towards the double chimney.
    part(HEARTH, -70,9,8, -20,32,24);
    part(BRICK, -55,9,24, -20,32,38);
    part(HEARTH, -64,32,9, -20,54,24);
    part(HEARTH, -39,32,24, -20,54,36);
    part(ROCK, -68,32,8, -64,46,22);
    part(STRAP, -70,46,8, -64,50,23);
    part(BRICK, -59,54,10, -17,59,24);
    part(ROCK, -51,59,9, -14,64,23);
    part(STRAP, -40,54,24, -8,60,34);
    part(BRICK, -40,60,24, -9,63,32);
    part(ASH, -56,32,7, -40,43,9);
    light(FLOW, 0xffffff, -54,32,6, -42,41,7);
    for (int x=-54; x<-43; x+=4)
      part(ROCK, x,32,5, x+2,39,6);
    part(STRAP, -56,43,1, -40,47,9);
    part(HEARTH, -56,47,-2, -33,55,9);
    part(BRICK, -54,55,0, -28,58,9);
    part(BRICK, -49,58,3, -20,61,9);
    part(BELL, -50,43,-1, -46,47,1);
    part(STRAP, -40,32,4, -34,47,9);
    part(STRAP, -34,36,6, -30,43,9);
    // Shuttered flue and a heavy keystone on the near side.
    for (int x : new int[]{-40,-24}) {
      int h = x == -40 ? 80 : 75;
      part(HEARTH, x+1,64,11, x+13,h-5,22);
      part(STRAP, x,64,9, x+14,67,11);
      part(STRAP, x,h-5,10, x+14,h-2,23);
      part(ROCK, x+1,h-2,11, x+13,h,22);
      part(ASH, x+3,h-1,10, x+11,h,11);
      for (int i=0; i<3; i++)
        glow(0xeb7030, x+2+4*i,67,10, x+4+4*i,h-5,11);
    }

    // A low connecting plinth. The channel is open between two rails.
    part(BRICK, -23,0,-4, -11,7,8);
    part(STEEL, -24,7,-4, -11,11,8);
    part(BRICK, -20,9,8, -11,28,36);
    part(SLATE, -20,28,12, -11,52,35);
    part(COPPER, -20,52,12, -11,54,35);
    part(ROCK, -11,0,-6, 9,4,8);
    part(STEEL, -7,4,-3, 6,10,8);
    part(STRAP, -10,10,-5, 9,12,8);
    part(SLATE, -11,12,-6, 9,16,8);
    part(STEEL, -11,9,8, 9,16,21);
    part(STRAP, -4,4,-5, 4,10,-3);
    glow(mark,-2,6,-6, 2,8,-5);
    part(STEEL, -54,29,-5, -42,31,-4);
    part(STRAP, -26,11,-5, -11,14,7);
    part(STEEL, -26,14,-5, -11,18,-3);
    part(STEEL, -26,14,5, -11,18,7);
    light(POOL, 0xffffff, -26,14,-3, -11,16,5);
    part(BRICK, -32,26,2, -26,30,8);
    light(FLOW, 0xffffff, -26,16,-2, -22,30,4);
    part(HEARTH, -40,26,-3, -32,30,8);
    light(POOL, 0xffffff, -40,30,-2, -22,31,4);
    part(COPPER, -40,30,-4, -26,32,-2);

    // Counterweight and bellows, built in pleats between two iron plates.
    part(ROCK, 9,0,-5, 39,5,8);
    part(STRAP, 10,5,-3, 23,17,8);
    part(ROCK, 9,17,-3, 23,32,8);
    control(COPPER, STEEL, -5);
    part(BRICK, 9,9,8, 38,19,24);
    part(HEARTH, 24,19,8, 38,35,24);
    part(ROCK, 24,35,8, 39,39,24);
    part(TIMBER, 25,39,10, 38,42,21);
    float squeeze = ramp(.02F,.24F) - ramp(.45F,.89F);
    for (int i=0; i<6; i++) {
      float pleat = 2-squeeze;
      int d=i%2;
      part(d==0 ? DARK : TIMBER, 26-d,42+i*pleat,10-d, 38,42+(i+1)*pleat,21+d);
    }
    float cap = 42+6*(2-squeeze);
    part(STRAP, 24,cap,8, 39,cap+4,23);
    part(COPPER, 27,cap+4,10, 33,59,21);
    part(BASALT, 24,59,10, 35,62,21);
    part(BRICK, 24,5,-4, 38,9,8);
    part(ROCK, 24,9,-3, 37,12,8);
    part(ASH, 25,12,-2, 32,16,6);
    part(ASH, 32,12,-1, 37,14,7);

    // The actuator stand wraps the valve. Its handle visibly moves on pull.
    part(BRICK, -11,9,21, 9,16,36);
    part(ROCK, -11,16,21, 9,32,36);
    part(ROCK, 9,9,24, 23,32,36);
    part(BASALT, 9,19,8, 24,54,24);
    part(STRAP, 10,32,-20, 22,37,8);
    part(BELL, 10,32,-22, 22,37,-20);
    int pull = Math.round(2*(ramp(0,.08F)-ramp(.15F,.25F)));
    part(STEEL, 15,23-pull,-18, 17,32,-14);
    part(DARK, 11,20-pull,-19, 21,23-pull,-13);
    part(COPPER, 10,19-pull,-20, 22,20-pull,-12);
    glow(mark, 14,20-pull,-20, 18,23-pull,-19);

    // The stoker's side has a lower ash hatch and a shuttered inlet.
    part(STRAP, -40,10,38, -24,24,39);
    part(STEEL, -40,10,39, -24,13,40);
    part(STEEL, -40,21,39, -24,24,40);
    for (int x=-38; x<-25; x+=4)
      light(POOL, 0xffffff, x,14,39, x+2,20,40);
    part(BRICK, -39,33,36, -22,36,39);
    part(BRICK, -39,47,36, -22,50,39);
    part(ASH, -37,36,36, -24,47,37);
    for (int y=36; y<47; y+=4)
      part(STRAP, -37,y,37, -24,y+2,39);
    part(STEEL, -25,36,39, -23,47,40);
    part(COPPER, -18,28,35, -13,53,38);
    part(STRAP, -19,24,36, -12,28,39);
    part(STRAP, -19,43,38, -12,47,39);

    // Back of the press with a square ram above the receiving anvil.
    part(BASALT, -9,32,21, 7,54,37);
    part(STRAP, -9,54,8, 8,60,24);
    part(STEEL, -8,54,24, 8,62,35);
    part(STEEL, -7,9,36, 6,32,38);
    part(STRAP, -7,32,37, 6,48,38);
    for (int x : new int[]{-5,2})
      part(COPPER, x,16,38, x+2,45,40);
    part(STRAP, 8,54,8, 24,60,24);
    part(BASALT, -14,60,8, 23,64,24);
    part(BASALT, -10,64,9, 8,68,23);
    part(STRAP, -9,68,10, 6,71,22);
    part(BASALT, -32,48,0, 23,54,8);
    part(STRAP, -23,54,-2, 22,58,8);
    part(STRAP, -31,43,3, -23,48,8);
    part(STRAP, 10,37,-3, 22,48,8);
    part(COPPER, -20,49,-1, -13,53,0);
    part(COPPER, 13,49,-1, 20,53,0);
    // The fork guides the ram. The actual die descends behind the item,
    // leaving its open interaction cell clear through the whole stroke.
    part(STEEL, -12,45,-4, -9,48,8);
    part(STEEL, 9,45,-4, 10,48,8);
    part(STRAP, -12,33,-4, -9,45,8);
    part(STRAP, 9,37,-4, 10,45,8);
    part(BELL, -12,36,-5, -9,39,-4);
    part(BELL, 9,38,-5, 12,41,-4);
    part(COPPER, -7,48,-4, 7,54,0);
    part(STRAP, -8,54,-5, 8,57,-2);
    part(STEEL, -5,49,-5, 5,53,-4);
    for (int x=-4; x<4; x+=3)
      glow(active && t>.55F ? 0xffdf57 : 0xe47527, x,49,-6, x+2,52,-5);
    int down = Math.round(15 * (ramp(.60F,.75F) - ramp(.8F,.97F)));
    part(STEEL, -5,45-down*3/5,-4, 5,48,8);
    part(STRAP, -8,41-down*3/5,-6, 8,45-down*3/5,8);
    part(BELL, -6,41-down*3/5,-7, 6,43-down*3/5,-6);
    part(STEEL, -6,31-down,8, 6,33-down,19);
    light(FLOW, 0xffffff, -6,33-down,8, 6,35-down,19);
    part(SLATE, -6,35-down,8, 6,45,19);
    part(STEEL, -6,45,8, 6,54,19);
    if (active) strike();
  }

  private void strike() {
    if (!annul) {
      if (t > .17F && t < .63F) {
        if (t < .375F) {
          float x = -39 + 15*ramp(.18F,.375F);
          glow(0xffe27e, x,31,-2, x+2,32,4);
        } else if (t < .48F) {
          float h = 27 - 11 * ramp(.375F,.47F);
          glow(0xffe27e, -26,h,-3, -22,h+4,-2);
        } else {
          float x = -22 + 9*ramp(.48F,.60F);
          glow(0xffe27e, x,16,-2, x+2,17,4);
        }
      }
    }
    int flash = Math.round(6 * (ramp(.70F,.75F) - ramp(.79F,.94F)));
    if (flash > 0) {
      for (int s : new int[]{-1,1}) {
        float x = s<0 ? -9 : 7;
        glow(annul ? mark : 0xffc431, x,16,8, x+2,16+flash,9);
      }
    }
  }

  /**
   * Brassworks. A bottom-pour ladle rides a timber runway. The bellows melt
   * the donor. A brass plug opens at the receiving end and the casting runs
   * down the back of the anvil. The blue sail shades a free-standing frame.
   */
  private void yard() {
    part(BASALT, -70,0,9, -38,6,24);
    part(BASALT, -55,0,24, -36,6,39);
    part(TIMBER, -38,0,16, 9,6,24);
    part(TIMBER, -36,0,28, 10,6,36);
    part(ROCK, 9,0,8, 38,6,24);
    part(BASALT, 10,0,24, 23,6,39);
    part(TIMBER, -68,0,-4, -38,5,9);
    part(BASALT, -56,5,-4, -38,9,9);
    part(DARK, -38,0,-3, -11,5,8);
    part(DARK, -38,0,8, -32,6,16);
    part(DARK, -17,0,8, -11,6,16);
    part(TIMBER, 9,0,-4, 38,5,8);

    // Straps and a stack of billets on the lower shelf.
    for (int x=-37; x<-16; x+=6) {
      part(COPPER, x,5,-3, x+5,9,4);
      part(BELL, x,9,-1, x+5,11,4);
    }
    part(STEEL, -34,11,-1, -23,13,6);
    part(STEEL, -26,13,0, -19,15,5);
    part(STEEL, -36,11,-4, -34,13,7);

    // Furnace and open work bench. A rising jet charges the carriage.
    part(STRAP, -56,9,-5, -39,11,9);
    part(DARK, -55,11,-3, -40,19,9);
    for (int y=11; y<19; y+=2)
      part(y%4==1 ? COPPER : DARK, -54,y,-6, -41,y+1,-3);
    part(BELL, -56,19,-5, -39,21,9);
    part(COPPER, -54,21,-4, -42,24,8);
    part(COPPER, -56,24,-6, -40,28,9);
    for (int x : new int[]{-55,-43})
      part(BELL, x,24,-7, x+2,28,-6);
    part(STRAP, -52,24,-7, -44,28,-6);
    light(FLOW, 0xffffff, -51,25,-8, -45,28,-7);
    light(POOL, 0xffffff, -54,28,-6, -42,29,7);
    part(BELL, -56,28,-6, -54,30,8);
    part(BELL, -42,28,-6, -40,30,8);
    part(HEARTH, -55,6,9, -34,26,24);
    part(DARK, -55,6,24, -34,22,38);
    part(STRAP, -55,26,9, -34,28,24);
    part(COPPER, -52,28,11, -39,30,21);
    part(DARK, -34,6,17, -17,25,24);
    part(TIMBER, -39,28,16, -17,30,24);
    part(TIMBER, -34,25,13, -14,28,24);
    for (int x : new int[]{-37,-32,-27,-22}) {
      part(BELL, x,30,17, x+4,32,23);
      part(STRAP, x,32,18, x+4,33,22);
    }

    // A short run of rollers links the two platforms. Their amber
    // bearings light from left to right as the ladle rolls by.
    part(DARK, -39,21,-1, -12,23,5);
    part(COPPER, -39,23,-3, -12,26,-1);
    part(COPPER, -39,23,5, -12,26,7);
    int trolley = Math.round(48 * (ramp(.32F,.62F) - ramp(.82F,1)));
    for (int i=0; i<7; i++) {
      int x = -39+4*i;
      part(TIMBER, x,23,-1, x+3,27,5);
      if (!annul && trolley>=x+48) glow(0xffffb4, x,24,-4, x+2,26,-3);
      else part(STEEL, x,24,-4, x+2,26,-3);
    }
    part(BASALT, -16,16,1, -11,21,5);
    part(BASALT, -17,6,16, -12,25,24);
    part(STRAP, -16,6,4, -11,15,16);
    part(DARK, -38,6,7, -35,21,9);

    // The tray is the broad end of an anvil sunk into a charred stump.
    part(TIMBER, -11,0,-6, 9,5,10);
    part(STRAP, -11,5,-6, 9,7,10);
    part(STEEL, -6,7,-4, 6,11,10);
    part(SLATE, -11,11,-6, 8,16,10);
    part(COPPER, -16,11,-4, -11,13,3);
    part(SLATE, -17,13,-5, -11,16,4);
    part(BELL, -4,7,-6, 4,11,-4);
    glow(mark, -2,8,-7, 2,10,-6);
    part(STRAP, -7,6,10, 7,14,18);
    part(STEEL, -6,14,10, 6,16,16);
    part(BELL, -4,16,12, 4,18,15);

    // One pierced post at each end of the runway, with iron knee braces.
    for (int x : new int[]{-64,32}) {
      part(BRICK, x-7,6,9, x+7,17,23);
      part(STRAP, x-7,17,9, x+7,20,23);
      part(TIMBER, x-4,20,12, x+4,59,20);
      part(DARK, x-7,59,9, x+7,64,23);
      for (int y : new int[]{26,52})
        part(STRAP, x-5,y,9, x+5,y+3,12);
      part(BELL, x-2,53,8, x+2,56,9);
      part(TIMBER, x-5,5,-4, x+5,10,8);
      part(BELL, x-5,10,-4, x+5,12,8);
    }
    part(TIMBER, -57,55,10, 25,62,20);
    part(STRAP, -57,62,10, 25,64,20);
    part(DARK, -55,57,-7, 23,62,10);
    part(BELL, -55,55,-5, 23,57,7);
    part(STRAP, -55,57,-8, -40,59,-7);
    part(STRAP, 8,57,-8, 23,59,-7);
    part(DARK, -57,26,12, -55,42,21);
    part(TIMBER, -60,32,13, -57,48,19);
    part(TIMBER, -57,42,13, -52,55,19);
    part(TIMBER, -31,6,29, -9,12,35);
    part(STEEL, -21,12,29, -14,22,35);
    part(TIMBER, -26,22,29, -13,25,34);
    part(TIMBER, -55,46,7, 15,48,10);
    part(CLOTH, -5,43,8, 6,46,10);
    part(DARK, -55,48,7, -49,55,10);
    part(DARK, 9,48,7, 15,55,10);
    part(DARK, 9,40,7, 15,46,10);
    part(DARK, -54,37,10, -52,46,13);
    // Shallow stepped canopy, projecting rear cowl and hanging selvage.
    part(DARK, -39,22,28, -33,47,34);
    part(DARK, -3,6,28, 3,47,34);
    part(TIMBER, -40,47,26, 8,53,36);
    part(CLOTH, -40,53,27, 8,57,39);
    part(CLOTH, -40,57,24, 8,61,33);
    part(CLOTH, -40,61,20, 8,64,29);
    part(CLOTH, -40,64,9, 8,69,23);
    part(BELL, -40,69,10, 8,70,22);
    part(CLOTH, -32,70,12, 1,74,20);
    part(CLOTH, -30,74,14, -2,76,18);
    for (int x : new int[]{-36,1}) {
      part(BELL, x,70,13, x+4,77,17);
      part(COPPER, x-1,77,12, x+5,79,18);
    }
    // Three flaps above the rail leave a clear run for the carriage.
    part(CLOTH, -40,62,-7, 8,64,9);
    for (int x=-40; x<8; x+=16) {
      part(CLOTH, x,59,-8, x+16,64,-7);
      part(CLOTH, x+2,56,-8, x+14,59,-7);
      part(BELL, x+5,55,-8, x+11,56,-7);
    }
    // A small smith's hammer hangs behind the runway above the ingots.
    part(BELL, -33,44,10, -15,47,12);
    part(TIMBER, -30,34,11, -28,44,14);
    part(STEEL, -33,39,10, -25,43,11);
    part(STRAP, -33,38,9, -30,44,10);
    part(BELL, -20,39,10, -17,44,12);
    part(STEEL, -23,37,10, -14,39,13);
    part(STEEL, -23,34,10, -21,37,13);
    part(STEEL, -16,34,10, -14,37,13);
    // A quenching bath sits in the shade at the back of the forge.
    part(COPPER, -32,12,27, -22,14,37);
    part(DARK, -32,14,27, -22,21,29);
    part(DARK, -32,14,35, -22,21,37);
    part(DARK, -32,14,29, -30,21,35);
    part(DARK, -24,14,29, -22,21,35);
    light("water_still", 0x479edd, -30,14,29, -24,20,35);
    part(BELL, -32,17,37, -22,19,38);
    part(STRAP, -37,41,34, -34,47,36);
    part(STRAP, -2,41,34, 2,47,36);
    part(BELL, -40,53,39, 8,55,40);
    part(CLOTH, -40,47,36, 8,51,37);
    // Slung counterweight behind the dial. The pull is a heavy plunger.
    part(TIMBER, 12,6,24, 22,23,37);
    part(STRAP, 11,23,24, 23,30,38);
    part(DARK, 13,6,11, 21,33,22);
    part(DARK, 13,36,11, 21,49,22);
    part(DARK, 13,52,11, 21,55,22);
    part(BELL, 11,33,10, 23,36,23);
    part(BELL, 11,49,10, 23,52,23);
    part(BASALT, 9,5,-4, 24,13,8);
    part(TIMBER, 10,13,-3, 22,34,8);
    control(CLOTH, BELL, -5);
    part(COPPER, 11,34,-20, 21,40,10);
    part(STRAP, 10,40,-21, 22,44,-10);
    part(BELL, 10,34,-21, 22,39,-20);
    int push = Math.round(3 * (ramp(.02F,.12F)-ramp(.24F,.4F)));
    part(STEEL, 15,24-push,-17, 17,34,-15);
    part(CLOTH, 13,21-push,-19, 19,24-push,-13);
    part(BELL, 11,19-push,-20, 21,21-push,-12);
    glow(mark, 14,21-push,-20, 18,24-push,-19);
    convey(annul ? -48 : trolley-48);
  }

  private void convey(int x) {
    // The two black jaws and the clay pot travel together. Splitting the
    // suspension frees a channel through the center for the hot charge.
    part(STRAP, x-8,51,-7, x+8,55,7);
    part(BELL, x-4,52,-8, x+4,54,-7);
    for (int k : new int[]{-8,4}) {
      part(STEEL, x+k,46,-4, x+k+4,51,4);
      part(BELL, x+k,47,-5, x+k+4,50,-4);
    }
    part(HEARTH, x-7,41,-5, x+7,46,6);
    part(COPPER, x-5,38,-4, x+5,41,5);
    part(STRAP, x-4,37,-2, x+4,38,5);
    part(BELL, x-3,36,0, x+3,37,8);
    part(STRAP, x-7,41,-7, x+7,43,-5);
    boolean hot = !annul && t>.18F && t<.78F;
    if (hot) light(POOL, 0xffffff, x-4,46,-4, x+4,48,5);
    else part(ASH, x-4,46,-4, x+4,47,5);
    if (hot) light(FLOW, 0xffffff, x-3,43,-6, x+3,46,-5);
    else part(STEEL, x-3,43,-6, x+3,46,-5);
    if (active && !annul && t>.11F && t<.32F)
      light(FLOW, 0xffffff, -50,29,1, -46,36,5);
    if (active && !annul && t>.62F && t<.82F) {
      float high = 36-20*ramp(.77F,.82F), low = 36-20*ramp(.62F,.69F);
      if (high>low) light(FLOW, 0xffffff, -2,low,8, 2,high,11);
    }
  }

  /**
   * Wraith Kiln. A stream of blue fire bridges two broken halves of an
   * ancient forge. An echo of the sacrificed temper travels inside it.
   * At the second chimney the hot core is forged into the receiving piece.
   */
  private void shade() {
    part(VOID, -70,0,8, -26,10,24);
    part(SOUL, -56,0,24, -26,13,39);
    part(SOUL, -26,0,15, -8,5,37);
    part(VOID, -8,0,8, 38,8,24);
    part(SOUL, -8,0,24, 24,11,39);
    part(TEAL, -66,10,9, -26,15,24);
    part(VOID, -55,13,24, -26,18,36);
    part(TEAL, -26,5,17, -8,12,32);
    part(TEAL, -8,8,8, 38,12,24);
    part(VOID, -8,11,24, 24,16,36);

    // The split between the two masses is a trench of dark, vitrified sand.
    part(SOUL, -69,0,-3, -28,10,8);
    part(VOID, -70,10,-5, -28,14,8);
    part(VOID, -26,0,-3, -9,4,15);
    part(SOUL, -9,0,-5, 37,4,8);
    part(FISSURE, -26,4,0, -8,7,7);
    part(VOID, -26,7,3, -10,9,8);
    part(PATINA, -11,16,0, -8,20,5);
    part(ECHO, -39,19,1, -36,20,6);
    part(VOID, 12,4,-2, 39,12,8);
    for (int i : new int[]{-65,-59,-36,26,32}) {
      int y=i>0 ? 12 : 10;
      part(TEAL, i,4,-5, i+5,y,i>0?-2:-3);
      part(FISSURE, i,5,-6, i+5,y,-5);
    }

    // The donor brazier hangs under a chipped lip, with soul fire behind it.
    part(VOID, -56,14,-2, -31,19,8);
    part(ECHO, -55,19,-4, -39,24,8);
    part(TEAL, -56,24,-7, -40,27,8);
    part(PATINA, -55,27,-7, -41,28,-5);
    light(ECHO, 0xcfffff, -54,27,-5, -42,28,7);
    part(BONE, -55,28,-7, -52,30,-5);
    part(BONE, -44,28,-7, -41,30,-5);
    part(BONE, -54,30,-7, -52,33,-5);
    part(BONE, -44,30,-7, -42,33,-5);
    part(VOID, -68,15,11, -32,31,23);
    part(FISSURE, -56,15,8, -31,31,9);
    part(PATINA, -69,25,9, -68,30,23);
    part(VOID, -54,18,24, -29,28,36);

    // A broken ridge rises on the left. The flickering edge is the visible
    // mouth of the hearth, behind the input instead of a separate dial.
    part(VOID, -66,31,9, -36,47,23);
    part(TEAL, -67,34,8, -56,38,9);
    part(FISSURE, -66,47,8, -36,53,24);
    part(VOID, -63,53,11, -53,61,21);
    part(TEAL, -61,61,13, -55,64,18);
    part(VOID, -55,53,8, -38,59,11);
    part(ECHO, -54,59,8, -39,62,11);
    part(PATINA, -69,45,8, -56,47,9);
    part(BONE, -54,46,0, -52,49,3);
    part(BONE, -42,46,1, -40,49,4);
    part(PATINA, -56,49,-1, -40,51,3);
    part(TEAL, -52,51,-3, -44,55,3);
    part(ECHO, -50,55,1, -46,59,3);
    part(TEAL, -35,40,8, -29,46,10);
    part(PATINA, -36,46,7, -28,48,10);
    part(BELL, -36,35,6, -34,46,8);
    part(BELL, -32,36,6, -30,46,8);
    part(VOID, -56,49,3, -40,57,8);
    part(FISSURE, -56,43,3, -52,49,8);
    part(FISSURE, -43,46,4, -39,49,8);
    int heat = 0x41edff;
    for (int i=0; i<7; i++) {
      int x = -56+i*3;
      int y = 35 + (int)(5 + 4 * Math.sin(clock*.15F + i*5));
      glow(i%2==0 ? heat : 0x219eeb, x,31,8, x+2,y,9);
      glow(0xb4ffff, x,31,7, x+2,34+i%3,8);
    }

    // Rear break. Three teeth of black glass frame the loose slivers.
    part(VOID, -40,28,24, -30,53,36);
    part(FISSURE, -40,53,24, -30,62,33);
    part(VOID, -39,53,11, -33,64,23);
    part(VOID, -32,15,11, -29,31,24);
    part(VOID, -36,31,10, -28,53,24);
    part(VOID, -33,53,8, -26,64,23);
    part(ECHO, -39,64,10, -25,68,24);
    part(VOID, -39,68,12, -31,75,21);
    part(FISSURE, -39,75,13, -35,79,18);
    part(TEAL, -28,31,14, -22,53,24);
    part(TEAL, -28,19,16, -20,31,24);
    part(ECHO, -32,15,10, -28,30,11);
    part(ECHO, -66,16,9, -56,27,11);
    part(PATINA, -66,26,8, -56,29,9);
    part(BONE, -63,19,8, -59,26,9);
    part(PATINA, 26,17,9, 36,20,11);
    part(ECHO, 25,20,9, 36,31,11);
    part(PATINA, 27,31,8, 36,33,11);
    part(BONE, 29,24,8, 32,30,9);
    part(VOID, 29,54,11, 32,57,18);
    part(ECHO, 23,61,14, 27,64,18);
    part(VOID, -26,12,16, -20,19,24);
    part(FISSURE, -29,23,24, -15,49,32);
    part(VOID, -29,49,24, -20,60,32);
    part(VOID, -22,49,16, -18,63,24);
    part(TEAL, -19,63,13, -13,67,21);
    part(ECHO, -18,67,15, -14,71,19);
    part(FISSURE, -16,48,17, -9,56,24);
    // Copper jaws clasp the last sliver of an old cracked bell. The
    // surviving shards ring out in succession as the echo breaks free.
    part(VOID, -22,55,3, -9,61,16);
    part(PATINA, -21,52,2, -10,55,12);
    part(TEAL, -17,46,4, -14,52,9);
    part(BELL, -18,47,3, -13,50,4);
    for (int x : new int[]{-23,-12}) {
      part(VOID, x,44,4, x+4,52,9);
      part(PATINA, x-1,42,3, x+4,44,10);
      part(BELL, x-1,40,4, x+3,42,9);
    }
    glow(active ? 0xf0ffff : 0x53e4ec, -17,44,5, -14,46,8);
    part(SOUL, -26,12,24, -10,21,31);
    part(TEAL, -14,21,25, 4,39,35);
    part(VOID, -15,39,24, 5,43,33);
    part(FISSURE, -9,49,24, 4,57,33);
    part(VOID, -7,57,24, 3,61,30);

    // An iron yoke on a narrow folded anvil. The core drops in two strokes
    // and sends a white pulse down the casting groove at the final strike.
    part(TEAL, -8,4,-5, 9,7,8);
    part(VOID, -5,7,-4, 5,12,8);
    part(ECHO, -8,12,-6, 10,14,8);
    part(STEEL, -10,14,-6, 10,16,8);
    part(PATINA, -3,7,-6, 3,12,-4);
    glow(mark, -2,9,-7, 2,11,-6);
    part(VOID, -8,12,8, 11,16,24);
    part(TEAL, -8,16,20, 11,38,24);
    part(VOID, -6,38,17, 10,49,24);
    part(TEAL, -9,56,13, 8,62,24);
    part(VOID, -6,62,11, 6,69,22);
    part(PATINA, -5,69,10, 5,72,23);
    part(VOID, -1,72,11, 5,77,20);
    part(VOID, -9,49,9, 10,56,24);
    part(FISSURE, -8,49,1, 8,57,9);
    part(ECHO, -5,57,3, 6,61,8);
    part(PATINA, -4,53,-2, 5,56,1);
    int strike = Math.round(8*(ramp(.61F,.69F)-ramp(.71F,.80F))
        + 14*(ramp(.8F,.86F)-ramp(.88F,1)));
    part(TEAL, -5,40-strike/2,0, 5,49,8);
    part(FISSURE, -3,40-strike/2,-1, 3,49,0);
    glow(active ? 0xdcffff : 0x0aacda, -1,41-strike/2,-2, 1,45-strike/2,-1);
    part(ECHO, -6,39-strike/2,-3, 6,40-strike/2,8);
    part(ECHO, -4,30-strike,8, 4,49,17);
    if (active && strike>4) glow(annul ? mark : 0xcbffff, -5,30-strike,8, -4,37-strike,11);
    part(VOID, 11,12,11, 36,31,24);
    part(VOID, 10,31,11, 34,49,20);
    part(TEAL, 10,49,9, 32,54,22);
    part(VOID, 17,54,11, 29,61,21);
    part(FISSURE, 23,33,8, 35,48,11);
    part(ECHO, 21,36,9, 23,42,11);
    part(VOID, 8,16,24, 21,27,34);
    part(VOID, -8,16,24, 8,21,35);

    // Thick ribbons of blue glass run down the back. A pulse travels
    // through the fractures each time the core is struck.
    part(ECHO, -40,26,36, -30,51,38);
    part(FISSURE, -28,30,32, -17,44,36);
    part(ECHO, -31,24,36, -24,26,38);
    part(VOID, -40,13,36, -24,23,38);
    part(PATINA, -40,23,36, -31,26,38);
    part(VOID, -24,12,32, -14,24,35);
    for (int i=0; i<6; i++) {
      int x = -36 + (i%3==0 ? 0 : 2);
      int y = 23 + i*4;
      glow(strike>=8 ? 0x87efff : 0x0098ae, x,y,38, x+3,y+4,39);
    }
    part(FISSURE, -9,19,35, 5,32,38);
    part(PATINA, -10,29,38, 7,31,39);
    part(ECHO, -6,22,38, 2,28,40);
    part(VOID, -4,32,35, 5,41,37);
    part(BONE, -3,33,37, -1,40,38);
    part(BONE, 2,33,37, 4,39,38);
    part(FISSURE, 6,17,35, 19,26,38);

    // A cast-iron arch curls towards the player's hand like a crooked hook.
    part(TEAL, 10,12,-1, 23,31,8);
    part(TEAL, 10,31,2, 20,44,8);
    control(VOID, PATINA, -3);
    part(ECHO, 9,44,-4, 22,49,10);
    part(VOID, 13,36,-17, 19,44,2);
    part(BONE, 12,38,-19, 20,42,-17);
    part(TEAL, 10,32,-21, 22,36,-12);
    int pull = Math.round(2*(ramp(0,.10F)-ramp(.18F,.29F)));
    part(STEEL, 15,23-pull,-18, 17,32,-15);
    part(PATINA, 12,32,-22, 20,36,-21);
    part(ECHO, 10,36,-21, 12,42,-16);
    part(ECHO, 20,36,-21, 22,42,-16);
    part(BONE, 10,42,-20, 12,45,-17);
    part(BONE, 20,42,-20, 22,45,-17);
    part(ECHO, 11,20-pull,-20, 21,23-pull,-14);
    part(BONE, 12,19-pull,-19, 20,20-pull,-15);
    glow(annul ? mark : heat, 14,20-pull,-21, 18,23-pull,-20);
    spirits();
  }

  private void spirits() {
    // Stair-step iron teeth alternate with cool sparks. When a donor is
    // accepted a single white crest travels along them, left to right.
    for (int i=0; i<10; i++) {
      int x = -39 + 3*i;
      int y = 20 + 3*Math.min(i,9-i);
      part(i%2==0 ? ECHO : VOID, x,y,0, x+3,y+4,5);
      float light = Math.abs((t-.16F)*18 - i);
      if (active && light < 1.6F && !annul)
        glow(light<.75F ? 0xf5ffff : 0x45f9ff, x,y+4,0, x+3,y+8,5);
      glow(annul ? 0xa74735 : active && light<1.8F ? 0xcfffff : 0x0698af,
          x,y+1,-1, x+3,y+3,0);
    }
  }
}
