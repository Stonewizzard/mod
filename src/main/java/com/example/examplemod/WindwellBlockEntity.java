package com.example.examplemod;

import com.mojang.serialization.Codec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Charge a visible updraft on solid ground. Only a finished, fully clear route moves a rider. */
public final class WindwellBlockEntity extends BlockEntity implements RunicLink.Device {
  private static final int MAX_RISE = 8, DURATION = 40;
  private static final Direction[] SIDES = {
    Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
  };

  private RunicLink link = RunicLink.UNBOUND;
  private ServerPlayer rider;
  private BlockPos target;
  private int ticks;
  private int quotedPrice;

  public WindwellBlockEntity(BlockPos pos, BlockState state) {
    super(WindwellContent.ENTITY.get(), pos, state);
  }

  public RunicLink link() { return link; }
  public boolean bound() { return link.bound(); }
  public boolean active() { return target != null; }
  public int ticks() { return ticks; }
  public BlockPos landing() { return active() ? target : worldPosition; }
  public int height() { return landing().getY() - worldPosition.getY(); }
  public float progress(float partialTick) {
    return active() ? Math.clamp((ticks + partialTick) / DURATION, 0F, 1F) : 0;
  }

  public boolean ready() {
    return bound() && level != null
        && InwardRunes.matches(level, worldPosition, WindwellContent.VENT.get(), SIDES);
  }

  private boolean permitted(ServerPlayer player) {
    return player != null && !isRemoved() && !player.isRemoved() && player.level() == level
        && RunicLink.canTouch(player, worldPosition) && level.getBlockEntity(worldPosition) == this;
  }

  @Override
  public boolean bind(ServerPlayer player, RunicLink selection, BlockHitResult hit) {
    if (!permitted(player) || !hit.getBlockPos().equals(worldPosition)
        || !selection.canBind(player, worldPosition)) return false;
    if (active()) {
      AnvilWork.message(player, "Wait for the current updraft before relinking");
      return false;
    }
    link = selection;
    sync();
    return true;
  }

  private boolean onPad(ServerPlayer p) {
    var feet = Vec3.atBottomCenterOf(worldPosition.above());
    return p.onGround() && !p.isPassenger() && !p.isVehicle() && !p.isSleeping()
        && !p.getAbilities().flying && p.getBbWidth() <= 1 && p.getBbHeight() <= 2
        && Math.abs(p.getY() - feet.y) <= .01
        && Math.abs(p.getX() - feet.x) <= .2 && Math.abs(p.getZ() - feet.z) <= .2;
  }

