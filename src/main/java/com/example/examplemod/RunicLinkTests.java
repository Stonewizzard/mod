package com.example.examplemod;

import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

public final class RunicLinkTests {
  private RunicLinkTests() {}

  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:runic_link_environment"));
    event.registerTest(Identifier.parse("examplemod:runic_link"), new Test(new TestData<>(
        env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
        200, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private static final class Test extends GameTestInstance {
    Test(TestData<Holder<TestEnvironmentDefinition<?>>> data) { super(data); }
    @Override public MapCodec<? extends GameTestInstance> codec() { return MapCodec.unit(this); }
    @Override protected MutableComponent typeDescription() {
      return Component.literal("Linking rod identity, replacement, bank rollback and XP budgets");
    }

    @Override
    public void run(GameTestHelper h) {
      var level = h.getLevel();
      var core = h.absolutePos(new BlockPos(3, 2, 3));
      var bank = form(h, core);
      var player = h.makeMockServerPlayerInLevel();
      player.setGameMode(GameType.SURVIVAL);
      player.snapTo(core.getX() + .5, core.getY(), core.getZ() - 2.5);
      var rod = new ItemStack(RunicContent.ROD.get());
      player.setItemInHand(MAIN_HAND, rod);
      var click = new BlockHitResult(Vec3.atCenterOf(core), Direction.NORTH, core, false);
      player.gameMode.useItemOn(player, level, rod, MAIN_HAND, click);
      var link = RunicLink.read(rod);
      check(h, link.bound() && link.pos().equals(core) && link.equals(RunicLink.select(player, core))
          && bank.inputCount() == 0 && ItemStack.matches(rod, player.getMainHandItem()),
          "Normal anvil use selects the same bank without placing the rod in a forging slot");
      binding(h, player, rod, link);
      budget(h, player, bank, link);
      ports(h, player, bank, link);
      protection(h, player, bank, link);
      replacement(h, player, bank, link);
      h.succeed();
    }
  }

  private static AncientAnvilBlockEntity form(GameTestHelper h, BlockPos core) {
    var level = h.getLevel();
    level.setBlockAndUpdate(core, AncientAnvilContent.ANVIL.get().defaultBlockState());
    AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
    var bank = (AncientAnvilBlockEntity) level.getBlockEntity(core);
    check(h, bank.getBlockState().getValue(AncientAnvilBlock.EXPANDED), "Test anvil must form");
    return bank;
  }

  private static void binding(GameTestHelper h, ServerPlayer player, ItemStack rod, RunicLink link) {
    var ops = player.level().registryAccess().createSerializationContext(NbtOps.INSTANCE);
    var saved = ItemStack.CODEC.encodeStart(ops, rod).getOrThrow();
    var restored = ItemStack.CODEC.parse(ops, saved).getOrThrow();
    check(h, RunicLink.read(restored).equals(link), "Rod destination survives a native save");
    var encoded = RunicLink.CODEC.encodeStart(ops, RunicLink.UNBOUND).getOrThrow();
    check(h, !RunicLink.CODEC.parse(ops, encoded).getOrThrow().bound(),
        "A device can store a deliberately unbound face");

    var at = link.pos().north(3);
    var face = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
    var marks = new RunicLink[] {RunicLink.UNBOUND};
    RunicLink.Device device = (actor, selected, hit) -> {
      marks[0] = selected;
      return true;
    };
    check(h, LinkingRodItem.bind(player, rod, face, device) && marks[0].equals(link),
        "A device adopts the chosen identity");
    LinkingRodItem.select(player, rod, at.east(50));
    check(h, RunicLink.read(rod).equals(link), "A rejected selection keeps the old bank");
    player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
    player.setShiftKeyDown(true);
    rod.getItem().use(player.level(), player, MAIN_HAND);
    player.setShiftKeyDown(false);
    check(h, !RunicLink.read(rod).bound() && marks[0].equals(link)
        && LinkingRodItem.bind(player, rod, face, device) && !marks[0].bound(),
        "Clearing the rod alone does not disconnect a device. Touching it afterwards does");
    link.write(rod);
  }

  private static void budget(
      GameTestHelper h, ServerPlayer player, AncientAnvilBlockEntity bank, RunicLink link) {
    bank.insertExperience(243, false);
    boolean[] called = {false};
    check(h, !link.credit(player, 8, tx -> called[0] = true) && !called[0]
        && bank.storedExperience() == 243 && bank.transferBudget(true, 40, true) == 40,
        "A partial credit cannot consume an ingredient or bandwidth");
    bank.extractExperience(1, false);
    check(h, link.credit(player, 8, tx -> true) && bank.storedExperience() == 250
        && !link.canCredit(player, 1), "An exact fill is permitted");
    bank.restoreTransfer(new int[] {0, 0, 0});
    for (int i = 0; i < 5; i++)
      check(h, link.credit(player, 8, tx -> true), "Five eight-point imports fit one tick");
    check(h, !link.credit(player, 8, tx -> true) && bank.storedExperience() == 40,
        "The sixth import cannot pass the throughput limit");
    check(h, !link.debit(player, 0, tx -> true) && !link.credit(player, -1, tx -> true)
        && !link.debit(player, Integer.MAX_VALUE, tx -> true)
        && !link.debit(player, 12, tx -> false) && bank.storedExperience() == 40
        && bank.transferBudget(false, 40, true) == 40,
        "Rejections do not reserve export budget or mutate XP");
    check(h, link.debit(player, 40, tx -> true) && bank.storedExperience() == 0,
        "Export has independent throughput");
    bank.restoreTransfer(new int[] {1, 0, 0});
    var other = h.makeMockServerPlayerInLevel();
    other.setGameMode(GameType.SURVIVAL);
    other.snapTo(player.getX(), player.getY(), player.getZ());
    check(h, link.canDebit(player, 1) && link.canDebit(other, 1)
        && link.debit(player, 1, tx -> true) && !link.debit(other, 1, tx -> true)
        && bank.storedExperience() == 0, "Two users cannot spend the same last point");

    player.giveExperiencePoints(53);
    int carried = AnvilExperience.available(player);
    var broken = new CompoundTag();
    broken.putString(RunicLink.KEY, "invalid");
    var damaged = RunicLink.read(broken);
    check(h, damaged.bound() && !damaged.debitPortable(player, 2)
        && !link.debitPortable(player, 2) && AnvilExperience.available(player) == carried,
        "Neither a damaged link nor an empty bank may fall back to carried XP");
    check(h, RunicLink.UNBOUND.debitPortable(player, 2)
        && AnvilExperience.available(player) == carried - 2, "Unbound portables use actual points");
  }

  private static void ports(
      GameTestHelper h, ServerPlayer player, AncientAnvilBlockEntity bank, RunicLink link) {
    var world = h.getLevel();
    var slots = AncientAnvilStructure.foundation(link.pos(), Direction.NORTH);
    for (var p : slots) world.setBlockAndUpdate(p, AncientAnvilContent.RUNESTONE.get().defaultBlockState());
    AncientAnvilBlockEntity.refresh(world, link.pos(), bank.getBlockState());
    var out = new ForgeRuneAutomation.ExperiencePort(
        ForgeRuneAuditTests.put(bank, slots.get(0), ForgeRune.EXTRACTION));
    var in = new ForgeRuneAutomation.ExperiencePort(
        ForgeRuneAuditTests.put(bank, slots.get(1), ForgeRune.INPUT));
    var xp = FluidResource.of(ForgeRuneAutomation.XP.get());
    bank.restoreTransfer(new int[] {100, 0, 0});
    check(h, !link.debit(player, 8, tx -> {
      check(h, in.insert(0, xp, 5, tx) == 5 && out.extract(0, xp, 7, tx) == 7,
          "Both fluid ports must participate in the transaction");
      return false;
    }) && bank.storedExperience() == 100 && bank.transferBudget(true, 40, true) == 40
        && bank.transferBudget(false, 40, true) == 40, "Aborting restores both budgets and XP");
    check(h, !link.debit(player, 8, tx -> out.extract(0, xp, 33, tx) == 33)
        && bank.storedExperience() == 100 && bank.transferBudget(false, 40, true) == 40,
        "A competing port cannot starve the final payment and retain its withdrawal");
    check(h, link.debit(player, 8, tx -> out.extract(0, xp, 32, tx) == 32)
        && bank.storedExperience() == 60 && !link.canDebit(player, 1),
        "Mixed withdrawals share the same forty-point limit");
    bank.restoreTransfer(new int[] {bank.experienceCapacity() + 3, 0, 0});
    int overfull = bank.storedExperience();
    check(h, !link.credit(player, 1, tx -> true) && bank.storedExperience() == overfull
        && link.debit(player, 1, tx -> true) && bank.storedExperience() == overfull - 1,
        "Downgrading pauses deposits without erasing stored XP or preventing withdrawals");
  }

  private static void protection(
      GameTestHelper h, ServerPlayer player, AncientAnvilBlockEntity bank, RunicLink link) {
    bank.restoreTransfer(new int[] {18, 0, 0});
    var foreign = new RunicLink("minecraft:the_nether", link.pos(), link.identity());
    check(h, !foreign.debit(player, 1, tx -> true), "Cross-dimension withdrawals are forbidden");
    var distant = link.pos().east(150000);
    var unloaded = new RunicLink(link.dimension(), distant, link.identity());
    check(h, !player.level().hasChunkAt(distant) && !unloaded.canDebit(player, 1)
        && !player.level().hasChunkAt(distant), "Resolving an unavailable bank must not load terrain");
    check(h, !link.canBind(player, link.pos().east(65))
        && !RunicLink.select(player, distant).bound(), "Linking requires a nearby bank and device");

    player.getAbilities().mayBuild = false;
    check(h, !link.canDebit(player, 1) && !link.credit(player, 1, tx -> true)
        && !RunicLink.select(player, link.pos()).bound(), "Permission is rechecked after selection");
    player.getAbilities().mayBuild = true;
    check(h, bank.storedExperience() == 18 && link.debitPortable(player, 3)
        && bank.storedExperience() == 15, "A permitted portable uses its bank");
  }

  private static void replacement(
      GameTestHelper h, ServerPlayer player, AncientAnvilBlockEntity bank, RunicLink link) {
    var world = h.getLevel();
    var registries = world.registryAccess();
    var loaded = (AncientAnvilBlockEntity) BlockEntity.loadStatic(link.pos(), bank.getBlockState(),
        bank.saveWithFullMetadata(registries), registries);
    check(h, loaded != null && loaded.runicIdentity().equals(link.identity())
        && loaded.storedExperience() == bank.storedExperience(),
        "Saving an existing anvil preserves bank identity and balance");
    bank.extractExperience(Integer.MAX_VALUE, false);
    world.destroyBlock(link.pos(), false);
    var replacement = form(h, link.pos());
    replacement.insertExperience(8, false);
    int carried = AnvilExperience.available(player);
    check(h, !link.debitPortable(player, 1) && !link.credit(player, 1, tx -> true)
        && AnvilExperience.available(player) == carried && replacement.storedExperience() == 8,
        "A new core at the old position cannot inherit links or redirect payment");
    var fresh = RunicLink.select(player, link.pos());
    check(h, fresh.bound() && !fresh.equals(link) && fresh.debit(player, 8, tx -> true)
        && !link.canCredit(player, 8), "Only a deliberate rebind reaches the replacement bank");
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }
}
