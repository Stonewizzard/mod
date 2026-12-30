package com.example.examplemod;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class RootsnoutTests extends GameTestInstance {
  private final boolean walking;

  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:rootsnout_environment"));
    event.registerTest(Identifier.parse("examplemod:rootsnout_pull"),
        new RootsnoutTests(new TestData<>(env, Level.OVERWORLD,
            Identifier.parse("examplemod:empty_drop_test"), 160, 0, true, Rotation.NONE,
            false, 1, 1, false, 0), false));
    event.registerTest(Identifier.parse("examplemod:rootsnout_approach"),
        new RootsnoutTests(new TestData<>(env, Level.OVERWORLD,
            Identifier.parse("examplemod:empty_drop_test"), 160, 0, true, Rotation.NONE,
            false, 1, 1, false, 0), true));
  }

  private RootsnoutTests(TestData<Holder<TestEnvironmentDefinition<?>>> data, boolean walking) {
    super(data);
    this.walking = walking;
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal(walking ? "Rootsnout approaches on foot"
        : "Rootsnout pull, cancellation, replacement and a free release");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    if (walking) {
      approach(h, level);
      return;
    }
    var rules = level.getGameRules();
    boolean grief = rules.get(GameRules.MOB_GRIEFING);
    try {
      rules.set(GameRules.MOB_GRIEFING, true, level.getServer());
      verify(h, level);
    } finally {
      rules.set(GameRules.MOB_GRIEFING, grief, level.getServer());
    }
    h.succeed();
  }

  /** Unlike the close-up client captures, this real-time case never parks or freezes the helper. */
  private static void approach(GameTestHelper h, ServerLevel level) {
    var target = h.absolutePos(new BlockPos(3, 2, 6));
    for (int x = 0; x < 8; x++)
      for (int z = 0; z < 8; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(target.getX() + 2.5, target.getY(), target.getZ() + .5);
    var roots = ItemStack.EMPTY;
    player.setItemInHand(MAIN_HAND, roots);
    var study = place(level, target, GeodeShell.unopened(SpecimenVolume.Deposit.WOODED));
    var v = study.volume();
    var brush = PhysicalGeodeRoute.next(v, 0, false);
    check(h, brush != null && brush.tool() == SpecimenVolume.Tool.BRUSH, "physical root contact");
    var prepared = study.packed();
    SpecimenBlockEntity.write(prepared, v.work(brush.cell(), brush.side(), brush.tool()));
    study.place(prepared);
    check(h, study.volume().pullReady(), "physical knot survived packing");
    var mob = h.spawn(RootsnoutContent.ROOTSNOUT.get(), new BlockPos(3, 2, 2));
    var start = Vec3.atBottomCenterOf(target.north(4));
    var stand = Vec3.atBottomCenterOf(target.north(2));
    mob.snapTo(start.x, start.y, start.z, 0, 0);
    mob.setDeltaMovement(Vec3.ZERO);
    mob.setOnGround(true);

    var rules = level.getGameRules();
    boolean grief = rules.get(GameRules.MOB_GRIEFING);
    rules.set(GameRules.MOB_GRIEFING, true, level.getServer());
    boolean[] seen = new boolean[3];
    h.runAfterDelay(100, () -> {
      rules.set(GameRules.MOB_GRIEFING, grief, level.getServer());
      check(h, seen[0] && seen[1] && !seen[2] && !study.volume().braided() && roots.isEmpty(),
          "Walk the lead, then brace exactly at the knot. Position " + mob.position()
              + ", observations " + Arrays.toString(seen));
      h.succeed();
    });
    level.setBlockAndUpdate(target.north(2), Blocks.STONE.defaultBlockState());
    click(h, player, target);
    mob.advance(level);
    check(h, mob.getDeltaMovement().lengthSqr() == 0 && mob.pullTicks() == 0,
        "Do not approach a blocked stance");
    level.removeBlock(target.north(2), false);
    click(h, player, target);
    h.onEachTick(() -> {
      if (mob.pullTicks() > 0) {
        seen[1] = true;
        if (mob.position().distanceToSqr(stand) > 1e-6 || mob.raisedPull()) seen[2] = true;
      } else if (!seen[1] && mob.getZ() > start.z + .25 && mob.getZ() < stand.z - .25) {
        seen[0] = true;
      }
    });
  }

  private static void verify(GameTestHelper h, ServerLevel level) {
    var target = h.absolutePos(new BlockPos(3, 2, 5));
    for (int x = 0; x < 8; x++)
      for (int z = 0; z < 8; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(target.getX() + 2.5, target.getY(), target.getZ() + .5);
    var roots = new ItemStack(Items.HANGING_ROOTS, 4);
    player.setItemInHand(MAIN_HAND, roots);
    var mob = h.spawn(RootsnoutContent.ROOTSNOUT.get(), new BlockPos(3, 2, 3));
    mob.setNoAi(true);
    var stand = Vec3.atBottomCenterOf(target.north(2));
    mob.snapTo(stand.x, stand.y, stand.z, 0, 0);
    var selected = RegionalStudies.sample(3L, SpecimenVolume.Deposit.WOODED);
    selected.set(DataComponents.CUSTOM_NAME, Component.literal("Old hollow"));
    var study = place(level, target, selected);
    click(h, player, target);
    mob.advance(level);
    check(h, mob.pullTicks() == 0 && roots.getCount() == 4, "Brush before offering roots");

    var ready = study.volume().work(SpecimenVolume.cell(8, 9, 0),
        Direction.NORTH, SpecimenVolume.Tool.BRUSH);
    check(h, ready.pullReady(), "Brushing the north mat opens the muzzle gap");
    SpecimenBlockEntity.write(selected, ready);
    study.place(selected);
    var rules = level.getGameRules();
    rules.set(GameRules.MOB_GRIEFING, false, level.getServer());
    click(h, player, target);
    mob.advance(level);
    check(h, mob.pullTicks() == 0, "Mob griefing is required before approach");
    rules.set(GameRules.MOB_GRIEFING, true, level.getServer());

    // Change one precondition just before contact. Nothing may alter the find early.
    var stone = target.north();
    for (int i = 0; i < 6; i++) {
      click(h, player, target);
      for (int tick = 1; tick < Rootsnout.RELEASE; tick++) mob.advance(level);
      check(h, mob.pullTicks() == 39 && !mob.raisedPull() && study.volume().pullReady(),
          "Still bracing before contact " + i);
      switch (i) {
        case 0 -> level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        case 1 -> player.snapTo(target.getX() + 12, target.getY(), target.getZ());
        case 2 -> rules.set(GameRules.MOB_GRIEFING, false, level.getServer());
        case 3 -> player.getAbilities().mayBuild = false;
        case 4 -> study.place(selected);
        case 5 -> {
          var packed = study.pickup();
          level.removeBlock(target, false);
          study = place(level, target, packed);
        }
      }
      mob.advance(level);
      check(h, mob.pullTicks() == 0 && study.volume().pullReady() && roots.getCount() == 4
          && player.getMainHandItem().getCount() == 4, "Interrupted order is free " + i);
      level.setBlockAndUpdate(stone, Blocks.AIR.defaultBlockState());
      player.snapTo(target.getX() + 2.5, target.getY(), target.getZ() + .5);
      player.setItemInHand(MAIN_HAND, roots);
      rules.set(GameRules.MOB_GRIEFING, true, level.getServer());
      player.getAbilities().mayBuild = true;
    }

    var second = h.spawn(RootsnoutContent.ROOTSNOUT.get(), new BlockPos(6, 2, 3));
    player.setItemInHand(MAIN_HAND, new ItemStack(Items.BRUSH));
    var before = ArtifactProfile.read(study.packed());
    click(h, player, target);
    click(h, player, target);
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    for (int tick = 1; tick <= 61; tick++) {
      mob.advance(level);
      second.advance(level);
      check(h, second.pullTicks() == 0 && roots.getCount() == 4,
          "One grazer keeps working after the hand changes");
    }
    check(h, !study.volume().braided() && study.volume().condition() == ready.condition()
        && study.strokes() == 0 && study.volume().cleared() > ready.cleared() + 700
        && before.equals(ArtifactProfile.read(study.packed()))
        && Component.literal("Old hollow").equals(study.packed().get(DataComponents.CUSTOM_NAME))
        && !SpecimenBlockEntity.read(study.packed()).braided(), "Release preserves the named study");
    second.discard();

    level.setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
    var high = place(level, target.above(), selected);
    var west = Vec3.atBottomCenterOf(target.west(2));
    mob.snapTo(west.x, west.y, west.z, -90, 0);
    player.setItemInHand(MAIN_HAND, roots);
    click(h, player, target.above());
    for (int tick = 1; tick <= 40; tick++) mob.advance(level);
    check(h, mob.raisedPull() && mob.pullTicks() == 40 && !high.volume().braided()
        && roots.getCount() == 4, "West side pedestal pull keeps the optional lure");
    mob.discard();
  }

  private static SpecimenBlockEntity place(ServerLevel level, BlockPos pos, ItemStack stack) {
    level.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState());
    var study = (SpecimenBlockEntity) level.getBlockEntity(pos);
    study.place(stack);
    return study;
  }

  private static void click(GameTestHelper h, ServerPlayer player, BlockPos target) {
    var hit = h.getLevel().clip(new ClipContext(player.getEyePosition(), Vec3.atCenterOf(target),
        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    check(h, hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(target),
        "Test player must actually see the specimen");
    var event = new PlayerInteractEvent.RightClickBlock(player, MAIN_HAND, target, hit);
    NeoForge.EVENT_BUS.post(event);
    check(h, event.isCanceled(), "Offering on a braid cannot accidentally place a root");
  }

  private static void check(GameTestHelper h, boolean condition, String message) {
    if (!condition) throw h.assertionException(message);
  }
}
