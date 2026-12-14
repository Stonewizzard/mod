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
  private final String name;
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
      } else if (plan.press()) {
        for (var layer : IronPressModel.layers(style)) layer.draw(test);
      } else {
        test.model(plan.kind, plan.layout, false, false, 0, false);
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

  @Override public int design() { return design; }
  @Override public int choice() { return choice; }
  @Override public void box(int rgb, float x, float y, float z, float X, float Y, float Z) {
    if (x >= X || y >= Y || z >= Z) return;
    var box = new Box(x,y+offset,z,X,Y+offset,Z);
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
