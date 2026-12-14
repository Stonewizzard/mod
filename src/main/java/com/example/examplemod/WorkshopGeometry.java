package com.example.examplemod;

/** Shared by the tessellator and the server-side collision calculations. No client references. */
public interface WorkshopGeometry {
  void box(int rgb, float x, float y, float z, float X, float Y, float Z);
  void glow(int rgb, float x, float y, float z, float X, float Y, float Z);
  void drum(int rgb, float x, float z, float bottom, float top, float radius);
  void wheel(int rgb, float x, float y, float front, float back, float radius);
  void beam(int rgb, float x, float y, float z, float X, float Y, float Z, float width);

  default void model(WorkshopKind kind, int layout, boolean hot, boolean cold, float time, boolean active) {
    switch (kind) {
      case STILL, FOUNDRY -> WorkshopHeavy.build(this, kind, hot, cold, time);
      case ARRAY -> WorkshopCircuit.build(this, layout == 0, time, active);
      default -> WorkshopSpecialty.build(this, kind, time, active);
    }
  }
}
