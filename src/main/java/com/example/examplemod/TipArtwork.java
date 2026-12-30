package com.example.examplemod;

import java.io.IOException;
import javax.imageio.ImageIO;
import net.minecraft.world.item.ItemStack;

/**
 * The study's physical silhouette and exposed faces share the loose item's exact native texels.
 * Read the bundled art, never a client's resource pack, so server hit tests agree with observers.
 */
public final class TipArtwork {
  public static final int SIZE = 32;
  private static final TipArtwork BRONZE = load("pickaxe_left_tip");
  private static final TipArtwork RIGHT = load("pickaxe_right_tip");
  private static final TipArtwork CORE = load("resonant_core");
  private final int[] pixels;

  private TipArtwork(int[] pixels) {
    this.pixels = pixels;
  }

  public static TipArtwork forSample(ItemStack sample) {
    if (ArtifactProfile.read(sample).find()==ArtifactProfile.Find.RESONANT_CORE) return CORE;
    return ArtifactProfile.read(sample).find() == ArtifactProfile.Find.PICKAXE_RIGHT ? RIGHT : BRONZE;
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
      throw new IllegalStateException("Cannot read pickaxe tip " + path, e);
    }
    throw new IllegalStateException("Missing or invalid pickaxe tip " + path);
  }
}
