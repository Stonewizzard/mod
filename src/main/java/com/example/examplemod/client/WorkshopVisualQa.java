package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Disposable gallery with fixed-camera demonstrations and native player input checks. */
final class WorkshopVisualQa {
  private static final com.google.gson.Gson ARCHIVE_JSON = new com.google.gson.Gson();
  private static volatile BlockPos at;
  private static volatile BlockPos aim;
  private static volatile String scene;
  private static boolean guardian;
  private static volatile boolean galleryTemple;
  private static volatile BlockPos bank;
  private static Object lastSwing;
  private static int swings;

  /** Supply fresh exhibits and aim the player. All operations, including linking the rod,
   * go through native clicks. Freeze while framing the altar and placing loose orbs. */
  static void realmsWillow(ServerPlayer player, String mark) {
    if (at == null) at = player.blockPosition().north(5);
    var level = player.level();
    var base = Vec3.atBottomCenterOf(at);
    switch (mark) {
      case "realms", "realm-seat", "willow" -> {
        boolean altar = !mark.equals("willow");
        gallery(player, altar ? 15 : 21, false);
        var inv = player.getInventory();
        inv.clearContent();
        if (altar) {
          boolean paired = mark.equals("realm-seat");
          for (int i = 0; i < (paired ? 8 : 4); i++)
            inv.setItem(i, paired && i % 2 == 1 ? StrengthViseTests.donor() : StrengthViseTests.target());
        } else {
          bank = at.south(10);
          level.setBlockAndUpdate(bank, AncientAnvilContent.ANVIL.get().defaultBlockState()
              .setValue(AncientAnvilBlock.FACING, Direction.NORTH));
          AncientAnvilBlockEntity.refresh(level, bank, level.getBlockState(bank));
          inv.setItem(0, new ItemStack(RunicContent.ROD.get()));
        }
        player.inventoryMenu.broadcastChanges();
      }
      case "hold", "resume" -> level.tickRateManager().setFrozen(mark.equals("hold"));
      case "swap-spindle", "swap-willow" -> {
        boolean spider = mark.equals("swap-spindle");
        WorkshopArrayTests.swapFrame(level, at, spider ? 11 : 2);
        level.tickRateManager().setTickRate(spider ? 5 : 20);
        player.connection.teleport(base.x, base.y, base.z + (spider ? 3.1 : 5.7), 180, spider ? -3 : -6);
      }
      case "swap-bed", "swap-button" -> {
        boolean load = mark.equals("swap-bed");
        if (load) {
          level.tickRateManager().setTickRate(20);
          var tool = new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
          tool.setDamageValue(11);
          player.getInventory().setItem(1, tool);
          player.inventoryMenu.broadcastChanges();
        }
        aim = load ? at : at.offset(2,1,0);
        player.connection.teleport(base.x + (load ? 0 : 2), base.y, base.z + 2.7, 180, load ? 14.5F : 3.8F);
      }
      case "orb" -> {
        level.tickRateManager().setFrozen(true);
        level.addFreshEntity(new ExperienceOrb(level, base.x, base.y + 1.2, base.z, 3));
      }
      case "front", "detail", "reach", "level" -> {
        player.setGameMode(GameType.SPECTATOR);
        var altar = (WorkshopBlockEntity) level.getBlockEntity(at);
        int side = altar.process().choice == 0 ? -1 : 1;
        if (mark.equals("reach")) RegionalVisualQa.look(player, base.add(0,1.62,2.45), base.add(0,1.32,0));
        else if (mark.equals("level")) RegionalVisualQa.look(player, base.add(-side*.75,1.20,1.08), base.add(0,1.09,0));
        else if (mark.equals("front")) RegionalVisualQa.look(player, base.add(0,2.60,3.89), base.add(0,1.86,-.3));
        else if (side < 0) RegionalVisualQa.look(player, base.add(-1.55,2.45,2.35), base.add(-.55,1.54,0));
        // Stay just below the bridge deck to see the entire arc past the pier.
        else RegionalVisualQa.look(player, base.add(.42,1.60,2.10), base.add(.96,1.4,0));
      }
      default -> {
        player.setGameMode(GameType.SURVIVAL);
        player.setDeltaMovement(Vec3.ZERO);
        switch (mark) {
          case "target", "nether", "end" -> {
            int side = mark.equals("target") ? 0 : mark.equals("nether") ? -1 : 1;
            aim = at.offset(side,0,0);
            float pitch = side == 0 ? 14 : player.isShiftKeyDown() ? 16.5F : 23.8F;
            player.connection.teleport(base.x + side*15./16, base.y, base.z + 2.84, 180, pitch);
          }
          case "bank" -> player.connection.teleport(base.x, base.y, base.z + 6.3, 0, 14.7F);
          case "lantern-front", "lantern-detail" -> {
            // The gold-capped lantern routes both its housing and its support to PULL.
            aim = at.offset(1,2,1);
            boolean front = mark.equals("lantern-front");
            player.connection.teleport(base.x + (front ? 1 : 3.05), base.y, base.z + (front ? 4.9 : 3.48),
                front ? 180 : 137.4F, front ? -10.7F : -12.9F);
          }
          default -> throw new IllegalArgumentException(mark);
        }
      }
    }
    scene = "rw_" + mark;
  }

  /** Only the disposable bell route uses these marks. The camera never writes workshop state. */
  static void bell(ServerPlayer player, String mark) {
    if (mark.equals("place")) at = player.blockPosition().north(5);
    var base = Vec3.atBottomCenterOf(at);
    switch (mark) {
      case "place" -> {
        // Face north and hit the ground three blocks away, at the middle of the front edge.
        player.connection.teleport(base.x, base.y, base.z + 5, 180, 28);
      }
      case "parts" -> {
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        for (int slot = 0; slot < 3; slot++)
          player.getInventory().setItem(slot, StrengthViseTests.target());
        player.getInventory().setItem(3, StrengthViseTests.donor());
        player.inventoryMenu.broadcastChanges();
      }
      case "start", "rise", "clear" ->
          player.level().getServer().tickRateManager().stepGameIfPaused(mark.equals("start") ? 33 : 3);
      case "stump", "stone" -> {
        player.setGameMode(GameType.SURVIVAL);
        player.setDeltaMovement(Vec3.ZERO);
        boolean stump = mark.equals("stump");
        // The stone must be reachable from the ground at both standing and crouching heights.
        player.connection.teleport(base.x + (stump ? 0 : 44./16), base.y, base.z + 3.4,
            180, stump ? 27 : -9);
      }
      // Keep the full 168 ticks in frame. Use the vanilla /tick freeze mechanism only
      // while moving from the real confirmation click to the fixed recording position.
      case "hold", "resume" -> player.level().tickRateManager().setFrozen(mark.equals("hold"));
      default -> {
        player.setGameMode(GameType.SPECTATOR);
        switch (mark) {
          case "front" -> RegionalVisualQa.look(player, base.add(0,3.52,8.44), base.add(0,3.16,0));
          case "side" -> RegionalVisualQa.look(player, base.add(-4.4,3.8,5.9), base.add(0,3,0));
          case "back" -> RegionalVisualQa.look(player, base.add(3.5,4.9,-6.6), base.add(0,3,0));
          case "ground" -> RegionalVisualQa.look(player, base.add(.4,1.62,6.4), base.add(0,2.9,0));
          case "trim" -> RegionalVisualQa.look(player, base.add(0,.56,2.75), base.add(0,.70,.98));
          case "rail" -> RegionalVisualQa.look(player, base.add(1.50,.91,.70), base.add(0,.70,.98));
          case "origin" -> RegionalVisualQa.look(player, base.add(-1.50,.80,.98), base.add(0,.80,.98));
          default -> throw new IllegalArgumentException(mark);
        }
      }
    }
    scene = "bell_" + mark;
  }

