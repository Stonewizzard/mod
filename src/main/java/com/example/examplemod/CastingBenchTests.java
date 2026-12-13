package com.example.examplemod;

import static com.example.examplemod.CastingBenchBlockEntity.Stage.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL;

import com.example.examplemod.CastingBenchBlockEntity.Stage;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class CastingBenchTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:casting_environment"));
    event.registerTest(
        Identifier.parse("examplemod:casting_bench"),
        new CastingBenchTests(
            new TestData<>(
                env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
                100, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private CastingBenchTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Casting bench interruptions, water cost and concurrent collection");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 2, 3));
    var smith = h.makeMockServerPlayerInLevel();
    var helper = h.makeMockServerPlayerInLevel();
    for (var player : new ServerPlayer[] {smith, helper}) {
      player.setGameMode(GameType.SURVIVAL);
      player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() - 2);
    }
    var test = new Trial(h, pos);
    var brick = AncientForgeContent.BRICKS.get().defaultBlockState();
    var lava = Blocks.LAVA_CAULDRON.defaultBlockState();
    var water = Blocks.WATER_CAULDRON.defaultBlockState();
    var ancient = new ItemStack(AncientAnvilContent.INGOT.get());
    ancient.set(DataComponents.CUSTOM_NAME, Component.literal("West gallery"));
    var copper = new ItemStack(Items.COPPER_INGOT);
    copper.set(DataComponents.CUSTOM_NAME, Component.literal("Old quarry"));

    level.setBlock(pos, CastingBenchContent.BLOCK.get().defaultBlockState(), 3);
    smith.setItemInHand(MAIN_HAND, ancient.copy());
    test.use(smith);
    level.setBlock(pos.below(), brick, 3);
    test.use(smith);
    test.check(test.bench().stage() == EMPTY && ItemStack.matches(smith.getMainHandItem(), ancient),
        "Missing support or heat must leave the ingot in hand");
    level.setBlock(pos.east(), lava, 3);
    test.use(smith);
    test.check(smith.getMainHandItem().isEmpty(), "Accept a single Ancient Ingot");
    test.use(smith);
    test.check(ItemStack.matches(smith.getMainHandItem(), ancient) && test.bench().stage() == EMPTY,
        "An incomplete load can be withdrawn with its name");
    test.use(smith);
    test.checkpoint(LOADING, ancient, ItemStack.EMPTY);
    helper.setItemInHand(MAIN_HAND, ancient.copy());
    test.use(helper);
    test.check(ItemStack.matches(helper.getMainHandItem(), ancient), "Reject a duplicate ingot");
    helper.setItemInHand(MAIN_HAND, copper.copyWithCount(2));
    test.use(helper);
    test.use(helper);
    test.check(ItemStack.matches(helper.getMainHandItem(), copper), "Reserve only one copper");
    helper.setItemInHand(MAIN_HAND, ItemStack.EMPTY);

    test.advance(37);
    level.destroyBlock(pos.east(), false);
    test.advance(20);
    test.check(test.bench().paused() && test.bench().ticks() == 37, "Missing lava pauses heating");
    test.checkpoint(HEATING, ancient, copper);
    level.setBlock(pos.east(), lava, 3);
    test.advance(62);
    test.use(smith);
    test.check(test.bench().stage() == HEATING && test.bench().ticks() == 99,
        "No early tipping or restarted heat after reload");
    test.advance(40);
    test.checkpoint(MOLTEN, ancient, copper);
    test.use(smith);
    test.use(helper);
    test.advance(23);
    test.checkpoint(POURING, ancient, copper);
    test.advance(21);
    test.check(test.bench().stage() == POURING, "Wait for the last tick of the pour");
    test.advance(30);
    test.checkpoint(CAST, ancient, copper);
    test.use(smith);
    test.check(test.bench().stage() == CAST, "The casting waits for a water cauldron");
    level.setBlock(pos.west(), water.setValue(LEVEL, 3), 3);
    helper.setGameMode(GameType.ADVENTURE);
    test.use(helper);
    test.check(test.bench().stage() == CAST && level.getBlockState(pos.west()).getValue(LEVEL) == 3,
        "A player without build permission cannot spend water");
    helper.setGameMode(GameType.SURVIVAL);
    test.use(smith);
    test.use(helper);
    test.check(level.getBlockState(pos.west()).getValue(LEVEL) == 2,
        "Simultaneous attempts spend one water level");
    test.advance(17);
    level.destroyBlock(pos.below(), false);
    test.advance(15);
    test.check(test.bench().ticks() == 17 && test.bench().paused(), "Broken support pauses cooling");
    test.checkpoint(QUENCHING, ancient, copper);
    level.setBlock(pos.below(), brick, 3);
    test.advance(52);
    test.check(test.bench().stage() == QUENCHING && test.bench().ticks() == 69,
        "No output before the last tick of cooling");
    test.advance(1);
    var connector = new ItemStack(ForgedFittings.item(3));
    test.checkpoint(READY, connector, ItemStack.EMPTY);
    test.use(helper);
    test.use(smith);
    test.check(test.bench().stage() == EMPTY && ItemStack.matches(helper.getMainHandItem(), connector)
            && PickaxeRefit.slot(helper.getMainHandItem()) == 3
            && !ComponentWork.component(helper.getMainHandItem())
            && smith.getMainHandItem().isEmpty() && smith.containerMenu == smith.inventoryMenu
            && level.getBlockState(pos.east()).is(Blocks.LAVA_CAULDRON)
            && level.getBlockState(pos.west()).getValue(LEVEL) == 2,
        "One cooled blank, no menu, no second water charge and reusable lava");
    test.checkpoint(EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);

    // Face east so the cauldrons line up on a different axis. Start with copper this time.
    level.setBlock(pos, CastingBenchContent.BLOCK.get().defaultBlockState()
        .setValue(CastingBenchBlock.FACING, Direction.EAST), 3);
    level.setBlock(pos.south(), lava, 3);
    level.setBlock(pos.north(), water.setValue(LEVEL, 1), 3);
    smith.setItemInHand(MAIN_HAND, copper.copy());
    test.use(smith);
    test.check(smith.getMainHandItem().isEmpty(), "Accept copper first on a rotated bench");
    smith.setItemInHand(MAIN_HAND, ancient.copy());
    test.use(smith);
    test.advance(100);
    test.use(smith);
    test.advance(45);
    // Two benches sharing a single remaining measure must not both cool.
    var neighbor = pos.north(2);
    var other = new Trial(h, neighbor);
    level.setBlock(neighbor.below(), brick, 3);
    level.setBlock(neighbor.north(), lava, 3);
    level.setBlock(neighbor, CastingBenchContent.BLOCK.get().defaultBlockState()
        .setValue(CastingBenchBlock.FACING, Direction.WEST), 3);
    helper.setItemInHand(MAIN_HAND, ancient.copy());
    other.use(helper);
    helper.setItemInHand(MAIN_HAND, copper.copy());
    other.use(helper);
    other.advance(100);
    other.use(helper);
    other.advance(45);
    test.use(smith);
    other.use(helper);
    test.check(level.getBlockState(pos.north()).is(Blocks.CAULDRON)
            && test.bench().stage() == QUENCHING && other.bench().stage() == CAST,
        "Spend the last shared measure once and leave the second casting intact");
    test.advance(70);
    test.use(smith);
    test.check(ItemStack.matches(smith.getMainHandItem(), connector), "Finish with paid water");
    h.succeed();
  }

  private record Trial(GameTestHelper h, BlockPos pos) {
    CastingBenchBlockEntity bench() {
      return (CastingBenchBlockEntity) h.getLevel().getBlockEntity(pos);
    }

    void use(ServerPlayer player) {
      var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, .0625, 0), Direction.UP, pos, false);
      player.gameMode.useItemOn(player, h.getLevel(), player.getMainHandItem(), MAIN_HAND, hit);
    }

    void advance(int ticks) {
      var level = h.getLevel();
      var state = level.getBlockState(pos);
      var ticker = CastingBenchContent.BLOCK.get().getTicker(level, state, CastingBenchContent.ENTITY.get());
      check(ticker != null, "A server ticker must drive the bench");
      for (int i = 0; i < ticks; i++) ticker.tick(level, pos, state, bench());
    }

    // Test the two interruption paths from exactly the same snapshot. Discard all refunds
    // before resuming from the save, so they cannot enter the second path.
    void checkpoint(Stage stage, ItemStack first, ItemStack second) {
      var level = h.getLevel();
      var current = bench();
      check(current.stage() == stage, "Expected " + stage + ", got " + current.stage());
      var state = current.getBlockState();
      var data = current.saveWithFullMetadata(level.registryAccess());
      level.destroyBlock(pos, true);
      var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(.2));
      var stacks = drops.stream().map(ItemEntity::getItem)
          .filter(stack -> !stack.is(CastingBenchContent.BLOCK.get().asItem())).toList();
      int count = (first.isEmpty() ? 0 : 1) + (second.isEmpty() ? 0 : 1);
      check(stacks.size() == count
              && (first.isEmpty() || stacks.stream().anyMatch(s -> ItemStack.matches(first, s)))
              && (second.isEmpty() || stacks.stream().anyMatch(s -> ItemStack.matches(second, s))),
          "Break at " + stage + " must return only the exact reserved batch or finished piece");
      drops.forEach(ItemEntity::discard);
      level.setBlock(pos, state, 3);
      var restored = BlockEntity.loadStatic(pos, state, data, level.registryAccess());
      check(restored instanceof CastingBenchBlockEntity, "Decode casting bench at " + stage);
      level.setBlockEntity(restored);
      check(bench().stage() == stage && data.equals(bench().saveWithFullMetadata(level.registryAccess())),
          "Reload " + stage + " with exact progress and paid contents");
    }

    void check(boolean pass, String reason) {
      if (!pass) throw h.assertionException(reason);
    }
  }
}
