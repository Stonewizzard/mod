package com.example.examplemod;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

public final class StrengthViseContent {
  private static final String ID = "strength_vise";
  public static final DeferredBlock<StrengthViseBlock> BLOCK =
      ExampleMod.BLOCKS.registerBlock(ID, StrengthViseBlock::new,
          p -> p.strength(3.5F, 6).sound(SoundType.METAL).noOcclusion());
  public static final DeferredItem<BlockItem> ITEM = ExampleMod.ITEMS.registerSimpleBlockItem(ID, BLOCK);
  public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StrengthViseBlockEntity>> ENTITY =
      ExampleMod.BLOCK_ENTITIES.register(ID, () -> new BlockEntityType<>(StrengthViseBlockEntity::new, BLOCK.get()));

  public static void register() {}

  private StrengthViseContent() {}
}
