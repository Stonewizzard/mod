package com.example.examplemod.client;

import com.example.examplemod.AncientAnvilContent;
import com.example.examplemod.ArchaeologyContent;
import com.example.examplemod.Cindercoil;
import com.example.examplemod.CindercoilContent;
import com.example.examplemod.ExampleMod;
import com.example.examplemod.GeodeShell;
import net.minecraft.core.component.DataComponents;
import com.example.examplemod.RegionalStudies;
import com.example.examplemod.Sapwing;
import com.example.examplemod.SapwingContent;
import com.example.examplemod.SpecimenBlockEntity;
import com.example.examplemod.SpecimenVolume;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Three carried samples. Only native player clicks place them or remove material. */
final class RegionalVisualQa {
  static volatile BlockPos origin, current;

  // Freeze only the QA world's clock at observed milestones. Movement, pulls,
  // cancellation and payment are driven by the normal server entity and player input.
  private static Sapwing sapwing;
  private static Cindercoil coil;
  private static int settled;
  private static volatile int frame, actorId = -1;
  private static boolean sawFungusCooldown;

  static void regionalFrame(net.minecraft.server.MinecraftServer server) {
    if (server.tickRateManager().isFrozen()) return;
    if (coilFrame() || sapwingFrame()) {
      server.tickRateManager().setFrozen(true);
      frame++;
    }
  }

  private static boolean coilFrame() {
    if (coil == null || coil.isRemoved()) return false;
    String phase = coil.slidePhase();
    int hold = coil.contactTicks();
    double x = coil.getX() - (current.getX() + .5);
    return switch (frame) {
      case 0 -> phase.equals("APPROACH") && x >= -2.5;
      case 1 -> phase.equals("IDLE");
      case 2 -> phase.equals("APPROACH") && x >= -1.625;
      case 3 -> hold == 10;
      case 4 -> hold == 35;
      case 5 -> hold == 43;
      case 6 -> phase.equals("RETURN");
      case 7 -> phase.equals("RETURN") && x <= -1.75;
      case 8 -> phase.equals("IDLE") && ++settled >= 6; // Let client interpolation finish.
      default -> false;
    };
  }

  private static boolean sapwingFrame() {
    if (sapwing == null || sapwing.isRemoved()) return false;
    int pull = sapwing.pullTicks();
    String phase = sapwing.flightPhase();
    return switch (frame) {
      case 0 -> pull == 7;
      case 4 -> pull == 4;
      case 1 -> phase.equals("RISE") && pull == 0;
      case 2, 7 -> phase.equals("PERCHED") && sapwing.onGround();
      case 3 -> phase.equals("OUTBOUND") && sapwing.getX() < current.getX() + .95;
      case 5 -> pull == 9;
      case 6 -> pull == 10;
      default -> false;
    };
  }

  private static int batch;
  private static final SpecimenVolume.Deposit[] CHALLENGES =
      java.util.Arrays.stream(SpecimenVolume.Deposit.values()).filter(d -> d.challenge != null)
          .toArray(SpecimenVolume.Deposit[]::new);

