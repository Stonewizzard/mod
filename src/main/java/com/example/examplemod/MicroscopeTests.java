package com.example.examplemod;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class MicroscopeTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:microscope_environment"));
    event.registerTest(Identifier.parse("examplemod:comparison_microscope"), new MicroscopeTests(
        new TestData<>(env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
            100, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private MicroscopeTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Comparison microscope slide ownership and public display data");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 2, 3));
    var player = h.makeMockServerPlayerInLevel();
    var other = h.makeMockServerPlayerInLevel();
    for (var operator : java.util.List.of(player, other)) {
      operator.setGameMode(GameType.SURVIVAL);
      operator.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()-1.5);
    }

    var a = StrengthViseTests.target();
    var b = StrengthViseTests.donor();
    a.set(DataComponents.CUSTOM_NAME, Component.literal("Old Quarry"));
    check(h, ComponentWork.apply(ComponentStationKind.RESTORER, a, 0, level.getRandom())
        && LabPart.read(a).excavated() == 80 && LabPart.read(a).current() == 90,
        "Separate the original and current scores on a restored part");
    var finish = new CustomModelData(java.util.List.of(), java.util.List.of(),
        java.util.List.of("examplemod:qa_finish"), java.util.List.of());
    a.set(DataComponents.CUSTOM_MODEL_DATA, finish);
    var restored = a.copy();
    for (int i = 0; i < 3; i++)
      check(h, ComponentWork.apply(ComponentStationKind.RESTORER, restored, 0, level.getRandom()),
          "Prepare a part restored above its original score");
    var publicStack = LabPart.display(restored);
    check(h, LabPart.read(publicStack).current() == 120 && LabPart.read(publicStack).excavated() == 80
        && finish.equals(publicStack.get(DataComponents.CUSTOM_MODEL_DATA))
        && publicStack.getHoverName().getString().equals("Old Quarry"),
        "Show the same finish and public name at maximum restoration");
    var plain = new ItemStack(ReconstructionContent.RIGHT.get());
    check(h, LabPart.accepts(plain) && LabPart.read(plain).excavated() < 0
        && LabPart.read(plain).current() < 0 && LabPart.read(plain).matrix().isEmpty(),
        "An unscored piece has no recorded measurements");

    for (var front : Direction.Plane.HORIZONTAL) {
      level.setBlockAndUpdate(pos, LabContent.SCOPE.get().defaultBlockState()
          .setValue(MicroscopeBlock.FACING, front));
      var scope = (MicroscopeBlockEntity) level.getBlockEntity(pos);
      checkSight(h, pos, front, false, false);
      var sealed = ArchaeologyContent.specimen(3267, 2);
      player.setItemInHand(MAIN_HAND, sealed.copy());
      tap(player, pos, front, true);
      check(h, scope.empty() && ItemStack.matches(sealed, player.getMainHandItem()),
          "Never accept a sealed artifact");
      player.setItemInHand(MAIN_HAND, a.copy());
      player.setGameMode(GameType.SPECTATOR);
      tap(player, pos, front, true);
      check(h, scope.empty(), "Spectators cannot transfer items");
      player.setGameMode(GameType.SURVIVAL);
      tap(player, pos, front, true);
      checkSight(h, pos, front, true, false);
      other.setItemInHand(MAIN_HAND, b.copy());
      tap(other, pos, front, true);
      check(h, player.getMainHandItem().isEmpty() && ItemStack.matches(scope.part(0), a)
          && ItemStack.matches(other.getMainHandItem(), b) && scope.part(1).isEmpty(),
          "A second user cannot overwrite an occupied slide on " + front);
      tap(other, pos, front, false);
      check(h, other.getMainHandItem().isEmpty() && ItemStack.matches(scope.part(1), b),
          "Second slide holds exactly one other part");
      checkSight(h, pos, front, true, true);
      tap(player, pos, front, true);
      check(h, player.getMainHandItem().isEmpty() && ItemStack.matches(scope.part(0), a)
          && ItemStack.matches(scope.part(1), b), "Looking must not change either item");
      var packet = scope.getUpdateTag(level.registryAccess());
      check(h, !packet.toString().contains("Seed") && !packet.toString().contains(ArtifactModifiers.KEY)
          && LabPart.read(a).equals(LabPart.read(LabPart.display(a))),
          "The public display omits the private record while retaining both quality readings");

      var state = scope.getBlockState();
      var saved = scope.saveWithFullMetadata(level.registryAccess());
      scope = (MicroscopeBlockEntity) BlockEntity.loadStatic(pos, state, saved, level.registryAccess());
      level.setBlockEntity(scope);
      check(h, ItemStack.matches(scope.part(0), a) && ItemStack.matches(scope.part(1), b),
          "Both exact items must survive an interrupted session and reload");
      for (int i = 0; i < 36; i++) player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
      player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      player.setShiftKeyDown(true);
      other.setShiftKeyDown(true);
      player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
      tap(player, pos, front, true);
      check(h, player.getMainHandItem().isEmpty() && ItemStack.matches(scope.part(0), a),
          "Taking a slide requires both hands free");
      player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
      tap(player, pos, front, true);
      tap(other, pos, front, true);
      check(h, ItemStack.matches(player.getMainHandItem(), a) && other.getMainHandItem().isEmpty()
          && scope.part(0).isEmpty() && ItemStack.matches(scope.part(1), b),
          "A full pack can reclaim to an empty hand and competing retrieval cannot duplicate it");
      checkSight(h, pos, front, false, true);
      player.setShiftKeyDown(false);
      other.setShiftKeyDown(false);
      tap(player, pos, front, true);
      level.destroyBlock(pos, true);
      var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1));
      check(h, drops.stream().filter(d -> ItemStack.matches(d.getItem(), a)).count() == 1
          && drops.stream().filter(d -> ItemStack.matches(d.getItem(), b)).count() == 1
          && drops.stream().filter(d -> d.getItem().is(LabContent.SCOPE_ITEM.get())).count() == 1,
          "Breaking a loaded microscope must release each original once");
      drops.forEach(ItemEntity::discard);
    }
    h.succeed();
  }

  private static void checkSight(GameTestHelper h, BlockPos pos, Direction front,
      boolean left, boolean right) {
    var level = h.getLevel();
    var state = level.getBlockState(pos);
    var outline = state.getShape(level, pos);
    var collision = state.getCollisionShape(level, pos);
    var axis = front.getClockWise();
    for (int side : new int[]{1, -1}) {
      boolean occupied = side == 1 ? left : right;
      var center = Vec3.atCenterOf(pos).relative(front, .2)
          .relative(axis, side * .25).add(0, -1.8/16, 0);
      // Come from across the center seam. The closer lens must not steal this ray.
      var eye = center.relative(front, 1.1).relative(axis, -side * .6);
      var hit = outline.clip(eye, center, pos);
      check(h, (hit != null) == occupied && collision.clip(eye, center, pos) == null,
          "Only an occupied slide has a raised selection, never a collision at " + front);
      if (hit != null) {
        var offset = hit.getLocation().subtract(Vec3.atCenterOf(pos));
        check(h, side*(offset.x * axis.getStepX() + offset.z * axis.getStepZ()) > 0,
            "The oblique hit belongs to the intended slide");
      }
    }
  }

  private static void tap(ServerPlayer player, BlockPos pos, Direction front, boolean left) {
    var level = player.level();
    var point = Vec3.atCenterOf(pos).relative(front.getClockWise(), left ? .25 : -.25);
    var hit = new BlockHitResult(point, Direction.UP, pos, false);
    LabContent.SCOPE.get().useItemOn(player.getMainHandItem(), level.getBlockState(pos),
        level, pos, player, MAIN_HAND, hit);
  }

  private static void check(GameTestHelper h, boolean test, String message) {
    if (!test) throw h.assertionException(message);
  }
}
