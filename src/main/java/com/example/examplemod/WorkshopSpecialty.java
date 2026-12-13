package com.example.examplemod;

/** Formed silhouettes, in sixteenths from the rune's bottom center. Looking at the controls,
 * +X is right and +Z is away. Keep the rune, donor bowl, dial and chain cells open. */
final class WorkshopSpecialty {
  private static final int
      SOOT = 0x211e24, IRON = 0x423e43, STEEL = 0x787472, SILVER = 0xbcbeb8,
      COPPER = 0x935135, BRASS = 0xc28841, GOLD = 0xf4c472, IVORY = 0xffe1a2,
      DEEP = 0x143d3f, JADE = 0x287367, MINT = 0x59a58c,
      AZURE = 0x1b6c97, SPRAY = 0x74e8fa, EMBER = 0xff5622, AMBER = 0xffb64c,
      VIOLET = 0xc27cff, ABYSS = 0x09212b, SOUL = 0x1ddfc7;
  private static final float TURN = (float)(Math.PI * 2);

  static void build(WorkshopGeometry m, WorkshopKind kind, float time, boolean active) {
    switch (kind) {
      case BATH -> bath(m, time, active);
      case TRANSFER -> transfer(m, time, active);
      case UNVEILER -> eye(m, time, active);
      case INFLUENCE -> influence(m, time, active);
      case SCULK -> cage(m, time, active);
      default -> { return; }
    }
    pullArm(m, time, active);
  }

  private static float sin(float t) { return (float)Math.sin(t); }
  private static float cos(float t) { return (float)Math.cos(t); }

  // Narrowest at the waist, broad shoes, raised corner pins and two continuous brass reveals.
  private static void footing(WorkshopGeometry m, float x, float z, float w, float d, int enamel) {
    float l = x - w / 2, r = x + w / 2, f = z - d / 2, b = z + d / 2;
    m.box(SOOT, l, 0, f, r, 3, b);
    m.box(BRASS, l+.5F, 3, f+.5F, r-.5F, 4, b-.5F);
    m.box(IRON, l+1, 4, f+1, r-1, 10, b-1);
    m.box(enamel, l+.5F, 10, f+.5F, r-.5F, 12, b-.5F);
    m.box(STEEL, l, 12, f, r, 13, b);
    for (int s = -1; s <= 1; s += 2) {
      float pin = x + s*(w/2 - 3);
      m.box(COPPER, pin-1.5F, 2, f-.25F, pin+1.5F, 12, f+1);
      m.wheel(GOLD, pin, 7, f-.47F, f-.25F, 1);
    }
  }

  private static void pedestal(WorkshopGeometry m, float x, float z, float y, float r, int enamel) {
    m.drum(IRON, x, z, y, y+2, r);
    m.drum(BRASS, x, z, y+2, y+3, r-.5F);
    m.drum(enamel, x, z, y+3, y+6, r-1);
    m.drum(GOLD, x, z, y+6, y+7, r);
  }

  /** Cast-steel boom, slanted heel, brass end plate and rotating eccentric above every pull. */
  private static void pullArm(WorkshopGeometry m, float time, boolean active) {
    m.box(IRON, 11, 32, -20, 21, 40, 7);
    m.box(JADE, 12, 40, -18, 20, 42, 6);
    for (int s = -1; s <= 1; s += 2) {
      float x = 16 + s * 5;
      m.beam(BRASS, x, 33, 3, x, 40, -14, 2);
      m.box(COPPER, x-1, 32, -20, x+1, 42, -16);
    }
    m.wheel(SOOT, 16, 39, -22, -14, 7);
    m.wheel(BRASS, 16, 39, -23, -22, 6);
    m.wheel(DEEP, 16, 39, -23.4F, -23, 4.5F);
    m.wheel(GOLD, 16, 39, -23.8F, -23.4F, 2);
    float a = active ? time*.27F : 0;
    float x = 16+3.3F*sin(a), y = 39+3.3F*cos(a);
    m.glow(active ? IVORY : MINT, x-.8F, y-.8F, -23.95F, x+.8F, y+.8F, -23.4F);
  }

