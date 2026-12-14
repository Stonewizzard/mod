package com.example.examplemod;

/** Five terraces climb to an open-air altar. The origin is the bottom centre of
 * the offering tray. The stair comes from -Z and the sensor is to the right (+X).
 * All carving, including the raised inlay on the rails, uses the 16px block grid. */
public final class SculkTemple {
  private static final String
      BELL = "workshop/echo_bronze", SONG = "workshop/echo_tablet", LAPIS = "workshop/wet_slate",
      THORN = "workshop/sculk_spine", BLOOM = "workshop/sculk_blossom", PITH = "workshop/sculk_pith",
      BRICK = "deepslate_bricks", TILE = "deepslate_tiles", STONE = "workshop/nightstone",
      FRET = "workshop/gate_fret", BROKEN = "workshop/split_fret", TREAD = "workshop/temple_tread",
      PLUME = "workshop/palace_plume", CRUST = "workshop/sculk_crust", ROOT = "workshop/sculk_roots",
      SCULK = "sculk", BONE = "bone_block_side", JADE = "dark_prismarine", TEAL = "oxidized_copper",
      DARK = "black_concrete";
  private static final int DEEP = 0x0b4d55, SEA = 0x13a9a0, FIRE = 0x2afaea, MIST = 0xc1fff3;

  private final WorkshopGeometry m;
  private final int design;
  private final float time, progress, beat, grasp;
  private final boolean active, loaded;

  static void build(WorkshopGeometry m, float time, boolean active) {
    build(m, time, active, active ? .5F : 0, active);
  }

  public static void build(WorkshopGeometry m, float time, boolean active, float progress, boolean loaded) {
    var temple = new SculkTemple(m, time, active, progress, loaded);
    for (int tier = 0; tier < 5; tier++) {
      temple.terrace(tier);
      temple.flight(tier);
    }
    temple.tray();
    temple.sensor();
    switch (temple.design) {
      case 1 -> temple.scream();
      case 2 -> temple.rift();
      default -> temple.sunfall();
    }
  }

  private SculkTemple(WorkshopGeometry m, float time, boolean active, float progress, boolean loaded) {
    this.m = m;
    this.design = m.design();
    this.time = time;
    this.active = active;
    this.progress = progress;
    this.loaded = loaded;
    grasp = active ? Math.max(0, Math.min(1, Math.min((progress-.28F)*6, (1-progress)*5))) : 0;
    // The weaker second beat is separated from the first by a short rest.
    float phase = active ? progress * 3 : time / (loaded ? 31 : 54);
    phase -= (float)Math.floor(phase);
    beat = Math.max(peak(phase, .14F, .14F), .69F * peak(phase, .39F, .17F));
  }

  private static float peak(float x, float center, float radius) {
    return Math.max(0, 1 - Math.abs(x - center) / radius);
  }

  private static int blend(int from, int to, float t) {
    int result = 0;
    for (int i = 0; i <= 16; i += 8) {
      int a = from >> i & 255, b = to >> i & 255;
      result |= Math.round(a + t * (b - a)) << i;
    }
    return result;
  }

  /** The first 20 ticks carry the signal from the serpent eyes up through the
   * crown. The retreat starts at the foot of the stair as the shell opens. */
  private int pulse(float station) {
    float idle = (time % 143) / 105;
    if (!active) {
      float ripple = peak(idle, station + .12F, .12F);
      return blend(DEEP, loaded ? FIRE : SEA, .14F + .86F * ripple);
    }
    float local = progress - .39F * station;
    float pulse = peak(local, .035F, .06F);
    float hold = Math.min(1, Math.max(0, local * 20));
    // A weaker afterglow keeps the path visible behind the wave travelling uphill.
    hold *= .38F + .62F * Math.min(1, Math.max(0, (.2F-local)*8));
    float fade = Math.min(1, Math.max(0, (1 - progress - .23F*(1-station)) * 12));
    return blend(blend(DEEP, FIRE, hold * fade), MIST, pulse);
  }

  // Mirror the carving in X without reversing the face winding.
  private void block(String material, int x, int y, int z, int X, int Y, int Z) {
    // Contact wakes the whole course. Infection crosses the relief in
    // patches before dying back into the carvings as the offering cools.
    // Keep all changes on existing surfaces so the stair remains walkable.
    // Preserve the old tool marks behind the offering, even at full bloom.
    boolean relic = material.equals("workshop/temple3_pick")
        || material.equals(GILT) && (y <= 20 || x > 0 && y >= 32 && y < 37);
    if (active && !relic && !material.equals(SCULK) && !material.equals(DARK) && !material.equals(BONE)
        && !material.equals(IVORY) && !material.equals(BRICK) && !material.equals(TILE) && !material.equals(RIFT)
        && ((Math.abs(X-x)+z+Z)&3)!=0) {
      float reach = Math.abs(x+X)*.003F + Math.abs(z+Z)*.002F + Math.abs(y+Y)*.0017F;
      float lag = ((Math.abs(X-x) + 3*z + Z) & 3)*.014F;
      float onset = y>=0 ? Math.min(.44F,reach+lag) : .1F+.41F*reach;
      if (progress > onset && progress < 1 - .44F*onset) {
        material = progress < onset+.09F ? SILT : ((z+Z)&1)==0 ? ROOT : CRUST;
      }
    }
    m.material(material);
    int tint = switch (material) {
      case BONE -> 0xd2dfbd;
      case TEAL -> 0xabe7dc;
      case BRICK -> 0xc9d9e2;
      default -> 0xffffff;
    };
    m.box(tint, Math.min(x,X), y, z, Math.max(x,X), Y, Z);
  }

  private void light(int color, int x, int y, int z, int X, int Y, int Z) {
    m.material("white_concrete");
    m.glow(color, Math.min(x,X), y, z, Math.max(x,X), Y, Z);
  }

  // Each string is a line of eight-pixel wide panels seen from outside the pyramid.
  // The carved fret (f) fractures (b), then vanishes under roots (r) and sculk (s).
  // The two extreme front panels meet the serpent heads at the stair.
  private static final String[] WEST_FRONT = {"ssrrsrbfb", "srsrsrb", "srrsb", "ssr", "r"};
  private static final String[] EAST_FRONT = {"ffbbssrff", "ffbbrsf", "bsrrs", "sbr", "s"};
  private static final String[] WEST = {
      "ssrrssbbffffbbssssrrsb", "rsssrrbbfsrrrbbbff", "ssrrrsbbffbsrr",
      "rsrssssbbb", "ssrsbs"
  };
  private static final String[] EAST = {
      "ffbbssrrrrbbffffffbsrs", "ffbbrrssbsrbbfffff", "srrssbffffbbss",
      "ssbffssrrs", "rrssbf"
  };
  private static final String[] REAR = {
      "bbbffssrrssbbbffffbbrrssff", "srrsbbffbbrrsssrrbbfff",
      "ssrsbffffbssrsbbff", "srrsbbffsrrrsb", "ssrssbbrrs"
  };

