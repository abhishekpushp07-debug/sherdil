#!/bin/bash
B=/tmp/claude-0/s/823205661381/scratchpad/breaker-cases; cd $B; N=$B/night; export SPY_RULE=A SPY_LOG=1 SPY_LEVELS=JAWAN
SPY_ONLY="oneFollows oneStays" ./quiet.sh mark 101 140 $N/one.txt; touch $N/done-one
