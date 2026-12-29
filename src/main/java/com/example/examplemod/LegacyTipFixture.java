package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.BitSet;
import net.minecraft.world.item.ItemStack;

/** Pre-exposed v1 control specimens for field and native rendering checks. */
public final class LegacyTipFixture {
  private LegacyTipFixture() {}

  public static String finish(ItemStack sample) {
    return LegacyTipProjection.finish(sample);
  }

  public static ItemStack exposed(Pose pose, boolean alternative) {
    if (pose == Pose.CORE) throw new IllegalArgumentException("Expected a tip");
    // Select a genuine seal without rewriting its finish, rolls or profile. This branch can
    // run the bronze controls independently before another finish resource pack is integrated.
    for (int k = 0; k < 128; k++) {
      long seed = 0x9e3779b97f4a7c15L * (k + 1);
      var sample = SpecimenTip.sample(seed, 2, Crust.BADLANDS, pose);
      if (alternative == "examplemod:bronze".equals(finish(sample))) continue;
      var mask = new BitSet(CELLS);
      mask.set(0, CELLS);
      var v = new SpecimenVolume(mask.toByteArray(), 0, false, Crust.BADLANDS, pose);
      SpecimenBlockEntity.write(sample, v, 1);
      return sample;
    }
    return ItemStack.EMPTY;
  }
}
