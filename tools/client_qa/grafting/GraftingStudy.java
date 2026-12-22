package com.example.examplemod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Disposable #140 visual comparison. Uses the actual Extraction displays and model units of 1/16 block. */
final class GraftingStudy {
  private static final String SLATE = "polished_deepslate", COPPER = "copper_block", WHITE = "white_concrete",
      ONYX = "workshop/reveal3_onyx", BLUE = "workshop/moon_enamel", STEEL = "workshop/array_steel",
      BRASS = "workshop/smith3_brass", GOLD = "workshop/reveal3_gold", TRIM = "workshop/moon_brass",
      BRONZE = "workshop/echo_bronze", VIOLET = "workshop/moon_amethyst", LEAF = "workshop/moon_leaf",
      LIT = "workshop/moon_lit", IVORY = "workshop/moon_ivory";
  private static final boolean SEAT_HANDLE = "1".equals(System.getenv("GRAFTING_SEAT_HANDLE"));
  private static final boolean CROSSWISE = "1".equals(System.getenv("GRAFTING_CROSSWISE"));
  private static final String RECEIVER = System.getenv("GRAFTING_UTILITY");
  private static final int[] SIDES = {-1, 1};
  private static final int[][] FACETS = {
      {0,4,8,12,14}, {4,6,7,11,13}, {6,8,5,10,12}, {8,10,0,8,11}, {10,12,0,5,9}, {12,14,0,0,5}
  };
  // Retain the original ease curves, with explicit time for contact at both ends.
  private static final int[] TICKS = {0,4,6,9,13,19,21,27,30,34,36,39,50};
  private static final double[] SOURCE = {.31,.935,1.25,1.33,1.96,2.90,3.10,4.10,4.55,4.75,5.03,5.38,6.50};

  private final WorkshopLayers layers = new WorkshopLayers(0,0);
  private static final WorkshopLayers BASE = base(false), RACK = base(true);

  static void draw(PoseStack poses, SubmitNodeCollector collector, int light, ItemStackRenderState target,
      ItemStackRenderState donor, boolean rail, float tick) {
    double time = sourceTime(tick);
    (rail ? RACK : BASE).submit(poses,collector,light);
    var moving = new GraftingStudy();
    moving.animate(rail,time);
    moving.layers.submit(poses,collector,light);
    item(poses,collector,target,31,21.5,17);
    double spent = step(time,1.39,1.94);
    if (spent < .998) item(poses,collector,donor,-31,21.5+.7*spent,17*(1-spent));
  }

  private static void item(PoseStack poses, SubmitNodeCollector out, ItemStackRenderState item,
      float x, double y, double scale) {
    if (item == null) return;
    poses.pushPose();
    // Compare lower-edge contact with laying the handle across both rails.
    // Slide along its face so the rune can keep its original path. Scale the
    // correction with the vanishing donor to keep the dissolve endpoint.
    boolean handle = x > 0 ? "handle".equals(RECEIVER) : "connector".equals(RECEIVER);
    double shift = handle && (SEAT_HANDLE || CROSSWISE) ? scale / 17 : 0;
    double down = CROSSWISE ? .282767 : .502387;
    double forward = CROSSWISE ? .361968 : .643026;
    poses.translate(-x, (float)(y - down*shift), (float)(-9 - forward*shift));
    poses.rotateDegrees(Axis.XP,52);
    if (handle && CROSSWISE) poses.rotateDegrees(Axis.ZP,90);
    poses.scale((float)scale,(float)scale,(float)scale);
    item.submit(poses,out,0xf000f0,OverlayTexture.NO_OVERLAY,0);
    poses.popPose();
  }

  private static double sourceTime(double tick) {
    if (tick <= 0) return SOURCE[0];
    for (int i=1; i<TICKS.length; i++) {
      if (tick == TICKS[i]) return SOURCE[i];
      if (tick < TICKS[i]) {
        double u = (tick-TICKS[i-1])/(TICKS[i]-TICKS[i-1]);
        return SOURCE[i-1]+u*(SOURCE[i]-SOURCE[i-1]);
      }
    }
    return SOURCE[SOURCE.length-1];
  }

  private static double step(double t, double start, double end) {
    double u = Math.clamp((t-start)/(end-start),0,1);
    return u*u*(3-2*u);
  }

