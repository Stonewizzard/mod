package com.example.examplemod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The three presses share a 19 pixel stroke, a calibrated sight glass and work positions.
 * Keep the same groups for drawing and picking. North faces the operator (negative Z). */
public final class IronPressModel {
  private IronPressModel() {}

  public enum Part { FIXED, PULL, HOOD, RATCHET }
  public record Layer(Part part, String texture, List<Block> blocks) {
    public void draw(WorkshopGeometry g) {
      for (Block b : blocks) b.draw(g);
    }
  }
  private record Material(Part part, String texture) {}
  private record Block(int tint, int x, int y, int z, int X, int Y, int Z) {
    void draw(WorkshopGeometry g) { g.box(tint, x, y, z, X, Y, Z); }
  }

  private static final String IRON = "polished_blackstone", COPPER = "copper_block",
      BRASS = "gold_block", WOOD = "stripped_dark_oak_log", PLANK = "spruce_planks",
      STONE = "deepslate_bricks", VERDIGRIS = "oxidized_copper", IVORY = "calcite",
      TILE = "dark_prismarine", ROCK = "smooth_basalt", GEM = "amethyst_block",
      LIGHT = "metal";
  private static final List<List<Layer>> PRESSES = List.of(build(0), build(1), build(2));

  public static List<Layer> layers(int design) {
    return PRESSES.get(design);
  }

  /** The kit is only used at class initialization. Batch by transform and texture. */
  private static final class Kit {
    final Map<Material, List<Block>> blocks = new LinkedHashMap<>();
    Part part = Part.FIXED;

    void b(String texture, int x, int y, int z, int X, int Y, int Z) {
      b(texture, texture.equals(BRASS) ? 0xf2c18c : 0xffffff, x, y, z, X, Y, Z);
    }

    void b(String texture, int color, int x, int y, int z, int X, int Y, int Z) {
      blocks.computeIfAbsent(new Material(part, texture), key -> new ArrayList<>())
          .add(new Block(color, x, y, z, X, Y, Z));
    }

    void lit(int color, int x, int y, int z, int X, int Y, int Z) {
      b(LIGHT, -color, x, y, z, X, Y, Z);
    }

    List<Layer> layers() {
      return blocks.entrySet().stream().map(e -> new Layer(e.getKey().part, e.getKey().texture,
          List.copyOf(e.getValue()))).toList();
    }
  }

  private static List<Layer> build(int variant) {
    Kit k = new Kit();
    switch (variant) {
      case 0 -> mill(k);
      case 1 -> spring(k);
      case 2 -> resonator(k);
    }
    controls(k);
    return k.layers();
  }

