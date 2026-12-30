package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

/** Small mechanisms and illuminated display planes. North-facing model coordinates, in pixels. */
record LabOptics(PoseStack.Pose pose, VertexConsumer out, int light) {
  static final Identifier WHITE =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/effect/anvil_energy.png");
  private static final Direction[] SIDES = Direction.values();
  private static final int FULL = 0xf000f0;

  void panel(int color, float x, float y, float z, float X, float Y) {
    face(Direction.NORTH, FULL, color, x, y, z, X, Y, z);
  }

  void glow(int color, float x, float y, float z, float X, float Y, float Z) {
    for (var side : SIDES) face(side, FULL, color, x, y, z, X, Y, Z);
  }

  void box(int color, float x, float y, float z, float X, float Y, float Z) {
    for (var side : SIDES) face(side, light, color, x, y, z, X, Y, Z);
  }

  private void face(Direction side, int illumination, int color,
      float x, float y, float z, float X, float Y, float Z) {
    // Each nibble selects a vertex, with X/Y/Z as its low three bits.
    int corners = switch (side) {
      case UP -> 0x2673;
      case DOWN -> 0x0154;
      case EAST -> 0x1375;
      case WEST -> 0x0462;
      case NORTH -> 0x0231;
      case SOUTH -> 0x4576;
    };
    for (int shift = 12; shift >= 0; shift -= 4) {
      int corner = corners >> shift;
      out.addVertex(pose, (corner & 1) == 0 ? x : X, (corner & 2) == 0 ? y : Y,
              (corner & 4) == 0 ? z : Z)
          .setColor(0xff000000 | color).setUv(.5F, .5F)
          .setOverlay(OverlayTexture.NO_OVERLAY).setLight(illumination)
          .setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
    }
  }
}
