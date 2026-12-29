package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.BitSet;
import java.util.List;
import net.minecraft.core.Direction;

/**
 * A reef grows from its bed, with branches and chimneys made of the very same cells that block
 * the player's tool. Geometry is fixed for a format version and shared between identical sizes.
 * Group zero is ordinary stone. The other groups are individual, detachable mineral formations.
 */
final class ReefFormation {
  static final List<GeodeShell> LAYERS =
      List.of(GeodeShell.CORAL, GeodeShell.SALT, GeodeShell.DRIPSTONE);
  private static final int SALT = 6, TOOTH = 7, CAP = 11, COLLAR = 15, END = 19;
  static ReefFormation size(int span) {
    return REEFS[span - 1];
  }

  final StudyGrid grid;
  final BitSet rock = new BitSet();
  private final int span;
  private final byte[] group;
  private final int[] tint;
  private final BitSet[] parts = new BitSet[END];
  private final BitSet keys = new BitSet();

  private ReefFormation(int span) {
    this.span = span;
    grid = new StudyGrid(span * SIZE, span * SIZE);
    group = new byte[grid.limit()];
    tint = new int[grid.limit()];
    for (int j = 1; j < END; j++) parts[j] = new BitSet();
    bed();
    chimney(0, 4 * span, 3 * span);
    chimney(1, 12 * span, 5 * span);
    chimney(2, 4 * span, 11 * span);
    chimney(3, 12 * span, 12 * span);
    salt();
    switch (span) {
      case 1 -> compactFans();
      case 2 -> shelfFans();
      case 3 -> splitFans();
    }
    for (int j = 1; j < END; j++)
      if (!parts[j].isEmpty() && !keys.intersects(parts[j]))
        throw new IllegalStateException("Missing reef target " + j);
  }

  // Heights are an authored 16-by-16 relief, north first. Slashes through each silhouette
  // leave sight lines into the salt; wider studies interpolate the planes at native density.
  private static final String[][] RELIEF = {
    {
      "....643..465....",
      "..66655445577...",
      ".77666666667764.",
      ".87666666666676.",
      "687666666666677.",
      "7766666666666885",
      "6766666666666787",
      "566666666666677.",
      ".66666666666668.",
      ".776666666666789",
      "6876666666666788",
      "688766666666688.",
      ".78776666666776.",
      "..676666666777..",
      "...5887766787...",
      ".....687..65...."
    },
    {
      ".....4....56....",
      "...5455..5688...",
      "..644455567899..",
      "..5444556667989.",
      ".45456666667798.",
      "4545566666667798",
      "655566666666789a",
      ".555666667778899",
      ".565666677889ab.",
      ".67666667789aba.",
      "686666677899aba.",
      ".86566778899ba98",
      ".6545677899a987.",
      "..5.5688899887..",
      "....67887876....",
      ".....4..765....."
    },
    {
      "....44....54....",
      "...6674..4786...",
      "..687743357786..",
      ".78988532468997.",
      ".89787621378998.",
      "9887776214688889",
      "a887776224678899",
      "98777753157788ab",
      ".7877752257779a.",
      ".88777412677888.",
      "9898764147787889",
      "9888863256788a9.",
      ".87885225889898.",
      ".7677433689987..",
      "..685..478876...",
      "...5...56..5...."
    }
  };

  private double level(String[] map, int x, int z) {
    if (x < 0 || x >= SIZE || z < 0 || z >= SIZE) return 0;
    return Math.max(0, Character.digit(map[z].charAt(x), 16));
  }

  private int relief(int x, int z) {
    var map = RELIEF[span - 1];
    double u = (x + .5) / span - .5, v = (z + .5) / span - .5;
    int ix = (int) Math.floor(u), iz = (int) Math.floor(v);
    double tx = u - ix, tz = v - iz;
    double left = level(map, ix, iz) * (1 - tz) + level(map, ix, iz + 1) * tz;
    double right = level(map, ix + 1, iz) * (1 - tz) + level(map, ix + 1, iz + 1) * tz;
    double h = left * (1 - tx) + right * tx;
    return h < 1.4 ? 0 : (int) Math.round(h * span);
  }

