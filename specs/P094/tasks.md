# P094 Speed on a real phone: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P094.02 [SOL] [T1] Keep rolling timing numbers
- [x] P094.03 [SOL] [T1] Time every tick and every draw
- [x] P094.04 [SOL] [T1] Show the speed overlay on the phone
- [x] P094.05 [SOL] [T1] Make a 200 enemy test scene
- [x] P094.13 [SOL] [T1] Cap the decals (repaired)
- [x] P094.14 [SOL] [T1] Cap the particles (repaired)
- [x] P094.20 [SOL] [T5] Write the battery and heat test steps
- [x] P094.22 [SOL] [T1] Keep effect lists from growing forever (repaired)
- [x] P094.15 [SOL] [T1] Define three quality tiers
- [x] P094.27 [ASTRA] [T1] Keep the field resolution inside its native pixel budget
- [x] P094.16 [ASTRA] [T1] Pick the tier from the first five seconds
- [x] P094.17 [SOL] [T1] Show and force the tier in debug
- [x] P094.08 [SOL] [T1] Decide when the ground cache is stale (repaired)
- [x] P094.11 [SOL] [T1] Know what is on screen (repaired)
- [x] P094.12 [ASTRA] [T5] Skip drawing what is off screen
- [x] P094.26 [SOL] [T5] Keep timing controls below mission captions

## Outstanding measurements and tuning

This build has no attached low-end Android phone. Keep measurements, optional bitmap caches, device tuning and convergence open. Headless Chromium checks cannot supply those results.

- [ ] P094.01 [YOU] [T5] Owner names and connects the cheapest phone
- [ ] P094.06 [YOU] [T5] Record the starting numbers on the phone
- [ ] P094.07 [YOU] [T5] Time the parts of a draw
- [ ] P094.09 [ASTRA] [T5] Cache the ground to an offscreen canvas
- [ ] P094.10 [ASTRA] [T1] Cache obstacle pictures
- [ ] P094.18 [YOU] [T5] Measure again and compare
- [ ] P094.19 [ASTRA] [T5] Find the cost if ticks are slow
- [ ] P094.21 [YOU] [T5] Run the battery and heat test
- [ ] P094.23 [YOU] [T5] Measure memory over ten minutes
- [ ] P094.24 [SOL] [T5] Sum up the device results
- [ ] P094.25 [SOL] [T2] Phase gate: converge and tick the success list

### P094.01  Owner names and connects the cheapest phone   [YOU] [T5]
Goal:   The owner has named the cheapest phone to support and the computer can see it over USB.
Read:   -
Change: docs/DEVICE.md
Do:     1. Tell him: "Sabse sasta phone batayiye jis par game chalna chahiye: naam, Android version aur RAM." 2. Tell him: "Settings, About phone, \"Build number\" par 7 baar dabaiye, phir Developer options mein \"USB debugging\" on kijiye." 3. Tell him: "USB se jodiye aur phone par \"Allow USB debugging\" aaye toh \"Allow\" dabaiye." 4. Write the model, Android version and RAM in docs/DEVICE.md.
Check:  YOU: he sends the phone name, Android version and RAM, and writes that he tapped "Allow".
Expect: docs/DEVICE.md holds his three values, and adb devices lists the phone
If stuck: Some cables only charge, so try another if the phone does not appear.

### P094.02  Keep rolling timing numbers   [SOL] [T1]
Goal:   A pure function keeps the last 120 samples and gives their average and worst 5 percent.
Read:   src/app/loop.ts
Change: src/app/perf.ts, test/app/perf.test.ts
Do:     1. Write the test "perf window: average and worst of known samples". 2. Add addSample(window, ms) keeping 120 values. 3. Add summary(window) with avg and p95. 4. Return zero for both numbers when the window is still empty.
Check:  npm run test:one -- "perf window"
Expect: 1 pass, 0 fail
If stuck: Sorting the live array in place corrupts the sample order, so sort a copy.

### P094.03  Time every tick and every draw   [SOL] [T1]
Goal:   A timed wrapper records one sample when measuring is on, and main.ts wraps both step and draw in it.
Read:   src/app/loop.ts, src/app/perf.ts, src/web/main.ts
Change: src/web/main.ts, src/app/perf.ts, test/app/perf.test.ts
Do:     1. Write the test "perf timed: the wrapper records one sample from a fake clock". 2. Add timed(window, now, work, on) that returns the new window, unchanged when off. 3. Wrap the step call and the draw call separately in main.ts and count ticks and frames per second. 4. In the same test assert main.ts text calls timed twice.
Check:  npm run test:one -- "perf timed"
Expect: 1 pass, 0 fail
If stuck: Timing the whole frame hides which half is slow.

