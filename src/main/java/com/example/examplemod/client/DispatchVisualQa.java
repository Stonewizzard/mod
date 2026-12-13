package com.example.examplemod.client;

import com.example.examplemod.AncientAnvilBlockEntity;
import com.example.examplemod.AncientForgeContent;
import com.example.examplemod.DispatchContent;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Supply a stocked barrel and a second barrel item. Normal clicks perform the entire inscription. */
final class DispatchVisualQa {
  private static volatile BlockPos source;
  private static volatile Counts audit;
  private record Counts(int revision, int sent, int left, int xp, int other) {}

  private static void prepare(ServerPlayer player) {
    var level = player.level();
    var pos = RunicScene.mill.east(5).above(3);
    level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
    var barrel = (BarrelBlockEntity) level.getBlockEntity(pos);
    barrel.setItem(0, new ItemStack(Items.AMETHYST_SHARD, 9));
    player.getInventory().setItem(3, new ItemStack(DispatchContent.STYLUS.get()));
    player.getInventory().setItem(4, new ItemStack(Items.BARREL));
    player.inventoryMenu.broadcastChanges();
    // Enough to pay from the wrong wallet on the ninth request.
    player.giveExperiencePoints(25);
    audit = null;
    source = pos;
  }

  private static void platform(ServerPlayer player) {
    // Keep the underside clear for the six-sided demonstration, then fit a shelf beneath both
    // barrels and ground the player so crouching never changes their elevation.
    var level = player.level();
    for (int x = -1; x <= 1; x++) {
      for (int z = -1; z <= 0; z++) {
        var top = source.offset(x, -1, z);
        level.setBlockAndUpdate(top, AncientForgeContent.BRICKS.get().defaultBlockState());
        if (x != 0)
          for (int y = 1; y <= 2; y++)
            level.setBlockAndUpdate(top.below(y), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
      }
      level.setBlockAndUpdate(source.offset(x, -2, -3), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
    }
    player.getAbilities().flying = false;
    player.onUpdateAbilities();
    player.setDeltaMovement(Vec3.ZERO);
    player.connection.teleport(source.getX() + .5, source.getY() - 1, source.getZ() - 2.5, 0, 0);
  }

  // A closed barrel never sends its inventory to clients. Snapshot both inventories and both
  // anvil balances on the server thread after the click, without opening either container.
  private static void audit(ServerPlayer player) {
    var level = player.level();
    var from = (BarrelBlockEntity) level.getBlockEntity(source);
    var to = (BarrelBlockEntity) level.getBlockEntity(source.north());
    var bank = (AncientAnvilBlockEntity) level.getBlockEntity(RunicScene.bank);
    var other = (AncientAnvilBlockEntity) level.getBlockEntity(RunicScene.other);
    audit = new Counts(audit == null ? 1 : audit.revision + 1,
        to.countItem(Items.AMETHYST_SHARD), from.countItem(Items.AMETHYST_SHARD),
        bank.storedExperience(), other.storedExperience());
  }

  static void command(ServerPlayer player, String action) {
    if (action.equals("dispatch_fixture")) prepare(player);
    if (source == null) return;
    var center = Vec3.atCenterOf(source);
    switch (action) {
      case "dispatch_audit" -> audit(player);
      case "dispatch_place" -> platform(player);
      case "dispatch_front" -> RunicScene.look(player, center.add(1.5, 1.34, -1.62), center);
      case "dispatch_back" -> RunicScene.look(player, center.add(-1.5, -1.32, 1.62), center);
      case "dispatch_pair" -> RunicScene.look(player, center.add(2.36, 1.65, -1.83),
          center.add(0, -.08, -.5));
      case "dispatch_rim" -> RunicScene.look(player, center.add(1.54, 1.9, -1.28),
          center.add(0, .5, -.4));
      case "dispatch_receiver" -> RunicScene.aim(player, source.north(), 0, 1.26, -2, .5);
      default -> {
        var face = action.equals("dispatch_fixture") ? Direction.NORTH
            : Direction.valueOf(action.substring("dispatch_".length()).toUpperCase(java.util.Locale.ROOT));
        double distance = face == Direction.DOWN ? 1.7 : 2.15;
        RunicScene.look(player, center.add(face.getStepX() * distance,
            face.getStepY() * distance, face.getStepZ() * distance), center);
      }
    }
  }

  static void observe(Minecraft mc, JsonObject state) {
    if (source == null || mc.level == null || mc.player == null) return;
    var player = mc.player;
    state.addProperty("dispatchSneak", player.isShiftKeyDown());
    state.addProperty("dispatchFloor", player.onGround());
    state.addProperty("dispatchStylus", player.getMainHandItem().is(DispatchContent.STYLUS.get()));
    state.addProperty("dispatchBarrel", player.getMainHandItem().is(Items.BARREL));
    state.addProperty("dispatchCovered", mc.level.getBlockState(source.north()).is(Blocks.BARREL));
    if (mc.level.getBlockEntity(source) instanceof BarrelBlockEntity barrel) {
      int marks = 0;
      for (var side : Direction.values()) if (DispatchContent.etched(barrel, side)) marks++;
      state.addProperty("dispatchMarks", marks);
      state.addProperty("dispatchBound", DispatchContent.bound(barrel, Direction.NORTH));
    }
    if (mc.hitResult instanceof BlockHitResult hit) {
      if (hit.getBlockPos().equals(source)) {
        var point = hit.getLocation().subtract(Vec3.atLowerCornerOf(source));
        boolean rim = hit.getDirection() == Direction.UP && point.z < .1875
            && point.z > 0 && Math.abs(point.x - .5) < .25;
        state.addProperty("dispatchAim", rim ? "rim" : hit.getDirection().getSerializedName());
      } else if (hit.getBlockPos().equals(source.north())) {
        state.addProperty("dispatchAim", "receiver");
      }
    }
    var snapshot = audit;
    if (snapshot != null) {
      state.addProperty("dispatchRead", snapshot.revision);
      state.addProperty("dispatchSent", snapshot.sent);
      state.addProperty("dispatchLeft", snapshot.left);
      state.addProperty("dispatchBank", snapshot.xp);
      state.addProperty("dispatchOther", snapshot.other);
    }
    if (player.containerMenu != player.inventoryMenu) {
      var first = player.containerMenu.getSlot(0).getItem();
      if (first.is(Items.AMETHYST_SHARD)) state.addProperty("dispatchCount", first.getCount());
    }
  }
}
