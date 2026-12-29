package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;
import static com.example.examplemod.SpecimenVolume.Tool.*;

import java.util.BitSet;
import java.util.List;

/**
 * Thin deposits follow the untouched skyline, even over a vent or a stepped rim. Each contributes
 * one voxel to every occupied column. Always build from the original layout, never from today's
 * cuts. Otherwise the next band would sink into a hole when a packed sample was placed again.
 */
final class GeodeLayers {
  static final int MAX = 3;
  final List<GeodeShell> shells;
  private final BitSet[] bands;
  private final byte[] first = new byte[SIZE * SIZE];

  GeodeLayers(List<GeodeShell> shells, Material[] core) {
    this.shells = shells;
    bands = new BitSet[shells.size()];
    for (int n = 0; n < bands.length; n++) bands[n] = new BitSet();
    for (int x = 0; x < SIZE; x++)
      for (int z = 0; z < SIZE; z++) {
        int y = SIZE;
        while (y > 0 && core[cell(x, y - 1, z)] == Material.AIR) y--;
        if (y == 0) continue;
        first[x + SIZE * z] = (byte) y;
        for (int n = bands.length - 1; n >= 0; n--)
          bands[n].set(gridCell(x, y++, z));
      }
  }

  int count() {
    return bands.length * bands[0].cardinality();
  }

  void addCover(BitSet cover) {
    for (var band : bands) cover.or(band);
  }

  int index(int i) {
    int bottom = first[x(i) + SIZE * z(i)];
    int n = bottom + bands.length - 1 - y(i);
    return bottom > 0 && n >= 0 && n < bands.length ? n : -1;
  }

  int active(BitSet removed) {
    for (int n = 0; n < bands.length; n++)
      for (int i = bands[n].nextSetBit(0); i >= 0; i = bands[n].nextSetBit(i + 1))
        if (!removed.get(i)) return n;
    return -1;
  }

  // A band borrows one distinctive action. Full-height latches and animal checks still belong to
  // the underlying geode. Every key is on the top face, so any sequence works on any skyline.
  private record Pattern(Tool tool, String hint) {}

  private static Pattern pattern(GeodeShell shell) {
    return switch (shell) {
      case SANDSTONE -> new Pattern(BRUSH, "Brush the loose sand in strips");
      case HARDENED -> new Pattern(HAMMER, "Hammer the cracked edges of the hard plates");
      case BANDED -> new Pattern(HAMMER, "Hammer across the red clay bands");
      case SPIRED -> new Pattern(DRILL, "Drill down the pale crossing lanes");
      case RIPPLED -> new Pattern(BRUSH, "Brush the crests to lift the dunes");
      case MOSSY -> new Pattern(BRUSH, "Brush the branching roots");
      case SALT -> new Pattern(BRUSH, "Brush the white salt to dissolve the crust");
      case SHALE -> new Pattern(HAMMER, "Hammer the diagonal seams");
      case MICA -> new Pattern(BRUSH, "Brush the bright petals from outside in");
      case FAULTED -> new Pattern(HAMMER, "Hammer the four gold keystones");
      case FROSTBOUND -> new Pattern(DRILL, "Drill the four white vents along the edges");
      case RIVERBED -> new Pattern(BRUSH, "Brush the glowing ends from bank to bank");
      case AMBER -> new Pattern(BRUSH, "Brush the two golden resin bands");
      case BASALT -> new Pattern(DRILL, "Drill the four hot pillar cores");
      case CINDER -> new Pattern(HAMMER, "Break both halves of the burning rim");
      case WHISPERING -> new Pattern(HAMMER, "Strike the three blue notes in order");
      case BROOD -> new Pattern(DRILL, "Drill the golden center of the nest");
      case MIRROR -> new Pattern(DRILL, "Drill a glint to split opposite strips");
      case ORBIT -> new Pattern(HAMMER, "Hammer a bright arc to send four shocks");
      case VOID -> new Pattern(BRUSH, "Brush the pale islands loose");
      case STARFALL -> new Pattern(HAMMER, "Hammer the three gold stars");
      case REEDED -> new Pattern(DRILL, "Drill the golden stalks");
      case CORAL -> new Pattern(BRUSH, "Brush the pink tips of the two fans");
      case HONEYCOMB -> new Pattern(BRUSH, "Drain the honey pockets with a brush");
      case TUFA -> new Pattern(DRILL, "Drill a pore to open crossing channels");
      case DRIPSTONE -> new Pattern(HAMMER, "Hammer the narrow necks of the four teeth");
      case BOG -> new Pattern(DRILL, "Drill the turquoise outlet on the north rim");
      case PETRIFIED -> new Pattern(DRILL, "Drill across the end grain");
      case FULGURITE -> new Pattern(HAMMER, "Hammer the forked lightning vein");
      case LODESTONE -> new Pattern(DRILL, "Drill each red pole to split its half");
      case MYCELIAL -> new Pattern(BRUSH, "Brush the spores to lift their caps");
      case LAYERED -> throw new IllegalArgumentException("Recursive layer");
    };
  }