  /** Horizontal axle, exposed spokes and flat paddle ends. The rim and axle turn together. */
  private static void rotor(WorkshopGeometry m, float x, float y, float z, float r, float angle,
      int rim, int blade, int count) {
    m.wheel(IRON, x, y, z, z+3, r);
    m.wheel(rim, x, y, z-.65F, z, r-.4F);
    m.wheel(SOOT, x, y, z-1, z-.65F, r*.8F);
    for (int i = 0; i < count; i++) {
      float a = i * TURN / count + angle, dx = cos(a), dy = sin(a);
      float px = x + r*dx, py = y + r*dy;
      m.beam(blade, x+2*dx, y+2*dy, z-1.3F, px-1.4F*dx, py-1.4F*dy, z-1.3F, 1.3F);
      m.beam(rim, px-dy, py+dx, z+1, px+dy, py-dx, z+1, 1.8F);
    }
    m.wheel(COPPER, x, y, z-2, z-1, r*.33F);
    m.wheel(GOLD, x, y, z-2.5F, z-2, r*.19F);
  }

  /** A sunken lapis cistern. The rear millwheel drives both side pumps in counterphase. */
  private static void bath(WorkshopGeometry m, float time, boolean active) {
    footing(m, 0, 32, 78, 47, DEEP);
    // Seal all four edges against the three original water sources, including below the waterline.
    m.box(AZURE, -24, 13, 24, 24, 16, 40);
    m.box(DEEP, -24, 13, 17, 24, 31, 24);
    m.box(DEEP, -24, 13, 40, 24, 31, 54);
    m.box(MINT, -24, 31, 18, 24, 32, 24);
    m.box(BRASS, -24, 31, 40, 24, 32, 54);
    m.box(JADE, -23, 13, 9, 23, 20, 17);
    m.box(BRASS, -18, 20, 10, 18, 22, 17);
    m.box(GOLD, -5, 22, 8.5F, 5, 25, 17);
    m.box(AZURE, -3, 22, 8, 3, 24, 8.5F);
    float phase = time * (active ? .15F : .025F);
    for (int s = -1; s <= 1; s += 2) {
      float x = s*32;
      footing(m, s*23.5F, 0, 31, 15, JADE);
      m.box(JADE, x-8, 13, 8.5F, x+8, 30, 54);
      m.box(BRASS, x-8, 30, 9, x+8, 31.5F, 54);
      m.box(DEEP, x-5, 31.5F, 12, x+5, 32, 51);
      for (int z = 14; z <= 50; z+=9)
        m.box(MINT, x-4, 31.5F, z-1, x+4, 32, z+1);
      // Two copper-collared cylinders and a reciprocating polished plunger.
      pedestal(m, x, 0, 13, 7.5F, JADE);
      m.drum(AZURE, x, 0, 20, 27, 6);
      m.drum(COPPER, x, 0, 27, 29, 7);
      float lift = 1.1F + s*1.05F*sin(phase);
      m.drum(SILVER, x, 0, 29, 29+lift, 3);
      m.drum(GOLD, x, 0, 29+lift, 29.8F+lift, 5);
      m.beam(BRASS, x, 23, 1, s*17, 23, 1, 4);
      m.beam(BRASS, s*17, 23, 1, s*17, 23, 16, 4);
      m.drum(DEEP, s*16, 0, 13, 30, 6);
      m.drum(MINT, s*16, 0, 30, 32, 7);
      m.wheel(BRASS, s*16, 22, -7, -4, 5);
      m.wheel(AZURE, s*16, 22, -7.5F, -7, 4);
      m.beam(IVORY, s*16, 22, -7.6F, s*16+2.5F*sin(phase+s), 24, -7.6F, .65F);
      m.beam(JADE, 20*s, 31, 49, 9*s, 45, 49, 4);
      m.drum(GOLD, s*17, 47, 32, 35, 4);
      if (active) {
        // A pair of short, falling streams return water from the lip to the tray.
        for (int i = 0; i < 8; i++) {
          float u = i/8F, z = 8-8*u, y = 23-8*u*u;
          m.glow((i + (int)(time*.6F))%4 == 0 ? SPRAY : 0x2fa8dc,
              s*1.5F-.7F, y-1.8F, z-1.1F, s*1.5F+.7F, y+.6F, z);
        }
      }
    }
    m.box(IRON, -10, 32, 47, 10, 45, 52);
    rotor(m, 0, 34, 43, 12, phase, BRASS, MINT, 10);
  }

