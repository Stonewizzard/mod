package com.example.examplemod.client;

import com.example.examplemod.ArtifactModifiers;
import com.example.examplemod.ArtifactProfile;
import com.example.examplemod.ArtifactQuality;
import com.example.examplemod.ReconstructionContent;
import com.example.examplemod.SpecimenBlock;
import com.example.examplemod.SpecimenBlockEntity;
import com.example.examplemod.ExampleMod;
import com.example.examplemod.SurveyChartItem;
import com.example.examplemod.SurveyContent;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Native QA in a seeded default Overworld. Never constructs a station or fills a cache. */
final class StationVisualQa {
  private static volatile BlockPos marker, cache, home;
  private static volatile Direction east;
  private static volatile String biome;
  private static volatile long seed;
  private static volatile boolean departed, unloaded;
  private static volatile boolean stickContact, restored;
  private static volatile int totalTips = -1, droppedTips = -1, remainingCells = -1;
  // Server-only. Keep the identity and cuts across a real ticket release.
  private static SpecimenBlockEntity beforeLeave;
  private static byte[] cuts;
  private static int span;
  private static volatile ItemStack original = ItemStack.EMPTY;
  private static volatile int attempts, landings, footings;

  private static void observeStick(PlayerInteractEvent.RightClickBlock event) {
    if (!(event.getEntity() instanceof ServerPlayer player) || !event.getItemStack().is(Items.STICK)) return;
    var study = SpecimenBlock.study(player.level(), event.getPos());
    if (study != null && study.getBlockPos().equals(home) && study.volume().cleared() == 0)
      stickContact = true;
  }

