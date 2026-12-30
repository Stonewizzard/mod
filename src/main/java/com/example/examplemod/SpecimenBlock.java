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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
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
    registerDefaultState(stateDefinition.any().setValue(GeodeFootprint.SECTION, 0));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(GeodeFootprint.SECTION);
  }

  @Override
  public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state,
      boolean includeData, Player player) {
    // A normal Creative pick repeats the formation from any section. Only its fresh
    // template travels to the hotbar. Never copy a sealed study or the player's cuts.
    if (!includeData && player != null && player.isCreative()) {
      var owner = GeodeFootprint.study(level, pos, state);
      if (owner != null && owner.volume().physical != null) {
        var bed = owner.volume().physical.layout.bed;
        if (bed instanceof RolledFormation) return GeodeItem.sized(GeodeShell.unopenedLayered(),owner.span());
        if (bed instanceof CoreFormation core) return GeodeItem.sized(GeodeShell.core(core.hard), owner.span());
        if (bed instanceof OutcropFormation || bed instanceof MineralFormation || bed instanceof TerrainFormation)
          return GeodeItem.sized(GeodeShell.unopened(bed.deposit), owner.span());
        var named = LayeredGeode.namedBed(bed.kind);
        if (named != null) return GeodeItem.sized(named.template(), owner.span());
        if (bed instanceof ReefFormation) return RegionalStudies.reef(owner.span());
        if (bed instanceof MoonstoneFormation) return RegionalStudies.moonstone(owner.span());
        if (bed instanceof StormglassFormation) return RegionalStudies.tallStormglass();
      }
    }
    return super.getCloneItemStack(level, pos, state, includeData, player);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    var size = GeodeFootprint.of(context.getItemInHand());
    if (size != GeodeFootprint.SINGLE && !size.canPlace(context)) {
      if (context.getPlayer() instanceof net.minecraft.server.level.ServerPlayer p)
        AnvilWork.message(p, size == GeodeFootprint.TALL ? "Clear both blocks from here up"
            : "Clear " + size.span + "×" + size.high + "×" + size.span + " blocks east, up and south from here");
      return null;
    }
    return defaultBlockState().setValue(GeodeFootprint.SECTION, size.start);
  }

  @Override
  public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    // A player breaking the owner already uses the native loot path. Creative breaking a
    // side must clear the owner without routing through the Survival drop in remove().
    if (level instanceof ServerLevel server && player.getAbilities().instabuild
        && GeodeFootprint.of(state) != GeodeFootprint.SINGLE) {
      var owner = GeodeFootprint.study(server, pos, state);
      if (owner != null && !pos.equals(owner.getBlockPos()))
        server.removeBlock(owner.getBlockPos(), false);
    }
    return super.playerWillDestroy(level, pos, state, player);
  }

  @Override
  protected void affectNeighborsAfterRemoval(
      BlockState state, ServerLevel level, BlockPos pos, boolean moving) {
    super.affectNeighborsAfterRemoval(state, level, pos, moving);
    GeodeFootprint.remove(level, pos, state);
  }

  public static SpecimenBlockEntity study(BlockGetter level, BlockPos pos) {
    return GeodeFootprint.study(level, pos, level.getBlockState(pos));
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return pos.equals(GeodeFootprint.corner(pos, state)) ? new SpecimenBlockEntity(pos, state) : null;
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
    var specimen = GeodeFootprint.study(world, pos, state);
    return specimen != null ? specimen.shape(pos) : UNCUT;
  }

  @Override
  public void setPlacedBy(
      Level level, BlockPos pos, BlockState state, LivingEntity player, ItemStack stack) {
    super.setPlacedBy(level, pos, state, player, stack);
    if (level instanceof ServerLevel server
        && level.getBlockEntity(pos) instanceof SpecimenBlockEntity specimen) {
      specimen.place(stack);
      var size = GeodeFootprint.of(state);
      if (size != GeodeFootprint.SINGLE) size.fill(server, pos);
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
    var offering = stack.isEmpty() ? player.getOffhandItem() : stack;
    // Even a rejected Brood offer can plant on the adjacent block if it reaches BlockItem.
    boolean fungus = offering.is(Items.CRIMSON_FUNGUS) && !player.isShiftKeyDown();
    if (fungus || offering.is(Items.HONEYCOMB)) {
      var owner = study(level, pos);
      if (owner != null && (fungus ? RegionalChallenge.BROOD.awaitingRelease(owner.volume())
          : RegionalChallenge.AMBER.ready(owner.volume()))) {
        if (stack.isEmpty()) return InteractionResult.PASS;
        owner.interact(player, hand, hit);
        return InteractionResult.SUCCESS;
      }
    }
    if (!stack.isEmpty() && ArchaeologyContent.role(stack) == 0) return InteractionResult.PASS;
    if (stack.isEmpty() && ArchaeologyContent.role(player.getOffhandItem()) != 0)
      return InteractionResult.PASS;
    var specimen = study(level, pos);
    if (specimen != null) specimen.interact(player, hand, hit);
    return InteractionResult.SUCCESS;
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty())
      return InteractionResult.PASS;
    var specimen = study(level, pos);
    if (specimen != null) specimen.interact(player, InteractionHand.MAIN_HAND, hit);
    return InteractionResult.SUCCESS;
  }
}
