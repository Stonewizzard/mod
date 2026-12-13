package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Arrange the test floor, samples and viewpoints only. All stand actions use native input. */
final class SurveyStandVisualQa {
  private static volatile BlockPos at;

  static void command(ServerPlayer player, String action) {
    if (action.equals("survey_fixture")) {
      at = player.blockPosition().above(4);
      var level = player.level();
      for (int x = -6; x <= 6; x++)
        for (int z = -6; z <= 6; z++)
          level.setBlock(at.offset(x, -3, z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
      level.setBlock(at.below(), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
      player.setGameMode(GameType.SURVIVAL);
      var inventory = player.getInventory();
      inventory.clearContent();
      inventory.setItem(0, new ItemStack(ExampleMod.SURVEY_ITEM.get()));
      inventory.setItem(1, SpecimenBlockEntity.badlandsSample());
      inventory.setItem(2, new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get()));
      player.containerMenu.broadcastChanges();
    }
    player.getAbilities().mayfly = true;
    player.getAbilities().flying = !action.equals("survey_pickup");
    player.onUpdateAbilities();
    switch (action) {
      case "survey_fixture" -> view(player, .5, 1.2, -1.45, .5, 0, .5);
      case "survey_top" -> view(player, .5, 2.2, -1.45, .5, 1, .5);
      case "survey_north" -> view(player, .5, .6, -1.25, .5, .56, .5);
      case "survey_shade" -> {
        // A low workshop roof for reading the same three pins out of direct skylight.
        for (int x = -7; x <= 7; x++)
          for (int z = -7; z <= 7; z++)
            player.level().setBlock(at.offset(x, 3, z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
        view(player, .5, .6, -1.25, .5, .56, .5);
      }
      case "survey_east" -> view(player, 2.25, .6, .5, .5, .56, .5);
      case "survey_overview" -> view(player, 1.65, 1.6, -1.78, .5, 1, .5);
      case "survey_drill" -> view(player, 8.5/16, 1+8.5/16, -1.4, 8.5/16, 1+8.5/16, .5);
      case "survey_pickup" -> view(player, .53, player.getEyeHeight()-2, -1.55, .53, 2.2, .5);
    }
  }

  private static void view(ServerPlayer p, double x, double y, double z, double tx, double ty, double tz) {
    p.setDeltaMovement(Vec3.ZERO);
    p.connection.teleport(
        at.getX()+x, at.getY()+y-p.getEyeHeight(), at.getZ()+z,
        (float) Math.toDegrees(Math.atan2(x-tx, tz-z)),
        (float) Math.toDegrees(Math.atan2(y-ty, Math.hypot(x-tx, z-tz))));
  }

  static void observe(Minecraft mc, JsonObject state) {
    if (at == null || mc.level == null || mc.player == null) return;
    var held = mc.player.getMainHandItem();
    state.addProperty("surveyHand", held.isEmpty() ? "empty"
        : held.is(ExampleMod.SURVEY_ITEM.get()) ? "stand"
        : held.is(ExampleMod.SPECIMEN_ITEM.get()) ? "sample" : "tool");
    state.addProperty("surveySneak", mc.player.isShiftKeyDown());
    state.addProperty("surveyReady", !mc.player.getCooldowns().isOnCooldown(held));
    if (mc.hitResult instanceof BlockHitResult hit) {
      state.addProperty("surveyTarget", hit.getBlockPos().getY() - at.getY());
      state.addProperty("surveySide", hit.getDirection().name());
      if (mc.level.getBlockEntity(at.above()) instanceof SpecimenBlockEntity study) {
        state.addProperty("surveyHit", study.target(hit));
        state.addProperty("surveyCleared", study.volume().cleared());
        state.addProperty("surveyCondition", study.volume().condition());
      }
    }
    if (mc.level.getBlockEntity(at) instanceof SurveyStandBlockEntity stand) {
      var trace = stand.reading();
      state.addProperty("surveyFace", stand.getBlockState().getValue(SurveyStandBlock.FACING).name());
      state.addProperty("surveyActive", trace.active());
      state.addProperty("surveyPin", trace.pin(8));
      state.addProperty("surveyEdge", trace.pin(0));
    }
  }
}
