package com.example.examplemod;

import net.minecraft.core.Direction;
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

/** Disposable integrated-server comparison. One native confirmation at a time. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class WashSoundQa {
  private static final boolean ENABLED = Boolean.getBoolean("examplemod.clientVisualQa")
      && "wash_archive".equals(System.getenv("CLIENT_QA_SCOPE")) && "1".equals(System.getenv("WASH_SOUND"));
  private static Take pending;

  @SubscribeEvent
  public static void confirm(PlayerInteractEvent.RightClickBlock e) {
    if (!ENABLED || !(e.getLevel() instanceof ServerLevel level) || e.getHand() != InteractionHand.MAIN_HAND
        || !e.getEntity().isShiftKeyDown() || !e.getItemStack().isEmpty() || !e.getEntity().getOffhandItem().isEmpty()) return;
    int slot = e.getEntity().getInventory().getSelectedSlot() + 1;
    var state = level.getBlockState(e.getPos());
    if ((slot != 1 && slot != 2) || !(state.getBlock() instanceof WorkshopFrameBlock)) return;
    var front = state.getValue(WorkshopBlock.FACING);
    for (var kind : new WorkshopKind[]{WorkshopKind.BATH, WorkshopKind.UNVEILER}) {
      var plan = WorkshopPattern.of(kind, 1);
      for (var cell : plan.cells) {
        if (!WorkshopControls.hasControl(plan, cell) || !WorkshopFrameBlock.matches(state, plan, cell, front)) continue;
        var origin = cell.origin(e.getPos(), front);
        if (WorkshopControls.pick(plan, origin, front, e.getHitVec().getLocation()) != WorkshopPort.PULL
            || !level.hasChunkAt(origin) || !(level.getBlockEntity(origin) instanceof WorkshopBlockEntity be)
            || be.kind() != kind || be.front() != front || be.layout() != 1 || be.design() != plan.buildDesign()
            || !be.formed()) return;
        var p = be.process();
        if (p.phase != WorkshopProcess.IDLE || p.ticks != 0 || p.target.isEmpty() || !p.donor.isEmpty()) return;
        var action = WorkshopTreatments.selected(WorkshopTreatments.options(kind, p.target, p.donor), p.choice);
        if (action == null || action.station() == null) return;
        String operation = switch (action.station()) {
          case RESTORER -> "bluefall";
          case LOCKER -> "lock";
          case UNVEILER -> ComponentWork.locked(p.target).isEmpty() ? "reveal" : "reveal-after-lock";
          default -> null;
        };
        if (operation != null) pending = new Take(be, slot == 2, operation);
        return;
      }
    }
  }

  @SubscribeEvent
  public static void afterTick(ServerTickEvent.Post event) {
    var take = pending;
    if (take == null) return;
    pending = null;
    var be = take.be;
    if (be.isRemoved() || !(be.getLevel() instanceof ServerLevel level) || level.getServer() != event.getServer()
        || !level.hasChunkAt(be.getBlockPos()) || level.getBlockEntity(be.getBlockPos()) != be
        || !be.formed() || be.front() != take.front || be.layout() != 1 || be.design() != take.design) return;
    var p = be.process();
    // A refused preview never starts TREAT. Confirmation mutates this exact stack once.
    if (p.phase != WorkshopProcess.TREAT || p.duration != 50 || p.choice != take.choice
        || p.target != take.target || !p.donor.isEmpty() || p.target.isEmpty()) return;
    if (take.committed == null) {
      if (ComponentWork.state(p.target).getIntOr("Actions", 0) != take.actions + 1
          || UnveilingDesigns.revealAfterLock(be) != take.operation.equals("reveal-after-lock")) return;
      take.committed = p.target.copy();
    } else if (!ItemStack.matches(p.target, take.committed)) return;

    int tick = 50 - p.ticks;
    // The original filming route holds the clock at zero while the camera settles.
    if (tick == 0 && take.last == 0) {
      pending = take;
      return;
    }
    if (tick != take.last + 1) return;
    take.last = tick;
    int contact = take.design == 0 ? 20 : take.choice < 8 ? 22 : 29;
    if (tick < contact) {
      pending = take;
      return;
    }
    var now = new Contact(take, tick);
    if (tick != contact || !now.touching() || new Contact(take, tick - 1).touching()) return;
    var start = Vec3.atBottomCenterOf(be.getBlockPos());
    if (take.restrained) {
      if (take.design == 0)
        level.playSeededSound(null, start.x, start.y + 17/16., start.z,
            SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, .038F, 1.16F, 4096L);
      else {
        var seal = start.relative(take.front.getCounterClockWise(), 1);
        level.playSeededSound(null, seal.x, seal.y + now.die/16., seal.z,
            SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, .046F, 1.08F, 0L);
      }
    }
    ExampleMod.LOGGER.info("WASH_CONTACT {} {} {} {} {}", take.restrained ? "restrained" : "current",
        take.operation, take.choice, tick, level.getGameTime());
  }

  private static final class Take {
    final WorkshopBlockEntity be;
    final boolean restrained;
    final String operation;
    final Direction front;
    final int choice, design, actions;
    final ItemStack target;
    ItemStack committed;
    int last;

    Take(WorkshopBlockEntity be, boolean restrained, String operation) {
      this.be = be;
      this.restrained = restrained;
      this.operation = operation;
      front = be.front();
      design = be.design();
      choice = be.process().choice;
      target = be.process().target;
      actions = ComponentWork.state(target).getIntOr("Actions", 0);
    }
  }

  // Query the same common-side geometry as the current client, with no world or renderer writes.
  private static final class Contact implements WorkshopGeometry {
    final Take take;
    final int tick;
    float die = Float.POSITIVE_INFINITY, wax = Float.NaN;
    boolean wet;

    Contact(Take take, int tick) {
      this.take = take;
      this.tick = tick;
      model(take.be.kind(), 1, false, false, tick, true, take.operation.equals("reveal-after-lock"));
    }

    public int choice() { return take.choice; }
    public int design() { return take.design; }
    public float progress() { return tick/50F; }
    boolean touching() { return take.design == 0 ? wet : Math.abs(die - wax) < .0001F; }

    public void flowToFront(int rgb, float x,float y,float z, float X,float Y,float Z) {
      if (x < 0 && X > 0 && y <= 17 && Y > 17 && z == 0 && Z == 1) wet = true;
    }
    public void box(int rgb, float x,float y,float z, float X,float Y,float Z) {
      // The brass collar has the same footprint as the die just beneath it.
      if (x == 13 && X == 19 && z == -4 && Z == 4) die = Math.min(die, y);
    }
    public void glow(int rgb, float x,float y,float z, float X,float Y,float Z) {
      if (y == 18 && x < 16 && X > 16 && z < 0 && Z > 0) wax = Y;
    }
    public void drum(int rgb, float x,float z,float bottom,float top,float radius) {}
    public void wheel(int rgb, float x,float y,float front,float back,float radius) {}
    public void beam(int rgb, float x,float y,float z, float X,float Y,float Z, float width) {}
  }
}
