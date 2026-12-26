package com.example.examplemod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Attackable face of the sealed tool. The workshop owns the only inventory,
 * draws the silk, and replaces this entity after a chunk reload. */
public final class SpindleCocoon extends Entity {
  SpindleCocoon(EntityType<SpindleCocoon> type, Level level) {
    super(type, level);
    noPhysics = true;
  }

  static SpindleCocoon spawn(ServerLevel server, BlockPos bed) {
    var shell = new SpindleCocoon(WorkshopContent.COCOON.get(), server);
    shell.setPos(bed.getX() + .5, bed.getY() + 15 / 16.0, bed.getZ() + .5);
    return server.addFreshEntity(shell) ? shell : null;
  }

  @Override protected void defineSynchedData(SynchedEntityData.Builder data) {}
  @Override protected void readAdditionalSaveData(ValueInput input) {}
  @Override protected void addAdditionalSaveData(ValueOutput output) {}
  @Override public boolean isPickable() { return true; }
  @Override public boolean canBeHitByProjectile() { return false; }
  @Override public PushReaction getPistonPushReaction() { return PushReaction.IGNORE_ENTITY; }
  @Override public boolean isIgnoringBlockTriggers() { return true; }
  @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

  private WorkshopBlockEntity bed() {
    var pos = blockPosition();
    if (isRemoved() || !level().hasChunkAt(pos)
        || !(level().getBlockEntity(pos) instanceof WorkshopBlockEntity be)
        || be.shell() != this || be.isRemoved() || !be.formed()) return null;
    var p = be.process();
    return p.cocoon && p.ticks == 0 && !p.target.isEmpty() ? be : null;
  }

  @Override public void tick() {
    if (level() instanceof ServerLevel && bed() == null) discard();
  }

  @Override public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    if (player instanceof ServerPlayer) {
      var be = bed();
      if (be != null) AnvilWork.message(player, WorkshopArray.cocoonHint(be.process().target));
    }
    return InteractionResult.SUCCESS;
  }

  // Use the vanilla interaction-entity attack hook. One direct punch opens
  // the seal without consuming weapon durability or processing combat loot.
  @Override public boolean skipAttackInteraction(Entity source) {
    if (source instanceof ServerPlayer player && player.level() == level()) {
      var be = bed();
      if (be != null && RunicLink.canTouch(player, blockPosition()) && be.refresh(player.level())
          && bed() == be && WorkshopPattern.of(be.kind(), be.layout())
              .missing(player.level(), blockPosition(), be.front(), player) == null)
        open(player.level(), be);
    }
    return true;
  }

  private void open(ServerLevel server, WorkshopBlockEntity be) {
    // Reserve the slot before spawning the drop. A second hit on an old
    // entity can never release this tool or a later tool on the same bed.
    var p = be.process();
    var tool = p.target;
    p.target = ItemStack.EMPTY;
    p.cocoon = false;
    var drop = new ReleasedTool(server, this, tool, be.front());
    if (!drop.spawn(server, be)) {
      p.target = tool;
      p.cocoon = true;
      return;
    }
    be.clearShell();
    be.sync();
    server.playSound(null, blockPosition(), SoundEvents.COBWEB_BREAK, SoundSource.BLOCKS, 1, 1.1F);
    server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBWEB.defaultBlockState()),
        getX(), getY() + .24, getZ(), 28, .24, .12, .18, .08);
    server.sendParticles(ParticleTypes.END_ROD, getX(), getY() + .24, getZ(), 6, .22, .12, .18, .035);
  }

  // Only the server's new item needs this hook. It keeps the vanilla ITEM type,
  // stack, velocity, save format and pickup delay. All eligible tools use ordinary drops.
  private static final class ReleasedTool extends ItemEntity {
    private ClientboundBlockEntityDataPacket openedBed;

    ReleasedTool(ServerLevel server, SpindleCocoon shell, ItemStack tool, Direction front) {
      super(server, shell.getX(), shell.getY() + .18, shell.getZ(), tool.copy(),
          front.getStepX() * .08, .14, front.getStepZ() * .08);
      setDefaultPickUpDelay();
    }

    boolean spawn(ServerLevel server, WorkshopBlockEntity be) {
      openedBed = be.getUpdatePacket();
      try {
        return server.addFreshEntity(this);
      } finally {
        // An observer who starts tracking the drop later may see a different repair.
        openedBed = null;
      }
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity tracker) {
      var item = super.getAddEntityPacket(tracker);
      // Initial pairing occurs after veto and UUID checks. NeoForge flattens this
      // into the vanilla pairing bundle, applied in order in a single client task.
      return openedBed == null ? item : new ClientboundBundlePacket(List.of(openedBed, item));
    }
  }
}
