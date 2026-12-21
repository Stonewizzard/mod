package com.example.examplemod.pair;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.VaultContent;
import com.example.examplemod.VaultGrateBlock;
import com.example.examplemod.VaultSmith;
import com.example.examplemod.VaultSmith.Phase;
import com.example.examplemod.VaultVentBlock;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.UserWhiteListEntry;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Only compiled by tools/vault_pair/prepare.gradle. Each dedicated process runs one stage. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.DEDICATED_SERVER)
public final class TrialServer {
  private static final int STAGE = Integer.getInteger("pair.stage", 0);
  private static final BlockPos FEET = new BlockPos(7, 101, 4);
  private static final AABB ROOM = new AABB(FEET).inflate(20);
  private static final Set<UUID> seals = new HashSet<>();
  private static boolean started, armed, ended, visitorHit, visitorChecked;
  private static int ticks, ownerAttacks, settled;
  private static VaultSmith smith;
  private static ServerPlayer owner, visitor;
  private static Phase last;

  private static void require(boolean test, String detail) {
    if (!test) throw new IllegalStateException("VAULT_PAIR_FAIL " + detail);
  }

  @SubscribeEvent
  public static void use(PlayerInteractEvent.RightClickBlock event) {
    if (armed && event.getHand() == MAIN_HAND && event.getPos().equals(FEET.below().south(10))
        && event.getItemStack().is(VaultContent.SEAL.get())) {
      seals.add(event.getEntity().getUUID());
      System.out.println("PAIR_SEAL " + event.getEntity().getPlainTextName() + " " + smith.phase());
    }
  }

  @SubscribeEvent
  public static void attack(AttackEntityEvent event) {
    if (!armed || event.getTarget() != smith || smith.phase() != Phase.EXPOSED) return;
    var p = event.getEntity();
    require(p.onGround() && p.getMainHandItem().is(Items.NETHERITE_SWORD)
        && p.position().distanceToSqr(smith.position().add(0, 0, 3)) < .25,
        "Expected a grounded sword strike from the center lane");
    if (event.getEntity() == visitor) visitorHit = true;
    if (event.getEntity() == owner) ownerAttacks++;
    System.out.println("PAIR_ATTACK " + event.getEntity().getPlainTextName() + " before=" + smith.getHealth());
  }

  private static void stand(ServerPlayer p, double x, double z) {
    var pos = Vec3.atBottomCenterOf(FEET).add(x, 0, z);
    // The full player teleport resets the connection's movement baseline before the acknowledgement.
    float yaw = z > 7 ? (float) Math.toDegrees(Math.atan2(x, 10 - z)) : 180;
    require(p.teleportTo(p.level(), pos.x, pos.y, pos.z, Set.of(), yaw, z > 7 ? 48 : 0, true),
        "Could not position " + p.getPlainTextName());
  }

  private static InetSocketAddress socket(ServerPlayer p) {
    var connection = p.connection.getConnection();
    require(connection.isConnected() && !connection.isMemoryConnection(), "Missing network connection");
    var peer = (InetSocketAddress) connection.getRemoteAddress();
    require(peer.getAddress().isLoopbackAddress(), "Expected loopback peer");
    return peer;
  }

  private static int lit(ServerLevel level) {
    int lit = 0;
    for (int z = 2; z <= 7; z++) for (int x = -1; x <= 1; x++) {
      var state = level.getBlockState(FEET.offset(x, -1, z));
      require(state.is(VaultContent.GRATE.get()), "Missing grate");
      if (state.getValue(VaultGrateBlock.LIT)) lit++;
    }
    return lit;
  }

  private static int count(ServerPlayer p) {
    return p.getInventory().countItem(VaultContent.IMPRINT.get());
  }

  private static void rewards(ServerLevel level, int expected) {
    require(count(owner) == expected && count(visitor) == 0, "Wrong reward inventory");
    require(level.getEntitiesOfClass(ItemEntity.class, ROOM,
        e -> e.getItem().is(VaultContent.IMPRINT.get())).isEmpty(), "Unexpected dropped imprint");
  }