  private void animate(boolean rail, double t) {
    double closed = step(t,.98,1.25)-step(t,4.75,5.03);
    double size = step(t,.55,.935)-step(t,4.99,5.36);
    double home = step(t,5.38,6.50);
    double x = -31+31*(step(t,1.9,2.90)+step(t,3.10,4.10))-62*home;
    double empty = 1-step(t,.31,.91)+step(t,5.06,5.58);
    double carry = step(t,1.33,1.96)-step(t,4.08,4.55);
    double arc = rail ? 0 : Math.sin(Math.PI*(x+31)/62);
    arc *= arc;
    double y = 28.1742+6.8*empty+carry*(rail ? 3.9 : 5.4+4.6*arc)+2.1*arc*home;
    double z = -10.30-arc*(4.3*carry+1.8*home);
    if (rail) carriage(x,y,z);
    else loupe(x,y+24,z,true);
    for (int s : SIDES) {
      double a = x+s*10, b = x+s*(15-3*closed), p = x+s*(10-5*closed);
      var knuckle = new Point(b,y+7,z);
      if (!rail) {
        // Fold two rigid jaw links around the original moving pad pin.
        var root = new Point(a,y+15,z);
        knuckle = hinge(root,new Point(p+s*2.5,y,z),knuckle,8.875,8);
        segment(BRASS,root,knuckle,4);
        box(BRONZE,a-1.5,y+14,z-3.35,a+1.5,y+17,z-2.75);
      }
      beam(IVORY,knuckle.x,knuckle.y,z,p+s*2.5,y,z,2.5);
      joint(knuckle.x,knuckle.y,z,4);
      box(BRASS,p+s*1.5,y-1,z-1.7,p+s*4,y+1.5,z+1.7);
      box(ONYX,p,y-1.6,z-2,p+s*1.5,y+1.6,z+2);
    }
    if (size >= .01) {
      if (t < 1 || t > 4.75) rune(t < 1 ? -31 : 31,22.1742+6*size,-9-1.3*size,size);
      else rune(x,y,z,size);
    }
    sparks(-31,(t-1.46)/.76);
    sparks(31,(t-4.55)/.76);
  }

  private void rune(double x, double y, double z, double k) {
    for (int s : SIDES) {
      for (int t : SIDES) {
        beam(GOLD,x+s*4*k,y,z,x,y+t*4*k,z,(2.3+s*t*.04)*k,-0xffffff);
        beam(WHITE,x+s*4*k,y,z-1.15*k,x,y+t*4*k,z-1.15*k,(1.2+s*t*.04)*k,-0xfff8c4);
      }
      glow(WHITE,x+(s*4-1)*k,y-k,z-1.8*k,x+(s*4+1)*k,y+k,z+1.3*k,0xffb834);
      glow(WHITE,x-k,y+(s*4.5-1.5)*k,z-1.8*k,x+k,y+(s*4.5+1.5)*k,z+1.3*k,0xffc754);
    }
    glow(LIT,x-k,y-k,z-1.3*k,x+k,y+k,z+.3*k,0xffff64);
  }

  private void sparks(double x, double u) {
    if (u <= 0 || u >= 1) return;
    for (int i=0; i<10; i++) {
      double offset = (i/2+1)*1.4*(i%2==1 ? 1 : -1);
      double b = x+offset*(x<0 ? 1.38-u : .25+u*1.42);
      double h = 22.5+u*(11+Math.sin(i*6.7)*6)-u*u*10;
      double d = -11.5-Math.sin(2.4*i)*2-3*u;
      double r = (.34+.23*Math.cos(i*1.65))*(1-u*u);
      if (r > .00005) glow(WHITE,b-r,h-r,d-r,b+r,h+r,d+r,i%2==1 ? 0xffbe55 : 0xfff699);
    }
  }

  private static WorkshopLayers base(boolean rail) {
    var m = new GraftingStudy();
    m.box(SLATE,-18,0,14.5,18,3,24);
    m.box(BLUE,-19.5,3,14.5,19.5,6,21);
    m.box(BRASS,-19.5,6,14.5,19.5,7,19);
    for (int s : SIDES) {
      m.station(s*31);
      int a = s*30;
      m.tablet(SLATE,a,14,.1,4,13.2,11,3);
      m.drum(ONYX,a,4,7,10);
      m.drum(BRASS,a,7,9,9);
      m.drum(BLUE,a,9,17,8);
      m.drum(BRONZE,a,17,19,9);
      m.drum(BRASS,a,19,21,9);
      m.box(STEEL,a-5,21,11,a+5,29,19);
      m.joint(a,28,14,7);
    }
    if (rail) {
      // Clear the returning wheel. The fixed lens cap is at 79.
      m.loupe(0,62,-15,false);
      m.box(ONYX,-47,40,-5,47,45,-2);
      m.box(TRIM,-47,40,-6,47,41,-4.9);
      m.box(TRIM,-47,44,-6,47,45,-4.9);
      m.box(STEEL,-46,41.6,-5.4,46,43.4,-5);
      for (int s : SIDES) {
        int p = s*45;
        m.beam(BRONZE,p,52,9,p,42.5,-4,5);
        m.joint(p,42.5,-4,4);
      }
    }
    return m.layers;
  }

