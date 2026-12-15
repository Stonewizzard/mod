package com.example.examplemod;

/** Three ways to mend an offering. The item rests two pixels above each central inlay.
 * The pull fitting occupies a complete cell on the right of each design. */
final class RepairWorkshops {
  private static final String P = "workshop/repair_";
  private static final String GOLD = "gold_block", LIGHT = "quartz_block_top",
      LEATHER = P + "filigree", PAPER = P + "folios", BLUE = P + "plume",
      OAK = "stripped_dark_oak_log", RAIL = "spruce_planks", ORE = P + "ore",
      SHELL = P + "carapace", SILK = P + "silk", STONE = "deepslate_tiles",
      JADE = P + "scales", TOOTH = P + "ivory", FLAME = P + "breath";
  private final WorkshopGeometry m;
  private final float phase;
  private final boolean active;

  static void build(WorkshopGeometry m, float time, boolean active) {
    var repair = new RepairWorkshops(m, active);
    switch (m.design()) {
      case 1 -> repair.spindle(time);
      case 2 -> repair.dragon(time);
      default -> repair.book();
    }
  }

  private RepairWorkshops(WorkshopGeometry m, boolean active) {
    this.m = m;
    this.active = active;
    phase = active ? m.progress() : 0;
  }

  private void box(String tile, int x,int y,int z, int X,int Y,int Z) {
    tint(tile, 0xffffff, x,y,z, X,Y,Z);
  }

  private void tint(String tile, int color, int x,int y,int z, int X,int Y,int Z) {
    m.material(tile);
    m.box(color, x,y,z, X,Y,Z);
  }

  private void lit(String tile, int color, int x,int y,int z, int X,int Y,int Z) {
    m.material(tile);
    m.glow(color, x,y,z, X,Y,Z);
  }

  private int stroke(int reach) {
    return Math.round(reach * (float)Math.sin(Math.PI * phase));
  }

