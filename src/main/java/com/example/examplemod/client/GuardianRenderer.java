package com.example.examplemod.client;

import com.example.examplemod.GuardianFoundryModel;
import com.example.examplemod.WorkshopProcess;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** The hot stroke ends above the mould. Waiting on either valve holds the actual pose.
 * All motion follows the synchronized batch, including on reconnect or repair. */
final class GuardianRenderer {
  private GuardianRenderer() {}

  static float ease(float t,float a,float b) {
    float u=Math.clamp((t-a)/(b-a),0F,1F);
    return u*u*(3-2*u);
  }

  static void spin(PoseStack poses,float x,float y,float degrees) {
    poses.translate(-x,y,0);
    poses.rotateDegrees(Axis.ZP,degrees);
    poses.translate(x,-y,0);
  }

  static void submit(PoseStack poses, SubmitNodeCollector collector, int phase, float progress,
      int light, boolean hot, boolean cold, ItemStackRenderState target, ItemStackRenderState donor,
      boolean finished, int heat, int chill, int design) {
    float scale = GuardianFoundryModel.SCALE;
    poses.scale(scale,scale,scale);
    float t = switch (phase) {
      case WorkshopProcess.MELT -> 2.05F + 7.40F * progress;
      case WorkshopProcess.QUENCH -> 9.45F + 5.55F * progress;
      default -> 0;
    };
    float left=ease(t,2.05F,3.94F), cross=ease(t,6.52F,9.45F), home=ease(t,12.12F,14.9F);
    float x = -42*left+72*cross-30*home;
    float y = 23 - 6*left+18*(ease(t,6.25F,7.66F)-ease(t,13.02F,14.74F))+6*home;
    float tilt = 44*(ease(t,9.48F,10.35F)-ease(t,11.24F,12.11F));
    float dip=8*(ease(t,11.64F,12.24F)-ease(t,13.64F,14.51F));
    for (var layer : GuardianFoundryModel.layers(design)) {
      if (layer.part() == GuardianFoundryModel.Part.WATER && !cold
          || layer.part() == GuardianFoundryModel.Part.LAVA && !hot) continue;
      poses.pushPose();
      boolean tile = !layer.texture().equals("metal");
      var texture = tile ? Identifier.withDefaultNamespace("textures/block/"+layer.texture()+".png") : WorkshopMesh.TEXTURE;
      switch (layer.part()) {
        case WINCH -> spin(poses,64,52,-x*5+dip*9);
        case TRAY -> poses.translate(0,-dip,0);
        case TROLLEY -> poses.translate(-x,0,0);
        case HOIST -> {
          poses.translate(-x,y,0);
          poses.scale(1,(61-y)/38,1);
        }
        case BUCKET -> {
          poses.translate(-x,y,0);
          poses.rotateDegrees(Axis.ZP,tilt);
        }
      }
      collector.submitCustomGeometry(poses,RenderTypes.entitySolid(texture),(p,v)->{
        var m = new WorkshopMesh(p,v,light);
        m.tile = tile;
        layer.draw().accept(m);
      });
      poses.popPose();
    }
    if (finished) {
      WorkshopRenderer.display(poses, collector, target, light, 43, 25, 12);
    } else {
      float mass = 1 - ease(t,4.42F,5.76F);
      WorkshopRenderer.display(poses, collector, target, light, x-4, y+6, 8*mass);
      WorkshopRenderer.display(poses, collector, donor, light, x+4, y+6, 8*mass);
    }
    collector.submitCustomGeometry(poses, RenderTypes.entitySolid(WorkshopMesh.TEXTURE), (p,v)->{
      var m=new WorkshopMesh(p,v,light);

      for (int j=0; j<3; j++) {
        if (j<heat) m.glow(0xff9c30,-68+3*j,10,-7,-66+3*j,11,-6);
        if (j<chill) m.glow(0x56dffc,60+3*j,32,-13,62+3*j,33,-12);
      }
      float glow=ease(t,3.53F,4.12F)-ease(t,5.88F,6.62F);
      if(glow>.001F){
        m.glow(0xc5360a,-50,32-3*glow,10,-34,32+3*glow,11);
        m.glow(0xff8411,-47,32-2*glow,9,-37,32+2*glow,10);
      }
      float fill=ease(t,4.31F,5.76F)-ease(t,10,11.36F);
      if(t>3.98F && t<6.37F){
        for(int i=0;i<11;i++){
          float f=i/10F;
          if(t<3.98F+.38F*f || t>5.98F+.38F*f) continue;
          float z=10-i, h=32+5*f-(21-6*fill)*f*f;
          m.glow(0xff5b09,-45,h-2,z,-39,h+2,z+1);
          m.glow(0xffa512,-44,h+2,z,-40,h+2.5F,z+1);
          if((i+((int)(t*24)))%5<3)m.glow(0xffed70,-43,h+2.5F,z,-41,h+3,z+1);
        }
      }
      if(fill>.005F){
        float top=y-3+8*fill;
        float start=x-7+tilt*.22F, stop=x+7+tilt*.15F;
        m.glow(0xff5907,start,top-2,-4,stop,top,4);
        m.glow(0xff9d19,start+1,top,-3,stop-.5F,top+.5F,3);
        m.glow(0xffec5c,start+2,top+.5F,-2,start+4,top+1,2);
        if(t>4.32F && t<6.74F) for(int j=0;j<12;j++){
          float a=(t*1.85F+j*.26F)%1, spark=x+((j*17)%15-7)*a,q=((j*9)%13-6)*a;
          float h=top+30*a*(1-a);
          m.glow(j%2==0?0xff6613:0xffdc56,spark,h,q,spark+1,h+1,q+1);
        }
      }
      if(tilt>0){
        double a=Math.toRadians(tilt);
        float lipX=x+(float)(14*Math.cos(a)+6*Math.sin(a));
        float lipY=y+(float)(6*Math.cos(a)-14*Math.sin(a));
        stream(m,t,lipX,lipY,20,10.14F,11.29F);
      }
      if(t>=10.25F){
        float cast=ease(t,10.25F,11.36F), base=20-dip;
        int body=t<12.04F?0xff6408:t<12.22F?0xbc4a27:0x99948c;
        int rim=t<12.04F?0xffcb36:t<12.22F?0xc67548:0xeae2cb;
        m.box(body,43-7*cast,base,-3,43+7*cast,base+2*cast,3);
        m.box(rim,43-6*cast,base+2*cast,-2,43+6*cast,base+3*cast,2);
      }
      if(t>11.96F && t<14.85F){
        for(int k=0;k<26;k++){
          float age=(t-11.96F)-k*.052F;
          if(age<0 || age>1.41F) continue;
          float X=43+((k*17)%15-7)*(1+age),Y=15+age*20,Z=((k*23)%13-6);
          float r=(1-age*.7F)*2.6F;
          m.glow(k%2==0?0xe3ebef:0xa7bfc3,X-r,Y,Z-r,X+r,Y+2*r,Z+r);
        }
        for(int k=0;k<13;k++){
          float a=(t-11.96F)-k*.016F;
          if(a<0 || a>.74F)continue;
          float X=43+((k*7)%17-8)*(1+a),Y=15+80*a*(.74F-a),Z=((k*5)%13-6)*(1+a);
          m.glow(0x66dafa,X-1,Y,Z-1,X+1,Y+2,Z+1);
        }
      }

    });
  }

  private static void stream(WorkshopMesh m,float t,float x,float top,float bottom,float a,float b) {
    if (t<a || t>b+.19F) return;
    float lo=top-(top-bottom)*ease(t,a,a+.16F),hi=top-(top-bottom)*ease(t,b,b+.19F);
    if(hi<=lo) return;
    m.glow(0xff5b10,x-3,lo,-2,x+3,hi,2);
    m.glow(0xffac14,x-2,lo,-2.3F,x+1,hi,1);
    m.glow(0xffdf57,x+.7F,lo,-2.5F,x+1.8F,hi,0);
    for(int j=0;j<5;j++){
      float f=(t*2+j*.2F)%1, u=x-5+(j*7)%11;
      float h=lo+f*3;
      m.glow(0xffc62e,u,h,-3+j,u+1.5F,h+1.3F,-1+j);
    }
  }

}
