package com.example.examplemod.pair;

import static com.example.examplemod.pair.Trip.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.example.examplemod.*;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.UserWhiteListEntry;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Dedicated test process only. No direct calls to machine use, attack or pickup handlers. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.DEDICATED_SERVER)
public final class SpindleServer {
  private static ServerPlayer a, b, winner;
  private static SpindleCocoon shell;
  private static ItemEntity drop;
  private static UUID vetoed;
  private static final Set<UUID> users = new HashSet<>();
  private static String step = "";
  private static int ticks, settled, hits, spawned, remaining = 120;

  private static void require(boolean condition, String message) {
    if (!condition) throw new IllegalStateException("SPINDLE_PAIR_FAIL " + step + ": " + message);
  }

  private static InetSocketAddress socket(ServerPlayer p) {
    var connection = p.connection.getConnection();
    require(connection.isConnected() && !connection.isMemoryConnection(), "Missing TCP connection");
    var peer = (InetSocketAddress) connection.getRemoteAddress();
    require(peer.getAddress().isLoopbackAddress(), "Expected loopback peer");
    return peer;
  }

  private static void move(ServerPlayer p, Vec3 pos) {
    p.setDeltaMovement(Vec3.ZERO);
    var delta = aim(step).subtract(pos.add(0,p.getEyeHeight(),0));
    float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
    float pitch = (float) Math.toDegrees(Math.atan2(-delta.y, delta.horizontalDistance()));
    require(p.teleportTo(p.level(), pos.x, pos.y, pos.z, Set.of(), yaw, pitch, true), "Teleport failed");
  }

