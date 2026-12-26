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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/** Rearrange a real structure and spend precisely what the first layout gathered. */
public final class WorkshopArrayTests {
  private WorkshopArrayTests() {}

  /** Disposable visual QA only. Rebuild around the original controller, without touching its process. */
  public static void swapFrame(ServerLevel level, BlockPos at, int layout) {
    var be = (WorkshopBlockEntity) level.getBlockEntity(at);
    var p = be.process();
    int phase = p.phase, duration = p.duration;
    if (!level.tickRateManager().isFrozen() || p.ticks != duration || duration == 0 || be.layout() == layout)
      throw new IllegalStateException("Expected a frozen, newly activated array");
    removeFrame(level, be);
    placeFrame(level, be, layout);
    if (level.getBlockEntity(at) != be || !be.refresh(level) || be.layout() != layout || p.ticks != duration)
      throw new IllegalStateException("Swap lost the original controller or timer");
    var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
    var type = net.neoforged.neoforge.event.tick.ServerTickEvent.Post.class;
    bus.addListener(type, new java.util.function.Consumer<net.neoforged.neoforge.event.tick.ServerTickEvent.Post>() {
      int previous = duration + 1;
      @Override public void accept(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        if (p.ticks == previous) return; // frozen
        if (p.ticks != --previous || p.phase != (previous == 0 ? 0 : phase) || level.getBlockEntity(at) != be
            || !be.formed() || p.target.isEmpty() != (phase == 1) || p.cocoon || be.shell() != null
            || !level.getEntitiesOfClass(SpindleCocoon.class, new AABB(at).inflate(2)).isEmpty())
          throw new IllegalStateException("Unexpected array transition at " + previous);
        System.out.printf("ARRAY_SWAP layout=%d ticks=%d tool=%d shell=0%n", layout, previous, p.target.getCount());
        if (previous == 0) bus.unregister(this);
      }
    });
  }

  public static void run(GameTestHelper h) {
    // A five-layer canopy plus the expanded anvil above it exceeds the test room.
    // Stay inside the loaded chunk, above the open-bottom basins of earlier forge tests.
    var room = h.absolutePos(new BlockPos(3, 240, 3));
    var at = new BlockPos((room.getX() & ~15) + 8, room.getY(), (room.getZ() & ~15) + 8);
    // Rotate the repair station while cycling the three Willow styles and field tools.
    int style = 0;
    for (var front : Direction.Plane.HORIZONTAL) {
      testPair(h, at, style++ % 3, front);
      clear(h.getLevel(), at);
    }
    oldLoomRepair(h, at);
    clear(h.getLevel(), at);
    dismantle(h, at);
    clear(h.getLevel(), at);
    // Fit both arrays side by side, still in this one chunk.
    WorkshopBankTests.run(h, at.west(4), at.east(3));
    clear(h.getLevel(), at.west(4));
    clear(h.getLevel(), at.east(3));
  }

