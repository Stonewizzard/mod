package com.example.examplemod.client;

import com.example.examplemod.RegionalStudies;
import com.example.examplemod.Rootsnout;
import com.example.examplemod.RootsnoutBed;
import com.example.examplemod.RootsnoutContent;
import com.example.examplemod.SpecimenBlockEntity;
import com.example.examplemod.SpecimenVolume;
import com.google.gson.JsonObject;
import java.util.Base64;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Native revival and two heights. Only the stage, helper stance and views are scripted. */
final class RootsnoutVisualQa {
  private static volatile BlockPos ground;
  private static volatile int helper = -1;

  private static void prepare(ServerPlayer player) {
    RegionalVisualQa.prepare(player);
    var level = player.level();
    var origin = RegionalVisualQa.origin;
    var at = origin.west(3).below();
    level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
    level.setBlockAndUpdate(origin.below(), Blocks.AIR.defaultBlockState());
    for (var site : new BlockPos[]{at, origin.east(3).below()})
      for (int x = -1; x <= 1; x++)
        for (int z = -7; z <= 0; z++)
          level.setBlockAndUpdate(site.offset(x, -1, z), Blocks.MOSS_BLOCK.defaultBlockState());
    for (int z = -7; z <= -5; z++)
      level.setBlockAndUpdate(at.offset(-1, -1, z), Blocks.AIR.defaultBlockState());
    player.getInventory().setItem(6, ItemStack.EMPTY);
    player.getInventory().setItem(7, new ItemStack(RootsnoutContent.FOSSIL.get()));
    player.inventoryMenu.broadcastChanges();
    helper = -1;
    ground = at;
    RegionalVisualQa.current = at;
  }

  private static void positionHelper(ServerPlayer player, BlockPos at) {
    var level = player.level();
    var feet = Vec3.atBottomCenterOf(at.north(2)).add(0, ground.getY() - at.getY(), 0);
    var grazers = level.getEntitiesOfClass(Rootsnout.class, new AABB(ground).inflate(10));
    if (grazers.size() != 1) throw new IllegalStateException("Expected one revived Rootsnout");
    var grazer = grazers.getFirst();
    if (helper != -1 && grazer.getId() != helper) throw new IllegalStateException("Helper changed");
    // The ground trial walks in from its birthplace. Stage only the second, elevated case.
    grazer.setNoAi(true);
    grazer.setDeltaMovement(Vec3.ZERO);
    if (!at.equals(ground)) grazer.snapTo(feet.x, feet.y, feet.z, 0, 0);
    helper = grazer.getId();
  }

  static void command(ServerPlayer player, String action) {
    if (player == null) return;
    if (action.equals("rootsnout_fixture")) prepare(player);
    if (ground == null) return;
    if (action.equals("rootsnout_pedestal")) {
      RegionalVisualQa.current = RegionalVisualQa.origin.east(3);
      if (player.getInventory().getItem(2).isEmpty()) {
        player.getInventory().setItem(2, RegionalStudies.sample(125, SpecimenVolume.Deposit.WOODED));
        player.inventoryMenu.broadcastChanges();
      }
      positionHelper(player, RegionalVisualQa.current);
    }
    var at = RegionalVisualQa.current;
    var foot = Vec3.atBottomCenterOf(at);
    var stand = Vec3.atBottomCenterOf(ground.north(6));
    double side = at.equals(ground) ? -1 : 1;
    double lift = at.equals(ground) ? 0 : 1;
    switch (action) {
      case "rootsnout_fixture", "rootsnout_moss" ->
          RegionalVisualQa.look(player, stand.add(-2.65, 2.38, .65), stand);
      case "rootsnout_sprout" ->
          RegionalVisualQa.look(player, stand.add(-2.1, 1.2, 1.42), stand.add(0, .2, 0));
      case "rootsnout_rise" ->
          RegionalVisualQa.look(player, stand.add(-2.82, 1.26, 1.82), stand.add(0, .7, 0));
      case "rootsnout_walk" ->
          RegionalVisualQa.look(player, foot.add(-4.35, 1.47, -3.53), foot.add(0, 1, -3.53));
      case "rootsnout_helper" -> {
        positionHelper(player, at);
        RegionalVisualQa.look(player, stand.add(-2.3, 1.89, 2.25), stand.add(0, 1, 0));
      }
      case "rootsnout_ground", "rootsnout_pedestal" ->
          RegionalVisualQa.look(player, foot.add(side * 2.4, 2.12, -.86), foot);
      case "rootsnout_face" ->
          RegionalVisualQa.look(player, foot.add(side * 1.72, 1.72, -1.98),
              foot.add(.03125, .59375, -.5));
      case "rootsnout_offer" -> {
        if (at.equals(ground) && player.level().getEntity(helper) instanceof Rootsnout grazer) {
          grazer.setNoAi(false);
        }
        RegionalVisualQa.look(player, foot.add(side * 2.18, 1.74, -2.12),
              foot.add(.03125, .59375, -.4375));
      }
      case "rootsnout_side" ->
          RegionalVisualQa.look(player, foot.add(side * 2.64, 1.47 - lift * .35, -1.58),
              foot.add(0, .92 - lift * .35, -1.52));
      case "rootsnout_overhead" ->
          RegionalVisualQa.look(player, foot.add(side * 1.15, 4.46, -1.32),
              foot.add(0, .62, -1.32));
      case "rootsnout_open" ->
          RegionalVisualQa.look(player, foot.add(side * 1.35, 1.42, -1.45),
              foot.add(0, .56, -.42));
    }
  }

