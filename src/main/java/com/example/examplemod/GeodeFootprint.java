package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;

/** Only the northwest bottom corner owns a study. Every other part encodes its offset
 * in block state, never a player-supplied absolute position or a second copy of the find. */
final class GeodeFootprint {
  // Ordinary = 0, Big = 1..8, Massive = 9..35. Old states default to ordinary.
  static final IntegerProperty SECTION = IntegerProperty.create("section", 0, 35);

  static int span(BlockState state) {
    int part = state.getValue(SECTION);
    return part == 0 ? 1 : part < 9 ? 2 : 3;
  }

  static int start(int n) {
    return n == 1 ? 0 : n == 2 ? 1 : 9;
  }

  static BlockPos corner(BlockPos pos, BlockState state) {
    int n = span(state);
    int offset = state.getValue(SECTION) - start(n);
    return pos.offset(-(offset % n), -(offset / (n * n)), -(offset / n % n));
  }

  static int index(BlockPos from, BlockPos pos, int n) {
    int x = pos.getX() - from.getX();
    int y = pos.getY() - from.getY();
    int z = pos.getZ() - from.getZ();
    if (x < 0 || x >= n || y < 0 || y >= n || z < 0 || z >= n) return -1;
    return x + n * (z + n * y);
  }

  private static BlockState section(BlockPos from, BlockPos pos, int n) {
    return ExampleMod.SPECIMEN.get().defaultBlockState()
        .setValue(SECTION, start(n) + index(from, pos, n));
  }

  private static Iterable<BlockPos> positions(BlockPos from, int n) {
    return BlockPos.betweenClosed(from, from.offset(n - 1, n - 1, n - 1));
  }

  static SpecimenBlockEntity study(BlockGetter world, BlockPos pos, BlockState state) {
    if (!state.is(ExampleMod.SPECIMEN.get())) return null;
    var from = corner(pos, state);
    if (world instanceof Level level && !level.hasChunkAt(from)) return null;
    return world.getBlockEntity(from) instanceof SpecimenBlockEntity be
        && !be.isRemoved() && be.span() == span(state) ? be : null;
  }

  static boolean canPlace(BlockPlaceContext context, int n) {
    var level = context.getLevel();
    var from = context.getClickedPos();
    var player = context.getPlayer();
    for (var pos : positions(from, n)) {
      if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos)
          || !level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).isAir()
          || player != null && (!player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())
              || level instanceof ServerLevel server && !server.mayInteract(player, pos))) return false;
    }
    return level.isUnobstructed(null, net.minecraft.world.phys.shapes.Shapes.create(
        new AABB(from).expandTowards(n - 1, n - 1, n - 1)));
  }

  static boolean accessible(ServerLevel level, BlockPos from, int n, Player player) {
    for (var pos : positions(from, n))
      if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
          || level.getBlockState(pos) != section(from, pos, n)
          || player != null && !level.mayInteract(player, pos)) return false;
    return true;
  }

  static void fill(ServerLevel level, BlockPos from, int n) {
    for (var pos : positions(from, n)) {
      if (pos.equals(from)) continue;
      if (!level.getBlockState(pos).isAir()
          || !level.setBlock(pos.immutable(), section(from, pos, n), Block.UPDATE_CLIENTS)) {
        level.destroyBlock(from, true);
        return;
      }
    }
  }

  static void remove(ServerLevel level, BlockPos pos, BlockState state) {
    int n = span(state);
    if (n == 1 || level.getBlockState(pos) == state) return;
    var from = corner(pos, state);
    if (!pos.equals(from)) {
      // Mining a satellite drops through the one owner. Subsequent callbacks see it gone.
      if (study(level, pos, state) != null) level.destroyBlock(from, true);
      return;
    }
    for (var other : positions(from, n))
      if (!other.equals(from) && level.hasChunkAt(other)
          && level.getBlockState(other) == section(from, other, n))
        level.removeBlock(other.immutable(), false);
  }
}
