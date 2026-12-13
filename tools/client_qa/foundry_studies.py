"""Static workshop studies, built in model pixels and photographed in Minecraft."""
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

def furnace(x,z,r=16,h=48,c=B,y=0):
    stack(x,y,z,(K,r+3,5),(I,r+1,3),(c,r,h-17),(D,r+1,4),(C,r+1,2),(K,r,3))
    for i in range(10):
        a=(i+.5)*pi/5
        line(D,x+r*cos(a),y+7,z+r*sin(a),x+r*cos(a),y+h-7,z+r*sin(a),2.6)
    pot(C,x,y+h*.59,z,r+1.3,2)
    pot(H,x,y+h,z,r-2,.5)
    for i in range(-2,3):
        box(L if i%2 else H,x+i*3,y+10,z-r-1,2,8-abs(i),2)
    box(K,x,y+7,z-r,18,3,6)
    box(I,x,y+18,z-r,17,2,5)
    box(K,x,y+h*.67,z-r,12,9,5)
    box(H,x,y+h*.67+2,z-r-3,8,4,2)
    for side in [-1,1]:
        for k in [7,h-6]:
            disk(G,x+side*7,y+k,z-r-2.2,1.25,3)
        box(C,x+side*6,y+h*.67,z-r-2,1.6,9,3)
    for k in [h-3,6]:
        pot(G,x,y+k,z,r+1.5,.8)

def rune(x,y,z,c=L,r=6):
    disk(K,x,y,z,r+2,2)
    arc(x,y,z-.3,r,1,G,45,405,4)
    line(c,x,y-r*.61,z-.7,x,y+r*.61,z-.7,1.4)
    line(c,x,y,z-.7,x+r*.42,y+r*.32,z-.7,1.3)

def end(name,angle=20,pitch=16):
    # Fit all corners in a 16:9 Minecraft camera with breathing space around the machine.
    pts=[]
    for op,col,*a in parts:
        if op<2:
            w=a[6]/2 if op else 0
            bounds=[(min(u,v)-w,max(u,v)+w) for u,v in zip(a,a[3:6])]
        else:
            x,t,lo,hi,r=a
            bounds=[(x-r,x+r),(t-r,t+r),(lo,hi)]
            if op==2: bounds[1],bounds[2]=bounds[2],bounds[1]
        pts.extend(product(*bounds))
    a,p=radians(angle),radians(pitch)
    right=(cos(a),0,-sin(a))
    up=(-sin(a)*sin(p),cos(p),-cos(a)*sin(p))
    front=(sin(a)*cos(p),sin(p),cos(a)*cos(p))
    def dot(t,u):return sum(v*w for v,w in zip(t,u))
    q=[tuple(dot((x,y,-z),u) for u in (right,up,front)) for x,y,z in pts]
    sx=tan(radians(24.5))*16/9*.87
    sy=tan(radians(24.5))*.81
    def fit(k,t):
        l=max(v[k]+v[2]*t for v in q)
        r=max(-v[k]+v[2]*t for v in q)
        return (l-r)/2,(l+r)/(2*t)
    x,dx=fit(0,sx)
    y,dy=fit(1,sy)
    dist=max(dx,dy)
    target=[(x*i+y*j)/16 for i,j in zip(right,up)]
    eye=[t+dist*f/16 for t,f in zip(target,front)]
    studies.append((name,eye+target,parts.copy()))
    parts.clear()

def review(qa, process, native_chat_command, command, expect, capture):
    process("xdotool","key","Escape")
    expect(screen="InGame")
    native_chat_command("time set noon")
    process("xdotool","key","F1")
    for i,(name,camera,prims) in enumerate(studies,1):
        command("foundry_study",number=i,camera=camera,parts=prims)
        expect(study=i)
        capture(f"workshop-study-{i:02d}",2.8 if i==1 else .69)
    (qa/"result.json").write_text(json.dumps({"pass":True,"studies":[s[0] for s in studies]}))