  // The Bookbinder. A double folio lies open, with the socket pressed into the spine.
  private void book() {
    tint(LEATHER, 0xaa85d4, -24,0,-23, 24,3,23);
    box(LEATHER, -24,3,-23, 24,4,23);
    box(LEATHER, -3,4,-23, 3,11,23);
    for (int s : new int[]{-1,1}) {
      int a = s == 1 ? 3 : -22, b = a + 19;
      box(PAPER, a,4,-21, b,10,21);
      box(PAPER, a+1,10,-20, b-1,12,20);
      box(PAPER, a+2,12,-19, b-2,13,19);
      int x = s == 1 ? 18 : -20;
      box(PAPER, x,13,-18, x+2,14,18);
      int left = s == 1 ? 2 : -18;
      for (int z : new int[]{-18,16}) {
        box(PAPER, left,13,z, left+16,14,z+2);
      }
      // Folded brass corner guards on the cover.
      for (int z : new int[]{-24,18}) {
        int fold = z == -24 ? -24 : 21;
        int corner = s == 1 ? 17 : -24;
        box(GOLD, corner,4,fold, corner+7,5,fold+3);
        int edge = s == 1 ? 22 : -24;
        box(GOLD, edge,5,z, edge+2,8,z+6);
      }
      // Side clasps open out from the cover and expose paired lapis pins.
      int strap = s == 1 ? 24 : -37;
      box(LEATHER, strap,1,-6, strap+13,4,6);
      box(GOLD, strap+2,4,-5, strap+11,5,5);
      box(LEATHER, strap+3,5,-4, strap+10,6,4);
      box(BLUE, strap+5,6,-2, strap+8,8,2);
      lit(LIGHT, 0x67e6ff, strap+6,8,-1, strap+7,9,1);
      box(GOLD, strap+3,4,-6, strap+10,5,-5);
      box(GOLD, strap+3,4,5, strap+10,5,6);
    }
    box(PAPER, -4,11,-19, 4,12,19);
    box(PAPER, -5,12,-19, 5,13,19);
    box(PAPER, -2,13,-17, 2,14,17);
    box(P+"illuminate", -18,13,0, -2,14,16);
    box(P+"legend", -18,13,-16, -2,14,0);
    box(P+"canto", 2,13,0, 18,14,16);
    box(P+"seal", 2,13,-16, 18,14,0);
    box(P+"binding", -8,14,-8, 8,15,8);
    // A crimson ribbon runs from the gutter, folds down and ends in a fork.
    for (int z : new int[]{-24,23}) {
      box(GOLD, -3,1,z, 3,11,z+1);
      tint("red_wool", 0xff82a9, -2,11,z, 2,13,z+1);
    }
    box("red_wool", -2,13,-24, 2,14,-17);
    box("red_wool", -2,13,17, 2,14,24);
    box("red_wool", -2,1,-25, 2,13,-24);
    box("red_wool", -3,0,-35, 3,1,-24);
    box(GOLD, -3,1,-34, 3,2,-32);
    box("red_wool", -3,0,-38, -1,1,-35);
    box("red_wool", 1,0,-38, 3,1,-35);
    box("red_wool", -2,1,24, 2,13,25);
    box("red_wool", -2,0,24, 2,1,32);
    box(GOLD, -3,0,32, 3,3,36);
    // The hanging brass clasp doubles as the quill rest. The tip travels in and out
    // of the lower leaf, leaving a trail of blue script next to the offering.
    box(GOLD, 10,32,-21, 22,34,-11);
    box(LEATHER, 11,34,-20, 21,36,-12);
    box(LEATHER, 12,32,-22, 20,36,-21);
    lit(LIGHT, 0x73e8ff, 15,33,-23, 17,35,-22);
    box(BLUE, 13,36,-18, 19,38,-14);
    box(GOLD, 19,32,-11, 22,34,-4);
    box(GOLD, 19,14,-4, 21,34,-2);
    box(LEATHER, 18,14,-5, 19,32,-1);
    box(LEATHER, 21,14,-5, 22,32,-1);
    box(GOLD, 20,12,-4, 21,14,-2);
    box(GOLD, 21,10,-4, 22,14,-2);
    int x = 10 - stroke(4);
    int z = 4 - stroke(5);
    // Keep the nib in contact with the thicker central seal.
    int nib = x < 8 ? 15 : 14;
    lit(LIGHT, 0x76ffff, x,nib,z, x+1,19,z+2);
    box(GOLD, x,19,z, x+3,23,z+2);
    box(GOLD, x+1,23,z, x+4,26,z+2);
    for (int i=0;i<11;i++) {
      int shaft = x + 2 + i, y = 26 + 2*i;
      int left = switch (i) { case 0, 10 -> 1; case 1, 4, 9 -> 3; case 7 -> 2; default -> 5; };
      int right = switch (i) { case 0, 6, 10 -> 2; case 1, 9 -> 3; case 8 -> 4; default -> 5; };
      // Pale underside, dark barbs and a narrow central rachis.
      int edge = Math.max(i < 3 ? 5 : 8, shaft-left);
      box(BLUE, edge,y,z, shaft,y+2,z+2);
      box(LIGHT, shaft,y,z-1, shaft+1,y+2,z+2);
      tint(BLUE, 0x98aaff, shaft+1,y,z, shaft+right,y+2,z+2);
      if (i == 2 || i == 5 || i == 8)
        lit(LIGHT, 0x6ae6fe, edge,y,z-1, shaft,y+1,z);
    }
    if (active && x < 8) {
      lit(LIGHT, 0x5bfafa, 6,15,3, 7,16,6);
      lit(LIGHT, 0xa4ffff, 4,15,5, 6,16,6);
      lit(LIGHT, 0x5bfafa, 5,15,1, 6,16,3);
    }
  }

