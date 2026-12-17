package com.example.examplemod;

import static com.example.examplemod.BellMotion.*;

/** The rooted pale oak, offering stump and Witness Stone stay fixed as the bell swings. */
final class BellGrove {
  private static final String BARK = "pale_oak_log", END = "pale_oak_log_top",
      CUT = "stripped_pale_oak_log", LEAVES = "pale_oak_leaves", MOSS = "pale_moss_block",
      TIP = "pale_hanging_moss_tip", LIGHT = "quartz_block_side", IRON = "netherite_block",
      BRONZE = "workshop/echo_bronze", CORD = "stripped_dark_oak_log", SLATE = "deepslate",
      POLISHED = "polished_deepslate", BASALT = "polished_basalt_side";
  private static final int WHITE = 0xffffff;
  private final WorkshopGeometry m;

  private BellGrove(WorkshopGeometry m) { this.m = m; }

  static void build(WorkshopGeometry m, float t) {
    var grove = new BellGrove(m);
    float light = glowAt(t);
    grove.roots();
    grove.crown();
    float open = smooth((t - .51F) / .52F) * (1 - smooth((t - 4.2F) / .97F));
    grove.blossom(-25, 3, -19, 1.19F, open);
    grove.blossom(-29, 4.8F, -15, .82F, open);
    grove.stump(light);
    grove.witness(t, light);
    BellBough.build(m, t);
    grove.rootTips();
  }

  // Each path starts at x,y,z, followed by the width and endpoint of each segment.
  private static final float[][] ROOTS = {
      {-49,11,4, 10,-51,6,17, 5.6F,-41,2.713F,25},
      {-43,11,6, 11.8F,-29,7.4F,10.8F, 10.1F,-15,5.8F,8.6F, 7.6F,-2,4.1F,9.1F,
          7.3F,12,4,6.5F, 7.35F,23,4.45F,1.6F, 7.8F,31,5.35F,-2.5F, 5,40,4.7F,-8.4F},
      {-40,12.7F,2, 11.2F,-33,6.7F,-7, 8.25F,-25.7F,4.65F,-8, 4.85F,-14,2.54F,-10.4F},
      {-32,4.5F,-7, 3.94F,-29.3F,2.38F,-15.1F, 2.15F,-24,1.16F,-19.5F,
          2.23F,-15.8F,1.49F,-22, 2.1F,-9,1.29F,-23.2F},
      {29,5.1F,-2.7F, 6.2F,25,3.6F,-10.2F, 5.35F,20,3,-13.4F, 4.1F,13,2.16F,-14.8F}
  };
  private static final float[][] LIMBS = {
      {-46,32,4, 7.45F,-38,41,3, 5,-36,51,1, 4.3F,-25,54,2, 2.9F,-22,59,4},
      {-50,46,8, 7.3F,-57,51,4, 6.35F,-59,57,0, 4.5F,-57,65,-5},
      {-49,55,7, 8.5F,-46,68,3, 7.8F,-39,79,1, 5.27F,-42,86,2},
      {-31,66,4, 9.5F,-30,79,7, 7.6F,-18,91,5, 6.5F,-3,99,3},
      {-19,89,5, 5.1F,-28,95,1, 3.72F,-40,97,2},
      {-1,82,0, 6.46F,10,92,-2, 4,18,96,0},
      {12,82,4, 7.22F,22,90,10, 5.11F,36,93,10},
      {37,77,-1, 5.3F,47,84,-6, 3.7F,54,90,-11},
      {46,78,0, 4.6F,52,75,6, 3.5F,59,77,9}
  };
  private static final float[][] STONE_ROOTS = {
      {33,2.43F,-12, 4.1F,42,6,-10, 5.77F,50,7.23F,-9.5F, 4.04F,57,2.5F,-7},
      {48,7.4F,-9.8F, 4.35F,48,15,-10.81F, 3.26F,52,24,-9.01F, 2.42F,53,27,-5.16F},
      {48,12.2F,-11.34F, 2.68F,44,17.44F,-11.1F, 1.39F,44.7F,19.67F,-9.3F},
      {36,4,6, 4.33F,31,3,11, 3.09F,25,2.04F,9}
  };

