package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashSet;
import java.util.Random;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class SpecimenTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    HammerLessonTests.register(event);
    LargeGeodeTests.register(event);
    var env = event.registerEnvironment(Identifier.parse("examplemod:specimen_environment"));
    event.registerTest(
        Identifier.parse("examplemod:placeable_excavation"),
        new SpecimenTests(
            new TestData<>(
                env,
                Level.OVERWORLD,
                Identifier.parse("examplemod:empty_drop_test"),
                400,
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
    var lip =
        new BlockHitResult(new Vec3(14 / 16d, 1, 8.5 / 16), Direction.UP, BlockPos.ZERO, false);
    check(
        h, SpecimenShape.target(raw, lip) == cell(13, 15, 8), "Bevel seam selects the solid edge");
    var miss =
        new BlockHitResult(new Vec3(14.01 / 16, 1, 8.5 / 16), Direction.UP, BlockPos.ZERO, false);
    check(h, SpecimenShape.target(raw, miss) == OUTSIDE, "Never snap across open air");
    var front = cell(8, 12, 6);
    var back = cell(8, 12, 9);
    var cuts = new BitSet(CELLS);
    cuts.set(0, CELLS);
    cuts.clear(front);
    cuts.clear(back);
    var last = new SpecimenVolume(cuts.toByteArray(), 0, false);
    var swept = last.work(front, Direction.NORTH, Tool.BRUSH);
    check(
        h,
        last.finishing()
            && last.remaining() == 2
            && swept.remaining() == 1
            && swept.material(back) == Material.DUST
            && swept.work(back, Direction.SOUTH, Tool.BRUSH).complete(),
        "The last grains on opposite sides of the tip must be brushed independently");
    int frontRock = cell(8, 8, 0);
    var bore = raw.work(frontRock, Direction.NORTH, Tool.DRILL);
    check(
        h,
        bore.cleared() == 27
            && bore.exposed(cell(8, 8, 3), Direction.NORTH)
            && bore.material(cell(6, 8, 0)) == Material.ROCK,
        "Three by three bore stops on sand");
    var edge = cell(6, 8, 1);
    // Work a ledge beside the sand, shallow enough for hammer shock to reach it.
    var ledgeCuts = BitSet.valueOf(bore.cuts());
    ledgeCuts.set(cell(6, 8, 0));
    var ledge = new SpecimenVolume(ledgeCuts.toByteArray(), 0, false);
    check(
        h,
        ledge.preview(edge, Direction.NORTH, Tool.HAMMER).damage() == 4
            && ledge.work(edge, Direction.NORTH, Tool.HAMMER).condition() == 96
            && ledge.work(edge, Direction.NORTH, Tool.DRILL).condition() == 100,
        "An exposed edge warns of hammer shock while a drill stays safe");
    check(
        h,
        ledge.exposed(edge, Direction.EAST)
            && ledge.preview(edge, Direction.EAST, Tool.HAMMER).cells().get(edge)
            && ledge.preview(edge, Direction.EAST, Tool.HAMMER).damage() == 0
            && ledge.work(edge, Direction.EAST, Tool.HAMMER).condition() == 100,
        "A side blow on the same pixel misses the exposed sand");
    var deep = raw.work(cell(2, 8, 0), Direction.NORTH, Tool.DRILL);
    check(
        h,
        deep.exposed(cell(2, 8, 10), Direction.NORTH)
            && raw.work(frontRock, Direction.NORTH, Tool.HAMMER).cleared() > bore.cleared(),
        "Drill reaches deep stone while the hammer clears bulk");
    checkRays(h, deep);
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
    verifyCache(h, "desert_pyramid", true);
    verifyCache(h, "simple_dungeon", false);
    verifyGeodes(h);
    verifyTips(h);
    verifyBadlands(h);
    verifyWorld(h);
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

  private static SpecimenVolume clearFromSides(GameTestHelper h, SpecimenVolume s) {
    var raw = s;
    var rng = new Random(61);
    for (int count = 0; count < 400 && !s.complete(); count++) {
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
      if (tool == Tool.HAMMER && s.preview(chosen, face, tool).damage() > 0) tool = Tool.DRILL;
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
        h, s.complete() && s.percent() == 100 && s.condition() == 100, "Reach a pristine display");
    checkRays(h, s);
    for (int i = 0; i < CELLS; i++)
      check(
          h,
          s.material(i) == (raw.material(i).relic() ? raw.material(i) : Material.AIR),
          "No relic pixel is removed, no matrix pixel remains");
    return s;
  }

  private static void verifyCache(GameTestHelper h, String chest, boolean enabled) {
    var key = ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse("minecraft:chests/" + chest));
    var table = h.getLevel().getServer().reloadableRegistries().getLootTable(key);
    var params = new LootParams.Builder(h.getLevel())
        .withParameter(LootContextParams.ORIGIN, h.absoluteVec(new Vec3(1, 1, 1)))
        .create(LootContextParamSets.CHEST);
    var random = RandomSource.create(0x4fc925b17e3L);
    var layouts = new HashSet<String>();
    int finds = 0;
    for (int i = 0; i < 600; i++) {
      var loot = table.getRandomItems(params, random);
      var studies = loot.stream().filter(s -> s.is(ExampleMod.SPECIMEN_ITEM.get())).toList();
      check(h, studies.size() <= (enabled ? 1 : 0), "Unexpected cache count in " + chest);
      if (studies.isEmpty()) continue;
      var study = studies.getFirst();
      var volume = SpecimenBlockEntity.read(study);
      check(h, loot.size() > 1 && study.getCount() == 1 && volume.cleared() == 0
              && volume.pose() != Pose.CORE && ArtifactProfile.sealed(study)
              && ArtifactProfile.read(study).find() == ArtifactProfile.Find.PICKAXE_LEFT
              && !ArtifactModifiers.read(study).isEmpty(),
          "One sealed component specimen alongside normal loot");
      layouts.add(volume.crust().name() + "/" + volume.pose().name());
      finds++;
    }
    if (enabled)
      check(h, finds >= 30 && finds <= 90 && layouts.size() == 6,
          "Expected all six layouts at about one in ten, saw " + finds + " finds in " + layouts);
  }

  private static void verifyGeodes(GameTestHelper h) {
    var models = new HashSet<Identifier>();
    var labels = new HashSet<Component>();
    var base = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
    for (var stack : new ItemStack[]{base, SpecimenBlockEntity.hardenedSample()}) {
      models.add(stack.get(DataComponents.ITEM_MODEL));
      labels.add(stack.getHoverName());
    }
    var pos = h.absolutePos(new BlockPos(3, 2, 3));
    var level = h.getLevel();
    level.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState());
    var block = (SpecimenBlockEntity) level.getBlockEntity(pos);
    block.place(base);
    check(h, block.volume().pose() == Pose.CORE
        && ArtifactProfile.read(block.packed()).find() == ArtifactProfile.Find.RESONANT_CORE,
        "Ordinary sandstone still contains the original core");
    for (var deposit : Deposit.values()) {
      var template = GeodeShell.unopened(deposit);
      var model = template.get(DataComponents.ITEM_MODEL);
      var name = template.getHoverName();
      check(h, model != null && models.add(model) && labels.add(name), "Distinct geode shells");
      template.set(DataComponents.CUSTOM_NAME, Component.literal("Little mountain"));
      var poses = new HashSet<Pose>();
      var random = RandomSource.create(382);
      for (int trial = 0; trial < 30; trial++) {
        var placed = GeodeShell.placed(template, random);
        var volume = SpecimenBlockEntity.read(placed);
        poses.add(volume.pose());
        check(h, volume.deposit() == deposit && ArtifactProfile.sealed(placed)
            && !ArtifactProfile.sealed(template) && !ArtifactModifiers.read(placed).isEmpty()
            && model.equals(placed.get(DataComponents.ITEM_MODEL))
            && name.equals(placed.get(DataComponents.ITEM_NAME)), "Only geology is public");
      }
      check(h, poses.size() == 3 && !poses.contains(Pose.CORE), "One shell can contain all tip poses");
      block.place(template);
      var sealed = block.pickup();
      block.place(sealed);
      check(h, ItemStack.matches(sealed, block.pickup()) && sealed.getHoverName().equals(
          Component.literal("Little mountain")), "Packing never rerolls a named geode");
    }
    level.removeBlock(pos, false);
  }

  private static void verifyTips(GameTestHelper h) {
    var silhouettes = new HashSet<BitSet>();
    for (var pose : new Pose[] {Pose.FLAT, Pose.UPRIGHT, Pose.DIAGONAL}) {
      int compact = 0;
      for (var crust : new Crust[] {Crust.STANDARD, Crust.BADLANDS}) {
        long seed = 101L * (2 * pose.ordinal() + crust.ordinal());
        var sample = SpecimenTip.sample(seed, 3, crust, pose);
        sample.set(DataComponents.CUSTOM_NAME, Component.literal("Field tip " + seed));
        var raw = SpecimenBlockEntity.read(sample);
        check(h, raw.pose() == pose && raw.crust() == crust, "Read the sealed layout");
        if (crust == Crust.STANDARD) compact = raw.remaining();
        else check(h, raw.remaining() > compact, "Broad shell needs more cover");
        checkRays(h, raw);
        var cleared = clearFromSides(h, raw);
        var shape = new BitSet(CELLS);
        int grain = OUTSIDE;
        for (int i = 0; i < CELLS; i++) {
          if (!cleared.material(i).relic()) continue;
          shape.set(i);
          int above = step(i, Direction.UP);
          if (cleared.visibleFrom(i, Direction.UP) && raw.material(above) == Material.DUST)
            grain = above;
        }
        if (crust == Crust.STANDARD)
          check(h, silhouettes.add(shape), "Each pose needs a distinct tip silhouette");
        check(h, grain != OUTSIDE, "Need a brushable grain directly above the tip");
        // Make a near-finished fixture. Only the player's final blow counts as a world stroke.
        var cuts = BitSet.valueOf(cleared.cuts());
        cuts.clear(grain);
        var partial = new SpecimenVolume(cuts.toByteArray(), 0, false, crust, pose);
        SpecimenBlockEntity.write(sample, partial);
        check(h, SpecimenTip.reward(sample, partial, 0).isEmpty(), "Reject an early claim");
        recoverTip(h, sample, grain, seed, crust, pose);
      }
    }
  }

  private static void recoverTip(
      GameTestHelper h, ItemStack sample, int grain, long seed, Crust crust, Pose pose) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 1, 3));
    var first = h.makeMockServerPlayerInLevel();
    var second = h.makeMockServerPlayerInLevel();
    for (var player : new ServerPlayer[] {first, second}) {
      player.setGameMode(GameType.SURVIVAL);
      player.snapTo(pos.getX() + (x(grain) + .5) / 16, pos.getY() + 1.2,
          pos.getZ() + (z(grain) + .5) / 16);
      player.setShiftKeyDown(true);
    }
    level.setBlock(pos, ExampleMod.SPECIMEN.get().defaultBlockState(), 3);
    var be = (SpecimenBlockEntity) level.getBlockEntity(pos);
    be.place(sample);
    var saved = be.packed();
    use(first, ray(first));
    check(h, level.getBlockState(pos).isAir() && ItemStack.matches(saved, first.getMainHandItem()),
        "Packing must preserve the part, modifiers, pose and cuts");
    level.setBlock(pos, ExampleMod.SPECIMEN.get().defaultBlockState(), 3);
    var moved = (SpecimenBlockEntity) level.getBlockEntity(pos);
    moved.place(first.getMainHandItem());
    first.setShiftKeyDown(false);
    first.setItemInHand(MAIN_HAND, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));
    var hit = ray(first);
    check(h, moved.target(hit) == grain && moved.strokes() == 0, "Aim at the last grain");
    use(first, hit);
    use(first, hit);
    check(h, moved.volume().complete() && moved.strokes() == 1 && moved.volume().condition() == 96,
        "Only the accepted impact counts toward the recovery record");
    var restored =
        (SpecimenBlockEntity)
            BlockEntity.loadStatic(
                pos, moved.getBlockState(), moved.saveWithFullMetadata(level.registryAccess()),
                level.registryAccess());
    check(h, restored != null && restored.strokes() == 1 && restored.volume().complete()
            && restored.volume().pose() == pose && restored.volume().crust() == crust
            && ItemStack.matches(moved.packed(), restored.packed()),
        "A completed tip must save as a display until collection");

    var drops = Block.getDrops(moved.getBlockState(), level, pos, moved);
    first.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    first.setShiftKeyDown(true);
    var claim = ray(first);
    var stale = ray(second);
    use(first, claim);
    use(second, stale);
    var result = first.getMainHandItem();
    check(h, level.getBlockState(pos).isAir() && second.getMainHandItem().isEmpty()
            && result.getCount() == 1 && result.is(ReconstructionContent.LEFT.get())
            && drops.size() == 1 && ItemStack.matches(result, drops.getFirst())
            && ItemStack.matches(result, restored.pickup()),
        "Two same-tick claims must yield one tip matching the saved display and mining drop");
    var record = ComponentWork.recovered(result);
    var rolls = ArtifactModifiers.read(sample);
    check(h, record.getLongOr("Seed", -1) == seed && record.getIntOr("Rarity", -1) == 3
            && Component.literal("Field tip " + seed).equals(result.get(DataComponents.CUSTOM_NAME))
            && record.getIntOr("Strokes", -1) == 1 && ArtifactQuality.score(result) == 96
            && record.getStringOr("Pose", "").equals(pose.name())
            && record.getStringOr("Crust", "").equals(crust.name())
            && record.getStringOr("ShapeId", "").equals("examplemod:pickaxe_left_tip")
            && record.getStringOr("NativeFinish", "").equals(SpecimenTip.sealedFinish(sample))
            && !rolls.isEmpty() && ArtifactModifiers.read(result).equals(
                rolls.stream().map(roll -> roll.withQuality(.96)).toList())
            && ComponentWork.offers(sample).equals(ComponentWork.offers(result)),
        "Recovery must preserve the sealed tip and only adjust its excavation quality");
    first.discard();
    second.discard();
  }

  private static void verifyBadlands(GameTestHelper h) {
    var item = SpecimenBlockEntity.badlandsSample();
    var clay = SpecimenBlockEntity.read(item);
    var standard = new SpecimenVolume();
    int front = cell(8, 8, 0);
    var chipped = clay.work(front, Direction.NORTH, Tool.DRILL);
    var struck = clay.work(front, Direction.NORTH, Tool.HAMMER);
    check(
        h,
        standard.remaining() == 3044 && clay.remaining() == 3344
            && clay.compacted(front) && !standard.compacted(front)
            && chipped.cleared() == 9 && chipped.exposed(cell(8, 8, 1), Direction.NORTH)
            && struck.cleared() == standard.work(front, Direction.NORTH, Tool.HAMMER).cleared()
            && struck.cleared() > 150 && struck.condition() == 100,
        "Dense clay has more cover, a shallow drill cut and the normal hammer footprint");
    checkRays(h, clay);
    checkRays(h, struck);
    var bore = clay;
    for (int z = 0; z < 3; z++) bore = bore.work(cell(8, 12, z), Direction.NORTH, Tool.DRILL);
    int soft = cell(8, 12, 3);
    check(
        h,
        bore.cleared() == 27 && !bore.compacted(soft)
            && bore.work(soft, Direction.NORTH, Tool.DRILL).cleared() > bore.cleared() + 9,
        "Drill recovers its deep bore under the three dense outer layers");

    var level = h.getLevel();
    var at = h.absolutePos(new BlockPos(2, 1, 3));
    level.setBlock(at, ExampleMod.SPECIMEN.get().defaultBlockState(), 3);
    var be = (SpecimenBlockEntity) level.getBlockEntity(at);
    var opened = clay.work(cell(8, 15, 8), Direction.UP, Tool.HAMMER);
    var damaged = opened.work(cell(8, 13, 8), Direction.UP, Tool.HAMMER);
    SpecimenBlockEntity.write(item, damaged);
    be.place(item);
    var packed = be.pickup();
    var restored =
        (SpecimenBlockEntity)
            BlockEntity.loadStatic(
                at, be.getBlockState(), be.saveWithFullMetadata(level.registryAccess()),
                level.registryAccess());
    check(
        h,
        restored != null && restored.volume().crust() == Crust.BADLANDS
            && restored.volume().condition() == 96
            && Arrays.equals(damaged.cuts(), restored.volume().cuts())
            && ArtifactProfile.sealed(packed) && ItemStack.matches(packed, restored.pickup()),
        "Badlands origin, damage and cuts survive saving and pickup");

    level.destroyBlock(at, false);
    var moved = at.east();
    level.setBlock(moved, ExampleMod.SPECIMEN.get().defaultBlockState(), 3);
    var placed = (SpecimenBlockEntity) level.getBlockEntity(moved);
    placed.place(packed);
    check(h, ItemStack.matches(packed, placed.packed()), "Replant the exact Badlands artifact");

    var finished = SpecimenBlockEntity.badlandsSample();
    SpecimenBlockEntity.write(finished, clearFromSides(h, clay));
    placed.place(finished);
    var drops = Block.getDrops(placed.getBlockState(), level, moved, placed);
    check(
        h,
        drops.size() == 1 && drops.getFirst().getCount() == 1
            && drops.getFirst().is(ArchaeologyContent.CORE.get()),
        "Finished Badlands display gives one core");
    level.destroyBlock(moved, false);
  }

  private static void verifyWorld(GameTestHelper h) {
    var level = h.getLevel();
    for (int x = 0; x < 8; x++)
      for (int z = 0; z < 8; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    var pos = h.absolutePos(new BlockPos(5, 2, 4));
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
    var mob = h.spawn(ExampleMod.CRUNCHER.get(), new BlockPos(1, 1, 4));
    mob.mobInteract(player, MAIN_HAND);
    check(
        h,
        !mob.isCrunching() && SpecimenBlockEntity.read(player.getMainHandItem()).hardened(),
        "Hand feeding cannot unlock a specimen");
    use(player, floor);
    var placed = (SpecimenBlockEntity) level.getBlockEntity(pos);
    check(h, placed != null && placed.volume().hardened(), "Still locked after moving");
    var eyeStand = player.position();
    player.snapTo(pos.getX() + 2, pos.getY(), pos.getZ() + 2);
    var rules = level.getGameRules();
    boolean griefing = rules.get(GameRules.MOB_GRIEFING);
    rules.set(GameRules.MOB_GRIEFING, true, level.getServer());
    int[] bites = {0};
    Consumer<PlayLevelSoundEvent> listen = event -> {
      if (event.getLevel() == level && event.getSound() != null
          && event.getSound().value() == ExampleMod.CRUNCHER_BITE.get()) {
        check(h, event.getNewVolume() > 0 && mob.isCrunching(), "Sound must land during a bite");
        bites[0]++;
      }
    };
    NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.class, listen);
    boolean[] sawBite = {false};
    h.onEachTick(
        () -> {
          if (!mob.isCrunching()) return;
          sawBite[0] = true;
          check(
              h,
              mob.biteTarget().equals(pos)
                  && mob.biteTime(0) >= 0
                  && mob.position().distanceToSqr(Vec3.atBottomCenterOf(pos.west(3).below())) < .03,
              "Bite from the near side with room for the whole head");
        });
    h.runAfterDelay(
        300,
        () -> {
          NeoForge.EVENT_BUS.unregister(listen);
          rules.set(GameRules.MOB_GRIEFING, griefing, level.getServer());
          mob.discard();
          check(
              h,
              sawBite[0] && level.getBlockEntity(pos) == placed
                  && !placed.volume().hardened()
                  && Identifier.parse("examplemod:excavation_specimen").equals(
                      placed.packed().get(DataComponents.ITEM_MODEL))
                  && original.equals(ArtifactProfile.read(placed.packed()))
                  && Component.literal("Field sample")
                      .equals(placed.packed().get(DataComponents.CUSTOM_NAME)),
              "Adult must walk over and crack the same named sample on its pedestal. Position "
                  + mob.position() + ", target " + pos + ", observed bite " + sawBite[0]
                  + ", hardened " + placed.volume().hardened());
          check(h, bites[0] == 4, "Expected four audible impacts, heard " + bites[0]);
          player.snapTo(eyeStand.x, eyeStand.y, eyeStand.z);
          excavate(h, player, placed, floor, top);
          h.succeed();
        });
  }

  private static void excavate(
      GameTestHelper h,
      ServerPlayer player,
      SpecimenBlockEntity be,
      BlockHitResult floor,
      BlockHitResult top) {
    var pos = be.getBlockPos();
    var level = h.getLevel();
    var original = ArtifactProfile.read(be.packed());
    player.setItemInHand(MAIN_HAND, new ItemStack(ExampleMod.MAGNIFYING_GLASS.get()));
    use(player, top);
    check(h, be.volume().cleared() == 0, "Inspection cannot dig");
    player.setItemInHand(MAIN_HAND, new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get()));
    use(player, top);
    check(
        h,
        be.volume().cleared() == 24 && player.getMainHandItem().getDamageValue() == 1,
        "Drill to the uneven sand surface");
    var recessed = ray(player);
    check(
        h,
        be.target(recessed) == cell(8, 13, 8) && be.target(top) == OUTSIDE,
        "Native ray enters hole. Old hit rejected");
    player.setItemInHand(MAIN_HAND, new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()));
    use(player, top);
    check(h, be.volume().cleared() == 24, "Another swing at stale geometry does nothing");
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
