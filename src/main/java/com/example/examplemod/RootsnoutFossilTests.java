package com.example.examplemod;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

public final class RootsnoutFossilTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:rootsnout_revival_environment"));
    event.registerTest(Identifier.parse("examplemod:rootsnout_revival"),
        new RootsnoutFossilTests(new TestData<>(env, Level.OVERWORLD,
            Identifier.parse("examplemod:empty_drop_test"), 100, 0, true, Rotation.NONE,
            false, 1, 1, false, 0)));
  }

  private RootsnoutFossilTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Revive a named Rootsnout on moss");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    var moss = h.absolutePos(new BlockPos(3, 1, 3));
    var area = new AABB(moss.above()).inflate(2);
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(moss.getX() + 3, moss.getY() + 1, moss.getZ() + .5);
    var name = Component.literal("Thicket");
    // The revival must be reachable from vanilla ingredients before the first braided find.
    var scrap = assemble(h, CraftingInput.of(1, 1, List.of(new ItemStack(Items.NETHERITE_SCRAP))));
    check(h, scrap.is(AncientAnvilContent.SCRAP_ITEM.get()) && scrap.getCount() == 9,
        "One Netherite Scrap must supply nine Ancient Scrap");
    var fossil = craftFossil(h, scrap.split(1));
    fossil.set(DataComponents.CUSTOM_NAME, name);
    player.setItemInHand(MAIN_HAND, fossil);
    level.setBlockAndUpdate(moss, Blocks.STONE.defaultBlockState());
    use(player, moss);
    level.setBlockAndUpdate(moss, Blocks.MOSS_BLOCK.defaultBlockState());
    level.setBlockAndUpdate(moss.above(), Blocks.STONE.defaultBlockState());
    use(player, moss);
    level.removeBlock(moss.above(), false);
    player.getAbilities().mayBuild = false;
    use(player, moss);
    player.getAbilities().mayBuild = true;
    check(h, fossil.getCount() == 1 && level.getEntitiesOfClass(Rootsnout.class, area).isEmpty(),
        "Wrong ground, low ceiling and missing permission retain the fossil");

    check(h, fossil.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().isEmpty(),
        "The fossil has no lore tooltip");
    // Stand close and put a wall inside the old 3 by 5 test, outside the actual body.
    player.snapTo(moss.getX() + 2, moss.getY() + 1, moss.getZ() + .5);
    level.setBlockAndUpdate(moss.north(2).above(), Blocks.STONE.defaultBlockState());
    use(player, moss);
    check(h, fossil.isEmpty() && level.getBlockEntity(moss) instanceof RootsnoutBed
        && level.getEntitiesOfClass(Rootsnout.class, area).isEmpty(), "Plant first, never spawn instantly");
    var bed = (RootsnoutBed) level.getBlockEntity(moss);
    for (int i = 0; i < RootsnoutBed.DURATION / 2; i++)
      RootsnoutBed.tick(level, moss, level.getBlockState(moss), bed);
    check(h, level.getBlockState(moss).getValue(RootsnoutBedBlock.STAGE) == 2,
        "Moss recedes in stages");
    var saved = bed.saveWithFullMetadata(level.registryAccess());
    var copy = (RootsnoutBed) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
        moss, bed.getBlockState(), saved, level.registryAccess());
    check(h, copy != null && copy.growth(0) == .5F, "A saved seed keeps its age");
    level.setBlockEntity(copy);
    level.setBlockAndUpdate(moss.above(2), Blocks.STONE.defaultBlockState());
    for (int i = 0; i < RootsnoutBed.DURATION / 2; i++)
      RootsnoutBed.tick(level, moss, level.getBlockState(moss), copy);
    check(h, level.getEntitiesOfClass(Rootsnout.class, area).isEmpty(),
        "Wait for actual headroom at maturity");
    level.removeBlock(moss.above(2), false);
    boolean[] vetoed = {false};
    Consumer<EntityJoinLevelEvent> veto = event -> {
      if (event.getEntity() instanceof Rootsnout mob && area.contains(mob.position())) {
        vetoed[0] = true;
        event.setCanceled(true);
      }
    };
    NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, veto);
    try {
      for (int i = 0; i < 20; i++) RootsnoutBed.tick(level, moss, level.getBlockState(moss), copy);
      check(h, vetoed[0] && level.getBlockEntity(moss) == copy, "A canceled spawn keeps the seed");
    } finally {
      NeoForge.EVENT_BUS.unregister(veto);
    }
    for (int i = 0; i < 20; i++) RootsnoutBed.tick(level, moss, level.getBlockState(moss), copy);
    var revived = level.getEntitiesOfClass(Rootsnout.class, area);
    check(h, revived.size() == 1 && name.equals(revived.getFirst().getCustomName())
        && level.getBlockState(moss).is(Blocks.ROOTED_DIRT), "One named grazer grows from the moss");
    check(h, level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area,
        e -> e.getItem().is(RootsnoutContent.FOSSIL.get())).isEmpty(), "No refund after a birth");
    revived.getFirst().discard();
    level.setBlockAndUpdate(moss, Blocks.MOSS_BLOCK.defaultBlockState());
    var spare = craftFossil(h, scrap.split(1));
    spare.set(DataComponents.CUSTOM_NAME, name);
    player.setItemInHand(MAIN_HAND, spare);
    use(player, moss);
    level.removeBlock(moss, false);
    var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area,
        e -> e.getItem().is(RootsnoutContent.FOSSIL.get()));
    check(h, drops.size() == 1 && name.equals(drops.getFirst().getItem().get(DataComponents.CUSTOM_NAME)),
        "Interrupting growth returns exactly one named fossil");
    h.succeed();
  }

  private static ItemStack craftFossil(GameTestHelper h, ItemStack scrap) {
    var root = new ItemStack(Items.HANGING_ROOTS);
    var bone = new ItemStack(Items.BONE_BLOCK);
    var input = CraftingInput.of(3, 3, List.of(
        ItemStack.EMPTY, root, ItemStack.EMPTY,
        bone, scrap, bone.copy(),
        ItemStack.EMPTY, root.copy(), ItemStack.EMPTY));
    var result = assemble(h, input);
    check(h, result.is(RootsnoutContent.FOSSIL.get()) && result.getCount() == 1,
        "Flank one Ancient Scrap with bone blocks and put hanging roots above and below");
    var moss = new ItemStack(Items.MOSS_BLOCK);
    var alternative = CraftingInput.of(3, 3, List.of(
        ItemStack.EMPTY, moss, ItemStack.EMPTY,
        bone, scrap, bone.copy(),
        ItemStack.EMPTY, moss.copy(), ItemStack.EMPTY));
    check(h, assemble(h, alternative).is(RootsnoutContent.FOSSIL.get()),
        "No hanging roots needed to craft the fossil");
    var rotated = CraftingInput.of(3, 3, List.of(
        ItemStack.EMPTY, bone, ItemStack.EMPTY,
        root, scrap, root.copy(),
        ItemStack.EMPTY, bone.copy(), ItemStack.EMPTY));
    check(h, !assemble(h, rotated).is(RootsnoutContent.FOSSIL.get()),
        "The fossil recipe must keep its shape");
    return result;
  }

  private static ItemStack assemble(GameTestHelper h, CraftingInput input) {
    var level = h.getLevel();
    return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
        .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
  }

  private static void use(ServerPlayer player, BlockPos moss) {
    var hit = new BlockHitResult(Vec3.atBottomCenterOf(moss.above()), Direction.UP, moss, false);
    var stack = player.getMainHandItem();
    stack.getItem().useOn(new UseOnContext(player.level(), player, MAIN_HAND, stack, hit));
  }

  private static void check(GameTestHelper h, boolean condition, String message) {
    if (!condition) throw h.assertionException(message);
  }
}
