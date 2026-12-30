package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class LargeGeodeTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:large_geode_environment"));
    event.registerTest(
        Identifier.parse("examplemod:large_geodes"),
        new LargeGeodeTests(
            new TestData<>(
                env,
                Level.OVERWORLD,
                Identifier.parse("examplemod:empty_drop_test"),
                400,
                0,
                true,
                Rotation.NONE,
                false,
                1,
                1,
                false,
                0)));
  }

  private LargeGeodeTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Big and Massive geode ownership");
  }

  private static void verifyAddresses(GameTestHelper h) {
    for (var grid : new StudyGrid[] {new StudyGrid(16, 16), new StudyGrid(16, 19),
        new StudyGrid(16, 32), new StudyGrid(32, 32), new StudyGrid(48, 48)}) {
      for (int i = 0; i < grid.limit(); i++)
        if (grid.at(x(i), y(i), z(i)) != i)
          throw h.assertionException("Excavation address alias in " + grid + " at " + i);
      check(h, grid.at(0, -1, 0) == OUTSIDE && grid.at(grid.width(), 0, 0) == OUTSIDE
          && grid.at(0, grid.height(), 0) == OUTSIDE && grid.at(0, 0, grid.width()) == OUTSIDE,
          "Pixels must stay inside " + grid);
    }
  }

  @Override
  public void run(GameTestHelper h) {
    verifyAddresses(h);
    var level = h.getLevel();
    var origin = h.absolutePos(new BlockPos(2, 2, 2));
    level.setBlockAndUpdate(origin.below(), Blocks.STONE.defaultBlockState());
    var base = Vec3.atLowerCornerOf(origin);
    var floor = new BlockHitResult(Vec3.atBottomCenterOf(origin), Direction.UP, origin.below(), false);
    check(h, GeodeItem.span(new ItemStack(ExampleMod.SPECIMEN_ITEM.get())) == 1, "Old stacks stay small");
    for (int n : new int[] {2, 3}) {
      var player = h.makeMockServerPlayerInLevel();
      player.setGameMode(GameType.SURVIVAL);
      for (var deposit : Deposit.values()) {
        var template = GeodeItem.sized(GeodeShell.unopened(deposit), n);
        var placed = GeodeShell.placed(template, level.getRandom());
        check(h, GeodeItem.span(placed) == n && SpecimenBlockEntity.read(placed).deposit() == deposit
            && ArtifactProfile.sealed(placed), "Seal once at each size for " + deposit);
      }
      var last = origin.offset(n - 1, n - 1, n - 1);
      player.snapTo(base.x + .5, base.y, base.z - 1.5);
      player.setShiftKeyDown(false);
      // A previously rolled stack retains the scaled version-one collision grid.
      var stack = GeodeItem.sized(RegionalStudies.sample(870 + n, Deposit.PLAIN), n);
      player.setItemInHand(MAIN_HAND, stack);
      level.setBlockAndUpdate(last, Blocks.CHEST.defaultBlockState());
      use(player, floor);
      check(h, level.getBlockState(origin).isAir() && level.getBlockState(last).is(Blocks.CHEST)
          && !player.getMainHandItem().isEmpty(), "Refuse occupied far corner without any placement");
      level.removeBlock(last, false);
      use(player, floor);
      var study = SpecimenBlock.study(level, last);
      check(h, study != null && study.span() == n && player.getMainHandItem().isEmpty(),
          "Survival placed the whole geode");
      for (var pos : BlockPos.betweenClosed(origin, last)) {
        check(h, SpecimenBlock.study(level, pos) == study
            && (level.getBlockEntity(pos) == null) == !pos.equals(origin), "Exactly one study owns all parts");
      }
      var profile = ArtifactProfile.read(study.packed());
      double off = n * 10.5 / SIZE;
      player.snapTo(base.x + off, base.y + off - player.getEyeHeight(), base.z - 1.5);
      var hit = ray(player, base.add(off, off, n));
      check(h, !hit.getBlockPos().equals(origin) && study.target(hit) == cell(10, 10, 0),
          "Hit a scaled pixel from a non-owner section");
      var expected = study.volume().preview(study.target(hit), Direction.NORTH, Tool.DRILL);
      player.setItemInHand(MAIN_HAND, new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get()));
      use(player, hit);
      check(h, study.volume().cleared() > 0 && study.volume().cleared() == expected.cells().cardinality(),
          "Remote drill removes exactly its preview");
      var deeper = ray(player, base.add(off, off, n));
      check(h, deeper.getLocation().z > hit.getLocation().z && study.target(deeper) != OUTSIDE,
          "Collision and aim advance past the cut");
      var packed = study.packed();
      player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      player.setShiftKeyDown(true);
      use(player, deeper);
      check(h, ItemStack.matches(packed, player.getMainHandItem()) && GeodeItem.span(packed) == n,
          "Remote pickup returns one sealed, cut geode");
      for (var pos : BlockPos.betweenClosed(origin, last))
        check(h, level.getBlockState(pos).isAir(), "No invisible parts survive pickup");
      player.setShiftKeyDown(false);
      use(player, floor);
      var moved = SpecimenBlock.study(level, last);
      check(h, moved != null && ItemStack.matches(moved.packed(), packed)
          && profile.equals(ArtifactProfile.read(moved.packed())), "No reroll or size change on replacement");
      player.gameMode.destroyBlock(last);
      var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
          new AABB(origin).inflate(3), e -> ItemStack.matches(packed, e.getItem()));
      check(h, drops.size() == 1, "Mining a satellite drops the study just once");
      drops.getFirst().discard();
      for (var pos : BlockPos.betweenClosed(origin, last))
        check(h, level.getBlockState(pos).isAir(), "No invisible parts survive mining");
    }
    var creative = h.makeMockServerPlayerInLevel();
    creative.setGameMode(GameType.CREATIVE);
    creative.snapTo(base.x + .5, base.y, base.z - 1.5);
    creative.setShiftKeyDown(true);
    var shell = GeodeShell.unopened(Deposit.WOODED);
    creative.setItemInHand(MAIN_HAND, shell);
    var item = ExampleMod.SPECIMEN_ITEM.get();
    item.use(level, creative, MAIN_HAND);
    check(h, GeodeItem.span(shell) == 2 && !ArtifactProfile.sealed(shell)
        && shell.getHoverName().getString().startsWith("Big "), "Cycle size without selecting a find");
    for (int tick = 0; tick < 7; tick++) creative.getCooldowns().tick();
    creative.setShiftKeyDown(false);
    use(creative, floor);
    var other = origin.offset(1, 1, 1);
    var be = SpecimenBlock.study(level, other);
    check(h, be != null && be.volume().braided() && be.span() == 2, "Big Mossy placement");
    check(h, ItemStack.matches(level.getBlockState(other).getCloneItemStack(other, level, false, creative),
        new ItemStack(ExampleMod.SPECIMEN_ITEM.get())), "A version 1 specimen keeps its original pick behavior");
    var saved = be.packed();
    creative.setItemInHand(MAIN_HAND, saved);
    creative.setShiftKeyDown(true);
    item.use(level, creative, MAIN_HAND);
    check(h, GeodeItem.span(saved) == 2 && ItemStack.matches(saved, be.packed()),
        "Creative sizing cannot alter a carried study");
    creative.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    creative.gameMode.destroyBlock(other);
    check(h, level.getBlockState(origin).isAir() && level.getBlockState(other).isAir()
        && level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            new AABB(origin).inflate(3), e -> e.getItem().is(item)).isEmpty(),
        "Creative can clear any section with no free drop");
    TallGeodeTests.run(h, origin);
    PhysicalGeodeTests.run(h, origin);
    h.succeed();
  }

  private static BlockHitResult ray(ServerPlayer player, Vec3 end) {
    return player.level().clip(new ClipContext(player.getEyePosition(), end, ClipContext.Block.OUTLINE,
        ClipContext.Fluid.NONE, player));
  }

  private static void use(ServerPlayer p, BlockHitResult hit) {
    p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), MAIN_HAND, hit);
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }
}
