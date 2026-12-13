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
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A real Tier 6 fixture. The bridge never places a collar, requests a quote or moves an output. */
final class CollarVisualQa {
  private static volatile BlockPos core;
  private record Audit(int sequence, int xp, int output, int chest, int wallet) {}
  private static volatile Audit audit;

  private static void prepare(ServerPlayer player) {
    var level = player.level();
    var pos = player.blockPosition().above(8);
    for (int x = -12; x <= 12; x++) {
      for (int z = -20; z <= 10; z++) {
        level.setBlockAndUpdate(pos.offset(x, -1, z), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        if (Math.abs(x) <= 6 && Math.abs(z) <= 6)
          level.setBlockAndUpdate(pos.offset(x, -2, z), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
      }
    }
    AnvilTierSixTests.prepare(level, pos, Direction.NORTH, AnvilTierSix.stainedGlass("blue"), true);
    var bank = (AncientAnvilBlockEntity) level.getBlockEntity(pos);
    level.setBlockAndUpdate(pos.north(5).below(),
        ForgeRunes.BLOCKS.get(ForgeRune.COLLECTION).get().defaultBlockState());
    ForgeRunes.members(bank);
    AncientAnvilBlockEntity.refresh(level, pos, bank.getBlockState());
    AncientAnvilContent.ANVIL.get().setPlacedBy(level, pos, bank.getBlockState(), player,
        new ItemStack(AncientAnvilContent.ANVIL_ITEM.get()));
    level.setBlockAndUpdate(pos.north(14),
        Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
    player.setGameMode(GameType.SURVIVAL);
    player.getInventory().clearContent();
    player.getInventory().setItem(0, new ItemStack(SculkCollarContent.ITEM.get()));
    player.getInventory().setItem(1, new ItemStack(Items.STONE_PICKAXE));
    player.inventoryMenu.broadcastChanges();
    player.giveExperiencePoints(48 - AnvilExperience.available(player));
    audit = null;
    core = pos;
  }

  // Crouching moves a flying player. Interact from the floor with both eye heights on target.
  private static void stand(ServerPlayer player, BlockPos pos, double dx, double dz, double height) {
    player.getAbilities().flying = false;
    player.getAbilities().mayfly = false;
    player.onUpdateAbilities();
    player.setDeltaMovement(Vec3.ZERO);
    var feet = Vec3.atBottomCenterOf(pos).add(dx, 0, dz);
    player.connection.teleport(feet.x, feet.y, feet.z,
        (float) Math.toDegrees(Math.atan2(dx, -dz)),
        (float) Math.toDegrees(Math.atan2(1.62 - height, Math.hypot(dx, dz))));
  }

  static void command(ServerPlayer player, String action) {
    if (action.equals("collar_fixture")) prepare(player);
    if (core == null) return;
    var pad = core.north(5);
    var dest = core.north(14);
    var bank = (AncientAnvilBlockEntity) player.level().getBlockEntity(core);
    switch (action) {
      case "collar_fixture", "collar_wide" -> RunicScene.aim(player, pad.north(3), 8, 5.4, -2, .7);
      case "collar_chest" -> stand(player, dest, 1.95, 0, .68);
      case "collar_rune" -> stand(player, pad, 1.55, 0, .16);
      case "collar_face" -> stand(player, pad, 1.52, .25, .415);
      case "collar_near" -> RunicScene.aim(player, pad, 1.26, 1.76, -1.1, .32);
      case "collar_queue" -> {
        bank.queueOutput(new ItemStack(Items.IRON_INGOT, 3));
        bank.sync();
      }
      case "collar_fund" -> bank.insertExperience(40, false);
      case "collar_audit" -> {
        var chest = (ChestBlockEntity) player.level().getBlockEntity(dest);
        audit = new Audit(audit == null ? 1 : audit.sequence() + 1, bank.storedExperience(),
            iron(bank.output()), chest.countItem(Items.IRON_INGOT), AnvilExperience.available(player));
      }
    }
  }

  private static int iron(ItemStack stack) {
    return stack.isEmpty() ? 0 : stack.is(Items.IRON_INGOT) ? stack.getCount() : -1;
  }

  static void observe(Minecraft mc, JsonObject state) {
    var pos = core;
    var player = mc.player;
    if (pos == null || player == null || mc.level == null) return;
    var pad = pos.north(5);
    var dest = pos.north(14);
    var held = player.getMainHandItem();
    state.addProperty("collarRemoved", mc.level.isEmptyBlock(pad));
    state.addProperty("collarHeld", held.is(SculkCollarContent.ITEM.get()));
    state.addProperty("collarMarked", dest.equals(SculkCollarItem.destination(held)));
    state.addProperty("collarEmpty", held.isEmpty() && player.getOffhandItem().isEmpty());
    state.addProperty("collarSneak", player.isShiftKeyDown());
    state.addProperty("collarGround", player.onGround());
    if (mc.hitResult instanceof BlockHitResult hit) {
      var at = hit.getBlockPos();
      state.addProperty("collarAim", at.equals(dest) ? "chest" : at.equals(pad) ? "collar"
          : at.equals(pad.below()) && hit.getDirection() == Direction.UP ? "rune" : "elsewhere");
    }
    if (mc.level.getBlockEntity(pos) instanceof AncientAnvilBlockEntity bank) {
      state.addProperty("collarTier", bank.getBlockState().getValue(AncientAnvilBlock.TIER));
      state.addProperty("collarXP", bank.storedExperience());
      state.addProperty("collarOutput", iron(bank.output()));
    }
    if (mc.level.getBlockEntity(pad) instanceof SculkCollarBlockEntity collar) {
      state.addProperty("collarBound", dest.equals(collar.destination()));
      state.addProperty("collarStarved", collar.starved());
      state.addProperty("collarPulse", collar.pulseTicks());
      state.addProperty("collarHeat", collar.heat());
    }
    var snapshot = audit;
    if (snapshot != null) {
      state.addProperty("collarAudit", snapshot.sequence());
      state.addProperty("serverBank", snapshot.xp());
      state.addProperty("serverOutput", snapshot.output());
      state.addProperty("serverChest", snapshot.chest());
      state.addProperty("serverWallet", snapshot.wallet());
    }
    if (player.containerMenu != player.inventoryMenu)
      state.addProperty("collarChestSlot", iron(player.containerMenu.getSlot(0).getItem()));
  }

  private CollarVisualQa() {}
}
