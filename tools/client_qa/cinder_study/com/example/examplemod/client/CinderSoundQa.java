package com.example.examplemod.client;

import com.example.examplemod.CinderstampMotion;
import com.example.examplemod.ExampleMod;
import com.example.examplemod.WorkshopBlockEntity;
import com.example.examplemod.WorkshopKind;
import com.example.examplemod.WorkshopProcess;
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

/** Disposable integrated-server listener for the three front-view comparison takes. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class CinderSoundQa {
  private static WorkshopBlockEntity forge;
  private static int slot, next;
  private static ItemStack target, donor;

  @SubscribeEvent
  public static void load(PlayerInteractEvent.RightClickBlock event) {
    if (!Boolean.getBoolean("examplemod.clientVisualQa") || !"cinder_sound".equals(System.getenv("CLIENT_QA_SCOPE"))
        || !(event.getLevel() instanceof ServerLevel level) || event.getHand() != InteractionHand.MAIN_HAND
        || event.getItemStack().isEmpty()
        || !(level.getBlockEntity(event.getPos()) instanceof WorkshopBlockEntity be)
        || be.kind() != WorkshopKind.TRANSFER || be.layout() != 1 || be.design() != 0
        || !be.formed() || !be.process().target.isEmpty()) return;
    int selected = event.getEntity().getInventory().getSelectedSlot() + 1;
    if (selected != 1 && selected != 3 && selected != 5) return;
    forge = be;
    slot = selected;
    next = 29;
  }

  @SubscribeEvent
  public static void afterTick(ServerTickEvent.Post event) {
    var be = forge;
    if (be == null || be.isRemoved() || !(be.getLevel() instanceof ServerLevel level)
        || level.getServer() != event.getServer() || !be.formed()) return;
    var p = be.process();
    if (p.phase != WorkshopProcess.TREAT || p.duration != 50 || p.choice != 0
        || p.duration - p.ticks != next || p.target.isEmpty() || p.donor.isEmpty()) return;

    // Accept only first contact, never a subsequent tick of dwell or a falling edge.
    int t = next;
    var pose = CinderstampMotion.sample(t / 50F, 0);
    float top = pose.targetY() + pose.targetSize() / 32;
    if (Math.abs(pose.dieY() - top) > .0001F || CinderstampMotion.sample((t - 1) / 50F, 0).dieY() <= top)
      return;
    if (slot == 1 && t == 29) {
      target = p.target.copy();
      donor = p.donor.copy();
    }
    if (target == null || !ItemStack.matches(target, p.target) || !ItemStack.matches(donor, p.donor)) return;
    boolean first = t == 29;
    if (first) next = 38;
    else forge = null;

    if (slot != 1) {
      boolean light = slot == 3;
      var sound = light ? SoundEvents.HEAVY_CORE_PLACE : SoundEvents.ANVIL_LAND;
      float volume = light ? (first ? .14F : .17F) : (first ? .12F : .15F);
      float pitch = light ? (first ? 1.10F : .96F) : (first ? 1.04F : .88F);
      var point = Vec3.atBottomCenterOf(be.getBlockPos()).relative(be.front().getOpposite(), pose.targetZ() / 16);
      level.playSeededSound(null, point.x, point.y + top / 16, point.z, sound,
          SoundSource.BLOCKS, volume, pitch, first ? 4096L : 6144L);
    }
    System.out.println("CINDER_CONTACT " + slot + " " + t + " " + level.getGameTime());
  }
}
