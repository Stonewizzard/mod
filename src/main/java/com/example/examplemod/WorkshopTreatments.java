package com.example.examplemod;

import com.example.examplemod.ArtifactModifiers.Roll;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** Reuses the prototype stations' eligibility and mutations. Stable codes survive a paused pour.
 * 0..7 address a primary roll, 8..15 a lock or extraction, and 16 is random annulment. */
final class WorkshopTreatments {
  private WorkshopTreatments() {}

  record Action(int code, String hint, ComponentStationKind station) {}

  static Action selected(List<Action> options, int choice) {
    for (var action : options) if (action.code == choice) return action;
    return null;
  }

  static boolean valid(ItemStack part, boolean donor) {
    if (part.getCount() != 1 || !ComponentWork.ready(part)) return false;
    var source = ComponentWork.recovered(part);
    int rarity = source.getIntOr("Rarity", -1);
    int quality = source.getIntOr("Quality", -1);
    if (rarity < 0 || rarity > 5 || quality < 0 || quality > 100 || source.getLong("Seed").isEmpty()
        || !ComponentWork.find(part).name().equals(source.getStringOr("Find", ""))) return false;
    var record = part.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(ArtifactModifiers.KEY);
    var rolls = ArtifactModifiers.read(record);
    if (!record.isEmpty() && (rolls.size() != record.getIntOr("Count", -1)
        || record.getIntOr("Version", 0) != 1
        || !ComponentWork.find(part).name().equals(record.getStringOr("Part", ComponentWork.find(part).name()))))
      return false;
    return !donor || !rolls.isEmpty() && ComponentWork.locked(part).isEmpty()
        && rolls.stream().allMatch(r -> PickaxeTrait.byId(r.id()) != null);
  }

  static List<Action> options(WorkshopKind kind, ItemStack target, ItemStack donor) {
    var out = new ArrayList<Action>();
    if (!valid(target, false)) return out;
    var rolls = ArtifactModifiers.read(target);
    switch (kind) {
      case STILL -> {
        for (int i = 0; i < rolls.size(); i++) {
          var r = rolls.get(i);
          if (!scalable(target, r)) continue;
          out.add(new Action(i, name(r) + " " + r.scaling() + " → " + next(r)
              + " • " + (1 + r.scaling().ordinal() / 2) + " measures", null));
        }
      }
      case BELL -> annulment(out, target);
      case TRANSFER, GRAFTING -> {
        if (kind == WorkshopKind.TRANSFER && donor.isEmpty()) annulment(out, target);
        if (!valid(donor, true)) break;
        if (kind == WorkshopKind.TRANSFER) {
          for (int i = 0; i < rolls.size(); i++) {
            var plan = upgrade(target, donor, rolls.get(i));
            if (plan != null) out.add(new Action(i, "Destroy donor • " + name(plan.before())
                + " T" + plan.before().tierRank() + " → T" + plan.after().tierRank(), null));
          }
        }
        var sources = ArtifactModifiers.read(donor);
        for (int i = 0; i < sources.size(); i++) {
          var source = sources.get(i);
          if (canExtract(target, donor, source)) out.add(new Action(i + 8,
              "Destroy donor • Add " + label(source), null));
        }
      }
      case UNVEILER -> {
        var offers = ComponentWork.offers(target);
        for (int i = 0; i < offers.size(); i++) {
          var r = offers.get(i);
          add(out, target, ComponentStationKind.UNVEILER, i,
              "Reveal " + name(r) + " T" + r.tierRank() + " [" + r.scaling() + "]");
        }
        for (int i = 0; i < rolls.size(); i++)
          add(out, target, ComponentStationKind.LOCKER, i + 8, "Permanently lock " + name(rolls.get(i)));
      }
      case BATH -> add(out, target, ComponentStationKind.RESTORER, 0,
          "Restore quality " + ArtifactQuality.score(target) + "% → "
              + Math.min(ComponentWork.MAX_QUALITY, ArtifactQuality.score(target) + ComponentWork.RESTORE_STEP) + "%");
      case INFLUENCE -> {
        for (int i = 0; i < ModifierInfluence.CHOICES.size(); i++)
          add(out, target, ComponentStationKind.INFLUENCER, i,
              "Permanent " + ModifierInfluence.choice(i).label + " • Reroll unlocked modifiers");
      }
      case SCULK -> add(out, target, ComponentStationKind.CORRUPTOR, 0,
          "100 XP • Risk loss • Corruption ends all work permanently");
      default -> {}
    }
    return out;
  }

  private static void annulment(List<Action> out, ItemStack target) {
    add(out, target, ComponentStationKind.ANULLER, 16, "Permanently lose one random unlocked roll");
  }

  static String label(Roll roll) {
    return name(roll) + " T" + roll.tierRank() + " [" + roll.scaling() + "]";
  }

  private static void add(List<Action> out, ItemStack part, ComponentStationKind station, int code, String hint) {
    if (ComponentWork.can(station, part, code % 8)) out.add(new Action(code, hint, station));
  }

