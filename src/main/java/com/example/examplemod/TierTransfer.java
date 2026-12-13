package com.example.examplemod;

import com.example.examplemod.ArtifactModifiers.Roll;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** A server-owned preview of sacrificing one recovered part to strengthen a single existing roll. */
public final class TierTransfer {
    private final ItemStack originalTarget;
    private final ItemStack originalDonor;
    private final Roll before;
    private final Roll after;

    private TierTransfer(ItemStack target, ItemStack donor, Roll recipient, Roll source) {
        originalTarget = target.copy();
        originalDonor = donor.copy();
        before = recipient;
        after = new Roll(recipient.id(), source.value(), recipient.qualityScale(), recipient.scaling(),
            source.tierId(), source.tierRank());
    }

    public Roll before() { return before; }
    public Roll after() { return after; }

    /** A donor is lost in full, so protect even its unrelated locks and unresolved ancient choices. */
    public static Optional<TierTransfer> preview(ItemStack target, ItemStack donor, String modifierId) {
        if (target == donor || target.getCount() != 1 || donor.getCount() != 1
                || !ComponentWork.ready(target) || !ComponentWork.ready(donor)
                || ComponentWork.locked(target).equals(modifierId) || !ComponentWork.locked(donor).isEmpty()
                || ArtifactModifiers.read(donor).stream().anyMatch(AncientModifiers::ancient)) {
            return Optional.empty();
        }
        var recipient = selected(target, modifierId);
        var source = selected(donor, modifierId);
        // T1 is strongest. Adjacent bands can touch, so check the raw improvement too.
        if (recipient == null || source == null || source.tierRank() >= recipient.tierRank()
                || source.value() <= recipient.value()) return Optional.empty();
        return Optional.of(new TierTransfer(target, donor, recipient, source));
    }

    private static Roll selected(ItemStack stack, String modifierId) {
        var recovered = ComponentWork.recovered(stack);
        var find = ComponentWork.find(stack);
        int rarity = recovered.getIntOr("Rarity", -1);
        if (!find.name().equals(recovered.getStringOr("Find", "")) || rarity < 0 || rarity > 5) return null;
        var record = stack.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(ArtifactModifiers.KEY);
        if (record.contains("Part") && !find.name().equals(record.getStringOr("Part", ""))) return null;
        var rolls = ArtifactModifiers.read(record);
        if (rolls.size() != record.getIntOr("Count", -1)) return null;
        var matching = rolls.stream().filter(r -> r.id().equals(modifierId)).toList();
        if (matching.size() != 1) return null;
        var roll = matching.getFirst();
        // Rarity gates natural rolls. A previous reforge can put a stronger band on a common part.
        var pool = ArtifactModifierCatalog.pool(find, rarity, ComponentInfluences.current(stack));
        return pool.entries().stream().filter(d -> d.id().equals(modifierId))
            .flatMap(d -> d.tiers().stream())
            .anyMatch(t -> t.id().equals(roll.tierId()) && t.rank() == roll.tierRank()
                && roll.value() >= t.minimum() && roll.value() <= t.maximum()) ? roll : null;
    }

    /**
     * Pass the two live slots on the server thread. A stale preview changes neither input.
     * On success, the caller must mark the containing inventory dirty and sync it.
     */
    public boolean commit(ItemStack target, ItemStack donor) {
        if (target == donor || !ItemStack.matches(originalTarget, target) || !ItemStack.matches(originalDonor, donor)) return false;
        var root = target.get(DataComponents.CUSTOM_DATA).copyTag();
        var record = root.getCompoundOrEmpty(ArtifactModifiers.KEY);
        var entries = record.getCompoundOrEmpty("Rolls");
        // Patch only the three strength fields. Keep all other saved metadata, including unknown keys.
        int index = ArtifactModifiers.read(record).indexOf(before);
        if (index < 0) return false;
        var row = entries.getCompoundOrEmpty(Integer.toString(index));
        row.putString("ValueTier", after.tierId());
        row.putInt("TierRank", after.tierRank());
        row.putDouble("Value", after.value());
        entries.put(Integer.toString(index), row);
        record.put("Rolls", entries);
        root.put(ArtifactModifiers.KEY, record);
        String message = PickaxeTooltips.label(PickaxeTrait.byId(after.id())) + " reforged to T" + after.tierRank();
        ComponentWork.finish(target, root, ComponentWork.state(target), message);
        donor.shrink(1);
        return true;
    }
}
