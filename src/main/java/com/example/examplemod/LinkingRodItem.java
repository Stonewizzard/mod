package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** The rod carries a destination, never points. A cleared rod disconnects the touched device. */
public final class LinkingRodItem extends Item {
  public LinkingRodItem(Properties properties) {
    super(properties);
  }

  @Override
  public Component getName(ItemStack stack) {
    var selected = RunicLink.read(stack);
    return selected.bound()
        ? super.getName(stack).copy().append(" • " + selected.label())
        : super.getName(stack);
  }

  private static boolean holding(ServerPlayer player, ItemStack rod) {
    return player.getMainHandItem() == rod && rod.getCount() == 1
        && rod.getItem() instanceof LinkingRodItem && RunicLink.allowed(player);
  }

  /** Called from the normal anvil work path for both the center and its owned cells. */
  static void select(ServerPlayer player, ItemStack rod, BlockPos core) {
    if (!holding(player, rod)) return;
    var link = RunicLink.select(player, core);
    if (!link.bound()) {
      AnvilWork.message(player, "Anvil unavailable • Previous selection kept");
      return;
    }
    link.write(rod);
    confirm(player, link, link.status(player));
  }

  /** Also used by marks on ordinary blocks before those blocks open their own menus. */
  public static boolean bind(
      ServerPlayer player, ItemStack rod, BlockHitResult hit, RunicLink.Device device) {
    var at = hit.getBlockPos();
    if (!holding(player, rod) || player.isShiftKeyDown() || !RunicLink.canTouch(player, at))
      return false;
    var link = RunicLink.read(rod);
    if (!link.canBind(player, at)) {
      AnvilWork.message(player, "Anvil unavailable • Bind within 64 blocks of a loaded anvil");
      return false;
    }
    if (!device.bind(player, link, hit)) return false;
    confirm(player, link, link.bound() ? link.status(player) : "Device unlinked");
    return true;
  }

  @Override
  public InteractionResult useOn(UseOnContext context) {
    var level = context.getLevel();
    var at = context.getClickedPos();
    if (context.getHand() != InteractionHand.MAIN_HAND || !level.hasChunkAt(at))
      return InteractionResult.FAIL;
    if (!(level.getBlockEntity(at) instanceof RunicLink.Device device)) {
      // Do not fall through to the air gesture while targeting a block.
      return InteractionResult.FAIL;
    }
    if (context.getPlayer() instanceof ServerPlayer player) {
      var hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), at, false);
      bind(player, context.getItemInHand(), hit, device);
    }
    return InteractionResult.SUCCESS;
  }

  @Override
  public InteractionResult use(Level level, Player user, InteractionHand hand) {
    if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
    if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
    var rod = player.getMainHandItem();
    if (!holding(player, rod)) return InteractionResult.FAIL;
    var item = player.getOffhandItem();
    var link = RunicLink.read(rod);
    if (player.isShiftKeyDown()) {
      if (item.isEmpty()) {
        RunicLink.UNBOUND.write(rod);
        confirm(player, RunicLink.UNBOUND, "Rod cleared • Touch a device to unlink it");
      } else {
        AnvilWork.message(player, "Empty your offhand before clearing the rod");
      }
    } else if (item.getItem() instanceof RunicLink.Portable && item.getCount() == 1) {
      if (!link.canBind(player, player.blockPosition())) {
        AnvilWork.message(player, "Anvil unavailable • Bind within 64 blocks of a loaded anvil");
        return InteractionResult.SUCCESS;
      }
      link.write(item);
      String source = link.bound() ? link.status(player) : "Unlinked • Carried XP";
      confirm(player, link, source + " • Trail costs " + RunicCosts.trail() + " XP");
    } else {
      AnvilWork.message(player, link.bound()
          ? link.status(player) + " • Sneak in air to clear"
          : "Touch an Ancient Anvil to select its bank");
    }
    return InteractionResult.SUCCESS;
  }

  private static void confirm(ServerPlayer player, RunicLink link, String message) {
    player.containerMenu.broadcastChanges();
    player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
        SoundSource.PLAYERS, .5F, link.bound() ? 1.3F : .7F);
    AnvilWork.message(player, message);
  }
}
