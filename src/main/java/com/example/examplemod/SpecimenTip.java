package com.example.examplemod;

import static com.example.examplemod.ArtifactProfile.Find.PICKAXE_LEFT;
import static com.example.examplemod.ArtifactProfile.Find.PICKAXE_RIGHT;

import com.example.examplemod.ArtifactProfile.Find;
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
  private static final String EDITION = "FinishEdition";

  private SpecimenTip() {}

  public static ItemStack sample(long seed, int rarity, Crust crust, Pose pose) {
    return sample(seed, rarity, crust, pose, PICKAXE_LEFT);
  }

  /** The study chooses the component independently of its finish. */
  public static ItemStack sample(long seed, int rarity, Crust crust, Pose pose, Find find) {
    if (find != PICKAXE_LEFT && find != PICKAXE_RIGHT) throw new IllegalArgumentException("Not a tip");
    if (pose == Pose.CORE) throw new IllegalArgumentException("A pickaxe tip needs a tip pose");
    var profile = new ArtifactProfile(seed, Math.clamp(rarity, 0, 5), ArtifactProfile.Matrix.SANDSTONE, find);
    var stack = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
    profile.write(stack);
    SpecimenBlockEntity.write(stack, new SpecimenVolume(new byte[0], 0, false, crust, pose));

    var root = stack.get(DataComponents.CUSTOM_DATA).copyTag();
    root.put(SEAL, origin(profile, crust, pose, PickaxeFinishes.edition()));
    var pool = ArtifactModifierCatalog.pool(find, profile.rarity());
    root.put(ArtifactModifiers.KEY, ArtifactModifiers.record(profile, 100, pool));
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    return stack;
  }

  public static String sealedFinish(ItemStack sample) {
    return sample.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
        .getCompoundOrEmpty(SEAL).getStringOr(PickaxeFinishes.FIELD, PickaxeFinishes.ORIGINAL);
  }

  // Edition zero reproduces the original version-one seal byte for byte.
  private static CompoundTag origin(ArtifactProfile profile, Crust crust, Pose pose, int edition) {
    var tag = new CompoundTag();
    tag.putInt("Version", edition == 0 ? 1 : 2);
    if (edition != 0) tag.putInt(EDITION, edition);
    tag.putString("ShapeId", profile.find() == PICKAXE_RIGHT
        ? "examplemod:pickaxe_right_tip" : "examplemod:pickaxe_left_tip");
    tag.putString(PickaxeFinishes.FIELD, edition == 0 ? PickaxeFinishes.ORIGINAL
        : PickaxeFinishes.choose(profile.find(), profile.seed(), edition));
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
    if (!volume.complete() || strokes > volume.cleared()) return ItemStack.EMPTY;
    return recover(sample, volume, volume.condition(), strokes);
  }

  /** For multi-find studies only. The owning study verifies exposure and commits the claim. */
  static ItemStack reward(ItemStack sample, int score, int strokes) {
    return recover(sample, SpecimenBlockEntity.read(sample), score, strokes);
  }

  private static ItemStack recover(ItemStack sample, SpecimenVolume volume, int score, int strokes) {
    if (sample.getCount() != 1
        || !sample.is(ExampleMod.SPECIMEN_ITEM.get())
        || volume.hardened()
        || volume.pose() == Pose.CORE
        || score < 0 || score > 100 || strokes < 0) return ItemStack.EMPTY;

    var root = sample.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    // Only individual v1 volumes carry payable seals. A study wrapper can retain a
    // copy of the original seal even after an inner find has been collected.
    if (root.getCompoundOrEmpty(SpecimenBlockEntity.KEY).getIntOr("Version", 0) != 1) return ItemStack.EMPTY;
    var profile = ArtifactProfile.read(sample);
    if (profile.find() != PICKAXE_LEFT && profile.find() != PICKAXE_RIGHT) return ItemStack.EMPTY;
    var recovered = root.getCompoundOrEmpty(SEAL);
    int edition = recovered.getIntOr(EDITION, 0);
    if (edition < 0 || edition > PickaxeFinishes.edition()
        || !recovered.equals(origin(profile, volume.crust(), volume.pose(), edition))) return ItemStack.EMPTY;

    var record = root.getCompoundOrEmpty(ArtifactModifiers.KEY);
    var rolls = ArtifactModifiers.read(record);
    if (!profile.find().name().equals(record.getStringOr("Part", ""))
        || !record.contains("Seed")
        || record.getLongOr("Seed", 0) != profile.seed()
        || rolls.isEmpty()
        || rolls.size() != record.getIntOr("Count", 0)) return ItemStack.EMPTY;

    recovered.putInt("Quality", score);
    recovered.putInt("Score", score);
    recovered.putInt("Strokes", strokes);
    // Offers retain their sealed base values. Unveiling already uses the current part quality.
    record.putInt("ExcavationScore", score);
    ArtifactModifiers.writeRolls(
        record, rolls.stream().map(roll -> roll.withQuality(score / 100.0)).toList());

    var tip = new ItemStack(ReconstructionContent.reward(profile.find()));
    var data = new CompoundTag();
    data.put(ArtifactQuality.RECOVERED, recovered);
    data.put(ArtifactModifiers.KEY, record);
    tip.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    if (edition != 0) PickaxeFinishes.loose(tip, recovered.getStringOr(PickaxeFinishes.FIELD, ""));
    String grade = score >= 90 ? "Pristine " : score >= 75 ? "Fine " : "Worn ";
    tip.set(DataComponents.ITEM_NAME, Component.literal(grade).append(tip.getHoverName()));
    var customName = sample.get(DataComponents.CUSTOM_NAME);
    if (customName != null) tip.set(DataComponents.CUSTOM_NAME, customName);
    ArtifactQuality.showRecoveredScore(tip);
    PickaxeTooltips.markCurrent(tip);
    return tip;
  }
}
