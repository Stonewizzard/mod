package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.WorkshopBlockEntity;
import com.example.examplemod.WorkshopKind;
import com.example.examplemod.WorkshopProcess;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Moving material, actual inputs and chain telltales. Origin is the center of the controller's
 * bottom face. All lengths use the north-facing block models' 16-pixel grid. */
public final class WorkshopRenderer
    implements BlockEntityRenderer<WorkshopBlockEntity, WorkshopRenderer.State> {
  private static final Identifier WHITE =
      Identifier.fromNamespaceAndPath(ExampleMod.MODID, "textures/effect/anvil_energy.png");
  private static final Direction[] SIDES = Direction.values();
  private static final int BRIGHT = 0xf000f0;
  private static final Dye MAGMA = new Dye(0xd93e12, 0xff8217, 0xffec80);
  private static final Dye WATER = new Dye(0x1d62ac, 0x2caee5, 0xbdfbff);
  private static final Dye DEW = new Dye(0x167858, 0x57e591, 0xdbff9d);
  private static final Dye ALLOY = new Dye(0xbc4132, 0xff825c, 0xffefaa);
  private record Dye(int body, int lip, int glint) {}

  private final ItemModelResolver resolver;
  private final WeakHashMap<WorkshopBlockEntity, Motion> motions = new WeakHashMap<>();

  public WorkshopRenderer(BlockEntityRendererProvider.Context context) {
    resolver = context.itemModelResolver();
  }

  @Override
  public AABB getRenderBoundingBox(WorkshopBlockEntity be) {
    return new AABB(be.getBlockPos()).inflate(6, 0, 6).expandTowards(0, 5, 0);
  }

  /** Snapshot all mutable process data before the deferred geometry pass. */
  private record Frame(WorkshopKind kind, int phase, int layout, int choice, int heat, int chill,
      float time, float progress, float leftPull, float rightPull, float level,
      boolean hot, boolean cold, int light) {}

  public static final class State extends BlockEntityRenderState {
    private Frame frame;
    private int turn;
    private ItemStackRenderState target, donor, hot, cold;
  }

  // Fill the gap between server updates, without predicting a phase change or recipe result.
  private static final class Motion {
    private int ticks, phase = -1, heat, chill, units;
    private long update, left = -100, right = -100;

    Frame sample(WorkshopBlockEntity be, WorkshopProcess p, long now, float partial, int light) {
      boolean forge = be.kind() == WorkshopKind.FOUNDRY;
      if (phase != -1) {
        if (heat != p.heat) left = now;
        if (chill != p.chill || (!forge && phase != p.phase && p.phase > 0
            && p.phase != WorkshopProcess.DISTILL)) right = now;
      }
      if (phase != p.phase) {
        units = switch (p.phase) {
          case WorkshopProcess.DISTILL -> p.yieldUnits();
          case WorkshopProcess.INFUSE -> -p.infusionCost();
          default -> 0;
        };
      }
      if (phase != p.phase || ticks != p.ticks || heat != p.heat || chill != p.chill) update = now;
      phase = p.phase;
      ticks = p.ticks;
      heat = p.heat;
      chill = p.chill;
      int rate = forge ? (phase == WorkshopProcess.MELT ? heat : chill) : 1;
      float elapsed = Math.clamp(now - update + partial, 0F, 2F);
      float t = phase == 0 ? 0 : clamp(1 - (ticks - rate * elapsed) / Math.max(1, p.duration));
      float volume = p.fluid + units * (phase == WorkshopProcess.DISTILL
          ? smooth((t - .46F) / .53F) : smooth(t / .8F));
      return new Frame(be.kind(), phase, be.layout(), p.choice, heat, chill, now % 65536 + partial,
          t, tug(now - left + partial), tug(now - right + partial), clamp(volume / WorkshopProcess.CAPACITY),
          p.hot.is(Items.LAVA_BUCKET), p.cold.is(Items.WATER_BUCKET), light);
    }

    private static float tug(float age) {
      return age < 0 || age > 8 ? 0 : sin(age * .3926991F);
    }
  }

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(
      WorkshopBlockEntity be, State s, float partial, Vec3 camera,
      ModelFeatureRenderer.CrumblingOverlay breaking) {
    BlockEntityRenderer.super.extractRenderState(be, s, partial, camera, breaking);
    var level = be.getLevel();
    s.frame = null;
    if (!be.formed() || level == null) return;
    s.turn = switch (be.front()) {
      case EAST -> -90;
      case SOUTH -> 180;
      case WEST -> 90;
      default -> 0;
    };
    var p = be.process();
    s.frame = motions.computeIfAbsent(be, ignored -> new Motion())
        .sample(be, p, level.getGameTime(), partial, s.lightCoords);
    s.target = item(be, p.target, 0);
    s.donor = item(be, p.donor, 1);
    s.hot = item(be, p.hot, 2);
    s.cold = item(be, p.cold, 3);
  }

  private ItemStackRenderState item(WorkshopBlockEntity be, ItemStack stack, int slot) {
    if (stack.isEmpty()) return null;
    var item = new ItemStackRenderState();
    resolver.updateForTopItem(item, stack, ItemDisplayContext.FIXED, be.getLevel(), null, slot);
    return item;
  }

  @Override
  public void submit(State s, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
    var f = s.frame;
    if (f == null) return;
    poses.pushPose();
    poses.translate(.5, 0, .5);
    poses.rotateDegrees(Axis.YP, s.turn);
    poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
    if (f.kind == WorkshopKind.FOUNDRY) {
      float remaining = f.phase == WorkshopProcess.QUENCH ? 0 : 1 - smooth(f.progress);
      float x = s.donor == null || s.target == null ? 0 : 2.8F;
      float size = (x == 0 ? 10 : 6) * remaining;
      display(poses, collector, s.target, f.light, -x, 15 + 2 * remaining, size);
      display(poses, collector, s.donor, f.light, x, 15 + 2 * remaining, size);
      display(poses, collector, s.hot, f.light, -80, 33, 9);
      display(poses, collector, s.cold, f.light, 80, 33, 9);
    } else {
      display(poses, collector, s.target, f.phase > 0 && f.phase != WorkshopProcess.DISTILL ? BRIGHT : f.light, 0, 17, 10);
      float mass = f.phase == WorkshopProcess.DISTILL || f.phase == WorkshopProcess.TREAT
          ? 1 - smooth(f.progress / .55F) : 1;
      display(poses, collector, s.donor, f.light, f.kind == WorkshopKind.STILL ? 64 : -48,
          29 + 3 * mass, 9 * mass);
    }
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WHITE), (p, v) -> {
      var effects = new Effects(p, v, f);
      effects.selection();
      switch (f.kind) {
        case FOUNDRY -> effects.foundry();
        case STILL -> effects.still();
        case TRANSFER -> effects.transfer();
        case ARRAY -> effects.array();
        default -> effects.treatment();
      }
    });
    poses.popPose();
  }

  private static void display(PoseStack poses, SubmitNodeCollector collector,
      ItemStackRenderState item, int light, float x, float y, float size) {
    if (item == null || size < .2F) return;
    poses.pushPose();
    // From the front of a north-facing workshop, the player's right points west.
    poses.translate(-x, y, 0);
    poses.rotateDegrees(Axis.XP, 30);
    poses.scale(size, size, size);
    item.submit(poses, collector, light, OverlayTexture.NO_OVERLAY, 0);
    poses.popPose();
  }

  private static float clamp(float t) {
    return Math.clamp(t, 0F, 1F);
  }

  private static float smooth(float t) {
    t = clamp(t);
    return t * t * (3 - 2 * t);
  }

  private static float sin(float radians) {
    return (float) Math.sin(radians);
  }

  private static float cos(float radians) {
    return (float) Math.cos(radians);
  }

  private record Effects(PoseStack.Pose pose, VertexConsumer out, Frame f) {
    void foundry() {
      float t = f.progress;
      boolean melting = f.phase == WorkshopProcess.MELT;
      boolean quenching = f.phase == WorkshopProcess.QUENCH;
      plinth(-80);
      plinth(80);
      valve(-32, f.leftPull, f.heat, MAGMA);
      valve(32, f.rightPull, f.chill, WATER);
      if (f.hot) pool(-80, 27, 2.5F, MAGMA);
      if (f.cold) pool(80, 27, 2.5F, WATER);
      if (melting || quenching) {
        int rate = melting ? f.heat : f.chill;
        Dye color = melting ? MAGMA : WATER;
        if (rate > 0) {
          feed(melting ? -80 : 80, 22, smooth(t / .2F), smooth((t - .8F) / .2F), rate, color);
          if (t > .2F && t < .89F) splash(quenching, color);
        }
        if (melting) {
          pool(0, 13, smooth((t - .2F) / .65F) * 1.75F, MAGMA);
        } else {
          // The alloy cools inward while the raised center seam contracts into the connector.
          float r = 4.8F - 2 * smooth(t);
          int metal = t < .48F ? MAGMA.lip : t < .75F ? ALLOY.lip : 0xd58b52;
          int light = t < .75F ? BRIGHT : f.light;
          box(light, -r, 13, -2, r, 14.7F, 2, metal);
          box(light, -1.6F, 13, -r, 1.6F, 15, r, metal);
          if (t > .2F && t < .98F) {
            float front = r * (1 - 2 * smooth((t - .2F) / .78F));
            glow(front - .6F, 15, -2, front + .6F, 15.35F, 2, WATER.glint);
          }
        }
      }
    }

    void still() {
      float t = f.progress;
      tower();
      valve(16, f.rightPull, -1, DEW);
      // The column has one physical tick per stored measure and a brass pressure nozzle.
      float top = 33 + f.level * 42;
      box(f.light, -6, 31, -6, 6, 33, 6, 0x533b31);
      box(f.light, -4, 29, -4, 4, 31, 4, 0xc1894f);
      box(f.light, -2, 27, -2, 2, 29, 2, 0x6e4c3d);
      glow(-2.4F, 26.8F, -2.4F, 2.4F, 27.6F, 2.4F, f.phase == WorkshopProcess.INFUSE ? DEW.glint : 0x50a482);
      for (int i = 1; i <= WorkshopProcess.CAPACITY; i++) {
        float y = 33 + i * 3.5F;
        boolean full = top >= y;
        box(full ? BRIGHT : f.light, -6, y - .6F, -7.6F, i % 3 == 0 ? -2 : -4, y, -7,
            full ? DEW.glint : 0xd79956);
      }
      if (f.level > 0) {
        glow(-5.8F, 33, -5.8F, 5.8F, top, 5.8F, DEW.body);
        glow(-5.95F, top - .35F, -5.95F, 5.95F, top + .45F, 5.95F, DEW.lip);
        for (int i = 0; i < 5; i++) {
          float y = 33 + (top - 33) * ((f.time / 46 + i * .2F) % 1);
          float x = 4 * sin(f.time * .1F + i * 2);
          glow(x, y, -6, x + .85F, y + .8F, -5.8F, DEW.lip);
        }
      }
      if (f.phase == WorkshopProcess.DISTILL) {
        float molten = smooth(t / .15F) * (1 - smooth((t - .5F) / .2F));
        pool(64, 27, 2.8F * molten, ALLOY);
        // First the meniscus climbs the glass riser, then vapor condenses in the top channel.
        float lo = 29 + 42 * smooth((t - .55F) / .2F);
        float hi = 29 + 42 * smooth((t - .07F) / .2F);
        if (hi > lo) {
          glow(61, lo, -3, 67, hi, 3, DEW.body);
          for (int i = 0; i < 5; i++) {
            float y = 29 + (f.time * .9F + i * 8) % 42;
            if (y >= lo && y < hi)
              glow(61.7F, y, -3.1F, 65.5F, Math.min(y + 1.6F, hi), -3, DEW.glint);
          }
        }
        feed(64, 70, smooth((t - .26F) / .19F), smooth((t - .68F) / .22F), 2, DEW);
        cascade(71, top, smooth((t - .45F) / .12F), smooth((t - .89F) / .11F), DEW);
      } else if (f.phase == WorkshopProcess.INFUSE) {
        cascade(27, 15, smooth((t - .12F) / .12F), smooth((t - .79F) / .1F), DEW);
        if (t > .24F && t < .95F) splash(false, DEW);
        pool(0, 13, 1.5F * smooth((t - .2F) / .3F) * (1 - smooth((t - .81F) / .19F)), DEW);
      }
    }

    // The index is one of eight choices. A second color distinguishes extracting from
    // strengthening, or locking from unveiling. Red marks irreversible random annulment.
    void selection() {
      if (f.kind != WorkshopKind.STILL && f.kind != WorkshopKind.TRANSFER
          && f.kind != WorkshopKind.UNVEILER && f.kind != WorkshopKind.INFLUENCE) return;
      float x = f.kind == WorkshopKind.TRANSFER ? 16 : -16;
      float angle = (f.choice % 8) * .7853982F;
      float dx = x + 4.2F * sin(angle), y = 24 + 4.2F * cos(angle);
      int color = f.kind == WorkshopKind.INFLUENCE ? (f.choice == 0 ? MAGMA.lip : 0xcb8afb)
          : f.choice == 16 ? 0xff363d : f.choice >= 8 ? MAGMA.glint : DEW.lip;
      glow(dx - .85F, y - .85F, -7.25F, dx + .85F, y + .85F, -6, color);
    }

    void transfer() {
      valve(16, f.rightPull, -1, ALLOY);
      if (f.phase == 0) return;
      float t = f.progress;
      if (f.choice == 16) {
        // No donor in the socket. A lost modifier breaks away and fades above the target.
        for (int i = 0; i < 10; i++) {
          float u = clamp(t * 1.4F - i * .04F);
          spark(5 * u * sin(i * 2.4F), 16 + 14 * u, 5 * u * cos(i * 2.4F),
              sin(u * 3.14159F), i % 2 == 0 ? ALLOY.lip : 0xff363d);
        }
        return;
      }
      pool(-48, 27, 2.8F * smooth(t / .22F) * (1 - smooth((t - .47F) / .24F)), ALLOY);
      feed(-48, 22, smooth((t - .2F) / .36F), smooth((t - .6F) / .34F), 2, ALLOY);
      if (t > .56F && t < .95F) splash(false, ALLOY);
    }

    /** A contiguous moving head and tail run between the intake and the falling lip.
     * The stream narrows when the player throttles the valve. */
    private void feed(float source, float bed, float head, float tail, int rate, Dye dye) {
      if (head <= tail) return;
      int side = source < 0 ? -1 : 1;
      float length = Math.abs(source) - (bed < 30 ? 8 : 0);
      float width = .8F + rate * .6F;
      float speed = .35F + .13F * rate;
      if (bed < 30 && tail < .12F) {
        float edge = Math.abs(source) - 8;
        channel(side, edge, edge + 4, bed + 8, bed + 8.8F, width, dye.lip);
        channel(side, edge, edge + 1, bed + 4, bed + 8, width, dye.body);
      }
      // Wave crests just clear the bronze rim so the current reads at player eye height.
      for (int i = 0; i < length;) {
        boolean falling = bed < 30 && i < 8;
        int end = i + (falling ? 1 : 4);
        float lo = Math.max(i, length * (1 - head)), hi = Math.min(end, length * (1 - tail));
        i = end;
        if (hi <= lo) continue;
        float wave = sin(lo * .39F + f.time * speed);
        float top = bed + 4.25F + wave * .38F;
        float bottom = bed;
        if (falling) {
          // The free stream turns down at the edge, following gravity into the work tray.
          bottom = bed + 1.65F - .15F * (8 - lo) * (8 - lo);
          top -= .15F * (8 - hi) * (8 - hi);
        }
        channel(side, lo, hi, bottom, top, width, dye.body);
        channel(side, lo, hi, top, top + .35F, width, wave > .5F ? dye.glint : dye.lip);
      }
    }

    private void channel(int side, float lo, float hi, float y, float top, float w, int color) {
      glow(side < 0 ? -hi : lo, y, -w, side < 0 ? -lo : hi, top, w, color);
    }

    private void cascade(float high, float low, float head, float tail, Dye dye) {
      if (high <= low || head <= tail) return;
      float y = high - (high - low) * head, top = high - (high - low) * tail;
      glow(-1.45F, y, -1.45F, 1.45F, top, 1.45F, dye.lip);
      for (int i = 0; i < 6; i++) {
        float h = high - (f.time * 1.6F + 7 * i) % 42;
        if (h > y && h < top)
          glow(-.9F, h, -1.6F, .6F, Math.min(top, h + 2.8F), -1.45F, dye.glint);
      }
    }

    private void pool(float x, float y, float height, Dye dye) {
      if (height <= .01F) return;
      glow(x - 4.8F, y, -4.8F, x + 4.8F, y + height, 4.8F, dye.body);
      glow(x - 4.8F, y + height, -4.8F, x + 4.8F, y + height + .16F, 4.8F, dye.lip);
      float dx = 2 * sin(f.time * .16F);
      glow(x + dx - 1, y + height + .16F, -3.4F, x + dx + 2, y + height + .25F, -2, dye.glint);
    }

    private void splash(boolean steam, Dye dye) {
      for (int i = 0; i < 9; i++) {
        float t = (f.time * (steam ? .039F : .081F) + .117F * i) % 1;
        float r = 1 + 5 * t;
        float x = r * sin(i * 2.4F), z = r * cos(i * 2.4F);
        float y = 15 + (steam ? t * 14 : 24 * t * (1 - t));
        float size = steam ? .9F * sin(t * 3.14159F) : .54F * (1 - t);
        spark(x, y, z, size, steam ? 0xc2e1e6 : i % 2 == 0 ? dye.glint : dye.lip);
      }
    }

    // Thin surface fittings follow the assembled Runestone. The two long foundry beams
    // are strapped at both ends, while the other machines have a single cap over the pull.
    private static final int BRASS = 0xc38b4c, EDGE = 0xf0c678, PATINA = 0x396f65, IRON = 0x443935;

    private void pulley(float x, float pull, int rate) {
      strap(x, -19);
      if (f.kind == WorkshopKind.FOUNDRY) strap(x, 18);
      // The saddle wraps under the beam to meet the chain bracket.
      box(f.light, x - 3, 32, -24.16F, x + 3, 37, -24, PATINA);
      box(f.light, x - 3, 31.86F, -24.16F, x + 3, 32, -20, PATINA);
      box(f.light, x - 7, 39, -24.12F, x + 7, 41, -24, BRASS);
      for (int side = -1; side <= 1; side += 2) {
        float pin = x + side * 6;
        box(f.light, pin - .5F, 39.5F, -24.22F, pin + .5F, 40.5F, -24.12F, EDGE);
      }
      // Two stepped octagons make a recessed bearing with a broad brass rim.
      box(f.light, x - 5, 37, -24.3F, x + 5, 43, -24.16F, BRASS);
      box(f.light, x - 3, 35, -24.28F, x + 3, 45, -24.16F, BRASS);
      box(f.light, x - 3, 44, -24.36F, x + 3, 45, -24.28F, EDGE);
      box(f.light, x - 4, 38, -24.4F, x + 4, 42, -24.3F, IRON);
      box(f.light, x - 2, 36, -24.42F, x + 2, 44, -24.3F, IRON);
      box(f.light, x - 1.5F, 38.5F, -24.62F, x + 1.5F, 41.5F, -24.42F, BRASS);
      box(f.light, x - .5F, 39.5F, -24.74F, x + .5F, 40.5F, -24.62F, EDGE);
      // One enamel pin turns with the selected valve stop and kicks as the chain is pulled.
      float angle = Math.max(0, rate) * 1.5707963F + pull * .9F;
      float px = x + 3 * sin(angle), py = 40 + 3 * cos(angle);
      box(f.light, px - .56F, py - .56F, -24.53F, px + .56F, py + .56F, -24.42F, 0x6dd4aa);
    }

    private void strap(float x, float z) {
      box(f.light, x - 8.1F, 31.9F, z - 1.5F, x + 8.1F, 48.1F, z + 1.5F, PATINA);
      box(f.light, x - 8.2F, 31.8F, z - .5F, x + 8.2F, 48.2F, z + .5F, BRASS);
    }

    private void plinth(float x) {
      box(f.light, x - 24, 2, -24.12F, x + 24, 3, -24, BRASS);
      box(f.light, x - 24, 12, -24.12F, x + 24, 14, -24, PATINA);
      for (int side = -1; side <= 1; side += 2) {
        float edge = x + side * 21;
        box(f.light, edge - 1, 1, -24.23F, edge + 1, 16, -24, BRASS);
        box(f.light, edge - 1, 16, -24.23F, edge + 1, 16.14F, -18, BRASS);
        box(f.light, edge - .6F, 12.4F, -24.36F, edge + .6F, 13.6F, -24.23F, EDGE);
      }
    }

    private void tower() {
      box(f.light, -24, 82, -8.14F, 24, 84, -8, PATINA);
      box(f.light, -24, 84, -8.14F, 24, 85, -8, BRASS);
      for (int side = -1; side <= 1; side += 2) {
        float rail = side * 10;
        // The upper right side is an open inlet for the distiller's horizontal channel.
        box(f.light, rail - 1, 32, -8.12F, rail + 1, side < 0 ? 82 : 64, -8, PATINA);
        for (int y = 33; y <= 81; y += 16) {
          box(f.light, rail - 2, y, -8.21F, rail + 2, y + 2, -8, BRASS);
          box(f.light, rail - .5F, y + .5F, -8.31F, rail + .5F, y + 1.5F, -8.21F, EDGE);
        }
      }
    }

    // A sleeve slides down the chain. Three lamps on the fixing show the flow setting even
    // when the process is paused or waiting for the opposite valve.
    private void valve(float x, float pull, int rate, Dye dye) {
      pulley(x, pull, rate);
      float y = 27 - 4 * pull;
      box(f.light, x - 2.5F, y - 1, -17.5F, x + 2.5F, y + 1, -14.5F, 0xad713c);
      glow(x - 1.5F, y - .5F, -17.6F, x + 1.5F, y + .5F, -17.5F,
          pull > 0 ? dye.glint : dye.lip);
      for (int i = 0; i < 3; i++) {
        boolean lit = rate == -1 ? i == 1 || f.phase != 0 : i < rate;
        float dx = x + 2.5F * (i - 1);
        box(lit ? BRIGHT : f.light, dx - .8F, 30.3F, -20.25F, dx + .8F, 31.7F, -20,
            lit ? dye.lip : 0x523c34);
      }
    }

    void array() {
      boolean ring = f.layout == 0;
      int color = ring ? DEW.lip : MAGMA.glint;
      valve(16, f.rightPull, -1, ring ? DEW : MAGMA);
      for (int arm = 0; arm < 4; arm++) {
        int dx = (arm == 0 ? 1 : arm == 2 ? -1 : 0);
        int dz = (arm == 1 ? 1 : arm == 3 ? -1 : 0);
        // Light a small matching cross in each of the four embedded pieces of Runeglass.
        int x = 32 * dx, z = 32 * dz;
        glow(x - 1, 14, z - 3, x + 1, 15, z + 3, color);
        glow(x - 3, 14, z - 1, x + 3, 14.9F, z + 1, color);
        if (f.phase == 0) continue;
        for (int i = 0; i < 5; i++) {
          float t = clamp(f.progress * 1.3F - i * .075F);
          float a = (float) (arm * Math.PI / 2) + (ring ? t * 1.35F : 0);
          float r = ring ? 32 - 30 * t : 2 + 30 * t;
          spark(cos(a) * r, 16 + 4 * sin(t * 3.14159F), sin(a) * r,
              1.65F - .25F * i, color);
        }
      }
    }

    void treatment() {
      int color = switch (f.kind) {
        case BATH -> WATER.glint;
        case UNVEILER -> MAGMA.glint;
        case INFLUENCE -> f.choice == 0 ? 0xff642b : 0xcb8afb;
        default -> 0x3dded4;
      };
      valve(16, f.rightPull, -1, new Dye(color, color, 0xffffde));
      if (f.phase == 0) return;
      float t = f.progress;
      float wave = sin(t * 3.14159F);
      switch (f.kind) {
        case BATH -> {
          pool(0, 13, wave * 1.7F, WATER);
          for (int i = 0; i < 9; i++) {
            float u = (t * 3 + i / 9F) % 1;
            spark(4 * sin(i * 2.4F), 14 + u * 12, 4 * cos(i * 2.4F), .9F * wave, color);
          }
        }
        case UNVEILER -> {
          // A scanning bar closes on the component from below and above.
          for (int s = -1; s <= 1; s += 2) {
            float y = 18 + s * (4 - 4 * t);
            glow(-5 * wave, y, -4, 5 * wave, y + .52F, -3.4F, color);
          }
        }
        case INFLUENCE -> {
          for (int i = 0; i < 14; i++) {
            float angle = (f.choice == 0 ? -1 : 1) * t * 13 + i * .5F;
            spark(5 * sin(angle), 14 + 10 * t, 5 * cos(angle), wave * (1 - i / 18F), color);
          }
        }
        case SCULK -> {
          for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 8; i++) {
              float x = side * (5 - 2 * sin(i * .6F + 7 * t)), y = 13 + wave * i * 1.6F;
              spark(x, y, -3, wave, i == 7 ? color : 0x125760);
            }
          }
        }
        default -> {}
      }
    }

    private void spark(float x, float y, float z, float r, int color) {
      if (r > .02F) glow(x - r, y - r, z - r, x + r, y + r, z + r, color);
    }

    private void glow(float x, float y, float z, float X, float Y, float Z, int rgb) {
      box(BRIGHT, x, y, z, X, Y, Z, rgb);
    }

    private void box(int light, float x, float y, float z, float X, float Y, float Z, int rgb) {
      if (x >= X || y >= Y || z >= Z) return;
      for (var side : SIDES) {
        int corners = switch (side) {
          case UP -> 0x2673;
          case DOWN -> 0x0154;
          case EAST -> 0x1375;
          case WEST -> 0x0462;
          case NORTH -> 0x0231;
          case SOUTH -> 0x4576;
        };
        for (int shift = 12; shift >= 0; shift -= 4) {
          int c = corners >> shift;
          // Mirror the x interval, preserving outward winding and normals.
          out.addVertex(pose, (c & 1) == 0 ? -X : -x, (c & 2) == 0 ? y : Y, (c & 4) == 0 ? z : Z)
              .setColor(0xff000000 | rgb).setUv(.5F, .5F).setOverlay(OverlayTexture.NO_OVERLAY)
              .setLight(light).setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
        }
      }
    }
  }
}
