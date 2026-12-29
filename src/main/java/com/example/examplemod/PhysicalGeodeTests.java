package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.core.Direction.UP;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import java.util.BitSet;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Runs inside large_geodes. Search uses only visible top and side approaches. */
final class PhysicalGeodeTests {
  private static final Direction[] APPROACH = {
    UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
  };

  static void run(GameTestHelper h, BlockPos origin) {
    int previous = 0;
    for (int span = 1; span <= 3; span++) {
      var orientations = new HashSet<Double>();
      var depths = new HashSet<Integer>();
      var lobes = new HashSet<Integer>();
      for (int seed = -17; seed <= 17; seed++) {
        var original = GeodeItem.sized(RegionalStudies.layered(seed, LayeredGeode.REEF.recipe), span);
        var v = PhysicalStudy.fresh(original);
        check(h, v != null && v.width() == span * SIZE && v.height() == v.width()
            && v.findCount() == (span == 3 ? 2 : 1), "No missing or shrunken finds at " + span + "/" + seed);
        var pose = v.physical.layout.transform(0);
        orientations.add(pose.yaw());
        depths.add((int) pose.y());
        lobes.add(pose.x() < 24 ? 0 : 1);
        var copy = original.copy();
        SpecimenBlockEntity.write(copy, v);
        var restored = SpecimenBlockEntity.read(copy);
        check(h, restored.physical != null && restored.physical.layout.transform(0).equals(pose)
            && restored.physical.seed(0) == seed, "No new pose or seed on load");
        if (seed == 0) {
          var sizes = new int[v.findCount()];
          for (int i = 0; i < v.limit(); i++) {
            check(h, v.material(i) == restored.material(i), "Stable world geometry on reload");
            int n = v.findAt(i);
            if (n < 0) continue;
            sizes[n]++;
            for (var side : Direction.values()) {
              int j = v.adjacent(i, side);
              check(h, v.material(j) == Material.DUST || v.material(j) == Material.AIR
                  || v.findAt(j) == n, "No contact with foreign finds");
            }
          }
          for (int size : sizes)
            check(h, size > 40 && size < 350, "Physical tip size is independent of geode span: " + size);
          var route = open(h, v);
          check(h, route.volume.remaining() > previous, "Larger bed requires more excavation");
          previous = route.volume.remaining();
          var ready = uncover(h, route, 0, false);
          check(h, ready.volume.ready(0) && ready.volume.score(0) == 100, "Safe top-and-side route");
        }
      }
      check(h, orientations.size() == 35 && (span < 3 || depths.size() > 4 && lobes.size() == 2),
          "Continuous angles, depth variation and both lobe assignments");
    }
    for (int first = 0; first < 2; first++) recover(h, origin, first);
  }

  private record Route(SpecimenVolume volume, int strokes) {}

  private static Route open(GameTestHelper h, SpecimenVolume v) {
    int count = 0;
    while (v.layerActive()) {
      int hit = OUTSIDE;
      Tool tool = Tool.NONE;
      search: for (int x = 0; x < v.width(); x++) {
        for (int z = 0; z < v.width(); z++) {
          int y = v.height() - 1;
          while (y >= 0 && v.material(v.at(x, y, z)) == Material.AIR) y--;
          if (y < 0) continue;
          int i = v.at(x, y, z);
          for (var candidate : new Tool[] {Tool.BRUSH, Tool.DRILL, Tool.HAMMER}) {
            var stroke = v.preview(i, UP, candidate);
            if (candidate == Tool.BRUSH)
              check(h, v.brushTarget(i, UP) == stroke.changes(), "Brush map matches the live targets");
            if (stroke.changes()) {
              tool = candidate;
              hit = i;
              break search;
            }
          }
        }
      }
      check(h, hit >= 0, "Reachable reef opening " + v.activeShell() + " at " + v.width());
      v = stroke(h, v, hit, UP, tool);
      count++;
    }
    check(h, count == 15 + v.width() / 16, "One brush per fan, one salt, four teeth and four vent pairs");
    return new Route(v, count);
  }

  private static SpecimenVolume stroke(GameTestHelper h, SpecimenVolume v, int i, Direction d, Tool tool) {
    var preview = v.preview(i, d, tool);
    var next = v.work(i, d, tool);
    var actual = BitSet.valueOf(v.cuts());
    actual.xor(BitSet.valueOf(next.cuts()));
    check(h, v.visibleFrom(i, d) && actual.get(i) && actual.equals(preview.cells())
        && next.work(i, d, tool) == next, "Visible cut equals preview and cannot be repeated");
    return next;
  }

  private static Route uncover(GameTestHelper h, Route route, int n, boolean chip) {
    var v = route.volume;
    int count = route.strokes;
    while (!v.ready(n) && count < 500) {
      int target = OUTSIDE;
      Direction side = null;
      // Pick an unbrushed grain and follow the shortest unblocked approach to the surface.
      for (int i = 0; i < v.limit() && target < 0; i++) {
        if (v.material(i) != Material.DUST || v.physical.layout.owner(i) != n) continue;
        int shortest = Integer.MAX_VALUE;
        for (var d : APPROACH) {
          int distance = 0, surface = i;
          boolean blocked = false;
          for (int j = i; j >= 0; j = v.adjacent(j, d)) {
            if (v.material(j).relic() || v.material(j) == Material.DUST && v.physical.layout.owner(j) != n) {
              blocked = true;
              break;
            }
            if (v.material(j) != Material.AIR) {
              surface = j;
              distance++;
            }
          }
          if (!blocked && distance < shortest) {
            shortest = distance;
            target = surface;
            side = d;
          }
        }
      }
      check(h, target >= 0, "Find " + n + " still has an accessible dust route");
      Tool tool = v.material(target) == Material.ROCK ? Tool.DRILL
          : chip && v.score(n) == 100 ? Tool.HAMMER : Tool.BRUSH;
      if (tool == Tool.HAMMER)
        check(h, v.preview(target, side, tool).riskMask() == 1 << n, "Warn for just this find");
      v = stroke(h, v, target, side, tool);
      count++;
    }
    check(h, v.ready(n) && v.score(n) == (chip ? 96 : 100), "Independent condition for find " + n);
    return new Route(v, count);
  }

