package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.StrataImagerBlock.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.InteractionHand.OFF_HAND;

import com.mojang.serialization.MapCodec;
import java.util.BitSet;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class StrataImagerTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:lab_environment"));
    event.registerTest(Identifier.parse("examplemod:strata_imager"), new StrataImagerTests(
        new TestData<>(env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
            100, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private StrataImagerTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Read-only imaging of physical studies");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 2, 2));
    var at = pos.south();
    var block = LabContent.IMAGER.get();
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(pos.getX()+.5, pos.getY(), pos.getZ()-1);
    level.setBlockAndUpdate(pos, block.defaultBlockState());
    var imager = (StrataImagerBlockEntity) level.getBlockEntity(pos);
    tap(player, pos);
    check(h, !imager.reading().active() && imager.getBlockState().getValue(VIEW) == 0,
        "No phantom reading without a specimen");
    level.setBlockAndUpdate(at, ExampleMod.SPECIMEN.get().defaultBlockState());
    var specimen = SpecimenBlock.study(level, at);
    specimen.place(SpecimenBlockEntity.hardenedSample());
    tap(player, pos);
    check(h, imager.getBlockState().getValue(VIEW) == 0 && specimen.volume().hardened(),
        "Locked shells must stay locked");

    specimen.place(RegionalStudies.layered(1234, Deposit.BASALT,
        GeodeShell.CORAL, GeodeShell.SALT, GeodeShell.DRIPSTONE));
    var saved = specimen.packed();
    player.setGameMode(GameType.SPECTATOR);
    tap(player, pos);
    player.setGameMode(GameType.SURVIVAL);
    player.setItemInHand(OFF_HAND, new ItemStack(Items.BRUSH));
    tap(player, pos);
    check(h, imager.getBlockState().getValue(VIEW) == 0, "Only an empty-handed builder can operate it");
    player.setItemInHand(OFF_HAND, ItemStack.EMPTY);
    tap(player, pos);
    var top = imager.reading();
    check(h, top.active() && top == imager.reading() && top.targets > 0,
        "An unchanged surface reuses one live brush map");
    var reef = specimen.volume();
    validateTop(h, reef, top);
    tap(player, pos);
    var near = imager.reading();
    check(h, near != top && near.rows == reef.height() && near.rows > SIZE,
        "The side includes every extra layer");
    check(h, ItemStack.matches(saved, specimen.packed()), "Imaging cannot edit the sealed study");

    // Round-trip the block state and entity as a chunk would. A detached reader cannot retain a map.
    var facing = NbtUtils.readBlockState(level.registryAccess().lookupOrThrow(Registries.BLOCK),
        NbtUtils.writeBlockState(imager.getBlockState()));
    var data = imager.saveWithFullMetadata(level.registryAccess());
    level.removeBlock(pos, false);
    check(h, !imager.reading().active(), "A removed screen goes dark");
    level.setBlockAndUpdate(pos, facing);
    imager = (StrataImagerBlockEntity) BlockEntity.loadStatic(pos, facing, data, level.registryAccess());
    level.setBlockEntity(imager);
    check(h, facing.getValue(VIEW) == 2 && imager.reading() != near
        && imager.reading().targets == near.targets && imager.reading().rows == near.rows,
        "The selector persists and the surface is reacquired");
    level.removeBlock(at, false);
    check(h, !imager.reading().active(), "Removing the sample interrupts live measuring");
    level.setBlockAndUpdate(at, ExampleMod.SPECIMEN.get().defaultBlockState());
    specimen = SpecimenBlock.study(level, at);
    specimen.place(new ItemStack(ExampleMod.SPECIMEN_ITEM.get()));
    var raw = specimen.volume();
    var initial = imager.reading();
    check(h, initial.active() && initial.targets == 0 && initial.rows == SIZE,
        "Replacement refreshes the current face without exposing buried grit");
    var bore = raw.work(cell(8, 8, 0), Direction.NORTH, Tool.DRILL);
    var cut = specimen.packed();
    SpecimenBlockEntity.write(cut, bore);
    specimen.place(cut);
    var reading = imager.reading();
    check(h, reading != initial && reading.targets == 9
        && reading.pixel(7, 7) == StrataImagerBlockEntity.Map.BRUSH
        && ItemStack.matches(cut, specimen.packed()), "Follow a three-by-three bore to exposed dust");

    // The imager never looks past remaining foreground cover, even if a void opens underneath.
    var hidden = new BitSet();
    hidden.set(cell(8, 8, 1));
    hidden.set(cell(8, 8, 2));
    var masked = LabSurface.project(new SpecimenVolume(hidden.toByteArray(), 0, false),
        Direction.NORTH, Direction.NORTH);
    check(h, masked.targets == 0 && masked.pixel(7, 7) == initial.pixel(7, 7),
        "Hidden cuts and loose material must not show through rock");
    for (var front : Direction.Plane.HORIZONTAL) {
      var rotated = block.defaultBlockState().setValue(FACING, front).setValue(VIEW, 3);
      check(h, block.rotate(rotated, Rotation.CLOCKWISE_90).getValue(FACING) == front.getClockWise()
          && block.mirror(rotated, Mirror.FRONT_BACK).getValue(VIEW) == 5,
          "Rotate the reader, reflect the selector");
      for (int key = 1; key <= 5; key++) {
        var button = Vec3.atCenterOf(pos).relative(front, .5)
            .relative(front.getClockWise(), 5.5 / 16).add(0, (7 - key * 2) / 16.0, 0);
        check(h, selector(new BlockHitResult(button, front, pos, false), front, 0) == key,
            "Selector " + key + " misaligned on " + front);
      }
      var point = switch (front) {
        case NORTH -> cell(6, 8, 0);
        case EAST -> cell(15, 8, 6);
        case SOUTH -> cell(9, 8, 15);
        case WEST -> cell(0, 8, 9);
        default -> throw new AssertionError();
      };
      var face = LabSurface.project(raw.work(point, front, Tool.DRILL), front, front);
      check(h, face.pixel(9, 7) == StrataImagerBlockEntity.Map.BRUSH
          && face.pixel(6, 7) != StrataImagerBlockEntity.Map.BRUSH, "Panel was mirrored on " + front);
    }
    for (int next : new int[]{3, 4, 5, 1}) {
      tap(player, pos);
      check(h, imager.getBlockState().getValue(VIEW) == next, "Cycle all horizontal faces and top");
    }
    player.setShiftKeyDown(true);
    tap(player, pos);
    player.setShiftKeyDown(false);
    check(h, !imager.reading().active() && ItemStack.matches(cut, specimen.packed()),
        "Parking leaves the exact cut sample in place");
    tap(player, pos);
    level.destroyBlock(pos, true);
    var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1),
        drop -> drop.getItem().is(LabContent.IMAGER_ITEM.get()));
    check(h, drops.size() == 1 && drops.getFirst().getItem().getCount() == 1
        && ItemStack.matches(cut, specimen.packed()), "Breaking the reader drops only one instrument");
    level.removeBlock(at, false);
    large(h, player);
    freshReef(h, player);
    for (int span = 1; span <= 3; span++) {
      var sample = GeodeItem.sized(RegionalStudies.layered(42L, LayeredGeode.REEF.recipe), span);
      var physical = PhysicalStudy.fresh(sample);
      check(h, physical != null && physical.width() == SIZE * span, "Physical Reef grid at span " + span);
      validateTop(h, physical, LabSurface.project(physical, Direction.NORTH, Direction.UP));
    }
    h.succeed();
  }

  private static void validateTop(GameTestHelper h, SpecimenVolume volume, StrataImagerBlockEntity.Map map) {
    int width = volume.width();
    check(h, map.columns == width && map.rows == width, "Image must cover the entire study");
    for (int x = 0; x < width; x++) for (int z = 0; z < width; z++) {
      int i = volume.at(x, volume.height()-1, z);
      while (i != OUTSIDE && volume.material(i) == Material.AIR) i = volume.adjacent(i, Direction.DOWN);
      boolean canBrush = i != OUTSIDE && volume.preview(i, Direction.UP, Tool.BRUSH).changes();
      check(h, canBrush == (map.pixel(width-1-x, width-1-z) == StrataImagerBlockEntity.Map.BRUSH),
          "Top display disagrees with the real brush at " + x + ", " + z);
    }
  }

  private static void large(GameTestHelper h, ServerPlayer player) {
    var level = h.getLevel();
    var owner = h.absolutePos(new BlockPos(2, 2, 2));
    for (int n : new int[]{2, 3}) {
      var contact = owner.east(n-1);
      var console = contact.north();
      level.setBlockAndUpdate(owner, ExampleMod.SPECIMEN.get().defaultBlockState()
          .setValue(GeodeFootprint.SECTION, GeodeFootprint.start(n)));
      var specimen = SpecimenBlock.study(level, owner);
      specimen.place(GeodeItem.sized(RegionalStudies.sample(123, Deposit.DESERT), n));
      GeodeFootprint.fill(level, owner, n);
      var saved = specimen.packed();
      level.setBlockAndUpdate(console, LabContent.IMAGER.get().defaultBlockState());
      tap(player, console);
      var screen = (StrataImagerBlockEntity) level.getBlockEntity(console);
      check(h, screen.reading().targets > 0 && SpecimenBlock.study(level, contact) == specimen
          && ItemStack.matches(saved, specimen.packed()), "Read through an occupied satellite at span " + n);
      level.removeBlock(owner, false);
      check(h, !screen.reading().active(), "Drop the map when the remote owner disappears");
      level.removeBlock(console, false);
    }
  }

  // Unopened Creative template through the real Survival placement path. This exercises
  // either a legacy layered study or a true 48-wide Reef, depending on the study provider.
  private static void freshReef(GameTestHelper h, ServerPlayer player) {
    var level = h.getLevel();
    var owner = h.absolutePos(new BlockPos(2, 2, 2));
    var middle = owner.offset(1, 1, 1);
    level.setBlockAndUpdate(owner.below(), Blocks.STONE.defaultBlockState());
    var floor = new BlockHitResult(Vec3.atBottomCenterOf(owner), Direction.UP, owner.below(), false);
    player.snapTo(owner.getX()+.5, owner.getY(), owner.getZ()-1.5);
    player.setItemInHand(MAIN_HAND, GeodeItem.sized(LayeredGeode.REEF.template(), 3));
    player.gameMode.useItemOn(player, level, player.getMainHandItem(), MAIN_HAND, floor);
    var study = SpecimenBlock.study(level, owner);
    check(h, player.getMainHandItem().isEmpty() && study != null && study.span() == 3,
        "Place a fresh Massive Reef without preselecting its contents");
    var saved = study.packed();
    var readers = new java.util.ArrayList<StrataImagerBlockEntity>();
    StrataImagerBlockEntity.Map previous = null;
    var front = Direction.NORTH;
    for (int turn = 0; turn < 4; turn++, front = front.getClockWise()) {
      var contact = middle.relative(front);
      var pos = contact.relative(front);
      check(h, !contact.equals(owner) && SpecimenBlock.study(level, contact) == study,
          "Every reader must address a non-owner section");
      level.setBlockAndUpdate(pos, LabContent.IMAGER.get().defaultBlockState().setValue(FACING, front));
      var reader = (StrataImagerBlockEntity) level.getBlockEntity(pos);
      readers.add(reader);
      var eye = Vec3.atCenterOf(pos).relative(front, 1.5);
      player.snapTo(eye.x, eye.y - player.getEyeHeight(), eye.z);
      tap(player, pos);
      var top = reader.reading();
      check(h, top.active() && top.targets > 0 && top.columns == top.rows
          && (study.volume().height() != 3*SIZE || top.columns == 3*SIZE),
          "All four instruments see the full top surface of the Massive Reef");
      if (previous != null) {
        for (int r = 0; r < top.rows; r++) for (int c = 0; c < top.columns; c++)
          check(h, previous.pixel(top.columns-1-r, c) == top.pixel(c, r),
              "Top map must rotate with its operator on " + front);
      }
      previous = top;
      tap(player, pos);
      var near = reader.reading();
      check(h, near.rows == study.volume().height() && near.columns == top.columns
          && ItemStack.matches(saved, study.packed()), "Keep the complete near face at " + front);
    }
    player.gameMode.destroyBlock(middle.west());
    var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(owner).inflate(3),
        item -> ItemStack.matches(item.getItem(), saved));
    check(h, drops.size() == 1 && SpecimenBlock.study(level, owner) == null,
        "Mining one contact must release exactly one unchanged study");
    for (var reader : readers) {
      check(h, !reader.isRemoved() && reader.getBlockState().getValue(VIEW) == 2
          && !reader.reading().active(), "All remote maps park together and keep their selectors");
      level.removeBlock(reader.getBlockPos(), false);
    }
    drops.getFirst().discard();
  }

  private static void tap(ServerPlayer player, BlockPos pos) {
    var level = player.level();
    var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
    LabContent.IMAGER.get().useWithoutItem(level.getBlockState(pos), level, pos, player, hit);
  }

  private static void check(GameTestHelper h, boolean test, String message) {
    if (!test) throw h.assertionException(message);
  }
}
