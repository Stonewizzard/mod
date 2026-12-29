package com.example.examplemod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Regression for the flickering caps and straps. Adjacent blocks can touch, but two
 * outward faces cannot occupy the same pixels at the same depth. Inspect the actual
 * cuboids before batching by material, including the hanging parts in their rest pose. */
final class WorkshopSurfaceTests implements WorkshopGeometry {
  private record Box(float x, float y, float z, float X, float Y, float Z) {
    boolean contains(float px, float py, float pz) {
      return x <= px && px <= X && y <= py && py <= Y && z <= pz && pz <= Z;
    }

    boolean fights(Box b) {
      return x < b.X && b.x < X && y < b.Y && b.y < Y && z < b.Z && b.z < Z
          && (x == b.x || y == b.y || z == b.z || X == b.X || Y == b.Y || Z == b.Z);
    }

    boolean touchesFace(Box b) {
      float dx = Math.min(X,b.X) - Math.max(x,b.x);
      float dy = Math.min(Y,b.Y) - Math.max(y,b.y);
      float dz = Math.min(Z,b.Z) - Math.max(z,b.z);
      return dx == 0 && dy > 0 && dz > 0 || dy == 0 && dx > 0 && dz > 0 || dz == 0 && dx > 0 && dy > 0;
    }
  }

  private final int design;
  private final List<Box> boxes = new ArrayList<>();
  private final List<Box> packedIce = new ArrayList<>(), current = new ArrayList<>();
  private float surface;
  private List<Box> realmPath;
  private final String name;
  private String material;
  private boolean trough;
  private int frozenSteps;
  private int choice, offset;
  private float progress;
  @Override public float progress() { return progress; }

  // Measure the emitted silk separately from the solid, pickable cuboids.
  private int threads;
  private float left, right, bottom, top, silkArea, texels;
  private SilkVertex center, upper, lower;
  private boolean wrapped, binding;
  @Override public boolean cocoon() { return wrapped; }
  private SpindlePose pose;
  private final SpindleWeave.Point[] held = new SpindleWeave.Point[2];
  private final SpindleWeave.Point[] anchorsOnTool = new SpindleWeave.Point[2];
  private final int[] tipsAtKnot = new int[2];

  private boolean nearKnot(int hand, float x, float y, float z, float margin) {
    var knot = held[hand];
    if (knot == null) return false;
    float dx = x-knot.x(), dy = y-knot.y(), dz = z-knot.z();
    return dx*dx + dy*dy + dz*dz <= margin*margin;
  }

  private boolean atTool(float x, float y, float z) {
    if (Math.abs(y-pose.toolY()) > .01F) return false;
    return pose.tick() <= SpindleWeave.LAST
        ? Math.abs(x) <= .01F && Math.abs(z-pose.toolZ()) <= 1
        : Math.abs(x) <= 7 && Math.abs(z-pose.toolZ()) <= 5;
  }

  @Override public void link(int rgb, Link part) {
    float rx = Math.abs(part.wx()) + Math.abs(part.vx());
    float ry = Math.abs(part.wy()) + Math.abs(part.vy());
    // Even the outermost bounds of each moving link should clear the bed.
    if (part.x() + Math.min(0, part.dx()) - rx < 8 && part.x() + Math.max(0, part.dx()) + rx > -8) {
      float low = part.y() + Math.min(0, part.dy()) - ry;
      float front = part.z() + Math.min(0, part.dz()) - Math.abs(part.vz());
      if (low < 32 && front < -8.001F)
        throw new IllegalStateException("Spindle arm blocked the entrance at progress " + progress);
      if (low < 15 && front < 8 && part.z() + Math.max(0, part.dz()) + Math.abs(part.vz()) > -8)
        throw new IllegalStateException("Spindle arm hit the bed at progress " + progress);
    }
    // Each pincer is drawn from two narrow fingertips back to its wrist.
    // The wrist identifies which hand reached across the workpiece.
    int hand = part.x() + part.dx() < 0 ? 0 : 1;
    if (part.wx()*part.wx() + part.wy()*part.wy() > .75F*.75F
        || !nearKnot(hand,part.x(), part.y(), part.z(), .9F)) return;
    var knot = held[hand];
    if (part.contains(knot.x(), knot.y(), knot.z(), .6F))
      tipsAtKnot[hand]++;
  }

