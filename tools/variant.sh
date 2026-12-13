#!/bin/bash
# Make a variant of a level for the solver (not in the repo):
#   tools/variant.sh w5-03-wading nojar 'r=[[(" " if c=="Y" else c) for c in row] for row in r]'
# then: tools/solve.sh Solve nojar 400 30   (r is the list of rows, each a list of chars)
. "$(dirname "$0")/env.sh"
mkdir -p "$OUT/cc/goldgrabber/levels"
python3 - "$LEVELS/$1.txt" "$OUT/cc/goldgrabber/levels/$2.txt" "$3" <<'PY'
import sys
lines = open(sys.argv[1]).read().split("\n")
meta = [l for l in lines if l.startswith(";")]; r = [list(l) for l in lines if not l.startswith(";")]
exec(sys.argv[3])
open(sys.argv[2], "w").write("\n".join(meta + ["".join(x) for x in r]))
PY
