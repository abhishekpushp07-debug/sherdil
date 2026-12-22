# Sniper Wala

## Numbers

Health 22, speed 55 px/s, radius 11 px and zero contact damage match `sniper: numbers match design`. The arrival calculation matches the export in `sniper: health table`.

## Brain

A 1.4 s lock fixes the aim point. Stepping off the line avoids the shot and rocks block it. See `sniper: brain one`, `sniper: brain two` and `sniper: brain three`.

## Look and sound

On 2026-12-22 the dark green cap, uniform and long thin rifle matched the description. The second sprite export was unchanged, sharp and centred. Both projected and overhead locks have visible gaps. The fired beam is solid. The sound map covers the marksman cues.

## Performance

The best of six 200-enemy samples had a 0.635 ms mean and 3.551 ms p99. Only that sample met 4 ms. Inspect the long tails again in P097.

## Differences

The daylight lock is now in frame 27 of the mission 5 check. The night veil dims the overhead line outside the visible area. A hidden source does not project a warning into the 3D view.
