package com.example.examplemod.client;

import com.example.examplemod.SurfaceLocatorBlock;
import com.example.examplemod.SurfaceLocatorBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A revolving yoke, independent elevation drive and depth-tested mark on one visible grain. */
public final class SurfaceLocatorRenderer
    implements BlockEntityRenderer<SurfaceLocatorBlockEntity, SurfaceLocatorRenderer.State> {
  private record Head(double time, float yaw, float pitch) {}
  private final WeakHashMap<SurfaceLocatorBlockEntity, Head> poses = new WeakHashMap<>();

  public static final class State extends BlockEntityRenderState {
    private SurfaceLocatorBlockEntity.Mark reticle;
    private int lamp;
    private float yaw, pitch;
  }

  public SurfaceLocatorRenderer(BlockEntityRendererProvider.Context context) {}

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public AABB getRenderBoundingBox(SurfaceLocatorBlockEntity be) {
    var box = new AABB(be.getBlockPos());
    return be.mark() == null ? box : box.expandTowards(be.mark().local()).inflate(.25);
  }

  private static float heading(Direction face) {
    return switch (face) {
      case EAST -> -90;
      case SOUTH -> 180;
      case WEST -> 90;
      default -> 0;
    };
  }

  @Override
  public void extractRenderState(SurfaceLocatorBlockEntity be, State state, float partial,
      Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
    BlockEntityRenderer.super.extractRenderState(be, state, partial, camera, breaking);
    double now = (double) be.getLevel().getGameTime() + partial;
    float home = heading(be.getBlockState().getValue(SurfaceLocatorBlock.FACING));
    float yaw = home, pitch = 0;
    state.lamp = 0;
    var mark = be.mark();
    if (mark != null) {
      var v = mark.local().subtract(.5, .625, .5);
      yaw = (float) Math.toDegrees(Math.atan2(-v.x, -v.z));
      pitch = (float) Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z)));
      state.lamp = 0x7cfff2;
    } else if (be.seeking()) {
      yaw += 180 + 28 * (float) Math.sin((now % 60) * Math.PI / 30);
      pitch = 8;
      state.lamp = 0xffb24b;
    }
    var previous = poses.get(be);
    if (be.seeking() && previous == null) previous = new Head(now, home, 0);
    if (previous != null) {
      float f = (float) Math.exp(-.35 * Math.max(0, now - previous.time));
      yaw += f * Mth.wrapDegrees(previous.yaw - yaw);
      pitch += f * (previous.pitch - pitch);
    }
    state.yaw = yaw;
    state.pitch = pitch;
    if (mark == null && !be.seeking() && Math.abs(yaw - home) < .1 && Math.abs(pitch) < .1)
      poses.remove(be);
    else poses.put(be, new Head(now, yaw, pitch));
    // Check the actual viewing camera too. A second player may be behind the sample or a wall.
    state.reticle = mark != null && be.visible(camera, Minecraft.getInstance().getCameraEntity())
        ? mark : null;
  }

  @Override
  public void submit(State state, PoseStack p, SubmitNodeCollector collector, CameraRenderState camera) {
    int light = state.lightCoords, signal = state.lamp;
    p.pushPose();
    p.scale(1/16F, 1/16F, 1/16F);
    p.pushPose();
    p.translate(8, 10, 8);
    p.rotateDegrees(Axis.YP, state.yaw);
    var type = RenderTypes.entitySolid(LabOptics.WHITE);
    collector.submitCustomGeometry(p, type, (pose, out) -> {
      var m = new LabOptics(pose, out, light);
      m.box(0x263541, -4, -6, -3, 4, -5, 3);
      for (float x : new float[]{-3.75F, 3.75F}) {
        m.box(0xd4e3e3, x-.75F, -5, -1.75F, x+.75F, 1.75F, 1.75F);
        float rim = x > 0 ? 4.5F : -5;
        m.box(0xb76540, rim, -1.5F, -1.5F, rim+.5F, 1.5F, 1.5F);
        float cap = x > 0 ? 5 : -5.35F;
        m.box(0x34495b, cap, -.75F, -.75F, cap+.35F, .75F, .75F);
      }
      m.box(0x6d8197, -3, -.75F, -.75F, -2.5F, .75F, .75F);
      m.box(0x6d8197, 2.5F, -.75F, -.75F, 3, .75F, .75F);
    });
    p.rotateDegrees(Axis.XP, state.pitch);
    collector.submitCustomGeometry(p, type, (pose, out) -> {
      var m = new LabOptics(pose, out, light);
      m.box(0x172634, -2.5F, -2, -2.5F, 2.5F, 2, 2.5F);
      m.box(0xe2ece9, -2.5F, 2, -2.5F, 2.5F, 2.5F, 2.5F);
      m.box(0xe2ece9, -2.5F, -2.5F, -2.5F, 2.5F, -2, 2.5F);
      m.box(0xc87543, -2, -2, -3, 2, 2, -2.5F);
      m.box(0x425d72, -1.75F, -1.75F, -4, 1.75F, 1.75F, -3);
      m.box(0x0b1727, -1.5F, -1.5F, -4.25F, 1.5F, 1.5F, -4);
      m.box(0x66b4c3, -1, -1, -4.5F, 1, 1, -4.25F);
      m.box(0x0e3641, -.75F, -.75F, -4.6F, .75F, .75F, -4.5F);
      m.box(0x95aeba, -1.75F, -1.75F, 2.5F, 1.75F, 1.75F, 3);
      m.box(0x263541, -1.5F, -.75F, 3, 1.5F, .75F, 3.25F);
      if (signal != 0) {
        m.glow(signal, -.5F, -.5F, -4.7F, .5F, .5F, -4.6F);
        m.glow(signal, -1.25F, -.4F, 3.25F, 1.25F, .4F, 3.4F);
      }
    });
    p.popPose();
    if (state.reticle != null) {
      var mark = state.reticle;
      var point = mark.local().scale(16);
      p.translate(point.x, point.y, point.z);
      p.rotateDegrees(Axis.YP, heading(mark.face()));
      p.rotateDegrees(Axis.XP, 90 * mark.face().getStepY());
      // Four inward tips meet the corners of the measured face. Their arms stay
      // outside the crosshair and keep the same thickness on enlarged legacy grids.
      float corner = mark.edge() * 8;
      for (int i = 0; i < 4; i++) {
        collector.submitCustomGeometry(p, type, (pose, out) -> {
          var m = new LabOptics(pose, out, light);
          float a = corner-.045F, b = corner+.35F, end = corner+.91F;
          m.panel(0x061327, a, a, -.014F, b, end);
          m.panel(0x061327, b, a, -.014F, end, b);
          m.panel(0x50ffec, a+.08F, a+.08F, -.02F, b-.08F, end-.08F);
          m.panel(0x50ffec, b-.08F, a+.08F, -.02F, end-.08F, b-.08F);
          m.panel(0xf0ffff, a+.08F, a+.08F, -.025F, b-.08F, b-.08F);
        });
        p.rotateDegrees(Axis.ZP, 90);
      }
    }
    p.popPose();
  }
}
