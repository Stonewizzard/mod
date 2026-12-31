package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.core.Direction.UP;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.InteractionHand.OFF_HAND;

import java.util.BitSet;
import java.util.HashSet;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Runs inside large_geodes. Search uses only visible top and side approaches. */
final class PhysicalGeodeTests {
  private static final Direction[] APPROACH = {
    UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
  };

  static void run(GameTestHelper h, BlockPos origin) {
    legacyProfiles(h);
    CatalogGeodeTests.checkCores(h);
    CatalogGeodeTests.checkRolls(h);
    for (var find : new ArtifactProfile.Find[] {
        ArtifactProfile.Find.PICKAXE_LEFT, ArtifactProfile.Find.PICKAXE_RIGHT})
      rim(h, TipArtwork.forSample(SpecimenTip.sample(17, 2, Crust.BADLANDS, Pose.FLAT, find)));
    int previous = 0;
    for (int span = 1; span <= 3; span++) {
      var orientations = new HashSet<Double>();
      var depths = new HashSet<Integer>();
      for (int seed = -17; seed <= 17; seed++) {
        var original = GeodeItem.sized(RegionalStudies.layered(seed, LayeredGeode.REEF.recipe), span);
        var v = PhysicalStudy.fresh(original);
        check(h, v != null && v.width() == span * SIZE && v.height() == v.width()
            && v.findCount() == (span == 3 ? 2 : 1), "No missing or shrunken finds at " + span + "/" + seed);
        connected(h, v);
        if (span == 3) independentAccess(h, v);
        var pose = v.physical.layout.transform(0);
        orientations.add(pose.yaw());
        depths.add((int) pose.y());
        var copy = original.copy();
        SpecimenBlockEntity.write(copy, v);
        var restored = SpecimenBlockEntity.read(copy);
        check(h, restored.physical != null && restored.physical.layout.transform(0).equals(pose)
            && restored.physical.seed(0) == seed, "No new pose or seed on load");
        if (seed == 0) {
          surface(h, v);
          surface(h, new SpecimenVolume(v.physical, (BitSet) v.physical.layout.cover.clone()));
          var sizes = new int[v.findCount()];
          for (int i = 0; i < v.limit(); i++) {
            check(h, v.material(i) == restored.material(i), "Stable world geometry on reload");
            check(h, v.material(i) != Material.DUST, "Locked deposits keep their outer crust");
            int n = v.findAt(i);
            if (n < 0) continue;
            sizes[n]++;
            for (var side : Direction.values()) {
              int j = v.adjacent(i, side);
              check(h, v.material(j) == Material.AIR || v.physical.layout.owner(j) == n,
                  "No contact with foreign finds");
            }
          }
          for (int size : sizes)
            check(h, size > 40 && size < 350, "Physical tip size is independent of geode span: " + size);
          if (span == 3) finishingSand(h, v);
          var route = open(h, v, 0);
          check(h, route.volume.remaining() > previous, "Larger bed requires more excavation");
          previous = route.volume.remaining();
          surface(h, route.volume);
          var ready = uncover(h, route, 0, false);
          surface(h, ready.volume);
          check(h, ready.volume.ready(0) && ready.volume.score(0) == 100, "Safe top-and-side route");
        }
      }
      check(h, orientations.size() == 35 && (span < 3 || depths.size() > 4),
          "Continuous angles and depth variation");
    }
    for (var deposit : Deposit.values())
      if (OutcropFormation.enabled(deposit.name())) CatalogGeodeTests.checkRegional(h, deposit);
    for (var kind : LayeredGeode.values()) {
      if (kind == LayeredGeode.CALDERA || kind == LayeredGeode.METEORITE
          || kind == LayeredGeode.BRINE || kind == LayeredGeode.HALITE
          || kind == LayeredGeode.SALTMARSH || kind == LayeredGeode.EVAPORITE
          || kind == LayeredGeode.RIME || kind == LayeredGeode.ICEBERG
          || kind == LayeredGeode.SNOWFIELD || kind == LayeredGeode.PERMAFROST
          || kind == LayeredGeode.SUNSTONE || kind == LayeredGeode.COPAL
          || kind == LayeredGeode.ROSIN || kind == LayeredGeode.SUNDEW
          || kind == LayeredGeode.OBSIDIAN || kind == LayeredGeode.SCORIA || kind == LayeredGeode.KILN
          || kind == LayeredGeode.THUNDERHEAD || kind == LayeredGeode.STORMGLASS
          || kind == LayeredGeode.AFTERSHOCK || kind == LayeredGeode.TEMPEST
          || kind == LayeredGeode.ECLIPSE || kind == LayeredGeode.AURORA
          || kind == LayeredGeode.MOREL || kind == LayeredGeode.TRUFFLE || kind == LayeredGeode.LICHEN
          || kind == LayeredGeode.ATOLL || kind == LayeredGeode.LAGOON || kind == LayeredGeode.NACRE) {
        CatalogGeodeTests.checkFixed(h, kind);
        continue;
      }
      if (kind == LayeredGeode.FAIRYRING) {
        CatalogGeodeTests.checkFixed(h, kind);
        CatalogGeodeTests.fairyring(h);
        continue;
      }
      boolean sculpted = kind == LayeredGeode.REEF || kind == LayeredGeode.MOONSTONE;
      check(h, GeodeShell.freshPhysical(kind.template()) == sculpted, "Fresh template eligibility " + kind);
      if (!sculpted) continue;
      var compact = PhysicalStudy.fresh(RegionalStudies.layered(17, kind.recipe));
      check(h, !compact.physical.layout.bed.widePlacement(), "Keep the shallow one-block bed");
      bigPositions(h, kind);
      massivePositions(h, kind);
    }
    dunePositions(h);
    savedReef(h);
    // These casts had a diagonally detached endpoint with the bronze, molten and ice masks.
    for (int span = 2; span <= 3; span++)
      for (long seed : new long[] {2412337373564146681L, 4258656665907226133L,
          7545870382208281652L, -5125534125854083176L, 952527197923686429L}) {
        var original = GeodeItem.sized(RegionalStudies.layered(seed, LayeredGeode.REEF.recipe), span);
        var study = PhysicalStudy.fresh(original);
        check(h, study != null, "A connected pose must fit at the original scale");
        connected(h, study);
        identical(h, study, PhysicalStudy.fresh(original.copy()));
        SpecimenBlockEntity.write(original, study);
        identical(h, study, SpecimenBlockEntity.read(original));
      }
    replay(h, 0L); // A flat seal also matches the fallback pose used by the numeric reward overload.
    replay(h, -7357878469717541867L);
    replay(h, -8986734073740359717L);
    replay(h, 8985310925719123310L);
    for (int first = 0; first < 2; first++) recover(h, origin, first, false);
    MoonstoneTests.run(h);
    recover(h, origin, 0, true);
  }

