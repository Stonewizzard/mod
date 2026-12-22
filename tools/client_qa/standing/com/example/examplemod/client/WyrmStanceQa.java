package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** A single standing operator on the south side of shop_guardian. Only setup touches position or stock. */
final class WyrmStanceQa implements Consumer<ServerTickEvent.Pre> {
  private final ServerPlayer player;
  private final WorkshopBlockEntity forge;
  private final Vec3 base, stance;
  private Vec3 gaze, start;
  private volatile Vec3 mark;
  private boolean watching, formed;
  private volatile int turning, ticks;
  private volatile boolean collected;
  private volatile String error = "";

  WyrmStanceQa(ServerPlayer player, BlockPos at) {
    this.player = player;
    forge = (WorkshopBlockEntity) player.level().getBlockEntity(at);
    if (forge.front() != Direction.SOUTH || forge.kind() != WorkshopKind.FOUNDRY || forge.formed())
      throw new IllegalStateException("Expected the south-facing unfinished Wyrm");
    base = Vec3.atBottomCenterOf(at);
    stance = local(0,0,-32);
    gaze = local(0,26,0);
    // Remove unrelated component fixtures. Keep only the single recipe and final runestone.
    for (int slot = 4; slot <= 6; slot++) player.getInventory().setItem(slot, ItemStack.EMPTY);
    player.inventoryMenu.broadcastChanges();
    // shop_guardian initially grants flight for the overhead establishing shot.
    player.getAbilities().flying = false;
    player.getAbilities().mayfly = false;
    player.onUpdateAbilities();
    player.setDeltaMovement(Vec3.ZERO);
    if (!player.teleportTo(player.level(), stance.x, stance.y, stance.z, Set.of(), 180, 0, true))
      throw new IllegalStateException("Could not set the initial Wyrm stance");
  }

  private Vec3 local(double x, double y, double z) {
    return base.add(x/16, y/16, -z/16);
  }

  BlockPos aim(String name) {
    if (!watching) {
      watching = true;
      NeoForge.EVENT_BUS.addListener(ServerTickEvent.Pre.class, this);
    }
    start = gaze;
    mark = switch (name) {
      // The floor close to the opening clears the full blocks to its left and above.
      case "gap" -> local(35,-.2,-22);
      case "hot", "lava" -> local(-62,10.5,-5.9);
      case "cold", "bucket" -> local(48,12,-11.9);
      case "ancient", "copper" -> local(4,11.5,-5.9);
      // The near tooth hides the bottom of the cold handle. Pick the exposed link above it.
      case "right" -> local(63.1,26.5,-10.3);
      case "left" -> local(-62.5,20,-2.9);
      case "result" -> local(51,21,-5.9);
      default -> throw new IllegalArgumentException(name);
    };
    turning = 14;
    return BlockPos.containing(mark);
  }

  private void look(Vec3 point) {
    gaze = point;
    player.lookAt(EntityAnchorArgument.Anchor.EYES, point);
  }

  // Aim only. Keep the rising crucible, crossing, pour and descent in the player's field of view.
  private void follow() {
    var mouth = local(-22,25,0);
    var mould = local(23,30,0);
    if (ticks <= 12) look(mark.lerp(mouth, ticks / 12.0));
    else if (ticks > 66 && ticks <= 95) look(mouth.lerp(mould, (ticks-66) / 29.0));
    else if (ticks > 136 && ticks <= 166) look(mould.lerp(local(7,21,0), (ticks-136) / 30.0));
  }

  @Override public void accept(ServerTickEvent.Pre event) {
    var clock = event.getServer().tickRateManager();
    formed |= forge.formed();
    if (!player.onGround() || player.position().distanceToSqr(stance) > .000001
        || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL || player.isShiftKeyDown()
        || clock.isFrozen() || clock.tickrate() != 20 || forge.isRemoved() || formed && !forge.formed())
      error = "Lost standing position, Survival mode, real-time clock or frame";
    if (turning > 0) {
      look(start.lerp(mark, (15-turning) / 14.0));
      turning--;
    }
    var p = forge.process();
    if (p.phase != WorkshopProcess.IDLE) {
      boolean melt = ticks < 100;
      if (!formed || p.phase != (melt ? WorkshopProcess.MELT : WorkshopProcess.QUENCH)
          || p.duration != (melt ? 100 : 80) || p.ticks != (melt ? 100 : 180) - ticks
          || p.heat != 1 || p.chill != 1 || !p.hot.is(Items.LAVA_BUCKET) || !p.cold.is(Items.WATER_BUCKET)
          || !p.target.is(AncientAnvilContent.INGOT.get()) || !p.donor.is(Items.COPPER_INGOT)
          || p.hot.getCount() != 1 || p.cold.getCount() != 1 || p.target.getCount() != 1 || p.donor.getCount() != 1)
        error = "Unexpected phase, contents or clock at cast tick " + ticks;
      ticks++;
      follow();
    } else if (ticks > 0) {
      if (ticks != 180 || p.ticks != 0 || p.heat != 0 || p.chill != 0 || !p.donor.isEmpty())
        error = "Unexpected end of cast at " + ticks;
      var inv = player.getInventory();
      if (p.hot.isEmpty()) {
        if (!p.target.isEmpty() || !p.cold.isEmpty() || inv.countItem(ForgedFittings.item(3)) != 1
            || inv.countItem(Items.LAVA_BUCKET) != 1 || inv.countItem(Items.BUCKET) != 1
            || inv.countItem(Items.WATER_BUCKET) != 0 || inv.countItem(Items.COPPER_INGOT) != 0
            || inv.countItem(AncientAnvilContent.INGOT.get()) != 0)
          error = "Wrong inventory after collection";
        collected = true;
      }
    }
    if (collected || !error.isEmpty()) NeoForge.EVENT_BUS.unregister(this);
  }

  void observe(Minecraft mc, JsonObject state) {
    state.addProperty("wyrmStanding", mc.player.onGround() && mc.player.position().distanceToSqr(stance) < .000001);
    state.addProperty("wyrmError", error);
    state.addProperty("wyrmCastTicks", ticks);
    state.addProperty("wyrmCollected", collected);
    if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
      var point = hit.getLocation();
      var distance = mc.player.getEyePosition().distanceTo(point);
      state.addProperty("wyrmDistance", distance);
      state.addProperty("wyrmLegal", distance <= Math.min(4.5, mc.player.blockInteractionRange()));
      state.addProperty("wyrmAtMark", turning == 0 && mark != null && point.distanceTo(mark) < 1.0/16);
      state.addProperty("wyrmFace", hit.getDirection().name());
      state.addProperty("wyrmX", 16*(point.x-base.x));
      state.addProperty("wyrmY", 16*(point.y-base.y));
      state.addProperty("wyrmZ", 16*(base.z-point.z));
    }
  }
}
