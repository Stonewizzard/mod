package com.example.examplemod;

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
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class StrengthViseBlock extends BaseEntityBlock {
  public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
  private static final Map<Direction, VoxelShape> SHAPES =
      WorkshopShapes.rotations(new double[][] {
        {0, 0, 0, 16, 8, 16}, {6, 8, 0, 10, 10, 5},
        {10, 8, 4, 16, 12, 12}, {10, 9, 2, 16, 11, 5},
        {0, 8, 4, 6, 14, 12}, {6, 8, 6, 10, 12, 10}
      });

  public StrengthViseBlock(BlockBehaviour.Properties properties) {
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
  public StrengthViseBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new StrengthViseBlockEntity(pos, state);
  }

  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
      Level level, BlockState state, BlockEntityType<T> type) {
    return level instanceof ServerLevel
        ? createTickerHelper(type, StrengthViseContent.ENTITY.get(), StrengthViseBlockEntity::tick)
        : null;
  }

  @Override
  protected InteractionResult useItemOn(
      ItemStack stack, BlockState state, Level level, BlockPos pos,
      Player player, InteractionHand hand, BlockHitResult hit) {
    return interact(level, pos, player, hand);
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    return interact(level, pos, player, InteractionHand.MAIN_HAND);
  }

  /** The forge hammer also routes here when sneaking bypasses normal block interaction. */
  public static InteractionResult interact(
      Level level, BlockPos pos, Player player, InteractionHand hand) {
    if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
    if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
    if (!(player instanceof ServerPlayer operator)
        || player.level() != server || player.isSpectator() || !player.isAlive()
        || !player.getAbilities().mayBuild || !server.hasChunkAt(pos)
        || player.distanceToSqr(Vec3.atCenterOf(pos)) > 64 || !server.mayInteract(player, pos)
        || !(server.getBlockEntity(pos) instanceof StrengthViseBlockEntity vise)
        || vise.isRemoved()) return InteractionResult.FAIL;
    vise.use(server, operator);
    return InteractionResult.SUCCESS;
  }
}
