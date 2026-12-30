package com.example.examplemod;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.world.item.ItemStack;

/**
 * The study's physical silhouette and exposed faces share the loose item's exact native texels.
 * Read the bundled first frame, never a client's resource pack, so server hit tests agree.
 */
public final class TipArtwork {
  public static final int SIZE = 32;
  private static final Map<String, Map<String, TipArtwork>> ART = load();
  private static final TipArtwork CORE = load("resonant_core");
  private final int[] pixels;

  private TipArtwork(int[] pixels) {
    this.pixels = pixels;
  }

  public static TipArtwork forSample(ItemStack sample) {
    if (ArtifactProfile.read(sample).find()==ArtifactProfile.Find.RESONANT_CORE) return CORE;
    var right = ArtifactProfile.read(sample).find() == ArtifactProfile.Find.PICKAXE_RIGHT;
    var choices = ART.get(right ? "right_tip" : "left_tip");
    return choices.getOrDefault(SpecimenTip.sealedFinish(sample), choices.get(PickaxeFinishes.ORIGINAL));
  }

  /** Top-left origin, x rightwards and y downwards. Transparent and out-of-range samples are zero. */
  public int argb(int x, int y) {
    return x < 0 || x >= SIZE || y < 0 || y >= SIZE ? 0 : pixels[y * SIZE + x];
  }

  private static TipArtwork load(String name) {
    String path = "/assets/examplemod/textures/item/" + name + ".png";
    try (var stream = TipArtwork.class.getResourceAsStream(path)) {
      if (stream != null) {
        var image = ImageIO.read(stream);
        if (image != null && image.getWidth() == SIZE && image.getHeight() >= SIZE)
          return new TipArtwork(image.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE));
      }
    } catch (IOException e) {
      throw new IllegalStateException("Cannot read core artwork " + path, e);
    }
    throw new IllegalStateException("Missing or invalid core artwork " + path);
  }

  private static Map<String, Map<String, TipArtwork>> load() {
    String path = "/assets/examplemod/pickaxe_tip_pixels.json";
    try (var input = TipArtwork.class.getResourceAsStream(path)) {
      if (input == null) throw new IOException("Missing " + path);
      var json = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
      var result = new HashMap<String, Map<String, TipArtwork>>();
      for (var slot : json.entrySet()) {
        var choices = new HashMap<String, TipArtwork>();
        for (var entry : slot.getValue().getAsJsonObject().entrySet()) {
          var pixels = new int[SIZE * SIZE];
          int i = 0;
          for (var row : entry.getValue().getAsJsonArray()) {
            var data = ByteBuffer.wrap(Base64.getDecoder().decode(row.getAsString()));
            while (data.hasRemaining()) pixels[i++] = Integer.rotateRight(data.getInt(), 8);
          }
          if (i != pixels.length) throw new IOException("Invalid dimensions for " + entry.getKey());
          choices.put(entry.getKey(), new TipArtwork(pixels));
        }
        if (!choices.containsKey(PickaxeFinishes.ORIGINAL)) throw new IOException("Missing original tip");
        result.put(slot.getKey(), Map.copyOf(choices));
      }
      return Map.copyOf(result);
    } catch (IOException e) {
      throw new IllegalStateException("Cannot load embedded tip pixels", e);
    }
  }
}
