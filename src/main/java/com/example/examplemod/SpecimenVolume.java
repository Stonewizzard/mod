package com.example.examplemod;

import java.util.BitSet;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.core.Direction;

/**
 * Immutable view of the excavation between strokes. Use at() and adjacent() for a live study.
 * cell() and step() address the fixed-scale mineral patterns used by regional challenges.
 */
public final class SpecimenVolume {
  static final int BRUSH_RADIUS = 4;

  public enum Crust {
    STANDARD,
    BADLANDS
  }

  public enum Deposit {
    PLAIN,
    ERODED,
    DESERT,
    WOODED,
    SALT(RegionalChallenge.SALT),
    SHALE(RegionalChallenge.SHALE),
    MICA(RegionalChallenge.MICA),
    FAULTED(RegionalChallenge.FAULTED),
    FROSTBOUND(RegionalChallenge.FROSTBOUND),
    RIVERBED(RegionalChallenge.RIVERBED),
    AMBER(RegionalChallenge.AMBER),
    BASALT(RegionalChallenge.BASALT),
    CINDER(RegionalChallenge.CINDER),
    WHISPERING(RegionalChallenge.WHISPERING),
    BROOD(RegionalChallenge.BROOD),
    MIRROR(RegionalChallenge.MIRROR),
    ORBIT(RegionalChallenge.ORBIT),
    VOID(RegionalChallenge.VOID),
    STARFALL(RegionalChallenge.STARFALL),
    REEDED(RegionalChallenge.REEDED),
    CORAL(RegionalChallenge.CORAL),
    HONEYCOMB(RegionalChallenge.HONEYCOMB),
    TUFA(RegionalChallenge.TUFA),
    DRIPSTONE(RegionalChallenge.DRIPSTONE),
    BOG(RegionalChallenge.BOG),
    PETRIFIED(RegionalChallenge.PETRIFIED),
    FULGURITE(RegionalChallenge.FULGURITE),
    LODESTONE(RegionalChallenge.LODESTONE),
    MYCELIAL(RegionalChallenge.MYCELIAL);

    public final RegionalChallenge challenge;

    Deposit() {
      this(null);
    }

    Deposit(RegionalChallenge challenge) {
      this.challenge = challenge;
    }

    static Deposit fromName(String name) {
      for (var deposit : values()) if (deposit.name().equals(name)) return deposit;
      return PLAIN;
    }
  }

  public enum Pose {
    CORE,
    FLAT,
    UPRIGHT,
    DIAGONAL
  }

  public enum Material {
    AIR,
    ROCK,
    DUST,
    BRONZE,
    GOLD,
    CRYSTAL,
    STEEL,
    PATINA,
    VERDIGRIS,
    DRIFT,
    ROOT,
    BRAID;

    public boolean relic() {
      return this != AIR && this != ROCK && this != BRAID && !brushable();
    }

    public boolean brushable() {
      return this == DUST || this == DRIFT || this == ROOT;
    }
  }

  public enum Tool {
    NONE,
    DRILL,
    BRUSH,
    HAMMER,
    LENS;

    public static Tool of(int role) {
      return switch (role) {
        case 1 -> DRILL;
        case 2 -> BRUSH;
        case 3 -> HAMMER;
        case 4 -> LENS;
        default -> NONE;
      };
    }
  }

  public static final int SIZE = 16, CELLS = SIZE * SIZE * SIZE;
  public static final int OUTSIDE = -1;
  private static final Direction[] SIDES = Direction.values();

  // Layouts are shared. Each individual study stores its own cuts against its sealed layout.
  private record Layout(Material[] cells, BitSet cover, BitSet braid) {}

  private static final EnumMap<Crust, EnumMap<Pose, Layout>> LAYOUTS = new EnumMap<>(Crust.class);

  private static final EnumMap<Deposit, EnumMap<Pose, Layout>> REGIONS =
      new EnumMap<>(Deposit.class);

  static {
    for (var crust : Crust.values()) {
      var poses = new EnumMap<Pose, Layout>(Pose.class);
      for (var pose : Pose.values()) poses.put(pose, layout(crust, pose, Deposit.PLAIN));
      LAYOUTS.put(crust, poses);
    }
    for (var deposit : Deposit.values()) {
      if (deposit == Deposit.PLAIN) continue;
      var poses = new EnumMap<Pose, Layout>(Pose.class);
      for (var pose : Pose.values())
        if (pose != Pose.CORE) poses.put(pose, layout(Crust.BADLANDS, pose, deposit));
      REGIONS.put(deposit, poses);
    }
  }

