package com.example.examplemod;

import com.example.examplemod.SpindleWeave.Point;
import com.example.examplemod.WorkshopGeometry.SilkVertex;
import static com.example.examplemod.SpindlePose.ease;

/** Rebuild the web from the work already done by the two pincers, even
 * for a player who walks into view halfway through a repair. */
final class SpindleWeb {
  private static final int SILK = 0xdfe8f1, SHADE = 0xb5c6d4, FRESH = 0xffffff;

  private static void line(WorkshopGeometry m, Point a, Point b, float width, int color) {
    if (width < .025F || Math.abs(a.x()-b.x())+Math.abs(a.y()-b.y())+Math.abs(a.z()-b.z()) < .01F) return;
    m.thread(color, a.x(),a.y(),a.z(), b.x(),b.y(),b.z(), width);
  }

  // A little tuft of the same silk, pinched between the ivory fingers.
  private static void knot(WorkshopGeometry m, Point a, float size) {
    if (size < .01F) return;
    float x = a.x(), y = a.y(), z = a.z();
    m.glow(SILK,x-.65F*size,y-.49F*size,z-.6F*size,x+.65F*size,y+.49F*size,z+.6F*size);
    m.glow(FRESH,x-.36F*size,y-.8F*size,z-.68F*size,x+.36F*size,y+.8F*size,z+.42F*size);
  }

  static void spin(WorkshopGeometry m, SpindlePose p) {
    float tick = p.tick();
    if (tick <= 16) return;
    var hands = SpindleWeave.at(p);
    if (tick < 115) cloth(m,p,hands);
    if (tick > SpindleWeave.LAST && tick < 147) bind(m,p);
  }

  // Each outward pull uncovers more of its half of the same cobweb.
  // Stop at the high point of each stroke. Returning to pass the end to
  // the other hand must not undo the work.
  private static float drawn(float laid, int side) {
    float step = SpindleWeave.STEPS;
    float start = side < 0 ? step : 0;
    return 4*reach(laid-start) + 2*reach(laid-start-2*step) + 2*reach(laid-start-4*step);
  }

  private static float reach(float stitches) {
    return Math.clamp(stitches/2,0,1);
  }

  private static void cloth(WorkshopGeometry m, SpindlePose p, SpindleWeave hands) {
    float t = p.tick();
    Point handle = new Point(0,p.toolY(),p.toolZ()-.6F);
    if (t < SpindleWeave.FIRST) {
      Point mouth = new Point(0,p.headY(),p.toolZ());
      line(m,handle,mouth.to(SpindleWeave.stitch(0),ease(t,16,SpindleWeave.FIRST)),.62F,FRESH);
      return;
    }
    if (hands.knot() != null) {
      line(m,handle,hands.knot(),.62F,FRESH);
      knot(m,hands.knot(),1);
    }

    // A single cutout passes behind the tool. Keep the opaque cross in the
    // middle off the front of the item until the spider actually wraps it.
    float fold = ease(t,79,96), tuck = ease(t,96,115);
    float height = ease(t,19,27);
    var inner = strip(p,0,height,fold,tuck,0);
    for (int side = -1; side <= 1; side += 2) {
      float width = drawn(hands.laid(),side);
      if (width < .01F) continue;
      float tension = hands.knot() == null ? 0 : Math.max(0,side*hands.knot().x()-1.5F)*.13F;
      var edge = strip(p,side*width,height,fold,tuck,tension);
      // Stay the top and bottom corners on the spinner and the bed. The
      // lead remains attached to the working edge while the claw pulls.
      float stay = .61F*Math.min(1,width/3)*(1-ease(t,79,87));
      line(m,point(edge[0]),new Point(side*7,p.headY(),6),stay,SHADE);
      line(m,point(edge[4]),new Point(side*7,15,-4),stay,SILK);
      if (hands.knot() != null && hands.holding(side))
        line(m,point(edge[2]),hands.knot(),.65F*Math.min(1,tension*2),FRESH);
      // As the corners lift free, one claw brings the upper hem down
      // and the other draws the lower hem over the turning shaft.
      if (t > SpindleWeave.LAST && t < 96)
        line(m,point(edge[side < 0 ? 4 : 0]),SpindleWeave.feed(p,side),
            .65F*(ease(t,79,83)-ease(t,92,96)),SILK);

      m.material("cobweb");
      var left = side < 0 ? edge : inner;
      var right = side < 0 ? inner : edge;
      for (int row = 0; row < 4; row++)
        m.sheet(left[row],right[row],right[row+1],left[row+1]);
      m.material("quartz_block_top");
    }
  }

  private static Point point(SilkVertex v) { return new Point(v.x(),v.y(),v.z()); }

  // The upper and lower edges come around in front, then turn with the
  // tool. The exposed sheet winds under the new silk from the middle out.
  private static SilkVertex[] strip(SpindlePose p, float u, float height,
                                    float fold, float tuck, float tension) {
    float outer = Math.abs(u)/8;
    float x = (u*1.14F + Math.signum(u)*tension)*(1-.37F*fold-.2F*tuck);
    float r = height*(1-tuck);
    double turn = Math.toRadians(p.spin()*fold);
    float c = (float)Math.cos(turn), s = (float)Math.sin(turn);
    var strip = new SilkVertex[5];
    for (int i = -2; i <= 2; i++) {
      boolean rim = Math.abs(i) == 2;
      // Keep nearly square pixels while open. The hems come forward
      // before closing, leaving clearance for the rotating handle.
      float y = i*(rim ? 4.04F-3.92F*fold*fold : 4.1F+.6F*fold);
      float z = i == 0 ? 4.9F : rim ? 2.5F-7.2F*fold : 4.2F*(1-fold);
      z -= outer*(1-fold)*(2.6F+tension);
      // The top edge must first slip down behind the mandibles. Bring
      // it forward only once it can pass beneath their dark housings.
      if (i > 0) {
        float behind = (rim ? 6.5F : 5.25F) - outer*(1.5F+.4F*tension);
        z = behind + (z-behind)*ease(p.tick(),86,95);
      }
      strip[2-i] = new SilkVertex(x,p.toolY()+r*(y*c-z*s),p.toolZ()+r*(z*c+y*s),8+u,8-4*i);
    }
    return strip;
  }

  // Feed two working ends onto the rotating shaft. Draw them back to the
  // center and let the hands leave a single knot on the new silk.
  private static void bind(WorkshopGeometry m, SpindlePose p) {
    float tick = p.tick();
    float out = ease(tick,86,126), tie = ease(tick,126,140);
    float seal = ease(tick,143,147);
    float x = 6.65F*out*(1-tie);
    float depth = p.cover() == 0 ? .6F : SpindleBinding.depth(p,x);
    float z = p.toolZ() - depth;
    for (int side = -1; side <= 1; side += 2) {
      Point tip = SpindleWeave.feed(p,side);
      Point anchor = new Point(side*x,p.toolY(),z);
      // The knot sinks into the crossing in the woven surface as the
      // pincers open. No separate fastener remains on the cocoon.
      Point knot = tip.to(anchor,seal);
      line(m,anchor,knot,.48F*(1-seal),FRESH);
      if (side > 0 || tick < 140) knot(m,knot,(side < 0 ? .96F : 1)*(1-seal));
    }
  }
}
