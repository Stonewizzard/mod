package com.example.examplemod.client;

import com.example.examplemod.WorkshopBlockEntity;
import com.example.examplemod.WorkshopKind;
import com.example.examplemod.WorkshopProcess;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Use the actual offering as the surface of the infection. The temple controls
 * the larger motion. The small growth here never hides the relic inside a box. */
public final class SculkOffering {

  // The first interaction is final. Show the price while aiming, with no extra input.
  private static int hintDelay;

  public static void hint(ClientTickEvent.Post event) {
    var mc = Minecraft.getInstance();
    if (mc.gui.screen() != null || mc.level == null || mc.player == null || mc.player.isSpectator()
        || mc.player.getMainHandItem().isEmpty() || !(mc.hitResult instanceof BlockHitResult hit)
        || !(mc.level.getBlockEntity(hit.getBlockPos()) instanceof WorkshopBlockEntity be)
        || be.kind() != WorkshopKind.SCULK || be.layout() != 1 || !be.formed()
        || !be.process().target.isEmpty()) {
      hintDelay = 0;
      return;
    }
    if (hintDelay > 0) {
      hintDelay--;
      return;
    }
    hintDelay = 35;
    if (WorkshopProcess.offeringEligible(mc.player.getMainHandItem())) {
      var text = Component.literal(WorkshopProcess.offeringHint(mc.player.getAbilities().instabuild));
      // Deliver the same action bar event as the server hint, entirely locally.
      new ClientboundSetActionBarTextPacket(text).handle(mc.player.connection);
    }
  }

  static final int SIZE = 16;
  private static final int MINT = 0x73ffdf, BONE = 0xdef9d4;
  private static final int[] RIND = {0x00121f, 0x08323f, 0x051427, 0x0d4350, 0x00616d, 0x0c8182};
  private final Map<Identifier, Skin> skins = new HashMap<>();
  private record Cell(float x, float y, int seed, boolean edge) {}
  record Skin(List<Cell> cells, float size) {}

  Skin skin(ItemStack item) {
    var id = BuiltInRegistries.ITEM.getKey(item.getItem());
    return skins.computeIfAbsent(id, SculkOffering::read);
  }

  private static Skin read(Identifier id) {
    var png = Identifier.fromNamespaceAndPath(id.getNamespace(), "textures/item/" + id.getPath() + ".png");
    var resources = Minecraft.getInstance().getResourceManager();
    try (var stream = resources.getResourceOrThrow(png).open(); var image = NativeImage.read(stream)) {
      int n = Math.min(32, Math.min(image.getWidth(), image.getHeight()));
      float size = (float) SIZE / n;
      boolean[][] mask = new boolean[n+2][n+2];
      for (int i=0; i<n; i++) for (int j=0; j<n; j++) {
        int u = (int)((i+.5F)*image.getWidth()/n);
        int v = (int)((j+.5F)*image.getHeight()/n);
        mask[i+1][j+1] = (image.getPixel(u,v) >>> 24) >= 128;
      }
      var cells = new ArrayList<Cell>();
      for (int i=1; i<=n; i++) for (int j=1; j<=n; j++) {
        if (!mask[i][j]) continue;
        boolean edge = !(mask[i-1][j] && mask[i+1][j] && mask[i][j-1] && mask[i][j+1]);
        int seed = i*73 + j*179 + i*j*11 + (i^j)*31;
        cells.add(new Cell((i-1)*size-SIZE*.5F, SIZE*.5F-j*size, seed, edge));
      }
      return new Skin(List.copyOf(cells), size);
    } catch (IOException ignored) {
      // A pack can replace a generated sprite with a model or atlas of its own.
      return new Skin(List.of(), 1);
    }
  }

