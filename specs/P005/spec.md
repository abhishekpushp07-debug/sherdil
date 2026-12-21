# P005 Geometry and random numbers

## Why
Every aim, hit and spawn rests on these few small sums, so an unnoticed edge case would show up as strange play. Testing them once lets later phases use them without rechecking.

## Stories
1. As a player, I want aiming and hits to behave at every angle and distance so that the game feels fair.
2. As the builder, I want random draws proven within their limits so that new content cannot crash a run.
3. As the builder, I want each helper shown with an example so that I can use it without reading its code.

## Success
- Each helper has a test for its awkward cases.
- Ten thousand random draws stay inside their limits and average near the middle.
- Every written example gives the stated answer.
- All twenty missions replay exactly as before.

## Not in this phase
- No change to how any mission plays.
- No general maths library or new package.
