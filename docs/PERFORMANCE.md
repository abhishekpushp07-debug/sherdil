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
