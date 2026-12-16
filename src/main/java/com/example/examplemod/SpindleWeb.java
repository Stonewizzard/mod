package com.example.examplemod;

import static com.example.examplemod.SpindlePose.ease;

/** The live end of one continuous strand travels from spoke to spoke.
 * Rebuild from the synchronized pose so joining halfway shows the same weave. */
final class SpindleWeb {
  private static final int SILK = 0xfff6dd, ICE = 0x92eeff, GOLD = 0xffdc78;
  private static final int SPOKES = 12, STITCHES = 3*SPOKES;

  private record Point(float x, float y, float z) {
    Point to(Point b, float t) {
      return new Point(x + (b.x-x)*t, y + (b.y-y)*t, z + (b.z-z)*t);
    }
  }

  private static void line(WorkshopGeometry m, Point a, Point b, float width, int color) {
    if (width < .025F || Math.abs(a.x-b.x)+Math.abs(a.y-b.y)+Math.abs(a.z-b.z) < .01F) return;
    m.thread(color, a.x,a.y,a.z, b.x,b.y,b.z, width);
  }

  private static void knot(WorkshopGeometry m, Point a, float size, int color) {
    line(m, new Point(a.x,a.y-size/2,a.z), new Point(a.x,a.y+size/2,a.z), size, color);
  }

  // Clockwise around the opening. Legs and mouth move with the load, while
  // the silk hitched to the ankle guards and the edge of the bed stays put.
  private static Point anchor(SpindlePose p, int i) {
    int side = i <= SPOKES/2 ? 1 : -1;
    float s = p.spread(side, false);
    return switch (Math.min(i, SPOKES-i)) {
      case 0 -> new Point(0,p.headY(),p.toolZ());
      case 1 -> new Point(side*12,38,0);
      case 2 -> new Point(side*(14+s),13+(float)Math.sqrt(256-s*s),0);
      case 3 -> new Point(side*(14+s*.5F),21,1.2F);
      case 4 -> new Point(side*13,13,-1);
      case 5 -> new Point(side*6,15,-5);
      default -> new Point(0,15,-6);
    };
  }

  static void spin(WorkshopGeometry m, SpindlePose p) {
    float tick = p.tick();
    float close = ease(tick, 80, 90);
    // Keep the hub just behind the handle. The last turns wrap over it in 3D.
    Point hub = new Point(0,p.toolY(),p.toolZ()+1.2F*(1-close));
    if (tick > 16 && close < 1) {
      Point[] rim = new Point[SPOKES];
      for (int i = 0; i < SPOKES; i++) {
        int start = 16 + 2*(i % 6);
        float cast = ease(tick,start,start+5);
        Point tip = hub.to(anchor(p,i), cast*(1-close));
        rim[i] = tip;
        line(m, hub,tip, .35F*(1-close), tick < 84 ? SILK : ICE);
        if (cast > 0 && cast < 1) knot(m, tip, .9F, ICE);
        // A pulse runs back down the supports before the spider pulls them free.
        float charge = ease(tick,73+i%3,84);
        if (charge > 0 && charge < 1) {
          Point lead = tip.to(hub,charge);
          line(m, tip,lead, (.46F-.11F*charge)*(1-close), ICE);
          knot(m, lead, .95F*(1-close), GOLD);
        }
      }
      weave(m,p,hub,rim,close);
    }
    if (tick > 79 && tick < 116) bind(m,p);
    // Let the pincers part before the repair glints rise off the tool.
    if (tick > 109) {
      glint(m, p, -2, 109, 1.55F);
      glint(m, p, 1, 111, 2.7F);
    }
  }

  private static void weave(WorkshopGeometry m, SpindlePose p, Point hub, Point[] rim, float close) {
    float laid = p.wind()*STITCHES;
    Point a = hub.to(rim[0], .94F);
    for (int i = 0; i < laid; i++) {
      Point b = hub.to(rim[(i+1)%SPOKES], .94F - .59F*(i+1)/STITCHES);
      // A slight inward bow between anchors gives each loop a scalloped edge.
      Point bend = a.to(b,.5F).to(hub,.085F);
      float u = Math.min(1, laid-i);
      Point end = u < .5F ? a.to(bend,2*u) : bend.to(b,2*u-1);
      int color = laid-i < 2 || close > 0 ? ICE : SILK;
      float width = .39F*(1-close);
      line(m,a,u < .5F ? end : bend,width,color);
      if (u > .5F) line(m,bend,end,width,color);
      if (i+1 >= laid && p.wind() < 1) {
        // The free line pays out from the working wrist to the advancing knot.
        int side = end.x < 0 ? -1 : 1;
        float wristX = Math.clamp(end.x/5,-1F,1F)*(3.8F+2.25F*p.tug(side));
        Point wrist = new Point(wristX,p.toolY(),p.toolZ());
        line(m,wrist,end,.29F,ICE);
        knot(m,end,1.35F,GOLD);
      }
      a = b;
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
