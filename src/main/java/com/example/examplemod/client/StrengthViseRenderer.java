package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.StrengthViseBlock;
import com.example.examplemod.StrengthViseBlockEntity;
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

/** One-cell workshop. All dimensions below use the north-facing model's 16px grid. */
public final class StrengthViseRenderer
    implements BlockEntityRenderer<StrengthViseBlockEntity, StrengthViseRenderer.State> {
  private static final Identifier WHITE =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/effect/anvil_energy.png");
  private static final Direction[] SIDES = Direction.values();
  private static final int HOT = 0xf000f0;
  private final ItemModelResolver resolver;

  public static final class State extends BlockEntityRenderState {
    private ItemStackRenderState target, donor;
    private int turn, selection;
    private float age;
  }

  public StrengthViseRenderer(BlockEntityRendererProvider.Context context) {
    resolver = context.itemModelResolver();
  }

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(
      StrengthViseBlockEntity vise, State state, float partial, Vec3 camera,
      ModelFeatureRenderer.CrumblingOverlay breaking) {
    BlockEntityRenderer.super.extractRenderState(vise, state, partial, camera, breaking);
    state.turn = switch (vise.getBlockState().getValue(StrengthViseBlock.FACING)) {
      case EAST -> -90;
      case SOUTH -> 180;
      case WEST -> 90;
      default -> 0;
    };
    state.selection = vise.selection();
    state.target = piece(vise, vise.target(), 0);
    state.donor = piece(vise, vise.donor(), 1);
    long start = vise.pourStart();
    var level = vise.getLevel();
    state.age = start < 0 || level == null ? -1 : level.getGameTime() - start + partial;
  }

  private ItemStackRenderState piece(StrengthViseBlockEntity vise, ItemStack stack, int slot) {
    if (stack.isEmpty()) return null;
    var item = new ItemStackRenderState();
    resolver.updateForTopItem(item, stack, ItemDisplayContext.FIXED, vise.getLevel(), null, slot);
    return item;
  }

  @Override
  public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
    poses.pushPose();
    poses.translate(.5, 0, .5);
    poses.rotateDegrees(Axis.YP, state.turn);
    poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
    poses.translate(-8, 0, -8);

    int light = state.lightCoords;
    float age = state.age;
    boolean pouring = age >= 0 && age < StrengthViseBlockEntity.DURATION;
    // Tilt each component for overhead visibility and seat its base below the lip.
    if (state.target != null)
      display(poses, collector, state.target, pouring && age >= 15 ? HOT : light, 13, 12.8F, 6, 12);
    if (state.donor != null)
      display(poses, collector, state.donor, light, 3, 13.46F, 4.5F, 40);

    boolean clamped = state.target != null;
    int selection = state.selection;
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE), (pose, out) -> {
      dial(pose, out, light, selection, pouring);
      if (clamped) {
        box(pose, out, light, 10.25F, 10, 7, 15.75F, 11.8F, 7.65F, 0x8a6043);
        box(pose, out, light, 10.25F, 10, 8.35F, 15.75F, 11.8F, 9, 0x8a6043);
      }
      if (pouring) pour(pose, out, age);
    });
    poses.popPose();
  }

  private static void display(PoseStack poses, SubmitNodeCollector collector,
      ItemStackRenderState item, int light, int x, float y, float size, float incline) {
    poses.pushPose();
    poses.translate(x, y, 8);
    poses.rotateDegrees(Axis.XP, incline);
    poses.scale(size, size, size);
    item.submit(poses, collector, light, OverlayTexture.NO_OVERLAY, 0);
    poses.popPose();
  }

  private static void dial(PoseStack.Pose p, VertexConsumer v, int light, int selected, boolean hot) {
    // Eight brass teeth match the eight possible selection indices. The lit tooth stays readable
    // with the HUD off, including when only the server's final state reached the client.
    box(p, v, light, 6, 5, .7F, 10, 9, 1, 0x54372b);
    box(p, v, light, 7.4F, 6.4F, .1F, 8.6F, 7.6F, .7F, 0x996035);
    box(p, v, light, 7.5F, 6.5F, 0, 8.5F, 7.5F, .1F, 0xc0b69a);
    for (int i = 0; i < 8; i++) {
      double angle = i * Math.PI / 4;
      float x = 8 - 1.54F * (float) Math.sin(angle);
      float y = 7 + 1.54F * (float) Math.cos(angle);
      int color = selected != i ? 0xbd743b : hot ? 0xffd878 : 0x72f7d7;
      box(p, v, selected == i ? HOT : light,
          x - .44F, y - .44F, selected == i ? 0 : .25F, x + .44F, y + .44F, .7F, color);
    }
  }

  /** Fill the cup, advance across two steps, then drain toward the socket. All phases are
   * derived from the server timestamp, including a late join or a chunk reload mid-pour. */
  private static void pour(PoseStack.Pose p, VertexConsumer v, float age) {
    float volume = ease(age / 5) * (1 - ease((age - 21) / 6));
    if (volume > 0) {
      float surface = 12 + 1.77F * volume;
      box(p, v, HOT, 1, 12, 6, 5, surface, 10, 0xff9230);
      if (volume > .2F)
        box(p, v, HOT, 2, surface, 7, 4, surface + .15F, 9, 0xffed8b);
    }
    float head = 5 + 8 * ease((age - 4) / 12);
    float tail = 5 + 8 * ease((age - 25) / 10);
    for (int x = 5; x < 13; x++) {
      float start = Math.max(tail, x);
      float end = Math.min(head, x + 1);
      if (end <= start) continue;
      float floor = x < 6 ? 12 : x < 8 ? 11 : 10;
      float wave = (float) Math.cos(1.65F * x - age * .78F);
      float top = floor + 1.58F + wave * .15F;
      float inset = x < 10 ? .12F : .68F;
      box(p, v, HOT, start, floor, 7 + inset, end, top, 9 - inset, 0xff6914);
      box(p, v, HOT, start, top, 7.1F + inset, end, top + .32F, 8.9F - inset,
          wave > .15F ? 0xfff3af : 0xffbe32);
    }
    // An orange seam spreads across the clamp as the bright metal cools.
    float t = (age - 15) / (StrengthViseBlockEntity.DURATION - 15);
    if (t > 0 && t < 1) {
      float width = 2.8F * (float) Math.sin(t * Math.PI);
      float y = 11.05F + .5F * ease(t * 2);
      box(p, v, HOT, 13 - width, y, 4.75F, 13 + width, y + .4F, 5,
          t < .6F ? 0xffcb49 : 0xee6123);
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
