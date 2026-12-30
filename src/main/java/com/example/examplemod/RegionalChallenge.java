package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/**
 * Geological rules for the experimental shells. Starfall also saves its first approach because
 * striking all three stars erases their order. Nothing depends on the player's current biome, world time or order of packet delivery.
 * The top four layers are clear of the protective sand for every supported pickaxe pose.
 */
public enum RegionalChallenge {
  SALT(0x376879, 0x789eb1, 0xc8eeee, 0xffffff,
      "Brush the white salt crust from each face • Drill the blue stone"),
  SHALE(0x29374b, 0x56617b, 0x8f9eb0, 0xd9e1f3,
      "Hammer a pale stripe to split the tilted sheet • Drill between seams"),
  MICA(0x783b63, 0xbd6785, 0xee99a4, 0xffdfcf,
      "Brush the shining petal edges from the outside in"),
  FAULTED(0x68352b, 0xce6d42, 0xed9151, 0xffee9d,
      "Hammer a blue seam for two plates or a gold key for one"),
  FROSTBOUND(0x215399, 0x458adb, 0x8ce1ff, 0xf3ffff,
      "Drill white bubbles on the four sides to vent the ice"),
  RIVERBED(0x364e54, 0x627575, 0xa49175, 0x9be8da,
      "Brush the wide end for two bars • The point lifts one"),
  AMBER(0x753928, 0xb6541a, 0xf39a20, 0xffed81,
      "Brush both gold bands to expose the resin for a Sapwing"),
  BASALT(0x25253a, 0x48455d, 0x8c8999, 0xff8245,
      "Drill each hot pillar from above • Hammer its exposed silver collar"),
  CINDER(0x4a1e2a, 0x892732, 0xe64a1c, 0xffcc42,
      "Hammer either rim • Drill its floor to cool the other rim"),
  WHISPERING(0x38283a, 0x695766, 0xd7bda0, 0x75fff3,
      "Hammer the singing pipes from shortest to tallest • Follow the blue note"),
  BROOD(0x321529, 0x731941, 0xd74862, 0xffbc74,
      "Drill the bright gold square from above"),
  MIRROR(0x352956, 0x6c5f9a, 0x949bd6, 0xe0ffff,
      "The drill also bores from the opposite face • Hammer for a single strike"),
  ORBIT(0x261d41, 0x55437d, 0xb072e5, 0xffd7ff,
      "Hammer the crown for a four-way shock • Watch the entire preview for red"),
  VOID(0x211535, 0x402457, 0x78c8b8, 0xb9ffdf,
      "Brush the mint islands • Drill the dark void between them"),
  STARFALL(0x21213f, 0x3b3c79, 0x7952bb, 0xffea95,
      "Hammer all three stars • The first sets the ray’s approach"),
  REEDED(0x393f25, 0x69762c, 0xabc338, 0xfff58e,
      "Drill down a yellow tube to hollow the whole stalk • Hammer across it"),
  CORAL(0x3e4774, 0x5565a9, 0xcb4779, 0xffa18f,
      "Brush pink branch tips on opposite faces • Drill the blue channels"),
  HONEYCOMB(0x7c3819, 0xc16711, 0xffae22, 0xffff8b,
      "Brush high pockets to drain the honey below • Bore through dark wax"),
  TUFA(0x3e6860, 0x739579, 0xa4c491, 0xe6ff97,
      "Drill a dark pore to open crossing tunnels"),
  DRIPSTONE(0x73483e, 0xa9674e, 0xe2a37c, 0xffefba,
      "Hammer the pale narrow necks from the side to topple all four teeth"),
  BOG(0x2c3835, 0x5d5d39, 0x938850, 0x5ff2db,
      "Drill the low turquoise outlet to drain the bog"),
  PETRIFIED(0x421d20, 0x773924, 0xb06736, 0xfbc372,
      "Drill the pale end grain from the side • The grain changes direction every layer"),
  FULGURITE(0x343147, 0x524b71, 0x807e99, 0xfff886,
      "Hammer high on a lightning vein • Gaps stop the flash"),
  LODESTONE(0x292639, 0x565574, 0xa87f78, 0xf89178,
      "Drill forks toward red poles • Bore through red for a straight cut"),
  MYCELIAL(0x40293f, 0x744558, 0xb86b87, 0xf3f7e2,
      "Brush white wall spores • Follow pale runners to the cap");

  private static final int BROOD_GOLD = 0xffeda1;
  private final int shadow, stone, ridge, signal;
  private final String guide;

  RegionalChallenge(int shadow, int stone, int ridge, int signal, String guide) {
    this.shadow = shadow;
    this.stone = stone;
    this.ridge = ridge;
    this.signal = signal;
    this.guide = guide;
  }

  int bandColor(int tone) {
    return GeodeShell.shade(tone, shadow, stone, ridge, signal);
  }

  private static int radius(int a) {
    return Math.max(7 - a, a - 8);
  }

  private static int radius(int x, int z) {
    return Math.max(radius(x), radius(z));
  }

  private static int plate(int x, int z) {
    return (x < 8 ? 0 : 1) + (z < 8 ? 0 : 2);
  }

  private static int pillar(int x, int z) {
    return radius(x % 8 + 4, z % 8 + 4);
  }

