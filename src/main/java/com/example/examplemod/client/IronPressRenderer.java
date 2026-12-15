package com.example.examplemod.client;

import static com.example.examplemod.client.GuardianRenderer.ease;

import com.example.examplemod.IronPressModel;
import com.example.examplemod.WorkshopGeometry;
import com.example.examplemod.WorkshopProcess;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;

/** The server supplies the same bank and timing for the glass, honeycomb and moon. */
final class IronPressRenderer {
  private IronPressRenderer() {}

  static void submit(PoseStack poses, SubmitNodeCollector collector, int phase, float t, int light,
      float pull, float level, int choice, ItemStackRenderState target, ItemStackRenderState donor, int design) {
    boolean distill = phase == WorkshopProcess.DISTILL;
    boolean infuse = phase == WorkshopProcess.INFUSE;
    float close = distill ? ease(t, .06F, .31F) - ease(t, .66F, .94F) : 0;
    float descent = infuse ? ease(t, 0, .19F) - ease(t, .79F, 1) : 0;
    for (var layer : IronPressModel.layers(design)) {
      poses.pushPose();
      switch (layer.part()) {
        case HOOD -> poses.translate(0, -19 * close, 0);
        case RATCHET -> GuardianRenderer.spin(poses, 80, 51, -143 * close);
        case PULL -> poses.translate(0, -3 * pull, 0);
        case WINGS -> poses.translate(0, close * (Math.cos(t * Math.PI * 22) - 1), 0);
        case STAR -> poses.translate(0, -6 * descent, 0);
      }
      WorkshopLayers.submitLayer(poses, collector, light, layer.texture(), layer::draw);
      poses.popPose();
    }
    // Clear the ram before contact. On the telescope the donor rises into the optics instead.
    float mass = distill ? 1 - ease(t, .13F, .27F) : 1;
    float height = design == 2 ? 42 - 12 * mass : 24 + 6 * mass;
    WorkshopRenderer.display(poses, collector, donor, light, 63, height, 13 * mass);
    WorkshopRenderer.display(poses, collector, target, infuse ? 0xf000f0 : light, 0,
        design == 2 ? 20 : 21, design == 2 ? 8 : 10);

    var g = new WorkshopLayers(design, choice);
    int tooth = Math.floorMod(choice, 8);
    float x = -22 + 2*(tooth%4), y = tooth < 4 ? 26 : 23;
    g.glow(0xffdc75, x, y, -13, x+2, y+2, -12);
    // Extend the cable into the housing while pulling, including the last partial link.
    if (pull > 0) {
      switch (design) {
        case 0 -> {
          g.material("polished_deepslate");
          g.box(0xffffff, 19,46-3*pull,-13, 21,46,-9);
        }
        case 1 -> {
          g.material("yellow_terracotta");
          g.box(0xffffff, 17,37-3*pull,-12, 20,37,-10);
        }
        case 2 -> {
          g.material("gold_block");
          g.box(0xf2c18c, 18,32-3*pull,-11, 19,32,-10);
        }
      }
    }
    switch (design) {
      case 0 -> mill(g, level, distill, t);
      case 1 -> hive(g, level, distill, t, close);
      case 2 -> moon(g, level, distill, t, descent);
    }
    if (infuse) pour(g, t, design);
    g.submit(poses, collector, light);
  }

  private static void mill(WorkshopGeometry g, float level, boolean distill, float t) {
    if (level > 0) {
      float top = 33 + 36 * level;
      g.material("water_still");
      g.glow(0x40d9ae, -8,33,-7, 7,top,6);
      g.glow(0x9effcf, -8,Math.max(33,top-1),-7.5F, 7,top,-7);
      if (top > 35) g.glow(0x8af6c6, -6,34,-7.4F, -5,top-1,-7);
    }
    if (!distill) return;
    if (t > .29F && t < .69F) {
      g.material("lava_still");
      g.glow(0xffd690, 51,23,-15, 75,24,-14);
      g.material("metal");
      for (int i = 0; i < 10; i++) {
        float s = (t * 6 + i * .1F) % 1, x = 63 + ((i*13)%21-10) * (1+s*.6F);
        g.glow(0xffcd6d, x,23+s*6,-16-s*5, x+1,24+s*6,-15-s*5);
      }
    }
    // Follow the rising pipe then cross the open trough under the eaves.
    float bottom = 37 + 34 * ease(t, .57F, .77F), top = 37 + 34 * ease(t, .29F, .46F);
    g.material("water_flow");
    if (top > bottom) g.glow(0x37cd97, 60,bottom,-3, 66,top,3);
    float left = 63 * (1 - ease(t, .44F, .63F)), right = 63 * (1 - ease(t, .76F, .96F));
    if (right > left) {
      g.glow(0x56efbb, left,71,-7.5F, right,74,3);
      g.glow(0xcaff9c, left,73,-7.75F, right,74,-7.5F);
    }
    float lo = 71 - 38 * ease(t, .63F, .78F), hi = 71 - 38 * ease(t, .91F, 1);
    lo = Math.max(lo, 33 + 36 * level);
    if (hi > lo) g.glow(0x74ffbd, 0,lo,-7, 6,hi,-5);
  }

