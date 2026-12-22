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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** One setup position, including the Creative placement. During Survival only rotate the player's eyes. */
final class BellViewQa implements Consumer<ServerTickEvent.Pre> {
  private final ServerPlayer player;
  private final Direction front;
  private final BlockPos at;
  private final Vec3 stance, watch;
  private final ItemStack tip = StrengthViseTests.target();
  private final Consumer<PlayLevelSoundEvent> sound = this::hear;
  private final List<Integer> peals = new ArrayList<>();
  private WorkshopBlockEntity bell;
  private ItemStack committed;
  private int xp, ticks, turn, length;
  private Vec3 start;
  private volatile Vec3 focus;
  private volatile JsonObject sample;

  BellViewQa(ServerPlayer player, BlockPos at, Direction front) {
    this.player = player;
    this.at = at;
    this.front = front;
    // The near-front and oblique views both leave the full 9 x 5 placement area clear.
    stance = front == Direction.SOUTH ? local(6,0,-68) : local(40,0,-66);
    watch = local(8,34,0);
    if (!player.isCreative() || !player.level().isEmptyBlock(at)
        || !player.teleportTo(player.level(), stance.x, stance.y, stance.z, Set.of(),
            front.getOpposite().toYRot(), 0, true))
      throw new IllegalStateException("Expected clear Creative placement ground");
  }

  private Vec3 local(double x, double y, double z) {
    var right = front.getCounterClockWise();
    return Vec3.atBottomCenterOf(at).add((right.getStepX()*x - front.getStepX()*z)/16,
        y/16, (right.getStepZ()*x - front.getStepZ()*z)/16);
  }

  void command(String step) {
    switch (step) {
      case "floor" -> {
        // Hit the center front cell from either mark while staying inside the correct yaw quadrant.
        focus = local(6,0,-25.5);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, focus);
      }
      case "parts" -> {
        bell = (WorkshopBlockEntity) player.level().getBlockEntity(at);
        if (bell == null || !bell.formed() || bell.kind() != WorkshopKind.BELL || bell.front() != front)
          throw new IllegalStateException("The placed bell was missing or facing the wrong way");
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.getInventory().setItem(0, tip.copy());
        player.inventoryMenu.broadcastChanges();
        xp = AnvilExperience.available(player);
        look(watch, 14);
        NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.class, sound);
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Pre.class, this);
      }
      case "stump", "collect" -> look(local(-2,6.9,-16), 11);
      case "stone" -> look(local(41.5,29,-7.9), 14);
      case "confirm" -> look(local(41.5,29,-7.9), 5);
      default -> throw new IllegalArgumentException(step);
    }
  }

  private void look(Vec3 to, int frames) {
    start = player.getLookAngle();
    focus = to;
    length = frames;
    turn = 0;
  }

  private void rotate() {
    // Complete the watch turn at standing eye height even on a delayed Shift release.
    if (turn == length || focus == watch && turn == length - 1 && player.isShiftKeyDown()) return;
    var eye = player.getEyePosition();
    double u = ++turn / (double) length;
    var ray = start.lerp(focus.subtract(eye).normalize(), u*u*(3-2*u));
    player.lookAt(EntityAnchorArgument.Anchor.EYES, eye.add(ray));
  }

  private void hear(PlayLevelSoundEvent event) {
    if (event.getLevel() == player.level() && event.getSound() != null
        && event.getSound().value() == SoundEvents.BELL_BLOCK)
      peals.add(168 - bell.process().ticks);
  }

  private boolean annulled(ItemStack stack) {
    var rolls = ArtifactModifiers.read(stack);
    return stack.is(tip.getItem()) && rolls.size() == 1 && ArtifactModifiers.read(tip).contains(rolls.getFirst())
        && ComponentWork.recovered(tip).equals(ComponentWork.recovered(stack))
        && ComponentWork.state(stack).getIntOr("Actions", 0) == ComponentWork.state(tip).getIntOr("Actions", 0) + 1;
  }

  // Check the authoritative clock and inventory even between client updates.
  @Override public void accept(ServerTickEvent.Pre event) {
    var state = new JsonObject();
    var clock = event.getServer().tickRateManager();
    if (clock.isFrozen() || clock.tickrate() != 20 || !player.onGround()
        || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL
        || player.position().distanceToSqr(stance) > .000001 || AnvilExperience.available(player) != xp
        || !bell.formed() || bell.front() != front || player.level().getBlockEntity(at) != bell)
      state.addProperty("error", "Lost footing, Survival mode, placed bell, normal clock or XP");

    var p = bell.process();
    if (p.phase == WorkshopProcess.TREAT) {
      if (p.duration != 168 || p.ticks != 168 - ticks || p.choice != 16 || p.target.isEmpty())
        state.addProperty("error", "Unexpected ringing clock or selection at " + ticks);
      if (ticks++ == 0) {
        committed = p.target.copy();
        if (!player.isShiftKeyDown() || !annulled(committed))
          state.addProperty("error", "Expected one unlocked roll removed at crouch confirmation");
        look(watch, 13);
      }
    } else if (p.phase != WorkshopProcess.IDLE || p.ticks != 0 || p.duration != 0
        || ticks != 0 && (ticks != 168 || !peals.equals(List.of(61, 78, 95))))
      state.addProperty("error", "Incomplete ring or wrong strike ticks " + peals);

    int held = player.getInventory().countItem(tip.getItem());
    var expected = committed == null ? tip : committed;
    var drops = player.level().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(5),
        e -> e.getItem().is(tip.getItem()));
    if (held + p.target.getCount() != 1 || !p.donor.isEmpty() || !drops.isEmpty()
        || !ItemStack.matches(expected, held == 1 ? player.getMainHandItem() : p.target))
      state.addProperty("error", "Changed, missing or duplicated component");
    boolean collected = ticks == 168 && p.phase == WorkshopProcess.IDLE && held == 1;
    rotate();
    state.addProperty("ticks", ticks);
    state.addProperty("held", held);
    state.addProperty("turning", turn < length);
    state.addProperty("collected", collected);
    var heard = new JsonArray();
    for (int tick : peals) heard.add(tick);
    state.add("peals", heard);
    if (committed != null && !state.has("error"))
      state.addProperty("survivor", ArtifactModifiers.read(committed).getFirst().id());
    sample = state;
    if (collected || state.has("error")) {
      NeoForge.EVENT_BUS.unregister(sound);
      NeoForge.EVENT_BUS.unregister(this);
    }
  }

  void observe(Minecraft mc, JsonObject state) {
    var p = mc.player;
    state.add("bellProof", sample);
    state.addProperty("bellView", front.name());
    state.addProperty("bellFeet", p.onGround() && p.position().distanceToSqr(stance) < .000001);
    state.addProperty("bellMode", mc.gameMode.getPlayerMode().name());
    state.addProperty("bellHud", mc.options.getCameraType().isFirstPerson() && !mc.gui.hud.isHidden());
    state.addProperty("bellItem", BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).toString());
    state.addProperty("bellAimed", focus != null
        && p.getLookAngle().dot(focus.subtract(p.getEyePosition()).normalize()) > .99995);
    if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
      double distance = p.getEyePosition().distanceTo(hit.getLocation());
      state.addProperty("bellReach", distance);
      state.addProperty("bellLegal", distance <= Math.min(4.5, p.blockInteractionRange()));
      state.addProperty("bellFloor", hit.getBlockPos().equals(at.relative(front, 2).below())
          && hit.getDirection() == Direction.UP && p.getDirection() == front.getOpposite());
    }
  }
}
