package com.example.examplemod.client;

/** Exercises recorded and synthetic client timestamps without launching Minecraft. */
public final class ContactClockCheck {
  private static int checks;

  private static void expect(float actual, float expected) {
    if (Math.abs(actual - expected) >= .0001F || !Float.isFinite(actual))
      throw new AssertionError("Expected " + expected + ", got " + actual);
    checks++;
  }

  public static void main(String[] args) {
    var clock = new ContactClock();
    // Two infusions reach the same remaining count, with no intervening draw.
    expect(clock.sample(100, 0, false, true, 24, 1), 0);
    expect(clock.sample(102, .4F, false, false, 24, 1), 2);
    expect(clock.sample(180, 0, false, true, 24, 1), 0);
    expect(clock.sample(180, .5F, false, false, 24, 1), .5F);
    // Frozen 24, two running ticks, frozen 22. A stale fraction once caused
    // the two-measure impact to appear on both sides of an airborne frame.
    expect(clock.sample(617, 1, true, false, 24, 1), 0);
    expect(clock.sample(618, 1, true, false, 24, 1), 0);
    expect(clock.sample(619, 1, false, false, 24, 1), 1);
    expect(clock.sample(619, .46F, false, false, 24, 1), 1.46F);
    expect(clock.sample(620, 1, true, false, 22, 1), 0);
    expect(clock.sample(621, 1, false, false, 22, 1), 1);
    expect(clock.sample(621, .62F, false, false, 22, 1), 1.62F);
    // A busy click between even ticks can deliver one tick of progress.
    expect(clock.sample(621, .12F, false, false, 21, 1), .62F);
    expect(clock.sample(622, .05F, false, false, 20, 1), .05F);
    // Actual clock correction at the second distillation socket, tick 67.
    expect(clock.sample(359, .38F, false, true, 14, 1), .38F);
    expect(clock.sample(360, .24F, false, false, 14, 1), 1.24F);
    expect(clock.sample(359, .92F, false, false, 14, 1), 1.24F);
    expect(clock.sample(361, .58F, false, false, 12, 1), .58F);
    // Freeze reached the client while it still had the previous quench state.
    expect(clock.sample(928, .38F, false, true, 53, 1), .38F);
    expect(clock.sample(928, .06F, true, false, 53, 1), .38F);
    expect(clock.sample(928, 1, true, false, 51, 1), 0);
    expect(clock.sample(929, 1, true, false, 51, 1), 0);
    // A native busy click on the first pass (5 TPS) produced a one-tick packet.
    // Replay its timestamps through the wrapped clock. It should hold, then catch up.
    expect(clock.sample(436, .9549462F, false, true, 156, 1), .9549462F);
    expect(clock.sample(437, .45494628F, false, false, 156, 1), 1.4549463F);
    expect(clock.sample(438, .084946275F, false, false, 155, 1), .45494628F);
    expect(clock.sample(438, .6799463F, false, false, 155, 1), .6799463F);
    // During a wrapped repair, losing .34 tick here reverses the spin by 10.34 degrees.
    // Try a clock correction and an extra one-tick update at the same point.
    for (boolean extraPacket : new boolean[] {false, true}) {
      expect(clock.sample(100, .25F, false, true, 84, 1), .25F);
      expect(clock.sample(101, .515F, false, false, 84, 1), 1.515F);
      int remaining = extraPacket ? 83 : 84;
      float held = clock.sample(extraPacket ? 102 : 101, .175F, false, false, remaining, 1);
      expect(180 - remaining + held, 97.515F);
      expect(clock.sample(103, .25F, false, false, 82, 1), .25F);
      expect(clock.sample(110, .5F, false, false, 82, 1), 2);
      // The next payment changed the tool's wear with no intervening idle frame.
      expect(clock.sample(290, .125F, false, true, 82, 1), .125F);
    }
    // The Wyrm can run faster than one recipe tick per server tick.
    for (int rate = 1; rate <= 3; rate++) {
      for (int left = 36; left <= 50; left++) {
        expect(clock.sample(500, 1, true, true, left, rate), 0);
        expect(clock.sample(501, 1, false, false, left, rate), 1);
        expect(clock.sample(501, .3F, false, false, left, rate), 1.3F);
        expect(clock.sample(501, .1F, false, false, left - rate, rate), .3F);
        expect(clock.sample(502, .5F, false, true, left - rate, 0), .5F);
        expect(clock.sample(550, .2F, false, true, left - rate, rate), .2F);
        expect(clock.sample(551, .8F, false, false, left - rate, rate), 1.8F);
        expect(clock.sample(552, .2F, false, false, left, rate), .2F);
      }
    }
    System.out.println("Contact clock checks passed " + checks);
  }
}
