# Decisions

## Units are plain numbers

2026-12-21

Use plain `number` values for seconds and pixels. This keeps the code smaller, and the field comments already state the units.

Revisit this decision if mixing units causes a real bug.

## Strict flags

- `strict`
- `noUncheckedIndexedAccess`
- `noImplicitReturns`
- `noFallthroughCasesInSwitch`
- `noUnusedLocals`
- `noUnusedParameters`
- `exactOptionalPropertyTypes`

## Crowd performance

PHASE8: not needed

| Case | Simulated seconds | Peak enemies | Peak shots | Step p99 (ms) | Verdict |
| --- | ---: | ---: | ---: | ---: | --- |
| Mission 1 | 180 | 36 | 15 | 0.180 | OK |
| Mission 8 | 300 | 64 | 17 | 0.325 | OK |
| Mission 18 | 300 | 67 | 19 | 0.315 | OK |
| Mission 20 | 420 | 72 | 26 | 0.330 | OK |
| Endless | 600 | 81 | 26 | 0.259 | OK |
| Stress | 60 | 220 | 300 | 3.848 | OK |

All six cases finished below the 4 ms p99 limit in one sequential run of `node tools/bench-all.ts`. Stress left just 0.152 ms of headroom.

The run measured simulation steps only on Node v24.22.3 with an AMD EPYC 7763 and five logical cores available. It excluded drawing and sound. A slow phone may take several times longer per step. That is a guess until we measure it on a physical phone.