### P094.04  Show the speed overlay on the phone   [SOL] [T1]
Goal:   overlayText gives the four speed numbers, and main.ts draws it only when the debug switch is on.
Read:   src/web/main.ts, src/app/perf.ts, tools/build.ts
Change: src/web/main.ts, src/app/perf.ts, test/app/perf.test.ts
Do:     1. Write the test "perf label: the overlay text shows four numbers". 2. Add overlayText(tickSummary, drawSummary, tps, fps). 3. In main.ts draw it top left when debug is on, toggled by a three finger tap, off in release. 4. Refresh the string twice a second and assert in the test that main.ts text calls overlayText.
Check:  npm run test:one -- "perf label"
Expect: 1 pass, 0 fail
If stuck: Redrawing the text with a new string every frame adds its own cost, so update twice a second.

### P094.05  Make a 200 enemy test scene   [SOL] [T1]
Goal:   A stress scene keeps 200 enemies and a living soldier, and the debug overlay can open it.
Read:   src/core/foes.ts, src/core/sim.ts, src/web/main.ts
Change: src/app/stress.ts, src/web/main.ts, test/app/perf.test.ts
Do:     1. Write the test "stress scene: the world starts with 200 enemies". 2. Build a world from mission 6 with a fixed seed and call spawn until 200 exist. 3. Add stressTick(world) restoring health and topping enemies back to 200, and assert both after 300 ticks. 4. Open the scene from the debug overlay in main.ts.
Check:  npm run test:one -- "stress scene"
Expect: 1 pass, 0 fail
If stuck: Do this from the app side; the core files must not change.

### P094.06  Record the starting numbers on the phone   [YOU] [T5]
Goal:   docs/DEVICE.md holds the phone's tick and draw numbers for mission 1 and the 200 enemy scene.
Read:   docs/DEVICE.md, src/app/stress.ts
Change: docs/DEVICE.md
Do:     1. Run node tools/apk.ts and adb install -r on the named phone. 2. Kaho: "Teen ungli se tap karke numbers dikhao, mission 1 do minute khelo, phir screenshot bhejo." 3. Kaho: "Ab 200 dushman wala test kholo, do minute chalne do, aur ek screenshot bhejo." 4. Copy the screenshot numbers, build date and phone into a baseline table in docs/DEVICE.md.
Check:  YOU: he sends two screenshots with the speed numbers, one for mission 1 and one for the 200 enemy scene.
Expect: two table rows that match his screenshots
If stuck: A computer number is not a phone number, so never fill the table from one.

### P094.07  Time the parts of a draw   [YOU] [T5]
Goal:   docs/DEVICE.md lists the phone time of five drawing parts, biggest first.
Read:   src/render/draw.ts, src/web/main.ts, docs/DEVICE.md
Change: src/render/draw.ts, src/web/main.ts, docs/DEVICE.md
Do:     1. Add an optional timer hook to drawWorld around ground, obstacles, actors, decals and particles, changing no drawing. 2. Show the five timings under the speed overlay, then run npm run typecheck. 3. Run node tools/apk.ts and adb install -r on the named phone. 4. Kaho: "200 dushman wala test kholo, ek minute baad screenshot bhejo." Write the five numbers, biggest first.
Check:  YOU: he sends one screenshot of the stress scene showing five part timings.
Expect: five parts in docs/DEVICE.md matching the screenshot
If stuck: Canvas work can finish late in a frame, so note that the five may not add up.

### P094.08  Decide when the ground cache is stale   [SOL] [T1]
Goal:   A pure function says which camera cell the ground picture belongs to and when to redraw it.
Read:   src/render/draw.ts, docs/DEVICE.md
Change: src/render/cache.ts, test/app/overhead-cache.test.ts
Do:     1. Write the test "ground cell: moving inside a cell keeps the same key". 2. Add groundKey(camX, camY, scale, missionId) using 256 logical pixel cells. 3. Change the key when mission or scale changes. 4. Cover negative camera values in a second assertion.
Check:  npm run test:one -- "ground cell"
Expect: 1 pass, 0 fail
If stuck: Rounding toward zero makes two cells share a key near the origin, so use floor.

