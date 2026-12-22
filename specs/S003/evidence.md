# S003 evidence

S003.22 | WATCH: npm run watch -- stance 5 | out/watch/stance.mp4, out/watch/stance-sheet.png | Standing at 0.4 s, crouched at 0.8 s, prone at 2.2 s, standing again at 3.7 s. Reviewed each transition and ground contact across 150 frames. No pose pops or boots or knees below the ground line.

## Phase success criteria

1. `move: push picks walk or run`, `move: sprint needs standing and a strong push`, and `move: crouch and prone speeds` measure 2.2, 4.2, 6.0, 1.3, and 0.6 m/s through the simulation. [Step tests](../../test/core2/step.test.ts) · [Movement tests](../../test/core2/move.test.ts)
2. `move: crouch takes 0.25 s` and `move: prone takes 0.6 s and can be reversed` verify that each change completes at tick 8 or 18. At 30 Hz these are 8/30 s (approximately 0.267 s, rounding the 0.25 s design up to a whole tick) and 18/30 s (0.6 s). [Movement tests](../../test/core2/move.test.ts)
3. `stamina: empty means no sprint for 1.5 s` verifies that holding sprint produces run gait for 45 ticks after exhaustion, with refill continuing and sprint resuming on tick 46. [Stamina tests](../../test/core2/stamina.test.ts)
4. `move: sprint never passes a thin wall` checks 72 headings for 60 ticks each against 0.1 m walls, including diagonal corners, and verifies substep distances and separation passes. `move: a corner holds without jitter` verifies arrival and stability for 90 ticks. [Movement tests](../../test/core2/move.test.ts)
5. `npm run watch -- stance 5` produces `out/watch/stance.mp4` and `out/watch/stance-sheet.png`. The S003.22 five-second, 150-frame clip shows the soldier standing, crouching, going prone, and rising with continuous poses and ground contact.

## Supporting checks

- `npm run bench2` exited 0 in S003.23 with `bench2 foes 200 items 400 p99 0.19676800000002004 ms budget 4 bumps 9`. The sample measured 3,000 timed ticks of the current simulation. [Crowd benchmark](../../tools/bench2.ts)
- S003.24 explained all three snapshot differences by the new gait speeds, stance changes, bounds, and movement fingerprint fields. After one refresh, two runs of `npm run golden2` without update mode each passed 2 tests with 0 failures, including the negative control. [Golden replays](../../test/golden2.test.ts)
- S003 required 11 missing-file repairs. The omitted files covered data placement, initialization, and shared geometry. [Repair log](../../docs/REPAIRS.md)

## Scorecard

- C3.3 earned local evidence through the stance-timing tests and the S003.22 animation clip.
- B6.1 remains partial pending playable roll and climb actions that use the tested costs.
- B6.2 remains partial pending playable rolling that uses the tested eligibility gate.
- B6.3 remains partial pending equipment input to the tested stamina multipliers.
- C3.1 remains partial pending simulated effects for the tested visibility and accuracy values. [Scorecard evidence](../../docs/v2/SCORE.md)
- `npm run score` exited 0 with `met 21 / 360 (guide count, includes inferred entries)`, `inferred 19 / 360`, and `verified 0 / 360`. The CLI reports recorded guide entries and separate independent verification, while C3.3 has local test and capture evidence above.

## S003.25 gate

- `GOMAXPROCS=2 npm run gate` exited 0 and ended with `GATE PASSED: 6 of 6 checks`. Typecheck and constitution passed. The suites passed 2,099 of 2,099 in `npm test`, 41 of 41 in core2, 2 of 2 in golden2, and 17 of 17 in app2. The build produced `out/sherdil.html` (4,115 KB). Full log at `/workspace/scratch/s2/gate-S003-1.log`.
