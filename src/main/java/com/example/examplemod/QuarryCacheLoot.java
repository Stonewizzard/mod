package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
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
    var random = context.getRandom();
    var study = level.getBiome(at).is(Biomes.ERODED_BADLANDS)
        ? RegionalStudies.sample(random.nextLong(), SpecimenVolume.Deposit.ERODED, 2)
        : banded(random, 2);
    loot.add(study);
    return loot;
  }

  static ItemStack banded(RandomSource random, int rarity) {
    var pose = switch (random.nextInt(3)) {
      case 0 -> SpecimenVolume.Pose.FLAT;
      case 1 -> SpecimenVolume.Pose.UPRIGHT;
      default -> SpecimenVolume.Pose.DIAGONAL;
    };
    var study = SpecimenTip.sample(random.nextLong(), rarity, SpecimenVolume.Crust.BADLANDS, pose);
    study.set(DataComponents.ITEM_NAME, Component.translatable("item.examplemod.sealed_field_study"));
    return study;
  }

  // A separate position roll cannot change the old pyramid roll, sample seed or loot shuffle RNG.
  static boolean chartAt(long seed, BlockPos chest) {
    return RandomSource.create(seed ^ chest.asLong() * 0x9e3779b97f4a7c15L ^ 0x41746c6173L).nextInt(8) == 0;
  }

  static void extraDig(ObjectArrayList<ItemStack> loot, RandomSource random, boolean enabled) {
    if (enabled && random.nextInt(20) == 0)
      loot.add(RegionalStudies.sample(random.nextLong(), SpecimenVolume.Deposit.DESERT, 1));
  }

  @Override
  public MapCodec<? extends IGlobalLootModifier> codec() {
    return CODEC;
  }
}
