package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.SculkCollarBlockEntity;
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
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Four heat gauges sit in the collar's slots. The paired feelers turn toward the marked chest. */
public final class SculkCollarRenderer
    implements BlockEntityRenderer<SculkCollarBlockEntity, SculkCollarRenderer.State> {
  private static final Identifier WHITE =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/effect/anvil_energy.png");
  private static final Direction[] SIDES = Direction.values();
  private static final int GLOW = 0xf000f0;

  public static final class State extends BlockEntityRenderState {
    private float yaw, elevation, clock, age;
    private int heat;
    private boolean linked, refused;
  }

  public SculkCollarRenderer(BlockEntityRendererProvider.Context context) {}

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(
      SculkCollarBlockEntity collar, State state, float partial, Vec3 camera,
      ModelFeatureRenderer.CrumblingOverlay breaking) {
    BlockEntityRenderer.super.extractRenderState(collar, state, partial, camera, breaking);
    var target = collar.destination();
    var level = collar.getLevel();
    state.linked = target != null && level != null;
    if (!state.linked) return;
    var pos = collar.getBlockPos();
    int dx = target.getX() - pos.getX(), dz = target.getZ() - pos.getZ();
    state.yaw = (float) Math.toDegrees(Math.atan2(dx, dz));
    state.elevation = (float) (Math.atan2(target.getY() - pos.getY(), Math.hypot(dx, dz)) / (Math.PI / 2));
    state.age = Math.min(40, 40 - collar.pulseTicks() + partial);
    state.clock = (level.getGameTime() % 1200 + partial) * Mth.PI / 20;
    state.heat = collar.heat();
    state.refused = collar.starved();
  }

  @Override
  public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
    if (!state.linked) return;
    int heat = state.heat;
    float age = state.age, elevation = state.elevation, clock = state.clock;
    float pulse = ease(age / 9) * (1 - ease((age - 26) / 14));
    float reach = state.refused ? 0 : pulse;
    float curl = state.refused ? pulse : 0;

    poses.pushPose();
    poses.translate(.5, 0, .5);
    poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
    for (int i = 0; i < 4; i++) {
      collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE), (pose, out) -> {
        for (int k = 0; k < 3; k++) {
          float z = 3.4F + k * 1.47F;
          float wave = Mth.sin(clock * (1 + heat) - k);
          int color = k >= heat ? 0x12454a : heat == 3 ? 0xff8e47 : 0x37dcbc;
          if (curl > .1F) color = wave > 0 ? 0xfc6346 : 0x892740;
          box(pose, out, GLOW, -.75F, 5, z, .75F, 5.65F + .2F * wave + .45F * pulse, z + 1.17F, color);
        }
      });
      poses.rotateDegrees(Axis.YP, 90);
    }
    poses.rotateDegrees(Axis.YP, state.yaw);
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE), (pose, out) -> {
      feeler(pose, out, -1, reach, curl, clock, elevation, age, heat);
      feeler(pose, out, 1, reach, curl, clock, elevation, age, heat);
    });
    poses.popPose();
  }

  /** The solid scales taper along the arch. On refusal the tips meet above the old rune,
   * and on success a wave of light travels from both roots to the destination-facing tips. */
  private static void feeler(PoseStack.Pose pose, VertexConsumer out, int side,
      float reach, float curl, float clock, float elevation, float age, int heat) {
    float wave = (age % 10) / 10;
    float sway = Mth.sin(clock + side * .7F);
    for (int i = 0; i <= 16; i++) {
      float t = i / 16F;
      float arch = Mth.sin(t * Mth.PI);
      float tip = Math.max(.46F, 3.4F + sway * .3F - reach * 2 - curl * 2.8F);
      float x = side * (4.2F * (1 - t) + tip * t + (1.45F - curl) * arch);
      float y = 5.7F + t * (2 + .45F * sway + reach * (3.6F + 1.8F * elevation) - .6F * curl)
          + arch * (1.8F + reach * 1.95F + heat * .12F);
      float z = -3.2F + t * (5 + reach * (4.4F - 2.5F * Math.abs(elevation)))
          + curl * 2.5F * arch;
      float size = .87F - .42F * t;
      int color = i % 3 == 0 ? 0x176f71 : 0x094552;
      if (curl > .2F) color = i % 3 == 0 ? 0x6d4051 : 0x23243c;
      if (reach > .1F) color = Math.abs(t - wave) < .14F ? 0x8bffef : 0x0a938a;
      if (i == 16) color = curl > .1F ? 0xff9b59 : reach > .1F ? 0xe7fff7 : 0x82e7cb;
      box(pose, out, GLOW, x-size, y-size, z-size, x+size, y+size, z+size, color);
      if (i % 4 == 2) {
        float spine = size * .45F;
        box(pose, out, GLOW, x-spine, y+size, z-spine, x+spine, y+size+.65F, z+spine,
            curl > .1F ? 0xff6140 : 0x6cf5da);
      }
    }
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