  private static void hive(WorkshopGeometry g, float level, boolean distill, float t, float close) {
    // The floor of each chamber is a separate, countable measure. Keep a bright meniscus.
    g.material("water_still");
    float remaining = level * IronPressModel.WELLS.size();
    for (var cell : IronPressModel.WELLS) {
      if (remaining <= 0) break;
      int x = cell.x(), y = cell.y()-3, z = cell.front();
      float top = y + Math.min(1, remaining) * 6;
      g.glow(0xffad22, x-5,y,z, x+5,top,z+1);
      g.glow(0xffea7b, x-4,Math.max(y,top-1),z-.5F, x+4,top,z);
      remaining--;
    }
    if (!distill) return;
    if (close > 0) {
      // A tongue unfurls from between the forelegs to draw from the donor flower.
      g.material("stripped_mangrove_log");
      g.box(0xffffff, 61,45-19*close,-4, 65,45,-1);
      g.material("water_flow");
      g.glow(0xffb332, 62,45-19*close,-5, 64,45,-4);
    }
    // A chain of nectar beads arcs from the mouth into the crown of the hive.
    g.material("water_still");
    for (int i = 0; i < 6; i++) {
      float u = (t-.29F-.06F*i)/.39F;
      if (u <= 0 || u >= 1) continue;
      float x = 63 - 56*u, y = 52 + 20*u + 25*u*(1-u);
      // Recede between the tree and bee to pass through the narrow middle cell.
      float z = -6 - 9*(ease(x,41,47) + 1-ease(x,15,23));
      g.glow(0xffb526, x-1,y-1,z-1, x+1,y+1,z+1);
      g.glow(0xffec9d, x-1,y,z-1.5F, x,y+1,z-1);
    }
  }

  private static void moon(WorkshopGeometry g, float level, boolean distill, float t, float descent) {
    if (descent > 0) {
      g.material("gold_block");
      g.box(0xf2c18c, 0,74-6*descent,1, 2,74,3);
    }
    g.material("sea_lantern");
    float stars = level * IronPressModel.STARS.size();
    for (var s : IronPressModel.STARS) {
      if (stars <= 0) break;
      int x = s.x(), y = s.y(), z = s.front();
      float top = y - 2 + Math.min(1, stars) * 4;
      g.glow(0xbeb6ff, x-2,y-2,z-1, x+2,top,z);
      g.glow(0xffffff, x-1,y-2,z-2, x+1,top,z-1);
      stars--;
    }
    if (!distill) return;
    // Shooting stars pass from the eyepiece to the suspended prism. A second
    // pulse follows the light from the prism to each newly illuminated socket.
    for (int i = 0; i < 7; i++) {
      float u = (t-.28F-.022F*i)/.55F;
      if (u <= 0 || u >= 1) continue;
      float count = level * IronPressModel.STARS.size();
      int index = Math.min(11, (int)count);
      var from = IronPressModel.STARS.get(Math.max(0, index-1));
      var to = IronPressModel.STARS.get(index);
      float a = Math.min(1,u*2), b = Math.max(0,u*2-1);
      float x = 25 - 24*a + b*(from.x()-1 + (to.x()-from.x())*(count-index));
      float y = 48 + 13*a + b*(from.y()-61 + (to.y()-from.y())*(count-index));
      float r = i == 0 ? 1.5F : .85F;
      float z = -7.9F - 9*(1-ease(x,18,22))*(1-ease(y,72,78)) + .08F*i;
      g.glow(i == 0 ? 0xffffff : 0xcc8bff, x-r,y-r,z, x+r,y+r,z+1);
    }
  }

  private static void pour(WorkshopGeometry g, float t, int design) {
    int tip = 26 - design;
    float lo = tip - (tip-16)*ease(t,.04F,.19F), hi = tip - (tip-16)*ease(t,.79F,.94F);
    if (hi <= lo) return;
    int body = switch (design) { case 1 -> 0xffa520; case 2 -> 0xb796ff; default -> 0x3bf4af; };
    int light = switch (design) { case 1 -> 0xffef9c; case 2 -> 0xd7eaff; default -> 0xb6ffad; };
    g.material("water_flow");
    g.glow(body, -2,lo,-2, 2,hi,2);
    g.glow(light, -2,lo,-3, -1,hi,-2);
    if (lo > 17) return;
    g.material("water_still");
    for (int i = 0; i < 8; i++) {
      float f = (t * 4.5F + i * .13F) % 1;
      float x = (i%2 == 0 ? 1 : -1) * (2.6F + 2.7F*f);
      float h = 16 + f * (1-f) * 19;
      g.glow(light, x-.5F,h,-5-i*.4F, x+.5F,h+1,-4-i*.4F);
    }
  }
}
