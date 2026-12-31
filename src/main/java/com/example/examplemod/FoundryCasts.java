package com.example.examplemod;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredItem;

public final class FoundryCasts {
  public static final DeferredItem<Item> INGOT = cast("ingot");
  public static final DeferredItem<Item> BLOCK = cast("block");
  public static final DeferredItem<Item> CONNECTOR = cast("connector");

  private static DeferredItem<Item> cast(String name) {
    return ExampleMod.ITEMS.registerSimpleItem(name + "_cast", p -> p.stacksTo(1));
  }

  static void register() {}

  public static boolean accepts(ItemStack stack) {
    return stack.is(INGOT.get()) || stack.is(BLOCK.get()) || stack.is(CONNECTOR.get());
  }

  private FoundryCasts() {}
}
