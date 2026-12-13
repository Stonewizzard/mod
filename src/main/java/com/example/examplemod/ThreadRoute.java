package com.example.examplemod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A bounded path of actual footsteps, oldest first. Never find a new route through a cave. */
final class ThreadRoute {
  private static final int MAX_TURNS = 32;
  private static final int MAX_STEPS = 256;
  private final ArrayList<BlockPos> path = new ArrayList<>();

  int steps() {
    return Math.max(0, path.size() - 1);
  }

  int turns() {
    int n = 0;
    for (int i = 1; i + 1 < path.size(); i++) if (turn(i)) n++;
    return n;
  }

  private boolean turn(int i) {
    var p = path.get(i);
    return !p.subtract(path.get(i - 1)).equals(path.get(i + 1).subtract(p));
  }

  boolean sample(ServerLevel level, BlockPos feet) {
    if (!walkable(level, feet)) {
      path.clear();
      return false;
    }
    if (!path.isEmpty()) {
      var last = path.getLast();
      if (last.equals(feet)) return true;
      if (!connected(level, last, feet)) path.clear();
    }
    remember(feet);
    return true;
  }

  // Backtracking erases a loop up to its junction. It must never leave conflicting arrows there.
  void remember(BlockPos feet) {
    int earlier = path.indexOf(feet);
    if (earlier >= 0) {
      path.subList(earlier + 1, path.size()).clear();
      return;
    }
    path.add(feet.immutable());
    if (path.size() > MAX_STEPS + 1) path.removeFirst();
    if (turns() > MAX_TURNS) {
      int first = 1;
      while (!turn(first)) first++;
      path.subList(0, first).clear();
    }
  }

  List<BlockPos> reverse(ServerLevel level, BlockPos start) {
    if (steps() == 0 || !path.getLast().equals(start)) return List.of();
    var route = new ArrayList<>(path.reversed());
    clip(level, route);
    return route;
  }

  /** At purchase validate the entire path, including the starting tread. */
  static void clip(ServerLevel level, List<BlockPos> route) {
    clip(level, route, route.size());
  }

  /** Forget walked ground before testing it. A door closing behind the player
   * cannot sever the trail ahead. Check each new segment before showing it. */
  static void advance(ServerLevel level, List<BlockPos> route, BlockPos feet, int window) {
    int reached = route.indexOf(feet);
    if (reached > 0) route.subList(0, reached).clear();
    clip(level, route, window);
  }

  private static void clip(ServerLevel level, List<BlockPos> route, int window) {
    int end = Math.min(route.size(), window);
    for (int i = 0; i < end; i++) {
      var here = route.get(i);
      if (i == 0 ? !walkable(level, here) : !connected(level, route.get(i - 1), here)) {
        route.subList(i, route.size()).clear();
        return;
      }
    }
  }

  private static boolean connected(ServerLevel level, BlockPos a, BlockPos b) {
    int dx = b.getX() - a.getX();
    int dy = b.getY() - a.getY();
    int dz = b.getZ() - a.getZ();
    if (Math.abs(dx) > 1 || Math.abs(dy) > 1 || Math.abs(dz) > 1 || dx == 0 && dz == 0)
      return false;
    double from = surface(level, a);
    double to = surface(level, b);
    if (!Double.isFinite(from) || !Double.isFinite(to) || Math.abs(to - from) > 1) return false;
    // A diagonal must be on the same plane on both sides of the corner.
    if (dx != 0 && dz != 0)
      return from == to && surface(level, a.offset(dx, 0, 0)) == from
          && surface(level, a.offset(0, 0, dz)) == from;
    // Even a half-step raises the player while part of their body is still in the lower cell.
    if (to == from) return true;
    var lower = to > from ? a : b;
    int clearance = (int) Math.floor(Math.max(from, to) + 1.8) - lower.getY();
    return clear(level, lower.above(clearance));
  }

  static boolean walkable(ServerLevel level, BlockPos feet) {
    return Double.isFinite(surface(level, feet));
  }

  /** Height of a flat, dry tread. A full-width slab or carpet has one unambiguous height.
   * Stairs and other irregular shapes need sub-block path samples to place a reliable stitch. */
  static double surface(ServerLevel level, BlockPos feet) {
    if (!clear(level, feet.above())) return Double.NaN;
    // The clearance check above verified that this column is loaded and inside the border.
    if (!level.isInWorldBounds(feet)) return Double.NaN;
    var state = level.getBlockState(feet);
    if (!safe(state)) return Double.NaN;
    var shape = state.getCollisionShape(level, feet);
    if (shape.isEmpty()) {
      var below = feet.below();
      if (!level.isInWorldBounds(below)) return Double.NaN;
      var floor = level.getBlockState(below);
      return safe(floor) && floor.isFaceSturdy(level, below, Direction.UP)
          ? feet.getY() : Double.NaN;
    }
    var boxes = shape.toAabbs();
    if (boxes.size() != 1) return Double.NaN;
    var box = boxes.getFirst();
    if (box.minX != 0 || box.maxX != 1 || box.minZ != 0 || box.maxZ != 1
        || box.minY != 0 || box.maxY <= 0 || box.maxY >= 1) return Double.NaN;
    if (box.maxY + 1.8 > 2 && !clear(level, feet.above(2))) return Double.NaN;
    return feet.getY() + box.maxY;
  }

  private static boolean clear(ServerLevel level, BlockPos pos) {
    if (!level.hasChunkAt(pos) || !level.isInWorldBounds(pos)
        || !level.getWorldBorder().isWithinBounds(pos)) return false;
    var state = level.getBlockState(pos);
    return safe(state) && state.getCollisionShape(level, pos).isEmpty();
  }

  private static boolean safe(BlockState state) {
    return state.getFluidState().isEmpty() && !state.is(BlockTags.FIRE)
        && !(state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT))
        && !state.is(Blocks.POWDER_SNOW) && !state.is(Blocks.MAGMA_BLOCK)
        && !state.is(Blocks.WITHER_ROSE) && !state.is(Blocks.SWEET_BERRY_BUSH)
        && !state.is(Blocks.CACTUS);
  }
}
