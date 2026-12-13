package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A pattern reads each required neighbor in place. Never load a chunk for a remote edge. */
public final class InwardRunes {
  private InwardRunes() {}

  public static boolean matches(Level level, BlockPos center, Block block, Direction... sides) {
    for (var side : sides) {
      var pos = center.relative(side);
      if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
      var state = level.getBlockState(pos);
      if (!state.is(block) || !state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
          || state.getValue(BlockStateProperties.HORIZONTAL_FACING) != side.getOpposite())
        return false;
    }
    return sides.length > 0;
  }
}
