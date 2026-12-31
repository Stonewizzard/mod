package com.example.examplemod.client;

import com.example.examplemod.GuardianFoundryModel;
import com.example.examplemod.WorkshopProcess;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;

/** The hot stroke ends above the mould. Waiting on either valve holds the actual pose.
 * Detached metal and spray can finish their flight independently of the held mechanism. */
final class GuardianRenderer {
  private GuardianRenderer() {}

  static float ease(float t,float a,float b) {
    return GuardianFoundryModel.ease(t, a, b);
  }

  static void spin(PoseStack poses,float x,float y,float degrees) {
    poses.translate(-x,y,0);
    poses.rotateDegrees(Axis.ZP,degrees);
    poses.translate(x,-y,0);
  }

  // A closed valve holds the assembly, but metal and spray already in flight
  // can finish their paths. Flight uses client ticks. The tray uses recipe ticks.
  private static final float MELT_STEP = 7.40F / 100, QUENCH_STEP = 5.55F / 80;
  // The tray crosses the waterline halfway through the .60 dip. Droplets
  // emerge .02 later, even if the chain closes on that first wet tick.
  private static final float WATERLINE = 11.94F, SPRAY = 11.96F;
  private record Valve(boolean closed, float age, float previous, ValveClock.Pause pauses) {
    // Sample the supply when this part of the arc left the mouth. A quick
    // reopen can leave the end of the old stream ahead of the new one.
    float mouth(float t, float distance) {
      float flight = .38F * distance / MELT_STEP;
      if (flight <= age) return closed ? -1 : t;
      if (flight <= age + previous) return closed ? t + age * MELT_STEP : -1;
      return closed ? -1 : t + previous * MELT_STEP;
    }

    // Steam forms in separate puffs. The entire splash comes from one impact.
    float spray(float t, float delay, boolean splash) {
      float elapsed = t - SPRAY - delay;
      if (!splash && elapsed < 0) return -1;
      for (var pause = pauses; pause != null; pause = pause.earlier()) {
        float time = 15 - pause.remaining() * QUENCH_STEP;
        if (splash ? time < WATERLINE : time - SPRAY < delay) break;
        elapsed += pause.duration() * QUENCH_STEP;
      }
      return closed ? elapsed + age * QUENCH_STEP : elapsed;
    }

    // Fresh sparks wait for the stream to reach the vessel.
    float particle(float elapsed, float step, float flight) {
      if (elapsed < 0) return -1;
      if (!closed && elapsed >= age * step) return elapsed + previous * step;
      float supplied = (closed ? previous : age) - flight;
      if (elapsed > supplied * step) return -1;
      return closed ? elapsed + age * step : elapsed;
    }
  }

