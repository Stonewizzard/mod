package com.example.examplemod;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

public final class CastingBenchContent {
  private static final String ID = "casting_bench";
  public static final DeferredBlock<CastingBenchBlock> BLOCK =
      ExampleMod.BLOCKS.registerBlock(ID, CastingBenchBlock::new,
          p -> p.strength(3.5F, 6).sound(SoundType.METAL).noOcclusion());
  public static final DeferredItem<BlockItem> ITEM = ExampleMod.ITEMS.registerSimpleBlockItem(ID, BLOCK);
  public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CastingBenchBlockEntity>> ENTITY =
      ExampleMod.BLOCK_ENTITIES.register(ID, () -> new BlockEntityType<>(CastingBenchBlockEntity::new, BLOCK.get()));

  public static void register() {}

  private CastingBenchContent() {}
}
