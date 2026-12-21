# Determinism

## One playing tick

`step` clears the previous events, increments the tick counter, and computes elapsed time at 30 ticks per second before running this sequence.

1. Move the soldier with `movePlayer`.
2. Decrease the remaining Gussa, Goli, Roshni reveal, and Tiranga durations, stopping each at zero.
3. Restore health from the Dawai passive, up to maximum HP.
4. Fire the soldier's weapons with `fireWeapons`.
5. Update the Saathi with `updateSaathi`.
6. Spawn enemy waves with `spawnWaves`.
7. Update enemy behavior with `updateEnemies`.
8. Advance shots and resolve their hits with `updateShots`.
9. Advance blast fuses and resolve detonations with `updateBlasts`.
10. Remove enemies whose HP is zero or lower.
11. Move and collect pickups with `updatePickups`.
12. Run the mission's timed scripts with `updateScript`.
13. Update objective progress and check the goal with `updateGoal`.
14. If the soldier has zero HP or less and the mission is still playing, record a loss.
15. Check for a level-up with `checkLevelUp`.

While the world is `choosing`, `step` waits for a card index. A valid selection applies the card, clears the choices, and restores `playing`. The tick counter and playing-tick sequence wait until the next call. Won and lost worlds ignore further input.

Reordering any call changes the replay contract and requires re-recording the golden file.

## Forbidden in core

`npm run check` enforces these restrictions in `src/core`.

| Forbidden | Use instead |
| --- | --- |
| `Math.random` | Draw from the seeded world state with `rnd(world.rng)`. |
| `Math.hypot` | Use `Math.sqrt(dx * dx + dy * dy)` or the existing `dist` helper. |
| `Date` | Derive elapsed simulation time from `world.tick * DT`. |
| `performance` | Measure simulation intervals by the difference in tick counts, multiplied by `DT` for seconds. |

When sorting, always break ties explicitly, for example with the entity ID.

## Numbers

Addition, subtraction, multiplication, division, and `Math.sqrt` are the core's reproducible arithmetic operations. They produce JavaScript `Number` results, with floating-point rounding where needed.

`Math.sin`, `Math.cos`, and `Math.atan2` can differ in their last digits across engines. The golden replays use one engine. Compare replays on the same engine version.

Simulation time advances by whole ticks, each representing 1/30 of a second. The seeded random generator stores its state as an unsigned 32-bit integer.

The slow repeatability test in `test/slow/repeat.test.ts` runs every story mission and Endless with seed 2024 in forward and reverse order, then compares the final fingerprints by mission ID.

## Seeds

On page load, `installSalt` in `src/platform/entropy.ts` draws one unsigned 32-bit word. Each mission has its own attempt count in memory, starting at one on the first launch. The app combines the mission ID, attempt and session salt into the seed passed to the simulation. Retries advance only that mission. Reloading the page starts a fresh session. The frame clock and synthesized sound never supply game randomness.
