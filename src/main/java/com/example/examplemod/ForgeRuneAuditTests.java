package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Adversarial rune audits complement the paid end-to-end recipe suite. */
public final class ForgeRuneAuditTests {
  public static void register(net.neoforged.neoforge.event.RegisterGameTestsEvent e) {
    for (String group : List.of("transfers", "buffers", "scale", "rituals", "chest")) {
      var env =
          e.registerEnvironment(
              Identifier.parse("examplemod:rune_audit_" + group + "_environment"));
      e.registerTest(
          Identifier.parse("examplemod:rune_audit_" + group),
          new Test(
              new TestData<>(
                  env,
                  Level.OVERWORLD,
                  Identifier.parse("examplemod:empty_drop_test"),
                  300,
                  0,
                  true,
                  Rotation.NONE,
                  false,
                  1,
                  1,
                  false,
                  0),
              group));
    }
  }

  static final class Test extends GameTestInstance {
    final String group;

    Test(TestData<Holder<TestEnvironmentDefinition<?>>> d, String group) {
      super(d);
      this.group = group;
    }

    public MapCodec<? extends GameTestInstance> codec() {
      return MapCodec.unit(this);
    }

    protected MutableComponent typeDescription() {
      return Component.literal("Rune audit: " + group);
    }

    public void run(GameTestHelper h) {
      var l = h.getLevel();
      var pos = h.absolutePos(new BlockPos(20, 80, 20));
      AnvilTierSixTests.prepare(l, pos, Direction.NORTH, AnvilTierSix.stainedGlass("blue"), true);
      var be = (AncientAnvilBlockEntity) l.getBlockEntity(pos);
      var slots = ForgeRunes.sockets(pos, Direction.NORTH, 6).stream().toList();
      if (group.equals("chest")) {
        chest(h, be);
        return;
      }
      switch (group) {
        case "transfers" -> transfers(h, be, slots);
        case "buffers" -> buffers(h, be, slots);
        case "rituals" -> rituals(h, be, slots);
        default -> scale(h, be, slots);
      }
      System.out.println("RUNE_AUDIT_CHECK: PASS: " + group);
      h.succeed();
    }
  }

  static ForgeRuneBlockEntity put(AncientAnvilBlockEntity be, BlockPos p, ForgeRune kind) {
    be.getLevel().setBlock(p, ForgeRunes.BLOCKS.get(kind).get().defaultBlockState(), 3);
    ForgeRunes.members(be);
    return (ForgeRuneBlockEntity) be.getLevel().getBlockEntity(p);
  }

  static void clear(AncientAnvilBlockEntity be, List<BlockPos> slots) {
    for (var p : slots)
      if (be.getLevel().getBlockState(p).getBlock() instanceof ForgeRuneBlock)
        be.getLevel().setBlock(p, AncientAnvilContent.RUNESTONE.get().defaultBlockState(), 3);
    for (var s : AnvilSlot.values()) be.takeInput(s);
    while (!be.output().isEmpty()) be.takeOutput();
  }

  static void check(GameTestHelper h, boolean value, String why) {
    ForgeRuneTests.check(h, value, why);
  }

  static AnvilRecipes.Recipe recipe(ForgeRune kind) {
    return AnvilRecipes.all().stream()
        .filter(r -> r.resultItem() == ForgeRunes.ITEMS.get(kind).get())
        .findFirst()
        .orElseThrow();
  }

  static void fill(ForgeRuneBlockEntity rune, AnvilRecipes.Recipe recipe, int crafts) {
    rune.recipeId = recipe.id().toString();
    for (var i : recipe.inputs().values())
      checkInsert(
          rune,
          new ItemStack(
              net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(i.item()), crafts));
  }

  static void checkInsert(ForgeRuneBlockEntity rune, ItemStack stack) {
    if (!rune.insert(stack).isEmpty())
      throw new IllegalStateException("Audit buffer unexpectedly full");
  }