  private static void clear(ServerLevel level, BlockPos at) {
    for (var pos : BlockPos.betweenClosed(at.offset(-3, 0, -3), at.offset(3, 7, 3)))
      if (!level.getBlockState(pos).isAir()) level.removeBlock(pos.immutable(), false);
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
    check(h, idle(ring) && pair.isAlive() && bank.storedExperience() == 0, "Unbound rod cannot collect or pulse");
    link.write(rod);
    if (style == 0) {
      level.removeBlock(core, false);
      pull(ring, player);
      check(h, idle(ring) && pair.isAlive(), "Losing the linked bank must leave the Willow idle");
      bank = bank(level, core);
      pull(ring, player);
      check(h, idle(ring) && pair.isAlive() && bank.storedExperience() == 0,
          "A stale rod cannot light the Willow or credit a new bank in the same place");
      RunicLink.select(player, core).write(rod);
      pull(ring, player);
      check(h, pair.isRemoved() && bank.storedExperience() == 6 && ring.process().phase == 1
          && ring.process().ticks == 24 && ring.process().duration == 24
          && WorkshopArray.motionDuration(ring) == 24,
          "Rebinding must bank the intact stack and start one 24-tick Willow pulse");

      // Leave a second stack for the next transfer and retry on the last tick of the first.
      pair = stackedOrb(level, at);
      for (int i = 0; i < 23; i++) {
        if (i == 12) swapTick(h, ring, player, bank);
        else WorkshopArray.tick(ring, level);
      }
      ring = WorkshopProcessTests.reload(h, ring);
      pull(ring, player);
      check(h, ring.process().phase == 1 && ring.process().ticks == 1 && ring.process().duration == 24
          && pair.isAlive() && bank.storedExperience() == 6, "Retry after reload cannot credit or restart");
      WorkshopArray.tick(ring, level);
      check(h, idle(ring) && pair.isAlive() && bank.storedExperience() == 6,
          "The pulse ends without draining another orb");
      bank.extractExperience(6, false);
    }
    var gate = at.west(2);
    var glass = level.getBlockState(gate);
    level.removeBlock(gate, false);
    pull(ring, player);
    check(h, idle(ring) && pair.isAlive() && bank.storedExperience() == 0,
        "A missing frame block invalidates the valve before the next structure tick");
    level.setBlockAndUpdate(gate, glass);
    bank.insertExperience(bank.experienceCapacity() - 5, false);
    pull(ring, player);
    check(h, idle(ring) && pair.isAlive() && bank.storedExperience() == bank.experienceCapacity() - 5,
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
    interruptedRepair(h, cross, player, bank);
    check(h, bank.storedExperience() == 2 && cross.process().target.getDamageValue() == 5,
        "Resuming and retrying the same repair must not spend twice");
    var shell = reloadWrapped(h, cross, player);
    player.setItemInHand(MAIN_HAND, rod);
    bank.extractExperience(1, false);
    tapCocoon(h, cross, player);
    check(h, bank.storedExperience() == 1 && cross.process().target.getDamageValue() == 5
        && AnvilExperience.available(player) == 30, "Never fall back to player XP for a short bank");
    bank.insertExperience(1, false);
    level.removeBlock(core, false);
    var replacement = bank(level, core);
    replacement.insertExperience(2, false);
    tapCocoon(h, cross, player);
    check(h, replacement.storedExperience() == 2 && cross.process().target.getDamageValue() == 5
        && shell == cocoon(h, at), "Reject a replacement anvil without disturbing the finished cocoon");
    RunicLink.select(player, core).write(rod);
    tapCocoon(h, cross, player);
    check(h, shell.isRemoved() && cross.process().cocoon && cross.process().ticks == SpindlePose.DURATION
        && level.getEntitiesOfClass(SpindleCocoon.class, new AABB(at).inflate(1)).isEmpty(),
        "Lift the wrapped tool again without leaving a breakable copy on the bed");
    finish(cross, level);
    var finished = cocoon(h, at);
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    player.attack(shell);
    WorkshopArray.use(cross, player, MAIN_HAND, WorkshopPort.TARGET);
    check(h, ItemStack.matches(expected, cross.process().target) && replacement.storedExperience() == 0
        && player.getMainHandItem().isEmpty() && cross.process().cocoon,
        "Spend two XP for the final five durability and keep the result sealed against stale hits or bed clicks");
    player.attack(finished);
    check(h, finished.isRemoved() && cross.process().target.isEmpty() && !cross.process().cocoon,
        "One bare-handed punch must open the center cocoon and empty the workshop");
    player.attack(finished);
    oneDrop(h, at, expected);

    // Reuse the rune in place. Spindle's B must not carry over to the Willow.
    reframe(h, cross, 2);
    check(h, cross.design() == 0, "Rebuilding a spider as Soul Willow should select Lanternheart");
    if (front == Direction.NORTH) wrappedProbe(h, cross, player, replacement, rod);
  }

  // Diagnostic only. Record actual cover after a detour, then finish in Willow and retrieve the drill.
  private static void wrappedProbe(GameTestHelper h, WorkshopBlockEntity be, ServerPlayer player,
      AncientAnvilBlockEntity bank, ItemStack rod) {
    var level = h.getLevel();
    var at = be.getBlockPos();
    var drill = new ItemStack(ArchaeologyTableMenu.tool(1));
    drill.set(DataComponents.CUSTOM_NAME, Component.literal("Twice"));
    var repaired = drill.copy();
    drill.setDamageValue(21);
    bank.insertExperience(6, false);
    reframe(h, be, WorkshopPattern.SPINDLE);
    player.setItemInHand(MAIN_HAND, drill);
    be.use(level, player, MAIN_HAND, WorkshopPort.TARGET);
    player.setItemInHand(MAIN_HAND, rod);
    tapCocoon(h, be, player);
    finish(be, level);
    var stale = cocoon(h, at);
    tapCocoon(h, be, player);
    advance(be, level, 44);
    check(h, stale.isRemoved() && be.process().ticks == 136 && be.process().cocoon
        && ItemStack.matches(repaired, be.process().target) && bank.storedExperience() == 0,
        "Twice paid and still wrapped before detour");
    reframe(h, be, 2);
    advance(be, level, 1);
    be = WorkshopProcessTests.reload(h, be);
    check(h, be.layout() == 2 && WorkshopArray.visiblePhase(2, be.process().phase) == 0
        && be.process().ticks == 135 && be.shell() == null, "No deposit or hitbox after Willow reload");
    reframe(h, be, WorkshopPattern.SPINDLE);
    var p = be.process();
    float progress = 1F - (float)p.ticks / p.duration;
    System.out.printf("ARRAY_REPEAT elapsed=%d coverBefore=%.1f coverAfter=%.1f shell=%s%n",
        p.duration - p.ticks, SpindlePose.sample(progress, true).cover(),
        SpindlePose.sample(progress, p.cocoon).cover(), be.shell() != null);
    reframe(h, be, 2);
    advance(be, level, p.ticks - 1);
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    var hit = level.clip(new ClipContext(player.getEyePosition(), Vec3.atBottomCenterOf(at).add(0,.6,0),
        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    check(h, hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(at),
        "Reach the Willow's center from the front");
    player.gameMode.useItemOn(player, level, ItemStack.EMPTY, MAIN_HAND, hit);
    check(h, p.ticks == 1 && player.getMainHandItem().isEmpty(), "Do not retrieve early");
    advance(be, level, 1);
    player.gameMode.useItemOn(player, level, ItemStack.EMPTY, MAIN_HAND, hit);
    check(h, idle(be) && !p.cocoon && p.target.isEmpty() && ItemStack.matches(repaired, player.getMainHandItem())
        && player.getInventory().countItem(repaired.getItem()) == 1 && bank.storedExperience() == 0
        && AnvilExperience.available(player) == 30
        && level.getEntitiesOfClass(SpindleCocoon.class, new AABB(at).inflate(2)).isEmpty()
        && level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2)).isEmpty(),
        "One fully repaired drill directly from the Willow, no duplicate or extra payment");
  }

  private static void removeFrame(ServerLevel level, WorkshopBlockEntity be) {
    for (var cell : WorkshopPattern.of(WorkshopKind.ARRAY, be.layout()).cells)
      if (cell.symbol() != '@') level.removeBlock(cell.at(be.getBlockPos(), be.front()), false);
  }

  private static void placeFrame(ServerLevel level, WorkshopBlockEntity be, int layout) {
    for (var cell : WorkshopPattern.of(WorkshopKind.ARRAY, layout).cells)
      if (cell.symbol() != '@') level.setBlockAndUpdate(cell.at(be.getBlockPos(), be.front()),
          cell.state(WorkshopKind.ARRAY, be.front()));
  }

  private static void reframe(GameTestHelper h, WorkshopBlockEntity be, int layout) {
    var level = h.getLevel();
    var at = be.getBlockPos();
    removeFrame(level, be);
    int left = be.process().ticks;
    if (left > 0) {
      WorkshopBlockEntity.tick(level, at, be.getBlockState(), be);
      check(h, !be.formed() && be.process().ticks == left, "An incomplete array must pause its pulse");
    }
    placeFrame(level, be, layout);
    check(h, level.getBlockEntity(at) == be && be.refresh(level) && be.layout() == layout,
        "Rebuild the same rune as " + WorkshopPattern.arrayName(layout));
  }

  // Spend one tick in the other complete layout, then resume the original controls.
  private static void swapTick(GameTestHelper h, WorkshopBlockEntity be, ServerPlayer player,
      AncientAnvilBlockEntity bank) {
    var level = h.getLevel();
    var p = be.process();
    int original = be.layout(), left = p.ticks;
    boolean repair = original == WorkshopPattern.SPINDLE;
    int phase = repair ? 2 : 1, duration = repair ? SpindlePose.DURATION : 24;
    var target = p.target.copy();
    reframe(h, be, repair ? 2 : WorkshopPattern.SPINDLE);
    if (repair) pull(be, player);
    else tapCocoon(h, be, player);
    WorkshopBlockEntity.tick(level, be.getBlockPos(), be.getBlockState(), be);
    check(h, p.phase == phase && p.duration == duration && p.ticks == left - 1
        && WorkshopArray.visiblePhase(be.layout(), p.phase) == WorkshopProcess.IDLE
        && ItemStack.matches(target, p.target) && !p.cocoon && be.shell() == null,
        "Keep the original clock and contents without showing the other array's motion");
    if (!repair) {
      // The head is raised mid-lift on a real repair. A deposit must keep this cell at rest.
      var head = be.getBlockPos().above(2);
      var block = level.getBlockState(head);
      var plan = WorkshopPattern.of(WorkshopKind.ARRAY, be.layout());
      var cell = plan.cells.stream().filter(c -> c.at(be.getBlockPos(), be.front()).equals(head)).findFirst().orElseThrow();
      var rest = new WorkshopBounds(plan, cell, be.design()).shape(be.front());
      check(h, !rest.isEmpty() && Shapes.equal(rest, block.getShape(level, head))
          && Shapes.equal(rest, block.getCollisionShape(level, head)),
          "The empty spider's outline and collision must stay at rest during a Willow cooldown");
    }
    reframe(h, be, original);
    if (repair) tapCocoon(h, be, player);
    else pull(be, player);
    check(h, p.phase == phase && p.duration == duration && p.ticks == left - 1
        && WorkshopArray.visiblePhase(be.layout(), p.phase) == phase
        && ItemStack.matches(target, p.target) && !p.cocoon && be.shell() == null
        && bank.storedExperience() == (repair ? 2 : 6) && AnvilExperience.available(player) == 30,
        "Restore the original motion without spending or collecting XP a second time");
  }

  private static SpindleCocoon cocoon(GameTestHelper h, BlockPos at) {
    var shells = h.getLevel().getEntitiesOfClass(SpindleCocoon.class, new AABB(at).inflate(1));
    check(h, shells.size() == 1 && shells.getFirst().isPickable(), "One hittable output cocoon");
    return shells.getFirst();
  }

  private static SpindleCocoon reloadWrapped(GameTestHelper h, WorkshopBlockEntity be, ServerPlayer player) {
    var level = h.getLevel();
    var at = be.getBlockPos();
    var shell = cocoon(h, at);
    var ray = level.clip(new ClipContext(player.getEyePosition(), shell.getBoundingBox().getCenter(),
        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    check(h, ray.getType() == HitResult.Type.MISS, "The front of the cocoon must be reachable in " + be.front());
    shell.hurtServer(level, level.damageSources().generic(), 1);
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    WorkshopArray.use(be, player, MAIN_HAND, WorkshopPort.TARGET);
    var p = be.process();
    check(h, shell.isAlive() && p.cocoon && p.target.getDamageValue() == 5 && player.getMainHandItem().isEmpty(),
        "Environmental damage and an empty hand on the bed must leave a partial repair sealed");

    // Simulate an unloaded controller returning without its output entity.
    var target = p.target.copy();
    var saved = be.getUpdateTag(level.registryAccess());
    shell.discard();
    p.cocoon = false;
    p.target = ItemStack.EMPTY;
    be.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
    check(h, be.refresh(level) && p.cocoon && ItemStack.matches(target, p.target),
        "The controller alone must restore the wrapped tool including its wear and name");
    var restored = cocoon(h, at);
    be.refresh(level);
    check(h, restored == cocoon(h, at), "Checking the frame twice must not replace or double the cocoon");
    restored.discard();
    WorkshopBlockEntity.tick(level, at, be.getBlockState(), be);
    return cocoon(h, at);
  }

  private static void oneDrop(GameTestHelper h, BlockPos at, ItemStack expected) {
    var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2),
        e -> e.getItem().is(expected.getItem()));
    check(h, drops.size() == 1 && ItemStack.matches(expected, drops.getFirst().getItem()),
        "Drop exactly one tool, retaining the original name and repaired durability");
    drops.getFirst().discard();
  }

  // A saved A/C loom can start a short repair. Hollow leaves the two front rail cells free.
  private static void oldLoomRepair(GameTestHelper h, BlockPos at) {
    var level = h.getLevel();
    var front = Direction.NORTH;
    var loom = WorkshopPattern.of(WorkshopKind.ARRAY, 7);
    var be = WorkshopPattern.build(level, at, front, WorkshopKind.ARRAY, 7);
    // As in workshop_shapes, establish the older saved frame before the first player interaction.
    WorkshopPattern.of(WorkshopKind.ARRAY, be.layout()).assemble(level, at, front, false);
    var data = be.getUpdateTag(level.registryAccess());
    data.putInt("Layout", 7);
    data.putInt("Design", 0);
    be.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data));
    loom.assemble(level, at, front, true);
    check(h, be.refresh(level) && be.layout() == 7 && be.design() == 0, "Keep the intact old loom");