  private void terrace(int tier) {
    int r = 104-16*tier, y = -80+16*tier;
    // The interior is a solid course. Four separate outer bands leave the stair cut open.
    block(tier == 4 ? CRUST : BRICK, 16-r, y, 16-r, r-16, y+16, r-16);
    face(0, tier, -r, WEST_FRONT[tier]);
    face(0, tier, 32, EAST_FRONT[tier]);
    face(1, tier, 16-r, WEST[tier]);
    face(2, tier, 16-r, EAST[tier]);
    face(3, tier, -r, REAR[tier]);
  }

  private void face(int side, int tier, int start, String row) {
    int end = start + 8*row.length();
    if (design == 1) {
      gallery(side, tier, start, end);
      return;
    }
    if (design == 2) {
      thicket(side, tier, start, end);
      return;
    }
    wall(BRICK, side, tier, start, 0, 1, end, 3, 16);
    // Carving gives way to roots, which push forward out of the masonry.
    for (int i = 0; i < row.length();) {
      char tile = row.charAt(i);
      int j = i+1;
      while (j < row.length() && row.charAt(j) == tile) j++;
      int u = start+8*i, v = start+8*j;
      String texture = switch (tile) {
        case 'b' -> BROKEN;
        case 's' -> SCULK;
        case 'r' -> ROOT;
        default -> FRET;
      };
      wall(texture, side, tier, u, 3, tile == 's' ? 1 : tile == 'r' ? 2 : 3, v, 13, 16);
      if (tile == 'r') {
        int mid = (u+v)/2;
        // Fork in the veins facing outward. Its brightest branch follows the climb.
        int signal = pulse(.075F + .136F*tier);
        if ((i+tier)%2 == 0) {
          vein(signal, side, tier, mid-3, 8, mid, 10);
          vein(signal, side, tier, mid, 6, mid+2, 9);
          vein(DEEP, side, tier, mid+2, 5, mid+4, 7);
        } else {
          vein(signal, side, tier, mid-1, 5, mid+1, 10);
          vein(SEA, side, tier, mid+1, 9, mid+3, 11);
          vein(DEEP, side, tier, mid-3, 6, mid-1, 7);
        }
      }
      // Two deep cuts across the lintel, like the outline of a shrieker.
      if (tile == 'f' && j > i+1) {
        int mid = (u+v)/2;
        wall(TEAL, side, tier, mid-6, 4, 2, mid-4, 10, 3);
        wall(TEAL, side, tier, mid+4, 4, 2, mid+6, 10, 3);
        wall(JADE, side, tier, mid-4, 5, 2, mid+4, 12, 3);
        vein(pulse(.12F + .13F*tier), side, tier, mid-3, 8, mid+3, 9);
        vein(SEA, side, tier, mid-1, 9, mid+1, 11);
        vein(SEA, side, tier, mid-1, 6, mid+1, 8);
      }
      String cap = switch (tile) {
        case 's' -> CRUST;
        case 'r' -> SCULK;
        case 'b' -> TILE;
        default -> STONE;
      };
      // Leave a broken edge where growth pries the two stones apart.
      if (tile == 'r' && j > i+1) {
        wall(ROOT, side, tier, u, 13, 0, u+6, 16, 16);
        wall(cap, side, tier, u+6, 13, 1, v, 16, 16);
      } else {
        wall(cap, side, tier, u, 13, 0, v, 16, 16);
      }
      i = j;
    }
  }

  // Local u goes along a wall, d increases toward the centre.
  private void wall(String material, int side, int tier, int u, int y, int d, int v, int Y, int D) {
    int r = 104-16*tier, b = 24-r;
    switch (side) {
      case 0 -> block(material, u,b+y,d-r, v,b+Y,D-r);
      case 1 -> block(material, d-r,b+y,u, D-r,b+Y,v);
      case 2 -> block(material, r-D,b+y,u, r-d,b+Y,v);
      default -> block(material, u,b+y,r-D, v,b+Y,r-d);
    }
  }

  private void vein(int color, int side, int tier, int u, int y, int v, int Y) {
    int r = 104-16*tier, b = 24-r;
    switch (side) {
      case 0 -> light(color, u,b+y,1-r, v,b+Y,2-r);
      case 1 -> light(color, 1-r,b+y,u, 2-r,b+Y,v);
      case 2 -> light(color, r-2,b+y,u, r-1,b+Y,v);
      default -> light(color, u,b+y,r-2, v,b+Y,r-1);
    }
  }

  /** Sixteen quarter steps followed by two slab steps and a 27-pixel landing. The guide lights sit
   * flush with the treads so there is no lip to catch the player during the climb. */
  private void flight(int tier) {
    int b = -80 + tier*16, front = b-24;
    String step = design == 1 ? LAPIS : design == 2 ? VINE : TREAD;
    for (int i = 0; i < (tier == 4 ? 2 : 4); i++) {
      int y = b+(tier == 4 ? 8 : 4)*(i+1), z = front+(tier == 4 ? 5 : 4)*i;
      int end = tier == 4 ? (i == 0 ? front+5 : front+16) : z+4;
      int signal = pulse(.05F + (4*tier+i)*.038F);
      // A line of light passes up the faces of the risers during corruption.
      block(step, -12, b, z+1, 12, y, end);
      block(step, -12, b, z, 12, y-2, z+1);
      int half = i == 0 ? 2 : i == 2 ? 7 : 4;
      block(step, -12, y-2, z, -half, y, z+1);
      block(step, half, y-2, z, 12, y, z+1);
      if (active) light(signal, -half, y-2, z, half, y, z+1);
      else block(design == 1 ? BELL : design == 2 ? BLOOM : ROOT, -half, y-2, z, half, y, z+1);
      for (int s = -1; s <= 1; s += 2) {
        block(JADE, s*12, b, z, s*16, y-1, end);
        block(design == 1 ? BELL : design == 2 ? PITH : s < 0 ? ROOT : TILE, s*12, y-1, z, s*14, y, end);
        light(signal, s*14, y-1, z, s*15, y, end);
        block(SCULK, s*15, y-1, z, s*16, y, end);
      }
    }
    for (int s = -1; s <= 1; s += 2) {
      if (design == 1) bellRail(s, tier, b, front);
      else if (design == 2) briar(s, tier, b, front);
      else if (tier == 0) serpent(s);
      else plumage(s, tier, b, front);
    }
  }

