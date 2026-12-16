package com.example.examplemod;

/** Shared repair motion for the Hollow's jaws, held tool and collision boxes. */
public record SpindlePose(float tick, float reach, float grip, float lift, float stitch, float pull) {
  public static final int DURATION = 36;

  public static boolean appliesTo(WorkshopKind kind, int layout, int design) {
    return kind == WorkshopKind.ARRAY && layout == WorkshopPattern.SPINDLE && design == 1;
  }

  public static SpindlePose sample(float progress) {
    float t = progress * DURATION;
    // Seat the hooks before taking the weight. Set it down before spreading them again.
    float reach = ease(t, 0, 5) - ease(t, 30, 35);
    float grip = ease(t, 3, 7) - ease(t, 29, 33);
    float raised = ease(t, 8, 14) - ease(t, 22, 28);
    float stitch = ease(t, 13, 17) - ease(t, 20, 23);
    float pull = ease(t, 16, 19) - ease(t, 19, 22);
    return new SpindlePose(t, reach, grip, 6 * raised - .75F * pull, stitch, pull);
  }

  // The front knees fold on the way down. The opposite rear leg braces
  // as the tool comes up. Lead with one side, then reverse the lead to land.
  float spread(int side, boolean rear) {
    float t = tick - (side > 0 ? 1 : 0);
    float brace = ease(t, 0, 5) - ease(tick + (side > 0 ? 1 : 0), 30, 35);
    float weight = ease(t, 7, 14) - ease(tick + (side > 0 ? 1 : 0), 22, 29);
    return rear ? .7F*brace + 1.4F*weight - side*.55F*pull
                : 4.5F*brace - 3F*weight + side*1.25F*pull;
  }

  private static float ease(float tick, int start, int end) {
    float u = Math.clamp((tick - start) / (end - start), 0F, 1F);
    return u * u * (3 - 2 * u);
  }

  public float toolY() { return 17 + lift; }
  public float toolZ() { return -.4F * lift; }
  public float roll() { return 2 * lift - 21 * pull; }
  float jawY() { return toolY() + 7.5F * (1 - reach); }
  float headY() { return 32 - 6 * reach + lift - pull; }
}