  // The unmodified silhouette sets the maximum height, including the chamfered top rim.
  int height(int x, int z) {
    int r = radius(x, z);
    return switch (this) {
      case REEDED -> reed(x, z) ? 13 : 15;
      case CORAL -> radius(z) == 7 ? 14 : 13;
      case HONEYCOMB -> comb(x, z) ? 13 : 15;
      case TUFA -> 13 + (x / 3 + z / 3) % 3;
      case DRIPSTONE -> pillar(x, z) <= 2 ? 15 : 12;
      case BOG -> 12 + radius(x, z) / 2;
      case PETRIFIED -> 15 - Math.min(radius(x), radius(z)) / 3;
      case FULGURITE -> Math.max(12, 15 - Math.min(radius(x), radius(z)));
      case LODESTONE -> radius(x) >= 5 ? 15 : 12;
      case MYCELIAL -> pillar(x, z) == 3 ? 12 : pillar(x, z) == 2 ? 14 : 15;
      case SALT -> 13 + ((x / 4 + z / 4) % 3);
      case SHALE -> 15 - x / 5;
      case MICA -> 15 - r / 2;
      case FAULTED -> 15 - plate(x, z) % 3;
      case FROSTBOUND -> 15 - (radius(x) + radius(z)) / 4;
      case RIVERBED -> 12 + z / 4;
      case AMBER -> band(x) ? 15 : 13;
      case BASALT -> 15 - (pillar(x, z) >= 3 ? 2 : 0);
      case CINDER -> r == 4 || r == 5 ? 15 : 12;
      case WHISPERING -> pipe(x, z) ? 13 + x / 6 : 12;
      case BROOD -> r < 2 || z < 7 && radius(x) < 2 ? 12 : r < 4 ? 15 : 13;
      case MIRROR -> 15 - radius(x) / 2;
      case ORBIT -> r % 3 == 0 ? 15 : 13;
      case VOID -> 12 + (x / 4 + z / 4 * 3) % 4;
      case STARFALL -> star(x, z) < 0 ? 12 : x == 8 || z == 11 || z == 4 ? 15 : 13;
    };
  }

  // Overhanging teeth have recessed horizontal necks, not a stack of solid columns.
  boolean hollow(int x, int y, int z) {
    return this == DRIPSTONE && y == 13
        && (radius(x % 8 + 4) > 1 || radius(z % 8 + 4) > 0);
  }

  private static boolean reed(int x, int z) {
    return x % 4 >= 1 && x % 4 <= 2 && z % 4 >= 1 && z % 4 <= 2;
  }

  static boolean comb(int x, int z) {
    int left = (x + 3 * (z / 6 % 2)) % 6;
    int depth = z % 6;
    return left >= 1 && left <= 4 && depth >= 1 && depth <= 4
        && (left == 2 || left == 3 || depth == 2 || depth == 3);
  }

  static boolean nectar(int i) {
    return comb(x(i), z(i)) && y(i) / 3 % 2 == 0;
  }

  private static boolean branch(int i) {
    int x = x(i), y = y(i);
    if (radius(z(i)) < 7 || y < 2) return false;
    int fork = y < 6 ? 0 : Math.min(4, (y - 4) / 2);
    return Math.abs(radius(x) - fork) <= 1 || y >= 8 && y <= 12 && radius(x) == 0;
  }

  private static boolean pore(int i) {
    int a = x(i) % 5, b = y(i) % 5, c = z(i) % 5;
    return (a == 2 || a == 3 ? 1 : 0) + (b == 2 || b == 3 ? 1 : 0)
        + (c == 2 || c == 3 ? 1 : 0) >= 2;
  }

  private static boolean outlet(int i) {
    return z(i) == 0 && radius(x(i)) < 2 && y(i) >= 1 && y(i) <= 3;
  }

  private boolean saltmarsh(SpecimenVolume v) {
    return this == BOG && !v.layerActive() && GeodeLayers.saltmarsh(v) && capped(v);
  }

  // A stalk bends over the lip. The rear splits toward both side walls.
  private static int reedTrail(SpecimenVolume v, int i, int base) {
    if (v.material(i) != Material.ROCK) return base;
    int x = x(i), y = y(i), z = z(i), dx = radius(x), dy = Math.abs(y - 10);
    if (z == 0 && y >= 4 && dx <= 2 && (dx == 0 || y == 4 + dx || y == 9 + dx))
      return dx == 0 ? REEDED.ridge : GeodeLayers.REED_LEAF;
    if (dy <= 2 && (z == 15 && (dy == 0 ? inward(x) >= 2 : inward(x) == 2 + dy)
        || dx == 7 && (dy == 0 ? z >= 2 : z == 2 + dy || z == 9 + dy)))
      return dy == 0 ? REEDED.ridge : GeodeLayers.REED_LEAF;
    if ((dx == 0 || dx <= 6 && (z == dx + 1 || z == dx + 7)) && v.exposed(i, Direction.UP))
      return dx == 0 ? REEDED.ridge : GeodeLayers.REED_LEAF;
    return base;
  }

  private boolean truffle(SpecimenVolume v) {
    return this == BOG && !v.layerActive() && v.deposit() == Deposit.BOG && capped(v)
        && v.shells().size() == 1 && v.shells().get(0) == GeodeShell.MYCELIAL;
  }

  private static int sporeTrail(SpecimenVolume v, int i, int base) {
    int x = x(i), y = y(i), z = z(i);
    if (v.material(i) != Material.ROCK) return base;
    // From below the rim, either way around the back leads to the outlet wall.
    int dy = Math.abs(y - 11);
    if (dy <= 2 && (z == 15 && inward(x) == 2 + dy
        || radius(x) == 7 && (z == 3 + dy || z == 10 + dy)))
      return dy == 0 ? MYCELIAL.signal : 0xeac2ae;
    // Follow the actual roof over the beveled lip, then drop to the turquoise.
    int dx = radius(x);
    if (z == 0 && dx == 0 && y >= 4 && y % 3 != 0)
      return y % 3 == 1 ? MYCELIAL.signal : 0xeac2ae;
    if (dx <= 2 && (z == 15 && dx == 0 || (z - 1) % 5 == dx) && v.exposed(i, Direction.UP))
      return dx == 0 ? MYCELIAL.signal : 0xeac2ae;
    return base;
  }

  private static boolean rosin(SpecimenVolume v) {
    return !v.layerActive() && v.deposit() == Deposit.PETRIFIED
        && v.shells().equals(List.of(GeodeShell.AMBER, GeodeShell.MYCELIAL));
  }