  public static int cell(int x, int y, int z) {
    if (x < 0 || x >= SIZE || y < 0 || y >= SIZE || z < 0 || z >= SIZE) return OUTSIDE;
    return x | y << 4 | z << 8;
  }

  // Keep the original 4096 bit addresses intact. Extended rows occupy consecutive 256-bit slabs.
  static int gridCell(int x, int y, int z) {
    if (y < SIZE) return cell(x, y, z);
    if (x < 0 || x >= SIZE || y >= SIZE + GeodeLayers.MAX || z < 0 || z >= SIZE) return OUTSIDE;
    return CELLS + ((y - SIZE) << 8) + (z << 4) + x;
  }

  public static int x(int i) {
    return i < CELLS ? i & 15 : StudyGrid.x(i);
  }

  public static int y(int i) {
    return i < CELLS ? i >> 4 & 15 : StudyGrid.y(i);
  }

  public static int z(int i) {
    return i < CELLS ? i >> 8 & 15 : StudyGrid.z(i);
  }

  public static int step(int i, Direction d) {
    return i == OUTSIDE
        ? OUTSIDE
        : cell(x(i) + d.getStepX(), y(i) + d.getStepY(), z(i) + d.getStepZ());
  }

  private static Layout layout(Crust crust, Pose pose, Deposit deposit) {
    var cells = new Material[CELLS];
    var cover = new BitSet(CELLS);
    var braid = new BitSet();
    for (int i = 0; i < CELLS; i++)
      cells[i] =
          pose == Pose.CORE
              ? sample(x(i), y(i), z(i), crust)
              : SpecimenTipShape.sample(x(i), y(i), z(i), crust, pose);
    for (int i = 0; i < CELLS; i++)
      if (cells[i] == Material.ROCK) {
        cover.set(i);
        for (var d : SIDES) {
          int neighbor = step(i, d);
          if (neighbor != OUTSIDE && cells[neighbor].relic()) {
            cells[i] = Material.DUST;
            break;
          }
        }
      }
    if (deposit != Deposit.PLAIN) {
      for (int i = 0; i < CELLS; i++) {
        if (cells[i] != Material.ROCK) continue;
        cells[i] = RegionalCover.sample(deposit, x(i), y(i), z(i));
        if (cells[i] == Material.AIR) cover.clear(i);
        if (cells[i] == Material.BRAID) braid.set(i);
      }
    }
    return new Layout(cells, cover, braid);
  }

  // A freestanding resonant core in a stepped socket. Keep the foot on the ground, including
  // when the last grain is brushed away. Horizontal slices can be cleared without digging below.
  private static Material sample(int x, int y, int z, Crust crust) {
    int a = Math.max(7 - x, x - 8), b = Math.max(7 - z, z - 8);
    int r = Math.max(a, b), diagonal = a + b;
    if (y <= 1 && r <= 4 && diagonal <= 6) return y == 0 ? Material.BRONZE : Material.GOLD;
    if (y == 2 && r <= 3 && diagonal <= 5) return Material.BRONZE;
    if (y >= 3 && y <= 12) {
      int radius =
          switch (y) {
            case 3, 10 -> 2;
            case 11 -> 1;
            case 12 -> 0;
            default -> 3;
          };
      if (r <= radius && diagonal <= radius + radius / 2) {
        if (y == 3 || y == 4 + Math.min(a, b)) return Material.GOLD;
        if (y < 4 + Math.min(a, b)) return Material.BRONZE;
        return Material.CRYSTAL;
      }
    }
    if (crust == Crust.BADLANDS) {
      // Broad shoulders and a full foot. Preserve a small chamfer on the upper rim.
      int bevel = y == 15 ? 1 : 0;
      return r > 7 - bevel || diagonal > 13 - bevel * 2 ? Material.AIR : Material.ROCK;
    }
    int bevel = Math.max(0, y - 13) + (y == 0 ? 1 : 0);
    if (r > 7 - bevel || diagonal > 12 - bevel * 2) return Material.AIR;
    return Material.ROCK;
  }