  private static void controls(Kit k) {
    k.part = Part.FIXED;
    // Back of the sight glass is recessed. A pale broken reflection runs down the front.
    k.b(TILE, 0x7699a7, -8,33,6, 8,69,11);
    k.b(VERDIGRIS, -10,33,-8, -8,69,11);
    k.b(VERDIGRIS, 8,33,-8, 10,69,8);
    k.b(TILE, -10,31,-8, 10,33,8);
    k.b(TILE, -10,69,-8, 0,71,8);
    k.b(TILE, 0,69,-5, 10,71,8);
    for (int i = 1; i <= 12; i++) {
      int y = 32 + i * 3;
      k.b(i%3 == 0 ? BRASS : "sandstone_top", -10,y,-9, i%3 == 0 ? -5 : -7,y+1,-8);
    }
    k.b("prismarine", 7,33,-8, 8,69,-6);
    for (int y : new int[]{39, 55, 61}) {
      k.b("sea_lantern", 5,y,-9, 8,y+4,-8);
      k.b("sea_lantern", 3,y-2,-9, 6,y,-8);
    }
    k.b(COPPER, -7,28,-6, 7,31,6);
    k.b(BRASS, -4,26,-4, 4,28,4);
    k.b(TILE, -8,15,-8, 8,16,8);
    k.b(COPPER, -6,15,-12, 6,17,-8);
    k.b(IRON, -6,23,8, 6,33,11);
    k.b(COPPER, -5,28,6, 5,31,8);
    k.b(BRASS, 10,66,-10, 13,69,-7);
    k.b(COPPER, 59,66,-10, 67,69,-5);
    k.b(BRASS, 62,65,-11, 64,70,-10);
    // Sliding tooth indicator for the selected modifier, left of the target.
    k.b(IRON, -24,20,-10, -12,30,-3);
    k.b(COPPER, -23,21,-11, -13,30,-10);
    k.b(IRON, -22,23,-12, -14,28,-11);
    for (int x = -22; x < -14; x += 2) k.b(BRASS, x,28,-12, x+1,29,-11);
    // Keep the working end of the chain inside the two pull cells.
    k.b(IRON, 16,46,-14, 24,53,-2);
    k.b(COPPER, 17,47,-15, 23,52,-14);
    k.part = Part.PULL;
    for (int i = 0; i < 5; i++) {
      int y = 31 + i*4, d = i%2;
      k.b("polished_deepslate", 18+d,y,-12-d, 22-d,y+4,-10+d);
    }
    // The grip spans both standing and crouching eye lines for the confirmation.
    k.b(BRASS, 14,29,-14, 24,31,-13);
    k.b(BRASS, 14,29,-13, 24,31,-10);
    k.b(COPPER, 14,21,-13, 17,29,-10);
    k.b(COPPER, 21,21,-13, 24,29,-10);
    k.b(BRASS, 14,19,-14, 24,21,-9);
    // Cross-shaped ratchet and projecting handgrip. Maximum sweep is under eight pixels.
    k.part = Part.FIXED;
    k.b(IRON, 77,48,-11, 83,54,0);
    k.part = Part.RATCHET;
    k.b(COPPER, 73,49,-14, 87,53,-11);
    k.b(COPPER, 78,44,-14, 82,49,-11);
    k.b(COPPER, 78,53,-14, 82,58,-11);
    k.b(IRON, 77,48,-16, 83,54,-14);
    k.b(BRASS, 79,50,-17, 81,52,-16);
    k.b(WOOD, 84,50,-20, 86,52,-14);
    k.b(BRASS, 83,49,-22, 87,53,-20);
    // The ram slides inside the two guides. Leave the riser and the channel face open.
    k.part = Part.FIXED;
    k.b(TILE, 60,48,3, 66,71,5);
    k.b(VERDIGRIS, 57,48,-4, 60,68,4);
    k.b(VERDIGRIS, 66,48,-4, 69,68,4);
    k.b(TILE, 10,68,-5, 57,71,5);
    k.b(TILE, 57,68,-5, 60,71,3);
    k.b(TILE, 66,68,-5, 69,71,3);
    k.b(TILE, 0,71,3, 63,73,5);
    // Keep an open slot on the operator's side even where the pipe crosses the timber.
    for (int[] span : new int[][] {{0,13}, {24,40}, {48,63}}) {
      k.b(VERDIGRIS, span[0],70,-8, span[1],71,-5);
    }
    k.part = Part.HOOD;
    k.b("polished_deepslate", 54,56,-6, 57,67,5);
    k.b("polished_deepslate", 69,56,-6, 72,67,5);
    k.b(BRASS, 55,58,-7, 57,65,-6);
    k.b(BRASS, 69,58,-7, 71,65,-6);
  }

