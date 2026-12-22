package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** QA only. After setup the only scripted player operation here is turning the view. */
final class WorkshopRoad implements Consumer<ServerTickEvent.Pre> {
  private static final String TAG = "examplemod:workshop_road";
  private static final List<String> NAMES = List.of("bath", "archive", "bell");
  private static final int[] STATIONS = {0, 1, 1, 2};
  private static final int[] DURATIONS = {50, 50, 50, 168};
  private final ServerPlayer player;
  private final WorkshopBlockEntity[] benches;
  private final Vec3 base;
  private final AABB aisle;
  private final ItemStack input;
  private final String id = UUID.randomUUID().toString();
  private final int hidden;
  private final Consumer<RightClickBlock> clicks = this::clicked;
  private final Consumer<PlayLevelSoundEvent> sounds = this::hear;
  private final JsonArray taps = new JsonArray();
  private final List<Integer> peals = new ArrayList<>();
  private int station, command, tick, ticks, cycles, elapsed, turn, length, confirmations;
  private boolean watch, finished;
  private String mark, removed = "", error = "";
  private ItemStack expected;
  private Vec3 previous, start;
  private volatile Vec3 focus;
  private volatile JsonObject proof;

  WorkshopRoad(ServerPlayer player) {
    this.player = player;
    var level = player.level();
    var at = player.blockPosition().north(3);
    base = Vec3.atBottomCenterOf(at);
    aisle = new AABB(base.add(-5,-1,-5), base.add(26,9,7));
    for (var cell : BlockPos.betweenClosed(at.offset(-5,-1,-5), at.offset(25,8,6)))
      level.setBlock(cell.immutable(), (cell.getY() < at.getY() ? Blocks.STONE_BRICKS : Blocks.AIR)
          .defaultBlockState(), 2);
    benches = new WorkshopBlockEntity[] {
        WorkshopPattern.build(level, at, Direction.SOUTH, WorkshopKind.BATH, 1),
        WorkshopPattern.build(level, at.east(10), Direction.SOUTH, WorkshopKind.UNVEILER, 1),
        WorkshopPattern.build(level, at.east(20), Direction.SOUTH, WorkshopKind.BELL, 0)
    };
    input = CreativeAncientParts.variants().stream().filter(s -> s.is(ReconstructionContent.BRIDGE.get()))
        .findFirst().orElseThrow();
    var data = input.get(DataComponents.CUSTOM_DATA).copyTag();
    data.putString(TAG, id);
    input.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    var rolls = ArtifactModifiers.read(input);
    hidden = java.util.stream.IntStream.range(0, rolls.size())
        .filter(i -> AncientModifiers.ancient(rolls.get(i))).findFirst().orElseThrow();
    expected = input;
    player.setGameMode(GameType.SURVIVAL);
    player.getInventory().clearContent();
    player.getInventory().setItem(0, input.copy());
    player.inventoryMenu.broadcastChanges();
    previous = base.add(0,0,3);
    if (!player.teleportTo(level, previous.x, previous.y, previous.z, Set.of(), 180, 0, true))
      throw new IllegalStateException("Could not set up the aisle");
  }

