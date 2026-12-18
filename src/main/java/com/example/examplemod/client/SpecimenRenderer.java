package com.example.examplemod.client;

import static com.example.examplemod.SpecimenVolume.*;

import com.example.examplemod.ArchaeologyContent;
import com.example.examplemod.ExampleMod;
import com.example.examplemod.RegionalCover;
import com.example.examplemod.SpecimenBlockEntity;
import com.example.examplemod.SpecimenVolume;
import com.example.examplemod.StarfallArc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;

/** Only exposed faces are drawn. A study is immutable between cuts, even across render frames. */
public final class SpecimenRenderer
    implements BlockEntityRenderer<SpecimenBlockEntity, SpecimenRenderer.State> {
  private static final Identifier STONE =
      Identifier.withDefaultNamespace("textures/block/sandstone.png");
  private static final Identifier NEUTRAL =
      Identifier.withDefaultNamespace("textures/block/calcite.png");
  private static final Identifier WHITE =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/effect/anvil_energy.png");
  private static final Direction[] SIDES = Direction.values();

  // xyz offsets in winding order, encoded as three bits (x=1, y=2, z=4).
  private record Face(int cell, Direction side, int color) {}

  private record Mesh(Face[] rock, Face[] detail) {}

  private final Map<SpecimenVolume, Mesh> meshes = new WeakHashMap<>();

  public static final class State extends BlockEntityRenderState {
    private Mesh mesh;
    private StarfallArc arc;
    private boolean neutral;
    private int height;
    private BitSet preview;
    private int tint;
    private int crackStage;
    private int span;
  }

  public SpecimenRenderer(BlockEntityRendererProvider.Context context) {}

  @Override
  public net.minecraft.world.phys.AABB getRenderBoundingBox(SpecimenBlockEntity be) {
    int extra = be.span() - 1;
    var bounds = new net.minecraft.world.phys.AABB(be.getBlockPos()).expandTowards(extra, extra, extra);
    var arc = StarfallArc.preview(be.volume(), be.span());
    if (arc == null) return bounds;
    // The quadratic stays inside the convex hull of the three control points.
    var path = new net.minecraft.world.phys.AABB(arc.entry(), arc.hover())
        .minmax(new net.minecraft.world.phys.AABB(arc.control(), arc.hover()));
    return bounds.minmax(path.inflate(.08).move(Vec3.atLowerCornerOf(be.getBlockPos())));
  }

  @Override
  public State createRenderState() {
    return new State();
  }

  private static Mesh build(SpecimenVolume volume) {
    var rock = new ArrayList<Face>();
    var detail = new ArrayList<Face>();
    for (int i = 0; i < volume.limit(); i++) {
      var material = volume.material(i);
      if (material == Material.AIR) continue;
      for (var d : SIDES)
        if (volume.exposed(i, d)) {
          int color = color(material, i, volume);
          int outside = volume.adjacent(i, d);
          int walls = 0;
          if (outside != OUTSIDE)
            for (var neighbor : SIDES)
              if (neighbor.getAxis() != d.getAxis()
                  && volume.material(volume.adjacent(outside, neighbor)) != Material.AIR) walls++;
          if (walls > 0) color = mix(color, 0x321e21, Math.min(55, walls * 15));
          (material == Material.ROCK ? rock : detail).add(new Face(i, d, color));
        }
    }
    return new Mesh(rock.toArray(Face[]::new), detail.toArray(Face[]::new));
  }

  // A tightly woven bronze-coloured knot beneath the green runners on the north side.
  private static final String[] KNOT = {"#++..#", "+..++.", ".XX..+", "+..XX.", "#++..#"};

  private static int color(Material m, int i, SpecimenVolume volume) {
    int x = x(i), y = y(i), z = z(i);
    int band = y + ((x + 2 * z) / 7 % 3 == 1 ? 1 : 0);
    int layer = volume.layerColor(i);
    if (layer >= 0) return layer;
    if (volume.hardened()) return band == 4 || band == 10 ? 0x846979 : 0x69555d;
    if (volume.pose() != Pose.CORE && m.relic()) {
      // Match the recovered left tip's polished edge and oxidized inset in every pose.
      return switch (m) {
        case STEEL -> 0xfff3ce;
        case GOLD -> 0xe7a94e;
        case BRONZE -> 0x874929;
        case PATINA -> 0x25433f;
        case VERDIGRIS -> 0x37a69c;
        default -> 0;
      };
    }
    if (m == Material.ROCK && volume.deposit().challenge != null)
      return volume.deposit().challenge.color(volume, i);
    if (m == Material.BRAID)
      return switch (KNOT[11 - y].charAt(x - 5)) {
        case 'X' -> 0xffe191;
        case '+' -> 0xd19954;
        case '.' -> 0x805239;
        default -> 0x492b28;
      };
    if (m == Material.ROOT) {
      int strand = (x + 2 * y + z) % 4;
      if (y < 6 || strand == 0) return y % 2 == 0 ? 0x51372c : 0x644230;
      return strand == 1 ? 0xa7ac54 : strand == 2 ? 0x718540 : 0x495e38;
    }
    if (m == Material.DRIFT)
      return switch ((RegionalCover.ripple(x, z) + (y < 12 ? y : 0)) % 6) {
        case 0 -> 0xd8a865;
        case 1, 2 -> 0xf0c87c;
        case 3 -> 0xffecae;
        default -> 0xffda90;
      };
    if (m == Material.ROCK && volume.deposit() == Deposit.ERODED && !volume.compacted(i))
      return y % 4 == 0 ? 0xecd5b9 : 0xfff6e2;
    if (m == Material.ROCK && volume.deposit() == Deposit.DESERT)
      return band % 4 == 0 ? 0xa56c47 : 0xd89e65;
    if (volume.compacted(i))
      return switch (band) {
        case 0, 1, 7, 13 -> 0x883e36;
        case 4, 8, 9, 14 -> 0xe48740;
        case 5, 11, 15 -> 0xd96139;
        default -> 0xb54631;
      };
    return switch (m) {
      case ROCK ->
          switch (band) {
            case 0, 1, 6, 12 -> 0xb47759;
            case 2, 7, 13 -> 0xeab485;
            case 3, 4, 5 -> 0xc58b66;
            default -> 0xd99f76;
          };
      case DUST -> (i * 31 + z * 7 + y * 3) % 5 < 2 ? 0xffdf98 : 0xf4c778;
      case GOLD -> (x + z) % 5 == 0 ? 0xffe594 : 0xffb53e;
      case BRONZE -> y == 0 ? 0x61362a : 0x995633;
      case CRYSTAL -> {
        int a = Math.abs(2 * x - 15), b = Math.abs(2 * z - 15);
        if (y == 12 || (Math.min(a, b) == 1 && y == 8)) yield 0xccffff;
        if (y >= 10 || (Math.min(a, b) == 1 && y >= 6)) yield 0x60f9ed;
        if (a + b >= 8 || y <= 5) yield 0x047a83;
        yield 0x13cfc7;
      }
      default -> 0;
    };
  }

  private static int mix(int a, int b, int percent) {
    int result = 0;
    for (int shift = 0; shift <= 16; shift += 8)
      result |=
          (((a >> shift & 255) * (100 - percent) + (b >> shift & 255) * percent) / 100) << shift;
    return result;
  }

  @Override
  public void extractRenderState(
      SpecimenBlockEntity be,
      State state,
      float partial,
      Vec3 camera,
      ModelFeatureRenderer.CrumblingOverlay breaking) {
    BlockEntityRenderer.super.extractRenderState(be, state, partial, camera, breaking);
    state.span = be.span();
    var volume = be.volume();
    state.arc = StarfallArc.preview(volume, state.span);
    state.mesh = meshes.computeIfAbsent(volume, SpecimenRenderer::build);
    state.preview = null;
    state.height = volume.height();
    state.neutral = state.height > SIZE || volume.deposit().challenge != null;
    state.crackStage = breaking == null ? -1 : breaking.progress();
    var mc = Minecraft.getInstance();
    if (mc.player == null
        || volume.hardened()
        || volume.complete()
        || !(mc.hitResult instanceof BlockHitResult hit)) return;
    int i = be.target(hit);
    if (i == OUTSIDE) return;
    var tool = heldTool(mc);
    if (tool == Tool.NONE) return;
    if (tool == Tool.LENS) {
      if (volume.finishing()) {
        // At the end, help the player locate the remaining grains on every visible side.
        state.preview = new BitSet(CELLS);
        for (int cell = 0; cell < CELLS; cell++) {
          var m = volume.material(cell);
          if (m != Material.AIR && !m.relic()) state.preview.set(cell);
        }
        state.tint = 0xff5379;
        return;
      }
      // Project the find onto the actual uneven surface, viewed along the selected normal.
      state.preview = new BitSet(CELLS);
      for (var face : state.mesh.rock())
        if (face.side() == hit.getDirection() && volume.depth(face.cell(), face.side()) > 0)
          state.preview.set(face.cell());
      state.tint = 0x17ede3;
    } else {
      var stroke = volume.preview(i, hit.getDirection(), tool);
      state.preview = stroke.cells();
      state.tint = stroke.damage() > 0 ? 0xff2626 : tool == Tool.BRUSH ? 0x74fff2 : 0xffd66a;
    }
  }

  @Override
  public void submit(
      State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
    var arc = state.arc;
    if (arc != null)
      collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE),
          (pose, vertices) -> drawApproach(arc, pose, vertices));
    poses.pushPose();
    poses.scale(state.span, state.span, state.span);
    var mesh = state.mesh;
    int light = state.lightCoords, tint = state.tint, height = state.height;
    var preview = state.preview;
    if (mesh.rock().length > 0)
      collector.submitCustomGeometry(
          poses,
          RenderTypes.entitySolid(state.neutral ? NEUTRAL : STONE),
          (pose, vertices) -> draw(mesh.rock(), preview, tint, light, height, pose, vertices, false));
    if (mesh.detail().length > 0)
      collector.submitCustomGeometry(
          poses,
          RenderTypes.entitySolid(WHITE),
          (pose, vertices) -> draw(mesh.detail(), preview, tint, light, height, pose, vertices, false));
    // A custom mesh has no baked block faces for vanilla's mining overlay. Project one
    // destroy texture across each side using the same cell coordinates as the stone.
    if (state.crackStage >= 0) {
      var cracks = Identifier.withDefaultNamespace("textures/block/destroy_stage_" + state.crackStage + ".png");
      collector.submitCustomGeometry(
          poses,
          RenderTypes.crumbling(cracks),
          (pose, vertices) -> {
            draw(mesh.rock(), null, 0, light, height, pose, vertices, true);
            draw(mesh.detail(), null, 0, light, height, pose, vertices, true);
          });
    }
    poses.popPose();
  }

  private static int corners(Direction d) {
    return switch (d) {
      case UP -> 0x2673;
      case DOWN -> 0x0154;
      case EAST -> 0x1375;
      case WEST -> 0x0462;
      case NORTH -> 0x0231;
      case SOUTH -> 0x4576;
    };
  }

  private static void drawApproach(StarfallArc arc, PoseStack.Pose pose, VertexConsumer vertices) {
    // Leave the hover point open so the gold pad stays visible from directly above.
    for (int step = 0; step < StarfallArc.SEGMENTS; step += 2) {
      var p = arc.point(step);
      float radius = step == 0 ? .075f : step % 8 == 0 ? .054f : .034f;
      int color = step == 0 ? 0xffffdf79 : step % 8 == 0 ? 0xfffbf1ff : 0xffbb9aff;
      for (var d : SIDES) {
        int corners = corners(d);
        for (int shift = 12; shift >= 0; shift -= 4) {
          int c = corners >> shift;
          vertices.addVertex(pose,
                  (float) p.x + ((c & 1) == 0 ? -radius : radius),
                  (float) p.y + ((c & 2) == 0 ? -radius : radius),
                  (float) p.z + ((c & 4) == 0 ? -radius : radius))
              .setColor(color).setUv(.5f, .5f).setOverlay(OverlayTexture.NO_OVERLAY)
              .setLight(0x00f000f0)
              .setNormal(pose, d.getStepX(), d.getStepY(), d.getStepZ());
        }
      }
    }
  }

  private static void draw(
      Face[] faces,
      BitSet preview,
      int tint,
      int light,
      int height,
      PoseStack.Pose pose,
      VertexConsumer vertices,
      boolean cracks) {
    for (var f : faces) {
      int i = f.cell();
      int color =
          cracks ? 0xffffffff : 0xff000000 | (preview != null && preview.get(i) ? mix(f.color(), tint, 58) : f.color());
      var d = f.side();
      // Four outward-facing corners. Adjacent faces share exact binary pixel coordinates.
      int corners = corners(d);
      float u = (d.getAxis() == Direction.Axis.X ? z(i) : x(i)) + .5f;
      float v = (d.getAxis() == Direction.Axis.Y ? z(i) : 15 - y(i) * SIZE / height) + .5f;
      for (int shift = 12; shift >= 0; shift -= 4) {
        int corner = corners >> shift;
        float x = (x(i) + (corner & 1)) / 16f,
            y = (y(i) + (corner >> 1 & 1)) / (float) height,
            z = (z(i) + (corner >> 2 & 1)) / 16f;
        vertices
            .addVertex(pose, x, y, z)
            .setColor(color)
            .setUv(u / 16f, v / 16f)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(pose, d.getStepX(), d.getStepY(), d.getStepZ());
      }
    }
  }

  private static Tool heldTool(Minecraft mc) {
    if (mc.player == null) return Tool.NONE;
    var main = mc.player.getMainHandItem();
    return Tool.of(ArchaeologyContent.role(main.isEmpty() ? mc.player.getOffhandItem() : main));
  }

  /** Replace the visually noisy outline of hundreds of cut edges with just the picked pixel. */
  public static void outline(ExtractBlockOutlineRenderStateEvent event) {
    if (!event.getBlockState().is(ExampleMod.SPECIMEN.get())
        || !(Minecraft.getInstance().hitResult instanceof BlockHitResult hit)) return;
    var be = com.example.examplemod.SpecimenBlock.study(event.getLevel(), event.getBlockPos());
    if (be == null) return;
    var pos = be.getBlockPos();
    int span = be.span();
    int i = be.target(hit);
    if (i == OUTSIDE) return;
    // One rock pixel can have two exposed faces with different shock footprints.
    // Outline only the struck face for the hammer so changing sides is visible.
    var d = hit.getDirection();
    double thin = heldTool(Minecraft.getInstance()) == Tool.HAMMER ? 0.98 : 0;
    var target =
        Shapes.box(
            (x(i) + Math.max(0, d.getStepX()) * thin) / 16,
            (y(i) + Math.max(0, d.getStepY()) * thin) / be.volume().height(),
            (z(i) + Math.max(0, d.getStepZ()) * thin) / 16,
            (x(i) + 1 + Math.min(0, d.getStepX()) * thin) / 16,
            (y(i) + 1 + Math.min(0, d.getStepY()) * thin) / be.volume().height(),
            (z(i) + 1 + Math.min(0, d.getStepZ()) * thin) / 16);
    // A second border keeps danger legible against rusty clay, even without color.
    boolean risk = thin > 0 && be.volume().preview(i, d, Tool.HAMMER).damage() > 0;
    var inset = risk ? target.bounds().deflate(
        d.getAxis() == Direction.Axis.X ? 0 : .2 / 16,
        d.getAxis() == Direction.Axis.Y ? 0 : .2 / 16,
        d.getAxis() == Direction.Axis.Z ? 0 : .2 / 16) : null;
    event.addCustomRenderer(
        (renderState, collector, poses, levelState) -> {
          var camera = levelState.cameraRenderState.pos;
          poses.pushPose();
          poses.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
          poses.scale(span, span, span);
          collector.submitShapeOutline(poses, target, RenderTypes.lines(), 0xfffff1be, 2f, false);
          if (inset != null)
            collector.submitShapeOutline(poses, Shapes.create(inset), RenderTypes.lines(), 0xffffffff, 2f, false);
          poses.popPose();
          return true;
        });
  }
}
