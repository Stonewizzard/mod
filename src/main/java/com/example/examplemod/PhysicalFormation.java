package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

/** One immutable, block-sized or multi-section mineral bed shared by all placements of that shape. */
abstract class PhysicalFormation {
  final StudyGrid grid;
  final BitSet rock = new BitSet();
  final String kind;
  final int span;
  final Deposit deposit;
  final List<GeodeShell> layers;
  final byte[] group;
  final int[] tint;
  final BitSet[] parts;
  final BitSet keys = new BitSet();
  private BitSet boundary;

  PhysicalFormation(String kind, int span, int groups, Deposit deposit, List<GeodeShell> layers) {
    this(kind, span, span, groups, deposit, layers);
  }

  PhysicalFormation(String kind, int span, int high, int groups, Deposit deposit, List<GeodeShell> layers) {
    this.kind = kind;
    this.span = span;
    this.deposit = deposit;
    this.layers = layers;
    grid = new StudyGrid(span * SIZE, high * SIZE);
    group = new byte[grid.limit()];
    tint = new int[grid.limit()];
    parts = new BitSet[groups];
    for (int j = 1; j < groups; j++) parts[j] = new BitSet();
  }

  static PhysicalFormation of(String kind, int span) {
    return switch (kind) {
      case "reef" -> ReefFormation.size(span);
      case "moonstone" -> MoonstoneFormation.size(span);
      case "stormglass" -> span == 1 ? StormglassFormation.TALL : null;
      default -> null;
    };
  }

  static PhysicalFormation fromSeal(CompoundTag origin, int span) {
    var data = origin.getCompoundOrEmpty(SpecimenBlockEntity.KEY);
    String recipe = data.getStringOr("Layers", "") + "/" + data.getStringOr("Deposit", "");
    if (LayeredGeode.REEF.recipe.equals(recipe)) return ReefFormation.size(span);
    if (LayeredGeode.MOONSTONE.recipe.equals(recipe)) return MoonstoneFormation.size(span);
    if (span == 1 && GeodeItem.tall(origin)) return StormglassFormation.TALL;
    return null;
  }

  // A sealed formation starts with the same outer surface on every specimen. Its color,
  // ownership and collision remain live lookups. Compute only the candidate cells once.
  final synchronized BitSet boundary() {
    if (boundary == null) {
      var directions = Direction.values();
      boundary = new BitSet(grid.limit());
      for (int i = rock.nextSetBit(0); i >= 0; i = rock.nextSetBit(i + 1))
        for (var d : directions) {
          int j = grid.at(x(i) + d.getStepX(), y(i) + d.getStepY(), z(i) + d.getStepZ());
          if (j < 0 || !rock.get(j)) {
            boundary.set(i);
            break;
          }
        }
    }
    return (BitSet) boundary.clone();
  }

  final int surface(int x, int z) {
    for (int y = grid.height() - 1; y >= 0; y--) {
      int i = grid.at(x, y, z);
      if (i >= 0 && rock.get(i)) return y + 1;
    }
    return 0;
  }

  final void put(int x, int y, int z, int part, boolean key, int color) {
    int i = grid.at(x, y, z);
    if (i < 0 || rock.get(i) && group[i] != part) return;
    rock.set(i);
    group[i] = (byte) part;
    if (part != 0) parts[part].set(i);
    if (key) keys.set(i);
    tint[i] = color;
  }

  final int group(int i) {
    return group[i];
  }

  /** Animation phase of a currently usable mineral signal. Negative hides the glow. */
  float phase(SpecimenVolume v, int i, int stage) {
    return -1;
  }

  Material material(int i) {
    return Material.ROCK;
  }

  abstract int color(int i, int stage, BitSet removed);

  abstract int stage(BitSet removed);

  abstract boolean valid(BitSet removed);

  abstract GeodeShell shell(int stage);

  abstract String hint(int stage);

  abstract boolean brushTarget(int stage, int i);

  abstract Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool);

  Stroke excavate(SpecimenVolume v, int hit, Direction face, Tool tool) {
    return v.ordinary(hit, face, tool);
  }
}