### P094.09  Cache the ground to an offscreen canvas   [ASTRA] [T5]
Goal:   The ground is painted once per camera cell and copied each frame, with no visible seam.
Read:   src/render/draw.ts, src/render/cache.ts, docs/DEVICE.md
Change: src/render/draw.ts, src/render/cache.ts
Do:     1. Skip this pocket and say so if the measured ground time is under one millisecond. 2. Paint a canvas one cell larger than the view on each side. 3. Copy it with the camera offset and repaint only when the key changes. 4. Keep decals out of the cached picture.
Check:  LOOK: run "npm run build", walk across mission 1 in the page and watch the ground.
Expect: The ground scrolls smoothly with no seam, gap or jump.
If stuck: Creating a new canvas on each repaint leaks memory, so reuse one.

### P094.10  Cache obstacle pictures   [ASTRA] [T1]
Goal:   Each kind and size of obstacle is painted once, then copied from a cache.
Read:   src/render/draw.ts, src/render/cache.ts, docs/DEVICE.md
Change: src/render/draw.ts, src/render/cache.ts, test/app/perf.test.ts
Do:     1. Write the test "sprite key: same kind and size share one picture", counting paint calls. 2. Add spriteKey(kind, w, h, scale) and spriteFor(map, key, paint) over a Map of canvases. 3. Copy the cached picture in drawObstacle and clear the Map on mission change. 4. Skip and say so if obstacles measured under one millisecond, keeping only the two functions.
Check:  npm run test:one -- "sprite key"
Expect: 1 pass, 0 fail
If stuck: Shadows that stick out past the box get cut unless the canvas has padding.

### P094.11  Know what is on screen   [SOL] [T1]
Goal:   A pure function says whether a thing with a radius can be seen by the camera.
Read:   src/render/draw.ts
Change: src/render/cache.ts, test/app/overhead-cache.test.ts
Do:     1. Write the test "visible: a circle touching the edge counts as seen". 2. Add visible(pos, r, cam, view). 3. Use a margin of 40 pixels. 4. Cover one point that is far outside on each of the four sides of the view.
Check:  npm run test:one -- "visible: a circle"
Expect: 1 pass, 0 fail
If stuck: Using only the centre point makes big things like trucks pop in late at the screen edge.

### P094.12  Skip drawing what is off screen   [ASTRA] [T5]
Goal:   Enemies, shots, pick-ups, obstacles and decals outside the view are not drawn.
Read:   src/render/draw.ts, src/render/cache.ts
Change: src/render/draw.ts
Do:     1. Call visible before drawing each of those lists. 2. Keep warning circles and sniper lines drawn when any part can be seen. 3. Do not remove anything from the world. 4. Run the stress scene and note draw ms in the report.
Check:  LOOK: run "npm run build", open the stress scene and watch the screen edges.
Expect: Nothing pops in or vanishes while still visible.
If stuck: A sniper line can cross the screen from a soldier who is far outside it.

### P094.13  Cap the decals   [SOL] [T1]
Goal:   The number of stains kept on the ground never passes the limit, and the oldest go first.
Read:   src/render/draw.ts
Change: src/render/fx.ts, test/app/perf.test.ts
Do:     1. Write the test "decal cap: the oldest stain is dropped at the limit". 2. Add maxDecals to the Fx state with today's behaviour as the default. 3. Trim in fxStep after new decals are added. 4. Keep the fade behaviour unchanged.
Check:  npm run test:one -- "decal cap"
Expect: 1 pass, 0 fail
If stuck: Removing from the front one at a time each tick costs more than one slice.

### P094.14  Cap the particles   [SOL] [T1]
Goal:   Sparks and smoke never pass the limit, even in a large blast.
Read:   src/render/draw.ts
Change: src/render/fx.ts, test/app/perf.test.ts
Do:     1. Write the test "particle cap: a large blast stays at the limit". 2. Add maxSparks to the Fx state, with a default of 300. 3. Drop the oldest sparks when new ones would pass it. 4. Never drop hit warnings, because they are not particles.
Check:  npm run test:one -- "particle cap"
Expect: 1 pass, 0 fail
If stuck: Effects must stay outside the rules, so never draw random numbers from the world generator for them.

### P094.15  Define three quality tiers   [SOL] [T1]
Goal:   A pure function picks high, middle or low from the measured draw time.
Read:   src/app/perf.ts, src/render/draw.ts
Change: src/app/quality.ts, test/app/perf.test.ts
Do:     1. Write the test "quality choose: 8 ms is high, 14 is middle, 22 is low". 2. Define Tier as a union and a table with decal cap, particle cap and pixel ratio. 3. Use high below 11 ms p95, middle below 17 ms, else low. 4. Return high when there are no samples.
Check:  npm run test:one -- "quality choose"
Expect: 1 pass, 0 fail
If stuck: Using the average hides stutter, so decide from p95.

