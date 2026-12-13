package com.example.examplemod;

import static com.example.examplemod.VaultSmith.Phase.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class VaultTests extends GameTestInstance {
  private final boolean fallback;

  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:vault_trial_environment"));
    event.registerTest(Identifier.parse("examplemod:vault_trial"), new VaultTests(new TestData<>(
        env, Level.OVERWORLD, Identifier.parse("examplemod:smith_vault"),
        100, 0, true, Rotation.NONE, false, 1, 1, false, 0), false));
    event.registerTest(Identifier.parse("examplemod:vault_recovery"), new VaultTests(new TestData<>(
        env, Level.OVERWORLD, Identifier.parse("examplemod:smith_vault"),
        100, 0, true, Rotation.NONE, false, 1, 1, false, 0), true));
  }

  private VaultTests(TestData<Holder<TestEnvironmentDefinition<?>>> data, boolean fallback) {
    super(data);
    this.fallback = fallback;
  }

  @Override
  public MapCodec<? extends GameTestInstance> codec() { return MapCodec.unit(this); }

  @Override
  protected MutableComponent typeDescription() {
    return Component.literal("Vault trial • avoid, vent, counter, retreat and claim once");
  }

  @Override
  public void run(GameTestHelper h) {
    var level = h.getLevel();
    var feet = h.absolutePos(new BlockPos(7, 1, 4));
    var found = level.getEntitiesOfClass(VaultSmith.class, new AABB(feet));
    // GameTest structure blocks may omit template entities. Use the same registered type.
    if (found.isEmpty()) {
      var created = VaultContent.SMITH.get().create(level, EntitySpawnReason.TRIGGERED);
      created.snapTo(feet.getX()+.5, feet.getY(), feet.getZ()+.5, 0, 0);
      level.addFreshEntity(created);
      found = level.getEntitiesOfClass(VaultSmith.class, new AABB(feet));
    }
    if (found.size() != 1) throw h.assertionException("Expected one dormant smith");
    var smith = found.getFirst();
    var test = new Trial(h, smith, feet);
    if (fallback) {
      recovery(test);
      h.succeed();
      return;
    }
    var heard = new ArrayList<String>();
    Consumer<PlayLevelSoundEvent> listener = event -> {
      if (event.getLevel() != level || event.getSound() == null) return;
      var sound = event.getSound().value();
      String name;
      if (sound == VaultSounds.INTAKE.get()) name = "intake";
      else if (sound == VaultSounds.GROAN.get()) name = "groan";
      else if (sound == VaultSounds.IMPACT.get()) name = "impact";
      else if (sound == VaultSounds.RELEASE.get()) name = "release";
      else return;
      test.check(event.getSource() == SoundSource.HOSTILE && event.getNewVolume() > 0,
          "Use audible positional cues");
      heard.add(name + "/" + smith.phase() + "/" + smith.ticks());
    };
    NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.class, listener);
    try {
      challenge(test);
    } finally {
      NeoForge.EVENT_BUS.unregister(listener);
    }
    var intake = "intake/BRACE/0";
    var groan = "groan/BRACE/25";
    var impact = "impact/SLAM/0";
    var release = "release/EXPOSED/0";
    test.check(heard.equals(List.of(intake, groan, impact, release,
            intake, intake, groan, // Reload and retreat stop their own cycles.
            intake, groan, impact, release, intake, groan, impact, release)),
        "Expected single synchronized cues, heard " + heard);
    h.succeed();
  }

  private void recovery(Trial test) {
    var level = test.h.getLevel();
    var smith = test.smith;
    var player = new Challenger(level);
    var other = new Challenger(level);
    var start = smith.position();
    smith.move(MoverType.PISTON, new Vec3(.5, 0, 0));
    smith.checkDespawn();
    test.check(smith.position().equals(start) && !smith.isRemoved() && smith.getType().isAllowedInPeaceful(),
        "The seated statue must stay put, including on Peaceful");
    test.start(player);
    test.advance(55);
    test.stand(player, 3, 4);
    var vent = test.feet.offset(4, 0, 4);
    var grate = test.feet.offset(0, -1, 4);
    var handle = VaultContent.VENT.get();
    var cover = VaultContent.GRATE.get();
    var hit = new BlockHitResult(Vec3.atCenterOf(vent), Direction.WEST, vent, false);
    player.setItemInHand(MAIN_HAND, new ItemStack(Items.STONE));
    player.gameMode.useItemOn(player, level, player.getMainHandItem(), MAIN_HAND, hit);
    test.check(!smith.vented() && player.getMainHandItem().is(Items.STONE)
        && level.getBlockState(vent.west()).isAir(), "Tell players to empty their hand without placing a block");
    player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    test.check(VaultSmith.vent(player, vent), "Engage a pressure vent");
    handle.tick(level.getBlockState(vent), level, vent, level.getRandom());
    cover.tick(level.getBlockState(grate), level, grate, level.getRandom());
    test.check(test.lit(4) && level.getBlockState(vent).getValue(VaultVentBlock.OPEN),
        "The safety ticks must preserve live warnings");
    smith.discard();
    handle.tick(level.getBlockState(vent), level, vent, level.getRandom());
    cover.tick(level.getBlockState(grate), level, grate, level.getRandom());
    test.check(!test.lit(4) && !level.getBlockState(vent).getValue(VaultVentBlock.OPEN),
        "After removal, the fittings reset even without the entity ticking");
    var replacement = VaultContent.SMITH.get().create(level, EntitySpawnReason.TRIGGERED);
    replacement.snapTo(start.x, start.y, start.z, 0, 0);
    level.addFreshEntity(replacement);
    var retry = new Trial(test.h, replacement, test.feet);
    retry.start(player);
    retry.advance(92);
    retry.stand(player, 0, 3);
    for (int i = 0; i < 36; i++) player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
    replacement.setHealth(1);
    retry.check(retry.hit(player) && !retry.hit(player), "Finish once with a full inventory");
    var drops = level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(1),
        e -> e.getItem().is(VaultContent.IMPRINT.get()));
    retry.check(drops.size() == 1 && drops.getFirst().getItem().getCount() == 1,
        "Drop one imprint when inventory is full");
    var drop = drops.getFirst();
    retry.check(player.getUUID().equals(drop.getTarget()) && drop.hasPickUpDelay(),
        "Reserve the reward and give the winner time to make space");
    drop.setNoPickUpDelay();
    drop.playerTouch(other);
    retry.check(drop.isAlive(), "A bystander cannot take the winner's imprint");
    player.getInventory().setItem(0, ItemStack.EMPTY);
    drop.playerTouch(player);
    retry.check(drop.isRemoved() && player.getInventory().countItem(VaultContent.IMPRINT.get()) == 1,
        "Reclaim the imprint after making room");
  }

  private void challenge(Trial test) {
    var level = test.h.getLevel();
    var feet = test.feet;
    var smith = test.smith;
    var player = new Challenger(level);
    var other = new Challenger(level);
    test.start(player);
    test.advance(15);
    test.start(other);
    test.check(smith.phase() == WAKE && smith.ticks() == 15
            && level.getEntitiesOfClass(VaultSmith.class, new AABB(feet)).size() == 1,
        "A second seal cannot restart or duplicate an encounter");
    test.advance(15);
    test.check(smith.phase() == BRACE && test.lit(2) && !test.lit(3),
        "Wake into the first warning row");
    test.advance(25);
    test.check(test.lit(7), "The last row gives 25 ticks of warning");
    test.stand(player, 0, 4);
    test.stand(other, 1, 4);
    test.check(!test.hit(player), "The braced core cannot be hit");
    test.advance(25);
    test.check(player.damage == 8 && other.damage == 0 && smith.phase() == SLAM,
        "Only the challenger takes a single direct impact");
    test.advance(12);
    test.check(smith.phase() == EXPOSED && smith.duration() == 60 && !test.lit(2)
        && !test.lit(7) && !test.hit(other), "An unvented cycle opens to the challenger alone");
    var wall = feet.offset(0, 1, 2);
    level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
    test.check(!test.hit(player), "A wall blocks the counterattack");
    level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
    test.stand(player, 2, 3);
    test.check(!test.hit(player), "A flank cannot camp the opening");
    test.stand(player, 0, 3);
    test.check(test.hit(player) && !test.hit(player) && smith.getHealth() == 32,
        "Cap one direct counter and refuse a duplicate on the same tick");
    test.advance(60 + 22);
    test.check(smith.phase() == BRACE && test.lit(2), "Start another cycle");
    test.reload();
    test.advance(1);
    test.check(smith.phase() == DORMANT && !test.lit(2) && smith.getHealth() == 40,
        "Reload cancels a trial and clears the hazard");
    test.start(player);
    test.advance(55);
    test.stand(player, 0, 12);
    test.advance(1);
    test.check(smith.phase() == DORMANT && !test.lit(7), "Leaving through the door cancels the trial");

    test.start(player);
    test.advance(55);
    test.stand(player, 3, 4);
    var vent = feet.offset(4, 0, 4);
    test.check(VaultSmith.vent(player, vent) && !VaultSmith.vent(player, vent)
        && level.getBlockState(vent).getValue(VaultVentBlock.OPEN), "Vent once during a warning");
    test.advance(25 + 12 + 60);
    test.check(player.damage == 8 && smith.phase() == EXPOSED && smith.duration() == 100,
        "Side lane avoids damage and the vent buys another two seconds");
    test.advance(40 + 22);
    test.check(!level.getBlockState(vent).getValue(VaultVentBlock.OPEN) && !smith.vented(),
        "Close the vent before the next warning");
    level.destroyBlock(vent, false);
    test.advance(50 + 12);
    test.check(smith.phase() == EXPOSED && player.damage == 8, "No vent required to dodge");
    test.stand(player, 0, 3);
    for (int i = 0; i < 5; i++) {
      test.check(test.hit(player), "Accept a spaced direct counter " + i);
      test.advance(10);
    }
    test.check(smith.phase() == DEFEATED && !test.hit(player), "Victory closes damage immediately");
    test.reload();
    test.start(other);
    test.check(smith.phase() == DEFEATED
        && player.getInventory().countItem(VaultContent.IMPRINT.get()) == 1
        && other.getInventory().countItem(VaultContent.IMPRINT.get()) == 0,
        "Persist the spent statue and award just one cosmetic imprint");
  }

  /** NeoForge's test player normally rejects all damage. Record actual impact calls. */
  private static final class Challenger extends FakePlayer {
    float damage;

    Challenger(ServerLevel level) {
      super(level, new GameProfile(UUID.randomUUID(), "VaultTester"));
      setGameMode(GameType.SURVIVAL);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
      if (!(source.getEntity() instanceof VaultSmith)) return false;
      damage += amount;
      return true;
    }
  }

  private record Trial(GameTestHelper h, VaultSmith smith, BlockPos feet) {
    void check(boolean value, String message) {
      if (!value) throw h.assertionException(message);
    }

    void stand(Challenger p, int x, int z) {
      p.snapTo(feet.getX()+x+.5, feet.getY(), feet.getZ()+z+.5, 0, 0);
      p.setOnGround(true);
    }

    void start(Challenger p) {
      stand(p, 0, 9);
      var door = feet.below().south(10);
      var hit = new BlockHitResult(Vec3.atBottomCenterOf(door.above()), Direction.UP, door, false);
      p.setItemInHand(MAIN_HAND, new ItemStack(VaultContent.SEAL.get()));
      p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), MAIN_HAND, hit);
      p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    }

    boolean lit(int z) {
      return h.getLevel().getBlockState(feet.offset(0, -1, z)).getValue(VaultGrateBlock.LIT);
    }

    boolean hit(Challenger p) {
      return smith.hurtServer(h.getLevel(), p.damageSources().playerAttack(p), 12);
    }

    void advance(int ticks) {
      for (int i = 0; i < ticks; i++) smith.advance(h.getLevel());
    }

    void reload() {
      var access = h.getLevel().registryAccess();
      var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, access);
      smith.saveWithoutId(out);
      smith.load(TagValueInput.create(ProblemReporter.DISCARDING, access, out.buildResult()));
    }
  }
}
