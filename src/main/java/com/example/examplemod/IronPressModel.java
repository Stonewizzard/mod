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
      TILE = "dark_prismarine", ROCK = "smooth_basalt",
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
      case 0 -> { mill(k); millControls(k); }
      case 1 -> glassblower(k);
      case 2 -> leviathan(k);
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

  private static final String CLAY = "red_terracotta", BISQUE = "orange_terracotta",
      GLAZE = "cyan_terracotta", SAND = "cut_sandstone", BRICK = "mud_bricks",
      GLASS = "prismarine", CLEAR = "sea_lantern";

  /** The glassblower's retort. The entire weight of the suspended flask hangs from
   * one hooked flue, balanced by a bell at the other end. Lift the ceramic stopper
   * on the right to uncover a firebox lined in refractory brick. */
  private static void glassblower(Kit k) {
    // Two firebricks lead into a shallow pouring dish.
    k.b(BRICK, -34,0,-14, 23,6,16);
    k.b(CLAY, -24,6,-15, 19,11,17);
    k.b(BISQUE, -19,11,-13, 14,14,14);
    k.b(SAND, -15,14,-10, 13,15,11);
    k.b(GLAZE, -8,15,-9, 8,16,8);
    k.b(BISQUE, -8,15,-10, 8,18,-9);
    k.b(CLAY, -10,15,-10, -8,18,9);
    k.b(CLAY, 8,15,-10, 10,18,9);
    k.b(SAND, -6,16,-11, 6,17,-10);
    k.b(BRICK, -23,11,-7, -19,21,9);
    k.b(BISQUE, -24,21,-8, -11,30,1);
    k.b(IRON, -23,22,-12, -13,29,-8);
    for (int x = -22; x <= -16; x += 2)
      k.b("sandstone_top", x,29,-11, x+1,30,-8);
    k.b(CLAY, -6,18,9, 6,31,12);
    k.b(BRICK, -6,15,11, 6,18,14);
    // One off-centre chimney. The blower's hook turns over the flask at the very top.
    k.b(BRICK, 23,0,-6, 43,23,21);
    k.b(IRON, 24,0,-10, 43,4,-6);
    k.b(CLAY, 24,23,-4, 43,45,19);
    k.b(BISQUE, 23,45,-5, 41,49,21);
    k.b(BRICK, 25,49,-3, 42,68,18);
    k.b(BRICK, 25,68,6, 42,78,18);
    k.b(CLAY, 25,78,0, 39,91,16);
    k.b(IRON, 24,91,-2, 40,94,18);
    k.b(BISQUE, 25,94,0, 39,96,16);
    k.b(IRON, 27,19,-7, 36,23,-6);
    for (int i = 0; i < 3; i++) {
      int x = 28+i*3;
      k.lit(0xf07232, x,20,-8, x+1,22,-7);
    }
    // A stepped brass yoke, keyed into one side of the chimney.
    k.b(COPPER, -34,84,2, -23,87,13);
    k.b(IRON, -27,80,1, -23,84,14);
    k.b(COPPER, -23,85,2, -14,90,13);
    k.b(COPPER, -14,88,2, 9,93,13);
    k.b(COPPER, 9,85,2, 17,90,13);
    k.b(COPPER, 17,82,2, 25,87,13);
    k.b(IRON, 20,78,1, 25,82,14);
    k.b(IRON, -7,93,1, 6,95,14);
    for (int x : new int[]{-22,12}) {
      k.b(IRON, x,85,0, x+4,90,2);
      k.b(BRASS, x+1,86,-1, x+3,88,0);
    }
    // Sandstone inlay at the hottest point of the kiln. Its stepped pattern
    // repeats the shoulders of the flask and ends in two little pilot lights.
    k.b(CLAY, 27,49,-4, 40,62,-3);
    k.b(SAND, 28,59,-5, 39,61,-4);
    k.b(SAND, 30,57,-5, 37,59,-4);
    k.b(SAND, 32,54,-5, 35,57,-4);
    k.b(SAND, 30,52,-5, 37,54,-4);
    k.b(SAND, 28,50,-5, 39,52,-4);
    k.b(BISQUE, 31,59,-6, 36,60,-5);
    k.b(BISQUE, 32,52,-6, 35,53,-5);
    k.b(IRON, 26,24,-5, 38,40,-4);
    for (int h : new int[]{26,34}) {
      k.b(BISQUE, 27,h,-6, 37,h+4,-5);
      k.lit(0xff5b22, 28,h+1,-7, 36,h+2,-6);
    }
    // Counterweight slides along two lengths of chain. Leave daylight under the flask.
    k.b(IRON, -34,75,-15, -27,80,14);
    k.b(IRON, -34,80,-6, -27,84,14);
    chain(k, -31,-11, 43,75);
    chain(k, -31,9, 43,75);
    k.b(COPPER, -36,40,-15, -26,43,14);
    k.b(IRON, -35,36,-14, -27,40,13);
    k.b(BRASS, -37,33,-15, -25,36,14);
    k.b(CLAY, -36,27,-7, -26,33,14);
    k.b(IRON, -37,24,-8, -25,27,15);
    k.b(COPPER, -34,20,0, -28,24,9);
    k.b(BRASS, -33,34,-16, -29,36,-15);
    k.b(BRASS, -32,36,-15, -30,40,-14);
    // A square decanter with a faceted belly, a narrow neck and broken rim highlights.
    k.b(IRON, -4,80,3, 4,88,11);
    k.b(BISQUE, -8,76,-5, 8,80,12);
    k.b(CLAY, -11,74,-7, 11,76,14);
    k.b(GLASS, -10,69,-7, 0,74,8);
    k.b(GLASS, 0,69,-7, 10,71,8);
    k.b(TILE, 0x7094c2, -8,33,6, 8,69,11);
    k.b(GLAZE, -9,33,-8, -8,69,10);
    k.b(GLAZE, 8,33,-8, 9,69,10);
    // Keep the twelve measured graduations on the actual moving liquid edge.
    for (int i = 0; i < 12; i++) {
      int y = 35 + 3*i;
      k.b(i%3 == 2 ? BRASS : "sandstone_top", -10,y,-10,
          i%3 == 2 ? -4 : -7,y+1,-8);
    }
    for (int side : new int[]{-1,1}) {
      int x = side < 0 ? -11 : 9;
      k.b(GLASS, 0x8ccef7, x,33,-8, x+2,69,6);
      for (int i = 0; i < 3; i++) {
        int l = side < 0 ? -14-3*i : 11+3*i;
        int y = 36 + i*3, Y = 59 - i*3;
        k.b(TILE, 0x8fbae3, l,y,-7, l+3,Y,8);
        k.b(GLASS, l,y,-8, l+3,Y,-7);
        k.b(CLEAR, l,y,-9, l+3,y+1,-8);
        k.b(CLEAR, l,Y-1,-9, l+3,Y,-8);
      }
    }
    k.b(BRASS, -11,63,-10, 11,65,-8);
    k.b(CLEAR, 4,53,-9, 9,55,-8);
    k.b(CLEAR, 4,55,-9, 6,59,-8);
    k.b(CLEAR, 6,51,-9, 8,53,-8);
    k.b(COPPER, -11,31,-9, 11,33,11);
    k.b(CLAY, -7,28,-5, 7,31,8);
    k.b("sandstone_top", -4,26,-4, 4,28,4);
    // A hollow clay pipe carries vapour through the chimney into the open neck.
    k.b(CLAY, 11,67,-6, 57,71,6);
    k.b(IRON, 0,71,3, 63,74,6);
    k.b(BISQUE, 11,69,-8, 57,71,-6);
    k.b(BISQUE, 0,74,-8, 57,76,-7);
    for (int x : new int[]{13,20,48}) {
      k.b(BRASS, x,68,-10, x+2,76,-8);
      k.b(COPPER, x,68,-8, x+2,69,-6);
    }
    // The draw bar is a weighted sliding latch. It spans both confirmation heights.
    k.b(IRON, 20,38,-10, 24,45,0);
    k.b(CLAY, 16,38,-16, 24,45,-10);
    k.b(BISQUE, 15,36,-17, 24,38,-10);
    k.part = Part.PULL;
    k.b(COPPER, 18,29,-14, 22,40,-11);
    k.b(IRON, 14,21,-15, 23,29,-9);
    k.b(BRASS, 13,19,-16, 24,21,-9);
    k.b(BRASS, 15,29,-16, 23,31,-14);
    k.b(BISQUE, 16,22,-16, 21,28,-15);
    k.b("sandstone_top", 17,23,-17, 20,25,-16);
    k.part = Part.FIXED;
    kiln(k);
  }

  private static void kiln(Kit k) {
    k.b(IRON, 43,0,-18, 86,6,17);
    k.b(CLAY, 43,6,-19, 87,18,19);
    k.b(BISQUE, 43,18,-20, 88,21,20);
    k.b(IRON, 46,21,-15, 80,24,13);
    // The hearth motif is echoed on the potter's stamp.
    k.b(IRON, 54,7,-20, 72,15,-19);
    k.b(IRON, 58,15,-20, 68,18,-19);
    k.lit(0xe04617, 56,8,-21, 70,13,-20);
    k.lit(0xff9824, 59,13,-21, 67,16,-20);
    k.lit(0xffdf7f, 61,9,-22, 65,14,-21);
    for (int x : new int[]{48,75}) {
      k.b(SAND, x,7,-20, x+3,12,-19);
      k.b(BISQUE, x,13,-20, x+3,16,-19);
    }
    // Tapered shoulders wrap the refractory lining. The back stays open for ventilation.
    k.b(BRICK, 44,21,-14, 46,48,17);
    k.b(BRICK, 80,21,-14, 85,48,17);
    k.b(IRON, 46,24,-14, 49,47,16);
    k.b(IRON, 77,24,-9, 80,48,16);
    for (int side : new int[]{0,1}) {
      int x = side==0 ? 41 : 85;
      k.b(CLAY, x,26,-12, x+3,48,15);
      k.b(BISQUE, x,26,-16, x+3,48,-12);
    }
    k.b(CLAY, 42,48,-13, 50,60,16);
    k.b(CLAY, 76,48,-10, 88,60,16);
    k.b(BISQUE, 45,60,-12, 53,68,14);
    k.b(BISQUE, 73,60,-10, 83,68,14);
    k.b(BRICK, 53,56,6, 73,68,16);
    k.b(CLAY, 48,68,6, 80,76,14);
    k.b(CLAY, 69,68,-8, 79,76,6);
    k.b(CLAY, 53,65,-5, 57,67,6);
    k.b(IRON, 49,76,-10, 78,79,-7);
    k.b(IRON, 49,76,12, 78,79,15);
    k.b(IRON, 49,76,-7, 52,79,12);
    k.b(IRON, 75,76,-7, 78,79,12);
    // Nested shoulders frame the hot die. Warm seams lie inside the throat.
    k.b(BISQUE, 46,47,-15, 49,55,-13);
    k.b(BISQUE, 49,51,-14, 52,59,-13);
    k.b(CLAY, 50,51,-13, 52,59,-9);
    k.b(BISQUE, 52,55,-13, 55,61,-12);
    k.b(CLAY, 52,55,-12, 55,60,-8);
    k.b(BISQUE, 71,55,-12, 75,61,-11);
    k.b(CLAY, 71,55,-11, 76,60,-8);
    k.b(BISQUE, 74,51,-11, 76,55,-9);
    for (int h : new int[]{27,34,41}) {
      k.b(SAND, 44,h,-15, 46,h+2,-14);
      k.b(SAND, 80,h,-15, 85,h+2,-14);
    }
    k.lit(0xe8551c, 47,26,-15, 48,45,-14);
    k.lit(0xe8551c, 78,26,-10, 79,45,-9);
    k.b(BRASS, 49,64,-13, 51,66,-12);
    k.b(IRON, 88,64,1, 96,69,10);
    k.b(CLAY, 89,65,0, 95,68,1);
    k.b(BISQUE, 90,64,-1, 94,66,0);
    k.b(BISQUE, 79,70,-6, 95,75,11);
    k.b(IRON, 92,69,-7, 97,76,12);
    k.b(COPPER, 79,72,-8, 88,74,-6);
    // Steam rises between the two rails into a clear slot in the shoulder.
    k.b(IRON, 57,48,-5, 60,71,5);
    k.b(IRON, 66,48,-5, 69,71,5);
    k.b(BISQUE, 59,62,-10, 67,71,-5);
    k.b(SAND, 61,66,-11, 65,70,-10);
    k.b(BISQUE, 50,74,-7, 69,76,6);
    k.b(CLAY, 69,61,-6, 73,68,6);
    k.part = Part.HOOD;
    k.b(IRON, 50,43,-7, 76,47,7);
    k.b(BISQUE, 52,47,-6, 74,50,6);
    k.b(CLAY, 55,50,-6, 71,54,6);
    k.b(BRASS, 53,54,-7, 73,56,7);
    k.b(IRON, 57,56,-7, 59,69,-5);
    k.b(IRON, 67,56,-7, 69,69,-5);
    k.b(BRASS, 57,59,-8, 59,62,-7);
    k.b(BRASS, 67,59,-8, 69,62,-7);
    k.b(BRASS, 61,47,-7, 65,53,-6);
    k.b(SAND, 59,48,-7, 61,51,-6);
    k.b(SAND, 65,48,-7, 67,51,-6);
    k.part = Part.RATCHET;
    k.b(IRON, 78,49,-16, 82,53,-10);
    k.b(BRASS, 78,49,-18, 82,53,-16);
    k.b(COPPER, 79,45,-16, 81,49,-14);
    k.b(COPPER, 79,53,-16, 81,57,-14);
    k.b(BISQUE, 77,44,-18, 83,47,-16);
    k.b(BISQUE, 77,55,-18, 83,58,-16);
    k.b("sandstone_top", 78,45,-21, 82,47,-18);
  }

  private static final String SCALE = "prismarine_bricks", FIN = "oxidized_cut_copper",
      BONE = "bone_block_side", SALT = "workshop/limestone", SLATE = "tuff_bricks",
      BLUE = "lapis_block";

  /** Tide mouth. A vertical weir set into the jaws of an eroded sea idol. A narrow
   * aqueduct carries the draught from an open shell press on the neighbouring pier. */
  private static void leviathan(Kit k) {
    // The lower jaw sits on two tide-worn steps. The target rests on its tongue.
    k.b(SLATE, -39,0,-14, 38,5,21);
    k.b("mossy_stone_bricks", -32,5,-13, 31,10,19);
    k.b(TILE, -20,10,-14, 14,13,16);
    k.b(SCALE, -14,13,-14, 14,15,13);
    k.b(BLUE, -8,15,-11, 8,16,8);
    k.b(VERDIGRIS, -6,15,-14, 6,17,-11);
    k.b(BRASS, -2,15,-15, 2,17,-14);
    for (int i=-1; i<=1; i++) {
      int x = i*11;
      k.b(VERDIGRIS, x-4,6,-14, x-2,9,-13);
      k.b(TILE, x-2,7,-14, x+2,9,-13);
      k.b(VERDIGRIS, x+2,5,-14, x+4,9,-13);
    }
    k.b(TILE, -24,10,16, 24,19,19);
    k.b(SCALE, -8,19,12, 8,31,19);
    k.b(BONE, -14,15,-14, -11,19,-10);
    k.b(BONE, 11,15,-14, 14,19,-10);
    // Carved stelae taper in opposite directions to break the flat altar edge.
    for (int s : new int[]{-1,1}) {
      k.b(TILE, s<0?-30:14,10,-7, s<0?-20:31,18,15);
      k.b(SCALE, s<0?-26:16,18,-6, s<0?-15:27,29,13);
      k.b(FIN, s<0?-24:18,29,-5, s<0?-17:24,34,10);
    }
    k.b(SLATE, -38,5,3, -32,25,17);
    k.b(SALT, -38,25,4, -28,28,18);
    // The selector is cut into a tooth on the left.
    k.b(BONE, -24,18,-11, -12,29,-6);
    k.b(BONE, -22,29,-10, -14,32,-5);
    k.b(IRON, -22,23,-12, -14,28,-11);
    k.b(BRASS, -19,20,-12, -17,22,-11);
    // A dark recess with one engraved step per measure. Three fit between gold pegs.
    k.b(TILE, 0x6388ae, -8,33,6, 8,65,19);
    k.b(SCALE, -11,31,-8, 11,33,16);
    k.b(TILE, -13,33,-7, -8,68,15);
    k.b(TILE, 8,33,-7, 13,68,15);
    for (int i=0; i<12; i++) {
      int h = 35+i*3;
      k.b(i%3==2 ? BRASS : SALT, -11,h,-9, i%3==2?-6:-8,h+1,-7);
    }
    k.b(BRASS, -4,26,-3, 4,28,4);
    k.b(BLUE, -7,28,-5, 7,31,12);
    // Discontinuous ridges of limestone give way to the green scales near the eyes.
    k.b(SLATE, -32,18,3, -27,54,17);
    k.b("moss_block", -39,22,6, -38,27,13);
    k.b("moss_block", -38,21,1, -33,25,3);
    k.b("moss_block", -36,19,2, -31,21,3);
    k.b(SLATE, -27,29,15, -8,62,19);
    k.b(SLATE, 8,29,15, 30,60,19);
    k.b(SCALE, -29,45,5, -20,65,10);
    k.b(SCALE, 20,44,5, 30,65,13);
    k.b(FIN, -34,53,1, -29,65,10);
    k.b(FIN, -31,65,-12, -25,69,6);
    k.b(FIN, 30,51,-6, 34,65,12);
    // Layered gill frills with an outer ridge toward the rear.
    for (int i = 0; i < 3; i++) {
      int x = -31 - 4*i;
      int y = 37 + i*9;
      k.b(VERDIGRIS, x,y,-11, -25,y+5,3);
      k.b(SCALE, x,y+5,-10, -25,y+7,3);
      k.b(BONE, x,y+7,-10, x+2,y+9,1);
      k.b(FIN, 24,y,0, -x,y+4,16);
      k.b(BONE, -x-2,y+4,0, -x,y+6,9);
    }
    // The pull is a long movable tusk. Its broad golden cuff can be gripped
    // from either eye height without touching the fluted stone immediately behind it.
    k.b(TILE, 14,49,-15, 23,65,5);
    k.b(SCALE, 13,47,-17, 24,52,-15);
    k.part = Part.PULL;
    k.b(BONE, 15,33,-14, 22,53,-9);
    k.b(IVORY, 17,29,-14, 23,33,-10);
    k.b(BRASS, 14,25,-15, 23,29,-9);
    k.b(BONE, 14,19,-14, 20,25,-10);
    k.b(BRASS, 14,19,-15, 18,21,-14);
    k.part = Part.FIXED;
    k.b(TILE, -23,49,-15, -14,65,5);
    k.b(SCALE, -24,47,-17, -13,52,-15);
    k.b(BONE, -22,37,-14, -15,49,-9);
    k.b(BONE, -20,34,-14, -15,37,-10);
    k.b(IVORY, -18,32,-14, -15,34,-11);
    crest(k);
    shellPress(k);
  }

  private static void crest(Kit k) {
    // An upper jaw of glazed stone, with a wide stepped brow over the sunken eyes.
    k.b(TILE, -30,65,6, 34,78,18);
    k.b(SCALE, -25,78,7, 25,86,16);
    k.b(SCALE, -25,65,-8, -13,78,6);
    k.b(SCALE, 13,65,-8, 24,78,6);
    k.b(TILE, -12,69,-14, 12,78,6);
    k.b(SCALE, -16,78,-7, 16,86,7);
    k.b(TILE, -13,86,-5, 13,90,12);
    k.b(FIN, -7,90,-3, 7,95,10);
    for (int s : new int[]{-1,1}) {
      int x = 18*s;
      k.b(IRON, x-5,67,-11, x+5,77,-8);
      k.b(BRASS, x-4,68,-12, x+4,75,-11);
      k.b(IRON, x-1,68,-13, x+1,75,-12);
      k.lit(0xfff7af, x-3,73,-13, x-1,75,-12);
      k.b(TILE, x-6,77,-14, x+6,80,-8);
      k.b(SCALE, x-5,78,-8, x+5,82,-7);
      k.b(BONE, s<0?-29:25,78,0, s<0?-25:29,88,12);
      k.b(BONE, s<0?-33:29,84,1, s<0?-29:33,91,11);
      k.b(BRASS, s<0?-35:33,88,2, s<0?-33:35,94,10);
      k.b(FIN, s<0?-34:30,69,1, s<0?-25:34,74,6);
    }
    k.b(BLUE, -4,78,-8, 4,84,-7);
    k.b(BRASS, -6,79,-8, -4,83,-7);
    k.b(BRASS, 4,79,-8, 6,83,-7);
    k.b(CLEAR, -2,76,-15, 2,78,-14);
    k.b(VERDIGRIS, -13,66,-19, 13,72,-14);
    k.b(SCALE, -9,72,-17, 9,75,-14);
    k.b(TILE, -8,68,-20, -5,70,-19);
    k.b(TILE, 5,68,-20, 8,70,-19);
    for (int x : new int[]{-11,-5,2,8})
      k.b(BONE, x,x==-11||x==8?61:64,-17, x+3,66,-14);
  }

  private static void shellPress(Kit k) {
    // The abandoned aqueduct is a thin span of cut stone with a single pier
    // out to the right. Keep its front open, including the joint at the drop.
    k.b(SLATE, 34,63,0, 47,68,14);
    k.b(SALT, 34,68,-6, 57,70,6);
    k.b(TILE, 34,70,-8, 57,71,8);
    k.b(SALT, 34,71,3, 69,74,10);
    k.b(VERDIGRIS, 34,68,-8, 49,70,-6);
    k.b(VERDIGRIS, 49,68,-7, 55,70,-6);
    k.b(SCALE, 57,70,-8, 60,71,3);
    k.b(SCALE, 66,70,-8, 69,71,3);
    // Only the lip survives on the span above the old chains.
    k.b(BRASS, 40,69,-9, 43,72,-8);
    k.b(BRASS, 47,69,-9, 50,72,-8);
    for (int i=0; i<3; i++) {
      int x = 38 + i*4;
      k.b("moss_block", x,65,-1, x+2,68,0);
      k.b("moss_block", x,60+i,-2, x+2,65,0);
    }
    k.b(TILE, 24,69,-6, 34,71,1);
    k.b(VERDIGRIS, 24,71,3, 30,74,6);
    // A fossil volute ends the aqueduct, echoing the shell on the moving stamp.
    k.b(SLATE, 69,68,0, 82,71,12);
    k.b(TILE, 69,71,-7, 82,73,12);
    k.b(TILE, 82,64,0, 96,77,12);
    k.b(SALT, 82,77,-2, 96,80,14);
    k.b(SALT, 96,67,-2, 99,77,14);
    k.b(SALT, 86,64,-2, 96,67,0);
    k.b(SALT, 82,68,-2, 85,77,0);
    k.b(SALT, 85,68,-2, 92,71,0);
    k.b(SALT, 89,71,-2, 92,74,0);
    k.b(BRASS, 86,72,-3, 88,74,0);
    k.b(FIN, 85,67,-3, 86,68,0);
    k.b(BRASS, 72,68,-9, 76,71,0);
    k.b(VERDIGRIS, 77,58,-2, 82,68,12);
    // Stagger the pier and the work surface. There is no wall behind the moving shell.
    k.b(SLATE, 38,0,-12, 87,5,17);
    k.b(SALT, 43,5,-14, 82,8,15);
    k.b(TILE, 47,8,-7, 78,16,9);
    k.b(VERDIGRIS, 44,16,-14, 81,18,13);
    k.b(SALT, 42,18,-15, 83,21,16);
    k.b(BLUE, 48,21,-13, 78,23,12);
    k.b(CLEAR, 51,23,-12, 75,24,10);
    k.b(BRASS, 52,10,-8, 74,12,-7);
    for (int i=-2; i<=2; i++) {
      int x = 62 + 4*i;
      k.b(FIN, x,9,-9, x+2,15,-8);
      k.b(CLEAR, x,12,-10, x+2,14,-9);
    }
    k.b(SCALE, 59,8,-11, 67,10,-7);
    k.b(SCALE, 43,8,9, 47,16,14);
    k.b(TILE, 44,21,7, 48,46,15);
    k.b(SLATE, 42,44,4, 50,63,13);
    k.b(SCALE, 78,21,4, 86,58,14);
    k.b(SALT, 76,34,-2, 87,38,17);
    k.b(TILE, 80,45,-12, 84,58,4);
    k.b(BRASS, 79,49,-13, 85,53,-12);
    // A pair of thin ropes leads from the gate at the crest to the worktop.
    k.b(WOOD, 43,58,-14, 46,64,4);
    k.b(BRASS, 43,55,-14, 46,58,-11);
    k.b(WOOD, 43,21,-13, 44,55,-12);
    k.b(WOOD, 45,21,-13, 46,55,-12);
    k.b(BRASS, 79,21,-12, 82,45,-10);
    k.b(BONE, 77,33,-11, 79,41,-9);
    k.b(BONE, 82,33,-11, 84,41,-9);
    // The two halves of the fluted scallop close around the donor.
    k.b(TILE, 54,53,-5, 60,68,4);
    k.b(VERDIGRIS, 58,50,-5, 59,53,4);
    k.b(VERDIGRIS, 67,50,-5, 68,55,4);
    k.b(TILE, 66,55,-5, 72,70,4);
    k.b(BONE, 55,61,-11, 58,69,-5);
    k.b(BONE, 68,61,-11, 71,69,-5);
    k.b(BRASS, 53,67,-12, 58,69,-11);
    k.b(BRASS, 68,67,-12, 73,69,-11);
    k.part = Part.HOOD;
    k.b(TILE, 50,43,-7, 76,46,7);
    for (int i = -2; i <= 2; i++) {
      int x = 61 + i*5;
      int y = 54 - Math.abs(i)*3;
      k.b(i%2==0 ? IVORY : SALT, x,46,-6, x+4,y,6);
      k.b(BONE, x+1,46,-7, x+3,y,-6);
    }
    k.b(CLEAR, 61,44,-8, 65,47,-7);
    k.b(BRASS, 58,51,-6, 60,70,-5);
    k.b(BRASS, 66,51,-6, 68,70,-5);
    k.part = Part.RATCHET;
    k.b(IRON, 77,48,-17, 83,54,-13);
    k.b(CLEAR, 78,49,-18, 82,53,-17);
    k.b(BONE, 79,44,-17, 81,48,-14);
    k.b(BONE, 79,54,-17, 81,58,-14);
    k.b(SCALE, 73,50,-17, 77,52,-14);
    k.b(SCALE, 83,50,-17, 87,52,-14);
    k.b(BRASS, 78,44,-21, 82,46,-17);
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
