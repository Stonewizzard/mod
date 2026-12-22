package com.example.examplemod;

import com.example.examplemod.SpindleWeave.Point;

/** Each spider spins the linked anvil's experience into threads around the tool. */
final class SpiderWorkshops {
  private static final String TILE = "workshop/spider3_";
  private static final String IRON = "iron_block", GOLD = "gold_block", LIGHT = "quartz_block_top",
      OAK = "stripped_dark_oak_log", TIMBER = "stripped_spruce_log", PLANK = "spruce_planks",
      STONE = "deepslate_tiles", ROCK = TILE+"shaft", CAP = "polished_blackstone",
      ORE = "workshop/repair_ore", SHELL = "workshop/repair_carapace", SILK = "workshop/repair_silk",
      IVORY = TILE+"mane", AMBER = TILE+"amber", RED = TILE+"velvet",
      CRYSTAL = TILE+"amethyst", DARK = TILE+"garnet";
  private final WorkshopGeometry m;
  private final boolean active;
  private final int tick;
  private final boolean blink;

  static void build(WorkshopGeometry mesh, float time, boolean active, boolean legacy) {
    var spider = new SpiderWorkshops(mesh, time, active);
    if (!legacy) {
      spider.box(STONE, -7,0,24, 7,4,36);
      spider.hollow(false);
      return;
    }
    switch (mesh.design()) {
      case 0 -> spider.loom();
      case 1 -> {
        spider.track(STONE, PLANK, IRON, 0x6bfff3);
        spider.hollow(true);
      }
      case 2 -> spider.brood();
    }
  }

  private SpiderWorkshops(WorkshopGeometry m, float time, boolean active) {
    this.m = m;
    this.active = active;
    // Retired rail layouts still use the original twenty-four poses.
    tick = active ? Math.round(m.progress() * 24) : 0;
    blink = !active && (int) time % 89 >= 86;
  }

  private void box(String tile, float x,float y,float z, float X,float Y,float Z) {
    m.material(tile);
    m.box(0xffffff, x,y,z, X,Y,Z);
  }

  private void pair(String tile, int x,int y,int z, int X,int Y,int Z) {
    box(tile, x,y,z, X,Y,Z);
    box(tile,-X,y,z,-x,Y,Z);
  }

  private void lit(int color, float x,float y,float z, float X,float Y,float Z) {
    m.material(LIGHT);
    m.glow(color, x,y,z, X,Y,Z);
  }

  private int stroke(int reach) {
    return Math.round(reach * (float) Math.sin(Math.PI * tick / 24));
  }

  // Short stretch of a retired mine railway. The contact glowing beneath each rail
  // travels in from the player just before the thread reaches the broken tool.
  private void track(String bed, String sleeper, String metal, int color) {
    box(bed,-8,0,-38,8,3,-8);
    box(bed,-7,0,24,7,4,36);
    for (int i=0;i<5;i++) {
      int z = -38 + 6*i;
      box(sleeper,-8,3,z,8,5,z+3);
      pair(metal,4,5,z,6,7,z+6);
      pair(CAP,3,5,z+1,4,6,z+3);
      pair(CAP,6,5,z+1,7,6,z+3);
      if (active && tick/2==i) lit(color, -3,5,z+1,3,6,z+3);
    }
  }

  // A luminous stitch crosses the face of the tool. The threads wind in opposite
  // directions at different depths, then withdraw into the bevel of the anvil.
  private void stitch(int color) {
    int rows = stroke(6);
    for (int i=0;i<rows;i++) {
      int x = i*2 - 6;
      int y = 15+i;
      lit(color,x,y,-6,x+2,y+2,-5);
      lit(0xfff8ea,-x-2,y,-7,-x,y+2,-6);
    }
  }

  // The two large eyes close briefly. The small eyes stay open.
  private void eyes(float y, int z, int color, int accent) {
    for (int s : new int[]{-1,1}) {
      int x = 3*s;
      lit(color,x-2,y,z-2,x+2,y+(blink ? 1 : 4),z);
      if (!blink) lit(0xfffdfa,x-1,y+2,z-3,x+1,y+4,z-2);
      lit(accent,x-1,y+6,z-1,x+1,y+8,z);
      lit(accent,7*s-1,y+3,z-1,7*s+1,y+5,z);
      lit(accent,7*s-1,y,z-1,7*s+1,y+1,z);
    }
  }