  private static boolean grainX(int i) {
    return y(i) / 3 % 2 == 0;
  }

  private static boolean lightning(int i) {
    int fork = Math.abs(3 - y(i) % 7);
    return (radius(x(i)) == fork || y(i) % 7 == 3 && radius(x(i)) <= 3)
        && (radius(z(i)) == 7 || radius(z(i)) == 0);
  }

  private static Stroke discharge(SpecimenVolume v, int hit) {
    var cuts = new BitSet(CELLS);
    var pending = new ArrayDeque<Integer>();
    cuts.set(hit);
    pending.add(hit);
    while (!pending.isEmpty()) {
      int i = pending.removeFirst();
      // The zigzags step diagonally down in X. Follow horizontal junctions and
      // the thickness of the central vein, but never climb or bridge a gap.
      for (int dx = -1; dx <= 1; dx++) {
        conduct(v, cell(x(i) + dx, y(i) - 1, z(i)), cuts, pending);
        if (dx != 0) conduct(v, cell(x(i) + dx, y(i), z(i)), cuts, pending);
      }
      conduct(v, cell(x(i), y(i), z(i) - 1), cuts, pending);
      conduct(v, cell(x(i), y(i), z(i) + 1), cuts, pending);
    }
    return new Stroke(cuts, 0);
  }

  private static void conduct(SpecimenVolume v, int i, BitSet cuts, ArrayDeque<Integer> pending) {
    if (i != OUTSIDE && !cuts.get(i) && lightning(i) && v.material(i) == Material.ROCK) {
      cuts.set(i);
      pending.addLast(i);
    }
  }

  // Fold all four caps onto the northwest one. The runner climbs each stair
  // of the roof on its exposed face, including the riser at height 13.
  private static int inward(int a) {
    return Math.min(a, 15 - a);
  }

  private static boolean runner(int i) {
    int a = inward(x(i)), b = inward(z(i));
    if (a != 4 && b != 4) return false;
    return switch (Math.min(a, b)) {
      case 0 -> y(i) == 11 || y(i) == 12;
      case 1 -> y(i) >= 12 && y(i) <= 14;
      case 2 -> y(i) == 14 || y(i) == 15;
      case 3 -> y(i) == 15;
      default -> false;
    };
  }

  private static boolean crown(int i) {
    return y(i) == 15 && pillar(x(i), z(i)) == 0;
  }

  // Only face-connected living tissue conducts a pull. Cap rock must not
  // short-circuit a broken runner, even where the two touch on the steps.
  private static BitSet network(SpecimenVolume v, int hit) {
    var seen = new BitSet(CELLS);
    var pending = new ArrayDeque<Integer>();
    seen.set(hit);
    pending.add(hit);
    while (!pending.isEmpty()) {
      int i = pending.removeFirst();
      for (var face : Direction.values()) {
        int j = step(i, face);
        if (j == OUTSIDE || seen.get(j)) continue;
        if ((spores(j) || runner(j) || y(j) >= 3 && pillar(x(j), z(j)) == 0)
            && v.material(j) == Material.ROCK) {
          seen.set(j);
          pending.addLast(j);
        }
      }
    }
    return seen;
  }

  private static boolean stump(SpecimenVolume v, int i) {
    return crown(i) && v.material(i) == Material.ROCK
        && network(v, i).stream().noneMatch(RegionalChallenge::spores);
  }

  private static Stroke pull(SpecimenVolume v, int hit, boolean brush) {
    if (!brush || !(spores(hit) || stump(v, hit))) return new Stroke(new BitSet(), 0);
    var cuts = network(v, hit);
    if (cuts.stream().anyMatch(RegionalChallenge::crown)) {
      int cap = plate(x(hit), z(hit));
      for (int i = 0; i < CELLS; i++)
        if (y(i) >= 12 && plate(x(i), z(i)) == cap && v.material(i) == Material.ROCK)
          cuts.set(i);
    }
    return new Stroke(cuts, 0);
  }

  private static boolean spores(int i) {
    return radius(x(i), z(i)) == 7 && Math.min(radius(x(i)), radius(z(i))) >= 2
        && Math.min(radius(x(i)), radius(z(i))) <= 4 && y(i) >= 8 && y(i) <= 10;
  }

  private static boolean band(int x) {
    return x == 3 || x == 4 || x == 11 || x == 12;
  }

  private static boolean brushed(SpecimenVolume v, int x) {
    return !rock(v, x < 8 ? 4 : 11, 14, 8);
  }

  private int amberColor(SpecimenVolume v, int x, int y, int z, int base) {
    if (y >= 14) return signal;
    if (y == 13 && capped(v) && !v.layerActive() && !v.hardened()) {
      int edge = Math.min(x, 15 - x);
      if ((edge == 4 && radius(z) <= 5 || edge == 5 && radius(z) == 0) && brushed(v, x))
        return 0xfffad6;
      if (radius(x, z) <= 1 && ready(v)) return signal;
    }
    return band(x) ? ridge : base;
  }

  private static boolean pipe(int x, int z) {
    return x >= 2 && x <= 13 && x % 4 != 1 && radius(z) <= 2;
  }

  static boolean starPad(int i) {
    return y(i) == 12 && radius(x(i), z(i)) == 0;
  }

  static Direction starSocket(int i) {
    if (y(i) != 12) return null;
    int x = x(i), z = z(i);
    if (Math.abs(x - 8) <= 1 && Math.abs(z - 4) <= 1) return Direction.NORTH;
    if (Math.abs(z - 11) > 1) return null;
    if (Math.abs(x - 4) <= 1) return Direction.WEST;
    return Math.abs(x - 11) <= 1 ? Direction.EAST : null;
  }

