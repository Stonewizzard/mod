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

def debris(x,z,w,c):
    for i in range(9):
        u=x+((i*47)%w)-w/2
        v=z+((i*7)%18)-9
        size=(i*13)%8+3
        box(c if i%3 else DUST,u,0,v,size,size*.53,size)
    box(c,x,0,z,14,8,11)
    box(c,x-2,8,z,8,4,9)

def brazier(x,y,z):
    stack(x,y,z,(K,6,3),(B,8,3),(G,9,1),(H,7,1))
    for i in range(-2,3):
        h=[4,11,8,14,5][i+2]
        box(H,x+i*2,y+8,z,3,h,6)
        box(L,x+i*2,y+8,z-2.3,2,h*.7,3)
        box(F,x+i*2,y+8,z-3,2,h*.28,2)

def column(x,z,h,wide=16):
    base=[O,W,J][site]
    stone=[D,Y,P][site]
    cap=[I,Z,E][site]
    box(base,x,0,z,wide+8,6,wide+8)
    box(stone,x,6,z,wide+4,5,wide+4)
    box(base,x,11,z,wide,h-11,wide)
    box(cap,x,12,z,wide+1,3,wide+1)
    if h>36:
        for i in [-1,1]:
            box(stone,x+i*(wide/2-2),17,z-wide/2,3,h-19,2)
    if h>=60:
        box(cap,x,h-8,z,wide+2,4,wide+2)
        box(stone,x,h-4,z,wide+8,6,wide+8)
    else:
        box(base,x-3,h,z,wide-7,5,wide-4)
        box(stone,x-5,h+5,z,wide-11,3,wide-7)

def oldwall(x,y,z,w,h,c):
    box(c,x,y,z,w,h,16)
    for i in range(3):
        box(c,x-w/2+6+i*10,y+h,z,11,15-5*i,15)

def hoops(x,z,y):
    for j in [0,3,6]:box(U,x,y+j,z,12,2,12)

def forest_trunk(x,z):
    # Split roots surround the old stonework. The new timber is lashed to the fork.
    for k in [-1,1]:
        line(ROOT,x,39,z,x+k*14,89,z+4,13)
        line(B,x+k*14,86,z+4,x+k*25,98,z,6)
        line(ROOT,x,29,z,x+k*19,6,z-13,9)
        line(ROOT,x+k*19,6,z-13,x+k*27,2,z-18,5)
    box(ROOT,x,0,z,19,55,20)
    for i,(dx,dy,r) in enumerate([(-24,94,20),(22,91,22),(-4,99,27),(7,87,25)]):
        box(E,x+dx,dy,z,r,12,r)
        box(E,x+dx-2,dy+12,z,r-7,4,r-6)
        vine(x+dx,dy,z-r/2,14+i*3)

def beast(x,z,still=False):
    # Massive recessed sockets, a stepped brow, two stone tusks and an opening in the jaw.
    box(O,x,0,z+19,57,67,35)
    box(X,x,67,z+18,46,13,32)
    box(D,x-8,80,z+20,34,6,26)
    box(I,x-14,86,z+20,19,6,24)
    for s in [-1,1]:
        box(X,x+s*28,0,z+14,15,48,33)
        box(D,x+s*29,44,z+8,13,25,26)
        box(S,x+s*29,42,z-4,13,14,4)
        box(K,x+s*13,53,z,18,12,7)
        box(G,x+s*13,56,z-4,13,4,2)
        box(I,x+s*16,62,z-3,21,6,8)
        box(D,x+s*9,59,z-5,13,5,8)
        box(I,x+s*21,67,z-1,17,5,8)
        box(D,x+s*20,37,z,9,15,9)
        box(I,x+s*19,33,z-5,6,13,6)
        box(I,x+s*17,29,z-6,4,6,5)
        box(O,x+s*25,70,z+8,10,8 if s>0 else 14,14)
        if restored:
            box(-0x96ffd1 if still else L,x+s*13,55,z-5.1,15,4,1)
            box(-0xe7ffba if still else F,x+s*11,55,z-5.8,4,4,1)
    box(I,x,49,z-6,8,15,10)
    box(D,x,46,z-7,16,6,11)
    box(K,x,35,z,27,11,5)
    box(D,x,32,z-2,30,4,10)
    box(K,x,36,z-4,23,9,4)
    box(K,x,67,z-2,15,13,6)
    tile(x,78,z-6,1 if still else 0,G if not restored else (-0x59ffc4 if still else L))
    green(x-16,92,z+19,16,23)
    green(x+26,78,z+9,10,15)

