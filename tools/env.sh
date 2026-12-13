# Sourced by the other scripts: where the repo is and where builds go.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CORE_SRC="$ROOT/gold-grabber-core/src/main/java"
CORE_TEST="$ROOT/gold-grabber-core/src/test/java"
CORE_RES="$ROOT/gold-grabber-core/src/main/resources"
LEVELS="$CORE_RES/goldgrabber/levels"
OUT="${GG_TMP:-/tmp/gg}"