  private static void bigPositions(GameTestHelper h, LayeredGeode kind) {
    boolean outside = false;
    for (int seed = 0; seed < 64; seed++) {
      var item = GeodeItem.sized(RegionalStudies.layered(seed, kind.recipe), 2);
      var v = PhysicalStudy.fresh(item);
      check(h, v != null && v.findCount() == 1, "Big study keeps a single find");
      buried(h, v, 0);
      var p = v.physical.layout.transform(0);
      if (!outside && (Math.abs(p.x() - SIZE) > 6.5 || Math.abs(p.z() - SIZE) > 6.5)) {
        outside = true;
        var opened = open(h, v, 0);
        uncover(h, opened, 0, false);
        SpecimenBlockEntity.write(item, v);
        identical(h, v, SpecimenBlockEntity.read(item));
      }
    }
    check(h, outside, "Reach beyond the previous central pocket in Big " + kind);
  }

  private static void dunePositions(GameTestHelper h) {
    boolean outside = false;
    for (int seed = 0; seed < 96; seed++) {
      var item = GeodeShell.placed(RegionalStudies.tallStormglass(), net.minecraft.util.RandomSource.create(seed));
      var v = PhysicalStudy.fresh(item);
      check(h, v != null && v.height() == 2 * SIZE && v.findCount() == 1, "Tall keeps its dune and fork");
      var layout = v.physical.layout;
      for (int i = 0; i < v.limit(); i++)
        if (layout.owner(i) >= 0)
          check(h, layout.bed.material(i) == Material.ROCK, "Leave the windblown surface brushable");
      var p = v.physical.layout.transform(0);
      if (Math.abs(p.y() - 6.15) > .5) {
        buried(h, v, 0);
        independentAccess(h, v);
        if (!outside) {
          connected(h, v);
          SpecimenBlockEntity.write(item, v);
          identical(h, v, SpecimenBlockEntity.read(item));
        }
        outside = true;
      }
    }
    check(h, outside, "Tall finds can sit above or below the old narrow band");
  }

  private static void buried(GameTestHelper h, SpecimenVolume v, int n) {
    var bed = v.physical.layout.bed;
    var sand = v.physical.sand(n);
    check(h, !sand.isEmpty(), "Every find requires brushing");
    for (int i = sand.nextSetBit(0); i >= 0; i = sand.nextSetBit(i + 1))
      for (var d : Direction.values()) {
        int j = v.adjacent(i, d);
        check(h, j >= 0 && bed.rock.get(j) && bed.group(j) == 0 && bed.material(j) == Material.ROCK,
            "Sand stays inside ordinary stone after the shell opens");
      }
  }

  private static void massivePositions(GameTestHelper h, LayeredGeode kind) {
    var seeds = new java.util.SplittableRandom(0x747269616C39616EL);
    int regions = 0;
    Long sameHalf = null;
    for (int trial = 0; trial < 96; trial++) {
      // Also exercise a seed that exhausted the second search with the molten tip.
      long seed = trial == 0 ? 8374L : seeds.nextLong();
      var v = PhysicalStudy.fresh(GeodeItem.sized(RegionalStudies.layered(seed, kind.recipe), 3));
      check(h, v != null && v.findCount() == 2, "Always fit both tips, even on retry");
      var layout = v.physical.layout;
      var a = layout.transform(0);
      var b = layout.transform(1);
      if ((a.x() < 24) == (b.x() < 24)) sameHalf = seed;
      for (int n = 0; n < 2; n++) {
        var p = layout.transform(n);
        regions |= 1 << ((int) p.x() / SIZE + 3 * ((int) p.z() / SIZE));
        buried(h, v, n);
      }
      independentAccess(h, v);
    }
    // Check corners on the Reef and all four directions around the Moonstone basin.
    int expected = kind == LayeredGeode.REEF ? 0b101010101 : 0b010111010;
    check(h, (regions & expected) == expected && sameHalf != null,
        "Reach the edges and center without requiring opposite halves in " + kind);
    replay(h, sameHalf, kind);
  }

