package com.example.examplemod.client;

import com.example.examplemod.AnvilWork;
import com.example.examplemod.ArtifactModifiers;
import com.example.examplemod.PickaxeTooltips;
import com.example.examplemod.PickaxeTrait;
import com.example.examplemod.WorkshopBlockEntity;
import com.example.examplemod.WorkshopProcess;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Loaded only by the study launcher. Selection and collection still use the forge. */
final class GraftingView {
  // Choose the fixture once, independently of the forge's observed selection.
  static final int EXPECTED_CHOICE = "1".equals(System.getenv("GRAFTING_SPEED")) ? 8 : 9;
  record Shot(BlockPos at, boolean rail, boolean running) {}
  static volatile Shot current;
  private boolean filming;
  private Vec3 operator;

  boolean filming() { return filming; }

  boolean position(String mark, ServerPlayer player, WorkshopBlockEntity forge, Vec3 stance, boolean done) {
    var level = player.level();
    var clock = level.tickRateManager();
    var at = forge.getBlockPos();
    if (mark.equals("freeze")) {
      if (forge.process().phase != WorkshopProcess.IDLE) throw new IllegalStateException("Freeze before confirming");
      clock.setFrozen(true);
      return true;
    }
    if (mark.equals("run")) {
      if (current == null || !clock.isFrozen()) throw new IllegalStateException("Frame the shot before release");
      current = new Shot(at, current.rail, true);
      clock.setFrozen(false);
      return true;
    }
    if (mark.equals("back")) {
      if (!done || !filming) throw new IllegalStateException("Complete the cycle before retrieval");
      current = null;
      clock.setTickRate(20);
      player.setGameMode(GameType.SURVIVAL);
      player.setDeltaMovement(Vec3.ZERO);
      if (!player.teleportTo(level, stance.x, stance.y, stance.z, Set.of(), 180, 0, true))
        throw new IllegalStateException("Cannot return to the controls");
      filming = false;
      return true;
    }
    if (!mark.startsWith("rail-") && !mark.startsWith("arm-")) return false;
    var p = forge.process();
    if (!clock.isFrozen() || p.phase != WorkshopProcess.TREAT || p.ticks != 50 || p.choice != EXPECTED_CHOICE)
      throw new IllegalStateException("Expected confirmed extraction " + EXPECTED_CHOICE);
    filming = true;
    current = new Shot(at, mark.startsWith("rail-"), false);
    String view = mark.substring(mark.indexOf('-') + 1);
    clock.setTickRate(switch (view) {
      case "grip", "seat", "donor", "recipient" -> 5;
      case "side", "cup", "stop" -> 10;
      default -> 20;
    });
    var c = Vec3.atBottomCenterOf(at);
    if (view.equals("operator")) {
      // Keep the original standing Survival position throughout the whole stroke.
      operator = stance;
      player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, c.add(0,2.22,0));
      return true;
    }
    player.setGameMode(GameType.SPECTATOR);
    switch (view) {
      // Look along the rails from the center aisle, then back across the end stops.
      case "donor", "recipient" -> {
        int sign = view.equals("donor") ? -1 : 1;
        RegionalVisualQa.look(player, c.add(sign*.96,1.29,2.55), c.add(sign*1.68,1.22,.77));
      }
      case "cup", "stop" -> {
        int sign = view.equals("cup") ? -1 : 1;
        RegionalVisualQa.look(player, c.add(sign*2.85,1.56,1.97), c.add(sign*1.94,1.34,.72));
      }
      case "front" -> RegionalVisualQa.look(player, c.add(0,3.24,5.92), c.add(0,2.31,-.1));
      case "angle" -> RegionalVisualQa.look(player, c.add(3.60,3.23,5.96), c.add(.24,2.15,-.1));
      case "standing" -> RegionalVisualQa.look(player, c.add(0,1.62,4.85), c.add(0,2.40,.33));
      case "side" -> RegionalVisualQa.look(player, c.add(6.48,3.35,3.84), c.add(.75,2.24,-.02));
      case "grip" -> RegionalVisualQa.look(player, c.add(-2.85,2.49,3.21), c.add(-1.94,1.87,.65));
      case "seat" -> RegionalVisualQa.look(player, c.add(2.85,2.49,3.21), c.add(1.94,1.87,.65));
      default -> throw new IllegalArgumentException(view);
    }
    return true;
  }

  // Retain a real stone floor and a quiet backdrop outside the workshop's own cells.
  static void stage(ServerPlayer player, BlockPos origin) {
    var level = player.level();
    for (int x = -13; x <= 13; x++) {
      for (int z = -10; z <= 9; z++) {
        var floor = Math.abs(x) == 12 || Math.abs(z) == 6 ? Blocks.POLISHED_TUFF
            : x % 5 == 0 || z % 5 == 3 ? Blocks.POLISHED_ANDESITE : Blocks.SMOOTH_STONE;
        level.setBlock(origin.offset(x,-1,z), floor.defaultBlockState(), 2);
      }
      for (int y = 0; y < 9; y++) {
        var wall = Math.floorMod(x+4,8) == 0 || y == 2 ? Blocks.POLISHED_ANDESITE
            : y < 2 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE;
        level.setBlock(origin.offset(x,y,-10), wall.defaultBlockState(), 2);
      }
    }
  }

  // Source sounds from the world, once at each event, independent of client frame rate.
  void cue(ServerPlayer player, WorkshopBlockEntity forge, int tick) {
    if (operator != null && (!player.onGround() || player.position().distanceToSqr(operator) > .000001
        || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL))
      throw new IllegalStateException("Lost Survival position during the stroke");
    // One ordinary action-bar message when the jaws close. Let vanilla fade it.
    if (tick == 6 && "1".equals(System.getenv("GRAFTING_LABEL"))) {
      var process = forge.process();
      var roll = ArtifactModifiers.read(process.donor).get(process.choice - 8);
      var name = PickaxeTooltips.label(PickaxeTrait.byId(roll.id()));
      AnvilWork.message(player, name + " T" + roll.tierRank() + " [" + roll.scaling() + "]");
    }
    var sound = switch (tick) {
      case 6, 36 -> SoundEvents.LEVER_CLICK;
      case 9 -> SoundEvents.PISTON_EXTEND;
      case 20 -> SoundEvents.AMETHYST_BLOCK_CHIME;
      case 30 -> SoundEvents.ANVIL_LAND;
      case 39 -> SoundEvents.PISTON_CONTRACT;
      default -> null;
    };
    if (sound == null) return;
    var point = Vec3.atBottomCenterOf(forge.getBlockPos()).add(tick < 20 ? -1.94 : tick > 20 ? 1.94 : 0, 1.6, .65);
    player.level().playSeededSound(null, point.x, point.y, point.z, sound, SoundSource.BLOCKS,
        tick == 30 ? .09F : .32F, tick == 6 ? .85F : tick == 30 ? 1.59F : 1.16F, 1600L + tick);
  }
}
