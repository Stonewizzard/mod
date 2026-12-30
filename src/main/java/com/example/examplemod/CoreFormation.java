package com.example.examplemod;

import static com.example.examplemod.SpecimenVolume.*;

import java.util.List;

/** A plain Resonant Core has no pickaxe rolls or second Massive claim. */
final class CoreFormation extends StratifiedFormation {
  private static final CoreFormation[] SOFT = {new CoreFormation(1,false),new CoreFormation(2,false),new CoreFormation(3,false)};
  private static final CoreFormation[] HARD = {new CoreFormation(1,true),new CoreFormation(2,true),new CoreFormation(3,true)};

  static CoreFormation of(boolean hard,int span) { return (hard ? HARD : SOFT)[span-1]; }
  final boolean hard;

  private CoreFormation(int span,boolean hard) {
    super(hard ? "hardened" : "sandstone",span,Deposit.PLAIN,List.of(),
        hard ? new Stage[]{new Stage(GeodeShell.HARDENED,Tool.NONE,1,"Leave space beside it for an adult Cruncher")}
             : new Stage[0]);
    this.hard = hard;
    for (int x=0;x<grid.width();x++)
      for (int z=0;z<grid.width();z++) {
        double u=(x+.5)/span-8, v=(z+.5)/span-8;
        double a=Math.abs(u), b=Math.abs(v), r=Math.hypot(u,v);
        if (span==1 ? a+b>13 : hard ? a+b>11.8 : r>7.95) continue;
        double seam = Math.abs(u + 1.5*Math.sin(v*.66));
        int h = 5*span+4;
        if (hard) h += span==1 ? (int)Math.max(0,5-r*.6) : span==2 ? (int)(11-b) :
            (int)Math.max(0,20-3*Math.hypot(a-4,v-2));
        else h += span==1 ? (int)Math.max(0,6-r*.8) : span==2 ? (int)Math.max(0,15-2*Math.hypot(u-2,v-2)) :
            (int)Math.max(0,(r-3)*4);
        if (seam<1.3 && span>1) h=5*span+4;
        for (int y=0;y<h;y++) {
          boolean vein = seam<1.1 && (y==h-1 || v < -5 && y>h/2);
          int tone = y==h-1 ? 3 : (int)(y+r*.8)%7;
          put(x,y,z,0,false,vein ? 0x43ccc5 : hard ? tone==3 ? 0x99788a : tone==2 ? 0x423143 : 0x675063 :
              tone==3 ? 0xffdb93 : tone==2 ? 0xaf5b3e : 0xe59d67);
        }
        if (hard) {
          int thickness = span==1 ? 1 : span==2 ? (u<0 ? 7 : 3) : (int)(4+4*Math.cos(v*1.3));
          for (int k=0;k<=thickness;k++)
            put(x,h+k,z,1,true,seam<.8 ? 0x42afa7 : k==thickness ? 0x887487 : 0x443348);
        }
      }
    checkKeys();
  }
}
