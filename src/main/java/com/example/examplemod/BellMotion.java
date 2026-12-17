package com.example.examplemod;

/** W5 swings in the fore/aft plane. The tongue pivots nine pixels below the main axle. */
public record BellMotion(float time, float angle, float relative) {
  static final float IMPACT = 3.0625F;
  static final float INTERVAL = 27 / 32F;
  public static final float AXLE = 72, SUSPENSION = 63;
  static final float LIMIT = 24;
  private static final float[] APEX = {21.5F, -16.8F, 11.9F, -7.24F, 3.75F, -1.38F, 0};

  public static BellMotion sample(float progress) {
    float t = progress * WorkshopProcess.BELL_TICKS / 20F;
    float v = t - IMPACT;
    if (v < 0) {
      float rock = -5.5F * smooth((t - .5F) / .84F) + 14.3F * smooth((t - 1.29F) / .87F);
      float trail = -.81F * rock + 3 * sin(t * 8) * pulse(t, 1.37F, .4F);
      float wind = clamp(1 + v / .87F);
      float swing = rock + (-26.2F - rock) * smooth(wind);
      trail += (14 - trail) * smooth((wind - .01F) / .51F);
      trail -= 38 * (1 - cos(Math.PI * .5 * clamp((wind - .48F) / .52F)));
      return new BellMotion(t, -swing * APEX[0] / 26.2F, -trail);
    }
    int i = (int)(v / INTERVAL);
    if (i >= APEX.length - 1) return new BellMotion(t, 0, 0);
    float u = v / INTERVAL - i;
    float swing = APEX[i] + (APEX[i+1] - APEX[i]) * (1 - cos(Math.PI * u)) / 2;
    float trail;
    if (i < 2) {
      // Hold contact for one 32 Hz pose, then rebound towards the opposite cheek.
      float q = clamp((27 * u - 1) / 26);
      trail = (LIMIT * cos(Math.PI * q) - sin(Math.PI * q) * (7 - 15 * q)) * (i == 0 ? 1 : -1);
    } else {
      // After the third strike the clapper loses energy faster than the casting.
      float q = Math.max(0, v - 2 * INTERVAL - 1 / 32F);
      trail = LIMIT * (float)Math.exp(-1.02 * q) * (cos(4.52 * q) - .27F * sin(4.52 * q))
          * (1 - smooth((q - 2.08F) / 1.08F));
    }
    return new BellMotion(t, swing, trail);
  }

  static float sin(double angle) { return (float)Math.sin(angle); }
  static float cos(double angle) { return (float)Math.cos(angle); }
  static float clamp(float v) { return Math.clamp(v, 0F, 1F); }

  static float smooth(float v) {
    v = clamp(v);
    return v * v * (3 - 2 * v);
  }

  static int blend(int from, int to, float amount) {
    int color = 0;
    for (int shift = 0; shift <= 16; shift += 8) {
      int a = (from >> shift) & 255, b = (to >> shift) & 255;
      color |= Math.round(a + (b - a) * amount) << shift;
    }
    return color;
  }

  static float pulse(float t, float center, float width) {
    float d = (t - center) / width;
    return (float)Math.exp(-d*d);
  }

  private static float returns(float t) {
    return Math.max(.53F * pulse(t, IMPACT + INTERVAL + .075F, .184F),
        .31F * pulse(t, IMPACT + INTERVAL * 2 + .075F, .22F));
  }

  static float glowAt(float t) {
    float wave = smooth((t - .22F) / .26F) * (1 - smooth((t - IMPACT - .31F) / 1.63F));
    return Math.max(returns(t), clamp(.07F + .37F * wave + .37F * pulse(t, 1.3F, .32F)
        + .67F * pulse(t - IMPACT, .01F, .24F)));
  }

  float heart() {
    float v = time - IMPACT;
    if (time <= 2.2F)
      return Math.max(.055F, Math.max(pulse(time, 1.41F, .153F),
          .34F * smooth((time - .22F) / .26F) + .66F * pulse(time, 1.87F, .165F)));
    return Math.max(Math.max(.055F, .25F * (1 - smooth((v - .18F) / .49F))),
        Math.max(pulse(v, .116F, .133F) * smooth((v + .012F) / .082F), returns(time) + .042F));
  }

  float strike() {
    float v = time - IMPACT;
    return smooth((v + .014F) / .122F) * (1 - smooth((v - .24F) / .61F));
  }

  float ember() {
    return Math.max(pulse(time - IMPACT, 0, .223F), Math.max(.24F * glowAt(time), returns(time)));
  }
}
