package com.example.examplemod;

import com.example.examplemod.ArtifactProfile.Find;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/**
 * The permanent identity lives with the component's provenance. CustomModelData is only
 * its projection into Minecraft's native item selectors, including all five fitted slots.
 */
public final class PickaxeFinishes {
  static final String FIELD = "NativeFinish";
  static final String ORIGINAL = "examplemod:bronze";
  private static final List<Map<Find, List<String>>> EDITIONS = load();

  private PickaxeFinishes() {}

  private static List<Map<Find, List<String>>> load() {
    var editions = new ArrayList<Map<Find, List<String>>>();
    var path = "/assets/examplemod/pickaxe_finish_editions.json";
    try (var input = PickaxeFinishes.class.getResourceAsStream(path)) {
      if (input == null) throw new IOException("Missing " + path);
      var data = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8));
      // The live pool is also the latest immutable edition. Never draw from the archive.
      try (var live = PickaxeFinishes.class.getResourceAsStream("/assets/examplemod/pickaxe_live_finishes.json")) {
        if (live == null) throw new IOException("Missing live pickaxe catalog");
        var actual = JsonParser.parseReader(new InputStreamReader(live, StandardCharsets.UTF_8));
        if (!actual.equals(data.getAsJsonArray().get(data.getAsJsonArray().size() - 1)))
          throw new IOException("Stale live pickaxe catalog");
      }
      for (var edition : data.getAsJsonArray()) {
        var catalog = new EnumMap<Find, List<String>>(Find.class);
        for (int i : ReconstructionPattern.PICKAXE.slots) {
          var ids = new ArrayList<String>();
          var name = ReconstructionPattern.PICKAXE.partId(i);
          for (var value : edition.getAsJsonObject().getAsJsonArray(name)) ids.add(value.getAsString());
          if (ids.isEmpty() || !ORIGINAL.equals(ids.getFirst()))
            throw new IllegalStateException("Missing original finish for " + name);
          catalog.put(CreativePickaxeParts.FINDS.get(i), List.copyOf(ids));
        }
        editions.add(Map.copyOf(catalog));
      }
    } catch (IOException e) {
      throw new IllegalStateException("Cannot load the bundled finish index", e);
    }
    return List.copyOf(editions);
  }

  static int edition() {
    return EDITIONS.size();
  }

  public static List<String> designs(Find find) {
    return EDITIONS.getLast().getOrDefault(find, List.of());
  }

  /** Draw independently of gameplay from the exact eligible list saved at sealing time. */
  static String choose(Find find, long seed, int edition) {
    var ids = EDITIONS.get(edition - 1).get(find);
    var random = new SplittableRandom(seed ^ 0x42f678229c98b741L ^ find.name().hashCode());
    return ids.get(random.nextInt(ids.size()));
  }

  public static String choose(Find find, long seed) {
    return choose(find, seed, edition());
  }

  public static String of(ItemStack piece) {
    return ComponentWork.recovered(piece).getStringOr(FIELD, ORIGINAL);
  }

  static void loose(ItemStack stack, String id) {
    project(stack, List.of(id));
  }

  static void assemble(ItemStack tool, CompoundTag assembly) {
    var parts = assembly.getCompoundOrEmpty("Parts");
    var ids = ReconstructionPattern.PICKAXE.parts.stream()
        .map(slot -> parts.getCompoundOrEmpty(slot).getStringOr(FIELD, ORIGINAL)).toList();
    project(tool, ids);
  }

  /** Preserve other model channels and the existing forged flags on a swap. */
  private static void project(ItemStack stack, List<String> finishes) {
    var old = stack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
    var strings = new ArrayList<>(finishes);
    if (old.strings().size() > finishes.size())
      strings.addAll(old.strings().subList(finishes.size(), old.strings().size()));
    stack.set(DataComponents.CUSTOM_MODEL_DATA,
        new CustomModelData(old.floats(), old.flags(), List.copyOf(strings), old.colors()));
  }
}
