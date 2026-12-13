package com.example.examplemod.client;

/** Low carved conductors follow the actual floor pattern. Four glazed lenses remain common. */
final class WorkshopCircuit {
  private static final int SLATE = 0x343140, EDGE = 0x645d67, GOLD = 0xf3b75a, COPPER = 0x965332;

  static void build(WorkshopMesh m, boolean ring, float time, boolean active) {
    int glow = ring ? 0x67ffcd : 0xffb453;
    int enamel = ring ? 0x2c7c79 : 0xb6582a;
    for (int i = 0; i < 4; i++) {
      int x = i == 0 ? 1 : i == 2 ? -1 : 0;
      int z = i == 1 ? 1 : i == 3 ? -1 : 0;
      m.drum(SLATE, x * 32, z * 32, 0, 10, 8.25F);
      m.drum(COPPER, x * 32, z * 32, 10, 12, 7.8F);
      m.drum(GOLD, x * 32, z * 32, 12, 13, 6.4F);
      m.drum(enamel, x * 32, z * 32, 13, 14, 5.8F);
      for (int j = 0; j < 2; j++) {
        int u = ring ? 30 : 16;
        int v = ring ? (j == 0 ? -14 : 14) : j * 16;
        float cx = u * x - v * z, cz = u * z + v * x;
        m.drum(SLATE, cx, cz, 0, 9, 8);
        m.drum(EDGE, cx, cz, 9, 10, 7);
        m.drum(enamel, cx, cz, 10, 11, 6);
        m.drum(GOLD, cx, cz, 11, 12, 3);
      }
      if (!ring) {
        m.beam(COPPER, x * 7, 10, z * 7, x * 29, 10, z * 29, 5);
        m.beam(glow, x * 7, 12, z * 7, x * 29, 12, z * 29, 1.5F);
      }
    }
    int steps = ring ? 24 : 4;
    double start = ring ? 0 : Math.PI / 4;
    float radius = ring ? 32 : 22.62F;
    for (int i = 0; i < steps; i++) {
      double a = start + i * Math.PI * 2 / steps, b = start + (i+1) * Math.PI * 2 / steps;
      float x = radius * (float) Math.cos(a), z = radius * (float) Math.sin(a);
      float X = radius * (float) Math.cos(b), Z = radius * (float) Math.sin(b);
      m.beam(SLATE, x, 6, z, X, 6, Z, 8);
      m.beam(COPPER, x, 10, z, X, 10, Z, 4);
      m.beam(enamel, x, 12, z, X, 12, Z, 2);
      float w = (float) (Math.sin(time * (active ? .3 : .07) - a * 4) * .38 + 1);
      m.glow(glow, x-w, 12, z-w, x+w, 13.75F, z+w);
    }
    m.drum(SLATE, 16, 0, 13, 18, 7);
    m.drum(COPPER, 16, 0, 18, 34, 4);
    m.drum(GOLD, 16, 0, 32, 34, 5);
    m.beam(enamel, 16, 35, 0, 16, 35, -16, 6);
    m.beam(GOLD, 16, 37, -1, 16, 37, -16, 3);
    m.wheel(SLATE, 16, 37, -21, -12, 6);
    m.wheel(COPPER, 16, 37, -22, -21, 5);
    m.wheel(GOLD, 16, 37, -23, -22, 3);
    m.glow(glow, 15, 36, -23.1F, 17, 38, -23);
  }
}
