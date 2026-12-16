package com.example.examplemod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The three presses share the same work positions, facing north.
 * Keep the same groups for drawing and picking. The operator stands at negative Z. */
public final class IronPressModel {
  private IronPressModel() {}

  public enum Part { FIXED, PULL, HOOD, RATCHET, STAR, WINGS, SCOPE }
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
      TILE = "dark_prismarine", LIGHT = "metal";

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
      case 0 -> { mill(k); millControls(k); }
      case 1 -> suncomb(k);
      case 2 -> moonfall(k);
    }
    return k.layers();
  }

  private static void millControls(Kit k) {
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
    // Copper-lined mortise flush with the apron. Two vanes point into the drip tray.
    k.b(TILE, -6,15,-8, 6,16,8);
    for (int x : new int[]{-8,6}) {
      k.b(COPPER, x,15,-8, x+2,17,8);
      k.b(BRASS, x,17,-5, x+2,18,-3);
      k.b(BRASS, x,17,3, x+2,18,5);
    }
    k.b(VERDIGRIS, -4,15,-19, 4,16,-12);
    k.b(BRASS, -2,15,-20, 2,16,-19);
    k.b(IRON, -7,4,-22, 7,14,-20);
    k.b(COPPER, -6,5,-23, 6,13,-22);
    k.b(TILE, -4,6,-24, 4,8,-23);
    k.b(TILE, -2,8,-24, 2,11,-23);
    k.b(BRASS, -1,11,-24, 1,12,-23);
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
    k.b(IRON, 16,46,-14, 24,53,-3);
    k.b(COPPER, 17,47,-15, 23,52,-14);
    k.part = Part.PULL;
    for (int i = 0; i < 4; i++) {
      int y = 31 + i*4, d = i%2;
      k.b("polished_deepslate", 18+d,y,-12-d, 22-d,Math.min(46,y+4),-10+d);
    }
    // The grip spans both standing and crouching eye lines for the confirmation.
    k.b(BRASS, 14,29,-14, 24,31,-13);
    k.b(BRASS, 14,29,-13, 24,31,-10);
    k.b(COPPER, 14,21,-13, 17,29,-10);
    k.b(COPPER, 21,21,-13, 24,29,-10);
    k.b(BRASS, 14,19,-14, 24,21,-9);
    // Cross-shaped ratchet and projecting handgrip. Maximum sweep is under eight pixels.
    k.part = Part.FIXED;
    k.b(IRON, 77,48,-11, 83,54,-5);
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
    k.b(TILE, 60,56,3, 66,71,5);
    k.b(VERDIGRIS, 57,56,-4, 60,68,4);
    k.b(VERDIGRIS, 66,56,-4, 69,68,4);
    k.b(TILE, 10,68,-5, 57,71,5);
    k.b(TILE, 57,68,-5, 60,71,3);
    k.b(TILE, 66,68,-5, 69,71,3);
    k.b(TILE, 0,71,3, 63,73,5);
    k.b(VERDIGRIS, 0,70,-8, 6,71,-7);
    // Keep an open slot on the operator's side even where the pipe crosses the timber.
    for (int[] span : new int[][] {{6,13}, {24,40}, {48,63}}) {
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
    k.b(WOOD, -36,8,-20, 32,12,22);
    for (int x : new int[]{-29,26}) {
      k.b(IRON, x-2,4,-22, x+2,14,-20);
      k.b(COPPER, x-1,8,-23, x+1,10,-22);
    }
    k.b(PLANK, -35,12,-20, 31,15,21);
    for (int x : new int[]{-18,18}) {
      k.b("polished_deepslate", x-6,15,-3, x+6,21,15);
      k.b(COPPER, x-5,21,-3, x+5,24,13);
      k.b(WOOD, x-4,24,-3, x+4,68,11);
      if (x < 0) {
        k.b(IRON, x-5,68,-4, x+5,74,12);
        k.b(COPPER, x-2,71,-5, x+2,73,-4);
      } else {
        // The trough passes cleanly through the mortise on the right.
        k.b(IRON, x-5,68,5, x+5,74,12);
        k.b(IRON, x-5,73,3, x+5,74,5);
      }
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
    k.b(COPPER, -12,29,-7, -7,30,8);
    k.b(COPPER, -14,30,-7, -7,31,8);
    k.b(COPPER, 7,29,-7, 14,31,8);
    k.b(IRON, -14,66,-7, -10,68,8);
    k.b(IRON, 10,66,-7, 14,68,8);
    k.b(WOOD, -12,71,-4, 0,74,10);
    k.b(IRON, -34,70,-14, -27,74,6);
    chain(k, -30, -11, 56, 70);
    k.b(COPPER, -33,54,-14, -27,56,-8);
    k.b(IRON, -35,52,-16, -25,54,-6);
    k.b("shroomlight", -0xffcd75, -34,45,-15, -26,52,-7);
    for (int x : new int[]{-35,-26}) k.b(COPPER, x,45,-15, x+1,52,-7);
    k.lit(0xffef95, -32,46,-16, -28,51,-15);
    k.b(IRON, -35,43,-16, -25,45,-6);
    k.b(WOOD, 31,0,-8, 40,5,13);
    k.b(STONE, 40,0,-20, 87,9,21);
    k.b("polished_deepslate", 40,9,-17, 87,19,19);
    k.b(IRON, 41,19,-18, 86,22,19);
    k.b(COPPER, 48,22,-14, 79,24,13);
    k.b("lava_still", -0xffcf87, 52,11,-18, 74,17,-17);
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
    k.b(WOOD, 40,66,-7, 53,68,6);
    k.b(WOOD, 40,68,5, 53,74,6);
    k.b(WOOD, 40,74,-7, 53,76,6);
    k.b(IRON, 40,68,-7, 53,70,-5);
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

  private static final String HONEY = "honeycomb_block", WAX = "yellow_terracotta",
      HUSK = "stripped_mangrove_log", LEAF = "moss_block", SHADE = "green_terracotta",
      PETAL = "cherry_planks", ROSE = "pink_wool", POLLEN = "yellow_wool",
      WING = "light_blue_wool", LACE = "white_wool", INK = "black_wool";

  // Bottom to top, following the course a worker takes through the comb.
  public static final List<Seat> WELLS = List.of(new Seat(14,39,-9), new Seat(0,39,-9), new Seat(-14,39,-9),
      new Seat(-21,50,-9), new Seat(-7,50,-9), new Seat(7,50,-9), new Seat(21,50,-5),
      new Seat(14,61,-9), new Seat(0,61,-9), new Seat(-14,61,-9), new Seat(-7,72,-9), new Seat(7,72,-9));

  public record Seat(int x, int y, int front) {}

  /** Suncomb. The twelve measures are the cells of a hanging hive. A worker
   * drinks from the open blossom and feeds the comb one chamber at a time. */
  private static void suncomb(Kit k) {
    // Roots of an apple tree rise out of two mossy banks.
    k.b("rooted_dirt", -37,0,-14, 87,4,17);
    k.b(LEAF, -36,4,-15, 32,8,19);
    k.b(SHADE, -22,8,-10, 24,11,13);
    k.b(HUSK, 28,8,1, 37,71,15);
    k.b(WOOD, 37,4,5, 42,51,16);
    k.b(WOOD, 24,8,13, 28,51,17);
    k.b(HUSK, 32,4,-6, 44,8,1);
    k.b(HUSK, 11,8,13, 24,12,18);
    k.b(WOOD, 24,12,5, 27,25,13);
    k.b(LEAF, -35,8,0, -24,19,14);
    k.b(SHADE, -32,19,3, -25,23,12);
    k.b(HUSK, -24,11,-3, -13,22,11);
    k.b(WOOD, -24,19,-10, -13,22,-3);
    k.b(WAX, -24,22,-11, -12,29,5);
    k.b(IRON, -22,23,-12, -14,28,-11);
    for (int x=-22; x<-14; x+=2) k.b(HONEY, x,29,-10, x+1,30,-7);
    // A golden pollen bed ringed in cupped petals.
    k.b(LEAF, -9,11,-9, 9,13,10);
    k.b(POLLEN, -7,13,-7, 7,16,7);
    k.b(PETAL, -6,13,-12, 6,15,-7);
    k.b(ROSE, -4,15,-13, 4,17,-11);
    k.b(PETAL, -6,13,7, 6,17,12);
    for (int x : new int[]{-12, 7}) {
      k.b(PETAL, x,13,-7, x+5,17,8);
      k.b(ROSE, x+1,17,-6, x+4,19,6);
    }
    k.b("stripped_birch_log", -4,8,-12, 4,11,-10);
    k.b(LEAF, 15,11,-6, 23,15,10);
    k.b(LEAF, 22,15,2, 24,21,12);
    // A long hooked bough with sprays of blossom overhanging both ends.
    k.b(WOOD, 16,71,4, 37,79,16);
    k.b(HUSK, -30,79,-2, 33,85,15);
    k.b(WOOD, -34,77,2, -30,84,12);
    k.b(LEAF, -37,85,-5, -21,89,18);
    k.b(SHADE, -21,85,-4, 13,88,13);
    k.b(LEAF, -29,89,-1, -5,94,15);
    k.b(LEAF, -21,88,0, -5,89,14);
    k.b(LEAF, 13,85,-7, 38,90,17);
    k.b(LEAF, 7,90,-3, 27,95,12);
    k.b(SHADE, 7,88,0, 13,90,12);
    k.b(SHADE, -39,71,1, -34,84,13);
    k.b(LEAF, -38,70,-12, -26,77,1);
    k.b(LEAF, 16,72,-11, 24,80,-2);
    k.b(LEAF, 24,71,-6, 39,79,4);
    blossom(k, -30,74,-12);
    blossom(k, 18,75,-11);
    // A trailing vine beside the exposed comb.
    k.b(SHADE, -35,45,1, -33,71,4);
    k.b(LEAF, -38,56,-11, -32,63,1);
    k.b(LEAF, -35,43,-9, -31,48,1);
    k.b(SHADE, -34,35,-4, -32,43,-1);
    k.b(LEAF, -37,33,-11, -31,37,-4);
    // Concave comb. Each cell has a recessed honey floor behind its wax rim.
    for (var cell : WELLS) comb(k, cell.x, cell.y, cell.front);
    k.b(HONEY, -11,78,0, 11,79,10);
    k.b(HONEY, -4,30,-6, 4,33,7);
    k.b(WAX, -3,27,-5, 3,30,4);
    k.b(HONEY, -2,25,-3, 2,27,2);
    k.b(HONEY, -20,31,1, -17,34,6);
    k.b(HONEY, -19,29,2, -17,31,5);
    // The player pulls an amber droplet directly out of the lowest cell.
    k.part = Part.PULL;
    k.b(WAX, 17,26,-12, 20,37,-10);
    k.b(HONEY, 15,22,-14, 22,26,-8);
    k.b(BRASS, 14,20,-15, 23,22,-8);
    k.b(HONEY, 16,19,-14, 21,20,-8);
    k.b("sandstone_top", 16,24,-15, 18,26,-14);
    k.part = Part.FIXED;
    k.b(WAX, 16,37,-12, 21,40,-10);
    k.b(WAX, 19,37,-10, 21,40,-9);
    bee(k);
  }

  private static void blossom(Kit k, int x, int y, int z) {
    k.b(PETAL, x-5,y-2,z-2, x+5,y+2,z);
    k.b(ROSE, x-2,y+2,z-2, x+2,y+5,z);
    k.b(ROSE, x-2,y-5,z-2, x+2,y-2,z);
    k.b(POLLEN, x-2,y-2,z-3, x+2,y+2,z-2);
  }

  private static void comb(Kit k, int x, int y, int z) {
    k.b(HONEY, x-7,y-3,z+2, x+7,y+3,10);
    k.b(WOOD, x-5,y-3,z+1, x+5,y+3,z+2);
    k.b(WAX, x-7,y-3,z, x-5,y+3,z+2);
    k.b(WAX, x+5,y-3,z, x+7,y+3,z+2);
    k.b(WAX, x-5,y-5,z, x+5,y-3,10);
    k.b(POLLEN, x-5,y+3,z, x+5,y+5,10);
    k.b(HONEY, x-3,y-6,z+1, x+3,y-5,10);
    k.b(HONEY, x-3,y+5,z+1, x+3,y+6,10);
  }

  private static void bee(Kit k) {
    // The donor rests in a second, larger flower on the other side of the tree.
    k.b(LEAF, 44,4,-14, 86,9,17);
    k.b(SHADE, 58,9,-6, 69,17,8);
    k.b(LEAF, 46,12,-9, 58,17,9);
    k.b(LEAF, 69,10,-7, 79,15,10);
    k.b(LEAF, 79,13,-8, 86,18,11);
    k.b(ROSE, 49,17,-12, 78,21,13);
    k.b(POLLEN, 52,21,-9, 74,24,10);
    k.b(PETAL, 54,20,-16, 73,23,-12);
    k.b(ROSE, 57,18,-17, 70,20,-12);
    k.b(PETAL, 53,21,10, 73,27,16);
    for (int x : new int[]{43,74}) {
      k.b(PETAL, x,21,-11, x+9,26,14);
      k.b(ROSE, x+2,26,-10, x+7,29,12);
      k.b(SHADE, x+1,29,-3, x+3,45,11);
      k.b(LEAF, x,32,-11, x+5,37,-3);
      k.b(LEAF, x+2,37,-12, x+7,40,-4);
    }
    // Alternating bands continue across the back and underneath the abdomen.
    for (int i=0; i<4; i++) {
      int z = 1+i*5;
      k.b(i%2==0 ? INK : POLLEN, 49,49,z, 78,67,z+5);
    }
    k.b(INK, 54,52,21, 73,64,23);
    k.b(POLLEN, 48,48,-11, 78,68,1);
    k.b(WAX, 50,45,-8, 76,48,1);
    for (int x : new int[]{49,71}) {
      k.b(INK, x,53,-12, x+6,62,-11);
      k.b(LACE, x+1,59,-13, x+4,62,-12);
      k.b(WING, x+3,53,-13, x+6,55,-12);
      k.b(INK, x+1,68,-11, x+4,74,-7);
      k.b(WOOD, x-1,74,-12, x+5,77,-6);
      k.b(INK, x+1,41,-7, x+4,45,-3);
      k.b(INK, x+1,43,7, x+4,49,11);
    }
    k.b(HONEY, 56,52,-12, 70,54,-11);
    // Wings rise behind the antennae and drop two pixels during extraction.
    k.part = Part.WINGS;
    k.b(WING, 42,63,2, 49,69,16);
    k.b(LACE, 40,69,1, 50,74,16);
    k.b(WING, 39,74,1, 47,78,16);
    k.b(WING, 78,62,0, 86,68,16);
    k.b(LACE, 78,68,-1, 93,73,17);
    k.b(WING, 85,73,0, 99,79,16);
    k.b(LACE, 92,74,-1, 97,77,0);
    k.part = Part.FIXED;
    k.b(INK, 78,49,-11, 83,53,4);
    // The worker's tongue telescopes down to the pollen bed.
    k.part = Part.HOOD;
    k.b(WOOD, 59,44,-5, 67,45,0);
    k.b(HONEY, 58,43,-6, 68,44,1);
    k.part = Part.RATCHET;
    k.b(WOOD, 78,49,-14, 82,53,-11);
    k.b(PETAL, 73,49,-16, 87,53,-14);
    k.b(ROSE, 78,44,-16, 82,49,-14);
    k.b(ROSE, 78,53,-16, 82,58,-14);
    k.b(POLLEN, 77,48,-18, 83,54,-16);
  }

  private static final String PEARL = "workshop/moon_ivory", GILT = "workshop/moon_brass",
      ENAMEL = "workshop/moon_enamel", VIOLET = "workshop/moon_amethyst",
      PRISM = "workshop/moon_prism", INLAY = "block/ancient_crystal_side";

  /** Moonfall. The twelve sockets are set into the arc, with a suspended crystal
   * between its tips and a clear path from the eyepiece to the crystal's heart. */
  private static void moonfall(Kit k) {
    // A common chamfered foot ties the two work surfaces together.
    k.b(ENAMEL, -39,0,-13, 87,4,18);
    k.b(ENAMEL, -34,0,-17, 82,4,-13);
    k.b(ENAMEL, -34,0,18, 82,4,22);
    k.b(GILT, -38,4,-12, 86,5,17);
    k.b(GILT, -33,4,-16, 81,5,-12);
    k.b(GILT, -33,4,17, 81,5,21);
    k.b(ENAMEL, -37,5,-11, 85,9,16);
    k.b(ENAMEL, -32,5,-15, 80,9,-11);
    k.b(ENAMEL, -32,5,16, 80,9,20);
    for (int x : new int[]{-30, 25, 49, 75}) {
      k.b(GILT, x,5,-16, x+3,9,-15);
      k.b(VIOLET, x+1,6,-17, x+2,8,-16);
    }
    // Recessed reflecting basin, with the selection scale set into its left cheek.
    k.b(PEARL, -26,9,-12, 24,11,15);
    k.b(ENAMEL, -24,11,-11, 22,13,14);
    k.b(GILT, -11,13,-13, 11,14,11);
    k.b(INLAY, -8,14,-10, 8,15,8);
    k.b("water_still", -0x98f7ff, -7,15,-7, 7,16,7);
    for (int x : new int[]{-11, 8}) k.b(PEARL, x,14,-10, x+3,16,10);
    k.b(PEARL, -9,14,-13, 9,16,-10);
    k.b(PEARL, -8,14,8, 8,16,11);
    k.b(GILT, -3,12,-14, 3,17,-13);
    k.b(PRISM, -2,13,-15, 2,16,-14);
    k.b(ENAMEL, -24,13,-9, -12,28,13);
    k.b(INLAY, -22,15,-10, -14,21,-9);
    k.b(GILT, -24,22,-11, -12,29,-9);
    k.b(ENAMEL, -22,23,-12, -14,28,-11);
    k.b(VIOLET, -23,28,-8, -13,30,10);
    // The back of the well rises to meet the moon. Leave room for the target.
    k.b(ENAMEL, -12,13,11, 12,26,14);
    k.b(INLAY, -10,16,10, 10,26,11);
    k.b(PEARL, -5,25,-3, 5,26,10);
    k.b(GILT, -3,24,-3, 3,25,4);
    k.b(ENAMEL, 12,13,5, 20,30,13);
    for (int x : new int[]{-33,26}) {
      k.b(ENAMEL, x,9,0, x+6,20,14);
      k.b(GILT, x,20,-1, x+6,22,15);
      k.b(VIOLET, x+1,22,1, x+5,25,13);
      k.b(PEARL, x+2,25,3, x+4,x < 0 ? 39 : 36,11);
    }
    // Infusion pendant. The thin folded bail meets the moving cable at y=32.
    k.b(GILT, 16,32,-13, 21,34,-4);
    k.part = Part.PULL;
    k.b(GILT, 18,27,-11, 19,32,-10);
    k.b(GILT, 17,25,-14, 20,27,-8);
    k.b(GILT, 15,21,-14, 22,25,-8);
    k.b(GILT, 17,19,-14, 20,21,-8);
    k.b(PRISM, 16,22,-15, 21,24,-14);
    k.b(PRISM, 18,20,-15, 19,22,-14);
    k.b(PRISM, 18,24,-15, 19,26,-14);
    k.part = Part.FIXED;
    crescent(k);
    starChart(k);
    pendant(k);
    telescope(k);
  }

  public static final List<Seat> STARS = List.of(new Seat(11,34,-9), new Seat(2,32,-9), new Seat(-7,32,-9),
      new Seat(-16,35,-9), new Seat(-23,40,-9), new Seat(-28,47,-9), new Seat(-30,56,-9), new Seat(-30,65,-9),
      new Seat(-26,73,-10), new Seat(-21,80,-7), new Seat(-13,85,-6), new Seat(-4,89,-6));

  private static void crescent(Kit k) {
    // Each course has a thin gilt back, a broad porcelain face and a beveled inner edge.
    for (int[] row : new int[][] {
        {-11,26,12,29}, {-17,29,18,32}, {-22,32,23,35}, {-26,35,28,38},
        {-30,38,-3,42}, {-33,42,-10,46}, {-36,46,-14,51}, {-38,51,-17,56},
        {-39,56,-18,65}, {-38,65,-17,70}, {-36,70,-14,75}, {-33,75,-9,79},
        {-30,79,-2,83}, {-26,83,27,86}, {-22,86,24,89}, {-17,89,20,92},
        {-11,92,15,94}, {-5,94,9,96}}) {
      int x = row[0], y = row[1], X = row[2], Y = row[3];
      k.b(GILT, x,y,-3, x+2,Y,14);
      k.b(PEARL, x+2,y,-4, X-4,Y,15);
      k.b(VIOLET, X-4,y,-3, X-2,Y,14);
      k.b(PEARL, X-2,y,-1, X,Y,12);
      k.b(ENAMEL, x+3,y,15, X-4,Y,17);
    }
    // Sharpen the horns. The forward edge of the narrow central bay ends at z=-8.
    k.b(PEARL, 12,38,-5, 27,41,14);
    k.b(GILT, 18,41,-4, 27,43,13);
    k.b(PRISM, 23,43,-2, 26,45,10);
    k.b(PEARL, 12,79,-5, 31,83,14);
    k.b(PEARL, 21,75,-4, 34,79,13);
    k.b(GILT, 27,72,-3, 35,75,12);
    k.b(PRISM, 31,69,-1, 34,72,10);
    k.b(GILT, 21,75,-9, 24,79,-4);
    // A narrow midnight rail frames the twelve measures. Keep each aperture clear.
    for (var s : STARS) {
      int x = s.x, y = s.y, z = s.front();
      k.b(GILT, x-3,y-3,z+1, x+3,y+3,-4);
      k.b(ENAMEL, x-2,y-2,z, x+2,y+2,z+1);
    }
  }

  /** The reverse is a night sky. Small brass dots trace the arc between its stars. */
  private static void starChart(Kit k) {
    int[][] stars = {{12,34}, {-5,32}, {-20,40}, {-29,55}, {-26,70}, {-14,84}, {1,89}, {14,86}};
    for (int i = 0; i < stars.length; i++) {
      int x = stars[i][0], y = stars[i][1];
      int r = (i & 1) == 0 ? 1 : 2;
      k.b(GILT, x-r,y,17, x+r+1,y+1,18);
      k.b(GILT, x,y-r-1,17, x+1,y,18);
      k.b(GILT, x,y+1,17, x+1,y+r+2,18);
      k.b(PEARL, x,y,18, x+1,y+1,19);
      if (i == 0) continue;
      int dx = stars[i-1][0]-x, dy = stars[i-1][1]-y;
      for (int step = 1; step < 4; step++) {
        int u = x+Math.round(dx*step/4F), v = y+Math.round(dy*step/4F);
        k.b(GILT, u,v,17, u+1,v+1,18);
      }
    }
    // Waxing, full and waning moons on the back of the reflecting pool.
    k.b(GILT, -11,14,14, 11,25,15);
    k.b(ENAMEL, -10,15,15, 10,24,16);
    for (int x : new int[]{-7, 0, 7}) {
      k.b(PEARL, x-1,17,16, x+2,22,17);
      k.b(PEARL, x-2,18,16, x-1,21,17);
      k.b(PEARL, x+2,18,16, x+3,21,17);
      if (x != 0) {
        int edge = x < 0 ? x : x-2;
        k.b(ENAMEL, edge,18,17, edge+3,21,18);
      }
    }
  }

  private static void pendant(Kit k) {
    k.b(GILT, 0,74,1, 2,80,3);
    k.b(GILT, -2,80,-1, 4,83,5);
    k.b(GILT, -1,78,-9, 3,80,1);
    k.part = Part.STAR;
    // A four-point cut crystal, edged in amethyst and gold. The rear is also finished.
    k.b(GILT, -5,55,-9, 7,67,8);
    k.b(VIOLET, -3,51,-5, 5,55,6);
    k.b(VIOLET, -3,67,-5, 5,71,6);
    k.b(VIOLET, -10,57,-9, -5,65,9);
    k.b(VIOLET, 7,57,-9, 12,65,9);
    k.b(PEARL, -1,47,-3, 3,51,4);
    k.b(PEARL, -1,71,-3, 3,74,4);
    k.b(PEARL, -14,59,-3, -10,63,4);
    k.b(PEARL, 12,59,-3, 16,63,4);
    for (int i = 0; i < 4; i++) {
      int r = 7 - 2*i, y = 60 + 2*i;
      k.b(PRISM, 1-r,y,-10, 1+r,y+2,-9);
      if (i > 0) k.b(PRISM, 1-r,120-y,-10, 1+r,122-y,-9);
    }
    k.b(GILT, 0,56,-11, 2,66,-10);
    k.b(GILT, -2,60,-11, 0,62,-10);
    k.b(GILT, 2,60,-11, 4,62,-10);
    k.lit(0xfff8cb, 0,60,-12, 2,62,-11);
    k.b(VIOLET, -4,56,8, 6,66,9);
    k.b(PEARL, 0,57,9, 2,65,10);
    k.b(PEARL, -2,60,9, 0,62,10);
    k.b(PEARL, 2,60,9, 4,62,10);
    k.b(GILT, 0,60,10, 2,62,11);
    k.part = Part.FIXED;
  }

  // The pivot above the donor tray is shared by the mesh and the voxelized pick surface.
  public static final int PIVOT_X = 63, PIVOT_Y = 60;
  public static final float SIGHT_ANGLE = -20;

  /** A beveled optical tube made of three courses. The eyepiece and objective
   * share one sight line, even at the changes in diameter. */
  private static void tube(Kit k, String material, int x, int X, int y, int radius) {
    int bevel = Math.max(1, radius / 3);
    int r = radius - bevel;
    k.b(material, x,y-r,1-radius, X,y+r,1+radius);
    k.b(material, x,y+r,1-r, X,y+radius,1+r);
    k.b(material, x,y-radius,1-r, X,y-r,1+r);
  }

  private static void telescope(Kit k) {
    // An open fork carries the trunnions. The donor rises between them.
    k.b(PEARL, 42,9,-12, 84,11,16);
    k.b(ENAMEL, 49,11,-10, 76,13,14);
    k.b(GILT, 50,13,-11, 76,15,12);
    k.b(ENAMEL, 52,15,-10, 74,19,11);
    k.b(PEARL, 54,16,-11, 72,19,-10);
    k.b(VIOLET, 53,19,-9, 73,21,10);
    k.b(GILT, 51,21,-11, 75,22,11);
    k.b(PEARL, 53,22,-9, 73,23,9);
    k.b(PRISM, 56,23,-7, 70,24,7);
    for (int x : new int[]{45, 80}) {
      int top = x == 45 ? 49 : 57;
      k.b(ENAMEL, x-4,11,-12, x+4,16,13);
      k.b(GILT, x-4,16,-13, x+4,18,14);
      k.b(PEARL, x-3,18,-11, x+3,25,12);
      k.b(ENAMEL, x-3,25,-11, x+3,31,12);
      k.b(GILT, x-3,31,-12, x+3,33,13);
      // Split each arm around the barrel, with a crystal spine on the front.
      for (int z : new int[]{-14, 10}) {
        k.b(PEARL, x-2,33,z, x+2,top,z+5);
        k.b(GILT, x-3,33,z, x-2,top,z+5);
        k.b(GILT, x+2,33,z, x+3,top,z+5);
      }
      k.b(INLAY, x-2,18,-12, x+2,31,-11);
      k.b(ENAMEL, x-4,top,-15, x+4,top+7,16);
      k.b(GILT, x-3,top+1,-16, x+3,top+6,-15);
      k.b(PRISM, x-2,top+2,-17, x+2,top+5,-16);
      k.b(GILT, x-3,top+1,16, x+3,top+6,17);
      k.b(VIOLET, x-2,top+2,17, x+2,top+5,18);
    }
    // The draw wheel keeps its old axis, swept space and independent crank.
    k.b(ENAMEL, 75,47,-15, 85,56,-14);
    k.part = Part.RATCHET;
    k.b(GILT, 74,49,-17, 86,53,-15);
    k.b(GILT, 78,45,-17, 82,49,-15);
    k.b(GILT, 78,53,-17, 82,57,-15);
    k.b(VIOLET, 77,48,-18, 83,54,-17);
    k.b(PRISM, 79,50,-19, 81,52,-18);
    k.b(PEARL, 83,49,-20, 86,53,-17);
    // The optic below the tube converges to a point directly above the tray.
    k.part = Part.FIXED;
    k.b(ENAMEL, 56,49,-6, 70,55,8);
    k.b(GILT, 57,47,-7, 69,49,8);
    k.b(VIOLET, 59,45,-5, 67,47,7);
    k.b(PRISM, 61,42,-3, 65,45,5);

    k.part = Part.SCOPE;
    tube(k, PRISM, 25,27,60,3);
    tube(k, GILT, 27,29,60,5);
    tube(k, ENAMEL, 29,35,60,4);
    tube(k, GILT, 35,37,60,8);
    tube(k, PEARL, 37,46,60,7);
    tube(k, GILT, 46,48,60,8);
    tube(k, VIOLET, 48,53,60,7);
    tube(k, GILT, 53,55,60,8);
    tube(k, ENAMEL, 55,73,60,9);
    tube(k, GILT, 73,75,60,10);
    tube(k, INLAY, 75,81,60,10);
    tube(k, GILT, 81,85,60,11);
    tube(k, ENAMEL, 85,91,60,4);
    k.b(GILT, 91,57,-7, 94,63,9);
    k.b(GILT, 91,55,-5, 94,57,7);
    k.b(GILT, 91,63,-5, 94,65,7);
    k.b(PRISM, 94,56,-4, 95,64,6);
    // Graduations on the drawtube and a narrow finder on two brass shoes.
    k.b(GILT, 55,56,-9, 73,57,-8);
    k.b(GILT, 55,59,10, 73,60,11);
    // Forward saddle of the finder.
    k.b(ENAMEL, 54,67,-10, 56,71,11);
    for (int x = 56; x < 73; x += 2)
      k.b(PEARL, x,57,-9, x+1,x%4 == 0 ? 60 : 59,-8);
    for (int x : new int[]{56, 65}) k.b(GILT, x,69,-2, x+2,72,4);
    tube(k, GILT, 50,52,74,3);
    tube(k, ENAMEL, 52,68,74,2);
    tube(k, GILT, 68,70,74,3);
    tube(k, PRISM, 70,72,74,2);
    k.part = Part.FIXED;
  }

  // Build only after the well and socket positions have been initialized.
  private static final List<List<Layer>> PRESSES = List.of(build(0), build(1), build(2));

  /** The travelling die, crank and star occupy just their current positions. */
  public record Pose(float close, float descent, float pull, double wings) {
    public float turn() { return -143 * close; }

    public double lift(Part part) {
      return switch (part) {
        case HOOD -> -19 * close;
        case PULL -> -3 * pull;
        case WINGS -> wings;
        case STAR -> -6 * descent;
        default -> 0;
      };
    }

    // Extend the cable into the housing while pulling, including the last partial link.
    public void cable(WorkshopGeometry g, int design) {
      if (design == 2 && descent > 0) {
        g.material(GILT);
        g.box(0xffffff, 0,74-6*descent,1, 2,74,3);
      }
      if (pull <= 0) return;
      switch (design) {
        case 0 -> {
          g.material("polished_deepslate");
          g.box(0xffffff, 19,46-3*pull,-13, 21,46,-9);
        }
        case 1 -> {
          g.material("yellow_terracotta");
          g.box(0xffffff, 17,37-3*pull,-12, 20,37,-10);
        }
        case 2 -> {
          g.material(GILT);
          g.box(0xffffff, 18,32-3*pull,-11, 19,32,-10);
        }
      }
    }
  }

  public static Pose pose(int phase, float t, float pull) {
    float close = phase == WorkshopProcess.DISTILL
        ? GuardianFoundryModel.ease(t, .06F, .31F) - GuardianFoundryModel.ease(t, .66F, .94F) : 0;
    float descent = phase == WorkshopProcess.INFUSE
        ? GuardianFoundryModel.ease(t, 0, .19F) - GuardianFoundryModel.ease(t, .79F, 1) : 0;
    return new Pose(close, descent, pull, close * (Math.cos(t * Math.PI * 22) - 1));
  }

  static void bounds(WorkshopGeometry g, int design) {
    bounds(g, design, WorkshopProcess.IDLE, 0);
  }

  static void bounds(WorkshopGeometry g, int design, int phase, float progress) {
    // The operating pull travels for the first eight ticks of the 60-tick infusion.
    float age = progress * 60;
    float pull = phase == WorkshopProcess.INFUSE && age < 8 ? (float)Math.sin(age * Math.PI / 8) : 0;
    var pose = pose(phase, progress, pull);
    for (Layer layer : layers(design)) {
      float dy = (float) pose.lift(layer.part);
      for (Block b : layer.blocks) {
        if (layer.part == Part.RATCHET)
          GuardianFoundryModel.spin(g, 80, 51, pose.turn(), b.x,b.y,b.z, b.X,b.Y,b.Z);
        else if (layer.part == Part.SCOPE)
          GuardianFoundryModel.spin(g, PIVOT_X, PIVOT_Y, SIGHT_ANGLE, b.x,b.y,b.z, b.X,b.Y,b.Z);
        else
          g.box(0, b.x,b.y+dy,b.z, b.X,b.Y+dy,b.Z);
      }
    }
    pose.cable(g, design);
  }
}
