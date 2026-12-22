package com.example.examplemod.client;

/** Exercise sub-tick valve changes without booting a client. */
public final class ValveClockCheck {
  static int n;
  static void expect(ValveClock clock, float age, float previous) {
    n++;
    if (Math.abs(clock.age() - age) > .0001 || Math.abs(clock.previousAge() - previous) > .0001)
      throw new AssertionError("age=" + clock.age() + " previous=" + clock.previousAge() + " expected " + age + " " + previous);
  }
  static void pause(ValveClock.Pause pause, int remaining, float duration) {
    n++;
    if (remaining < 0 ? pause != null
        : pause == null || pause.remaining() != remaining || pause.duration() != duration)
      throw new AssertionError("pause=" + pause + " expected " + remaining + " " + duration);
  }

  static void reload() {
    var wet = new ValveClock();
    wet.observe(2, 44, 1, 501, 0);
    wet.observe(2, 43, 0, 502, 0);
    for (int i = 503; i < 542; i++) wet.observe(2, 43, 0, i, 0);
    if (wet.wetHistory(541) != null) throw new AssertionError("Remembered an open-ended pause");
    wet.observe(2, 43, 1, 542, 0);
    wet.observe(2, 41, 1, 544, 0);
    var snapshot = wet.wetHistory(544);
    pause(snapshot.pauses(), 43, 32);
    for (int gap : new int[] {-1, 0, 1, 31, 32, 33, 45}) {
      for (int left = 0; left <= 80; left++) {
        var replacement = new ValveClock();
        replacement.observe(2, left, 1, 544 + gap, 0);
        replacement.restore(snapshot, 544 + gap);
        boolean same = gap >= 0 && gap <= 32 && left > 0 && left <= 41;
        pause(replacement.pauses(), same ? 43 : -1, 32);
        expect(replacement, 32, 32);
      }
    }
    var dry = new ValveClock();
    dry.observe(2, 45, 0, 62, 0);
    dry.observe(2, 42, 3, 64, 0);
    if (dry.wetHistory(64) != null) throw new AssertionError("Dry pause obscured the genuine first splash");
    var moving = new ValveClock();
    moving.observe(2, 42, 1, 64, 0);
    if (moving.wetHistory(64) != null) throw new AssertionError("Uninterrupted cast created a pause");
  }

  public static void main(String[] args) {
    reload();
    var held = new ValveClock();
    held.observe(2, 45, 1, 0, 0);
    held.observe(2, 44, 0, 1, 0);
    held.observe(2, 44, 0, 6, 0);
    expect(held, 5, 32);
    held.observe(2, 41, 3, 7, 0);
    pause(held.pauses(), 44, 6);
    for (int speed = 1; speed <= 3; speed++) {
      // The first rendered packet can already be on the far side of the waterline.
      var clock = new ValveClock();
      for (int t = 0; t <= 40; t++) clock.observe(2, 45, 0, t, 0);
      pause(clock.pauses(), -1, 0);
      clock.observe(2, 45 - speed, speed, 41, .5F);
      expect(clock, 0, 32);
      pause(clock.pauses(), 45, 32);
      clock.observe(2, 42, 0, 42, 0);
      clock.observe(2, 41, 1, 43, 0);
      pause(clock.pauses(), 42, 1);
      pause(clock.pauses().earlier(), 45, 32);
      var saved = clock.pauses();
      clock.observe(2, 41, 0, 44, 0);
      clock.observe(2, 41, 1, 45, 0);
      clock.observe(2, 41, 0, 46, 0);
      clock.observe(2, 40, 1, 47, .5F);
      pause(clock.pauses(), 41, 2.5F);
      if (saved != clock.pauses().earlier()) throw new AssertionError("Lost the previous hold");
      clock.observe(2, 38, 1, 55, 0);
      expect(clock, 32, 32);
      pause(clock.pauses(), 41, 2.5F);
      clock.observe(2, 38, 0, 56, 0);
      clock.observe(2, 37, 1, 64, 0);
      expect(clock, 32, 32);
      pause(clock.pauses(), 38, 8);
      clock.observe(2, 36, 1, 100, 0);
      pause(clock.pauses(), -1, 0);
    }
    // Real camera take, held at 39 ticks left. The correction came midway
    // through the last steam puffs. Advancing immediately must still work.
    var sync = new ValveClock();
    sync.observe(2, 41, 1, 521, .1F);
    sync.observe(2, 39, 0, 522, .36F);
    sync.observe(2, 39, 0, 525, .9F);
    sync.observe(2, 39, 0, 528, .9F);
    sync.observe(2, 39, 0, 531, .76F);
    expect(sync, 9.4F, 32);
    sync.observe(2, 39, 0, 529, .66F);
    expect(sync, 9.4F, 32);
    sync.observe(2, 39, 0, 530, .4F);
    expect(sync, 10.14F, 32);
    sync.observe(2, 38, 1, 530, .4F);
    expect(sync, 0, 10.14F);
    var history = sync.pauses();
    sync.observe(2, 37, 1, 529, .4F);
    if (history == null || history.remaining() != 39 || sync.pauses() != history)
      throw new AssertionError("A time correction replayed the spent splash");
    sync.observe(2, 36, 1, 521, .4F);
    pause(sync.pauses(), -1, 0);

    // Include a renderer time wrap and a world older than the exact range of float tick counts.
    for (long time : new long[]{0,65535,2400000000L}) for (int phase : new int[]{1,2}) {
      var clock = new ValveClock();
      clock.observe(phase, 76, 1, time, .5F); expect(clock, 32,32);
      clock.observe(phase, 74, 2, time+1, 0); expect(clock, 32,32);
      clock.observe(phase, 72, 3, time+2, .5F); expect(clock, 32,32);
      clock.observe(phase, 71, 0, time+3, .75F); expect(clock, 0,32);
      for (int i = 0; i <= 31; i++) {
        clock.observe(phase, 71, 0, time+3+(6+i)/8, (6+i)%8 / 8F); expect(clock, i/8F,32);
      }
      // One rapid four-tick reopen, then a hold longer than the last steam particle.
      clock.observe(phase, 71, 1, time+7,.75F); expect(clock, 0,4);
      clock.observe(phase, 69, 1, time+9,.25F); expect(clock, 1.5F,4);
      clock.observe(phase, 67, 0, time+11,.25F); expect(clock, 0,3.5F);
      for(int i=0;i<=160;i++) {
        clock.observe(phase,67,0,time+11+(1+i)/4, (1+i)%4/4F); expect(clock,Math.min(i/4F,32),3.5F);
      }
      clock.observe(phase,67,1,time+52,.25F); expect(clock,0,32);
      // A phase change, larger remaining count, long camera gap and rollback all reset history.
      clock.observe(3-phase,64,0,time+53,.5F); expect(clock,32,32);
      clock.observe(3-phase,60,1,time+54,.5F); expect(clock,0,32);
      clock.observe(3-phase,80,0,time+55,.5F); expect(clock,32,32);
      clock.observe(3-phase,76,1,time+65,.5F); expect(clock,32,32);
      // A quarter-tick correction on closure starts the valve normally.
      clock.observe(3-phase,75,0,time+65,.25F); expect(clock,0,32);
      clock.observe(3-phase,75,0,time+58,.25F); expect(clock,32,32);
    }
    System.out.println(n+" independent clock checks passed");
  }
}
