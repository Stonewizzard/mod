package com.example.examplemod;

/** Shared by the tessellator and the server-side collision calculations. No client references. */
public interface WorkshopGeometry {
  default boolean cocoon() { return false; }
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

  /** Temporary, full-bright silk. It never changes the pick or collision shape. */
  default void web(SpindlePose pose) { SpindleWeb.spin(this, pose); }

  default void thread(int rgb, float x, float y, float z, float X, float Y, float Z, float width) {
    beam(-rgb, x, y, z, X, Y, Z, width);
  }

  /** One corner of the folding cobweb, with coordinates in model pixels and texels. */
  record SilkVertex(float x, float y, float z, float u, float v) {}
  default void sheet(SilkVertex a, SilkVertex b, SilkVertex c, SilkVertex d) {}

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

  /** Rigid section reaching out of the XY plane. The endpoints are cap centers.
   * W and V are the half-width and half-depth vectors shared by mesh and bounds. */
  record Link(float x, float y, float z, float dx, float dy, float dz,
              float wx, float wy, float vx, float vy, float vz) {
    boolean contains(float px, float py, float pz, float margin) {
      float a = px-x, b = py-y, c = pz-z;
      float d = a*dx + b*dy + c*dz, dd = dx*dx + dy*dy + dz*dz;
      float ww = wx*wx + wy*wy, vv = vx*vx + vy*vy + vz*vz;
      return d >= -margin*Math.sqrt(dd) && d <= dd + margin*Math.sqrt(dd)
          && Math.abs(a*wx + b*wy) <= ww + margin*Math.sqrt(ww)
          && Math.abs(a*vx + b*vy + c*vz) <= vv + margin*Math.sqrt(vv);
    }

    void bounds(WorkshopGeometry model, int rgb, int slices) {
      float rx = Math.abs(wx) + Math.abs(vx) + Math.abs(dx)/(2*slices);
      float ry = Math.abs(wy) + Math.abs(vy) + Math.abs(dy)/(2*slices);
      float rz = Math.abs(vz) + Math.abs(dz)/(2*slices);
      for (int i = 0; i < slices; i++) {
        float t = (i+.5F)/slices;
        float cx = x + dx*t, cy = y + dy*t, cz = z + dz*t;
        model.box(rgb, cx-rx, cy-ry, cz-rz, cx+rx, cy+ry, cz+rz);
      }
    }
  }

  default void link(int rgb, float x, float y, float z, float X, float Y, float Z,
      float width, float depth) {
    float dx = X-x, dy = Y-y, dz = Z-z;
    float xy = (float)Math.hypot(dx,dy), length = (float)Math.hypot(xy,dz);
    if (width <= 0 || depth <= 0 || length < .001F) return;
    // Keep the width in the front plane as the arm swings through horizontal.
    // For a pure depth axis either lateral orientation is valid. Choose +X.
    float u = xy == 0 ? 1 : dy/xy, v = xy == 0 ? 0 : -dx/xy;
    float k = depth/(2*length);
    link(rgb, new Link(x,y,z,dx,dy,dz, u*width/2,v*width/2, v*dz*k,-u*dz*k,xy*k));
  }

  default void link(int rgb, Link part) { part.bounds(this, rgb, 1); }

  default void model(WorkshopKind kind, int layout, boolean hot, boolean cold, float time, boolean active) {
    model(kind, layout, hot, cold, time, active, false);
  }

  default void model(WorkshopKind kind, int layout, boolean hot, boolean cold, float time, boolean active,
                     boolean revealAfterLock) {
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
        if (layout == 1) UnveilingDesigns.build(this, time, active, revealAfterLock);
        else LegacyUnveiling.build(this, time, active);
      }
      case GRAFTING -> {
        GraftingModel.base(this);
        GraftingModel.moving(this, active ? progress() : 0);
      }
      case BELL -> BellModel.bounds(this, BellMotion.sample(active ? progress() : 0));
      case TRANSFER -> {
        if (layout == 1) TransferDesigns.build(this, time, active);
        else LegacyTransfer.build(this, time, active);
      }
    }
  }
}
