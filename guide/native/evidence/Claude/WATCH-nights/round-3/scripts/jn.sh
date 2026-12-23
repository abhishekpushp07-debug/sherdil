#!/bin/bash
B=/tmp/claude-0/s/823205661381/scratchpad/breaker-cases; cd $B; N=$B/night; export SPY_RULE=A SPY_LOG=1
while [ ! -f $N/done-d-a68-2 ] || [ ! -f $N/done-d-c68-2 ]; do sleep 5; done
for l in SHERDIL COMMANDO; do SPY_LEVELS=$l SPY_ONLY="shelfPlayer bursts staysUp waits open shelf follows" ./quiet.sh next 101 120 $N/n-$l.txt; touch $N/done-n-$l; done
