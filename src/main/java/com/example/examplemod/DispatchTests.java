package com.example.examplemod;

import static com.example.examplemod.DispatchContent.*;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.TriState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;

public final class DispatchTests {
  private DispatchTests() {}

  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(id("dispatch_environment"));
    event.registerTest(id("barrel_dispatch"), new Test(new TestData<>(
        env, Level.OVERWORLD, id("empty_drop_test"), 100, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private static Identifier id(String path) {
    return Identifier.fromNamespaceAndPath(ExampleMod.MODID, path);
  }

  private static final class Test extends GameTestInstance {
    Test(TestData<Holder<TestEnvironmentDefinition<?>>> data) { super(data); }
    @Override public MapCodec<? extends GameTestInstance> codec() { return MapCodec.unit(this); }
    @Override protected MutableComponent typeDescription() {
      return Component.literal("Six barrel inscriptions, rim targeting, payment, rollback and removal");
    }

    @Override
    public void run(GameTestHelper h) {
      var level = h.getLevel();
      var core = h.absolutePos(new BlockPos(3, 2, 3));
      var at = core.south(3);
      var receiver = at.north();
      var player = h.makeMockServerPlayerInLevel();
      player.setGameMode(GameType.SURVIVAL);
      player.snapTo(at.getX() - 1, at.getY(), at.getZ() + .5);
      level.setBlockAndUpdate(core, AncientAnvilContent.ANVIL.get().defaultBlockState());
      AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
      var bank = (AncientAnvilBlockEntity) level.getBlockEntity(core);
      int price = RunicCosts.dispatch();
      bank.insertExperience(price, false);
      var rod = new ItemStack(RunicContent.ROD.get());
      player.setItemInHand(MAIN_HAND, rod);
      LinkingRodItem.select(player, rod, core);
      var selection = RunicLink.read(rod);
      check(h, selection.bound(), "The rod should now select the manually filled anvil");

      level.setBlockAndUpdate(at, Blocks.BARREL.defaultBlockState());
      var original = (BarrelBlockEntity) level.getBlockEntity(at);
      var front = center(at, NORTH);
      click(player, front);
      check(h, !etched(original, NORTH), "A linking rod must never create an inscription");
      player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      check(h, !click(player, front), "Ordinary barrel access must still work");
      var stylus = new ItemStack(STYLUS.get());
      player.setItemInHand(MAIN_HAND, stylus);
      for (var face : Direction.values()) {
        check(h, click(player, center(at, face)) && etched(original, face),
            "Missing Dispatch mark on " + face);
      }
      check(h, level.getBlockState(receiver).isAir(), "An inscription must never occupy the receiver cell");
      player.setItemInHand(MAIN_HAND, rod);
      click(player, front);
      var saved = original.saveWithFullMetadata(level.registryAccess());
      var source = (BarrelBlockEntity) BlockEntity.loadStatic(
          at, original.getBlockState(), saved, level.registryAccess());
      level.setBlockEntity(source);
      for (var face : Direction.values()) {
        check(h, etched(source, face) && bound(source, face) == (face == NORTH),
            "Missing or duplicated link after saving all six faces");
      }
      check(h, selection.equals(link(source, NORTH)), "The bank identity must survive reload");
      for (var surface : Direction.values()) {
        for (var side : Direction.values()) {
          if (surface.getAxis() == side.getAxis()) continue;
          var p = center(at, surface).getLocation().add(
              side.getStepX() * .4, side.getStepY() * .4, side.getStepZ() * .4);
          var rim = new BlockHitResult(p, surface, at, false);
          check(h, Dispatch.select(source, rim) == side, "Wrong rim on " + surface + " for " + side);
        }
      }
      var tap = new BlockHitResult(Vec3.atLowerCornerOf(at).add(.5, 1, .1), Direction.UP, at, false);
      var corner = new BlockHitResult(Vec3.atLowerCornerOf(at).add(.1, 1, .1), Direction.UP, at, false);
      check(h, Dispatch.select(source, tap) == NORTH && Dispatch.select(source, corner) == null,
          "The middle of a rim selects its face and a corner is never ambiguous");

      var sample = new ItemStack(Items.AMETHYST_SHARD, 2);
      sample.set(DataComponents.CUSTOM_NAME, Component.literal("The first sample"));
      source.setItem(0, sample.copy());
      player.setItemInHand(MAIN_HAND, stylus);
      click(player, tap);
      check(h, bank.storedExperience() == price && ItemStack.matches(sample, source.getItem(0)),
          "A missing receiver must cost nothing");
      level.setBlockAndUpdate(receiver, Blocks.BARREL.defaultBlockState());
      var empty = (BarrelBlockEntity) level.getBlockEntity(receiver);
      var lockedData = empty.saveWithFullMetadata(level.registryAccess());
      var key = new CompoundTag();
      key.putString("items", "minecraft:bedrock");
      lockedData.put("lock", key);
      var locked = (BarrelBlockEntity) BlockEntity.loadStatic(
          receiver, empty.getBlockState(), lockedData, level.registryAccess());
      level.setBlockEntity(locked);
      check(h, !locked.canOpen(player), "The receiver fixture must carry a genuine vanilla lock");
      click(player, tap);
      check(h, locked.isEmpty() && bank.storedExperience() == price
          && ItemStack.matches(sample, source.getItem(0)), "A locked receiver must reject insertion");
      level.setBlockAndUpdate(receiver, Blocks.AIR.defaultBlockState());
      level.setBlockAndUpdate(receiver, Blocks.BARREL.defaultBlockState());
      var target = (BarrelBlockEntity) level.getBlockEntity(receiver);
      for (int i = 0; i < target.getContainerSize(); i++)
        target.setItem(i, new ItemStack(Items.STONE, 64));
      click(player, tap);
      check(h, bank.storedExperience() == price && ItemStack.matches(sample, source.getItem(0))
          && target.countItem(Items.STONE) == target.getContainerSize() * 64,
          "A full receiver must change neither inventory nor XP");
      target.clearContent();
      var denied = new RightClickBlock(player, MAIN_HAND, at, tap);
      denied.setUseBlock(TriState.FALSE);
      NeoForge.EVENT_BUS.post(denied);
      player.setGameMode(GameType.ADVENTURE);
      click(player, tap);
      player.setGameMode(GameType.SURVIVAL);
      check(h, target.isEmpty() && bank.storedExperience() == price,
          "Protection denial and adventure mode must prevent transfer");

      check(h, !selection.debit(player, price, tx -> {
        check(h, Dispatch.transfer(source, target, tx), "Failed staging a reversible transfer");
        return false;
      }), "The bank must honor a rejected transaction");
      check(h, target.isEmpty() && ItemStack.matches(sample, source.getItem(0))
          && bank.storedExperience() == price, "A late refusal must undo both inventory edits");
      player.giveExperiencePoints(42);
      int carried = AnvilExperience.available(player);
      click(player, tap);
      click(player, tap);
      check(h, bank.storedExperience() == 0 && AnvilExperience.available(player) == carried
          && ItemStack.matches(sample.copyWithCount(1), source.getItem(0))
          && ItemStack.matches(sample.copyWithCount(1), target.getItem(0)),
          "Two requests with one payment move exactly one named item and leave personal XP alone");

      player.setItemInHand(MAIN_HAND, new ItemStack(RunicContent.ROD.get()));
      click(player, tap);
      check(h, etched(source, NORTH) && !bound(source, NORTH), "A blank rod should unlink just this face");
      player.setItemInHand(MAIN_HAND, stylus);
      player.setShiftKeyDown(true);
      click(player, tap);
      for (var face : Direction.values())
        check(h, etched(source, face) == (face != NORTH), "Erasing must affect only the aimed mark");
      level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
      level.setBlockAndUpdate(at, Blocks.BARREL.defaultBlockState());
      var fresh = (BarrelBlockEntity) level.getBlockEntity(at);
      for (var face : Direction.values())
        check(h, !etched(fresh, face), "A replacement barrel inherited an old mark");
      h.succeed();
    }
  }

  private static BlockHitResult center(BlockPos pos, Direction face) {
    var hit = Vec3.atCenterOf(pos).add(face.getStepX() * .5, face.getStepY() * .5, face.getStepZ() * .5);
    return new BlockHitResult(hit, face, pos, false);
  }

  private static boolean click(ServerPlayer player, BlockHitResult hit) {
    var event = new RightClickBlock(player, MAIN_HAND, hit.getBlockPos(), hit);
    NeoForge.EVENT_BUS.post(event);
    return event.isCanceled();
  }

  private static void check(GameTestHelper h, boolean condition, String reason) {
    if (!condition) throw h.assertionException(reason);
  }
}
