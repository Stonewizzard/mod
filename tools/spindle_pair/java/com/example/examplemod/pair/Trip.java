package com.example.examplemod.pair;

import com.example.examplemod.ExampleMod;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared coordinates and expected stacks. Only the first boot puts a drill into the game. */
final class Trip {
  static final int STAGE = Integer.getInteger("pair.stage", 0);
  static final int RELEASES = Integer.getInteger("pair.releases", 1);
  static final boolean VETO = STAGE == 3 && Boolean.getBoolean("pair.veto");
  static final boolean REPEAT = RELEASES > 1;
  static final boolean OBSERVE_LOAD = REPEAT && Boolean.getBoolean("pair.observeLoad");
  static final int EMPTY_SLOT = REPEAT ? 8 : 2;
  static int round = 1;
  static final String A = "SpindleA", B = "SpindleB";
  static final BlockPos TREE = new BlockPos(4, 100, 3), BANK = TREE.south(10), BED = TREE.east(7);
  static final BlockPos LAMP = TREE.offset(1,2,1), BUTTON = BED.offset(2,1,0);
  static final AABB AREA = new AABB(TREE).inflate(16);

  static Path flag(String suffix) {
    if (OBSERVE_LOAD && (suffix.startsWith(".EQUIP.") || suffix.startsWith(".LOAD."))) suffix += "." + round;
    if (REPEAT && (suffix.startsWith(".SEALED.") || suffix.startsWith(".PICKED.") || suffix.startsWith(".winner.")))
      suffix += "." + round;
    return Path.of(System.getProperty("pair.ready") + suffix);
  }

  static Vec3 stand(String step, String name) {
    if (OBSERVE_LOAD && (step.equals("EQUIP") || step.equals("LOAD"))) {
      var center = Vec3.atBottomCenterOf(BED);
      return name.equals(A) ? center.add(0,0,2.7) : center.add(3,0,4);
    }
    var side = name.equals(A) ? -.48 : .48;
    return switch (step) {
      case "LINK" -> Vec3.atBottomCenterOf(BANK).add(side,0,-3.4);
      case "LOOSE" -> Vec3.atBottomCenterOf(TREE).add(1 + side,0,4.35);
      case "MEND" -> Vec3.atBottomCenterOf(BED).add(2 + side,0,2.7);
      default -> Vec3.atBottomCenterOf(BED).add(side,0,2.7);
    };
  }

  static Vec3 aim(String step) {
    return switch (step) {
      case "LINK" -> Vec3.atCenterOf(BANK);
      case "EQUIP", "LOAD" -> Vec3.atBottomCenterOf(BED).add(0,15/16.,0);
      case "LOOSE" -> Vec3.atBottomCenterOf(LAMP).add(0,.0625,0);
      case "MEND" -> Vec3.atCenterOf(BUTTON).add(0,0,.5);
      default -> Vec3.atBottomCenterOf(BED).add(0,1.17,0);
    };
  }

  static String marker(int index) {
    return System.getProperty("pair.token") + (REPEAT ? "-" + index : "");
  }

  static ItemStack drill(int wear) {
    return drill(wear, round);
  }

  static ItemStack drill(int wear, int index) {
    var tool = new ItemStack(ExampleMod.ARCHAEOLOGY_DRILL.get());
    tool.setDamageValue(wear);
    tool.set(DataComponents.CUSTOM_NAME, Component.literal("Riverbed"));
    var data = new CompoundTag();
    data.putString("examplemod:spindle_pair", marker(index));
    tool.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    return tool;
  }
}
