package com.example.examplemod.client;

import com.example.examplemod.ArchaeologyContent;
import com.example.examplemod.ArtifactProfile;
import com.example.examplemod.ComponentInfluences;
import com.example.examplemod.ComponentWork;
import com.example.examplemod.ModifierInfluence;
import com.example.examplemod.ExampleMod;
import com.example.examplemod.ReconstructionContent;
import com.example.examplemod.SpindleBinding;
import com.example.examplemod.SpindlePose;
import com.example.examplemod.UnveilingDesigns;
import com.example.examplemod.WorkshopArray;
import com.example.examplemod.WorkshopBlockEntity;
import com.example.examplemod.MoonfallMotion;
import com.example.examplemod.WorkshopKind;
import com.example.examplemod.WorkshopProcess;
import com.example.examplemod.WorkshopPattern;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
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
import net.minecraft.core.component.DataComponents;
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
  // Rebuild the sprite masks when Minecraft recreates renderers on resource reload.
  private final SculkOffering offerings = new SculkOffering();
  private final WeakHashMap<WorkshopBlockEntity, Motion> motions = new WeakHashMap<>();

  public WorkshopRenderer(BlockEntityRendererProvider.Context context) {
    resolver = context.itemModelResolver();
  }

  // The controller draws the entire structure. Allow for its furthest corner
  // (6.5 blocks along each horizontal axis) at the edge of the visible terrain.
  @Override
  public int getViewDistance() {
    int terrain = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
    return Math.max(BlockEntityRenderer.super.getViewDistance(), terrain + 10);
  }

  @Override
  public boolean shouldRender(WorkshopBlockEntity be, Vec3 camera) {
    // Match cylindrical terrain fog so flying up does not shorten horizontal range.
    int range = getViewDistance();
    return Vec3.atCenterOf(be.getBlockPos()).closerThan(camera, range, range);
  }

  @Override
  public AABB getRenderBoundingBox(WorkshopBlockEntity be) {
    if (be.kind() == WorkshopKind.BELL)
      return new AABB(be.getBlockPos()).inflate(4, 0, 4).expandTowards(0, 6, 0);
    if (be.kind() == WorkshopKind.SCULK && be.layout() == 1)
      return new AABB(be.getBlockPos()).inflate(6, 0, 6).expandTowards(0, -5, 0).expandTowards(0, 2, 0);
    return new AABB(be.getBlockPos()).inflate(6, 0, 6).expandTowards(0, 5, 0);
  }

  /** Snapshot all mutable process data before the deferred geometry pass. */
  private record Frame(WorkshopKind kind, int phase, int layout, int design, int choice, int heat, int chill,
      MoonfallMotion moon, float valveAge, float previousValveAge, ValveClock.Pause pauses,
      float time, float progress, float leftPull, float rightPull, float level,
      boolean hot, boolean cold, boolean cocoon, int light) {}

  public static final class State extends BlockEntityRenderState {
    private Frame frame;
    private int turn;
    private boolean finished, corrupted, revealAfterLock;
    private boolean targetHandle, donorHandle;
    private BellRenderer.Seat bellSeat;
    private float drillSeat, offeringLift;
    private float bedEdge, cupEdge;
    private ItemStackRenderState target, donor;
    private SculkOffering.Skin skin;
  }

  // Fill the gap between server updates, without predicting a phase change or recipe result.
  private static final class Motion {
    private int ticks, phase = -1, heat, chill;
    private MoonfallMotion.Batch batch;
    private ContactClock contact;
    private int stored, measures, repeatWear = -1;
    private long update, left = -100, right = -100;

    Frame sample(WorkshopBlockEntity be, WorkshopProcess p, long now, float partial, int light) {
      boolean forge = be.kind() == WorkshopKind.FOUNDRY;
      int visible = be.kind() == WorkshopKind.ARRAY ? WorkshopArray.visiblePhase(be.layout(), p.phase) : p.phase;
      if (phase != -1) {
        if (heat != p.heat) left = now;
        if (chill != p.chill || (!forge && phase != visible && visible > 0
            && visible != WorkshopProcess.DISTILL)) right = now;
      }
      boolean restart = phase != visible || heat != p.heat || chill != p.chill;
      int units = 0;
      if (be.kind() == WorkshopKind.STILL) {
        if (batch == null) batch = new MoonfallMotion.Batch();
        units = batch.signedUnits(p);
        // A camera turn can hide an entire handoff, leaving the same countdown.
        restart |= stored != p.fluid || measures != units;
        stored = p.fluid;
        measures = units;
      }
      boolean wrappedRepair = visible == 2 && p.cocoon && p.duration == SpindlePose.DURATION
          && SpindlePose.appliesTo(be.kind(), be.layout(), be.design());
      // A second payment reduces wear even if we missed idle and see the same countdown.
      int wear = wrappedRepair ? p.target.getDamageValue() : -1;
      restart |= wear != repeatWear;
      repeatWear = wear;
      if (restart || ticks != p.ticks) update = now;
      phase = visible;
      ticks = p.ticks;
      heat = p.heat;
      chill = p.chill;
      int rate = forge ? (phase == WorkshopProcess.MELT ? heat : chill) : 1;
      ValveClock valve = forge ? WyrmValves.sample(be, now, partial) : null;
      float elapsed;
      if (be.kind() == WorkshopKind.STILL || valve != null || wrappedRepair) {
        if (contact == null) contact = new ContactClock();
        boolean frozen = be.getLevel() != null && be.getLevel().tickRateManager().isFrozen();
        elapsed = contact.sample(now, partial, frozen, restart, ticks, rate);
      } else {
        contact = null;
        elapsed = Math.clamp(now - update + partial, 0F, 2F);
      }
      float t = phase == 0 ? 0 : clamp(1 - (ticks - rate * elapsed) / Math.max(1, WorkshopArray.motionDuration(be)));
      float volume = p.fluid + units * (phase == WorkshopProcess.DISTILL
          ? smooth((t - .46F) / .53F) : smooth(t / .8F));
      var moon = be.kind() == WorkshopKind.STILL && be.layout() == 1 && be.design() == 2
          ? MoonfallMotion.sample(phase, t, p.fluid, Math.abs(units)) : null;
      // The selector resets when the offering settles. Keep the light on its permanent
      // realm until the item leaves the plinth, without changing the next preview.
      int indicator = p.choice;
      if (be.kind() == WorkshopKind.INFLUENCE && be.layout() == 0 && be.design() == 0
          && phase == WorkshopProcess.IDLE && !p.target.isEmpty()) {
        var realm = ComponentInfluences.current(p.target);
        if (realm == ModifierInfluence.END) indicator = 1;
        else if (realm == ModifierInfluence.NETHER) indicator = 0;
      }
      return new Frame(be.kind(), phase, be.layout(), be.design(), indicator, heat, chill,
          moon, valve == null ? ValveClock.SETTLED : valve.age(),
          valve == null ? ValveClock.SETTLED : valve.previousAge(),
          valve == null ? null : valve.pauses(), now % 65536 + partial,
          t, tug(now - left + partial), tug(now - right + partial), clamp(volume / WorkshopProcess.CAPACITY),
          p.hot.is(Items.LAVA_BUCKET), p.cold.is(Items.WATER_BUCKET), p.cocoon, light);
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
    s.finished = p.finished();
    s.offeringLift = offeringLift(be);
    s.drillSeat = 0;
    if (SpindlePose.appliesTo(be.kind(), be.layout(), be.design()) && ArchaeologyContent.role(p.target) == 1)
      s.drillSeat = ArchaeologyContent.tier(p.target) == 0 ? .44F : -1.05F;
    s.revealAfterLock = UnveilingDesigns.revealAfterLock(be);
    s.corrupted = be.kind() == WorkshopKind.SCULK
        && com.example.examplemod.ComponentWork.corrupted(p.target);
    s.skin = be.kind()==WorkshopKind.SCULK && be.layout()==1 && !p.target.isEmpty()
        ? offerings.skin(p.target) : null;
    var target = p.target;
    if (s.frame.moon != null && s.frame.moon.finishing() && !target.isEmpty()) {
      // Let the last drop catch the edges of the item. Only the display copy glints.
      target = target.copy();
      target.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    }
    s.target = item(be, target, 0);
    s.donor = item(be, p.donor, 1);
    if (be.kind() == WorkshopKind.BELL) s.bellSeat = BellRenderer.Seat.of(target, s.target);
    if (be.kind() == WorkshopKind.GRAFTING) {
      s.targetHandle = ComponentWork.find(target) == ArtifactProfile.Find.TOOL_HANDLE;
      s.donorHandle = ComponentWork.find(p.donor) == ArtifactProfile.Find.TOOL_HANDLE;
    }
    boolean press = be.kind() == WorkshopKind.TRANSFER && be.layout() == 1 && be.design() == 0;
    s.bedEdge = press ? CinderstampSeat.edge(target, s.target) : Float.NaN;
    s.cupEdge = press ? CinderstampSeat.edge(p.donor, s.donor) : Float.NaN;
  }

  static float offeringLift(WorkshopBlockEntity be) {
    if (be.kind() != WorkshopKind.INFLUENCE || be.layout() != 0 || be.design() != 0) return 0;
    var part = be.process().target;
    // Bring the bridge's lower edge from 14.408054 to the seal at 15. The longer tip stays inset.
    return part.is(ReconstructionContent.LEFT.get()) || part.is(ReconstructionContent.BRIDGE.get())
        ? .591946F : 0;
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
    if (f.kind == WorkshopKind.GRAFTING) {
      GraftingRenderer.draw(poses, collector, f.light, s.target, s.donor,
          s.targetHandle, s.donorHandle, f.progress);
      poses.popPose();
      return;
    }
    if (f.kind == WorkshopKind.BELL) {
      BellRenderer.submit(poses, collector, f.progress, f.light, s.target, s.bellSeat);
      poses.popPose();
      return;
    }
    if (f.kind == WorkshopKind.STILL && f.layout == 1) {
      IronPressRenderer.submit(poses, collector, f.phase, f.progress, f.light, f.rightPull,
          f.level, f.moon, f.choice, s.target, s.donor, f.design);
      poses.popPose();
      return;
    }
    if (f.kind == WorkshopKind.FOUNDRY && f.layout == 1) {
      GuardianRenderer.submit(poses, collector, f.phase, f.progress, f.light, f.hot, f.cold,
          s.target, s.donor, s.finished, f.heat, f.chill, f.design, f.valveAge, f.previousValveAge, f.pauses);
      poses.popPose();
      return;
    }
    if (f.kind == WorkshopKind.SCULK && f.layout == 1) {
      var temple = new WorkshopLayers(f.design, 0, f.progress);
      com.example.examplemod.SculkTemple.build(temple, f.time, f.phase > 0, f.progress,
          s.target != null && (f.phase > 0 || !s.corrupted));
      if (s.target != null) {
        float y = SculkOffering.bloom(temple, f.time, f.progress, f.phase > 0, s.corrupted);
        display(poses, collector, s.target, f.phase > 0 ? BRIGHT : f.light, 0, y, SculkOffering.SIZE);
        SculkOffering.coat(s.skin, temple, poses, collector, f.light, y, f.phase > 0, s.corrupted);
      }
      temple.submit(poses, collector, f.light);
      poses.popPose();
      return;
    }
    if (f.kind == WorkshopKind.TRANSFER && f.layout == 1 && f.design == 0 && f.phase == WorkshopProcess.TREAT) {
      var press = com.example.examplemod.CinderstampMotion.sample(f.progress, f.choice);
      float bed = CinderstampSeat.height(s.bedEdge, press.targetY(), 16, press.targetTilt(), press.targetSize());
      float cup = CinderstampSeat.height(s.cupEdge, press.donorY(), 29, press.donorTilt(), press.donorSize());
      display(poses, collector, s.target, BRIGHT, 0, bed, press.targetZ(),
          press.targetTilt(), press.targetSize(), OverlayTexture.pack(press.sheen(), false));
      display(poses, collector, s.donor, BRIGHT, -48, cup, press.donorZ(),
          press.donorTilt(), press.donorSize(), OverlayTexture.NO_OVERLAY);
    } else if (f.kind == WorkshopKind.FOUNDRY) {
      float remaining = f.phase == WorkshopProcess.QUENCH ? 0 : 1 - smooth(f.progress);
      float x = s.donor == null || s.target == null ? 0 : 2.8F;
      float size = (x == 0 ? 10 : 6) * remaining;
      display(poses, collector, s.target, f.light, -x, 15 + 2 * remaining, size);
      display(poses, collector, s.donor, f.light, x, 15 + 2 * remaining, size);
    } else if (SpindlePose.appliesTo(f.kind, f.layout, f.design)) {
      var spindle = SpindlePose.sample(f.progress,f.cocoon);
      poses.pushPose();
      poses.translate(0, spindle.toolY(), spindle.toolZ());
      poses.rotateDegrees(Axis.XP, spindle.spin());
      if (spindle.cover() > 0) {
        var silk = new WorkshopLayers(f.design,0);
        SpindleBinding.draw(silk, spindle);
        silk.submit(poses, collector, f.light);
      }
      if (s.target != null && spindle.cover() < 1) {
        // Fit the crossbar along the diagonal of the wrapping. The field
        // drill and its upgrades carry their cranks on opposite sides.
        float seat = smooth(spindle.cover()*5);
        poses.rotateDegrees(Axis.XP, 37*seat);
        poses.translate(0, s.drillSeat*seat, 0);
        poses.rotateDegrees(Axis.ZP, spindle.roll());
        poses.rotateDegrees(Axis.XP, spindle.tilt());
        poses.scale(10, 10, 10);
        s.target.submit(poses, collector, f.light, OverlayTexture.NO_OVERLAY, 0);
      }
      poses.popPose();
    } else {
      float contact = f.kind == WorkshopKind.ARRAY && f.layout == 3 ? sin(f.progress * 3.14159F) : 0;
      poses.pushPose();
      poses.translate(0, 2 * contact, 5 * contact);
      boolean fitted = f.kind == WorkshopKind.TRANSFER && f.layout == 1;
      display(poses, collector, s.target, f.phase > 0 && f.phase != WorkshopProcess.DISTILL ? BRIGHT : f.light,
          0, fitted ? CinderstampSeat.height(s.bedEdge, 20, 16, 30, 10) : 17 + s.offeringLift, 10);
      poses.popPose();
      float mass = f.phase == WorkshopProcess.DISTILL || f.phase == WorkshopProcess.TREAT
          ? 1 - smooth(f.progress / (fitted ? .35F : .55F)) : 1;
      display(poses, collector, s.donor, f.light, f.kind == WorkshopKind.STILL ? 64 : -48,
          fitted ? CinderstampSeat.height(s.cupEdge, 32, 29, 30, 9 * mass) : 29 + 3 * mass, 9 * mass);
    }
    var layers = new WorkshopLayers(f.design, f.choice, f.progress);
    layers.wrapped = f.cocoon;
    layers.model(f.kind, f.layout, f.hot, f.cold, f.time, f.phase > 0, s.revealAfterLock);
    layers.submit(poses, collector, f.light);
    if ((f.kind == WorkshopKind.TRANSFER || f.kind == WorkshopKind.UNVEILER) && f.layout == 1
        || f.kind == WorkshopKind.INFLUENCE && f.layout == 0 && f.design == 0
        || WorkshopPattern.fittedValve(f.kind, f.layout, f.design)) {
      poses.popPose();
      return;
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

  static void display(PoseStack poses, SubmitNodeCollector collector,
      ItemStackRenderState item, int light, float x, float y, float size) {
    display(poses, collector, item, light, x, y, 0, 30, size, OverlayTexture.NO_OVERLAY);
  }

  private static void display(PoseStack poses, SubmitNodeCollector collector, ItemStackRenderState item,
      int light, float x, float y, float z, float tilt, float size, int overlay) {
    if (item == null || size < .2F) return;
    poses.pushPose();
    // From the front of a north-facing workshop, the player's right points west.
    poses.translate(-x, y, z);
    poses.rotateDegrees(Axis.XP, tilt);
    poses.scale(size, size, size);
    item.submit(poses, collector, light, overlay, 0);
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
      if (f.kind == WorkshopKind.INFLUENCE && f.design == 0) return;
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

    // A sleeve slides down the chain. Three lamps on the fixing show the flow setting even
    // when the process is paused or waiting for the opposite valve.
    private void valve(float x, float pull, int rate, Dye dye) {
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
      boolean ring = f.layout % 2 == 0;
      int color = ring ? DEW.lip : MAGMA.glint;
      valve(16, f.rightPull, -1, ring ? DEW : MAGMA);
      if (f.phase == 0 || f.layout != 0) return;
      for (int arm = 0; arm < 4; arm++) {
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
      if (f.kind != WorkshopKind.INFLUENCE || f.design != 0)
        valve(16, f.rightPull, -1, new Dye(color, color, 0xffffde));
      if (f.phase == 0) return;
      float t = f.progress;
      float wave = sin(t * 3.14159F);
      switch (f.kind) {
        case BATH -> {
          for (int i = 0; i < 9; i++) {
            float u = (t * 3 + i / 9F) % 1;
            spark(4 * sin(i * 2.4F), 14 + u * 12, 4 * cos(i * 2.4F), .9F * wave, color);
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
