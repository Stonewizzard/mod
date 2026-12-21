package com.example.examplemod;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.phys.AABB;

/** Hold the ambient clock still so only the confirmed deposit changes the lights. */
final class WillowMotionTests implements WorkshopGeometry {
  private final Map<AABB, Integer> lights = new HashMap<>();
  private final float progress;

  private WillowMotionTests(int tick, boolean active) {
    progress = tick / 24F;
    model(WorkshopKind.ARRAY, 2, false, false, 0, active);
  }

  static void check() {
    var idle = new WillowMotionTests(0, false);
    int root = -1, trunk = -1, lamp = -1;
    boolean lit = false;
    for (int tick = 0; tick <= 24; tick++) {
      var frame = new WillowMotionTests(tick, true);
      if ((tick == 0 || tick >= 23) && !frame.lights.equals(idle.lights))
        throw new IllegalStateException("Soul Willow must match idle at tick " + tick);
      // Probe inside the root cup, trunk inlay and working lantern without fixing their colors.
      if (root < 0 && frame.changed(idle, 0,12.5,-1)) root = tick;
      if (trunk < 0 && frame.changed(idle, 1,22.5,8.5)) trunk = tick;
      boolean now = frame.changed(idle, 16,36,-16);
      if (now && !lit) {
        if (lamp >= 0) throw new IllegalStateException("Soul Willow repeated the lantern pulse");
        lamp = tick;
      }
      lit = now;
    }
    if (root < 0 || trunk <= root || lamp <= trunk)
      throw new IllegalStateException("Expected root, trunk, then lantern. Saw ticks " + root + ", " + trunk + ", " + lamp);
  }

  private boolean changed(WillowMotionTests idle, double x, double y, double z) {
    for (var box : idle.lights.keySet())
      if (box.contains(x,y,z) && lights.containsKey(box)) return !idle.lights.get(box).equals(lights.get(box));
    throw new IllegalStateException("Missing or displaced Soul Willow light at " + x + ", " + y + ", " + z);
  }

  @Override public float progress() { return progress; }
  @Override public void glow(int rgb, float x, float y, float z, float X, float Y, float Z) {
    lights.put(new AABB(x,y,z,X,Y,Z), rgb);
  }
  @Override public void box(int rgb, float x, float y, float z, float X, float Y, float Z) {}
  @Override public void drum(int rgb, float x, float z, float bottom, float top, float radius) {}
  @Override public void wheel(int rgb, float x, float y, float front, float back, float radius) {}
  @Override public void beam(int rgb, float x, float y, float z, float X, float Y, float Z, float width) {}
}