### P094.16  Pick the tier from the first five seconds   [ASTRA] [T1]
Goal:   The tier is picked once after five seconds of play, and main.ts applies its caps and pixel ratio.
Read:   src/app/quality.ts, src/web/main.ts, src/app/viewport.ts
Change: src/app/quality.ts, src/web/main.ts, test/app/perf.test.ts
Do:     1. Write the test "quality window: the tier is decided once after five seconds". 2. Add a picker that counts only playing frames and never changes after deciding. 3. In main.ts apply the decal cap, particle cap and pixel ratio from the table. 4. In the same test assert main.ts text uses the picker.
Check:  npm run test:one -- "quality window"
Expect: 1 pass, 0 fail
If stuck: Pause, cards and the first loading frames would distort the sample.

### P094.17  Show and force the tier in debug   [SOL] [T1]
Goal:   nextTier cycles high, middle and low, and a debug tap in main.ts calls it.
Read:   src/app/quality.ts, src/web/main.ts, src/app/perf.ts
Change: src/web/main.ts, src/app/quality.ts, test/app/perf.test.ts
Do:     1. Write the test "quality cycle: high goes to middle, low and back". 2. Add nextTier(tier). 3. In main.ts show the tier name in the overlay and call nextTier on a tap, never in release. 4. In the same test assert main.ts text calls nextTier.
Check:  npm run test:one -- "quality cycle"
Expect: 1 pass, 0 fail
If stuck: Forcing a tier must also resize the canvas, or the pixel ratio stays old.

### P094.18  Measure again and compare   [YOU] [T5]
Goal:   docs/DEVICE.md shows after numbers beside the starting numbers, each target marked pass or fail.
Read:   docs/DEVICE.md
Change: docs/DEVICE.md, specs/P094/tasks.md
Do:     1. Run node tools/apk.ts and adb install -r on the named phone. 2. Kaho: "Phone thanda hone do, phir pehle jaisa mission 1 aur 200 dushman test, dono ka screenshot bhejo." 3. Add the after columns and mark each target pass or fail against 30 ticks and 50 frames. 4. For any number that got worse, add a task line in specs/P094/tasks.md naming the change to undo.
Check:  YOU: he sends two new screenshots with the speed numbers for the same two scenes.
Expect: before and after columns with pass or fail for both scenes
If stuck: A warm phone is slower, so let it rest before measuring.

### P094.19  Find the cost if ticks are slow   [ASTRA] [T5]
Goal:   If rule ticks miss 30 a second, DEVICE.md names the two costliest core functions from a computer profile.
Read:   docs/DEVICE.md, tools/bench.ts
Change: docs/DEVICE.md
Do:     1. If the stress scene held 30 ticks, write that verdict and stop here. 2. Otherwise run tools/bench.ts --stress under node --cpu-prof and read the top two src/core functions. 3. Write their share of tick time, say it is a computer profile, and propose a fix. 4. Do not edit src/core; a fix becomes a new appended pocket.
Check:  LOOK: open docs/DEVICE.md and find the tick verdict line.
Expect: It says ticks hold, or names two functions with their share.
If stuck: Speeding up the rules can change results, so it needs its own pocket and golden run.

### P094.20  Write the battery and heat test steps   [SOL] [T5]
Goal:   docs/DEVICE.md says exactly how to run the 15 minute test and what to note.
Read:   docs/DEVICE.md
Change: docs/DEVICE.md
Do:     1. Start at 80 percent battery or above, unplugged, brightness half, sound on. 2. Play real missions for 15 minutes with the overlay on. 3. Note battery percent, temperature and frames at minute 0, 5, 10 and 15. 4. Add an empty table for those four times.
Check:  LOOK: open docs/DEVICE.md and find the battery test.
Expect: It lists the start state, four times and an empty table.
If stuck: Testing while charging hides the battery drain and adds heat.

### P094.21  Run the battery and heat test   [YOU] [T5]
Goal:   The battery table holds real readings from 15 minutes of play on the phone.
Read:   docs/DEVICE.md
Change: docs/DEVICE.md
Do:     1. Run node tools/apk.ts and adb install -r on the named phone. 2. Kaho: "80% se upar battery, cable nikaalo, brightness aadhi, sound on, 15 minute asli mission khelo." 3. Kaho: "0, 5, 10 aur 15 minute par screenshot lo, battery % likho, aur batao phone garam hua ya nahi." 4. Fill the four rows; write not measured for temperature; mark fail below 50 frames or on heat.
Check:  YOU: he sends four screenshots, four battery percentages and whether the phone got hot.
Expect: four rows of his readings and a pass or fail
If stuck: Testing while charging hides the battery drain and adds heat.