  // Trace only the two arcs incident to the first star. The raised gold arms
  // hide the ends until struck. A spent branch then joins the mint origin.
  private int starTrail(SpecimenVolume v, int i, int background) {
    var from = v.arrival();
    if (from == null) return background;
    if (starSocket(i) == from) return 0x65ffdb;
    int x = x(i), z = z(i);
    Direction other;
    if (x == 7 && z == 5 || x == 6 && z == 6 || x == 5 && (z == 7 || z == 8) || x == 4 && z >= 9 && z <= 11) {
      if (from == Direction.EAST) return background;
      other = from == Direction.WEST ? Direction.NORTH : Direction.WEST;
    } else if (x == 9 && z == 5 || x == 10 && z == 6 || x == 11 && z >= 7 && z <= 11) {
      if (from == Direction.WEST) return background;
      other = from == Direction.EAST ? Direction.NORTH : Direction.EAST;
    } else if (z == 9 && x >= 6 && x <= 9 || z == 10 && (x == 5 || x == 10)) {
      if (from == Direction.NORTH) return background;
      other = from == Direction.WEST ? Direction.EAST : Direction.WEST;
    } else return background;
    boolean raised = switch (other) {
      case NORTH -> rock(v, 8, 15, 4);
      case WEST -> rock(v, 4, 15, 11);
      case EAST -> rock(v, 11, 15, 11);
      default -> false;
    };
    return raised ? 0xead6ff : 0x65ffdb;
  }

  // The spent stars expose a flat roof. Keep the chosen socket and its rim visible
  // even with an empty hand, leaving old ambiguous studies without a lit approach.
  private int starRoof(Direction arrival, int i, int background) {
    int x = x(i), z = z(i);
    int mint = 0x65ffdb;
    var socket = starSocket(i);
    if (socket != null) {
      if (socket == arrival) return mint;
      boolean center = x == 8 && z == 4 || (x == 4 || x == 11) && z == 11;
      return center ? shadow : 0xb8a0ed;
    }
    if (arrival == null) return background;
    if (starPad(i)) return signal;
    if (radius(x, z) == 1) return shadow;
    boolean chevron = switch (arrival) {
      case NORTH -> z + radius(x) == 1;
      case WEST -> x + radius(z) == 1;
      case EAST -> 15 - x + radius(z) == 1;
      default -> false;
    };
    return chevron ? mint : background;
  }

  private static int star(int x, int z) {
    if (spark(x - 8, z - 4)) return 0;
    if (spark(x - 4, z - 11)) return 1;
    if (spark(x - 11, z - 11)) return 2;
    return -1;
  }

  private static boolean spark(int dx, int dz) {
    return Math.abs(dx) + Math.abs(dz) <= 2 || (dx == 0 && Math.abs(dz) == 3)
        || (dz == 0 && Math.abs(dx) == 3);
  }

  // Measure from the wide end. Packing already preserves the pose and the cut bars.
  private static int along(SpecimenVolume v, int n, int x) {
    return (n % 2 == 0) != (v.pose() == Pose.UPRIGHT) ? x : 15 - x;
  }

  // Trace the gravel spine across both bars and around the turn at the far bank.
  private static boolean bendIntact(SpecimenVolume v, int n) {
    if (n >= 3) return false;
    int z = 4 * n + 1;
    for (int x = 2; x <= 13; x++)
      if (!rock(v, x, 12, z) || !rock(v, x, 12, z + 4)) return false;
    int turn = along(v, n, 2) == 2 ? 13 : 2;
    for (int dz = 1; dz <= 3; dz++)
      if (!rock(v, turn, 12, z + dz)) return false;
    return true;
  }

  private int riverColor(SpecimenVolume v, int x, int z) {
    int n = z / 4;
    int gravel = (x / 3 + z / 2) % 2 == 0 ? ridge : stone;
    if (v.layerActive() || n != bank(v)) return gravel;
    int d = along(v, n, x);
    boolean end = d <= 2 || d >= 13;
    if (!bendIntact(v, n)) return end ? signal : gravel;
    // A broad inlet narrows to a two-cell ripple and then a single bright point.
    int row = z % 4;
    boolean ripple = d <= 2 || row == 1 || d <= 9 && row == 2;
    if (end) return ripple ? signal : 0x46b8af;
    return ripple ? 0x397e82 : gravel;
  }

  private static boolean salt(int i) {
    return y(i) >= 13 || radius(x(i), z(i)) >= 6;
  }

  private static boolean island(int i) {
    return (x(i) / 4 + z(i) / 4 + y(i) / 4) % 2 == 0;
  }

  private static int sheet(int i) {
    return y(i) + x(i) / 3;
  }

  private static boolean rim(SpecimenVolume v, int x) {
    return rock(v, x < 8 ? 3 : 12, 14, 8);
  }

  private static boolean cooled(SpecimenVolume v, int x) {
    // Only a surviving rim can turn brittle. Two exposed floors still need two drills.
    return rim(v, x) && !rim(v, 15 - x) && !rock(v, x < 8 ? 11 : 4, 12, 8);
  }

  private int cinderColor(SpecimenVolume v, int x, int y, int z, int base) {
    if (y < 12) return base;
    boolean channel = !v.layerActive() && radius(z) == 0 && x >= 2 && x <= 13;
    if (y >= 13) {
      if (cooled(v, x)) return channel ? 0xe5ffff : 0x82c8db;
      return channel ? ridge : signal;
    }
    if (!rim(v, x)) return signal;
    if (cooled(v, x)) return channel ? 0x82c8db : shadow;
    return channel ? ridge : shadow;
  }

  private static int vent(int x, int z) {
    return radius(x) > radius(z) ? (x < 8 ? 0 : 1) : (z < 8 ? 2 : 3);
  }

  // Each seam follows the stepped roof between the inner edges of two gold keys.
  private boolean linked(SpecimenVolume v, int z) {
    int row = z < 8 ? 4 : 11;
    if (!rock(v, 4, 12, row) || !rock(v, 11, 12, row)) return false;
    for (int x = 5; x <= 10; x++)
      if (!rock(v, x, height(x, z), z)) return false;
    return true;
  }

