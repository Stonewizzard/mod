package com.example.examplemod;

import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.registries.DeferredItem;

/** Decorative inlaid stone, independent of workshop controllers and anvil upgrades. */
final class FunctionalRunestones {
  static final List<DeferredItem<BlockItem>> ITEMS =
      List.of(
          "heat", "frost", "flow", "motion",
          "separation", "infusion", "transformation", "dissolution",
          "containment", "focus", "amplification", "convergence",
          "attunement", "renewal", "purification", "insight")
          .stream().map(FunctionalRunestones::registerStone).toList();

  private static DeferredItem<BlockItem> registerStone(String name) {
    String id = "runestone_of_" + name;
    var block = ExampleMod.BLOCKS.registerBlock(id, Block::new,
        p -> p.strength(3.5F, 6).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));
    return ExampleMod.ITEMS.registerSimpleBlockItem(id, block);
  }

  static void register() {}

  private FunctionalRunestones() {}
}
