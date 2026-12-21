package com.example.examplemod;

import static com.example.examplemod.WorkshopArrayTests.tapCocoon;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Both arrays stay built. Two operators contest one deposit, one repair and one output. */
final class WorkshopBankTests {
  private WorkshopBankTests() {}

  static void run(GameTestHelper h, BlockPos tree, BlockPos bed) {
    var level = h.getLevel();
    var willow = WorkshopPattern.build(level, tree, Direction.NORTH, WorkshopKind.ARRAY, 2);
    var spindle = WorkshopPattern.build(level, bed, Direction.NORTH, WorkshopKind.ARRAY, WorkshopPattern.SPINDLE);
    var bank = WorkshopArrayTests.bank(level, tree.above(6));
    var first = operator(h, bank.getBlockPos(), 27);
    var second = operator(h, bank.getBlockPos(), 11);
    var rod = first.getMainHandItem();
    var drill = new ItemStack(ArchaeologyTableMenu.tool(1));
    drill.set(DataComponents.CUSTOM_NAME, Component.literal("Riverbed"));
    drill.setDamageValue(23);
    first.setItemInHand(MAIN_HAND, drill.copy());
    approach(first, bed);
    use(h, first, bed, Vec3.atBottomCenterOf(bed).add(0, .9, 0));
    check(h, first.getMainHandItem().isEmpty() && ItemStack.matches(drill, spindle.process().target),
        "Load the named drill through the actual bed");
    first.setItemInHand(MAIN_HAND, rod);
    tapCocoon(h, spindle, first);
    check(h, bank.storedExperience() == 0 && spindle.process().ticks == 0
        && ItemStack.matches(drill, spindle.process().target) && AnvilExperience.available(first) == 27,
        "An empty linked bank cannot start a repair or charge the operator");

    // Award the farther orb first. A second click in the same tick must leave it for normal pickup.
    var center = Vec3.atBottomCenterOf(tree).add(0, 1.2, 0);
    ExperienceOrb.award(level, center.add(1.5, 0, 0), 3);
    ExperienceOrb.award(level, center, 7);
    var lantern = tree.north().west().above(2);
    for (var player : new ServerPlayer[] {first, second}) {
      approach(player, tree);
      use(h, player, lantern, Vec3.atBottomCenterOf(lantern).add(0, 1 / 16.0, 0));
      approach(player, bed);
    }
    var left = level.getEntitiesOfClass(ExperienceOrb.class, new AABB(tree).inflate(3));
    check(h, willow.process().ticks == 24 && bank.storedExperience() == 7
        && left.size() == 1 && left.getFirst().getValue() == 3,
        "Only the nearest seven-point orb should enter the bank");
    left.getFirst().discard();

    // Three bank XP can cover the last seven wear, so a second charge would be observable.
    var repaired = drill.copy();
    repaired.setDamageValue(7);
    tapCocoon(h, spindle, first);
    tapCocoon(h, spindle, second);
    check(h, bank.storedExperience() == 3 && ItemStack.matches(repaired, spindle.process().target)
        && spindle.process().ticks == SpindlePose.DURATION, "Two operators must start only one paid repair");

    int elapsed = SpindlePose.DURATION / 3;
    tick(level, spindle, elapsed);
    var frame = bed.east(2);
    level.removeBlock(frame, false);
    tick(level, spindle, 3);
    int remaining = SpindlePose.DURATION - elapsed;
    check(h, !spindle.formed() && spindle.process().ticks == remaining, "Pause when the frame breaks");
    bank = (AncientAnvilBlockEntity) reload(h, bank);
    spindle = (WorkshopBlockEntity) reload(h, spindle);
    tick(level, spindle, 1);
    check(h, !spindle.formed() && spindle.process().ticks == remaining
        && ItemStack.matches(repaired, spindle.process().target) && bank.storedExperience() == 3
        && RunicLink.read(rod).canDebit(first, 2), "Restore the paid tool, pause and live bank identity");
    level.setBlockAndUpdate(frame, RuneglassContent.get("clear").defaultBlockState());
    tick(level, spindle, 1);
    tapCocoon(h, spindle, second);
    tick(level, spindle, remaining - 2);
    var area = new AABB(bed).inflate(2);
    check(h, spindle.process().ticks == 1 && !spindle.process().cocoon && bank.storedExperience() == 3
        && level.getEntitiesOfClass(SpindleCocoon.class, area).isEmpty()
        && level.getEntitiesOfClass(ItemEntity.class, area).isEmpty(),
        "Retry after reassembly must not charge, restart or release the tool");
    tick(level, spindle, 1);

    var shells = level.getEntitiesOfClass(SpindleCocoon.class, area);
    check(h, shells.size() == 1 && spindle.process().cocoon, "Seal the repaired drill once");
    first.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    second.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    first.snapTo(bed.getX() + .1, bed.getY() + 1, bed.getZ() - 1.5);
    second.snapTo(bed.getX() + .9, bed.getY() + 1, bed.getZ() - 1.5);
    // Veto the actual repaired drop once. The other player must be able to retry this same seal.
    var shell = shells.getFirst();
    var sealed = spindle.getUpdatePacket().getTag();
    int[] attempts = {0};
    Consumer<EntityJoinLevelEvent> veto = e -> {
      if (e.getLevel() == level && e.getEntity() instanceof ItemEntity item
          && area.contains(item.position()) && ItemStack.matches(repaired, item.getItem())) {
        attempts[0]++;
        e.setCanceled(true);
      }
    };
    NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, veto);
    try {
      first.attack(shell);
    } finally {
      NeoForge.EVENT_BUS.unregister(veto);
    }
    check(h, attempts[0] == 1 && spindle.shell() == shell && shell.isAlive()
        && level.getEntitiesOfClass(SpindleCocoon.class, area).size() == 1
        && spindle.process().cocoon && ItemStack.matches(repaired, spindle.process().target)
        && sealed.equals(spindle.getUpdatePacket().getTag()) && level.getEntitiesOfClass(ItemEntity.class, area).isEmpty()
        && bank.storedExperience() == 3 && AnvilExperience.available(first) == 27 && AnvilExperience.available(second) == 11,
        "A canceled release must restore the marked tool, sealed update and original hitbox without charging again");
    second.attack(shells.getFirst());
    check(h, shells.getFirst().isRemoved(), "The other operator can open the seal");
    first.attack(shells.getFirst());
    var drops = level.getEntitiesOfClass(ItemEntity.class, area);
    check(h, drops.size() == 1 && ItemStack.matches(repaired, drops.getFirst().getItem())
        && spindle.process().target.isEmpty() && !spindle.process().cocoon && shells.getFirst().isRemoved(),
        "Two hits on the same seal must release exactly the named, partially repaired drill");
    var drop = drops.getFirst();
    first.snapTo(drop.getX(), drop.getY(), drop.getZ());
    drop.setNoPickUpDelay();
    drop.playerTouch(first);
    spindle = (WorkshopBlockEntity) reload(h, spindle);
    check(h, spindle.refresh(level) && spindle.process().target.isEmpty() && drop.isRemoved()
        && level.getEntitiesOfClass(SpindleCocoon.class, area).isEmpty()
        && level.getEntitiesOfClass(ItemEntity.class, area).isEmpty()
        && ItemStack.matches(repaired, first.getMainHandItem())
        && first.getInventory().countItem(drill.getItem()) == 1
        && second.getInventory().countItem(drill.getItem()) == 0,
        "After pickup and reload, the only repaired drill is in the first operator's inventory");
    check(h, bank.storedExperience() == 3 && AnvilExperience.available(first) == 27
        && AnvilExperience.available(second) == 11, "Keep three bank XP and both players' original XP");
    bank.extractExperience(3, false); // Dismantling the anvil would otherwise release new orbs.
  }

  private static ServerPlayer operator(GameTestHelper h, BlockPos core, int xp) {
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.giveExperiencePoints(xp);
    approach(player, core);
    var rod = new ItemStack(RunicContent.ROD.get());
    player.setItemInHand(MAIN_HAND, rod);
    var hit = new BlockHitResult(Vec3.atCenterOf(core), Direction.NORTH, core, false);
    player.gameMode.useItemOn(player, player.level(), rod, MAIN_HAND, hit);
    check(h, RunicLink.read(rod).bound(), "Select the expanded bank with a fresh rod");
    return player;
  }

  private static void approach(ServerPlayer player, BlockPos at) {
    player.snapTo(at.getX() + .5, at.getY() + 1, at.getZ() - 2.5);
  }

  private static void use(GameTestHelper h, ServerPlayer player, BlockPos at, Vec3 point) {
    var hit = player.level().clip(new ClipContext(player.getEyePosition(), point,
        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    check(h, hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(at),
        "Reach " + at + " from the front, got " + hit);
    player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), MAIN_HAND, hit);
  }

  private static BlockEntity reload(GameTestHelper h, BlockEntity old) {
    var level = h.getLevel();
    var registry = level.registryAccess();
    var copy = BlockEntity.loadStatic(old.getBlockPos(), old.getBlockState(), old.saveWithFullMetadata(registry), registry);
    check(h, copy != null && copy.getType() == old.getType(), "Restore " + old.getBlockPos());
    level.setBlockEntity(copy);
    return copy;
  }

  private static void tick(ServerLevel level, WorkshopBlockEntity be, int count) {
    for (int i = 0; i < count; i++) WorkshopBlockEntity.tick(level, be.getBlockPos(), be.getBlockState(), be);
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }
}