  /** Conceal the joints with a short overlap along the grain. Leave the two ends flush. */
  private void branch(float[] path, int color, float before, float after) {
    m.material(BARK);
    for (int i = 0; i + 6 < path.length; i += 4) {
      float x = path[i], y = path[i+1], z = path[i+2], w = path[i+3];
      float X = path[i+4], Y = path[i+5], Z = path[i+6];
      float dx = X-x, dy = Y-y, dz = Z-z;
      float scale = w / (float)Math.sqrt(dx*dx + dy*dy + dz*dz);
      float a = i == 0 ? 0 : scale*before;
      float b = i + 7 == path.length ? 0 : scale*after;
      m.beam(color, x-dx*a,y-dy*a,z-dz*a, X+dx*b,Y+dy*b,Z+dz*b, w);
    }
  }

  private void roots() {
    m.material(BARK);
    m.box(WHITE, -52,0,-5, -32,10,12);
    for (float[] root : ROOTS) branch(root, 0xeaeff4, .21F, .14F);
    m.material(MOSS);
    m.box(0xd7e5df, -55,0,-17, -40,5,-3);
    m.box(0xd7e5df, -46,0,-21.5F, -30.8F,3.7F,-7.4F);
    m.box(0xd7e5df, -34,0,-20.8F, -22,2.58F,-10.6F);
    m.box(0xd7e5df, -32,0,-11.7F, -19,3.4F,-0.8F);
    m.box(0xd7e5df, -54,0,7, -35,4.8F,18);
    m.box(0xd7e5df, -36,0,3, -20,4.5F,14);
    m.box(0xd7e5df, -22,0,4, -8,2.6F,11.5F);
    m.box(0xd7e5df, 9.5F,0,-0.7F, 23,2.1F,8);
    m.box(0xd7e5df, 22,0,-8, 34,3.9F,5);
    m.box(0xd7e5df, 19.5F,0,-15.2F, 31,2.45F,-7);
  }

  private void rootTips() {
    m.material(MOSS);
    m.box(0xd7e5df, -57.8F,0,-19.6F, -49,1.82F,-13);
    m.box(0xd7e5df, -61.5F,0,-22.4F, -55.9F,1.03F,-17.2F);
    m.box(0xd7e5df, -43.8F,0,-24.44F, -36.9F,2.13F,-19);
    m.box(0xd7e5df, -37.3F,0,-26.65F, -29,1.44F,-20);
    m.box(0xd7e5df, -31.55F,0,-27.45F, -26.6F,0.93F,-23.1F);
  }