# 01. Cantilevered cable crane over an open mould.
plate(-38,2,39,46)
post(-38,3,67,8,19,T,G)
box(D,-3,72,3,96,8,12)
line(C,-38,92,3,39,77,3,4)
line(I,-38,92,3,-51,75,3,4)
box(K,-38,76,3,8,18,9)
line(B,-35,41,3,1,71,3,7)
gear(-38,42,-10,14,G,12)
gear(23,76,-4,8,C)
chain(-38,52,3,-38,85,3)
for s in [-1,1]:
    chain(23,72,2,23+s*18,43,2)
    disk(I,23+s*17,43,-2,4,9)
bowl(23,30,2,18,B)
chute(23,47,-9,23,44,-20)
bath(23,-11,49,39)
fall(23,44,-20,15,6)
pull(-28,34,-9,G,14)
pull(-48,34,-9,M,14)
end("The Wharf Crane",-23,13)

# 02. Rotating moulds collect a measured pour from a single fixed spout.
stack(0,0,-5,(K,48,5),(T,46,6),(G,46,1.8),(D,48,4))
pot(I,0,16,-5,40,2)
for i in range(10):
    a=i*pi/5+pi/10
    x,z=36*cos(a),36*sin(a)-5
    stack(x,18,z,(K,10,2),(C,9,3),(D,7,1),([Q,A,L,H,H,H,H,I,S,S][i],5.7,1))
    line(C,15*cos(a),18,15*sin(a)-5,x,18,z,2)
furnace(0,-5,16,44,B,17)
shaft(0,61,-5,19,K,9)
chute(0,49,-21,0,45,-41)
fall(0,45,-41,25)
gear(-24,17,-43,9,G)
pull(24,23,-40,M,12)
rune(0,9,-53)
end("Casting Carousel",24,25)

# 03. High arched archway suspending a bell above a crucible.
for s in [-1,1]:
    plate(s*38,3,24,42)
    post(s*38,3,40,8,17,D,G)
    line(I,s*38,31,3,s*45,7,-12,6)
    pull(s*38,36,-9,G if s==1 else M)
    gear(s*38,48,-10,8)
arc(0,39,3,38,12,D,0,180,12)
arc(0,39,-3,38,3,C,0,180,12)
arc(0,39,-4,34,1.5,G,0,180,12)
for i in range(9):
    a=i*pi/8
    disk(G,38*cos(a),39+38*sin(a),-5,1.9,2)
box(K,0,70,3,15,14,15)
rune(0,77,-6,A)
stack(0,39,3,(G,18,2),(B,17,4),(C,14,6),(C,11,6),(G,10,2),(K,6,12))
stack(0,0,-2,(K,26,6),(I,23,2))
bowl(0,8,-2,21,T)
for i in range(-2,3):
    box(B,i*4,47,-7.7+abs(i)*1.5,1.6,5,2)
pot(Y,0,45,3,14.3,1)
pot(G,0,54,3,11.8,1.4)
fall(0,40,2,28,6)
rune(0,12,-21)
end("Bellfoundry",-18,12)

# 04. A long downhill pour with a charcoal stack and quench pool.
furnace(-52,9,18,66)
shaft(-52,66,9,18,K,10)
for i in range(3):
    x=-32+i*29
    y=50-i*12
    post(x,0,y-3,0,12,T)
    chute(x-13,y,-1,x+16,y-4,-1,12)
    fall(x+16,y-4,-1,y-13)
    gear(x,y-10,-8,7,G)
bath(50,-3,32,35,h=12)
chute(-52,47,-9,-44,49,-1)
line(D,-53,38,-10,-42,44,-2,6)
pull(25,21,-14)
end("Cascade Works",23,15)

# 05. Massive frontal rotating kiln with open glowing throat.
plate(0,9,93,49)
for s in [-1,1]:
    line(D,s*20,36,0,s*39,7,0,13)
    gear(s*32,18,-15,10)
    shaft(s*28,8,21,55,K,7)
