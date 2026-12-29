package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.BitSet;
import java.util.Random;
import java.util.SplittableRandom;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;

/**
 * A continuous rigid transform of the native 32px cutout. One texel is 3/8 of a world pixel,
 * regardless of the size of the surrounding bed. Rasterize both faces and the thickness into
 * the same grid once. Rendering, material queries, collision and tool damage use that raster.
 */
final class BuriedTip {
  private static final double PITCH = .375;
  private static final Direction[] SIDES = Direction.values();

  record Transform(double x, double y, double z, double yaw, double tilt, double roll) {
    CompoundTag save() {
      var tag = new CompoundTag();
      tag.putDouble("X", x);
      tag.putDouble("Y", y);
      tag.putDouble("Z", z);
      tag.putDouble("Yaw", yaw);
      tag.putDouble("Tilt", tilt);
      tag.putDouble("Roll", roll);
      return tag;
    }

    static Transform load(CompoundTag tag) {
      return new Transform(tag.getDoubleOr("X", Double.NaN), tag.getDoubleOr("Y", Double.NaN),
          tag.getDoubleOr("Z", Double.NaN), tag.getDoubleOr("Yaw", Double.NaN),
          tag.getDoubleOr("Tilt", Double.NaN), tag.getDoubleOr("Roll", Double.NaN));
    }

    boolean fits(int size) {
      return x > 0 && x < size && y > 0 && y < size && z > 0 && z < size
          && Math.abs(yaw) <= Math.TAU && Math.abs(tilt) <= Math.PI && Math.abs(roll) <= Math.TAU;
    }
  }

  final Transform transform;
  private final Int2IntOpenHashMap colors = new Int2IntOpenHashMap();
  final BitSet dust = new BitSet();

  private final TipArtwork art;
  private final double c, s, a, b, u, v;

  private BuriedTip(Transform transform, TipArtwork art) {
    this.transform = transform;
    this.art = art;
    c = StrictMath.cos(transform.yaw);
    s = StrictMath.sin(transform.yaw);
    a = StrictMath.cos(transform.tilt);
    b = StrictMath.sin(transform.tilt);
    u = StrictMath.cos(transform.roll);
    v = StrictMath.sin(transform.roll);
  }

  /** Project a world-space surface sample into the native art using the inverse rigid basis.
   * Fall back to a nearby rim material on stepped faces. No texture sample may remove
   * a surface, move an occupied cell or change the selection geometry. */
  int surface(int i, double x, double y, double z) {
    double dx = x - transform.x, dy = y - transform.y, dz = z - transform.z;
    double along = dx * c + dz * s;
    double down = (dz * c - dx * s) * a + dy * b;
    int col = (int) Math.floor((along * u + down * v) / PITCH + 16);
    int row = (int) Math.floor((down * u - along * v) / PITCH + 16);
    int rgb = TipRim.sample(art, col, row);
    return rgb < 0 ? color(i) : rgb;
  }

  int color(int cell) {
    return colors.get(cell) & 0xffffff;
  }

  void mark(byte[] labels, BitSet cover, int index) {
    for (int i : colors.keySet()) {
      labels[i] = (byte) (index + 1);
      cover.clear(i);
    }
    for (int i = dust.nextSetBit(0); i >= 0; i = dust.nextSetBit(i + 1))
      labels[i] = (byte) -(index + 1);
  }

