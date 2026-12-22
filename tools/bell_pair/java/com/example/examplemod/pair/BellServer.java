package com.example.examplemod.pair;

import static com.example.examplemod.pair.BellTrip.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.example.examplemod.*;
import com.google.gson.Gson;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.UserWhiteListEntry;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Dedicated pair fixture. Only setup supplies items or XP. Late mode also moves B out and back. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.DEDICATED_SERVER)
public final class BellServer {
  // The two controls span multiple cells. Test the actual packet location in sixteenths facing South.
  private static final AABB STUMP = new AABB(-17, 0, -7, 17, 14, 27).inflate(.0001);
  private static final AABB WITNESS = new AABB(33, 0, -11, 57, 57, 10).inflate(.0001);
  private static ServerPlayer a, b, winner;
  private static WorkshopBlockEntity bell;
  private static ItemStack input, result;
  private static final Set<ServerPlayer> users = new HashSet<>();
  private static final Map<String, Long> raceTicks = new LinkedHashMap<>();
  private static final List<Integer> strikes = new ArrayList<>();
  private static String step = "";
  private static int ticks, settled, elapsed, busyAt;

  private static void require(boolean condition, String message) {
    if (!condition) throw new IllegalStateException("BELL_PAIR_FAIL " + step + ": " + message);
  }

  private static InetSocketAddress socket(ServerPlayer player) {
    var connection = player.connection.getConnection();
    require(connection.isConnected() && !connection.isMemoryConnection(), "Missing TCP connection");
    var peer = (InetSocketAddress) connection.getRemoteAddress();
    require(peer.getAddress().isLoopbackAddress(), "Expected loopback peer");
    return peer;
  }

