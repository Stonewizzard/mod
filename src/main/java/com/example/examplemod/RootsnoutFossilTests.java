package com.example.examplemod;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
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
    var fossil = new ItemStack(RootsnoutContent.FOSSIL.get());
    fossil.set(DataComponents.CUSTOM_NAME, name);
    player.setItemInHand(MAIN_HAND, fossil);
    level.setBlockAndUpdate(moss, Blocks.STONE.defaultBlockState());
    use(player, moss);
    level.setBlockAndUpdate(moss, Blocks.MOSS_BLOCK.defaultBlockState());
    level.setBlockAndUpdate(moss.above(3), Blocks.STONE.defaultBlockState());
    use(player, moss);
    level.removeBlock(moss.above(3), false);
    player.getAbilities().mayBuild = false;
    use(player, moss);
    player.getAbilities().mayBuild = true;
    check(h, fossil.getCount() == 1 && level.getEntitiesOfClass(Rootsnout.class, area).isEmpty(),
        "Wrong ground, low ceiling and missing permission retain the fossil");

    boolean[] vetoed = {false};
    Consumer<EntityJoinLevelEvent> veto = event -> {
      if (event.getEntity() instanceof Rootsnout mob && area.contains(mob.position())) {
        vetoed[0] = true;
        event.setCanceled(true);
      }
    };
    NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, veto);
    try {
      use(player, moss);
      check(h, vetoed[0] && fossil.getCount() == 1, "Canceled entity spawn cannot spend a fossil");
    } finally {
      NeoForge.EVENT_BUS.unregister(veto);
    }

    use(player, moss);
    var revived = level.getEntitiesOfClass(Rootsnout.class, area);
    check(h, fossil.isEmpty() && revived.size() == 1 && name.equals(revived.getFirst().getCustomName())
        && level.getBlockState(moss).is(Blocks.MOSS_BLOCK), "One named grazer, one fossil, intact moss");
    player.setItemInHand(MAIN_HAND, new ItemStack(RootsnoutContent.FOSSIL.get()));
    use(player, moss);
    check(h, player.getMainHandItem().getCount() == 1
        && level.getEntitiesOfClass(Rootsnout.class, area).size() == 1,
        "A second fossil cannot spawn inside the first grazer");
    h.succeed();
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
