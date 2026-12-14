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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/** A passive, fire-immune sniffer relative which approaches geodes and hardened specimens from the side. */
public class Cruncher extends Animal {
    public static final int CRUNCH_TICKS = 40;
    public static final int BITE_TICKS = 10;
    // The closed muzzle reaches 40 model pixels from the body center, plus half a block
    // to the specimen center. Geodes retain their original approach and chew.
    private static final int SPECIMEN_DISTANCE = 3;
    private static final EntityDataAccessor<BlockPos> BITE_TARGET =
            SynchedEntityData.defineId(Cruncher.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Long> BITE_START =
            SynchedEntityData.defineId(Cruncher.class, EntityDataSerializers.LONG);
    private int artifactChewTicks;
    public static final int TEST_BABY_AGE = -1200;
    private static final EntityDataAccessor<Boolean> CRUNCHING =
            SynchedEntityData.defineId(Cruncher.class, EntityDataSerializers.BOOLEAN);

    public Cruncher(EntityType<? extends Cruncher> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CRUNCHING, false);
        builder.define(BITE_TARGET, BlockPos.ZERO);
        builder.define(BITE_START, -1L);
    }

    public BlockPos biteTarget() {
        return entityData.get(BITE_TARGET);
    }

    public float biteTime(float partialTick) {
        long start = entityData.get(BITE_START);
        return start < 0 ? -1 : (level().getGameTime() - start) + partialTick;
    }