  static void observe(Minecraft mc, JsonObject state) {
    if (ground == null || mc.level == null || mc.player == null) return;
    var at = RegionalVisualQa.current;
    var player = mc.player;
    var moss = ground.north(6).below();
    state.addProperty("snoutGrowth", mc.level.getBlockEntity(moss) instanceof RootsnoutBed bed
        ? bed.growth(0) : -1);
    state.addProperty("snoutFossils", player.getInventory().countItem(RootsnoutContent.FOSSIL.get()));
    state.addProperty("snoutFossilHeld", player.getMainHandItem().is(RootsnoutContent.FOSSIL.get()));
    state.addProperty("snoutRoots", player.getInventory().countItem(Items.HANGING_ROOTS));
    state.addProperty("snoutDirt", mc.level.getBlockState(moss).is(Blocks.ROOTED_DIRT));
    state.addProperty("snoutMossAim", mc.hitResult instanceof BlockHitResult hit
        && hit.getBlockPos().equals(moss) && hit.getDirection() == Direction.UP);
    state.addProperty("snoutCount", mc.level.getEntitiesOfClass(Rootsnout.class, new AABB(ground).inflate(10)).size());
    state.addProperty("snoutHeight", at.getY() - ground.getY());
    state.addProperty("snoutOverhead", player.getEyePosition().y - at.getY() > 4);
    if (mc.level.getEntity(helper) instanceof Rootsnout grazer) {
      state.addProperty("snoutId", grazer.getId());
      state.addProperty("snoutTravel", grazer.stride(1));
      state.addProperty("snoutZ", grazer.getZ() - ground.getZ());
      state.addProperty("snoutTick", grazer.pullTicks());
      state.addProperty("snoutRaised", grazer.raisedPull());
      state.addProperty("snoutAligned", grazer.position().distanceToSqr(
          new Vec3(at.getX() + .5, ground.getY(), at.getZ() - 1.5)) < .0001);
    }
    if (!(mc.level.getBlockEntity(at) instanceof SpecimenBlockEntity study)) return;
    var volume = study.volume();
    state.addProperty("snoutMask", Base64.getEncoder().encodeToString(volume.cuts()));
    state.addProperty("snoutKnot", volume.material(SpecimenVolume.cell(8, 9, 1)).name());
    state.addProperty("snoutPose", volume.pose().name());
    // Check the entire protective layer and buried reward, independent of the torn crust.
    int hash = 1;
    for (int i = 0; i < SpecimenVolume.CELLS; i++) {
      var cell = volume.material(i);
      if (!cell.relic() && cell != SpecimenVolume.Material.DUST) cell = SpecimenVolume.Material.AIR;
      hash = 31 * hash + cell.ordinal();
    }
    state.addProperty("snoutMaterials", hash);
  }

  private RootsnoutVisualQa() {}
}
