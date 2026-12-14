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

  static void spin(PoseStack poses,float x,float y,float degrees) {
    poses.translate(-x,y,0);
    poses.rotateDegrees(Axis.ZP,degrees);
    poses.translate(x,-y,0);
  }

  void submit(PoseStack poses, SubmitNodeCollector collector) {
    float t = phase < 0 ? ((System.nanoTime()-start)*1e-9F)%(still?11:16) : phase;
    float toFace=ease(t,2.05F,3.94F), cross=ease(t,6.52F,9.45F), home=ease(t,12.12F,14.9F);
    float x = -53*toFace+90*cross-37*home;
    float y = 26 - 4*toFace+21*(ease(t,6.25F,7.66F)-ease(t,13.02F,14.74F))+4*home;
    float tilt = 44*(ease(t,9.48F,10.35F)-ease(t,11.24F,12.11F));
    float dip=10*(ease(t,11.64F,12.24F)-ease(t,13.64F,14.51F));
    for (var layer : layers) {
      poses.pushPose();
      boolean tile = !layer.material.equals("metal");
      var texture = tile ? Identifier.withDefaultNamespace("textures/block/"+layer.material+".png") : WorkshopMesh.TEXTURE;
      switch (layer.group) {
        case "winch" -> spin(poses,80,67,-x*5+dip*9);
        case "tray" -> poses.translate(0,-dip,0);
        case "left","right" -> {
          poses.translate(-x,0,0);
          spin(poses,layer.group.equals("left")?-10:10,90,x*8);
        }
        case "trolley" -> poses.translate(-x,0,0);
        case "hoist" -> {
          poses.translate(-x,78,0);
          poses.scale(1,(78-y)/55,1);
          poses.translate(0,-78,0);
        }
        case "bucket" -> {
          poses.translate(-x,y,0);
          poses.rotateDegrees(Axis.ZP,tilt);
        }
      }
      collector.submitCustomGeometry(poses,RenderTypes.entitySolid(texture),(p,v)->{
        var m = new WorkshopMesh(p,v,0xf000d0);
        m.tile = tile;
        draw(m,layer.primitives);
      });
      poses.popPose();
    }
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WorkshopMesh.TEXTURE), (p,v)->{
      var m=new WorkshopMesh(p,v,0xf000d0);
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
        shown = number;
        return;
      }
      // Iron and copper enter through the open side at the loading stop.
      float melt=ease(t,4.42F,5.85F);
      for(int i=0;i<3;i++){
        float a=(t-.22F-i*.4F)/.66F;
        if(a<=0 || melt>=1) continue;
        float u=Math.min(1,a), k=1-u;
        float mid=x+(i==0?-4:i==1?4:0), z=-21-36*k;
        float h=y+(i==2?5:1)-melt*6+52*k*u+11*k;
        int color=i==1?0xbc6134:0xaaa9a2;
        m.box(melt>.15?-0xff933b:color,mid-3,h,z-5,mid+3,h+4,z+5);
        m.box(melt>.15?-0xffd662:i==1?0xf59c69:0xeeeae2,mid-2,h+3.99F,z-4,mid+2,h+5,z+4);
      }
      // The unlit stone mouth opens onto a moving jet, with no permanent chute.
      float glow=ease(t,3.53F,4.12F)-ease(t,5.88F,6.62F);
      if(glow>.001F){
        m.glow(0xc5360a,-63,40-4*glow,-6.2F,-43,40+4*glow,-4);
        m.glow(0xff8411,-59,40-3*glow,-6.5F,-47,40+3*glow,-5);
        for(int i : new int[]{-1,1}){
          float eye=-53+i*13;
          m.glow(0xffef83,eye-6*glow,55,-7,eye+6*glow,59,-6);
        }
      }
      float fill=ease(t,4.31F,5.76F)-ease(t,10,11.36F);
      if(t>3.98F && t<6.37F){
        for(int i=0;i<19;i++){
          float f=i/18F;
          if(t<3.98F+.38F*f || t>5.98F+.38F*f) continue;
          float z=-5-16*f, h=40+6*f-(26-7*fill)*f*f;
          float w=4-f+.45F*(float)Math.sin(f*10-t*17);
          m.glow(0xff5b09,-53-w,h-1.9F,z-1,-53+w,h+2,z+1);
          m.glow(0xffa512,-55,h-.8F,z-1.25F,-51,h+2.3F,z+1);
          if((i+((int)(t*24)))%5<3)m.glow(0xffed70,-54,h+1,z-1.3F,-52,h+2.5F,z+1);
        }
      }
      if(fill>.005F){
        float top=y-4+11*fill;
        // The free surface stays level as the casting vessel tips toward its lip.
        float start=x-8+tilt*.29F, stop=x+8+tilt*.15F;
        m.glow(0xff5907,start,top-3,-29,stop,top,-13);
        m.glow(0xff9d19,start+1,top,-28,stop-.5F,top+.5F,-14);
        m.glow(0xffec5c,start+2,top+.51F,-24,start+4,top+.8F,-18);
        if(t>4.32F && t<6.74F) for(int j=0;j<12;j++){
          float a=(t*1.85F+j*.26F)%1, spark=x+((j*17)%15-7)*a,q=-21+((j*9)%13-6)*a;
          float h=top+36*a*(1-a);
          m.glow(j%2==0?0xff6613:0xffdc56,spark,h,q,spark+1.5F,h+1.5F,q+1.5F);
        }
      }
      if(tilt>0){
        double a=Math.toRadians(tilt);
        float lipX=x+(float)(16*Math.cos(a)+8*Math.sin(a));
        float lipY=y+(float)(8*Math.cos(a)-16*Math.sin(a));
        stream(m,t,lipX,lipY,25,10.14F,11.29F);
      }
      if(t>=10.25F){
        float cast=ease(t,10.25F,11.36F), base=25-dip;
        int body=t<12.04F?0xff6408:t<12.22F?0xbc4a27:0x99948c;
        int rim=t<12.04F?0xffcb36:t<12.22F?0xc67548:0xeae2cb;
        m.box(body,54-8*cast,base,-25,54+8*cast,base+3*cast,-17);
        m.box(rim,54-7*cast,base+3*cast,-24,54+7*cast,base+4*cast,-18);
      }
      if(t>11.96F && t<14.85F){
        for(int k=0;k<26;k++){
          float age=(t-11.96F)-k*.052F;
          if(age<0 || age>1.41F) continue;
          float X=54+((k*17)%15-7)*(1+age),Y=19+age*20,Z=-21+((k*23)%13-6);
          float r=(1-age*.7F)*2.6F;
          m.glow(k%2==0?0xe3ebef:0xa7bfc3,X-r,Y,Z-r,X+r,Y+2*r,Z+r);
        }
        for(int k=0;k<13;k++){
          float a=(t-11.96F)-k*.016F;
          if(a<0 || a>.74F)continue;
          float X=54+((k*7)%17-8)*(1+a),Y=18+80*a*(.74F-a),Z=-21+((k*5)%13-6)*(1+a);
          m.glow(0x66dafa,X-1,Y,Z-1,X+1,Y+2,Z+1);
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
