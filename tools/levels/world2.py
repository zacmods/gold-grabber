import sys, os
out=sys.argv[1]
levels={}
def level(name,title,hint,rows,extra=()):
    w=len(rows[0])
    for i,r in enumerate(rows): assert len(r)==w,(name,i,len(r),w,r)
    levels[name]=(title,hint,rows,extra)

# 2-01 Pickaxe: the gold room is sealed in stone. Break in from above, dig out through its dirt floor.
level("w2-01-pickaxe","Pickaxe",
 "Walk over the pickaxe to carry it. Z or X breaks stone with it, once.",
 ["                      S ",
  " &   P        $       S ",
  "@@@@@@@@@@@@@@@@@@@@@@H@",
  "@@@@@   $   @@@@@@@@@@H@",
  "@@@@@#######@@@@@@@@@@H@",
  "@                     H@",
  "@@@@@@@@@@@@@@@@@@@@@@@@"])

# 2-02 Pick Your Spot: one pickaxe up top, the other inside the left room. Right room first = stuck.
level("w2-02-pick-your-spot","Pick Your Spot",
 "One pickaxe, one block. Look before you break.",
 ["                        S ",
  "        &   P           S ",
  "@@@@@@@@@@@@@@@@@@@@@@@@H@",
  "@@   $ P  @@@@   $   @@@H@",
  "@@########@@@@#######@@@H@",
  "@                       H@",
  "@@@@@@@@@@@@@@@@@@@@@@@@@@"])

# 2-03 Fire in the Hole: the shovel can't dig sideways, but TNT can.
level("w2-03-fire-in-the-hole","Fire in the Hole",
 "Space lights the TNT and tosses it ahead. Stand back! Its blast opens dirt, even walls.",
 ["@@@@@@@@@@@@@@@@@@@@@@S@",
  "@@@@@@@@@@@@@@@@@@@@@@S@",
  "@& T   #  $   T   #  $S@",
  "@@@@@@@@@@@@@@@@@@@@@@@@"])

# 2-04 Mind the Gap: cobblestone falls and stays. One fills a shallow pit; a deep one takes two.
level("w2-04-mind-the-gap","Mind the Gap",
 "Space drops the cobblestone in front of you. It falls, and it stays.",
 ["                         S",
  " & C     C C        $    S",
  "@@@@@@@ @@@@@@@@ @@@@@@@@@",
  "@@@@@@@@@@@@@@@@ @@@@@@@@@",
  "@@@@@@@@@@@@@@@@@@@@@@@@@@"])

# 2-05 Look Out Below: the guard waits under your ledge for you to come down. Send the TNT down first.
level("w2-05-look-out-below","Look Out Below",
 "He's waiting for you to come down. Send something down first.",
 ["@@@@@@@@@@@ @@@@@@@@@@@S@",
  "@@@@@@@@@@@@@@@@@@@@@@@S@",
  "@ & T  @@@@@@@@@@@@@@@@S@",
  "@@@@@@                 S@",
  "@   $  0           $   S@",
  "@@@@@@@@@@@@@@@@@@@@@@@@@"])

# 2-06 Hold the Door: the gold is down a dead end. He'll follow you down the ladder and corner you,
# unless you wall the corridor past the ladder first.
level("w2-06-hold-the-door","Hold the Door",
 "Go down there and he'll follow you in. Shut him out first.",
 ["S@@@@@@@@@@@@@@@@@@@@@@",
  "S & $ C  H         0  @",
  "@@@@@@@@@H@@@@@@@@@@@@@",
  "@@@@@@@@@H@@@@@@@@@@@@@",
  "@@@@@@@@@H          $ @",
  "@@@@@@@@@@@@@@@@@@@@@@@"])

# 2-07 Stone Trap: two guards, each carrying gold, and only one dirt block in the floor. The pickaxe
# makes the second trap, in stone.
level("w2-07-stone-trap","Stone Trap",
 "Two guards with your gold, one dirt block. A pickaxe can dig a trap too.",
 ["                        S",
  " & P          %  %      S",
  "@@@@@@#@@@@@@@@@@@@@@@@@@",
  "@@@@@@@@@@@@@@@@@@@@@@@@@"])

# 2-08 Bomb the Hole: two dirt blocks deep, with stone on both sides, so no double dig.
# Dig one, then drop the TNT into your hole: the blast reaches the block below it.
level("w2-08-bomb-the-hole","Bomb the Hole",
 "Too narrow to dig twice. What happens if the TNT goes off inside your hole?",
 ["                      S ",
  " &   T           $   @S ",
  "@@@@@@@@@@#@@@@@@@@@@@S@",
  "@@@@@@@@@@#@@@@@@@@@@@S@",
  "@@@@@@@@@    $        S@",
  "@@@@@@@@@@@@@@@@@@@@@@@@"])

# 2-09 Toolbox: the vault holds TNT and cobblestone, and empty hands pick up whatever they walk over.
# Break in on the left, take the TNT first, blow the wall, then come back for the cobblestone (the
# pit needs it). Break in on the right and you're stuck carrying the cobblestone with nowhere to use it.
level("w2-09-toolbox","Toolbox",
 "Empty hands grab whatever you walk over. Choose where you land.",
 ["                         S",
  "        P   &          @@S",
  "@@@@@@@@@@@@@@@@@@@@@@@@@S",
  "@@$T  C  #          $    S",
  "@@@@@@@@@@@@@@ @@@@@@@@@@@",
  "@@@@@@@@@@@@@@@@@@@@@@@@@@"])

# 2-10 Mother Lode: the whole mine, top to bottom. Wall off the top guard, blast into the vault,
# pickaxe through its floor, drop TNT on the guard waiting below, trap the last one in the dirt.
level("w2-10-mother-lode","Mother Lode",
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

# END
os.makedirs(out, exist_ok=True)
for name,(title,hint,rows,extra) in levels.items():
    with open(f"{out}/{name}.txt","w") as f:
        f.write(f"; title: {title}\n; hint: {hint}\n")
        for e in extra: f.write(f"; {e}\n")
        f.write("\n".join(r.rstrip() for r in rows)+"\n")
    print(name, len(rows[0]),"x",len(rows))
