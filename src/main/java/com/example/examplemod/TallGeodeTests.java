package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import java.util.BitSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Both sections of the Tall prototype must behave as a single world object. */
final class TallGeodeTests {
  static void run(GameTestHelper h, BlockPos from) {
    var level = h.getLevel();
    var upper = from.above();
    var stack = RegionalStudies.tallStormglass();
    check(h, GeodeItem.tall(stack) && !ArtifactProfile.sealed(stack)
        && stack.getHoverName().getString().startsWith("Tall "), "A distinct Creative template");
    for (int n = 1; n <= 3; n++) {
      var classic = GeodeItem.sized(LayeredGeode.STORMGLASS.template(), n);
      check(h, GeodeShell.freshPhysical(classic) && !GeodeItem.tall(classic) && GeodeFootprint.of(classic).high == n,
          "Regular Stormglass must keep a cubic footprint");
    }
    var p = h.makeMockServerPlayerInLevel();
    p.setGameMode(GameType.SURVIVAL);
    p.setItemInHand(MAIN_HAND, stack.copy());
    level.setBlockAndUpdate(from.below(), Blocks.STONE.defaultBlockState());
    level.setBlockAndUpdate(upper, Blocks.CHEST.defaultBlockState());
    place(from, p);
    check(h, level.getBlockState(from).isAir() && level.getBlockState(upper).is(Blocks.CHEST)
        && ItemStack.matches(p.getMainHandItem(), stack), "An occupied upper space cancels placement");
    level.removeBlock(upper, false);
    place(from, p);
    var be = SpecimenBlock.study(level, upper);
    check(h, be != null && be.getBlockPos().equals(from) && be == SpecimenBlock.study(level, from)
        && level.getBlockEntity(upper) == null && be.span() == 1 && be.blocksHigh() == 2
        && be.volume().width() == 16 && be.volume().height() == 32 && p.getMainHandItem().isEmpty()
        && level.getBlockState(from).getValue(GeodeFootprint.SECTION) == 36
        && level.getBlockState(upper).getValue(GeodeFootprint.SECTION) == 37,
        "One survival item, two section states, one lower owner");
    var v = be.volume();
    PhysicalGeodeTests.connected(h, v);
    PhysicalGeodeTests.surface(h, v);
    PhysicalGeodeTests.creativePick(h, be, stack);
    long seed = be.findSeed(0);
    // Real rays on both sides of the section seam. An adjacent stack has no owner here.
    for (int row = 15; row <= 16; row++) {
      var hit = north(h, be, p, row, false);
      check(h, y(be.target(hit)) == row && hit.getBlockPos().equals(row < 16 ? from : upper)
          && be.target(hit.withPosition(upper.above())) == OUTSIDE, "Each row maps to its own block");
    }
    var first = north(h, be, p, -1, true);
    int pixel = be.target(first);
    var preview = v.preview(pixel, first.getDirection(), Tool.HAMMER);
    check(h, first.getBlockPos().equals(upper) && v.signalPhase(pixel) >= 0
        && !v.preview(pixel, first.getDirection(), Tool.DRILL).changes()
        && !v.brushTarget(pixel, first.getDirection()) && preview.cells().get(pixel)
        && preview.cells().equals(StormglassFormation.TALL.parts[1]),
        "Only a hammer on the flashing vein releases the branch");
    var center = Vec3.atLowerCornerOf(from)
        .add((x(pixel) + .5) / 16, (y(pixel) + .5) / 16, (z(pixel) + .5) / 16);
    var contact = AABB.ofSize(center, .04, .04, .04);
    check(h, level.getBlockCollisions(p, contact).iterator().hasNext(),
        "The struck vein really collides in the upper block");
    var tool = new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get());
    p.setItemInHand(MAIN_HAND, tool);
    use(p, first);
    use(p, first);
    check(h, !be.volume().layerActive() && be.strokes() == 1 && tool.getDamageValue() == 1
        && BitSet.valueOf(be.volume().cuts()).equals(preview.cells()) && be.target(first) == OUTSIDE,
        "One upper hammer cut with normal wear and no stale second hit");

