package com.example.examplemod;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;

/** The first revival is independent of the find it unlocks. Planting transfers the fossil into the moss. */
public final class RootsnoutFossilItem extends Item {
  public RootsnoutFossilItem(Properties properties) {
    super(properties);
  }

  @Override
  public InteractionResult useOn(UseOnContext context) {
    if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
    if (!(context.getPlayer() instanceof ServerPlayer player) || !player.isAlive()
        || player.level() != level || player.isSpectator() || !player.getAbilities().mayBuild)
      return InteractionResult.FAIL;
    var held = player.getItemInHand(context.getHand());
    var moss = context.getClickedPos();
    if (held != context.getItemInHand() || !held.is(this) || held.isEmpty()
        || player.getCooldowns().isOnCooldown(held) || !level.hasChunkAt(moss)
        || !level.getWorldBorder().isWithinBounds(moss) || !level.mayInteract(player, moss))
      return InteractionResult.FAIL;
    if (context.getClickedFace() != Direction.UP || !level.getBlockState(moss).is(Blocks.MOSS_BLOCK)) {
      AnvilWork.message(player, "Use the fossil on the top of a moss block");
      return InteractionResult.SUCCESS;
    }
    var feet = moss.above();
    var click = context.getClickLocation();
    if (Math.abs(click.y - feet.getY()) > 1e-5 || !Rootsnout.visible(level, player, moss, click)
        || !level.mayInteract(player, feet)) return InteractionResult.FAIL;
    if (!level.isInWorldBounds(feet) || !level.getBlockState(feet).isAir()) {
      AnvilWork.message(player, "Clear the top of the moss to plant the fossil");
      return InteractionResult.SUCCESS;
    }
    if (!level.setBlockAndUpdate(moss, RootsnoutContent.BED.get().defaultBlockState()))
      return InteractionResult.FAIL;
    if (!(level.getBlockEntity(moss) instanceof RootsnoutBed bed)) {
      level.setBlockAndUpdate(moss, Blocks.MOSS_BLOCK.defaultBlockState());
      return InteractionResult.FAIL;
    }
    bed.plant(held.copyWithCount(1), !player.getAbilities().instabuild);
    if (!player.getAbilities().instabuild) held.shrink(1);
    level.playSound(null, moss, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, .8F, .75F);
    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
        moss.getX() + .5, feet.getY() + .1, moss.getZ() + .5, 6, .23, .04, .23, 0);
    return InteractionResult.SUCCESS;
  }
}
