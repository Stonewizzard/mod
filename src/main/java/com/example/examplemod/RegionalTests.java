package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.InteractionHand.OFF_HAND;

import com.example.examplemod.SpecimenBlockEntity.StarfallInvitation;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class RegionalTests extends GameTestInstance {
  private static final int FRONT = cell(8, 9, 0), KNOT = cell(8, 9, 1);

  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:regional_environment"));
    event.registerTest(Identifier.parse("examplemod:regional_excavation"), new RegionalTests(
        new TestData<>(env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
            500, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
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

    for (var deposit : Deposit.values()) {
      if (deposit == Deposit.PLAIN) continue;
      for (int index = 0; index < 3; index++) {
        long seed = index - 3L;
        var sample = RegionalStudies.sample(seed, deposit);
        var raw = SpecimenBlockEntity.read(sample);
        check(h, raw.deposit() == deposit && raw.pose() == Pose.values()[index + 1]
            && ItemStack.matches(sample, RegionalStudies.sample(seed, deposit, 2)),
            "Seed must seal the same pose and offers every time");
        if (deposit.challenge == null) verifyOpening(h, raw);
        else verifyChallenge(h, raw, sample);
        finish(h, new Route(raw, 0, 0), sample);
      }
    }
    verifyLayers(h);
    verifyPreparedNest(h);
    verifyTreatment(h);
    verifyLanding(h, 3, GameType.SURVIVAL);
  }

  private static void verifyStarfallArc(GameTestHelper h, SpecimenVolume pair, SpecimenVolume prepared) {
    var level = h.getLevel();
    var origin = h.absolutePos(new BlockPos(3, 1, 4));
    for (int span = 1; span <= 3; span++) {
      for (var side : new Direction[] {NORTH, Direction.WEST, Direction.EAST}) {
        // Keep the inflated entry inside the eight-block test structure on both sides.
        var corner = span == 3 && side == Direction.EAST ? origin.west() : origin;
        var center = Vec3.atLowerCornerOf(corner).add(span * .5, span + .5, span * .5);
        var arc = StarfallArc.from(corner, span, side);
        var preview = StarfallArc.preview(prepared.redirectStarfall(side), span);
        check(h, preview != null && preview.equals(StarfallArc.from(BlockPos.ZERO, span, side)),
            "Preview uses the flight curve in local coordinates " + side + " at span " + span);
        check(h, arc.point(0).equals(center.add(side.getStepX() * (2 + span * .5), 1.5,
            side.getStepZ() * (2 + span * .5))) && arc.point(StarfallArc.SEGMENTS).equals(center)
            && arc.clear(level), "Clear Starfall approach " + side + " at span " + span);
      }
    }
    check(h, StarfallArc.preview(pair, 1) == null && StarfallArc.preview(prepared, 1) == null,
        "No flight preview for unfinished stars or an unassigned legacy save");
    var selected = prepared.redirectStarfall(NORTH);
    check(h, StarfallArc.confirm(level, origin, 1, pair, pair) == pair
        && StarfallArc.confirm(level, origin, 1, prepared, null) == prepared
        && StarfallArc.confirm(level, origin, 1, prepared, prepared) == prepared,
        "Incomplete stars and unassigned old saves cannot release");
    var north = StarfallArc.from(origin, 1, NORTH);
    var west = StarfallArc.from(origin, 1, Direction.WEST);
    var bend = origin.offset(1, 2, -1);
    var wing = origin.offset(1, 1, -2);
    var corner = origin.above(3);
    var roof = origin.above();
    check(h, north.point(StarfallArc.SEGMENTS / 2).equals(
        Vec3.atLowerCornerOf(origin).add(1.5, 2.125, -.875)), "North bows east of the chord");
    try {
      level.setBlockAndUpdate(corner, Blocks.STONE.defaultBlockState());
      check(h, north.clear(level), "Unused corner of the enclosing box remains buildable");
      level.setBlockAndUpdate(bend, Blocks.STONE.defaultBlockState());
      check(h, !north.clear(level) && west.clear(level), "Late obstruction blocks only the chosen bend");
      check(h, StarfallArc.confirm(level, origin, 1, selected, selected) == selected,
          "Stone placed after preview preserves the prepared stars");
      var redirected = selected.redirectStarfall(Direction.WEST);
      var opened = StarfallArc.confirm(level, origin, 1, redirected, redirected);
      check(h, west.equals(StarfallArc.from(origin, 1, redirected.arrival()))
          && StarfallArc.preview(redirected, 1).equals(StarfallArc.from(BlockPos.ZERO, 1, Direction.WEST))
          && StarfallArc.preview(opened, 1) == null, "Preview follows redirect and clears on release");
      check(h, opened != redirected && opened.condition() == prepared.condition()
          && Arrays.equals(opened.cuts(), RegionalChallenge.STARFALL.release(prepared).cuts())
          && StarfallArc.confirm(level, origin, 1, opened, redirected) == opened,
          "A free redirect around stone releases the original roof exactly once");
      level.removeBlock(bend, false);
      var back = redirected.redirectStarfall(NORTH);
      check(h, StarfallArc.confirm(level, origin, 1, back, selected) == back
          && StarfallArc.confirm(level, origin, 1, back, back) != back,
          "Returning to north requires a fresh invitation");
      check(h, StarfallArc.confirm(level, origin, 1, redirected, selected) == redirected,
          "A stale north approach cannot finish a west invitation even after repairs");
      check(h, north.clear(level), "The same approach recovers without repacking");
      level.setBlockAndUpdate(wing, Blocks.STONE.defaultBlockState());
      check(h, !north.clear(level), "Lower edge clips stone while the center line misses");
      level.removeBlock(wing, false);
      level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
      check(h, !north.clear(level) && !west.clear(level), "Shared hover must also be clear");
    } finally {
      level.removeBlock(wing, false);
      level.removeBlock(roof, false);
      level.removeBlock(bend, false);
      level.removeBlock(corner, false);
    }
  }

  private static void verifyOrbitFlight(GameTestHelper h, SpecimenBlockEntity study) {
    var level = h.getLevel();
    var saved = study.pickup();
    int strokes = study.strokes();
    var pos = study.getBlockPos();
    var bat = h.spawn(EntityTypes.BAT, new BlockPos(3, 5, 3));
    bat.setNoAi(true);
    bat.setNoGravity(true);
    bat.setResting(false);
    var arc = StarfallArc.from(pos, study.span(), study.volume().arrival());
    var entry = arc.entry().add(0, -bat.getBbHeight() / 2, 0);
    var bend = BlockPos.containing(arc.point(16));
    var other = h.spawn(EntityTypes.BAT, new BlockPos(3, 5, 3));
    other.setNoAi(true);
    other.setNoGravity(true);
    other.setResting(false);
    long tick = level.getGameTime();
    try {
      bat.setPos(entry);
      var blocked = new OrbitFlight(bat, study);
      check(h, !blocked.advance(++tick) && !blocked.finished() && level.getBlockState(bend).isAir(),
          "Start the approach before blocking the bend");
      level.setBlockAndUpdate(bend, Blocks.STONE.defaultBlockState());
      check(h, !blocked.advance(++tick) && blocked.finished() && ItemStack.matches(saved, study.pickup()),
          "A mid-flight obstruction cancels without opening");
      level.removeBlock(bend, false);
      check(h, !blocked.advance(++tick) && blocked.finished(), "A cancelled trip stays cancelled");

      bat.setPos(entry);
      var stale = new OrbitFlight(bat, study);
      var side = study.volume().arrival();
      check(h, !stale.advance(++tick) && !stale.finished()
          && new StarfallInvitation(study).redirect(side == Direction.EAST ? NORTH : Direction.EAST)
          && new StarfallInvitation(study).redirect(side)
          && !stale.advance(++tick) && stale.finished() && ItemStack.matches(saved, study.pickup()),
          "Redirecting back cannot revive an airborne invitation");

      bat.setPos(entry);
      var displaced = new OrbitFlight(bat, study);
      check(h, !displaced.advance(++tick) && !displaced.finished(), "Enter the arc before displacement");
      bat.setPos(entry);
      check(h, !displaced.advance(++tick) && displaced.finished() && bat.position().equals(entry)
          && ItemStack.matches(saved, study.pickup()), "Do not snap a displaced helper back to the arc");

      var trip = new OrbitFlight(bat, study);
      other.setPos(entry);
      var rival = new OrbitFlight(other, study);
      var before = study.volume();
      for (int i = 1; i <= StarfallArc.SEGMENTS; i++)
        check(h, !trip.advance(++tick) && !trip.advance(tick) && !trip.finished()
            && !rival.advance(tick) && !rival.finished() && study.volume() == before
            && bat.getBoundingBox().getCenter().distanceToSqr(arc.point(i)) < 1e-8,
            "Follow the preview without releasing at segment " + i);
      int opened = 0;
      for (int i = 0; i < 16 && !trip.finished(); i++) {
        if (trip.advance(++tick)) opened++;
        check(h, !rival.advance(tick) && rival.finished() == trip.finished(),
            "The competing trip stays active until the first delivery");
      }
      var expected = saved.copy();
      SpecimenBlockEntity.write(expected, RegionalChallenge.STARFALL.release(before), strokes);
      check(h, opened == 1 && trip.finished() && !trip.advance(++tick) && !rival.advance(tick)
          && Math.abs(bat.getY() - pos.getY() - study.span() * 13.0 / before.height()) < 1e-6
          && ItemStack.matches(expected, study.pickup()), "Touch the roof and deliver once at span " + study.span());
      study.place(saved);
    } finally {
      bat.discard();
      other.discard();
      if (level.getBlockState(bend).is(Blocks.STONE)) level.removeBlock(bend, false);
    }
  }

  private static void verifyLargeStarfall(GameTestHelper h, ItemStack sample, SpecimenVolume prepared, int span) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 1, 4));
    var last = pos.offset(span - 1, span - 1, span - 1);
    var state = ExampleMod.SPECIMEN.get().defaultBlockState();
    var damaged = prepared.withCuts(BitSet.valueOf(prepared.cuts()), 12, false).redirectStarfall(NORTH);
    var packed = GeodeItem.sized(sample.copy(), span);
    SpecimenBlockEntity.write(packed, damaged, 7);
    try {
      // Leave the far upper corner out during assembly. Mining it later would destroy the owner too.
      for (var part : BlockPos.betweenClosed(pos, last)) {
        if (part.equals(last)) continue;
        int index = GeodeFootprint.of(packed).index(pos, part);
        level.setBlockAndUpdate(part.immutable(), state.setValue(GeodeFootprint.SECTION,
            GeodeFootprint.start(span) + index));
      }
      var study = (SpecimenBlockEntity) level.getBlockEntity(pos);
      study.place(packed);
      var original = study.volume();
      var incomplete = new StarfallInvitation(study);
      check(h, study.span() == span && study.volume().condition() == 88 && study.volume().arrival() == NORTH
          && level.getBlockState(last).isAir() && StarfallArc.from(pos, span, NORTH).clear(level)
          && !GeodeFootprint.of(packed).accessible(level, pos, null)
          && !incomplete.confirm() && study.volume() == original && !incomplete.redirect(Direction.WEST)
          && study.volume() == original && level.getBlockEntity(pos) == study && !study.isRemoved()
          && ItemStack.matches(packed, study.pickup()),
          "A missing corner blocks both actions despite a clear flight at span " + span);

      level.setBlockAndUpdate(last, state.setValue(GeodeFootprint.SECTION,
          GeodeFootprint.start(span) + GeodeFootprint.of(packed).index(pos, last)));
      var west = damaged.redirectStarfall(Direction.WEST);
      var expected = packed.copy();
      SpecimenBlockEntity.write(expected, west, 7);
      check(h, GeodeFootprint.of(packed).accessible(level, pos, null)
          && new StarfallInvitation(study).redirect(Direction.WEST) && study.volume().condition() == 88
          && study.volume().arrival() == Direction.WEST && ItemStack.matches(expected, study.pickup()),
          "Completing the footprint allows a free redirect at span " + span);
      verifyOrbitFlight(h, study);
      var saved = study.pickup();
      var flight = new StarfallInvitation(study);
      SpecimenBlockEntity.write(expected, RegionalChallenge.STARFALL.release(west), 7);
      check(h, GeodeItem.span(saved) == span && !ItemStack.matches(saved, expected)
          && flight.confirm() && !flight.confirm() && study.volume().condition() == 88
          && study.strokes() == 7 && ItemStack.matches(expected, study.pickup()),
          "Release preserves damage, wear, size and find at span " + span);
    } finally {
      level.removeBlock(pos, false);
    }
  }

  private static void verifyPlacedStarfall(GameTestHelper h, ItemStack sample, SpecimenVolume prepared) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 1, 4));
    var bend = pos.offset(1, 2, -1);
    var state = ExampleMod.SPECIMEN.get().defaultBlockState();
    var legacy = sample.copy();
    SpecimenBlockEntity.write(legacy, prepared, 3);
    try {
      level.setBlockAndUpdate(pos, state);
      var study = (SpecimenBlockEntity) level.getBlockEntity(pos);
      study.place(legacy);
      var unassigned = new StarfallInvitation(study);
      check(h, !unassigned.confirm() && unassigned.redirect(NORTH), "Choose a side on an old roof");
      verifyOrbitFlight(h, study);
      check(h, new StarfallInvitation(study).redirect(Direction.EAST), "Choose the east flight");
      verifyOrbitFlight(h, study);
      check(h, new StarfallInvitation(study).redirect(NORTH), "Restore the north approach");
      var north = new StarfallInvitation(study);
      var saved = study.pickup();
      check(h, study.volume().arrival() == NORTH && !north.redirect(NORTH)
          && north.redirect(Direction.WEST) && new StarfallInvitation(study).redirect(NORTH)
          && !north.confirm() && !north.redirect(Direction.EAST) && ItemStack.matches(saved, study.pickup()),
          "Returning to the same side leaves the first invitation stale");
      var stale = new StarfallInvitation(study);
      level.removeBlock(pos, false);
      level.setBlockAndUpdate(pos, state);
      var replacement = (SpecimenBlockEntity) level.getBlockEntity(pos);
      replacement.place(saved);
      check(h, !stale.confirm() && !stale.redirect(Direction.EAST) && ItemStack.matches(saved, replacement.pickup()),
          "Repacking at the same position invalidates the old owner");
      var blocked = new StarfallInvitation(replacement);
      level.setBlockAndUpdate(bend, Blocks.STONE.defaultBlockState());
      check(h, !blocked.confirm() && ItemStack.matches(saved, replacement.pickup())
          && blocked.redirect(Direction.WEST), "A late obstruction preserves the roof and allows a free redirect");
      var expected = legacy.copy();
      SpecimenBlockEntity.write(expected, prepared.redirectStarfall(Direction.WEST), 3);
      check(h, ItemStack.matches(expected, replacement.pickup()), "Only the selected side changed");
      var west = new StarfallInvitation(replacement);
      var rival = new StarfallInvitation(replacement);
      SpecimenBlockEntity.write(expected, RegionalChallenge.STARFALL.release(prepared), 3);
      check(h, west.confirm() && !west.confirm() && !rival.confirm()
          && ItemStack.matches(expected, replacement.pickup()), "One release preserves wear and the sealed find");

      level.removeBlock(bend, false);
      replacement.place(legacy);
      check(h, StarfallArc.from(pos, 1, NORTH).clear(level), "Test control denials with a clear approach");
      var player = h.makeMockServerPlayerInLevel();
      player.setGameMode(GameType.SURVIVAL);
      int pad = cell(8, 12, 8);
      int socket = cell(8, 12, 4);
      var aim = regionalTarget(h, player, replacement, socket, Direction.UP);
      player.getAbilities().mayBuild = false;
      replacement.interact(player, MAIN_HAND, aim);
      player.getAbilities().mayBuild = true;
      player.setPos(player.position().add(0, 8, 0));
      replacement.interact(player, MAIN_HAND, aim);
      check(h, ItemStack.matches(legacy, replacement.pickup()), "Require build permission and reach");
      useRegionalTarget(h, player, replacement, socket, Direction.UP);
      useRegionalTarget(h, player, replacement, pad, Direction.UP);
      check(h, ItemStack.matches(saved, replacement.pickup()), "Survival can choose but cannot simulate the ray");
      player.setGameMode(GameType.CREATIVE);
      useRegionalTarget(h, player, replacement, cell(7, 12, 1), Direction.UP);
      check(h, ItemStack.matches(saved, replacement.pickup()), "The mint rim cannot confirm a clear path");
      level.setBlockAndUpdate(bend, Blocks.STONE.defaultBlockState());
      useRegionalTarget(h, player, replacement, pad, Direction.UP);
      check(h, ItemStack.matches(saved, replacement.pickup()), "A blocked pad preserves the selected roof");
      useRegionalTarget(h, player, replacement, cell(3, 12, 10), Direction.UP);
      check(h, replacement.volume().arrival() == Direction.WEST, "Redirect from a socket corner");
      useRegionalTarget(h, player, replacement, cell(7, 12, 7), Direction.UP);
      check(h, ItemStack.matches(expected, replacement.pickup()), "A pad corner confirms the clear path");
    } finally {
      level.removeBlock(bend, false);
      level.removeBlock(pos, false);
    }
  }

  private static void verifyStarfallRoof(GameTestHelper h, SpecimenVolume v) {
    var seal = RegionalChallenge.STARFALL;
    int[] sockets = {cell(8, 12, 4), cell(4, 12, 11), cell(11, 12, 11)};
    int[] edges = {cell(7, 12, 1), cell(1, 12, 7), cell(14, 12, 7)};
    Direction[] sides = {NORTH, Direction.WEST, Direction.EAST};
    int pad = cell(7, 12, 7);
    check(h, v.material(pad) == Material.ROCK && v.exposed(pad, Direction.UP)
        && (seal.color(v, pad) == 0xffea95) == (v.arrival() != null), "Only a chosen route lights the pad");
    for (int i = 0; i < sides.length; i++) {
      int socket = sockets[i], edge = edges[i];
      boolean selected = v.arrival() == sides[i];
      check(h, v.material(socket) == Material.ROCK && v.exposed(socket, Direction.UP)
          && v.material(edge) == Material.ROCK && v.exposed(edge, Direction.UP)
          && seal.color(v, socket) == (selected ? 0x65ffdb : 0x21213f)
          && seal.color(v, socket + 1) == (selected ? 0x65ffdb : 0xb8a0ed)
          && (seal.color(v, edge) == 0x65ffdb) == selected, "Socket and rim agree for " + sides[i]);
    }
  }

  private static void verifyStarTrail(GameTestHelper h, SpecimenVolume v, int first, int second) {
    // Each sample lies opposite the star of the same index (north, west, east).
    int[] arcs = {cell(7, 12, 9), cell(11, 12, 7), cell(5, 12, 7)};
    for (int opposite = 0; opposite < arcs.length; opposite++) {
      int i = arcs[opposite];
      int color = RegionalChallenge.STARFALL.color(v, i);
      boolean active = first >= 0 && opposite != first;
      boolean spent = second >= 0 && opposite != second;
      check(h, v.exposed(i, Direction.UP) && (active ? color == (spent ? 0x65ffdb : 0xead6ff)
          : color != 0x65ffdb && color != 0xead6ff), "Star trail opposite " + opposite);
    }
  }

  private static void verifyStarfall(GameTestHelper h, SpecimenVolume raw, ItemStack sample) {
    var seal = RegionalChallenge.STARFALL;
    int[] stars = {cell(8, 15, 4), cell(4, 15, 11), cell(11, 15, 11)};
    Direction[] sides = {NORTH, Direction.WEST, Direction.EAST};
    check(h, raw.arrival() == null, "No arrival before striking a star");
    var west = raw.work(stars[1], Direction.UP, Tool.HAMMER);
    var legacy = new SpecimenVolume(west.cuts(), 0, false, raw.crust(), raw.pose(), raw.deposit(), false);
    check(h, legacy.work(stars[0], Direction.UP, Tool.HAMMER).arrival() == Direction.WEST,
        "One old star identifies the original choice");
    var pair = west.work(stars[0], Direction.UP, Tool.HAMMER);
    var ambiguous = new SpecimenVolume(pair.cuts(), 0, false, raw.crust(), raw.pose(), raw.deposit(), false);
    var prepared = ambiguous.work(stars[2], Direction.UP, Tool.HAMMER);
    check(h, ambiguous.arrival() == null && prepared.arrival() == null && seal.ready(prepared),
        "An old pair cannot tell us which star came first");
    verifyStarTrail(h, raw, -1, -1);
    verifyStarTrail(h, ambiguous, -1, -1);
    verifyStarfallRoof(h, prepared);
    verifyStarfallArc(h, pair, prepared);
    verifyPlacedStarfall(h, sample, prepared);
    for (int span = 2; span <= 3; span++) verifyLargeStarfall(h, sample, prepared, span);
    check(h, pair.redirectStarfall(Direction.EAST) == pair
        && prepared.redirectStarfall(Direction.SOUTH) == prepared
        && prepared.redirectStarfall(null) == prepared, "Only prepared studies accept a star side");
    for (var side : sides) {
      var chosen = prepared.redirectStarfall(side);
      var packed = sample.copy();
      SpecimenBlockEntity.write(packed, chosen, 3);
      var restored = SpecimenBlockEntity.read(packed);
      verifyStarfallRoof(h, restored);
      check(h, restored.arrival() == side && restored.redirectStarfall(side) == restored
          && restored.condition() == prepared.condition() && Arrays.equals(restored.cuts(), prepared.cuts())
          && seal.ready(restored), "Old prepared studies can choose and pack any side");
    }
    for (int first = 0; first < 3; first++) {
      for (int step : new int[] {1, 2}) {
        var v = raw;
        var expected = new BitSet();
        for (int n = 0; n < 3; n++) {
          int hit = stars[(first + step * n) % 3];
          check(h, seal.release(v) == v && v.work(hit, Direction.UP, Tool.DRILL) == v,
              "No early release or drill selection");
          var shot = v.preview(hit, Direction.UP, Tool.HAMMER);
          check(h, shot.changes() && !expected.intersects(shot.cells()), "One fresh star per stroke");
          expected.or(shot.cells());
          var packed = sample.copy();
          SpecimenBlockEntity.write(packed, v.work(hit, Direction.UP, Tool.HAMMER), n + 1);
          v = SpecimenBlockEntity.read(packed);
          verifyStarTrail(h, v, n == 2 ? -1 : first, n == 1 ? (first + step) % 3 : -1);
          check(h, v.arrival() == sides[first] && v.condition() == 100
              && BitSet.valueOf(v.cuts()).equals(expected) && seal.ready(v) == (n == 2),
              "Packed Starfall keeps the first approach and exact preview after stroke " + (n + 1));
        }
        verifyStarfallRoof(h, v);
        var alternate = sides[(first + step) % 3];
        var packedAgain = sample.copy();
        SpecimenBlockEntity.write(packedAgain, v.redirectStarfall(alternate), 3);
        var redirected = SpecimenBlockEntity.read(packedAgain);
        verifyStarfallRoof(h, redirected);
        check(h, redirected.arrival() == alternate && redirected.condition() == v.condition()
            && Arrays.equals(redirected.cuts(), v.cuts()), "Redirect without further excavation");
        var opened = seal.release(redirected);
        check(h, opened != redirected && opened.arrival() == null && seal.release(opened) == opened
            && opened.redirectStarfall(alternate) == opened && Arrays.equals(opened.cuts(), seal.release(v).cuts()),
            "One lift consumes the approach");
      }
    }
  }

  private static void verifyChallenge(GameTestHelper h, SpecimenVolume v, ItemStack sample) {
    var up = Direction.UP;
    var drill = Tool.DRILL;
    var hammer = Tool.HAMMER;
    var brush = Tool.BRUSH;
    int center = cell(8, v.deposit().challenge.height(8, 8), 8);
    check(h, v.deposit().challenge.release(v) == v, "Cannot skip preparation");
    boolean cue = switch (v.deposit()) {
      case SALT -> v.work(FRONT, NORTH, drill) == v && v.work(FRONT, NORTH, brush).cleared() > 100
          && v.preview(cell(8, 14, 3), Direction.SOUTH, brush).cells().get(cell(8, 14, 3));
      case SHALE -> v.work(cell(8, 10, 0), NORTH, hammer).material(cell(2, 12, 5)) == Material.AIR;
      case MICA -> v.work(center, up, brush) == v && v.work(cell(14, 12, 8), up, brush).cleared() > 50;
      case FAULTED -> v.work(center, up, hammer) == v;
      case FROSTBOUND -> v.work(center, up, drill) == v && v.work(FRONT, NORTH, drill).cleared() > 50;
      case RIVERBED -> v.work(center, up, brush) == v && v.work(cell(2, 12, 1), up, brush).cleared() > 40;
      case AMBER -> v.work(center, up, brush) == v && v.work(cell(4, 15, 8), up, brush).cleared() > 25;
      case BASALT -> {
        var cap = cell(4, 15, 4);
        var cool = v.work(cap, up, drill);
        yield v.work(cap, up, hammer) == v && cool != v && cool.work(cell(4, 13, 4), up, hammer) != cool;
      }
      case CINDER -> v.work(center, up, drill) == v
          && v.work(cell(12, 15, 8), up, hammer).work(center, up, drill).cleared() > 180;
      case WHISPERING -> v.work(cell(11, 15, 8), up, hammer) == v
          && v.work(cell(3, 13, 8), up, hammer).cleared() > 0;
      case BROOD -> {
        verifyBrood(h, v, sample);
        yield v.work(center, up, hammer) == v && v.work(center, up, brush) == v;
      }
      case MIRROR -> v.work(FRONT, NORTH, drill).material(cell(8, 9, 15)) == Material.AIR;
      case ORBIT -> v.work(cell(1, 15, 8), up, hammer).material(cell(14, 15, 7)) == Material.AIR;
      case VOID -> {
        var bore = v.work(cell(5, 9, 0), NORTH, drill);
        yield v.work(FRONT, NORTH, drill) == v && v.work(FRONT, NORTH, brush).cleared() > 0
            && bore.material(cell(5, 9, 3)) == Material.AIR
            && bore.material(cell(5, 9, 4)) == Material.ROCK
            && bore.material(cell(5, 9, 8)) == v.material(cell(5, 9, 8));
      }
      case STARFALL -> v.work(center, up, hammer) == v && v.work(cell(8, 15, 4), up, hammer).cleared() > 0;
      case REEDED -> v.work(cell(5, 13, 5), up, drill).cleared() > 120;
      case CORAL -> v.work(cell(3, 13, 0), NORTH, drill) == v
          && v.work(cell(3, 13, 0), NORTH, brush).cleared() > 40;
      case HONEYCOMB -> v.work(cell(2, 13, 2), up, drill) == v
          && v.work(cell(2, 13, 2), up, brush).material(cell(2, 6, 2)) == Material.AIR;
      case TUFA -> v.work(cell(7, 7, 0), NORTH, drill).material(cell(1, 7, 1)) == Material.AIR;
      case DRIPSTONE -> v.work(cell(3, 15, 3), up, hammer) == v
          && v.work(cell(3, 13, 3), NORTH, hammer).cleared() > 80;
      case BOG -> v.work(FRONT, NORTH, drill) == v
          && v.work(cell(8, 2, 0), NORTH, drill).work(center, up, brush).cleared() > 80;
      case PETRIFIED -> v.work(cell(1, 11, 0), NORTH, drill).material(cell(1, 11, 15)) == Material.AIR;
      case FULGURITE -> {
        verifyDischarge(h, v);
        yield v.work(cell(8, 10, 0), NORTH, hammer).material(cell(11, 0, 0)) == Material.AIR;
      }
      case LODESTONE -> {
        var turned = v.work(FRONT, NORTH, drill);
        yield turned.material(cell(15, 9, 2)) == Material.AIR
            && turned.material(cell(8, 9, 3)) == Material.AIR;
      }
      case MYCELIAL -> v.work(cell(4, 9, 0), NORTH, brush).material(cell(4, 15, 4)) == Material.AIR;
      default -> false;
    };
    if (v.deposit() == Deposit.STARFALL) verifyStarfall(h, v, sample);
    if (v.deposit() == Deposit.ORBIT && v.pose() == Pose.FLAT) {
      var chipped = v.work(cell(3, 13, 6), up, hammer)
          .work(cell(10, 11, 1), up, hammer).work(cell(7, 6, 12), up, hammer);
      int edge = cell(6, 6, 0);
      check(h, chipped.ordinary(edge, up, hammer).damage() == 0
          && chipped.preview(edge, up, hammer).damage() == 4,
          "A remote shock at risk turns the entire Orbit hammer preview red");
    }
    check(h, cue, "Expected distinct opening cue for " + v.deposit());
  }

  private static void stationCaller(ServerPlayer player, BlockPos feet) {
    player.setDeltaMovement(Vec3.ZERO);
    player.setPos(Vec3.atBottomCenterOf(feet));
  }

  // A bat supplies a real bounding box and server clock. Neither bat has helper AI.
  private static void verifyLanding(GameTestHelper h, int span, GameType mode) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(1, 1, 1));
    var sample = RegionalStudies.layered(42, Deposit.AMBER, GeodeShell.MICA);
    var route = removeLayers(h, sample, SpecimenBlockEntity.read(sample));
    var exposed = route.volume();
    var prepared = exposed.work(cell(4, 15, 8), Direction.UP, Tool.BRUSH)
        .work(cell(11, 15, 8), Direction.UP, Tool.BRUSH);
    check(h, RegionalChallenge.AMBER.ready(prepared), "Peel the cap before preparing the landing");
    GeodeItem.sized(sample, span);
    SpecimenBlockEntity.write(sample, prepared, route.strokes() + 2);
    level.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState()
        .setValue(GeodeFootprint.SECTION, GeodeFootprint.start(span)));
    GeodeFootprint.fill(level, pos, span);
    var be = (SpecimenBlockEntity) level.getBlockEntity(pos);
    be.place(sample);
    var saved = be.pickup();
    check(h, GeodeItem.span(saved) == span && be.strokes() == route.strokes() + 2,
        "Keep the selected footprint and cap plus brush wear");
    var expected = saved.copy();
    SpecimenBlockEntity.write(expected, RegionalChallenge.AMBER.release(prepared), route.strokes() + 2);
    var bat = h.spawn(EntityTypes.BAT, new BlockPos(3, 5, 3));
    bat.setNoAi(true);
    bat.setNoGravity(true);
    var other = h.spawn(EntityTypes.BAT, new BlockPos(3, 5, 3));
    other.setNoAi(true);
    other.setNoGravity(true);
    var caller = h.makeMockServerPlayerInLevel();
    caller.setGameMode(mode);
    stationCaller(caller, pos.north());
    var offer = new ItemStack(Items.HONEYCOMB, 2);
    caller.setItemInHand(MAIN_HAND, offer);
    if (span == 2) caller.setItemInHand(OFF_HAND, new ItemStack(Items.HONEYCOMB));
    var landing = new SpecimenBlockEntity.SapwingLanding(bat, caller, MAIN_HAND);
    var second = span == 3 ? h.makeMockServerPlayerInLevel() : caller;
    if (span == 3) {
      second.setGameMode(GameType.SURVIVAL);
      stationCaller(second, pos.north().east(2));
      second.setItemInHand(MAIN_HAND, new ItemStack(Items.HONEYCOMB));
    }
    var rival = new SpecimenBlockEntity.SapwingLanding(other, second, MAIN_HAND);
    var feet = new Vec3(pos.getX() + (span == 3 ? 1.15 : .75),
        pos.getY() + 14.0 * span / 17, pos.getZ() + (span == 3 ? 1.5 : .75));
    var obstruction = pos.offset(span == 3 ? 0 : 1, span, 1);
    int hold = SpecimenBlockEntity.SapwingPull.HOLD;
    if (span == 3) {
      h.runAfterDelay(1, () -> {
        other.setPos(feet.add(.70, 0, 0));
        other.setOnGround(true);
        check(h, !rival.tick(be) && rival.contactTicks() == 1, "The second bat can claim a free study");
      });
      h.runAfterDelay(2, () -> {
        bat.setPos(feet);
        bat.setOnGround(true);
        check(h, !landing.tick(be) && landing.contactTicks() == 0,
            "A contender must allow the owner its entire next tick");
        // Skip the owner's tick. The four rounds start on the next server tick.
      });
    }
    var perch = pos.offset(3, 1, 0);
    var wall = perch.west().above();
    if (span == 2) {
      var flight = new SpecimenBlockEntity.SapwingLanding(bat, caller, MAIN_HAND);
      bat.setPos(Vec3.atBottomCenterOf(perch.above()));
      bat.setOnGround(true);
      level.setBlockAndUpdate(perch, Blocks.STONE.defaultBlockState());
      check(h, !flight.approach(be, perch), "A stone ledge cannot replace a log perch");
      level.setBlockAndUpdate(perch, Blocks.OAK_LOG.defaultBlockState());
      level.setBlockAndUpdate(perch.above(), Blocks.STONE.defaultBlockState());
      check(h, !flight.approach(be, perch), "A covered log cannot launch the helper");
      level.removeBlock(perch.above(), false);
      level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
      check(h, !flight.approach(be, perch), "A wall hides the approach point from the perch");
      level.removeBlock(wall, false);
      // Bats have no juvenile state. Use the same ageable mob before and after maturity.
      var pig = h.spawn(EntityTypes.PIG, new BlockPos(3, 5, 3));
      var ageCheck = new SpecimenBlockEntity.SapwingLanding(pig, caller, MAIN_HAND);
      pig.setBaby(true);
      pig.setPos(bat.position());
      pig.setOnGround(true);
      check(h, pig.isBaby() && !ageCheck.approach(be, perch), "A juvenile cannot accept an invitation");
      pig.setBaby(false);
      pig.setPos(bat.position());
      pig.setOnGround(true);
      check(h, ageCheck.approach(be, perch), "An adult can accept from the same log");
      ageCheck.cancel();
      pig.discard();
      check(h, flight.approach(be, perch), "A clear log permits an invitation");
      // A second valid target isolates actor contention from study contention.
      var adjacent = pos.south(2);
      level.setBlockAndUpdate(adjacent, level.getBlockState(pos));
      GeodeFootprint.fill(level, adjacent, span);
      var neighbor = (SpecimenBlockEntity) level.getBlockEntity(adjacent);
      neighbor.place(saved.copy());
      var untouched = neighbor.pickup();
      var guest = h.makeMockServerPlayerInLevel();
      guest.setGameMode(mode);
      stationCaller(guest, pos.north().east(2));
      guest.setItemInHand(MAIN_HAND, new ItemStack(Items.HONEYCOMB));
      other.setPos(bat.position());
      other.setOnGround(true);
      var sameCaller = new SpecimenBlockEntity.SapwingLanding(other, caller, MAIN_HAND);
      var sameHelper = new SpecimenBlockEntity.SapwingLanding(bat, guest, MAIN_HAND);
      var independent = new SpecimenBlockEntity.SapwingLanding(other, guest, MAIN_HAND);
      check(h, !sameHelper.approach(neighbor, perch) && !sameCaller.approach(neighbor, perch),
          "Neither a second caller nor a second bat may split an invitation across studies");
      check(h, independent.approach(neighbor, perch) && flight.approach(be, perch),
          "Independent invitations can fly concurrently");
      independent.cancel();
      caller.setItemInHand(MAIN_HAND, offer.copy());
      check(h, !flight.approach(be, perch) && sameCaller.approach(neighbor, perch),
          "Replacing the stack ends the old offer and immediately frees the caller");
      flight.cancel();
      check(h, !flight.approach(be, perch) && sameCaller.approach(neighbor, perch)
          && sameHelper.approach(be, perch),
          "A stale cancellation cannot evict a successor or prevent reuse of the first helper");
      sameCaller.cancel();
      sameHelper.cancel();
      check(h, ItemStack.matches(saved, be.pickup()) && ItemStack.matches(untouched, neighbor.pickup())
          && ItemStack.matches(offer, caller.getMainHandItem()) && offer.getCount() == 2
          && guest.getMainHandItem().getCount() == 1, "Interrupted invitations preserve both studies and offers");
      bat.setPos(feet);
      bat.setOnGround(true);
      check(h, !landing.tick(be) && landing.contactTicks() == 1, "Start a fresh contact");
      be.place(saved.copy());
      check(h, sameCaller.approach(neighbor, perch), "Replacing a study frees its caller");
      sameCaller.cancel();
      check(h, !landing.tick(be) && landing.contactTicks() == 1 && !sameCaller.approach(neighbor, perch),
          "A restarted contact must reclaim the caller after the previous preparation expired");
      landing.cancel();
      bat.setPos(Vec3.atBottomCenterOf(perch.above()));
      bat.setOnGround(true);
      level.removeBlock(adjacent, false);
      caller.setItemInHand(MAIN_HAND, offer);
      check(h, flight.approach(be, perch), "Reinvite the first pair from the log");
      other.setPos(feet);
      other.setOnGround(true);
      check(h, !rival.tick(be) && rival.contactTicks() == 0, "Reserve before the first landing");
      var wing = wall.south();
      var start = bat.position();
      var hover = start.add(-2.5, .125, .5);
      var travel = hover.subtract(start);
      var body = bat.getBoundingBox();
      level.setBlockAndUpdate(wing.east(), Blocks.STONE.defaultBlockState());
      bat.setPos(start.add(travel.scale(.1)));
      bat.setOnGround(false);
      check(h, flight.approach(be, perch) && flight.contactTicks() == 0,
          "A stone beside the diagonal flight leaves room to pass");
      level.removeBlock(wing.east(), false);
      level.setBlockAndUpdate(wing, Blocks.STONE.defaultBlockState());
      var eye = start.add(0, bat.getEyeHeight(), 0);
      check(h, level.clip(new ClipContext(eye, hover, ClipContext.Block.COLLIDER,
          ClipContext.Fluid.NONE, bat)).getType() == HitResult.Type.MISS
          && level.noCollision(bat, body) && level.noCollision(bat, bat.getBoundingBox())
          && level.noCollision(bat, body.move(travel))
          && !level.noCollision(bat, body.move(travel.scale(.6))),
          "Only the passing wing clips the stone, with clear sight and endpoints");
      check(h, !flight.approach(be, perch) && flight.contactTicks() == 0
          && ItemStack.matches(saved, be.pickup()) && offer.getCount() == 2,
          "A blocked flight cancels before payment or release");
      check(h, !rival.tick(be) && rival.contactTicks() == 1,
          "The rival can claim the study on the same tick as cancellation");
      rival.cancel();
      bat.setPos(start);
      bat.setOnGround(true);
      check(h, !flight.approach(be, perch), "A clipped wing prevents departure too");
      level.removeBlock(wing, false);
      check(h, flight.approach(be, perch), "Clearing the flight permits a new departure");
      // A high detour crosses a temporary ceiling that never touches the planned route.
      var high = feet.add(0, 3.5, 0);
      var ceiling = pos.above(4);
      bat.setPos(high);
      bat.setOnGround(false);
      check(h, flight.approach(be, perch), "A clear detour can renew the invitation");
      level.setBlockAndUpdate(ceiling, Blocks.STONE.defaultBlockState());
      var departure = bat.getBoundingBox();
      boolean land = mode == GameType.CREATIVE;
      bat.setPos(land ? feet : feet.add(0, 1, 0));
      bat.setOnGround(land);
      check(h, level.noCollision(bat, departure) && level.noCollision(bat, bat.getBoundingBox())
          && !level.noCollision(bat, departure.move(0, -.75, 0))
          && level.noCollision(bat, body.expandTowards(travel)),
          "Only the actual descent crosses the ceiling");
      check(h, !(land ? flight.tick(be) : flight.approach(be, perch))
          && flight.contactTicks() == 0 && ItemStack.matches(saved, be.pickup())
          && offer.getCount() == 2 && caller.getOffhandItem().getCount() == 1,
          "A blocked detour cannot renew or begin pulling");
      check(h, !rival.tick(be) && rival.contactTicks() == 1,
          "The rival can land immediately after a blocked detour");
      rival.cancel();
      level.removeBlock(ceiling, false);
      bat.setPos(start);
      bat.setOnGround(true);
      check(h, flight.approach(be, perch), "The log permits a fresh invitation after a detour");
      var callingFrom = caller.position();
      if (mode == GameType.SURVIVAL) {
        bat.setPos(Vec3.atCenterOf(pos.offset(6, 4, 5)));
        bat.setOnGround(false);
        caller.setPos(bat.position().add(-1, 0, 0));
      } else {
        bat.setPos(feet);
        bat.setOnGround(true);
      }
      check(h, !flight.approach(be, perch), "Leaving range or grounding must end airborne renewal");
      caller.setPos(callingFrom);
      check(h, !rival.tick(be) && rival.contactTicks() == 1, "An abandoned approach frees the study now");
      rival.cancel();
      other.setPos(Vec3.atCenterOf(pos.above(4)));
      bat.setPos(Vec3.atBottomCenterOf(perch.above()));
      bat.setOnGround(true);
      check(h, flight.approach(be, perch), "A fresh departure can claim the vacated study");
      h.runAfterDelay(1, () -> {
        bat.setPos(feet.add(0, 1, 0));
        bat.setOnGround(false);
        check(h, flight.approach(be, perch) && flight.contactTicks() == 0,
            "Airborne renewal must not advance the pull");
      });
      for (int contact = 1; contact <= hold; contact++) {
        int elapsed = contact;
        h.runAfterDelay(1 + elapsed, () -> {
          bat.setPos(feet);
          bat.setOnGround(true);
          if (elapsed < hold) {
            check(h, !flight.tick(be) && flight.contactTicks() == elapsed, "Count only actual contact");
            return;
          }
          if (mode == GameType.SURVIVAL) level.removeBlock(perch, false);
          else level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
          check(h, !flight.tick(be) && flight.contactTicks() == 0
              && offer.getCount() == 2 && ItemStack.matches(saved, be.pickup()),
              "Losing perch or sight on the last tick preserves both threads and payment");
          level.removeBlock(wall, false);
          level.removeBlock(perch, false);
          check(h, !flight.tick(be) && flight.contactTicks() == 0, "Return to a log before retrying");
        });
      }
    }
    int delay = span == 3 ? 2 : hold + 1;
    if (span == 2) h.runAfterDelay(delay + 3 * hold + 1, () -> {
      caller.setItemInHand(MAIN_HAND, offer);
      level.setBlockAndUpdate(perch, Blocks.OAK_LOG.defaultBlockState());
      bat.setPos(Vec3.atBottomCenterOf(perch.above()));
      bat.setOnGround(true);
      check(h, landing.approach(be, perch), "Reinvite from a clear perch after interruption");
    });
    if (span == 2) h.runAfterDelay(delay + 3 * hold + 2, () -> {
      bat.setPos(feet.add(0, 1, 0));
      bat.setOnGround(false);
      check(h, landing.approach(be, perch) && landing.contactTicks() == 0,
          "Fly clear of the log before descending to the resin");
    });
    for (int step = 1; step <= 4 * hold; step++) {
      int tick = step;
      h.runAfterDelay(tick + delay + (span == 2 && tick > 3 * hold ? 2 : 0), () -> {
        // Control caller positions just like the bats, leaving hands and ownership untouched.
        stationCaller(caller, pos.north());
        if (span == 3) stationCaller(second, pos.north().east(2));
        if (tick == hold) level.setBlockAndUpdate(obstruction, Blocks.STONE_SLAB.defaultBlockState()
            .setValue(SlabBlock.TYPE, SlabType.TOP));
        if (tick == hold + 1) level.removeBlock(obstruction, false);
        bat.setPos(tick == 2 * hold ? feet.add(0, 1.0 / 128, 0) : feet);
        bat.setOnGround(true);
        if (tick == hold && span == 3) check(h, level.noCollision(bat, bat.getBoundingBox())
            && !level.noCollision(bat, bat.getBoundingBox().expandTowards(0, .5, 0)),
            "Only the approach clips the neighboring slab");
        // At the low corner of a two-block landing the opposite column is outside the bat.
        if (tick == hold && span == 2)
          check(h, level.noCollision(bat, bat.getBoundingBox().expandTowards(0, .5, 0)),
              "Only the shared landing patch should be obstructed");
        if (tick == 3 * hold) caller.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
        if (span == 3 && tick == 3 * hold + 1) caller.setItemInHand(MAIN_HAND, offer);
        boolean compete = span == 3 && (tick == 1 || tick >= 3 * hold);
        if (compete) {
          other.setPos(feet.add(.70, 0, 0));
          other.setOnGround(true);
          if (tick == 3 * hold + 1) rival.cancel();
          if (tick == 4 * hold)
            check(h, !rival.tick(be) && rival.contactTicks() == 0,
                "Ticking first on the payment tick cannot steal the landing");
        }
        boolean opened = landing.tick(be);
        check(h, !landing.tick(be), "A duplicate server tick cannot earn a second pull");
        if (span == 3 && tick == 1) {
          check(h, landing.contactTicks() == 1 && rival.contactTicks() == 0,
              "A missed owner tick permits a fresh takeover");
          rival.cancel();
        }
        if (compete && tick == 3 * hold)
          check(h, !rival.tick(be) && rival.contactTicks() == 1,
              "Withdrawing the offer lets another caller start immediately from zero");
        else if (compete && tick < 4 * hold)
          check(h, !rival.tick(be) && rival.contactTicks() == 0,
              "A stale cancellation or a competing landing cannot share the hold");
        if (span == 3)
          check(h, ItemStack.matches(second.getMainHandItem(), new ItemStack(Items.HONEYCOMB)),
              "Only the successful caller pays");
        if (tick % hold == 0 && tick < 4 * hold)
          check(h, landing.contactTicks() == 0, "An interruption clears progress in " + mode);
        String context = " (span " + span + ", " + mode + ", tick " + tick
            + ", distance² " + caller.distanceToSqr(bat) + ", contact " + landing.contactTicks() + ")";
        if (tick % hold != 0)
          check(h, landing.contactTicks() == tick % hold, "Lost uninterrupted Amber contact" + context);
        if (span == 2)
          check(h, ItemStack.matches(caller.getItemInHand(OFF_HAND), new ItemStack(Items.HONEYCOMB)),
              "The other hand cannot authorize or pay for a pull");
        if (tick < 4 * hold) {
          check(h, !opened && offer.getCount() == 2 && ItemStack.matches(saved, be.pickup())
              && (tick == 3 * hold ? caller.getMainHandItem().isEmpty()
                  : ItemStack.matches(caller.getMainHandItem(), new ItemStack(Items.HONEYCOMB, 2))),
              "A clipped wing, wrong surface or withdrawn offer resets the entire hold at tick " + tick);
        } else {
          int remaining = mode == GameType.CREATIVE ? 2 : 1;
          check(h, opened, "Amber did not release" + context + ", caller alive " + caller.isAlive()
              + ", helper alive " + bat.isAlive() + ", grounded " + bat.onGround());
          check(h, ItemStack.matches(caller.getMainHandItem(), new ItemStack(Items.HONEYCOMB, remaining)),
              "Expected " + remaining + " honeycomb, got " + caller.getMainHandItem() + context);
          check(h, ItemStack.matches(expected, be.pickup()), "Only the Amber crown should change" + context);
          long now = level.getGameTime();
          check(h, SpecimenBlockEntity.SapwingLanding.resting(bat, now + 399)
              && !SpecimenBlockEntity.SapwingLanding.resting(bat, now + 400)
              && !SpecimenBlockEntity.SapwingLanding.resting(other, now),
              "Only the successful adult rests for twenty seconds");
          if (span == 2) {
            be.place(saved.copy());
            bat.setPos(Vec3.atBottomCenterOf(perch.above()));
            bat.setOnGround(true);
            other.setPos(bat.position());
            other.setOnGround(true);
            check(h, !landing.approach(be, perch) && rival.approach(be, perch),
                "A fresh study accepts the same caller with a different adult during rest");
            rival.cancel();
            if (mode == GameType.CREATIVE) {
              other.discard();
              caller.setGameMode(GameType.SURVIVAL);
              verifyFlight(h, be, perch, caller, saved, expected);
            } else level.removeBlock(perch, false);
          }
          bat.discard();
          if (mode == GameType.CREATIVE) return;
          other.discard();
          level.removeBlock(pos, false);
          // Register the next batch outside the current delayed-task iteration.
          // Adding dozens of tasks here can cause this cleanup to run twice.
          var next = span == 3 ? GameType.SURVIVAL : GameType.CREATIVE;
          h.startSequence().thenExecuteAfter(1, () -> verifyLanding(h, 2, next));
        }
      });
    }
  }

  // A fresh body starts on the log. Only Minecraft collision movement can land or return it.
  private static void verifyFlight(GameTestHelper h, SpecimenBlockEntity be, BlockPos perch,
      ServerPlayer caller, ItemStack saved, ItemStack expected) {
    // The bat fits under this ceiling on departure, but cannot hover .125 above home.
    h.getLevel().setBlockAndUpdate(perch.above(2), Blocks.STONE.defaultBlockState());
    var bat = h.spawn(EntityTypes.BAT, new BlockPos(3, 5, 3));
    bat.setNoAi(true);
    bat.setNoGravity(true);
    bat.setResting(false);
    bat.setPos(Vec3.atBottomCenterOf(perch.above()));
    bat.setOnGround(true);
    var offer = new ItemStack(Items.HONEYCOMB, 2);
    caller.setItemInHand(MAIN_HAND, offer);
    var replacement = offer.copy();
    stationCaller(caller, be.getBlockPos().north());
    var home = bat.position();
    var stale = new SapwingFlight(bat, caller, MAIN_HAND, be, perch);
    caller.setItemInHand(MAIN_HAND, replacement);
    check(h, !stale.tick() && stale.phase() == SapwingFlight.Phase.ABORTED
        && !stale.tick() && bat.onGround() && home.equals(bat.position()) && stale.contactTicks() == 0
        && offer.getCount() == 2 && replacement.getCount() == 2 && ItemStack.matches(saved, be.pickup())
        && !SpecimenBlockEntity.SapwingLanding.resting(bat, h.getLevel().getGameTime()),
        "An identical replacement before launch needs a fresh invitation");
    caller.setItemInHand(MAIN_HAND, offer);
    class Trip implements Runnable {
      SapwingFlight flight = new SapwingFlight(bat, caller, MAIN_HAND, be, perch);
      int attempt, ticks, releases;
      boolean interrupted;

      public void run() {
        stationCaller(caller, be.getBlockPos().north());
        var before = bat.position();
        int contact = flight.contactTicks();
        boolean swap = attempt == 0 && ticks == 5;
        if (swap) {
          check(h, flight.phase() == SapwingFlight.Phase.OUTBOUND && !bat.onGround(), "Expected airborne swap");
          caller.setItemInHand(MAIN_HAND, replacement);
          interrupted = true;
        } else if ((attempt == 1 && ticks == 5) || (attempt == 2 && contact == 9)) {
          caller.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
          interrupted = true;
        }
        boolean opened = flight.tick();
        if (opened) releases++;
        String where = " trip " + attempt + " tick " + ticks + " " + flight.phase() + " " + bat.position();
        var after = bat.position();
        var phase = flight.phase();
        int progress = flight.contactTicks();
        check(h, before.distanceToSqr(after) <= .221 * .221 && phase != SapwingFlight.Phase.ABORTED,
            "Invalid flight step" + where);
        check(h, !flight.tick() && after.equals(bat.position()) && phase == flight.phase()
            && progress == flight.contactTicks(), "Duplicate flight step" + where);
        if (swap) check(h, phase == SapwingFlight.Phase.RETURN && before.equals(after),
            "Replacement should immediately turn the helper home" + where);
        if (opened) check(h, attempt == 3 && contact == 9 && releases == 1, "Early release" + where);
        if (flight.contactTicks() > 0)
          check(h, bat.onGround() && flight.contactTicks() == contact + 1, "Unsupported pull" + where);
        check(h, replacement.getCount() == 2 && offer.getCount() == 2 - releases && ItemStack.matches(releases == 0 ? saved : expected, be.pickup())
            && SpecimenBlockEntity.SapwingLanding.resting(bat, h.getLevel().getGameTime()) == (releases == 1),
            "Flight changed payment, study or rest" + where);
        if (flight.phase() == SapwingFlight.Phase.PERCHED) {
          check(h, bat.onGround() && bat.position().distanceToSqr(Vec3.atBottomCenterOf(perch.above())) < 1e-8,
              "Missed return" + where);
          if (attempt == 3) {
            check(h, releases == 1, "Retry failed" + where);
            bat.discard();
            h.getLevel().removeBlock(perch.above(2), false);
            verifySapwing(h, be, perch, caller, saved, expected);
            return;
          }
          check(h, interrupted && releases == 0, "Returned before interruption" + where);
          caller.setItemInHand(MAIN_HAND, offer);
          flight = new SapwingFlight(bat, caller, MAIN_HAND, be, perch);
          attempt++;
          ticks = 0;
          interrupted = false;
        } else ticks++;
        h.startSequence().thenExecuteAfter(1, this);
      }
    }
    h.startSequence().thenExecuteAfter(1, new Trip());
  }

  // Only set up the starting perch. The registered adult now flies on its own entity ticks.
  private static void verifySapwing(GameTestHelper h, SpecimenBlockEntity be, BlockPos perch,
      ServerPlayer caller, ItemStack saved, ItemStack expected) {
    var level = h.getLevel();
    be.place(saved.copy());
    var home = Vec3.atBottomCenterOf(perch.above());
    var wing = h.spawn(SapwingContent.SAPWING.get(), new BlockPos(3, 5, 3));
    wing.setPos(home);
    wing.setOnGround(true);
    var offer = new ItemStack(Items.HONEYCOMB, 2);
    class LiveTrip implements Runnable {
      boolean retry, airborne;
      int pulls;
      Vec3 previous;

      void invite() {
        stationCaller(caller, be.getBlockPos().north());
        caller.setItemInHand(MAIN_HAND, offer);
        check(h, !wing.isBaby() && Sapwing.invite(caller, MAIN_HAND, be),
            "An adult Sapwing should accept the prepared study from its log, retry=" + retry);
        previous = wing.position();
        check(h, previous.distanceToSqr(home) <= .221 * .221, "Sapwing skipped the approach at launch");
        airborne = false;
        pulls = 0;
        h.startSequence().thenExecuteAfter(1, this);
      }

      public void run() {
        stationCaller(caller, be.getBlockPos().north());
        var phase = wing.flightPhase();
        int progress = wing.pullTicks();
        String where = " retry=" + retry + " " + phase + " pull=" + progress + " " + wing.position();
        check(h, wing.isAlive() && previous.distanceToSqr(wing.position()) <= .221 * .221,
            "Invalid Sapwing flight step" + where);
        previous = wing.position();
        if (phase.equals("OUTBOUND") && !wing.onGround()) airborne = true;
        if (progress > 0) {
          check(h, airborne && wing.onGround() && wing.amberSpan() == be.span()
              && progress == pulls + 1 && progress <= (retry ? 10 : 5),
              "Expected consecutive supported Sapwing pulls" + where);
          pulls = progress;
          if (!retry && pulls == 5) caller.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
        } else {
          check(h, pulls == 0 || pulls == (retry ? 10 : 5), "Lost pull progress" + where);
        }
        boolean opened = pulls == 10;
        check(h, offer.getCount() == (opened ? 1 : 2)
            && (!retry && pulls == 5 ? caller.getMainHandItem().isEmpty() : caller.getMainHandItem() == offer)
            && ItemStack.matches(opened ? expected : saved, be.pickup())
            && SpecimenBlockEntity.SapwingLanding.resting(wing, level.getGameTime()) == opened,
            "Sapwing changed payment, packed study or rest" + where);
        if (!phase.equals("PERCHED")) {
          h.startSequence().thenExecuteAfter(1, this);
          return;
        }
        check(h, progress == 0 && pulls == (retry ? 10 : 5) && wing.onGround()
            && wing.position().distanceToSqr(home) < 1e-8, "Incomplete trip or missed log" + where);
        if (!retry) {
          retry = true;
          invite();
          return;
        }
        be.place(saved.copy());
        check(h, !Sapwing.invite(caller, MAIN_HAND, be) && offer.getCount() == 1
            && ItemStack.matches(saved, be.pickup()), "A resting adult must decline a fresh study");
        wing.discard();
        level.removeBlock(perch, false);
        level.removeBlock(be.getBlockPos(), false);
        h.succeed();
      }
    }
    new LiveTrip().invite();
  }

  // Exercise the bare puzzle and the intact base exposed under Rime in every pose.
  private static void verifyDripstone(GameTestHelper h, SpecimenVolume v) {
    var shape = new SpecimenShape(v);
    for (int x : new int[] {3, 12}) for (int z : new int[] {3, 12}) {
      int top = cell(x, 15, z), neck = cell(x, 13, z);
      var tooth = RegionalChallenge.DRIPSTONE;
      int dx = x == 3 ? -1 : 1, dz = z == 3 ? -1 : 1;
      int seam = tooth.color(v, top);
      check(h, seam != tooth.color(v, neck) && seam != tooth.color(v, cell(x - dx, 15, z - dz)),
          "Distinguish the guide from the neck and plain ridge");
      for (int y = 14; y <= 15; y++) for (int n = 0; n <= 2; n++) {
        int a = cell(x + n * dx, y, z), b = cell(x, y, z + n * dz);
        check(h, v.material(a) == Material.ROCK && v.material(b) == Material.ROCK
            && tooth.color(v, a) == seam && tooth.color(v, b) == seam,
            "Carry the guide over both lips");
      }
      var face = z == 3 ? NORTH : Direction.SOUTH;
      // Rime keeps its taller grid even after the cap is gone. Aim through
      // the recess from both player heights used in the regional client route.
      for (double eye : new double[] {.62, 1.62}) {
        double across = (x + .5) / SIZE;
        var from = new net.minecraft.world.phys.Vec3(across, eye, z == 3 ? -3.5 : 4.5);
        var aim = new net.minecraft.world.phys.Vec3(across, 13.344 / v.height(), (z == 3 ? 3 : 13) / 16.0);
        var hit = shape.clip(from, aim.add(aim.subtract(from).scale(.05)), BlockPos.ZERO);
        check(h, hit != null && hit.getDirection() == face && SpecimenShape.target(v, hit) == neck,
            "Sight the recessed neck at eye height " + eye + " on grid " + v.height());
      }
      check(h, v.visibleFrom(top, Direction.UP) && !v.preview(top, Direction.UP, Tool.HAMMER).changes()
          && v.work(top, Direction.UP, Tool.HAMMER) == v, "An overhead strike must leave the tooth intact");
      var expected = new BitSet();
      for (int i = 0; i < CELLS; i++)
        if (y(i) >= 12 && x(i) / 8 == x / 8 && z(i) / 8 == z / 8 && v.material(i) == Material.ROCK)
          expected.set(i);
      int end = cell(x == 3 ? 2 : 13, 13, z);
      var side = x == 3 ? Direction.WEST : Direction.EAST;
      check(h, v.visibleFrom(end, side) && v.preview(end, side, Tool.HAMMER).cells().equals(expected),
          "Approach the same neck from the shorter side");
      var after = v.work(neck, face, Tool.HAMMER);
      var changed = BitSet.valueOf(after.cuts());
      changed.xor(BitSet.valueOf(v.cuts()));
      check(h, expected.cardinality() == 142 && v.visibleFrom(neck, face)
          && v.preview(neck, face, Tool.HAMMER).cells().equals(expected)
          && changed.equals(expected) && after.condition() == v.condition(), "Topple exactly one tooth");
    }
  }

  private static void verifyFaults(GameTestHelper h, SpecimenVolume raw, ItemStack sample) {
    var up = Direction.UP;
    var hammer = Tool.HAMMER;
    var fault = raw.deposit().challenge;
    var singles = raw;
    for (int key : new int[] {cell(4, 15, 4), cell(11, 14, 4), cell(4, 13, 11), cell(11, 15, 11)}) {
      var next = singles.work(key, up, hammer);
      check(h, next.cleared() > singles.cleared() + 100, "Each gold key still lifts its own plate");
      singles = next;
    }
    for (int row : new int[] {4, 11}) {
      int west = cell(4, fault.height(4, row), row), east = cell(11, fault.height(11, row), row);
      var left = raw.work(west, up, hammer);
      var expected = BitSet.valueOf(left.work(east, up, hammer).cuts());
      int hit = cell(8, fault.height(8, row), row);
      int other = cell(7, fault.height(7, 15 - row), 15 - row);
      check(h, left.work(hit, up, hammer) == left && fault.color(left, hit) != fault.color(raw, hit)
          && raw.work(hit, up, Tool.DRILL) == raw, "A lone plate loses its shortcut");
      var preview = (BitSet) expected.clone();
      preview.andNot(BitSet.valueOf(raw.cuts()));
      for (int x = 6; x <= 9; x++) {
        int target = cell(x, fault.height(x, row), row);
        check(h, raw.preview(target, up, hammer).cells().equals(preview),
            "Both heights preview exactly the paired plates and side cracks");
      }
      var pair = raw.work(hit, up, hammer);
      var packed = sample.copy();
      SpecimenBlockEntity.write(packed, pair);
      var restored = SpecimenBlockEntity.read(packed);
      var done = restored.work(other, up, hammer);
      check(h, BitSet.valueOf(restored.cuts()).equals(expected) && done.condition() == 100
          && Arrays.equals(done.cuts(), singles.cuts()), "Either pair first, pack, then finish in two blows");

      var gap = BitSet.valueOf(raw.cuts());
      int start = row < 8 ? 3 : 11;
      for (int z = start; z <= start + 1; z++)
        gap.set(cell(6, fault.height(6, z), z));
      var broken = raw.withCuts(gap, 0, true);
      check(h, broken.work(hit, up, hammer) == broken && fault.color(broken, hit) != fault.color(raw, hit)
          && Arrays.equals(broken.work(other, up, hammer).work(west, up, hammer).work(east, up, hammer).cuts(),
              singles.cuts()), "A severed bridge leaves the other seam and both single keys usable");
    }
  }

  private static SpecimenVolume sweep(GameTestHelper h, SpecimenVolume v, int n,
      boolean wide, int bars) {
    boolean west = (n % 2 == 0) == wide;
    if (v.pose() == Pose.UPRIGHT) west = !west;
    int z = n * 4 + 1;
    int hit = cell(west ? 2 : 13, 12 + n, z);
    int side = cell(west ? 0 : 15, 12, z);
    var face = west ? Direction.WEST : Direction.EAST;
    var expected = new BitSet();
    for (int i = 0; i < CELLS; i++)
      if (y(i) >= 12 && z(i) / 4 >= n && z(i) / 4 < n + bars && v.material(i) == Material.ROCK)
        expected.set(i);
    if (n == 2 && bars == 2) check(h, expected.cardinality() == 418, "Second Riverbed pair");
    var from = new Vec3((x(hit) + .5) / SIZE, 2, (z + .5) / SIZE);
    var pick = new SpecimenShape(v).clip(from, from.add(0, -3, 0), BlockPos.ZERO);
    check(h, pick != null && SpecimenShape.target(v, pick) == hit && v.visibleFrom(side, face)
        && v.preview(side, face, Tool.BRUSH).cells().equals(expected)
        && v.preview(hit, Direction.UP, Tool.BRUSH).cells().equals(expected)
        && v.work(hit, Direction.UP, Tool.DRILL) == v,
        "Riverbed wall and overhead targets must agree at bar " + n);
    var next = wide ? v.work(hit, Direction.UP, Tool.BRUSH) : v.work(side, face, Tool.BRUSH);
    var delta = BitSet.valueOf(next.cuts());
    delta.xor(BitSet.valueOf(v.cuts()));
    check(h, delta.equals(expected) && next.condition() == 100, "Lift only the advertised gravel");
    return next;
  }

  private static void verifyRiver(GameTestHelper h, Route route, ItemStack sample) {
    var raw = route.volume();
    var river = RegionalChallenge.RIVERBED;
    boolean west = raw.pose() != Pose.UPRIGHT;
    int inlet = cell(west ? 2 : 13, 12, 2), point = cell(west ? 13 : 2, 12, 2);
    check(h, river.color(raw, inlet) == 0x9be8da && river.color(raw, point) != river.color(raw, inlet)
        && raw.work(cell(8, 12, 1), Direction.UP, Tool.BRUSH) == raw
        && raw.work(cell(2, 13, 5), Direction.UP, Tool.BRUSH) == raw,
        "Only the active ends accept a brush and the wide end follows the flow");
    check(h, raw.preview(inlet, Direction.UP, Tool.BRUSH).cells().cardinality() == 190
        && raw.preview(point, Direction.UP, Tool.BRUSH).cells().cardinality() == 62,
        "Check both opening cursor counts");
    for (int d = 3; d <= 12; d++) {
      int x = west ? d : 15 - d;
      for (int z = 0; z < 4; z++) {
        boolean ripple = river.color(raw, cell(x, 12, z)) == 0x397e82;
        check(h, ripple == (z == 1 || z == 2 && d < 10),
            "The turquoise ripple must narrow toward the single-bar end");
      }
    }
    var packed = sample.copy();
    SpecimenBlockEntity.write(packed, sweep(h, raw, 0, true, 2));
    var fast = sweep(h, SpecimenBlockEntity.read(packed), 2, true, 2);
    var first = sweep(h, raw, 0, false, 1);
    var recovery = sweep(h, sweep(h, first, 1, true, 2), 3, true, 1);
    var slow = first;
    for (int n = 1; n <= 3; n++) slow = sweep(h, slow, n, false, 1);
    check(h, Arrays.equals(fast.cuts(), slow.cuts()) && Arrays.equals(recovery.cuts(), slow.cuts()),
        "Two, three and four sweeps expose the same riverbed");
    var gap = BitSet.valueOf(raw.cuts());
    gap.set(cell(west ? 13 : 2, 12, 3));
    var broken = raw.withCuts(gap, 0, true);
    check(h, river.color(broken, point) == river.color(broken, inlet)
        && river.hint(broken).contains("Broken bend"), "A severed turn offers only singles");
    sweep(h, broken, 0, true, 1);
    var split = BitSet.valueOf(raw.cuts());
    split.set(cell(7, 12, 5));
    sweep(h, raw.withCuts(split, 0, true), 0, true, 1);
    finishCuts(h, new Route(fast, route.strokes() + 2, route.brushes() + 2), sample);
    finishCuts(h, new Route(slow, route.strokes() + 4, route.brushes() + 4), sample);
  }

  private static SpecimenVolume cinderStroke(GameTestHelper h, SpecimenVolume v, int x,
      Tool tool, int bottom) {
    int y = tool == Tool.HAMMER ? 15 : 12;
    int hit = cell(x, y, 8);
    var expected = new BitSet();
    for (int i = 0; i < CELLS; i++)
      if (x(i) / 8 == x / 8 && y(i) >= bottom && v.material(i) == Material.ROCK) expected.set(i);
    int count = tool == Tool.DRILL ? 126 : bottom == 13 ? 120 : 246;
    check(h, expected.cardinality() == count, "Cinder cursor count for " + tool);
    var from = new Vec3((x + .5) / SIZE, 2, 8.5 / SIZE);
    var pick = new SpecimenShape(v).clip(from, from.add(0, -3, 0), BlockPos.ZERO);
    check(h, pick != null && SpecimenShape.target(v, pick) == hit
        && v.preview(hit, Direction.UP, tool).cells().equals(expected)
        && v.work(hit, Direction.UP, tool == Tool.HAMMER ? Tool.DRILL : Tool.HAMMER) == v,
        "Only the indicated tool may lift this Cinder half");
    if (tool == Tool.HAMMER) {
      var side = x < 8 ? Direction.WEST : Direction.EAST;
      int lip = cell(x, 13, 8);
      check(h, v.visibleFrom(lip, side) && v.preview(lip, side, tool).cells().equals(expected),
          "The outer lip and top must show the same hammer cut");
    }
    var next = v.work(hit, Direction.UP, tool);
    var delta = BitSet.valueOf(next.cuts());
    delta.xor(BitSet.valueOf(v.cuts()));
    check(h, !expected.isEmpty() && delta.equals(expected) && next.condition() == 100,
        "Cinder cuts must match the preview and preserve condition");
    return next;
  }

  private static void verifyCinder(GameTestHelper h, Route route, ItemStack sample) {
    var raw = route.volume();
    var cinder = RegionalChallenge.CINDER;
    for (int x = 2; x <= 13; x++) {
      int top = x <= 3 || x >= 12 ? 15 : 12;
      for (int z : new int[] {7, 8})
        for (int y = 12; y <= top; y++)
          check(h, cinder.color(raw, cell(x, y, z)) == 0xe64a1c
              && cinder.color(raw, cell(x, y, 6)) != 0xe64a1c,
              "A two-row heat channel must cross the floor and climb both rims");
    }
    for (int start : new int[] {2, 13}) {
      int other = 15 - start, floor = start == 2 ? 6 : 9;
      int lip = cell(other, 13, 8);
      var opened = cinderStroke(h, raw, start, Tool.HAMMER, 13);
      check(h, cinder.color(opened, lip) == cinder.color(raw, lip)
          && cinder.color(opened, cell(floor, 12, 8)) == 0xffcc42
          && opened.work(cell(15 - floor, 12, 8), Direction.UP, Tool.DRILL) == opened,
          "Opening one rim must leave the far floor locked");
      var packed = sample.copy();
      SpecimenBlockEntity.write(packed, cinderStroke(h, opened, floor, Tool.DRILL, 12));
      var cooled = SpecimenBlockEntity.read(packed);
      check(h, cinder.hint(cooled).contains("pale") && cinder.color(cooled, lip) == 0xe5ffff
          && cooled.work(cell(15 - floor, 12, 8), Direction.UP, Tool.HAMMER) == cooled,
          "The cooled rim, not the floor, accepts the last hammer");
      var fast = cinderStroke(h, cooled, other, Tool.HAMMER, 12);

      var both = cinderStroke(h, opened, other, Tool.HAMMER, 13);
      SpecimenBlockEntity.write(packed, cinderStroke(h, both, floor, Tool.DRILL, 12));
      var last = SpecimenBlockEntity.read(packed);
      check(h, cinder.color(last, cell(15 - floor, 12, 8)) == 0xffcc42
          && !cinder.hint(last).contains("pale"), "No rim remains to cool");
      var slow = cinderStroke(h, last, 15 - floor, Tool.DRILL, 12);
      check(h, Arrays.equals(fast.cuts(), slow.cuts()), "Both Cinder routes expose the same stone");
      finishCuts(h, new Route(fast, route.strokes() + 3, route.brushes()), sample);
      finishCuts(h, new Route(slow, route.strokes() + 4, route.brushes()), sample);
    }
  }

  private static SpecimenVolume pullCap(GameTestHelper h, SpecimenVolume v, int hit, Direction face) {
    var preview = v.preview(hit, face, Tool.BRUSH);
    var after = v.work(hit, face, Tool.BRUSH);
    var delta = BitSet.valueOf(after.cuts());
    delta.xor(BitSet.valueOf(v.cuts()));
    check(h, v.visibleFrom(hit, face) && delta.get(hit) && delta.equals(preview.cells())
        && preview.damage() == 0 && after.condition() == 100, "Reachable, exact Mycelial pull");
    for (int i = delta.nextSetBit(0); i >= 0; i = delta.nextSetBit(i + 1))
      check(h, x(i) / 8 == x(hit) / 8 && z(i) / 8 == z(hit) / 8
          && v.material(i) == Material.ROCK, "Leave other networks and protected cells intact");
    return after;
  }

  private static SpecimenVolume nick(GameTestHelper h, SpecimenVolume v, int hit, Direction face) {
    var expected = new BitSet();
    expected.set(hit);
    var preview = v.preview(hit, face, Tool.DRILL);
    var after = v.work(hit, face, Tool.DRILL);
    var delta = BitSet.valueOf(after.cuts());
    delta.xor(BitSet.valueOf(v.cuts()));
    check(h, v.visibleFrom(hit, face) && preview.cells().equals(expected) && delta.equals(expected)
        && preview.damage() == 0 && after.condition() == 100, "Nick only the exposed Mycelial riser");
    return after;
  }

  private static void verifyMycelial(GameTestHelper h, Route route, ItemStack sample) {
    var v = route.volume();
    var fungus = RegionalChallenge.MYCELIAL;
    int north = cell(4, 9, 0), west = cell(0, 9, 4), top = cell(4, 15, 4);
    check(h, v.work(top, Direction.UP, Tool.BRUSH) == v && v.work(north, NORTH, Tool.DRILL) == v
        && v.work(north, NORTH, Tool.HAMMER) == v, "Start on the spores, never the intact crown");
    for (int[] step : new int[][] {{11,0}, {12,0}, {12,1}, {13,1}, {14,1}, {14,2}, {15,2}, {15,3}})
      check(h, fungus.color(v, cell(4, step[0], step[1])) == 0xeac2ae
          && fungus.color(v, cell(step[1], step[0], 4)) == 0xeac2ae,
          "Both pale runners climb the exposed risers");
    check(h, v.preview(north, NORTH, Tool.BRUSH).cells().cardinality() == 207,
        "Check the intact native cursor count");
    var normal = v;
    for (int x : new int[] {4, 11}) {
      for (int z : new int[] {4, 11}) {
        var a = pullCap(h, normal, cell(x, 9, z == 4 ? 0 : 15), z == 4 ? NORTH : Direction.SOUTH);
        var b = pullCap(h, normal, cell(x == 4 ? 0 : 15, 9, z), x == 4 ? Direction.WEST : Direction.EAST);
        check(h, Arrays.equals(a.cuts(), b.cuts()) && a.material(cell(x, 15, z)) == Material.AIR,
            "Either wall pulls the same intact cap");
        normal = a;
      }
    }
    finishCuts(h, new Route(normal, route.strokes() + 4, route.brushes() + 4), sample);

    check(h, v.work(cell(4, 14, 1), Direction.UP, Tool.DRILL) == v
        && v.work(cell(5, 13, 1), NORTH, Tool.DRILL) == v
        && v.work(cell(4, 13, 1), NORTH, Tool.HAMMER) == v,
        "Keep the rest of the seal closed");
    var one = nick(h, v, cell(4, 13, 1), NORTH);
    var near = pullCap(h, one, north, NORTH);
    check(h, near.cleared() - one.cleared() == 12 && near.material(cell(4, 14, 1)) == Material.ROCK
        && near.material(top) == Material.ROCK && near.work(top, Direction.UP, Tool.BRUSH) == near
        && pullCap(h, near, west, Direction.WEST).material(top) == Material.AIR,
        "Nine spores and three runner cells stop at the gap, leaving the other feed usable");
    var broken = nick(h, near, cell(1, 13, 4), Direction.WEST);
    var packed = sample.copy();
    SpecimenBlockEntity.write(packed, broken);
    var restored = SpecimenBlockEntity.read(packed);
    check(h, Arrays.equals(restored.cuts(), broken.cuts()) && fungus.hint(restored).contains("stump")
        && fungus.color(restored, top) == fungus.color(v, north)
        && fungus.color(restored, top) != fungus.color(v, top)
        && restored.work(cell(11, 15, 4), Direction.UP, Tool.BRUSH) == restored,
        "Only a stranded stump lights up after packing");
    var recovered = pullCap(h, restored, top, Direction.UP);
    check(h, recovered.cleared() - restored.cleared() == 183
        && recovered.material(cell(3, 12, 3)) == Material.AIR
        && recovered.material(west) == Material.ROCK, "Recover the cap without crossing the west gap");
    var open = pullCap(h, recovered, cell(11, 9, 0), NORTH);
    open = pullCap(h, open, cell(4, 9, 15), Direction.SOUTH);
    open = pullCap(h, open, cell(11, 9, 15), Direction.SOUTH);
    check(h, fungus.color(open, west) != fungus.color(v, west)
        && open.work(west, Direction.WEST, Tool.BRUSH) == open,
        "A leftover patch stops advertising a brush once the seal is gone");
    finishCuts(h, new Route(open, route.strokes() + 7, route.brushes() + 5), sample);

    // Replay the client on the northeast cap, where sand interrupts the lower stem.
    var east = pullCap(h, v, north, NORTH);
    east = nick(h, east, cell(11, 13, 1), NORTH);
    east = pullCap(h, east, cell(11, 9, 0), NORTH);
    east = nick(h, east, cell(14, 13, 4), Direction.EAST);
    int size = v.pose() == Pose.FLAT ? 175 : v.pose() == Pose.UPRIGHT ? 183 : 179;
    check(h, east.cleared() - v.cleared() == 221
        && pullCap(h, east, cell(11, 15, 4), Direction.UP).cleared() - east.cleared() == size,
        "Check the pose-specific native stump count");
  }

  private static void verifyDischarge(GameTestHelper h, SpecimenVolume v) {
    // Sever the left fork below the crossbar. The isolated foot remains exposed.
    var split = v.work(cell(6, 1, 0), NORTH, Tool.DRILL);
    int hit = cell(4, 3, 0), foot = cell(4, 0, 0);
    check(h, split.material(cell(5, 1, 0)) == Material.AIR && split.material(foot) == Material.ROCK,
        "Drill a gap above the left foot");
    var flash = split.preview(hit, NORTH, Tool.HAMMER);
    var after = split.work(hit, NORTH, Tool.HAMMER);
    var changed = BitSet.valueOf(after.cuts());
    changed.xor(BitSet.valueOf(split.cuts()));
    var expected = new BitSet();
    for (int x = 4; x <= 11; x++) expected.set(cell(x, 3, 0));
    for (int y = 2; y >= 0; y--) expected.set(cell(11 - y, y, 0));
    check(h, flash.cells().equals(expected), "Preview only the crossbar and intact diagonal fork");
    check(h, changed.equals(expected) && after.condition() == split.condition(),
        "A flash cannot cross a gap, climb, jump to the far wall or cut unmarked stone");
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
    var top = raw.work(cell(4, 15, 3), Direction.UP, Tool.BRUSH);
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

  // Carry wear and reward stroke counts across the boundary between caps and base.
  private record Route(SpecimenVolume volume, int strokes, int brushes) {}

  /** Choose only visible pixels, on the four walls or top. Never pass through the stand. */
  private static void verifyAmber(GameTestHelper h, Route route, ItemStack sample) {
    var amber = RegionalChallenge.AMBER;
    var up = Direction.UP;
    int center = cell(8, 13, 8);
    for (int first : new int[] {4, 11}) {
      var v = route.volume();
      var packed = sample.copy();
      int dim = amber.color(v, center);
      check(h, v.work(center, up, Tool.BRUSH) == v && !amber.ready(v), "Amber starts sealed");
      for (int x : new int[] {first, 15 - first}) {
        int hit = cell(x, 15, 8);
        var mask = new BitSet();
        for (int a : new int[] {x, x == 4 ? 3 : 12})
          for (int y = 14; y <= 15; y++)
            for (int z = 0; z < 16; z++)
              if (v.material(cell(a, y, z)) == Material.ROCK) mask.set(cell(a, y, z));
        check(h, mask.cardinality() == 60 && v.visibleFrom(hit, up) && v.work(hit, up, Tool.DRILL) == v
            && v.preview(hit, up, Tool.BRUSH).cells().equals(mask), "Brush only the selected band");
        mask.or(BitSet.valueOf(v.cuts()));
        SpecimenBlockEntity.write(packed, v.work(hit, up, Tool.BRUSH));
        v = SpecimenBlockEntity.read(packed);
        check(h, BitSet.valueOf(v.cuts()).equals(mask) && v.condition() == 100,
            "Amber brush preview must survive packing");
        for (int a : new int[] {4, 11}) {
          boolean lit = a == first || x != first;
          for (int z = 2; z <= 13; z++) {
            int thread = cell(a, 13, z);
            check(h, (amber.color(v, thread) == 0xfffad6) == lit
                && (!lit || v.visibleFrom(thread, up)), "Only prepared resin shows a thread");
          }
          for (int z = 7; z <= 8; z++) {
            int bend = cell(a == 4 ? 5 : 10, 13, z);
            check(h, (amber.color(v, bend) == 0xfffad6) == lit && v.visibleFrom(bend, up),
                "Each thread bends toward the landing patch");
          }
        }
        for (int a = 6; a <= 9; a++)
          for (int z = 6; z <= 9; z++) {
            int landing = cell(a, 13, z);
            check(h, v.visibleFrom(landing, up) && (amber.color(v, landing) == 0xffed81) == (x != first),
                "All sixteen landing cells light together on the second stroke");
          }
        check(h, v.work(cell(x, 13, 8), up, Tool.BRUSH) == v, "Threads are not a third brush target");
        if (x == first)
          check(h, amber.release(v) == v && amber.color(v, center) == dim
              && amber.hint(v).contains(x == 4 ? "east" : "west"), "Point to the remaining band");
      }
      check(h, amber.ready(v) && amber.color(v, center) != dim && amber.hint(v).contains("Sapwing"),
          "Both threads reveal the landing patch");
      if (v.shells().isEmpty()) verifySapwingPull(h, sample, first);
      finishCuts(h, new Route(v, route.strokes() + 2, route.brushes() + 2), packed);
    }
  }

  private static void finish(GameTestHelper h, Route route, ItemStack sample) {
    var raw = route.volume();
    if (raw.deposit() == Deposit.AMBER) {
      verifyAmber(h, route, sample);
      return;
    }
    if (raw.deposit() == Deposit.MYCELIAL) verifyMycelial(h, route, sample);
    if (raw.deposit() == Deposit.FAULTED) verifyFaults(h, raw, sample);
    if (raw.deposit() == Deposit.DRIPSTONE) verifyDripstone(h, raw);
    if (raw.deposit() == Deposit.CINDER) {
      verifyCinder(h, route, sample);
      return;
    }
    if (raw.deposit() == Deposit.RIVERBED) {
      verifyRiver(h, route, sample);
      return;
    }
    finishCuts(h, route, sample);
  }

  private static void finishCuts(GameTestHelper h, Route route, ItemStack sample) {
    var raw = route.volume();
    var v = raw.braided() ? raw.work(FRONT, NORTH, Tool.BRUSH).loosen() : raw;
    int braid = raw.braided() ? 1 : 0;
    int strokes = route.strokes() + braid, brushes = route.brushes() + braid, cursor = FRONT;
    while (!v.complete() && strokes < 400) {
      var challenge = v.deposit().challenge;
      if (challenge != null && challenge.ready(v)) {
        var packed = sample.copy();
        SpecimenBlockEntity.write(packed, v);
        var before = SpecimenBlockEntity.read(packed);
        v = challenge.release(before);
        check(h, challenge.ready(before) && v.cleared() > before.cleared() + 400
            && challenge.release(v) == v, "Prepared, reloadable, one-shot animal action");
        for (int i = 0; i < CELLS; i++)
          if (before.material(i) != Material.ROCK)
            check(h, v.material(i) == before.material(i), "Protect dust, old cuts and relic");
        continue;
      }
      int hit = OUTSIDE;
      var tool = Tool.NONE;
      Direction face = NORTH;
      search: for (int n = 0; n < CELLS; n++) {
        int i = (cursor + n) % CELLS;
        if (v.material(i).relic() || v.material(i) == Material.AIR) continue;
        for (var d : Direction.values()) {
          if (d == Direction.DOWN || !v.visibleFrom(i, d)) continue;
          for (var candidate : new Tool[] {Tool.HAMMER, Tool.DRILL, Tool.BRUSH}) {
            var shot = v.preview(i, d, candidate);
            if (!shot.changes() || shot.damage() != 0) continue;
            hit = i;
            face = d;
            tool = candidate;
            break search;
          }
        }
      }
      check(h, hit != OUTSIDE, "A remaining cut requires the underside");
      cursor = (hit + 1459) % CELLS; // Vary the starting column between strokes.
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

  private static void verifyLayers(GameTestHelper h) {
    for (int seed = 0; seed < 3; seed++) {
      verifyAftershock(h, seed);
      verifyLichen(h, seed);
      verifyRosin(h, seed);
      verifyTruffle(h, seed);
      verifySaltmarsh(h, seed);
      verifySundew(h, seed);
      verifyPairedSheet(h, seed, LayeredGeode.CALDERA, 10);
      verifyPairedSheet(h, seed, LayeredGeode.METEORITE, 7);
    }
    var recipes = new java.util.HashSet<String>();
    for (var geode : LayeredGeode.values()) {
      var source = geode.template();
      var placed = GeodeShell.placed(source, net.minecraft.util.RandomSource.create(42L));
      var volume = SpecimenBlockEntity.read(placed);
      check(h, recipes.add(geode.recipe) && volume.layerActive()
          && geode.recipe.equals(String.join("/", volume.shells().stream().map(Enum::name).toList())
              + "/" + volume.deposit().name()), "Check layers and base of " + geode);
      SpecimenBlockEntity.write(placed, volume);
      check(h, source.get(DataComponents.ITEM_MODEL).equals(placed.get(DataComponents.ITEM_MODEL))
          && ItemStack.matches(source, geode.template()), "Retain packed model and fresh template " + geode);
      check(h, switch (volume.deposit()) {
        case AMBER, BROOD, STARFALL, WOODED -> false;
        default -> true;
      }, "Named sequences must support unaided excavation " + geode);
      var exposed = removeLayers(h, placed, volume);
      check(h, source.get(DataComponents.ITEM_MODEL).equals(placed.get(DataComponents.ITEM_MODEL))
          && source.getHoverName().equals(placed.getHoverName()), "Keep the name and icon after opening " + geode);
      finish(h, exposed, placed);
      // The Creative template above rolls one pose. Cover the other two with fixed seeds.
      for (int seed = 0; seed < 3; seed++) {
        var sample = RegionalStudies.layered(seed, geode.recipe);
        var other = SpecimenBlockEntity.read(sample);
        if (other.pose() != volume.pose()) finish(h, removeLayers(h, sample, other), sample);
      }
    }
    var template = GeodeShell.unopenedLayered();
    var stack = GeodeShell.placed(template, net.minecraft.util.RandomSource.create(712L));
    check(h, ItemStack.matches(stack, GeodeShell.placed(template, net.minecraft.util.RandomSource.create(712L)))
        && !ItemStack.matches(stack, template) && !SpecimenBlockEntity.read(stack).shells().isEmpty(),
        "Fresh templates roll reproducibly and leave the template intact");
    check(h, RegionalStudies.layered(42, "LAYERED/SALT").isEmpty()
        && RegionalStudies.layered(42, "BOG/BOG/BOG/BOG/BASALT").isEmpty()
        && RegionalStudies.layered(42, "BOG/UNKNOWN").isEmpty(),
        "Reject recursive, oversized and unknown layer recipes");

    for (var shell : GeodeShell.values()) {
      if (shell == GeodeShell.LAYERED) continue;
      int seed = shell.ordinal();
      var base = Deposit.values()[seed % Deposit.values().length];
      var sample = RegionalStudies.layered(seed, base, shell, GeodeShell.WHISPERING, GeodeShell.SALT);
      var original = SpecimenBlockEntity.read(RegionalStudies.sample(seed, base));
      var v = SpecimenBlockEntity.read(sample);
      check(h, v.remaining() > original.remaining() + 700 && v.activeShell() == shell
          && v.work(FRONT, NORTH, Tool.DRILL) == v && !v.pullReady(),
          "Three real caps must guard the original geode " + shell);
      var route = removeLayers(h, sample, v);
      v = route.volume();
      check(h, !v.layerActive() && original.remaining() == v.remaining() && v.pose() == original.pose()
          && v.deposit() == original.deposit(), "Reveal the intact regional puzzle");
      for (int i = 0; i < CELLS; i++)
        check(h, original.material(i) == v.material(i), "Protect every witness, root, grain and relic");
      if (base == Deposit.BROOD || base == Deposit.WOODED || base == Deposit.BASALT)
        finish(h, route, sample);
    }
    verifyLayerHit(h);
  }

  private static int sheetTarget(SpecimenVolume v, int x, int z) {
    for (int y = v.height() - 1; y >= 0; y--) {
      int i = gridCell(x, y, z);
      if (v.material(i) != Material.AIR) return i;
    }
    throw new AssertionError("Missing sheet column " + x + "," + z);
  }

  private static void sightSpore(GameTestHelper h, SpecimenVolume v, SpecimenShape shape,
      int i, Direction face) {
    check(h, v.visibleFrom(i, face) && RegionalChallenge.BOG.color(v, i) == 0xf3f7e2
        && v.work(i, face, Tool.DRILL) == v && v.work(i, face, Tool.BRUSH) == v,
        "White spores guide the player without releasing the bog");
    if (face == Direction.UP) return;
    if (face != NORTH) {
      int dx = face == Direction.SOUTH ? (x(i) < 8 ? 1 : -1) : 0;
      int dz = face == Direction.SOUTH ? 0 : 1;
      for (int delta : new int[] {-2, -1, 1, 2}) {
        int wing = cell(x(i) + dx * Math.abs(delta), y(i) + delta, z(i) + dz * Math.abs(delta));
        check(h, v.visibleFrom(wing, face) && RegionalChallenge.BOG.color(v, wing) == 0xeac2ae,
            "Both rear arrows lead around the sides toward the drain");
      }
    }
    for (double eye : new double[] {.62, 1.62}) {
      var from = new Vec3(.5 + 2 * face.getStepX(), eye, .5 + 2 * face.getStepZ());
      var aim = new Vec3((x(i) + .5 + .5 * face.getStepX()) / SIZE,
          (y(i) + .5) / v.height(), (z(i) + .5 + .5 * face.getStepZ()) / SIZE);
      var pick = shape.clip(from, aim.add(aim.subtract(from).scale(.05)), BlockPos.ZERO);
      check(h, pick != null && pick.getDirection() == face && SpecimenShape.target(v, pick) == i,
          "See the spore at " + i + " from " + face + " at eye height " + eye);
    }
  }

  private static void verifySundew(GameTestHelper h, int seed) {
    var up = Direction.UP;
    var drill = Tool.DRILL;
    var bare = SpecimenBlockEntity.read(RegionalStudies.sample(seed, Deposit.BOG));
    var sample = RegionalStudies.layered(seed, LayeredGeode.SUNDEW.recipe);
    var sheet = SpecimenBlockEntity.read(sample);
    // Amber halves, Coral fans and reed strips on the original Bog skyline.
    var masks = new BitSet[8];
    for (int n = 0; n < masks.length; n++) masks[n] = new BitSet();
    var halves = new BitSet[] {new BitSet(), new BitSet()};
    var forks = new BitSet();
    for (int i = 0; i < CELLS; i++) {
      if (!bare.exposed(i, up)) continue;
      int x = x(i), y = y(i), z = z(i), u = x % 8;
      masks[x / 8].set(gridCell(x, y + 3, z));
      masks[2 + z / 8].set(gridCell(x, y + 2, z));
      int reed = gridCell(x, y + 1, z);
      masks[4 + x / 4].set(reed);
      halves[x / 8].set(reed);
      if (z == 7 && (u == 2 || u == 5) || z == 8 && u >= 2 && u <= 5
          || z == 9 && (u == 3 || u == 4)) forks.set(reed);
    }
    int outlet = cell(8, 2, 0);
    var covered = new BitSet();
    for (int n = 0; n < 4; n++) {
      int hit = sheetTarget(sheet, n % 2 == 0 ? 3 : 11, n < 2 ? 7 : n == 2 ? 1 : 14);
      check(h, sheet.layerColor(forks.nextSetBit(0)) != 0x57dcff && !sheet.layerHint().contains("fork")
          && sheet.preview(hit, up, Tool.BRUSH).cells().equals(masks[n]),
          "Finish both resin bands and both coral fans before lighting the forks");
      sheet = sheet.work(hit, up, Tool.BRUSH);
      covered.or(masks[n]);
      check(h, BitSet.valueOf(sheet.cuts()).equals(covered), "Brush one intact cap half");
    }
    var other = SpecimenBlockEntity.read(RegionalStudies.layered(seed, "CORAL/AMBER/REEDED/BOG"))
        .withCuts(covered, 0, true);
    check(h, forks.cardinality() == 16 && sheet.activeShell() == GeodeShell.REEDED
        && other.activeShell() == GeodeShell.REEDED && sheet.layerHint().contains("fork")
        && !other.layerHint().contains("fork"), "Only Sundew offers paired reeds");
    var packed = sample.copy();
    for (int i = 0; i < sheet.limit(); i++) {
      if (sheet.material(i) == Material.AIR || sheet.layerColor(i) < 0) continue;
      check(h, sheet.layerColor(i) == (forks.get(i) ? 0x57dcff : other.layerColor(i)),
          "Keep the ordinary stalks and mark exactly two Y forks");
      int side = x(i) / 8;
      if (!forks.get(i)) {
        check(h, sheet.preview(i, up, drill).cells().equals(other.preview(i, up, drill).cells()),
            "Keep each ordinary drill target and miss");
        continue;
      }
      check(h, sheet.visibleFrom(i, up) && sheet.preview(i, up, drill).cells().equals(halves[side])
          && sheet.work(i, up, Tool.BRUSH) == sheet && sheet.work(i, up, Tool.HAMMER) == sheet
          && other.layerColor(i) != 0x57dcff && other.work(i, up, drill) == other,
          "Every cyan point drills only its half, in Sundew alone");
      var gap = (BitSet) covered.clone();
      gap.set(i);
      SpecimenBlockEntity.write(packed, sheet.withCuts(gap, 0, true));
      var chipped = SpecimenBlockEntity.read(packed);
      int near = sheetTarget(sheet, 8 * side + (x(i) % 8 == 3 ? 4 : 3), 8);
      int far = sheetTarget(sheet, 8 * (1 - side) + 3, 8);
      check(h, chipped.layerColor(near) == other.layerColor(near) && chipped.work(near, up, drill) == chipped
          && chipped.layerColor(far) == 0x57dcff && chipped.preview(far, up, drill).cells().equals(halves[1 - side]),
          "Losing any fork cell cancels just that pair after packing");
    }
    var gap = (BitSet) covered.clone();
    gap.set(sheetTarget(sheet, 1, 6));
    var chipped = sheet.withCuts(gap, 0, true);
    var west = (BitSet) halves[0].clone();
    west.andNot(gap);
    check(h, chipped.preview(sheetTarget(sheet, 3, 8), up, drill).cells().equals(west),
        "A chip outside the fork leaves the rest of the pair available");
    var drain = BitSet.valueOf(bare.work(outlet, NORTH, drill).cuts());
    for (int first = 0; first < 2; first++)
      for (int singles = 0; singles < 4; singles++) {
        var v = sheet;
        var expected = (BitSet) covered.clone();
        int strokes = 4;
        for (int n = 0; n < 2; n++) {
          int side = first ^ n;
          boolean split = (singles & (1 << side)) != 0;
          for (int k = 0; k <= (split ? 1 : 0); k++) {
            int strip = side * 2 + (first ^ k);
            int fork = sheetTarget(v, side * 8 + (strip % 2 == 0 ? 3 : 4), 8);
            int hit = split ? sheetTarget(v, strip * 4 + 1, 5) : fork;
            var mask = split ? masks[4 + strip] : halves[side];
            check(h, (v.layerColor(fork) == 0x57dcff) == (k == 0)
                && (k == 0 || v.work(fork, up, drill) == v)
                && v.layerHint().contains("fork") == (n == 0 || k == 0)
                && v.work(outlet, NORTH, drill) == v && v.preview(hit, up, drill).cells().equals(mask),
                "Offer only intact pairs and keep single gold stalks usable");
            SpecimenBlockEntity.write(packed, v.work(hit, up, drill));
            v = SpecimenBlockEntity.read(packed);
            expected.or(mask);
            strokes++;
            check(h, BitSet.valueOf(v.cuts()).equals(expected) && v.condition() == 100,
                "Packing must preserve exactly the previewed reed cuts");
          }
        }
        int roof = sheetTarget(v, 3, 8);
        check(h, strokes == 6 + Integer.bitCount(singles) && !v.layerActive() && v.remaining() == bare.remaining()
            && v.work(roof, up, drill) == v && v.visibleFrom(outlet, NORTH)
            && v.preview(outlet, NORTH, drill).cells().equals(drain),
            "Six to eight strokes must expose the untouched Bog");
        SpecimenBlockEntity.write(packed, v.work(outlet, NORTH, drill));
        var drained = SpecimenBlockEntity.read(packed);
        expected.or(drain);
        check(h, BitSet.valueOf(drained.cuts()).equals(expected) && drained.cleared() == 812
            && drained.condition() == 100 && ArtifactModifiers.read(packed).equals(ArtifactModifiers.read(sample)),
            "Drill the original outlet separately and keep the find");
        // Finish one route of each length.
        if (first == 0 && singles != 2) finishCuts(h, new Route(drained, strokes + 1, 4), packed);
      }
  }

  private static void verifySaltmarsh(GameTestHelper h, int seed) {
    var up = Direction.UP;
    var drill = Tool.DRILL;
    var bare = SpecimenBlockEntity.read(RegionalStudies.sample(seed, Deposit.BOG));
    var sample = RegionalStudies.layered(seed, LayeredGeode.SALTMARSH.recipe);
    var raw = SpecimenBlockEntity.read(sample);
    var salt = new BitSet();
    var strips = new BitSet[] {new BitSet(), new BitSet(), new BitSet(), new BitSet()};
    // Build masks from the bare skyline, independent of the layer solver.
    for (int i = 0; i < CELLS; i++) {
      if (!bare.exposed(i, up)) continue;
      salt.set(gridCell(x(i), y(i) + 2, z(i)));
      strips[x(i) / 4].set(gridCell(x(i), y(i) + 1, z(i)));
    }
    int top = sheetTarget(raw, 8, 8);
    var reeds = raw.work(top, up, Tool.BRUSH);
    check(h, salt.cardinality() == 252 && raw.preview(top, up, Tool.BRUSH).cells().equals(salt)
        && BitSet.valueOf(reeds.cuts()).equals(salt) && reeds.activeShell() == GeodeShell.REEDED,
        "One salt sweep must expose four intact reed strips");

    int outlet = cell(8, 2, 0);
    var drain = new BitSet();
    for (int x = 6; x <= 9; x++)
      for (int y = 1; y <= 14; y++) drain.set(cell(x, y, 0));
    for (int last = 0; last < 4; last++) {
      var packed = sample.copy();
      var v = reeds;
      var expected = (BitSet) salt.clone();
      for (int n = 1; n <= 3; n++) {
        int strip = (last + n) % 4;
        int hit = sheetTarget(v, 4 * strip + 1, 5);
        check(h, v.preview(hit, up, drill).cells().equals(strips[strip]), "Preview one reed strip");
        v = v.work(hit, up, drill);
        expected.or(strips[strip]);
        check(h, BitSet.valueOf(v.cuts()).equals(expected), "Drill only the selected strip");
      }
      SpecimenBlockEntity.write(packed, v);
      v = SpecimenBlockEntity.read(packed);
      check(h, v.activeShell() == GeodeShell.REEDED && BitSet.valueOf(v.cuts()).equals(expected)
          && v.pose() == raw.pose() && v.shells().equals(raw.shells()) && v.deposit() == Deposit.BOG
          && v.work(outlet, NORTH, drill) == v, "The last strip still locks the drain after packing");
      check(h, v.layerHint().contains("leaves") && !reeds.layerHint().contains("leaves"),
          "Only the last strip points toward the drain");
      for (int i = strips[last].nextSetBit(0); i >= 0; i = strips[last].nextSetBit(i + 1)) {
        boolean center = x(i) % 4 == 1 || x(i) % 4 == 2;
        boolean leaf = z(i) % 4 == (center ? 0 : 1);
        check(h, v.layerColor(i) == (leaf ? GeodeLayers.REED_LEAF : reeds.layerColor(i)),
            "Point above the stalks without repainting a gold drill target");
      }
      expected.or(strips[last]);
      // Each of four clusters in this strip offers four legal last hits.
      for (int x = last * 4 + 1; x <= last * 4 + 2; x++)
        for (int z : new int[] {1, 2, 5, 6, 9, 10, 13, 14}) {
          int hit = sheetTarget(v, x, z);
          var open = v.work(hit, up, drill);
          int roof = sheetTarget(bare, x, z);
          check(h, v.visibleFrom(hit, up) && v.preview(hit, up, drill).cells().equals(strips[last])
              && BitSet.valueOf(open.cuts()).equals(expected) && !open.layerActive()
              && open.remaining() == bare.remaining() && open.condition() == 100
              && open.visibleFrom(roof, up) && open.material(roof) == Material.ROCK
              && !open.preview(roof, up, drill).changes() && open.work(roof, up, drill) == open,
              "Drilling again below stalk " + hit + " must leave the Bog sealed");
        }
      var open = v.work(sheetTarget(v, last * 4 + 1, 1), up, drill);
      SpecimenBlockEntity.write(packed, open);
      open = SpecimenBlockEntity.read(packed);
      check(h, BitSet.valueOf(open.cuts()).equals(expected) && open.visibleFrom(outlet, NORTH)
          && open.pose() == raw.pose() && open.shells().equals(raw.shells()) && open.condition() == 100
          && open.preview(outlet, NORTH, drill).cells().equals(drain),
          "The exposed outlet needs its own drill stroke after packing");
      var drained = open.work(outlet, NORTH, drill);
      expected.or(drain);
      SpecimenBlockEntity.write(packed, drained);
      drained = SpecimenBlockEntity.read(packed);
      check(h, BitSet.valueOf(drained.cuts()).equals(expected) && drained.cleared() == 560
          && drained.condition() == 100 && ArtifactProfile.read(packed).equals(ArtifactProfile.read(sample))
          && ArtifactModifiers.read(packed).equals(ArtifactModifiers.read(sample)),
          "Preserve the find and cut exactly the 56 outlet cells");
      var bog = RegionalChallenge.BOG;
      var plain = bare.work(outlet, NORTH, drill);
      check(h, bog.hint(open).contains("leaves") && bog.hint(drained).equals(bog.hint(plain)),
          "Retire the leaf hint on drainage");
      int marks = 0;
      for (int i = 0; i < CELLS; i++) {
        if (bog.color(open, i) != bog.color(bare, i)) marks++;
        check(h, open.material(i) == bare.material(i) && bog.color(drained, i) == bog.color(plain, i)
            && (bog.color(open, i) == 0x5ff2db) == (bog.color(bare, i) == 0x5ff2db),
            "Preserve the Bog and its outlet, then retire the entire trail");
      }
      check(h, marks == 146 && bog.color(open, cell(8, 4, 0)) == 0xabc338
          && bog.color(open, cell(4, 12, 15)) == GeodeLayers.REED_LEAF
          && bog.color(open, cell(0, 12, 4)) == GeodeLayers.REED_LEAF
          && bog.color(open, cell(15, 12, 4)) == GeodeLayers.REED_LEAF
          && bog.color(open, sheetTarget(open, 1, 7)) == GeodeLayers.REED_LEAF
          && bog.color(open, sheetTarget(open, 14, 7)) == GeodeLayers.REED_LEAF,
          "Point around both sides and over the roof toward the turquoise outlet");
      if (last == 0) finishCuts(h, new Route(drained, 6, 1), packed);
    }
  }

  private static void verifyTruffle(GameTestHelper h, int seed) {
    var bog = RegionalChallenge.BOG;
    var bare = SpecimenBlockEntity.read(RegionalStudies.sample(seed, Deposit.BOG));
    var sample = RegionalStudies.layered(seed, LayeredGeode.TRUFFLE.recipe);
    var original = sample.copy();
    var v = SpecimenBlockEntity.read(sample);
    int outlet = cell(8, 2, 0);
    // Rotate the last quadrant and reverse the upright route.
    for (int n = 0; n < 4; n++) {
      int q = seed == 1 ? 3 - n : (n + seed) % 4;
      int hit = sheetTarget(v, 2 + 8 * (q % 2), 2 + 8 * (q / 2));
      check(h, v.activeShell() == GeodeShell.MYCELIAL && bog.hint(v).equals(bog.hint(bare))
          && bog.color(v, cell(8, 13, 0)) == bog.color(bare, cell(8, 13, 0))
          && v.work(outlet, NORTH, Tool.DRILL) == v, "No spore trail or drainage under a cap");
      var preview = v.preview(hit, Direction.UP, Tool.BRUSH);
      var before = BitSet.valueOf(v.cuts());
      SpecimenBlockEntity.write(sample, v.work(hit, Direction.UP, Tool.BRUSH));
      v = SpecimenBlockEntity.read(sample);
      before.xor(BitSet.valueOf(v.cuts()));
      check(h, before.cardinality() == 63 && before.equals(preview.cells()) && v.condition() == 100,
          "Packing preserves each Truffle sweep");
    }
    check(h, !v.layerActive() && v.remaining() == bare.remaining() && bog.hint(v).contains("spores")
        && ArtifactModifiers.read(sample).equals(ArtifactModifiers.read(original)),
        "Four brushes must reveal the trail and preserve the sealed find");

    var shape = new SpecimenShape(v);
    for (int x : new int[] {2, 13}) sightSpore(h, v, shape, cell(x, 11, 15), Direction.SOUTH);
    for (int z : new int[] {3, 10}) {
      sightSpore(h, v, shape, cell(0, 11, z), Direction.WEST);
      sightSpore(h, v, shape, cell(15, 11, z), Direction.EAST);
    }
    for (int x : new int[] {7, 8}) {
      sightSpore(h, v, shape, sheetTarget(v, x, 15), Direction.UP);
      for (int z : new int[] {11, 6, 1}) {
        sightSpore(h, v, shape, sheetTarget(v, x, z), Direction.UP);
        for (int d = 1; d <= 2; d++) {
          int wing = sheetTarget(v, x == 7 ? x - d : x + d, z + d);
          check(h, bog.color(v, wing) == 0xeac2ae, "Roof spores point toward the outlet wall");
        }
      }
      for (int y = 13; y >= 4; y -= 3) sightSpore(h, v, shape, cell(x, y, 0), NORTH);
      check(h, bog.color(v, sheetTarget(v, x, 0)) == 0xeac2ae, "Cross the beveled outlet lip");
    }

    int marks = 0;
    for (int i = 0; i < CELLS; i++) {
      int color = bog.color(v, i);
      boolean turquoise = z(i) == 0 && x(i) >= 6 && x(i) <= 9 && y(i) >= 1 && y(i) <= 3;
      check(h, v.material(i) == bare.material(i) && (color == 0x5ff2db) == turquoise,
          "Preserve the intact base and all twelve turquoise cells");
      if (color != bog.color(bare, i)) marks++;
    }
    check(h, marks == 66, "Mark only the roof, the two routes around the sides and the drop");

    var expected = new BitSet();
    for (int x = 6; x <= 9; x++)
      for (int y = 1; y <= 14; y++) expected.set(cell(x, y, 0));
    for (var stack : new ItemStack[] {RegionalStudies.layered(seed, LayeredGeode.SUNDEW.recipe),
        RegionalStudies.layered(seed, "SALT/MYCELIAL/BOG")}) {
      var control = removeLayers(h, stack, SpecimenBlockEntity.read(stack)).volume();
      check(h, bog.hint(control).equals(bog.hint(bare))
          && control.preview(outlet, NORTH, Tool.DRILL).cells().equals(expected),
          "The other Bog stacks retain the original drain");
      for (int i = 0; i < CELLS; i++)
        check(h, bog.color(control, i) == bog.color(bare, i), "Keep spores exclusive to Truffle");
    }
    check(h, v.visibleFrom(outlet, NORTH) && bog.color(v, outlet) == 0x5ff2db
        && v.work(outlet, NORTH, Tool.BRUSH) == v && v.work(outlet, NORTH, Tool.HAMMER) == v
        && v.preview(outlet, NORTH, Tool.DRILL).cells().equals(expected),
        "Only the low turquoise outlet accepts a drill");
    var plain = bare.work(outlet, NORTH, Tool.DRILL);
    SpecimenBlockEntity.write(sample, v.work(outlet, NORTH, Tool.DRILL));
    var drained = SpecimenBlockEntity.read(sample);
    var cuts = BitSet.valueOf(drained.cuts());
    cuts.xor(BitSet.valueOf(v.cuts()));
    check(h, cuts.equals(expected) && cuts.equals(BitSet.valueOf(plain.cuts()))
        && drained.condition() == 100 && bog.hint(drained).equals(bog.hint(plain)),
        "Drain exactly the ordinary Bog column and retire the hint");
    for (int i = 0; i < CELLS; i++)
      check(h, bog.color(drained, i) == bog.color(plain, i), "Retire the whole spore trail");
    finishCuts(h, new Route(drained, 5, 4), sample);
  }

  private static void verifyRosin(GameTestHelper h, int seed) {
    var grain = RegionalChallenge.PETRIFIED;
    var sample = RegionalStudies.layered(seed, LayeredGeode.ROSIN.recipe);
    var covered = SpecimenBlockEntity.read(sample);
    var opening = removeLayers(h, sample, covered);
    var v = opening.volume();
    var bare = SpecimenBlockEntity.read(RegionalStudies.sample(seed, Deposit.PETRIFIED));
    var frost = RegionalStudies.layered(seed, LayeredGeode.PERMAFROST.recipe);
    var sibling = removeLayers(h, frost, SpecimenBlockEntity.read(frost)).volume();
    check(h, opening.strokes() == 6 && opening.brushes() == 6
        && grain.hint(v).contains("three rows") && grain.hint(sibling).equals(grain.hint(bare)),
        "Only Rosin should explain the turn after six brushes");

    for (var face : new Direction[] {Direction.WEST, Direction.EAST, NORTH, Direction.SOUTH}) {
      boolean alongX = face.getAxis() == Direction.Axis.X;
      int end = face == Direction.WEST || face == NORTH ? 0 : 15;
      for (int y = 9; y <= 15; y++) {
        int hit = alongX ? cell(end, y, 5) : cell(5, y, end);
        boolean marked = y < 15 && alongX == (y >= 12);
        for (int b = 0; b < SIZE; b++) {
          int at = alongX ? cell(end, y, b) : cell(b, y, end);
          check(h, (grain.color(v, at) == 0xffefc0) == (marked && b >= 4 && b <= 7)
              && grain.color(covered, at) == grain.color(bare, at)
              && grain.color(sibling, at) == grain.color(bare, at),
              "End marks must follow Rosin's two bands only");
        }
        if (y != 10 && y != 13) continue;
        var expected = new BitSet();
        if (marked) {
          for (int row = y - 1; row <= y + 1; row++)
            for (int b = 4; b <= 7; b++)
              for (int depth = 0; depth < SIZE; depth++) {
                int a = end == 0 ? depth : 15 - depth;
                int at = alongX ? cell(a, row, b) : cell(b, row, a);
                if (bare.material(at) != Material.ROCK) break;
                expected.set(at);
              }
        } else {
          expected = v.ordinary(hit, face, Tool.DRILL).cells();
        }
        var mask = v.preview(hit, face, Tool.DRILL).cells();
        var next = v.work(hit, face, Tool.DRILL);
        var delta = BitSet.valueOf(next.cuts());
        delta.xor(BitSet.valueOf(v.cuts()));
        check(h, v.visibleFrom(hit, face) && mask.equals(delta) && next.condition() == 100
            && mask.equals(bare.preview(hit, face, Tool.DRILL).cells())
            && mask.equals(sibling.preview(hit, face, Tool.DRILL).cells())
            && mask.equals(expected),
            "A marked end gives the bare bundle and a cross-grain hit stays ordinary");
      }
    }
    var high = v.work(cell(0, 13, 5), Direction.WEST, Tool.DRILL);
    var low = high.work(cell(5, 10, 0), NORTH, Tool.DRILL);
    finishCuts(h, new Route(low, 8, 6), sample);
  }

  private static void verifyLichen(GameTestHelper h, int seed) {
    var up = Direction.UP;
    var brush = Tool.BRUSH;
    var sample = RegionalStudies.layered(seed, LayeredGeode.LICHEN.recipe);
    var sheet = SpecimenBlockEntity.read(sample);
    var control = SpecimenBlockEntity.read(RegionalStudies.layered(seed, "MYCELIAL/MOSSY/SALT"));
    for (int x : new int[] {2, 10})
      for (int z : new int[] {2, 10}) {
        int covered = sheetTarget(sheet, 3, 7);
        check(h, sheet.activeShell() == GeodeShell.MYCELIAL && sheet.layerColor(covered) != 0x57dcff
            && sheet.work(covered, up, brush) == sheet, "Keep knots dormant until all four spores lift");
        sheet = sheet.work(sheetTarget(sheet, x, z), up, brush);
        control = control.work(sheetTarget(control, x, z), up, brush);
      }
    var morel = RegionalStudies.layered(seed, LayeredGeode.MOREL.recipe);
    check(h, sheet.activeShell() == GeodeShell.MOSSY && control.activeShell() == GeodeShell.MOSSY
        && removeLayers(h, morel, SpecimenBlockEntity.read(morel)).strokes() == 4,
        "Preserve Morel's four spore caps");
    var plain = SpecimenBlockEntity.read(RegionalStudies.layered(seed, "MOSSY/SHALE"));
    for (var v : new SpecimenVolume[] {control, plain}) {
      int hit = sheetTarget(v, 3, 7);
      check(h, v.layerColor(hit) != 0x57dcff && v.work(hit, up, brush) == v,
          "Only the exact Lichen stack should have knots");
    }

    var strips = new BitSet[] {new BitSet(), new BitSet(), new BitSet(), new BitSet()};
    for (int i = 0; i < sheet.limit(); i++) {
      if (sheet.material(i) == Material.AIR || sheet.layerColor(i) < 0) continue;
      strips[x(i) / 4].set(i);
      boolean knot = (x(i) % 8 == 3 || x(i) % 8 == 4) && (z(i) == 7 || z(i) == 8);
      check(h, (sheet.layerColor(i) == 0x57dcff) == knot, "Mark exactly two 2x2 knots");
    }
    // A packed chip elsewhere in the strip must not sever the junction.
    for (int z : new int[] {6, 7}) {
      var gap = BitSet.valueOf(sheet.cuts());
      gap.set(sheetTarget(sheet, 3, z));
      var chipped = sheet.withCuts(gap, 0, true);
      int target = sheetTarget(chipped, 4, 8);
      var mask = (BitSet) strips[1].clone();
      if (z == 6) mask.or(strips[0]);
      mask.andNot(gap);
      check(h, (chipped.layerColor(target) == 0x57dcff) == (z == 6)
          && chipped.preview(target, up, brush).cells().equals(mask)
          && chipped.layerHint().contains("blue knot"),
          "Only damage inside the west knot breaks it and the east knot stays available");
    }
    var bare = SpecimenBlockEntity.read(RegionalStudies.sample(seed, Deposit.SHALE));
    int seam = sheetTarget(bare, 2, 8);
    var shale = bare.preview(seam, up, Tool.HAMMER).cells();
    for (int first : new int[] {0, 8}) {
      var pair = (BitSet) strips[first / 4].clone();
      pair.or(strips[first / 4 + 1]);
      for (int x = first + 3; x <= first + 4; x++)
        for (int z = 7; z <= 8; z++) {
          int hit = sheetTarget(sheet, x, z);
          var from = new Vec3((x + .5) / SIZE, 2, (z + .5) / SIZE);
          var pick = new SpecimenShape(sheet).clip(from, from.add(0, -3, 0), BlockPos.ZERO);
          check(h, pick != null && SpecimenShape.target(sheet, pick) == hit
              && sheet.work(hit, up, Tool.DRILL) == sheet && sheet.work(hit, up, Tool.HAMMER) == sheet
              && sheet.preview(hit, up, brush).cells().equals(pair), "Brush only the indicated half");
        }
      for (int singles = 0; singles <= 2; singles++) {
        var packed = sample.copy();
        var v = sheet;
        int strokes = 4;
        for (int n = 0; n < 2; n++) {
          int side = n == 0 ? first : 8 - first;
          int x = side + (first == 0 ? 4 : 3);
          if (n < singles) {
            int root = side + (first == 0 ? 1 : 6);
            int hit = sheetTarget(v, root, 8);
            var next = v.work(hit, up, brush);
            SpecimenBlockEntity.write(packed, next);
            var split = SpecimenBlockEntity.read(packed);
            var changed = BitSet.valueOf(split.cuts());
            changed.xor(BitSet.valueOf(v.cuts()));
            int miss = sheetTarget(split, x, 7), green = sheetTarget(split, x, 8);
            check(h, changed.equals(strips[root / 4]) && changed.equals(v.preview(hit, up, brush).cells())
                && split.layerHint().contains("blue knot") == (n == 0)
                && split.layerColor(miss) != 0x57dcff && split.work(miss, up, brush) == split
                && split.layerColor(green) == GeodeShell.MOSSY.bandColor(x % 4 == 0 ? 2 : 3)
                && split.preview(green, up, brush).cells().equals(strips[x / 4])
                && (n != 0 || split.layerColor(sheetTarget(split, 8 - side + 3, 7)) == 0x57dcff),
                "Packing a single retires only its knot and restores the green root");
            v = split;
            strokes++;
          }
          int hit = sheetTarget(v, x, n < singles ? 8 : 7);
          var expected = (BitSet) strips[x / 4].clone();
          if (n >= singles) expected.or(strips[(x / 4) ^ 1]);
          var next = v.work(hit, up, brush);
          SpecimenBlockEntity.write(packed, next);
          var restored = SpecimenBlockEntity.read(packed);
          var changed = BitSet.valueOf(restored.cuts());
          changed.xor(BitSet.valueOf(v.cuts()));
          check(h, changed.equals(expected) && changed.equals(v.preview(hit, up, brush).cells())
              && restored.condition() == 100, "Preserve the exact root cuts across packing");
          v = restored;
          strokes++;
        }
        var opened = v.work(seam, up, Tool.HAMMER);
        var changed = BitSet.valueOf(opened.cuts());
        changed.xor(BitSet.valueOf(v.cuts()));
        check(h, strokes == 6 + singles && !v.layerActive() && v.remaining() == bare.remaining()
            && shale.cardinality() > 100 && v.preview(seam, up, Tool.HAMMER).cells().equals(shale)
            && changed.equals(shale) && opened.condition() == 100,
            "Six, seven or eight brushes must expose the full first Shale sheet");
        SpecimenBlockEntity.write(packed, opened);
        finish(h, new Route(opened, strokes + 1, strokes), packed);
      }
    }
  }

  private static void verifyAftershock(GameTestHelper h, int seed) {
    var sample = RegionalStudies.layered(seed, LayeredGeode.AFTERSHOCK.recipe);
    var start = SpecimenBlockEntity.read(sample);
    var sheet = start.work(sheetTarget(start, 7, 3), Direction.UP, Tool.HAMMER);
    check(h, sheet.activeShell() == GeodeShell.SPIRED && sheet.layerHint().contains("two strips"),
        "Expose the Spired crossing with one lightning strike");
    var expected = new BitSet();
    for (int i = 0; i < sheet.limit(); i++)
      if (sheet.material(i) != Material.AIR && sheet.layerColor(i) >= 0 && x(i) >= 4 && x(i) < 12) expected.set(i);
    for (int x = 6; x <= 9; x++)
      for (int z = 6; z <= 9; z++) {
        int hit = sheetTarget(sheet, x, z);
        var from = new net.minecraft.world.phys.Vec3((x + .5) / SIZE, 2, (z + .5) / SIZE);
        var pick = new SpecimenShape(sheet).clip(from, from.add(0, -3, 0), BlockPos.ZERO);
        check(h, pick != null && SpecimenShape.target(sheet, pick) == hit
            && sheet.layerColor(hit) == 0x57dcff
            && !sheet.preview(hit, Direction.UP, Tool.HAMMER).changes()
            && sheet.preview(hit, Direction.UP, Tool.DRILL).cells().equals(expected),
            "Only the drill should bore both center strips at the crossing");
      }
    check(h, !sheet.preview(sheetTarget(sheet, 5, 5), Direction.UP, Tool.DRILL).changes(),
        "A miss outside the arms is harmless");
    // Packed cuts can contain individual gaps. Only a missing junction cell breaks the bore.
    for (int z : new int[] {5, 6}) {
      var gap = BitSet.valueOf(sheet.cuts());
      gap.set(sheetTarget(sheet, 6, z));
      var chipped = sheet.withCuts(gap, 0, true);
      int target = sheetTarget(chipped, 9, 9);
      var mask = (BitSet) expected.clone();
      mask.andNot(gap);
      if (z == 6) {
        for (int i = mask.nextSetBit(0); i >= 0; i = mask.nextSetBit(i + 1))
          if (x(i) < 8) mask.clear(i);
      }
      check(h, (chipped.layerColor(target) == 0x57dcff) == (z == 5)
          && chipped.preview(target, Direction.UP, Tool.DRILL).cells().equals(mask),
          "Only a gap in the crossing should disable the double bore");
    }
    var pair = sheet.work(sheetTarget(sheet, 7, 7), Direction.UP, Tool.DRILL);
    var changed = BitSet.valueOf(pair.cuts());
    changed.xor(BitSet.valueOf(sheet.cuts()));
    check(h, changed.equals(expected) && pair.condition() == 100, "Remove exactly the center strips");
    SpecimenBlockEntity.write(sample, pair);
    var restored = SpecimenBlockEntity.read(sample);
    check(h, Arrays.equals(restored.cuts(), pair.cuts()), "Keep both strips open when packed");
    for (int x : new int[] {2, 13})
      restored = restored.work(sheetTarget(restored, x, 7), Direction.UP, Tool.DRILL);
    check(h, !restored.layerActive() && restored.condition() == 100 && restored.remaining()
        == SpecimenBlockEntity.read(RegionalStudies.sample(seed, Deposit.FAULTED)).remaining(),
        "Two outside bores must expose untouched Faulted");
    for (int x : new int[] {5, 10}) {
      var one = sheet.work(sheetTarget(sheet, x, 7), Direction.UP, Tool.DRILL);
      int other = sheetTarget(one, x == 5 ? 8 : 7, 7);
      check(h, one != sheet && one.layerColor(other) != 0x57dcff
          && !one.layerHint().contains("two strips"), "Retire the bonus after either middle single");
      var two = one.work(other, Direction.UP, Tool.DRILL);
      check(h, Arrays.equals(two.cuts(), pair.cuts()), "The remaining arm is still drillable");
      var rest = removeLayers(h, sample.copy(), two);
      check(h, rest.strokes() == 2 && Arrays.equals(rest.volume().cuts(), restored.cuts()),
          "Four ordinary strokes must leave the same base");
    }
    var outer = sheet.work(sheetTarget(sheet, 2, 7), Direction.UP, Tool.DRILL);
    check(h, outer != sheet && outer.preview(sheetTarget(outer, 6, 7), Direction.UP, Tool.DRILL)
        .cells().equals(expected), "An outer stroke preserves the crossing");
    var control = RegionalStudies.layered(seed, Deposit.SALT, GeodeShell.FULGURITE, GeodeShell.SPIRED);
    var raw = SpecimenBlockEntity.read(control);
    var plain = raw.work(sheetTarget(raw, 7, 3), Direction.UP, Tool.HAMMER);
    int center = sheetTarget(plain, 7, 7);
    var single = plain.work(center, Direction.UP, Tool.DRILL);
    check(h, single != plain && plain.layerColor(center) != 0x57dcff
        && removeLayers(h, control, single).strokes() == 3, "Keep unrelated Spired stacks unchanged");
    SpecimenBlockEntity.write(sample, restored);
    finish(h, new Route(restored, 4, 0), sample);
  }

  private static void verifyPairedSheet(GameTestHelper h, int seed, LayeredGeode name, int ordinary) {
    var sample = RegionalStudies.layered(seed, name.recipe);
    var opening = removeLayers(h, sample, SpecimenBlockEntity.read(sample), true);
    var sheet = opening.volume();
    check(h, sheet.activeShell() == GeodeShell.FAULTED && opening.strokes() == ordinary - 4,
        "Reach the Faulted sheet of " + name);
    // Leave the southern half of the preceding sheet in place. The exposed
    // northern seam should only light up when it becomes playable.
    var covered = SpecimenBlockEntity.read(RegionalStudies.layered(seed, name.recipe));
    if (name == LayeredGeode.METEORITE) {
      covered = covered.work(sheetTarget(covered, 7, 3), Direction.UP, Tool.HAMMER);
    } else {
      for (int x : new int[] {2, 13})
        covered = covered.work(sheetTarget(covered, x, 7), Direction.UP, Tool.HAMMER);
      for (int x : new int[] {3, 12})
        covered = covered.work(sheetTarget(covered, x, 3), Direction.UP, Tool.DRILL);
    }
    int north = sheetTarget(covered, 7, 3);
    check(h, north == sheetTarget(sheet, 7, 3) && covered.activeShell() != GeodeShell.FAULTED
        && covered.layerColor(north) != 0x57dcff
        && !covered.preview(north, Direction.UP, Tool.HAMMER).changes(),
        "Keep exposed seams dim until the previous sheet is gone");

    var singles = sheet;
    for (int x : new int[] {3, 12}) {
      for (int row : new int[] {3, 12}) {
        var next = singles.work(sheetTarget(singles, x, row), Direction.UP, Tool.HAMMER);
        check(h, next != singles, "Keep the four-key fallback on " + name);
        singles = next;
      }
      if (x == 3) check(h, singles.layerHint().contains("remaining gold"),
          "Only recommend keys after breaking both pairs");
    }
    check(h, !singles.layerActive() && singles.condition() == 100, "Four singles expose the base");
    // The same caps on a different base must still play as four independent keys.
    var other = RegionalStudies.layered(seed, Deposit.SALT, sheet.shells().toArray(GeodeShell[]::new));
    var control = removeLayers(h, other, SpecimenBlockEntity.read(other), true).volume();
    int plain = sheetTarget(control, 7, 3);
    check(h, control.layerColor(plain) != 0x57dcff
        && !control.preview(plain, Direction.UP, Tool.HAMMER).changes()
        && removeLayers(h, other, control).strokes() == 4, "Do not change custom Faulted stacks");

    for (int start : new int[] {3, 12}) {
      var v = sheet;
      var packed = sample.copy();
      for (int row : new int[] {start, 15 - start}) {
        int left = sheetTarget(v, 3, row);
        int right = sheetTarget(v, 12, row);
        var single = v.work(left, Direction.UP, Tool.HAMMER);
        int broken = sheetTarget(single, 8, row);
        check(h, single != v && single.layerColor(broken) != 0x57dcff
            && !single.preview(broken, Direction.UP, Tool.HAMMER).changes(),
            "A lone quarter must lose its paired action");
        var both = single.work(right, Direction.UP, Tool.HAMMER);
        check(h, both != single, "Keep both ordinary keys");
        var gap = BitSet.valueOf(v.cuts());
        gap.set(sheetTarget(v, 6, row));
        var split = v.withCuts(gap, 0, true);
        int end = sheetTarget(split, 9, row);
        int parallel = sheetTarget(split, 9, row < 8 ? 4 : 11);
        check(h, split.layerColor(end) != 0x57dcff && split.work(end, Direction.UP, Tool.HAMMER) == split
            && Arrays.equals(split.work(parallel, Direction.UP, Tool.HAMMER).cuts(), both.cuts()),
            "A missing bridge cell must disable only its own row");
        var expected = BitSet.valueOf(v.cuts());
        expected.xor(BitSet.valueOf(both.cuts()));
        for (int z : new int[] {row, row < 8 ? 4 : 11}) {
          for (int x = 6; x <= 9; x++) {
            int hit = sheetTarget(v, x, z);
            var from = new net.minecraft.world.phys.Vec3((x + .5) / SIZE, 2, (z + .5) / SIZE);
            var pick = new SpecimenShape(v).clip(from, from.add(0, -3, 0), BlockPos.ZERO);
            check(h, pick != null && SpecimenShape.target(v, pick) == hit
                && v.layerColor(hit) == 0x57dcff
                && !v.preview(hit, Direction.UP, Tool.DRILL).changes()
                && v.preview(hit, Direction.UP, Tool.HAMMER).cells().equals(expected),
                "Only hammer the indicated pair on " + name);
          }
        }
        var next = v.work(sheetTarget(v, 7, row), Direction.UP, Tool.HAMMER);
        SpecimenBlockEntity.write(packed, next);
        v = SpecimenBlockEntity.read(packed);
        check(h, Arrays.equals(v.cuts(), both.cuts()) && v.condition() == 100,
            "Packing a paired strike must preserve exactly the two single cuts");
      }
      check(h, Arrays.equals(v.cuts(), singles.cuts()) && !v.layerActive()
          && v.remaining() == SpecimenBlockEntity.read(
          RegionalStudies.sample(seed, v.deposit())).remaining(), "Preserve the entire base of " + name);
      finish(h, new Route(v, opening.strokes() + 2, opening.brushes()), packed);
    }
  }

  private static Route removeLayers(GameTestHelper h, ItemStack sample, SpecimenVolume v) {
    return removeLayers(h, sample, v, false);
  }

  private static Route removeLayers(GameTestHelper h, ItemStack sample, SpecimenVolume v,
      boolean stopAtFaults) {
    var base = v.deposit();
    int strokes = 0, brushes = 0;
    while (v.layerActive() && strokes < 20) {
      if (stopAtFaults && v.activeShell() == GeodeShell.FAULTED) return new Route(v, strokes, brushes);
      int hit = OUTSIDE;
      var tool = Tool.NONE;
      search: for (int i = 0; i < v.limit(); i++) {
        if (v.layerColor(i) < 0 || !v.visibleFrom(i, Direction.UP)) continue;
        for (var t : new Tool[] {Tool.BRUSH, Tool.HAMMER, Tool.DRILL}) {
          if (!v.preview(i, Direction.UP, t).changes()) continue;
          hit = i;
          tool = t;
          break search;
        }
      }
      check(h, hit != OUTSIDE, "Needs an accessible key for " + v.activeShell() + " above " + base);
      var from = new net.minecraft.world.phys.Vec3((x(hit) + .5) / SIZE, 2, (z(hit) + .5) / SIZE);
      var picked = new SpecimenShape(v).clip(from, from.add(0, -3, 0), BlockPos.ZERO);
      check(h, picked != null && SpecimenShape.target(v, picked) == hit,
          "Native shape and renderer disagree at layer " + v.activeShell());
      var preview = v.preview(hit, Direction.UP, tool);
      var next = v.work(hit, Direction.UP, tool);
      var changed = BitSet.valueOf(v.cuts());
      changed.xor(BitSet.valueOf(next.cuts()));
      check(h, changed.get(hit) && changed.equals(preview.cells()) && next.condition() == 100,
          "One band stroke must affect only its indicated pixels");
      SpecimenBlockEntity.write(sample, next);
      v = SpecimenBlockEntity.read(sample);
      check(h, v.shells().equals(next.shells()) && Arrays.equals(v.cuts(), next.cuts())
          && ItemStack.matches(sample, GeodeShell.placed(sample, h.getLevel().getRandom())),
          "Packing must preserve the layer order and every partial cut");
      if (tool == Tool.BRUSH) brushes++;
      strokes++;
    }
    check(h, !v.layerActive(), "Every layer must open from above using tools alone");
    return new Route(v, strokes, brushes);
  }

  private static void verifyLayerHit(GameTestHelper h) {
    var sample = RegionalStudies.layered(42, "FROSTBOUND/WHISPERING/SALT/BASALT");
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 3, 4));
    level.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState());
    var be = (SpecimenBlockEntity) level.getBlockEntity(pos);
    be.place(sample);
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(pos.getX() + 8.5 / SIZE, pos.getY() + 3 - player.getEyeHeight(), pos.getZ() + 1.5 / SIZE);
    var held = new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
    player.setItemInHand(MAIN_HAND, held);
    var eye = player.getEyePosition();
    var hit = level.clip(new ClipContext(eye, eye.add(0, -4, 0), ClipContext.Block.OUTLINE,
        ClipContext.Fluid.NONE, player));
    player.gameMode.useItemOn(player, level, held, MAIN_HAND, hit);
    var saved = (SpecimenBlockEntity) BlockEntity.loadStatic(pos, be.getBlockState(),
        be.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
    check(h, be.strokes() == 1 && held.getDamageValue() == 1 && saved != null
        && saved.volume().activeShell() == GeodeShell.FROSTBOUND
        && ItemStack.matches(be.pickup(), saved.pickup())
        && ArtifactModifiers.read(saved.pickup()).equals(ArtifactModifiers.read(sample)),
        "An actual Survival drill stroke and its seal survive reload");
    var packed = be.pickup();
    level.removeBlock(pos, false);
    level.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState());
    var reopened = (SpecimenBlockEntity) level.getBlockEntity(pos);
    reopened.place(packed);
    check(h, reopened.strokes() == 1 && ItemStack.matches(packed, reopened.pickup()),
        "Packing and replacing a partially opened layer preserves the stroke count and cuts");
    level.removeBlock(pos, false);
  }

  private static SpecimenVolume drillNest(GameTestHelper h, SpecimenVolume v, int hit,
      Direction face, BitSet expected) {
    var preview = v.preview(hit, face, Tool.DRILL);
    var next = v.work(hit, face, Tool.DRILL);
    var changed = BitSet.valueOf(next.cuts());
    changed.xor(BitSet.valueOf(v.cuts()));
    check(h, v.visibleFrom(hit, face) && expected.get(hit) && preview.damage() == 0
        && preview.cells().equals(expected) && changed.equals(expected) && next.condition() == 100,
        "Match the complete Brood drill preview and cut from " + face + " in " + v.pose());
    return next;
  }

  private static void verifyBrood(GameTestHelper h, SpecimenVolume raw, ItemStack sample) {
    var nest = RegionalChallenge.BROOD;
    int center = cell(8, 12, 8);
    int target = nest.color(raw, center);
    var square = new BitSet();
    for (int x = 6; x <= 9; x++) for (int z = 6; z <= 9; z++)
      square.set(cell(x, 12, z));
    var open = drillNest(h, raw, center, Direction.UP, square);
    for (int x : new int[] {6, 9}) for (int z = 0; z < 6; z++) {
      int stripe = cell(x, 12, z);
      check(h, raw.visibleFrom(stripe, Direction.UP) && nest.color(raw, stripe) != target
          && !raw.preview(stripe, Direction.UP, Tool.DRILL).changes()
          && raw.work(stripe, Direction.UP, Tool.DRILL) == raw
          && open.work(stripe, Direction.UP, Tool.DRILL) == open,
          "The approach stripe guides the drill without accepting a cut");
    }
    check(h, !nest.ready(open) && nest.release(open) == open, "The center alone cannot vent the nest");

    var released = new BitSet();
    for (int i = 0; i < CELLS; i++) {
      boolean rim = x(i) < 2 || x(i) > 13 || z(i) < 2 || z(i) > 13;
      if (raw.material(i) == Material.ROCK && (y(i) >= 12 || rim && y(i) >= 4)) released.set(i);
    }
    for (var side : new Direction[] {Direction.WEST, Direction.EAST}) {
      int x = side == Direction.WEST ? 0 : 15;
      int mouth = cell(x, 12, 8), lip = cell(x, 11, 8);
      var other = side.getOpposite();
      check(h, raw.work(mouth, side, Tool.DRILL) == raw && nest.color(raw, mouth) != target
          && nest.color(open, mouth) == target && open.work(mouth, side, Tool.HAMMER) == open
          && open.work(cell(x, 13, 8), Direction.UP, Tool.DRILL) == open,
          "Drilling the center reveals a lateral drill target on " + side);
      var airway = new BitSet();
      for (int depth = 0; depth < 6; depth++)
        for (int y = 12; y <= 13; y++) for (int z = 6; z <= 9; z++)
          airway.set(cell(x - depth * side.getStepX(), y, z));
      var prepared = drillNest(h, open, mouth, side, airway);
      var packed = sample.copy();
      SpecimenBlockEntity.write(packed, prepared);
      var restored = SpecimenBlockEntity.read(packed);
      check(h, Arrays.equals(restored.cuts(), prepared.cuts()) && restored.pose() == raw.pose()
          && nest.ready(restored, side) && !nest.ready(restored, other)
          && nest.hint(restored).contains(side.getSerializedName())
          && nest.color(restored, lip) == target && nest.color(open, lip) != target
          && BitSet.valueOf(nest.release(restored).cuts()).equals(released),
          "Only the selected side is prepared after packing, with the original release footprint");
      var blocked = BitSet.valueOf(restored.cuts());
      blocked.clear(cell(x - 3 * side.getStepX(), 12, 8));
      var partial = restored.withCuts(blocked, 0, false);
      check(h, !nest.ready(partial) && nest.release(partial) == partial,
          "A single rock left inside the airway blocks release");
      var both = restored.work(cell(15 - x, 12, 8), other, Tool.DRILL);
      check(h, nest.ready(both, side) && nest.ready(both, other) && nest.hint(both).contains("either"),
          "Keep the opposite airway available as a fallback");
      finish(h, new Route(restored, 2, 0), packed);
    }
  }

  private static void useRegionalTarget(GameTestHelper h, ServerPlayer player, SpecimenBlockEntity be,
      int cell, Direction face) {
    be.interact(player, MAIN_HAND, regionalTarget(h, player, be, cell, face));
  }

  private static BlockHitResult regionalTarget(GameTestHelper h, ServerPlayer player,
      SpecimenBlockEntity be, int cell, Direction face) {
    var aim = Vec3.atLowerCornerOf(be.getBlockPos()).add(
        (x(cell) + .5) / SIZE, (y(cell) + .5) / be.volume().height(), (z(cell) + .5) / SIZE);
    var from = aim.add(2.5 * face.getStepX(), 2.5 * face.getStepY(), 2.5 * face.getStepZ());
    player.snapTo(from.x, from.y - player.getEyeHeight(), from.z);
    var hit = h.getLevel().clip(new ClipContext(player.getEyePosition(), aim,
        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    check(h, hit.getDirection() == face && be.target(hit) == cell, "Pick the regional target from " + face);
    return hit;
  }

  // Exercise the server contract with simulated foot positions and ticks, without spawning a mob.
  private static void verifySapwingPull(GameTestHelper h, ItemStack sample, int first) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 3, 4));
    var feet = new Vec3(pos.getX() + .5, pos.getY() + 14.0 / 16, pos.getZ() + .5);
    var pull = new SpecimenBlockEntity.SapwingPull();
    var rival = new SpecimenBlockEntity.SapwingPull();
    int hold = SpecimenBlockEntity.SapwingPull.HOLD;
    level.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState());
    var be = (SpecimenBlockEntity) level.getBlockEntity(pos);
    be.place(sample);
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    var brush = new ItemStack(Items.BRUSH);
    player.setItemInHand(MAIN_HAND, brush);
    long t = 0;
    useRegionalTarget(h, player, be, cell(first, 15, 8), Direction.UP);
    for (int i = 0; i < hold; i++)
      check(h, !pull.tick(be, feet, t++), "One thread cannot support the pull");
    for (int i = 0; i < 40 && player.getCooldowns().isOnCooldown(brush); i++)
      player.getCooldowns().tick();
    useRegionalTarget(h, player, be, cell(15 - first, 15, 8), Direction.UP);
    check(h, be.strokes() == 2 && be.volume().cleared() == 120
        && RegionalChallenge.AMBER.ready(be.volume()), "Two Survival strokes prepare Amber");
    var saved = be.pickup();
    for (int i = 0; i < hold; i++)
      check(h, !pull.tick(be, feet.add(0, .0625, 0), t++), "Hovering cannot pull resin");
    for (int i = 0; i < hold; i++)
      check(h, !pull.tick(be, feet.add(.125, 0, 0), t++), "The outer edge misses the landing");
    for (int i = 1; i < hold; i++)
      check(h, !pull.tick(be, feet, t++), "Contact must precede the pull");
    level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
    for (int i = 0; i < hold; i++)
      check(h, !pull.tick(be, feet, t++), "A roof interrupts contact and prevents another landing");
    level.removeBlock(pos.above(), false);
    for (int i = 1; i < hold; i++)
      check(h, !pull.tick(be, feet, t++), "Removing a roof requires fresh contact");
    check(h, !pull.tick(be, feet.add(0, .125, 0), t++), "Taking off breaks contact");
    for (int i = 1; i < hold; i++)
      check(h, !pull.tick(be, feet, t++), "Landing again starts a fresh pull");
    t++;
    check(h, !pull.tick(be, feet, t) && !pull.tick(be, feet, t++), "Missed ticks reset the pull");
    check(h, ItemStack.matches(saved, be.pickup()), "Interrupted pulls preserve both threads and find");
    var stale = new SpecimenBlockEntity.SapwingPull();
    for (int i = 1; i < hold; i++)
      check(h, !stale.tick(be, feet, t - hold + i), "Prime a second attempt before packing");
    level.removeBlock(pos, false);
    level.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState());
    var replacement = (SpecimenBlockEntity) level.getBlockEntity(pos);
    replacement.place(saved);
    var prepared = replacement.volume();
    check(h, !stale.tick(be, feet, t), "A packed study cannot release");
    for (int i = 1; i < hold; i++, t++) {
      check(h, !pull.tick(replacement, feet, t) && !pull.tick(replacement, feet, t)
          && !rival.tick(replacement, feet, t), "Replacement and duplicate ticks cannot shorten contact");
    }
    check(h, pull.tick(replacement, feet, t)
        && !rival.tick(replacement, feet, t) && !pull.tick(replacement, feet, t + 1),
        "Only one helper may claim the release");
    check(h, Arrays.equals(replacement.volume().cuts(), RegionalChallenge.AMBER.release(prepared).cuts())
        && replacement.volume().condition() == 100 && replacement.strokes() == 2
        && ArtifactProfile.read(replacement.pickup()).equals(ArtifactProfile.read(saved))
        && ArtifactModifiers.read(replacement.pickup()).equals(ArtifactModifiers.read(saved)),
        "Pull only the crown and preserve the sealed find");
    level.removeBlock(pos, false);
  }

  // Simulate the point of contact and the server clock independently of a live creature.
  private static void verifySingleAirway(GameTestHelper h, SpecimenBlockEntity be, Direction side) {
    var lip = Vec3.atBottomCenterOf(be.getBlockPos()).add(.5 * side.getStepX(), 11.5 / 16, 0);
    var other = side.getOpposite();
    var saved = be.pickup();
    var expected = RegionalChallenge.BROOD.release(be.volume());
    var closed = new SpecimenBlockEntity.CindercoilCurl(be, other);
    var stale = new SpecimenBlockEntity.CindercoilCurl(be, side);
    for (int i = 0; i < 43; i++) {
      check(h, !closed.tick(lip.add(other.getStepX(), 0, 0), i) && !stale.tick(lip, i),
          "No early vent on the two-drill route");
    }
    check(h, !closed.tick(lip.add(other.getStepX(), 0, 0), 43), "The sealed side refuses contact");
    be.place(saved);
    check(h, !stale.tick(lip, 43) && ItemStack.matches(saved, be.pickup()),
        "Replacing the same study invalidates an unfinished curl");

    var cuts = BitSet.valueOf(be.volume().cuts());
    cuts.set(cell(side == Direction.WEST ? 0 : 15, 11, 8));
    var damaged = saved.copy();
    SpecimenBlockEntity.write(damaged, be.volume().withCuts(cuts, 0, false), 2);
    be.place(damaged);
    var missing = new SpecimenBlockEntity.CindercoilCurl(be, side);
    for (int i = 0; i < 44; i++)
      check(h, !missing.tick(lip, i), "A missing lip cannot support a curl");

    be.place(saved);
    var curl = new SpecimenBlockEntity.CindercoilCurl(be, side);
    for (int i = 0; i < 43; i++)
      check(h, !curl.tick(lip, i), "Hold the lip through contact 43");
    check(h, curl.tick(lip, 43) && Arrays.equals(be.volume().cuts(), expected.cuts())
        && be.strokes() == 2 && be.volume().condition() == 100,
        "Contact 44 releases a single prepared airway on " + side);
  }

  private static void verifyCindercoilCurl(GameTestHelper h, SpecimenBlockEntity be, Direction side) {
    var pos = be.getBlockPos();
    var other = side.getOpposite();
    var lip = Vec3.atBottomCenterOf(pos).add(.5 * side.getStepX(), 11.5 / 16, 0);
    var opposite = lip.add(other.getStepX(), 0, 0);
    var saved = be.pickup();
    var prepared = be.volume();
    var nest = RegionalChallenge.BROOD;
    check(h, nest.ready(prepared, side) && nest.ready(prepared, other), "Both passages prepared");
    int hold = SpecimenBlockEntity.CindercoilCurl.HOLD;
    var obstruction = pos.relative(side).above();
    var curl = new SpecimenBlockEntity.CindercoilCurl(be, side);
    for (int i = 0; i < hold - 1; i++) {
      check(h, !curl.tick(lip, i) && !curl.tick(lip, i), "Count contact once per tick");
    }
    h.getLevel().setBlockAndUpdate(obstruction, Blocks.STONE.defaultBlockState());
    check(h, !curl.tick(lip, hold - 1), "An open opposite passage cannot rescue a blocked curl");
    h.getLevel().removeBlock(obstruction, false);
    for (int i = 0; i < hold; i++)
      check(h, !curl.tick(lip, hold + i), "Clearing the approach needs a fresh invitation");

    for (var miss : new Vec3[] {opposite, lip.add(0, 1.0 / 16, 0), lip.add(0, 0, .125),
        lip.add(.1 * side.getStepX(), 0, 0), lip.add(-.01 * side.getStepX(), 0, 0)}) {
      var misplaced = new SpecimenBlockEntity.CindercoilCurl(be, side);
      for (int i = 0; i < hold; i++)
        check(h, !misplaced.tick(miss, i), "Only outside contact with the chosen lip counts");
    }
    var interrupted = new SpecimenBlockEntity.CindercoilCurl(be, side);
    for (int i = 0; i < hold - 1; i++)
      check(h, !interrupted.tick(lip, i), "No early release");
    check(h, !interrupted.tick(lip, hold) && ItemStack.matches(saved, be.pickup()),
        "A skipped tick preserves the packed study");

    var retry = new SpecimenBlockEntity.CindercoilCurl(be, other);
    var rival = new SpecimenBlockEntity.CindercoilCurl(be, side);
    for (int i = 0; i < hold - 1; i++)
      check(h, !retry.tick(opposite, i) && !rival.tick(lip, i), "Separate curls cannot pool contact");
    check(h, retry.tick(opposite, hold - 1) && !rival.tick(lip, hold - 1)
        && !retry.tick(opposite, hold) && Arrays.equals(be.volume().cuts(), nest.release(prepared).cuts())
        && be.strokes() == 3 && be.volume().condition() == 100
        && ArtifactProfile.read(be.pickup()).equals(ArtifactProfile.read(saved))
        && ArtifactModifiers.read(be.pickup()).equals(ArtifactModifiers.read(saved)),
        "Only the winning curl authorizes payment and the sealed find survives");
  }

  private static void verifyLargeCurl(GameTestHelper h, ItemStack packed, Direction side, int span) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(1, 1, 1));
    level.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState()
        .setValue(GeodeFootprint.SECTION, GeodeFootprint.start(span)));
    GeodeFootprint.fill(level, pos, span);
    var be = (SpecimenBlockEntity) level.getBlockEntity(pos);
    be.place(GeodeItem.sized(packed.copy(), span));
    var saved = be.pickup();
    var expected = saved.copy();
    SpecimenBlockEntity.write(expected, RegionalChallenge.BROOD.release(be.volume()), 2);
    check(h, be.span() == span && GeodeItem.span(saved) == span && !ItemStack.matches(saved, expected),
        "A full-size prepared nest must have a distinct release");

    boolean west = side == Direction.WEST;
    var lip = new Vec3(pos.getX() + (west ? 0 : span), pos.getY() + 11.5 * span / 16,
        pos.getZ() + 8.5 * span / 16);
    // On span two the animal touches z=1 but the lip reaches across z=0 too.
    var edge = pos.offset(west ? -1 : span, span - 1, span - 2);
    int hold = SpecimenBlockEntity.CindercoilCurl.HOLD;
    var last = span == 2 ? edge.south() : edge;
    for (var cursor : BlockPos.betweenClosed(edge.below(), last.above())) {
      var hazard = cursor.immutable();
      var curl = new SpecimenBlockEntity.CindercoilCurl(be, side);
      for (int i = 0; i < hold - 1; i++)
        check(h, !curl.tick(lip, i), "No early release on a large nest");
      level.setBlockAndUpdate(hazard, Blocks.LAVA.defaultBlockState());
      check(h, !curl.tick(lip, hold - 1) && ItemStack.matches(saved, be.pickup()),
          "Lava at " + hazard + " interrupts the final contact on " + side + " span " + span);
      level.setBlockAndUpdate(hazard, Blocks.AIR.defaultBlockState());
      for (int i = hold; i < 2 * hold; i++)
        check(h, !curl.tick(lip, i), "Cooling the passage cannot resume a cancelled curl");
    }
    var opposite = pos.offset(west ? span : -1, span - 1, span - 2);
    level.setBlockAndUpdate(opposite, Blocks.LAVA.defaultBlockState());
    var retry = new SpecimenBlockEntity.CindercoilCurl(be, side);
    for (int i = 0; i < hold; i++)
      check(h, retry.tick(lip, i) == (i == hold - 1), "Only the selected lip needs clear access");
    check(h, ItemStack.matches(expected, be.pickup()), "Release keeps the footprint, find and drill wear");
    level.setBlockAndUpdate(opposite, Blocks.AIR.defaultBlockState());
    level.removeBlock(pos, false);
  }

  private static void verifyCoilRace(GameTestHelper h, SpecimenBlockEntity be, Direction side,
      ServerPlayer player) {
    var level = h.getLevel();
    var pos = be.getBlockPos();
    var center = Vec3.atBottomCenterOf(pos);
    var first = h.spawn(EntityTypes.PIG, new BlockPos(3, 5, 3));
    var second = h.spawn(EntityTypes.PIG, new BlockPos(3, 5, 4));
    first.setNoAi(true);
    second.setNoAi(true);
    player.setPos(Vec3.atBottomCenterOf(pos.south(3)));
    var main = new ItemStack(Items.CRIMSON_FUNGUS, 2);
    var off = main.copy();
    player.setItemInHand(MAIN_HAND, main);
    player.setItemInHand(OFF_HAND, off);
    double dx = side.getStepX() * 2.0;
    var lip = center.add(side.getStepX() * (.51 + first.getBbWidth() / 2), 0, .10);
    var edge = pos.relative(side, 2).south();
    var prior = level.getBlockState(edge);
    try {
      first.setPos(lip.add(dx, 0, 0));
      second.setPos(center.add(-side.getStepX() * (.51 + second.getBbWidth() / 2), 0, 0));
      var winner = new SpecimenBlockEntity.CindercoilContact(be, side, first, player, MAIN_HAND);
      var rival = new SpecimenBlockEntity.CindercoilContact(be, side.getOpposite(), second, player, OFF_HAND);
      for (var hazard : java.util.List.of(Blocks.STONE, Blocks.LAVA)) {
        level.setBlockAndUpdate(edge, hazard.defaultBlockState());
        check(h, winner.clearSlide(0) && !winner.clearSlide(-dx),
            "The outer flank cannot cross a hazard between clear endpoints");
        level.setBlockAndUpdate(edge, prior);
      }
      check(h, winner.clearSlide(-dx), "Clear approach after removing the obstacle");
      var footing = edge.below();
      for (var gap : java.util.List.of(Blocks.AIR, Blocks.STONE_SLAB, Blocks.SOUL_SAND)) {
        level.setBlockAndUpdate(footing, gap.defaultBlockState());
        check(h, winner.clearSlide(0) && !winner.clearSlide(-dx),
            "The far flank needs continuous support between the endpoints");
        level.setBlockAndUpdate(footing, Blocks.STONE.defaultBlockState());
      }
      level.setBlockAndUpdate(footing, Blocks.STONE_SLAB.defaultBlockState()
          .setValue(SlabBlock.TYPE, SlabType.TOP));
      check(h, winner.clearSlide(-dx), "A flush upper slab supports the flank");
      level.setBlockAndUpdate(footing, Blocks.STONE.defaultBlockState());
      long now = level.getGameTime();
      int hold = SpecimenBlockEntity.CindercoilCurl.HOLD;
      for (double step : new double[] {0, dx, -1.5 * dx}) {
        var invalid = new SpecimenBlockEntity.CindercoilContact(be, side, first, player, MAIN_HAND);
        check(h, !invalid.approach(now, step) && !be.coilReserved(now),
            "A stalled, reversed or overshooting step cannot reserve the lip");
      }
      int hit = cell(side == Direction.WEST ? 0 : 15, 11, 8);
      var pair = java.util.List.of(first, second);
      check(h, SpecimenBlockEntity.CindercoilContact.invite(be, side, hit - 16, player, MAIN_HAND, pair, now)
          == null && !be.coilReserved(now), "A hit below the lip cannot summon an adult");
      level.setBlockAndUpdate(edge, Blocks.STONE.defaultBlockState());
      check(h, SpecimenBlockEntity.CindercoilContact.invite(be, side, hit, player, MAIN_HAND, pair, now)
          == null && !be.coilReserved(now), "Reject a blocked lane without recruiting across the nest");
      level.setBlockAndUpdate(edge, prior);
      var opposite = second.position();
      second.setPos(lip);
      var close = SpecimenBlockEntity.CindercoilContact.invite(be, side, hit, player, MAIN_HAND, pair, now);
      check(h, close != null && close.helper() == second && close.contactTicks() == 0
          && be.coilReserved(now) && main.getCount() == 2, "An adult at the lip wins without a free contact");
      close.cancel();
      second.setBaby(true);
      var distant = SpecimenBlockEntity.CindercoilContact.invite(be, side, hit, player, MAIN_HAND, pair, now);
      check(h, distant != null && distant.helper() == first && first.position().equals(lip.add(dx, 0, 0)),
          "Skip the nearer juvenile without moving the selected adult");
      distant.cancel();
      second.setBaby(false);
      second.setPos(opposite);
      var abandoned = new SpecimenBlockEntity.CindercoilContact(be, side, first, player, MAIN_HAND);
      check(h, abandoned.approach(now, -dx) && be.coilReserved(now + 1)
          && !rival.tick(now) && rival.contactTicks() == 0 && !be.coilReserved(now + 2),
          "Reserve both lips before movement and expire after a missed tick");
      var creative = h.makeMockServerPlayerInLevel();
      creative.setGameMode(GameType.CREATIVE);
      var before = be.volume();
      useRegionalTarget(h, creative, be, cell(side == Direction.WEST ? 15 : 0, 11, 8), side.getOpposite());
      check(h, be.volume() == before, "Creative cannot bypass an invitation at the opposite lip");
      var nearby = pos.relative(side);
      var original = level.getBlockState(nearby);
      try {
        level.setBlockAndUpdate(nearby, ExampleMod.SPECIMEN.get().defaultBlockState());
        var next = (SpecimenBlockEntity) level.getBlockEntity(nearby);
        next.place(be.pickup());
        creative.setItemInHand(MAIN_HAND, main.copy());
        var duplicate = new SpecimenBlockEntity.CindercoilContact(next, side, first, creative, MAIN_HAND);
        check(h, !duplicate.approach(now, -dx / 2) && !next.coilReserved(now),
            "One adult cannot accept two studies");
        second.setPos(lip.add(side.getStepX(), 0, 0));
        var otherHand = java.util.List.of(second);
        check(h, SpecimenBlockEntity.CindercoilContact.invite(next, side, hit, player, OFF_HAND, otherHand, now)
            == null && !next.coilReserved(now) && be.coilReserved(now) && off.getCount() == 2,
            "One caller cannot recruit another adult on another study with the other hand");
        now += 2;
        var renewed = SpecimenBlockEntity.CindercoilContact.invite(next, side, hit, player, OFF_HAND, otherHand, now);
        check(h, renewed != null && renewed.helper() == second && next.coilReserved(now),
            "The same offhand invitation succeeds after the first claim expires");
        renewed.cancel();
        second.setPos(opposite);
        var fresh = new SpecimenBlockEntity.CindercoilContact(next, side, first, player, MAIN_HAND);
        check(h, fresh.approach(now, -dx / 2), "The adult becomes available after a missed tick");
        fresh.cancel();
      } finally {
        level.setBlockAndUpdate(nearby, original);
      }
      check(h, !rival.tick(now) && rival.contactTicks() == 0 && !be.coilReserved(now),
          "A rejected rival needs a fresh invitation even after expiry");
      check(h, winner.approach(now, -dx) && winner.approach(now, -dx),
          "A fresh invitation can take over and renew in the same tick");
      abandoned.cancel();
      first.setPos(lip);
      var late = new SpecimenBlockEntity.CindercoilContact(be, side.getOpposite(), second, player, OFF_HAND);
      for (int i = 1; i < hold; i++) {
        check(h, be.coilReserved(now) && !late.tick(now) && !winner.tick(now++),
            "Stale cleanup cannot evict the new owner");
      }
      check(h, rival.contactTicks() == 0 && late.contactTicks() == 0 && winner.contactTicks() == hold - 1
          && winner.tick(now) && !be.coilReserved(now) && !rival.tick(now)
          && main.getCount() == 1 && off.getCount() == 2
          && SpecimenBlockEntity.CindercoilContact.resting(first, now)
          && !SpecimenBlockEntity.CindercoilContact.resting(second, now),
          "Only the invited adult spends its own offer and charge");
      level.setBlockAndUpdate(edge, Blocks.STONE.defaultBlockState());
      check(h, !winner.clearSlide(dx), "Recheck the return after venting");
      level.setBlockAndUpdate(edge, prior);
      level.removeBlock(footing, false);
      check(h, !winner.clearSlide(dx) && main.getCount() == 1
          && SpecimenBlockEntity.CindercoilContact.resting(first, now),
          "A missing return floor stops departure without undoing payment");
      level.setBlockAndUpdate(footing, Blocks.STONE.defaultBlockState());
      check(h, winner.clearSlide(dx) && !winner.tick(now + 1) && main.getCount() == 1,
          "Departure can resume without a second payment");
    } finally {
      level.setBlockAndUpdate(edge, prior);
      first.discard();
      second.discard();
      player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      player.setItemInHand(OFF_HAND, ItemStack.EMPTY);
    }
  }

  private static void verifyLiveCoil(GameTestHelper h, SpecimenBlockEntity be, Direction side,
      ServerPlayer player) {
    var level = h.getLevel();
    var hand = side == Direction.WEST ? MAIN_HAND : OFF_HAND;
    var packed = be.pickup();
    var food = new ItemStack(Items.CRIMSON_FUNGUS, 2);
    player.setGameMode(GameType.SURVIVAL);
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    player.setItemInHand(OFF_HAND, ItemStack.EMPTY);
    var hit = regionalTarget(h, player, be, cell(side == Direction.WEST ? 0 : 15, 11, 8), side);
    var start = Vec3.atBottomCenterOf(be.getBlockPos()).add(side.getStepX() * 1.71, 0, 0);
    player.setItemInHand(hand, food);
    var departing = h.spawn(CindercoilContent.CINDERCOIL.get(), new BlockPos(3, 5, 3));
    try {
      departing.setPos(start);
      player.gameMode.useItemOn(player, level, food, hand, hit);
      check(h, be.coilReserved(level.getGameTime()), "Claim before removal");
    } finally {
      departing.discard();
    }
    check(h, !be.coilReserved(level.getGameTime()) && food.getCount() == 2,
        "Removing an invited adult frees the lip immediately");
    var adult = h.spawn(CindercoilContent.CINDERCOIL.get(), new BlockPos(3, 5, 3));
    try {
      adult.setPos(start);
      player.gameMode.useItemOn(player, level, food, hand, hit);
      long now = level.getGameTime();
      check(h, adult.slidePhase().equals("APPROACH") && be.coilReserved(now),
          "Native " + hand + " offer recruits the adult on " + side);
      adult.advanceSlide(now);
      var retryAt = adult.position();
      player.setItemInHand(hand, ItemStack.EMPTY);
      adult.advanceSlide(++now);
      check(h, adult.slidePhase().equals("IDLE") && !be.coilReserved(now) && food.getCount() == 2
          && retryAt.distanceTo(start) == .125 && !SpecimenBlockEntity.CindercoilContact.resting(adult, now)
          && ItemStack.matches(packed, be.pickup()), "Interrupted adult releases the nest without charging");
      player.setItemInHand(hand, food);
      player.gameMode.useItemOn(player, level, food, hand, hit);
      for (int i = 0; i < 5 + adult.holdTicks() - 1; i++) adult.advanceSlide(now++);
      check(h, adult.slidePhase().equals("CONTACT") && adult.contactTicks() == adult.holdTicks() - 1
          && food.getCount() == 2, "A fresh offer earns the full squeeze");
      adult.advanceSlide(now++);
      check(h, adult.slidePhase().equals("RETURN") && food.getCount() == 1
          && SpecimenBlockEntity.CindercoilContact.resting(adult, now)
          && !RegionalChallenge.BROOD.awaitingRelease(be.volume()), "The adult vents and charges once");
      adult.advanceSlide(now++);
      check(h, adult.returnTicks() == 1, "Start uncurling on the first outward step");
      for (int i = 1; i < 5; i++) adult.advanceSlide(now++);
      check(h, adult.slidePhase().equals("IDLE") && adult.contactTicks() == 0
          && adult.position().distanceToSqr(retryAt) < 1e-12 && food.getCount() == 1,
          "The adult returns to the retry position and resets its pose");
    } finally {
      adult.discard();
      player.setItemInHand(hand, ItemStack.EMPTY);
      be.place(packed);
    }
  }

  private static void verifyCoilPayment(GameTestHelper h, SpecimenBlockEntity be, Direction side,
      ServerPlayer player, ItemStack packed) {
    var level = h.getLevel();
    var pos = be.getBlockPos();
    var hand = side == Direction.WEST ? MAIN_HAND : OFF_HAND;
    var pig = h.spawn(EntityTypes.PIG, new BlockPos(3, 5, 3));
    pig.setNoAi(true);
    player.setPos(Vec3.atBottomCenterOf(pos.south(3)));
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    player.setItemInHand(OFF_HAND, ItemStack.EMPTY);
    var fungus = new ItemStack(Items.CRIMSON_FUNGUS, 2);
    player.setItemInHand(hand, fungus);
    var feet = Vec3.atBottomCenterOf(pos).add(
        side.getStepX() * (.51 + pig.getBbWidth() / 2), 0, .10);
    pig.setPos(feet);
    int hold = SpecimenBlockEntity.CindercoilCurl.HOLD;
    long now = level.getGameTime();
    try {
      for (var hazard : java.util.List.of(Blocks.AIR, Blocks.STONE, Blocks.LAVA, Blocks.STONE_SLAB)) {
        boolean swap = hazard == Blocks.AIR;
        var attempt = new SpecimenBlockEntity.CindercoilContact(be, side, pig, player, hand);
        for (int i = 1; i < hold; i++) check(h, !attempt.tick(now++), "No early payment");
        check(h, attempt.contactTicks() == hold - 1, "Reach the last contact before interruption");
        // The pig extends just past the checked air column while its flank touches gold.
        var edge = pos.relative(side).south();
        if (hazard == Blocks.STONE_SLAB) edge = edge.below();
        var prior = level.getBlockState(edge);
        if (swap) player.setItemInHand(hand, fungus.copy());
        else level.setBlockAndUpdate(edge, hazard.defaultBlockState());
        check(h, !attempt.tick(now++) && player.getItemInHand(hand).getCount() == 2,
            "A substituted offer, clipped body or lost footing must cancel on the last tick");
        if (swap) player.setItemInHand(hand, fungus);
        else level.setBlockAndUpdate(edge, prior);
        for (int i = 0; i < hold; i++) check(h, !attempt.tick(now++), "Cancelled contact stays cancelled");
        check(h, fungus.getCount() == 2 && ItemStack.matches(packed, be.pickup())
            && !SpecimenBlockEntity.CindercoilContact.resting(pig, now), "Cancellation costs nothing");
      }
      for (var mode : new GameType[] {GameType.SURVIVAL, GameType.CREATIVE}) {
        player.setGameMode(mode);
        var retry = new SpecimenBlockEntity.CindercoilContact(be, side, pig, player, hand);
        for (int i = 1; i < hold; i++) check(h, !retry.tick(now++), "Hold the entire curl");
        check(h, retry.tick(now) && !retry.tick(now) && player.getItemInHand(hand) == fungus
            && fungus.getCount() == 1 && !RegionalChallenge.BROOD.awaitingRelease(be.volume()),
            "Pay once in Survival and keep the remaining fungus in Creative");
        be.place(packed.copy());
        var tired = new SpecimenBlockEntity.CindercoilContact(be, side, pig, player, hand);
        long ready = now + SpecimenBlockEntity.CindercoilContact.REST;
        for (long t = ready - hold; t < ready; t++) check(h, !tired.tick(t), "No release during rest");
        check(h, SpecimenBlockEntity.CindercoilContact.resting(pig, ready - 1)
            && !SpecimenBlockEntity.CindercoilContact.resting(pig, ready)
            && ItemStack.matches(packed, be.pickup()), "Rest expires at the recorded tick");
        now = ready;
      }
      fungus.setCount(2);
      var start = feet.add(side.getStepX() * 1.5, 0, 0);
      var edge = pos.relative(side, 2).south();
      var prior = level.getBlockState(edge);
      player.setGameMode(GameType.SURVIVAL);
      pig.setPos(start);
      int hit = cell(side == Direction.WEST ? 0 : 15, 11, 8);
      var interrupted = SpecimenBlockEntity.CindercoilContact.invite(be, side, hit, player, hand,
          java.util.List.of(pig), now);
      check(h, interrupted != null && interrupted.helper() == pig, "The selected adult owns the slide");
      var slide = new SpecimenBlockEntity.CindercoilSlide(interrupted);
      try {
        slide.tick(now);
        var moved = pig.position();
        slide.tick(now++);
        check(h, moved.distanceTo(start) == .125 && pig.position().equals(moved),
            "Exactly one inward step per tick");
        for (int i = 0; i < 3; i++) slide.tick(now++);
        moved = pig.position();
        player.setItemInHand(hand, fungus.copy());
        check(h, slide.tick(now++) == SpecimenBlockEntity.CindercoilSlide.Phase.CANCELLED
            && !be.coilReserved(now) && pig.position().equals(moved) && fungus.getCount() == 2
            && ItemStack.matches(packed, be.pickup()), "Changing offers during motion cancels before another step");
        player.setItemInHand(hand, fungus);
        check(h, slide.tick(now++) == SpecimenBlockEntity.CindercoilSlide.Phase.CANCELLED,
            "Restoring the offer alone cannot revive a cancelled invitation");
        var retry = SpecimenBlockEntity.CindercoilContact.invite(be, side, hit, player, hand,
            java.util.List.of(pig), now);
        check(h, retry != null && retry.helper() == pig && retry.contactTicks() == 0,
            "The stopped adult accepts a fresh invitation in place");
        slide = new SpecimenBlockEntity.CindercoilSlide(retry);
        for (int i = 0; i < 8 + hold - 1; i++) slide.tick(now++);
        check(h, retry.contactTicks() == hold - 1 && fungus.getCount() == 2,
            "Approach time does not count toward the squeeze");
        check(h, slide.tick(now++) == SpecimenBlockEntity.CindercoilSlide.Phase.RETURN
            && fungus.getCount() == 1 && !RegionalChallenge.BROOD.awaitingRelease(be.volume()),
            "Vent and pay on the last contact");
        var paid = pig.position();
        level.setBlockAndUpdate(edge, Blocks.STONE.defaultBlockState());
        now += SpecimenBlockEntity.CindercoilContact.REST;
        check(h, slide.tick(now++) == SpecimenBlockEntity.CindercoilSlide.Phase.RETURN
            && SpecimenBlockEntity.CindercoilSlide.returning(pig)
            && !SpecimenBlockEntity.CindercoilContact.resting(pig, now)
            && pig.position().equals(paid) && fungus.getCount() == 1,
            "Pause at a blocked return without refunding or charging again");
        level.setBlockAndUpdate(edge, prior);
        var vented = be.pickup();
        be.place(packed.copy());
        var competing = new SpecimenBlockEntity.CindercoilContact(be, side, pig, player, hand);
        check(h, !competing.tick(now) && competing.contactTicks() == 0 && !be.coilReserved(now),
            "A new study cannot recruit an adult still returning after rest");
        be.place(vented);
        for (int i = 0; i < 7; i++) slide.tick(now++);
        check(h, slide.tick(now++) == SpecimenBlockEntity.CindercoilSlide.Phase.DONE
            && !SpecimenBlockEntity.CindercoilSlide.returning(pig)
            && pig.position().distanceToSqr(moved) < 1e-12 && fungus.getCount() == 1,
            "Return to the retry position exactly once");
      } finally {
        level.setBlockAndUpdate(edge, prior);
      }
    } finally {
      pig.discard();
      player.setItemInHand(hand, ItemStack.EMPTY);
    }
  }

  private static void verifyBroodOffer(GameTestHelper h, ServerPlayer player, SpecimenBlockEntity be,
      int cell, Direction face) {
    var level = h.getLevel();
    var patch = be.getBlockPos().relative(face);
    var ground = level.getBlockState(patch.below());
    level.setBlockAndUpdate(patch.below(), Blocks.CRIMSON_NYLIUM.defaultBlockState());
    var hit = regionalTarget(h, player, be, cell, face);
    var packed = be.pickup();
    var offer = new ItemStack(Items.CRIMSON_FUNGUS, 2);
    for (var hand : new InteractionHand[] {MAIN_HAND, OFF_HAND}) {
      player.setItemInHand(hand, offer.copy());
      if (hand == OFF_HAND) {
        var main = player.gameMode.useItemOn(player, level, player.getMainHandItem(), MAIN_HAND, hit);
        check(h, main == InteractionResult.PASS, "Empty main hand must defer to the fungus");
      }
      var result = player.gameMode.useItemOn(player, level, player.getItemInHand(hand), hand, hit);
      check(h, result.consumesAction() && level.getBlockState(patch).isAir()
          && level.getBlockState(patch.below()).is(Blocks.CRIMSON_NYLIUM)
          && ItemStack.matches(offer, player.getItemInHand(hand))
          && !player.getCooldowns().isOnCooldown(offer) && ItemStack.matches(packed, be.pickup()),
          "Rejected " + hand + " offer on " + face + " must preserve the ground, fungus and nest");
      player.setItemInHand(hand, ItemStack.EMPTY);
    }

    // Sneaking on the very same hit must still let vanilla plant here in Survival.
    if (!player.getAbilities().instabuild) {
      player.setItemInHand(MAIN_HAND, offer);
      player.setShiftKeyDown(true);
      player.gameMode.useItemOn(player, level, offer, MAIN_HAND, hit);
      player.setShiftKeyDown(false);
      check(h, level.getBlockState(patch).is(Blocks.CRIMSON_FUNGUS)
          && player.getMainHandItem().getCount() == 1 && ItemStack.matches(packed, be.pickup()),
          "Sneak-use must plant exactly one crimson fungus beside the " + face + " side");
      player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      level.removeBlock(patch, false);
    }
    level.setBlockAndUpdate(patch.below(), ground);
  }

  private static void verifyPreparedNest(GameTestHelper h) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 3, 4));
    var nest = RegionalChallenge.BROOD;
    for (var side : new Direction[] {Direction.WEST, Direction.EAST}) {
      int x = side == Direction.WEST ? 0 : 15;
      int lip = cell(x, 11, 8);
      var sample = RegionalStudies.sample(42, Deposit.BROOD);
      level.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState());
      var be = (SpecimenBlockEntity) level.getBlockEntity(pos);
      be.place(sample);
      var player = h.makeMockServerPlayerInLevel();
      player.setGameMode(GameType.SURVIVAL);
      var drill = new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
      player.setItemInHand(MAIN_HAND, drill);
      useRegionalTarget(h, player, be, cell(6, 12, 3), Direction.UP);
      check(h, be.strokes() == 0 && be.volume().cleared() == 0 && drill.getDamageValue() == 0
          && !player.getCooldowns().isOnCooldown(drill), "The dim stripe costs no work, wear or cooldown");
      useRegionalTarget(h, player, be, cell(8, 12, 8), Direction.UP);
      var packed = be.pickup();
      level.removeBlock(pos, false);
      level.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState());
      be = (SpecimenBlockEntity) level.getBlockEntity(pos);
      be.place(packed);
      player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      player.setGameMode(GameType.CREATIVE);
      useRegionalTarget(h, player, be, lip, side);
      check(h, ItemStack.matches(packed, be.pickup()) && be.volume().cleared() == 16
          && be.strokes() == 1 && drill.getDamageValue() == 1 && !nest.ready(be.volume()),
          "A packed center hole needs a side even in Creative");

      player.setGameMode(GameType.SURVIVAL);
      verifyBroodOffer(h, player, be, lip, side);
      player.setItemInHand(MAIN_HAND, drill);
      for (int tick = 0; tick < 4; tick++) player.getCooldowns().tick();
      useRegionalTarget(h, player, be, cell(x, 12, 8), side);
      var prepared = be.volume();
      check(h, be.strokes() == 2 && drill.getDamageValue() == 2 && prepared.cleared() == 64
          && nest.ready(prepared, side), "A second drill stroke opens the " + side + " airway");
      player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      verifyBroodOffer(h, player, be, lip, side);
      verifyBroodOffer(h, player, be, cell(15 - x, 11, 8), side.getOpposite());
      verifyBroodOffer(h, player, be, cell(x, 10, 8), side);
      useRegionalTarget(h, player, be, lip, side);
      check(h, be.volume() == prepared, "Survival cannot stand in for the missing creature");
      player.setGameMode(GameType.CREATIVE);
      verifyBroodOffer(h, player, be, lip, side);
      useRegionalTarget(h, player, be, cell(15 - x, 11, 8), side.getOpposite());
      check(h, be.volume() == prepared, "A shut side cannot release the nest");
      useRegionalTarget(h, player, be, cell(x, 10, 8), side);
      check(h, be.volume() == prepared, "Contact below the open lip cannot release the nest");
      player.setItemInHand(OFF_HAND, new ItemStack(Items.IRON_INGOT));
      useRegionalTarget(h, player, be, lip, side);
      check(h, be.volume() == prepared, "The Creative stand-in needs an empty offhand");
      player.setItemInHand(OFF_HAND, ItemStack.EMPTY);
      var packedAirway = be.pickup();
      // Block the approach above the eye ray so the lip remains clickable.
      var obstruction = pos.relative(side).above();
      level.setBlockAndUpdate(obstruction, Blocks.STONE.defaultBlockState());
      useRegionalTarget(h, player, be, lip, side);
      check(h, be.volume() == prepared && be.strokes() == 2, "A blocked approach preserves preparation");
      level.removeBlock(obstruction, false);
      useRegionalTarget(h, player, be, lip, side);
      check(h, Arrays.equals(be.volume().cuts(), nest.release(prepared).cuts())
          && !nest.ready(be.volume()) && !nest.awaitingRelease(be.volume())
          && be.strokes() == 2 && be.volume().condition() == 100
          && ArtifactProfile.read(be.pickup()).equals(ArtifactProfile.read(sample))
          && ArtifactModifiers.read(be.pickup()).equals(ArtifactModifiers.read(sample)),
          "Creative release from " + side + " preserves work, condition and the sealed find");

      be.place(packedAirway);
      verifySingleAirway(h, be, side);
      be.place(packedAirway);
      player.setGameMode(GameType.SURVIVAL);
      player.setItemInHand(MAIN_HAND, drill);
      for (int tick = 0; tick < 4; tick++) player.getCooldowns().tick();
      useRegionalTarget(h, player, be, cell(15 - x, 12, 8), side.getOpposite());
      var both = be.pickup();
      var floor = new java.util.HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
      try {
        for (var tile : BlockPos.betweenClosed(pos.below().west(3), pos.below().east(3).south())) {
          if (tile.getX() == pos.getX()) continue;
          floor.put(tile.immutable(), level.getBlockState(tile));
          level.setBlockAndUpdate(tile, Blocks.STONE.defaultBlockState());
        }
        verifyCoilRace(h, be, side, player);
        be.place(both);
        verifyCindercoilCurl(h, be, side);
        be.place(packedAirway.copy());
        verifyLiveCoil(h, be, side, player);
        verifyCoilPayment(h, be, side, player, be.pickup());
      } finally {
        floor.forEach((tile, state) -> level.setBlockAndUpdate(tile, state));
      }
      level.removeBlock(pos, false);
      for (int span = 2; span <= 3; span++) verifyLargeCurl(h, packedAirway, side, span);
    }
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
