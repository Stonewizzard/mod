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
  boolean wrapped;
  @Override public boolean cocoon() { return wrapped; }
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

  @Override public void quad(int rgb, float... points) {
    current.add(m -> m.quad(rgb, points));
  }

  @Override public void box(int rgb, float x, float y, float z, float X, float Y, float Z) {
    current.add(m -> m.box(rgb, x, y, z, X, Y, Z));
  }

  @Override public void flowToFront(int rgb, float x, float y, float z, float X, float Y, float Z) {
    current.add(m -> m.flowToFront(rgb, x, y, z, X, Y, Z));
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

  @Override public void thread(int rgb, float x, float y, float z, float X, float Y, float Z, float w) {
    current.add(m -> m.thread(rgb, x, y, z, X, Y, Z, w));
  }

  @Override public void sheet(SilkVertex a, SilkVertex b, SilkVertex c, SilkVertex d) {
    current.add(m -> m.sheet(a, b, c, d));
  }

  @Override public void limb(int rgb, Limb part) {
    current.add(m -> m.limb(rgb, part));
  }

  @Override public void link(int rgb, Link part) {
    current.add(m -> m.link(rgb, part));
  }

  // Entity geometry samples the original vertical texture strip. Follow the pack's
  // actual frame order (including the reversing lava pool) on the level clock.
  private record Strip(int count, int duration, int[] order) {
    static final Strip STATIC = new Strip(1, 1, new int[] {0});

    static Strip read(Identifier id) {
      var resources = Minecraft.getInstance().getResourceManager();
      try (var in = new DataInputStream(resources.getResourceOrThrow(id).open())) {
        in.skipNBytes(16);
        int width = in.readInt(), height = in.readInt();
        if (width <= 0 || height <= width || height % width != 0) return STATIC;
        int count = height / width, duration = 1;
        int[] frames = java.util.stream.IntStream.range(0, count).toArray();
        var meta = resources.getResource(Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath() + ".mcmeta"));
        if (meta.isPresent()) {
          try (var reader = new java.io.InputStreamReader(meta.get().open(), java.nio.charset.StandardCharsets.UTF_8)) {
            var json = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animation");
            if (json != null && json.has("frametime")) duration = Math.max(1, json.get("frametime").getAsInt());
            if (json != null && json.has("frames")) {
              var list = new ArrayList<Integer>();
              for (var entry : json.getAsJsonArray("frames")) {
                int index = entry.isJsonObject() ? entry.getAsJsonObject().get("index").getAsInt() : entry.getAsInt();
                if (index >= 0 && index < count) list.add(index);
              }
              if (!list.isEmpty()) frames = list.stream().mapToInt(Integer::intValue).toArray();
            }
          }
        }
        return new Strip(count, duration, frames);
      } catch (IOException | RuntimeException invalidPack) {
        return STATIC;
      }
    }
  }

  private static final Map<Identifier, Strip> STRIPS = new java.util.concurrent.ConcurrentHashMap<>();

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
    var texture = name.startsWith("workshop/") || name.startsWith("block/")
        ? Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MODID, "textures/" + name + ".png")
        : tile ? Identifier.withDefaultNamespace("textures/block/" + name + ".png")
        : WorkshopMesh.TEXTURE;
    if (VERIFY_MATERIALS && !VERIFIED.contains(texture)) {
      if (Minecraft.getInstance().getResourceManager().getResource(texture).isEmpty())
        throw new IllegalStateException("Missing workshop material " + texture);
      VERIFIED.add(texture);
    }
    var strip = switch (name) {
      case "sculk", "sea_lantern", "prismarine", "lava_flow", "lava_still", "water_flow", "water_still",
          "magma", "soul_fire_0", "fire_0" -> STRIPS.computeIfAbsent(texture, Strip::read);
      default -> Strip.STATIC;
    };
    var level = Minecraft.getInstance().level;
    int frame = strip.count == 1 || level == null ? 0
        : strip.order[Math.floorMod(level.getGameTime() / strip.duration, strip.order.length)];
    boolean foliage = name.startsWith("pale_hanging_moss") || name.equals("pale_oak_leaves");
    var type = name.equals("cobweb") ? RenderTypes.entityCutout(texture)
        : foliage ? RenderTypes.entityCutoutCull(texture) : RenderTypes.entitySolid(texture);
    collector.submitCustomGeometry(poses, type, (pose, vertices) -> {
      var mesh = new WorkshopMesh(pose, vertices, light);
      mesh.tile = tile;
      mesh.spindleWrap = name.equals("workshop/spindle_wrap");
      mesh.frameHeight = 1F / strip.count;
      mesh.frame = frame;
      mesh.flow = name.endsWith("_flow");
      mesh.litGlass = name.equals("workshop/moon_lit");
      mesh.printedMap = name.equals("workshop/archive_island") || name.equals("workshop/reveal3_atlas");
      draw.accept(mesh);
    });
  }
}
