package com.example.examplemod;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Exercise the standalone Creative item through the same click as a player. */
final class StandaloneBuilderTests {
  static void run(GameTestHelper h, BlockPos middle) {
    check(h, middle, WorkshopKind.BELL, 2, 4, 7);
    check(h, middle, WorkshopKind.GRAFTING, 1, 3, 5);
  }

  private static void check(GameTestHelper h, BlockPos middle, WorkshopKind kind, int offset, int maxX, int height) {
    var level = h.getLevel();
    var block = WorkshopContent.RUNES.get(kind).get();
    var stack = new ItemStack(block);
    if (stack.isEmpty() || WorkshopContent.ITEMS.stream().filter(item -> stack.is(item.get())).count() != 1)
      throw h.assertionException("Expected a single " + kind.title + " in the Creative tab");
    // GameTestHelper's mock always reports Creative, even after switching modes.
    var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "StationBuilder"));
    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    for (var front : Direction.Plane.HORIZONTAL) {
      // Click the midpoint of the front edge.
      var edge = middle.relative(front, offset);
      var ground = edge.below();
      level.setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState());
      var hit = new BlockHitResult(Vec3.atBottomCenterOf(edge), Direction.UP, ground, false);
      var context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
      var feet = Vec3.atBottomCenterOf(edge.relative(front, 3));
      player.snapTo(feet.x, feet.y, feet.z, front.getOpposite().toYRot(), 28);
      var right = front.getCounterClockWise();
      var corner = middle.relative(front, -2).relative(right, maxX).above(height - 1);
      var volume = BlockPos.betweenClosed(edge.relative(right, -4), corner);

      player.setGameMode(GameType.SURVIVAL);
      if (stack.getItem().useOn(context) != InteractionResult.FAIL)
        throw h.assertionException(kind.title + " placed in Survival");
      player.setGameMode(GameType.CREATIVE);
      player.getAbilities().mayBuild = false;
      if (stack.getItem().useOn(context) != InteractionResult.FAIL)
        throw h.assertionException(kind.title + " bypassed build permissions");
      player.getAbilities().mayBuild = true;
      level.setBlockAndUpdate(corner, Blocks.BARREL.defaultBlockState());
      var barrel = level.getBlockEntity(corner);
      if (stack.getItem().useOn(context) != InteractionResult.FAIL || level.getBlockEntity(corner) != barrel)
        throw h.assertionException(kind.title + " overwrote an obstructing barrel " + front);
      level.removeBlock(corner, false);
      for (var pos : volume)
        if (!level.isEmptyBlock(pos)) throw h.assertionException("Partial " + kind.title + " left at " + pos);

      if (!stack.getItem().useOn(context).consumesAction()
          || !(level.getBlockEntity(middle) instanceof WorkshopBlockEntity be)
          || be.kind() != kind || !be.refresh(level) || be.front() != front
          || !be.getBlockState().getValue(WorkshopBlock.INSET) || be.layout() != 0 || be.design() != 0
          || stack.getCount() != 1)
        throw h.assertionException("Failed to place " + kind.title + " facing " + front);

      // Simulate a lost edge while its owner could not receive a neighbor notification.
      var marker = middle.above();
      var frame = level.getBlockState(marker);
      var outer = level.getBlockState(corner);
      level.setBlock(corner, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
      if (!level.isEmptyBlock(corner) || !be.formed() || !be.refresh(level) || level.getBlockState(corner) != outer)
        throw h.assertionException(kind.title + " did not restore its missing edge " + front);

      // A delayed cleanup must leave a re-established owner alone.
      frame.tick(level, marker, level.getRandom());
      if (level.getBlockState(marker) != frame || level.getBlockState(corner) != outer)
        throw h.assertionException(kind.title + " cleanup removed a live frame");
      level.destroyBlock(middle, true);
      for (var pos : volume)
        if (!level.isEmptyBlock(pos)) throw h.assertionException(kind.title + " frame left at " + pos);

      // Only the matching pieces of an orphaned station belong to its cleanup.
      level.setBlock(marker, frame, Block.UPDATE_CLIENTS);
      level.setBlock(corner, outer, Block.UPDATE_CLIENTS);
      var obstruction = marker.above();
      level.setBlockAndUpdate(obstruction, Blocks.BARREL.defaultBlockState());
      var replacement = level.getBlockEntity(obstruction);
      frame.tick(level, marker, level.getRandom());
      if (!level.isEmptyBlock(marker) || !level.isEmptyBlock(corner) || replacement == null
          || level.getBlockEntity(obstruction) != replacement)
        throw h.assertionException(kind.title + " orphan cleanup crossed an obstruction " + front);
      level.removeBlock(obstruction, false);
      if (!level.getBlockState(ground).is(Blocks.STONE)
          || !level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(2),
              entity -> entity.getItem().is(block.asItem())).isEmpty())
        throw h.assertionException(kind.title + " changed its foundation or dropped a Creative item");
      level.removeBlock(ground, false);
    }
  }

  private StandaloneBuilderTests() {}
}
