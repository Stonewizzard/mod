package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** One grounded operator per exhibit. After setup only the viewing direction may change. */
final class WashStanceQa implements Consumer<ServerTickEvent.Pre> {
  private static final Gson JSON = new Gson();
  private final ServerPlayer player;
  private final WorkshopBlockEntity bench;
  private final Vec3 feet;
  private final ItemStack input;
  private final int[] choices;
  private final int xp;
  private final int[][] clear;
  private ItemStack expected;
  private boolean watching, loaded;
  private volatile boolean collected;
  private volatile int ticks, completed;
  private volatile String error = "";

  WashStanceQa(ServerPlayer player, BlockPos at, boolean bath) {
    this.player = player;
    var level = player.level();
    level.removeBlock(at, false);
    for (var cell : BlockPos.betweenClosed(at.offset(-5,-1,-5), at.offset(5,5,5)))
      level.setBlock(cell.immutable(), (cell.getY() < at.getY() ? Blocks.STONE_BRICKS : Blocks.AIR)
          .defaultBlockState(), 2);
    bench = WorkshopPattern.build(level, at, Direction.SOUTH, bath ? WorkshopKind.BATH : WorkshopKind.UNVEILER, 1);
    input = bath ? StrengthViseTests.target() : CreativeAncientParts.variants().getFirst();
    expected = input;
    choices = bath ? new int[] {0} : new int[] {1, 8};
    clear = new int[choices.length][5];
    player.setGameMode(GameType.SURVIVAL);
    player.getInventory().clearContent();
    player.getInventory().setItem(0, input.copy());
    player.inventoryMenu.broadcastChanges();
    xp = AnvilExperience.available(player);
    feet = point(0, 0, -48);
    if (!player.teleportTo(level, feet.x, feet.y, feet.z, Set.of(), 180, 10, true))
      throw new IllegalStateException("Could not set up the Survival player");
  }

  private Vec3 point(double x, double y, double z) {
    return Vec3.atBottomCenterOf(bench.getBlockPos()).add(x/16, y/16, -z/16);
  }

  BlockPos aim(String mark) {
    if (!watching) {
      watching = true;
      NeoForge.EVENT_BUS.addListener(ServerTickEvent.Pre.class, this);
    }
    var look = switch (mark) {
      case "target", "collect" -> point(0, 13.5, -6);
      case "button" -> point(29.5, 17.5, -1.75);
      case "lens" -> point(-18.5, 17.4, -3.75);
      case "stamp" -> point(16, 29, -3.75);
      case "watch" -> point(-6, 25.5, 6);
      default -> throw new IllegalArgumentException(mark);
    };
    player.lookAt(EntityAnchorArgument.Anchor.EYES, look);
    return BlockPos.containing(look);
  }

  // Probe the tilted display plane, including its lower edge. Outline rays exclude the jet and HUD.
  private void sight(int index, double x, double y) {
    var hit = player.level().clip(new ClipContext(player.getEyePosition(),
        point(x, 17 + y*Math.cos(Math.PI/6), y*.5), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    if (hit.getType() == HitResult.Type.MISS) clear[completed][index]++;
  }

  @Override public void accept(ServerTickEvent.Pre event) {
    var clock = event.getServer().tickRateManager();
    if (!player.onGround() || player.position().distanceToSqr(feet) > .000001 || player.getAbilities().flying
        || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL || !bench.formed() || bench.isRemoved()
        || AnvilExperience.available(player) != xp || clock.isFrozen() || clock.tickrate() != 20)
      error = "Lost stance, Survival, XP, workshop or 20 TPS setting";
    var p = bench.process();
    int count = player.getInventory().countItem(input.getItem());
    if (p.target.isEmpty()) {
      if (count != 1 || !ItemStack.matches(player.getMainHandItem(), expected) || p.phase != 0)
        error = "Unexpected held item or count";
      if (loaded) {
        if (completed != choices.length || !player.level().getEntitiesOfClass(ItemEntity.class,
            new AABB(bench.getBlockPos()).inflate(4), e -> e.getItem().is(input.getItem())).isEmpty())
          error = "Premature pickup or an extra drop";
        collected = true;
      }
    } else {
      loaded = true;
      if (count != 0 || !player.getMainHandItem().isEmpty() || !p.target.is(input.getItem())
          || !ComponentWork.recovered(input).equals(ComponentWork.recovered(p.target)))
        error = "Original component lost or duplicated";
      int elapsed = ticks - 50*completed;
      if (p.phase == WorkshopProcess.TREAT) {
        if (completed >= choices.length || p.choice != choices[completed] || elapsed >= 50
            || p.ticks != 50-elapsed || p.duration != 50) {
          error = "Unexpected treatment at tick " + ticks;
        } else {
          if (elapsed == 0) expected = p.target.copy();
          sight(0,0,0);
          sight(1,-4,0);
          sight(2,4,0);
          sight(3,0,4);
          sight(4,0,-4);
          ticks++;
        }
      } else if (p.phase != 0 || p.ticks != 0 || elapsed != 0 && elapsed != 50) {
        error = "Early completion at tick " + ticks;
      } else if (elapsed == 50) completed++;
      if (!ItemStack.matches(expected, p.target)) error = "Component changed outside confirmation";
    }
    if (collected || !error.isEmpty()) NeoForge.EVENT_BUS.unregister(this);
  }

  void observe(Minecraft mc, JsonObject state, WorkshopBlockEntity be) {
    var hand = mc.player.getMainHandItem();
    var seat = be.process().target;
    var part = seat.isEmpty() ? hand : seat;
    state.addProperty("washStance", mc.player.onGround() && mc.player.position().distanceToSqr(feet) < .000001);
    state.addProperty("washTicks", ticks);
    state.addProperty("washCompleted", completed);
    state.addProperty("washCollected", collected);
    state.addProperty("washError", error);
    state.addProperty("washActions", ComponentWork.state(part).getIntOr("Actions", 0));
    state.addProperty("washHand", hand.getCount());
    state.addProperty("washSeat", seat.getCount());
    state.addProperty("washInventory", mc.player.getInventory().countItem(input.getItem()));
    state.add("washRolls", JSON.toJsonTree(ArtifactModifiers.read(part)));
    state.add("washClear", JSON.toJsonTree(clear));
    if (mc.hitResult != null) {
      double distance = mc.hitResult.getLocation().distanceTo(mc.player.getEyePosition());
      state.addProperty("washDistance", distance);
      state.addProperty("washLegal", distance <= Math.min(4.5, mc.player.blockInteractionRange()));
    }
  }
}