  private static void cue(String next, boolean position) throws IOException {
    step = next;
    users.clear();
    settled = 0;
    if (position) {
      move(a, stand(step, A));
      move(b, stand(step, B));
    }
    Files.writeString(flag(".tmp"), REPEAT ? step + ":" + round : step);
    Files.move(flag(".tmp"), flag(""), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    System.out.println("PAIR_CUE " + step);
  }

  private static boolean bothSaw() {
    return Files.exists(flag("." + step + "." + A)) && Files.exists(flag("." + step + "." + B));
  }

  @SubscribeEvent
  public static void use(PlayerInteractEvent.RightClickBlock e) {
    if (e.getHand() != MAIN_HAND || step.isEmpty()) return;
    var pos = e.getPos();
    if (step.equals("LINK") && pos.equals(BANK) || step.equals("LOAD") && pos.equals(BED)
        || step.equals("LOOSE") && pos.equals(LAMP) || step.equals("MEND") && pos.equals(BUTTON)
        || step.equals("ATTACK") && pos.equals(BED) && e.getItemStack().isEmpty()) {
      require(users.add(e.getEntity().getUUID()), "Duplicate client action");
      System.out.printf("PAIR_USE %s %s%n", step, e.getEntity().getPlainTextName());
    }
  }

  @SubscribeEvent
  public static void attack(AttackEntityEvent e) {
    if (STAGE == 0 || !(e.getTarget() instanceof SpindleCocoon)) return;
    if (VETO) require((hits == 0 && step.equals("VETO") && e.getEntity() == a)
        || (hits == 1 && step.equals("ATTACK") && e.getEntity() == b), "Wrong retry order");
    require((step.equals("ATTACK") || step.equals("VETO")) && e.getTarget() == shell && e.getEntity().getMainHandItem().isEmpty(),
        "Wrong shell or weapon");
    hits++;
    System.out.println("PAIR_HIT " + e.getEntity().getPlainTextName());
  }

  @SubscribeEvent
  public static void spawn(EntityJoinLevelEvent e) {
    if (STAGE == 0) return;
    if (e.getEntity() instanceof SpindleCocoon)
      require((STAGE > 1 || REPEAT) && ++spawned == round, "Extra or early cocoon");
    if (e.getEntity() instanceof ItemEntity item && item.getItem().is(ExampleMod.ARCHAEOLOGY_DRILL.get())) {
      require(hits > 0 && drop == null && ItemStack.matches(item.getItem(), drill(7)), "Extra or altered drop");
      if (VETO && hits == 1) {
        require(vetoed == null && step.equals("VETO"), "Repeated veto");
        vetoed = item.getUUID();
        e.setCanceled(true);
        System.out.println("PAIR_VETO " + vetoed);
        return;
      }
      drop = item;
      System.out.println("PAIR_DROP " + item.getUUID());
    }
  }

  @SubscribeEvent
  public static void pickup(ItemEntityPickupEvent.Post e) {
    if (STAGE == 0 || !e.getOriginalStack().is(ExampleMod.ARCHAEOLOGY_DRILL.get())) return;
    require(step.equals("COLLECT") && e.getItemEntity() == drop && winner == null
        && ItemStack.matches(e.getOriginalStack(), drill(7)) && e.getCurrentStack().isEmpty(), "Invalid pickup");
    winner = (ServerPlayer) e.getPlayer();
    System.out.printf("PAIR_PICKUP %s %s%n", winner.getPlainTextName(), drop.getUUID());
  }

  private static void build(ServerLevel level) {
    for (var pos : BlockPos.betweenClosed(0,99,0,15,99,15))
      level.setBlock(pos.immutable(), Blocks.STONE.defaultBlockState(), 2);
    WorkshopPattern.build(level, TREE, Direction.SOUTH, WorkshopKind.ARRAY, 2);
    WorkshopPattern.build(level, BED, Direction.SOUTH, WorkshopKind.ARRAY, 11);
    level.setBlockAndUpdate(BANK, AncientAnvilContent.ANVIL.get().defaultBlockState()
        .setValue(AncientAnvilBlock.FACING, Direction.NORTH));
    AncientAnvilBlockEntity.refresh(level, BANK, level.getBlockState(BANK));
    for (var p : new ServerPlayer[]{a,b}) {
      p.getInventory().clearContent();
      p.getInventory().setItem(0, new ItemStack(RunicContent.ROD.get()));
      if (p == a) for (int i = 1; i <= RELEASES; i++) p.getInventory().setItem(i, drill(23, i));
      p.giveExperiencePoints(p == a ? 27 : 11);
      p.inventoryMenu.broadcastChanges();
    }
  }

  @SubscribeEvent
  public static void tick(ServerTickEvent.Post event) throws IOException {
    if (STAGE == 0 || step.equals("DONE")) return;
    var server = event.getServer();
    var level = server.overworld();
    var list = server.getPlayerList();
    if (step.isEmpty()) {
      require(server.isDedicatedServer() && server.getLocalIp().equals("127.0.0.1"), "Private server required");
      var allowed = list.getWhiteList();
      require(list.isUsingWhitelist(), "Expected active allowlist");
      for (String name : new String[]{A,B}) {
        var profile = NameAndId.createOffline(name);
        if (STAGE == 1) allowed.add(new UserWhiteListEntry(profile));
        require(allowed.isWhiteListed(profile), "Missing test profile " + name);
      }
      require(allowed.getEntries().size() == 2, "Unexpected allowlist entry");
      if (STAGE == 1) level.setChunkForced(0, 0, true);
      level.getChunk(0, 0);
      step = "JOIN";
      System.out.println("PAIR_LISTENING " + STAGE);
    }
    if (step.equals("JOIN")) {
      a = list.getPlayerByName(A);
      b = list.getPlayerByName(B);
      if (a == null || b == null || !a.connection.hasClientLoaded() || !b.connection.hasClientLoaded()) return;
      if (++ticks < 40) return;
      require(!socket(a).equals(socket(b)) && !a.getUUID().equals(b.getUUID()), "Need independent clients");
      require(a.gameMode.getGameModeForPlayer() == GameType.SURVIVAL
          && b.gameMode.getGameModeForPlayer() == GameType.SURVIVAL, "Expected Survival");
      System.out.printf("PAIR_BEGIN stage=%d players=%s,%s peers=%s,%s%n", STAGE, a.getUUID(), b.getUUID(), socket(a), socket(b));
      if (STAGE == 1) {
        build(level);
        cue("LINK", true);
        return;
      }
      step = STAGE == 2 ? "RELOAD" : "RESTORE";
    }
    require(++ticks < 1800 && list.getPlayerCount() == 2 && list.getPlayerByName(A) == a
        && list.getPlayerByName(B) == b, "Timed out or player left");
    var bed = (WorkshopBlockEntity) level.getBlockEntity(BED);
    var p = bed.process();
    var bank = ((AncientAnvilBlockEntity) level.getBlockEntity(BANK)).storedExperience();
    var link = RunicLink.read(a.getInventory().getItem(0));
    var other = RunicLink.read(b.getInventory().getItem(0));
    var shells = level.getEntitiesOfClass(SpindleCocoon.class, AREA);
    var drops = level.getEntitiesOfClass(ItemEntity.class, AREA, e -> e.getItem().is(ExampleMod.ARCHAEOLOGY_DRILL.get()));
    int held = a.getInventory().countItem(ExampleMod.ARCHAEOLOGY_DRILL.get())
        + b.getInventory().countItem(ExampleMod.ARCHAEOLOGY_DRILL.get());
    require(AnvilExperience.available(a) == 27 && AnvilExperience.available(b) == 11, "Player XP changed");
    require(held + p.target.getCount() + drops.size() == RELEASES && shells.size() <= 1, "Missing or duplicated drill or shell");
    if (step.equals("LINK")) {
      if (users.size() < 2) return;
      require(bank == 0 && link.canCredit(a, 7) && other.canCredit(b, 7), "Missing live empty bank");
      cue(OBSERVE_LOAD ? "EQUIP" : "LOAD", true);
      return;
    }
    require(link.pos().equals(BANK) && link.equals(other), "Wrong bank link");
    if (step.equals("EQUIP")) {
      require(p.target.isEmpty() && p.ticks == 0 && !p.cocoon && shells.isEmpty() && drops.isEmpty(),
          "Occupied before placement");
      if (!bothSaw()) return;
      require(ItemStack.matches(a.getMainHandItem(), drill(23)), "Expected the marked drill in A's hand");
      cue("LOAD", false);
      return;
    }
    if (step.equals("LOAD")) {
      if (users.isEmpty()) return;
      require(ItemStack.matches(p.target, drill(23)), "Wrong drill placed");
      if (OBSERVE_LOAD) {
        require(users.contains(a.getUUID()) && a.getMainHandItem().isEmpty() && p.ticks == 0 && !p.cocoon
            && shells.isEmpty() && drops.isEmpty() && bank == 3 * (round - 1), "Unexpected handoff");
        if (settled == 0) System.out.printf("PAIR_SEATED round=%d ms=%d%n", round, System.currentTimeMillis());
        if (++settled < 12 || !bothSaw()) return;
      }
      server.tickRateManager().setFrozen(true);
      require(level.addFreshEntity(new ExperienceOrb(level, TREE.getX()+.5, TREE.getY()+1.2, TREE.getZ()+.5, 7)),
          "Missing loose orb");
      cue("LOOSE", true);
      return;
    }
    if (step.equals("LOOSE")) {
      if (users.size() < 2) return;
      require(bank == 7 + 3 * (round - 1) && level.getEntitiesOfClass(ExperienceOrb.class, AREA).isEmpty()
          && ((WorkshopBlockEntity)level.getBlockEntity(TREE)).process().ticks == 24, "Loose XP not banked once");
      System.out.println("PAIR_BANKED 7");
      cue("MEND", true);
      return;
    }
    if (step.equals("MEND")) {
      if (users.size() < 2) return;
      require(p.ticks == SpindlePose.DURATION && bank == 3 * round, "Expected a single paid repair");
      server.tickRateManager().setFrozen(false);
      if (REPEAT) {
        // RESUME checks the full duration on this very tick, then every tick through zero.
        remaining = SpindlePose.DURATION + 1;
        step = "RESUME";
      } else step = "WIND";
    }
    require(bank == 3 * round && link.canDebit(a, 2) && other.canDebit(b, 2), "Wrong bank balance or stale identity");
    if (drop == null) require(ItemStack.matches(p.target, drill(7)), "Wrong repaired stack");
    if (p.ticks > 0) require(p.phase == 2 && p.duration == SpindlePose.DURATION
        && !p.cocoon && shells.isEmpty(), "Early release or invalid clock");
    switch (step) {
      case "WIND" -> {
        if (p.ticks > 120) return;
        require(p.ticks == 120, "Missed interruption");
        level.removeBlock(BED.east(2), false);
        step = "BROKEN";
      }
      case "BROKEN" -> {
        require(p.ticks == 120 && !bed.formed(), "Broken frame kept running");
        if (++settled < 10) return;
        step = "DONE";
      }
      case "RELOAD" -> {
        require(p.ticks == 120 && !bed.formed() && level.isEmptyBlock(BED.east(2)), "Paused repair lost");
        cue("PAUSED", false);
      }
      case "PAUSED" -> {
        require(p.ticks == 120 && !bed.formed(), "Paused repair advanced");
        if (!bothSaw()) return;
        level.setBlockAndUpdate(BED.east(2), RuneglassContent.get("clear").defaultBlockState());
        step = "RESUME";
      }
      case "RESUME", "RESTORE" -> {
        if (step.equals("RESUME")) require(p.ticks == --remaining, "Restarted or skipped repair");
        if (p.ticks > 0) return;
        require(bed.formed() && p.cocoon && spawned == round && shells.size() == 1, "Expected one sealed tool");
        shell = shells.getFirst();
        System.out.printf("PAIR_SHELL %s id=%d%n", shell.getUUID(), shell.getId());
        cue("SEALED", true);
      }
      case "SEALED" -> {
        require(p.cocoon && shells.size() == 1 && shell == shells.getFirst(), "Shell changed");
        if (!bothSaw()) return;
        if (STAGE == 2) step = "DONE";
        else cue(VETO ? "VETO" : "ATTACK", false);
      }
      case "VETO", "RESTORED" -> {
        require(bed.formed() && p.cocoon && p.ticks == 0 && shells.size() == 1 && shells.getFirst() == shell
            && drop == null && drops.isEmpty() && held == 0, "Lost seal or leaked drill during veto");
        if (vetoed == null) return;
        if (step.equals("VETO")) {
          // Fence both bed updates on each player's own connection before allowing a retry.
          for (var player : new ServerPlayer[]{a, b}) player.sendSystemMessage(Component.literal(marker(round)));
          cue("RESTORED", false);
        } else if (bothSaw()) cue("ATTACK", false);
      }
      case "ATTACK" -> {
        // The normal race has two ordered uses. Only B retries after a veto.
        if (VETO ? !users.contains(b.getUUID()) : users.size() < 2) return;
        require(hits > 0 && !p.cocoon && shells.isEmpty() && p.target.isEmpty()
            && drops.size() == 1 && drops.getFirst() == drop && held == RELEASES - 1, "Expected a single released drill");
        if (++settled < 15) return;
        step = "COLLECT";
        for (var player : new ServerPlayer[]{a,b}) {
          move(player, Vec3.atBottomCenterOf(BED).add(player == a ? -.48 : .48, 0, 1.1));
        }
      }
      case "COLLECT", "PICKED" -> {
        if (winner == null) return;
        require(held == RELEASES && drops.isEmpty() && shells.isEmpty() && !p.cocoon && p.target.isEmpty()
            && winner.getInventory().findSlotMatchingItem(drill(7)) >= 0, "Wrong result after pickup");
        if (step.equals("COLLECT")) {
          Files.createFile(flag(".winner." + winner.getPlainTextName()));
          cue("PICKED", false);
        } else if (bothSaw() && ++settled >= 20) step = "DONE";
      }
    }
    if (!step.equals("DONE")) return;
    var actual = winner == null ? p.target : winner.getInventory().getItem(winner.getInventory().findSlotMatchingItem(drill(7)));
    require(ItemStack.matches(actual, drill(7)), "Marked drill lost");
    System.out.printf("PAIR_EXACT mark=%s wear=%d xp=%d,%d%n", marker(round), actual.getDamageValue(),
        AnvilExperience.available(a), AnvilExperience.available(b));
    if (REPEAT) {
      for (int i = 1; i <= round; i++)
        require((a.getInventory().findSlotMatchingItem(drill(7, i)) >= 0)
            ^ (b.getInventory().findSlotMatchingItem(drill(7, i)) >= 0), "Lost or shared repaired drill " + i);
      if (round < RELEASES) {
        round++;
        shell = null;
        drop = null;
        winner = null;
        hits = 0;
        cue(OBSERVE_LOAD ? "EQUIP" : "LOAD", true);
        return;
      }
    }
    System.out.printf("PAIR_END stage=%d link=%s bank=%d ticks=%d shells=%d held=%d drops=%d%n",
        STAGE, link.identity(), bank, p.ticks, shells.size(), held, drops.size());
    server.halt(false);
  }
}
