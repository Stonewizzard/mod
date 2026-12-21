package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** One textured draw for the formed machine. Dimensions are in pixels, with the operator on -Z.
 * On the north-facing model the operator's right is west, so mirror X and reverse the winding. */
final class WorkshopMesh implements com.example.examplemod.WorkshopGeometry {
  static final Identifier TEXTURE =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/effect/hammered_metal.png");
  private static final int SIDES = 12;
  private static final int FULL = 0xf000f0;
  private final PoseStack.Pose pose;
  private final VertexConsumer vertices;
  private final int light;
  boolean tile;
  float frameHeight = 1;
  int frame;
  boolean flow;
  boolean printedMap;
  boolean litGlass;
  boolean spindleWrap;

  WorkshopMesh(PoseStack.Pose pose, VertexConsumer vertices, int light) {
    this.pose = pose;
    this.vertices = vertices;
    this.light = light;
  }

  private record Point(float x, float y, float z) {
    Point(SilkVertex v) { this(v.x(), v.y(), v.z()); }
    Point add(Point b) { return new Point(x + b.x, y + b.y, z + b.z); }
    Point sub(Point b) { return new Point(x - b.x, y - b.y, z - b.z); }
    Point scale(float k) { return new Point(x * k, y * k, z * k); }
    Point cross(Point b) {
      return new Point(y * b.z - z * b.y, z * b.x - x * b.z, x * b.y - y * b.x);
    }
    float length() { return (float) Math.sqrt(x * x + y * y + z * z); }
    Point unit() { return scale(1F / Math.max(length(), 1e-6F)); }
  }

  @Override
  public void quad(int rgb, float... p) {
    face(light, rgb, new Point(p[0], p[1], p[2]), new Point(p[3], p[4], p[5]),
        new Point(p[6], p[7], p[8]), new Point(p[9], p[10], p[11]));
  }

  @Override
  public void box(int rgb, float x, float y, float z, float X, float Y, float Z) {
    box(light, rgb, x, y, z, X, Y, Z);
  }

  @Override
  public void glow(int rgb, float x, float y, float z, float X, float Y, float Z) {
    box(FULL, rgb, x, y, z, X, Y, Z);
  }

  private void box(int value, int rgb, float x, float y, float z, float X, float Y, float Z) {
    if (x >= X || y >= Y || z >= Z) return;
    prism(value, rgb, new Point(x, y, z), new Point(X-x, 0, 0),
        new Point(0, Y-y, 0), new Point(0, 0, Z-z));
  }

  @Override
  public void flowToFront(int rgb, float x, float y, float z, float X, float Y, float Z) {
    // Start at the rear corner. The top face's V axis now follows -Z along
    // the channel while each vertical face still animates toward the floor.
    if (x >= X || y >= Y || z >= Z) return;
    prism(light, rgb, new Point(x, y, Z), new Point(0, 0, z-Z),
        new Point(0, Y-y, 0), new Point(X-x, 0, 0));
  }

  @Override
  public void beam(int rgb, float x, float y, float z, float X, float Y, float Z, float width) {
    var d = new Point(X-x, Y-y, Z-z);
    if (width <= 0 || d.length() < .001F) return;
    var perp = Math.abs(d.y) > .99F * d.length() ? new Point(0, 0, 1) : new Point(0, 1, 0);
    var side = d.cross(perp).unit().scale(width);
    var normal = d.cross(side).unit().scale(width);
    prism(light, rgb, new Point(x, y, z).sub(side.add(normal).scale(.5F)), d, side, normal);
  }

  // Step each axis independently so diagonals have pixel corners, but
  // keep both physical contacts exactly on the tool and the fingertip.
  @Override public void thread(int rgb, float x, float y, float z, float X, float Y, float Z, float w) {
    if (w <= 0) return;
    // Crossed, evenly lit faces like a cobweb. Overlap the corners of
    // adjacent pixels so the strand stays continuous when seen obliquely.
    float step = w*.8F;
    int nx = (int)Math.ceil(Math.abs(X-x)/step);
    int ny = (int)Math.ceil(Math.abs(Y-y)/step);
    int nz = (int)Math.ceil(Math.abs(Z-z)/step);
    int n = Math.max(nx,Math.max(ny,nz));
    float r = w*.5F;
    var right = new Point(r,0,0);
    var up = new Point(0,r,0);
    var back = new Point(0,0,r);
    for (int i = 0; i <= n; i++) {
      float t = i/(float)Math.max(1,n);
      float a = nx == 0 ? x : x + (X-x)*Math.round(nx*t)/nx;
      float b = ny == 0 ? y : y + (Y-y)*Math.round(ny*t)/ny;
      float c = nz == 0 ? z : z + (Z-z)*Math.round(nz*t)/nz;
      var center = new Point(a,b,c);
      fiber(center,right,up,rgb);
      fiber(center,back,ny >= nx ? up : right,rgb);
    }
  }