  private void crown() {
    branch(LIMBS[0], WHITE, .23F, .19F);
    m.material(END);
    m.beam(WHITE, -22,59,4, -21.73F,59.55F,4.16F, 2.9F);
    for (int i = 1; i < LIMBS.length; i++) branch(LIMBS[i], WHITE, .23F, .19F);

    // Gaps between the stepped shelves expose the branches and the arch below.
    m.material(LEAVES);
    m.box(WHITE, -37.5F,97,-14.5F, 19.5F,103,16.5F);
    m.box(0xfafefe, -27.5F,103,-6, 5.5F,106,12);
    m.box(0xe0e7ea, -45.5F,95,-12, -20.5F,101,14);
    m.box(0xf1f0ee, -37,95.3F,-18.5F, -7,100.3F,-3.5F);
    m.box(WHITE, -7,94,-17.5F, 25,100,1.5F);
    m.box(0xfafefe, 12,94.4F,-7, 38,98.4F,17);
    m.box(0xe0e7ea, 6,91.35F,1, 40,95.35F,23);
    m.box(0xf1f0ee, -14.5F,94,5.5F, 10.5F,98,22.5F);
    m.box(WHITE, -50,93,-3.5F, -30,98,13.5F);
    m.box(0xfafefe, -60.5F,81,-11, -27.5F,88,17);
    m.box(0xe0e7ea, -61,78,-15, -35,83,3);
    m.box(0xf1f0ee, -55.5F,88,-6, -32.5F,91,14);
    m.box(WHITE, -47,82,-18.5F, -21,87,0.5F);
    m.box(0xfafefe, -39,79,2.5F, -17,84,17.5F);
    m.box(0xe0e7ea, -63.5F,79,4, -44.5F,84,18);
    m.box(0xf1f0ee, -64,61,-14.5F, -40,68,6.5F);
    m.box(WHITE, -63.5F,58,-15, -48.5F,62,-1);
    m.box(0xfafefe, -57.5F,68,-9, -36.5F,72,5);
    m.box(0xe0e7ea, 26,82,-11.5F, 58,89,15.5F);
    m.box(0xf1f0ee, 34.5F,79,-19.5F, 59.5F,85,3.5F);
    m.box(WHITE, 28,88,-13, 52,92,5);
    m.box(0xfafefe, 46,76,-6, 64,83,18);
    m.box(0xe0e7ea, 38.5F,74,4.5F, 59.5F,78,19.5F);
    m.box(0xf1f0ee, 23.5F,79,7, 44.5F,84,21);
    m.box(WHITE, 47,83,-14, 63,87,2);
    m.box(0xfafefe, 20.5F,83,-17, 37.5F,86,-3);
    m.box(0xe0e7ea, -8,91,7, 8,96,17);

    drape(-55,83,10,11,29);
    drape(-33,82,-14,10,18);
    drape(-39,80,9,9,24);
    drape(-23,97,-14,10,20);
    drape(12,97,-12,12,21);
    drape(24,93,13,10,23);
    drape(-59,60,-12,10,38);
    drape(-52,63,-9,11,26);
    drape(-49,62.4F,-4,8,20);
    drape(-58,61,3,10,31);
    drape(26,85,-11,10,23);
    drape(49,81,-15,10,14);
    drape(58,79,10,10,24);
    drape(51.4F,77,15,9,14);
    drape(40.4F,83,14,9,15);
    drape(59,79,-4,8,19);
    drape(45,81.4F,10,11,14);
    drape(-8,96.3F,15,10,19);
  }

  private void drape(float x, float y, float z, float width, float length) {
    for (int i = 0; i < 2; i++) {
      float a = x + .86F*i, b = z + 1.54F*i, top = y - .53F*i;
      float bottom = top - length + 2.05F*i;
      float w = i == 0 ? width/2 : .42F, d = i == 0 ? .45F : width*.36F;
      m.material("pale_hanging_moss");
      while (top > bottom + 16) {
        float next = Math.max(top - 16, bottom + 16);
        m.box(WHITE, a-w,next,b-d, a+w,top,b+d);
        top = next;
      }
      m.material(TIP);
      m.box(WHITE, a-w,bottom,b-d, a+w,top,b+d);
    }
  }

  private void blossom(float x, float y, float z, float s, float open) {
    m.material(MOSS);
    m.beam(WHITE, x,y-.45F*s,z, x,y+3.9F*s,z, 1.24F*s);
    m.beam(WHITE, x,y+1.3F*s,z, x+2.14F*s,y+2.54F*s,z-s, 1.1F*s);
    m.beam(WHITE, x,y+1.9F*s,z, x-2.23F*s,y+2.94F*s,z+.3F*s, s);
    m.material(CUT);
    float center = y + 3.81F*s;
    float fold = .26F + 1.02F*open;
    float radius = .9F + 2.55F*sin(fold), depth = 2.58F*cos(fold);
    for (int i = 0; i < 5; i++) {
      double angle = 2*i*Math.PI/5 + .34;
      float u = sin(angle), v = cos(angle);
      m.beam(i%2 == 0 ? 0xaaa8a4 : 0xd4c5b4,
          x+s*u*.92F, center+s*v*.66F, z+s*v*.15F,
          x+s*u*radius, center+s*(v*radius-.66F*depth), z+s*(v*radius*.44F+depth), 1.83F*s);
    }
    m.material(LIGHT);
    m.glow(blend(0xbb470c, 0xffd55b, open), x-s,center-.97F*s,z-1.18F*s, x+s,center+1.14F*s,z+.51F*s);
  }

