package com.example.examplemod.pair;

import static com.example.examplemod.pair.BellTrip.*;

import com.example.examplemod.*;
import com.example.examplemod.client.WorkshopRenderer;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** Read-only observers for the optional late-return trial. No world, pose or sound overrides. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class BellArrival {
  private static WorkshopBlockEntity before;
  private static boolean gone, absentFrame, returned;
  private static boolean located, restored, meshed;
  private static int remaining, lastAway = -1;
  private static BellMotion swing;

  private static void require(boolean ok, String why) {
    if (!ok) throw new IllegalStateException("BELL_LATE_FAIL " + why);
  }

  // Read the immutable frame the production renderer actually extracted, including interpolation.
  private static Field field(Class<?> type, String name) {
    try {
      var f = type.getDeclaredField(name);
      f.setAccessible(true);
      return f;
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("Missing Bell render probe " + name, e);
    }
  }

  private static final class Probe {
    static final Field FRAME = field(WorkshopRenderer.State.class, "frame");
    static final Field PROGRESS = field(FRAME.getType(), "progress");

    static float progress(WorkshopRenderer.State state) {
      try {
        return PROGRESS.getFloat(FRAME.get(state));
      } catch (IllegalAccessException e) {
        throw new IllegalStateException("Could not read Bell pose", e);
      }
    }
  }

  static boolean home() {
    return returned;
  }

  @SubscribeEvent
  public static void loaded(ChunkEvent.Load e) {
    if (LATE && gone && e.getChunk().getPos().x() == 0 && e.getChunk().getPos().z() == 0)
      System.out.println("BELL_CACHE " + System.currentTimeMillis());
  }

  private static void trace(WorkshopBlockEntity bell) {
    var mc = Minecraft.getInstance();
    if (!located) {
      located = true;
      int view = mc.options.getEffectiveRenderDistance();
      require(view == (SHORT ? 2 : 3), "Unexpected effective view distance " + view);
      System.out.printf("BELL_JOURNEY view=%d blocks=%d%n", view, SHORT ? 66 : 80);
      System.out.printf("BELL_AT_HOME %d fade=%s priority=%s%n", System.currentTimeMillis(),
          mc.options.chunkSectionFadeInTime().get(), mc.options.prioritizeChunkUpdates().get());
    }
    if (bell == null) return;
    if (!restored) {
      restored = true;
      System.out.printf("BELL_CONTROLLER %d %d %b%n", System.currentTimeMillis(),
          168 - bell.process().ticks, before != bell);
    }
    if (!meshed) {
      for (var section : mc.levelRenderer.visibleSections()) {
        if (!section.getSectionMesh().getRenderableBlockEntities().contains(bell)) continue;
        meshed = true;
        long fade = Util.toMillis(mc.options.chunkSectionFadeInTime().get());
        System.out.printf("BELL_MESH %d %s%n", System.currentTimeMillis(), section.getVisibility(Util.getMillis(), fade));
        break;
      }
    }
  }

  static boolean observe(ExtractLevelRenderStateEvent e, WorkshopBlockEntity bell) {
    var player = Minecraft.getInstance().player;
    if (!player.getPlainTextName().equals(B)) return true;
    absentFrame = false;
    swing = null;
    var level = e.getLevel();
    var chunks = level.getChunkSource();
    var state = e.getRenderState().blockEntityRenderStates.stream()
        .filter(s -> BED.equals(s.blockPos)).findFirst().orElse(null);
    if (player.position().distanceToSqr(away()) < .000001) {
      require(!returned && before != null, "Wrong departure order");
      // ClientLevel.hasChunk always returns true. Inspect the real cache without loading.
      if (APPROACH) {
        require(chunks.getChunkNow(0, 0) != null && bell == before && bell.formed()
            && bell.process().phase == WorkshopProcess.TREAT, "Lost the live controller upstairs");
        absentFrame = player.onGround() && state == null;
        // Only server updates change this countdown. Record distinct snapshots while offscreen.
        int elapsed = 168 - bell.process().ticks;
        if (gone && elapsed != lastAway) {
          lastAway = elapsed;
          System.out.printf("BELL_TRACKED %d %d%n", System.currentTimeMillis(), elapsed);
        }
      } else {
        absentFrame = player.onGround() && chunks.getChunkNow(SHORT ? 4 : 5, 0) != null
            && chunks.getChunkNow(0, 0) == null && bell == null && state == null;
      }
      require(!gone || absentFrame, "Controller reappeared while out of range");
      return false;
    }
    if (!gone) {
      if (bell != null) before = bell;
      return true;
    }
    if (!returned) trace(bell);
    if (bell == null || state == null) {
      require(!returned, "Lost the restored Bell");
      return false;
    }
    require((before == bell) == APPROACH && chunks.getChunkNow(0, 0) != null && bell.formed()
        && player.position().distanceToSqr(stand(B)) < .000001, "Unexpected in-range controller");
    var p = bell.process();
    if (p.phase == WorkshopProcess.TREAT) {
      remaining = p.ticks;
      int elapsed = 168 - remaining;
      float progress = Probe.progress((WorkshopRenderer.State) state);
      float drawn = progress * 168;
      // With no chunk resend the last two-tick sync may precede the missed strike by one tick.
      require(elapsed >= RETURN_AT - (APPROACH ? 1 : 0) && p.duration == 168 && drawn >= elapsed - .001F
          && drawn <= elapsed + 2.001F, "Stale swing at " + drawn);
      swing = BellMotion.sample(progress);
    } else require(returned, "Returned after the ring");
    return true;
  }

  // Acknowledge only a presented frame. The server continues at 20 Hz with no waiting.
  static void presented(int number) throws IOException {
    if (absentFrame && !gone) {
      gone = true;
      System.out.println("BELL_GONE " + System.currentTimeMillis());
      Files.createFile(flag(".gone"));
    }
    if (swing == null) return;
    System.out.printf("BELL_SWING %d %d %d %s %s %s%n", number, System.currentTimeMillis(), remaining,
        swing.time() * 20, swing.angle(), swing.relative());
    swing = null;
    if (!returned) {
      returned = true;
      Files.createFile(flag(".back"));
    }
  }

  @SubscribeEvent
  public static void receive(PlayLevelSoundEvent.AtPosition e) {
    if (!LATE || e.getSound() == null || e.getSound().value() != SoundEvents.BELL_BLOCK) return;
    var mc = Minecraft.getInstance();
    require(e.getLevel() == mc.level && e.getSource() == SoundSource.BLOCKS && !e.isCanceled()
        && e.getPosition().equals(Vec3.atCenterOf(BED.above(2)))
        && mc.player.position().distanceToSqr(stand(mc.player.getPlainTextName())) < .000001
        && (mc.player.getPlainTextName().equals(A) || gone), "Out-of-order Bell delivery");
    var bell = (WorkshopBlockEntity) mc.level.getBlockEntity(BED);
    require(bell != null && (before == null || (bell == before) == APPROACH)
        && bell.process().phase == WorkshopProcess.TREAT,
        "Strike without current active Bell");
    System.out.printf("BELL_RECEIVE %d %d %s %s%n", System.currentTimeMillis(),
        168 - bell.process().ticks, e.getNewVolume(), e.getNewPitch());
  }

  // The sound-thread callback follows the native channel.play() call. No game-thread reads here.
  @SubscribeEvent
  public static void start(PlaySoundSourceEvent e) {
    if (!LATE || !e.getSound().getIdentifier().equals(SoundEvents.BELL_BLOCK.location())) return;
    System.out.println("BELL_START " + System.currentTimeMillis());
  }
}
