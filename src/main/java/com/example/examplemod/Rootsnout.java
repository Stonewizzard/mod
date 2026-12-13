package com.example.examplemod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** A grazer trained to tug a single exposed knot on command. It never searches for loot. */
public final class Rootsnout extends PathfinderMob {
  public static final int RELEASE = 40;
  public static final int DURATION = 60;
  private static final EntityDataAccessor<Integer> PULL =
      SynchedEntityData.defineId(Rootsnout.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Boolean> RAISED =
      SynchedEntityData.defineId(Rootsnout.class, EntityDataSerializers.BOOLEAN);

  // The immutable volume doubles as the study revision. Deliberately ephemeral: reloading,
  // moving the sample or changing the hand cancels the order instead of resuming a debit.
  private record Order(ServerPlayer player, InteractionHand hand, ItemStack roots,
      SpecimenBlockEntity study, SpecimenVolume volume, BlockPos stand) {}

  private Order order;
  private int approachTicks;
  private int wakingTicks;

  public Rootsnout(EntityType<? extends Rootsnout> type, Level level) {
    super(type, level);
    setPersistenceRequired();
  }

  public static AttributeSupplier.Builder createAttributes() {
    return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 18)
        .add(Attributes.MOVEMENT_SPEED, .18).add(Attributes.TEMPT_RANGE, 10);
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    super.defineSynchedData(builder);
    builder.define(PULL, 0);
    builder.define(RAISED, false);
  }

  public int pullTicks() {
    return entityData.get(PULL);
  }

  public boolean raisedPull() {
    return entityData.get(RAISED);
  }

