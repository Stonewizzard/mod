package com.example.examplemod.client;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Disposable visual comparison on the QA client. A recessed rune anchors the model. */
record FoundryStudio(int number, List<float[]> primitives) {
  static volatile BlockPos origin;
  static volatile FoundryStudio current;
  static volatile int shown;

  static void load(Minecraft mc, JsonObject command) {
    var shapes = new ArrayList<float[]>();
    for (var row : command.getAsJsonArray("parts")) {
      var src = row.getAsJsonArray();
      float[] values = new float[src.size()];
      for (int i = 0; i < values.length; ++i) values[i] = src.get(i).getAsFloat();
      shapes.add(values);
    }
    var study = new FoundryStudio(command.get("number").getAsInt(), shapes);
    var server = mc.getSingleplayerServer();
    var uuid = mc.player.getUUID();
    mc.options.fov().set(49);
    server.execute(() -> {
      var player = server.getPlayerList().getPlayer(uuid);
      if (origin == null) stage(player);
      var c = command.getAsJsonArray("camera");
      var base = Vec3.atBottomCenterOf(origin.above());
      RegionalVisualQa.look(player, base.add(c.get(0).getAsDouble(), c.get(1).getAsDouble(), c.get(2).getAsDouble()),
          base.add(c.get(3).getAsDouble(), c.get(4).getAsDouble(), c.get(5).getAsDouble()));
      current = study;
    });
  }

  private static void stage(ServerPlayer p) {
    p.setGameMode(GameType.CREATIVE);
    var level = p.level();
    origin = p.blockPosition().above(9);
    for (int x = -22; x <= 22; x++) {
      for (int z = -10; z <= 15; z++) {
        int a = Math.abs(x), b = Math.abs(z);
        var tile = a == 8 || b == 5 ? Blocks.POLISHED_DEEPSLATE :
            a > 8 || b > 5 ? Blocks.TUFF_BRICKS : Blocks.SMOOTH_STONE;
        level.setBlock(origin.offset(x, 0, z), tile.defaultBlockState(), 2);
        if (a == 15) for (int j = 1; j <= 14; j++) {
          var side = z % 6 == 0 ? Blocks.STRIPPED_DARK_OAK_LOG :
              j == 1 || j == 4 || j == 10 ? Blocks.POLISHED_DEEPSLATE :
              j < 4 ? Blocks.TUFF_BRICKS : Blocks.STONE_BRICKS;
          level.setBlock(origin.offset(x, j, z), side.defaultBlockState(), 2);
        }
      }
      for (int y = 1; y <= 13; ++y) {
        boolean pillar = Math.floorMod(x+3, 6) == 0;
        var wall = y == 1 || y == 4 || y == 11 ? Blocks.POLISHED_DEEPSLATE :
            y < 4 ? Blocks.TUFF_BRICKS : Blocks.STONE_BRICKS;
        level.setBlock(origin.offset(x, y, -10), wall.defaultBlockState(), 2);
        if (pillar || y == 10) {
          var pier = y == 3 || y == 9 ? Blocks.CHISELED_TUFF_BRICKS :
              y < 4 || y == 10 ? Blocks.DEEPSLATE_BRICKS : Blocks.STRIPPED_DARK_OAK_LOG;
          level.setBlock(origin.offset(x, y, -9), pier.defaultBlockState(), 2);
        }
        if (pillar && y == 1) {
          level.setBlock(origin.offset(x, 1, -8), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
          level.setBlock(origin.offset(x, 2, -8), Blocks.LANTERN.defaultBlockState(), 2);
        }
      }
    }
    level.setBlock(origin, BuiltInRegistries.BLOCK.getValue(
        Identifier.parse("examplemod:melting_rune")).defaultBlockState(), 2);
  }

  void draw(WorkshopMesh m) {
    for (var a : primitives) {
      int color = (int)a[1];
      switch ((int)a[0]) {
        case 0 -> m.box(color,a[2],a[3],a[4],a[5],a[6],a[7]);
        case 1 -> m.beam(color,a[2],a[3],a[4],a[5],a[6],a[7],a[8]);
        case 2 -> m.drum(color,a[2],a[3],a[4],a[5],a[6]);
        case 3 -> m.wheel(color,a[2],a[3],a[4],a[5],a[6]);
      }
    }
    shown = number;
  }
}
