package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import java.util.BitSet;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Disposable recovered-part fixtures only. Transfer and magnification require native input. */
final class MicroscopeVisualQa {
  private static volatile BlockPos at;

  static void prepare(ServerPlayer player, BlockPos imager) {
    at = imager.east(2);
    var level = player.level();
    for (int x = -8; x <= 8; x++)
      for (int z = -8; z <= 8; z++)
        level.removeBlock(imager.offset(x, 4, z), false);
    for (int x = -1; x <= 3; x++)
      level.setBlockAndUpdate(imager.offset(x, -1, 0), Blocks.POLISHED_TUFF.defaultBlockState());
    var tray = player.getInventory();
    var cuts = new BitSet(SpecimenVolume.CELLS);
    cuts.set(0, SpecimenVolume.CELLS);
    var crust = SpecimenVolume.Crust.BADLANDS;
    var pose = SpecimenVolume.Pose.FLAT;
    var left = SpecimenTip.reward(SpecimenTip.sample(381, 2, crust, pose),
        new SpecimenVolume(cuts.toByteArray(), 20, false, crust, pose), 85);
    ComponentWork.apply(ComponentStationKind.RESTORER, left, 0, level.getRandom());
    tray.setItem(5, left);
    var right = new ExcavationStudy(new ArtifactProfile(611, 2, ArtifactProfile.Matrix.BASALT,
        ArtifactProfile.Find.PICKAXE_RIGHT));
    for (int i = 0; i < ExcavationStudy.CELLS; i++) {
      if (!right.inclusion(i)) continue;
      while (right.depth(i) > 2 && right.work(1, 1, i)) {}
      right.work(2, 1, i);
    }
    tray.setItem(6, ArchaeologyContent.reward(right));
    player.inventoryMenu.broadcastChanges();
    position(player, .5, 1.75, -1.6, .5, 0, .5);
  }

  static void command(ServerPlayer player, String action) {
    if (at == null) return;
    switch (action) {
      case "lab_mixed" -> {
        // Deliberately bare components. These slots were consumed in the placement checks.
        var tray = player.getInventory();
        tray.setItem(1, new ItemStack(ReconstructionContent.BRIDGE.get()));
        tray.setItem(4, new ItemStack(ReconstructionContent.CONNECTOR.get()));
        player.inventoryMenu.broadcastChanges();
      }
      case "lab_left" -> position(player, .75, .7, -1.3, .75, .25, .25);
      case "lab_right" -> position(player, .65, .7, -1.3, .25, .25, .25);
      case "lab_pair" -> position(player, 1.28, 1.08, -1.05, .5, .5, .43);
      case "lab_room" -> position(player, 1.1, 1.75, -2.5, -.42, .5, .72);
      case "lab_take", "lab_take_right" -> {
        double x = action.equals("lab_take") ? .75 : .25;
        position(player, action.equals("lab_take") ? x : .65, player.getEyeHeight()-1, -1, x, .4, .25);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
      }
    }
  }

  private static void position(ServerPlayer player, double x, double y, double z,
      double tx, double ty, double tz) {
    var base = Vec3.atLowerCornerOf(at);
    RegionalVisualQa.look(player, base.add(x, y, z), base.add(tx, ty, tz));
  }

  static void observe(Minecraft mc, JsonObject state) {
    if (at == null || mc.level == null || mc.player == null) return;
    var held = mc.player.getMainHandItem();
    state.addProperty("labPart", held.isEmpty() ? "empty" : held.is(LabContent.SCOPE_ITEM.get())
        ? "scope" : held.is(ReconstructionContent.LEFT.get()) ? "left"
        : held.is(ReconstructionContent.RIGHT.get()) ? "right"
        : held.is(ReconstructionContent.BRIDGE.get()) ? "bridge"
        : held.is(ReconstructionContent.CONNECTOR.get()) ? "connector" : "other");
    if (mc.hitResult instanceof BlockHitResult hit) {
      var p = hit.getBlockPos();
      state.addProperty("labSlide", p.equals(at.below()) ? "base" : p.equals(at)
          ? hit.getLocation().x - at.getX() >= .5 ? "left" : "right" : "other");
    }
    if (mc.level.getBlockEntity(at) instanceof MicroscopeBlockEntity scope) {
      state.addProperty("labOccupied", (scope.part(0).isEmpty() ? 0 : 1) | (scope.part(1).isEmpty() ? 0 : 2));
      state.addProperty("labA", LabPart.read(scope.part(0)).current());
      state.addProperty("labB", LabPart.read(scope.part(1)).current());
    }
    if (mc.gui.screen() instanceof MicroscopeScreen screen) {
      state.addProperty("labZoom", screen.zoom());
      state.addProperty("labPanned", screen.panned());
    }
  }
}
