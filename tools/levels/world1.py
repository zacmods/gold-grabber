import sys, os
out=sys.argv[1]
levels = {}
def level(name, title, hint, rows, extra=()):
    w=len(rows[0])
    for i,r in enumerate(rows):
        assert len(r)==w, (name, i, len(r), w, r)
    levels[name]=(title,hint,rows,extra)

level("w1-01-run-and-climb","Run and Climb",
 "Collect all the gold, then climb the ladder that appears. Arrows or WASD to move.",
 ["                 S  ",
  "                 S  ",
  "   $      $      S  ",
  "#H##################",
  " H              $   ",
  " H       #####H#####",
  " H            H     ",
  " H &  $       H     ",
  "@@@@@@@@@@@@@@@@@@@@"])

level("w1-02-hand-over-hand","Hand Over Hand",
 "Hang from the bar and move along it. Press DOWN to let go.",
 ["S                   ",
  "S  ------------ $   ",
  "#H#            ###H#",
  " H                H ",
  " H   $       $    H ",
  " H  ###     ###   H ",
  " H                H ",
  " H                H ",
  " H&      $        H ",
  "@@@@@@@@@@@@@@@@@@@@"])

level("w1-03-dig-down","Dig Down",
 "Z digs down to your left, X to your right. Dig your way down. Holes fill back in!",
 ["              S ",
  "  &     $     S ",
  "###############H",
  "@@@@$ @@@@@@@@@H",
  "@@@@##@@@@@@@@@H",
  "@@@@ $@@@@@@@@@H",
  "@@@@##@@@@@@@@@H",
  "@@@@$ @@@@@@@@@H",
  "@@@@##@@@@@@@@@H",
  "@         $    H",
  "@@@@@@@@@@@@@@@@"])

level("w1-04-first-guard","First Guard",
 "Dig a hole in the guard's path. While he's stuck, run across his head.",
 ["                   S",
  "                   S",
  "                   S",
  "                   S",
  "                   S",
  " &     $      0   $S",
  "####################",
  "@@@@@@@@@@@@@@@@@@@@"])

level("w1-05-stepping-stone","Stepping Stone",
 "Too wide to cross alone? Let the guard fill the gap for you.",
 ["                   S",
  "                   S",
  "                   S",
  "                   S",
  "                   S",
  " &  $          0 $$S",
  "########## #########",
  "@@@@@@@@@@@@@@@@@@@@"], ["needs-guards: yes"])

level("w1-06-two-sides","Two Sides",
 "Guards on both sides. Trap one each way, then grab the gold while they're stuck.",
 ["          S           ",
  "          S           ",
  "          S           ",
  "          S           ",
  "          S           ",
  "  0    $  S&   $    0 ",
  "######################",
  "@@@@@@@@@@@@@@@@@@@@@@"])

level("w1-07-double-dig","Double Dig",
 "Two layers deep. Dig two holes side by side, drop into one, and dig again.",
 ["                 S",
  "                @S",
  "                @S",
  " &   $          @S",
  "@###############@S",
  "@@@@@@@@@@#@@@@@@S",
  "@                S",
  "@ $    $       $ S",
  "@@@@@@@@@@@@@@@@@@"])

level("w1-08-hidden-door","Hidden Door",
 "Not everything here is what it seems. Look for the block that doesn't belong.",
 [
  "                  @S",
  "                  @S",
  "                  @S",
  "                  @S",
  "                  @S",
  " &      $         @S",
  "@@@@@@@@@@@@@X@@@@@S",
  "@@@@@@@@@@     @@@@S",
  "@@@@@@@@@@  $  @@@@S",
  "@@@@@@@@@@#####@@@@S",
  "@  $  0            S",
  "@##################@",
  "@@@@@@@@@@@@@@@@@@@@"])


def grid(w,h,fill=' '):
    return [[fill]*w for _ in range(h)]
def rows_of(g): return [''.join(r) for r in g]