  @Override
  protected void registerGoals() {
    goalSelector.addGoal(0, new FloatGoal(this));
    goalSelector.addGoal(1, new Goal() {
      {
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
      }

      @Override
      public boolean canUse() {
        return order != null || wakingTicks > 0;
      }
    });
    goalSelector.addGoal(2, new TemptGoal(this, 1, s -> s.is(Items.HANGING_ROOTS), false));
    goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1));
    goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6));
    goalSelector.addGoal(6, new RandomLookAroundGoal(this));
  }

  /** Consume the interaction on both sides so hanging roots cannot place against a locked study. */
  public static void offer(PlayerInteractEvent.RightClickBlock event) {
    var level = event.getLevel();
    var pos = event.getPos();
    if (event.isCanceled() || event.getUseItem() == net.minecraft.util.TriState.FALSE
        || event.getUseBlock() == net.minecraft.util.TriState.FALSE
        || !event.getItemStack().is(Items.HANGING_ROOTS) || !level.hasChunkAt(pos)
        || !(level.getBlockEntity(pos) instanceof SpecimenBlockEntity study)
        || !study.volume().braided()) return;
    event.setCancellationResult(InteractionResult.SUCCESS);
    event.setCanceled(true);
    if (!(level instanceof ServerLevel server) || !(event.getEntity() instanceof ServerPlayer player))
      return;
    var hit = event.getHitVec();
    if (!canWork(server, player, study) || study.target(hit) == SpecimenVolume.OUTSIDE
        || !visible(server, player, study.getBlockPos(), hit.getLocation())) return;
    AnvilWork.message(player, request(server, player, event.getHand(), study));
  }

  private static boolean canWork(ServerLevel level, ServerPlayer player, SpecimenBlockEntity study) {
    var pos = study.getBlockPos();
    return player.level() == level && player.isAlive() && !player.isRemoved()
        && !player.isSpectator() && player.getAbilities().mayBuild
        && player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64 && !study.isRemoved()
        && level.hasChunkAt(pos) && level.getWorldBorder().isWithinBounds(pos)
        && level.getBlockEntity(pos) == study && level.mayInteract(player, pos);
  }

  static boolean visible(ServerLevel level, ServerPlayer player, BlockPos pos, Vec3 point) {
    var eye = player.getEyePosition();
    double reach = player.blockInteractionRange() + .25;
    if (!(eye.distanceToSqr(point) <= reach * reach)) return false;
    var end = point.lerp(eye, -.001);
    for (var cell : BlockPos.betweenClosed(BlockPos.containing(eye), BlockPos.containing(end)))
      if (!level.hasChunkAt(cell)) return false;
    var first = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE,
        ClipContext.Fluid.NONE, player));
    return first.getType() == HitResult.Type.BLOCK && first.getBlockPos().equals(pos)
        && first.getLocation().distanceToSqr(point) < 1e-6;
  }

  private static String request(ServerLevel level, ServerPlayer player, InteractionHand hand,
      SpecimenBlockEntity study) {
    if (!study.volume().pullReady()) return "Brush the loose roots on the north face first";
    var target = study.getBlockPos();
    var helpers = new ArrayList<>(level.getEntitiesOfClass(Rootsnout.class, new AABB(target).inflate(8)));
    for (var mob : helpers) {
      var task = mob.order;
      if (task != null && (task.study == study || task.player == player))
        return "Already working • Keep holding the roots";
    }
    var stand = target.north(2);
    boolean inTheWay = false;
    helpers.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(Vec3.atBottomCenterOf(stand))));
    for (var mob : helpers) {
      if (mob.order != null) continue;
      var feet = Math.abs(mob.getY() - stand.getY()) < .1 ? stand : stand.below();
      if (pullSpace(feet).intersects(player.getBoundingBox())) {
        inTheWay = true;
        continue;
      }
      var task = new Order(player, hand, player.getItemInHand(hand), study, study.volume(), feet);
      if (!mob.ready(level, task) || !mob.lane(level, feet)) continue;
      mob.order = task;
      mob.approachTicks = 0;
      mob.getNavigation().stop();
      return player.getAbilities().instabuild ? "Rootsnout bracing • Keep holding the roots"
          : "Keep holding • Costs 1 hanging root at release";
    }
    if (inTheWay) return "You're in the Rootsnout's path • Stand to one side";
    return helpers.isEmpty() ? "Lead a Rootsnout nearby with hanging roots"
        : "Clear level ground north of the knot • Check mob griefing";
  }

  private boolean available() {
    return isAlive() && !isRemoved() && !isPassenger() && !isVehicle() && !isInWater();
  }

  private boolean ready(ServerLevel level, Order task) {
    return available() && EventHooks.canEntityGrief(level, this)
        && canWork(level, task.player, task.study) && task.study.volume() == task.volume
        && task.volume.pullReady() && task.volume.braided()
        && task.player.getItemInHand(task.hand) == task.roots && task.roots.is(Items.HANGING_ROOTS)
        && !task.roots.isEmpty() && !task.player.getCooldowns().isOnCooldown(task.roots)
        && supported(level, task.study.getBlockPos()) && workspace(level, task.stand);
  }

  private static boolean clear(ServerLevel level, AABB area) {
    for (var p : BlockPos.betweenClosed(BlockPos.containing(area.minX, area.minY, area.minZ),
        BlockPos.containing(area.maxX, area.maxY, area.maxZ))) {
      if (!level.isInWorldBounds(p) || !level.hasChunkAt(p)
          || !level.getWorldBorder().isWithinBounds(p)) return false;
      var state = level.getBlockState(p);
      if (!state.getFluidState().isEmpty() || !state.getCollisionShape(level, p).isEmpty())
        return false;
    }
    return true;
  }

  private static boolean supported(ServerLevel level, BlockPos feet) {
    var floor = feet.below();
    return level.hasChunkAt(floor) && level.isInWorldBounds(floor)
        && level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP);
  }

  /** Include the braced body, tail and the entire muzzle approach up to the exposed face. */
  private static AABB pullSpace(BlockPos feet) {
    var p = Vec3.atBottomCenterOf(feet);
    return new AABB(p.x - .61, p.y, p.z - 1.7, p.x + .61, p.y + 2.25, p.z + 1.499);
  }

  private boolean workspace(ServerLevel level, BlockPos feet) {
    var area = pullSpace(feet);
    return supported(level, feet) && clear(level, area)
        && level.getEntitiesOfClass(LivingEntity.class, area,
            e -> e != this && e.isAlive() && !e.isSpectator()).isEmpty();
  }

  // A short straight lead on a level floor avoids pathfinder searches into unloaded chunks.
  // Each overlapping sample checks the full body before the grazer takes another step.
  private boolean lane(ServerLevel level, BlockPos feet) {
    var end = Vec3.atBottomCenterOf(feet);
    double distance = position().distanceTo(end);
    if (Math.abs(end.y - getY()) > .08 || distance > 7 || (isNoAi() && distance > .001))
      return false;
    int steps = Math.max(1, (int) Math.ceil(distance * 4));
    for (int i = 0; i <= steps; i++) {
      var at = position().lerp(end, i / (double) steps);
      if (!supported(level, BlockPos.containing(at.x, end.y, at.z))
          || !clear(level, new AABB(at.x - .6, end.y, at.z - .6, at.x + .6, end.y + 2.25, at.z + .6)))
        return false;
    }
    return true;
  }

  void wakeOnMoss() {
    wakingTicks = 60;
  }

  @Override
  public void aiStep() {
    super.aiStep();
    if (wakingTicks > 0) wakingTicks--;
    if (order != null && level() instanceof ServerLevel level) advance(level);
  }

  void advance(ServerLevel level) {
    var task = order;
    if (task == null) return;
    int tick = pullTicks();
    if (tick >= DURATION || (tick < RELEASE ? !ready(level, task) : !workspace(level, task.stand))) {
      stopPull(tick < RELEASE);
      return;
    }
    getNavigation().stop();
    var delta = Vec3.atBottomCenterOf(task.stand).subtract(position());
    if (delta.lengthSqr() > 1e-6) {
      if (tick > 0 || ++approachTicks > 100 || !lane(level, task.stand)) {
        stopPull(tick < RELEASE);
        return;
      }
      float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
      face(yaw);
      var step = delta.scale(.14 / Math.max(.14, delta.length()));
      setDeltaMovement(step.x, getDeltaMovement().y, step.z);
      return;
    }

    face(0);
    setDeltaMovement(0, getDeltaMovement().y, 0);
    entityData.set(RAISED, task.stand.getY() < task.study.getBlockPos().getY());
    entityData.set(PULL, ++tick);
    if (tick != RELEASE) return;
    if (!task.study.loosenBraid()) {
      stopPull(true);
      return;
    }
    if (!task.player.getAbilities().instabuild) task.roots.shrink(1);
    var pos = task.study.getBlockPos();
    var roots = Blocks.HANGING_ROOTS.defaultBlockState();
    level.playSound(null, pos, roots.getSoundType(level, pos, this).getBreakSound(),
        getSoundSource(), .9F, .75F);
    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, roots),
        pos.getX() + .5, pos.getY() + .625, pos.getZ() - .06, 8, .08, .05, .03, .025);
    AnvilWork.message(task.player, "Braid loosened • Resume excavation");
  }

  private void face(float yaw) {
    setYRot(yaw);
    yBodyRot = yaw;
    yHeadRot = yaw;
    setXRot(0);
  }

  private void stopPull(boolean interrupted) {
    if (interrupted && order.player.isAlive() && !order.player.isRemoved())
      AnvilWork.message(order.player, pullSpace(order.stand).intersects(order.player.getBoundingBox())
          ? "Stand to one side and try again • No roots spent" : "Pull interrupted • No roots spent");
    order = null;
    entityData.set(PULL, 0);
    entityData.set(RAISED, false);
    getNavigation().stop();
  }
}
