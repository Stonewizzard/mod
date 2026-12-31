package com.example.examplemod;

import static com.example.examplemod.WorkshopPort.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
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
    BellProcessTests.run(h);
    selectionPrompts(h);
    var p = survival(h);
    var foundry = new WorkshopProcess(WorkshopKind.FOUNDRY);
    var sounds = new ArrayList<SoundEvent>();
    Consumer<PlayLevelSoundEvent> listener = event -> {
      if (event.getLevel() == h.getLevel() && event.getSound() != null) sounds.add(event.getSound().value());
    };
    NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.class, listener);
    try {
      load(foundry, p, HOT, new ItemStack(Items.LAVA_BUCKET));
      check(h, p.getMainHandItem().is(Items.BUCKET) && foundry.lavaBuckets == 1, "Lava returns its bucket");
      tap(foundry, p, HOT, false);
      check(h, p.getMainHandItem().is(Items.LAVA_BUCKET) && foundry.lavaBuckets == 0, "Recover lava with a bucket");
      tap(foundry, p, HOT, false);
      load(foundry, p, COLD, new ItemStack(Items.WATER_BUCKET));
      check(h, p.getMainHandItem().is(Items.BUCKET) && foundry.water, "Water returns its bucket");
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    check(h, sounds.equals(List.of(SoundEvents.BUCKET_EMPTY_LAVA, SoundEvents.BUCKET_FILL_LAVA,
        SoundEvents.BUCKET_EMPTY_LAVA, SoundEvents.BUCKET_EMPTY)), "One placement or pickup sound per bucket");
    for (int i = 2; i <= 10; i++) {
      load(foundry, p, HOT, new ItemStack(Items.LAVA_BUCKET));
      check(h, foundry.lavaBuckets == i && p.getMainHandItem().is(Items.BUCKET), "Fill to " + i);
    }
    load(foundry, p, HOT, new ItemStack(Items.LAVA_BUCKET));
    check(h, foundry.lavaBuckets == 10 && p.getMainHandItem().is(Items.LAVA_BUCKET), "Reject eleventh bucket");
    for (int i = 9; i >= 5; i--) {
      load(foundry, p, HOT, new ItemStack(Items.BUCKET));
      check(h, foundry.lavaBuckets == i && p.getMainHandItem().is(Items.LAVA_BUCKET), "Drain to " + i);
    }
    load(foundry, p, TARGET, new ItemStack(AncientAnvilContent.INGOT.get()));
    load(foundry, p, TARGET, new ItemStack(Items.COPPER_INGOT, 3));
    check(h, p.getMainHandItem().getCount() == 2, "One metal each");
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    tap(foundry, p, TARGET, true);
    check(h, foundry.phase == 0, "A cast is required");
    load(foundry, p, COLD, new ItemStack(FoundryCasts.BLOCK.get()));
    check(h, foundry.cast.isEmpty() && !p.getMainHandItem().isEmpty(), "Wrong cast stays in hand");
    load(foundry, p, COLD, new ItemStack(FoundryCasts.CONNECTOR.get()));
    check(h, foundry.phase == 0 && p.getMainHandItem().isEmpty(), "No automatic start");
    tap(foundry, p, TARGET, true);
    advance(h, foundry, 100);
    check(h, foundry.phase == WorkshopProcess.QUENCH && foundry.ticks == 80, "Automatic quench");
    tap(foundry, p, COLD, false);
    check(h, p.getMainHandItem().isEmpty(), "No early output");
    advance(h, foundry, 79);
    check(h, foundry.lavaBuckets == 5, "No lava charged before completion");
    advance(h, foundry, 1);
    check(h, foundry.lavaBuckets == 4, "Charge one bucket at completion");
    tap(foundry, p, COLD, false);
    check(h, p.getMainHandItem().is(ForgedFittings.item(3)) && foundry.lavaBuckets == 4 && !foundry.water
        && foundry.donor.isEmpty() && foundry.target.isEmpty(), "One connector, paid water");
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    tap(foundry, p, COLD, false);
    check(h, p.getMainHandItem().is(FoundryCasts.CONNECTOR.get()), "Return reusable cast");
    load(foundry, p, COLD, new ItemStack(Items.WATER_BUCKET));
    load(foundry, p, COLD, new ItemStack(FoundryCasts.INGOT.get()));
    load(foundry, p, TARGET, new ItemStack(Items.IRON_INGOT));
    load(foundry, p, TARGET, new ItemStack(Items.ANCIENT_DEBRIS));
    load(foundry, p, TARGET, new ItemStack(Items.GOLD_INGOT));
    tap(foundry, p, TARGET, true);
    check(h, foundry.phase == 0, "Missing second iron");
    load(foundry, p, TARGET, new ItemStack(Items.IRON_INGOT));
    tap(foundry, p, TARGET, true);
    advance(h, foundry, 180);
    check(h, foundry.finished() && foundry.target.is(AncientAnvilContent.INGOT.get())
        && foundry.target.getCount() == 4 && foundry.lavaBuckets == 3 && foundry.third.isEmpty(), "Forge alloy in any order");
    tap(foundry, p, COLD, false);
    load(foundry, p, COLD, new ItemStack(Items.WATER_BUCKET));
    load(foundry, p, TARGET, new ItemStack(ExampleMod.ANCIENT_ARTIFACT.get()));
    tap(foundry, p, TARGET, true);
    advance(h, foundry, 180);
    check(h, foundry.finished() && foundry.target.is(AncientAnvilContent.SCRAP_ITEM.get()), "Recycle artifact");
    tap(foundry, p, COLD, false);
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    tap(foundry, p, COLD, false);
    load(foundry, p, COLD, new ItemStack(Items.WATER_BUCKET));
    load(foundry, p, COLD, new ItemStack(FoundryCasts.BLOCK.get()));
    load(foundry, p, TARGET, new ItemStack(Items.DIAMOND_BLOCK));
    for (int i = 0; i < 12; i++) load(foundry, p, TARGET, new ItemStack(AncientAnvilContent.CRYSTAL.get()));
    tap(foundry, p, TARGET, true);
    advance(h, foundry, 180);
    check(h, foundry.finished() && foundry.target.is(AncientAnvilContent.CRYSTAL_BLOCK_ITEM.get()),
        "Cast crystal block");
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);

    tap(foundry, p, COLD, false);
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    tap(foundry, p, COLD, false);
    load(foundry, p, COLD, new ItemStack(Items.WATER_BUCKET));
    load(foundry, p, HOT, new ItemStack(Items.BLAZE_ROD));
    check(h, p.getMainHandItem().is(Items.BLAZE_ROD) && foundry.lavaAdditive.isEmpty(),
        "Unrequested additives stay in hand");
    // This fixture is deliberately absent from the playable recipe list.
    var trial = new FoundryRecipe(FoundryCasts.INGOT.get(),
        List.of(new FoundryRecipe.Cost(AncientAlloy::artifact, 1)), Items.BLAZE_ROD, Items.SNOWBALL,
        AncientAnvilContent.SCRAP_ITEM.get(), 1);
    foundry.cast = new ItemStack(FoundryCasts.INGOT.get());
    foundry.target = new ItemStack(ExampleMod.ANCIENT_ARTIFACT.get());
    foundry.lavaAdditive = new ItemStack(Items.BLAZE_ROD);
    check(h, trial.matches(foundry, false) && !trial.matches(foundry, true), "Missing water additive");
    foundry.waterAdditive = new ItemStack(Items.SNOWBALL);
    check(h, trial.matches(foundry, true) && FoundryRecipe.ready(foundry) == null,
        "Only the fixture accepts both additives");
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);

    var still = new WorkshopProcess(WorkshopKind.STILL);
    load(still, p, DONOR, StrengthViseTests.donor());
    tap(still, p, DONOR, false);
    tap(still, survival(h), DONOR, true);
    check(h, still.phase == 0, "One player cannot approve another player's sacrifice");
    tap(still, p, DONOR, true);
    boolean tilted = false;
    for (int tick = 0; tick <= still.duration; tick++) {
      float angle = IronPressModel.pose(still.phase, (float)tick / still.duration, 0).sight();
      check(h, angle >= -25 && angle <= -20, "Moonfall must stay within the telescope mount");
      if (tick == 0 || tick == still.duration) check(h, angle == -20, "Telescope must return to rest");
      tilted |= angle < -20;
    }
    check(h, tilted, "The telescope pivots during distillation");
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
    missedMoonfallBatch(h);
    for (int units = 1; units <= 3; units++) {
      for (int stored = 0; stored + units <= WorkshopProcess.CAPACITY; stored++) {
        moonfall(h, stored, stored + units);
        moonfall(h, stored + units, stored);
      }
    }

    var transfer = new WorkshopProcess(WorkshopKind.TRANSFER);
    load(transfer, p, TARGET, StrengthViseTests.target());
    load(transfer, p, DONOR, StrengthViseTests.donor());
    execute(h, transfer, p);
    var stronger = ArtifactModifiers.read(transfer.target).getFirst();
    check(h, transfer.donor.isEmpty() && stronger.tierRank() == 3 && stronger.scaling() == ModifierScaling.A,
        "Forge raises strength without rewriting scaling");
    tap(transfer, p, PULL, false);
    tap(transfer, p, PULL, true);
    check(h, transfer.ticks == 50 && ArtifactModifiers.read(transfer.target).size() == 1,
        "Forge annulment still removes one unlocked roll immediately and runs for 50 ticks");
    advance(h, transfer, 50);
    load(transfer, p, DONOR, StrengthViseTests.target());
    var survivor = transfer.target.copy();
    tap(transfer, p, SELECT, false);
    tap(transfer, p, PULL, false);
    tap(transfer, p, PULL, true);
    check(h, transfer.phase == WorkshopProcess.IDLE && ItemStack.matches(transfer.target, survivor)
        && ItemStack.matches(transfer.donor, StrengthViseTests.target()),
        "The Forge cannot fill an annulled slot or spend either piece");
    var engine = new WorkshopProcess(WorkshopKind.GRAFTING);
    tap(transfer, p, DONOR, false);
    tap(engine, p, DONOR, false);
    tap(transfer, p, TARGET, false);
    tap(engine, p, TARGET, false);
    check(h, engine.choice == 8 || engine.choice == 9, "The Engine can fill the same vacancy");
    execute(h, engine, p);
    check(h, engine.donor.isEmpty() && ArtifactModifiers.read(engine.target).size() == 2,
        "Engine extraction fills one vacancy and destroys one donor");
    // The same pair can support both strengthening Fortune and adding Mining Speed.
    var single = StrengthViseTests.piece(ArtifactProfile.Find.PICKAXE_LEFT, 80,
        ArtifactModifiers.read(StrengthViseTests.target()).get(1));
    var source = StrengthViseTests.donor();
    var upgrades = WorkshopTreatments.options(WorkshopKind.TRANSFER, single, source);
    var extractions = WorkshopTreatments.options(WorkshopKind.GRAFTING, single, source);
    check(h, upgrades.size() == 1 && upgrades.getFirst().code() == 0
        && extractions.size() == 1 && extractions.getFirst().code() == 8,
        "Only the Forge offers a shared upgrade and only the Engine offers extraction");
    cinderstamp(h, 0, 10.5F, 13.5F);
    cinderstamp(h, 8, 10.5F, 13.5F);
    cinderstamp(h, 16, 12);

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

  private static void missedMoonfallBatch(GameTestHelper h) {
    var batch = new MoonfallMotion.Batch();
    var p = new WorkshopProcess(WorkshopKind.STILL);
    p.phase = WorkshopProcess.INFUSE;
    p.target = StrengthViseTests.target();
    check(h, batch.signedUnits(p) == -3, "View the A roll");
    p.choice = 1; // The observer missed the idle state between two infusions.
    check(h, batch.signedUnits(p) == -2, "Use the newly selected B roll on return");
    p.choice = 0;
    check(h, batch.signedUnits(p) == -3, "Back to the first roll");
    p.target = StrengthViseTests.donor();
    check(h, batch.signedUnits(p) == -1, "Same dial, new stack");
    p.phase = WorkshopProcess.DISTILL;
    p.donor = StrengthViseTests.donor();
    check(h, batch.signedUnits(p) == 3, "View the first distillation");
    p.donor = ItemStack.EMPTY;
    check(h, batch.signedUnits(p) == 0, "Do not animate a missing donor");
    var fill = MoonfallMotion.sample(WorkshopProcess.DISTILL, 1, 10, 3);
    var drain = MoonfallMotion.sample(WorkshopProcess.INFUSE, 1, 2, 3);
    check(h, fill.units() == 2 && fill.lit() == 12 && drain.units() == 2 && drain.lit() == 0,
        "Visible paths end at the first or last physical socket");
    check(h, IronPressModel.pull(WorkshopProcess.INFUSE, 4F/60) == 1
        && IronPressModel.pull(WorkshopProcess.INFUSE, 17F/60) == 0, "A late view cannot replay the pull");
  }

  private static void moonfall(GameTestHelper h, int from, int to) {
    boolean distill = to > from;
    int phase = distill ? WorkshopProcess.DISTILL : WorkshopProcess.INFUSE;
    int units = Math.abs(to - from), duration = distill ? 80 : 60;
    String batch = "Moonfall " + from + " to " + to + " • ";
    var start = MoonfallMotion.sample(phase, 0, from, units);
    var end = MoonfallMotion.sample(phase, 1, from, units);
    check(h, start.lit() == from && end.lit() == to, batch + "Socket count must match the bank");
    check(h, end.targetY() == 20 && end.targetZ() == 0 && end.impact() == 0,
        batch + "The target settles in the pool before idle");
    if (distill) {
      check(h, start.donorY() == 30 && start.donorSize() == 13 && end.donorSize() == 0,
          batch + "The donor leaves the tray and disappears");
    }
    // Use the individual measure clocks so the test does not duplicate the choreography.
    for (int i = 0; i < units; i++) {
      float tick = -start.age(i);
      int prior = from + (distill ? i : -i);
      var before = MoonfallMotion.sample(phase, (tick - .01F) / duration, from, units);
      var event = MoonfallMotion.sample(phase, tick / duration, from, units);
      check(h, before.age(i) < 0 && before.lit() == prior && event.age(i) == 0
          && event.lit() == prior + (distill ? 1 : -1), batch + "Socket changes on measure " + (i + 1));
      if (!distill) {
        float landing = (tick + MoonfallMotion.FALL_END) / duration;
        var hit = MoonfallMotion.sample(phase, landing, from, units);
        check(h, landing < 1 && hit.impact() == 1 && hit.reach() == 1,
            batch + "Pool receives measure " + (i + 1));
        check(h, hit.finishing() == (i == units-1), batch + "Glint starts on the last impact");
      }
    }
  }

  static ServerPlayer survival(GameTestHelper h) {
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.getInventory().clearContent();
    return player;
  }

  private static void cinderstamp(GameTestHelper h, int choice, float... strikeZ) {
    int hits = 0;
    boolean touching = false;
    for (float tick = 0; tick <= 50; tick += .25F) {
      var pose = CinderstampMotion.sample(tick / 50, choice);
      String at = "Cinderstamp choice " + choice + " at tick " + tick + " • ";
      if (tick == 0 || tick == 50)
        check(h, pose.targetZ() == 0 && pose.targetY() == 20 && pose.targetTilt() == 30
            && pose.dieY() == 31, at + "Match the idle pose");
      if (choice != 16) {
        if (tick <= 3)
          check(h, pose.donorTilt() == 30 && pose.donorY() == 32 && pose.donorSize() == 9,
              at + "Start in the loaded cup");
        if (tick >= 14) check(h, pose.donorSize() == 0, at + "Finish feeding before the drop");
        if (pose.donorSize() >= .2F) {
          double angle = Math.toRadians(pose.donorTilt());
          double halfY = pose.donorSize() * (.5*Math.cos(angle) + Math.sin(angle)/32);
          check(h, pose.donorY() - halfY <= 29 && pose.donorY() + halfY > 29,
              at + "Keep the donor in contact with the melt");
          if (tick >= 9 && tick <= 10.5F)
            check(h, pose.donorY() + halfY > 31, at + "Show the upper edge above the lip as flow starts");
        }
      }
      // A flat generated item is one texel thick across a sixteen-texel face.
      float half = pose.targetSize() / 32;
      check(h, pose.targetSize() == 10 && pose.dieY() >= pose.targetY() + half,
          at + "The die must clear the target");
      boolean contact = pose.dieY() == 16 + 2 * half;
      if (contact) {
        if (!touching) hits++;
        check(h, hits <= strikeZ.length && pose.targetZ() == strikeZ[hits - 1]
            && pose.targetTilt() == 90 && pose.targetY() == 16 + half,
            at + "Hold the target flat on the bed under the die");
        check(h, tick >= (choice == 16 ? 21 : hits == 1 ? 29 : 38) && pose.donorSize() == 0,
            at + "No early strike");
      }
      touching = contact;
    }
    check(h, hits == strikeZ.length, "Cinderstamp choice " + choice + " needs " + strikeZ.length + " strikes");
  }

  private static void selectionPrompts(GameTestHelper h) {
    var owner = survival(h);
    var engine = new WorkshopProcess(WorkshopKind.GRAFTING);
    load(engine, owner, TARGET, GraftingTests.target());
    load(engine, owner, DONOR, StrengthViseTests.donor());
    check(h, tap(engine, owner, PULL, false).startsWith("1/2  Destroy donor • Add Mining speed")
        && engine.choice == 8, "First Engine choice keeps its cost and saved code");
    var second = tap(engine, owner, SELECT, false);
    var review = tap(engine, owner, PULL, false);
    check(h, engine.choice == 9 && second.startsWith("2/2  Destroy donor • Add Fortune T2 [S]")
        && second.endsWith("Left cycles, right reviews")
        && review.startsWith("2/2  Destroy donor • Add Fortune T2 [S]")
        && review.endsWith("Sneak + use to confirm"), "Review the selected extraction");
    check(h, tap(engine, owner, PULL, true).equals("Fortune T2 [S]"),
        "Keep the short modifier label while the Engine moves");

    var single = new WorkshopProcess(WorkshopKind.GRAFTING);
    load(single, owner, TARGET, GraftingTests.utility(ArtifactProfile.Find.TOOL_CONNECTOR, false));
    load(single, owner, DONOR, GraftingTests.utility(ArtifactProfile.Find.TOOL_HANDLE, true));
    var only = tap(single, owner, SELECT, false);
    check(h, single.choice == 9 && only.startsWith("Destroy donor • Add Mending affinity")
        && only.endsWith("Right key reviews") && !only.contains("cycles"), "No phantom first choice for a single eligible roll");

    var archive = new WorkshopProcess(WorkshopKind.UNVEILER);
    var piece = CreativeAncientParts.variants().getFirst();
    owner.setItemInHand(MAIN_HAND, piece.copy());
    var hint = archive.use(owner, MAIN_HAND, TARGET, true);
    int[] codes = {0, 1, 2, 9, 10};
    String[] labels = {"1/3  Reveal ", "2/3  Reveal ", "3/3  Reveal ",
        "1/2  Permanently lock ", "2/2  Permanently lock "};
    for (int i = 0; i < codes.length; i++) {
      var preview = archive.use(owner, MAIN_HAND, PULL, true);
      check(h, archive.choice == codes[i] && hint.startsWith(labels[i]) && hint.contains("stamp")
          && preview.startsWith(labels[i]) && preview.endsWith("Sneak + use to confirm"),
          "Count eligible Archive reveals and locks separately at code " + codes[i]);
      hint = archive.use(owner, MAIN_HAND, SELECT, true);
    }
    tap(archive, owner, PULL, true);
    check(h, archive.choice == 0 && archive.phase == WorkshopProcess.IDLE
        && ItemStack.matches(piece, archive.target), "Cycling past the last lock invalidates its preview");
    check(h, tap(archive, owner, PULL, false).startsWith("Reveal "),
        "The old lever layout keeps its original wording");
  }

  private static void load(WorkshopProcess process, ServerPlayer player, WorkshopPort port, ItemStack item) {
    player.setItemInHand(MAIN_HAND, item);
    tap(process, player, port, false);
  }

  static String tap(WorkshopProcess process, ServerPlayer player, WorkshopPort port, boolean shift) {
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

  static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }
}
