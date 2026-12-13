package com.example.examplemod;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class SculkCollarTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:sculk_collar_environment"));
    event.registerTest(Identifier.parse("examplemod:sculk_collar"),
        new SculkCollarTests(new TestData<>(env, Level.OVERWORLD,
            Identifier.parse("examplemod:empty_drop_test"), 200, 0, true,
            Rotation.NONE, false, 1, 1, false, 0)));
  }

  private SculkCollarTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) { super(data); }
  @Override public MapCodec<? extends GameTestInstance> codec() { return MapCodec.unit(this); }
  @Override protected MutableComponent typeDescription() {
    return Component.literal("Sculk collar consent, transaction, removal and recovery");
  }

  @Override public void run(GameTestHelper h) {
    var world = h.getLevel();
    var reg = world.registryAccess();
    // The tiny GameTest template has a randomized world origin. Keep the workshop
    // centered in one chunk and the chest, including its access checks, in the next.
    var anchor = h.absolutePos(new BlockPos(24, 80, 24));
    var pos = new BlockPos((anchor.getX() & ~15) + 8, anchor.getY(), (anchor.getZ() & ~15) + 8);
    AnvilTierSixTests.prepare(world, pos, Direction.NORTH, AnvilTierSix.stainedGlass("blue"), true);
    var bank = (AncientAnvilBlockEntity) world.getBlockEntity(pos);
    var pad = pos.north(5);
    var rune = ForgeRuneAuditTests.put(bank, pad.below(), ForgeRune.COLLECTION);
    var extra = ForgeRuneAuditTests.put(bank, pos.north(4).below(), ForgeRune.COLLECTION);
    AncientAnvilBlockEntity.refresh(world, pos, bank.getBlockState());
    check(h, rune.core() == bank && extra.core() == bank
        && bank.getBlockState().getValue(AncientAnvilBlock.TIER) == 6, "Two live collection runes");
    var dest = pos.north(14);
    world.setBlockAndUpdate(dest, Blocks.CHEST.defaultBlockState());
    var chest = (ChestBlockEntity) world.getBlockEntity(dest);
    var owner = h.makeMockServerPlayerInLevel();
    var other = h.makeMockServerPlayerInLevel();
    for (var p : new ServerPlayer[]{owner, other}) {
      p.setGameMode(GameType.SURVIVAL);
      p.setItemInHand(MAIN_HAND, new ItemStack(SculkCollarContent.ITEM.get()));
      p.setShiftKeyDown(true);
      click(p, dest);
      check(h, dest.equals(SculkCollarItem.destination(p.getMainHandItem())),
          "Sneak-using the item marks the same actual chest");
    }
    var chestCopy = (ChestBlockEntity) BlockEntity.loadStatic(dest, chest.getBlockState(),
        chest.saveWithFullMetadata(reg), reg);
    check(h, chestCopy != null && chestCopy.getData(SculkCollarContent.CHEST_ID)
        .equals(chest.getData(SculkCollarContent.CHEST_ID)), "Chest identity survives save");
    click(other, pad.below());
    check(h, world.isEmptyBlock(pad) && !bank.collarInstalled(), "Legacy unowned anvils stay ordinary");
    AncientAnvilContent.ANVIL.get().setPlacedBy(world, pos, bank.getBlockState(), owner,
        new ItemStack(AncientAnvilContent.ANVIL_ITEM.get()));
    click(other, pad.below());
    check(h, world.isEmptyBlock(pad) && !bank.collarInstalled(), "Bystander cannot opt in");
    click(owner, pad.below());
    if (!(world.getBlockEntity(pad) instanceof SculkCollarBlockEntity)) {
      var reason = SculkCollarBlockEntity.checkFit(owner, pad, owner.getMainHandItem());
      throw h.assertionException("Owner placement failed at " + pad + ", state "
          + world.getBlockState(pad) + ", check " + reason + ", tier " + bank.getBlockState());
    }
    check(h, owner.getMainHandItem().isEmpty(), "Fitting consumes the held collar");
    check(h, bank.collarInstalled(), "Fitting pauses automatic collection");
    var collar = (SculkCollarBlockEntity) world.getBlockEntity(pad);
    var goods = new ItemStack(Items.DIAMOND, 3);
    goods.set(DataComponents.CUSTOM_NAME, Component.literal("Dusk"));
    var named = goods.copy();
    named.set(DataComponents.CUSTOM_NAME, Component.literal("Ancient".repeat(80)));
    String quote = SculkCollarBlockEntity.offer(named, new BlockPos(-29999999, -2048, 29999999));
    check(h, quote.startsWith("32 XP • Sneak-use • 3×") && quote.endsWith("-29999999,-2048,29999999")
        && quote.length() < 60, "A custom name cannot displace the price or destination");
    check(h, SculkCollarBlockEntity.offer(new ItemStack(Items.IRON_INGOT, 3), new BlockPos(-1, -52, -8))
        .equals("32 XP • Sneak-use • 3× Iron Ingot → -1,-52,-8"), "Keep short names intact");
    bank.queueOutput(goods.copy());
    bank.queueOutput(new ItemStack(Items.EMERALD));
    owner.giveExperiencePoints(120);
    int carried = AnvilExperience.available(owner);
    int cost = SculkCollarBlockEntity.COST;
    bank.insertExperience(cost - 1, false);
    tap(collar, owner, false);
    check(h, collar.starved() && bank.storedExperience() == cost - 1
        && AnvilExperience.available(owner) == carried, "No fallback to carried experience");
    bank.insertExperience(1, false);
    other.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    tap(collar, other, false);
    tap(collar, owner, true);
    check(h, chest.isEmpty() && bank.storedExperience() == cost, "Missing personal inspection");

    // Break the actual structure after quoting, before the cached tier next refreshes.
    owner.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(Items.STICK));
    check(h, tap(collar, owner, false).contains("both hands"), "Offhand use cannot arm a payment");
    owner.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
    var lens = AnvilTierSix.requirements(AnvilStages.all(), AnvilTierSix.GLASS).getFirst()
        .at(pos, Direction.NORTH);
    var glass = world.getBlockState(lens);
    check(h, tap(collar, owner, false).startsWith(cost + " XP"), "Inspect quotes the exact price");
    world.setBlockAndUpdate(lens, Blocks.AIR.defaultBlockState());
    tap(collar, owner, true);
    AncientAnvilBlockEntity.refresh(world, pos, world.getBlockState(pos));
    ForgeRuneCrafting.tick(bank);
    check(h, bank.storedExperience() == cost && chest.isEmpty() && rune.isEmpty() && extra.isEmpty()
        && ItemStack.matches(goods, bank.output()), "Damaged tier must hold output without any fallback");
    world.setBlockAndUpdate(lens, glass);
    AncientAnvilBlockEntity.refresh(world, pos, world.getBlockState(pos));

    // Only part of a stack fits. Both the speculative insertion and the bank must roll back.
    for (int i = 0; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.STONE, 64));
    chest.setItem(0, goods.copyWithCount(63));
    tap(collar, owner, false);
    tap(collar, owner, true);
    check(h, chest.getItem(0).getCount() == 63 && ItemStack.matches(goods, bank.output())
        && bank.storedExperience() == cost, "A partial fit moves nothing");
    chest.clearContent();
    tap(collar, owner, false);
    bank.output().shrink(1);
    tap(collar, owner, true);
    check(h, chest.isEmpty() && bank.storedExperience() == cost, "Changes invalidate a preview");
    bank.output().grow(1);
    tap(collar, owner, false);
    bank.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, reg, bank.saveCustomOnly(reg)));
    collar.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, reg, collar.saveCustomOnly(reg)));
    tap(collar, owner, true);
    check(h, bank.collarInstalled() && dest.equals(collar.destination()) && chest.isEmpty()
        && bank.storedExperience() == cost, "Save restores the hold and link, never the quote");

    check(h, !RunicLink.select(owner, pos).debit(owner, cost, tx -> {
      bank.stageCollarOutput(tx);
      return false;
    }) && ItemStack.matches(bank.output(), goods), "Aborting restores output ahead of the overflow");
    tap(collar, owner, false);
    tap(collar, other, true);
    check(h, chest.isEmpty(), "Only the owner may confirm");
    tap(collar, owner, true);
    check(h, !collar.starved() && collar.heat() == 1 && collar.pulseTicks() == 40 && chest.countItem(Items.DIAMOND) == 3
        && ItemStack.matches(goods, chest.getItem(0)) && bank.storedExperience() == 0
        && bank.output().is(Items.EMERALD), "One exact named output moves for one payment");
    bank.insertExperience(cost, false);
    tap(collar, owner, true);
    ForgeRuneCrafting.tick(bank);
    check(h, bank.output().is(Items.EMERALD) && bank.storedExperience() == cost
        && extra.isEmpty() && rune.isEmpty(), "Repeated confirm and normal runes leave overflow alone");

    chest.clearContent();
    world.removeBlock(dest, false);
    world.setBlockAndUpdate(dest, Blocks.CHEST.defaultBlockState());
    check(h, tap(collar, owner, false).contains("unavailable") && bank.output().is(Items.EMERALD)
        && bank.storedExperience() == cost, "A replacement chest cannot inherit the destination");
    world.destroyBlock(pad, false);
    ForgeRuneCrafting.tick(bank);
    check(h, bank.output().isEmpty() && rune.countItem(Items.EMERALD) + extra.countItem(Items.EMERALD) == 1
        && bank.storedExperience() == cost, "Removing the collar restores ordinary Collection");
    h.succeed();
  }

  private static String tap(SculkCollarBlockEntity collar, ServerPlayer player, boolean confirm) {
    player.setShiftKeyDown(confirm);
    return collar.tap(player);
  }

  private static void click(ServerPlayer player, BlockPos pos) {
    player.snapTo(pos.getX() + 2, pos.getY() + 1, pos.getZ() + .5);
    var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false);
    player.getMainHandItem().useOn(new UseOnContext(player, MAIN_HAND, hit));
  }

  private static void check(GameTestHelper h, boolean success, String message) {
    if (!success) throw h.assertionException(message);
  }
}