  /** Bellows mill. Mortised gable, hanging oil lamp and a chain-suspended cast iron die. */
  private static void mill(Kit k) {
    k.b("mossy_stone_bricks", -35,0,-20, 31,8,21);
    k.b(WOOD, -36,8,-21, 32,12,22);
    for (int x : new int[]{-29,26}) {
      k.b(IRON, x-2,4,-22, x+2,14,-20);
      k.b(COPPER, x-1,8,-23, x+1,10,-22);
    }
    k.b(PLANK, -35,12,-20, 31,15,21);
    for (int x : new int[]{-18,18}) {
      k.b("polished_deepslate", x-6,15,-3, x+6,21,15);
      k.b(COPPER, x-5,21,-3, x+5,24,13);
      k.b(WOOD, x-4,24,-3, x+4,70,11);
      k.b(IRON, x-5,70,-4, x+5,74,12);
      k.b(COPPER, x-2,71,-5, x+2,73,-4);
      // Feet of the rear buttresses.
      for (int j = 0; j < 3; j++)
        k.b(WOOD, x-3,15+16*j,11+(j==0?4:0), x+3,31+16*j,21-j*3);
      if (x > 0) k.b(IRON, x-3,24,-4, x+3,25,-3);
      k.b(WOOD, x<0?-29:22,25,1, x<0?-22:29,65,10);
      k.b(IRON, x<0?-30:23,21,0, x<0?-23:30,25,11);
    }
    k.b(WOOD, -22,24,11, -14,31,15);
    k.b(WOOD, 14,24,11, 22,31,15);
    // Two-tier stepped roof. The open truss keeps the glass visible from the side.
    k.b(WOOD, -35,74,-4, 34,80,13);
    k.b(PLANK, -37,80,-6, 37,83,16);
    k.b("cut_copper", -32,83,-7, 32,86,17);
    k.b(WOOD, -24,86,-5, 24,89,14);
    k.b("exposed_cut_copper", -16,89,-6, 16,92,15);
    k.b(IRON, -8,92,-5, 8,95,14);
    for (int x : new int[]{-18,18}) {
      k.b(IRON, x-3,74,-6, x+3,80,-4);
      k.b(BRASS, x-1,76,-7, x+1,78,-6);
    }
    k.b(WOOD, -14,28,8, -6,33,11);
    k.b(WOOD, 6,28,8, 14,33,11);
    k.b(COPPER, -14,29,-7, -7,31,8);
    k.b(COPPER, 7,29,-7, 14,31,8);
    k.b(IRON, -14,66,-7, -10,69,8);
    k.b(IRON, 10,66,-7, 14,68,8);
    k.b(WOOD, -12,71,-4, 0,74,10);
    k.b(IRON, -34,70,-14, -27,74,6);
    chain(k, -30, -11, 56, 70);
    k.b(COPPER, -33,54,-14, -27,56,-8);
    k.b(IRON, -35,52,-16, -25,54,-6);
    k.lit(0xf39a33, -34,45,-15, -26,52,-7);
    k.lit(0xffef95, -32,46,-16, -28,51,-15);
    k.b(IRON, -35,43,-16, -25,45,-6);
    k.b(WOOD, 31,0,-8, 40,5,13);
    k.b(STONE, 40,0,-20, 87,9,21);
    k.b("polished_deepslate", 40,9,-17, 87,19,19);
    k.b(IRON, 41,19,-18, 86,22,19);
    k.b(COPPER, 48,22,-14, 79,24,13);
    k.lit(0xf36d21, 52,11,-18, 74,17,-17);
    for (int x = 53; x < 74; x+=4) {
      k.b(IRON, x,10,-19, x+2,18,-18);
      k.lit(0xffc252, x+2,12,-19, x+3,15,-18);
    }
    for (int x : new int[]{44,83}) {
      k.b(WOOD, x-4,22,-5, x+4,66,15);
      k.b(IRON, x-4,22,-8, x+4,30,-5);
      k.b(COPPER, x-3,24,-9, x+3,28,-8);
      k.b(IRON, x-3,58,-8, x+3,66,-5);
    }
    k.b(WOOD, 41,66,6, 93,76,16);
    k.b(PLANK, 40,76,-6, 94,79,17);
    k.b(WOOD, 40,66,-7, 53,76,6);
    k.b(WOOD, 73,66,-7, 88,76,6);
    for (int x : new int[]{51,75}) {
      k.b(IRON, x-3,61,-14, x+3,69,-7);
      k.b(COPPER, x-2,63,-15, x+2,67,-14);
      chain(k,x,x==51 ? -11 : -9,34,61);
    }
    k.b(WOOD, 29,59,8, 40,66,15);
    k.b(PLANK, 29,54,8, 34,59,14);
    k.b(IRON, 22,66,7, 40,68,16);
    k.part = Part.HOOD;
    k.b(IRON, 48,43,-7, 78,47,7);
    k.b(COPPER, 49,43,-8, 73,45,-7);
    k.b("polished_deepslate", 51,47,-6, 75,53,6);
    k.b(IRON, 53,53,-7, 73,56,7);
    for (int x : new int[]{54,72}) {
      k.b(COPPER, x-2,47,-8, x+2,53,-6);
      k.b(BRASS, x-1,49,-9, x+1,51,-8);
    }
    k.b("chiseled_copper", 59,47,-7, 67,53,-6);
  }

  private static void chain(Kit k, int x, int z, int y, int top) {
    for (int h = y; h < top; h += 4) {
      int d = ((h-y)/4)%2;
      k.b("polished_deepslate", x-2+d,h,z-1-d, x+2-d,Math.min(top,h+4),z+1+d);
    }
  }

