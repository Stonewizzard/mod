package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import java.util.BitSet;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Disposable test inventory and camera positions. OS clicks place, strike and collect every piece. */
final class FittingVisualQa {
  private static final long LEFT_SEED = 64071L, RIGHT_SEED = 82133L;
  private static volatile BlockPos core;
  private static volatile boolean fromExcavation;

  private static ItemStack leftTip() {
    var crust = SpecimenVolume.Crust.BADLANDS;
    var pose = SpecimenVolume.Pose.DIAGONAL;
    var sample = SpecimenTip.sample(LEFT_SEED, 2, crust, pose);
    var cuts = new BitSet(SpecimenVolume.CELLS);
    cuts.set(0, SpecimenVolume.CELLS);
    var result = SpecimenTip.reward(sample,
        new SpecimenVolume(cuts.toByteArray(), 4, false, crust, pose), 78);
    if (!result.is(ReconstructionContent.LEFT.get()))
      throw new IllegalStateException("Missing sealed field tip");
    return result;
  }

  private static ItemStack rightTip() {
    var profile = new ArtifactProfile(RIGHT_SEED, 2, ArtifactProfile.Matrix.SHALE,
        ArtifactProfile.Find.PICKAXE_RIGHT);
    var study = new ExcavationStudy(profile);
    for (int i = 0; i < ExcavationStudy.CELLS && !study.complete(); i++) {
      if (!study.inclusion(i)) continue;
      while (study.depth(i) > 1 && study.work(1, 1, i)) {}
      study.work(2, i);
    }
    if (!study.complete()) throw new IllegalStateException("Unfinished table study");
    return ArchaeologyContent.reward(study);
  }

  private static BlockPos stone() {
    return core.offset(-4, 1, 3);
  }

  static void command(ServerPlayer player, String action, AnvilSlot slot) {
    if (action.equals("fitting_fixture")) {
      var level = player.level();
      core = player.blockPosition().above(5);
      for (int x = -7; x <= 7; x++)
        for (int z = -7; z <= 7; z++)
          level.setBlock(core.offset(x, -1, z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
      level.setBlock(stone().below(), Blocks.STONE_BRICKS.defaultBlockState(), 3);
      level.setBlock(stone(), Blocks.STONE.defaultBlockState(), 3);
      var state = AncientAnvilContent.ANVIL.get().defaultBlockState()
          .setValue(AncientAnvilBlock.FACING, Direction.NORTH);
      level.setBlock(core, state, 3);
      AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
      ((AncientAnvilBlockEntity) level.getBlockEntity(core)).insertExperience(17, false);
      player.setGameMode(GameType.SURVIVAL);
      var inventory = player.getInventory();
      fromExcavation = slot == AnvilSlot.WEST_INNER;
      var recovered = fromExcavation ? player.getMainHandItem() : leftTip();
      if (!recovered.is(ReconstructionContent.LEFT.get()) || recovered.getCount() != 1)
        throw new IllegalStateException("No recovered tip in hand");
      inventory.clearContent();
      inventory.setItem(0, recovered);
      inventory.setItem(2, new ItemStack(Items.COPPER_INGOT, 4));
      inventory.setItem(5, new ItemStack(AncientAnvilContent.IRON_FORGE_HAMMER.get()));
      inventory.setItem(6, new ItemStack(ForgedFittings.item(0)));
      inventory.setItem(7, rightTip());
      inventory.setItem(8, new ItemStack(Items.IRON_INGOT, 4));
      // One additional untouched ingot is a visual scale reference throughout the run.
      player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_INGOT));
      player.inventoryMenu.broadcastChanges();
    }
    // Remain in Survival throughout. Flight keeps the eye above the plate for an exact vertical pick.
    // Reuse the hand-view command's slot parameter to select the stone demonstration.
    boolean mine = action.equals("fitting_hand") && slot == AnvilSlot.NORTH_OUTER;
    boolean portrait = action.equals("fitting_hand") && slot == AnvilSlot.SOUTH_OUTER;
    player.getAbilities().mayfly = true;
    player.getAbilities().flying = !mine && !portrait;
    player.onUpdateAbilities();
    player.setDeltaMovement(Vec3.ZERO);
    if (portrait) {
      // The front-facing camera has four clear blocks with the anvil behind the player.
      player.connection.teleport(core.getX()+2.8, core.getY(), core.getZ()+3.5, -30, -12);
    } else if (mine) {
      // Grounded and horizontal so holding attack never breaks the floor or a second block.
      player.connection.teleport(stone().getX() + .5, core.getY(), stone().getZ() + 3.5, 180, 0);
    } else if (action.equals("fitting_fixture") || action.equals("fitting_hand")) {
      player.connection.teleport(core.getX() + 2.8, core.getY() + 1.6, core.getZ() + 3.5, 142, 28);
    } else {
      var target = slot.world(core, Direction.NORTH);
      player.connection.teleport(target.x, core.getY() + 2.24, target.z, 180, 90);
    }
  }

