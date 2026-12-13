#!/bin/bash
# Board sheet for a world: tools/previews.sh w5 out.png
. "$(dirname "$0")/env.sh"
rm -rf "$OUT/pv" "$OUT/pvpng" && mkdir -p "$OUT/pv" "$OUT/pvpng"
javac -d "$OUT/pv" $(find "$CORE_SRC" "$ROOT/gold-grabber-playtest/src/main/java" -name '*.java') "$ROOT/tools/previews/Previews.java" 2>&1 | grep -v Picked
cp -r "$CORE_RES"/* "$OUT/pv/"
java -Djava.awt.headless=true -cp "$OUT/pv" com.zacmods.goldgrabber.playtest.Previews "$OUT/pvpng" "$1" 2>&1 | grep -v Picked
python3 "$ROOT/tools/previews/sheet.py" "$OUT/pvpng" "$1" "$2"
