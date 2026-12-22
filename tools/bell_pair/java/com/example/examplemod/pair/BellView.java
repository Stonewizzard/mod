package com.example.examplemod.pair;

import static com.example.examplemod.pair.BellTrip.*;

import java.io.IOException;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.system.MemoryStack;

/** The two first-person windows share one desktop. Only the gaze changes after setup. */
final class BellView {
  private static int left, turn;
  private static Vec3 from, point, to;
  private static boolean ready;

  static void position(Minecraft mc) {
    left = mc.player.getPlainTextName().equals(A) ? 0 : 640;
    if (!SDLVideo.SDL_SetWindowPosition(mc.getWindow().handle(), left, 180))
      throw new IllegalStateException("Could not position the Minecraft window");
  }

  static boolean recording(Minecraft mc) throws IOException {
    if (!RECORD) return true;
    if (!ready) {
      long handle = mc.getWindow().handle();
      try (var stack = MemoryStack.stackPush()) {
        var x = stack.mallocInt(1);
        var y = stack.mallocInt(1);
        if (!SDLVideo.SDL_GetWindowPosition(handle, x, y) || x.get(0) != left || y.get(0) != 180
            || !SDLVideo.SDL_GetWindowSizeInPixels(handle, x, y) || x.get(0) != 640 || y.get(0) != 360)
          throw new IllegalStateException("Expected a 640x360 Minecraft window at " + left + ",180");
      }
      Files.createFile(flag(".window." + mc.player.getPlainTextName()));
      ready = true;
    }
    return Files.exists(flag(".recording"));
  }

  // Leave a tick at the final angle for Minecraft's own crosshair raycast and player sync.
  static boolean look(Minecraft mc, String view, boolean showHud) {
    if (mc.gui.hud.isHidden() == showHud) mc.gui.hud.toggle();
    var target = aim(view);
    if (!target.equals(to)) {
      from = point == null ? target : point;
      to = target;
      turn = 0;
    }
    double t = Math.min(1, ++turn / 6.0);
    point = from.lerp(to, t*t*(3 - 2*t));
    mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, point);
    return turn > 6;
  }
}
