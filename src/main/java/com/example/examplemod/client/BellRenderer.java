package com.example.examplemod.client;

import static com.example.examplemod.BellMotion.AXLE;
import static com.example.examplemod.BellMotion.SUSPENSION;

import com.example.examplemod.BellModel;
import com.example.examplemod.BellMotion;
import com.example.examplemod.ReconstructionContent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemStack;

/** Rotate each rigid assembly once. The player's actual component stays on the cut. */
final class BellRenderer {
  // The approved 40-degree poses rest against the bronze lip at the rear.
  // Only use them for the two measured generated profiles, never a custom 3D model.
  enum Seat {
    ORIGINAL(12.16F, -15), TIP(11.783705F, -15.837657F), BRIDGE(10.308594F, -16.811386F);

    final float y, z;

    Seat(float y, float z) {
      this.y = y;
      this.z = z;
    }

    static Seat of(ItemStack part, ItemStackRenderState model) {
      if (model == null) return ORIGINAL;
      boolean tip = part.is(ReconstructionContent.LEFT.get());
      if (!tip && !part.is(ReconstructionContent.BRIDGE.get())) return ORIGINAL;
      float edge = CinderstampSeat.generatedEdge(model) * 16;
      if (Math.abs(edge - (tip ? -7 : -4.5F)) < .0001F) return tip ? TIP : BRIDGE;
      return ORIGINAL;
    }
  }

  private record Parts(WorkshopLayers grove, WorkshopLayers axle, WorkshopLayers shell, WorkshopLayers weight) {
    Parts(BellMotion pose, boolean propped) {
      this(layer(), layer(), layer(), layer());
      BellModel.build(pose, grove, axle, shell, weight, propped);
    }

    private static WorkshopLayers layer() { return new WorkshopLayers(0, 0); }
  }

  private static final Parts REST = new Parts(BellMotion.sample(0), false);

  static void submit(PoseStack poses, SubmitNodeCollector collector, float progress, int light,
      ItemStackRenderState target, Seat seat) {
    var motion = BellMotion.sample(progress);
    var parts = progress == 0 ? REST : new Parts(motion, seat != Seat.ORIGINAL);
    parts.grove.submit(poses, collector, light);
    if (target != null) {
      poses.pushPose();
      poses.translate(0, seat.y, seat.z);
      poses.rotateDegrees(Axis.XP, 40);
      poses.scale(16, 16, 16);
      target.submit(poses, collector, 0xf000f0, OverlayTexture.NO_OVERLAY, 0);
      poses.popPose();
    }

    poses.pushPose();
    poses.rotateDegrees(Axis.YP, 90);
    parts.axle.submit(poses, collector, light);
    poses.translate(0, AXLE, 0);
    poses.rotateDegrees(Axis.ZP, motion.angle());
    poses.translate(0, -AXLE, 0);
    parts.shell.submit(poses, collector, light);
    poses.translate(0, SUSPENSION, 0);
    poses.rotateDegrees(Axis.ZP, motion.relative());
    poses.translate(0, -SUSPENSION, 0);
    parts.weight.submit(poses, collector, light);
    poses.popPose();
  }

  private BellRenderer() {}
}