  private static SpecimenBlockEntity place(GameTestHelper h, BlockPos origin, ItemStack stack) {
    var level = h.getLevel();
    level.setBlockAndUpdate(origin, ExampleMod.SPECIMEN.get().defaultBlockState()
        .setValue(GeodeFootprint.SECTION, GeodeFootprint.start(3)));
    GeodeFootprint.fill(level, origin, 3);
    var be = (SpecimenBlockEntity) level.getBlockEntity(origin);
    be.place(stack);
    return be;
  }

  private static BlockHitResult aim(GameTestHelper h, SpecimenBlockEntity be, ServerPlayer p, int find) {
    var v = be.volume();
    for (int i = 0; i < v.limit(); i++) {
      if (find < 0 ? v.material(i) != Material.ROCK : v.findAt(i) != find) continue;
      for (var side : APPROACH) {
        if (!v.visibleFrom(i, side)) continue;
        var target = Vec3.atLowerCornerOf(be.getBlockPos())
            .add((x(i) + .5) / 16, (y(i) + .5) / 16, (z(i) + .5) / 16);
        var eye = target.add(3.1 * side.getStepX(), 3.1 * side.getStepY(), 3.1 * side.getStepZ());
        p.snapTo(eye.x, eye.y - p.getEyeHeight(), eye.z);
        var hit = p.level().clip(new ClipContext(p.getEyePosition(), target, ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE, p));
        if (be.target(hit) == i && hit.getDirection() == side) return hit;
      }
    }
    throw h.assertionException("No native ray to find " + find);
  }

  private static void recover(GameTestHelper h, BlockPos origin, int first) {
    var level = h.getLevel();
    var p = h.makeMockServerPlayerInLevel();
    var q = h.makeMockServerPlayerInLevel();
    p.setGameMode(GameType.SURVIVAL);
    q.setGameMode(GameType.SURVIVAL);
    var template = RegionalStudies.reef(3);
    var be = place(h, origin, template);
    check(h, be.volume().findCount() == 2 && !ArtifactProfile.sealed(template), "Fresh Massive Reef");
    long[] seeds = {be.findSeed(0), be.findSeed(1)};
    check(h, seeds[0] != seeds[1], "Different reward seeds");
    Route route = open(h, be.volume());
    for (int j = 0; j < 2; j++) {
      int n = j ^ first;
      route = uncover(h, route, n, n == 0);
      var stack = be.packed();
      SpecimenBlockEntity.write(stack, route.volume, route.strokes);
      be.place(stack);
      var restored = (SpecimenBlockEntity) BlockEntity.loadStatic(origin, be.getBlockState(),
          be.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
      check(h, restored != null && ItemStack.matches(restored.packed(), stack)
          && restored.volume().ready(n) && restored.findSeed(n) == seeds[n]
          && (j > 0 || !restored.volume().ready(1 - n)), "Save one exposed, one still buried");
      var click = aim(h, be, p, n);
      var stale = aim(h, be, q, n);
      be.interact(p, MAIN_HAND, click);
      be.interact(q, MAIN_HAND, stale);
      var reward = p.getMainHandItem();
      check(h, q.getMainHandItem().isEmpty() && reward.getCount() == 1
          && reward.is(n == 0 ? ReconstructionContent.LEFT.get() : ReconstructionContent.RIGHT.get())
          && ArtifactQuality.score(reward) == (n == 0 ? 96 : 100)
          && ComponentWork.recovered(reward).getLongOr("Seed", 0) == seeds[n], "One independent claim");
      p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      if (j == 0) {
        check(h, be.volume().claimed(n) && be.volume().score(1 - n) == 100
            && be.volume().findAt(be.target(click)) < 0, "No claimed geometry or cross-damage");
        var expected = be.packed();
        p.setShiftKeyDown(true);
        be.interact(p, MAIN_HAND, aim(h, be, p, -1));
        check(h, ItemStack.matches(expected, p.getMainHandItem()) && level.getBlockState(origin).isAir(),
            "Pack the rest without issuing another reward");
        p.setShiftKeyDown(false);
        be = place(h, origin, p.getMainHandItem());
        p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
        check(h, be.volume().claimed(n) && be.findSeed(1 - n) == seeds[1 - n]
            && ItemStack.matches(expected, be.packed()), "Claims survive pickup and replacement");
        route = new Route(be.volume(), be.strokes());
      }
    }
    for (var pos : BlockPos.betweenClosed(origin, origin.offset(2, 2, 2)))
      check(h, level.getBlockState(pos).isAir(), "Last recovery retires the entire study");
  }

  private static void check(GameTestHelper h, boolean ok, String reason) {
    if (!ok) throw h.assertionException(reason);
  }

  private PhysicalGeodeTests() {}
}
