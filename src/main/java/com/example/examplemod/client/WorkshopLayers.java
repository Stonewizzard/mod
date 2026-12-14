package com.example.examplemod.client;

import com.example.examplemod.WorkshopGeometry;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Collect one pass per material. The server samples the very same boxes without textures. */
final class WorkshopLayers implements WorkshopGeometry {
  private final Map<String, List<Consumer<WorkshopMesh>>> layers = new LinkedHashMap<>();
  private List<Consumer<WorkshopMesh>> current;
  private final int design, choice;
  private final float progress;
  @Override public float progress() { return progress; }

  WorkshopLayers(int design, int choice) {
    this(design, choice, 0);
  }

  WorkshopLayers(int design, int choice, float progress) {
    this.progress = progress;
    this.design = design;
    this.choice = choice;
    material("metal");
  }

  @Override public int design() { return design; }
  @Override public int choice() { return choice; }

  @Override public void material(String texture) {
    current = layers.computeIfAbsent(texture, k -> new ArrayList<>());
  }

  @Override public void box(int rgb, float x, float y, float z, float X, float Y, float Z) {
    current.add(m -> m.box(rgb, x, y, z, X, Y, Z));
  }

  @Override public void glow(int rgb, float x, float y, float z, float X, float Y, float Z) {
    current.add(m -> m.glow(rgb, x, y, z, X, Y, Z));
  }

  @Override public void drum(int rgb, float x, float z, float bottom, float top, float radius) {
    current.add(m -> m.drum(rgb, x, z, bottom, top, radius));
  }

  @Override public void wheel(int rgb, float x, float y, float front, float back, float radius) {
    current.add(m -> m.wheel(rgb, x, y, front, back, radius));
  }

  @Override public void beam(int rgb, float x, float y, float z, float X, float Y, float Z, float w) {
    current.add(m -> m.beam(rgb, x, y, z, X, Y, Z, w));
  }

  // Standalone textures include all frames in a vertical strip. Sample one full square
  // instead of squeezing the entire sculk animation onto each block face.
  private static final Map<String, Float> FRAME_HEIGHTS = new java.util.concurrent.ConcurrentHashMap<>();

  private static float frameHeight(Identifier id) {
    try (var in = new DataInputStream(Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).open())) {
      in.skipNBytes(16);
      int width = in.readInt(), height = in.readInt();
      return width > 0 && height >= width ? (float)width / height : 1;
    } catch (IOException missing) {
      return 1;
    }
  }

  void submit(PoseStack poses, SubmitNodeCollector collector, int light) {
    layers.forEach((name, draw) -> {
      if (draw.isEmpty()) return;
      submitLayer(poses, collector, light, name, mesh -> {
        for (var part : draw) part.accept(mesh);
      });
    });
  }

  // Standalone textures can silently fall back to the missing-texture checkerboard.
  private static final boolean VERIFY_MATERIALS = Boolean.getBoolean("examplemod.clientVisualQa");
  private static final java.util.Set<Identifier> VERIFIED = java.util.concurrent.ConcurrentHashMap.newKeySet();

  static void submitLayer(PoseStack poses, SubmitNodeCollector collector, int light,
      String name, Consumer<WorkshopMesh> draw) {
    boolean tile = !name.equals("metal");
    var texture = name.startsWith("workshop/")
        ? Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MODID, "textures/" + name + ".png")
        : tile ? Identifier.withDefaultNamespace("textures/block/" + name + ".png")
        : WorkshopMesh.TEXTURE;
    if (VERIFY_MATERIALS && !VERIFIED.contains(texture)) {
      if (Minecraft.getInstance().getResourceManager().getResource(texture).isEmpty())
        throw new IllegalStateException("Missing workshop material " + texture);
      VERIFIED.add(texture);
    }
    float height = switch (name) {
      case "sculk", "sea_lantern", "prismarine" ->
          FRAME_HEIGHTS.computeIfAbsent(name, key -> frameHeight(texture));
      default -> 1;
    };
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(texture), (pose, vertices) -> {
      var mesh = new WorkshopMesh(pose, vertices, light);
      mesh.tile = tile;
      mesh.frameHeight = height;
      draw.accept(mesh);
    });
  }
}
