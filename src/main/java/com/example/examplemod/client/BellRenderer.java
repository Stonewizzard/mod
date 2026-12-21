package com.example.examplemod.client;

import static com.example.examplemod.BellMotion.AXLE;
import static com.example.examplemod.BellMotion.SUSPENSION;

import com.example.examplemod.BellModel;
import com.example.examplemod.BellMotion;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Rotate each rigid assembly once. The player's actual component stays on the cut. */
final class BellRenderer {
  private record Parts(WorkshopLayers grove, WorkshopLayers axle, WorkshopLayers shell, WorkshopLayers weight) {
    Parts(BellMotion pose) {
      this(layer(), layer(), layer(), layer());
      BellModel.build(pose, grove, axle, shell, weight);
    }

    private static WorkshopLayers layer() { return new WorkshopLayers(0, 0); }
  }

  private static final Parts REST = new Parts(BellMotion.sample(0));

  static void submit(PoseStack poses, SubmitNodeCollector collector, float progress, int light,
      ItemStackRenderState target) {
    var motion = BellMotion.sample(progress);
    var parts = progress == 0 ? REST : new Parts(motion);
    parts.grove.submit(poses, collector, light);
    if (target != null) {
      poses.pushPose();
      poses.translate(0, 12.16F, -15);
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