  /** The stair rails terminate in carved serpent heads, their upper jaws breaking
   * through the bottom course. Short ivory fangs catch the light around the mouth. */
  private void serpent(int side) {
    int x = side*24;
    int eye = blend(SEA, FIRE, beat);
    block(TILE, x-8, -80, -103, x+8, -78, -88);
    block(SCULK, x-7, -78, -99, x+7, -71, -88);
    block(JADE, x-8, -78, -104, x+8, -76, -99);
    block(DARK, x-7, -76, -102, x+7, -73, -99);
    light(pulse(0), x-2, -76, -103, x+2, -75, -102);
    block(STONE, x-8, -73, -104, x+8, -71, -99);
    block(side < 0 ? ROOT : TEAL, x-7, -71, -104, x+7, -69, -99);
    block(CRUST, x-8, -71, -99, x+8, -66, -88);
    block(PLUME, x-6, -66, -97, x+6, -64, -88);
    block(JADE, x-2, -69, -101, x+2, -66, -99);
    for (int s = -1; s <= 1; s += 2) {
      block(BONE, x+4*s, -76, -104, x+6*s, -73, -102);
      block(DARK, x+2*s, -69, -104, x+4*s, -68, -103);
      block(STONE, x+2*s, -67, -101, x+8*s, -65, -99);
      light(eye, x+3*s, -69, -100, x+7*s, -67, -99);
      block(DARK, x+4*s, -69, -101, x+5*s, -67, -100);
      block(TEAL, x+6*s, -66, -96, x+8*s, -64, -89);
    }
  }

  /** A line of carved quills runs along the serpent's spine. One of the two
   * balustrades has been nearly swallowed, leaving the shafts in the sculk. */
  private void plumage(int s, int tier, int b, int z) {
    int x = 24*s;
    boolean dark = s < 0 && tier != 2 || s > 0 && tier == 3;
    block(dark ? ROOT : BRICK, x-8, b, z, x+8, b+7, z+16);
    block(dark ? CRUST : TILE, x-8, b+7, z+3, x+8, b+12, z+16);
    block(dark ? SCULK : JADE, x-8, b+12, z+8, x+8, b+15, z+16);
    // Carved feather on the riser, and the ivory shaft across its stepped back.
    block(dark ? BROKEN : PLUME, x-6, b+7, z+1, x+6, b+12, z+3);
    block(dark ? TEAL : BONE, x-2, b+12, z+4, x+2, b+14, z+8);
    block(dark ? ROOT : PLUME, x-8, b+15, z+8, x+8, b+16, z+16);
    for (int f = -1; f <= 1; f += 2) {
      block(TEAL, x+2*f, b+12, z+6, x+5*f, b+14, z+8);
      block(dark ? ROOT : BONE, x+5*f, b+12, z+4, x+7*f, b+15, z+8);
      light(pulse(.15F*tier), x+2*f, b+9, z, x+5*f, b+10, z+1);
    }
  }

  // The old right-hand inspection slab has turned into a nest of sculk.
  // Its two coral-like forks wake up the instant the offering is made.
  private void sensor() {
    block(design == 1 ? LAPIS : design == 2 ? HUSK : JADE, 8,0,-8, 24,3,8);
    block(design == 1 ? BELL : design == 2 ? BLOOM : FRET, 9,3,-7, 23,6,7);
    block(CRUST, 8,6,-8, 24,8,8);
    block(DARK, 12,8,-4, 20,9,4);
    int hue = blend(SEA, MIST, active ? 1 : beat);
    light(hue, 13,9,-2, 16,10,2);
    light(hue, 16,9,-1, 19,10,1);
    light(hue, 16,9,1, 17,10,3);
    block(SILT, 11,3,-8, 17,6,-7);
    block(SCULK, 17,5,-8, 21,6,-7);
    light(hue, 17,4,-8, 19,5,-7);
    block(ROOT, 10,8,-7, 18,10,-4);
    block(SILT, 16,10,-6, 21,11,-4);
    block(SCULK, 18,8,-6, 23,10,-4);
    block(SILT, 20,8,4, 24,12,8);
    block(SCULK, 14,8,4, 20,10,8);
    block(ROOT, 9,8,-2, 12,11,5);
    block(THORN, 8,11,-2, 11,14,4);
    block(IVORY, 9,14,-2, 11,15,2);
    light(hue, 10,15,-1, 12,16,1);
    block(ROOT, 20,8,-2, 24,13,4);
    block(SILT, 21,13,-2, 24,15,2);
    light(hue, 21,15,-1, 23,16,2);
  }

  /** The carved sign lies in the upper surface of the table. Keep it exactly
   * flush with the 15px datum of the offering. Each face continues the
   * materials and profile of the terrace, even when the rune is empty. */
  private void tray() {
    int glow = active ? blend(FIRE, MIST, beat) : blend(SEA, loaded ? MIST : FIRE, beat);
    String border;
    if (design == 0) {
      border = JASPER;
      block(TILE, -8,0,-7, 8,4,8);
      block(FRET, -8,4,-5, 8,9,8);
      block(JASPER, -8,9,-7, 8,11,8);
      block(GILT, -7,11,-7, 7,12,8);
      block(JASPER, -8,12,-8, 8,14,8);
      block(GILT, -2,4,-7, 2,9,-5);
      light(glow, -1,6,-8, 1,9,-7);
      for (int s=-1; s<=1; s+=2) {
        block(GILT, s*2,7,-7, s*4,9,-5);
        block(JADE, s*4,4,-6, s*7,9,-5);
        block(GILT, s*4,8,-7, s*6,9,-6);
      }
    } else if (design == 1) {
      border = CRUST;
      block(LAPIS, -8,0,-8, 8,6,8);
      block(SCULK, -8,6,-7, 8,9,8);
      block(SILT, -7,9,-6, 7,12,8);
      block(CRUST, -8,12,-7, 8,14,8);
      light(glow, -2,8,-8, 2,9,-7);
      light(DEEP, -1,9,-7, 1,10,-6);
      for (int s=-1; s<=1; s+=2) {
        block(IVORY, s*4,6,-8, s*7,9,-7);
        block(IVORY, s*3,9,-8, s*6,11,-6);
        block(BONE, s*2,11,-8, s*5,12,-6);
      }
    } else {
      border = HUSK;
      block(FOSSIL, -8,0,-7, 8,4,8);
      block(SCULK, -7,4,-6, 7,11,8);
      block(RIFT, -8,11,-7, 8,14,8);
      block(HUSK, -8,4,-8, -3,8,-6);
      block(HUSK, 0,4,-8, 8,8,-6);
      block(HUSK, -8,8,-8, 0,11,-6);
      block(HUSK, 3,8,-8, 8,11,-6);
      light(pollen(.98F), -3,4,-7, 0,7,-6);
      light(glow, -3,7,-7, 0,8,-6);
      light(glow, 0,8,-7, 3,11,-6);
    }
    for (int s=-1; s<=1; s+=2) {
      block(border, 5*s,14,-8, 8*s,15,8);
      int z = s<0 ? -8 : 5;
      block(border, -5,14,z, 5,15,z+3);
    }
    for (int z = -5; z < 5; z++) {
      int edge = 4 - Math.min(3, Math.max(z, -z-1));
      block(SCULK, -5, 14, z, -edge, 15, z+1);
      block(SCULK, edge, 14, z, 5, 15, z+1);
      if (edge > 1) block(DARK, 1-edge, 14, z, edge-1, 15, z+1);
      if (z == -5 || z == 4) block(SCULK, -1, 14, z, 1, 15, z+1);
      else {
        light(glow, -edge, 14, z, 1-edge, 15, z+1);
        light(glow, edge-1, 14, z, edge, 15, z+1);
      }
    }
  }

