package com.example.examplemod.client;

import com.example.examplemod.SurfaceLocatorBlock;
import com.example.examplemod.SurfaceLocatorBlockEntity;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Reuse the geode placed and cut earlier in the test. Fixture supplies only a support and cameras. */
final class LocatorVisualQa {
  private static volatile BlockPos at;

  static void command(ServerPlayer player, BlockPos imager, String action) {
    if (action.equals("lab_locator")) {
      at = imager.south().east();
      player.level().setBlockAndUpdate(at.below(), Blocks.POLISHED_TUFF.defaultBlockState());
      // Compare hand silhouettes against plain masonry, clear of the neighboring microscope.
      look(player, -4.5, .95, -3.5, -4.5, -.5, -.2);
      return;
    }
    if (at == null) return;
    switch (action) {
      case "lab_install" -> look(player, 2.6, 1.75, .5, .5, 0, .5);
      case "lab_switch" -> look(player, 1.9, .85, .5, .5, .54, .5);
      case "lab_sight" -> look(player, 1.9, 1.25, 1.48, .31, .53, .5);
      case "lab_angle" -> {
        var unit = (SurfaceLocatorBlockEntity) player.level().getBlockEntity(at);
        if (unit == null || unit.mark() == null) return;
        var point = Vec3.atLowerCornerOf(at).add(unit.mark().local());
        RegionalVisualQa.look(player, point.add(.48, 1.05, 1.3), point.add(.25, 0, .08));
      }
      case "lab_cover" -> {
        var eye = player.getEyePosition();
        var above = new Vec3(eye.x, at.getY()+4.2, eye.z);
        RegionalVisualQa.look(player, above, above.add(0, -1, 0));
        player.level().setBlockAndUpdate(at.west().above(), Blocks.GLASS.defaultBlockState());
      }
      case "lab_uncover" -> player.level().removeBlock(at.west().above(), false);
      case "lab_bench" -> look(player, 1.55, 2.85, -3.08, .28, .47, -.2);
    }
  }

  private static void look(ServerPlayer player, double x, double y, double z,
      double tx, double ty, double tz) {
    var base = Vec3.atLowerCornerOf(at);
    RegionalVisualQa.look(player, base.add(x, y, z), base.add(tx, ty, tz));
  }

  static void observe(Minecraft mc, JsonObject state) {
    if (at == null || mc.level == null || mc.player == null) return;
    if (mc.hitResult instanceof BlockHitResult hit)
      state.addProperty("labPointerAim", hit.getBlockPos().equals(at) ? "switch"
          : hit.getBlockPos().equals(at.below()) ? "base" : "other");
    if (mc.level.getBlockEntity(at) instanceof SurfaceLocatorBlockEntity unit) {
      state.addProperty("labLocatorFront", unit.getBlockState().getValue(SurfaceLocatorBlock.FACING).name());
      state.addProperty("labSeeking", unit.seeking());
      state.addProperty("labMarked", unit.mark() != null);
      state.addProperty("labVisible", unit.visible(mc.player.getEyePosition(), mc.player));
    }
  }
}