  void activate(ServerPlayer player) {
    if (!permitted(player)) return;
    int price = RunicCosts.windwell();
    if (active()) {
      AnvilWork.message(player, "Windwell occupied");
    } else if (!bound()) {
      AnvilWork.message(player, "Link this Windwell to an Ancient Anvil • " + price + " XP per lift");
    } else if (!ready()) {
      AnvilWork.message(player, "Place four Wind Vents facing inward at the sides of the Windwell");
    } else if (!onPad(player)) {
      AnvilWork.message(player, "Stand in the center • " + price + " XP • " + link.status(player));
    } else if (!link.canDebit(player, price)) {
      AnvilWork.message(player, "Need " + price + " XP • " + link.status(player));
    } else {
      var floor = findLanding(player);
      if (floor == null) {
        AnvilWork.message(player, "Clear the shaft • Make a dry ledge beside it 1–8 blocks up");
        return;
      }
      rider = player;
      quotedPrice = price;
      target = floor;
      ticks = 0;
      sync();
      level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .8F, .65F);
      var side = floor.getX() > worldPosition.getX() ? "east"
          : floor.getX() < worldPosition.getX() ? "west"
          : floor.getZ() > worldPosition.getZ() ? "south" : "north";
      AnvilWork.message(player, "Up " + height() + " • " + side + " ledge • "
          + price + " XP • Step off to cancel");
    }
  }

  private BlockPos findLanding(ServerPlayer p) {
    for (int rise = MAX_RISE; rise >= 1; rise--)
      for (var side : SIDES) {
        var floor = worldPosition.relative(side).above(rise);
        if (clear(p, floor)) return floor;
      }
    return null;
  }

  private static boolean available(ServerLevel server, BlockPos at) {
    return server.isInWorldBounds(at) && server.getWorldBorder().isWithinBounds(at)
        && server.hasChunkAt(at);
  }

  private boolean clear(ServerPlayer p, BlockPos floor) {
    if (!(level instanceof ServerLevel server) || !available(server, floor) || !available(server, floor.above(2))
        || !server.getBlockState(floor).isSolidRender()
        || !server.getBlockState(floor.above()).isAir()
        || !server.getBlockState(floor.above(2)).isAir()
        || !server.mayInteract(p, floor)) return false;
    int rise = floor.getY() - worldPosition.getY();
    for (int dy = 1; dy <= rise + 2; dy++) {
      var at = worldPosition.above(dy);
      if (!available(server, at) || !server.getBlockState(at).isAir()) return false;
    }
    // Check both swept volumes. The player first travels vertically, then steps sideways.
    var base = Vec3.atBottomCenterOf(worldPosition.above());
    var feet = Vec3.atBottomCenterOf(floor.above());
    double radius = Math.max(.31, p.getBbWidth() / 2.0);
    var shaft = new AABB(base.x - radius, base.y, base.z - radius,
        base.x + radius, feet.y + 2, base.z + radius);
    var exit = new AABB(Math.min(base.x, feet.x) - radius, feet.y, Math.min(base.z, feet.z) - radius,
        Math.max(base.x, feet.x) + radius, feet.y + 2, Math.max(base.z, feet.z) + radius);
    return vacant(p, shaft) && vacant(p, exit)
        && new GrandPatternSafety(server, Map.of(), floor, new ListTag()).safeLanding(p, feet);
  }

  private static boolean vacant(ServerPlayer p, AABB box) {
    var server = p.level();
    if (!server.noCollision(p, box)) return false;
    for (var e : server.getEntities(p, box))
      if (e.isAlive() && !e.isSpectator() && !(e instanceof ItemEntity) && !(e instanceof ExperienceOrb))
        return false;
    return true;
  }

  static void tick(Level level, BlockPos pos, BlockState state, WindwellBlockEntity well) {
    if (!well.active()) return;
    if (level instanceof ServerLevel server) well.advance(server);
    else well.ticks = Math.min(well.ticks + 1, DURATION);
  }

  private void advance(ServerLevel server) {
    var p = rider;
    if (!permitted(p) || !onPad(p) || !ready() || !clear(p, target)) {
      if (p != null && !p.isRemoved() && p.level() == server)
        AnvilWork.message(p, "Lift cancelled • Stand alone on the center and keep the path clear");
      reset();
      return;
    }
    if (++ticks < DURATION) return;
    // Recheck the exact advertised route. Never switch ledges while someone is boarding.
    int price = RunicCosts.windwell();
    var feet = Vec3.atBottomCenterOf(target.above());
    if (price != quotedPrice || !link.debit(p, price, tx -> permitted(p) && onPad(p) && ready() && clear(p, target))) {
      AnvilWork.message(p, "Lift cancelled • Need " + price + " XP • " + link.status(p));
      reset();
      return;
    }
    p.connection.teleport(feet.x, feet.y, feet.z, p.getYRot(), p.getXRot());
    p.setDeltaMovement(Vec3.ZERO);
    p.fallDistance = 0;
    reset();
    server.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y + .12, feet.z, 9, .22, .05, .22, .03);
    server.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .8F, 1.7F);
    AnvilWork.message(p, "Lift • −" + price + " XP • " + link.status(p));
  }

  private void reset() {
    rider = null;
    target = null;
    ticks = 0;
    sync();
  }

  private void sync() {
    setChanged();
    if (level instanceof ServerLevel server)
      server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
  }

  @Override
  protected void saveAdditional(ValueOutput out) {
    super.saveAdditional(out);
    link.write(out);
  }

  @Override
  protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    link = RunicLink.read(in);
    rider = null;
    target = in.read("Landing", BlockPos.CODEC).orElse(null);
    ticks = Math.clamp(in.read("Motion", Codec.INT).orElse(0), 0, DURATION);
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    // Include the trajectory only on the wire. No passenger or pending debit survives world reload.
    var tag = saveCustomOnly(registries);
    if (active()) {
      tag.put("Landing", BlockPos.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, target).getOrThrow());
      tag.putInt("Motion", ticks);
    }
    return tag;
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
}
