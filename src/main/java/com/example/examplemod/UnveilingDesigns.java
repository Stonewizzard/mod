package com.example.examplemod;

/** Fitted selectors at the left, pulls on the right. In reveal mode the mechanism
 * exposes the inscription. The same moving parts close over it when locking.
 * The altar in the middle is the clickable controller, with a lip at y=15. */
final class UnveilingDesigns {
  private static final String ONYX = "workshop/reveal3_onyx", GOLD = "workshop/reveal3_gold",
      GILT = "gold_block", BLUE = "workshop/reveal3_faience", STONE = "cut_sandstone",
      WOOD = "stripped_dark_oak_log", OAK = "stripped_spruce_log", RED = "red_terracotta",
      INK = "polished_blackstone", BRASS = "workshop/reader_brass",
      PAPER = "workshop/reveal3_vellum", HIDE = "workshop/reveal3_hide", GREEN = "dark_prismarine",
      JADE = "workshop/reveal3_jade", ROSE = "workshop/reveal3_rose", SUN = "workshop/reveal3_sun";
  private final WorkshopGeometry m;
  private final int choice, tint;
  private final boolean locking;
  private final float open, pull, time;

  static void build(WorkshopGeometry m, float time, boolean active) {
    var table = new UnveilingDesigns(m, time, active);
    switch (m.design()) {
      case 0 -> table.jackal();
      case 1 -> table.archive();
      case 2 -> table.eclipse();
    }
  }

  private UnveilingDesigns(WorkshopGeometry mesh, float time, boolean active) {
    m = mesh;
    choice = mesh.choice() & 7;
    locking = mesh.choice() >= 8;
    tint = locking ? 0xff8728 : 0x6afdde;
    this.time = time;
    float t = active ? m.progress() : 0;
    pull = ease(t,0,.08F) - ease(t,.18F,.34F);
    float reveal = ease(t,.08F,.44F) - ease(t,.68F,.97F);
    float visible = locking ? 1 - reveal : reveal;
    open = visible < .001F ? 0 : visible;
  }

  private static float ease(float t, float start, float end) {
    float f = Math.clamp((t - start)/(end - start), 0F, 1F);
    return f*f*(3-2*f);
  }

  private void box(String texture, float x,float y,float z, float X,float Y,float Z) {
    m.material(texture);
    m.box(0xffffff, x,y,z, X,Y,Z);
  }

  private void pair(String texture, float x,float y,float z, float X,float Y,float Z) {
    box(texture, x,y,z, X,Y,Z);
    box(texture, -X,y,z, -x,Y,Z);
  }

  private void light(int color, float x,float y,float z, float X,float Y,float Z) {
    m.material("metal");
    m.glow(color, x,y,z, X,Y,Z);
  }

