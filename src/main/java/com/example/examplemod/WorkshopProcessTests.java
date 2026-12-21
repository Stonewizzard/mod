package com.example.examplemod;

import static com.example.examplemod.WorkshopPort.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Exercise each process with a real Survival hand, including previews from competing players. */
public final class WorkshopProcessTests {
  private WorkshopProcessTests() {}

  public static void run(GameTestHelper h) {
    var p = survival(h);
    var foundry = new WorkshopProcess(WorkshopKind.FOUNDRY);
    load(foundry, p, HOT, new ItemStack(Items.LAVA_BUCKET));
    load(foundry, p, COLD, new ItemStack(Items.WATER_BUCKET));
    load(foundry, p, TARGET, new ItemStack(AncientAnvilContent.INGOT.get()));
    load(foundry, p, TARGET, new ItemStack(Items.COPPER_INGOT, 3));
    check(h, p.getMainHandItem().getCount() == 2 && foundry.phase == 0, "One metal each, valves shut");
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    tap(foundry, p, LEFT, false);
    tap(foundry, p, LEFT, false);
    advance(h, foundry, 10);
    check(h, foundry.ticks == 80, "Two links double the hot flow");
    tap(foundry, p, LEFT, true);
    tap(foundry, p, LEFT, true);
    advance(h, foundry, 10);
    check(h, foundry.ticks == 80 && foundry.heat == 0, "Closing a valve pauses the pour");
    tap(foundry, p, LEFT, false);
    advance(h, foundry, 81);
    check(h, foundry.phase == WorkshopProcess.QUENCH && foundry.ticks == 80, "Cold valve is independent");
    tap(foundry, p, TARGET, false);
    check(h, p.getMainHandItem().isEmpty(), "No early output");
    tap(foundry, p, RIGHT, false);
    advance(h, foundry, 80);
    tap(foundry, p, TARGET, false);
    check(h, p.getMainHandItem().is(ForgedFittings.item(3)) && foundry.hot.is(Items.LAVA_BUCKET)
        && foundry.cold.is(Items.BUCKET) && foundry.donor.isEmpty() && foundry.target.isEmpty(),
        "One quenched connector, retained heat, paid water");
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    tap(foundry, p, TARGET, false);
    check(h, p.getMainHandItem().isEmpty(), "Output cannot be collected twice");

    var still = new WorkshopProcess(WorkshopKind.STILL);
    load(still, p, DONOR, StrengthViseTests.donor());
    tap(still, p, DONOR, false);
    tap(still, survival(h), DONOR, true);
    check(h, still.phase == 0, "One player cannot approve another player's sacrifice");
    tap(still, p, DONOR, true);
    advance(h, still, 79);
    check(h, still.fluid == 0 && !still.donor.isEmpty(), "Donor remains intact during distillation");
    advance(h, still, 1);
    check(h, still.fluid == 3 && still.donor.isEmpty(), "One S-grade donor yields three measures");
    load(still, p, TARGET, StrengthViseTests.target());
    var before = ArtifactModifiers.read(still.target);
    var origin = ComponentWork.recovered(still.target);
    tap(still, p, PULL, false);
    tap(still, p, SELECT, false);
    tap(still, p, PULL, true);
    check(h, still.phase == 0, "A changed modifier cancels confirmation");
    tap(still, p, SELECT, false);
    execute(h, still, p);
    var after = ArtifactModifiers.read(still.target);
    check(h, still.fluid == 0 && after.getFirst().equals(before.getFirst().withScaling(ModifierScaling.S))
        && before.get(1).equals(after.get(1)) && ComponentWork.recovered(still.target).equals(origin),
        "Pressure raises one grade and preserves strength, provenance and the other roll");
    tap(still, p, TARGET, false);
    load(still, p, TARGET, StrengthViseTests.donor());
    still.fluid = 1;
    execute(h, still, p);
    check(h, still.fluid == 0 && ArtifactModifiers.read(still.target).getFirst().scaling() == ModifierScaling.C,
        "D to C costs one measure, priced before the change");
    still.fluid = 11;
    load(still, p, DONOR, StrengthViseTests.donor());
    tap(still, p, DONOR, false);
    tap(still, p, DONOR, true);
    check(h, still.phase == 0 && still.fluid == 11 && !still.donor.isEmpty(), "No wasted overflow donor");
    tap(still, p, DONOR, false);
    check(h, ItemStack.matches(p.getMainHandItem(), StrengthViseTests.donor()), "Retrieve a declined donor");

    var transfer = new WorkshopProcess(WorkshopKind.TRANSFER);
    load(transfer, p, TARGET, StrengthViseTests.target());
    load(transfer, p, DONOR, StrengthViseTests.donor());
    execute(h, transfer, p);
    var stronger = ArtifactModifiers.read(transfer.target).getFirst();
    check(h, transfer.donor.isEmpty() && stronger.tierRank() == 3 && stronger.scaling() == ModifierScaling.A,
        "Forge raises strength without rewriting scaling");
    execute(h, transfer, p);
    check(h, ArtifactModifiers.read(transfer.target).size() == 1, "Annulment removes one unlocked choice");
    load(transfer, p, DONOR, StrengthViseTests.target());
    check(h, transfer.choice >= 8, "A compatible vacancy allows extraction");
    execute(h, transfer, p);
    check(h, transfer.donor.isEmpty() && ArtifactModifiers.read(transfer.target).size() == 2,
        "Extraction fills one vacancy and destroys one donor");

    var bath = new WorkshopProcess(WorkshopKind.BATH);
    load(bath, p, TARGET, StrengthViseTests.target());
    execute(h, bath, p);
    check(h, ArtifactQuality.score(bath.target) == 90, "Restoration bath applies one quality step");
    var table = new WorkshopProcess(WorkshopKind.UNVEILER);
    load(table, p, TARGET, ComponentWorkTests.ancient(ArtifactProfile.Find.PICKAXE_LEFT, 4));
    execute(h, table, p);
    check(h, ComponentWork.offers(table.target).isEmpty(), "Unveiling consumes the ancient choice");
    execute(h, table, p);
    check(h, !ComponentWork.locked(table.target).isEmpty()
        && !WorkshopTreatments.valid(table.target, true), "A permanent lock protects the whole donor");
    var altar = new WorkshopProcess(WorkshopKind.INFLUENCE);
    load(altar, p, TARGET, StrengthViseTests.target());
    tap(altar, p, SELECT, false);
    execute(h, altar, p);
    check(h, ComponentInfluences.current(altar.target) == ModifierInfluence.END, "The chosen End influence applies");
    realms(h, p, survival(h));
    var sculk = new WorkshopProcess(WorkshopKind.SCULK);
    load(sculk, p, TARGET, StrengthViseTests.target());
    tap(sculk, p, PULL, false);
    tap(sculk, p, PULL, true);
    check(h, sculk.phase == 0 && !ComponentWork.corrupted(sculk.target), "Unpaid corruption is refused");
    p.giveExperiencePoints(105);
    execute(h, sculk, p);
    check(h, ComponentWork.corrupted(sculk.target) && AnvilExperience.available(p) == 5
        && !WorkshopTreatments.valid(sculk.target, false), "Corruption costs exactly 100 XP and ends work");

    var temple = new WorkshopProcess(WorkshopKind.SCULK);
    var offering = StrengthViseTests.target();
    p.setItemInHand(MAIN_HAND, offering.copy());
    temple.offer(p, MAIN_HAND, TARGET);
    check(h, temple.target.isEmpty() && ItemStack.matches(offering, p.getMainHandItem())
        && AnvilExperience.available(p) == 5, "Insufficient XP must leave the item in hand");
    p.giveExperiencePoints(200);
    var invalid = new ItemStack(Items.IRON_INGOT, 2);
    p.setItemInHand(MAIN_HAND, invalid.copy());
    temple.offer(p, MAIN_HAND, TARGET);
    check(h, temple.target.isEmpty() && ItemStack.matches(invalid, p.getMainHandItem())
        && AnvilExperience.available(p) == 205, "An invalid offering costs nothing");
    // A player upgrades from a build that still required a separate confirmation.
    temple.target = offering.copy();
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    temple.offer(p, MAIN_HAND, TARGET);
    check(h, temple.target.isEmpty() && ItemStack.matches(offering, p.getMainHandItem())
        && AnvilExperience.available(p) == 205, "Allow collection of legacy unconfirmed offerings");
    temple.offer(p, MAIN_HAND, PULL);
    check(h, temple.target.isEmpty() && AnvilExperience.available(p) == 205, "Sensor only explains the cost");
    temple.offer(p, MAIN_HAND, TARGET);
    check(h, p.getMainHandItem().isEmpty() && ComponentWork.corrupted(temple.target)
        && temple.ticks == 50 && AnvilExperience.available(p) == 105, "Placement immediately commits one corruption");
    temple.offer(p, MAIN_HAND, TARGET);
    check(h, p.getMainHandItem().isEmpty() && temple.ticks == 50, "Cannot retract an active offering");
    advance(h, temple, 50);
    temple.offer(p, MAIN_HAND, TARGET);
    temple.offer(p, MAIN_HAND, TARGET);
    check(h, ComponentWork.corrupted(p.getMainHandItem()) && temple.target.isEmpty()
        && AnvilExperience.available(p) == 105, "Collect exactly once and reject repeat corruption");
  }