  private static void savedReef(GameTestHelper h) {
    // Bronze pair from the previous playtest. Recomputing from the seed would move both tips.
    var item = GeodeItem.sized(RegionalStudies.layered(7325782519364972894L, LayeredGeode.REEF.recipe), 3);
    var old = new BuriedTip.Transform[] {
        new BuriedTip.Transform(35.68973047496649, 10.639113514554227, 17.27893728156418,
            .6723650673442213, 2.602817939993204, 6.039142804212196),
        new BuriedTip.Transform(14.456442657501174, 13.724720879035116, 22.960930529064882,
            5.3788851481222, .031584076634878736, 5.407136143833125)
    };
    var fresh = PhysicalStudy.fresh(item);
    SpecimenBlockEntity.write(item, fresh);
    identical(h, fresh, SpecimenBlockEntity.read(item));
    var root = item.get(DataComponents.CUSTOM_DATA).copyTag();
    var finds = root.getCompoundOrEmpty(SpecimenBlockEntity.KEY).getListOrEmpty("Finds");
    // These transforms were saved with bronze silhouettes. The same seed can now
    // draw blades that do not fit those locations, so restore the matching seals too.
    for (int n = 0; n < 2; n++) {
      var find = finds.getCompoundOrEmpty(n);
      var seal = find.getCompoundOrEmpty("Seal").getCompoundOrEmpty("examplemod:sealed_tip");
      check(h, seal.contains("FinishEdition"), "Expected a sealed tip in the Reef fixture");
      seal.putInt("FinishEdition", 1);
      seal.putString(PickaxeFinishes.FIELD, PickaxeFinishes.ORIGINAL);
      find.put("Transform", old[n].save());
    }
    item.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    var restored = SpecimenBlockEntity.read(item);
    for (int n = 0; n < 2; n++)
      check(h, restored.physical != null && restored.physical.layout.transform(n).equals(old[n]),
          "Saved placement takes precedence over the new search");
    SpecimenBlockEntity.write(item, restored);
    identical(h, restored, SpecimenBlockEntity.read(item));
  }

  /** Count a blade through the faces in the final world grid, independently of pose fitting. */
  static void connected(GameTestHelper h, SpecimenVolume v) {
    var cells = new BitSet();
    for (int n = 0; n < v.findCount(); n++) {
      for (int i = 0; i < v.limit(); i++)
        if (v.findAt(i) == n) cells.set(i);
      check(h, !cells.isEmpty(), "Missing artifact");
      var queue = new java.util.ArrayDeque<Integer>();
      queue.add(cells.nextSetBit(0));
      cells.clear(queue.getFirst());
      while (!queue.isEmpty()) {
        int i = queue.remove();
        for (var side : Direction.values()) {
          int j = v.adjacent(i, side);
          if (j < 0 || !cells.get(j)) continue;
          cells.clear(j);
          queue.add(j);
        }
      }
      check(h, cells.isEmpty(), "Diagonal chip detached from the rest of the tip");
    }
  }

  /** A mesh may skip only cells with no exposed face. Compare the filtered set against
   * the original exhaustive scan at each critical state, including a freshly emptied void. */
  static void surface(GameTestHelper h, SpecimenVolume v) {
    var mask = v.meshCandidates();
    var returned = v.meshCandidates();
    returned.clear();
    check(h, !mask.isEmpty() && mask.length() <= v.limit() && mask.equals(v.meshCandidates()),
        "Drawing a mesh cannot mutate the formation");
    var directions = Direction.values();
    for (int i = 0; i < v.limit(); i++) {
      if (mask.get(i) || v.material(i) == Material.AIR) continue;
      for (var side : directions)
        if (v.exposed(i, side)) throw h.assertionException("Missing visible face " + side + " at " + i);
    }
  }

  /** A ray may cross stone and this site's own sand. Another site's sand counts as a wall. */
  private static void independentAccess(GameTestHelper h, SpecimenVolume v) {
    var layout = v.physical.layout;
    for (int i = 0; i < v.limit(); i++) {
      int owner = layout.owner(i);
      if (owner < 0 || !layout.cover.get(i)) continue;
      boolean open = false;
      for (var side : APPROACH) {
        int j = v.adjacent(i, side);
        while (j >= 0 && v.findAt(j) < 0 && (layout.owner(j) < 0 || layout.owner(j) == owner))
          j = v.adjacent(j, side);
        if (j == OUTSIDE) {
          open = true;
          break;
        }
      }
      check(h, open, "A grain must never require opening the neighboring find");
    }
  }

  private static void identical(GameTestHelper h, SpecimenVolume v, SpecimenVolume copy) {
    check(h, copy.physical != null && copy.physical.layout.cover.equals(v.physical.layout.cover)
        && java.util.Arrays.equals(v.cuts(), copy.cuts()), "Identical bed, pockets and cuts");
    for (int n = 0; n < v.findCount(); n++)
      check(h, v.physical.seed(n) == copy.physical.seed(n)
          && v.physical.layout.transform(n).equals(copy.physical.layout.transform(n))
          && v.claimed(n) == copy.claimed(n) && v.score(n) == copy.score(n)
          && v.grains(n) == copy.grains(n), "Identity, pose and payment survive the round trip");
    for (int i = 0; i < v.limit(); i++)
      check(h, v.material(i) == copy.material(i)
          && v.physical.layout.owner(i) == copy.physical.layout.owner(i),
          "Every address retains its original material and owner");
  }

  private static void wrapper(GameTestHelper h, ItemStack packed, SpecimenVolume legacy) {
    // A completed legacy volume must not be usable to collect the packed study's outer profile.
    check(h, ArtifactModifiers.read(packed).isEmpty()
        && SpecimenTip.reward(packed, legacy, 1).isEmpty()
        && SpecimenTip.reward(packed, 100, 1).isEmpty(), "No alternate payout through the wrapper");
  }

  private static CompoundTag payment(ItemStack packed, int n) {
    return packed.get(DataComponents.CUSTOM_DATA).copyTag()
        .getCompoundOrEmpty(SpecimenBlockEntity.KEY).getListOrEmpty("Finds")
        .getCompoundOrEmpty(n).getCompoundOrEmpty("Seal").getCompoundOrEmpty(ArtifactModifiers.KEY);
  }