  private void carriage(double x, double y, double z) {
    for (int s : SIDES) {
      double p = x+s*10;
      box(BRASS,p-2,39,-7,p+2,46,-5.7);
      box(ONYX,p-1.5,39.5,-8,p+1.5,45.5,-7);
      box(STEEL,p-1.1,y+8,z-1,p+1.1,45.3,z+1);
      box(GOLD,p-1.6,43,z-1.5,p+1.6,46,-7);
      box(BRONZE,p-2,y+7,z-2,p+2,y+10,z+2);
      box(BRASS,p-5,y+7.75,z+.1,p+5,y+9.75,z+1.8);
    }
    box(TRIM,x-7,y+8,z+.4,x+7,y+9.5,z+1.5);
  }

  private void station(int x) {
    tablet(SLATE,x,-5,0,3,21,19,4);
    tablet(STEEL,x,-5,3,5,19,17,3);
    tablet(ONYX,x,-5,5,6,17,15,3);
    tablet(BLUE,x,-5,6,12,16,14,4);
    tablet(BRONZE,x,-5,12,14,18,15,3);
    tablet(BRASS,x,-5,14,15,18,15,3);
    tablet(ONYX,x,-5,15,16,16,13,3);
    for (int s : SIDES) {
      int a = x+13*s;
      box(BRONZE,a-2.1,5.5,-18,a+2.1,12.1,8);
      box(BRASS,a-2.5,6.2,-19.4,a+2.5,11,-17.7);
      box(ONYX,a-1,7.5,-19.8,a+1,9.5,-19.4);
      box(STEEL,a-2,16,-12,a+2,19,3);
      box(COPPER,a-2.3,17,-13,a+2.3,20,-10);
      box(BRASS,a-2,19,-10,a+2,21,2);
      box(ONYX,a-1,21,-8,a+1,21.7,0);
      box(GOLD,a-1.5,19,2,a+1.5,23,4);
      beam(LEAF,x+5*s,16,-14,x+5*s,23,-2,3);
      beam(BRASS,x+8*s,16,-14,x+8*s,23,-2,2);
      box(TRIM,x+5*s-1.5,16,-16,x+5*s+1.5,17.8,-14);
      box(BRASS,x+s*6-1,8,-20.5,x+s*6+1,10,-20);
    }
    box(STEEL,x-10,16,-1,x+10,23,3);
    box(BRASS,x-10.5,23,-1,x+10.5,24,3);
    box(ONYX,x-8,6,-20,x+8,12,-19);
    box(BRASS,x-4,5.7,-21,x+4,12.3,-20);
    box(LEAF,x-3,6.5,-21.6,x+3,11.5,-21);
    glow(LIT,x-1.5,7.5,-22,x+1.5,10.5,-21.6,0xffffff);
  }

  private void tablet(String material, int x, int z, double y, int top, double a, int b, int corner) {
    box(material,x-a+corner,y,z-b,x+a-corner,top,z+b);
    for (int s : SIDES) box(material,x+s*(a-corner),y,z-b+corner,x+s*a,top,z+b-corner);
  }

  private void loupe(double x, double y, double z, boolean moving) {
    for (int s : SIDES) {
      double u = s*x/31;
      var shoulder = new Point(s*30,28,14);
      var wrist = new Point(x+s*15,y,z+3);
      var elbow = new Point(s*(45+23*u-16*u*u),52-5*u+.24*(y-57),9-3*u);
      if (moving) {
        // Bias the near elbow upwards so its wheel stays inside the eight-block sweep.
        var guide = new Point(elbow.x,elbow.y+1+u,elbow.z);
        elbow = hinge(shoulder,wrist,guide,31,30);
      }
      strut(shoulder,elbow,7);
      strut(elbow,wrist,6);
      joint(elbow.x,elbow.y,elbow.z,6);
      joint(wrist.x,wrist.y,wrist.z,5);
      for (int t : SIDES) for (var f : FACETS) {
        double a = x+s*f[0], b = x+s*f[1], inner = y+t*f[2], rim = y+t*f[3], outer = y+t*f[4];
        box(ONYX,a,inner,z-1,b,outer,z+3);
        box(f[0]>=4 && f[0]<=8 ? BRASS : GOLD,a,rim,z-3,b,outer,z-1);
        if (f[3]>f[2]) box(s*t>0 ? VIOLET : LIT,a,inner,z-2.6,b,rim,z-1);
      }
    }
    glow(IVORY,x-8,y+6,z-2.95,x-6,y+8,z-2.6,0xffffff);
    glow(LIT,x-6,y+8,z-2.95,x-3,y+10,z-2.6,0xffffff);
    glow(IVORY,x+7,y-7,z-2.95,x+9,y-5,z-2.6,0xffffff);
    glow(IVORY,x-5.5,y+3,z-2.35,x-4.5,y+6,z-1.85,0xffffff);
    glow(IVORY,x-6.5,y+4,z-2.35,x-5.5,y+5,z-1.85,0xffffff);
    glow(IVORY,x-4.5,y+4,z-2.35,x-3.5,y+5,z-1.85,0xffffff);
    box(BRONZE,x-3,y+14,z-1,x+3,y+16,z+3);
    box(GOLD,x-2,y+16,z-.5,x+2,y+17,z+2.5);
  }

