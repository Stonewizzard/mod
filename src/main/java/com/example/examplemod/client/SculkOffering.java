package com.example.examplemod.client;

/** Branches reach up from the four corners of the tray. A confirmed offering
 * contracts to a beating core, then splits open along the same fissures. */
final class SculkOffering {
  // The two forks travel a different route around the silhouette of the real item.
  private static final String[] SHELL = {
      "....x..........", "....xo...xo....", "..x..xooox..x..", "..xoxxxxxo.ox..",
      "..oxxxxxxxxox..", ".oxxxaaxaaaxxo.", ".xxxahhaahhaxxx", "oxxxahhhhhaaxxo",
      "xxxoxaahhaaxxxx", "oxxoxxaahaxxxox", ".xoxxxxaaxxxox.", ".xxxxxoxxxoxox.",
      "xoxxxoxxxoxxxox", "xxxoxxx.xxxoxxx", "xxoxx.....xxoxx", "oxxx.......xxxo",
      "xxx.........xxx"
  };

  private static float ease(float t) {
    t = Math.clamp(t, 0F, 1F);
    return t * t * (3 - 2 * t);
  }

  static float bloom(WorkshopLayers m, float time, float t, boolean active, boolean corrupted) {
    float beat = .5F + .5F * (float) Math.sin(time * .18F);
    float lift = active ? ease(t / .37F) * ease((1 - t) / .27F) : 0;
    float y = 21 + .7F * beat + 3.5F * lift;
    if (corrupted && !active) return y;
    float spread = active ? ease((t-.06F) / .49F) * ease((1-t) / .33F) : 0;
    int tint = t > .60F && t < .70F ? 0xeaffeb : 0x53ffdf;
    for (int r = 0; r < SHELL.length; r++) {
      String row = SHELL[SHELL.length-1-r];
      for (int i = 0; i < row.length(); i++) {
        char pixel = row.charAt(i);
        if (pixel == '.') continue;
        int x = i - 7;
        float distance = r + (7 - Math.abs(x))*.75F + (x < 0 ? 1 : 0);
        float wave = 3 + beat*2 + 18*spread - distance;
        if (wave < 0) continue;
        // The sides turn back around the offering. A bright tip marks each advancing branch.
        int z = -4 - (r/6) + Math.max(0, Math.abs(x)-5);
        float left = x-.5F;
        m.material("sculk");
        m.box(0xffffff, left, 15+r, z, left+1, 16+r, Math.abs(x) >= 6 ? 4 : z+2);
        int light = switch (pixel) {
          case 'h' -> tint;
          case 'a' -> 0x009692;
          case 'o' -> wave < 3 ? 0x41daca : 0x116771;
          default -> wave < 1 && spread < .96F ? 0x34c9bb : 0;
        };
        if (light != 0) {
          m.material("white_concrete");
          m.glow(light, left, 15+r, z-.32F, left+1, 16+r, z);
        }
      }
    }
    // Draw attention to the live sensor on the right only while awaiting confirmation.
    if (!active) {
      m.material("white_concrete");
      for (int i = 0; i < 3; i++) {
        float phase = time / 26F + i / 3F;
        float t0 = phase - (float) Math.floor(phase);
        float size = 1 - t0;
        float x = 15.5F + (i - 1) * 2, height = 10.5F + t0 * 9;
        m.glow(i == 1 ? 0xc1fff3 : 0x2afaea, x, height, -1, x+size, height+size, -1+size);
      }
    }
    if (active) {
      m.material("white_concrete");
      for (int i = 0; i < 22; i++) {
        float s = ease((t - .55F - .016F * (i%7)) / .34F);
        if (s <= 0 || s >= 1) continue;
        float x = (i%2 == 0 ? -1 : 1) * (1 + s * (i%5 + 5));
        float top = 21 + i%7 + s * (3+i%9), z = -6 + s * (i%4 * 3 - 1);
        m.glow(i%3 == 0 ? 0xbbfffa : 0x0db7b2, x, top, z, x+1-s, top+1-s, z+1-s);
      }
    }
    return y;
  }
}