  /** The donor sits over a vented copper furnace. A separate rack and piston drive the press. */
  private static void transfer(WorkshopGeometry m, float time, boolean active) {
    footing(m, -48, 8, 46, 31, COPPER);
    footing(m, -16, 16, 16, 15, IRON);
    footing(m, 24, 0, 31, 15, COPPER);
    footing(m, 16, 16, 46, 15, IRON);
    // Leave the middle open for the carved work rune.
    m.drum(SOOT, -48, 0, 13, 15, 7.5F);
    m.drum(GOLD, -48, 0, 15, 16, 7);
    m.box(IRON, -69, 13, 9, -25, 18, 22);
    m.box(BRASS, -68, 18, 10, -26, 20, 21);
    for (int s = -1; s <= 1; s += 2) {
      float x = -48 + s*16;
      m.drum(IRON, x, 0, 13, 15, 6);
      m.drum(COPPER, x, 0, 15, 16, 5);
      if (s > 0) m.drum(STEEL, x, 0, 16, 19, 3.5F);
      m.wheel(COPPER, x, 25, 10, 20, 6);
      m.wheel(SOOT, x, 25, 9, 10, 5);
      for (int j = -1; j <= 1; j++) {
        float p = x+j*2.4F;
        m.glow(active ? EMBER : 0xab4a27, p-.65F, 22, 8.8F, p+.65F, 28, 9);
      }
    }
    m.drum(COPPER, -48, 16, 20, 35, 7);
    m.drum(SOOT, -48, 16, 35, 45, 5);
    for (int i = 0; i < 3; i++) {
      float y = 31 + i*7;
      m.drum(BRASS, -48, 16, y, y+2, 7.5F-i*.65F);
    }
    m.box(IRON, -6, 13, 10, 23, 34, 22);
    m.box(IRON, 23, 13, 16, 37, 34, 22);
    m.box(COPPER, 10, 34, 9, 38, 39, 22);
    m.box(IRON, 12, 32, 5, 20, 40, 12);
    m.box(BRASS, 9, 13, -7, 23, 16, 7);
    float angle = time * (active ? .22F : .015F);
    rotor(m, 31, 29, 12, 7, angle, BRASS, STEEL, 8);
    m.drum(IRON, 31, 0, 13, 16, 6);
    m.drum(COPPER, 31, 16, 39, 43, 6);
    m.drum(STEEL, 31, 16, 43, 45, 5);
    // The lift rod and the jaw remain behind the tool's display plane.
    m.box(BRASS, -6, 34, 10, 6, 44, 21);
    m.box(IRON, -7, 43, 9, 7, 46, 22);
    m.wheel(SOOT, 0, 39, 8.8F, 10, 4);
    m.wheel(GOLD, 0, 39, 8.4F, 8.8F, 2.5F);
    float y = active ? 24+4*cos(angle) : 29;
    m.box(SILVER, -3, y, 8, 3, 38, 9.5F);
    m.box(COPPER, -5, y-3, 8, 5, y, 11);
  }

