package com.example.examplemod.client;

/** Time in the current and preceding supply state. Never advances the workshop process. */
final class ValveClock {
  // Longer than the longest visible arc of steam. On first sight, show the settled state.
  static final float SETTLED = 32;
  // An immutable snapshot for deferred rendering. At most one record per recipe tick.
  record Pause(int remaining, float duration, Pause earlier) {}
  private Pause pauses;
  private int phase = -1, remaining;
  private double last, switched;
  private boolean closed;
  private float previous = SETTLED;

  void observe(int phase, int remaining, int rate, long gameTime, float partial) {
    double now = (double)gameTime + partial;
    boolean stopped = rate == 0;
    // A new cast needs at least 34 ticks of melting even at full heat.
    // A shorter look away cannot replace one quench with another.
    double gap = now - last;
    boolean missed = gap > 4;
    // Client time synchronization can step back a few ticks during a pour.
    // Move the start with it so airborne droplets keep their age on that frame.
    if (gap < 0) switched += gap;
    if (phase != this.phase || remaining > this.remaining || gap < -4 || gap > SETTLED) {
      switched = now - SETTLED;
      previous = SETTLED;
      pauses = null;
    } else if (stopped != closed) {
      previous = (float)Math.min(SETTLED, now - switched);
      // The reopening packet can already include a whole step at the new speed.
      if (!stopped) {
        float duration = previous;
        if (pauses != null && pauses.remaining == this.remaining) {
          duration = Math.min(SETTLED, duration + pauses.duration);
          pauses = pauses.earlier;
        }
        pauses = new Pause(this.remaining, duration, duration >= SETTLED ? null : pauses);
      }
      switched = now;
    }
    // Avoid replaying a valve transition after a cut. Keep the observed
    // pauses so returning to the same wet tray cannot revive spent spray.
    if (missed && !(stopped && closed && remaining == this.remaining)) {
      switched = now - SETTLED;
      previous = SETTLED;
    }
    this.phase = phase;
    this.remaining = remaining;
    closed = stopped;
    last = now;
  }

  // Only completed holds at or below the waterline can age an old splash.
  // A new Wyrm needs at least 34 ticks just to melt, even at maximum heat.
  record WetHistory(long observed, int remaining, Pause pauses) {
    boolean current(long now) { return now >= observed && now - observed <= SETTLED; }
    boolean matches(long now, int ticks) { return current(now) && ticks > 0 && ticks <= remaining; }
  }

  WetHistory wetHistory(long now) {
    if (pauses == null || pauses.remaining > 44 || remaining < 1 || remaining > 44) return null;
    return new WetHistory(now, remaining, pauses);
  }

  void restore(WetHistory history, long now) {
    if (history.matches(now, remaining) && pauses == null) pauses = history.pauses;
  }

  Pause pauses() { return pauses; }
  float age() { return (float)Math.min(SETTLED, last - switched); }
  float previousAge() { return previous; }
}
