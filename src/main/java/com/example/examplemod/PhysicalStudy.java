package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.BitSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Format 2. Persist individual seals, transforms, scores and claims in the one specimen stack.
 * The immutable layout and its ownership map survive all strokes in a session. Neither a packet
 * nor an item supplies cell addresses for a reward: the server looks them up from the hit.
 */
final class PhysicalStudy {
  private record Site(ItemStack seal, BuriedTip tip) {}

  static final class Layout {
    final PhysicalFormation bed;
    final BitSet cover;
    final Site[] sites;
    // Zero is ordinary stone, positive n is a find, negative n is its protective sand.
    private final byte[] labels;

    private Layout(PhysicalFormation bed) {
      this.bed = bed;
      cover = (BitSet) bed.rock.clone();
      labels = new byte[bed.grid.limit()];
      sites = new Site[bed.span == 3 && !(bed instanceof CoreFormation) ? 2 : 1];
    }

    private void add(int n, ItemStack seal, BuriedTip tip) {
      tip.mark(labels, cover, n);
      sites[n] = new Site(seal, tip);
    }

    private void finish() {
      for (var site : sites) site.tip.ventPockets(bed.grid, labels, cover);
    }

    int owner(int i) {
      return i < 0 || i >= labels.length ? -1 : Math.abs(labels[i]) - 1;
    }

    int color(int i, int stage, BitSet removed) {
      int n = labels[i];
      if (n < 0 && stage < 0) return -1;
      return n <= 0 ? bed.color(i, stage, removed) : sites[n - 1].tip.color(i);
    }

    int surface(int i, double x, double y, double z) {
      return sites[owner(i)].tip.surface(i, x, y, z);
    }

    BuriedTip.Transform transform(int n) {
      return sites[n].tip.transform;
    }
  }

  private record Progress(int score, int strokes, boolean claimed) {}

  final Layout layout;
  private final Progress[] results;
  private final int strokes;

  private PhysicalStudy(Layout layout, Progress[] results, int strokes) {
    this.strokes = strokes;
    this.layout = layout;
    this.results = results;
  }

  private static long seed(long first, int n) {
    return first + 0x9e3779b97f4a7c15L * n;
  }

  static SpecimenVolume fresh(ItemStack original) {
    int span = GeodeItem.span(original);
    var bed = PhysicalFormation.fromSeal(original.get(DataComponents.CUSTOM_DATA).copyTag(), span);
    if (bed == null) return null;
    if (bed.widePlacement()) {
      var spread = generate(original, bed, true);
      if (spread != null) return spread;
      // Retry with the fitted pockets on a clean layout. In particular, never carry
      // the first find's labels into the second attempt at a Massive pair.
    }
    return generate(original, bed, false);
  }

  private static SpecimenVolume generate(ItemStack original, PhysicalFormation bed, boolean spread) {
    var profile = ArtifactProfile.read(original);
    var layout = new Layout(bed);
    var progress = new Progress[layout.sites.length];
    boolean swap = new java.util.Random(profile.seed() ^ 0x516796024b777fa5L).nextBoolean();
    for (int n = 0; n < layout.sites.length; n++) {
      long id = seed(profile.seed(), n);
      var find = n == 0 ? ArtifactProfile.Find.PICKAXE_LEFT : ArtifactProfile.Find.PICKAXE_RIGHT;
      // The v1 sub-seal retains a legacy pose for provenance only. The stored transform is
      // the sole source of the spatial pose in a physical study.
      var seal = n == 0 ? original.copyWithCount(1)
          : SpecimenTip.sample(id, profile.rarity(), Crust.BADLANDS, Pose.FLAT, find);
      var art = TipArtwork.forSample(seal);
      var previous = n == 0 ? null : layout.sites[0].tip;
      var tip = spread
          ? BuriedTip.acrossBed(bed, art, id, layout.labels, previous)
          : BuriedTip.place(bed, art, swap ? 1 - n : n, id, layout.labels, previous);
      if (tip == null) return null;
      layout.add(n, seal, tip);
      progress[n] = new Progress(100, 0, false);
    }
    layout.finish();
    return new SpecimenVolume(new PhysicalStudy(layout, progress, 0), new BitSet());
  }

