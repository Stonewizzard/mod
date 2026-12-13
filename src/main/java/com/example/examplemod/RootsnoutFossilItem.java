package com.example.examplemod;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The first revival is independent of the find it unlocks. A rejected birth keeps the fossil. */
public final class RootsnoutFossilItem extends Item {
  public RootsnoutFossilItem(Properties properties) {
    super(properties.component(DataComponents.LORE, new ItemLore(List.of(
        Component.literal("Step back and use on top of a moss block"),
        Component.literal("Lead the grazer with hanging roots")))));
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
    var from = feet.offset(-1, 0, -2);
    var to = feet.offset(1, 2, 2);
    var room = new AABB(Vec3.atLowerCornerOf(from), Vec3.atLowerCornerOf(to.offset(1, 1, 1)));
    if (room.intersects(player.getBoundingBox())) {
      AnvilWork.message(player, "Step back out of the 3 × 5 space above the moss");
      return InteractionResult.SUCCESS;
    }
    if (!clear(level, from, to, room)) {
      AnvilWork.message(player, "Clear 3 wide × 5 north to south × 3 high above the moss");
      return InteractionResult.SUCCESS;
    }
    var helper = RootsnoutContent.ROOTSNOUT.get().create(level, EntitySpawnReason.TRIGGERED);
    if (helper == null) return InteractionResult.FAIL;
    var at = Vec3.atBottomCenterOf(feet);
    helper.snapTo(at.x, at.y, at.z, 0, 0);
    if (held.has(DataComponents.CUSTOM_NAME)) helper.setCustomName(held.get(DataComponents.CUSTOM_NAME));
    helper.wakeOnMoss();
    if (!level.noCollision(helper) || !level.addFreshEntity(helper)) {
      AnvilWork.message(player, "Revival blocked • Fossil kept");
      return InteractionResult.SUCCESS;
    }
    if (!player.getAbilities().instabuild) held.shrink(1);
    level.playSound(null, feet, SoundEvents.SNIFFER_EGG_HATCH, SoundSource.NEUTRAL, .8F, 1.25F);
    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y + .5, at.z, 9, .5, .45, .5, 0);
    AnvilWork.message(player, "Rootsnout revived • Lead it with hanging roots");
    return InteractionResult.SUCCESS;
  }

  private static boolean clear(ServerLevel level, BlockPos from, BlockPos to, AABB area) {
    for (var pos : BlockPos.betweenClosed(from, to)) {
      if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos)
          || !level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).isAir())
        return false;
    }
    return level.getEntitiesOfClass(LivingEntity.class, area,
        other -> other.isAlive() && !other.isSpectator()).isEmpty();
  }
}
