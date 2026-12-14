package com.example.examplemod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** One unit per Minecraft pixel. +X points to the operator's right, +Z away from them.
 * Each frame powers the same casting cycle through its own lifting mechanism. */
public final class GuardianFoundryModel {
  public static final float SCALE = 1;

  public enum Part { FIXED, WATER, LAVA, WINCH, TRAY, TROLLEY, HOIST, BUCKET }
  public record Layer(Part part, String texture, Consumer<WorkshopGeometry> draw) {}

  private record Skin(Part part, String texture) {}
  private record Box(int color, int x, int y, int z, int X, int Y, int Z) {
    void draw(WorkshopGeometry g) {
      if (color == 0) g.box(0xffffff, x, y, z, X, Y, Z);
      else g.glow(color, x, y, z, X, Y, Z);
    }
  }

  private static final String ROCK = "polished_blackstone";
  private static final String IRON = "polished_deepslate";
  private static final String COPPER = "copper_block";
  private static final String JADE = "oxidized_copper";
  private static final String GOLD = "gold_block";
  private static final String WOOD = "stripped_spruce_log";
  private static final String OAK = "stripped_dark_oak_log";
  private static final String SAND = "cut_sandstone";
  private static final String BONE = "bone_block_side";
  private static final String TILE = "dark_prismarine";

  private final Map<Skin, List<Box>> batches = new LinkedHashMap<>();
  private Part part = Part.FIXED;

  private void box(String material, int x, int y, int z, int X, int Y, int Z) {
    add(material, new Box(0, x, y, z, X, Y, Z));
  }

  private void lit(int color, int x, int y, int z, int X, int Y, int Z) {
    add("metal", new Box(color, x, y, z, X, Y, Z));
  }

  private void add(String material, Box box) {
    batches.computeIfAbsent(new Skin(part, material), key -> new ArrayList<>()).add(box);
  }

  // Mirror relief about the mouth of the furnace at X=-42.
  private void pair(String material, int a, int y, int z, int b, int Y, int Z) {
    box(material, -42-b, y, z, -42-a, Y, Z);
    box(material, -42+a, y, z, -42+b, Y, Z);
  }

  private static final List<Layer> WYRM = build();

  public static List<Layer> layers(int design) {
    return WYRM;
  }

  private static List<Layer> build() {
    var model = new GuardianFoundryModel();
    model.wyrm();
    model.wyrmRig();
    return model.batches.entrySet().stream().map(entry -> {
      Skin key = entry.getKey();
      var boxes = List.copyOf(entry.getValue());
      return new Layer(key.part, key.texture, g -> {
        for (Box box : boxes) box.draw(g);
      });
    }).toList();
  }

