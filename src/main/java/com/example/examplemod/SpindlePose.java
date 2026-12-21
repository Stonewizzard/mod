package com.example.examplemod;

/** Shared repair motion for the Hollow's legs, held tool, silk and collision boxes. */
public record SpindlePose(float tick, float reach, float grip, float lift, float stitch,
                          float wind, float pull, float cover) {
  public static final int DURATION = 180;
  private static final int WRIST_START = SpindleWeave.FIRST - 2;

  public static boolean appliesTo(WorkshopKind kind, int layout, int design) {
    return kind == WorkshopKind.ARRAY && layout == WorkshopPattern.SPINDLE && design == 1;
  }

  public static SpindlePose sample(float progress) {
    return sample(progress,false);
  }

  public static SpindlePose sample(float progress, boolean wrapped) {
    float t = progress * DURATION;
    // Keep the package in the hooks until its flat underside meets the bed.
    float reach = ease(t,wrapped ? 3 : 0,8) - ease(t,165,174);
    float grip = ease(t,5,10) - ease(t,161,167);
    float raised = ease(t,11,22) - ease(t,148,160);
    float stitch = ease(t,10,17) - ease(t,142,149);
    float wind = Math.clamp((t - SpindleWeave.FIRST) / SpindleWeave.DURATION, 0F, 1F);
    float pull = ease(t,78,84) - ease(t,84,91) + ease(t,136,142) - ease(t,142,148);
    float lift = 7.25F*raised + .55F*stroke(wind) - 1.1F*pull;
    return new SpindlePose(t,reach,grip,lift,stitch,wind,pull,wrapped ? 1 : ease(t,86,126));
  }

  private static float stroke(float wind) {
    return wind <= 0 || wind >= 1 ? 0 : (float)Math.sin(6 * Math.PI * wind);
  }

  // Give the wrists a two-tick lead on the tool's turn.
  float drive() {
    return stroke(Math.clamp((tick-WRIST_START)/SpindleWeave.DURATION, 0F, 1F));
  }

  float winding() {
    int end = WRIST_START + SpindleWeave.DURATION;
    return ease(tick,WRIST_START-4,WRIST_START) - ease(tick,end,end+4);
  }

  float tug(int side) {
    return Math.max(0, side*drive()) + pull;
  }

  float spread(int side, boolean rear) {
    float t = tick - (side > 0 ? 1 : 0);
    float brace = ease(t,0,7) - ease(tick + (side > 0 ? 1 : 0),169,177);
    float weight = ease(t,10,22) - ease(tick + (side > 0 ? 1 : 0),148,160);
    float shift = side * (stroke(wind) + pull);
    return rear ? .7F*brace + 1.4F*weight - .55F*shift
                : 4.5F*brace - 2.75F*weight + 1.45F*shift;
  }

  static float ease(float tick, int start, int end) {
    float u = Math.clamp((tick - start) / (end - start), 0F, 1F);
    return u * u * (3 - 2 * u);
  }

  // At scale 10 and 30 degrees, the drill bit ends 6½ sprite rows below
  // the pivot. Include half the thickness of the tilted item in its reach.
  private static final float HALF_ROW = 10F / 32 * (float)Math.cos(Math.toRadians(30));
  private static final float TIP_DEPTH = 13 * HALF_ROW + 10F / 64;

  public float toolY() {
    float bed = 1 - ease(tick,11,22) + ease(tick,148,160);
    // Keep both hooks with the bare tool until it clears the top face at Y=15.
    float pickup = (1-cover) * (1-ease(tick,11,22));
    return 17 + lift + 1.75F*cover*bed + (TIP_DEPTH-2)*pickup;
  }
  // The longer handles extend another half row. Settle them into the grip
  // during the rise, before the first silk strand.
  public float handleOffset() {
    return HALF_ROW * (1-cover) * (1-ease(tick,11,16));
  }

  public float toolZ() { return .1F*lift; }

  // Swing the loaded tool level, then turn it about the long axis of the bundle.
  public float roll() {
    float turns = wind*3;
    int whole = (int)turns;
    float roll = 2*lift + 120*(whole + ease(turns-whole,0,1));
    return roll + (405-roll)*ease(tick,76,86);
  }
  public float tilt() { return 30*(1-ease(tick,76,86)); }
  public float spin() { return 1080*ease(tick,86,128) + 360*ease(tick,126,141); }

  // The hooks move apart with the advancing ends of the silk. Open out
  // before lowering around an existing cocoon or rising clear of a new one.
  float grasp() { return cover*(5.2F + 1.5F*cover); }
  // As soon as the central wrap can bear the load, slide the rear hook
  // onto its far face. Leave the exposed drill bit room to turn, then
  // return to the spindle axis as the narrow end closes around it.
  float hookBack() {
    return 2.55F*(ease(100*cover,8,22) - ease(100*cover,63,83));
  }
  float splay() { return cover*(ease(tick,0,3) - ease(tick,174,178)); }
  float jawY() { return toolY() + (24.5F-toolY())*(1-reach); }
  float headY() { return 32 - 6*reach + lift + 1.5F*stitch - 1.75F*pull; }
}
