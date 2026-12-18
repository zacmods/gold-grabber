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

# ---------------------------------------------------------------- w6-01 Head Count
# No new tools in this world: every board is two or three old ones leaning on each other, and the
# guards are part of the kit.
# A guard standing in a gap fills it like a rock does. Left gap: two deep, right: three. One guard and
# one rock, one guard and two rocks. Both middle rocks on the right leaves you short on the left.
g=G(26,8)
g.row(1,1,24,' '); g.row(2,1,24,' ')
g.col(24,0,2,'S')
g.col(8,3,4,' '); g.col(17,3,5,' ')
g.put(12,2,'&'); g.put(10,2,'C'); g.put(14,2,'C'); g.put(3,2,'C')
g.put(5,2,'0'); g.put(21,2,'0')
for x,y in [(1,2),(22,2),(13,2)]: g.put(x,y,'$')
level("w6-01-head-count","Head Count","Every gap has to be filled to the top. Count what you've got to fill them with.",g.rows())

# ---------------------------------------------------------------- w6-02 Pile-Up
# The TNT reaches three cells and they walk four apart. Freeze the first: the rest walk into his back.
# When he thaws they set off again as a bunch, and one TNT gets all three.
g=G(30,5)
for x in (12,15,18): g.put(x,0,' ')             # cages
g.row(2,1,28,' ')
g.col(1,0,2,'S')
g.put(28,2,'$'); g.put(3,2,'$')
g.put(8,2,'&'); g.put(6,2,'G'); g.put(2,2,'T')
for x in (16,20,24): g.put(x,2,'0')
level("w6-02-pile-up","Pile-Up","One TNT, three guards, and they won't bunch up by themselves.",g.rows())

# ---------------------------------------------------------------- w6-03 After You
# Both guards go through portal 2 ahead of you and fill the two-deep gap under it. Then the rock from
# upstairs goes left (gold and another rock), and that one goes right.
g=G(28,10)
g.row(2,7,24,' ')
g.row(5,1,25,' '); g.row(6,1,25,' ')
g.put(8,2,'1'); g.put(17,2,'2')
g.put(8,5,'1'); g.put(17,5,'2')
g.put(8,7,' '); g.put(17,7,' '); g.put(17,8,' '); g.put(21,7,' ')
g.col(26,0,6,'S')
for x,y in [(2,6),(13,6),(24,6),(11,2)]: g.put(x,y,'$')
g.put(4,6,'C'); g.put(14,2,'C')
g.put(12,2,'&'); g.put(20,2,'0'); g.put(23,2,'0')
level("w6-03-after-you","After You","Under each portal there's a gap. Let somebody else find it first.",g.rows())

# ---------------------------------------------------------------- w6-04 Special Delivery
# Three golds on a ledge only he can reach. He brings one per trip, and only a dead guard goes back
# up. TNT kills; a pickaxe hole kills if it's dug early; the cobweb only shakes the gold loose, so
# it has to be last. And empty hands pick it up if you walk over it too soon.
g=G(26,9)
g.put(3,0,' ')
g.row(1,3,3,' '); g.row(2,3,21,' ')
g.col(21,2,6,' ')
g.row(5,1,24,' '); g.row(6,1,24,' ')
g.col(24,0,6,'S')
for x in (7,12,17): g.put(x,2,'$')
g.put(3,2,'0'); g.put(12,6,'&'); g.put(5,6,'T'); g.put(8,6,'P'); g.put(16,6,'W')
level("w6-04-special-delivery","Special Delivery","You can't get up there. He can, every time he's sent back. What should you save for last?",g.rows())

# ---------------------------------------------------------------- w6-05 Catch
# The shaft is too deep to climb out of, and the only open cell in the top row is its top. Kill him,
# freeze him as he falls past your floor, and his head is the bridge, there and back.
g=G(27,11)
g.col(12,0,9,' ')                                # the shaft he comes back down, too deep to climb out of
g.row(4,1,25,' ')
g.row(8,1,9,' ')
g.col(3,4,8,'H')
g.put(1,0,'S'); g.col(1,0,4,'S')
for x,y in [(2,4),(18,4),(25,4),(1,8),(9,8)]: g.put(x,y,'$')
g.put(7,4,'&'); g.put(10,4,'G'); g.put(5,4,'T')
g.put(6,8,'0')
level("w6-05-catch","Catch","He'll come back, straight down that shaft. Be ready for him.",g.rows())

# ---------------------------------------------------------------- w6-06 Second Life
# The first to die is stuck in the cell at the top. The second comes down the shaft and fills the gap.
g=G(27,9)
g.put(9,0,' ')                                  # one seat at the top...
g.col(19,1,6,' ')                               # ...and the next one down is a shaft over the gap
g.row(5,1,24,' ')
g.col(25,0,5,'S')
for x,y in [(1,5),(23,5),(17,5)]: g.put(x,y,'$')
g.put(12,5,'&'); g.put(14,5,'T'); g.put(9,5,'P')
g.put(2,5,'0'); g.put(5,5,'0')
level("w6-06-second-life","Second Life","One seat at the top, for the first to go. Look where the next one ends up.",g.rows())

