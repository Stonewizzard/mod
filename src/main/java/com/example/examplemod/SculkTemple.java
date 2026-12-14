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
      case 1 -> temple.belfry();
      case 2 -> temple.grove();
      default -> temple.summit();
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
      // A line of light passes up the faces of the risers only on confirmation.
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

  /** The flanking jaws break the silhouette of the stepped frame. A window each
   * side of the heart lets daylight in under the huge lintel. The opening in the
   * centre is exactly one cell wide so the offering stays visible. */
  private void summit() {
    block(BRICK, -40, 0, 8, 40, 4, 40);
    block(ROOT, -21, 4, 9, 21, 8, 39);
    block(CRUST, -20, 8, 14, 20, 12, 34);
    block(SCULK, -18, 12, 17, 18, 15, 31);
    block(DARK, -12, 15, 26, 12, 32, 31);
    block(ROOT, -10, 15, 31, 10, 32, 34);
    // A fan of ribs catches light below the mouth and feeds the tray from behind.
    for (int s = -1; s <= 1; s += 2) {
      block(TILE, 21*s, 4, 10, 39*s, 11, 39);
      block(s < 0 ? ROOT : FRET, 22*s, 11, 10, 38*s, 15, 38);
      block(STONE, 20*s, 15, 9, 39*s, 18, 39);
      block(SCULK, 23*s, 18, 13, 37*s, 30, 38);
      block(s < 0 ? BROKEN : PLUME, 22*s, 18, 10, 38*s, 30, 13);
      // The fracture spills over one shoulder, interrupting the matching carvings.
      if (s < 0) {
        block(SCULK, -37, 26, 9, -29, 31, 10);
        block(ROOT, -36, 22, 9, -33, 26, 10);
        light(pulse(.76F), -34, 24, 8, -33, 27, 9);
        light(SEA, -33, 27, 8, -30, 28, 9);
      }
      block(CRUST, 20*s, 30, 12, 39*s, 32, 39);
      block(TEAL, 21*s, 18, 15, 23*s, 28, 35);
      block(ROOT, 37*s, 18, 15, 39*s, 28, 35);
      block(JADE, 25*s, 19, 9, 35*s, 21, 10);
      light(pulse(.74F), 26*s, 19, 8, 34*s, 20, 9);
      block(BONE, 38*s, 24, 10, 40*s, 29, 14);
      block(BONE, (s < 0 ? 37 : 36)*s, 27, 9, 39*s, 30, 10);
      // The temple's ribs bend up from the stone.
      block(BONE, 16*s, 8, 11, 19*s, 13, 14);
      block(BONE, 12*s, 11, 10, 16*s, 14, 13);
      block(BONE, 10*s, 12, 10, 12*s, 16, 13);
      block(SCULK, 5*s, 8, 9, 10*s, 12, 14);
      block(ROOT, 3*s, 12, 10, 9*s, 14, 16);
      light(pulse(.96F), 5*s, 13, 9, 9*s, 14, 10);
      light(pulse(1), 2*s, 11, 8, 5*s, 13, 10);
      paw(s);
      horn(s);
      fang(s);
    }
    crown();
    heartbeat();
    votive();
  }

  private void paw(int s) {
    block(STONE, 24*s, 0, -8, 40*s, 3, 8);
    block(SCULK, 25*s, 3, -5, 39*s, 11, 8);
    block(ROOT, 25*s, 11, -2, 39*s, 14, 8);
    block(CRUST, 28*s, 14, 2, 38*s, 16, 8);
    for (int i = 0; i < 3; i++) {
      int x = s*(26+i*5), h = i == 1 ? 10 : 8;
      block(BONE, x, 3, -7, x+s*3, h, -5);
      block(TEAL, x, h, -6, x+s*3, h+2, -5);
    }
  }

  // The ivory ends are not interchangeable. The western horn is fractured
  // and a stream of sculk has crept into the exposed marrow.
  private void horn(int s) {
    block(SCULK, s*22, 32, 25, s*36, 38, 39);
    block(JADE, s*25, 38, 26, s*39, 42, 38);
    block(ROOT, s*29, 42, 27, s*39, 45, 35);
    block(s < 0 ? CRUST : BONE, s*34, 45, 28, s*39, s < 0 ? 46 : 48, 33);
    block(BONE, s*36, 35, 26, s*40, 38, 37);
    block(BONE, s*33, 35, 24, s*37, 38, 25);
    block(TEAL, s*32, 38, 25, s*35, 42, 26);
    light(pulse(.78F), s*29, 39, 25, s*32, 41, 26);
    light(pulse(.8F), s*32, 42, 26, s*36, 44, 27);
    if (s < 0) light(SEA, -37, 46, 28, -34, 47, 32);
  }

  private void fang(int s) {
    block(TILE, s*12, 29, 12, s*20, 32, 36);
    block(CRUST, s*13, 25, 12, s*18, 29, 23);
    block(JADE, s*13, 26, 10, s*19, 30, 12);
    // The jaw extends from the sheath and the lower tip curves in towards the heart.
    int drop = Math.round(3*grasp);
    block(BONE, s*14, 23-drop, 9, s*18, 26, 12);
    block(BONE, s*12, 20-drop, 9, s*16, 23-drop, 12);
    block(BONE, s*11, 19-drop, 9, s*14, 20-drop, 11);
    if (drop > 0) block(BONE, s*(11-drop), 19-drop, 9, s*11, 21-drop, 11);
    light(pulse(.91F), s*13, 27, 9, s*17, 28, 10);
    block(SCULK, s*10, 30, 16, s*12, 32, 25);
    block(BONE, s*10, 26, 16, s*12, 30, 20);
  }

  private void crown() {
    block(SCULK, -22, 32, 27, 22, 39, 40);
    block(STONE, -22, 39, 25, 22, 42, 39);
    block(JADE, -16, 42, 26, 16, 45, 38);
    block(ROOT, -9, 45, 27, 9, 47, 37);
    block(TEAL, -4, 47, 29, 4, 48, 35);
    for (int s = -1; s <= 1; s += 2) {
      // The eye slits open towards the outside corners.
      block(DARK, s*5, 33, 25, s*20, 38, 27);
      block(BONE, s*8, 38, 25, s*21, 39, 27);
      int eye = active ? pulse(.84F) : blend(SEA, FIRE, beat);
      light(eye, s*7, 33, 24, s*14, 35, 25);
      light(eye, s*14, 34, 24, s*18, 37, 25);
      // A blink exposes a sliver of the cold iris. Offering a part holds it open.
      int lift = loaded || active ? 2 : Math.round(2*beat);
      if (lift > 0) light(MIST, s*11, 35, 24, s*13, 35+lift, 25);
      if (lift < 2) block(JADE, s*11, 35+lift, 24, s*13, 37, 25);
      block(SCULK, s*12, 40, 24, s*20, 42, 25);
      block(TEAL, s*8, 42, 25, s*13, 44, 26);
    }
    block(CRUST, -5, 32, 24, 5, 39, 27);
    block(TEAL, -6, 39, 24, 6, 42, 25);
    light(pulse(.86F), -3, 42, 25, 3, 44, 26);
    light(pulse(.87F), -1, 44, 25, 1, 45, 26);
  }

  /** A double beat runs from the veins into the three inner bands. The outline
   * is stable and the illuminated part contracts by a row of pixels on each beat. */
  private void heartbeat() {
    // Hollow-sided jaws, with a small opening between the two upper lobes.
    block(SCULK, -10, 20, 17, 10, 31, 26);
    block(ROOT, -7, 16, 17, 7, 20, 26);
    block(ROOT, -5, 15, 17, 5, 16, 26);
    int stream = pulse(.92F);
    int hot = active ? MIST : loaded ? FIRE : 0x21bab6;
    int rim = blend(DEEP, stream, beat);
    int inner = blend(0x0b847f, hot, beat);
    for (int s = -1; s <= 1; s += 2) {
      light(rim, 2*s, 28, 15, 8*s, 31, 17);
      light(rim, 7*s, 22, 15, 10*s, 28, 17);
      light(inner, 2*s, 26, 14, 7*s, 28, 17);
      light(blend(rim, inner, beat), 5*s, 22, 14, 7*s, 26, 17);
      light(blend(DEEP, SEA, beat), 5*s, 19, 15, 7*s, 22, 17);
      // The beating centre contracts in two steps. An asymmetric highlight marks
      // its upper-left edge and a narrow crack grows down the centre.
      int edge = 3 + Math.round(2*beat);
      light(blend(SEA, MIST, beat), 2*s, 23, 13, edge*s, 26, 14);
    }
    light(inner, -5, 20, 14, 5, 26, 17);
    light(blend(SEA, hot, beat), -3, 18, 14, 3, 20, 17);
    light(rim, -2, 16, 15, 2, 18, 17);
    light(blend(FIRE, MIST, beat), -6, 26, 13, -3, 27, 14);
    block(DARK, -1, 24, 13, 2, 26, 14);
    block(DARK, -2, 22, 13, 0, 24, 14);
    block(DARK, -1, 20, 13, 1, 22, 14);
    light(blend(DEEP, MIST, grasp), -1, 22, 12, 0, 25, 13);
  }

  // A broken votive on the left. Only the intact fork on the right accepts input.
  private void votive() {
    block(TILE, -24, 0, -8, -8, 4, 8);
    block(BROKEN, -23, 4, -7, -9, 10, 8);
    block(SCULK, -24, 10, -7, -10, 12, 8);
    block(ROOT, -23, 12, -3, -14, 14, 8);
    block(ROOT, -19, 14, 1, -11, 16, 7);
    block(SCULK, -23, 14, 0, -20, 16, 6);
    block(BONE, -23, 12, -6, -20, 15, -3);
    light(DEEP, -14, 10, -8, -11, 11, -7);
  }

  private void sensor() {
    block(design == 1 ? LAPIS : design == 2 ? SCULK : JADE, 8, 0, -8, 24, 3, 8);
    block(design == 1 ? BELL : design == 2 ? BLOOM : FRET, 9, 3, -7, 23, 6, 7);
    block(CRUST, 8, 6, -8, 24, 8, 8);
    block(DARK, 12, 8, -4, 20, 9, 4);
    int hue = active ? pulse(.99F) : loaded ? blend(FIRE, MIST, beat) : SEA;
    light(hue, 13, 9, -1, 19, 10, 1);
    light(hue, 15, 9, -3, 17, 10, -1);
    light(hue, 15, 9, 1, 17, 10, 3);
    light(hue, 14, 4, -8, 18, 6, -7);
    for (int s = -1; s <= 1; s += 2) {
      int x = 16+s*5;
      block(ROOT, x-1, 8, -2, x+1, 12, 4);
      block(TEAL, x-1+s, 12, -2, x+1+s, 14, 3);
      light(hue, x-1+s, 14, -2, x+1+s, 15, 2);
      light(MIST, x-1+2*s, 15, -2, x+1+2*s, 16, 1);
    }
  }

  /** The socket is level with the item renderer's 15px datum. The split arch on
   * the face and four cuts in the rim carry the rune even while the tray is empty. */
  private void tray() {
    String trim = design == 1 ? BELL : design == 2 ? THORN : TEAL;
    String plinth = design == 1 ? LAPIS : design == 2 ? ROOT : STONE;
    String seal = design == 1 ? SONG : design == 2 ? BLOOM : PLUME;
    int glow = active ? pulse(1) : blend(SEA, loaded ? MIST : FIRE, beat);
    block(plinth, -8, 0, -8, 8, 2, 8);
    block(seal, -7, 2, -6, 7, 12, 7);
    block(SCULK, -6, 2, -7, 6, 12, -6);
    light(glow, -2, 11, -8, 2, 12, -7);
    light(glow, -1, 5, -8, 1, 10, -7);
    light(SEA, -2, 4, -8, 2, 5, -7);
    block(trim, -8, 12, -8, 8, 13, 8);
    block(plinth, -8, 13, -8, 8, 14, 8);
    for (int s = -1; s <= 1; s += 2) {
      block(trim, s*6, 2, -8, s*8, 12, -6);
      light(glow, s*2, 10, -8, s*4, 11, -7);
      light(glow, s*4, 6, -8, s*5, 10, -7);
      light(SEA, s, 7, -8, s*3, 8, -7);
      light(FIRE, s*2, 5, -8, s*4, 6, -7);
      block(plinth, 5*s, 14, -8, 8*s, 15, 8);
      for (int p = -1; p <= 1; p += 2) {
        int z = p < 0 ? -8 : 5;
        block(plinth, s*2, 14, z, s*5, 15, z+3);
      }
      int z = s < 0 ? -8 : 5;
      block(trim, -2, 14, z, 2, 15, z+3);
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

  // Bell of Silence. Deeply recessed galleries expose the hanging chimes
  // beneath the floors. An activation strikes each rank, then the great bell.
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

  private void belfry() {
    block(LAPIS, -40, 0, 8, 40, 3, 40);
    block(ROOT, -20, 3, 9, 20, 6, 39);
    block(SCULK, -12, 6, 8, 12, 8, 21);
    for (int s = -1; s <= 1; s += 2) {
      // The bell hangs in an open bay, between doubled stone posts.
      block(TILE, s*20, 3, 8, s*40, 8, 40);
      block(BELL, s*21, 8, 10, s*39, 10, 39);
      block(JADE, s*23, 10, 12, s*37, 14, 38);
      block(LAPIS, s*25, 14, 25, s*35, 38, 37);
      block(SONG, s*25, 16, 24, s*35, 32, 25);
      block(s < 0 ? ROOT : SONG, s*25, 16, 37, s*35, 32, 38);
      block(TEAL, s*23, 14, 27, s*25, 34, 35);
      block(BELL, s*35, 14, 26, s*37, 34, 36);
      block(JADE, s*21, 34, 26, s*25, 38, 36);
      block(JADE, s*35, 34, 26, s*39, 38, 36);
      block(BELL, s*25, 34, 24, s*35, 38, 25);
      // Sculk has climbed the trestles and clamped the lower tuning forks.
      block(CRUST, s*24, 14, 11, s*36, 17, 22);
      block(s < 0 ? ROOT : SONG, s*26, 17, 12, s*34, 28, 18);
      block(SCULK, s*26, 25, 18, s*34, 28, 24);
      block(BELL, s*25, 28, 11, s*35, 30, 20);
      for (int i = -1; i <= 1; i += 2) {
        int x = 30*s+5*i;
        block(BELL, x-1, 17, 13, x+1, 27, 18);
      }
      block(TEAL, s*28, 30, 13, s*32, 32, 17);
      light(blend(BRONZE, EMBER, strike(.77F)), s*29, 23, 11, s*31, 28, 12);
      block(BELL, s*27, 19, 11, s*33, 21, 12);
      // A short run of votive tiles leads the eye to the bronze lip.
      block(LAPIS, s*24, 0, -7, s*39, 5, 8);
      block(SONG, s*25, 5, -6, s*38, 10, 8);
      block(TEAL, s*24, 10, -7, s*39, 12, 8);
      block(BELL, s*26, 12, -4, s*37, 14, 7);
      block(ROOT, s*29, 14, -2, s*34, 16, 5);
      block(BELL, s*14, 6, 10, s*18, 8, 38);
      block(SONG, s*5, 8, 10, s*11, 10, 20);
      light(pulse(.83F), s*6, 8, 9, s*10, 9, 10);
    }
    // Long gabled crossbeam with an upturn at each end.
    block(BELL, -39, 38, 25, 39, 40, 38);
    block(LAPIS, -35, 40, 24, 35, 43, 39);
    block(SCULK, -18, 43, 25, 18, 45, 38);
    block(TEAL, -12, 45, 26, 12, 46, 37);
    block(BELL, -4, 46, 28, 4, 48, 35);
    for (int s = -1; s <= 1; s += 2) {
      block(JADE, s*35, 40, 24, s*40, 45, 39);
      block(BELL, s*31, 43, 25, s*35, 45, 38);
      block(TEAL, s*36, 45, 26, s*40, 47, 37);
      block(TEAL, s*20, 38, 24, s*29, 40, 25);
      light(pulse(.87F), s*5, 38, 24, s*18, 39, 25);
    }
    // The broken counterpart of the right-hand fork has fallen on the left plinth.
    block(TILE, -24, 0, -8, -8, 4, 8);
    block(SONG, -23, 4, -7, -9, 9, 8);
    block(BELL, -24, 9, -8, -8, 11, 8);
    block(ROOT, -21, 11, -6, -9, 13, 6);
    block(SCULK, -17, 13, -5, -11, 15, 4);
    block(TEAL, -23, 11, -6, -21, 14, 4);
    greatBell();
  }

  private void greatBell() {
    // The bell swings away from its clapper. Stepped offsets get larger
    // towards the lip, leaving the suspension attached to the crossbeam.
    int swing = active ? Math.round((float)Math.sin((progress-.25F)*8*Math.PI)
        * Math.min(1, Math.min(progress*10, (1-progress)*9)) * 3) : 0;
    int clapper = active ? -swing*3 : Math.round((float)Math.sin(time*.085F)*2);
    int hinge = swing/2;
    float ring = strike(1);
    int note = blend(0xf2b664, 0xfff3c5, active ? ring : beat*.41F);
    block(TEAL, -4, 35, 27, 4, 38, 36);
    block(JADE, hinge-6, 33, 26, hinge+6, 35, 37);
    block(CAST, hinge-8, 32, 25, hinge+8, 33, 38);
    block(CAST, hinge-9, 29, 21, hinge+9, 32, 39);
    block(TEAL, hinge-10, 28, 20, hinge+10, 29, 40);
    block(CAST, swing-11, 22, 19, swing+11, 28, 40);
    block(SCULK, swing-13, 20, 18, swing+13, 22, 40);
    block(BELL, swing-15, 17, 16, swing+15, 20, 40);
    block(DARK, swing-13, 16, 18, swing+13, 17, 39);
    light(note, swing-14, 17, 15, swing+14, 18, 16);
    for (int s = -1; s <= 1; s += 2) {
      block(JADE, swing+6*s, 24, 18, swing+11*s, 28, 19);
      block(JADE, swing+9*s, 22, 18, swing+11*s, 24, 19);
      block(TEAL, swing+13*s, 20, 20, swing+15*s, 22, 36);
      light(pulse(.95F), swing+3*s, 20, 17, swing+11*s, 21, 18);
      light(note, swing+2*s, 23, 18, swing+4*s, 25, 19);
      light(note, swing+4*s, 25, 18, swing+6*s, 27, 19);
    }
    light(note, swing-2, 21, 17, swing+2, 23, 18);
    light(note, swing-1, 23, 18, swing+1, 28, 19);
    light(note, hinge-2, 29, 20, hinge+2, 30, 21);
    // The clapper's exposed tongue glows on each strike.
    block(TILE, clapper-1, 14, 24, clapper+1, 16, 28);
    block(TEAL, clapper-3, 11, 23, clapper+3, 14, 29);
    light(note, clapper-2, 10, 24, clapper+2, 11, 28);
  }

  // Hungry Bloom. The original courses of stone have been heaved apart by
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

  private void grove() {
    // Northern runner. The ruined fork and one broken seed pod are all that
    // remain of the left half of the original pair.
    block(CRUST, -24, 0, -8, -8, 6, 8);
    block(PITH, -24, 6, -6, -9, 9, 8);
    block(SCULK, -21, 9, -5, -11, 12, 8);
    block(BLOOM, -22, 12, -6, -10, 14, 6);
    block(ROOT, -19, 14, -3, -12, 16, 7);
    block(THORN, -23, 9, -5, -21, 12, 1);
    light(pollen(.8F), -15, 10, -6, -12, 11, -5);
    block(SCULK, -40, 0, 8, 40, 4, 40);
    block(ROOT, -20, 4, 8, 20, 9, 40);
    block(PITH, -13, 9, 10, 13, 13, 38);
    block(SCULK, -10, 13, 12, 10, 17, 36);
    block(PITH, -6, 17, 15, 6, 21, 35);
    block(CRUST, -8, 21, 13, 8, 25, 38);
    block(ROOT, -11, 25, 13, 11, 28, 39);
    block(BLOOM, -9, 28, 11, 9, 30, 39);
    block(PITH, -6, 30, 14, 6, 32, 38);
    block(BLOOM, -6, 24, 11, 6, 28, 13);
    block(BLOOM, -3, 21, 12, 3, 24, 13);
    light(pollen(.86F), -2, 23, 11, 2, 24, 12);
    // At rest the petals form the shell of a single bud. A loaded offering
    // parts it slightly. On activation the flower opens and exposes the pistil.
    float open = active ? Math.max(0, Math.min(1, Math.min(progress*3, (1-progress)*4)))
        : loaded ? .29F+.13F*beat : .08F*beat;
    int spread = Math.round(open*7);
    for (int s = -1; s <= 1; s += 2) {
      rhizome(s);
      leaf(s, spread);
    }
    pistil(Math.round(open*8));
  }

  private void rhizome(int s) {
    block(ROOT, s*24, 0, -7, s*40, 5, 8);
    block(SCULK, s*24, 5, -3, s*38, 9, 8);
    block(PITH, s*29, 9, 1, s*37, 13, 8);
    block(THORN, s*26, 5, -6, s*31, 9, -3);
    block(BONE, s*27, 9, -5, s*30, 12, -1);
    block(BONE, s*28, 12, -4, s*30, 14, -2);
    block(CRUST, s*20, 4, 8, s*39, 9, 39);
    block(PITH, s*13, 9, 13, s*39, 15, 34);
    block(SCULK, s*17, 15, 15, s*37, 19, 38);
    block(ROOT, s*21, 19, 19, s*35, 24, 35);
    block(PITH, s*24, 24, 22, s*34, 29, 35);
    block(SCULK, s*26, 29, 24, s*37, 34, 38);
    block(THORN, s*32, 34, 25, s*38, 39, 37);
    block(BONE, s*35, 39, 27, s*39, s < 0 ? 40 : 43, 34);
    if (s > 0) block(BONE, 37, 43, 28, 39, 46, 32);
    else light(pulse(.81F), -38, 40, 28, -36, 41, 32);
    if (s < 0) {
      block(PITH, -24, 19, 16, -21, 23, 19);
      block(SCULK, -27, 23, 18, -22, 26, 19);
    } else {
      block(THORN, s*21, 19, 15, s*24, 27, 19);
      block(BONE, s*20, 27, 16, s*23, 31, 19);
      block(BONE, s*19, 31, 17, s*21, 32, 19);
    }
    // Shelf of smaller buds growing from the hollow of the big thorn.
    block(SCULK, s*28, 13, 9, s*35, 19, 13);
    block(PITH, s*30, 19, 11, s*35, 23, 17);
    block(BLOOM, s*26, 23, 9, s*39, 26, 18);
    block(BLOOM, s*29, 26, 11, s*36, 28, 17);
    light(pollen(.73F), s*31, 28, 12, s*34, 29, 16);
    if (s < 0) {
      block(THORN, -35, 15, 11, -39, 17, 15);
      block(BLOOM, -35, 17, 10, -40, 19, 14);
      light(pollen(.68F), -35, 17, 9, -38, 18, 10);
    }
    light(pulse(.7F), s*30, 17, 8, s*35, 19, 9);
    light(SEA, s*33, 14, 8, s*35, 17, 9);
  }

  private void leaf(int s, int spread) {
    // Fine roots behind the offering. Their hooks rise in response to the tray.
    block(ROOT, s*8, 9, 9, s*18, 13, 10);
    block(PITH, s*10, 13, 10, s*13, 18, 13);
    block(BLOOM, s*11, 18, 10, s*15, 20, 15);
    block(THORN, s*13, 13, 10, s*16, 18, 13);
    int h = Math.round(4*grasp);
    block(THORN, s*9, 13, 8, s*12, 16+h, 10);
    block(BONE, s*8, 16+h, 8, s*10, 18+h, 10);
    light(pulse(.97F), s*5, 10, 9, s*8, 12, 10);
    light(pulse(.99F), s*2, 11, 8, s*5, 13, 10);
    // Outermost leaves and a draping lower petal.
    block(PITH, s*8, 22, 19, s*15, 25, 35);
    block(BLOOM, s*11, 25, 17, s*18, 28, 34);
    block(BLOOM, s*12, 28, 19, s*22, 31, 36);
    block(BLOOM, s*7, 31, 21, s*18, 32, 37);
    block(BLOOM, s*14, 32, 24, s*22, 36, 33);
    block(BLOOM, s*19, 36, 25, s*24, 39, 32);
    light(pollen(.9F), s*20, 38, 24, s*23, 39, 25);
    block(BLOOM, s*10, 32, 24, s*14, 35, 25);
    block(BLOOM, s*19, 36, 32, s*23, 40, 36);
    block(BLOOM, s*18, 31, 22, s*24, 32, 34);
    block(PITH, s*22, 32, 24, s*26, 35, 33);
    light(pollen(.83F), s*13, 27, 16, s*17, 28, 17);
    // The calyx bends at two joints. A strip of light marks the leading edge.
    int elbow = spread/2;
    block(PITH, s*5, 32, 25, s*14, 36, 38);
    block(BLOOM, s*(4+elbow), 36, 25, s*(14+elbow), 41, 38);
    block(BLOOM, s*(3+spread), 41, 26, s*(12+spread), 45, 37);
    block(BLOOM, s*(2+spread), 45, 28, s*(8+spread), 48, 35);
    light(pollen(.92F), s*(4+elbow), 36, 24, s*(6+elbow), 41, 25);
    light(pollen(.94F), s*(3+spread), 41, 25, s*(5+spread), 45, 26);
    light(pollen(.95F), s*(2+spread), 45, 27, s*(4+spread), 47, 28);
    block(THORN, s*(14+elbow), 36, 28, s*(16+elbow), 40, 36);
    block(THORN, s*(12+spread), 41, 28, s*(14+spread), 44, 36);
  }

  private void pistil(int rise) {
    int y = 33+rise;
    int sap = blend(SEA, MIST, active ? grasp : beat);
    block(PITH, -2, 32, 28, 2, y, 36);
    light(sap, -1, 32, 27, 1, y, 28);
    light(pulse(1), -3, y, 27, 3, y+2, 36);
    light(sap, -2, y+2, 26, 2, y+5, 35);
    light(FIRE, -1, y+1, 25, 1, y+4, 26);
    light(MIST, -1, y+5, 29, 1, y+6, 33);
  }
}