    check(h, !level.getBlockCollisions(p, contact).iterator().hasNext(),
        "Released glass leaves no stale upper collision");
    PhysicalGeodeTests.surface(h, be.volume());
    StudyComponentTests.live(h, be);
    var expected = be.packed();
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    p.setShiftKeyDown(true);
    use(p, north(h, be, p, 16, false));
    check(h, ItemStack.matches(expected, p.getMainHandItem()) && level.getBlockState(from).isAir()
        && level.getBlockState(upper).isAir(), "Packing from an upper root clears both cells");
    for (var base : new BlockPos[] {from.east(2), from}) {
      level.setBlockAndUpdate(base.below(), Blocks.STONE.defaultBlockState());
      place(base, p);
      be = SpecimenBlock.study(level, base.above());
      check(h, be != null && be.findSeed(0) == seed && ItemStack.matches(expected, be.packed()),
          "No reroll or shifted cuts on replacement");
      StudyComponentTests.live(h, be);
      PhysicalGeodeTests.creativePick(h, be, stack);
      p.gameMode.destroyBlock(base.equals(from) ? base : base.above());
      var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(3),
          item -> item.getItem().is(ExampleMod.SPECIMEN_ITEM.get()));
      check(h, level.getBlockState(base).isAir() && level.getBlockState(base.above()).isAir()
          && drops.size() == 1 && ItemStack.matches(drops.getFirst().getItem(), expected),
          "Mining either section drops exactly one sealed stack");
      p.setItemInHand(MAIN_HAND, drops.getFirst().getItem().copy());
      drops.getFirst().discard();
    }
    place(from, p);
    be = SpecimenBlock.study(level, upper);
    v = be.volume();
    int strokes = be.strokes();
    var cap = drift(h, v);
    v = v.work(cap, Direction.UP, Tool.BRUSH);
    strokes++;
    while (strokes < 300) {
      var step = PhysicalGeodeRoute.next(v, 0, false);
      check(h, step != null && v.visibleFrom(step.cell(), step.side()), "Reach every protective grain");
      if (step.tool() == Tool.NONE) {
        var packed = be.packed();
        SpecimenBlockEntity.write(packed, v, strokes);
        be.place(packed);
        var hit = aim(p, from, step.cell(), step.side());
        check(h, be.target(hit) == step.cell() && be.volume().ready(0) && be.findSeed(0) == seed,
            "Loaded free tip has its original visible face");
        use(p, hit);
        var reward = p.getMainHandItem();
        check(h, reward.is(ReconstructionContent.LEFT.get()) && ArtifactQuality.score(reward) == 100
            && ComponentWork.recovered(reward).getLongOr("Seed", 0) == seed
            && level.getBlockState(from).isAir() && level.getBlockState(upper).isAir(),
            "One intact normal-size tip and no surviving upper section");
        break;
      }
      var next = v.work(step.cell(), step.side(), step.tool());
      check(h, next != v && next.score(0) == 100, "Normal tools can complete the dune safely");
      v = next;
      strokes++;
    }
    check(h, strokes < 300, "Bounded Tall recovery");
    p.setGameMode(GameType.CREATIVE);
    p.setItemInHand(MAIN_HAND, stack.copy());
    place(from, p);
    check(h, SpecimenBlock.study(level, upper) != null, "Fresh Tall Creative placement");
    p.gameMode.destroyBlock(upper);
    check(h, level.getBlockState(from).isAir() && level.getBlockState(upper).isAir()
        && level.getEntitiesOfClass(ItemEntity.class, new AABB(from).inflate(3),
            item -> item.getItem().is(ExampleMod.SPECIMEN_ITEM.get())).isEmpty(),
        "Creative upper removal yields no free sealed geode");
  }

  private static int drift(GameTestHelper h, SpecimenVolume v) {
    for (int i = 0; i < v.limit(); i++)
      if (v.material(i) == Material.DRIFT && v.visibleFrom(i, Direction.UP)) {
        check(h, v.brushTarget(i, Direction.UP) && !v.preview(i, Direction.UP, Tool.DRILL).changes(),
            "Drilling stops at the brushable dune cap");
        return i;
      }
    throw h.assertionException("No visible windward dune");
  }

  private static BlockHitResult north(GameTestHelper h, SpecimenBlockEntity be, ServerPlayer p,
      int row, boolean vein) {
    var v = be.volume();
    for (int i = 0; i < v.limit(); i++) {
      if (row >= 0 && y(i) != row || vein && (y(i) < 23 || v.signalPhase(i) < 0)) continue;
      if (!v.visibleFrom(i, Direction.NORTH)) continue;
      var hit = aim(p, be.getBlockPos(), i, Direction.NORTH);
      if (be.target(hit) == i) return hit;
    }
    throw h.assertionException("No exposed Tall section ray");
  }

  private static BlockHitResult aim(ServerPlayer p, BlockPos from, int cell, Direction side) {
    var center = Vec3.atLowerCornerOf(from)
        .add((x(cell) + .5) / 16, (y(cell) + .5) / 16, (z(cell) + .5) / 16);
    var eye = center.add(2 * side.getStepX(), 2 * side.getStepY(), 2 * side.getStepZ());
    p.snapTo(eye.x, eye.y - p.getEyeHeight(), eye.z);
    return p.level().clip(new ClipContext(p.getEyePosition(), center,
        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
  }

  private static void place(BlockPos pos, ServerPlayer p) {
    p.setShiftKeyDown(false);
    p.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() - 1.5);
    use(p, new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false));
  }

  private static void use(ServerPlayer p, BlockHitResult hit) {
    p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), MAIN_HAND, hit);
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }

  private TallGeodeTests() {}
}
