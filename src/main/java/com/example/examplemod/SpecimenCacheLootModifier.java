package com.example.examplemod;

import com.example.examplemod.SpecimenVolume.Crust;
import com.example.examplemod.SpecimenVolume.Pose;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/** An extra field find in a desert pyramid chest. Never inspect or consume an existing artifact. */
public final class SpecimenCacheLootModifier extends LootModifier {
  public static final MapCodec<SpecimenCacheLootModifier> CODEC = RecordCodecBuilder.mapCodec(
      instance -> codecStart(instance).apply(instance, SpecimenCacheLootModifier::new));

  public SpecimenCacheLootModifier(Optional<Holder<LootItemCondition>> condition, int priority) {
    super(condition, priority);
  }

  @Override
  protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
    var origin = context.getOptional(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN);
    if (origin != null && loot.size() < 26 && QuarryCacheLoot.chartAt(
        context.getLevel().getSeed(), net.minecraft.core.BlockPos.containing(origin)))
      loot.add(new ItemStack(SurveyContent.CHART.get()));
    var random = context.getRandom();
    if (random.nextInt(10) != 0) return loot;
    var pose = switch (random.nextInt(3)) {
      case 0 -> Pose.FLAT;
      case 1 -> Pose.UPRIGHT;
      default -> Pose.DIAGONAL;
    };
    var crust = random.nextBoolean() ? Crust.BADLANDS : Crust.STANDARD;
    var find = SpecimenTip.sample(random.nextLong(), 1, crust, pose);
    find.set(DataComponents.ITEM_NAME, Component.translatable("item.examplemod.sealed_field_study"));
    loot.add(find);
    return loot;
  }

  @Override
  public MapCodec<? extends IGlobalLootModifier> codec() {
    return CODEC;
  }
}
