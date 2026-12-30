package com.example.examplemod;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Read only recorded observations. A bare or legacy piece can still be examined without a score. */
public record LabPart(int excavated, int current, int strokes, String matrix, String crust) {
  static boolean accepts(ItemStack stack) {
    return !stack.isEmpty() && ComponentWork.find(stack) != null;
  }

  public static LabPart read(ItemStack piece) {
    var origin = ComponentWork.recovered(piece);
    int score = origin.getIntOr("Quality", -1);
    if (score < 0 || score > 100) score = -1;
    int current = score < 0 ? -1 : ArtifactQuality.score(piece);
    int strokes = Math.max(-1, origin.getIntOr("Strokes", -1));
    String matrix = origin.getStringOr("Matrix", "");
    String crust = origin.getStringOr("Crust", "");
    return new LabPart(score, current, strokes, known(matrix, ArtifactProfile.Matrix.values()),
        known(crust, SpecimenVolume.Crust.values()));
  }

  private static String known(String raw, Enum<?>[] types) {
    for (var type : types) if (type.name().equals(raw)) return raw;
    return "";
  }

  // Keep visual components as supplied. Never send the sealed origin, seed, rolls, or offers
  // with a microscope update. The server retains the exact input stack in the world save.
  static ItemStack display(ItemStack source) {
    if (source.isEmpty()) return ItemStack.EMPTY;
    var image = new ItemStack(source.getItem());
    var model = source.get(DataComponents.ITEM_MODEL);
    if (model != null) image.set(DataComponents.ITEM_MODEL, model);
    var finish = source.get(DataComponents.CUSTOM_MODEL_DATA);
    if (finish != null) image.set(DataComponents.CUSTOM_MODEL_DATA, finish);
    image.set(DataComponents.ITEM_NAME, Component.literal(source.getHoverName().getString()));
    var info = read(source);
    var tag = new CompoundTag();
    var recorded = new CompoundTag();
    if (info.excavated >= 0) recorded.putInt("Quality", info.excavated);
    if (info.strokes >= 0) recorded.putInt("Strokes", info.strokes);
    if (!info.matrix.isEmpty()) recorded.putString("Matrix", info.matrix);
    if (!info.crust.isEmpty()) recorded.putString("Crust", info.crust);
    if (!recorded.isEmpty()) tag.put(ArtifactQuality.RECOVERED, recorded);
    if (info.current >= 0 && info.current != info.excavated) {
      var restored = new CompoundTag();
      restored.putInt("Quality", info.current);
      tag.put(ComponentWork.KEY, restored);
    }
    if (!tag.isEmpty()) image.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    return image;
  }
}
