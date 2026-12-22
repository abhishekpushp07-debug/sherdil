# Grenade

## Numbers
A fixed dummy took 10.40 damage per second at level 1, with 24 impacts in 60 seconds against the reference of 10. At level 8 the first blast of each of 40 firing cycles measured 56.00, matching the single-blast reference. All 120 impacts combined measured **168.00** on the same dummy. See `grenade: levels match design` for the input table.

## Look and sound
The overhead range shows one, two and three amber warnings at levels 1, 4 and 8 as designed. All three 112 px rings fit after widening the range camera. The growing fill shows their different fuses. Both icon sizes retain the pin. The sound rows specify lob and boom.

## Behaviour
The nearest mark has a 0.55 second fuse and a 72 px radius at level 1. At level 8 the three blasts stay at their original marks and land on ticks 17, 21 and 24. See `grenade: the blast stays where thrown` and `grenade: level 8 pattern`.

## Performance
With 200 opponents the best mean was 0.423 ms and its 99th percentile was 3.056 ms. The two other 99th percentiles exceeded 4 ms during concurrent rendering.

## Differences
Level-eight total damage exceeds the original 15% tolerance when all three blasts overlap. Review in P097. The nominal 1.25 second interval rounds to 1.2 in the table and 1.3 with JavaScript toFixed(1).
