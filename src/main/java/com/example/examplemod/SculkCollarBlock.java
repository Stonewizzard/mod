package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SculkCollarBlock extends BaseEntityBlock {
  private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 6, 16);

  public SculkCollarBlock(Properties properties) { super(properties); }

  @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
  @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
      CollisionContext context) { return SHAPE; }
  @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new SculkCollarBlockEntity(pos, state);
  }

  @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
      LivingEntity placer, ItemStack stack) {
    super.setPlacedBy(level, pos, state, placer, stack);
    if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof SculkCollarBlockEntity collar)
      collar.fit(player, stack);
  }

  @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
      Player player, BlockHitResult hit) {
    if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
    if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof SculkCollarBlockEntity collar)
      AnvilWork.message(player, collar.tap(server));
    return InteractionResult.SUCCESS;
  }
}
