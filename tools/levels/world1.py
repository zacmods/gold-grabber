import sys, os
out=sys.argv[1]
levels = {}
def level(name, title, hint, rows, extra=()):
    w=len(rows[0])
    for i,r in enumerate(rows):
        assert len(r)==w, (name, i, len(r), w, r)
    levels[name]=(title,hint,rows,extra)

# World 1 teaches the whole basic game in three boards, then plays it. The rest of the world is in
# regular.py (Dig Site, One Way Down, Switchback, Rope Bridge, Crossfire).

# 1-1 Ground Rules: moving, ladders, a bar over a pit, digging down through two pockets, holes filling
# back in. The right-hand ledge is only reachable along the bar; the chamber below it only by digging.
level("w1-01-ground-rules","Ground Rules",
 "Arrows or WASD move and climb. Hang from a bar; DOWN lets go. Z and X dig down to your left and right, and holes fill back in. Take all the gold, then climb the ladder that appears.",
 ["                    @S@",
  "    $  H--------$   @S@",
  "@@@@@@@H        @##@@S@",
  "@@@@@@@H        @$ @@S@",
  "@@@@@@@H        @##@@S@",
  "@@@@@@@H        @    S@",
  "@@@@@@@H        @    S@",
  "@@@@@@@H        @    S@",
  "@ &  $ H    $   @  $ S@",
  "@@@@@@@@@@@@@@@@@@@@@@@"])

# 1-2 Heads Up: trap the guard to cross him on the top floor; then he follows you down. The lower
# corridor has one dirt block: dig it as soon as you're past it, and he falls in late enough to be
# buried. He comes back in the sealed cage at the top. Dug late, he climbs out and corners you.
level("w1-02-heads-up","Heads Up",
 "Dig in a guard's path: he falls in, and you can run across his head. He climbs out soon, but if the hole fills in while he's still in it, he's sent away. So dig early.",
 ["@"*10+" "*4+"@"*9+"S",
  "@"*23+"S",
  "@ &    $        0   $ @S",
  "@@"+"#"*19+"H@S",
  "@"*21+"H@S",
  "@ $"+" "*18+"H S",
  "@"*19+"#"+"@"*4])

# 1-3 Below the Surface: the top floor's second layer has one dirt block (a double dig), and the room
# below has one fake block (X) over the vault. Take the room's gold before you find it.
level("w1-03-below-the-surface","Below the Surface",
 "Two layers of dirt? Dig two holes side by side, drop into one and dig again. And not every block is what it seems.",
 [" "*19+"@S",
  " &   $"+" "*11+"$ @S",
  "@"+"#"*18+"@S",
  "@"*10+"#"+"@"*8+"@S",
  "@  $"+" "*15+"@S",
  "@"*13+"X"+"@"*5+"@S",
  "@"*11+"  $     "+" S",
  "@"*21])

def grid(w,h,fill=' '):
    return [[fill]*w for _ in range(h)]
def rows_of(g): return [''.join(r) for r in g]

# 1-4 Bait (22x7)
g=grid(22,7,' ')
for x in range(22): g[5][x]='@'; g[6][x]='@'
for x in range(2,6): g[5][x]=' '               # the sunken spot
g[5][12]=' '                                   # the gap only a guard can fill
g[4][6]='H'; g[5][6]='H'                       # way back up from the sunken spot
for x in range(15,21): g[2][x]='@'             # high floor
for y in (2,3,4): g[y][17]='H'
for y in range(0,5): g[y][21]='S'
g[4][9]='&'; g[4][18]='0'; g[4][20]='$'; g[1][19]='$'
level("w1-04-bait","Bait",
 "A guard who falls into a gap fills it, and you can walk across him. But he won't drop in while you're up here with him. Give him a reason.",
 rows_of(g), ["needs-guards: yes"])

# 1-5 Gold Thief (22x11)
g=grid(22,11,' ')
for x in range(22): g[10][x]='@'
for x in range(1,21): g[9][x]='#'            # main floor: dirt, for trapping
g[9][0]='@'; g[9][21]='@'
for x in range(4,20): g[1][x]='@'            # ledge ceiling
g[2][4]='@'; g[2][19]='@'                     # ledge walls
for x in range(5,19): g[3][x]='@'            # ledge floor...
g[3][8]=' '; g[3][17]=' '                     # ...with two gaps: the pit (8) and the way down (17)
for y in range(3,7): g[y][7]='@'; g[y][9]='@' # pit walls
g[7][8]='@'                                   # pit bottom: a guard landing at (8,6) is stuck
for x in range(1,6): g[7][x]='@'              # the starting platform, level with the pit bottom
for y in range(0,9): g[y][21]='S'
g[6][2]='&'; g[6][4]='$'
g[2][13]='%'
level("w1-05-gold-thief","Gold Thief",
 "Guards pick up gold, and let go of it when they're trapped. That one just took some: don't let him take it somewhere you can't follow.",
 rows_of(g), ["needs-guards: yes"])

os.makedirs(out, exist_ok=True)
for name,(title,hint,rows,extra) in levels.items():
    with open(f"{out}/{name}.txt","w") as f:
        f.write(f"; title: {title}\n; hint: {hint}\n")
        for e in extra: f.write(f"; {e}\n")
        f.write("\n".join(r.rstrip() for r in rows)+"\n")
    print(name, len(rows[0]),"x",len(rows))
