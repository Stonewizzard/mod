package com.example.examplemod;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/** Final approach only. The owner brings the glider to entry and advances once per server tick. */
final class OrbitFlight {
  private final Mob helper;
  private final SpecimenBlockEntity.StarfallInvitation invitation;
  private final StarfallArc arc;
  private final Vec3 pad;
  private Vec3 expected;
  private int step;
  private long lastTick = Long.MIN_VALUE;
  private boolean finished;

  OrbitFlight(Mob helper, SpecimenBlockEntity study) {
    this.helper = helper;
    invitation = new SpecimenBlockEntity.StarfallInvitation(study);
    arc = helper.level() instanceof ServerLevel server ? invitation.approach(server) : null;
    finished = arc == null;
    expected = finished ? null : feet(arc.entry());
    // The three spent stars expose the top of cell 12, below the original block envelope.
    pad = finished ? null : arc.hover().add(0, -.5 + study.span() * (13.0 / study.volume().height() - 1), 0);
  }

  private Vec3 feet(Vec3 center) {
    return center.add(0, -helper.getBbHeight() / 2, 0);
  }

  boolean finished() { return finished; }

  /** True only for the step that opens the roof. Never resume a rejected approach. */
  boolean advance(long now) {
    if (finished || now == lastTick) return false;
    if (lastTick != Long.MIN_VALUE && now != lastTick + 1) {
      finished = true;
      return false;
    }
    lastTick = now;
    finished = true;
    if (!(helper.level() instanceof ServerLevel server) || !helper.isAlive() || helper.isPassenger()
        || helper.position().distanceToSqr(expected) > 1e-8
        || !arc.equals(invitation.approach(server)) || !arc.clear(server)) return false;

    if (step < StarfallArc.SEGMENTS) expected = feet(arc.point(++step));
    else expected = new Vec3(pad.x, Math.max(pad.y, expected.y - .1), pad.z);
    var travel = expected.subtract(helper.position());
    var sweep = helper.getBoundingBox().expandTowards(travel);
    if (!SpecimenBlockEntity.safeBounds(server, sweep, true) || !server.noCollision(helper, sweep))
      return false;
    helper.setDeltaMovement(Vec3.ZERO);
    helper.move(MoverType.SELF, travel);
    if (helper.position().distanceToSqr(expected) > 1e-8) return false;
    if (expected.equals(pad))
      return !server.noCollision(helper, helper.getBoundingBox().move(0, -1e-5, 0))
          && invitation.confirm();
    finished = false;
    return false;
  }
}
