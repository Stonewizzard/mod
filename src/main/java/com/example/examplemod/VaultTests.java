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
import net.minecraft.world.item.ItemStack;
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
  public static void register(RegisterGameTestsEvent event) {
    var env = event.registerEnvironment(Identifier.parse("examplemod:vault_trial_environment"));
    event.registerTest(Identifier.parse("examplemod:vault_trial"), new VaultTests(new TestData<>(
        env, Level.OVERWORLD, Identifier.parse("examplemod:smith_vault"),
        100, 0, true, Rotation.NONE, false, 1, 1, false, 0)));
  }

  private VaultTests(TestData<Holder<TestEnvironmentDefinition<?>>> data) { super(data); }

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
