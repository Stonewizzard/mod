package com.example.examplemod;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;

/** One manual, reversible upgrade. No automatic payment or persistent permission to spend. */
public final class SculkCollarBlockEntity extends BlockEntity {
  public static final int COST = 32;
  private RunicLink bank = RunicLink.UNBOUND;
  private BlockPos destination;
  private String chestId = "";
  private Quote quote;
  private long pulseEnd;
  private boolean refused;
  private long coolAt;
  private int intensity;

  // Reference equality also detects a visually identical output replacing the previewed stack.
  private record Quote(ItemStack original, ItemStack snapshot, long expires) {}

  public SculkCollarBlockEntity(BlockPos pos, BlockState state) {
    super(SculkCollarContent.ENTITY.get(), pos, state);
  }

  public boolean bound() { return destination != null; }
  public BlockPos destination() { return destination; }
  public boolean starved() { return refused; }
  public int heat() { return level != null && level.getGameTime() < coolAt ? intensity : 0; }
  public int pulseTicks() {
    return level == null ? 0 : (int) Math.clamp(pulseEnd - level.getGameTime(), 0L, 40L);
  }

  private static AncientAnvilBlockEntity workshop(ServerPlayer player, BlockPos at) {
    var world = player.level();
    if (!RunicLink.canTouch(player, at) || !world.mayInteract(player, at.below())
        || !(world.getBlockEntity(at.below()) instanceof ForgeRuneBlockEntity rune)
        || rune.kind() != ForgeRune.COLLECTION || rune.isRemoved()) return null;
    var core = rune.core();
    if (core == null || core.isRemoved() || !core.getBlockState().getValue(AncientAnvilBlock.EXPANDED)
        || core.getBlockState().getValue(AncientAnvilBlock.TIER) != 6) return null;
    var pos = core.getBlockPos();
    var facing = core.getBlockState().getValue(AncientAnvilBlock.FACING);
    // The displayed tier refreshes every ten ticks. A broken cap must stop a payment immediately.
    if (!world.mayInteract(player, pos) || !AncientAnvilBlockEntity.missing(world, pos).isEmpty()
        || !AnvilBasins.inspect(world, pos, facing).complete()
        || AnvilStages.tier(world, pos, facing, 2) != 6
        || !ForgeRunes.members(core).contains(rune)) return null;
    return core;
  }

  static String checkFit(ServerPlayer p, BlockPos at, ItemStack stack) {
    var mark = SculkCollarItem.mark(stack);
    var to = SculkCollarItem.destination(stack);
    if (to == null || !mark.getStringOr("Owner", "").equals(p.getUUID().toString())
        || !mark.getStringOr("Dimension", "").equals(p.level().dimension().identifier().toString()))
      return "Sneak-use the collar on your destination chest first";
    var core = workshop(p, at);
    if (core == null) return "Fit above a Tier 6 Collection rune";
    if (!core.allowsCollar(p.getUUID())) return "Only the original anvil placer can fit a collar";
    if (core.collarInstalled()) return "Remove the existing sculk collar first";
    if (core.getBlockPos().distSqr(to) > 64 * 64
        || !SculkCollarItem.matches(p, to, mark.getStringOr("Id", "")))
      return "Check your marked chest • Within 64 blocks of this anvil";
    if (!RunicLink.select(p, core.getBlockPos()).bound()) return "Fit closer to the anvil center";
    return null;
  }

  void fit(ServerPlayer player, ItemStack stack) {
    if (checkFit(player, worldPosition, stack) != null) return;
    var core = workshop(player, worldPosition);
    if (core == null) return;
    bank = RunicLink.select(player, core.getBlockPos());
    chestId = SculkCollarItem.mark(stack).getStringOr("Id", "");
    destination = SculkCollarItem.destination(stack);
    core.collar = worldPosition;
    core.setChanged();
    sync();
    AnvilWork.message(player, "Collection paused • Inspect empty-handed • " + COST + " XP per stack");
  }

  private boolean connected(ServerPlayer player, AncientAnvilBlockEntity core) {
    return core != null && core.allowsCollar(player.getUUID()) && worldPosition.equals(core.collar)
        && bank.bound() && bank.pos().equals(core.getBlockPos()) && bank.canBind(player, destination)
        && bank.identity().equals(core.runicIdentity());
  }

