package com.example.examplemod;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** A destination, never a cached balance or permission grant. Recheck the live bank on every use. */
public record RunicLink(String dimension, BlockPos pos, String identity) {
  static final String KEY = "examplemod:runic_link";
  public static final RunicLink UNBOUND = new RunicLink("", BlockPos.ZERO, "");
  private static final RunicLink BROKEN = new RunicLink("?", BlockPos.ZERO, "?");
  public static final Codec<RunicLink> CODEC = RecordCodecBuilder.create(instance -> instance.group(
      Codec.STRING.fieldOf("Dimension").forGetter(RunicLink::dimension),
      BlockPos.CODEC.fieldOf("Position").forGetter(RunicLink::pos),
      Codec.STRING.fieldOf("Identity").forGetter(RunicLink::identity)
  ).apply(instance, RunicLink::new));

  public RunicLink {
    pos = pos.immutable();
  }

  /** An item that opts into offhand binding and unbound use of carried XP. */
  public interface Portable {}

  /** Devices own their activation rules and decide which face or slot the player touched. */
  @FunctionalInterface
  public interface Device {
    boolean bind(ServerPlayer player, RunicLink link, BlockHitResult hit);
  }

  public boolean bound() {
    return !equals(UNBOUND);
  }

  public static RunicLink read(ValueInput in) {
    return in.read(KEY, CODEC).orElse(UNBOUND);
  }

  public void write(ValueOutput out) {
    out.store(KEY, CODEC, this);
  }

  public static RunicLink read(CompoundTag root) {
    if (!root.contains(KEY)) return UNBOUND;
    // An unbound item has no seal. A damaged seal must never silently switch wallets.
    return CODEC.parse(NbtOps.INSTANCE, root.getCompoundOrEmpty(KEY)).result()
        .filter(RunicLink::bound).orElse(BROKEN);
  }

  public void write(CompoundTag root) {
    if (bound()) root.put(KEY, CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow());
    else root.remove(KEY);
  }

  public static RunicLink read(ItemStack stack) {
    return read(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag());
  }

  public void write(ItemStack stack) {
    var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    write(data);
    if (data.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
    else stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
  }

  static boolean allowed(ServerPlayer player) {
    return player.isAlive() && !player.isRemoved() && !player.isSpectator() && player.getAbilities().mayBuild
        && player.gameMode.getGameModeForPlayer() != GameType.SPECTATOR;
  }

  static boolean canTouch(ServerPlayer player, BlockPos at) {
    var world = player.level();
    return allowed(player) && player.distanceToSqr(Vec3.atCenterOf(at)) <= 36
        && world.isInWorldBounds(at) && world.getWorldBorder().isWithinBounds(at)
        && world.hasChunkAt(at) && world.mayInteract(player, at);
  }

  public static RunicLink select(ServerPlayer player, BlockPos core) {
    // A clicked outer anvil cell can be two blocks nearer than the core.
    if (player.distanceToSqr(Vec3.atCenterOf(core)) > 64) return UNBOUND;
    var bank = expandedBank(player, core);
    if (bank == null) return UNBOUND;
    return new RunicLink(player.level().dimension().identifier().toString(), core, bank.selectIdentity());
  }

  /** An expanded flag can outlive a neighboring chunk unload. Never form or load a bank remotely. */
  private static AncientAnvilBlockEntity expandedBank(ServerPlayer player, BlockPos core) {
    var world = player.level();
    if (!allowed(player) || !world.isInWorldBounds(core)
        || !world.getWorldBorder().isWithinBounds(core) || !world.hasChunkAt(core)
        || !world.mayInteract(player, core)
        || !(world.getBlockEntity(core) instanceof AncientAnvilBlockEntity bank)
        || bank.isRemoved()) return null;
    var state = bank.getBlockState();
    if (!state.is(AncientAnvilContent.ANVIL.get()) || !state.getValue(AncientAnvilBlock.EXPANDED))
      return null;
    var facing = state.getValue(AncientAnvilBlock.FACING);
    for (var cell : AncientAnvilStructure.OCCUPIED) {
      if (cell.index() == 0) continue;
      var at = cell.at(core, facing);
      if (!world.hasChunkAt(at)
          || !AncientAnvilStructure.belongs(world, at, core, facing, cell.index())
          || !world.getBlockState(at).getValue(AncientAnvilPartBlock.EXPANDED)) return null;
    }
    return bank;
  }

  private AncientAnvilBlockEntity bank(ServerPlayer player) {
    if (identity.isEmpty() || !dimension.equals(player.level().dimension().identifier().toString()))
      return null;
    var bank = expandedBank(player, pos);
    return bank != null && identity.equals(bank.runicIdentity()) ? bank : null;
  }

  boolean canBind(ServerPlayer player, BlockPos device) {
    return !bound() || (pos.distSqr(device) <= 64 * 64 && bank(player) != null);
  }

  public String label() {
    if (!bound()) return "Unbound";
    if (equals(BROKEN)) return "Damaged link";
    return "Anvil " + identity.substring(0, Math.min(4, identity.length()))
        + " (" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")";
  }

  public String status(ServerPlayer player) {
    if (!bound()) return "Unbound";
    var bank = bank(player);
    if (bank == null) return label() + " unavailable • Check access or rebind";
    return label() + " • " + bank.storedExperience() + "/" + bank.experienceCapacity() + " XP";
  }

  private static boolean fits(AncientAnvilBlockEntity bank, int amount, boolean credit) {
    return bank != null && amount > 0 && bank.transferBudget(credit, amount, true) == amount
        && (credit ? bank.insertExperience(amount, true) : bank.extractExperience(amount, true)) == amount;
  }

  public boolean canCredit(ServerPlayer player, int amount) {
    return fits(bank(player), amount, true);
  }

  public boolean canDebit(ServerPlayer player, int amount) {
    return fits(bank(player), amount, false);
  }

  public boolean credit(ServerPlayer player, int amount, Predicate<TransactionContext> effect) {
    return transfer(player, amount, true, effect);
  }

  public boolean debit(ServerPlayer player, int amount, Predicate<TransactionContext> effect) {
    return transfer(player, amount, false, effect);
  }

  /**
   * The effect must stage all reversible work in the supplied transaction. Declining the effect
   * rolls back inventory and bank together. Irreversible feedback belongs after a successful return.
   */
  private boolean transfer(
      ServerPlayer player, int amount, boolean credit, Predicate<TransactionContext> effect) {
    var bank = bank(player);
    if (!fits(bank, amount, credit)) return false;
    try (var tx = Transaction.openRoot()) {
      if (!effect.test(tx) || bank(player) != bank || !fits(bank, amount, credit)) return false;
      // The same journal and per-direction throughput counters serve every liquid XP port.
      bank.experienceJournal.updateSnapshots(tx);
      if (bank.transferBudget(credit, amount, false) != amount) return false;
      var state = bank.transferSnapshot();
      state[0] += credit ? amount : -amount;
      bank.restoreTransfer(state);
      tx.commit();
      return true;
    }
  }

  /** Only an explicitly unbound portable can spend carried points. No mixed-bank payments. */
  public boolean debitPortable(ServerPlayer player, int amount) {
    if (amount <= 0 || !allowed(player)) return false;
    return bound() ? debit(player, amount, tx -> true) : AnvilExperience.spend(player, amount);
  }
}
