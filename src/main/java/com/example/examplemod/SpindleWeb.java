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
    float close = ease(tick, 80, 90);
    Point hub = new Point(0,p.toolY(),p.toolZ()+1.2F*(1-close));
    if (tick > 16 && close < 1) weave(m,p,SpindleWeave.at(p),hub,close);
    if (tick > 79 && tick < 116) bind(m,p);
    // Let the pincers part before the repair glints rise off the tool.
    if (tick > 109) {
      glint(m, p, -2, 109, 1.55F);
      glint(m, p, 1, 111, 2.7F);
    }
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

  // Wind around the handle in item space. The display tilts 30 degrees away
  // from the player, then rolls in the two hooks. Follow both rotations.
  private static Point wrap(SpindlePose p, float u, float radius) {
    double turn = u*6*Math.PI;
    float along = u*5.8F-1.6F, across = radius*(float)Math.cos(turn);
    float x = (along-across)*.707107F, v = (along+across)*.707107F;
    float w = radius*(float)Math.sin(turn);
    float y = v*.8660254F-w*.5F, z = v*.5F+w*.8660254F;
    float angle = (float)Math.toRadians(p.roll());
    float c = (float)Math.cos(angle), s = (float)Math.sin(angle);
    return new Point(c*x+s*y,p.toolY()+c*y-s*x,p.toolZ()+z);
  }

  private static void bind(WorkshopGeometry m, SpindlePose p) {
    float t = p.tick(), finish = ease(t,111,116);
    float turns = 24*ease(t,79,88);
    float radius = 1.6F - 1.35F*finish;
    Point a = wrap(p,0,radius);
    for (int i = 0; i < turns; i++) {
      Point b = wrap(p,Math.min(i+1,turns)/24,radius);
      line(m,a,b,.58F*(1-finish),i+2 > turns ? GOLD : 0x56faff);
      a = b;
    }
    knot(m,a,1.1F*(1-finish),GOLD);
  }

  private static void glint(WorkshopGeometry m, SpindlePose p, float along, int start, float radius) {
    float rise = ease(p.tick(),start,start+7);
    float size = radius*(ease(p.tick(),start,start+2) - ease(p.tick(),start+4,start+8));
    if (size < .05F) return;
    float x = along*(.707107F+rise), y = p.toolY()+.612372F*along+6*rise;
    float z = p.toolZ()+.353553F*along-2.3F;
    line(m,new Point(x-size,y,z),new Point(x+size,y,z),.33F*size,GOLD);
    line(m,new Point(x,y-size,z),new Point(x,y+size,z),.33F*size,GOLD);
    knot(m,new Point(x,y,z),.7F*size,0xffffff);
  }
}
