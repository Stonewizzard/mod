package com.example.examplemod;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

public final class WindwellContent {
  public static final DeferredBlock<WindwellBlock> CENTER = ExampleMod.BLOCKS.registerBlock(
      "windwell", WindwellBlock::new, p -> p.strength(3.5F, 6).sound(SoundType.DEEPSLATE_BRICKS).noOcclusion());
  public static final DeferredBlock<WindVentBlock> VENT = ExampleMod.BLOCKS.registerBlock(
      "wind_vent", WindVentBlock::new, p -> p.strength(3.5F, 6).sound(SoundType.DEEPSLATE_BRICKS).noOcclusion());
  public static final DeferredItem<BlockItem> CENTER_ITEM =
      ExampleMod.ITEMS.registerSimpleBlockItem("windwell", CENTER);
  public static final DeferredItem<BlockItem> VENT_ITEM =
      ExampleMod.ITEMS.registerSimpleBlockItem("wind_vent", VENT);
  public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WindwellBlockEntity>>
      ENTITY = ExampleMod.BLOCK_ENTITIES.register("windwell",
          () -> new BlockEntityType<>(WindwellBlockEntity::new, CENTER.get()));

  public static void register() {}
  private WindwellContent() {}
}