  private boolean seam(SpecimenVolume v, int x, int y, int z) {
    return x >= 6 && x <= 9 && radius(z % 8 + 4) == 0 && y == height(x, z) && linked(v, z);
  }

  private static boolean fault(int x, int y, int z) {
    return radius(x, z) >= 6 && Math.min(radius(x), radius(z)) == 2 + y / 3 % 3;
  }

  private static boolean bubble(int i) {
    return y(i) >= 8 && y(i) <= 10 && radius(x(i), z(i)) >= 6
        && Math.min(radius(x(i)), radius(z(i))) <= 1;
  }

  private static boolean rock(SpecimenVolume v, int x, int y, int z) {
    return v.material(cell(x, y, z)) == Material.ROCK;
  }

  private static int note(SpecimenVolume v) {
    return rock(v, 3, 13, 8) ? 0 : rock(v, 7, 13, 8) ? 1 : 2;
  }

  private static int petal(SpecimenVolume v) {
    for (int n = 3; n > 0; n--) if (rock(v, 8 + 2 * n, 12, 8)) return n;
    return 0;
  }

  private static int bank(SpecimenVolume v) {
    for (int n = 0; n < 3; n++) if (rock(v, 8, 12, n * 4)) return n;
    return 3;
  }

  // A whole plate is released in one transaction. Use a remaining witness on each plate,
  // rather than a second, independently saved progress counter.
  private boolean capped(SpecimenVolume v) {
    return switch (this) {
      case BOG -> rock(v, 8, 2, 0);
      case FAULTED, BASALT, DRIPSTONE, MYCELIAL -> rock(v, 4, 12, 4) || rock(v, 11, 12, 4)
          || rock(v, 4, 12, 11) || rock(v, 11, 12, 11);
      case FROSTBOUND -> rock(v, 0, 9, 8) || rock(v, 15, 9, 8)
          || rock(v, 8, 9, 0) || rock(v, 8, 9, 15);
      case RIVERBED -> rock(v, 8, 12, 13);
      case BROOD -> rock(v, 4, 12, 4);
      case CINDER -> rock(v, 4, 12, 8) || rock(v, 11, 12, 8);
      case MICA, AMBER, WHISPERING, STARFALL -> rock(v, 8, 12, 8);
      default -> false;
    };
  }

  // The original center cut opens a 4x4 shaft. Each passage joins it from one
  // outer wall. Check the entire route again at contact, including after packing.
  private static boolean nestOpen(SpecimenVolume v) {
    for (int x = 6; x <= 9; x++)
      for (int z = 6; z <= 9; z++)
        if (v.material(cell(x, 12, z)) != Material.AIR) return false;
    return true;
  }

  private static boolean airwayOpen(SpecimenVolume v, Direction side) {
    if (side.getAxis() != Direction.Axis.X) return false;
    int start = side == Direction.WEST ? 0 : 10;
    for (int x = start; x < start + 6; x++)
      for (int y = 12; y <= 13; y++)
        for (int z = 6; z <= 9; z++)
          if (v.material(cell(x, y, z)) != Material.AIR) return false;
    return true;
  }

  private static boolean airwayEdge(int i, Direction face) {
    return radius(z(i)) < 2 && (face == Direction.WEST && x(i) == 0
        || face == Direction.EAST && x(i) == 15);
  }

  private static boolean airwayMouth(int i, Direction face) {
    return (y(i) == 12 || y(i) == 13) && airwayEdge(i, face);
  }

  static boolean broodLip(int i, Direction face) {
    return y(i) == 11 && airwayEdge(i, face);
  }

  boolean ready(SpecimenVolume v, Direction side) {
    return ready(v) && (this != BROOD || airwayOpen(v, side));
  }

  boolean awaitingRelease(SpecimenVolume v) {
    return v.physical == null && !v.layerActive() && !v.hardened() && v.deposit().challenge == this && capped(v);
  }

  boolean ready(SpecimenVolume v) {
    if (!awaitingRelease(v)) return false;
    return switch (this) {
      case AMBER -> brushed(v, 4) && brushed(v, 11);
      case BROOD -> nestOpen(v) && (airwayOpen(v, Direction.WEST) || airwayOpen(v, Direction.EAST));
      case STARFALL -> !rock(v, 8, 15, 4) && !rock(v, 4, 15, 11) && !rock(v, 11, 15, 11);
      default -> false;
    };
  }

  SpecimenVolume release(SpecimenVolume v) {
    if (!ready(v)) return v;
    var removed = BitSet.valueOf(v.cuts());
    for (int i = 0; i < CELLS; i++) {
      if (v.material(i) != Material.ROCK) continue;
      int r = radius(x(i), z(i));
      boolean peel = switch (this) {
        case AMBER -> band(x(i)) && r >= 5;
        case BROOD -> r >= 6 && y(i) >= 4;
        case STARFALL -> r == 7 || y(i) >= 9;
        default -> false;
      };
      if (y(i) >= 12 || peel) removed.set(i);
    }
    return v.withCuts(removed, 0, false);
  }

