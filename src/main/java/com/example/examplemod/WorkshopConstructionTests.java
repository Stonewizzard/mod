package com.example.examplemod;

import static com.example.examplemod.WorkshopProcessTests.check;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import java.util.LinkedHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

final class WorkshopConstructionTests {
  static void run(GameTestHelper h, BlockPos center) {
    var level = h.getLevel();
    var player = WorkshopProcessTests.survival(h);
    var inventory = player.getInventory();
    for (var plan : WorkshopPattern.ALL) {
      if (plan.retired() || plan.rune().standalone()) continue;
      var front = Direction.EAST;
      var core = plan.temple() ? center.above(5) : center;
      var eye = Vec3.atBottomCenterOf(core.relative(front, 3));
      player.snapTo(eye.x, eye.y, eye.z, 0, 0);
      inventory.clearContent();
      var hit = new BlockHitResult(Vec3.atCenterOf(core).relative(front, .5), front, core, false);
      Runnable click = () -> player.gameMode.useItemOn(player, level, player.getMainHandItem(), MAIN_HAND, hit);
      level.setBlockAndUpdate(core, WorkshopPattern.SURFACE.state(plan.rune(), front));
      var be = (WorkshopBlockEntity)level.getBlockEntity(core);
      player.setShiftKeyDown(false);
      if (be.plan() != plan) click.run();
      check(h, be.plan() == plan, "Choose layout " + plan.kind);
      var costs = new LinkedHashMap<Item, Integer>();
      int count = 0;
      for (var cell : plan.cells) {
        if ("@_w".indexOf(cell.symbol()) >= 0) continue;
        costs.merge(cell.state(plan.rune(), front).getBlock().asItem(), 1, Integer::sum);
        count++;
      }
      if (plan.guardian()) {
        player.setShiftKeyDown(true);
        click.run();
        check(h, plan.cells.stream().filter(c -> c.symbol() != '@')
            .allMatch(c -> level.isEmptyBlock(c.at(core, front))), "No materials means no placement");
        be.lastBuildTick -= AnvilFoundation.INTERVAL;
      }
      int slot = 9;
      for (var entry : costs.entrySet()) {
        for (int n = entry.getValue(); n > 0; n -= 64)
          inventory.setItem(slot++, new ItemStack(entry.getKey(), Math.min(n, 64)));
      }
      player.setShiftKeyDown(true);
      if (plan.guardian()) {
        check(h, count == 138, "Foundry bill of materials");
        var first = plan.cells.stream().filter(c -> c.symbol() == '#').findFirst().orElseThrow().at(core, front);
        level.setBlockAndUpdate(first, Blocks.BARREL.defaultBlockState());
        click.run();
        check(h, level.getBlockState(first).is(Blocks.BARREL) && inventory.getItem(9).getCount() == 64,
            "Preserve containers and inventory");
        level.removeBlock(first, false);
        Consumer<BlockEvent.EntityPlaceEvent> cancel = e -> {
          if (e.getEntity() == player) e.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, cancel);
        try {
          be.lastBuildTick -= AnvilFoundation.INTERVAL;
          click.run();
          check(h, level.isEmptyBlock(first) && inventory.getItem(9).getCount() == 64, "Roll back cancelled build");
        } finally {
          NeoForge.EVENT_BUS.unregister(cancel);
        }
      }
      for (int i = 1; i <= count; i++) {
        be.lastBuildTick -= AnvilFoundation.INTERVAL;
        click.run();
        if (i == 1) click.run();
        int remaining = costs.keySet().stream().mapToInt(inventory::countItem).sum();
        check(h, remaining == count - i && be.plan() == plan, "One block per step " + plan.kind + " " + i);
        if (plan.guardian() && i < count) {
          var sight = level.clip(new ClipContext(eye.add(0, 1.27, 0), Vec3.atCenterOf(core),
              ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
          check(h, sight.getBlockPos().equals(core) && sight.getType() == BlockHitResult.Type.BLOCK,
              "Keep the rune accessible through step " + i);
        }
      }
      for (var cell : plan.cells) if (cell.symbol() == 'w') {
        check(h, !be.formed() && level.isEmptyBlock(cell.at(core, front)), "Leave water to the player");
        level.setBlockAndUpdate(cell.at(core, front), Blocks.WATER.defaultBlockState());
      }
      if (plan.kind == WorkshopKind.BATH) be.refresh(level);
      check(h, be.formed() && be.plan() == plan && plan.missing(level, core, front, null) == null,
          "Complete and orient " + plan.kind + " " + plan.layout);
      level.removeBlock(core, false);
      for (var cell : plan.cells) level.setBlock(cell.at(core, front), Blocks.AIR.defaultBlockState(), 2);
    }
  }

  private WorkshopConstructionTests() {}
}
