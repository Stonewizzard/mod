package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.SurveyStandBlock;
import com.example.examplemod.SurveyStandBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Tiny moving parts live inside the recessed wooden face. All coordinates below are pixels. */
public final class SurveyStandRenderer
    implements BlockEntityRenderer<SurveyStandBlockEntity, SurveyStandRenderer.State> {
  private static final Identifier WHITE =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/effect/anvil_energy.png");
  private static final Direction[] SIDES = Direction.values();

  private record Deployment(Direction face, long start) {}
  private final Map<SurveyStandBlockEntity, Deployment> deployments = new WeakHashMap<>();

  public static final class State extends BlockEntityRenderState {
    private SurveyStandBlockEntity.Reading reading;
    private float turn;
    private float age;
  }

  public SurveyStandRenderer(BlockEntityRendererProvider.Context context) {}

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(
      SurveyStandBlockEntity be, State state, float partial, Vec3 camera,
      ModelFeatureRenderer.CrumblingOverlay breaking) {
    BlockEntityRenderer.super.extractRenderState(be, state, partial, camera, breaking);
    var face = be.getBlockState().getValue(SurveyStandBlock.FACING);
    state.turn = switch (face) {
      case EAST -> -90;
      case SOUTH -> 180;
      case WEST -> 90;
      default -> 0;
    };
    state.reading = be.reading();
    if (!state.reading.active()) {
      deployments.remove(be);
      state.age = 0;
      return;
    }
    long now = be.getLevel().getGameTime();
    var latch = deployments.get(be);
    if (latch == null || latch.face() != face) {
      latch = new Deployment(face, now);
      deployments.put(be, latch);
    }
    state.age = now - latch.start() + partial;
  }

  @Override
  public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
    int light = state.lightCoords;
    float age = state.age;
    var reading = state.reading;
    // Under a workshop roof the brass and teal tips otherwise vanish into the wood.
    // Raise only block light on engaged caps, preserving full daylight and local lighting.
    int skyLight = (light >>> 20) & 15;
    int blockLight = (light >>> 4) & 15;
    int capLight = reading.active() && skyLight < 12 && blockLight < 10
        ? (light & ~0xf0) | (10 << 4) : light;
    poses.pushPose();
    poses.translate(.5, 0, .5);
    poses.rotateDegrees(Axis.YP, state.turn);
    poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
    poses.translate(-8, 0, -8);
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE), (pose, vertices) -> {
      // Brass marks clay, turquoise marks zero. Idle tips sit below in dark copper.
      box(pose, vertices, light, 0, 4.1F, .5F, 2, 5.9F, 2, 0x685352);
      box(pose, vertices, light, 14, 4.1F, .5F, 16, 5.9F, 2, 0x685352);
      for (int i = 0; i < 16; i++) {
        float rise = ease((age - 2 - i * .34F) / 4);
        float y = 6 + rise * (.85F + reading.pin(i) * 1.3F);
        if (y > 6)
          box(pose, vertices, light, i+.27F, 5.95F, 1, i+.73F, y, 1.85F, 0xd58a49);
        int brass = !reading.active() ? 0x80503d : reading.pin(i) == 0 ? 0x67ebcd : 0xffd074;
        box(pose, vertices, capLight, i+.08F, y, .5F, i+.92F, y+.91F, 1.9F, brass);
      }
    });

    // The copper paddle pivots about the cross axle. Its outer radius stays under one pixel.
    poses.translate(8, 5, 1);
    poses.rotateDegrees(Axis.XP, -90 * ease(age / 4));
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE), (pose, vertices) -> {
      box(pose, vertices, light, -6, -.36F, -.36F, 6, .36F, .36F, 0xb76c45);
      box(pose, vertices, light, -4, .36F, -.35F, -.8F, .89F, .35F, 0xe19556);
      box(pose, vertices, light, .8F, .36F, -.35F, 4, .89F, .35F, 0xe19556);
      box(pose, vertices, light, -.8F, .36F, -.39F, .8F, .90F, .39F, 0x56c2ae);
    });
    poses.popPose();
  }

  private static float ease(float t) {
    t = Math.clamp(t, 0F, 1F);
    return t * t * (3 - 2 * t);
  }

  private static void box(PoseStack.Pose pose, VertexConsumer out, int light,
      float x, float y, float z, float X, float Y, float Z, int color) {
    for (var side : SIDES) {
      int corners = switch (side) {
        case UP -> 0x2673;
        case DOWN -> 0x0154;
        case EAST -> 0x1375;
        case WEST -> 0x0462;
        case NORTH -> 0x0231;
        case SOUTH -> 0x4576;
      };
      for (int shift = 12; shift >= 0; shift -= 4) {
        int corner = corners >> shift;
        out.addVertex(pose, (corner & 1) == 0 ? x : X, (corner & 2) == 0 ? y : Y, (corner & 4) == 0 ? z : Z)
            .setColor(0xff000000 | color)
            .setUv(.5F, .5F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
      }
    }
  }
}