def court_kiln():
    x=-53
    for i,(w,h,c) in enumerate([(72,14,W),(64,14,Y),(62,28,W),(56,8,Y),(52,5,Z),(44,9,W),(34,8,Y),(20,6,W)]):
        y=[0,14,28,56,64,69,78,86][i]
        box(c,x,y,21,w,h,w*.68)
    for s in [-1,1]:
        box(Z,x+25*s,13,-1.4,6,42,5.3)
        for y in [17,33,49]:tile(x+25*s,y,-4.55,2,Y,1)
        box(W,x+29*s,24,.5,6,27,7)
    # Flared arch inset with revolving sunstone.
    step(Z,x,44,-3,24,4)
    step(Y,x,44,-6,20,4)
    step(K,x,44,-7,16,3)
    if restored:
        step(H,x,44,-8,12,2)
        for dx in [-9,-4,4,9]:box(K,x+dx,34,-10,2,20,3)
    box(W,x,70,-12,13,12,27)
    step(Z,x,77,-32,12,9)
    save()
    if restored:
        step(G,x,77,-34,8,3)
        for i in range(8):
            a=i*pi/4
            line(Y,x+6*cos(a),77+6*sin(a),-35,x+10*cos(a),77+10*sin(a),-35,2)
        step(F,x,77,-36,4,2)
        save('sun')

def hearth():
    for w,h,y,c in [(62,6,0,P),(59,21,6,J),(55,4,27,I),(52,17,31,N),(48,10,48,R),(41,7,58,N),(29,5,65,R),(18,18,70,N)]:
        box(c,-53,y,15,w,h,w*.75)
    box(K,-53,32,-5,30,18,6)
    for s in [-1,1]:
        box(O,-53+s*17,30,-7,5,15,7)
        for j in range(3):box(O,-53+s*(14-j*4),45+j*3,-7,6,4,7)
    box(O,-53,54,-7,8,4,7)
    green(-67,58,11,15,22)
    if restored:
        box(H,-53,33,-9,27,9,4)
        for x in [-63,-58,-53,-48,-43]:box(L,x,35,-11,4,8+int(x%6),2)
        box(I,-53,87,16,22,6,19)
        tile(-53,65,-6,3,Y)
    forest_trunk(-85,9)


