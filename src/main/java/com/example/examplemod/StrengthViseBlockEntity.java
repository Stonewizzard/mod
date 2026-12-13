package com.example.examplemod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Hammer impact settles the trade. The stream and cooldown never hold a second copy of the donor. */
public final class StrengthViseBlockEntity extends BlockEntity {
  public static final int DURATION = 40;

  // A preview belongs to this player session. Neither approval nor a pending payment is saved.
  private record Preview(int viewer, long expires, TierTransfer plan) {}

  private ItemStack target = ItemStack.EMPTY;
  private ItemStack donor = ItemStack.EMPTY;
  private Preview preview;
  private boolean hammerHint;
  private int selection = -1;
  private long pourStart = -1;

  public StrengthViseBlockEntity(BlockPos pos, BlockState state) {
    super(StrengthViseContent.ENTITY.get(), pos, state);
  }

  public ItemStack target() { return target.copy(); }
  public ItemStack donor() { return donor.copy(); }
  public int selection() { return selection; }
  public long pourStart() { return pourStart; }

  void use(ServerLevel server, ServerPlayer player) {
    var held = player.getMainHandItem();
    String message;
    if (pourStart >= 0) {
      message = "Metal cooling • Wait for the hiss";
    } else if (held.isEmpty() && player.isShiftKeyDown() && player.getOffhandItem().isEmpty()) {
      // Always allow retrieval, including after the supporting bricks have been removed.
      message = retrieve(player);
    } else if (!supported(server)) {
      cancelPreview();
      message = "Set the vise on Ruined Forge Bricks";
    } else if (held.isEmpty() && player.getOffhandItem().isEmpty()) {
      message = turn(server, player);
      if (message == null) return;
    } else if (held.getItem() instanceof ForgeHammerItem) {
      message = strike(server, player, held);
    } else if (ArchaeologyContent.role(held) == 3) {
      message = "Use a Forge Hammer • This hammer is for excavation";
    } else if (!player.isShiftKeyDown() && !held.isEmpty()) {
      message = seat(server, player, held);
    } else {
      message = "Empty both hands to turn the collar • Sneak to retrieve";
    }
    AnvilWork.message(player, message);
  }

  private boolean supported(Level world) {
    return world.getBlockState(worldPosition.below()).is(AncientForgeContent.BRICKS.get());
  }

  private static boolean eligible(ItemStack piece) {
    if (piece.getCount() != 1 || !ComponentWork.ready(piece)) return false;
    var origin = ComponentWork.recovered(piece);
    int quality = origin.getIntOr("Quality", -1);
    int rarity = origin.getIntOr("Rarity", -1);
    return quality >= 0 && quality <= 100 && rarity >= 0 && rarity <= 5
        && origin.getLong("Seed").isPresent()
        && ComponentWork.find(piece).name().equals(origin.getStringOr("Find", ""));
  }

