import sys, os
out=sys.argv[1]
levels={}
def level(name,title,hint,rows,extra=()):
    w=len(rows[0])
    for i,r in enumerate(rows): assert len(r)==w,(name,i,len(r),w,r)
    levels[name]=(title,hint,rows,extra)

# World 2 teaches its three tools in two boards; the rest are puzzles with them. Quarry onwards is in
# regular.py.

# 2-1 Pick and Stone: cobblestone first (the pickaxe sits beyond it, and full hands walk over it), into
# the gap; the pickaxe breaks into the gold room; out through its dirt floor; the guard below is
# trapped twice, there and back.
level("w2-01-pick-and-stone","Pick and Stone",
 "You carry one thing at a time: walk over it with empty hands to pick it up. Space drops cobblestone in front of you; it falls and stays, to fill a gap or wall someone out. With the pickaxe, Z or X breaks stone, once.",
 [" "*20+"@S",
  "@$&C     P"+" "*9+"$@S",
  "@"*7+" "+"@"*12+"@S",
  "@"*9+"    $"+"@"*6+"@S",
  "@"*9+"#####"+"@"*6+"@S",
  "@ $ 0"+" "*16+"S",
  "@"+"#"*20+"@",
  "@"*22])

# 2-2 Fire in the Hole: TNT tossed off the ledge lands on the guard waiting below (he comes back in the
# cage at the top); the second TNT opens the dirt wall.
level("w2-02-fire-in-the-hole","Fire in the Hole",
 "Space lights the TNT and tosses it ahead. The blast opens dirt and catches anyone near it, you included, so stand back. A guard caught in it is sent away.",
 ["@"*11+" "+"@"*11+"S@",
  "@"*23+"S@",
  "@ & T  "+"@"*16+"S@",
  "@@@@@@  "+"@"*15+"S@",
  "@   $  0  T   #    $   S@",
  "@"*25])

# 2-3 Stone Trap: two guards, each carrying gold, and only one dirt block in the floor. The pickaxe
# makes the second trap, in stone.
level("w2-03-stone-trap","Stone Trap",
 "Two guards with your gold, one dirt block. A pickaxe can dig a trap too.",
 ["                        S",
  " & P          %  %      S",
  "@@@@@@#@@@@@@@@@@@@@@@@@@",
  "@@@@@@@@@@@@@@@@@@@@@@@@@"])

# 2-4 Bomb the Hole: two dirt blocks deep, with stone on both sides, so no double dig.
# Dig one, then drop the TNT into your hole: the blast reaches the block below it.
level("w2-04-bomb-the-hole","Bomb the Hole",
 "Too narrow to dig twice. What happens if the TNT goes off inside your hole?",
 ["                      S ",
  " &   T           $   @S ",
  "@@@@@@@@@@#@@@@@@@@@@@S@",
  "@@@@@@@@@@#@@@@@@@@@@@S@",
  "@@@@@@@@@    $        S@",
  "@@@@@@@@@@@@@@@@@@@@@@@@"])

# 2-5 Mother Lode: the whole mine, top to bottom. Wall off the top guard, blast into the vault,
# pickaxe through its floor, drop TNT on the guard waiting below, trap the last one in the dirt.
level("w2-05-mother-lode","Mother Lode",
 "The whole mine, top to bottom. Think about each tool before you pick it up.",
 ["@@@@@@@@@@@@@ @@@@@@@@@@@@@S",
  "@@@@@@@@@@@@@@@@@@@@@@@@@@@S",
  "@ & $ C   H         0     @S",
  "@@@@@@@@@@H@@@@@@@@@@@@@@@@S",
  "@@@@@@@@@@H@@@@@@@@@@@@@@@@S",
  "@   T     H      #  $ P   @S",
  "@@@@@@@@@@@@@@@@@@@@@@@@@@@S",
  "@@@@@@@@@@@@@@@@@@        @S",
  "@@@@@@@@@@@@@@@@@  T      @S",
  "@@@@@@@@@@@@@@@@@ @@@@@@@@@S",
  "@@@@@@@@@@@@@@@@@ @@@@@@@@@S",
  "@0 $        $    0         S",
  "@@@@@@@@#@@@@@@@@@@@@@@@@@@@"])


os.makedirs(out, exist_ok=True)
for name,(title,hint,rows,extra) in levels.items():
    with open(f"{out}/{name}.txt","w") as f:
        f.write(f"; title: {title}\n; hint: {hint}\n")
        for e in extra: f.write(f"; {e}\n")
        f.write("\n".join(r.rstrip() for r in rows)+"\n")
    print(name, len(rows[0]),"x",len(rows))
