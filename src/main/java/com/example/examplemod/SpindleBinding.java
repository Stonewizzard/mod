package com.example.examplemod;

/** Silk in the rotating tool's local frame. The center builds up first.
 * The workshop and its attackable output share one visible package. */
public final class SpindleBinding {
  private SpindleBinding() {}

  // Distance from the spindle axis to the rotating front face at a given
  // winding position. The middle has two overlapping rectangular sections.
  static float depth(SpindlePose p, float x) {
    double angle = Math.toRadians(p.spin());
    float s = Math.abs((float)Math.sin(angle)), c = Math.abs((float)Math.cos(angle));
    if (x > 5.5F) return Math.min(1.75F/s,1.8F/c);
    if (x > 3.5F) return Math.min(2.9F/s,2.8F/c);
    float radius = Math.min(1,.26F+3.15F*p.cover());
    float front = Math.min(3.75F/s,3F/c);
    if (x <= 3.36F) front = Math.max(front,Math.min(2.65F/s,3.65F/c));
    return radius*front;
  }

  public static void draw(WorkshopGeometry m, SpindlePose p) {
    float length = 7*p.cover();
    if (length < .01F) return;
    float radius = Math.min(1,.26F+length*.45F);
    m.material("workshop/spindle_wrap");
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
  }
}
