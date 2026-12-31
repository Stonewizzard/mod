package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Test hits in the same sixteenth-block coordinates as the workshop meshes.
 * The front of a model is negative Z, in every facing. */
final class WorkshopControls {
  private WorkshopControls() {}

  static boolean hasControl(WorkshopPattern plan, WorkshopPattern.Cell cell) {
    if (plan.kind == WorkshopKind.GRAFTING)
      return cell.z() <= 0 && cell.y() <= 1 && cell.x() >= -3 && cell.x() <= 2;
    if (plan.kind == WorkshopKind.BELL) {
      // Both the sawn stump and the Witness Stone cross frame boundaries.
      return cell.y() == 0 && Math.abs(cell.x()) <= 1 && cell.z() <= 0
          || cell.x() >= 2 && cell.y() <= 3 && Math.abs(cell.z()) <= 1;
    }
    if (cell.z() != 0) return false;
    return switch (plan.kind) {
      case BATH -> cell.x() == 2 && cell.y() == 1;
      case ARRAY -> cell.x() == 2 && cell.y() >= 0 && cell.y() <= 2;
      case INFLUENCE -> Math.abs(cell.x()) == 1 && cell.y() == 0;
      case UNVEILER -> cell.port() == WorkshopPort.SELECT || cell.port() == WorkshopPort.PULL;
      case TRANSFER -> cell.port() == WorkshopPort.SELECT;
      default -> false;
    };
  }

  static WorkshopPort pick(WorkshopPattern plan, BlockPos origin, Direction front, Vec3 hit) {
    var delta = hit.subtract(Vec3.atBottomCenterOf(origin)).scale(16);
    var right = front.getCounterClockWise();
    int center = plan.kind == WorkshopKind.GRAFTING ? GraftingModel.CENTER_X : 0;
    var point = new Point(delta.x * right.getStepX() + delta.z * right.getStepZ() - center, delta.y,
        -delta.x * front.getStepX() - delta.z * front.getStepZ());
    return switch (plan.kind) {
      // Include the fangs and recessed throat, excluding the moving ladle in front.
      case FOUNDRY -> point.inside(-59,25,8, -25,38,17) ? WorkshopPort.HOT : WorkshopPort.FRAME;
      case BATH -> point.inside(27,16,-2, 32,19,0) ? WorkshopPort.PULL : WorkshopPort.FRAME;
      case ARRAY -> point.inside(26,19,-6, 38,29,4) || point.inside(28,16,-4, 36,33,2)
          || point.inside(30,13,-3, 34,16,0) || point.inside(30,22,-8, 34,25,-6)
          ? WorkshopPort.PULL : WorkshopPort.FRAME;
      case INFLUENCE -> point.inside(-19,6,-7, -11,11,-5) ? WorkshopPort.LEFT
          : point.inside(11,6,-7, 19,11,-5) ? WorkshopPort.RIGHT : WorkshopPort.FRAME;
      case UNVEILER -> point.inside(-24,16,-7, -8,18,6) ? WorkshopPort.SELECT
          : point.inside(11,17,-4, 21,32,5) ? WorkshopPort.PULL : WorkshopPort.FRAME;
      case TRANSFER -> point.inside(13,20,-7, 19,28,-5) ? WorkshopPort.PULL
          : point.inside(9,17,-6, 23,31,-3) ? WorkshopPort.SELECT : WorkshopPort.FRAME;
      // The two inclined work surfaces load and release. Only the lit keys operate the arm.
      case GRAFTING -> point.inside(-47,15,-17, -15,24,4) ? WorkshopPort.DONOR
          : point.inside(15,15,-17, 47,24,4) ? WorkshopPort.TARGET
          : point.inside(-35,5,-22, -27,13,-20) ? WorkshopPort.SELECT
          : point.inside(27,5,-22, 35,13,-20) ? WorkshopPort.PULL : WorkshopPort.FRAME;
      // Include the low stone plinth and stump fixtures, rounded out like WorkshopBounds.
      case BELL -> point.inside(33,0,-10, 57,57,11) ? WorkshopPort.PULL
          : point.inside(-17,0,-27, 17,14,7) ? WorkshopPort.TARGET : WorkshopPort.FRAME;
      default -> WorkshopPort.FRAME;
    };
  }

  private record Point(double x, double y, double z) {
    boolean inside(int left, int bottom, int near, int right, int top, int far) {
      // The network transports the local hit position as floats.
      double e = .0001;
      return left-e <= x && x <= right+e && bottom-e <= y && y <= top+e && near-e <= z && z <= far+e;
    }
  }
}
