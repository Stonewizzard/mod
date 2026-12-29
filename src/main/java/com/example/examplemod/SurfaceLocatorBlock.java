package com.example.examplemod;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SurfaceLocatorBlock extends BaseEntityBlock {
  public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
  private static final Map<Direction, VoxelShape> SHAPES = WorkshopShapes.rotations(new double[][] {
      {1, 0, 1, 15, 3, 15}, {2, 3, 2, 14, 4, 14}, {3, 4, 4, 13, 12, 12},
      {5, 12, 5, 11, 13, 11}
  });

  public SurfaceLocatorBlock(BlockBehaviour.Properties properties) {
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
    return SHAPES.get(state.getValue(FACING));
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new SurfaceLocatorBlockEntity(pos, state);
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()
        || !player.getAbilities().mayBuild || player.isSpectator() || !player.isAlive())
      return InteractionResult.PASS;
    if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
    if (!(player instanceof ServerPlayer operator) || operator.level() != server
        || operator.distanceToSqr(Vec3.atCenterOf(pos)) > 64
        || !server.mayInteract(player, pos) || !server.hasChunkAt(pos)
        || !pos.equals(hit.getBlockPos()) || level.getBlockState(pos) != state
        || !(server.getBlockEntity(pos) instanceof SurfaceLocatorBlockEntity device) || device.isRemoved())
      return InteractionResult.PASS;
    device.activate(server, operator);
    return InteractionResult.SUCCESS;
  }

  // No always-on ticker. Only an armed or marked locator schedules another observation.
  @Override
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (level.getBlockEntity(pos) instanceof SurfaceLocatorBlockEntity device) device.advance(level);
  }
}
