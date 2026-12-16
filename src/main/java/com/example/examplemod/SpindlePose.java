package com.example.examplemod;

/** Shared repair motion for the Hollow's legs, held tool, silk and collision boxes. */
public record SpindlePose(float tick, float reach, float grip, float lift, float stitch,
                          float wind, float pull) {
  public static final int DURATION = 120;
  private static final int WRIST_START = SpindleWeave.FIRST - 2;

  public static boolean appliesTo(WorkshopKind kind, int layout, int design) {
    return kind == WorkshopKind.ARRAY && layout == WorkshopPattern.SPINDLE && design == 1;
  }

  public static SpindlePose sample(float progress) {
    float t = progress * DURATION;
    // Seat both hooks before lifting. Leave time after the last turn to tension
    // the web, bind the shaft and show the repaired tool before it lands.
    float reach = ease(t, 0, 7) - ease(t, 109, 117);
    float grip = ease(t, 4, 10) - ease(t, 106, 112);
    float raised = ease(t, 11, 22) - ease(t, 96, 104);
    float stitch = ease(t, 10, 17) - ease(t, 89, 95);
    float wind = Math.clamp((t - SpindleWeave.FIRST) / SpindleWeave.DURATION, 0F, 1F);
    float pull = ease(t, 78, 85) - ease(t, 85, 92);
    float lift = 7.25F*raised + .55F*stroke(wind) - 1.25F*pull;
    return new SpindlePose(t, reach, grip, lift, stitch, wind, pull);
  }

  // One hand-over-hand stroke for each revolution of the laying thread.
  private static float stroke(float wind) {
    return wind <= 0 || wind >= 1 ? 0 : (float)Math.sin(6 * Math.PI * wind);
  }

  // Give the wrists a two-tick lead on the tool's turn.
  float drive() {
    return stroke(Math.clamp((tick-WRIST_START)/SpindleWeave.DURATION, 0F, 1F));
  }

  // Center the two hooks on the pivot before the first stroke. Keep them
  // there for every pull so the moving tips never lose the handle.
  float winding() {
    int end = WRIST_START + SpindleWeave.DURATION;
    return ease(tick,WRIST_START-4,WRIST_START) - ease(tick,end,end+4);
  }

  float tug(int side) {
    return Math.max(0, side*drive()) + pull;
  }

  float spread(int side, boolean rear) {
    float t = tick - (side > 0 ? 1 : 0);
    float brace = ease(t, 0, 7) - ease(tick + (side > 0 ? 1 : 0), 109, 117);
    float weight = ease(t, 10, 22) - ease(tick + (side > 0 ? 1 : 0), 96, 105);
    float shift = side * (stroke(wind) + pull);
    return rear ? .7F*brace + 1.4F*weight - .55F*shift
                : 4.5F*brace - 2.75F*weight + 1.45F*shift;
  }

  static float ease(float tick, int start, int end) {
    float u = Math.clamp((tick - start) / (end - start), 0F, 1F);
    return u * u * (3 - 2 * u);
  }

  public float toolY() { return 17 + lift; }
  public float toolZ() {
    // Hold the tool behind the weaving plane, then offer it forward as the
    // web contracts. Leave the path of the two long arms clear.
    return .1F*lift - 5.45F*(ease(tick,82,92) - ease(tick,96,104));
  }
  public boolean charged() { return tick >= 80 && tick < 119; }
  public float roll() {
    // Turn the tool in three successive pulls, easing into each new purchase.
    float turns = wind*3;
    int whole = (int)turns;
    return 2*lift + 120*(whole + ease(turns-whole, 0, 1)) - 26*pull;
  }

  float jawY() { return toolY() + 7.5F * (1 - reach); }
  float headY() { return 32 - 6*reach + lift + 1.5F*stitch - 1.75F*pull; }
}