  static SpecimenVolume read(ItemStack stack, CompoundTag data) {
    int span = GeodeItem.span(stack);
    if (data.getIntOr("Span", 0) != span) return null;
    var saved = data.getListOrEmpty("Finds");
    String kind = data.getStringOr("Kind","");
    var bed = kind.equals("layered") && !saved.isEmpty()
        ? PhysicalFormation.fromSeal(saved.getCompoundOrEmpty(0).getCompoundOrEmpty("Seal"),span)
        : PhysicalFormation.of(kind,span);
    if (bed==null || !bed.kind.equals(kind)) return null;
    if (GeodeItem.tall(stack) != (bed.grid.height() > bed.grid.width())) return null;
    var current = bed;
    var cuts = data.getByteArray("Removed").orElse(null);
    if (cuts == null || cuts.length > bed.grid.limit() / 8) return null;
    var removed = BitSet.valueOf(cuts);
    // Unmarked Massive studies on the draft predate the new channel and comb.
    // Both ice arches appeared before revision tags. Their whole-cap masks distinguish them.
    if (span == 3 && data.getIntOr("Sculpt", 0) == 0) {
      if (bed instanceof IceFormation.Permafrost) bed = IceFormation.Permafrost.FIRST;
      if (bed instanceof SkyFormation.Eclipse) bed = SkyFormation.Eclipse.FIRST;
      if (bed instanceof AmberFormation.Sundew) bed = AmberFormation.Sundew.FIRST;
      if (bed instanceof AmberFormation.Copal) bed = AmberFormation.Copal.FIRST;
      if (bed instanceof IceFormation.Rime && !bed.valid(removed)) bed = IceFormation.Rime.FIRST;
    }
    var layout = new Layout(bed);
    if (saved.size() != layout.sites.length) return null;
    int strokes = data.getIntOr("Strokes", -1);
    if (strokes < 0 || strokes > removed.cardinality() || !layout.bed.valid(removed)) return null;
    var progress = new Progress[saved.size()];
    int unclaimed = 0, attributed = 0;
    var first = ArtifactProfile.read(stack);
    boolean core = bed instanceof CoreFormation;
    var primary = core ? ArtifactProfile.Find.RESONANT_CORE : ArtifactProfile.Find.PICKAXE_LEFT;
    if (!ArtifactProfile.sealed(stack) || first.find() != primary) return null;
    if (core && (first.rarity()!=1 || first.matrix()!=ArtifactProfile.Matrix.SANDSTONE)) return null;
    for (int n = 0; n < saved.size(); n++) {
      var site = saved.getCompoundOrEmpty(n);
      var seal = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
      var origin = site.getCompoundOrEmpty("Seal");
      // Nested samples may only be simple sealed finds. Never recursively parse another study.
      if (origin.getCompoundOrEmpty(SpecimenBlockEntity.KEY).getIntOr("Version", 0) != 1)
        return null;
      if (n == 0 && !(current instanceof RolledFormation) && PhysicalFormation.fromSeal(origin, span) != current) return null;
      seal.set(DataComponents.CUSTOM_DATA, CustomData.of(origin));
      var profile = ArtifactProfile.read(seal);
      if (!ArtifactProfile.sealed(seal)
          || profile.seed() != seed(first.seed(), n) || profile.rarity() != first.rarity()
          || core && profile.matrix()!=first.matrix()
          || profile.find() != (n == 0 ? primary : ArtifactProfile.Find.PICKAXE_RIGHT))
        return null;
      var pose = BuriedTip.Transform.load(site.getCompoundOrEmpty("Transform"));
      var tip = BuriedTip.raster(layout.bed, TipArtwork.forSample(seal), pose, layout.labels);
      if (tip == null) return null;
      layout.add(n, seal, tip);
      int score = site.getIntOr("Score", -1), count = site.getIntOr("Strokes", -1);
      if (score < 0 || score > 100 || count < 0 || count > strokes || !site.contains("Claimed")) return null;
      if ((100 - score) % 4 != 0 || 100 - score > count * 4) return null;
      attributed += count;
      boolean claimed = site.getBooleanOr("Claimed", true);
      if (core ? origin.contains(ArtifactModifiers.KEY) : claimed == origin.contains(ArtifactModifiers.KEY)) return null;
      if (!claimed) unclaimed++;
      progress[n] = new Progress(score, count, claimed);
    }
    layout.finish();
    var outside = (BitSet) removed.clone();
    outside.andNot(layout.cover);
    if (unclaimed == 0 || !outside.isEmpty() || attributed < strokes) return null;
    var study = new PhysicalStudy(layout, progress, strokes);
    for (int n = 0; n < saved.size(); n++)
      if (study.claimed(n) && (layout.bed.stage(removed) != 0 || study.grains(n, removed) > 0))
        return null;
    return new SpecimenVolume(study, removed);
  }

