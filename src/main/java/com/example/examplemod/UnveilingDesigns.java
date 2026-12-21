package com.example.examplemod;

/** Fitted selectors at the left, pulls on the right. In reveal mode the mechanism
 * exposes the inscription. The same moving parts close over it when locking.
 * The altar in the middle is the clickable controller, with a lip at y=15. */
public final class UnveilingDesigns {
  // Tip of the archive's wick, in model pixels from the controller's bottom center.
  static final float WICK_X = -29.5F, WICK_Y = 46, WICK_Z = 13.5F;

  private static final String GOLD = "workshop/reveal3_gold", BRASS = "workshop/reader_brass",
      WOOD = "stripped_dark_oak_log", OAK = "stripped_spruce_log", RED = "red_terracotta",
      INK = "polished_blackstone", PAPER = "workshop/reveal3_vellum", HIDE = "workshop/reveal3_hide",
      GREEN = "dark_prismarine", TEAL = "workshop/reveal3_plume", MOSS = "workshop/reveal3_jade",
      VINE = "workshop/scribe4_vine", VIOLET = "workshop/scribe4_violet", EDGE = "workshop/scribe4_edges",
      CHERRY = "workshop/scribe4_cherry", CLOTH = "workshop/scribe4_cloth";
  private final WorkshopGeometry m;
  private final int choice, tint;
  private final boolean locking;
  private final float open, pull, time;

  // Confirmation has already applied the selected operation. Revealing the
  // last hidden roll after a lock leaves no next action, so the idle map
  // will be furled. Derive this on both sides without changing the save.
  public static boolean revealAfterLock(WorkshopBlockEntity be) {
    var p = be.process();
    return be.kind() == WorkshopKind.UNVEILER && be.layout() == 1 && be.design() == 1
        && p.phase == WorkshopProcess.TREAT && p.choice < 8 && !ComponentWork.locked(p.target).isEmpty();
  }

