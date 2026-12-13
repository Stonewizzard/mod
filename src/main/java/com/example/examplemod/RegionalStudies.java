package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import net.minecraft.world.item.ItemStack;

/** Regional cover changes the approach to an already sealed left tip, never its modifier roll. */
public final class RegionalStudies {
  private RegionalStudies() {}

  public static ItemStack sample(long seed, Deposit deposit) {
    return sample(seed, deposit, 2);
  }

  public static ItemStack sample(long seed, Deposit deposit, int rarity) {
    var pose = switch (Math.floorMod(seed, 3)) {
      case 0 -> Pose.FLAT;
      case 1 -> Pose.UPRIGHT;
      default -> Pose.DIAGONAL;
    };
    var stack = SpecimenTip.sample(seed, rarity, Crust.BADLANDS, pose);
    if (deposit == Deposit.PLAIN) return stack;
    SpecimenBlockEntity.write(stack, new SpecimenVolume(
        new byte[0], 0, false, Crust.BADLANDS, pose, deposit, false));
    return stack;
  }
}
