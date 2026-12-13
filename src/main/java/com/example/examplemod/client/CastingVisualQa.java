package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Supply a foundry bay and a camera. Every bench and cauldron action is a real use. */
final class CastingVisualQa {
  private static volatile BlockPos core;

  static void command(ServerPlayer player, String action) {
    if (action.equals("casting_fixture")) {
      var level = player.level();
      core = player.blockPosition().above(5);
      var brick = AncientForgeContent.BRICKS.get().defaultBlockState();
      for (int x = -7; x <= 7; x++) {
        for (int z = -7; z <= 5; z++) {
          level.setBlock(core.offset(x, -1, z), Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 3);
        }
        for (int y = 0; y < 5; y++)
          level.setBlock(core.offset(x, y, 3), x % 4 == 0 ? brick : Blocks.STONE_BRICKS.defaultBlockState(), 3);
      }
      for (int x = -1; x <= 1; x++) level.setBlock(core.offset(x, -1, 0), brick, 3);
      level.setBlock(core.east(), Blocks.LAVA_CAULDRON.defaultBlockState(), 3);
      level.setBlock(core.west(), Blocks.CAULDRON.defaultBlockState(), 3);
      player.setGameMode(GameType.SURVIVAL);
      var inventory = player.getInventory();
      inventory.clearContent();
      inventory.setItem(0, new ItemStack(CastingBenchContent.ITEM.get()));
      inventory.setItem(1, new ItemStack(AncientAnvilContent.INGOT.get()));
      inventory.setItem(2, new ItemStack(Items.COPPER_INGOT));
      inventory.setItem(3, new ItemStack(Items.WATER_BUCKET));
      player.inventoryMenu.broadcastChanges();
    }
    if (core == null) return;
    player.getAbilities().mayfly = true;
    player.getAbilities().flying = true;
    player.onUpdateAbilities();
    player.setDeltaMovement(Vec3.ZERO);
    // All angles face the front of the same north-facing station.
    double x = 0, z = -1.53, eye = 2.02, aim = .55;
    switch (action) {
      case "casting_fixture" -> aim = 0;
      case "casting_lip" -> { x = -.49; z = -1.12; eye = 2.32; aim = .61; }
      case "casting_angle" -> { x = -.77; z = -1.21; eye = 1.77; }
      case "casting_wide" -> { x = 1.42; z = -3.6; eye = 2.3; }
      case "casting_hand" -> { z = -2.15; eye = 1.65; aim = .9; }
      case "casting_water" -> { x = -1; aim = .45; }
    }
    double offset = action.equals("casting_water") ? 0 : x;
    player.connection.teleport(core.getX() + .5 + x, core.getY() + eye - player.getEyeHeight(),
        core.getZ() + .5 + z, (float) Math.toDegrees(Math.atan2(offset, -z)),
        (float) Math.toDegrees(Math.atan2(eye - aim, Math.hypot(offset, z))));
  }

  static void observe(Minecraft mc, JsonObject state) {
    if (core == null || mc.player == null || mc.level == null) return;
    var inv = mc.player.getInventory();
    var held = mc.player.getMainHandItem();
    state.addProperty("castHeld", held.isEmpty() ? "empty" :
        held.is(CastingBenchContent.ITEM.get()) ? "bench" : held.is(Items.WATER_BUCKET) ? "water" :
        held.is(Items.COPPER_INGOT) ? "copper" : held.is(AncientAnvilContent.INGOT.get()) ? "ancient" :
        held.is(ForgedFittings.item(3)) ? "connector" : "other");
    state.addProperty("castAncient", inv.countItem(AncientAnvilContent.INGOT.get()));
    state.addProperty("castCopper", inv.countItem(Items.COPPER_INGOT));
    state.addProperty("castOutput", inv.countItem(ForgedFittings.item(3)));
    state.addProperty("castBucket", inv.countItem(Items.BUCKET));
    for (int i = 0; i < 9; i++)
      if (inv.getItem(i).is(ForgedFittings.item(3))) state.addProperty("castKey", i + 1);
    var water = mc.level.getBlockState(core.west());
    state.addProperty("castWater", water.is(Blocks.WATER_CAULDRON) ? water.getValue(LayeredCauldronBlock.LEVEL) : 0);
    state.addProperty("castLava", mc.level.getBlockState(core.east()).is(Blocks.LAVA_CAULDRON));
    if (mc.hitResult instanceof BlockHitResult hit) {
      var pos = hit.getBlockPos();
      state.addProperty("castAim", pos.equals(core) ? "bench" : pos.equals(core.below()) ? "floor" :
          pos.equals(core.west()) ? "water" : "elsewhere");
    }
    if (mc.level.getBlockEntity(core) instanceof CastingBenchBlockEntity be) {
      state.addProperty("castStage", be.stage().name());
      state.addProperty("castTicks", be.ticks());
      state.addProperty("castPaused", be.paused());
    }
  }
}