    public boolean isCrunching() {
        return entityData.get(CRUNCHING);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.15).add(Attributes.TEMPT_RANGE, 10.0);
    }

    /** A player deliberately feeds one artifact; deliver the reward immediately, with a cosmetic chew. */
    @Override
    public net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        var artifact=player.getItemInHand(hand);
        if (artifact.is(ExampleMod.SPECIMEN_ITEM.get())) {
            if (!SpecimenBlockEntity.read(artifact).hardened()) return net.minecraft.world.InteractionResult.PASS;
            if (level() instanceof ServerLevel)
                AnvilWork.message(player, "Place the hardened artifact near an adult Cruncher with room beside it");
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        if(artifact.is(ArchaeologyTableMenu.ARTIFACTS)) {
            if(!isAlive()||isBaby()||isCrunching())return net.minecraft.world.InteractionResult.PASS;
            if(level() instanceof ServerLevel server) {
                if(!player.getAbilities().instabuild)artifact.shrink(1);
                var scrap=new ItemStack(AncientAnvilContent.SCRAP_ITEM.get());
                if(!player.addItem(scrap)&&!scrap.isEmpty())server.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(server,player.getX(),player.getY()+.5,player.getZ(),scrap));
                beginChewing();
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        return super.mobInteract(player,hand);
    }

    private void beginChewing() {
        entityData.set(BITE_START, -1L);
        artifactChewTicks=CRUNCH_TICKS;
        entityData.set(CRUNCHING,true);
        getNavigation().stop();
        playSound(SoundEvents.GENERIC_EAT.value(),.8F,.7F);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if(level() instanceof ServerLevel&&artifactChewTicks>0) {
            getNavigation().stop();
            entityData.set(CRUNCHING,--artifactChewTicks>0);
        }
    }

    @Override
    public boolean isFood(ItemStack item) {
        return item.is(Items.WITHER_ROSE);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SNIFFER_IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SNIFFER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SNIFFER_DEATH;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CrunchGeodeGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.0, this::isFood, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean canMate(Animal partner) {
        return partner instanceof Cruncher && super.canMate(partner);
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return ExampleMod.CRUNCHER.get().create(level, net.minecraft.world.entity.EntitySpawnReason.BREEDING);
    }

    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal partner) {
        Block.popResource(level, blockPosition(), new ItemStack(ExampleMod.CRUNCHER_EGG_ITEM.get()));
        finalizeSpawnChildFromBreeding(level, partner, null);
    }

    private final class CrunchGeodeGoal extends Goal {
        private BlockPos target;
        private BlockPos stand;
        private SpecimenBlockEntity specimen;
        private int progress;
        private int nextSearch;
        private int timeout;
        private boolean finished;

        CrunchGeodeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!(level() instanceof ServerLevel level) || isBaby() || !isAlive()
                    || artifactChewTicks > 0 || tickCount < nextSearch || !EventHooks.canEntityGrief(level, Cruncher.this)) {
                return false;
            }
            nextSearch = tickCount + 40;
            ArrayList<BlockPos> candidates = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-8, -2, -8), blockPosition().offset(8, 2, 8))) {
                if (!level.hasChunkAt(pos)) continue;
                var state = level.getBlockState(pos);
                var study = GeodeFootprint.study(level, pos, state);
                if (state.is(ExampleMod.ANCIENT_GEODE.get())
                        || (study != null && study.volume().hardened()
                            && pos.getY() == study.getBlockPos().getY())) {
                    candidates.add(pos.immutable());
                }
            }
            candidates.sort(Comparator.comparingDouble(pos -> position().distanceToSqr(Vec3.atCenterOf(pos))));
            for (BlockPos candidate : candidates) {
                var study = SpecimenBlock.study(level, candidate);
                int distance = study == null ? 2 : SPECIMEN_DISTANCE;
                ArrayList<Direction> faces = new ArrayList<>();
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    faces.add(direction);
                }
                faces.sort(Comparator.comparingDouble(direction -> position().distanceToSqr(
                        Vec3.atBottomCenterOf(candidate.relative(direction, distance)))));
                for (Direction face : faces) {
                    BlockPos approach = candidate.relative(face, distance);
                    if (!level.hasChunkAt(approach) || !level.getBlockState(candidate.relative(face)).isAir()) continue;
                    if (study != null && !level.getBlockState(candidate.relative(face, 2)).isAir()) continue;
                    // Specimens may also sit on a one-block pedestal.
                    if (!canApproach(level, candidate, approach)) {
                        if (study == null || !canApproach(level, candidate, approach.below())) continue;
                        approach = approach.below();
                    }
                    target = candidate;
                    specimen = study;
                    stand = approach;
                    return true;
                }
            }
            return false;
        }

        private boolean canApproach(ServerLevel level, BlockPos candidate, BlockPos approach) {
            if (!level.getBlockState(approach).isAir()
                    || !level.getBlockState(approach.above()).isAir()
                    || !level.getBlockState(approach.below()).isFaceSturdy(level, approach.below(), Direction.UP)) {
                return false;
            }
            var path = getNavigation().createPath(approach, 0);
            if (path == null || !path.canReach()) return false;
            for (int i = 0; i < path.getNodeCount(); i++) {
                var node = path.getNode(i);
                if (node.x == candidate.getX() && node.z == candidate.getZ()) return false;
            }
            return true;
        }

        private boolean validTarget() {
            if (target == null || !level().hasChunkAt(target)) return false;
            if (specimen == null) return level().getBlockState(target).is(ExampleMod.ANCIENT_GEODE.get());
            return SpecimenBlock.study(level(), target) == specimen && specimen.volume().hardened()
                    && level() instanceof ServerLevel server && specimen.accessible(server, null);
        }

        @Override
        public boolean canContinueToUse() {
            return !finished && artifactChewTicks == 0 && !isBaby() && isAlive() && timeout < 240
                    && validTarget()
                    && level() instanceof ServerLevel level && EventHooks.canEntityGrief(level, Cruncher.this);
        }

        @Override
        public void start() {
            finished = false;
            progress = 0;
            timeout = 0;
            Vec3 approach = Vec3.atBottomCenterOf(stand);
            getNavigation().moveTo(approach.x, approach.y, approach.z, 1.1);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void interruptBite() {
            if (specimen != null && progress >= BITE_TICKS) {
                level().destroyBlockProgress(getId(), specimen.getBlockPos(), -1);
            }
            progress = 0;
            entityData.set(CRUNCHING, false);
            entityData.set(BITE_START, -1L);
        }

        @Override
        public void tick() {
            // The selector may tick a finished goal before it calls stop().
            // Keep the positions intact until stop() and never crunch twice.
            if (finished || !validTarget()) {
                return;
            }
            timeout++;
            Vec3 approach = Vec3.atBottomCenterOf(stand);
            Vec3 center = Vec3.atCenterOf(target);
            // Keep the muzzle level on approach. The model lifts the neck for a pedestal.
            getLookControl().setLookAt(center.x, specimen == null ? center.y : getEyePosition().y, center.z);
            // Navigation may finish early for a wide mob. Guide the final short
            // step toward the side waypoint before beginning the crunch.
            double error = position().distanceToSqr(approach);
            if (specimen != null && error < 1.44 && Math.abs(getY() - approach.y) < 0.1) {
                // A wide mob's last path node can be off-center. Ease into the stance
                // without circling it. Vanilla travel still resolves gravity and collisions.
                getNavigation().stop();
                if (error > 0.0025) {
                    Vec3 step = approach.subtract(position()).scale(0.1 / Math.max(0.25, Math.sqrt(error)));
                    setDeltaMovement(step.x, getDeltaMovement().y, step.z);
                    interruptBite();
                    return;
                }
            } else if (specimen != null || error > 0.8) {
                interruptBite();
                if (getNavigation().isDone()) {
                    getMoveControl().setWantedPosition(approach.x, approach.y, approach.z, 1.1);
                }
                if (timeout % 20 == 0) {
                    getNavigation().moveTo(approach.x, approach.y, approach.z, 1.1);
                }
                return;
            }
            var hit = level().clip(new ClipContext(getEyePosition(), center,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, Cruncher.this));
            if (!hit.getBlockPos().equals(target)) {
                interruptBite();
                return;
            }
            getNavigation().stop();
            if (specimen != null && progress == 0) {
                entityData.set(BITE_TARGET, target);
                entityData.set(BITE_START, level().getGameTime());
            }
            float yaw = (float) (Math.atan2(center.z - getZ(), center.x - getX()) * 180.0 / Math.PI) - 90.0F;
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
            entityData.set(CRUNCHING, true);
            if (++progress % BITE_TICKS == 0) {
                if (specimen == null) {
                    playSound(SoundEvents.STONE_BREAK, 0.7F, 0.65F);
                } else if (level() instanceof ServerLevel server) {
                    // Use the mob's own breaker id so player mining retains its separate progress.
                    boolean last = progress == CRUNCH_TICKS;
                    int stage = last ? -1 : progress * 10 / (CRUNCH_TICKS - BITE_TICKS) - 1;
                    server.destroyBlockProgress(getId(), specimen.getBlockPos(), stage);
                    if (!isSilent()) {
                        server.playSound(null, target, ExampleMod.CRUNCHER_BITE.get(), getSoundSource(),
                                last ? 1.0F : 0.8F, last ? 0.78F : 0.96F + getRandom().nextFloat() * 0.1F);
                    }
                    // Eject chips just outside the working face, at the tooth line.
                    double offset = 0.54 / SPECIMEN_DISTANCE;
                    var bite = center.add((stand.getX() - target.getX()) * offset,
                            target.getY() > stand.getY() ? -0.2 : 0.12,
                            (stand.getZ() - target.getZ()) * offset);
                    server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState()),
                            bite.x, bite.y, bite.z, 6, .08, .08, .08, .03);
                }
            }
            if (progress >= CRUNCH_TICKS && level() instanceof ServerLevel level
                    && EventHooks.canEntityGrief(level, Cruncher.this)) {
                if (specimen != null) {
                    specimen.crack();
                } else if (level.destroyBlock(target, false, Cruncher.this)) {
                    Block.popResource(level, target, ArchaeologyContent.specimen(level.getRandom(),true));
                }
                finished = true;
                entityData.set(CRUNCHING, false);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            if (!finished) interruptBite();
            target = null;
            specimen = null;
            stand = null;
            nextSearch = tickCount + 80;
        }
    }
}
