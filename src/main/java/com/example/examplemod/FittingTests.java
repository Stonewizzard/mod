package com.example.examplemod;

import static com.example.examplemod.AnvilSlot.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Refit a worn Survival pickaxe, reloading the anvil between the two strikes at each socket. */
public final class FittingTests extends GameTestInstance {
  private static final List<AnvilSlot> COPPER =
      List.of(WEST_INNER, NORTH_INNER, EAST_INNER, SOUTH_INNER, SOUTH_OUTER);
  private static final List<AnvilSlot> PICK =
      List.of(WEST_INNER, CENTER, EAST_INNER, SOUTH_INNER, SOUTH_OUTER);

  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:fitting_environment"));
    event.registerTest(
        Identifier.parse("examplemod:pickaxe_fittings"),
        new FittingTests(
            new TestData<>(
                env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
                200, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private FittingTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Forge fittings and refit five slots on a worn ancient pickaxe");
  }

  @Override
  public void run(GameTestHelper h) {
    checkSourceRates(h);
    var level = h.getLevel();
    // The six-block no-spill check reaches past an 8-block plot. Keep the entire
    // search volume above the ground fixtures and below the canopy.
    var pos = h.absolutePos(new BlockPos(3, 104, 3));
    check(h, level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(6)).isEmpty(),
        "Fitting bench must start with no unrelated drops nearby");
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(pos.getX() + 5, pos.getY() + 2, pos.getZ() + 5);
    player.setItemInHand(MAIN_HAND, new ItemStack(AncientAnvilContent.IRON_FORGE_HAMMER.get()));
    level.setBlock(pos, AncientAnvilContent.ANVIL.get().defaultBlockState(), 3);
    AncientAnvilBlockEntity.refresh(level, pos, level.getBlockState(pos));
    var anvil = (AncientAnvilBlockEntity) level.getBlockEntity(pos);
    var bench = new Bench(h, anvil, player);
    var parts = new ArrayList<ItemStack>();
    for (int i = 0; i < 5; i++) {
      anvil.placeInput(CENTER, new ItemStack(Items.IRON_INGOT));
      anvil.placeInput(COPPER.get(i), new ItemStack(Items.COPPER_INGOT));
      if (i == 0) {
        bench.refuse("An empty bank cannot forge a fitting");
        anvil.insertExperience(100, false);
      }
      bench.hit(false);
      bench.hit(true);
      var fitting = bench.collect();
      check(h, fitting.is(ForgedFittings.item(i)) && PickaxeRefit.slot(fitting) == i
              && !ComponentWork.component(fitting) && ArtifactModifiers.read(fitting).isEmpty(),
          "The copper position selects one plain fitting for slot " + i);
      parts.add(fitting);
    }

    for (int i = 0; i < 5; i++) anvil.placeInput(PICK.get(i), parts.get(i));
    bench.refuse("A pickaxe needs a recovered head piece");
    var spare = anvil.takeInput(WEST_INNER);
    var exhausted = new ArrayList<>(parts);
    exhausted.set(0, excavatedTip(100));
    var dormant = PickaxeRefit.assemble(level.registryAccess(), exhausted);
    check(h, PickaxeRefit.refittable(dormant) && PickaxeModifiers.headQuality(dormant) == 0
            && PickaxeModifiers.contributions(dormant).stream().allMatch(c -> c.base() == 0),
        "A zero-quality tip retains its provenance but grants no bonus");
    var tip = excavatedTip(4);
    check(h, tip.is(ReconstructionContent.LEFT.get()) && ArtifactQuality.score(tip) == 96,
        "Use the recovered left tip, including excavation damage");
    anvil.placeInput(WEST_INNER, parts.get(2));
    bench.refuse("A right fitting cannot fill a left socket");
    anvil.takeInput(WEST_INNER);
    anvil.placeInput(WEST_INNER, tip);
    anvil.placeInput(NORTH_INNER, new ItemStack(Items.COPPER_INGOT));
    bench.refuse("Reject surplus items before consuming work");
    anvil.takeInput(NORTH_INNER);
    for (int i = 1; i <= 4; i++) bench.hit(i == 4);
    var other = h.makeMockServerPlayerInLevel();
    other.setGameMode(GameType.SURVIVAL);
    other.snapTo(pos.getX() - 2, pos.getY() + 1, pos.getZ() + .5);
    other.setItemInHand(MAIN_HAND, new ItemStack(AncientAnvilContent.IRON_FORGE_HAMMER.get()));
    check(h, !AnvilWork.strike(anvil, other, MAIN_HAND) && other.getMainHandItem().getDamageValue() == 0,
        "A second player cannot forge against a completed tool");
    var tool = bench.collect();
    var records = tool.get(DataComponents.CUSTOM_DATA).copyTag()
        .getCompoundOrEmpty(ArtifactQuality.ASSEMBLY).getCompoundOrEmpty("Parts");
    var ids = ReconstructionPattern.PICKAXE.parts;
    check(h, records.getCompoundOrEmpty(ids.get(0)).getStringOr("NativeFinish", "").equals(PickaxeFinishes.of(tip))
            && records.getCompoundOrEmpty(ids.get(1)).getStringOr("NativeFinish", "").equals("examplemod:forged_iron")
            && PickaxeTooltips.tool(tool).stream().anyMatch(line -> line.getString().contains("96%")),
        "Assembly preserves the original tip quality and distinguishes forged from native finish");
    parts.set(0, tip);
    check(h, PickaxeRefit.refittable(tool), "Mixed assembly must preserve removable parts");
    checkRolls(h, tool, parts);

    tool.set(DataComponents.CUSTOM_NAME, Component.literal("Deep Survey"));
    tool.setDamageValue(107);
    tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
        .getOrThrow(Enchantments.UNBREAKING), 2);
    check(h, PickaxeProgression.gain(tool, Integer.MAX_VALUE) && PickaxeProgression.ascend(tool)
            && PickaxeProgression.gain(tool, 47)
            && PickaxeProgression.read(tool).equals(new PickaxeProgression.State(11, 9, 1)),
        "Earn levels, an ascension and partial XP before refitting");
    var original = tool.copy();
    anvil.placeInput(CENTER, tool);
    anvil.placeInput(NORTH_INNER, spare);
    bench.refuse("The only genuine head piece cannot be exchanged for a placeholder");
    anvil.takeInput(NORTH_INNER);
    anvil.takeInput(CENTER);

    var originalParts = parts.stream().map(ItemStack::copy).toList();
    player.giveExperiencePoints(27);
    var inventory = player.getInventory();
    for (int i = 1; i < 36; i++) inventory.setItem(i, new ItemStack(Items.STONE, 64));
    for (int i : new int[] {1, 2, 3, 4, 0}) {
      int destination = i + 1; // Leave each returned part in the inventory for all subsequent swaps.
      var incoming = ComponentWorkTests.natural(CreativePickaxeParts.FINDS.get(i), 87, 2, 407 + i);
      incoming.set(DataComponents.CUSTOM_NAME, Component.literal("Survey source " + i));
      var expected = PickaxeRefit.swap(level.registryAccess(), tool, incoming);
      check(h, expected != null, "A refit without interruption must be possible for slot " + i);
      anvil.placeInput(NORTH_INNER, incoming);
      anvil.placeInput(CENTER, tool);
      bench.refuse("A full inventory blocks refitting");
      inventory.setItem(destination, ItemStack.EMPTY);
      bench.hit(false);
      bench = bench.reloadRefit(tool, incoming, i);
      anvil = bench.anvil();
      check(h, inventory.getItem(destination).isEmpty(), "No early part return");
      inventory.setItem(destination, new ItemStack(Items.STONE, 64));
      bench.refuse("Recheck the return slot at impact");
      inventory.setItem(destination, ItemStack.EMPTY);
      bench.hit(true);
      tool = bench.collect();
      check(h, ItemStack.matches(expected.tool(), tool),
          "The resumed refit must match the uninterrupted tool, including maximum durability, in slot " + i);
      var outgoing = parts.set(i, incoming);
      check(h, ItemStack.matches(outgoing, inventory.getItem(destination))
              && inventory.countItem(outgoing.getItem()) == 1
              && inventory.countItem(tool.getItem()) == 0,
          "Return exactly the previous stack in slot " + i);
      check(h, tool.getDamageValue() == original.getDamageValue()
              && original.get(DataComponents.CUSTOM_NAME).equals(tool.get(DataComponents.CUSTOM_NAME))
              && original.get(DataComponents.ENCHANTMENTS).equals(tool.get(DataComponents.ENCHANTMENTS))
              && original.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(PickaxeProgression.KEY)
                  .equals(tool.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(PickaxeProgression.KEY)),
          "Keep wear, enchantments, name, levels, ascension and XP");
      checkRolls(h, tool, parts);
    }
    for (int i = 0; i < originalParts.size(); i++)
      check(h, ItemStack.matches(originalParts.get(i), inventory.getItem(i + 1)),
          "Keep every original part and its provenance through all five refits, slot " + i);
    check(h, anvil.storedExperience() == 76 && AnvilExperience.available(player) == 27,
        "Spend 24 bank XP across the whole forge session and keep the player's 27 XP");
    check(h, player.getMainHandItem().getDamageValue() == 24
            && level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(6)).isEmpty(),
        "Ten fitting hits, four assembly hits, ten refit hits, no spilled stacks");
    // Each named incoming stack can still be detached after all subsequent refits.
    for (int i = 0; i < 5; i++) {
      var preview = PickaxeRefit.swap(level.registryAccess(), tool, new ItemStack(ForgedFittings.item(i)));
      check(h, preview != null && ItemStack.matches(parts.get(i), preview.returned()),
          "Preserve the full source stack in slot " + i);
    }
    checkWearLimit(h, original);
    var legacy = ArtifactQuality.assemble(parts);
    var before = legacy.copy();
    check(h, PickaxeModifiers.pattern(legacy) == ReconstructionPattern.PICKAXE
            && !PickaxeRefit.refittable(legacy)
            && PickaxeRefit.swap(level.registryAccess(), legacy, spare) == null
            && ItemStack.matches(legacy, before),
        "Legacy table assemblies remain usable without inventing missing source stacks");
    checkRolls(h, legacy, parts);
    h.succeed();
  }

  /** Compare the simulation's assumptions with the same generator the Sniffer calls on a dig. */
  private static void checkSourceRates(GameTestHelper h) {
    var random = net.minecraft.util.RandomSource.create(20261213L);
    int heads = 0, connectors = 0, handles = 0;
    for (int n = 0; n < 20_000; n++) {
      var find = ArtifactProfile.read(ArchaeologyContent.specimen(random, false)).find();
      switch (find) {
        case PICKAXE_LEFT, PICKAXE_BRIDGE, PICKAXE_RIGHT -> heads++;
        case TOOL_CONNECTOR -> connectors++;
        case TOOL_HANDLE -> handles++;
        default -> {}
      }
    }
    ExampleMod.LOGGER.info("Pickaxe pacing over 20000 Sniffer rolls: {} heads, {} connectors, {} handles",
        heads, connectors, handles);
    // Fixed seed. A changed distribution is a reason to revisit the estimates and their tests.
    double expectedPerPart = 20_000 * .60 / 11;
    check(h, Math.abs(heads - 3 * expectedPerPart) < 250
            && Math.abs(connectors - expectedPerPart) < 160
            && Math.abs(handles - expectedPerPart) < 160,
        "Check the current Sniffer probabilities against the pickaxe pacing simulation");
  }

  private static void checkWearLimit(GameTestHelper h, ItemStack original) {
    var registry = h.getLevel().registryAccess();
    for (int seed = 0; seed < 100; seed++) {
      var handle = ComponentWorkTests.natural(ArtifactProfile.Find.TOOL_HANDLE, 100, 2, seed);
      if (ArtifactModifiers.read(handle).stream().noneMatch(r -> r.id().equals(PickaxeTrait.DURABILITY.id)))
        continue;
      var change = PickaxeRefit.swap(registry, original, handle);
      check(h, change != null && change.tool().getMaxDamage() > original.getMaxDamage(),
          "A reinforced handle must extend durability");
      var worn = change.tool();
      worn.setDamageValue(original.getMaxDamage());
      var before = worn.copy();
      check(h, PickaxeRefit.swap(registry, worn, change.returned()) == null
              && ItemStack.matches(worn, before),
          "Reject removal when the accumulated wear reaches the replacement limit");
      return;
    }
    throw h.assertionException("Missing reinforced handle fixture");
  }

  private static ItemStack excavatedTip(int damage) {
    var crust = SpecimenVolume.Crust.BADLANDS;
    var pose = SpecimenVolume.Pose.DIAGONAL;
    var sample = SpecimenTip.sample(501L, 0, crust, pose);
    sample.set(DataComponents.CUSTOM_NAME, Component.literal("Copper Ridge"));
    var cuts = new BitSet(SpecimenVolume.CELLS);
    cuts.set(0, SpecimenVolume.CELLS);
    var display = new SpecimenVolume(cuts.toByteArray(), damage, false, crust, pose);
    SpecimenBlockEntity.write(sample, display);
    return SpecimenTip.reward(sample, display, 82);
  }

  private static void checkRolls(GameTestHelper h, ItemStack tool, List<ItemStack> parts) {
    var expected = parts.stream().flatMap(p -> ArtifactModifiers.read(p).stream()).toList();
    var active = PickaxeModifiers.contributions(tool).stream()
        .map(PickaxeModifiers.Contribution::roll).toList();
    check(h, !active.isEmpty() && active.equals(expected),
        "Only installed recovered components contribute their exact modifier rolls");
  }

  private record Bench(GameTestHelper h, AncientAnvilBlockEntity anvil, ServerPlayer player) {
    void refuse(String reason) {
      int xp = anvil.storedExperience();
      int work = anvil.work();
      var inputs = PICK.stream().map(slot -> anvil.input(slot).copy()).toList();
      var incoming = anvil.input(NORTH_INNER).copy();
      var hammer = player.getMainHandItem().copy();
      anvil.lastStrike = -100;
      check(h, !AnvilWork.strike(anvil, player, MAIN_HAND)
              && anvil.storedExperience() == xp && anvil.work() == work && anvil.output().isEmpty()
              && ItemStack.matches(incoming, anvil.input(NORTH_INNER))
              && ItemStack.matches(hammer, player.getMainHandItem()), reason);
      for (int i = 0; i < PICK.size(); i++)
        check(h, ItemStack.matches(inputs.get(i), anvil.input(PICK.get(i))), reason);
    }

    void hit(boolean finish) {
      int xp = anvil.storedExperience();
      int wear = player.getMainHandItem().getDamageValue();
      int inputs = anvil.inputCount();
      anvil.lastStrike = -100;
      check(h, AnvilWork.strike(anvil, player, MAIN_HAND)
              && anvil.storedExperience() == xp - 1
              && player.getMainHandItem().getDamageValue() == wear + 1
              && anvil.inputCount() == (finish ? 0 : inputs)
              && anvil.output().isEmpty() != finish,
          "A paid hammer hit spends one XP and one wear, consuming inputs only at completion");
      check(h, !AnvilWork.strike(anvil, player, MAIN_HAND)
              && anvil.storedExperience() == xp - 1
              && player.getMainHandItem().getDamageValue() == wear + 1,
          "A same-tick second hit cannot duplicate progress or cost");
    }

    Bench reloadRefit(ItemStack tool, ItemStack incoming, int slot) {
      var level = h.getLevel();
      var registry = level.registryAccess();
      int bank = anvil.storedExperience();
      var loaded = BlockEntity.loadStatic(anvil.getBlockPos(), anvil.getBlockState(),
          anvil.saveWithFullMetadata(registry), registry);
      if (!(loaded instanceof AncientAnvilBlockEntity restored))
        throw h.assertionException("Reload the anvil during refit of slot " + slot);
      level.setBlockEntity(restored);
      check(h, restored.work() == 1 && restored.inputCount() == 2 && restored.output().isEmpty()
              && ItemStack.matches(tool, restored.input(CENTER))
              && ItemStack.matches(incoming, restored.input(NORTH_INNER))
              && restored.storedExperience() == bank,
          "Restore the worn pickaxe, replacement, paid work and bank before refitting slot " + slot);
      return new Bench(h, restored, player);
    }

    ItemStack collect() {
      var registry = h.getLevel().registryAccess();
      var saved = BlockEntity.loadStatic(anvil.getBlockPos(), anvil.getBlockState(),
          anvil.saveWithFullMetadata(registry), registry);
      var result = anvil.takeOutput();
      check(h, saved instanceof AncientAnvilBlockEntity restored
              && ItemStack.matches(result, restored.takeOutput()) && restored.output().isEmpty()
              && result.getCount() == 1 && anvil.takeOutput().isEmpty(),
          "Take one result with no hidden bonus or duplicate across anvil saves");
      var ops = registry.createSerializationContext(NbtOps.INSTANCE);
      var encoded = ItemStack.CODEC.encodeStart(ops, result).getOrThrow();
      var loaded = ItemStack.CODEC.parse(ops, encoded).getOrThrow();
      check(h, ItemStack.matches(result, loaded), "Result survives the native item codec");
      return loaded;
    }
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }
}
