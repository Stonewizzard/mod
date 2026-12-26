package com.example.examplemod.client;

import com.example.examplemod.GraftingModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

final class GraftingRenderer {
  private static final WorkshopLayers BASE = new WorkshopLayers(0, 0);
  private static final WorkshopLayers REST = new WorkshopLayers(0, 0);
  static {
    GraftingModel.base(BASE);
    GraftingModel.moving(REST, 0);
  }

  static void draw(PoseStack poses, SubmitNodeCollector collector, int light, ItemStackRenderState target,
      ItemStackRenderState donor, boolean targetHandle, boolean donorHandle, float progress) {
    poses.translate(-GraftingModel.CENTER_X, 0, 0);
    BASE.submit(poses,collector,light);
    var moving = REST;
    if (progress > 0) {
      moving = new WorkshopLayers(0, 0);
      GraftingModel.moving(moving, progress);
    }
    moving.submit(poses,collector,light);
    item(poses,collector,target,targetHandle,31,21.5,17);
    double spent = GraftingModel.spent(progress);
    if (spent < .998) item(poses,collector,donor,donorHandle,-31,21.5+.7*spent,17*(1-spent));
  }

  private static void item(PoseStack poses, SubmitNodeCollector out, ItemStackRenderState item,
      boolean handle, float x, double y, double scale) {
    if (item == null) return;
    poses.pushPose();
    // Slide the crosswise handle onto both rails without changing the rune path.
    double shift = handle ? scale / 17 : 0;
    poses.translate(-x, (float)(y - .282767*shift), (float)(-9 - .361968*shift));
    poses.rotateDegrees(Axis.XP,52);
    if (handle) poses.rotateDegrees(Axis.ZP,90);
    poses.scale((float)scale,(float)scale,(float)scale);
    item.submit(poses,out,0xf000f0,OverlayTexture.NO_OVERLAY,0);
    poses.popPose();
  }

  private GraftingRenderer() {}
}
