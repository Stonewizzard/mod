package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** One disposable Survival take. Setup alone positions the player and supplies equipment. */
final class SpindleStanceQa implements Consumer<ServerTickEvent.Pre> {
  private final ServerPlayer player;
  private final Direction front, right;
  private final BlockPos at, core;
  private final WorkshopBlockEntity bed;
  private final AncientAnvilBlockEntity bank;
  private final Vec3 stance, watch;
  private final ItemStack drill, repaired;
  private final UUID mark = UUID.randomUUID();
  private final int initialXP;
  private Vec3 previous;
  private boolean watching;
  private volatile int ticks;
  private volatile UUID shell, drop;
  private volatile boolean collected;
  private volatile double walked;
  private volatile String error = "";

  SpindleStanceQa(ServerPlayer player, BlockPos center, Direction front) {
    this.player = player;
    this.front = front;
    right = front.getCounterClockWise();
    var level = player.level();
    // Separate plots face inwards. The linked anvil is behind the player on each one.
    at = center.relative(front.getOpposite(), 13);
    core = at.relative(front, 7);
    bed = WorkshopPattern.build(level, at, front, WorkshopKind.ARRAY, 11);
    level.setBlockAndUpdate(core, AncientAnvilContent.ANVIL.get().defaultBlockState()
        .setValue(AncientAnvilBlock.FACING, front.getOpposite()));
    AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
    bank = (AncientAnvilBlockEntity) level.getBlockEntity(core);
    player.setGameMode(GameType.SURVIVAL);
    initialXP = AnvilExperience.available(player);
    var inv = player.getInventory();
    inv.clearContent();
    inv.setItem(0, new ItemStack(RunicContent.ROD.get()));
    drill = new ItemStack(switch (front) {
      case SOUTH, EAST -> ArchaeologyContent.PRECISION_DRILL.get();
      case WEST -> ArchaeologyContent.RESONANT_DRILL.get();
      default -> ExampleMod.ARCHAEOLOGY_DRILL.get();
    });
    drill.setDamageValue(16);
    drill.set(DataComponents.CUSTOM_NAME, Component.literal("Riverbed"));
    var data = new CompoundTag();
    data.putString("examplemod:stance", mark.toString());
    drill.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    repaired = drill.copy();
    repaired.setDamageValue(0);
    inv.setItem(1, drill.copy());
    player.inventoryMenu.broadcastChanges();
    previous = stance = local(0, 0, -44);
    watch = local(0, 30, 0);
    player.setDeltaMovement(Vec3.ZERO);
    if (!player.teleportTo(level, stance.x, stance.y, stance.z, Set.of(), front.toYRot(), 13, true))
      throw new IllegalStateException("Could not set the initial Survival stance");
  }

  private Vec3 local(double x, double y, double z) {
    return Vec3.atBottomCenterOf(at).add(
        (right.getStepX()*x-front.getStepX()*z)/16, y/16, (right.getStepZ()*x-front.getStepZ()*z)/16);
  }

  void aim(String target) {
    if (!watching) {
      watching = true;
      NeoForge.EVENT_BUS.addListener(ServerTickEvent.Pre.class, this);
    }
    var point = switch (target) {
      case "bank" -> Vec3.atBottomCenterOf(core).add(0, .62, 0);
      case "bed" -> local(0, 15, 0);
      case "button" -> local(32, 23.5, -7.5);
      case "shell" -> player.level().getEntity(shell).getBoundingBox().getCenter();
      default -> throw new IllegalArgumentException(target);
    };
    player.lookAt(EntityAnchorArgument.Anchor.EYES, point);
  }

