package com.example.examplemod.client;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Disposable visual comparison on the QA client. A recessed rune anchors the model. */
record FoundryStudio(int number, List<Layer> layers, float phase, long start) {
  record Layer(String group, String material, List<float[]> primitives) {}
  static volatile BlockPos origin;
  static volatile FoundryStudio current;
  static volatile int shown;

  static void load(Minecraft mc, JsonObject command) {
    var layers = new ArrayList<Layer>();
    for (var entry : command.getAsJsonObject("parts").entrySet()) {
      var shapes = new ArrayList<float[]>();
      for (var row : entry.getValue().getAsJsonArray()) {
        var src = row.getAsJsonArray();
        float[] values = new float[src.size()];
        for (int i = 0; i < values.length; ++i) values[i] = src.get(i).getAsFloat();
        shapes.add(values);
      }
      var key = entry.getKey().split("/");
      layers.add(new Layer(key[0],key[1],shapes));
    }
    var study = new FoundryStudio(command.get("number").getAsInt(), layers,
        command.get("phase").getAsFloat(), System.nanoTime());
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
        var tile = a == 9 || b == 6 ? Blocks.POLISHED_DEEPSLATE :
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

  static float ease(float t,float a,float b) {
    float u=Math.clamp((t-a)/(b-a),0F,1F);
    return u*u*(3-2*u);
  }

  static void spin(PoseStack poses,float x,float y,float degrees) {
    poses.translate(-x,y,0);
    poses.rotateDegrees(Axis.ZP,degrees);
    poses.translate(x,-y,0);
  }

  void submit(PoseStack poses, SubmitNodeCollector collector) {
    float t = phase < 0 ? ((System.nanoTime()-start)*1e-9F)%11 : phase;
    float move = ease(t,3.1F,6.25F)-ease(t,9,10.95F);
    float tilt = 42*(ease(t,6.3F,7.3F)-ease(t,8.1F,8.95F));
    float speed = ease(t,2.8F,3.5F)-ease(t,5.8F,6.4F)+ease(t,8.9F,9.4F)-ease(t,10.45F,11);
    float x = -26 + 63*move;
    float y = 23 + 9*speed + 18*move;
    float fill = ease(t,.7F,2.8F)-ease(t,6.8F,8.15F);
    for (var layer : layers) {
      poses.pushPose();
      boolean tile = !layer.material.equals("metal");
      var texture = tile ? Identifier.withDefaultNamespace("textures/block/"+layer.material+".png") : WorkshopMesh.TEXTURE;
      switch (layer.group) {
        case "kiln" -> spin(poses,-53,54,t*360/11);
        case "left" -> spin(poses,-73,25,-t*1080/11);
        case "right" -> spin(poses,-33,25,-t*1080/11);
        case "trolley" -> poses.translate(-x,0,0);
        case "truck1","truck2" -> {
          poses.translate(-x,0,0);
          spin(poses,layer.group.equals("truck1")?-11:11,90,move*500);
        }
        case "hoist" -> {
          poses.translate(-x,80,0);
          poses.scale(1,(80-y)/57,1);
          poses.translate(0,-80,0);
        }
        case "bucket","charge" -> {
          poses.translate(-x,y,0);
          poses.rotateDegrees(Axis.ZP,tilt);
          if (layer.group.equals("charge")) {
            if (fill<.02F) {poses.popPose(); continue;}
            poses.translate(0,-10*(1-fill),0);
          }
        }
        case "feed" -> {
          if (t<.55F || t>2.95F) {poses.popPose(); continue;}
        }
        case "cast" -> {
          if (t<7 || t>8.33F) {poses.popPose(); continue;}
          poses.translate(-x,y,0);
          poses.rotateDegrees(Axis.ZP,tilt);
        }
      }
      collector.submitCustomGeometry(poses,RenderTypes.entitySolid(texture),(p,v)->{
        var m = new WorkshopMesh(p,v,0xf00090);
        m.tile = tile;
        draw(m,layer.primitives);
      });
      poses.popPose();
    }
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WorkshopMesh.TEXTURE), (p,v)->{
      var m=new WorkshopMesh(p,v,0xf00090);
      if(t>=0 && t<11) {
        stream(m,t,-26,40,19+11*fill,.55F,2.95F);
        if (tilt>0) {
          double a=Math.toRadians(tilt);
          float lipX=x+(float)(16*Math.cos(a)+8*Math.sin(a));
          float lipY=y+(float)(8*Math.cos(a)-16*Math.sin(a));
          stream(m,t,lipX,lipY,18,7,8.33F);
        }
        if(t>=7.08F && t<11) {
          // The mould fills under the stream. The cooling bar drops into the collection slot.
          float cast = ease(t,7.08F,8.25F), out = ease(t,9.18F,10.22F);
          float z = -21 - 24*out, base = 18 - 10*ease(t,9.87F,10.43F);
          int body = t<8.4F ? 0xff7908 : t<8.74F ? 0xbd5231 : t<9.08F ? 0x986153 : 0xa5a4a5;
          int rim = t<8.4F ? 0xffdb50 : t<8.74F ? 0xe9904a : t<9.08F ? 0xc58b6c : 0xe6dbc4;
          m.box(body,48,base,z-4,60,base+3*cast,z+4);
          m.box(rim,49,base+3*cast,z-3,59,base+4*cast,z+3);
        }
        if(t>=7.12F && t<10) {
          for(int k=0;k<14;k++){
            float age=(t-7.12F)-k*.115F;
            if(age<0 || age>1.08F) continue;
            float X=54+((k*17)%11-5)*(1+age),Y=14+age*22,Z=-21+((k*23)%13-6);
            float r=(1-age*.77F)*2;
            m.box(k%2==0?0xe3ebef:0xa7bfc3,X-r,Y,Z-r,X+r,Y+2*r,Z+r);
          }
        }
      }
      shown = number;
    });
  }

  static void stream(WorkshopMesh m,float t,float x,float top,float bottom,float a,float b) {
    if (t<a || t>b+.19F) return;
    float lo=top-(top-bottom)*ease(t,a,a+.16F),hi=top-(top-bottom)*ease(t,b,b+.19F);
    if(hi<=lo) return;
    m.glow(0xff5b10,x-3,lo,-23,x+3,hi,-19);
    m.glow(0xffac14,x-2,lo,-23.3F,x+1,hi,-20);
    m.glow(0xffdf57,x+.7F,lo,-23.5F,x+1.8F,hi,-21);
    for(int j=0;j<5;j++){
      float f=(t*2+j*.2F)%1, u=x-5+(j*7)%11;
      float h=lo+f*3;
      m.glow(0xffc62e,u,h,-24+j,u+1.5F,h+1.3F,-22+j);
    }
  }

  void draw(WorkshopMesh m,List<float[]> primitives) {
    for (var a : primitives) {
      int color = (int)a[1];
      switch ((int)a[0]) {
        case 0 -> m.box(color,a[2],a[3],a[4],a[5],a[6],a[7]);
        case 1 -> m.beam(color,a[2],a[3],a[4],a[5],a[6],a[7],a[8]);
        case 2 -> m.drum(color,a[2],a[3],a[4],a[5],a[6]);
        case 3 -> m.wheel(color,a[2],a[3],a[4],a[5],a[6]);
      }
    }
  }
}
