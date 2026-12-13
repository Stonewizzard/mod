package com.example.examplemod;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The link travels with the spool. Footsteps are private, ephemeral and never serialized. */
public final class ThreadSpoolItem extends Item implements RunicLink.Portable {
  private static final int DURATION = 20 * 20;
  private static final DustParticleOptions THREAD = new DustParticleOptions(0x57ffdb, .85F);
  private static final DustParticleOptions KNOT = new DustParticleOptions(0xffbd57, 1.1F);
  private static final Map<ServerPlayer, Session> SESSIONS = new WeakHashMap<>();

  private static final class Session {
    final ResourceKey<Level> dimension;
    final ItemStack spool;
    final ThreadRoute route = new ThreadRoute();
    List<BlockPos> trail = List.of();
    int remaining;
    int stitches;

    Session(ServerPlayer player, ItemStack spool) {
      this.dimension = player.level().dimension();
      this.spool = spool;
    }

    boolean stillOwned(ServerPlayer player) {
      if (dimension != player.level().dimension() || spool.isEmpty()) return false;
      if (player.getMainHandItem() == spool || player.getOffhandItem() == spool) return true;
      var inventory = player.getInventory();
      for (int i = 0; i < inventory.getContainerSize(); i++)
        if (inventory.getItem(i) == spool) return true;
      return false;
    }
  }

  public ThreadSpoolItem(Properties properties) {
    super(properties.component(DataComponents.LORE, new ItemLore(List.of(
        Component.literal("Hold on flat treads • Use to retrace 32 turns"),
        Component.literal("Sneak-use to inspect the XP source"),
        Component.literal("Only you see the trail for 20 seconds")))));
  }

  @Override
  public Component getName(ItemStack stack) {
    var link = RunicLink.read(stack);
    return link.bound() ? super.getName(stack).copy().append(" • " + link.label()) : super.getName(stack);
  }

  public static void tick(PlayerTickEvent.Post event) {
    if (event.getEntity() instanceof ServerPlayer player) update(player);
  }

  static void update(ServerPlayer player) {
    if (!eligible(player)) {
      SESSIONS.remove(player);
      return;
    }
    var session = SESSIONS.get(player);
    if (session != null && !session.stillOwned(player)) {
      SESSIONS.remove(player);
      session = null;
    }
    var held = player.getMainHandItem();
    if (!(held.getItem() instanceof ThreadSpoolItem)) held = player.getOffhandItem();
    if (held.getItem() instanceof ThreadSpoolItem) {
      if (session == null || session.spool != held && session.remaining == 0) {
        session = new Session(player, held);
        SESSIONS.put(player, session);
        AnvilWork.message(player, status(player, held));
      }
      if (session.spool == held && player.onGround() && !player.isPassenger()) {
        int before = session.route.steps();
        if (!session.route.sample((ServerLevel) player.level(), player.blockPosition())
            && before > 0 && session.remaining == 0)
          AnvilWork.message(player, "Thread lost • Walk on dry, flat treads");
      }
    }
    if (session != null && session.remaining > 0) {
      session.remaining--;
      if (session.remaining == 0) session.trail = List.of();
      else if (session.remaining % 5 == 0) display(player, session);
    }
  }

  private static boolean eligible(ServerPlayer player) {
    return player.isAlive() && player.gameMode.getGameModeForPlayer() != GameType.SPECTATOR;
  }

  private static String status(ServerPlayer player, ItemStack spool) {
    var link = RunicLink.read(spool);
    return "Thread • " + RunicCosts.trail() + " XP • "
        + (link.bound() ? link.status(player) : "Carrying " + AnvilExperience.available(player) + " XP");
  }

  @Override
  public InteractionResult use(Level level, Player user, InteractionHand hand) {
    if (user instanceof ServerPlayer player && eligible(player)) {
      var spool = player.getItemInHand(hand);
      AnvilWork.message(player, player.isShiftKeyDown()
          ? "Use to retrace • " + status(player, spool) : unwind(player, spool));
    }
    return InteractionResult.SUCCESS;
  }

  private static String unwind(ServerPlayer player, ItemStack spool) {
    var session = SESSIONS.get(player);
    if (session == null || session.spool != spool || !session.stillOwned(player)
        || !player.onGround() || player.isPassenger() || session.route.steps() == 0)
      return "Hold the spool while walking on dry, flat treads";
    if (session.remaining > 0) return "Thread already unwinding";
    var path = session.route.reverse((ServerLevel) player.level(), player.blockPosition());
    if (path.size() < 2) return "The way back is blocked or out of reach";
    var link = RunicLink.read(spool);
    if (!link.debitPortable(player, RunicCosts.trail())) return "Cannot pay • " + status(player, spool);
    session.trail = path;
    session.remaining = DURATION;
    session.stitches = 0;
    display(player, session);
    return "Follow the gold tips back • 20 seconds";
  }

  // Advance along the paid path as the holder walks it. Never draw a shortcut through a wall.
  private static void display(ServerPlayer player, Session session) {
    var level = (ServerLevel) player.level();
    var trail = session.trail;
    ThreadRoute.clip(level, trail);
    int reached = trail.indexOf(player.blockPosition());
    if (reached > 0) trail.subList(0, reached).clear();
    int age = DURATION - session.remaining;
    int visible = Math.min(trail.size() - 1, Math.min(12, 2 + age / 2));
    for (int i = 0; i < visible; i++) {
      var from = trail.get(i);
      var to = trail.get(i + 1);
      double dx = to.getX() - from.getX();
      double dz = to.getZ() - from.getZ();
      double x = from.getX() + .5 + .48 * dx;
      double z = from.getZ() + .5 + .48 * dz;
      double y = Math.max(ThreadRoute.surface(level, from), ThreadRoute.surface(level, to)) + .15;
      if (player.distanceToSqr(x, y, z) > 32 * 32) continue;
      boolean arrow = i % 3 == 0 || i == visible - 1;
      if (arrow) {
        stitch(player, session, THREAD, x - dx*.18 + dz*.16, y, z - dz*.18 - dx*.16);
        stitch(player, session, THREAD, x - dx*.18 - dz*.16, y, z - dz*.18 + dx*.16);
      }
      stitch(player, session, arrow || i == age / 5 % visible ? KNOT : THREAD, x, y, z);
    }
  }

  private static void stitch(ServerPlayer player, Session session, DustParticleOptions dust,
      double x, double y, double z) {
    // Gameplay guidance must survive Minimal. Override the particle limiter and mark these
    // always visible only for this one recipient, still bounded by the local range above.
    if (((ServerLevel) player.level()).sendParticles(
        player, dust, true, true, x, y, z, 1, 0, 0, 0, 0)) session.stitches++;
  }

  public static int steps(ServerPlayer player) {
    var session = SESSIONS.get(player);
    return session == null ? 0 : session.route.steps();
  }

  public static int turns(ServerPlayer player) {
    var session = SESSIONS.get(player);
    return session == null ? 0 : session.route.turns();
  }

  public static int remaining(ServerPlayer player) {
    var session = SESSIONS.get(player);
    return session == null ? 0 : session.remaining;
  }

  public static int stitches(ServerPlayer player) {
    var session = SESSIONS.get(player);
    return session == null ? 0 : session.stitches;
  }
}