  // Check every server tick, including both ends of the full, unfrozen repair.
  @Override public void accept(ServerTickEvent.Pre event) {
    var level = player.level();
    var pos = player.position();
    var delta = pos.subtract(stance);
    var clock = event.getServer().tickRateManager();
    if (!player.onGround() || player.isShiftKeyDown() || player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL
        || clock.isFrozen() || clock.tickrate() != 20 || !bed.formed() || bed.front() != front || bed.layout() != 11
        || bed.design() != 1 || level.getBlockEntity(at) != bed || level.getBlockEntity(core) != bank)
      error = "Lost ground, Survival, clock or fixture";
    if (drop == null && pos.distanceToSqr(stance) > .000001) error = "Moved before the punch released the drill";
    if (Math.abs(delta.x*right.getStepX() + delta.z*right.getStepZ()) > .01 || Math.abs(delta.y) > .001
        || pos.distanceToSqr(previous) > .25) error = "Unexpected movement during pickup";
    previous = pos;
    walked = -delta.x*front.getStepX() - delta.z*front.getStepZ();

    var p = bed.process();
    var area = new AABB(at).inflate(4);
    var shells = level.getEntitiesOfClass(SpindleCocoon.class, area);
    var items = level.getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(drill.getItem()));
    var inv = player.getInventory();
    int held = inv.countItem(drill.getItem());
    if (p.phase == 2) {
      if (p.duration != SpindlePose.DURATION || p.ticks != SpindlePose.DURATION - ticks || p.cocoon)
        error = "Wrong repair clock at " + ticks;
      if (ticks++ == 0) player.lookAt(EntityAnchorArgument.Anchor.EYES, watch);
    } else if (p.phase != 0 || p.ticks != 0 || p.duration != 0 || ticks != 0 && ticks != SpindlePose.DURATION)
      error = "Early end or unexpected phase";
    boolean paid = ticks > 0;
    var expected = paid ? repaired : drill;
    if (AnvilExperience.available(player) + bank.storedExperience() != initialXP - (paid ? 4 : 0)
        || paid && (bank.storedExperience() != 6 || !RunicLink.read(inv.getItem(0)).pos().equals(core)))
      error = "Changed debit, player XP or rod link";
    if (held + p.target.getCount() + items.size() != 1 || !p.target.isEmpty() && !ItemStack.matches(p.target, expected)
        || held == 1 && inv.findSlotMatchingItem(expected) < 0 || !items.isEmpty() && !ItemStack.matches(items.getFirst().getItem(), expected))
      error = "Missing, changed or duplicated marked drill";
    boolean wrapped = paid && p.phase == 0 && !p.target.isEmpty();
    if (p.cocoon != wrapped || shells.size() != (wrapped ? 1 : 0)) error = "Missing or early shell";
    if (wrapped && shells.size() == 1) {
      var id = shells.getFirst().getUUID();
      if (shell != null && !shell.equals(id)) error = "Shell changed before collection";
      shell = id;
    }
    if (!items.isEmpty()) {
      var id = items.getFirst().getUUID();
      if (shell == null || drop != null && !drop.equals(id)) error = "Missing punch or second drop";
      drop = id;
    }
    if (paid && held == 1) {
      if (drop == null || walked <= 0) error = "Collection skipped ground drop or approach";
      else collected = true;
    }
    if (collected || !error.isEmpty()) NeoForge.EVENT_BUS.unregister(this);
  }

  void observe(Minecraft mc, JsonObject out) {
    var p = mc.player;
    var level = mc.level;
    if (!(level.getBlockEntity(at) instanceof WorkshopBlockEntity be)
        || !(level.getBlockEntity(core) instanceof AncientAnvilBlockEntity anvil)) return;
    var hand = p.getMainHandItem();
    var process = be.process();
    out.addProperty("face", front.name());
    out.addProperty("tier", ArchaeologyContent.tier(drill));
    out.addProperty("tag", mark.toString());
    out.addProperty("stance", p.onGround() && p.position().distanceToSqr(stance) < .000001);
    out.addProperty("standing", p.onGround() && !p.isShiftKeyDown());
    out.addProperty("watching", p.getLookAngle().dot(watch.subtract(p.getEyePosition()).normalize()) > .9999);
    out.addProperty("hud", !mc.gui.hud.isHidden());
    out.addProperty("survival", mc.gameMode.getPlayerMode() == GameType.SURVIVAL);
    out.addProperty("tps", level.tickRateManager().tickrate());
    out.addProperty("frozen", level.tickRateManager().isFrozen());
    out.addProperty("hand", hand.isEmpty() ? "empty" : hand.is(drill.getItem()) ? "drill"
        : hand.is(RunicContent.ROD.get()) ? "rod" : "other");
    out.addProperty("linked", RunicLink.read(p.getInventory().getItem(0)).pos().equals(core));
    out.addProperty("bank", anvil.storedExperience());
    out.addProperty("xp", AnvilExperience.available(p));
    out.addProperty("target", process.target.getCount());
    out.addProperty("wear", process.target.getDamageValue());
    out.addProperty("phase", process.phase);
    out.addProperty("sealed", process.cocoon);
    out.addProperty("ticks", ticks);
    out.addProperty("walked", walked);
    out.addProperty("error", error);
    var area = new AABB(at).inflate(4);
    var items = level.getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(drill.getItem()));
    out.addProperty("drops", items.size());
    out.addProperty("shells", level.getEntitiesOfClass(SpindleCocoon.class, area).size());
    out.addProperty("held", p.getInventory().countItem(drill.getItem()));
    if (shell != null) out.addProperty("shellId", shell.toString());
    if (drop != null && items.size() == 1 && drop.equals(items.getFirst().getUUID())
        && ItemStack.matches(items.getFirst().getItem(), repaired)) out.addProperty("dropId", drop.toString());
    out.addProperty("exactDrop", out.has("dropId"));
    out.addProperty("collected", collected && ItemStack.matches(hand, repaired));

    if (mc.hitResult == null) return;
    double distance = p.getEyePosition().distanceTo(mc.hitResult.getLocation());
    out.addProperty("distance", distance);
    if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof SpindleCocoon cocoon
        && cocoon.getUUID().equals(shell) && p.isWithinAttackRange(hand, cocoon.getBoundingBox(), 0) && distance <= 3)
      out.addProperty("aim", "shell");
    if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
        && distance <= Math.min(4.5, p.blockInteractionRange())) {
      var pos = hit.getBlockPos();
      if (core.equals(AnvilWork.core(level, pos))) out.addProperty("aim", "bank");
      else if (at.equals(pos)) out.addProperty("aim", "bed");
      else if (at.relative(right, 2).above().equals(pos) && WorkshopTests.aimedControl(be, hit) == WorkshopPort.PULL)
        out.addProperty("aim", "button");
    }
  }
}