  private static ServerPlayer survival(GameTestHelper h) {
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.getInventory().clearContent();
    return player;
  }

  private static void load(WorkshopProcess process, ServerPlayer player, WorkshopPort port, ItemStack item) {
    player.setItemInHand(MAIN_HAND, item);
    tap(process, player, port, false);
  }

  private static String tap(WorkshopProcess process, ServerPlayer player, WorkshopPort port, boolean shift) {
    player.setShiftKeyDown(shift);
    var message = process.use(player, MAIN_HAND, port);
    player.setShiftKeyDown(false);
    return message;
  }

  private static void realms(GameTestHelper h, ServerPlayer owner, ServerPlayer other) {
    var level = h.getLevel();
    var pos = h.absolutePos(new BlockPos(3, 2, 3));
    var altar = WorkshopPattern.build(level, pos, Direction.NORTH, WorkshopKind.INFLUENCE, 0);
    owner.snapTo(pos.getX() + .1, pos.getY(), pos.getZ() - 2.5);
    other.snapTo(pos.getX() + .9, pos.getY(), pos.getZ() - 2.5);
    for (var port : new WorkshopPort[] {LEFT, RIGHT}) {
      var opposite = port == LEFT ? RIGHT : LEFT;
      var realm = port == LEFT ? ModifierInfluence.NETHER : ModifierInfluence.END;
      int choice = port == LEFT ? 0 : 1;
      var piece = StrengthViseTests.target();
      piece.set(DataComponents.CUSTOM_NAME, Component.literal("Survey " + realm.label));
      load(altar.process(), owner, TARGET, piece.copy());
      button(h, altar, owner, port, false);
      altar = reload(h, altar);
      button(h, altar, owner, port, true);
      check(h, altar.process().phase == WorkshopProcess.IDLE && altar.process().choice == choice
          && ItemStack.matches(piece, altar.process().target), "Reload keeps the offering but disarms " + realm);

      button(h, altar, owner, opposite, false);
      button(h, altar, owner, port, false);
      button(h, altar, owner, opposite, true);
      button(h, altar, other, port, true);
      check(h, altar.process().phase == WorkshopProcess.IDLE && altar.process().choice == choice
          && ItemStack.matches(piece, altar.process().target), "Only the latest button and player may confirm " + realm);
      button(h, altar, owner, port, true);
      var result = altar.process().target.copy();
      check(h, altar.process().phase == WorkshopProcess.TREAT && altar.process().ticks == 50
          && ComponentInfluences.current(result) == realm
          && ComponentWork.recovered(result).equals(ComponentWork.recovered(piece))
          && piece.get(DataComponents.CUSTOM_NAME).equals(result.get(DataComponents.CUSTOM_NAME)),
          "Confirm " + realm + " on the original named offering before the first tick");

      advance(h, altar.process(), 20);
      altar = reload(h, altar);
      button(h, altar, other, opposite, true);
      advance(h, altar.process(), 29);
      tap(altar.process(), other, TARGET, false);
      check(h, altar.process().phase == WorkshopProcess.TREAT && altar.process().ticks == 1
          && altar.process().duration == 50 && altar.process().choice == choice
          && ItemStack.matches(result, altar.process().target) && other.getMainHandItem().isEmpty(),
          "Keep the confirmed " + realm + " rolls and selection until the last tick");
      advance(h, altar.process(), 1);
      button(h, altar, owner, opposite, false);
      button(h, altar, owner, opposite, true);
      tap(altar.process(), owner, TARGET, false);
      tap(altar.process(), other, TARGET, false);
      check(h, altar.process().target.isEmpty() && ItemStack.matches(result, owner.getMainHandItem())
          && other.getMainHandItem().isEmpty(), "Collect the exact " + realm + " result once without rerolling");
      owner.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    }
  }

