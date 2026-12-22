package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Disposable Survival exhibit. After setup, the driver can only turn the player and send ordinary inputs. */
final class TreatmentProbe implements Consumer<ServerTickEvent.Pre> {
  private final ServerPlayer player;
  private final WorkshopBlockEntity bench;
  private final ItemStack input;
  private final Vec3 feet, watch;
  private final int xp;
  private final int[] choices;
  private ItemStack expected;
  private boolean watching, loaded;
  private volatile boolean collected;
  private volatile int ticks, completed;
  private volatile String error = "";

  TreatmentProbe(ServerPlayer player, BlockPos at, boolean bath, boolean step) {
    this.player = player;
    var find = switch (System.getenv("TREATMENT_PART")) {
      case "bridge" -> ArtifactProfile.Find.PICKAXE_BRIDGE;
      case "handle" -> ArtifactProfile.Find.TOOL_HANDLE;
      default -> throw new IllegalArgumentException("Expected bridge or handle");
    };
    input = CreativeAncientParts.variants().stream().filter(s -> ComponentWork.find(s) == find)
        .findFirst().orElseThrow();
    expected = input;
    var rolls = ArtifactModifiers.read(input);
    int hidden = java.util.stream.IntStream.range(0, rolls.size())
        .filter(i -> AncientModifiers.ancient(rolls.get(i))).findFirst().orElseThrow();
    int offer = find == ArtifactProfile.Find.PICKAXE_BRIDGE ? 1 : 2;
    choices = bath ? new int[] {0} : new int[] {offer, 8 + hidden};

    var level = player.level();
    level.removeBlock(at, false);
    for (var cell : BlockPos.betweenClosed(at.offset(-5,-1,-5), at.offset(5,5,5)))
      level.setBlock(cell.immutable(), (cell.getY() < at.getY() ? Blocks.STONE_BRICKS : Blocks.AIR)
          .defaultBlockState(), 2);
    bench = WorkshopPattern.build(level, at, Direction.SOUTH, bath ? WorkshopKind.BATH : WorkshopKind.UNVEILER, 1);
    // The left bank blocks a high oblique sightline to the button. Stand on the right for both close-ups.
    if (step) for (int x = 1; x <= 2; x++)
      level.setBlock(at.offset(x,0,2), Blocks.STONE_BRICKS.defaultBlockState(), 2);
    feet = step ? point(24,16,-32) : point(0,0,-48);
    watch = step ? point(0, bath ? 22 : 26, 5) : point(-6,25.5,6);
    player.setGameMode(GameType.SURVIVAL);
    player.getInventory().clearContent();
    player.getInventory().setItem(0, input.copy());
    player.inventoryMenu.broadcastChanges();
    xp = AnvilExperience.available(player);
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
      case "target" -> point(0,13.5,-6);
      case "button" -> point(29.5,17.5,-1.75);
      case "lens" -> point(-18.5,17.4,-3.75);
      case "stamp" -> point(16,29,-3.75);
      case "watch" -> watch;
      default -> throw new IllegalArgumentException(mark);
    };
    player.lookAt(EntityAnchorArgument.Anchor.EYES, look);
    return BlockPos.containing(look);
  }

  // Observe the committed item at each countdown value, including ticks not sent to the client.
  @Override public void accept(ServerTickEvent.Pre event) {
    var clock = event.getServer().tickRateManager();
    var inventory = player.getInventory();
    if (!player.onGround() || player.position().distanceToSqr(feet) > .000001 || player.getAbilities().flying
        || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL || !bench.formed() || bench.isRemoved()
        || AnvilExperience.available(player) != xp || inventory.getSelectedSlot() != 0
        || clock.isFrozen() || clock.tickrate() != 20)
      error = "Lost stance, Survival, XP, slot, workshop or 20 TPS setting";
    var p = bench.process();
    int count = inventory.countItem(input.getItem());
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
          ticks++;
        }
      } else if (p.phase != 0 || p.ticks != 0 || elapsed != 0 && elapsed != 50) {
        error = "Early completion at tick " + ticks;
      } else if (elapsed == 50) completed++;
      if (!ItemStack.matches(expected, p.target)) error = "Component changed outside confirmation";
    }
    if (collected || !error.isEmpty()) NeoForge.EVENT_BUS.unregister(this);
  }

  void observe(Minecraft mc, JsonObject state, ItemStack part) {
    var local = mc.player;
    state.addProperty("contactStance", local.onGround() && local.position().distanceToSqr(feet) < .000001);
    state.addProperty("contactTicks", ticks);
    state.addProperty("contactCompleted", completed);
    state.addProperty("contactCollected", collected);
    state.addProperty("contactError", error);
    state.addProperty("contactItem", BuiltInRegistries.ITEM.getKey(part.getItem()).toString());
    state.addProperty("contactSlot", local.getInventory().getSelectedSlot());
    state.addProperty("contactInventory", local.getInventory().countItem(input.getItem()));
    if (mc.hitResult != null) {
      double distance = mc.hitResult.getLocation().distanceTo(local.getEyePosition());
      state.addProperty("contactDistance", distance);
      state.addProperty("contactLegal", distance <= Math.min(4.5, local.blockInteractionRange()));
    }
  }
}
