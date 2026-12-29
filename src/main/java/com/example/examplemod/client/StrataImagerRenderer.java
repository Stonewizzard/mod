package com.example.examplemod.client;

import com.example.examplemod.StrataImagerBlock;
import com.example.examplemod.StrataImagerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

public final class StrataImagerRenderer
    implements BlockEntityRenderer<StrataImagerBlockEntity, StrataImagerRenderer.State> {
  private static final int[] TONES = {
      0x0c1627, 0x68cef2, 0x4c9fd5, 0x3474b7, 0x295387, 0x213663, 0x18254a, 0xffb236
  };

  private record Travel(double start, boolean running, float origin) {
    float position(double now) {
      double t = Math.max(0, now - start);
      if (running) return .5F - .5F * (float) Math.cos((t % 80) * Math.PI / 40);
      double u = Math.min(1, t / 10);
      return origin * (float) (1 - u*u*(3 - 2*u));
    }
  }

  private final WeakHashMap<StrataImagerBlockEntity, Travel> motion = new WeakHashMap<>();

  // The carriage starts at its actual position and coasts home on interruption.
  private float sweep(StrataImagerBlockEntity be, boolean running, double now) {
    var travel = motion.get(be);
    if (!running && (travel == null || !travel.running && now - travel.start >= 10)) {
      if (travel != null) motion.remove(be);
      return 0;
    }
    if (travel == null || running != travel.running) {
      float x = travel == null ? 0 : travel.position(now);
      double advance = running ? Math.acos(1 - 2*x) * 40 / Math.PI : 0;
      travel = new Travel(now - advance, running, x);
      motion.put(be, travel);
    }
    return travel.position(now);
  }

  public static final class State extends BlockEntityRenderState {
    private StrataImagerBlockEntity.Map map;
    private int turn, view;
    private float sweep;
  }

  public StrataImagerRenderer(BlockEntityRendererProvider.Context context) {}

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(StrataImagerBlockEntity be, State state, float partial,
      Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
    BlockEntityRenderer.super.extractRenderState(be, state, partial, camera, breaking);
    state.turn = switch (be.getBlockState().getValue(StrataImagerBlock.FACING)) {
      case EAST -> -90;
      case SOUTH -> 180;
      case WEST -> 90;
      default -> 0;
    };
    state.view = be.getBlockState().getValue(StrataImagerBlock.VIEW);
    state.map = be.reading();
    state.sweep = sweep(be, state.map.active(), (double) be.getLevel().getGameTime() + partial);
  }

  @Override
  public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
    poses.pushPose();
    poses.translate(.5, 0, .5);
    poses.rotateDegrees(Axis.YP, state.turn);
    poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
    poses.translate(-8, 0, -8);
    var map = state.map;
    int light = state.lightCoords, view = state.view;
    float sweep = state.sweep;
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(LabOptics.WHITE), (pose, vertices) -> {
      var optics = new LabOptics(pose, vertices, light);
      carriage(optics, map.active(), 4.5F + 7 * sweep);
      selectors(optics, map.active() ? view : 0);
      if (map.active()) display(optics, map, sweep);
    });
    poses.popPose();
  }

  private static void carriage(LabOptics m, boolean on, float x) {
    // Lead screw guides and a doublet objective running above the two polished rails.
    m.box(0x293342, x-1.4F, 12.75F, 6.5F, x+1.4F, 14.5F, 12.5F);
    m.box(0xe4eddf, x-1.25F, 14.5F, 6.75F, x+1.25F, 15.25F, 12.25F);
    m.box(0xba5d35, x-1, 15.25F, 7.5F, x+1, 15.6F, 11.5F);
    m.box(0x121f2f, x-.75F, 15.6F, 8, x+.75F, 15.75F, 11);
    m.box(0x6f95ab, x-1, 13, 12.5F, x+1, 15, 13.75F);
    m.box(0x112434, x-.75F, 13.25F, 13.75F, x+.75F, 14.75F, 14.25F);
    if (!on) return;
    m.glow(0x6efff1, x-.5F, 15.75F, 8.25F, x+.5F, 15.95F, 10.75F);
    m.glow(0x55efff, x-.5F, 13.5F, 14.25F, x+.5F, 14.5F, 14.5F);
    m.glow(0x3bc9e8, x-.18F, 11.14F, 5.25F, x+.18F, 11.26F, 12.75F);
  }

  // Overhead reticle and the four edges of the map, as seen by the operator.
  private static final int[][] KEYS = {
      {31, 17, 21, 17, 31}, // top
      {4, 4, 21, 14, 4},    // near
      {4, 2, 31, 2, 4},     // right
      {4, 14, 21, 4, 4},    // far
      {4, 8, 31, 8, 4}      // left
  };

  private static void selectors(LabOptics m, int view) {
    for (int i = 0; i < KEYS.length; i++) {
      float y = 13 - 2*i;
      boolean active = i+1 == view;
      m.panel(active ? 0x7fffee : 0x18283c, 12.65F, y-.625F, .06F, 14.35F, y+.625F);
      for (int row = 0; row < 5; row++) {
        float top = y + .525F - row*.21F;
        for (int bit = 0; bit < 5; bit++) {
          if ((KEYS[i][row] & (1 << bit)) == 0) continue;
          float x = 12.9F + bit*.24F;
          m.panel(active ? 0x0c1627 : 0xc5dbed, x, top-.21F, .025F, x+.24F, top);
        }
      }
    }
  }

  private static void display(LabOptics m, StrataImagerBlockEntity.Map map, float sweep) {
    m.panel(TONES[0], 1.5F, 4, .8F, 11.5F, 14);
    float step = 9.5F / Math.max(map.columns, map.rows);
    float right = 6.5F + map.columns * step * .5F;
    float top = 9 + map.rows * step * .5F;
    // Merge same-tone runs. A flat, 48-wide ledge takes one quad rather than 48 cubes.
    for (int row = 0; row < map.rows; row++) {
      float y = top - row * step;
      for (int col = 0; col < map.columns; ) {
        int tone = map.pixel(col, row);
        int end = col + 1;
        while (end < map.columns && tone == map.pixel(end, row)) end++;
        if (tone != 0) {
          float border = tone == StrataImagerBlockEntity.Map.BRUSH ? .12F : .035F;
          m.panel(TONES[tone], right - end * step, y - step * (1 - border),
              .74F, right - col * step, y);
          if (tone == StrataImagerBlockEntity.Map.BRUSH)
            m.panel(0xfff4ad, right - end * step, y - step * .23F, .70F, right - col * step, y);
        }
        col = end;
      }
    }
    float bar = right - (1 - sweep) * map.columns * step;
    m.panel(0x8cffed, bar-.06F, 4.125F, .65F, bar+.06F, 13.875F);
    m.panel(0xe6fffb, bar-.25F, 4.1F, .6F, bar+.25F, 4.35F);
    m.panel(0xe6fffb, bar-.25F, 13.65F, .6F, bar+.25F, 13.9F);
  }
}