  // Hanging chimes in the galleries answer the beat from the top of the stair.
  private static final String CAST = "workshop/bell_cast";
  private static final int BRONZE = 0x965538, EMBER = 0xffba67;

  private float strike(float station) {
    if (!active) return 0;
    float delay = .32F * station;
    return Math.max(peak(progress, delay+.045F, .05F),
        Math.max(.89F*peak(progress, delay+.26F, .075F), .71F*peak(progress, delay+.51F, .08F)));
  }

  private void gallery(int side, int tier, int start, int end) {
    wall(LAPIS, side, tier, start, 0, 4, end, 2, 16);
    wall(SCULK, side, tier, start, 2, 13, end, 12, 16);
    wall(JADE, side, tier, start, 12, 3, end, 14, 16);
    wall(LAPIS, side, tier, start, 14, 0, end, 16, 16);
    int width = (end-start)%16 == 8 && start == 32 ? 8 : 16;
    for (int u = start, i = 0; u < end; i++, u += width, width = 16) {
      width = Math.min(width, end-u);
      int v = u+width;
      int mid = (u+v)/2;
      int index = side*5+3*tier+i;
      float delay = tier*.15F + .12F*(1F-Math.abs(mid)/104F);
      int gold = blend(BRONZE, EMBER, strike(delay));
      if (i == 0 || v == end || width == 8 || i%3 == 0) {
        // A solid pier faced with an inset cast tablet, copper breaking
        // through the green patina where the upper stones bear down.
        wall(TILE, side, tier, u, 2, 6, v, 12, 13);
        wall(index%4 == 0 ? ROOT : i%3 == 0 ? SONG : LAPIS, side, tier, u, 2, 2, v, 12, 6);
        wall(BELL, side, tier, u, 12, 1, v, 14, 3);
        wall(CAST, side, tier, u+1, 0, 1, v-1, 2, 4);
        if (width == 16) {
          wall(JADE, side, tier, u, 2, 0, u+2, 12, 2);
          wall(JADE, side, tier, v-2, 2, 0, v, 12, 2);
          vein(gold, side, tier, mid-3, 9, mid+3, 10);
          vein(pulse(delay), side, tier, mid-1, 5, mid+1, 9);
        }
      } else if (index%7 == 1) {
        wall(ROOT, side, tier, u, 2, 2, v, 12, 13);
        wall(CRUST, side, tier, u, 0, 0, v, 2, 4);
        vein(pulse(delay), side, tier, u+3, 6, u+10, 8);
      } else {
        for (int j = 0; j < 3; j++) {
          int x = u+2+5*j, h = 3+(index+j*2)%4;
          wall(JADE, side, tier, x, h+2, 3, x+2, 12, 6);
          wall(BELL, side, tier, x-1, h, 2, x+3, h+2, 7);
          vein(gold, side, tier, x, h, x+2, h+1);
        }
      }
    }
  }

  private void bellRail(int s, int tier, int b, int z) {
    int x = s*24;
    int fire = blend(BRONZE, EMBER, strike(.15F*tier));
    block(LAPIS, x-8, b, z, x+8, b+3, z+16);
    block(BELL, x-7, b+3, z+1, x+7, b+5, z+15);
    block(SCULK, x-6, b+5, z+3, x+6, b+13, z+14);
    block(tier%2 == 0 ? SONG : ROOT, x-5, b+5, z+1, x+5, b+13, z+3);
    block(JADE, x-7, b+13, z+2, x+7, b+15, z+15);
    block(tier%2 == 0 ? BELL : CAST, x-6, b+15, z+3, x+6, b+16, z+14);
    for (int i = -1; i <= 1; i += 2) {
      block(TEAL, x+i*6, b+5, z+2, x+i*8, b+13, z+6);
      light(fire, x+i*6, b+8, z+1, x+i*8, b+10, z+2);
    }
    light(pulse(.16F*tier), x-1, b+7, z, x+1, b+11, z+1);
  }

  // The original courses of stone have been heaved apart by
  // roots. The denser colonies bear purple buds, then mature into ivory spines.
  private static final String FOSSIL = "workshop/sculk_fossil";
  private static final String VINE = "workshop/sculk_tread";
  private static final int IRIS = 0x865bcd, PETAL = 0xe5b6ff;

  private int pollen(float station) {
    float cycle = (float)Math.sin(time*.073F - 8*station);
    float bloom = active ? peak(progress, .45F*station+.12F, .16F) : .15F+.14F*cycle;
    return blend(IRIS, PETAL, bloom);
  }

  // Read along the five walls, from bottom course to summit. A colony runs
  // through the left half of the front, over the corner and along the west wall.
  // The opposite corner is still mostly intact.
  private static final String[][] GROWTH = {
      {"bbhrs", "rbbs", "rrh", "hr", "r"},
      {"rbbsrrshsss", "bhrrshsss", "rhrsbrs", "rhsrb", "hbr"},
      {"sshrssrrbbs", "sssrhrbbs", "shrssrb", "srrhb", "shb"},
      {"sssrrhbsrrhss", "srhbrrssshb", "srbbsshrb", "shrssrr", "hrrbb"},
      {"rsssr", "hrss", "brs", "rr", "b"}
  };

