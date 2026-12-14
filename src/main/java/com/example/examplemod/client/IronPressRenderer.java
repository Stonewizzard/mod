package com.example.examplemod.client;

import static com.example.examplemod.client.GuardianRenderer.ease;

import com.example.examplemod.IronPressModel;
import com.example.examplemod.WorkshopProcess;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Press, channel and nozzle follow the synchronized operation. Idle glass shows banked measures. */
final class IronPressRenderer {
  private IronPressRenderer() {}

  static void submit(PoseStack poses, SubmitNodeCollector collector, int phase, float t, int light,
      float pull, float level, int choice, ItemStackRenderState target, ItemStackRenderState donor, int design) {
    boolean distill = phase == WorkshopProcess.DISTILL;
    boolean infuse = phase == WorkshopProcess.INFUSE;
    float close = distill ? ease(t, .06F, .31F) - ease(t, .66F, .94F) : 0;
    for (var layer : IronPressModel.layers(design)) {
      poses.pushPose();
      switch (layer.part()) {
        case HOOD -> poses.translate(0, -19 * close, 0);
        case RATCHET -> GuardianRenderer.spin(poses, 80, 51, -143 * close);
        case PULL -> poses.translate(0, -5 * pull, 0);
      }
      boolean tile = !layer.texture().equals("metal");
      var texture = tile ? Identifier.withDefaultNamespace("textures/block/" + layer.texture() + ".png")
          : WorkshopMesh.TEXTURE;
      collector.submitCustomGeometry(poses, RenderTypes.entitySolid(texture), (p, v) -> {
        var m = new WorkshopMesh(p, v, light);
        m.tile = tile;
        layer.draw(m);
      });
      poses.popPose();
    }
    float mass = distill ? 1 - ease(t, .21F, .32F) : 1;
    WorkshopRenderer.display(poses, collector, donor, light, 63, 24 + 6 * mass, 13 * mass);
    WorkshopRenderer.display(poses, collector, target, infuse ? 0xf000f0 : light, 0, 21, 10);
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WorkshopMesh.TEXTURE), (p, v) -> {
      var m = new WorkshopMesh(p, v, light);
      int tooth = Math.floorMod(choice, 8);
      float x = -22 + 2*(tooth%4), y = tooth < 4 ? 26 : 23;
      m.glow(0xffdc75, x, y, -13, x+2, y+2, -12);
      if (level > 0) {
        float top = 33 + 36 * level;
        m.glow(0x127b6e, -8, 33, -7, 7, top, 6);
        m.glow(0x4bdda0, -8, Math.max(33, top-1), -7.5F, 7, top, -7);
        if (top > 34) m.glow(0x93f7b5, -6, 34, -7.4F, -5, top-1, -7);
      }
      if (distill) melt(m, t);
      if (infuse) pour(m, t);
    });
  }

  private static void melt(WorkshopMesh m, float t) {
    if (t > .29F && t < .69F) {
      m.glow(0xff9d32, 51, 23, -13, 75, 24.5F, -11);
      for (int i = 0; i < 10; i++) {
        float s = (t * 6 + i * .1F) % 1, x = 63 + ((i*13)%21-10) * (1+s*.6F);
        m.glow(0xffcd6d, x, 23+s*6, -14-s*5, x+1, 24+s*6, -13-s*5);
      }
    }
    float bottom = 32 + 39 * ease(t, .57F, .77F), top = 32 + 39 * ease(t, .29F, .46F);
    if (top > bottom) m.glow(0x36c589, 60, bottom, -3, 66, top, 3);
    float left = 63 * (1 - ease(t, .44F, .63F)), right = 63 * (1 - ease(t, .76F, .96F));
    if (right > left) {
      m.glow(0x56efbb, left, 71, -4.5F, right, 74, 3);
      m.glow(0xcaff9c, left, 73, -4.8F, right, 74, -4.5F);
    }
  }

  private static void pour(WorkshopMesh m, float t) {
    float lo = 26 - 10 * ease(t, .04F, .19F), hi = 26 - 10 * ease(t, .79F, .94F);
    if (hi <= lo) return;
    m.glow(0x37d694, -3, lo, -3, 3, hi, 2);
    m.glow(0xb6ffad, -2, lo, -3.5F, 0, hi, 1);
    if (lo > 17) return;
    for (int i = 0; i < 9; i++) {
      float f = (t * 4.5F + i * .13F) % 1, u = ((i*13)%17-8) * f;
      float h = lo + f * 9;
      m.glow(0xbaff91, u, h, -4+i%3, u+1.4F, h+1.6F, -2+i%3);
    }
  }
}
