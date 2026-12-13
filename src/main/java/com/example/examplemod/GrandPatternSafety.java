package com.example.examplemod;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/**
 * Checks the finished workshop before committing it; never guesses a landing in an unloaded chunk.
 */
public final class GrandPatternSafety {
  private final ServerLevel level;
  private final Map<BlockPos, BlockState> plan;
  private final List<AABB> crystals = new ArrayList<>();

  public GrandPatternSafety(
      ServerLevel level, Map<BlockPos, BlockState> plan, BlockPos origin, ListTag savedCrystals) {
    this.level = level;
    this.plan = plan;
    for (int i = 0; i < savedCrystals.size(); i++) {
      var tag = savedCrystals.getCompoundOrEmpty(i);
      double x = origin.getX() + tag.getDoubleOr("X", 0),
          y = origin.getY() + tag.getDoubleOr("Y", 0),
          z = origin.getZ() + tag.getDoubleOr("Z", 0);
      crystals.add(new AABB(x - 1, y, z - 1, x + 1, y + 2, z + 1));
    }
  }

  private BlockState state(BlockPos p) {
    return plan.containsKey(p) ? plan.get(p) : level.getBlockState(p);
  }

  private static Iterable<BlockPos> cells(AABB box) {
    return BlockPos.betweenClosed(
        BlockPos.containing(box.minX, box.minY, box.minZ),
        BlockPos.containing(box.maxX - 1e-7, box.maxY - 1e-7, box.maxZ - 1e-7));
  }

  private static boolean dangerous(BlockState s) {
    return !s.getFluidState().isEmpty()
        || s.is(BlockTags.FIRE)
        || s.is(Blocks.MAGMA_BLOCK)
        || s.is(Blocks.CACTUS)
        || s.is(Blocks.WITHER_ROSE)
        || s.is(Blocks.SWEET_BERRY_BUSH)
        || s.is(Blocks.POWDER_SNOW)
        || s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT);
  }

  private boolean intersects(BlockPos at, BlockState s, AABB body) {
    for (var box : s.getCollisionShape(level, at).toAabbs())
      if (box.move(at).intersects(body)) return true;
    return false;
  }

  /**
   * Include the short fall to a newly restored pool, not just fluid already at the player's feet.
   */
  public boolean affected(LivingEntity entity) {
    var body = entity.getBoundingBox();
    var clearance = body.inflate(.1, .05, .1);
    for (var entry : plan.entrySet()) {
      var at = entry.getKey();
      var s = entry.getValue();
      if (new AABB(at).intersects(body) && intersects(at, s, body)) return true;
      if (dangerous(s) && new AABB(at).intersects(clearance)) return true;
    }
    for (var crystal : crystals) if (crystal.intersects(body)) return true;
    var feet =
        new AABB(
            clearance.minX,
            body.minY - .001,
            clearance.minZ,
            clearance.maxX,
            body.minY,
            clearance.maxZ);
    for (var column : cells(feet))
      for (int down = 0; down <= 3; down++) {
        var at = column.below(down);
        if (!level.hasChunkAt(at)) break;
        var s = state(at);
        if (plan.containsKey(at) && dangerous(s)) return true;
        if (!s.getCollisionShape(level, at).isEmpty()) break; // A dry floor shields pools below it.
      }
    return false;
  }

  public boolean blocksOthers(ServerPlayer placing) {
    if (plan.isEmpty()) return false;
    AABB bounds = null;
    for (var at : plan.keySet())
      bounds = bounds == null ? new AABB(at) : bounds.minmax(new AABB(at));
    for (var other : level.getEntitiesOfClass(LivingEntity.class, bounds.inflate(1, 4, 1)))
      if (other != placing && other.isAlive() && !other.isSpectator() && affected(other))
        return true;
    return false;
  }

  /**
   * Full standing headroom, dry solid footing, and no living creature/crystal at the destination.
   */
  public boolean safeLanding(ServerPlayer player, Vec3 feet) {
    double half = player.getBbWidth() / 2.0;
    var body =
        new AABB(
            feet.x - half,
            feet.y,
            feet.z - half,
            feet.x + half,
            feet.y + Math.max(1.8, player.getBbHeight()),
            feet.z + half);
    for (var at : cells(body.inflate(.1, .05, .1))) {
      if (!level.hasChunkAt(at)
          || !level.isInWorldBounds(at)
          || !level.getWorldBorder().isWithinBounds(at)) return false;
      var s = state(at);
      if (dangerous(s) || intersects(at, s, body)) return false;
    }
    var support = BlockPos.containing(feet.x, feet.y - .01, feet.z);
    var floor = state(support);
    if (!floor.isFaceSturdy(level, support, Direction.UP)
        || dangerous(floor)
        || !level.mayInteract(player, BlockPos.containing(feet))) return false;
    if (floor.getBlock() instanceof ForgeRuneBlock rune
        && (rune.kind == ForgeRune.INPUT || rune.kind == ForgeRune.EXTRACTION)) return false;
    for (var crystal : crystals) if (crystal.intersects(body)) return false;
    if (!level
        .getEntitiesOfClass(
            LivingEntity.class, body, e -> e != player && e.isAlive() && !e.isSpectator())
        .isEmpty()) return false;
    return true;
  }

  public Vec3 landing(ServerPlayer player) {
    var start = player.position();
    var base = player.blockPosition();
    Vec3 best = null;
    double distance = Double.MAX_VALUE;
    for (int dx = -6; dx <= 6; dx++)
      for (int dz = -6; dz <= 6; dz++)
        if (dx * dx + dz * dz <= 36)
          for (int dy = -3; dy <= 3; dy++) {
            var candidate =
                new Vec3(base.getX() + dx + .5, base.getY() + dy, base.getZ() + dz + .5);
            double score = candidate.distanceToSqr(start);
            if (score >= distance || !safeLanding(player, candidate)) continue;
            best = candidate;
            distance = score;
          }
    return best;
  }
}
