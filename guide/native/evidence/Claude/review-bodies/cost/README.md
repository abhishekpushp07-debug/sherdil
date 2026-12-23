# The same poses for a third less

Four parts, one for each owner, proved together on `claude/sherdil-next` at `3680a3b73`: every bone, every palette number and part of the foes' gun frames have equal bits, with 15, 30 and 60 foes, three seeds, on flat ground and on low steps. 461 tests of `actors` and `cues` passed. The parts were not proved one at a time, nor on later commits.

Bench: `../Bodies.kt.txt`. Milliseconds of processor time on a busy desktop, median / p99, best of seven passes. No phone has measured it.

| 1 soldier and 30 foes | Before | After |
|---|---|---|
| One tick and one frame | 1.290 / 1.574 | 0.846 / 1.062 |
| of it: observing a tick | 0.476 / 0.656 | 0.205 / 0.340 |
| of it: foes in a frame | 0.683 / 0.859 | 0.533 / 0.672 |
| Garbage | 3.08 MB | 1.87 MB |

With 15 foes: 0.705 / 0.837 before, 0.428 / 0.508 after. The aim is 0.4 to 0.5 ms here, for 3 ms on a phone that is 6 to 8 times slower. So 15 foes meet it at the median and 30 do not.

Part 3 needs part 1 (`Pose.turn`). Part 4 needs part 2 (`Walker.sample` with `arms`).
