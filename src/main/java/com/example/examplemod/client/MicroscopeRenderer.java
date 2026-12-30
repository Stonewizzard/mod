package com.example.examplemod.client;

import com.example.examplemod.LabPart;
import com.example.examplemod.MicroscopeBlock;
import com.example.examplemod.MicroscopeBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

public final class MicroscopeRenderer
    implements BlockEntityRenderer<MicroscopeBlockEntity, MicroscopeRenderer.State> {
  private final ItemModelResolver resolver;
  private final WeakHashMap<MicroscopeBlockEntity, Focus[]> focus = new WeakHashMap<>();

  private static final class Focus {
    private double start;
    private float from, goal;

    float travel(double now, boolean occupied) {
      float before = position(now);
      float next = occupied ? 1 : 0;
      if (next != goal) {
        start = now;
        from = before;
        goal = next;
      }
      return before;
    }

    private float position(double now) {
      float t = Math.clamp((float) (now-start)/10, 0F, 1F);
      return from + (goal-from) * t*t*(3-2*t);
    }
  }

  public static final class State extends BlockEntityRenderState {
    private int turn;
    private final ItemStackRenderState[] parts = {new ItemStackRenderState(), new ItemStackRenderState()};
    private final float[] drop = new float[2];
    private final int[] quality = new int[2];
  }

  public MicroscopeRenderer(BlockEntityRendererProvider.Context context) {
    resolver = context.itemModelResolver();
  }

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(MicroscopeBlockEntity be, State s, float partial, Vec3 camera,
      ModelFeatureRenderer.CrumblingOverlay breaking) {
    BlockEntityRenderer.super.extractRenderState(be, s, partial, camera, breaking);
    s.turn = switch (be.getBlockState().getValue(MicroscopeBlock.FACING)) {
      case EAST -> -90;
      case SOUTH -> 180;
      case WEST -> 90;
      default -> 0;
    };
    var positions = focus.computeIfAbsent(be, key -> new Focus[]{new Focus(), new Focus()});
    double now = (double) be.getLevel().getGameTime() + partial;
    for (int i = 0; i < 2; i++) {
      var stack = be.part(i);
      resolver.updateForTopItem(s.parts[i], stack, ItemDisplayContext.FIXED, be.getLevel(), null, i);
      s.drop[i] = positions[i].travel(now, !stack.isEmpty());
      s.quality[i] = stack.isEmpty() ? -1 : LabPart.read(stack).current();
    }
  }

  @Override
  public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
    poses.pushPose();
    poses.translate(.5, 0, .5);
    poses.rotateDegrees(Axis.YP, state.turn);
    poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
    poses.translate(-8, 0, -8);
    for (int i = 0; i < 2; i++) {
      float x = i == 0 ? 12 : 4;
      var item = state.parts[i];
      if (!item.isEmpty()) {
        poses.pushPose();
        poses.translate(x, 5.9, 5);
        poses.rotateDegrees(Axis.XP, 75);
        poses.scale(6, 6, 6);
        item.submit(poses, collector, 0xf000f0, OverlayTexture.NO_OVERLAY, 0);
        poses.popPose();
      }
      int color = i == 0 ? 0x6cfff1 : 0xffb04e;
      float travel = state.drop[i];
      int quality = state.quality[i], light = state.lightCoords;
      boolean active = !item.isEmpty();
      collector.submitCustomGeometry(poses, RenderTypes.entitySolid(LabOptics.WHITE), (pose, out) -> {
        var m = new LabOptics(pose, out, light);
        float y = 9.25F - 1.25F * travel;
        m.box(0xabbfc8, x-1.5F, y+.65F, 4.5F, x+1.5F, 11, 7.5F);
        m.box(0x172736, x-1.75F, y, 4.25F, x+1.75F, y+.65F, 7.75F);
        if (active) {
          m.glow(color, x-1.25F, y-.2F, 4.75F, x+1.25F, y, 7.25F);
          if (quality < 0) m.panel(color, x-1, 2.87F, .1F, x+1, 3.13F);
          else for (int k = 0; k < 12; k++) {
            float p = x+2.9F-k*.5F;
            float lit = .035F * Math.clamp(quality-10*k, 0, 10);
            if (lit < .35F) m.panel(0x233749, p-.35F, 2.55F, .1F, p-lit, 3.45F);
            if (lit > 0) m.panel(k < 10 ? color : 0xfff7ca, p-lit, 2.55F, .1F, p, 3.45F);
          }
        }
      });
    }
    poses.popPose();
  }
}
