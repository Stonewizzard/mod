package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Exercise safe relocation and refusal through actual packed-item restoration. */
public final class GrandPatternSafetyTests {
  public static void register(net.neoforged.neoforge.event.RegisterGameTestsEvent e) {
    var env =
        e.registerEnvironment(Identifier.parse("examplemod:grand_pattern_safety_environment"));
    e.registerTest(
        Identifier.parse("examplemod:grand_pattern_safety"),
        new Test(
            new TestData<>(
                env,
                Level.OVERWORLD,
                Identifier.parse("examplemod:empty_drop_test"),
                100,
                0,
                true,
                Rotation.NONE,
                false,
                1,
                1,
                false,
                0)));
  }

  private static class Test extends GameTestInstance {
    Test(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
      super(data);
    }

    public MapCodec<? extends GameTestInstance> codec() {
      return MapCodec.unit(this);
    }

    protected MutableComponent typeDescription() {
      return Component.literal("Grand Pattern solid/fluid placement and safe dry escape");
    }

    public void run(GameTestHelper h) {
      var l = h.getLevel();
      var origin = h.absolutePos(new BlockPos(20, 64, 20));
      var player = h.makeMockServerPlayerInLevel();
      player.setGameMode(GameType.SURVIVAL);
      for (int dx = -7; dx <= 7; dx++)
        for (int dz = -7; dz <= 7; dz++) {
          l.setBlock(origin.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 3);
          for (int y = 0; y <= 5; y++)
            l.setBlock(origin.offset(dx, y, dz), Blocks.AIR.defaultBlockState(), 3);
        }
      var support = origin.below(2);
      l.setBlock(support, Blocks.STONE.defaultBlockState(), 3);
      var hit =
          new BlockHitResult(Vec3.atCenterOf(support).add(0, .5, 0), Direction.UP, support, false);
      player.snapTo(origin.getX() + .5, origin.getY(), origin.getZ() + .5, 0, 0);
      var start = player.position();
      var solid = Map.of(origin, Blocks.STONE.defaultBlockState());
      var safety = new GrandPatternSafety(l, solid, origin, new ListTag());
      check(h, safety.affected(player), "A restored block detects the placing player's whole body");
      var landing = safety.landing(player);
      check(
          h,
          landing != null && safety.safeLanding(player, landing),
          "Select nearby dry standing room");
      var slab = Blocks.STONE_SLAB.defaultBlockState();
      player.snapTo(start.x, start.y + .5, start.z, 0, 0);
      check(
          h,
          !new GrandPatternSafety(l, Map.of(origin, slab), origin, new ListTag()).affected(player),
          "Use actual collision shapes: standing on a bottom slab does not count as embedded");
      player.snapTo(start.x, start.y, start.z, 0, 0);
      player.setItemInHand(InteractionHand.MAIN_HAND, packed(origin, solid));
      restore(player, hit);
      check(
          h,
          player.getMainHandItem().isEmpty()
              && l.getBlockState(origin).is(Blocks.STONE)
              && l.noCollision(player, player.getBoundingBox()),
          "Restoring a block through the placer moves them clear and consumes the package once");
      l.setBlock(origin, Blocks.AIR.defaultBlockState(), 3);
      var pool = Map.of(origin, Blocks.LAVA.defaultBlockState());
      player.snapTo(start.x, start.y + 2, start.z, 0, 0);
      check(
          h,
          new GrandPatternSafety(l, pool, origin, new ListTag()).affected(player),
          "Hovering just above a future lava pool is caught before the player can fall into it");
      player.snapTo(start.x, start.y, start.z, 0, 0);
      player.setItemInHand(InteractionHand.MAIN_HAND, packed(origin, pool));
      player.fallDistance = 20;
      player.setDeltaMovement(0, -1, 0);
      restore(player, hit);
      check(
          h,
          player.getMainHandItem().isEmpty()
              && l.getFluidState(origin).is(net.minecraft.tags.FluidTags.LAVA)
              && l.noCollision(player, player.getBoundingBox())
              && new GrandPatternSafety(l, Map.of(), origin, new ListTag())
                  .safeLanding(player, player.position())
              && player.fallDistance == 0
              && player.getDeltaMovement().equals(Vec3.ZERO),
          "Lava restoration relocates onto dry solid ground with no carried fall damage or"
              + " momentum");
      l.setBlock(origin, Blocks.AIR.defaultBlockState(), 3);
      var broadPool = new LinkedHashMap<BlockPos, BlockState>();
      for (int dx = -6; dx <= 6; dx++)
        for (int dz = -6; dz <= 6; dz++)
          broadPool.put(origin.offset(dx, 0, dz), Blocks.LAVA.defaultBlockState());
      player.snapTo(start.x, start.y, start.z, 0, 0);
      var packageItem = packed(origin, broadPool);
      player.setItemInHand(InteractionHand.MAIN_HAND, packageItem.copy());
      check(
          h,
          new GrandPatternSafety(l, broadPool, origin, new ListTag()).landing(player) == null,
          "A pool covering all nearby landings has no invented safe destination");
      check(
          h,
          restore(player, hit) == InteractionResult.FAIL
              && player.position().equals(start)
              && ItemStack.isSameItemSameComponents(player.getMainHandItem(), packageItem)
              && l.getBlockState(origin).isAir(),
          "No escape refuses atomically: no move, no lava placement, packed contents retained");
      var cow = EntityTypes.COW.create(l, EntitySpawnReason.COMMAND);
      cow.snapTo(start.x, start.y, start.z, 0, 0);
      cow.setNoAi(true);
      l.addFreshEntity(cow);
      player.snapTo(start.x + 3, start.y, start.z, 0, 0);
      player.setItemInHand(InteractionHand.MAIN_HAND, packed(origin, pool));
      check(
          h,
          restore(player, hit) == InteractionResult.FAIL
              && !player.getMainHandItem().isEmpty()
              && l.getBlockState(origin).isAir(),
          "Other creatures are not trapped or silently teleported into restored lava");
      cow.discard();
      var candidate = origin.east(3);
      var feet = Vec3.atBottomCenterOf(candidate);
      var dry = new GrandPatternSafety(l, Map.of(), origin, new ListTag());
      check(h, dry.safeLanding(player, feet), "Ordinary solid dry footing is accepted");
      l.setBlock(candidate.above(), Blocks.STONE.defaultBlockState(), 3);
      check(
          h,
          !dry.safeLanding(player, feet),
          "Low ceilings are rejected even for a crouching player");
      l.setBlock(candidate.above(), Blocks.AIR.defaultBlockState(), 3);
      l.setBlock(candidate.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
      check(h, !dry.safeLanding(player, feet), "Magma is not a safe landing floor");
      l.setBlock(candidate.below(), Blocks.STONE.defaultBlockState(), 3);
      l.setBlock(candidate, Blocks.WATER.defaultBlockState(), 2);
      check(h, !dry.safeLanding(player, feet), "Landing search prefers dry ground over fluids");
      System.out.println(
          "GRAND_PATTERN_SAFETY_CHECK: PASS: actual shapes, body collision escape, lava and"
              + " imminent falls, dry support/headroom, no fall momentum, no-safe-space atomic"
              + " refusal and bystander protection");
      h.succeed();
    }
  }

  private static ItemStack packed(BlockPos origin, Map<BlockPos, BlockState> plan) {
    var data = new CompoundTag();
    data.putInt("Version", 1);
    var cells = new ListTag();
    for (var entry : plan.entrySet()) {
      var delta = entry.getKey().subtract(origin);
      var cell = new CompoundTag();
      cell.putInt("X", delta.getX());
      cell.putInt("Y", delta.getY());
      cell.putInt("Z", delta.getZ());
      cell.put("State", NbtUtils.writeBlockState(entry.getValue()));
      cells.add(cell);
    }
    data.put("Cells", cells);
    var stack = new ItemStack(ForgeRunes.PATTERN.get());
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    return stack;
  }

  private static InteractionResult restore(
      net.minecraft.server.level.ServerPlayer player, BlockHitResult hit) {
    return player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
  }

  private static void check(GameTestHelper h, boolean ok, String why) {
    if (!ok) throw h.assertionException(why);
  }
}
