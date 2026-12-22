# Sherdil integrated gameplay review

[All 80 criteria and their supporting evidence](quality.md) · [Build and pocket count](../../BUILD-2400.md) · [Scoring method](../../QUALITY.md)

The 2,400-pocket build passed the integrated checks below on December 22, 2026. The game code, artwork, dependencies and saved data format are unchanged. New tests and review records do not add to the pocket count.

## Offline play and saved results

| First mission completed | Same profile after reopening |
|---|---|
| ![Three stars, 397 kills, 399 coins earned and the LMG unlocked](result.png) | ![The reopened briefing shows all three stars, an earned reward and 397 kills](reopened.png) |

The [offline run](receipt.json) used Chromium 156, a fresh temporary browser context and the actual single-file game. The browser was offline before navigation. Only the local HTML was supplied, including a second copy for reopening. No external resource requests or page errors were recorded.

The test entered through the tribute, chose English, advanced the six story cards, opened Mission 1 and played through all 180 simulated seconds. It used recorded movement keys, 11 upgrade taps, a controlled clock and a fixed game seed source. The profile began without any completed missions. The first win earned 399 coins. After the game page was closed and reopened in that browser context, the wallet still held 1,549 coins and all three stars and the personal best were intact. No win or progress was injected.

This run used the overhead view with WebGL disabled. It covers one full mission and a page restart. The 3D and graphics-interruption checks used separate profiles.

## Graphics recovery

| 3D play | Movement during graphics loss | 3D after recovery |
|---|---|---|
| ![Mission 1 begins in the valley](field-webgl.png) | ![The soldier moves in the overhead view](field-moved.png) | ![The same mission continues when the 3D view returns](field-restored.png) |

The [recovery run](recovery.json) used a 360 × 640 Chromium viewport with software WebGL 2. A temporary profile and the developer menu entry opened Chowki. The test disabled the network after loading the HTML and used the browser's WebGL context-loss extension twice.

1. The mission briefing fell back to its map. The restored scene matched the pre-loss screen pixel for pixel.
2. During play, movement continued in the overhead view. Touch pause held the timer at 179 seconds and the player stayed in place. The resumed game reached 178 seconds in overhead and 177 seconds after the 3D view returned. The stored profile remained identical.
3. Starting with WebGL unavailable also allowed the map, play, movement, pause and resume with zero 3D draws.

The frames contain a developer timing display. Synthetic clock values and software rendering cannot establish performance on a phone.

## Simulation and regression checks

The [camera replay](camera-replay.txt) matched all 20 recorded seed 1999 outcomes, including the expected losses on Missions 4 and 19. At 100 snapshots, including an upgrade choice in every mission, the check repeatedly drew the overhead view, updated both 3D camera modes and projected the HUD. It compared the full world, effects and stick coordinates after every draw or update. This check uses a CPU scene graph and a Canvas drawing surface.

All 526 tests passed across 54 files, including all 52 test files cited directly by the evidence table. The [regression record](checks.json) separates the focused pause, save, storage and Endless checks from the remaining test files linked in the evidence table. The first pass found one outdated source assertion in the tutorial test. It expected a restart with only the mission ID. The current call also preserves the profiling flag. The updated test requires both restart arguments and verifies that profiling mode cannot record campaign lessons. The final rerun passed.

## Review limits

All 80 ratings remain open under the release rubric. Physical-device input, performance, sustained play, restart behavior and independent human review still need evidence. Keep live advertising disabled while Q44 remains open. The current simulated reward includes a one-time revival at 60 percent health, which conflicts with the criterion that rewarded ads must grant no gameplay power.

## Reproducing the checks

Use the project dependencies on Node.js 24. The browser checks also use Python Playwright and Chromium. Each one creates a temporary profile. The graphics check starts a loopback server. The offline game itself needs neither a server nor Python.

```sh
npm ci
node tools/build.ts
npm run check
node tools/review/camera-replay.ts
python tools/review/offline.py out/sherdil.html out/offline-proof
python tools/review/verify_recovery.py out/sherdil.html --output-dir out/recovery-proof
```

A clean checkout of `d27a0edd` reproduced the distributed HTML byte for byte with the pinned packages from an offline cache. The Three.js 0.188.0 license was present in the output. The SHA-256 is `3016d2c72a11ba7e23134b13f30bfea0f719b0f32db7817d445de510bf7e7f49`.
