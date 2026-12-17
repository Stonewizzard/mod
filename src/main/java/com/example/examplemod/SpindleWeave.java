package com.example.examplemod;

import static com.example.examplemod.SpindlePose.ease;

/** Six alternating sweeps of the front legs. The claw carrying the live end
 * determines how much silk has actually been laid, including at handoffs. */
record SpindleWeave(float laid, Point knot, int cast, float phase) {
  static final int STEPS = 6, PULLS = 6, STITCHES = PULLS*STEPS;
  static final int FIRST = 19, SWEEP = 10, DURATION = PULLS*SWEEP, LAST = FIRST+DURATION;
  private static final float FRONT = -5.95F;

  record Point(float x, float y, float z) {
    Point to(Point b, float t) {
      return new Point(x + (b.x-x)*t, y + (b.y-y)*t, z + (b.z-z)*t);
    }
  }

  static SpindleWeave at(SpindlePose p) {
    float elapsed = Math.clamp(p.tick()-FIRST, 0F, DURATION);
    int cast = Math.min(PULLS-1, (int)elapsed/SWEEP);
    float phase = elapsed - cast*SWEEP;
    float laid = STEPS*(cast + ease(phase,1,9));
    Point knot = p.tick() >= FIRST && p.tick() <= LAST ? trace(laid) : null;
    return new SpindleWeave(laid,knot,cast,phase);
  }

  boolean holding(int side) {
    int carrier = cast%2 == 0 ? 1 : -1;
    return knot != null && (side == carrier || phase <= 1 || phase >= 9);
  }

  // Each row is one cast. Catch the previous thread just across the
  // centerline, draw to the corners, then hook back through earlier silk.
  // Coordinates are half-pixels relative to the tool at the top of the lift.
  private static final int[][] CASTS = {
      {-3,16,   8,12,  25,17,  20,5,  27,-3,  16,-7},
      { 3,-15, -8,-12,-24,-17,-19,-4,-27, 6, -15, 9},
      {-3,12,   6,8,   15,11,  12,2,  20,-3,  10,-4},
      { 3,-11, -6,-7, -16,-11,-13,-2,-19, 4,  -9, 5},
      {-2, 8,   4, 5,  10, 7,   7,1,  11,-2,   6,-3},
      { 2,-6,  -4,-4, -10, -7, -7,-1,-11, 2,  -5, 3},
      {-2, 5}
  };

  static Point stitch(int i) {
    int[] path = CASTS[i/STEPS];
    int index = 2*(i%STEPS);
    return new Point(.5F*path[index],24 + .5F*path[index+1],FRONT);
  }

  private static Point trace(float laid) {
    int i = (int)laid;
    if (i == STITCHES) return stitch(i);
    return stitch(i).to(stitch(i+1),laid-i);
  }

  record Arm(Point shoulder, Point elbow, Point wrist, Point tip, float open, float lift) {}

  // Split the final knot into two working ends. Pay out silk from the
  // middle to the ends of the shaft, cross back and pinch the seam shut.
  static Point feed(SpindlePose p, int side) {
    float t = p.tick();
    float spread = ease(t,79,88), out = ease(t,86,126), tie = ease(t,126,140);
    // Pull along the four faces as the spindle turns, changing direction
    // at the corners. Both fingertips and the silk use this same point.
    float turn = (p.spin() / 90 + 1) % 4;
    float wave = (1 - Math.abs(turn-2)) * side;
    float x = (2.2F + 7.4F*out + 1.6F*wave)*(1-tie);
    float y = p.toolY() + (2.8F*wave + side*1.6F)*(1-tie);
    Point guided = new Point(side*x,y,FRONT);
    return stitch(STITCHES).to(guided,spread).to(new Point(side*10,21,FRONT),ease(t,143,150));
  }

  // Each free hand lets go, swings clear of the other claw, then closes on
  // the *same* knot before the carrier releases it.
  Arm arm(SpindlePose p, int side) {
    float t = p.tick();
    float lift = ease(t,8,FIRST) - ease(t,149,163);
    float spread = p.spread(side,false);
    float shoulderY = 13 + (float)Math.sqrt(256-spread*spread) + (float)Math.sqrt(121-spread*spread);
    Point shoulder = new Point(14*side,shoulderY,2.5F);
    Point target;
    float open;
    if (knot == null) {
      target = t < FIRST ? stitch(0) : feed(p,side);
      open = 1 - ease(t,16,FIRST) + ease(t,143,146);
    } else if (holding(side)) {
      target = knot;
      open = 0;
    } else {
      // The interpolated length can round up before the hand closes.
      int start = STEPS*cast;
      Point wait = new Point(10.5F*side,24,FRONT);
      target = phase < 5 ? stitch(start).to(wait,ease(phase,1,4))
                         : wait.to(stitch(start+STEPS),ease(phase,6,9));
      open = ease(phase,1,2) - ease(phase,8,9);
    }

    // Rotate the original ivory foot from vertical into a horizontal pincer.
    // The wrist travels forward first so the tips clear the bed on the way in.
    float pitch = (float)Math.toRadians(90 + 1.6F*(target.y-24));
    float reach = 7.85F*(float)Math.sin(pitch);
    float rise = 7.85F*(float)Math.cos(pitch);
    float turn = pitch*lift;
    float wristX = 14*side + (target.x + side*reach - 14*side)*lift;
    float wristY = 13 + (target.y + rise - 13)*lift;
    float arc = (float)Math.sin(Math.PI*lift);
    wristX += side*5.5F*arc;
    wristY += 1.6F*arc;
    float forward = ease(t,8,16) - ease(t,153,163);
    Point wrist = new Point(wristX,wristY,2.5F-6.8F*forward);
    Point tip = new Point(wrist.x-side*7.85F*(float)Math.sin(turn),
        wrist.y-7.85F*(float)Math.cos(turn),wrist.z-1.65F*lift);

    // Two-link inverse kinematics, retaining the original 11 and 16 pixel
    // lengths and choosing the outward elbow on both sides of the machine.
    float dx = wrist.x-shoulder.x, dy = wrist.y-shoulder.y, dz = wrist.z-shoulder.z;
    float planar = (float)Math.hypot(dx,dy);
    float d2 = planar*planar + dz*dz;
    float along = (d2 + 11*11 - 16*16)/(2*d2);
    float bend = side*(float)Math.sqrt(Math.max(0,121-d2*along*along))/planar;
    Point elbow = new Point(shoulder.x + along*dx - bend*dy,
        shoulder.y + along*dy + bend*dx, shoulder.z + along*dz);
    return new Arm(shoulder,elbow,wrist,tip,open,lift);
  }
}
