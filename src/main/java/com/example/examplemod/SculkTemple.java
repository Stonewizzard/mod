package com.example.examplemod;

/** A walkable limestone pyramid. The temple faces north in this coordinate system.
 * Dimensions use whole texels, measured up from ground and back from the first step's
 * cell. The only block entity is the altar at the summit, three cells up and back. */
final class SculkTemple {
  private static final String
      ROCK = "stone_bricks", STONE = "cut_sandstone", LIME = "workshop/limestone",
      GREEN = "oxidized_copper", JADE = "dark_prismarine", GOLD = "gold_block",
      BLACK = "polished_blackstone", ROT = "sculk", VEIN = "workshop/sculk_roots",
      IVORY = "bone_block_side";
  private static final int AQUA = 0x22eddd, LIGHT = 0xc6ffed;
  private final WorkshopGeometry m;
  private final float time;
  private final boolean active;

  static void build(WorkshopGeometry m, float time, boolean active) {
    var temple = new SculkTemple(m, time, active);
    for (int tier = 0; tier < 3; tier++) temple.terrace(tier);
    temple.staircase();
    temple.serpent();
    temple.sensor();
  }

  private SculkTemple(WorkshopGeometry m, float time, boolean active) {
    this.m = m;
    this.time = time;
    this.active = active;
  }

  private void stone(String material, int x, int y, int z, int X, int Y, int Z) {
    m.material(material);
    int color = switch (material) {
      case GOLD -> 0xffc875;
      case STONE, LIME -> 0xf1e8d3;
      case ROCK -> 0xeee4cf;
      default -> 0xffffff;
    };
    m.box(color, Math.min(x,X), y-48, z-48, Math.max(x,X), Y-48, Z-48);
  }

  private void light(int color, int x, int y, int z, int X, int Y, int Z) {
    m.material("white_concrete");
    m.glow(color, Math.min(x,X), y-48, z-48, Math.max(x,X), Y-48, Z-48);
  }

  // Each terrace closes around the stair bay, which is filled separately.
  private void course(String material, int tier, int y, int Y, int inset) {
    int b = 16*tier, r = 56-b-inset, z = b-8, Z = 104-b-inset;
    stone(material, -r, b+y, z+16, r, b+Y, Z);
    stone(material, 18, b+y, z+inset, r, b+Y, z+16);
    stone(material, -r, b+y, z+inset, -18, b+Y, z+16);
  }

  private void terrace(int tier) {
    int y = 16*tier, r = 56-y, z = y-8, Z = 104-y;
    course(ROCK, tier, 0, 3, 1);
    course(STONE, tier, 3, 5, 2);
    course(JADE, tier, 5, 12, 4);
    course(STONE, tier, 12, 14, 3);
    course(LIME, tier, 14, 15, 1);

    // Shallow relief carved into the recessed band. The long sides and the rear
    // carry the same stepped fret. At the staircase the pattern breaks into teeth.
    for (int face = 0; face < 4; face++) {
      for (int i = 0; i < (r-4)/12; i++) {
        int start = 12*i;
        if (face == 0 && start < 18) continue;
        if ((face == 1 || face == 3) && start+10 > r-10) continue;
        if (face == 1 && i == 0) continue;
        for (int sign = -1; sign <= 1; sign += 2) {
          if (face == 0 && sign < 0) continue;
          if (face == 1 && sign < 0) continue;
          fret(face, y, sign, start);
        }
      }
    }
    for (int s = -1; s <= 1; s += 2) {
      // Gold at each corner continues the chamfer up to the lip of the next step.
      stone(GREEN, s*(r-4), y+5, z+2, s*(r-2), y+12, z+8);
      stone(GOLD, s*(r-4), y+5, z+8, s*(r-3), y+12, z+10);
      stone(GREEN, s*(r-4), y+5, Z-8, s*(r-2), y+12, Z-2);
      stone(GOLD, s*(r-5), y+5, Z-4, s*(r-4), y+12, Z-2);
    }
    // A continuous vein on the left interrupts the turquoise and gold wall.
    int x = -r+4;
    stone(VEIN, x, y+5, z+2, -18, y+12, z+4);
    stone(ROT, -r+2, y+5, z+10, -r+4, y+12, 48);
    if (tier < 2) {
      stone(ROT, x+2, y+3, z, x+10, y+5, z+2);
      stone(ROT, x+6, y+1, z, x+11, y+3, z+1);
      stone(VEIN, x+7, y+5, z+1, x+12, y+9, z+2);
      stone(ROT, x+12, y+9, z+1, x+17, y+12, z+2);
      light(AQUA, x+9, y+7, z, x+11, y+8, z+1);
      stone(VEIN, x+2, y+12, z+1, x+17, y+14, z+3);
      stone(ROT, x+8, y+14, z, x+16, y+15, z+1);
      stone(ROT, -r, y+9, z+14, -r+2, y+12, z+28);
      stone(VEIN, -r+1, y+6, z+21, -r+2, y+9, z+31);
      light(0x0b8d8b, -r, y+7, z+25, -r+1, y+9, z+28);
    }
    if (tier < 2) {
      stone(GREEN, 18, y+6, z+2, 23, y+11, z+4);
      stone(GOLD, 19, y+7, z+1, 21, y+10, z+2);
    }
    coping(tier);
  }

