package com.example.examplemod;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** One batch. Hold the actual ingots until the connector cools, then owe only the connector. */
public final class CastingBenchBlockEntity extends BlockEntity {
  public enum Stage {
    EMPTY(0), LOADING(0), HEATING(100), MOLTEN(0), POURING(45), CAST(0), QUENCHING(70), READY(0);

    final int duration;

    Stage(int duration) {
      this.duration = duration;
    }
  }

  private Stage stage = Stage.EMPTY;
  private ItemStack ancient = ItemStack.EMPTY;
  private ItemStack copper = ItemStack.EMPTY;
  private int ticks;
  private boolean paused;

  public CastingBenchBlockEntity(BlockPos pos, BlockState state) {
    super(CastingBenchContent.ENTITY.get(), pos, state);
  }

  public Stage stage() { return stage; }
  public boolean ancient() { return !ancient.isEmpty(); }
  public boolean copper() { return !copper.isEmpty(); }
  public int ticks() { return ticks; }
  public boolean paused() { return paused; }

  public float progress(float partialTick) {
    if (stage.duration == 0) return stage == Stage.EMPTY || stage == Stage.LOADING ? 0 : 1;
    return Math.clamp((ticks + (paused ? 0 : partialTick)) / stage.duration, 0F, 1F);
  }

  private Direction left() {
    return getBlockState().getValue(CastingBenchBlock.FACING).getClockWise();
  }

  private String obstruction(ServerLevel server) {
    if (!server.getBlockState(worldPosition.below()).is(AncientForgeContent.BRICKS.get()))
      return "Place Ruined Forge Bricks under the casting bench";
    if (stage == Stage.EMPTY || stage == Stage.LOADING
        || stage == Stage.HEATING || stage == Stage.MOLTEN) {
      var heat = worldPosition.relative(left());
      if (!server.hasChunkAt(heat) || !server.getBlockState(heat).is(Blocks.LAVA_CAULDRON))
        return "Place a lava cauldron on the left of the crucible";
    }
    return null;
  }

