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

# ---------------------------------------------------------------- w1-14 One Way Down
g=G(26,14)
g.row(0,0,24,' '); g.col(25,0,12,'S')
g.row(1,1,23,' ')                 # A: the top floor
g.put(3,2,'#'); g.put(16,2,'#')   # dirt over B-left and B-right
g.box(1,3,11,6,' ')               # B-left room (walk row 6)
g.col(12,4,6,' ')                 # B-right's edge drops into B-left
g.box(13,3,23,4,' ')              # B-right (walk row 4)
g.put(3,7,'#'); g.put(9,7,'#')    # dirt over C-low and C-high
g.box(7,8,11,9,' ')               # C-high (walk row 9)
g.box(1,8,6,10,' ')               # C-low (walk row 10)
g.put(4,11,'#')                   # dirt down to the bottom
g.row(12,1,24,' ')                # bottom corridor to the exit
g.row(13,1,23,'#')
for x,y in [(2,1),(22,1),(21,4),(2,6),(10,9),(2,10),(21,12)]: g.put(x,y,'$')
g.put(12,1,'&'); g.put(17,12,'0')
level("w1-14-one-way-down","One Way Down",
 "Down is easy. Up is impossible. Look at every shelf before you drop.",
 g.rows())

# ---------------------------------------------------------------- w1-15 Switchback
g=G(23,12)
g.row(0,0,22,' '); g.put(20,0,'S')
for walk in (1,4,7,10):
    g.row(walk,1,21,' ')
    if walk+1 < 12: g.row(walk+1,1,21,'#')
    g.box(1,walk-1,21,walk-1,' ') if walk>1 else None
for y0,y1,x in ((1,4,20),(4,7,3),(7,10,20)):
    g.col(x,y0,y1,'H')
g.row(11,0,22,'@'); g.row(11,1,21,'#')
for x,y in [(2,1),(11,1),(19,4),(10,4),(2,7),(14,7),(18,10)]: g.put(x,y,'$')
g.put(2,10,'&'); g.put(8,4,'0'); g.put(16,7,'0')
level("w1-15-switchback","Switchback",
 "Two guards between you and the top. Every floor is dirt: use it.",
 g.rows())

# ---------------------------------------------------------------- w1-16 Rope Bridge
g=G(26,12)
g.row(0,0,25,' '); g.row(1,0,25,' '); g.row(2,0,25,' ')
g.row(3,1,24,' '); g.row(3,5,20,'-')
g.box(5,4,20,10,' ')
for x,y in ((9,6),(10,6),(13,7),(16,6),(17,6)): g.put(x,y,'@')
g.row(11,5,20,'#')
g.col(6,3,10,'H'); g.col(19,3,10,'H')
g.col(23,0,3,'S')
for x,y in [(2,3),(9,5),(13,6),(16,5),(11,10),(24,3)]: g.put(x,y,'$')
g.put(1,3,'&'); g.put(17,10,'0'); g.put(8,10,'0')
level("w1-16-rope-bridge","Rope Bridge",
 "The gold's on the pillars. Every drop is one way, so know your way back up.",
 g.rows())

# ---------------------------------------------------------------- w1-17 Dig Site
# A dirt block with gold in pockets. A two-wide pocket lets you dig one layer down; only a
# three-wide one lets you double-dig. The pocket over the deep gold is a two-wide death trap: the
# way down is the long way round, B -> D -> C -> E -> the bottom.
g=G(21,13)
g.row(0,0,17,' '); g.col(19,0,11,'S')
g.row(1,1,17,' ')
g.box(1,2,17,10,'#')
g.box(4,4,5,4,' ')        # A: the trap (row 4, two wide)
g.box(11,3,12,3,' ')      # B (row 3, two wide): one dig from the top
g.box(7,5,13,5,' ')       # D (row 5): one dig from B
g.box(3,7,8,7,' ')        # C (row 7): one dig from D
g.box(2,9,4,9,' ')        # E (row 9): one dig from C
g.row(11,1,19,' ')        # the way out
g.row(12,1,18,'#')
g.put(19,11,'S')
for x,y in [(2,1),(15,1),(11,3),(9,5),(4,7),(2,9),(12,11)]: g.put(x,y,'$')
g.put(8,1,'&'); g.put(14,11,'0')
level("w1-17-dig-site","Dig Site",
 "Two wide: one layer down. Three wide: two. Count before you dig.",
 g.rows())

# ---------------------------------------------------------------- w1-18 Crossfire
g=G(28,12)
g.row(0,0,27,' ')
for walk in (2,6,10):
    g.box(1,walk-1,26,walk,' ')
    g.row(walk+1,1,26,'#')
g.col(1,2,10,'H'); g.col(26,2,10,'H'); g.col(13,2,10,'H'); g.col(14,0,1,'S')
g.row(4,16,24,'-')
for x,y in [(4,2),(22,2),(8,6),(19,6),(3,10),(24,10),(20,4),(7,10)]: g.put(x,y,'$')
g.put(2,10,'&')
for x,y in [(21,2),(5,6),(22,10)]: g.put(x,y,'0')
level("w1-18-crossfire","Crossfire",
 "Three guards, three floors. Keep moving, and never get caught between two.",
 g.rows())

