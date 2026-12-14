package com.example.examplemod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A formed frame remembers exactly which construction block it covers. Its coordinate, material
 * and controller offset are encoded by the recipe. No inventory or duplicate item on dismantling. */
final class WorkshopFrameBlock extends Block {
  private record Part(WorkshopPattern plan, WorkshopPattern.Cell cell, WorkshopBounds bounds) {
    BlockState original(BlockState framed) {
      return cell.state(plan.kind, framed.getValue(WorkshopBlock.FACING));
    }
  }

  private static final List<Part> PARTS = new ArrayList<>();
  static {
    for (var plan : WorkshopPattern.ALL)
      for (var cell : plan.cells)
        if (cell.frame()) PARTS.add(new Part(plan, cell, new WorkshopBounds(plan, cell)));
  }

  // Save format: append new patterns after the original nine. Never reorder old cells.
  private static final IntegerProperty PIECE = IntegerProperty.create("piece", 0, PARTS.size() - 1);
  WorkshopFrameBlock(Properties p) {
    super(p);
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(PIECE, WorkshopBlock.FACING);
  }

  @Override
  protected RenderShape getRenderShape(BlockState state) {
    return RenderShape.INVISIBLE;
  }

  static BlockState formed(WorkshopPattern plan, WorkshopPattern.Cell cell, Direction front) {
    return WorkshopContent.FRAME.get().defaultBlockState()
        .setValue(PIECE, plan.frameIndex(cell)).setValue(WorkshopBlock.FACING, front);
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
    return part.bounds.shape(state.getValue(WorkshopBlock.FACING));
  }

  private static boolean guardian(BlockState state) {
    return PARTS.get(state.getValue(PIECE)).plan.guardian();
  }

  @Override
  protected net.minecraft.world.InteractionResult useItemOn(ItemStack stack, BlockState state,
      net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
      net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
    if (!guardian(state)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
    return WorkshopBlock.interact(level, pos, player, hand);
  }

  @Override
  protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state,
      net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
      net.minecraft.world.phys.BlockHitResult hit) {
    if (!guardian(state)) return super.useWithoutItem(state, level, pos, player, hit);
    return WorkshopBlock.interact(level, pos, player, net.minecraft.world.InteractionHand.MAIN_HAND);
  }

  static void operate(ServerLevel level, BlockPos pos, net.minecraft.server.level.ServerPlayer player,
      net.minecraft.world.InteractionHand hand) {
    var state = level.getBlockState(pos);
    var part = PARTS.get(state.getValue(PIECE));
    if (!part.plan.guardian()) return;
    var front = state.getValue(WorkshopBlock.FACING);
    var cell = part.cell;
    var origin = cell.origin(pos, front);
    if (!level.hasChunkAt(origin) || !(level.getBlockEntity(origin) instanceof WorkshopBlockEntity be)
        || be.kind() != WorkshopKind.FOUNDRY || be.front() != front || be.layout() != 1) return;
    var process = be.process();
    int x = cell.x(), y = cell.y();
    WorkshopPort port;
    if (x <= -2 && player.getItemInHand(hand).is(net.minecraft.world.item.Items.LAVA_BUCKET))
      port = WorkshopPort.HOT;
    else if (x >= 2 && player.getItemInHand(hand).is(net.minecraft.world.item.Items.WATER_BUCKET))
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

  @Override
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moving) {
    super.affectNeighborsAfterRemoval(state, level, pos, moving);
    var part = PARTS.get(state.getValue(PIECE));
    // Deliberate unforming reinstates the raw material and must not recurse.
    if (level.getBlockState(pos) == part.original(state)) return;
    var origin = part.cell.origin(pos, state.getValue(WorkshopBlock.FACING));
    if (level.hasChunkAt(origin) && level.getBlockEntity(origin) instanceof WorkshopBlockEntity be
        && be.kind() == part.plan.kind) be.refresh(level);
  }

  @Override
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    // If the core was removed with a distant edge unloaded, restore that edge once both are loaded.
    var part = PARTS.get(state.getValue(PIECE));
    var front = state.getValue(WorkshopBlock.FACING);
    var origin = part.cell.origin(pos, front);
    if (!level.hasChunkAt(origin)) return;
    if (!(level.getBlockEntity(origin) instanceof WorkshopBlockEntity be)
        || be.kind() != part.plan.kind || be.layout() != part.plan.layout || !be.formed()
        || be.front() != front) level.setBlockAndUpdate(pos, part.original(state));
  }
}