  private static void payout(GameTestHelper h, SpecimenVolume v, int n, ItemStack packed,
      CompoundTag original) {
    var reward = v.physical.reward(n, packed);
    var rolls = ArtifactModifiers.read(original);
    var expected = rolls.stream().map(roll -> roll.withQuality(v.score(n) / 100.0)).toList();
    check(h, v.ready(n) && !reward.isEmpty() && !rolls.isEmpty()
        && expected.equals(ArtifactModifiers.read(reward)), "Only quality follows the independent score");
  }

  private static void replay(GameTestHelper h, long seed) {
    replay(h, seed, LayeredGeode.REEF);
  }

  private static void replay(GameTestHelper h, long seed, LayeredGeode kind) {
    var sample = GeodeItem.sized(RegionalStudies.layered(seed, kind.recipe), 3);
    var old = SpecimenBlockEntity.read(sample);
    var cleared = new BitSet();
    cleared.set(0, old.limit());
    var legacy = new SpecimenVolume(cleared.toByteArray(), 0, false, old.crust(), old.pose(),
        old.deposit(), false, old.shells());
    var single = SpecimenTip.reward(sample, legacy, 1);
    check(h, legacy.complete() && !single.isEmpty()
        && ArtifactModifiers.read(single).equals(ArtifactModifiers.read(sample)),
        "A legitimate single-find version 1 study still pays its original rolls");
    var v = PhysicalStudy.fresh(sample);
    independentAccess(h, v);
    identical(h, v, PhysicalStudy.fresh(sample.copy()));
    var packed = sample.copy();
    SpecimenBlockEntity.write(packed, v);
    wrapper(h, packed, legacy);
    CompoundTag[] original = {payment(packed, 0), payment(packed, 1)};
    check(h, original[0].equals(sample.get(DataComponents.CUSTOM_DATA).copyTag()
        .getCompoundOrEmpty(ArtifactModifiers.KEY)), "The first seal retains exactly the original rolls");
    identical(h, v, SpecimenBlockEntity.read(packed));
    var opened = open(h, v, 0);
    for (int first = 0; first < 2; first++) {
      var free = uncover(h, opened, first, first == 0);
      int other = 1 - first;
      check(h, free.volume.grains(other) == opened.volume.grains(other),
          "The first piece can be freed without brushing the other");
      payout(h, free.volume, first, packed, original[first]);
      var claimed = free.volume.claim(first);
      var partial = packed.copy();
      SpecimenBlockEntity.write(partial, claimed, free.strokes);
      wrapper(h, partial, legacy);
      check(h, payment(partial, first).isEmpty() && original[other].equals(payment(partial, other)),
          "Only the remaining site keeps a payable seal and its full record is unchanged");
      var restored = SpecimenBlockEntity.read(partial);
      identical(h, claimed, restored);
      var last = uncover(h, new Route(restored, free.strokes), other, other == 0).volume;
      payout(h, last, other, partial, original[other]);
      check(h, last.ready(other) && last.claimed(first) && last.score(0) == 96 && last.score(1) == 100,
          "The recorded native seeds remain payable in either order");
    }
  }

  private static int luminance(int rgb) {
    return 54 * (rgb >> 16 & 255) + 183 * (rgb >> 8 & 255) + 19 * (rgb & 255);
  }

  private static void rim(GameTestHelper h, TipArtwork art) {
    var palette = new HashSet<Integer>();
    for (int y = 0; y < TipArtwork.SIZE; y++)
      for (int x = 0; x < TipArtwork.SIZE; x++) {
        int c = art.argb(x, y);
        if ((c >>> 24) == 0) continue;
        palette.add(c & 0xffffff);
        check(h, TipRim.sample(art, x, y) == (c & 0xffffff), "Opaque native color changed");
      }
    int padding = 0;
    for (int y = -5; y < TipArtwork.SIZE + 5; y++)
      for (int x = -5; x < TipArtwork.SIZE + 5; x++) {
        int c = TipRim.sample(art, x, y);
        if (c < 0) continue;
        check(h, palette.contains(c), "No invented color at the edge of the cast");
        if ((art.argb(x, y) >>> 24) != 0) continue;
        padding++;
        // A directly adjacent dark contour must not sit inside a brighter projected ledge.
        for (int neighbor : new int[] {art.argb(x + 1, y), art.argb(x - 1, y),
            art.argb(x, y + 1), art.argb(x, y - 1)})
          if ((neighbor >>> 24) != 0)
            check(h, luminance(c) <= luminance(neighbor), "False highlight beyond the blade contour");
      }
    check(h, padding > 0, "The invisible fringe must use a real edge material");
  }

