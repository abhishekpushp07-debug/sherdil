# S002 evidence

## Phase success criteria

1. `createWorld2` constructs a seeded `range` world. The named world test checks its placement and independent data. The named step test advances that world 30 ticks and measures 2.2 m of walking in one simulated second. [World test](../../test/core2/world.test.ts) · [Step test](../../test/core2/step.test.ts)
2. `npm run play2 -- range` exited 0 and printed one result line, `range seed 1 ticks 36000 status playing fp 36000:playing:1:3000:11000:100:stand:1177413252`. The CLI test compares that shorthand with explicit seed 1 and checks explicit ranges and invalid seeds. [CLI test](../../test/core2/play2.test.ts)
3. `npm run golden2` passed with 2 passes and 0 failures in S002.19. `npm run bench2` exited 0 in S002.22 and printed `bench2 foes 200 items 400 p99 0.022792999999978747 ms budget 4`. The benchmark measures the current core2 simulation on the crowd fixture. Visuals and enemy AI are outside its measurement. [Golden replays](../../test/golden2.test.ts) · [Crowd benchmark](../../tools/bench2.ts)
4. `npm run test:one -- "soak: an hour of random input never breaks the world"` passed with 1 pass and 0 failures. The test advanced `range` through 108,000 real ticks at 30 Hz across multiple seeds and ran 3,600 scheduled validity checks. [Soak test](../../test/core2/soak.test.ts)

## Scorecard

- The soak test supplies local evidence for I10.4 for one simulated hour on `range`. I10.4 is the only player-facing criterion with new evidence in S002. [Scorecard evidence](../../docs/v2/SCORE.md)
- `npm run score` exited 0 with `met 20 / 360 (guide count, includes inferred entries)`, `inferred 19 / 360`, and `verified 0 / 360`. The CLI counts recorded rows and does not independently verify the underlying evidence.

## S002.25 gate

- `GOMAXPROCS=2 npm run gate` exited 0 and ended with `GATE PASSED: 6 of 6 checks`. Typecheck and constitution passed. The test suites passed 2,098 of 2,098 in `npm test`, 21 of 21 in core2, 2 of 2 in golden2, 16 of 16 in app2, and 2 of 2 in the selector suite. Full log at `/workspace/scratch/s2/gate-S002-1.log`.