# 1-9 Bury Him (24x9)
g=grid(24,9,'@')
for y in range(0,9): g[y][4]='S' if y<=7 else '@'
for x in range(9,13): g[0][x]=' '            # the cage: the only open cells on the top row
for y in (2,3,4):
    for x in range(0,24):
        if x!=4: g[y][x]=' '
for x in range(1,23):
    if x!=4: g[7][x]=' '
g[8][7]='#'                                    # the only dirt in the corridor floor
g[4][8]='&'; g[4][14]='$'
g[7][21]='0'; g[7][22]='$'
level("w1-09-bury-him","Bury Him",
 "This guard has to go for good. A hole that fills in on a guard sends him far away.",
 rows_of(g))

# 1-10 Bait (22x7)
g=grid(22,7,' ')
for x in range(22): g[5][x]='@'; g[6][x]='@'
for x in range(2,6): g[5][x]=' '               # the sunken spot
g[5][12]=' '                                   # the gap only a guard can fill
g[4][6]='H'; g[5][6]='H'                       # way back up from the sunken spot
for x in range(15,21): g[2][x]='@'             # high floor
for y in (2,3,4): g[y][17]='H'
for y in range(0,5): g[y][21]='S'
g[4][9]='&'; g[4][18]='0'; g[4][20]='$'; g[1][19]='$'
level("w1-10-bait","Bait",
 "The guard won't fill the gap while you're up here with him. Give him a reason.",
 rows_of(g), ["needs-guards: yes"])

# 1-11 Gold Thief (22x11)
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
level("w1-11-gold-thief","Gold Thief",
 "That guard just took the gold. Don't let him take it somewhere you can't follow.",
 rows_of(g), ["needs-guards: yes"])

# 1-12 Chain Dig (24x8)
g=grid(24,8,' ')
for x in range(24): g[6][x]='@'; g[7][x]='@'
for x in range(6,12): g[6][x]='#'             # the only dirt
for y in range(0,6): g[y][23]='S'
g[5][2]='&'; g[5][16]='0'; g[5][17]='0'; g[5][22]='$'
level("w1-12-chain-dig","Chain Dig",
 "Two guards in a line. One hole won't stop them both.",
 rows_of(g))

# 1-13 The Gauntlet (28x16)
g=grid(28,16,'@')
for x in range(12,16): g[0][x]=' '            # cage: where buried guards end up
for y in range(0,15): g[y][27]='S'            # exit shaft on the far right
for y in (2,3):
    for x in range(0,26): g[y][x]=' '         # top floor area
for x in range(0,26): g[4][x]='#'             # top floor: dirt
for y in range(5,9):
    for x in range(1,26): g[y][x]=' '         # middle area
for y in range(4,9): g[y][24]='H'             # ladder from the top floor down to the middle
g[9][12]='X'                                  # the hidden door into the vault
for y in (10,11):
    for x in range(9,16): g[y][x]=' '         # vault
for x in range(9,16): g[12][x]='#'            # vault floor, first layer: dirt
g[13][13]='#'                                 # second layer: stone except one dirt block
for x in range(1,27): g[14][x]=' '            # bottom corridor
for x in range(1,27): g[15][x]='#'            # its floor: dirt
g[3][1]='&'; g[3][18]='0'; g[3][20]='$'
g[8][18]='$'; g[11][10]='$'; g[14][3]='$'; g[14][25]='0'
level("w1-13-the-gauntlet","The Gauntlet",
 "Everything you've learned. Take it one floor at a time.",
 rows_of(g))

os.makedirs(out, exist_ok=True)
for name,(title,hint,rows,extra) in levels.items():
    with open(f"{out}/{name}.txt","w") as f:
        f.write(f"; title: {title}\n; hint: {hint}\n")
        for e in extra: f.write(f"; {e}\n")
        f.write("\n".join(r.rstrip() for r in rows)+"\n")
    print(name, len(rows[0]),"x",len(rows))
