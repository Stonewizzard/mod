package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/** Only the new barrel uses this table. Let vanilla own its one-time unpack and break drops. */
public final class QuarryCacheLoot extends LootModifier {
  public static final MapCodec<QuarryCacheLoot> CODEC = RecordCodecBuilder.mapCodec(
      instance -> codecStart(instance).apply(instance, QuarryCacheLoot::new));

  public QuarryCacheLoot(Optional<Holder<LootItemCondition>> condition, int priority) {
    super(condition, priority);
  }

  @Override
  protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
    var level = context.getLevel();
    var origin = context.getOptional(LootContextParams.ORIGIN);
    if (origin == null) return loot;
    var at = BlockPos.containing(origin);
    if (!level.hasChunkAt(at)) return loot;
    var biome = level.getBiome(at);
    var deposit = cover(biome, biome.is(Biomes.WOODED_BADLANDS) && canRevive(level));
    loot.add(study(context.getRandom(), deposit));
    return loot;
  }

  // A standalone station must never award a lock without the companion and its crafting route.
  static boolean canRevive(ServerLevel level) {
    var fossil = Identifier.parse("examplemod:rootsnout_fossil");
    return level.getGameRules().get(GameRules.MOB_GRIEFING)
        && BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse("examplemod:rootsnout"))
        && BuiltInRegistries.ITEM.containsKey(fossil)
        && level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, fossil)).isPresent();
  }

  static SpecimenVolume.Deposit cover(Holder<Biome> biome, boolean helper) {
    if (biome.is(Biomes.ERODED_BADLANDS)) return SpecimenVolume.Deposit.ERODED;
    if (biome.is(Biomes.WOODED_BADLANDS) && helper) return SpecimenVolume.Deposit.WOODED;
    return SpecimenVolume.Deposit.PLAIN;
  }

  static ItemStack study(RandomSource random, SpecimenVolume.Deposit deposit) {
    var stack = deposit == SpecimenVolume.Deposit.PLAIN ? banded(random, 2)
        : RegionalStudies.sample(random.nextLong(), deposit, 2);
    // Size uses existing seed bits, leaving the cache rate and every subsequent RNG draw intact.
    int roll = (int) (ArtifactProfile.read(stack).seed() >>> 59);
    return roll >= 5 ? stack : GeodeItem.sized(stack, roll == 0 ? 3 : 2);
  }

  static ItemStack banded(RandomSource random, int rarity) {
    var pose = switch (random.nextInt(3)) {
      case 0 -> SpecimenVolume.Pose.FLAT;
      case 1 -> SpecimenVolume.Pose.UPRIGHT;
      default -> SpecimenVolume.Pose.DIAGONAL;
    };
    return SpecimenTip.sample(random.nextLong(), rarity, SpecimenVolume.Crust.BADLANDS, pose);
  }

  // A separate position roll cannot change the old pyramid roll, sample seed or loot shuffle RNG.
  static boolean chartAt(long seed, BlockPos chest) {
    // Include high X bits above the 48-bit legacy random seed.
    long roll = seed ^ chest.asLong() * 0x9e3779b97f4a7c15L ^ 0x41746c6173L;
    return RandomSource.create(roll ^ (roll >>> 32)).nextInt(8) == 0;
  }

  static void extraDig(ObjectArrayList<ItemStack> loot, long artifactSeed) {
    var random = RandomSource.create(artifactSeed ^ 0x526970706c65L);
    if (random.nextInt(20) == 0)
      loot.add(RegionalStudies.sample(random.nextLong(), SpecimenVolume.Deposit.DESERT, 1));
  }

  @Override
  public MapCodec<? extends IGlobalLootModifier> codec() {
    return CODEC;
  }
}