  // Spindle Hollow. The familiar diamond drift, now with a lamp lit behind the silk,
  // a reinforced pithead and eight gripping limbs on the old crossbeam.
  private void hollow(boolean legacy) {
    box(STONE, -37,0,9, 37,6,24);
    box(ORE, -37,0,-8, 37,5,8);
    box(STONE, -37,0,8, 37,5,9);
    pair(ORE, 25,6,9, 37,17,23);
    pair(OAK, 27,17,12, 35,43,20);
    pair(TIMBER,26,41,8,36,47,12);
    pair(ORE,25,5,-6,37,10,7);
    box(ROCK,27,38,10,35,41,12);
    pair(ROCK,26,17,11,36,21,12);
    pair(IRON,30,47,8,32,48,12);
    box(PLANK, -36,43,12, 36,48,21);
    // An exposed vein of diamond runs through the web landing.
    box(ORE, -8,5,-7, 8,12,8);
    box(SHELL, -8,12,-8, 8,14,8);
    box("workshop/repair_weft", -8,14,-8, 8,15,8);
    box(ORE, -8,6,9, 8,24,23);
    box(SILK, -7,24,11, 7,27,22);
    box(SILK, -4,27,13, 4,31,20);
    // Fine diagonals in two planes keep the open space between threads.
    for (int i=0;i<8;i++) {
      int x = -31+2*i;
      box(SILK, x,38-i*2,10, x+2,41-i*2,11);
      box(SILK, x,39-i,9, x+2,41-i,10);
    }
    for (int i=0;i<4;i++) {
      int x = -30+4*i;
      box(SILK, x,40-i*4,11, x+1,41,12);
      if (i > 0) box(SILK, x+1,42-i*4,11, x+3,43-i*4,12);
    }
    box(OAK, -35,26,9, -29,30,12);
    box(CAP, -36,24,8, -28,26,11);
    lit(active ? 0xffde68 : 0xffa144, -35,19,9, -29,24,11);
    box(CAP, -36,17,8, -28,19,11);
    lit(0xffed97,-34,19,8,-30,23,9);
    for (int x : new int[]{-35,-30}) box(CAP,x,19,8,x+1,24,9);
    // The rear feet and lintel grips take the load while the front legs lift.
    box(SHELL, -11,34,9, 11,43,21);
    box(SHELL, -12,43,10, 12,51,12);
    box(SHELL, -12,48,12, 12,57,22);
    box(SHELL, -9,57,13, 9,61,21);
    box(SILK, -3,48,9, 3,57,10);
    pair(SILK,3,51,9,7,54,10);
    lit(0x7ffbff,-1,51,8,1,54,9);
    var pose = !legacy && m.design() == 1 ? SpindlePose.sample(active ? m.progress() : 0,m.cocoon()) : null;
    var weave = pose == null ? null : SpindleWeave.at(pose);
    for (int side = -1; side <= 1; side += 2) {
      brace(side, true, pose == null ? 0 : pose.spread(side, true));
      var arm = weave == null ? null : weave.arm(pose,side);
      if (arm == null || arm.lift() == 0) {
        brace(side, false, pose == null ? 0 : pose.spread(side, false));
        box(SHELL,14*side-3,11,-1,14*side+3,15,6);
        box(SILK,14*side-2,5,0,14*side+2,11,4);
      } else {
        weaveArm(arm,side);
      }
    }
    pair(SILK,18,6,15,20,14,17);
    pair(SHELL,16,48,13,22,60,18);
    pair(SILK,16,50,12,22,52,13);
    pair(SILK,17,60,14,21,62,17);
    pair(SHELL,12,54,14,16,58,18);
    pair(SHELL,11,38,8,13,42,13);
    // Wrapped ore at the cut end of the lintel.
    box(PLANK, 29,40,-4, 35,44,8);
    box(SILK, 31,33,-2, 33,40,0);
    box(SILK, 28,29,-4, 36,33,2);
    box(SILK, 26,19,-6, 38,29,4);
    box(SILK, 28,16,-4, 36,19,2);
    box(SILK, 30,13,-3, 34,16,0);
    box(ORE,30,22,-7,34,25,-6);
    lit(active && !legacy ? 0xa8fff5 : 0x50fffa,31,23,-8,33,25,-7);
    if (legacy) {
      // Only the old rail frame still carries a hanging valve.
      box(SHELL, 13,38,-17, 18,42,0);
      box(SHELL, 11,34,-20, 21,38,-12);
      box(SILK, 10,32,-21, 22,34,-11);
    }
    if (pose != null) {
      mend(pose);
      return;
    }
    int drop = stroke(4);
    pair(SHELL,4,28-drop,-3,8,32-drop,2);
    pair(SILK,5,25-drop,-3,7,28-drop,0);
    pair(SILK,4,24-drop,-3,7,25-drop,-1);
    box(SHELL,-8,32-drop,-4,8,46-drop,9);
    eyes(36-drop,-4,active ? 0x98fff2 : 0x53e7ff,0x209bdb);
    // Twin warp threads descend from the fangs. The travelling weft tightens across them.
    if (active) pair(SILK,5,15,-4,6,25-drop,-3);
    else box(SILK,-1,26,0,1,32,1);
    stitch(0x85f6ff);
  }

