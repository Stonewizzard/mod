package com.example.examplemod.client;

import com.example.examplemod.RootsnoutBed;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Use the animal's own fern crown, muzzle and feet throughout the emergence. */
public final class RootsnoutBedRenderer
    implements BlockEntityRenderer<RootsnoutBed, RootsnoutBedRenderer.State> {
  private final RootsnoutModel model = new RootsnoutModel(RootsnoutModel.createBodyLayer().bakeRoot());

  public RootsnoutBedRenderer(BlockEntityRendererProvider.Context context) {}

  public static final class State extends BlockEntityRenderState {
    final RootsnoutModel.State animal = new RootsnoutModel.State();
    float growth;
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
    state.growth = bed.growth(partial);
    state.animal.ageInTicks = bed.getLevel().getGameTime() % 1200 + partial;
  }

  @Override
  public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
    float age = state.growth;
    // First the leaves break through, then the head unfolds, then the legs stand up.
    float size = .28F + .72F * ease(age / .92F);
    float depth = 1.94F - .66F * ease(age / .35F) - .58F * ease((age - .27F) / .45F)
        - .70F * ease((age - .68F) / .32F);
    poses.pushPose();
    poses.translate(.5, 1 + (1.5F - depth) * size, .5);
    poses.scale(size, -size, -size);
    collector.order(1).submitModel(model, state.animal, poses,
        RenderTypes.entityCutoutZOffset(RootsnoutRenderer.SKIN),
        state.lightCoords, OverlayTexture.NO_OVERLAY, -1, null, 0);
    poses.popPose();
  }

  private static float ease(float x) {
    x = Math.clamp(x, 0F, 1F);
    return x * x * (3 - 2 * x);
  }
}
