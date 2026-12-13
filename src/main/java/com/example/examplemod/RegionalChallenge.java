package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.BitSet;
import net.minecraft.core.Direction;

/**
 * Geological rules for the experimental shells. Every cue and latch derives from the rock still
 * present. Nothing depends on the player's current biome, world time or order of packet delivery.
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
      "Hammer the four gold keystones to lift cracked plates"),
  FROSTBOUND(0x215399, 0x458adb, 0x8ce1ff, 0xf3ffff,
      "Drill white bubbles on the four sides to vent the ice"),
  RIVERBED(0x364e54, 0x627575, 0xa49175, 0x9be8da,
      "Brush the turquoise bank • Follow the current up the steps"),
  AMBER(0x753928, 0xb6541a, 0xf39a20, 0xffed81,
      "Brush both gold bands to expose the resin for a Sapwing"),
  BASALT(0x25253a, 0x48455d, 0x8c8999, 0xff8245,
      "Drill each hot pillar from above • Hammer its exposed silver collar"),
  CINDER(0x4a1e2a, 0x892732, 0xe64a1c, 0xffcc42,
      "Hammer the bright crater rim • Drill into the exposed furnace"),
  WHISPERING(0x38283a, 0x695766, 0xd7bda0, 0x75fff3,
      "Hammer the singing pipes from shortest to tallest • Follow the blue note"),
  BROOD(0x321529, 0x731941, 0xd74862, 0xffbc74,
      "Drill into the gold nest from above to open a vent for a Cindercoil"),
  MIRROR(0x352956, 0x6c5f9a, 0x949bd6, 0xe0ffff,
      "The drill also bores from the opposite face • Hammer for a single strike"),
  ORBIT(0x261d41, 0x55437d, 0xb072e5, 0xffd7ff,
      "Hammer the crown for a four-way shock • Watch the entire preview for red"),
  VOID(0x211535, 0x402457, 0x78c8b8, 0xb9ffdf,
      "Brush the mint islands • Drill the dark void between them"),
  STARFALL(0x21213f, 0x3b3c79, 0x7952bb, 0xffea95,
      "Hammer all three fallen stars to wake the Orbit ray");

  private final int shadow, stone, ridge, signal;
  private final String guide;

  RegionalChallenge(int shadow, int stone, int ridge, int signal, String guide) {
    this.shadow = shadow;
    this.stone = stone;
    this.ridge = ridge;
    this.signal = signal;
    this.guide = guide;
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
      case BROOD -> r < 2 ? 12 : r < 4 ? 15 : 13;
      case MIRROR -> 15 - radius(x) / 2;
      case ORBIT -> r % 3 == 0 ? 15 : 13;
      case VOID -> 12 + (x / 4 + z / 4 * 3) % 4;
      case STARFALL -> star(x, z) >= 0 ? 15 : 12;
    };
  }

  private static boolean band(int x) {
    return x == 3 || x == 4 || x == 11 || x == 12;
  }

  private static boolean pipe(int x, int z) {
    return x >= 2 && x <= 13 && x % 4 != 1 && radius(z) <= 2;
  }

  private static int star(int x, int z) {
    if (Math.abs(x - 8) + Math.abs(z - 4) <= 2) return 0;
    if (Math.abs(x - 4) + Math.abs(z - 11) <= 2) return 1;
    if (Math.abs(x - 11) + Math.abs(z - 11) <= 2) return 2;
    return -1;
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

  private static int vent(int x, int z) {
    return radius(x) > radius(z) ? (x < 8 ? 0 : 1) : (z < 8 ? 2 : 3);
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
      case FAULTED, BASALT -> rock(v, 4, 12, 4) || rock(v, 11, 12, 4)
          || rock(v, 4, 12, 11) || rock(v, 11, 12, 11);
      case FROSTBOUND -> rock(v, 0, 9, 8) || rock(v, 15, 9, 8)
          || rock(v, 8, 9, 0) || rock(v, 8, 9, 15);
      case RIVERBED -> rock(v, 8, 12, 13);
      case BROOD -> rock(v, 4, 12, 4);
      case MICA, AMBER, WHISPERING, STARFALL, CINDER -> rock(v, 8, 12, 8);
      default -> false;
    };
  }

  boolean ready(SpecimenVolume v) {
    if (v.hardened() || v.deposit().challenge != this || !capped(v)) return false;
    return switch (this) {
      case AMBER -> !rock(v, 4, 14, 8) && !rock(v, 11, 14, 8);
      case BROOD -> !rock(v, 8, 12, 8);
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
    return new SpecimenVolume(removed.toByteArray(), 100 - v.condition(), false, v.crust(),
        v.pose(), v.deposit(), false);
  }

  String hint(SpecimenVolume v) {
    if (ready(v)) {
      String helper = this == AMBER ? "Sapwing" : this == BROOD ? "Cindercoil" : "Orbit ray";
      return helper + " needed • Creative test: use with empty hands";
    }
    return switch (this) {
      case SALT, SHALE, MIRROR, ORBIT, VOID -> guide;
      default -> !capped(v) ? "Seal open • Drill the stone • Brush pale sand"
          : this == CINDER && !rock(v, 12, 14, 8) ? "Drill the glowing crater floor" : guide;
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
      case SALT -> salt(i) ? (x + y / 2 + z) % 4 == 0 ? ridge : signal : base;
      case SHALE -> sheet(i) % 3 == 0 ? signal : sheet(i) % 3 == 1 ? shadow : stone;
      case MICA -> y < 12 ? base : r / 2 == petal(v) ? signal : r % 2 == 0 ? ridge : stone;
      case FAULTED -> y < 12 ? base : pillar(x, z) <= 1 ? signal : pillar(x, z) == 3 ? shadow : ridge;
      case FROSTBOUND -> bubble(i) ? signal : y > 10 ? ridge : base;
      case RIVERBED -> y < 12 ? base : z / 4 == bank(v) ? signal : (x / 3 + z / 2) % 2 == 0 ? ridge : stone;
      case AMBER -> y >= 14 ? signal : band(x) ? ridge : base;
      case BASALT -> y >= 14 ? signal : y == 13 && pillar(x, z) < 3 ? ridge : base;
      case CINDER -> y >= 13 || y == 12 && !rock(v, 12, 14, 8) ? signal : y == 12 ? shadow : base;
      case WHISPERING -> y <= 12 ? base : (x - 2) / 4 == note(v) ? signal : ridge;
      case BROOD -> y == 12 && r < 2 ? signal : y >= 14 ? ridge : base;
      case MIRROR -> radius(x) <= 1 || y == 7 || y == 8 ? signal : radius(z) % 2 == 0 ? stone : ridge;
      case ORBIT -> r % 3 == 0 ? (y % 4 == 0 ? signal : ridge) : base;
      case VOID -> island(i) ? y % 4 == 3 ? signal : ridge : x % 4 == 0 ? shadow : stone;
      case STARFALL -> y >= 13 ? signal : r == 6 ? ridge : base;
    };
  }

  Stroke preview(SpecimenVolume v, int hit, Direction face, Tool tool) {
    if (tool == Tool.NONE || tool == Tool.LENS) return new Stroke(new BitSet(), 0);
    if (capped(v)) return open(v, hit, face, tool);
    if (this == SALT && salt(hit)) {
      // Dissolve one visible wet face at a time. No reaching through to the far side.
      return select(v, tool == Tool.BRUSH, i -> salt(i) && v.visibleFrom(i, face));
    }
    if (this == VOID && island(hit)) {
      return select(v, tool == Tool.BRUSH, i -> x(i) / 4 == x(hit) / 4
          && y(i) / 4 == y(hit) / 4 && z(i) / 4 == z(hit) / 4);
    }
    if (this == SHALE && sheet(hit) % 3 == 0 && tool == Tool.HAMMER) {
      return select(v, true, i -> sheet(i) == sheet(hit));
    }

    var stroke = v.ordinary(hit, face, tool);
    if (this == SALT || this == VOID) {
      // A wide stroke may graze, but never consume, a brush-only patch.
      var cells = stroke.cells();
      for (int i = cells.nextSetBit(0); i >= 0; i = cells.nextSetBit(i + 1))
        if (this == SALT ? salt(i) : island(i)) cells.clear(i);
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
      case MICA -> {
        int n = petal(v);
        yield select(v, brush && y >= 12 && radius(x, z) / 2 == n,
            i -> y(i) >= 12 && radius(x(i), z(i)) / 2 == n);
      }
      case FAULTED -> select(v, hammer && y >= 12 && pillar(x, z) <= 1,
          i -> y(i) >= 12 && plate(x(i), z(i)) == quadrant);
      case FROSTBOUND -> select(v, drill && bubble(hit) && face.getAxis() != Direction.Axis.Y,
          i -> (y(i) >= 12 || bubble(i)) && vent(x(i), z(i)) == vent(x, z));
      case RIVERBED -> {
        int n = bank(v);
        yield select(v, brush && y >= 12 && z / 4 == n, i -> y(i) >= 12 && z(i) / 4 == n);
      }
      case AMBER -> select(v, brush && y >= 14, i -> y(i) >= 14 && x(i) / 8 == x / 8);
      case BASALT -> {
        boolean hot = rock(v, x / 8 * 8 + 4, 14, z / 8 * 8 + 4);
        yield select(v, hot ? drill && y >= 14 && face == Direction.UP
                : hammer && y == 13 && pillar(x, z) < 3,
            i -> y(i) >= (hot ? 14 : 12) && plate(x(i), z(i)) == quadrant);
      }
      case CINDER -> {
        boolean rim = rock(v, 12, 14, 8);
        yield select(v, rim ? hammer && y >= 13 : drill && y == 12,
            i -> y(i) >= (rim ? 13 : 12));
      }
      case WHISPERING -> {
        int next = note(v);
        yield select(v, hammer && y >= 13 && (x - 2) / 4 == next,
            i -> next == 2 ? y(i) >= 12 : y(i) >= 13 && (x(i) - 2) / 4 == next);
      }
      case BROOD -> select(v, drill && face == Direction.UP && y == 12 && radius(x, z) < 2,
          i -> y(i) >= 12 && radius(x(i), z(i)) < 2);
      case STARFALL -> select(v, hammer && y >= 13,
          i -> y(i) >= 13 && star(x(i), z(i)) == star(x, z));
      default -> throw new IllegalStateException("No cap for " + this);
    };
  }
}
