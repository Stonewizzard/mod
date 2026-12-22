package com.example.examplemod.client;

/** Exercise sub-tick valve changes without booting a client. */
public final class ValveClockCheck {
  static int n;
  static void expect(ValveClock clock, float age, float previous) {
    n++;
    if (Math.abs(clock.age() - age) > .0001 || Math.abs(clock.previousAge() - previous) > .0001)
      throw new AssertionError("age=" + clock.age() + " previous=" + clock.previousAge() + " expected " + age + " " + previous);
  }
  public static void main(String[] args) {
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
      clock.observe(3-phase,75,0,time+65,.25F); expect(clock,32,32);
    }
    System.out.println(n+" independent clock checks passed");
  }
}
