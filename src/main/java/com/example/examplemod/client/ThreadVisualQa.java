package com.example.examplemod.client;

import com.example.examplemod.AncientAnvilBlockEntity;
import com.example.examplemod.AnvilExperience;
import com.example.examplemod.RunicLink;
import com.example.examplemod.ThreadContent;
import com.example.examplemod.ThreadSpoolItem;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A buried gallery with a fork. Only real walk input records the route between the two views. */
final class ThreadVisualQa {
  private record Readout(int steps, int turns, int remaining, int stitches) {}

  private static volatile Readout readout;
  private static volatile boolean reading;

  private static void gallery(ServerPlayer player) {
    RunicScene.prepare(player);
    var level = player.level();
    var origin = RunicScene.mill;
    // Walk south, east, south, west. The long straight passage is a decoy at the final fork.
    for (int x = -6; x <= 7; x++) {
      for (int z = -10; z <= -1; z++) {
        boolean hall = x >= -5 && x <= 6 && (z == -2 || z == -3)
            || x >= -2 && x <= -1 && z >= -6 && z <= -4
            || x >= -5 && x <= -1 && (z == -5 || z == -6)
            || x >= -5 && x <= -4 && z >= -9 && z <= -7;
        boolean arch = x == -3 || x == 1 || x == 5;
        for (int y = 0; y <= 4; y++) {
          if (hall && y < 4) continue;
          var material = arch ? Blocks.POLISHED_BASALT
              : y == 0 || y == 4 ? Blocks.DEEPSLATE_TILES
              : Math.floorMod(x + z * 3 + y, 5) == 1 ? Blocks.CRACKED_STONE_BRICKS
              : Blocks.STONE_BRICKS;
          if (hall && arch && z == -3 || hall && z == -6 && x == -4
              || hall && x == -4 && z == -9) material = Blocks.SHROOMLIGHT;
          level.setBlock(origin.offset(x, y, z), material.defaultBlockState(), 3);
        }
      }
    }
    player.getInventory().setItem(4, new ItemStack(ThreadContent.SPOOL.get()));
    player.inventoryMenu.broadcastChanges();
    player.giveExperiencePoints(6 - AnvilExperience.available(player));
    readout = new Readout(0, 0, 0, 0);
  }

  static void command(ServerPlayer player, String action) {
    switch (action) {
      case "thread_fixture" -> {
        gallery(player);
        RunicScene.command(player, "mill_bank");
      }
      case "thread_bank" -> RunicScene.command(player, "mill_bank");
      case "thread_air" -> {
        var eye = Vec3.atBottomCenterOf(RunicScene.bank).add(0, 2, -3.7);
        RunicScene.look(player, eye, eye.add(0, 5, -1));
      }
      case "thread_start" -> {
        var start = RunicScene.mill.offset(-5, 0, -9);
        player.getAbilities().flying = false;
        player.getAbilities().mayfly = false;
        player.onUpdateAbilities();
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.teleport(start.getX() + .5, start.getY() + .04, start.getZ() + .5, 0, 10);
      }
      case "thread_face" -> player.connection.teleport(
          player.getX(), player.getY(), player.getZ(), -107, 26);
      case "thread_fund" -> ((AncientAnvilBlockEntity) player.level()
          .getBlockEntity(RunicScene.bank)).insertExperience(2, false);
    }
  }

  static void observe(Minecraft mc, JsonObject state) {
    var snapshot = readout;
    var server = mc.getSingleplayerServer();
    if (snapshot == null || server == null || mc.player == null) return;
    if (!reading) {
      reading = true;
      var uuid = mc.player.getUUID();
      server.execute(() -> {
        try {
          var player = server.getPlayerList().getPlayer(uuid);
          if (player != null) readout = new Readout(ThreadSpoolItem.steps(player),
              ThreadSpoolItem.turns(player), ThreadSpoolItem.remaining(player),
              ThreadSpoolItem.stitches(player));
        } finally {
          reading = false;
        }
      });
    }
    var player = mc.player;
    BlockPos pos = player.blockPosition().subtract(RunicScene.mill);
    state.addProperty("threadX", pos.getX());
    state.addProperty("threadZ", pos.getZ());
    state.addProperty("threadParticles", mc.options.particles().get().name());
    state.addProperty("threadGround", player.onGround());
    state.addProperty("threadMain", player.getMainHandItem().is(ThreadContent.SPOOL.get()));
    boolean offhand = player.getOffhandItem().is(ThreadContent.SPOOL.get());
    state.addProperty("threadOff", offhand);
    var stack = offhand ? player.getOffhandItem() : player.getInventory().getItem(4);
    state.addProperty("threadBound", RunicLink.read(stack).bound());
    state.addProperty("threadSteps", snapshot.steps());
    state.addProperty("threadTurns", snapshot.turns());
    state.addProperty("threadRemaining", snapshot.remaining());
    state.addProperty("threadOverlay", ThreadTrailRenderer.showing());
    state.addProperty("threadStitches", snapshot.stitches());
  }

  private ThreadVisualQa() {}
}
