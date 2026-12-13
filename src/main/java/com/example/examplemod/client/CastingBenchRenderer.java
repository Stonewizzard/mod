package com.example.examplemod.client;

import com.example.examplemod.CastingBenchBlock;
import com.example.examplemod.CastingBenchBlockEntity;
import com.example.examplemod.CastingBenchBlockEntity.Stage;
import com.example.examplemod.ExampleMod;
import com.example.examplemod.ForgedFittings;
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
import net.minecraft.world.phys.Vec3;

/** The axle is fixed to the block model. Moving parts use pixels in the same north-facing frame. */
public final class CastingBenchRenderer
    implements BlockEntityRenderer<CastingBenchBlockEntity, CastingBenchRenderer.State> {
  private static final Identifier WHITE =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/effect/anvil_energy.png");
  private static final Direction[] SIDES = Direction.values();
  private static final int HOT = 0xf000f0;
  private static final float AXLE = 11.25F;
  private final ItemModelResolver resolver;

  private record Batch(Stage stage, float progress, boolean ancient, boolean copper) {}

  public static final class State extends BlockEntityRenderState {
    private Batch batch;
    private float turn;
    private ItemStackRenderState connector;
  }

  public CastingBenchRenderer(BlockEntityRendererProvider.Context context) {
    resolver = context.itemModelResolver();
  }

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(
      CastingBenchBlockEntity be, State state, float partial, Vec3 camera,
      ModelFeatureRenderer.CrumblingOverlay breaking) {
    BlockEntityRenderer.super.extractRenderState(be, state, partial, camera, breaking);
    state.turn = switch (be.getBlockState().getValue(CastingBenchBlock.FACING)) {
      case EAST -> -90;
      case SOUTH -> 180;
      case WEST -> 90;
      default -> 0;
    };
    state.batch = new Batch(be.stage(), be.progress(partial), be.ancient(), be.copper());
    state.connector = null;
    if (be.stage() == Stage.READY) {
      state.connector = new ItemStackRenderState();
      resolver.updateForTopItem(state.connector, new ItemStack(ForgedFittings.item(3)),
          ItemDisplayContext.FIXED, be.getLevel(), null, 0);
    }
  }

  @Override
  public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
    Batch batch = state.batch;
    int light = state.lightCoords;
    float pour = batch.stage == Stage.POURING ? batch.progress : 0;
    float cool = batch.stage == Stage.READY ? 1 : batch.stage == Stage.QUENCHING ? batch.progress : 0;
    float tray = 5.75F - 2 * ease(cool / .3F);
    float tilt = 24 * ease(pour / .24F) + 41 * ease((pour - .24F) / .5F)
        - 65 * ease((pour - .74F) / .26F);

    poses.pushPose();
    poses.translate(.5, 0, .5);
    poses.rotateDegrees(Axis.YP, state.turn);
    poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
    poses.translate(-8, 0, -8);
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE), (p, v) -> {
      mold(p, v, light, tray, batch.stage, pour, cool);
      metal(p, v, light, batch, tilt, pour);
      inlet(p, v, light, cool);
      boolean up = batch.stage == Stage.MOLTEN || batch.stage == Stage.CAST || batch.stage == Stage.READY;
      float y = up ? 9.5F : 7.5F;
      box(p, v, light, 7.6F, 7, 1, 8.4F, y, 2, 0x553935);
      box(p, v, up ? HOT : light, 7, y, .5F, 9, y+.75F, 2.5F,
          !up ? 0x976047 : batch.stage == Stage.READY ? 0x60e8c6 : 0xffb639);
    });
    if (state.connector != null) {
      poses.pushPose();
      poses.translate(tray, 8.48F, 8);
      poses.rotateDegrees(Axis.XP, 90);
      poses.scale(7, 7, 7);
      state.connector.submit(poses, collector, light, OverlayTexture.NO_OVERLAY, 0);
      poses.popPose();
    }
    poses.translate(AXLE, 12, 8);
    poses.rotateDegrees(Axis.ZP, tilt);
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE), (p, v) -> {
      // Clay-lined iron vessel. Split the near wall around the pouring lip.
      box(p, v, light, -2.75F, -2.5F, -2.75F, 2.75F, -2, 2.75F, 0x493331);
      box(p, v, light, 2, -2, -2, 2.75F, 2.25F, 2, 0x654944);
      box(p, v, light, -2.75F, -2, -2, -2, 1.4F, 2, 0x654944);
      for (float z : new float[] {-2.75F, 2}) {
        box(p, v, light, -2.75F, -2, z, 2.75F, 2.25F, z+.75F, 0x654944);
        box(p, v, light, -2.75F, 2.25F, z, 2.75F, 2.5F, z+.75F, 0xd69a62);
      }
      for (float z : new float[] {-2, .75F}) {
        box(p, v, light, -2.75F, 1.4F, z, -2, 2.25F, z+1.25F, 0x654944);
        box(p, v, light, -2.75F, 2.25F, z, -2, 2.5F, z+1.25F, 0xd69a62);
      }
      box(p, v, light, 2, 2.25F, -2, 2.75F, 2.5F, 2, 0xd69a62);
      box(p, v, light, -3.5F, .95F, -.75F, -2.75F, 1.4F, .75F, 0xd69a62);
      for (float x : new float[] {-2.9F, 2.75F})
        box(p, v, light, x, -1.85F, -2.75F, x+.15F, -1, 2.75F, 0xac653e);
      for (float z : new float[] {-2.9F, 2.75F})
        box(p, v, light, -2.9F, -1.85F, z, 2.9F, -1, z+.15F, 0xac653e);
      if (pour >= .21F && pour < .74F)
        box(p, v, HOT, -3.5F, 1.4F, -.54F, -1.9F, 1.61F, .54F, 0xffb928);
    });
    poses.popPose();
  }

  private static void metal(PoseStack.Pose p, VertexConsumer v, int light, Batch batch,
      float tilt, float pour) {
    if (batch.stage == Stage.LOADING || batch.stage == Stage.HEATING) {
      float heat = batch.progress;
      float h = 10 + 2.42F * heat;
      if (heat > 0) {
        box(p, v, HOT, 9.25F, 10, 6, 13.25F, h, 10, mix(0xb33a16, 0xffad22, heat));
        box(p, v, HOT, 9.25F, h, 7, 10.69F, h + .04F, 9.5F, mix(0xf36820, 0xffef89, heat));
      }
      float size = 1 - ease(heat);
      if (batch.ancient) ingot(p, v, light, 7, h, size, 0xd7b570);
      if (batch.copper) ingot(p, v, light, 9, h, size, 0xf18351);
      return;
    }
    if (batch.stage != Stage.MOLTEN && batch.stage != Stage.POURING) return;
    float sin = (float) Math.sin(Math.toRadians(tilt));
    float cos = (float) Math.cos(Math.toRadians(tilt));
    // Intersect the horizontal fluid surface with the tilted inner walls, then with the floor.
    if (pour < .74F) {
      float level = Math.min(.42F, -2*sin + 1.51F*cos) - 1.4F * ease((pour - .58F) / .16F);
      float left = AXLE + (-2 - level*sin) / cos;
      float right = AXLE + (Math.min(2, (level + 2*cos) / Math.max(.001F, sin)) - level*sin) / cos;
      if (right > left) {
        box(p, v, HOT, left, 11.95F+level, 6, right, 12+level, 10, 0xffad22);
        float band = left + (right-left)*.36F;
        box(p, v, HOT, left, 12+level, 7, band, 12.04F+level, 9.5F, 0xffef89);
      }
    }
    if (pour <= .21F || pour >= .83F) return;
    float lipX = AXLE - 3.5F*cos - 1.5F*sin;
    float lipY = 12 - 3.5F*sin + 1.5F*cos;
    float first = ease((pour - .74F) / .09F);
    float end = ease((pour - .21F) / .09F);
    for (int i = 0; i < 8; i++) {
      float a = Math.max(first, i / 8F);
      float b = Math.min(end, (i+1) / 8F);
      if (b <= a) continue;
      float x = lipX + (7.25F-lipX)*a;
      float y = lipY + (7.97F-lipY)*b*b;
      float top = lipY + (7.97F-lipY)*a*a + .03F;
      box(p, v, HOT, x-.35F, y, 7.59F, x+.35F, top, 8.41F, 0xff7c13);
      box(p, v, HOT, x-.22F, y, 7.55F, x+.12F, top, 7.59F, 0xffef89);
    }
  }

  private static void ingot(PoseStack.Pose p, VertexConsumer v, int light,
      float z, float h, float size, int color) {
    if (size <= 0) return;
    float r = 1.8F * size;
    box(p, v, light, AXLE-r, h, z-.43F*r, AXLE+r, h+1.6F*r, z+.43F*r, color);
    box(p, v, light, AXLE-.8F*r, h+1.6F*r, z-.32F*r, AXLE+.8F*r, h+1.8F*r, z+.32F*r,
        mix(color, 0xffefad, .5F));
  }

  private static void mold(PoseStack.Pose p, VertexConsumer v, int light, float x,
      Stage stage, float pour, float cool) {
    box(p, v, light, x-3.25F, 6.75F, 3.5F, x+3.25F, 7.5F, 12.5F, 0x543935);
    box(p, v, light, x-3.25F, 7.5F, 4, x+3.25F, 7.95F, 12, 0xb58b65);
    for (float z : new float[] {3.5F, 12})
      box(p, v, light, x-3.25F, 7.5F, z, x+3.25F, 8.25F, z+.5F, 0x916043);
    float fill = switch (stage) {
      case POURING -> ease((pour-.3F)/.48F);
      case CAST, QUENCHING -> 1;
      default -> 0;
    };
    int color = mix(0xffce43, 0xad6844, ease(cool));
    // Transverse collar and two stepped sockets, filling outward from the gate.
    for (int i = -2; i <= 2; i++) {
      float r = switch (i) { case 0 -> 2.65F; case 1 -> 1.3F; default -> .88F; };
      float z = 8 + i + (i > 0 ? .5F : i < 0 ? -.5F : 0);
      float d = i == 0 ? 1 : .5F;
      box(p, v, light, x-r, 7.95F, z-d, x+r, 7.99F, z+d, 0x392b2b);
      float f = Math.clamp(fill*1.4F - Math.abs(i)*.2F, 0F, 1F);
      if (f > 0)
        box(p, v, cool < .65F ? HOT : light, x+r-2*r*f, 7.99F, z-d, x+r, 8.21F, z+d, color);
    }
  }

  // The bath feeds the mold through the right wall. Stay inside the owned cell even
  // if the player removes the cauldron after paying for a quench.
  private static void inlet(PoseStack.Pose p, VertexConsumer v, int light, float cool) {
    box(p, v, light, 0, 6, 6.5F, .42F, 12.2F, 9.5F, 0x513b32);
    box(p, v, light, .42F, 10, 6.5F, .85F, 12.2F, 9.5F, 0xb47447);
    box(p, v, light, .85F, 10.35F, 7.1F, 1.65F, 11.85F, 8.9F, 0x6e5346);
    box(p, v, light, 1.65F, 10, 7, 2.9F, 12, 9, 0xb87c4d);
    box(p, v, light, 1.65F, 12, 7, 2.9F, 12.24F, 9, 0xe1ae6d);
    box(p, v, light, 1.78F, 9.75F, 7.25F, 2.77F, 10, 8.75F, 0x39665e);
    if (cool <= .1F || cool >= .94F) return;
    float start = ease((cool - .1F) / .12F);
    float stop = ease((cool - .69F) / .1F);
    float low = 9.75F - 1.54F * start, high = 9.75F - 1.54F * stop;
    if (high > low) {
      box(p, v, light, 1.85F, low, 7.41F, 2.7F, high, 8.59F, 0x357ad2);
      float wave = (cool * 9) % 1;
      float ripple = high - (high - low) * wave;
      box(p, v, light, 1.93F, Math.max(low, ripple - .34F), 7.36F,
          2.41F, ripple, 7.41F, 0x95eaff);
    }
    float spread = ease((cool - .21F) / .18F) * (1 - ease((cool - .69F) / .25F));
    if (spread > 0) {
      // Surface runnels follow the hot shoulders, leaving the seam visible.
      for (float z : new float[] {6.7F, 8.7F}) {
        box(p, v, light, 2.25F - spread, 8.21F, z, 2.25F + 3.85F * spread, 8.31F, z + .6F, 0x4a9ee6);
        float crest = 2.25F + (cool * 12 % 3.25F) * spread;
        box(p, v, light, crest, 8.31F, z, crest + .48F * spread, 8.38F, z + .4F, 0x9ee6f5);
      }
    }
  }

  private static int mix(int a, int b, float t) {
    int rgb = 0;
    for (int shift = 0; shift <= 16; shift += 8) {
      int lo = a >> shift & 255;
      rgb |= Math.round(lo + ((b >> shift & 255) - lo) * t) << shift;
    }
    return rgb;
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