  private void bed() {
    int w = grid.width();
    for (int x = 0; x < w; x++)
      for (int z = 0; z < w; z++) {
        double u = (x + .5) / span - 8, v = (z + .5) / span - 8;
        int top = relief(x, z);
        // A fractured basalt foot widens to a series of overhanging plates.
        double diagonal = Math.max(Math.abs(u + v * .75), Math.abs(u - v * .85));
        double cut = Math.max(Math.max(Math.abs(u), Math.abs(v)) - 6.6, (diagonal - 9.2) * .84);
        int foot = (int) Math.max(0, Math.round(cut * span));
        for (int y = foot; y < top; y++) {
          double h = (y + .5) / span;
          int j = grid.at(x, y, z);
          rock.set(j);
          tint[j] = stone(u, h, v, (top - y - 1.) / span);
        }
      }
  }

  // Two oblique fracture planes form broad facets and broken highlights, never horizontal bands.
  private int stone(double u, double h, double v, double depth) {
    double split = u + v * .18;
    double fall = u > .5 ? -.54 * u - .22 * v : .41 * u + .46 * v;
    double cut = h + fall + (v > 1 ? 1.9 : 0);
    double flake = h + u * .23 + v * .75;
    boolean edge = depth < .54 && (Math.abs(u) > 4 || Math.abs(v) > 5);
    if (span == 3 && Math.abs(split) < 1.9 && h < 4.5)
      return depth < .7 ? (v < 1 ? 0x34546c : 0x445373) : 0x292745;
    if (edge && (cut > 5.1 || flake > 9.8)) return flake > 4 ? 0x978aba : 0x867eb4;
    if (edge) return cut > 1.1 ? 0x645781 : 0x484472;
    if (depth < 1.3 && cut > 4.2) return 0x59537e;
    if (depth < .6) return flake < 2.5 ? 0x3f3b66 : 0x48406b;
    if (h < 1.2 && cut < 0) return 0x221d38;
    if (cut > 3.8 && flake > 6.5) return 0x51426f;
    if (cut > 2.8 || flake > 5.1) return 0x3e365c;
    return cut < -.7 ? 0x272039 : flake < -2 ? 0x353058 : 0x2e2946;
  }

  private static final ReefFormation[] REEFS = {
    new ReefFormation(1), new ReefFormation(2), new ReefFormation(3)
  };

  private int surface(int x, int z) {
    for (int y = grid.height() - 1; y >= 0; y--) {
      int i = grid.at(x, y, z);
      if (i >= 0 && rock.get(i)) return y + 1;
    }
    return 0;
  }

  private void put(int x, int y, int z, int part, boolean key, int color) {
    int i = grid.at(x, y, z);
    if (i < 0 || rock.get(i) && group[i] != part) return;
    rock.set(i);
    group[i] = (byte) part;
    parts[part].set(i);
    if (key) keys.set(i);
    tint[i] = color;
  }

  private void chimney(int q, int x0, int z0) {
    // Press each chimney into a different crag. Only its point protrudes while dormant.
    int r = span + 1;
    int seat = surface(x0, z0);
    for (int x = x0 - r; x < x0 + r; x++)
      for (int z = z0 - r; z < z0 + r; z++) {
        double a = x + .5 - x0, b = z + .5 - z0;
        double distance = Math.abs(a) + Math.abs(b);
        if (distance > r) continue;
        int surface = surface(x, z);
        if (surface == 0) continue;
        // Seat the cap on a level basalt shoulder so striking the first mineral cannot
        // leave a detached bit of the one underneath.
        for (int y = surface; y < seat; y++) {
          int j = grid.at(x, y, z);
          rock.set(j);
          tint[j] = 0x46406a;
        }
        for (int y = seat; y < surface; y++) rock.clear(grid.at(x, y, z));
        int y = seat;
        boolean point = distance <= span;
        put(x, y++, z, COLLAR + q, true, a < 0 ? 0xc0c7da : 0xeddede);
        put(x, y++, z, CAP + q, true, point ? 0xffb34d : 0xf0634d);
        put(x, y++, z, TOOTH + q, point, point ? 0xffd899 : 0x734355);
        if (point && span > 1) {
          for (int j = 0; j < span - distance + (a > 0 ? 0 : 1); j++)
            put(x, y++, z, TOOTH + q, true, b < 0 ? 0xffd293 : 0xdf966c);
        }
      }
  }