# ---------------------------------------------------------------- w2-11 Quarry
# Chambers in stone, each holding the next tool. A: gold and the 2nd pickaxe; walk off its right edge
# into B (gold), break B's floor at its LEFT end, land in C left of the TNT, take the 3rd pickaxe, then
# stand on the TNT and break the floor beside it: empty hands pick up the TNT, and you drop to D with it.
# D's gold is behind a dirt wall.
g=G(24,13)
g.row(0,0,22,' '); g.col(23,0,10,'S')
g.row(1,1,21,' ')
g.row(3,11,15,' ')                 # A
g.col(16,3,4,' '); g.box(17,3,20,4,' ')   # B, one lower than A
g.box(10,6,20,7,' ')               # C
g.box(10,9,22,10,' ')              # D
g.col(12,9,10,'#')                 # D's dirt wall
for x,y in [(10,1),(13,3),(19,4),(11,7),(11,10),(20,10)]: g.put(x,y,'$')
g.put(6,1,'P'); g.put(15,3,'P'); g.put(13,7,'P'); g.put(17,7,'T')
g.put(2,1,'&')
level("w2-11-quarry","Quarry",
 "Every tool is where you need it, if you arrive in the right order.",
 g.rows())

# ---------------------------------------------------------------- w2-12 Demolition
# Two TNT, three waiting guards: a pair under the first gap, one beside the dirt wall under the
# second. One blast each, so the pair has to go together. The wall fills back in, so it has to be
# the last blast, followed straight away by a run for the hall's gold and through the gap.
GL=6
g=G(23,11)
for x in (3,6,9): g.put(x,0,' ')         # where killed guards end up
g.col(22,0,8,'S')
g.row(2,1,20,' ')
for x in (8,15): g.put(x,2,'-'); g.col(x,3,6,' ')
g.box(1,7,21,8,' ')
g.col(16,7,8,'#')                        # the wall
for x,y in [(19,2),(GL,8),(12,8),(19,8)]: g.put(x,y,'$')
g.put(5,2,'T'); g.put(11,2,'T')
g.put(1,2,'&')
for x in (8,9,15): g.put(x,8,'0')
level("w2-12-demolition","Demolition",
 "Two TNT, three guards. And a blown wall doesn't stay open for long.",
 g.rows())

# ---------------------------------------------------------------- w2-13 Rockslide
# Stone floors on a loop of two corridors: no digging, so the only defence is cobblestone walls.
g=G(24,10)
g.row(0,0,23,' ')
g.row(1,0,23,' ')
g.row(2,1,22,' ')
g.row(6,1,22,' ')
g.col(3,2,6,'H'); g.col(20,2,6,'H')
g.col(3,0,1,'S'); g.col(20,0,1,'S')
g.row(3,8,15,'#'); g.row(7,8,15,'#')
for x,y in [(6,2),(17,2),(11,6)]: g.put(x,y,'C')
for x,y in [(1,2),(22,2),(1,6),(22,6),(14,6)]: g.put(x,y,'$')
g.put(12,2,'&'); g.put(8,6,'0'); g.put(16,6,'0')
level("w2-13-rockslide","Rockslide",
 "Dirt in the middle, stone at the ends. Where you can't dig, wall them out.",
 g.rows())

# ---------------------------------------------------------------- w2-14 Powder Keg
g=G(26,12)
g.row(0,0,25,' ')
for walk in (2,6,10):
    g.box(1,walk-1,24,walk,' ')
g.row(3,1,24,'@'); g.row(7,1,24,'#'); g.row(11,1,24,'@')
g.row(7,1,5,'@'); g.row(7,20,24,'@')       # stone round the side ladders
g.col(2,2,10,'H'); g.col(23,2,10,'H'); g.col(13,2,10,'H')
for x in (2,13,23): g.col(x,0,1,'S')
for x,y in [(6,2),(19,2)]: g.put(x,y,'T')
for x,y in [(4,10),(21,10)]: g.put(x,y,'P')
for x,y in [(1,2),(24,2),(9,6),(17,6),(1,10),(24,10),(10,10)]: g.put(x,y,'$')
g.put(4,2,'&')
for x,y in [(17,2),(20,6),(6,10)]: g.put(x,y,'0')
level("w2-14-powder-keg","Powder Keg",
 "Three guards and a box of tools. The top floor is all stone.",
 g.rows())

# ---------------------------------------------------------------- w2-15 Deep Mine
# Trap the surface guard, pickaxe into the chamber, TNT the pair penned under its drop (the blast
# also opens the pen's floor: your way down), trap the hall guard, wall him away from the ladder,
# and clear the deep corridor's dead end.
g=G(28,18)
for x in (4,8): g.put(x,0,' ')              # where killed guards end up
g.col(27,0,16,'S')
g.row(2,1,25,' ')                           # the surface
g.row(3,13,17,'#')                          # dirt to trap the surface guard in
g.box(3,4,12,5,' ')                         # chamber A, under the stone: one pickaxe dig in
g.put(13,5,' '); g.col(13,6,7,' ')          # A's right end drops into the pen
g.box(12,8,14,9,' '); g.row(10,12,14,'#')   # the pen, with a dirt floor
g.box(1,11,25,12,' ')                       # the hall
g.row(13,16,20,'#')
g.col(22,12,16,'H')                         # down to the deep corridor
g.row(16,1,26,' ')                          # the deep corridor (dead end to the left)
g.row(17,1,26,'#')
for x,y in [(16,2),(24,2),(4,5),(10,5),(2,12),(18,12),(2,16),(12,16)]: g.put(x,y,'$')
g.put(20,2,'P'); g.put(11,5,'T'); g.put(15,12,'C')
g.put(23,2,'&')
g.put(5,2,'0')                              # surface guard
g.put(12,9,'0'); g.put(13,9,'0')            # the penned pair
g.put(24,16,'0')                            # the deep guard
level("w2-15-deep-mine","Deep Mine",
 "All the way down, four guards deep. Plan the whole route before you take a step.",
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
