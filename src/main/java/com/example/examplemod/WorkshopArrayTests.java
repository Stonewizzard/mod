package com.example.examplemod;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Rearrange a real structure and spend precisely what the first layout gathered. */
public final class WorkshopArrayTests {
  private WorkshopArrayTests() {}

  public static void run(GameTestHelper h) {
    var level = h.getLevel();
    // A five-layer canopy plus the expanded anvil above it exceeds the test room.
    // Keep both entirely in one loaded chunk, clear of the enclosing ceiling.
    var room = h.absolutePos(new BlockPos(3, 24, 3));
    var at = new BlockPos((room.getX() & ~15) + 8, room.getY(), (room.getZ() & ~15) + 8);
    // Rotate the repair station while cycling the three Willow styles and field tools.
    int style = 0;
    for (var front : Direction.Plane.HORIZONTAL) {
      testPair(h, at, style++ % 3, front);
      for (var pos : BlockPos.betweenClosed(at.offset(-3, 0, -3), at.offset(3, 7, 3)))
        if (!level.getBlockState(pos).isAir()) level.removeBlock(pos.immutable(), false);
    }
  }

  private static void testPair(GameTestHelper h, BlockPos at, int style, Direction front) {
    var level = h.getLevel();
    var core = at.above(6);
    var ring = WorkshopPattern.build(level, at, Direction.NORTH, WorkshopKind.ARRAY, 2);
    ring.setDesign(style);
    check(h, ring.refresh(level) && ring.layout() == 2 && ring.design() == style, "Form Soul Willow");
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(at.getX() + .5, at.getY() + 1, at.getZ() - 2.5);
    player.giveExperiencePoints(30);
    var bank = bank(level, core);
    var link = RunicLink.select(player, core);
    check(h, link.bound(), "Array style " + style + " requires expanded anvil at " + core
        + ", got " + bank.getBlockState());
    var rod = new ItemStack(RunicContent.ROD.get());
    player.setItemInHand(MAIN_HAND, rod);
    var pair = stackedOrb(level, at);
    pull(ring, player);
    check(h, pair.isAlive() && bank.storedExperience() == 0, "Unbound rod cannot collect");
    link.write(rod);
    var gate = at.west(2);
    var glass = level.getBlockState(gate);
    level.removeBlock(gate, false);
    pull(ring, player);
    check(h, pair.isAlive() && bank.storedExperience() == 0,
        "A missing frame block invalidates the valve before the next structure tick");
    level.setBlockAndUpdate(gate, glass);
    bank.insertExperience(bank.experienceCapacity() - 5, false);
    pull(ring, player);
    check(h, pair.isAlive() && bank.storedExperience() == bank.experienceCapacity() - 5,
        "Do not split or destroy a six-point stack to fit five points of space");
    bank.extractExperience(bank.storedExperience(), false);
    pull(ring, player);
    check(h, pair.isRemoved() && bank.storedExperience() == 6, "Collect both native three-point members");
    check(h, ring.process().ticks == 24, "Keep the Willow deposit at 24 ticks");
    finish(ring, level);
    pull(ring, player);
    check(h, bank.storedExperience() == 6 && ring.process().ticks == 0,
        "An empty ring cannot replay a deposit");

    // Leave the bank overhead, clear the floor and build the matching repair array.
    for (var pos : BlockPos.betweenClosed(at.offset(-3, -2, -3), at.offset(3, 5, 3)))
      if (!level.getBlockState(pos).isAir()) level.removeBlock(pos.immutable(), false);
    var cross = WorkshopPattern.build(level, at, front, WorkshopKind.ARRAY, WorkshopPattern.SPINDLE);
    var approach = at.relative(front, 3);
    player.snapTo(approach.getX() + .5, at.getY() + 1, approach.getZ() + .5);
    check(h, cross.refresh(level) && cross.layout() == WorkshopPattern.SPINDLE && cross.design() == 1,
        "Form Spindle Hollow directly without a rail");
    tapCocoon(h, cross, player);
    check(h, bank.storedExperience() == 6 && cross.process().ticks == 0, "No tool, no charge");
    var tool = new ItemStack(ArchaeologyTableMenu.tool(style + 1));
    tool.set(DataComponents.CUSTOM_NAME, Component.literal("Flint"));
    var expected = tool.copy();
    tool.setDamageValue(21);
    player.setItemInHand(MAIN_HAND, tool);
    WorkshopArray.use(cross, player, MAIN_HAND, WorkshopPort.TARGET);
    check(h, player.getMainHandItem().isEmpty() && cross.process().target.getDamageValue() == 21,
        "Center holds exactly one worn field tool");
    player.setItemInHand(MAIN_HAND, rod);
    var oldValve = at.relative(front).relative(front.getCounterClockWise()).above();
    var oldHit = new BlockHitResult(Vec3.atBottomCenterOf(oldValve).add(
        front.getStepX() * 6.0 / 16, 14.0 / 16, front.getStepZ() * 6.0 / 16), front, oldValve, false);
    player.gameMode.useItemOn(player, level, rod, MAIN_HAND, oldHit);
    check(h, cross.process().ticks == 0 && bank.storedExperience() == 6
        && cross.process().target.getDamageValue() == 21, "The removed hanging knot cannot start a repair");
    tapCocoon(h, cross, player);
    tapCocoon(h, cross, player);
    check(h, bank.storedExperience() == 2 && cross.process().target.getDamageValue() == 5,
        "One pulse repairs sixteen for four XP, including on a repeated click");
    interruptedRepair(h, cross, player);
    check(h, bank.storedExperience() == 2 && cross.process().target.getDamageValue() == 5,
        "Resuming and retrying the same repair must not spend twice");
    bank.extractExperience(1, false);
    tapCocoon(h, cross, player);
    check(h, bank.storedExperience() == 1 && cross.process().target.getDamageValue() == 5
        && AnvilExperience.available(player) == 30, "Never fall back to player XP for a short bank");
    bank.insertExperience(1, false);
    level.removeBlock(core, false);
    var replacement = bank(level, core);
    replacement.insertExperience(2, false);
    tapCocoon(h, cross, player);
    check(h, replacement.storedExperience() == 2 && cross.process().target.getDamageValue() == 5,
        "A new anvil at the same coordinates cannot inherit a binding");
    RunicLink.select(player, core).write(rod);
    tapCocoon(h, cross, player);
    finish(cross, level);
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    WorkshopArray.use(cross, player, MAIN_HAND, WorkshopPort.TARGET);
    check(h, ItemStack.matches(expected, player.getMainHandItem()) && replacement.storedExperience() == 0
        && cross.process().target.isEmpty(), "Final five durability cost two XP, preserving the name");

    // Reuse the rune in place. Spindle's B must not carry over to the Willow.
    for (var cell : WorkshopPattern.of(WorkshopKind.ARRAY, WorkshopPattern.SPINDLE).cells)
      if (cell.symbol() != '@') level.removeBlock(cell.at(at, front), false);
    for (var cell : WorkshopPattern.of(WorkshopKind.ARRAY, 2).cells)
      if (cell.symbol() != '@') level.setBlockAndUpdate(cell.at(at, front), cell.state(WorkshopKind.ARRAY, front));
    check(h, cross.refresh(level) && cross.layout() == 2 && cross.design() == 0,
        "Rebuilding a spider as Soul Willow should select Lanternheart");
  }

