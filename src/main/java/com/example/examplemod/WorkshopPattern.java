package com.example.examplemod;

import static com.example.examplemod.WorkshopPort.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Read the rows from the front, left to right, bottom to top. The central rune is the origin.
 * Only required cells participate. A missing chunk never triggers a synchronous load. */
public final class WorkshopPattern {
  public record Cell(int x, int y, int z, char symbol) {
    public BlockPos at(BlockPos origin, Direction front) {
      return origin.relative(front.getCounterClockWise(), x).relative(front, -z).above(y);
    }

    BlockPos origin(BlockPos pos, Direction front) {
      return pos.relative(front.getClockWise(), x).relative(front, z).below(y);
    }

    boolean frame() {
      return "#grbvtashclqeopd".indexOf(symbol) >= 0;
    }

    WorkshopPort port() {
      return switch (symbol) {
        case '@' -> TARGET;
        case 'h', 'H' -> HOT;
        case 'c', 'C' -> COLD;
        case 'o', 'O' -> DONOR;
        case 'l', 'L' -> LEFT;
        case 'q', 'R' -> RIGHT;
        case 'p', 'P' -> PULL;
        case 'd', 'D' -> SELECT;
        default -> FRAME;
      };
    }

    BlockState state(WorkshopKind kind, Direction front) {
      if (symbol == '@') return WorkshopContent.RUNES.get(kind).get().defaultBlockState()
          .setValue(WorkshopBlock.FACING, front);
      if (symbol == '=' || symbol == 'e') return WorkshopContent.SLUICE.get().defaultBlockState()
          .setValue(WorkshopSluice.AXIS, front.getClockWise().getAxis());
      if (port() != FRAME) {
        Block block = switch (port()) {
          case HOT, COLD, DONOR -> WorkshopContent.INTAKE.get();
          case SELECT -> WorkshopContent.DIAL.get();
          default -> WorkshopContent.VALVE.get();
        };
        return block.defaultBlockState().setValue(WorkshopBlock.FACING, front);
      }
      return switch (symbol) {
        case '_' -> Blocks.AIR.defaultBlockState();
        case '#' -> AncientAnvilContent.RUNESTONE.get().defaultBlockState();
        case 'g' -> RuneglassContent.get("clear").defaultBlockState();
        case 'r' -> RuneglassContent.get("red").defaultBlockState();
        case 'b' -> RuneglassContent.get("blue").defaultBlockState();
        case 'v' -> RuneglassContent.get("purple").defaultBlockState();
        case 't' -> RuneglassContent.get("tinted").defaultBlockState();
        case 'a' -> RuneglassContent.get("cyan").defaultBlockState();
        case 's' -> Blocks.SCULK.defaultBlockState();
        case 'w' -> Blocks.WATER.defaultBlockState();
        default -> throw new IllegalArgumentException("Unknown workshop cell " + symbol);
      };
    }
  }

  public final WorkshopKind kind;
  public final int layout;
  public final List<Cell> cells;

  private WorkshopPattern(WorkshopKind kind, int layout, int left, int front, String... layers) {
    this.kind = kind;
    this.layout = layout;
    int base = 0;
    for (int i = 0; i < layers.length; i++) if (layers[i].contains("@")) base = i;
    List<Cell> positions = new ArrayList<>();
    for (int y = 0; y < layers.length; y++) {
      var rows = layers[y].split("/");
      for (int z = 0; z < rows.length; z++) {
        for (int x = 0; x < rows[z].length(); x++) {
          char marker = rows[z].charAt(x);
          if (marker != '.') positions.add(new Cell(x - left, y - base, z - front, marker));
        }
      }
    }
    cells = List.copyOf(positions);
    if (cells.stream().filter(c -> c.symbol == '@').count() != 1
        || !cells.contains(new Cell(0, 0, 0, '@')))
      throw new IllegalStateException("Missing central rune for " + kind);
  }

  private static WorkshopPattern plan(WorkshopKind kind, int left, int front, String... layers) {
    return new WorkshopPattern(kind, 0, left, front, layers);
  }

  private static final String BELL_LAYER = "_________/_________/_________/_________/_________";

  private static final String ENGINE_LAYER = "________/________/________/________";

