package com.example.examplemod;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Only the logical server quotes and settles these whole XP point amounts. */
public final class RunicCosts {
  private static ModConfigSpec.IntValue lapis, dispatch, windwell, trail;

  static void define(ModConfigSpec.Builder builder) {
    builder.comment("XP points per completed runic action. Independent of forge discounts.").push("runic");
    lapis = builder.comment("Points credited per lapis offered at the experimental mill.")
        .defineInRange("lapisCredit", 8, 1, 40);
    dispatch = builder.defineInRange("dispatchCost", 1, 1, 40);
    windwell = builder.defineInRange("windwellCost", 4, 1, 40);
    trail = builder.defineInRange("threadSpoolCost", 2, 1, 40);
    builder.pop();
  }

  public static int lapis() { return lapis.getAsInt(); }
  public static int dispatch() { return dispatch.getAsInt(); }
  public static int windwell() { return windwell.getAsInt(); }
  public static int trail() { return trail.getAsInt(); }

  private RunicCosts() {}
}
