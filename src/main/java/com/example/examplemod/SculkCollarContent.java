package com.example.examplemod;

import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class SculkCollarContent {
  public static final DeferredBlock<SculkCollarBlock> BLOCK = ExampleMod.BLOCKS.registerBlock(
      "sculk_collar", SculkCollarBlock::new, p -> p.strength(2.5F, 6).sound(SoundType.SCULK)
          .pushReaction(Blocks.OBSIDIAN.defaultBlockState().getPistonPushReaction()).noOcclusion());
  public static final DeferredItem<SculkCollarItem> ITEM = ExampleMod.ITEMS.registerItem(
      "sculk_collar", p -> new SculkCollarItem(BLOCK.get(), p), p -> p.stacksTo(1));
  public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SculkCollarBlockEntity>>
      ENTITY = ExampleMod.BLOCK_ENTITIES.register("sculk_collar",
          () -> new BlockEntityType<>(SculkCollarBlockEntity::new, BLOCK.get()));
  private static final DeferredRegister<AttachmentType<?>> TYPES =
      DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ExampleMod.MODID);
  static final Supplier<AttachmentType<String>> CHEST_ID = TYPES.register("sculk_receiver",
      () -> AttachmentType.builder(() -> "").serialize(Codec.STRING.fieldOf("id")).build());

  public static void register(IEventBus bus) {
    TYPES.register(bus);
  }

  private SculkCollarContent() {}
}
