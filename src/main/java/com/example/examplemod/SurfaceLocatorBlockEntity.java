package com.example.examplemod;

import java.lang.ref.WeakReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;

/** A short-lived public pointer. There is no inventory, persistent study reference or input hook. */
public final class SurfaceLocatorBlockEntity extends BlockEntity {
  public record Mark(Vec3 local, Direction face, float edge) {}
  static final int SETTLE = 10, SEARCH = 300, HOLD = 1200;
  private WeakReference<ServerPlayer> operator = new WeakReference<>(null);
  private LabFocus focus;
  private LabFocus.Spot candidate;
  private int steady;
  private int remaining;
  private boolean seeking;
  private Mark mark;

  public SurfaceLocatorBlockEntity(BlockPos pos, BlockState state) {
    super(LabContent.LOCATOR_ENTITY.get(), pos, state);
  }

  public boolean seeking() { return seeking; }
  public Mark mark() { return mark; }

  public boolean visible(Vec3 camera, Entity viewer) {
    return level != null && mark != null && LabFocus.visible(level, viewer, camera,
        Vec3.atLowerCornerOf(worldPosition).add(mark.local), mark.face);
  }

  private BlockPos contact() {
    return worldPosition.relative(getBlockState().getValue(SurfaceLocatorBlock.FACING).getOpposite());
  }

  private boolean eligible(ServerPlayer p) {
    return p != null && p.level() == level && !p.isRemoved() && p.isAlive() && !p.isSpectator()
        && p.getAbilities().mayBuild && p.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 100;
  }

  void activate(ServerLevel server, ServerPlayer player) {
    if (focus != null && operator.get() != player && eligible(operator.get()) && focus.present(server, contact())) {
      say(player, "busy");
      return;
    }
    if (player.isShiftKeyDown() || focus != null) {
      clear(server);
      say(player, "off");
      return;
    }
    var target = LabFocus.begin(server, contact(), player);
    if (target == null) {
      say(player, "missing");
      return;
    }
    operator = new WeakReference<>(player);
    focus = target;
    seeking = true;
    remaining = SEARCH;
    say(player, "aim");
    update(server, .85F);
    server.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
  }

  void advance(ServerLevel server) {
    if (focus == null) return;
    var p = operator.get();
    if (!eligible(p) || --remaining <= 0 || !focus.present(server, contact())) {
      clear(server);
      return;
    }
    if (seeking) {
      if (!p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty()) {
        clear(server);
        return;
      }
      var spot = focus.sight(server, p);
      if (spot == null || candidate == null || candidate.grain() != spot.grain()
          || candidate.face() != spot.face()) steady = 0;
      candidate = spot;
      if (spot != null && ++steady >= SETTLE) {
        mark = new Mark(spot.point().subtract(Vec3.atLowerCornerOf(worldPosition)), spot.face(), spot.edge());
        seeking = false;
        candidate = null;
        remaining = HOLD;
        say(p, "held");
        update(server, 1.55F);
      }
    }
    server.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
  }

  private void clear(ServerLevel server) {
    operator.clear();
    candidate = null;
    focus = null;
    mark = null;
    steady = 0;
    seeking = false;
    update(server, .6F);
  }

  private void update(ServerLevel server, float pitch) {
    server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    server.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .35F, pitch);
  }

  private static void say(ServerPlayer p, String key) {
    p.connection.send(new ClientboundSetActionBarTextPacket(
        Component.translatable("lab.examplemod.locator." + key)));
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    var tag = new CompoundTag();
    tag.putBoolean("Seeking", seeking);
    if (mark != null) {
      tag.putString("Face", mark.face.getSerializedName());
      tag.putFloat("Edge", mark.edge);
      tag.putFloat("X", (float) mark.local.x);
      tag.putFloat("Y", (float) mark.local.y);
      tag.putFloat("Z", (float) mark.local.z);
    }
    return tag;
  }

  @Override
  protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    if (level == null || !level.isClientSide()) return;
    seeking = in.getBooleanOr("Seeking", false);
    var face = Direction.byName(in.getStringOr("Face", ""));
    var local = new Vec3(in.getFloatOr("X", 0), in.getFloatOr("Y", 0), in.getFloatOr("Z", 0));
    float edge = in.getFloatOr("Edge", 0);
    mark = face != null && local.lengthSqr() < 64 && edge > 0 && edge <= 1
        ? new Mark(local, face, edge) : null;
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
}