  /** The unveiler is an astrolabe with a moving pupil and twelve sliding aperture blades. */
  private static void eye(WorkshopGeometry m, float time, boolean active) {
    footing(m, 0, 16, 47, 15, DEEP);
    for (int s = -1; s <= 1; s += 2) {
      footing(m, s*24, 0, 31, 15, JADE);
      m.drum(BRASS, s*16, 0, 13, 16, 7);
      m.drum(IRON, s*32, 0, 13, 15, 6);
      m.drum(GOLD, s*32, 0, 15, 16, 4);
      m.beam(BRASS, s*20, 13, 19, s*13, 49, 19, 5);
      m.beam(STEEL, s*16, 13, 12, s*10, 28, 12, 3);
      // Projecting side lens supports. The dial occupies the pocket below the left one.
      m.box(IRON, s*16-4, 33, 2, s*16+4, 39, 13);
      m.drum(JADE, s*16, 0, 32, 41, 6);
      m.drum(GOLD, s*16, 0, 41, 43, 6.5F);
      m.drum(COPPER, s*16, 0, 43, 46, 4);
      m.wheel(BRASS, s*16, 37, -6.8F, -4, 4);
      m.wheel(SOOT, s*16, 37, -7, -6.8F, 3);
      m.glow(AMBER, s*16-1, 36, -7.25F, s*16+1, 38, -7);
    }
    m.drum(DEEP, 16, 0, 16, 32, 6);
    m.box(STEEL, -6, 13, 12, 6, 25, 21);
    m.wheel(IRON, 0, 40, 14, 23, 21);
    m.wheel(BRASS, 0, 40, 13, 14, 20);
    m.wheel(JADE, 0, 40, 12, 13, 18);
    m.wheel(SOOT, 0, 40, 11, 12, 16);
    m.wheel(IVORY, 0, 40, 10, 11, 9);
    float phase = time * (active ? .13F : .025F);
    for (int i = 0; i < 12; i++) {
      float a = i * TURN/12;
      float dx = cos(a), dy = sin(a);
      float reach = 7.7F + (active ? 1.8F*sin(phase) : 1);
      float end = a + .45F + .1F*sin(phase);
      m.beam((i & 1) == 0 ? BRASS : COPPER, 15*dx, 40+15*dy, 10,
          reach*cos(end), 40+reach*sin(end), 10, 2.7F);
      m.wheel(GOLD, 15*dx, 40+15*dy, 8.5F, 12, 1.1F);
      float r = 17, x = r*dx, y = 40+r*dy;
      m.glow(i % 3 == 0 ? IVORY : AMBER, x-.55F, y-.55F, 11.6F, x+.55F, y+.55F, 12);
    }
    float gaze = 2.1F*sin(phase);
    m.wheel(DEEP, gaze, 40, 9.4F, 10, 5);
    m.wheel(SOOT, gaze, 40, 8.75F, 9.4F, 3.2F);
    m.glow(active ? IVORY : AMBER, gaze-.8F, 37.5F, 8.5F, gaze+.8F, 42.5F, 8.75F);
    m.glow(IVORY, gaze-2.4F, 41, 8.4F, gaze-1.2F, 42.2F, 8.75F);
    // Brow over the open work tray.
    m.box(IRON, -6, 54, -5, 6, 61, 15);
    m.box(GOLD, -7, 54, -6, 7, 55, 9);
    m.drum(JADE, 0, 1, 50, 54, 5);
    m.drum(BRASS, 0, 1, 48, 50, 4);
  }

  /** Two suspended facets wind opposite ways inside tall horned resonators. */
  private static void influence(WorkshopGeometry m, float time, boolean active) {
    footing(m, 0, 16, 79, 15, COPPER);
    for (int s = -1; s <= 1; s += 2) {
      float x = s*32;
      int enamel = s < 0 ? 0x882f24 : 0x50376d;
      int light = s < 0 ? EMBER : VIOLET;
      footing(m, s*24, 0, 31, 15, enamel);
      m.drum(BRASS, s*16, 0, 13, 16, 7);
      m.drum(IRON, s*16, 16, 13, 31, 7);
      m.drum(enamel, s*16, 16, 31, 46, 6);
      m.drum(GOLD, s*16, 16, 46, 49, 7);
      m.box(SOOT, s*22-13, 49, 11, s*22+13, 56, 21);
      m.box(BRASS, s*22-12, 56, 12, s*22+12, 58, 20);
      m.wheel(GOLD, s*15, 54, 9.5F, 13, 6);
      m.wheel(IRON, s*15, 54, 9, 9.5F, 5);
      m.glow(light, s*15-1, 51, 8.5F, s*15+1, 57, 9);
      m.glow(light, s*15-3, 53, 8.45F, s*15+3, 55, 9);
      m.beam(BRASS, s*16, 28, 14, x, 17, 11, 4);
      pedestal(m, x, 0, 13, 7.5F, enamel);
      m.drum(SOOT, x, 0, 20, 24, 5);
      m.drum(GOLD, x, 0, 24, 25, 6);
      m.beam(IRON, x, 13, 17, x, 55, 17, 9);
      for (int i = 0; i < 3; i++) {
        float y = 18+i*13;
        m.drum(enamel, x, 16, y, y+5, 7);
        m.drum(GOLD, x, 16, y+5, y+6, 7);
      }
      m.beam(BRASS, x, 48, 17, x, 57, 1, 5);
      m.drum(IRON, x, 0, 52, 58, 7.5F);
      m.drum(enamel, x, 0, 58, 61, 6);
      m.drum(GOLD, x, 0, 61, 63, 3.5F);
      m.drum(COPPER, x, 0, 49, 52, 4);
      float a = time*(active ? .17F : .038F)*s;
      float h = 37 + 1.8F*sin(a);
      for (int i = -3; i <= 3; i++) {
        float r = 5.5F - Math.abs(i)*1.35F;
        m.drum(i == 0 ? GOLD : enamel, x, 0, h+i*2, h+i*2+2, r);
      }
      // Floating runes orbit each filter behind two bowed retaining bands.
      for (int j = 0; j < 8; j++) {
        float p = a + j*TURN/8, u = x+6.4F*sin(p), v = 6.4F*cos(p);
        float y = h+5*sin(p+s);
        m.glow(light, u-.65F, y-1, v-.65F, u+.65F, y+1, v+.65F);
      }
      m.glow(light, x-1, 25, -1, x+1, 49, 1);
      for (int side = -1; side <= 1; side += 2) {
        float edge = x+side*6;
        m.beam(BRASS, x+side*3, 24, 0, edge, 35, 0, 1.75F);
        m.beam(BRASS, edge, 35, 0, x+side*4, 53, 0, 1.75F);
      }
    }
    m.drum(IRON, 16, 0, 16, 32, 5.5F);
  }

