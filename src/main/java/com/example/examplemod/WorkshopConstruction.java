package com.example.examplemod;

import java.util.ArrayList;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/** One inventory-backed block per use of an unfinished workshop rune. */
final class WorkshopConstruction {
  private WorkshopConstruction() {}

  static String placeNext(ServerLevel level, WorkshopBlockEntity be, ServerPlayer player) {
    var plan = be.plan();
    var origin = be.getBlockPos();
    var front = be.front();
    var missing = new ArrayList<WorkshopPattern.Cell>();
    String water = null;
    int total = 0;
    for (var cell : plan.cells) {
      char symbol = cell.symbol();
      if (symbol == '@') continue;
      var at = cell.at(origin, front);
      if (!level.isInWorldBounds(at) || !level.hasChunkAt(at) || !level.getWorldBorder().isWithinBounds(at)
          || !level.mayInteract(player, at)) return "Cannot build at " + at.toShortString();
      var actual = level.getBlockState(at);
      var expected = cell.state(plan.rune(), front);
      if (symbol == '_') {
        if (!actual.isAir()) return "Clear space at " + at.toShortString();
        continue;
      }
      if (symbol == 'w') {
        if (actual != expected && water == null) water = "Place a water source at " + at.toShortString();
        continue;
      }
      total++;
      if (actual == expected) continue;
      if (!actual.isAir() || level.getBlockEntity(at) != null)
        return "Check " + name(expected) + " at " + at.toShortString() + " • Block or facing mismatch";
      missing.add(cell);
    }
    if (missing.isEmpty()) return water == null ? "Check the frame" : water;
    var inventory = player.getInventory();
    String needed = null;
    for (var cell : missing) {
      // Do not wall off the controller when a different material runs out.
      if (cell.x() == 0 && cell.y() == 0 && cell.z() < 0 && missing.size() > 1) continue;
      var state = cell.state(plan.rune(), front);
      for (int i = 0; i < inventory.getContainerSize(); i++) {
        var stack = inventory.getItem(i);
        if (!stack.isEmpty() && stack.is(state.getBlock().asItem()))
          return place(level, be, player, cell, stack, total - missing.size() + 1, total, water);
      }
      if (needed == null) needed = "Need " + name(state);
    }
    return needed == null ? "Check the frame" : needed;
  }

  private static String place(ServerLevel level, WorkshopBlockEntity be, ServerPlayer player,
      WorkshopPattern.Cell next, ItemStack material, int progress, int total, String water) {
    var plan = be.plan();
    var origin = be.getBlockPos();
    var front = be.front();
    var at = next.at(origin, front);
    var state = next.state(plan.rune(), front);
    if (!player.mayUseItemAt(at, Direction.UP, material) || !state.canSurvive(level, at)
        || !level.isUnobstructed(state, at, CollisionContext.empty()))
      return "Keep clear of " + at.toShortString();

    // Use the plan's exact facing and sluice axis, independent of the player's yaw.
    var snapshot = BlockSnapshot.create(level.dimension(), level, at);
    if (!level.setBlock(at, state, Block.UPDATE_CLIENTS)) return "Cannot place " + name(state);
    if (EventHooks.onBlockPlace(player, snapshot, Direction.UP) || level.getBlockState(at) != state) {
      snapshot.restore(Block.UPDATE_CLIENTS);
      return "Placement cancelled";
    }
    if (!player.getAbilities().instabuild) material.shrink(1);
    player.getInventory().setChanged();
    player.containerMenu.broadcastChanges();
    level.updateNeighborsAt(at, state.getBlock());
    level.gameEvent(player, GameEvent.BLOCK_PLACE, at);
    var sound = state.getSoundType(level, at, player);
    level.playSound(null, at, sound.getPlaceSound(), SoundSource.BLOCKS,
        (sound.getVolume() + 1) / 2, sound.getPitch() * .8F);
    if (be.refresh(level)) return "Structure complete";
    if (progress == total && water != null) return water;
    return name(state) + " • " + progress + " / " + total;
  }

  private static String name(BlockState state) {
    return new ItemStack(state.getBlock()).getHoverName().getString();
  }
}
