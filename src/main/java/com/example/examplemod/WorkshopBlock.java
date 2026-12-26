package com.example.examplemod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class WorkshopBlock extends BaseEntityBlock {
  public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
  static final net.minecraft.world.level.block.state.properties.BooleanProperty FORMED =
      net.minecraft.world.level.block.state.properties.BooleanProperty.create("formed");
  // The same controller keeps the inventory. The formed model supplies the work surface.
  static final net.minecraft.world.level.block.state.properties.BooleanProperty INSET =
      net.minecraft.world.level.block.state.properties.BooleanProperty.create("inset");
  private static final VoxelShape TRAY = Block.box(0, 0, 0, 16, 15, 16);
  final WorkshopKind kind;

  WorkshopBlock(WorkshopKind kind, BlockBehaviour.Properties properties) {
    super(properties);
    this.kind = kind;
    registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FORMED, false).setValue(INSET, false));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, FORMED, INSET);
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
    return state.getValue(INSET) ? RenderShape.INVISIBLE : RenderShape.MODEL;
  }

  @Override
  protected VoxelShape getShape(
      BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    if (state.getValue(INSET) && level.getBlockEntity(pos) instanceof WorkshopBlockEntity be) {
      var plan = WorkshopPattern.of(kind, be.layout());
      if (plan.hasInset()) {
        var front = state.getValue(FACING);
        return be.movingParts.shape(plan, WorkshopPattern.SURFACE, be, plan.workSurface(be.design(), front));
      }
    }
    return TRAY;
  }

  @Override
  public WorkshopBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new WorkshopBlockEntity(pos, state);
  }

  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
      Level level, BlockState state, BlockEntityType<T> type) {
    if (level instanceof ServerLevel)
      return createTickerHelper(type, WorkshopContent.ENTITY.get(), WorkshopBlockEntity::tick);
    if (kind == WorkshopKind.UNVEILER || kind == WorkshopKind.BATH)
      return createTickerHelper(type, WorkshopContent.ENTITY.get(), WorkshopBlockEntity::ambience);
    return null;
  }

  // The two physical inputs drop separately. Only previously banked measures travel in the rune.
  private static final String TANK = "examplemod:runic_distillate";

  @Override
  protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
    var drops = super.getDrops(state, params);
    if (kind == WorkshopKind.STILL && params.getOptionalParameter(LootContextParams.BLOCK_ENTITY)
        instanceof WorkshopBlockEntity be && be.process().fluid > 0) {
      for (var item : drops) {
        if (!item.is(asItem())) continue;
        var data = item.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        data.putInt(TANK, be.process().fluid);
        item.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        break;
      }
    }
    return drops;
  }

  @Override
  public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity who, ItemStack stack) {
    super.setPlacedBy(world, pos, state, who, stack);
    if (kind == WorkshopKind.STILL && world instanceof ServerLevel
        && world.getBlockEntity(pos) instanceof WorkshopBlockEntity be) {
      var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
      be.process().fluid = Math.clamp(data.getIntOr(TANK, 0), 0, WorkshopProcess.CAPACITY);
      be.setChanged();
    }
  }

  @Override
  protected InteractionResult useItemOn(
      ItemStack stack, BlockState state, Level level, BlockPos pos,
      Player player, InteractionHand hand, BlockHitResult hit) {
    return interact(level, pos, player, hand, hit);
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    return interact(level, pos, player, InteractionHand.MAIN_HAND, hit);
  }

  static InteractionResult interact(Level level, BlockPos pos, Player player, InteractionHand hand) {
    return interact(level, pos, player, hand, null);
  }

  static InteractionResult interact(Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
    if (!level.hasChunkAt(pos)) return InteractionResult.FAIL;
    var controller = level.getBlockEntity(pos);
    // Both Engine seats are on the frame. The central opening is never an input.
    if (controller instanceof WorkshopBlockEntity engine && engine.kind() == WorkshopKind.GRAFTING
        && engine.formed()) return InteractionResult.PASS;
    // The stump straddles the controller and its front frames. The roots behind it are scenery.
    if (controller instanceof WorkshopBlockEntity bell && bell.kind() == WorkshopKind.BELL && bell.formed()
        && (hit == null || !pos.equals(hit.getBlockPos()) || WorkshopControls.pick(
            WorkshopPattern.of(bell.kind(), bell.layout()), pos, bell.front(), hit.getLocation()) != WorkshopPort.TARGET))
      return InteractionResult.PASS;
    if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
    if (!(player instanceof ServerPlayer operator) || player.level() != server
        || player.isSpectator() || !player.isAlive() || !player.getAbilities().mayBuild
        || !server.mayInteract(player, pos)
        || player.distanceToSqr(Vec3.atCenterOf(pos)) > 64) return InteractionResult.FAIL;
    if (controller instanceof WorkshopBlockEntity workshop)
      workshop.use(server, operator, hand,
          workshop.kind() == WorkshopKind.GRAFTING ? WorkshopPort.FRAME : WorkshopPort.TARGET);
    else if (server.getBlockState(pos).is(WorkshopContent.FRAME.get()))
      WorkshopFrameBlock.operate(server, pos, operator, hand, hit);
    else WorkshopPattern.route(server, operator, hand, pos);
    return InteractionResult.SUCCESS;
  }
}