  // Solve the two fixed lengths from a planted ankle and the knee's outward travel.
  // The shoulder settles as the knee folds. The top grips never leave the lintel.
  private void brace(int side, boolean rear, float spread) {
    float x = side * (rear ? 19 : 14), foot = rear ? 14 : 13;
    float lower = rear ? 17 : 16, upper = rear ? 9 : 11;
    float rise = (float)Math.sqrt(lower*lower - spread*spread);
    float climb = (float)Math.sqrt(upper*upper - spread*spread);
    float knee = foot + rise, shoulder = knee + climb;
    float dx = side*spread, z = rear ? 13 : 0;
    if (rear) {
      box(SHELL,x-6,shoulder-2,13,x+6,shoulder+2,19);
    } else {
      box(SHELL,x-3,shoulder-3,0,x+3,shoulder+3,8);
      box(SHELL,9.5F*side-1.5F,shoulder-2,3,9.5F*side+1.5F,shoulder+2,8);
    }
    box(SILK,x+dx-3,knee-1,z,x+dx+3,knee+1,rear ? 19 : 5);
    segment(x,foot,z+1,dx,rise,lower,2,4,rear ? 0 : 2,1);
    segment(x+dx,knee,z,-dx,climb,upper,3,rear ? 6 : 5,1,rear ? 2 : 3);
  }

  private void segment(float x, float y, float z, float dx, float dy, float length,
      float halfWidth, float depth, float start, float end) {
    if (dx == 0) {
      box(SHELL,x-halfWidth,y+start,z,x+halfWidth,y+length-end,z+depth);
      return;
    }
    float sin = dx/length, cos = dy/length;
    // Seat the angled ends inside the joint caps and keep their faces distinct.
    float tuck = Math.abs(sin) * halfWidth * .6F;
    float span = length - start - end + 2*tuck;
    m.material(SHELL);
    m.limb(0xffffff, new WorkshopGeometry.Limb(x + sin*(start-tuck), y + cos*(start-tuck),
        z + Math.abs(sin)*.5F, sin*span, cos*span, depth, cos*halfWidth, -sin*halfWidth));
  }

  private void link(String tile, Point a, Point b, float width, float depth) {
    m.material(tile);
    m.link(0xffffff,a.x(),a.y(),a.z(),b.x(),b.y(),b.z(),width,depth);
  }