  /** An ossuary-shaped pressure vessel with a pulsing sculk heart and grasping feelers. */
  private static void cage(WorkshopGeometry m, float time, boolean active) {
    footing(m, 0, 16, 79, 15, ABYSS);
    float beat = .5F+.5F*sin(time*(active ? .32F : .07F));
    m.box(ABYSS, -19, 13, 12, 19, 53, 22);
    m.wheel(IRON, 0, 33, 11.5F, 20, 15);
    m.wheel(DEEP, 0, 33, 10, 11.5F, 12);
    m.wheel(JADE, 0, 33, 9, 10, 7+2*beat);
    m.glow(SOUL, -2, 28-2*beat, 8.5F, 2, 38+2*beat, 9);
    m.glow(SOUL, -5-2*beat, 31, 8.6F, 5+2*beat, 35, 9);
    for (int s = -1; s <= 1; s += 2) {
      float x = s*32;
      footing(m, s*24, 0, 31, 15, ABYSS);
      pedestal(m, x, 0, 13, 7.6F, DEEP);
      m.drum(ABYSS, x, 0, 20, 49, 6.5F);
      m.drum(STEEL, x, 0, 47, 51, 7.5F);
      m.beam(DEEP, x, 14, 17, x, 45, 17, 10);
      m.beam(BRASS, x, 40, 17, s*20, 45, 17, 4);
      m.beam(BRASS, s*20, 45, 17, s*16, 54, 17, 4);
      for (int i = 0; i < 4; i++) {
        float y = 20 + 7*i;
        m.drum(JADE, x, 0, y, y+1.75F, 7);
        m.glow(i == (int)(time*.12F)%4 ? 0xb9fff1 : SOUL, x-1.5F, y+2, -6.9F, x+1.5F, y+5, -5);
        // Rows of crooked ivory ribs advance alternately towards the heart.
        float dx = s*(9+2*sin(i+time*.09F));
        m.beam(IVORY, s*27, y+2, 14, s*18, y+6, 11, 3);
        m.beam(IVORY, s*18, y+6, 11, dx, y+3, 10, 2.5F);
        m.beam(BRASS, dx, y+3, 10, dx-s*2, y, 10, 1.8F);
      }
      m.beam(IRON, x, 50, 0, s*20, 59, 0, 7);
      m.beam(IVORY, x, 50, 0, s*36, 59, -3, 3);
      m.beam(GOLD, s*36, 59, -3, s*35, 62, -3, 2);
      m.beam(JADE, s*16, 52, 0, s*10, 58, 0, 6);
      m.box(IRON, s*16-4, 48, -4, s*16+4, 58, 4);
      // Paired sockets retract toward the skull when the heartbeat accelerates.
      float eye = s*(5.5F + beat);
      m.wheel(SOOT, eye, 55, -7, -4, 4);
      m.glow(SOUL, eye-1.25F, 53, -7.2F, eye+1.25F, 57, -7);
      for (int i = 0; i < 2; i++) {
        float y = 48+i*2;
        m.box(IVORY, s*(3+3*i)-1, y, -6, s*(3+3*i)+1, 53, -4);
      }
    }
    m.box(DEEP, -13, 48, -5, 13, 61, 14);
    m.box(IRON, -10, 61, -3, 10, 63, 10);
    m.beam(IRON, 16, 33, 0, 16, 50, 0, 6);
    m.wheel(GOLD, 0, 59, -6, -4, 3.5F);
    m.wheel(DEEP, 0, 59, -6.4F, -6, 2.5F);
    m.glow(SOUL, -1, 58, -6.6F, 1, 60, -6.4F);
  }

  private WorkshopSpecialty() {}
}
