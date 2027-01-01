package com.example.examplemod;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class WorkshopTests extends GameTestInstance {
  private final String scenario;

  public static void register(RegisterGameTestsEvent event) {
    for (var name : new String[] {"workshop_shapes", "workshop_controls", "workshop_arrays", "workshop_builder"}) {
      var env = event.registerEnvironment(Identifier.parse("examplemod:" + name + "_env"));
      event.registerTest(Identifier.parse("examplemod:" + name), new WorkshopTests(
          new TestData<>(env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
              150, 0, true, Rotation.NONE, false, 1, 1, false, 0), name));
    }
  }

  private WorkshopTests(TestData<Holder<TestEnvironmentDefinition<?>>> data, String scenario) {
    super(data);
    this.scenario = scenario;
  }

  @Override public MapCodec<? extends GameTestInstance> codec() { return MapCodec.unit(this); }
  @Override protected MutableComponent typeDescription() { return Component.literal(scenario); }

  @Override
  public void run(GameTestHelper h) {
    switch (scenario) {
      case "workshop_builder" -> builder(h);
      case "workshop_shapes" -> shapes(h);
      case "workshop_controls" -> {
        meltingRuneRecipe(h);
        WorkshopProcessTests.run(h);
        PausedWorkshopTests.run(h, builderSpace(h));
        GraftingTests.run(h, builderSpace(h));
      }
      case "workshop_arrays" -> WorkshopArrayTests.run(h);
    }
    h.succeed();
  }

  private static void meltingRuneRecipe(GameTestHelper h) {
    var level = h.getLevel();
    var recipes = level.getServer().getRecipeManager();
    var grid = List.of(
        "runestone", "runestone_of_heat", "runestone",
        "runestone_of_flow", "ruined_ancient_forge", "runestone_of_motion",
        "runestone_of_containment", "runestone_of_frost", "runestone_of_containment")
        .stream().map(id -> new ItemStack(BuiltInRegistries.ITEM.getValue(
            Identifier.parse("examplemod:" + id)))).toList();
    var input = CraftingInput.of(3, 3, grid);
    var result = recipes.getRecipeFor(RecipeType.CRAFTING, input, level)
        .orElseThrow(() -> h.assertionException("Missing Ruined Ancient Forge upgrade"))
        .value().assemble(input);
    if (!result.is(WorkshopContent.RUNES.get(WorkshopKind.FOUNDRY).get().asItem()) || result.getCount() != 1)
      throw h.assertionException("Forge upgrade must yield one Rune of Melting");
    var substitute = new ArrayList<>(grid);
    substitute.set(4, new ItemStack(Blocks.MAGMA_BLOCK));
    if (recipes.getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, substitute), level).isPresent())
      throw h.assertionException("Magma cannot substitute for the Ruined Ancient Forge");
  }

  private static void loadGalleryTool(ServerPlayer player, WorkshopBlockEntity be, int role) {
    var tool = new ItemStack(ArchaeologyTableMenu.tool(role));
    tool.setDamageValue(21);
    player.setItemInHand(InteractionHand.MAIN_HAND, tool);
    be.use(player.level(), player, InteractionHand.MAIN_HAND, WorkshopPort.TARGET);
  }

  /** Drive the gallery from its fixed camera in the disposable client QA world.
   * Use actual operations and payments so the motion comes from server ticks. */
  public static void galleryCycle(ServerPlayer player, BlockPos at, String action) {
    var level = player.level();
    if (!(level.getBlockEntity(at) instanceof WorkshopBlockEntity be) || !be.formed()) return;
    var hand = InteractionHand.MAIN_HAND;
    var held = player.getItemInHand(hand);
    var mode = player.gameMode.getGameModeForPlayer();
    try {
      player.setGameMode(GameType.CREATIVE);
      // For close-up shots, let the tool rest on the bed before pulling the cocoon.
      int role = switch (action) {
        case "shop_spindle_drill" -> 1;
        case "shop_spindle_brush" -> 2;
        case "shop_spindle_hammer" -> 3;
        default -> 0;
      };
      boolean mend = action.equals("shop_spindle_mend");
      if (role != 0) {
        loadGalleryTool(player, be, role);
      } else if (!be.process().target.isEmpty() && !mend) {
        // Retrieve the finished piece before changing exhibits to avoid drops in the next shot.
        player.setItemInHand(hand, ItemStack.EMPTY);
        be.use(level, player, hand, WorkshopPort.TARGET);
      } else if (be.kind() == WorkshopKind.ARRAY) {
        // The close cameras need a nearer bank for the initial eight-block rod binding.
        var core = at.south(mend ? 5 : 10).above(4);
        var bank = WorkshopArrayTests.bank(level, core);
        var rod = new ItemStack(RunicContent.ROD.get());
        RunicLink.select(player, core).write(rod);
        if (be.layout() == 2) {
          level.addFreshEntity(new net.minecraft.world.entity.ExperienceOrb(level,
              at.getX() + .5, at.getY() + 1.2, at.getZ() + .5, 3));
        } else {
          bank.insertExperience(4, false);
          if (!mend) loadGalleryTool(player, be, 1);
        }
        player.setItemInHand(hand, rod);
        be.use(level, player, hand, WorkshopPort.PULL);
        bank.extractExperience(bank.storedExperience(), false);
        level.removeBlock(core, false);
      } else if (be.kind() == WorkshopKind.BATH || be.kind() == WorkshopKind.UNVEILER) {
        player.setItemInHand(hand, be.kind() == WorkshopKind.BATH ? StrengthViseTests.target()
            : ComponentWorkTests.ancient(ArtifactProfile.Find.PICKAXE_LEFT, 4));
        be.use(level, player, hand, WorkshopPort.TARGET);
        be.use(level, player, hand, WorkshopPort.PULL);
        player.setShiftKeyDown(true);
        be.use(level, player, hand, WorkshopPort.PULL);
      }
    } finally {
      player.setShiftKeyDown(false);
      player.setItemInHand(hand, held);
      player.setGameMode(mode);
    }
  }

  // The 13-wide temple doesn't fit inside empty_drop_test. Reserve one empty
  // volume in its chunk before testing any of the obstructed placements.
  // Reuse it for every rotation so leftovers from earlier attempts still fail.
  private static BlockPos builderSpace(GameTestHelper h) {
    var room = h.absolutePos(new BlockPos(3, 48, 3));
    var center = new BlockPos((room.getX() & ~15) + 8, room.getY(), (room.getZ() & ~15) + 8);
    var level = h.getLevel();
    for (; level.isInWorldBounds(center.above(7)); center = center.above(9)) {
      boolean clear = true;
      for (var at : BlockPos.betweenClosed(center.offset(-6, -1, -6), center.offset(6, 7, 6))) {
        if (!level.isEmptyBlock(at)) {
          clear = false;
          break;
        }
      }
      if (clear) return center;
    }
    throw h.assertionException("No empty space for the workshop placement tests");
  }

  private void builder(GameTestHelper h) {
    var level = h.getLevel();
    var player = h.makeMockServerPlayerInLevel();
    var stack = new ItemStack(WorkshopContent.BUILDER_ITEM.get());
    var middle = builderSpace(h);
    StandaloneBuilderTests.run(h, middle);
    var hand = InteractionHand.MAIN_HAND;
    player.setGameMode(GameType.CREATIVE);
    player.setItemInHand(hand, stack);
    if (WorkshopBuilderItem.Design.values().length != 9)
      throw h.assertionException("Missing Creative selection");
    for (var design : WorkshopBuilderItem.Design.values()) {
      if (WorkshopBuilderItem.selected(stack) != design) throw h.assertionException("Cycle to " + design);
      int style = new int[]{0, 2, 0, 1, 0, 0, 1, 0, 1}[design.ordinal()];
      if (WorkshopBuilderItem.style(stack) != style) throw h.assertionException("Cannot choose style " + style);
      var footprint = design.footprint();
      var plan = footprint.pattern;
      WorkshopSurfaceTests.check(plan);
      for (var front : Direction.Plane.HORIZONTAL) {
        // Work within a single loaded chunk, above neighboring fixtures and their mock players.
        var center = middle.relative(front, (footprint.maxZ - footprint.minZ) / 2);
        level.setBlockAndUpdate(center.below(), Blocks.STONE.defaultBlockState());
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(center), Direction.UP, center.below(), false);
        var context = new UseOnContext(player, hand, hit);
        var eye = Vec3.atBottomCenterOf(center.relative(front, 3));
        player.snapTo(eye.x, eye.y, eye.z, front.getOpposite().toYRot(), 28);
        var origin = footprint.origin(center, front);
        var obstacle = plan.cells.getLast().at(origin, front);
        for (var cell : plan.cells) {
          var at = cell.at(origin, front);
          if (!level.isEmptyBlock(at))
            throw h.assertionException("Before " + design + " " + style + " " + front
                + " found " + level.getBlockState(at) + " at " + at);
        }
        level.setBlock(obstacle, Blocks.BARREL.defaultBlockState(), 2);
        var barrel = level.getBlockEntity(obstacle);
        if (stack.getItem().useOn(context) != InteractionResult.FAIL || level.getBlockEntity(obstacle) != barrel)
          throw h.assertionException("Preserve obstructing barrel for " + design);
        for (var cell : plan.cells) {
          var at = cell.at(origin, front);
          if (!at.equals(obstacle) && !level.isEmptyBlock(at))
            throw h.assertionException("Partial " + design + " " + style + " " + front
                + " left " + level.getBlockState(at) + " at " + at);
        }
        level.removeBlock(obstacle, false);
        var placed = stack.getItem().useOn(context);
        if (!(level.getBlockEntity(origin) instanceof WorkshopBlockEntity be)
            || !be.refresh(level) || be.kind() != plan.kind || be.layout() != plan.layout
            || be.front() != front || stack.getCount() != 1)
          throw h.assertionException("Builder failed for " + design + " facing " + front
              + " at " + origin + " result " + placed + " missing " + plan.missing(level, origin, front, player));
        if (!be.refresh(level) || be.design() != style)
          throw h.assertionException("Failed design change " + design + " " + style);
        var state = level.getBlockState(origin);
        var socket = state.getShape(level, origin);
        if (!state.getValue(WorkshopBlock.INSET) || socket.isEmpty())
          throw h.assertionException("Missing work surface on " + design + " " + style);
        if (plan.guardian() && (socket.bounds().minY != 0 || socket.toAabbs().stream()
            .anyMatch(box -> box.maxX > .125 && box.minX < .875 && box.maxZ > .125 && box.minZ < .875 && box.maxY > 13 / 16.0)))
          throw h.assertionException("Crucible must rest at floor level");
        for (var cell : plan.cells) {
          if (!cell.frame() && !plan.realmFitting(cell) && !(plan.hasFittedValve() && cell.symbol() == 'P')) continue;
          var at = cell.at(origin, front);
          var actual = level.getBlockState(at);
          if (actual != WorkshopFrameBlock.formed(plan, cell, front, style)
              || actual.getShape(level, at).isEmpty() != openAtRest(plan, cell)
              || actual.getCollisionShape(level, at).isEmpty() != openAtRest(plan, cell))
            throw h.assertionException("Missing " + design + " " + style + " " + front + " " + cell);
        }
        if (plan.spindle()) {
          for (int distance : new int[] {1, 2}) {
            var at = origin.relative(front, distance);
            if (!level.isEmptyBlock(at) || !level.isEmptyBlock(at.above()))
              throw h.assertionException("Spindle entrance must remain open in " + front);
          }
        }
        if (plan.temple()) {
          level.setBlockAndUpdate(origin.above(), Blocks.STONE.defaultBlockState());
          if (be.refresh(level)) throw h.assertionException("Temple operated through a blocked offering");
          level.removeBlock(origin.above(), false);
          if (!be.refresh(level)) throw h.assertionException("Clearing the altar should restore the temple");
          player.setItemInHand(hand, StrengthViseTests.target());
          be.use(level, player, hand, WorkshopPort.TARGET);
          if (!be.process().target.isEmpty()) throw h.assertionException("Temple usable from below");
          player.setItemInHand(hand, stack);
        }
        var tag = be.getUpdateTag(level.registryAccess());
        if (plan.kind == WorkshopKind.BATH || plan.kind == WorkshopKind.INFLUENCE
            || plan.kind == WorkshopKind.TRANSFER || plan.kind == WorkshopKind.UNVEILER) {
          player.setItemInHand(hand, StrengthViseTests.target());
          be.use(level, player, hand, WorkshopPort.TARGET);
          if (plan.kind == WorkshopKind.BATH) {
            tapFrame(level, origin, front, player, 16,25,-13);
            player.setShiftKeyDown(true);
            tapFrame(level, origin, front, player, 29,18,-2);
            if (be.process().phase != WorkshopProcess.IDLE)
              throw h.assertionException("Old ice must not arm the copper button " + front);
            player.setShiftKeyDown(false);
            tapFrame(level, origin, front, player, 29,18,-2);
            player.setShiftKeyDown(true);
            tapFrame(level, origin, front, player, 29,18,-2);
          } else if (plan.kind == WorkshopKind.TRANSFER || plan.kind == WorkshopKind.UNVEILER) {
            boolean forge = plan.fittedForge();
            var before = be.process().target.copy();
            tapFrame(level, origin, front, player, 16,23,forge ? -7 : -4);
            if (forge) tapFrame(level, origin, front, player, 11,28,-6);
            else tapFrame(level, origin, front, player, -18,17,-4);
            player.setShiftKeyDown(true);
            tapFrame(level, origin, front, player, 16,23,forge ? -7 : -4);
            if (be.process().phase != WorkshopProcess.IDLE || !ItemStack.matches(before, be.process().target))
              throw h.assertionException("Selection must disarm the previous preview " + design + " " + front);
            player.setShiftKeyDown(false);
            tapFrame(level, origin, front, player, 16,23,forge ? -7 : -4);
            player.setShiftKeyDown(true);
            tapFrame(level, origin, front, player, 16,23,forge ? -7 : -4);
          } else {
            tapFrame(level, origin, front, player, 15,9,-7);
            if (be.process().choice != 1 || be.process().phase != WorkshopProcess.IDLE)
              throw h.assertionException("Right button must preview End " + front);
            player.setShiftKeyDown(true);
            tapFrame(level, origin, front, player, -15,9,-7);
            if (be.process().phase != WorkshopProcess.IDLE)
              throw h.assertionException("Nether must not confirm End " + front);
            player.setShiftKeyDown(false);
            tapFrame(level, origin, front, player, -15,9,-7);
            player.setShiftKeyDown(true);
            tapFrame(level, origin, front, player, -15,9,-7);
            if (ComponentInfluences.current(be.process().target) != ModifierInfluence.NETHER)
              throw h.assertionException("Left button must apply Nether " + front);
          }
          player.setShiftKeyDown(false);
          if (be.process().phase != WorkshopProcess.TREAT)
            throw h.assertionException("Confirm the reviewed treatment on " + design + " " + front);
          player.setItemInHand(hand, stack);
        }
        be.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        if (!be.refresh(level) || be.design() != style || be.layout() != plan.layout)
          throw h.assertionException("Lost layout or style on reload for " + design);
        level.removeBlock(origin, false);
        for (var cell : plan.cells) level.setBlock(cell.at(origin, front), Blocks.AIR.defaultBlockState(), 2);
        level.removeBlock(center.below(), false);
      }
      stack.getItem().use(level, player, hand);
      if (WorkshopBuilderItem.style(stack) != style)
        throw h.assertionException("Use in air changed the selected design for " + design);
      player.setShiftKeyDown(true);
      stack.getItem().use(level, player, hand);
      player.setShiftKeyDown(false);
    }
    if (WorkshopBuilderItem.selected(stack) != WorkshopBuilderItem.Design.GUARDIAN)
      throw h.assertionException("Builder must wrap to the guardian");
  }

  private static void testComponent(GameTestHelper h, WorkshopBlockEntity be, WorkshopPort port) {
    var level = h.getLevel();
    var pos = be.getBlockPos();
    var registry = level.registryAccess();
    var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "WorkshopTester"));
    player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5);
    var hand = InteractionHand.MAIN_HAND;
    var item = new ItemStack(WorkshopContent.TEST_COMPONENT.get());
    player.setItemInHand(hand, item);
    player.setGameMode(GameType.SURVIVAL);
    player.setOnGround(true);
    be.use(level, player, hand, port);
    if (be.motion() != be.process()) throw h.assertionException("Survival started a demonstration");

    player.setGameMode(GameType.CREATIVE);
    player.setOnGround(true);
    var real = be.process();
    real.target = new ItemStack(Items.DIAMOND);
    be.use(level, player, hand, port);
    if (be.motion() != real || !real.target.is(Items.DIAMOND))
      throw h.assertionException("Demonstration took over a loaded workshop");
    real.target = ItemStack.EMPTY;
    if (be.kind() == WorkshopKind.STILL) real.fluid = 4;
    var saved = be.saveCustomOnly(registry);
    be.use(level, player, hand, port);
    if (player.getItemInHand(hand) != item || item.getCount() != 1)
      throw h.assertionException("Test component consumed or replaced");
    var view = be.getUpdateTag(registry);
    String label = be.kind() + " " + be.layout() + " " + port;
    if (view.getIntOr("Ticks", 0) <= 0 || be.motion() == real || !saved.equals(be.saveCustomOnly(registry)))
      throw h.assertionException("Expected a client-only sample for " + label);
    if (be.plan().spindle() && be.motion().cocoon != (port == WorkshopPort.PULL))
      throw h.assertionException("Wrong wrapped repeat preview");
    if (be.kind() == WorkshopKind.UNVEILER && be.motion().choice != (port == WorkshopPort.SELECT ? 9 : 0))
      throw h.assertionException("Wrong Archive stroke");
    if ((be.kind() == WorkshopKind.INFLUENCE || be.kind() == WorkshopKind.BELL)
        && be.motion().target.is(ReconstructionContent.BRIDGE.get()) != (port != WorkshopPort.TARGET))
      throw h.assertionException("Wrong offering preview");
    if (be.kind() == WorkshopKind.SCULK && !ComponentWork.corrupted(be.motion().target))
      throw h.assertionException("Missing temple stain");
    if (be.kind() == WorkshopKind.STILL && (port == WorkshopPort.DONOR
        ? be.motion().phase != WorkshopProcess.DISTILL || be.motion().yieldUnits() < 1
        : be.motion().phase != WorkshopProcess.INFUSE || be.motion().infusionCost() < 1))
      throw h.assertionException("Missing Still motion for " + label);
    player.setItemInHand(hand, ItemStack.EMPTY);
    be.use(level, player, hand, WorkshopPort.TARGET);
    if (!player.getItemInHand(hand).isEmpty()) throw h.assertionException("Collected a display item");
    player.setItemInHand(hand, item);
    int ticks = be.kind() == WorkshopKind.FOUNDRY ? 180 : view.getIntOr("Ticks", 0);
    WorkshopBankTests.tick(level, be, ticks - 1);
    if (be.motion().ticks != 1) throw h.assertionException("Wrong cycle length for " + label);
    WorkshopBankTests.tick(level, be, 1);
    if (be.motion() != real || !saved.equals(be.getUpdateTag(registry)) || be.shell() != null
        || !player.getItemInHand(hand).is(WorkshopContent.TEST_COMPONENT.get()) || player.totalExperience != 0)
      throw h.assertionException("Demonstration left a result or charged the player for " + label);
    real.fluid = 0;
  }

  private void shapes(GameTestHelper h) {
    var level = h.getLevel();
    for (var pattern : WorkshopPattern.ALL) {
      var pos = h.absolutePos(new BlockPos(3, 2, 3));
      if (pattern.temple()) pos = new BlockPos((pos.getX() & ~15)+8, 38, (pos.getZ() & ~15)+8);
      if (pattern.retired()) {
        var retired = WorkshopPattern.build(level, pos, Direction.NORTH, pattern.kind, pattern.layout);
        if (pattern.kind == WorkshopKind.ARRAY && pattern.layout == 7) {
          // An old railway can also satisfy the smaller layout. Recreate the saved
          // assembly, including the two front frame states and its loaded drill.
          if (!retired.formed() || retired.layout() != WorkshopPattern.SPINDLE)
            throw h.assertionException("Fresh loom must form the compact layout");
          retired.process().target = new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
          for (int original : new int[]{0, 2, 1}) {
            WorkshopPattern.of(WorkshopKind.ARRAY, retired.layout()).assemble(level, pos, Direction.NORTH, false);
            var data = retired.getUpdateTag(level.registryAccess());
            data.putInt("Layout", 7);
            data.putInt("Design", original);
            retired.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data));
            pattern.assemble(level, pos, Direction.NORTH, true);
            if (!retired.refresh(level) || retired.layout() != (original == 1 ? WorkshopPattern.SPINDLE : 7)
                || retired.design() != original || !retired.process().target.is(ExampleMod.ARCHAEOLOGY_DRILL.get()))
              throw h.assertionException("Lost saved loom, drill or repair choice " + original);
          }
          if (!level.getBlockState(pos.north()).is(AncientAnvilContent.RUNESTONE.get())
              || !level.getBlockState(pos.north(2)).is(RuneglassContent.get("clear")))
            throw h.assertionException("Return surplus rail cells to their original materials");
          retired.process().target = ItemStack.EMPTY;
          level.removeBlock(pos, false);
          for (var c : pattern.cells) level.setBlock(c.at(pos, Direction.NORTH), Blocks.AIR.defaultBlockState(), 2);
          continue;
        }
        if (retired.formed()) throw h.assertionException("Retired layout still forms " + pattern.kind + pattern.layout);
        var old = retired.getUpdateTag(level.registryAccess());
        old.putInt("Layout", pattern.layout);
        old.remove("LegacyFrame");
        retired.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), old));
        if (!retired.refresh(level) || retired.getBlockState().getValue(WorkshopBlock.INSET) != pattern.hasInset())
          throw h.assertionException("Existing frame needs a working legacy controller " + pattern.kind + pattern.layout);
        level.removeBlock(pos, false);
        for (var c : pattern.cells) level.setBlock(c.at(pos, Direction.NORTH), Blocks.AIR.defaultBlockState(), 2);
        continue;
      }
      for (var front : Direction.Plane.HORIZONTAL) {
        var be = WorkshopPattern.build(level, pos, front, pattern.kind, pattern.layout);
        String label = pattern.kind + " " + pattern.layout + " " + front;
        if (!be.formed() || be.layout() != pattern.layout) throw h.assertionException("Form " + label);
        if (be.design() != pattern.buildDesign()) throw h.assertionException("Wrong hand-built style " + label);
        if (front == Direction.SOUTH) {
          testComponent(h, be, WorkshopPort.TARGET);
          if (be.kind() == WorkshopKind.STILL) testComponent(h, be, WorkshopPort.DONOR);
          if (be.kind() == WorkshopKind.INFLUENCE) testComponent(h, be, WorkshopPort.RIGHT);
          if (be.kind() == WorkshopKind.UNVEILER) testComponent(h, be, WorkshopPort.SELECT);
          if (be.plan().spindle() || be.kind() == WorkshopKind.BELL) testComponent(h, be, WorkshopPort.PULL);
        }
        if (pattern.kind == WorkshopKind.GRAFTING) {
          GraftingTests.controls(h, be, pattern);
          if (pattern.rune().standalone()) continue;
        }
        if (pattern.kind == WorkshopKind.BELL) {
          var stump = pos.relative(front);
          var stone = pos.relative(front.getCounterClockWise(), 3).above(2);
          for (var control : java.util.List.of(stump, stone)) {
            var state = level.getBlockState(control);
            if (!state.is(WorkshopContent.FRAME.get()) || state.getShape(level, control).isEmpty())
              throw h.assertionException("Missing bell control " + label + " at " + control);
          }
          var gap = pos.relative(front, 2).above(2);
          if (!level.getBlockState(gap).getShape(level, gap).isEmpty())
            throw h.assertionException("Bell blocks the approach at rest " + label);
          level.setBlockAndUpdate(gap, Blocks.BARREL.defaultBlockState());
          if (be.refresh(level) || !level.getBlockState(gap).is(Blocks.BARREL))
            throw h.assertionException("Bell obstruction " + label);
          level.removeBlock(gap, false);
          if (!be.refresh(level)) throw h.assertionException("Bell restoration " + label);
          level.destroyBlock(stone, true);
          for (var c : pattern.cells)
            if (!level.getBlockState(c.at(pos, front)).isAir())
              throw h.assertionException("Bell dismantle " + label + " " + c);
          continue;
        }
        if (pattern.guardian()) guardian(h, be, pattern);
        if (pattern.press()) press(h, be, pattern);
        var cell = pattern.cells.stream().filter(c -> c.symbol() == '#').findFirst().orElseThrow();
        var gap = cell.at(pos, front);
        if (!level.getBlockState(gap).is(WorkshopContent.FRAME.get()))
          throw h.assertionException("Frame must replace the raw stone " + label);
        level.removeBlock(gap, false);
        if (be.refresh(level) || be.formed()) throw h.assertionException("Missing stone " + label);
        for (var c : pattern.cells) if ((c.frame() || pattern.addedFrame(c)) && !c.equals(cell)
            && level.getBlockState(c.at(pos, front)) != c.state(pattern.kind, front))
          throw h.assertionException("Dismantle restores " + c + " in " + label);
        level.setBlockAndUpdate(gap, cell.state(pattern.kind, front));
        if (!be.refresh(level)) throw h.assertionException("Repair " + label);
        for (var c : pattern.cells) if (c.symbol() != '_')
          level.setBlock(c.at(pos, front), Blocks.AIR.defaultBlockState(), 2);
      }
    }
    var pos = h.absolutePos(new BlockPos(3, 2, 3));
    var ring = WorkshopPattern.build(level, pos, Direction.NORTH, WorkshopKind.ARRAY, 0);
    for (var c : WorkshopPattern.of(WorkshopKind.ARRAY, WorkshopPattern.SPINDLE).cells) {
      var at = c.at(pos, Direction.NORTH);
      if (c.symbol() != '_' && c.symbol() != '@')
        level.setBlockAndUpdate(at, c.state(WorkshopKind.ARRAY, Direction.NORTH));
    }
    if (!ring.refresh(level) || ring.layout() != WorkshopPattern.SPINDLE) throw h.assertionException("Retired floor must not mask a current pattern");
    for (var at : BlockPos.betweenClosed(pos.offset(-2, 0, -2), pos.offset(2, 3, 2)))
      level.removeBlock(at.immutable(), false);
    // Remove a channel mid-infusion, save/load the paused operation, then mine the rune.
    var be = WorkshopPattern.build(level, pos, Direction.SOUTH, WorkshopKind.STILL, 0);
    var saved = be.getUpdateTag(level.registryAccess());
    saved.putInt("Layout", 0);
    saved.remove("LegacyFrame");
    saved.putInt("Distillate", 2);
    be.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
    if (be.layout() != 0 || be.process().fluid != 2)
      throw h.assertionException("Lost old unformed still with a banked balance");
    saved.putInt("Ticks", 60);
    saved.putInt("Duration", 60);
    saved.putInt("Phase", WorkshopProcess.INFUSE);
    be.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
    if (!be.refresh(level)) throw h.assertionException("Existing Still should resume");
    var p = be.process();
    p.fluid = 3;
    p.target = StrengthViseTests.target();
    p.phase = WorkshopProcess.INFUSE;
    p.ticks = p.duration = 60;
    var channel = pos.east(2).above(4);
    var pipe = level.getBlockState(channel);
    level.removeBlock(channel, false);
    WorkshopBlockEntity.tick(level, pos, be.getBlockState(), be);
    if (be.formed() || p.ticks != 60) throw h.assertionException("No work through a broken pipe");
    var tag = be.getUpdateTag(level.registryAccess());
    be.loadAdditional(TagValueInput.create(
        ProblemReporter.DISCARDING, level.registryAccess(), tag));
    level.setBlockAndUpdate(channel, pipe);
    WorkshopBlockEntity.tick(level, pos, be.getBlockState(), be);
    if (!be.formed() || p.ticks != 59 || p.fluid != 3 || p.target.isEmpty())
      throw h.assertionException("Repair and resume the original operation after load");
    level.destroyBlock(pos, true);
    for (var cell : WorkshopPattern.of(WorkshopKind.STILL, 0).cells)
      if (cell.frame() && level.getBlockState(cell.at(pos, Direction.SOUTH)) != cell.state(WorkshopKind.STILL, Direction.SOUTH))
        throw h.assertionException("Breaking the controller restores the complete frame");
    var rune = WorkshopContent.RUNES.get(WorkshopKind.STILL).get();
    var drops = level.getEntitiesOfClass(ItemEntity.class,
        new AABB(pos).inflate(2), e -> e.getItem().is(rune.asItem()));
    if (drops.size() != 1) throw h.assertionException("One portable tank");
    var state = rune.defaultBlockState().setValue(WorkshopBlock.FACING, Direction.SOUTH);
    level.setBlockAndUpdate(pos, state);
    rune.setPlacedBy(level, pos, state, null, drops.getFirst().getItem());
    var replacement = (WorkshopBlockEntity) level.getBlockEntity(pos);
    if (replacement.process().fluid != 3 || !replacement.process().target.isEmpty()
        || replacement.process().ticks != 0) throw h.assertionException("Only banked fluid travels");
  }

  private void press(GameTestHelper h, WorkshopBlockEntity be, WorkshopPattern pattern) {
    var level = h.getLevel();
    var pos = be.getBlockPos();
    var front = be.front();
    for (var cell : pattern.cells) {
      if (!cell.frame()) continue;
      var at = cell.at(pos, front);
      var state = level.getBlockState(at);
      if (!WorkshopFrameBlock.matches(state, pattern, cell, front) || state.getShape(level, at).isEmpty())
        throw h.assertionException("Inaccessible Still frame " + cell + " facing " + front);
      if (cell.port() != WorkshopPort.FRAME && cell.port() != WorkshopFrameBlock.pressPort(cell))
        throw h.assertionException("Still port displaced " + cell);
    }
    var batch = be.process();
    batch.donor = StrengthViseTests.donor();
    batch.fluid = 2;
    batch.phase = WorkshopProcess.DISTILL;
    batch.ticks = 2;
    batch.duration = 80;
    var gap = pattern.cells.stream().filter(c -> c.symbol() == '_').findFirst().orElseThrow().at(pos, front);
    level.setBlockAndUpdate(gap, Blocks.BARREL.defaultBlockState());
    WorkshopBlockEntity.tick(level, pos, be.getBlockState(), be);
    if (be.formed() || batch.ticks != 2 || !level.getBlockState(gap).is(Blocks.BARREL))
      throw h.assertionException("Obstructed press must pause without replacing the barrel");
    var tag = be.getUpdateTag(level.registryAccess());
    be.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
    if (be.layout() != 1 || batch.ticks != 2 || batch.fluid != 2 || batch.donor.isEmpty())
      throw h.assertionException("Lost paused Still batch");
    level.removeBlock(gap, false);
    for (int i = 0; i < 3; i++) WorkshopBlockEntity.tick(level, pos, be.getBlockState(), be);
    if (!be.formed() || batch.fluid != 5 || !batch.donor.isEmpty())
      throw h.assertionException("Repair must distill one donor exactly once");
  }

  /** Resolve an actual client crosshair hit with the same coordinates as a server click. */
  public static WorkshopPort aimedControl(WorkshopBlockEntity be, BlockHitResult hit) {
    var plan = WorkshopPattern.of(be.kind(), be.layout());
    return WorkshopControls.pick(plan, be.getBlockPos(), be.front(), hit.getLocation());
  }

  private static void tapFrame(ServerLevel level, BlockPos origin, Direction front,
      ServerPlayer player, int x, int y, int z) {
    var right = front.getCounterClockWise();
    var aim = Vec3.atBottomCenterOf(origin).add((x*right.getStepX()-z*front.getStepX())/16.0,
        y/16.0, (x*right.getStepZ()-z*front.getStepZ())/16.0);
    var pos = BlockPos.containing(aim);
    var hit = new BlockHitResult(aim, front, pos, false);
    WorkshopBlock.interact(level, pos, player, InteractionHand.MAIN_HAND, hit);
  }

  private static boolean openAtRest(WorkshopPattern plan, WorkshopPattern.Cell cell) {
    if (plan.realmFitting(cell)) return true;
    if ((plan.spindle() || plan.fittedForge()) && cell.x() == 1 && cell.z() == -1
        && (cell.y() == 1 || cell.y() == 2)) return true;
    return plan.guardian() && (cell.y() == 1 && Math.abs(cell.x()) == 1 && cell.z() == 0
        || cell.y() == 2 && (cell.x() == 3 || cell.x() == 5) && cell.z() == -1
        || cell.y() == 3 && cell.x() == 4 && cell.z() == -1);
  }

  private void guardian(GameTestHelper h, WorkshopBlockEntity be, WorkshopPattern pattern) {
    var level = h.getLevel();
    var pos = be.getBlockPos();
    var front = be.front();
    for (var cell : pattern.cells) {
      if (!cell.frame()) continue;
      var at = cell.at(pos, front);
      var state = level.getBlockState(at);
      if (!WorkshopFrameBlock.matches(state, pattern, cell, front)
          || state.getShape(level, at).isEmpty() != openAtRest(pattern, cell))
        throw h.assertionException("Unreachable guardian part " + cell + " facing " + front);
    }
    var batch = be.process();
    var shaft = pos.above(2);
    var chain = level.getBlockState(shaft);
    if (chain.getShape(level, shaft).toAabbs().size() < 2)
      throw h.assertionException("Missing suspension in the open shaft " + front);
    var operator = WorkshopProcessTests.survival(h);
    var approach = pos.relative(front, 2).relative(front.getClockWise(), 3);
    operator.snapTo(approach.getX() + .5, approach.getY(), approach.getZ() + .5);
    operator.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));
    tapFrame(level, pos, front, operator, -64, 12, 5);
    if (batch.lavaBuckets != 0 || !operator.getMainHandItem().is(Items.LAVA_BUCKET))
      throw h.assertionException("Former basin still accepts lava " + front);
    var throat = Vec3.atBottomCenterOf(pos).relative(front.getClockWise(), 42 / 16.0)
        .add(0, 31 / 16.0, 0);
    var hit = level.clip(new net.minecraft.world.level.ClipContext(throat.relative(front, 2),
        throat.relative(front.getOpposite(), 2), net.minecraft.world.level.ClipContext.Block.OUTLINE,
        net.minecraft.world.level.ClipContext.Fluid.NONE, operator));
    if (aimedControl(be, hit) != WorkshopPort.HOT)
      throw h.assertionException("Mouth not reachable " + front + " " + hit);
    WorkshopBlock.interact(level, hit.getBlockPos(), operator, InteractionHand.MAIN_HAND, hit);
    if (batch.lavaBuckets != 1 || !operator.getMainHandItem().is(Items.BUCKET))
      throw h.assertionException("Mouth failed to receive lava " + front);
    batch.lavaAdditive = new ItemStack(Items.BLAZE_ROD);
    operator.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    WorkshopBlock.interact(level, hit.getBlockPos(), operator, InteractionHand.MAIN_HAND, hit);
    if (!batch.lavaAdditive.isEmpty() || !operator.getMainHandItem().is(Items.BLAZE_ROD))
      throw h.assertionException("Mouth failed to return the staged additive " + front);
    var oldTank = be.getUpdateTag(level.registryAccess());
    oldTank.remove("LavaBuckets");
    oldTank.putBoolean("Lava", true);
    be.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), oldTank));
    if (batch.lavaBuckets != 1) throw h.assertionException("Lost pre-tank lava");
    batch.lavaBuckets = 7;
    batch.water = true;
    batch.target = new ItemStack(AncientAnvilContent.INGOT.get());
    batch.donor = new ItemStack(Items.COPPER_INGOT);
    batch.phase = WorkshopProcess.MELT;
    batch.cast = new ItemStack(FoundryCasts.CONNECTOR.get());
    batch.duration = 100;
    batch.ticks = 50;
    if (!chain.getShape(level, shaft).isEmpty() || !chain.getCollisionShape(level, shaft).isEmpty())
      throw h.assertionException("The ladle left a solid wall behind " + front);
    batch.ticks = 2;
    var gap = pattern.cells.stream().filter(c -> c.symbol() == '_' && c.y() == 2)
        .findFirst().orElseThrow().at(pos, front);
    level.setBlockAndUpdate(gap, Blocks.BARREL.defaultBlockState());
    WorkshopBlockEntity.tick(level, pos, be.getBlockState(), be);
    if (be.formed() || batch.ticks != 2 || !level.getBlockState(gap).is(Blocks.BARREL))
      throw h.assertionException("Obstruction must survive and suspend the hoist");
    var tag = be.getUpdateTag(level.registryAccess());
    Runnable reload = () -> be.loadAdditional(TagValueInput.create(
        ProblemReporter.DISCARDING, level.registryAccess(), tag));
    reload.run();
    if (be.layout() != 1 || batch.lavaBuckets != 7 || batch.ticks != 2) throw h.assertionException("Lost paused guardian batch");
    level.removeBlock(gap, false);
    if (front == Direction.NORTH) {
      quenchSounds(h, be);
      reload.run();
    }
    for (int i = 0; i < 82; i++) WorkshopBlockEntity.tick(level, pos, be.getBlockState(), be);
    if (!be.formed() || !batch.finished() || batch.target.getCount() != 1 || !batch.donor.isEmpty()
        || batch.water || batch.lavaBuckets != 6 || !batch.cast.is(FoundryCasts.CONNECTOR.get()))
      throw h.assertionException("Resume exactly one casting");
    var intake = pattern.cells.stream().filter(c -> c.symbol() == 'h').findFirst().orElseThrow();
    var at = intake.at(pos, front);
    level.destroyBlock(at, true);
    var drops = level.getEntitiesOfClass(ItemEntity.class,
        new AABB(at).inflate(1), e -> e.getItem().is(WorkshopContent.INTAKE.get().asItem()));
    if (be.formed() || drops.size() != 1 || drops.getFirst().getItem().getCount() != 1)
      throw h.assertionException("Mining a formed intake should drop exactly one intake");
    drops.getFirst().discard();
    level.setBlockAndUpdate(at, intake.state(pattern.kind, front));
    if (!be.refresh(level) || !batch.finished()) throw h.assertionException("Rebuild a loaded guardian");
  }

  private static void quenchSounds(GameTestHelper h, WorkshopBlockEntity be) {
    var level = h.getLevel();
    var p = be.process();
    Runnable tick = () -> WorkshopBlockEntity.tick(level, be.getBlockPos(), be.getBlockState(), be);
    record Cue(SoundEvent sound, int remaining) {}
    var heard = new ArrayList<Cue>();
    Consumer<PlayLevelSoundEvent> listener = event -> {
      if (event.getLevel() != level || event.getSound() == null) return;
      var sound = event.getSound().value();
      if (sound == SoundEvents.BUCKET_EMPTY_LAVA || sound == SoundEvents.FIRE_EXTINGUISH)
        heard.add(new Cue(sound, p.ticks));
    };
    NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.class, listener);
    int pour = -1, contact = -1;
    try {
      // Finish the last two melt ticks. No pour while the full ladle is still level.
      tick.run();
      tick.run();
      if (p.phase != WorkshopProcess.QUENCH || p.ticks != 80 || !heard.isEmpty())
        throw h.assertionException("Quenching begins with a level ladle");
      for (int i = 0; i < 80 && !p.finished(); i++) {
        tick.run();
        if (p.phase != WorkshopProcess.QUENCH) continue;
        var pose = GuardianFoundryModel.pose(p.phase, 1 - (float)p.ticks / p.duration);
        if (pour < 0 && pose.time() > 10.14F) {
          pour = p.ticks;
          var save = be.getUpdateTag(level.registryAccess());
          be.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), save));
        }
        // The casting rests at Y=20 and the water surface is at Y=16.
        if (contact < 0 && 20 - pose.dip() <= 16) contact = p.ticks;
      }
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    if (!p.finished() || pour < 0 || contact < 0 || !heard.equals(List.of(
        new Cue(SoundEvents.BUCKET_EMPTY_LAVA, pour), new Cue(SoundEvents.FIRE_EXTINGUISH, contact),
        new Cue(SoundEvents.FIRE_EXTINGUISH, 0))))
      throw h.assertionException("Wyrm pour, contact, release"
          + ", pour at " + pour + ", contact at " + contact + " remaining, heard " + heard);
  }
}
