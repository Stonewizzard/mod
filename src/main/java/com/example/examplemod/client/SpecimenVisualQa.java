package com.example.examplemod.client;

import static com.example.examplemod.SpecimenVolume.*;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Disposable native window fixture. Never carves or assigns a study. Every cut uses real input. */
final class SpecimenVisualQa {
  private static volatile BlockPos at;
  private static volatile BlockPos sizes;
  private static volatile int aim = OUTSIDE;
  private static volatile Direction side;
  private static volatile int slot;
  private static volatile int turn;
  private static int inspected;
  private static volatile boolean recovery;
  private static volatile boolean legacy;
  private static volatile boolean moon;
  private static volatile boolean tall;
  private static volatile boolean awarded;
  private static volatile int edgeChecks;
  private static volatile int cruncherId = -1;

  static void dispatch(Minecraft mc, String action) {
    var server = mc.getSingleplayerServer();
    var uuid = mc.player.getUUID();
    server.execute(() -> command(server.getPlayerList().getPlayer(uuid), action));
  }

  static void followStudy(ServerPlayer player, BlockPos origin) {
    at = origin;
    command(player, "specimen_floor");
  }

  private static void command(ServerPlayer p, String action) {
    var level = p.level();
    if (action.startsWith("sizes_")) {
      sizes(p, action);
      return;
    }
    if (action.equals("specimen_fixture")) {
      at = p.blockPosition().above(4);
      for (int x = -6; x <= 6; x++)
        for (int z = -6; z <= 6; z++)
          level.setBlock(at.offset(x, -3, z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
      level.setBlock(at.below(2), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
      level.setBlock(at.below(), AncientAnvilContent.RUNESTONE.get().defaultBlockState(), 3);
      p.setGameMode(GameType.SURVIVAL);
      p.getInventory().clearContent();
      p.getInventory().setItem(0, new ItemStack(ExampleMod.SPECIMEN_ITEM.get()));
      p.getInventory().setItem(1, new ItemStack(ExampleMod.MAGNIFYING_GLASS.get()));
      p.getInventory().setItem(2, new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get()));
      p.getInventory().setItem(3, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));
      p.getInventory().setItem(4, new ItemStack(Items.BRUSH));
      p.getInventory().setItem(5, SpecimenBlockEntity.hardenedSample());
      p.getInventory().setItem(6, SpecimenBlockEntity.hardenedSample());
      p.getInventory().setItem(7, SpecimenBlockEntity.badlandsSample());
      p.containerMenu.broadcastChanges();
    }
    p.getAbilities().mayfly = true;
    p.getAbilities().flying = true;
    p.onUpdateAbilities();
    aim = OUTSIDE;
    switch (action) {
      case "specimen_fixture", "specimen_floor" -> view(p, .53, 1.15, -1.35, .53, 0, .5);
      case "specimen_flat", "specimen_upright", "specimen_diagonal" -> {
        var pose = switch (action) {
          case "specimen_flat" -> Pose.FLAT;
          case "specimen_upright" -> Pose.UPRIGHT;
          default -> Pose.DIAGONAL;
        };
        var crust = pose == Pose.UPRIGHT ? Crust.BADLANDS : Crust.STANDARD;
        p.getInventory().setItem(8, SpecimenTip.sample(0x51deL, 2, crust, pose));
        p.getInventory().setItem(4, new ItemStack(Items.BRUSH));
        p.containerMenu.broadcastChanges();
        view(p, .53, 1.15, -1.35, .53, 0, .5);
      }
      case "tip_detail", "tip_oblique" -> {
        var pose = ((SpecimenBlockEntity) level.getBlockEntity(at)).volume().pose();
        double height = pose == Pose.UPRIGHT ? .34 : .18;
        double pitch = Math.toRadians(pose == Pose.FLAT ? 65 : pose == Pose.UPRIGHT ? 14 : 22);
        double angle = Math.toRadians((pose == Pose.DIAGONAL ? 32 : 0) + (action.equals("tip_oblique") ? -32 : 0));
        double radius = Math.cos(pitch) * 1.42;
        int span = ((SpecimenBlockEntity) level.getBlockEntity(at)).span();
        view(p, span * (.5 + radius * Math.sin(angle)), span * (height + 1.42 * Math.sin(pitch)),
            span * (.5 + radius * Math.cos(angle)), .5 * span, height * span, .5 * span);
      }
      case "tip_pickup" -> {
        // Stand on the actual highest remaining surface, looking straight down while sneaking.
        var s = ((SpecimenBlockEntity) level.getBlockEntity(at)).volume();
        int top = OUTSIDE;
        for (int i = 0; i < CELLS; i++)
          if (s.material(i).relic() && (top == OUTSIDE || y(i) > y(top))) top = i;
        if (top == OUTSIDE) throw new IllegalStateException("No tip for collection");
        int span = ((SpecimenBlockEntity) level.getBlockEntity(at)).span();
        double x = span * (x(top) + .5) / 16, z = span * (z(top) + .5) / 16;
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
        view(p, x, span * (y(top) + 1) / (double)s.height() + p.getEyeHeight(), z, x, 0, z);
      }
      case "specimen_detail" -> view(p, 1.42, 1.36, -.94, .5, .47, .5);
      case "specimen_pickup" -> {
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
        int feet = cruncherId < 0 ? -2 : -1;
        view(p, .53, feet + p.getEyeHeight(), -1.3, .53, .94, .5);
      }
      case "edge_start" -> view(p, 8.5 / 16, 5.5 / 16, -1.1, 8.5 / 16, 5.5 / 16, .5);
      case "edge_front" -> view(p, 5.5 / 16, 8.5 / 16, -.9, 5.5 / 16, 8.5 / 16, 2. / 16);
      case "edge_side" -> view(p, 1.4, 8.5 / 16, -.65, 6. / 16, 8.5 / 16, 2.5 / 16);
      case "edge_check" -> {
        awarded = HammerLesson.earned(p);
        edgeChecks++;
      }
      case "specimen_face" -> view(p, 8.5 / 16, 8.5 / 16, -1.25, 8.5 / 16, 8.5 / 16, .5);
      // Dark red band at the right rim of the same bore. Center the actual hammer preview on clay.
      case "specimen_rim" -> view(p, 12.5 / 16, 7.5 / 16, -.92, 12.5 / 16, 7.5 / 16, .5);
      case "specimen_cruncher", "specimen_ground" -> {
        boolean ground = action.equals("specimen_ground");
        if (level.getEntity(cruncherId) instanceof Cruncher previous) previous.discard();
        int floor = ground ? -1 : -2;
        view(p, -.84, ground ? 1.68 : .77, -3.15, -1.45, ground ? .88 : .1, .5);
        for (int x = -6; x <= 6; x++)
          for (int z = -6; z <= 6; z++)
            if (!ground || x != 0 || z != 0)
              level.setBlock(at.offset(x, floor, z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
        var mob =
            ExampleMod.CRUNCHER
                .get()
                .create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        mob.snapTo(at.getX() - 4.5, at.getY() + floor + 1, at.getZ() + .5, -90, 0);
        level.addFreshEntity(mob);
        cruncherId = mob.getId();
      }
      case "specimen_next" -> {
        var s = ((SpecimenBlockEntity) level.getBlockEntity(at)).volume();
        int best = 0, chosen = OUTSIDE;
        for (var d : Direction.values())
          if (d != Direction.DOWN)
            for (int i = 0; i < CELLS; i++) {
              if (s.material(i).relic() || !s.visibleFrom(i, d)) continue;
              var tool = s.material(i) == Material.DUST ? Tool.BRUSH : Tool.HAMMER;
              var stroke = s.preview(i, d, tool);
              if (stroke.damage() > 0) {
                tool = Tool.DRILL;
                stroke = s.preview(i, d, tool);
              }
              int count = stroke.cells().cardinality();
              if (count > best) {
                chosen = i;
                side = d;
                slot = tool == Tool.BRUSH ? 5 : tool == Tool.DRILL ? 3 : 4;
                best = count;
              }
            }
        if (chosen == OUTSIDE) throw new IllegalStateException("No reachable pixel");
        int span = ((SpecimenBlockEntity) level.getBlockEntity(at)).span();
        double x = span * (x(chosen) + .5) / 16, y = span * (y(chosen) + .5) / s.height();
        double z = span * (z(chosen) + .5) / 16, distance = span + 1;
        view(p, x + distance*side.getStepX(), y + distance*side.getStepY(), z + distance*side.getStepZ(), x,y,z);
        aim = chosen;
      }
    }
  }

  private static void sizes(ServerPlayer p, String action) {
    boolean legacySetup = action.equals("sizes_legacy") || action.equals("sizes_legacy_bronze");
    boolean moonSetup = action.equals("sizes_moonstone") || action.equals("sizes_moon_recover");
    boolean tallSetup = action.equals("sizes_stormglass");
    if (legacySetup || moonSetup || tallSetup || action.equals("sizes_setup") || action.equals("sizes_reef")
        || action.equals("sizes_grounded") || action.equals("sizes_recover")) {
      legacy = legacySetup;
      moon = moonSetup;
      tall = tallSetup;
      recovery = tall || action.equals("sizes_recover") || action.equals("sizes_moon_recover")
          || action.equals("sizes_grounded");
      turn = inspected = 0;
      aim = OUTSIDE;
      sizes = p.blockPosition().above(5);
      for (int x = -14; x <= 14; x++)
        for (int z = -14; z <= 9; z++)
          p.level().setBlockAndUpdate(sizes.offset(x, -1, z), (x % 4 == 0
              ? Blocks.POLISHED_DEEPSLATE : Blocks.STONE_BRICKS).defaultBlockState());
      p.setGameMode(GameType.SURVIVAL);
      var inv = p.getInventory();
      inv.clearContent();
      if (legacy) {
        Pose[] poses = {Pose.FLAT, Pose.UPRIGHT, Pose.DIAGONAL};
        for (int i = 0; i < 6; i++)
          inv.setItem(i, LegacyTipFixture.exposed(poses[i % 3], i < 3 && action.equals("sizes_legacy")));
      } else if (moon || action.equals("sizes_reef") || recovery) {
        if (recovery) {
          inv.setItem(0, tall ? RegionalStudies.tallStormglass()
              : moon ? RegionalStudies.moonstone(3) : RegionalStudies.reef(3));
          inv.setItem(1, new ItemStack(Items.BRUSH));
        } else for (int n = 1; n <= 3; n++)
          inv.setItem(n - 1, moon ? RegionalStudies.moonstone(n) : RegionalStudies.reef(n));
        inv.setItem(3, recovery ? new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get())
            : new ItemStack(Items.IRON_INGOT));
        inv.setItem(4, new ItemStack(Items.BRUSH));
        inv.setItem(5, new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get()));
        inv.setItem(6, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));
        inv.setItem(7, new ItemStack(ExampleMod.MAGNIFYING_GLASS.get()));
      } else {
        inv.setItem(0, new ItemStack(ExampleMod.SPECIMEN_ITEM.get()));
        inv.setItem(1, GeodeItem.sized(RegionalStudies.sample(124, Deposit.WOODED), 2));
        inv.setItem(2, GeodeItem.sized(RegionalStudies.sample(125, Deposit.PLAIN), 3));
        inv.setItem(3, new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get()));
      }
      p.inventoryMenu.broadcastChanges();
    }
    var base = Vec3.atLowerCornerOf(sizes);
    if (legacy && action.startsWith("sizes_legacy_") && !legacySetup) {
      if (action.equals("sizes_legacy_rows")) {
        RegionalVisualQa.look(p, base.add(1.1, 3.6, -2.8), base.add(.5, .15, 1.4));
      } else if (action.equals("sizes_legacy_eye")) {
        var origin = Vec3.atLowerCornerOf(at);
        var pose = SpecimenBlock.study(p.level(), at).volume().pose();
        switch (pose) {
          case FLAT -> RegionalVisualQa.look(p, origin.add(.58, 1.42, -.25),
              origin.add(.53, .18, .35));
          case UPRIGHT -> RegionalVisualQa.look(p, origin.add(.31, .76, -.43),
              origin.add(.53, .47, .47));
          case DIAGONAL -> RegionalVisualQa.look(p, origin.add(.94, .68, -.41),
              origin.add(.47, .22, .53));
          default -> throw new IllegalStateException("Expected exposed tip");
        }
      } else {
        int n = action.charAt(action.length() - 1) - '1';
        at = sizes.offset(2 * (n % 3 - 1), 0, 2 * (n / 3));
        var floor = Vec3.atBottomCenterOf(at);
        RegionalVisualQa.look(p, floor.add(0, 2.5, -.8), floor);
      }
    } else if (action.equals("sizes_grounded")) {
      // Set up once. Further camera commands turn the player without moving their feet.
      at = sizes.offset(2, 0, 0);
      p.getAbilities().flying = p.getAbilities().mayfly = false;
      p.onUpdateAbilities();
      view(p, 23.5 / SIZE, p.getEyeHeight(), -.875, .5, 0, .5);
    } else if (action.equals("sizes_jump")) {
      aim = OUTSIDE;
      p.lookAt(Anchor.EYES, p.getEyePosition().add(0, -.5, 1));
    } else if (action.equals("sizes_contact")) {
      var be = SpecimenBlock.study(p.level(), at);
      if (be == null || !p.onGround() || p.getAbilities().mayfly)
        throw new IllegalStateException("Expected player on floor or rim");
      var hit = PhysicalGeodeRoute.reefContact(p, be);
      if (hit == null) throw new IllegalStateException("No reachable contact at " + p.position());
      aim = be.target(hit);
      side = hit.getDirection();
      slot = switch (PhysicalGeodeRoute.reefTool(be.volume(), aim, side)) {
        case BRUSH -> 5;
        case DRILL -> 6;
        case HAMMER -> 7;
        default -> throw new IllegalStateException("Missing contact");
      };
      p.lookAt(Anchor.EYES, hit.getLocation());
      turn++;
    } else if (action.equals("sizes_moon_contact")) {
      var be = SpecimenBlock.study(p.level(), at);
      if (!moon || be == null) throw new IllegalStateException("Missing live Moonstone");
      var point = PhysicalGeodeRoute.moonstone(be.volume());
      if (point == null) throw new IllegalStateException("No reachable quarter-turn contact");
      int i = point.cell();
      var target = Vec3.atLowerCornerOf(at).add((x(i) + .5) / SIZE, (y(i) + .5) / SIZE, (z(i) + .5) / SIZE);
      RegionalVisualQa.look(p, target.add(0, 4, 0), target);
      aim = i;
      side = Direction.UP;
      slot = 7;
    } else if (action.startsWith("sizes_next")) {
      var be = SpecimenBlock.study(p.level(), at);
      if (be == null) throw new IllegalStateException("Missing live recovery fixture");
      int index = action.endsWith("0") ? 0 : 1;
      var step = (inspected & (1 << index)) == 0 ? PhysicalGeodeRoute.lens(be.volume(), index) : null;
      if (step == null) step = PhysicalGeodeRoute.next(be.volume(), index, index == 0 && !tall);
      else inspected |= 1 << index;
      if (step == null) throw new IllegalStateException("No route to find " + index);
      int i = step.cell();
      side = step.side();
      slot = switch (step.tool()) {
        case BRUSH -> p.getInventory().getItem(4).isEmpty() ? 2 : 5;
        case DRILL -> p.getInventory().getItem(5).isEmpty() ? 4 : 6;
        case LENS -> 8;
        case HAMMER -> 7;
        case NONE -> index == 0 ? 9 : 3;
        default -> throw new IllegalStateException("Unsupported recovery tool");
      };
      var target = Vec3.atLowerCornerOf(at).add((x(i) + .5) / SIZE, (y(i) + .5) / SIZE, (z(i) + .5) / SIZE);
      double stand = step.tool() == Tool.NONE || step.tool() == Tool.LENS ? 1.45 : 3.3;
      RegionalVisualQa.look(p, target.add(stand * side.getStepX(), stand * side.getStepY(),
          stand * side.getStepZ()), target);
      aim = i;
      turn++;
    } else if (action.equals("sizes_rest")) {
      // Ground the player before the native sneak input. Flying would move the camera down.
      var be = SpecimenBlock.study(p.level(), at);
      if (be == null) throw new IllegalStateException("Missing live study to pack");
      var v = be.volume();
      int peak = OUTSIDE;
      for (int i = 0; i < v.limit(); i++)
        if (v.material(i) == Material.ROCK && (peak == OUTSIDE || y(i) > y(peak))) peak = i;
      if (peak == OUTSIDE) throw new IllegalStateException("No intact bed left");
      aim = OUTSIDE;
      p.getAbilities().flying = false;
      p.onUpdateAbilities();
      double x = (x(peak) + .5) / SIZE, z = (z(peak) + .5) / SIZE;
      view(p, x, (y(peak) + 1.0) / SIZE + p.getEyeHeight(), z, x, 0, z);
    } else if (action.equals("sizes_eye") || action.equals("sizes_side") || action.equals("sizes_back")
        || action.equals("sizes_crown") || action.equals("sizes_fan")) {
      var be = SpecimenBlock.study(p.level(), at);
      if (be == null) return;
      var v = be.volume();
      int n = be.span();
      var origin = Vec3.atLowerCornerOf(at);
      var center = origin.add(.5 * n, .45 * be.blocksHigh(), .5 * n);
      if (tall) {
        var eye = switch (action) {
          case "sizes_side" -> origin.add(2.15, 1.15, -.7);
          case "sizes_back" -> origin.add(-.43, 1.4, 2.25);
          case "sizes_crown" -> origin.add(.15, 3.25, -.45);
          default -> origin.add(.35, 1.62, -1.48);
        };
        RegionalVisualQa.look(p, eye, center);
        return;
      }
      if (action.equals("sizes_fan")) {
        for (int i = 0; i < v.limit(); i++) {
          if (!v.visibleFrom(i, Direction.NORTH)) continue;
          if (moon ? !v.preview(i, Direction.NORTH, Tool.HAMMER).changes()
              : v.risingFan(i) != 1 || !v.brushTarget(i, Direction.NORTH)) continue;
          var target = origin.add((x(i) + .5) / SIZE, (y(i) + .5) / SIZE, (z(i) + .5) / SIZE);
          RegionalVisualQa.look(p, target.add(0, 0, -3.7), target);
          return;
        }
        throw new IllegalStateException("No exposed opening target on the near face");
      }
      var eye = switch (action) {
        case "sizes_side" -> origin.add(1.72 * n, 1.02 * n, -.36 * n);
        case "sizes_back" -> origin.add(.05 * n, .78 * n, 1.85 * n);
        case "sizes_crown" -> origin.add(.24 * n, 2.1 * n, -.15 * n);
        default -> origin.add(.34 * n, Math.min(1.62, 1.28 * n), -.84 * n);
      };
      RegionalVisualQa.look(p, eye, center);
    } else if (action.equals("sizes_gallery")) {
      RegionalVisualQa.look(p, base.add(-2.5, 4.0, -6.2), base.add(.6, 1.1, 1));
    } else if (action.equals("sizes_face")) {
      var face = Vec3.atLowerCornerOf(at).add(1.97, 1.97, 0);
      RegionalVisualQa.look(p, face.add(0, 0, -3.5), face);
    } else {
      at = sizes.offset(switch (action) {
        case "sizes_massive" -> 2;
        case "sizes_big" -> -1;
        default -> -3;
      }, 0, 0);
      var floor = Vec3.atBottomCenterOf(at);
      RegionalVisualQa.look(p, floor.add(0, 2.3, -2.5), floor);
    }
  }

  static void edge(Minecraft mc, String action) {
    var server = mc.getSingleplayerServer();
    var uuid = mc.player.getUUID();
    server.execute(() -> command(server.getPlayerList().getPlayer(uuid), action));
  }

  private static void view(
      ServerPlayer p, double x, double y, double z, double tx, double ty, double tz) {
    p.setDeltaMovement(Vec3.ZERO);
    p.connection.teleport(
        at.getX() + x,
        at.getY() + y - p.getEyeHeight(),
        at.getZ() + z,
        (float) Math.toDegrees(Math.atan2(x - tx, tz - z)),
        (float) Math.toDegrees(Math.atan2(y - ty, Math.hypot(x - tx, z - tz))));
  }

  static void observe(Minecraft mc, JsonObject state) {
    if (at == null || mc.level == null || mc.player == null) return;
    state.addProperty("edgeChecks", edgeChecks);
    state.addProperty("edgeAwarded", awarded);
    var held = mc.player.getMainHandItem();
    state.addProperty(
        "coreHeld",
        held.is(ArchaeologyContent.CORE.get())
            && held.getCount() == 1
            && mc.level.getBlockState(at).isAir());
    state.addProperty("tipHeld", held.is(ReconstructionContent.LEFT.get()) && held.getCount() == 1
        && ArtifactQuality.score(held) == 100 && mc.level.getBlockState(at).isAir());
    if (mc.level.getBlockEntity(at) instanceof SpecimenBlockEntity study)
      state.addProperty("sampleHardened", study.volume().hardened());
    if (mc.level.getEntity(cruncherId) instanceof Cruncher mob) {
      state.addProperty("sampleCrunching", mob.isCrunching());
      state.addProperty("sampleBiteTick", mob.biteTime(0));
      state.addProperty("sampleStance", mob.position().subtract(Vec3.atCenterOf(at)).toString());
    }
    if (recovery) {
      state.addProperty("rimGround", mc.player.onGround());
      state.addProperty("rimFlight", mc.player.getAbilities().mayfly || mc.player.getAbilities().flying);
      state.addProperty("rimYaw", mc.player.getYRot());
      state.addProperty("rimX", mc.player.getX() - at.getX());
      state.addProperty("rimY", mc.player.getY() - at.getY());
      state.addProperty("rimZ", mc.player.getZ() - at.getZ());
      if (mc.hitResult instanceof BlockHitResult blockHit)
        state.addProperty("rimDistance", mc.player.getEyePosition().distanceTo(blockHit.getLocation()));
      state.addProperty("reefTurn", turn);
      state.addProperty("geodeCreative", mc.player.isCreative());
      if (held.is(ExampleMod.SPECIMEN_ITEM.get())) {
        var template = tall ? RegionalStudies.tallStormglass() :
            moon ? RegionalStudies.moonstone(3) : RegionalStudies.reef(3);
        state.addProperty("geodeTemplate", ItemStack.matches(held, template));
      }
      state.addProperty("reefLive", mc.level.getBlockEntity(at) instanceof SpecimenBlockEntity);
      state.addProperty("reefSelected", mc.player.getInventory().getSelectedSlot() + 1);
      if (ComponentWork.component(held)) {
        var receipt = ComponentWork.recovered(held);
        state.addProperty("reefReceipt", receipt.getIntOr("FindIndex", -1));
        state.addProperty("reefGeode", receipt.getStringOr("Geode", ""));
        state.addProperty("reefRecoveredSeed", Long.toString(receipt.getLongOr("Seed", 0)));
        state.addProperty("reefQuality", ArtifactQuality.score(held));
      }
    }
    if (legacy && held.is(ExampleMod.SPECIMEN_ITEM.get()))
      state.addProperty("legacyFinish", LegacyTipFixture.finish(held));
    state.addProperty("sampleHeld", held.is(ExampleMod.SPECIMEN_ITEM.get()));
    state.addProperty("sampleRole", ArchaeologyContent.role(held));
    state.addProperty("sampleReady", !mc.player.getCooldowns().isOnCooldown(held));
    state.addProperty("sampleSneak", mc.player.isShiftKeyDown());
    if (mc.hitResult instanceof BlockHitResult hit) {
      state.addProperty("sampleFloor", hit.getBlockPos().equals(at.below()));
      if (mc.level.getBlockEntity(at) instanceof SpecimenBlockEntity be) {
        state.addProperty("sampleSpan", be.span());
        state.addProperty("sampleDeposit", be.volume().deposit().name());
        state.addProperty("sampleWidth", be.volume().width());
        state.addProperty("sampleHeight", be.volume().height());
        state.addProperty("sampleHigh", be.blocksHigh());
        state.addProperty("sampleFinds", be.volume().findCount());
        if (recovery) {
          for (int n = 0; n < be.volume().findCount(); n++) {
            state.addProperty("reefScore" + n, be.volume().score(n));
            state.addProperty("reefClaim" + n, be.volume().claimed(n));
            state.addProperty("reefReady" + n, be.volume().ready(n));
            state.addProperty("reefSeed" + n, Long.toString(be.findSeed(n)));
          }
        }
        state.addProperty("sampleRemote", !hit.getBlockPos().equals(at)
            && SpecimenBlock.study(mc.level, hit.getBlockPos()) == be);
        state.addProperty("sampleCleared", be.volume().cleared());
        state.addProperty("sampleCondition", be.volume().condition());
        state.addProperty("sampleProgress", be.volume().percent());
        int i = be.target(hit);
        state.addProperty("sampleHit", i);
        if (legacy) {
          state.addProperty("legacyPose", be.volume().pose().name());
          state.addProperty("legacyComplete", be.volume().complete());
          if (i != OUTSIDE && be.volume().material(i).relic()) {
            var point = hit.getLocation().subtract(Vec3.atLowerCornerOf(at)).scale(SIZE);
            state.addProperty("legacyArt", be.exposedArt(i, hit.getDirection(), point.x, point.y, point.z));
          }
        }
        if (i != OUTSIDE && (recovery || moon || be.volume().risingFan(i) > 0)) {
          state.addProperty("samplePulse", be.volume().signalPhase(i) >= 0);
          if (recovery && held.is(ExampleMod.MAGNIFYING_GLASS.get())) {
            var sand = be.volume().finishingSand(i, hit.getDirection());
            if (sand != null) state.addProperty("sampleGrains", sand.cardinality());
          }
          state.addProperty("sampleFan", be.volume().risingFan(i));
          state.addProperty("sampleFace", hit.getDirection().name());
          state.addProperty("samplePreview", be.volume().preview(i, hit.getDirection(),
              Tool.of(ArchaeologyContent.role(held))).cells().cardinality());
        }
        if (i != OUTSIDE && held.is(ExampleMod.ARCHAEOLOGY_HAMMER.get())) {
          state.addProperty("edgeFace", hit.getDirection().name());
          state.addProperty("edgeDamage", be.volume().preview(i, hit.getDirection(), Tool.HAMMER).damage());
        }
        state.addProperty("sampleMaterial", be.volume().material(i).name());
        if (i != OUTSIDE && ArchaeologyContent.role(held) == 3) {
          state.addProperty("sampleCompacted", be.volume().compacted(i));
          state.addProperty("hammerRisk", be.volume().preview(i, hit.getDirection(), Tool.HAMMER).damage());
        }
        if (i != OUTSIDE && i == aim && hit.getDirection() == side)
          state.addProperty("sampleSlot", slot);
      }
    }
  }
}
