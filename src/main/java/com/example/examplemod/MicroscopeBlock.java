package com.example.examplemod;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class MicroscopeBlock extends BaseEntityBlock {
  public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
  private static final Map<Direction, VoxelShape> SHAPES = WorkshopShapes.rotations(new double[][] {
      {1, 0, 1, 15, 2, 15}, {0, 2, 0, 16, 4, 16}, {1, 4, 1, 15, 5, 9},
      {6, 4, 10, 10, 15, 15}, {2, 11, 5, 14, 14, 12},
      {2, 9, 4, 6, 11, 8}, {10, 9, 4, 14, 11, 8}, {5, 14, 6, 11, 16, 10}
  });

  private static final List<Map<Direction, VoxelShape>> OUTLINES =
      List.of(SHAPES, loaded(1), loaded(2), loaded(3));

  private static Map<Direction, VoxelShape> loaded(int occupied) {
    var boxes = new ArrayList<double[]>();
    for (int slot = 0; slot < 2; slot++) {
      if ((occupied & (1 << slot)) == 0) continue;
      int x = slot == 0 ? 12 : 4;
      // Follow the incline of the displayed piece and the lowered objective. Leave
      // a gap at the center so an oblique ray can reach the opposite slide.
      boxes.add(new double[]{x-3, 5, 2, x+3, 6.5, 5});
      boxes.add(new double[]{x-3, 5, 5, x+3, 7, 8});
      boxes.add(new double[]{x-1.75, 7.75, 4.25, x+1.75, 9, 7.75});
    }
    var parts = WorkshopShapes.rotations(boxes.toArray(double[][]::new));
    var result = new EnumMap<Direction, VoxelShape>(Direction.class);
    for (var front : Direction.Plane.HORIZONTAL)
      result.put(front, Shapes.or(SHAPES.get(front), parts.get(front)).optimize());
    return Map.copyOf(result);
  }

  public MicroscopeBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
  }

  @Override
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
  }

  @Override
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return rotate(state, mirror.getRotation(state.getValue(FACING)));
  }

  @Override
  protected RenderShape getRenderShape(BlockState state) {
    return RenderShape.MODEL;
  }

  @Override
  protected VoxelShape getShape(
      BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    int occupied = level.getBlockEntity(pos) instanceof MicroscopeBlockEntity scope
        ? scope.occupiedSlides() : 0;
    return OUTLINES.get(occupied).get(state.getValue(FACING));
  }

  @Override
  protected VoxelShape getCollisionShape(
      BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES.get(state.getValue(FACING));
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new MicroscopeBlockEntity(pos, state);
  }

  @Override
  protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
      BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
    return interact(state, level, pos, player, hit);
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    return interact(state, level, pos, player, hit);
  }

  private static InteractionResult interact(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
    var center = Vec3.atCenterOf(pos);
    if (!(player instanceof ServerPlayer operator) || operator.level() != level
        || !operator.isAlive() || operator.isSpectator() || !operator.getAbilities().mayBuild
        || operator.distanceToSqr(center) > 64 || !server.hasChunkAt(pos)
        || !server.mayInteract(player, pos) || !pos.equals(hit.getBlockPos())
        || level.getBlockState(pos) != state
        || !(server.getBlockEntity(pos) instanceof MicroscopeBlockEntity scope) || scope.isRemoved())
      return InteractionResult.FAIL;
    var left = state.getValue(FACING).getClockWise();
    var offset = hit.getLocation().subtract(center);
    double side = offset.x * left.getStepX() + offset.z * left.getStepZ();
    scope.handle(server, operator, side >= 0 ? 0 : 1);
    return InteractionResult.SUCCESS;
  }
}
