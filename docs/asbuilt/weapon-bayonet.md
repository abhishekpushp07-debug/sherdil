# Bayonet Ghera

## Numbers
Over 60 seconds, a stationary target at 70 px took **6.13** damage per second at level one and **51.60** at level eight. A target following one blade took 21.87 and 90.00 against reference values of 24 and 100. The inputs are checked in `bayonet: levels match design`.

## Look and sound
As designed, two, four and six pale bars orbit at levels 1, 4 and 8. The overhead range shows every brown grip and new dark outline against snow. The card icon has a steel highlight and guard. The blade cue requires contact.

## Behaviour
The angle advances 3.2 radians per second even without the weapon. At level eight the blade centre is 88 px away. A target of radius 12 can touch the 18 px blade out to 118 px. See `bayonet: waits with no target` and `bayonet: range and night limit`.

## Performance
All three 200-opponent trials passed the 4 ms 99th-percentile budget. The best averaged 0.455 ms with a 3.348 ms 99th percentile. The longest individual tick across all runs took 100.713 ms.

## Differences
A fixed target misses the continuous-contact tolerance at both levels. Review in P097. In ten seconds the base, Gussa, Goli and carrying variants trigger 28, 50, 43 and 15 times because cooldowns end on whole simulation ticks.
