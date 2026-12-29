package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.core.Direction.UP;

import net.minecraft.core.Direction;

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
      return null;
    }
    if (v.ready(find)) return lift(v, find);
    // Find the shortest straight, unobstructed approach to an unbrushed grain.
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
          Tool tool = v.material(surface) == Material.ROCK ? Tool.DRILL
              : chip && v.score(find) == 100 ? Tool.HAMMER : Tool.BRUSH;
          best = new PhysicalGeodeRoute(surface, direction, tool);
        }
      }
      if (best != null) return best;
    }
    return null;
  }

  private static PhysicalGeodeRoute lift(SpecimenVolume v, int find) {
    int maximum = 0;
    var center = v.physical.layout.transform(find);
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
      if (count > maximum) {
        maximum = count;
        result = new PhysicalGeodeRoute(chosen, d, Tool.NONE);
      }
    }
    return result;
  }
}
