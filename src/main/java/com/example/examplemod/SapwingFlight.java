package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** One server-controlled trip. The owner suspends navigation and gravity until the trip ends. */
final class SapwingFlight {
  enum Phase { OUTBOUND, DESCEND, PULL, RISE, RETURN, SETTLE, PERCHED, ABORTED }

  private static final double SPEED = .22;
  private final Mob helper;
  private final SpecimenBlockEntity study;
  private final SpecimenBlockEntity.SapwingLanding landing;
  private final ServerPlayer caller;
  private final InteractionHand hand;
  private final ItemStack offer;
  private final BlockPos perch;
  private final Vec3 home, hover;
  private Phase phase = Phase.OUTBOUND;
  private long lastTick = Long.MIN_VALUE;
  private int duration;

  SapwingFlight(Mob helper, ServerPlayer caller, InteractionHand hand,
      SpecimenBlockEntity study, BlockPos perch) {
    this.helper = helper;
    this.study = study;
    this.caller = caller;
    this.hand = hand;
    offer = caller.getItemInHand(hand);
    if (!offer.is(Items.HONEYCOMB)) phase = Phase.ABORTED;
    this.perch = perch.immutable();
    home = Vec3.atBottomCenterOf(perch.above());
    hover = study.amberHover();
    landing = new SpecimenBlockEntity.SapwingLanding(helper, caller, hand);
  }

  Phase phase() { return phase; }
  int contactTicks() { return landing.contactTicks(); }

  void cancel() {
    landing.cancel();
    phase = Phase.ABORTED;
  }

  private boolean flyTo(Vec3 end) {
    var delta = end.subtract(helper.position());
    helper.move(MoverType.SELF, delta.lengthSqr() > SPEED * SPEED
        ? delta.normalize().scale(SPEED) : delta);
    return helper.position().distanceToSqr(end) < 1e-8;
  }

  /** Returns true once, when both pulls have committed. */
  boolean tick() {
    if (phase == Phase.PERCHED || phase == Phase.ABORTED) return false;
    if (!(helper.level() instanceof ServerLevel level) || !helper.isAlive() || helper.isPassenger()
        || study.getLevel() != level || !level.hasChunkAt(perch)
        || !level.getBlockState(perch).is(BlockTags.LOGS)) {
      cancel();
      return false;
    }
    long now = level.getGameTime();
    if (now == lastTick) return false;
    lastTick = now;
    // Landing takes over stack identity checks once it claims the first approach.
    if ((duration == 0 && caller.getItemInHand(hand) != offer) || ++duration > 100) {
      cancel();
      return false;
    }
    helper.setDeltaMovement(Vec3.ZERO);
    switch (phase) {
      case OUTBOUND, DESCEND -> {
        if (!landing.approach(study, perch)) {
          if (duration == 1) cancel();
          else phase = phase == Phase.OUTBOUND ? Phase.RETURN : Phase.RISE;
        } else if (phase == Phase.OUTBOUND) {
          if (flyTo(hover)) phase = Phase.DESCEND;
        } else {
          helper.move(MoverType.SELF, new Vec3(0, -SPEED, 0));
          if (helper.onGround()) phase = Phase.PULL;
        }
      }
      case PULL -> {
        helper.move(MoverType.SELF, new Vec3(0, -.01, 0));
        boolean opened = landing.tick(study);
        if (opened || contactTicks() == 0) phase = Phase.RISE;
        return opened;
      }
      case RISE -> {
        var here = helper.position();
        if (flyTo(new Vec3(here.x, Math.max(here.y, hover.y), here.z))) phase = Phase.RETURN;
      }
      case RETURN -> {
        // Reverse the validated sweep. A higher endpoint can clip a low ceiling over the log.
        if (flyTo(home)) phase = Phase.SETTLE;
      }
      case SETTLE -> {
        helper.move(MoverType.SELF, new Vec3(0, -SPEED, 0));
        if (helper.onGround() && helper.position().distanceToSqr(home) < 1e-8) phase = Phase.PERCHED;
        else cancel();
      }
      default -> throw new IllegalStateException();
    }
    return false;
  }
}
