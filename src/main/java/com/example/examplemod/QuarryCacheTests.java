package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class QuarryCacheTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:quarry_cache_environment"));
    event.registerTest(Identifier.parse("examplemod:quarry_cache"), new QuarryCacheTests(new TestData<>(
        env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
        200, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private QuarryCacheTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override public MapCodec<? extends GameTestInstance> codec() { return MapCodec.unit(this); }
  @Override protected MutableComponent typeDescription() {
    return Component.literal("One sealed quarry find, extra pyramid chart and optional dig");
  }

  private static void check(GameTestHelper h, boolean ok, String why) {
    if (!ok) throw h.assertionException(why);
  }

  @Override public void run(GameTestHelper h) {
    var level = h.getLevel();
    var tables = level.getServer().reloadableRegistries();
    var quarry = tables.getLootTable(ResourceKey.create(
        Registries.LOOT_TABLE, Identifier.parse("examplemod:chests/quarry_cache")));
    var pyramid = tables.getLootTable(ResourceKey.create(
        Registries.LOOT_TABLE, Identifier.parse("minecraft:chests/desert_pyramid")));
    var at = h.absolutePos(new BlockPos(3, 2, 3));
    var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(at))
        .create(LootContextParamSets.CHEST);
    var random = RandomSource.create(0x5ea1L);
    var poses = new HashSet<SpecimenVolume.Pose>();
    for (int i = 0; i < 48; i++) {
      var loot = quarry.getRandomItems(params, random);
      var finds = loot.stream().filter(s -> s.is(ExampleMod.SPECIMEN_ITEM.get())).toList();
      check(h, finds.size() == 1 && loot.stream().anyMatch(s -> s.is(Items.BRUSH)),
          "Keep the expedition brush beside exactly one find");
      var study = finds.getFirst();
      var v = SpecimenBlockEntity.read(study);
      poses.add(v.pose());
      check(h, study.getCount() == 1 && v.crust() == SpecimenVolume.Crust.BADLANDS
              && v.cleared() == 0 && !v.braided() && v.pose() != SpecimenVolume.Pose.CORE
              && ArtifactProfile.sealed(study) && ArtifactProfile.read(study).rarity() == 2
              && !ArtifactModifiers.read(study).isEmpty(), "Seal a Rare, openable tip at origin");
    }
    check(h, poses.size() == 3, "Use all three poses");

    var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
    var wooded = biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.WOODED_BADLANDS);
    var eroded = biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.ERODED_BADLANDS);
    var braid = QuarryCacheLoot.study(RandomSource.create(23), QuarryCacheLoot.cover(wooded, true));
    check(h, QuarryCacheLoot.cover(wooded, false) == SpecimenVolume.Deposit.PLAIN
        && QuarryCacheLoot.cover(eroded, false) == SpecimenVolume.Deposit.ERODED
        && QuarryCacheLoot.cover(eroded, true) == SpecimenVolume.Deposit.ERODED
        && SpecimenBlockEntity.read(braid).braided() && ArtifactProfile.sealed(braid)
        && ArtifactProfile.read(braid).rarity() == 2, "Gate a wooded lock on its revival route");

    int charts = 0, coexist = 0, direct = 0;
    for (int i = 0; i < 800; i++) {
      // Distinct chest positions. Only this loaded test column is sampled for the quarry above.
      var pos = at.offset(i % 40, 0, i / 40);
      var chestParams = new LootParams.Builder(level)
          .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).create(LootContextParamSets.CHEST);
      var loot = pyramid.getRandomItems(chestParams, random);
      int maps = (int) loot.stream().filter(s -> s.is(SurveyContent.CHART.get())).count();
      int samples = (int) loot.stream().filter(s -> s.is(ExampleMod.SPECIMEN_ITEM.get())).count();
      check(h, maps <= 1 && samples <= 1 && loot.size() > maps + samples, "Keep normal pyramid loot");
      check(h, (maps == 1) == QuarryCacheLoot.chartAt(level.getSeed(), pos), "Stable chart at chest origin");
      charts += maps;
      direct += samples;
      coexist += samples * maps;
    }
    check(h, charts > 45 && charts < 160 && direct > 40 && direct < 130 && coexist > 0,
        "Independent pyramid rolls " + charts + "/" + direct + "/" + coexist);

    var control = RandomSource.create(42);
    var untouched = RandomSource.create(42);
    var extra = new ObjectArrayList<ItemStack>();
    extra.add(new ItemStack(AncientAnvilContent.SCRAP_ITEM.get()));
    extra.add(new ItemStack(ExampleMod.CRUNCHER_EGG_ITEM.get()));
    QuarryCacheLoot.extraDig(extra, control, false);
    check(h, control.nextLong() == untouched.nextLong() && extra.size() == 2, "Disabled option is inert");
    for (int i = 0; i < 1000; i++) QuarryCacheLoot.extraDig(extra, control, true);
    check(h, extra.size() > 24 && extra.size() < 78 && extra.get(1).is(ExampleMod.CRUNCHER_EGG_ITEM.get())
        && extra.subList(2, extra.size()).stream().allMatch(s -> ArtifactProfile.sealed(s)
            && SpecimenBlockEntity.read(s).deposit() == SpecimenVolume.Deposit.DESERT),
        "Worlds without Badlands can opt into extra unlocked finds without a biome query");
    ExampleMod.LOGGER.info("Survey chest audit, 800 rolls = {} charts, {} tips, {} together. Extra digs = {}/1000",
        charts, direct, coexist, extra.size() - 2);
    h.succeed();
  }
}
