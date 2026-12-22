package com.example.examplemod.client;

import com.example.examplemod.WorkshopBlockEntity;
import com.example.examplemod.WorkshopProcess;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Keep an observed Wyrm's valve history while the camera faces away. */
public final class WyrmValves {
  private static final WeakHashMap<WorkshopBlockEntity, WyrmValves> active = new WeakHashMap<>();
  private final ValveClock clock = new ValveClock();
  private long rendered, pending = Long.MIN_VALUE;
  private int phase, remaining, rate;

  private static boolean running(WorkshopBlockEntity be) {
    int phase = be.process().phase;
    return be.layout() == 1 && be.design() == 0
        && (phase == WorkshopProcess.MELT || phase == WorkshopProcess.QUENCH);
  }

  static ValveClock clock(WorkshopBlockEntity be, long now) {
    if (!running(be)) {
      active.remove(be);
      return null;
    }
    var valves = active.computeIfAbsent(be, ignored -> new WyrmValves());
    valves.flush(now);
    valves.rendered = now;
    return valves.clock;
  }

  // Prefer the renderer's fractional sample. Only commit a whole tick once
  // it has passed without rendering. A frozen game clock never runs backward.
  private void flush(long now) {
    if (pending != Long.MIN_VALUE && pending < now)
      clock.observe(phase, remaining, rate, pending, 0);
    pending = Long.MIN_VALUE;
  }

  public static void tick(ClientTickEvent.Post event) {
    if (active.isEmpty()) return;
    var level = Minecraft.getInstance().level;
    active.entrySet().removeIf(entry -> {
      var be = entry.getKey();
      if (level == null || be.getLevel() != level || be.isRemoved() || !be.formed() || !running(be)
          || !level.isLoaded(be.getBlockPos()) || level.getBlockEntity(be.getBlockPos()) != be) return true;
      var valves = entry.getValue();
      long now = level.getGameTime();
      if (now > valves.rendered) {
        valves.flush(now);
        var p = be.process();
        valves.pending = now;
        valves.phase = p.phase;
        valves.remaining = p.ticks;
        valves.rate = p.phase == WorkshopProcess.MELT ? p.heat : p.chill;
      }
      return false;
    });
  }
}
