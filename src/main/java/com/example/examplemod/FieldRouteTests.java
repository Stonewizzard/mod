package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** A single sealed station find through the stand, companion, save and competing pickups. */
public final class FieldRouteTests extends GameTestInstance {
  private static final int FRONT = cell(8, 9, 0);

  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:wooded_field_environment"));
    event.registerTest(Identifier.parse("examplemod:wooded_field_route"),
        new FieldRouteTests(new TestData<>(env, Level.OVERWORLD,
            Identifier.parse("examplemod:empty_drop_test"), 200, 0, true, Rotation.NONE,
            false, 1, 1, false, 0)));
  }

  private FieldRouteTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override public MapCodec<? extends GameTestInstance> codec() { return MapCodec.unit(this); }

  @Override protected MutableComponent typeDescription() {
    return Component.literal("Wooded quarry cache to one recovered pickaxe tip");
  }

  @Override public void run(GameTestHelper h) {
    var level = h.getLevel();
    legacy(h);
    var rules = level.getGameRules();
    boolean grief = rules.get(GameRules.MOB_GRIEFING);
    try {
      // Supply the station's biome without changing any neighboring GameTest's terrain.
      var woods = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.WOODED_BADLANDS);
      rules.set(GameRules.MOB_GRIEFING, false, level.getServer());
      check(h, QuarryCacheLoot.cover(woods, QuarryCacheLoot.canRevive(level)) == Deposit.PLAIN,
          "The station must withhold the braid if pulling is forbidden");
      rules.set(GameRules.MOB_GRIEFING, true, level.getServer());
      var deposit = QuarryCacheLoot.cover(woods, QuarryCacheLoot.canRevive(level));
      var sample = QuarryCacheLoot.study(RandomSource.create(23), deposit);
      check(h, SpecimenBlockEntity.read(sample).braided() && ArtifactProfile.read(sample).rarity() == 2
          && !ArtifactModifiers.read(sample).isEmpty(), "Loaded fossil recipe enables a sealed Rare lock");
      sample.set(DataComponents.CUSTOM_NAME, Component.literal("North quarry"));
      recover(h, sample);
    } finally {
      rules.set(GameRules.MOB_GRIEFING, grief, level.getServer());
    }
    h.succeed();
  }

  // Build a main-branch v1 tag directly. A round trip with only the new writer
  // would not catch an incompatible change to the original four fields.
  private static void legacy(GameTestHelper h) {
    var world = h.getLevel();
    var pos = h.absolutePos(new BlockPos(1, 2, 1));
    world.setBlockAndUpdate(pos, ExampleMod.SPECIMEN.get().defaultBlockState());
    var entity = (SpecimenBlockEntity) world.getBlockEntity(pos);
    var mask = new java.util.BitSet(CELLS);
    mask.set(cell(8, 8, 0));
    for (boolean finished : new boolean[]{false, true}) {
      if (finished) mask.set(0, CELLS);
      var item = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
      var original = new CompoundTag();
      original.putInt("Version", 1);
      original.putByteArray("Removed", mask.toByteArray());
      original.putInt("Damage", 4);
      original.putBoolean("Hardened", false);
      var data = new CompoundTag();
      data.put("examplemod:excavation_volume", original);
      item.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
      item.set(DataComponents.CUSTOM_NAME, Component.literal("Before the survey"));
      new ArtifactProfile(9393L, 1, ArtifactProfile.Matrix.SANDSTONE,
          ArtifactProfile.Find.RESONANT_CORE).write(item);
      entity.place(item);
      var saved = entity.saveWithFullMetadata(world.registryAccess());
      var restored = (SpecimenBlockEntity) BlockEntity.loadStatic(pos, entity.getBlockState(),
          saved, world.registryAccess());
      check(h, restored != null && restored.volume().pose() == Pose.CORE
          && restored.volume().crust() == Crust.STANDARD && restored.volume().condition() == 96
          && restored.volume().complete() == finished && restored.strokes() == 0,
          "Read a named v1 display without a tip seal");
      var result = restored.pickup();
      check(h, finished ? result.is(ArchaeologyContent.CORE.get()) && result.getCount() == 1
          : ItemStack.matches(item, result), "Legacy pickup keeps the partial study or yields one core");
    }
    world.removeBlock(pos, false);
  }

  private static void recover(GameTestHelper h, ItemStack original) {
    var level = h.getLevel();
    for (int x = 0; x < 8; x++)
      for (int z = 0; z < 8; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    var pos = h.absolutePos(new BlockPos(3, 3, 5));
    var base = ExampleMod.SURVEY_STAND.get();
    level.setBlockAndUpdate(pos.below(), base.defaultBlockState());
    var stand = (SurveyStandBlockEntity) level.getBlockEntity(pos.below());
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.setItemInHand(MAIN_HAND, original.copy());
    var study = place(h, player, pos);
    player.snapTo(pos.getX() + .5, pos.getY() - 1, pos.getZ() - 2);
    use(player, ray(player, Vec3.atCenterOf(pos.below())));
    check(h, stand.reading().active() && stand.reading().pin(8) == 0
        && ItemStack.matches(study.packed(), original), "The probe cannot read through the root mat");

    var brush = new ItemStack(Items.BRUSH);
    var drill = new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
    strike(h, player, study, FRONT, NORTH, brush);
    check(h, study.volume().pullReady() && stand.reading().pin(8) == 0,
        "A brushed lock still masks the clay");
    player.snapTo(pos.getX() + 2.5, pos.getY() - 1, pos.getZ() + .5);
    var mob = h.spawn(RootsnoutContent.ROOTSNOUT.get(), new BlockPos(3, 2, 3));
    var feet = Vec3.atBottomCenterOf(pos.north(2).below());
    mob.setNoAi(true);
    mob.snapTo(feet.x, feet.y, feet.z, 0, 0);
    var roots = new ItemStack(Items.HANGING_ROOTS, 2);
    player.setItemInHand(MAIN_HAND, roots);
    var offer = new PlayerInteractEvent.RightClickBlock(player, MAIN_HAND, pos,
        ray(player, Vec3.atCenterOf(pos)));
    NeoForge.EVENT_BUS.post(offer);
    var cuts = study.volume().cuts();
    for (int tick = 1; tick < Rootsnout.RELEASE; tick++) mob.advance(level);
    check(h, offer.isCanceled() && mob.raisedPull() && roots.getCount() == 2
        && study.volume().braided(), "Brace above the instrument without early payment");
    mob.advance(level);
    check(h, !study.volume().braided() && roots.getCount() == 1 && study.strokes() == 1
        && Arrays.equals(cuts, study.volume().cuts()) && stand.reading().pin(8) == 2,
        "Release reveals two clay layers without excavating them");
    for (int tick = Rootsnout.RELEASE; tick <= Rootsnout.DURATION; tick++) mob.advance(level);
    check(h, mob.pullTicks() == 0 && roots.getCount() == 1, "Recovery cannot bill a second root");
    mob.discard();
    strike(h, player, study, cell(8, 8, 1), NORTH, drill);
    check(h, stand.reading().pin(8) == 1, "The drill removes one newly exposed layer");

    var packed = study.packed();
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    player.setShiftKeyDown(true);
    use(player, aim(player, pos, cell(8, 8, 2), NORTH));
    check(h, !stand.reading().active() && ItemStack.matches(player.getMainHandItem(), packed)
        && level.getBlockState(pos).isAir(), "Packing parks the probe and keeps the released study");
    player.setShiftKeyDown(false);
    study = place(h, player, pos);
    var loaded = (SpecimenBlockEntity) BlockEntity.loadStatic(pos, study.getBlockState(),
        study.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
    check(h, loaded != null && ItemStack.matches(loaded.packed(), packed)
        && !loaded.volume().braided() && loaded.strokes() == 2, "Reload cannot rebind the roots");
    level.setBlockEntity(loaded);
    check(h, stand.reading().pin(8) == 1, "The stand must follow the reloaded block entity");

    finish(h, player, loaded, brush, drill);
    check(h, !stand.reading().active(), "A completed display has no crust to survey");
    var other = h.makeMockServerPlayerInLevel();
    other.setGameMode(GameType.SURVIVAL);
    for (var p : new ServerPlayer[] {player, other}) {
      p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      p.setShiftKeyDown(true);
    }
    int tip = 0;
    while (tip < CELLS && !loaded.volume().visibleFrom(tip, Direction.UP)) tip++;
    check(h, tip < CELLS, "An exposed tooth must remain for pickup");
    var first = aim(player, pos, tip, Direction.UP);
    var stale = aim(other, pos, tip, Direction.UP);
    use(player, first);
    use(other, stale);
    var result = player.getMainHandItem();
    var record = ComponentWork.recovered(result);
    check(h, level.getBlockState(pos).isAir() && other.getMainHandItem().isEmpty()
        && result.is(ReconstructionContent.LEFT.get()) && result.getCount() == 1
        && record.getLongOr("Seed", -1) == ArtifactProfile.read(original).seed()
        && record.getIntOr("Rarity", -1) == 2 && record.getIntOr("Strokes", -1) == loaded.strokes()
        && record.getStringOr("Pose", "").equals(SpecimenBlockEntity.read(original).pose().name())
        && ArtifactQuality.score(result) == 100 && ArtifactModifiers.read(result).equals(ArtifactModifiers.read(original))
        && original.get(DataComponents.CUSTOM_NAME).equals(result.get(DataComponents.CUSTOM_NAME)),
        "Only the first collector gets the named Rare tip, original rolls and full work history");
  }

  private static SpecimenBlockEntity place(GameTestHelper h, ServerPlayer player, BlockPos pos) {
    player.snapTo(pos.getX() + .5, pos.getY() + 1.2, pos.getZ() + .5);
    use(player, ray(player, Vec3.atCenterOf(pos.below())));
    var study = (SpecimenBlockEntity) h.getLevel().getBlockEntity(pos);
    check(h, study != null && player.getMainHandItem().isEmpty(), "Place exactly one study on top");
    return study;
  }

  // Same rotating starting column as RegionalTests, using real block clicks and tool wear.
  private static void finish(GameTestHelper h, ServerPlayer player, SpecimenBlockEntity study,
      ItemStack brush, ItemStack drill) {
    var hammer = new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get());
    int cursor = FRONT;
    while (!study.volume().complete()) {
      var v = study.volume();
      int hit = OUTSIDE;
      Direction face = NORTH;
      search: for (int n = 0; n < CELLS; n++) {
        int i = (cursor + n) % CELLS;
        if (v.material(i).relic() || v.material(i) == Material.AIR) continue;
        for (var d : Direction.values()) {
          if (d == Direction.DOWN || !v.visibleFrom(i, d)) continue;
          hit = i;
          face = d;
          break search;
        }
      }
      check(h, hit != OUTSIDE, "No underside access on the stand");
      cursor = (hit + 1459) % CELLS;
      var tool = v.material(hit) != Material.ROCK ? brush
          : v.preview(hit, face, Tool.HAMMER).damage() == 0 ? hammer : drill;
      strike(h, player, study, hit, face, tool);
    }
  }

  private static void strike(GameTestHelper h, ServerPlayer p, SpecimenBlockEntity study,
      int i, Direction face, ItemStack tool) {
    p.setItemInHand(MAIN_HAND, tool);
    // Advance only the tool clock. One basic hammer swing has the longest delay.
    for (int n = 0; n < 8 && p.getCooldowns().isOnCooldown(tool); n++) p.getCooldowns().tick();
    var hit = aim(p, study.getBlockPos(), i, face);
    int strokes = study.strokes();
    check(h, study.target(hit) == i && hit.getDirection() == face, "Native ray missed " + i);
    use(p, hit);
    check(h, study.strokes() == strokes + 1 && study.volume().material(i) == Material.AIR
        && study.volume().condition() == 100, "Expected one clean cut at " + i + " from " + face);
  }

  private static BlockHitResult aim(ServerPlayer p, BlockPos pos, int i, Direction face) {
    var center = Vec3.atLowerCornerOf(pos).add((x(i) + .5) / 16, (y(i) + .5) / 16, (z(i) + .5) / 16);
    var eye = center.add(2 * face.getStepX(), 2 * face.getStepY(), 2 * face.getStepZ());
    p.snapTo(eye.x, eye.y - p.getEyeHeight(), eye.z);
    return ray(p, center);
  }

  private static BlockHitResult ray(ServerPlayer player, Vec3 target) {
    return player.level().clip(new ClipContext(player.getEyePosition(), target,
        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
  }

  private static void use(ServerPlayer player, BlockHitResult hit) {
    player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), MAIN_HAND, hit);
  }

  private static void check(GameTestHelper h, boolean ok, String reason) {
    if (!ok) throw h.assertionException(reason);
  }
}
