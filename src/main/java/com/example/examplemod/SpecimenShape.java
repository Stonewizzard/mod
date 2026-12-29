package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Minecraft's own ray picker and collision queries see exactly the same cells as the renderer. */
final class SpecimenShape extends VoxelShape {
  private static final DoubleList GRID = coordinates(SIZE);
  private final DoubleList vertical;

  private static DoubleList coordinates(int count) {
    return DoubleArrayList.wrap(
        IntStream.rangeClosed(0, count).mapToDouble(i -> i / (double) count).toArray());
  }

  SpecimenShape(SpecimenVolume volume) {
    this(volume, 1, 1, 0);
  }

  // v1 shell overlays compress their extra rows into the original cube. A physical bed
  // always has sixteen real world pixels per owned block, including the Tall upper cell.
  private static int rows(SpecimenVolume volume, int n, int high) {
    return n == high && volume.width() == SIZE ? volume.height() : SIZE;
  }

  SpecimenShape(SpecimenVolume volume, int n, int high, int section) {
    super(bits(volume, n, high, section));
    int rows = rows(volume, n, high);
    vertical = rows == SIZE ? GRID : coordinates(rows);
  }

  private static BitSetDiscreteVoxelShape bits(SpecimenVolume volume, int n, int high, int section) {
    int h = rows(volume, n, high);
    var grid = new BitSetDiscreteVoxelShape(SIZE, h, SIZE);
    int ox = section % n * SIZE, oy = section / (n * n) * h, oz = section / n % n * SIZE;
    int scale = n * SIZE / volume.width();
    int vertical = high * h / volume.height();
    // Only this block's pixels. Never scan the whole specimen to answer a local collision query.
    for (int y = 0; y < h; y++)
      for (int z = 0; z < SIZE; z++)
        for (int x = 0; x < SIZE; x++) {
          int cell = volume.at((ox + x) / scale, (oy + y) / vertical, (oz + z) / scale);
          if (volume.material(cell) != Material.AIR) grid.fill(x, y, z);
        }
    return grid;
  }

  @Override
  public DoubleList getCoords(Direction.Axis axis) {
    return axis == Direction.Axis.Y ? vertical : GRID;
  }

  // Round only at pixel seams. Vanilla transmits hit coordinates as block-relative floats.
  private static int coordinate(double value, int normal, int size) {
    double pixel = value * size;
    double rounded = Math.rint(pixel);
    if (!Double.isFinite(pixel) || pixel < -.00001 || pixel > size + .00001) return -1;
    if (Math.abs(pixel - rounded) < .00001) pixel = rounded;
    if (normal != 0 && pixel != rounded) return -1;
    return normal == 0 ? Math.min(size - 1, (int) pixel) : (int) pixel - (normal > 0 ? 1 : 0);
  }

  static int target(SpecimenVolume volume, BlockHitResult hit) {
    return target(volume, hit, hit.getBlockPos(), 1, 1);
  }

  static int target(SpecimenVolume volume, BlockHitResult hit, BlockPos from, int span, int high) {
    var p = hit.getLocation().subtract(Vec3.atLowerCornerOf(from))
        .multiply(1.0 / span, 1.0 / high, 1.0 / span);
    var d = hit.getDirection();
    int x = coordinate(p.x, d.getStepX(), volume.width());
    int y = coordinate(p.y, d.getStepY(), volume.height());
    int z = coordinate(p.z, d.getStepZ(), volume.width());
    int i = volume.at(x, y, z);
    if (i == OUTSIDE || volume.exposed(i, d)) return i;
    // At an exact seam the upper cell can be empty even though the native picker hit
    // the lip of the lower one. Only consider cells that actually touch this point.
    int dx = seam(p.x, x, d.getStepX(), volume.width());
    int dy = seam(p.y, y, d.getStepY(), volume.height());
    int dz = seam(p.z, z, d.getStepZ(), volume.width());
    for (int a = 0; a <= dx; a++)
      for (int b = 0; b <= dy; b++)
        for (int c = 0; c <= dz; c++) {
          int candidate = volume.at(x - a, y - b, z - c);
          if (volume.exposed(candidate, d)) return candidate;
        }
    return OUTSIDE;
  }

  private static int seam(double point, int cell, int normal, int size) {
    return normal == 0 && cell > 0 && Math.abs(point * size - cell) < .00001 ? 1 : 0;
  }
}
