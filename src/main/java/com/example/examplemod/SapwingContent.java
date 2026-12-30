package com.example.examplemod;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class SapwingContent {
  public static final DeferredHolder<EntityType<?>, EntityType<Sapwing>> SAPWING =
      ExampleMod.ENTITIES.registerEntityType("sapwing", Sapwing::new, MobCategory.CREATURE,
          builder -> builder.sized(.65F, .65F).clientTrackingRange(10).updateInterval(1));

  static void register() {}
  private SapwingContent() {}
}
