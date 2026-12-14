"""In-game reconstruction studies. The old masonry is shared by both states of each scene."""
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


from collections import defaultdict
import time
J,U,E,N,O,X,Z,RED,FELT,ROOT,DUST=range(1,12)
materials={
    K:('polished_blackstone',0xb2aba7),D:('polished_deepslate',0xf3eee3),
    I:('polished_tuff',0xebe1ce),S:('chiseled_tuff_bricks',0xffffff),
    B:('stripped_dark_oak_log',0xe3cec3),C:('copper_block',0xffe1bf),
    G:('gold_block',0xe7ab66),Y:('sandstone_top',0xffffef),
    T:('dark_prismarine',0xe0fcff),V:('oxidized_copper',0xf4f8f5),
    M:('weathered_copper',0xf3fbff),R:('bricks',0xf1b9a5),
    W:('cut_sandstone',0xfff8e9),P:('tuff_bricks',0xfff6e8),
    J:('mossy_stone_bricks',0xb4c1ad),U:('spruce_planks',0xffdbad),
    E:('moss_block',0x9ab391),N:('mud_bricks',0xead4bb),
    O:('deepslate_bricks',0xd9cdcb),X:('cracked_deepslate_bricks',0xf5eee2),
    Z:('blue_terracotta',0xb2eaff),RED:('red_wool',0xf1baa0),
    FELT:('cyan_wool',0x7dc4ca),ROOT:('dark_oak_log',0xd9c6b4),
    12:('red_wool',0xa9796b),13:('yellow_wool',0xe9b480),
    DUST:('gravel',0xc4b7aa),
}

def save(group="stone"):
    for op,c,*a in parts:
        tex,tint=materials.get(c,("metal",c))
        model[group+"/"+tex].append([op,tint,*[round(i,3) for i in a]])
    parts.clear()

def vine(x,y,z,h=12):
    box(E,x,y-h,z,1.8,h,1.6)
    for i in range(0,h,4):
        box(E,x+(1 if i%8 else -1)*1.8,y-i-3,z-.4,3,3,2)

def green(x,y,z,w,d):
    box(E,x,y,z,w,2,d)
    for i in range(3):
        vine(x-w/3+i*3,y+1,z-d/2,5+(i*7)%13)

def step(c,x,y,z,r,d):
    for dy in range(-r,r,4):
        half=round((r*r-(dy+2)**2)**.5/2)*2
        box(c,x,y+dy,z+d/2,half*2,4,d)

def tile(x,y,z,symbol,c,scale=2):
    motifs=[
        ['..#..','.###.','##.##','.#.#.','.#.#.','..#..'],
        ['#####','.#.#.','..#..','.#.#.','#####'],
        ['..#..','.#.#.','#.#.#','.#.#.','..#..'],
        ['.###.','...#.','####.','#.#..','#.###']]
    shape=motifs[symbol]
    for i,row in enumerate(shape):
        for j,ch in enumerate(row):
            if ch=='#':box(c,x+(j-2)*scale,y-i*scale,z,scale,scale,1)

def rope(x,z,lo,hi,width=2):
    box(B,x,lo,z,width,hi-lo,width)
    for y in range(lo,hi-2,5):
        box(U,x,y,z,width+1,2,width+1)

def hook(x,y,z,c=G):
    box(K,x,y,z,7,6,5)
    box(C,x,y+1,z-3,4,4,3)
    rope(x,z-3,y-14,y)
    box(c,x,y-19,z-3,8,2,3)
    for s in [-1,1]:line(c,x+s*3,y-18,z-3,x,y-13,z-3,2)

def lamp(x,y,z):
    box(K,x,y,z,9,2,9)
    box(-0xff9628,x,y+2,z,6,7,6)
    box(-0xffed85,x,y+3,z,6.4,4,6.4)
    box(K,x,y+9,z,8,2,8)
    box(C,x,y+11,z,4,2,4)
    for i,j in product([-1,1],repeat=2):
        box(B,x+3*i,y+2,z+j*3,1,7,1)

def amphora(x,y,z,c,size=1):
    for col,r,h in [(N,4,2),(c,6,7),(c,5,2),(T,3,2),(c,4,2),(K,2,.2)]:
        pot(col,x,y,z,r*size,h*size)
        y+=h*size