  static final List<WorkshopPattern> ALL = List.of(
      plan(WorkshopKind.FOUNDRY, 6, 1,
          "###.......###/###.##@##.###/###.#####.###",
          "....L...R..../.H====_====C./#r#.##g##.#b#",
          "....#...#..../._..#...#.._./.r..#...#..b."),
      plan(WorkshopKind.STILL, 1, 1,
          "......./#@#.###/###.###",
          "..P..../D_#.#O#/###.#r#",
          "..#..../#g#..g./#g#....",
          "......./#g#..g./#g#....",
          "......./#g====./###....",
          "......./###..../......."),
      plan(WorkshopKind.BATH, 2, 1,
          "...../##@##/#####/#bbb#/#####",
          "...P./#g_g#/#ggg#/#www#/#####",
          "...#./...#./...../...../.aga."),
      plan(WorkshopKind.UNVEILER, 2, 1,
          "...../##@##/.###.",
          "...P./.D_#./.#g#.",
          "...#./.g.g./.#v#.",
          "...../..g../.###."),
      plan(WorkshopKind.TRANSFER, 4, 1,
          "......./###.@##/#######",
          ".....P./.O==_D./#r#.###",
          ".....#./._...#./.r..###"),
      plan(WorkshopKind.INFLUENCE, 2, 1,
          "...../##@##/#####",
          "...P./rD_#v/#r.v#",
          "...#./r..#v/#r.v#",
          "...../#...#/##.##"),
      plan(WorkshopKind.SCULK, 2, 1,
          "...../#s@s#/##s##",
          "...P./t._#t/#sas#",
          "...#./t..#t/#tat#",
          "...../##a##/.###."),
      // The same eight stones and four panes draw two different circuits around the rune.
      new WorkshopPattern(WorkshopKind.ARRAY, 0, 2, 2,
          ".#g#./#...#/g.@.g/#...#/.#g#.",
          "...../...P./.._#./...../.....",
          "...../...#./...#./...../....."),
      new WorkshopPattern(WorkshopKind.ARRAY, 1, 2, 2,
          "..g../.###./g#@#g/.###./..g..",
          "...../...P./.._#./...../.....",
          "...../...#./...#./...../....."),
      // Append only. The original nine layouts own persisted frame indices.
      // Lowercase fittings and sluices become part of the guardian when it forms.
      new WorkshopPattern(WorkshopKind.FOUNDRY, 1, 5, 1,
          ".._#####c##/#h###@#####/###########/#####..###./#####......",
          ".._____##q./.l__ggg#b##/.####__####/.####..###./.####......",
          "..______###/.r##____###/.#rr#___###/.####....#./.####......",
          ".________#_/.####___##_/.####____#./.####....#./.####......",
          ".________../.##eeeee###/.####....../.###......./.###......."),
      // New frame indices always follow the entire Guardian Foundry.
      new WorkshopPattern(WorkshopKind.STILL, 1, 2, 1,
          "########./##@#####./########.",
          ".d#p.#o#./#####rr#./########.",
          "##g#.#_#_/##g###g#./##g###_#.",
          "##g#.###_/##g###g#./##g###_#.",
          "####.###./##geeee##/#########",
          "........./#####..../#####...."),
      // Five receding terraces support a raised offering and an enclosed rear sanctuary.
      new WorkshopPattern(WorkshopKind.SCULK, 1, 6, 6,
          "as##########a/s############/s############/s############/s############/s############/s#####s#####s/############s/############s/############s/############s/############s/a###########a",
          "_____________/_ts########t_/_s##########_/_s##########_/_s##########_/_s##########_/_s####s####s_/_##########s_/_##########s_/_##########s_/_##########s_/_t#########t_/_____________",
          "...._____..../.___________./._as######a_./._s########_./._s########_./._s########_./._s###s###s_./._########s_./._########s_./._########s_./._a#######a_./.___________./.............",
          "...._____..../...._____..../.._________../.._ts####t_../.._s######_../.._s######_../.._s##s##s_../.._######s_../.._######s_../.._t#####t_../.._________../............./.............",
          "...._____..../...._____..../...._____..../..._______.../..._as##a_.../..._s####_.../..._s#s#s_.../..._####s_.../..._a###a_.../..._______.../............./............./.............",
          "............./............./...._____..../...._____..../...._____..../...._____..../....#s@a#..../....##t##..../....##t##..../............./............./............./.............",
          "............./............./...._____..../...._____..../...._____..../...._____..../...._____..../....#sas#..../....#sas#..../............./............./............./.............",
          "............./............./............./............./............./...._____..../...._____..../...._____..../....#ata#..../............./............./............./............."),
      // Each new array pair has its own structure. Even layouts glean, odd layouts mend.
      new WorkshopPattern(WorkshopKind.ARRAY, 2, 3, 2,
          "..#g#../.#...#./.g.@.g./.#####./..###..",
          "......./....P../..._.../..###../..###..",
          "......./..a.a../.a...a./...##../...##..",
          "......./.#####./a#####a/.#####./..###..",
          "......./..###../.#####./.#####./..###.."),
      new WorkshopPattern(WorkshopKind.ARRAY, 3, 2, 2,
          "..g../..#../g#@#g/#####/..#..",
          "...../...P./.#_##/##r##/.....",
          "...../...#./.#.##/#####/.....",
          "...../...../...../.###./....."),
      new WorkshopPattern(WorkshopKind.ARRAY, 4, 2, 2,
          "...../#...#/##@##/#####/.###.",
          "...../#..P#/#._.#/#aga#/.....",
          "...../#..##/#...#/#aga#/.....",
          "...../...../#...#/#aga#/.....",
          "...../...../...../.#g#./....."),
      new WorkshopPattern(WorkshopKind.ARRAY, 5, 2, 2,
          "...../#...#/##@##/#...#/.###.",
          "...../#..P#/#g_g#/#r#r#/.###.",
          "...../##.##/.#.#./#####/.#r#.",
          "...../...../...../.#r#./..#.."),
      // A fitted transfer forge. Keep the early open channel for saved machines.
      new WorkshopPattern(WorkshopKind.TRANSFER, 1, 4, 1,
          "......./####@##/#######/.#####.",
          ".....p./.oee_d./#######/.#####.",
          ".....#./.gggg#./#######/..###..",
          "......./.##g##./#######/..###..",
          "......./......./..#g#../......."),
      // Odd array numbers are repair stations. New cells follow the previous review's pieces.
      new WorkshopPattern(WorkshopKind.ARRAY, 7, 2, 2,
          "..g../..#../g#@#g/#####/..#..",
          "...../...P./.#_##/##r##/.....",
          "...../...#./.#r##/#####/.....",
          "...../...../...../.###./....."),
      new WorkshopPattern(WorkshopKind.ARRAY, 9, 2, 2,
          "...../#...#/##@##/#####/.###.",
          "...../#..P#/#g_g#/#r#r#/.###.",
          "...../##.##/.#r#./#####/.#r#.",
          "...../...../.###./.#r#./.###.",
          "...../...../...../.#.#./.#.#."),
      // Keep the shallow trough and earlier table at their original frame indices.
      new WorkshopPattern(WorkshopKind.BATH, 1, 2, 1,
          "...../##@##/#####/#bbb#/#####",
          "...P./#g_g#/#ggg#/#www#/#####",
          "...#./...#./...../.aaa./#aga#",
          "...../...../...../.ggg./#a#a#",
          "...../...../...../...../#aga#"),
      new WorkshopPattern(WorkshopKind.UNVEILER, 1, 2, 0,
          "##@##/#####",
          ".d_p./#ggg#",
          ".ggg./##v##",
          "..g../.###."),
      // Spindle Hollow retains its rear footing and valve position. The old glass and
      // stone beneath the track are outside the new station's footprint.
      new WorkshopPattern(WorkshopKind.ARRAY, 11, 2, 1,
          "...../g#@#g/#####/..#..",
          "...P./.#_##/##r##/.....",
          "...#./.#r##/#####/.....",
          "...../...../.###./....."),
      // The Creative bell is one controller. Every other cell returns to air.
      plan(WorkshopKind.BELL, 4, 2,
          "_________/_________/____@____/_________/_________",
          BELL_LAYER, BELL_LAYER, BELL_LAYER, BELL_LAYER, BELL_LAYER, BELL_LAYER),
      // The elbows sweep eight blocks across. The rear feet extend one pixel into row four.
      plan(WorkshopKind.GRAFTING, 4, 1, "________/____@___/________/________",
          ENGINE_LAYER, ENGINE_LAYER, ENGINE_LAYER, ENGINE_LAYER),
      // The same kit as Cinderstamp. The two forward plinths flank an open aisle.
      // Shape and motion are identical to the one-block Creative Engine above.
      new WorkshopPattern(WorkshopKind.GRAFTING, 2, 4, 1,
          "###__###/####@###/########/_######_",
          "#d#__#p#/#o#__###/###ee###/_##__##_",
          "________/_g____g_/_##__##_/________",
          "________/________/__#gg#__/__#__#__",
          "________/________/___gg___/__####__"));

