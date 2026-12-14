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
    level.setBlock(origin, BuiltInRegistries.BLOCK.getValue(
        Identifier.parse("examplemod:melting_rune")).defaultBlockState(), 2);
  }

  static float ease(float t,float a,float b) {
    float u=Math.clamp((t-a)/(b-a),0F,1F);
    return u*u*(3-2*u);
  }

  void rotate(PoseStack p, float angle) {
    p.translate(0,69,0);
    p.rotateDegrees(number/100==1 ? Axis.XP : Axis.ZP, angle);
    p.translate(0,-69,0);
  }

  void submit(PoseStack poses, SubmitNodeCollector collector) {
    float t=phase<0?((System.nanoTime()-start)*1e-9F)%10:phase;
    int kind=number/100;
    float angle=180*ease(t,2.38F,4.14F);
    float burn=ease(t,.36F,1.42F);
    for (var layer : layers) {
      poses.pushPose();
      boolean tile=!layer.material.equals("metal");
      var texture=tile?Identifier.withDefaultNamespace("textures/block/"+layer.material+".png"):WorkshopMesh.TEXTURE;
      switch(layer.group) {
        case "glass" -> rotate(poses,angle);
        case "donor" -> poses.translate(0,-13*burn,0);
        case "crank" -> spin(poses,43,69,angle*2);
      }
      collector.submitCustomGeometry(poses,RenderTypes.entitySolid(texture),(p,v)->{
        var m=new WorkshopMesh(p,v,0xf000d0);
        m.tile=tile;
        draw(m,layer.primitives);
      });
      poses.popPose();
    }
    int color=new int[]{0xff970b,0x22c499,0x44a2ff}[kind];
    int shine=new int[]{0xffef87,0xadffdf,0xb1f3ff}[kind];
    poses.pushPose();
    rotate(poses,angle);
    collector.submitCustomGeometry(poses,RenderTypes.entitySolid(WorkshopMesh.TEXTURE),(p,v)->{
      var m=new WorkshopMesh(p,v,0xf000e0);
      float drop=ease(t,4,6.98F),release=ease(t,7.05F,8.75F);
      // A sealed neck holds the charge through the turn. Opposite bulb fills after inversion.
      for(int side:new int[]{-1,1}){
        float level=side<0?ease(t,.8F,2.1F)-drop:drop-release;
        if(level<=0)continue;
        for(int k=0;k<15;k++){
          int r=new int[]{14,16,17,17,17,17,16,15,14,13,11,9,7,5,3}[k];
          float lo=side<0?37+2*k:99-2*k;
          float threshold=side<0 && t>=3.44F ? 15*(1-level)-k:k+1-15*level;
          if(threshold>=1) continue;
          m.glow(color,-r,lo,-6,r,lo+2,7);
          if(threshold>=0)m.glow(shine,-r,lo,-6.2F,r,lo+2,6);
          if(k<8)m.glow(shine,-r+2,lo,-6.2F,-r+3,lo+2,-6);
        }
      }
      if(t>4.1F && t<6.96F) {
        float end=101-30*drop;
        m.glow(color,-1.6F,69,-2,1.6F,end,2);
        for(int k=0;k<12;k++){
          float a=(t*2+k*.083F)%1;
          float y=69+(end-69)*a;
          m.glow(shine,-1,y,-3,1,y+1,-2);
        }
      }
    });
    poses.popPose();
    collector.submitCustomGeometry(poses,RenderTypes.entitySolid(WorkshopMesh.TEXTURE),(p,v)->{
      var m=new WorkshopMesh(p,v,0xf000e0);
      float dx=kind==0?-53:-60,dz=kind==0?-30:kind==1?-16:-26;
      float tx=kind==2?57:0,tz=kind==0?-30:kind==1?-53:-26,ty=kind==1?54:24;
      for(int k=0;k<35;k++){
        float a=(t-.19F-k*.031F)/1.08F;
        if(a>=0 && a<=1) {
          float u=dx*(1-a)+k%5-2,y=25+15*a+76*a*(1-a),z=dz*(1-a);
          m.glow(k%2==0?color:shine,u-1,y,z-1,u+1,y+2,z+1);
        }
        float f=(t-7.04F-k*.041F)/.76F;
        if(f>=0 && f<=1) {
          float u=tx*f+k%3-1, y=kind==1?69-9*f:26+f*4+16*f*(1-f);
          float z=tz*f;
          if(kind==2){
            u=Math.max(0,(f-.18F)*69);
            z=-Math.min(18,f*100)-Math.max(0,(f-.8F)*40);
            y=24+Math.max(0,(f-.8F)*35);
          }
          m.glow(k%3==0?shine:color,u-1.6F,y,z-2,u+1.6F,y+2,z+2);
        }
        float b=(t-7.75F-k*.039F)/.82F;
        if(b>=0 && b<=1){
          float u=tx+(k*13%23-11)*(1-b*.4F),y=ty+7+11*b,z=tz+(k*7%11-5);
          m.glow(shine,u,y,z,u+1.2F,y+2,z+1.2F);
        }
      }
      if(kind==2 && t>7.02F && t<9F) {
        float l=49*ease(t,8.41F,9F),r=49*ease(t,7.02F,7.61F);
        m.glow(color,l,23,-21,r,25,-15);
        m.glow(shine,l,25,-20,r,26,-18);
      }
      if(t>7.8F)m.glow(shine,tx-6,ty+7,tz-3,tx+6,ty+8,tz+3);
      shown=number;
    });
  }
  static void spin(PoseStack poses,float x,float y,float degrees) {
    poses.translate(-x,y,0);
    poses.rotateDegrees(Axis.ZP,degrees);
    poses.translate(x,-y,0);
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
