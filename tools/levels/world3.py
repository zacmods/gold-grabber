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

# ---------------------------------------------------------------- w3-01 Portals
g=G(26,5)
g.row(2,1,6,' ')                      # A: start
g.row(2,8,17,' ')                     # B
g.row(2,19,24,' ')                    # C: the exit
g.col(23,0,2,'S')
for x,y in [(4,2),(10,2),(13,2),(21,2)]: g.put(x,y,'$')
g.put(6,2,'1'); g.put(8,2,'1')
g.put(17,2,'2'); g.put(19,2,'2')
g.put(1,2,'&')
level("w3-01-portals","Portals",
 "Walk into a portal, come out of its twin. Same number, same pair.",
 g.rows())

# ---------------------------------------------------------------- w3-02 Cobweb
g=G(26,4)
g.row(0,0,25,' '); g.row(1,1,24,' '); g.col(24,0,1,'S')
g.put(1,1,'&'); g.put(3,1,'W'); g.put(16,1,'%'); g.put(22,1,'$')
level("w3-02-cobweb","Cobweb",
 "Lay a cobweb in a guard's path: he hangs there, and you can walk right through him.",
 g.rows())

# ---------------------------------------------------------------- w3-03 Send Him Away
# The portal on the floor sends whoever walks into it down to the pen. Let the guard have it, and
# cross above it on the bar.
g=G(26,8)
g.row(0,0,25,' ')
g.row(1,1,24,' ')
g.row(3,1,24,' ')
g.col(24,0,1,'S')
g.col(3,1,3,'H')
g.row(1,4,20,'-')
g.put(12,3,'4')
g.box(10,6,14,6,' '); g.put(12,6,'4')     # the pen
g.col(21,1,3,'H')
g.put(1,3,'&'); g.put(20,3,'0')
for x,y in [(2,1),(22,1),(23,3)]: g.put(x,y,'$')
level("w3-03-send-him-away","Send Him Away",
 "Guards fall for portals too, and they never see them coming.",
 g.rows())

# ---------------------------------------------------------------- w3-04 Hall of Mirrors
# Top: TA (start) <-1-> TC; TC -2-> (in the air) MB; TA's dirt drops to MA; MA <-3-> TB (sealed);
# MB -5-> (in the air) MA; MA's dirt and MB's dirt both drop to the bottom corridor and the exit.
# The only order that works: TA, TC, MB, MA, TB, back to MA, down.
g=G(27,15)
g.row(2,1,7,' ')                 # TA
g.row(2,9,15,' ')                # TC
g.row(2,17,23,' ')               # TB
g.put(3,3,'#')                   # TA's floor: a dirt block over MA
g.box(1,4,11,7,' ')              # MA (walk row 7)
g.box(13,4,23,7,' ')             # MB (walk row 7)
g.put(6,8,'#'); g.col(6,9,11,' ')     # MA's way down
g.put(22,8,'#'); g.col(22,9,11,' ')   # MB's way down (too early, and it's over)
g.row(12,1,24,' ')               # the bottom corridor
g.col(25,0,12,'S')
g.put(7,2,'1'); g.put(9,2,'1')
g.put(15,2,'2'); g.put(20,4,'2')
g.put(1,7,'3'); g.put(17,2,'3')
g.put(14,7,'5'); g.put(9,4,'5')
for x,y in [(5,2),(12,2),(21,2),(4,7),(17,7),(12,12)]: g.put(x,y,'$')
g.put(2,2,'&')
level("w3-04-hall-of-mirrors","Hall of Mirrors",
 "A portal hanging in the air only works one way.",
 g.rows())

# ---------------------------------------------------------------- w3-05 Web Weaver
g=G(24,10)
g.row(0,0,23,' '); g.row(1,0,23,' ')
g.row(2,1,22,' '); g.row(7,1,22,' '); g.row(6,1,22,' ')
for x in (1,11,22): g.col(x,2,7,'H')
for x in (1,11,22): g.col(x,0,1,'S')
g.put(5,2,'W'); g.put(18,7,'W'); g.put(16,2,'P')
for x,y in [(8,2),(20,2),(2,6),(21,6),(14,7),(9,7)]: g.put(x,y,'$')
g.put(3,2,'&')
for x,y in [(15,2),(6,7),(19,7),(13,6)]: g.put(x,y,'0')
level("w3-05-web-weaver","Web Weaver",
 "All stone, four guards, two webs and one pickaxe. Make every one count.",
 g.rows())

# ---------------------------------------------------------------- w3-06 Revolving Door
g=G(24,9)
g.row(0,0,23,' '); g.row(1,0,23,' ')
g.row(2,1,22,' '); g.row(3,1,22,'#')
g.row(6,1,22,' '); g.row(7,1,22,'#')
for x in (1,2,21,22,10,11,12): g.put(x,3,'@'); g.put(x,7,'@')
g.put(1,2,'1'); g.put(22,6,'1')
g.put(22,2,'2'); g.put(1,6,'2')
g.put(11,2,'3'); g.put(11,6,'3')
for x in (6,17): g.col(x,0,2,'S')
for x,y in [(4,2),(15,2),(20,2),(4,6),(8,6),(18,6)]: g.put(x,y,'$')
g.put(7,2,'&')
for x,y in [(17,2),(6,6),(15,6)]: g.put(x,y,'0')
level("w3-06-revolving-door","Revolving Door",
 "Every way off this floor is a portal, and the guards go through them too.",
 g.rows())