  private static boolean pairedSheet(SpecimenVolume v) {
    var stack = v.shells();
    return v.deposit() == Deposit.ERODED
        && stack.equals(List.of(GeodeShell.CINDER, GeodeShell.BASALT, GeodeShell.FAULTED))
        || v.deposit() == Deposit.CINDER
        && stack.equals(List.of(GeodeShell.STARFALL, GeodeShell.FAULTED));
  }

  // Follow the original skyline from one key's inner edge to the other. A missing
  // column or a quarter already lifted by a single strike breaks that row.
  private boolean bridge(SpecimenVolume v, int n, int x, int z) {
    if (x < 6 || x > 9 || (z % 8 != 3 && z % 8 != 4)
        || shells.get(n) != GeodeShell.FAULTED || v.activeShell() != GeodeShell.FAULTED
        || !pairedSheet(v)) return false;
    for (int col = 5; col <= 10; col++) {
      int y = first[col + SIZE * z];
      if (y == 0 || v.material(gridCell(col, y, z)) == Material.AIR) return false;
    }
    return true;
  }

  private boolean aftershock(SpecimenVolume v, int n) {
    return n == 1 && v.deposit() == Deposit.FAULTED && v.activeShell() == GeodeShell.SPIRED
        && shells.equals(List.of(GeodeShell.FULGURITE, GeodeShell.SPIRED));
  }

  // A normal arm bore removes a whole strip, including its half of the junction.
  private boolean crossing(SpecimenVolume v, int n, int x, int z) {
    if (radius(x) >= 2 || radius(z) >= 2 || !aftershock(v, n)) return false;
    for (int row = 6; row <= 9; row++)
      for (int col = 6; col <= 9; col++) {
        int y = first[col + SIZE * row];
        if (y == 0 || v.material(gridCell(col, y, row)) == Material.AIR) return false;
      }
    return true;
  }

  static final int REED_LEAF = 0xb4ef73;

  static boolean saltmarsh(SpecimenVolume v) {
    var stack = v.shells();
    return v.deposit() == Deposit.BOG && stack.size() == 2
        && stack.get(0) == GeodeShell.SALT && stack.get(1) == GeodeShell.REEDED;
  }

  private boolean lastReed(SpecimenVolume v, int n) {
    if (n != 1 || v.activeShell() != GeodeShell.REEDED || !saltmarsh(v)) return false;
    // Strips lift as a unit. Read one stalk per strip from the original skyline.
    int left = 0;
    for (int x = 1; x < SIZE; x += 4)
      if (v.material(gridCell(x, first[x + SIZE], 1)) == Material.ROCK) left++;
    return left == 1;
  }

  private boolean sundew(SpecimenVolume v, int n) {
    return n == 2 && v.deposit() == Deposit.BOG && v.activeShell() == GeodeShell.REEDED
        && shells.equals(List.of(GeodeShell.AMBER, GeodeShell.CORAL, GeodeShell.REEDED));
  }

  private static boolean forkCell(int x, int z) {
    int u = x % 8;
    return z == 7 && (u == 2 || u == 5) || z == 8 && u >= 2 && u <= 5
        || z == 9 && (u == 3 || u == 4);
  }

  // A single strip takes half the fork. Check all eight cells on the original skyline.
  private boolean reedFork(SpecimenVolume v, int n, int x, int z) {
    if (!forkCell(x, z) || !sundew(v, n)) return false;
    int left = x / 8 * 8 + 2;
    for (int row = 7; row <= 9; row++)
      for (int col = left; col < left + 4; col++) {
        if (!forkCell(col, row)) continue;
        int y = first[col + SIZE * row];
        if (y == 0 || v.material(gridCell(col, y, row)) != Material.ROCK) return false;
      }
    return true;
  }

