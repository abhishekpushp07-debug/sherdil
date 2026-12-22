# Sherdil · Patrol and pass

The December 22, 2026 build at `b6842f6f` adds 14 accepted pockets after the [2,400 milestone](../../BUILD-2400.md). The total is 1,994 original specification slots, 132 extra specification slots and 288 distinct Valley identifiers. The review, recording and test runs add zero to this count.

The offline HTML is 4,213,432 bytes, up 1,390 bytes. Its SHA-256 is `fbf2db3faa437a7091ca32d42e667cd83e46227faf7341d22b340543cd2d0d86`. The simulation, mission data and save format are unchanged.

## What changed

| Pockets | Quality criteria | Observation |
| --- | --- | --- |
| V027.01–04 | Q08, Q20 | Medical and ammunition cases have distinct markings, raised handles, rubber bases, softened edges and scuffed paint. The [case tests](../../../test/app/valley-effects.test.ts) check snow contact, pickup visibility, all 48 base slots, complete sets of fittings and disposal. Near cases share one shadow pass. |
| V028.01–02 | Q21, Q26 | The [watch checks](../../../test/app/valley-watch.test.ts) sample both glances in all 20 missions. During a rescue the soldier lowers his gaze through the lift and holds it forward during the carry. Reduced motion preserves a quiet head and still permits a step. |
| V028.03–05 | Q09, Q21, Q25 | [Cold breath](../../../test/app/valley-breath.test.ts) follows the falling chest and drifts independently of the scarf. In the [close camera fixture](../../../test/app/valley-patrol-air.test.ts), three emissions started on ticks 85, 152 and 219. Firing, travel and carrying suppress new puffs. Night light and flares change their visibility. Reduced motion and blizzards omit the effect. |
| V029.01 | Q05 | The [cedar test](../../../test/app/valley-blizzard.test.ts) covers title, daylight, night and both storm variants. In a fixed 540 × 960 daylight scene, forcing the same needle cutout changed 19,385 pixels before the fix and zero afterward. |
| V029.02 | Q02, Q24 | The distant panorama follows the opening turn. The nearer slopes and trees remain 3D. [All 46 positions](../../../test/app/valley-distance.test.ts) stay within the sky texture above the horizon and settle at the earlier summit coordinates. The texture stays within the source pixel count. |
| P096.01, .02, .09 | Player review | [Twenty blank forms](../../../specs/P096/forms.md), [Hinglish steps](../../../specs/P096/play_steps.md) and [anonymous observer sheets](../../../specs/P096/watch.md) are ready. Player responses are outstanding. |

## Integrated checks

The 92 targeted tests passed with Node.js 24. The [camera replay](../../../tools/review/camera-replay.ts) checked 100 samples across 20 missions and reproduced the [previous replay report](../2400/camera-replay.txt) byte for byte. All 20 final fingerprints matched, including the two expected losses.

The [Chromium receipt](recovery.json) covers an offline 360 × 640 touch profile with reduced motion. The briefing recovered from the first graphics loss. After the second, the tactical camera followed movement and held the timer at 179 seconds through pause. The field returned to WebGL with 177 seconds left. In a separate run with WebGL unavailable, movement, pause and resume worked with zero WebGL draws.

![Mission 1 after graphics recovery, with a marked medical case on the snow](restored.png)

In a controlled Mission 2 close shot with a medical and ammunition case beside the soldier, the scene went from 74 draws and 310,355 triangles to 75 and 314,195. Visible breath added one draw and up to 16 triangles. These counts include shadows. The kit placements were for inspection. They do not change any mission.

The [Mission 3 capture tool](../../../tools/review/patrol-frames.ts) uses the actual mission layout and the close camera without the HUD. It moves right, rests and reverses. The 174-frame run showed the exhale on ticks 85 through 113. The 450 × 800 recording plays for 5.8 seconds at 30 frames per second. Software WebGL rendered each tick offline, so playback speed gives no measure of phone performance.

## Reproduce

```sh
npm run check
npm run build
node --test --test-concurrency=2 test/app/valley-{blizzard,breath,camera,cedar,distance,effects,movement,patrol-air,release,rescue,stance,survey,turn,watch,weather}.test.ts
node tools/review/camera-replay.ts
python tools/review/verify_recovery.py out/sherdil.html --output-dir out/recovery
node_modules/.bin/esbuild tools/review/patrol-frames.ts --bundle --global-name=Patrol --loader:.webp=dataurl --outfile=out/patrol.js
```

Use Bash for brace expansion. The recovery check requires Python Playwright and Chromium. To sample the film in a WebGL 2 page with the generated script loaded, call `const run = await Patrol.start()`, save the PNG returned by `run.next().image` once per tick for 174 ticks, and call `run.dispose()`.

All [80 criteria](../2400/quality.md) remain subject to the [quality rubric](../../QUALITY.md). Physical handsets and independent reviewers are still needed. No numeric scores were assigned.
