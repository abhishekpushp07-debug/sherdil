#!/bin/bash
# setup.sh <checkout> [B] : puts the runner into a fresh checkout that holds c7ab3580 (decision 58). Never into a working branch.
# With B it also adds the trial "fire at a heard place", which SPY_RULE=B switches on.
set -e
here=$(cd "$(dirname "$0")" && pwd); cd "$1/native"
tests=firstnight/n039/src/test/kotlin/app/sherdil/firstnight
# The test names of n039 hold characters that a plain locale cannot write, and the runner needs only the pilots.
find $tests/.. -name '*.kt' ! -name Pilots.kt -delete
cp "$here/runner/Spy.kt" $tests/
cp "$here/runner/Probe.kt" ai/n021/src/main/kotlin/app/sherdil/ai/senses/
cp "$here/runner/Glimpse.kt" ai/n023/src/main/kotlin/app/sherdil/ai/fight/
cp "$here/runner/PressProbe.kt" ai/n024/src/main/kotlin/app/sherdil/ai/pressure/
cat "$here/runner/spy-task.gradle.kts" >> firstnight/n039/build.gradle.kts
sed -i '0,/    "testImplementation"(tools.output)/s//    "testImplementation"(tools.output)\n    "testImplementation"(project(":n044"))/' firstnight/n039/build.gradle.kts
[ "$2" = B ] && python3 "$here/patches/heard58.py" || true
