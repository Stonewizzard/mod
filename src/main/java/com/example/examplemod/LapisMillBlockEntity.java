package com.example.examplemod;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;

/** One held gem. Only the instant the teeth meet converts that stack to banked experience. */
public final class LapisMillBlockEntity extends BlockEntity implements RunicLink.Device {
  private static final int CONTACT = 48, DURATION = 64;
  private RunicLink link = RunicLink.UNBOUND;
  private ItemStack gem = ItemStack.EMPTY;
  private Direction.Axis axis = Direction.Axis.X;
  private int ticks = -1;
  private ServerPlayer operator;

  // The same transaction commits the bank transfer and the material used to fund it.
  private final SnapshotJournal<ItemStack> payment = new SnapshotJournal<>() {
    @Override protected ItemStack createSnapshot() { return gem; }
    @Override protected void revertToSnapshot(ItemStack stack) { gem = stack; }
    @Override protected void onRootCommit(ItemStack stack) { setChanged(); }
  };

  public LapisMillBlockEntity(BlockPos pos, BlockState state) {
    super(RunicContent.MILL_ENTITY.get(), pos, state);
  }

  public boolean loaded() { return !gem.isEmpty(); }
  public boolean bound() { return link.bound(); }
  public RunicLink link() { return link; }
  public boolean active() { return ticks >= 0; }
  public int ticks() { return ticks; }

  public float progress(float partialTick) {
    return active() ? Math.clamp((ticks + partialTick) / DURATION, 0F, 1F) : 0;
  }

  public boolean assembled() { return formed(axis()); }

  private boolean formed(Direction.Axis along) {
    if (level == null) return false;
    var stone = RunicContent.STONE.get();
    return along == Direction.Axis.X
        ? InwardRunes.matches(level, worldPosition, stone, Direction.EAST, Direction.WEST)
        : InwardRunes.matches(level, worldPosition, stone, Direction.NORTH, Direction.SOUTH);
  }

  public Direction.Axis axis() {
    if (active()) return axis;
    return !formed(Direction.Axis.X) && formed(Direction.Axis.Z) ? Direction.Axis.Z : Direction.Axis.X;
  }

  private boolean permitted(ServerPlayer p) {
    return level instanceof ServerLevel server && p.level() == server && !isRemoved()
        && !p.isRemoved() && RunicLink.canTouch(p, worldPosition)
        && server.getBlockEntity(worldPosition) == this;
  }

  @Override
  public boolean bind(ServerPlayer player, RunicLink selection, BlockHitResult hit) {
    if (!permitted(player) || !worldPosition.equals(hit.getBlockPos())
        || !selection.canBind(player, worldPosition)) return false;
    if (active()) {
      AnvilWork.message(player, "Wait for the grinding stones to open before relinking");
      return false;
    }
    link = selection;
    sync();
    return true;
  }

