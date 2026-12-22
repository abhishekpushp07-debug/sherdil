# Architecture

## One picture
```
 platform (browser or Android shell): storage, ads, haptics, network
        ^
 app: game loop, screens, save, progress, coins, medals, shop, daily, tutorial, audio
        ^
 render: 3D valley, tactical view, shared HUD, story pictures and screens
        ^
 core: the rules. World + Input -> World. Pure. 30 ticks a second. Seeded. Tested.
```
Arrows point at what a layer may import. Nothing imports upward. `core` imports nothing but itself.

## Folders
| Folder | Holds | State today |
|---|---|---|
| `src/core/` | types, rng, geom, sim, combat, foes, goals, levelup, bot, run | done, 21 tests |
| `src/core/data/` | arsenal, enemies, missions (20 + Endless), strings (3 languages) | done |
| `src/render/` | valley/ (3D world, camera and animation), draw.ts (tactical view and shared HUD), stills.ts (story illustrations) | first playable 3D build |
| `src/web/` | main.ts (loop, menus and input), valley.ts (WebGL lifecycle), audio.ts (synthesis) | playable prototype |
| `src/app/` | loop, screens, save, progress, economy, medals, shop, daily, tutorial | to build |
| `src/audio/` | sfx.ts (40 recipes), music.ts (6 generated loops) | to build |
| `src/platform/` | storage, haptics, ads, network and clock adapters | browser and test support |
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
- HUD and input coordinates stay at 720 × 1280. The 3D surface scales independently at the same aspect ratio.
- Text is never written in code. Code asks for a key in the current language.
- Anything that touches the phone (storage, ads, vibration, network) sits behind an interface in `src/platform` with a browser version and an Android version, so the whole game runs in a desktop browser.
- The app works with no network. The server only adds record boards, cloud save and a checked daily reward.

## Two views of the same world

The web shell places a WebGL 2 canvas beneath the transparent control canvas. The simulation runs at 30 ticks per second. Three.js draws in metres with 20 game units per metre. World x maps to scene X, world y to Z, and Y is height. An original mountain skyline under `art/valley/` is embedded in the HTML. All nearer terrain and characters use geometry. Art, GPU resources and time outside the simulation stay out of saved state.

The tactical renderer is available through pause and takes over if the GPU context is unavailable. Both views use the same localized HUD and the same `World` and `Fx`. The current view releases geometry, shared textures, skinning and instance buffers together when dismissed. The offline build includes the Three.js licence.

## Browser capabilities

| Part | Behavior in this build |
| --- | --- |
| Storage | The game reads the existing profile and backup through guarded storage. Failed access leaves a session copy and reports that it cannot persist. |
| Haptics | The adapter maps three cues to optional vibration. It stays silent when disabled or unavailable. |
| Ads | A local fake models reward decisions, waiting and overlapping requests. No live ads run. |
| Network | The default server is an offline fake. Tests can script replies and inspect the calls. |
| Clock | The day rolls over at 18:30 UTC for India. Elapsed time uses a separate monotonic timer. |

The composition functions live in `src/platform/index.ts`. The prototype uses the profile adapter directly. The canvas helper handles WebGL surface creation, display scaling and reduced-motion preferences. The source check allows phone globals under platform and render, with a temporary exception for the main entry point.

A Chromium run with a fresh profile at 360 × 640 completed Mission 1 in the tactical view using scripted keyboard inputs. The result showed three stars, 397 kills and the new LMG. After reload the mission list and briefing retained all three stars, the best kill count was 397 and the save was byte-for-byte unchanged. The separate 3D checks covered the opening animation, reduced motion and movement in Mission 1.

## What happens in one frame
Render interpolation is off. Drawing the latest completed tick keeps the loop simple and makes the scene match the current game state.

1. The browser calls the loop with the time. Time since the last frame is added to a bank (at most 0.1 s).
2. While the bank holds 1/30 s: read the stick, call `step`, feed the events to effects and sound, clear the events.
3. Draw the world once, then the HUD, then any overlay (cards, pause).
4. If the world ended, work out stars and coins, save, and switch screen.

## Adding things (the six common changes)
| To add | Change | Then run |
|---|---|---|
| A weapon | `WeaponId`, a row in `WEAPONS`, a `case` in `fire`, a card string | typecheck, test, golden (re-record) |
| An enemy | `EnemyKind`, a row in `ENEMIES`, a `case` in `updateEnemies` and `drawEnemy` | typecheck, test, golden (re-record) |
| A mission | one `mission({...})` record, four strings | sim for that mission, then re-record golden |
| A screen | a list in `design/screens.json` | build, look at it |
| A sound | a row in `design/sfx.json` | build, listen |
| A tactical uniform, rifle finish, or helmet | Add colours in `design/shop.json`. A new helmet also needs an id in `src/render/look.ts` and a case in `drawHelmet` in `src/render/draw.ts`. Update the catalogue count checks when adding an item. | `node tools/shots.ts looks` |