  private void weaveArm(SpindleWeave.Arm arm, int side) {
    var shoulder = arm.shoulder();
    var elbow = arm.elbow();
    var wrist = arm.wrist();
    float y = shoulder.y();
    box(SHELL,14*side-3,y-3,0,14*side+3,y+3,8);
    box(SHELL,9.5F*side-1.5F,y-2,3,9.5F*side+1.5F,y+2,8);

    // The bent links end inside the cuffs, even when the arm reaches forward.
    link(SHELL,elbow.to(shoulder,.05F),shoulder.to(elbow,.17F),6,5);
    link(SILK,new Point(elbow.x(),elbow.y()-1,elbow.z()),
        new Point(elbow.x(),elbow.y()+1,elbow.z()),6,5.25F);
    link(SHELL,wrist.to(elbow,.075F),elbow.to(wrist,.035F),4,4);
    link(SHELL,new Point(wrist.x(),wrist.y()-2,wrist.z()),
        new Point(wrist.x(),wrist.y()+2,wrist.z()),6,7);

    // Split the ivory end into two opposed digits. They shut on the strand
    // before the pull, then spread to let the other hand take the weight.
    Point tip = arm.tip();
    float dx = (wrist.x()-tip.x())/7.85F, dy = (wrist.y()-tip.y())/7.85F;
    float width = 2 - .9F*arm.lift();
    for (int finger = -1; finger <= 1; finger += 2) {
      float base = finger*(width/2 + .07F*arm.lift());
      float gap = base + finger*arm.open()*1.05F*arm.lift();
      // Approach opposite faces of the knot without crossing the other claw.
      float inset = (dx*.22F - dy*gap)*(1-arm.lift()) + side*.42F*arm.lift();
      Point end = new Point(tip.x() + inset,tip.y() + dy*.22F + dx*gap,tip.z());
      Point root = new Point(wrist.x() - dy*base,wrist.y() + dx*base,wrist.z());
      link(SILK,end,root,width,2*width);
    }
  }

  private void mend(SpindlePose p) {
    float head = p.headY(), y = p.jawY(), z = p.toolZ(), grip = p.grip();
    box(SHELL,-8,head,-4,8,head+14,9);
    eyes(head+4,-4,active ? 0x98fff2 : 0x53e7ff,0x209bdb);

    // The left hook follows the back of the forming bundle and the right
    // one curls under the front. The two wrists take turns pulling.
    // Pinch the flat tool level, then stagger the hooks as it tips upright.
    float flat = p.flat()*p.reach();
    float tip = (.125F+p.grasp())*grip + (4+3.65F*p.splay())*(1-grip);
    for (int side = -1; side <= 1; side += 2) {
      float tug = p.tug(side);
      float elbow = Math.max(6 - 1.4F*grip + 1.9F*tug,tip+.75F);
      float wrist = Math.max(6 - 2.2F*grip + 2.25F*tug,tip+1.25F);
      float joint = head - 4 - 1.65F*tug;
      float knuckle = y + .5F + .25F*flat
          - side*(.42F*grip*(1-flat) - .38F*p.winding() + .4F*p.drive());
      float back = side < 0 ? p.hookBack() : 0;
      float depth = z + (-3 + (side < 0 ? 2.875F : 1.25F)*grip) + back;
      float shaft = depth + grip;
      box(SHELL,side*elbow-2,joint,-3+z+back,side*elbow+2,head,2+z+back);
      box(SILK,side*wrist-1,knuckle,shaft,side*wrist+1,joint,shaft+3);
      if (side > 0) box(SILK,tip,knuckle-1,depth,wrist+1,knuckle,depth+2);
      else box(SILK,-wrist-1,knuckle-1,depth,-tip,knuckle,depth+2);
    }

    // The first vertical line from the mouth seeds the rest of the web.
    float width = 1 - .75F*grip;
    float end = head - 6 + (y + 3.75F*p.cover() - head + 6) * p.stitch();
    box(SILK,-width,end,z,width,head,z+1);
    if (m.cocoon() || active && p.tick() > 16) {
      m.material(LIGHT);
      m.web(p);
    }
  }

