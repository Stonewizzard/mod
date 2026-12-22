package com.example.examplemod.client;

import com.example.examplemod.SpindlePose;
import com.google.gson.JsonObject;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Disposable client QA. From the lantern onwards, only look direction and the initial orb are scripted. */
final class BankWalkQa implements Consumer<ServerTickEvent.Pre> {
  private final ServerPlayer player;
  private final Vec3 tree, bed, start;
  private Vec3 previous, facing, focus;
  private int turns, frame, pulse, repair, tick;
  private boolean released, finished;
  private volatile JsonObject proof;

  BankWalkQa(ServerPlayer player, BlockPos tree, BlockPos bed) {
    this.player = player;
    this.tree = Vec3.atBottomCenterOf(tree);
    this.bed = Vec3.atBottomCenterOf(bed);
    start = previous = player.position();
    NeoForge.EVENT_BUS.addListener(ServerTickEvent.Pre.class, this);
  }

  void command(String mark) {
    switch (mark) {
      case "walk-orb" -> {
        var level = player.level();
        var orb = new ExperienceOrb(level, tree.x, tree.y + 1.3, tree.z, 7);
        orb.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(orb);
      }
      case "walk-bed" -> look(bed.add(0, 15 / 16.0, 0), 11);
      case "walk-button" -> look(bed.add(2, 23.5 / 16, 7.5 / 16), 12);
      case "walk-result" -> look(bed.add(0, 30 / 16.0, 0), 9);
      case "walk-finish" -> finished = true;
      case "walk-shell" -> look(bed.add(0, 18.75 / 16, 0), 8);
      default -> throw new IllegalArgumentException(mark);
    }
  }

  private void look(Vec3 point, int ticks) {
    facing = player.getLookAngle();
    focus = point;
    turns = ticks;
    frame = 0;
  }

  private void turn() {
    if (frame >= turns) return;
    var eye = player.getEyePosition();
    double t = ++frame / (double) turns;
    var direction = facing.lerp(focus.subtract(eye).normalize(), t*t*(3-2*t));
    player.lookAt(EntityAnchorArgument.Anchor.EYES, eye.add(direction));
  }

  // Sample every server tick, including the ones between the driver's client observations.
  @Override public void accept(ServerTickEvent.Pre event) {
    var state = new JsonObject();
    BankTripVisualQa.read(player, state);
    var clock = event.getServer().tickRateManager();
    var pos = player.position();
    if (!player.onGround() || player.isShiftKeyDown() || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL
        || clock.isFrozen() || clock.tickrate() != 20 || !state.has("tripReady") || !state.get("tripReady").getAsBoolean())
      state.addProperty("error", "Lost ground, Survival, normal clock or formed workshops");
    else {
      int remaining = state.get("tripPulse").getAsInt();
      if (remaining > 0 && remaining == 24 - pulse) pulse++;
      else if (remaining != 0 || pulse != 0 && pulse != 24) state.addProperty("error", "Broken Willow pulse");
      int phase = state.get("tripPhase").getAsInt();
      int ticks = state.get("tripTicks").getAsInt();
      if (phase == 2 && ticks > 0 && ticks == SpindlePose.DURATION - repair) {
        // Frame the low pickup above the payment text, then follow the lift.
        if (++repair == 1) look(bed.add(0, 26 / 16.0, 0), 5);
        if (repair == 12) look(bed.add(0, 30 / 16.0, 0), 11);
      } else if (phase != 0 || ticks != 0 || repair != 0 && repair != SpindlePose.DURATION)
        state.addProperty("error", "Broken Spindle repair");
      if (state.get("tripXP").getAsInt() != 27 || !state.get("tripLinked").getAsBoolean()
          || state.get("tripBank").getAsInt() != (repair > 0 ? 3 : pulse > 0 ? 7 : 0))
        state.addProperty("error", "Player XP, link or bank changed unexpectedly");
      int held = state.get("tripInventory").getAsInt();
      int target = state.get("tripTarget").getAsInt();
      int drops = state.get("tripDrops").getAsInt();
      if (held + target + drops != 1 || !state.get("exact").getAsBoolean()
          || state.get("wear").getAsInt() != (repair > 0 ? 7 : 23))
        state.addProperty("error", "Changed, missing or duplicate marked drill");
      boolean sealed = repair == SpindlePose.DURATION && phase == 0 && target == 1;
      if (state.get("tripSealed").getAsBoolean() != sealed || state.get("tripShells").getAsInt() != (sealed ? 1 : 0))
        state.addProperty("error", "Early, missing or duplicate cocoon");
      released |= drops == 1;
      if (pos.distanceToSqr(previous) > 1 || Math.abs(pos.y - start.y) > .001
          || !released && Math.abs(pos.z - start.z) > .01)
        state.addProperty("error", "Unexpected movement on the aisle");
      state.addProperty("collected", released && held == 1);
      turn();
    }
    state.addProperty("tick", ++tick);
    state.addProperty("willowTicks", pulse);
    state.addProperty("repairTicks", repair);
    state.addProperty("east", pos.x - start.x);
    state.addProperty("north", start.z - pos.z);
    state.addProperty("turning", frame < turns);
    previous = pos;
    proof = state;
    if (state.has("error") || finished) NeoForge.EVENT_BUS.unregister(this);
  }

  void observe(Minecraft mc, JsonObject state) {
    var p = mc.player;
    state.add("walkProof", proof);
    state.addProperty("walkX", p.getX() - bed.x);
    state.addProperty("walkZ", p.getZ() - bed.z);
    var watch = bed.add(0, 30 / 16.0, 0).subtract(p.getEyePosition()).normalize();
    state.addProperty("walkWatching", p.getLookAngle().dot(watch) > .9999);
    state.addProperty("walkStill", p.getDeltaMovement().horizontalDistanceSqr() < .000001);
    state.addProperty("walkHud", mc.options.getCameraType().isFirstPerson() && !mc.gui.hud.isHidden());
    state.addProperty("walkSurvival", mc.gameMode.getPlayerMode() == GameType.SURVIVAL && p.onGround());
    state.addProperty("walkRate", mc.level.tickRateManager().tickrate());
    if (state.has("tripAim")) {
      double distance = p.getEyePosition().distanceTo(mc.hitResult.getLocation());
      state.addProperty("walkReach", distance);
      state.addProperty("walkInReach", mc.hitResult instanceof EntityHitResult hit
          ? distance <= 3 && p.isWithinAttackRange(p.getMainHandItem(), hit.getEntity().getBoundingBox(), 0)
          : distance <= Math.min(4.5, p.blockInteractionRange()));
    }
  }
}