def span():
    if site==0:
        # The broken shoulder has been rebuilt as a balcony for the windlass.
        column(80,-20,45,22)
        oldwall(60,0,10,45,23,X)
        if restored:
            box(D,80,43,-20,22,9,25)
            box(B,80,52,-20,12,39,12)
            box(B,-53,80,-8,11,16,36)
            for x in [-73,-33]:
                box(I,x,69,-4,9,9,19)
                line(B,x,74,-8,x,86,-21,6)
                box(C,x,71,-14,4,5,3)
            box(B,13,84,-21,158,12,13)
            box(U,15,95,-21,160,3,14)
            for x in [-55,-50,77,82]:
                box(C,x,83,-21,3,16,16)
            hoops(80,-20,58)
            line(B,78,64,-21,59,86,-21,8)
            line(B,80,65,-20,80,39,7,7)

            hook(80,37,-34)

    if site==1:
        column(82,-21,83,18)
        box(W,-55,84,-9,18,8,36)
        box(Y,-55,91,-18,23,6.5,18)
        for x in [-69,-37]:
            box(W,x,69,-2,9,15,14)
            for i in range(3):
                box(Y,x,69+i*5,-10-i*5,10,6,9)
        box(Z,-53,80,-21,40,5,16.7)
        for s,x in [(1,-53),(-1,82)]:
            box(W,x,85,-21,25,10,15.6)
            for i in range(3):box(Y,x+s*(9+i*5),76+i*4,-21,9,10,15)
            box(Z,x,95,-21,23,3.3,16.4)
        if not restored:
            box(W,-27,86,-22,13,6,14)
            box(Y,57,86,-22,11,7,15)
            box(Z,59,88,-30,11,3,1)
        if restored:
            box(W,14,86,-21,118,9,13)
            box(Y,14,95,-21,123,3,16)
            box(Z,14,89,-28.8,116,3,2)
            for x in [-31,59]:
                box(C,x,85,-21,6,14,17)
                box(G,x,90,-30,3,3,2)
            cloth(82,78,-32,16,34,Z,Y)
            hook(82,37,-34)
            amphora(-77,0,-19,Z,1.3)
            amphora(-65,0,-23,N,.85)
    if site==2:
        column(82,-21,29,20)
        green(81,33,-21,13,23)
        if restored:
            for x,z,y in [(82,-21,29),(-78,-21,0),(82,21,0)]:
                box(B,x,y,z,10,89-y,11)
                hoops(x,z,57)
            box(U,3,84,-21,181,10,12)
            box(B,1,88,-21,187,5,13)
            for x,s in [(-78,1),(82,-1)]:
                line(B,x,61,-21,x+20*s,86,-21,7)
                box(C,x,84,-21,4,11,15)
            # Mended canvas shades the work bench and the water supply.
            for x in range(-33,91,11):
                c=RED if x<33 or x>=55 else 12
                line(c,x,93,-29,x,107,24,11.2)
                box(c,x,85+x%4,-29,11,9,2)
                box(Y,x,86+x%4,-30.3,11,2,1)
            for x in [-29,76]:
                cloth(x,91,-32,12,18,RED,13)
            box(B,27,100,24,131,7,8)
            box(B,-30,49,25,7,53,8)
            line(U,82,87,22,81,101,24,8)
            hook(82,42,-29)
            lamp(82,32,-22)
            for x in [-7,63]:
                rope(x,-25,67,87)
                lamp(x,56,-25)

def trolley():
    box(K,0,78,-21,29,7,16)
    box(B,0,80,-29,27,11,5)
    box(U,0,78,-31,26,3,4)
    for x in [-10,10]:
        box(C,x,78,-32,4,12,3)
    box(T,0,80,-33,11,11,3)
    tile(0,89,-35,2,G)
    save("trolley")
    for s in [-1,1]:
        rope(s*10,-21,53,79,2)
        line(K,s*10,53,-21,0,47,-36,2.4)
        line(K,s*10,53,-21,0,47,-6,2.4)
        box(K,0,23,-21+s*15,2,25,2)
        disk(G,0,23,-22+s*16,3,3)
    save("hoist")
    # Hollow ceramic crucible in a wrought cage.
    c=[D,N,R][site]
    box(K,0,-9,-21,19,4,18)
    for i in [-1,1]:
        box(c,0,-6,-21+i*10,26,12,4)
        box(K,0,4,-21+i*10,28,4,5)
        box(c,i*11,-6,-21,4,12,18)
        box(K,i*12,4,-21,4,4,19)
    for x in [-8,8]:box(K,x,-6,-33,3,14,2)
    box(C,14,5,-21,6,3,8)
    save("bucket")
    box(H,0,5,-21,19,2,18)
    box(L,2,7,-23,9,.5,3)
    save("charge")
    box(H,14,8,-21,6,1,6)
    save("cast")

