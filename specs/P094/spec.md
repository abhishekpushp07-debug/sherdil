# P094 Speed on a real phone

## Why
Most players will use a cheap phone, and a stuttering game feels unfair. This phase measures the real phone first, fixes only what the numbers show, and writes the results down.

## Stories
1. As a player with a cheap phone, I get a smooth fight with 200 enemies so that my deaths are my own mistakes.
2. As a player, I can play for a quarter of an hour without the phone growing hot or slowing down.
3. As the owner, I can read the measured numbers in one file so that I know which phones are supported.

## Success
- On the named phone, the 200-enemy scene holds 30 rule ticks and at least 50 drawn frames a second.
- Every drawing change has a before and after number beside it.
- A 15 minute play session records battery use, heat and frame rate.
- Memory after 10 minutes is within a tenth of memory after 2 minutes.

## Not in this phase
- No new graphics library and no rewrite of the drawing code.
- No change to game rules or enemy counts.
- No speed claim without a number from the phone.
