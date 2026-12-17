package com.example.examplemod;

/** Shared by the tessellator and the server-side collision calculations. No client references. */
public interface WorkshopGeometry {
  default float progress() { return 0; }
  default int design() { return 0; }
  default int choice() { return 0; }
  /** Subsequent surfaces use this block texture at one texel per pixel. */
  default void material(String texture) {}
  void box(int rgb, float x, float y, float z, float X, float Y, float Z);
  /** Closed strips of bark and tapered roots share their extent with the picking mesh. */
  default void quad(int rgb, float... p) {
    float x = p[0], y = p[1], z = p[2], X = x, Y = y, Z = z;
    for (int i = 3; i < 12; i += 3) {
      x = Math.min(x, p[i]); X = Math.max(X, p[i]);
      y = Math.min(y, p[i+1]); Y = Math.max(Y, p[i+1]);
      z = Math.min(z, p[i+2]); Z = Math.max(Z, p[i+2]);
    }
    box(rgb, x, y, z, X, Y, Z);
  }
  /** Four joined sides. The open throat must remain visible from below. */
  default void squareRing(int color, float y, float top, float r, float inner) {
    for (int i = 0; i < 4; i++) {
      int a = i == 0 || i == 3 ? 1 : -1, b = i < 2 ? 1 : -1;
      float x = a*r, z = b*r, X = -b*r, Z = a*r;
      float u = a*inner, v = b*inner, U = -b*inner, V = a*inner;
      quad(color, x,y,z, x,top,z, X,top,Z, X,y,Z);
      quad(color, U,y,V, U,top,V, u,top,v, u,y,v);
      quad(color, u,y,v, x,y,z, X,y,Z, U,y,V);
      quad(color, u,top,v, U,top,V, X,top,Z, x,top,z);
    }
  }
  /** Water, spray and other details that never block the player or catch the cursor. */
  default void effect(int rgb, float x, float y, float z, float X, float Y, float Z) {
    box(rgb, x, y, z, X, Y, Z);
  }
  /** Unpickable water running toward the operator on top and down on the sides. */
  default void flowToFront(int rgb, float x, float y, float z, float X, float Y, float Z) {
    effect(rgb, x, y, z, X, Y, Z);
  }
  default void luminousEffect(int rgb, float x, float y, float z, float X, float Y, float Z) {
    glow(rgb, x, y, z, X, Y, Z);
  }
  void glow(int rgb, float x, float y, float z, float X, float Y, float Z);
  void drum(int rgb, float x, float z, float bottom, float top, float radius);
  void wheel(int rgb, float x, float y, float front, float back, float radius);
  void beam(int rgb, float x, float y, float z, float X, float Y, float Z, float width);

  default void model(WorkshopKind kind, int layout, boolean hot, boolean cold, float time, boolean active) {
    switch (kind) {
      case STILL, FOUNDRY -> WorkshopHeavy.build(this, kind, hot, cold, time);
      case ARRAY -> {
        if (layout == 2) SpiritArray.willow(this, time, active);
        else if (layout == 7 || layout == WorkshopPattern.SPINDLE)
          SpiderWorkshops.build(this, time, active, layout == 7);
        else if (layout == 1 || layout == 9) RepairWorkshops.build(this, time, active);
        else WorkshopCircuit.build(this, layout % 2 == 0, time, active);
      }
      case INFLUENCE, SCULK -> {
        if (kind == WorkshopKind.SCULK && layout == 1) SculkTemple.build(this, time, active);
        else DeepWorkshops.build(this, kind, time, active);
      }
      case BATH -> {
        if (layout == 1) RelicWorkshops.build(this, kind, time, active);
        else LegacyBath.build(this, kind, time, active);
      }
      case UNVEILER -> {
        if (layout == 1) UnveilingDesigns.build(this, time, active);
        else LegacyUnveiling.build(this, time, active);
      }
      case BELL -> BellModel.bounds(this, BellMotion.sample(active ? progress() : 0));
      case TRANSFER -> {
        if (layout == 1) TransferDesigns.build(this, time, active);
        else LegacyTransfer.build(this, time, active);
      }
    }
  }
}