  String hint(SpecimenVolume v) {
    if (saltmarsh(v)) return "Follow the leaves down • Drill the low turquoise outlet";
    if (truffle(v)) return "Follow the spores over the rim • Drill the low turquoise outlet";
    if (this == PETRIFIED && rosin(v))
      return "Drill pale ends sideways • Grain turns every three rows";
    if (this == MYCELIAL && capped(v)) {
      for (int x : new int[] {4, 11})
        for (int z : new int[] {4, 11})
          if (stump(v, cell(x, 15, z))) return "Broken runners • Brush the white stump on top";
    }
    if (this == CINDER && capped(v)) {
      boolean west = rim(v, 3), east = rim(v, 12);
      if (!west && !east) return "Drill each remaining gold floor";
      if (cooled(v, 3) || cooled(v, 12)) return "Hammer the pale rim to break through its floor";
      if (!west || !east) return "Drill the gold floor now to cool the other rim";
    }
    if (this == RIVERBED && capped(v)) {
      int n = bank(v);
      if (n == 3) return "Last bar • Brush either turquoise end";
      if (!bendIntact(v, n)) return "Broken bend • Brush either turquoise end for one bar";
    }
    if (this == FAULTED && capped(v) && !linked(v, 3) && !linked(v, 4)
        && !linked(v, 11) && !linked(v, 12)) return "Hammer the remaining gold keys";
    if (this == BROOD && capped(v) && nestOpen(v)) {
      boolean west = airwayOpen(v, Direction.WEST), east = airwayOpen(v, Direction.EAST);
      if (!west && !east) return "Drill a gold airway from the east or west side";
      String lip = west && east ? "either gold lip" : west ? "the west gold lip" : "the east gold lip";
      return "Creative Cindercoil test • Empty hands on " + lip;
    }
    if (this == AMBER && capped(v) && !v.layerActive() && !v.hardened()) {
      boolean west = brushed(v, 4), east = brushed(v, 11);
      if (west != east) return "One thread exposed • Brush the " + (west ? "east" : "west") + " gold band";
    }
    if (ready(v)) {
      if (this == AMBER) return "Use honeycomb here with a Sapwing on a nearby log • Keep holding it";
      if (this == STARFALL) return v.arrival() == null
          ? "Empty hands • Choose a purple socket for the Orbit ray"
          : "Empty hands • Change sockets or test the gold pad in Creative";
      return "Orbit ray needed • Creative test: use with empty hands";
    }
    return switch (this) {
      case SALT, SHALE, MIRROR, ORBIT, VOID, REEDED, CORAL, HONEYCOMB, TUFA,
          PETRIFIED, FULGURITE, LODESTONE -> guide;
      case BOG -> capped(v) ? guide : "Brush the drained mud from above • Drill the dry bed";
      default -> !capped(v) ? "Seal open • Drill the stone • Brush pale sand"
          : guide;
    };
  }

  public int color(SpecimenVolume v, int i) {
    int x = x(i), y = y(i), z = z(i), r = radius(x, z);
    int base = switch ((x / 4 + y + z / 5) % 6) {
      case 0 -> shadow;
      case 1 -> ridge;
      default -> stone;
    };
    return switch (this) {
      case REEDED -> reed(x, z) ? signal : y % 4 == 0 ? shadow : x % 4 == 0 ? ridge : stone;
      case CORAL -> branch(i) ? y >= 11 ? signal : ridge : y % 3 == 0 ? shadow : stone;
      case HONEYCOMB -> nectar(i) ? signal : comb(x, z) ? shadow : y % 3 == 0 ? ridge : stone;
      case TUFA -> pore(i) ? shadow : y % 5 == 1 ? signal : ridge;
      case DRIPSTONE -> {
        if (y < 13) yield base;
        if (y == 13) yield signal;
        // Bend over both outward lips. Keep the recessed neck brighter than the seam.
        yield Math.min(radius(x), radius(z)) == 4 ? 0xf6ce9b : ridge;
      }
      case BOG -> {
        if (outlet(i)) yield signal;
        int mud = y >= 12 ? capped(v) ? shadow : ridge : base;
        if (saltmarsh(v)) yield reedTrail(v, i, mud);
        yield truffle(v) ? sporeTrail(v, i, mud) : mud;
      }
      case PETRIFIED -> {
        int a = grainX(i) ? x : z;
        int b = grainX(i) ? z : x;
        // One full bundle on either side of the turn, aligned with the drill's 4x3 footprint.
        if (y >= 9 && y <= 14 && radius(a) == 7 && b / 4 == 1 && rosin(v)
            && v.material(i) == Material.ROCK) yield 0xffefc0;
        yield radius(a) % 4 == 3 ? (b + y) % 3 == 0 ? ridge : signal
            : (b + a / 6 + y) % 4 == 0 ? shadow : stone;
      }
      case FULGURITE -> lightning(i) ? signal : base;
      case LODESTONE -> radius(x) >= 5 ? y % 3 == 0 ? ridge : signal : y % 4 == 0 ? shadow : stone;
      case MYCELIAL -> spores(i) && capped(v) || stump(v, i) ? signal : runner(i) && capped(v) ? 0xeac2ae
          : y >= 12 ? ridge : base;
      case SALT -> salt(i) ? (x + y / 2 + z) % 4 == 0 ? ridge : signal : base;
      case SHALE -> sheet(i) % 3 == 0 ? signal : sheet(i) % 3 == 1 ? shadow : stone;
      case MICA -> y < 12 ? base : r / 2 == petal(v) ? signal : r % 2 == 0 ? ridge : stone;
      case FAULTED -> y < 12 ? fault(x, y, z) ? shadow : base
          : seam(v, x, y, z) ? 0x57dcff
          : pillar(x, z) <= 1 ? signal : pillar(x, z) == 3 ? shadow : ridge;
      case FROSTBOUND -> bubble(i) ? signal : y > 10 ? ridge : base;
      case RIVERBED -> y < 12 ? base : riverColor(v, x, z);
      case AMBER -> amberColor(v, x, y, z, base);
      case BASALT -> y >= 14 ? signal : y == 13 && pillar(x, z) < 3 ? 0xe6f3ff : base;
      case CINDER -> cinderColor(v, x, y, z, base);
      case WHISPERING -> y <= 12 ? base : (x - 2) / 4 == note(v) ? signal : ridge;
      case BROOD -> {
        if (y == 12 && r < 2) yield BROOD_GOLD;
        if (y == 12 && z < 6 && radius(x) == 1) yield 0xc47556;
        if (y >= 11 && radius(z) < 2 && radius(x) >= 2 && !v.layerActive()
            && capped(v) && nestOpen(v)) {
          var side = x < 8 ? Direction.WEST : Direction.EAST;
          boolean clear = airwayOpen(v, side);
          if (clear ? broodLip(i, side) : airwayMouth(i, side)) yield BROOD_GOLD;
          // Carry a dimmer trail over the rim to each remaining side target.
          if (!clear && radius(z) == 0 && y == height(x, z)) yield 0xdf885c;
        }
        yield y >= 14 ? ridge : base;
      }
      case MIRROR -> radius(x) <= 1 || y == 7 || y == 8 ? signal : radius(z) % 2 == 0 ? stone : ridge;
      case ORBIT -> r % 3 == 0 ? (y % 4 == 0 ? signal : ridge) : base;
      case VOID -> island(i) ? y % 4 == 3 ? signal : ridge : x % 4 == 0 ? shadow : stone;
      case STARFALL -> {
        int background = r == 6 ? ridge : base;
        if (y == 12) yield ready(v) ? starRoof(v.arrival(), i, background) : starTrail(v, i, background);
        yield y >= 13 ? signal : background;
      }
    };
  }