  // Offset from the outer edge into the relief. All four walls are carved in local
  // coordinates so the step motif wraps the corners without stretching the texels.
  private void inlay(String material, int face, int b, int sign, int start, int end,
      int bottom, int top) {
    int u = sign*start, v = sign*end, r = 56-b;
    switch (face) {
      case 0 -> stone(material, u,b+bottom,b-6, v,b+top,b-4);
      case 1 -> stone(material, 2-r,b+bottom,48+Math.min(u,v), 4-r,b+top,48+Math.max(u,v));
      case 2 -> stone(material, u,b+bottom,44+r, v,b+top,46+r);
      default -> stone(material, r-4,b+bottom,48+Math.min(u,v), r-2,b+top,48+Math.max(u,v));
    }
  }

  private void fret(int face, int b, int sign, int x) {
    inlay(GREEN, face, b, sign, x, x+3, 5, 8);
    inlay(GREEN, face, b, sign, x+3, x+6, 5, 11);
    inlay(GOLD, face, b, sign, x+6, x+10, 9, 11);
    inlay(GREEN, face, b, sign, x+8, x+10, 6, 9);
  }

  private void coping(int tier) {
    int b = 16*tier, r = 55-b, z = b-7, Z = 103-b;
    // The growth crawls in from a single corner, then turns to follow the stone joints.
    int y = b+15;
    stone(LIME, -18, y, z+15, 18, y+1, Z);
    stone(LIME, 18, y, z, r, y+1, Z);
    if (tier == 2) {
      stone(VEIN, -r, y, z, -18, y+1, 52);
      stone(VEIN, -r, y, 52, -18, y+1, 57);
      stone(LIME, -r, y, 57, -18, y+1, Z);
      return;
    }
    int a = -r;
    stone(VEIN, a, y, z, a+14, y+1, z+28);
    stone(VEIN, a, y, z+28, a+5, y+1, z+32);
    stone(LIME, a+5, y, z+28, a+14, y+1, z+32);
    stone(LIME, a, y, z+32, a+14, y+1, Z);
    stone(LIME, a+14, y, z, -18, y+1, z+5);
    stone(ROT, a+14, y, z+5, a+18, y+1, z+23);
    stone(VEIN, a+18, y, z+5, -18, y+1, z+8);
    stone(ROT, a+18, y, z+8, -18, y+1, z+17);
    stone(LIME, a+18, y, z+17, -18, y+1, z+23);
    stone(LIME, a+14, y, z+23, -18, y+1, Z);
  }

