package com.example.examplemod;

import net.neoforged.neoforge.registries.DeferredItem;

public final class SurveyContent {
  public static final DeferredItem<SurveyChartItem> CHART =
      ExampleMod.ITEMS.registerItem("survey_chart", SurveyChartItem::new, p -> p.stacksTo(1));

  static void register() {
    ExampleMod.LOOT_MODIFIERS.register("quarry_cache", () -> QuarryCacheLoot.CODEC);
  }

  private SurveyContent() {}
}
