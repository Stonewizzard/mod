package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** A separate arena trial. Invocation, the four cores and smithing unlocks are unchanged. */
public final class VaultContent {
  public static final DeferredHolder<EntityType<?>, EntityType<VaultSmith>> SMITH =
      ExampleMod.ENTITIES.registerEntityType("vault_smith", VaultSmith::new, MobCategory.MISC,
          b -> b.sized(3, 4.5F).fireImmune().clientTrackingRange(12));
  public static final DeferredItem<VaultSealItem> SEAL = ExampleMod.ITEMS.registerItem(
      "vault_seal", VaultSealItem::new, p -> p.stacksTo(1));
  public static final DeferredItem<Item> IMPRINT = ExampleMod.ITEMS.registerSimpleItem(
      "vault_imprint", p -> p.stacksTo(1));
  public static final DeferredBlock<Block> PEDESTAL = ExampleMod.BLOCKS.registerBlock(
      "vault_pedestal", Block::new, p -> p.strength(6, 1200).pushReaction(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState().getPistonPushReaction()).sound(SoundType.METAL).lightLevel(s -> 9));
  public static final DeferredBlock<VaultGrateBlock> GRATE = ExampleMod.BLOCKS.registerBlock(
      "vault_grate", VaultGrateBlock::new, p -> p.strength(6, 1200).pushReaction(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState().getPistonPushReaction()).sound(SoundType.METAL)
          .lightLevel(s -> s.getValue(VaultGrateBlock.LIT) ? 14 : 0));
  public static final DeferredBlock<VaultVentBlock> VENT = ExampleMod.BLOCKS.registerBlock(
      "vault_vent", VaultVentBlock::new, p -> p.strength(6, 1200).pushReaction(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState().getPistonPushReaction()).noOcclusion().sound(SoundType.METAL)
          .lightLevel(s -> s.getValue(VaultVentBlock.OPEN) ? 13 : 5));

  static void register() {
    VaultSounds.register();
  }

  public static void cue(ServerLevel level, BlockPos pos, String event) {
    switch (event) {
      case "wake" -> level.playSound(null, pos, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, .85F, .64F);
      case "intake" -> VaultSounds.intake(level, pos);
      case "groan" -> VaultSounds.groan(level, pos);
      case "slam" -> VaultSounds.impact(level, pos);
      case "release" -> VaultSounds.release(level, pos);
      case "vent" -> level.playSound(null, pos, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 1, .7F);
      case "victory" -> level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, .6F);
    }
  }

  private VaultContent() {}
}
