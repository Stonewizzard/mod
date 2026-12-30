package com.example.examplemod.client;

import com.example.examplemod.LabPart;
import com.example.examplemod.MicroscopeBlockEntity;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** The eyepieces read a live, sanitized display snapshot. They have no item transfer actions. */
public final class MicroscopeScreen extends Screen {
  private static final int WIDTH = 310, HEIGHT = 224;
  private static final int INK = 0xff101e2a, FRAME = 0xff334958, WHITE = 0xfff1fbff,
      MUTED = 0xffb4c8d3, CYAN = 0xff6cfff1, AMBER = 0xffffbd63;
  private final MicroscopeBlockEntity scope;
  private int left, top, zoom = 5;
  private double panX, panY;

  int zoom() { return zoom; }
  boolean panned() { return panX != 0 || panY != 0; }

  private MicroscopeScreen(MicroscopeBlockEntity scope) {
    super(Component.translatable("block.examplemod.comparison_microscope"));
    this.scope = scope;
  }

  public static void open(PlayerInteractEvent.RightClickBlock event) {
    var player = event.getEntity();
    if (!event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND
        || !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()
        || player.isShiftKeyDown() || !player.isAlive() || player.isSpectator()
        || !player.getAbilities().mayBuild ||
        !(event.getLevel().getBlockEntity(event.getPos()) instanceof MicroscopeBlockEntity scope)
        || scope.empty() || scope.isRemoved()) return;
    Minecraft.getInstance().gui.setScreen(new MicroscopeScreen(scope));
    event.setCancellationResult(InteractionResult.SUCCESS);
    event.setCanceled(true);
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void tick() {
    super.tick();
    var player = minecraft.player;
    if (player == null || scope.getLevel() != minecraft.level || scope.empty() || scope.isRemoved()
        || !player.isAlive() || player.distanceToSqr(Vec3.atCenterOf(scope.getBlockPos())) > 64)
      onClose();
  }

  @Override
  protected void init() {
    left = (width - WIDTH) / 2;
    top = (height - HEIGHT) / 2;
  }

  private void pan(double x, double y) {
    int edge = Math.max(0, zoom * 8 - 40);
    panX = Math.clamp(x, -edge, edge);
    panY = Math.clamp(y, -edge, edge);
  }

  @Override
  public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
    if (vertical == 0) return false;
    int next = Math.clamp(zoom + (vertical > 0 ? 1 : -1), 5, 14);
    double ratio = (double) next / zoom;
    zoom = next;
    pan(panX * ratio, panY * ratio);
    return true;
  }

