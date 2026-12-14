package com.example.examplemod.client;

/** The altar reaches for an offering as soon as it lands. Only a confirmed treatment
 * closes the shell. All motion follows the existing server timer, including on reload. */
final class SculkOffering {
  private static float ease(float t) {
    t = Math.clamp(t, 0F, 1F);
    return t * t * (3 - 2 * t);
  }

  static float bloom(WorkshopLayers m, float time, float t, boolean active, boolean corrupted) {
    float beat = .5F + .5F * (float) Math.sin(time * .18F);
    float lift = active ? ease(t / .32F) * ease((1 - t) / .25F) : 0;
    float y = 21 + .7F * beat + 4 * lift;
    if (corrupted && !active) return y;
    // Two rows of uneven fingers close from outside in. The item leans 30 degrees,
    // so the front skin travels toward the player as it climbs the offering.
    float growth = active ? ease(t / .59F) * ease((1 - t) / .32F) : 0;
    for (int col = 0; col < 7; col++) {
      int x = 2 * col - 7;
      int edge = Math.abs(col - 3);
      int reach = edge == 3 ? 3 + Math.round(2 * beat) : 1;
      int h = reach + Math.round(growth * (16 - reach + edge) - (1 - growth) * (3-edge));
      int split = (col % 2 == 0 ? 9 : 7);
      for (int row = 0; row < h; row++) {
        int z = row < split ? -5 : row < 12 ? -6 : -7;
        m.material("sculk");
        m.box(0xffffff, x, 15+row, z, x+2, 16+row, edge == 3 || row < 3 ? 4 : z+2);
        if (row == h-1 || (row + col*3) % 7 == 1) {
          m.material("white_concrete");
          m.glow(row == h-1 ? 0x65f5db : 0x139896, x, 15+row, z-.33F, x+1, 16+row, z);
        }
      }
    }
    if (active) {
      // The seed breaks into square spores when the shell splits.
      m.material("white_concrete");
      for (int i = 0; i < 12; i++) {
        float s = ease((t - .52F - .025F * (i%5)) / .34F);
        if (s <= 0 || s >= 1) continue;
        float x = (i%2 == 0 ? -1 : 1) * (2 + s * (i%5 + 4));
        float top = 24 + i%4 + s * 9, z = -7 + s * (i%3 * 3);
        m.glow(i%3 == 0 ? 0xbbfffa : 0x0db7b2, x, top, z, x+1-s, top+1-s, z+1-s);
      }
    }
    return y;
  }
}