  // Silkweaver's Loom. The spider has taken the full width of a disused winding
  // frame. Its amber abdomen is a shuttle, and its bobbins hang off the capstans.
  private void loom() {
    track(OAK,PLANK,GOLD,0xffc345);
    box(CAP,-38,0,-8,38,4,24);
    box(OAK,-36,4,8,36,7,23);
    pair(OAK,9,4,-7,35,7,8);
    pair(AMBER,10,4,-8,12,6,-7);
    pair(AMBER,31,4,-8,33,6,-7);

    // A hammered waist and golden shoulders on the anvil.
    box(ROCK,-8,4,-7,8,6,7);
    box(CAP,-7,6,-6,7,8,6);
    box(ROCK,-5,8,-5,5,11,5);
    box(AMBER,-8,11,-7,8,13,7);
    box(CAP,-9,13,-8,9,14,8);
    box(TILE+"splice",-8,14,-8,8,15,8);
    // Open split lintel. The sawn-off tips have silk strands looped over them.
    pair(TIMBER,30,7,11,36,44,23);
    box(RED,29,10,10,37,14,11);
    box(GOLD,30,11,9,36,12,10);
    pair(RED,28,39,10,38,44,11);
    pair(AMBER,29,44,10,37,47,24);
    pair(GOLD,31,47,12,35,48,21);
    pair(OAK,15,41,20,29,47,24);
    pair(TIMBER,15,47,20,20,60,24);
    pair(AMBER,13,55,16,22,60,19);
    pair(GOLD,15,60,17,20,62,23);
    // Warm silk on two separate shafts. Each has its own redwood crank.
    box(RED,25,7,-7,37,11,7);
    box(GOLD,29,11,-3,33,14,3);
    box(GOLD,29,35,-3,33,41,3);
    box(OAK,28,41,-5,34,44,10);
    box(AMBER,24,14,-7,38,17,7);
    box(AMBER,24,32,-7,38,35,7);
    box(IVORY,25,17,-6,37,32,6);
    box(IVORY,24,20,-7,25,27,6);
    box(SILK,25,22,-7,37,24,-6);
    box(RED,28,39,-6,34,41,-3);
    box(RED,-37,7,8,-25,11,11);
    box(AMBER,-37,14,8,-25,17,11);
    box(AMBER,-37,32,8,-25,35,11);
    box(IVORY,-36,17,8,-26,32,11);
    box(OAK,-32,11,9,-30,14,11);
    // A thick thread pulled towards the heddle passes through the open front.
    box(SILK,-24,14,2,-22,40,4);
    box(TIMBER,-24,39,4,-22,42,12);
    box(RED,-24,7,1,-22,14,5);
    box(TIMBER,-28,39,10,-24,42,11);
    // A shuttle and its silk wound around the rail-side end of the loom.
    box(RED,-34,7,-4,-25,10,5);
    box(AMBER,-33,10,-3,-26,11,4);
    box(IVORY,-31,11,-4,-28,13,5);
    box(SILK,-31,9,5,-28,10,7);
    box(SILK,-31,7,7,-28,9,8);
    box(AMBER,-23,13,-3,-20,15,1);
    box(SILK,-28,12,-2,-23,13,0);
    box(IVORY,-23,11,-2,-20,13,0);
    box(RED,-23,7,-2,-20,11,0);
    for (int i=0;i<3;i++) {
      int y = 18+5*i;
      box(IVORY,-24,y,1,-22,y+2,2);
      box(AMBER,-24,y+2,1,-22,y+3,2);
    }

    // The eight limbs keep four different bands in tension on the web.
    for (var strand : WEB) {
      int glint = Math.floorMod(strand.y + tick * 2, 47);
      if (active && glint < 3) lit(0xffdd88,strand.x,strand.y,19,strand.end,strand.y+1,20);
      else box(SILK,strand.x,strand.y,19,strand.end,strand.y+1,20);
    }
    box(AMBER,-10,35,10,10,52,19);
    box(IVORY,-7,52,12,7,56,19);
    box(RED,-7,44,9,7,52,10);
    box(GOLD,-5,51,8,5,52,9);
    box(GOLD,-3,49,8,3,51,9);
    box(GOLD,-1,47,8,1,49,9);
    box(GOLD,-3,45,8,3,47,9);
    pair(IVORY,10,44,12,16,48,17);
    pair(AMBER,14,48,12,18,52,17);
    pair(IVORY,16,52,13,18,56,16);
    pair(IVORY,10,39,13,23,42,17);
    pair(RED,23,37,12,26,44,18);
    pair(IVORY,26,38,14,30,41,16);
    pair(IVORY,10,35,10,16,38,14);
    pair(IVORY,14,25,10,18,35,14);
    pair(AMBER,14,22,10,18,25,14);
    pair(IVORY,15,17,11,17,22,13);
    pair(SILK,15,7,11,16,17,12);
    // Long, bent forelegs tucked underneath the capstan.
    pair(IVORY,9,38,2,15,42,7);
    pair(AMBER,15,36,1,19,43,8);
    pair(IVORY,15,24,2,19,36,6);
    pair(RED,13,21,1,19,24,7);
    pair(IVORY,12,16,2,15,21,6);
    pair(GOLD,11,13,3,15,16,5);
    pair(SILK,12,7,3,13,13,4);
    box(RED,13,37,-19,18,41,1);
    box(AMBER,10,34,-21,22,37,-11);
    box(TIMBER,11,32,-20,21,34,-12);

    int drop = stroke(5);
    box(IVORY,-9,32-drop,-3,9,44-drop,9);
    box(RED,-8,34-drop,-4,8,43-drop,-3);
    eyes(35-drop,-4,active ? 0xffdd51 : 0x7afbbb,0xfbb644);
    pair(AMBER,4,28-drop,-2,8,32-drop,2);
    pair(IVORY,4,25-drop,-2,6,28-drop,0);
    pair(GOLD,4,24-drop,-3,6,25-drop,0);
    if (active) pair(SILK,4,15,-4,5,25-drop,-3);
    stitch(0xffbc39);
  }

