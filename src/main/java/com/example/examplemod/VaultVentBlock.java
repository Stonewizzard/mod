package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class VaultVentBlock extends Block {
  public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

  public VaultVentBlock(Properties p) {
    super(p);
    registerDefaultState(defaultBlockState().setValue(OPEN, false));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(OPEN);
  }

  @Override
  protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
      Player player, InteractionHand hand, BlockHitResult hit) {
    if (stack.isEmpty()) return useWithoutItem(state, level, pos, player, hit);
    if (player instanceof ServerPlayer server)
      AnvilWork.message(server, "Empty your hand to turn the pressure vent");
    return InteractionResult.SUCCESS;
  }

  @Override
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    if (player instanceof ServerPlayer server && !VaultSmith.vent(server, pos))
      return InteractionResult.FAIL;
    return InteractionResult.SUCCESS;
  }

  @Override
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!state.getValue(OPEN)) return;
    if (VaultSmith.activeFitting(level, pos, true)) level.scheduleTick(pos, this, 10);
    else level.setBlockAndUpdate(pos, state.setValue(OPEN, false));
  }
}