  CompoundTag save(byte[] removed) {
    var data = new CompoundTag();
    data.putInt("Version", 2);
    data.putString("Kind", layout.bed.kind);
    if (layout.bed.span == 3 && (layout.bed instanceof IceFormation.Permafrost
        || layout.bed instanceof SkyFormation.Eclipse || layout.bed instanceof AmberFormation.Sundew
        || layout.bed instanceof AmberFormation.Copal || layout.bed instanceof IceFormation.Rime)
        && layout.bed == PhysicalFormation.of(layout.bed.kind, 3)) data.putInt("Sculpt", 1);
    data.putInt("Span", layout.bed.grid.width() / SIZE);
    data.putByteArray("Removed", removed);
    data.putInt("Strokes", strokes);
    var finds = new ListTag();
    for (int n = 0; n < results.length; n++) {
      var tag = new CompoundTag();
      var site = layout.sites[n];
      var seal = site.seal.get(DataComponents.CUSTOM_DATA).copyTag();
      // The original finish and rigid transform still identify the void after collection.
      // Retire the payable modifier record as well as setting the claim flag.
      if (claimed(n)) seal.remove(ArtifactModifiers.KEY);
      tag.put("Seal", seal);
      tag.put("Transform", site.tip.transform.save());
      tag.putInt("Score", score(n));
      tag.putInt("Strokes", results[n].strokes);
      tag.putBoolean("Claimed", claimed(n));
      finds.add(tag);
    }
    data.put("Finds", finds);
    return data;
  }

  int size() {
    return results.length;
  }

  long seed(int n) {
    return ArtifactProfile.read(layout.sites[n].seal).seed();
  }

  int score(int n) {
    return results[n].score;
  }

  int condition() {
    int lowest = 100;
    for (var result : results) if (!result.claimed) lowest = Math.min(lowest, result.score);
    return lowest;
  }

  BitSet sand(int n) {
    return (BitSet) layout.sites[n].tip.dust.clone();
  }

  int grains(int n, BitSet removed) {
    var dust = layout.sites[n].tip.dust;
    int count = 0;
    for (int i = dust.nextSetBit(0); i >= 0; i = dust.nextSetBit(i + 1))
      if (!removed.get(i)) count++;
    return count;
  }

  Material material(int i, boolean locked) {
    int label = layout.labels[i];
    if (label > 0) return claimed(label - 1) ? Material.AIR : Material.BRONZE;
    // The outer crust seals the sand. A shallow tip must not leak an unusable brush target.
    if (label < 0) return locked ? Material.ROCK : Material.DUST;
    if (!layout.cover.get(i)) return Material.AIR;
    return locked ? Material.ROCK : layout.bed.material(i);
  }

  boolean claimed(int n) {
    return results[n].claimed;
  }

  int remaining() {
    int count = 0;
    for (var result : results) if (!result.claimed) count++;
    return count;
  }

  PhysicalStudy work(int hit, Stroke stroke) {
    int touched = stroke.riskMask();
    for (int i = stroke.cells().nextSetBit(0); i >= 0; i = stroke.cells().nextSetBit(i + 1)) {
      int n = layout.owner(i);
      if (n >= 0) touched |= 1 << n;
    }
    if (touched == 0) {
      // Charge an ordinary rock stroke to the nearest remaining discovery, never one collected.
      double nearest = Double.POSITIVE_INFINITY;
      for (int n = 0; n < size(); n++) {
        if (claimed(n)) continue;
        var p = layout.transform(n);
        double dx = x(hit) + .5 - p.x(), dy = y(hit) + .5 - p.y(), dz = z(hit) + .5 - p.z();
        double distance = dx * dx + dy * dy + dz * dz;
        if (distance < nearest) {
          nearest = distance;
          touched = 1 << n;
        }
      }
    }
    var next = results.clone();
    for (int n = 0; n < size(); n++) {
      if (claimed(n) || (touched & (1 << n)) == 0) continue;
      int penalty = (stroke.riskMask() & (1 << n)) == 0 ? 0 : stroke.damage();
      next[n] = new Progress(Math.max(0, score(n) - penalty), next[n].strokes + 1, false);
    }
    return new PhysicalStudy(layout, next, strokes + 1);
  }

  ItemStack reward(int n, ItemStack stack) {
    if (claimed(n)) return ItemStack.EMPTY;
    if (layout.bed instanceof CoreFormation) return new ItemStack(ArchaeologyContent.CORE.get());
    var seal = layout.sites[n].seal.copy();
    var name = stack.get(DataComponents.CUSTOM_NAME);
    if (name != null) seal.set(DataComponents.CUSTOM_NAME, name);
    var reward = SpecimenTip.reward(seal, score(n), results[n].strokes);
    if (!reward.isEmpty()) {
      var root = reward.get(DataComponents.CUSTOM_DATA).copyTag();
      var record = root.getCompoundOrEmpty(ArtifactQuality.RECOVERED);
      record.put("Transform", layout.transform(n).save());
      record.putString("Geode", layout.bed.kind);
      record.putInt("Span", layout.bed.grid.width() / SIZE);
      record.putInt("FindIndex", n);
      reward.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }
    return reward;
  }

  PhysicalStudy claim(int n) {
    var next = results.clone();
    next[n] = new Progress(score(n), next[n].strokes, true);
    return new PhysicalStudy(layout, next, strokes);
  }
}
