package com.example.examplemod;

import java.util.ArrayList;
import java.util.List;

import static com.example.examplemod.BellMotion.*;

/** The arch, its forked buttress and the stepped resin inlay share one set of cross sections. */
final class BellBough {
  private static final String BARK = "pale_oak_log", END = "pale_oak_log_top",
      SPLIT = "dark_oak_log", RESIN = "quartz_block_side";
  // Centre, width across the arch and depth. The back stem disappears inside the elbow.
  private static final double[][] BACK = {
      {-50,7,3,10.8,10}, {-51,19,7,9.8,10.7}, {-48,30,8,9.55,9.8},
      {-44,37,9,8.6,8.9}, {-41,49,5,8.92,9.02}, {-35,61,4.1,7.65,8.52}
  };
  private static final double[][] ARCH = {
      {-43,5,2,21,21}, {-37.45,18,1.55,19.6,19.7}, {-40.4,28,1,18.8,18.1},
      {-48.4,38,1.1,17.6,15.4}, {-49,46,1.8,16.7,15.6}, {-45.6,54,1.5,15.6,14.65},
      {-35.8,60.1,1,14.5,14.3}, {-26.3,69,.4,13.3,13.9}, {-15.3,79.5,.3,12.7,13.2},
      {-7.1,82.7,0,12.55,12.86}, {4.4,83.4,.54,12.37,12.76}, {17.6,81.85,.82,11.5,11.8},
      {29,78,.4,10.2,10.05}, {44,77,0,8.8,9.3}, {54,81,1,6,6.5}
  };
  // Centre, half-width across the root and height. Both tips end inside cushions of moss.
  private static final double[][] ROOT = {
      {-42.8,11.2,1.5,6.8,11}, {-46.6,7.3,-10.1,5.65,8.28}, {-45.6,4.15,-18.3,4.45,6.2},
      {-41.4,2.9,-22.1,3.41,4.4}, {-33.8,1.46,-25.1,2,2.2}, {-28.5,.42,-26.05,.67,.56}
  };
  private static final double[][] FORK = {
      {-46.4,7.28,-9.3,4.12,8.07}, {-51.7,4.2,-14.9,3.65,5.65},
      {-56.9,2.14,-18.2,2.13,3.43}, {-59.3,.53,-20.9,.94,.76}
  };
  private static final double[][] TRUNK_PROFILE = {
      {-.64,-1}, {.64,-1}, {1,-.61}, {1,.61}, {.64,1}, {-.64,1}, {-1,.61}, {-1,-.61}
  };
  private static final double[][] ROOT_PROFILE = {
      {-.59,1}, {.59,1}, {1,.45}, {1,-.64}, {.7,-1}, {-.7,-1}, {-1,-.64}, {-1,.45}
  };

