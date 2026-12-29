package com.example.examplemod;

import static com.example.examplemod.TipArtwork.SIZE;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Extend the native blade's edge material over the stair steps of its collision raster. */
final class TipRim {
  // A sample cannot be farther than one cell diagonal from the texel which filled that cell.
  // At 3/8 of a cell per texel this requires at most five pixels of padding.
  private static final int PAD = 5, EDGE = SIZE + 2 * PAD;
  private static final Map<TipArtwork, TipRim> CACHE = new ConcurrentHashMap<>();
  private final int[] colors = new int[EDGE * EDGE];

  static int sample(TipArtwork art, int x, int y) {
    int direct = art.argb(x, y);
    if ((direct >>> 24) != 0) return direct & 0xffffff;
    if (x < -PAD || x >= SIZE + PAD || y < -PAD || y >= SIZE + PAD) return -1;
    return CACHE.computeIfAbsent(art, TipRim::new).colors[(y + PAD) * EDGE + x + PAD];
  }

  private TipRim(TipArtwork art) {
    // Ignore one-pixel glints when carrying a material over the sides. The median of the
    // interior cross is still one of the artist's exact colors. No source pixel is changed.
    int[] inside = new int[SIZE * SIZE];
    for (int y = 1; y < SIZE - 1; y++)
      for (int x = 1; x < SIZE - 1; x++)
        inside[y * SIZE + x] = middle(art, x, y);
    for (int y = -PAD; y < SIZE + PAD; y++)
      for (int x = -PAD; x < SIZE + PAD; x++) {
        if ((art.argb(x, y) >>> 24) != 0) continue;
        int closest = -1, distance = Integer.MAX_VALUE;
        for (int j = Math.max(0, y - PAD); j <= Math.min(SIZE - 1, y + PAD); j++)
          for (int i = Math.max(0, x - PAD); i <= Math.min(SIZE - 1, x + PAD); i++) {
            int d = square(i - x) + square(j - y);
            if (d < distance && (art.argb(i, j) >>> 24) != 0) {
              closest = j * SIZE + i;
              distance = d;
            }
          }
        int index = (y + PAD) * EDGE + x + PAD;
        colors[index] = closest < 0 ? -1 : edge(art, inside, closest, x, y) & 0xffffff;
      }
  }

  private static int square(int n) {
    return n * n;
  }

  private static int edge(TipArtwork art, int[] inside, int nearest, int x, int y) {
    int u = nearest % SIZE, v = nearest / SIZE;
    int edge = art.argb(u, v), distance = Integer.MAX_VALUE;
    // Keep thin teeth local. The other lip of a narrow gap can belong to another material.
    for (int j = Math.max(1, v - 2); j <= Math.min(SIZE - 2, v + 2); j++)
      for (int i = Math.max(1, u - 2); i <= Math.min(SIZE - 2, u + 2); i++) {
        int pixel = inside[j * SIZE + i];
        if (pixel == 0 || square(i - u) + square(j - v) > 5) continue;
        int d = square(i - x) + square(j - y);
        if (d < distance) {
          edge = pixel;
          distance = d;
        }
      }
    return edge;
  }

  private static int middle(TipArtwork art, int x, int y) {
    int[] colors = {art.argb(x, y), art.argb(x - 1, y), art.argb(x + 1, y),
        art.argb(x, y - 1), art.argb(x, y + 1)};
    long[] order = new long[5];
    for (int i = 0; i < colors.length; i++) {
      int c = colors[i];
      if ((c >>> 24) == 0) return 0;
      int luma = 54 * (c >> 16 & 255) + 183 * (c >> 8 & 255) + 19 * (c & 255);
      order[i] = ((long) luma << 32) | Integer.toUnsignedLong(c);
    }
    Arrays.sort(order);
    return (int) order[2];
  }
}
