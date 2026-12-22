package com.example.examplemod.client;

import com.example.examplemod.ArtifactModifiers;
import com.example.examplemod.WorkshopBlockEntity;
import com.example.examplemod.WorkshopProcess;
import com.google.gson.JsonObject;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** One grounded Moonfall player. Only initial setup writes a position. */
final class MoonStanceQa implements Consumer<ServerTickEvent.Pre> {
  private final ServerPlayer player;
  private final BlockPos at;
  private final Vec3 stance;
  private volatile Vec3 view;
  private volatile String error = "";
  private volatile int observed;
  private boolean watching, infusing;

  MoonStanceQa(ServerPlayer player, BlockPos at) {
    this.player = player;
    this.at = at;
    stance = local(20, 0, -63);
    player.setDeltaMovement(Vec3.ZERO);
    if (!player.teleportTo(player.level(), stance.x, stance.y, stance.z, Set.of(), 180, 0, true))
      throw new IllegalStateException("Could not ground the Moonfall player");
  }

  // The existing shop_press setup faces south. Model Z increases away from the player.
  private Vec3 local(double x, double y, double z) {
    return Vec3.atBottomCenterOf(at).add(x/16, y/16, -z/16);
  }

  BlockPos look(String action) {
    Vec3 point = switch (action) {
      case "shop_press_gap" -> local(-30, 0, -21);
      case "shop_press_donor" -> local(63, 22.5, -9);
      case "shop_press_target" -> local(0, 14.5, -15);
      case "shop_press_dial" -> local(-18, 25.5, -12);
      case "shop_pull" -> local(18.5, 25.3, -15);
      case "shop_press_view" -> local(22, 40, -4);
      case "shop_moon_pool" -> local(4, 31, -6);
      default -> throw new IllegalArgumentException(action);
    };
    if (!watching) {
      watching = true;
      NeoForge.EVENT_BUS.addListener(ServerTickEvent.Pre.class, this);
    }
    player.lookAt(EntityAnchorArgument.Anchor.EYES, point);
    view = point;
    if (action.equals("shop_press_gap")) return at.offset(-2, -1, 1);
    if (action.equals("shop_press_view") || action.equals("shop_moon_pool")) return null;
    return BlockPos.containing(point);
  }

  @Override public void accept(ServerTickEvent.Pre event) {
    observed++;
    if (!player.onGround() || player.position().distanceToSqr(stance) > .000001
        || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL
        || event.getServer().tickRateManager().isFrozen() || event.getServer().tickRateManager().tickrate() != 20) {
      error = "Lost the grounded Survival stance or real-time clock";
    } else if (player.level().getBlockEntity(at) instanceof WorkshopBlockEntity be) {
      var p = be.process();
      if (p.phase == WorkshopProcess.INFUSE) infusing = true;
      if (infusing && p.phase == WorkshopProcess.IDLE && p.target.isEmpty()) {
        NeoForge.EVENT_BUS.unregister(this);
        return;
      }
    } else error = "Missing Moonfall controller";
    if (!error.isEmpty()) NeoForge.EVENT_BUS.unregister(this);
  }

  void observe(Minecraft mc, JsonObject state, WorkshopBlockEntity be) {
    var p = be.process();
    var eye = mc.player.getEyePosition();
    var point = view;
    state.addProperty("moonAimed", point != null && mc.player.getLookAngle().dot(point.subtract(eye).normalize()) > .99995);
    state.addProperty("moonStanding", mc.player.onGround() && mc.player.position().distanceToSqr(stance) <= .000001);
    state.addProperty("moonObserved", observed);
    state.addProperty("moonError", error);
    state.addProperty("moonController", System.identityHashCode(be));
    if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK) {
      double distance = eye.distanceTo(mc.hitResult.getLocation());
      state.addProperty("moonDistance", distance);
      state.addProperty("moonLegal", distance <= 4.5 && distance <= mc.player.blockInteractionRange());
    }
    var item = p.target.isEmpty() ? mc.player.getMainHandItem() : p.target;
    var rolls = ArtifactModifiers.read(item);
    if (rolls.size() == 2) {
      state.addProperty("moonFirst", rolls.getFirst().id());
      state.addProperty("moonFirstTier", rolls.getFirst().tierRank());
      state.addProperty("moonFirstGrade", rolls.getFirst().scaling().name());
      state.addProperty("moonSecond", rolls.get(1).id());
      state.addProperty("moonSecondTier", rolls.get(1).tierRank());
      state.addProperty("moonSecondGrade", rolls.get(1).scaling().name());
    }
  }
}