  // Spindle Hollow. The rails disappear into an abandoned drift. The web is still tended.
  private void spindle(float time) {
    box(STONE, -37,0,9, 37,6,23);
    box(ORE, -37,0,-7, 37,5,8);
    box(STONE, -37,0,8, 37,5,9);
    box(STONE, -7,0,23, 7,4,35);
    for (int s : new int[]{-1,1}) {
      int x = 31*s;
      box(ORE, x-6,6,9, x+6,17,23);
      box(OAK, x-4,17,12, x+4,43,20);
      box("stripped_spruce_log", x-5,41,8, x+5,47,12);
      box(ORE, x-6,5,-6, x+6,10,7);
    }
    box(RAIL, -36,43,12, 36,48,21);
    box(STONE, -8,0,-37, 8,4,-7);
    for (int z=-37;z < -8;z+=6) box(RAIL, -8,4,z, 8,6,z+3);
    for (int x : new int[]{-6,4}) box("iron_block", x,6,-37, x+2,8,-8);
    // An exposed vein of diamond runs through the web landing.
    box(ORE, -8,5,-7, 8,12,8);
    box(SHELL, -8,12,-8, 8,14,8);
    box(P+"weft", -8,14,-8, 8,15,8);
    box(ORE, -8,6,9, 8,24,23);
    box(SILK, -7,24,11, 7,27,22);
    box(SILK, -4,27,13, 4,31,20);
    // A fan of spun silver silk hooked into the rafters on the left.
    for (int i=0;i<8;i++) {
      int x = -31+2*i;
      box(SILK, x,38-i*2,10, x+2,41-i*2,11);
      box(SILK, x,39-i,9, x+2,41-i,10);
    }
    for (int i=0;i<4;i++) {
      int x = -30+4*i;
      box(SILK, x,40-i*4,11, x+1,41,12);
      if (i > 0) box(SILK, x+1,42-i*4,11, x+3,43-i*4,12);
    }
    // A broken pit lantern shines through the silk, pinned to the left jamb.
    box(OAK, -35,26,9, -29,30,12);
    box(STONE, -36,24,8, -28,26,12);
    lit(LIGHT, 0xffb043, -35,19,8, -29,24,12);
    box(STONE, -36,17,8, -28,19,12);
    // Three pairs of legs grip the stone, lintel and walls. The last pair weave.
    int drop = stroke(3);
    box(SHELL, -11,34,9, 11,43,21);
    box(SHELL, -12,43,10, 12,51,12);
    box(SHELL, -12,48,12, 12,57,22);
    box(SHELL, -9,57,13, 9,61,21);
    box(SILK, -3,48,9, 3,57,10);
    box(SILK, -7,51,9, -3,54,10);
    box(SILK, 3,51,9, 7,54,10);
    for (int s : new int[]{-1,1}) {
      int x = s*19;
      box(SHELL, x-6,38,13, x+6,42,19);
      box(SHELL, x-3,32,13, x+3,38,19);
      box(SILK, x-3,30,13, x+3,32,19);
      box(SHELL, x-2,14,14, x+2,30,18);
      box(SILK, x-1,6,15, x+1,14,17);
      box(SHELL, x-3,48,13, x+3,56,18);
      box(SHELL, x-3,56,13, x+3,60,18);
      box(SILK, x-3,50,12, x+3,52,13);
      box(SILK, x-2,60,14, x+2,62,17);
      int bridge = s == 1 ? 12 : -16;
      box(SHELL, bridge,54,14, bridge+4,58,18);
      int joint = s*14;
      box(SHELL, joint-3,37,0, joint+3,43,8);
      box(SHELL, joint-3,30,0, joint+3,37,5);
      box(SILK, joint-3,28,0, joint+3,30,5);
      box(SHELL, joint-2,15,1, joint+2,28,5);
      box(SHELL, joint-3,11,-1, joint+3,15,6);
      box(SILK, joint-2,5,0, joint+2,11,4);
      int knee = s == 1 ? 8 : -11;
      box(SHELL, knee,38,3, knee+3,42,8);
      int link = s == 1 ? 11 : -13;
      box(SHELL, link,38,8, link+2,42,13);
      // A moving pair of fine jaws on either side of the spindle.
      int mandible = s*6;
      box(SHELL, mandible-2,28-drop,-3, mandible+2,32-drop,2);
      box(SILK, mandible-1,25-drop,-3, mandible+1,28-drop,0);
      int pinch = s == 1 ? 4 : -7;
      box(SILK, pinch,24-drop,-3, pinch+3,25-drop,-1);
    }
    // A wrapped bundle hangs from the cut end of the lintel.
    box(RAIL, 29,40,-4, 35,44,8);
    box(SILK, 31,33,-2, 33,40,0);
    box(SILK, 28,29,-4, 36,33,2);
    box(SILK, 26,19,-6, 38,29,4);
    box(SILK, 28,16,-4, 36,19,2);
    box(SILK, 30,13,-3, 34,16,0);
    box(SHELL, 13,38,-17, 18,42,0);
    box(SHELL, 11,34,-20, 21,38,-12);
    box(SILK, 10,32,-21, 22,34,-11);
    // Tiny pairs above and to either side of the two principal eyes.
    box(SHELL, -8,32-drop,-4, 8,46-drop,9);
    boolean blink = !active && (int)time % 89 >= 86;
    for (int s : new int[]{-1,1}) {
      int x = 3*s;
      lit(LIGHT, 0x53e7ff, x-2,36-drop,-6, x+2,(blink ? 37 : 40)-drop,-4);
      if (!blink) lit(LIGHT, 0xeeffff, x-1,38-drop,-7, x+1,40-drop,-6);
      lit(LIGHT, 0x77f8ef, x-1,42-drop,-5, x+1,44-drop,-4);
      lit(LIGHT, 0x099cfe, 7*s-1,39-drop,-5, 7*s+1,41-drop,-4);
    }
    box(SILK, -1,active ? 19 : 26,0, 1,32-drop,1);
    // Cross two independent threads around the work on successive pulls.
    if (active) {
      int n = stroke(6);
      if (n > 0) {
        box(SILK, -6,15,-5, -4,16,-4);
        box(SILK, 4,15,-6, 6,16,-5);
      }
      for (int i=0;i<n;i++) {
        int x = i*2-6;
        lit(SILK, 0xc4faff, x,16+i,-5, x+2,18+i,-4);
        lit(SILK, 0xffffff, -x-2,16+i,-6, -x,18+i,-5);
      }
    }
  }

