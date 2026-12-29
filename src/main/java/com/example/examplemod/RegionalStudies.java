package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.world.item.ItemStack;

/** Regional cover changes the approach to an already sealed left tip, never its modifier roll. */
public final class RegionalStudies {
  private RegionalStudies() {}

  public static ItemStack reef(int span) {
    return GeodeItem.sized(LayeredGeode.REEF.template(), span);
  }

  public static ItemStack moonstone(int span) {
    return GeodeItem.sized(LayeredGeode.MOONSTONE.template(), span);
  }

  public static ItemStack tallStormglass() {
    return GeodeItem.tallStormglass();
  }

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

  public static ItemStack layered(long seed, Deposit base, GeodeShell... topToBottom) {
    var shells = List.of(topToBottom);
    if (shells.isEmpty() || shells.size() > GeodeLayers.MAX || shells.contains(GeodeShell.LAYERED))
      throw new IllegalArgumentException("Use one to three mineral layers");
    var sample = sample(seed, base);
    var v = SpecimenBlockEntity.read(sample);
    SpecimenBlockEntity.write(sample, new SpecimenVolume(new byte[0], 0, false,
        v.crust(), v.pose(), base, false, shells));
    return sample;
  }

  static List<GeodeShell> parseLayers(String text) {
    if (text.isEmpty() || text.length() > 64) return List.of();
    try {
      var shells = Arrays.stream(text.split("/", -1)).map(GeodeShell::valueOf).toList();
      return shells.size() > GeodeLayers.MAX || shells.contains(GeodeShell.LAYERED)
          ? List.of() : shells;
    } catch (IllegalArgumentException ignored) {
      return List.of();
    }
  }

  // A command template may choose an exact top-to-bottom stack ending with a regional deposit.
  // Unconstrained templates avoid unreleased creature gates and repeated layer colors.
  static ItemStack layered(long seed, String recipe) {
    if (!recipe.isEmpty()) {
      int split = recipe.lastIndexOf('/');
      if (split < 1 || recipe.length() > 80) return ItemStack.EMPTY;
      var shells = parseLayers(recipe.substring(0, split));
      var name = recipe.substring(split + 1);
      var base = Deposit.fromName(name);
      return shells.isEmpty() || !base.name().equals(name) ? ItemStack.EMPTY
          : layered(seed, base, shells.toArray(GeodeShell[]::new));
    }
    var random = new Random(seed);
    var bases = Arrays.stream(Deposit.values()).filter(d -> d != Deposit.AMBER
        && d != Deposit.BROOD && d != Deposit.STARFALL && d != Deposit.WOODED).toList();
    var base = bases.get(random.nextInt(bases.size()));
    var options = new ArrayList<>(List.of(GeodeShell.values()));
    options.remove(GeodeShell.LAYERED);
    options.remove(GeodeShell.regional(base));
    var shells = new GeodeShell[1 + random.nextInt(GeodeLayers.MAX)];
    for (int n = 0; n < shells.length; n++)
      shells[n] = options.remove(random.nextInt(options.size()));
    return layered(seed, base, shells);
  }
}
