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

    // Small overlapping tufts on the two broad faces travel with the
    // silk. Each catches a little light along the edge of the next fold.
    for (int side = -1; side <= 1; side += 2) {
      for (int i = 0; i < 4; i++) {
        float x = .45F + i*.68F;
        float end = Math.min(x+1.12F,pad-.04F);
        if (end <= x) break;
        float y = (1.62F-i*.9F)*radius;
        float a = side < 0 ? -end : x, b = side < 0 ? -x : end;
        float z = (3.76F + (i%2)*.04F)*radius;
        m.box(0xe3edf7,a,y-.86F*radius,-z,b,y,-3.57F*radius);
        m.box(0xecf4ff,a,-y,3.57F*radius,b,.86F*radius-y,z);
      }
    }

    // Tie a small stepped knot into the last fold. Keep the two cool
    // stitches and the amber center close to the surface as it turns.
    float seal = p.cover() < 1 ? 0 : 1 - SpindlePose.ease(p.tick(),77,85)
        + SpindlePose.ease(p.tick(),135,142);
    if (seal <= .01F) return;
    m.material("quartz_block_top");
    float z = -3.65F-.29F*seal;
    for (int side = -1; side <= 1; side += 2) {
      float a = side < 0 ? -1.54F : .53F;
      m.box(0x426578,a*seal,-.46F*seal,z,(a+1.01F)*seal,.48F*seal,-3.56F);
      m.glow(0x78d6d3,(a+.14F)*seal,-.22F*seal,z-.06F*seal,
          (a+.89F)*seal,.41F*seal,z+.14F);
    }
    m.box(0x375265,-.68F*seal,-.94F*seal,z-.08F*seal,.68F*seal,.98F*seal,-3.6F);
    m.glow(0xd4a555,-.48F*seal,-.53F*seal,z-.21F*seal,.48F*seal,.57F*seal,z);
    m.glow(0xffebac,-.44F*seal,.13F*seal,z-.24F*seal,.11F*seal,.54F*seal,z-.16F*seal);
  }
}