  private void salt() {
    // A low cluster in a fracture. The principal crystal leans toward the open side.
    double h = switch (span) { case 1 -> 8.8; case 2 -> 8.4; default -> 6.7; };
    shard(8.25, 5.65, h, 1.05);
    shard(7.25, 5.15, h - .9, .72);
    shard(9.12, 6.55, h - .5, .82);
  }

  private void shard(double cx, double cz, double tip, double width) {
    for (int x = 5 * span; x < 11 * span; x++)
      for (int z = 3 * span; z < 9 * span; z++) {
        double a = (x + .5) / span - cx, b = (z + .5) / span - cz;
        double facet = Math.max(Math.abs(a), Math.abs(b)) + .35 * Math.min(Math.abs(a), Math.abs(b));
        if (facet > width) continue;
        int top = (int) Math.round((tip - .95 * facet - .32 * b) * span);
        for (int y = surface(x, z); y < top; y++) {
          int color = y == top - 1 && a < .5 && b < .2 ? 0xcbfff1
              : y >= top - span ? 0x53f5d3 : a < -.3 ? 0x10bea9 : b > .15 ? 0x09676e : 0x1b9898;
          put(x, y, z, SALT, true, color);
        }
      }
  }

  private void compactFans() {
    // The compact bowl has a short lateral spur, a peach-tipped fork and a split back edge.
    arm(1, 3.8,5,7,1.25, 3.6,9.2,6.9,1.22, 2.1,11.8,6.3,1.16, 2.1,14.3,6.8,.66);
    arm(1, 3.6,9,7,1.1, 5,10.3,7.8,.99, 5.3,12,7.9,.64);
    arm(1, 2.7,10.7,6.3,.91, .8,10.8,5,.67);
    arm(2, 11.8,5.5,8,1.39, 12.7,10.5,8,1.19, 11.8,13.2,8.6,1.1, 12.2,15.4,8.6,.75);
    arm(2, 12,12.2,8.5,1.1, 10,12.1,8.6,.86, 9.3,13.5,8,.68);
    arm(2, 12.7,10.1,8,1, 14.7,10.8,7.6,.91, 15.2,12.2,7,.65);
    arm(3, 6.7,5,12,1.15, 7.3,9,12.5,1, 8.5,11.3,12.2,.84, 8.4,12.5,12,.61);
    arm(3, 7.4,9.6,12.3,.85, 5.9,10.8,13.2,.65);
  }

  private void shelfFans() {
    // The two halves of one sweeping sea fan straddle the high rear shelf. The smaller
    // crimson fragments grow outward over the broken front ledges.
    arm(1, 9.8,5,9.6,1.18, 8.2,9.1,9.4,1.13, 5.3,10.8,8.9,1.02, 3.8,13,8.7,.81, 4,15.3,8.8,.36);
    arm(1, 5.1,11,8.9,.96, 2.1,11.9,9,.74, .9,13.3,9.4,.35);
    arm(1, 3.1,11.6,9,.63, 2,11.2,7.3,.38);
    arm(1, 7.3,9.6,9.1,1, 6.4,12.7,9.9,.76, 7,14,10.3,.43);
    arm(1, 6.6,12.2,9.8,.63, 5.7,13.3,9.5,.34);
    arm(2, 11,6.3,10.6,1.19, 10.4,11.1,10,.97, 11.7,13.4,10.8,.78, 11.4,15.6,11.5,.39);
    arm(2, 10.4,11.6,10.2,.85, 9,12.7,10.6,.72, 8.7,14.6,10.9,.39);
    arm(2, 10.7,11.2,10,.95, 13.5,11.5,9.1,.82, 14.7,13.4,9.3,.42);
    arm(2, 13.3,11.6,9.1,.73, 13.2,12.6,8.4,.34);
    arm(3, 4.9,3,5.2,.99, 3.2,7,5.5,.88, 1.2,8,5,.55, .5,9.6,5.4,.36);
    arm(3, 3.5,6.3,5,.75, 3.2,8.5,4,.59, 2.4,9.1,3.1,.33);
    arm(4, 11.4,5,5,.95, 11.1,8,4.3,.8, 10,9.3,2.6,.74, 10.3,10.6,1.4,.37);
    arm(4, 10.6,8.9,3,.72, 11.8,9.4,2.3,.41);
  }

