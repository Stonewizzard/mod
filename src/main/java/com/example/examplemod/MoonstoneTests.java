package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static net.minecraft.core.Direction.UP;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;

/** Three real Starfall casts, then normal-size tools with visible quarter-turn echoes. */
final class MoonstoneTests {
  private static final int[][] ORDERS = {
    {1, 2, 3}, {1, 3, 2}, {2, 1, 3}, {2, 3, 1}, {3, 1, 2}, {3, 2, 1}
  };

  static void run(GameTestHelper h) {
    for (int span = 1; span <= 3; span++) {
      var bed = MoonstoneFormation.size(span);
      for (int seed = -8; seed <= 8; seed++) {
        var item = GeodeItem.sized(RegionalStudies.layered(seed, LayeredGeode.MOONSTONE.recipe), span);
        var v = PhysicalStudy.fresh(item);
        check(h, v != null && v.width() == span * SIZE && v.findCount() == (span == 3 ? 2 : 1)
            && v.shells().equals(List.of(GeodeShell.STARFALL)) && v.deposit() == Deposit.ORBIT,
            "The Moonstone keeps Starfall over Orbit");
        PhysicalGeodeTests.connected(h, v);
        for (int star : ORDERS[Math.floorMod(seed, ORDERS.length)]) {
          int hit = OUTSIDE;
          for (int i = bed.parts[star].nextSetBit(0); i >= 0; i = bed.parts[star].nextSetBit(i + 1))
            if (v.visibleFrom(i, UP)) {
              hit = i;
              break;
            }
          check(h, hit != OUTSIDE && v.activeShell() == GeodeShell.STARFALL && v.signalPhase(hit) >= 0
              && !v.preview(hit, UP, Tool.DRILL).changes() && !v.brushTarget(hit, UP)
              && v.preview(hit, UP, Tool.HAMMER).cells().equals(bed.parts[star]),
              "Each bright star is visible and lifts on one hammer strike");
          v = v.work(hit, UP, Tool.HAMMER);
          SpecimenBlockEntity.write(item, v);
          var copy = SpecimenBlockEntity.read(item);
          check(h, copy.physical != null && copy.physical.layout.bed == bed
              && BitSet.valueOf(copy.cuts()).equals(BitSet.valueOf(v.cuts()))
              && copy.physical.layout.transform(0).equals(v.physical.layout.transform(0))
              && copy.score(0) == 100, "Starfall accepts every order through a reload");
          v = copy;
        }
        check(h, !v.layerActive(), "All three stars release the crown");
        if (span == 3) {
          var point = PhysicalGeodeRoute.moonstone(v);
          check(h, point != null, "The four simultaneously lit contacts must have one safe shared preview");
          var hammer = v.preview(point.cell(), point.side(), point.tool());
          int near = point.cell();
          for (int quarter = 0; quarter < 4; quarter++) {
            check(h, hammer.cells().get(near) && v.visibleFrom(near, UP)
                && Math.abs(v.signalPhase(near) - v.signalPhase(point.cell())) < .0001,
                "Each illuminated sector is a genuine hammer contact");
            near = v.at(v.width() - 1 - z(near), y(near), x(near));
          }
          int lost = v.at(v.width() - 1 - z(near), y(near), x(near));
          var missing = BitSet.valueOf(v.cuts());
          missing.set(lost);
          var partial = new SpecimenVolume(v.physical, missing);
          check(h, partial.signalPhase(near) < 0
              && !partial.preview(near, UP, Tool.HAMMER).cells().get(lost),
              "Losing one partner stops the four-contact signal and its echo");
        }
        if (seed == 0) {
          crown(h, v);
          if (span == 3) remoteRisk(h, v);
        }
      }
    }
  }

  private static void crown(GameTestHelper h, SpecimenVolume v) {
    int pulses = 0;
    boolean repeated = false, local = false;
    for (int i = 0; i < v.limit(); i++) {
      if (v.material(i) != Material.ROCK) continue;
      if (!local && v.visibleFrom(i, Direction.NORTH)) {
        var side = v.ordinary(i, Direction.NORTH, Tool.HAMMER);
        check(h, side.equals(v.preview(i, Direction.NORTH, Tool.HAMMER)),
            "A side strike must stay local");
        local = true;
      }
      if (v.signalPhase(i) < 0 || !v.visibleFrom(i, UP)) continue;
      pulses++;
      if (repeated) continue;
      var localHit = v.ordinary(i, UP, Tool.HAMMER);
      var strike = v.preview(i, UP, Tool.HAMMER);
      if (strike.cells().cardinality() <= localHit.cells().cardinality()) continue;
      var after = v.work(i, UP, Tool.HAMMER);
      var actual = BitSet.valueOf(after.cuts());
      actual.xor(BitSet.valueOf(v.cuts()));
      check(h, actual.equals(strike.cells()), "The entire orbit must match the preview");
      repeated = true;
    }
    check(h, local && repeated && pulses > 4, "Visible pulsing terrace with a real four-way shock");
  }

  /** An isolated contact patch keeps the primary hit safe while a remote echo reaches sand. */
  private static void remoteRisk(GameTestHelper h, SpecimenVolume v) {
    var bed = v.physical.layout;
    for (int grain = 0; grain < v.limit(); grain++) {
      if (v.material(grain) != Material.DUST || bed.owner(grain) != 0) continue;
      for (var d : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
        int remote = v.adjacent(grain, d);
        if (v.material(remote) != Material.ROCK) continue;
        var cuts = (BitSet) bed.cover.clone();
        cuts.clear(grain);
        int primary = remote;
        for (int n = 0; n < 4; n++) {
          if (v.material(primary) == Material.ROCK) cuts.clear(primary);
          primary = v.at(v.width() - 1 - z(primary), y(primary), x(primary));
        }
        primary = v.at(v.width() - 1 - z(remote), y(remote), x(remote));
        var patch = new SpecimenVolume(v.physical, cuts);
        if (patch.material(primary) != Material.ROCK || !patch.visibleFrom(primary, UP)
            || !patch.visibleFrom(remote, UP) || !patch.visibleFrom(grain, UP)) continue;
        var local = patch.ordinary(primary, UP, Tool.HAMMER);
        var shock = patch.preview(primary, UP, Tool.HAMMER);
        if (local.damage() != 0 || shock.riskMask() != 1 || shock.cells().cardinality() != 4) continue;
        var struck = patch.work(primary, UP, Tool.HAMMER);
        check(h, shock.damage() == 4 && struck.score(0) == 96 && struck.score(1) == 100,
            "Three echoes and the main hit still damage the threatened find only once");
        return;
      }
    }
    throw h.assertionException("Missing independent Orbit echo risk check");
  }

  private static void check(GameTestHelper h, boolean ok, String reason) {
    if (!ok) throw h.assertionException(reason);
  }

  private MoonstoneTests() {}
}
