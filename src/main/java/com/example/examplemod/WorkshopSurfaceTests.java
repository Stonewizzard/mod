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

    boolean contains(float a, float b, float c) {
      return x <= a && a <= X && y <= b && b <= Y && z <= c && c <= Z;
    }

    boolean touchesFace(Box b) {
      float dx = Math.min(X,b.X) - Math.max(x,b.x);
      float dy = Math.min(Y,b.Y) - Math.max(y,b.y);
      float dz = Math.min(Z,b.Z) - Math.max(z,b.z);
      return dx == 0 && dy > 0 && dz > 0 || dy == 0 && dx > 0 && dz > 0 || dz == 0 && dx > 0 && dy > 0;
    }
  }

  private final int design;
  private final List<Box> boxes = new ArrayList<>();
  private List<Box> realmPath;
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
        if (plan.kind == WorkshopKind.INFLUENCE && plan.layout == 0 && style == 0)
          test.kingdoms();
        if (plan.kind == WorkshopKind.ARRAY && plan.layout == 2 && style == 0)
          WillowMotionTests.check();
      }
    }
  }

  // Both paths are drawn in order from their well towards the one displayed
  // component. They can detach from the well only after reaching the item.
  private void kingdoms() {
    realmPath = new ArrayList<>();
    for (choice = 0; choice <= 1; choice++) {
      int contact = 0;
      for (int tick = 0; tick <= 50; tick++) {
        boxes.clear();
        realmPath.clear();
        progress = tick / 50F;
        model(WorkshopKind.INFLUENCE, 0, false, false, tick, true);
        if (realmPath.isEmpty() && (tick < 5 || tick > 47)) continue;
        String pose = name + " choice " + choice + " tick " + tick;
        if (realmPath.isEmpty() || tick == 0 || tick == 50)
          throw new IllegalStateException("Incorrect path duration on " + pose);
        for (int i = 1; i < realmPath.size(); i++)
          if (!realmPath.get(i-1).touchesFace(realmPath.get(i)))
            throw new IllegalStateException("Broken influence path on " + pose);
        var first = realmPath.getFirst();
        boolean source = choice == 0 ? first.contains(-27,22.5F,0) : first.contains(32,23,-2);
        boolean target = realmPath.stream().anyMatch(b -> b.contains(0,17,0));
        if (!source && (!target || contact == 0))
          throw new IllegalStateException("Detached influence on " + pose);
        if (source && target) contact++;
      }
      if (contact < 5) throw new IllegalStateException("Brief or missing contact on " + name + " choice " + choice);
    }
  }

  @Override public int design() { return design; }
  @Override public int choice() { return choice; }
  @Override public void material(String texture) { material = texture; }
  @Override public void luminousEffect(int rgb, float x, float y, float z, float X, float Y, float Z) {
    if (realmPath != null) realmPath.add(new Box(x,y,z,X,Y,Z));
    glow(rgb,x,y,z,X,Y,Z);
  }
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