  // Apply the generated item's fixed transform to both faces. Keep the shell a
  // fraction of a texel outside the sprite extrusion on either side.
  static void coat(Skin skin, WorkshopLayers temple, PoseStack poses, SubmitNodeCollector collector,
      int light, float height, boolean active, boolean corrupted) {
    if (skin == null || !corrupted) return;
    float t = temple.progress();
    var marks = new WorkshopLayers(temple.design(), 0);
    marks.material("white_concrete");
    float half = SIZE / 2F;
    for (var grain : skin.cells) {
      float bias = switch (temple.design()) {
        case 0 -> (grain.y + half) / SIZE; // The stain travels up from the altar.
        case 1 -> 1 - Math.abs(grain.x) / half; // Two jaws close from the sides.
        default -> (grain.x - grain.y + SIZE) / (2 * SIZE); // A fissure runs through the object.
      };
      float front = (t - .12F) * 2.06F - bias - (grain.seed%11)*.012F;
      if (active && front < 0) continue;
      boolean retained = grain.seed%9 < 2 || grain.edge && grain.seed%5 < 2;
      if (!retained && (!active || t > .72F + .22F * bias)) continue;
      int color = RIND[grain.seed % RIND.length];
      // Leave a hot, broken rim behind the advancing wave. Dark growth
      // otherwise disappears against the infested wall at the peak.
      if (active && front < .17F) color = front < .065F ? 0xfffbd4 : 0x90ffeb;
      else if (active && grain.edge && t < .84F) {
        float flash = t - .61F - bias*.09F;
        color = Math.abs(flash) < .07F ? BONE : grain.seed%5 < 2 ? MINT : 0x1ee6d5;
      } else if (grain.seed%17 < 2) color = 0x0fffe9;
      else if (grain.edge) color = 0x09b3b2;
      float depth = grain.edge ? .62F : .53F;
      marks.glow(color,grain.x,grain.y,-depth,grain.x+skin.size,grain.y+skin.size,depth);
    }
    poses.pushPose();
    poses.translate(0,height,0);
    poses.rotateDegrees(Axis.XP,30);
    marks.submit(poses,collector,light);
    poses.popPose();
  }

  private static float ease(float t) {
    t = Math.clamp(t, 0F, 1F);
    return t*t*(3-2*t);
  }

  static float bloom(WorkshopLayers m, float time, float t, boolean active, boolean corrupted) {
    float beat = .5F + .5F * (float)Math.sin(time*.18F);
    float lift = active ? ease(t/.4F) * ease((1-t)/.3F) : 0;
    float y = 22 + .7F*beat + lift * (m.design()==2 ? 5 : 3);
    if (corrupted && !active) return y;
    // A live offering wakes the roots. Legacy unconfirmed offerings remain safe.
    float reach = active ? ease((t-.035F)/.4F)*ease((1-t)/.28F) : 0;
    for (int side : new int[]{-1,1}) {
      int n = (int)(3 + beat + 11*reach);
      for (int i=0; i<n; i++) {
        int step = switch (m.design()) {
          case 0 -> i<4 ? i : i<9 ? 3 : 12-i;
          case 1 -> i<6 ? 0 : (i-5)/2;
          default -> i<5 ? 0 : i%5==0 ? 2 : 1;
        };
        int x = side*(6-step);
        int z = (side<0 ? -1 : 1) * (i<5 ? 2 : 1);
        float width = i+2<n ? 1.45F : .95F;
        m.material("sculk");
        m.box(0xffffff,x-width,15+i,z-width,x+width,16+i,z+width);
        m.material("white_concrete");
        if (i==n-1 || i%3==1) {
          int glow = i==n-1 ? MINT : 0x0d8e8b;
          m.glow(glow,x-.5F,15+i,z-width-.5F,x+.5F,16+i,z-width);
        }
      }
    }
    m.material("white_concrete");
    if (active) {
      // Release a shower of spores. In the fault they rush inwards instead.
      boolean inward = m.design()==2;
      for (int i=0; i<26; i++) {
        float s = ease((t-(inward?.17F:.56F)-.014F*(i%7))/.34F);
        if (s<=0 || s>=1) continue;
        float q = inward ? 1-s : s;
        float x = (i%2==0 ? -1 : 1)*(1 + q*(i%5+5));
        float h = 20+i%7+q*(4+i%10), z = -5+q*(i%4*3-1);
        float size = 3.5F*s*(1-s);
        m.glow(i%3==0 ? BONE : MINT,x,h,z,x+size,h+size,z+size);
      }
    }
    return y;
  }
}
