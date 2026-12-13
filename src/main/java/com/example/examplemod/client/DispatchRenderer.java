package com.example.examplemod.client;

import com.example.examplemod.DispatchContent;
import com.example.examplemod.ExampleMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Overlay only inscribed barrels. Leave the vanilla model and other mods' renderers alone. */
@EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class DispatchRenderer {
  private static final Identifier WHITE =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/effect/anvil_energy.png");
  private static final ContextKey<List<Glyph>> MARKS =
      new ContextKey<>(Identifier.fromNamespaceAndPath(ExampleMod.MODID, "dispatch_faces"));
  private static final Direction[] SIDES = Direction.values();
  private static final String[] ARROW = {
    "   ####   ",
    "  #+**+#  ",
    " #+****+# ",
    "#+**##**+#",
    "#**#**#**#",
    " ###+*### ",
    "  #+**+#  ",
    "  #*##*#  ",
    "   #++#   ",
    "    ##    "
  };
  private static final String[] RIM = {"  #**#  ", " #****# ", "#**##**#"};

  private record Glyph(BlockPos pos, Direction face, Direction up, boolean rim, boolean bound) {}

  @SubscribeEvent
  public static void tooltip(ItemTooltipEvent event) {
    if (!event.getItemStack().is(DispatchContent.STYLUS.get())) return;
    var lines = event.getToolTip();
    lines.add(Component.literal("Etch a barrel face • Bind it with a Linking Rod"));
    lines.add(Component.literal("Tap its arrow to send one item into the next barrel"));
    lines.add(Component.literal("Use the rim if covered • Sneak to erase"));
  }

  @SubscribeEvent
  public static void extract(ExtractLevelRenderStateEvent event) {
    var world = event.getLevel();
    Vec3 camera = event.getRenderState().cameraRenderState.pos;
    var glyphs = new ArrayList<Glyph>();
    for (var barrel : DispatchContent.visibleBarrels()) {
      var pos = barrel.getBlockPos();
      if (barrel.getLevel() != world || !world.hasChunkAt(pos)
          || world.getBlockEntity(pos) != barrel) continue;
      var view = camera.subtract(Vec3.atCenterOf(pos));
      if (view.lengthSqr() > 32 * 32) continue;
      for (var face : SIDES) {
        if (view.x * face.getStepX() + view.y * face.getStepY() + view.z * face.getStepZ() <= .5)
          continue;
        var adjacent = pos.relative(face);
        if (!world.hasChunkAt(adjacent) || world.getBlockState(adjacent).is(Blocks.BARREL)) continue;
        for (var mark : SIDES) {
          if (face == mark.getOpposite() || !DispatchContent.etched(barrel, mark)) continue;
          var up = face == mark
              ? face.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP
              : mark;
          glyphs.add(new Glyph(pos, face, up, face != mark, DispatchContent.bound(barrel, mark)));
        }
      }
    }
    if (!glyphs.isEmpty()) event.getRenderState().setRenderData(MARKS, List.copyOf(glyphs));
  }

  @SubscribeEvent
  public static void submit(SubmitCustomGeometryEvent event) {
    var level = event.getLevelRenderState();
    var glyphs = level.getRenderData(MARKS);
    if (glyphs == null) return;
    var poses = event.getPoseStack();
    var camera = level.cameraRenderState.pos;
    for (var glyph : glyphs) {
      var center = Vec3.atCenterOf(glyph.pos).subtract(camera);
      poses.pushPose();
      poses.translate(center.x, center.y, center.z);
      poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
      event.getSubmitNodeCollector().submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE),
          (pose, vertices) -> draw(glyph, pose, vertices));
      poses.popPose();
    }
  }

  // Draw runs of pixels, flush to the wood. Adjacent chevrons actually point into the receiver.
  private static void draw(Glyph glyph, PoseStack.Pose pose, VertexConsumer out) {
    String[] rows = glyph.rim ? RIM : ARROW;
    for (int row = 0; row < rows.length; row++) {
      String line = rows[row];
      int top = (glyph.rim ? 8 : 5) - row;
      for (int x = 0; x < line.length();) {
        char pixel = line.charAt(x);
        int end = x + 1;
        while (end < line.length() && line.charAt(end) == pixel) end++;
        if (pixel != ' ') {
          int color = switch (pixel) {
            case '+' -> glyph.bound ? 0xc2ffff : 0xffe4a1;
            case '*' -> glyph.bound ? 0x43e6d5 : 0xf59845;
            default -> 0x382327;
          };
          int left = x - line.length() / 2, right = end - line.length() / 2;
          vertex(glyph, pose, out, left, top - 1, color);
          vertex(glyph, pose, out, right, top - 1, color);
          vertex(glyph, pose, out, right, top, color);
          vertex(glyph, pose, out, left, top, color);
        }
        x = end;
      }
    }
  }

  private static void vertex(Glyph glyph, PoseStack.Pose pose, VertexConsumer out,
      int u, int v, int color) {
    var face = glyph.face;
    int x = face.getStepX(), y = face.getStepY(), z = face.getStepZ();
    int a = glyph.up.getStepX(), b = glyph.up.getStepY(), c = glyph.up.getStepZ();
    // Right = up cross normal. Keep the overlay clear of depth fighting at play distance.
    out.addVertex(pose,
        8.04F * x + u * (b * z - c * y) + v * a,
        8.04F * y + u * (c * x - a * z) + v * b,
        8.04F * z + u * (a * y - b * x) + v * c)
        .setColor(0xff000000 | color).setUv(.5F, .5F).setOverlay(OverlayTexture.NO_OVERLAY)
        .setLight(0xf000f0).setNormal(pose, x, y, z);
  }
}
