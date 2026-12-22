# Mortar

## Numbers
On one fixed dummy over 60 seconds, 16 level-one blasts measured 10.67 damage per second against 11. At level eight the first blast of each of 25 volleys measured 52.08 against 52. All 100 hits together measured **208.33**. The inputs are checked in `mortar: levels match design`.

## Look and sound
As designed, levels 1, 4 and 8 show one, two and four amber warning circles on the overhead range. At the same scale all four 126 px outlines are wider than the top grenade. The compact icon keeps the tube and stand. The sound rows specify whistle and boom.

## Behaviour
The mortar selects from enemies within 540 px in daylight. At level eight the fuses are 0.90, 1.05, 1.20 and 1.35 seconds. See `mortar: shells land 0.15 s apart` and `mortar: range and night limit`.

## Performance
With 200 opponents the best run averaged 0.503 ms per tick. The 99th percentile was 3.974 ms. The other two exceeded 4 ms.

## Differences
All four shells can select the same enemy. Actual level-eight damage falls outside the table tolerance in that case. Review in P097. The cooldown and impact values are unchanged.
