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
    gear(s*38,48,-5,8)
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
pull(25,21,-14)
end("Cascade Works",23,15)

# 05. Massive frontal rotating kiln with open glowing throat.
plate(0,9,93,49)
for s in [-1,1]:
    line(D,s*20,36,0,s*39,7,0,13)
    gear(s*32,18,-15,10)
    shaft(s*28,8,21,55,K,7)
for c,r,z,d in [(D,32,-10,41),(B,34,-10,7),(I,35,21,5),(C,29,-13,4),(K,26,-15,3),(H,21,-16,2),(L,18,-17,2),(K,14,-18,2)]:
    disk(c,42*0,42,z,r,d)
for i in range(12):
    a=i*pi/6
    line(D,22*cos(a),42+22*sin(a),-17,33*cos(a),42+33*sin(a),-17,6)
    disk(G,29*cos(a),42+29*sin(a),-21,1.6,2)
chute(0,27,-18,0,25,-36,11)
bath(0,-36,39,22,h=10)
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