  private String seat(ServerLevel server, ServerPlayer player, ItemStack held) {
    if (!donor.isEmpty()) return "Both seats full • Empty hand to preview, sneak to retrieve";
    if (!eligible(held)) return "Use a recovered component that has not been corrupted";
    boolean first = target.isEmpty();
    if (first) {
      if (ArtifactQuality.score(held) <= 0) return "Restore this target's quality first";
      String locked = ComponentWork.locked(held);
      if (ArtifactModifiers.read(held).stream().noneMatch(roll ->
          roll.tierRank() > 1 && !roll.id().equals(locked) && numeric(roll)))
        return "Need an unlocked, revealed tier below T1";
      target = held.copy();
    } else {
      if (!ComponentWork.locked(held).isEmpty()) return "A locked donor is protected";
      if (ArtifactModifiers.read(held).stream().anyMatch(AncientModifiers::ancient))
        return "Reveal the donor's ancient slot first";
      if (offers(held).isEmpty()) return "Need a stronger shared tier that improves this target";
      donor = held.copy();
    }
    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    player.containerMenu.broadcastChanges();
    cancelPreview();
    sync();
    server.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, .28F,
        first ? 1.3F : 1.65F);
    return first ? "Target clamped • Add a stronger donor to the cup"
        : "Donor seated • Empty hand to preview • Sneak empty to retrieve";
  }

  private String retrieve(ServerPlayer player) {
    if (target.isEmpty() && donor.isEmpty()) return "Place a recovered component in the vise";
    boolean cup = !donor.isEmpty();
    var removed = cup ? donor : target;
    if (cup) donor = ItemStack.EMPTY;
    else target = ItemStack.EMPTY;
    cancelPreview();
    sync();
    player.setItemInHand(InteractionHand.MAIN_HAND, removed);
    player.containerMenu.broadcastChanges();
    return cup ? "Donor returned intact" : "Component released";
  }

  /** Show the same unlevelled contribution as the loose piece, after restoration and trait caps. */
  private double effective(ArtifactModifiers.Roll roll) {
    var trait = PickaxeTrait.byId(roll.id());
    double quality = ArtifactQuality.score(target) / 100.0;
    var contribution = new PickaxeModifiers.Contribution("", trait, roll, quality, 0);
    return Math.min(trait.cap, contribution.base());
  }

  private static boolean numeric(ArtifactModifiers.Roll roll) {
    var trait = PickaxeTrait.byId(roll.id());
    return trait != null && trait.growth == PickaxeTrait.Growth.NUMERIC;
  }

  private List<TierTransfer> offers(ItemStack candidate) {
    var choices = new ArrayList<TierTransfer>();
    for (var roll : ArtifactModifiers.read(target)) {
      if (!numeric(roll)) continue;
      TierTransfer.preview(target, candidate, roll.id())
          .filter(plan -> effective(plan.after()) > effective(plan.before()))
          .ifPresent(choices::add);
    }
    return choices;
  }

  private String turn(ServerLevel server, ServerPlayer player) {
    if (target.isEmpty()) return "Place a recovered component in the vise";
    if (donor.isEmpty()) return "Add a stronger donor • Sneak empty to retrieve";
    var choices = offers(donor);
    if (choices.isEmpty()) {
      cancelPreview();
      return "No effective gain • Sneak empty to retrieve the donor";
    }
    selection = (selection + 1) % choices.size();
    var plan = choices.get(selection);
    preview = new Preview(player.getId(), server.getGameTime() + 300, plan);
    sync();
    server.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .55F,
        1F + selection * .1F);
    var trait = PickaxeTrait.byId(plan.before().id());
    // Fit the decision on a narrow HUD. Show the destructive cost here and again on tool change.
    var label = PickaxeTooltips.label(trait) + " " + plan.before().scaling().name();
    var tiers = "T" + plan.before().tierRank() + "→T" + plan.after().tierRank();
    var values = comparison(trait, effective(plan.before()), effective(plan.after()));
    var text = Component.literal(label + "  " + tiers)
        .append(Component.literal("  Hammer melts donor  ").withColor(0xff9972))
        .append(Component.literal(values).withColor(0x8de9cd));
    player.connection.send(new ClientboundSetActionBarTextPacket(text));
    hammerHint = true;
    return null;
  }

  /** Keep the unit on the final value. A small real improvement must not read as equality. */
  static String comparison(PickaxeTrait trait, double before, double after) {
    String unit = switch (trait.unit) {
      case PERCENT -> "%";
      case LEVEL -> " lv";
      case BLOCKS -> " m";
      default -> "";
    };
    double scale = trait.unit == PickaxeTrait.Unit.PERCENT ? 100 : 1;
    var a = java.math.BigDecimal.valueOf(before * scale);
    var b = java.math.BigDecimal.valueOf(after * scale);
    for (int precision = 2; precision <= 4; precision++) {
      var left = a.setScale(precision, java.math.RoundingMode.HALF_UP).stripTrailingZeros();
      var right = b.setScale(precision, java.math.RoundingMode.HALF_UP).stripTrailingZeros();
      if (left.compareTo(right) < 0)
        return left.toPlainString() + "→" + right.toPlainString() + unit;
    }
    return a.setScale(4, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        + unit + " +<0.0001" + unit;
  }

  private String strike(ServerLevel server, ServerPlayer player, ItemStack hammer) {
    if (!player.isShiftKeyDown() || !player.getOffhandItem().isEmpty())
      return "Sneak + forge hammer with offhand empty to destroy the donor";
    if (preview == null || preview.viewer() != player.getId() || server.getGameTime() >= preview.expires())
      return "Turn the collar with empty hands to preview first";
    if (!eligible(target) || !eligible(donor) || !preview.plan().commit(target, donor)) {
      cancelPreview();
      return "Parts changed • Preview again";
    }
    donor = ItemStack.EMPTY;
    pourStart = server.getGameTime();
    preview = null;
    selection = -1;
    sync();
    if (!player.getAbilities().instabuild) hammer.hurtAndBreak(1, server, player, unused -> {});
    player.containerMenu.broadcastChanges();
    server.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, .55F, .85F);
    return "Donor melted • Let the metal cool";
  }

  static void tick(Level world, BlockPos pos, BlockState state, StrengthViseBlockEntity vise) {
    if (!(world instanceof ServerLevel server)) return;
    long now = world.getGameTime();
    if (vise.preview != null && (now >= vise.preview.expires() || !vise.supported(world)))
      vise.cancelPreview();
    if (vise.preview != null && vise.hammerHint
        && server.getEntity(vise.preview.viewer()) instanceof ServerPlayer viewer
        && viewer.getMainHandItem().getItem() instanceof ForgeHammerItem
        && viewer.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) < 25) {
      vise.hammerHint = false;
      AnvilWork.message(viewer, "Sneak + use destroys donor • Empty offhand");
    }
    if (vise.pourStart < 0) return;
    long age = now - vise.pourStart;
    if (age >= 0 && age < DURATION) return;
    vise.pourStart = -1;
    vise.sync();
    if (age == DURATION) {
      var jaw = state.getValue(StrengthViseBlock.FACING).getClockWise();
      server.sendParticles(ParticleTypes.SMOKE, pos.getX() + .5 + jaw.getStepX() * .3,
          pos.getY() + .84, pos.getZ() + .5 + jaw.getStepZ() * .3, 5, .05, .04, .05, .01);
      server.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .45F, 1.4F);
    }
  }

  private void cancelPreview() {
    if (preview == null) return;
    preview = null;
    selection = -1;
    sync();
  }

  private void sync() {
    setChanged();
    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
  }

  @Override
  protected void saveAdditional(ValueOutput out) {
    super.saveAdditional(out);
    if (!target.isEmpty()) out.store("Target", ItemStack.CODEC, target);
    if (!donor.isEmpty()) out.store("Donor", ItemStack.CODEC, donor);
    out.putLong("PourStart", pourStart);
  }

  @Override
  protected void loadAdditional(ValueInput in) {
    super.loadAdditional(in);
    target = in.read("Target", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    donor = in.read("Donor", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    pourStart = in.getLongOr("PourStart", -1);
    preview = null;
    selection = in.getIntOr("Selection", -1);
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    var tag = saveCustomOnly(registries);
    tag.putInt("Selection", selection);
    return tag;
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  @Override
  public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    if (level instanceof ServerLevel server) {
      var jaw = target;
      var cup = donor;
      target = donor = ItemStack.EMPTY;
      preview = null;
      for (var part : List.of(jaw, cup))
        if (!part.isEmpty())
          Containers.dropItemStack(server, pos.getX() + .5, pos.getY() + .6, pos.getZ() + .5, part);
    }
    super.preRemoveSideEffects(pos, state);
  }
}
