#!/bin/bash
B=/tmp/claude-0/s/823205661381/scratchpad/breaker-cases; cd $B; N=$B/night; export SPY_RULE=A SPY_LOG=1 SPY_LEVELS=JAWAN
SPY_ONLY="marks hut" ./quiet.sh mark 101 140 $N/mk.txt; touch $N/done-mk
SPY_NODEVICE=1 SPY_ONLY="marks" ./quiet.sh mark 101 140 $N/mkno.txt; touch $N/done-mkno
