package com.example.examplemod;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

public final class WorkshopContent {
  static final List<DeferredItem<BlockItem>> ITEMS = new ArrayList<>();
  static final EnumMap<WorkshopKind, DeferredBlock<WorkshopBlock>> RUNES =
      new EnumMap<>(WorkshopKind.class);
  private static final DeferredBlock<Block> BUILDER = ExampleMod.BLOCKS.registerBlock(
      "workshop_builder", Block::new, p -> material(p).noLootTable());
  public static final DeferredItem<BlockItem> BUILDER_ITEM = ExampleMod.ITEMS.registerItem(
      "workshop_builder", p -> new WorkshopBuilderItem(BUILDER.get(), p),
      p -> p.stacksTo(1).component(DataComponents.LORE, new ItemLore(List.of(
          Component.literal("Creative only • Sneak + use to cycle layouts"),
          Component.literal("Use in air to check the design and size"),
          Component.literal("Place at the front center on clear ground")))));
  static final DeferredItem<Item> TEST_COMPONENT = ExampleMod.ITEMS.registerSimpleItem(
      "universal_test_component", p -> p.stacksTo(1)
          .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
          .component(DataComponents.LORE, new ItemLore(List.of(
              Component.literal("Creative only • Use on an empty workshop"),
              Component.literal("Plays one cycle without using materials or XP")))));
  static final DeferredBlock<WorkshopFrameBlock> FRAME = ExampleMod.BLOCKS.registerBlock(
      "formed_workshop_frame", WorkshopFrameBlock::new, p -> material(p).dynamicShape().randomTicks());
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

  private static ItemLore standaloneLore(WorkshopKind kind) {
    String prefix = "tooltip.examplemod." + kind.id + ".";
    return new ItemLore(List.of(
        Component.translatable(prefix + "size"),
        Component.translatable(prefix + "place"),
        Component.translatable(prefix + "load"),
        Component.translatable(prefix + "preview"),
        Component.translatable(prefix + "confirm")));
  }

  static {
    ITEMS.add(BUILDER_ITEM);
    ITEMS.add(ExampleMod.ITEMS.registerSimpleBlockItem("runic_sluice", SLUICE));
    for (var kind : WorkshopKind.values()) {
      var rune = ExampleMod.BLOCKS.registerBlock(kind.id, p -> new WorkshopBlock(kind, p), p -> {
        if (kind.standalone()) p.noLootTable();
        return material(p).dynamicShape().lightLevel(s -> s.getValue(WorkshopBlock.FORMED) ? 8 : 0);
      });
      RUNES.put(kind, rune);
      if (kind.standalone()) {
        ITEMS.add(ExampleMod.ITEMS.registerItem(kind.id, p -> new WorkshopBuilderItem.Standalone(rune.get(), p),
            p -> p.useBlockDescriptionPrefix().stacksTo(1).component(DataComponents.LORE, standaloneLore(kind))));
      } else {
        ITEMS.add(ExampleMod.ITEMS.registerSimpleBlockItem(kind.id, rune));
      }
    }
  }

  public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WorkshopBlockEntity>> ENTITY =
      ExampleMod.BLOCK_ENTITIES.register("runic_workshop", () ->
          new BlockEntityType<>(WorkshopBlockEntity::new,
              RUNES.values().stream().map(r -> r.get()).toArray(Block[]::new)));

  // The controller persists the sealed tool and reconstructs its hitbox on load.
  static final DeferredHolder<EntityType<?>, EntityType<SpindleCocoon>> COCOON =
      ExampleMod.ENTITIES.registerEntityType("spindle_cocoon", SpindleCocoon::new, MobCategory.MISC,
          b -> b.sized(.88F, .47F).noSave().noSummon().noLootTable().fireImmune().noUpdateInterval());

  static void register() {
    NeoForge.EVENT_BUS.addListener(WorkshopFrameBlock::beforeBreak);
  }

  private WorkshopContent() {}
}
