package com.example.examplemod;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.Item;

/** Future hammer tiers can vary required tier and work per accepted strike. */
public final class ForgeHammerItem extends Item {
    private final int tier,work;
    public ForgeHammerItem(Properties properties,int tier,int work){super(properties);this.tier=tier;this.work=work;}

    // A sneaking player holding a tool bypasses the ordinary block interaction.
    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var player = context.getPlayer();
        if (player != null && player.isShiftKeyDown() && level.getBlockState(pos).is(StrengthViseContent.BLOCK.get())) {
            return StrengthViseBlock.interact(level, pos, player, context.getHand());
        }
        return super.useOn(context);
    }

    public int forgeTier(){return tier;}
    public int workPerStrike(){return work;}
}