  private static void prepare(ServerPlayer player) {
    var level = player.level();
    seed = level.getSeed();
    player.setGameMode(GameType.SURVIVAL);
    var inv = player.getInventory();
    inv.clearContent();
    var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(
        Registries.LOOT_TABLE, Identifier.parse("minecraft:chests/desert_pyramid")));
    var rng = RandomSource.create(56);
    for (int i = 0; i < 256; i++) {
      var params = new LootParams.Builder(level)
          .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(player.blockPosition().offset(i % 16, 0, i / 16)))
          .create(LootContextParamSets.CHEST);
      var chart = table.getRandomItems(params, rng).stream().filter(s -> s.is(SurveyContent.CHART.get())).findFirst();
      if (chart.isEmpty()) continue;
      attempts = i + 1;
      inv.setItem(0, chart.get());
      player.inventoryMenu.broadcastChanges();
      break;
    }
    var start = new Vec3(.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0) + 5, .5);
    RegionalVisualQa.look(player, start, start.add(4, -3, 7));
  }

  private static Vec3 at(double x, double y, double z) {
    var south = east.getClockWise();
    return Vec3.atCenterOf(marker).add((x - 3.5) * east.getStepX() + (z - 4.5) * south.getStepX(),
        y - 6.5, (x - 3.5) * east.getStepZ() + (z - 4.5) * south.getStepZ());
  }

  static void command(ServerPlayer player, String action) {
    if (player == null) return;
    if (action.equals("station_fixture")) {
      prepare(player);
      return;
    }
    var level = player.level();
    var region = SurveyChartItem.destination(player.getInventory().getItem(0));
    if (region == null) return;
    if (action.equals("station_region")) {
      var eye = new Vec3(region.getX() + .5, 185, region.getZ() + .5);
      RegionalVisualQa.look(player, eye, eye.add(0, -10, .1));
      return;
    }
    if (action.equals("station_probe")) {
      var found = SurveyChartItem.marker(level, region);
      if (found == null) return;
      for (var dir : Direction.Plane.HORIZONTAL) {
        var pos = found.relative(dir).relative(dir.getClockWise(), 4).below(5);
        if (level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel && barrel.getLootTable() != null) {
          east = dir;
          cache = pos;
          biome = level.getBiome(pos).unwrapKey().orElseThrow().identifier().toString();
          marker = found;
          // Record ground contact and headroom without excavating, repairing or placing a site.
          int floors = 0, clear = 0;
          for (int z = 0; z <= 9; z++) {
            int floor = Math.clamp(6 - z, 0, 3);
            for (int x = 5; x <= 7; x++) {
              var base = BlockPos.containing(at(x + .5, -.5, z + .5));
              if (!level.getBlockState(base).isAir() && level.getFluidState(base).isEmpty()) floors++;
              var step = base.above(floor + 1);
              if (!level.getBlockState(step).isAir() && level.getBlockState(step.above()).isAir()
                  && level.getBlockState(step.above(2)).isAir()) clear++;
            }
          }
          landings = clear;
          footings = floors;
          break;
        }
      }
      return;
    }
    if (marker == null) return;
    switch (action) {
      case "station_pack" -> {
        var inv = player.getInventory();
        // Fill the ordinary backpack before the player tries to quick-move the study.
        for (int slot = 1; slot < 36; slot++) inv.setItem(slot, new ItemStack(Items.STICK, 64));
        inv.setItem(2, new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get()));
        inv.setItem(3, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));
        inv.setItem(4, new ItemStack(Items.BRUSH));
        player.inventoryMenu.broadcastChanges();
      }
      case "station_bench" -> {
        // Keep the generated structure intact. A raised platform has clearance for every cut angle.
        // The test swaps the find into slot 2. Selection packets may still be in flight.
        var find = player.getInventory().getItem(1).copy();
        if (!find.is(ExampleMod.SPECIMEN_ITEM.get()) || !ArtifactProfile.sealed(find))
          throw new IllegalStateException("No sealed station reward in slot 2");
        home = marker.above(16);
        for (int x = -4; x <= 6; x++)
          for (int z = -4; z <= 6; z++)
            level.setBlockAndUpdate(home.offset(x,-3,z), Blocks.STONE_BRICKS.defaultBlockState());
        level.setBlockAndUpdate(home.below(2), Blocks.POLISHED_ANDESITE.defaultBlockState());
        level.setBlockAndUpdate(home.below(), Blocks.POLISHED_ANDESITE.defaultBlockState());
        RegionalVisualQa.current = home;
        NeoForge.EVENT_BUS.addListener(StationVisualQa::observeStick);
        SpecimenVisualQa.followStudy(player, home);
        original = find;
      }
      case "station_leave" -> {
        beforeLeave = SpecimenBlock.study(level, home);
        span = beforeLeave.span();
        cuts = beforeLeave.volume().cuts().clone();
        var eye = Vec3.atCenterOf(home).add(512, 70, 0);
        RegionalVisualQa.look(player, eye, eye.add(0,-1,1));
        departed = true;
      }
      case "station_probe_load" -> {
        if (departed && !level.hasChunkAt(home)) unloaded = true;
      }
      case "station_return" -> {
        var eye = Vec3.atCenterOf(home).add(0,2.4,-2.7);
        RegionalVisualQa.look(player, eye, Vec3.atCenterOf(home));
      }
      case "station_verify_restore" -> {
        var study = SpecimenBlock.study(level, home);
        restored = unloaded && study != null && study != beforeLeave && beforeLeave.isRemoved()
            && study.span() == span && java.util.Arrays.equals(study.volume().cuts(), cuts);
        beforeLeave = null;
      }
      case "station_verify_pickup" -> {
        var tip = ReconstructionContent.LEFT.get();
        int held = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++)
          if (inv.getItem(i).is(tip)) held += inv.getItem(i).getCount();
        droppedTips = level.getEntitiesOfClass(ItemEntity.class, new AABB(home).inflate(8))
            .stream().filter(e -> e.getItem().is(tip)).mapToInt(e -> e.getItem().getCount()).sum();
        totalTips = held + droppedTips;
        int left = 0;
        for (var pos : BlockPos.betweenClosed(home, home.offset(span-1,span-1,span-1)))
          if (!level.isEmptyBlock(pos)) left++;
        remainingCells = left;
      }
      case "station_side" -> {
        var eye = at(13.5, 8, -4);
        var where = BlockPos.containing(eye);
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, where.getX(), where.getZ());
        var raised = new Vec3(eye.x, Math.max(eye.y, ground + 2.5), eye.z);
        RegionalVisualQa.look(player, raised, at(8, 3.8, 2.5));
      }
      case "station_foot" -> {
        RegionalVisualQa.look(player, at(11.55, 2.72, .82), at(6.5, 5.5, .82));
        player.getAbilities().flying = false;
        player.getAbilities().mayfly = false;
        player.onUpdateAbilities();
      }
      case "station_vista" -> RegionalVisualQa.look(player, at(-5, 14, -11), at(6, 4.6, 5));
      case "station_approach" -> RegionalVisualQa.look(player, at(1, 8, -5), at(6, 5.2, 5));
      case "station_stairs" -> RegionalVisualQa.look(player, at(6.5, 5.62, 2.5), at(6.5, 2, 6.5));
      case "station_cache" -> RegionalVisualQa.look(player, at(7.4, 2.6, 8.5), Vec3.atCenterOf(cache));
      case "station_home" -> {
        home = BlockPos.containing(at(6.5, 1.5, 8.5));
        RegionalVisualQa.current = home;
        RegionalVisualQa.look(player, at(7.5, 2.65, 9.45), at(6.5, .96, 8.5));
      }
      case "station_exhibit" -> RegionalVisualQa.look(player, at(7.64, 2.68, 9.62), Vec3.atCenterOf(home));
    }
  }

  static void observe(Minecraft mc, JsonObject state) {
    if (attempts == 0 || mc.player == null || mc.level == null) return;
    var inv = mc.player.getInventory();
    var chart = inv.getItem(0);
    state.addProperty("stationSeed", seed);
    state.addProperty("stationRolls", attempts);
    state.addProperty("stationChart", mc.player.getMainHandItem().is(SurveyContent.CHART.get()));
    state.addProperty("stationReady", !mc.player.getCooldowns().isOnCooldown(chart));
    var fix = SurveyChartItem.destination(chart);
    if (fix != null) state.addProperty("stationFix", fix.toShortString());
    if (marker == null) return;
    state.addProperty("stationMarker", marker.toShortString());
    var delta = mc.player.position().subtract(Vec3.atCenterOf(marker));
    state.addProperty("stationX", 3.5 + delta.x * east.getStepX() + delta.z * east.getStepZ());
    state.addProperty("stationY", 6.5 + delta.y);
    state.addProperty("stationWalking", mc.player.onGround() && !mc.player.getAbilities().mayfly);
    state.addProperty("stationEast", east.getName());
    state.addProperty("stationBiome", biome);
    state.addProperty("stationClear", landings);
    state.addProperty("stationSupported", footings);
    state.addProperty("stationAim", mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(cache));
    state.addProperty("stationSelected", mc.player.getMainHandItem().is(ExampleMod.SPECIMEN_ITEM.get()));
    state.addProperty("stationCursorEmpty", mc.player.containerMenu.getCarried().isEmpty());
    state.addProperty("stationTaken", inv.getItem(1).is(ExampleMod.SPECIMEN_ITEM.get()));
    int occupied = 0, tips = 0;
    for (int i = 0; i < 36; i++) {
      if (!inv.getItem(i).isEmpty()) occupied++;
      if (inv.getItem(i).is(ReconstructionContent.LEFT.get())) tips += inv.getItem(i).getCount();
    }
    state.addProperty("stationOccupied", occupied);
    state.addProperty("stationTips", tips);
    if (!original.isEmpty() && home != null) {
      state.addProperty("stationStick", mc.player.getMainHandItem().is(Items.STICK));
      state.addProperty("stationStickContact", stickContact);
      state.addProperty("stationUnloaded", unloaded);
      state.addProperty("stationRestored", restored);
      state.addProperty("stationTotalTips", totalTips);
      state.addProperty("stationDropped", droppedTips);
      state.addProperty("stationLeft", remainingCells);
      if (mc.level.getBlockEntity(home) instanceof SpecimenBlockEntity placed) {
        state.addProperty("stationCuts", placed.volume().cleared());
        state.addProperty("stationCondition", placed.volume().condition());
        state.addProperty("stationSpan", placed.span());
        state.addProperty("stationComplete", placed.volume().complete());
      }
      var tip = inv.getItem(1);
      if (tip.is(ReconstructionContent.LEFT.get()) && tip.has(DataComponents.CUSTOM_DATA)) {
        var origin = tip.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(ArtifactQuality.RECOVERED);
        var profile = ArtifactProfile.read(original);
        state.addProperty("stationStrokes", origin.getIntOr("Strokes", 0));
        state.addProperty("stationMatches", origin.getLongOr("Seed", 0) == profile.seed()
            && origin.getIntOr("Rarity", -1) == profile.rarity() && ArtifactQuality.score(tip) == 100
            && !ArtifactModifiers.read(tip).isEmpty()
            && ArtifactModifiers.read(tip).equals(ArtifactModifiers.read(original)));
      }
    }
    var menu = mc.player.containerMenu;
    if (menu == mc.player.inventoryMenu || menu.slots.size() != 63) return;
    int studies = 0, brushes = 0;
    for (int i = 0; i < 27; i++) {
      var stack = menu.slots.get(i).getItem();
      if (stack.is(Items.BRUSH)) brushes += stack.getCount();
      if (!stack.is(ExampleMod.SPECIMEN_ITEM.get())) continue;
      studies += stack.getCount();
      state.addProperty("stationSlot", i);
      state.addProperty("stationRare", ArtifactProfile.sealed(stack) && ArtifactProfile.read(stack).rarity() == 2);
    }
    state.addProperty("stationStudies", studies);
    state.addProperty("stationBrushes", brushes);
  }

  private StationVisualQa() {}
}