  static void build(WorkshopGeometry m, float time, boolean active, boolean revealAfterLock) {
    var table = new UnveilingDesigns(m, time, active);
    switch (m.design()) {
      case 0 -> table.folio();
      case 1 -> table.archive(active ? m.progress() : 0, revealAfterLock);
      case 2 -> table.library();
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

  // Illuminator's Folio. A two-page miniature in a gilt leather binding.
  // The loose violet quill writes under the miniature. Locking erases the
  // running ink as the clasp descends onto the binding.
  private void folio() {
    // Pair of open trestles supporting a writing desk. A long purple
    // hanging with gold thread identifies the bare spot for the relic.
    pair(WOOD, 18,0,-5, 34,2,21);
    pair(CHERRY, 20,2,-3, 32,4,19);
    pair(GOLD, 22,4,-2, 30,5,18);
    pair(CHERRY, 23,5,-1, 29,10,17);
    pair(WOOD, 18,8,-1, 23,10,17);
    pair(WOOD, 29,8,-1, 34,10,17);
    pair(WOOD, 8,10,-6, 39,12,22);
    pair(CHERRY, 8,12,-8, 40,14,24);
    pair(BRASS, 9,11,-7, 23,12,-6);
    pair(GOLD, 32,11,-7, 38,12,-6);
    pair(WOOD, 8,14,-7, 38,15,23);
    box(WOOD, -8,10,-4, 8,13,22);
    box(VIOLET, -8,13,8, 8,15,23);
    box(CLOTH, -8,13,-8, 8,15,8);
    box(VIOLET, -8,6,-7, 8,13,-4);
    box(VIOLET, -6,4,-7, 6,6,-4);
    box(VIOLET, -4,2,-7, 4,4,-4);
    pair(GOLD, 6,6,-8, 7,13,-7);
    pair(GOLD, 4,4,-8, 6,6,-7);
    pair(GOLD, 2,2,-8, 4,4,-7);
    box(GOLD, -2,1,-7, 2,2,-5);
    light(tint, -1,6,-8, 1,10,-7);

    // The old lectern, wide at the foot and stepped up behind the spine.
    box(CHERRY, -22,15,9, 22,18,21);
    box(BRASS, -17,18,10, 17,19,20);
    box(WOOD, -12,19,11, 12,25,20);
    box(CHERRY, -20,25,9, 20,27,22);
    box(WOOD, -23,27,9, 23,29,22);
    box(VINE, -8,20,10, 8,24,11);
    pair(GOLD, 9,20,10, 11,24,11);
    pair(BRASS, 12,22,12, 15,25,18);
    pair(CHERRY, 12,24,11, 17,25,12);
    pair(VIOLET, 2,29,15, 23,57,21);
    pair(GOLD, 20,31,14, 23,56,15);
    pair(BRASS, 18,57,16, 23,59,21);
    pair(CHERRY, 2,57,16, 18,59,21);
    pair(EDGE, 2,31,11, 20,57,15);
    pair(PAPER, 2,31,9, 18,39,11);
    pair(EDGE, 18,31,10, 20,56,11);
    pair(PAPER, 2,55,10, 18,57,11);
    // A raised gutter between the two halves, and gilded caps on the corners.
    box(WOOD, -2,29,14, 2,59,21);
    box(CHERRY, -2,30,11, 2,59,14);
    box(BRASS, -1,32,10, 1,59,11);
    pair(BRASS, 2,29,9, 23,31,15);
    pair(CHERRY, 4,57,13, 16,59,16);
    pair(GOLD, 19,54,9, 23,57,10);
    pair(GOLD, 20,53,10, 23,57,14);
    pair(GOLD, 17,56,9, 19,57,10);
    pair(GOLD, 20,31,10, 23,34,14);
    pair(CHERRY, 2,31,8, 18,32,9);
    pair(GOLD, 18,31,8, 22,33,10);
    pair(GOLD, 19,32,7, 22,33,8);
    box("workshop/scribe4_heron", -18,39,9, -2,55,11);
    box("workshop/scribe4_vellum", 2,39,9, 18,55,11);
    // The bookmark's top jewel catches light as the stroke is completed.
    box(VIOLET, -5,59,11, 5,61,19);
    box(BRASS, -3,61,12, 3,63,18);
    box(GOLD, -2,63,13, 2,64,17);
    box(CHERRY, -3,54,8, 3,58,9);
    box(GOLD, -2,58,5, 2,61,8);
    box(BRASS, -2,58,8, 2,61,10);
    box(BRASS, -2,59,10, 2,61,11);
    light(tint, -1,58,4, 1,60,5);
    box(GOLD, -1,55,7, 1,58,8);
    box(RED, -2,46,7, 2,55,8);
    box(GOLD, -2,44,7, 2,46,8);

    // A violet quill dragged along the rule. Every stroke uses the choice
    // for its ascenders, so each of the selector ribbons has a signature.
    int ink = locking ? 0xff7c24 : 0x078678;
    box(BRASS, -18,33,8, 18,34,9);
    float tip = Math.round((-16+30*open)*16)/16F;
    for (int i=0; i<2; i++) {
      int x = i==0 ? -16 : 3;
      if (tip>x) light(ink, x,34,8, Math.min(x+13,tip),35,9);
      for (int j=0; j<4; j++) {
        int a=x+j*3;
        int h=1 + (((choice >> (j % 3)) + i + j) & 1);
        if (tip>=a+2) light(ink, a,35,8, a+2,35+h,9);
      }
    }
    box(INK, tip,33,6, tip+1,36,8);
    for (int i=0; i<6; i++) {
      float x=tip+1+i;
      int y=35+i*2;
      box(i<2 ? GOLD : PAPER, x,y,4, x+1,y+2,7);
      if (i>0) box(VIOLET, x+1,y,5, x+1+(i<4?4:2),y+2,7);
      if (i>1) box(VIOLET, x-2,y+1,4, x,y+2,7);
    }

    // Slender sticks with unequal wax levels at the ends of the desk.
    for (int s : new int[]{-1,1}) {
      int x = s*31, h = s<0 ? 34 : 31;
      box(BRASS, x-6,15,8, x+6,17,20);
      box(GOLD, x-4,17,10, x+4,19,18);
      box(BRASS, x-2,19,12, x+2,h-5,16);
      box(GOLD, x-5,h-5,9, x+5,h-3,19);
      box("bone_block_side", x-3,h-3,11, x+3,h+6,17);
      box("bone_block_side", x-2,h+2,10, x,h+6,11);
      box(INK, x-1,h+6,13, x,h+8,14);
      light(0xff922f,x-2,h+8,12,x+2,h+10,16);
      light(0xffe5a3,x-1,h+10,13,x+1,h+12+(int)(time/4+s)%2,15);
      box(PAPER, x-5,15,-5, x+5,16,6);
    }
    // Four slim volumes, each with two ribbons and a gilt headband.
    box(WOOD, -24,15,-6, -8,16,8);
    for (int k=0; k<4; k++) {
      int y=16+4*k;
      String leather=k%2==0 ? VIOLET : HIDE;
      box(leather, -24,y,-5, -8,y+1,8);
      box(EDGE, -23,y+1,-4, -9,y+3,8);
      box(leather, -24,y+3,-5, -8,y+4,8);
      for (int j=0; j<2; j++) {
        int x=-21+j*7;
        if (k*2+j==choice) light(tint, x,y+1,-6, x+3,y+3,-4);
        else box(BRASS, x,y+1,-6, x+3,y+3,-4);
      }
    }
    // A brass clasp on a purple leather loop. The paperweight on the
    // base nearly meets the clasp when the player pulls it down.
    box(VIOLET, 9,15,-6, 23,17,8);
    box(GOLD, 12,17,-3, 20,18,4);
    box(WOOD, 10,17,5, 22,32,8);
    float y=30-3*pull;
    box(VIOLET, 14,y-1,-1, 18,32,5);
    box(BRASS, 11,y-3,-4, 21,y,-1);
    box(GOLD, 11,y-6,-4, 13,y-3,-1);
    box(GOLD, 19,y-6,-4, 21,y-3,-1);
    box(BRASS, 10,y-8,-5, 22,y-6,0);
    light(tint, 14,y-8,-6, 18,y-6,-5);
  }

  private void archiveCandle() {
    // Brass saucer on the ledgers. The drips cling to the wax. Only the
    // vanilla flame particle moves, so the wick has a steady outline.
    box(BRASS, -33,35,10, -26,36,17);
    box(BRASS, -34,36,9, -25,37,18);
    String wax = "workshop/archive_wax";
    box(wax, -32,37,11, -27,44,16);
    box(wax, -32,41,10, -31,44,11);
    box(wax, -31,43,10, -30,44,11);
    box(wax, -27,42,14, -26,44,15);
    float x = WICK_X - .5F, z = WICK_Z - .5F;
    box(INK, x,WICK_Y-2,z, x+1,WICK_Y-1,z+1);
    light(0xffa341, x,WICK_Y-1,z, x+1,WICK_Y,z+1);
  }

  // The selected tab slides clear of its neighbours before crossing the pad.
  // The lens meets it partway, keeping even the last offer and the full jade
  // handle in the selector block. Only the lens and its reflection rise.
  private void archiveLens(float t) {
    box(HIDE, -24,15,-6, -8,16,7);
    box(WOOD, -24,15,-7, -8,16,-6);
    for (int i=0; i<8; i++) {
      int x=-24+2*i;
      if (i!=choice) box(BRASS, x,16,-7, x+1,17,-6);
    }
    float reach = ease(t,.05F,.24F) - ease(t,.40F,.61F);
    float slide = ease(t,.13F,.24F) - ease(t,.40F,.52F);
    float focus = ease(t,.24F,.29F) - ease(t,.36F,.40F);
    float rise = 6*(ease(t,0,.16F) - ease(t,.46F,.64F)) - 3*focus;
    float dx = choice*.25F - 1;
    float tab = -23 + 2*choice;
    float x = tab + (-18.5F+dx-tab)*slide;
    float z = -6 + 3*reach;
    light(tint, x-1,16,z-1, x+1,17,z+1);
    new Lens(m, dx*reach, rise, -3.5F*reach).draw();
    if (focus > 0) {
      // Magnified image of the selected mark on the crown of the glass.
      float r = 1.5F*focus;
      light(tint, x-r,18+rise,z-r, x+r,18.25F+rise,z+r);
    }
  }

  private record Lens(WorkshopGeometry m, float dx, float dy, float dz) {
    private void box(String texture, float x,float y,float z, float X,float Y,float Z) {
      m.material(texture);
      m.box(0xffffff, x+dx,y+dy,z+dz, X+dx,Y+dy,Z+dz);
    }

    private void box(int color, float x,float y,float z, float X,float Y,float Z) {
      m.material("metal");
      m.box(color, x+dx,y+dy,z+dz, X+dx,Y+dy,Z+dz);
    }

    private void draw() {
      // The small corner steps join each side of the bezel to the next.
      lensRim(BRASS,16,16.75F);
      lensRim(GOLD,16.75F,17.5F);

      // Let the glass rise just above the lip, with the reflection on its crown.
      box("workshop/archive_lens", -21,16,-2, -16,18,3);
      box(0x61b5ca, -20,16,-2.75F, -17,17.75F,-2);
      box(0x397796, -20,16,3, -17,17.75F,3.75F);
      box(0x4588a4, -21.75F,16,-1, -21,17.75F,2);
      box(0x6dc2d7, -16,16,-1, -15.25F,17.75F,2);

      // The jade grip points toward the operator and stops one pixel short of the ticks.
      box(BRASS, -15,16,-2, -14,17.5F,-1);
      box(GOLD, -14,16,-2.5F, -13.5F,17.75F,-.5F);
      for (int i=0; i<4; i++) {
        float z = -2.5F - i*.375F;
        box("workshop/reveal3_onyx", -13.5F+i,16,z, -12.5F+i,16.5F,z+1.5F);
        box(MOSS, -13.5F+i,16.5F,z, -12.5F+i,17.5F,z+1.5F);
      }
      box(GOLD, -9.5F,16,-4, -8.75F,17.75F,-2);
    }

    private void lensRim(String rim, float y, float top) {
      box(rim, -20,y,-4, -17,top,-2.75F);
      box(rim, -20,y,3.75F, -17,top,5);
      box(rim, -23,y,-1, -21.75F,top,2);
      box(rim, -15.25F,y,-1, -14,top,2);
      for (float z : new float[]{-2.5F,3}) {
        box(rim, -21.5F,y,z, -21,top,z+.5F);
        box(rim, -16,y,z, -15.5F,top,z+.5F);
      }
      for (int z : new int[]{-3,3}) {
        box(rim, -21,y,z, -20,top,z+1);
        box(rim, -17,y,z, -16,top,z+1);
      }
      for (int z : new int[]{-2,2}) {
        box(rim, -22,y,z, -21,top,z+1);
        box(rim, -16,y,z, -15,top,z+1);
      }
    }
  }

  // The lacquered seal presses down over the red pad. Stepped corners
  // keep the circular die and the turned grip readable at block scale.
  private void stampBand(String material, float y, int radius, int cut, int height) {
    int end = radius-cut;
    box(material, 16-end,y,-radius, 16+end,y+height,radius);
    box(material, 16-radius,y,-end, 16-end,y+height,end);
    box(material, 16+end,y,-end, 16+radius,y+height,end);
  }

  private void archiveStamp(float t) {
    box(WOOD, 10,15,-6, 22,17,8);
    box(HIDE, 11,17,-4, 21,18,5);
    // The die meets the wax, then flattens it. The rim spreads beyond
    // the brass foot, so contact is visible even from eye level.
    float strike = locking ? .60F : .46F;
    float release = locking ? .79F : .56F;
    float lift = ease(t,strike-.22F,strike-.10F);
    float down = ease(t,strike-.10F,strike);
    float up = ease(t,release,release+.12F);
    float wax = ease(t,.29F,.37F) - ease(t,release+.12F,.98F);
    float base = 21 + 3*(lift-down) - 2.5F*(down-up);
    if (wax > 0) {
      float squashed = Math.clamp((5.5F*down-4.75F)/.75F, 0F, 1F);
      float r = (2.5F + 2*squashed)*wax;
      float h = Math.min(base, 18 + (1.25F-.75F*squashed)*wax);
      light(tint, 16-r*.7F,18,-r, 16+r*.7F,h,r);
      light(tint, 16-r,18,-r*.7F, 16-r*.7F,h,r*.7F);
      light(tint, 16+r*.7F,18,-r*.7F, 16+r,h,r*.7F);
    }
    stampBand(GOLD, base,4,1,1);
    stampBand(BRASS, base+1,4,1,1);
    stampBand(GOLD, base+2,3,1,1);
    stampBand(CHERRY, base+3,2,1,2);
    stampBand(BRASS, base+5,2,1,1);
    stampBand(CHERRY, base+6,3,1,1);
    stampBand(RED, base+7,4,2,3);
    stampBand(CHERRY, base+10,3,1,1);
    box(BRASS, 20,base,1, 22,base+2,5);
    box(BRASS, 21,17,5, 22,Math.max(23,base+2),8);
  }

  // Cartographer's Archive. A treasure map hangs from the open case. The bottom
  // roller travels down two hide straps, revealing the lost half of the map.
  private void archive(float t, boolean revealAfterLock) {
    // The selector shows the next choice. The lamps only warm during a
    // confirmed lock and return to jade before the selector resets.
    float warmth = ease(t,0,.12F) - ease(t,.86F,.98F);
    int lamp = net.minecraft.util.ARGB.srgbLerp(warmth, 0x6afdde, tint);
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
    pair(BRASS, 8,12,-7, 25,13,-6);
    pair(HIDE, 25,10,-7, 36,13,-6);
    pair(BRASS, 25,10,-8, 27,13,-7);
    pair(BRASS, 34,10,-8, 36,13,-7);
    box(WOOD, -8,0,-3, 8,10,8);
    box(OAK, -8,10,-6, 8,13,8);
    box(HIDE, -8,13,-8, 8,15,8);
    box(BRASS, -4,8,-5, 4,10,-3);
    box(HIDE, -3,3,-6, 3,8,-3);
    light(lamp, -1,4,-7, 1,7,-6);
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
    box(PAPER, -8,42,6.25F, 8,58,10);
    box("workshop/reveal3_atlas", -8,42,6, 8,58,6.25F);
    pair(PAPER, 8,42,8, 10,58,10);
    box(OAK, -13,58,8, 13,60,12);
    box(PAPER, -11,60,8, 11,63,11);
    pair(BRASS, 11,59,12, 13,60,16);
    box(BRASS, -5,58,5, 5,60,8);
    box(BRASS, -2,59,4, 2,61,5);
    // Gold spine clasps and relief star that catches the first light.
    light(lamp, -1,58,4, 1,59,5);
    // A reveal pays out the route after stamping. A lock gathers the
    // parchment first and keeps it furled when the stamp lets go.
    float open = locking ? 1-ease(t,.22F,.56F)
        : revealAfterLock ? ease(t,.46F,.69F)-ease(t,.79F,.98F) : ease(t,.46F,.83F);
    float y = 42-14*open;
    if (open > 0) {
      box(PAPER, -10,y,9, 10,42,11);
      // A broken ink line runs from the coast to a cross, one dash
      // at a time as the lower roller pays out the second sheet.
      int[] trail = {-6,-5,-3,-2,0,0};
      for (int i=0; i<trail.length; i++) {
        int row = 41-i;
        if (row < y) break;
        int x=trail[i];
        light(0x16857d, x,row,8, x+2,row+1,9);
      }
      for (int i=0; i<5; i++) {
        int row = 35-i;
        if (row < y) break;
        int dx=Math.abs(2-i);
        light(0xe43826, 4-dx,row,8, 5-dx,row+1,9);
        if (dx>0) light(0xe43826, 4+dx,row,8, 5+dx,row+1,9);
      }
      if (y <= 34) {
        box(MOSS, -10,32+Math.max(0,y-32),8, -8,36,9);
        box(GREEN, -8,33+Math.max(0,y-33),8, -6,35,9);
      }
      if (y <= 31) {
        box(MOSS, -10,y,8, -6,32,9);
        box(GREEN, -6,y,8, -2,32,9);
      }
    }
    pair(OAK, 8,y-4,8, 13,y-1,10);
    pair(BRASS, 10,y-4,10, 13,y-1,11);
    pair(PAPER, 2,y-5,8, 8,y,13);
    box(BRASS, -2,y-5,9, 2,y,13);
    light(lamp, -1,y-4,8, 1,y-2,9);
    // A wax candle, a stack of bound ledgers and the left-hand reading glass.
    box(WOOD, -35,15,8, -16,19,21);
    box(HIDE, -34,19,8, -17,21,21);
    box(EDGE, -33,21,9, -18,26,21);
    box(HIDE, -34,26,8, -17,28,21);
    box(MOSS, -37,28,8, -20,30,19);
    box(EDGE, -36,30,9, -21,33,19);
    box(GREEN, -37,33,8, -20,35,19);
    box(HIDE, -31,21,8, -28,26,9);

    box(GREEN, -34,30,8, -32,33,9);
    box(GREEN, -28,30,8, -26,33,9);
    archiveCandle();
    archiveLens(t);
    archiveStamp(t);

    // Inkwell and kingfisher feather.
    box(INK, 23,15,8, 35,18,21);
    box(GREEN, 22,18,10, 36,25,22);
    box(BRASS, 24,25,10, 34,27,20);
    box(MOSS, 25,20,9, 33,24,10);
    box(BRASS, 27,21,8, 31,23,9);
    box(INK, 25,27,11, 33,28,19);
    box(PAPER, 28,28,14, 30,32,16);
    // The leading edge is unbroken. The shorter rear barbs have
    // cutouts between them, like a quill trimmed for writing.
    for (int i=0; i<15; i++) {
      int x = 28-Math.min(12,i), h = 32+2*i;
      int left = switch (i) {
        case 0,14 -> 0;
        case 1,9,13 -> 1;
        case 2,8,12 -> 2;
        case 3,6,7 -> 4;
        case 4,5 -> 6;
        default -> 0;
      };
      int right = switch (i) {
        case 0,14 -> 0;
        case 1,6,13 -> 2;
        case 2,7,12 -> 4;
        case 3,8,9 -> 6;
        case 10,11 -> 5;
        default -> 7;
      };
      box(PAPER, x,h,12, x+2,h+2,16);
      left = Math.min(left,x-16);
      if (i>=8) right=Math.min(right,22-x);
      if (left>0) box(TEAL, x-left,h,13, x,h+2,16);
      if (right>0) box(i%4==0 ? MOSS : TEAL, x+2,h,13, x+2+right,h+2,16);
    }
    // A few uncut pages under the register.
    box(PAPER, -37,15,-6, -24,15.75F,7);
    box("workshop/archive_island", -37,15.75F,-6, -24,16,7);
    box(PAPER, 25,15,-4, 37,16,7);
  }

  // Hidden Stacks. A brass key lifts the catch over the catalogue. The two
  // shelves slide apart along the front rail, exposing the forgotten codex.
  private void library() {
    // A green writing slope on a low cupboard. The broad leather inlay
    // is the control, with a gilt bookplate facing the operator.
    box(WOOD, -39,0,8, 39,4,22);
    pair(WOOD, 8,0,-5, 39,4,8);
    pair(CHERRY, 10,4,-3, 36,12,8);
    pair(WOOD, 9,4,-4, 11,12,-3);
    pair(WOOD, 35,4,-4, 37,12,-3);
    pair(WOOD, 21,4,-4, 23,12,-3);
    pair(OAK, 11,5,-4, 21,11,-3);
    pair(OAK, 23,5,-4, 35,11,-3);
    pair(BRASS, 14,7,-5, 18,9,-4);
    pair(BRASS, 27,7,-5, 31,9,-4);
    pair(GOLD, 15,6,-6, 17,8,-5);
    pair(GOLD, 28,6,-6, 30,8,-5);
    box(WOOD, -37,4,8, 37,12,22);
    box(CHERRY, -40,12,8, 40,14,24);
    pair(CHERRY, 8,12,-7, 40,14,8);
    box(WOOD, -40,14,8, 40,15,24);
    pair(WOOD, 8,14,-8, 40,15,8);
    pair(MOSS, 8,15,-6, 24,16,8);
    box(WOOD, -8,0,-6, 8,12,8);
    box(BRASS, -8,12,-7, 8,14,8);
    box("workshop/scribe4_seal", -8,14,-8, 8,15,8);
    box(VINE, -6,4,-7, 6,11,-6);
    box(BRASS, -1,5,-8, 1,10,-7);
    box(PAPER, -37,15,-4, -24,16,7);
    box("workshop/reveal3_script", 24,15,-4, 37,16,7);

    // The two side cases. Unevenly bound books lean on the central rails.
    box(WOOD, -38,15,20, 38,45,23);
    pair(WOOD, 35,15,9, 38,45,20);
    pair(CHERRY, 19,15,8, 22,45,20);
    pair(CHERRY, 22,27,9, 35,30,20);
    pair(CHERRY, 22,42,9, 35,45,20);
    pair(BRASS, 35,20,8, 36,40,9);
    for (int i=0; i<4; i++) {
      int x=22+3*i;
      pair(i%2==0 ? HIDE : MOSS, x,15,11, x+3,24+i%3,20);
      pair(i==0 ? VIOLET : i==3 ? GREEN : OAK, x,30,10, x+3,41-i%3,20);
      pair(BRASS, x,16+i%2,10, x+3,17+i%2,11);
      pair(PAPER, x,36-i%3,9, x+2,38-i%3,10);
    }
    pair(WOOD, 19,45,8, 40,47,23);
    pair(BRASS, 21,47,9, 37,48,22);

    // Above the desk, a step gable houses the shaft of the brass key.
    box(WOOD, -19,15,15, 19,45,20);
    box(GREEN, -19,15,12, 19,31,15);
    box(VINE, -8,16,11, 8,31,12);
    pair(CHERRY, 12,15,8, 19,31,12);
    pair(GOLD, 10,17,10, 12,29,12);
    box(CHERRY, -19,31,8, 19,32,15);
    pair(WOOD, 8,45,8, 19,48,23);
    box(WOOD, -8,45,15, 8,48,23);
    box(WOOD, -24,48,9, 24,51,23);
    box(GREEN, -21,51,10, 21,54,22);
    box(MOSS, -16,54,11, 16,57,21);
    box(GREEN, -11,57,12, 11,60,20);
    box(GOLD, -6,60,13, 6,62,20);
    box(MOSS, -4,62,14, 4,64,19);
    pair(GOLD, 8,48,8, 22,49,9);
    pair(VINE, 6,51,8, 19,54,10);
    pair(BRASS, 7,54,9, 14,56,11);
    pair(GOLD, 5,57,10, 9,59,12);
    // A single pair of leaves with a bright page marker at the gutter.
    pair(INK, 8,32,8, 19,45,15);
    box("workshop/scribe4_codex", -8,32,10, 8,48,15);
    for (int i=0; i<4; i++) {
      int y=34+i*3;
      if (open > (i+1)*.16F) {
        light(tint, -6,y,9, -5,y+1,10);
        light(tint, 5,y,9, 6,y+1,10);
      }
    }

    // Matching guides at the top and bottom. The pull lifts the key at
    // the crest, then the eight books part like a pair of pocket doors.
    box(CHERRY, -24,32,1, 24,34,8);
    box(BRASS, -21,32,0, 21,33,1);
    box(CHERRY, -24,46,1, 24,48,8);
    box(BRASS, -23,47,0, 23,48,1);
    float gap=Math.round(176*ease(open,.2F,.99F))/16F;
    for (int s : new int[]{-1,1}) {
      float x = s>0 ? gap : -12-gap;
      box(WOOD, x,34,6, x+12,46,8);
      for (int i=0; i<4; i++) {
        float a=x+3*i;
        int k=s>0 ? i : 3-i;
        String binding = switch (k) {
          case 0 -> GREEN;
          case 1 -> HIDE;
          case 2 -> OAK;
          default -> VIOLET;
        };
        box(binding, a,34,2, a+3,45-k%2,6);
        box(BRASS, a,35,1, a+3,36,2);
        box(GOLD, a,42-k%2,1, a+3,43-k%2,2);
        box(PAPER, a,39-k%2,1, a+2,41-k%2,2);
      }
    }
    // Move the key out of the way before the books start moving.
    float top=54+9*ease(open,0,.2F);
    box(WOOD, -3,48,4, 3,59,8);
    box(BRASS, -3,48,8, 3,59,9);
    box(CHERRY, -3,51,9, 3,56,10);
    box(BRASS, -2,48,0, 2,59,4);
    pair(GOLD, 2,52,3, 3,54,4);
    box(GOLD, -4,top-2,-3, 4,top,0);
    box(GOLD, -4,top-7,-3, 4,top-5,0);
    pair(GOLD, 2,top-5,-3, 4,top-2,0);
    box(BRASS, -1,top-15,-2, 1,top-7,0);
    box(GOLD, 1,top-14,-2, 4,top-12,0);
    box(GOLD, 1,top-11,-2, 3,top-10,0);
    light(tint, -1,top-5,-1, 1,top-3,0);

    // Ledger tabs give the cataloguing slides eight positions.
    box(WOOD, -23,16,0, -9,30,8);
    box(GREEN, -24,30,-5, -8,32,8);
    box(BRASS, -24,16,-5, -8,18,0);
    for (int i=0; i<8; i++) {
      int x=-23+i%4*4,y=18+i/4*6;
      box(i%2==0 ? MOSS : GREEN, x,y,-4, x+3,y+5,0);
      if (i==choice) light(tint, x,y+2,-6, x+2,y+4,-4);
      else box(EDGE, x,y+2,-6, x+2,y+4,-4);
    }
    // A chain loop below the lock. The amber inlay signals permanent locking.
    box(WOOD, 10,16,3, 22,32,8);
    box(VINE, 11,18,1, 21,30,3);
    float h=30-3*pull;
    box(BRASS, 14,h-1,-3, 18,32,1);
    box(GOLD, 11,h-3,-6, 21,h,-3);
    box(GOLD, 11,h-8,-6, 13,h-3,-3);
    box(GOLD, 19,h-8,-6, 21,h-3,-3);
    box(BRASS, 10,h-10,-6, 22,h-8,-3);
    light(tint, 14,h-10,-7, 18,h-8,-6);
  }
}
