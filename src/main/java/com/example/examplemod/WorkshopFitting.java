package com.example.examplemod;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import static com.example.examplemod.WorkshopBlock.FACING;

/** Fixtures store nothing. Resolve the pattern afresh at the moment of the click. */
final class WorkshopFitting extends Block {
  // Match the individual cuboids in the runic fitting models, including the open pull.
  private static final Map<Direction, VoxelShape> INTAKE = WorkshopShapes.rotations(new double[][] {
      {1, 0, 1, 15, 2, 15},
      {3, 2, 3, 13, 4, 13},
      {4, 4, 4, 12, 7, 12},
      {2, 7, 2, 14, 9, 14},
      {1, 9, 1, 15, 11, 15},
      {1, 11, 1, 15, 14, 3},
      {1, 11, 3, 3, 14, 13},
      {1, 11, 13, 15, 14, 15},
      {13, 11, 3, 15, 14, 13},
      {3, 3, 2, 5, 7, 3},
      {11, 3, 2, 13, 7, 3}
  });
  private static final Map<Direction, VoxelShape> VALVE = WorkshopShapes.rotations(new double[][] {
      {3, 14, 4, 13, 16, 12},
      {5, 13, 5, 11, 14, 11},
      {7, 11, 7, 9, 13, 9},
      {6, 8, 7, 10, 9, 9},
      {7, 6, 7, 9, 8, 9},
      {4, 5, 7, 12, 6, 9},
      {4, 2, 7, 5, 5, 9},
      {11, 2, 7, 12, 5, 9},
      {4, 1, 7, 12, 2, 9},
      {6, 9, 7, 7, 12, 9},
      {9, 9, 7, 10, 12, 9}
  });
  private static final Map<Direction, VoxelShape> DIAL = WorkshopShapes.rotations(new double[][] {
      {1, 1, 13, 15, 15, 16},
      {4, 4, 5, 12, 12, 13},
      {1, 3, 3, 15, 13, 5},
      {3, 1, 3, 13, 3, 5},
      {3, 13, 3, 13, 15, 5},
      {2, 2, 2, 14, 14, 3},
      {6, 6, 0, 10, 10, 2},
      {7, 10, 1, 9, 13, 2}
  });

  WorkshopFitting(Properties properties) {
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
  protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext c) {
    var shapes = this == WorkshopContent.INTAKE.get() ? INTAKE
        : this == WorkshopContent.VALVE.get() ? VALVE : DIAL;
    return shapes.get(state.getValue(FACING));
  }

  @Override
  protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
      Player player, InteractionHand hand, BlockHitResult hit) {
    return WorkshopBlock.interact(level, pos, player, hand);
  }

  @Override
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
      Player player, BlockHitResult hit) {
    return WorkshopBlock.interact(level, pos, player, InteractionHand.MAIN_HAND);
  }
}
