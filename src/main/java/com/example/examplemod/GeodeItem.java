package com.example.examplemod;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Size travels with the shell. It never selects a pose, loot tier or additional reward. */
public final class GeodeItem extends BlockItem {
  private static final String SPAN = "examplemod:geode_span";

  GeodeItem(Block block, Properties properties) {
    super(block, properties);
  }

  static int span(ItemStack stack) {
    int n = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(SPAN, 1);
    return n == 2 || n == 3 ? n : 1;
  }

  public static ItemStack sized(ItemStack stack, int span) {
    if (!stack.is(ExampleMod.SPECIMEN_ITEM.get()) || span < 1 || span > 3)
      throw new IllegalArgumentException("Expected a geode with sides of 1–3 blocks");
    var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    if (span == 1) data.remove(SPAN);
    else data.putInt(SPAN, span);
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    return stack;
  }

  @Override
  public Component getName(ItemStack stack) {
    return switch (span(stack)) {
      case 2 -> Component.literal("Big ").append(super.getName(stack));
      case 3 -> Component.literal("Massive ").append(super.getName(stack));
      default -> super.getName(stack);
    };
  }

  @Override
  public InteractionResult use(Level level, Player player, InteractionHand hand) {
    if (!player.getAbilities().instabuild || !player.isShiftKeyDown())
      return super.use(level, player, hand);
    var held = player.getItemInHand(hand);
    if (ArtifactProfile.sealed(held)) return InteractionResult.PASS;
    if (player instanceof ServerPlayer server) {
      int n = span(held) % 3 + 1;
      sized(held, n);
      player.getCooldowns().addCooldown(held, 6);
      AnvilWork.message(server, held.getHoverName().getString() + " • " + n + "×" + n + "×" + n
          + (n == 1 ? "" : " • Place the northwest bottom corner"));
    }
    return InteractionResult.SUCCESS;
  }
}