def forge():
    c=[D,W,P][site]
    edged=[I,Y,J][site]
    box(K,-53,.2,11,79,5,55)
    if site==0:
        beast(-53,0)
        if restored:
            for s in [-1,1]:
                box(D,-53+s*32,0,-13,15,18,19)
                brazier(-53+s*32,18,-13)
    elif site==1: court_kiln()
    else: hearth()
    span()
    box(c,52,0,-21,44,12,37)
    box(edged,52,12,-21,46,3,39)
    box(K,52,15,-21,39,.4,32)
    box(c,52,0,-45,30,6,11)
    box(I,52,6,-45,26,2,10)
    for x in range(-28,33,12):
        box(c,x,0,-20,11,2,30)
    if not restored:
        debris(10,-21,43,c)
        debris(-36,-19,27,edged)
        debris(62,-13,31,DUST)
        box(D,-29,0,-26,8,6,21)
        green(43,15,-21,11,31)
        save()
        return
    box(Q,52,15.5,-21,39,.7,31)
    box(K,54,16,-21,18,1,14)
    box(I,54,17,-21,16,1,12)
    for i in [-1,1]:
        box(A,53+14*i,16.2,-20+6*i,6,.4,2)
        box(V,52+16*i,5,-40,4,10,2)
        box(C,52+16*i,14,-39,5,2,5)
    for s in [-1,1]:
        box(K,4,2.1,-21+s*11,65,2,3)
        box(B,4,4,-21+s*11,67,2,4)
    line(K,-53,38,-4,-26,35,-21,10)
    for s in (-1,1):line(C,-53+s*3,44,-4+s*4,-26+s*3,40,-21+s*4,3)
    box(K,-26,35,-21,12,5,10)
    save()
    line(H,-53,42,-4,-26,38,-21,6)
    line(L,-53,45,-4,-26,41,-21,3)
    save("feed")
    trolley()

def clockwall():
    if site==0:
        # The altar stands against an older guardian. Keep its eyes clear above the sight glass.
        box(X,-26,0,28,68,25,33)
        save()
        beast(-26,13,True)
        for row in parts:
            assert row[0] == 0
            row[3]+=25
            row[6]+=25
        box(D,-26,25,10,31,14,11)
        for side in [-1,1]:
            box(I,-26+side*13,28,1,5,41,13)
            box(S,-26+side*13,42,-6,6,12,3)
        # Two open hands flanking the column.
        for s in [-1,1]:
            x=-26+s*24
            box(D,x,0,0,15,15,25)
            box(I,x,14,-5,17,4,19)
            for i in range(3):
                box(I,x+s*(6-i*5),18,-10,4,9-i*2,7)
            if restored:
                if s==-1:brazier(x,18,-4)
                else:lamp(x,18,-4)
    elif site==1:
        oldwall(-26,0,21,53,60,W)
        for s in [-1,1]:
            x=-26+21*s
            column(x,4,72,14)
            box(W,x,73,4,18,9,18)
            for k in range(3):
                box(Y,x-s*(6+k*5),76+k*5,3,9,7,17)
            box(Z,x,80,3,18,3,20)
            if restored:cloth(x,61,-5,13,25,Z,Y)
        box(W,-26,85,4,20,9,19)
        box(Y,-26,94,4,27,3,21)
        tile(-26,95,-6,1,Z)
        box(Z,-26,27,11,23,50,6)
    else:
        oldwall(-31,0,23,43,51,J)
        forest_trunk(-53,15)
        green(-25,52,21,14,15)
        box(ROOT,-23,67,12,47,10,14)
        if restored:
            box(B,-6,10,4,8,71,9)
            box(U,-30,78,1,58,7,15)
            for i in range(6):
                x=-54+10*i
                line(RED,x,86,-10,x,96,23,10)
                box(RED,x,79+i%3,-10,10,9,2)
                box(Y,x,81+i%3,-11,10,2,1)
            rope(-46,-8,57,80)
            lamp(-46,45,-8)
            box(B,-47,15,-4,19,5,17)
            amphora(-48,20,-5,N)
            vine(-47,39,-8,14)
            box(B,-26,62,4,44,7,8)
            for x in [-39,-13]:
                box(U,x,25,2,4,42,6)
                line(B,x,26,-5,x,14,8,5)
            for i in range(3):
                x=-55+i*5
                rope(x,-7,59+i*4,81)
                vine(x,64+i*4,-8,11-i*2)

