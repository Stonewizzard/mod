package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.LapisMillBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The slab owns the moving teeth. The flanking stones and their ram housings are stationary. */
public final class LapisMillRenderer
    implements BlockEntityRenderer<LapisMillBlockEntity, LapisMillRenderer.State> {
  private static final Identifier WHITE =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/effect/anvil_energy.png");
  private static final Direction[] SIDES = Direction.values();
  private static final int BRIGHT = 0xf000f0;
  private final ItemModelResolver resolver;

  public static final class State extends BlockEntityRenderState {
    private ItemStackRenderState offering;
    private float age;
    private boolean alongZ, assembled, bound, crushed;
  }

  public LapisMillRenderer(BlockEntityRendererProvider.Context context) {
    resolver = context.itemModelResolver();
  }

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(
      LapisMillBlockEntity mill, State state, float partial, Vec3 camera,
      ModelFeatureRenderer.CrumblingOverlay breaking) {
    BlockEntityRenderer.super.extractRenderState(mill, state, partial, camera, breaking);
    state.alongZ = mill.axis() == Direction.Axis.Z;
    state.assembled = mill.active() || mill.assembled();
    state.bound = mill.bound();
    state.age = mill.active() ? mill.ticks() + partial : 0;
    // Even with high latency, wait for the transaction to complete before releasing dust.
    state.crushed = mill.active() && !mill.loaded();
    state.offering = null;
    if (mill.loaded()) {
      state.offering = new ItemStackRenderState();
      resolver.updateForTopItem(state.offering, new ItemStack(Items.LAPIS_LAZULI),
          ItemDisplayContext.FIXED, mill.getLevel(), null, 0);
    }
  }

  @Override
  public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
    poses.pushPose();
    poses.translate(.5, 0, .5);
    if (state.alongZ) poses.rotateDegrees(Axis.YP, 90);
    poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
    poses.translate(-8, 0, -8);

    float age = state.age;
    boolean crushed = state.crushed;
    int light = state.lightCoords;
    // Two clicks take up slack. The last short stroke closes on the server's impact frame.
    float travel = crushed ? 1 - ease((age - 50) / 14)
        : .15F * ease(age / 10) + .12F * ease((age - 20) / 8) + .73F * ease((age - 43) / 5);
    if (state.offering != null) {
      poses.pushPose();
      poses.translate(8, 11, 8);
      poses.rotateDegrees(Axis.XP, 25);
      poses.scale(7, 7, 7);
      state.offering.submit(poses, collector, light, OverlayTexture.NO_OVERLAY, 0);
      poses.popPose();
    }

    boolean bound = state.bound;
    if (bound || crushed) {
      collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE), (pose, vertices) -> {
        if (bound) {
          int color = crushed ? 0xa1ffed : 0x409cce;
          box(pose, vertices, BRIGHT, 7, 8, 1, 9, 8.35F, 2, color);
          box(pose, vertices, BRIGHT, 7, 8, 14, 9, 8.35F, 15, color);
        }
        if (crushed) fragments(pose, vertices, (age - 48) / 16);
      });
    }
    if (state.assembled) {
      for (int i = 0; i < 2; i++) {
        if (i == 1) {
          poses.translate(8, 0, 8);
          poses.rotateDegrees(Axis.YP, 180);
          poses.translate(-8, 0, -8);
        }
        collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE),
            (pose, vertices) -> jaw(pose, vertices, light, travel, crushed));
      }
    }
    poses.popPose();
  }

  /** Local X runs from the inward-facing ram socket at zero to eight at contact. */
  private static void jaw(PoseStack.Pose p, VertexConsumer v, int light, float travel, boolean crushed) {
    float ram = 1 + 5 * travel;
    box(p, v, light, 0, 10, 6, ram, 12, 10, 0x7b7468);
    box(p, v, light, ram - .8F, 9.5F, 5.5F, ram, 10, 10.5F, 0x975637);
    box(p, v, light, ram - .8F, 12, 5.5F, ram, 12.5F, 10.5F, 0xd79757);
    box(p, v, light, ram, 8.1F, 4.5F, ram + 1.25F, 13.9F, 11.5F, 0x393439);
    for (int i = 0; i < 3; i++) {
      float y = 8.2F + 1.9F * i;
      box(p, v, light, ram + 1.25F, y, 5, ram + 2, y + 1.55F, 11, 0x837d73);
      box(p, v, light, ram, y, 4.25F, ram + 1.25F, y + 1.55F, 4.5F, 0xb77a43);
      box(p, v, light, ram, y, 11.5F, ram + 1.25F, y + 1.55F, 11.75F, 0xb77a43);
    }
    int lens = crushed ? 0xa9fff1 : 0x397bc8;
    box(p, v, BRIGHT, ram, 13.9F, 7, ram + 1.25F, 14.25F, 9, lens);
  }

  /** Larger chips remain visible when Minecraft particles are disabled. The forward and
   * rear fans emerge clear of the jaws, bounce once and settle into the grooves. */
  private static void fragments(PoseStack.Pose p, VertexConsumer v, float t) {
    if (t < 0 || t >= 1) return;
    for (int i = 0; i < 14; i++) {
      float depth = (i % 2 == 0 ? 1 : -1) * (4 + (i % 4 + .4F) * ease(t * 1.5F));
      float x = 8 + ((i * 3 % 7) - 3) * 1.9F * ease(t * 1.45F);
      float u = Math.min(1, t * (1.45F + i % 3 * .14F));
      float y = 8 + (1 - u) * (3 + (9 + i % 5 * 2) * u);
      if (u == 1) y += .63F * Math.abs((float) Math.sin(3 * Math.PI * t)) * (1 - t);
      float size = (.28F + .06F * (i % 3)) * (1 - ease((t - .78F) / .22F));
      box(p, v, BRIGHT, x - size, y, 8 + depth - size, x + size, y + 2 * size, 8 + depth + size,
          i % 3 == 0 ? 0x87d7ff : i % 3 == 1 ? 0x4179fb : 0x3155ca);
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