  // Dragon's Breath. The wyrm braces itself against the parapet and opens its jaw.
  private void dragon(float time) {
    box(STONE, -37,0,-7, 37,6,24);
    box(STONE, -23,0,24, 23,8,37);
    box("cracked_deepslate_bricks", -22,6,8, 22,14,24);
    box(JADE, -20,14,11, 20,31,24);
    box(JADE, -17,8,24, 17,36,36);
    // Alternating throat plates above the exposed vein of soul fire.
    for (int i=0;i<3;i++)
      tint(TOOTH, i == 1 ? 0x84a58e : 0x97adb0, -10,14+i*5,8, 10,19+i*5,11);
    box("polished_blackstone", -13,6,-7, 13,10,8);
    lit(FLAME, 0xffffff, -10,10,-7, 10,12,8);
    box(STONE, -9,12,-8, 9,14,8);
    box(P+"ember", -8,14,-8, 8,15,8);
    for (int s : new int[]{-1,1}) {
      int arm = s*32;
      box(STONE, arm-7,0,-21, arm+7,6,-7);
      box("cracked_deepslate_bricks", arm-7,6,-21, arm+7,15,22);
      box(STONE, arm-8,15,-22, arm+8,18,23);
      tint(JADE, 0x91cdbb, arm-6,18,8, arm+6,32,21);
      box(TOOTH, arm-3,34,8, arm+3,41,10);
      box(JADE, arm-8,32,10, arm+8,42,22);
      box(JADE, arm-5,42,11, arm+5,46,21);
      int joint = s == 1 ? 16 : -24;
      box(JADE, joint,34,12, joint+8,41,21);
      box(JADE, arm-5,18,-5, arm+5,31,8);
      box(TOOTH, arm-4,31,-4, arm+4,32,4);
      tint(JADE, 0xabc19b, arm-6,18,-15, arm+6,27,-5);
      box(JADE, arm-4,27,-13, arm+4,29,-5);
      for (int i=-1;i<=1;i++) {
        int claw = arm+i*5;
        box(TOOTH, claw-2,18,-19, claw+2,23,-15);
        box(TOOTH, claw-1,18,-22, claw+1,21,-19);
      }
      // Swept horns. Their outer segments rise in the two high ears of the plan.
      int horn = s*14;
      tint(TOOTH, 0xd28857, horn-5,61,13, horn+5,64,24);
      box(TOOTH, horn-5,64,13, horn+5,67,24);
      box(TOOTH, horn-4,67,18, horn+4,72,28);
      box(TOOTH, horn-3,72,23, horn+3,76,32);
      box(TOOTH, horn-2,76,29, horn+2,79,37);
      // Flared cheek frills, nose ridges and angry upturned brows.
      int ear = s == 1 ? 16 : -23;
      tint(JADE, 0x9dcaba, ear,48,14, ear+7,54,30);
      tint(JADE, 0xc7d4bc, ear+1,54,20, ear+6,57,34);
      box(TOOTH, ear+2,57,26, ear+5,61,37);
      int eye = 10*s;
      box("polished_blackstone", eye-5,48,6, eye+5,54,8);
      lit(LIGHT, active ? 0xffec86 : 0xff901d, eye-4,49,5, eye+4,53,6);
      box("polished_blackstone", eye-1,49,4, eye+1,53,5);
      lit(LIGHT, 0xffef99, eye+s-1,52,3, eye+s+1,53,4);
      tint(JADE, 0xafeed4, eye-5,54,4, eye+5,57,8);
      int lid = s == 1 ? 5 : -9;
      tint(JADE, 0xadd3bb, lid,52,3, lid+4,54,5);
      int brow = s == 1 ? 11 : -16;
      box(JADE, brow,57,5, brow+5,59,8);
      int fang = s*9;
      box(TOOTH, fang-2,31,-4, fang+2,36,1);
      box(TOOTH, fang-1,27,-4, fang+1,31,-1);
      int nostril = 6*s;
      box(JADE, nostril-3,46,-5, nostril+3,49,2);
      lit(FLAME, active ? 0xffffff : 0x5e9591, nostril-2,46,-6, nostril+2,48,-5);
    }
    tint(JADE, 0xb8dbc3, -16,36,8, 16,61,34);
    box(JADE, -9,61,15, 9,64,31);
    box(TOOTH, -2,51,5, 2,56,8);
    box(TOOTH, -4,56,6, 4,60,8);
    box(TOOTH, -2,60,7, 2,61,8);
    box(TOOTH, -2,61,7, 2,63,15);
    box(JADE, -12,36,-5, 12,46,8);
    tint(JADE, 0x80b3be, -10,38,-8, 10,44,-5);
    tint(TOOTH, 0xeac892, -7,36,-6, 7,38,-5);
    box(JADE, -4,46,2, 4,51,8);
    box("polished_blackstone", -7,34,-3, 7,36,8);
    // Two long whiskers. The right-hand barb carries the valve.
    box(JADE, -18,37,-7, -12,41,0);
    box(TOOTH, -21,37,-17, -17,41,-7);
    box(TOOTH, -28,37,-16, -21,40,-13);
    box(TOOTH, -23,41,-21, -19,45,-14);
    box(JADE, 12,36,-7, 18,41,0);
    box(TOOTH, 15,35,-18, 19,40,-7);
    box(TOOTH, 19,36,-16, 28,39,-13);
    box(JADE, 10,32,-21, 22,35,-11);
    int drop = stroke(7);
    box(JADE, -12,26-drop,1, 12,31-drop,8);
    box(TOOTH, -10,24-drop,3, 10,26-drop,8);
    box(TOOTH, -11,31-drop,3, -8,34-drop,6);
    box(TOOTH, 8,31-drop,3, 11,34-drop,6);
    lit(FLAME, 0xffffff, -7,31-drop,1, 7,32-drop,8);
    // Keep the flow in front of the chin. Teal separates the white-hot core from stone.
    int fall = active ? stroke(18) : ((int)time / 9) % 2 * 2;
    lit(FLAME, 0xffffff, -4,31-fall/2,-3, 4,34,1);
    if (fall > 2) {
      lit(LIGHT, 0x6bffef, -2,30-fall/2,-4, 2,34,-3);
      lit(FLAME, 0xffffff, -3,31-fall*4/5,-3, 3,31-fall/2,1);
    }
    if (fall > 12) {
      lit(LIGHT, 0x5ffff5, -6,15,-5, 6,16,5);
      lit(FLAME, 0xffffff, -3,16,-3, 3,31-fall*4/5,1);
    }
  }
}
