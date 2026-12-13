package com.example.examplemod;

import static com.example.examplemod.ArtifactProfile.Find.PICKAXE_LEFT;

import com.example.examplemod.SpecimenVolume.Crust;
import com.example.examplemod.SpecimenVolume.Pose;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** The specimen owns the discovery. Recovery supplies only the excavation result. */
public final class SpecimenTip {
  private static final String SEAL = "examplemod:sealed_tip";
  private static final String SHAPE = "examplemod:pickaxe_left_tip";
  private static final String FINISH = "examplemod:bronze";

  private SpecimenTip() {}

  public static ItemStack sample(long seed, int rarity, Crust crust, Pose pose) {
    return sample(seed, rarity, crust, pose, ArtifactProfile.Matrix.SANDSTONE);
  }

  /** Keep the original matrix when an untouched table find is excavated in the world. */
  public static ItemStack sample(
      long seed, int rarity, Crust crust, Pose pose, ArtifactProfile.Matrix matrix) {
    String orientation =
        switch (pose) {
          case FLAT -> "Flat";
          case UPRIGHT -> "Upright";
          case DIAGONAL -> "Diagonal";
          case CORE -> throw new IllegalArgumentException("A pickaxe tip needs a tip pose");
        };
    var profile = new ArtifactProfile(seed, Math.clamp(rarity, 0, 5), matrix, PICKAXE_LEFT);
    var stack = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
    profile.write(stack);
    SpecimenBlockEntity.write(stack, new SpecimenVolume(new byte[0], 0, false, crust, pose));

    var root = stack.get(DataComponents.CUSTOM_DATA).copyTag();
    root.put(SEAL, origin(profile, crust, pose));
    var pool = ArtifactModifierCatalog.pool(PICKAXE_LEFT, profile.rarity());
    root.put(ArtifactModifiers.KEY, ArtifactModifiers.record(profile, 100, pool));
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    stack.set(
        DataComponents.ITEM_NAME,
        Component.translatable(
            "item.examplemod.tip_specimen", orientation, crust == Crust.BADLANDS ? "Broad" : "Compact"));
    return stack;
  }

  private static CompoundTag origin(ArtifactProfile profile, Crust crust, Pose pose) {
    var tag = new CompoundTag();
    tag.putInt("Version", 1);
    tag.putString("ShapeId", SHAPE);
    tag.putString("NativeFinish", FINISH);
    tag.putString("Pose", pose.name());
    tag.putString("Crust", crust.name());
    tag.putString("Matrix", profile.matrix().name());
    tag.putString("Find", profile.find().name());
    tag.putInt("Rarity", profile.rarity());
    tag.putLong("Seed", profile.seed());
    return tag;
  }

  /** Never reroll a missing or damaged seal. The block owns the single successful claim. */
  public static ItemStack reward(ItemStack sample, SpecimenVolume volume, int strokes) {
    if (sample.getCount() != 1
        || !sample.is(ExampleMod.SPECIMEN_ITEM.get())
        || !volume.complete()
        || volume.hardened()
        || volume.pose() == Pose.CORE
        || strokes < 0
        || strokes > volume.cleared()) return ItemStack.EMPTY;

    var profile = ArtifactProfile.read(sample);
    if (profile.find() != PICKAXE_LEFT) return ItemStack.EMPTY;
    var root = sample.get(DataComponents.CUSTOM_DATA).copyTag();
    var recovered = root.getCompoundOrEmpty(SEAL);
    if (!recovered.equals(origin(profile, volume.crust(), volume.pose()))) return ItemStack.EMPTY;

    var record = root.getCompoundOrEmpty(ArtifactModifiers.KEY);
    var rolls = ArtifactModifiers.read(record);
    if (!PICKAXE_LEFT.name().equals(record.getStringOr("Part", ""))
        || !record.contains("Seed")
        || record.getLongOr("Seed", 0) != profile.seed()
        || rolls.isEmpty()
        || rolls.size() != record.getIntOr("Count", 0)) return ItemStack.EMPTY;

    int score = volume.condition();
    recovered.putInt("Quality", score);
    recovered.putInt("Score", score);
    recovered.putInt("Strokes", strokes);
    // Offers retain their sealed base values. Unveiling already uses the current part quality.
    record.putInt("ExcavationScore", score);
    ArtifactModifiers.writeRolls(
        record, rolls.stream().map(roll -> roll.withQuality(score / 100.0)).toList());

    var tip = new ItemStack(ReconstructionContent.LEFT.get());
    var data = new CompoundTag();
    data.put(ArtifactQuality.RECOVERED, recovered);
    data.put(ArtifactModifiers.KEY, record);
    tip.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    String grade = score >= 90 ? "Pristine " : score >= 75 ? "Fine " : "Worn ";
    tip.set(DataComponents.ITEM_NAME, Component.literal(grade).append(tip.getHoverName()));
    var customName = sample.get(DataComponents.CUSTOM_NAME);
    if (customName != null) tip.set(DataComponents.CUSTOM_NAME, customName);
    ArtifactQuality.showRecoveredScore(tip);
    PickaxeTooltips.markCurrent(tip);
    return tip;
  }
}
