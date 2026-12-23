#!/bin/bash
# c3.sh: flanks, rushes, grenades, devices, first sight. A, M (58 only) and B
B=/tmp/claude-0/s/823205661381/scratchpad/breaker-cases; cd $B; export SPY_VARY=1 SPY_LEVELS="JAWAN SHERDIL" SPY_ONLY="follows bursts shelfPlayer waits rises shelf tank open"
for r in A B M; do SPY_RULE=$r ./count.sh x 101 120 $B/night/c3$r.txt; done; touch night/donec3
