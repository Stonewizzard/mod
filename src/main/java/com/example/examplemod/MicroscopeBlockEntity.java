package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Two physical slides. Only the server transfers items. Looking through the eyepiece never does. */
public final class MicroscopeBlockEntity extends BlockEntity {
  private final ItemStack[] slides = {ItemStack.EMPTY, ItemStack.EMPTY};

  public MicroscopeBlockEntity(BlockPos pos, BlockState state) {
    super(LabContent.SCOPE_ENTITY.get(), pos, state);
  }

  public ItemStack part(int slot) {
    return slides[slot].copy();
  }

  int occupiedSlides() {
    return (slides[0].isEmpty() ? 0 : 1) | (slides[1].isEmpty() ? 0 : 2);
  }

  public boolean empty() {
    return slides[0].isEmpty() && slides[1].isEmpty();
  }

  void handle(ServerLevel server, ServerPlayer player, int side) {
    var held = player.getMainHandItem();
    if (held.isEmpty()) {
      if (!player.isShiftKeyDown() || !player.getOffhandItem().isEmpty()) {
        if (empty()) message(player, "place");
        else if (!player.getOffhandItem().isEmpty()) message(player, "hands");
        return;
      }
      if (slides[side].isEmpty()) {
        message(player, empty() ? "place" : "other");
        return;
      }
      // Release into the confirmed empty hand, even with every other inventory slot full.
      var part = slides[side];
      slides[side] = ItemStack.EMPTY;
      player.setItemInHand(InteractionHand.MAIN_HAND, part);
      message(player, "return");
    } else {
      if (player.isShiftKeyDown() || !LabPart.accepts(held)) {
        message(player, "place");
        return;
      }
      if (!slides[side].isEmpty()) {
        message(player, slides[1-side].isEmpty() ? "occupied" : "full");
        return;
      }
      slides[side] = held.copyWithCount(1);
      player.setItemInHand(InteractionHand.MAIN_HAND, held.copyWithCount(held.getCount() - 1));
      message(player, "inspect");
    }
    player.containerMenu.broadcastChanges();
    setChanged();
    server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    server.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS,
        .38F, slides[side].isEmpty() ? .8F : 1.45F);
  }

  private static void message(ServerPlayer player, String key) {
    player.connection.send(new ClientboundSetActionBarTextPacket(
        Component.translatable("lab.examplemod.scope." + key)));
  }

  @Override
  protected void saveAdditional(ValueOutput out) {
    super.saveAdditional(out);
    store(out, false);
  }

  private void store(ValueOutput out, boolean visual) {
    for (int i = 0; i < slides.length; i++)
      if (!slides[i].isEmpty())
        out.store("Slide" + i, ItemStack.CODEC, visual ? LabPart.display(slides[i]) : slides[i]);
  }

  @Override
  protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    for (int i = 0; i < slides.length; i++)
      slides[i] = in.read("Slide" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY);
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
    // Empty updates must clear both lenses after the last component is reclaimed.
    out.putBoolean("Display", true);
    store(out, true);
    return out.buildResult();
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  @Override
  public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    if (level instanceof ServerLevel server) {
      for (int i = 0; i < slides.length; i++) {
        var part = slides[i];
        slides[i] = ItemStack.EMPTY;
        if (!part.isEmpty())
          Containers.dropItemStack(server, pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5, part);
      }
    }
    super.preRemoveSideEffects(pos, state);
  }
}