  private void thicket(int side, int tier, int start, int end) {
    String band = GROWTH[start == 32 ? 4 : side][tier];
    for (int u = start, i = 0; u < end; i++) {
      int width = u == 32 && side == 0 ? 8 : Math.min(16, end-u);
      int v = u+width;
      int mid = (u+v)/2;
      float along = .12F*tier + .1F*Math.abs(mid)/104F;
      char colony = band.charAt(i);
      if (colony == 's') {
        // Wide slate shelves with jagged edges where the roots emerge.
        wall(TILE, side, tier, u, 0, 1, v, 6, 16);
        wall(FOSSIL, side, tier, u, 6, 3, v, 14, 16);
        wall(STONE, side, tier, u, 14, 2, v, 16, 16);
        wall(PITH, side, tier, u, 6, 2, u+3, 11, 3);
      } else if (colony == 'r' || width < 16) {
        wall(FOSSIL, side, tier, u, 0, 1, v, 10, 16);
        wall(SCULK, side, tier, u, 10, 1, v, 13, 16);
        wall(ROOT, side, tier, u+1, 13, 3, v, 16, 16);
        wall(PITH, side, tier, u, 5, 0, mid, 11, 1);
        wall(PITH, side, tier, mid, 8, 0, v, 13, 1);
      } else if (colony == 'b') {
        // A cluster of young caps, smaller on the lower, outer edge.
        wall(SCULK, side, tier, u, 0, 1, v, 6, 16);
        wall(PITH, side, tier, u+2, 6, 4, v-2, 11, 16);
        wall(ROOT, side, tier, mid-4, 11, 9, v-3, 14, 16);
        wall(BLOOM, side, tier, mid-6, 14, 7, v-2, 16, 15);
        wall(BLOOM, side, tier, u, 10, 2, mid, 12, 4);
        wall(PITH, side, tier, u+2, 6, 3, u+4, 10, 4);
        vein(pollen(along), side, tier, u+1, 10, mid-1, 11);
        wall(SCULK, side, tier, mid, 6, 2, v-3, 8, 4);
      } else {
        // The oldest roots have a pair of exposed ridges. The long one
        // splinters through the outer skin towards the next step.
        wall(CRUST, side, tier, u, 0, 2, v, 8, 16);
        wall(SCULK, side, tier, u, 8, 3, v, 12, 16);
        wall(ROOT, side, tier, u+1, 12, 7, v, 15, 16);
        wall(PITH, side, tier, u, 8, 2, mid, 12, 3);
        wall(THORN, side, tier, u+2, 4, 0, u+5, 12, 2);
        wall(BONE, side, tier, u+3, 12, 1, u+5, 14, 4);
        wall(BONE, side, tier, u+4, 14, 3, u+5, 16, 5);
        wall(THORN, side, tier, mid+2, 8, 1, mid+5, 11, 3);
        vein(pulse(along), side, tier, u+5, 6, mid+1, 8);
        vein(SEA, side, tier, mid-1, 8, mid+1, 10);
      }
      u = v;
    }
  }

  private void briar(int s, int tier, int b, int z) {
    int x = s*24;
    block(CRUST, x-8, b, z, x+8, b+5, z+16);
    block(ROOT, x-7, b+5, z+3, x+7, b+10, z+16);
    block(PITH, x-4, b+10, z+6, x+5, b+13, z+16);
    block(SCULK, x-5, b+13, z+11, x+4, b+16, z+16);
    if (tier == 1 || tier == 3) {
      block(PITH, x-3, b+5, z+1, x+2, b+10, z+3);
      block(SCULK, x-6, b+10, z+4, x+3, b+13, z+6);
    } else if (s > 0) {
      block(THORN, x-4, b+5, z, x+1, b+10, z+3);
      block(BONE, x-3, b+10, z+1, x+1, b+13, z+5);
      block(BONE, x-2, b+13, z+3, x, b+16, z+6);
    } else {
      block(PITH, x-3, b+5, z+1, x+2, b+10, z+3);
      block(BLOOM, x-5, b+10, z, x+3, b+13, z+5);
      light(pollen(.15F*tier), x-4, b+9, z, x+1, b+10, z+1);
    }
    light(pulse(.16F*tier), x+2, b+6, z+2, x+6, b+8, z+3);
    light(SEA, x+5, b+8, z+2, x+6, b+10, z+3);
  }

  private static final String GILT = "workshop/temple3_gilt", JASPER = "workshop/temple3_jasper",
      SILT = "workshop/temple3_silt", IVORY = "workshop/temple3_ivory",
      RIFT = "workshop/temple3_rift", HUSK = "workshop/temple3_husk";

  // Each part releases before the offering is uncovered. Integer displacement
  // keeps the mesh and each frame cell on the same pixel grid.
  private int heave(int height, float start) {
    if (!active) return 0;
    float tick = Math.round(progress * 50) / 50F;
    float rise = (tick - start) / .22F;
    float release = (1 - tick) / .25F;
    return Math.round(height * Math.max(0, Math.min(1, Math.min(rise, release))));
  }

  // Sunfall. Two enormous stepped tablets meet at the head of the altar.
  // A cleft full of sculk forces the two halves of the anvil apart.
  private void sunfall() {
    block(TILE, -40,0,8, 40,4,40);
    block(FRET, -39,4,9, 39,8,39);
    block(JASPER, -40,8,8, 40,10,40);
    block(STONE, -40,10,24, 40,12,40);
    block(SCULK, -9,12,37, 9,41,40);
    block(ROOT, -6,41,37, 6,44,40);
    int gap = 1+heave(5,.25F);
    int crest = heave(24,.28F);
    // The hidden channel lights in stages before the stones move.
    for (int i=0; i<8; i++) {
      int x = gap == 1 ? 0 : i%3-1;
      int y = 12+i*4;
      int color = pulse(.69F+.04F*i);
      light(color, x-1,y,36, x+1,y+4,37);
      if (gap > 1) {
        int width = Math.min(gap, 3 + (i+1)%3);
        block(SILT, -width,y,35, width,y+4,36);
        light(blend(DEEP, FIRE, grasp), x-1,y,34, x+1,y+4,35);
        if (width > 3) light(color, 2,y,34, width,y+1,35);
      }
    }
    for (int side=-1; side<=1; side+=2) {
      tablet(side, gap);
      // The steps at the foot of the sun run down to two low, broken wings.
      block(side<0 ? ROOT : JADE, side*20,10,9, side*39,17,24);
      block(side<0 ? CRUST : GILT, side*21,17,9, side*39,19,24);
      block(JASPER, side*21,19,12, side*37,23,24);
      block(STONE, side*21,23,15, side*34,26,24);
      block(side<0 ? ROOT : PLUME, side*21,26,17, side*30,29,24);
      block(side<0 ? SCULK : GILT, side*21,29,20, side*27,31,24);
      for (int i=0; i<3; i++) {
        int x = 22+6*i;
        block(side<0 && i!=1 ? SILT : FRET, side*x,10,8, side*(x+4),17,9);
        block(side<0 ? ROOT : GILT, side*x,19,10, side*(x+2),23,12);
      }

      // Carved corner stones and a ruined fourth socket. Gold becomes
      // a teal vein as the wave climbs the edges of the offering stone.
      block(TILE, side*24,0,-8, side*40,4,8);
      block(side<0 ? ROOT : FRET, side*25,4,-6, side*39,10,8);
      block(side<0 ? CRUST : JADE, side*24,10,-7, side*40,13,8);
      block(side<0 ? SILT : GILT, side*26,13,-5, side*38,15,5);
      block(side<0 ? SCULK : JASPER, side*28,15,-4, side*36,16,4);
      block(side<0 ? SCULK : GILT, side*30,4,-7, side*34,10,-6);

      block(JADE, side*7,10,8, side*20,13,24);
      block(SCULK, side*8,13,8, side*19,15,24);
      block(side<0 ? ROOT : FRET, side*10,15,8, side*16,18,24);
      block(side<0 ? CRUST : GILT, side*12,18,13, side*16,20,24);
      block(JASPER, side*13,20,17, side*16,24,24);
      for (int i=0; i<4; i++) {
        int z = 8+i*4;
        int h = 15+heave(4+i*2,.2F+i*.04F);
        if (h>15) {
          if (h>16) block(SILT, side*16,15,z, side*19,h-1,z+4);
          light(pulse(.7F+i*.045F), side*16,h-1,z, side*19,h,z+4);
        } else block(ROOT, side*16,15,z, side*19,16,z+4);
      }
    }
    block(TILE, -24,0,-7, -8,4,8);
    block(BROKEN, -23,4,-6, -9,9,8);
    block(SCULK, -24,9,-7, -8,11,8);
    block(GILT, -20,11,-4, -10,13,7);
    block(ROOT, -23,11,-5, -20,14,7);
    block(SILT, -22,14,-3, -17,16,6);

    // Dark water surges out of the aperture and runs to the tray.
    block(SCULK, -7,10,8, 7,12,24);
    for (int i=0; i<4; i++) {
      int h = 13+i+Math.min(crest, 2+i*2);
      int z = 8+i*4;
      if (h>12) block(SILT, -7,12,z, 7,h,z+4);
      light(pulse(.75F+i*.05F), -3,h,z+1, 3,h+1,z+3);
    }
    if (crest>0) {
      for (int i=0; i<crest; i+=4) {
        int height = Math.min(i+4,crest);
        int thickness = i == 0 ? gap : gap-1;
        int bend = i%12 == 0 ? -1 : 0;
        block(i%8 == 0 ? ROOT : SILT, -thickness,12+i,25, thickness,12+height,34);
        light(pulse(.68F+i*.014F), bend-1,12+i,24, bend+1,12+height,25);
      }
      block(SILT, -gap,12+crest,24, gap,14+crest,31);
      light(blend(SEA, FIRE, beat), -1,14+crest,24, 1,15+crest,29);
    }
  }

