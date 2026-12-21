# Architecture

## One picture
```
 platform (browser or Android shell): storage, ads, haptics, network
        ^
 app: game loop, screens, save, progress, coins, medals, shop, daily, tutorial, audio
        ^
 render: draws a World on a canvas (draw.ts), story pictures (stills.ts), screens from a list
        ^
 core: the rules. World + Input -> World. Pure. 30 ticks a second. Seeded. Tested.
```
Arrows point at what a layer may import. Nothing imports upward. `core` imports nothing but itself.

## Folders
| Folder | Holds | State today |
|---|---|---|
| `src/core/` | types, rng, geom, sim, combat, foes, goals, levelup, bot, run | done, 21 tests |
| `src/core/data/` | arsenal, enemies, missions (20 + Endless), strings (3 languages) | done |
| `src/render/` | draw.ts (world, sprites, HUD, effects), stills.ts (11 story pictures) | done |
| `src/web/` | main.ts (prototype loop and plain menus), audio.ts (9 sounds) | prototype, replaced in phases 11-30 |
| `src/app/` | loop, screens, save, progress, economy, medals, shop, daily, tutorial | to build |
| `src/audio/` | sfx.ts (40 recipes), music.ts (6 generated loops) | to build |
| `src/platform/` | storage, ads, haptics, net: one small interface each, two implementations | to build |
| `design/` | screens.json, medals.json, shop.json, sfx.json, music.json, daily.json, data.json | written |
| `server/` | schema.sql, local-stub.sql, test.ts | done, 5 tests |
| `android/` | the Capacitor project | generated in phase 90 |
| `test/` | core.test.ts (fast), golden.test.ts (slow), app/*.test.ts | core done |
| `tools/` | sim, export, shots, build, which-tests, debug | done |
| `specs/` | one folder per phase: spec.md and tasks.md | written |

## The core in five sentences
A `World` is plain data: the mission, the soldier, arrays of enemies, shots, blasts, saathi and pick-ups, a goal record, timers and a random-number state. `step(world, input)` advances it by one thirtieth of a second in a fixed order: move the soldier, fire his weapons, move the saathi, spawn waves, run enemy brains, move shots, burst blasts, collect pick-ups, run the mission clock, check the goal, check for a level-up. All luck comes from the seeded generator in the world, so the same mission, seed and inputs always give the same result. The rules emit a list of small events each tick (fire, kill, boom, hurt...) and never look at the screen; the screen and the speakers are built from those events. While three cards are up the world does not move until a card index arrives in the input.

## Rules of the house
- No classes, no enums, no `any`. Shapes are `type` aliases; choices are discriminated unions with a `kind` field.
- A new kind of thing is a new union member plus one `case`; the compiler then lists every place that must handle it.
- Data is data: weapons, enemies, missions, strings, screens, medals, shop items and sounds are tables. Code reads tables.
- Screen coordinates are always the logical 720 x 1280. Only the canvas scales.
- Text is never written in code. Code asks for a key in the current language.
- Anything that touches the phone (storage, ads, vibration, network) sits behind an interface in `src/platform` with a browser version and an Android version, so the whole game runs in a desktop browser.
- The app works with no network. The server only adds record boards, cloud save and a checked daily reward.

## What happens in one frame
1. The browser calls the loop with the time. Time since the last frame is added to a bank (at most 0.1 s).
2. While the bank holds 1/30 s: read the stick, call `step`, feed the events to effects and sound, clear the events.
3. Draw the world once, then the HUD, then any overlay (cards, pause).
4. If the world ended, work out stars and coins, save, and switch screen.

## Adding things (the five common changes)
| To add | Change | Then run |
|---|---|---|
| A weapon | `WeaponId`, a row in `WEAPONS`, a `case` in `fire`, a card string | typecheck, test, golden (re-record) |
| An enemy | `EnemyKind`, a row in `ENEMIES`, a `case` in `updateEnemies` and `drawEnemy` | typecheck, test, golden (re-record) |
| A mission | one `mission({...})` record, four strings | sim for that mission, then re-record golden |
| A screen | a list in `design/screens.json` | build, look at it |
| A sound | a row in `design/sfx.json` | build, listen |
