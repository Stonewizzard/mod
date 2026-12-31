package com.example.examplemod;

import static com.example.examplemod.ArtifactProfile.Find.PICKAXE_LEFT;
import static com.example.examplemod.ArtifactProfile.Find.PICKAXE_RIGHT;

import com.example.examplemod.ArtifactProfile.Find;
import com.example.examplemod.SpecimenVolume.Crust;
import com.example.examplemod.SpecimenVolume.Pose;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Runs inside the equipment group's native Creative packet and modifier test. */
final class PickaxeFinishTests {
  private static final String SEAL = "examplemod:sealed_tip";
  private static final String BRONZE = "examplemod:bronze";
  private static final String FIRE = "examplemod:molten_fissure";
  private static final String ICE = "examplemod:ice_shard";

  private PickaxeFinishTests() {}

  static void run(GameTestHelper h, ServerPlayer player) {
    creative(h, player);
    var left = PickaxeFinishes.designs(PICKAXE_LEFT).contains(FIRE)
        ? field(h, PICKAXE_LEFT, FIRE, 0xffffa332, 14, 13)
        : field(h, PICKAXE_LEFT, BRONZE, 0xff3e726d, 14, 13);
    var right = PickaxeFinishes.designs(PICKAXE_RIGHT).contains(ICE)
        ? field(h, PICKAXE_RIGHT, ICE, 0xff3d779a, 13, 11)
        : field(h, PICKAXE_RIGHT, BRONZE, 0xff353b34, 14, 13);
    mixed(h, left, right);
    rejectStudyWrapper(h);
    legacy(h);
    previousDraws(h);
    System.out.println("PICKAXE_FINISH_CHECK: PASS: Creative cursor, hotbar packets, direct drops, "
        + "old and tampered seals, previous draw pools, copied study wrapper, exact embedded texels, "
        + "mixed assembly, codec and refit");
  }

