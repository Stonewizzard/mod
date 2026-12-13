package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Minecraft's own ray picker and collision queries see exactly the same cells as the renderer. */
final class SpecimenShape extends VoxelShape {
  private static final DoubleList GRID =
      DoubleArrayList.wrap(
          IntStream.rangeClosed(0, SIZE).mapToDouble(i -> i / (double) SIZE).toArray());

  SpecimenShape(SpecimenVolume volume) {
    super(bits(volume));
  }

  private static BitSetDiscreteVoxelShape bits(SpecimenVolume volume) {
    var grid = new BitSetDiscreteVoxelShape(SIZE, SIZE, SIZE);
    for (int i = 0; i < CELLS; i++)
      if (volume.material(i) != Material.AIR) grid.fill(x(i), y(i), z(i));
    return grid;
  }

  @Override
  public DoubleList getCoords(Direction.Axis axis) {
    return GRID;
  }

  // Round only at pixel seams. Vanilla transmits hit coordinates as block-relative floats.
  private static int coordinate(double value, int normal) {
    double pixel = value * SIZE;
    double rounded = Math.rint(pixel);
    if (!Double.isFinite(pixel) || pixel < -.00001 || pixel > SIZE + .00001) return -1;
    if (Math.abs(pixel - rounded) < .00001) pixel = rounded;
    if (normal != 0 && pixel != rounded) return -1;
    return normal == 0 ? Math.min(SIZE - 1, (int) pixel) : (int) pixel - (normal > 0 ? 1 : 0);
  }

  static int target(SpecimenVolume volume, BlockHitResult hit) {
    var p = hit.getLocation().subtract(Vec3.atLowerCornerOf(hit.getBlockPos()));
    var d = hit.getDirection();
    int x = coordinate(p.x, d.getStepX());
    int y = coordinate(p.y, d.getStepY());
    int z = coordinate(p.z, d.getStepZ());
    int i = cell(x, y, z);
    if (i == OUTSIDE || volume.exposed(i, d)) return i;
    // At an exact seam the upper cell can be empty even though the native picker hit
    // the lip of the lower one. Only consider cells that actually touch this point.
    int dx = seam(p.x, x, d.getStepX());
    int dy = seam(p.y, y, d.getStepY());
    int dz = seam(p.z, z, d.getStepZ());
    for (int a = 0; a <= dx; a++)
      for (int b = 0; b <= dy; b++)
        for (int c = 0; c <= dz; c++) {
          int candidate = cell(x - a, y - b, z - c);
          if (volume.exposed(candidate, d)) return candidate;
        }
    return OUTSIDE;
  }

  private static int seam(double point, int cell, int normal) {
    return normal == 0 && cell > 0 && Math.abs(point * SIZE - cell) < .00001 ? 1 : 0;
  }
}
