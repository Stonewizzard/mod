package com.example.examplemod;

import static com.example.examplemod.GuardianFoundryModel.ease;

/** One press cycle in model pixels. Positive Z runs from the open loading
 * surface into the forge. Only the rear section of the anvil is under the die. */
public record CinderstampMotion(float tick, float targetY, float targetZ, float targetTilt,
    float donorY, float donorZ, float donorTilt, float donorSize, float dieY, float squeeze) {
  static final int FIRST = 29, SECOND = 38;
  private static final int SPLIT = 21;
  private static final float BED = 16, SIZE = 10, CONTACT = BED + SIZE/16;
  private static final int HOT = 0xffed93, FIRE = 0xff8626, RED = 0xff4124;

  public float targetSize() { return SIZE; }

  public static CinderstampMotion sample(float progress, int choice) {
    boolean split = choice == 16;
    float t = progress*50;
    // Tip the real stack down onto its broad face before sliding it under the
    // press. The second feed is possible only after the first blow has lifted.
    float flat = split ? ease(t,1,10) - ease(t,39,49) : ease(t,8,19) - ease(t,44,50);
    float tilt = 30 + 60*flat;
    float z = split ? 12*(ease(t,10,16) - ease(t,32,40))
        : 10.5F*ease(t,22,27) + 3*ease(t,31,35) - 13.5F*ease(t,41,46);
    float y = BED + halfHeight(SIZE,tilt) - (halfHeight(SIZE,30)-4)*(1-flat);
    // Keep the donor's upper edge above the rim as the flow starts. Its lower
    // edge stays in the melt while the face shrinks down to the surface.
    float dip = ease(t,3,10);
    float size = 9*(1-ease(t,9,14));
    float left = 1-dip;
    float pitch = split ? 30 + 60*dip : 45 - 15*left*left*left;
    float level = split ? 29 + halfHeight(size,pitch) + (3-halfHeight(9,30))*left
        : 29 + (3-.5F*dip)*(size/9);
    float squeeze = split ? ease(t,5,20) - ease(t,24,42)
        : ease(t,0,10) - ease(t,12,22) + ease(t,23,FIRST) - ease(t,FIRST+1,35)
          + ease(t,35,SECOND) - ease(t,SECOND+2,49);
    return new CinderstampMotion(t,y,z,tilt,level,.75F*dip,pitch,size,stroke(t,split),squeeze);
  }

  // A FIXED generated item has a depth of one texel on a sixteen-texel face.
  private static float halfHeight(float size, float tilt) {
    double a = Math.toRadians(tilt);
    return (float)(size*(.5*Math.cos(a) + Math.sin(a)/32));
  }

  // Take up the slack slowly, then accelerate into contact. Leave a short
  // dwell before the return so the press never appears to bounce off air.
  private static float stroke(float t, boolean split) {
    if (split) {
      if (t < 16) return 31 + 4*ease(t,4,16);
      if (t < SPLIT) return fall(35,(t-16)/5);
      return CONTACT + (31-CONTACT)*ease(t,24,33);
    }
    if (t < 25) return 31 + 4*ease(t,16,25);
    if (t < FIRST) return fall(35,(t-25)/4);
    if (t < 35) return CONTACT + (29-CONTACT)*ease(t,FIRST+1,35);
    if (t < SECOND) return fall(29,(t-35)/3);
    return CONTACT + (31-CONTACT)*ease(t,SECOND+2,47);
  }

  private static float fall(float from, float fraction) {
    return from - (from-CONTACT)*fraction*fraction;
  }

  /** The bright metal and flying scale never add collision boxes or mask the key. */
  void draw(WorkshopGeometry g, int choice, int mark) {
    g.material("white_concrete");
    if (choice == 16) {
      // An empty crucible means removal. Eject the broken red piece towards
      // the waste channel instead of bringing in a fresh charge.
      float age = tick-SPLIT;
      shower(g,age,RED,true);
      if (age >= 0 && age < 12) {
        float u = age/12;
        float x = -4-14*u, y = 17+35*u*(1-u), z = 8-7*u;
        ember(g,RED,x,y,z,1.65F-.8F*u);
        ember(g,0x72212a,x+2*u,y+u,z+u,1.23F-u);
      }
      return;
    }
    heat(g);
    shower(g,tick-FIRST,FIRE,false);
    shower(g,tick-SECOND,mark,true);
  }

  private static void ember(WorkshopGeometry g, int color, float x, float y, float z, float r) {
    g.luminousEffect(color, x-r,y-r,z-r, x+r,y+r,z+r);
  }

  // The face catches the light once as it turns back towards the operator.
  public float sheen() {
    return .85F*(ease(tick,42,46) - ease(tick,46,50));
  }

  private void heat(WorkshopGeometry g) {
    // Flecks lift off the donor at the far shoulders of the cup. Leave
    // the narrow strip of the bridge above the front rim in view.
    for (int i=0; i<10; i++) {
      float u = (tick-5-i*.7F)/8;
      if (u < 0 || u >= 1) continue;
      float x = -48+(i%2==0 ? 1 : -1)*(4.25F+3*u);
      ember(g,i%3==1 ? HOT : FIRE,x,30+(34+5*(i%3))*u*(1-u),3.5F+.4F*(i%3),.75F*(1-u));
    }
    // Follow the existing channel, including its lip and vertical face.
    // Each trailing fleck runs into the same bead as the anvil feeds.
    for (int i=0; i<9; i++) {
      float t = tick - .39F*i;
      if (t < 9 || t >= 21) continue;
      float x, y, z;
      if (t < 14) {
        x = -48 + 4.8F*(t-9);
        y = 29.5F + 2.25F*ease(t,9,10.2F);
        z = 0;
      } else if (t < 17) {
        float u = (t-14)/3;
        x = -24;
        y = 31.75F - 15*u*u;
        z = -2.5F*ease(u,0,.65F);
      } else {
        float u = (t-17)/4;
        x = -24*(1-u);
        y = 16.75F + .25F*u;
        z = -2.5F + 2.5F*ease(u,0,.36F) + targetZ*ease(u,.5F,1);
      }
      float r = 1.36F-.105F*i;
      // Raise a crest above each rail, anchored to the melt at y=31
      // and y=16. Let it subside before feeding the original bead.
      float crest = ease(t,10,11) - ease(t,14,14.75F)
          + ease(t,16.5F,17) - ease(t,19,20);
      // Submerge the base slightly by radius so neighbours do not
      // overlap on the same plane where they enter the channel.
      float toSurface = t >= 17 ? y-16 : .75F;
      float depth = Math.max(.55F*r, crest*(toSurface + r/16));
      g.luminousEffect(i%3==0 ? HOT : i%2==0 ? 0xffbd27 : FIRE,
          x-r,y-depth,z-1.25F*r, x+r,y+(.55F+1.35F*crest)*r,z+1.25F*r);
    }
    // The bead rides on the item. Flatten it into the face at impact.
    if (tick >= 21 && tick < FIRST) {
      float h = .75F*(1-ease(tick,FIRST-1,FIRST));
      g.luminousEffect(HOT,-1.14F,CONTACT,targetZ-1,1.14F,CONTACT+h,targetZ+1);
    }
  }

  private static void shower(WorkshopGeometry g, float age, int accent, boolean heavy) {
    if (age < 0 || age > 11) return;
    // Keep the center open at impact. The hot seam breaks into two fans
    // of flying scale, starting at the corners and trailing off in flight.
    if (age < 1.5F) {
      float w = 3*(1-age/1.5F);
      g.luminousEffect(HOT,-6,16.1F,7.65F,-6+w,CONTACT,8);
      g.luminousEffect(HOT,6-w,16.1F,7.65F,6,CONTACT,8);
    }
    for (int i=0; i<(heavy ? 16 : 10); i++) {
      float u = (age-.24F*(i%5))/(6 + i%5);
      if (u <= 0 || u >= 1) continue;
      float side = i%2 == 0 ? 1 : -1;
      float x = side*(4.9F-(i%5)*.79F + (2+(i*5)%8)*u);
      float y = 16.7F + u*(1-u)*(heavy ? 54 : 40)*(1-.13F*((i*3)%5));
      float z = 7.3F-(9+i%7)*u;
      int color = i%4<2 ? accent : i%4==2 ? HOT : FIRE;
      float r = (heavy ? .97F : .78F)*(1-u*u)*(1-.015F*i);
      ember(g,color,x,y,z,r);
    }
  }
}