  private static void creative(GameTestHelper h, ServerPlayer player) {
    player.setGameMode(GameType.CREATIVE);
    for (var find : CreativePickaxeParts.FINDS) {
      var item = ReconstructionContent.reward(find);
      for (int seed = 0; seed < 256; seed++) {
        var plain = CreativePickaxeParts.plain(item);
        CreativePickaxeParts.acquireFinish(plain);
        var slot = ReconstructionPattern.PICKAXE.partId(CreativePickaxeParts.FINDS.indexOf(find));
        String drawn = PickaxeFinishes.of(plain);
        String field = PickaxeFinishes.choose(find, seed);
        check(h, !drawn.equals(ICE) || find == PICKAXE_RIGHT, "Held ice study in Creative on " + slot);
        check(h, !drawn.equals(FIRE) || find == PICKAXE_LEFT, "Held molten study in Creative on " + slot);
        check(h, !field.equals(ICE) || find == PICKAXE_RIGHT, "Held ice study in geode on " + slot);
        check(h, !field.equals(FIRE) || find == PICKAXE_LEFT, "Held molten study in geode on " + slot);
      }
      var display = CreativePickaxeParts.plain(item);
      var catalog = display.copy();
      var cursor = display.copy();
      check(h, CreativePickaxeParts.acquireFinish(cursor), "Resolve the cursor copy");
      var selected = render(cursor);
      check(h, selected.size() == 1 && PickaxeFinishes.designs(find).contains(selected.getFirst()),
          "Unknown cursor finish on " + find);
      new ServerboundSetCreativeModeSlotPacket(36, cursor).handle(player.connection);
      new ServerboundSetCreativeModeSlotPacket(37, display.copy()).handle(player.connection);
      NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
      check(h, selected.equals(render(player.getInventory().getItem(0))), "Cursor appearance changed");
      var direct = player.getInventory().getItem(1);
      check(h, render(direct).equals(List.of(PickaxeFinishes.of(direct)))
              && PickaxeFinishes.designs(find).contains(PickaxeFinishes.of(direct))
              && ArtifactQuality.score(direct) == -1 && !ComponentWork.component(direct)
              && ArtifactModifiers.read(direct).isEmpty() && PickaxeRefit.slot(direct) == -1,
          "Plain Creative must get art without a score, gameplay rolls or refit eligibility");
      var saved = roundTrip(h, direct);
      player.getInventory().setItem(1, saved);
      NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
      check(h, ItemStack.matches(direct, saved) && ItemStack.matches(catalog, display)
              && !CreativePickaxeParts.materialize(saved, player.getRandom()),
          "Moving, saving and refreshing cannot reroll an acquired part");
      var old = new ItemStack(item);
      check(h, !CreativePickaxeParts.materialize(old, player.getRandom()) && render(old).isEmpty(),
          "Unmarked old components must retain their original display");

      var random = RandomSource.create(21);
      var template = CreativePickaxeParts.template(find, 50);
      CreativePickaxeParts.acquireFinish(template);
      var art = render(template);
      CreativePickaxeParts.materialize(template, random);
      check(h, render(template).equals(art) && !art.isEmpty()
              && ComponentWork.recovered(template).getLongOr("Seed", 0) == RandomSource.create(21).nextLong()
              && !ArtifactModifiers.read(template).isEmpty() && ArtifactQuality.score(template) == 50,
          "Cosmetics must not consume or replace a gameplay roll");
    }
    completedPickaxe(h, player);
    var stack = CreativePickaxeParts.plain(ReconstructionContent.LEFT.get());
    new ServerboundSetCreativeModeSlotPacket(-1, stack).handle(player.connection);
    var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3),
        drop -> drop.getItem().is(ReconstructionContent.LEFT.get()));
    check(h, drops.size() == 1 && render(drops.getFirst().getItem()).size() == 1,
        "Throwing directly from the catalog must resolve once");
    drops.getFirst().discard();
    player.getInventory().clearContent();
    player.setGameMode(GameType.SURVIVAL);
  }

  private static void completedPickaxe(GameTestHelper h, ServerPlayer player) {
    var display = CreativePickaxeParts.pickaxeTemplate();
    var inventory = player.getInventory();
    for (int slot : List.of(36, 37))
      new ServerboundSetCreativeModeSlotPacket(slot, display.copy()).handle(player.connection);
    NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
    var tool = inventory.getItem(0);
    var other = inventory.getItem(1);
    check(h, render(display).isEmpty() && PickaxeRefit.refittable(tool) && PickaxeRefit.refittable(other)
            && !ItemStack.matches(tool, other) && render(tool).size() == 5
            && !tool.get(DataComponents.CUSTOM_DATA).contains(CreativePickaxeParts.PENDING)
            && tool.getHoverName().equals(new ItemStack(ArchaeologyContent.PICKAXE.get()).getHoverName())
            && PickaxeProgression.read(tool).equals(new PickaxeProgression.State(1, 0, 0)),
        "Fresh test pickaxes must independently roll into completed level-one tools");
    var saved = roundTrip(h, tool);
    inventory.setItem(9, saved);
    inventory.setItem(0, ItemStack.EMPTY);
    NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
    check(h, ItemStack.matches(tool, inventory.getItem(9)), "Moving a complete tool rerolled it");
    for (int i : ReconstructionPattern.PICKAXE.slots) {
      var find = CreativePickaxeParts.FINDS.get(i);
      var incoming = CreativePickaxeParts.template(find, 100);
      CreativePickaxeParts.materialize(incoming, player.getRandom());
      var swap = PickaxeRefit.swap(player.registryAccess(), saved, incoming);
      check(h, swap != null && PickaxeRefit.slot(swap.returned()) == i
              && PickaxeFinishes.designs(find).contains(render(saved).get(i))
              && render(saved).get(i).equals(PickaxeFinishes.of(swap.returned()))
              && !ArtifactModifiers.read(swap.returned()).isEmpty(),
          "Missing random finish or gameplay rolls on fitted " + find);
    }
    new ServerboundSetCreativeModeSlotPacket(-1, display.copy()).handle(player.connection);
    var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3),
        drop -> drop.getItem().is(ArchaeologyContent.PICKAXE.get()));
    check(h, drops.size() == 1 && PickaxeRefit.refittable(drops.getFirst().getItem()),
        "Dropping a test pickaxe directly from the catalog must complete it");
    drops.getFirst().discard();
  }

  private static ItemStack field(GameTestHelper h, Find find, String id, int pixel, int x, int y) {
    long seed = 0;
    while (seed < 100000 && !PickaxeFinishes.choose(find, seed).equals(id)) seed++;
    var sample = roundTrip(h, SpecimenTip.sample(seed, 2, Crust.BADLANDS, Pose.FLAT, find));
    check(h, SpecimenTip.sealedFinish(sample).equals(id)
            && TipArtwork.forSample(sample).argb(x, y) == pixel
            && TipArtwork.forSample(sample).argb(-1, 13) == 0,
        "Embedded art must match the loose sprite for " + id);
    var piece = roundTrip(h, SpecimenTip.reward(sample, 92, 11));
    check(h, piece.is(ReconstructionContent.reward(find)) && PickaxeRefit.slot(piece) >= 0
            && PickaxeFinishes.of(piece).equals(id) && render(piece).equals(List.of(id))
            && ArtifactQuality.score(piece) == 92 && ArtifactModifiers.read(piece).equals(
                ArtifactModifiers.read(sample).stream().map(roll -> roll.withQuality(.92)).toList()),
        "A recovered tip keeps its original appearance and scales the original rolls");
    CustomData.update(DataComponents.CUSTOM_DATA, sample,
        root -> root.getCompoundOrEmpty(SEAL).putString(PickaxeFinishes.FIELD, "examplemod:unknown"));
    check(h, SpecimenTip.reward(sample, 92, 11).isEmpty(), "Reject a damaged seal");
    return piece;
  }

  private static void rejectStudyWrapper(GameTestHelper h) {
    var sample = SpecimenTip.sample(63, 2, Crust.BADLANDS, Pose.FLAT);
    var cuts = new BitSet();
    cuts.set(0, SpecimenVolume.CELLS);
    var cleared = new SpecimenVolume(cuts.toByteArray(), 4, false, Crust.BADLANDS, Pose.FLAT);
    SpecimenBlockEntity.write(sample, cleared, 11);
    check(h, !SpecimenTip.reward(sample, cleared, 11).isEmpty(), "A completed single find is payable");

    // Keep every payable field, including the valid v2 art seal. Change only the excavation format.
    var wrapper = sample.copy();
    CustomData.update(DataComponents.CUSTOM_DATA, wrapper,
        root -> root.getCompoundOrEmpty(SpecimenBlockEntity.KEY).putInt("Version", 2));
    check(h, !ArtifactModifiers.read(wrapper).isEmpty()
            && SpecimenTip.reward(wrapper, cleared, 11).isEmpty()
            && SpecimenTip.reward(wrapper, 96, 11).isEmpty(),
        "Neither recovery path may pay a v2 study wrapper even with an intact root seal and rolls");
  }

  private static void legacy(GameTestHelper h) {
    var study = new ExcavationStudy(new ArtifactProfile(51, 2, ArtifactProfile.Matrix.SHALE, PICKAXE_LEFT));
    var source = new ItemStack(ExampleMod.RARE_ANCIENT_ARTIFACT.get());
    study.write(source);
    CustomData.update(DataComponents.CUSTOM_DATA, source, root -> root.getCompoundOrEmpty(
        ArtifactProfile.KEY).putString(PickaxeFinishes.FIELD, "examplemod:withdrawn"));
    study.work(1, 44);
    study.write(source);
    check(h, PickaxeFinishes.of(ArchaeologyContent.reward(study, source)).equals("examplemod:withdrawn"),
        "A saved table study cannot reroll a previously sealed finish");
    var sample = SpecimenTip.sample(63, 2, Crust.BADLANDS, Pose.FLAT);
    CustomData.update(DataComponents.CUSTOM_DATA, sample, root -> {
      var seal = root.getCompoundOrEmpty(SEAL);
      seal.putInt("Version", 1);
      seal.remove("FinishEdition");
      seal.putString(PickaxeFinishes.FIELD, BRONZE);
    });
    var old = SpecimenTip.reward(roundTrip(h, sample), 83, 20);
    check(h, old.is(ReconstructionContent.LEFT.get()) && BRONZE.equals(PickaxeFinishes.of(old))
            && render(old).isEmpty(), "Preserve the legacy bronze seal and original item definition");
    CustomData.update(DataComponents.CUSTOM_DATA, sample, root -> {
      var seal = root.getCompoundOrEmpty(SEAL);
      seal.putInt("Version", 2);
      seal.putInt("FinishEdition", 1);
      seal.putString(PickaxeFinishes.FIELD, PickaxeFinishes.choose(PICKAXE_LEFT, 63, 1));
    });
    var previous = SpecimenTip.reward(roundTrip(h, sample), 83, 20);
    check(h, !previous.isEmpty() && PickaxeFinishes.of(previous).equals(SpecimenTip.sealedFinish(sample)),
        "Catalog extensions cannot change a sealed edition");
    CustomData.update(DataComponents.CUSTOM_DATA, sample,
        root -> root.getCompoundOrEmpty(SEAL).putInt("FinishEdition", Integer.MAX_VALUE));
    check(h, SpecimenTip.reward(sample, 100, 0).isEmpty(), "Reject an invalid edition without indexing it");
  }

  /** Seed one changed from molten to amber in edition 5. Test against fixed historical draws. */
  private static void previousDraws(GameTestHelper h) {
    var sample = SpecimenTip.sample(1, 2, Crust.BADLANDS, Pose.FLAT);
    var records = List.of(BRONZE, FIRE, FIRE, FIRE, "examplemod:amber_fern");
    for (int index = 0; index < records.size(); index++) {
      int edition = index + 1;
      var recorded = records.get(index);
      CustomData.update(DataComponents.CUSTOM_DATA, sample, root -> {
        var seal = root.getCompoundOrEmpty(SEAL);
        seal.putInt("FinishEdition", edition);
        seal.putString(PickaxeFinishes.FIELD, recorded);
      });
      var loaded = roundTrip(h, sample);
      var paid = SpecimenTip.reward(loaded, 94, 7);
      check(h, !paid.isEmpty(), "Rejecting valid historical draw in edition " + edition);
      var part = roundTrip(h, paid);
      check(h, PickaxeFinishes.of(part).equals(recorded) && render(part).equals(List.of(recorded))
              && ComponentWork.recovered(part).getIntOr("FinishEdition", 0) == edition,
          "Reopening edition " + edition + " changed its recorded draw");
      if (edition == 4) {
        check(h, TipArtwork.forSample(loaded).argb(14, 13) == 0xffffa332,
            "The old buried molten blade must still match the paid part");
        CustomData.update(DataComponents.CUSTOM_DATA, loaded,
            root -> root.getCompoundOrEmpty(SEAL).putString(PickaxeFinishes.FIELD, records.getLast()));
        check(h, SpecimenTip.reward(loaded, 94, 7).isEmpty(), "Do not accept a later draw on a prior seal");
      }
    }
  }

  private static void mixed(GameTestHelper h, ItemStack left, ItemStack right) {
    var registry = h.getLevel().registryAccess();
    var pieces = new ArrayList<ItemStack>();
    for (var find : CreativePickaxeParts.FINDS) {
      var profile = new ArtifactProfile(811, 2, ArtifactProfile.Matrix.SHALE, find);
      var sample = new ItemStack(ExampleMod.RARE_ANCIENT_ARTIFACT.get());
      profile.write(sample);
      var part = ArchaeologyContent.reward(new ExcavationStudy(profile), roundTrip(h, sample));
      check(h, render(part).equals(List.of(PickaxeFinishes.choose(find, 811))),
          "Table recovery lost the sealed finish");
      pieces.add(part);
    }
    pieces.set(0, left);
    pieces.set(2, right);
    var expected = pieces.stream().map(PickaxeFinishes::of).toList();
    var table = roundTrip(h, ArtifactQuality.assemble(pieces));
    var anvil = roundTrip(h, PickaxeRefit.assemble(registry, pieces));
    check(h, render(table).equals(expected) && render(anvil).equals(expected)
            && PickaxeModifiers.contributions(table).equals(PickaxeModifiers.contributions(anvil)),
        "Table and fitted pickaxes must display identical five-part art and gameplay rolls");
    // Change art alone on an otherwise identical test input to isolate any effects.
    var alternate = right.copy();
    // An unknown stored ID must round-trip too. The native selector falls back to bronze.
    String replacement = ICE.equals(PickaxeFinishes.of(right)) ? BRONZE : "examplemod:withdrawn";
    CustomData.update(DataComponents.CUSTOM_DATA, alternate,
        root -> root.getCompoundOrEmpty(ArtifactQuality.RECOVERED).putString(PickaxeFinishes.FIELD, replacement));
    PickaxeFinishes.loose(alternate, replacement);
    var swap = PickaxeRefit.swap(registry, anvil, alternate);
    var revised = new ArrayList<>(expected);
    revised.set(2, replacement);
    check(h, swap != null && ItemStack.matches(swap.returned(), right)
            && render(roundTrip(h, swap.tool())).equals(revised)
            && PickaxeModifiers.contributions(swap.tool()).equals(PickaxeModifiers.contributions(anvil))
            && ArtifactQuality.assemblyScore(swap.tool()) == ArtifactQuality.assemblyScore(anvil)
            && swap.tool().getMaxDamage() == anvil.getMaxDamage(),
        "Replacing the right tip must change its slot only and return the original tip");
  }

  private static List<String> render(ItemStack stack) {
    return stack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY).strings();
  }

  private static ItemStack roundTrip(GameTestHelper h, ItemStack item) {
    var ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
    var encoded = ItemStack.CODEC.encodeStart(ops, item).getOrThrow();
    var loaded = ItemStack.CODEC.parse(ops, encoded).getOrThrow();
    check(h, ItemStack.matches(item, loaded), "Native save and load changed an appearance");
    return loaded;
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }
}