  // The Jackal of the Veil. A crouching onyx guardian framed by its forepaws.
  // The kohl outline remains as the lids part, and the jaws speak over the offering.
  private void jackal() {
    box(INK, -38,0,8, 38,6,23);
    box(ONYX, -37,6,9, 37,12,22);
    box(GOLD, -38,12,9, 38,14,22);
    box(INK, -37,14,9, 37,16,22);
    pair(INK, 8,0,-7, 38,5,8);
    pair(ONYX, 8,5,-6, 36,11,8);
    pair(GOLD, 8,11,-6, 36,13,8);
    pair(BLUE, 8,13,-5, 34,15,8);
    pair(GOLD, 9,3,-8, 11,5,-7);
    pair(ONYX, 10,15,-4, 22,16,8);
    pair(GOLD, 10,8,-7, 11,11,-6);
    pair(GOLD, 21,8,-7, 22,11,-6);
    pair(ONYX, 9,7,-7, 23,8,-6);
    pair(ONYX, 10,6,-7, 12,7,-6);
    pair(ONYX, 20,6,-7, 22,7,-6);
    // Inlaid eye on the work surface, flanked by receding bands of faience.
    box(INK, -8,0,-7, 8,5,8);
    box(BLUE, -8,5,-7, 8,11,8);
    box(GOLD, -8,11,-7, 8,13,8);
    box("workshop/reveal3_eye", -8,13,-8, 8,15,8);
    pair(ONYX, 2,6,-8, 4,10,-7);
    box(GOLD, -2,6,-8, 2,7,-7);
    box(GOLD, -2,9,-8, 2,10,-7);
    light(tint, -2,7,-8, 2,9,-7);
    // Shoulders. The stepped cuffs face the player, catching the light over the paws.
    pair(ONYX, 23,16,10, 37,33,21);
    pair(ONYX, 23,33,11, 34,38,21);
    pair(ONYX, 23,38,13, 31,41,20);
    pair(GOLD, 23,26,8, 37,29,10);
    pair(BLUE, 23,24,8, 37,26,10);
    pair(GOLD, 23,23,8, 37,24,10);
    pair(ONYX, 22,16,8, 23,23,16);
    for (int i=0; i<3; i++) {
      int x=24+4*i;
      pair(ONYX, x,16,8, x+3,20,10);
      pair(GOLD, x,15,-1, x+2,16,1);
      pair(ONYX, x,15,1, x+3,16,7);
    }
    box(ONYX, -22,16,12, 22,29,22);
    pair(BLUE, 18,29,11, 23,39,19);
    pair(GOLD, 20,30,9, 22,39,11);
    pair(ONYX, 18,39,12, 22,43,18);
    pair(GOLD, 12,25,8, 22,29,12);
    pair(BLUE, 6,21,9, 12,26,12);
    pair(GOLD, 6,26,9, 12,29,12);
    box(GOLD, -6,19,9, 6,29,12);
    box("workshop/reveal3_wings", -5,20,8, 5,28,9);
    // High pointed ears, gilt edges and stripes within the ear.
    box(ONYX, -18,29,8, 18,46,23);
    box(ONYX, -15,46,9, 15,49,22);
    box(ONYX, -8,49,10, 8,51,20);
    for (int i=0; i<3; i++) {
      int x=8+2*i, y=49+5*i;
      pair(ONYX, x,y,9, 15,y+5,18-i*2);
      pair(GOLD, x,y,8, x+1,y+5,9);
      if (i<2) pair(BLUE, x+1,y,8, 14,y+5,9);
    }
    // Muzzle and the two raised cheeks, leading down into gold collar plates.
    pair(ONYX, 7,32,3, 18,44,8);
    pair(ONYX, 7,44,3, 14,47,8);
    pair(BLUE, 15,32,2, 18,37,3);
    pair(GOLD, 16,41,2, 18,44,3);
    pair(INK, 9,35,2, 14,37,3);
    pair(INK, 11,33,2, 14,35,3);
    pair(BLUE, 9,32,1, 11,35,2);
    pair(GOLD, 10,33,2, 11,35,3);
    pair(GOLD, 14,32,1, 16,36,2);
    box(ONYX, -7,36,-6, 7,43,8);
    box(INK, -4,39,-8, 4,42,-6);
    box(INK, -3,38,-8, 3,39,-6);
    pair(GOLD, 4,36,-7, 7,37,-6);
    box(GOLD, -1,36,-7, 1,38,-6);
    box(ONYX, -7,43,2, 7,48,8);
    box(GOLD, -3,44,1, 3,48,2);
    box(GOLD, -2,48,3, 2,51,9);
    light(tint, -1,45,0, 1,47,1);
    // Recessed eyes. Golden lids travel along the top, exposing the pupils.
    for (int s : new int[]{-1,1}) {
      int x = 12*s;
      light(open > .45F ? 0xfff4b1 : tint, x-4,38,2, x+4,42,3);
      box(INK, x-1,38,1, x+1,42,2);
      light(0xffefa2, x-1,39,0, x,40,1);
      box(GOLD, x-4,40+2*open,0, x+4,43+2*open,1);
      box(ONYX, x-4,43+2*open,0, x+4,44+2*open,3);
      box(BLUE, x-4,37,1, x+4,38,3);
    }
    float jaw=34-2*open;
    box(ONYX, -7,jaw,-4, 7,jaw+2,8);
    box(GOLD, -5,jaw,-5, 5,jaw+1,-4);
    if (open > 0) {
      light(tint, -4,jaw+2,1, 4,36,8);
      pair(STONE, 4,jaw+2,-3, 6,36,-1);
      // The shadow's breath breaks into paired rising glyphs above the tablet.
      for (int i=0; i<4; i++) {
        float f=(time*.05F+i*.25F)%1;
        float y=23+10*f;
        float x=2+2*(float)Math.sin(f*Math.PI);
        light(tint, x,y,-6, x+open,y+open,-5);
        light(tint, -x-open,y,-6, -x,y+open,-5);
      }
    }
    // The left stele has eight readable slots. Pull the ankh on the right.
    box(ONYX, -22,16,-2, -10,31,8);
    box(GOLD, -22,30,-4, -10,31,-2);
    box(GOLD, -22,16,-4, -10,18,-2);
    box("workshop/reveal3_cartouche", -22,18,-4, -10,30,-2);
    for (int i=0; i<8; i++) {
      int x=-18+3*(i%2), y=27-3*(i/2);
      if (choice==i) light(tint, x,y,-6, x+1,y+2,-4);
      else box(INK, x,y,-6, x+1,y+2,-4);
    }
    box(ONYX, 11,16,3, 21,31,8);
    float h=30-2*pull;
    box(GOLD, 14,h-1,-3, 18,31,3);
    box(GOLD, 12,h-2,-6, 20,h,-3);
    box(GOLD, 12,h-6,-6, 14,h-2,-3);
    box(GOLD, 18,h-6,-6, 20,h-2,-3);
    box(GOLD, 10,h-8,-6, 22,h-6,-3);
    box(GOLD, 15,h-12,-6, 17,h-8,-3);
    light(tint, 15,h-8,-7, 17,h-6,-6);
  }

