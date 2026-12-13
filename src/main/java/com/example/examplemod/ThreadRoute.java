package com.example.examplemod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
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

  void sample(ServerLevel level, BlockPos feet) {
    if (!walkable(level, feet)) {
      path.clear();
      return;
    }
    if (!path.isEmpty()) {
      var last = path.getLast();
      if (last.equals(feet)) return;
      if (!connected(level, last, feet)) path.clear();
    }
    remember(feet);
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

  /** Stop at the first interruption, both at purchase and while the strand is visible. */
  static void clip(ServerLevel level, List<BlockPos> route) {
    int length = 0;
    for (var here : route) {
      if (!walkable(level, here)
          || length > 0 && !connected(level, route.get(length - 1), here)) break;
      length++;
    }
    route.subList(length, route.size()).clear();
  }

  private static boolean connected(ServerLevel level, BlockPos a, BlockPos b) {
    int dx = b.getX() - a.getX();
    int dy = b.getY() - a.getY();
    int dz = b.getZ() - a.getZ();
    if (Math.abs(dx) > 1 || Math.abs(dy) > 1 || Math.abs(dz) > 1 || dx == 0 && dz == 0)
      return false;
    // Never cut across the corner of a wall or bridge a gap diagonally.
    if (dx != 0 && dz != 0)
      return dy == 0 && walkable(level, a.offset(dx, 0, 0))
          && walkable(level, a.offset(0, 0, dz));
    if (dy == 0) return true;
    var lower = dy > 0 ? a : b;
    return clear(level, lower.above(2));
  }

  static boolean walkable(ServerLevel level, BlockPos feet) {
    if (!clear(level, feet) || !clear(level, feet.above())) return false;
    var below = feet.below();
    if (!level.isInWorldBounds(below)) return false;
    var floor = level.getBlockState(below);
    return safe(floor) && floor.isFaceSturdy(level, below, Direction.UP);
  }

  private static boolean clear(ServerLevel level, BlockPos pos) {
    if (!level.hasChunkAt(pos) || !level.isInWorldBounds(pos)
        || !level.getWorldBorder().isWithinBounds(pos)) return false;
    var state = level.getBlockState(pos);
    return safe(state) && state.getCollisionShape(level, pos).isEmpty();
  }

  private static boolean safe(BlockState state) {
    return state.getFluidState().isEmpty() && !state.is(BlockTags.FIRE)
        && !state.is(Blocks.POWDER_SNOW) && !state.is(Blocks.MAGMA_BLOCK)
        && !state.is(Blocks.WITHER_ROSE) && !state.is(Blocks.SWEET_BERRY_BUSH)
        && !state.is(Blocks.CACTUS);
  }
}
