#!/bin/bash
# A rough in-game picture of a board with its world's look:
#   tools/look.sh <level> out.png [yaw pitch zoom]
# Needs block face textures in $GG_FACES (default /tmp/mctex/faces; see tools/look/faces.py).
. "$(dirname "$0")/env.sh"
mkdir -p "$OUT/look"
javac -d "$OUT/look" $(find "$CORE_SRC" -name '*.java') "$ROOT/tools/look/LookPreview.java" 2>&1 | grep -v Picked
cp -r "$CORE_RES"/* "$OUT/look/"
java -Djava.awt.headless=true $GG_JAVA_OPTS -cp "$OUT/look" com.zacmods.goldgrabber.tools.LookPreview "${GG_FACES:-/tmp/mctex/faces}" "$2" "$1" "${@:3}" 2>&1 | grep -v Picked
exit 0
