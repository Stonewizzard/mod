package com.example.examplemod;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class WindwellTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:windwell_environment"));
    event.registerTest(
        Identifier.parse("examplemod:windwell"),
        new WindwellTests(
            new TestData<>(
                env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
                100, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private WindwellTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Windwell footing, headroom, interruption and atomic payment");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    // The fixture is eight blocks high. Keep the two clearance cells below the roof.
    var center = h.absolutePos(new BlockPos(3, 1, 5));
    var core = center.north(3);
    level.setBlockAndUpdate(core, AncientAnvilContent.ANVIL.get().defaultBlockState());
    AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
    var bank = (AncientAnvilBlockEntity) level.getBlockEntity(core);
    bank.insertExperience(8, false);
    level.setBlock(center, WindwellContent.CENTER.get().defaultBlockState(), 3);
    var test = new Trial(h, center, bank);
    for (var side : Direction.Plane.HORIZONTAL) test.vent(side, side.getOpposite());
    var rider = h.makeMockServerPlayerInLevel();
    rider.setGameMode(GameType.SURVIVAL);
    rider.giveExperiencePoints(30);
    stand(rider, center);
    var rod = new ItemStack(RunicContent.ROD.get());
    RunicLink.select(rider, core).write(rod);
    rider.setItemInHand(MAIN_HAND, rod);
    test.use(rider);
    rider.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    test.check(test.well().ready(), "Bind all four inward vents through the center");
    var stone = Blocks.STONE.defaultBlockState();
    var air = Blocks.AIR.defaultBlockState();
    var ledge = center.east().above(4);
    test.refuse(rider, "No ledge");
    level.setBlock(ledge, Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
    test.refuse(rider, "Magma is unsafe");
    level.setBlock(ledge, stone, 3);
    level.setBlock(ledge.above(), Blocks.LAVA.defaultBlockState(), 2);
    test.refuse(rider, "No liquid at the landing");
    level.setBlock(ledge.above(), air, 2);
    level.setBlock(center.above(6), stone, 3);
    test.refuse(rider, "Check standing headroom over the top of the shaft");
    level.setBlock(center.above(6), air, 3);
    test.vent(Direction.WEST, Direction.WEST);
    test.refuse(rider, "One reversed vent");
    test.vent(Direction.WEST, Direction.EAST);
    rider.setOnGround(false);
    test.refuse(rider, "No midair rescue");
    stand(rider, center.south());
    test.refuse(rider, "A preview from the side must be free");

    stand(rider, center);
    test.start(rider, ledge);
    test.advance(39);
    level.setBlock(ledge.above(2), stone, 3);
    test.advance(1);
    test.unspent(rider, center, "A last-tick obstruction above the ledge cancels the trip");
    level.setBlock(ledge.above(2), air, 3);
    test.start(rider, ledge);
    level.setBlock(center.above(3), stone, 3);
    test.advance(1);
    test.unspent(rider, center, "A blocked shaft cancels the updraft");
    level.setBlock(center.above(3), air, 3);
    test.start(rider, ledge);
    test.vent(Direction.NORTH, Direction.NORTH);
    test.advance(1);
    test.unspent(rider, center, "Breaking the pattern interrupts an active lift");
    test.vent(Direction.NORTH, Direction.SOUTH);
    test.start(rider, ledge);
    stand(rider, center.south());
    test.advance(1);
    test.unspent(rider, center.south(), "Stepping off withdraws consent");
    stand(rider, center);
    test.start(rider, ledge);
    test.advance(39);
    bank.extractExperience(5, false);
    test.advance(1);
    test.check(!test.well().active() && bank.storedExperience() == 3
            && AnvilExperience.available(rider) == 30 && rider.blockPosition().equals(center.above()),
        "Insufficient funds at departure cannot spend player XP");
    bank.insertExperience(5, false);
    test.start(rider, ledge);
    var cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
    cow.setNoAi(true);
    cow.snapTo(ledge.getX() + .5, ledge.getY() + 1, ledge.getZ() + .5, 0, 0);
    level.addFreshEntity(cow);
    test.advance(1);
    test.unspent(rider, center, "Another occupant blocks the landing");
    cow.discard();
    test.start(rider, ledge);
    var saved = test.well().saveWithFullMetadata(level.registryAccess());
    var restored = BlockEntity.loadStatic(center, level.getBlockState(center), saved, level.registryAccess());
    test.check(restored instanceof WindwellBlockEntity, "Decode the saved Windwell");
    level.setBlockEntity(restored);
    test.advance(40);
    test.unspent(rider, center, "Reload preserves the binding without resuming a rider");

    var other = h.makeMockServerPlayerInLevel();
    other.setGameMode(GameType.SURVIVAL);
    stand(rider, center.west());
    stand(other, center);
    test.start(other, ledge);
    test.advance(5);
    test.use(rider);
    test.check(test.well().active() && test.well().ticks() == 5, "A second rider cannot interrupt the first");
    other.discard();
    test.advance(40);
    test.check(!test.well().active() && bank.storedExperience() == 8,
        "A removed rider cannot be teleported or billed");
    stand(rider, center);
    test.start(rider, ledge);
    test.use(rider);
    test.advance(39);
    test.check(test.well().active() && test.well().ticks() == 39
            && rider.blockPosition().equals(center.above()) && bank.storedExperience() == 8,
        "Stay grounded through the full warning, ignoring repeated clicks");
    test.arrive(rider, ledge, 4);
    stand(rider, center);
    test.start(rider, ledge);
    test.advance(39);
    test.arrive(rider, ledge, 0);
    stand(rider, center);
    test.use(rider);
    test.check(!test.well().active() && bank.storedExperience() == 0
            && AnvilExperience.available(rider) == 30,
        "Eight banked points buy exactly two default lifts");
    h.succeed();
  }

  private static void stand(ServerPlayer p, BlockPos floor) {
    p.snapTo(floor.getX() + .5, floor.getY() + 1, floor.getZ() + .5, 0, 0);
    p.setOnGround(true);
  }

  private record Trial(GameTestHelper h, BlockPos center, AncientAnvilBlockEntity bank) {
    void check(boolean value, String reason) {
      if (!value) throw h.assertionException(reason);
    }

    WindwellBlockEntity well() {
      return (WindwellBlockEntity) h.getLevel().getBlockEntity(center);
    }

    void vent(Direction side, Direction facing) {
      h.getLevel().setBlock(center.relative(side),
          WindwellContent.VENT.get().defaultBlockState().setValue(WindVentBlock.FACING, facing), 3);
    }

    void use(ServerPlayer p) {
      var hit = new BlockHitResult(Vec3.atBottomCenterOf(center.above()), Direction.UP, center, false);
      p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), MAIN_HAND, hit);
    }

    void start(ServerPlayer p, BlockPos ledge) {
      check(well().ready() && well().link().canDebit(p, 4), "Formation or bank unavailable at " + p.position());
      use(p);
      check(well().active() && well().landing().equals(ledge), "Expected " + ledge + " but got "
          + well().landing() + " for rider " + p.position() + " on ground " + p.onGround()
          + " with floor " + h.getLevel().getBlockState(ledge) + " and overhead "
          + h.getLevel().getBlockState(ledge.above(2)));
    }

    void refuse(ServerPlayer p, String reason) {
      var at = p.position();
      use(p);
      check(!well().active() && p.position().equals(at) && bank.storedExperience() == 8, reason);
    }

    void unspent(ServerPlayer p, BlockPos floor, String reason) {
      check(!well().active() && p.blockPosition().equals(floor.above())
              && bank.storedExperience() == 8, reason);
    }

    void arrive(ServerPlayer p, BlockPos floor, int remaining) {
      advance(1);
      check(!well().active() && bank.storedExperience() == remaining
              && p.position().distanceToSqr(Vec3.atBottomCenterOf(floor.above())) < 1e-8
              && h.getLevel().noCollision(p, p.getBoundingBox())
              && p.fallDistance == 0 && p.getDeltaMovement().equals(Vec3.ZERO),
          "Arrive standing on the ledge without fall momentum and pay once");
    }

    void advance(int count) {
      var level = h.getLevel();
      var state = level.getBlockState(center);
      var ticker = WindwellContent.CENTER.get().getTicker(level, state, WindwellContent.ENTITY.get());
      check(ticker != null, "Register Windwell ticker");
      for (int i = 0; i < count; i++) ticker.tick(level, center, state, well());
    }
  }
}
