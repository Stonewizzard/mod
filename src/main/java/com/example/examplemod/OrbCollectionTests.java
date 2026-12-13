package com.example.examplemod;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Server-only experiment. No automatic collector or pickup hook is installed. */
public final class OrbCollectionTests extends GameTestInstance {
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:orb_collection_environment"));
    event.registerTest(
        Identifier.parse("examplemod:orb_collection"),
        new OrbCollectionTests(
            new TestData<>(
                env, Level.OVERWORLD, Identifier.parse("examplemod:empty_drop_test"),
                100, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private OrbCollectionTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
    super(data);
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() {
    return MapCodec.unit(this);
  }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Native XP pickup and linked collection share one orb");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    var intake = h.absolutePos(new BlockPos(3, 2, 5));
    var core = intake.north(3);
    level.setBlockAndUpdate(core, AncientAnvilContent.ANVIL.get().defaultBlockState());
    AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
    var bank = (AncientAnvilBlockEntity) level.getBlockEntity(core);
    level.setBlockAndUpdate(intake.below(), Blocks.STONE.defaultBlockState());
    var player = h.makeMockServerPlayerInLevel();
    player.setGameMode(GameType.SURVIVAL);
    player.snapTo(intake.getX() + .5, intake.getY(), intake.getZ() + .5, 0, 0);
    var link = RunicLink.select(player, core);
    var receiver = new Receiver(player, intake, link, true);
    check(h, link.bound() && bank.storedExperience() == 0 && AnvilExperience.available(player) == 0,
        "Start with a live empty bank and no carried XP");

    var first = spawn(player, 3, 1);
    check(h, receiver.eligible(first), "Both consumers must see the same live orb");
    pickup(player);
    check(h, first.isRemoved() && !receiver.collect(first)
            && bank.storedExperience() == 0 && AnvilExperience.available(player) == 3,
        "Vanilla pickup wins even if the receiver saw this orb before the pickup");

    var second = spawn(player, 7, 1);
    check(h, !new Receiver(player, intake, link, false).collect(second)
            && !new Receiver(player, intake, RunicLink.UNBOUND, true).collect(second)
            && second.isAlive() && bank.storedExperience() == 0,
        "Only an opted-in linked receiver can consume an orb");
    check(h, receiver.collect(second) && second.isRemoved() && !receiver.collect(second),
        "Only one collector can claim the orb");
    pickup(player);
    check(h, bank.storedExperience() == 7 && AnvilExperience.available(player) == 3,
        "After collection the normal player scan finds no XP to claim");

    var merged = spawn(player, 3, 2);
    check(h, !receiver.collect(merged) && count(merged) == 2 && bank.storedExperience() == 7,
        "Leave stacked orbs intact for vanilla");
    pickup(player);
    check(h, merged.isAlive() && count(merged) == 1 && AnvilExperience.available(player) == 6,
        "A native pickup consumes exactly one member of the merged pair");
    check(h, receiver.collect(merged) && merged.isRemoved(), "Collect only the remaining member");
    pickup(player);
    check(h, bank.storedExperience() == 10 && AnvilExperience.available(player) == 6,
        "The pair was worth six XP total");

    int almostFull = bank.experienceCapacity() - 1;
    bank.insertExperience(almostFull - bank.storedExperience(), false);
    var last = spawn(player, 3, 1);
    check(h, !receiver.collect(last) && bank.storedExperience() == almostFull
            && last.isAlive() && count(last) == 1 && last.getValue() == 3,
        "One free point cannot accept a three-point orb or destroy the remainder");
    pickup(player);
    check(h, last.isRemoved() && bank.storedExperience() == almostFull
            && AnvilExperience.available(player) == 9,
        "The entire rejected orb remains available to the player");
    h.succeed();
  }

  private static void check(GameTestHelper h, boolean success, String message) {
    if (!success) throw h.assertionException(message);
  }

  private static void pickup(ServerPlayer player) {
    // Each ordering gets a fresh pickup window. Use the native entity scan, since manually
    // invoking playerTouch on an already discarded reference bypasses world membership.
    player.takeXpDelay = 0;
    player.aiStep();
  }

  private static ExperienceOrb spawn(ServerPlayer player, int value, int count) {
    var level = player.level();
    var orb = new ExperienceOrb(level, player.getX(), player.getY() + .2, player.getZ(), value);
    if (count > 1) {
      // Recreate vanilla's merged save state deterministically, without random merge rolls.
      var data = save(orb);
      data.putInt("Count", count);
      orb.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data));
    }
    level.addFreshEntity(orb);
    return orb;
  }

  private static CompoundTag save(ExperienceOrb orb) {
    var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, orb.level().registryAccess());
    orb.saveWithoutId(out);
    return out.buildResult();
  }

  // XP value describes one pickup. Fail closed if the private stack count cannot be verified.
  private static int count(ExperienceOrb orb) {
    return save(orb).getIntOr("Count", 0);
  }

  private record Receiver(ServerPlayer player, BlockPos intake, RunicLink link, boolean enabled) {
    boolean eligible(ExperienceOrb orb) {
      var level = player.level();
      return enabled && link.bound() && orb.level() == level && orb.isAlive()
          && RunicLink.canTouch(player, intake) && level.hasChunkAt(orb.blockPosition())
          && level.getEntitiesOfClass(ExperienceOrb.class, new AABB(intake)).contains(orb)
          && count(orb) == 1 && orb.getValue() > 0;
    }

    boolean collect(ExperienceOrb orb) {
      if (!eligible(orb)) return false;
      int value = orb.getValue();
      if (!link.credit(player, value, tx -> eligible(orb) && orb.getValue() == value)) return false;
      // Server thread, no intervening tick. Discard only after the exact deposit commits.
      orb.discard();
      return true;
    }
  }
}
