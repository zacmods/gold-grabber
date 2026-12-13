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

# ---------------------------------------------------------------- w5-01 Honey
# The gold is at the end of a dead end, past a guard, and there's one patch of dirt in a stone
# floor. A plain hole holds him long enough to get past, not to get back: he climbs out and
# corners you. Honey first, then dig under it: he sticks until the hole fills in on him.
g=G(24,6)
g.put(12,0,' ')                              # the cage he comes back to
g.row(2,1,22,' ')
g.col(1,0,2,'S')
g.put(7,3,'#')
g.put(2,2,'&'); g.put(3,2,'Y'); g.put(15,2,'0'); g.put(21,2,'$')
level("w5-01-honey","Honey",
 "Honey slows everyone in it. Lay it, then dig under it: a guard who falls in sticks fast until the hole fills in on him.",
 g.rows())


# ---------------------------------------------------------------- w5-02 Pour It In
# Stone floor, and the guard's coming. The pickaxe is behind you, the honey is past him. Trap him
# with the pickaxe, run over his head for the honey and pour it in on him before he climbs out.
g=G(24,6)
g.put(12,0,' ')
g.row(2,1,22,' ')
g.col(1,0,2,'S')
g.put(3,2,'P'); g.put(5,2,'&'); g.put(13,2,'Y'); g.put(17,2,'0'); g.put(22,2,'$')
level("w5-02-pour-it-in","Pour It In",
 "Honey poured into a hole sticks whoever is already in it.",
 g.rows())

# ---------------------------------------------------------------- w5-03 Wading
# Two guards wade the honey to reach you. The patch over the dirt is one sticky hole, the jar
# the other. Dig the first, then lay and dig the second as the second guard comes over.
g=G(26,6)
g.put(12,0,' '); g.put(14,0,' ')
g.row(2,1,24,' ')
g.col(1,0,2,'S')
g.put(8,3,'#'); g.put(12,3,'#')
g.put(12,2,'~')
g.row(2,16,19,'~')
g.put(3,2,'&'); g.put(5,2,'Y'); g.put(21,2,'0'); g.put(23,2,'0'); g.put(24,2,'$')
level("w5-03-wading","Wading",
 "Honey on the ground slows you as much as them, and a hole dug under it is just as sticky.",
 g.rows())
# ---------------------------------------------------------------- w5-04 Bee Line
# Both guards come up the one ladder, one behind the other. Honey the near hole; dig the far one
# early, so it fills in on the second guard before he can climb out.
g=G(24,9)
g.put(4,0,' '); g.put(20,0,' ')
g.row(2,1,22,' '); g.col(1,0,2,'S')
g.put(14,3,'#'); g.put(15,3,'#')
g.row(6,1,22,' ')
g.col(12,2,6,'H')
g.put(8,2,'&'); g.put(10,2,'Y')
g.put(9,6,'0'); g.put(21,6,'0')
for x,y in [(1,6),(22,6),(22,2)]: g.put(x,y,'$')
level("w5-04-bee-line","Bee Line",
 "Two guards are coming up that ladder, and you've one jar. A hole dug early fills in early.",
 g.rows())

# ---------------------------------------------------------------- w5-05 Slow Lane
# Guards coming up the left ladder have to wade the honey to reach you: that spreads them out.
# Two holes, dug at the right moments, and a loop round the bottom.
g=G(24,9)
g.put(6,0,' '); g.put(9,0,' '); g.put(16,0,' ')
g.row(2,1,22,' ')
g.row(6,1,22,' ')
g.col(4,2,6,'H'); g.col(19,2,6,'H')
g.col(1,0,2,'S')
g.put(10,3,'#'); g.put(11,3,'#'); g.put(13,3,'#')
g.row(2,6,8,'~')
g.put(12,2,'&')
g.put(8,6,'0'); g.put(14,6,'0'); g.put(21,6,'0')
for x,y in [(1,6),(11,6),(22,6),(22,2)]: g.put(x,y,'$')
level("w5-05-slow-lane","Slow Lane",
 "Three guards, two ladders, no jar. The honey slows them on the way to you.",
 g.rows())

# ---------------------------------------------------------------- w5-06 The Hive
# Four guards, three floors, one jar, one pickaxe (the middle floor is stone), one honey patch.
g=G(28,13)
for x in (6,9,18,21): g.put(x,0,' ')
g.row(2,1,26,' ')
g.row(6,1,26,' ')
g.row(10,1,26,' ')
g.col(4,2,6,'H'); g.col(23,2,6,'H')
g.col(13,6,10,'H')
g.col(1,0,2,'S')
g.put(10,3,'#'); g.put(11,3,'#'); g.put(16,3,'#'); g.put(17,3,'#')
g.row(2,6,8,'~')
g.put(15,7,'#'); g.put(15,6,'~')
g.put(19,2,'Y'); g.put(8,6,'P'); g.put(14,2,'&')
g.put(10,6,'0'); g.put(20,6,'0'); g.put(5,10,'0'); g.put(22,10,'0')
for x,y in [(26,2),(1,6),(26,6),(1,10),(26,10),(13,2)]: g.put(x,y,'$')
level("w5-06-the-hive","The Hive",
 "Four guards, three floors. Every guard you stick is one fewer to dodge.",
 g.rows())
for name,(title,hint,rows,extra) in levels.items():
    if only and name not in only: continue
    with open(os.path.join(out,name+".txt"),"w") as f:
        f.write(f"; title: {title}\n; hint: {hint}\n")
        for e in extra: f.write(f"; {e}\n")
        f.write("\n".join(r.rstrip() for r in rows)+"\n")
    print(name); print("\n".join(rows))