# ---------------------------------------------------------------- w6-07 Bombing Run
# An action board: they come up both ladders after you, and TNT drops straight through the rope.
g=G(26,11)
for x in (9,12,15): g.put(x,0,' ')
g.row(2,1,24,' '); g.row(2,4,21,'-')
g.box(4,3,21,8,' ')
g.col(3,2,8,'H'); g.col(22,2,8,'H')
g.put(8,6,'@'); g.put(17,6,'@')
for x,y in [(8,5),(17,5),(12,8),(13,8),(5,8),(20,8)]: g.put(x,y,'$')
g.put(2,2,'&'); g.put(23,2,'T'); g.put(1,2,'T')
g.col(24,0,2,'S')
g.put(7,8,'0'); g.put(14,8,'0'); g.put(18,8,'0')
level("w6-07-bombing-run","Bombing Run","TNT falls straight through a rope.",g.rows())

# ---------------------------------------------------------------- w6-08 Musical Chairs
# Second Life with the sums harder: one is stuck at the top, and the gap's two deep, so all three
# have to die. A hole each side of you, wait for the third, then the TNT.
g=G(26,12)
g.put(6,0,' ')                                  # one seat at the top
g.col(18,1,10,' ')                              # the next: a shaft over a gap two deep
g.row(4,1,14,' ')
g.row(8,1,23,' ')
g.row(5,6,9,'#')
g.col(2,4,8,'H'); g.col(13,4,8,'H')
g.col(24,0,8,'S')
for x,y in [(7,4),(1,8),(16,8),(20,8),(22,8)]: g.put(x,y,'$')
g.put(10,4,'&'); g.put(14,4,'T')
g.put(5,8,'0'); g.put(8,8,'0'); g.put(11,8,'0')
level("w6-08-musical-chairs","Musical Chairs","Three guards, one seat at the top, and a gap two deep. Do the sums.",g.rows())

# ---------------------------------------------------------------- w6-09 Express Delivery
# He takes the nearest way down, so the left gold never moves. Kill him with the right one (dig
# early), then blow a nearer way down on the left: the same blast opens your floor too. Go down and
# he follows you, gold and all. Shake it loose with the cobweb. Left first strands the right gold.
g=G(28,12)
g.col(13,0,2,' ')
g.row(2,2,22,' ')
g.col(22,2,5,' ')
g.row(4,2,24,' '); g.row(5,2,24,' ')
g.row(8,2,25,' '); g.row(9,2,25,' ')
g.col(26,0,9,'S')
g.put(11,2,'$'); g.put(17,2,'$'); g.put(24,9,'$')
g.put(18,6,'#')
g.put(13,2,'0'); g.put(12,5,'&'); g.put(9,5,'B'); g.put(15,9,'W')
level("w6-09-express-delivery","Express Delivery","He always takes the shortest way down to you. You could give him a shorter one.",g.rows())

# ---------------------------------------------------------------- w6-10 The Trial Chambers
# Freeze, let them bunch, bomb. A guard and a rock in the gap. Then honey and a hole for one and the
# cobweb for the other, while you fetch the last two.
g=G(28,17)
g.put(6,0,' '); g.put(9,0,' ')                   # two seats, for the two up top
# the gallery: freeze, let them bunch, bomb
g.row(2,1,20,' '); g.col(21,2,6,' ')
g.put(5,2,'&'); g.put(3,2,'G'); g.put(1,2,'T'); g.put(13,2,'0'); g.put(18,2,'0'); g.put(20,2,'$')
# the pit: a guard and a rock
g.row(6,1,21,' '); g.row(5,14,21,' ')
g.col(11,7,8,' ')
g.put(17,6,'C'); g.put(5,6,'0'); g.put(3,6,'$')
g.col(1,6,10,' ')
# the cellar
g.row(10,1,25,' ')
g.row(14,12,24,' '); g.col(20,10,14,'H')
g.put(9,11,'#')
g.put(3,10,'Y'); g.put(6,10,'W'); g.put(22,10,'0'); g.put(24,10,'0')
g.put(12,14,'$'); g.put(24,14,'$'); g.put(14,10,'$')
g.col(26,0,10,'S')
level("w6-10-the-trial-chambers","The Trial Chambers","Everything you've learned, top to bottom. Nothing here is spare.",g.rows())

os.makedirs(out, exist_ok=True)
for name,(title,hint,rows,extra) in levels.items():
    if only and name not in only: continue
    with open(os.path.join(out,name+".txt"),"w") as f:
        f.write(f"; title: {title}\n; hint: {hint}\n")
        for e in extra: f.write(f"; {e}\n")
        f.write("\n".join(r.rstrip() for r in rows)+"\n")
    print(name); print("\n".join(rows))
