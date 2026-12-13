package com.example.examplemod;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;

/** The item carries a chest identity and the player who marked it. A broken collar drops unlinked. */
public final class SculkCollarItem extends BlockItem {
  private static final String KEY = "examplemod:sculk_chest";

  public SculkCollarItem(Block block, Properties properties) {
    super(block, properties);
  }

  static CompoundTag mark(ItemStack stack) {
    return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompoundOrEmpty(KEY);
  }

  public static BlockPos destination(ItemStack stack) {
    var tag = mark(stack);
    if (!tag.contains("X") || !tag.contains("Y") || !tag.contains("Z")) return null;
    return new BlockPos(tag.getIntOr("X", Integer.MIN_VALUE), tag.getIntOr("Y", Integer.MIN_VALUE),
        tag.getIntOr("Z", Integer.MIN_VALUE));
  }

  @Override public Component getName(ItemStack stack) {
    var at = destination(stack);
    return at == null ? super.getName(stack) : super.getName(stack).copy().append(" • " + at.toShortString());
  }

  /** Never generate loot, force a chunk, or link just half of a double chest. */
  static ChestBlockEntity chest(ServerPlayer player, BlockPos pos) {
    var level = player.level();
    if (pos == null || !RunicLink.allowed(player) || !level.isInWorldBounds(pos)
        || !level.getWorldBorder().isWithinBounds(pos) || !level.hasChunkAt(pos)
        || !level.mayInteract(player, pos)) return null;
    for (var side : Direction.Plane.HORIZONTAL)
      if (!level.hasChunkAt(pos.relative(side, 2))) return null;
    var state = level.getBlockState(pos);
    if (!state.is(Blocks.CHEST) || state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
        || !(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)
        || chest.isRemoved() || chest.getLootTable() != null || !chest.canOpen(player)
        || ChestBlock.isChestBlockedAt(level, pos)) return null;
    return chest;
  }

  static boolean matches(ServerPlayer player, BlockPos pos, String identity) {
    var chest = chest(player, pos);
    return chest != null && !identity.isEmpty() && chest.hasData(SculkCollarContent.CHEST_ID)
        && identity.equals(chest.getData(SculkCollarContent.CHEST_ID));
  }

  @Override
  public InteractionResult useOn(UseOnContext context) {
    var level = context.getLevel();
    var pos = context.getClickedPos();
    var user = context.getPlayer();
    if (user == null || !user.isShiftKeyDown() || !level.hasChunkAt(pos)) return InteractionResult.FAIL;
    var stack = context.getItemInHand();
    if (level.getBlockState(pos).is(Blocks.CHEST)) {
      if (user instanceof ServerPlayer player && RunicLink.canTouch(player, pos)) {
        var chest = chest(player, pos);
        if (chest == null) {
          AnvilWork.message(player, "Choose one accessible, unlocked chest • Open loot first");
          return InteractionResult.SUCCESS;
        }
        if (!chest.hasData(SculkCollarContent.CHEST_ID)) {
          chest.setData(SculkCollarContent.CHEST_ID.get(), UUID.randomUUID().toString());
          chest.setChanged();
        }
        var root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var tag = new CompoundTag();
        tag.putInt("X", pos.getX());
        tag.putInt("Y", pos.getY());
        tag.putInt("Z", pos.getZ());
        tag.putString("Id", chest.getData(SculkCollarContent.CHEST_ID));
        tag.putString("Owner", player.getUUID().toString());
        tag.putString("Dimension", level.dimension().identifier().toString());
        root.put(KEY, tag);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        AnvilWork.message(player, "Chest marked • Sneak-place on Collection to pause automatic delivery");
      }
      return InteractionResult.SUCCESS;
    }
    if (context.getClickedFace() != Direction.UP
        || !level.getBlockState(pos).is(ForgeRunes.BLOCKS.get(ForgeRune.COLLECTION).get()))
      return InteractionResult.FAIL;
    if (user instanceof ServerPlayer player) {
      var error = SculkCollarBlockEntity.checkFit(player, pos.above(), stack);
      if (error != null) {
        AnvilWork.message(player, error);
        return InteractionResult.FAIL;
      }
    }
    return super.useOn(context);
  }
}
