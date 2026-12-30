package com.example.examplemod.client;

import com.example.examplemod.*;
import com.google.gson.JsonObject;
import java.util.BitSet;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Disposable test inventory and camera positions. OS clicks place, strike and collect every piece. */
final class FittingVisualQa {
  // Select known cosmetics for this disposable visual fixture only.
  private static final long LEFT_SEED = findSeed(ArtifactProfile.Find.PICKAXE_LEFT, "examplemod:molten_fissure", 64071L);
  private static final long RIGHT_SEED = findSeed(ArtifactProfile.Find.PICKAXE_RIGHT, "examplemod:ice_shard", 82133L);

  private static long findSeed(ArtifactProfile.Find find, String id, long start) {
    if (!PickaxeFinishes.designs(find).contains(id)) id = "examplemod:bronze";
    for (long seed = start; seed < start + 100000; seed++)
      if (PickaxeFinishes.choose(find, seed).equals(id)) return seed;
    throw new IllegalStateException("Missing fixture art " + id);
  }
  private static volatile BlockPos core;
  private static volatile BlockPos galleryOrigin;
  private record Hand(List<String> art, int settled) {}
  private static volatile Hand rendered;

  static void watchHand() {
    if (rendered == null) NeoForge.EVENT_BUS.addListener(FittingVisualQa::renderHand);
    rendered = new Hand(List.of(), 0);
  }