  private final StudyGrid grid;
  final PhysicalStudy physical;
  private final Crust crust;
  private final Pose pose;
  private final Deposit deposit;
  private final boolean braided;
  private final Layout layout;
  private final GeodeLayers layers;
  private final int active, sequence;
  private final BitSet removed;
  private final int damage;
  // Strike order cannot be reconstructed from the union of the three star cuts.
  private final Direction arrival;

  public Direction arrival() {
    return arrival;
  }
  private final boolean hardened;

  public SpecimenVolume() {
    this(new byte[0], 0, false);
  }

  public SpecimenVolume(byte[] cuts, int damage, boolean hardened) {
    this(cuts, damage, hardened, Crust.STANDARD);
  }

  public SpecimenVolume(byte[] cuts, int damage, boolean hardened, Crust crust) {
    this(cuts, damage, hardened, crust, Pose.CORE);
  }

  public SpecimenVolume(byte[] cuts, int damage, boolean hardened, Crust crust, Pose pose) {
    this(cuts, damage, hardened, crust, pose, Deposit.PLAIN, false);
  }

  SpecimenVolume(byte[] cuts, int damage, boolean hardened, Crust crust, Pose pose,
      Deposit deposit, boolean released) {
    this(cuts, damage, hardened, crust, pose, deposit, released, List.of());
  }

  SpecimenVolume(byte[] cuts, int damage, boolean hardened, Crust crust, Pose pose,
      Deposit deposit, boolean released, List<GeodeShell> shells) {
    this(cuts, damage, hardened, crust, pose, deposit, released, shells, null);
  }

  SpecimenVolume(byte[] cuts, int damage, boolean hardened, Crust crust, Pose pose,
      Deposit deposit, boolean released, List<GeodeShell> shells, Direction side) {
    this.physical = null;
    this.crust = crust;
    this.pose = pose;
    this.deposit = crust == Crust.BADLANDS && pose != Pose.CORE ? deposit : Deposit.PLAIN;
    this.braided = this.deposit == Deposit.WOODED && !released;
    this.layout = (this.deposit == Deposit.PLAIN ? LAYOUTS.get(crust) : REGIONS.get(this.deposit)).get(pose);
    this.layers = shells.isEmpty() || pose == Pose.CORE || crust != Crust.BADLANDS || hardened
        ? null : new GeodeLayers(List.copyOf(shells), layout.cells());
    grid = new StudyGrid(SIZE, SIZE + shells().size());
    this.removed = cuts.length <= limit() / 8 ? BitSet.valueOf(cuts) : new BitSet();
    if (layers != null) {
      var cover = (BitSet) layout.cover().clone();
      layers.addCover(cover);
      removed.and(cover);
    } else removed.and(layout.cover());
    active = layers == null ? -1 : layers.active(removed);
    sequence = layers == null ? -1 : layers.sequence(active, removed);
    if (braided) removed.andNot(layout.braid());
    this.damage = Math.clamp(damage, 0, 100);
    this.hardened = hardened;
    arrival = this.deposit == Deposit.STARFALL && !layerActive() && !hardened
        && !removed.get(cell(8, 12, 8)) ? starArrival(side) : null;
  }

  SpecimenVolume redirectStarfall(Direction side) {
    if (side == arrival || (side != Direction.NORTH && side != Direction.WEST && side != Direction.EAST)
        || !RegionalChallenge.STARFALL.ready(this)) return this;
    return new SpecimenVolume(cuts(), damage, hardened, crust, pose, deposit, false, shells(), side);
  }

  private Direction starArrival(Direction saved) {
    boolean north = removed.get(cell(8, 15, 4));
    boolean west = removed.get(cell(4, 15, 11));
    boolean east = removed.get(cell(11, 15, 11));
    // A single cut also identifies the first strike in a legacy study. With two
    // or more, keep only a witnessed choice and let the player resolve ambiguity.
    if (north && (saved == Direction.NORTH || !west && !east)) return Direction.NORTH;
    if (west && (saved == Direction.WEST || !north && !east)) return Direction.WEST;
    if (east && (saved == Direction.EAST || !north && !west)) return Direction.EAST;
    return null;
  }

