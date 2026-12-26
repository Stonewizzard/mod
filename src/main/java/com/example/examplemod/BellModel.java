package com.example.examplemod;

import static com.example.examplemod.BellMotion.*;

/**
 * Square village-bell profile with a separate tongue. The casting is authored
 * in its swing plane (depth, height, left). Positive depth points away from the player.
 */
public final class BellModel {
  private static final String OAK = "pale_oak_log", IRON = "netherite_block",
      BAND = "workshop/echo_bronze", BRASS = "workshop/smith3_brass", DARK = "workshop/reveal3_onyx",
      AMBER = "quartz_block_side", WOOD = "stripped_dark_oak_log";
  private static final int WHITE = 0xffffff, DUSK = 0xd2ccc1;
  static final float SHOULDER = 4.6F, STRIKE_Y = 30.2F;
  static final float LIP = 31, WEIGHT_TOP = 26.1F, WEIGHT_RADIUS = 4;
  // At maximum deflection only the iron shoulder reaches the inner cheek.
  private static final double LIMIT_RAD = Math.toRadians(LIMIT);
  static final float THROAT = (SUSPENSION - STRIKE_Y) * sin(LIMIT_RAD) + SHOULDER * cos(LIMIT_RAD);

  private record Band(float top, float outer, float inner, String material, int color) {}
  private static final Band[] PROFILE = {
      new Band(31.88F, 22, THROAT, BAND, 0xffffcd),
      new Band(32.87F, 22.65F, THROAT, IRON, 0xfff6da),
      new Band(36.82F, 23, THROAT, DARK, WHITE),
      new Band(37.69F, 23, THROAT, BRASS, 0xffca83),
      new Band(38.8F, 21.5F, THROAT, IRON, 0xffdfcc),
      new Band(39.9F, 19.1F, 16.75F, OAK, DUSK),
      new Band(41.39F, 19.1F, 15.85F, OAK, DUSK),
      new Band(43.29F, 16.7F, 14.4F, OAK, 0xcabcae),
      new Band(45.7F, 14.58F, 13.02F, OAK, DUSK),
      new Band(49, 14.58F, 12.05F, OAK, DUSK),
      new Band(55, 14.58F, 10.51F, OAK, 0xe1dfdb),
      new Band(60.4F, 14.58F, 9.33F, OAK, 0xf1ede8),
      new Band(61.9F, 15.25F, 8.04F, IRON, WHITE),
      new Band(62.77F, 15.25F, 7.01F, BRASS, 0xffbb73),
      new Band(64.15F, 12.45F, 5.52F, OAK, WHITE),
      new Band(65.24F, 12.45F, 0, OAK, DUSK),
      new Band(66.6F, 9.52F, 0, OAK, 0xe4d9c3),
      new Band(67.85F, 7.3F, 0, IRON, WHITE),
      new Band(69, 5.92F, 0, BAND, 0xffdbb1)
  };

  private final WorkshopGeometry mesh;
  private final boolean bounds;
  private final float depth, height, pivot, sin, cos;

  private BellModel(WorkshopGeometry mesh, boolean bounds, float depth, float height, float pivot, float angle) {
    this.mesh = mesh;
    this.bounds = bounds;
    this.depth = depth;
    this.height = height;
    this.pivot = pivot;
    sin = sin(Math.toRadians(angle));
    cos = cos(Math.toRadians(angle));
  }

  static void bounds(WorkshopGeometry mesh, BellMotion pose) {
    BellGrove.build(mesh, pose.time());
    new BellModel(mesh, true, 0, 0, 0, 0).axle();
    moving(pose, mesh, mesh, true);
  }

  public static void build(BellMotion pose, WorkshopGeometry grove, WorkshopGeometry pivot,
      WorkshopGeometry casting, WorkshopGeometry tongue, boolean propped) {
    BellGrove.build(grove, pose.time());
    BellRune.draw(grove, pose.time() - IMPACT, propped);
    new BellModel(pivot, false, 0, 0, 0, 0).axle();
    moving(pose, casting, tongue, false);
  }

  private static void moving(BellMotion pose, WorkshopGeometry casting, WorkshopGeometry tongue,
      boolean bounds) {
    new BellModel(casting, bounds, 0, AXLE, AXLE, pose.angle()).shell(pose);
    float drop = AXLE - SUSPENSION;
    double angle = Math.toRadians(pose.angle());
    new BellModel(tongue, bounds, -drop * sin(angle), AXLE - drop * cos(angle),
        SUSPENSION, pose.angle() + pose.relative()).weight(pose.ember());
  }

