#!/bin/bash
B=/tmp/claude-0/s/823205661381/scratchpad/breaker-cases; cd $B; N=$B/night; export LC_ALL=C.UTF-8
TW= SPY_LEVELS="COMMANDO SHERDIL" SPY_ONLY="staysUp shelfPlayer" ./ch.sh 101 120 $N/runs.txt; touch $N/done-runs
SPY_LEVELS="JAWAN COMMANDO SHERDIL" SPY_ONLY="staysUp shelfPlayer waits open follows" ./ch.sh 101 105 $N/ch-none.txt; touch $N/done-ch-none
for m in none kept dash moveup shots blur flank look push throw heal aim; do
 export CHEAT=$m
 [ $m != none ] && SPY_LEVELS=COMMANDO SPY_ONLY="waits follows" ./ch.sh 101 103 $N/ch-$m.txt
 [ $m != aim ] && (cd cheat2/native/ai; nice ../rules/gradlew --no-daemon --continue -Pkotlin.compiler.execution.strategy=in-process -p . :n024:cleanTest :n026:cleanTest :n024:test --tests '*HonestTest' :n026:test --tests '*HonestyTest' -i > $N/ho-$m.txt 2>&1)
 touch $N/done-ch-$m-all
done
touch $N/done-chall