  SpecimenVolume(PhysicalStudy study, BitSet removed) {
    arrival = null;
    physical = study;
    grid = study.layout.bed.grid;
    layout = null;
    layers = null;
    boolean core = study.layout.bed instanceof CoreFormation;
    crust = core ? Crust.STANDARD : Crust.BADLANDS;
    deposit = study.layout.bed.deposit;
    pose = core ? Pose.CORE : Pose.FLAT;
    hardened = core && study.layout.bed.stage(removed)>0;
    this.removed = removed;
    damage = 100 - study.condition();
    int stage = study.layout.bed.stage(removed);
    braided = deposit == Deposit.WOODED && study.layout.bed instanceof OutcropFormation && stage > 0;
    active = stage == 0 ? -1 : stage;
    sequence = -1;
  }

  public int findCount() {
    return physical == null ? 1 : physical.size();
  }

  /** Index for exposed or buried artifact cells only. Stone and sand never reveal identity. */
  public int findAt(int i) {
    if (!material(i).relic()) return -1;
    return physical == null ? 0 : physical.layout.owner(i);
  }

  public int score(int index) {
    return physical == null ? condition() : physical.score(index);
  }

  public boolean claimed(int index) {
    return physical != null && physical.claimed(index);
  }

  public boolean ready(int index) {
    if (physical == null) return complete();
    return !layerActive() && !claimed(index) && grains(index) == 0;
  }

  int grains(int index) {
    return physical.grains(index, removed);
  }

  /**
   * Last-grain lens mode requires direct sight of a particular artifact and of each highlighted
   * grain on that face. A null result means ordinary lens mode. An empty mask means change sides.
   */
  public BitSet finishingSand(int hit, Direction side) {
    if (physical == null || layerActive()) return null;
    int n = findAt(hit);
    if (n < 0 || !visibleFrom(hit, side)) return null;
    int count = grains(n);
    if (count < 1 || count > 12) return null;
    var visible = physical.sand(n);
    visible.andNot(removed);
    for (int i = visible.nextSetBit(0); i >= 0; i = visible.nextSetBit(i + 1))
      if (!visibleFrom(i, side)) visible.clear(i);
    return visible;
  }

  SpecimenVolume claim(int index) {
    return ready(index) ? new SpecimenVolume(physical.claim(index), removed) : this;
  }

  List<GeodeShell> shells() {
    if (physical != null) return physical.layout.bed.layers;
    return layers == null ? List.of() : layers.shells;
  }

  boolean layerActive() {
    return active >= 0;
  }

  GeodeShell activeShell() {
    if (physical != null) return physical.layout.bed.shell(active);
    return layerActive() ? layers.shells.get(active) : null;
  }

  String layerHint() {
    if (physical != null) return physical.layout.bed.hint(active);
    return layers.hint(this, active);
  }

  /** Only for an exposed physical tip surface, in unscaled study-pixel coordinates. */
  public int embeddedColor(int i, double x, double y, double z) {
    return physical == null || findAt(i) < 0 ? -1 : physical.layout.surface(i, x, y, z);
  }

  public float signalPhase(int i) {
    return physical != null && material(i) == Material.ROCK
        ? physical.layout.bed.phase(this, i, active) : -1;
  }

  public int risingFan(int i) {
    if (physical == null || active != 1 || !(physical.layout.bed instanceof ReefFormation)) return 0;
    int fan = physical.layout.bed.group(i);
    return fan <= 5 ? fan : 0;
  }

  public int layerColor(int i) {
    if (physical != null) return physical.layout.color(i, active, removed);
    if (!layerActive()) return -1;
    int n = layers.index(i);
    return n < 0 ? -1 : layers.color(this, n, i, n == active ? sequence : -1);
  }

  public int width() {
    return grid.width();
  }

  public int height() {
    return grid.height();
  }

  /** Only an original boundary, a vent, a claimed cast or a cut can meet air. Adjacent
   * candidates still need the usual per-face exposure test before they can be drawn. */
  public BitSet meshCandidates() {
    if (physical == null) {
      var all = new BitSet(limit());
      all.set(0, limit());
      return all;
    }
    var bed = physical.layout.bed;
    if (width() == SIZE || remaining() < cleared()) {
      var remaining = (BitSet) bed.rock.clone();
      remaining.andNot(removed);
      return remaining;
    }
    var candidates = bed.boundary();
    var openings = (BitSet) bed.rock.clone();
    openings.andNot(physical.layout.cover);
    openings.or(removed);
    for (int i = openings.nextSetBit(0); i >= 0; i = openings.nextSetBit(i + 1))
      for (var d : SIDES) {
        int j = adjacent(i, d);
        if (j >= 0) candidates.set(j);
      }
    candidates.andNot(removed);
    return candidates;
  }