  static void submit(PoseStack poses, SubmitNodeCollector collector, int phase, float progress,
      int light, int lavaBuckets, boolean cold, ItemStackRenderState target, ItemStackRenderState donor,
      ItemStackRenderState third, ItemStackRenderState castItem, boolean finished, int design, float valveAge, float previousAge, ValveClock.Pause pauses) {
    var valve = new Valve(false, valveAge, previousAge, pauses);
    float scale = GuardianFoundryModel.SCALE;
    poses.scale(scale,scale,scale);
    var pose = GuardianFoundryModel.pose(phase, progress);
    float t = pose.time(), x = pose.x(), y = pose.y(), tilt = pose.tilt(), dip = pose.dip();
    for (var layer : GuardianFoundryModel.layers(design)) {
      if (layer.part() == GuardianFoundryModel.Part.WATER && !cold) continue;
      poses.pushPose();
      switch (layer.part()) {
        case TRAY -> poses.translate(0,-dip,0);
        case TROLLEY -> poses.translate(-x,0,0);
        case HOIST -> poses.translate(-x,y,0);
        case BUCKET -> {
          poses.translate(-x,y,0);
          poses.rotateDegrees(Axis.ZP,tilt);
        }
      }
      WorkshopLayers.submitLayer(poses, collector, light, layer.texture(), m -> layer.draw().accept(m));
      poses.popPose();
    }
    WorkshopRenderer.display(poses, collector, castItem, light, 43, 21.01F-dip, 0, 0, 16,
        net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
    if (finished) {
      WorkshopRenderer.display(poses, collector, target, light, 43, 27, 12);
    } else {
      float mass = 1 - ease(t,4.42F,5.76F);
      WorkshopRenderer.display(poses, collector, target, light, x-4, y+6, 8*mass);
      WorkshopRenderer.display(poses, collector, donor, light, x+4, y+6, 8*mass);
      WorkshopRenderer.display(poses, collector, third, light, x, y+9, 7*mass);
    }
    var m = new WorkshopLayers(design, 0);
    // The grille protects a recessed tank. Only the liquid surface moves.
    if (lavaBuckets > 0) {
      float surface = 8 + 12F * lavaBuckets / WorkshopProcess.LAVA_CAPACITY;
      m.material("lava_still");
      m.glow(0xffffff, -55,8,10.5F, -29,surface,10.95F);
      m.material("metal");
      m.glow(0xffcf54, -55,surface-.25F,10.4F, -29,surface,10.5F);
    }
    {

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
          float time = valve.mouth(t, f);
          if(time<3.98F+.38F*f || time>5.98F+.38F*f) continue;
          float z=10-i, h=32+5*f-(21-6*fill)*f*f;
          m.glow(0xffffff,-45,h-2,z,-39,h+2,z+1);
          m.glow(0xffa512,-44,h+2,z,-40,h+2.5F,z+1);
          if((i+((int)(time*24)))%5<3)m.glow(0xffed70,-43,h+2.5F,z,-41,h+3,z+1);
        }
      }
      if(fill>.005F){
        float top=y-3+8*fill;
        if(tilt==0){
          m.glow(0xffffff,x-7,top-2,-4,x+7,top,4);
          m.glow(0xffb64d,x-6,top,-3,x+6,top+.5F,3);
        } else {
          pour(poses,collector,light,x,y,tilt,t,valve);
        }
        if(t>4.32F && t<6.74F) for(int j=0;j<12;j++){
          float a = valve.particle((t*1.85F+j*.26F)%1, MELT_STEP*1.85F, .38F/MELT_STEP);
          if (a < 0 || a >= 1) continue;
          float spark=x+((j*17)%15-7)*a,q=((j*9)%13-6)*a;
          float h=top+30*a*(1-a);
          m.glow(j%2==0?0xff6613:0xffdc56,spark,h,q,spark+1,h+1,q+1);
        }
      }
      if(tilt>0){
        double a=Math.toRadians(tilt);
        float lipX=x+(float)(14*Math.cos(a)+6*Math.sin(a));
        float lipY=y+(float)(6*Math.cos(a)-14*Math.sin(a));
        stream(m,t,lipX,lipY,20,10.14F,11.29F,valve);
      }
      m.material("metal");
      if(t>=10.25F){
        float cast=ease(t,10.25F,11.36F), base=20-dip;
        int body=t<12.04F?0xff6408:t<12.22F?0xbc4a27:0x99948c;
        int rim=t<12.04F?0xffcb36:t<12.22F?0xc67548:0xeae2cb;
        m.box(body,43-7*cast,base,-3,43+7*cast,base+2*cast,3);
        m.box(rim,43-6*cast,base+2*cast,-2,43+6*cast,base+3*cast,2);
      }
      if (t > SPRAY && t < 14.85F) {
        for(int k=0;k<26;k++){
          float age=valve.spray(t, k * .052F, false);
          if(age<0 || age>1.41F) continue;
          float X=43+((k*17)%15-7)*(1+age),Y=15+age*20,Z=((k*23)%13-6);
          // Keep the first puff clear of the leading water droplet.
          if (k == 0) { X -= 1; Z += 4; }
          float r=(1-age*.7F)*2.6F;
          m.glow(k%2==0?0xe3ebef:0xa7bfc3,X-r,Y,Z-r,X+r,Y+2*r,Z+r);
        }
      }
      if (t >= WATERLINE && t < 14.85F) {
        for(int k=0;k<13;k++){
          float a=valve.spray(t, k * .016F, true);
          if (a < 0 || a > .74F || (t == SPRAY && k == 0 && a == 0)) continue;
          float X=43+((k*7)%17-8)*(1+a),Y=15+80*a*(.74F-a),Z=((k*5)%13-6)*(1+a);
          m.glow(0x66dafa,X-1,Y,Z-1,X+1,Y+2,Z+1);
        }
      }

    }
    GuardianFoundryModel.suspension(m, pose);
    m.submit(poses, collector, light);
  }

  // Fill thin columns in the local space of the tipping vessel. Their tops
  // follow a horizontal plane until the surface reaches the lower lip.
  private static void pour(PoseStack poses, SubmitNodeCollector collector, int light,
      float x, float y, float tilt, float t, Valve valve) {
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
      float length = 7 * ease(t,9.69F,10.14F);
      float front = 7 * ease(valve.age, 0, 1.5F);
      float start = valve.closed ? front : 0, end = valve.closed ? length : Math.min(front, length);
      if (start < end) {
        metal.material("lava_flow");
        metal.glow(0xffffff,7+start,6,-2,7+end,6+film,2);
      }
    }
    poses.pushPose();
    poses.translate(-x,y,0);
    poses.rotateDegrees(Axis.ZP,tilt);
    metal.submit(poses,collector,light);
    poses.popPose();
  }

  private static void stream(WorkshopLayers m,float t,float x,float top,float bottom,float a,float b,
      Valve valve) {
    if (t<a || t>b+.19F) return;
    // The last metal travels along the spout first, then falls to the mould.
    // Do not predict a new pour or advance the casting while the valve is shut.
    float time = valve.closed ? t + valve.age * QUENCH_STEP : t;
    float landing = a + .16F;
    float lo=top-(top-bottom)*ease(time,a,landing),hi=top-(top-bottom)*ease(time,b,b+.19F);
    if (!valve.closed && hi <= lo) return;
    float impact = lo;
    float front = top-(top-bottom)*ease(valve.age,1.5F,4);
    if (valve.closed) hi = Math.min(hi, front);
    else lo = Math.max(lo, front);
    if(hi>lo) m.glow(0xffffff,x-3,lo,-2,x+3,hi,2);
    if (impact > bottom) {
      // On a quick reopen the recipe clock can still be above the mould
      // even though the last metal landed during the hold. Let those
      // sparks finish at the mould until the new stream catches up.
      if (valve.closed || valve.pauses == null) return;
      float held = 15 - valve.pauses.remaining() * QUENCH_STEP;
      if (held < a || held + valve.previous * QUENCH_STEP < landing) return;
      impact = bottom;
    }
    for(int j=0;j<5;j++){
      float f = valve.particle((t*2+j*.2F)%1, QUENCH_STEP*2, 4);
      if (f < 0 || f >= 1) continue;
      float u=x-5+(j*7)%11;
      float h=impact+f*3;
      m.glow(0xffc62e,u,h,-3+j,u+1.5F,h+1.3F,-1+j);
    }
  }

}
