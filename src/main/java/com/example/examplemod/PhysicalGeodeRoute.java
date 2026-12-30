package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.core.Direction.UP;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Reproducible camera route for GameTests and the native client fixture. This helper only reads
 * the current study. The player still has to deliver every strike, pickup and claim. Knowledge
 * of the remaining protective sand makes this an assisted route, never a discovery playtest.
 */
public record PhysicalGeodeRoute(int cell, Direction side, Tool tool) {
  private static final Direction[] APPROACH = {
    UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
  };
  private static final Tool[] OPENERS = {Tool.BRUSH, Tool.DRILL, Tool.HAMMER};

  /** A genuine first hit from the player's current eye. The native fixture can turn in place. */
  public static BlockHitResult reefContact(ServerPlayer player, SpecimenBlockEntity study) {
    var v = study.volume();
    if (v.physical == null || !v.layerActive() || !(v.physical.layout.bed instanceof ReefFormation))
      return null;
    var keys = v.physical.layout.bed.keys;
    var face = v.activeShell() == GeodeShell.BASALT ? UP : Direction.NORTH;
    var eye = player.getEyePosition();
    var origin = Vec3.atLowerCornerOf(study.getBlockPos());
    for (int i = keys.nextSetBit(0); i >= 0; i = keys.nextSetBit(i + 1)) {
      if (!v.exposed(i, face) || reefTool(v, i, face) == Tool.NONE) continue;
      var target = origin.add((x(i) + .5) / SIZE, (y(i) + .5 + .5 * face.getStepY()) / SIZE,
          (z(i) + .5 + .5 * face.getStepZ()) / SIZE);
      if (eye.distanceTo(target) > player.blockInteractionRange()) continue;
      var hit = player.level().clip(new ClipContext(eye, target.lerp(eye, -.001),
          ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
      if (hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == face && study.target(hit) == i)
        return hit;
    }
    return null;
  }

  public static Tool reefTool(SpecimenVolume v, int i, Direction face) {
    for (var tool : OPENERS)
      if (v.preview(i, face, tool).changes()) return tool;
    return Tool.NONE;
  }

  /** A visible, safe four-contact preview for the native Moonstone gallery. */
  public static PhysicalGeodeRoute moonstone(SpecimenVolume v) {
    if (v.deposit() != Deposit.ORBIT || v.physical == null) return null;
    if (v.layerActive()) return next(v, 0, false);
    for (int i = 0; i < v.limit(); i++) {
      if (v.signalPhase(i) < 0) continue;
      var strike = v.preview(i, UP, Tool.HAMMER);
      if (strike.damage() == 0 && strike.changes())
        return new PhysicalGeodeRoute(i, UP, Tool.HAMMER);
    }
    return null;
  }

  /** The native fixture may inspect one of the real lens targets before the final sweep. */
  public static PhysicalGeodeRoute lens(SpecimenVolume v, int find) {
    if (v.physical == null || v.claimed(find) || v.ready(find) || v.grains(find) > 12) return null;
    PhysicalGeodeRoute result = null;
    int most = 0;
    for (int i = 0; i < v.limit(); i++) {
      if (v.findAt(i) != find) continue;
      for (var side : APPROACH) {
        var visible = v.finishingSand(i, side);
        if (visible != null && visible.cardinality() > most) {
          most = visible.cardinality();
          result = new PhysicalGeodeRoute(i, side, Tool.LENS);
        }
      }
    }
    return result;
  }

  public static PhysicalGeodeRoute next(SpecimenVolume v, int find, boolean chip) {
    if (v.physical == null || v.claimed(find)) return null;
    if (v.layerActive()) {
      for (int x = 0; x < v.width(); x++)
        for (int z = 0; z < v.width(); z++) {
          int y = v.height() - 1;
          while (y >= 0 && v.material(v.at(x, y, z)) == Material.AIR) y--;
          if (y < 0) continue;
          int i = v.at(x, y, z);
          for (var tool : OPENERS)
            if (v.preview(i, UP, tool).changes()) return new PhysicalGeodeRoute(i, UP, tool);
        }
      // Some mineral releases (vents and the necks under rock lips) are side-only.
      var keys = v.physical.layout.bed.keys;
      for (int i = keys.nextSetBit(0); i >= 0; i = keys.nextSetBit(i + 1))
        for (var side : Direction.Plane.HORIZONTAL) {
          if (!v.visibleFrom(i, side)) continue;
          for (var tool : OPENERS)
            if (v.preview(i, side, tool).changes()) return new PhysicalGeodeRoute(i, side, tool);
        }
      return null;
    }
    if (v.ready(find)) return lift(v, find);
    // Bore first, then sweep the broadest patch. Alternating between a drill and a brush at
    // each newly visible ray would waste most of each brush's normal four-pixel radius.
    PhysicalGeodeRoute sweep = null;
    int largest = 0;
    for (int i = 0; i < v.limit(); i++) {
      if (v.material(i) != Material.DUST || v.physical.layout.owner(i) != find) continue;
      int shortest = Integer.MAX_VALUE;
      PhysicalGeodeRoute best = null;
      for (var direction : APPROACH) {
        int distance = 0, surface = i;
        boolean blocked = false;
        for (int j = i; j >= 0; j = v.adjacent(j, direction)) {
          if (v.material(j).relic() || v.material(j) == Material.DUST && v.physical.layout.owner(j) != find) {
            blocked = true;
            break;
          }
          if (v.material(j) != Material.AIR) {
            surface = j;
            distance++;
          }
        }
        if (!blocked && distance < shortest) {
          shortest = distance;
          Tool tool = v.material(surface) == Material.ROCK ? (v.brushTarget(surface, direction) ? Tool.BRUSH : Tool.DRILL)
              : chip && v.score(find) == 100 && v.material(surface) == Material.DUST ? Tool.HAMMER : Tool.BRUSH;
          if (tool == Tool.DRILL && v.compacted(surface)) {
            var blow = v.preview(surface, direction, Tool.HAMMER);
            if (blow.changes() && blow.riskMask() == 0) tool = Tool.HAMMER;
          }
          best = new PhysicalGeodeRoute(surface, direction, tool);
        }
      }
      if (best == null) continue;
      if (best.tool != Tool.BRUSH) return best;
      int grains = v.preview(best.cell, best.side, Tool.BRUSH).cells().cardinality();
      if (grains > largest) {
        sweep = best;
        largest = grains;
      }
    }
    return sweep;
  }

  /** Give the broad face a real sight line. A narrow shaft can reach a tip yet hide its edges. */
  private static PhysicalGeodeRoute clearView(SpecimenVolume v, int find, Direction d) {
    for (int i = 0; i < v.limit(); i++) {
      if (v.findAt(i) != find || v.material(v.adjacent(i, d)).relic()) continue;
      for (var offset : Direction.values()) {
        if (offset == d) continue;
        int start = offset == d.getOpposite() ? i : v.adjacent(i, offset);
        int outer = OUTSIDE;
        for (int j = v.adjacent(start, d); j >= 0; j = v.adjacent(j, d))
          if (v.material(j) != Material.AIR) outer = j;
        if (v.material(outer) == Material.DRIFT) return new PhysicalGeodeRoute(outer, d, Tool.BRUSH);
        if (v.compacted(outer) && v.preview(outer,d,Tool.HAMMER).riskMask() == 0)
          return new PhysicalGeodeRoute(outer,d,Tool.HAMMER);
        if (v.material(outer) == Material.ROCK) return new PhysicalGeodeRoute(outer, d, v.brushTarget(outer, d) ? Tool.BRUSH : Tool.DRILL);
      }
    }
    return null;
  }

  private static PhysicalGeodeRoute lift(SpecimenVolume v, int find) {
    int maximum = 0;
    var center = v.physical.layout.transform(find);
    double nx = Math.abs(Math.sin(center.yaw()) * Math.sin(center.tilt()));
    double ny = Math.abs(Math.cos(center.tilt()));
    double nz = Math.abs(Math.cos(center.yaw()) * Math.sin(center.tilt()));
    var broad = ny >= Math.max(nx, nz) ? UP : nx > nz
        ? center.x() < v.width() * .5 ? Direction.WEST : Direction.EAST
        : center.z() < v.width() * .5 ? Direction.NORTH : Direction.SOUTH;
    var clear = clearView(v, find, broad);
    if (clear != null) return clear;
    PhysicalGeodeRoute result = null;
    for (var d : APPROACH) {
      int count = 0, chosen = OUTSIDE;
      double nearest = Double.POSITIVE_INFINITY;
      for (int i = 0; i < v.limit(); i++) {
        if (v.findAt(i) != find || !v.visibleFrom(i, d)) continue;
        count++;
        double x = x(i) + .5 - center.x(), y = y(i) + .5 - center.y(), z = z(i) + .5 - center.z();
        double distance = x * x + y * y + z * z;
        if (distance < nearest) {
          nearest = distance;
          chosen = i;
        }
      }
      if (d == broad && count > 0) return new PhysicalGeodeRoute(chosen, d, Tool.NONE);
      if (count > maximum) {
        maximum = count;
        result = new PhysicalGeodeRoute(chosen, d, Tool.NONE);
      }
    }
    return result;
  }
}
