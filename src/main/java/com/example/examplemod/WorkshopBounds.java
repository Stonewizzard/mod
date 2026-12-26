package com.example.examplemod;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Clip visible geometry to its own cell. Current machines use the synchronized
 * working pose for picking and collision, never the entire path of a moving part. */
final class WorkshopBounds implements WorkshopGeometry {
  private final float left, floor, near, scale;
  private final int design;
  private int choice;
  private boolean wrapped;
  @Override public boolean cocoon() { return wrapped; }
  private float progress;
  @Override public float progress() { return progress; }
  @Override public int choice() { return choice; }
  private final java.util.Set<Box> pieces = new java.util.LinkedHashSet<>();
  private record Box(int x, int y, int z, int X, int Y, int Z) {}

  @Override public int design() { return design; }

  // Each controller keeps at most one pose. Most frames only ever use their
  // shared resting shapes. During work only cells actually queried get rebuilt.
  static final class MovingParts {
    private record Pose(WorkshopPattern plan, Direction front, int design, int phase, int ticks, int duration,
                        int choice, boolean hot, boolean cold, boolean wrapped, boolean revealAfterLock) {
      float progress() {
        return phase == WorkshopProcess.IDLE ? 0 : Math.clamp(1F - (float)ticks / Math.max(1, duration), 0F, 1F);
      }
    }

    private Pose pose;
    private final java.util.Map<WorkshopPattern.Cell, VoxelShape> shapes = new java.util.HashMap<>();

    synchronized VoxelShape shape(WorkshopPattern plan, WorkshopPattern.Cell cell,
        WorkshopBlockEntity be, VoxelShape resting) {
      if (plan.temple() || plan.retired()) return resting;
      var p = be.process();
      if (plan.kind == WorkshopKind.ARRAY && WorkshopArray.visiblePhase(plan.layout, p.phase) != p.phase)
        return resting;
      boolean hot = plan.guardian() && p.hot.is(net.minecraft.world.item.Items.LAVA_BUCKET);
      boolean cold = plan.guardian() && p.cold.is(net.minecraft.world.item.Items.WATER_BUCKET);
      if (p.phase == WorkshopProcess.IDLE && (p.choice == 0 || plan.kind.standalone()) && !hot && !cold) return resting;
      var current = new Pose(plan, be.front(), be.design(), p.phase, p.ticks, WorkshopArray.motionDuration(be), p.choice,
          hot, cold, p.cocoon, UnveilingDesigns.revealAfterLock(be));
      if (!current.equals(pose)) {
        pose = current;
        shapes.clear();
      }
      return shapes.computeIfAbsent(cell,
          c -> new WorkshopBounds(plan, c, current.design(), current).shape(current.front()));
    }
  }

  WorkshopBounds(WorkshopPattern plan, WorkshopPattern.Cell cell, int design) {
    this(plan, cell, design, null);
  }

  private WorkshopBounds(WorkshopPattern plan, WorkshopPattern.Cell cell, int design, MovingParts.Pose pose) {
    this.design = design;
    scale = plan.guardian() ? GuardianFoundryModel.SCALE : 1;
    left = 16 * cell.x() - 8 - (plan.kind == WorkshopKind.GRAFTING ? GraftingModel.CENTER_X : 0);
    floor = 16 * cell.y();
    near = 16 * cell.z() - 8;
    if (!plan.temple() && !plan.retired()) {
      int phase = pose == null ? WorkshopProcess.IDLE : pose.phase();
      if (pose != null) {
        progress = pose.progress();
        choice = pose.choice();
        wrapped = pose.wrapped();
      }
      if (plan.press()) IronPressModel.bounds(this, design, phase, progress);
      else if (plan.guardian()) GuardianFoundryModel.bounds(this, design, phase, progress,
          pose != null && pose.hot(), pose != null && pose.cold());
      else model(plan.kind, plan.layout, false, false, 0, phase != WorkshopProcess.IDLE,
          pose != null && pose.revealAfterLock());
      return;
    }
    model(plan.kind, plan.layout, false, false, 0, false);
    model(plan.kind, plan.layout, true, true, 16, true);
    // Only the moving summit needs the full sweep. The terraces have fixed footing.
    if (plan.temple() && cell.y() >= 0) {
      SculkTemple.build(this, 0, false, 0, true);
      SculkTemple.build(this, 27, true, .55F, true);
      for (int tick = 0; tick <= 50; tick++)
        SculkTemple.build(this, tick, true, tick / 50F, true);
    }
    if (plan.kind == WorkshopKind.UNVEILER) {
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
    if (plan.kind == WorkshopKind.BATH && plan.layout == 0) {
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

  @Override public void luminousEffect(int rgb, float x, float y, float z, float X, float Y, float Z) {}
  @Override public void effect(int rgb, float x, float y, float z, float X, float Y, float Z) {}
  @Override public void web(SpindlePose pose) {}

  @Override public void limb(int rgb, Limb part) {
    // Bound short sections of an inclined leg so its empty corners stay clear.
    part.bounds(this, rgb, Math.max(1, (int)Math.ceil(Math.abs(part.dx()) * 2)));
  }

  @Override public void link(int rgb, Link part) {
    // Limit transverse travel to one pixel per slice in any orientation.
    float x = Math.abs(part.dx()), y = Math.abs(part.dy()), z = Math.abs(part.dz());
    float across = x+y+z - Math.max(x, Math.max(y,z));
    part.bounds(this, rgb, Math.max(1, (int)Math.ceil(across)));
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
