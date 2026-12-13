package com.example.examplemod.client;

import com.example.examplemod.RootsnoutBed;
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
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Use the animal's own fern crown, muzzle and feet throughout the emergence. */
public final class RootsnoutBedRenderer
    implements BlockEntityRenderer<RootsnoutBed, RootsnoutBedRenderer.State> {
  private static final Identifier MOSS = Identifier.withDefaultNamespace("textures/block/moss_block.png");
  private static final int[] RUNNERS = {2, 5, 4, 8, 13, 8, 4, 6, 10, 7, 3, 5, 9, 12, 7, 3};
  private final RootsnoutModel model = new RootsnoutModel(RootsnoutModel.createBodyLayer().bakeRoot());

  public RootsnoutBedRenderer(BlockEntityRendererProvider.Context context) {}

  public static final class State extends BlockEntityRenderState {
    final RootsnoutModel.State animal = new RootsnoutModel.State();
  }

  @Override public State createRenderState() { return new State(); }

  @Override
  public AABB getRenderBoundingBox(RootsnoutBed bed) {
    return new AABB(bed.getBlockPos()).inflate(1, 2.5, 1);
  }

  @Override
  public void extractRenderState(RootsnoutBed bed, State state, float partial, Vec3 camera,
      ModelFeatureRenderer.CrumblingOverlay breaking) {
    BlockEntityRenderer.super.extractRenderState(bed, state, partial, camera, breaking);
    // A full moss cube is opaque. The sprouting animal receives light from above the soil.
    var top = bed.getBlockPos().above();
    var level = bed.getLevel();
    state.lightCoords = (level.getBrightness(LightLayer.SKY, top) << 20)
        | (level.getBrightness(LightLayer.BLOCK, top) << 4);
    state.animal.crop = bed.growth(partial);
    state.animal.ageInTicks = bed.getLevel().getGameTime() % 1200 + partial;
  }

  @Override
  public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
    float age = state.animal.crop;
    poses.pushPose();
    poses.translate(.5, 2.5, .5);
    poses.scale(1, -1, -1);
    collector.order(1).submitModel(model, state.animal, poses,
        RenderTypes.entityCutoutZOffset(RootsnoutRenderer.SKIN),
        state.lightCoords, OverlayTexture.NO_OVERLAY, -1, null, 0);
    poses.popPose();
    if (age >= .94F) return;

    // Peel the actual moss texture back in pixel columns. The torso underneath stays
    // attached to the same six fronds as they spread from the middle across the block.
    poses.pushPose();
    poses.translate(.5, 0, .5);
    poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
    int light = state.lightCoords;
    for (int i = 0; i < 4; i++) {
      int side = i;
      collector.submitCustomGeometry(poses, RenderTypes.entitySolid(MOSS),
          (p, out) -> cover(p, out, light, side, age));
      poses.rotateDegrees(Axis.YP, 90);
    }
    poses.popPose();
  }

  private static void cover(PoseStack.Pose p, VertexConsumer out, int light, int side, float age) {
    for (int x = 0; x < 16; x++) {
      int runner = RUNNERS[(x + 5 * side) % 16];
      // Two opposite strips meet at the centre of the crown. Only draw each strip once.
      if ((side & 1) == 0 && age < .48F) {
        int edge = Math.clamp(Math.round(27 * age + runner * .21F
            - Math.abs(7.5F - x) * .57F - 1), 0, 8);
        if (edge < 8) strip(p, out, light, x, 8 + edge, 16, true);
      }
      int reach = Math.clamp(Math.round((age - .37F) * 38 + (runner - 7) * .84F), 0, 16);
      if (reach < 16) strip(p, out, light, x, reach, 16, false);
    }
  }

  private static void strip(PoseStack.Pose p, VertexConsumer out, int light, int x,
      int from, int to, boolean top) {
    vertex(p, out, light, x, from, top);
    vertex(p, out, light, x, to, top);
    vertex(p, out, light, x + 1, to, top);
    vertex(p, out, light, x + 1, from, top);
  }

  private static void vertex(PoseStack.Pose p, VertexConsumer out, int light, int x, int v, boolean top) {
    float u = x - 8;
    // The outer border clears the resting hide by less than a tenth of a model pixel.
    if (top) out.addVertex(p, u * 1.012F, 16.15F, (v - 8) * 1.012F);
    else out.addVertex(p, u * 1.012F, 16.15F - v * 1.009F, 8.096F);
    out.setColor(0xffffffff).setUv(x / 16F, v / 16F)
        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
        .setNormal(p, 0, top ? 1 : 0, top ? 0 : 1);
  }
}
