package com.example.examplemod;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

public final class RootsnoutContent {
  public static final DeferredHolder<EntityType<?>, EntityType<Rootsnout>> ROOTSNOUT =
      ExampleMod.ENTITIES.registerEntityType("rootsnout", Rootsnout::new, MobCategory.CREATURE,
          builder -> builder.sized(1.2F, 2.25F).clientTrackingRange(10));
  public static final DeferredItem<SpawnEggItem> EGG = ExampleMod.ITEMS.registerItem(
      "rootsnout_spawn_egg", p -> new SpawnEggItem(p.spawnEgg(ROOTSNOUT.get())));
  public static final DeferredItem<RootsnoutFossilItem> FOSSIL =
      ExampleMod.ITEMS.registerItem("rootsnout_fossil", RootsnoutFossilItem::new, p -> p.stacksTo(1));

  public static final DeferredBlock<RootsnoutBedBlock> BED = ExampleMod.BLOCKS.registerBlock(
      "planted_moss", RootsnoutBedBlock::new,
      p -> p.strength(.3F).sound(SoundType.MOSS).pushReaction(PushReaction.BLOCK).noLootTable());
  public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RootsnoutBed>> BED_ENTITY =
      ExampleMod.BLOCK_ENTITIES.register("planted_moss",
          () -> new BlockEntityType<>(RootsnoutBed::new, BED.get()));

  static void register() {}
  private RootsnoutContent() {}
}
