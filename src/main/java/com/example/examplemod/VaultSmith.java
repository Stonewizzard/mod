package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** An anchored, single-challenger trial. Invocation and its rewards are independent. */
public final class VaultSmith extends PathfinderMob {
  public enum Phase {
    DORMANT(0), WAKE(30), BRACE(50), SLAM(12), EXPOSED(60), RESET(22), DEFEATED(0);
    final int length;
    Phase(int length) { this.length = length; }
  }

  private static final EntityDataAccessor<Integer> PHASE =
      SynchedEntityData.defineId(VaultSmith.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Long> START =
      SynchedEntityData.defineId(VaultSmith.class, EntityDataSerializers.LONG);
  private static final EntityDataAccessor<Boolean> VENTED =
      SynchedEntityData.defineId(VaultSmith.class, EntityDataSerializers.BOOLEAN);

  private ServerPlayer challenger;
  private int elapsed, nextHit;
  private boolean cleanup;

  public VaultSmith(EntityType<? extends VaultSmith> type, Level level) {
    super(type, level);
    setPersistenceRequired();
    setNoGravity(true);
    setNoAi(true);
  }

  public static AttributeSupplier.Builder createAttributes() {
    return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40)
        .add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.KNOCKBACK_RESISTANCE, 1);
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    super.defineSynchedData(builder);
    builder.define(PHASE, 0);
    builder.define(START, 0L);
    builder.define(VENTED, false);
  }

  public Phase phase() { return Phase.values()[entityData.get(PHASE)]; }
  public boolean vented() { return entityData.get(VENTED); }
  public int duration() { return phase().length + (phase() == Phase.EXPOSED && vented() ? 40 : 0); }
  public int ticks() {
    return level().isClientSide() ? Math.clamp(level().getGameTime() - entityData.get(START), 0, duration()) : elapsed;
  }
  public float progress(float partialTick) {
    return duration() == 0 ? 0 : Math.clamp((ticks() + partialTick) / duration(), 0F, 1F);
  }

  @Override
  public boolean isPushable() { return false; }

  // A fixture, even when honey, a piston or another entity tries to shift the hitbox.
  @Override
  public void move(MoverType type, Vec3 movement) {}

  @Override
  public boolean canUsePortal(boolean ignorePassenger) { return false; }

  @Override
  public boolean canBeLeashed() { return false; }

  @Override
  public void tick() {
    setDeltaMovement(Vec3.ZERO);
    super.tick();
    setYRot(0);
    setYHeadRot(0);
    setYBodyRot(0);
    if (level() instanceof ServerLevel server) advance(server);
  }

  private static boolean touch(ServerPlayer p, BlockPos at) {
    var level = p.level();
    return p.isAlive() && !p.isSpectator() && !p.isRemoved() && level.hasChunkAt(at)
        && level.getWorldBorder().isWithinBounds(at) && level.mayInteract(p, at)
        && p.getEyePosition().distanceToSqr(Vec3.atCenterOf(at)) <= 25;
  }

  private static VaultSmith at(ServerLevel level, BlockPos feet) {
    if (!level.hasChunkAt(feet)) return null;
    var all = level.getEntitiesOfClass(VaultSmith.class, new AABB(feet),
        e -> e.isAlive() && e.blockPosition().equals(feet));
    return all.size() == 1 ? all.getFirst() : null;
  }

  static void activate(ServerPlayer p, BlockPos door) {
    if (!touch(p, door) || !p.level().getBlockState(door).is(VaultContent.PEDESTAL.get())
        || !(p.getMainHandItem().is(VaultContent.SEAL.get()) || p.getOffhandItem().is(VaultContent.SEAL.get()))) return;
    var smith = at(p.level(), door.above().north(10));
    if (smith == null || !smith.inside(p) || !smith.intact(p.level())) {
      AnvilWork.message(p, "Stand inside the vault • Check the smith and all six grate rows");
    } else if (smith.phase() != Phase.DORMANT) {
      AnvilWork.message(p, smith.phase() == Phase.DEFEATED ? "Imprint already claimed" : "Trial in progress");
    } else {
      smith.challenger = p;
      smith.enter(p.level(), Phase.WAKE);
    }
  }

  public static boolean vent(ServerPlayer p, BlockPos vent) {
    var level = p.level();
    if (!touch(p, vent) || !p.getMainHandItem().isEmpty()
        || !level.getBlockState(vent).is(VaultContent.VENT.get())) return false;
    for (int x : new int[] {-4, 4}) {
      var smith = at(level, vent.offset(-x, 0, -4));
      if (smith == null || smith.challenger != p || !smith.inside(p) || !smith.intact(level)) continue;
      if ((smith.phase() != Phase.BRACE && smith.phase() != Phase.EXPOSED) || smith.vented()) break;
      smith.entityData.set(VENTED, true);
      level.setBlockAndUpdate(vent, level.getBlockState(vent).setValue(VaultVentBlock.OPEN, true));
      level.scheduleTick(vent, VaultContent.VENT.get(), 10);
      level.sendParticles(ParticleTypes.CLOUD, vent.getX()+.5, vent.getY()+1, vent.getZ()+.5,
          18, .16, .45, .16, .05);
      VaultContent.cue(level, vent, "vent");
      AnvilWork.message(p, "Pressure released • Two extra seconds to strike");
      return true;
    }
    AnvilWork.message(p, "Vent once while the grates glow or the core is open");
    return false;
  }

  private boolean inside(ServerPlayer p) {
    return p != null && p.level() == level() && p.isAlive() && !p.isRemoved() && !p.isSpectator()
        && Math.abs(p.getX() - getX()) < 6.5 && p.getY() >= getY() - .1 && p.getY() < getY() + 3
        && p.getZ() - getZ() >= .5 && p.getZ() - getZ() < 11.5;
  }

  private boolean intact(ServerLevel level) {
    var base = blockPosition();
    for (int x : new int[] {-6, 6})
      for (int z : new int[] {0, 11})
        if (!level.hasChunkAt(base.offset(x, 0, z))) return false;
    if (!level.getBlockState(base.below().south(10)).is(VaultContent.PEDESTAL.get())) return false;
    for (int z = 2; z <= 7; z++)
      for (int x = -1; x <= 1; x++)
        if (!level.getBlockState(base.offset(x, -1, z)).is(VaultContent.GRATE.get())) return false;
    return true;
  }

  private void row(ServerLevel server, int z, boolean lit) {
    for (int x = -1; x <= 1; x++) {
      var pos = blockPosition().offset(x, -1, z);
      if (!server.hasChunkAt(pos)) { cleanup = true; continue; }
      var state = server.getBlockState(pos);
      if (state.is(VaultContent.GRATE.get()) && state.getValue(VaultGrateBlock.LIT) != lit) {
        server.setBlockAndUpdate(pos, state.setValue(VaultGrateBlock.LIT, lit));
        if (lit) server.scheduleTick(pos, VaultContent.GRATE.get(), 10);
      }
    }
  }

  // Block ticks survive partial unloads. Only keep a warning if its owner is still here.
  static boolean activeFitting(ServerLevel level, BlockPos at, boolean vent) {
    var area = new AABB(at.north(4)).inflate(4, 1, 3);
    for (var smith : level.getEntitiesOfClass(VaultSmith.class, area)) {
      if (!smith.isAlive() || smith.isRemoved() || !smith.inside(smith.challenger)) continue;
      var base = smith.blockPosition();
      int x = Math.abs(base.getX() - at.getX()), z = at.getZ() - base.getZ();
      if (vent) {
        if (x == 4 && z == 4 && at.getY() == base.getY() && smith.vented()) return true;
      } else if (x <= 1 && z >= 2 && z <= 7 && at.getY() == base.getY() - 1
          && (smith.phase() == Phase.SLAM || smith.phase() == Phase.BRACE && smith.ticks() >= 5 * (z - 2)))
        return true;
    }
    return false;
  }

  private void cool(ServerLevel level) {
    cleanup = false;
    for (int z = 2; z <= 7; z++) row(level, z, false);
    for (int x : new int[] {-4, 4}) {
      var pos = blockPosition().offset(x, 0, 4);
      if (!level.hasChunkAt(pos)) { cleanup = true; continue; }
      var state = level.getBlockState(pos);
      if (state.is(VaultContent.VENT.get()) && state.getValue(VaultVentBlock.OPEN))
        level.setBlockAndUpdate(pos, state.setValue(VaultVentBlock.OPEN, false));
    }
  }

  private boolean lane(ServerPlayer p) {
    double z = p.getZ() - getZ();
    return Math.abs(p.getX() - getX()) < 1.5 && z >= 1.5 && z < 7.5;
  }

  private boolean clear(ServerPlayer p) {
    return level().clip(new ClipContext(p.getEyePosition(), position().add(0, 2, 0),
        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
  }

  void advance(ServerLevel level) {
    if (isRemoved() || !isAlive()) return;
    if (cleanup) cool(level);
    if (challenger == null) return;
    if (!inside(challenger) || !intact(level)) {
      enter(level, Phase.DORMANT);
      return;
    }
    elapsed++;
    if (phase() == Phase.BRACE && elapsed <= 25 && elapsed % 5 == 0) {
      row(level, 2 + elapsed / 5, true);
      if (elapsed == 25) VaultContent.cue(level, blockPosition().above(2), "groan");
    }
    if (elapsed >= duration()) enter(level, switch (phase()) {
      case WAKE, RESET -> Phase.BRACE;
      case BRACE -> Phase.SLAM;
      case SLAM -> Phase.EXPOSED;
      case EXPOSED -> Phase.RESET;
      default -> Phase.DORMANT;
    });
  }

  private void enter(ServerLevel level, Phase next) {
    entityData.set(PHASE, next.ordinal());
    entityData.set(START, level.getGameTime());
    elapsed = nextHit = 0;
    var pos = blockPosition().above(2);
    if (next != Phase.BRACE && next != Phase.SLAM && next != Phase.EXPOSED) {
      entityData.set(VENTED, false);
      cool(level);
    }
    switch (next) {
      case DORMANT -> {
        challenger = null;
        setHealth(getMaxHealth());
      }
      case WAKE -> {
        VaultContent.cue(level, pos, "wake");
        AnvilWork.message(challenger, "Dodge the glowing lane • Return when the grates cool");
      }
      case BRACE -> {
        row(level, 2, true);
        VaultContent.cue(level, pos, "intake");
        AnvilWork.message(challenger, "Step aside! • Use an empty hand on a side vent for more time");
      }
      case SLAM -> {
        VaultContent.cue(level, blockPosition().south(3), "slam");
        for (int z = 2; z <= 7; z++)
          level.sendParticles(ParticleTypes.FLAME, getX(), getY()+.22, getZ()+z, 12, .72, .12, .2, .02);
        if (lane(challenger) && clear(challenger))
          challenger.hurtServer(level, damageSources().mobAttack(this), 8);
      }
      case EXPOSED -> {
        for (int z = 2; z <= 7; z++) row(level, z, false);
        VaultContent.cue(level, pos, "release");
        AnvilWork.message(challenger, "Core exposed • Strike from the cooled grates");
      }
      case RESET -> AnvilWork.message(challenger, "Core sealed • " + (int)getHealth() + " health left");
      case DEFEATED -> {
        VaultContent.cue(level, pos, "victory");
        var reward = new ItemStack(VaultContent.IMPRINT.get());
        var p = challenger;
        challenger = null;
        if (!p.addItem(reward) && !reward.isEmpty()) {
          var drop = new ItemEntity(level, p.getX(), p.getY()+.5, p.getZ(), reward);
          drop.setTarget(p.getUUID());
          drop.setDefaultPickUpDelay();
          drop.setDeltaMovement(Vec3.ZERO);
          level.addFreshEntity(drop);
          AnvilWork.message(p, "Inventory full • Make room for your hammer imprint at your feet");
        } else AnvilWork.message(p, "Vault quiet • Hammer imprint recovered");
      }
    }
  }

  @Override
  public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
    var p = challenger;
    if (isRemoved() || !isAlive() || !inside(p) || p != source.getEntity() || p != source.getDirectEntity()
        || !source.is(DamageTypes.PLAYER_ATTACK) || !Float.isFinite(amount) || amount <= 0
        || !intact(level)) return false;
    if (phase() != Phase.EXPOSED || !lane(p) || !p.onGround() || Math.abs(p.getY() - getY()) > .13) {
      AnvilWork.message(p, phase() == Phase.EXPOSED ? "Strike from the cooled center grates" : "Core sealed • Wait for the grates to cool");
      return false;
    }
    if (elapsed < nextHit || getBoundingBox().distanceToSqr(p.getEyePosition()) > 9 || !clear(p)) return false;
    nextHit = elapsed + 10;
    float remaining = getHealth() - Math.min(8, amount);
    setHealth(Math.max(1, remaining));
    level.sendParticles(ParticleTypes.CRIT, getX(), getY()+2, getZ()+1.5, 10, .35, .35, .1, .15);
    if (remaining <= 0) enter(level, Phase.DEFEATED);
    else AnvilWork.message(p, "Core • " + (int)Math.ceil(remaining) + " health left");
    return true;
  }

  @Override
  protected void addAdditionalSaveData(ValueOutput out) {
    super.addAdditionalSaveData(out);
    out.putBoolean("VaultClaimed", phase() == Phase.DEFEATED);
    out.putBoolean("VaultCleanup", cleanup || challenger != null);
  }

  @Override
  protected void readAdditionalSaveData(ValueInput in) {
    super.readAdditionalSaveData(in);
    challenger = null;
    cleanup = in.read("VaultCleanup", com.mojang.serialization.Codec.BOOL).orElse(false);
    boolean claimed = in.read("VaultClaimed", com.mojang.serialization.Codec.BOOL).orElse(false);
    entityData.set(PHASE, (claimed ? Phase.DEFEATED : Phase.DORMANT).ordinal());
    entityData.set(VENTED, false);
    elapsed = nextHit = 0;
    setHealth(claimed ? 1 : getMaxHealth());
    setPersistenceRequired();
    setNoAi(true);
    setNoGravity(true);
  }
}
