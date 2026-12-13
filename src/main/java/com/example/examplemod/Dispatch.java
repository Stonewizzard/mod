package com.example.examplemod;

import static com.example.examplemod.DispatchContent.*;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** A single explicit barrel-to-barrel operation. No ticking, pipes, menus or global scans. */
final class Dispatch {
  private Dispatch() {}

  static void click(PlayerInteractEvent.RightClickBlock event) {
    if (event.getHand() != InteractionHand.MAIN_HAND || event.getUseBlock().isFalse()
        || event.getUseItem().isFalse()) return;
    var held = event.getItemStack();
    if (!held.is(STYLUS.get()) && !(held.getItem() instanceof LinkingRodItem)) return;
    var level = event.getLevel();
    if (!level.hasChunkAt(event.getPos()) || !level.getBlockState(event.getPos()).is(Blocks.BARREL))
      return;
    event.setCanceled(true);
    event.setCancellationResult(InteractionResult.SUCCESS);
    if (!(event.getEntity() instanceof ServerPlayer player)) return;
    var hit = event.getHitVec();
    var source = accessible(player, hit.getBlockPos());
    if (source == null) {
      AnvilWork.message(player, "Open the barrel first or check access");
      return;
    }
    var face = select(source, hit);
    if (face == null) {
      AnvilWork.message(player, "Aim at the face center or the middle of a marked rim");
      return;
    }
    if (held.is(STYLUS.get())) {
      AnvilWork.message(player, tap(player, source, face));
    } else if (etched(source, face)) {
      LinkingRodItem.bind(player, held, hit, (operator, bank, target) -> {
        if (accessible(operator, target.getBlockPos()) != source || !etched(source, face)) return false;
        change(source, face, bank);
        return true;
      });
    } else {
      AnvilWork.message(player, "Etch this face with a Dispatch Stylus first");
    }
  }

  // Vanilla comparator updates can look two cells beyond a changed barrel. Check the halo
  // before even touching the inventory. Unopened loot containers must never roll on a failed tap.
  private static BarrelBlockEntity accessible(ServerPlayer player, BlockPos pos) {
    ServerLevel level = player.level();
    if (!RunicLink.canTouch(player, pos)) return null;
    for (var side : Direction.Plane.HORIZONTAL)
      if (!level.hasChunkAt(pos.relative(side, 2))) return null;
    if (level.getBlockState(pos).is(Blocks.BARREL)
        && level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel && !barrel.isRemoved()
        && barrel.getLootTable() == null && barrel.canOpen(player)) return barrel;
    return null;
  }

  // Project the hit onto the four edges of the exposed face. Only the middle half of an
  // edge is selectable, so two perpendicular marks can never compete for a corner.
  static Direction select(BarrelBlockEntity source, BlockHitResult hit) {
    var front = hit.getDirection();
    Vec3 local = hit.getLocation().subtract(Vec3.atCenterOf(source.getBlockPos()));
    Direction edge = null;
    int near = 0;
    for (var side : Direction.values()) {
      if (side.getAxis() == front.getAxis()) continue;
      double d = local.x * side.getStepX() + local.y * side.getStepY() + local.z * side.getStepZ();
      if (d > .25) near++;
      if (d >= 5.0 / 16) edge = side;
    }
    if (edge == null) return front;
    return near == 1 && etched(source, edge) ? edge : null;
  }

  private static String tap(ServerPlayer player, BarrelBlockEntity source, Direction face) {
    var link = link(source, face);
    String side = face.getSerializedName().toUpperCase(Locale.ROOT);
    if (player.isShiftKeyDown()) {
      if (link == null) return side + " • No Dispatch mark";
      change(source, face, null);
      clickSound(player.level(), source.getBlockPos(), .7F);
      return side + " • Dispatch erased";
    }
    int cost = RunicCosts.dispatch();
    if (link == null) {
      change(source, face, RunicLink.UNBOUND);
      clickSound(player.level(), source.getBlockPos(), 1.35F);
      return side + " • Etched • Bind a bank with the rod • " + cost + " XP per item";
    }
    if (!link.bound()) return side + " • Bind an Ancient Anvil first • " + cost + " XP per item";

    var target = accessible(player, source.getBlockPos().relative(face));
    if (target == null) return side + " • Needs an accessible barrel • " + link.status(player);
    if (source.isEmpty()) return side + " • Nothing to send • " + link.status(player);
    if (!link.canDebit(player, cost))
      return side + " • Need " + cost + " XP • " + link.status(player);

    boolean sent = link.debit(player, cost, tx ->
        accessible(player, source.getBlockPos()) == source
        && accessible(player, target.getBlockPos()) == target
        && link(source, face) == link && transfer(source, target, tx));
    if (!sent) return side + " • No room for these items • No XP spent";
    var pos = target.getBlockPos();
    clickSound(player.level(), pos, 1.7F);
    player.level().sendParticles(ParticleTypes.ENCHANT, pos.getX() + .5, pos.getY() + 1.03,
        pos.getZ() + .5, 8, .16, .05, .16, .02);
    return side + " • Sent one • −" + cost + " XP • " + link.status(player);
  }

  static boolean transfer(BarrelBlockEntity source, BarrelBlockEntity target, TransactionContext tx) {
    if (source == target) return false;
    var from = VanillaContainerWrapper.of(source);
    var to = VanillaContainerWrapper.of(target);
    for (int slot = 0; slot < from.size(); slot++) {
      var item = from.getResource(slot);
      if (item.isEmpty() || to.insert(item, 1, tx) == 0) continue;
      // Both edits and the XP payment roll back if removal fails.
      return from.extract(slot, item, 1, tx) == 1;
    }
    return false;
  }

  private static void clickSound(ServerLevel level, BlockPos pos, float pitch) {
    level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .55F, pitch);
  }
}
