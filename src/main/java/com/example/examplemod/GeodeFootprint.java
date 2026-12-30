package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;

/** The bottom northwest cell is the only owner. Every other section stores a local offset.
 * Preserve the numbers of every existing state when adding a new footprint. */
enum GeodeFootprint {
  SINGLE(1, 1, 0),
  BIG(2, 2, 1),
  MASSIVE(3, 3, 9),
  TALL(1, 2, 36);

  static final IntegerProperty SECTION = IntegerProperty.create("section", 0, 37);
  final int span, high, start;

  GeodeFootprint(int span, int high, int start) {
    this.span = span;
    this.high = high;
    this.start = start;
  }

  static GeodeFootprint of(BlockState state) {
    int section = state.getValue(SECTION);
    return section == 0 ? SINGLE : section < MASSIVE.start ? BIG : section < TALL.start ? MASSIVE : TALL;
  }

  static GeodeFootprint of(ItemStack stack) {
    return GeodeItem.tall(stack) ? TALL : cube(GeodeItem.span(stack));
  }

  private static GeodeFootprint cube(int span) {
    return switch (span) {
      case 1 -> SINGLE;
      case 2 -> BIG;
      case 3 -> MASSIVE;
      default -> throw new IllegalArgumentException("Unsupported geode width");
    };
  }

  static int start(int span) {
    return cube(span).start;
  }

  static BlockPos corner(BlockPos pos, BlockState state) {
    var size = of(state);
    int n = size.span;
    int offset = state.getValue(SECTION) - size.start;
    return pos.offset(-(offset % n), -(offset / (n * n)), -(offset / n % n));
  }

  int index(BlockPos from, BlockPos pos) {
    int x = pos.getX() - from.getX();
    int y = pos.getY() - from.getY();
    int z = pos.getZ() - from.getZ();
    if (x < 0 || x >= span || y < 0 || y >= high || z < 0 || z >= span) return -1;
    return x + span * (z + span * y);
  }

  private BlockState section(BlockPos from, BlockPos pos) {
    return ExampleMod.SPECIMEN.get().defaultBlockState()
        .setValue(SECTION, start + index(from, pos));
  }

  private Iterable<BlockPos> positions(BlockPos from) {
    return BlockPos.betweenClosed(from, from.offset(span - 1, high - 1, span - 1));
  }

  static SpecimenBlockEntity study(BlockGetter world, BlockPos pos, BlockState state) {
    if (!state.is(ExampleMod.SPECIMEN.get())) return null;
    var from = corner(pos, state);
    if (world instanceof Level level && !level.hasChunkAt(from)) return null;
    return world.getBlockEntity(from) instanceof SpecimenBlockEntity be
        && !be.isRemoved() && of(be.getBlockState()) == of(state) ? be : null;
  }

  boolean canPlace(BlockPlaceContext context) {
    var level = context.getLevel();
    var from = context.getClickedPos();
    var player = context.getPlayer();
    for (var pos : positions(from)) {
      if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos)
          || !level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).isAir()
          || player != null && (!player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())
              || level instanceof ServerLevel server && !server.mayInteract(player, pos))) return false;
    }
    return level.isUnobstructed(null, net.minecraft.world.phys.shapes.Shapes.create(
        new AABB(from).expandTowards(span - 1, high - 1, span - 1)));
  }

  private static boolean available(ServerLevel level, BlockPos pos, Player player) {
    return level.hasChunkAt(pos)
        && level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null
        && level.getWorldBorder().isWithinBounds(pos)
        && (player == null || level.mayInteract(player, pos));
  }

  boolean accessible(ServerLevel level, BlockPos from, Player player) {
    for (var pos : positions(from))
      if (!available(level, pos, player) || level.getBlockState(pos) != section(from, pos)) return false;
    return true;
  }

  // A remote section can be replaced while its owner is unloaded. Never force a chunk
  // for recovery, and require the normal permissions across the entire original footprint.
  boolean canPackIncomplete(ServerLevel level, BlockPos from, Player player) {
    if (this == SINGLE) return false;
    for (var pos : positions(from))
      if (!available(level, pos, player)) return false;
    return level.getBlockState(from) == section(from, from);
  }

  static void fill(ServerLevel level, BlockPos from, int span) {
    cube(span).fill(level, from);
  }

  void fill(ServerLevel level, BlockPos from) {
    for (var pos : positions(from)) {
      if (pos.equals(from)) continue;
      if (!level.getBlockState(pos).isAir()
          || !level.setBlock(pos.immutable(), section(from, pos), Block.UPDATE_CLIENTS)) {
        level.destroyBlock(from, true);
        return;
      }
    }
  }

  static void remove(ServerLevel level, BlockPos pos, BlockState state) {
    var size = of(state);
    if (size == SINGLE || level.getBlockState(pos) == state) return;
    var from = corner(pos, state);
    if (!pos.equals(from)) {
      // Mining a satellite drops through the one owner. Subsequent callbacks see it gone.
      if (study(level, pos, state) != null) level.destroyBlock(from, true);
      return;
    }
    for (var other : size.positions(from))
      if (!other.equals(from) && level.hasChunkAt(other)
          && level.getBlockState(other) == size.section(from, other))
        level.removeBlock(other.immutable(), false);
  }
}