  /** Winged spring. The fluted aqueduct is cut from pale stone. A winged scarab closes
   * the hot plate and the stepped feathers of the same crest cup the receiver. */
  private static void spring(Kit k) {
    k.b(TILE, -35,0,-17, 35,5,17);
    k.b("sandstone_top", -32,5,-14, 32,11,16);
    k.b(VERDIGRIS, -30,11,-16, 30,13,17);
    k.b(IVORY, -26,13,-17, 26,15,18);
    k.b(TILE, -8,4,-18, 8,11,-14);
    for (int i = -1; i <= 1; i++)
      k.b(BRASS, 4*i-1,6+Math.abs(i),-19, 4*i+1,9+Math.abs(i),-18);
    for (int s : new int[]{-1,1}) {
      int x = s*18;
      k.b(TILE, x-8,15,-3, x+8,20,16);
      k.b(BRASS, x-5,20,-3, x+5,22,15);
      k.b("bone_block_side", x-4,22,-3, x+4,51,13);
      k.b("cut_sandstone", x-7,24,13, x+7,51,16);
      k.b(VERDIGRIS, x-2,31,-4, x+2,43,-3);
      k.b(TILE, x-5,51,-6, x+5,55,14);
      k.b(IVORY, x-5,55,-4, x+5,72,12);
      if (s < 0) k.b("cut_sandstone", -27,51,14, -18,67,16);
      k.b(BRASS, x-6,72,-6, x+6,75,13);
      // Each split feather is a cantilever keyed into the pillar, with a golden tip.
      for (int i = 0; i < 3; i++) {
        int a = s < 0 ? -37+i*4 : 23;
        int b = s < 0 ? -23 : 37-i*4;
        int y = 60-i*7;
        int z = s < 0 ? -10 : -1;
        k.b(VERDIGRIS, s<0?a+2:a,y+2,z, s<0?b:b-2,y+6,6);
        k.b(TILE, a,y,z-1, b,y+2,6);
        int h = s < 0 ? a : b-2;
        k.b(BRASS, h,y+2,z-1, h+2,y+6,6);
      }
    }
    k.b(TILE, -14,28,-7, -7,31,7);
    k.b(TILE, 7,28,-7, 14,31,7);
    k.b(BRASS, -14,31,-7, -10,33,7);
    k.b(BRASS, 10,31,-7, 14,33,7);
    k.b(TILE, -13,64,-5, -10,68,7);
    k.b(TILE, 10,64,-5, 13,68,7);
    k.b(IVORY, -12,71,-4, 0,75,10);
    k.b(IVORY, 0,71,5, 12,75,10);
    // Crenellations flanking the sun disc, which is carved as a square spiral.
    k.b(TILE, -33,75,-6, 33,80,14);
    k.b("cut_sandstone", -37,80,-5, 37,84,16);
    for (int x : new int[]{-30,-22,22,30}) k.b(VERDIGRIS, x-3,84,-5, x+3,89,13);
    k.b("oxidized_cut_copper", -15,84,-5, 15,88,14);
    k.b(TILE, -9,88,-4, 9,93,12);
    k.b(BRASS, -5,93,-3, 5,95,10);
    k.b(VERDIGRIS, -7,75,-9, 7,80,-6);
    k.b(TILE, -7,80,-6, 7,89,-5);
    k.b(BRASS, -5,80,-7, 5,82,-6);
    k.b(BRASS, 3,82,-7, 5,88,-6);
    k.b(BRASS, -5,86,-7, 3,88,-6);
    k.b(BRASS, -5,82,-7, -3,86,-6);
    k.lit(0xfff5a0, -1,83,-8, 1,85,-6);
    k.b(TILE, 10,64,-7, 13,68,-5);
    k.b(BRASS, 51,31,-11, 54,65,-8);
    k.b(VERDIGRIS, 50,33,-12, 55,38,-11);
    k.b(TILE, 48,63,-10, 55,66,-7);
    // Sluice corbels wrap around the back of a second smaller arch.
    k.b("sandstone_top", 35,0,-7, 38,9,15);
    k.b(TILE, 38,0,-19, 87,6,21);
    k.b(IVORY, 40,6,-16, 86,15,18);
    k.b(VERDIGRIS, 40,15,-17, 86,18,18);
    k.b(TILE, 41,18,-15, 85,21,17);
    k.b(BRASS, 48,21,-13, 78,22,14);
    k.b("polished_deepslate", 48,22,-12, 78,24,12);
    for (int x : new int[]{47,55,63,71,79}) {
      k.b(TILE, x-3,7,-17, x+3,14,-16);
      k.lit(0x37d6c1, x-2,8,-18, x+2,12,-17);
      k.lit(0xb3fff0, x-1,12,-18, x+1,13,-17);
    }
    for (int x : new int[]{44,82}) {
      k.b(VERDIGRIS, x-4,21,-6, x+4,28,17);
      k.b("sandstone_top", x-4,28,-3, x+4,57,15);
      for (int j : new int[]{-2,2})
        k.b(IVORY, x+j-1,28,-5, x+j+1,57,-3);
      k.b(BRASS, x-4,57,-6, x+4,59,17);
      k.b(TILE, x-4,59,-7, x+4,64,18);
      k.b("cut_sandstone", x-4,64,-8, x+4,72,19);
      k.b(VERDIGRIS, x-4,64,-10, x+4,73,-8);
    }
    k.b(IVORY, 23,61,6, 40,68,16);
    k.b("cut_sandstone", 33,52,6, 40,61,15);
    k.b(IVORY, 48,62,6, 78,70,16);
    k.b(TILE, 48,70,6, 78,76,16);
    k.b(VERDIGRIS, 40,73,-6, 94,78,6);
    k.b(IVORY, 40,78,-7, 96,80,18);
    k.b(VERDIGRIS, 86,73,6, 94,78,15);
    for (int x : new int[]{27,33,51,74}) {
      k.b(BRASS, x-1,67,-7, x+1,75,-6);
      k.b(BRASS, x-1,67,-6, x+1,68,6);
    }
    k.part = Part.HOOD;
    k.b(TILE, 48,43,-7, 78,46,7);
    k.b("oxidized_cut_copper", 50,46,-6, 76,52,6);
    k.b(IVORY, 53,52,-5, 73,56,6);
    k.b(BRASS, 58,46,-7, 68,54,-6);
    k.b(TILE, 60,47,-8, 66,53,-7);
    k.lit(0x6dffd7, 62,48,-9, 64,52,-8);
    for (int x : new int[]{50,68}) {
      k.b(BRASS, x,50,-7, x+8,52,-6);
      k.b(BRASS, x+2,47,-7, x+6,49,-6);
    }
  }

