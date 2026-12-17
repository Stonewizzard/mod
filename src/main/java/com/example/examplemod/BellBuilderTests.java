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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Exercise the standalone Creative item through the same click as a player. */
final class BellBuilderTests {
  static void run(GameTestHelper h, BlockPos middle) {
    var level = h.getLevel();
    var block = WorkshopContent.RUNES.get(WorkshopKind.BELL).get();
    var stack = new ItemStack(block);
    if (stack.isEmpty() || WorkshopContent.ITEMS.stream().filter(item -> stack.is(item.get())).count() != 1)
      throw h.assertionException("Expected a single Creaking Heart Bell in the Creative tab");
    // GameTestHelper's mock always reports Creative, even after switching modes.
    var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "BellBuilder"));
    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    for (var front : Direction.Plane.HORIZONTAL) {
      // Click the midpoint of the front edge, two blocks out from the stump.
      var edge = middle.relative(front, 2);
      var ground = edge.below();
      level.setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState());
      var hit = new BlockHitResult(Vec3.atBottomCenterOf(edge), Direction.UP, ground, false);
      var context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
      var feet = Vec3.atBottomCenterOf(edge.relative(front, 3));
      player.snapTo(feet.x, feet.y, feet.z, front.getOpposite().toYRot(), 28);
      var right = front.getCounterClockWise();
      var corner = middle.relative(front, -2).relative(right, 4).above(6);
      var volume = BlockPos.betweenClosed(edge.relative(right, -4), corner);

      player.setGameMode(GameType.SURVIVAL);
      if (stack.getItem().useOn(context) != InteractionResult.FAIL)
        throw h.assertionException("Bell placed in Survival");
      player.setGameMode(GameType.CREATIVE);
      player.getAbilities().mayBuild = false;
      if (stack.getItem().useOn(context) != InteractionResult.FAIL)
        throw h.assertionException("Bell bypassed build permissions");
      player.getAbilities().mayBuild = true;
      level.setBlockAndUpdate(corner, Blocks.BARREL.defaultBlockState());
      var barrel = level.getBlockEntity(corner);
      if (stack.getItem().useOn(context) != InteractionResult.FAIL || level.getBlockEntity(corner) != barrel)
        throw h.assertionException("Bell overwrote an obstructing barrel " + front);
      level.removeBlock(corner, false);
      for (var pos : volume)
        if (!level.isEmptyBlock(pos)) throw h.assertionException("Partial Bell left at " + pos);

      if (!stack.getItem().useOn(context).consumesAction()
          || !(level.getBlockEntity(middle) instanceof WorkshopBlockEntity be)
          || be.kind() != WorkshopKind.BELL || !be.refresh(level) || be.front() != front
          || !be.getBlockState().getValue(WorkshopBlock.INSET) || be.layout() != 0 || be.design() != 0
          || stack.getCount() != 1)
        throw h.assertionException("Failed to place the Bell facing " + front);
      level.destroyBlock(middle, true);
      for (var pos : volume)
        if (!level.isEmptyBlock(pos)) throw h.assertionException("Bell frame left at " + pos);
      if (!level.getBlockState(ground).is(Blocks.STONE)
          || !level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(2),
              entity -> entity.getItem().is(block.asItem())).isEmpty())
        throw h.assertionException("The Bell changed its foundation or dropped a Creative item");
      level.removeBlock(ground, false);
    }
  }

  private BellBuilderTests() {}
}