  boolean brushOnly(int i) {
    return switch (this) {
      case SALT -> salt(i);
      case VOID -> island(i);
      case CORAL -> branch(i);
      case HONEYCOMB -> nectar(i);
      case BOG -> y(i) >= 12;
      default -> false;
    };
  }

  Stroke preview(SpecimenVolume v, int hit, Direction face, Tool tool) {
    if (tool == Tool.NONE || tool == Tool.LENS) return new Stroke(new BitSet(), 0);
    if (capped(v)) return open(v, hit, face, tool);
    if (this == CORAL && branch(hit)) {
      return select(v, tool == Tool.BRUSH && y(hit) >= 11, i -> branch(i) && z(i) == z(hit));
    }
    if (this == HONEYCOMB && nectar(hit)) {
      // A comb pocket is staggered half a pocket on alternate rows.
      return select(v, tool == Tool.BRUSH, i -> nectar(i) && y(i) / 3 <= y(hit) / 3
          && z(i) / 6 == z(hit) / 6
          && (x(i) + 3 * (z(i) / 6 % 2)) / 6 == (x(hit) + 3 * (z(hit) / 6 % 2)) / 6);
    }
    if (this == BOG && y(hit) >= 12)
      return select(v, tool == Tool.BRUSH, i -> y(i) == y(hit));
    if (this == FULGURITE && lightning(hit) && tool == Tool.HAMMER)
      return discharge(v, hit);
    if (this == REEDED && face == Direction.UP && tool == Tool.DRILL && reed(x(hit), z(hit)))
      return bundles(v, hit, face);
    if (this == PETRIFIED && tool == Tool.DRILL
        && face.getAxis() == (grainX(hit) ? Direction.Axis.X : Direction.Axis.Z))
      return bundles(v, hit, face);
    if (this == LODESTONE && tool == Tool.DRILL && face.getAxis() != Direction.Axis.X)
      return bend(v, hit, face);
    if (this == SALT && salt(hit)) {
      // Dissolve one visible wet face at a time. No reaching through to the far side.
      return select(v, tool == Tool.BRUSH, i -> i == hit || salt(i) && v.visibleFrom(i, face));
    }
    if (this == VOID && island(hit)) {
      return select(v, tool == Tool.BRUSH, i -> x(i) / 4 == x(hit) / 4
          && y(i) / 4 == y(hit) / 4 && z(i) / 4 == z(hit) / 4);
    }
    if (this == SHALE && sheet(hit) % 3 == 0 && tool == Tool.HAMMER) {
      return select(v, true, i -> sheet(i) == sheet(hit));
    }

    var stroke = v.ordinary(hit, face, tool);
    if (this == TUFA && tool == Tool.DRILL && pore(hit)) {
      int hub = step(hit, face.getOpposite());
      if (v.material(hub) == Material.ROCK)
        for (var d : Direction.values()) bore(v, stroke.cells(), hub, d, SIZE);
    } else if (this == MIRROR && tool == Tool.DRILL) {
      int other = switch (face.getAxis()) {
        case X -> cell(15 - x(hit), y(hit), z(hit));
        case Y -> cell(x(hit), 15 - y(hit), z(hit));
        case Z -> cell(x(hit), y(hit), 15 - z(hit));
      };
      stroke = echo(v, stroke, other, face.getOpposite(), tool);
    } else if (this == ORBIT && tool == Tool.HAMMER && face == Direction.UP) {
      int other = hit;
      for (int n = 0; n < 3; n++) {
        other = cell(15 - z(other), y(other), x(other));
        stroke = echo(v, stroke, other, face, tool);
      }
    }
    return stroke;
  }

  private static void bore(SpecimenVolume v, BitSet cuts, int i, Direction direction, int limit) {
    for (int n = 0; n < limit && v.material(i) == Material.ROCK; n++, i = step(i, direction))
      cuts.set(i);
  }

  private Stroke bundles(SpecimenVolume v, int hit, Direction face) {
    var cuts = new BitSet();
    for (int a = 0; a < 4; a++) {
      for (int b = 0; b < (this == REEDED ? 4 : 3); b++) {
        int start = switch (face.getAxis()) {
          case Y -> cell(x(hit) / 4 * 4 + a, y(hit), z(hit) / 4 * 4 + b);
          case Z -> cell(x(hit) / 4 * 4 + a, y(hit) / 3 * 3 + b, z(hit));
          case X -> cell(x(hit), y(hit) / 3 * 3 + b, z(hit) / 4 * 4 + a);
        };
        if (this == REEDED && y(hit) == 13)
          while (v.material(step(start, face)) == Material.ROCK) start = step(start, face);
        if (start == hit || v.visibleFrom(start, face))
          bore(v, cuts, start, face.getOpposite(), SIZE);
      }
    }
    return new Stroke(cuts, 0);
  }