  private static void renderHand(RenderHandEvent event) {
    if (galleryOrigin == null || event.getHand() != InteractionHand.MAIN_HAND) return;
    var art = event.getItemStack().getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY).strings();
    var previous = rendered;
    // The renderer renders the previous stack during the first half of a hotbar swap.
    boolean raised = event.getEquipProgress() < .01f && event.getSwingProgress() < .01f;
    rendered = new Hand(art, !raised ? 0 : previous.art.equals(art) ? previous.settled + 1 : 1);
  }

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

  /** A separate, labelled inspection fixture. No forced art in the Survival fitting route. */
  private static void gallery(ServerPlayer player, AnvilSlot socket, String target, boolean cave) {
    var origin = player.blockPosition().above(10);
    var world = player.level();
    for (int x = -6; x <= 6; x++) {
      for (int y = -3; y <= 5; y++) {
        world.setBlock(origin.offset(x, y, 4), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 3);
        world.setBlock(origin.offset(x, y, -4), Blocks.QUARTZ_BLOCK.defaultBlockState(), 3);
      }
    }
    for (int z = -3; z <= 3; z++)
      world.setBlock(origin.offset(0, -1, z), Blocks.STONE.defaultBlockState(), 3);
    if (cave) {
      // A closed deepslate chamber under one soul lantern. Let ordinary block light do the work.
      for (int x = -5; x <= 5; x++)
        for (int y = -1; y <= 4; y++)
          for (int z = -4; z <= 4; z++)
            if (Math.abs(x) == 5 || Math.abs(z) == 4 || y == -1 || y == 4)
              world.setBlock(origin.offset(x, y, z), Blocks.COBBLED_DEEPSLATE.defaultBlockState(), 3);
      world.setBlock(origin.offset(-2, 0, -2), Blocks.SOUL_LANTERN.defaultBlockState(), 3);
    }
    var left = leftTip();
    var right = rightTip();
    var pieces = new java.util.ArrayList<ItemStack>();
    for (var find : CreativePickaxeParts.FINDS) {
      var seed = findSeed(find, "examplemod:bronze", 87L);
      pieces.add(ArchaeologyContent.reward(new ExcavationStudy(
          new ArtifactProfile(seed, 1, ArtifactProfile.Matrix.SHALE, find))));
    }
    var inventory = player.getInventory();
    inventory.clearContent();
    inventory.setItem(0, left);
    inventory.setItem(1, right);
    inventory.setItem(2, pieces.get(0).copy());
    inventory.setItem(3, pieces.get(2).copy());
    inventory.setItem(4, ArtifactQuality.assemble(pieces));
    pieces.set(0, left);
    inventory.setItem(5, ArtifactQuality.assemble(pieces));
    pieces.set(2, right);
    inventory.setItem(6, PickaxeRefit.assemble(world.registryAccess(), pieces));
    // One candidate at a time beside the same stock and two-tip controls.
    int extra = switch (socket) {
      case WEST_INNER -> 0;
      case EAST_INNER -> 2;
      case SOUTH_OUTER -> 4;
      case SOUTH_INNER -> 3;
      default -> 1;
    };
    var find = CreativePickaxeParts.FINDS.get(extra);
    var id = target.isEmpty() ? PickaxeFinishes.designs(find).getLast() : target;
    if (!id.equals("examplemod:bronze")) {
      var seed = findSeed(find, id, 87L);
      var part = ArchaeologyContent.reward(new ExcavationStudy(
          new ArtifactProfile(seed, 1, ArtifactProfile.Matrix.SHALE, find)));
      pieces.set(extra, part);
      inventory.setItem(7, part);
      inventory.setItem(8, PickaxeRefit.assemble(world.registryAccess(), pieces));
      // A final adjacent frame applies both hardware changes to the same pair of tips.
      var bridge = ArtifactProfile.Find.PICKAXE_BRIDGE;
      var handle = ArtifactProfile.Find.TOOL_HANDLE;
      if (extra == 2 || extra == 3) {
        // Show the candidate right tip or connector on an otherwise original tool.
        var original = new java.util.ArrayList<>(pieces);
        original.set(0, inventory.getItem(2).copy());
        if (extra != 2) original.set(2, inventory.getItem(3).copy());
        inventory.setItem(2, PickaxeRefit.assemble(world.registryAccess(), original));
      }
      if ((extra >= 2 && extra <= 4) && PickaxeFinishes.designs(bridge).size() > 1) {
        var bridgeSeed = findSeed(bridge, PickaxeFinishes.designs(bridge).getLast(), 121L);
        pieces.set(1, ArchaeologyContent.reward(new ExcavationStudy(
            new ArtifactProfile(bridgeSeed, 1, ArtifactProfile.Matrix.SHALE, bridge))));
        if ((extra == 2 || extra == 3) && PickaxeFinishes.designs(handle).size() > 1) {
          inventory.setItem(3, PickaxeRefit.assemble(world.registryAccess(), pieces));
          var handleSeed = findSeed(handle, PickaxeFinishes.designs(handle).getLast(), 188L);
          pieces.set(4, ArchaeologyContent.reward(new ExcavationStudy(
              new ArtifactProfile(handleSeed, 1, ArtifactProfile.Matrix.SHALE, handle))));
        }
        inventory.setItem(5, PickaxeRefit.assemble(world.registryAccess(), pieces));
      }
    }
    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_INGOT));
    player.setGameMode(GameType.SURVIVAL);
    player.inventoryMenu.broadcastChanges();
    galleryOrigin = origin.immutable();
    player.connection.teleport(origin.getX() + .5, origin.getY(), origin.getZ() + .5, 0, 0);
  }

  static void command(ServerPlayer player, String action, AnvilSlot slot, String finish, boolean cave) {
    if (action.equals("fitting_gallery")) {
      gallery(player, slot, finish, cave);
      return;
    }
    if (action.equals("fitting_fixture")) {
      galleryOrigin = null;
      var level = player.level();
      // The previous gallery walls must clear the third-person camera path.
      core = player.blockPosition().above(9);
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
      inventory.clearContent();
      inventory.setItem(0, leftTip());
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
    if (galleryOrigin != null && mc.player != null && mc.level != null) {
      var hand = mc.player.getMainHandItem();
      var model = hand.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
      var art = new com.google.gson.JsonArray();
      for (var id : model.strings()) art.add(id);
      state.add("galleryArt", art);
      state.addProperty("galleryTick", mc.player.tickCount);
      state.addProperty("gallerySlot", mc.player.getInventory().getSelectedSlot() + 1);
      var view = rendered;
      state.addProperty("gallerySettledFrames", view != null && model.strings().equals(view.art) ? view.settled : 0);
      if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof ItemFrame frame) {
        var mounted = new com.google.gson.JsonArray();
        var display = frame.getItem().getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
        for (var id : display.strings()) mounted.add(id);
        state.add("frameArt", mounted);
      }
      state.addProperty("galleryQuartz", mc.level.getEntitiesOfClass(ItemFrame.class,
          mc.player.getBoundingBox().inflate(6), ItemFrame::isInvisible).size());
      var eyes = mc.player.blockPosition().above();
      state.addProperty("gallerySky", mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, eyes));
      state.addProperty("galleryLight", mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, eyes));
      return;
    }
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
        state.addProperty("fitLeftArt", model.getString(0));
        state.addProperty("fitRightArt", model.getString(2));
      }
      state.addProperty("fitFieldTip", parts.getCompoundOrEmpty(ids.get(0)).getLongOr("Seed", -1) == LEFT_SEED);
      state.addProperty("fitTableTip", parts.getCompoundOrEmpty(ids.get(2)).getLongOr("Seed", -1) == RIGHT_SEED);
    }
  }
}