  /** Live Engine. Aim the Survival player at the actual controls without dispatching clicks. */
  private static void grafting(ServerPlayer player, String mark) {
    var level = player.level();
    var clock = level.tickRateManager();
    var base = Vec3.atBottomCenterOf(at).add(GraftingModel.CENTER_X/16., 0, 0);
    switch (mark) {
      case "place" -> {
        for (var floor : BlockPos.betweenClosed(at.offset(-8,-1,-6), at.offset(8,-1,6)))
          level.setBlock(floor.immutable(), Blocks.STONE_BRICKS.defaultBlockState(), 2);
        player.connection.teleport(at.getX() + .5, base.y, base.z + 4, 180, 28);
      }
      case "setup" -> {
        var inv = player.getInventory();
        inv.clearContent();
        for (int i = 0; i < 4; i += 2) {
          inv.setItem(i, GraftingTests.target());
          inv.setItem(i + 1, StrengthViseTests.donor());
        }
        inv.setItem(4, GraftingTests.utility(ArtifactProfile.Find.TOOL_CONNECTOR, false));
        inv.setItem(5, GraftingTests.utility(ArtifactProfile.Find.TOOL_HANDLE, true));
        inv.setItem(6, GraftingTests.utility(ArtifactProfile.Find.TOOL_HANDLE, false));
        inv.setItem(7, GraftingTests.utility(ArtifactProfile.Find.TOOL_CONNECTOR, true));
        player.inventoryMenu.broadcastChanges();
        player.setGameMode(GameType.SURVIVAL);
        player.connection.teleport(base.x, base.y, base.z + 60./16, 180, -8);
      }
      case "hold" -> clock.setFrozen(true);
      case "grip", "lens", "seat", "return" -> {
        // Vanilla /tick step keeps both handle close-ups reproducible on slow capture hosts.
        int ticks = switch (mark) {
          case "grip" -> 7;
          case "lens" -> 13;
          case "seat" -> 12;
          default -> 10;
        };
        level.getServer().tickRateManager().stepGameIfPaused(ticks);
      }
      case "run", "normal" -> {
        clock.setTickRate(mark.equals("run") ? 5 : 20);
        clock.setFrozen(false);
      }
      case "give", "take" -> {
        player.setGameMode(GameType.SPECTATOR);
        int side = mark.equals("give") ? -1 : 1;
        RegionalVisualQa.look(player, base.add(side * 2.85, 2.49, 3.21), base.add(side * 1.94, 1.87, .65));
      }
      case "wide", "angle" -> {
        player.setGameMode(GameType.SPECTATOR);
        if (mark.equals("wide")) RegionalVisualQa.look(player, base.add(0, 1.62, 4.85), base.add(0, 2.40, .33));
        else RegionalVisualQa.look(player, base.add(3.45, 2.78, 3.55), base.add(.72, 1.95, .38));
      }
      case "back" -> {
        clock.setTickRate(20);
        player.setGameMode(GameType.SURVIVAL);
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.teleport(base.x, base.y, base.z + 60./16, 180, -8);
      }
      default -> {
        // Facing south puts +X to the player's right and the near edge at +Z.
        var point = switch (mark) {
          case "target", "collect" -> base.add(31./16, 18./16, 13./16);
          case "donor" -> base.add(-31./16, 18./16, 13./16);
          case "select" -> base.add(-31./16, 9./16, 22./16);
          case "review", "confirm" -> base.add(31./16, 9./16, 22./16);
          case "operator" -> base.add(0, 2.24, 0);
          default -> throw new IllegalArgumentException(mark);
        };
        player.lookAt(EntityAnchorArgument.Anchor.EYES, point);
      }
    }
    scene = "graft_" + mark;
  }

  /** Set up the two exhibits and aim the real player. Never write to a process or its clock. */
  static void treatment(ServerPlayer player, String mark) {
    if (at == null) at = player.blockPosition().north(5);
    if (mark.startsWith("graft-")) {
      grafting(player, mark.substring(6));
      return;
    }
    var base = Vec3.atBottomCenterOf(at);
    switch (mark) {
      case "bath", "archive" -> {
        boolean bath = mark.equals("bath");
        gallery(player, bath ? 6 : 10, false);
        player.getInventory().clearContent();
        var tip = bath ? StrengthViseTests.target() : CreativeAncientParts.variants().getFirst();
        for (int slot = 0; slot < 2; slot++) player.getInventory().setItem(slot, tip.copy());
        player.inventoryMenu.broadcastChanges();
      }
      case "target", "lens", "stamp", "button", "crouch" -> {
        player.setGameMode(GameType.SURVIVAL);
        player.setDeltaMovement(Vec3.ZERO);
        double x = switch (mark) {
          case "target" -> 0;
          case "lens" -> -18.5/16;
          case "stamp" -> 1;
          default -> 29.5/16;
        };
        aim = mark.equals("target") ? at : at.offset((int)Math.round(x), 1, 0);
        // The copper button is only three pixels tall. Lift the crosshair after crouching.
        float pitch = switch (mark) {
          case "target" -> 18;
          case "lens", "button" -> 13;
          case "stamp" -> -4;
          default -> 4.5F;
        };
        player.connection.teleport(base.x + x, base.y, base.z + 2.35, 180, pitch);
      }
      case "hold", "resume" -> player.level().tickRateManager().setFrozen(mark.equals("hold"));
      case "front", "detail" -> {
        player.setGameMode(GameType.SPECTATOR);
        boolean front = mark.equals("front");
        if (player.level().getBlockEntity(at) instanceof WorkshopBlockEntity be && be.kind() == WorkshopKind.BATH)
          RegionalVisualQa.look(player, front ? base.add(0,3.65,4.46) : base.add(-1.58,2.55,1.75),
              front ? base.add(0,2.1,-1.02) : base.add(0,1.4,-.35));
        else
          RegionalVisualQa.look(player, front ? base.add(0,2.60,3.89) : base.add(-1.6,2.7,1.65),
              front ? base.add(0,1.86,-.3) : base.add(0,1.6,-.2));
      }
      default -> throw new IllegalArgumentException(mark);
    }
    scene = "treatment_" + mark;
  }

