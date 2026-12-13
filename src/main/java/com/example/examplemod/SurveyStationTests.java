package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Use the actual pool template in every orientation, including its unopened loot identity. */
public final class SurveyStationTests extends GameTestInstance {
  private static final Identifier STATION = Identifier.parse("examplemod:survey_station");
  private final Rotation rotation;

  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:survey_station_environment"));
    for (var rotation : Rotation.values()) {
      event.registerTest(
          Identifier.parse("examplemod:survey_station_" + rotation.name().toLowerCase(Locale.ROOT)),
          new SurveyStationTests(
              new TestData<>(env, Level.OVERWORLD, STATION, 100, 0, true, rotation,
                  false, 1, 1, false, 0), rotation));
    }
  }

  private SurveyStationTests(TestData<Holder<TestEnvironmentDefinition<?>>> data, Rotation rotation) {
    super(data);
    this.rotation = rotation;
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Survey station approach, rotating stairs and sealed quarry cache");
  }

  @Override
  public void run(GameTestHelper h) {
    if (rotation == Rotation.NONE) findCandidates(h);
    var level = h.getLevel();
    var marker = h.absolutePos(new BlockPos(3, 6, 4));
    var cap = level.getBlockState(marker);
    var band = level.getBlockState(marker.below());
    var beam = level.getBlockState(h.absolutePos(new BlockPos(4, 7, 4)));
    check(h, cap.is(Blocks.CHISELED_RED_SANDSTONE), "Missing marker cap, found " + cap);
    check(h, band.is(BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("waxed_oxidized_cut_copper"))),
        "Missing teal survey band, found " + band);
    check(h, beam.is(Blocks.STRIPPED_DARK_OAK_LOG), "Missing overhanging arm, found " + beam);
    for (int x = 8; x <= 11; x++) {
      for (int z = 0; z < 2; z++) {
        var stair = h.absolutePos(new BlockPos(x, 11 - x, z));
        var state = level.getBlockState(stair);
        check(h, state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                && stair.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING))
                    .equals(h.absolutePos(new BlockPos(x - 1, 11 - x, z)))
                && level.getBlockState(stair.above(1)).isAir()
                && level.getBlockState(stair.above(2)).isAir()
                && level.getBlockState(stair.above(3)).isAir(),
            "The side stairs must climb to the hammer stamp with full clearance");
      }
    }
    for (int z = 0; z <= 9; z++) {
      int floor = Math.clamp(6 - z, 0, 3);
      for (int x = 5; x <= 7; x++) {
        var step = h.absolutePos(new BlockPos(x, floor, z));
        var state = level.getBlockState(step);
        check(h, !state.isAir() && level.getBlockState(step.above()).isAir()
                && level.getBlockState(step.above(2)).isAir(),
            "Provide a three-wide clear approach and two blocks of headroom");
        if (z >= 3 && z <= 5) {
          check(h, state.is(x == 6 ? Blocks.WARPED_STAIRS : Blocks.RED_SANDSTONE_STAIRS)
                  && step.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING))
                      .equals(h.absolutePos(new BlockPos(x, floor, z - 1))),
              "Stairs must descend toward the chamber in each orientation");
        }
      }
    }
    check(h, level.getBlockState(h.absolutePos(new BlockPos(6, 3, 6))).isAir(),
        "Allow a standing player to climb the final half step out of the chamber");
    int barrels = 0;
    for (var relative : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(12, 9, 12)))
      if (level.getBlockState(h.absolutePos(relative)).is(Blocks.BARREL)) barrels++;
    var cache = h.absolutePos(new BlockPos(4, 1, 8));
    check(h, barrels == 1 && level.getBlockEntity(cache) instanceof BarrelBlockEntity
            && cache.relative(level.getBlockState(cache).getValue(BlockStateProperties.FACING))
                .equals(h.absolutePos(new BlockPos(5, 1, 8))),
        "Exactly one barrel must open toward the side passage");
    var key = ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse("examplemod:chests/quarry_cache"));
    var barrel = (BarrelBlockEntity) level.getBlockEntity(cache);
    check(h, key.equals(barrel.getLootTable()), "Leave the cache sealed until discovery");
    var saved = barrel.saveWithFullMetadata(level.registryAccess());
    var loaded = BlockEntity.loadStatic(cache, level.getBlockState(cache), saved, level.registryAccess());
    check(h, loaded instanceof BarrelBlockEntity restored && key.equals(restored.getLootTable())
            && barrel.getLootTableSeed() == restored.getLootTableSeed(),
        "Preserve the unopened cache and its seed through native decoding");

    int finds = 0, brushes = 0;
    for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
      var stack = barrel.getItem(slot);
      if (stack.is(ExampleMod.SPECIMEN_ITEM.get())) {
        check(h, ArtifactProfile.sealed(stack) && ArtifactProfile.read(stack).rarity() == 2,
            "A generated cache must contain a sealed Rare study");
        finds += barrel.removeItemNoUpdate(slot).getCount();
      } else if (stack.is(net.minecraft.world.item.Items.BRUSH)) brushes += stack.getCount();
    }
    check(h, finds == 1 && brushes == 1 && barrel.getLootTable() == null, "Claim the study once");
    var claimed = BlockEntity.loadStatic(cache, level.getBlockState(cache),
        barrel.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
    check(h, claimed instanceof BarrelBlockEntity spent && spent.getLootTable() == null
        && java.util.stream.IntStream.range(0, spent.getContainerSize())
            .noneMatch(i -> spent.getItem(i).is(ExampleMod.SPECIMEN_ITEM.get())),
        "A claimed barrel cannot regenerate a study after reload");

    h.succeed();
  }

  /**
   * Preflight actual placement rings and Overworld noise without generating a single remote chunk.
   * A biome candidate is a reproducible starting point for client QA, not proof of terrain fit.
   */
  private static void findCandidates(GameTestHelper h) {
    var registries = h.getLevel().registryAccess();
    var structure = registries.lookupOrThrow(Registries.STRUCTURE)
        .getOrThrow(ResourceKey.create(Registries.STRUCTURE, STATION));
    check(h, structure.is(TagKey.create(Registries.STRUCTURE, STATION))
            && registries.lookupOrThrow(Registries.TEMPLATE_POOL)
                .get(ResourceKey.create(Registries.TEMPLATE_POOL, STATION)).isPresent(),
        "The chart tag and station pool must be registered");
    var set = registries.lookupOrThrow(Registries.STRUCTURE_SET)
        .getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, STATION)).value();
    var placement = (RandomSpreadStructurePlacement) set.placement();
    check(h, set.structures().size() == 1 && set.structures().getFirst().structure().equals(structure)
            && placement.spacing() == 56 && placement.separation() == 28,
        "Use a dedicated sparse placement set");
    var settings = registries.lookupOrThrow(Registries.NOISE_SETTINGS)
        .getOrThrow(NoiseGeneratorSettings.OVERWORLD).value();
    var noises = registries.lookupOrThrow(Registries.NOISE);
    var biomes = registries.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
        .getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD).value().parameters();
    int hits = 0;
    for (long seed = 20261213; seed < 20261245 && hits < 3; seed++) {
      var sampler = RandomState.create(noises, seed, settings).createClimateSampler(SamplerContext.EMPTY_UNCACHED);
      search:
      for (int ring = 0; ring <= 4; ring++)
        for (int rx = -ring; rx <= ring; rx++)
          for (int rz = -ring; rz <= ring; rz++) {
            if (Math.max(Math.abs(rx), Math.abs(rz)) != ring) continue;
            var chunk = placement.getPotentialStructureChunk(seed, rx * placement.spacing(), rz * placement.spacing());
            int x = chunk.getMinBlockX(), z = chunk.getMinBlockZ();
            var center = biomes.findValue(sampler.sample(x >> 2, 20, z >> 2));
            if (!structure.value().biomes().contains(center)) continue;
            boolean clear = true;
            for (int dx : new int[] {-8, 8})
              for (int dz : new int[] {-8, 8})
                for (int qy : new int[] {17, 25})
                  clear &= structure.value().biomes().contains(
                      biomes.findValue(sampler.sample((x + dx) >> 2, qy, (z + dz) >> 2)));
            if (!clear) continue;
            System.out.println("SURVEY_STATION_CANDIDATE seed=" + seed + " x=" + x + " z=" + z
                + " ring=" + ring + " biome=" + center.unwrapKey().orElseThrow().identifier());
            hits++;
            break search;
          }
    }
    check(h, hits == 3, "Find three viable Badlands biome candidates within four chart rings");
  }

  private static void check(GameTestHelper h, boolean value, String message) {
    if (!value) throw h.assertionException(message);
  }
}
