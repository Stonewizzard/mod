package com.example.examplemod;

import com.example.examplemod.ArtifactProfile.Find;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** The tabs contain templates only. Never roll an owned item just because it lacks new data. */
public final class CreativePickaxeParts {
  public static final String PENDING = "examplemod:creative_pickaxe_roll";
  private static final String PENDING_ART = "examplemod:creative_finish";
  public static final List<Find> FINDS = List.of(Find.PICKAXE_LEFT, Find.PICKAXE_BRIDGE,
      Find.PICKAXE_RIGHT, Find.TOOL_CONNECTOR, Find.TOOL_HANDLE);
  private static final List<String> LABELS =
      List.of("Left Tip", "Head Bridge", "Right Tip", "Connector", "Handle");

  private CreativePickaxeParts() {}

  public static List<ItemStack> variants() {
    var result = new ArrayList<ItemStack>();
    for (var find : FINDS)
      for (int score : new int[] {0, 50, 100}) result.add(template(find, score));
    return result;
  }

  static ItemStack pickaxeTemplate() {
    var stack = new ItemStack(ArchaeologyContent.PICKAXE.get());
    CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.putBoolean(PENDING, true));
    stack.set(DataComponents.ITEM_NAME, Component.literal("Random Test Pickaxe"));
    stack.set(DataComponents.LORE, new ItemLore(List.of(
        Component.literal("Rolls five Unique parts when placed in inventory"),
        Component.literal("Random finishes, modifiers and scores from 0 to 100"))));
    return stack;
  }

  static ItemStack plain(Item item) {
    return display(new ItemStack(item));
  }

  static ItemStack display(ItemStack stack) {
    CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.putBoolean(PENDING_ART, true));
    return stack;
  }

  public static ItemStack template(Find find, int score) {
    if (!FINDS.contains(find)) throw new IllegalArgumentException("Not a pickaxe test part");
    score = Math.clamp(score, 0, 100);
    var stack = new ItemStack(ReconstructionContent.reward(find));
    var root = new CompoundTag();
    var record = new CompoundTag();
    record.putInt("Quality", score);
    record.putInt("Score", score);
    record.putInt("Rarity", 5);
    record.putString("Find", find.name());
    record.putBoolean("CreativeTest", true);
    root.put(ArtifactQuality.RECOVERED, record);
    root.putBoolean(PENDING, true);
    root.putBoolean(PENDING_ART, true);
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    stack.set(DataComponents.ITEM_NAME, Component.literal(
        "Random Test " + LABELS.get(FINDS.indexOf(find)) + " [" + score + "/100]"));
    stack.set(DataComponents.LORE, new ItemLore(List.of(
        Component.literal("Unique-tier rolls on entering inventory"),
        Component.literal("Excavation score: " + score + "/100"))));
    return stack;
  }

  /** A Creative mouse grab first lives only on the client's cursor. It may choose art, never stats. */
  public static boolean acquireFinish(ItemStack stack) {
    var custom = stack.get(DataComponents.CUSTOM_DATA);
    if (custom == null || !custom.contains(PENDING_ART)) return false;
    var find = ComponentWork.find(stack);
    if (find == null || !FINDS.contains(find)) return false;
    var root = custom.copyTag();
    var record = root.getCompoundOrEmpty(ArtifactQuality.RECOVERED);
    if (!record.contains(PickaxeFinishes.FIELD)) {
      var choices = PickaxeFinishes.designs(find);
      var finish = choices.get(ThreadLocalRandom.current().nextInt(choices.size()));
      record.putString(PickaxeFinishes.FIELD, finish);
      root.put(ArtifactQuality.RECOVERED, record);
      PickaxeFinishes.loose(stack, finish);
    }
    root.remove(PENDING_ART);
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    return true;
  }

  /** Number-key transfers bypass the cursor. Only the unique test templates get gameplay rolls. */
  public static boolean materialize(ItemStack stack, RandomSource random) {
    boolean changed = acquireFinish(stack);
    var custom = stack.get(DataComponents.CUSTOM_DATA);
    if (custom == null || !custom.contains(PENDING)) return changed;
    var root = custom.copyTag();
    if (!root.getBooleanOr(PENDING, false)) return changed;
    var find = ComponentWork.find(stack);
    if (find == null || !FINDS.contains(find)) return changed;
    var record = root.getCompoundOrEmpty(ArtifactQuality.RECOVERED);
    int score = Math.clamp(record.getIntOr("Quality", 0), 0, 100);
    long seed = random.nextLong();
    var profile = new ArtifactProfile(seed, 5, ArtifactProfile.Matrix.OBSIDIAN, find);
    record.putLong("Seed", seed);
    record.putInt("Rarity", 5);
    record.putString("Find", find.name());
    root.put(ArtifactQuality.RECOVERED, record);
    root.remove(PENDING);
    root.put(ArtifactModifiers.KEY, ArtifactModifiers.record(profile, score, ArtifactModifierCatalog.pool(find, 5)));
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    stack.set(DataComponents.LORE, new ItemLore(PickaxeModifiers.pieceLore(stack)));
    return true;
  }

  /** Use the anvil path so every rolled component can be recovered by refitting. */
  static boolean acquire(ItemStack stack, RandomSource random, HolderLookup.Provider registries) {
    if (!PickaxeProgression.supports(stack)) return materialize(stack, random);
    var custom = stack.get(DataComponents.CUSTOM_DATA);
    if (custom == null || !custom.contains(PENDING) || custom.contains(ArtifactQuality.ASSEMBLY)
        || !custom.copyTag().getBooleanOr(PENDING, false)) return false;

    var pieces = new ArrayList<ItemStack>();
    for (var find : FINDS) {
      var piece = template(find, random.nextInt(101));
      materialize(piece, random);
      pieces.add(piece);
    }
    var tool = PickaxeRefit.assemble(registries, pieces);
    if (tool.isEmpty()) return false;
    // The inventory owns this stack. Replace its template name, lore and pending data together.
    stack.applyComponents(tool.getComponents());
    return true;
  }

  /** Q directly over a catalog entry skips both the cursor and inventory. */
  static void dropped(EntityJoinLevelEvent event) {
    if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity drop)) return;
    var stack = drop.getItem();
    if (!(stack.getItem() instanceof AncientComponentItem) && !PickaxeProgression.supports(stack)) return;
    var copy = stack.copy();
    if (acquire(copy, drop.getRandom(), drop.level().registryAccess())) drop.setItem(copy);
  }
}
