package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import java.util.Random;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class SpecimenTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:specimen_environment"));
    event.registerTest(
        Identifier.parse("examplemod:placeable_excavation"),
        new SpecimenTests(
            new TestData<>(
                env,
                Level.OVERWORLD,
                Identifier.parse("examplemod:empty_drop_test"),
                100,
                0,
                true,
                Rotation.NONE,
                false,
                1,
                1,
                false,
                0)));
  }

  private SpecimenTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Physical excavation and portable studies");
  }

  @Override
  public void run(GameTestHelper h) {
    var raw = new SpecimenVolume();
    checkRays(h, raw);
    var lip = new BlockHitResult(new Vec3(14 / 16d, 1, 8.5 / 16), Direction.UP, BlockPos.ZERO, false);
    check(h, SpecimenShape.target(raw, lip) == cell(13, 15, 8), "Bevel seam selects the solid edge");
    var miss = new BlockHitResult(new Vec3(14.01 / 16, 1, 8.5 / 16), Direction.UP, BlockPos.ZERO, false);
    check(h, SpecimenShape.target(raw, miss) == OUTSIDE, "Never snap across open air");
    var front = cell(8, 12, 6);
    var back = cell(8, 12, 9);
    var cuts = new java.util.BitSet(CELLS);
    cuts.set(0, CELLS);
    cuts.clear(front);
    cuts.clear(back);
    var last = new SpecimenVolume(cuts.toByteArray(), 0, false);
    var swept = last.work(front, Direction.NORTH, Tool.BRUSH);
    check(
        h,
        last.finishing() && last.remaining() == 2 && swept.remaining() == 1
            && swept.material(back) == Material.DUST && swept.work(back, Direction.SOUTH, Tool.BRUSH).complete(),
        "The last grains on opposite sides of the tip must be brushed independently");
    var opened = raw.work(cell(8, 15, 8), Direction.UP, Tool.HAMMER);
    checkRays(h, opened);
    check(h, opened.work(cell(8, 15, 8), Direction.UP, Tool.HAMMER) == opened, "Reject stale cuts");
    check(h, raw.work(cell(8, 15, 8), Direction.UP, Tool.BRUSH) == raw, "Brush cannot dig rock");
    var dust = cell(8, 13, 8);
    check(
        h,
        opened.material(dust) == Material.DUST && opened.depth(dust, Direction.UP) == 1,
        "Hammer leaves pale sand over the tip");
    check(h, opened.work(dust, Direction.UP, Tool.DRILL) == opened, "Drill cannot penetrate sand");
    check(
        h,
        opened.preview(dust, Direction.UP, Tool.HAMMER).damage() > 0
            && opened.work(dust, Direction.UP, Tool.HAMMER).condition() == 96,
        "Hammer risk matches preview");
    var clean = opened.work(dust, Direction.UP, Tool.BRUSH);
    check(
        h,
        clean.condition() == 100 && clean.exposed(cell(8, 12, 8), Direction.UP),
        "Gentle finish exposes crystal");
    checkRays(h, clean);
    clearFromSides(h, raw);
    verifyWorld(h);
    h.succeed();
  }

  // Compare Minecraft's actual picker with a straight walk along every row of the volume.
  private static void checkRays(GameTestHelper h, SpecimenVolume volume) {
    var shape = new SpecimenShape(volume);
    var pos = new BlockPos(-815, 42, 593);
    for (var dir : Direction.values())
      for (int a = 0; a < 16; a++)
        for (int b = 0; b < 16; b++) {
          int i =
              switch (dir.getAxis()) {
                case X -> cell(0, a, b);
                case Y -> cell(a, 0, b);
                case Z -> cell(a, b, 0);
              };
          while (step(i, dir) != OUTSIDE) i = step(i, dir);
          var start =
              Vec3.atLowerCornerOf(pos).add((x(i) + .5) / 16, (y(i) + .5) / 16, (z(i) + .5) / 16);
          var delta = new Vec3(dir.getStepX(), dir.getStepY(), dir.getStepZ());
          var hit = shape.clip(start.add(delta), start.subtract(delta.scale(2)), pos);
          while (i != OUTSIDE && volume.material(i) == Material.AIR) i = step(i, dir.getOpposite());
          if (i == OUTSIDE) check(h, hit == null, "Empty ray must miss");
          else
            check(
                h,
                hit != null && hit.getDirection() == dir && SpecimenShape.target(volume, hit) == i,
                "Wrong pixel on " + dir + " at " + a + ", " + b);
        }
  }

  private static void clearFromSides(GameTestHelper h, SpecimenVolume s) {
    var rng = new Random(61);
    for (int count = 0; count < 150 && !s.complete(); count++) {
      // Reservoir sampling over reachable columns, without using the underside.
      int seen = 0, chosen = OUTSIDE;
      Direction face = Direction.UP;
      for (var dir : Direction.values())
        if (dir != Direction.DOWN)
          for (int i = 0; i < CELLS; i++) {
            if (!s.exposed(i, dir) || s.material(i).relic()) continue;
            int j = step(i, dir);
            while (j != OUTSIDE && s.material(j) == Material.AIR) j = step(j, dir);
            if (j == OUTSIDE && rng.nextInt(++seen) == 0) {
              chosen = i;
              face = dir;
            }
          }
      check(h, chosen != OUTSIDE, "A grain cannot require breaking the supporting block");
      var tool = s.material(chosen) == Material.ROCK ? Tool.HAMMER : Tool.BRUSH;
      var preview = s.preview(chosen, face, tool);
      var next = s.work(chosen, face, tool);
      check(
          h,
          preview.cells().get(chosen)
              && next.cleared() - s.cleared() == preview.cells().cardinality(),
          "Preview must include the exact hit and all removed cells");
      s = next;
    }
    check(
        h,
        s.complete() && s.percent() == 100 && s.condition() == 100,
        "Reach a pristine display without rewards");
    checkRays(h, s);
    var raw = new SpecimenVolume();
    for (int i = 0; i < CELLS; i++)
      check(
          h,
          s.material(i) == (raw.material(i).relic() ? raw.material(i) : Material.AIR),
          "No relic pixel is removed, no matrix pixel remains");
  }

  private static void verifyWorld(GameTestHelper h) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 2, 3));
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(pos.getX() + 8.5 / 16, pos.getY() + 1.2, pos.getZ() + 8.5 / 16);
    level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 3);
    var floor = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
    var item = SpecimenBlockEntity.hardenedSample();
    item.set(DataComponents.CUSTOM_NAME, Component.literal("Field sample"));
    player.setItemInHand(MAIN_HAND, item);
    use(player, floor);
    var be = (SpecimenBlockEntity) level.getBlockEntity(pos);
    check(
        h,
        be != null && player.getMainHandItem().isEmpty() && be.volume().hardened(),
        "Place one hardened specimen");
    var original = ArtifactProfile.read(be.packed());
    var top = ray(player);
    player.setItemInHand(MAIN_HAND, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));
    use(player, top);
    check(
        h,
        be.volume().cleared() == 0 && player.getMainHandItem().getDamageValue() == 0,
        "Locked strokes cannot wear tools");
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    player.setShiftKeyDown(true);
    use(player, top);
    player.setShiftKeyDown(false);
    check(
        h,
        level.getBlockState(pos).isAir()
            && player.getMainHandItem().is(ExampleMod.SPECIMEN_ITEM.get()),
        "Pack in hand");
    var mob = h.spawn(ExampleMod.CRUNCHER.get(), new BlockPos(6, 1, 6));
    mob.setNoAi(true);
    mob.mobInteract(player, MAIN_HAND);
    check(
        h,
        mob.isCrunching()
            && !SpecimenBlockEntity.read(player.getMainHandItem()).hardened()
            && original.equals(ArtifactProfile.read(player.getMainHandItem())),
        "Crack the same specimen, without scrap");
    mob.discard();
    use(player, floor);
    be = (SpecimenBlockEntity) level.getBlockEntity(pos);
    player.setItemInHand(MAIN_HAND, new ItemStack(ExampleMod.MAGNIFYING_GLASS.get()));
    use(player, top);
    check(h, be.volume().cleared() == 0, "Inspection cannot dig");
    player.setItemInHand(MAIN_HAND, new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get()));
    use(player, top);
    check(
        h,
        be.volume().cleared() == 2 && player.getMainHandItem().getDamageValue() == 1,
        "Drill a single column until dust");
    var recessed = ray(player);
    check(
        h,
        be.target(recessed) == cell(8, 13, 8) && be.target(top) == OUTSIDE,
        "Native ray enters hole. Old hit rejected");
    player.setItemInHand(MAIN_HAND, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));
    use(player, top);
    check(h, be.volume().cleared() == 2, "Another swing at stale geometry does nothing");
    use(player, recessed);
    check(
        h,
        be.volume().condition() == 96 && be.target(ray(player)) == cell(8, 12, 8),
        "Strike recessed sand and reveal core");
    var saved = be.packed();
    var restored =
        (SpecimenBlockEntity)
            BlockEntity.loadStatic(
                pos,
                be.getBlockState(),
                be.saveWithFullMetadata(level.registryAccess()),
                level.registryAccess());
    check(
        h,
        restored != null && ItemStack.matches(saved, restored.packed()),
        "Exact block entity save round trip");
    var drops = Block.getDrops(be.getBlockState(), level, pos, be);
    check(
        h,
        drops.size() == 1 && ItemStack.matches(saved, drops.getFirst()),
        "Mining returns one saved study and no loot");
    level.destroyBlock(pos, false);
    player.setItemInHand(MAIN_HAND, drops.getFirst());
    use(player, floor);
    var moved = (SpecimenBlockEntity) level.getBlockEntity(pos);
    check(
        h,
        ItemStack.matches(saved, moved.packed())
            && moved.volume().condition() == 96
            && Arrays.equals(be.volume().cuts(), moved.volume().cuts())
            && original.equals(ArtifactProfile.read(moved.packed())),
        "Replace without resetting profile, name, damage or cuts");
  }

  private static void use(ServerPlayer p, BlockHitResult hit) {
    p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), MAIN_HAND, hit);
  }

  private static BlockHitResult ray(ServerPlayer p) {
    return p.level()
        .clip(
            new ClipContext(
                p.getEyePosition(),
                p.getEyePosition().add(0, -4, 0),
                ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE,
                p));
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }
}