  @Override public void thread(int rgb, float x, float y, float z, float X, float Y, float Z, float width) {
    float dx = X - x, dy = Y - y, dz = Z - z;
    float length = (float)Math.sqrt(dx*dx + dy*dy + dz*dz);
    // WorkshopMesh drops beams shorter than .001 model pixels.
    if (length < .001F || width <= 0 || !Float.isFinite(length * width))
      throw new IllegalStateException("Invalid Spindle thread at progress " + progress);
    // Require the live strand from tool to claw, independent of the knot marker.
    for (int i = 0; i < 2; i++) {
      if (nearKnot(i,x,y,z,.01F) && atTool(X,Y,Z)) anchorsOnTool[i] = new SpindleWeave.Point(X,Y,Z);
      if (nearKnot(i,X,Y,Z,.01F) && atTool(x,y,z)) anchorsOnTool[i] = new SpindleWeave.Point(x,y,z);
    }
    threads++;
    silkArea += length * width;
  }

  @Override public void sheet(SilkVertex a, SilkVertex b, SilkVertex c, SilkVertex d) {
    if (!"cobweb".equals(material) || a.u() >= b.u() || a.v() >= d.v()
        || a.u() != d.u() || b.u() != c.u() || a.v() != b.v() || c.v() != d.v())
      throw new IllegalStateException("Invalid Spindle web patch at " + pose.tick());
    for (var p : List.of(a,b,c,d)) {
      if (!Float.isFinite(p.x()+p.y()+p.z()+p.u()+p.v()) || p.u()<0 || p.u()>16 || p.v()<0 || p.v()>16)
        throw new IllegalStateException("Spindle cobweb exceeded its texture at " + pose.tick());
      // A fully extended mandible housing reaches 5.65 pixels below the
      // head. Before winding, the upper web passes behind both housings.
      if (p.y() < 15 || p.y() > pose.headY() || pose.tick() <= 86
          && p.y() >= pose.headY()-5.65F && p.z() <= pose.toolZ()+2)
        throw new IllegalStateException("Spindle web lost clearance at " + pose.tick() + " on " + p);
      left = Math.min(left,p.x());
      right = Math.max(right,p.x());
      bottom = Math.min(bottom,p.y());
      top = Math.max(top,p.y());
      if (p.u() == 8) {
        if (p.v() == 0) upper = p;
        if (p.v() == 8) center = p;
        if (p.v() == 16) lower = p;
      }
    }
    texels += (b.u()-a.u())*(d.v()-a.v());
    // Measure the area swept out by the diagonals, including folded patches.
    float x = c.x()-a.x(), y = c.y()-a.y(), z = c.z()-a.z();
    float u = d.x()-b.x(), v = d.y()-b.y(), w = d.z()-b.z();
    float nx = y*w-z*v, ny = z*u-x*w, nz = x*v-y*u;
    silkArea += .5F*(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
  }

  private WorkshopSurfaceTests(WorkshopPattern plan, int design) {
    this.design = design;
    name = plan.kind + "/" + plan.layout + " " + (char)('A' + design);
  }

  static void check(WorkshopPattern plan) {
    for (int style = plan.fixedDesign(); style <= (plan.singleDesign() ? plan.fixedDesign() : 2); style++) {
      var test = new WorkshopSurfaceTests(plan, style);
      if (plan.guardian()) {
        for (var layer : GuardianFoundryModel.layers(style)) {
          test.offset = switch (layer.part()) {
            case HOIST, BUCKET -> 7;
            default -> 0;
          };
          layer.draw().accept(test);
        }
        test.offset = 0;
        GuardianFoundryModel.suspension(test, GuardianFoundryModel.pose(WorkshopProcess.IDLE, 0));
      } else if (plan.press()) {
        for (var layer : IronPressModel.layers(style)) layer.draw(test);
      } else {
        test.model(plan.kind, plan.layout, false, false, 0, false);
        if (plan.spindle()) {
          test.spindle(plan);
          test.wrapped = true;
          test.spindle(plan);
          continue;
        }
        if (plan.kind == WorkshopKind.BATH && plan.layout == 1 && style == 0) {
          if (!test.trough || test.frozenSteps != 3)
            throw new IllegalStateException("Bluefall needs a forward current and three fixed ice steps");
          test.checkWash(plan);
        }
        test.boxes.clear();
        test.choice = 1;
        test.progress = 16F / 24;
        test.model(plan.kind, plan.layout, false, false, 16, true);
        if (plan.kind == WorkshopKind.TRANSFER && plan.layout == 1) {
          if (style == 0) test.checkPour();
          test.boxes.clear();
          test.choice = 16;
          test.model(plan.kind, plan.layout, false, false, 16, true);
        }
        if (plan.kind == WorkshopKind.UNVEILER && plan.layout == 1 && style == 1)
          test.archive();
        if (plan.kind == WorkshopKind.INFLUENCE && plan.layout == 0 && style == 0)
          test.kingdoms();
        if (plan.kind == WorkshopKind.ARRAY && plan.layout == 2 && style == 0)
          WillowMotionTests.check();
      }
    }
  }

  // Isolate the moving charge from the static melt and rails. Reuse
  // the surface check for each fraction of the trip between the seats.
  private void checkPour() {
    for (int job : new int[]{0, 8}) {
      for (float tick = 5; tick <= 24.25F; tick += .125F) {
        boxes.clear();
        CinderstampMotion.sample(tick/50, job).draw(this, job, 0);
        if (tick < 11 && boxes.stream().anyMatch(b ->
            b.x < -44 && b.X > -52 && b.z < -1.75F && b.Y > 31))
          throw new IllegalStateException("Cinderstamp flecks crossed the front of the donor at " + tick);
        if (tick == 8 && (boxes.stream().noneMatch(b -> b.X < -48)
            || boxes.stream().noneMatch(b -> b.x > -48)))
          throw new IllegalStateException("Cinderstamp lost one side of the spray");
        // The crest must clear the near rail and still touch the liquid below.
        if (tick == 12 && boxes.stream().noneMatch(b -> b.contains(-33.6F,33,0) && b.y <= 31)
            || tick == 18 && boxes.stream().noneMatch(b -> b.contains(-18,18.5F,0) && b.y <= 16)
            || tick == 21 && boxes.stream().noneMatch(b -> b.contains(0,17,0)))
          throw new IllegalStateException("Cinderstamp lost the pour at " + tick);
      }
    }
  }

  private Box at(float x, float y, float z) {
    return boxes.stream().filter(b -> b.contains(x, y, z)).findFirst()
        .orElseThrow(() -> new IllegalStateException("Missing Spindle part at " + x + "," + y + "," + z));
  }

  // The bed opening is air. Check both moving tips against the tool in model space,
  // including the interpolated frames between server ticks.
  private void spindle(WorkshopPattern plan) {
    // Fractional ticks can round the length up before the receiver has
    // changed hands. The receiving tip must still reach the right tuft.
    for (int cast = 1; cast <= SpindleWeave.PULLS; cast++) {
      float t = SpindleWeave.FIRST + cast*SpindleWeave.SWEEP - 1.001F;
      var p = SpindlePose.sample(t/SpindlePose.DURATION,wrapped);
      var weave = SpindleWeave.at(p);
      for (int side : new int[]{-1,1}) {
        var tip = weave.arm(p,side).tip();
        if (Math.abs(tip.y()-weave.knot().y()) > .01F || Math.abs(tip.x()-weave.knot().x()) > .01F)
          throw new IllegalStateException("Spindle missed the end of pull " + cast);
      }
    }
    // Rear feet and lintel grips stay planted. The fronts lift to catch the silk.
    var bundle = new WorkshopSurfaceTests(plan, design);
    bundle.binding = true;
    var anchors = new ArrayList<Box>();
    var knees = new ArrayList<Box>();
    var feet = new ArrayList<Box>();
    for (int side : new int[]{-1, 1}) {
      feet.add(at(side * 14, 7, 2));
      anchors.add(at(side * 19, 7, 16));
      anchors.add(at(side * 19, 61, 15.5F));
      knees.add(at(side * 19, 31, 16));
    }
    var frontKnees = List.of(at(-14, 29, 2), at(14, 29, 2));
    float[] caughtAt = {Float.NaN, Float.NaN};
    int pulls = 0, lastSide = 0;
    boolean sharedGrip = false;
    var flexed = new HashSet<Box>();
    boolean lifted = false, folded = false, boundOnRelease = false;
    if (threads != 0) throw new IllegalStateException("Spindle must be clear of temporary silk at rest");
    float step = .5F, wovenTicks = 0, longestRun = 0, fullTicks = 0;
    float peakArea = 0, largestChange = 0;
    for (float tick = 0; tick <= SpindlePose.DURATION; tick += step) {
      boxes.clear();
      float previous = silkArea;
      silkArea = texels = 0;
      left = right = 0;
      bottom = Float.POSITIVE_INFINITY;
      top = Float.NEGATIVE_INFINITY;
      center = upper = lower = null;
      threads = 0;
      progress = tick / SpindlePose.DURATION;
      pose = SpindlePose.sample(progress,wrapped);
      var weave = SpindleWeave.at(pose);
      boolean tying = pose.tick() > SpindleWeave.LAST && pose.tick() <= 143;
      for (int i = 0; i < 2; i++) {
        int side = i == 0 ? -1 : 1;
        held[i] = tying ? SpindleWeave.feed(pose,side) : weave.holding(side) ? weave.knot() : null;
        anchorsOnTool[i] = null;
        tipsAtKnot[i] = 0;
      }
      model(plan.kind, plan.layout, false, false, tick, true);
      if (!wrapped && tick <= 22) {
        // The original angled pickup starts at Y=17. The hooks close before the first lift.
        if (pose.tilt() != 30 || Math.abs(pose.toolY() - 17 - pose.lift()) > .001F)
          throw new IllegalStateException("Spindle lost its angled pickup at tick " + tick);
        if (tick <= 11 && (pose.roll() != 0 || pose.toolY() != 17)
            || tick >= 10 && pose.grip() != 1 || tick > 11 && pose.toolY() <= 17)
          throw new IllegalStateException("Spindle must grip before lifting the tool at tick " + tick);
        if (boxes.stream().anyMatch(b -> b.x < 8 && b.X > -8 && b.z < 8 && b.Z > -8 && b.y < 15 && b.Y > 15))
          throw new IllegalStateException("Spindle hooks crossed the bed at tick " + tick);
      }
      boolean resting = tick == 0 || tick >= SpindlePose.DURATION - 1;
      if (resting && (pose.reach() != 0 || pose.grip() != 0 || pose.lift() != 0
          || threads != 0 || texels != 0 || !boxes.containsAll(knees) || !boxes.containsAll(frontKnees)
          || !boxes.containsAll(feet)))
        throw new IllegalStateException("Spindle must start and end at rest");
      if (weave.knot() == null) sharedGrip = false;
      else if (weave.holding(-1) && weave.holding(1)) sharedGrip = true;
      for (int i = 0; i < 2; i++) {
        int side = i == 0 ? -1 : 1;
        if (held[i] != null && (anchorsOnTool[i] == null || tipsAtKnot[i] != 2 || boxes.contains(feet.get(i))))
          throw new IllegalStateException("Spindle arm " + side + " missed the silk at tick " + tick);
        if (!weave.holding(side)) {
          caughtAt[i] = Float.NaN;
          continue;
        }
        // Count an outward draw only while that hand keeps its grip.
        float outward = side * weave.knot().x();
        if (Float.isNaN(caughtAt[i])) caughtAt[i] = outward;
        if (side != lastSide && outward >= 3 && outward - caughtAt[i] >= 3) {
          if (lastSide != 0 && !sharedGrip)
            throw new IllegalStateException("Spindle changed hands without a handoff at tick " + tick);
          sharedGrip = false;
          lastSide = side;
          pulls++;
        }
      }
      // Check the extent and orientation of the actual folding web. Counting
      // individual leads would miss a detached or invisible cobweb.
      peakArea = Math.max(peakArea, silkArea);
      largestChange = Math.max(largestChange, Math.abs(silkArea - previous));
      if (pose.lift() > 0 && pose.grip() == 1 && texels >= 128 && center != null) {
        wovenTicks += step;
        longestRun = Math.max(longestRun, wovenTicks);
        if (texels == 256 && left < -9 && right > 9 && top-bottom >= 16
            && center.z() > pose.toolZ()+4 && bottom < pose.toolY() && top > pose.toolY()) fullTicks += step;
        if (upper != null && lower != null && tick >= 86 && tick < 105 && pose.cover() > 0) {
          double angle = Math.toRadians(pose.spin());
          // In the tool's frame the two hems meet in front while the back stays taut.
          double s = Math.sin(angle), c = Math.cos(angle);
          if ((upper.z()-pose.toolZ())*c-(upper.y()-pose.toolY())*s < -4
              && (lower.z()-pose.toolZ())*c-(lower.y()-pose.toolY())*s < -4
              && (center.z()-pose.toolZ())*c-(center.y()-pose.toolY())*s > 4)
            folded = true;
        }
      } else wovenTicks = 0;
      if (!boxes.containsAll(anchors))
        throw new IllegalStateException("Spindle slipped off a support at tick " + tick);
      if (boxes.stream().anyMatch(b -> b.z < -8 && b.x < 8 && b.X > -8 && b.y < 32))
        throw new IllegalStateException("Spindle blocked the entrance at tick " + tick);
      for (var knee : knees) {
        // The band stays on the same side and depth, dipping as the shank pivots.
        var band = boxes.stream().filter(b -> b.x * knee.x > 0 && b.z == knee.z && b.Z == knee.Z
            && b.y >= knee.y - 1 && b.Y <= knee.Y).findFirst()
            .orElseThrow(() -> new IllegalStateException("Missing Spindle knee " + knee));
        if (Math.abs((band.x + band.X) / 2 - (knee.x + knee.X) / 2) >= 1) flexed.add(knee);
      }
      if (pose.lift() > 0 && pose.grip() < 1)
        throw new IllegalStateException("Spindle released a raised tool at tick " + tick);
      // The binding is rendered in the turning tool's local frame. Require
      // actual solid silk around the shaft and both tips on the growing ends.
      bundle.boxes.clear();
      bundle.threads = 0;
      SpindleBinding.draw(bundle, pose);
      if (pose.cover() > .02F) {
        bundle.at(0,0,0);
        for (int side : new int[]{-1,1})
          bundle.at(side*pose.grasp(),0,0);
      }
      if (tying && pose.cover() > .02F) {
        double angle = Math.toRadians(pose.spin());
        for (var anchor : anchorsOnTool) {
          // The inside edge touches a solid face and the outside edge is
          // clear. Test in the local frame, including the stepped shoulders.
          float z = anchor.z()-pose.toolZ();
          float s = (float)Math.sin(angle), c = (float)Math.cos(angle);
          bundle.at(anchor.x(),(z+.01F)*s,(z+.01F)*c);
          // The fingers tuck the ends under the catch as it closes.
          if (tick >= 85 && tick < 135 && bundle.boxes.stream().anyMatch(b -> b.contains(anchor.x(),(z-.25F)*s,(z-.25F)*c)))
            throw new IllegalStateException("Spindle buried thread at " + tick);
        }
      }
      if (lifted && pose.lift() == 0 && pose.grip() == 0) {
        // Both ends tuck into the same continuous face when the hands open.
        bundle.at(0,0,-3.65F);
        if (!"workshop/spindle_wrap".equals(bundle.material) || bundle.boxes.stream().anyMatch(b -> b.z < -3.65F))
          throw new IllegalStateException("Spindle knot must sit flush with the wrap");
        if (pose.cover() != 1 || pose.toolY()+bundle.at(0,0,0).y != 15)
          throw new IllegalStateException("Spindle must leave a sealed cocoon on the bed at tick " + tick);
        boundOnRelease = true;
      }
      lifted |= pose.lift() >= 5;
      if (pose.grip() < 1) continue;
      // Check the same contact point on each hook and on the spinning
      // silk. Undo the rotation to test against the bundle's local boxes.
      float target = .17F + pose.grasp();
      for (float x : new float[]{-target, target}) {
        float back = x < 0 ? pose.hookBack() : 0;
        if (boxes.stream().noneMatch(b -> (b.x > 0 || b.X < 0) && b.contains(x, pose.toolY(), pose.toolZ()+back)))
          throw new IllegalStateException("Spindle lost contact at x=" + x + " tick " + tick);
        if (pose.cover() >= .12F) {
          double angle = Math.toRadians(pose.spin());
          bundle.at(x, back*(float)Math.sin(angle), back*(float)Math.cos(angle));
        }
      }
    }
    if (pulls != 6) throw new IllegalStateException("Spindle arms must take turns pulling the silk");
    if (flexed.size() != knees.size()) throw new IllegalStateException("Both rear Spindle knees must flex");
    if (!lifted) throw new IllegalStateException("Spindle must lift the tool clear of the bed");
    if (!boundOnRelease) throw new IllegalStateException("Keep the binding until the hooks open");
    if (!folded || longestRun < SpindlePose.DURATION / 6F || fullTicks < 5)
      throw new IllegalStateException("Spindle must sustain a web around the raised tool");
    if (largestChange > peakArea / 2) throw new IllegalStateException("Spindle web appeared or vanished abruptly");
  }

  private boolean wet(float x, float y, float z) {
    return current.stream().anyMatch(b -> b.x <= x && x <= b.X && b.y <= y && y <= b.Y && b.z <= z && z <= b.Z);
  }

  private void checkWash(WorkshopPattern plan) {
    float previous = surface;
    for (int tick = 0; tick <= 50; tick++) {
      var frame = new WorkshopSurfaceTests(plan, 0);
      frame.progress = tick / 50F;
      frame.model(plan.kind, plan.layout, false, false, tick, true);
      if (!packedIce.equals(frame.packedIce) || !frame.trough)
        throw new IllegalStateException("Bluefall shifted the ice or stopped the channel at tick " + tick);
      if ((tick == 0 || tick >= 49) && !boxes.equals(frame.boxes))
        throw new IllegalStateException("Bluefall needs to match idle at tick " + tick);
      // Probe just below the real source surface (y=28.91). The leading
      // wave must reach the spill at launch and stay rooted as it recedes.
      if (tick == 2 && !frame.wet(0,30.5F,25)
          || tick > 1 && tick <= 22 && !frame.wet(0,28.9F,25)
          || tick > 0 && tick <= 21 && !frame.wet(0,28.9F,27)
          || tick == 22 && frame.wet(0,30,25))
        throw new IllegalStateException("Bluefall crest disconnected from its pool at tick " + tick);
      // The part leans back 30 degrees. Wash its center without burying
      // the upper handle three units above it on the same tilted plane.
      boolean contact = frame.wet(0,17.5F,.29F);
      if (contact != (tick >= 20 && tick <= 40) || frame.wet(0,20,1.73F))
        throw new IllegalStateException("Bluefall shifted contact or covered the upper handle at tick " + tick);
      boolean open = frame.wet(0,24,9);
      if (tick == 8 && (!frame.wet(0,28,23.5F) || open)
          || tick == 15 && (!open || !frame.wet(0,24,7.5F))
          || tick == 28 && (!frame.wet(0,17.5F,1.5F) || !frame.wet(-3.5F,15,0) || !frame.wet(3.5F,15,0))
          || tick == 36 && open)
        throw new IllegalStateException("Bluefall lost the wash from pool to component at tick " + tick);
      if (frame.surface < surface || frame.surface > 14 || frame.surface > previous && !contact
          || tick == 32 && frame.surface <= surface || tick == 46 && frame.surface >= previous)
        throw new IllegalStateException("Bluefall bowl filled or drained out of sequence at tick " + tick);
      previous = frame.surface;
    }
  }

  private void archive() {
    // Both ends of the selector must reach the centre of the raised glass.
    for (choice = 0; choice < 16; choice++) {
      archiveAt(16, false);
      var lens = boxes.stream().filter(b -> b.y > 16 && b.y < 32 && b.X-b.x == 5 && b.Z-b.z == 5 && b.X < -8)
          .findFirst().orElseThrow();
      var mark = boxes.stream().filter(b -> b.y == 16 && b.Y == 17 && b.X-b.x == 2 && b.X <= -8)
          .findFirst().orElseThrow();
      if (lens.x+lens.X != mark.x+mark.X || lens.z+lens.Z != mark.z+mark.Z)
        throw new IllegalStateException("Reading glass missed offer " + choice);
    }
    for (int code : new int[]{1,8}) {
      choice = code;
      for (int tick = 0; tick <= 50; tick++) {
        archiveAt(tick, false);
        int contact = choice < 8 ? 22 : 29;
        if (tick <= contact) {
          // The brass collar shares the footprint. Measure the bottom of the die.
          double base = boxes.stream().filter(b -> b.x == 13 && b.X == 19 && b.z == -4 && b.Z == 4)
              .mapToDouble(Box::y).min().orElseThrow();
          boolean touching = boxes.stream().anyMatch(b -> b.y == 18 && b.x < 16 && b.X > 16
              && b.z < 0 && b.Z > 0 && Math.abs(b.Y - base) < .0001);
          if (touching != (tick == contact) || touching && Math.abs(base - 19.072) > .0001)
            throw new IllegalStateException("Archive tap must coincide with first wax contact at tick " + contact);
        }
        if (choice < 8 ? tick >= 23 && tick <= 28 : tick >= 30 && tick <= 39) {
          var die = boxes.stream().filter(b -> b.x == 13 && b.X == 19 && b.z == -4)
              .findFirst().orElseThrow();
          if (boxes.stream().noneMatch(b -> b.y == 18 && b.Y == die.y && b.z < -4 && b.Z > 4))
            throw new IllegalStateException("Archive die missed the seal at tick " + tick);
        }
      }
      // After reveal, lock is next. After lock, the sheet must stay rolled up.
      float end = roller();
      choice = code < 8 ? 8 : 0;
      archiveAt(0, false);
      if (roller() != end) throw new IllegalStateException("Map jumped at the end of " + code);
    }
    choice = 1;
    archiveAt(37, true);
    float exposed = roller();
    archiveAt(49, true);
    if (exposed != 28 || roller() != 42)
      throw new IllegalStateException("Reveal after lock must show the route, then rewind");
  }

  private void archiveAt(int tick, boolean afterLock) {
    boxes.clear();
    progress = tick / 50F;
    model(WorkshopKind.UNVEILER, 1, false, false, tick, tick != 0, afterLock);
  }

  private float roller() {
    return boxes.stream().filter(b -> b.x == -2 && b.X == 2 && b.z == 9 && b.Z == 13)
        .findFirst().orElseThrow().Y;
  }

  private void checkLava(int tick, String pose, boolean source, boolean target) {
    // A sliver of contact can pass touchesFace while most of the fall overhangs the landing.
    if (tick == 13) {
      var fall = realmPath.stream().filter(b -> b.contains(-23.5F,20,0)).findFirst().orElseThrow();
      if (realmPath.stream().noneMatch(b -> b.Y == fall.y && b.x <= fall.x && b.X >= fall.X
          && b.z <= fall.z && b.Z >= fall.Z))
        throw new IllegalStateException("Lava missed its landing on " + pose);
    }
    if (tick == 15 || tick == 18) {
      boolean center = realmPath.stream().anyMatch(b -> b.contains(-20.5F,16.5F,0));
      boolean edge = realmPath.stream().anyMatch(b -> b.contains(-20.5F,16.5F,1.5F));
      if (!center || edge != (tick == 18))
        throw new IllegalStateException("Lava failed to spread on " + pose);
    }
    if (tick == 22 || tick == 27 || tick == 32) {
      boolean crest = realmPath.stream().anyMatch(b -> b.contains(-14.5F,17.75F,0));
      if (crest != (tick != 27)) throw new IllegalStateException("Lost lava swell on " + pose);
    }
    boolean lifted = realmPath.stream().anyMatch(b -> b.contains(-.125F,17.25F,-.197F));
    if (source != (tick <= 36) || target != (tick >= 28) || lifted != (tick >= 28))
      throw new IllegalStateException("Nether transfer shifted contact on " + pose);
  }

  // Both paths are drawn in order from their well towards the one displayed
  // component. They can detach from the well only after reaching the item.
  private void kingdoms() {
    realmPath = new ArrayList<>();
    for (choice = 0; choice <= 1; choice++) {
      int contact = 0;
      for (int tick = 0; tick <= 50; tick++) {
        boxes.clear();
        realmPath.clear();
        progress = tick / 50F;
        model(WorkshopKind.INFLUENCE, 0, false, false, tick, true);
        if (realmPath.isEmpty() && (tick < (choice == 0 ? 5 : 2) || tick > 47)) continue;
        String pose = name + " choice " + choice + " tick " + tick;
        if (realmPath.isEmpty() || tick == 0 || tick == 50)
          throw new IllegalStateException("Incorrect path duration on " + pose);
        for (int i = 1; i < realmPath.size(); i++)
          if (!realmPath.get(i-1).touchesFace(realmPath.get(i)))
            throw new IllegalStateException("Broken influence path on " + pose);
        var first = realmPath.getFirst();
        boolean source = choice == 0 ? first.contains(-27,22.5F,0) : first.contains(32,23,-2);
        boolean target = realmPath.stream().anyMatch(b -> b.contains(0,17,0));
        if (choice == 1) {
          // Sample under the bridge as each pulse passes and in the gap between them.
          if (tick == 18 || tick == 23 || tick == 28) {
            boolean thread = realmPath.stream().anyMatch(b -> b.contains(16.5F,26,-5.5F));
            boolean pulse = realmPath.stream().anyMatch(b -> b.contains(16.5F,27,-5.5F));
            if (!thread || pulse != (tick != 23))
              throw new IllegalStateException("Lost End pulse spacing on " + pose);
          }
          // Probe through both the original center and the lifted offering's tilted plane.
          boolean lifted = realmPath.stream().anyMatch(b -> b.contains(-.125F,17.25F,-.197F));
          if (source != (tick <= 36) || target != (tick >= 30) || lifted != (tick >= 30))
            throw new IllegalStateException("End transfer shifted contact on " + pose);
        }
        if (!source && (!target || contact == 0))
          throw new IllegalStateException("Detached influence on " + pose);
        if (source && target) contact++;
        if (choice == 0) checkLava(tick, pose, source, target);
      }
      if (contact < 5) throw new IllegalStateException("Brief or missing contact on " + name + " choice " + choice);
    }
  }

  @Override public int design() { return design; }
  @Override public int choice() { return choice; }
  @Override public void material(String texture) { material = texture; }
  @Override public void luminousEffect(int rgb, float x, float y, float z, float X, float Y, float Z) {
    if (realmPath != null) realmPath.add(new Box(x,y,z,X,Y,Z));
    glow(rgb,x,y,z,X,Y,Z);
  }
  @Override public void flowToFront(int rgb, float x, float y, float z, float X, float Y, float Z) {
    if ("water_flow".equals(material)) current.add(new Box(x,y,z,X,Y,Z));
    if ("water_flow".equals(material) && x == -3 && X == 3 && Y == 25 && Z == 24)
      trough = true;
    box(rgb, x, y, z, X, Y, Z);
  }
  @Override public void box(int rgb, float x, float y, float z, float X, float Y, float Z) {
    if (x >= X || y >= Y || z >= Z) return;
    if ("packed_ice".equals(material) && x == -13 && X == -11 && Z == 33) frozenSteps++;
    var box = new Box(x,y+offset,z,X,Y+offset,Z);
    if ("packed_ice".equals(material)) packedIce.add(box);
    if ("water_still".equals(material)) surface = Y;
    for (var other : boxes) if (other.fights(box))
      throw new IllegalStateException(name + " coplanar surfaces on " + box + " and " + other);
    boxes.add(box);
  }
  @Override public void glow(int rgb, float x, float y, float z, float X, float Y, float Z) {
    box(rgb,x,y,z,X,Y,Z);
  }

  @Override public void drum(int rgb, float x, float z, float bottom, float top, float radius) {
    throw new IllegalStateException(name + " needs a cylinder surface check");
  }
  @Override public void wheel(int rgb, float x, float y, float front, float back, float radius) {
    throw new IllegalStateException(name + " needs a disc surface check");
  }
  @Override public void beam(int rgb, float x, float y, float z, float X, float Y, float Z, float width) {
    if (binding && width > 0 && Math.abs(x) <= 7 && Math.abs(X) <= 7 && (z != Z || y != Y)) return;
    throw new IllegalStateException(name + " needs an oriented surface check");
  }
}
