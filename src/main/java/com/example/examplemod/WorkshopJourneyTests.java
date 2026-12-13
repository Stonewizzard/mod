package com.example.examplemod;

import static com.example.examplemod.AnvilSlot.*;
import static com.example.examplemod.PickaxeTrait.SPEED;
import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL;

import com.mojang.serialization.MapCodec;
import java.util.BitSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Follow one physical tip through all three stations with actual paid strikes and live returns. */
public final class WorkshopJourneyTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:workshop_journey_environment"));
    event.registerTest(Identifier.parse("examplemod:workshop_journey"),
        new WorkshopJourneyTests(new TestData<>(env, Level.OVERWORLD,
            Identifier.parse("examplemod:empty_drop_test"), 150, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private WorkshopJourneyTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) { super(data); }

  @Override
  public MapCodec<? extends GameTestInstance> codec() { return MapCodec.unit(this); }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Excavate, fit, improve and refit a named pickaxe tip");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    var core = h.absolutePos(new BlockPos(3, 2, 5));
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.getInventory().clearContent();
    var tip = recover(h, player, core);
    var donor = StrengthViseTests.donor();
    var transfer = TierTransfer.preview(tip, donor, SPEED.id).orElseThrow();
    var bridge = ComponentWorkTests.natural(ArtifactProfile.Find.PICKAXE_BRIDGE, 87, 2, 685);
    var socket = ComponentWorkTests.natural(ArtifactProfile.Find.TOOL_CONNECTOR, 89, 2, 319);
    socket.set(DataComponents.CUSTOM_NAME, Component.literal("First socket"));

    player.snapTo(core.getX() + .5, core.getY(), core.getZ() - 2.5);
    level.setBlockAndUpdate(core, AncientAnvilContent.ANVIL.get().defaultBlockState());
    AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
    var anvil = (AncientAnvilBlockEntity) level.getBlockEntity(core);
    anvil.insertExperience(16, false);
    var hammer = new ItemStack(AncientAnvilContent.IRON_FORGE_HAMMER.get());
    var trip = new Journey(h, player, anvil, hammer);
    var spare = trip.forge(WEST_INNER);
    var right = trip.forge(EAST_INNER);
    var handle = trip.forge(SOUTH_OUTER);
    anvil.placeInput(WEST_INNER, tip);
    anvil.placeInput(CENTER, bridge);
    anvil.placeInput(EAST_INNER, right);
    anvil.placeInput(SOUTH_INNER, socket);
    anvil.placeInput(SOUTH_OUTER, handle);
    var original = trip.strike(4);
    original.set(DataComponents.CUSTOM_NAME, Component.literal("The Red Shelf"));
    original.setDamageValue(94);
    trip.check(PickaxeProgression.gain(original, 500) && PickaxeProgression.ascend(original)
            && PickaxeProgression.gain(original, 47)
            && PickaxeProgression.read(original).equals(new PickaxeProgression.State(11, 9, 1)),
        "Earn levels, an ascension and partial XP with the actual field tip installed");
    var detached = trip.exchange(original, spare, tip);
    var returned = trip.takeReturn();
    trip.check(ItemStack.matches(returned, tip), "Use the named piece returned by the anvil");
    var visePos = h.absolutePos(new BlockPos(1, 2, 1));
    level.setBlockAndUpdate(visePos.below(), AncientForgeContent.BRICKS.get().defaultBlockState());
    level.setBlockAndUpdate(visePos.south().below(), Blocks.STONE.defaultBlockState());
    level.setBlockAndUpdate(visePos, StrengthViseContent.BLOCK.get().defaultBlockState());
    var vise = (StrengthViseBlockEntity) level.getBlockEntity(visePos);
    trip.use(visePos, returned, false);
    trip.use(visePos, donor, false);
    trip.use(visePos, ItemStack.EMPTY, false);
    trip.check(vise.selection() == 0, "Preview the field tip's mining speed");
    trip.use(visePos, hammer, true);
    trip.check(vise.donor().isEmpty() && vise.pourStart() == level.getGameTime()
            && hammer.getDamageValue() == 13,
        "Consume one donor and charge one hammer wear on impact");
    h.runAfterDelay(StrengthViseBlockEntity.DURATION + 3, () -> {
      trip.use(visePos, ItemStack.EMPTY, true);
      var improved = trip.takeHand();
      trip.check(vise.target().isEmpty() && vise.donor().isEmpty()
              && ComponentWork.recovered(improved).equals(ComponentWork.recovered(tip))
              && tip.get(DataComponents.CUSTOM_NAME).equals(improved.get(DataComponents.CUSTOM_NAME))
              && ArtifactModifiers.read(improved).equals(java.util.List.of(transfer.after()))
              && transfer.after().scaling() == transfer.before().scaling()
              && transfer.after().tierRank() < transfer.before().tierRank(),
          "Release the upgraded original with the same name, native finish, history and growth grade");
      var fitted = trip.exchange(detached, improved, spare);
      trip.takeReturn();
      var cast = trip.cast(h.absolutePos(new BlockPos(5, 2, 1)));
      var finished = trip.exchange(fitted, cast, socket);
      trip.check(ItemStack.matches(socket, trip.takeReturn()), "Recover exactly the old connector");
      var registry = level.registryAccess();
      var removed = PickaxeRefit.swap(registry, finished, spare);
      var connector = PickaxeRefit.swap(registry, finished, socket);
      trip.check(removed != null && ItemStack.matches(removed.returned(), improved)
              && connector != null && ItemStack.matches(connector.returned(), cast),
          "Both installed components survive another anvil reversal preview");
      trip.check(finished.getDamageValue() == 94
              && original.get(DataComponents.CUSTOM_NAME).equals(finished.get(DataComponents.CUSTOM_NAME))
              && original.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(PickaxeProgression.KEY)
                  .equals(finished.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(PickaxeProgression.KEY))
              && PickaxeModifiers.totals(finished).get(SPEED) > PickaxeModifiers.totals(original).get(SPEED),
          "Increase effective mining speed while preserving the tool's name, wear, levels and growth counters");
      trip.check(anvil.storedExperience() == 0 && hammer.getDamageValue() == 17
              && player.getInventory().countItem(tip.getItem()) == 0
              && player.getInventory().countItem(cast.getItem()) == 0,
          "Six blank strikes, four joining strikes, six refit strikes and one vise strike");
      h.succeed();
    });
  }

  private static ItemStack recover(GameTestHelper h, ServerPlayer player, BlockPos pos) {
    // Find a real, unmodified single-roll seal suitable for the shared vise donor fixture.
    for (long seed = 1; seed <= 1024; seed++) {
      var sample = SpecimenTip.sample(seed, 0, Crust.BADLANDS, Pose.DIAGONAL);
      var rolls = ArtifactModifiers.read(sample);
      if (rolls.size() != 1 || !rolls.getFirst().id().equals(SPEED.id)) continue;
      sample.set(DataComponents.CUSTOM_NAME, Component.literal("Copper Ridge"));
      // Leave one real grain above bronze. Land the final stroke, then sneak-claim the display.
      var raw = SpecimenBlockEntity.read(sample);
      var cuts = new BitSet(CELLS);
      cuts.set(0, CELLS);
      var exposed = new SpecimenVolume(cuts.toByteArray(), 0, false, raw.crust(), raw.pose());
      int grain = OUTSIDE;
      for (int i = 0; i < CELLS; i++) {
        if (!exposed.material(i).relic() || !exposed.visibleFrom(i, Direction.UP)) continue;
        int above = step(i, Direction.UP);
        if (above != OUTSIDE && raw.material(above) == Material.DUST) grain = above;
      }
      if (grain == OUTSIDE) break;
      cuts.clear(grain);
      SpecimenBlockEntity.write(sample, new SpecimenVolume(cuts.toByteArray(), 0, false, raw.crust(), raw.pose()));
      var level = h.getLevel();
      level.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState());
      ((SpecimenBlockEntity) level.getBlockEntity(pos)).place(sample);
      player.snapTo(pos.getX() + (x(grain) + .5) / 16, pos.getY() + 1.2, pos.getZ() + (z(grain) + .5) / 16);
      for (boolean claim : new boolean[] {false, true}) {
        var held = claim ? ItemStack.EMPTY : new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get());
        player.setItemInHand(MAIN_HAND, held);
        player.setShiftKeyDown(claim);
        var eye = player.getEyePosition();
        var hit = level.clip(new ClipContext(eye, eye.add(0, -4, 0), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        player.gameMode.useItemOn(player, level, held, MAIN_HAND, hit);
      }
      player.setShiftKeyDown(false);
      var tip = player.getMainHandItem();
      player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      var record = ComponentWork.recovered(tip);
      if (!level.getBlockState(pos).isAir() || !tip.is(ReconstructionContent.LEFT.get())
          || record.getLongOr("Seed", -1) != seed || record.getIntOr("Strokes", -1) != 1
          || ArtifactQuality.score(tip) != 96 || !Component.literal("Copper Ridge").equals(tip.get(DataComponents.CUSTOM_NAME)))
        throw h.assertionException("Claim the named field find once at 96% quality");
      return tip;
    }
    throw h.assertionException("Missing upgradeable Badlands speed fixture");
  }

  private record Journey(GameTestHelper h, ServerPlayer player, AncientAnvilBlockEntity anvil, ItemStack hammer) {
    void check(boolean ok, String message) {
      if (!ok) throw h.assertionException(message);
    }

    void use(BlockPos pos, ItemStack held, boolean sneak) {
      player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5);
      player.setItemInHand(MAIN_HAND, held);
      player.setShiftKeyDown(sneak);
      var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
      player.gameMode.useItemOn(player, h.getLevel(), held, MAIN_HAND, hit);
      player.setShiftKeyDown(false);
    }

    ItemStack takeHand() {
      var item = player.getMainHandItem();
      player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      return item;
    }

    ItemStack forge(AnvilSlot copper) {
      anvil.placeInput(CENTER, new ItemStack(Items.IRON_INGOT));
      anvil.placeInput(copper, new ItemStack(Items.COPPER_INGOT));
      return strike(2);
    }

    ItemStack strike(int count) {
      player.setItemInHand(MAIN_HAND, hammer);
      for (int i = 0; i < count; i++) {
        anvil.lastStrike = -100;
        check(AnvilWork.strike(anvil, player, MAIN_HAND), "Successful paid anvil strike");
      }
      var output = anvil.takeOutput();
      check(output.getCount() == 1 && anvil.inputCount() == 0 && anvil.takeOutput().isEmpty(),
          "One finished stack and no unspent inputs");
      var ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
      return ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, output).getOrThrow()).getOrThrow();
    }

    ItemStack exchange(ItemStack tool, ItemStack incoming, ItemStack expected) {
      check(player.getInventory().getItem(1).isEmpty(), "Reserve a free slot for the outgoing piece");
      anvil.placeInput(CENTER, tool);
      anvil.placeInput(NORTH_INNER, incoming);
      var result = strike(2);
      check(ItemStack.matches(expected, player.getInventory().getItem(1))
              && player.getInventory().countItem(expected.getItem()) == 1,
          "The exchange returns exactly the previously installed piece");
      return result;
    }

    ItemStack takeReturn() {
      var stack = player.getInventory().getItem(1);
      player.getInventory().setItem(1, ItemStack.EMPTY);
      return stack;
    }

    ItemStack cast(BlockPos pos) {
      var level = h.getLevel();
      level.setBlockAndUpdate(pos.below(), AncientForgeContent.BRICKS.get().defaultBlockState());
      level.setBlockAndUpdate(pos.east(), Blocks.LAVA_CAULDRON.defaultBlockState());
      level.setBlockAndUpdate(pos.west(), Blocks.WATER_CAULDRON.defaultBlockState().setValue(LEVEL, 1));
      level.setBlockAndUpdate(pos, CastingBenchContent.BLOCK.get().defaultBlockState());
      var bench = (CastingBenchBlockEntity) level.getBlockEntity(pos);
      var ticker = CastingBenchContent.BLOCK.get().getTicker(level, bench.getBlockState(), CastingBenchContent.ENTITY.get());
      use(pos, new ItemStack(AncientAnvilContent.INGOT.get()), false);
      use(pos, new ItemStack(Items.COPPER_INGOT), false);
      for (int ticks : new int[] {100, 45, 70}) {
        for (int i = 0; i < ticks; i++) ticker.tick(level, pos, bench.getBlockState(), bench);
        use(pos, ItemStack.EMPTY, false);
      }
      var blank = takeHand();
      check(blank.is(ForgedFittings.item(3)) && blank.getCount() == 1
              && level.getBlockState(pos.west()).is(Blocks.CAULDRON)
              && level.getBlockState(pos.east()).is(Blocks.LAVA_CAULDRON)
              && bench.stage() == CastingBenchBlockEntity.Stage.EMPTY,
          "One quench produces one plain connector and keeps the heat source");
      return blank;
    }
  }
}
