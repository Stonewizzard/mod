package com.example.examplemod;

import static com.example.examplemod.WorkshopBankTests.tick;
import static com.example.examplemod.WorkshopKind.GRAFTING;
import static com.example.examplemod.WorkshopPort.*;
import static com.example.examplemod.WorkshopProcess.*;
import static com.example.examplemod.WorkshopProcessTests.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.authlib.GameProfile;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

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

  // Reciprocal utility fixtures from #162. The shared Reinforced roll is upgrade-only.
  public static ItemStack utility(ArtifactProfile.Find part, boolean donor) {
    if (donor) return StrengthViseTests.piece(part, 70,
        new ArtifactModifiers.Roll(PickaxeTrait.DURABILITY.id, .32, .7, ModifierScaling.D, "t3", 3),
        new ArtifactModifiers.Roll(PickaxeTrait.MENDING_BOOST.id, .55, .7, ModifierScaling.S, "t2", 2));
    return StrengthViseTests.piece(part, 80,
        new ArtifactModifiers.Roll(PickaxeTrait.DURABILITY.id, .08, .8, ModifierScaling.A, "t5", 5));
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
    if (!plan.rune().standalone()) return;
    level.destroyBlock(origin.relative(front).relative(front.getCounterClockWise(), 2), true);
    for (var c : plan.cells)
      check(h, level.getBlockState(c.at(origin, front)).isAir(), "Engine dismantle " + front + " " + c);
  }

  static void run(GameTestHelper h, BlockPos pos) {
    buildInSurvival(h, pos);
    resumeForge(h, pos, 0);
    resumeForge(h, pos, 1);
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
      for (int foreign : new int[] {MELT, QUENCH}) {
        be.process().phase = foreign;
        be.process().duration = be.process().ticks = 50;
        be = reload(h, be);
        tick(level, be, 1);
        use(be, owner, DONOR, false);
        check(h, be.process().phase == IDLE && be.process().ticks == 0 && be.process().duration == 0
            && ItemStack.matches(be.process().target, tip) && be.process().donor.isEmpty()
            && ItemStack.matches(owner.getMainHandItem(), bridge),
            "A foreign valve phase must not trap either part in a saved Engine");
        use(be, owner, DONOR, false);
      }
      use(be, owner, PULL, false);
      use(be, other, DONOR, false);
      check(h, ItemStack.matches(bridge, other.getMainHandItem()) && be.process().donor.isEmpty(),
          "A second player can withdraw the bridge before confirmation");
      use(be, other, DONOR, false);
      use(be, owner, PULL, true);
      check(h, be.process().phase == IDLE && be.process().choice == 8 && ItemStack.matches(be.process().donor, bridge),
          "Returning the identical bridge still expires the original approval");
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
      use(be, other, TARGET, false);
      use(be, owner, TARGET, false);
      check(h, ItemStack.matches(result, other.getMainHandItem()) && owner.getMainHandItem().isEmpty()
          && be.process().target.isEmpty() && be.process().donor.isEmpty()
          && level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).isEmpty(),
          "A second player can claim the tip once, even after reload");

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
      var edge = pos.south().east(2);
      for (var at : List.of(edge, pos)) {
        var denied = new BreakBlockEvent(level, at, level.getBlockState(at), owner);
        // Model a protection boundary without moving the shared world's border.
        var protectedCell = at.equals(edge) ? pos : edge;
        WorkshopFrameBlock.checkDismantle(denied, level, cell -> !cell.equals(protectedCell));
        check(h, denied.isCanceled() && denied.shouldNotifyClient() && level.getBlockEntity(pos) == be
            && be.process().ticks == 1 && ItemStack.matches(be.process().target, tip)
            && ItemStack.matches(be.process().donor, bridge)
            && level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).isEmpty(),
            "An accessible block cannot dismantle a protected station");
      }
      check(h, owner.gameMode.destroyBlock(edge), "Allow mining an unprotected Engine frame");
      var dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
      check(h, level.isEmptyBlock(pos) && dropped.size() == 2
          && dropped.stream().anyMatch(e -> ItemStack.matches(e.getItem(), tip))
          && dropped.stream().anyMatch(e -> ItemStack.matches(e.getItem(), bridge)),
          "Breaking a running Engine returns exactly the two original parts");
      dropped.forEach(ItemEntity::discard);
      mineController(h, pos, tip, bridge, result);
    } finally {
      level.removeBlock(pos, false);
    }
  }

  private static Map<Item, Integer> materials(WorkshopPattern plan) {
    var kit = new HashMap<Item, Integer>();
    for (var c : plan.cells) if (c.symbol() != '_')
      kit.merge(c.state(plan.rune(), Direction.SOUTH).getBlock().asItem(), 1, Integer::sum);
    return kit;
  }

  // Use normal block items and mine the whole kit back. No builder or block-entity data.
  private static void buildInSurvival(GameTestHelper h, BlockPos pos) {
    var level = h.getLevel();
    var plan = WorkshopPattern.of(GRAFTING, WorkshopPattern.ENGINE);
    var forge = WorkshopPattern.of(WorkshopKind.TRANSFER, 1);
    var kit = materials(forge);
    check(h, kit.equals(materials(plan)) && kit.values().stream().mapToInt(i -> i).sum() == 70,
        "The Engine must use exactly one Cinderstamp kit");
    var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "EngineBuilder"));
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()+3.5, 180, 25);
    for (var c : plan.cells) {
      var at = c.at(pos, Direction.SOUTH);
      if (c.y() == 0) level.setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
      if (c.symbol() == '_') continue;
      var state = c.state(plan.rune(), Direction.SOUTH);
      var face = Direction.UP;
      if (level.isEmptyBlock(at.below()))
        face = !level.isEmptyBlock(at.west()) ? Direction.EAST : Direction.NORTH;
      var support = at.relative(face.getOpposite());
      check(h, !level.isEmptyBlock(support), "Missing support for " + c);
      var hit = new BlockHitResult(Vec3.atCenterOf(support).relative(face, .5), face, support, false);
      var item = new ItemStack(state.getBlock());
      player.setItemInHand(MAIN_HAND, item);
      player.setShiftKeyDown(true);
      player.gameMode.useItemOn(player, level, item, MAIN_HAND, hit);
      player.setShiftKeyDown(false);
      check(h, player.getMainHandItem().isEmpty() && level.getBlockState(at) == state, "Survival placement " + c);
      if (c.symbol() == '@') {
        var rune = (WorkshopBlockEntity) level.getBlockEntity(pos);
        var tap = new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.SOUTH, .5), Direction.SOUTH, pos, false);
        player.setShiftKeyDown(true);
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), MAIN_HAND, tap);
        check(h, !rune.formed() && rune.plan() == plan, "Sneak-use the rune for Engine building hints");
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), MAIN_HAND, tap);
        player.setShiftKeyDown(false);
        check(h, rune.plan() == forge, "Switch back to the Forge hint before automatic recognition");
      }
    }
    var be = (WorkshopBlockEntity) level.getBlockEntity(pos);
    var tip = target();
    var bridge = StrengthViseTests.donor();
    player.setItemInHand(MAIN_HAND, tip.copy());
    use(be, player, TARGET, false);
    check(h, be.formed() && be.plan() == plan && be.kind() == GRAFTING && be.process().target.isEmpty()
        && ItemStack.matches(player.getMainHandItem(), tip), "Recognize the Engine without loading through the rune");
    use(be, player, TARGET, false);
    player.setItemInHand(MAIN_HAND, bridge.copy());
    use(be, player, DONOR, false);
    use(be, player, SELECT, false);
    use(be, player, PULL, false);
    use(be, player, PULL, true);
    tick(level, be, 17);
    var foot = pos.south().east(2);
    check(h, player.gameMode.destroyBlock(foot) && !be.refresh(level) && level.getBlockEntity(pos) == be,
        "Mining the base must expose the rune and pause the job");
    be = (WorkshopBlockEntity) WorkshopBankTests.reload(h, be);
    use(be, player, FRAME, true);
    check(h, be.plan() == plan && be.process().ticks == 33 && be.process().choice == 9
        && ItemStack.matches(be.process().target, tip) && ItemStack.matches(be.process().donor, bridge),
        "An occupied rune cannot change stations through a hint");
    var area = new AABB(pos).inflate(6);
    var drops = level.getEntitiesOfClass(ItemEntity.class, area);
    check(h, drops.size() == 1 && drops.getFirst().getItem().is(AncientAnvilContent.RUNESTONE.get().asItem()),
        "The mined foot returns one Runestone");
    player.setItemInHand(MAIN_HAND, drops.getFirst().getItem().copy());
    drops.getFirst().discard();
    var repair = new BlockHitResult(Vec3.atBottomCenterOf(foot), Direction.UP, foot.below(), false);
    player.gameMode.useItemOn(player, level, player.getMainHandItem(), MAIN_HAND, repair);
    check(h, be.refresh(level) && player.getMainHandItem().isEmpty(), "Repair with the dropped stone");
    tick(level, be, 32);
    be = reload(h, be);
    tick(level, be, 1);
    use(be, player, TARGET, false);
    check(h, be.process().donor.isEmpty() && be.process().target.isEmpty()
        && ArtifactModifiers.read(player.getMainHandItem()).equals(List.of(
            ArtifactModifiers.read(tip).getFirst(), ArtifactModifiers.read(bridge).get(1).withQuality(.8))),
        "Resume the exact extraction through repair and reload");
    // The exposed Runestone, like any loose Runestone, requires a pickaxe for drops.
    player.setItemInHand(MAIN_HAND, new ItemStack(Items.STONE_PICKAXE));
    check(h, player.gameMode.destroyBlock(foot), "Open the Engine for dismantling");
    for (var c : plan.cells) {
      var at = c.at(pos, Direction.SOUTH);
      if (c.symbol() != '_' && !at.equals(foot))
        check(h, level.getBlockState(at) == c.state(plan.rune(), Direction.SOUTH)
            && player.gameMode.destroyBlock(at), "Recover " + c);
      check(h, level.isEmptyBlock(at), "No stray frame at " + at);
      if (c.y() == 0) level.removeBlock(at.below(), false);
    }
    var recovered = new HashMap<Item, Integer>();
    for (var drop : level.getEntitiesOfClass(ItemEntity.class, area)) {
      recovered.merge(drop.getItem().getItem(), drop.getItem().getCount(), Integer::sum);
      drop.discard();
    }
    check(h, recovered.equals(kit), "Return exactly one kit after extraction, got " + recovered);
  }

  // Mine the controller after reloading a paused or completed extraction.
  private static void mineController(GameTestHelper h, BlockPos pos, ItemStack tip, ItemStack bridge,
                                     ItemStack fortuneResult) {
    var level = h.getLevel();
    // GameTestHelper's mock reports Creative even after switching modes.
    var miner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "EngineMiner"));
    miner.setGameMode(GameType.SURVIVAL);
    miner.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 3.5);
    check(h, miner.gameMode() == GameType.SURVIVAL && !miner.preventsBlockDrops(), "Survival mining");
    var plan = WorkshopPattern.of(GRAFTING, 0);
    var edge = pos.south().east(2);
    var contents = new ItemStack(Items.DIAMOND, 3);
    var area = new AABB(pos).inflate(4);
    for (boolean paused : new boolean[] {true, false}) {
      var be = WorkshopPattern.build(level, pos, Direction.SOUTH, GRAFTING, 0);
      BarrelBlockEntity barrel = null;
      try {
        miner.setItemInHand(MAIN_HAND, tip.copy());
        use(be, miner, TARGET, false);
        miner.setItemInHand(MAIN_HAND, bridge.copy());
        use(be, miner, DONOR, false);
        use(be, miner, SELECT, false);
        use(be, miner, PULL, false);
        use(be, miner, PULL, true);
        check(h, be.process().ticks == 50 && be.process().choice == 9, "Start Fortune before mining");
        if (paused) {
          tick(level, be, 20);
          level.setBlockAndUpdate(edge, Blocks.BARREL.defaultBlockState());
          if (!(level.getBlockEntity(edge) instanceof BarrelBlockEntity obstruction))
            throw h.assertionException("Place the obstructing barrel");
          barrel = obstruction;
          barrel.setItem(0, contents.copy());
          tick(level, be, 1);
          be = (WorkshopBlockEntity) WorkshopBankTests.reload(h, be);
          tick(level, be, 1);
          check(h, !be.formed() && be.process().phase == TREAT && be.process().ticks == 30
              && ItemStack.matches(be.process().target, tip) && ItemStack.matches(be.process().donor, bridge),
              "An obstructed Engine keeps both inputs across reload");
        } else {
          tick(level, be, 50);
          be = reload(h, be);
          check(h, be.formed() && be.process().phase == IDLE && be.process().ticks == 0
              && ItemStack.matches(be.process().target, fortuneResult) && be.process().donor.isEmpty(),
              "A completed Engine keeps only the Fortune result across reload");
        }
        check(h, level.getEntitiesOfClass(ItemEntity.class, area).isEmpty() && miner.gameMode.destroyBlock(pos),
            "Allow Survival mining of the loaded Engine controller");
        use(be, miner, TARGET, false);
        use(be, miner, DONOR, false);
        var drops = level.getEntitiesOfClass(ItemEntity.class, area);
        check(h, level.getBlockEntity(pos) == null && be.process().target.isEmpty() && be.process().donor.isEmpty()
            && miner.getInventory().isEmpty() && drops.size() == (paused ? 2 : 1)
            && drops.stream().anyMatch(e -> ItemStack.matches(e.getItem(), paused ? tip : fortuneResult))
            && (!paused || drops.stream().anyMatch(e -> ItemStack.matches(e.getItem(), bridge))),
            "Controller mining releases only the saved stacks once, with no second claim");
        for (var cell : plan.cells) {
          var at = cell.at(pos, Direction.SOUTH);
          if (paused && at.equals(edge))
            check(h, level.getBlockEntity(at) == barrel && ItemStack.matches(barrel.getItem(0), contents),
                "Mining the paused controller preserves the obstructing barrel and its contents");
          else check(h, level.isEmptyBlock(at), "Engine cell left after mining at " + at);
        }
        drops.forEach(ItemEntity::discard);
      } finally {
        level.removeBlock(pos, false);
        if (barrel != null) {
          barrel.clearContent();
          level.removeBlock(edge, false);
        }
      }
    }
  }

  // Read 6.2.1 field names and IDs directly. A round trip through the current menus and
  // serializer alone would miss a simultaneous change to both sides of the save format.
  private static void resumeForge(GameTestHelper h, BlockPos pos, int layout) {
    var level = h.getLevel();
    var registry = level.registryAccess();
    var plan = WorkshopPattern.of(WorkshopKind.TRANSFER, layout);
    int piece = layout == 0 ? 150 : 1186; // First persisted frame piece in 476456d.
    for (var cell : plan.cells) if (cell.frame())
      check(h, plan.frameIndex(cell) == piece++, "Changed saved forge frame " + layout + " at " + cell);
    var be = WorkshopPattern.build(level, pos, Direction.SOUTH, WorkshopKind.TRANSFER, layout);
    try {
      for (int choice : new int[] {1, 9, 16}) {
        var tip = choice == 9 ? target() : StrengthViseTests.target();
        var donor = choice == 16 ? ItemStack.EMPTY : StrengthViseTests.donor();
        // Annulment is already committed when saved. Both donor jobs are still unpaid.
        if (choice == 16)
          check(h, ComponentWork.apply(ComponentStationKind.ANULLER, tip, 0, level.getRandom()), "Saved annulment");
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registry);
        saved.putInt("Layout", layout);
        saved.putBoolean("LegacyFrame", layout == 0);
        saved.putInt("Phase", 5);
        saved.putInt("Choice", choice);
        saved.putInt("Duration", 50);
        saved.putInt("Ticks", 2);
        saved.store("Target", ItemStack.CODEC, tip);
        if (!donor.isEmpty()) saved.store("Donor", ItemStack.CODEC, donor);
        be.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registry, saved.buildResult()));
        tick(level, be, 1);
        var p = be.process();
        String batch = "Saved forge layout " + layout + " choice " + choice;
        check(h, be.formed() && be.layout() == layout && p.phase == TREAT && p.choice == choice
            && p.duration == 50 && p.ticks == 1 && ItemStack.matches(tip, p.target) && ItemStack.matches(donor, p.donor),
            batch + " must resume without an early debit");
        tick(level, be, 1);
        var expected = ArtifactModifiers.read(tip);
        if (choice != 16) {
          var fortune = ArtifactModifiers.read(donor).get(1).withQuality(.8);
          // Upgrades preserve the recipient grade. Extraction brings over the donor grade.
          expected = List.of(expected.getFirst(), choice == 1 ? fortune.withScaling(ModifierScaling.B) : fortune);
        }
        check(h, p.phase == IDLE && p.donor.isEmpty() && ComponentWork.state(p.target).getIntOr("Actions", 0) == 1
            && ArtifactModifiers.read(p.target).equals(expected) && (choice != 16 || ItemStack.matches(tip, p.target)),
            batch + " must preserve the saved operation and apply it once");
        p.target = ItemStack.EMPTY;
      }
    } finally {
      level.removeBlock(pos, false);
      for (var cell : plan.cells) level.removeBlock(cell.at(pos, Direction.SOUTH), false);
    }
  }

  private static void use(WorkshopBlockEntity be, ServerPlayer player, WorkshopPort port, boolean confirm) {
    player.setShiftKeyDown(confirm);
    be.use(player.level(), player, MAIN_HAND, port);
    player.setShiftKeyDown(false);
  }
}
