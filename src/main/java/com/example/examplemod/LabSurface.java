package com.example.examplemod;

import java.lang.ref.WeakReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Boundary to the physical study. The lab receives a surface map, never the find or its seal. */
final class LabSurface {
  private WeakReference<SpecimenVolume> previous = new WeakReference<>(null);
  private Direction lastFront;
  private int lastView;
  private StrataImagerBlockEntity.Map cached;

  static double pitch(SpecimenBlockEntity study, Direction.Axis axis) {
    var volume = study.volume();
    if (axis == Direction.Axis.Y) return (double) study.span() / volume.height();
    return (double) study.span() / width(volume);
  }

  enum Status { MISSING, SEALED, CLEAR, READY }

  private static SpecimenBlockEntity sample(Level level, BlockPos pos) {
    return level.hasChunkAt(pos) && level.getWorldBorder().isWithinBounds(pos)
        ? SpecimenBlock.study(level, pos) : null;
  }

  static Status status(ServerLevel level, BlockPos pos, Player player) {
    var study = sample(level, pos);
    if (study == null || !study.accessible(level, player)) return Status.MISSING;
    return status(study.volume());
  }

  private static Status status(SpecimenVolume study) {
    if (study.hardened()) return Status.SEALED;
    return study.complete() ? Status.CLEAR : Status.READY;
  }

  StrataImagerBlockEntity.Map read(Level level, BlockPos pos, Direction front, int view) {
    var study = view == 0 ? null : sample(level, pos);
    if (study == null || status(study.volume()) != Status.READY) {
      previous.clear();
      cached = null;
      return StrataImagerBlockEntity.Map.PARKED;
    }
    var volume = study.volume();
    // Each accepted stroke replaces the immutable volume, including after packing or reloading.
    if (previous.get() != volume || front != lastFront || view != lastView) {
      cached = project(volume, front, StrataImagerBlock.face(front, view));
      previous = new WeakReference<>(volume);
      lastFront = front;
      lastView = view;
    }
    return cached;
  }

  private static int width(SpecimenVolume volume) {
    return SpecimenVolume.SIZE;
  }

  private static int at(SpecimenVolume volume, int x, int y, int z) {
    return SpecimenVolume.gridCell(x, y, z);
  }

  private static boolean brushTarget(SpecimenVolume volume, int hit, Direction face) {
    return volume.preview(hit, face, SpecimenVolume.Tool.BRUSH).changes();
  }

  // Column zero is the observer's left. A top view has the instrument at the bottom.
  static StrataImagerBlockEntity.Map project(SpecimenVolume volume, Direction front, Direction face) {
    int width = width(volume), last = width - 1;
    int rows = face == Direction.UP ? width : volume.height();
    int depth = face == Direction.UP ? volume.height() : width;
    var near = face == Direction.UP ? front : face;
    var inward = face.getOpposite();
    var pixels = new byte[rows * width];
    int targets = 0;
    for (int row = 0; row < rows; row++) {
      int y = face == Direction.UP ? depth - 1 : rows - 1 - row;
      int offset = face == Direction.UP ? last - row : 0;
      for (int col = 0; col < width; col++) {
        int hit = switch (near) {
          case NORTH -> at(volume, last - col, y, offset);
          case EAST -> at(volume, last - offset, y, last - col);
          case SOUTH -> at(volume, col, y, last - offset);
          case WEST -> at(volume, offset, y, col);
          default -> throw new IllegalArgumentException("A horizontal direction is required");
        };
        for (int d = 0; d < depth && hit != SpecimenVolume.OUTSIDE; d++) {
          var surface = volume.material(hit);
          if (surface == SpecimenVolume.Material.AIR) {
            hit = volume.adjacent(hit, inward);
            continue;
          }
          if (brushTarget(volume, hit, face)) {
            pixels[row * width + col] = StrataImagerBlockEntity.Map.BRUSH;
            targets++;
          } else if (!surface.relic()) {
            // Contours describe the visible relief only. Exposed finds and empty space stay dark.
            pixels[row * width + col] = (byte) (1 + 6 * d / depth);
          }
          break;
        }
      }
    }
    return new StrataImagerBlockEntity.Map(width, rows, pixels, targets);
  }
}
