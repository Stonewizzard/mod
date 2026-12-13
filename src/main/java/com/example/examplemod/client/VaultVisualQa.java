package com.example.examplemod.client;

import com.example.examplemod.VaultContent;
import com.example.examplemod.VaultGrateBlock;
import com.example.examplemod.VaultSmith;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Camera marks in the unrotated trial template placed by the vanilla command at (0,100,0). */
final class VaultVisualQa {
  private static final BlockPos BASE = new BlockPos(7,101,4);
  private static final Vec3 FEET = Vec3.atBottomCenterOf(BASE);
  private static volatile boolean active;

  private static void stand(ServerPlayer player, double x, double z, double tx, double ty, double tz) {
    var eye = FEET.add(x, player.getEyeHeight(), z);
    var aim = FEET.add(tx, ty, tz).subtract(eye);
    player.setDeltaMovement(Vec3.ZERO);
    player.connection.teleport(eye.x, FEET.y + .01, eye.z,
        (float)Math.toDegrees(Math.atan2(-aim.x, aim.z)),
        (float)-Math.toDegrees(Math.atan2(aim.y, Math.hypot(aim.x, aim.z))));
  }

  static void command(ServerPlayer player, String action) {
    if (player == null) return;
    switch (action) {
      case "vault_fixture" -> {
        active = true;
        player.setGameMode(GameType.SURVIVAL);
        var inventory = player.getInventory();
        inventory.clearContent();
        inventory.setItem(0, new ItemStack(VaultContent.SEAL.get()));
        inventory.setItem(1, new ItemStack(Items.NETHERITE_SWORD));
        player.inventoryMenu.broadcastChanges();
        stand(player, 0, 10.8, 0, 2.5, 1);
      }
      case "vault_portrait" -> stand(player, 0, 7.4, 0, 2.1, 0);
      case "vault_seal" -> stand(player, 0, 8.75, 0, -.1, 10);
      case "vault_front" -> stand(player, 0, 6.75, 0, 1.9, 0);
      case "vault_flank" -> stand(player, -3, 7.5, 0, 1.7, 1.5);
      case "vault_vent" -> stand(player, 3.1, 6, 4, .7, 4);
      case "vault_center" -> stand(player, 0, 3.65, 0, 1.95, 0);
      case "vault_close" -> stand(player, 0, 2.05, 0, 2.1, 0);
      case "vault_far" -> stand(player, 5.05, 10.8, 0, 2, 0);
      case "vault_retreat" -> stand(player, 0, 12, 0, 2, 0);
      case "vault_side" -> stand(player, 5.5, 3, 0, 2, 1);
    }
  }

  static void observe(Minecraft mc, JsonObject out) {
    if (!active || mc.level == null || mc.player == null) return;
    var level = mc.level;
    var player = mc.player;
    var bosses = level.getEntitiesOfClass(VaultSmith.class, new AABB(BASE).inflate(16));
    out.addProperty("vaultCount", bosses.size());
    out.addProperty("vaultFloor", level.getBlockState(BASE.south(10).below()).is(VaultContent.PEDESTAL.get()));
    out.addProperty("vaultDoor", mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(BASE.south(10).below()));
    out.addProperty("vaultValve", mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(BASE.offset(4, 0, 4)));
    out.addProperty("vaultX", player.getX() - FEET.x);
    out.addProperty("vaultZ", player.getZ() - FEET.z);
    out.addProperty("vaultLife", player.getHealth());
    out.addProperty("vaultGround", player.onGround());
    out.addProperty("vaultEmpty", player.getMainHandItem().isEmpty());
    out.addProperty("vaultBlade", player.getMainHandItem().is(Items.NETHERITE_SWORD));
    int lit = 0, rewards = 0;
    for (int x = -1; x <= 1; x++) for (int z = 2; z <= 7; z++) {
      var state = level.getBlockState(BASE.offset(x, -1, z));
      if (state.is(VaultContent.GRATE.get()) && state.getValue(VaultGrateBlock.LIT)) lit++;
    }
    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
      var stack = player.getInventory().getItem(i);
      if (stack.is(VaultContent.IMPRINT.get())) rewards += stack.getCount();
    }
    out.addProperty("vaultLit", lit);
    out.addProperty("vaultImprints", rewards);
    if (bosses.size() != 1) return;
    var smith = bosses.getFirst();
    out.addProperty("vaultAim", mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == smith);
    out.addProperty("vaultPhase", smith.phase().name());
    out.addProperty("vaultTick", smith.ticks());
    out.addProperty("vaultDuration", smith.duration());
    out.addProperty("vaultVented", smith.vented());
    out.addProperty("vaultHealth", smith.getHealth());
  }

  private VaultVisualQa() {}
}
