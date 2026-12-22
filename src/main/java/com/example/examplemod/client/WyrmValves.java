package com.example.examplemod.client;

import com.example.examplemod.WorkshopBlockEntity;
import com.example.examplemod.WorkshopKind;
import com.example.examplemod.WorkshopProcess;
import java.lang.ref.WeakReference;
import java.util.LinkedHashMap;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Keep an observed Wyrm's valve history while the camera faces away. */
public final class WyrmValves {
  private static final WeakHashMap<WorkshopBlockEntity, WyrmValves> active = new WeakHashMap<>();
  // The client can replace a controller while the server keeps the same cast.
  // Keep no strong reference to a discarded level, chunk or controller.
  private record Splash(Direction front, ValveClock.WetHistory history) {}
  private static final LinkedHashMap<BlockPos, Splash> recent = new LinkedHashMap<>();
  private static WeakReference<Level> world = new WeakReference<>(null);
  private final ValveClock clock = new ValveClock();
  private long rendered, pending = Long.MIN_VALUE;
  private int phase, remaining, rate;

  private static boolean running(WorkshopBlockEntity be) {
    int phase = be.process().phase;
    return be.kind() == WorkshopKind.FOUNDRY && be.layout() == 1 && be.design() == 0
        && (phase == WorkshopProcess.MELT || phase == WorkshopProcess.QUENCH);
  }

  private static void select(Level level) {
    if (world.get() != level || level == null) {
      recent.clear();
      active.clear();
      world = new WeakReference<>(level);
    }
  }

  private static boolean wet(WorkshopBlockEntity be) {
    var p = be.process();
    return be.formed() && running(be) && p.phase == WorkshopProcess.QUENCH
        && p.duration == 80 && p.ticks > 0 && p.ticks <= 44;
  }

  private void remember(WorkshopBlockEntity be, long now) {
    var pos = be.getBlockPos();
    var history = wet(be) ? clock.wetHistory(now) : null;
    if (history == null) {
      recent.remove(pos);
      return;
    }
    recent.putLast(pos, new Splash(be.front(), history));
    if (recent.size() > 64) recent.pollFirstEntry();
  }

  static ValveClock sample(WorkshopBlockEntity be, long now, float partial) {
    select(be.getLevel());
    var pos = be.getBlockPos();
    if (!running(be)) {
      active.remove(be);
      recent.remove(pos);
      return null;
    }
    var valves = active.get(be);
    boolean first = valves == null;
    if (first) {
      valves = new WyrmValves();
      active.put(be, valves);
    }
    valves.flush(be, now);
    valves.rendered = now;
    var p = be.process();
    valves.clock.observe(p.phase, p.ticks, p.phase == WorkshopProcess.MELT ? p.heat : p.chill, now, partial);
    if (first) {
      var past = recent.remove(pos);
      if (past != null && wet(be) && past.front == be.front()) valves.clock.restore(past.history, now);
    }
    valves.remember(be, now);
    return valves.clock;
  }

  // Prefer the renderer's fractional sample. Only commit a whole tick once
  // it has passed without rendering. A frozen game clock never runs backward.
  private void flush(WorkshopBlockEntity be, long now) {
    if (pending != Long.MIN_VALUE && pending < now) {
      clock.observe(phase, remaining, rate, pending, 0);
      remember(be, pending);
    }
    pending = Long.MIN_VALUE;
  }

  public static void tick(ClientTickEvent.Post event) {
    if (active.isEmpty() && recent.isEmpty()) return;
    var level = Minecraft.getInstance().level;
    select(level);
    if (level == null) return;
    recent.entrySet().removeIf(entry -> {
      var past = entry.getValue();
      if (!past.history.current(level.getGameTime())) return true;
      var pos = entry.getKey();
      if (!level.isLoaded(pos)) return false;
      return !(level.getBlockEntity(pos) instanceof WorkshopBlockEntity current)
          || !wet(current) || current.front() != past.front || current.process().ticks > past.history.remaining();
    });
    active.entrySet().removeIf(entry -> {
      var be = entry.getKey();
      if (be.getLevel() != level || be.isRemoved() || !be.formed() || !running(be)
          || !level.isLoaded(be.getBlockPos()) || level.getBlockEntity(be.getBlockPos()) != be) return true;
      var valves = entry.getValue();
      long now = level.getGameTime();
      if (now > valves.rendered) {
        valves.flush(be, now);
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
