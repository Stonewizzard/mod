package com.example.examplemod;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Clip each piece to its own cell before taking the union. Keep air between the grip,
 * upright and bench. Moving parts use their sweep so animation cannot push a player. */
final class WorkshopBounds implements WorkshopGeometry {
  private final float left, floor, near, scale;
  private final int design;
  private int choice;
  private float progress;
  @Override public float progress() { return progress; }
  @Override public int choice() { return choice; }
  private final java.util.Set<Box> pieces = new java.util.LinkedHashSet<>();
  private record Box(int x, int y, int z, int X, int Y, int Z) {}

  @Override public int design() { return design; }

  WorkshopBounds(WorkshopPattern plan, WorkshopPattern.Cell cell, int design) {
    this.design = design;
    scale = plan.guardian() ? GuardianFoundryModel.SCALE : 1;
    left = 16 * cell.x() - 8;
    floor = 16 * cell.y();
    near = 16 * cell.z() - 8;
    if (plan.press()) {
      IronPressModel.bounds(this, design);
      return;
    }
    if (plan.guardian()) {
      GuardianFoundryModel.bounds(this, design);
      return;
    }
    model(plan.kind, plan.layout, false, false, 0, false);
    model(plan.kind, plan.layout, true, true, 16, true);
    // The fangs move two pixels inward before they close. Include each position
    // without resampling the hundreds of fixed terrace cells.
    if (plan.temple() && cell.y() >= 0) {
      SculkTemple.build(this, 7, true, .34F, true);
      SculkTemple.build(this, 8, true, .39F, true);
      if (design == 1) {
        SculkTemple.build(this, -7, false);
        SculkTemple.build(this, 7, false);
      }
      if (design != 0) {
        for (int tick = 1; tick <= 22; tick++)
          SculkTemple.build(this, tick, true, tick / 50F, true);
      }
    }
    if (plan.fittedForge()) {
      choice = 16;
      model(plan.kind, plan.layout, false, false, 0, false);
      choice = 0;
    }
    if (plan.fittedForge() || plan.kind == WorkshopKind.UNVEILER) {
      for (int tick = 0; tick <= 50; tick++) {
        progress = tick / 50F;
        model(plan.kind, plan.layout, false, false, tick, true);
      }
    }
    if (plan.kind == WorkshopKind.ARRAY) {
      for (int tick = 1; tick <= 24; tick++) {
        progress = tick / 24F;
        model(plan.kind, plan.layout, false, false, tick, true);
      }
    }
    if (plan.kind == WorkshopKind.INFLUENCE) {
      choice = 1;
      model(plan.kind, plan.layout, true, true, 16, true);
    }
    if (plan.kind == WorkshopKind.BATH) {
      // Sample the stroke of the floodgate beyond the resting position.
      for (int t : new int[] {4, 7, 8, 13, 21, 25, 28})
        model(plan.kind, plan.layout, true, true, t, true);
    }
  }

  @Override
  public void box(int rgb, float x, float y, float z, float X, float Y, float Z) {
    x *= scale; y *= scale; z *= scale;
    X *= scale; Y *= scale; Z *= scale;
    if (X <= left || x >= left + 16 || Y <= floor || y >= floor + 16
        || Z <= near || z >= near + 16) return;
    // Round out only to the pixel grid, bounding the complexity of the voxel union.
    pieces.add(new Box((int)Math.max(0, Math.floor(x-left)), (int)Math.max(0, Math.floor(y-floor)),
        (int)Math.max(0, Math.floor(z-near)), (int)Math.min(16, Math.ceil(X-left)),
        (int)Math.min(16, Math.ceil(Y-floor)), (int)Math.min(16, Math.ceil(Z-near))));
  }

  @Override
  public void glow(int rgb, float x, float y, float z, float X, float Y, float Z) {
    box(rgb, x, y, z, X, Y, Z);
  }

  @Override
  public void drum(int rgb, float x, float z, float bottom, float top, float r) {
    box(rgb, x-r, bottom, z-r, x+r, top, z+r);
  }

  @Override
  public void wheel(int rgb, float x, float y, float front, float back, float r) {
    box(rgb, x-r, y-r, front, x+r, y+r, back);
  }

  @Override
  public void beam(int rgb, float x, float y, float z, float X, float Y, float Z, float width) {
    float r = width * (scale == 1 ? .5F : .72F);
    box(rgb, Math.min(x, X)-r, Math.min(y, Y)-r, Math.min(z, Z)-r,
        Math.max(x, X)+r, Math.max(y, Y)+r, Math.max(z, Z)+r);
  }

  private final VoxelShape[] cache = new VoxelShape[Direction.values().length];

  synchronized VoxelShape shape(Direction facing) {
    if (cache[facing.ordinal()] != null) return cache[facing.ordinal()];
    VoxelShape shape = Shapes.empty();
    for (Box b : pieces) {
      int x0 = b.x, y0 = b.y, z0 = b.z, x1 = b.X, y1 = b.Y, z1 = b.Z;
      if (x0 >= x1 || y0 >= y1 || z0 >= z1) continue;
      var piece = switch (facing) {
        case NORTH -> Block.box(16-x1, y0, z0, 16-x0, y1, z1);
        case SOUTH -> Block.box(x0, y0, 16-z1, x1, y1, 16-z0);
        case EAST -> Block.box(16-z1, y0, 16-x1, 16-z0, y1, 16-x0);
        case WEST -> Block.box(z0, y0, x0, z1, y1, x1);
        default -> throw new IllegalArgumentException("Workshop requires a horizontal front");
      };
      shape = Shapes.or(shape, piece);
    }
    return cache[facing.ordinal()] = shape.optimize();
  }
}
