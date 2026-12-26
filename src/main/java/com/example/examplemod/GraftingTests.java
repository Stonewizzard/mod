package com.example.examplemod;

import static com.example.examplemod.WorkshopBankTests.tick;
import static com.example.examplemod.WorkshopKind.GRAFTING;
import static com.example.examplemod.WorkshopPort.*;
import static com.example.examplemod.WorkshopProcess.*;
import static com.example.examplemod.WorkshopProcessTests.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;

public final class GraftingTests {
  private GraftingTests() {}

  // A recovered tip with a third trait leaves both rolls of the same donor available.
  public static ItemStack target() {
    var tip = StrengthViseTests.target();
    var root = tip.get(DataComponents.CUSTOM_DATA).copyTag();
    var aquatic = new ArtifactModifiers.Roll(PickaxeTrait.AQUATIC.id, .39, .8, ModifierScaling.B, "t3", 3);
    root.put(ArtifactModifiers.KEY, ArtifactModifiers.writeRolls(
        root.getCompoundOrEmpty(ArtifactModifiers.KEY), List.of(aquatic)));
    tip.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    ArtifactQuality.showRecoveredScore(tip);
    return tip;
  }

  static void controls(GameTestHelper h, WorkshopBlockEntity be, WorkshopPattern plan) {
    var level = h.getLevel();
    var front = be.front();
    var origin = be.getBlockPos();
    var base = Vec3.atBottomCenterOf(origin).relative(front.getCounterClockWise(), GraftingModel.CENTER_X/16.);
    var feet = base.relative(front, 60./16);
    var player = survival(h);
    player.snapTo(feet.x, feet.y, feet.z);
    var eye = player.getEyePosition();
    for (var port : List.of(DONOR, TARGET, SELECT, PULL)) {
      boolean left = port == DONOR || port == SELECT;
      boolean key = port == SELECT || port == PULL;
      var point = base.relative(front.getCounterClockWise(), (left ? -31 : 31)/16.)
          .relative(front, (key ? 22 : 13)/16.).add(0, (key ? 9 : 18)/16., 0);
      var hit = level.clip(new ClipContext(eye, eye.add(point.subtract(eye).normalize().scale(4.5)),
          ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
      check(h, hit.getType() == HitResult.Type.BLOCK && WorkshopTests.aimedControl(be, hit) == port
          && plan.cells.stream().anyMatch(c -> c.at(origin, front).equals(hit.getBlockPos())
              && WorkshopControls.hasControl(plan, c)), "Unreachable Engine " + port + " " + front + " " + hit);
    }
    var opening = level.clip(new ClipContext(eye, base.add(0, 1, 0),
        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    check(h, opening.getType() == HitResult.Type.MISS, "Clear space between rails " + front);
    level.destroyBlock(origin.relative(front).relative(front.getCounterClockWise(), 2), true);
    for (var c : plan.cells)
      check(h, level.getBlockState(c.at(origin, front)).isAir(), "Engine dismantle " + front + " " + c);
  }

  static void run(GameTestHelper h, BlockPos pos) {
    var level = h.getLevel();
    var owner = survival(h);
    var other = survival(h);
    owner.snapTo(pos.getX() + .1, pos.getY(), pos.getZ() + 3.5);
    other.snapTo(pos.getX() + .9, pos.getY(), pos.getZ() + 3.5);
    owner.giveExperiencePoints(27);
    var tip = target();
    var bridge = StrengthViseTests.donor();
    var locked = bridge.copy();
    ComponentWork.apply(ComponentStationKind.LOCKER, locked, 0, owner.getRandom());
    check(h, WorkshopTreatments.options(GRAFTING, tip, ItemStack.EMPTY).isEmpty()
        && WorkshopTreatments.options(GRAFTING, StrengthViseTests.target(), bridge).isEmpty()
        && WorkshopTreatments.options(GRAFTING, tip, locked).isEmpty(),
        "No annulment, upgrades or locked donors at the Grafting Engine");
    // An incompatible saved forge code must also be rejected at commit, after the menu is gone.
    var invalid = new WorkshopProcess(GRAFTING);
    invalid.target = StrengthViseTests.target();
    invalid.donor = bridge.copy();
    invalid.phase = TREAT;
    invalid.duration = 50;
    invalid.ticks = 1;
    invalid.choice = 0;
    invalid.tick(level, pos);
    check(h, ItemStack.matches(invalid.target, StrengthViseTests.target()) && ItemStack.matches(invalid.donor, bridge),
        "Never consume a donor for an upgrade code");

    var be = WorkshopPattern.build(level, pos, Direction.SOUTH, GRAFTING, 0);
    try {
      owner.setItemInHand(MAIN_HAND, tip.copy());
      use(be, owner, TARGET, false);
      owner.setItemInHand(MAIN_HAND, bridge.copy());
      use(be, owner, DONOR, false);
      check(h, be.formed() && owner.getMainHandItem().isEmpty() && be.process().choice == 8
          && ItemStack.matches(be.process().target, tip) && ItemStack.matches(be.process().donor, bridge),
          "Offer Mining Speed first");
      use(be, owner, PULL, false);
      use(be, owner, SELECT, false);
      use(be, owner, PULL, true);
      check(h, be.process().choice == 9 && be.process().phase == IDLE, "Selecting Fortune expires the speed preview");
      use(be, owner, PULL, false);
      use(be, other, PULL, true);
      check(h, be.process().phase == IDLE, "Only the reviewer can confirm extraction");
      be = reload(h, be);
      use(be, owner, PULL, true);
      check(h, be.process().phase == IDLE, "A saved selection needs fresh approval");
      use(be, owner, PULL, false);
      use(be, owner, PULL, true);
      check(h, be.process().phase == TREAT && be.process().ticks == 50, "Start one 50-tick extraction");

      tick(level, be, 20);
      var plan = WorkshopPattern.of(GRAFTING, 0);
      var gap = plan.cells.stream().filter(plan::addedFrame).findFirst().orElseThrow().at(pos, be.front());
      level.setBlockAndUpdate(gap, Blocks.BARREL.defaultBlockState());
      var barrel = level.getBlockEntity(gap);
      tick(level, be, 2);
      be = (WorkshopBlockEntity) WorkshopBankTests.reload(h, be);
      tick(level, be, 2);
      check(h, !be.formed() && be.process().ticks == 30 && barrel != null && level.getBlockEntity(gap) == barrel,
          "Preserve the obstruction and pause across reload");
      level.removeBlock(gap, false);
      tick(level, be, 29);
      be = reload(h, be);
      use(be, owner, PULL, true);
      use(be, other, SELECT, false);
      use(be, other, DONOR, false);
      use(be, owner, TARGET, false);
      var p = be.process();
      check(h, p.ticks == 1 && p.choice == 9 && ItemStack.matches(p.target, tip) && ItemStack.matches(p.donor, bridge)
          && owner.getMainHandItem().isEmpty() && other.getMainHandItem().isEmpty(),
          "Keep both inputs and the chosen roll through the last working tick");

      for (int i = 0; i < 36; i++) owner.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
      tick(level, be, 1);
      var result = p.target.copy();
      var fortune = ArtifactModifiers.read(bridge).get(1).withQuality(.8);
      check(h, p.phase == IDLE && p.donor.isEmpty() && ComponentWork.state(result).getIntOr("Actions", 0) == 1
          && ArtifactModifiers.read(result).equals(List.of(ArtifactModifiers.read(tip).getFirst(), fortune))
          && ComponentWork.recovered(result).equals(ComponentWork.recovered(tip)) && AnvilExperience.available(owner) == 27,
          "Spend the bridge once and add only Fortune at the tip's quality");
      use(be, owner, TARGET, false);
      check(h, ItemStack.matches(result, p.target) && owner.getMainHandItem().is(Items.STONE)
          && owner.getMainHandItem().getCount() == 64, "Leave the output seated with a full inventory");
      be = reload(h, be);
      owner.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      use(be, owner, TARGET, false);
      use(be, other, TARGET, false);
      check(h, ItemStack.matches(result, owner.getMainHandItem()) && other.getMainHandItem().isEmpty()
          && be.process().target.isEmpty() && be.process().donor.isEmpty()
          && level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).isEmpty(),
          "Only the first empty hand can claim the finished tip");

      // The next operator starts with fresh inputs and takes the other roll.
      other.setItemInHand(MAIN_HAND, bridge.copy());
      use(be, other, DONOR, false);
      other.setItemInHand(MAIN_HAND, tip.copy());
      use(be, other, TARGET, false);
      use(be, other, PULL, false);
      use(be, other, PULL, true);
      tick(level, be, 50);
      use(be, other, TARGET, false);
      var speed = ArtifactModifiers.read(bridge).getFirst().withQuality(.8);
      check(h, be.process().target.isEmpty() && be.process().donor.isEmpty()
          && ArtifactModifiers.read(other.getMainHandItem()).equals(List.of(ArtifactModifiers.read(tip).getFirst(), speed)),
          "A fresh batch can transfer Mining Speed without retaining the previous choice");

      // Dismantling before the last tick must return the original pair, with no hidden result.
      owner.setItemInHand(MAIN_HAND, tip.copy());
      use(be, owner, TARGET, false);
      owner.setItemInHand(MAIN_HAND, bridge.copy());
      use(be, owner, DONOR, false);
      use(be, owner, PULL, false);
      use(be, owner, PULL, true);
      tick(level, be, 49);
      check(h, be.process().ticks == 1, "Dismantle during extraction");
      level.destroyBlock(pos.south().east(2), true);
      var dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
      check(h, level.isEmptyBlock(pos) && dropped.size() == 2
          && dropped.stream().anyMatch(e -> ItemStack.matches(e.getItem(), tip))
          && dropped.stream().anyMatch(e -> ItemStack.matches(e.getItem(), bridge)),
          "Breaking a running Engine returns exactly the two original parts");
      dropped.forEach(ItemEntity::discard);
    } finally {
      level.removeBlock(pos, false);
    }
  }

  private static void use(WorkshopBlockEntity be, ServerPlayer player, WorkshopPort port, boolean confirm) {
    player.setShiftKeyDown(confirm);
    be.use(player.level(), player, MAIN_HAND, port);
    player.setShiftKeyDown(false);
  }
}
