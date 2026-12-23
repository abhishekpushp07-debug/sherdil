#!/bin/bash
# run.sh <checkout> <first seed> <last seed> <absolute output file>
export LC_ALL=C.UTF-8 SPY_VARY=${SPY_VARY-1}; [ -z "$SPY_VARY" ] && unset SPY_VARY
cd "$1/native/firstnight" && ../rules/gradlew -q -p . :n039:spy --args="$2 $3" 2>&1 | grep -v Picked > "$4"
