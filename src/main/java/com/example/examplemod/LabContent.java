package com.example.examplemod;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

public final class LabContent {
  public static final DeferredBlock<StrataImagerBlock> IMAGER = ExampleMod.BLOCKS.registerBlock(
      "strata_imager", StrataImagerBlock::new, p -> p.strength(2.5F).sound(SoundType.METAL).noOcclusion());
  public static final DeferredItem<BlockItem> IMAGER_ITEM =
      ExampleMod.ITEMS.registerSimpleBlockItem("strata_imager", IMAGER);
  public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StrataImagerBlockEntity>>
      IMAGER_ENTITY = ExampleMod.BLOCK_ENTITIES.register("strata_imager",
          () -> new BlockEntityType<>(StrataImagerBlockEntity::new, IMAGER.get()));

  public static final DeferredBlock<MicroscopeBlock> SCOPE = ExampleMod.BLOCKS.registerBlock(
      "comparison_microscope", MicroscopeBlock::new, p -> p.strength(2.5F).sound(SoundType.METAL).noOcclusion());
  public static final DeferredItem<BlockItem> SCOPE_ITEM =
      ExampleMod.ITEMS.registerSimpleBlockItem("comparison_microscope", SCOPE);
  public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MicroscopeBlockEntity>>
      SCOPE_ENTITY = ExampleMod.BLOCK_ENTITIES.register("comparison_microscope",
          () -> new BlockEntityType<>(MicroscopeBlockEntity::new, SCOPE.get()));

  static void register() {}

  private LabContent() {}
}