  private void splitFans() {
    // Three unequal antlers frame a deep fissure. Look through the low gap on the north
    // side to see the salt. Small offsets deliberately leave room for all four top rays.
    arm(1, 3.6,5,7.6,1.2, 3.2,9.2,7.3,1.04, 2.5,11.5,6.7,.9, 3.9,13.7,6.4,.67, 4.1,15.7,6.8,.31);
    arm(1, 2.6,10.7,6.9,.81, 1.1,11.4,5.3,.62, .7,13.2,5.4,.33);
    arm(1, 3.7,13.3,6.4,.66, 2.6,14.3,5.9,.35);
    arm(1, 3.3,9.3,7.1,.93, 4.9,10.4,6.9,.75, 6.3,10.7,7.4,.56, 6.8,12.1,7.7,.33);
    arm(1, 5,10.4,6.9,.66, 5.4,11.8,6.7,.38);
    arm(2, 12.4,5.4,8,1.25, 12.6,9.7,8.6,1.03, 11.1,11.4,9.3,.87, 10.6,13.2,9.1,.68, 11.3,14.5,9,.34);
    arm(2, 11.2,11.4,9.3,.85, 9.6,11.7,8.3,.61, 8.9,12.7,8.4,.3);
    arm(2, 12.6,9.7,8.6,.91, 14.6,10.8,9.5,.81, 15,12.5,10.2,.5, 15.6,12.9,11,.29);
    arm(2, 14.4,10.7,9.5,.64, 14.8,11.5,8.4,.34);
    arm(3, 9.9,7.1,12.6,1.08, 9.9,8,12.7,.93, 8.6,9.3,13,.87, 6,10.8,12.8,.73, 5.4,12.8,13.4,.32);
    arm(3, 8.6,9.3,13,.81, 8.3,11,13.2,.66, 7.5,11.8,13.8,.3);
    arm(3, 9.5,8.3,12.8,.81, 10.7,10.2,14,.57, 10.6,11.8,14.4,.34);
    arm(4, 12,4,4.2,1.03, 11.7,8.2,3.6,.82, 10,9.4,2.1,.74, 9.4,11.3,1.9,.33);
    arm(4, 11,8.7,3,.71, 11.8,9.9,1.6,.54, 12.7,10.5,1.5,.29);
    arm(5, 3,5,11.1,1, 2.3,9.3,11.5,.82, 1.1,10,12.8,.62, 1,11.7,13.2,.31);
    arm(5, 2.3,9.4,11.5,.67, 2.1,10.8,11.7,.35);
  }

  private void arm(int group, double... path) {
    for (int start = 0; start + 4 < path.length; start += 4)
      branch(group, java.util.Arrays.copyOfRange(path, start, start + 4),
          java.util.Arrays.copyOfRange(path, start + 4, start + 8), start + 8 == path.length);
  }