  static final int SPINDLE = 11;
  static final int ENGINE = 2;
  private static final List<Integer> TRANSFER_PLANS = List.of(1, ENGINE);
  private static final List<Integer> ARRAYS = List.of(2, SPINDLE);
  private static final List<Integer> PRIMARY = List.of(0), REPLACEMENT = List.of(1);

  static List<Integer> current(WorkshopKind kind) {
    return switch (kind) {
      case FOUNDRY, STILL, BATH, UNVEILER, SCULK -> REPLACEMENT;
      case TRANSFER -> TRANSFER_PLANS;
      case ARRAY -> ARRAYS;
      default -> PRIMARY;
    };
  }

  // A rune identifies the physical block and its drops. The matched plan supplies the job.
  WorkshopKind rune() {
    return kind == WorkshopKind.GRAFTING && layout == ENGINE ? WorkshopKind.TRANSFER : kind;
  }

  static WorkshopPattern forRune(WorkshopKind rune, int layout) {
    for (var p : ALL) if (p.layout == layout && p.rune() == rune) return p;
    throw new IllegalArgumentException("Invalid rune layout for " + rune);
  }

  boolean retired() { return !current(rune()).contains(layout); }
  boolean fittedForge() { return kind == WorkshopKind.TRANSFER && layout == 1; }
  boolean fittedControls() { return fittedForge() || kind == WorkshopKind.UNVEILER && layout == 1; }

