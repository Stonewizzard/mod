package com.example.examplemod.client;

/** Bounded interpolation for Moonfall, the Wyrm and wrapped Spindle repairs. */
final class ContactClock {
  private long update;
  private int remaining = -1;
  private boolean resuming;
  private float elapsed;

  float sample(long now, float partial, boolean frozen, boolean restart, int ticks, int rate) {
    // The freeze message can precede the block update by a draw or two.
    // Hold the last pose through those fractional frames on the old packet.
    if (frozen && partial < 1 && !restart && ticks == remaining) {
      update = now;
      resuming = true;
      return elapsed;
    }
    if (frozen || restart || ticks != remaining) {
      // A click can send an extra packet one tick after a regular update.
      // Keep only the part of the previous prediction still ahead of this packet.
      elapsed = !frozen && !restart && ticks < remaining && rate > 0
          ? Math.max(0, elapsed - (remaining - ticks) / (float)rate) : 0;
      remaining = ticks;
      update = now;
    }
    // A time correction during /tick freeze must not move the item. On release
    // Minecraft can report the frozen fraction 1 before the first live fraction.
    if (frozen) resuming = true;
    else if (partial < 1) resuming = false;
    // The client clock sometimes moves backwards. Never undo a contact while
    // the server snapshot is unchanged, or predict beyond two ticks.
    elapsed = Math.clamp(now - update + (resuming ? 0 : partial), elapsed, 2F);
    return elapsed;
  }
}