  private static void finishingSand(GameTestHelper h, SpecimenVolume base) {
    // Leave one genuine grain, then restore the ordinary stone directly over it. The lens may
    // mark the grain only while it is on the same unobstructed face as its own visible find.
    var study = base.physical;
    var all = study.layout.cover;
    for (int i = 0; i < base.limit(); i++) {
      if (!all.get(i) || study.layout.owner(i) != 0) continue;
      var cuts = (BitSet) all.clone();
      cuts.clear(i);
      var open = new SpecimenVolume(study, cuts);
      for (var d : APPROACH) {
        if (!open.visibleFrom(i, d)) continue;
        int j = open.adjacent(i, d);
        if (j < 0 || !all.get(j) || study.layout.owner(j) >= 0 || study.layout.bed.group(j) > 0) continue;
        var hidden = (BitSet) cuts.clone();
        hidden.clear(j);
        var blocked = new SpecimenVolume(study, hidden);
        for (int hit = 0; hit < open.limit(); hit++) {
          if (open.findAt(hit) != 0 || !blocked.visibleFrom(hit, d)) continue;
          check(h, !open.finishing(), "The generic all-grains overlay stays on older studies");
          var hint = open.finishingSand(hit, d);
          check(h, hint != null && hint.cardinality() == 1 && hint.get(i), "The final visible grain");
          check(h, SpecimenBlockEntity.grainHint(open.grains(0), hint.cardinality())
                  .equals("Brush 1 pink grain")
              && SpecimenBlockEntity.grainHint(10, 4).equals("10 left • Brush 4 pink grains"),
              "Distinguish the visible marks from all remaining grains");
          hint.clear();
          check(h, open.finishingSand(hit, d).get(i), "Lens masks are read-only snapshots");
          check(h, blocked.finishingSand(hit, d).isEmpty()
              && blocked.finishingSand(j, d) == null && base.finishingSand(hit, d) == null,
              "No hints behind rock, on unrelated surfaces or before opening");

          var other = study.sand(1);
          var pairCuts = (BitSet) cuts.clone();
          for (int k = other.nextSetBit(0); k >= 0; k = other.nextSetBit(k + 1)) {
            pairCuts.clear(k);
            var pair = new SpecimenVolume(study, pairCuts);
            if (pair.visibleFrom(k, d) && pair.visibleFrom(hit, d) && pair.visibleFrom(i, d)) {
              check(h, pair.finishingSand(hit, d).equals(open.finishingSand(hit, d)),
                  "A visible grain on the other blade stays unmarked");
              break;
            }
            pairCuts.set(k);
          }
          if (pairCuts.equals(cuts)) continue;
          // Restore nearby sand without hiding the selected face. At thirteen grains the
          // ordinary lens should still be in use, even if a clear grain lies beside the tip.
          var own = study.sand(0);
          for (int k = own.nextSetBit(0); k >= 0; k = own.nextSetBit(k + 1)) {
            if (k == i) continue;
            pairCuts.clear(k);
            var near = new SpecimenVolume(study, pairCuts);
            if (!near.visibleFrom(hit, d) || !near.visibleFrom(i, d)) {
              pairCuts.set(k);
              continue;
            }
            if (near.grains(0) == 12)
              check(h, near.finishingSand(hit, d).get(i), "The last twelve grains qualify");
            if (near.grains(0) == 13) {
              check(h, near.finishingSand(hit, d) == null, "No special hints above twelve grains");
              return;
            }
          }
        }
      }
    }
    throw h.assertionException("Missing exposed lens test case");
  }

  private static void legacyProfiles(GameTestHelper h) {
    for (var pose : new Pose[] {Pose.FLAT, Pose.UPRIGHT, Pose.DIAGONAL}) {
      var stock = LegacyTipFixture.exposed(pose, false);
      var saved = SpecimenBlockEntity.read(stock);
      check(h, saved.complete() && saved.physical == null && saved.pose() == pose
          && LegacyTipProjection.forSample(stock, pose) == LegacyTipProjection.NONE,
          "The original bronze profile must retain its original colors");
      var sample = SpecimenTip.sample(12, 2, Crust.BADLANDS, pose);
      var art = TipArtwork.forSample(sample);
      var projection = LegacyTipProjection.project(art, pose == Pose.DIAGONAL, false);
      var palette = new HashSet<Integer>();
      for (int x = 0; x < TipArtwork.SIZE; x++)
        for (int y = 0; y < TipArtwork.SIZE; y++) {
          int color = art.argb(x, y);
          if ((color >>> 24) != 0) palette.add(color & 0xffffff);
        }
      var original = SpecimenBlockEntity.read(sample);
      surface(h, original);
      var seen = new HashSet<Integer>();
      boolean edgeDiffers = false;
      for (int i = 0; i < CELLS; i++) {
        if (!saved.material(i).relic()) continue;
        check(h, saved.material(i) == original.material(i), "Sealed art does not move legacy cells");
        int color = projection.color(pose, x(i) + .5, y(i) + .5, z(i) + .5);
        check(h, palette.contains(color), "Every cast cell maps to an opaque native texel");
        var normal = pose == Pose.FLAT ? Direction.Axis.Y : Direction.Axis.Z;
        for (var face : Direction.values()) {
          int projected = projection.color(pose, face, x(i) + .5, y(i) + .5, z(i) + .5);
          if (face.getAxis() == normal)
            check(h, color == projected, "Preserve the exact broad face of the saved blade");
          else {
            edgeDiffers |= projected != color;
            check(h, palette.contains(projected), "Use an authored side color");
            double u = pose == Pose.UPRIGHT ? x(i) + 1 : x(i) + .5;
            double v = pose == Pose.DIAGONAL ? y(i) + 1 : y(i) + .5;
            double w = pose == Pose.FLAT ? z(i) + 1 : z(i) + .5;
            check(h, projection.color(pose, face, u, v, w) == projected,
                "No alternating outline ribs across one edge slice");
          }
        }
        seen.add(color);
      }
      check(h, edgeDiffers && seen.size() >= 4 && projection.color(Pose.CORE, 8, 8, 8) == -1,
          "All poses retain blade contrast without touching cores");
    }
  }

  private record Route(SpecimenVolume volume, int strokes) {}