  public int limit() {
    return grid.limit();
  }

  public int at(int x, int y, int z) {
    return grid.at(x, y, z);
  }

  public int adjacent(int i, Direction d) {
    return i == OUTSIDE ? OUTSIDE : at(
        x(i) + d.getStepX(), y(i) + d.getStepY(), z(i) + d.getStepZ());
  }

  private int total() {
    if (physical != null) return physical.layout.cover.cardinality();
    return layout.cover().cardinality() + (layers == null ? 0 : layers.count());
  }

  public byte[] cuts() {
    return removed.toByteArray();
  }

  public int condition() {
    return 100 - damage;
  }

  public int cleared() {
    return removed.cardinality();
  }

  public int percent() {
    return 100 * cleared() / total();
  }

  public int remaining() {
    return total() - cleared();
  }

  public boolean finishing() {
    return physical == null && !complete() && percent() >= 95;
  }

  public boolean complete() {
    return remaining() == 0;
  }

  public boolean hardened() {
    return hardened;
  }

  public Material material(int i) {
    if (i < 0 || i >= limit() || removed.get(i)) return Material.AIR;
    if (physical != null) return physical.material(i, layerActive());
    if (layerActive() && i < limit() && layers.index(i) >= 0) return Material.ROCK;
    if (i >= CELLS) return Material.AIR;
    var material = layout.cells()[i];
    return material == Material.BRAID && !braided ? Material.ROCK : material;
  }

  public Deposit deposit() {
    return deposit;
  }

  public boolean braided() {
    return braided;
  }

  /** Leave a four-by-three mouth opening on the north face. */
  public boolean pullReady() {
    if (physical != null) return braided && active == 2;
    if (layerActive() || !braided || hardened) return false;
    for (int x = 6; x <= 9; x++)
      for (int y = 8; y <= 10; y++)
        if (material(cell(x, y, 0)) != Material.AIR) return false;
    return true;
  }

  SpecimenVolume loosen() {
    return loosen(Direction.NORTH);
  }

  /** Peel off the root web, crown and a tapered wedge at the animal's point of contact.
   * Stop each row at the protective dust, even when the find is close to the surface. */
  SpecimenVolume loosen(Direction side) {
    if (!pullReady()) return this;
    if (physical != null) {
      var pulled = (BitSet) removed.clone();
      var bed = physical.layout.bed;
      pulled.or(bed.parts[2]);
      var open = new SpecimenVolume(physical, pulled);
      for (int u = 0; u < width(); u++)
        for (int y = 0; y < height(); y++) {
          int reach = 7 - (Math.abs(u - width()/2) + Math.abs(y - 8)) / 2;
          if (reach <= 0) continue;
          int i = switch (side) {
            case EAST -> at(width()-1,y,u);
            case WEST -> at(0,y,u);
            case SOUTH -> at(u,y,width()-1);
            default -> at(u,y,0);
          };
          while (i >= 0 && open.material(i) == Material.AIR) i = adjacent(i, side.getOpposite());
          while (reach-- > 0 && open.material(i) == Material.ROCK) {
            pulled.set(i);
            i = adjacent(i,side.getOpposite());
          }
        }
      return new SpecimenVolume(physical,pulled);
    }
    var next = (BitSet) removed.clone();
    for (int i = 0; i < CELLS; i++) {
      if (material(i) == Material.ROOT || material(i) == Material.BRAID) next.set(i);
    }
    for (int u = 0; u < SIZE; u++) {
      for (int v = 0; v < SIZE; v++) {
        int top = ((u / 3 + v / 4) % 3) + 1;
        peel(next, cell(u, 15, v), Direction.DOWN, top);
        int across = Math.abs(2 * u - 15) / 2;
        int reach = 7 - (across + Math.abs(v - 10)) / 2;
        int start = switch (side) {
          case EAST -> cell(15, v, u);
          case WEST -> cell(0, v, u);
          case SOUTH -> cell(u, v, 15);
          default -> cell(u, v, 0);
        };
        peel(next, start, side.getOpposite(), reach);
      }
    }
    return withCuts(next, 0, true);
  }

  private void peel(BitSet next, int i, Direction inward, int depth) {
    for (int n = 0; n < depth; n++, i = step(i, inward)) {
      if (next.get(i)) continue;
      if (material(i) != Material.ROCK) break;
      next.set(i);
    }
  }

