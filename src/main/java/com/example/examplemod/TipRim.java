package com.example.examplemod;

import static com.example.examplemod.TipArtwork.SIZE;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Continue the native outline across stair steps in the collision raster. */
final class TipRim {
  // One cell diagonal at 3/8 of a cell per source texel fits inside this padding.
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
    for (int y = -PAD; y < SIZE + PAD; y++)
      for (int x = -PAD; x < SIZE + PAD; x++) {
        if ((art.argb(x, y) >>> 24) != 0) continue;
        int best = -1;
        int distance = Integer.MAX_VALUE;
        for (int v = Math.max(0, y - PAD); v <= Math.min(SIZE - 1, y + PAD); v++)
          for (int u = Math.max(0, x - PAD); u <= Math.min(SIZE - 1, x + PAD); u++) {
            int d = (u - x) * (u - x) + (v - y) * (v - y);
            if (d > distance || (art.argb(u, v) >>> 24) == 0) continue;
            int edge = edge(art, u, v);
            if (d < distance || luma(edge) < luma(best)) best = edge;
            distance = d;
          }
        colors[(y + PAD) * EDGE + x + PAD] = best;
      }
  }

  // Keep the outline continuous past a one-pixel glint. Only border pixels within a
  // single step of this lip can supply its shadow. This never changes the face itself.
  private static int edge(TipArtwork art, int u, int v) {
    int best = art.argb(u, v) & 0xffffff;
    for (int j = v - 1; j <= v + 1; j++)
      for (int i = u - 1; i <= u + 1; i++) {
        int c = art.argb(i, j);
        if ((c >>> 24) == 0 || luma(c) >= luma(best)) continue;
        if ((art.argb(i - 1, j) >>> 24) == 0 || (art.argb(i + 1, j) >>> 24) == 0
            || (art.argb(i, j - 1) >>> 24) == 0 || (art.argb(i, j + 1) >>> 24) == 0)
          best = c & 0xffffff;
      }
    return best;
  }

  private static int luma(int c) {
    return 54 * (c >> 16 & 255) + 183 * (c >> 8 & 255) + 19 * (c & 255);
  }
}
