package com.example.examplemod.client;

import com.example.examplemod.CreativePickaxeParts;
import com.example.examplemod.ExampleMod;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Only the cursor copy changes. The tab and search result stacks stay unrolled. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class CreativePartCursor {
  private CreativePartCursor() {}

  @SubscribeEvent
  public static void onGrab(ScreenEvent.MouseButtonPressed.Post event) {
    if (event.getScreen() instanceof CreativeModeInventoryScreen screen)
      CreativePickaxeParts.acquireFinish(screen.getMenu().getCarried());
  }
}
