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
  private BitSet lined, buried;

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
      case "sandstone", "hardened" -> CoreFormation.of(kind.equals("hardened"),span);
      case "reef" -> ReefFormation.size(span);
      case "moonstone" -> MoonstoneFormation.size(span);
      case "stormglass" -> span == 1 ? StormglassFormation.TALL : null;
      default -> {
        var named = LayeredGeode.namedBed(kind);
        yield named == null ? OutcropFormation.named(kind, span) : named.bed(span);
      }
    };
  }

  static PhysicalFormation fromSeal(CompoundTag origin, int span) {
    var data = origin.getCompoundOrEmpty(SpecimenBlockEntity.KEY);
    if (origin.getBooleanOr(RolledFormation.MARKER,false)) return RolledFormation.load(data,span);
    if (!data.contains("Pose") && !data.contains("Crust") && !data.contains("Layers")
        && !data.contains("Deposit") && data.getIntOr("Version",0)==1)
      return CoreFormation.of(data.getBooleanOr("Hardened",false),span);
    if (data.getStringOr("Layers", "").isEmpty())
      return OutcropFormation.ofDeposit(data.getStringOr("Deposit", "PLAIN"), span);
    String recipe = data.getStringOr("Layers", "") + "/" + data.getStringOr("Deposit", "PLAIN");
    if (span == 1 && GeodeItem.tall(origin)) return StormglassFormation.TALL;
    var named = LayeredGeode.sculpted(recipe);
    if (named != null) return named.bed(span);
    if (LayeredGeode.REEF.recipe.equals(recipe)) return ReefFormation.size(span);
    if (LayeredGeode.MOONSTONE.recipe.equals(recipe)) return MoonstoneFormation.size(span);
    return null;
  }

  // Only the sculpted beds reach this point. The two ordinary, six-pixel-deep
  // terraces need their original shallow fits to keep the full-sized blade tilted.
  final boolean widePlacement() {
    return span > 1 || this instanceof RolledFormation || this instanceof StormglassFormation || this instanceof StratifiedFormation;
  }

  /** Peel one layer for protective sand and a second for stone. A tight fit can
   * use just the first layer, but must still leave the brushable dune intact. */
  final synchronized BitSet interior(boolean requireStone) {
    if (buried == null) {
      var cells = (BitSet) rock.clone();
      for (int i = cells.nextSetBit(0); i >= 0; i = cells.nextSetBit(i + 1))
        if (group(i) != 0 || material(i) != Material.ROCK) cells.clear(i);
      lined = peel(cells);
      buried = peel(lined);
    }
    return (BitSet) (requireStone ? buried : lined).clone();
  }

  private BitSet peel(BitSet outer) {
    var inner = (BitSet) outer.clone();
    var sides = Direction.values();
    for (int i = outer.nextSetBit(0); i >= 0; i = outer.nextSetBit(i + 1))
      for (var d : sides) {
        int j = grid.at(x(i) + d.getStepX(), y(i) + d.getStepY(), z(i) + d.getStepZ());
        if (j < 0 || !outer.get(j)) {
          inner.clear(i);
          break;
        }
      }
    return inner;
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

  private int quarter(int i) {
    return grid.at(grid.width() - 1 - z(i), y(i), x(i));
  }

  final float orbitPhase(SpecimenVolume v, int i) {
    if (!v.visibleFrom(i, Direction.UP)) return -1;
    // Stop announcing a full orbit as soon as any contact is covered or dug away.
    int other = i;
    for (int n = 0; n < 3; n++) {
      other = quarter(other);
      if (v.material(other) != Material.ROCK || !v.visibleFrom(other, Direction.UP)) return -1;
    }
    double center = .5 * (grid.width() - 1);
    // Fold the four quadrants together. Every quarter-turn partner shines at once.
    double angle = StrictMath.atan2(z(i) - center, x(i) - center);
    return (float) ((2 + 4 * angle / Math.TAU) % 1);
  }

  final Stroke orbitStrike(SpecimenVolume v, int hit, Direction face, Tool tool) {
    var cut = v.ordinary(hit, face, tool);
    if (tool != Tool.HAMMER || face != Direction.UP || v.material(hit) != Material.ROCK) return cut;
    int other = hit, risk = cut.riskMask(), damage = cut.damage();
    for (int n = 0; n < 3; n++) {
      other = quarter(other);
      if (v.material(other) != Material.ROCK || !v.visibleFrom(other, face)) continue;
      var echo = v.ordinary(other, face, tool);
      cut.cells().or(echo.cells());
      risk |= echo.riskMask();
      damage = Math.max(damage, echo.damage());
    }
    return new Stroke(cut.cells(), damage, risk);
  }

  final Stroke grainStrike(SpecimenVolume v, int i, Direction face, Tool tool) {
    boolean alongX = y(i) / 3 % 2 == 0;
    if (tool != Tool.DRILL || v.material(i) != Material.ROCK ||
        face.getAxis() != (alongX ? Direction.Axis.X : Direction.Axis.Z))
      return v.ordinary(i, face, tool);
    var cuts = new BitSet();
    for (int a = 0; a < 4; a++)
      for (int b = 0; b < 3; b++) {
        int row = y(i) / 3 * 3 + b;
        int j = alongX ? grid.at(x(i), row, z(i) / 4 * 4 + a) : grid.at(x(i) / 4 * 4 + a, row, z(i));
        if (j != i && !v.visibleFrom(j, face)) continue;
        while (v.material(j) == Material.ROCK) {
          cuts.set(j);
          j = v.adjacent(j, face.getOpposite());
        }
      }
    return new Stroke(cuts, 0);
  }

  Stroke excavate(SpecimenVolume v, int hit, Direction face, Tool tool) {
    return v.ordinary(hit, face, tool);
  }

  final Stroke shaleStrike(SpecimenVolume v, int i, Direction face, Tool tool) {
    int seam = y(i) + x(i) / 3;
    if (tool != Tool.HAMMER || seam % 3 != 0 || v.material(i) != Material.ROCK)
      return v.ordinary(i, face, tool);
    var cuts = new BitSet();
    for (int x = 0; x < grid.width(); x++)
      for (int z = 0; z < grid.width(); z++) {
        int j = grid.at(x, seam - x / 3, z);
        if (v.material(j) == Material.ROCK) cuts.set(j);
      }
    return new Stroke(cuts, 0);
  }

  boolean brushStone(int i) { return false; }

  final Stroke mirrorStrike(SpecimenVolume v, int i, Direction face, Tool tool) {
    var cut = v.ordinary(i, face, tool);
    if (tool != Tool.DRILL || v.material(i) != Material.ROCK) return cut;
    int end = grid.width() - 1;
    int other = switch (face.getAxis()) {
      case X -> grid.at(end - x(i), y(i), z(i));
      case Y -> grid.at(x(i), end - y(i), z(i));
      case Z -> grid.at(x(i), y(i), end - z(i));
    };
    var opposite = face.getOpposite();
    if (v.material(other) == Material.ROCK && v.visibleFrom(other, opposite))
      cut.cells().or(v.ordinary(other, opposite, tool).cells());
    return cut;
  }

  final Stroke saltStrike(SpecimenVolume v, int i, Direction face, Tool tool, BitSet salt) {
    if (v.material(i) != Material.ROCK || !salt.get(i)) return v.ordinary(i,face,tool);
    var cut = new BitSet();
    if (tool == Tool.BRUSH)
      for (int j = salt.nextSetBit(0); j >= 0; j = salt.nextSetBit(j+1))
        if (v.material(j) == Material.ROCK && (j == i || v.visibleFrom(j, face))) cut.set(j);
    return new Stroke(cut,0);
  }

  static boolean island(int i) {
    return (x(i) / 4 + y(i) / 4 + z(i) / 4) % 2 == 0;
  }

  final Stroke islandStrike(SpecimenVolume v, int i, Direction face, Tool tool) {
    if (v.material(i) != Material.ROCK || !island(i)) return v.ordinary(i,face,tool);
    var cut = new BitSet();
    if (tool == Tool.BRUSH)
      for (int x = x(i) / 4 * 4; x < x(i) / 4 * 4 + 4; x++)
        for (int y = y(i) / 4 * 4; y < y(i) / 4 * 4 + 4; y++)
          for (int z = z(i) / 4 * 4; z < z(i) / 4 * 4 + 4; z++) {
            int cell = grid.at(x,y,z);
            if (v.material(cell) == Material.ROCK) cut.set(cell);
          }
    return new Stroke(cut,0);
  }

  static boolean reed(int x, int z) {
    return (x % 4 == 1 || x % 4 == 2) && (z % 4 == 1 || z % 4 == 2);
  }

  final Stroke reedStrike(SpecimenVolume v, int i, Direction face, Tool tool) {
    if (tool != Tool.DRILL || face != Direction.UP || v.material(i) != Material.ROCK || !reed(x(i),z(i)))
      return v.ordinary(i,face,tool);
    var cut = new BitSet();
    for (int x = x(i)/4*4; x < x(i)/4*4 + 4; x++)
      for (int z = z(i)/4*4; z < z(i)/4*4 + 4; z++) {
        int j = grid.at(x,y(i),z);
        if (!v.visibleFrom(j,face)) continue;
        while (v.material(j) == Material.ROCK) {
          cut.set(j);
          j = v.adjacent(j, Direction.DOWN);
        }
      }
    return new Stroke(cut,0);
  }

  static boolean pore(int i) {
    return (x(i) % 5 / 2 == 1 ? 1 : 0) + (y(i) % 5 / 2 == 1 ? 1 : 0)
        + (z(i) % 5 / 2 == 1 ? 1 : 0) >= 2;
  }

  final Stroke poreStrike(SpecimenVolume v, int i, Direction face, Tool tool) {
    var cut = v.ordinary(i, face, tool);
    int hub = v.adjacent(i, face.getOpposite());
    if (tool == Tool.DRILL && v.material(i) == Material.ROCK && pore(i) && v.material(hub) == Material.ROCK)
      for (var side : Direction.values())
        for (int j = hub; v.material(j) == Material.ROCK; j = v.adjacent(j, side)) cut.cells().set(j);
    return cut;
  }

  final Stroke poleStrike(SpecimenVolume v, int i, Direction face, Tool tool) {
    var cut = v.ordinary(i, face, tool);
    if (tool != Tool.DRILL || face.getAxis() == Direction.Axis.X || v.material(i) != Material.ROCK) return cut;
    var turn = x(i) < 8 * span ? Direction.WEST : Direction.EAST;
    for (int a = -1; a <= 1; a++)
      for (int b = -1; b <= 1; b++) {
        int j = face.getAxis() == Direction.Axis.Y ? grid.at(x(i)+a,y(i),z(i)+b)
            : grid.at(x(i)+a,y(i)+b,z(i));
        if (j < 0 || !v.visibleFrom(j, face)) continue;
        for (int n = 0; n < 2 && v.material(j) == Material.ROCK; n++) j = v.adjacent(j, face.getOpposite());
        while (v.material(j) == Material.ROCK) {
          cut.cells().set(j);
          j = v.adjacent(j, turn);
        }
      }
    return cut;
  }
}
