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

/** Disposable two-bank workshop. Only fixtures and camera placement run through this bridge. */
final class RunicScene {
  static volatile BlockPos mill, bank, other;

  static void prepare(ServerPlayer player) {
    var level = player.level();
    mill = player.blockPosition().above(6);
    bank = mill.south(6);
    other = bank.east(6);
    for (int x = -7; x <= 10; x++) {
      for (int z = -10; z <= 10; z++)
        level.setBlock(mill.offset(x, -1, z), Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 3);
      for (int y = 0; y < 5; y++)
        level.setBlock(mill.offset(x, y, 9), x % 4 == 0 ? AncientForgeContent.BRICKS.get().defaultBlockState()
            : Blocks.STONE_BRICKS.defaultBlockState(), 3);
    }
    for (var pos : new BlockPos[]{bank, other}) {
      level.setBlock(pos, AncientAnvilContent.ANVIL.get().defaultBlockState()
          .setValue(AncientAnvilBlock.FACING, Direction.NORTH), 3);
      AncientAnvilBlockEntity.refresh(level, pos, level.getBlockState(pos));
    }
    for (var side : new Direction[]{Direction.EAST, Direction.WEST})
      level.setBlock(mill.relative(side), RunicContent.STONE.get().defaultBlockState()
          .setValue(GrindingStoneBlock.FACING, side.getOpposite()), 3);
    level.setBlock(mill, RunicContent.MILL.get().defaultBlockState(), 3);
    player.setGameMode(GameType.SURVIVAL);
    var inv = player.getInventory();
    inv.clearContent();
    inv.setItem(0, new ItemStack(RunicContent.ROD.get()));
    inv.setItem(1, new ItemStack(Items.LAPIS_LAZULI, 2));
    inv.setItem(2, new ItemStack(Items.IRON_INGOT));
    player.inventoryMenu.broadcastChanges();
  }

  static void aim(ServerPlayer player, BlockPos pos, double dx, double eye, double dz, double height) {
    look(player, Vec3.atBottomCenterOf(pos).add(dx, eye, dz),
        Vec3.atBottomCenterOf(pos).add(0, height, 0));
  }

  static void look(ServerPlayer player, Vec3 eye, Vec3 target) {
    player.getAbilities().mayfly = true;
    player.getAbilities().flying = true;
    player.onUpdateAbilities();
    player.setDeltaMovement(Vec3.ZERO);
    var offset = eye.subtract(target);
    player.connection.teleport(eye.x, eye.y - player.getEyeHeight(), eye.z,
        (float) Math.toDegrees(Math.atan2(offset.x, -offset.z)),
        (float) Math.toDegrees(Math.atan2(offset.y, Math.hypot(offset.x, offset.z))));
  }

  static void command(ServerPlayer player, String action) {
    if (action.equals("mill_fixture")) prepare(player);
    if (mill == null) return;
    switch (action) {
      case "mill_bank" -> aim(player, bank, 0, 1.68, -3.7, .65);
      case "mill_second" -> aim(player, other, 0, 1.68, -3.7, .65);
      case "mill_face" -> aim(player, mill, 0, 2.07, -2.26, .38);
      case "mill_near" -> aim(player, mill, .28, 2.1, -1.88, .62);
      case "mill_far" -> aim(player, mill, -1.7, 2.65, -3.85, .79);
      case "mill_angle" -> aim(player, mill, 2.4, 2.7, -2.45, .62);
      case "mill_filled" -> ((AncientAnvilBlockEntity) player.level().getBlockEntity(bank))
          .insertExperience(250, false);
      default -> aim(player, mill, 0, 2.22, -3.16, .77);
    }
  }

  static void observe(Minecraft mc, JsonObject state) {
    if (mill == null || mc.player == null || mc.level == null) return;
    if (mc.level.getBlockEntity(bank) instanceof AncientAnvilBlockEntity a)
      state.addProperty("linkedXP", a.storedExperience());
    if (mc.level.getBlockEntity(other) instanceof AncientAnvilBlockEntity b)
      state.addProperty("otherXP", b.storedExperience());
    var held = mc.player.getMainHandItem();
    state.addProperty("runeHeld", held.isEmpty() ? "empty" : held.is(RunicContent.ROD.get())
        ? "rod" : held.is(Items.LAPIS_LAZULI) ? "lapis" : "other");
    state.addProperty("runeWallet", AnvilExperience.available(mc.player));
    state.addProperty("runeLapis", mc.player.getInventory().countItem(Items.LAPIS_LAZULI));
    var rod = RunicLink.read(mc.player.getInventory().getItem(0));
    state.addProperty("rodChoice", !rod.bound() ? "none" : rod.pos().equals(bank) ? "first" : "second");
    if (mc.hitResult instanceof BlockHitResult hit) {
      var at = hit.getBlockPos();
      var core = AnvilWork.core(mc.level, at);
      state.addProperty("runeAim", at.equals(mill) ? "mill" : bank.equals(core) ? "first"
          : other.equals(core) ? "second" : "elsewhere");
    }
    if (mc.level.getBlockEntity(mill) instanceof LapisMillBlockEntity be) {
      state.addProperty("millBound", be.bound());
      state.addProperty("millLoaded", be.loaded());
      state.addProperty("millTicks", be.ticks());
      state.addProperty("millActive", be.active());
    }
  }

  private RunicScene() {}
}