  private void branch(int part, double[] a, double[] b, boolean tip) {
    double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
    int steps = (int) Math.ceil(4 * span * Math.sqrt(dx * dx + dy * dy + dz * dz));
    for (int k = 0; k <= steps; k++) {
      double t = (double) k / steps;
      double cx = (a[0] + t * dx) * span, cy = (a[1] + t * dy) * span, cz = (a[2] + t * dz) * span;
      double radius = Math.max(.84, (a[3] + t * (b[3] - a[3])) * span);
      for (int x = (int) (cx - radius); x <= cx + radius; x++)
        for (int z = (int) (cz - radius); z <= cz + radius; z++)
          for (int y = (int) (cy - radius); y <= cy + radius; y++) {
            double u = x + .5 - cx, v = y + .5 - cy, w = z + .5 - cz;
            if (u * u + v * v + w * w > radius * radius) continue;
            boolean ripe = tip && t > .78;
            boolean lit = u + w < -.26 * radius;
            int color = ripe ? (lit || v > 0 ? 0xffd899 : 0xff955f)
                : tip ? (lit ? 0xff806c : 0xf95162)
                : y < 8 * span ? (lit ? 0xca3556 : 0x7e254d)
                : lit ? 0xff5264 : u + w > .4 * radius ? 0x991d46 : 0xde294f;
            put(x, y, z, part, ripe, color);
          }
    }
  }

  int color(int i, int stage, BitSet removed) {
    int j = group[i];
    // Dormant vents are dark basalt emerging from the host rock. Show the hot seams after
    // knocking a tooth off, and show the silver contact only when the orange cap is gone.
    if (j >= TOOTH) {
      boolean lit = j < CAP ? stage == TOOTH
          : j < COLLAR ? stage == CAP : stage == CAP && removed.get(parts[j - 4].nextSetBit(0));
      if (!lit) return j >= COLLAR ? 0x40395e : j >= CAP ? 0x4f446f
          : keys.get(i) ? 0x897aab : 0x65567f;
    }
    return tint[i];
  }

  int group(int i) {
    return group[i];
  }

  int stage(BitSet removed) {
    for (int j = 1; j < END; j++) {
      int first = parts[j].nextSetBit(0);
      if (first >= 0 && !removed.get(first))
        return j < SALT ? 1 : j < TOOTH ? SALT : j < CAP ? TOOTH : CAP;
    }
    return 0;
  }

  boolean valid(BitSet removed) {
    int stage = stage(removed);
    var cuts = (BitSet) removed.clone();
    for (int j = 1; j < END; j++) {
      if (!parts[j].intersects(removed)) continue;
      if (stage == 1 && j >= SALT || stage == SALT && j >= TOOTH || stage == TOOTH && j >= CAP)
        return false;
      if (j >= COLLAR && !removed.get(parts[j - 4].nextSetBit(0))) return false;
      var remaining = (BitSet) parts[j].clone();
      remaining.andNot(removed);
      if (!remaining.isEmpty()) return false;
      cuts.andNot(parts[j]);
    }
    return stage == 0 || cuts.isEmpty();
  }

  GeodeShell shell(int stage) {
    return switch (stage) {
      case 1 -> GeodeShell.CORAL;
      case SALT -> GeodeShell.SALT;
      case TOOTH -> GeodeShell.DRIPSTONE;
      case CAP -> GeodeShell.BASALT;
      default -> null;
    };
  }

  String hint(int stage) {
    return switch (stage) {
      case 1 -> "Brush the peach tips • Follow the current up each coral fan";
      case SALT -> "Brush the white glint on the turquoise salt crystal";
      case TOOTH -> "Hammer the four amber teeth above the vents";
      case CAP -> "Drill each orange vent from above • Hammer the silver ring beneath it";
      default -> "Drill into the reef • Brush the sand around each find";
    };
  }

  boolean brushTarget(int stage, int i) {
    int j = group[i];
    return keys.get(i) && (stage == 1 && j < SALT || stage == SALT && j == SALT);
  }

  Stroke preview(int stage, BitSet removed, int i, Direction face, Tool tool) {
    int j = group[i];
    boolean release = switch (tool) {
      case BRUSH -> brushTarget(stage, i);
      case HAMMER -> keys.get(i) && (stage == TOOTH && j >= TOOTH && j < CAP
          || stage == CAP && j >= COLLAR && removed.get(parts[j - 4].nextSetBit(0)));
      case DRILL -> stage == CAP && j >= CAP && j < COLLAR && face == Direction.UP;
      default -> false;
    };
    return new Stroke(release ? (BitSet) parts[j].clone() : new BitSet(), 0);
  }
}