  // Wait for the client to acknowledge the initial placement and report grounded movement.
  private void begin() {
    if (command != 2 || !player.onGround() || player.position().distanceToSqr(previous) > .000001)
      throw new IllegalStateException("Expected a settled player at the start of the aisle");
    NeoForge.EVENT_BUS.addListener(RightClickBlock.class, clicks);
    NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.class, sounds);
    NeoForge.EVENT_BUS.addListener(ServerTickEvent.Pre.class, this);
  }

  BlockPos origin() { return benches[station].getBlockPos(); }

  private Vec3 point(double x, double y, double z) {
    return Vec3.atBottomCenterOf(origin()).add(x/16, y/16, -z/16);
  }

  BlockPos command(String action) {
    command++;
    mark = action;
    watch = false;
    if (NAMES.contains(mark)) station = NAMES.indexOf(mark);
    if (mark.equals("finish")) finished = true;
    var to = switch (mark) {
      case "begin" -> { begin(); yield null; }
      case "setup", "bath", "archive", "bell", "finish" -> null;
      case "north" -> player.getEyePosition().add(0,0,-8);
      case "target" -> station == 2 ? point(-2,6.9,-16) : point(0,13.5,-6);
      case "button" -> point(29.5,17.5,-1.75);
      case "lens" -> point(-18.5,17.4,-3.75);
      case "stamp" -> point(16,29,-3.75);
      case "stone" -> point(41.5,29,-7.9);
      default -> throw new IllegalArgumentException(mark);
    };
    if (to != null) look(to, mark.equals("north") ? 8 : 10);
    return to == null ? null : BlockPos.containing(to);
  }

  private void look(Vec3 to, int frames) {
    start = player.getLookAngle();
    focus = to;
    turn = 0;
    length = start.dot(to.subtract(player.getEyePosition()).normalize()) > .999999 ? 1 : frames;
  }

  // Interpolate unit vectors through the north yaw seam. Finish at standing eye height after release.
  private void rotate() {
    if (turn >= length) return;
    if (watch && turn == length - 1 && (player.isShiftKeyDown() || player.isCrouching())) return;
    var eye = player.getEyePosition();
    double t = ++turn / (double)length;
    var direction = start.lerp(focus.subtract(eye).normalize(), t*t*(3-2*t));
    player.lookAt(EntityAnchorArgument.Anchor.EYES, turn == length ? focus : eye.add(direction));
  }

  private void clicked(RightClickBlock event) {
    if (event.getEntity() != player || event.getHand() != InteractionHand.MAIN_HAND) return;
    var hit = event.getHitVec();
    var bench = benches[station];
    var port = WorkshopTests.aimedControl(bench, hit);
    double reach = player.getEyePosition().distanceTo(hit.getLocation());
    boolean sneak = player.isShiftKeyDown();
    var tap = new JsonObject();
    tap.addProperty("tick", tick);
    tap.addProperty("station", NAMES.get(station));
    tap.addProperty("mark", mark);
    tap.addProperty("port", port.name());
    tap.addProperty("choice", bench.process().choice);
    tap.addProperty("sneak", sneak);
    tap.addProperty("reach", reach);
    taps.add(tap);
    if (reach > Math.min(4.5, player.blockInteractionRange()) || turn < length || watch
        || bench.process().phase != WorkshopProcess.IDLE)
      error = "Click out of reach, during a turn or before idle";
    if (sneak && port == WorkshopPort.PULL) confirmations++;
  }

  private void hear(PlayLevelSoundEvent event) {
    if (event.getLevel() == player.level() && event.getSound() != null
        && event.getSound().value() == SoundEvents.BELL_BLOCK)
      peals.add(168 - benches[2].process().ticks);
  }

  // Derive the expected outcome from the previous stack. Do not reroll or invoke a treatment.
  private boolean committed(ItemStack part) {
    if (!part.is(input.getItem()) || !ComponentWork.recovered(part).equals(ComponentWork.recovered(input))
        || !id.equals(part.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(TAG, ""))
        || ComponentWork.state(part).getIntOr("Actions", 0) != cycles + 1 || ArtifactQuality.score(part) != 90)
      return false;
    var rolls = new ArrayList<>(ArtifactModifiers.read(expected));
    var actual = ArtifactModifiers.read(part);
    var offers = ComponentWork.offers(input);
    if (cycles == 0)
      return actual.equals(rolls) && offers.equals(ComponentWork.offers(part)) && ComponentWork.locked(part).isEmpty();
    if (!ComponentWork.offers(part).isEmpty()) return false;
    var selected = offers.get(1).withQuality(.9);
    if (cycles == 1) {
      rolls.set(hidden, selected);
      return actual.equals(rolls) && ComponentWork.locked(part).isEmpty();
    }
    if (!selected.id().equals(ComponentWork.locked(part)) || !actual.contains(selected)) return false;
    if (cycles == 2) return actual.equals(rolls);
    for (int i = 0; i < rolls.size(); i++) {
      var candidate = new ArrayList<>(rolls);
      var lost = candidate.remove(i);
      if (!lost.id().equals(selected.id()) && candidate.equals(actual)) {
        removed = lost.id();
        return true;
      }
    }
    return false;
  }

  private void sample(WorkshopProcess p) {
    if (p.phase == WorkshopProcess.IDLE && p.ticks == 0 && p.duration == 0) {
      if (elapsed == 0) return;
      if (elapsed != DURATIONS[cycles] || cycles == 3 && !peals.equals(List.of(61, 78, 95)))
        error = "Early finish or unexpected Bell strikes " + peals;
      cycles++;
      elapsed = 0;
      return;
    }
    int choice = switch (cycles) { case 0 -> 0; case 1 -> 1; case 2 -> 8 + hidden; default -> 16; };
    if (cycles >= DURATIONS.length || station != STATIONS[cycles] || p.phase != WorkshopProcess.TREAT
        || p.duration != DURATIONS[cycles] || elapsed >= p.duration || p.ticks != p.duration - elapsed
        || p.choice != choice || confirmations != cycles + 1) {
      error = "Wrong station, choice, confirmation or countdown at " + ticks;
      return;
    }
    if (elapsed == 0) {
      if (!committed(p.target)) error = "Unexpected bridge result at cycle " + cycles;
      expected = p.target.copy();
      watch = true;
      look(station == 2 ? point(8,34,0) : point(-6,25.5,6), station == 2 ? 13 : 6);
    }
    ticks++;
    elapsed++;
  }

  @Override public void accept(ServerTickEvent.Pre event) {
    var clock = event.getServer().tickRateManager();
    var pos = player.position();
    int xp = AnvilExperience.available(player);
    if (clock.isFrozen() || clock.tickrate() != 20 || xp != 25 || !player.onGround()
        || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL || player.getInventory().getSelectedSlot() != 0
        || pos.distanceToSqr(previous) > 1 || Math.abs(pos.y - base.y) > .001 || !aisle.contains(pos))
      error = "Invalid player state at " + pos + " from " + previous + " onGround=" + player.onGround()
          + " slot=" + player.getInventory().getSelectedSlot() + " mode=" + player.gameMode.getGameModeForPlayer()
          + " tps=" + clock.tickrate() + " frozen=" + clock.isFrozen() + " xp=" + xp;
    previous = pos;
    for (var bench : benches) {
      var p = bench.process();
      if (!bench.formed() || bench.front() != Direction.SOUTH || player.level().getBlockEntity(bench.getBlockPos()) != bench
          || !p.donor.isEmpty() || bench != benches[station] && (!p.target.isEmpty() || p.phase != WorkshopProcess.IDLE))
        error = "Damaged or unexpected active station";
    }
    var p = benches[station].process();
    sample(p);
    int held = player.getInventory().countItem(input.getItem());
    int seat = p.target.getCount();
    int drops = player.level().getEntitiesOfClass(ItemEntity.class, aisle, e -> e.getItem().is(input.getItem())).size();
    if (held + seat != 1 || drops != 0 || !ItemStack.matches(expected, seat == 1 ? p.target : player.getMainHandItem()))
      error = "Missing, duplicate or changed bridge";
    if (finished && (cycles != 4 || held != 1 || ticks != 318 || removed.isEmpty()))
      error = "Incomplete route";
    rotate();
    var state = new JsonObject();
    state.addProperty("error", error);
    state.addProperty("tick", ++tick);
    state.addProperty("station", NAMES.get(station));
    state.addProperty("mark", mark);
    state.addProperty("command", command);
    state.addProperty("watch", watch);
    state.addProperty("turning", turn < length);
    state.addProperty("held", held);
    state.addProperty("seat", seat);
    state.addProperty("drops", drops);
    state.addProperty("id", id);
    state.addProperty("xp", xp);
    state.addProperty("ticks", ticks);
    state.addProperty("cycles", cycles);
    state.addProperty("phase", p.phase);
    state.addProperty("remaining", p.ticks);
    state.addProperty("choice", p.choice);
    state.addProperty("removed", removed);
    state.addProperty("finished", finished);
    state.add("clicks", taps.deepCopy());
    var heard = new JsonArray();
    peals.forEach(heard::add);
    state.add("peals", heard);
    proof = state;
    if (finished || !error.isEmpty()) {
      NeoForge.EVENT_BUS.unregister(this);
      NeoForge.EVENT_BUS.unregister(clicks);
      NeoForge.EVENT_BUS.unregister(sounds);
    }
  }

  void observe(Minecraft mc, JsonObject state, ItemStack part) {
    var local = mc.player;
    var sample = proof;
    if (sample == null) return;
    state.add("roadProof", sample);
    state.addProperty("roadStation", sample.get("station").getAsString());
    state.addProperty("roadX", local.getX() - base.x);
    state.addProperty("roadZ", local.getZ() - base.z);
    state.addProperty("roadStill", local.getDeltaMovement().horizontalDistanceSqr() < .000001);
    state.addProperty("roadItem", BuiltInRegistries.ITEM.getKey(part.getItem()).toString());
    state.addProperty("roadSlot", local.getInventory().getSelectedSlot());
    state.addProperty("roadHud", mc.options.getCameraType().isFirstPerson() && !mc.gui.hud.isHidden());
    state.addProperty("roadSurvival", mc.gameMode.getPlayerMode() == GameType.SURVIVAL && local.onGround());
    var to = focus;
    var ray = sample.get("mark").getAsString().equals("north") ? new Vec3(0,0,-1)
        : to == null ? Vec3.ZERO : to.subtract(local.getEyePosition()).normalize();
    // Minecraft's sin/cos table does not guarantee an exactly unit-length look vector.
    double alignment = local.getLookAngle().normalize().dot(ray);
    state.addProperty("roadAlignment", alignment);
    state.addProperty("roadAimed", !sample.get("turning").getAsBoolean()
        && alignment > (sample.get("watch").getAsBoolean() ? .99995 : .99999));
    if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
      double distance = local.getEyePosition().distanceTo(hit.getLocation());
      state.addProperty("roadReach", distance);
      state.addProperty("roadLegal", distance <= Math.min(4.5, local.blockInteractionRange()));
    }
  }
}
