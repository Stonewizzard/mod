package com.example.examplemod;

import static com.example.examplemod.ArtifactProfile.Find.PICKAXE_BRIDGE;
import static com.example.examplemod.ArtifactProfile.Find.PICKAXE_LEFT;
import static com.example.examplemod.PickaxeTrait.AQUATIC;
import static com.example.examplemod.PickaxeTrait.FORTUNE;
import static com.example.examplemod.PickaxeTrait.SPEED;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.example.examplemod.ArtifactModifiers.Roll;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class StrengthViseTests {
  private StrengthViseTests() {}

  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(id("strength_vise_environment"));
    event.registerTest(id("strength_vise"), new Test(new TestData<>(
        env, Level.OVERWORLD, id("empty_drop_test"), 160, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private static Identifier id(String key) {
    return Identifier.fromNamespaceAndPath(ExampleMod.MODID, key);
  }

  // Identical fixtures for the native server and client tests. Both transfers are possible.
  public static ItemStack target() {
    return piece(PICKAXE_LEFT, 80,
        new Roll(SPEED.id, .08, .8, ModifierScaling.A, "t6", 6),
        new Roll(FORTUNE.id, .5, .8, ModifierScaling.B, "t4", 4));
  }

  public static ItemStack donor() {
    return piece(PICKAXE_BRIDGE, 70,
        new Roll(SPEED.id, .5, .7, ModifierScaling.D, "t3", 3),
        new Roll(FORTUNE.id, 1.0, .7, ModifierScaling.S, "t2", 2));
  }

  private static ItemStack piece(ArtifactProfile.Find find, int quality, Roll... rolls) {
    var part = ComponentWorkTests.component(find, quality, 2, 1337L + find.ordinal());
    var data = part.get(DataComponents.CUSTOM_DATA).copyTag();
    var record = data.getCompoundOrEmpty(ArtifactModifiers.KEY);
    record.putString("Part", find.name());
    data.put(ArtifactModifiers.KEY, ArtifactModifiers.writeRolls(record, List.of(rolls)));
    part.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    ArtifactQuality.showRecoveredScore(part);
    PickaxeTooltips.markCurrent(part);
    return part;
  }

  private static final class Test extends GameTestInstance {
    Test(TestData<Holder<TestEnvironmentDefinition<?>>> data) { super(data); }
    @Override public MapCodec<? extends GameTestInstance> codec() { return MapCodec.unit(this); }
    @Override protected MutableComponent typeDescription() {
      return Component.literal("Physical strength vise, preview ownership, payment and drop safety");
    }

    @Override
    public void run(GameTestHelper h) {
      check(h, StrengthViseBlockEntity.comparison(SPEED, .256, 1.6).equals("25.6→160%")
          && StrengthViseBlockEntity.comparison(FORTUNE, .5, .5001).equals("0.5→0.5001 lv"),
          "The preview distinguishes small improvements and applies each unit once");
      var world = h.getLevel();
      var pos = h.absolutePos(new BlockPos(3, 2, 3));
      world.setBlockAndUpdate(pos.north(2).below(), Blocks.STONE.defaultBlockState());
      var player = h.makeMockServerPlayerInLevel();
      var other = h.makeMockServerPlayerInLevel();
      for (var p : List.of(player, other)) {
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        p.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() - 1.5);
      }
      world.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
      var vise = place(h, pos);
      use(player, pos, target(), false);
      check(h, vise.target().isEmpty() && ItemStack.matches(player.getMainHandItem(), target()),
          "Missing masonry must reject a target without cost");
      world.setBlockAndUpdate(pos.below(), AncientForgeContent.BRICKS.get().defaultBlockState());
      rejected(h, pos, player, vise);
      load(h, pos, player, vise);
      var hammer = new ItemStack(AncientAnvilContent.IRON_FORGE_HAMMER.get());
      use(player, pos, hammer, true);
      check(h, !vise.donor().isEmpty() && !hammer.isDamaged(), "No blind sacrifices");

      use(player, pos, ItemStack.EMPTY, false);
      check(h, vise.selection() == 0, "First turn previews mining speed");
      var restored = reload(h, vise);
      check(h, restored.selection() == -1 && ItemStack.matches(restored.target(), target())
          && ItemStack.matches(restored.donor(), donor()), "Saves retain both parts but expire approval");
      use(other, pos, ItemStack.EMPTY, true);
      check(h, ItemStack.matches(other.getMainHandItem(), donor()) && vise.donor().isEmpty(),
          "Sneak with empty hands retrieves the donor first");
      use(other, pos, other.getMainHandItem(), false);
      use(player, pos, hammer, true);
      check(h, !vise.donor().isEmpty() && !hammer.isDamaged(),
          "Even removing and reinserting identical parts must cancel a preview");

      use(player, pos, ItemStack.EMPTY, false);
      world.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
      use(player, pos, hammer, true);
      check(h, !vise.donor().isEmpty() && !hammer.isDamaged() && vise.selection() == -1,
          "Support must be present at impact");
      world.setBlockAndUpdate(pos.below(), AncientForgeContent.BRICKS.get().defaultBlockState());
      use(player, pos, ItemStack.EMPTY, false);
      use(other, pos, ItemStack.EMPTY, false);
      check(h, vise.selection() == 1, "A second turn must select Fortune");
      use(player, pos, hammer, true);
      use(other, pos, hammer.copy(), false);
      check(h, ItemStack.matches(vise.donor(), donor()) && !hammer.isDamaged(),
          "A different player's selection or a standing strike cannot spend a donor");
      use(other, pos, hammer, true);
      var improved = vise.target();
      var rolls = ArtifactModifiers.read(improved);
      check(h, vise.donor().isEmpty() && vise.pourStart() == world.getGameTime()
          && hammer.getDamageValue() == 1 && ArtifactQuality.score(improved) == 80
          && rolls.getFirst().equals(ArtifactModifiers.read(target()).getFirst())
          && rolls.get(1).equals(new Roll(FORTUNE.id, 1.0, .8, ModifierScaling.B, "t2", 2)),
          "One impact consumes one donor and improves only the chosen tier at the original grade");
      use(other, pos, hammer, true);
      use(player, pos, ItemStack.EMPTY, true);
      var hot = reload(h, vise);
      check(h, hammer.getDamageValue() == 1 && player.getMainHandItem().isEmpty()
          && ItemStack.matches(vise.target(), improved) && ItemStack.matches(hot.target(), improved)
          && hot.donor().isEmpty() && hot.pourStart() == vise.pourStart(),
          "Repeated strike, retrieval and reload during flow cannot duplicate or remove the output");
      drops(h, pos.east(2), player);
      h.runAfterDelay(StrengthViseBlockEntity.DURATION + 3, () -> {
        player.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() - 1.5);
        use(player, pos, ItemStack.EMPTY, true);
        check(h, vise.pourStart() == -1 && vise.target().isEmpty()
            && ItemStack.matches(player.getMainHandItem(), improved), "Cooled component released once");
        other.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() - 1.5);
        use(other, pos, ItemStack.EMPTY, true);
        check(h, other.getMainHandItem().isEmpty(), "A second player cannot collect again");
        h.succeed();
      });
    }
  }

  private static StrengthViseBlockEntity place(GameTestHelper h, BlockPos pos) {
    h.getLevel().setBlockAndUpdate(pos, StrengthViseContent.BLOCK.get().defaultBlockState());
    return (StrengthViseBlockEntity) h.getLevel().getBlockEntity(pos);
  }

  private static StrengthViseBlockEntity reload(GameTestHelper h, StrengthViseBlockEntity vise) {
    var registries = h.getLevel().registryAccess();
    return (StrengthViseBlockEntity) BlockEntity.loadStatic(vise.getBlockPos(), vise.getBlockState(),
        vise.saveWithFullMetadata(registries), registries);
  }

  private static void use(ServerPlayer player, BlockPos pos, ItemStack held, boolean crouch) {
    player.setItemInHand(MAIN_HAND, held);
    player.setShiftKeyDown(crouch);
    var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    player.gameMode.useItemOn(player, player.level(), held, MAIN_HAND, hit);
  }

  private static void load(GameTestHelper h, BlockPos pos, ServerPlayer player, StrengthViseBlockEntity vise) {
    use(player, pos, target(), false);
    use(player, pos, donor(), false);
    check(h, ItemStack.matches(vise.target(), target()) && ItemStack.matches(vise.donor(), donor())
        && player.getMainHandItem().isEmpty(), "Target and donor must transfer into the vise intact");
  }

  private static void rejected(GameTestHelper h, BlockPos pos, ServerPlayer player, StrengthViseBlockEntity vise) {
    var seedless = target();
    var root = seedless.get(DataComponents.CUSTOM_DATA).copyTag();
    var origin = root.getCompoundOrEmpty(ArtifactQuality.RECOVERED);
    origin.remove("Seed");
    root.put(ArtifactQuality.RECOVERED, origin);
    seedless.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    var zero = piece(PICKAXE_LEFT, 0, new Roll(SPEED.id, .08, 0, ModifierScaling.A, "t6", 6));
    for (var invalid : List.of(seedless, zero)) {
      use(player, pos, invalid, false);
      check(h, vise.target().isEmpty() && !player.getMainHandItem().isEmpty(), "Reject invalid target");
    }

    var capped = piece(PICKAXE_LEFT, 80, new Roll(AQUATIC.id, .39, .8, ModifierScaling.B, "t3", 3));
    ComponentWork.apply(ComponentStationKind.RESTORER, capped, 0, RandomSource.create(1));
    use(player, pos, capped, false);
    var water = piece(PICKAXE_BRIDGE, 80, new Roll(AQUATIC.id, .5, .8, ModifierScaling.B, "t2", 2));
    use(player, pos, water, false);
    check(h, ItemStack.matches(vise.target(), capped) && vise.donor().isEmpty()
        && ItemStack.matches(player.getMainHandItem(), water),
        "Restored quality already caps this bonus, so no donor should be accepted");
    use(player, pos, ItemStack.EMPTY, true);
    use(player, pos, target(), false);
    var locked = donor();
    var corrupted = donor();
    ComponentWork.apply(ComponentStationKind.LOCKER, locked, 0, RandomSource.create(1));
    ComponentWork.apply(ComponentStationKind.CORRUPTOR, corrupted, 0, RandomSource.create(2));
    var hidden = piece(PICKAXE_BRIDGE, 80, new Roll(SPEED.id, .5, .8, ModifierScaling.B, "t3", 3),
        new Roll(AncientModifiers.ID, 0, .8, ModifierScaling.B));
    for (var refused : List.of(target(), locked, corrupted, hidden)) {
      use(player, pos, refused, false);
      check(h, vise.donor().isEmpty() && ItemStack.matches(player.getMainHandItem(), refused),
          "Equal, locked, corrupted and veiled donors must remain in hand");
    }
    use(player, pos, ItemStack.EMPTY, true);
  }

  private static void drops(GameTestHelper h, BlockPos pos, ServerPlayer player) {
    var world = h.getLevel();
    world.setBlockAndUpdate(pos.below(), AncientForgeContent.BRICKS.get().defaultBlockState());
    var bounds = new AABB(pos).inflate(2);
    for (boolean hot : List.of(false, true)) {
      var vise = place(h, pos);
      load(h, pos, player, vise);
      if (hot) {
        use(player, pos, ItemStack.EMPTY, false);
        use(player, pos, new ItemStack(AncientAnvilContent.IRON_FORGE_HAMMER.get()), true);
      }
      var product = vise.target();
      world.destroyBlock(pos, true);
      var drops = world.getEntitiesOfClass(ItemEntity.class, bounds);
      check(h, drops.stream().filter(e -> ItemStack.matches(product, e.getItem())).count() == 1
          && drops.stream().filter(e -> ItemStack.matches(donor(), e.getItem())).count() == (hot ? 0 : 1),
          "Breaking the vise returns the held parts exactly once, including during flow");
      drops.forEach(ItemEntity::discard);
    }
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }
}