  // Rasterize the radial loom once. Joining horizontal runs avoids overlapping
  // cuboids where the scalloped silk meets the spokes.
  private record Strand(int x,int y,int end) {}
  private static final java.util.List<Strand> WEB = weave();

  private static java.util.List<Strand> weave() {
    boolean[][] web = new boolean[60][60];
    for (int[] tip : new int[][]{{0,59},{16,58},{29,40},{29,21},{14,14},{0,14}})
      thread(web,0,34,tip[0],tip[1]);
    thread(web,0,42, 5,41, 11,37, 11,29, 4,28, 0,27);
    thread(web,0,50, 10,49, 14,43, 20,38, 18,32, 19,25, 12,25, 8,22, 0,20);
    thread(web,0,59, 8,56, 16,58, 23,48, 29,40, 26,31, 29,21, 21,20, 14,14, 7,16, 0,14);
    var result = new java.util.ArrayList<Strand>();
    for (int y=14;y<60;y++) {
      int x=0;
      while (x<60) {
        if (!web[y][x]) { x++; continue; }
        int start = x;
        while (x<60 && web[y][x]) x++;
        result.add(new Strand(start-30,y,x-30));
      }
    }
    return java.util.List.copyOf(result);
  }

  private static void thread(boolean[][] web, int... points) {
    for (int i=0;i<points.length-2;i+=2) {
      int x=points[i], y=points[i+1], dx=points[i+2]-x, dy=points[i+3]-y;
      int count=Math.max(Math.abs(dx),Math.abs(dy));
      int last=x;
      for (int n=0;n<=count;n++) {
        int a=x+Math.round(dx*n/(float)count), b=y+Math.round(dy*n/(float)count);
        web[b][29-a] = web[b][30+a] = true;
        web[b][29-last] = web[b][30+last] = true;
        last=a;
      }
    }
  }

