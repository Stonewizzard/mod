package com.example.examplemod;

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
}
