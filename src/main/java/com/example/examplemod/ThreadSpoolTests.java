package com.example.examplemod;

import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.InteractionHand.OFF_HAND;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class ThreadSpoolTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:thread_environment"));
    event.registerTest(Identifier.parse("examplemod:private_thread"),
        new ThreadSpoolTests(new TestData<>(env, Level.OVERWORLD,
            Identifier.parse("examplemod:empty_drop_test"), 100, 0, true, Rotation.NONE,
            false, 1, 1, false, 0)));
  }

  private ThreadSpoolTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Private Thread Spool path, duration and payment");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    var corner = h.absolutePos(new BlockPos(1, 2, 1));
    var path = List.of(corner.east(2), corner.east(), corner, corner.south(), corner.south(2));
    for (var p : path) level.setBlockAndUpdate(p.below(), Blocks.STONE.defaultBlockState());
    routes(h, path);

    int price = RunicCosts.trail();
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    var spool = new ItemStack(ThreadContent.SPOOL.get());
    player.setItemInHand(MAIN_HAND, spool);
    player.giveExperiencePoints(price - 1);
    step(player, path.getFirst());
    use(player);
    check(h, ThreadSpoolItem.remaining(player) == 0
        && AnvilExperience.available(player) == price - 1, "Empty history is free");
    for (var p : path) step(player, p);
    check(h, ThreadSpoolItem.steps(player) == 4 && ThreadSpoolItem.turns(player) == 1,
        "Held walk records the bend");
    use(player);
    check(h, ThreadSpoolItem.remaining(player) == 0
        && AnvilExperience.available(player) == price - 1, "No fractional payment");

    // Start one point into levels 17 and 32, just across both changes of XP curve.
    for (int start : new int[] {395, 1629}) {
      player.giveExperiencePoints(start - AnvilExperience.available(player));
      check(h, AnvilExperience.available(player) == start, "Test XP balance");
      var blockage = path.get(3).above();
      level.setBlockAndUpdate(blockage, Blocks.STONE.defaultBlockState());
      use(player);
      check(h, ThreadSpoolItem.remaining(player) == 0 && AnvilExperience.available(player) == start,
          "No charge for blocked first step");
      level.setBlockAndUpdate(blockage, Blocks.AIR.defaultBlockState());
      player.setShiftKeyDown(true);
      use(player);
      player.setShiftKeyDown(false);
      check(h, AnvilExperience.available(player) == start, "Inspecting the spool costs nothing");
      use(player);
      use(player);
      check(h, ThreadSpoolItem.remaining(player) == 400
          && AnvilExperience.available(player) == start - price,
          "A repeated click cannot double charge or round to a whole level");
      for (int i = 0; i < 399; i++) ThreadSpoolItem.update(player);
      check(h, ThreadSpoolItem.remaining(player) == 1, "Private trail lasts twenty seconds");
      ThreadSpoolItem.update(player);
      check(h, ThreadSpoolItem.remaining(player) == 0, "Private trail expires");
    }

    var core = h.absolutePos(new BlockPos(4, 2, 4));
    level.setBlockAndUpdate(core, AncientAnvilContent.ANVIL.get().defaultBlockState());
    AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
    var bank = (AncientAnvilBlockEntity) level.getBlockEntity(core);
    var rod = new ItemStack(RunicContent.ROD.get());
    player.setItemInHand(MAIN_HAND, rod);
    player.setItemInHand(OFF_HAND, spool);
    LinkingRodItem.select(player, rod, core);
    rod.getItem().use(level, player, MAIN_HAND);
    check(h, RunicLink.read(spool).bound() && RunicLink.read(spool).equals(RunicLink.read(rod)),
        "Using the rod in air binds the offhand spool");
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    int carried = AnvilExperience.available(player);
    spool.getItem().use(level, player, OFF_HAND);
    check(h, ThreadSpoolItem.remaining(player) == 0 && AnvilExperience.available(player) == carried,
        "A rich player cannot substitute carried XP for an empty bank");
    bank.insertExperience(price, false);
    spool.getItem().use(level, player, OFF_HAND);
    check(h, ThreadSpoolItem.remaining(player) == 400 && bank.storedExperience() == 0
        && AnvilExperience.available(player) == carried, "A bound trail spends only the selected bank");

    player.setItemInHand(OFF_HAND, ItemStack.EMPTY);
    ThreadSpoolItem.update(player);
    var other = h.makeMockServerPlayerInLevel();
    other.setGameMode(GameType.SURVIVAL);
    other.setItemInHand(MAIN_HAND, spool);
    other.giveExperiencePoints(100);
    step(other, path.getLast());
    use(other);
    check(h, ThreadSpoolItem.steps(other) == 0 && ThreadSpoolItem.stitches(other) == 0
        && ThreadSpoolItem.steps(player) == 0 && ThreadSpoolItem.remaining(player) == 0,
        "Changing holder clears the first player's history and reveals nothing");
    step(other, path.get(3));
    level.setBlockAndUpdate(core, Blocks.AIR.defaultBlockState());
    use(other);
    check(h, ThreadSpoolItem.remaining(other) == 0 && AnvilExperience.available(other) == 100,
        "A broken link never falls back to carried XP");
    h.succeed();
  }

  private static void routes(GameTestHelper h, List<BlockPos> path) {
    var level = h.getLevel();
    var route = new ThreadRoute();
    for (var p : path) route.sample(level, p);
    var reversed = route.reverse(level, path.getLast());
    check(h, reversed.equals(path.reversed()), "Retrace the actual branch in reverse");
    var moving = route.reverse(level, path.getLast());
    level.setBlockAndUpdate(path.getLast().below(), Blocks.AIR.defaultBlockState());
    ThreadRoute.advance(level, moving, path.get(3), 3);
    check(h, moving.equals(path.reversed().subList(1, 5)), "Lost ground behind cannot cut the trail ahead");
    level.setBlockAndUpdate(path.getLast().below(), Blocks.STONE.defaultBlockState());
    level.setBlockAndUpdate(path.getFirst().below(), Blocks.AIR.defaultBlockState());
    ThreadRoute.advance(level, moving, path.get(3), 3);
    check(h, moving.size() == 4, "Leave the unseen tail for the next visible window");
    ThreadRoute.advance(level, moving, path.get(2), 3);
    check(h, moving.equals(List.of(path.get(2), path.get(1))), "Stop before newly visible missing ground");
    level.setBlockAndUpdate(path.getFirst().below(), Blocks.STONE.defaultBlockState());
    var floor = path.get(2).below();
    level.setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
    ThreadRoute.clip(level, reversed);
    check(h, reversed.equals(path.reversed().subList(0, 2)), "Clip a paid trail at missing terrain");
    level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
    route.sample(level, path.get(3));
    check(h, route.steps() == 3, "Backtracking erases duplicate arrows");
    route.sample(level, path.getFirst());
    check(h, route.steps() == 0, "A teleport cannot join two walks");
    var remote = new BlockPos(22000000, floor.getY(), 22000000);
    check(h, !level.hasChunkAt(remote) && !ThreadRoute.walkable(level, remote)
        && !level.hasChunkAt(remote), "An unloaded route cannot force a chunk load");
    var tread = path.get(2);
    level.setBlockAndUpdate(tread, Blocks.STONE_SLAB.defaultBlockState());
    check(h, ThreadRoute.surface(level, tread) == tread.getY() + .5,
        "Stitches rise above bottom slabs");
    var approach = path.get(1);
    var stride = new ThreadRoute();
    stride.sample(level, approach);
    stride.sample(level, tread);
    check(h, stride.steps() == 1, "A dry half-step joins the walk");
    level.setBlockAndUpdate(approach.above(2), Blocks.STONE.defaultBlockState());
    check(h, stride.reverse(level, tread).size() == 1,
        "A low overhang beside a slab stops a returning player");
    level.setBlockAndUpdate(approach.above(2), Blocks.AIR.defaultBlockState());
    level.setBlockAndUpdate(tread.above(2), Blocks.STONE.defaultBlockState());
    check(h, !ThreadRoute.walkable(level, tread), "A slab needs room above the player's head");
    level.setBlockAndUpdate(tread.above(2), Blocks.AIR.defaultBlockState());
    level.setBlockAndUpdate(tread, Blocks.MOSS_CARPET.defaultBlockState());
    check(h, ThreadRoute.surface(level, tread) == tread.getY() + 1 / 16d,
        "A carpet preserves the trail at its actual height");
    level.setBlockAndUpdate(tread, Blocks.STONE_STAIRS.defaultBlockState());
    check(h, !ThreadRoute.walkable(level, tread), "Never guess a split stair's lower tread");
    level.setBlockAndUpdate(tread, Blocks.AIR.defaultBlockState());
    var winding = new ThreadRoute();
    for (int i = 0; i < 80; i++) winding.remember(new BlockPos(i / 2, 0, (i + 1) / 2));
    check(h, winding.turns() == 32, "Keep the most recent 32 turns");
  }

  private static void step(ServerPlayer player, BlockPos pos) {
    player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
    player.setOnGround(true);
    ThreadSpoolItem.update(player);
  }

  private static void use(ServerPlayer player) {
    player.getMainHandItem().getItem().use(player.level(), player, MAIN_HAND);
  }

  private static void check(GameTestHelper h, boolean condition, String message) {
    if (!condition) throw h.assertionException(message);
  }
}
