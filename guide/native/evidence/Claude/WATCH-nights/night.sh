#!/bin/bash
# night.sh metres from to out  (SPY_VARY, SPY_ONLY from outside)
export LC_ALL=C.UTF-8 SPY_NIGHT=$1
cd /tmp/claude-0/s/823205661381/scratchpad/breaker-cases/nighttree/native/firstnight
../rules/gradlew -q -p . :n039:spy --args="$2 $3" 2>&1 | grep -v Picked > $4
