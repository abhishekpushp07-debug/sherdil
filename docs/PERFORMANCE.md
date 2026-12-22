# Performance

## Weapon range results

Measured on 2026-12-22 UTC with `node tools/range.ts all`. Values are damage per second over 60 simulated seconds in the practice range.

| Weapon | Level 1 | Level 4 | Level 8 |
| --- | ---: | ---: | ---: |
| `insas` | 20.85 | 180.00 | 513.20 |
| `lmg` | 1.50 | 7.50 | 27.25 |
| `sniper` | 60.00 | 320.00 | 1198.50 |
| `grenade` | 10.40 | 62.05 | 246.40 |
| `mortar` | 15.33 | 81.07 | 360.42 |
| `bofors` | 31.67 | 120.75 | 341.67 |
| `bayonet` | 6.13 | 25.25 | 51.60 |

Every measured level 8 value exceeded its level 4 value.

## Hot spots

- `updateEnemies` in `src/core/foes.ts` — 21.49%
- `walk` in `src/core/foes.ts` — 18.38%
- `step` in `src/core/sim.ts` — 14.94%
- `separate` in `src/core/foes.ts` — 8.95%
- `updateShots` in `src/core/combat.ts` — 6.74%

All five functions belong to the game's simulation code.

Garbage collection took 4.38% of sampled time. The percentages measure self time across one Node CPU profile of `tools/bench.ts 21 600 --alive` on 2026-12-22 UTC. Each sample interval counts once toward the active function. The denominator includes all sampled time.

## Visible allocations by mission

Measured sequentially with `node tools/allocs.ts <mission|endless> <seconds> [--alive]`. Each case used the bot, the expected mission loadout, and seed 1999. `--alive` restores full health before each step. The runner starts a fresh world with the next seed if a run ends early, and all five cases reached their target in one run each.

The counter samples new object and array identities in tracked world lists after each rule step. Card choices count as sampled steps and only playing ticks advance the measured duration. The timer wraps the rule step alone.

| Case | Simulated seconds | Mode | Playing ticks | Sampled steps | Mean new identities | Highest new identities | Rule ms per step |
| --- | ---: | --- | ---: | ---: | ---: | ---: | ---: |
| Mission 1 | 180 | Natural | 5400 | 5411 | 6.617 | 26 | 0.03830 |
| Mission 8 | 300 | Natural | 9000 | 9019 | 7.545 | 55 | 0.12214 |
| Mission 18 | 300 | `--alive` | 9000 | 9020 | 8.093 | 61 | 0.14752 |
| Mission 20 | 420 | `--alive` | 12600 | 12623 | 8.839 | 67 | 0.10846 |
| Endless | 600 | `--alive` | 18000 | 18027 | 8.420 | 71 | 0.11006 |

The count misses short-lived temporary objects that disappear before sampling.
Mission 20 was busiest on average at 8.839 new identities per step, and Endless had the highest single-step count at 71.

## Phase 8

PHASE8: not needed

The decision run in P007.24 measured stress p99 at 3.848 ms, within the 4 ms limit. Following that decision, P008.02 through P008.24 are skipped. Their checklist marks only acknowledge the skip. They do not represent work delivered.

The earlier P007.15 check measured 5.576 ms with the same 220 enemies and 300 shots. The 1.728 ms difference between runs exceeds the 0.152 ms margin on the decision run. Neither result establishes sustained phone performance. Keep this variation in view when profiling a handset. No optimization or change to the rules is attributed to that difference.
