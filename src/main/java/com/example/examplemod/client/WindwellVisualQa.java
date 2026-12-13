package com.example.examplemod.client;

import com.example.examplemod.AncientForgeContent;
import com.example.examplemod.WindVentBlock;
import com.example.examplemod.WindwellBlockEntity;
import com.example.examplemod.WindwellContent;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Disposable workshop extension. No test command activates a lift, binds a device or funds a bank. */
final class WindwellVisualQa {
  private static volatile BlockPos pad;

  private static void prepare(ServerPlayer player) {
    RunicScene.prepare(player);
    var level = player.level();
    var pos = RunicScene.mill.east(5).north(4);
    level.setBlockAndUpdate(pos, WindwellContent.CENTER.get().defaultBlockState());
    for (var side : Direction.Plane.HORIZONTAL)
      level.setBlockAndUpdate(pos.relative(side), WindwellContent.VENT.get().defaultBlockState()
          .setValue(WindVentBlock.FACING, side.getOpposite()));

    // A supported balcony has exactly one block adjacent to the shaft, on the east at +6.
    for (int x = 2; x <= 5; x++) {
      for (int z = -1; z <= 1; z++) {
        if ((x == 2 || x == 5) && z != 0)
          for (int y = 0; y < 6; y++)
            level.setBlockAndUpdate(pos.offset(x, y, z), AncientForgeContent.BRICKS.get().defaultBlockState());
        level.setBlockAndUpdate(pos.offset(x, 6, z), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
      }
    }
    level.setBlockAndUpdate(pos.east().above(6), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
    pad = pos;
    RunicScene.aim(player, pos, -4.7, 4.4, -6.8, 3.8);
  }

  static void command(ServerPlayer player, String action) {
    switch (action) {
      case "windwell_fixture" -> prepare(player);
      case "windwell_face" -> RunicScene.aim(player, pad, -1.4, 3.45, -2.25, 1);
      case "windwell_board" -> {
        // Undo the mill camera's flight. A short drop establishes normal grounded movement.
        player.getAbilities().flying = false;
        player.getAbilities().mayfly = false;
        player.onUpdateAbilities();
        player.setDeltaMovement(Vec3.ZERO);
        var feet = Vec3.atBottomCenterOf(pad.above());
        player.connection.teleport(feet.x, feet.y + .15, feet.z, -25F, 89F);
      }
      case "windwell_tilt" -> {
        // Change only the local viewing angle. The rider stays under normal physics throughout.
        var mc = Minecraft.getInstance();
        mc.execute(() -> {
          if (mc.player != null) mc.player.setXRot(-16F);
        });
      }
    }
  }

  static void observe(Minecraft mc, JsonObject state) {
    var pos = pad;
    if (pos == null || mc.player == null || mc.level == null
        || !(mc.level.getBlockEntity(pos) instanceof WindwellBlockEntity well)) return;
    var player = mc.player;
    var start = Vec3.atBottomCenterOf(pos.above());
    var finish = pos.east().above(6);
    state.addProperty("windAim", mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pos));
    state.addProperty("windReady", well.ready());
    state.addProperty("windBound", well.bound());
    state.addProperty("windActive", well.active());
    state.addProperty("windTicks", well.ticks());
    state.addProperty("windRoute", well.active() && well.landing().equals(finish));
    state.addProperty("windGrounded", player.onGround() && !player.getAbilities().flying
        && !player.getAbilities().mayfly);
    state.addProperty("windBoarded", player.position().distanceToSqr(start) < .0001);
    state.addProperty("windLanded", player.position().distanceToSqr(Vec3.atBottomCenterOf(finish.above())) < .0001);
    state.addProperty("windRise", player.getY() - start.y);
    state.addProperty("windPitch", player.getXRot());
    state.addProperty("windClock", mc.level.getGameTime());
  }

  private WindwellVisualQa() {}
}
