package com.example.examplemod;

import com.example.examplemod.SpindleWeave.Point;
import static com.example.examplemod.SpindleWeave.SPOKES;
import static com.example.examplemod.SpindlePose.ease;

/** The live end of one continuous strand travels from spoke to spoke.
 * Rebuild from the synchronized pose so joining halfway shows the same weave. */
final class SpindleWeb {
  private static final int SILK = 0xfff6dd, ICE = 0x92eeff, GOLD = 0xffdc78;

  private static void line(WorkshopGeometry m, Point a, Point b, float width, int color) {
    if (width < .025F || Math.abs(a.x()-b.x())+Math.abs(a.y()-b.y())+Math.abs(a.z()-b.z()) < .01F) return;
    m.thread(color, a.x(),a.y(),a.z(), b.x(),b.y(),b.z(), width);
  }

  private static void knot(WorkshopGeometry m, Point a, float size, int color) {
    line(m, new Point(a.x(),a.y()-size/2,a.z()), new Point(a.x(),a.y()+size/2,a.z()), size, color);
  }

  static void spin(WorkshopGeometry m, SpindlePose p) {
    float tick = p.tick();
    float close = ease(tick, 79, 96);
    Point hub = new Point(0,p.toolY(),p.toolZ()+1.2F*(1-close));
    if (tick > 16 && close < 1) weave(m,p,SpindleWeave.at(p),hub,close);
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

  private static void weave(WorkshopGeometry m, SpindlePose p, SpindleWeave hands, Point hub, float close) {
    float laid = hands.laid();
    float width = .38F*(1-close);
    Point a = laidPoint(0,laid,hub,close);
    Point mouth = new Point(0,p.headY(),p.toolZ());
    Point handle = new Point(0,p.toolY(),p.toolZ()-.6F);
    // Deflect the existing mouth-to-tool thread into the waiting claws.
    Point catchPoint = mouth.to(a,ease(p.tick(),16,SpindleWeave.FIRST));
    line(m,mouth,catchPoint,width,SILK);
    if (p.tick() < SpindleWeave.FIRST) {
      line(m,handle,catchPoint,.55F,ICE);
      return;
    }

    // A sweep pays out a spoke and a scalloped cross-thread together. Do
    // not draw even a partial span beyond the point caught in the fingers.
    for (int i = 0; i <= laid; i++) {
      if (i < SPOKES && i < laid) {
        float settle = Math.min(1,laid-i);
        line(m,handle.to(hub,settle),a,width, p.tick() < 84 ? SILK : ICE);
        if (i == 6) line(m,a,a.to(new Point(0,15,-5).to(hub,close),settle),width,SILK);
        float charge = ease(p.tick(),76+i%3,85);
        if (charge > 0 && charge < 1) {
          Point lead = a.to(hub,charge);
          line(m,a,lead,(.5F-.12F*charge)*(1-close),ICE);
          knot(m,lead,.95F*(1-close),GOLD);
        }
      }
      if (i == laid) break;
      boolean active = i+1 > laid;
      Point b = active ? hands.knot() : laidPoint(i+1,laid,hub,close);
      Point bend = a.to(b,.5F).to(hub,.08F*Math.min(1,laid-i));
      int color = active || close > 0 ? ICE : SILK;
      line(m,a,bend,width,color);
      line(m,bend,b,width,color);
      a = b;
    }

    if (hands.knot() != null) {
      // A taut strand runs from the tool through the leading claw. The same
      // piece of silk stays between both sets of fingers at the transfer.
      line(m,handle,hands.knot(),.55F,ICE);
      knot(m,hands.knot(),1.55F,GOLD);
    }
  }

  // The last loop splits into two taut strands. Feed them onto the
  // rotating shaft from opposite sides, then bring both ends to the seam.
  private static void bind(WorkshopGeometry m, SpindlePose p) {
    float tick = p.tick();
    float out = ease(tick,86,126), tie = ease(tick,126,140);
    float seal = ease(tick,143,147);
    float x = 6.65F*out*(1-tie);
    float r = Math.min(1,.26F+3.15F*p.cover());
    float radius = r*(3.8F - .95F*ease(x,3,4) - ease(x,5,6));
    float z = p.toolZ() - radius;
    for (int side : new int[]{-1,1}) {
      Point tip = SpindleWeave.feed(p,side);
      Point anchor = new Point(side*x,p.toolY(),z);
      Point knot = tip.to(anchor,seal);
      line(m,anchor,knot,.58F*(1-seal),side < 0 ? SILK : ICE);
      if (side == 1 || tick < 140) knot(m,knot,1.55F*(1-seal),GOLD);
    }
  }
}
