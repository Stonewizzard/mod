package com.example.examplemod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/** A formed frame remembers exactly which construction block it covers. Its coordinate, material
 * and controller offset are encoded by the recipe. No inventory or duplicate item on dismantling. */
final class WorkshopFrameBlock extends Block {
  private record Part(WorkshopPattern plan, WorkshopPattern.Cell cell, WorkshopBounds[] bounds) {
    BlockState original(BlockState framed) {
      return cell.state(plan.kind, framed.getValue(WorkshopBlock.FACING));
    }
  }

  private static final List<Part> PARTS = new ArrayList<>();
  static {
    // Persisted piece IDs. Keep the original group through Spindle Hollow,
    // then the retrofits and realm buttons. Add new plans after all three groups.
    var plans = WorkshopPattern.ALL;
    var spindle = WorkshopPattern.of(WorkshopKind.ARRAY, WorkshopPattern.SPINDLE);
    int boundary = plans.indexOf(spindle) + 1;
    var existing = plans.subList(0, boundary);
    for (var plan : existing)
      for (var cell : plan.cells)
        if (cell.frame()) register(plan, cell);
    for (var plan : existing)
      for (var cell : plan.cells)
        if (plan.addedFrame(cell) && !plan.realmFitting(cell)) register(plan, cell);
    for (var plan : existing)
      for (var cell : plan.cells)
        if (plan.realmFitting(cell)) register(plan, cell);
    for (var plan : plans.subList(boundary, plans.size()))
      for (var cell : plan.cells)
        if (cell.frame() || plan.addedFrame(cell)) register(plan, cell);
  }

  private static void register(WorkshopPattern plan, WorkshopPattern.Cell cell) {
    var bounds = new WorkshopBounds[3];
    if (plan.singleDesign())
      java.util.Arrays.fill(bounds, new WorkshopBounds(plan, cell, plan.fixedDesign()));
    else for (int i = 0; i < bounds.length; i++) bounds[i] = new WorkshopBounds(plan, cell, i);
    PARTS.add(new Part(plan, cell, bounds));
  }

  private static final IntegerProperty PIECE = IntegerProperty.create("piece", 0, PARTS.size() - 1);
  private static final IntegerProperty DESIGN = IntegerProperty.create("design", 0, 2);

  WorkshopFrameBlock(Properties p) {
    super(p);
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(PIECE, WorkshopBlock.FACING, DESIGN);
  }

  @Override
  protected RenderShape getRenderShape(BlockState state) {
    return RenderShape.INVISIBLE;
  }

  static BlockState formed(WorkshopPattern plan, WorkshopPattern.Cell cell, Direction front, int design) {
    return WorkshopContent.FRAME.get().defaultBlockState()
        .setValue(PIECE, plan.frameIndex(cell)).setValue(DESIGN, design).setValue(WorkshopBlock.FACING, front);
  }

  static boolean matches(BlockState state, WorkshopPattern plan, WorkshopPattern.Cell cell, Direction front) {
    if (!state.is(WorkshopContent.FRAME.get()) || state.getValue(WorkshopBlock.FACING) != front)
      return false;
    var part = PARTS.get(state.getValue(PIECE));
    // Both arrays share the same lenses and chain support. Detect a completed second
    // circuit even while the other has already formed, so neither can run ambiguously.
    return part.plan.kind == plan.kind && part.cell.equals(cell);
  }

  static int index(WorkshopPattern plan, WorkshopPattern.Cell cell) {
    for (int i = 0; i < PARTS.size(); i++)
      if (PARTS.get(i).plan == plan && PARTS.get(i).cell == cell) return i;
    throw new IllegalArgumentException("Unknown frame cell");
  }