  private boolean lichen(SpecimenVolume v, int n) {
    return n == 1 && v.deposit() == Deposit.SHALE && v.activeShell() == GeodeShell.MOSSY
        && shells.equals(List.of(GeodeShell.MYCELIAL, GeodeShell.MOSSY));
  }

  // Each knot straddles two strips. A single pull takes half that knot with it.
  private boolean rootKnot(SpecimenVolume v, int n, int x, int z) {
    if (radius(z) != 0 || (x % 8 != 3 && x % 8 != 4) || !lichen(v, n)) return false;
    int left = x / 8 * 8 + 3;
    for (int row = 7; row <= 8; row++)
      for (int col = left; col <= left + 1; col++) {
        int y = first[col + SIZE * row];
        if (y == 0 || v.material(gridCell(col, y, row)) == Material.AIR) return false;
      }
    return true;
  }

  String hint(SpecimenVolume v, int n) {
    if (lastReed(v, n)) return "Drill the last gold stalk • Follow the green leaves";
    if (sundew(v, n))
      return reedFork(v, n, 3, 8) || reedFork(v, n, 11, 8)
          ? "Drill a blue fork for two strips or a gold stalk for one"
          : "Drill the remaining gold stalks";
    if (lichen(v, n))
      return rootKnot(v, n, 3, 7) || rootKnot(v, n, 11, 7)
          ? "Brush a blue knot for two strips or a green root for one"
          : "Brush the remaining green roots";
    if (aftershock(v, n))
      return crossing(v, n, 7, 7) ? "Drill the blue center for two strips or a pale arm for one"
          : "Drill the pale arms one strip at a time";
    if (bridge(v, n, 7, 3) || bridge(v, n, 7, 4)
        || bridge(v, n, 7, 11) || bridge(v, n, 7, 12))
      return "Hammer blue seams for pairs or gold keys for singles";
    if (shells.get(n) == GeodeShell.FAULTED && pairedSheet(v))
      return "Hammer the remaining gold keys";
    return "Layer " + (n + 1) + "/" + bands.length + " • " + pattern(shells.get(n)).hint();
  }

  private static int radius(int x) {
    return Math.max(7 - x, x - 8);
  }

  private static int group(GeodeShell s, int x, int z) {
    return switch (s) {
      case SALT, BROOD, BOG, FULGURITE -> 0;
      case SANDSTONE, RIVERBED, BANDED, RIPPLED -> z / 4;
      case SHALE -> (x + z / 2) / 6;
      case MICA -> 3 - Math.max(radius(x), radius(z)) / 2;
      case AMBER, CINDER, LODESTONE -> x / 8;
      case CORAL -> z / 8;
      case WHISPERING -> (x + 1) / 6;
      case MIRROR -> radius(x) / 2;
      case ORBIT -> Math.max(radius(x), radius(z)) / 3;
      case STARFALL -> z < 8 ? 0 : 1 + x / 8;
      case FROSTBOUND -> radius(x) > radius(z) ? x / 8 : 2 + z / 8;
      case VOID -> (x / 4 + z / 4) % 2 + z / 8 * 2;
      case HONEYCOMB -> (x + (z / 8) * 2) / 6 + 4 * (z / 8);
      case SPIRED, REEDED, MOSSY, PETRIFIED -> x / 4;
      default -> x / 8 + 2 * (z / 8);
    };
  }