  // One strip per bend, read from the ground up. The gap at the hinge is bare bark.
  // ':' is the dark split, 'r' shaded resin, 'o' the warm face and '+' a glint.
  private static final String[] VEIN = {
      "........... ........... ........... ........... ........... ........... "
          + "........... ........... ...:o...... ...:o...... ....ro:.... ....:+o.... "
          + "....:oo.... .....o:....",
      ".....o:.... .....or.... .....:+o... ......oo:.. ......o:... ......rrr.. "
          + "......:.:o. ......:..r. ........... .....r:....",
      "....:o:.... ....ro..... ....o:..... ....o:..... ...ro...... ...o+:..... "
          + "...:oo..... ....o:..... ...oo:..... ...r:...... ..:o...r... ..:o...o... "
          + "...ro......",
      "...:o...... ....r:..... .....:..... ........... ........... ....r...... "
          + "....:...... ....:o.....",
      "....ro..... ....o:..... ...ro:..... ..ro+:..... ..r:oo..... .:o.:o..... "
          + ".:..:o..... ....:or.... .....oo....",
      ".....o:.... ....ro:.... ....+:..... ....o:..... ....o...... ....oo..... "
          + ".....r:.... .....:o.... ......o.... ......o:... .....r+:... .....oo....",
      ".....o:.... ....ro:.... ....o+:.... ....ooo.... ....:o:r... .....o.:o.. "
          + ".....r..r.. ....:r..... ....o:..... ....o...... ....:...... ........... "
          + ".....r.....",
      ".....o:.... .....oo.... .....:o.... .....:o.... .....ro.... ....:o..... "
          + "....ro..... ....+:..... ....o:..... ....or..... .....o..... .....r:.... "
          + "......:.... ....r...... ....o......",
      "....r...... ....:...... ........... .....r..... .....r..... ........... "
          + "........... ........... ...........",
      "",
      "........... ........... ....r...... ........... ....r...... ....o:..... "
          + "....ro:.... .....o:.... .....o..... .....o..... ....:+r.... ....:o..... "
          + ".....o.....",
      ".....o..... ....ro..... ....o:..... ....o:..... ....r...... .....r..... "
          + ".....o..... .....r:.... ......:.... ........... ........... ...........",
      "........... ........... ........... ........... ........... ........... "
          + ".....r..... .....o..... .....r..... ........... ........... ........... "
          + "......r.... .....:o.... .....ro....",
      ".....o:.... ....ro..... ....r...... .....r..... ........... .....r..... "
          + "........... ........... ........... ........... ..........."
  };

  private record Point(double x, double y, double z) {
    Point offset(Point end, double pixels) {
      double fraction = .5 + pixels / Math.hypot(end.x - x, end.y - y);
      return new Point(x + (end.x - x) * fraction, y + (end.y - y) * fraction, z);
    }

    double cross(Point p, Point q) {
      return (p.x - x) * (q.y - y) - (p.y - y) * (q.x - x);
    }
  }

  private record Face(String material, int base, int hot, float step, float[] corners) {
    int color(float t) {
      if (hot == 0) return base;
      if (t == 0) return -base;
      float delay = Math.abs(5.56F - step) * .114F;
      float heat = Math.max(pulse(t, .49F + step * .145F, .19F), pulse(t, 1 + step * .145F, .17F));
      return -blend(base, hot, Math.max(heat, pulse(t - IMPACT, .78F + delay, .158F)));
    }
  }

  // Bake bends and inlay once. Only the light travelling along the grain changes per frame.
  private static final Face[] FACES = bake();

  static void build(WorkshopGeometry m, float t) {
    String material = null;
    for (Face face : FACES) {
      if (!face.material.equals(material)) {
        material = face.material;
        m.material(material);
      }
      m.quad(face.color(t), face.corners);
    }
  }

  private static Face[] bake() {
    List<Face> faces = new ArrayList<>();
    sweep(faces, BACK, false, 0xd3d2d2);
    Point[][] arch = sweep(faces, ARCH, false, 0xffffff);
    for (int k = 0; k < VEIN.length; k++) {
      if (!VEIN[k].isEmpty()) inlay(faces, arch, k);
    }
    sweep(faces, ROOT, true, 0xeaeff4);
    sweep(faces, FORK, true, 0xeaeff4);
    return faces.toArray(Face[]::new);
  }

  private static float[] corners(Point a, Point b, Point c, Point d) {
    return new float[] {(float)a.x, (float)a.y, (float)a.z, (float)b.x, (float)b.y, (float)b.z,
        (float)c.x, (float)c.y, (float)c.z, (float)d.x, (float)d.y, (float)d.z};
  }