  /** Clear stair width 28px. First two flights rise by a quarter block each step.
   * Two final slab steps leave 13px of flat landing in front of the offering. */
  private void staircase() {
    for (int i = 0; i < 10; i++) {
      int b = (i/4)*16;
      int z = i == 9 ? 27 : -8 + 4*i;
      int Z = i == 9 ? 40 : i == 8 ? 27 : z+4;
      int y = i < 8 ? 4*(i+1) : i == 8 ? 40 : 48;
      stone(STONE, -14, b, z, 14, y-2, Z);
      stone(LIME, -11, y-2, z, 11, y, Z);
      for (int s = -1; s <= 1; s += 2) {
        boolean overtaken = s < 0 && i >= 5;
        stone(overtaken ? VEIN : GREEN, s*11, y-2, z, s*13, y, Z);
        stone(overtaken ? ROT : GOLD, s*13, y-2, z, s*14, y, Z);
        int rail = Math.min(b+16, y+4);
        stone(overtaken ? ROT : JADE, s*14, b, z, s*18, rail-2, Z);
        stone(overtaken ? ROT : GREEN, s*14, rail-2, z, s*18, rail, Z);
      }
    }
  }

  /** The surviving feathered serpent carving has a sculk growth in place of one eye.
   * Its jaw points down the stair. No portion overlaps the central rune. */
  private void serpent() {
    stone(BLACK, -24, 48, 40, -8, 50, 56);
    stone(VEIN, -23, 50, 41, -9, 54, 55);
    stone(STONE, -22, 54, 41, -10, 60, 54);
    stone(GREEN, -23, 60, 42, -9, 62, 54);
    stone(GOLD, -20, 62, 44, -12, 63, 51);
    stone(ROT, -22, 62, 43, -20, 64, 55);
    stone(ROT, -20, 62, 51, -13, 64, 55);
    stone(ROT, -13, 62, 51, -10, 63, 55);
    stone(ROT, -23, 55, 43, -22, 60, 53);
    stone(ROT, -24, 52, 45, -23, 58, 55);
    stone(BLACK, -20, 54, 40, -12, 56, 41);
    stone(IVORY, -21, 52, 40, -19, 54, 41);
    stone(IVORY, -13, 52, 40, -11, 54, 41);
    stone(ROT, -23, 56, 40, -17, 60, 41);
    light(AQUA, -15, 57, 40, -12, 59, 41);
    stone(GOLD, -17, 56, 40, -15, 60, 41);
    stone(GOLD, -10, 55, 44, -9, 58, 49);
    stone(GREEN, -10, 54, 49, -9, 60, 53);
  }

  /** Cyan fork on the operator's right. A single bright key links the horn roots.
   * Ripple from the centre of the key to both tips on activation. */
  private void sensor() {
    stone(JADE, 8, 48, 40, 24, 50, 56);
    stone(GOLD, 9, 50, 41, 23, 51, 55);
    stone(ROT, 9, 51, 41, 23, 54, 55);
    stone(GREEN, 12, 54, 45, 20, 55, 51);
    int glow = active && Math.sin(.4*time) > 0 ? 0xffffff : LIGHT;
    light(AQUA, 14, 52, 40, 18, 54, 41);
    light(AQUA, 15, 54, 41, 17, 55, 45);
    light(glow, 13, 55, 47, 19, 56, 49);
    light(glow, 15, 55, 45, 17, 56, 47);
    light(glow, 15, 55, 49, 17, 56, 51);
    for (int s = -1; s <= 1; s += 2) {
      int x = 16+s*5;
      stone(ROT, x-1, 54, 46, x+1, 58, 50);
      stone(VEIN, x-1+s, 58, 46, x+1+s, 60, 50);
      light(AQUA, x-1+s, 60, 46, x+1+s, 62, 49);
      light(glow, x-1+2*s, 62, 46, x+1+2*s, 63, 48);
    }
  }
}
