package com.example.examplemod.pair;

import static com.example.examplemod.pair.Trip.*;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.WorkshopBlockEntity;
import java.io.IOException;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.system.MemoryStack;

/** Optional first-person camera. Movement and all interactions remain in the paired test. */
final class SpindleView {
  private static int left;
  private static boolean ready, recording;
  private static String view = "";

  static void position(Minecraft mc) {
    left = mc.player.getPlainTextName().equals(A) ? 0 : 640;
    if (!SDLVideo.SDL_SetWindowPosition(mc.getWindow().handle(), left, 180))
      throw new IllegalStateException("Could not position the Minecraft window");
  }

  private static void checkWindow(long handle) {
    try (var stack = MemoryStack.stackPush()) {
      var x = stack.mallocInt(1);
      var y = stack.mallocInt(1);
      if (!SDLVideo.SDL_GetWindowPosition(handle, x, y) || x.get(0) != left || y.get(0) != 180
          || !SDLVideo.SDL_GetWindowSizeInPixels(handle, x, y) || x.get(0) != 640 || y.get(0) != 360)
        throw new IllegalStateException("Expected a 640x360 Minecraft window at " + left + ",180");
    }
  }

  static boolean frame(Minecraft mc, String step, boolean acted) throws IOException {
    var p = mc.player;
    String name = p.getPlainTextName();
    // The second boot starts where the clients stood when the frame broke.
    String lane = step.equals("PAUSED") ? "MEND" : step;
    if (!(mc.level.getBlockEntity(BED) instanceof WorkshopBlockEntity bed)
        || !step.equals("ATTACK") && !step.equals("PICKED")
            && (!p.onGround() || p.position().distanceToSqr(stand(lane, name)) > .04)) return recording;

    String phase = step;
    var point = aim(step);
    if (OBSERVE_LOAD && name.equals(B) && (step.equals("EQUIP") || step.equals("LOAD")))
      point = Vec3.atBottomCenterOf(BED).add(0, 1.08, 1.3); // Keep A's right hand and the bed together.
    if (step.equals("PAUSED") || step.equals("MEND") && acted && bed.process().ticks > 0) {
      // Both players watch the work from their own side of the control.
      point = Vec3.atBottomCenterOf(BED).add(0, 1.82, 0);
      if (bed.formed()) phase = STAGE == 1 ? "LIFT" : "WRAP";
      else if (STAGE == 1) phase = "BROKEN";
    } else if (step.equals("ATTACK") && acted) {
      var drops = mc.level.getEntitiesOfClass(ItemEntity.class, AREA,
          e -> e.getItem().is(ExampleMod.ARCHAEOLOGY_DRILL.get()));
      if (drops.size() == 1) {
        phase = "DROP";
        point = drops.getFirst().getBoundingBox().getCenter();
      }
    } else if (step.equals("PICKED")) {
      point = aim("LOAD");
    }
    p.lookAt(EntityAnchorArgument.Anchor.EYES, point);
    if (!ready) {
      checkWindow(mc.getWindow().handle());
      Files.createFile(flag(".window." + name));
      ready = true;
    }
    // The only wait is before the first input of this boot. Never delay an attack or a running repair.
    if (!recording) recording = Files.exists(flag(".recording"));
    if (recording && !phase.equals(view)) {
      view = phase;
      System.out.printf("PAIR_VIEW %s %d%n", phase, System.currentTimeMillis());
    }
    return recording;
  }
}