  @Override
  public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
    if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
    pan(panX + dx, panY + dy);
    return true;
  }

  private static String label(String key, Object... args) {
    return Component.translatable("lab.examplemod.scope." + key, args).getString();
  }

  private void centered(GuiGraphicsExtractor g, String value, int cx, int y, int color) {
    g.text(font, value, cx - font.width(value)/2, y, color, false);
  }

  @Override
  public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
    int x = left, y = top;
    g.fill(x, y, x+WIDTH, y+HEIGHT, 0xff07111a);
    g.fill(x+1, y+1, x+WIDTH-1, y+HEIGHT-1, 0xffacc0c6);
    g.fill(x+2, y+2, x+WIDTH-2, y+HEIGHT-3, 0xffe1ece9);
    g.text(font, title, x+10, y+8, INK, false);
    String scale = label("zoom", zoom);
    g.text(font, scale, x+WIDTH-10-font.width(scale), y+8, FRAME, false);
    g.fill(x+5, y+21, x+WIDTH-5, y+HEIGHT-5, INK);
    g.fill(x+WIDTH/2-1, y+25, x+WIDTH/2, y+199, FRAME);
    for (int i = 0; i < 2; i++) lens(g, i, mouseX, mouseY);
    g.fill(x+9, y+202, x+WIDTH-9, y+203, FRAME);
    centered(g, label("controls"), x+WIDTH/2, y+208, MUTED);
    super.extractRenderState(g, mouseX, mouseY, partialTick);
  }

  private void lens(GuiGraphicsExtractor g, int slot, int mouseX, int mouseY) {
    int x = left + 12 + slot * 150, y = top, cx = x + 68, cy = y + 90;
    int tint = slot == 0 ? CYAN : AMBER;
    var stack = scope.part(slot);
    g.fill(x, y+27, x+3, y+36, tint);
    var name = stack.isEmpty() ? label("vacant") : stack.getHoverName().getString();
    if (font.width(name) > 126) {
      if (mouseX >= x && mouseX < x+135 && mouseY >= y+22 && mouseY < y+41)
        g.setTooltipForNextFrame(Component.literal(name), mouseX, mouseY);
      // Grade and custom prefixes can be long. Preserve the distinguishing end of the name.
      var base = stack.getItem().components().getOrDefault(DataComponents.ITEM_NAME, Component.empty()).getString();
      if (!base.isEmpty() && name.endsWith(base)) name = base;
    }
    if (font.width(name) <= 126) g.text(font, name, x+7, y+28, tint, false);
    else {
      var lines = font.split(Component.literal(name), 126);
      if (lines.size() == 2) {
        g.text(font, lines.getFirst(), x+7, y+23, tint, false);
        g.text(font, lines.getLast(), x+7, y+32, tint, false);
      } else g.text(font, font.plainSubstrByWidth(name, 118) + "…", x+7, y+28, tint, false);
    }
    // Matched focal planes, sensor divisions and one shared zoom/pan transform.
    g.fill(cx-50, cy-49, cx+50, cy+49, FRAME);
    g.fill(cx-49, cy-48, cx+49, cy+48, 0xff07121b);
    for (int i = -4; i <= 4; i++) {
      int tick = i % 2 == 0 ? 4 : 2;
      g.fill(cx-49, cy+i*10, cx-49+tick, cy+i*10+1, MUTED);
      g.fill(cx+49-tick, cy+i*10, cx+49, cy+i*10+1, MUTED);
      g.fill(cx+i*10, cy-48, cx+i*10+1, cy-48+tick, MUTED);
      g.fill(cx+i*10, cy+48-tick, cx+i*10+1, cy+48, MUTED);
    }
    if (stack.isEmpty()) {
      g.fill(cx-5, cy, cx+6, cy+1, FRAME);
      g.fill(cx, cy-5, cx+1, cy+6, FRAME);
      centered(g, label("load"), cx, y+157, MUTED);
      return;
    }
    g.enableScissor(cx-44, cy-43, cx+44, cy+43);
    g.pose().pushMatrix();
    g.pose().translate(cx + (float) panX - 8*zoom, cy + (float) panY - 8*zoom);
    g.pose().scale(zoom);
    g.item(stack, 0, 0, slot);
    g.pose().popMatrix();
    g.disableScissor();

    var part = LabPart.read(stack);
    measure(g, x, y+143, "original", percent(part.excavated()), WHITE);
    measure(g, x, y+154, "current", percent(part.current()), tint);
    measure(g, x, y+165, "matrix", origin(part.matrix()), WHITE);
    measure(g, x, y+176, "crust", origin(part.crust()), WHITE);
    measure(g, x, y+187, "strokes", part.strokes() < 0 ? "—" : Integer.toString(part.strokes()), WHITE);
  }

  private static String percent(int value) {
    return value < 0 ? "—" : value + "%";
  }

  private static String origin(String name) {
    return name.isEmpty() ? "—" : name.substring(0,1) + name.substring(1).toLowerCase(Locale.ROOT);
  }

  private void measure(GuiGraphicsExtractor g, int x, int y, String key, String value, int color) {
    g.text(font, label(key), x, y, MUTED, false);
    g.text(font, value, x+135-font.width(value), y, color, false);
  }
}
