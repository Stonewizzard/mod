"""Capture the same working poses with four material and modelling treatments."""
import json
from math import sin, cos, radians, tan, pi, hypot
from itertools import product

# Cast basalt, gunmetal, iron, bronze, brass, worn copper, verdigris and fireclay
K,D,I,S=0x201e28,0x393440,0x605967,0x99929a
B,C,G,Y=0x703621,0xc16934,0xe4a64f,0xffdf8d
T,V,M=0x16454a,0x317471,0x70aea0
R,W,P=0x963f2e,0xe5c698,0xaca089
H,L,F,A,Q=-0xff570b,-0xffac17,-0xffed82,-0x4eddeb,-0x1686ae
parts=[]
studies=[]

def box(c,x,y,z,w,h,d):
    parts.append([0,c,x-w/2,y,z-d/2,x+w/2,y+h,z+d/2])

def line(c,x,y,z,X,Y,Z,w):
    parts.append([1,c,x,y,z,X,Y,Z,w])

def pot(c,x,y,z,r,h):
    parts.append([2,c,x,z,y,y+h,r])

def disk(c,x,y,z,r,d):
    parts.append([3,c,x,y,z,z+d,r])

def stack(x,y,z,*layers):
    for c,r,h in layers:
        pot(c,x,y,z,r,h)
        y+=h

def plate(x,z,w,d,y=0,h=8,c=D):
    box(K,x,y,z,w,h*.32,d)
    box(c,x,y+h*.32,z,w-3,h*.68,d-3)
    box(I,x,y+h-.8,z,w-2,1,d-2)
    for a,b in product([-1,1],repeat=2):
        box(K,x+a*(w/2-4),y,z+b*(d/2-4),8,h+1,8)
        pot(S,x+a*(w/2-4),y+h+1,z+b*(d/2-4),1.3,1)

def post(x,z,h,y=0,w=11,c=D,trim=C):
    box(c,x,y,z,w,h,w)
    for f,t,b in [(0,5,I),(5,2,trim),(h-6,2,trim),(h-4,4,K)]:
        box(b,x,y+f,z,w+3,t,w+3)
    box(K,x,y+9,z-w/2,w*.47,h-18,1)
    box(trim,x,y+10,z-w/2-.55,1.6,h-20,1)

def shaft(x,y,z,h,c=B,r=6):
    stack(x,y,z,(K,r+2,2),(G,r+1,1),(c,r,h-8),(C,r+1,2),(D,r+2,3))
    pot(K,x,y+h,z,r-.9,.25)

def arc(x,y,z,r,w,c,a=0,b=360,n=16,flat=False):
    def pos(t):
        return (x+r*cos(t),y,z+r*sin(t)) if flat else (x+r*cos(t),y+r*sin(t),z)
    for i in range(n):
        line(c,*pos(radians(a+(b-a)*i/n)),*pos(radians(a+(b-a)*(i+1)/n)),w)

def gear(x,y,z,r,c=C,n=8):
    arc(x,y,z,r,r*.22,D)
    arc(x,y,z-r*.1,r,r*.115,c)
    for i in range(n):
        a=i*2*pi/n
        u,v=cos(a),sin(a)
        line(I,x+r*.89*u,y+r*.89*v,z,x+r*1.21*u,y+r*1.21*v,z,r*.23)
        if i%2==0:
            line(c,x,y,z,x+r*.95*u,y+r*.95*v,z,r*.14)
    for i in range(4):
        a=(i+.5)*pi/2
        disk(Y,x+r*.97*cos(a),y+r*.97*sin(a),z-r*.21,r*.068,r*.14)
    disk(K,x,y,z-r*.22,r*.32,r*.54)
    disk(G,x,y,z-r*.26,r*.22,r*.12)
    disk(D,x,y,z-r*.32,r*.105,r*.12)

def chain(x,y,z,X,Y,Z,w=2.7):
    count=max(1,round(hypot(x-X,y-Y,z-Z)/(1.55*w)))
    line(K,x,y,z,X,Y,Z,w*.61)
    for i in range(count):
        t=(i+.5)/count
        box(I if i%2 else S,x+t*(X-x),y+t*(Y-y)-w*.55,z+t*(Z-z),w if i%2 else .66*w,w*1.1,w if i%2==0 else .7*w)

def pull(x,y,z,c=G,h=17):
    disk(K,x,y,z-1,4,5)
    disk(c,x,y,z-2,2,2)
    chain(x,y,z,x,y-h,z,2.4)
    arc(x,y-h-3,z,3.5,1.8,c,45,405,4)