  /** Sample the usable volume, including the taller ridges. Only fresh studies run this
   * search. The saved transform always goes straight to raster, even for older shallow finds. */
  static BuriedTip acrossBed(PhysicalFormation bed, TipArtwork art, long seed, byte[] occupied,
      BuriedTip previous) {
    // Keep the Massive Reef sequence stable without repeating it in a same-seed crescent.
    var random = new SplittableRandom(seed ^ 0x46d8e67ba7bd6f25L
        ^ (bed instanceof MoonstoneFormation ? 0x51c18f97L : 0));
    var interior = bed.interior(true);
    var clearance = previous == null ? null : previous.sandBounds().inflate(BRUSH_RADIUS);
    for (int attempt = 0; attempt < 512; attempt++) {
      // The tall fork is hollow after opening. Search the thick part of its dune.
      int i = bed instanceof StormglassFormation
          ? bed.grid.at(random.nextInt(5, 11), random.nextInt(3, 10), random.nextInt(5, 11))
          : random.nextInt(bed.grid.limit());
      if (!bed.rock.get(i) || bed.group(i) != 0) continue;
      var pose = new Transform(x(i) + random.nextDouble(), y(i) + random.nextDouble(),
          z(i) + random.nextDouble(), random.nextDouble(Math.TAU), random.nextDouble(Math.PI),
          random.nextDouble(Math.TAU));
      var tip = raster(bed, art, pose, occupied, interior);
      if (tip != null && tip.fitsFresh(bed, clearance)) return tip;
    }
    return null;
  }

  private boolean fitsFresh(PhysicalFormation bed, AABB clearance) {
    // Even after both are exposed, sweeping one find must leave the other's sand intact.
    if (clearance != null && clearance.intersects(sandBounds())) return false;
    return connected(bed.grid);
  }

  private AABB sandBounds() {
    int x0 = Integer.MAX_VALUE, y0 = x0, z0 = x0, x1 = 0, y1 = 0, z1 = 0;
    for (int i = dust.nextSetBit(0); i >= 0; i = dust.nextSetBit(i + 1)) {
      x0 = Math.min(x0, x(i));
      y0 = Math.min(y0, y(i));
      z0 = Math.min(z0, z(i));
      x1 = Math.max(x1, x(i));
      y1 = Math.max(y1, y(i));
      z1 = Math.max(z1, z(i));
    }
    return new AABB(x0, y0, z0, x1 + 1, y1 + 1, z1 + 1);
  }

  static BuriedTip place(PhysicalFormation bed, TipArtwork art, int index, long seed, byte[] occupied,
      BuriedTip previous) {
    var random = new Random(seed ^ 0x46d8e67ba7bd6f25L);
    var clearance = previous == null ? null : previous.sandBounds().inflate(BRUSH_RADIUS);
    int w = bed.grid.width();
    boolean tall = bed.grid.height() > w;
    // Narrow beds can need the original, sand-only margin for dense silhouettes.
    var interior = bed.interior(bed.span > 1);
    for (int attempt = 0; attempt < 96; attempt++) {
      // Bias toward a lower landing only when the preceding fits were rejected. Leave at
      // least one protective layer even on the underside. Never crop or shrink the piece.
      boolean shallow = attempt >= 64;
      double spread = shallow ? .15 : w == 16 ? 1.35 : w == 32 ? 6.5 : 3.7;
      double x = w == 48 ? (index == 0 ? 12 : 36) : w / 2.;
      double y = tall ? 6.15 : w == 16 ? 3.1 : w == 32 ? 6.1 : 9.4;
      var pose = new Transform(x + random.nextDouble(-spread, spread),
          y + random.nextDouble(-spread, spread) * (w == 48 ? 1.32 : .37),
          w / 2. + random.nextDouble(-spread, spread) * (w == 48 ? 2 : 1),
          random.nextDouble(Math.TAU), random.nextDouble(shallow ? .08 : w == 16 && !tall ? .62 : Math.PI),
          random.nextDouble(Math.TAU));
      var tip = raster(bed, art, pose, occupied, interior);
      if (tip != null && tip.fitsFresh(bed, clearance)) return tip;
    }
    // Constructive fit for a dense 28px silhouette. Counter the yaw with a near-aligned roll
    // while retaining a continuous tilt and offset. The same margin test still applies.
    double yaw = random.nextDouble(.15, Math.PI);
    double x = w == 48 ? (index == 0 ? 12 : 36) : w / 2.;
    var last = new Transform(x + random.nextDouble(-.02, .02), w == 16 ? 3.1 : w == 32 ? 6 : 9,
        w / 2. + random.nextDouble(-.02, .02), yaw, random.nextDouble(.01),
        Math.TAU - yaw + random.nextDouble(.095, .105));
    var tip = raster(bed, art, last, occupied, interior);
    return tip != null && tip.fitsFresh(bed, clearance) ? tip : null;
  }

