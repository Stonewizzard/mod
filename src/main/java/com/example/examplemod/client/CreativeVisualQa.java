package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

/** Observe the actual Creative inventory, including NeoForge's paged tab positions. */
final class CreativeVisualQa {
    private static String label(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals(ExampleMod.MODID) ? stack.getHoverName().getString() : "";
    }

    private static String finish(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data == null || data.getString(0) == null ? "" : data.getString(0);
    }

    static void observe(CreativeModeInventoryScreen screen, JsonObject state) {
        var page = screen.getCurrentPage();
        var tabs = new JsonObject();
        for (var tab : page.getVisibleTabs()) {
            var pos = new JsonObject();
            pos.addProperty("column", page.getColumn(tab));
            pos.addProperty("top", page.isTop(tab));
            tabs.add(tab.getDisplayName().getString(), pos);
        }
        state.add("creativeTabs", tabs);

        var contents = new JsonObject();
        for (var tab : CreativeModeTabs.allTabs()) {
            var names = new JsonArray();
            for (var stack : tab.getDisplayItems()) {
                var name = label(stack);
                if (!name.isEmpty()) names.add(name);
            }
            contents.add(tab.getDisplayName().getString(), names);
        }
        state.add("creativeContents", contents);
        var models = new JsonArray();
        for (var stack : ExampleMod.GEODES_TAB.get().getDisplayItems()) {
            models.add(String.valueOf(stack.get(DataComponents.ITEM_MODEL)));
        }
        state.add("creativeGeodeModels", models);
        AbstractContainerMenu menu = screen.getMenu();
        var grid = new JsonArray();
        for (int i = 0; i < 45; i++) grid.add(label(menu.getSlot(i).getItem()));
        state.add("creativeGrid", grid);
        var hotbar = new JsonArray();
        for (int i = 45; i < 54; i++) hotbar.add(label(menu.getSlot(i).getItem()));
        state.add("creativeHotbar", hotbar);
        var art = new JsonArray();
        for (int i = 45; i < 54; i++) art.add(finish(menu.getSlot(i).getItem()));
        state.add("creativeFinishes", art);
        state.addProperty("creativeCursorArt", finish(menu.getCarried()));
    }
}
