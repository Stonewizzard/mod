package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Set the floor, supply deterministic test pairs and aim. Only real player input operates the vise. */
final class ViseVisualQa {
  private static volatile BlockPos at;
  private static volatile List<ArtifactModifiers.Roll> original, speed, fortune;

  private static List<ArtifactModifiers.Roll> expected(
      ItemStack target, ItemStack donor, PickaxeTrait trait) {
    var improved = TierTransfer.preview(target, donor, trait.id).orElseThrow().after();
    return ArtifactModifiers.read(target).stream()
        .map(roll -> roll.id().equals(trait.id) ? improved : roll).toList();
  }

  static void command(ServerPlayer p, String action) {
    if (action.equals("vise_fixture")) {
      var level = p.level();
      var pos = p.blockPosition().above(4);
      for (int x = -8; x <= 8; x++)
        for (int z = -8; z <= 8; z++)
          level.setBlock(pos.offset(x, -2, z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
      level.setBlock(pos.below(), AncientForgeContent.BRICKS.get().defaultBlockState(), 3);

      // A raised stone walkway keeps both the jaws and the cup in sight when crouching.
      for (int x = -5; x <= 5; x++) {
        level.setBlock(pos.offset(x, -1, -2), Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 3);
        for (int y = -1; y < 4; y++)
          level.setBlock(pos.offset(x, y, 3), x % 4 == 0 ? AncientForgeContent.BRICKS.get().defaultBlockState()
              : Blocks.STONE_BRICKS.defaultBlockState(), 3);
      }
      var target = StrengthViseTests.target();
      var donor = StrengthViseTests.donor();
      original = ArtifactModifiers.read(target);
      speed = expected(target, donor, PickaxeTrait.SPEED);
      fortune = expected(target, donor, PickaxeTrait.FORTUNE);
      p.setGameMode(GameType.SURVIVAL);
      var inventory = p.getInventory();
      inventory.clearContent();
      inventory.setItem(0, new ItemStack(StrengthViseContent.ITEM.get()));
      inventory.setItem(1, target);
      inventory.setItem(2, donor);
      inventory.setItem(3, new ItemStack(AncientAnvilContent.IRON_FORGE_HAMMER.get()));
      inventory.setItem(4, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));
      inventory.setItem(5, target.copy());
      inventory.setItem(6, donor.copy());
      p.inventoryMenu.broadcastChanges();
      at = pos;
    }
    p.getAbilities().mayfly = true;
    p.getAbilities().flying = !action.equals("vise_collar");
    p.onUpdateAbilities();
    switch (action) {
      case "vise_fixture" -> view(p, .5, 1.85, -1.35, .5, 0, .5);
      case "vise_target" -> view(p, .5, 1.65, -1.25, .79, .76, .48);
      case "vise_cup" -> view(p, .5, 1.65, -1.25, .21, .76, .48);
      // Feet on the floor to crouch without flying down. Both eye heights aim inside the frame.
      case "vise_collar" -> view(p, .5, p.getEyeHeight(), -1.5, .5, .61, .4);
      case "vise_near" -> view(p, 1.16, 1.8, -.82, .5, .72, .5);
      case "vise_far" -> view(p, -1.4, 2.25, -3, .5, .65, .5);
    }
  }

  private static void view(
      ServerPlayer p, double x, double y, double z, double tx, double ty, double tz) {
    p.setDeltaMovement(Vec3.ZERO);
    p.connection.teleport(
        at.getX() + x, at.getY() + y - p.getEyeHeight(), at.getZ() + z,
        (float) Math.toDegrees(Math.atan2(x - tx, tz - z)),
        (float) Math.toDegrees(Math.atan2(y - ty, Math.hypot(x - tx, z - tz))));
  }

  private static String kind(ItemStack item) {
    if (item.isEmpty()) return "empty";
    if (item.is(StrengthViseContent.ITEM.get())) return "vise";
    if (item.is(AncientAnvilContent.IRON_FORGE_HAMMER.get())) return "hammer";
    if (item.is(ExampleMod.ARCHAEOLOGY_HAMMER.get())) return "field";
    if (item.is(ReconstructionContent.BRIDGE.get())) return "donor";
    if (item.is(ReconstructionContent.LEFT.get())) {
      var rolls = ArtifactModifiers.read(item);
      if (original.equals(rolls)) return "target";
      if (speed.equals(rolls)) return "speed";
      if (fortune.equals(rolls)) return "fortune";
    }
    return "unexpected";
  }

  static void observe(Minecraft mc, JsonObject state) {
    if (at == null || mc.level == null || mc.player == null) return;
    var p = mc.player;
    state.addProperty("viseHeld", kind(p.getMainHandItem()));
    state.addProperty("viseSneak", p.isShiftKeyDown());
    double x = p.getX() - at.getX(), z = p.getZ() - at.getZ();
    if (Math.abs(x - 1.16) < .02) state.addProperty("viseView", "near");
    if (Math.abs(x + 1.4) < .02) state.addProperty("viseView", "far");
    if (Math.abs(z + 1.5) < .02) state.addProperty("viseView", "collar");
    if (mc.hitResult instanceof BlockHitResult hit) {
      state.addProperty("viseFloor", hit.getBlockPos().equals(at.below()) && hit.getDirection() == Direction.UP);
      state.addProperty("viseHit", hit.getBlockPos().equals(at));
      if (hit.getBlockPos().equals(at)) {
        double along = hit.getLocation().x - at.getX();
        state.addProperty("viseAim", along > .625 ? "target" : along < .375 ? "cup" : "collar");
      }
    }
    var inventory = p.getInventory();
    state.addProperty("viseWear", inventory.getItem(3).getDamageValue());
    state.addProperty("viseFieldWear", inventory.getItem(4).getDamageValue());
    state.addProperty("viseTips", inventory.countItem(ReconstructionContent.LEFT.get()));
    state.addProperty("viseBridges", inventory.countItem(ReconstructionContent.BRIDGE.get()));
    for (int i = 0; i < 9; i++) {
      String item = kind(inventory.getItem(i));
      if (item.equals("speed") || item.equals("fortune") || item.equals("empty"))
        state.addProperty("viseKey_" + item, i + 1);
    }
    if (!(mc.level.getBlockEntity(at) instanceof StrengthViseBlockEntity be)) return;
    state.addProperty("viseNorth", be.getBlockState().getValue(StrengthViseBlock.FACING) == Direction.NORTH);
    state.addProperty("viseTarget", kind(be.target()));
    state.addProperty("viseDonor", kind(be.donor()));
    state.addProperty("viseSelection", be.selection());
    state.addProperty("viseTick", be.pourStart() < 0 ? -1 : mc.level.getGameTime() - be.pourStart());
  }
}
