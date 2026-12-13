package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.ref.WeakReference;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/** Short-lived, private return stitches. Never infer additional turns or interpolate floor height. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class ThreadTrailRenderer {
  private static final Identifier WHITE =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/effect/anvil_energy.png");
  private static final ContextKey<Frame> TRAIL =
      new ContextKey<>(Identifier.fromNamespaceAndPath(ExampleMod.MODID, "thread_stitches"));
  private static final String[] TIP = {
      "   ##   ", "  #++#  ", " #+**+# ", "#+*##*+#", "#*#  #*#", " #    # "
  };
  private record Frame(List<Vec3> points, int chase) {}
  private record Trail(WeakReference<Player> owner, WeakReference<Level> world,
                       List<Vec3> points, long start, int lifetime) {}
  private static Trail trail;

  static boolean showing() {
    return trail != null;
  }

  public static void receive(Player player, List<Vec3> points, int lifetime) {
    if (player != Minecraft.getInstance().player) return;
    trail = points.size() < 2 || points.size() > 13 || lifetime <= 0 ? null
        : new Trail(new WeakReference<>(player), new WeakReference<>(player.level()),
            List.copyOf(points), player.level().getGameTime(), Math.min(lifetime, 7));
  }

  @SubscribeEvent
  public static void extract(ExtractLevelRenderStateEvent event) {
    if (trail == null) return;
    var owner = trail.owner.get();
    long now = event.getLevel().getGameTime();
    if (owner == null || owner != Minecraft.getInstance().player || !owner.isAlive()
        || owner.isSpectator() || trail.world.get() != event.getLevel()
        || owner.level() != event.getLevel() || now < trail.start || now - trail.start >= trail.lifetime) {
      trail = null;
      return;
    }
    event.getRenderState().setRenderData(TRAIL, new Frame(trail.points, (int) (now / 2 % 12)));
  }

  @SubscribeEvent
  public static void submit(SubmitCustomGeometryEvent event) {
    var level = event.getLevelRenderState();
    var frame = level.getRenderData(TRAIL);
    if (frame == null) return;
    var camera = level.cameraRenderState.pos;
    event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), RenderTypes.entitySolid(WHITE),
        (pose, out) -> draw(frame, camera, pose, out));
  }

  private static void draw(Frame frame, Vec3 camera, PoseStack.Pose pose, VertexConsumer out) {
    double prevX = 0, prevZ = 0;
    var points = frame.points;
    for (int i = 0; i + 1 < points.size(); i++) {
      var a = points.get(i);
      var b = points.get(i + 1);
      double dx = b.x - a.x, dz = b.z - a.z;
      double length = Math.hypot(dx, dz);
      if (!(length > 0 && length <= 1.42) || Math.abs(b.y - a.y) > 1) break;
      var seam = new Seam(a.subtract(camera), dx / length, dz / length, pose, out);
      boolean tip = i % 3 == 0 || dx != prevX || dz != prevZ;
      if (tip) seam.chevron();
      prevX = dx;
      prevZ = dz;
      // Evenly spaced pairs on each half of a step, ending before the tread edge.
      double stride = 4 * length;
      for (int j = tip ? 1 : 0; j < 4; j++) {
        double y = j < 2 ? 0 : b.y - a.y;
        double u = (j + .5) * stride;
        int pulse = (4 * i + j + 12 - frame.chase) % 12;
        seam.quad(-1.3, 1.3, u - 1.85, u + 1.85, y + .009, 0x112633);
        seam.quad(-.84, .84, u - 1.45, u + 1.45, y + .013,
            pulse == 0 ? 0xd7fff2 : pulse == 11 ? 0x78ffe4 : 0x2fe3c7);
      }
    }
  }

  // u runs along the outgoing step, r across it. Both are in native sixteenths.
  private record Seam(Vec3 at, double dx, double dz, PoseStack.Pose pose, VertexConsumer out) {
    void chevron() {
      for (int row = 0; row < TIP.length; row++) {
        String line = TIP[row];
        for (int x = 0; x < line.length(); x++) {
          char pixel = line.charAt(x);
          if (pixel == ' ') continue;
          int color = pixel == '#' ? 0x412623 : pixel == '+' ? 0xffefa4 : 0xffaf2d;
          quad(x - 4, x - 3, 3 - row, 4 - row, .018, color);
        }
      }
    }

    void quad(double left, double right, double from, double to, double y, int color) {
      vertex(left, from, y, color);
      vertex(right, from, y, color);
      vertex(right, to, y, color);
      vertex(left, to, y, color);
    }

    void vertex(double r, double u, double y, int color) {
      out.addVertex(pose, (float) (at.x + (u * dx - r * dz) / 16),
          (float) (at.y + y), (float) (at.z + (u * dz + r * dx) / 16))
          .setColor(0xff000000 | color).setUv(.5F, .5F).setOverlay(OverlayTexture.NO_OVERLAY)
          .setLight(0xf000f0).setNormal(pose, 0, 1, 0);
    }
  }

  private ThreadTrailRenderer() {}
}
