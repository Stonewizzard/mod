package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

/** Only called on rock after the shared silhouette and protective sand have been built.
 * Stable coordinates are part of the save format. Never move the tip to fit a deposit. */
public final class RegionalCover {
  private RegionalCover() {}

  static Material sample(Deposit deposit, int x, int y, int z) {
    return switch (deposit) {
      case PLAIN -> Material.ROCK;
      case ERODED -> y <= spires(x, z) ? Material.ROCK : Material.AIR;
      case DESERT -> dune(x, y, z);
      case WOODED -> thicket(x, y, z);
      default -> y > deposit.challenge.height(x, z) || deposit.challenge.hollow(x, y, z)
          ? Material.AIR : Material.ROCK;
    };
  }

  // Three irregular resistant pillars rise above intersecting saddles of soft sandstone.
  private static int spires(int x, int z) {
    int west = Math.max(Math.abs(x - 3), Math.abs(z - 3));
    int east = Math.max(Math.abs(x - 12), Math.abs(z - 3));
    int rear = Math.max(Math.abs(x - 11), Math.abs(z - 12));
    if (west <= 1 || rear <= 1) return 15;
    if (east <= 1 || west == 2) return 14;
    if (east == 2 || rear == 2) return 13;
    if (z >= 5 && z <= 10) return 12; // At least one full layer over an upright tooth.
    return 10 + (x + z / 3) % 2;
  }

  static boolean lane(int x, int z) {
    return (x >= 6 && x <= 9) || (z >= 6 && z <= 9);
  }

  // Wind carries a one-grain top layer over the north lip. Leave the other ribs exposed
  // for a second approach, and keep a safe route within one vanilla brush.
  public static int ripple(int x, int z) {
    return (x + (z < 6 ? z / 2 : 3 - (z - 6) / 3)) % 6;
  }

  private static Material dune(int x, int y, int z) {
    int crest = ripple(x, z);
    int height = 12 + (crest < 3 ? crest : 5 - crest);
    if (y > height) return Material.AIR;
    if (y == height || (z == 0 && y >= 3 + crest / 2)) return Material.DRIFT;
    return Material.ROCK;
  }

  // North-facing forked taproots and fine runners wrap around the upper ledges.
  // The larger central mat sits a full pixel in front of the interwoven lock.
  private static Material thicket(int x, int y, int z) {
    if (z == 1 && x >= 5 && x <= 10 && y >= 7 && y <= 11) return Material.BRAID;
    if (z == 0) {
      int dx = Math.abs(2 * x - 15);
      if (dx <= 5 && y >= 7 && y <= 11) return Material.ROOT;
      if (y >= 10 && Math.abs(dx - (2 * y - 18)) <= 2) return Material.ROOT;
      if (y >= 2 && y <= 8 && Math.abs(dx - (10 - y)) <= 1) return Material.ROOT;
      if (y >= 5 && y <= 8 && Math.abs(dx - (20 - 2 * y)) <= 1) return Material.ROOT;
    }
    if (y == 15 && (Math.abs(x - 4 - z / 5) <= 1 || x == 12 - z / 4
        || z == 3 + x / 3 || z == 12 - x / 4)) return Material.ROOT;
    if ((x == 0 || x == 15) && y >= 6 && (z == 2 + (14 - y) / 2 || z == y - 2))
      return Material.ROOT;
    return Material.ROCK;
  }
}
