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
record FoundryStudio(int number, List<Layer> layers, float phase, boolean still, long start) {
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
        command.get("phase").getAsFloat(), command.get("still").getAsBoolean(), System.nanoTime());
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
    var rng = new java.util.Random(45723);
    var floor = new net.minecraft.world.level.block.Block[] {
        Blocks.ANDESITE,Blocks.STONE,Blocks.STONE,Blocks.STONE_BRICKS,Blocks.CRACKED_STONE_BRICKS,
        Blocks.STONE,Blocks.POLISHED_ANDESITE,Blocks.STONE};
    for (int x=-17; x<=17; x++) for(int z=-13; z<=16; z++) {
      int a=Math.abs(x);
      boolean side=a>8 || z<-4;
      var tile = side && rng.nextInt(4)==0 ? Blocks.MOSS_BLOCK :
          a==8 || z==5 || z==-4 ? Blocks.POLISHED_TUFF : floor[rng.nextInt(floor.length)];
      level.setBlock(origin.offset(x,0,z),tile.defaultBlockState(),2);
      if (z<-9 || a>13 || z>14) {
        int height= z==-10 || a==14 ? 1+rng.nextInt(4):14;
        for(int y=1;y<=height;y++) {
          var wall=y==height ? Blocks.MOSS_BLOCK : rng.nextInt(6)==0 ? Blocks.COBBLESTONE :
              y%5==0 ? Blocks.POLISHED_DEEPSLATE : rng.nextInt(5)==0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.TUFF_BRICKS;
          level.setBlock(origin.offset(x,y,z),wall.defaultBlockState(),2);
        }
      }
      if (z==-8 || a==12 || z>=9 || z<=-9 || a>=13) {
        for (int y=13-rng.nextInt(2);y<=14;y++)
          level.setBlock(origin.offset(x,y,z),Blocks.DEEPSLATE.defaultBlockState(),2);
      }
      if ((z==-8 && Math.floorMod(x+3,6)==0) || (a==12 && z%6==0)) {
        for(int y=1;y<=13;y++) {
          level.setBlock(origin.offset(x,y,z),(y==2||y==8?Blocks.CHISELED_TUFF_BRICKS:Blocks.POLISHED_DEEPSLATE).defaultBlockState(),2);
          if(y<=2 || y>=9)
            for(int j:new int[]{-1,1})
              level.setBlock(origin.offset(x+j,y,z),Blocks.DEEPSLATE_BRICKS.defaultBlockState(),2);
        }
        if (z==-8) {
          level.setBlock(origin.offset(x,1,z+1),Blocks.CHISELED_TUFF.defaultBlockState(),2);
          level.setBlock(origin.offset(x,2,z+1),Blocks.LANTERN.defaultBlockState(),2);
        }
      }
      if (z==-9 && rng.nextBoolean()) {
        level.setBlock(origin.offset(x,13,z),Blocks.OAK_LOG.defaultBlockState(),2);
        int length=2+rng.nextInt(9);
        for(int j=0;j<length;j++)
          level.setBlock(origin.offset(x,12-j,z),(j==length-1?Blocks.FLOWERING_AZALEA_LEAVES:Blocks.AZALEA_LEAVES).defaultBlockState(),2);
      }
      if(side && z>=-7 && z<5 && rng.nextInt(6)==0 && level.isEmptyBlock(origin.offset(x,1,z))) {
        level.setBlock(origin.offset(x,1,z),(rng.nextBoolean()?Blocks.FERN:Blocks.MOSS_CARPET).defaultBlockState(),2);
      }
    }
    for(int x:new int[]{-7,7}) for(int z:new int[]{-4,4}) {
      level.setBlock(origin.offset(x,0,z),Blocks.OCHRE_FROGLIGHT.defaultBlockState(),2);
      level.setBlock(origin.offset(x,1,z),BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("waxed_exposed_copper_grate")).defaultBlockState(),2);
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
        case "kiln" -> spin(poses,-53,56,t*360/11);
        case "sun" -> spin(poses,-53,73,t*180/11);
        case "light" -> {
          if (t>=11) {poses.popPose(); continue;}
        }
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
        var m = new WorkshopMesh(p,v,t>11 ? 0xb00080 : 0xe000b0);
        m.tile = tile;
        draw(m,layer.primitives);
      });
      poses.popPose();
    }
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WorkshopMesh.TEXTURE), (p,v)->{
      var m=new WorkshopMesh(p,v,t>11 ? 0xb00080 : 0xe000b0);
      if(still && t<11) {
        float fillHeight=12+21*(ease(t,2,4.5F)-ease(t,6.2F,8.4F));
        m.glow(0x127b6e,-34,33,-7,-18,33+fillHeight,6);
        m.glow(0x4bdda0,-34,32+fillHeight,-7.5F,-18,34+fillHeight,6);
        m.glow(0x93f7b5,-33,34,-7.4F,-32,33+fillHeight,-7);
        float rise=39*ease(t,0,1.85F);
        if(t<2.5F) {
          float bottom=32+39*ease(t,1.9F,2.5F);
          m.glow(0x36c589,34,bottom,-3,40,32+rise,3);
        }
        if(t>=1.55F && t<4.6F) {
          float left=37-63*ease(t,1.55F,2.65F),right=37-63*ease(t,3.5F,4.6F);
          m.glow(0x56efbb,left,71,-4.5F,right,74,3);
          m.glow(0xcaff9c,left,73,-4.6F,right,74,2);
        }
        if(t>6 && t<8.75F) {
          float lo=26-13*ease(t,6,6.3F), hi=26-13*ease(t,8.45F,8.75F);
          m.glow(0x37d694,-29,lo,-3,-23,hi,2);
          m.glow(0xb6ffad,-28,lo,-3.5F,-26,hi,1);
          for(int i=0;i<9;i++) {
            float f=(t*1.5F+i*.13F)%1, u=-26+((i*13)%17-8)*f;
            float h=lo+f*9;
            m.glow(0xbaff91,u,h,-4+i%3,u+1.4F,h+1.6F,-2+i%3);
          }
        }
      } else if(!still && t>=0 && t<11) {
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
