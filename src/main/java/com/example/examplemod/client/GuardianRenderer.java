package com.example.examplemod.client;

import com.example.examplemod.GuardianFoundryModel;
import com.example.examplemod.WorkshopProcess;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;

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
    float left=ease(t,2.86F,3.94F), cross=ease(t,6.52F,9.45F), home=ease(t,12.12F,13.7F);
    float x = -42*left+72*cross-30*home;
    // Lift clear before moving sideways. The last part of the return lowers the cup into its socket.
    float y = 7 + 10*ease(t,2.05F,2.86F) + 18*ease(t,6.25F,7.66F) - 28*ease(t,13.7F,15);
    float tilt = 44*(ease(t,9.48F,10.35F)-ease(t,11.24F,12.11F));
    float dip=8*(ease(t,11.64F,12.24F)-ease(t,13.64F,14.51F));
    for (var layer : GuardianFoundryModel.layers(design)) {
      if (layer.part() == GuardianFoundryModel.Part.WATER && !cold
          || layer.part() == GuardianFoundryModel.Part.LAVA && !hot) continue;
      poses.pushPose();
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
      WorkshopLayers.submitLayer(poses, collector, light, layer.texture(), m -> layer.draw().accept(m));
      poses.popPose();
    }
    if (finished) {
      WorkshopRenderer.display(poses, collector, target, light, 43, 25, 12);
    } else {
      float mass = 1 - ease(t,4.42F,5.76F);
      WorkshopRenderer.display(poses, collector, target, light, x-4, y+6, 8*mass);
      WorkshopRenderer.display(poses, collector, donor, light, x+4, y+6, 8*mass);
    }
    var m = new WorkshopLayers(design, 0);
    {

      for (int j=0; j<3; j++) {
        if (j<heat) m.glow(0xff9c30,-68+3*j,10,-7,-66+3*j,11,-6);
        if (j<chill) m.glow(0x56dffc,60+3*j,32,-13,62+3*j,33,-12);
      }
      float glow=ease(t,3.53F,4.12F)-ease(t,5.88F,6.62F);
      if(glow>.001F){
        m.glow(0xc5360a,-50,32-3*glow,12,-34,32+3*glow,13);
        m.glow(0xff8411,-47,32-2*glow,11,-37,32+2*glow,12);
      }
      float fill=ease(t,4.31F,5.76F)-ease(t,10,11.36F);
      m.material("lava_flow");
      if(t>3.98F && t<6.37F){
        for(int i=0;i<11;i++){
          float f=i/10F;
          if(t<3.98F+.38F*f || t>5.98F+.38F*f) continue;
          float z=10-i, h=32+5*f-(21-6*fill)*f*f;
          m.glow(0xffffff,-45,h-2,z,-39,h+2,z+1);
          m.glow(0xffa512,-44,h+2,z,-40,h+2.5F,z+1);
          if((i+((int)(t*24)))%5<3)m.glow(0xffed70,-43,h+2.5F,z,-41,h+3,z+1);
        }
      }
      if(fill>.005F){
        float top=y-3+8*fill;
        if(tilt==0){
          m.glow(0xffffff,x-7,top-2,-4,x+7,top,4);
          m.glow(0xffb64d,x-6,top,-3,x+6,top+.5F,3);
        } else {
          pour(poses,collector,light,x,y,tilt,t);
        }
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
      m.material("metal");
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

    }
    m.submit(poses, collector, light);
  }

  // Fill thin columns in the local space of the tipping vessel. Their tops
  // follow a horizontal plane until the surface reaches the lower lip.
  private static void pour(PoseStack poses, SubmitNodeCollector collector, int light,
      float x, float y, float tilt, float t) {
    var metal = new WorkshopLayers(0, 0);
    double a = Math.toRadians(tilt);
    float slope = (float)Math.tan(a);
    float level = Math.min(5 / (float)Math.cos(a), 6 - 8 * slope);
    float empty = ease(t,10.33F,11.36F);
    for (int i = -8; i < 8; i++) {
      float top = Math.min(6, level + (i + .5F) * slope);
      top -= (top + 4) * empty;
      if (top <= -4) continue;
      metal.material("lava_still");
      metal.glow(0xffffff, i,-4,-4, i+1,top,4);
    }
    // A thin film runs along the spout into the falling stream.
    float film = ease(t,9.69F,10.14F) - ease(t,11.05F,11.29F);
    if (film > 0) {
      metal.material("lava_flow");
      metal.glow(0xffffff,7,6,-2,7+7*ease(t,9.69F,10.14F),6+film,2);
    }
    poses.pushPose();
    poses.translate(-x,y,0);
    poses.rotateDegrees(Axis.ZP,tilt);
    metal.submit(poses,collector,light);
    poses.popPose();
  }

  private static void stream(WorkshopLayers m,float t,float x,float top,float bottom,float a,float b) {
    if (t<a || t>b+.19F) return;
    float lo=top-(top-bottom)*ease(t,a,a+.16F),hi=top-(top-bottom)*ease(t,b,b+.19F);
    if(hi<=lo) return;
    m.glow(0xffffff,x-3,lo,-2,x+3,hi,2);
    for(int j=0;j<5;j++){
      float f=(t*2+j*.2F)%1, u=x-5+(j*7)%11;
      float h=lo+f*3;
      m.glow(0xffc62e,u,h,-3+j,u+1.5F,h+1.3F,-1+j);
    }
  }

}
