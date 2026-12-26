package com.example.examplemod;

import static com.example.examplemod.GuardianFoundryModel.ease;
import static com.example.examplemod.IronPressModel.STARS;
import static com.example.examplemod.WorkshopProcess.DISTILL;
import static com.example.examplemod.WorkshopProcess.INFUSE;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;

/** Moonfall's lights and the two real item poses share a clock. Age zero is
 * the instant a measure docks with (or leaves) its socket, in game ticks. */
public record MoonfallMotion(int phase, int stored, int units, float first, float spacing,
    int lit, float donorY, float donorSize, float targetY, float targetZ, float reach, float impact) {
  private static final int AT_PENDANT = 18, RELEASE_SPACING = 7;
  static final int FALL_END = AT_PENDANT + 14;
  private static final int VIOLET = 0x966aff, ICE = 0x83ffff, GOLD = 0xffde74, WHITE = 0xffffff;

  /** A renderer may miss the idle frame between two batches. Reuse a roll lookup
   * only for the same synced item data and dial setting, even in the same phase. */
  public static final class Batch {
    private CustomData rolls;
    private int phase, choice, units;

    public int signedUnits(WorkshopProcess p) {
      var data = switch (p.phase) {
        case DISTILL -> p.donor.get(DataComponents.CUSTOM_DATA);
        case INFUSE -> p.target.get(DataComponents.CUSTOM_DATA);
        default -> null;
      };
      if (rolls != data || phase != p.phase || choice != p.choice) {
        rolls = data;
        phase = p.phase;
        choice = p.choice;
        units = switch (phase) {
          case DISTILL -> p.yieldUnits();
          case INFUSE -> -p.infusionCost();
          default -> 0;
        };
      }
      return units;
    }
  }

  private static int firstRelease(int units) { return 12 - 3*units; }

  // Share the socket release schedule with the server's integer countdown.
  static int landingIndex(int tick, int units) {
    for (int i = 0; i < units; i++)
      if (tick == firstRelease(units) + RELEASE_SPACING*i + FALL_END) return i;
    return -1;
  }

  float age(int i) { return first - spacing * i; }

  public boolean finishing() {
    return phase == INFUSE && units > 0 && age(units - 1) >= FALL_END;
  }

  public static MoonfallMotion sample(int phase, float progress, int stored, int units) {
    boolean filling = phase == DISTILL;
    // Bound visual paths to physical sockets even for an inconsistent saved batch.
    stored = Math.clamp(stored, 0, STARS.size());
    units = Math.clamp(units, 0, filling ? STARS.size() - stored : phase == INFUSE ? stored : 0);
    float tick = progress * (filling ? 80 : 60);
    // Lead with the first measure earlier for larger batches. Three arrive at
    // ticks 58, 67, 76 or leave at 3, 10, 17. The final drop lands at tick 49.
    float spacing = filling ? 9 : RELEASE_SPACING;
    float first = tick - (filling ? 73 - 5*units : firstRelease(units));
    int lit = stored;
    float drawn = 0, impact = 0;
    for (int i = 0; i < units; i++) {
      float age = first - spacing * i;
      if (age >= 0) lit += filling ? 1 : -1;
      if (filling) drawn += ease(age, -44, -37);
      else impact = Math.max(impact, ease(age, FALL_END-1, FALL_END) - ease(age, FALL_END, FALL_END+5));
    }
    float remaining = units == 0 ? 1 : 1 - drawn/units;
    float lift = filling ? ease(tick, 2, 15) : 0;
    float forward = phase == INFUSE ? ease(tick, 6, 23) - ease(tick, 51, 60) : 0;
    float reach = ease(forward, .78F, 1);
    return new MoonfallMotion(phase, stored, units, first, spacing, lit,
        30 + 5*lift + 7*(1-remaining), 13*remaining,
        20 + 1.4F*reach - 1.3F*impact, -7*forward, reach, impact);
  }

  public void draw(WorkshopGeometry g, IronPressModel.Pose pose) {
    g.material("workshop/moon_lit");
    for (int i = 0; i < lit; i++) {
      var s = STARS.get(i);
      int x = s.x(), y = s.y(), z = s.front();
      g.glow(0xffffff, x-2,y-2,z-1, x+2,y+2,z);
    }
    if (units == 0) return;
    Point heart = new Point(1, 61 - 6*pose.descent(), -13);
    for (int i = 0; i < units; i++) {
      float a = age(i);
      int index = phase == DISTILL ? stored + i : stored - 1 - i;
      if (phase == DISTILL) {
        extract(g, pose, a, heart);
        arc(g, index, heart, 1 + a/21, 1);
        flare(g, socket(index), a);
      } else {
        arc(g, index, heart, 1 - a/AT_PENDANT, -1);
        rain(g, heart, a - AT_PENDANT, i == units - 1);
      }
    }
  }

  private record Point(float x, float y, float z) {
    Point to(Point p, float f) {
      return new Point(x+(p.x-x)*f, y+(p.y-y)*f, z+(p.z-z)*f);
    }

    // At the crown the crescent slopes back into a shallower row of blocks.
    float depth(float offset) {
      float d = z + offset;
      return d + (-7.4F + .25F*offset - d)*ease(y,73,76);
    }

    void cube(WorkshopGeometry g, int color, float r) {
      g.glow(color, x-r,y-r,depth(-r), x+r,y+r,depth(r));
    }
  }

  private static Point socket(int i) {
    var s = STARS.get(i);
    return new Point(s.x(), s.y(), s.front()-1);
  }

  // Light climbs into the tray lens, runs down the barrel and refracts off the lower horn.
  private void extract(WorkshopGeometry g, IronPressModel.Pose pose, float a, Point heart) {
    if (a < -44 || a >= -15) return;
    Point lens = new Point(63,42,-3);
    if (a < -37) {
      float u = ease(a,-44,-37);
      Point source = new Point(63, donorY, 0);
      jewel(g, source.to(lens,u), .55F + .45F*u);
      float side = (1-u)*donorSize*.55F;
      float y = donorY + (42-donorY)*u;
      new Point(63-side,y,-2).cube(g,GOLD,.8F);
      new Point(63+side,y,-2).cube(g,GOLD,.8F);
    } else if (a < -21) {
      double angle = Math.toRadians(pose.sight());
      // Trace the visible side of the optic. Skirt the projecting fork before
      // meeting the moving eyepiece at its front edge, then turn at the horn.
      Point collar = new Point(61,52,-11), fork = new Point(45,52.5F,-18);
      Point rim = new Point(39,49,-15);
      Point eye = new Point(63-38*(float)Math.cos(angle),60+38*(float)Math.sin(angle),-2);
      flare(g, lens, a+37);
      flare(g, fork, a+33.5F);
      Point horn = new Point(24.5F,45,1);
      for (int j = 0; j < 6; j++) {
        float u = a + 30 - .65F*j;
        if (u < -7) break;
        Point p = u < -5.5F ? lens.to(collar,(u+7)/1.5F)
            : u < -3.5F ? collar.to(fork,(u+5.5F)/2)
            : u < -2.5F ? fork.to(rim,u+3.5F)
            : u < 0 ? rim.to(eye,(u+2.5F)/2.5F)
            : u < 2 ? eye.to(horn,u/2)
            : u < 4 ? horn.to(new Point(21,51,-6),(u-2)/2)
            : u < 6 ? new Point(21,51,-6).to(new Point(16,57,-13),(u-4)/2)
            : new Point(16,57,-13).to(heart,(u-6)/3);
        trail(g, p, j);
      }
    }
    flare(g,heart,a+21);
  }

  // Skim the inner rim in either direction, stepping out into the final socket only at the end.
  private static Point rim(int i) {
    var s = STARS.get(i);
    // Stay left of the hanging cable at the top.
    float x = i == STARS.size()-1 ? -4.5F : 1 + .76F*(s.x()-1);
    return new Point(x, 60 + .75F*(s.y()-60), -13);
  }

  private static Point along(int index, Point heart, float u) {
    float steps = Math.abs(index - 6.5F);
    float v = u * (4 + steps);
    if (v < 3) return heart.to(rim(6).to(rim(7), .5F), v/3);
    if (v >= 3 + steps) return rim(index).to(socket(index), v-3-steps);
    float slot = 6.5F + Math.copySign(v-3, index-6.5F);
    int lo = Math.min(STARS.size()-2, (int)slot);
    return rim(lo).to(rim(lo+1), slot-lo);
  }

  private static void arc(WorkshopGeometry g, int index, Point heart, float u, int direction) {
    if (u < 0 || u > 1 || (direction < 0 && u == 0)) return;
    for (int j = 0; j < 6; j++) {
      float v = u - direction*.036F*j;
      if (v < 0 || v > 1) break;
      trail(g, along(index,heart,v), j);
    }
  }

  private static void trail(WorkshopGeometry g, Point p, int j) {
    if (j == 0) jewel(g,p,1);
    else p.cube(g, j == 1 ? WHITE : j == 4 ? GOLD : VIOLET, 1.75F-.2F*j);
  }

  // Echo the four points of the pendant. Stagger the facets in depth so the
  // white core stays visible from both sides, even over the pale crescent.
  private static void jewel(WorkshopGeometry g, Point p, float r) {
    float x = p.x, y = p.y;
    g.glow(ICE,x-r,y-4*r,p.depth(-r), x+r,y+4*r,p.depth(r));
    g.glow(ICE,x-3*r,y-r,p.depth(-.9F*r), x+3*r,y+r,p.depth(.9F*r));
    p.cube(g,VIOLET,1.65F*r);
    g.glow(WHITE,x-r,y-2.5F*r,p.depth(-1.8F*r), x+r,y+2.5F*r,p.depth(1.8F*r));
    g.glow(WHITE,x-2*r,y-r,p.depth(-1.9F*r), x+2*r,y+r,p.depth(1.9F*r));
  }

  private static void flare(WorkshopGeometry g, Point p, float age) {
    if (age < 0 || age >= 6) return;
    float u = age/6, r = 1.25F*(1-u);
    for (int i = 0; i < 4; i++) {
      float x = (i%2 == 0 ? 1 : -1)*(2 + 3*u);
      float y = (i < 2 ? 1 : -1)*(2 + 3*u);
      new Point(p.x+x,p.y+y,p.z-1).cube(g, i%3 == 0 ? GOLD : WHITE, r);
    }
  }

  // The point of the pendant sheds a drop over the lip of the lower crescent.
  // Keep the tail on the same path as the head, clear of the second socket.
  private Point drop(Point heart, float t) {
    float u = Math.clamp((t-4)/8,0F,1F);
    float y = heart.y - 14*ease(t,0,4);
    return new Point(1-u, y+(targetY-y)*u*u, -13+(targetZ+13)*ease(u,.78F,1));
  }

  private void rain(WorkshopGeometry g, Point heart, float t, boolean last) {
    if (t < 0 || t >= 22) return;
    flare(g,heart,t);
    if (t < 14) {
      Point p = drop(heart,t);
      if (t < 4) {
        jewel(g,p,1);
        return;
      }
      // A tapered neck, a bright belly and a highlight on the falling bead.
      float r = 1 - .72F*ease(t,12,14);
      float x = p.x, y = p.y, z = p.z;
      drop(heart,t-1.5F).cube(g,WHITE,.6F*r);
      g.glow(ICE,x-.6F*r,y+2*r,z-.6F*r, x+.6F*r,y+3.8F*r,z+.6F*r);
      g.glow(ICE,x-1.3F*r,y+r,z-r, x+1.3F*r,y+2*r,z+r);
      g.glow(VIOLET,x-2*r,y-r,z-1.2F*r, x+2*r,y+r,z+1.2F*r);
      g.glow(ICE,x-1.2F*r,y-r,z-1.6F*r, x+1.2F*r,y+r,z+1.6F*r);
      g.glow(VIOLET,x-r,y-1.9F*r,z-r, x+r,y-r,z+r);
      g.glow(WHITE,x-r,y-.3F*r,z-1.7F*r, x+.2F*r,y+.9F*r,z-1.6F*r);
      return;
    }
    float f = (t-14)/8;
    if (f < 1) {
      for (int i = 0; i < 8; i++) {
        double a = i*Math.PI/4;
        float x = (float)Math.cos(a), z = (float)Math.sin(a);
        float h = 20 - 4*f + (i%2 == 0 ? 22 : 13)*f*(1-f);
        new Point(7*x*f,h,-7+5*z*f).cube(g, i%2 == 0 ? ICE : GOLD, 1.2F*(1-f));
        // A wave expands across the water from its near edge.
        float d = 1 + 5*f, cx = x*d, cz = -6 + d*(1+z);
        g.glow(i%2 == 0 ? WHITE : ICE, cx-1,16,cz-1, cx+1,16.6F,cz+1);
      }
    }
    if (last && t > 14) {
      float shine = ease(t,14,17) - ease(t,18,22);
      jewel(g,new Point(-6,21+5*f,-8),.7F*shine);
      jewel(g,new Point(6,19+5*f,-8),.55F*shine);
    }
  }
}