  public Pose pose() {
    return pose;
  }

  public Crust crust() {
    return crust;
  }

  /** The drill, renderer and particles all follow this same boundary. */
  public boolean compacted(int i) {
    if (physical != null && !layerActive() && material(i) == Material.ROCK) {
      var ground = physical.layout.bed instanceof RolledFormation roll ? roll.base : physical.layout.bed;
      if (ground instanceof OutcropFormation bed) return bed.compacted(i);
      if (pose==Pose.CORE) return false;
      if (deposit == Deposit.PLAIN)
        return x(i) < 3 || z(i) < 3 || x(i) >= width()-3 || z(i) >= width()-3 || y(i) >= height()-2;
    }
    if (physical != null) return physical.layout.bed instanceof CalderaFormation basin
        && !layerActive() && material(i) == Material.ROCK && !basin.lane(x(i), z(i));
    if (layerActive() && layers.index(i) >= 0) return false;
    if (crust != Crust.BADLANDS || material(i) != Material.ROCK) return false;
    if (deposit.challenge != null) return false;
    if (deposit == Deposit.DESERT) return false;
    if (deposit == Deposit.ERODED) return !RegionalCover.lane(x(i), z(i));
    if (deposit == Deposit.WOODED && (y(i) == 5 || y(i) == 11)) return true;
    return x(i) < 3 || x(i) >= 13 || z(i) < 3 || z(i) >= 13 || y(i) >= 14;
  }

  public boolean exposed(int i, Direction face) {
    return material(i) != Material.AIR && material(adjacent(i, face)) == Material.AIR;
  }

  /** Depth in pixels from the picked surface to the first inclusion along this face normal. */
  public int depth(int i, Direction face) {
    for (int n = 0; i != OUTSIDE; n++, i = adjacent(i, face.getOpposite()))
      if (material(i).relic()) return n;
    return -1;
  }

  /** Read-only face query for the imager. A held brush can follow grit around a relic. */
  public boolean brushTarget(int i, Direction face) {
    if (hardened || !exposed(i, face)) return false;
    if (physical != null) {
      if (layerActive()) return physical.layout.bed.brushTarget(active, i)
          && preview(i, face, Tool.BRUSH).changes();
      return material(i).brushable() || material(i) == Material.ROCK && physical.layout.bed.brushStone(i)
          || material(i).relic() && ordinary(i, face, Tool.BRUSH).changes();
    }
    if (layerActive()) return layers.accepts(this, active, sequence, i, Tool.BRUSH);
    var at = material(i);
    return at.brushable() || (at.relic() || at == Material.ROCK && deposit.challenge != null)
        && preview(i, face, Tool.BRUSH).changes();
  }

  /** A preview and a server stroke use the same calculation, always against the current volume. */
  public record Stroke(BitSet cells, int damage, int riskMask) {
    public Stroke(BitSet cells, int damage) {
      this(cells, damage, damage == 0 ? 0 : 1);
    }

    public boolean changes() {
      return !cells.isEmpty();
    }
  }

  public Stroke preview(int hit, Direction face, Tool tool) {
    if (hardened || !exposed(hit, face)) return new Stroke(new BitSet(), 0);
    if (physical != null)
      return layerActive() ? physical.layout.bed.preview(active, removed, hit, face, tool)
          : physical.layout.bed.excavate(this, hit, face, tool);
    if (layerActive()) return layers.preview(this, active, sequence, hit, tool);
    var challenge = deposit.challenge;
    if (challenge != null && material(hit) == Material.ROCK)
      return challenge.preview(this, hit, face, tool);
    return ordinary(hit, face, tool);
  }