  // The magnetic field forks after three cells. Drilling into a pole stays straight.
  private static Stroke bend(SpecimenVolume v, int hit, Direction face) {
    var cuts = v.ordinary(hit, face, Tool.DRILL).cells();
    var inward = face.getOpposite();
    var turn = x(hit) < 8 ? Direction.WEST : Direction.EAST;
    for (int a = -1; a <= 1; a++)
      for (int b = -1; b <= 1; b++) {
        int start = switch (face.getAxis()) {
          case Y -> cell(x(hit) + a, y(hit), z(hit) + b);
          case Z -> cell(x(hit) + a, y(hit) + b, z(hit));
          case X -> cell(x(hit), y(hit) + b, z(hit) + a);
        };
        if (start != hit && !v.visibleFrom(start, face)) continue;
        int i = start;
        for (int n = 0; n < 3 && v.material(i) == Material.ROCK; n++) {
          if (n < 2) i = step(i, inward);
          else bore(v, cuts, i, turn, SIZE);
        }
      }
    return new Stroke(cuts, 0);
  }

  private static Stroke echo(SpecimenVolume v, Stroke stroke, int other, Direction face, Tool tool) {
    if (v.material(other) != Material.ROCK || !v.visibleFrom(other, face)) return stroke;
    var echo = v.ordinary(other, face, tool);
    stroke.cells().or(echo.cells());
    // Multiple unsafe contacts in one swing still charge only one condition penalty.
    return new Stroke(stroke.cells(), Math.max(stroke.damage(), echo.damage()));
  }

  private static Stroke select(SpecimenVolume v, boolean allowed, java.util.function.IntPredicate match) {
    var cuts = new BitSet();
    if (allowed) {
      for (int i = 0; i < CELLS; i++)
        if (v.material(i) == Material.ROCK && match.test(i)) cuts.set(i);
    }
    return new Stroke(cuts, 0);
  }

  private Stroke open(SpecimenVolume v, int hit, Direction face, Tool tool) {
    int x = x(hit), y = y(hit), z = z(hit);
    boolean hammer = tool == Tool.HAMMER;
    boolean drill = tool == Tool.DRILL;
    boolean brush = tool == Tool.BRUSH;
    int quadrant = plate(x, z);
    return switch (this) {
      case DRIPSTONE -> select(v, hammer && y == 13 && face.getAxis() != Direction.Axis.Y,
          i -> y(i) >= 12 && plate(x(i), z(i)) == quadrant);
      case BOG -> select(v, drill && outlet(hit), i -> outlet(i)
          || z(i) == 0 && radius(x(i)) <= 1 && y(i) >= 4);
      case MYCELIAL -> {
        // Only the thin exposed riser can be nicked. Never bore into the cap.
        if (drill && y == 13 && runner(hit)
            && (x == 1 && face == Direction.WEST || x == 14 && face == Direction.EAST
                || z == 1 && face == Direction.NORTH || z == 14 && face == Direction.SOUTH))
          yield select(v, true, i -> i == hit);
        yield pull(v, hit, brush);
      }
      case MICA -> {
        int n = petal(v);
        yield select(v, brush && y >= 12 && radius(x, z) / 2 == n,
            i -> y(i) >= 12 && radius(x(i), z(i)) / 2 == n);
      }
      case FAULTED -> {
        boolean pair = seam(v, x, y, z);
        yield select(v, hammer && (pair || y >= 12 && pillar(x, z) <= 1),
            i -> (y(i) >= 12 || fault(x(i), y(i), z(i)))
                && (pair ? z(i) / 8 == z / 8 : plate(x(i), z(i)) == quadrant));
      }
      case FROSTBOUND -> select(v, drill && bubble(hit) && face.getAxis() != Direction.Axis.Y,
          i -> (y(i) >= 12 || bubble(i)) && vent(x(i), z(i)) == vent(x, z));
      case RIVERBED -> {
        int n = bank(v);
        int d = along(v, n, x);
        boolean end = brush && y >= 12 && z / 4 == n && (d <= 2 || d >= 13);
        int last = end && d <= 2 && bendIntact(v, n) ? n + 1 : n;
        yield select(v, end, i -> y(i) >= 12 && z(i) / 4 >= n && z(i) / 4 <= last);
      }
      case AMBER -> select(v, brush && y >= 14, i -> y(i) >= 14 && x(i) / 8 == x / 8);
      case BASALT -> {
        boolean hot = rock(v, x / 8 * 8 + 4, 14, z / 8 * 8 + 4);
        yield select(v, hot ? drill && y >= 14 && face == Direction.UP
                : hammer && y == 13 && pillar(x, z) < 3,
            i -> y(i) >= (hot ? 14 : 12) && plate(x(i), z(i)) == quadrant);
      }
      case CINDER -> {
        boolean intact = rim(v, x);
        int bottom = intact && !cooled(v, x) ? 13 : 12;
        yield select(v, intact ? hammer && y >= 13 : drill && y == 12,
            i -> y(i) >= bottom && x(i) / 8 == x / 8);
      }
      case WHISPERING -> {
        int next = note(v);
        yield select(v, hammer && y >= 13 && (x - 2) / 4 == next,
            i -> next == 2 ? y(i) >= 12 : y(i) >= 13 && (x(i) - 2) / 4 == next);
      }
      case BROOD -> {
        if (face == Direction.UP)
          yield select(v, drill && y == 12 && radius(x, z) < 2,
              i -> y(i) == 12 && radius(x(i), z(i)) < 2);
        yield select(v, drill && airwayMouth(hit, face) && nestOpen(v),
            i -> (face == Direction.WEST ? x(i) < 6 : x(i) > 9)
                && (y(i) == 12 || y(i) == 13) && radius(z(i)) < 2);
      }
      case STARFALL -> select(v, hammer && y >= 13,
          i -> y(i) >= 13 && star(x(i), z(i)) == star(x, z));
      default -> throw new IllegalStateException("No cap for " + this);
    };
  }
}