  private static void begin(ServerLevel level) throws IOException {
    var a = socket(owner);
    var b = socket(visitor);
    require(!a.equals(b) && !owner.getUUID().equals(visitor.getUUID()), "Need two independent clients");
    var all = level.getEntitiesOfClass(VaultSmith.class, ROOM);
    require(all.size() == 1, "Expected one smith, found " + all.size());
    smith = all.getFirst();
    require(smith.blockPosition().equals(FEET), "Smith moved");
    require(smith.phase() == (STAGE == 3 ? Phase.DEFEATED : Phase.DORMANT), "Wrong saved phase");
    require(smith.getHealth() == (STAGE == 3 ? 1 : 40) && !smith.vented(), "Wrong saved health or vent");
    require(lit(level) == 0, "Warning did not clear");
    for (int dx : new int[] {-4, 4})
      require(!level.getBlockState(FEET.offset(dx, 0, 4)).getValue(VaultVentBlock.OPEN), "Vent stayed open");
    rewards(level, STAGE == 3 ? 1 : 0);
    for (var p : new ServerPlayer[] {owner, visitor}) {
      require(p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL, "Expected Survival");
      if (STAGE == 1) {
        p.getInventory().setItem(0, new ItemStack(VaultContent.SEAL.get()));
        p.getInventory().setItem(1, new ItemStack(Items.NETHERITE_SWORD));
        p.inventoryMenu.broadcastChanges();
      }
      require(p.getInventory().getItem(0).is(VaultContent.SEAL.get())
          && p.getInventory().getItem(1).is(Items.NETHERITE_SWORD), "Saved gear missing");
      stand(p, p == owner ? -.8 : .8, 8.75);
    }
    System.out.printf("PAIR_BEGIN stage=%d smith=%s owner=%s visitor=%s peers=%s,%s phase=%s hp=%.0f lit=0 rewards=%d,0%n",
        STAGE, smith.getUUID(), owner.getUUID(), visitor.getUUID(), a, b, smith.phase(), smith.getHealth(), count(owner));
    armed = true;
    Files.createFile(Path.of(System.getProperty("pair.ready")));
  }

  @SubscribeEvent
  public static void tick(ServerTickEvent.Post event) {
    if (STAGE == 0 || ended) return;
    var server = event.getServer();
    var level = server.overworld();
    var list = server.getPlayerList();
    if (!started) {
      require(server.isDedicatedServer() && server.getLocalIp().equals("127.0.0.1"), "Private dedicated server required");
      var allowed = list.getWhiteList();
      require(list.isUsingWhitelist(), "Expected an active allowlist");
      for (String name : new String[] {"VaultOwner", "VaultVisitor"}) {
        var profile = NameAndId.createOffline(name);
        if (STAGE == 1) allowed.add(new UserWhiteListEntry(profile));
        require(allowed.isWhiteListed(profile), "Missing test profile " + name);
      }
      require(allowed.getEntries().size() == 2, "Unexpected allowlist entry");
      started = true;
      if (STAGE == 1) {
        for (int z : new int[] {0, 1}) {
          level.setChunkForced(0, z, true);
          level.getChunk(0, z);
        }
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
            "place template examplemod:smith_vault 0 100 0");
      }
      System.out.println("PAIR_LISTENING " + STAGE);
    }
    var a = list.getPlayerByName("VaultOwner");
    var b = list.getPlayerByName("VaultVisitor");
    if (!armed) {
      if (a == null || b == null || !a.connection.hasClientLoaded() || !b.connection.hasClientLoaded()) return;
      if (++ticks < 40) return;
      owner = a;
      visitor = b;
      try {
        begin(level);
      } catch (IOException e) {
        throw new IllegalStateException("Unable to signal readiness", e);
      }
      return;
    }
    require(owner == a && visitor == b && list.getPlayerCount() == 2, "Client left the trial");
    require(smith.isAlive() && level.getEntitiesOfClass(VaultSmith.class, ROOM).size() == 1, "Smith lost or duplicated");
    require(++ticks < 1800, "Trial timed out in " + smith.phase());
    boolean both = seals.contains(a.getUUID()) && seals.contains(b.getUUID());
    var phase = smith.phase();
    if (STAGE == 1) {
      rewards(level, 0);
      if (phase != Phase.BRACE || smith.ticks() < 25) return;
      require(both && lit(level) == 18, "Expected two seal attempts and all six warning rows");
    } else if (STAGE == 2) {
      if (phase != last) {
        if (phase == Phase.BRACE) {
          stand(owner, -2.6, 3);
          stand(visitor, 2.6, 3);
        } else if (phase == Phase.EXPOSED) {
          stand(visitorChecked ? owner : visitor, 0, 3);
        }
        last = phase;
      }
      if (visitorHit && !visitorChecked) {
        require(smith.getHealth() == 40 && ownerAttacks == 0, "Bystander damaged the smith");
        System.out.println("PAIR_VISITOR_REJECTED hp=40");
        visitorChecked = true;
        stand(visitor, 2.6, 3);
        stand(owner, 0, 3);
      }
      if (phase != Phase.DEFEATED) {
        rewards(level, 0);
        return;
      }
      require(visitorChecked && ownerAttacks >= 5 && both, "Missing contender, owner or competing seal");
      rewards(level, 1);
      if (++settled < 20) return;
    } else {
      require(phase == Phase.DEFEATED && lit(level) == 0, "Spent trial restarted");
      rewards(level, 1);
      if (!both || ++settled < 50) return;
    }
    socket(a);
    socket(b);
    System.out.printf("PAIR_END stage=%d phase=%s hp=%.0f lit=%d seals=%d rewards=%d,%d drops=0%n",
        STAGE, phase, smith.getHealth(), lit(level), seals.size(), count(owner), count(visitor));
    ended = true;
    server.halt(false);
  }
}