  // Basalt Wyrm. The open jaw is the firebox. The spine reappears as the quench claws.
  private void wyrm() {
    String basalt = "polished_basalt_side", brick = "polished_blackstone_bricks";
    box(ROCK, -74,0,6, -10,5,48);
    box(brick, -66,5,18, -18,64,47);
    box("cracked_polished_blackstone_bricks", -61,64,20, -24,70,45);
    pair(basalt, 20,4,12, 29,51,43);
    pair(ROCK, 18,51,10, 29,58,28);
    pair("gilded_blackstone", 19,58,12, 27,63,26);
    pair(IRON, 19,23,9, 25,37,12);
    pair(ROCK, 17,33,8, 23,43,17);
    pair(BONE, 17,47,4, 22,59,10);
    pair(BONE, 20,59,4, 25,67,11);
    pair(BONE, 23,67,4, 26,73,9);
    pair("nether_bricks", 15,46,8, 25,50,12);
    // Recessed eyes under a stepped brow. Cast light through the nostrils.
    box(ROCK, -60,37,9, -24,55,18);
    pair(basalt, 4,45,5, 16,51,9);
    pair(IRON, 12,49,3, 18,54,8);
    pair(ROCK, 1,43,3, 8,48,7);
    pair("red_nether_bricks", 5,39,8, 16,45,9);
    for (int x : new int[]{-52,-32}) {
      lit(0xf65716, x-5,41,6, x+5,44,8);
      lit(0xffde63, x-2,41,5, x+1,44,6);
      box(ROCK, x-1,41,4, x,44,5);
    }
    box(basalt, -47,47,6, -37,61,17);
    box("gilded_blackstone", -45,54,4, -39,60,6);
    box(IRON, -50,36,7, -34,41,10);
    pair(ROCK, 3,37,6, 7,39,7);
    pair(BONE, 8,32,8, 12,37,12);
    pair(BONE, 9,29,8, 11,32,11);
    box("coal_block", -59,26,16, -25,37,18);
    box(ROCK, -58,22,8, -26,26,18);
    pair(BONE, 13,26,8, 16,31,11);
    box("nether_bricks", -60,5,12, -24,22,18);
    lit(0xf36c22, -55,8,11, -29,20,12);
    for (int x = -54; x < -27; x += 6) box(ROCK,x,7,9,x+3,21,11);
    pair(ROCK,16,5,8,23,14,12);
    // Two dark rails with a glowing seam held in blackstone vertebrae.
    box(basalt, -68,66,-3, 78,70,4);
    box(ROCK, -68,70,-2, 78,72,3);
    box(brick, -68,72,-3, 78,76,4);
    lit(0xf36c22, -68,70,-3, 78,72,-2);
    for (int i=-65; i<=73; i+=15) {
      box(ROCK,i,65,-4,i+5,77,5);
      box("gilded_blackstone",i+1,70,-5,i+4,74,-4);
      box(IRON,i+1,77,-2,i+4,79,3);
    }
    box(ROCK,-49,62,4,-35,74,20);
    box(IRON,-47,74,5,-37,77,20);
    box(ROCK,59,0,0,69,65,7);
    box(basalt,58,7,7,70,59,23);
    box(brick,59,0,23,69,53,32);
    box(IRON,58,0,7,74,7,23);
    box(basalt,54,34,-3,59,65,5);
    box(IRON,49,48,-2,54,66,4);
    box(ROCK,43,56,-2,49,66,4);
    box("gilded_blackstone",58,60,-5,70,64,6);
    box(ROCK,69,6,-5,77,39,12);
    box(IRON,71,39,-3,75,45,8);
    box(ROCK,27,0,-14,58,8,28);
    box(brick,28,8,12,58,19,27);
    box(basalt,31,19,13,39,31,26);
    box(basalt,39,19,13,48,25,26);
    box(BONE,32,31,14,37,35,19);
    for (int x : new int[]{28,51}) {
      box(basalt,x,2,-17,x+6,17,-12);
      box(BONE,x+1,17,-16,x+5,22,-12);
      box(BONE,x+2,22,-15,x+4,25,-12);
    }
    lit(0xf36c22,34,3,-15,51,7,-14);
    for(int x=35; x<=49; x+=6) box(ROCK,x,2,-16,x+3,8,-15);
    box("gilded_blackstone",45,35,8,54,44,19);
    box(basalt,45,44,8,54,49,16);
    box(IRON,44,49,4,52,54,14);
    box(BONE,41,40,9,45,44,12);
    box(BONE,42,37,9,45,40,12);
  }

  private void wyrmRig() {
    String lining = ROCK, pin = "exposed_copper", beam = IRON, band = "red_nether_bricks";

    // The rails flank the socket. The bucket rests directly on the ground.
    for (int x=-34; x<=14; x+=8) {
      box(beam,x,0,-13,x+7,2,-8);
      if (x>=-2) box(beam,x,0,8,x+7,2,14);
    }
    box(lining,-31,2,-12,25,4,-9);
    box(lining,-8,2,9,25,4,12);
    for (int x : new int[]{-12,9}) {
      box(pin,x,4,-13,x+3,5,-8);
      if (x>0) box(pin,x,4,8,x+3,5,13);
    }
    // The hot intake on the left and the quench pit on the right share no walls with
    // their rims. Keeping the four corner joints butt-ended avoids coincident faces.
    box(lining,-75,0,-6,-55,5,6);
    box(beam,-71,5,-5,-57,12,7);
    box(band,-72,12,-6,-56,14,8);
    rim(lining,-71,14,-5,-57,17,7,2);
    box(IRON,-69,9,-6,-59,12,-5);
    box(lining,58,0,-15,79,6,0);
    box(beam,60,6,-4,68,47,0);
    box(beam,10,0,-8,18,2,8);
    box(lining,27,8,-12,58,9,12);
    rim(beam,27,9,-12,59,16,12,4);
    rim(band,26,16,-13,59,18,13,3);
    box(pin,36,18,-13,51,19,-10);
    for(int x : new int[]{31,53}) {
      for (int z : new int[]{-7,5}) {
        box(IRON,x,11,z,x+2,23,z+2);
        box(pin,x-1,23,z-1,x+3,24,z+3);
      }
    }
    // The left and right pull bars hang from blocks in their own clickable cells.
    box(lining,-68,39,0,-60,45,9);
    box(band,-68,38,-3,-60,44,0);
    box(lining,59,28,-11,69,35,-4);
    box(IRON,58,31,-12,70,34,-11);
    chain(-64,25,38,-2,band,pin);
    chain(64,23,28,-10,band,pin);
    box(band,60,47,-9,68,57,-4);
    box(lining,62,50,-11,66,54,-9);
    // Roof beams and return brackets carry the rail to the rear of the furnace.
    box(beam,-26,52,14,-18,62,15);
    box(lining,-26,62,9,-16,66,15);
    box(lining,-67,45,1,-61,63,4);
    box(band,-65,63,1,-61,65,3);

    part=Part.LAVA;
    box("lava_still",-69,14,-3,-59,16,5);
    part=Part.WATER;
    add("water_still", new Box(0x479cdf,32,10,-8,54,16,8));

    // Cross-headed winch on the right, driving the crane along the rail.
    part=Part.WINCH;
    box(beam,54,50,-14,74,54,-11);
    box(beam,62,42,-14,66,50,-11);
    box(beam,62,54,-14,66,62,-11);
    box(lining,60,48,-16,68,56,-14);
    box(pin,62,50,-17,66,54,-16);
    box(band,70,50,-16,74,54,-14);
    box(pin,71,51,-20,73,53,-16);

    part=Part.TRAY;
    box(IRON,33,17,-6,53,19,6);
    rim(ROCK,33,19,-6,53,22,6,2);
    box("smooth_stone",35,19,-4,51,20,4);
    box(pin,31,18,-5,33,20,5);
    box(pin,53,18,-5,55,20,5);

    part=Part.TROLLEY;
    box(lining,-11,61,-8,11,64,4);
    for(int i : new int[]{-10,5}) {
      box(IRON,i,64,-8,i+5,74,-6);
      box(pin,i+1,68,-9,i+4,72,-8);
      box(band,i,61,-9,i+5,64,-8);
    }
    box(beam,-5,59,-6,5,61,3);

    // A cantilevered cradle leaves the rear clear for the furnace jet.
    part=Part.HOIST;
    box(IRON,-1,0,-8,1,38,-6);
    for (int y=3; y<38; y+=5) {
      box(lining,-2,y,-8, -1,y+3,-6);
      box(lining,1,y,-8, 2,y+3,-6);
    }

    part=Part.BUCKET;
    box(IRON,-8,-7,-5,8,-4,5);
    rim(lining,-10,-4,-6,10,3,6,2);
    rim(band,-11,3,-6,11,6,6,2);
    for (int x : new int[]{-9,6}) box(pin,x,-4,-7,x+3,6,-6);
    box(pin,-3,-2,-9,3,2,-8);
    box(IRON,-2,-2,-8,2,0,-6);

    box(IRON,11,3,-3,14,6,3);
    for (int x : new int[]{-7,4}) box(BONE,x,-5,-8,x+3,0,-7);
  }

