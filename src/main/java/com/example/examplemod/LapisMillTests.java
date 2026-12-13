package com.example.examplemod;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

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
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class LapisMillTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:lapis_mill_environment"));
    event.registerTest(
        Identifier.parse("examplemod:lapis_mill"),
        new LapisMillTests(
            new TestData<>(
                env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
                100, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private LapisMillTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Lapis funding, interruptions, stale banks and concurrent use");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 2, 5));
    var core = pos.north(3);
    var trial = new Trial(h, pos);
    var bank = trial.bank(core);
    var player = h.makeMockServerPlayerInLevel();
    var other = h.makeMockServerPlayerInLevel();
    var gem = new ItemStack(Items.LAPIS_LAZULI);
    gem.set(DataComponents.CUSTOM_NAME, Component.literal("Miner's blue"));
    for (var p : new ServerPlayer[] {player, other}) {
      p.setGameMode(GameType.SURVIVAL);
      p.snapTo(pos.getX() + 2, pos.getY(), pos.getZ() + .5);
    }
    player.giveExperiencePoints(31);
    var link = RunicLink.select(player, core);
    trial.check(link.bound(), "Select a real anvil");
    level.setBlock(pos, RunicContent.MILL.get().defaultBlockState(), 3);
    trial.stone(Direction.WEST, Direction.EAST);
    trial.stone(Direction.EAST, Direction.EAST);
    player.setItemInHand(MAIN_HAND, gem.copyWithCount(2));
    trial.use(player);
    trial.use(player);
    trial.check(trial.mill().loaded() && ItemStack.matches(gem, player.getMainHandItem()),
        "Hold one lapis, reject extras");
    var rod = new ItemStack(RunicContent.ROD.get());
    link.write(rod);
    player.setItemInHand(MAIN_HAND, rod);
    trial.use(player);
    trial.check(trial.mill().link().equals(link), "Bind a loaded mill with the linking rod");
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    trial.use(player);
    trial.check(!trial.mill().active() && trial.mill().loaded(), "Reject a reversed arrow");
    trial.stone(Direction.EAST, Direction.WEST);
    trial.use(player);
    trial.advance(23);
    trial.check(trial.mill().active() && trial.mill().ticks() == 23, "Start a valid pair");
    trial.reload();
    trial.check(!trial.mill().active() && trial.mill().loaded() && trial.mill().bound()
            && bank.storedExperience() == 0,
        "Reload preserves the gem and bank, requiring a fresh operator");
    trial.use(player);
    trial.advance(47);
    level.destroyBlock(pos.west(), false);
    trial.advance(1);
    trial.check(!trial.mill().active() && trial.mill().loaded() && bank.storedExperience() == 0,
        "Losing a stone at contact cannot consume or credit");
    trial.stone(Direction.WEST, Direction.EAST);
    trial.use(player);
    player.snapTo(pos.getX() + 7, pos.getY(), pos.getZ() + .5);
    trial.advance(48);
    trial.check(!trial.mill().active() && trial.mill().loaded() && bank.storedExperience() == 0,
        "Walking away releases the reserved gem");
    player.snapTo(pos.getX() + 2, pos.getY(), pos.getZ() + .5);
    trial.use(player);
    trial.advance(16);
    var stale = trial.mill();
    level.destroyBlock(pos, true);
    LapisMillBlockEntity.tick(level, pos, stale.getBlockState(), stale);
    var refunds = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(.2)).stream()
        .filter(item -> item.getItem().is(Items.LAPIS_LAZULI)).toList();
    trial.check(refunds.size() == 1 && ItemStack.matches(refunds.getFirst().getItem(), gem)
            && bank.storedExperience() == 0,
        "Breaking a working slab gives back the original named gem exactly once");
    refunds.getFirst().discard();

    level.setBlock(pos, RunicContent.MILL.get().defaultBlockState(), 3);
    level.destroyBlock(pos.east(), false);
    level.destroyBlock(pos.west(), false);
    trial.stone(Direction.NORTH, Direction.SOUTH);
    trial.stone(Direction.SOUTH, Direction.NORTH);
    trial.check(trial.mill().axis() == Direction.Axis.Z, "Rotate the pattern a quarter turn");
    player.setItemInHand(MAIN_HAND, gem.copy());
    trial.use(player);
    trial.use(player);
    trial.check(!trial.mill().active() && trial.mill().loaded(), "No generation without binding");
    trial.check(trial.mill().bind(player, link, trial.hit()), "Relink the new slab");
    int space = bank.experienceCapacity();
    bank.insertExperience(space, false);
    trial.use(player);
    trial.check(!trial.mill().active() && trial.mill().loaded() && bank.storedExperience() == space,
        "Reject a full bank before motion");
    bank.extractExperience(8, false);
    trial.use(player);
    trial.advance(47);
    bank.insertExperience(1, false);
    trial.advance(1);
    trial.check(!trial.mill().active() && trial.mill().loaded()
            && bank.storedExperience() == space - 7,
        "Never partially credit when another source fills the bank");
    player.setShiftKeyDown(true);
    trial.use(player);
    player.setShiftKeyDown(false);
    trial.check(ItemStack.matches(gem, player.getMainHandItem()), "Reclaim the unchanged gem");
    bank.extractExperience(space, false);
    trial.use(player);
    trial.use(player);
    trial.advance(47);
    level.destroyBlock(core, false);
    bank = trial.bank(core);
    trial.advance(1);
    trial.check(bank.storedExperience() == 0 && trial.mill().loaded() && !trial.mill().active(),
        "A replacement anvil at the same position must not inherit a deposit");
    trial.check(trial.mill().bind(player, RunicLink.select(player, core), trial.hit()),
        "Choose the new bank deliberately");
    trial.use(player);
    trial.use(other);
    trial.check(!trial.mill().bind(other, RunicLink.UNBOUND, trial.hit()), "Lock the live target");
    trial.advance(47);
    trial.check(trial.mill().loaded() && bank.storedExperience() == 0, "Wait for contact");
    trial.advance(1);
    trial.check(!trial.mill().loaded() && trial.mill().active() && bank.storedExperience() == 8,
        "One gem funds eight bank points at impact");
    trial.use(other);
    trial.advance(16);
    trial.reload();
    trial.advance(64);
    trial.check(!trial.mill().active() && !trial.mill().loaded() && bank.storedExperience() == 8
            && AnvilExperience.available(player) == 31 && other.getMainHandItem().isEmpty(),
        "Release, duplicate clicks and reload cannot pay twice or alter carried XP");
    level.destroyBlock(pos, true);
    trial.check(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(.2)).stream()
            .noneMatch(item -> item.getItem().is(Items.LAPIS_LAZULI)),
        "No refund after payment");
    h.succeed();
  }

  private record Trial(GameTestHelper h, BlockPos pos) {
    void check(boolean value, String reason) {
      if (!value) throw h.assertionException(reason);
    }

    AncientAnvilBlockEntity bank(BlockPos core) {
      var level = h.getLevel();
      level.setBlockAndUpdate(core, AncientAnvilContent.ANVIL.get().defaultBlockState());
      AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
      return (AncientAnvilBlockEntity) level.getBlockEntity(core);
    }

    LapisMillBlockEntity mill() {
      return (LapisMillBlockEntity) h.getLevel().getBlockEntity(pos);
    }

    void stone(Direction side, Direction facing) {
      h.getLevel().setBlock(pos.relative(side),
          RunicContent.STONE.get().defaultBlockState().setValue(GrindingStoneBlock.FACING, facing), 3);
    }

    BlockHitResult hit() {
      return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    }

    void use(ServerPlayer p) {
      p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), MAIN_HAND, hit());
    }

    void advance(int count) {
      var level = h.getLevel();
      var state = level.getBlockState(pos);
      var ticker = RunicContent.MILL.get().getTicker(level, state, RunicContent.MILL_ENTITY.get());
      check(ticker != null, "Register the server ticker");
      for (int i = 0; i < count; i++) ticker.tick(level, pos, state, mill());
    }

    void reload() {
      var level = h.getLevel();
      var restored = BlockEntity.loadStatic(pos, level.getBlockState(pos),
          mill().saveWithFullMetadata(level.registryAccess()), level.registryAccess());
      check(restored instanceof LapisMillBlockEntity, "Load the saved mill");
      level.setBlockEntity(restored);
    }
  }
}