def bath(x,z,w=29,d=23,y=0,c=T,h=13):
    plate(x,z,w+3,d+3,y,4)
    box(c,x,y+4,z,w,h-5,d)
    box(K,x,y+h-2,z,w+1,2,d+1)
    box(M,x,y+h,z,w,1,d)
    box(Q,x,y+h+1,z,w-4,.4,d-4)
    for k in range(3):
        box(A,x+(k-1)*w*.23,y+h+1.4,z+(k%2-.5)*d*.44,w*.15,.1,1)
    for i in [-1,1]:
        box(V,x+i*w*.32,y+3,z-d/2,3,h-3,3)

def bowl(x,y,z,r=18,c=D,liquid=H):
    stack(x,y,z,(K,r*.72,3),(c,r*.78,r*.26),(c,r*.91,r*.25),
          (B,r,3),(G,r+.5,1.6),(K,r-1,1.1),(liquid,r-3,0.6))
    top=y+9.3+.51*r
    for i in range(6):
        a=i*pi/3
        pot(L if liquid==H else A,x+r*.49*cos(a),top,z+r*.49*sin(a),1.4,.3)
        line(I,x+r*.72*cos(a),y+2,z+r*.72*sin(a),x+r*.96*cos(a),top-4,z+r*.96*sin(a),2)
    return top

def fall(x,y,z,b,w=5,water=False):
    box(Q if water else H,x,b,z,w,y-b,w*.68)
    box(A if water else L,x-w*.13,b,z-w*.34,w*.53,y-b,.7)
    box(A if water else F,x+w*.18,b,z-w*.34,w*.13,y-b,.9)
    pot(A if water else L,x,b,z,w*.84,1)
    for i in range(3):
        box(A if water else L,x+w*(i-1),b+1.7+i,z+w*.43,1,1.6,1)

def chute(x,y,z,X,Y,Z,w=8,water=False):
    dx,dz=X-x,Z-z
    span=hypot(dx,dz)
    line(D,x,y-w*.53,z,X,Y-w*.53,Z,w)
    for side in [1,-1]:
        a,b=side*dz/span*w*.47,-side*dx/span*w*.47
        line(M if water else C,x+a,y,z+b,X+a,Y,Z+b,2.2)
    line(Q if water else H,x,y-w*.22,z,X,Y-w*.22,Z,w*.6)
    line(A if water else L,x,y+.12,z,X,Y+.12,Z,2.1)


from collections import defaultdict
import time
FULL=0xffffff
# Materials from the running game. No copied game assets.
materials={
    K:('polished_blackstone',0xb3b3bd), D:('polished_deepslate',0xffffff),
    I:('smooth_stone',0xa19ea2), S:('iron_block',0xeaeaea),
    B:('dark_oak_planks',0xfff0d8), C:('copper_block',0xfff3d9),
    G:('gold_block',0xe5b27c), Y:('sandstone_top',FULL),
    T:('oxidized_copper',0x88b8ba), V:('oxidized_copper',FULL),
    M:('weathered_copper',FULL), R:('bricks',FULL),
    W:('sandstone_top',0xfff8e4), P:('tuff_bricks',FULL)
}
enamel = {**materials, D:('tuff_bricks',FULL), I:('polished_tuff',FULL),
          B:('bricks',0xffdfd2), T:('dark_prismarine',FULL),
          C:('terracotta',0xffe3ce), G:('sandstone_top',FULL)}
def save(group="frame"):
    for op,c,*a in parts:
        tex,tint=(enamel if style==3 else materials).get(c,("metal",c)) if style else ("metal",c)
        model[group+"/"+tex].append([op,tint,*[round(v,3) for v in a]])
    parts.clear()

def stepdisk(c,x,y,z,r,d):
    # Carve the circle from horizontal two-pixel rows.
    for j in range(-r,r,2):
        half=round((r*r-(j+1)**2)**.5/2)*2
        if half:box(c,x,y+j,z+d/2,half*2,2,d)

def cog(x,y,z):
    if style<2:
        gear(x,y,z,10,G)
        return
    for i in range(4):
        a=i*pi/2
        box(I,x+10*cos(a),y-3+10*sin(a),z,6,6,6)
    stepdisk(K,x,y,z-4,10,7)
    stepdisk(C,x,y,z-5,8,2)
    box(K,x,y-5,z-6,10,10,2)
    box(G,x,y-2,z-7,4,4,2)