  private static String kind(ItemStack stack) {
    if (stack.isEmpty()) return "empty";
    if (stack.is(Items.IRON_INGOT)) return "iron";
    if (stack.is(Items.COPPER_INGOT)) return "copper";
    if (stack.is(AncientAnvilContent.IRON_FORGE_HAMMER.get())) return "hammer";
    if (stack.is(ReconstructionContent.LEFT.get())) return "left";
    if (stack.is(ReconstructionContent.RIGHT.get())) return "right";
    if (stack.is(ReconstructionPattern.PICKAXE.output()) && PickaxeRefit.refittable(stack))
      return "pickaxe";
    for (int i = 0; i < 5; i++) if (stack.is(ForgedFittings.item(i))) return "forged" + i;
    return "other";
  }

  static void observe(Minecraft mc, JsonObject state) {
    if (core == null || mc.player == null || mc.level == null
        || !(mc.level.getBlockEntity(core) instanceof AncientAnvilBlockEntity be)) return;
    var held = mc.player.getMainHandItem();
    var inventory = mc.player.getInventory();
    state.addProperty("fitHeld", kind(held));
    state.addProperty("fitHeldCount", held.getCount());
    state.addProperty("fitStoneHit", mc.hitResult instanceof BlockHitResult target
        && target.getBlockPos().equals(stone()) && mc.level.getBlockState(stone()).is(Blocks.STONE));
    state.addProperty("fitStoneGone", mc.level.getBlockState(stone()).isAir());
    state.addProperty("fitIron", mc.player.getOffhandItem().is(Items.IRON_INGOT));
    state.addProperty("fitOffhand", kind(mc.player.getOffhandItem()));
    state.addProperty("fitTier", be.getBlockState().getValue(AncientAnvilBlock.TIER));
    state.addProperty("fitExpanded", be.getBlockState().getValue(AncientAnvilBlock.EXPANDED));
    state.addProperty("fitBank", be.storedExperience());
    state.addProperty("fitWork", be.work());
    state.addProperty("fitInputs", be.inputCount());
    state.addProperty("fitCenter", kind(be.input(AnvilSlot.CENTER)));
    state.addProperty("fitIncoming", kind(be.input(AnvilSlot.NORTH_INNER)));
    state.addProperty("fitOutput", kind(be.output()));
    if (mc.hitResult instanceof BlockHitResult hit && core.equals(AnvilWork.core(mc.level, hit.getBlockPos()))) {
      var slot = AnvilSlot.nearest(core, Direction.NORTH, hit.getLocation());
      if (slot != null) state.addProperty("fitAim", slot.id);
    }
    state.addProperty("fitLeftReturned", inventory.countItem(ForgedFittings.item(0)));
    state.addProperty("fitReturns", inventory.countItem(ForgedFittings.item(2)));
    state.addProperty("fitTools", inventory.countItem(ReconstructionPattern.PICKAXE.output()));
    int fittingCount = 0;
    for (int i = 0; i < 9; i++) {
      var stack = inventory.getItem(i);
      if (stack.isEmpty()) state.addProperty("fitEmptyKey", i + 1);
      for (int slot = 1; slot < 5; slot++)
        if (stack.is(ForgedFittings.item(slot))) {
          state.addProperty("fitPartKey" + slot, i + 1);
          fittingCount++;
        }
      if (stack.is(AncientAnvilContent.IRON_FORGE_HAMMER.get()))
        state.addProperty("fitWear", stack.getDamageValue());
      if (stack.is(ReconstructionPattern.PICKAXE.output())) state.addProperty("fitToolKey", i + 1);
      if (stack.is(ForgedFittings.item(2))) state.addProperty("fitReturnKey", i + 1);
    }
    state.addProperty("fitPartCount", fittingCount);
    if ("pickaxe".equals(kind(held))) {
      var growth = PickaxeProgression.read(held);
      state.addProperty("fitToolXP", growth.xp());
      state.addProperty("fitToolLevel", growth.level());
      state.addProperty("fitEarned", growth.xp() > 0 || growth.level() > 1);
      state.addProperty("fitToolDamage", held.getDamageValue());
      var parts = held.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
          .getCompoundOrEmpty(ArtifactQuality.ASSEMBLY).getCompoundOrEmpty("Parts");
      var ids = ReconstructionPattern.PICKAXE.parts;
      var model = held.get(DataComponents.CUSTOM_MODEL_DATA);
      if (model != null) {
        var flags = new StringBuilder();
        for (boolean forged : model.flags()) flags.append(forged ? '1' : '0');
        state.addProperty("fitFlags", flags.toString());
      }
      var original = parts.getCompoundOrEmpty(ids.get(0));
      state.addProperty("fitFieldTip", original.getLongOr("Seed", -1) == (fromExcavation ? 0x51deL : LEFT_SEED));
      state.addProperty("fitFieldStrokes", original.getIntOr("Strokes", -1));
      state.addProperty("fitFieldQuality", original.getIntOr("Score", -1));
      state.addProperty("fitTableTip", parts.getCompoundOrEmpty(ids.get(2)).getLongOr("Seed", -1) == RIGHT_SEED);
    }
  }
}
