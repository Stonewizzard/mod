package com.example.examplemod.client;

import com.example.examplemod.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;

/** Disposable real-world fixtures; screenshots and interaction still use the native game window. */
public final class ForgeRuneVisualQa {
  public static BlockPos core;
  private static BlockPos gallery;
  public static BlockPos batchPos, patternCore;
  public static net.minecraft.world.phys.Vec3 patternStart;

  public static void command(ServerPlayer player, String action) {
    var level = player.level();
    player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
    player.getAbilities().flying = true;
    player.onUpdateAbilities();
    if (action.equals("runeglass_gallery")) {
      command(player, "rune_gallery");
      for (int x = -6; x <= 6; x++)
        for (int y = -1; y <= 6; y++)
          level.setBlock(gallery.offset(x, y, 0), Blocks.AIR.defaultBlockState(), 3);
      var base = gallery;
      level.setBlock(base.west(2), AncientAnvilContent.RUNESTONE.get().defaultBlockState(), 3);
      level.setBlock(base, ForgeRunes.BLOCKS.get(ForgeRune.STORAGE).get().defaultBlockState(), 3);
      level.setBlock(
          base.east(2), AncientAnvilContent.CANOPY_KEYSTONE.get().defaultBlockState(), 3);
      int n = 0;
      for (var block : RuneglassContent.BLOCKS.values()) {
        level.setBlock(
            base.offset(n % 9 - 4, 2 + n / 9 * 2, 0), block.get().defaultBlockState(), 3);
        n++;
      }
      player.connection.teleport(
          gallery.getX() + .5, gallery.getY() + 1.8, gallery.getZ() - 11, 0, 0);
    } else if (action.equals("runeglass_lens")) {
      player.connection.teleport(core.getX() - 4, core.getY() + 18, core.getZ() - 5, -40, 35);
    } else if (action.equals("runeglass_pulse")) {
      var be = (AncientAnvilBlockEntity) level.getBlockEntity(core);
      AnvilTierSixTests.recipe(be);
      player.setItemInHand(
          net.minecraft.world.InteractionHand.MAIN_HAND,
          new ItemStack(AncientAnvilContent.IRON_FORGE_HAMMER.get()));
      AnvilWork.strike(be, player, net.minecraft.world.InteractionHand.MAIN_HAND);
      // Hold only this QA fixture pulse for a slow software-rendered screenshot.
      be.energyUntil = level.getGameTime() + 100;
      be.sync();
      player.connection.teleport(core.getX() - 15, core.getY() + 7, core.getZ() - 16, -42, 0);
    } else if (action.equals("rune_xp_fixture")) {
      batchPos = core.north(5).below();
      level.setBlock(
          batchPos, ForgeRunes.BLOCKS.get(ForgeRune.EXTRACTION).get().defaultBlockState(), 3);
      var be = (AncientAnvilBlockEntity) level.getBlockEntity(core);
      ForgeRunes.members(be);
      be.extractExperience(Integer.MAX_VALUE, false);
      player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
      player.giveExperiencePoints(-AnvilExperience.available(player));
      player.giveExperiencePoints(200);
      player.getAbilities().mayfly = true;
      player.getAbilities().flying = true;
      player.onUpdateAbilities();
      player.connection.teleport(
          batchPos.getX() + .5, batchPos.getY() + 1.01, batchPos.getZ() + .5, 0, 80);
    } else if (action.equals("pattern_fixture") || action.equals("pattern_lava_fixture")) {
      command(player, "rune_gallery");
      patternCore = core;
      for (var side : AnvilBasins.Side.values())
        for (var at : AnvilBasins.pool(core, Direction.NORTH, side))
          level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
      for (var side : AnvilBasins.Side.values())
        for (var at : AnvilBasins.pool(core, Direction.NORTH, side))
          level.setBlock(at, Blocks.LAVA.defaultBlockState(), 2);
      AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
      var concrete =
          net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
              net.minecraft.resources.Identifier.parse("minecraft:white_concrete"));
      level.setBlock(core.below(2), concrete.defaultBlockState(), 3);
      level.setBlock(
          core.below(),
          ForgeRunes.BLOCKS.get(ForgeRune.GRAND_PATTERN).get().defaultBlockState(),
          3);
      var be = (AncientAnvilBlockEntity) level.getBlockEntity(core);
      ForgeRunes.members(be);
      be.insertExperience(1234, false);
      be.placeInput(AnvilSlot.CENTER, new ItemStack(Items.DIAMOND));
      player.getInventory().clearContent();
      GrandPatternItem.pack(
          (ForgeRuneBlockEntity) level.getBlockEntity(core.below()),
          player,
          net.minecraft.world.InteractionHand.MAIN_HAND);
      player.setShiftKeyDown(false);
      player.getAbilities().flying = true;
      player.onUpdateAbilities();
      player.containerMenu.broadcastChanges();
      if (action.equals("pattern_lava_fixture")) {
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.setHealth(20);
        player.clearFire();
        var pool = AnvilBasins.pool(core, Direction.NORTH, AnvilBasins.Side.BACK).get(1);
        patternStart =
            new net.minecraft.world.phys.Vec3(pool.getX() + .5, core.getY() + .1, pool.getZ() + .5);
      } else
        patternStart =
            new net.minecraft.world.phys.Vec3(
                core.getX() + .5, core.getY() + 1.5, core.getZ() + .5);
      double dx = core.getX() + .5 - patternStart.x, dz = core.getZ() + .5 - patternStart.z;
      double down = patternStart.y + player.getEyeHeight() - (core.getY() - 1);
      player.connection.teleport(
          patternStart.x,
          patternStart.y,
          patternStart.z,
          (float) Math.toDegrees(Math.atan2(-dx, dz)),
          (float) Math.toDegrees(Math.atan2(down, Math.sqrt(dx * dx + dz * dz))));
    } else if (action.equals("pattern_overview")) {
      player.connection.teleport(core.getX() - 9, core.getY() + 6, core.getZ() - 10, -42, 25);
    } else if (action.equals("rune_gallery")) {
      core = new BlockPos(48, player.blockPosition().getY() + 8, 16);
      for (int x = -19; x <= 19; x++)
        for (int z = -19; z <= 19; z++)
          for (int y = -5; y <= 19; y++)
            level.setBlock(
                core.offset(x, y, z), (y == -5 ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 3);
      for (int x = -7; x <= 7; x++)
        for (int z = -7; z <= 7; z++)
          level.setBlock(core.offset(x, -2, z), Blocks.STONE.defaultBlockState(), 3);
      AnvilTierSixTests.prepare(
          level, core, Direction.NORTH, AnvilTierSix.stainedGlass("light_blue"), true);
      AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
      gallery = core.east(32);
      var kinds = ForgeRune.values();
      for (int i = 0; i < kinds.length; i++) {
        int x = i % 11, z = i / 11;
        var at = gallery.offset(x - 5, z * 2, 0);
        level.setBlock(at, ForgeRunes.BLOCKS.get(kinds[i]).get().defaultBlockState(), 3);
      }
      player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
      player.getInventory().clearContent();
      player.connection.teleport(
          gallery.getX() + .5, gallery.getY() + .5, gallery.getZ() - 9, 0, 0);
    } else if (action.equals("rune_workshop")) {
      var kinds = ForgeRune.values();
      var sockets =
          ForgeRunes.sockets(core, Direction.NORTH, 6).stream()
              .filter(p -> p.getY() == core.getY() - 1)
              .toList();
      for (int i = 0; i < Math.min(kinds.length, sockets.size()); i++)
        level.setBlock(
            sockets.get(i), ForgeRunes.BLOCKS.get(kinds[i]).get().defaultBlockState(), 3);
      AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
      player.connection.teleport(core.getX() - 7, core.getY() + 5, core.getZ() - 8, -42, 28);
    } else if (action.equals("rune_batch_fixture")) {
      batchPos = core.north(5).below();
      level.setBlock(
          batchPos, ForgeRunes.BLOCKS.get(ForgeRune.BATCHING).get().defaultBlockState(), 3);
      AncientAnvilBlockEntity.refresh(level, core, level.getBlockState(core));
      ForgeRunes.members((AncientAnvilBlockEntity) level.getBlockEntity(core));
      player.getInventory().clearContent();
      player.getInventory().setItem(0, new ItemStack(AncientAnvilContent.RUNESTONE_ITEM.get(), 2));
      player.getInventory().setItem(1, new ItemStack(Items.DEEPSLATE, 4));
      player.getInventory().setItem(2, new ItemStack(Items.GOLD_INGOT));
      player.connection.teleport(
          batchPos.getX() + .5, batchPos.getY() + 1.2, batchPos.getZ() + .5, 0, 90);
      player.containerMenu.broadcastChanges();
    } else if (action.equals("rune_detail")) {
      player.connection.teleport(
          gallery.getX() + .5, gallery.getY() + .1, gallery.getZ() - 5, 0, 0);
    } else if (action.equals("rune_overview")) {
      player.connection.teleport(core.getX() - 22, core.getY() + 12, core.getZ() - 24, -42, 15);
    }
    if (player.getAbilities().instabuild) {
      player.getAbilities().flying = true;
      player.onUpdateAbilities();
    }
  }
}
