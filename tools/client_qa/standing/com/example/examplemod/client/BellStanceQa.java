package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** One grounded Survival operation. Only setup can position the player or supply the input. */
final class BellStanceQa implements Consumer<ServerTickEvent.Pre> {
  private final ServerPlayer player;
  private final WorkshopBlockEntity bell;
  private final Vec3 feet;
  private final ItemStack input = StrengthViseTests.target();
  private final Consumer<PlayLevelSoundEvent> listener = this::strike;
  private ItemStack result;
  private boolean watching;
  private volatile int ticks;
  private volatile List<Integer> strikes = List.of();
  private volatile boolean done, collected;
  private volatile String error = "";

  BellStanceQa(ServerPlayer player, BlockPos at, Direction front) {
    this.player = player;
    var level = player.level();
    // Keep the actual Creative placement for South. Space the other three fixtures around
    // a square on the existing flat ground, with their backs facing out.
    var origin = switch (front) {
      case SOUTH -> at;
      case WEST -> at.east(14);
      case NORTH -> at.south(14);
      case EAST -> at.west(14);
      default -> throw new IllegalArgumentException(front.name());
    };
    bell = front == Direction.SOUTH ? (WorkshopBlockEntity)level.getBlockEntity(origin)
        : WorkshopPattern.build(level, origin, front, WorkshopKind.BELL, 0);
    if (bell == null || bell.kind() != WorkshopKind.BELL || !bell.formed() || bell.front() != front
        || bell.process().phase != WorkshopProcess.IDLE || !bell.process().target.isEmpty())
      throw new IllegalStateException("Expected an empty formed Bell facing " + front);
    player.setGameMode(GameType.SURVIVAL);
    player.getInventory().clearContent();
    player.getInventory().setItem(0, input.copy());
    player.inventoryMenu.broadcastChanges();
    feet = local(32,0,-69);
    if (!player.teleportTo(level, feet.x, feet.y, feet.z, Set.of(), front.getOpposite().toYRot(), 0, true))
      throw new IllegalStateException("Could not set the initial Survival stance");
  }

  BlockPos origin() { return bell.getBlockPos(); }

  private Vec3 local(double x, double y, double z) {
    var front = bell.front();
    var right = front.getCounterClockWise();
    return Vec3.atBottomCenterOf(origin()).add((right.getStepX()*x-front.getStepX()*z)/16, y/16,
        (right.getStepZ()*x-front.getStepZ()*z)/16);
  }

  void aim(String mark) {
    if (!watching) {
      watching = true;
      NeoForge.EVENT_BUS.addListener(ServerTickEvent.Pre.class, this);
      NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.class, listener);
    }
    player.lookAt(EntityAnchorArgument.Anchor.EYES, switch (mark) {
      case "stump", "collect" -> local(0,6,-15);
      case "preview", "confirm" -> local(45,37,-8);
      case "watch" -> local(6,34,-3);
      default -> throw new IllegalArgumentException(mark);
    });
  }

  private void strike(PlayLevelSoundEvent e) {
    if (e.getLevel() != player.level() || e.getSound() == null || e.getSound().value() != SoundEvents.BELL_BLOCK) return;
    int elapsed = 168 - bell.process().ticks;
    int index = strikes.size();
    if (index >= 3 || elapsed != 61 + 17*index || e.getSource() != SoundSource.BLOCKS
        || e.getNewPitch() != .772F || e.getNewVolume() != (index == 0 ? .90F : index == 1 ? .57F : .32F))
      error = "Unexpected strike " + (index+1) + " at " + elapsed;
    var heard = new ArrayList<>(strikes);
    heard.add(elapsed);
    strikes = List.copyOf(heard);
  }

  @Override public void accept(ServerTickEvent.Pre event) {
    var p = bell.process();
    var clock = event.getServer().tickRateManager();
    if (!player.onGround() || player.position().distanceToSqr(feet) > .000001
        || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL || !bell.formed()
        || clock.isFrozen() || clock.tickrate() != 20 || AnvilExperience.available(player) != 25)
      error = "Lost stance, Survival, structure, real-time clock or XP";
    if (!p.donor.isEmpty() || player.getInventory().countItem(input.getItem()) + p.target.getCount() != 1)
      error = "Expected one part across the player and stump";
    if (p.phase == WorkshopProcess.TREAT) {
      if (p.duration != 168 || p.ticks != 168-ticks || p.choice != 16 || !player.getMainHandItem().isEmpty())
        error = "Interrupted annulment at tick " + ticks + ", remaining " + p.ticks;
      if (ticks == 0) {
        result = p.target.copy();
        var rolls = ArtifactModifiers.read(result);
        if (!result.is(input.getItem()) || !ComponentWork.recovered(input).equals(ComponentWork.recovered(result))
            || rolls.size() != 1 || !ArtifactModifiers.read(input).contains(rolls.getFirst())
            || ComponentWork.state(result).getIntOr("Actions", 0) != 1)
          error = "Expected one original roll and exactly one annulment at confirmation";
      } else if (!ItemStack.matches(result, p.target)) error = "Result changed at tick " + ticks;
      ticks++;
    } else if (p.phase != WorkshopProcess.IDLE || p.ticks != 0) {
      error = "Unexpected phase or countdown";
    } else if (ticks == 0) {
      if (!ItemStack.matches(input, p.target.isEmpty() ? player.getMainHandItem() : p.target))
        error = "Input changed before confirmation";
    } else {
      if (ticks != 168 || strikes.size() != 3) error = "Premature finish or missing strike";
      if (p.target.isEmpty()) {
        if (!done || !ItemStack.matches(result, player.getMainHandItem())) error = "Wrong part collected";
        collected = true;
      } else if (!ItemStack.matches(result, p.target)) error = "Result changed before collection";
      else done = true;
    }
    if (collected || !error.isEmpty()) {
      NeoForge.EVENT_BUS.unregister(this);
      NeoForge.EVENT_BUS.unregister(listener);
    }
  }

  void observe(Minecraft mc, JsonObject state) {
    state.addProperty("bellGrounded", mc.player.onGround() && mc.player.position().distanceToSqr(feet) < .000001);
    state.addProperty("bellError", error);
    state.addProperty("bellElapsed", ticks);
    state.addProperty("bellDone", done);
    state.addProperty("bellCollected", collected);
    var heard = new JsonArray();
    for (int elapsed : strikes) heard.add(elapsed);
    state.add("bellStrikes", heard);
    if (mc.hitResult != null) {
      double d = mc.hitResult.getLocation().distanceTo(mc.player.getEyePosition());
      state.addProperty("bellDistance", d);
      state.addProperty("bellLegal", d <= 4.5 && d <= mc.player.blockInteractionRange());
    }
  }
}