  static void transfers(GameTestHelper h, AncientAnvilBlockEntity be, List<BlockPos> slots) {
    var out = put(be, slots.get(0), ForgeRune.EXTRACTION);
    var in = put(be, slots.get(1), ForgeRune.INPUT);
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.giveExperiencePoints(3);
    be.extractExperience(Integer.MAX_VALUE, false);
    be.restoreTransfer(new int[] {0, 0, 0});
    check(
        h,
        ForgeRuneBlockEntity.transferPlayer(be, player, ForgeRune.EXTRACTION) == 3,
        "Standing extraction takes only available XP");
    check(
        h,
        be.transferBudget(true, 1000, true) == 37,
        "Partial player transfer reserves actual XP only");
    check(
        h,
        ForgeRuneBlockEntity.transferPlayer(be, player, ForgeRune.EXTRACTION) == 0
            && be.transferBudget(true, 1000, true) == 37,
        "Empty player cannot starve other ports");
    player.giveExperiencePoints(1000);
    player.setShiftKeyDown(true);
    be.restoreTransfer(new int[] {0, 0, 0});
    check(
        h,
        ForgeRuneBlockEntity.transferPlayer(be, player, ForgeRune.EXTRACTION) == 40,
        "Crouching transfers four times standing speed");
    put(be, slots.get(2), ForgeRune.CONDUIT);
    be.restoreTransfer(new int[] {0, 0, 0});
    check(
        h,
        ForgeRuneBlockEntity.transferPlayer(be, player, ForgeRune.EXTRACTION) == 80,
        "Conduit scales crouching throughput");
    player.setShiftKeyDown(false);
    be.restoreTransfer(new int[] {3, 0, 0});
    int carried = AnvilExperience.available(player);
    check(
        h,
        ForgeRuneBlockEntity.transferPlayer(be, player, ForgeRune.INPUT) == 3
            && AnvilExperience.available(player) == carried + 3
            && be.transferBudget(false, 1000, true) == 77,
        "Input returns exact XP and reserves actual export");
    player.setGameMode(GameType.CREATIVE);
    be.restoreTransfer(new int[] {100, 0, 0});
    check(
        h,
        ForgeRuneBlockEntity.transferPlayer(be, player, ForgeRune.INPUT) == 0
            && be.storedExperience() == 100,
        "Creative standing never generates XP");
    // GameTest mock players hard-code isSpectator=false. Verify that guard in native client QA.
    var xp = FluidResource.of(ForgeRuneAutomation.XP.get());
    var water = FluidResource.of(Fluids.WATER);
    var importPort = new ForgeRuneAutomation.ExperiencePort(in);
    var exportPort = new ForgeRuneAutomation.ExperiencePort(out);
    be.restoreTransfer(new int[] {100, 0, 0});
    try (var tx = Transaction.openRoot()) {
      check(
          h,
          importPort.insert(0, water, 20, tx) == 0 && exportPort.extract(0, water, 20, tx) == 0,
          "Ports reject non-XP fluids");
      check(
          h,
          importPort.extract(0, xp, 20, tx) == 0 && exportPort.insert(0, xp, 20, tx) == 0,
          "Pipe directions cannot be reversed");
      check(
          h,
          exportPort.extract(0, xp, 20, tx) == 20 && importPort.insert(0, xp, 10, tx) == 10,
          "Both ports share one transactional bank");
    }
    check(
        h,
        be.storedExperience() == 100
            && be.transferBudget(false, 1000, true) == 80
            && be.transferBudget(true, 1000, true) == 80,
        "Multi-port rollback restores bank and both budgets: "
            + Arrays.toString(be.transferSnapshot()));
    be.restoreTransfer(new int[] {be.experienceCapacity(), 0, 0});
    try (var tx = Transaction.openRoot()) {
      check(h, importPort.insert(0, xp, 20, tx) == 0, "Full bank rejects pipe deposit");
      tx.commit();
    }
    check(
        h, be.transferBudget(true, 1000, true) == 80, "Full bank does not consume pipe bandwidth");
    var storage = put(be, slots.get(3), ForgeRune.STORAGE);
    be.insertExperience(1000, false);
    int bank = be.storedExperience();
    be.getLevel()
        .setBlock(
            storage.getBlockPos(), AncientAnvilContent.RUNESTONE.get().defaultBlockState(), 3);
    check(
        h,
        be.storedExperience() == bank && be.insertExperience(1, false) == 0,
        "Removing Storage preserves overfull XP but pauses deposits");
    player.setGameMode(GameType.SURVIVAL);
    player.giveExperiencePoints(-AnvilExperience.available(player));
    be.restoreTransfer(new int[] {3, 0, 0});
    check(
        h,
        !be.payExperience(player, 4) && be.storedExperience() == 3,
        "Unaffordable craft spends neither wallet");
    player.giveExperiencePoints(2);
    check(
        h,
        be.payExperience(player, 4)
            && be.storedExperience() == 0
            && AnvilExperience.available(player) == 1,
        "Bank pays before carried XP");
  }

