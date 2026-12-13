package com.example.examplemod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Reusable key for the test room. It never creates an entity. */
public final class VaultSealItem extends Item {
  public VaultSealItem(Properties properties) {
    super(properties);
  }

  @Override
  public InteractionResult useOn(UseOnContext context) {
    var at = context.getClickedPos();
    if (!context.getLevel().getBlockState(at).is(VaultContent.PEDESTAL.get())) return InteractionResult.PASS;
    if (context.getPlayer() instanceof ServerPlayer p && p.getItemInHand(context.getHand()) == context.getItemInHand())
      VaultSmith.activate(p, at);
    return InteractionResult.SUCCESS;
  }
}