  private static final Point SKY = new Point(0,1,0);

  @Override public void sheet(SilkVertex a, SilkVertex b, SilkVertex c, SilkVertex d) {
    // Shade the fold equally from either side, even when it rolls over.
    var normal = new Point(c).sub(new Point(a)).cross(new Point(d).sub(new Point(b))).unit();
    float shade = 1 - .09F*Math.abs(normal.y);
    int tint = 0xff000000 | scale(214,shade)<<16 | scale(236,shade)<<8 | scale(255,shade);
    silkVertex(a, tint);
    silkVertex(d, tint);
    silkVertex(c, tint);
    silkVertex(b, tint);
  }

  private void silkVertex(SilkVertex v, int tint) {
    // A horizontal world normal balances the cutout shader's two opposing
    // lights on both sides of the silk, independent of the machine's facing.
    vertices.addVertex(pose, -v.x(), v.y(), v.z()).setColor(tint).setUv(v.u()/16, v.v()/16)
        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL).setNormal(0, 0, 1);
  }

  private void fiber(Point center, Point u, Point v, int rgb) {
    var a = center.sub(u).sub(v);
    var b = center.add(u).sub(v);
    var c = center.add(u).add(v);
    var d = center.sub(u).add(v);
    int color = 0xff000000 | rgb;
    vertex(a, SKY, FULL, color, .5F, .5F);
    vertex(b, SKY, FULL, color, .5F, .5F);
    vertex(c, SKY, FULL, color, .5F, .5F);
    vertex(d, SKY, FULL, color, .5F, .5F);
    vertex(d, SKY, FULL, color, .5F, .5F);
    vertex(c, SKY, FULL, color, .5F, .5F);
    vertex(b, SKY, FULL, color, .5F, .5F);
    vertex(a, SKY, FULL, color, .5F, .5F);
  }

  @Override public void limb(int rgb, Limb part) {
    prism(light, rgb, new Point(part.x()-part.wx(), part.y()-part.wy(), part.z()),
        new Point(2*part.wx(), 2*part.wy(), 0), new Point(part.dx(), part.dy(), 0),
        new Point(0, 0, part.depth()));
  }

  @Override public void link(int rgb, Link part) {
    var w = new Point(part.wx(),part.wy(),0);
    var v = new Point(part.vx(),part.vy(),part.vz());
    var start = new Point(part.x(),part.y(),part.z()).sub(w).sub(v);
    prism(light, rgb, start, w.scale(2), new Point(part.dx(),part.dy(),part.dz()), v.scale(2));
  }

  private void prism(int value, int rgb, Point a, Point i, Point j, Point k) {
    var b = a.add(i);
    var c = a.add(j);
    var d = a.add(k);
    var e = b.add(j);
    var f = b.add(k);
    var g = c.add(k);
    var h = e.add(k);
    // Horizontal U and downward V keep the courses of bricks level on all four sides.
    face(value, rgb, c, e, b, a);
    face(value, rgb, h, g, d, f);
    face(value, rgb, g, c, a, d);
    face(value, rgb, e, h, f, b);
    face(value, rgb, a, b, f, d);
    face(value, rgb, c, g, h, e);
  }

  @Override
  public void drum(int rgb, float x, float z, float bottom, float top, float radius) {
    cylinder(rgb, x, z, bottom, top, radius, false);
  }

  @Override
  public void wheel(int rgb, float x, float y, float front, float back, float radius) {
    cylinder(rgb, x, y, front, back, radius, true);
  }

  private void cylinder(int rgb, float x, float b, float lo, float hi, float r, boolean wheel) {
    if (r <= 0 || hi <= lo) return;
    var center = wheel ? new Point(x, b, lo) : new Point(x, lo, b);
    var rise = wheel ? new Point(0, 0, hi-lo) : new Point(0, hi-lo, 0);
    var top = center.add(rise);
    var previous = center.add(radial(0, r, wheel));
    for (int i = 0; i < SIDES; i += 2) {
      var next = center.add(radial(i + 1, r, wheel));
      var after = center.add(radial(i + 2, r, wheel));
      face(light, rgb, previous, previous.add(rise), next.add(rise), next);
      face(light, rgb, next, next.add(rise), after.add(rise), after);
      face(light, rgb, center, previous, next, after);
      face(light, rgb, top, after.add(rise), next.add(rise), previous.add(rise));
      previous = after;
    }
  }

  private static Point radial(int i, float r, boolean wheel) {
    double angle = (i % SIDES + .5) * (2 * Math.PI / SIDES);
    float x = (float) Math.cos(angle) * r, y = (float) Math.sin(angle) * r;
    return wheel ? new Point(x, -y, 0) : new Point(x, 0, y);
  }

  private void face(int value, int rgb, Point a, Point b, Point c, Point d) {
    if (rgb < 0) { value = FULL; rgb = -rgb; }
    var u = b.sub(a);
    var v = d.sub(a);
    var normal = u.cross(v).unit();
    // The entity shader still shades full-bright vertices by direction. Light the
    // front of the charged glass like its top, leaving the rim shaded for depth.
    if (litGlass && normal.z < -.99F) normal = new Point(0, 1, 0);
    // Vary the starting texel between plates. Keep roughly one texture sample per model pixel.
    float s = Math.floorMod((int) (a.x * 5 + a.z * 3), 24) / 64F;
    float t = Math.floorMod((int) (a.y * 3 + a.x * 2), 24) / 64F;
    float S = s + Math.clamp(u.length(), 1F, 39F) / 64;
    float T = t + Math.clamp(v.length(), 1F, 39F) / 64;
    float shade = value == FULL ? 1F : .88F + .12F * normal.y - .07F * normal.x - .035F * normal.z;
    int tint = 0xff000000 | scale(rgb >> 16, shade) << 16 | scale(rgb >> 8, shade) << 8 | scale(rgb, shade);
    if (spindleWrap) {
      // Two texels per model pixel. Grow the crop continuously about the center
      // so the strands stay in place as the cocoon expands.
      float halfU = u.length()/16, halfV = v.length()/16;
      vertex(a, normal, value, tint, .5F-halfU, .5F-halfV);
      vertex(d, normal, value, tint, .5F-halfU, .5F+halfV);
      vertex(c, normal, value, tint, .5F+halfU, .5F+halfV);
      vertex(b, normal, value, tint, .5F+halfU, .5F-halfV);
      return;
    }
    if (tile) {
      // One vanilla texel per model pixel, with a new patch after every block.
      float w = u.length(), h = v.length();
      // The drum endcaps are radial wedges. Preserve their actual fourth corner.
      var bend = c.sub(b).sub(v);
      var ux = u.unit();
      var vy = v.unit();
      for (float x = 0; x < w; x += 16) for (float y = 0; y < h; y += 16) {
        float width = Math.min(w-x,16), height = Math.min(h-y,16);
        float u0 = (float)Math.floor((16-width)/2)/16, v0 = (float)Math.floor((16-height)/2)/16;
        // Thin map edges show the blank paper margin. Sampling the middle
        // of the sheet wraps the trail and destination around its sides.
        if (printedMap && w < 1) u0 = 0;
        if (printedMap && h < 1) v0 = 0;
        var start = a.add(ux.scale(x)).add(vy.scale(y));
        var end = start.add(vy.scale(height));
        vertex(start.add(bend.scale(x*y/(w*h))),normal,value,tint,u0,v0);
        vertex(end.add(bend.scale(x*(y+height)/(w*h))),normal,value,tint,u0,v0+height/16);
        vertex(end.add(ux.scale(width)).add(bend.scale((x+width)*(y+height)/(w*h))),normal,value,tint,u0+width/16,v0+height/16);
        vertex(start.add(ux.scale(width)).add(bend.scale((x+width)*y/(w*h))),normal,value,tint,u0+width/16,v0);
      }
      return;
    }
    vertex(a, normal, value, tint, s, t);
    vertex(d, normal, value, tint, s, T);
    vertex(c, normal, value, tint, S, T);
    vertex(b, normal, value, tint, S, t);
  }

  private static int scale(int component, float scale) {
    return Math.min(255, Math.round((component & 255) * scale));
  }

  private void vertex(Point p, Point n, int value, int tint, float u, float v) {
    vertices.addVertex(pose, -p.x, p.y, p.z).setColor(tint).setUv(flow ? .25F + u*.5F : u, (frame + (flow ? .25F + v*.5F : v)) * frameHeight)
        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(value).setNormal(pose, -n.x, n.y, n.z);
  }
}
