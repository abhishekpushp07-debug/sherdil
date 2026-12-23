#!/bin/bash
# sqA.sh: column A on f61b5e348 + c7ab3580, one level after the other
B=/tmp/claude-0/s/823205661381/scratchpad/breaker-cases; cd $B; export SPY_VARY=1 SPY_RULE=A SPY_LOG=1
for l in JAWAN RANGROOT SHERDIL; do SPY_LEVELS=$l ./squad.sh x 101 120 $B/night/sqA$l.txt; touch night/donesq$l; done
