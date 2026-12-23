#!/bin/bash
# ch.sh from to out : night twins with audit in tree cheat2
export LC_ALL=C.UTF-8 SPY_RULE=A SPY_LOG=1 SPY_VARY=1 SPY_TWINS=${TW-1}
[ -z "$SPY_TWINS" ] && unset SPY_TWINS
cd /tmp/claude-0/s/823205661381/scratchpad/breaker-cases/cheat2/native/firstnight
nice ../rules/gradlew --no-daemon -Pkotlin.compiler.execution.strategy=in-process -q -p . :n039:spy --args="$1 $2" 2>&1 | grep -v 'Picked up' > $3