# Alternate supports for the same glass, pressure valve, condenser and offset hearth.
def frame():
    if site==2:
        clockwall()
        return
    if site==3:
        # Joiner's frame. Anchored posts with scarf braces, lantern and a shelf of vessels.
        for x in [-46,-6]:
            box(D,x,12,4,14,9,17)
            box(B,x,21,4,9,61,10)
            for y in [20,69]:box(C,x,y,4,11,4,12)
            box(K,x,23,4,10,3,11)
            line(U,x,44,6,x,12,21,5)
            line(B,x,57,5,x+(-12 if x==-6 else 12),78,5,6)
        box(B,-26,76,4,60,8,15)
        box(U,-26,84,4,61,3,15)
        for x in [-46,-6]:
            box(K,x,76,4,6,11,17)
            box(G,x,79,-5,3,3,2)
        line(B,-45,72,-3,-55,72,-10,4)
        rope(-54,-10,57,72)
        lamp(-54,45,-10)
        return
    if site==4:
        # Deep lintel of a dwarf hall. Cut-back shoulders open around the glass.
        box(O,-26,12,19,52,65,10)
        box(K,-26,20,12,22,53,8)
        for s in [-1,1]:
            x=-26+s*21
            box(D,x,12,1,17,9,22)
            box(I,x,21,1,15,5,20)
            box(O,x,26,2,12,37,15)
            box(K,x,28,-6,8,33,3)
            box(C,x,30,-8,2,28,2)
            box(G,x,34,-9,4,4,2)
            box(I,x,60,1,15,6,18)
            box(D,x,66,1,18,11,22)
            box(S,x,65,-10,13,12,3)
            line(I,x+s*3,56,-5,x+s*13,74,-5,6)
            line(D,x+s*2,35,1,x+s*9,12,1,9)
        box(K,-26,77,1,68,5,24)
        box(C,-26,82,1,69,2,25)
        box(D,-26,84,1,64,7,23)
        box(I,-26,91,1,49,4,21)
        box(K,-26,95,1,32,4,21)
        box(O,-26,99,1,20,5,20)
        for s in [-1,1]:
            for i in range(3):
                box(G,-26+s*(13+4*i),85,-11,3,10-3*i,2)
        box(K,-26,76,-11,19,21,6)
        tile(-26,92,-15,1,-0xffca60,3)
        return
    # The copper hood is open beneath its rolled edge to leave room for the channel.
    for x in [-46,-6]:
        box(I,x,12,4,16,8,21)
        box(P,x,20,4,12,51,16)
        box(S,x,26,-5,11,11,4)
        box(S,x,52,-5,11,11,4)
        for y in [21,65]:box(T,x,y,4,14,5,19)
        line(C,x,56,-4,x,78,-19,4)
    box(O,-26,72,2,61,5,30)
    for i,(col,w,h) in enumerate([(T,68,41),(V,62,36),(M,49,29),(V,35,21),(T,24,17)]):
        box(col,-26,77+4*i,2,w,5,h)
    box(C,-26,76,2,70,3,43)
    for x in [-51,-1]:
        box(C,x,72,-18,5,9,6)
        rope(x,-18,63,75)
        lamp(x,51,-18)
    box(O,-26,97,3,17,10,14)
    box(C,-26,106,3,20,3,16)
    box(K,-26,109,3,14,1,10)

def link():
    if site==3:
        box(B,9,64,4,75,7,8)
        line(U,-6,43,3,18,66,4,5)
        amphora(15,0,-12,N,1.25)
        lamp(56,10,1)
    if site==4:
        box(D,9,64,5,69,6,12)
        line(I,-3,47,4,16,66,4,7)
        stack(37,19,2,(K,16,5),(I,15,4),(C,14,2),(D,13,4))
        for s in [-1,1]:
            box(O,37+11*s,35,3,5,28,8)
            for y in [34,61]:box(G,37+11*s,y,3,6,4,9)
        for x in [20,54]:
            box(D,x,10,2,7,13,21)
            box(I,x,23,2,8,4,19)
            box(C,x,14,-9,4,6,3)
        for x in [32,37,42]:box(K,x,6,-20,1.5,10,1)
        box(K,37,16,-18,21,4,5)
    if site==5:
        box(T,9,64,4,73,6,10)
        for x in [-1,4,8]:
            box(I,x,55+x,5,8,66-(55+x),9)
        pot(V,37,31,0,14,4)
        pot(V,37,62,0,13,4)
        pot(M,37,66,0,11,4)
        box(T,37,17,-16,21,4,6)
        amphora(17,0,-12,V)
        amphora(55,0,-14,C,.7)
    hook(-6,45,-9)

