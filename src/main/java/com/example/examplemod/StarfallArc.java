package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Body center line for the Starfall approach. Preview and flight can follow the same segments. */
public record StarfallArc(Vec3 entry, Vec3 control, Vec3 hover) {
  public static final int SEGMENTS = 32;

  /** Local block coordinates, before any specimen mesh scaling. */
  public static StarfallArc preview(SpecimenVolume volume, int span) {
    return volume.arrival() != null && RegionalChallenge.STARFALL.ready(volume)
        ? from(BlockPos.ZERO, span, volume.arrival()) : null;
  }

  static StarfallArc from(BlockPos origin, int span, Direction side) {
    if (side != Direction.NORTH && side != Direction.WEST && side != Direction.EAST)
      throw new IllegalArgumentException("Choose a Starfall approach first");
    double radius = span * .5;
    var roof = Vec3.atLowerCornerOf(origin).add(radius, span, radius);
    var outward = new Vec3(side.getStepX(), 0, side.getStepZ());
    var bend = new Vec3(-outward.z, 0, outward.x);
    return new StarfallArc(roof.add(outward.scale(radius + 2)).add(0, 2, 0),
        roof.add(outward.scale(radius + 1)).add(bend.scale(2)).add(0, 1, 0),
        roof.add(0, .5, 0));
  }

  // Retain the immutable study when inviting the ray. Comparing sides alone would
  // accept a stale invitation after redirecting away and back to the same side.
  static SpecimenVolume confirm(ServerLevel level, BlockPos origin, int span,
                                SpecimenVolume current, SpecimenVolume invited) {
    var seal = RegionalChallenge.STARFALL;
    if (current != invited || current.arrival() == null || !seal.ready(current)) return current;
    return from(origin, span, current.arrival()).clear(level) ? seal.release(current) : current;
  }

  public Vec3 point(int step) {
    double t = (double) step / SEGMENTS;
    return entry.lerp(control, t).lerp(control.lerp(hover, t), t);
  }

  // Provisional 0.75 by 0.4 glider. Conservatively enclose each short leg separately
  // so obstacles in unused corners of the full arc do not block the approach.
  boolean clear(ServerLevel level) {
    var start = entry;
    for (int i = 1; i <= SEGMENTS; i++) {
      var end = point(i);
      var leg = new AABB(start, end).inflate(.375, .2, .375);
      if (!SpecimenBlockEntity.safeBounds(level, leg, true) || !level.noCollision(leg)) return false;
      start = end;
    }
    return true;
  }
}
