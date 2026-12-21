package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A single disposable Survival journey. Only native inputs may link, transfer, mend and collect. */
final class BankTripVisualQa {
  private static BlockPos tree, bed, bank;
  private static ItemStack reference;
  private static volatile String scene;
  private static volatile JsonObject proof;
  private static Object lastSwing;
  private static int swings;

  static void command(ServerPlayer player, String mark) {
    var level = player.level();
    if (mark.equals("setup")) {
      tree = player.blockPosition().north(5).west(4);
      bed = tree.east(8);
      bank = tree.south(10);
      WorkshopPattern.build(level, tree, Direction.SOUTH, WorkshopKind.ARRAY, 2);
      WorkshopPattern.build(level, bed, Direction.SOUTH, WorkshopKind.ARRAY, 11);
      level.setBlockAndUpdate(bank, AncientAnvilContent.ANVIL.get().defaultBlockState()
          .setValue(AncientAnvilBlock.FACING, Direction.NORTH));
      AncientAnvilBlockEntity.refresh(level, bank, level.getBlockState(bank));
      player.setGameMode(GameType.SURVIVAL);
      player.giveExperiencePoints(27);
      var inv = player.getInventory();
      inv.clearContent();
      inv.setItem(0, new ItemStack(RunicContent.ROD.get()));
      reference = new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
      reference.setDamageValue(23);
      reference.set(DataComponents.CUSTOM_NAME, Component.literal("Riverbed"));
      var tag = new CompoundTag();
      tag.putString("examplemod:bank_trip", UUID.randomUUID().toString());
      reference.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
      inv.setItem(1, reference.copy());
      player.inventoryMenu.broadcastChanges();
    } else if (mark.startsWith("check-")) {
      var snapshot = new JsonObject();
      read(player, snapshot);
      snapshot.addProperty("checkpoint", mark);
      proof = snapshot;
    } else {
      var willow = Vec3.atBottomCenterOf(tree);
      var spindle = Vec3.atBottomCenterOf(bed);
      switch (mark) {
        case "hold", "resume" -> level.tickRateManager().setFrozen(mark.equals("hold"));
        case "orb" -> {
          level.tickRateManager().setFrozen(true);
          level.addFreshEntity(new ExperienceOrb(level, willow.x, willow.y + 1.2, willow.z, 7));
        }
        case "bank" -> player.connection.teleport(willow.x, willow.y, willow.z + 6.3, 0, 14.7F);
        case "lantern" -> player.connection.teleport(willow.x + 1, willow.y, willow.z + 4.9, 180, -10.7F);
        case "bed" -> player.connection.teleport(spindle.x, spindle.y, spindle.z + 2.7, 180, 14.5F);
        case "button" -> player.connection.teleport(spindle.x + 2, spindle.y, spindle.z + 2.7, 180, 3.8F);
        case "view" -> player.connection.teleport(spindle.x, spindle.y, spindle.z + 3.9, 180, -3);
        case "shell" -> player.connection.teleport(spindle.x, spindle.y, spindle.z + 2.65, 180, 9.6F);
        default -> throw new IllegalArgumentException(mark);
      }
    }
    scene = mark;
  }

  private static void read(Player player, JsonObject out) {
    var level = player.level();
    if (!(level.getBlockEntity(tree) instanceof WorkshopBlockEntity willow)
        || !(level.getBlockEntity(bed) instanceof WorkshopBlockEntity spindle)
        || !(level.getBlockEntity(bank) instanceof AncientAnvilBlockEntity anvil)) return;
    out.addProperty("tripReady", willow.formed() && willow.layout() == 2 && willow.design() == 0
        && spindle.formed() && spindle.layout() == 11 && spindle.design() == 1);
    out.addProperty("tripBank", anvil.storedExperience());
    out.addProperty("tripXP", AnvilExperience.available(player));
    var inv = player.getInventory();
    var rod = inv.getItem(0);
    out.addProperty("tripLinked", rod.is(RunicContent.ROD.get()) && bank.equals(RunicLink.read(rod).pos()));
    var orbs = level.getEntitiesOfClass(ExperienceOrb.class, new AABB(tree).inflate(2,0,2).expandTowards(0,1,0));
    out.addProperty("tripLoose", orbs.stream().mapToInt(ExperienceOrb::getValue).sum());
    out.addProperty("tripPulse", willow.process().ticks);
    var p = spindle.process();
    out.addProperty("tripPhase", p.phase);
    out.addProperty("tripTicks", p.ticks);
    out.addProperty("tripSealed", p.cocoon);
    var area = new AABB(bed).inflate(4);
    out.addProperty("tripShells", level.getEntitiesOfClass(SpindleCocoon.class, area).size());
    var drill = ExampleMod.ARCHAEOLOGY_DRILL.get();
    var drops = level.getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(drill));
    out.addProperty("tripDrops", drops.stream().mapToInt(e -> e.getItem().getCount()).sum());
    out.addProperty("tripInventory", inv.countItem(drill));
    out.addProperty("tripTarget", p.target.getCount());
    if (player instanceof ServerPlayer) {
      // Compare every component, including the unique mark, with only the observed wear adjusted.
      var tool = p.target;
      if (tool.isEmpty() && !drops.isEmpty()) tool = drops.getFirst().getItem();
      for (int slot = 0; slot < inv.getContainerSize() && tool.isEmpty(); slot++)
        if (inv.getItem(slot).is(drill)) tool = inv.getItem(slot);
      var expected = reference.copy();
      expected.setDamageValue(tool.getDamageValue());
      out.addProperty("wear", tool.getDamageValue());
      out.addProperty("exact", ItemStack.matches(expected, tool));
    }
  }

  static void observe(Minecraft mc, JsonObject state) {
    String mark = scene;
    if (mark == null || mc.level == null || mc.player == null) return;
    state.addProperty("tripScene", mark);
    if (mark.startsWith("check-")) state.add("tripProof", proof);
    read(mc.player, state);
    state.addProperty("tripFrozen", mc.level.tickRateManager().isFrozen());
    var hand = mc.player.getMainHandItem();
    state.addProperty("tripHand", hand.isEmpty() ? "empty" : hand.is(RunicContent.ROD.get()) ? "rod"
        : hand.is(ExampleMod.ARCHAEOLOGY_DRILL.get()) ? "drill" : "other");
    var swing = mc.player.getCurrentSwing();
    if (swing != null && swing != lastSwing) swings++;
    lastSwing = swing;
    state.addProperty("tripSwings", swings);
    if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof SpindleCocoon)
      state.addProperty("tripAim", "shell");
    if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
      var pos = hit.getBlockPos();
      if (bank.equals(AnvilWork.core(mc.level, pos))) state.addProperty("tripAim", "bank");
      else if (tree.offset(1,2,1).equals(pos)) state.addProperty("tripAim", "lantern");
      else if (bed.equals(pos)) state.addProperty("tripAim", "bed");
      else if (bed.offset(2,1,0).equals(pos) && mc.level.getBlockEntity(bed) instanceof WorkshopBlockEntity be
          && WorkshopTests.aimedControl(be, hit) == WorkshopPort.PULL) state.addProperty("tripAim", "button");
    }
  }
}
