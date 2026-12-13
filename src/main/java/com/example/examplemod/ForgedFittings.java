package com.example.examplemod;

import java.util.List;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;

/** Separate item identities keep plain fittings out of legacy tables and donor recipes. */
public final class ForgedFittings {
  private static final List<DeferredItem<Item>> FITTINGS =
      List.of(part("left_tip"), part("bridge"), part("right_tip"), part("connector"), part("handle"));

  private static DeferredItem<Item> part(String id) {
    return ExampleMod.ITEMS.registerSimpleItem("forged_" + id, p -> p.stacksTo(1));
  }

  public static void register() {}

  /** Index order follows ReconstructionPattern.PICKAXE. */
  public static Item item(int slot) {
    return FITTINGS.get(slot).get();
  }

  private ForgedFittings() {}
}
