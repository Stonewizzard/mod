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

  private static final List<List<Layer>> STUDIES = List.of(build(0), build(1), build(2));

  public static List<Layer> layers(int design) {
    return STUDIES.get(design);
  }

  private static List<Layer> build(int study) {
    var model = new GuardianFoundryModel();
    switch (study) {
      case 0 -> model.wyrm();
      case 1 -> model.blastTram();
      case 2 -> model.sky();
    }
    if (study==0) model.wyrmRig();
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

  // The cup rides a narrow-gauge tram along the ground, with a sliding fork on a rack.
  // The only connection at roof height is a sagging line of furnace guild pennants.
  private void blastTram() {
    String brick = "bricks", slab = "stone_bricks", slate = "deepslate_tiles";
    String clay = "terracotta", oak = "oak_planks", rail = "iron_block";
    box("cobblestone",-78,0,6,-10,5,51);
    box(slab,-70,5,12,-12,16,47);
    box(brick,-63,16,14,-22,44,46);
    box(slate,-64,44,10,-21,48,47);
    box("polished_granite",-60,48,16,-23,51,46);
    box(brick,-56,51,18,-29,59,45);
    // Twin open stacks, with heat bands rather than solid caps.
    stack(-65,24,50,80);
    stack(-42,26,57,70);
    pair("smooth_sandstone",14,17,10,19,36,14);
    pair("smooth_sandstone",9,36,10,17,42,14);
    box(clay,-51,38,10,-33,44,14);
    box("red_sandstone",-47,38,8,-37,44,10);
    box(ROCK,-56,18,12,-28,36,14);
    box(ROCK,-51,36,12,-33,38,14);
    box(IRON,-56,16,8,-28,18,14);
    // Tap hole above a glowing checkerboard of firebrick.
    box(COPPER,-53,26,11,-31,29,12);
    box("coal_block",-49,29,11,-35,35,12);
    for(int i=0;i<7;i++) {
      int x=-56+4*i;
      int h=21+((11*i+3)%5);
      lit(0xe95513,x,18,11,x+4,h,12);
      lit(0xffb62a,x+1,18,10,x+3,h-2,11);
      box(IRON,x,18,9,x+1,25,11);
    }
    // Floor hatch and ash pans.
    box("gravel",-56,6,10,-28,15,12);
    for (int x : new int[]{-55,-41}) {
      box(IRON,x,7,9,x+12,14,10);
      box(ROCK,x+3,10,8,x+9,12,9);
    }
    // Bellows on the cooler side, with the leather folds exposed.
    box(OAK,-22,16,19,-12,20,44);
    box("brown_wool",-21,20,20,-13,37,43);
    for(int i=0;i<4;i++) box(WOOD,-22,21+4*i,19,-12,23+4*i,44);
    box(OAK,-22,37,17,-11,41,44);
    box(COPPER,-20,41,21,-15,49,26);
    box(COPPER,-25,49,20,-15,53,26);

    // Small cantilever over the hot valve. Copper flashing wraps the eaves.
    box(OAK,-70,16,3,-64,72,10);
    box(OAK,-22,42,4,-16,71,10);
    box(WOOD,-69,49,5,-17,54,12);
    box("weathered_cut_copper",-72,54,-5,-13,57,6);
    box("cut_copper",-71,57,2,-14,60,12);
    box("exposed_cut_copper",-71,60,7,-15,65,20);
    box("cut_copper",-69,65,16,-15,68,23);
    for(int x : new int[]{-65,-22}) box(COPPER,x,71,2,x+5,75,8);
    box(WOOD,-65,66,4,-61,71,7);
    box(OAK,-71,35,-3,-60,40,5);
    box(IRON,-68,34,-5,-60,39,-3);
    chain(-64,26,34,-2,IRON,rail);
    box(slab,-77,0,-7,-55,6,6);
    box("polished_granite",-72,6,-5,-56,14,6);
    box(IRON,-70,8,-6,-58,13,-5);
    rim(COPPER,-72,14,-6,-56,16,7,2);

    // The millrace. Back posts stand on separate rubble footings. The wheel turns
    // in front of the support, taking up the cable which runs down to the tram.
    box("mossy_cobblestone",28,0,-15,79,5,22);
    box(slab,31,0,22,69,8,35);
    box(slab,57,5,1,76,19,22);
    box(WOOD,57,19,3,69,74,8);
    box(OAK,58,8,25,68,57,33);
    box(IRON,56,45,11,70,55,25);
    box(OAK,43,8,14,51,45,22);
    box(WOOD,50,38,13,66,44,20);
    box("mossy_stone_bricks",56,15,22,71,30,34);
    box("mossy_stone_bricks",31,8,23,54,21,32);
    box(OAK,70,19,11,76,44,16);
    box(IRON,47,35,-11,79,38,-8);
    box(WOOD,60,34,-12,68,44,-11);
    box(IRON,62,44,-11,66,47,-9);
    box(OAK,42,73,-6,83,77,7);
    box(oak,42,77,-6,83,79,-3);
    box(oak,42,77,4,83,79,7);
    box(WOOD,56,74,7,70,78,8);
    box(OAK,60,47,0,68,56,3);
    box(OAK,58,5,-8,69,30,1);
    box(IRON,58,30,-11,69,35,-8);
    box(COPPER,59,31,-12,69,34,-11);
    chain(64,24,30,-10,IRON,rail);

    // Hang the three emblems independently, so daylight shows between the flags.
    int[] x = {-17,-9,1,10,20,30,38,45};
    int[] y = {73,71,69,67,68,70,72};
    for(int i=0;i<y.length;i++) {
      box(OAK,x[i],y[i],2,x[i+1],y[i]+2,4);
      if(i>0) box(WOOD,x[i]-1,Math.min(y[i-1],y[i]),1,x[i]+1,Math.max(y[i-1],y[i])+2,2);
    }
    flag(-5,70,"fire","red_wool");
    flag(13,67,"hammer","yellow_wool");
    flag(31,70,"drop","cyan_wool");

    // Open, tub-shaped quench tank. Iron hoops wrap the staves.
    box(WOOD,28,5,-14,57,9,13);
    rim("spruce_planks",28,9,-14,57,18,13,2);
    box(IRON,27,6,-15,58,8,-14);
    box(IRON,27,14,-15,58,16,-14);
    for(int i : new int[]{44,53}) box(IRON,i,6,-16,i+3,17,-15);
    box(rail,35,18,-14,51,19,-12);
    box(COPPER,30,11,8,55,24,11);
    box(IRON,32,21,7,54,23,8);
    box(IRON,33,16,6,35,21,7);
    box(IRON,51,16,6,53,21,7);

    // A narrow track in front of the loading stone. The basalt sill behind it
    // catches drips without bridging across the rune.
    box(slab,-52,0,-8,-8,4,6);
    box(slab,8,0,-8,28,4,8);
    box("coarse_dirt",-9,0,8,28,2,15);
    for(int i=-54;i<42;i+=8) box(OAK,i,0,-23,i+4,2,-15);
    box(rail,-55,2,-22,44,4,-21);
    box(rail,-55,2,-17,44,4,-16);
    for(int i : new int[]{-55,42}) box(IRON,i,4,-23,i+2,11,-15);

    part=Part.LAVA;
    lit(0xff511d,-70,14,-4,-58,15,5);
    lit(0xffc149,-68,15,-3,-65,16,1);
    part=Part.WATER;
    lit(0x1f6f94,30,10,-12,55,15,8);
    lit(0x57cdf9,32,15,-10,38,16,-9);
    lit(0x57cdf9,47,15,-8,51,16,-7);
    lit(0x1f8eb2,43,77,-3,83,78,4);

    part=Part.WINCH;
    // Eight square scoops carried by a stepped oak frame.
    for(int i=0;i<4;i++) {
      paddle(i,OAK,-2,4,2,12,-4);
      paddle(i,oak,-6,15,6,19,-7);
      paddle(i,WOOD,6,13,10,17,-5);
      paddle(i,WOOD,9,9,13,13,-6);
      paddle(i,oak,10,10,14,14,-8);
      paddle(i,IRON,-3,12,3,15,-6);
      paddle(i,COPPER,-2,16,2,18,-8);
    }
    box(OAK,60,48,-7,68,56,0);
    box(IRON,59,47,-9,69,57,-7);
    box(COPPER,61,49,-11,67,55,-9);
    box(rail,63,51,-13,65,53,-11);

    part=Part.TRAY;
    box(IRON,33,17,-6,53,20,6);
    rim(clay,33,20,-6,53,22,6,2);
    box(rail,31,18,-3,33,21,3);
    box(rail,53,18,-3,55,21,3);

    part=Part.TROLLEY;
    box(IRON,-10,6,-23,10,10,-15);
    for (int i : new int[]{-9,4}) {
      box(ROCK,i,4,-23,i+5,6,-15);
      box(COPPER,i+1,5,-24,i+4,8,-23);
    }
    box(rail,-9,10,-21,-5,39,-17);
    for(int i=0;i<8;i++) box(IRON,-8,11+3*i,-22,-6,13+3*i,-21);
    box(COPPER,-10,39,-22,-4,42,-16);
    box(OAK,2,10,-22,9,13,-16);
    part=Part.HOIST;
    box(IRON,-9,-2,-17,2,2,-14);
    box(IRON,-2,-2,-14,2,2,-8);
    box(COPPER,-10,-3,-22,-9,3,-16);
    part=Part.BUCKET;
    box(ROCK,-8,-6,-5,8,-4,5);
    rim("polished_granite",-10,-4,-6,10,4,6,2);
    rim(IRON,-11,4,-7,11,6,7,3);
    box(COPPER,11,3,-3,14,6,3);
    box(IRON,-4,-3,-8,4,3,-6);
  }

  private void paddle(int turn,String material,int x,int y,int X,int Y,int z) {
    for(int i=0;i<turn;i++) {
      int a=-Y,b=-y;
      y=x; Y=X; x=a; X=b;
    }
    int Z = z == -8 ? -6 : 0;
    box(material,64+x,52+y,z,64+X,52+Y,Z);
  }

  private void flag(int x,int y,String motif,String wool) {
    box("workshop/foundry_"+motif,x-8,y-16,0,x+8,y,1);
    for(int i : new int[]{-7,5}) {
      box(wool,x+i,y,0,x+i+2,y+3,1);
      box(wool,x+i,y-19,0,x+i+2,y-16,1);
    }
    box(wool,x-4,y-18,0,x+4,y-16,1);
  }

  private void stack(int x,int z,int low,int top) {
    box("bricks",x,low,z,x+16,top-7,z+17);
    box(IRON,x-1,top-7,z-1,x+17,top-5,z+18);
    rim("bricks",x,top-5,z,x+16,top,z+17,3);
    box(ROCK,x+3,top-5,z+3,x+13,top-4,z+14);
  }

  // The paired furnaces of the Sunbird and Moonbird. Their pinions frame three
  // suspended stars. No gantry or running gear crosses the space between them.
  private void sky() {
    String white = "quartz_block_side", gold = GOLD;
    String lapis = "lapis_block", tile = "prismarine_bricks", rock = "tuff_bricks";
    String rust = "red_sandstone", red = "red_terracotta", ash = "gray_terracotta";

    // The firebird's nest. A cleft between the stones reveals the fire inside.
    box(ash,-79,0,6,-10,4,49);
    box(rock,-66,4,16,-15,11,47);
    box(ash,-61,11,22,-24,18,45);
    box("gilded_blackstone",-58,18,21,-27,23,43);
    pair("polished_tuff",15,4,9,26,12,16);
    pair(ROCK,11,12,11,23,18,22);
    pair(COPPER,10,18,14,20,25,21);
    box(ROCK,-55,4,11,-29,11,16);
    lit(0xf5430f,-52,5,10,-32,10,11);
    lit(0xffaa1a,-48,6,9,-36,10,10);
    for(int x=-52; x<=-34; x+=6) box(ash,x,4,8,x+2,10,9);
    // Layered pinions. The outer feathers are higher than the crown.
    pair(red,12,22,20,22,55,44);
    pair(rust,20,27,24,29,48,43);
    pair(red,23,48,26,29,61,44);
    pair(rust,17,41,14,25,57,23);
    pair(COPPER,19,43,10,22,58,14);
    pair("orange_terracotta",17,42,5,23,49,10);
    box(red,-70,58,23,-59,72,43);
    box(ROCK,-68,61,34,-52,69,48);
    box(red,-29,55,16,-12,67,22);
    for(int i=0;i<3;i++) {
      int d=12+6*i, h=59+6*i;
      pair("orange_terracotta",d,48+3*i,9,d+5,h,15);
      pair("yellow_terracotta",d,h,8,d+5,h+4,16);
      pair("red_sandstone",d+1,49+3*i,7,d+4,h,9);
      pair(gold,d+2,h+4,8,d+5,h+7,13);
      pair(red,d+3,h+6,4,d+5,h+7,8);
      pair(gold,d+4,h+7,4,d+6,h+9,8);
    }
    // An angular hooked bill opens into the stream at X=-42, Y=32.
    box(red,-58,24,17,-26,54,43);
    box(rust,-54,53,19,-30,61,42);
    box("red_sandstone",-50,61,22,-34,71,45);
    box(COPPER,-47,71,24,-37,75,43);
    box(gold,-44,75,25,-40,79,42);
    box("orange_terracotta",-57,37,11,-27,53,17);
    box(ROCK,-53,28,11,-31,36,17);
    box(COPPER,-52,25,8,-32,28,18);
    box(gold,-48,27,7,-36,29,11);

    pair("orange_terracotta",11,29,10,15,36,16);
    pair(gold,13,26,9,15,30,10);
    box(gold,-50,36,7,-34,41,14);
    box("yellow_terracotta",-46,41,6,-38,47,11);
    pair(ROCK,4,41,9,14,48,12);
    pair(red,3,47,7,10,52,10);
    pair(COPPER,8,50,6,15,55,11);
    for (int x : new int[]{-51,-33}) {
      lit(0xff6a16,x-4,42,8,x+4,46,9);
      lit(0xffdf74,x-2,42,7,x+2,46,8);
      box(ROCK,x-1,42,6,x+1,45,7);
    }
    box(gold,-44,48,8,-40,55,12);
    box("yellow_terracotta",-46,55,10,-38,61,19);
    box("red_sandstone",-49,61,10,-35,67,22);
    box(COPPER,-48,65,6,-36,70,10);
    box(gold,-45,70,5,-39,74,10);
    lit(0xffde7b,-43,66,5,-41,69,6);

    // The left chain descends from the bird's talon to the hot intake.
    box("orange_terracotta",-68,35,4,-60,42,17);
    box(COPPER,-69,34,-3,-59,39,4);
    box(gold,-67,33,-4,-61,38,-3);
    chain(-64,26,34,-1,ROCK,gold);
    box(rock,-78,0,-7,-54,4,6);
    box("gilded_blackstone",-73,4,-5,-55,8,6);
    box(red,-71,8,-5,-57,13,6);
    box(ROCK,-69,9,-6,-59,12,-5);
    rim(COPPER,-72,13,-6,-56,16,7,2);

    // Individual stars follow the arc traversed by the cup. The center star has a
    // long falling point. Its smaller satellites mark the two ends of the arc.
    star(-4,69,6);
    star(17,74,4);
    star(32,66,3);

    // The moonbird is a long-necked heron in profile. Its crest sweeps back over
    // the reservoir. The head and counterweighted tail enclose a crescent of sky.
    box(rock,26,0,-16,77,4,22);
    box(tile,29,4,-14,57,8,14);
    box("mossy_stone_bricks",31,0,22,70,10,35);
    box(TILE,32,10,23,67,20,32);
    box(lapis,50,20,20,69,29,30);
    box(tile,38,20,21,50,25,29);
    box(white,57,4,-7,75,17,20);
    box(TILE,57,17,-3,71,33,20);
    box(tile,58,33,3,70,58,21);
    box(lapis,59,31,21,69,54,28);
    box("light_blue_terracotta",57,29,20,69,31,32);
    box(white,67,42,0,72,60,14);
    // Tail feathers curl over the right-hand edge of the plinth.
    for (int i=0;i<3;i++) {
      int x=71+i*4, y=25+6*i;
      box(TILE,x,y-8,4,x+4,y+2,19);
      box(lapis,x,y+2,3,x+4,y+6,17);
      box(white,x+1,y+6,4,x+4,y+9,12);
    }
    box(white,73,34,10,78,39,16);
    box(lapis,75,39,8,78,44,15);
    box(tile,47,32,9,58,43,18);
    box(white,48,43,11,58,47,17);
    box(lapis,45,37,10,51,42,13);
    box(white,45,33,12,48,37,14);
    // Bent neck, dark eye stripe and long gold bill above the mould.
    box(white,54,52,0,67,61,15);
    box(white,45,57,-3,60,66,8);
    box(lapis,43,60,-4,62,65,-3);
    box(ROCK,46,59,-5,52,64,-4);
    lit(0x67f7ff,47,60,-6,50,63,-5);
    box(white,47,66,-2,64,70,7);
    box(lapis,55,70,-1,70,74,6);
    box(tile,65,74,0,79,77,5);
    box(white,72,77,0,84,79,4);
    box(white,64,66,1,75,69,5);
    box(gold,37,56,-3,45,60,5);
    box("yellow_terracotta",35,54,-2,42,58,4);
    box(gold,35,51,-1,38,54,3);
    box(white,39,55,5,45,58,7);

    box(TILE,59,27,-11,69,34,-3);
    box(white,58,30,-12,70,35,-11);
    box(tile,58,17,-7,68,27,-3);
    chain(64,23,27,-10,lapis,gold);
    // Two sharply cut wings fold down across the arms of the valve.
    for (int i=0; i<3; i++) {
      int x=48+i*4;
      box(white,x,42-i*4,-11,x+4,47-i*4,-8);
      box(tile,x,38-i*4,-10,x+3,42-i*4,-8);
      box(white,124-x,42-i*4,-11,128-x,47-i*4,-8);
      box(tile,125-x,38-i*4,-10,128-x,42-i*4,-8);
    }
    box(lapis,60,48,-9,68,56,3);
    box(lapis,46,41,0,56,47,9);
    box(tile,53,40,-8,56,45,0);
    box(tile,72,40,-8,75,45,3);
    box(white,58,47,-10,70,56,-9);

    // Broad pale lip with two staggered courses suggesting a scallop shell.
    rim("prismarine_bricks",29,8,-14,57,16,14,2);
    rim(white,28,16,-15,58,18,15,3);
    box(gold,37,18,-15,50,19,-12);
    for(int i=0;i<3;i++) {
      int a=30+4*i;
      box(white,a,7+i*2,-16,a+4,12+i*2,-14);
      box(white,82-a,7+i*2,-16,86-a,12+i*2,-14);
    }
    box(lapis,41,11,-17,45,16,-16);
    box(white,30,8,15,54,13,21);
    box(TILE,32,13,16,54,21,22);
    box(lapis,36,21,16,50,24,20);
    box(white,40,24,16,46,28,19);
    // Single, broken pavement of stars in front of the controller.
    for(int x : new int[]{-32,-16,0,16}) {
      box(TILE,x-6,0,-16,x+6,2,-8);
      box(lapis,x-3,2,-15,x+3,3,-9);
      box(gold,x-2,3,-14,x+2,4,-10);
    }
    box(rock,-53,0,-7,-9,3,6);
    box(tile,9,0,-6,24,3,14);
    box(lapis,-10,0,9,9,3,14);
    box(TILE,16,0,14,26,2,20);
    box(tile,60,0,-18,76,5,-16);

    part=Part.LAVA;
    lit(0xf93f15,-70,13,-4,-58,15,5);
    lit(0xffb855,-65,15,0,-59,16,3);
    part=Part.WATER;
    lit(0x218fb9,31,9,-12,55,15,12);
    lit(0x78f6ff,33,15,-11,39,16,-10);
    lit(0x78f6ff,44,15,8,52,16,9);

    part=Part.WINCH;
    box(lapis,60,48,-13,68,56,-10);
    box(gold,62,56,-13,66,62,-10);
    box(gold,62,42,-13,66,48,-10);
    box(gold,56,50,-13,60,54,-10);
    box(gold,68,50,-13,72,54,-10);
    lit(0x85faff,62,50,-14,66,54,-13);

    part=Part.TRAY;
    box(TILE,34,17,-5,52,20,5);
    rim(gold,33,20,-6,53,22,6,2);
    box(white,31,19,-3,34,21,3);
    box(white,52,19,-3,55,21,3);
    part=Part.BUCKET;
    // Floating crucible: no solid connection to the bridge or to the loading rune.
    box(TILE,-6,-5,-5,6,-3,5);
    rim(white,-10,-3,-6,10,3,6,2);
    rim(gold,-11,3,-7,11,6,7,3);
    box(gold,11,4,-3,14,6,3);
    box(lapis,-4,-2,-7,4,3,-6);
    lit(0x59e6fd,-2,-1,-8,2,2,-7);
    box(gold,-4,-6,-3,4,-5,3);
    for(int x : new int[]{-9,6}) {
      box(TILE,x,-4,-6,x+3,-3,6);
      box(gold,x,-3,-7,x+3,2,-6);
    }
  }

  private void star(int x,int y,int radius) {
    box(TILE,x-radius,y-radius,0,x+radius,y+radius,5);
    box(GOLD,x-radius,y-1,-1,x+radius,y+1,0);
    box(GOLD,x-1,y-radius,-1,x+1,y-1,0);
    box(GOLD,x-1,y+1,-1,x+1,y+radius,0);
    box(GOLD,x-1,y-2*radius,1,x+1,y-radius,4);
    box(GOLD,x-1,y+radius,1,x+1,y+radius+2,4);
    lit(0x99fcff,x-1,y-1,-2,x+1,y+1,-1);
  }

  private void wyrmRig() {
    String lining = ROCK, pin = "exposed_copper", beam = IRON, band = "red_nether_bricks";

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
    // The mould and item use a common opening. Each power train has its own moving envelope.
    g.box(0,31,9,-6,55,22,6);
    g.box(0,36,20,-4,50,30,4);
    g.box(0,-53,10,-9,45,46,9);
    switch (design) {
      case 0 -> {
        g.box(0,53,41,-20,75,63,-11);
        g.box(0,-54,59,-9,42,74,8);
        g.box(0,-44,17,-8,32,61,8);
      }
      case 1 -> {
        g.box(0,44,32,-8,84,72,0);
        g.box(0,56,44,-13,72,60,-8);
        g.box(0,-52,4,-24,40,10,-15);
        g.box(0,-52,10,-22,26,42,-16);
        g.box(0,-51,13,-17,32,39,-8);
      }
      case 2 -> g.box(0,53,41,-14,75,63,-10);
    }
  }
}
