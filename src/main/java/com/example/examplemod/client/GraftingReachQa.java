package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** One journal per disposable Survival fixture. Only setup positions the player or supplies items. */
final class GraftingReachQa implements Consumer<ServerTickEvent.Pre> {
  private final ServerPlayer player;
  private final WorkshopBlockEntity forge;
  private final Direction front;
  private final Vec3 stance;
  private final ItemStack tip = StrengthViseTests.target(), bridge = StrengthViseTests.donor();
  private ItemStack output;
  private boolean watching;
  private volatile int ticks;
  private volatile String error = "";
  private volatile boolean complete, collected;

  GraftingReachQa(ServerPlayer player, BlockPos origin, Direction front) {
    this.player = player;
    this.front = front;
    var level = player.level();
    for (var at : BlockPos.betweenClosed(origin.offset(-5,-1,-5), origin.offset(5,-1,5)))
      level.setBlock(at.immutable(), Blocks.STONE_BRICKS.defaultBlockState(), 2);
    forge = WorkshopPattern.build(level, origin, front, WorkshopKind.TRANSFER, 1);
    // Use the existing recovered tip fixture with only its original Mining Speed roll.
    var root = tip.get(DataComponents.CUSTOM_DATA).copyTag();
    var entries = root.getCompoundOrEmpty(ArtifactModifiers.KEY);
    root.put(ArtifactModifiers.KEY, ArtifactModifiers.writeRolls(entries, List.of(ArtifactModifiers.read(tip).getFirst())));
    tip.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    ArtifactQuality.showRecoveredScore(tip);
    PickaxeTooltips.markCurrent(tip);
    player.setGameMode(GameType.SURVIVAL);
    player.getInventory().clearContent();
    player.getInventory().setItem(0, tip.copy());
    player.getInventory().setItem(1, bridge.copy());
    player.inventoryMenu.broadcastChanges();
    stance = local(-16, 0, -48);
    if (!player.teleportTo(level, stance.x, stance.y, stance.z, Set.of(), front.getOpposite().toYRot(), 0, true))
      throw new IllegalStateException("Could not set the initial Survival stance");
  }

  private Vec3 local(double x, double y, double z) {
    var right = front.getCounterClockWise();
    return Vec3.atBottomCenterOf(forge.getBlockPos()).add(
        (right.getStepX()*x-front.getStepX()*z)/16, y/16, (right.getStepZ()*x-front.getStepZ()*z)/16);
  }

  BlockPos aim(String mark) {
    if (!watching) {
      watching = true;
      NeoForge.EVENT_BUS.addListener(ServerTickEvent.Pre.class, this);
    }
    var point = switch (mark) {
      case "target", "collect" -> local(0,13,-6);
      case "cup" -> local(-48,27,-7);
      case "stud" -> local(11,28,-6);
      case "key", "confirm" -> local(16,24,-7);
      case "watch" -> local(-18,26,4);
      default -> throw new IllegalArgumentException(mark);
    };
    player.lookAt(EntityAnchorArgument.Anchor.EYES, point);
    return BlockPos.containing(point);
  }

  // Sample before the integrated server advances each block entity. Client updates arrive less often.
  @Override public void accept(ServerTickEvent.Pre event) {
    if (!player.onGround() || player.position().distanceToSqr(stance) > .000001
        || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL || !forge.formed()
        || event.getServer().tickRateManager().isFrozen() || event.getServer().tickRateManager().tickrate() != 20)
      error = "Lost stance, Survival mode, structure or real-time clock";
    var p = forge.process();
    if (p.phase == WorkshopProcess.TREAT) {
      if (p.duration != 50 || p.ticks != 50 - ticks || p.choice != 9
          || !ItemStack.matches(tip, p.target) || !ItemStack.matches(bridge, p.donor))
        error = "Input or selection changed at tick " + ticks + ", remaining " + p.ticks;
      ticks++;
    } else if (ticks != 0) {
      if (ticks != 50 || p.phase != WorkshopProcess.IDLE || p.ticks != 0 || !p.donor.isEmpty())
        error = "Premature completion or leftover bridge";
      if (output == null) {
        output = p.target.copy();
        if (!output.is(tip.getItem()) || !ComponentWork.recovered(tip).equals(ComponentWork.recovered(output)))
          error = "The original recovered tip was lost";
        complete = true;
      } else if (p.target.isEmpty()) {
        if (!ItemStack.matches(output, player.getMainHandItem()) || player.getInventory().countItem(tip.getItem()) != 1
            || player.getInventory().countItem(bridge.getItem()) != 0)
          error = "Wrong stack or count after collection";
        collected = true;
      } else if (!ItemStack.matches(output, p.target)) error = "Output changed before collection";
    }
    if (collected || !error.isEmpty()) NeoForge.EVENT_BUS.unregister(this);
  }

  void observe(Minecraft mc, JsonObject state) {
    state.addProperty("reachFacing", front.name());
    state.addProperty("reachStance", mc.player.onGround() && mc.player.position().distanceToSqr(stance) < .000001);
    state.addProperty("reachError", error);
    state.addProperty("reachTicks", ticks);
    state.addProperty("reachDone", complete);
    state.addProperty("reachCollected", collected);
    if (mc.hitResult != null) {
      double distance = mc.hitResult.getLocation().distanceTo(mc.player.getEyePosition());
      state.addProperty("reachDistance", distance);
      state.addProperty("reachLegal", distance <= 4.5 && distance <= mc.player.blockInteractionRange());
    }
  }
}
