package com.example.examplemod;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

public final class WorkshopContent {
  static final List<DeferredItem<BlockItem>> ITEMS = new ArrayList<>();
  static final EnumMap<WorkshopKind, DeferredBlock<WorkshopBlock>> RUNES =
      new EnumMap<>(WorkshopKind.class);
  static final DeferredBlock<WorkshopFrameBlock> FRAME = ExampleMod.BLOCKS.registerBlock(
      "formed_workshop_frame", WorkshopFrameBlock::new, p -> material(p).randomTicks());
  static final DeferredBlock<WorkshopFitting> INTAKE = fitting("runic_intake");
  static final DeferredBlock<WorkshopFitting> VALVE = fitting("runic_valve");
  static final DeferredBlock<WorkshopFitting> DIAL = fitting("runic_dial");
  static final DeferredBlock<WorkshopSluice> SLUICE = ExampleMod.BLOCKS.registerBlock(
      "runic_sluice", WorkshopSluice::new, WorkshopContent::material);

  private static BlockBehaviour.Properties material(BlockBehaviour.Properties p) {
    return p.strength(3.5F, 8).noOcclusion().sound(SoundType.METAL).pushReaction(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState().getPistonPushReaction());
  }

  private static DeferredBlock<WorkshopFitting> fitting(String name) {
    var block = ExampleMod.BLOCKS.registerBlock(name, WorkshopFitting::new, WorkshopContent::material);
    ITEMS.add(ExampleMod.ITEMS.registerSimpleBlockItem(name, block));
    return block;
  }

  static {
    ITEMS.add(ExampleMod.ITEMS.registerSimpleBlockItem("runic_sluice", SLUICE));
    for (var kind : WorkshopKind.values()) {
      var rune = ExampleMod.BLOCKS.registerBlock(kind.id, p -> new WorkshopBlock(kind, p),
          p -> material(p).lightLevel(s -> s.getValue(WorkshopBlock.FORMED) ? 8 : 0));
      RUNES.put(kind, rune);
      ITEMS.add(ExampleMod.ITEMS.registerSimpleBlockItem(kind.id, rune));
    }
  }

  public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WorkshopBlockEntity>> ENTITY =
      ExampleMod.BLOCK_ENTITIES.register("runic_workshop", () ->
          new BlockEntityType<>(WorkshopBlockEntity::new,
              RUNES.values().stream().map(r -> r.get()).toArray(Block[]::new)));

  static void register() {}

  private WorkshopContent() {}
}
