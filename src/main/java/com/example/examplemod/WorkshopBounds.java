package com.example.examplemod;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A conservative local envelope for each occupied frame cell. Sample moving pieces at rest and
 * in motion so a turning gear never pushes the player. Cached by the frame block at registration. */
final class WorkshopBounds implements WorkshopGeometry {
  private final float left, floor, near, scale;
  private float x0 = 16, y0 = 16, z0 = 16, x1, y1, z1;

  WorkshopBounds(WorkshopPattern plan, WorkshopPattern.Cell cell) {
    scale = plan.guardian() ? GuardianFoundryModel.SCALE : 1;
    left = 16 * cell.x() - 8;
    floor = 16 * cell.y();
    near = 16 * cell.z() - 8;
    if (plan.press()) {
      IronPressModel.bounds(this);
      return;
    }
    if (plan.guardian()) {
      GuardianFoundryModel.bounds(this);
      return;
    }
    model(plan.kind, plan.layout, false, false, 0, false);
    model(plan.kind, plan.layout, true, true, 16, true);
  }

  @Override
  public void box(int rgb, float x, float y, float z, float X, float Y, float Z) {
    x *= scale; y *= scale; z *= scale;
    X *= scale; Y *= scale; Z *= scale;
    if (X <= left || x >= left + 16 || Y <= floor || y >= floor + 16
        || Z <= near || z >= near + 16) return;
    x0 = Math.min(x0, Math.max(0, x - left));
    y0 = Math.min(y0, Math.max(0, y - floor));
    z0 = Math.min(z0, Math.max(0, z - near));
    x1 = Math.max(x1, Math.min(16, X - left));
    y1 = Math.max(y1, Math.min(16, Y - floor));
    z1 = Math.max(z1, Math.min(16, Z - near));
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

  VoxelShape shape(Direction facing) {
    if (x0 >= x1 || y0 >= y1 || z0 >= z1) return Shapes.empty();
    return switch (facing) {
      case NORTH -> Block.box(16-x1, y0, z0, 16-x0, y1, z1);
      case SOUTH -> Block.box(x0, y0, 16-z1, x1, y1, 16-z0);
      case EAST -> Block.box(16-z1, y0, 16-x1, 16-z0, y1, 16-x0);
      case WEST -> Block.box(z0, y0, x0, z1, y1, x1);
      default -> throw new IllegalArgumentException("Workshop requires a horizontal front");
    };
  }
}