# ---------------------------------------------------------------- w3-07 Ambush
# Three guards with gold, one cobweb, one TNT. The web stops the first; the others queue up behind
# him. Toss the TNT from inside the snared guard (you can stand in his cell) so it lands on the
# second, and the blast takes all three.
g=G(26,5)
for x in (8,10,12): g.put(x,0,' ')
g.row(2,1,24,' ')
g.col(24,0,2,'S')
g.put(1,2,'T'); g.put(2,2,'&'); g.put(3,2,'W')
for x in (15,16,17): g.put(x,2,'%')
g.put(22,2,'$')
level("w3-07-ambush","Ambush",
 "One web, one TNT, three guards in a row. Where you stand when you throw is everything.",
 g.rows())

# ---------------------------------------------------------------- w3-08 Crossed Wires
g=G(27,12)
g.row(2,1,7,' ')                     # A: start; the pickaxe is behind you
g.row(2,9,24,' ')                    # B: arrive beside the TNT; stone floor over the vault
g.box(10,4,23,6,' ')                 # D: the vault (walk row 6), its dirt wall at 15
g.col(15,5,6,'#')
g.put(24,6,' ')
g.row(9,1,12,' ')                    # C: sealed, gold only, reached by portal 2
g.col(25,0,6,'S')
g.put(7,2,'1'); g.put(9,2,'1')
g.put(24,2,'2'); g.put(12,9,'2')
g.put(1,2,'P'); g.put(10,2,'T')
for x,y in [(3,2),(20,2),(3,9),(11,6),(20,6)]: g.put(x,y,'$')
g.put(4,2,'&')
level("w3-08-crossed-wires","Crossed Wires",
 "One hand, two tools, and a hole that won't stay open for long.",
 g.rows())

# ---------------------------------------------------------------- w3-09 Guard Duty
g=G(28,13)
g.row(0,0,27,' '); g.row(1,0,27,' ')
for walk in (2,6,10):
    g.box(1,walk,26,walk,' ')
    g.row(walk+1,1,26,'#')
g.row(11,0,27,'@'); g.row(11,1,26,'#')
for x in (1,2,25,26): g.put(x,3,'@'); g.put(x,7,'@')
g.col(13,2,10,'H'); g.col(13,0,1,'S')
g.put(1,2,'1'); g.put(26,10,'1')        # top-left <-> bottom-right
g.put(26,2,'2'); g.put(1,10,'2')        # top-right <-> bottom-left
g.put(1,6,'3'); g.put(26,6,'3')         # the middle floor's two ends
g.put(4,2,'W'); g.put(22,10,'W')
for x,y in [(7,2),(20,2),(6,6),(20,6),(5,10),(17,10),(9,10)]: g.put(x,y,'$')
g.put(14,10,'&')
for x,y in [(9,2),(22,2),(17,6),(4,10)]: g.put(x,y,'0')
level("w3-09-guard-duty","Guard Duty",
 "Four guards and only one ladder. The portals are your back doors, and theirs.",
 g.rows())

# ---------------------------------------------------------------- w3-10 The Stronghold
# Snare the top guard and walk through him to portal 1, which drops you into the middle room from
# the air (no way back up). The cobblestone lies on the only path, so you'll be carrying it; the
# place to get rid of it is the trap portal 4 at the east room's end (sealing it). That frees your
# hands for the TNT. Portal 2 takes you down to the bottom corridor, where three guards come at you
# in a pack: one blast, or a trap or two in the dirt, and then the way out at the west end.
g=G(28,16)
for x in (6,9,12): g.put(x,0,' ')          # where killed guards end up
g.row(2,3,26,' ')                          # the top corridor
g.box(3,5,12,7,' ')                        # the middle room (walk row 7), entered from the air
g.box(15,5,25,7,' ')                       # the east room (walk row 7)
g.box(18,10,22,11,' ')                     # a dead drop: keep out
g.row(13,2,26,' ')                         # the bottom corridor
g.row(14,2,26,'#')
g.col(1,0,13,'S')                          # the way out, from the bottom corridor's west end
g.put(26,2,'1'); g.put(7,5,'1')            # top corridor's east end -> the air over the middle room
g.put(3,7,'2'); g.put(26,13,'2')           # middle room's west end <-> the bottom corridor's east end
g.put(12,7,'3'); g.put(15,7,'3')           # middle room <-> east room
g.put(25,7,'4'); g.put(20,10,'4')          # the east room's end -> the dead drop
g.put(5,2,'W'); g.put(10,7,'C'); g.put(18,7,'T')
for x,y in [(3,2),(18,2),(5,7),(21,7),(8,13),(16,13)]: g.put(x,y,'$')
g.put(6,2,'&')
g.put(15,2,'%')                            # the top guard, carrying gold
g.put(11,13,'0'); g.put(12,13,'0'); g.put(13,13,'0')
level("w3-10-the-stronghold","The Stronghold",
 "Every trick in the book. Most of the doors here only open one way.",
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
