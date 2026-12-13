from PIL import Image
import random
random.seed(7)
W=64
img=Image.new("RGBA",(64,64),(0,0,0,0))
px=img.load()
def shade(c,d):
    return tuple(max(0,min(255,v+d)) for v in c[:3])+(255,)
def fill(x,y,w,h,base,noise=10,edge=None):
    for j in range(h):
        for i in range(w):
            d=random.randint(-noise,noise)
            px[x+i,y+j]=shade(base,d)
SKIN=(86,128,64); SKIN_D=(66,104,50)
TUNIC=(120,34,38); TUNIC_D=(92,24,28)
PANTS=(70,72,80); BOOT=(36,30,28); BELT=(54,38,26); GOLD=(232,184,48)
# ---- head (8x8 faces)
for (x,y) in [(8,0),(16,0),(0,8),(8,8),(16,8),(24,8)]:
    fill(x,y,8,8,SKIN,9)
# face details on front (8,8)
fx,fy=8,8
for i in (1,2): px[fx+i,fy+4]=(20,24,18,255); px[fx+5+i-1,fy+4]=(20,24,18,255)   # eyes
px[fx+1,fy+3]=shade(SKIN_D,-10); px[fx+6,fy+3]=shade(SKIN_D,-10)                 # brows
for i in range(3,5): px[fx+i,fy+5]=shade(SKIN_D,-5)                              # nose shadow
for i in range(2,6): px[fx+i,fy+6]=(46,60,36,255)                                # mouth
# ---- body: top(20,16 8x4) bottom(28,16) right(16,20 4x12) front(20,20 8x12) left(28,20) back(32,20 8x12)
fill(20,16,8,4,TUNIC,8); fill(28,16,8,4,TUNIC_D,6)
for (x,w) in [(16,4),(20,8),(28,4),(32,8)]:
    fill(x,20,w,12,TUNIC,9)
    for i in range(w): px[x+i,20+8]=shade(BELT,random.randint(-6,6)); px[x+i,20+9]=shade(BELT,random.randint(-6,6))
    for i in range(w): px[x+i,20+11]=shade(TUNIC_D,-8)   # hem
# collar + buckle on front
for i in range(2,6): px[20+i,20]=shade(SKIN_D,0)
px[23,28]=GOLD+(255,); px[24,28]=GOLD+(255,); px[23,29]=shade(GOLD,-40); px[24,29]=shade(GOLD,-40)
for j in range(1,8): px[24,20+j]=shade(TUNIC_D,-6)   # seam
# ---- arms: sleeve (tunic) on top 4 rows, skin below
def arm(ox,oy):
    fill(ox+4,oy,4,4,TUNIC,6); fill(ox+8,oy,4,4,SKIN_D,6)   # top, bottom(hand)
    for k in range(4):
        x=ox+4*k
        fill(x,oy+4,4,4,TUNIC,8)
        fill(x,oy+8,4,8,SKIN,9)
        for i in range(4): px[x+i,oy+7]=shade(TUNIC_D,-6)
arm(40,16)   # right arm
arm(32,48)   # left arm
# ---- legs: trousers, boots at the bottom 3 rows
def leg(ox,oy):
    fill(ox+4,oy,4,4,PANTS,6); fill(ox+8,oy,4,4,BOOT,4)
    for k in range(4):
        x=ox+4*k
        fill(x,oy+4,4,9,PANTS,8)
        fill(x,oy+13,4,3,BOOT,5)
leg(0,16)    # right leg
leg(16,48)   # left leg (the part the zombie texture leaves empty)
img.save("/home/claude/gold-grabber/gold-grabber-fabric/src/main/resources/assets/goldgrabber/textures/entity/guard.png")
# preview: unfolded front view, scaled
def crop(x,y,w,h): return img.crop((x,y,x+w,y+h))
pv=Image.new("RGBA",(16,32),(20,24,40,255))
pv.paste(crop(8,8,8,8),(4,0)); pv.paste(crop(20,20,8,12),(4,8))
pv.paste(crop(44,20,4,12),(0,8)); pv.paste(crop(36,52,4,12),(12,8))
pv.paste(crop(4,20,4,12),(4,20)); pv.paste(crop(20,52,4,12),(8,20))
pv=pv.resize((160,320),Image.NEAREST)
sheet=Image.new("RGBA",(64*5+20+160,320),(20,24,40,255))
sheet.paste(img.resize((320,320),Image.NEAREST),(0,0)); sheet.paste(pv,(340,0),pv)
sheet.save("/tmp/guard-preview.png")
