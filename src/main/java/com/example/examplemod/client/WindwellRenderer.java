package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.WindwellBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Inward vent shutters and a preview of the selected ascent. The server alone moves the rider. */
public final class WindwellRenderer
    implements BlockEntityRenderer<WindwellBlockEntity, WindwellRenderer.State> {
  private static final Identifier WHITE =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/effect/anvil_energy.png");

  public static final class State extends BlockEntityRenderState {
    private boolean ready;
    private int rise, heading;
    private float age;
  }

  public WindwellRenderer(BlockEntityRendererProvider.Context context) {}

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public AABB getRenderBoundingBox(WindwellBlockEntity well) {
    var pos = well.getBlockPos();
    int x = pos.getX(), y = pos.getY(), z = pos.getZ();
    return new AABB(x - 1, y, z - 1, x + 2, y + 10, z + 2);
  }

  @Override
  public void extractRenderState(
      WindwellBlockEntity well, State state, float partial, Vec3 camera,
      ModelFeatureRenderer.CrumblingOverlay breaking) {
    BlockEntityRenderer.super.extractRenderState(well, state, partial, camera, breaking);
    state.ready = well.ready();
    state.age = 0;
    state.rise = 0;
    var level = well.getLevel();
    if (!state.ready || !well.active() || level == null) return;
    var start = well.getBlockPos();
    var landing = well.landing();
    int dx = landing.getX() - start.getX(), dz = landing.getZ() - start.getZ();
    int rise = landing.getY() - start.getY();
    if (Math.abs(dx) + Math.abs(dz) != 1 || rise < 1 || rise > 8 || !level.hasChunkAt(landing))
      return;
    if (!level.getBlockState(landing).isSolidRender()) return;
    // Suppress the telegraph even between an obstruction arriving and the stop packet.
    for (int i = 1; i <= rise + 2; i++) {
      var at = start.above(i);
      if (!level.getBlockState(at).isAir()) return;
    }
    for (int i = 1; i <= 2; i++) {
      var at = landing.above(i);
      if (!level.getBlockState(at).isAir()) return;
    }
    state.age = well.ticks() + partial;
    state.rise = rise * 16;
    state.heading = dx > 0 ? 90 : dx < 0 ? -90 : dz < 0 ? 180 : 0;
  }

  @Override
  public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
    if (!state.ready) return;
    float age = state.age;
    int rise = state.rise;

    // Origin at the center of the well's top. Each local vent is the one to the south,
    // facing north. Rotate the same two shutter pairs to line up with its three peers.
    poses.pushPose();
    poses.translate(.5, 1, .5);
    poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
    for (int i = 0; i < 4; i++) {
      collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE),
          (pose, out) -> shutters(pose, out, age));
      poses.rotateDegrees(Axis.YP, 90);
    }
    if (rise > 0) {
      poses.rotateDegrees(Axis.YP, state.heading);
      collector.submitCustomGeometry(poses, RenderTypes.entityTranslucent(WHITE),
          (pose, out) -> updraft(pose, out, age, rise));
    }
    poses.popPose();
  }

  private static void shutters(PoseStack.Pose p, VertexConsumer out, float age) {
    float opened = smooth(age / 6) * (1 - smooth((age - 36) / 4));
    for (int x = -7; x <= 3; x += 10) {
      // The bronze skin slides into the lip and exposes a bright blue opening below.
      tile(p, out, x, 13, x + 4, 14, -.18F, 0xff6bceb8);
      tile(p, out, x, 15, x + 4, 17, -.56F, 0xff85f8ef);
      if (opened < 1) {
        tile(p, out, x, 15 + opened * 2, x + 4, 17, -.20F, 0xffad7842);
        tile(p, out, x, 15 + opened * 2, x + 4, 15.4F + opened * 1.6F, -.14F, 0xfff2bb68);
      }
    }
  }

  private static void updraft(PoseStack.Pose p, VertexConsumer out, float age, int rise) {
    // Show the locked exit underfoot while the rider is looking down at the center.
    // The far marker on the balcony cannot be seen from the bottom of a deep shaft.
    float lead = 7 + smooth(age / 8) * 5;
    tile(p, out, -1, 2, 1, lead, .34F, 0xe755e2e1);
    for (int i = 0; i < 4; i++) {
      tile(p, out, -4 + i, lead + i, 4 - i, lead + i + 1, .4F, 0xffffe399);
    }
    float top = rise * smooth((age - 3) / 22);
    if (top <= 0) return;
    // Interleaved tapered streamers. Keep the center open and both edges inside one shaft.
    int segments = (int) Math.ceil(top);
    double turn = -age * .22;
    for (int strand = 0; strand < 2; strand++) {
      double phase = turn + strand * Math.PI;
      for (int i = 0; i < segments; i++) {
        float y0 = top * i / segments, y1 = top * (i + 1) / segments;
        float mid = (y0 + y1) * .5F;
        float pulse = .5F + .5F * (float) Math.cos(mid * .31 - age * .62 + phase);
        float fade = Math.min(1, Math.min(mid, top - mid) * .55F);
        float w0 = width(y0, top, phase, age), w1 = width(y1, top, phase, age);
        int alpha = (int) ((65 + 140 * pulse) * fade);
        int rgb = strand == 0 ? 0x81fff2 : 0x66c5ff;
        // Fade the lower edge while keeping a narrow white crest in motion.
        ribbon(p, out, phase, y0, y1, -w0, -w1, 0, 0, 0x183379ba, alpha << 24 | rgb);
        if (pulse > .35F)
          ribbon(p, out, phase, y0, y1, 0, 0, w0 * .31F, w1 * .31F, alpha << 24 | rgb, 0xd2eefff5);
      }
    }
    // A short route marker peels away from the column onto the validated ledge.
    if (age < 23) return;
    float progress = smooth((age - 23) / 6);
    float y = rise + .5F;
    tile(p, out, -.8F, 3, .8F, 3 + progress * 13, y, 0xce7eedec);
    if (progress >= 1) {
      for (int i = 0; i < 4; i++) {
        tile(p, out, -4 + i, 15 + i, 4 - i, 16 + i, y + .08F, 0xfaffe19b);
      }
    }
  }

  private static float width(float y, float top, double phase, float age) {
    float span = 1.26F + .95F * (float) Math.cos(y * .31 - age * .62 + phase);
    return Math.min(span, Math.min(y, top - y));
  }

  private static void ribbon(PoseStack.Pose p, VertexConsumer out, double phase,
      float y0, float y1, float low0, float low1, float high0, float high1, int bottom, int top) {
    double a = phase + y0 * .177, b = phase + y1 * .177;
    float x0 = 7 * (float) Math.cos(a), z0 = 7 * (float) Math.sin(a);
    float x1 = 7 * (float) Math.cos(b), z1 = 7 * (float) Math.sin(b);
    vertex(p, out, x0, y0 + low0, z0, bottom);
    vertex(p, out, x0, y0 + high0, z0, top);
    vertex(p, out, x1, y1 + high1, z1, top);
    vertex(p, out, x1, y1 + low1, z1, bottom);
  }

  private static void tile(PoseStack.Pose p, VertexConsumer out,
      float x0, float z0, float x1, float z1, float y, int color) {
    vertex(p, out, x0, y, z0, color);
    vertex(p, out, x0, y, z1, color);
    vertex(p, out, x1, y, z1, color);
    vertex(p, out, x1, y, z0, color);
  }

  private static void vertex(PoseStack.Pose p, VertexConsumer out, float x, float y, float z, int color) {
    out.addVertex(p, x, y, z).setColor(color).setUv(.5F, .5F)
        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(p, 0, 1, 0);
  }

  private static float smooth(float t) {
    t = Math.clamp(t, 0F, 1F);
    return t * t * (3 - 2 * t);
  }
}