  private void stump(float light) {
    m.material(BARK);
    m.drum(WHITE, 0, -10, 0, 4.72F, 16.7F);
    m.material(END);
    m.drum(WHITE, 0, -10, 4.72F, 5.6F, 16.3F);
    m.material(CUT);
    m.drum(0xc8b8a2, 0, -10, 5.6F, 6.1F, 13.95F);
    m.material(CORD);
    m.drum(0x988c7a, 0, -10, 6.1F, 6.54F, 11.18F);
    m.material(MOSS);
    m.box(WHITE, -14.36F,4.92F,-17, -12,6.32F,-10);
    m.material(IRON);
    m.box(WHITE, -11.3F,6.1F,-17, -9.7F,7.7F,-8);
    m.material(BRONZE);
    m.box(WHITE, -11.7F,7.7F,-15, -9.43F,8.2F,-11);
    m.material(LIGHT);
    m.glow(blend(0xff6204, 0xffee81, light), -11,8.2F,-14, -10,8.65F,-12);
    m.material(MOSS);
    m.box(WHITE, 12,4.92F,-17, 14.36F,6.32F,-10);
    m.material(IRON);
    m.box(WHITE, 9.7F,6.1F,-17, 11.3F,7.7F,-8);
    m.material(BRONZE);
    m.box(WHITE, 9.43F,7.7F,-15, 11.7F,8.2F,-11);
    m.material(LIGHT);
    m.glow(blend(0xff6204, 0xffee81, light), 10,8.2F,-14, 11,8.65F,-12);
    m.material(IRON);
    m.box(WHITE, 2,6.54F,-15, 7,8,-10);
    m.material(CORD);
    m.box(WHITE, 3,8,-14.8F, 6,11.7F,-11);
    m.material(BRONZE);
    m.box(WHITE, 3,11.7F,-14.5F, 5.6F,12.6F,-11.5F);
    m.material("workshop/smith3_brass");
    m.box(WHITE, 3,12.6F,-13.05F, 5.6F,13.85F,-11.5F);
    // The front button is set into the bark, below the cut face.
    m.material(IRON);
    m.box(WHITE, -3.4F,1,-26.59F, 3.4F,5,-25);
    m.material(LIGHT);
    m.glow(blend(0xb92808, 0xff750a, light), -1.6F,1.92F,-26.9F, 1.6F,4,-26.57F);
  }

  private static final float[][] EYES = {
      {38.32F,39.76F,3.19F}, {43.64F,36.63F,3.88F}, {44.32F,42.25F,3.21F}
  };
  private static final float[][] CRACK = {
      {40.22F,35,41.53F,38.3F}, {41.42F,32.36F,42.84F,35.68F}, {40.14F,30.3F,41.68F,32.75F},
      {39.39F,28.31F,40.66F,30.72F}, {40.23F,24.36F,41.92F,28.41F}, {41.63F,22.31F,42.84F,24.75F},
      {42.73F,19.2F,43.78F,22.46F}
  };
  private static final float[][] BROW = {
      {40.74F,42.7F,42.42F,44}, {39.41F,44,41.44F,45.14F},
      {37.87F,44.8F,39.76F,45.88F}, {36.71F,45.69F,38.32F,46.77F}
  };