  // Transform the actual rotated edges into a conservative, cell-clipped picking shape.
  private void bound(float x, float y, float z, float X, float Y, float Z) {
    float d = (x + X) / 2, h = (y + Y) / 2 - pivot;
    float centerD = depth + d*cos + h*sin;
    float centerH = height + h*cos - d*sin;
    float rd = (Math.abs((X-x)*cos) + Math.abs((Y-y)*sin)) / 2;
    float rh = (Math.abs((Y-y)*cos) + Math.abs((X-x)*sin)) / 2;
    mesh.box(WHITE, -Z, centerH-rh, centerD-rd, -z, centerH+rh, centerD+rd);
  }

  private void box(String material, float x, float y, float z, float X, float Y, float Z) {
    box(material, WHITE, x, y, z, X, Y, Z);
  }

  private void box(String material, int color, float x, float y, float z, float X, float Y, float Z) {
    if (x > X) { float tmp = x; x = X; X = tmp; }
    if (z > Z) { float tmp = z; z = Z; Z = tmp; }
    if (bounds) bound(x, y, z, X, Y, Z);
    else {
      mesh.material(material);
      mesh.box(color, x, y, z, X, Y, Z);
    }
  }

  private void wheel(String material, float y, float start, float end, float radius) {
    if (bounds) bound(-radius, y-radius, start, radius, y+radius, end);
    else {
      mesh.material(material);
      mesh.wheel(WHITE, 0, y, start, end, radius);
    }
  }

  private void axle() {
    box(OAK, -5.5F,76.41F,-6.3F, 5.5F,80,6.3F);
    box(IRON, -5.5F,75.55F,-6.6F, 5.5F,76.41F,6.6F);
    for (int s = -1; s <= 1; s += 2) {
      box(IRON, -2.81F,71.43F,s*3.45F, 2.81F,75.55F,s*6.3F);
      wheel(IRON, AXLE, s*5.6F-2, s*5.6F+2, 2.16F);
    }
    wheel(BAND, AXLE, -8.5F,8.5F,1.95F);
    wheel(DARK, AXLE, -9,-8.5F,1.62F);
    wheel(BRASS, AXLE, -9.6F,-9,1.33F);
    wheel(IRON, AXLE, -10.6F,-8.76F,3.86F);
    wheel(BAND, AXLE, -11.57F,-10.6F,2.97F);
    wheel("resin_block", AXLE, -12,-11.57F,1.66F);
  }

  private void weight(float h) {
    box(IRON, -1.35F,35,-1.35F, 1.35F,62.8F,1.35F);
    wheel(IRON, SUSPENSION, -2.47F,2.47F,1.67F);
    box(WOOD, -3.22F,33.8F,-3.22F, 3.22F,36.2F,3.22F);
    box(IRON, -SHOULDER,STRIKE_Y,-4.25F, SHOULDER,34.72F,4.25F);
    box(BAND, -blend(0x713614,0xffc146,h), -3.51F,29,-3.45F, 3.51F,STRIKE_Y,3.45F);
    // Leave the outer iron lip below the rim, even at full deflection.
    box(WOOD, -2.15F,WEIGHT_TOP,-2.15F, 2.15F,29,2.15F);
    box(IRON, -WEIGHT_RADIUS,22,-WEIGHT_RADIUS, WEIGHT_RADIUS,WEIGHT_TOP,WEIGHT_RADIUS);
    box(BAND, 0xffdab2, -4.39F,23,-4.39F, 4.39F,24.91F,4.39F);
    box("resin_block", -blend(0xcc530d,0xffec86,h), -2.5F,19.96F,-2.5F, 2.5F,22,2.5F);
    box(AMBER, -blend(0xffa01e,0xffeeaa,h), -1.25F,19.88F,-1.25F, 1.25F,19.96F,1.25F);
    for (int s = -1; s <= 1; s += 2) {
      box(DARK, s*4.32F,22.8F,-1.16F, s*4.53F,25.14F,1.16F);
      box(AMBER, -blend(0x9c4608,0xffdb56,h), s*4.53F,23.07F,-.85F, s*4.55F,24.77F,.85F);
    }
  }