  /** Amethyst resonator. A sliced geode cradles the glass, with a second inverted
   * crystal on the ram. Exposed calcite forms the seam between each shell and vein. */
  private static void resonator(Kit k) {
    k.b(ROCK, -39,0,-14, 34,8,22);
    k.b("cobbled_deepslate", -31,0,-20, 26,8,-14);
    k.b(IVORY, -32,8,-15, 27,10,16);
    k.b(GEM, -29,10,-14, 24,13,15);
    k.b("obsidian", -24,13,-12, 24,15,14);
    k.b(IRON, -8,4,-21, 8,8,-20);
    k.b(ROCK, -39,8,-6, -32,32,20);
    k.b(IVORY, -26,15,-5, -24,30,15);
    k.b(IRON, -24,15,-3, -13,27,16);
    k.b(GEM, -23,27,2, -14,41,14);
    k.b(GEM, -14,28,-6, -7,31,6);
    k.b(GEM, 7,28,-6, 14,31,6);
    k.b(ROCK, 14,15,-3, 29,27,19);
    k.b(IVORY, 14,27,-3, 27,30,16);
    k.b(GEM, 14,30,-3, 24,41,15);
    k.b(ROCK, -36,31,3, -23,69,18);
    k.b("obsidian", -30,69,3, -15,83,16);
    k.b("cobbled_deepslate", -34,67,-13, -24,77,3);
    k.b(IVORY, -23,41,3, -20,69,15);
    k.b(GEM, -20,41,4, -16,69,13);
    k.b(ROCK, 24,30,8, 36,50,20);
    k.b(ROCK, 14,41,-2, 21,55,15);
    k.b(IVORY, 21,50,7, 34,55,18);
    k.b("obsidian", 14,55,2, 30,68,16);
    // A seam of growing crystals arches over the top of the inspection window.
    k.b(IRON, -15,66,-5, -10,70,10);
    k.b(IRON, 10,66,-5, 14,68,10);
    k.b(ROCK, -15,74,-3, 29,81,15);
    k.b(GEM, -15,71,-6, 0,74,11);
    k.b(IVORY, -10,81,-3, 29,83,12);
    k.b(ROCK, -27,83,-4, -10,86,12);
    k.b("obsidian", -10,83,-2, 12,87,10);
    crystal(k, -32,32,-4,7,16);
    crystal(k, -24,34,-13,5,27);
    crystal(k, -17,32,-6,4,9);
    crystal(k, -21,86,2,5,10);
    k.b(GEM, -16,87,1, -8,91,9);
    k.b("purpur_block", -15,91,2, -9,93,8);
    k.b(GEM, 13,83,0, 24,90,10);
    k.b(GEM, 16,90,2, 24,93,8);
    k.lit(0xbc96ff, 19,84,-1, 22,90,0);
    crystal(k, 27,83,5,3,12);
    crystal(k, 33,55,13,3,9);
    k.b(ROCK, 34,0,1, 40,8,14);
    k.b("cobbled_deepslate", 40,0,-14, 88,7,21);
    k.b(IRON, 42,0,-17, 86,7,-14);
    k.b("obsidian", 40,7,-14, 88,15,18);
    k.b("budding_amethyst", 48,7,-15, 78,15,-14);
    k.b(IVORY, 43,15,-15, 85,17,16);
    k.b(GEM, 48,17,-14, 78,20,13);
    k.b(IRON, 48,20,-13, 78,24,13);
    k.lit(0x9248cf, 51,20,-14, 75,22,-13);
    k.lit(0xffb8ff, 56,22,-14, 70,23,-13);
    // Unequal shoulders of an upright tuning fork. Copper shoes hold the vibration in.
    k.b(ROCK, 39,17,0, 47,41,16);
    k.b(IVORY, 39,41,0, 47,44,16);
    k.b("obsidian", 39,44,1, 47,69,15);
    k.b(COPPER, 40,60,-6, 46,66,1);
    k.b(ROCK, 79,17,-2, 88,60,19);
    k.b(IVORY, 79,60,-2, 88,63,17);
    k.b("obsidian", 77,63,-2, 88,74,16);
    crystal(k, 44,17,-9,4,20);
    crystal(k, 82,17,-9,4,12);
    crystal(k, 51,60,-10,4,16);
    crystal(k, 75,64,-10,3,13);
    k.b(ROCK, 37,69,6, 54,74,18);
    k.b("obsidian", 47,62,6, 77,69,13);
    k.b(GEM, 54,69,6, 77,74,15);
    k.b(ROCK, 88,65,0, 94,74,14);
    k.b(IRON, 34,74,-5, 97,76,17);
    k.b(GEM, 43,76,-4, 69,79,14);
    k.b("obsidian", 40,56,-12, 54,60,1);
    k.b("obsidian", 72,60,-12, 85,64,-2);
    k.b(GEM, 58,59,-10, 68,62,-8);
    k.b(TILE, 58,62,-10, 68,66,-8);
    k.b(IRON, 37,64,0, 39,70,6);
    k.part = Part.HOOD;
    k.b(IRON, 48,43,-7, 78,45,7);
    k.b(GEM, 56,45,-6, 70,49,6);
    k.b(GEM, 53,49,-7, 73,54,7);
    k.lit(0xb774ef, 60,45,-7, 66,49,-6);
    k.lit(0xf2ceff, 61,49,-8, 65,54,-7);
    k.b(COPPER, 50,54,-7, 76,56,7);
    k.b("obsidian", 49,45,-6, 53,54,6);
    k.b("obsidian", 73,45,-6, 77,54,6);
  }

  private static void crystal(Kit k, int x, int y, int z, int r, int height) {
    int h = y+height;
    k.b(GEM, x-r,y,z-r, x+r,h-4,z+r);
    k.b(GEM, x-r+1,h-4,z-r+1, x+r-1,h-1,z+r-1);
    k.b("purpur_block", x-r+2,h-1,z-r+2, x+r-2,h,z+r-2);
    k.lit(0xd490ff, x-1,y+2,z-r-1, x+1,h-4,z-r);
    k.lit(0xfbd6ff, x-1,h-4,z-r, x+1,h-2,z-r+1);
  }

  static void bounds(WorkshopGeometry g, int design) {
    for (Layer layer : layers(design)) {
      int drop = switch (layer.part) {
        case HOOD -> 19;
        case PULL -> 3;
        default -> 0;
      };
      for (Block b : layer.blocks)
        g.box(0, b.x,b.y-drop,b.z, b.X,b.Y,b.Z);
    }
    // Swept handgrip remains inside a single column of the frame.
    g.box(0, 72,43,-22, 88,59,-11);
  }
}