  // Scribe's Archive. A star chart hangs from the open case. The bottom
  // roller travels down two hide straps, revealing the lost half of the map.
  private void archive() {
    // A wooden trestle and broad plank desktop with a leather writing pad.
    pair(WOOD, 25,0,-6, 36,3,21);
    pair(OAK, 27,3,-4, 34,10,2);
    pair(WOOD, 27,3,13, 34,10,19);
    pair(BRASS, 27,7,-5, 34,9,-4);
    pair(WOOD, 20,7,0, 27,10,2);
    pair(WOOD, 10,0,-2, 16,10,8);
    pair(WOOD, 8,10,-6, 38,13,8);
    box(WOOD, -38,10,8, 38,13,22);
    pair(OAK, 8,13,-7, 39,15,8);
    box(OAK, -39,13,8, 39,15,23);
    box(WOOD, -8,0,-3, 8,10,8);
    box(OAK, -8,10,-6, 8,13,8);
    box(HIDE, -8,13,-8, 8,15,8);
    box(BRASS, -4,8,-5, 4,10,-3);
    box(HIDE, -3,3,-6, 3,8,-3);
    light(tint, -1,4,-7, 1,7,-6);
    // Tall walnut back, headboard and two slots for the scroll pins.
    box(WOOD, -13,15,16, 13,58,23);
    box(OAK, -10,58,15, 10,61,23);
    pair(WOOD, 13,15,10, 16,57,23);
    pair(BRASS, 13,55,9, 16,58,10);
    pair(HIDE, 10,19,11, 13,55,16);
    pair(OAK, 13,33,6, 16,47,10);
    pair(BRASS, 13,34,4, 16,37,6);
    pair(BRASS, 13,43,4, 16,46,6);
    pair(HIDE, 13,37,4, 16,43,6);
    box("workshop/reveal3_script", -8,20,15, 8,36,16);
    box("workshop/reveal3_atlas", -8,42,6, 8,58,10);
    pair(PAPER, 8,42,8, 10,58,10);
    box(OAK, -13,58,8, 13,60,12);
    box(PAPER, -11,60,8, 11,63,11);
    pair(BRASS, 11,59,12, 13,60,16);
    box(BRASS, -5,58,5, 5,60,8);
    box(BRASS, -2,59,4, 2,61,5);
    // Gold spine clasps and relief star that catches the first light.
    light(tint, -1,58,4, 1,59,5);
    float y = 42-14*open;
    if (open > 0) {
      box(PAPER, -10,y,8, 10,42,10);
      for (int i=0; i<5; i++) {
        int row = 40-i*2;
        if (row < y) break;
        int width = i%2==0 ? 8 : 5;
        light(locking ? 0xed7b2a : 0x287570, -width,row,7, -2,row+1,8);
        light(locking ? 0xed7b2a : 0x287570, 2,row,7, width,row+1,8);
      }
    }
    pair(OAK, 8,y-4,8, 13,y-1,10);
    pair(BRASS, 10,y-4,10, 13,y-1,11);
    pair(PAPER, 2,y-5,8, 8,y,13);
    box(BRASS, -2,y-5,9, 2,y,13);
    light(tint, -1,y-4,8, 1,y-2,9);
    // A wax candle, a stack of bound ledgers and the left-hand index drawers.
    box(WOOD, -35,15,8, -16,19,21);
    box(HIDE, -34,19,8, -17,21,21);
    box(PAPER, -33,21,9, -18,26,21);
    box(HIDE, -34,26,8, -17,28,21);
    box(GREEN, -37,28,8, -20,30,19);
    box(PAPER, -36,30,9, -21,33,19);
    box(GREEN, -37,33,8, -20,35,19);
    box(BRASS, -34,35,10, -24,37,18);
    box("bone_block_side", -32,37,11, -26,42,17);
    box("bone_block_side", -33,39,10, -32,42,14);
    box(INK, -30,42,13, -29,44,14);
    light(0xffa129, -31,44,12, -27,46,16);
    light(0xffecc3, -30,46,13, -28,47+(int)(time/3)%2,15);
    box(WOOD, -23,15,1, -9,30,8);
    box(OAK, -24,30,-3, -8,32,8);
    box(BRASS, -24,15,-4, -8,17,1);
    for (int i=0; i<8; i++) {
      int x=-23+(i%4)*4, b=23-(i/4)*6;
      box(i%3==0 ? WOOD : OAK, x,b,-3, x+3,b+6,1);
      if (i==choice) light(tint, x,b+2,-6, x+2,b+4,-3);
      else box(BRASS, x,b+2,-6, x+2,b+4,-3);
    }
    // A vermilion seal with a moving grip on the right. The setting doubles
    // as an inkwell for the enormous kingfisher feather behind the desk.
    box(WOOD, 10,15,-6, 22,17,8);
    box(HIDE, 11,17,-4, 21,18,5);
    float press = 3*pull;
    box(BRASS, 12,21-press,-4, 20,23-press,5);
    box(RED, 13,23-press,-3, 19,26-press,4);
    box(WOOD, 14,26-press,-2, 18,29-press,3);
    box(RED, 12,29-press,-4, 20,32-press,5);
    box(GOLD, 15,24-press,-4, 17,26-press,-3);
    box(BRASS, 20,21-press,1, 22,23-press,5);
    if (open>.05F && press==0) {
      // A short line of fresh writing appears in the press under the seal.
      light(tint, 13,18,-3, 13+open*6,18+.5F*open,3);
    }
    box(BRASS, 21,17,5, 22,23,8);
    box(INK, 23,15,8, 35,18,21);
    box(GREEN, 22,18,8, 36,25,22);
    box(BRASS, 24,25,10, 34,27,20);
    box(INK, 25,27,11, 33,28,19);
    box(PAPER, 28,28,14, 30,32,16);
    box(PAPER, 26,32,14, 30,33,16);
    for (int i=0; i<6; i++) {
      int x=26-i*2, h=33+i*5;
      int w=i==0 ? 4 : i==5 ? 2 : i>=3 ? 22-x : 6;
      box(PAPER, x,h,13, x+2,h+5,16);
      if (i<5) box(PAPER, x-2,h+4,16, x+1,h+5,17);
      box(GREEN, x,h,16, x+w+2,h+4,18);
      box("workshop/reveal3_plume", x+2,h,12, x+w+2,h+4,16);
      box(PAPER, x,h,11, x+2,h+5,13);
      if (i<4) box("workshop/reveal3_plume", x-4,h+1,12, x,h+5,16);
    }
    // A few uncut pages under the register.
    box("workshop/reveal3_atlas", -36,15,-5, -24,16,6);
    box(PAPER, 25,15,-4, 37,16,7);
  }