  private void shell(BellMotion pose) {
    float bottom = LIP;
    for (var band : PROFILE) {
      float r = band.outer, in = band.inner, top = band.top;
      if (in == 0) box(band.material, band.color, -r,bottom,-r, r,top,r);
      else if (!bounds) {
        mesh.material(band.material);
        mesh.squareRing(band.color, bottom, top, r, in);
      } else {
        bound(-r,bottom,-r, -in,top,r);
        bound(in,bottom,-r, r,top,r);
        bound(-in,bottom,-r, in,top,-in);
        bound(-in,bottom,in, in,top,r);
      }
      bottom = top;
    }
    box(IRON, -3.28F,69,-2.85F, 3.28F,74.35F,2.85F);
    float h = pose.heart(), hit = pose.strike();
    for (int s = -1; s <= 1; s += 2) {
      // A single 16-pixel heartwood panel on each broad face.
      box(OAK, s*13.1F,43.29F,-8.95F, s*14.84F,49,8.95F);
      box(OAK, s*12.25F,49,-8.95F, s*14.84F,60.4F,8.95F);
      box("creaking_heart_awake", -blend(0xb5977a, WHITE, smooth(h*1.16F)),
          s*14.84F,43.82F,-8, s*14.98F,59.82F,8);
      box(IRON, s*11.28F,59.82F,-8, s*15.1F,60.77F,8);
      box(OAK, s*13.93F,43.02F,-8, s*15.61F,43.82F,8);
      for (int k = -1; k <= 1; k += 2) {
        box(OAK, DUSK, s*14.18F,43.5F,k*8, s*15.13F,59.98F,k*8.96F);
        box("dark_oak_log", s*11,45,k*8.96F, s*14.34F,59.26F,k*9.62F);
        box("dark_oak_log", s*14.33F,43.65F,k*9.54F, s*14.8F,60.2F,k*10.45F);
        rail(s, k, 43.29F,60.4F,14.58F);
        rail(s, k, 41.39F,43.29F,16.7F);
        rail(s, k, 38.8F,41.39F,19.1F);
      }
      box(BRASS, 0xffbc71, -23.16F,33.95F,s*2.175F, -22.83F,35.94F,s*3.825F);
      for (int z = 8; z <= 13; z+=5) {
        box(BAND, -23.16F,33.95F,s*(z-1), -22.83F,35.94F,s*(z+1));
        if (hit > .1F) box(AMBER, -blend(0x9c3604,0xffbf35,hit),
            -23.205F,34,s*(z-1), -23.16F,35.9F,s*(z+1));
      }
    }
    if (!bounds) inlay(h, hit);
  }

  private void rail(int s, int k, float y, float top, float width) {
    box(IRON, s*1.5F,y,k*width, s*3.65F,top,k*(width+.38F));
    box(BAND, s*2.09F,y,k*(width+.37F), s*3.05F,top,k*(width+.52F));
  }

  private void inlay(float h, float hit) {
    resin(42.5F,43.29F,7, "...ro....o.....",h);
    resin(41.39F,42.5F,7, "...or....oor...",h);
    resin(40.65F,41.39F,6, "..ro......r....",h);
    resin(39.9F,40.65F,6, ".r+o......oo...",h);
    resin(38.8F,39.9F,5, "..o........or..",h);
    if (hit <= .001F) return;
    flash(42,43.29F,-.86F,.86F,7,hit);
    flash(41.39F,42,-1.46F,.12F,7,hit);
    flash(39.9F,41.39F,-1.46F,.12F,6,hit);
    flash(38.8F,39.9F,-.22F,1.3F,5,hit);
    flash(37.69F,38.8F,-.22F,1.3F,4,hit);
    flash(36.82F,37.69F,-1,.66F,3,hit);
    flash(33.08F,36.82F,-1,.66F,2,hit);
    flash(31.88F,32.87F,-.2F,1.25F,1,hit);
  }

  private void resin(float y, float top, int tier, String row, float h) {
    for (int i = 0; i < row.length(); i++) {
      int color = switch (row.charAt(i)) {
        case 'r' -> blend(0x461c0b,0xbf580d,h);
        case 'o' -> blend(0x932e06,0xffa02c,h);
        case '+' -> blend(0xad5709,0xffd54a,h);
        default -> 0;
      };
      if (color != 0) stroke(y,top,i-7,i-6,tier,color,.095F);
    }
  }

  private void flash(float y, float top, float z, float end, int tier, float hit) {
    if (y > 43.85F-hit*13) stroke(y,top,z,end,tier,blend(0xff6204,0xffee81,hit),.171F);
  }

  private void stroke(float y, float top, float z, float end, int tier, int color, float offset) {
    var band = PROFILE[tier];
    float depth = -band.outer - offset;
    box(AMBER,-color,depth,y,z, -band.outer+.3F,top,end);
    if (band.top == top && PROFILE[tier+1].outer < band.outer)
      box(AMBER,-color,depth,top,z, -PROFILE[tier+1].outer+.04F,top+.042F,end);
  }
}
