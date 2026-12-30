package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The block state carries the selector. No ticker, stored study, inventory or custom packets. */
public final class StrataImagerBlockEntity extends BlockEntity {
  private final LabSurface surface = new LabSurface();

  public StrataImagerBlockEntity(BlockPos pos, BlockState state) {
    super(LabContent.IMAGER_ENTITY.get(), pos, state);
  }

  public Map reading() {
    if (level == null || isRemoved()) return Map.PARKED;
    var state = getBlockState();
    var front = state.getValue(StrataImagerBlock.FACING);
    return surface.read(level, worldPosition.relative(front.getOpposite()), front,
        state.getValue(StrataImagerBlock.VIEW));
  }

  public static final class Map {
    public static final int BRUSH = 7;
    static final Map PARKED = new Map(0, 0, new byte[0], 0);
    private final byte[] pixels;
    public final int columns, rows, targets;

    Map(int columns, int rows, byte[] pixels, int targets) {
      this.columns = columns;
      this.rows = rows;
      this.targets = targets;
      this.pixels = pixels;
    }

    public int pixel(int col, int row) {
      return pixels[row * columns + col];
    }

    public boolean active() {
      return rows > 0;
    }
  }
}
