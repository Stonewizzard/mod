package com.example.examplemod;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

public final class StrataImagerBlock extends BaseEntityBlock {
  public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
  // Off, top, near, operator's right, far, operator's left. Relative to the panel.
  public static final IntegerProperty VIEW = IntegerProperty.create("view", 0, 5);
  private static final Map<Direction, VoxelShape> SHAPES = WorkshopShapes.rotations(new double[][] {
      {1, 0, 1, 15, 3, 15}, {0, 3, 0, 16, 15, 5}, {1, 3, 5, 15, 11, 15},
      {0, 4, 6, 1, 10, 13}, {15, 4, 6, 16, 10, 13},
      {1, 11, 5, 3, 15, 15}, {13, 11, 5, 15, 15, 15}, {3, 11, 13, 13, 13, 15}
  });

  public StrataImagerBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(VIEW, 0));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, VIEW);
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
    int view = state.getValue(VIEW);
    if (mirror != Mirror.NONE && (view == 3 || view == 5)) state = state.setValue(VIEW, 8 - view);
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
    return new StrataImagerBlockEntity(pos, state);
  }

  static Direction face(Direction front, int view) {
    return switch (view) {
      case 1 -> Direction.UP;
      case 2 -> front;
      case 3 -> front.getCounterClockWise();
      case 4 -> front.getOpposite();
      case 5 -> front.getClockWise();
      default -> throw new IllegalArgumentException("Inactive selector");
    };
  }

  // The raised keys select a face directly. Tapping anywhere else advances one step.
  static int selector(BlockHitResult hit, Direction front, int current) {
    if (hit.getDirection() == front) {
      var pos = hit.getBlockPos();
      double x = 16 * (hit.getLocation().x - pos.getX());
      double y = 16 * (hit.getLocation().y - pos.getY());
      double z = 16 * (hit.getLocation().z - pos.getZ());
      double across = switch (front) {
        case NORTH -> x;
        case EAST -> z;
        case SOUTH -> 16 - x;
        case WEST -> 16 - z;
        default -> -1;
      };
      if (across >= 12 && across < 15 && y >= 4 && y < 14) return 7 - (int) (y / 2);
    }
    return current % 5 + 1;
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()
        || !player.getAbilities().mayBuild || player.isSpectator() || !player.isAlive())
      return InteractionResult.PASS;
    if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
    if (!(player instanceof ServerPlayer operator) || !server.mayInteract(player, pos)
        || level.getBlockState(pos) != state || !hit.getBlockPos().equals(pos)
        || !(level.getBlockEntity(pos) instanceof StrataImagerBlockEntity imager))
      return InteractionResult.PASS;
    var front = state.getValue(FACING);
    int next = player.isShiftKeyDown() ? 0 : selector(hit, front, state.getValue(VIEW));
    if (next != 0) {
      var status = LabSurface.status(server, pos.relative(front.getOpposite()), player);
      if (status != LabSurface.Status.READY) {
        message(operator, switch (status) {
          case SEALED -> "sealed";
          case CLEAR -> "clear";
          default -> "missing";
        });
        return InteractionResult.SUCCESS;
      }
    }
    level.setBlock(pos, state.setValue(VIEW, next), Block.UPDATE_ALL);
    level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .4F, next == 0 ? .8F : 1.4F);
    if (next == 0) message(operator, "off");
    else message(operator, "reading", Component.translatable(
        "lab.examplemod.imager." + face(front, next).getSerializedName()), imager.reading().targets);
    return InteractionResult.SUCCESS;
  }

  private static void message(ServerPlayer player, String key, Object... args) {
    player.connection.send(new ClientboundSetActionBarTextPacket(
        Component.translatable("lab.examplemod.imager." + key, args)));
  }
}
