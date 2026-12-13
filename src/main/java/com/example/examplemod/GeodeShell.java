package com.example.examplemod;

import com.example.examplemod.SpecimenVolume.Crust;
import com.example.examplemod.SpecimenVolume.Deposit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** The visible shell describes the rock. The buried shape and reward are private to the study. */
public enum GeodeShell {
  SANDSTONE("excavation_specimen", "block.examplemod.excavation_specimen"),
  HARDENED("hardened_geode", "item.examplemod.hardened_specimen"),
  BANDED("banded_geode", "item.examplemod.badlands_specimen"),
  SPIRED("spired_geode", "item.examplemod.spired_geode"),
  RIPPLED("rippled_geode", "item.examplemod.rippled_geode"),
  MOSSY("mossy_geode", "item.examplemod.mossy_geode");

  private static final String UNOPENED = "examplemod:unopened_geode";
  private final Identifier model;
  private final String label;

  GeodeShell(String model, String label) {
    this.model = Identifier.fromNamespaceAndPath(ExampleMod.MODID, model);
    this.label = label;
  }

  static GeodeShell of(SpecimenVolume volume) {
    if (volume.hardened()) return HARDENED;
    return volume.crust() == Crust.STANDARD ? SANDSTONE : regional(volume.deposit());
  }

  private static GeodeShell regional(Deposit deposit) {
    return switch (deposit) {
      case PLAIN -> BANDED;
      case ERODED -> SPIRED;
      case DESERT -> RIPPLED;
      case WOODED -> MOSSY;
    };
  }

  void display(ItemStack stack) {
    stack.set(DataComponents.ITEM_MODEL, model);
    stack.set(DataComponents.ITEM_NAME, Component.translatable(label));
  }

  /** Creative supplies a reusable template. Each placed copy receives its own sealed discovery. */
  public static ItemStack unopened(Deposit deposit) {
    var stack = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
    var data = new CompoundTag();
    data.putString(UNOPENED, deposit.name());
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    regional(deposit).display(stack);
    return stack;
  }

  static ItemStack placed(ItemStack source, RandomSource random) {
    var stack = source.copyWithCount(1);
    var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    // Only explicit, fresh templates can roll. Old saves and loot keep their existing seals.
    if (!data.contains(UNOPENED) || data.contains(ArtifactProfile.KEY)
        || data.contains(SpecimenBlockEntity.KEY)) return stack;
    String name = data.getStringOr(UNOPENED, "");
    for (var deposit : Deposit.values()) {
      if (!deposit.name().equals(name)) continue;
      var study = RegionalStudies.sample(random.nextLong(), deposit);
      data.remove(UNOPENED);
      data.merge(study.get(DataComponents.CUSTOM_DATA).copyTag());
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
      regional(deposit).display(stack);
      break;
    }
    return stack;
  }
}
