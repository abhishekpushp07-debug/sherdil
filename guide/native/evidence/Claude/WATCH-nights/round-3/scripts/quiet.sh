#!/bin/bash
# quiet.sh tree from to out : as run.sh, but nice and with a daemon of its own, because an old daemon would not be nice
export LC_ALL=C.UTF-8 SPY_VARY=1
cd /tmp/claude-0/s/823205661381/scratchpad/breaker-cases/$1/native/firstnight
nice -n 19 ../rules/gradlew --no-daemon -Pkotlin.compiler.execution.strategy=in-process -q -p . :n039:spy --args="$2 $3" 2>&1 | grep -v Picked > $4