  private static String name(Roll r) {
    var trait = PickaxeTrait.byId(r.id());
    return trait == null ? "Unknown" : PickaxeTooltips.label(trait);
  }

  private static boolean scalable(ItemStack target, Roll roll) {
    return PickaxeTrait.byId(roll.id()) != null && !ComponentWork.locked(target).equals(roll.id())
        && roll.scaling() != ModifierScaling.S;
  }

  private static ModifierScaling next(Roll roll) {
    return ModifierScaling.values()[roll.scaling().ordinal() + 1];
  }

  /** Patch just the selected growth letter, preserving strength, other rolls and extension keys. */
  static boolean infuse(ItemStack target, int choice) {
    if (!valid(target, false)) return false;
    var rolls = ArtifactModifiers.read(target);
    if (choice < 0 || choice >= rolls.size()) return false;
    var roll = rolls.get(choice);
    if (!scalable(target, roll)) return false;
    var root = target.get(DataComponents.CUSTOM_DATA).copyTag();
    var record = root.getCompoundOrEmpty(ArtifactModifiers.KEY);
    var entries = record.getCompoundOrEmpty("Rolls");
    var row = entries.getCompoundOrEmpty(Integer.toString(choice));
    row.putString("Scaling", next(roll).name());
    entries.put(Integer.toString(choice), row);
    record.put("Rolls", entries);
    root.put(ArtifactModifiers.KEY, record);
    ComponentWork.finish(target, root, ComponentWork.state(target), name(roll) + " raised to " + next(roll));
    return true;
  }

  private static TierTransfer upgrade(ItemStack target, ItemStack donor, Roll roll) {
    var trait = PickaxeTrait.byId(roll.id());
    if (trait == null || trait.growth != PickaxeTrait.Growth.NUMERIC) return null;
    double quality = ArtifactQuality.score(target) / 100.0;
    var plan = TierTransfer.preview(target, donor, roll.id()).orElse(null);
    if (plan == null) return null;
    double before = new PickaxeModifiers.Contribution("", trait, plan.before(), quality, 0).base();
    double after = new PickaxeModifiers.Contribution("", trait, plan.after(), quality, 0).base();
    return Math.min(trait.cap, after) > Math.min(trait.cap, before) ? plan : null;
  }

  private static int rarity(ItemStack part) {
    return ComponentWork.recovered(part).getIntOr("Rarity", -1);
  }

  /** Extraction fills one real vacancy. It cannot evade rarity, influence or exclusion groups,
   * replace a pending ancient choice or import an undocumented strength band. */
  private static boolean canExtract(ItemStack target, ItemStack donor, Roll source) {
    var find = ComponentWork.find(target);
    var influence = ComponentInfluences.current(target);
    var rolls = ArtifactModifiers.read(target);
    if (rolls.size() >= ArtifactModifierCatalog.pool(find, rarity(target), influence).rolls()
        || rolls.stream().anyMatch(AncientModifiers::ancient)) return false;
    var donorPool = ArtifactModifierCatalog.pool(ComponentWork.find(donor), rarity(donor),
        ComponentInfluences.current(donor));
    return donorPool.entries().stream().anyMatch(d -> d.contains(source, rarity(donor)))
        && AncientModifiers.eligible(find, rarity(target), rolls, influence)
            .stream().anyMatch(d -> d.contains(source, rarity(target)));
  }

  static boolean transfer(ItemStack target, ItemStack donor, int choice) {
    if (!valid(target, false) || !valid(donor, true) || choice < 0 || target == donor) return false;
    var rolls = ArtifactModifiers.read(target);
    if (choice < 8) {
      if (choice >= rolls.size()) return false;
      var plan = upgrade(target, donor, rolls.get(choice));
      return plan != null && plan.commit(target, donor);
    }
    var sources = ArtifactModifiers.read(donor);
    if (choice - 8 >= sources.size()) return false;
    var source = sources.get(choice - 8);
    if (!canExtract(target, donor, source)) return false;
    var root = target.get(DataComponents.CUSTOM_DATA).copyTag();
    var record = root.getCompoundOrEmpty(ArtifactModifiers.KEY);
    var entries = record.getCompoundOrEmpty("Rolls");
    var added = source.withQuality(ArtifactQuality.score(target) / 100.0);
    var row = ArtifactModifiers.writeRolls(new CompoundTag(), List.of(added))
        .getCompoundOrEmpty("Rolls").getCompoundOrEmpty("0");
    entries.put(Integer.toString(rolls.size()), row);
    record.putInt("Version", 1);
    record.putInt("Count", rolls.size() + 1);
    record.put("Rolls", entries);
    root.put(ArtifactModifiers.KEY, record);
    ComponentWork.finish(target, root, ComponentWork.state(target), "Extracted " + name(added));
    donor.shrink(1);
    return true;
  }
}
