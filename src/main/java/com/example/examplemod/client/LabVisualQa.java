package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Disposable client scene. Supply a sealed Reef, tools and cameras. Only OS input operates them. */
final class LabVisualQa {
  private static volatile BlockPos at;

  private static void prepare(ServerPlayer player) {
    var level = player.level();
    var pos = player.blockPosition().above(20);
    for (int x = -7; x <= 7; x++) {
      for (int z = -6; z <= 7; z++)
        level.setBlockAndUpdate(pos.offset(x, -2, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
      for (int y = -1; y <= 5; y++) {
        var block = Math.abs(x) == 3 ? (y == 1 ? Blocks.SEA_LANTERN : Blocks.DEEPSLATE_TILES)
            : y == 0 ? Blocks.POLISHED_TUFF : Blocks.SMOOTH_STONE;
        level.setBlockAndUpdate(pos.offset(x, y, 5), block.defaultBlockState());
        level.setBlockAndUpdate(pos.offset(x, y, -6), block.defaultBlockState());
      }
    }
    for (int z = -6; z < 5; z++) for (int y = -1; y <= 5; y++) {
      var block = z == 2 ? (y == 1 ? Blocks.SEA_LANTERN : Blocks.DEEPSLATE_TILES)
          : y == 0 ? Blocks.POLISHED_TUFF : Blocks.SMOOTH_STONE;
      level.setBlockAndUpdate(pos.offset(-7, y, z), block.defaultBlockState());
      level.setBlockAndUpdate(pos.offset(7, y, z), block.defaultBlockState());
    }
    for (int z = 0; z <= 1; z++)
      level.setBlockAndUpdate(pos.offset(0, -1, z), Blocks.POLISHED_TUFF.defaultBlockState());
    player.setGameMode(GameType.SURVIVAL);
    var inv = player.getInventory();
    // Preserve the real items the tester took from the public Creative tab.
    var imager = inv.getItem(0).copyWithCount(1);
    var microscope = inv.getItem(4).copyWithCount(1);
    var locator = inv.getItem(7).copyWithCount(1);
    inv.clearContent();
    inv.setItem(0, imager);
    inv.setItem(4, microscope);
    inv.setItem(7, locator);
    inv.setItem(1, RegionalStudies.layered(1234, SpecimenVolume.Deposit.BASALT,
        GeodeShell.CORAL, GeodeShell.SALT, GeodeShell.DRIPSTONE));
    inv.setItem(2, new ItemStack(Items.BRUSH));
    inv.setItem(3, new ItemStack(Items.IRON_INGOT));
    player.inventoryMenu.broadcastChanges();
    at = pos;
  }

  static void command(ServerPlayer player, String action) {
    if (player == null) return;
    if (action.equals("lab_fixture")) prepare(player);
    if (at == null) return;
    if (action.equals("lab_scope")) MicroscopeVisualQa.prepare(player, at);
    else MicroscopeVisualQa.command(player, action);
    LocatorVisualQa.command(player, at, action);
    switch (action) {
      case "lab_fixture" -> look(player, .5, 1.75, -1.6, .5, 0, .5);
      case "lab_panel" -> look(player, .5, .65, -1.05, .5, .55, .1);
      case "lab_key" -> look(player, 13.5/16, 13.0/16, -1, 13.5/16, 13.0/16, .1);
      case "lab_place" -> look(player, 2.2, 1.8, 1.5, .5, 0, 1.5);
      case "lab_detail" -> look(player, 1.65, 1.35, -1.05, .5, .56, .48);
      case "lab_rail" -> look(player, 1.45, 2, -.2, .5, .72, .68);
      case "lab_overview" -> look(player, 2.4, 1.75, -.85, .5, .48, .9);
      case "lab_pickup" -> {
        look(player, 2.3, player.getEyeHeight()-1, 1.5, .5, .5, 1.5);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
      }
      case "lab_shade" -> {
        for (int x = -8; x <= 8; x++)
          for (int z = -8; z <= 8; z++)
            player.level().setBlockAndUpdate(at.offset(x, 4, z), Blocks.POLISHED_TUFF.defaultBlockState());
        look(player, 1.65, 1.35, -1.05, .5, .56, .48);
      }
      case "lab_brush" -> {
        var map = ((StrataImagerBlockEntity) player.level().getBlockEntity(at)).reading();
        for (int row = 0; row < map.rows; row++)
          for (int col = 0; col < map.columns; col++)
            if (map.pixel(col, row) == StrataImagerBlockEntity.Map.BRUSH) {
              double x = 1 - (col+.5) / map.columns, z = 2 - (row+.5) / map.rows;
              look(player, x, 2.9, z, x, .5, z);
              return;
            }
      }
    }
  }

  private static void look(ServerPlayer player, double x, double y, double z,
      double tx, double ty, double tz) {
    var base = Vec3.atLowerCornerOf(at);
    RegionalVisualQa.look(player, base.add(x, y, z), base.add(tx, ty, tz));
  }

  static void observe(Minecraft mc, JsonObject state) {
    if (at == null || mc.level == null || mc.player == null) return;
    MicroscopeVisualQa.observe(mc, state);
    LocatorVisualQa.observe(mc, state);
    var held = mc.player.getMainHandItem();
    state.addProperty("labHeld", held.isEmpty() ? "empty" : held.is(LabContent.IMAGER_ITEM.get())
        ? "imager" : held.is(ExampleMod.SPECIMEN_ITEM.get()) ? "sample"
        : held.is(Items.BRUSH) ? "brush" : held.is(Items.IRON_INGOT) ? "iron"
        : held.is(LabContent.SCOPE_ITEM.get()) ? "scope"
        : held.is(LabContent.LOCATOR_ITEM.get()) ? "locator" : "other");
    state.addProperty("labIron", mc.player.getOffhandItem().is(Items.IRON_INGOT));
    state.addProperty("labHud", !mc.gui.hud.isHidden());
    state.addProperty("labSneaking", mc.player.isShiftKeyDown());
    if (mc.level.getBlockEntity(at) instanceof StrataImagerBlockEntity console) {
      var reading = console.reading();
      state.addProperty("labView", console.getBlockState().getValue(StrataImagerBlock.VIEW));
      state.addProperty("labFacing", console.getBlockState().getValue(StrataImagerBlock.FACING).name());
      state.addProperty("labTargets", reading.targets);
      state.addProperty("labRows", reading.rows);
      state.addProperty("labActive", reading.active());
    }
    var study = SpecimenBlock.study(mc.level, at.south());
    if (study != null) {
      state.addProperty("labDeposit", study.volume().deposit().name());
      state.addProperty("labStudyRows", study.volume().height());
      state.addProperty("labCleared", study.volume().cleared());
      state.addProperty("labCondition", study.volume().condition());
    }
    if (mc.hitResult instanceof BlockHitResult hit) {
      var pos = hit.getBlockPos();
      state.addProperty("labAim", pos.equals(at) ? "panel" : pos.equals(at.south()) ? "sample"
          : pos.equals(at.below()) ? "stand" : pos.equals(at.south().below()) ? "base" : "other");
      if (study != null && pos.equals(at.south()) && hit.getDirection() == Direction.UP)
        state.addProperty("labBrushable",
            study.volume().preview(study.target(hit), Direction.UP, SpecimenVolume.Tool.BRUSH).changes());
    }
  }
}
