package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/** Each removable feature has a single group, independent of the section boundaries.
 * Only the cut mask is persisted. It must represent a prefix of whole mineral stages. */
abstract class StratifiedFormation extends PhysicalFormation {
  record Stage(GeodeShell shell, Tool tool, int count, String hint) {}

  final Stage[] stages;
  final int[] start;
  final int[] level;
  final BitSet junctions = new BitSet();
  final int[] partner;

  StratifiedFormation(String kind, int span, Deposit deposit, List<GeodeShell> layers, Stage... stages) {
    super(kind, span, 1 + java.util.Arrays.stream(stages).mapToInt(Stage::count).sum(), deposit, layers);
    this.stages = stages;
    start = new int[stages.length + 2];
    level = new int[parts.length];
    partner = new int[parts.length];
    int g = 1;
    for (int n = 1; n <= stages.length; n++) {
      start[n] = g;
      for (int k = 0; k < stages[n - 1].count; k++) level[g++] = n;
    }
    start[stages.length + 1] = g;
  }

  final void join(int a, int b) {
    partner[a] = b;
    partner[b] = a;
  }

  final void checkKeys() {
    for (int g = 1; g < parts.length; g++)
      if (!parts[g].intersects(keys)) throw new IllegalStateException(kind + " " + span + " missing key " + g);
  }

  final boolean gone(BitSet removed, int g) {
    return removed.get(parts[g].nextSetBit(0));
  }

  @Override
  int stage(BitSet removed) {
    for (int g = 1; g < parts.length; g++) if (!gone(removed, g)) return level[g];
    return 0;
  }

  @Override
  boolean valid(BitSet removed) {
    int current = stage(removed);
    var cuts = (BitSet) removed.clone();
    for (int g = 1; g < parts.length; g++) {
      if (!cuts.intersects(parts[g])) continue;
      if (current > 0 && level[g] > current) return false;
      var left = (BitSet) parts[g].clone();
      left.andNot(cuts);
      if (!left.isEmpty()) return false;
      cuts.andNot(parts[g]);
    }
    return current == 0 || cuts.isEmpty();
  }

  @Override
  GeodeShell shell(int stage) {
    return stage > 0 ? stages[stage - 1].shell : null;
  }

  @Override
  String hint(int stage) {
    return stage > 0 ? stages[stage - 1].hint : "Drill the rock • Brush pale sand";
  }

  boolean target(int stage, int i) {
    return stage > 0 && keys.get(i) && level[group(i)] == stage;
  }

  @Override
  boolean brushTarget(int stage, int i) {
    return target(stage, i) && stages[stage - 1].tool == Tool.BRUSH;
  }

  @Override
  float phase(SpecimenVolume v, int i, int stage) {
    return target(stage, i) ? (float) (group(i) - start[stage]) / stages[stage - 1].count : -1;
  }

  @Override
  int color(int i, int stage, BitSet removed) {
    return tint[i];
  }

  @Override
  Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
    var cuts = new BitSet();
    if (target(stage, i) && stages[stage - 1].tool == tool) {
      int g = group(i), other = partner[g];
      cuts.or(parts[g]);
      if (other > 0 && junctions.get(i) && !gone(removed, other)) cuts.or(parts[other]);
    }
    return new Stroke(cuts, 0);
  }
}
