package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class SurveyStandTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:survey_environment"));
    event.registerTest(
        Identifier.parse("examplemod:survey_stand"),
        new SurveyStandTests(
            new TestData<>(
                env,
                Level.OVERWORLD,
                Identifier.parse("examplemod:empty_drop_test"),
                100,
                0,
                true,
                Rotation.NONE,
                false,
                1,
                1,
                false,
                0)));
  }

  private SurveyStandTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Read-only field survey");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 1, 3));
    var block = ExampleMod.SURVEY_STAND.get();
    level.setBlock(pos, block.defaultBlockState(), 3);
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() - 1);
    var north = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
    var east = new BlockHitResult(Vec3.atCenterOf(pos), Direction.EAST, pos, false);
    var stand = (SurveyStandBlockEntity) level.getBlockEntity(pos);
    block.useWithoutItem(level.getBlockState(pos), level, pos, player, north);
    check(h, !stand.reading().active() && !stand.getBlockState().getValue(SurveyStandBlock.OPEN),
        "An empty stand cannot start a trace");

    level.setBlock(pos.above(), ExampleMod.SPECIMEN.get().defaultBlockState(), 3);
    var be = (SpecimenBlockEntity) level.getBlockEntity(pos.above());
    be.place(SpecimenBlockEntity.hardenedSample());
    block.useWithoutItem(level.getBlockState(pos), level, pos, player, north);
    check(h, !stand.reading().active() && be.volume().hardened(), "Never survey a locked sample");

    be.place(SpecimenBlockEntity.badlandsSample());
    var saved = be.packed();
    player.setGameMode(GameType.SPECTATOR);
    block.useWithoutItem(level.getBlockState(pos), level, pos, player, north);
    check(h, !stand.reading().active(), "Spectators cannot operate the probe");
    player.setGameMode(GameType.SURVIVAL);
    block.useWithoutItem(level.getBlockState(pos), level, pos, player, north);
    var first = stand.reading();
    check(h, first.active() && first.pin(0) == 3 && first.pin(8) == 3 && first.pin(15) == 3
        && ItemStack.matches(saved, be.packed()), "Trace only the near face and leave it intact");

    var clay = be.volume();
    var cut = clay.work(cell(8, 8, 0), Direction.NORTH, Tool.DRILL);
    SpecimenBlockEntity.write(saved, cut);
    be.place(saved);
    check(h, stand.reading().pin(8) == 2 && stand.reading().pin(6) == 3
        && cut.cleared() == 9, "Live reading drops exactly one step above a drill cut");
    block.useWithoutItem(level.getBlockState(pos), level, pos, player, east);
    check(h, stand.getBlockState().getValue(SurveyStandBlock.FACING) == Direction.EAST
        && stand.reading().pin(8) == 3 && ItemStack.matches(saved, be.packed()),
        "Turning the stand must leave the sample untouched");
    block.useWithoutItem(level.getBlockState(pos), level, pos, player, east);
    check(h, !stand.reading().active(), "Tapping again folds the probe");
    block.useWithoutItem(level.getBlockState(pos), level, pos, player, north);
    level.destroyBlock(pos.above(), false);
    check(h, !stand.reading().active(), "No cached reading after pickup");

    for (var face : Direction.Plane.HORIZONTAL) {
      int hit = switch (face) {
        case NORTH -> cell(5, 8, 0);
        case EAST -> cell(15, 8, 5);
        case SOUTH -> cell(10, 8, 15);
        case WEST -> cell(0, 8, 10);
        default -> throw new AssertionError();
      };
      var drilled = clay.work(hit, face, Tool.DRILL);
      var row = SurveyStandBlockEntity.measure(drilled, face);
      for (int pin = 0; pin < SIZE; pin++) {
        int expected = pin >= 4 && pin <= 6 ? 2 : 3;
        check(h, row.pin(pin) == expected, "Misaligned pin " + pin + " on " + face);
      }
      check(h, SurveyStandBlockEntity.measure(drilled.work(step(hit, face.getOpposite()),
          face, Tool.HAMMER), face).pin(5) == 0, "Removed clay must read zero");
    }
    var edge = clay;
    for (int z = 0; z < 3; z++) edge = edge.work(cell(1, 8, z), Direction.NORTH, Tool.DRILL);
    check(h, edge.compacted(cell(1, 8, 3))
        && SurveyStandBlockEntity.measure(edge, Direction.NORTH).pin(1) == 3,
        "Three shallow cuts still leave deep clay on the corner");
    var gaps = new java.util.BitSet(CELLS);
    for (int z = 0; z < 8; z++) gaps.set(cell(1, 8, z));
    gaps.set(cell(2, 8, 1));
    var perforated = new SpecimenVolume(gaps.toByteArray(), 0, false, Crust.BADLANDS);
    var separated = SurveyStandBlockEntity.measure(perforated, Direction.NORTH);
    check(h, separated.pin(1) == 0 && separated.pin(2) == 1,
        "Do not read the far wall or jump a gap to a second clay band");
    var ordinary = SurveyStandBlockEntity.measure(new SpecimenVolume(), Direction.NORTH);
    check(h, ordinary.active() && ordinary.heights() == 0,
        "The control sample has no dense shell and reveals no buried geometry");
    h.succeed();
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }
}