for c,r,z,d in [(D,32,-10,41),(B,34,-10,7),(I,35,21,5),(C,29,-13,4),(K,26,-15,3),(H,21,-16,2),(L,18,-17,2),(K,14,-18,2)]:
    disk(c,0,42,z,r,d)
for i in range(12):
    a=i*pi/6
    line(D,22*cos(a),42+22*sin(a),-17,33*cos(a),42+33*sin(a),-17,6)
    disk(G,29*cos(a),42+29*sin(a),-21,1.6,2)
chute(0,27,-18,0,25,-36,11)
bath(0,-36,39,22,h=10)
for i in range(9):
    a=i*pi*2/9
    line(B,13*cos(a),42+13*sin(a),-19,6*cos(a+.6),42+6*sin(a+.6),-19,3.5)
disk(H,0,42,-18.7,6,1)
disk(L,0,42,-19,4,1)
fall(0,25,-36,12,8)
pull(38,33,-10,M)
end("Sun Kiln",-29,11)

# 06. Long waterwheel powers a compact attached smelting house.
plate(-17,3,70,51)
furnace(-30,7,17,45,R,8)
shaft(-30,53,7,25,D,9)
post(24,9,36,w=14)
arc(24,33,1,29,5,T)
arc(24,33,-13,29,5,B)
arc(24,33,-16,29,2,G)
for i in range(16):
    a=i*pi/8
    x,y=24+29*cos(a),33+29*sin(a)
    line(C,x,y,-13,x,y,2,5)
    if i%2==0:line(B,24,33,-12,x,y,-12,4)
disk(K,24,33,-16,8,27)
disk(G,24,33,-18,6,4)
disk(T,24,33,-19,4,3)
bath(24,-7,65,27,h=6)
bath(-26,-29,38,23,h=10)
chute(-30,41,-10,-24,37,-29)
fall(-24,37,-29,12)
pull(-9,31,-14)
end("Millrace",20,15)


# 07. A single tall counterweighted drop press over a travelling die.
plate(0,0,81,51)
for s in [-1,1]:
    post(30*s,7,69,8,13,D,G)
    line(I,s*30,45,6,s*30,9,-15,5)
    box(C,s*22,13,5,4,52,6)
    box(K,s*22,45,5,7,10,9)
    gear(30*s,77,-2,11,T,12)
    box(B,s*30,67,8,16,12,19)
    chain(35*s,74,-3,35*s,45,-3)
    stack(35*s,27,-3,(G,6,2),(B,5,14),(G,6,2))
box(D,0,73,8,68,11,16)
box(G,0,81,8,72,2,18)
box(T,0,44,5,37,16,21)
box(C,0,39,5,31,5,21)
box(I,0,36,5,24,3,18)
box(I,0,60,7,11,15,10)
rune(0,52,-7,A)
for i in [-1,1]:
    box(K,i*11,8,-12,5,6,67)
    box(S,i*11,14,-12,3,2,67)
box(D,0,16,-1,37,7,31)
box(H,0,23,-1,22,2,19)
box(L,0,25,-1,17,1,13)
bath(0,-36,32,23,h=11)
pull(-30,31,-16)
end("Drop Forge",29,13)

# 08. Stepped firebrick smelter and twin flues.
for y,w,h,z,c in [(0,97,6,7,K),(6,89,14,7,R),(20,92,3,7,P),(23,77,15,7,R),(38,78,4,7,W),(42,62,8,7,B)]:
    box(c,0,y,z,w,h,w*.50)
    if c==R:
        for j in range(1,3):
            box(B,0,y+h*j/3,z,w+.4,1,w*.5+.4)
        for a in range(-2,3):
            box(B,a*14,y,z-w*.25,1,h,1)
for s in [-1,1]:
    shaft(18*s,50,7,28,B,9)
    post(36*s,-13,35,0,12,B,W)
    pull(36*s,29,-22)
box(K,0,6,-17,41,19,9)
arc(0,22,-19,18,8,W,0,180,9)
disk(K,0,21,-20,15,6)
disk(H,0,21,-21,11,3)
for i in range(-2,3):
    box(D,i*4.7,13,-22,2,19-abs(i)*1.4,3)
