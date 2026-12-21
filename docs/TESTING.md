# Testing: only what is necessary

Tests cost time and credits. The rule is: run the cheapest check that could catch the mistake you might have made, and nothing else.

## The six tiers
| Tier | Command | Time | Catches | Run it when |
|---|---|---|---|---|
| T0 | `npm run typecheck` | 2 s | wrong shapes, missing cases | every pocket that edits a `.ts` file |
| T1 | `npm run test:one -- "<name>"` | 1 s | the one behaviour the pocket is about | the pocket names it |
| T2 | `npm test` | 3 s | 20 rule tests | a file under `src/core` changed; every phase gate |
| T3 | `npm run test:golden` | 10 s | any change at all to the rules: replays 20 missions | a file under `src/core` changed |
| T4 | `npm run sim -- all 10` | 90 s | a mission the bot can no longer win | mission or balance numbers changed; release gates |
| T5 | a person with a phone | minutes | fun, feel, readability, speed on a real device | the YOU pockets in phases 94, 96, 97 |

`npm run which` reads the changed files and prints exactly which of these to run. Never run more than it prints. `npm run gate` runs that list for the whole phase and is the check of every phase gate (pocket 25).

## What must not be done
- Do not run T3 or T4 "to be safe" after changing a screen, a string or a sound. They cannot be affected.
- Do not write a test for drawing code that compares pixels. Look at the picture once instead (`npm run build`).
- Do not add a test framework. `node --test` and `node:assert` are enough.
- Do not test the same rule twice at two tiers.

## When the golden file changes on purpose
A pocket that is meant to change the rules says so in its Check. Then, and only then:
1. `npm run sim -- all 10` and read the win column. No mission may drop below 3 of 10.
2. `node tools/export.ts` to write the new `test/golden.json`.
3. `npm run test:golden` must pass.
4. The commit message says `golden re-recorded` and why.

## What is tested today
| File | Tests | Time |
|---|---|---|
| `test/core.test.ts` | 20: rng, geometry, data shape, unlock chain, movement, cards, passives, bunker armour, boss shield, growth, bridge, clock, determinism, one bot win | 3 s |
| `test/golden.test.ts` | 1: all 20 missions on seed 1999 match their fingerprint | 10 s |
| `server/test.ts` | 5: own-row rule, cloud save versions, score bounds and best-only, daily claim, visitor rights | 3 s |
