package com.example.examplemod;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A planted fossil is an inventory of one until a living animal takes its place. */
public final class RootsnoutBed extends BlockEntity {
  // Five loaded minutes. Reserve the final nine seconds for unfolding and standing.
  static final int DURATION = 5 * 60 * 20;
  private ItemStack fossil = ItemStack.EMPTY;
  private boolean refundable;
  private int age;
  private int retry;

  public RootsnoutBed(BlockPos pos, BlockState state) {
    super(RootsnoutContent.BED_ENTITY.get(), pos, state);
  }

  void plant(ItemStack fossil, boolean refundable) {
    this.fossil = fossil;
    this.refundable = refundable;
    setChanged();
  }

  public float growth(float partial) {
    return Math.min(1, (age + partial) / DURATION);
  }

  static void tick(Level level, BlockPos pos, BlockState state, RootsnoutBed bed) {
    if (bed.isRemoved()) return;
    if (bed.age < DURATION) bed.age++;
    if (!(level instanceof ServerLevel server) || bed.fossil.isEmpty()) return;
    if (bed.age < DURATION) {
      bed.setChanged();
      int stage = bed.age * 4 / DURATION;
      if (stage != state.getValue(RootsnoutBedBlock.STAGE)) {
        level.setBlockAndUpdate(pos, state.setValue(RootsnoutBedBlock.STAGE, stage));
        server.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + .5, pos.getY() + 1.2,
            pos.getZ() + .5, 5, .25, .15, .25, 0);
        server.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, .6F, .7F + stage * .15F);
      }
    } else if (bed.retry-- <= 0) {
      bed.retry = 19;
      bed.emerge(server, pos);
    }
  }

  private void emerge(ServerLevel level, BlockPos pos) {
    var mob = RootsnoutContent.ROOTSNOUT.get().create(level, EntitySpawnReason.TRIGGERED);
    if (mob == null) return;
    var at = Vec3.atBottomCenterOf(pos.above());
    mob.snapTo(at.x, at.y, at.z, 0, 0);
    var bounds = mob.getBoundingBox();
    for (var cell : BlockPos.betweenClosed(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
        BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ))) {
      if (!level.isInWorldBounds(cell) || !level.hasChunkAt(cell)
          || !level.getWorldBorder().isWithinBounds(cell)) return;
    }
    if (!level.noCollision(mob) || !level.getEntitiesOfClass(LivingEntity.class, bounds,
        e -> e.isAlive() && !e.isSpectator()).isEmpty()) return;
    mob.setCustomName(fossil.get(DataComponents.CUSTOM_NAME));
    mob.wakeOnMoss();
    if (!level.addFreshEntity(mob)) return;
    var seed = fossil;
    fossil = ItemStack.EMPTY;
    if (isRemoved() || !level.setBlockAndUpdate(pos, Blocks.ROOTED_DIRT.defaultBlockState())) {
      if (!isRemoved()) fossil = seed;
      mob.discard();
      return;
    }
    level.playSound(null, pos, SoundEvents.SNIFFER_EGG_HATCH, SoundSource.NEUTRAL, .8F, 1.25F);
    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y + .5, at.z, 9, .5, .45, .5, 0);
  }

  @Override
  public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    if (level instanceof ServerLevel server && refundable && !fossil.isEmpty()) {
      var seed = fossil;
      fossil = ItemStack.EMPTY;
      Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), seed);
    }
    super.preRemoveSideEffects(pos, state);
  }

  @Override
  protected void saveAdditional(ValueOutput out) {
    super.saveAdditional(out);
    out.putInt("Age", age);
    out.putBoolean("Refund", refundable);
    if (!fossil.isEmpty()) out.store("Fossil", ItemStack.CODEC, fossil);
  }

  @Override
  protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    age = Math.clamp(in.read("Age", Codec.INT).orElse(0), 0, DURATION);
    refundable = in.read("Refund", Codec.BOOL).orElse(false);
    fossil = in.read("Fossil", ItemStack.CODEC).filter(s -> s.getCount() == 1
        && s.is(RootsnoutContent.FOSSIL.get())).orElse(ItemStack.EMPTY);
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    var tag = new CompoundTag();
    tag.putInt("Age", age);
    return tag;
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
}