  private static boolean key(GeodeShell s, int x, int z) {
    int a = radius(x), b = radius(z);
    int u = Math.abs(2 * (x % 8) - 7), v = Math.abs(2 * (z % 8) - 7);
    return switch (s) {
      case SANDSTONE, BANDED, SALT -> true;
      case HARDENED -> u == 7 || v == 7;
      case SPIRED -> b < 2 || a < 2;
      case RIPPLED -> (z + x / 3) % 4 < 2;
      case MOSSY -> x % 4 == 1 + z / 4 % 2 || z % 6 == 2;
      case SHALE -> (x + z / 2) % 6 <= 1;
      case MICA -> Math.max(a, b) % 2 == 0;
      case FAULTED -> u <= 3 && v <= 3;
      case FROSTBOUND -> Math.max(a, b) >= 5 && Math.min(a, b) <= 1;
      case RIVERBED -> z / 4 % 2 == 0 ? x <= 2 : x >= 13;
      case AMBER -> a == 3 || a == 4;
      case BASALT -> u + v <= 6;
      case CINDER -> Math.max(a, b) == 5;
      case WHISPERING -> Math.abs(x - (2 + group(s, x, z) * 6)) <= 1 && b <= 1 + x / 5;
      case BROOD -> a < 2 && b < 2;
      case MIRROR -> b <= 1 || a == b;
      case ORBIT -> Math.max(a, b) % 3 == 1;
      case VOID -> u <= 5 && v <= 5;
      case STARFALL -> (z < 8 ? a * 2 + 1 : u) + v <= 6;
      case REEDED -> x % 4 >= 1 && x % 4 <= 2 && z % 4 >= 1 && z % 4 <= 2;
      case CORAL -> b >= 5 && Math.abs(a - b + 2) <= 1;
      case HONEYCOMB -> (x + (z / 8) * 2) % 6 >= 1 && (x + (z / 8) * 2) % 6 <= 4 && v <= 3;
      case TUFA -> u <= 1 && v <= 1;
      case DRIPSTONE -> u <= 1 && v <= 3;
      case BOG -> a < 2 && z <= 2;
      case PETRIFIED -> b >= 6;
      case FULGURITE -> Math.abs(a - Math.abs(3 - z % 7)) <= 1;
      case LODESTONE -> a >= 5 && b < 3;
      case MYCELIAL -> u == 3 && v == 3;
      case LAYERED -> false;
    };
  }

  int sequence(int n, BitSet removed) {
    if (n < 0) return -1;
    var s = shells.get(n);
    if (s != GeodeShell.MICA && s != GeodeShell.WHISPERING && s != GeodeShell.RIVERBED) return -1;
    int next = Integer.MAX_VALUE;
    for (int i = bands[n].nextSetBit(0); i >= 0; i = bands[n].nextSetBit(i + 1))
      if (!removed.get(i)) next = Math.min(next, group(s, x(i), z(i)));
    return next;
  }

  int color(SpecimenVolume volume, int n, int i, int sequence) {
    var s = shells.get(n);
    int x = x(i), z = z(i);
    if (lastReed(volume, n) && volume.material(i) == Material.ROCK) {
      // Frame each gold cluster with a leaf pointing toward the outlet wall.
      boolean middle = x % 4 == 1 || x % 4 == 2;
      if (z % 4 == (middle ? 0 : 1)) return REED_LEAF;
    }
    if (bridge(volume, n, x, z) || crossing(volume, n, x, z)
        || rootKnot(volume, n, x, z) || reedFork(volume, n, x, z)) return 0x57dcff;
    boolean lit = key(s, x, z) && (sequence < 0 || group(s, x, z) == sequence);
    int tone = lit ? ((x + 2 * z) % 4 == 0 ? 2 : 3)
        : (x / 3 + z / 3 + group(s, x, z)) % 3 == 0 ? 0 : 1;
    return s.bandColor(tone);
  }

  boolean accepts(SpecimenVolume v, int n, int sequence, int hit, Tool tool) {
    var s = shells.get(n);
    int x = x(hit), z = z(hit);
    return index(hit) == n && tool == pattern(s).tool()
        && (key(s, x, z) || bridge(v, n, x, z) || rootKnot(v, n, x, z) || reedFork(v, n, x, z))
        && (sequence < 0 || group(s, x, z) == sequence);
  }

  Stroke preview(SpecimenVolume v, int n, int sequence, int hit, Tool tool) {
    var cuts = new BitSet();
    var s = shells.get(n);
    int group = group(s, x(hit), z(hit));
    boolean bore = crossing(v, n, x(hit), z(hit));
    boolean pair = bridge(v, n, x(hit), z(hit));
    boolean half = rootKnot(v, n, x(hit), z(hit)) || reedFork(v, n, x(hit), z(hit));
    if (accepts(v, n, sequence, hit, tool)) {
      for (int i = bands[n].nextSetBit(0); i >= 0; i = bands[n].nextSetBit(i + 1)) {
        if (v.material(i) == Material.AIR) continue;
        if (group == group(s, x(i), z(i)) || bore && x(i) >= 4 && x(i) < 12
            || pair && z(i) / 8 == z(hit) / 8
            || half && x(i) / 8 == x(hit) / 8
            || s == GeodeShell.TUFA
            && (x(i) / 8 == x(hit) / 8 || z(i) / 8 == z(hit) / 8)) cuts.set(i);
      }
    }
    return new Stroke(cuts, 0);
  }
}