bath(0,-37,53,22,h=8)
chute(0,19,-21,0,16,-38)
fall(0,16,-38,10)
rune(0,45,-11)
end("Firebrick Kiln",-24,14)

# 09. Outboard ladle lifted from a long pit by a walking beam.
plate(-4,9,34,41)
post(-4,10,49,8,17,T)
line(D,-63,40,5,52,78,5,9)
line(C,-63,40,0,52,78,0,2)
gear(-4,59,-4,13)
for s in [-1,1]:
    chain(-53,43,5,-53+s*9,24,5)
    chain(43,75,5,43+s*17,43,5)
stack(-53,4,5,(K,14,3),(D,13,15),(G,14,3))
bowl(43,31,5,19,B)
bath(38,-10,49,34)
chute(43,49,-6,38,48,-22)
fall(38,48,-22,15)
pull(-4,35,-3)
end("Walking Beam",-22,12)

# 10. Three hearths between carved fang buttresses.
stack(0,0,1,(K,41,4),(I,38,4),(T,36,8),(G,35,2))
bowl(0,18,1,27,D)
for i in range(3):
    a=2*pi*i/3
    x,z=42*sin(a),42*cos(a)
    stack(x,0,z,(K,12,6),(T,10,25),(G,11,2),(D,10,16),(M,9,2))
    X,Z=29*sin(a),29*cos(a)
    line(T,x,49,z,X,74,Z,12)
    line(G,X,72,Z,X*.8,80,Z*.8,7)
    bowl(x,50,z,10,B)
    chute(x,58,z,x*.42,54,z*.42)
    fall(x*.42,54,z*.42,41,4)
    rune(x,36,z-11,A)
bath(0,-44,32,25,h=11)
chute(0,30,-24,0,29,-44)
fall(0,29,-44,13)
end("Three Fangs",12,19)

# 11. Horizontal insulated drum carried by rollers over the die.
plate(-6,1,105,49)
for x in [-39,19]:
    for z in [-12,14]:
        box(D,x,8,z,12,17,14)
        disk(I,x,23,z-7,8,14)
        disk(G,x,23,z-8,4,2)
for i in range(18):
    x=i*4-44
    t=abs(i-8.5)
    r=20 if t<6 else 17 if t<8 else 12
    if i in [3,14]: r=23
    for k in range(12):
        a=pi*k/6
        y,z=42+r*cos(a),r*sin(a)
        line((I if i in [3,14] else C if i in [2,4,13,15] else B),x,y,z,x+4.05,y,z,r*.54)
box(D,-10,40,0,72,23,23)
box(H,29,34,0,5,16,16)
gear(-39,23,-21,10)
shaft(-48,46,0,24,D,7)
bath(47,-6,39,30)
chute(30,40,0,47,39,-8)
fall(47,39,-8,15)
pull(16,29,-29,M)
end("Rotary Smelter",36,16)

# 12. Two columns and an inclined ore skip load the furnace.
plate(-21,10,52,42)
furnace(-21,10,19,48,D,8)
shaft(-30,56,14,22,B,7)
for z in [3,19]:
    line(I,59,3,z,-9,68,z,5)
    line(B,59,7,z,-9,72,z,2)
    post(18,z,37,0,8,T)
for i in range(12):
    line(K,56-5.5*i,6+5.25*i,2,56-5.5*i,6+5.25*i,20,3)
bowl(25,40,11,13,C)
gear(-3,67,0,8)
bath(-20,-29,43,24)
chute(-21,44,-8,-21,41,-28)
fall(-21,41,-28,15)
pull(17,31,-3)
end("Skip Hoist",22,18)

# 13. A shallow, low casting bed fed by channels cut like tree roots.
plate(0,0,107,80,h=5)
furnace(0,25,15,39,T,5)
for i in range(-2,3):
    x=i*19
    chute(i*4,30,11,x,20,-18,7)
    fall(x,20,-18,11,3.5)
    box(B,x,5,-25,16,5,28)
    box(G,x,10,-25,14,1,26)
    box(H,x,11,-25,10,1,24)
    box(L,x,12,-24,6,.4,21)
