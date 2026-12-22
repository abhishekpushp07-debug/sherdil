# S002 Naye niyam ka dhaancha

## Why
The new game needs rules in metres and seconds that can be tested without a screen. Every later feature plugs into this frame, and replays keep the player's experience from changing by accident.

## Stories
1. As a player, I want the same moves to give the same results so that my skill decides.
2. As the builder, I want a test player so that fights can be run without hands.
3. As a player, I want a game that never crashes in a long session.

## Success
- createWorld2 and step2 run the range scenario at 30 steps a second.
- npm run play2 -- range prints one result line.
- npm run golden2 and npm run bench2 pass.
- An hour of random input passes the soak test.

## Not in this phase
- No shooting, cover or enemy minds yet.
- No picture of the new world.
- The old rules in src/core are not touched.

## Scorecard criteria this phase delivers
I10.4 (text in docs/v2/SCORECARD.md)
