import sys, os
out=sys.argv[1]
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

# LEVELS

# ---------------------------------------------------------------- w4-01 Big TNT
# The gold is sealed in stone two deep. Big TNT breaks it for good (its crater is two deep, five
# wide): toss it so the crater opens into the vault. The way out appears in the vault's own shaft.
g=G(24,9)
g.row(0,0,23,' ')
g.row(1,1,20,' ')
g.box(9,4,15,6,' ')                       # the vault, sealed in stone
g.row(6,16,21,' ')
g.col(22,0,6,'S')
for x,y in [(4,1),(12,6),(19,6)]: g.put(x,y,'$')
g.put(1,1,'&'); g.put(6,1,'B')
level("w4-01-big-tnt","Big TNT",
 "Big TNT: a bigger blast, and what it breaks stays broken. Mind where the crater goes.",
 g.rows())

# ---------------------------------------------------------------- w4-02 Slowness
# The gold's down a dead end, and he'll follow you in. Freeze him up top, out of your way (a frozen
# guard blocks you as well), then fetch the gold and climb out before he thaws.
g=G(24,7)
g.row(0,0,23,' ')
g.row(1,1,15,' ')
g.col(8,1,4,'H'); g.put(8,0,'S')
g.row(4,9,21,' ')
for x,y in [(2,1),(20,4)]: g.put(x,y,'$')
g.put(4,1,'&'); g.put(5,1,'G'); g.put(15,1,'0')
level("w4-02-slowness","Slowness",
 "Throw the splash potion at a guard: he freezes solid. Nobody gets past him until he thaws.",
 g.rows())

# ---------------------------------------------------------------- w4-03 Two Vaults
# One big TNT, two sealed vaults with stone between them. Only a blast centred on the divider opens
# both: its crater drops you onto the divider's top. Then: the left vault has a ladder back up; the
# right one has the way out. Left first.
g=G(16,8)
g.row(0,0,15,' ')
g.row(1,1,11,' ')
g.box(1,4,4,5,' '); g.col(4,4,5,'H')   # vault A, with a ladder at its right end
g.box(8,4,12,5,' ')                    # vault B
g.col(13,0,5,'S')
for x,y in [(2,1),(11,1),(2,5),(11,5)]: g.put(x,y,'$')
g.put(8,1,'&'); g.put(9,1,'B')
level("w4-03-two-vaults","Two Vaults",
 "One big TNT, two vaults. Put the crater where it does both jobs, then mind the ladders.",
 g.rows())

# ---------------------------------------------------------------- w4-04 Frozen Bridge
# You start between two shafts too deep to climb out of. A guard on a ledge beyond each comes for
# you, dropping down its shaft. A potion lies on each side of you: freeze each guard just below
# your row as he falls, and his head is your bridge, until he thaws.
g=G(26,9)
g.row(0,0,25,' '); g.row(1,1,23,' ')
g.row(2,1,6,'@'); g.row(2,16,24,'@')        # the ledges
g.box(7,2,15,3,' '); g.row(3,1,6,' '); g.row(3,16,24,' ')
g.row(4,1,24,' ')
for x in (7,15): g.col(x,5,7,' ')
g.col(25,0,4,'S')
g.put(10,4,'G'); g.put(12,4,'G')
for x,y in [(2,4),(5,4),(19,4),(23,4)]: g.put(x,y,'$')
g.put(11,4,'&'); g.put(3,1,'0'); g.put(21,1,'0')
level("w4-04-frozen-bridge","Frozen Bridge",
 "Too deep to climb out of. Unless someone falls in first, and stays put.",
 g.rows())

# ---------------------------------------------------------------- w4-05 Cold Storage
g=G(26,12)
g.row(0,0,25,' '); g.row(1,0,25,' ')
for walk in (2,6,10):
    g.row(walk,1,24,' '); g.row(walk-1,1,24,' ')
g.row(11,0,25,'@')
g.row(7,9,16,'#'); g.row(3,4,8,'#'); g.row(3,17,21,'#'); g.row(11,10,15,'#')
g.col(2,2,10,'H'); g.col(23,2,10,'H'); g.col(12,2,6,'H'); g.col(13,6,10,'H')
for x in (2,23): g.col(x,0,1,'S')
for x,y in [(6,6),(19,6),(8,10)]: g.put(x,y,'G')
for x,y in [(7,2),(18,2),(1,6),(24,6),(4,10),(20,10),(12,2)]: g.put(x,y,'$')
g.put(12,10,'&')
for x,y in [(9,2),(16,2),(17,6),(5,10)]: g.put(x,y,'0')
level("w4-05-cold-storage","Cold Storage",
 "Four guards, three potions, hardly any dirt. A frozen guard blocks a ladder too.",
 g.rows())

# ---------------------------------------------------------------- w4-06 Shockwave
g=G(28,10)
for x in (6,9,12,15,18): g.put(x,0,' ')     # where killed guards end up
g.row(2,1,26,' ')
g.row(6,1,26,' ')
g.row(7,1,26,'#'); g.row(3,10,17,'#')
g.col(1,2,6,'H'); g.col(26,2,6,'H')
for x in (1,26): g.col(x,0,1,'S')
for x,y in [(4,2),(23,2),(9,6),(18,6),(3,6),(24,6)]: g.put(x,y,'$')
g.put(13,2,'&'); g.put(11,2,'B'); g.put(16,2,'B')
for x,y in [(6,2),(21,2),(8,6),(19,6)]: g.put(x,y,'0')
level("w4-06-shockwave","Shockwave",
 "Four guards, two big TNT. A crater is forever, so choose where you blow it.",
 g.rows())

# ---------------------------------------------------------------- w4-07 The Ancient City
# Blast down through the stone so the crater's edge is right over the hall's shaft: the top guard
# follows you down and drops straight into it. The potion is where you land: freeze him just below
# your row and cross on his head. Then down to the bottom, trap the last guard in the dirt, and out.
g=G(28,17)
for x in (6,10,14): g.put(x,0,' ')         # where killed guards end up (out of any blast's reach)
g.row(4,1,24,' ')                         # the top floor (two stone layers thick)
g.box(1,7,24,9,' ')                       # the hall
g.col(14,10,12,' ')                       # a shaft too deep to climb out of
g.col(23,9,14,'H')                        # down to the bottom
g.row(14,1,25,' '); g.row(15,1,25,'#')     # the bottom corridor, dirt floor
g.col(26,0,14,'S')
for x,y in [(4,4),(4,9),(18,9),(21,9),(2,14),(12,14)]: g.put(x,y,'$')
g.put(6,4,'&'); g.put(8,4,'B'); g.put(11,9,'G')
g.put(22,4,'0')                           # up top
g.put(17,14,'0')                          # the bottom
level("w4-07-the-ancient-city","The Ancient City",
 "Where you put the crater decides where he falls. Then across the deep, and out along the bottom.",
 g.rows())

# END
os.makedirs(out, exist_ok=True)
for name,(title,hint,rows,extra) in levels.items():
    with open(f"{out}/{name}.txt","w") as f:
        f.write(f"; title: {title}\n; hint: {hint}\n")
        for e in extra: f.write(f"; {e}\n")
        f.write("\n".join(r.rstrip() for r in rows)+"\n")
    print(name, len(rows[0]),"x",len(rows))
    print("\n".join(rows))
