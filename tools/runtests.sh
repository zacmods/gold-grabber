#!/bin/bash
# Run core JUnit tests without Gradle (the junit-shim fakes the bits of JUnit we use).
#   tools/runtests.sh                     every *Test class
#   tools/runtests.sh World5SolutionsTest one or more classes (short or full names)
. "$(dirname "$0")/env.sh"
rm -rf "$OUT/tests" && mkdir -p "$OUT/tests"
javac -d "$OUT/tests" $(find "$ROOT/tools/junit-shim" -name '*.java') $(find "$CORE_SRC" "$CORE_TEST" -name '*.java') 2>&1 | grep -v "Picked up" | tail -15
cp -r "$CORE_RES"/* "$OUT/tests/"
if [ $# -eq 0 ]; then
  set -- $(cd "$CORE_TEST" && ls com/zacmods/goldgrabber/core/*Test.java | sed 's/\.java//; s#/#.#g')
fi
classes=(); for c in "$@"; do case $c in *.*) classes+=("$c");; *) classes+=("com.zacmods.goldgrabber.core.$c");; esac; done
cd "$OUT/tests" && java -cp . RunTests "${classes[@]}" 2>&1 | grep -v "Picked up"
