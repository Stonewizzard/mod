package com.example.examplemod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** One unit per Minecraft pixel. +X points to the operator's right, +Z away from them.
 * Lifting gear runs along the front edge of the central rail. */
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

  private static final List<List<Layer>> STUDIES = List.of(build(0), build(1), build(2));

  public static List<Layer> layers(int design) {
    return STUDIES.get(design);
  }

  private static List<Layer> build(int study) {
    var model = new GuardianFoundryModel();
    switch (study) {
      case 0 -> model.wyrm();
      case 1 -> model.kiln();
      case 2 -> model.sun();
    }
    model.rig(study);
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

  // Kiln District. A brick smelter built beside a mill crane. The staggered chimneys
  // are hollow, with a flue over the pouring hatch and a separate ash grate below.
  private void kiln() {
    String brick = "bricks", slate = "deepslate_tiles";
    box("stone_bricks",-77,0,6,-9,6,49);
    box(brick,-69,6,14,-13,43,48);
    box(slate,-70,43,10,-12,47,49);
    box(brick,-64,47,16,-17,55,45);
    box(slate,-66,55,13,-15,59,46);
    box(OAK,-62,59,16,-24,65,43);
    chimney(-62,27,79);
    chimney(-42,26,72);
    // A shouldered furnace door, heat leaking between the shutters.
    box(ROCK,-54,20,12,-30,39,14);
    box(ROCK,-50,39,12,-34,43,14);
    pair("granite",12,18,9,17,38,14);
    pair("polished_granite",8,38,9,16,42,12);
    pair("polished_granite",5,42,9,9,45,12);
    box(COPPER,-47,41,8,-37,46,12);
    box(IRON,-56,17,8,-28,21,13);
    for (int x=-52; x<-33; x+=4) {
      box(IRON,x,22,11,x+3,38,12);
      lit(0xeb5112,x+3,23,11,x+4,35,12);
    }
    lit(0xf36c22,-54,8,12,-30,16,14);
    for (int x=-54; x<-29; x+=5) box(ROCK,x,7,10,x+3,16,12);
    pair(COPPER,19,6,9,23,46,14);
    pair("exposed_copper",18,16,8,24,20,15);
    pair("exposed_copper",18,34,8,24,38,15);
    // Timber bridge supported by a forked post and a slatted counterweight.
    box(OAK,-69,66,-4,82,74,4);
    box("spruce_planks",-69,74,-4,82,76,5);
    box(IRON,-69,65,-3,82,66,3);
    box(WOOD,-51,61,4,-33,74,16);
    for (int i : new int[]{-60,-48,-39,-18,14,43,58,67,78}) {
      box(IRON,i,67,-5,i+3,77,6);
      box(COPPER,i,69,-6,i+3,72,-5);
    }
    box(OAK,60,6,0,68,65,4);
    box(WOOD,60,6,16,68,64,24);
    box(IRON,58,0,0,72,6,29);
    box(IRON,60,6,24,68,54,30);
    box(WOOD,57,57,4,71,63,16);
    for (int i=0;i<4;i++) box(WOOD,57-5*i,45+5*i,-3,60,50+5*i,3);
    box(OAK,68,14,0,80,45,14);
    for(int i=0; i<5;i++) box(IRON,69,16+i*6,-3,79,20+i*6,0);
    box("stone_bricks",25,0,-16,58,6,30);
    box("spruce_planks",26,6,-14,58,8,14);
    box(OAK,26,6,14,58,14,28);
    box(WOOD,30,14,15,55,23,27);
    box(OAK,29,23,14,56,26,28);
    for (int x : new int[]{27,54}) box(IRON,x,2,-18,x+3,15,-14);
    box(COPPER,41,3,-17,46,5,-16);
    box(COPPER,33,10,-13,52,14,-12);
    box(OAK,34,11,-14,51,13,-13);
    for (int x : new int[]{-55,-44,-33}) {
      box(ROCK,x,48,14,x+5,54,16);
      lit(0xeb5112,x+1,49,13,x+4,53,14);
      box(COPPER,x-1,54,12,x+6,55,16);
    }
  }

  private void chimney(int x, int z, int top) {
    box("bricks",x,65,z,x+14,top-4,z+14);
    box(ROCK,x-1,top-4,z-1,x+15,top-2,z+15);
    box("bricks",x-1,top-2,z-1,x+15,top,z+3);
    box("bricks",x-1,top-2,z+11,x+15,top,z+15);
    box("bricks",x-1,top-2,z+3,x+3,top,z+11);
    box("bricks",x+11,top-2,z+3,x+15,top,z+11);
  }

  // Sunken Sun. Stepped sandstone terraces, a solar eye and a patinated lintel.
  private void sun() {
    box(TILE,-76,0,6,-10,4,50);
    box("sandstone",-70,4,14,-12,42,49);
    box(SAND,-68,42,16,-14,55,47);
    box(SAND,-64,55,19,-16,63,45);
    box(TILE,-59,63,20,-24,68,43);
    box(SAND,-55,68,22,-26,73,42);
    box(GOLD,-50,73,25,-32,76,40);
    pair("chiseled_sandstone",20,4,9,29,36,14);
    pair(TILE,19,36,8,27,41,15);
    pair(JADE,21,42,9,25,51,16);
    pair(SAND,17,51,11,23,59,18);
    pair(TILE,14,59,12,19,65,20);
    box(TILE,-60,15,12,-24,42,14);
    box(ROCK,-53,25,11,-31,36,12);
    pair(GOLD,11,25,10,13,35,12);
    box(GOLD,-55,23,9,-29,25,12);
    box("red_sandstone",-61,4,10,-23,15,14);
    for (int x=-59; x<-24; x+=7) box(GOLD,x,7,9,x+3,15,10);
    // The amber pupil is built in contiguous courses, each inset from the next.
    box(TILE,-58,42,9,-26,56,16);
    box(TILE,-53,56,10,-31,62,19);
    box(TILE,-48,62,10,-36,66,20);
    for (int i=0; i<5; i++) {
      int width=3+3*i;
      box(JADE,-42-width,58-i*3,6,-42+width,61-i*3,9);
      pair(GOLD,width,58-i*3,6,width+3,61-i*3,10);
      pair(GOLD,15-3*i,43-i*2,7,18-3*i,45-i*2,10);
    }
    box(GOLD,-45,61,6,-39,64,10);
    box(GOLD,-45,35,7,-39,37,10);
    box(GOLD,-49,44,5,-35,52,6);
    box(GOLD,-46,52,5,-38,55,6);
    lit(0xffa724,-48,45,4,-36,51,5);
    lit(0xffdd66,-45,51,4,-39,54,5);
    box("obsidian",-44,45,3,-40,52,4);
    box(JADE,-66,66,-3,81,73,4);
    box(TILE,-66,73,-4,81,76,5);
    box(GOLD,-66,65,-4,81,66,5);
    box(SAND,-52,66,4,-32,74,22);
    for (int x=-61; x<=71; x+=16) {
      box(TILE,x,67,-4,x+9,72,-3);
      box(GOLD,x+3,68,-5,x+6,71,-4);
      box(SAND,x+1,76,-3,x+8,78,4);
    }
    box(SAND,59,0,0,70,65,8);
    box(SAND,59,0,8,70,64,24);
    box(TILE,60,0,24,68,55,30);
    box(TILE,46,38,0,58,55,16);
    box(JADE,50,55,1,58,63,8);
    box(TILE,48,36,1,56,38,11);
    box(GOLD,50,34,2,54,36,9);
    box(JADE,51,30,3,53,34,8);
    box(GOLD,42,55,0,50,58,8);
    box(SAND,56,58,-4,71,64,4);
    box(TILE,70,0,0,78,38,14);
    box(JADE,71,38,-3,76,44,12);
    box(SAND,25,0,-17,58,8,29);
    box(TILE,27,8,14,58,16,26);
    box(SAND,29,16,15,56,21,25);
    box(JADE,33,21,16,52,25,24);
    box(TILE,39,25,17,48,30,24);
    box(GOLD,41,30,18,46,32,23);
    for (int i=0; i<3; i++) {
      box(TILE,28+i*10,3,-18,35+i*10,7,-17);
      box(JADE,30+i*10,4,-19,33+i*10,6,-18);
    }
  }

  private void rig(int study) {
    String lining = switch (study) { case 0 -> ROCK; case 1 -> OAK; default -> TILE; };
    String pin = switch (study) { case 0 -> "exposed_copper"; case 1 -> COPPER; default -> GOLD; };
    String beam = switch (study) { case 0 -> IRON; case 1 -> WOOD; default -> SAND; };
    String band = switch (study) { case 0 -> "red_nether_bricks"; case 1 -> IRON; default -> JADE; };

    // Floor rails stop at the rune's edges. The player can see the point of loading.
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
    lit(0xff6415,-69,14,-3,-59,16,5);
    lit(0xffc437,-68,16,-1,-64,17,2);
    part=Part.WATER;
    lit(0x135480,32,10,-8,53,14,8);
    lit(0x249ab2,32,14,-8,53,15,8);
    lit(0x71d6e1,36,15,-7,42,16,-6);
    lit(0x71d6e1,47,15,5,51,16,6);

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
    if (study == 0) {
      for (int x : new int[]{-7,4}) box(BONE,x,-5,-8,x+3,0,-7);
    } else if (study == 1) {
      box(COPPER,-8,-6,-6,8,-4,-5);
    } else {
      box(GOLD,-5,-5,-7,5,-3,-6);
      box(JADE,-3,-6,-7,3,-5,-6);
    }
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
    // Moving pieces reserve the winch sweep, mould, connector, carriage and cup path.
    g.box(0,53,41,-20,75,63,-11);
    g.box(0,31,9,-6,55,22,6);
    g.box(0,36,20,-4,50,30,4);
    g.box(0,-54,59,-9,42,74,8);
    g.box(0,-44,17,-8,32,61,8);
    g.box(0,-53,10,-9,45,46,9);
  }
}