  // A broken stepped anvil glyph, cut in relief. The turns in the inlay
  // line up across the join when the two tablets come to rest.
  private void tablet(int s, int gap) {
    int x = s*gap;
    block(STONE, x,12,27, x+34*s,32,37);
    block(JASPER, x,32,27, x+33*s,35,37);
    block(JADE, x,35,27, x+26*s,39,37);
    block(BROKEN, x,39,27, x+20*s,42,37);
    block(JASPER, x,42,27, x+13*s,45,37);
    block(ROOT, x,45,27, x+8*s,47,36);
    block(s<0 ? SILT : GILT, x,47,27, x+6*s,48,36);
    block(JASPER, x,14,26, x+17*s,39,27);
    block(JASPER, x,39,26, x+12*s,43,27);
    block(TILE, x+17*s,13,26, x+33*s,32,27);
    block(s<0 ? ROOT : PLUME, x+19*s,16,25, x+31*s,31,26);
    block(s<0 ? CRUST : GILT, x+19*s,32,25, x+33*s,34,27);
    block(JASPER, x+18*s,34,25, x+24*s,37,27);
    block(GILT, x+14*s,39,25, x+19*s,41,27);
    block(STONE, x+13*s,37,25, x+17*s,39,26);
    anvil(s, x);
  }

  // A smith once worked here. From the top of the steps the gold inlay
  // still picks out a waist, projecting horn, hammer face and broad foot.
  // Where the mural is missing, the sculk has taken its exact shape.
  private void anvil(int s, int x) {
    int flare = blend(0xffcb6a, FIRE, grasp);
    block(GILT,x,32,25, x+16*s,37,26);
    block(GILT,x,29,25, x+13*s,32,26);
    block(GILT,x,27,25, x+8*s,29,26);
    block(GILT,x,23,25, x+5*s,27,26);
    block(GILT,x,21,25, x+8*s,23,26);
    block(GILT,x,18,25, x+11*s,21,26);
    block(GILT,x,16,25, x+14*s,18,26);
    block(s<0 ? ROOT : GILT,x+8*s,15,25, x+14*s,16,26);
    light(flare,x,36,24, x+14*s,37,25);
    light(flare,x,20,24, x+7*s,21,25);
    if (s<0) {
      // One edge of the tool relief has almost vanished into the stone.
      block(SCULK,x-16,29,24, x-11,34,25);
      block(SILT,x-14,27,24, x-7,29,25);
      block(ROOT,x-7,25,24, x-3,28,25);
      block(SILT,x-4,23,24, x-2,25,25);
      block(SILT,x-11,31,24, x-9,33,25);
      block(SILT,x-15,34,24, x-12,36,25);
      light(pulse(.94F),x-9,29,24, x-7,31,25);
      block(SCULK,x-12,16,24, x-8,18,25);
      block(ROOT,x-14,17,24, x-12,19,25);
    } else {
      block(GILT, x+16,34,24, x+21,37,25);
      block(GILT, x+16,32,24, x+19,34,25);
      block(GILT, x+13,30,25, x+16,32,26);
      light(flare, x+14,35,24, x+16,36,25);
      block(JASPER, x+1,31,24, x+5,33,25);
      block(JASPER, x+4,29,24, x+6,31,25);
      block(ROOT, x+3,26,24, x+5,29,25);
    }
    // Three ancient sparks above the anvil, broken across the seam.
    block(GILT,x,40,25, x+2*s,44,26);
    block(GILT,x+7*s,39,25, x+9*s,41,26);
    block(s<0 ? SILT : GILT,x+9*s,41,25, x+11*s,43,26);
  }

