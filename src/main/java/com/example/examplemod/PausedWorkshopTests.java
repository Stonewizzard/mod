package com.example.examplemod;

import static com.example.examplemod.WorkshopBankTests.reload;
import static com.example.examplemod.WorkshopBankTests.tick;
import static com.example.examplemod.WorkshopPort.*;
import static com.example.examplemod.WorkshopProcess.*;
import static com.example.examplemod.WorkshopProcessTests.check;
import static com.example.examplemod.WorkshopProcessTests.survival;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** Start work through the formed controller, interrupt it, then race to collect the result. */
final class PausedWorkshopTests {
  private final GameTestHelper h;
  private final ServerPlayer owner, other;
  private WorkshopBlockEntity be;

  private PausedWorkshopTests(GameTestHelper h) {
    this.h = h;
    owner = survival(h);
    other = survival(h);
    owner.giveExperiencePoints(27);
    other.giveExperiencePoints(11);
  }

  static void run(GameTestHelper h, BlockPos pos) {
    var test = new PausedWorkshopTests(h);
    test.owner.snapTo(pos.getX() + .1, pos.getY(), pos.getZ() + 3.5);
    test.other.snapTo(pos.getX() + .9, pos.getY(), pos.getZ() + 3.5);
    for (var kind : new WorkshopKind[] {WorkshopKind.STILL, WorkshopKind.TRANSFER}) {
      test.be = WorkshopPattern.build(h.getLevel(), pos, Direction.SOUTH, kind, 1);
      try {
        test.exercise(kind);
      } finally {
        h.getLevel().removeBlock(pos, false);
        for (var cell : WorkshopPattern.of(kind, 1).cells)
          h.getLevel().removeBlock(cell.at(pos, Direction.SOUTH), false);
      }
    }
  }

  private void exercise(WorkshopKind kind) {
    boolean moon = kind == WorkshopKind.STILL;
    check(h, be.formed() && be.design() == (moon ? 2 : 0), "Build " + kind);
    load(DONOR, StrengthViseTests.donor());
    if (moon) cycle(DISTILL, 80, 0, 0, 3);
    load(TARGET, StrengthViseTests.target());
    if (moon) {
      use(owner, SELECT, false); // The second roll costs two of the three measures.
      cycle(INFUSE, 60, 1, 3, 1);
    } else {
      cycle(TREAT, 50, 0, 0, 0);
      cycle(TREAT, 50, 16, 0, 0);
      var source = StrengthViseTests.target();
      var kept = ArtifactModifiers.read(be.process().target).getFirst();
      int missing = kept.id().equals(ArtifactModifiers.read(source).getFirst().id()) ? 1 : 0;
      load(DONOR, source);
      cycle(TREAT, 50, 8 + missing, 0, 0);
    }
    var result = be.process().target.copy();
    be = WorkshopProcessTests.reload(h, be);
    use(owner, TARGET, false);
    use(other, TARGET, false);
    check(h, !result.isEmpty() && ItemStack.matches(result, owner.getMainHandItem())
        && other.getMainHandItem().isEmpty() && be.process().target.isEmpty() && be.process().donor.isEmpty()
        && be.process().fluid == (moon ? 1 : 0) && paidNothing()
        && h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(be.getBlockPos()).inflate(2)).isEmpty(),
        "Collect exactly one " + kind + " result");
    owner.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
  }

  private void load(WorkshopPort port, ItemStack stack) {
    owner.setItemInHand(MAIN_HAND, stack.copy());
    use(owner, port, false);
    check(h, owner.getMainHandItem().isEmpty()
        && ItemStack.matches(stack, port == TARGET ? be.process().target : be.process().donor), "Load " + port);
  }

  private void use(ServerPlayer player, WorkshopPort port, boolean shift) {
    player.setShiftKeyDown(shift);
    be.use(h.getLevel(), player, MAIN_HAND, port);
    player.setShiftKeyDown(false);
  }

  private void cycle(int phase, int duration, int choice, int tank, int balance) {
    var level = h.getLevel();
    var port = phase == DISTILL ? DONOR : PULL;
    var target = be.process().target.copy();
    var donor = be.process().donor.copy();
    use(owner, port, false);
    use(other, port, true);
    verify(IDLE, 0, 0, choice, tank, target, donor);
    use(owner, port, true);
    // Annulment alone commits at confirmation. Save the actual random survivor.
    if (choice == 16) {
      var kept = ArtifactModifiers.read(be.process().target);
      check(h, kept.size() == 1 && ArtifactModifiers.read(target).contains(kept.getFirst())
          && ComponentWork.recovered(target).equals(ComponentWork.recovered(be.process().target))
          && ComponentWork.state(be.process().target).getIntOr("Actions", 0) == 2,
          "Annul exactly one roll without changing the survivor");
      target = be.process().target.copy();
    }
    verify(phase, duration, duration, choice, tank, target, donor);
    int left = duration / 2;
    tick(level, be, duration - left);
    var plan = WorkshopPattern.of(be.kind(), 1);
    var stone = plan.cells.stream().filter(c -> c.symbol() == '#').findFirst().orElseThrow();
    var gap = stone.at(be.getBlockPos(), be.front());
    level.removeBlock(gap, false);
    tick(level, be, 2);
    check(h, !be.formed(), "A broken frame must pause " + be.kind());
    verify(phase, duration, left, choice, tank, target, donor);
    be = (WorkshopBlockEntity) reload(h, be);
    tick(level, be, 1);
    check(h, !be.formed(), "The missing runestone stays missing after reload");
    verify(phase, duration, left, choice, tank, target, donor);
    level.setBlockAndUpdate(gap, stone.state(be.kind(), be.front()));
    tick(level, be, 1);
    check(h, be.formed() && be.layout() == 1 && be.design() == plan.buildDesign(), "Repair " + be.kind());
    use(owner, port, true);
    use(other, SELECT, false);
    use(other, donor.isEmpty() ? TARGET : DONOR, false);
    tick(level, be, left - 2);
    verify(phase, duration, 1, choice, tank, target, donor);

    // Compare with a single ordinary treatment of untouched copies, including lore and provenance.
    var expected = target.copy();
    if (phase == INFUSE) check(h, WorkshopTreatments.infuse(expected, choice), "Reference infusion");
    if (phase == TREAT && choice != 16)
      check(h, WorkshopTreatments.transfer(expected, donor.copy(), choice), "Reference transfer " + choice);
    tick(level, be, 1);
    use(owner, port, true);
    tick(level, be, 2);
    verify(IDLE, 0, 0, phase == TREAT ? 16 : 0, balance, expected, ItemStack.EMPTY);
  }

  private boolean paidNothing() {
    return AnvilExperience.available(owner) == 27 && AnvilExperience.available(other) == 11;
  }

  private void verify(int phase, int duration, int ticks, int choice, int tank, ItemStack target, ItemStack donor) {
    var p = be.process();
    check(h, p.phase == phase && p.duration == duration && p.ticks == ticks && p.choice == choice && p.fluid == tank
        && ItemStack.matches(target, p.target) && ItemStack.matches(donor, p.donor)
        && owner.getMainHandItem().isEmpty() && other.getMainHandItem().isEmpty() && paidNothing(),
        be.kind() + " choice " + choice + " expected phase " + phase + " with " + ticks + " ticks and " + tank + " measures");
  }
}
