package com.example.examplemod;

import java.lang.ref.WeakReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Read only the player's visible hit. Nothing here calculates a cut, retrieves a find or edits it. */
final class LabFocus {
  record Spot(int grain, Direction face, Vec3 point, float edge) {}
  private final WeakReference<SpecimenVolume> surface;
  private final BlockPos contact;

  private LabFocus(BlockPos contact, SpecimenVolume volume) {
    this.contact = contact;
    surface = new WeakReference<>(volume);
  }

  static LabFocus begin(ServerLevel level, BlockPos contact, ServerPlayer player) {
    if (LabSurface.status(level, contact, player) != LabSurface.Status.READY) return null;
    return new LabFocus(contact, SpecimenBlock.study(level, contact).volume());
  }

  boolean present(ServerLevel level, BlockPos current) {
    if (!contact.equals(current)) return false;
    if (!level.hasChunkAt(contact) || !level.getWorldBorder().isWithinBounds(contact)) return false;
    var study = SpecimenBlock.study(level, contact);
    return study != null && study.volume() == surface.get();
  }

  Spot sight(ServerLevel level, ServerPlayer player) {
    if (!(player.pick(Math.min(6, player.blockInteractionRange()), 1, false) instanceof BlockHitResult hit)
        || hit.getType() != HitResult.Type.BLOCK || hit.isInside() || !level.hasChunkAt(hit.getBlockPos()))
      return null;
    var study = SpecimenBlock.study(level, hit.getBlockPos());
    if (study == null || study.volume() != surface.get() || !study.accessible(level, player)) return null;
    int i = study.target(hit);
    if (i == SpecimenVolume.OUTSIDE || !study.volume().exposed(i, hit.getDirection())) return null;
    var face = hit.getDirection();
    double dx = LabSurface.pitch(study, Direction.Axis.X);
    double dy = LabSurface.pitch(study, Direction.Axis.Y);
    var center = Vec3.atLowerCornerOf(study.getBlockPos()).add(
        (SpecimenVolume.x(i) + .5 + face.getStepX()*.5) * dx,
        (SpecimenVolume.y(i) + .5 + face.getStepY()*.5) * dy,
        (SpecimenVolume.z(i) + .5 + face.getStepZ()*.5) * dx);
    var eye = player.getEyePosition();
    // A sliver seen around a corner cannot mark a hidden center. Players and other
    // pickable entities can block either the crosshair or the centered sight line.
    if (!clear(level, player, eye, hit.getLocation()) || !visible(level, player, eye, center, face))
      return null;
    return new Spot(i, face, center, (float) (face.getStepY() == 0 ? Math.min(dx, dy) : dx));
  }

  static boolean visible(Level level, Entity observer, Vec3 from, Vec3 center, Direction face) {
    if (observer == null || center.distanceToSqr(from) > 256) return false;
    // Extend along the actual ray so even an oblique viewpoint still passes
    // through the center. A normal offset would bias the hit toward the viewer.
    var far = center.add(center.subtract(from).normalize().scale(.0005));
    var hit = level.clip(new ClipContext(from, far,
        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, observer));
    return hit.getType() == HitResult.Type.BLOCK && !hit.isInside()
        && hit.getDirection() == face && hit.getLocation().distanceToSqr(center) < .00000001
        && SpecimenBlock.study(level, hit.getBlockPos()) != null && clear(level, observer, from, center);
  }

  private static boolean clear(Level level, Entity observer, Vec3 from, Vec3 to) {
    for (var entity : level.getEntities(observer, new AABB(from, to).inflate(1),
        e -> !e.isSpectator() && e.isPickable())) {
      var box = entity.getBoundingBox().inflate(entity.getPickRadius());
      if (box.contains(from) || box.clip(from, to).isPresent()) return false;
    }
    return true;
  }
}
