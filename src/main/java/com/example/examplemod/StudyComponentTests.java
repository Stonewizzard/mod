package com.example.examplemod;

import static net.minecraft.core.component.DataComponents.CUSTOM_DATA;
import static net.minecraft.core.component.DataComponents.CUSTOM_NAME;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The vanilla block component map must not become a second, stale excavation. */
final class StudyComponentTests {
  private static final String KEY = SpecimenBlockEntity.KEY;

  static void single(GameTestHelper h, BlockPos origin, ServerPlayer p) {
    var level = h.getLevel();
    p.snapTo(origin.getX() + .5, origin.getY(), origin.getZ() - 1.5);
    var below = level.getBlockState(origin.below());
    level.setBlockAndUpdate(origin.below(), Blocks.STONE.defaultBlockState());
    for (boolean legacy : new boolean[] {true, false}) {
      var stack = legacy ? RegionalStudies.layered(43, LayeredGeode.REEF.recipe)
          : RegionalStudies.reef(1);
      var name = Component.literal("East trench");
      stack.set(CUSTOM_NAME, name);
      var note = new CompoundTag();
      note.putInt("Lot", 17);
      CustomData.update(CUSTOM_DATA, stack, data -> data.put("othermod:catalog", note));
      for (int i = 0; i < 2; i++) {
        p.setItemInHand(MAIN_HAND, stack.copy());
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(origin), Direction.UP, origin.below(), false);
        p.gameMode.useItemOn(p, level, p.getMainHandItem(), MAIN_HAND, hit);
        var be = SpecimenBlock.study(level, origin);
        check(h, be != null && p.getMainHandItem().isEmpty() && (be.volume().physical == null) == legacy,
            "Place a fresh or repacked single study without changing its format");
        var packed = be.packed();
        var copy = reload(h, be, be.saveWithFullMetadata(level.registryAccess()));
        check(h, ItemStack.matches(copy.packed(), packed) && (i == 0 || ItemStack.matches(stack, packed))
            && note.equals(packed.get(CUSTOM_DATA).copyTag().getCompoundOrEmpty("othermod:catalog"))
            && note.equals(copy.collectComponents().get(CUSTOM_DATA).copyTag().getCompoundOrEmpty("othermod:catalog"))
            && name.equals(copy.collectComponents().get(CUSTOM_NAME)),
            "A separate name and foreign custom field survive placement and reload");
        if (legacy)
          check(h, ItemStack.matches(stack, packed)
              && stack.get(CUSTOM_DATA).equals(copy.components().get(CUSTOM_DATA)),
              "An existing single-find save keeps its own block data and seal");
        else {
          live(h, be);
          live(h, copy);
          stack = cloneWithData(h, copy);
        }
        level.removeBlock(origin, false);
      }
    }
    level.setBlockAndUpdate(origin.below(), below);
  }

  /** Follow ServerGamePacketListenerImpl.addBlockDataToItem after getCloneItemStack. */
  private static ItemStack cloneWithData(GameTestHelper h, SpecimenBlockEntity be) {
    var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, h.getLevel().registryAccess());
    be.saveCustomOnly(out);
    be.removeComponentsFromTag(out);
    check(h, !out.buildResult().contains("Specimen"), "Do not nest another Specimen inside the clone");
    var copy = new ItemStack(ExampleMod.SPECIMEN_ITEM.get());
    BlockItem.setBlockEntityData(copy, be.getType(), out);
    copy.applyComponents(be.collectComponents());
    return copy;
  }

  static void live(GameTestHelper h, SpecimenBlockEntity be) {
    var saved = be.saveWithFullMetadata(h.getLevel().registryAccess());
    check(h, !be.components().getOrDefault(CUSTOM_DATA, CustomData.EMPTY).contains(KEY)
        && !saved.getCompoundOrEmpty("components").getCompoundOrEmpty("minecraft:custom_data").contains(KEY),
        "Only the packed Specimen may save a cut mask");
    var expected = be.packed();
    var picked = cloneWithData(h, be);
    check(h, expected.get(CUSTOM_DATA).equals(picked.get(CUSTOM_DATA))
        && SpecimenBlockEntity.read(picked).physical != null,
        "An explicit component copy must carry the live cuts, seals and claims");
  }

  static void afterClaim(GameTestHelper h, SpecimenBlockEntity be, ItemStack before, int paid) {
    live(h, be);
    var access = h.getLevel().registryAccess();
    var saved = be.saveWithFullMetadata(access);
    // Recreate an older block save that also kept the pre-claim placement components.
    var components = saved.getCompoundOrEmpty("components");
    components.put("minecraft:custom_data", before.get(CUSTOM_DATA).copyTag());
    saved.put("components", components);
    var copy = reload(h, be, saved);
    live(h, copy);
    var stack = cloneWithData(h, copy);
    var study = SpecimenBlockEntity.read(stack);
    check(h, stack.get(CUSTOM_DATA).equals(be.packed().get(CUSTOM_DATA))
        && study.claimed(paid) && !study.claimed(1 - paid)
        && study.physical.reward(paid, stack).isEmpty(),
        "The old pre-claim snapshot cannot restore a paid site or change its neighbor");
  }

  private static SpecimenBlockEntity reload(GameTestHelper h, SpecimenBlockEntity be, CompoundTag data) {
    var level = h.getLevel();
    var copy = (SpecimenBlockEntity) BlockEntity.loadStatic(be.getBlockPos(), be.getBlockState(),
        data, level.registryAccess());
    check(h, copy != null, "The saved owner must load");
    copy.setLevel(level);
    copy.onLoad();
    return copy;
  }

  private static void check(GameTestHelper h, boolean ok, String message) {
    if (!ok) throw h.assertionException(message);
  }

  private StudyComponentTests() {}
}