  // Some older frames already included the working surface in their own model.
  boolean hasInset() {
    return !retired() || kind == WorkshopKind.BATH || kind == WorkshopKind.UNVEILER
        || kind == WorkshopKind.ARRAY && (layout == 1 || layout == 7 || layout == 9);
  }

  // The Builder and fresh runes use the shortlisted designs. Older saves can
  // retain a different skin, so their collision still depends on the saved ID.
  int buildDesign() {
    if (temple() || spindle() || kind == WorkshopKind.UNVEILER && layout == 1) return 1;
    return press() ? 2 : 0;
  }

  // These existing construction plans put a valve under a support.
  // The valve still costs the same block and returns to it when dismantled.
  boolean hasFittedValve() {
    return kind == WorkshopKind.BATH && layout == 1 || kind == WorkshopKind.ARRAY && layout == 2 || spindle();
  }

  public static boolean fittedValve(WorkshopKind kind, int layout, int design) {
    return (kind == WorkshopKind.BATH || kind == WorkshopKind.ARRAY) && of(kind, layout).fittedValve(design);
  }

  boolean fittedValve(int design) {
    return hasFittedValve() && (spindle() || design == 0);
  }

  boolean valveSupport(Cell cell) {
    if (!hasFittedValve() || cell.x != 1) return false;
    return cell.z == -1 && cell.y == 2;
  }

  // A few reserved air cells contain real moving hardware. Give them clipped
  // shapes and restore air on teardown, without consuming construction blocks.
  boolean extension(Cell cell) {
    if (cell.symbol != '_') return false;
    if (kind.standalone()) return true;
    if (press()) return cell.x == 4 && cell.y == 3 && cell.z == 1;
    if (!guardian()) return false;
    // The ladle travels along the front, suspended from the winch in the
    // middle row. Two cells behind it contain the quench tank fittings.
    return switch (cell.z) {
      case -1 -> switch (cell.y) {
        case 0, 1 -> cell.x >= -3 && cell.x <= 0;
        case 2 -> cell.x >= -2;
        case 3 -> cell.x >= -3;
        case 4 -> cell.x >= -3 && cell.x <= 2;
        default -> false;
      };
      case 0 -> cell.x <= 2;
      case 1 -> cell.x == cell.y && (cell.y == 2 || cell.y == 3);
      default -> false;
    };
  }