### P094.22  Keep effect lists from growing forever   [SOL] [T1]
Goal:   A long simulated fight leaves every effect list and cache at or under its limit.
Read:   src/render/draw.ts, src/render/cache.ts
Change: src/render/plan.ts, test/app/perf.test.ts
Do:     1. Write the test "memory lists: 18000 ticks of effects stay within limits". 2. Feed fxStep with kill and blast events for that many ticks. 3. Limit the sprite Map to 64 entries. 4. Assert decals, sparks and sprites stay within their limits.
Check:  npm run test:one -- "memory lists"
Expect: 1 pass, 0 fail
If stuck: Any list without a limit, such as floating numbers, will show up here.

### P094.23  Measure memory over ten minutes   [YOU] [T5]
Goal:   docs/DEVICE.md holds app memory at minutes 2, 5 and 10, with a pass or fail.
Read:   docs/DEVICE.md
Change: docs/DEVICE.md
Do:     1. Kaho: "Phone ko cable se jodo, 200 dushman test kholo aur 10 minute khula chhod do." 2. Run "adb shell dumpsys meminfo" for the app id at minutes 2, 5 and 10. 3. Record the three totals and mark fail if minute 10 is over 1.1 times minute 2. 4. Kaho: "10 minute poore hone par likho ki test chalta raha ya band hua."
Check:  YOU: he writes that the stress scene stayed open for the full 10 minutes.
Expect: three readings, a pass or fail, and his line
If stuck: If the screen sleeps or the app restarts, the readings do not count.

### P094.24  Sum up the device results   [SOL] [T5]
Goal:   docs/DEVICE.md opens with a short table of each target, its number and pass or fail.
Read:   docs/DEVICE.md
Change: docs/DEVICE.md
Do:     1. Add a summary at the top: ticks, frames, battery, heat and memory. 2. Copy each number from the tables below; add none that was not measured. 3. Write NOT MEASURED where a reading is missing. 4. Turn each fail into a new appended pocket line in this phase.
Check:  LOOK: open docs/DEVICE.md and read the top table.
Expect: Five targets, each with a number or NOT MEASURED.
If stuck: A missing number is not a pass.

### P094.25  Phase gate: converge and tick the success list   [SOL] [T2]
Goal:   Every success line of phase 94 points at code or a test, and the phase is marked Converged.
Read:   specs/P094/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P094/tasks.md
Do:     1. Walk each success line in specs/P094/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.

### P094.27  Keep the field resolution inside its native pixel budget   [ASTRA] [T1]
Goal:   Scale only the active 3D field and leave text and touch targets in their own view.
Read:   src/web/valley.ts, src/app/quality.ts
Change: src/app/quality.ts, src/web/valley.ts, test/app/perf.test.ts
Do:     Quantize the backing size into 9 by 16 blocks, respect the physical limit and report the field width.
Check:  npm run test:one -- "quality backing"
Expect: 1 pass, 0 fail
If stuck: Check the narrowest native width and an empty surface before testing the full view.

### P094.26  Keep timing controls below mission captions   [SOL] [T5]
Goal:   The development timing panel never hides the objective.
Read:   src/web/main.ts
Change: src/web/main.ts
Do:     Place the meter below the objective bar and hide the extra stress controls during tutorials.
Check:  LOOK: open mission 1 with dev and perf set to 1. Check the objective and tactical meter. Toggle the panel.
Expect: Both labels show in the packaged game and the overlay can be hidden.
If stuck: Test one control at a time in portrait orientation.

## Builder checks

- The desktop timing window reports CPU submission time, not GPU execution. Tests cover an interrupted five-second decision, preserving gameplay caps, debug overrides, and an 18,000-tick effect run.
- A packaged tactical run showed the three-finger timing toggle and the objective together. The stress option is restricted to development mode. The 200-enemy fixture retains its crowd while the test runs.
- At 1× and 2× backing scale the two sampled bridge views and a warning fixture were pixel-identical before and after culling. Path starts in the two bridge views went from 1,382 to 1,146 and 1,385 to 1,137. Timing was noisy. These counts cannot establish phone speed or battery life.
