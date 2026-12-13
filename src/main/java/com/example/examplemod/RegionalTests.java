package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import java.util.BitSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class RegionalTests extends GameTestInstance {
  private static final int FRONT = cell(8, 9, 0), KNOT = cell(8, 9, 1);

  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:regional_environment"));
    event.registerTest(Identifier.parse("examplemod:regional_excavation"), new RegionalTests(
        new TestData<>(env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
            150, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private RegionalTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) { super(data); }
  @Override public MapCodec<? extends GameTestInstance> codec() { return MapCodec.unit(this); }
  @Override protected MutableComponent typeDescription() {
    return Component.literal("Regional profiles, excavation routes and Rootsnout treatment");
  }

  @Override
  public void run(GameTestHelper h) {
    var legacy = SpecimenTip.sample(63L, 2, Crust.BADLANDS, Pose.FLAT);
    var plain = SpecimenBlockEntity.read(legacy);
    check(h, plain.deposit() == Deposit.PLAIN && plain.remaining() == 3772
        && plain.work(FRONT, NORTH, Tool.DRILL).cleared() == 9, "Preserve old broad finds");
    var roundTrip = legacy.copy();
    SpecimenBlockEntity.write(roundTrip, plain);
    check(h, ItemStack.matches(legacy, roundTrip), "No extra fields on earlier studies");

    for (var deposit : new Deposit[]{Deposit.ERODED, Deposit.DESERT, Deposit.WOODED}) {
      for (int index = 0; index < 3; index++) {
        long seed = index - 3L;
        var sample = RegionalStudies.sample(seed, deposit);
        var raw = SpecimenBlockEntity.read(sample);
        check(h, raw.deposit() == deposit && raw.pose() == Pose.values()[index + 1]
            && ItemStack.matches(sample, RegionalStudies.sample(seed, deposit, 2)),
            "Seed must seal the same pose and offers every time");
        verifyOpening(h, raw);
        finish(h, raw, sample);
      }
    }
    verifyTreatment(h);
    h.succeed();
  }

  private static void verifyOpening(GameTestHelper h, SpecimenVolume raw) {
    if (raw.deposit() == Deposit.ERODED) {
      int tower = cell(3, 9, 0);
      check(h, !raw.compacted(FRONT) && raw.compacted(tower)
          && raw.work(FRONT, NORTH, Tool.DRILL).cleared() >= 50
          && raw.work(tower, NORTH, Tool.DRILL).cleared() == 9
          && raw.work(tower, NORTH, Tool.HAMMER).cleared() > 100,
          "Bore in the saddle and hammer the intact spire");
      return;
    }
    var brushed = raw.work(FRONT, NORTH, Tool.BRUSH);
    check(h, raw.work(FRONT, NORTH, Tool.HAMMER) == raw && raw.work(FRONT, NORTH, Tool.DRILL) == raw
        && brushed.cleared() == raw.preview(FRONT, NORTH, Tool.BRUSH).cells().cardinality(),
        "Loose cover must respond only to the brush");
    if (raw.deposit() == Deposit.DESERT) {
      check(h, brushed.cleared() == 49 && brushed.material(KNOT) == Material.ROCK
          && brushed.preview(KNOT, NORTH, Tool.DRILL).changes(), "One sweep exposes a drillable rib");
      return;
    }
    check(h, !raw.pullReady() && raw.loosen() == raw && brushed.pullReady()
        && brushed.material(KNOT) == Material.BRAID && brushed.cleared() == 35,
        "One sweep leaves a clear grip on the north face");
    var top = raw.work(cell(4, 15, 0), Direction.UP, Tool.BRUSH);
    check(h, top.pullReady(), "A single brush on the crown prepares the same pull");
    for (var side : new Direction[]{NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
      var pulled = top.loosen(side);
      check(h, pulled.cleared() >= 700 && !pulled.complete() && !pulled.braided(),
          "Every side opens a substantial portion of the geode");
      for (int i = 0; i < CELLS; i++) {
        var old = top.material(i);
        if (old == Material.DUST || old.relic() || old == Material.AIR)
          check(h, old == pulled.material(i), "Pull must preserve cuts, sand and relic");
      }
    }
    for (var tool : Tool.values())
      check(h, brushed.work(KNOT, NORTH, tool) == brushed, "Tools cannot pull a braid");
    var mask = new BitSet(CELLS);
    mask.set(0, CELLS);
    mask.clear(FRONT);
    var undercut = new SpecimenVolume(mask.toByteArray(), 0, false, raw.crust(), raw.pose(),
        Deposit.WOODED, false);
    check(h, undercut.remaining() == 31 && !undercut.pullReady() && !undercut.complete(),
        "Even cutting all the way around the lock cannot replace the north opening");
  }

  /** Choose only visible pixels, on the four walls or top. Never pass through the stand. */
  private static void finish(GameTestHelper h, SpecimenVolume raw, ItemStack sample) {
    var v = raw.braided() ? raw.work(FRONT, NORTH, Tool.BRUSH).loosen() : raw;
    int strokes = raw.braided() ? 1 : 0, brushes = strokes, cursor = FRONT;
    while (!v.complete() && strokes < 400) {
      int hit = OUTSIDE;
      Direction face = NORTH;
      search: for (int n = 0; n < CELLS; n++) {
        int i = (cursor + n) % CELLS;
        if (v.material(i).relic() || v.material(i) == Material.AIR) continue;
        for (var d : Direction.values()) {
          if (d == Direction.DOWN || !v.visibleFrom(i, d)) continue;
          hit = i;
          face = d;
          break search;
        }
      }
      check(h, hit != OUTSIDE, "A remaining cut requires the underside");
      cursor = (hit + 1459) % CELLS; // Vary the starting column between strokes.
      var tool = v.material(hit) == Material.ROCK ? Tool.HAMMER : Tool.BRUSH;
      if (tool == Tool.HAMMER && v.preview(hit, face, tool).damage() > 0) tool = Tool.DRILL;
      if (tool == Tool.BRUSH) brushes++;
      var preview = v.preview(hit, face, tool);
      var next = v.work(hit, face, tool);
      var cut = BitSet.valueOf(next.cuts());
      cut.xor(BitSet.valueOf(v.cuts()));
      check(h, cut.get(hit) && cut.equals(preview.cells()) && next.condition() == 100
          && next.deposit() == raw.deposit(), "Every stroke must match its safe preview");
      strokes++;
      v = next;
    }
    check(h, v.complete() && brushes <= 64, "One ordinary brush should last for a safe route");
    var reward = SpecimenTip.reward(sample, v, strokes);
    check(h, reward.is(ReconstructionContent.LEFT.get()) && ArtifactQuality.score(reward) == 100
        && ArtifactModifiers.read(reward).equals(ArtifactModifiers.read(sample)),
        "The final display returns the original sealed tip and rolls");
  }

  private static void verifyTreatment(GameTestHelper h) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 3, 4));
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(pos.getX() + 8.5 / 16, pos.getY() + 9.5 / 16 - player.getEyeHeight(), pos.getZ() - 2);
    level.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState());
    var be = (SpecimenBlockEntity) level.getBlockEntity(pos);
    var sample = RegionalStudies.sample(41, Deposit.WOODED, 3);
    sample.set(DataComponents.CUSTOM_NAME, Component.literal("North ledge"));
    be.place(sample);
    check(h, !be.loosenBraid(), "An ordinary unbrushed knot cannot be pulled");
    for (var item : new net.minecraft.world.item.Item[]{Items.BRUSH, ExampleMod.ARCHAEOLOGY_HAMMER.get(),
        ExampleMod.ARCHAEOLOGY_DRILL.get(), ArchaeologyContent.PRECISION_BRUSH.get()}) {
      var held = new ItemStack(item);
      player.setItemInHand(MAIN_HAND, held);
      var eye = player.getEyePosition();
      var hit = level.clip(new ClipContext(eye, eye.add(0, 0, 4), ClipContext.Block.OUTLINE,
          ClipContext.Fluid.NONE, player));
      boolean first = item == Items.BRUSH;
      check(h, be.target(hit) == (first ? FRONT : KNOT), "The picker must hit root then exposed braid");
      player.gameMode.useItemOn(player, level, held, MAIN_HAND, hit);
      check(h, be.volume().pullReady() && be.strokes() == 1 && be.volume().condition() == 100
          && held.getDamageValue() == (first ? 1 : 0)
          && (first || !player.getCooldowns().isOnCooldown(held)),
          "A rejected stroke costs no wear, damage, work or cooldown");
    }
    var before = be.packed();
    var saved = (SpecimenBlockEntity) BlockEntity.loadStatic(pos, be.getBlockState(),
        be.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
    check(h, saved != null && ItemStack.matches(before, saved.pickup()) && saved.volume().pullReady(),
        "The ready braid and every cut survive reload and packing");
    level.removeBlock(pos, false);
    check(h, !be.loosenBraid(), "A stale grip cannot act on a moved specimen");
    var moved = pos.east();
    level.setBlockAndUpdate(moved, ExampleMod.SPECIMEN.get().defaultBlockState());
    var active = (SpecimenBlockEntity) level.getBlockEntity(moved);
    active.place(saved.pickup());
    var prior = active.volume();
    check(h, active.loosenBraid() && !active.loosenBraid(), "Only one helper commits treatment");
    var after = active.volume();
    var packed = active.packed();
    check(h, !after.braided() && !SpecimenBlockEntity.read(packed).braided()
        && after.material(KNOT) == Material.AIR && active.strokes() == 1
        && after.cleared() > prior.cleared() + 700
        && Arrays.equals(after.cuts(), SpecimenBlockEntity.read(packed).cuts()) && prior.condition() == after.condition()
        && ArtifactProfile.read(before).equals(ArtifactProfile.read(packed))
        && ArtifactModifiers.read(before).equals(ArtifactModifiers.read(packed))
        && before.get(DataComponents.CUSTOM_NAME).equals(packed.get(DataComponents.CUSTOM_NAME)),
        "The pull clears a large wedge without rerolling the find");
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }
}
