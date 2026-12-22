# LMG

## Numbers
The test `lmg: levels match design` compares all eight levels.
At level 1 the fixed 70 px target took 1.50 damage per second, 62.5% below the table's 4. At level 8 it took 18.00, equal to the table's 18. The single target rotating with one spoke at the same distance took 4.00 and 17.50 respectively over 60 seconds, within 15% at both levels.

## Behaviour
The tests `lmg: the ring turns between bursts` and `lmg: range and night limit` cover rotation, 300 px nominal travel and the separate trigger at 1.2 times the smaller of range and vision.

## Look and sound
The range views at levels 1, 4 and 8 show five, nine and fourteen orange streaks with pale cores in a ring. The data calls for fire_lmg, no impact sound and no vibration. The card and slot icons have a distinct box and bipod.

## Performance
The fastest of three simulations with 200 opponents had a p99 of 1.329 ms. All three fell under 4 ms.

## Differences
The level-one stationary result falls outside the table tolerance because a rotating burst can miss. The one-hit comparison uses one target moving with a spoke of the ring. Both runs use normal collision rules. No balance value changed.