  private record Point(double x, double y, double z) {
    Point towards(Point b, double t) {
      return new Point(x+(b.x-x)*t,y+(b.y-y)*t,z+(b.z-z)*t);
    }
    Point minus(Point other) {
      return new Point(x-other.x,y-other.y,z-other.z);
    }
    double dot(Point other) {
      return x*other.x+y*other.y+z*other.z;
    }
  }

  // The two fixed lengths define a circle of possible hinges about the pin axis.
  // Choose its point nearest the guide to keep the same bend throughout the sweep.
  private static Point hinge(Point a, Point b, Point guide, double upper, double lower) {
    var axis = b.minus(a);
    double span2 = axis.dot(axis);
    double t = .5 + (upper*upper-lower*lower)/(2*span2);
    var centre = a.towards(b,t);
    var radial = guide.minus(a.towards(b,guide.minus(a).dot(axis)/span2));
    double scale = Math.sqrt((upper*upper-t*t*span2)/radial.dot(radial));
    return new Point(centre.x+radial.x*scale,centre.y+radial.y*scale,centre.z+radial.z*scale);
  }

  private void strut(Point a, Point b, double w) {
    segment(BRASS,a,a.towards(b,.53),w);
    segment(ONYX,a.towards(b,.53),a.towards(b,.78),w*.56);
    segment(TRIM,a.towards(b,.59),a.towards(b,.79),w*.60);
    segment(BRONZE,a.towards(b,.41),a.towards(b,.56),w+1);
    segment(GOLD,a.towards(b,.44),a.towards(b,.49),w+1.2);
    segment(COPPER,a.towards(b,.81),b,w*.86);
    segment(GOLD,a.towards(b,.78),a.towards(b,.82),w);
  }

  private void segment(String material, Point a, Point b, double w) {
    beam(material,a.x,a.y,a.z,b.x,b.y,b.z,w);
  }

  private void joint(double x, double y, double z, int r) {
    wheel(ONYX,x,y,z-3,z+3,r);
    wheel(COPPER,x,y,z-4.5,z-3,r-1);
    wheel(GOLD,x,y,z-5.5,z-4.5,r-2);
    wheel(STEEL,x,y,z-6.5,z-5.5,r-3);
    wheel(BRONZE,x,y,z+3,z+4,r-1);
  }

  private void wheel(String material, double x, double y, double z, double back, int radius) {
    layers.material(material);
    layers.wheel(0xffffff,(float)x,(float)y,(float)z,(float)back,radius);
  }

  private void drum(String material, int x, int bottom, int top, int radius) {
    layers.material(material);
    layers.drum(0xffffff,x,14,bottom,top,radius);
  }

  private void box(String material, double x, double y, double z, double X, double Y, double Z) {
    layers.material(material);
    layers.box(0xffffff,(float)Math.min(x,X),(float)Math.min(y,Y),(float)z,
        (float)Math.max(x,X),(float)Math.max(y,Y),(float)Z);
  }

  private void glow(String material, double x, double y, double z, double X, double Y, double Z, int rgb) {
    layers.material(material);
    layers.glow(rgb,(float)x,(float)y,(float)z,(float)X,(float)Y,(float)Z);
  }

  private void beam(String mat, double x, double y, double z, double X, double Y, double Z, double width) {
    beam(mat,x,y,z,X,Y,Z,width,0xffffff);
  }

  private void beam(String mat, double x, double y, double z, double X, double Y, double Z, double width, int rgb) {
    layers.material(mat);
    layers.beam(rgb,(float)x,(float)y,(float)z,(float)X,(float)Y,(float)Z,(float)width);
  }
}
