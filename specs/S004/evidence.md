# S004 evidence

## Phase success criteria

1. `los: crouched behind low cover is unseen` verifies that low cover hides a crouching soldier, and `los: a high boulder hides, a low rock seen over` verifies standing sight against both heights. `bot: hides where no foe can see` starts with two foes that both see the soldier and exercises walking around a boulder and crouching at the nearer of two low-cover spots. Each fixture remains unseen for the final second of 300 live ticks. [Sight tests](../../test/core2/los.test.ts) · [Bot test](../../test/core2/bot.test.ts)
2. `los: stone and sandbags stop every round` runs all 12 designed weapon penetration values and class 4 through `bulletPath`. Stone and sandbags block each intersecting shot with zero remaining scale, and shots above the cover pass. Live firing is outside this phase. [Bullet path tests](../../test/core2/los.test.ts) · [Weapon designs](../../design2/weapons.json)
3. `vision: weather sets the range` tests all six weather settings against the design table. The clear, fog, night, and blizzard factors are 1, 0.6, 0.5, and 0.4, respectively, on both soldier and foe ranges. [Vision tests](../../test/core2/vision.test.ts)
4. S004.22 reviewed `out/see/sight.png`, reproduced with `npm run see -- sight`. Four east-facing foe cones are visible. Solid green rays reach open foes 6 and 7, and dashed red rays reach foes 4 and 5 behind the high boulder and brick wall. Cover labels and heights are readable at full and half size. [Debug renderer](../../src/render/debug2.ts) · [Sight scenario](../../src/core2/scenarios/sight.ts)
5. S004.28 ran `GOMAXPROCS=2 npm run bench2` on the seeded crowd of 200 foes and 400 items, with 300 warm-up ticks and 3,000 live timed ticks. The all-standing baseline failed at 5.590 ms p99 with 180,000 visible lines and zero blocked. The mixed standing and prone run passed at 2.408 ms p99 against the 4 ms budget, with 9 cover bumps and 60 sight lines each timed tick. The traces accounted for 34.06% of timed work and recorded 167,189 visible and 12,811 blocked lines. The benchmark measures the simulation and sight traces in this workspace. [Crowd benchmark](../../tools/bench2.ts)

## Supporting checks

- S004.24 checked the three range replay fingerprints before the refresh. The refresh rewrote byte-identical snapshots, and two subsequent runs with updates disabled passed 2 tests with 0 failures each, including the changed-fingerprint control. [Golden replay tests](../../test/golden2.test.ts) · [Golden snapshots](../../test/golden2.json)
- S004 required five missing-file repairs to keep numeric tuning in the shared data table. They covered the target-side cover distance, ground-height threshold, penetration multiplier, cover grid cell size, and lamp radius. [Repair log](../../docs/REPAIRS.md)

## Scorecard

- B7.1 moved from inferred baseline to local test evidence. C3.4 and E1.1 have local evidence from sight, movement, and cover table tests.
- D8.3 remains partial until live firing uses the tested `bulletPath` rules. E8.1 remains partial until live shooting uses the tested height factor for accuracy and range. [Scorecard evidence](../../docs/v2/SCORE.md)
- `npm run score` exited 0 with `met 23 / 360 (guide count, includes inferred entries)`, `inferred 18 / 360`, and `verified 0 / 360`. The score tool's independent verification count is separate from the local test and capture evidence.

## S004.25 gate

- `GOMAXPROCS=2 npm run gate` exited 0 and ended with `GATE PASSED: 5 of 5 checks`. Typecheck and constitution passed. The suites passed 2,099 of 2,099 in `npm test`, 66 of 66 in core2, and 2 of 2 in golden2. The build produced `out/sherdil.html` (4,115 KB). Full log at `/workspace/scratch/s2/gate-S004-1.log`.