  private void witness(float t, float light) {
    m.material("tuff_bricks");
    m.box(WHITE, 33,0,-9.8F, 57,4.1F,10.4F);
    m.material(POLISHED);
    m.box(WHITE, 34,4.1F,-8.8F, 55.5F,6.66F,9.44F);
    m.material(SLATE);
    m.box(WHITE, 35.41F,6.66F,-8.16F, 53.33F,14.1F,8.3F);
    m.material("polished_tuff");
    m.box(WHITE, 34.23F,14.1F,-8.54F, 53.68F,16.75F,8.72F);
    m.material(SLATE);
    m.box(WHITE, 36.2F,16.75F,-7.68F, 52.11F,19.2F,7.96F);
    m.material(BASALT);
    m.box(0xdadad8, 36.67F,19.2F,-7.52F, 51.68F,48.55F,7.67F);
    m.box(WHITE, 37.13F,48.55F,-7.13F, 51.68F,51.22F,7.15F);
    m.material(POLISHED);
    m.box(WHITE, 37.13F,51.22F,-6.89F, 46.74F,53.24F,6.9F);
    m.material(SLATE);
    m.box(WHITE, 37.13F,53.24F,-4.03F, 41.51F,55.9F,5.73F);
    m.box(WHITE, 38.82F,53.24F,2.87F, 44.05F,56.62F,5.98F);
    m.material(POLISHED);
    m.box(WHITE, 36.66F,19.2F,-7.79F, 38.41F,42.44F,-6.39F);
    m.material(SLATE);
    m.box(WHITE, 49.3F,19.2F,-7.92F, 51.48F,48.55F,-5.78F);
    m.material(POLISHED);
    m.box(WHITE, 36.66F,19.2F,6.39F, 38.41F,42.44F,7.79F);
    m.material(SLATE);
    m.box(WHITE, 49.3F,19.2F,5.78F, 51.48F,48.55F,7.92F);
    m.material(MOSS);
    m.box(WHITE, 40.7F,51.18F,-7.21F, 51.31F,53.41F,-3.8F);
    m.box(WHITE, 46,51.18F,-3.91F, 51.93F,52.81F,2.5F);
    m.material(TIP);
    m.box(WHITE, 47.73F,32.06F,-8.68F, 54.76F,52.88F,-7.73F);
    m.box(WHITE, 51.92F,36.91F,-5.18F, 52.96F,52.79F,3.21F);
    m.material(MOSS);
    m.box(WHITE, 50.8F,47.72F,-7.68F, 53.23F,52.89F,3.07F);

    // The three eyes wake in sequence and the first impact runs down the split.
    float held = .62F * smooth((t - 1.63F) / .66F) * (1 - smooth((t - 3.79F) / .66F));
    for (int i = 0; i < EYES.length; i++) {
      float x = EYES[i][0], y = EYES[i][1], w = EYES[i][2];
      float flare = Math.max(pulse(t, 1.44F + .19F*i, .164F), pulse(t, IMPACT + .098F*i, .201F));
      m.material("polished_blackstone");
      m.box(WHITE, x-.53F,y-.56F,-8.31F, x+w+.44F,y+2.35F,-7.5F);
      m.material(LIGHT);
      int color = blend(0x7b2106, 0xffdc63, Math.max(flare, Math.max(.19F, held)));
      m.glow(color, x,y,-8.53F, x+w,y+1.69F,-8.31F);
    }
    for (int i = 0; i < CRACK.length; i++) {
      float[] p = CRACK[i];
      m.material("polished_blackstone");
      m.box(WHITE, p[0]-.27F,p[1],-7.86F, p[2]+.16F,p[3],-7.52F);
      m.material(LIGHT);
      float heat = Math.max(.11F * light, pulse(t, IMPACT + .084F*i, .145F));
      m.glow(blend(0x592408, 0xffc252, heat), p[0],p[1],-7.99F, p[2],p[3],-7.86F);
    }
    for (int i = 0; i < BROW.length; i++) {
      float[] p = BROW[i];
      float heat = Math.max(pulse(t, IMPACT - .183F - (3-i)*.065F, .125F),
          pulse(t, IMPACT + .159F + (3-i)*.059F, .126F));
      m.glow(blend(0x773007, 0xffd455, heat), p[0],p[1],-8.16F, p[2],p[3],-7.41F);
    }

    for (int i = 0; i < STONE_ROOTS.length; i++)
      branch(STONE_ROOTS[i], i == 2 ? 0xe9e5e2 : WHITE, .23F, .19F);
    m.material(MOSS);
    m.box(WHITE, 29,0,-14, 36.5F,3.51F,-6);
    m.box(WHITE, 53,0,-12, 59,4.2F,-3);
    m.box(WHITE, 41,4.41F,-11.7F, 47,8.05F,-8);
    float open = smooth((t - .6F) / .69F) * (1 - smooth((t - 4.34F) / .71F));
    blossom(32.46F, 3.37F, -12.1F, 1.18F, open);
    blossom(56.24F, 4.16F, -10.4F, .86F, open);
  }
}
