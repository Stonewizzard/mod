package com.example.examplemod.client;

import com.example.examplemod.LabContent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Short controls on the Creative and inventory items, without changing saved item data. */
public final class LabLabels {
  public static void tooltip(ItemTooltipEvent event) {
    var item = event.getItemStack();
    String instrument;
    if (item.is(LabContent.IMAGER_ITEM.get())) instrument = "imager";
    else if (item.is(LabContent.SCOPE_ITEM.get())) instrument = "scope";
    else if (item.is(LabContent.LOCATOR_ITEM.get())) instrument = "locator";
    else return;
    var text = event.getToolTip();
    String prefix = "lab.examplemod." + instrument + ".";
    text.add(Component.translatable(prefix + "setup").withStyle(ChatFormatting.GRAY));
    text.add(Component.translatable(prefix + "use").withColor(0x88ece5));
    text.add(Component.translatable(prefix + "release").withStyle(ChatFormatting.GRAY));
  }

  private LabLabels() {}
}
