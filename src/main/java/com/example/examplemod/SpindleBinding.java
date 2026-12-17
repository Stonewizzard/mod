package com.example.examplemod;

/** Silk in the rotating tool's local frame. The center builds up first.
 * The workshop and its attackable output share one visible package. */
public final class SpindleBinding {
  private SpindleBinding() {}

  public static void draw(WorkshopGeometry m, SpindlePose p) {
    float length = 7*p.cover();
    if (length < .01F) return;
    float radius = Math.min(1,.26F+length*.45F);
    m.material("workshop/repair_silk");
    // Broad flat underside, stepped shoulders and two pinched ends.
    float belly = Math.min(length,3.5F);
    m.box(0xffffff,-belly,-3.75F*radius,-3*radius,belly,3.75F*radius,3*radius);
    float pad = belly*.96F;
    m.box(0xffffff,-pad,-2.65F*radius,-3.65F*radius,pad,2.65F*radius,3.65F*radius);
    for (int s = -1; s <= 1; s += 2) {
      if (length > 3.5F) {
        float end = Math.min(5.5F,length);
        m.box(0xf9fbff,s<0?-end:3.5F,-2.9F,-2.8F,s<0?-3.5F:end,2.9F,2.8F);
      }
      if (length > 5.5F)
        m.box(0xffffff,s<0?-length:5.5F,-1.75F,-1.8F,s<0?-5.5F:length,1.75F,1.8F);
    }

    // Two pitched windings. Each loop stays seated on the four faces as
    // the tool rolls. The next loop appears at the advancing edge.
    for (int i = -2; i <= 2; i++) {
      float x = 2.1F*i;
      float amount = Math.clamp((length-Math.abs(x))/.95F,0,1);
      if (amount < .02F) continue;
      float r = (Math.abs(i) == 2 ? 2.88F : 3.7F)*radius;
      float w = .58F*amount, dx = .86F*amount;
      float bottom = Math.max(-r,-3.75F+w/2);
      m.beam(0xe1f2ff,x-dx,bottom,-r,x+dx,r,-r,w);
      m.beam(0xe1f2ff,x+dx,r,-r,x+dx,r,r,w);
      m.beam(0xe1f2ff,x+dx,r,r,x-dx,bottom,r,w);
      m.beam(0xe1f2ff,x-dx,bottom,r,x-dx,bottom,-r,w);
    }

    // The bright stitched seam distinguishes the output from the button.
    float seal = p.cover() < 1 ? 0 : 1 - SpindlePose.ease(p.tick(),77,85)
        + SpindlePose.ease(p.tick(),129,142);
    if (seal <= .01F) return;
    m.material("quartz_block_top");
    for (int i = -2; i <= 2; i++) {
      float x = i*1.22F, y = (i%2 == 0 ? -.5F : .5F)*seal;
      m.thread(0x66eeff,x-.61F,-y,-4.08F,x+.61F,y,-4.08F,.4F*seal);
    }
    m.glow(0xffdf83,-.68F*seal,-.65F*seal,-4.51F,.68F*seal,.65F*seal,-3.73F);
  }
}
