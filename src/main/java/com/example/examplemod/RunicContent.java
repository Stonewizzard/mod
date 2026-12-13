package com.example.examplemod;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

public final class RunicContent {
  public static final DeferredItem<LinkingRodItem> ROD =
      ExampleMod.ITEMS.registerItem("linking_rod", LinkingRodItem::new, p -> p.stacksTo(1));
  public static final DeferredBlock<LapisMillBlock> MILL = ExampleMod.BLOCKS.registerBlock(
      "lapis_mill", LapisMillBlock::new, p -> p.strength(3.5F, 6).sound(SoundType.DEEPSLATE_BRICKS).noOcclusion());
  public static final DeferredBlock<GrindingStoneBlock> STONE = ExampleMod.BLOCKS.registerBlock(
      "grinding_stone", GrindingStoneBlock::new, p -> p.strength(3.5F, 6).sound(SoundType.DEEPSLATE_BRICKS).noOcclusion());
  public static final DeferredItem<BlockItem> MILL_ITEM =
      ExampleMod.ITEMS.registerSimpleBlockItem("lapis_mill", MILL);
  public static final DeferredItem<BlockItem> STONE_ITEM =
      ExampleMod.ITEMS.registerSimpleBlockItem("grinding_stone", STONE);
  public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LapisMillBlockEntity>>
      MILL_ENTITY = ExampleMod.BLOCK_ENTITIES.register("lapis_mill",
          () -> new BlockEntityType<>(LapisMillBlockEntity::new, MILL.get()));

  public static void register() {}
  private RunicContent() {}
}
