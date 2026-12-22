package com.example.examplemod;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Optional integrated-server sound study. Neither the preview nor the operation is invoked here. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class MoonSoundQa {
  private static final long[] SEEDS = {0L, 13L, 3L};
  private static WorkshopBlockEntity still;
  private static ItemStack original;
  private static int slot, next;

  @SubscribeEvent
  public static void pull(PlayerInteractEvent.RightClickBlock event) {
    if (!Boolean.getBoolean("examplemod.clientVisualQa") || !"moon_sound".equals(System.getenv("CLIENT_QA_SCOPE"))
        || !(event.getLevel() instanceof ServerLevel level) || event.getHand() != InteractionHand.MAIN_HAND
        || !event.getEntity().isShiftKeyDown() || !event.getItemStack().isEmpty()) return;
    var state = level.getBlockState(event.getPos());
    if (!(state.getBlock() instanceof WorkshopFrameBlock)) return;
    var front = state.getValue(WorkshopBlock.FACING);
    var plan = WorkshopPattern.of(WorkshopKind.STILL, 1);
    for (var cell : plan.cells) {
      if (WorkshopFrameBlock.pressPort(cell) != WorkshopPort.PULL
          || !WorkshopFrameBlock.matches(state, plan, cell, front)) continue;
      var origin = cell.origin(event.getPos(), front);
      if (!level.hasChunkAt(origin) || !(level.getBlockEntity(origin) instanceof WorkshopBlockEntity be)
          || be.kind() != WorkshopKind.STILL || be.layout() != 1 || be.design() != 2 || !be.formed()) return;
      var p = be.process();
      int selected = event.getEntity().getInventory().getSelectedSlot() + 1;
      if ((selected != 6 && selected != 2) || p.phase != WorkshopProcess.IDLE || p.choice != 0
          || p.target.isEmpty() || !p.donor.isEmpty() || p.fluid != 3 || p.infusionCost() != 3) return;
      if (selected == 6) original = p.target.copy();
      if (original == null || !ItemStack.matches(original, p.target)) return;
      still = be;
      slot = selected;
      next = 0;
      return;
    }
  }

  @SubscribeEvent
  public static void afterTick(ServerTickEvent.Post event) {
    var be = still;
    if (be == null || be.isRemoved() || !(be.getLevel() instanceof ServerLevel level)
        || level.getServer() != event.getServer() || !be.formed()) return;
    var p = be.process();
    if (p.phase != WorkshopProcess.INFUSE || p.duration != 60 || p.choice != 0
        || p.fluid != 3 || !ItemStack.matches(original, p.target)) return;

    int tick = p.duration - p.ticks;
    var pose = MoonfallMotion.sample(p.phase, tick / (float)p.duration, p.fluid, p.infusionCost());
    // Distinguish each full recoil and water ring from the preceding two ticks of absorption.
    if (pose.units() != SEEDS.length || pose.age(next) != MoonfallMotion.FALL_END || pose.impact() != 1) return;
    if (slot == 2) {
      var point = Vec3.atBottomCenterOf(be.getBlockPos()).relative(be.front().getOpposite(), pose.targetZ() / 16);
      level.playSeededSound(null, point.x, point.y + pose.targetY() / 16, point.z,
          SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.BLOCKS, .45F, 1.2F, SEEDS[next]);
    }
    ExampleMod.LOGGER.info("MOON_CONTACT {} {} {}", slot, tick, level.getGameTime());
    if (++next == pose.units()) still = null;
  }
}