  // First Scream. The black mass has broken the top course of the temple.
  // The flare in the throat travels out through the roots, then the bones
  // peel back and expose new growth around the offering.
  private void scream() {
    block(LAPIS, -40,0,8, 40,4,40);
    block(CRUST, -39,4,8, 39,7,39);
    for (int s=-1; s<=1; s+=2) {
      // The chime sockets now hold little more than shards of old ivory.
      block(BELL, s*24,0,-7, s*39,4,8);
      block(LAPIS, s*24,4,-8, s*40,7,8);
      block(ROOT, s*24,7,-6, s*39,10,8);
      block(SCULK, s*24,10,-3, s*37,12,8);
      block(SILT, s*25,7,-7, s*33,10,-6);
      block(IVORY, s*34,7,-8, s*36,13,-6);
      block(IVORY, s*34,12,0, s*38,15,5);
      block(SCULK, s*32,12,2, s*34,16,6);
      block(ROOT, s*26,12,0, s*32,14,8);
      light(pulse(.74F), s*29,12,-1, s*32,14,0);

      // The great ivory spines move independently, each sheathed in a
      // layer of darker calcified sculk from the tip down to the ground.
      int open = heave(5, s<0 ? .19F : .24F);
      block(SCULK, s*17,7,24, s*40,13,39);
      block(ROOT, s*22,13,24, s*39,19,38);
      block(CRUST, s*27,19,25, s*39,24,37);
      block(THORN, s*29,24,25, s*39,27,36);
      block(IVORY, s*28,27,25, s*38,32+open,35);
      block(IVORY, s*(24+open),32+open,25, s*(34+open),36+open,34);
      block(BONE, s*(20+open),36+open,26, s*(30+open),40+open,33);
      block(IVORY, s*(16+open),40+open,27, s*(25+open),42+open,32);
      if (s<0) block(IVORY, s*(13+open),41+open,28, s*(16+open),43+open,31);
      else block(SILT, s*(22+open),42+open,27, s*(26+open),43+open,32);
      block(THORN, s*34,27,35, s*37,31,36);
      block(SILT, s*37,24,24, s*40,26,25);
      block(SCULK, s*28,27,24, s*32,30,25);
      block(ROOT, s*30,30,24, s*34,32,25);
      // A second, smaller root at the back of each fang.
      block(SILT, s*18,13,27, s*22,22,37);
      block(SCULK, s*20,22,30, s*24,25,35);
      block(IVORY, s*20,25,32, s*23,28,35);
      block(IVORY, s*18,28,32, s*22,30,34);
      light(pulse(.96F), s*17,14,28, s*18,19,33);

      // Forward fangs: the ends fold away to leave the altar open.
      int out = heave(4, s<0 ? .33F : .29F);
      block(ROOT, s*17,7,8, s*37,12,24);
      block(CRUST, s*21,12,8, s*34,16,24);
      block(SCULK, s*18,16,9, s*32,19,23);
      block(THORN, s*21,19,11, s*30,21,21);
      block(IVORY, s*21,21,12, s*29,24+out,20);
      block(IVORY, s*(17+out),24+out,12, s*(25+out),26+out,19);
      if (s>0) block(BONE, s*(13+out),26+out,13, s*(20+out),28+out,18);
      else block(SCULK, s*(17+out),26+out,13, s*(20+out),27+out,18);
      block(SILT, s*23,19,9, s*31,22,11);
      block(SCULK, s*28,22,10, s*32,24,12);
      light(pulse(.88F), s*25,19,8, s*30,21,9);
      block(BONE, s*17,12,11, s*21,15,17);
      block(THORN, s*15,14,13, s*17,17,17);
      block(SCULK, s*34,12,14, s*37,19,22);
      block(SILT, s*37,9,16, s*39,18,21);
      block(SILT, s*34,19,16, s*38,21,20);
      light(blend(DEEP, MIST, beat), s*35,21,17, s*38,22,20);
    }
    // One horn of the original bench anvil survives on the left. The
    // smaller pair of fangs has forced its way through the opposite side.
    block(LAPIS, -24,0,-8, -8,4,8);
    block(BELL, -22,4,-6, -10,5,7);
    block("polished_deepslate", -22,5,-4, -11,7,5);
    block("polished_deepslate", -20,7,-3, -13,8,4);
    block("polished_deepslate", -19,8,-2, -14,11,3);
    block("polished_deepslate", -21,11,-3, -12,12,4);
    block("polished_deepslate", -22,12,-4, -11,13,5);
    block("polished_deepslate", -23,13,-5, -9,15,6);
    block(BELL, -23,15,-5, -8,16,6);
    block(SCULK, -24,4,-7, -22,13,7);
    block(SILT, -22,5,-6, -19,10,-4);
    block(ROOT, -24,13,-6, -23,15,6);
    block(SILT, -24,15,-6, -21,16,-5);
    light(pulse(.84F), -21,7,-7, -19,9,-6);
    // The underside of a shrieker. The soul flows up the open gullet.
    block(DARK, -17,7,8, 17,9,39);
    block(SCULK, -17,9,24, 17,12,39);
    block(ROOT, -17,12,27, 17,16,39);
    block(CRUST, -14,16,30, 14,20,38);
    block(SILT, -9,20,31, 9,23,37);
    for (int s=-1; s<=1; s+=2) {
      block(ROOT, s*9,9,10, s*17,14,24);
      block(SCULK, s*9,14,17, s*17,18,24);
      block(SILT, s*5,9,10, s*9,12,24);
      block(SCULK, s*7,12,19, s*9,17,24);
      block(SILT, s*5,12,18, s*7,16,24);
      block(ROOT, s*8,12,24, s*17,20,27);
      block(THORN, s*10,20,24, s*16,23,27);
      block(SILT, s*7,20,27, s*14,25,30);
      block(SCULK, s*8,25,28, s*12,28,31);
      block(SCULK, s*7,28,29, s*11,32,32);
      int tip = 33+heave(s<0 ? 6 : 4,.24F);
      block(SILT, s*5,32,29, s*9,tip,32);
      block(SILT, s*7,tip,29, s*11,tip+2,31);
      light(pulse(.97F), s*6,32,28, s*8,tip,29);
      light(blend(SEA, FIRE, beat), s*9,tip+2,29, s*11,tip+3,31);
      light(pulse(.89F), s*10,20,23, s*15,21,24);
      light(pulse(.76F), s*11,13,9, s*15,14,10);
    }

    // Echoes rise in several tongues. Each length follows the same beat
    // that drives the veins on the distant parts of the pyramid.
    block(SILT, -5,9,8, 5,12,24);
    block(ROOT, -5,12,19, 5,16,27);
    block(SCULK, -7,16,24, 7,21,30);
    block(DARK, -4,21,25, 4,27,30);
    int surge = heave(12,.29F);
    int core = blend(SEA, MIST, active ? grasp : beat);
    light(blend(DEEP,FIRE,beat), -2,13,18, 2,16,19);
    light(pulse(.82F), -3,16,23, 3,18,24);
    light(core, -1,18,23, 2,21,24);
    light(SEA, -3,21,24, 3,25,25);
    light(blend(FIRE,MIST,beat), -2,25,24, 1,28+surge,25);
    block(SILT, -3,27,25, 3,32+surge,30);
    light(core, -1,28+surge,24, 2,32+surge,25);
    light(FIRE, 0,32+surge,25, 3,34+surge,28);
    light(blend(DEEP,FIRE,grasp), 1,34+surge,26, 2,36+surge,28);
  }

