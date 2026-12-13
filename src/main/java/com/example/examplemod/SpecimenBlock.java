package com.example.examplemod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SpecimenBlock extends BaseEntityBlock {
  private static final VoxelShape UNCUT = new SpecimenShape(new SpecimenVolume());

  public SpecimenBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new SpecimenBlockEntity(pos, state);
  }

  @Override
  protected RenderShape getRenderShape(BlockState state) {
    return RenderShape.INVISIBLE;
  }

  @Override
  public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, Mob mob) {
    return mob instanceof Cruncher ? PathType.BLOCKED : null;
  }

  @Override
  protected VoxelShape getShape(
      BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
    return world.getBlockEntity(pos) instanceof SpecimenBlockEntity specimen
        ? specimen.shape()
        : UNCUT;
  }

  @Override
  public void setPlacedBy(
      Level level, BlockPos pos, BlockState state, LivingEntity player, ItemStack stack) {
    super.setPlacedBy(level, pos, state, player, stack);
    if (level instanceof ServerLevel
        && level.getBlockEntity(pos) instanceof SpecimenBlockEntity specimen) {
      specimen.place(stack);
      if (player instanceof Player p) AnvilWork.message(p, specimen.hint());
    }
  }

  @Override
  protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
    if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY)
        instanceof SpecimenBlockEntity specimen) return List.of(specimen.pickup());
    return List.of();
  }

  @Override
  protected InteractionResult useItemOn(
      ItemStack stack,
      BlockState state,
      Level level,
      BlockPos pos,
      Player player,
      InteractionHand hand,
      BlockHitResult hit) {
    if (!stack.isEmpty() && ArchaeologyContent.role(stack) == 0) return InteractionResult.PASS;
    if (stack.isEmpty() && ArchaeologyContent.role(player.getOffhandItem()) != 0)
      return InteractionResult.PASS;
    if (level.getBlockEntity(pos) instanceof SpecimenBlockEntity specimen)
      specimen.interact(player, hand, hit);
    return InteractionResult.SUCCESS;
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty())
      return InteractionResult.PASS;
    if (level.getBlockEntity(pos) instanceof SpecimenBlockEntity specimen)
      specimen.interact(player, InteractionHand.MAIN_HAND, hit);
    return InteractionResult.SUCCESS;
  }
}