  // Append both fittings to the saved piece table. Only Far Kingdoms conceals
  // the freestanding controls when the altar is assembled.
  boolean realmFitting(Cell cell) {
    return kind == WorkshopKind.INFLUENCE && (cell.symbol == 'P' || cell.symbol == 'D');
  }

  boolean addedFrame(Cell cell) {
    return realmFitting(cell) || cell.symbol == 'P' && hasFittedValve() || extension(cell);
  }

  boolean spindle() { return kind == WorkshopKind.ARRAY && layout == SPINDLE; }

  boolean singleDesign() {
    return guardian() || spindle() || kind.standalone()
        || kind == WorkshopKind.ARRAY && retired() && layout != 7;
  }

  int fixedDesign() {
    if (spindle()) return 1;
    if (kind != WorkshopKind.ARRAY || !retired() || layout == 7) return 0;
    return layout == 9 ? 2 : layout / 2;
  }

  static String arrayName(int layout) {
    return switch (layout) {
      case 2 -> "Soul Willow";
      case 1 -> "The Bookbinder";
      case 7 -> "Tool Repair";
      case SPINDLE -> "Spindle Hollow";
      case 9 -> "Dragon's Breath";
      default -> layout % 2 == 0 ? "Gleaning Circle" : "Whetstone Cross";
    };
  }

  static WorkshopPattern of(WorkshopKind kind, int layout) {
    for (var p : ALL) if (p.kind == kind && p.layout == layout) return p;
    throw new IllegalArgumentException("Invalid layout for " + kind);
  }

  boolean temple() { return kind == WorkshopKind.SCULK && layout == 1; }

  boolean press() { return kind == WorkshopKind.STILL && layout == 1; }

  boolean guardian() { return kind == WorkshopKind.FOUNDRY && layout == 1; }

  static final Cell SURFACE = new Cell(0, 0, 0, '@');

  private final WorkshopBounds[] surfaces = new WorkshopBounds[3];

  synchronized net.minecraft.world.phys.shapes.VoxelShape workSurface(int design, Direction front) {
    if (surfaces[design] == null)
      surfaces[design] = new WorkshopBounds(this, SURFACE, design);
    return surfaces[design].shape(front);
  }

  private final java.util.Map<Cell, Integer> parts = new java.util.HashMap<>();

  int frameIndex(Cell cell) {
    return parts.computeIfAbsent(cell, c -> WorkshopFrameBlock.index(this, c));
  }

  void dismantle(ServerLevel level, BlockPos origin, Direction front) {
    // A server edit can remove the controller with only part of its frame loaded.
    // Even clearing a loaded cell can pull in its neighbor via shape updates.
    // Once the controller chunk ticks again, its neighbors cover the whole
    // station. The first surviving frame cleans up the rest, even if another
    // edit replaces a queued block before then.
    if (kind.standalone() && cells.stream().anyMatch(c -> !level.hasChunkAt(c.at(origin, front)))) {
      boolean queued = false;
      for (var cell : cells) {
        if (cell.symbol == '@') continue;
        var pos = cell.at(origin, front);
        if (ChunkPos.pack(pos) != ChunkPos.pack(origin)) continue;
        var state = level.getBlockState(pos);
        if (!WorkshopFrameBlock.matches(state, this, cell, front)) continue;
        level.scheduleTick(pos, state.getBlock(), 1);
        queued = true;
      }
      if (queued) return;
    }
    assemble(level, origin, front, false);
  }

