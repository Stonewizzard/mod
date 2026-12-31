package com.example.examplemod;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One row per recipe. Crucible costs are unordered, with one stack per distinct material.
 * A null bath ingredient requires that bath to be unmodified. */
record FoundryRecipe(Item cast, List<Cost> metals, Item lava, Item water, Item result, int count) {
  record Cost(Predicate<ItemStack> matches, int amount) {}

  private static Cost of(Item item, int amount) {
    return new Cost(stack -> stack.is(item), amount);
  }

  private static final List<Cost> ALLOY = List.of(
      new Cost(s -> s.is(AncientAnvilContent.SCRAP), AncientAlloy.SCRAP_COUNT),
      of(Items.GOLD_INGOT, AncientAlloy.GOLD_COUNT), of(Items.IRON_INGOT, AncientAlloy.IRON_COUNT));

  private static final List<FoundryRecipe> ALL = List.of(
      new FoundryRecipe(FoundryCasts.CONNECTOR.get(),
          List.of(of(AncientAnvilContent.INGOT.get(), 1), of(Items.COPPER_INGOT, 1)),
          null, null, ForgedFittings.item(3), 1),
      new FoundryRecipe(FoundryCasts.INGOT.get(), ALLOY, null, null,
          AncientAnvilContent.INGOT.get(), AncientAlloy.OUTPUT_COUNT),
      new FoundryRecipe(FoundryCasts.INGOT.get(), List.of(new Cost(AncientAlloy::artifact, 1)),
          null, null, AncientAnvilContent.SCRAP_ITEM.get(), AncientAlloy.MELT_COUNT),
      new FoundryRecipe(FoundryCasts.BLOCK.get(),
          List.of(of(AncientAnvilContent.CRYSTAL.get(), AncientAlloy.CRYSTAL_COUNT), of(Items.DIAMOND_BLOCK, 1)),
          null, null, AncientAnvilContent.CRYSTAL_BLOCK_ITEM.get(), 1));

  private static boolean bath(ItemStack actual, Item required, boolean complete) {
    return actual.isEmpty() ? !complete || required == null : required != null && actual.is(required);
  }

  boolean matches(WorkshopProcess p, boolean complete) {
    if (p.cast.isEmpty() ? complete : !p.cast.is(cast)) return false;
    if (!bath(p.lavaAdditive, lava, complete) || !bath(p.waterAdditive, water, complete)) return false;
    int used = 0;
    for (var stack : List.of(p.target, p.donor, p.third)) {
      if (stack.isEmpty()) continue;
      int i = 0;
      while (i < metals.size() && !metals.get(i).matches.test(stack)) i++;
      if (i == metals.size() || (used & (1 << i)) != 0) return false;
      int amount = metals.get(i).amount;
      if (stack.getCount() > amount || complete && stack.getCount() != amount) return false;
      used |= 1 << i;
    }
    return !complete || used == (1 << metals.size()) - 1;
  }

  static boolean compatible(WorkshopProcess p) {
    return ALL.stream().anyMatch(r -> r.matches(p, false));
  }

  static FoundryRecipe ready(WorkshopProcess p) {
    if (p.lavaBuckets <= 0 || !p.water) return null;
    return ALL.stream().filter(r -> r.matches(p, true)).findFirst().orElse(null);
  }
}
