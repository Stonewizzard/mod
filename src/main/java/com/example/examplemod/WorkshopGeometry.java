package com.example.examplemod;

/** Shared by the tessellator and the server-side collision calculations. No client references. */
public interface WorkshopGeometry {
  default float progress() { return 0; }
  default int design() { return 0; }
  default int choice() { return 0; }
  /** Subsequent surfaces use this block texture at one texel per pixel. */
  default void material(String texture) {}
  void box(int rgb, float x, float y, float z, float X, float Y, float Z);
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

  /** Temporary, full-bright silk. It never changes the pick or collision shape. */
  default void web(SpindlePose pose) { SpindleWeb.spin(this, pose); }

  default void thread(int rgb, float x, float y, float z, float X, float Y, float Z, float width) {
    beam(-rgb, x, y, z, X, Y, Z, width);
  }

  /** A rigid leg section in the XY plane. The center line starts at (x,y)
   * and runs along (dx,dy). The perpendicular (wx,wy) spans half its width. */
  record Limb(float x, float y, float z, float dx, float dy, float depth, float wx, float wy) {
    void bounds(WorkshopGeometry model, int rgb, int slices) {
      float w = Math.abs(wx), h = Math.abs(wy);
      for (int i = 0; i < slices; i++) {
        float a = x + dx*i/slices, b = x + dx*(i+1)/slices;
        model.box(rgb, Math.min(a,b)-w, y+dy*i/slices-h, z,
            Math.max(a,b)+w, y+dy*(i+1)/slices+h, z+depth);
      }
    }
  }

  default void limb(int rgb, Limb part) { part.bounds(this, rgb, 1); }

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
      case TRANSFER -> {
        if (layout == 1) TransferDesigns.build(this, time, active);
        else LegacyTransfer.build(this, time, active);
      }
    }
  }
}
