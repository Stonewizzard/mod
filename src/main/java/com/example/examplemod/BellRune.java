package com.example.examplemod;

import static com.example.examplemod.BellMotion.*;

/** The annulled roll lifts off the component and breaks once. These fragments never catch a click. */
final class BellRune {
  private static final int[] X = {0,1,2,3,2,1,0,-1,-2,-3,-2,-1};
  private static final int[] Y = {3,2,1,0,-1,-2,-3,-2,-1,0,1,2};

  // v is measured in seconds from the first strike. The offset eases out in six ticks.
  static float emergence(float v) {
    return .75F * (1 - smooth((v + 1.44F) / .30F));
  }

  static void draw(WorkshopGeometry m, float v, boolean propped) {
    if (v <= -1.44F || v > 1.26F) return;
    m.material("quartz_block_side");
    float rise = smooth((v + 1.44F) / .6F);
    float x = 9.9F * smooth((v + 1.42F) / .66F);
    float y = 14.6F + 7.9F * rise, z = -16.25F - 1.8F * rise, w = .32F + .68F * rise;
    if (propped) z += emergence(v);
    float split = clamp((v - .168F) / .86F);
    float flare = pulse(v, .143F, .093F);
    int color = blend(blend(0xffb026, 0xff2308, smooth((v+.64F)/.44F)), 0xffefa7, flare);
    if (v < .258F)
      m.glow(blend(0xffc845, 0xfffbce, flare), x-.77F*w,y-1.694F*w,z-.2F-.77F*w,
          x+.77F*w,y+1.694F*w,z-.2F+.77F*w);
    for (int k = 0; k < 12; k++) {
      double a = (k+.5) * Math.PI/6;
      float fade = smooth((split-.31F-.13F*sin(8*k))/.53F);
      if (fade < 1) {
        float dx = sin(a)*(12+3*cos(k*3))*split;
        float dy = (cos(a)*6+4+5*cos(k*5))*split - 14*split*split;
        chip(m, x+X[k]*1.51F*w+dx, y+Y[k]*1.52F*w+dy, z-split*(3.6F+6*cos(k*4)),
            (1-fade)*.98F*w, blend(color,k%2 == 1 ? 0xff4906 : 0x981609,fade));
      }
      float q = split*(1+.21F*(k%4));
      if (q > 0 && q < 1) {
        double b = k * Math.PI/6;
        chip(m, x+sin(b)*(4+14*q), y+cos(b)*(5+8*q)+9*q-18*q*q, z-8*q*sin(5*k),
            .73F*(1-q),0xffbd30);
      }
    }
    if (v >= 0 && v < .57F) sparks(m, v/.57F);
  }

  private static void sparks(WorkshopGeometry m, float q) {
    double angle = Math.toRadians(21.5);
    double deflection = Math.toRadians(LIMIT);
    float height = SUSPENSION - (SUSPENSION-BellModel.STRIKE_Y)*cos(deflection)
        + BellModel.SHOULDER*sin(deflection);
    float z = -BellModel.THROAT*cos(angle) + (height-AXLE)*sin(angle);
    float y = AXLE + (height-AXLE)*cos(angle) + BellModel.THROAT*sin(angle);
    for (int j = 0; j < 11; j++)
      chip(m, 2+q*(8+7*sin(j*7)), y-q*(8-7*sin(j*1.2))-q*q*11,
          z+q*(3+13*sin(j*2.5)), (.48F+.18F*sin(j*7.5))*(1-q),blend(0xff6204,0xffee81,1-q));
  }

  private static void chip(WorkshopGeometry m, float x, float y, float z, float r, int color) {
    m.glow(color, x-r,y-r,z-r, x+r,y+r,z+r);
  }

  private BellRune() {}
}