  private void rim(String material, int x,int y,int z,int X,int Y,int Z,int w) {
    box(material,x,y,z,X,Y,z+w);
    box(material,x,y,Z-w,X,Y,Z);
    box(material,x,y,z+w,x+w,Y,Z-w);
    box(material,X-w,y,z+w,X,Y,Z-w);
  }

  private void chain(int x, int y, int top, int z, String metal, String handle) {
    for(int t=y;t<top;t+=4) {
      int a = (t-y)%8 == 0 ? 1 : 2, b = 3-a;
      box(metal,x-a,t,z-b,x+a,Math.min(t+4,top),z+b);
    }
    box(handle,x-4,y-1,z-1,x+4,y,z+1);
    box(handle,x-4,y-4,z-1,x-2,y-1,z+1);
    box(handle,x+2,y-4,z-1,x+4,y-1,z+1);
    box(handle,x-4,y-6,z-1,x+4,y-4,z+1);
  }

  static void bounds(WorkshopGeometry g, int design) {
    for (Layer layer : layers(design)) {
      if (layer.part == Part.FIXED || layer.part == Part.LAVA || layer.part == Part.WATER)
        layer.draw.accept(g);
    }
    // Load straight into the open cup. Its bottom is at y=0 and the rim at 13.
    g.box(0,-8,0,-5,8,3,5);
    g.box(0,-10,3,-6,10,10,-4);
    g.box(0,-10,3,4,10,10,6);
    g.box(0,-10,3,-4,-8,10,4);
    g.box(0,8,3,-4,10,10,4);
    g.box(0,-11,10,-6,11,13,-4);
    g.box(0,-11,10,4,11,13,6);
    g.box(0,-11,10,-4,-9,13,4);
    g.box(0,9,10,-4,14,13,4);
    g.box(0,-3,5,-9,3,9,-8);
    g.box(0,-2,5,-8,2,61,-6);
    for (int x : new int[]{-9,6}) g.box(0,x,3,-7,x+3,13,-6);
    for (int x : new int[]{-7,4}) g.box(0,x,2,-8,x+3,7,-7);

    // The moving assembly only needs its swept volume above the loading cell.
    g.box(0,31,9,-6,55,22,6);
    g.box(0,36,20,-4,50,30,4);
    g.box(0,-53,16,-8,45,46,8);
    g.box(0,53,41,-20,75,63,-11);
    g.box(0,-54,59,-9,42,74,8);
    g.box(0,-44,17,-8,32,61,8);
  }
}
