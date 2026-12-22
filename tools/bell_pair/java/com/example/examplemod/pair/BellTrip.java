package com.example.examplemod.pair;

import com.example.examplemod.StrengthViseTests;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The optional late viewer travels only between the busy refusal and the pickup race. */
final class BellTrip {
  static final int STAGE = Integer.getInteger("pair.stage", 0);
  static final boolean RECORD = Boolean.getBoolean("pair.record");
  static final int MISSED = Integer.getInteger("pair.late", 0);
  static final boolean LATE = MISSED > 0;
  static final boolean APPROACH = LATE && Boolean.getBoolean("pair.approach");
  static final boolean SHORT = LATE && Boolean.getBoolean("pair.short");
  static final int NEXT = 61 + 17 * MISSED, RETURN_AT = NEXT - 17;
  static final String A = "BellA", B = "BellB";
  static final BlockPos BED = new BlockPos(10, 100, 10);
  static final AABB AREA = new AABB(BED).inflate(10);

  static Path flag(String suffix) {
    return Path.of(System.getProperty("pair.ready") + suffix);
  }

  static Vec3 stand(String name) {
    return Vec3.atBottomCenterOf(BED).add(name.equals(A) ? new Vec3(2,0,4.3125) : new Vec3(-.375,0,3.2));
  }

  // Five chunks at view 3 or four at view 2 are the first untracked centers.
  // Add two blocks in the short trial to stay outside the 64-block renderer radius.
  static Vec3 away() {
    // Stay in the same chunk, above both the Bell renderer and its broadcast range.
    if (APPROACH) return stand(B).add(0, 80, 0);
    return stand(B).add(SHORT ? 66 : 80, 0, 0);
  }

  static Vec3 aim(String step) {
    var center = Vec3.atBottomCenterOf(BED);
    return switch (step) {
      case "LOAD", "BUSY", "RACE", "DONE" -> center.add(0,6/16.,15/16.);
      case "PREVIEW", "REFUSE", "CONFIRM" -> center.add(45/16.,37/16.,.5);
      default -> center.add(6/16.,34/16.,3/16.);
    };
  }

  static String marker() {
    return System.getProperty("pair.token");
  }

  static ItemStack tip() {
    var tool = StrengthViseTests.target();
    tool.set(DataComponents.CUSTOM_NAME, Component.literal("Hearthwood"));
    var data = tool.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    data.putString("examplemod:bell_pair", marker());
    tool.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    return tool;
  }
}