  String tap(ServerPlayer player) {
    if (player.level() != level || isRemoved() || !RunicLink.canTouch(player, worldPosition)
        || level.getBlockEntity(worldPosition) != this)
      return "Move closer to the collar and check access";
    if (!bound()) return "Remove and link this collar to a chest first";
    var core = workshop(player, worldPosition);
    if (core == null) return reject("Restore the Tier 6 workshop and Collection rune");
    if (!core.allowsCollar(player.getUUID())) return "Only the anvil placer can authorize a transfer";
    if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty())
      return reject("Empty both hands to inspect and confirm");
    if (!connected(player, core)) return reject("Check the anvil link • Remove and refit the collar");
    if (!SculkCollarItem.matches(player, destination, chestId))
      return reject("Chest unavailable • Check access, load it or relink");
    var output = core.output();
    if (output.isEmpty()) return reject("No output • " + COST + " bank XP per stack");
    if (!bank.canDebit(player, COST)) return reject("Need " + COST + " available bank XP • Output held");
    var now = level.getGameTime();
    if (!player.isShiftKeyDown()) {
      quote = new Quote(output, output.copy(), now + 200);
      return offer(output, destination);
    }
    var preview = quote;
    quote = null;
    if (preview == null || now > preview.expires() || output != preview.original()
        || !ItemStack.matches(output, preview.snapshot()))
      return reject("Inspect the current output first • " + COST + " XP");

    boolean sent = bank.debit(player, COST, tx -> {
      if (workshop(player, worldPosition) != core || !connected(player, core)
          || !SculkCollarItem.matches(player, destination, chestId)) return false;
      var chest = SculkCollarItem.chest(player, destination);
      if (chest == null) return false;
      int count = preview.snapshot().getCount();
      if (VanillaContainerWrapper.of(chest).insert(ItemResource.of(preview.snapshot()), count, tx) != count
          || core.output() != preview.original() || !ItemStack.matches(core.output(), preview.snapshot()))
        return false;
      core.stageCollarOutput(tx);
      return true;
    });
    if (!sent) return reject("No room for this stack • Output and bank unchanged");
    pulse(false);
    return "Sent one stack • −" + COST + " XP • " + core.storedExperience() + " bank XP left";
  }

  static String offer(ItemStack output, BlockPos to) {
    // Reserve space for price, action, quantity and destination before adding a bounded name.
    String prefix = COST + " XP • Sneak-use • " + output.getCount() + "×";
    String route = " → " + to.getX() + "," + to.getY() + "," + to.getZ();
    String label = output.getHoverName().getString();
    int room = Math.min(12, 47 - prefix.length() - route.length());
    if (room < 4 || !label.matches("[a-zA-Z0-9 ]+")) return prefix + route;
    return prefix + " " + (label.length() > room ? label.substring(0, room - 1) + "…" : label) + route;
  }

  private String reject(String reason) {
    quote = null;
    pulse(true);
    return reason;
  }

  private void pulse(boolean starved) {
    refused = starved;
    pulseEnd = level.getGameTime() + 40;
    if (!starved) {
      intensity = Math.min(3, heat() + 1);
      coolAt = level.getGameTime() + 1200;
    }
    sync();
    level.playSound(null, worldPosition, SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.BLOCKS,
        .6F, starved ? .6F : 1.25F);
  }

  private void sync() {
    setChanged();
    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
  }

  @Override protected void saveAdditional(ValueOutput out) {
    super.saveAdditional(out);
    bank.write(out);
    if (destination != null) out.store("Chest", BlockPos.CODEC, destination);
    out.putString("ChestId", chestId);
  }

  @Override protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    bank = RunicLink.read(in);
    destination = in.read("Chest", BlockPos.CODEC).orElse(null);
    chestId = in.read("ChestId", Codec.STRING).orElse("");
    quote = null;
    pulseEnd = in.read("PulseEnd", Codec.LONG).orElse(0L);
    refused = in.read("Refused", Codec.BOOL).orElse(false);
    coolAt = in.read("CoolAt", Codec.LONG).orElse(0L);
    intensity = in.read("Intensity", Codec.INT).orElse(0);
  }

  @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    var tag = saveCustomOnly(registries);
    tag.remove(RunicLink.KEY);
    tag.remove("ChestId");
    tag.putLong("PulseEnd", pulseEnd);
    tag.putBoolean("Refused", refused);
    tag.putLong("CoolAt", coolAt);
    tag.putInt("Intensity", intensity);
    return tag;
  }

  @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
}