for s in [-1,1]:
    post(s*42,20,22,5,9,T)
    pull(s*42,25,12,M,11)
end("Root Channels",-19,29)

# 14. The counterflow screw turns inside a ribbed cooling tower.
stack(-10,0,5,(K,32,6),(V,30,9),(G,30,2),(D,27,6),(K,11,48),(D,27,5),(C,25,4))
for i in range(72):
    def pt(t):
        a=t*2*pi/24
        return (-10+19*cos(a),22+t*.68,5+19*sin(a))
    line(T,*pt(i),*pt(i+1),7)
    a,b,c=pt(i)
    d,e,f=pt(i+1)
    line(A,a,b+3.6,c,d,e+3.6,f,2)
for i in range(5):
    a=i*pi*2/5
    x,z=-10+26*cos(a),5+26*sin(a)
    line(C,x,20,z,x,74,z,4)
    pot(G,x,22,z,4,3)
bowl(-10,80,5,19,B)
bath(30,-20,36,29)
chute(10,24,-7,29,21,-19)
fall(29,21,-19,15)
gear(-11,15,-24,9,G)
end("Spiral Cooler",25,15)

# 15. Rock-cut furnace face with a heavy brow and pouring mouth.
plate(0,6,95,56)
box(D,0,8,8,67,53,34)
for s in [-1,1]:
    box(I,s*27,23,-11,15,34,14)
    box(K,s*14,35,-13,19,20,10)
    box(L,s*14,44,-19,13,4,3)
    line(C,s*5,48,-21,s*28,56,-21,6)
    line(P,s*22,34,-21,s*14,16,-22,8)
    post(s*36,15,63,8,14,T)
    line(G,s*28,58,6,s*48,76,6,10)
    line(W,s*48,74,6,s*49,88,6,6)
box(B,0,55,-5,62,9,24)
rune(0,61,-19,L,10)
box(K,0,23,-14,28,13,10)
box(S,0,36,-20,9,18,8)
box(H,0,25,-19,17,6,2)
chute(0,27,-19,0,26,-32,14)
fall(0,26,-32,14,9)
bath(0,-34,46,25,h=12)
end("The Gatekeeper",-19,13)

# 16. An enclosed mint on two rails with a hopper and a line of ingots.
plate(-9,5,89,50)
for x in [-38,14]:
    post(x,7,36,8,15,T)
    gear(x,41,-6,14,C,12)
    gear(x+10,24,-7,7,I)
box(B,-11,39,7,54,9,18)
stack(-11,47,7,(K,9,6),(C,12,4),(B,17,5),(C,21,8),(G,23,2),(H,20,1))
box(K,-11,16,3,29,17,19)
for i in range(5):
    box(L,-19+i*4,20,-7,2,7,2)
