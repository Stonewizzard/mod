package com.example.examplemod;

import static com.example.examplemod.WorkshopBankTests.reload;
import static com.example.examplemod.WorkshopBankTests.tick;
import static com.example.examplemod.WorkshopPort.*;
import static com.example.examplemod.WorkshopProcess.*;
import static com.example.examplemod.WorkshopProcessTests.check;
import static com.example.examplemod.WorkshopProcessTests.survival;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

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
    for (var kind : new WorkshopKind[] {WorkshopKind.STILL, WorkshopKind.TRANSFER,
        WorkshopKind.BATH, WorkshopKind.UNVEILER}) {
      test.be = WorkshopPattern.build(h.getLevel(), pos, Direction.SOUTH, kind, 1);
      try {
        test.exercise(kind);
      } finally {
        h.getLevel().removeBlock(pos, false);
        // Clear the Weir's source water too, without sending it into nearby test fixtures.
        for (var cell : WorkshopPattern.of(kind, 1).cells)
          h.getLevel().setBlock(cell.at(pos, Direction.SOUTH), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
      }
    }
  }

  private void exercise(WorkshopKind kind) {
    boolean moon = kind == WorkshopKind.STILL;
    check(h, be.formed() && be.design() == WorkshopPattern.of(kind, 1).buildDesign(), "Build " + kind);
    if (kind == WorkshopKind.BATH) {
      load(TARGET, StrengthViseTests.target());
      cycle(TREAT, 50, 0, 0, 0);
    } else if (kind == WorkshopKind.UNVEILER) {
      var part = ComponentWorkTests.ancient(ArtifactProfile.Find.PICKAXE_LEFT, 4);
      load(TARGET, part);
      use(owner, SELECT, false);
      cycle(TREAT, 50, 1, 0, 0);
      cycle(TREAT, 50, 8, 0, 0);
      collect(0);
      // Reverse the order on a fresh part. Only a visible roll can be locked.
      load(TARGET, part);
      for (int i = 0; i < 3; i++) use(owner, SELECT, false);
      int lock = be.process().choice;
      check(h, lock >= 8, "Select a lock before revealing");
      cycle(TREAT, 50, lock, 0, 0);
      cycle(TREAT, 50, 0, 0, 0);
    } else {
      pour(moon);
    }
    collect(moon ? 1 : 0);
  }

  private void collect(int balance) {
    var result = be.process().target.copy();
    be = WorkshopProcessTests.reload(h, be);
    use(owner, TARGET, false);
    use(other, TARGET, false);
    check(h, !result.isEmpty() && ItemStack.matches(result, owner.getMainHandItem())
        && other.getMainHandItem().isEmpty() && be.process().target.isEmpty() && be.process().donor.isEmpty()
        && be.process().fluid == balance && paidNothing()
        && h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(be.getBlockPos()).inflate(2)).isEmpty(),
        "Collect exactly one " + be.kind() + " result");
    owner.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
  }

  private void pour(boolean moon) {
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
      // An idle choice from 6.2.1 is not a paid job. It must no longer appear in the Forge.
      be.process().choice = 8 + missing;
      be = WorkshopProcessTests.reload(h, be);
      check(h, be.process().choice == 0 && be.process().phase == IDLE, "Forget an idle Forge extraction");
      cycle(TREAT, 50, 8 + missing, 0, 0);
    }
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

  private record Cue(SoundEvent sound, int left, float volume, float pitch) {}

  private void cycle(int phase, int duration, int choice, int tank, int balance) {
    // Pause on both sides of the first contact, at the original midpoint and
    // one tick before completion. Exercise the quiet annulment at the same stops.
    var stops = switch (be.kind()) {
      case STILL -> phase == DISTILL ? List.of(62, 61, 40, 1) : List.of(30, 23, 22, 1);
      case BATH -> List.of(31, 30, 25, 1);
      case UNVEILER -> choice < 8 ? List.of(29, 28, 25, 1) : List.of(25, 22, 21, 1);
      default -> List.of(25, 22, 21, 1);
    };
    var center = Vec3.atCenterOf(be.getBlockPos());
    var hearth = center.relative(be.front().getCounterClockWise(), 4).add(0, 2, 0);
    var heard = new ArrayList<Cue>();
    var formed = new ArrayList<Integer>();
    Consumer<PlayLevelSoundEvent.AtPosition> listener = event -> {
      if (event.getLevel() != h.getLevel() || event.getSound() == null) return;
      var sound = event.getSound().value();
      if (sound == SoundEvents.CHAIN_HIT || sound == SoundEvents.ANVIL_LAND) {
        // Ignore chain clinks from control clicks at the rune.
        if (!event.getPosition().equals(hearth)) return;
      } else if (sound == SoundEvents.BUCKET_EMPTY || sound == SoundEvents.CHISELED_BOOKSHELF_INSERT) {
        if (event.getPosition().distanceToSqr(center) > 2) return;
        var origin = Vec3.atBottomCenterOf(be.getBlockPos());
        var source = sound == SoundEvents.BUCKET_EMPTY ? origin.add(0, 17/16., 0)
            : origin.relative(be.front().getCounterClockWise(), 1).add(0, 19.072/16, 0);
        check(h, event.getPosition().distanceToSqr(source) < 1e-10, "Contact sound missed its source");
      } else if (sound == SoundEvents.POINTED_DRIPSTONE_DRIP_WATER || sound == SoundEvents.HEAVY_CORE_PLACE
          || sound == SoundEvents.AMETHYST_BLOCK_CHIME) {
        if (event.getPosition().distanceToSqr(center) > 2) return;
      } else return;
      check(h, be.formed() && event.getSource() == SoundSource.BLOCKS,
          "Sound outside a formed workshop or on the wrong channel");
      // The block entity is replaced at each stop. Read the current clock.
      int left = be.process().ticks;
      if (sound == SoundEvents.AMETHYST_BLOCK_CHIME && event.getNewVolume() == .65F
          && event.getNewPitch() == 1.15F) formed.add(left);
      else heard.add(new Cue(sound, left, event.getNewVolume(), event.getNewPitch()));
    };
    NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.AtPosition.class, listener);
    try {
      operate(phase, duration, choice, tank, balance, stops);
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }

    var expected = new ArrayList<Cue>();
    if (phase == DISTILL) {
      expected.add(new Cue(SoundEvents.CHAIN_HIT, 61, .65F, .72F));
      expected.add(new Cue(SoundEvents.ANVIL_LAND, 55, .32F, .65F));
      expected.add(new Cue(SoundEvents.CHAIN_HIT, 30, .65F, .72F));
    } else if (phase == INFUSE) {
      expected.add(new Cue(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 22, .45F, 1.2F));
      expected.add(new Cue(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 15, .45F, 1.2F));
    } else if (be.kind() == WorkshopKind.BATH) {
      expected.add(new Cue(SoundEvents.BUCKET_EMPTY, 30, .038F, 1.16F));
    } else if (be.kind() == WorkshopKind.UNVEILER) {
      expected.add(new Cue(SoundEvents.CHISELED_BOOKSHELF_INSERT, choice < 8 ? 28 : 21, .046F, 1.08F));
    } else if (choice != 16) {
      expected.add(new Cue(SoundEvents.HEAVY_CORE_PLACE, 21, .14F, 1.10F));
      expected.add(new Cue(SoundEvents.HEAVY_CORE_PLACE, 12, .17F, .96F));
    }
    // On the last repair tick, reassembly sounds at one left and completion at zero.
    expected.add(new Cue(SoundEvents.AMETHYST_BLOCK_CHIME, 0, .8F, 1.15F));
    check(h, formed.equals(stops) && heard.equals(expected),
        be.kind() + " choice " + choice + " reformed at " + formed + ", heard " + heard + ", expected " + expected);
  }

  private void operate(int phase, int duration, int choice, int tank, int balance, List<Integer> stops) {
    var level = h.getLevel();
    var port = phase == DISTILL ? DONOR : PULL;
    var target = be.process().target.copy();
    var donor = be.process().donor.copy();
    if (be.kind() == WorkshopKind.TRANSFER && phase == TREAT && choice >= 8 && choice < 16) {
      // Only an already-confirmed 6.2.1 extraction can still run on a Forge.
      var p = be.process();
      p.phase = TREAT;
      p.duration = p.ticks = duration;
      p.choice = choice;
      be = WorkshopProcessTests.reload(h, be);
    } else {
      use(owner, port, false);
      use(other, port, true);
      verify(IDLE, 0, 0, choice, tank, target, donor);
      use(owner, port, true);
    }
    // The bath, Archive and annulment all commit once at confirmation.
    if (be.kind() == WorkshopKind.BATH || be.kind() == WorkshopKind.UNVEILER) {
      var action = be.kind() == WorkshopKind.BATH ? ComponentStationKind.RESTORER
          : choice < 8 ? ComponentStationKind.UNVEILER : ComponentStationKind.LOCKER;
      check(h, ComponentWork.apply(action, target, choice % 8, owner.getRandom()), "Reference " + action);
    } else if (choice == 16) {
      var kept = ArtifactModifiers.read(be.process().target);
      check(h, kept.size() == 1 && ArtifactModifiers.read(target).contains(kept.getFirst())
          && ComponentWork.recovered(target).equals(ComponentWork.recovered(be.process().target))
          && ComponentWork.state(be.process().target).getIntOr("Actions", 0) == 2,
          "Annul exactly one roll without changing the survivor");
      target = be.process().target.copy();
    }
    verify(phase, duration, duration, choice, tank, target, donor);
    int remaining = duration;
    for (int left : stops) {
      tick(level, be, remaining - left);
      verify(phase, duration, left, choice, tank, target, donor);
      interrupt(phase, duration, left, choice, tank, target, donor);
      remaining = left - 1;
      if (left == duration / 2) {
        use(owner, port, true);
        use(other, SELECT, false);
        use(other, donor.isEmpty() ? TARGET : DONOR, false);
      }
    }

    // Compare with a single ordinary treatment of untouched copies, including lore and provenance.
    var expected = target.copy();
    if (phase == INFUSE) check(h, WorkshopTreatments.infuse(expected, choice), "Reference infusion");
    if (be.kind() == WorkshopKind.TRANSFER && choice != 16)
      check(h, WorkshopTreatments.transfer(expected, donor.copy(), choice), "Reference transfer " + choice);
    int next = be.kind() == WorkshopKind.TRANSFER ? 16
        : be.kind() == WorkshopKind.UNVEILER && ComponentWork.locked(expected).isEmpty() ? 8 : 0;
    verify(IDLE, 0, 0, next, balance, expected, ItemStack.EMPTY);
    use(owner, port, true);
    tick(level, be, 2);
    verify(IDLE, 0, 0, next, balance, expected, ItemStack.EMPTY);
  }

  private void interrupt(int phase, int duration, int left, int choice, int tank, ItemStack target, ItemStack donor) {
    var level = h.getLevel();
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