def still():
    c=J
    trim=[I,Z,B,B,D,T][site]
    # Recovered altar and a separate clay-lined fire pit.
    box(c,-26,0,1,58,9,46)
    box(trim,-26,9,1,60,3,46)
    box(K,-26,12,0,19,.6,19)
    frame()
    box(c,37,0,3,42,6,36)

    if not restored:
        debris(39,-4,32,N)
        debris(-22,-9,28,c)
        green(-18,12,-6,17,18)
        box(M,-25,14,-5,12,3,11)
        save()
        return
    # Strapped replacement glass, calibrated by hand.
    box(K,-26,31,6,18,39,3)
    for x in [-35,-17]:
        box(T,x,31,0,2,37,14)
        box(M,x,31,-7,2,37,2)
        for y in [35,62]:box(C,x,y,-7,3,3,4)
    for i in range(7):
        box(Y,-33,37+i*4,-8,4 if i%2==0 else 2,1,1)
    if site==0:
        box(D,-26,27,0,29,6,19)
        for x in [-39,-13]:
            box(C,x,28,-10,3,5,2)
    elif site==1:
        for y in [30,65]:
            box(Z,-26,y,0,26,5,19.4)
            box(G,-26,y+2,-10,26,2,2)
        for x in [-36,-16]:
            box(Y,x,35,0,4,30,16)
            for y in [36,60]:
                box(Z,x,y,-8.3,5,3,2)
    else:
        for y in [34,57]:
            box(C,-26,y,0,24,2,19)
            box(K if site==4 else V if site==5 else U,-26,y+2,0,24,2,19)
            box(K,-18,y,-10,4,4,2)
            box(G,-18,y+1,-11,2,2,1)
    box(B,-26,28,0,23,5,19)
    box(C,-26,27,0,16,2,14)
    box(G,-26,25,0,8,3,8)
    box(C,-26,67,0,23,3,18)
    box(T,-26,70,0,21,2,15)
    box(B,-26,72,3,23,4,12)
    box(T,-26,12.5,0,16,1,15)
    box(G,-26,13,-2,10,1,4)
    # No plaque. The uninterrupted wood lip and masonry continue to the edge.
    box(B,9,64,4,75,7,8)
    line(U,-6,43,3,18,66,4,5)
    hook(-6,45,-9)
    box(V,6,69,0,65,2,9)
    box(C,6,74,0,66,2,10)
    for x in [-14,13,31]:box(G,x,68,0,3,9,11)
    save()
    # The bed sits low enough to leave a full block of clearance for setting down a piece.
    # Add a small tool head to the right-hand seat only.
    forge=study
    def block(c,x,y,z,w,h,d):
        box(c,37+x,y,z,w,h,d)
    def octagon(c,y,w,h,d,cut=4):
        # Deep side facets, continuous broad front.
        block(c,0,y,0,w-cut*2,h,d)
        for sign in (-1,1):
            block(c,sign*(w-cut)/2,y,0,cut,h,d-cut*2)
    def studs(y,z,x=10,c=G):
        for s in [-1,1]:block(c,s*x,y,z,2,2,2)
    def chain(x,z,lo,hi):
        for n,y in enumerate(range(lo,hi,4)):
            block(K,x,y,z,3 if n%2 else 1.5,4,1.5 if n%2 else 3)
            block(I,x,y+1,z-1,1,2,1)
    def axis(x,y,z,r=6):
        disk(K,37+x,y,z,r,6)
        disk(C,37+x,y,z-1,r-1,2)
        disk(B,37+x,y,z-2,r-3,2)
        block(G,x,y-1,z-3,2,2,2)
    block(D,0,5,1,43,5,35)
    block(K,0,10,1,37,9,29)
    block(H,0,11,-14,21,6,2)
    block(L,0,12,-15,18,3,1)
    for x in [-9,-3,3,9]:
        block(K,x,10,-16,2,8,2)
    for s in [-1,1]:
        block(I,s*16,10,0,9,9,32)
        block(S,s*16,10,-16,9,9,3)
    block(O,0,17,0,41,4,33)
    block(C if forge!=2 else G,0,20.5,0,34,1.5,27)
    block(K,0,22,0,31,2,24)
    block(-0xb24019,0,24,0,24,.3,17)
    # Fixed sheathed glass stem. The mint stream appears here once the seal comes down.
    block(T,0,44,5,10,25,4)
    for s in [-1,1]:
        block(M,s*5,44,0,2,24,8)
        block(-0x98cfba,s*4,45,-4,1,21,1)
    block(C,0,64,0,16,5,14)
    block(K,0,69,0,12,2,11)
    save()
    piece(37,25,-3,'dissolve')
    if forge==0:
        # The upper jaw of a carved sentinel. Counterweights pass behind the guide stones.
        for side in [-1,1]:
            x=20*side
            block(O,x,6,6,9,50,16)
            block(I,x,12,3,10,9,23)
            block(D,x,48,5,11,18,19)
            block(I,x,63,4,13,6,21)
            block(C,x,61,-1,9,2,11)
            axis(x,56,-7,6)
            chain(x,13,27,55)
        block(D,0,62,11,43,6,8)
        save()
        for s in [-1,1]:
            block(C,20*s,24,12,7,13,8)
            block(K,20*s,27,12,8,3,9)
        save('balance')
        octagon(K,43,34,3,26)
        block(D,0,46,0,30,14,23)
        block(O,0,60,0,23,4,18)
        for s in [-1,1]:
            block(I,13*s,48,-6,6,11,13)
            block(K,7*s,50,-12,11,7,3)
            block(-0xffae2e,7*s,52,-14,7,2,1)
            block(-0xffef97,5*s,52,-14.5,2,2,1)
            block(I,10*s,56,-12,11,4,6)
            block(I,6*s,54,-13,7,3,5)
            block(I,13*s,59,-7,5,6,8)
            block(C,15*s,64,-7,3,3,6)
            block(Y,11*s,43,-12,3,6,4)
            block(K,16*s,52,3,5,5,9)
            block(C,17*s,51,3,3,7,10)
        block(I,0,49,-14,6,10,7)
        block(D,0,46,-15,11,5,8)
        for s in [-1,1]:block(K,s*3,47,-19,2,2,2)
        block(C,0,58,-13,5,6,3)
        block(G,0,59,-15,3,3,2)
        save('hood')
    if forge==1:
        # A forged iron diving bell and a ratchet mounted on the outside of the timber gantry.
        for s in [-1,1]:
            x=s*20
            block(D,x,6,5,10,19,23)
            block(B,x,25,6,8,44,11)
            block(K,x,26,6,10,6,14)
            block(K,x,60,6,10,5,14)
            block(C,x,28,-1,4,3,2)
            line(B,37+x,35,10,37+x,17,18,5)
        block(B,0,66,6,53,9,12)
        block(U,0,75,6,52,2,13)
        for x in [-20,20]:
            block(K,x,65,5,5,12,16)
            block(G,x,68,-4,3,3,2)
        for x in [-12,12]:
            axis(x,65,-11,5)
            chain(x,-7,34,65)
        block(K,22,48,-2,6,6,19)
        save()
        for i in range(8):
            a=i*pi/4
            b=(i+1)*pi/4
            line(B,59+10*cos(a),51+10*sin(a),-13,59+10*cos(b),51+10*sin(b),-13,4)
            if i%2==0:line(C,59,51,-13,59+10*cos(a),51+10*sin(a),-13,3)
        axis(22,51,-17,5)
        block(G,32,49,-16,3,4,5)
        save('ratchet')
        octagon(K,43,34,4,27)
        octagon(D,47,28,9,22)
        octagon(K,56,23,5,18)
        block(C,0,61,0,13,3,13)
        block(K,0,63,0,11,5,11)
        for s in [-1,1]:
            block(C,s*8,45,-11,3,12,3)
            line(C,37+s*8,56,-11,37+s*4,61,-8,3)
            block(K,s*12,54,-4,4,6,9)
        studs(47,-13,8)
        block(C,0,43,-13,26,2,3)
        block(G,0,49,-12,4,4,2)
        save('hood')
    if forge==2:
        # A stepped bronze casting hung from the old crossbar. A counterweight runs on the far pillar.
        for s in [-1,1]:
            x=21*s
            block(I,x,8,8,9,20,18)
            block(P,x,28,10,8,34,12)
            block(D,x,51,10,10,5,14)
            block(S,x,56,8,12,10,18)
            block(I,x,66,8,15,4,19)
            line(I,37+x,45,10,37+x-s*8,63,10,7)
            block(C,x,23,-1,10,3,3)
        block(B,0,65,10,48,7,9)
        block(K,0,71,10,50,3,10)
        for x in [-11,11]:
            block(K,x,66,3,5,6,16)
            axis(x,67,-7,5)
            chain(x,-4,39,66)
        save()
        # Broad, square flared lip and clipped corners like old cast temple bells.
        octagon(K,43,36,3,28,5)
        octagon(G,46,34,2,26,5)
        octagon(C,48,28,3,22,4)
        octagon(C,51,24,9,19,3)
        octagon(B,60,23,2,18,3)
        octagon(C,62,19,3,16,3)
        block(V,0,65,0,11,3,11)
        for x in [-7,7]:
            block(G,x,50,-10,2,10,2)
            block(K,x,53,-11,2,3,1)
        block(B,0,51,-10,7,8,2)
        block(G,0,52,-11,3,6,2)
        block(G,0,54,-11,6,2,2)
        for x in [-11,11]:block(K,x,57,-3,4,5,6)
        save('hood')