  void interact(ServerLevel server, Player player, InteractionHand hand) {
    if (level != server || isRemoved() || server.getBlockEntity(worldPosition) != this
        || !player.isAlive() || player.isSpectator() || !player.getAbilities().mayBuild
        || !server.mayInteract(player, worldPosition)
        || player.distanceToSqr(Vec3.atCenterOf(worldPosition)) > 64) return;
    var held = player.getItemInHand(hand);
    if (held.isEmpty() && (stage == Stage.LOADING || stage == Stage.READY)) {
      var result = stage == Stage.READY ? connector() : ancient() ? ancient : copper;
      ancient = copper = ItemStack.EMPTY;
      enter(Stage.EMPTY);
      player.setItemInHand(hand, result);
      server.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .5F, .8F);
      return;
    }
    if (stage == Stage.READY) {
      AnvilWork.message(player, "Empty hand • Lift the cooled connector");
      return;
    }
    String obstruction = obstruction(server);
    if (obstruction != null) {
      AnvilWork.message(player, obstruction);
      return;
    }
    switch (stage) {
      case EMPTY, LOADING -> {
        if (!ancient() && held.is(AncientAnvilContent.INGOT.get())) ancient = held.copyWithCount(1);
        else if (!copper() && held.is(Items.COPPER_INGOT)) copper = held.copyWithCount(1);
        else {
          AnvilWork.message(player, ancient() ? "Add a Copper Ingot" : copper()
              ? "Add an Ancient Ingot" : "Load one Ancient Ingot and one Copper Ingot");
          return;
        }
        if (!player.getAbilities().instabuild) held.shrink(1);
        enter(ancient() && copper() ? Stage.HEATING : Stage.LOADING);
        server.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, .3F, 1.5F);
        AnvilWork.message(player, stage == Stage.HEATING ? "Heating • Wait for the metal to melt"
            : ancient() ? "Add a Copper Ingot" : "Add an Ancient Ingot");
      }
      case HEATING -> AnvilWork.message(player, "Heating • Wait for the metal to melt");
      case MOLTEN -> {
        if (!held.isEmpty()) {
          AnvilWork.message(player, "Empty hand • Tip the crucible");
          return;
        }
        enter(Stage.POURING);
        server.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, .7F, 1.3F);
      }
      case POURING -> AnvilWork.message(player, "Pouring • Wait for the mold to fill");
      case CAST -> {
        if (!held.isEmpty()) {
          AnvilWork.message(player, "Empty hand • Slide the mold to quench");
          return;
        }
        var water = worldPosition.relative(left().getOpposite());
        if (!server.hasChunkAt(water) || !server.getWorldBorder().isWithinBounds(water)
            || !server.mayInteract(player, water)) {
          AnvilWork.message(player, "Cannot reach the water cauldron on the right");
          return;
        }
        var bath = server.getBlockState(water);
        if (!bath.is(Blocks.WATER_CAULDRON)) {
          AnvilWork.message(player, "Fill a water cauldron on the right to quench the casting");
          return;
        }
        int depth = bath.getValue(LayeredCauldronBlock.LEVEL);
        var after = depth == 1 ? Blocks.CAULDRON.defaultBlockState()
            : bath.setValue(LayeredCauldronBlock.LEVEL, depth - 1);
        if (!server.setBlock(water, after, Block.UPDATE_ALL)) return;
        // The water has been paid once. Reloading and resuming never draw another measure.
        enter(Stage.QUENCHING);
        server.playSound(null, water, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .55F, 1.4F);
      }
      case QUENCHING -> AnvilWork.message(player, "Cooling • Wait for the latch to rise");
      default -> {}
    }
  }

  private static ItemStack connector() {
    return new ItemStack(ForgedFittings.item(3));
  }

  private void enter(Stage next) {
    stage = next;
    ticks = 0;
    paused = false;
    sync();
  }

  private void sync() {
    setChanged();
    if (level instanceof ServerLevel server)
      server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
  }

  static void tick(Level level, BlockPos pos, BlockState state, CastingBenchBlockEntity bench) {
    if (bench.stage.duration == 0) return;
    if (level instanceof ServerLevel server) bench.advance(server);
    else if (!bench.paused && bench.ticks < bench.stage.duration) bench.ticks++;
  }

  private void advance(ServerLevel server) {
    boolean blocked = obstruction(server) != null;
    if (blocked != paused) {
      paused = blocked;
      sync();
    }
    if (paused) return;
    if (++ticks < stage.duration) {
      // A client extrapolates only within the current motion. Commit the exact time to disk.
      if (ticks % 20 == 0) sync();
      else setChanged();
      if (stage == Stage.HEATING && ticks % 12 == 0)
        plume(server, 11.25, 14.2, 1);
      if (stage == Stage.QUENCHING && ticks >= 16 && ticks % 5 == 0) {
        double slide = Math.min(1, progress(0) / .3);
        plume(server, 5.75 - 2 * slide * slide * (3 - 2 * slide), 8.25, ticks < 40 ? 2 : 1);
      }
      return;
    }
    switch (stage) {
      case HEATING -> enter(Stage.MOLTEN);
      case POURING -> enter(Stage.CAST);
      case QUENCHING -> {
        ancient = copper = ItemStack.EMPTY;
        enter(Stage.READY);
      }
      default -> throw new IllegalStateException("Unexpected casting stage " + stage);
    }
    server.playSound(null, worldPosition,
        stage == Stage.READY ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.LEVER_CLICK,
        SoundSource.BLOCKS, .75F, stage == Stage.READY ? 1.4F : 1F);
  }

  private void plume(ServerLevel server, double x, double y, int count) {
    var at = Vec3.atCenterOf(worldPosition);
    var side = left();
    double offset = (x - 8) / 16;
    server.sendParticles(stage == Stage.HEATING ? ParticleTypes.FLAME : ParticleTypes.CLOUD,
        at.x + side.getStepX() * offset, worldPosition.getY() + y / 16,
        at.z + side.getStepZ() * offset, count, .03, .025, .03, .012);
  }

  @Override
  public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    if (level instanceof ServerLevel server) {
      var first = stage == Stage.READY ? connector() : ancient;
      var second = copper;
      ancient = copper = ItemStack.EMPTY;
      stage = Stage.EMPTY;
      if (!first.isEmpty()) Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), first);
      if (!second.isEmpty()) Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), second);
    }
    super.preRemoveSideEffects(pos, state);
  }

  @Override
  protected void saveAdditional(ValueOutput out) {
    super.saveAdditional(out);
    out.putString("Stage", stage.name());
    out.putInt("Ticks", ticks);
    out.putBoolean("Paused", paused);
    if (ancient()) out.store("Ancient", ItemStack.CODEC, ancient);
    if (copper()) out.store("Copper", ItemStack.CODEC, copper);
  }

  @Override
  protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    ancient = in.read("Ancient", ItemStack.CODEC).filter(s -> s.getCount() == 1
        && s.is(AncientAnvilContent.INGOT.get())).orElse(ItemStack.EMPTY);
    copper = in.read("Copper", ItemStack.CODEC).filter(s -> s.getCount() == 1
        && s.is(Items.COPPER_INGOT)).orElse(ItemStack.EMPTY);
    String saved = in.read("Stage", Codec.STRING).orElse("");
    stage = Stage.EMPTY;
    if (ancient() && copper()) {
      stage = Stage.HEATING;
      for (var phase : Stage.values())
        if (phase != Stage.EMPTY && phase != Stage.LOADING && phase != Stage.READY
            && phase.name().equals(saved)) stage = phase;
    } else if (ancient() || copper()) stage = Stage.LOADING;
    else if (Stage.READY.name().equals(saved)) stage = Stage.READY;
    ticks = Math.clamp(in.read("Ticks", Codec.INT).orElse(0), 0, Math.max(0, stage.duration - 1));
    paused = stage.duration > 0 && in.read("Paused", Codec.BOOL).orElse(false);
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    return saveCustomOnly(registries);
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
}
