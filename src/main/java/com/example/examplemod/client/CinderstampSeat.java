package com.example.examplemod.client;

import com.example.examplemod.ReconstructionContent;
import java.util.function.Consumer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3fc;

/** Bottom edge of a generated head bridge in its FIXED display transform. */
final class CinderstampSeat implements Consumer<Vector3fc> {
  private static final float DEPTH = 1 / 32F;
  private static final float EPSILON = .00001F;
  private int corners;
  private boolean slab = true;
  private float front = Float.POSITIVE_INFINITY, back = Float.POSITIVE_INFINITY;

  static float edge(ItemStack part, ItemStackRenderState item) {
    if (item == null || !part.is(ReconstructionContent.BRIDGE.get())) return Float.NaN;
    return generatedEdge(item);
  }

  static float generatedEdge(ItemStackRenderState item) {
    var seat = new CinderstampSeat();
    item.visitExtents(seat);
    // Leave custom 3D models and missing extrusion data at their authored heights.
    return seat.slab && seat.corners == 255 && Math.abs(seat.front - seat.back) <= EPSILON
        ? seat.front : Float.NaN;
  }

  @Override public void accept(Vector3fc v) {
    float x = Math.abs(v.x()), y = Math.abs(v.y());
    if (x > .5F + EPSILON || y > .5F + EPSILON || Math.abs(Math.abs(v.z()) - DEPTH) > EPSILON) {
      slab = false;
    } else if (x >= .5F - EPSILON && y >= .5F - EPSILON) {
      // Both broad faces span the whole canvas, including empty margins.
      int corner = (v.x() > 0 ? 1 : 0) | (v.y() > 0 ? 2 : 0) | (v.z() > 0 ? 4 : 0);
      corners |= 1 << corner;
    } else {
      // Side edges follow the generated perimeter and extend to both depth planes.
      if (v.z() > 0) front = Math.min(front, v.y());
      else back = Math.min(back, v.y());
    }
  }

  static float height(float edge, float authored, float surface, float tilt, float size) {
    if (!Float.isFinite(edge)) return authored;
    double a = Math.toRadians(tilt);
    float seated = surface + (float)(size * (DEPTH * Math.sin(a) - edge * Math.cos(a)));
    // Keep any intentional dip below the melt and the existing flat press height.
    return Math.min(authored, seated);
  }
}
