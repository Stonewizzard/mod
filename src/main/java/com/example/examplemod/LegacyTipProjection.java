package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.Pose;

import java.util.Arrays;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Fit the sealed item art to a version 1 blade. This is a read-only color lookup. The original
 * profiles still define every collision, exposed edge, material, mask index and brush target.
 */
final class LegacyTipProjection {
  private static final String BRONZE = "examplemod:bronze";
  static final LegacyTipProjection NONE = new LegacyTipProjection(new int[0][]);
  private final int[][] bands;

  private LegacyTipProjection(int[][] bands) {
    this.bands = bands;
  }

  static String finish(ItemStack sample) {
    return sample.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
        .getCompoundOrEmpty("examplemod:sealed_tip").getStringOr("NativeFinish", BRONZE);
  }

  static LegacyTipProjection forSample(ItemStack sample, Pose pose) {
    if (pose == Pose.CORE || BRONZE.equals(finish(sample))) return NONE;
    var find = ArtifactProfile.read(sample).find();
    if (find != ArtifactProfile.Find.PICKAXE_LEFT && find != ArtifactProfile.Find.PICKAXE_RIGHT)
      return NONE;
    return project(TipArtwork.forSample(sample), pose == Pose.DIAGONAL,
        find == ArtifactProfile.Find.PICKAXE_RIGHT);
  }

  // The upright and flat casts share a profile. The diagonal cast rests on its tooth and heel,
  // so walk the source in diagonal slices from the tooth to the socket. Only opaque texels are
  // projected, even when the new item's outline has a chip missing from the old bronze shape.
  static LegacyTipProjection project(TipArtwork art, boolean diagonal, boolean right) {
    int size = TipArtwork.SIZE, count = 0;
    int[][] result = new int[2 * size - 1][];
    int[] column = new int[size];
    for (int u = diagonal ? 1 - size : 0; u < size; u++) {
      int n = 0;
      for (int v = 0; v < size; v++) {
        int x = diagonal ? u + v : u;
        int pixel = art.argb(right ? size - 1 - x : x, v);
        if ((pixel >>> 24) != 0) column[n++] = pixel & 0xffffff;
      }
      if (n > 0) result[count++] = Arrays.copyOf(column, n);
    }
    return count == 0 ? NONE : new LegacyTipProjection(Arrays.copyOf(result, count));
  }

  int color(Pose pose, double x, double y, double z) {
    if (this == NONE || pose == Pose.CORE) return -1;
    return switch (pose) {
      case FLAT -> sample(false, x - 3, z - 2);
      case UPRIGHT -> sample(false, 11 - y, 14 - x);
      case DIAGONAL -> sample(true, x - 2, 6 - y);
      default -> -1;
    };
  }

  private int sample(boolean arch, double u, double v) {
    int width = arch ? 12 : 11;
    int col = Math.clamp((int) Math.floor(u * bands.length / width), 0, bands.length - 1);
    double fraction = SpecimenTipShape.profileDepth(arch, u, v);
    int[] band = bands[col];
    return band[Math.clamp((int) Math.floor(fraction * band.length), 0, band.length - 1)];
  }
}