def cloth(x,y,z,w,h,c,ink):
    box(B,x,y,z+1,w+6,2,3)
    box(c,x,y-h,z,w,h,2)
    for s in [-1,1]:
        box(ink,x+s*(w/2-1.5),y-h,z-1.3,1,h,1)
    box(ink,x,y-h+3,z-1.3,w,1,1)
    tile(x,y-h//2+4,z-1.5,2,ink)
    for i in range(0,w,4):
        box(c,x-w/2+i+1.5,y-h-3,z,3,3,1.8)

# Workshop comparisons. The spindle axis passes through (0,69,0).
def dial(x,y,z):
    disk(K,x,y,z,10,5)
    disk(C,x,y,z-1,8,2)
    disk(B,x,y,z-2,6,2)
    for i in range(4):
        a=pi*i/4
        line(G,x-7*cos(a),y-7*sin(a),z-3,x+7*cos(a),y+7*sin(a),z-3,1.6)
    disk(K,x,y,z-5,3,3)

def hour(i):
    global model
    model=defaultdict(list)
    slab=[D,O,P][i]
    band=[G,C,V][i]
    gem=[-0xffaf23,-0x47ebc0,-0x79ceff][i]
    stone=[I,B,I][i]
    # Two independent piers with a raised operator's ledge.
    box(slab,0,0,3,145,6,47)
    box(stone,0,6,2,141,4,43)
    box(K,0,9,2,134,2,39)
    for s in [-1,1]:
        x=s*(61 if i!=1 else 38)
        box(slab,x,0,0,25,13,43)
        box(stone,x,13,0,24,5,36)
        box(band,x,18,0,20,2,30)
        if i==0:
            box(O,x,20,0,15,82,26)
            box(D,x,22,-11,11,70,8)
            box(K,x,29,-16,7,55,4)
            box(G,x,33,-18,2,46,2)
            for y in [27,78]:
                box(I,x,y,-16,11,10,6)
                box(C,x,y+2,-20,6,6,2)
            for k in range(4):
                box(I,x-s*k*6,95+k*6,0,22,9,27)
                box(D,x-s*k*6,94+k*6,-14,19,7,4)
            box(D,x,99,0,18,24,25)
            box(I,x,123,0,20,5,27)
            box(O,x,128,0,14,6,22)
            line(D,x,18,15,x,73,31,8)
        if i==1:
            box(B,x,20,0,12,59,15)
            for y in [24,52,74]:box(C,x,y,0,14,3,17)
            line(B,x,16,-26,x,61,0,7)
            line(B,x,16,25,x,61,0,7)
            box(K,x,61,0,17,16,19)
            box(C,x,64,-10,10,10,3)
            line(K,0,69,0,x+12*s,69,0,6)
            for k in range(4):
                pot([D,I,C,T][k],s*61,10+4*k,1,11-k,4)
            if s==1:hook(x,54,-15)
            else:lamp(x,78,0)
        if i==2:
            box(P,x,20,6,15,46,22)
            box(S,x,46,-5,14,14,4)
            for k in range(5):
                box(T,x+s*k*3,63+k*6,6,19,8,23)
                box(V,x+s*k*3,65+k*6,-6,19,6,4)
            box(M,x+s*12,93,6,25,4,25)
            box(I,x+s*13,97,6,15,8,16)
            lamp(x+s*13,105,6)
            line(C,x,66,11,x-s*29,101,21,6)
            box(D,x,29,-10,16,15,13)
            box(K,x,30,-17,12,12,5)
            tile(x,40,-20,2,gem,2)
    if i!=1:
        # An axle turns in a bearing behind the glass. Front swing stays clear of both jambs.
        box(slab,0,10,24,23,73,10)
        box(stone,0,53,23,35,32,12)
        disk(C,0,69,14,15,10)
        disk(K,0,69,4,7,14)
    if i==0:
        box(O,0,121,0,100,6,24)
        box(G,0,126,0,100,2,25)
        box(D,0,128,0,88,5,24)
        box(I,0,133,0,55,5,22)
        box(K,0,120,-14,22,19,7)
        tile(0,132,-18,1,gem,3)
        hook(59,55,-21)
    if i==2:
        # Restored gear arc behind the hourglass.
        for k in range(32):
            a,b=[j*pi/16 for j in (k,k+1)]
            line(V,47*cos(a),69+47*sin(a),22,47*cos(b),69+47*sin(b),22,6)
            if k%2==0:box(G,47*cos(a),67+47*sin(a),17,4,4,6)
        dial(61,68,-16)
    if i==0:
        # Terminal nozzle under the glass. The altar is clear of the disc swept by the cap.
        box(K,0,13,-12,15,5,32)
        box(C,0,18,-15,12,2,34)
        box(G,0,20,-18,7,2,29)
    # The donor burns in the left cup. The target is seated on an anvil, in the axle, or on a side dais.
    dx=[-53,-60,-60][i]
    dz=[-30,-16,-26][i]
    stack(dx,0,dz,(slab,15,6),(stone,13,8),(K,12,3),(C,14,4),(K,11,2),(H,9,1))
    for s in [-1,1]:box(C,dx+s*11,20,dz,4,8,4)
    tx=[0,0,57][i]
    tz=[-30,-53,-26][i]
    if i!=1:
        box(slab,tx,0,tz,36,14,30)
        box(stone,tx,14,tz,21,4,16)
        box(K,tx,18,tz,27,4,19)
        box(band,tx,21,tz,31,2,20)
        box(K,tx,22,tz,25,2,17)
        box(C,tx,6,tz-16,13,8,2)
        tile(tx,13,tz-18,1,K,1.6)
    else:
        # A cradle on the near side of the spindle.
        box(D,0,0,-34,38,13,59)
        box(C,0,13,-53,33,3,24)
        box(K,0,16,-53,28,4,22)
        for s in [-1,1]:
            box(B,12*s,20,-53,4,28,5)
            box(C,12*s,45,-53,6,4,7)
        box(K,0,48,-53,30,5,12)
        box(C,0,52,-53,26,2,14)
        tz=-53
    if i==2:
        box(T,27,18,-18,57,5,10)
        box(T,0,16,-10,12,5,24)
        for x in [5,26,44]:box(G,x,18,-18,3,5,12)
        for s in [-1,1]:box(C,27,23,-18+s*4,57,3,2)
        box(V,0,12,-7,18,12,27)
    save()
    # Pickaxe component silhouettes. Hot copper donor and cool iron target.
    for x,y,z,c,group in [(dx,25,dz,C,"donor"),(tx,54 if i==1 else 24,tz,I,"piece")]:
        box(K,x,y,z,11,5,6)
        box(c,x,y+3,z,18,4,7)
        box(Y,x,y+6,z,13,1,7)
        for s in [-1,1]:
            box(c,x+s*9,y+1,z,4,4,6)
            box(c,x+s*11,y,z,3,3,5)
        box(G,x,y+2,z-4,4,4,2)
        save(group)
    if i==1:
        dial(43,69,-14)
        save("crank")
    # The two bulbs are hollow. Thin stepped highlights describe the glass around the moving grains.
    for s in [-1,1]:
        for k in range(8):
            r=[5,8,12,16,19,20,20,18][k]
            y=69+s*(4*k+4)-2
            for sign in [-1,1]:
                box(M,sign*r,y,0,2,4.1,12)
                box(T,sign*(r-1),y,5,3,4,5)
                if r>=8:
                    box(-0xb5eeea,sign*(r-2),y,-7,1.5,4,2)
                    box(V,sign*(r-4),y,-10,2,4,4)
                    if i==1:
                        box(-0xb5eeea,sign*(r-2),y,7,1.5,4,2)
                        box(V,sign*(r-4),y,10,2,4,4)
            if i!=1:box(T,0,y,10,r*2-3,4,3)
        for off,w,h,c in [(33,38,3,T),(36,46,4,stone),(40,47,2,band),(42,39,2,K)]:
            box(c,0,69+(off if s>0 else -off-h),0,w,h,30)
        for x in [-17,17]:box(band,x,69+38*s-3,-15,4,6,4)
        box(K,0,69+38*s-3,-16,12,6,3)
        box(gem if s<0 else C,0,69+38*s-1,-18,7,2,1)
    for s in [-1,1]:
        box(band,24*s,29,0,2,80,4)
        box(K,24*s,62,0,4,14,6)
    box(C,0,66,0,16,6,16)
    box(G,0,68,-9,15,2,3)
    save("glass")
    return model

def review(qa,process,native_chat_command,command,expect,capture):
    process("xdotool","key","Escape")
    expect(screen="InGame")
    native_chat_command("time set 11400")
    process("xdotool","key","F1")
    count=0
    def shoot(i,t,tag):
        nonlocal count
        count+=1
        cam=[[2.3,5.35,11.5,0,4.25,0],[-5.2,5.78,10.8,0,3.65,0],[2.45,5.4,10.7,0,3.77,0]][i]
        command("foundry_study",number=count+100*i,camera=cam,phase=t,still=True,parts=hour(i))
        expect(study=count+100*i)
        capture('workshop-'+tag,1.7 if count==1 else .78)
    shoot(0,0,'warmup')
    for i in range(3):
        for t,tag in [(.12,'start'),(1.8,'charge'),(3.02,'turn'),(5.1,'fall'),(8.03,'imbue')]:shoot(i,t,str(i)+'-'+tag)
    for i in range(3):
        shoot(i,-1,'roll-'+str(i))
        time.sleep(10.5)
    (qa/'result.json').write_text(json.dumps({'pass':True,'shots':count}))
