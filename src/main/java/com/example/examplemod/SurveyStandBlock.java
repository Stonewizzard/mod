package com.example.examplemod;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Only the selected face and the probe latch belong to the stand. */
public final class SurveyStandBlock extends BaseEntityBlock {
  public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
  public static final BooleanProperty OPEN = BooleanProperty.create("open");
  private static final Map<Direction, VoxelShape> SHAPES =
      WorkshopShapes.rotations(new double[][] {
        {0, 0, 0, 16, 3, 16}, {2, 3, 2, 14, 14, 14}, {0, 14, 0, 16, 16, 16},
        // The recessed front is one clickable instrument. Include the four posts,
        // edge strips, side pinions and handle on the back of the rotating housing.
        {0, 4, 0, 16, 12, 2}, {1, 3, 1, 15, 14, 2},
        {0, 3, 2, 2, 14, 4}, {14, 3, 2, 16, 14, 4},
        {0, 3, 12, 2, 14, 14}, {14, 3, 12, 16, 14, 14},
        {1, 5, 5, 2, 12, 11}, {14, 5, 5, 15, 12, 11},
        {0, 7, 7, 1, 10, 9}, {15, 7, 7, 16, 10, 9},
        {2, 3, 14, 14, 4, 15}, {2, 13, 14, 14, 14, 15},
        {3, 8, 14, 5, 11, 16}, {11, 8, 14, 13, 11, 16}, {5, 9, 15, 11, 10, 16}
      });

  public SurveyStandBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, OPEN);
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
    return new SurveyStandBlockEntity(pos, state);
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty())
      return InteractionResult.PASS;
    if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
    if (!player.getAbilities().mayBuild || player.isSpectator() || !player.isAlive()
        || !server.mayInteract(player, pos) || level.getBlockState(pos) != state)
      return InteractionResult.PASS;
    if (!(level.getBlockEntity(pos.above()) instanceof SpecimenBlockEntity study)) {
      AnvilWork.message(player, "Place a specimen on top • Tap the side to survey");
      return InteractionResult.SUCCESS;
    }
    if (study.volume().hardened() || study.volume().complete()) {
      AnvilWork.message(player, study.volume().hardened()
          ? "A Cruncher must open this shell first" : "No crust left to survey");
      return InteractionResult.SUCCESS;
    }
    var face = hit.getDirection();
    if (face.getAxis() == Direction.Axis.Y) face = state.getValue(FACING);
    boolean open = !state.getValue(OPEN) || state.getValue(FACING) != face;
    level.setBlock(pos, state.setValue(FACING, face).setValue(OPEN, open), Block.UPDATE_ALL);
    level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .5F, open ? 1.3F : .8F);
    AnvilWork.message(player, open
        ? "Middle row • Taller pins mean thicker clay • Tap another side to turn"
        : "Probe folded • Tap a side to survey");
    return InteractionResult.SUCCESS;
  }
}