  void assemble(ServerLevel level, BlockPos origin, Direction front, boolean assemble) {
    int design = level.getBlockEntity(origin) instanceof WorkshopBlockEntity be ? be.design() : 0;
    for (var cell : cells) {
      if (!cell.frame() && !addedFrame(cell)) continue;
      var pos = cell.at(origin, front);
      if (!level.hasChunkAt(pos)) continue;
      var state = level.getBlockState(pos);
      boolean matches = WorkshopFrameBlock.matches(state, this, cell, front);
      boolean cover = assemble && (realmFitting(cell) ? design == 0 : cell.symbol != 'P' || fittedValve(design));
      if (!cover) {
        if (matches) level.setBlock(pos, cell.state(kind, front), Block.UPDATE_CLIENTS);
      } else if (matches || (cell.symbol == '_' ? state.isAir() : state == cell.state(kind, front))) {
        var framed = WorkshopFrameBlock.formed(this, cell, front, design);
        if (state != framed) level.setBlock(pos, framed, Block.UPDATE_CLIENTS);
      }
    }
  }

  /** Return the first discrepancy for a build hint or null for a complete and operable layout. */
  Cell missing(ServerLevel level, BlockPos origin, Direction front, ServerPlayer player) {
    return missing(level, origin, front, player, null);
  }

  boolean validate(ServerLevel level, WorkshopBlockEntity owner) {
    return missing(level, owner.getBlockPos(), owner.front(), null, owner) == null;
  }

  private Cell missing(ServerLevel level, BlockPos origin, Direction front, ServerPlayer player,
                       WorkshopBlockEntity owner) {
    boolean gap = false;
    for (var cell : cells) {
      var pos = cell.at(origin, front);
      if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos)
          || !level.getWorldBorder().isWithinBounds(pos)
          || player != null && !level.mayInteract(player, pos)) return cell;
      var actual = level.getBlockState(pos);
      if (cell.symbol == '@') {
        if (!actual.is(WorkshopContent.RUNES.get(rune()).get())
            || actual.getValue(WorkshopBlock.FACING) != front) return cell;
      } else if ((cell.frame() || addedFrame(cell)) && WorkshopFrameBlock.matches(actual, this, cell, front)) {
        continue;
      } else if (cell.symbol == '_') {
        if (!actual.isAir()) return cell;
        if (kind.standalone()) gap = true;
      } else if (actual != cell.state(kind, front)) return cell;
    }
    // An edge can lose its picking shape while the controller is unavailable.
    // Rebuild only after every cell has passed, never over an obstruction.
    if (gap && owner != null && owner.formed()) owner.reconcileNextTick();
    return null;
  }

  static void route(ServerLevel level, ServerPlayer player, InteractionHand hand, BlockPos pos) {
    var fitting = level.getBlockState(pos);
    if (!(fitting.getBlock() instanceof WorkshopFitting)) return;
    var front = fitting.getValue(WorkshopBlock.FACING);
    WorkshopBlockEntity found = null;
    WorkshopPort port = null;
    for (var pattern : ALL) {
      for (var cell : pattern.cells) {
        if (cell.frame() || cell.port() == FRAME || cell.port() == TARGET || cell.state(pattern.kind, front) != fitting)
          continue;
        var origin = cell.origin(pos, front);
        if (!level.hasChunkAt(origin) || !(level.getBlockEntity(origin) instanceof WorkshopBlockEntity be)
            || be.kind() != pattern.kind || be.front() != front
            || pattern.missing(level, origin, front, null) != null) continue;
        if (found != null && found != be) {
          AnvilWork.message(player, "Two workshops share this fitting • Separate their controls");
          return;
        }
        found = be;
        port = cell.port();
      }
    }
    if (found == null) AnvilWork.message(player, "Incomplete workshop • Tap the central rune for the next block");
    else found.use(level, player, hand, port);
  }

  /** Tests and disposable window fixtures only. Players assemble every block themselves. */
  public static WorkshopBlockEntity build(ServerLevel level, BlockPos pos, Direction front,
      WorkshopKind kind, int layout) {
    var pattern = of(kind, layout);
    for (var cell : pattern.cells)
      level.setBlock(cell.at(pos, front), cell.state(pattern.rune(), front), Block.UPDATE_CLIENTS);
    var be = (WorkshopBlockEntity) level.getBlockEntity(pos);
    be.refresh(level);
    return be;
  }

}