  private static Point[][] sweep(List<Face> faces, double[][] track, boolean root, int color) {
    Point[][] rings = new Point[track.length][8];
    for (int i = 0; i < track.length; i++) {
      double[] p = track[i], lo = track[Math.max(0, i - 1)], hi = track[Math.min(track.length - 1, i + 1)];
      // Roots bend over the ground in XZ. The arch bends in the vertical XY plane.
      int axis = root ? 2 : 1;
      double dx = hi[0] - lo[0], dy = hi[axis] - lo[axis];
      double length = Math.hypot(dx, dy);
      double u = dy / length, v = -dx / length;
      if (!root && i == 0) { u = 1; v = 0; }
      for (int j = 0; j < 8; j++) {
        double[] corner = (root ? ROOT_PROFILE : TRUNK_PROFILE)[j];
        double w = p[3] * corner[0], depth = p[4] * corner[1] / 2;
        rings[i][j] = root
            ? new Point(p[0] - w*u, p[1] + depth, p[2] - w*v)
            : new Point(p[0] + w*u/2, p[1] + w*v/2, p[2] + depth);
      }
      if (i == 0) continue;
      Point[] a = rings[i-1], b = rings[i];
      for (int j = 0; j < 8; j++) {
        int k = (j + 1) % 8;
        float[] side = root ? corners(a[j], a[k], b[k], b[j]) : corners(a[j], b[j], b[k], a[k]);
        faces.add(new Face(BARK, color, 0, 0, side));
      }
    }
    if (!root) {
      for (int i : new int[] {0, track.length - 1}) {
        double[] p = track[i];
        Point center = new Point(p[0], p[1], p[2]);
        Point[] ring = rings[i];
        for (int j = 0; j < 8; j += 2) {
          int k = i == 0 ? j : 7 - j, dir = i == 0 ? 1 : -1;
          faces.add(new Face(END, color, 0, 0,
              corners(center, ring[k], ring[k + dir], ring[Math.floorMod(k + 2*dir, 8)])));
        }
      }
    }
    return rings;
  }

  /** Interpolate depth on the actual triangles of the twisting front face, split along AC. */
  private record Panel(Point a, Point b, Point c, Point d) {
    Point at(double along, double across) {
      Point lo = a.offset(d, across), hi = b.offset(c, across);
      Point p = new Point(lo.x + (hi.x-lo.x)*along, lo.y + (hi.y-lo.y)*along, 0);
      double depth = a.cross(c, p) * a.cross(c, b) >= 0
          ? (a.cross(p, b) + a.cross(c, p)) / a.cross(c, b)
          : a.cross(p, d) / a.cross(c, d);
      return new Point(p.x, p.y, a.z + (b.z - a.z) * depth - .078);
    }
  }

  private static void inlay(List<Face> faces, Point[][] arch, int k) {
    Panel panel = new Panel(arch[k][0], arch[k+1][0], arch[k+1][1], arch[k][1]);
    String[] rows = VEIN[k].split(" ");
    char[][] pixels = new char[rows.length][];
    for (int i = 0; i < rows.length; i++) pixels[i] = rows[i].toCharArray();
    for (int i = 0; i < rows.length; i++) {
      for (int j = 0; j < pixels[i].length; j++) {
        char pixel = pixels[i][j];
        if (pixel == '.') continue;
        // Join like colours across at most three rows to preserve the pulse along the grain.
        int right = j + 1, top = i + 1;
        while (right < pixels[i].length && pixels[i][right] == pixel) right++;
        extend: while (top < rows.length && top < i + 3) {
          for (int x = j; x < right; x++) if (pixels[top][x] != pixel) break extend;
          top++;
        }
        for (int y = i; y < top; y++) java.util.Arrays.fill(pixels[y], j, right, '.');
        double lo = (double)i / rows.length, hi = (double)top / rows.length;
        float[] pts = corners(panel.at(lo, j-5.5), panel.at(hi, j-5.5),
            panel.at(hi, right-5.5), panel.at(lo, right-5.5));
        float step = (float)((k + lo) * .603);
        faces.add(switch (pixel) {
          case ':' -> new Face(SPLIT, 0xad826d, 0, 0, pts);
          case 'r' -> new Face(RESIN, 0x973712, 0xeb8727, step, pts);
          case 'o' -> new Face(RESIN, 0xc84f0c, 0xffdb69, step, pts);
          case '+' -> new Face(RESIN, 0xf38c21, 0xfff4ad, step, pts);
          default -> throw new IllegalStateException("Unknown resin mark " + pixel);
        });
      }
    }
  }
}
