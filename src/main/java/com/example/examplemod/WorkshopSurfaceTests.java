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
        if (plan.kind == WorkshopKind.UNVEILER && plan.layout == 1 && style == 1)
          test.archive();
      }
    }
  }

  private void archive() {
    // Both ends of the selector must reach the centre of the raised glass.
    for (choice = 0; choice < 16; choice++) {
      archiveAt(16, false);
      var lens = boxes.stream().filter(b -> b.y > 16 && b.y < 32 && b.X-b.x == 5 && b.Z-b.z == 5 && b.X < -8)
          .findFirst().orElseThrow();
      var mark = boxes.stream().filter(b -> b.y == 16 && b.Y == 17 && b.X-b.x == 2 && b.X <= -8)
          .findFirst().orElseThrow();
      if (lens.x+lens.X != mark.x+mark.X || lens.z+lens.Z != mark.z+mark.Z)
        throw new IllegalStateException("Reading glass missed offer " + choice);
    }
    for (int code : new int[]{1,8}) {
      choice = code;
      for (int tick = 0; tick <= 50; tick++) {
        archiveAt(tick, false);
        if (choice < 8 ? tick >= 23 && tick <= 28 : tick >= 30 && tick <= 39) {
          var die = boxes.stream().filter(b -> b.x == 13 && b.X == 19 && b.z == -4)
              .findFirst().orElseThrow();
          if (boxes.stream().noneMatch(b -> b.y == 18 && b.Y == die.y && b.z < -4 && b.Z > 4))
            throw new IllegalStateException("Archive die missed the seal at tick " + tick);
        }
      }
      // After reveal, lock is next. After lock, the sheet must stay rolled up.
      float end = roller();
      choice = code < 8 ? 8 : 0;
      archiveAt(0, false);
      if (roller() != end) throw new IllegalStateException("Map jumped at the end of " + code);
    }
    choice = 1;
    archiveAt(37, true);
    float exposed = roller();
    archiveAt(49, true);
    if (exposed != 28 || roller() != 42)
      throw new IllegalStateException("Reveal after lock must show the route, then rewind");
  }

  private void archiveAt(int tick, boolean afterLock) {
    boxes.clear();
    progress = tick / 50F;
    model(WorkshopKind.UNVEILER, 1, false, false, tick, tick != 0, afterLock);
  }

  private float roller() {
    return boxes.stream().filter(b -> b.x == -2 && b.X == 2 && b.z == 9 && b.Z == 13)
        .findFirst().orElseThrow().Y;
  }

  @Override public int design() { return design; }
  @Override public int choice() { return choice; }
  @Override public void material(String texture) { material = texture; }
  @Override public void flowToFront(int rgb, float x, float y, float z, float X, float Y, float Z) {
    if ("water_flow".equals(material) && x == -3 && X == 3 && Y == 25 && Z == 24)
      trough = true;
    box(rgb, x, y, z, X, Y, Z);
  }
  @Override public void box(int rgb, float x, float y, float z, float X, float Y, float Z) {
    if (x >= X || y >= Y || z >= Z) return;
    if ("packed_ice".equals(material) && x == -13 && X == -11 && Z == 33) frozenSteps++;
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
