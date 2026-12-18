#!/bin/bash
# Level design tools over the core rules (see tools/solver/*.java for each one's arguments).
#   tools/solve.sh build                         compile core + tools
#   tools/solve.sh Try   <level> "<route>" [x]   replay a route; any 3rd arg prints the board after each step
#   tools/solve.sh Search <level> [ban=GT] [beam=40000] [secs=60] [from="<route>"]   wide search; can prove there's no win
#   tools/solve.sh Steps <level> "<route>" [late=4]   how often the route still wins with slow reactions
#   tools/solve.sh Solve <level> <beam> <depth> [nouse]   beam search for a win
#   tools/solve.sh Watch <level> <every> <ticks> [MOVE]   print the board every n ticks
#   tools/solve.sh GuardChoice <level>           what each guard's brain would do now
# Env for Solve: PREFIX="steps" (start from), ALLCOLS=1 (every column + t<n> steps), HONEYBONUS=1.
# Levels are read from the repo every run; drop extra .txt files (variants) in $OUT/cc/goldgrabber/levels.
. "$(dirname "$0")/env.sh"
if [ "$1" = build ]; then
  rm -rf "$OUT/cc"/*.class "$OUT/cc/com" && mkdir -p "$OUT/cc"
  javac -d "$OUT/cc" $(find "$CORE_SRC" -name '*.java') "$ROOT"/tools/solver/*.java 2>&1 | grep -v Picked | head
  cp -r "$CORE_RES"/* "$OUT/cc/"
  exit
fi
[ -d "$OUT/cc" ] || "$0" build
cp -r "$CORE_RES"/* "$OUT/cc/"
cls=$1; shift; case $cls in Search|Steps) cls=com.zacmods.goldgrabber.core.$cls;; esac
java -Xmx5g -cp "$OUT/cc" "$cls" "$@" 2>&1 | grep -v Picked
