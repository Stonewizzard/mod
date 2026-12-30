package com.example.examplemod;

import com.example.examplemod.SpecimenBlockEntity.CindercoilContact;
import com.example.examplemod.SpecimenBlockEntity.CindercoilSlide;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Only the adult owns the live slide. Unloading ends it without replaying payment. */
public final class Cindercoil extends PathfinderMob {
  private static final EntityDataAccessor<Integer> PHASE =
      SynchedEntityData.defineId(Cindercoil.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> CONTACTS =
      SynchedEntityData.defineId(Cindercoil.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> SPAN =
      SynchedEntityData.defineId(Cindercoil.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> RETURN_TICKS =
      SynchedEntityData.defineId(Cindercoil.class, EntityDataSerializers.INT);
  private CindercoilSlide slide;
  private float facing;

  public Cindercoil(EntityType<? extends Cindercoil> type, Level level) {
    super(type, level);
    setPersistenceRequired();
  }

  public static AttributeSupplier.Builder createAttributes() {
    return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12)
        .add(Attributes.MOVEMENT_SPEED, .2);
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    super.defineSynchedData(builder);
    builder.define(PHASE, -1);
    builder.define(CONTACTS, 0);
    builder.define(SPAN, 1);
    builder.define(RETURN_TICKS, 0);
  }

  public String slidePhase() {
    int phase = entityData.get(PHASE);
    return phase < 0 ? "IDLE" : CindercoilSlide.Phase.values()[phase].name();
  }

  public int contactTicks() {
    return entityData.get(CONTACTS);
  }

  public int broodSpan() {
    return entityData.get(SPAN);
  }

  public int returnTicks() {
    return entityData.get(RETURN_TICKS);
  }

  public int holdTicks() {
    return SpecimenBlockEntity.CindercoilCurl.HOLD;
  }

  static boolean invite(ServerPlayer caller, InteractionHand hand, SpecimenBlockEntity study,
      Direction side, int hit) {
    if (!(study.getLevel() instanceof ServerLevel server) || caller.level() != server) return false;
    var adults = server.getEntitiesOfClass(Cindercoil.class, new AABB(caller.blockPosition()).inflate(8),
        mob -> mob.slide == null && !mob.isVehicle());
    var claim = CindercoilContact.invite(study, side, hit, caller, hand, adults, server.getGameTime());
    if (claim == null) return false;
    var adult = (Cindercoil) claim.helper();
    adult.slide = new CindercoilSlide(claim);
    adult.facing = side == Direction.WEST ? -90 : 90;
    adult.getNavigation().stop();
    adult.faceLip();
    adult.entityData.set(SPAN, study.span());
    adult.entityData.set(PHASE, CindercoilSlide.Phase.APPROACH.ordinal());
    return true;
  }

  private void faceLip() {
    setYRot(facing);
    setYHeadRot(facing);
    setYBodyRot(facing);
    setXRot(0);
  }

  @Override
  public void travel(Vec3 input) {
    if (entityData.get(PHASE) < 0) super.travel(input);
  }

  @Override
  public void tick() {
    super.tick();
    if (slide != null) advanceSlide(level().getGameTime());
  }

  void advanceSlide(long now) {
    if (slide == null) return;
    faceLip();
    var before = position();
    var phase = slide.tick(now);
    if (phase == CindercoilSlide.Phase.RETURN && !position().equals(before))
      entityData.set(RETURN_TICKS, returnTicks() + 1);
    if (phase == CindercoilSlide.Phase.CANCELLED || phase == CindercoilSlide.Phase.DONE) {
      resetSlide();
      return;
    }
    entityData.set(PHASE, phase.ordinal());
    entityData.set(CONTACTS, slide.contactTicks());
  }

  private void resetSlide() {
    slide = null;
    entityData.set(PHASE, -1);
    entityData.set(CONTACTS, 0);
    entityData.set(RETURN_TICKS, 0);
    entityData.set(SPAN, 1);
  }

  @Override
  public void onRemovedFromLevel() {
    if (slide != null) {
      slide.cancel();
      resetSlide();
    }
    super.onRemovedFromLevel();
  }
}
