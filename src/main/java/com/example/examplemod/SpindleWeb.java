package com.example.examplemod;

import com.example.examplemod.SpindleWeave.Point;
import static com.example.examplemod.SpindlePose.ease;

/** Rebuild the web from the work already done by the two pincers, even
 * for a player who walks into view halfway through a repair. */
final class SpindleWeb {
  private static final int TURN = 2*SpindleWeave.STEPS;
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
    // The inner wrap catches the web before the outer threads pull in.
    float close = ease(tick,79,102);
    if (tick > 16 && close < 1) weave(m,p,SpindleWeave.at(p),close);
    if (tick > SpindleWeave.LAST && tick < 147) bind(m,p);
  }

  // Only the silk left behind the pincers settles back against the work.
  // The live end stays out in front so a turning tool can clear both hands.
  private static Point laidPoint(int index, float laid, Point hub, float close) {
    Point contact = SpindleWeave.stitch(index);
    float settle = Math.clamp(laid-index,0F,1F);
    Point set = new Point(contact.x(),contact.y(),-1.5F);
    return contact.to(set,settle).to(hub,close);
  }

  private static void weave(WorkshopGeometry m, SpindlePose p, SpindleWeave hands, float close) {
    float laid = hands.laid();
    float width = .46F*(1-.54F*close)*(1-ease(p.tick(),96,102));
    Point hub = new Point(0,p.toolY(),p.toolZ()+1.2F*(1-close));
    Point a = laidPoint(0,laid,hub,close);
    Point mouth = new Point(0,p.headY(),p.toolZ());
    Point handle = new Point(0,p.toolY(),p.toolZ()-.6F);
    Point catchPoint = mouth.to(a,ease(p.tick(),16,SpindleWeave.FIRST));
    line(m,mouth,catchPoint,width,SILK);
    if (p.tick() < SpindleWeave.FIRST) {
      line(m,handle,catchPoint,.52F,FRESH);
      return;
    }

    // The long diagonals carry the first two casts. Later pulls tack to
    // the previous layer instead of drawing a wheel of identical spokes.
    for (int i = 0; i < laid; i++) {
      float settle = Math.min(1,laid-i);
      if (i < TURN) {
        if (i%3 != 1) line(m,handle.to(hub,settle),a,width,i%3 == 2 ? SILK : SHADE);
        if (i == 6) line(m,a,a.to(new Point(0,15,-5).to(hub,close),settle),width,SILK);
      } else if (i%3 != 2) {
        Point previous = laidPoint(i-TURN,laid,hub,close);
        line(m,a,a.to(previous,settle),width,SHADE);
      }
      boolean active = i+1 > laid;
      Point b = active ? hands.knot() : laidPoint(i+1,laid,hub,close);
      line(m,a,b,width,active ? FRESH : SILK);
      a = b;
    }
    if (hands.knot() != null) {
      line(m,handle,hands.knot(),.52F,FRESH);
      knot(m,hands.knot(),1);
    }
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
      Point knot = tip.to(anchor,seal);
      line(m,anchor,knot,.48F*(1-seal),FRESH);
      if (side > 0 || tick < 140) knot(m,knot,(side < 0 ? .96F : 1)*(1-seal));
    }
  }
}
