package com.example.examplemod;

import static com.example.examplemod.HammerLesson.*;
import static com.example.examplemod.SpecimenVolume.Tool.*;
import static net.minecraft.core.Direction.EAST;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

final class HammerLessonTests extends GameTestInstance {
  static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:edge_environment"));
    event.registerTest(
        Identifier.parse("examplemod:read_the_edge"),
        new HammerLessonTests(
            new TestData<>(
                env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
                60, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private HammerLessonTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("One exposed hammer corner from two directions");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 3, 3));
    level.setBlock(pos, ExampleMod.SPECIMEN.get().defaultBlockState(), 3);
    var study = (SpecimenBlockEntity) level.getBlockEntity(pos);
    study.place(new ItemStack(ExampleMod.SPECIMEN_ITEM.get()));
    var opener = h.makeMockServerPlayerInLevel();
    opener.setGameMode(GameType.SURVIVAL);
    opener.setItemInHand(MAIN_HAND, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));
    var start = ray(opener, pos, 5.5, 8.5 / 16, -1.1, 8.5 / 16, 0);
    opener.gameMode.useItemOn(opener, level, opener.getMainHandItem(), MAIN_HAND, start);
    if (!java.util.Arrays.equals(study.volume().cuts(), EXAMPLE.cuts()) || earned(opener))
      throw h.assertionException("A routine opening strike must reproduce the guide without an award");

    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.setItemInHand(MAIN_HAND, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));

    var before = study.volume();
    var front = ray(player, pos, 8.5, 5.5 / 16, -.9, 5.5 / 16, 2. / 16);
    var side = ray(player, pos, 8.5, 1.4, -.65, 6. / 16, 2.5 / 16);
    if (study.target(front) != EDGE || front.getDirection() != NORTH
        || study.target(side) != EDGE || side.getDirection() != EAST
        || before.preview(EDGE, NORTH, HAMMER).damage() != 4
        || before.preview(EDGE, EAST, HAMMER).damage() != 0)
      throw h.assertionException("Guide corner must have a red front and safe side on native rays");

    var risk = before.work(EDGE, NORTH, HAMMER);
    var safe = before.work(EDGE, EAST, HAMMER);
    if (award(player, before, risk, EDGE, NORTH, HAMMER)
        || award(player, before, before, EDGE, EAST, HAMMER)
        || award(player, before, before.work(EDGE, EAST, DRILL), EDGE, EAST, DRILL)
        || earned(player))
      throw h.assertionException("Ordinary cuts, damage, previews and drills cannot earn the lesson");

    opener.setGameMode(GameType.SPECTATOR);
    if (award(opener, before, safe, EDGE, EAST, HAMMER))
      throw h.assertionException("Spectators cannot earn the lesson");
    player.gameMode.useItemOn(player, level, player.getMainHandItem(), MAIN_HAND, side);
    if (study.volume().condition() != 100 || study.volume().cleared() != 193
        || !earned(player) || earned(opener) || award(player, before, safe, EDGE, EAST, HAMMER))
      throw h.assertionException("One safe hammer cut should earn Read the Edge exactly once");
    h.succeed();
  }

  private static BlockHitResult ray(
      ServerPlayer player, BlockPos pos, double y, double x, double z, double tx, double tz) {
    var origin = Vec3.atLowerCornerOf(pos).add(0, y / 16, 0);
    var eye = origin.add(x, 0, z);
    player.snapTo(eye.x, eye.y - player.getEyeHeight(), eye.z);
    return player.level().clip(
        new ClipContext(eye, origin.add(tx, 0, tz).lerp(eye, -.001),
            ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
  }
}
