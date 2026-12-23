#!/bin/bash
export LC_ALL=C.UTF-8; B=/tmp/claude-0/s/823205661381/scratchpad/breaker-cases; cd $B/cheat/native/ai
G="nice -n 10 ../rules/gradlew --no-daemon -Pkotlin.compiler.execution.strategy=in-process -p ."
$G --continue :n021:test --tests '*HonestyTest' --tests '*TwinsTest' :n022:test --tests '*HonestyTest' :n024:test --tests '*HonestTest' :n026:test --tests '*HonestyTest' > $B/night/stock-ai.txt 2>&1; echo exit $? >> $B/night/stock-ai.txt
cd ../rules; nice ./gradlew --no-daemon -Pkotlin.compiler.execution.strategy=in-process test --tests '*SightTwinTest' > $B/night/stock-rules.txt 2>&1; echo exit $? >> $B/night/stock-rules.txt; touch $B/night/done-stock
