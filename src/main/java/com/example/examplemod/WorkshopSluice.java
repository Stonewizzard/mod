package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class WorkshopSluice extends Block {
  static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction.Axis> AXIS =
      BlockStateProperties.HORIZONTAL_AXIS;
  private static final VoxelShape EAST_WEST = Block.box(0, 3, 3, 16, 10, 13);
  private static final VoxelShape NORTH_SOUTH = Block.box(3, 3, 0, 13, 10, 16);

  WorkshopSluice(Properties p) {
    super(p);
    registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(AXIS);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
  }

  @Override
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(AXIS, rotation.rotate(state.getValue(AXIS) == Direction.Axis.X
        ? Direction.EAST : Direction.NORTH).getAxis());
  }

  @Override
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext c) {
    return state.getValue(AXIS) == Direction.Axis.X ? EAST_WEST : NORTH_SOUTH;
  }
}