  // Sun Gate. Two halves of an eclipse slide outward on a runner between
  // the towers, letting the gold of the sun fall directly onto the relic.
  private void eclipse() {
    box(INK, -39,0,8, 39,5,23);
    pair(INK, 8,0,-6, 39,5,8);
    pair(ROSE, 8,5,-3, 37,8,8);
    pair(INK, 24,5,-4, 35,7,-3);
    pair(GOLD, 26,7,-4, 33,8,-3);
    pair(INK, 30,8,-3, 34,10,-1);
    pair(GOLD, 9,5,-4, 14,7,-3);
    pair(ROSE, 27,10,1, 32,12,4);
    pair(INK, 25,13,6, 32,15,8);
    pair(GOLD, 26,15,6, 31,16,8);
    box(ROSE, -37,5,8, 37,8,22);
    pair(JADE, 8,8,-1, 35,10,8);
    pair(GOLD, 10,10,-1, 22,11,0);
    pair(JADE, 11,12,0, 21,13,2);
    pair(INK, 11,14,1, 21,16,4);
    box(JADE, -35,8,8, 35,10,22);
    box(INK, -8,0,-6, 8,5,8);
    box(ROSE, -8,5,-3, 8,8,8);
    box(INK, -8,8,-6, 8,11,8);
    box(JADE, -8,11,-7, 8,14,8);
    box("workshop/reveal3_seal", -8,14,-8, 8,15,8);
    // Carved fan of stairs reaching towards the sun. The work surface
    // overhangs the middle step, leaving the offering visible from either side.
    box(STONE, -8,5,-6, 8,8,-3);
    box(GOLD, -5,10,-7, 5,11,-6);
    light(tint, -2,12,-8, 2,14,-7);
    pair(STONE, 8,10,0, 24,12,8);
    pair(ROSE, 8,12,2, 24,14,8);
    pair(GOLD, 8,14,4, 24,16,8);
    pair(STONE, 24,10,4, 33,13,8);
    box(ROSE, -33,10,8, 33,14,22);
    box(STONE, -20,14,10, 20,16,21);
    // Two distant pylons of red stone carry the bronze tracery.
    pair(ROSE, 20,14,9, 38,19,23);
    pair(GOLD, 21,19,9, 37,20,23);
    pair(ROSE, 22,20,10, 36,29,22);
    pair(JADE, 22,29,9, 36,32,23);
    pair(STONE, 24,32,11, 35,42,21);
    pair(JADE, 25,32,9, 33,42,11);
    pair(ROSE, 21,42,10, 38,45,22);
    pair(GOLD, 22,45,10, 37,46,22);
    pair(ROSE, 25,46,12, 34,48,20);
    pair(ROSE, 27,32,8, 31,38,9);
    pair(GOLD, 28,38,8, 30,41,9);
    pair(JADE, 25,20,9, 33,29,10);
    pair(GOLD, 27,21,8, 31,27,9);
    box(INK, -24,36,16, 24,42,20);
    pair(GOLD, 20,38,14, 24,40,16);
    // A sun of lapidary gold with stepped flame tips.
    box(SUN, -15,32,9, 15,48,16);
    box(SUN, -10,26,10, 10,32,16);
    box(SUN, -10,48,10, 10,54,16);
    box(GOLD, -6,54,10, 6,58,15);
    box(SUN, -3,58,10, 3,64,14);
    box(GOLD, -5,22,11, 5,26,15);
    box(SUN, -2,18,11, 2,22,14);
    pair(GOLD, 15,35,10, 19,44,15);
    pair(SUN, 19,37,11, 23,42,14);
    pair(GOLD, 10,48,11, 15,52,14);
    pair(SUN, 15,50,11, 18,55,14);
    pair(SUN, 14,28,11, 17,32,14);
    pair(GOLD, 10,28,11, 14,32,14);
    // A further pair of narrow rays shines through the gap in the gate.
    box(GILT, -3,48,7, 3,54,10);
    box(GOLD, -2,54,6, 2,58,10);
    box(SUN, -1,58,6, 1,60,10);
    box(GOLD, -8,32,8, 8,48,9);
    box("workshop/reveal3_seal", -8,32,7, 8,48,8);
    // The lip hidden below the sun carries both lunar shutters. Use the same
    // moving seam for both edges, even at fractional tick positions.
    pair(INK, 4,33,6, 21,35,7);
    pair(INK, 19,33,7, 21,35,11);
    pair(BRASS, 19,33,11, 21,37,14);
    pair(GOLD, 17,34,8, 19,35,11);
    float aperture = 12*open;
    for (int s : new int[]{-1,1}) {
      float x=s*(aperture+4);
      float seam = x+s*4;
      box(INK, x-4,33,2, x+4,47,6);
      box(s<0 ? "workshop/reveal3_wane" : "workshop/reveal3_wax", x-4,33,0, x+4,47,2);
      box(ONYX, Math.min(seam,seam+s*2),36,1, Math.max(seam,seam+s*2),44,5);
      float local = s*(aperture+2.5F);
      box(ONYX, local-2.5F,32,1, local+2.5F,33,5);
      box(ONYX, local-2.5F,47,1, local+2.5F,48,5);
    }
    if (open > 0) {
      float beam = 2*open;
      light(0xffd64e, -beam,22,6, beam,40,7);
      light(0xfff3bb, -open,22,5, open,40,6);
      for (int i=0; i<4; i++) {
        float y = 19+((time*.27F+i*3)%10);
        light(0xffed9d, -4,y,2, -4+open,y+open,3);
        light(0xffed9d, 4-open,y,2, 4,y+open,3);
      }
    }
    // Offer selector on a hewn pillar. Its eight notches catch the light in order.
    box(ROSE, -22,16,2, -10,20,8);
    box(STONE, -21,20,2, -11,28,8);
    box(JADE, -23,28,0, -9,31,8);
    box(GOLD, -20,31,2, -12,32,7);
    box(JADE, -22,18,-2, -10,28,2);
    box(GOLD, -18,21,-4, -14,25,-2);
    box(SUN, -17,22,-5, -15,24,-4);
    for (int i=0; i<8; i++) {
      int x = i<3 ? -21+i*4 : i<=4 ? -13 : i==5 ? -17 : -21;
      int y = i<3 ? 26 : i==3 || i==7 ? 22 : 18;
      if (i==choice) light(tint, x,y,-4, x+2,y+2,-2);
      else box(INK, x,y,-4, x+2,y+2,-2);
    }
    // A slotted stone bolt descends beneath the opposite lintel.
    box(ROSE, 10,16,2, 22,20,8);
    box(STONE, 11,20,2, 21,28,8);
    box(JADE, 9,28,0, 23,31,8);
    box(GOLD, 12,31,2, 20,32,7);
    box(INK, 13,19,-1, 19,28,2);
    float lift = 3*pull;
    box(GOLD, 14,21-lift,-4, 18,27-lift,-1);
    box(INK, 10,22-lift,-6, 22,26-lift,-4);
    box(GOLD, 10,22-lift,-7, 12,26-lift,-6);
    box(GOLD, 20,22-lift,-7, 22,26-lift,-6);
    box(GOLD, 10,21-lift,-5, 12,22-lift,-4);
    box(GOLD, 20,21-lift,-5, 22,22-lift,-4);
    box(GOLD, 15,23-lift,-7, 17,25-lift,-6);
  }
}
