package com.example.examplemod;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;

/** Pure plans for the Ancient Anvil. The caller commits all inputs and both outputs together. */
public final class PickaxeRefit {
  private static final ReconstructionPattern PATTERN = ReconstructionPattern.PICKAXE;
  private static final Codec<List<ItemStack>> PIECES = ItemStack.CODEC.listOf();

  public record Swap(ItemStack tool, ItemStack returned) {}

  private PickaxeRefit() {}

  /** Each slot accepts one genuine recovered component or its plain forged counterpart. */
  public static int slot(ItemStack piece) {
    if (piece.getCount() != 1) return -1;
    var root = piece.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    if (root.contains(ArtifactQuality.ASSEMBLY) || root.contains(CreativePickaxeParts.PENDING)) return -1;
    for (int i : PATTERN.slots) {
      if (piece.is(ForgedFittings.item(i))) {
        if (root.contains(ArtifactQuality.RECOVERED)
            || root.contains(ArtifactModifiers.KEY)
            || root.contains(ComponentWork.KEY)) return -1;
        return i;
      }
      if (piece.is(PATTERN.part(i))) {
        var recovered = root.getCompoundOrEmpty(ArtifactQuality.RECOVERED);
        var find = ComponentWork.find(piece);
        int quality = recovered.getIntOr("Quality", -1);
        int rarity = recovered.getIntOr("Rarity", -1);
        if (find == null
            || !find.name().equals(recovered.getStringOr("Find", ""))
            || !recovered.contains("Seed")
            || quality < 0 || quality > 100
            || rarity < 0 || rarity > 5) return -1;
        return i;
      }
    }
    return -1;
  }

  // The Reconstruction Table stores part summaries only. Never invent missing original stacks.
  public static boolean refittable(ItemStack tool) {
    if (tool.getCount() != 1 || PickaxeModifiers.pattern(tool) != PATTERN) return false;
    var record = tool.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(ArtifactQuality.ASSEMBLY);
    return record.getIntOr("Version", 0) == 1
        && record.getIntOr("RefitVersion", 0) == 1
        && record.getListOrEmpty("FittedParts").size() == PATTERN.parts.size();
  }

  public static ItemStack assemble(HolderLookup.Provider registries, List<ItemStack> pieces) {
    return fit(registries, new ItemStack(PATTERN.output()), pieces);
  }

  public static Swap swap(HolderLookup.Provider registries, ItemStack tool, ItemStack incoming) {
    int index = slot(incoming);
    if (index < 0 || !refittable(tool)) return null;
    var record = tool.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(ArtifactQuality.ASSEMBLY);
    var ops = registries.createSerializationContext(NbtOps.INSTANCE);
    var saved = PIECES.parse(ops, record.getListOrEmpty("FittedParts")).result();
    if (saved.isEmpty() || !valid(saved.get())) return null;

    // An inconsistent summary could detach a different item from the one contributing bonuses.
    record.remove("RefitVersion");
    record.remove("FittedParts");
    // The first trial captured all stacks but omitted default display IDs on the summary.
    if (!record.equals(summary(saved.get()))
        && !record.equals(ArtifactQuality.assemblyRecord(PATTERN, saved.get()))) return null;

    var pieces = new ArrayList<>(saved.get());
    var removed = pieces.set(index, incoming);
    var result = fit(registries, tool.copy(), pieces);
    if (result.isEmpty() || tool.getDamageValue() >= result.getMaxDamage()) return null;
    return new Swap(result, removed);
  }

  private static boolean valid(List<ItemStack> pieces) {
    if (pieces.size() != PATTERN.parts.size()) return false;
    boolean ancientHead = false;
    for (int i : PATTERN.slots) {
      if (slot(pieces.get(i)) != i) return false;
      if (i < 3 && pieces.get(i).is(PATTERN.part(i))) ancientHead = true;
    }
    return ancientHead;
  }

  private static net.minecraft.nbt.CompoundTag summary(List<ItemStack> pieces) {
    var record = ArtifactQuality.assemblyRecord(PATTERN, pieces);
    var parts = record.getCompoundOrEmpty("Parts");
    for (int slot : PATTERN.slots) {
      var entry = parts.getCompoundOrEmpty(PATTERN.parts.get(slot));
      // Existing table pieces predate finishes. Identify their original art without
      // inventing a collectible finish on the removable stack.
      if (!entry.contains("ShapeId")) entry.putString("ShapeId", entry.getStringOr("Item", ""));
      if (!entry.contains("NativeFinish"))
        entry.putString("NativeFinish", pieces.get(slot).is(ForgedFittings.item(slot))
            ? "examplemod:forged_iron" : "examplemod:legacy");
    }
    return record;
  }

  private static ItemStack fit(
      HolderLookup.Provider registries, ItemStack result, List<ItemStack> pieces) {
    if (!valid(pieces)) return ItemStack.EMPTY;
    var ops = registries.createSerializationContext(NbtOps.INSTANCE);
    var encoded = PIECES.encodeStart(ops, pieces).result();
    // Components without a persistent codec must never disappear into an assembled tool.
    if (encoded.isEmpty()) return ItemStack.EMPTY;
    var decoded = PIECES.parse(ops, encoded.get()).result();
    if (decoded.isEmpty() || decoded.get().size() != pieces.size()) return ItemStack.EMPTY;
    for (int i : PATTERN.slots)
      if (!ItemStack.matches(pieces.get(i), decoded.get().get(i))) return ItemStack.EMPTY;
    var record = summary(pieces);
    record.putInt("RefitVersion", 1);
    record.put("FittedParts", encoded.get());
    // Keep growth by slot and modifier ID. Removed modifiers' counters stay dormant on this tool.
    var root = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    root.put(ArtifactQuality.ASSEMBLY, record);
    result.set(DataComponents.CUSTOM_DATA, CustomData.of(root));

    var model = result.get(DataComponents.CUSTOM_MODEL_DATA);
    if (model == null) model = new CustomModelData(List.of(), List.of(), List.of(), List.of());
    var flags = new ArrayList<>(model.flags());
    while (flags.size() < pieces.size()) flags.add(false);
    for (int i : PATTERN.slots) flags.set(i, pieces.get(i).is(ForgedFittings.item(i)));
    result.set(DataComponents.CUSTOM_MODEL_DATA,
        new CustomModelData(model.floats(), List.copyOf(flags), model.strings(), model.colors()));
    PickaxeFinishes.assemble(result, record);
    PickaxeModifiers.applyToAssembly(result);
    return result;
  }
}