def piece(x,y,z,group):
    box(K,x,y,z,9,4,6)
    box(I,x,y+2,z,16,4,5)
    box(Y,x,y+5,z,12,1,5)
    box(C,x,y+1,z-3,4,4,2)
    for s in [-1,1]:box(I,x+s*8,y,z,3,4,5)
    save(group)

def scene(which,kind,fixed):
    global model,site,restored
    global study
    study=kind
    site=3
    restored=fixed
    model=defaultdict(list)
    which()
    return model

def review(qa,process,native_chat_command,command,expect,capture):
    process("xdotool","key","Escape")
    expect(screen="InGame")
    native_chat_command("time set 11800")
    process("xdotool","key","F1")
    count=0
    def shoot(i,phase,label,camera,delay=.8):
        nonlocal count
        count+=1
        command("foundry_study",number=count,camera=camera,phase=phase,still=True,
                parts=scene(still,i,True))
        expect(study=count)
        capture("workshop-"+label,delay)
    wide=[-2.45,4.75,9.15,0,3.08,0]
    second=[3.3,3.23,8.85,0,3.04,.15]
    shoot(2,2,'warmup',wide,1.55)
    for i in range(3):
        shoot(i,.05,f"input-{i}",wide)
        shoot(i,1.55,f"working-{i}",wide)
        shoot(i,6.75,f'frame-{i}',wide)
        shoot(i,.05,f"detail-{i}",[-1.15,3.30,5.21,-2.25,2.48,0])
        shoot(i,2.95,f'angle-{i}',second)
    for i in range(3):
        shoot(i,-1,f'roll-{i}',wide,.25)
        time.sleep(11.32)
    (qa/"result.json").write_text(json.dumps({"pass":True,"scope":"still frames","shots":count}))
