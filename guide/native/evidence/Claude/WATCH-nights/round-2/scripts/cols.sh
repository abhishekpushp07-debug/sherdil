#!/bin/bash
# cols.sh "LEVELS" suffix : the four columns
B=/tmp/claude-0/s/823205661381/scratchpad/breaker-cases; cd $B
export SPY_VARY=1 SPY_LEVELS="$1" SPY_ONLY="yard staysUp shelfPlayer varies waits bursts moves"
./night.sh 40 101 120 $B/night/col1$2.txt
SPY_MUZZLE=1 ./night.sh 40 101 120 $B/night/col2$2.txt
SPY_MUZZLE=1 SPY_RULE=H ./night.sh 40 101 120 $B/night/col3$2.txt
SPY_RULE=F ./night.sh 40 101 120 $B/night/col4$2.txt
touch night/done$2
