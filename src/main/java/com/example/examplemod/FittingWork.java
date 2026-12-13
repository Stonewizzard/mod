package com.example.examplemod;

import static com.example.examplemod.AnvilSlot.*;

import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Rebuild every preview from live stacks. A plan lasts only for the current server interaction. */
final class FittingWork {
  private static final List<AnvilSlot> LAYOUT =
      List.of(WEST_INNER, CENTER, EAST_INNER, SOUTH_INNER, SOUTH_OUTER);
  private static final List<String> NAMES =
      List.of("left tip", "bridge", "right tip", "connector", "handle");

  record Plan(ItemStack tool, ItemStack returned, int destination, String message) {
    boolean ready() {
      return !tool.isEmpty();
    }

    // Only work and pricing use the ordinary smithing rules. Never register this as a
    // batchable recipe or construct its output from a fixed item ID.
    AnvilRecipes.Recipe cost() {
      boolean assembly = returned.isEmpty();
      var id = Identifier.fromNamespaceAndPath(
          ExampleMod.MODID, assembly ? "fit_pickaxe" : "refit_pickaxe");
      return new AnvilRecipes.Recipe(
          id, 0, 1, assembly ? 4 : 2, Map.of(), tool.getItem(), 1, Map.of(), 1);
    }
  }

  private static Plan refuse(String reason) {
    return new Plan(ItemStack.EMPTY, ItemStack.EMPTY, -1, reason);
  }

  static void preview(AncientAnvilBlockEntity be, Player player) {
    if (!be.output().isEmpty()) return;
    var center = be.input(CENTER);
    if (center.is(Items.IRON_INGOT) && be.inputCount() == 2) {
      var recipe = AnvilRecipes.match(be);
      if (recipe != null && recipe.id().getPath().startsWith("forged_"))
        AnvilWork.message(player, recipe.result().getHoverName().getString() + " • Strike to forge");
      return;
    }
    if (center.is(ReconstructionPattern.PICKAXE.output()) || be.inputCount() == 5) {
      var plan = plan(be, player);
      if (plan != null) AnvilWork.message(player, plan.message());
    }
  }

  static Plan plan(AncientAnvilBlockEntity be, Player player) {
    var center = be.input(CENTER);
    boolean refit = center.is(ReconstructionPattern.PICKAXE.output());
    if (!refit && (be.inputCount() != 5 || LAYOUT.stream().noneMatch(s -> PickaxeRefit.slot(be.input(s)) >= 0)))
      return null;
    if (ForgeRuneCrafting.expansions(be).stream().anyMatch(r -> !r.getItem(0).isEmpty()))
      return refuse("Clear the expansion sockets before fitting parts");
    var registries = be.getLevel().registryAccess();
    if (refit) {
      if (!PickaxeRefit.refittable(center))
        return refuse("Refitting needs a pickaxe built on an Ancient Anvil");
      var incoming = be.input(NORTH_INNER);
      if (be.inputCount() != 2 || incoming.isEmpty())
        return refuse("Put one replacement on the inner mark opposite the handle");
      int slot = PickaxeRefit.slot(incoming);
      if (slot < 0) return refuse("Use a forged fitting or a recovered pickaxe part");
      if (slot < 3 && incoming.is(ForgedFittings.item(slot))) {
        var parts = center.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA)
            .copyTag().getCompoundOrEmpty(ArtifactQuality.ASSEMBLY).getCompoundOrEmpty("Parts");
        boolean anotherHead = false;
        for (int i = 0; i < 3; i++)
          if (i != slot && parts.getCompoundOrEmpty(ReconstructionPattern.PICKAXE.parts.get(i))
              .getBooleanOr("Scored", false)) anotherHead = true;
        if (!anotherHead) return refuse("Keep one recovered tip or bridge • Fit another first");
      }
      var swap = PickaxeRefit.swap(registries, center, incoming);
      if (swap == null)
        return refuse("Check part records and repair the pickaxe before changing fittings");
      for (int i = 0; i < 36; i++) {
        if (player.getInventory().getItem(i).isEmpty())
          return new Plan(swap.tool(), swap.returned(), i,
              "Refit " + NAMES.get(slot) + " • Return " + swap.returned().getHoverName().getString());
      }
      return refuse("Free an inventory slot for the original " + NAMES.get(slot));
    }

    var parts = LAYOUT.stream().map(be::input).toList();
    for (int i = 0; i < parts.size(); i++) {
      if (PickaxeRefit.slot(parts.get(i)) != i)
        return refuse("Place the " + NAMES.get(i) + " on " + LAYOUT.get(i).id.replace('_', ' '));
    }
    var tool = PickaxeRefit.assemble(registries, parts);
    return tool.isEmpty()
        ? refuse("Fit at least one recovered tip or bridge")
        : new Plan(tool, ItemStack.EMPTY, -1, "Reforge pickaxe • Strike to join all five pieces");
  }

  private FittingWork() {}
}