  private static void interruptedRepair(GameTestHelper h, WorkshopBlockEntity be, ServerPlayer player) {
    var level = h.getLevel();
    var at = be.getBlockPos();
    var p = be.process();
    check(h, p.ticks == SpindlePose.DURATION && p.duration == p.ticks, "Start a full repair cycle");
    int half = SpindlePose.DURATION / 2;
    for (int i = 0; i < half; i++) WorkshopArray.tick(be, level);
    var bed = be.getBlockState();
    check(h, level.isEmptyBlock(at.above()) && level.isEmptyBlock(at.relative(be.front()))
        && bed.getShape(level, at).bounds().maxY == 15 / 16.0
        && bed.getCollisionShape(level, at).bounds().maxY == 15 / 16.0,
        "The lift must leave the bed and entrance open in " + be.front());
    level.setBlockAndUpdate(at.above(), Blocks.BARREL.defaultBlockState());
    WorkshopBlockEntity.tick(level, at, be.getBlockState(), be);
    check(h, !be.formed() && p.ticks == SpindlePose.DURATION - half
        && level.getBlockState(at.above()).is(Blocks.BARREL), "Pause at the lifted pose on obstruction");
    var tag = be.getUpdateTag(level.registryAccess());
    be.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
    level.removeBlock(at.above(), false);
    for (int i = half; i < SpindlePose.DURATION - 1; i++)
      WorkshopBlockEntity.tick(level, at, be.getBlockState(), be);
    check(h, be.formed() && p.ticks == 1, "Resume the original repair after reload");
    tapCocoon(h, be, player);
    WorkshopArray.tick(be, level);
    check(h, p.phase == WorkshopProcess.IDLE && p.ticks == 0, "Release once on the last tick");
  }

  private static void tapCocoon(GameTestHelper h, WorkshopBlockEntity be, ServerPlayer player) {
    var front = be.front();
    var cell = be.getBlockPos().relative(front.getCounterClockWise(), 2).above();
    var normal = new Vec3(front.getStepX(), 0, front.getStepZ());
    var button = Vec3.atCenterOf(cell).add(normal.scale(.5));
    var hit = player.level().clip(new ClipContext(player.getEyePosition(), button.subtract(normal.scale(.02)),
        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    check(h, hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(cell)
        && hit.getLocation().distanceToSqr(button) < 0.001, "Reach the blue cocoon button from the front");
    player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), MAIN_HAND, hit);
  }

  private static void pull(WorkshopBlockEntity be, ServerPlayer player) {
    var valve = be.getBlockPos().north().west().above();
    var hit = new BlockHitResult(Vec3.atCenterOf(valve), Direction.NORTH, valve, false);
    player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), MAIN_HAND, hit);
  }

  private static void finish(WorkshopBlockEntity be, ServerLevel level) {
    for (int left = be.process().ticks; left > 0; left--) WorkshopArray.tick(be, level);
  }

  static AncientAnvilBlockEntity bank(ServerLevel level, BlockPos pos) {
    level.setBlockAndUpdate(pos, AncientAnvilContent.ANVIL.get().defaultBlockState());
    AncientAnvilBlockEntity.refresh(level, pos, level.getBlockState(pos));
    return (AncientAnvilBlockEntity) level.getBlockEntity(pos);
  }

  private static ExperienceOrb stackedOrb(ServerLevel level, BlockPos pos) {
    var orb = new ExperienceOrb(level, pos.getX() + .5, pos.getY() + 1.2, pos.getZ() + .5, 3);
    var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
    orb.saveWithoutId(out);
    var tag = out.buildResult();
    tag.putInt("Count", 2);
    orb.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
    level.addFreshEntity(orb);
    return orb;
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }
}
