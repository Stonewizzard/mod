package com.example.examplemod;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class CindercoilContent {
  public static final DeferredHolder<EntityType<?>, EntityType<Cindercoil>> CINDERCOIL =
      ExampleMod.ENTITIES.registerEntityType("cindercoil", Cindercoil::new, MobCategory.CREATURE,
          builder -> builder.sized(.9F, .9F).clientTrackingRange(10).updateInterval(1));

  static void register() {}
  private CindercoilContent() {}
}