  // Broodstone. A collapsed drift has broken into a geode. The timbering survives
  // only on the right and the broodmother has hung her eggs from the splintered end.
  private void brood() {
    track(ROCK,OAK,IRON,0xf69eff);
    box(STONE,-39,0,-8,38,6,24);
    box(ROCK,-38,6,8,37,12,23);
    box(ROCK,-38,6,-7,-10,10,8);
    box(CAP,10,6,-5,36,9,8);
    box(ROCK,25,9,-6,38,12,7);
    box(CRYSTAL,-37,10,-5,-27,13,6);
    box(CRYSTAL,-32,13,0,-29,16,4);
    box(CRYSTAL,-36,13,2,-33,15,5);
    box(CRYSTAL,29,12,-6,34,15,-2);
    // The cut face of a large amethyst doubles as the repair surface.
    box(ROCK,-10,6,-7,10,9,8);
    box("calcite",-9,9,-7,9,11,8);
    box(CRYSTAL,-8,11,-6,8,14,7);
    box(TILE+"shard",-8,14,-8,8,15,8);

    // Shattered shell, chalk-white lining and inward-facing amethysts.
    box(STONE,-40,12,8,-34,37,24);
    box(ROCK,-38,37,10,-30,45,23);
    box(ROCK,-33,45,13,-24,48,23);
    box("calcite",-34,12,9,-30,37,22);
    box(CRYSTAL,-30,12,9,-26,37,22);
    box(CRYSTAL,-26,12,11,-20,17,21);
    box(CRYSTAL,-26,20,10,-18,24,16);
    box(CRYSTAL,-26,26,12,-22,30,19);
    box("calcite",-30,38,10,-26,45,22);
    box(CRYSTAL,-26,37,10,-20,45,20);
    box(CRYSTAL,-34,33,8,-31,40,9);
    box(ROCK,-24,45,11,-13,54,23);
    box(ROCK,-19,54,13,-8,60,22);
    box("calcite",-16,55,10,-7,57,13);
    box(CRYSTAL,-20,48,9,-13,54,11);
    box(CRYSTAL,-13,45,10,-10,51,15);
    box(CRYSTAL,-21,47,8,-18,52,9);
    box(CRYSTAL,-12,58,10,-9,63,13);
    box(CRYSTAL,-8,52,15,-4,60,21);
    box(CRYSTAL,-7,60,16,-4,63,19);
    box(CRYSTAL,-17,60,17,-14,62,20);
    // The seam lights up from the broken floor to the keystone, then extinguishes.
    for (int i=0;i<5;i++) {
      int y=14+4*i;
      lit(bright(i),-29,y,8,-27,y+3,9);
    }
    lit(bright(5),-29,39,9,-27,44,10);
    lit(bright(6),-24,39,9,-22,42,10);
    lit(bright(7),-16,49,8,-14,52,9);

    box(STONE,21,12,9,38,18,23);
    box(CAP,29,18,12,36,24,19);
    box(OAK,30,24,13,35,40,18);
    box(TIMBER,28,38,10,37,40,13);
    box(OAK,13,40,12,37,45,19);
    box(TIMBER,19,39,-4,27,44,12);
    box(PLANK,27,38,-5,35,42,5);
    box(ROCK,13,45,13,19,49,19);
    box(CRYSTAL,15,49,14,18,55,19);
    box(CRYSTAL,18,49,15,19,52,17);

    // Highlights on the two large crystal spires, set back into the left jamb.
    box(CRYSTAL,-24,10,1,-18,18,7);
    box(CRYSTAL,-24,18,2,-19,30,7);
    box(CRYSTAL,-23,30,3,-20,34,6);
    lit(bright(2),-23,18,1,-22,29,2);
    box(CRYSTAL,-26,10,-4,-20,16,1);
    box(CRYSTAL,-24,16,-3,-21,20,1);
    lit(bright(1),-23,16,-4,-21,19,-3);
    box(CRYSTAL,-22,50,10,-20,57,11);
    lit(bright(7),-11,58,9,-10,62,10);
    lit(bright(8),-7,55,14,-5,60,15);
    box(SILK,-4,54,17,4,56,18);
    for (int i=0;i<6;i++) {
      int x=-4+2*i;
      box(SILK,x,57-i,14,x+2,59-i,15);
    }

    // Two egg sacs in webbing anchored to the mine roof.
    egg(32,34,0,2);
    box(SILK,31,35,-1,33,38,1);
    egg(21,33,3,1);
    box(SILK,20,34,2,22,39,4);
    // A newly hatched spider on the ledge, with its thread still on the sac.
    box(SILK,30,20,2,31,25,3);
    box(DARK,27,16,0,33,20,5);
    box(DARK,27,15,-5,33,19,0);
    for (int x : new int[]{28,31}) lit(0xff456c,x,17,-6,x+1,18,-5);
    for (int z : new int[]{-4,-2,1,3}) {
      box(DARK,25,16,z,27,17,z+1);
      box(DARK,33,16,z,36,17,z+1);
      box(DARK,25,12,z,26,16,z+1);
      box(DARK,35,12,z,36,16,z+1);
    }
    box(RED,29,18,-6,31,20,-5);
    for (int i=0;i<4;i++) {
      int x=24+2*i;
      box(SILK,x,35-2*i,5,x+2,38-2*i,6);
      box(SILK,x,36-i,6,x+2,38-i,7);
    }
    box(SILK,29,32,4,31,38,5);

    // Webbed lantern projecting over the pull.
    box(TIMBER,13,38,-17,18,42,7);
    box(TIMBER,18,38,1,19,42,5);
    box(CAP,11,32,-21,21,34,-11);
    box(CRYSTAL,12,34,-20,20,38,-12);
    lit(0xfb9aff,14,35,-21,18,37,-20);

    // Broodmother's dark thorax lies under the broken arch. Four large bent
    // legs brace against crystal ledges and four reach around the cut jewel.
    box(DARK,-10,25,11,11,40,23);
    box(DARK,-9,40,14,10,48,23);
    box(RED,-8,47,11,9,51,14);
    box(DARK,-8,48,14,8,52,22);
    box(RED,-4,52,15,6,54,21);
    pair(DARK,11,32,14,21,37,19);
    box(DARK,-20,37,15,-15,40,19);
    box(DARK,-22,28,12,-19,32,17);
    box(DARK,18,23,14,21,32,18);
    box(RED,18,19,14,21,23,18);
    box(DARK,18,17,14,21,19,18);
    pair(RED,11,26,15,14,30,19);
    pair(DARK,13,20,16,17,26,20);
    pair(DARK,14,14,16,17,20,19);
    pair(RED,14,12,16,17,14,19);

    // Split legs sweep out over the track. The eye spots and scarlet knees
    // follow the cave spider palette, contrasted against its violet cavern.
    pair(DARK,10,32,0,16,36,5);
    pair(RED,14,27,0,18,32,5);
    pair(DARK,14,17,0,17,27,4);
    pair(DARK,12,12,-2,17,17,4);
    box(RED,-15,10,-2,-12,12,2);
    box(RED,12,9,-2,15,12,2);
    pair(DARK,10,27,6,14,32,11);
    pair(RED,10,23,6,14,27,10);
    pair(DARK,10,14,7,12,23,10);
    pair(RED,10,12,7,12,14,10);
    // The upper face advances towards the player. The lower fangs drop
    // into the silk at the same moment as the two threads cross.
    int lunge = stroke(4);
    int z = 1-lunge;
    box(DARK,-10,32,z,10,46,11);
    box(RED,-5,44,z-1,5,46,z);
    box(RED,-2,42,z-1,2,44,z);
    eyes(35,z,active ? 0xffd242 : 0xff493b,0xff5d9c);
    pair(DARK,4,26-lunge,z,9,32,6);
    pair(RED,4,24-lunge,z,8,26-lunge,4);
    pair(SILK,3,23-lunge,z,6,24-lunge,2);
    if (active) pair(SILK,4,15,z-1,5,24-lunge,z);
    stitch(0xeb84ff);
  }

  private int bright(int n) {
    return active && Math.abs(n*2-tick) < 4 ? 0xffd8fc : 0xbe64ff;
  }

  private void egg(int x,int y,int z,int r) {
    box(SILK,x-r-1,y-1,z-r-1,x+r+1,y+1,z+r+1);
    box(SILK,x-r-2,y-7,z-r-2,x+r+2,y-1,z+r+2);
    box(SILK,x-r-1,y-9,z-r-1,x+r+1,y-7,z+r+1);
    lit(active ? 0xff4872 : 0xff99ef,x-1,y-5,z-r-3,x+1,y-3,z-r-2);
  }
}