  // Called once for each point of contact, including paired faces of End deposits.
  Stroke ordinary(int hit, Direction face, Tool tool) {
    var cuts = new BitSet(CELLS);
    var at = material(hit);
    boolean drill = tool == Tool.DRILL;
    int risk = 0;
    if ((drill || tool == Tool.HAMMER) && at == Material.ROCK) {
      // The bit bores a narrow square. The hammer spreads over the face, transmitting
      // shock to nearby exposed sand or relic, but never through intact cover.
      int radius = drill ? 1 : 4;
      for (int u = -radius; u <= radius; u++)
        for (int v = -radius; v <= radius; v++) {
          int d = u * u + v * v;
          if (d > 20) continue;
          int i =
              switch (face.getAxis()) {
                case X -> at(x(hit), y(hit) + u, z(hit) + v);
                case Y -> at(x(hit) + u, y(hit), z(hit) + v);
                case Z -> at(x(hit) + u, y(hit) + v, z(hit));
              };
          if (i == OUTSIDE) continue;
          int reach = drill ? 2 : d <= 5 ? 4 : d <= 13 ? 3 : 2;
          // Account for the uneven silhouette left by earlier strokes.
          if (u != 0 || v != 0) while (adjacent(i, face) != OUTSIDE) i = adjacent(i, face);
          while (i != OUTSIDE && material(i) == Material.AIR) i = adjacent(i, face.getOpposite());
          if (i == OUTSIDE) continue;
          int gap =
              (x(hit) - x(i)) * face.getStepX()
                  + (y(hit) - y(i)) * face.getStepY()
                  + (z(hit) - z(i)) * face.getStepZ();
          if (Math.abs(gap) > reach) continue;
          if (!drill && d <= 9 && Math.abs(gap) <= 2
              && (material(i) == Material.DUST || material(i).relic()))
            risk |= physical == null ? 1 : 1 << physical.layout.owner(i);
          int depth = drill ? 10 : reach;
          for (int n = 0;
              n < depth && material(i) == Material.ROCK;
              n++, i = adjacent(i, face.getOpposite())) {
            // A patch that needs brushing stops this column, including side columns
            // of a wider stroke. Never bore through it to the dark rock behind.
            if (physical != null ? physical.layout.bed.brushStone(i)
                : deposit.challenge != null && deposit.challenge.brushOnly(i)) break;
            // Chip only the surface of a compacted column. A bore from soft stone
            // stops at the far crust, so the player can see when to switch tools.
            if (drill && compacted(i)) {
              if (n == 0) cuts.set(i);
              break;
            }
            cuts.set(i);
          }
        }
    } else if ((tool == Tool.BRUSH && (at.brushable() || at.relic()))
        || (tool == Tool.HAMMER && at == Material.DUST)) {
      // Brushing any runner tugs the loose mat away from the knot. Preview the same cuts.
      if (braided && at == Material.ROOT && tool == Tool.BRUSH) {
        for (int x = 6; x <= 9; x++)
          for (int y = 8; y <= 10; y++) {
            int root = cell(x, y, 0);
            if (material(root) == Material.ROOT) cuts.set(root);
          }
      }
      // Follow exposed grains around a curved edge. Never sweep through solid stone.
      boolean hammer = tool == Tool.HAMMER;
      int radius = tool == Tool.BRUSH ? BRUSH_RADIUS : 1;
      for (int dx = -radius; dx <= radius; dx++)
        for (int dy = -radius; dy <= radius; dy++)
          for (int dz = -radius; dz <= radius; dz++) {
            if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
            int i = at(x(hit) + dx, y(hit) + dy, z(hit) + dz);
            if (!material(i).brushable() || (hammer && material(i) != Material.DUST)) continue;
            // Limit the sweep to the picked side. The tip is only two pixels wide, so a
            // distance check alone would also brush the hidden back of the crystal.
            if (i == hit || visibleFrom(i, face)) {
              cuts.set(i);
              if (hammer) risk |= physical == null ? 1 : 1 << physical.layout.owner(i);
            }
          }
    }
    return cuts.isEmpty() ? new Stroke(cuts, 0) : new Stroke(cuts, risk != 0 ? 4 : 0, risk);
  }

  public boolean visibleFrom(int i, Direction face) {
    if (!exposed(i, face)) return false;
    for (int j = adjacent(i, face); j != OUTSIDE; j = adjacent(j, face))
      if (material(j) != Material.AIR) return false;
    return true;
  }

  public SpecimenVolume work(int hit, Direction face, Tool tool) {
    var stroke = preview(hit, face, tool);
    if (!stroke.changes()) return this;
    var next = (BitSet) removed.clone();
    next.or(stroke.cells());
    if (physical != null) return new SpecimenVolume(physical.work(hit, stroke), next);
    return withCuts(next, stroke.damage(), !braided);
  }

  SpecimenVolume withCuts(BitSet next, int penalty, boolean released) {
    return new SpecimenVolume(next.toByteArray(), damage + penalty, hardened,
        crust, pose, deposit, released, shells(), arrival);
  }
}