def badge(x,y,z,color,pattern):
    box(K,x,y-8,z,16,16,2)
    for row,s in enumerate(pattern):
        for i,k in enumerate(s):
            if k!='.':box(color if k=='#' else Y,x-6+2*i,y+5-row*2,z-1.5,2,2,1)

def rope(x,z,lo,hi):
    if style<2:
        chain(x,lo,z,x,hi,z,2.4)
    else:
        box(K,x,lo,z,2,hi-lo,2)
        for y in range(lo,hi-3,6):
            box(I,x,y,z,4,3,3)

def foundry():
    voxel=style>=2
    pale=style==3
    trim=W if pale else C
    end=W if pale else D
    # Heavy front supports, a full-length load rail and a single continuous bed.
    box(K,0,0,-7,194,3,56)
    box(D,0,3,-7,192,3,54)
    for z in [-10,-29]:
        box(K,3,6,z,49,1.5,4)
        box(I,3,7.5,z,49,1,2)
    for x in [-89,89]:
        s=1 if x<0 else -1
        if voxel:
            box(K,x,0,-20,20,6,36)
            box(end,x,6,-20,14,77,16)
            box(T,x,10,-20,16,12,18)
            box(trim,x,22,-20,16,2,18)
            box(T,x,72,-20,16,8,18)
            for i in range(3):
                box(end,x+s*(9+i*4),66+i*5,-20,6,6,12)
            box(K,x,35,-29,8,9,4)
            box(G,x,37,-32,4,4,3)
            rope(x,-32,19,36)
            box(G,x,14,-32,8,6,4)
            box(K,x,16,-34,4,2,2)
        else:
            post(x,-20,83,0,12,T,G)
            line(C,x,57,-20,x+s*22,84,-20,5)
            pull(x,39,-29,M if x>0 else G,19)
        box(K,x,80,-20,18,7,20)
    box(K,0,83,-20,196,5,15)
    box(T if pale else B,0,88,-20,192,10,10)
    box(I,0,98,-20,198,4,15)
    if voxel:
        for x in [-88,-64,-32,0,32,64,88]:
            box(trim,x,87,-20,5,12,14)
            box(K,x,90,-28,4,4,2)
    else:
        for i in range(14):
            x=-91+i*13
            line(C,x,88+i%2*10,-27,x+13,98-i%2*10,-27,3)
    # Refractory brick base and two drive rollers.
    box(K,-53,5,18,72,12,50)
    box(B if pale else D,-53,17,18,68,13,44)
    for x in [-73,-33]:
        box(I,x,12,10,15,15,29)
        disk(K,x,25,-2,10,37)
    # Clear space beneath the travelling bucket. A water jacket surrounds the casting mould.
    box(K,52,0,-21,46,6,38)
    box(T,52,6,-21,44,6,36)
    box(V,52,12,-21,46,2,38)
    box(Q,52,14,-21,40,1,32)
    box(K,54,14,-21,18,2,14)
    box(I,54,16,-21,16,1,12)
    box(D,54,17,-21,12,1,8)
    for i in [-1,1]:
        box(A,53+14*i,15,-20+6*i,6,.4,2)
        box(trim,52+16*i,5,-40,4,9,2)
    # Knock-out tray stays in front of the coolant.
    box(K,52,0,-45,30,6,11)
    box(I,52,6,-45,26,2,10)
    # Lined pour spout, kept stationary while the drum rolls.
    line(K,-53,38,4,-26,35,-21,10)
    for s in (-1,1):
        line(trim,-53+s*4,44,4+s*4,-26+s*4,40,-21+s*4,3)
    box(K,-26,35,-21,12,5,10)
    save()
    line(H,-53,42,4,-26,38,-21,6)
    line(L,-53,45,4,-26,41,-21,3)
    save("feed")
    # The kiln face is visible behind the loading position, its centre stays fixed.
    roundel=stepdisk if voxel else disk
    for material,r,z,d in [(D,30,5,40),(B,32,6,6),(I,32,38,5),
                           (trim,28,3,4),(K,24,2,2),(H,20,1,2),
                           (L,16,0,2),(K,14,-1,2),(H,8,-2,2),(F,4,-3,2)]:
        roundel(material,-53,54,z,r,d)
    if voxel:
        for s in [-1,1]:
            for a,b in [(0,28),(20,20),(28,0),(20,-20)]:
                x=-53+a*s
                y=54+b*s
                box(K,x,y-5,4,10,10,12)
                box(G,x,y-2,-3,4,4,2)
            box(C,-53+10*s,52,-2,9,4,2)
            box(C,-53,52+s*10,-2,4,9,2)
    else:
        for i in range(12):
            a=i*pi/6
            line(D,-53+21*cos(a),54+21*sin(a),1,-53+32*cos(a),54+32*sin(a),1,6)
            disk(G,-53+28*cos(a),54+28*sin(a),-3,1.7,2)
        for i in range(8):
            a=i*pi/4
            line(B,-53+13*cos(a),54+13*sin(a),-2,-53+6*cos(a+.6),54+6*sin(a+.6),-2,3)
    save("kiln")
    for name,x in [('left',-73),('right',-33)]:
        cog(x,25,-5)
        save(name)
    # The bogie runs on the top flange and carries a tipping yoke.
    box(K,0,77,-21,35,8,18)
    box(T,0,80,-29,31,9,9)
    save("trolley")
    for s in [-1,1]:
        if voxel:
            stepdisk(K,11*s,90,-34,8,8)
            stepdisk(C,11*s,90,-36,6,2)
            box(I,s*11,88,-37,4,4,2)
        else:gear(11*s,90,-33,7,G)
        save("truck1" if s<0 else "truck2")
    badge(0,86,-37,L,['...#...','..#.#..','.#...#.','#..+..#','.#...#.','..#.#..','...#...'])
    save("trolley")
    for s in [-1,1]:
        rope(s*11,-21,53,80)
        line(I,s*11,53,-21,0,47,-36,2.8)
        line(I,s*11,53,-21,0,47,-6,2.8)
        box(I,0,23,-21+s*15,2,25,2)
        disk(G,0,23,-22+s*16,3,3)
    save("hoist")
    # Keep the top open so the liquid can rise in the ladle.
    if voxel:
        box(K,0,-8,-21,22,4,20)
        for i in [-1,1]:
            box(D,0,-5,-21+i*10,26,12,4)
            box(C,0,5,-21+i*10,28,3,5)
            box(D,i*11,-5,-21,4,12,18)
            box(C,i*12,5,-21,4,3,19)
        for x in [-8,8]:box(I,x,-6,-34,3,14,3)
    else:
        pot(K,0,-8,-21,10,4)
        for y,r,h,c in [(-5,10,5,D),(0,12,6,B),(6,13,2,G)]:
            for i in range(12):
                a=i*pi/6
                line(c,r*cos(a),y,-21+r*sin(a),r*cos(a),y+h,-21+r*sin(a),5.4)
        arc(0,6,-21,13,2,G,0,360,16,True)
    box(I,14,5,-21,6,3,8)
    save("bucket")
    if voxel:box(H,0,5,-21,19,2,18)
    else:pot(H,0,5,-21,10,2)
    box(L,2,7,-23,9,.5,3)
    save("charge")
    box(H,14,8,-21,6,1,6)
    save("cast")


