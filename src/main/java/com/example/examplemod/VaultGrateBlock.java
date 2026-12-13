package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Moving visual vanes leave the walking surface level, so a warning cannot trap a player. */
public final class VaultGrateBlock extends Block {
  public static final BooleanProperty LIT = BlockStateProperties.LIT;

  public VaultGrateBlock(Properties p) {
    super(p);
    registerDefaultState(defaultBlockState().setValue(LIT, false));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(LIT);
  }

  @Override
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!state.getValue(LIT)) return;
    if (VaultSmith.activeFitting(level, pos, false)) level.scheduleTick(pos, this, 10);
    else level.setBlockAndUpdate(pos, state.setValue(LIT, false));
  }
}
