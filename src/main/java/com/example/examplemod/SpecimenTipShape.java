package com.example.examplemod;

import com.example.examplemod.SpecimenVolume.Crust;
import com.example.examplemod.SpecimenVolume.Material;
import com.example.examplemod.SpecimenVolume.Pose;

/** Voxel profiles of the left pickaxe tip. Rows run from spine to tooth in the flat view. */
final class SpecimenTipShape {
  // Worn silver edge, gold binding, bronze ribs and a two-tone verdigris channel.
  // Keep these profiles stable. Existing cuts are indexed against the original cells.
  private static final String[] LEFT = {
    "......GGSGG",
    "....GGBttTB",
    "...GSttTTtB",
    "..GStTtBtGG",
    "..SttBGBBBG",
    ".GStGBB....",
    ".StBB......",
    ".StB.......",
    ".GB........",
    "SG.........",
    "S.........."
  };

  // Resting on the tooth and the heel, with the concave edge facing the ground.
  private static final String[] ARCH = {
    "....GSSGG...",
    "..GSStttTGB.",
    ".GSBtTTtttGB",
    ".StGBBttTtGB",
    "SG...BGGBtGB",
    "S.......BBGB"
  };

  private SpecimenTipShape() {}

  /** Fraction of the visible cast from the convex cutting edge to the concave inner edge. */
  static double profileDepth(boolean arch, double u, double v) {
    var rows = arch ? ARCH : LEFT;
    int col = Math.clamp((int) Math.floor(u), 0, rows[0].length() - 1);
    int top = 0, bottom = rows.length;
    while (top < bottom && rows[top].charAt(col) == '.') top++;
    while (bottom > top && rows[bottom - 1].charAt(col) == '.') bottom--;
    return (v - top) / Math.max(1, bottom - top);
  }

  static Material sample(int x, int y, int z, Crust crust, Pose pose) {
    var inclusion = switch (pose) {
      case FLAT -> profile(LEFT, x - 3, z - 2, y / 2);
      // Turn the socket down onto the stand. Center the edge between z=7 and z=8.
      case UPRIGHT -> profile(LEFT, 10 - y, 13 - x, Math.max(7 - z, z - 8));
      case DIAGONAL -> {
        int spine = 11 - (x - 1) / 2;
        yield profile(ARCH, x - 2, 5 - y, Math.max(spine - z, z - spine - 1));
      }
      case CORE -> throw new IllegalArgumentException("Expected a tip pose");
    };
    if (inclusion != Material.AIR) return inclusion;

    // Keep at least two layers above the highest edge in compact samples. The broad clay
    // shell leaves more room overhead and retains the Badlands shoulder profile.
    int top = crust == Crust.BADLANDS ? 15 : pose == Pose.UPRIGHT ? 13 : 8;
    if (y > top) return Material.AIR;
    int a = Math.max(7 - x, x - 8), b = Math.max(7 - z, z - 8);
    int bevel = y == top ? 1 : 0;
    int corner = crust == Crust.BADLANDS ? 13 : 12;
    return Math.max(a, b) > 7 - bevel || a + b > corner - bevel * 2
        ? Material.AIR
        : Material.ROCK;
  }

  // A two-pixel cutting edge widens to a four-pixel cast socket.
  private static Material profile(String[] rows, int u, int v, int depth) {
    if (v < 0 || v >= rows.length || u < 0 || u >= rows[v].length() || depth > 1)
      return Material.AIR;
    char mark = rows[v].charAt(u);
    if (depth == 1 && (u < 2 || rows[v].charAt(u - 1) == '.')) return Material.AIR;
    return switch (mark) {
      case 'S' -> Material.STEEL;
      case 'G' -> Material.GOLD;
      case 'B' -> Material.BRONZE;
      case 't' -> Material.PATINA;
      case 'T' -> Material.VERDIGRIS;
      default -> Material.AIR;
    };
  }
}
