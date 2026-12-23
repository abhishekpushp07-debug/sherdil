#!/bin/bash
# ab.sh "LEVELS" suffix : columns A (50f46b419 as it is) and B (heard.py on) into night/ab{A,B}suffix.txt
B=/tmp/claude-0/s/823205661381/scratchpad/breaker-cases; cd $B
export SPY_VARY=1 SPY_LEVELS="$1"
SPY_RULE=A ./next.sh x 101 120 $B/night/abA$2.txt
SPY_RULE=B ./next.sh x 101 120 $B/night/abB$2.txt
touch night/doneab$2
