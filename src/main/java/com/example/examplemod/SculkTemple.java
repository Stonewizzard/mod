package com.example.examplemod;

/** Five terraces climb to an open-air altar. The origin is the bottom centre of
 * the offering tray. The stair comes from -Z and the sensor is to the right (+X).
 * All carving, including the raised inlay on the rails, uses the 16px block grid. */
public final class SculkTemple {
  private static final String
      BRICK = "deepslate_bricks", TILE = "deepslate_tiles", STONE = "workshop/nightstone",
      FRET = "workshop/gate_fret", BROKEN = "workshop/split_fret", TREAD = "workshop/temple_tread",
      PLUME = "workshop/palace_plume", CRUST = "workshop/sculk_crust", ROOT = "workshop/sculk_roots",
      SCULK = "sculk", BONE = "bone_block_side", JADE = "dark_prismarine", TEAL = "oxidized_copper",
      DARK = "black_concrete";
  private static final int DEEP = 0x0b4d55, SEA = 0x13a9a0, FIRE = 0x2afaea, MIST = 0xc1fff3;

  private final WorkshopGeometry m;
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
    temple.summit();
  }

  private SculkTemple(WorkshopGeometry m, float time, boolean active, float progress, boolean loaded) {
    this.m = m;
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
    for (int i = 0; i < (tier == 4 ? 2 : 4); i++) {
      int y = b+(tier == 4 ? 8 : 4)*(i+1), z = front+(tier == 4 ? 5 : 4)*i;
      int end = tier == 4 ? (i == 0 ? front+5 : front+16) : z+4;
      int signal = pulse(.05F + (4*tier+i)*.038F);
      // A line of light passes up the faces of the risers only on confirmation.
      block(TREAD, -12, b, z+1, 12, y, end);
      block(TREAD, -12, b, z, 12, y-2, z+1);
      int half = i == 0 ? 2 : i == 2 ? 7 : 4;
      block(TREAD, -12, y-2, z, -half, y, z+1);
      block(TREAD, half, y-2, z, 12, y, z+1);
      if (active) light(signal, -half, y-2, z, half, y, z+1);
      else block(ROOT, -half, y-2, z, half, y, z+1);
      for (int s = -1; s <= 1; s += 2) {
        block(JADE, s*12, b, z, s*16, y-1, end);
        block(s < 0 ? ROOT : TILE, s*12, y-1, z, s*14, y, end);
        light(signal, s*14, y-1, z, s*15, y, end);
        block(SCULK, s*15, y-1, z, s*16, y, end);
      }
    }
    for (int s = -1; s <= 1; s += 2) {
      if (tier == 0) serpent(s);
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
   * centre is exactly one cell wide so the original offering rune stays visible. */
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
    sensor();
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
    block(JADE, 8, 0, -8, 24, 3, 8);
    block(FRET, 9, 3, -7, 23, 6, 7);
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
}