  void interact(ServerPlayer player, InteractionHand hand) {
    if (!permitted(player)) return;
    var held = player.getItemInHand(hand);
    if (active()) {
      AnvilWork.message(player, "Wait for the grinding stones to open");
      return;
    }
    if (!loaded()) {
      if (!held.is(Items.LAPIS_LAZULI)) {
        AnvilWork.message(player, "Place one lapis • +" + RunicCosts.lapis() + " XP • " + link.status(player));
        return;
      }
      gem = held.copyWithCount(1);
      if (!player.getAbilities().instabuild) held.shrink(1);
      sync();
      level.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .55F, 1.3F);
      AnvilWork.message(player, "Empty hand to grind • +" + RunicCosts.lapis() + " XP • " + link.status(player));
    } else if (!held.isEmpty()) {
      AnvilWork.message(player, "Empty hand to grind • Sneak with empty hand to take lapis");
    } else if (player.isShiftKeyDown()) {
      var returned = gem;
      gem = ItemStack.EMPTY;
      sync();
      player.setItemInHand(hand, returned);
    } else if (!assembled()) {
      AnvilWork.message(player, "Face two opposite grinding stones toward the mill");
    } else if (!link.canCredit(player, RunicCosts.lapis())) {
      AnvilWork.message(player, blocked(player));
    } else {
      axis = axis();
      operator = player;
      ticks = 0;
      sync();
      level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, .55F, .7F);
    }
  }

  private String blocked(ServerPlayer player) {
    if (!bound()) return "Use a Linking Rod on the Ancient Anvil, then on this mill";
    return "Need room for " + RunicCosts.lapis() + " XP • " + link.status(player);
  }

  private void sync() {
    setChanged();
    if (level instanceof ServerLevel server)
      server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
  }

  private void stop() {
    ticks = -1;
    operator = null;
    sync();
  }

  static void tick(Level level, BlockPos pos, BlockState state, LapisMillBlockEntity mill) {
    if (!mill.active()) return;
    if (level instanceof ServerLevel server) mill.advance(server);
    else mill.ticks = Math.min(mill.ticks + 1, mill.loaded() ? CONTACT - 1 : DURATION);
  }

  private void advance(ServerLevel server) {
    if (ticks < CONTACT) {
      if (operator == null || !permitted(operator)
          || operator.distanceToSqr(Vec3.atCenterOf(worldPosition)) > 36 || !formed(axis)) {
        if (operator != null && !operator.isRemoved())
          AnvilWork.message(operator, "Mill stopped • Stay nearby and keep the arrows facing in");
        stop();
        return;
      }
      if (++ticks < CONTACT) return;
      int points = RunicCosts.lapis();
      if (!link.credit(operator, points, tx -> {
        if (!gem.is(Items.LAPIS_LAZULI) || gem.getCount() != 1) return false;
        payment.updateSnapshots(tx);
        gem = ItemStack.EMPTY;
        return true;
      })) {
        AnvilWork.message(operator, blocked(operator));
        stop();
        return;
      }
      AnvilWork.message(operator, "+" + points + " XP • " + link.status(operator));
      operator = null;
      sync();
      server.playSound(null, worldPosition, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, .7F, .8F);
      var at = Vec3.atCenterOf(worldPosition);
      server.sendParticles(new DustParticleOptions(0x306AFC, 1.1F),
          at.x, at.y + .14, at.z, 14, .12, .08, .12, .025);
      return;
    }
    // After contact the release is cosmetic. Never replay the payment or create an XP orb.
    double t = (double) (++ticks - CONTACT) / (DURATION - CONTACT);
    var p = Vec3.atCenterOf(worldPosition).lerp(Vec3.atCenterOf(link.pos()), t)
        .add(0, .18 + 1.2 * t + Math.sin(Math.PI * t), 0);
    if (server.hasChunkAt(BlockPos.containing(p)))
      server.sendParticles(new DustParticleOptions(0x75F9D4, 1.2F), p.x, p.y, p.z, 3, .04, .04, .04, .01);
    if (ticks >= DURATION) {
      if (server.hasChunkAt(link.pos()))
        server.playSound(null, link.pos(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, .6F, 1.15F);
      stop();
    }
  }

  @Override
  public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    if (level instanceof ServerLevel server && loaded()) {
      var refund = gem;
      gem = ItemStack.EMPTY;
      Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), refund);
    }
    operator = null;
    ticks = -1;
    super.preRemoveSideEffects(pos, state);
  }

  @Override
  protected void saveAdditional(ValueOutput out) {
    super.saveAdditional(out);
    link.write(out);
    if (loaded()) out.store("Gem", ItemStack.CODEC, gem);
  }

  @Override
  protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    link = RunicLink.read(in);
    gem = in.read("Gem", ItemStack.CODEC).filter(s -> s.is(Items.LAPIS_LAZULI) && s.getCount() == 1)
        .orElse(ItemStack.EMPTY);
    operator = null;
    ticks = in.read("Motion", Codec.INT).orElse(-1);
    axis = in.read("AlongZ", Codec.BOOL).orElse(false) ? Direction.Axis.Z : Direction.Axis.X;
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    // Only clients resume a running animation. Reloading the world requires a fresh activation.
    var tag = saveCustomOnly(registries);
    tag.putInt("Motion", ticks);
    tag.putBoolean("AlongZ", axis == Direction.Axis.Z);
    return tag;
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
}
