package com.example.examplemod;

import java.util.ArrayList;
import java.util.List;

/** Regression for the flickering caps and straps. Adjacent blocks can touch, but two
 * outward faces cannot occupy the same pixels at the same depth. Inspect the actual
 * cuboids before batching by material, including the hanging parts in their rest pose. */
final class WorkshopSurfaceTests implements WorkshopGeometry {
  private record Box(float x, float y, float z, float X, float Y, float Z) {
    boolean fights(Box b) {
      return x < b.X && b.x < X && y < b.Y && b.y < Y && z < b.Z && b.z < Z
          && (x == b.x || y == b.y || z == b.z || X == b.X || Y == b.Y || Z == b.Z);
    }
  }

  private final int design;
  private final List<Box> boxes = new ArrayList<>();
  private final List<Box> packedIce = new ArrayList<>(), current = new ArrayList<>();
  private float surface;
  private final String name;
  private String material;
  private boolean trough;
  private int frozenSteps;
  private int choice, offset;
  private float progress;
  @Override public float progress() { return progress; }

  private WorkshopSurfaceTests(WorkshopPattern plan, int design) {
    this.design = design;
    name = plan.kind + "/" + plan.layout + " " + (char)('A' + design);
  }

  static void check(WorkshopPattern plan) {
    for (int style = plan.fixedDesign(); style <= (plan.singleDesign() ? plan.fixedDesign() : 2); style++) {
      var test = new WorkshopSurfaceTests(plan, style);
      if (plan.guardian()) {
        for (var layer : GuardianFoundryModel.layers(style)) {
          test.offset = switch (layer.part()) {
            case HOIST, BUCKET -> 7;
            default -> 0;
          };
          layer.draw().accept(test);
        }
        test.offset = 0;
        GuardianFoundryModel.suspension(test, GuardianFoundryModel.pose(WorkshopProcess.IDLE, 0));
      } else if (plan.press()) {
        for (var layer : IronPressModel.layers(style)) layer.draw(test);
      } else {
        test.model(plan.kind, plan.layout, false, false, 0, false);
        if (plan.kind == WorkshopKind.BATH && plan.layout == 1 && style == 0) {
          if (!test.trough || test.frozenSteps != 3)
            throw new IllegalStateException("Bluefall needs a forward current and three fixed ice steps");
          test.checkWash(plan);
        }
        test.boxes.clear();
        test.choice = 1;
        test.progress = 16F / 24;
        test.model(plan.kind, plan.layout, false, false, 16, true);
        if (plan.kind == WorkshopKind.TRANSFER && plan.layout == 1) {
          test.boxes.clear();
          test.choice = 16;
          test.model(plan.kind, plan.layout, false, false, 16, true);
        }
      }
    }
  }

  private boolean wet(float x, float y, float z) {
    return current.stream().anyMatch(b -> b.x <= x && x <= b.X && b.y <= y && y <= b.Y && b.z <= z && z <= b.Z);
  }

  private void checkWash(WorkshopPattern plan) {
    float previous = surface;
    for (int tick = 0; tick <= 50; tick++) {
      var frame = new WorkshopSurfaceTests(plan, 0);
      frame.progress = tick / 50F;
      frame.model(plan.kind, plan.layout, false, false, tick, true);
      if (!packedIce.equals(frame.packedIce) || !frame.trough)
        throw new IllegalStateException("Bluefall shifted the ice or stopped the channel at tick " + tick);
      if ((tick == 0 || tick >= 49) && !boxes.equals(frame.boxes))
        throw new IllegalStateException("Bluefall needs to match idle at tick " + tick);
      // The target is centered at y=17 and leans back 30 degrees. Probe just above its center.
      boolean contact = frame.wet(0,17.5F,.29F);
      boolean open = frame.wet(0,24,9);
      if (tick == 8 && (!frame.wet(0,28,23.5F) || open)
          || tick == 15 && (!open || !frame.wet(0,24,7.5F) || contact)
          || tick == 28 && (!contact || !frame.wet(-3.5F,15,0) || !frame.wet(3.5F,15,0))
          || tick == 36 && (open || !contact))
        throw new IllegalStateException("Bluefall lost the wash from pool to component at tick " + tick);
      if (frame.surface < surface || frame.surface > 14 || frame.surface > previous && !contact
          || tick == 32 && frame.surface <= surface || tick == 46 && frame.surface >= previous)
        throw new IllegalStateException("Bluefall bowl filled or drained out of sequence at tick " + tick);
      previous = frame.surface;
    }
  }

  @Override public int design() { return design; }
  @Override public int choice() { return choice; }
  @Override public void material(String texture) { material = texture; }
  @Override public void flowToFront(int rgb, float x, float y, float z, float X, float Y, float Z) {
    if ("water_flow".equals(material)) current.add(new Box(x,y,z,X,Y,Z));
    if ("water_flow".equals(material) && x == -3 && X == 3 && Y == 25 && Z == 24)
      trough = true;
    box(rgb, x, y, z, X, Y, Z);
  }
  @Override public void box(int rgb, float x, float y, float z, float X, float Y, float Z) {
    if (x >= X || y >= Y || z >= Z) return;
    if ("packed_ice".equals(material) && x == -13 && X == -11 && Z == 33) frozenSteps++;
    var box = new Box(x,y+offset,z,X,Y+offset,Z);
    if ("packed_ice".equals(material)) packedIce.add(box);
    if ("water_still".equals(material)) surface = Y;
    for (var other : boxes) if (other.fights(box))
      throw new IllegalStateException(name + " coplanar surfaces on " + box + " and " + other);
    boxes.add(box);
  }
  @Override public void glow(int rgb, float x, float y, float z, float X, float Y, float Z) {
    box(rgb,x,y,z,X,Y,Z);
  }

  @Override public void drum(int rgb, float x, float z, float bottom, float top, float radius) {
    throw new IllegalStateException(name + " needs a cylinder surface check");
  }
  @Override public void wheel(int rgb, float x, float y, float front, float back, float radius) {
    throw new IllegalStateException(name + " needs a disc surface check");
  }
  @Override public void beam(int rgb, float x, float y, float z, float X, float Y, float Z, float width) {
    throw new IllegalStateException(name + " needs an oriented surface check");
  }
}
