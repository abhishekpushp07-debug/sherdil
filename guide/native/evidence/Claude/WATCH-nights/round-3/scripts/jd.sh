#!/bin/bash
B=/tmp/claude-0/s/823205661381/scratchpad/breaker-cases; cd $B; N=$B/night; export SPY_RULE=A SPY_LOG=1
while [ ! -f $N/done-n-COMMANDO ]; do sleep 5; done
SPY_LEVELS="JAWAN COMMANDO SHERDIL" SPY_ONLY=ducks ./quiet.sh next 101 120 $N/n-ducks.txt; touch $N/done-n-ducks
