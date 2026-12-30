package com.example.examplemod;

/**
 * A physical pixel spans 1/16 of a block. Store a whole 16³ section together so the collision
 * query for one block and the save mask for an ordinary, tall, big or massive study remain dense.
 * Section 1 starts with the extra rows used by the mineral pattern templates.
 */
record StudyGrid(int width, int height) {
  static final int EDGE = 16;
  static final int SECTION = EDGE * EDGE * EDGE;
  private static final int[] OFFSETS = new int[27], SECTIONS = new int[27];

  static {
    int n = 0;
    for (int ring = 0; ring < 3; ring++)
      for (int x = 0; x <= ring; x++)
        for (int z = 0; z <= ring; z++)
          for (int y = 0; y <= ring; y++) {
            if (Math.max(x, Math.max(y, z)) != ring) continue;
            OFFSETS[n] = (x << 4) | (y << 12) | (z << 20);
            SECTIONS[x + 3 * z + 9 * y] = n++;
          }
  }

  StudyGrid {
    if (!(width == EDGE && height >= EDGE && height <= 2 * EDGE
        || width == height && (width == 2 * EDGE || width == 3 * EDGE)))
      throw new IllegalArgumentException("Unsupported excavation dimensions");
  }

  int limit() {
    return width * width * height;
  }

  int at(int x, int y, int z) {
    if (x < 0 || x >= width || y < 0 || y >= height || z < 0 || z >= width) return -1;
    int section = SECTIONS[(x >> 4) + 3 * (z >> 4) + 9 * (y >> 4)];
    int local = section == 1
        ? x | z << 4 | (y & 15) << 8
        : (x & 15) | (y & 15) << 4 | (z & 15) << 8;
    return section * SECTION + local;
  }

  static int x(int i) {
    return (OFFSETS[i >>> 12] & 255) | (i & 15);
  }

  static int y(int i) {
    return (OFFSETS[i >>> 12] >> 8 & 255) | ((i >>> 12 == 1 ? i >> 8 : i >> 4) & 15);
  }

  static int z(int i) {
    return (OFFSETS[i >>> 12] >> 16) | ((i >>> 12 == 1 ? i >> 4 : i >> 8) & 15);
  }
}
