package com.example.examplemod;

import static com.example.examplemod.WorkshopPort.*;
import static com.example.examplemod.WorkshopProcessTests.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

/** Approval is temporary, but the result must survive all three strikes and any interruption. */
final class BellProcessTests {
  private BellProcessTests() {}

  static void run(GameTestHelper h) {
    checkSwing(h);
    var level = h.getLevel();
    var room = h.absolutePos(new BlockPos(3, 14, 3));
    var pos = new BlockPos((room.getX() & ~15) + 8, room.getY(), (room.getZ() & ~15) + 8);
    var be = WorkshopPattern.build(level, pos, Direction.NORTH, WorkshopKind.BELL, 0);
    var plan = WorkshopPattern.of(WorkshopKind.BELL, 0);
    var gap = plan.cells.stream().filter(plan::addedFrame).findFirst().orElseThrow().at(pos, be.front());
    var p = be.process();
    var player = survival(h);
    var other = survival(h);
    player.giveExperiencePoints(24);
    var part = StrengthViseTests.target();
    ComponentWork.apply(ComponentStationKind.LOCKER, part, 0, player.getRandom());
    player.setItemInHand(MAIN_HAND, part.copy());
    tap(p, player, DONOR, false);
    check(h, p.donor.isEmpty() && ItemStack.matches(player.getMainHandItem(), part), "Bell has no donor intake");
    tap(p, player, TARGET, false);
    tap(p, player, SELECT, false);
    tap(p, player, PULL, true);
    String warning = tap(p, player, PULL, false);
    tap(p, other, PULL, true);
    check(h, player.getMainHandItem().isEmpty() && p.phase == WorkshopProcess.IDLE && p.choice == 16
        && ItemStack.matches(part, p.target) && warning.contains("random unlocked roll"),
        "Only the player who reviewed the annulment can confirm");
    reload(h, be);
    tap(p, player, PULL, true);
    check(h, p.phase == WorkshopProcess.IDLE && ItemStack.matches(part, p.target), "Reload expires approval");
    tap(p, player, PULL, false);
    tap(p, player, PULL, true);
    var result = p.target.copy();
    check(h, p.phase == WorkshopProcess.TREAT && p.duration == 168 && p.ticks == 168
        && ArtifactModifiers.read(result).equals(List.of(ArtifactModifiers.read(part).getFirst()))
        && ComponentWork.locked(result).equals(ComponentWork.locked(part))
        && ComponentWork.recovered(result).equals(ComponentWork.recovered(part))
        && AnvilExperience.available(player) == 24, "Confirmation removes only the unlocked roll at no XP cost");

    ring(h, be, gap, player);
    tap(p, player, PULL, false);
    tap(p, player, PULL, true);
    check(h, p.phase == WorkshopProcess.IDLE && ItemStack.matches(p.target, result), "The last locked roll is protected");
    tap(p, player, TARGET, false);
    tap(p, other, TARGET, false);
    check(h, ItemStack.matches(player.getMainHandItem(), result) && p.target.isEmpty()
        && other.getMainHandItem().isEmpty(), "Collect just one finished component");

    // With both rolls unlocked, an accidental second application would erase the last roll.
    other.setItemInHand(MAIN_HAND, StrengthViseTests.target());
    tap(p, other, TARGET, false);
    tap(p, other, PULL, false);
    tap(p, other, PULL, true);
    var committed = p.target.copy();
    tap(p, other, PULL, false);
    tap(p, other, PULL, true);
    level.destroyBlock(gap, true);
    var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2),
        e -> e.getItem().is(committed.getItem()));
    check(h, ArtifactModifiers.read(committed).size() == 1 && level.getBlockEntity(pos) == null
        && drops.size() == 1 && ItemStack.matches(committed, drops.getFirst().getItem()),
        "Breaking the ringing bell returns the committed result exactly once");
    drops.getFirst().discard();
    contestedStump(h, pos);
  }

  private static void contestedStump(GameTestHelper h, BlockPos pos) {
    var level = h.getLevel();
    var be = WorkshopPattern.build(level, pos, Direction.SOUTH, WorkshopKind.BELL, 0);
    var first = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "BellFirst"));
    var second = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "BellSecond"));
    first.setGameMode(GameType.SURVIVAL);
    second.setGameMode(GameType.SURVIVAL);
    var part = StrengthViseTests.target();
    first.setItemInHand(MAIN_HAND, part.copy());
    click(h, be, first, TARGET, false);
    click(h, be, first, PULL, false);

    // The same stack still matches the preview byte for byte. Lifting it must revoke approval.
    click(h, be, second, TARGET, false);
    check(h, be.process().target.isEmpty() && ItemStack.matches(second.getMainHandItem(), part),
        "Lift the reviewed part from the shared stump");
    click(h, be, second, TARGET, false);
    click(h, be, first, PULL, true);
    check(h, be.process().phase == WorkshopProcess.IDLE && ItemStack.matches(be.process().target, part),
        "Replacing an identical part requires fresh approval");
    click(h, be, first, PULL, false);
    click(h, be, second, PULL, true);
    check(h, be.process().phase == WorkshopProcess.IDLE, "Only the reviewer may confirm");
    click(h, be, first, PULL, true);
    var committed = be.process().target.copy();
    check(h, be.process().ticks == 168 && ArtifactModifiers.read(committed).size() == 1
        && ComponentWork.state(committed).getIntOr("Actions", 0) == 1, "Commit one annulment");

    for (int i = 0; i < 167; i++) WorkshopBlockEntity.tick(level, pos, be.getBlockState(), be);
    be = WorkshopProcessTests.reload(h, be);
    click(h, be, second, TARGET, false);
    click(h, be, second, PULL, false);
    click(h, be, second, PULL, true);
    check(h, be.process().ticks == 1 && be.process().phase == WorkshopProcess.TREAT
        && second.getMainHandItem().isEmpty() && ItemStack.matches(be.process().target, committed),
        "Reload with one tick left must prevent early collection or another annulment");
    WorkshopBlockEntity.tick(level, pos, be.getBlockState(), be);
    click(h, be, second, TARGET, false);
    click(h, be, first, TARGET, false);
    check(h, be.process().target.isEmpty() && ItemStack.matches(second.getMainHandItem(), committed)
        && first.getMainHandItem().isEmpty(), "Only the first pickup gets the committed part");
    check(h, level.destroyBlock(pos, true) && level.getBlockEntity(pos) == null
        && first.getInventory().countItem(part.getItem()) == 0
        && second.getInventory().countItem(part.getItem()) == 1
        && level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2),
            e -> e.getItem().is(part.getItem())).isEmpty(), "No extra part on teardown");
  }

  // Use the same ground positions and view angles as the native Bell route.
  private static void click(GameTestHelper h, WorkshopBlockEntity be, ServerPlayer player,
      WorkshopPort port, boolean confirm) {
    var pos = be.getBlockPos();
    boolean stump = port == TARGET;
    player.snapTo(pos.getX() + .5 + (stump ? 0 : 44./16), pos.getY(), pos.getZ() + .5 + 3.4,
        180, stump ? 27 : -9);
    player.setShiftKeyDown(confirm);
    player.setPose(confirm ? Pose.CROUCHING : Pose.STANDING);
    var eye = player.getEyePosition();
    var end = eye.add(player.getLookAngle().scale(player.blockInteractionRange()));
    var hit = h.getLevel().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    check(h, hit.getType() == HitResult.Type.BLOCK && WorkshopTests.aimedControl(be, hit) == port,
        "Reach " + port + " while " + player.getPose() + ", got " + hit);
    check(h, player.gameMode.useItemOn(player, h.getLevel(), player.getMainHandItem(), MAIN_HAND, hit)
        .consumesAction(), "Route the click through " + hit.getBlockPos());
    player.setShiftKeyDown(false);
    player.setPose(Pose.STANDING);
  }

  // Sample between server ticks too. The square lower weight used to clip the
  // underside before the shoulder reached the wall, even on a correct strike.
  private static void checkSwing(GameTestHelper h) {
    var contacts = new ArrayList<Integer>();
    boolean touching = false;
    int samples = WorkshopProcess.BELL_TICKS * 8;
    for (int i = 0; i <= samples; i++) {
      var pose = BellMotion.sample((float)i / samples);
      double a = Math.toRadians(Math.abs(pose.relative()));
      double reach = BellModel.SHOULDER * Math.cos(a)
          + (BellMotion.SUSPENSION - BellModel.STRIKE_Y) * Math.sin(a);
      double top = BellMotion.SUSPENSION + BellModel.WEIGHT_RADIUS * Math.sin(a)
          - (BellMotion.SUSPENSION - BellModel.WEIGHT_TOP) * Math.cos(a);
      double gap = BellModel.THROAT - reach;
      check(h, gap > -.0001 && top < BellModel.LIP, "Clapper penetrates the lip at " + pose.time());
      if (gap < .0001 && !touching) {
        int tick = Math.round(pose.time() * 20);
        contacts.add(pose.relative() > 0 ? tick : -tick);
      }
      touching = gap < .0001;
    }
    var rest = BellMotion.sample(1);
    check(h, contacts.equals(List.of(61, -78, 95)) && rest.angle() == 0 && rest.relative() == 0,
        "Near, far, near then settle, got " + contacts);
  }

  private static void reload(GameTestHelper h, WorkshopBlockEntity be) {
    var access = h.getLevel().registryAccess();
    be.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, access, be.getUpdateTag(access)));
  }

  private static void ring(GameTestHelper h, WorkshopBlockEntity be, BlockPos gap, ServerPlayer player) {
    var level = h.getLevel();
    var pos = be.getBlockPos();
    var p = be.process();
    record Strike(int tick, float volume) {}
    var heard = new ArrayList<Strike>();
    Consumer<PlayLevelSoundEvent> listener = event -> {
      if (event.getLevel() != level || event.getSound() == null || event.getSound().value() != SoundEvents.BELL_BLOCK)
        return;
      check(h, event.getSource() == SoundSource.BLOCKS && event.getNewPitch() == .772F, "Bell strike pitch");
      heard.add(new Strike(168 - p.ticks, event.getNewVolume()));
    };
    NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.class, listener);
    try {
      for (int step = 1; step <= 168; step++) {
        WorkshopBlockEntity.tick(level, pos, be.getBlockState(), be);
        if (step == 61) {
          level.setBlockAndUpdate(gap, Blocks.BARREL.defaultBlockState());
          var barrel = level.getBlockEntity(gap);
          reload(h, be);
          WorkshopBlockEntity.tick(level, pos, be.getBlockState(), be);
          check(h, !be.formed() && p.ticks == 107 && barrel != null && level.getBlockEntity(gap) == barrel,
              "Obstruction pauses the saved bell without replaying the first strike");
          level.removeBlock(gap, false);
        }
        if (step == 167) {
          tap(p, player, TARGET, false);
          check(h, p.ticks == 1 && player.getMainHandItem().isEmpty(), "Wait for the stump to settle");
        }
      }
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    check(h, be.formed() && p.phase == WorkshopProcess.IDLE && heard.equals(List.of(
        new Strike(61, .90F), new Strike(78, .57F), new Strike(95, .32F))), "Expected three fading strikes, heard " + heard);
  }
}