  // Fault of Echoes. The rift starts below the table, runs back across
  // the steps and tears diagonally through the purple stone at the rear.
  // Pressure under the splinters lifts them clear of the ground in waves.
  private void rift() {
    block(TILE, -39,0,8, 39,3,40);
    block(SCULK, -40,3,8, 40,6,40);
    block(SCULK, -40,6,24, 40,9,40);
    block(CRUST, -39,6,8, -5,9,24);
    block(ROOT, 6,6,8, 39,9,24);
    block(ROOT, -5,6,8, 6,8,24);
    // Broken ramp below the floating fragments. Follow the edge of the fault up.
    int power = heave(7,.25F);
    int flame = blend(0x8169bb, 0xe9c7ff, beat);
    for (int i=0; i<4; i++) {
      int h=9+i*2, z=8+i*4, d = i%2==0 ? -1 : 1;
      block(SILT, -5,8,z, 6,h,z+4);
      light(blend(flame,FIRE,grasp), d-2,h,z, d+2,h+1,z+4);
      block(TILE, -12,9,z, -5,h+1,z+4);
      block(ROOT, 6,9,z, 14,h+2,z+4);
      block(RIFT, d-2,h+1,z+1, d+2,h+3+power,z+4);
      light(pulse(.73F+.04F*i), d-1,h+2+power,z, d+1,h+3+power,z+1);
    }

    // The two different front corners still carry fragments of the old inscription.
    block(STONE, -40,0,-6, -8,5,8);
    block(HUSK, -39,5,-8, -28,9,8);
    block(RIFT, -28,5,-5, -23,11,8);
    block(FOSSIL, -23,5,-6, -9,8,8);
    block(SCULK, -39,9,-5, -29,12,8);
    block(ROOT, -37,12,-2, -29,14,8);
    block(RIFT, -24,0,-8, -11,4,-6);
    block(SCULK, -22,8,-4, -10,10,8);
    block(SILT, -20,10,-1, -13,13,7);
    block(ROOT, -19,13,3, -15,15,7);
    light(pulse(.77F), -23,9,-3, -22,13,4);
    block(STONE, 24,0,-8, 40,3,8);
    block(HUSK, 24,3,-7, 39,10,8);
    block(SCULK, 24,10,-6, 38,13,8);
    block(ROOT, 26,13,-1, 38,16,8);
    block(RIFT, 33,13,-4, 39,15,-1);
    light(flame, 29,10,-7, 34,12,-6);

    // One standing stele with its top half torn away. The bright purple
    // surfaces, once hidden in the masonry, face the suspended stone.
    block(HUSK, -40,9,24, -24,20,39);
    block(RIFT, -39,20,25, -25,24,39);
    block(SCULK, -39,24,26, -28,27,37);
    block(SILT, -38,27,28, -29,30,36);
    int high = heave(7,.17F);
    block(HUSK, -38,32+high,26, -27,40+high,37);
    block(ROOT, -36,30+high,27, -27,32+high,36);
    block(CRUST, -37,40+high,28, -30,41+high,36);
    light(flame, -38,30+high,27, -36,32+high,31);
    block(SCULK, -24,9,24, -12,18,40);
    block(ROOT, -24,18,27, -12,26,40);
    block(SILT, -22,26,28, -15,29,39);
    block(RIFT, -22,29,29, -16,31,36);
    int loft = heave(9,.24F);
    block(HUSK, -24,33+loft,27, -18,38+loft,34);
    block(RIFT, -18,33+loft,29, -14,36+loft,34);
    light(pulse(.86F), -21,33+loft,26, -18,35+loft,27);

    // A much taller eastern side. Its square upper corner is still intact.
    block(STONE, 20,9,24, 39,16,39);
    block(HUSK, 21,16,25, 37,30,40);
    block(ROOT, 21,30,25, 36,33,40);
    block(SCULK, 23,33,25, 33,36,38);
    block(ROOT, 22,36,26, 28,40,37);
    block(SILT, 30,36,26, 34,38,32);
    block(RIFT, 36,31,25, 38,33,29);
    block("workshop/temple3_pick", 21,23,24, 37,39,25);
    block(TILE, 17,9,25, 20,26,39);
    block(RIFT, 16,26,25, 21,34,38);
    block(ROOT, 18,34,25, 21,42,37);
    block(RIFT, 15,39,30, 18,44,36);

    // Even the sky splits the ruined wall. Only a narrow, crooked
    // filament of soul light bridges the two halves of the inscription.
    int last = 1;
    for (int i=0; i<7; i++) {
      int x = switch (i) {
        case 0 -> 1;
        case 1 -> -2;
        case 2 -> -4;
        case 3 -> -1;
        case 4 -> 2;
        case 5 -> 4;
        default -> 7;
      };
      int y = 9+5*i, gap = 3+heave(3,.19F+i*.04F);
      int intensity = blend(pollen(.6F+i*.055F), MIST, grasp);
      block(i==1 || i==4 ? SCULK : HUSK, -12,y,28, x-gap,y+5,38);
      int right=i<3 ? 17 : i<6 ? 16 : 15;
      block(i%2==0 ? ROOT : STONE, x+gap,y,28, right,y+5,38);
      if (i<2) block(RIFT, x-gap,y,29, x+gap,y+5,37);
      light(intensity, Math.min(x,last)-1,y,26, Math.max(x,last)+1,y+1,27);
      light(intensity, x-1,y+1,26, x+1,y+5,27);
      if (gap>3) {
        light(pulse(.74F+i*.04F), x-gap+1,y,27, x-1,y+1,28);
        light(FIRE, x+1,y+3,27, x+gap-1,y+5,28);
      }
      block(i%2==0 ? SILT : RIFT, x-gap-2,y,27, x-gap,y+5,28);
      block(RIFT, x+gap,y,27, x+gap+2,y+5,28);
      if (i==2 || i==5)
        light(pulse(.72F+.045F*i), x-gap-2,y+1,26, x-gap,y+4,27);
      last = x;
    }
    block(ROOT, -12,44,28, -4,46,38);
    block(RIFT, -11,46,29, -6,48,35);
    // The intact inscription pulls clear of its shattered neighbors.
    block(HUSK, 28,38,29, 33,42,36);
    block(ROOT, 23,42,28, 31,47,37);
    light(flame, 24,42,27, 27,45,28);

    // A succession of untouched stone, ruptured step and loose sherds.
    block(SCULK, -40,9,9, -22,13,24);
    block(HUSK, -37,13,12, -25,19,24);
    block(ROOT, -38,19,12, -28,21,20);
    block(PITH, -38,21,13, -31,23,18);
    block(SILT, -22,9,10, -12,14,24);
    block(RIFT, -22,14,14, -14,17,24);
    block(ROOT, -22,17,18, -17,21,24);
    block(HUSK, 14,9,8, 28,14,24);
    block(TILE, 28,9,11, 39,19,24);
    block(RIFT, 26,19,13, 38,23,24);
    block(HUSK, 18,14,10, 28,19,24);
    block(SCULK, 16,19,14, 26,22,24);
    block(SILT, 14,14,14, 18,18,24);
    int drift = heave(6,.28F);
    block(SCULK, -31,23+drift,14, -26,26+drift,18);
    block(HUSK, -18,23+drift,17, -11,26+drift,23);
    block(RIFT, -17,20+drift,17, -11,23+drift,22);
    light(flame, -14,20+drift,16, -11,22+drift,17);
    block(RIFT, 19,23+drift,14, 24,26+drift,20);
    block(SILT, 11,20+drift,19, 14,24+drift,22);
    block(SCULK, 32,24+drift,14, 38,26+drift,21);
    light(pulse(.89F), 32,24+drift,13, 36,25+drift,14);
  }

}