  private static void cue(String next) throws IOException {
    step = next;
    users.clear();
    settled = 0;
    Files.writeString(flag(".tmp"), step);
    Files.move(flag(".tmp"), flag(""), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    System.out.println("PAIR_CUE " + step);
  }

  private static boolean bothSaw() {
    return Files.exists(flag("." + step + "." + A)) && Files.exists(flag("." + step + "." + B));
  }

  private static void build(ServerLevel level) {
    for (var pos : BlockPos.betweenClosed(BED.offset(-10, -1, -10), BED.offset(10, -1, 10)))
      level.setBlock(pos.immutable(), Blocks.STONE_BRICKS.defaultBlockState(), 2);
    if (LATE) {
      require(MISSED == 1 || MISSED == 2, "Invalid late-viewer trial");
      var floor = BlockPos.containing(away()).below();
      for (var pos : BlockPos.betweenClosed(floor.offset(-2, 0, -2), floor.offset(2, 0, 2)))
        level.setBlock(pos.immutable(), Blocks.STONE_BRICKS.defaultBlockState(), 2);
    }
    bell = WorkshopPattern.build(level, BED, Direction.SOUTH, WorkshopKind.BELL, 0);
  }

  private static void setup(ServerLevel level) {
    input = tip();
    require(ArtifactModifiers.read(input).size() == 2 && ComponentWork.locked(input).isEmpty(),
        "Expected two unlocked rolls");
    for (var player : new ServerPlayer[]{a, b}) {
      player.getInventory().clearContent();
      if (player == a) player.getInventory().setItem(0, input.copy());
      player.giveExperiencePoints(player == a ? 27 : 11);
      player.inventoryMenu.broadcastChanges();
      var feet = stand(player.getPlainTextName());
      player.setDeltaMovement(Vec3.ZERO);
      require(player.teleportTo(level, feet.x, feet.y, feet.z, Set.of(), Direction.NORTH.toYRot(), 0, true),
          "Could not set initial stance");
    }
  }

  private static boolean grounded(ServerPlayer player) {
    return player.onGround() && player.position().distanceToSqr(stand(player.getPlainTextName())) < .000001;
  }

  private static void moveViewer(ServerLevel level, boolean returning) {
    var feet = returning ? stand(B) : away();
    // Maintain the same viewing angle on the upper platform as at the Bell.
    var d = aim("WATCH").subtract((APPROACH ? stand(B) : feet).add(0, b.getEyeHeight(), 0));
    float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
    float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
    b.setDeltaMovement(Vec3.ZERO);
    require(b.teleportTo(level, feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true), "Viewer travel failed");
    System.out.printf("BELL_TRAVEL %s %d %d%n", returning ? "IN" : "OUT", 168 - bell.process().ticks,
        System.currentTimeMillis());
  }

  @SubscribeEvent
  public static void sent(ChunkWatchEvent.Sent e) {
    if (LATE && step.equals("WATCH") && e.getPlayer() == b && e.getPos().x() == 0 && e.getPos().z() == 0)
      System.out.printf("BELL_SENT %d %d%n", 168 - bell.process().ticks, System.currentTimeMillis());
  }

  private static boolean tracking(ServerPlayer player) {
    return player.getChunkTrackingView().contains(BED.getX() >> 4, BED.getZ() >> 4);
  }

  // Reconstruct the only allowed edit from the surviving original roll. Never run a second annulment.
  private static ItemStack expected(ItemStack actual) {
    var rolls = ArtifactModifiers.read(actual);
    require(rolls.size() == 1 && ArtifactModifiers.read(input).contains(rolls.getFirst()), "Wrong remaining roll");
    var stack = input.copy();
    var data = stack.get(DataComponents.CUSTOM_DATA).copyTag();
    data.put(ArtifactModifiers.KEY, ArtifactModifiers.writeRolls(data.getCompoundOrEmpty(ArtifactModifiers.KEY), rolls));
    var work = ComponentWork.state(input);
    work.putInt("Version", 1);
    work.putInt("Actions", 1);
    work.putString("LastAction", "One unlocked modifier annulled");
    data.put(ComponentWork.KEY, work);
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    stack.set(DataComponents.LORE, new ItemLore(PickaxeTooltips.piece(stack)));
    return stack;
  }

  @SubscribeEvent
  public static void drop(EntityJoinLevelEvent e) {
    if (input != null && e.getEntity() instanceof ItemEntity drop)
      require(!drop.getItem().is(input.getItem()), "Component appeared on the ground");
  }

  @SubscribeEvent
  public static void strike(PlayLevelSoundEvent e) {
    if (bell == null || e.getLevel() != bell.getLevel()
        || e.getSound() == null || e.getSound().value() != SoundEvents.BELL_BLOCK) return;
    int at = 168 - bell.process().ticks;
    int index = strikes.size();
    require(e instanceof PlayLevelSoundEvent.AtPosition hit && hit.getPosition().equals(Vec3.atCenterOf(BED.above(2)))
        && index < 3 && at == 61 + 17 * index && at == elapsed
        && e.getSource() == SoundSource.BLOCKS && e.getNewPitch() == .772F
        && e.getNewVolume() == (index == 0 ? .90F : index == 1 ? .57F : .32F),
        "Unexpected strike " + (index + 1) + " at " + at);
    // The vanilla 26.3 samples have volume 12. The sound engine clamps all three standard
    // attacks to unity. Only audition a different envelope in this private QA process.
    if (Boolean.getBoolean("pair.taper") && index > 0)
      e.setNewVolume(index == 1 ? .070F : .040F);
    if (LATE) {
      boolean near = index >= MISSED;
      var source = Vec3.atCenterOf(BED.above(2));
      var range = SoundEvents.BELL_BLOCK.getRange(e.getNewVolume());
      if (APPROACH) {
        require(b.onGround(), "Viewer left the platform");
        System.out.printf("BELL_DISTANCE %d %s %s%n", at, b.position().distanceTo(source), range);
      }
      boolean seen = Files.exists(flag(near ? ".back" : ".gone"));
      System.out.printf("BELL_RANGE %d %b %d %b %b %b %b%n", at, near, System.currentTimeMillis(),
          seen, tracking(b), grounded(b), b.position().closerThan(source, range));
      // Keep sending real strikes while recording the render deadline for the final audit.
      require(tracking(a) && a.position().closerThan(source, range) && tracking(b) == (APPROACH || near)
          && b.position().closerThan(source, range) == near
          && (near ? grounded(b) : seen && b.position().distanceToSqr(away()) < .000001),
          "Viewer missed physical tracking boundary at " + at);
    }
    strikes.add(at);
    System.out.printf("PAIR_STRIKE tick=%d volume=%s pitch=%s%n", at, e.getNewVolume(), e.getNewPitch());
  }

  private static void checkItem(WorkshopProcess p) {
    var exact = result == null ? input : result;
    var holder = step.equals("LOAD") && users.isEmpty() ? a : winner;
    require(p.donor.isEmpty() && p.hot.isEmpty() && p.cold.isEmpty()
        && (holder == null ? ItemStack.matches(p.target, exact) : p.target.isEmpty()), "Wrong stump inventory");
    for (var player : new ServerPlayer[]{a, b}) {
      boolean holding = holder == player;
      var hand = player.getMainHandItem();
      require(player.getInventory().countItem(input.getItem()) == (holding ? 1 : 0)
          && (holding ? ItemStack.matches(hand, exact) : hand.isEmpty()) && player.getOffhandItem().isEmpty(),
          "Wrong inventory for " + player.getPlainTextName());
    }
  }

  @SubscribeEvent
  public static void use(PlayerInteractEvent.RightClickBlock e) {
    if (input == null) return;
    var player = (ServerPlayer) e.getEntity();
    var p = bell.process();
    var hit = e.getHitVec().getLocation();
    boolean crouch = step.equals("REFUSE") || step.equals("CONFIRM");
    var control = crouch || step.equals("PREVIEW") ? WITNESS : STUMP;
    require(e.getHand() == MAIN_HAND && grounded(player) && player.isShiftKeyDown() == crouch
        && hit.distanceTo(player.getEyePosition()) <= player.blockInteractionRange() + .0001
        && control.contains(hit.subtract(Vec3.atBottomCenterOf(BED)).scale(16)),
        "Wrong hand, stance, reach or control " + player.getPlainTextName() + " " + hit);
    require(switch (step) {
      case "LOAD", "PREVIEW", "CONFIRM" -> player == a;
      case "REFUSE", "BUSY" -> player == b;
      case "RACE" -> player == a || player == b;
      default -> false;
    }, "Unexpected use by " + player.getPlainTextName());
    // This event precedes the block handler. The second racer must still use an empty hand
    // and see the first player's completed transfer, even if both packets landed in one tick.
    checkItem(p);
    require(users.add(player), "Duplicate use by " + player.getPlainTextName());
    if (step.equals("BUSY")) {
      require(p.phase == WorkshopProcess.TREAT && p.ticks > 0 && p.ticks < 168, "Missed ringing bell");
      busyAt = 168 - p.ticks;
    }
    if (step.equals("RACE")) {
      require(p.phase == WorkshopProcess.IDLE && p.ticks == 0, "Competed before settling");
      if (winner == null) winner = player;
      raceTicks.put(player.getPlainTextName(), player.level().getGameTime());
    }
    System.out.printf("BELL_USE %s %s%n", step, player.getPlainTextName());
  }

  // Queued packets have run, but the level has not advanced. Observe 168 on confirmation,
  // every positive count exactly once, then the idle frame at zero.
  private static void checkProcess(WorkshopProcess p) {
    if (step.equals("CONFIRM") && users.contains(a)) result = expected(p.target);
    checkItem(p);
    if (result != null && elapsed < 168) {
      require(p.phase == WorkshopProcess.TREAT && p.duration == 168 && p.choice == 16
          && p.ticks == 168 - elapsed, "Invalid countdown at " + elapsed + ", remaining " + p.ticks);
      elapsed++;
    } else {
      require(p.phase == WorkshopProcess.IDLE && p.ticks == 0 && p.duration == 0
          && p.choice == (p.target.isEmpty() ? 0 : 16), "Unexpected idle state");
      if (result != null) require(strikes.size() == 3 && busyAt > 0, "Missing strike or busy use");
    }
  }

  @SubscribeEvent
  public static void tick(ServerTickEvent.Pre event) throws IOException {
    if (STAGE == 0 || step.equals("STOP")) return;
    var server = event.getServer();
    var level = server.overworld();
    var list = server.getPlayerList();
    if (step.isEmpty()) {
      require(STAGE == 1 && server.isDedicatedServer() && server.getLocalIp().equals("127.0.0.1"),
          "Expected private single-boot server");
      var allowed = list.getWhiteList();
      require(list.isUsingWhitelist(), "Expected active allowlist");
      for (String name : new String[]{A, B}) {
        var profile = NameAndId.createOffline(name);
        allowed.add(new UserWhiteListEntry(profile));
        require(allowed.isWhiteListed(profile), "Missing test profile " + name);
      }
      require(allowed.getEntries().size() == 2, "Unexpected allowlist entry");
      level.setChunkForced(0, 0, true);
      level.getChunk(0, 0);
      build(level);
      step = "JOIN";
      System.out.println("PAIR_LISTENING " + STAGE);
    }
    if (step.equals("JOIN")) {
      a = list.getPlayerByName(A);
      b = list.getPlayerByName(B);
      if (a == null || b == null || !a.connection.hasClientLoaded() || !b.connection.hasClientLoaded()) return;
      if (++ticks < 40) return;
      require(!socket(a).equals(socket(b)) && !a.getUUID().equals(b.getUUID()), "Need independent clients");
      System.out.printf("PAIR_BEGIN stage=%d players=%s,%s peers=%s,%s%n", STAGE, a.getUUID(), b.getUUID(), socket(a), socket(b));
      setup(level);
      step = "GROUND";
      return;
    }
    var clock = server.tickRateManager();
    require(++ticks < 1800 && list.getPlayerCount() == 2 && list.getPlayerByName(A) == a
        && list.getPlayerByName(B) == b, "Timed out or player left");
    require(level.getBlockEntity(BED) == bell && bell.formed() && bell.front() == Direction.SOUTH
        && bell.kind() == WorkshopKind.BELL && !clock.isFrozen() && !clock.isSprinting() && clock.tickrate() == 20,
        "Lost formed Bell or normal clock");
    require(a.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && b.gameMode.getGameModeForPlayer() == GameType.SURVIVAL
        && AnvilExperience.available(a) == 27 && AnvilExperience.available(b) == 11, "Lost Survival or XP");
    if (step.equals("GROUND")) {
      // Teleport can retain the old on-ground bit for one tick before the client acknowledges
      // its new floor. Require continuous support before admitting either player's first action.
      if (!grounded(a) || !grounded(b)) {
        settled = 0;
        if (ticks % 100 == 0)
          System.out.printf("PAIR_STANCE %s %b %s %b%n", a.position(), a.onGround(), b.position(), b.onGround());
        return;
      }
      if (++settled < 16) return;
      if (LATE) level.setChunkForced(0, 0, false); // A alone keeps the live Bell ticking.
      cue("LOAD");
    }
    boolean traveling = LATE && step.equals("WATCH") && elapsed < NEXT;
    require(grounded(a) && (traveling
        ? b.position().distanceToSqr(elapsed <= RETURN_AT ? away() : stand(B)) < .000001
        : grounded(b)), "Lost stance " + a.position() + " " + a.onGround()
        + " / " + b.position() + " " + b.onGround());
    var p = bell.process();
    checkProcess(p);
    switch (step) {
      case "LOAD" -> { if (users.contains(a)) cue("PREVIEW"); }
      case "PREVIEW" -> { if (users.contains(a)) cue("REFUSE"); }
      case "REFUSE" -> { if (users.contains(b) && ++settled >= 20) cue("CONFIRM"); }
      case "CONFIRM" -> { if (users.contains(a)) cue("BUSY"); }
      case "BUSY" -> {
        if (users.contains(b)) {
          if (LATE) {
            require(elapsed < 61, "Too late to leave before strike one");
            moveViewer(level, false);
          }
          cue("WATCH");
        }
      }
      case "WATCH" -> {
        // ServerTickEvent.Pre immediately after the missed strike, before this tick advances.
        if (LATE && 168 - p.ticks == RETURN_AT) {
          require(strikes.size() == MISSED && tracking(b) == APPROACH && Files.exists(flag(".gone")),
              "Wrong Bell tracking state before return");
          moveViewer(level, true);
        }
        if (p.ticks == 0 && bothSaw()) cue("RACE");
      }
      case "RACE" -> {
        if (users.size() < 2) return;
        Files.createFile(flag(".winner." + winner.getPlainTextName()));
        cue("DONE");
      }
      case "DONE" -> {
        if (!bothSaw() || ++settled < 20) return;
        int held = a.getInventory().countItem(input.getItem()) + b.getInventory().countItem(input.getItem());
        var drops = level.getEntitiesOfClass(ItemEntity.class, AREA, item -> item.getItem().is(input.getItem()));
        require(held == 1 && drops.isEmpty() && p.target.isEmpty(), "Invalid final inventory");
        System.out.println("BELL_RESULT " + new Gson().toJson(Map.of(
            "winner", winner.getPlainTextName(), "ticks", elapsed, "strikes", strikes,
            "xp", List.of(AnvilExperience.available(a), AnvilExperience.available(b)),
            "mark", marker(), "held", held, "drops", drops.size(),
            "survivor", ArtifactModifiers.read(result).getFirst().id(), "busyAt", busyAt, "raceTicks", raceTicks)));
        System.out.println("PAIR_END stage=" + STAGE + " bell");
        step = "STOP";
        server.halt(false);
      }
    }
  }
}