    var player = WorkshopProcessTests.survival(h);
    player.snapTo(at.getX() + .5, at.getY() + 1, at.getZ() - 2.5);
    var bank = bank(level, at.above(6));
    bank.insertExperience(6, false);
    var rod = new ItemStack(RunicContent.ROD.get());
    RunicLink.select(player, bank.getBlockPos()).write(rod);
    var drill = new ItemStack(ArchaeologyTableMenu.tool(1));
    drill.set(DataComponents.CUSTOM_NAME, Component.literal("Flint"));
    drill.setDamageValue(21);
    var repaired = drill.copy();
    repaired.setDamageValue(5);
    player.setItemInHand(MAIN_HAND, drill);
    be.use(level, player, MAIN_HAND, WorkshopPort.TARGET);
    check(h, player.getMainHandItem().isEmpty(), "Seat the worn drill");
    player.setItemInHand(MAIN_HAND, rod);
    pull(be, player);
    check(h, be.process().phase == 2 && be.process().ticks == 24 && be.process().duration == 24
        && WorkshopArray.motionDuration(be) == 24 && bank.storedExperience() == 2
        && ItemStack.matches(repaired, be.process().target), "Pay for an ordinary 24-tick loom repair");

    advance(be, level, 6);
    level.removeBlock(at.north(2), false);
    check(h, be.refresh(level) && be.layout() == WorkshopPattern.SPINDLE && be.design() == 1
        && level.getBlockState(at.north()).is(AncientAnvilContent.RUNESTONE.get()),
        "A single missing front rail upgrades the same controller to Spindle Hollow");
    for (int left = 18; left > 0; left--) {
      if (left == 12) be = WorkshopProcessTests.reload(h, be);
      if (left == 12 || left == 1) tapCocoon(h, be, player);
      var p = be.process();
      check(h, p.ticks == left && p.duration == 24 && p.phase == 2 && !p.cocoon && be.shell() == null
          && bank.storedExperience() == 2 && ItemStack.matches(repaired, p.target),
          "Keep the short repair's original deadline, charge and output at " + left);
      int duration = WorkshopArray.motionDuration(be);
      var pose = SpindlePose.sample(1F - (float)left / duration, p.cocoon);
      check(h, duration == SpindlePose.DURATION && Math.abs(pose.tick() - (SpindlePose.DURATION - left)) < .001F
          && pose.cover() == 1 && pose.spin() == 1440 && pose.toolY() == 18.75F,
          "Settle the paid tool at normal speed in the remaining time");
      advance(be, level, 1);
    }
    var shell = cocoon(h, at);
    check(h, idle(be) && be.process().cocoon && ItemStack.matches(repaired, be.process().target),
        "Seal the tool at the original deadline");
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    player.snapTo(at.getX() + .5, at.getY() + 1, at.getZ() - 1.5);
    player.attack(shell);
    player.attack(shell);
    check(h, shell.isRemoved() && be.process().target.isEmpty() && bank.storedExperience() == 2,
        "One paid repair, one released drill");
    oneDrop(h, at, repaired);
    bank.extractExperience(2, false);
  }

  private static void dismantle(GameTestHelper h, BlockPos at) {
    var level = h.getLevel();
    var be = WorkshopPattern.build(level, at, Direction.NORTH, WorkshopKind.ARRAY, WorkshopPattern.SPINDLE);
    var tool = new ItemStack(ArchaeologyTableMenu.tool(1));
    tool.set(DataComponents.CUSTOM_NAME, Component.literal("Flint"));
    tool.setDamageValue(5);
    be.process().target = tool.copy();
    be.process().cocoon = true;
    be.refresh(level);
    var shell = cocoon(h, at);
    level.removeBlock(at, false);
    check(h, shell.isRemoved(), "Removing the workshop must also remove its output cocoon");
    oneDrop(h, at, tool);
  }

  private static void interruptedRepair(GameTestHelper h, WorkshopBlockEntity be, ServerPlayer player,
      AncientAnvilBlockEntity bank) {
    var level = h.getLevel();
    var at = be.getBlockPos();
    var p = be.process();
    check(h, p.ticks == SpindlePose.DURATION && p.duration == p.ticks
        && WorkshopArray.motionDuration(be) == SpindlePose.DURATION, "Start a full repair cycle");
    int half = SpindlePose.DURATION / 2;
    for (int i = 0; i < half; i++) {
      if (i == half / 2 && be.front() == Direction.NORTH) swapTick(h, be, player, bank);
      else WorkshopArray.tick(be, level);
    }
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
    check(h, be.formed() && p.ticks == 1 && !p.cocoon
        && level.getEntitiesOfClass(SpindleCocoon.class, new AABB(at).inflate(1)).isEmpty(),
        "Resume the original repair after reload with no early cocoon");
    tapCocoon(h, be, player);
    WorkshopArray.tick(be, level);
    check(h, p.phase == WorkshopProcess.IDLE && p.ticks == 0 && p.cocoon, "Seal once on the last tick");
  }

  static void tapCocoon(GameTestHelper h, WorkshopBlockEntity be, ServerPlayer player) {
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

  private static boolean idle(WorkshopBlockEntity be) {
    var p = be.process();
    return p.phase == WorkshopProcess.IDLE && p.duration == 0 && p.ticks == 0;
  }

  private static void pull(WorkshopBlockEntity be, ServerPlayer player) {
    var valve = be.getBlockPos().north().west().above();
    var hit = new BlockHitResult(Vec3.atCenterOf(valve), Direction.NORTH, valve, false);
    player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), MAIN_HAND, hit);
  }

  private static void advance(WorkshopBlockEntity be, ServerLevel level, int ticks) {
    for (int n = 0; n < ticks; n++)
      WorkshopBlockEntity.tick(level, be.getBlockPos(), be.getBlockState(), be);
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
