package com.example.examplemod;

import static com.example.examplemod.SurfaceLocatorBlockEntity.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.InteractionHand.OFF_HAND;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class SurfaceLocatorTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:locator_environment"));
    event.registerTest(Identifier.parse("examplemod:surface_locator"), new SurfaceLocatorTests(
        new TestData<>(env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
            100, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private SurfaceLocatorTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Shared marks require an unobstructed grain");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    var at = h.absolutePos(new BlockPos(2, 3, 3));
    var pos = at.north();
    var p = h.makeMockServerPlayerInLevel();
    var visitor = h.makeMockServerPlayerInLevel();
    for (var player : java.util.List.of(p, visitor)) player.setGameMode(GameType.SURVIVAL);
    var origin = Vec3.atLowerCornerOf(at);
    double z = origin.z + 8.5/16;
    double y = origin.y + 8.5/16;
    double x = origin.x + 2.5;
    visitor.snapTo(origin.x-1.5, origin.y, z);
    p.snapTo(x, y-p.getEyeHeight(), z, 90, 0);
    // snapTo rotates the body. Entity.pick traces the head, which a live player
    // turns during movement. The mock completes every check in the same tick.
    p.setYHeadRot(90);
    level.setBlockAndUpdate(pos, LabContent.LOCATOR.get().defaultBlockState());
    var device = (SurfaceLocatorBlockEntity) level.getBlockEntity(pos);
    tap(p, pos);
    check(h, !device.seeking() && device.mark() == null, "Never point into empty space");
    level.setBlockAndUpdate(at, ExampleMod.SPECIMEN.get().defaultBlockState());
    var study = SpecimenBlock.study(level, at);
    study.place(SpecimenBlockEntity.hardenedSample());
    tap(p, pos);
    check(h, !device.seeking() && study.volume().hardened(), "Respect a closed shell");
    study.place(new ItemStack(ExampleMod.SPECIMEN_ITEM.get()));
    var saved = study.packed();
    p.setItemInHand(OFF_HAND, new ItemStack(Items.TORCH));
    tap(p, pos);
    check(h, !device.seeking(), "Arming requires empty hands");
    p.setItemInHand(OFF_HAND, ItemStack.EMPTY);
    tap(p, pos);
    check(h, device.seeking(), "The operator can acquire a visible grain");
    p.setItemInHand(MAIN_HAND, new ItemStack(Items.BRUSH));
    advance(device, 1);
    check(h, !device.seeking() && device.mark() == null, "Switching tools cancels an unfinished search");
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    tap(p, pos);
    level.setBlockAndUpdate(at.east(), Blocks.GLASS.defaultBlockState());
    advance(device, SETTLE);
    check(h, device.seeking() && device.mark() == null, "No targeting through a transparent block");
    advance(device, SEARCH-SETTLE);
    check(h, !device.seeking() && device.mark() == null, "A blocked search always expires");
    tap(p, pos);
    level.setBlockAndUpdate(at.east(), Blocks.STONE_SLAB.defaultBlockState());
    // First ray passes over the slab. The ray to the center of that same grain hits the lip.
    p.snapTo(x, origin.y+.482-p.getEyeHeight(), z, 90, -2.748F);
    var ray = (BlockHitResult) p.pick(5, 1, false);
    check(h, at.equals(ray.getBlockPos()) && study.target(ray) == SpecimenVolume.cell(15, 8, 8),
        "The edge of this grain must be visible above the slab");
    advance(device, SETTLE);
    check(h, device.mark() == null, "A corner is not enough to label an occluded center");
    level.removeBlock(at.east(), false);

    p.snapTo(x, y-p.getEyeHeight(), z, 90, 0);
    visitor.snapTo(origin.x+1.6, origin.y, z);
    tap(visitor, pos);
    advance(device, SETTLE);
    check(h, device.seeking() && device.mark() == null,
        "A visitor cannot seize the pointer or allow a mark through their body");
    visitor.snapTo(origin.x-1.5, origin.y, z);
    advance(device, SETTLE-1);
    p.snapTo(x, y-p.getEyeHeight()+.125, z, 90, 0);
    advance(device, 2);
    check(h, device.mark() == null, "Moving off the grain resets settling");
    p.snapTo(x, y-p.getEyeHeight(), z, 90, 0);
    advance(device, SETTLE);
    var mark = device.mark();
    var center = origin.add(1, 8.5/16, 8.5/16);
    check(h, mark != null && mark.face() == Direction.EAST && mark.edge() == 1F/16
        && Vec3.atLowerCornerOf(pos).add(mark.local()).distanceToSqr(center) < .00000001,
        "Center the shared mark on exactly the exposed face");
    check(h, device.visible(p.getEyePosition(), p) && !device.visible(visitor.getEyePosition(), visitor),
        "Never display the mark through the far side");
    visitor.snapTo(x, y-visitor.getEyeHeight(), z+.9);
    check(h, device.visible(visitor.getEyePosition(), visitor), "A second clear view shares the mark");
    visitor.snapTo(origin.x+1.6, origin.y, z);
    check(h, !device.visible(p.getEyePosition(), p), "A player can hide a mark from an observer");
    visitor.snapTo(x, y-visitor.getEyeHeight(), z+.9);
    level.setBlockAndUpdate(at.east(), Blocks.GLASS.defaultBlockState());
    check(h, !device.visible(p.getEyePosition(), p), "A new obstruction must hide an existing mark");
    level.removeBlock(at.east(), false);
    p.setItemInHand(MAIN_HAND, new ItemStack(Items.BRUSH));
    advance(device, 1);
    var packet = device.getUpdateTag(level.registryAccess());
    check(h, device.mark() == mark && packet.size() == 6 && packet.contains("Face")
        && ItemStack.matches(saved, study.packed()), "Changing tools keeps only the spatial marker");
    var reload = (SurfaceLocatorBlockEntity) BlockEntity.loadStatic(pos, device.getBlockState(),
        device.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
    check(h, reload != null && reload.mark() == null && !reload.seeking(), "Never persist a mark");
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    var changed = study.packed();
    SpecimenBlockEntity.write(changed, study.volume().work(SpecimenVolume.cell(15, 8, 8),
        Direction.EAST, SpecimenVolume.Tool.DRILL));
    study.place(changed);
    advance(device, 1);
    check(h, device.mark() == null && study.volume().cleared() > 0,
        "Any real cut dismisses the marker and keeps its own result");
    study.place(saved);
    tap(p, pos);
    advance(device, SETTLE);
    check(h, device.mark() != null, "Reacquire a new surface");
    advance(device, HOLD);
    check(h, device.mark() == null && ItemStack.matches(saved, study.packed()),
        "Expire without altering the study");
    tap(p, pos);
    advance(device, SETTLE);
    p.snapTo(origin.x+12, y-p.getEyeHeight(), z, 90, 0);
    advance(device, 1);
    check(h, device.mark() == null && !device.seeking(), "An absent operator leaves no active mark");
    p.snapTo(x, y-p.getEyeHeight(), z, 90, 0);
    tap(p, pos);
    advance(device, SETTLE);
    level.removeBlock(at, false);
    advance(device, 1);
    check(h, device.mark() == null && !device.seeking(), "A packed sample leaves no ghost");
    level.removeBlock(pos, false);
    visitor.snapTo(origin.x-1, origin.y, origin.z-1);
    secondarySection(h, p);
    h.succeed();
  }

  private static void secondarySection(GameTestHelper h, ServerPlayer p) {
    var level = h.getLevel();
    var owner = h.absolutePos(new BlockPos(2, 2, 2));
    level.setBlockAndUpdate(owner.below(), Blocks.STONE.defaultBlockState());
    var floor = new BlockHitResult(Vec3.atBottomCenterOf(owner), Direction.UP, owner.below(), false);
    p.snapTo(owner.getX()+.5, owner.getY(), owner.getZ()-1.5);
    p.setItemInHand(MAIN_HAND, GeodeItem.sized(LayeredGeode.REEF.template(), 3));
    p.gameMode.useItemOn(p, level, p.getMainHandItem(), MAIN_HAND, floor);
    var study = SpecimenBlock.study(level, owner);
    check(h, study != null && study.span() == 3, "Start a fresh Massive Reef");
    var saved = study.packed();
    var pitch = LabSurface.pitch(study, Direction.Axis.X);
    var mid = owner.offset(1, 1, 1);
    var center = Vec3.atCenterOf(mid).add(pitch/2, 0, pitch/2);
    p.snapTo(center.x, center.y+3-p.getEyeHeight(), center.z, 0, 90);
    p.setYHeadRot(0);
    var hit = (BlockHitResult) p.pick(5, 1, false);
    check(h, hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP
        && SpecimenBlock.study(level, hit.getBlockPos()) == study, "The center ray hits the Reef");
    for (var front : Direction.Plane.HORIZONTAL) {
      var pos = mid.relative(front, 2);
      level.setBlockAndUpdate(pos, LabContent.LOCATOR.get().defaultBlockState()
          .setValue(SurfaceLocatorBlock.FACING, front));
      var device = (SurfaceLocatorBlockEntity) level.getBlockEntity(pos);
      tap(p, pos);
      advance(device, SETTLE);
      var mark = device.mark();
      check(h, mark != null && mark.face() == Direction.UP && mark.edge() == (float) pitch
          && Vec3.atLowerCornerOf(pos).add(mark.local()).distanceToSqr(hit.getLocation()) < .00000001
          && ItemStack.matches(saved, study.packed()), "A side-mounted locator follows the same exact point");
      tap(p, pos);
      check(h, !device.seeking() && device.mark() == null, "The operator can release the point");
      level.removeBlock(pos, false);
    }
    level.removeBlock(owner, false);
  }

  private static void advance(SurfaceLocatorBlockEntity device, int ticks) {
    var level = (net.minecraft.server.level.ServerLevel) device.getLevel();
    for (int i = 0; i < ticks; i++) device.advance(level);
  }

  private static void tap(ServerPlayer player, BlockPos pos) {
    var level = player.level();
    var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
    LabContent.LOCATOR.get().useWithoutItem(level.getBlockState(pos), level, pos, player, hit);
  }

  private static void check(GameTestHelper h, boolean test, String message) {
    if (!test) throw h.assertionException(message);
  }
}
