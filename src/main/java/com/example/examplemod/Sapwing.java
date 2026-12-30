package com.example.examplemod;

import com.example.examplemod.SapwingFlight.Phase;
import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An adult waits on a log between invitations. Only the server owns a trip. */
public final class Sapwing extends PathfinderMob {
  private static final EntityDataAccessor<Integer> PHASE =
      SynchedEntityData.defineId(Sapwing.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> PULL =
      SynchedEntityData.defineId(Sapwing.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> AMBER_SPAN =
      SynchedEntityData.defineId(Sapwing.class, EntityDataSerializers.INT);
  private SapwingFlight flight;

  public Sapwing(EntityType<? extends Sapwing> type, Level level) {
    super(type, level);
    setPersistenceRequired();
  }

  public static AttributeSupplier.Builder createAttributes() {
    return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 8)
        .add(Attributes.MOVEMENT_SPEED, .2);
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    super.defineSynchedData(builder);
    builder.define(PHASE, Phase.PERCHED.ordinal());
    builder.define(PULL, 0);
    builder.define(AMBER_SPAN, 1);
  }

  private Phase phase() {
    return Phase.values()[entityData.get(PHASE)];
  }

  public String flightPhase() {
    return phase().name();
  }

  public int pullTicks() {
    return entityData.get(PULL);
  }

  public int amberSpan() {
    return entityData.get(AMBER_SPAN);
  }

  public boolean flying() {
    var current = phase();
    return current != Phase.PERCHED && current != Phase.PULL && pullTicks() == 0;
  }

  public static boolean invite(ServerPlayer caller, InteractionHand hand, SpecimenBlockEntity study) {
    if (!(study.getLevel() instanceof ServerLevel level) || caller.level() != level) return false;
    var nearby = new ArrayList<>(level.getEntitiesOfClass(Sapwing.class,
        new AABB(caller.blockPosition()).inflate(8)));
    var hover = study.amberHover();
    nearby.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(hover)));
    for (var mob : nearby) {
      if (mob.flight != null || !mob.isAlive() || !mob.onGround() || mob.isVehicle()
          || mob.isPassenger() || mob.isInWater()) continue;
      var perch = mob.blockPosition().below();
      if (!level.getBlockState(perch).is(BlockTags.LOGS)) continue;
      // Claim and take the first step now. A second click in this tick must see the reservation.
      mob.flight = new SapwingFlight(mob, caller, hand, study, perch);
      mob.advanceFlight();
      if (mob.flight != null) {
        mob.entityData.set(AMBER_SPAN, study.span());
        mob.getNavigation().stop();
        return true;
      }
    }
    return false;
  }

  @Override
  public void travel(Vec3 input) {
    // The flight performs its own collision moves, including the support probe on each pull.
    // Skipping vanilla travel also avoids saving a temporary NoGravity flag on chunk unload.
    if (phase() == Phase.PERCHED) super.travel(input);
  }

  @Override
  public void tick() {
    super.tick();
    if (flight != null) advanceFlight();
    if (phase() == Phase.DESCEND || phase() == Phase.PULL || pullTicks() > 0) face(180);
  }

  private void advanceFlight() {
    var previous = position();
    fallDistance = 0;
    boolean released = flight.tick();
    var current = flight.phase();
    if (current == Phase.PERCHED || current == Phase.ABORTED) {
      flight = null;
      current = Phase.PERCHED;
    } else if (current == Phase.OUTBOUND || current == Phase.RETURN) {
      var step = position().subtract(previous);
      if (step.horizontalDistanceSqr() > 1e-8)
        face((float) Math.toDegrees(Math.atan2(-step.x, step.z)));
    }
    entityData.set(PHASE, current.ordinal());
    // A committed release resets the landing counter. Keep its final supported pose for one tick.
    entityData.set(PULL, released ? SpecimenBlockEntity.SapwingPull.HOLD
        : flight == null ? 0 : flight.contactTicks());
  }

  private void face(float yaw) {
    setYRot(yaw);
    setYHeadRot(yaw);
    setYBodyRot(yaw);
    setXRot(0);
  }

  @Override
  public void onRemovedFromLevel() {
    if (flight != null) {
      flight.cancel();
      flight = null;
      entityData.set(PHASE, Phase.PERCHED.ordinal());
      entityData.set(PULL, 0);
    }
    super.onRemovedFromLevel();
  }
}