box(D,11,6,-24,92,10,21)
box(K,-11,0,-24,44,6,21)
for i in range(15):
    box(I,-31+i*6,16,-24,5.4,2,18)
    disk(K,-31+i*6,15,-36,2.6,2)
    if i%3==1: box([H,H,L,Y,S][i//3],-31+i*6,18,-24,12,4,7)
box(K,46,0,-24,13,6,20)
pull(-38,28,-12,G,13)
end("Ingot Mint",25,15)

# 17. Twin elevated ladles converge over a broad anvil.
for s in [-1,1]:
    x=s*38
    post(x,9,42,0,18,T if s>0 else B)
    bowl(x,42,9,19,I if s>0 else B,Q if s>0 else H)
    chute(x,58,0,s*5,44,-12,10,s>0)
    fall(s*5,44,-12,24,5,s>0)
    gear(x,34,-4,12,M if s>0 else G)
    pull(x,26,-8,M if s>0 else G,15)
    line(D,x-s*2,21,5,s*15,43,-9,6)
plate(0,-9,48,32)
box(D,0,8,-9,25,9,22)
box(I,0,17,-9,40,6,28)
box(C,0,23,-9,29,1,21)
rune(0,15,-25)
end("Confluence",-18,14)

# 18. Rail-borne crucible under a riveted travelling bridge.
for s in [-1,1]:
    x=54*s
    plate(x,4,24,48)
    post(x,4,60,8,13,T)
    line(I,x,8,-13,x,39,4,6)
    line(C,x,42,4,x-s*24,65,4,6)
    pull(x,34,-11,G if s==1 else M,13)
for y in [64,78]:
    box(D,0,y,4,126,4,11)
    box(C,0,y,4,127,1,12)
for i in range(10):
    x=-58+i*11.6
    line(B,x,67+i%2*12,4,x+11.6,79-i%2*12,4,4)
box(T,-12,58,4,36,7,15)
for s in [-1,1]:
    gear(-12+s*11,65,-5,7,G)
    chain(-12+s*11,57,4,-12+s*17,38,4)
bowl(-12,28,4,18,B)
chute(-12,44,-7,-12,40,-20)
fall(-12,40,-20,16)
bath(-12,-16,43,30,h=14)
for i in (-1,1):
    box(I,0,0,4+i*10,88,3,4)
stack(27,3,4,(K,13,5),(C,10,7),(L,8,1))
end("Casting Bridge",-24,13)


# 19. Travelling drum of five pouring cups. Left side loads, right side tips.
plate(-12,4,71,34,h=5)
for s in [-1,1]:
    line(D,-12,44,8,-12+25*s,8,8,10)
    box(C,-12+25*s,5,8,14,4,17)
arc(-12,45,4,32,6,D)
arc(-12,45,0,32,2,G)
for i in range(6):
    a=i*pi/3
    x,y=-12+32*cos(a),45+32*sin(a)
    line(C,-12,45,4,x,y,4,4)
    disk(I,x,y,-6,5,13)
    bowl(x,y-6,-12,9,T)
gear(-12,45,-5,11,G,10)
bath(40,-10,36,27)
chute(22,47,-12,40,43,-12)
fall(40,43,-12,15)
pull(-32,25,-4,M,13)
end("Ladle Wheel",-20,13)

# 20. White stone shrine with a suspended crucible beneath a patinated roof.
plate(0,0,89,53,0,6,P)
for s,t in product((-1,1),repeat=2):
    post(s*32,t*17,48,6,10,W,B)
    line(B,s*32,41,t*17,s*18,56,t*17,4)
for i,(w,d,h) in enumerate([(94,62,5),(79,50,5),(64,38,5),(47,28,5),(37,21,4)]):
    box(T,0,54+i*5,0,w,h,d)
    box(V,0,55+i*5,0,w-1,h-2,d-1)
    box(G,0,54+i*5,0,w+1,1,d+1)
for s in [-1,1]:
    chain(s*14,55,0,s*16,35,0)
    pull(s*32,38,-25)
bowl(0,24,0,18,B)
chute(0,40,-12,0,37,-23)
fall(0,37,-23,16)
bath(0,-23,32,25,y=6,h=8)
rune(0,61,-31,A,8)
end("The Pavilion",24,12)

# 21. A cracked obsidian geode with a furnace suspended at its heart.
stack(0,0,5,(K,39,6),(T,35,3),(G,32,2))
for i in range(11):
    a=radians(-23+22*i)
    x,z=36*cos(a),5+30*sin(a)
    y=37+sin(a)*33+7*cos(5*a)
    X,Z=x*.74,z*.74
    line(D,x,6,z,x*1.14,y*.55,z*1.15,14)
    line(K,x*1.14,y*.55,z*1.15,X,y,Z,13)
    line(T,x*.91,7,z*.89,X*.8,y-4,Z*.83,6)
    line(A,x*.78,12,z*.73,X*.73,y-8,Z*.73,2)
    pot(G,X,y-4,Z,5,4)
bowl(0,11,5,23,B)
for h,r,c in [(40,4,L),(44,7,H),(48,9,L),(52,7,L),(56,4,F)]:
    box(c,0,h,5,r*2,4,r*2)
fall(0,41,5,32,3)
bath(0,-34,33,22,h=9)
chute(0,27,-13,0,24,-33)
fall(0,24,-33,11)
end("Split Geode",-16,17)

# 22. Copper flash tank and a condenser above a separate fluted die.
stack(26,0,8,(K,21,6),(D,19,17),(G,19,2),(V,17,34),(B,18,4),(T,14,7),(C,10,3))
for i in range(8):
    a=pi*i/4
    line(I,26+17*cos(a),24,8+17*sin(a),26+17*cos(a),60,8+17*sin(a),3)
for i in range(4):
    arc(26,32+i*6,8,19,2.5,C,0,360,16,True)
for i in [-1,1]:
    z=8+5*i
    line(B,26,71,z,26,84,z,6)
    line(C,26,84,z,-26,84,z,6)
    line(B,-26,84,z,-26,62,z,6)
    for x in range(-24,27,12):box(G,x,80,z,2,8,8)
furnace(-26,8,17,63,T)
gear(26,17,-14,10,G)
bath(-21,-27,40,27,h=12)
chute(-26,45,-9,-21,42,-26)
fall(-21,42,-26,14)
pull(12,33,-11,M)
end("Copper Retort",21,16)

# 23. Smith's hearth under a broad angled exhaust hood.
plate(0,0,99,54)
box(B,0,8,6,72,15,35)
for s in [-1,1]:
    post(39*s,13,52,8,13,D)
    line(I,39*s,35,11,39*s,58,-18,5)
    pull(39*s,47,-16,C,21)
for i in range(7):
    box(C if i==0 else D,0,56+i*4,2,96-i*11,4,51-i*6)
    for s in [-1,1]:
        box(B,s*(32-i*4),56+i*4,3*i-23,4,4,4)
shaft(0,84,2,18,B,9)
for i in range(-3,4):
    box(K,i*9,12,-12,7,9,2)
    box(L,i*9,13,-13,3,6,1)
bowl(0,23,6,20,B)
bath(0,-32,46,24,h=9)
chute(0,38,-11,0,36,-31)
fall(0,36,-31,11)
end("Hearth and Hood",-25,11)

# 24. An under-slung pan hung between the jaws of a huge pair of tongs.
plate(0,8,96,40)
for s in [-1,1]:
    line(D,s*40,7,9,-s*19,85,9,10)
    line(G,s*40,7,3,-s*19,85,3,2)
    arc(s*20,87,9,9,5,B,0,360,10)
    line(C,s*20,33,7,s*21,30,-9,5)
    disk(G,s*20,31,-10,5,6)
    gear(s*35,16,-12,9,T)
gear(0,60,1,12,G)
bowl(0,20,-8,22,D)
chute(0,39,-22,0,37,-34)
bath(0,-36,42,26,h=11)
fall(0,37,-34,13)
end("Crucible Tongs",27,13)

# 25. Raised aqueduct for the quench water over a squat crucible furnace.
furnace(-37,1,21,50,B)
shaft(-37,50,1,23,D,10)
bath(9,-13,43,38,h=13)
chute(-30,36,-19,2,31,-15)
fall(2,31,-15,15)
post(51,5,52,w=18,c=T)
bowl(51,51,5,16,T,Q)
arc(24,26,5,26,8,I,0,180,12)
arc(24,26,.5,26,2,M,0,180,12)
post(-2,5,40,w=10,c=T)
chute(46,64,4,15,61,-6,10,True)
line(D,-2,38,5,-2,49,5,9)
line(T,-2,48,5,27,54,-2,6)
line(D,26,49,5,26,59,-3,8)
fall(15,61,-6,15,6,True)
gear(51,34,-8,12,C)
pull(51,27,-11,M,15)
pull(-43,32,-22)
end("Highwater Forge",23,16)
