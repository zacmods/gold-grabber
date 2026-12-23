import sys, os
out=sys.argv[1]
only=sys.argv[2:]
levels={}
class G:
    def __init__(s,w,h,fill='@'):
        s.w,s.h=w,h; s.g=[[fill]*w for _ in range(h)]
    def put(s,x,y,c): s.g[y][x]=c
    def row(s,y,x0,x1,c):
        for x in range(x0,x1+1): s.g[y][x]=c
    def col(s,x,y0,y1,c):
        for y in range(y0,y1+1): s.g[y][x]=c
    def box(s,x0,y0,x1,y1,c):
        for y in range(y0,y1+1): s.row(y,x0,x1,c)
    def rows(s): return [''.join(r) for r in s.g]
def level(name,title,hint,rows,extra=()):
    w=len(rows[0])
    for i,r in enumerate(rows): assert len(r)==w,(name,i,len(r),w,r)
    levels[name]=(title,hint,rows,extra)

# --------------------------------------------------------------- w7-01 Excuse Me
# No new tools again. One guard in a dead end, between you and the gold. A hole holds him for 70
# ticks and the round trip takes longer; a snared guard stays put for 170 and you walk through him.
g=G(26,6)
g.row(2,1,23,' ')
g.col(1,0,2,'S')
g.put(10,3,'#')                                  # the only dirt
g.put(23,2,'$'); g.put(5,2,'$')
g.put(3,2,'&'); g.put(7,2,'W'); g.put(16,2,'0')
level("w7-01-excuse-me","Excuse Me","One patch of dirt won't hold him long enough. Something else will.",g.rows())

# -------------------------------------------------------- w7-02 Mind the Bridge
# The gap needs the cobblestone and the dirt wall behind it needs the TNT, but TNT destroys
# cobblestone, so the TNT has to go first. The cobblestone lies first on the way: walk over it
# empty-handed and you're stuck with it. Dig down to the shelf instead and come up holding the TNT.
g=G(26,9)
g.row(2,1,22,' ')
g.put(9,3,' ')                                   # a one-deep gap
g.put(10,2,'#')                                  # a dirt wall right behind it
g.put(3,3,'#')                                   # dig here to go round the cobblestone
g.row(4,3,8,' '); g.col(8,2,4,'H')               # the shelf, and its ladder up
g.put(2,2,'&'); g.put(5,2,'C'); g.put(6,4,'T')
g.put(20,2,'$'); g.put(4,4,'$')
g.col(23,0,2,'S'); g.put(22,2,' ')
level("w7-02-mind-the-bridge","Mind the Bridge","TNT breaks cobblestone. Think about which one you want to be holding first.",g.rows())

# --------------------------------------------------------------- w7-03 Sinking
# Four layers of dirt, and you can't dig straight down. Dig a trench four wide, then dig down
# from inside it, one fewer each layer.
g=G(24,11)
g.row(2,1,19,' ')
g.box(8,3,11,6,'#')
g.row(7,3,22,' ')
g.put(4,7,'$')
g.col(22,0,7,'S')
g.put(3,2,'&')
level("w7-03-sinking","Sinking","Four layers of dirt between you and the gold, and you can't dig straight down.",g.rows())

# -------------------------------------------------------- w7-04 Leap of Faith
# The last gold is at the foot of the exit shaft: jump in early and you're stuck. The shaft climbs
# back through their floor, so trap both guards before you go down, or they wait for you at the top.
g=G(30,7)
g.put(5,0,' '); g.put(9,0,' ')                  # seats
g.row(2,1,27,' ')
g.row(3,1,27,'#')                               # a dirt floor
g.col(28,0,5,'S'); g.put(27,5,'$')              # the exit shaft, and the gold at its foot
g.put(1,2,'$'); g.put(12,2,'$')
g.put(3,2,'&'); g.put(18,2,'0'); g.put(24,2,'0')
level("w7-04-leap-of-faith","Leap of Faith","The last gold is at the bottom of the way out. Make sure nobody's waiting at the top.",g.rows())

# ------------------------------------------------------- w7-05 The Last Ladder
# The exit shaft is open air until the last gold, so it splits the floor. Both guards drift into it
# and you cross on their heads. When the ladder appears the top one climbs straight out into you,
# unless he's frozen: the potion splashes down into the shaft from beside it.
g=G(28,6)
g.row(2,1,26,' ')
g.col(13,0,4,'S')
g.put(2,2,'$'); g.put(26,2,'$')
g.put(5,2,'&'); g.put(22,2,'G'); g.put(18,2,'0'); g.put(20,2,'0')
level("w7-05-the-last-ladder","The Last Ladder","The way out opens when the last gold's gone. Mind who's standing in it.",g.rows())

# ------------------------------------------------- w7-06 The Woodland Mansion
# Attic: a trench three wide down to the hall. Land on the left: walk over the cobblestone
# empty-handed and you can't take the TNT. Hall: TNT into the gap opens the dirt wall, then the
# cobblestone fills the gap. Cellar: the guards fill the exit shaft; freeze the top one before
# the last gold.
level("w7-06-the-woodland-mansion","The Woodland Mansion",
      "Dig down, pick things up in the right order, and check the way out before you take it.",[
    "@@@@@@@@@@@@@@@@@@@@@@S@@@@@@@",
    "@@@@@@@@@@@@@@@@@@@@@@S@@@@@@@",
    "@ & $    $        @@@@S@@@@@@@",
    "@@@@@@###@@@@@@@@@@@@@S@@@@@@@",
    "@@@@@@###@@@@@@@@@@@@@S@@@@@@@",
    "@@@@@@###@@@@@@@@@@@@@S@@@@@@@",
    "@ $T   C  #     $  H@@S@@@@@@@",
    "@@@@@@@@@ @@@@@@@@@H@@S@@@@@@@",
    "@@@@@@@@@@@@@@@@@@@H@@S@@@@@@@",
    "@@@@@@@@@@@@@@@@@@@H@@S@@@@@@@",
    "@ $         G      H  S   00$@",
    "@@@@@@@@@@@@@@@@@@@@@@S@@@@@@@",
    "@@@@@@@@@@@@@@@@@@@@@@S@@@@@@@",
    "@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@"])

os.makedirs(out, exist_ok=True)
for name,(title,hint,rows,extra) in levels.items():
    if only and name not in only: continue
    with open(os.path.join(out,name+".txt"),"w") as f:
        f.write(f"; title: {title}\n; hint: {hint}\n")
        for e in extra: f.write(f"; {e}\n")
        f.write("\n".join(r.rstrip() for r in rows)+"\n")
    print(name); print("\n".join(rows))
