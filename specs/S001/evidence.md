# S001 evidence

- S001.15 SEE `npm run see -- card` → `out/see/card.png` (1280 × 720). The text “seed 1999 tick 90” sits above three solid squares, red, green and blue from left to right.
- S001.16 SEE `npm run see -- mission1 --size 720x1280 --tick 150` → `Page.captureScreenshot: timeout` during the parallel build checks. No `out/see/mission1.png` was written.
- S001.16 SEE `npm run see -- mission1 --size 720x1280 --tick 150` → `out/see/mission1.png` (720 × 1280). An angled view across the snowy 3D field shows one soldier in front of a hut, more than three pines and several boulders. The top health bar reads 100 / 100 and the clock reads 2:55.
- S001.18 WATCH `npm run watch -- mission1 4` → `Page.captureScreenshot: timeout` after 3m55s. The incomplete encode was discarded and no `out/watch/mission1.mp4` was published.
- S001.18 WATCH `npm run watch -- mission1 4` → `out/watch/mission1.mp4`. ffprobe decoded 120 frames at 30 fps, 4.000 s, 720 × 1280, H.264 yuv420p. The contact sheet shows a pine at the right edge behind the hut at 0 s. As the soldier runs, a boulder enters on the right at 2.5 s. At 3.967 s (the last frame before 4 s), rows of pines and rocks fill the area left of the hut. ffmpeg checked all 120 frames and found 0 all-black frames.
- S001.19 WATCH `npm run watch -- card 3` → `out/watch/card.mp4` and `out/watch/card-sheet.png` (1480 × 2036). The PNG shows 12 frames in four columns and three rows. Reading left to right, top to bottom, the labels rise from 0.0 s to 3.0 s and the card text goes from tick 0 to tick 89. ffprobe decoded 90 frames at 30 fps, 3.000 s, 720 × 1280, H.264 yuv420p.
- S001.21 HEAR `npm run hear -- music:chowki` → `out/hear/music-chowki.wav` (8 s, peak 3515 / 32767). In playback, a low drone holds as the melody steps down across at least four pitches and returns. No gap reaches one second, and there is no audible click.

## S001.25 phase evidence

- S001–S100 traversal is covered by `plan2: next pocket comes from S phases` and `plan2: gate reads the S task file`.
- `npm run validate2` printed `validate2: 23 tables OK`.
- `npm run score` printed `met 19 / 360 (guide count, includes inferred entries)`, `inferred 19 / 360` and `verified 0 / 360`. S001 establishes tooling and adds zero verified player-facing criteria.
- The S001.16 still `out/see/mission1.png` and S001.18 clip `out/watch/mission1.mp4` show the 3D field. The clip decoded to 120 frames at 30 fps.
- The S001.21 playback confirms the audible WAV `out/hear/music-chowki.wav`.

- First gate attempt stopped during `npm test` with 2,092 of 2,096 passing. Two headless checks read the target list before Chrome published its page. Two inherited wiring checks assumed simulation had only a single untimed path. S001.26 and S001.27 cover these failures before the gate is rerun.
- S001.26 `capture: waits for a page within the startup deadline` passed. The deterministic test covers empty and non-page target lists, eventual page discovery, and expiry without a page.
- S001.27 medal and replay wiring checks passed together. Six isolated mutations were rejected, covering missing normal and measured steps, replay recording and carrying order, the stress branch, and final-tick persistence.
- The second `npm run gate` ended with `GATE PASSED: 6 of 6 checks`. Typecheck and constitution passed, and the build wrote `out/sherdil.html` (4115 KB). The test runs passed 2,097 of 2,097 in `npm test`, 15 of 15 in the separate app2 suite, 1,374 of 1,374 in `npm run test:app`, and 2 of 2 in the selector suite.