  /** A free tip must be one solid piece. A rotated pixel can occasionally touch the rest
   * only by an edge or corner. Retry only when sealing, never reposition a saved cast. */
  private boolean connected(StudyGrid grid) {
    var reached = new BitSet();
    var queue = new int[colors.size()];
    queue[0] = colors.keySet().iterator().nextInt();
    reached.set(queue[0]);
    int size = 1;
    for (int head = 0; head < size; head++) {
      int i = queue[head];
      for (var side : SIDES) {
        int j = grid.at(x(i) + side.getStepX(), y(i) + side.getStepY(), z(i) + side.getStepZ());
        if (j < 0 || reached.get(j) || !colors.containsKey(j)) continue;
        reached.set(j);
        queue[size++] = j;
      }
    }
    return size == queue.length;
  }

  static BuriedTip raster(PhysicalFormation bed, TipArtwork art, Transform p, byte[] occupied) {
    return raster(bed, art, p, occupied, null);
  }

  private static BuriedTip raster(PhysicalFormation bed, TipArtwork art, Transform p, byte[] occupied,
      BitSet interior) {
    var grid = bed.grid;
    if (!p.fits(grid.width())) return null;
    var tip = new BuriedTip(p, art);
    for (int row = 0; row < TipArtwork.SIZE; row++) {
      for (int col = 0; col < TipArtwork.SIZE; col++) {
        int color = art.argb(col, row);
        if ((color >>> 24) == 0) continue;
        double left = (col - 15.5) * PITCH, down = (row - 15.5) * PITCH;
        double x = left * tip.u - down * tip.v, z = left * tip.v + down * tip.u;
        for (int k = -2; k <= 2; k++) {
          double d = k * PITCH;
          double back = z * tip.a - d * tip.b;
          int i = grid.at((int) Math.floor(p.x + x * tip.c - back * tip.s),
              (int) Math.floor(p.y + z * tip.b + d * tip.a),
              (int) Math.floor(p.z + x * tip.s + back * tip.c));
          if (i < 0 || !bed.rock.get(i) || bed.group(i) != 0 || occupied[i] != 0) return null;
          if (interior != null && !interior.get(i)) return null;
          tip.colors.put(i, color);
        }
      }
    }
    if (tip.colors.isEmpty()) return null;
    for (int i : tip.colors.keySet())
      for (var dir : SIDES) {
        int j = grid.at(x(i) + dir.getStepX(), y(i) + dir.getStepY(), z(i) + dir.getStepZ());
        if (j < 0 || !bed.rock.get(j) || bed.group(j) != 0 || occupied[j] != 0) return null;
        if (!tip.colors.containsKey(j)) tip.dust.set(j);
      }
    return tip;
  }

  /**
   * A hollow must never gate collection. A path through the other tip's sand is not independent.
   * Ordinary rock and the current tip's own dust can be worked away from this side.
   */
  void ventPockets(StudyGrid grid, byte[] labels, BitSet cover) {
    for (int i = dust.nextSetBit(0); i >= 0; i = dust.nextSetBit(i + 1)) {
      byte sand = labels[i];
      boolean open = false;
      for (var side : SIDES) {
        if (side == Direction.DOWN) continue;
        int j = i;
        while (j >= 0 && (labels[j] == 0 || labels[j] == sand))
          j = grid.at(x(j) + side.getStepX(), y(j) + side.getStepY(), z(j) + side.getStepZ());
        if (j < 0) {
          open = true;
          break;
        }
      }
      if (!open) {
        dust.clear(i);
        cover.clear(i);
        labels[i] = 0;
      }
    }
  }
}
