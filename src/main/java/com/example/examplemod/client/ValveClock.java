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
    // A new batch, reload or missed camera interval has no observed transition to animate.
    if (phase != this.phase || remaining > this.remaining || now < last || now - last > 4) {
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
    this.phase = phase;
    this.remaining = remaining;
    closed = stopped;
    last = now;
  }

  Pause pauses() { return pauses; }
  float age() { return (float)Math.min(SETTLED, last - switched); }
  float previousAge() { return previous; }
}