  private static Route open(GameTestHelper h, SpecimenVolume v, int count) {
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
      check(h, hit >= 0, "Reachable formation opening " + v.activeShell() + " at " + v.width());
      v = stroke(h, v, hit, UP, tool);
      count++;
    }
    if (v.deposit() == Deposit.ORBIT) check(h, count == 3, "Exactly three gold casts");
    else check(h, count == 15 + v.width() / 16, "One brush per fan, one salt, four teeth and four vent pairs");
    return new Route(v, count);
  }

  private static SpecimenVolume stroke(GameTestHelper h, SpecimenVolume v, int i, Direction d, Tool tool) {
    var preview = v.preview(i, d, tool);
    var next = v.work(i, d, tool);
    var actual = BitSet.valueOf(v.cuts());
    actual.xor(BitSet.valueOf(next.cuts()));
    check(h, v.visibleFrom(i, d) && actual.get(i) && actual.equals(preview.cells())
        && next.work(i, d, tool) == next, "Visible cut equals preview and cannot be repeated");
    if (!v.layerActive()) {
      for (int j = actual.nextSetBit(0); j >= 0; j = actual.nextSetBit(j + 1)) {
        int dx = x(j) - x(i), dy = y(j) - y(i), dz = z(j) - z(i);
        int reach = dx * d.getStepX() + dy * d.getStepY() + dz * d.getStepZ();
        int r2 = dx * dx + dy * dy + dz * dz;
        check(h, switch (tool) {
          case BRUSH -> r2 <= 16;
          case HAMMER -> r2 - reach * reach <= 20 && Math.abs(reach) <= 7;
          case DRILL -> r2 - reach * reach <= 2 && reach >= -11 && reach <= 2;
          default -> false;
        }, "Unscaled tool footprint in a " + v.width() + "px study");
      }
    }
    return next;
  }

  private static Route uncover(GameTestHelper h, Route route, int n, boolean chip) {
    var v = route.volume;
    int count = route.strokes;
    while (!v.ready(n) && count < 500) {
      var action = PhysicalGeodeRoute.next(v, n, chip);
      check(h, action != null && action.tool() != Tool.NONE, "An accessible dust route to find " + n);
      int target = action.cell();
      var side = action.side();
      var tool = action.tool();
      if (tool == Tool.HAMMER)
        check(h, v.preview(target, side, tool).riskMask() == 1 << n, "Warn for just this find");
      v = stroke(h, v, target, side, tool);
      count++;
    }
    check(h, v.ready(n) && v.score(n) == (chip ? 96 : 100), "Independent condition for find " + n);
    // The native camera route may uncover a wider view before the pickup. That must never
    // change a find's score or require another contact with the sand.
    while (count < 600) {
      var pick = PhysicalGeodeRoute.next(v, n, false);
      check(h, pick != null, "A visible face for the free tip");
      if (pick.tool() == Tool.NONE) {
        check(h, v.findAt(pick.cell()) == n && v.visibleFrom(pick.cell(), pick.side())
            && v.score(n) == (chip ? 96 : 100), "The claim ray reaches only the intended tip");
        return new Route(v, count);
      }
      check(h, pick.tool() == Tool.DRILL, "Only drill ordinary stone to widen the sight line");
      v = stroke(h, v, pick.cell(), pick.side(), pick.tool());
      count++;
    }
    throw h.assertionException("Unbounded recovery camera route");
  }

  private static SpecimenBlockEntity place(GameTestHelper h, BlockPos origin, ItemStack stack) {
    var level = h.getLevel();
    level.setBlockAndUpdate(origin, ExampleMod.SPECIMEN.get().defaultBlockState()
        .setValue(GeodeFootprint.SECTION, GeodeFootprint.start(3)));
    GeodeFootprint.fill(level, origin, 3);
    var be = (SpecimenBlockEntity) level.getBlockEntity(origin);
    be.applyComponentsFromItemStack(stack);
    be.place(stack);
    return be;
  }

  private static BlockHitResult aim(GameTestHelper h, SpecimenBlockEntity be, ServerPlayer p, int find) {
    var v = be.volume();
    for (int i = 0; i < v.limit(); i++) {
      if (find < 0 ? v.material(i) != Material.ROCK : v.findAt(i) != find) continue;
      for (var side : APPROACH) {
        if (!v.visibleFrom(i, side)) continue;
        if (find == -2 && (v.risingFan(i) != 1 || !v.brushTarget(i, side))) continue;
        if (find == -3 && !v.preview(i, side, Tool.HAMMER).changes()) continue;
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

  static void creativePick(GameTestHelper h, SpecimenBlockEntity be, ItemStack expected) {
    // The in-level test player always reports CREATIVE, even after a capability switch.
    var p = h.makeMockServerPlayer(GameType.CREATIVE);
    var survival = h.makeMockServerPlayer(GameType.SURVIVAL);
    check(h, p.isCreative() && !survival.isCreative(), "Use distinct pick perspectives");
    var level = h.getLevel();
    var from = be.getBlockPos();
    var to = from.offset(be.span() - 1, be.blocksHigh() - 1, be.span() - 1);
    var previous = be.packed();
    var blank = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
    for (var pos : BlockPos.betweenClosed(from, to)) {
      var state = level.getBlockState(pos);
      ItemStack pick = state.getCloneItemStack(pos, level, false, p);
      check(h, ItemStack.matches(pick, expected) && !ArtifactProfile.sealed(pick),
          "Pick a fresh named template of the same size from every section");
      check(h, ItemStack.matches(state.getCloneItemStack(pos, level, true, p), blank),
          "The block callback leaves Ctrl+pick to vanilla");
    }
    check(h, ItemStack.matches(level.getBlockState(to).getCloneItemStack(to, level, false, survival), blank),
        "Survival picks keep the ordinary block result");
    check(h, ItemStack.matches(previous, be.packed()), "Picking never changes the saved study");
  }

  private static void reject(GameTestHelper h, SpecimenBlockEntity be, Consumer<CompoundTag> damage) {
    var original = be.packed();
    var changed = original.copy();
    var root = changed.get(DataComponents.CUSTOM_DATA).copyTag();
    damage.accept(root.getCompoundOrEmpty(SpecimenBlockEntity.KEY));
    changed.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    be.place(changed);
    check(h, be.volume().physical == null && ItemStack.matches(changed, be.pickup()),
        "Corrupted data must round-trip without a reroll or claim");
    be.place(original);
    check(h, be.volume().physical != null && ItemStack.matches(original, be.packed()),
        "An intact study still opens after an invalid one");
  }

  /** Ten hits from the floor and the last eight from one low ledge. The native client also
   * tests the jump. This synchronous fixture checks collision space and each real ray. */
  private static void ledge(GameTestHelper h, SpecimenBlockEntity study, ServerPlayer player) {
    var original = study.packed();
    var origin = Vec3.atLowerCornerOf(study.getBlockPos());
    var brush = new ItemStack(Items.BRUSH);
    var drill = new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
    var hammer = new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get());
    var level = h.getLevel();
    var floor = study.getBlockPos().offset(1, -1, -1);
    var old = level.getBlockState(floor);
    level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
    try {
      double x = origin.x + 23.5 / SIZE;
      player.snapTo(x, origin.y, origin.z - .875);
      check(h, !player.getAbilities().mayfly && player.blockInteractionRange() == 4.5,
          "Use the normal Survival reach");
      for (int k = 0; k <= 18; k++) {
        if (k == 10) {
          check(h, study.volume().activeShell() == GeodeShell.BASALT && drill.getDamageValue() == 0
              && hammer.getDamageValue() == 4 && brush.getDamageValue() == 6,
              "Six sweeps and four teeth before drilling");
          var base = player.getBoundingBox();
          // A shorter hop reaches the first lip. The native jump landed a pixel higher
          // with the front of the player's bounding box against the ninth depth plane.
          var lip = base.move(0, 15. / SIZE, .875 + 2.5 / SIZE);
          check(h, !level.getBlockCollisions(player, lip).iterator().hasNext()
              && level.getBlockCollisions(player, lip.move(0, -.005, 0)).iterator().hasNext(),
              "The first lip supports a shorter jump");
          double landing = 9. / SIZE - player.getBbWidth() / 2;
          var approach = base.move(0, 1, 0).expandTowards(0, .25, .875 + landing);
          check(h, !level.getBlockCollisions(player, base.expandTowards(0, 1.25, 0)).iterator().hasNext()
              && !level.getBlockCollisions(player, approach).iterator().hasNext(),
              "No overhang in the jump path");
          player.snapTo(x, origin.y + 1, origin.z + landing);
        }
        var stance = player.getBoundingBox();
        check(h, !level.getBlockCollisions(player, stance).iterator().hasNext()
            && level.getBlockCollisions(player, stance.move(0, -.005, 0)).iterator().hasNext(),
            "Support and headroom after " + k + " contacts");
        if (k == 18) break;
        var hit = PhysicalGeodeRoute.reefContact(player, study);
        check(h, hit != null && hit.getDirection() == (k < 10 ? Direction.NORTH : UP),
            "Missing grounded contact " + k);
        var tool = switch (PhysicalGeodeRoute.reefTool(study.volume(), study.target(hit), hit.getDirection())) {
          case BRUSH -> brush;
          case DRILL -> drill;
          case HAMMER -> hammer;
          default -> throw h.assertionException("Missing opening tool");
        };
        player.setItemInHand(MAIN_HAND, tool);
        for (int tick = 0; tick < 20; tick++) player.getCooldowns().tick();
        study.interact(player, MAIN_HAND, hit);
        check(h, study.strokes() == k + 1 && study.target(hit) == OUTSIDE,
            "One contact releases one layer");
      }
      check(h, !study.volume().layerActive() && drill.getDamageValue() == 4 && hammer.getDamageValue() == 8,
          "All four orange caps and four silver rings open from one ledge");
    } finally {
      level.setBlockAndUpdate(floor, old);
      for (int tick = 0; tick < 20; tick++) player.getCooldowns().tick();
      player.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      player.snapTo(origin.add(-1, 0, -1));
      study.place(original);
    }
  }

  /** Simulate a satellite replaced while its owner was unavailable. One claim is already paid. */
  private static SpecimenBlockEntity recoverPartial(GameTestHelper h, SpecimenBlockEntity be,
      ServerPlayer p, int ready) {
    var level = h.getLevel();
    var expected = be.packed();
    var origin = be.getBlockPos();
    var corner = origin.offset(2, 2, 2);
    level.setBlock(corner, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    check(h, !be.accessible(level, p) && be.volume().ready(ready), "Missing section with one free tip");
    be.interact(p, MAIN_HAND, aim(h, be, p, ready));
    check(h, p.getMainHandItem().isEmpty() && level.getBlockEntity(origin) == be,
        "No claim until the footprint is whole again");
    var drill = new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
    p.setItemInHand(MAIN_HAND, drill);
    var hit = aim(h, be, p, -1);
    check(h, !corner.equals(hit.getBlockPos())
        && be.volume().preview(be.target(hit), hit.getDirection(), Tool.DRILL).changes(),
        "Reach good rock on a surviving section");
    be.interact(p, MAIN_HAND, hit);
    check(h, ItemStack.matches(expected, be.packed()) && drill.getDamageValue() == 0,
        "No paid work on an incomplete formation");
    p.setShiftKeyDown(true);
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    p.setItemInHand(OFF_HAND, drill);
    be.interact(p, MAIN_HAND, aim(h, be, p, -1));
    check(h, p.getMainHandItem().isEmpty() && level.getBlockEntity(origin) == be,
        "A partial pack still requires both hands empty");
    p.setItemInHand(OFF_HAND, ItemStack.EMPTY);
    be.interact(p, MAIN_HAND, aim(h, be, p, -1));
    p.setShiftKeyDown(false);
    check(h, ItemStack.matches(expected, p.getMainHandItem()), "Recover only the current study");
    for (var pos : BlockPos.betweenClosed(origin, corner))
      check(h, pos.equals(corner) ? level.getBlockState(pos).is(Blocks.STONE)
          : level.getBlockState(pos).isAir(), "Leave the replacement and clear only owned parts");
    level.removeBlock(corner, false);
    var restored = place(h, origin, p.getMainHandItem());
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    check(h, restored.accessible(level, p) && ItemStack.matches(expected, restored.packed()),
        "The packed study can be completed after replacement");
    return restored;
  }

  private static void recover(GameTestHelper h, BlockPos origin, int first, boolean moon) {
    var level = h.getLevel();
    var p = h.makeMockServerPlayerInLevel();
    var q = h.makeMockServerPlayerInLevel();
    p.setGameMode(GameType.SURVIVAL);
    q.setGameMode(GameType.SURVIVAL);
    if (!moon && first == 0) StudyComponentTests.single(h, origin, p);
    var template = moon ? RegionalStudies.moonstone(3) : RegionalStudies.reef(3);
    var be = place(h, origin, template);
    check(h, be.volume().findCount() == 2 && !ArtifactProfile.sealed(template), "Fresh Massive study");
    check(h, be.hasStudyData() && !new SpecimenBlockEntity(origin, be.getBlockState()).hasStudyData(),
        "The temporary default must wait for a real placement or a study packet");
    creativePick(h, be, template);
    long[] seeds = {be.findSeed(0), be.findSeed(1)};
    check(h, seeds[0] != seeds[1], "Different reward seeds");
    if (first == 0) {
      reject(h, be, tag -> tag.putInt("Span", 2));
      reject(h, be, tag -> tag.putString("Kind", moon ? "reef" : "moonstone"));
      reject(h, be, tag -> tag.putByteArray("Removed", new byte[13825]));
      reject(h, be, tag -> tag.getListOrEmpty("Finds").getCompoundOrEmpty(1)
          .getCompoundOrEmpty("Transform").putDouble("Tilt", Double.NaN));
      reject(h, be, tag -> {
        var finds = tag.getListOrEmpty("Finds");
        finds.getCompoundOrEmpty(1).put("Transform", finds.getCompoundOrEmpty(0)
            .getCompoundOrEmpty("Transform").copy());
      });
      reject(h, be, tag -> tag.getListOrEmpty("Finds").getCompoundOrEmpty(0).putInt("Score", 96));
      reject(h, be, tag -> tag.getListOrEmpty("Finds").getCompoundOrEmpty(1).getCompoundOrEmpty("Seal")
          .getCompoundOrEmpty(SpecimenBlockEntity.KEY).putInt("Version", 2));
    }
    surface(h, be.volume());
    if (!moon && first == 0) ledge(h, be, p);
    var firstHit = aim(h, be, p, moon ? -3 : -2);
    int pixel = be.target(firstHit);
    var release = be.volume().preview(pixel, firstHit.getDirection(), moon ? Tool.HAMMER : Tool.BRUSH).cells();
    check(h, !firstHit.getBlockPos().equals(origin) && release.cardinality() > 20, "Reach a remote formation");
    if (first == 0) {
      var partial = new BitSet();
      partial.set(pixel);
      reject(h, be, tag -> tag.putByteArray("Removed", partial.toByteArray()));
    }
    var opener = moon ? new ItemStack(ExampleMod.ARCHAEOLOGY_HAMMER.get()) : new ItemStack(Items.BRUSH);
    p.setItemInHand(MAIN_HAND, opener);
    be.interact(p, MAIN_HAND, firstHit);
    be.interact(p, MAIN_HAND, firstHit);
    check(h, be.strokes() == 1 && opener.getDamageValue() == 1 && be.target(firstHit) == OUTSIDE
        && BitSet.valueOf(be.volume().cuts()).equals(release), "One remote use, one wear, one formation");
    p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
    StudyComponentTests.live(h, be);
    be.place(be.packed());
    Route route = open(h, be.volume(), 1);
    for (int j = 0; j < 2; j++) {
      int n = j ^ first;
      route = uncover(h, route, n, n == 0);
      var stack = be.packed();
      SpecimenBlockEntity.write(stack, route.volume, route.strokes);
      be.applyComponentsFromItemStack(stack);
      be.place(stack);
      StudyComponentTests.live(h, be);
      var restored = (SpecimenBlockEntity) BlockEntity.loadStatic(origin, be.getBlockState(),
          be.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
      check(h, restored != null && restored.hasStudyData() && ItemStack.matches(restored.packed(), stack)
          && restored.volume().ready(n) && restored.findSeed(n) == seeds[n]
          && (j > 0 || !restored.volume().ready(1 - n)), "Save one exposed, one still buried");
      surface(h, be.volume());
      if (first == 1 && j == 1) be = recoverPartial(h, be, p, n);
      var click = aim(h, be, p, n);
      var stale = aim(h, be, q, n);
      be.interact(p, MAIN_HAND, click);
      be.interact(q, MAIN_HAND, stale);
      var reward = p.getMainHandItem();
      check(h, q.getMainHandItem().isEmpty() && reward.getCount() == 1
          && reward.is(n == 0 ? ReconstructionContent.LEFT.get() : ReconstructionContent.RIGHT.get())
          && ArtifactQuality.score(reward) == (n == 0 ? 96 : 100)
          && ComponentWork.recovered(reward).getLongOr("Seed", 0) == seeds[n]
          && ComponentWork.recovered(reward).getIntOr("FindIndex", -1) == n
          && ComponentWork.recovered(reward).getStringOr("Geode", "").equals(moon ? "moonstone" : "reef")
          && ComponentWork.recovered(reward).getCompoundOrEmpty("Transform")
              .equals(route.volume.physical.layout.transform(n).save()), "One independent claim");
      p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
      if (j == 0) {
        StudyComponentTests.afterClaim(h, be, stack, n);
        check(h, be.volume().claimed(n) && be.volume().score(1 - n) == 100
            && be.volume().findAt(be.target(click)) < 0, "No claimed geometry or cross-damage");
        reject(h, be, tag -> tag.getListOrEmpty("Finds").getCompoundOrEmpty(n)
            .putBoolean("Claimed", false));
        surface(h, be.volume());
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
        creativePick(h, be, template);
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