def still():
    voxel=style>=2
    pale=style==3
    stone=W if pale else D
    hot=B if pale else C
    # Same glass column, pressure nozzle, side dial and right-hand furnace throughout.
    box(K,0,0,7,48,4,32)
    box(stone,0,4,7,46,10,30)
    box(T,0,14,7,48,2,32)
    box(K,0,16,0,16,1,16)
    box(V,0,17,0,11,1,11)
    box(K,0,18,0,8,1,8)
    box(T,0,30,0,16,5,15)
    box(G,0,29,0,11,2,11)
    box(K,0,27,0,7,2,7)
    for x,h in [(-16,82),(16,63)]:
        if voxel:
            box(stone,x,16,13,12,h-12,12)
            box(hot,x,34,0,9,h-34,9)
            box(T,x,31,0,13,5,14)
            box(V,x,h-5,0,12,5,12)
            box(K,x,16,0,10,15,10)
            box(I,x,20,0,11,3,11)
        else:
            shaft(x,16,14,61,T,6)
            shaft(x,16,0,18,I,5)
            shaft(x,32,0,h-32,C,5)
            line(B,x,72,14,x*.3,81,14,4)
            for y in [39,57]:
                line(C,x,y,0,x,y,15,3)
            for i in range(3):
                box(C,x+(4-4*i)*(1 if x>0 else -1),8-i*2,-8,4,2,1)
    box(T,0,33,7,16,46,3)
    box(0x112832,0,35,5,13,43,2)
    box(-0x208c76,0,35,0,12,17,11)
    box(-0x69ed98,0,51,0,12,2,12)
    box(-0x82dbbe,-4,36,-6,1,15,1)
    for s in [-1,1]:
        box(M,7*s,35,-6,2,44,2)
        for y in [37,72]:
            box(G,7*s,y,-6,3,3,3)
    for i in range(7):
        box(W,-5,38+i*6,-7,2 if i%2 else 4,1,1)
    # A carved hourglass unites the worktop, keystone and firebox.
    glyph=['#######','.#...#.','..#.#..','...+...','..###..','.#####.','#######']
    box(T,0,77,1,17,5,16)
    box(stone,0,81,3,44,7,18)
    box(V,0,88,3,46,3,20)
    box(T,0,91,3,33,3,16)
    badge(0,87,-8,-0x75efa2,glyph)
    badge(0,8,-9,-0x75efa2,glyph)
    box(stone,16,32,-10,9,6,20)
    if voxel:
        stepdisk(K,16,37,-20,8,4)
        stepdisk(C,16,37,-21,6,2)
        box(K,16,33,-22,8,8,2)
        box(G,16,35,-24,4,4,3)
    else:gear(16,38,-21,7,G)
    rope(16,-19,20,31)
    box(G,16,17,-19,7,4,4)
    box(I,-16,18,-6,12,12,5)
    box(K,-16,19,-9,10,10,2)
    box(G,-16,22,-11,4,4,3)
    box(-0x70ed98,-16,26,-11,2,3,2)
    # Cool liquid travels across the same fixed header.
    box(T,39,64,1,59,7,9)
    box(V,39,71,1,59,2,10)
    for x in [14,39,63]:
        box(hot,x,63,1,4,11,12)
    if not voxel:
        for x in [23,30,47,54]:
            box(G,x,66,-4,3,1,1)
    box(K,64,0,6,46,4,32)
    box(hot,64,4,6,41,12,28)
    box(I,64,16,6,43,3,30)
    box(K,64,3,-9,18,12,4)
    box(H,64,4,-12,12,6,2)
    for x,h in [(60,3),(64,6),(68,2)]:
        box(L,x,5,-13,3,h,1)
    box(F,64,5,-14,6,2,1)
    if voxel:
        box(stone,64,19,0,28,4,19)
        box(C,64,23,0,20,9,16)
        box(T,64,32,0,18,3,16)
        box(T,64,61,0,16,4,16)
        for x in [47,81]:
            box(stone,x,3.8,1,8,15,20)
            box(T,x,18,1,8,4,18)
        # Squared worm tube, a full step at each corner.
        for i in range(3):
            y=35+9*i
            for x,z,w,d,dy in [(0,-6,15,3,0),(6,0,3,14,2),(0,6,15,3,4),(-6,0,3,14,6)]:
                box(C,64+x,y+dy,z,w,3.1,d)
    else:
        for x in [47,81]:
            stack(x,4,1,(B,7,11),(C,6,5),(G,5,1))
        stack(64,19,0,(B,14,3),(T,12,4),(G,11,2),(C,9,4),(T,9,2))
        pot(T,64,61,0,8,4)
        for i in range(36):
            def point(k):
                a=k*pi/6
                return 64+6*cos(a),34+k*.77,6*sin(a)
            line(C,*point(i),*point(i+1),2)
    for x in [56,72]: box(V,x,34,0,2,29,2)
    save()

def scene(design,version):
    global style,model
    style=version
    model=defaultdict(list)
    design()
    return model

def review(qa,process,native_chat_command,command,expect,capture):
    process("xdotool","key","Escape")
    expect(screen="InGame")
    native_chat_command("time set noon")
    process("xdotool","key","F1")
    count=0
    def shoot(design,version,phase,label,delay=.89):
        nonlocal count
        count+=1
        camera=[2.9,5.65,10.95,0,3.12,.64] if design==foundry else [-.7,4.38,8.8,1.96,2.9,0]
        command("foundry_study",number=count,camera=camera,phase=phase,parts=scene(design,version))
        expect(study=count)
        capture("workshop-"+label,delay)
    for i in range(4):
        shoot(still,i,20,"still-"+str(i),2.3 if not i else .88)
    for i in range(4):
        for t,name in [(2.5,"load"),(4.6,"carry"),(7.8,"pour")]:
            shoot(foundry,i,t,"forge-"+str(i)+"-"+name)
    for i in [1,2,3,0]:
        shoot(foundry,i,-1,"roll-"+str(i),.2)
        time.sleep(11.25)
    (qa/"result.json").write_text(json.dumps({"pass":True,"scope":"kiln bridge","shots":count}))
