package com.example.examplemod;

import java.util.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.registries.*;

/** Dedicated lens material; stable IDs preserve clear, tinted and all sixteen beam colors. */
public final class RuneglassContent {
  public static final Map<String, DeferredBlock<? extends Block>> BLOCKS = new LinkedHashMap<>();
  public static final Map<String, DeferredItem<BlockItem>> ITEMS = new LinkedHashMap<>();

  static {
    add(
        "clear",
        ExampleMod.BLOCKS.registerBlock(
            "runeglass",
            TransparentBlock::new,
            p -> p.strength(.3F).sound(SoundType.GLASS).noOcclusion()));
    add(
        "tinted",
        ExampleMod.BLOCKS.registerBlock(
            "tinted_runeglass",
            TintedGlassBlock::new,
            p -> p.strength(.3F).sound(SoundType.GLASS).noOcclusion()));
    for (var color : DyeColor.values()) {
      String key = color.name().toLowerCase(Locale.ROOT);
      add(
          key,
          ExampleMod.BLOCKS.registerBlock(
              key + "_runeglass",
              p -> new StainedGlassBlock(color, p),
              p -> p.strength(.3F).sound(SoundType.GLASS).noOcclusion()));
    }
  }

  private static void add(String key, DeferredBlock<? extends Block> block) {
    BLOCKS.put(key, block);
    ITEMS.put(
        key,
        ExampleMod.ITEMS.registerSimpleBlockItem(
            key.equals("clear") ? "runeglass" : key + "_runeglass", block));
  }

  public static Block get(String key) {
    return BLOCKS.get(key).get();
  }

  public static String key(Block block) {
    for (var entry : BLOCKS.entrySet()) if (entry.getValue().get() == block) return entry.getKey();
    return null;
  }

  public static void register() {}

  private RuneglassContent() {}
}