  /** Three real casts on one frame. Freeze only while moving away from the hot valve. */
  static void wyrm(ServerPlayer player, String mark) {
    var base = Vec3.atBottomCenterOf(at);
    switch (mark) {
      case "stock" -> {
        // Keep the single lava bucket, first water bucket and missing frame block from shop_guardian.
        var inv = player.getInventory();
        inv.setItem(2, new ItemStack(AncientAnvilContent.INGOT.get(), 3));
        inv.setItem(3, new ItemStack(Items.COPPER_INGOT, 3));
        inv.setItem(4, new ItemStack(Items.WATER_BUCKET));
        inv.setItem(5, new ItemStack(Items.WATER_BUCKET));
        inv.setItem(6, ItemStack.EMPTY);
        player.inventoryMenu.broadcastChanges();
      }
      case "hold", "resume" -> player.level().tickRateManager().setFrozen(mark.equals("hold"));
      case "away" -> RegionalVisualQa.look(player, base.add(0,3,12), base.add(0,3,18));
      case "brake", "turn", "return_low" -> {
        // The recording client is the observer. A test operator uses the real bar
        // while the observer is looking away, without writing to the process.
        var level = player.level();
        var bar = at.offset(4, 1, 1);
        var operator = new net.neoforged.neoforge.common.util.FakePlayer(level,
            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "ChainTester"));
        operator.setGameMode(GameType.SURVIVAL);
        operator.snapTo(base.x + 4, base.y, base.z + 3.7, 180, 1);
        operator.setShiftKeyDown(mark.equals("brake"));
        var hit = new BlockHitResult(Vec3.atCenterOf(bar), Direction.SOUTH, bar, false);
        level.getBlockState(bar).useWithoutItem(level, operator, hit);
        if (mark.equals("turn"))
          RegionalVisualQa.look(player, base.add(4.32,2.9,2.76), base.add(2.36,1.85,.02));
        if (mark.equals("return_low"))
          RegionalVisualQa.look(player, base.add(.9,1.62,5.45), base.add(.05,2.24,0));
      }
      // Eye height for the complete travel. Looking across from the right separates the two chains.
      case "low" -> RegionalVisualQa.look(player, base.add(.9,1.62,5.45), base.add(.05,2.24,0));
      case "mouth" -> RegionalVisualQa.look(player, base.add(.18,2.2,2.1), base.add(-2.45,2.08,-.1));
      case "mould" -> RegionalVisualQa.look(player, base.add(4.32,2.9,2.76), base.add(2.36,1.85,.02));
      default -> throw new IllegalArgumentException(mark);
    }
    scene = "wyrm_" + mark;
  }

  /** Same sunlight and camera for each design, in the disposable Creative world. */
  static void gallery(ServerPlayer p, int index, boolean second) {
    var level = p.level();
    var kind = WorkshopKind.values()[Math.min(index / 3, WorkshopKind.ARRAY.ordinal())];
    if (at == null) {
      // Level grass east of the two Creative placements. Keep the horizon continuous.
      at = p.blockPosition().east(18).below(4);
    }
    if (!second) {
      p.setGameMode(GameType.SPECTATOR);
      level.removeBlock(at, false);
      level.removeBlock(at.above(5), false);
      for (var cell : BlockPos.betweenClosed(at.offset(-7,0,-7), at.offset(7,7,7)))
        if (!level.getBlockState(cell).isAir())
          level.setBlock(cell.immutable(), Blocks.AIR.defaultBlockState(), 2);
      int layout = switch (kind) {
        case ARRAY -> index < 24 ? 2 : 11;
        case FOUNDRY, STILL, BATH, UNVEILER, TRANSFER, SCULK -> 1;
        default -> 0;
      };
      // Let fresh runes choose their own design. The driver checks the result.
      WorkshopPattern.build(level, kind == WorkshopKind.SCULK ? at.above(5) : at, Direction.SOUTH, kind, layout);
    }
    galleryTemple = kind == WorkshopKind.SCULK;
    var base = Vec3.atBottomCenterOf(at);
    var target = switch (kind) {
      case STILL -> base.add(1.9, 2.63, 0);
      case FOUNDRY -> base.add(0, 2.3, -.6);
      case BATH -> base.add(0, 2.1, -1.02);
      case SCULK -> base.add(0, 3.2, 0);
      case TRANSFER -> base.add(-1, 2.16, -.4);
      case ARRAY -> base.add(0, index < 24 ? 2.25 : 1.84, -.18);
      default -> base.add(0, 1.86, -.3);
    };
    var eye = switch (kind) {
      case STILL -> second ? base.add(6, 6.65, 5.8) : base.add(.4, 3.5, 5.75);
      case FOUNDRY -> second ? base.add(3.7, 7.6, 5.9) : base.add(-1.25, 3.45, 5.65);
      case BATH -> second ? base.add(-3.55,6.2,4.05) : base.add(-1.05,3.65,4.46);
      case SCULK -> second ? base.add(10.8,12.6,10.9) : base.add(-3.85,8.45,13.3);
      case TRANSFER -> second ? base.add(2.7, 5.8, 4.8) : base.add(-2.4, 3.13, 5.47);
      case ARRAY -> index < 24
          ? second ? base.add(-4.7, 4.3, 4.7) : base.add(-.6, 3.1, 5.78)
          : second ? base.add(-2.3, 5.8, 3.0) : base.add(-1.0, 2.68, 4.35);
      default -> second ? base.add(2.35, 4.25, 3.7) : base.add(-.56, 2.60, 3.89);
    };
    RegionalVisualQa.look(p, eye, target);
    scene = "gallery_" + index + "_" + second;
  }

  // Use the same camera for the clean view and the crosshair check. Spectators
  // cannot target ordinary blocks, so use a real player with an empty hand.
  private static void detail(ServerPlayer player, Vec3 eye, Vec3 target, BlockPos expected) {
    player.setGameMode(GameType.CREATIVE);
    player.getInventory().clearContent();
    player.inventoryMenu.broadcastChanges();
    aim = expected;
    RegionalVisualQa.look(player, eye, target);
  }

  // All gallery stations face south. Model +Z points away from the viewer.
  private static boolean galleryDetail(ServerPlayer p, String action) {
    var c = Vec3.atBottomCenterOf(at);
    switch (action) {
      case "shop_suspension" -> RegionalVisualQa.look(p, c.add(2.7,2.35,2.9), c.add(0,2.15,0));
      // Look horizontally through the old sweep to the right of the idle hoist.
      case "shop_clearance" -> detail(p, c.add(15.0/16,1.625,2.4), c.add(15.0/16,1.625,0), null);
      case "shop_yoke" -> RegionalVisualQa.look(p, c.add(1.95,1.62,-.62), c.add(.23,1.25,-.27));
      case "shop_quench" -> RegionalVisualQa.look(p, c.add(4.75,2.25,2.9), c.add(4,2.23,.36));
      case "shop_trough" -> RegionalVisualQa.look(p, c.add(0,3.33,-.3), c.add(0,25./16,-17./16));
      case "shop_ice" -> RegionalVisualQa.look(p, c.add(-.29,2.74,-1.13), c.add(-.75,2.23,-1.875));
      case "shop_basin" -> detail(p, c.add(1.84,1.64,2.35),
          c.add(29.5/16,17.5/16,2./16), at.offset(2,1,0));
      // Keep the same controller loaded but entirely behind the camera during a batch change.
      case "shop_moon_away" -> RegionalVisualQa.look(p, c.add(0,3,10), c.add(0,3,16));
      case "shop_moon_back" -> RegionalVisualQa.look(p, c.add(2.13,2.42,-5.14), c.add(1.88,2.68,0));
      case "shop_moon_arc" -> RegionalVisualQa.look(p, c.add(-1.12,4.57,2.47), c.add(-1.02,4.62,0));
      case "shop_moon_lights" -> RegionalVisualQa.look(p, c.add(-.51,2.14,1.78), c.add(-.43,2.2,0));
      case "shop_moonfall" -> RegionalVisualQa.look(p, c.add(1.83,1.68,5.75), c.add(1.83,2.82,0));
      case "shop_moon_tray" -> RegionalVisualQa.look(p, c.add(4.36,3.72,4.47), c.add(2.36,3.06,0));
      case "shop_moon_pool" -> RegionalVisualQa.look(p, c.add(-2.32,3.67,4.82), c.add(.05,3.01,0));
      case "shop_moon_lens" -> RegionalVisualQa.look(p, c.add(3.05,2.27,1.79), c.add(3.94,2.31,0));
      case "shop_moon_drop" -> RegionalVisualQa.look(p, c.add(-.83,1.96,1.59), c.add(0,1.32,0));
      case "shop_crescent" -> RegionalVisualQa.look(p, c.add(-.64,3.77,3.85), c.add(-.17,3.78,0));
      case "shop_optics" -> RegionalVisualQa.look(p, c.add(7.62,5.1,3.6), c.add(4.08,3.46,0));
      case "shop_lens_top" -> RegionalVisualQa.look(p, c.add(-1.42,2.20,.54), c.add(-1.03,1.125,.08));
      case "shop_atlas" -> RegionalVisualQa.look(p, c.add(0,3.12,1.65), c.add(0,50./16,-.375));
      case "shop_lens" -> detail(p, c.add(-1.52,2.31,1.33), c.add(-18./16,18./16,0), at.offset(-1,1,0));
      case "shop_stamp" -> detail(p, c.add(1.75,2.10,1.78), c.add(1,1.5,-.03), at.offset(1,1,0));
      case "shop_key" -> detail(p, c.add(1.35,1.88,2.14), c.add(1,1.5,7./16), at.offset(1,1,0));
      case "shop_cinder_view" -> {
        p.level().tickRateManager().setTickRate(20);
        RegionalVisualQa.look(p, c.add(-1.3,3.16,3.68), c.add(-1,2.29,0));
      }
      case "shop_cinder_oblique" -> {
        p.level().tickRateManager().setTickRate(10);
        RegionalVisualQa.look(p, c.add(-2.22,2.79,2.39), c.add(-1.46,1.72,-.13));
      }
      case "shop_cinder_side" -> RegionalVisualQa.look(p, c.add(-.91,2.07,.87), c.add(0,1.38,-.52));
      case "shop_nether", "shop_end" -> {
        int side = action.equals("shop_nether") ? -1 : 1;
        detail(p, c.add(side*.42,1.68,2.84), c.add(side*15./16,9./16,7./16), at.offset(side,0,0));
      }
      // The ray should pass through the falling water and reach the ice behind it.
      case "shop_waterfall" -> detail(p, c.add(0,2.75,.25),
          c.add(0,42.0/16,-31.0/16), at.offset(0,2,-3));
      case "shop_candle" -> RegionalVisualQa.look(p, c.add(-2.46,3.05,.12), c.add(-1.84,2.65,-.84));
      case "shop_lantern" -> detail(p, c.add(1.7,2.32,2.48),
          c.add(1,37.0/16,20.0/16), at.offset(1,2,1));
      case "shop_spindle" -> detail(p, c.add(2.32,1.665,2.5),
          c.add(2,1.5,.5), at.offset(2,1,0));
      case "shop_spindle_view" -> {
        // Keep the close cameras from picking up the drop between frames.
        p.setGameMode(GameType.SPECTATOR);
        RegionalVisualQa.look(p, c.add(.92,2.08,2.42), c.add(0,1.74,0));
      }
      case "shop_spindle_collect" -> detail(p, c.add(.65,2.06,2.9), c.add(0,1.17,0), at);
      case "shop_spindle_front" -> RegionalVisualQa.look(p, c.add(0,1.94,1.66), c.add(0,1.60,0));
      // Look past the planted foreleg at the working tips and the edge of the tool.
      case "shop_spindle_side" -> RegionalVisualQa.look(p, c.add(-1.37,2.01,.97), c.add(0,1.53,0));
      // Sight under the near forearm to see the shaft when the rear hook moves onto the silk.
      case "shop_spindle_low" -> RegionalVisualQa.look(p, c.add(1.20,1.10,1.90), c.add(0,1.45,0));
      // The top of the bed is at 15/16. Keep the eye one model pixel higher and outside the cuff.
      case "shop_spindle_profile" -> RegionalVisualQa.look(p, c.add(1.10,1,.62), c.add(0,1.31,0));
      default -> { return false; }
    }
    scene = action;
    return true;
  }

  private static AABB bed() {
    return new AABB(at).inflate(1.5);
  }

  private static boolean repairDrop(ItemEntity drop) {
    int role = ArchaeologyContent.role(drop.getItem());
    return role >= 1 && role <= 3;
  }

  // The gallery cameras look above the bed. Keep their framing through the
  // release by attacking with the actual player on the integrated server.
  private static void openCocoon(ServerPlayer p) {
    var shells = p.level().getEntitiesOfClass(SpindleCocoon.class, bed());
    if (shells.size() != 1) throw new IllegalStateException("Expected one cocoon on the bed");
    var mode = p.gameMode.getGameModeForPlayer();
    var held = p.getMainHandItem();
    try {
      p.setGameMode(GameType.CREATIVE);
      p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
      p.attack(shells.getFirst());
    } finally {
      p.setItemInHand(InteractionHand.MAIN_HAND, held);
      p.setGameMode(mode);
    }
  }

  static void command(ServerPlayer p, String action) {
    if (action.equals("shop_spindle_break")) {
      openCocoon(p);
      scene = action;
      return;
    }
    if (action.equals("shop_spindle_clear")) {
      // Clear only the verified tool after its drop has been recorded.
      var drops = p.level().getEntitiesOfClass(ItemEntity.class, bed(), WorkshopVisualQa::repairDrop);
      if (drops.size() != 1) throw new IllegalStateException("Expected one repaired tool on the bed");
      drops.getFirst().discard();
      scene = action;
      return;
    }
    if (action.equals("shop_spindle_walk")) {
      // Start beyond the former track. The player must reach the bed on foot.
      p.setGameMode(GameType.SURVIVAL);
      p.getInventory().clearContent();
      var drill = new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
      drill.setDamageValue(21);
      p.getInventory().setItem(0, drill);
      p.inventoryMenu.broadcastChanges();
      p.getAbilities().flying = false;
      p.onUpdateAbilities();
      p.setDeltaMovement(Vec3.ZERO);
      aim = at;
      var base = Vec3.atBottomCenterOf(at);
      p.connection.teleport(base.x, base.y, base.z + 3.8, 180, 30);
      scene = action;
      return;
    }
    if (action.equals("shop_gallery_cycle") || action.equals("shop_spindle_mend")
        || action.equals("shop_spindle_drill") || action.equals("shop_spindle_brush") || action.equals("shop_spindle_hammer")) {
      WorkshopTests.galleryCycle(p, at, action);
      scene = action;
      return;
    }
    if (action.equals("shop_moon_slow") || action.equals("shop_moon_contact") || action.equals("shop_moon_full")) {
      // Repeat on the same empty still. Keep the prior results in the player's inventory.
      boolean full = action.equals("shop_moon_full");
      if (full) p.getInventory().setItem(0, StrengthViseTests.donor());
      int slot = full ? 1 : action.equals("shop_moon_slow") ? 8 : 7;
      p.getInventory().setItem(slot, StrengthViseTests.target());
      p.inventoryMenu.broadcastChanges();
      p.level().tickRateManager().setTickRate(full ? 20 : 10);
      scene = action;
      return;
    }
    if (action.equals("shop_moon_confirm")) {
      // Load through the port, then operate from a fixed camera. Use the ordinary
      // preview and confirmation paths so the real server clock drives the shot.
      if (p.level().getBlockEntity(at) instanceof WorkshopBlockEntity be
          && be.formed() && be.kind() == WorkshopKind.STILL && be.layout() == 1 && be.design() == 2) {
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var process = be.process();
        var port = process.donor.isEmpty() ? WorkshopPort.PULL : WorkshopPort.DONOR;
        try {
          p.setShiftKeyDown(false);
          process.use(p, hand, port);
          p.setShiftKeyDown(true);
          process.use(p, hand, port);
        } finally {
          p.setShiftKeyDown(false);
        }
        scene = action;
      }
      return;
    }
    if (action.equals("shop_sanctuary")) {
      var altar = Vec3.atBottomCenterOf(at.above(5));
      RegionalVisualQa.look(p, altar.add(-.32, 2.08, 3.18), altar.add(0, 1.55, 0));
      scene = action;
      return;
    }
    if (at != null && galleryDetail(p, action)) return;
    galleryTemple = false;
    var level = p.level();
    if (action.equals("shop_cinder_confirm")) {
      // Leave the camera fixed while the integrated server previews and confirms the selected roll.
      if (level.getBlockEntity(at) instanceof WorkshopBlockEntity be && be.formed()
          && be.kind() == WorkshopKind.TRANSFER && be.layout() == 1 && be.design() == 0) {
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        try {
          p.setShiftKeyDown(false);
          be.process().use(p, hand, WorkshopPort.PULL);
          p.setShiftKeyDown(true);
          be.process().use(p, hand, WorkshopPort.PULL);
        } finally {
          p.setShiftKeyDown(false);
        }
        scene = action;
      }
      return;
    }
    if (action.equals("shop_temple")) {
      level.removeBlock(at, false);
      for (var cell : BlockPos.betweenClosed(at.offset(-7,0,-7), at.offset(7,7,7)))
        if (!level.getBlockState(cell).isAir())
          level.setBlock(cell.immutable(), Blocks.AIR.defaultBlockState(), 2);
      at = at.above(5);
      WorkshopPattern.build(level, at, Direction.SOUTH, WorkshopKind.SCULK, 1);
    }
    if (action.startsWith("shop_temple") || action.equals("shop_stairs")) {
      var base = Vec3.atBottomCenterOf(at);
      aim = null;
      switch (action) {
        case "shop_temple" -> RegionalVisualQa.look(p, base.add(-3.85,3.45,13.3), base.add(0,-1.94,.35));
        case "shop_temple_pulse" -> RegionalVisualQa.look(p, base.add(.15,1.3,13.6), base.add(0,-1.45,0));
        case "shop_temple_side" -> RegionalVisualQa.look(p, base.add(10.8,7.6,10.9), base.add(0,-1.6,0));
        case "shop_temple_scream", "shop_temple_fault", "shop_temple_sun" -> {
          if (level.getBlockEntity(at) instanceof WorkshopBlockEntity be)
            be.setDesign(action.equals("shop_temple_scream") ? 1 : action.equals("shop_temple_fault") ? 2 : 0);
        }
        case "shop_stairs" -> {
          p.setGameMode(GameType.SURVIVAL);
          p.getInventory().clearContent();
          p.getInventory().setItem(0, StrengthViseTests.target());
          p.getInventory().setItem(1, StrengthViseTests.donor());
          p.getInventory().setItem(2, StrengthViseTests.target());
          p.getInventory().setItem(3, StrengthViseTests.target());
          p.inventoryMenu.broadcastChanges();
          p.giveExperiencePoints(450);
          p.getAbilities().flying = false;
          p.onUpdateAbilities();
          p.setDeltaMovement(Vec3.ZERO);
          p.connection.teleport(base.x, base.y-5, base.z+9.75, 180, -12);
        }
        default -> {
          // Reframe on the landing after the walk. The crosshair must hit with both eye heights.
          boolean sensor = action.equals("shop_temple_pull");
          aim = sensor ? at.east() : at;
          p.setDeltaMovement(Vec3.ZERO);
          // Offset the close view so the cleft in the wall stays visible past the offering.
          if (action.equals("shop_temple_view"))
            p.connection.teleport(base.x - .50, base.y, base.z + 1.78, 196, 6);
          else
            p.connection.teleport(base.x, base.y, base.z + 1.12, sensor ? 225 : 180, sensor ? 36 : 46);
        }
      }
      scene = action;
      return;
    }
    // Revisit the roof seam, hub, opposing pillars and a native sculk reference.
    if (action.equals("shop_roof") || action.equals("shop_axle")
        || action.equals("shop_realms") || action.equals("shop_river") || action.equals("shop_reference")) {
      var center = Vec3.atBottomCenterOf(at);
      switch (action) {
        case "shop_roof" -> RegionalVisualQa.look(p, center.add(-2,7.6,-1.6), center.add(.3,5.1,0));
        case "shop_axle" -> RegionalVisualQa.look(p, center.add(4.5,3.05,2.3), center.add(5,3.2,1));
        case "shop_realms" -> RegionalVisualQa.look(p, center.add(-.35,1.63,3.5), center.add(0,1.94,0));
        case "shop_river" -> RegionalVisualQa.look(p, center.add(-1.38,2.68,1.72), center.add(-1.9,2.02,.02));
        case "shop_reference" -> {
          level.setBlock(at.offset(3,0,1), Blocks.SCULK.defaultBlockState(), 2);
          level.setBlock(at.offset(3,1,1), Blocks.SCULK.defaultBlockState(), 2);
          RegionalVisualQa.look(p, center.add(.6,1.66,4.1), center.add(.52,1.9,0));
        }
      }
      scene = action;
      return;
    }
    if (action.equals("shop_setup") || action.equals("shop_guardian") || action.equals("shop_press")
        || action.equals("shop_cinder")) {
      guardian = action.equals("shop_guardian");
      at = p.blockPosition().above(5);
      for (int x = -12; x <= 12; x++)
        for (int z = -10; z <= 15; z++) {
          level.setBlock(at.offset(x, -1, z), (x % 5 == 0 || z % 5 == 0
              ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS).defaultBlockState(), 2);
          if (z == -6) for (int y = 0; y < 8; y++)
            level.setBlock(at.offset(x, y, z), (x % 4 == 0 ? Blocks.DEEPSLATE_BRICKS
                : y == 2 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState(), 2);
        }
      p.setGameMode(GameType.SURVIVAL);
      var inv = p.getInventory();
      inv.clearContent();
      if (action.equals("shop_cinder")) {
        // Three upgrades and a donor the Forge must refuse after annulment.
        for (int i = 0; i < 7; i++) inv.setItem(i, i % 2 == 0 ? StrengthViseTests.target() : StrengthViseTests.donor());
      } else if (action.equals("shop_press")) {
        for (int i = 0; i < 4; i++) inv.setItem(i, StrengthViseTests.donor());
      } else {
        inv.setItem(0, new ItemStack(Items.LAVA_BUCKET));
        inv.setItem(1, new ItemStack(Items.WATER_BUCKET));
        inv.setItem(2, new ItemStack(AncientAnvilContent.INGOT.get()));
        inv.setItem(3, new ItemStack(Items.COPPER_INGOT));
      }
      if (!action.equals("shop_cinder")) {
        inv.setItem(4, StrengthViseTests.donor());
        inv.setItem(5, StrengthViseTests.target());
        inv.setItem(6, StrengthViseTests.donor());
        inv.setItem(7, new ItemStack(AncientAnvilContent.RUNESTONE_ITEM.get()));
      }
      p.inventoryMenu.broadcastChanges();
    }
    var kind = switch (action) {
      case "shop_setup", "shop_guardian" -> WorkshopKind.FOUNDRY;
      case "shop_still", "shop_press" -> WorkshopKind.STILL;
      case "shop_bath" -> WorkshopKind.BATH;
      case "shop_unveil" -> WorkshopKind.UNVEILER;
      case "shop_cinder", "shop_transfer", "shop_brassworks", "shop_wraith" -> WorkshopKind.TRANSFER;
      case "shop_influence" -> WorkshopKind.INFLUENCE;
      case "shop_sculk" -> WorkshopKind.SCULK;
      case "shop_ring", "shop_cross" -> WorkshopKind.ARRAY;
      default -> null;
    };
    if (kind != null) {
      guardian = action.equals("shop_guardian");
      for (var cell : BlockPos.betweenClosed(at.offset(-7, 0, -4), at.offset(7, 6, 3)))
        if (!level.getBlockState(cell).isAir())
          level.setBlock(cell.immutable(), Blocks.AIR.defaultBlockState(), 2);
      int layout = switch (action) {
        case "shop_ring" -> 2;
        case "shop_cross" -> 11;
        case "shop_guardian", "shop_press", "shop_cinder", "shop_transfer", "shop_brassworks", "shop_wraith", "shop_sculk", "shop_bath", "shop_unveil" -> 1;
        default -> 0;
      };
      var machine = WorkshopPattern.build(level, at, Direction.SOUTH, kind, layout);
      if (action.equals("shop_brassworks") || action.equals("shop_wraith")) {
        machine.setDesign(action.equals("shop_brassworks") ? 1 : 2);
        p.getInventory().setItem(5, StrengthViseTests.target());
        p.getInventory().setItem(6, StrengthViseTests.donor());
        p.inventoryMenu.broadcastChanges();
      }
    }
    if (action.equals("shop_setup")) level.removeBlock(at.offset(-5, 0, 1), false);
    if (action.equals("shop_guardian")) level.removeBlock(at.offset(2, 0, 1), false);
    if (action.equals("shop_press")) level.removeBlock(at.offset(-2, 0, 1), false);
    var base = Vec3.atBottomCenterOf(at);
    var offset = switch (action) {
      case "shop_press_gap" -> new BlockPos(-2, -1, 1);
      case "shop_press_target" -> new BlockPos(0, 0, 1);
      case "shop_press_donor" -> new BlockPos(4, 1, 1);
      case "shop_press_dial" -> new BlockPos(-1, 1, 1);
      case "shop_gap" -> guardian ? new BlockPos(2, -1, 1) : new BlockPos(-5, -1, 1);
      case "shop_hot" -> guardian ? new BlockPos(-4, 0, 0) : new BlockPos(-5, 1, 0);
      case "shop_cold" -> guardian ? new BlockPos(3, 0, 1) : new BlockPos(5, 1, 0);
      case "shop_crucible" -> BlockPos.ZERO;
      case "shop_result" -> new BlockPos(3, 1, 1);
      case "shop_target" -> BlockPos.ZERO;
      case "shop_left" -> guardian ? new BlockPos(-4, 1, 0) : new BlockPos(-2, 1, 1);
      case "shop_right" -> guardian ? new BlockPos(4, 1, 1) : new BlockPos(2, 1, 1);
      case "shop_donor" -> new BlockPos(4, 1, 0);
      case "shop_cup" -> new BlockPos(-3, 1, 0);
      case "shop_transfer_pull" -> level.getBlockEntity(at) instanceof WorkshopBlockEntity forge
          && forge.design() == 0 ? new BlockPos(1,1,0) : new BlockPos(1,1,1);
      case "shop_pull" -> new BlockPos(1,1,1);
      default -> null;
    };
    if (offset != null) {
      aim = at.offset(offset);
      var target = Vec3.atCenterOf(aim);
      p.getAbilities().flying = false;
      p.onUpdateAbilities();
      p.setDeltaMovement(Vec3.ZERO);
      // Aim at the cap standing and the right side of the chain link when crouched.
      float pitch = switch (action) {
        case "shop_transfer_pull" -> 0;
        case "shop_crucible" -> 22;
        case "shop_result" -> 9;
        case "shop_press_donor" -> 4;
        default -> offset.getY() < 0 ? 31 : offset.getY() == 0 ? 24 : 1;
      };
      double x = target.x + (action.equals("shop_crucible") ? 4.0 : action.equals("shop_pull") ? 2.5 : 0) / 16.0;
      p.connection.teleport(x, at.getY(), target.z + 2.7, 180, pitch);
    } else {
      aim = null;
      if (action.equals("shop_casting") || action.equals("shop_guardian"))
        RegionalVisualQa.look(p, base.add(-1.4, 4.65, 6.05), base.add(0, 2.25, -.3));
      else if (action.equals("shop_wide") || kind == WorkshopKind.FOUNDRY)
        RegionalVisualQa.look(p, base.add(.45, 3.6, 6.45), base.add(0, 1.45, 0));
      else if (action.equals("shop_press") || action.equals("shop_press_view"))
        RegionalVisualQa.look(p, base.add(-.55, 4.25, 6.18), base.add(1.94, 2.75, 0));
      else if (kind == WorkshopKind.STILL || action.equals("shop_column"))
        RegionalVisualQa.look(p, base.add(.7, 3.45, 6.25), base.add(2, 2.9, 0));
      else if (kind == WorkshopKind.ARRAY)
        RegionalVisualQa.look(p, base.add(-1, 6.0, 2.3), base.add(0, .25, 0));
      else if (action.equals("shop_spill"))
        RegionalVisualQa.look(p, base.add(-1.4, 3, 4.8), base.add(-1, 2, 0));
      else if (action.equals("shop_nozzle"))
        RegionalVisualQa.look(p, base.add(-1.1, 2.15, 2.9), base.add(.25, 1.55, 0));
      else
        RegionalVisualQa.look(p, base.add(-2.2, 3.55, 4.4),
            base.add(kind == WorkshopKind.TRANSFER ? -1 : 0, 1.35, -.4));
    }
    scene = action;
  }

  static void observe(Minecraft mc, JsonObject state) {
    if ("graft_place".equals(scene) && mc.player != null) {
      state.addProperty("graftPlacement", mc.hitResult instanceof BlockHitResult hit
          && hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(at.south().below())
          && hit.getDirection() == Direction.UP);
    }
    if ("bell_place".equals(scene) && mc.player != null) {
      state.addProperty("bellPlacement", mc.hitResult instanceof BlockHitResult hit
          && hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(at.south(2).below())
          && hit.getDirection() == Direction.UP);
    }
    if (at == null || mc.level == null || mc.player == null
        || !(mc.level.getBlockEntity(galleryTemple ? at.above(5) : at) instanceof WorkshopBlockEntity be)) return;
    var p = be.process();
    if (be.kind() == WorkshopKind.GRAFTING) {
      var hand = mc.player.getMainHandItem();
      state.addProperty("shopFrozen", mc.level.tickRateManager().isFrozen());
      state.addProperty("graftStance", mc.player.onGround() && !mc.player.isSpectator() && !mc.player.isCreative()
          && mc.player.position().distanceToSqr(Vec3.atBottomCenterOf(at).add(GraftingModel.CENTER_X/16.,0,60./16)) < .000001);
      if (mc.hitResult != null)
        state.addProperty("graftDistance", mc.hitResult.getLocation().distanceTo(mc.player.getEyePosition()));
      state.add("graftHand", ARCHIVE_JSON.toJsonTree(ArtifactModifiers.read(hand)));
      state.add("graftTarget", ARCHIVE_JSON.toJsonTree(ArtifactModifiers.read(p.target)));
      state.add("graftDonor", ARCHIVE_JSON.toJsonTree(ArtifactModifiers.read(p.donor)));
      state.addProperty("graftItem", String.valueOf(ComponentWork.find(hand)));
      state.addProperty("graftSeed", ComponentWork.recovered(hand).getLongOr("Seed", -1L));
      state.addProperty("graftActions", ComponentWork.state(hand).getIntOr("Actions", 0));
      state.addProperty("graftQuality", ArtifactQuality.score(hand));
    }
    if (be.kind() == WorkshopKind.BELL) {
      if (!p.target.isEmpty()) {
        var model = new ItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(model, p.target, ItemDisplayContext.FIXED, mc.level, null, 0);
        var seat = BellRenderer.Seat.of(p.target, model);
        state.addProperty("bellSeat", seat.name());
        if (seat != BellRenderer.Seat.ORIGINAL) {
          double angle = Math.toRadians(40);
          state.addProperty("bellBottom", seat.y + 16 * CinderstampSeat.generatedEdge(model) * Math.cos(angle)
              - .5 * Math.sin(angle));
        }
      }
      state.addProperty("bellFrozen", mc.level.tickRateManager().isFrozen());
      state.addProperty("bellFacing", be.front().name());
      state.addProperty("bellDuration", p.duration);
      state.addProperty("bellTargetRolls", ArtifactModifiers.read(p.target).size());
      state.addProperty("bellHandRolls", ArtifactModifiers.read(mc.player.getMainHandItem()).size());
    }
    if (scene != null && scene.startsWith("treatment_")) {
      var tip = p.target.isEmpty() ? mc.player.getMainHandItem() : p.target;
      state.addProperty("shopFrozen", mc.level.tickRateManager().isFrozen());
      state.addProperty("shopQuality", ArtifactQuality.score(tip));
      state.addProperty("shopOffers", ComponentWork.offers(tip).size());
      state.addProperty("shopLocked", !ComponentWork.locked(tip).isEmpty());
      if (be.kind() == WorkshopKind.UNVEILER) {
        state.add("shopArchiveRolls", ARCHIVE_JSON.toJsonTree(ArtifactModifiers.read(tip)));
        state.add("shopArchiveOffers", ARCHIVE_JSON.toJsonTree(ComponentWork.offers(tip)));
        state.addProperty("shopLockId", ComponentWork.locked(tip));
        state.addProperty("shopActions", ComponentWork.state(tip).getIntOr("Actions", 0));
        state.addProperty("shopAmount", tip.getCount());
        state.addProperty("shopRevealAfterLock", UnveilingDesigns.revealAfterLock(be));
      }
    }
    if (scene != null && scene.startsWith("rw_")) {
      var hand = mc.player.getMainHandItem();
      var swing = mc.player.getCurrentSwing();
      if (swing != null && swing != lastSwing) swings++;
      lastSwing = swing;
      state.addProperty("shopSwings", swings);
      state.addProperty("shopFrozen", mc.level.tickRateManager().isFrozen());
      var part = p.target.isEmpty() ? hand : p.target;
      if (be.kind() == WorkshopKind.INFLUENCE) {
        state.addProperty("realmItem", BuiltInRegistries.ITEM.getKey(part.getItem()).getPath());
        state.addProperty("realmCount", part.getCount());
        state.addProperty("realmLift", WorkshopRenderer.offeringLift(be));
        state.add("realmRolls", ARCHIVE_JSON.toJsonTree(ArtifactModifiers.read(part)));
      }
      state.addProperty("shopInfluence", ComponentInfluences.current(part).name());
      state.addProperty("shopActions", ComponentWork.state(part).getIntOr("Actions", 0));
      if (bank != null && mc.level.getBlockEntity(bank) instanceof AncientAnvilBlockEntity anvil) {
        state.addProperty("shopBank", anvil.storedExperience());
        state.addProperty("shopRod", hand.is(RunicContent.ROD.get()));
        state.addProperty("shopBound", RunicLink.read(hand).bound());
        state.addProperty("shopBankHit", mc.hitResult instanceof BlockHitResult hit
            && hit.getType() == HitResult.Type.BLOCK && bank.equals(AnvilWork.core(mc.level, hit.getBlockPos())));
        var orbs = mc.level.getEntitiesOfClass(ExperienceOrb.class, new AABB(at).inflate(2,0,2).expandTowards(0,1,0));
        state.addProperty("shopLoose", orbs.stream().mapToInt(ExperienceOrb::getValue).sum());
      }
    }
    if (guardian) {
      var hand = mc.player.getMainHandItem();
      var inv = mc.player.getInventory();
      state.addProperty("wyrmHand", BuiltInRegistries.ITEM.getKey(hand.getItem()).toString());
      state.addProperty("wyrmCount", hand.getCount());
      state.addProperty("wyrmFrozen", mc.level.tickRateManager().isFrozen());
      var renderer = mc.getBlockEntityRenderDispatcher().getRenderer(be);
      if (renderer != null) {
        state.addProperty("wyrmClock", mc.level.getGameTime());
        state.addProperty("wyrmController", System.identityHashCode(be));
        state.addProperty("wyrmRenderer", System.identityHashCode(renderer));
        state.addProperty("wyrmVisible", mc.gameRenderer.mainCamera().getCullFrustum()
            .isVisible(renderer.getRenderBoundingBox(be)));
      }
      state.addProperty("wyrmHeat", p.heat);
      state.addProperty("wyrmChill", p.chill);
      state.addProperty("wyrmFinished", p.finished());
      state.addProperty("wyrmColdEmpty", p.cold.isEmpty());
      state.addProperty("wyrmSpent", p.cold.is(Items.BUCKET));
      state.addProperty("wyrmConnectors", inv.countItem(ForgedFittings.item(3)));
      state.addProperty("wyrmBuckets", inv.countItem(Items.BUCKET));
      state.addProperty("wyrmWater", inv.countItem(Items.WATER_BUCKET));
      state.addProperty("wyrmLava", inv.countItem(Items.LAVA_BUCKET));
    }
    state.addProperty("shopScene", scene);
    state.addProperty("shopTps", mc.level.tickRateManager().tickrate());
    state.addProperty("shopHudHidden", mc.gui.hud.isHidden());
    state.addProperty("shopXP", AnvilExperience.available(mc.player));
    state.addProperty("shopAltitude", mc.player.getY() - at.getY());
    state.addProperty("shopAtBed", mc.player.onGround() && Math.abs(mc.player.getY()-at.getY()) < .01
        && Math.abs(mc.player.getZ()-at.getZ()-.5) < 1.54);
    state.addProperty("shopSummit", mc.player.onGround() && Math.abs(mc.player.getY() - at.getY()) < .01);
    state.addProperty("shopCorrupt", ComponentWork.corrupted(p.target));
    state.addProperty("shopCollected", ComponentWork.corrupted(mc.player.getMainHandItem()));
    state.addProperty("shopKind", be.kind().name());
    state.addProperty("shopFormed", be.formed());
    state.addProperty("shopLayout", be.layout());
    state.addProperty("shopDesign", be.design());
    state.addProperty("shopPhase", p.phase);
    state.addProperty("shopTicks", p.ticks);
    state.addProperty("shopTank", p.fluid);
    state.addProperty("shopChoice", p.choice);
    state.addProperty("shopSneak", mc.player.isShiftKeyDown());
    if (mc.hitResult instanceof BlockHitResult block)
      state.addProperty("shopPick", block.getType() + " " + block.getBlockPos().subtract(at).toShortString());
    boolean aimed = false;
    if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
        && (hit.getBlockPos().equals(aim) || be.kind() == WorkshopKind.BELL || be.kind() == WorkshopKind.GRAFTING)) {
      // Standalone controls span several cells. Check the block the crosshair actually hit.
      var control = WorkshopTests.aimedControl(be, hit);
      state.addProperty("shopControl", control.name());
      aimed = (be.kind() != WorkshopKind.BELL && be.kind() != WorkshopKind.GRAFTING) || control != WorkshopPort.FRAME;
    }
    state.addProperty("shopClear", mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.MISS);
    state.addProperty("shopHit", aimed);
    state.addProperty("shopHot", p.hot.is(Items.LAVA_BUCKET));
    state.addProperty("shopCold", p.cold.is(Items.WATER_BUCKET));
    state.addProperty("shopTarget", !p.target.isEmpty());
    if (be.kind() == WorkshopKind.ARRAY) {
      state.addProperty("shopTool", ArchaeologyContent.role(p.target));
      state.addProperty("shopWear", p.target.getDamageValue());
      state.addProperty("shopDuration", p.duration);
      if (SpindlePose.appliesTo(be.kind(), be.layout(), be.design())) {
        state.addProperty("shopCocoon", p.cocoon);
        state.addProperty("shopShells", mc.level.getEntitiesOfClass(SpindleCocoon.class, bed()).size());
        state.addProperty("shopAimShell", mc.hitResult instanceof EntityHitResult hit
            && hit.getEntity() instanceof SpindleCocoon);
        var drops = mc.level.getEntitiesOfClass(ItemEntity.class, bed(), WorkshopVisualQa::repairDrop);
        state.addProperty("shopDrops", drops.size());
        if (drops.size() == 1) {
          var drop = drops.getFirst().getItem();
          state.addProperty("shopDropTool", ArchaeologyContent.role(drop));
          state.addProperty("shopDropWear", drop.getDamageValue());
          state.addProperty("shopDropCount", drop.getCount());
        }
      }
    }
    state.addProperty("shopDonor", !p.donor.isEmpty());
    state.addProperty("shopHandEmpty", mc.player.getMainHandItem().isEmpty());
    var held = ArtifactModifiers.read(mc.player.getMainHandItem());
    if (!held.isEmpty()) state.addProperty("shopHandGrade", held.getFirst().scaling().name());
    state.addProperty("shopConnector", mc.player.getMainHandItem().is(ForgedFittings.item(3)));
    var rolls = ArtifactModifiers.read(p.target);
    if (be.kind() == WorkshopKind.TRANSFER || be.kind() == WorkshopKind.GRAFTING) {
      var hand = mc.player.getMainHandItem();
      state.addProperty("shopTargetCount", p.target.getCount());
      state.addProperty("shopDonorCount", p.donor.getCount());
      state.addProperty("shopRolls", rolls.size());
      state.addProperty("shopHandCount", hand.getCount());
      state.addProperty("shopHandRolls", ArtifactModifiers.read(hand).size());
    }
    if (be.kind() == WorkshopKind.STILL && be.layout() == 1 && be.design() == 2) {
      var renderer = mc.getBlockEntityRenderDispatcher().getRenderer(be);
      if (renderer != null) {
        state.addProperty("moonController", System.identityHashCode(be));
        state.addProperty("moonRenderer", System.identityHashCode(renderer));
        state.addProperty("moonVisible", mc.gameRenderer.mainCamera().getCullFrustum()
            .isVisible(renderer.getRenderBoundingBox(be)));
      }
      var tip = p.target.isEmpty() ? held : rolls;
      if (tip.size() > 1) state.addProperty("moonSecondGrade", tip.get(1).scaling().name());
    }
    if (!rolls.isEmpty()) {
      state.addProperty("shopGrade", rolls.getFirst().scaling().name());
      state.addProperty("shopTier", rolls.getFirst().tierRank());
    }
  }
}
