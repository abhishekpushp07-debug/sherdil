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

## The real night of Chowki 7

`../NightCost.kt.txt` goes into the tests of `native/watch`, with `../night-cost-watch.diff`. That diff also mends the player of the films: he walks bent low, had 30 seconds for each stretch, and since the device spots moved he never placed the second one, so the defence never ended. It plays the night with the player of the films, observes every man after each tick and draws one frame of every man, also the fallen. Milliseconds of processor time on a busy desktop, middle / 99th of 100, best of three passes, on `claude/sherdil-next` at `6d3c7301c` with the grid below. Of the four parts above only part 1 is in there. The most living foes in these nights were 8 to 10, because he shoots them as they come. For the crowd he never shoots and cannot die.

| Living foes | Rules | Observing a tick | One frame | Together |
|---|---|---|---|---|
| 5 to 9, a normal night | 0.09 / 0.98 | 0.24 / 0.78 | 0.17 / 0.39 | 0.55 / 1.95 |
| 10 to 13, crowd | 0.09 / 0.30 | 0.43 / 0.90 | 0.27 / 0.36 | 0.83 / 1.27 |
| 14 to 16, crowd, a single pass, so too high | 0.24 / 0.97 | 0.53 / 1.65 | 0.40 / 1.05 | 1.23 / 3.37 |
| 17 to 18, crowd | 0.17 / 0.53 | 0.46 / 1.15 | 0.42 / 0.88 | 1.11 / 2.23 |
| 19, crowd on Sherdil | 0.11 / 0.41 | 0.48 / 0.74 | 0.38 / 0.47 | 0.97 / 1.62 |

The parts do not add up exactly, because each has its own middle. With the guess of a phone 6 to 8 times slower, 19 men take 6 to 8 ms of the 33 ms that a frame has at 30 a second, and 10 to 13 ms in a slow tick. The picture itself, sound and the screen come on top.

## Heights through a grid

`ZoneTerrain` keeps a grid with the zones that touch each cell. The same bits come out, in the bodies and in whole nights.

| 15 foes, observing a tick | Walk through the list | Grid |
|---|---|---|
| 183 thin zones (`HILLS=1`) | 72.2 / 140.7 | 9.4 / 16.3 |
| Chowki 7, 23 zones, 5 to 9 foes | 0.34 / 1.65 | 0.24 / 0.78 |

The walk on thin zones was measured in one pass, the others in three.

## 30 men

Measured on top of the four parts at `3680a3b73`, one tick and one frame. `choices-experiment.patch` is only for measuring.

| Choice | Time | In the picture |
|---|---|---|
| Nothing left out | 0.86 / 1.09 | |
| New poses only in every second frame | 0.65 / 0.98 | seen as jerks up close; the body is 59 mm off at the middle |
| A lighter hold for everyone | 0.69 / 1.01 | under a pixel from 18 m, rare fingers up to 34 m |
| Men outside the picture not drawn | 0.41 / 0.64 | nothing but their shadows |
| The same, and a lighter hold beyond 20 m | 0.39 / 0.61 | nothing over a pixel on the body |

With all 30 in the picture the last one costs 0.73, over the 0.4 to 0.5 that is the aim. "Outside the picture" was a guess of 45 degrees to each side, so the real camera decides. Every man is still observed in every tick.

Several men who fall in one tick cost 0.3 ms each: five from one grenade take 2.0 ms, 12 to 18 ms on such a phone. Working out one fall in a tick would spread that, and is not tried.

Joined so far: part 1 in N018 `580a110e1`, part 2 in N019 `76c5300a3`. Parts 3 and 4 wait for their owners. The joined result has not been timed.