  static void buffers(GameTestHelper h, AncientAnvilBlockEntity be, List<BlockPos> slots) {
    var a = put(be, slots.get(0), ForgeRune.BATCHING);
    var b = put(be, slots.get(1), ForgeRune.BATCHING);
    var ra = recipe(ForgeRune.STORAGE);
    var rb = recipe(ForgeRune.EXTRACTION);
    fill(a, ra, 2);
    fill(b, rb, 2);
    check(
        h,
        !a.canPlaceItem(0, new ItemStack(Items.DIRT)),
        "Batching refuses unrelated items on pipe insertion");
    var seen = new HashSet<net.minecraft.resources.Identifier>();
    for (int i = 0; i < 4; i++) {
      ForgeRuneCrafting.tick(be);
      var matched = AnvilRecipes.match(be);
      check(
          h,
          matched != null && (matched.id().equals(ra.id()) || matched.id().equals(rb.id())),
          "Ready templates stage exact matching ingredients");
      seen.add(matched.id());
      be.finish(matched);
      while (!be.output().isEmpty()) be.takeOutput();
    }
    check(
        h,
        seen.size() == 2 && a.isEmpty() && b.isEmpty(),
        "Different batch templates alternate fairly without consuming each other's ingredients");
    fill(a, ra, 1);
    a.category = "runes";
    var loaded =
        (ForgeRuneBlockEntity)
            BlockEntity.loadStatic(
                a.getBlockPos(),
                a.getBlockState(),
                a.saveWithFullMetadata(be.getLevel().registryAccess()),
                be.getLevel().registryAccess());
    check(
        h,
        loaded.recipeId.equals(a.recipeId)
            && loaded.category.equals(a.category)
            && loaded.getItem(0).getCount() == a.getItem(0).getCount()
            && loaded.owner == null,
        "Buffer/template persist; ownership is revalidated after load");
    a.clearContent();
    var collection = put(be, slots.get(2), ForgeRune.COLLECTION);
    for (int i = 0; i < 27; i++) collection.setItem(i, new ItemStack(Items.DIAMOND, 64));
    be.queueOutput(new ItemStack(Items.DIAMOND, 7));
    ForgeRuneCrafting.tick(be);
    check(h, be.output().getCount() == 7, "Full Collection buffer retains all output");
    collection.removeItem(0, 2);
    ForgeRuneCrafting.tick(be);
    check(
        h,
        collection.getItem(0).getCount() == 64 && be.output().getCount() == 5,
        "Partial Collection transfer neither loses nor duplicates output");
    var saved = be.saveWithFullMetadata(be.getLevel().registryAccess());
    var copy =
        (AncientAnvilBlockEntity)
            BlockEntity.loadStatic(
                be.getBlockPos(), be.getBlockState(), saved, be.getLevel().registryAccess());
    check(h, copy.output().getCount() == 5, "Pending output survives save/load");
    clear(be, slots);
    put(be, slots.get(0), ForgeRune.RESTORATION);
    var expansion = put(be, slots.get(1), ForgeRune.EXPANSION);
    var damaged = new ItemStack(Items.ELYTRA);
    damaged.setDamageValue(2);
    damaged.enchant(
        h.getLevel()
            .registryAccess()
            .lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
            .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING),
        3);
    damaged.set(
        net.minecraft.core.component.DataComponents.CUSTOM_NAME,
        Component.literal("Restore all components"));
    var repaired = damaged.copy();
    repaired.setDamageValue(0);
    be.placeInput(AnvilSlot.CENTER, damaged);
    be.extractExperience(Integer.MAX_VALUE, false);
    ForgeRuneCrafting.tick(be);
    check(h, be.input(AnvilSlot.CENTER).getDamageValue() == 2, "Restoration pauses at zero XP");
    be.insertExperience(3, false);
    expansion.setItem(0, new ItemStack(Items.DIAMOND));
    ForgeRuneCrafting.tick(be);
    check(
        h,
        be.input(AnvilSlot.CENTER).getDamageValue() == 2 && be.storedExperience() == 3,
        "Restoration cannot eat a staged expansion craft");
    expansion.removeItem(0, 1);
    for (int i = 0; i < 4; i++) ForgeRuneCrafting.tick(be);
    check(
        h,
        be.input(AnvilSlot.CENTER).getDamageValue() == 0 && be.storedExperience() == 1,
        "Restoration stops at full repair without overspending");
    check(
        h,
        ItemStack.isSameItemSameComponents(repaired, be.input(AnvilSlot.CENTER)),
        "Restoration preserves every non-damage component including enchantments");
  }

  static void chest(GameTestHelper h, AncientAnvilBlockEntity be) {
    var l = h.getLevel();
    var batch = put(be, be.getBlockPos().north(5).below(), ForgeRune.BATCHING);
    var recipe =
        AnvilRecipes.all().stream()
            .filter(r -> r.resultItem() == AncientAnvilContent.RUNESTONE_ITEM.get())
            .findFirst()
            .orElseThrow();
    batch.recipeId = recipe.id().toString();
    l.setBlock(batch.getBlockPos().above(), Blocks.CHEST.defaultBlockState(), 3);
    var source = (ChestBlockEntity) l.getBlockEntity(batch.getBlockPos().above());
    source.setItem(0, new ItemStack(Items.DEEPSLATE, 4));
    source.setItem(1, new ItemStack(Items.GOLD_INGOT));
    source.setItem(2, new ItemStack(Items.DIRT, 64));
    var collectionPos =
        AnvilBasins.frame(be.getBlockPos(), Direction.NORTH).stream()
            .filter(p -> p.getX() > be.getBlockPos().getX() + 4)
            .findFirst()
            .orElseThrow();
    var collection = put(be, collectionPos, ForgeRune.COLLECTION);
    AncientAnvilBlockEntity.refresh(l, be.getBlockPos(), be.getBlockState());
    check(
        h,
        be.getBlockState().getValue(AncientAnvilBlock.TIER) == 6
            && batch.core() == be
            && collection.core() == be,
        "Chest audit runes occupy real non-fluid structural slots");
    l.setBlock(collection.getBlockPos().above(), Blocks.CHEST.defaultBlockState(), 3);
    var dest = (ChestBlockEntity) l.getBlockEntity(collection.getBlockPos().above());
    be.queueOutput(new ItemStack(Items.DIAMOND, 3));
    // Real ticking requires an entity-ticking chunk, not merely a chunk loaded by setBlock.
    var forced = new java.util.ArrayList<net.minecraft.world.level.ChunkPos>();
    var chunk = new net.minecraft.world.level.ChunkPos(be.getBlockPos());
    for (int x = chunk.x - 1; x <= chunk.x + 1; x++)
      for (int z = chunk.z - 1; z <= chunk.z + 1; z++)
        if (!l.getForcedChunks().contains(net.minecraft.world.level.ChunkPos.asLong(x, z))) {
          l.setChunkForced(x, z, true);
          forced.add(new net.minecraft.world.level.ChunkPos(x, z));
        }
    h.runAfterDelay(
        100,
        () -> {
          check(
              h,
              be.inputCount() == 5
                  && be.work() == 0
                  && batch.isEmpty()
                  && source.getItem(0).isEmpty()
                  && source.getItem(1).isEmpty()
                  && source.getItem(2).getCount() == 64,
              "Actual ticking Batching pulls only template ingredients and stages one unhammered"
                  + " craft");
          check(
              h,
              dest.getItem(0).is(Items.DIAMOND)
                  && dest.getItem(0).getCount() == 3
                  && be.output().isEmpty(),
              "Actual ticking Collection delivers exact output to chest above");
          batch.recipeId = "examplemod:missing_recipe";
          source.setItem(0, new ItemStack(Items.DEEPSLATE, 4));
          h.runAfterDelay(
              25,
              () -> {
                check(
                    h,
                    batch.isEmpty() && source.getItem(0).getCount() == 4,
                    "Missing/reloaded-away templates pause safely");
                System.out.println(
                    "RUNE_AUDIT_CHECK: PASS: actual chest ticks, filtering, conservation, no"
                        + " auto-hammer and invalid-template pause");
                h.succeed();
              });
        });
  }

  static void rituals(GameTestHelper h, AncientAnvilBlockEntity be, List<BlockPos> slots) {
    var l = h.getLevel();
    var core = be.getBlockPos();
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(core.getX() + 7, core.getY() + 2, core.getZ() + 7);
    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ForgeRunes.SEAL.get(), 2));
    var hit =
        new net.minecraft.world.phys.BlockHitResult(
            net.minecraft.world.phys.Vec3.atCenterOf(core), Direction.UP, core, false);
    var context =
        new net.minecraft.world.item.context.UseOnContext(
            l, player, InteractionHand.MAIN_HAND, player.getMainHandItem(), hit);
    player.getMainHandItem().useOn(context);
    check(
        h,
        player.getMainHandItem().getCount() == 2
            && l.getEntitiesOfClass(
                    Forgemaster.class, new net.minecraft.world.phys.AABB(core).inflate(64))
                .isEmpty(),
        "No Invocation rune means no boss or seal charge");
    put(be, slots.get(0), ForgeRune.INVOCATION);
    var obstacle = core.north(7).above();
    l.setBlock(obstacle, Blocks.STONE.defaultBlockState(), 3);
    player.getMainHandItem().useOn(context);
    check(
        h,
        player.getMainHandItem().getCount() == 2
            && l.getEntitiesOfClass(
                    Forgemaster.class, new net.minecraft.world.phys.AABB(core).inflate(64))
                .isEmpty(),
        "Blocked encounter space preserves the seal");
    l.setBlock(obstacle, Blocks.AIR.defaultBlockState(), 3);
    player.getMainHandItem().useOn(context);
    var bosses =
        l.getEntitiesOfClass(
            Forgemaster.class, new net.minecraft.world.phys.AABB(core).inflate(64));
    check(
        h,
        bosses.size() == 1 && player.getMainHandItem().getCount() == 1,
        "Unblocked Invocation summons one guardian");
    var boss = bosses.getFirst();
    boolean drops = l.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_DROPS);
    try {
      l.getGameRules()
          .set(net.minecraft.world.level.gamerules.GameRules.MOB_DROPS, true, l.getServer());
      boss.setHealth(0);
      boss.die(l.damageSources().generic());
    } finally {
      l.getGameRules()
          .set(net.minecraft.world.level.gamerules.GameRules.MOB_DROPS, drops, l.getServer());
    }
    int cores =
        l
            .getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(core).inflate(64))
            .stream()
            .filter(e -> e.getItem().is(ForgeRunes.CORE.get()))
            .mapToInt(e -> e.getItem().getCount())
            .sum();
    for (var method : boss.getClass().getMethods())
      if (method.getName().toLowerCase(java.util.Locale.ROOT).contains("loottable")
          && method.getParameterCount() == 0)
        try {
          System.out.println("RUNE_AUDIT_BOSS_LOOT: " + method + " = " + method.invoke(boss));
        } catch (Exception ignored) {
        }
    for (var method : boss.getType().getClass().getMethods())
      if (method.getName().toLowerCase(java.util.Locale.ROOT).contains("loottable")
          && method.getParameterCount() == 0)
        try {
          System.out.println(
              "RUNE_AUDIT_BOSS_TYPE_LOOT: " + method + " = " + method.invoke(boss.getType()));
        } catch (Exception ignored) {
        }
    check(
        h,
        cores == 4,
        "Forgemaster death actually drops the four cores used by Sky recipes; actual="
            + l
                .getEntitiesOfClass(
                    net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(core).inflate(64))
                .stream()
                .map(e -> e.getItem().toString())
                .toList());
    boss.discard();
    clear(be, slots);
    // Exercise normal server interaction routing, with a non-empty offhand while crouching.
    var grand = put(be, core.below(), ForgeRune.GRAND_PATTERN);
    ForgeRunes.members(be);
    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
    player.setShiftKeyDown(true);
    var runeHit =
        new net.minecraft.world.phys.BlockHitResult(
            net.minecraft.world.phys.Vec3.atCenterOf(core.below()),
            Direction.DOWN,
            core.below(),
            false);
    player.gameMode.useItemOn(
        player, l, player.getMainHandItem(), InteractionHand.MAIN_HAND, runeHit);
    check(
        h,
        player.getMainHandItem().is(ForgeRunes.PATTERN.get()) && l.getBlockState(core).isAir(),
        "Grand Pattern can be packed with empty main hand and occupied offhand");
  }

  static void scale(GameTestHelper h, AncientAnvilBlockEntity be, List<BlockPos> slots) {
    var l = be.getLevel();
    for (var kind : ForgeRune.values()) {
      put(be, slots.get(0), kind);
      for (int tier = 0; tier <= 6; tier++) {
        l.setBlock(be.getBlockPos(), be.getBlockState().setValue(AncientAnvilBlock.TIER, tier), 2);
        check(
            h,
            ForgeRunes.counts(be).getOrDefault(kind, 0) == (tier >= kind.tier ? 1 : 0),
            "Exact tier gate for " + kind + " at " + tier);
      }
    }
    clear(be, slots);
    for (var p : slots) put(be, p, ForgeRune.STORAGE);
    for (int i = 0; i < 3; i++)
      check(
          h,
          ForgeRunes.counts(be).getOrDefault(ForgeRune.STORAGE, 0) == 552,
          "Repeated full-build survey has no cap or stale owner");
    check(h, be.experienceCapacity() == 602000, "All 552 Storage runes contribute");
    clear(be, slots);
    for (var direction : Direction.Plane.HORIZONTAL) {
      check(
          h,
          ForgeRunes.sockets(be.getBlockPos(), direction, 6).size() == 552,
          "All orientations expose the same slots");
    }
    for (int n = 0; n <= 552; n++) {
      check(
          h,
          Double.isFinite(ForgeRuneMath.efficiency(n)) && ForgeRuneMath.efficiency(n) > 0,
          "Finite efficiency at " + n);
      if (n > 0)
        check(
            h,
            ForgeRuneMath.efficiency(n) < ForgeRuneMath.efficiency(n - 1),
            "Every Efficiency rune remains useful at " + n);
      int swings = ForgeRuneMath.swings(16, n, 0);
      check(h, swings >= 1, "Swift swing floor");
      if (n > 15)
        check(
            h,
            ForgeRuneMath.hitPrice(10, 16, swings, n, 0, 0)
                > ForgeRuneMath.hitPrice(10, 16, swings, n - 1, 0, 0),
            "Surplus Swift increases price");
      check(
          h,
          ForgeRuneMath.wear(n) >= 0 && ForgeRuneMath.wear(n) <= 1,
          "Tempering cannot create negative wear");
    }
    for (var kind :
        List.of(
            ForgeRune.TRANSMUTATION, ForgeRune.NETHER_TRANSMUTATION, ForgeRune.END_TRANSMUTATION)) {
      var r =
          AnvilRecipes.all().stream()
              .filter(v -> v.requiredRune() == kind)
              .findFirst()
              .orElseThrow();
      check(h, !r.runesMatch(be), "Transmutation recipe requires its own domain rune: " + kind);
      put(be, slots.get(0), kind);
      check(h, r.runesMatch(be), "Matching domain enables recipe: " + kind);
      put(be, slots.get(0), ForgeRune.STORAGE);
      check(h, !r.runesMatch(be), "Other runes do not bypass domain requirement");
    }
    put(be, slots.get(0), ForgeRune.END_TRANSMUTATION);
    put(be, slots.get(1), ForgeRune.NETHER_TRANSMUTATION);
    be.placeInput(AnvilSlot.CENTER, new ItemStack(Items.COBBLESTONE));
    var candidates = AnvilRecipes.all().stream().filter(r -> r.matches(be)).toList();
    check(
        h,
        candidates.size() == 2,
        "Audit reproduces overlapping Nether/End recipes when both runes are installed");
    System.out.println(
        "RUNE_AUDIT_KNOWN_ISSUE: Nether and End conversions share cobblestone; recipe order picks "
            + AnvilRecipes.match(be).id()
            + " when both runes are active. Batch templates do not disambiguate.");
  }
}