  @Override
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext c) {
    var part = PARTS.get(state.getValue(PIECE));
    var front = state.getValue(WorkshopBlock.FACING);
    var resting = part.bounds[state.getValue(DESIGN)].shape(front);
    if (part.plan.temple() || part.plan.retired()) return resting;
    var origin = part.cell.origin(pos, front);
    if (level instanceof Level world && !world.hasChunkAt(origin)) return resting;
    if (level.getBlockEntity(origin) instanceof WorkshopBlockEntity be && be.formed()
        && be.kind() == part.plan.kind && be.layout() == part.plan.layout && be.front() == front)
      return be.movingParts.shape(part.plan, part.cell, be, resting);
    return resting;
  }

  @Override
  protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    // Placing a block in a reserved opening still stops the hoist.
    return PARTS.get(state.getValue(PIECE)).cell.symbol() == '_';
  }

  private static boolean touchesValve(Part part, BlockState state) {
    return part.plan.fittedValve(state.getValue(DESIGN))
        && (part.cell.symbol() == 'P' || part.plan.valveSupport(part.cell));
  }

  private static boolean customControl(Part part, BlockState state) {
    var plan = part.plan;
    if (plan.spindle() || plan.kind.standalone()) return true;
    if (plan.kind == WorkshopKind.UNVEILER && plan.layout == 1) return state.getValue(DESIGN) == 1;
    if (state.getValue(DESIGN) != 0) return false;
    return plan.kind == WorkshopKind.INFLUENCE || plan.kind == WorkshopKind.BATH && plan.layout == 1
        || plan.fittedForge() && part.cell.port() != WorkshopPort.DONOR;
  }

  private static boolean interactive(BlockState state, BlockPos pos, BlockHitResult hit) {
    var part = PARTS.get(state.getValue(PIECE));
    if (customControl(part, state)) {
      if (hit == null || !pos.equals(hit.getBlockPos()) || !WorkshopControls.hasControl(part.plan, part.cell)) return false;
      var front = state.getValue(WorkshopBlock.FACING);
      var origin = part.cell.origin(pos, front);
      return WorkshopControls.pick(part.plan, origin, front, hit.getLocation()) != WorkshopPort.FRAME;
    }
    return part.plan.guardian() || part.plan.press() || touchesValve(part, state)
        || part.plan.fittedControls() && part.cell.port() != WorkshopPort.FRAME
        || part.plan.temple() && part.cell.y() == 0 && part.cell.x() == 1 && part.cell.z() == 0;
  }

  @Override
  protected InteractionResult useItemOn(ItemStack stack, BlockState state,
      Level level, BlockPos pos, Player player,
      InteractionHand hand, BlockHitResult hit) {
    if (!interactive(state, pos, hit)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
    return WorkshopBlock.interact(level, pos, player, hand, hit);
  }

  @Override
  protected InteractionResult useWithoutItem(BlockState state,
      Level level, BlockPos pos, Player player,
      BlockHitResult hit) {
    if (!interactive(state, pos, hit)) return super.useWithoutItem(state, level, pos, player, hit);
    return WorkshopBlock.interact(level, pos, player, InteractionHand.MAIN_HAND, hit);
  }

  // The front of the workbench and hearth must work even when a frame cell
  // occludes the original fitting. Upper glass reports the actual stored amount.
  static WorkshopPort pressPort(WorkshopPattern.Cell cell) {
    int x = cell.x(), y = cell.y();
    if (x >= 3 && y <= 1) return WorkshopPort.DONOR;
    if (x == 1 && (y == 1 || y == 2)) return WorkshopPort.PULL;
    if (x == -1 && y == 1) return WorkshopPort.SELECT;
    if (x == 0 && y <= 1) return WorkshopPort.TARGET;
    return WorkshopPort.FRAME;
  }

  static void operate(ServerLevel level, BlockPos pos, ServerPlayer player,
      InteractionHand hand, BlockHitResult hit) {
    var state = level.getBlockState(pos);
    var part = PARTS.get(state.getValue(PIECE));
    if (!interactive(state, pos, hit)) return;
    var front = state.getValue(WorkshopBlock.FACING);
    var cell = part.cell;
    var origin = cell.origin(pos, front);
    if (!level.hasChunkAt(origin) || !(level.getBlockEntity(origin) instanceof WorkshopBlockEntity be)
        || be.kind() != part.plan.kind || be.front() != front || be.layout() != part.plan.layout) return;
    if (customControl(part, state)) {
      if (be.design() != state.getValue(DESIGN)) return;
      var port = WorkshopControls.pick(part.plan, origin, front, hit.getLocation());
      if (port != WorkshopPort.FRAME) be.use(level, player, hand, port);
      return;
    }
    if (touchesValve(part, state)) {
      be.use(level, player, hand, WorkshopPort.PULL);
      return;
    }
    if (part.plan.fittedControls()) {
      be.use(level, player, hand, cell.port());
      return;
    }
    if (part.plan.temple()) {
      be.use(level, player, hand, WorkshopPort.PULL);
      return;
    }
    if (part.plan.press()) {
      be.use(level, player, hand, pressPort(cell));
      return;
    }
    var process = be.process();
    int x = cell.x(), y = cell.y();
    WorkshopPort port;
    if (x <= -2 && player.getItemInHand(hand).is(Items.LAVA_BUCKET))
      port = WorkshopPort.HOT;
    else if (x >= 2 && player.getItemInHand(hand).is(Items.WATER_BUCKET))
      port = WorkshopPort.COLD;
    else if (x <= -2) {
      port = y >= 1 && x <= -4 ? WorkshopPort.LEFT : WorkshopPort.HOT;
    } else if (x >= 2) {
      if (x >= 4 && y >= 1) port = WorkshopPort.RIGHT;
      else if (process.finished() && player.getItemInHand(hand).isEmpty()) port = WorkshopPort.TARGET;
      else port = WorkshopPort.COLD;
    } else port = WorkshopPort.TARGET;
    be.use(level, player, hand, port);
  }

  @Override
  protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
    return PARTS.get(state.getValue(PIECE)).original(state).getDrops(params);
  }

  static void beforeBreak(BreakBlockEvent event) {
    if (!(event.getLevel() instanceof ServerLevel level)) return;
    var block = event.getState().getBlock();
    if (block instanceof WorkshopFrameBlock || block instanceof WorkshopBlock)
      checkDismantle(event, level, at -> level.mayInteract(event.getPlayer(), at));
  }

  // Mining one standalone cell also removes its owner and the rest of its frame.
  // Check the footprint before vanilla removes the first block or damages the tool.
  static void checkDismantle(BreakBlockEvent event, ServerLevel level, Predicate<BlockPos> allowed) {
    var state = event.getState();
    var front = state.getValue(WorkshopBlock.FACING);
    var part = state.getBlock() instanceof WorkshopFrameBlock ? PARTS.get(state.getValue(PIECE)) : null;
    if (part != null && !part.plan.kind.standalone()) return;
    var origin = part == null ? event.getPos() : part.cell.origin(event.getPos(), front);
    if (!level.hasChunkAt(origin) || !(level.getBlockEntity(origin) instanceof WorkshopBlockEntity be)
        || !be.kind().standalone() || !be.formed() || be.front() != front) return;
    if (part != null && (be.kind() != part.plan.kind || be.layout() != part.plan.layout)) return;
    for (var cell : WorkshopPattern.of(be.kind(), be.layout()).cells) {
      if (allowed.test(cell.at(origin, front))) continue;
      event.setCanceled(true);
      event.setNotifyClient(true);
      return;
    }
  }

  @Override
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moving) {
    super.affectNeighborsAfterRemoval(state, level, pos, moving);
    var part = PARTS.get(state.getValue(PIECE));
    // Deliberate unforming reinstates the raw material and must not recurse.
    boolean restored = level.getBlockState(pos) == part.original(state);
    if (restored && part.cell.symbol() != '_') return;
    var front = state.getValue(WorkshopBlock.FACING);
    var origin = part.cell.origin(pos, front);
    if (!level.hasChunkAt(origin) || !(level.getBlockEntity(origin) instanceof WorkshopBlockEntity be)
        || be.kind() != part.plan.kind) return;
    // Standalone stations have no construction blocks to mine. Breaking any part to air
    // removes its owner, which releases the inventory and clears the other cells
    // with UPDATE_CLIENTS. A solid obstruction instead pauses the workshop.
    if (part.plan.rune().standalone() && restored) {
      if (be.formed() && be.layout() == part.plan.layout && be.front() == front)
        level.removeBlock(origin, false);
      return;
    }
    // A mined moving part leaves air. Restore its picking shape at the next
    // validation only if the rest of the machine still exists.
    if (restored) be.reconcileNextTick();
    else be.refresh(level);
  }

  @Override
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    cleanOrphan(state, level, pos);
  }

  @Override
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (PARTS.get(state.getValue(PIECE)).plan.kind.standalone()) cleanOrphan(state, level, pos);
  }

  private static void cleanOrphan(BlockState state, ServerLevel level, BlockPos pos) {
    // If the core was removed with a distant edge unloaded, restore that edge once both are loaded.
    var part = PARTS.get(state.getValue(PIECE));
    var front = state.getValue(WorkshopBlock.FACING);
    var origin = part.cell.origin(pos, front);
    if (!level.hasChunkAt(origin)) return;
    if (!(level.getBlockEntity(origin) instanceof WorkshopBlockEntity be)
        || be.kind() != part.plan.kind || be.layout() != part.plan.layout || !be.formed()
        || be.front() != front) {
      // A single tick can reclaim the entire loaded edge of a dismantled station.
      if (part.plan.kind.standalone()) part.plan.assemble(level, origin, front, false);
      else level.setBlockAndUpdate(pos, part.original(state));
    }
  }
}