  private static void nextBatch(ServerPlayer player) {
    player.setGameMode(GameType.CREATIVE);
    var inv = player.getInventory();
    inv.clearContent();
    for (int n = 0; n < 3; n++) {
      var pos = origin.east(2 - n * 2);
      player.level().removeBlock(pos, false);
      player.level().setBlock(pos.below(), AncientAnvilContent.RUNESTONE.get().defaultBlockState(), 3);
      if (batch * 3 + n < CHALLENGES.length) {
        // This regression uses exact v1 cell addresses. The geode gallery exercises
        // fresh Creative placements, whose new geometry has different contacts.
        inv.setItem(n, RegionalStudies.sample(player.level().getRandom().nextLong(), CHALLENGES[batch * 3 + n]));
      }
    }
    if (batch * 3 + 1 == CHALLENGES.length)
      inv.setItem(1, RegionalStudies.layered(123, SpecimenVolume.Deposit.SHALE,
          GeodeShell.MYCELIAL, GeodeShell.MOSSY));
    inv.setItem(3, new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get()));
    inv.setItem(4, new ItemStack(Items.BRUSH));
    inv.setItem(5, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));
    inv.setItem(7, new ItemStack(Items.IRON_INGOT));
    player.inventoryMenu.broadcastChanges();
    batch = (batch + 1) % ((CHALLENGES.length + 2) / 3);
  }

  static void prepare(ServerPlayer player) {
    batch = 0;
    var level = player.level();
    var pos = player.blockPosition().above(6);
    for (int x = -8; x <= 8; x++) {
      for (int z = -8; z <= 6; z++)
        level.setBlock(pos.offset(x, -2, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
      for (int y = -1; y <= 4; y++)
        level.setBlock(pos.offset(x, y, 4), (x % 4 == 0 ? Blocks.CUT_RED_SANDSTONE
            : y == 1 ? Blocks.CHISELED_SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState(), 3);
    }
    for (int x : new int[] {-3, 0, 3})
      level.setBlock(pos.offset(x, -1, 0), AncientAnvilContent.RUNESTONE.get().defaultBlockState(), 3);
    player.setGameMode(GameType.SURVIVAL);
    var inv = player.getInventory();
    inv.clearContent();
    inv.setItem(0, RegionalStudies.sample(120, SpecimenVolume.Deposit.DESERT));
    inv.setItem(1, RegionalStudies.sample(121, SpecimenVolume.Deposit.ERODED));
    inv.setItem(2, RegionalStudies.sample(122, SpecimenVolume.Deposit.WOODED));
    inv.setItem(3, new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get()));
    inv.setItem(4, new ItemStack(Items.BRUSH));
    inv.setItem(5, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));
    inv.setItem(6, new ItemStack(Items.HANGING_ROOTS, 2));
    player.inventoryMenu.broadcastChanges();
    origin = pos;
    current = pos;
  }

  static void look(ServerPlayer player, Vec3 eye, Vec3 target) {
    player.getAbilities().mayfly = true;
    player.getAbilities().flying = true;
    player.onUpdateAbilities();
    player.setDeltaMovement(Vec3.ZERO);
    var dir = target.subtract(eye);
    player.connection.teleport(eye.x, eye.y - player.getEyeHeight(), eye.z,
        (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)),
        (float) -Math.toDegrees(Math.atan2(dir.y, Math.hypot(dir.x, dir.z))));
  }

  static void command(ServerPlayer player, String action) {
    if (player == null) return;
    if (action.equals("regional_fixture")) prepare(player);
    if (origin == null) return;
    switch (action) {
      case "regional_batch" -> {
        if (batch == 0) for (int x : new int[]{-3, 3}) {
          player.level().removeBlock(origin.east(x), false);
          player.level().removeBlock(origin.east(x).below(), false);
        }
        nextBatch(player);
        return;
      }
      case "regional_offer_west", "regional_offer_east", "regional_offer_clear" -> {
        boolean clear = action.endsWith("_clear");
        boolean east = action.endsWith("_east");
        var hand = net.minecraft.world.InteractionHand.OFF_HAND;
        player.getInventory().setItem(6, clear || east ? ItemStack.EMPTY : new ItemStack(Items.CRIMSON_FUNGUS, 2));
        player.setItemInHand(hand, east ? new ItemStack(Items.CRIMSON_FUNGUS, 2) : ItemStack.EMPTY);
        player.inventoryMenu.broadcastChanges();
        if (clear) {
          player.level().removeBlock(current.west().below(), false);
          player.level().removeBlock(current.east().below(), false);
        } else {
          var target = Vec3.atBottomCenterOf(current).add(0, .71875, .03125);
          // The gallery has already been captured. Free the adjacent pedestal for the
          // player's feet and keep the camera clear of both the specimen and the soil.
          var pedestal = east ? current.east(2) : current.west(2);
          player.level().removeBlock(pedestal, false);
          player.level().removeBlock(pedestal.below(), false);
          look(player, target.add(east ? 2.5 : -2.5, 0, 0), target);
          player.level().setBlockAndUpdate((east ? current.east() : current.west()).below(),
              Blocks.CRIMSON_NYLIUM.defaultBlockState());
        }
        return;
      }
      case "regional_star_legacy" -> {
        // Reuse the native cuts in an old study with no saved arrival.
        var study = (SpecimenBlockEntity) player.level().getBlockEntity(current);
        var item = RegionalStudies.sample(120, SpecimenVolume.Deposit.STARFALL);
        var data = item.get(DataComponents.CUSTOM_DATA).copyTag();
        var volume = data.getCompoundOrEmpty("examplemod:excavation_volume");
        volume.putByteArray("Removed", study.volume().cuts());
        data.put("examplemod:excavation_volume", volume);
        item.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(data));
        player.level().removeBlock(current, false);
        player.getInventory().setItem(2, item);
        player.inventoryMenu.broadcastChanges();
      }
      case "regional_star_block", "regional_star_clear" -> {
        var bend = current.offset(1, 2, -1);
        if (action.endsWith("_block")) player.level().setBlockAndUpdate(bend, Blocks.STONE.defaultBlockState());
        else player.level().removeBlock(bend, false);
        return;
      }
      case "regional_star_reset" -> {
        current = origin.west(2);
        player.level().removeBlock(current, false);
        player.getInventory().setItem(2, RegionalStudies.sample(player.level().getRandom().nextLong(), SpecimenVolume.Deposit.STARFALL));
        player.inventoryMenu.broadcastChanges();
      }
      case "regional_brood_reset" -> {
        current = origin;
        player.level().removeBlock(current, false);
        player.getInventory().setItem(1, RegionalStudies.sample(player.level().getRandom().nextLong(), SpecimenVolume.Deposit.BROOD));
        player.inventoryMenu.broadcastChanges();
      }
      case "regional_rosin" -> {
        current = origin;
        player.level().removeBlock(current, false);
        player.getInventory().setItem(1, RegionalStudies.layered(123, SpecimenVolume.Deposit.PETRIFIED,
            GeodeShell.AMBER, GeodeShell.MYCELIAL));
        player.inventoryMenu.broadcastChanges();
      }
      case "regional_bog", "regional_truffle", "regional_saltmarsh", "regional_sundew" -> {
        // Use the same isolated pedestal for all Bog approaches.
        current = origin.north(4);
        player.level().removeBlock(current, false);
        player.level().setBlock(current.below(), AncientAnvilContent.RUNESTONE.get().defaultBlockState(), 3);
        var bog = SpecimenVolume.Deposit.BOG;
        player.getInventory().setItem(1, switch (action) {
          case "regional_bog" -> RegionalStudies.sample(123, bog);
          case "regional_truffle" -> RegionalStudies.layered(123, bog, GeodeShell.MYCELIAL);
          case "regional_sundew" -> RegionalStudies.layered(123, bog,
              GeodeShell.AMBER, GeodeShell.CORAL, GeodeShell.REEDED);
          default -> RegionalStudies.layered(123, bog, GeodeShell.SALT, GeodeShell.REEDED);
        });
        player.inventoryMenu.broadcastChanges();
      }
      case "regional_coil" -> {
        var level = player.level();
        // A level, one-block-wide approach. Keep the caller north of it for both offers.
        for (int i = 1; i <= 3; i++)
          level.setBlockAndUpdate(current.west(i).below(), Blocks.CRIMSON_NYLIUM.defaultBlockState());
        coil = CindercoilContent.CINDERCOIL.get().create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        coil.setPos(Vec3.atBottomCenterOf(current.west(3)));
        level.addFreshEntity(coil);
        frame = settled = 0;
        actorId = coil.getId();
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().setItem(6, new ItemStack(Items.CRIMSON_FUNGUS, 2));
        player.inventoryMenu.broadcastChanges();
      }
      case "regional_coil_done" -> {
        coil.discard();
        coil = null;
        actorId = -1;
        player.level().getServer().tickRateManager().setFrozen(false);
        for (int i = 1; i <= 3; i++) player.level().removeBlock(current.west(i).below(), false);
        player.setGameMode(GameType.CREATIVE);
        player.getInventory().setItem(6, ItemStack.EMPTY);
        player.inventoryMenu.broadcastChanges();
        return;
      }
      case "regional_sapwing", "regional_continuous" -> {
        var level = player.level();
        var log = current.east(2);
        level.setBlockAndUpdate(log, Blocks.OAK_LOG.defaultBlockState());
        sapwing = SapwingContent.SAPWING.get().create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        sapwing.setPos(Vec3.atBottomCenterOf(log.above()));
        level.addFreshEntity(sapwing);
        actorId = sapwing.getId();
        frame = action.equals("regional_continuous") ? -1 : 0;
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().setItem(6, new ItemStack(Items.HONEYCOMB, 2));
        player.inventoryMenu.broadcastChanges();
      }
      case "regional_resume" -> {
        player.level().getServer().tickRateManager().setFrozen(false);
        return;
      }
      case "regional_done" -> {
        sapwing.discard();
        sapwing = null;
        actorId = -1;
        player.level().getServer().tickRateManager().setFrozen(false);
        player.level().removeBlock(current.east(2), false);
        player.setGameMode(GameType.CREATIVE);
        player.getInventory().setItem(6, ItemStack.EMPTY);
        player.inventoryMenu.broadcastChanges();
        return;
      }
      case "regional_amber_reset" -> {
        // Keep the camera and pedestal identical. The player places the second sample.
        current = origin.east(2);
        player.level().removeBlock(current, false);
      }
      case "regional_left" -> current = origin.east(2);
      case "regional_center" -> current = origin;
      case "regional_right" -> current = origin.west(2);
      case "regional_desert" -> current = origin.east(3);
      case "regional_eroded" -> current = origin;
      case "regional_wooded" -> current = origin.west(3);
    }
    if (action.equals("regional_place")) {
      var inv = player.getInventory();
      inv.setItem(0, new ItemStack(ExampleMod.SPECIMEN_ITEM.get()));
      inv.setItem(1, SpecimenBlockEntity.hardenedSample());
      for (var deposit : SpecimenVolume.Deposit.values())
        if (deposit.challenge == null) inv.setItem(2 + deposit.ordinal(), GeodeShell.unopened(deposit));
      inv.setItem(6, new ItemStack(ExampleMod.ANCIENT_GEODE_ITEM.get()));
      inv.setItem(7, new ItemStack(Items.IRON_INGOT));
      inv.setItem(8, new ItemStack(Items.BRUSH));
      player.inventoryMenu.broadcastChanges();
      look(player, Vec3.atCenterOf(origin).add(.1, 1.42, -5.6),
          Vec3.atCenterOf(origin).add(0, -.25, 0));
      return;
    }
    var foot = Vec3.atBottomCenterOf(current);
    int rows = player.level().getBlockEntity(current) instanceof SpecimenBlockEntity be
        ? be.volume().height() : SpecimenVolume.SIZE;
    switch (action) {
      case "regional_coil", "regional_coil_wide" -> look(player, foot.add(-2, 1.92, -2.35), foot.add(-1.45, .4, 0));
      case "regional_coil_aim" -> look(player, foot.add(-1.65, 1.61, -2.15), foot.add(-.5, .71875, .03125));
      case "regional_coil_close" -> look(player, foot.add(-1.34, 1.53, -1.5), foot.add(-.62, .5, 0));
      case "regional_sapwing", "regional_continuous", "regional_sapwing_aim" -> look(player, foot.add(.38, 1.86, -2.15), foot.add(0, .78, 0));
      case "regional_threads" -> look(player, foot.add(.19, 1.81, -1.24), foot.add(0, .97, 0));
      case "regional_close" -> look(player, foot.add(.04, 1.27, -1.12), foot.add(0, 1.05, 0));
      case "regional_wide" -> look(player, foot.add(.94, 2.07, -2.07), foot.add(.91, .89, 0));
      case "regional_trio" -> look(player, Vec3.atCenterOf(origin).add(.05, 1.88, -2.62),
          Vec3.atCenterOf(origin).add(0, -.08, 0));
      case "regional_arc_north" -> look(player, foot.add(-3.6, 3.75, -1.25), foot.add(0, 1.7, -1.25));
      case "regional_arc_west" -> look(player, foot.add(-1.25, 3.75, 3.6), foot.add(-1.25, 1.7, 0));
      case "regional_arc_east" -> look(player, foot.add(1.25, 3.75, -3.6), foot.add(1.25, 1.7, 0));
      case "regional_star_north", "regional_star_west", "regional_star_east" -> {
        double dx = action.endsWith("north") ? .03125 : action.endsWith("west") ? -.21875 : .21875;
        double dz = action.endsWith("north") ? -.21875 : .21875;
        look(player, foot.add(dx, 3.1, dz), foot.add(dx, 0, dz));
      }
      case "regional_stalk" -> look(player, foot.add(-.15625, 3.1, -.15625), foot.add(-.15625, 0, -.15625));
      // Look straight down at the gold approach stripe (9, 12, 3), outside the nest.
      case "regional_brood_stripe" -> look(player, foot.add(.09375, 3.1, -.28125), foot.add(.09375, 0, -.28125));
      // Stay in the gap between samples. Sight either channel or the lip below either exit.
      case "regional_brood_mouth", "regional_brood_mouth_east", "regional_brood_west", "regional_brood_east" -> {
        double height = action.startsWith("regional_brood_mouth") ? .78125 : .71875;
        double side = action.endsWith("_east") ? 1.15 : -1.15;
        look(player, foot.add(side, height, .03125), foot.add(0, height, .03125));
      }
      case "regional_river_west", "regional_river_east", "regional_river_next_west", "regional_river_next_east" -> {
        boolean next = action.startsWith("regional_river_next_");
        double x = action.endsWith("east") ? .34375 : -.34375;
        double z = next ? .09375 : -.40625;
        look(player, foot.add(x, 3.1, z), foot.add(x, 0, z));
      }
      case "regional_cinder_rim", "regional_cinder_floor", "regional_cinder_cooled" -> {
        double x = action.endsWith("rim") ? -.34375 : action.endsWith("floor") ? -.09375 : .34375;
        look(player, foot.add(x, 3.1, .03125), foot.add(x, 0, .03125));
      }
      case "regional_fault_north", "regional_fault_south" -> {
        double offset = action.endsWith("north") ? -.03125 : .03125;
        look(player, foot.add(offset, 3.1, 7 * offset), foot.add(offset, 0, 7 * offset));
      }
      case "regional_lichen_nw", "regional_lichen_ne", "regional_lichen_sw", "regional_lichen_se",
          "regional_lichen_west", "regional_lichen_east" -> {
        int x = action.endsWith("west") ? 3 : action.endsWith("east") ? 11 : action.endsWith("w") ? 2 : 10;
        int z = action.endsWith("st") ? 8 : action.contains("_n") ? 2 : 10;
        var spot = foot.add((x - 7.5) / 16, 0, (z - 7.5) / 16);
        look(player, spot.add(0, 3.1, 0), spot);
      }
      case "regional_fan_n", "regional_fan_s" -> {
        boolean north = action.endsWith("_n");
        var spot = foot.add(north ? -.28125 : .21875, 0, north ? -.40625 : .40625);
        look(player, spot.add(0, 3.1, 0), spot);
      }
      case "regional_resin_w", "regional_resin_e" -> {
        var spot = foot.add(action.endsWith("_w") ? -.28125 : .21875, 0, -.03125);
        look(player, spot.add(0, 3.1, 0), spot);
      }
      case "regional_rosin_high" -> look(player, foot.add(-1.4, 13.5 / 18, -.15625),
          foot.add(0, 13.5 / 18, -.15625));
      case "regional_rosin_low" -> look(player, foot.add(-.15625, 10.5 / 18, -2.23),
          foot.add(-.15625, 10.5 / 18, 0));
      case "regional_rosin_view" -> look(player, foot.add(-1.4, 1.25, -1.85), foot.add(0, .53, 0));
      case "regional_truffle_roof" -> look(player, foot.add(.03125, 3.1, -.40625),
          foot.add(.03125, 0, -.40625));
      case "regional_truffle_west", "regional_truffle_east" -> {
        int side = action.endsWith("west") ? -1 : 1;
        look(player, foot.add(side * 1.8, player.getEyeHeight() - 1, .03125),
            foot.add(side * .5, 8.5 / rows, .03125));
      }
      case "regional_truffle_north", "regional_truffle_south", "regional_truffle_rear_high",
          "regional_truffle_drain", "regional_truffle_drain_high" -> {
        boolean drain = action.startsWith("regional_truffle_drain");
        int side = drain || action.endsWith("north") ? -1 : 1;
        double height = player.getEyeHeight() - (action.endsWith("high") ? 0 : 1);
        // The removed cap still counts towards the grid height. Aim at row 2 on the wall.
        look(player, foot.add(.03125, height, side * 1.8),
            foot.add(.03125, (drain ? 2.5 : 8.5) / rows, side * .5));
      }
      case "regional_top" -> look(player, foot.add(.03125, 3.1, .03125), foot.add(.03125, 0, .03125));
      case "regional_gallery" -> look(player, Vec3.atCenterOf(origin).add(.1, 1.42, -5.6),
          Vec3.atCenterOf(origin).add(0, -.25, 0));
      case "regional_tower" -> look(player, foot.add(-.28125, .59375, -2.23), foot.add(-.28125, .59375, 0));
      // Center the cursor on the north lightning fork at cell (8, 10, 0).
      case "regional_fork" -> look(player, foot.add(.03125, .65625, -2.23), foot.add(.03125, .65625, 0));
      case "regional_lip" -> look(player, foot.add(-.28125, 3.1, -.28125), foot.add(-.28125, 0, -.28125));
      // Floor is one block below the specimen. Sight the north face of (3, 13, 3)
      // through the two-cell recess, allowing clearance under the lip from the stand.
      case "regional_ground", "regional_stand" -> {
        double height = player.getEyeHeight() - (action.equals("regional_ground") ? 1 : 0);
        look(player, foot.add(-.28125, height, -4), foot.add(-.28125, .834, -.3125));
      }
      // Northeast cap, opposite the intact pull. Aim through the air above the low lip.
      case "regional_nick_north" -> look(player, foot.add(.21875, .84375, -2.23), foot.add(.21875, .84375, 0));
      case "regional_nick_east" -> look(player, foot.add(1.15, .84375, -.21875), foot.add(0, .84375, -.21875));
      case "regional_clipped" -> look(player, foot.add(.21875, .59375, -2.23), foot.add(.21875, .59375, 0));
      case "regional_stump" -> look(player, foot.add(.21875, 3.1, -.21875), foot.add(.21875, 0, -.21875));
      case "regional_spores" -> look(player, foot.add(-.21875, .59375, -2.23), foot.add(-.21875, .59375, 0));
      case "regional_face" -> look(player, foot.add(.03125, .59375, -2.23), foot.add(.03125, .59375, 0));
      case "regional_view" -> look(player, foot.add(1.2, 1.97, -2.1), foot.add(0, .48, 0));
      default -> look(player, foot.add(.02, 2.14, -2.25), foot.add(0, -.1, 0));
    }
  }

  private static JsonArray cells(java.util.BitSet mask) {
    var indices = new JsonArray();
    mask.stream().forEach(indices::add);
    return indices;
  }

  static void observe(Minecraft mc, JsonObject state) {
    var at = current;
    if (at == null || mc.level == null || mc.player == null) return;
    if (actorId >= 0 && mc.level.getEntity(actorId) instanceof Sapwing actor) {
      state.addProperty("sapFrame", frame);
      state.addProperty("sapPull", actor.pullTicks());
      state.addProperty("sapFlying", actor.flying());
      state.addProperty("sapX", actor.getX() - at.getX());
      state.addProperty("sapOffhand", mc.player.getOffhandItem().getCount());
      state.addProperty("sapHoney", mc.player.getInventory().getItem(6).getCount());
    }
    if (actorId >= 0 && mc.level.getEntity(actorId) instanceof Cindercoil actor) {
      state.addProperty("coilFrame", frame);
      state.addProperty("coilPhase", actor.slidePhase());
      state.addProperty("coilHold", actor.contactTicks());
      state.addProperty("coilX", actor.getX() - (at.getX() + .5));
      var stack = mc.player.getInventory().getItem(6);
      state.addProperty("coilFungus", stack.is(Items.CRIMSON_FUNGUS) ? stack.getCount() : 0);
    }
    var held = mc.player.getMainHandItem();
    state.addProperty("fieldHeld", held.isEmpty() ? "empty" : held.is(ExampleMod.SPECIMEN_ITEM.get())
        ? "find" : held.is(Items.HANGING_ROOTS) ? "roots" : "tool");
    state.addProperty("fieldModel", String.valueOf(held.get(DataComponents.ITEM_MODEL)));
    state.addProperty("fieldName", held.getHoverName().getString());
    state.addProperty("fieldRole", ArchaeologyContent.role(held));
    state.addProperty("fieldReady", !mc.player.getCooldowns().isOnCooldown(held));
    var hit = mc.hitResult instanceof BlockHitResult result ? result : null;
    state.addProperty("fieldFloor", hit != null && hit.getBlockPos().equals(at.below()));
    if (!(mc.level.getBlockEntity(at) instanceof SpecimenBlockEntity be)) return;
    var v = be.volume();
    boolean brood = v.deposit() == SpecimenVolume.Deposit.BROOD;
    if (brood) {
      var off = mc.player.getOffhandItem();
      state.addProperty("broodMain", held.is(Items.CRIMSON_FUNGUS) ? held.getCount() : 0);
      state.addProperty("broodOff", off.is(Items.CRIMSON_FUNGUS) ? off.getCount() : 0);
      // Remember even a short observed cooldown until the fixture clears the offer.
      var fungus = held.is(Items.CRIMSON_FUNGUS) ? held : off;
      if (!fungus.is(Items.CRIMSON_FUNGUS)) sawFungusCooldown = false;
      else if (mc.player.getCooldowns().isOnCooldown(fungus)) sawFungusCooldown = true;
      state.addProperty("broodCooldown", sawFungusCooldown);
      var lip = off.is(Items.CRIMSON_FUNGUS) ? at.east() : at.west();
      state.addProperty("broodPlantable", mc.level.isEmptyBlock(lip)
          && mc.level.getBlockState(lip.below()).is(Blocks.CRIMSON_NYLIUM));
    }
    if ((brood && v.cleared() == 64) || (actorId >= 0 && v.deposit() == SpecimenVolume.Deposit.AMBER && v.cleared() == 120
        && held.is(Items.HONEYCOMB))) {
      var rock = new java.util.BitSet();
      for (int i = 0; i < SpecimenVolume.CELLS; i++)
        if (v.material(i) == SpecimenVolume.Material.ROCK) rock.set(i);
      state.add(brood ? "broodRock" : "sapRock", cells(rock));
    }
    state.addProperty("fieldVariant", v.deposit().name());
    state.addProperty("fieldPose", v.pose().name());
    state.addProperty("fieldEyeY", Math.round((mc.player.getEyePosition().y - at.getY()) * 100));
    state.addProperty("fieldCuts", v.cleared());
    state.addProperty("fieldCondition", v.condition());
    state.addProperty("fieldLock", v.braided());
    state.addProperty("fieldPull", v.pullReady());
    boolean starfall = v.deposit() == SpecimenVolume.Deposit.STARFALL;
    if (starfall) state.addProperty("starArrival", v.arrival() == null ? "none" : v.arrival().getSerializedName());
    if (starfall) {
      state.addProperty("starBlocked", mc.level.getBlockState(at.offset(1, 2, -1)).is(Blocks.STONE));
      var rock = new java.util.BitSet();
      for (int i = 0; i < SpecimenVolume.CELLS; i++)
        if (v.material(i) == SpecimenVolume.Material.ROCK) rock.set(i);
      state.add("starRock", cells(rock));
    }
    boolean traceCells = starfall || brood || v.deposit() == SpecimenVolume.Deposit.BOG || v.deposit() == SpecimenVolume.Deposit.AMBER;
    if (traceCells) state.add("fieldCutCells", cells(java.util.BitSet.valueOf(v.cuts())));
    if (hit == null || be.target(hit) < 0) return;
    int i = be.target(hit);
    var stroke = v.preview(i, hit.getDirection(), SpecimenVolume.Tool.of(ArchaeologyContent.role(held)));
    state.addProperty("fieldHit", i);
    state.addProperty("fieldFace", hit.getDirection().name());
    if (traceCells) state.add("fieldPreviewCells", cells(stroke.cells()));
    state.addProperty("fieldPreview", stroke.cells().cardinality());
    state.addProperty("fieldRisk", stroke.damage());
  }

  private RegionalVisualQa() {}
}