  private static void button(GameTestHelper h, WorkshopBlockEntity altar, ServerPlayer player,
      WorkshopPort port, boolean confirm) {
    var aim = Vec3.atBottomCenterOf(altar.getBlockPos()).add((port == LEFT ? 15 : -15) / 16.0, 9 / 16.0, -6.5 / 16);
    var hit = player.level().clip(new ClipContext(player.getEyePosition(), aim,
        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    check(h, hit.getType() == HitResult.Type.BLOCK && WorkshopTests.aimedControl(altar, hit) == port,
        "Reach the lower " + port + " button from the front");
    player.setShiftKeyDown(confirm);
    player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), MAIN_HAND, hit);
    player.setShiftKeyDown(false);
  }

  static WorkshopBlockEntity reload(GameTestHelper h, WorkshopBlockEntity be) {
    var level = h.getLevel();
    var registry = level.registryAccess();
    var loaded = BlockEntity.loadStatic(be.getBlockPos(), be.getBlockState(), be.saveWithFullMetadata(registry), registry);
    if (!(loaded instanceof WorkshopBlockEntity restored)) throw h.assertionException("Reload " + be.kind());
    level.setBlockEntity(restored);
    check(h, restored.refresh(level), "Re-form " + be.kind() + " after reload");
    return restored;
  }

  private static void execute(GameTestHelper h, WorkshopProcess process, ServerPlayer player) {
    tap(process, player, PULL, false);
    var result = tap(process, player, PULL, true);
    check(h, process.phase != 0, "Confirmed chain pull must start work • " + result);
    advance(h, process, process.duration);
    check(h, process.phase == 0, "Chain returns to idle");
  }

  private static void advance(GameTestHelper h, WorkshopProcess process, int ticks) {
    var pos = h.absolutePos(new BlockPos(2, 2, 2));
    for (int i = 0; i < ticks; i++) process.tick(h.getLevel(), pos);
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }
}
