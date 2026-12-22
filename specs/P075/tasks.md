Converged 2026-12-22

# P075 Small animations: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P075.01 [ASTRA] [T1] Write a draw-time measuring tool
- [x] P075.02 [SOL] [T5] Record draw time before the animations
- [x] P075.03 [SOL] [T1] Add shared time-based animation helpers
- [x] P075.04 [SOL] [T5] Bob the walking soldier
- [x] P075.05 [SOL] [T5] Kick the rifle back on firing
- [x] P075.06 [SOL] [T5] Flash and push a hit enemy
- [x] P075.07 [SOL] [T5] Shrink and fade a falling enemy
- [x] P075.08 [SOL] [T5] Confirm josh diamonds fly in
- [x] P075.09 [SOL] [T5] Bob power crates over a round shadow
- [x] P075.10 [SOL] [T5] Fill warning circles as fuses burn (repaired)
- [x] P075.11 [SOL] [T5] Draw the sniper line to spec (repaired)
- [x] P075.12 [SOL] [T5] Fade the flare in and out
- [x] P075.13 [SOL] [T5] Move blizzard streaks by seconds
- [x] P075.14 [SOL] [T5] Pop the result stars one by one (repaired)
- [x] P075.15 [SOL] [T1] Shrink buttons while pressed
- [x] P075.16 [SOL] [T1] Animate the card pick (repaired)
- [x] P075.17 [SOL] [T1] Count coins up on the result (repaired)
- [x] P075.18 [SOL] [T5] Match the blast to its row (repaired)
- [x] P075.19 [SOL] [T5] Match screen shake to its row (repaired)
- [x] P075.20 [SOL] [T5] Match the hurt flash to its row (repaired)
- [x] P075.21 [SOL] [T5] Show the level-up ring before cards (repaired)
- [x] P075.22 [SOL] [T5] Match the boss shield to its row (repaired)
- [x] P075.23 [ASTRA] [T1] Check every animation ignores frame rate
- [x] P075.24 [ASTRA] [T5] Measure draw time after and compare
- [x] P075.26 [SOL] [T1] Bound the hit history and keep snapshots comparable
- [x] P075.25 [SOL] [T2] Phase gate: small animations

### P075.01  Write a draw-time measuring tool   [ASTRA] [T1]
Goal:   One command draws a crowded scene 300 times and prints the mean and 99th percentile draw times.
Read:   tools/shots.ts, src/render/draw.ts, src/render/fx.ts
Change: tools/draw-bench.ts
Do:     1. Build a fixed mission 18 world with 220 enemies and many effects, seed 1999. 2. Draw it 300 frames on the existing canvas package, stepping effects each frame. 3. Print mean and 99th percentile milliseconds.
Check:  node tools/draw-bench.ts
Expect: two numbers in milliseconds
If stuck: Warm up 30 frames first, or the first timings are far too high.

### P075.02  Record draw time before the animations   [SOL] [T5]
Goal:   docs/ANIMATIONS.md holds the starting draw time and one row per animation.
Read:   tools/draw-bench.ts, design/animations.json
Change: docs/ANIMATIONS.md
Do:     1. Run node tools/draw-bench.ts three times and take the middle result. 2. Write it under Before with the date and machine. 3. List every row from animations.json plus coin count, each unticked.
Check:  LOOK: open docs/ANIMATIONS.md: a Before time and nineteen animation rows are listed.
Expect: a time line and a nineteen-row table
If stuck: Measure on one machine only; times from different machines cannot be compared.

### P075.03  Add shared time-based animation helpers   [SOL] [T1]
Goal:   Two small functions turn seconds into loop position and one-off progress for every animation.
Read:   design/animations.json, tools/one.ts
Change: src/render/anim.ts, test/app/anim.test.ts
Do:     1. Write the test "anim: progress depends on seconds, not frames" in test/app/anim.test.ts, asserting both progress and cycle. 2. Add progress(age, duration) clamped to 0 and 1. 3. Add cycle(t, period) returning the position from 0 to 1 within a repeat.
Check:  npm run test:one -- "anim: progress depends on seconds, not frames"
Expect: 1 pass, 0 fail
If stuck: Every animation takes seconds as input; never count calls.

### P075.04  Bob the walking soldier   [SOL] [T5]
Goal:   The soldier's body bobs gently while walking and is still when he stops.
Read:   src/render/draw.ts, src/render/anim.ts, src/render/fx.ts
Change: src/render/draw.ts, src/render/anim.ts, src/render/fx.ts
Do:     1. Add walkBob(t, moving) in anim.ts using cycle with 0.35 s. 2. In fxWatch note whether the soldier moved since the last tick. 3. Offset only the body, not the shadow, and add no leg frames.
Check:  LOOK: npm run build, walk in mission 1: the body bobs gently and stops bobbing when you stop.
Expect: a small bob while moving
If stuck: The camera follows the soldier, so compare against his shadow.

### P075.05  Kick the rifle back on firing   [SOL] [T5]
Goal:   The soldier's rifle line snaps back briefly each time he fires.
Read:   src/render/draw.ts, src/render/anim.ts, src/render/fx.ts
Change: src/render/draw.ts, src/render/anim.ts, src/render/fx.ts
Do:     1. Add recoil(age): 3 px while age is under 2/30 s, else zero. 2. Reset the age in fxStep on a fire event. 3. Pass the offset to the soldier's rifle line only.
Check:  LOOK: npm run build, fight in mission 1: the rifle line snaps back with each shot.
Expect: a short backward jump of the rifle
If stuck: Saathi rifles stay still; the fire event is only the soldier's.

### P075.06  Flash and push a hit enemy   [SOL] [T5]
Goal:   A hit enemy blinks white and is nudged away from the soldier.
Read:   src/render/draw.ts, src/render/anim.ts, src/render/fx.ts
Change: src/render/draw.ts, src/render/fx.ts, src/render/anim.ts
Do:     1. In fxWatch compare each enemy's health with last tick and start a flash. 2. Draw white and offset by 2 px for 2/30 s. 3. Change drawing only; the enemy's real position stays untouched.
Check:  LOOK: npm run build, shoot a heavy enemy in mission 3: each hit blinks it white and nudges it.
Expect: a white blink on every hit
If stuck: Remove remembered health for dead enemies, or the map keeps growing.

### P075.07  Shrink and fade a falling enemy   [SOL] [T5]
Goal:   A killed enemy shrinks and fades away quickly, leaving only its stain.
Read:   design/animations.json, src/render/fx.ts, src/render/draw.ts
Change: src/render/fx.ts, src/render/anim.ts, src/render/draw.ts
Do:     1. In fxStep remember kind and place of each kill for 0.25 s. 2. Scale from 1 to 0.6 and fade to zero using progress. 3. Cap the list at 40 and draw nothing after it ends.
Check:  LOOK: npm run build, kill a few enemies in mission 1: each shrinks and vanishes, leaving its stain.
Expect: a quick shrink, then only the stain
If stuck: Izzat rule 3: nothing may stay on the ground except the fading stain.

### P075.08  Confirm josh diamonds fly in   [SOL] [T5]
Goal:   Josh diamonds near the soldier are seen flying to him, and the Josh row is ticked.
Read:   src/render/draw.ts, src/core/goals.ts, design/animations.json
Change: src/render/draw.ts, docs/ANIMATIONS.md
Do:     1. Read the josh branch in updatePickups; the rules already move the diamonds. 2. Check drawPickup shows each at its live position with no extra bob offset. 3. Tick the Josh row in docs/ANIMATIONS.md.
Check:  LOOK: npm run build, walk near dropped diamonds in mission 1: they rush to the soldier; then open docs/ANIMATIONS.md: the Josh row is ticked.
Expect: diamonds flying in, and a ticked row
If stuck: Do not add movement in drawing; the rules own it.

### P075.09  Bob power crates over a round shadow   [SOL] [T5]
Goal:   Power crates visibly bob while their round shadows stay still.
Read:   design/animations.json, src/render/draw.ts, src/render/anim.ts
Change: src/render/draw.ts, src/render/anim.ts
Do:     1. Add crateBob(t, x) giving minus 2 to 2 px from seconds. 2. Draw a round shadow at the ground position first. 3. Apply the bob only to the crate itself, not to josh diamonds.
Check:  LOOK: npm run build, play mission 1 and watch a supply box: it floats over a shadow that does not move.
Expect: a box moving over a still shadow
If stuck: The existing bob may move the shadow too; separate them.

### P075.10  Fill warning circles as fuses burn   [SOL] [T5]
Goal:   Each warning circle keeps a fixed outline while its filled disc grows to the edge, and its row is ticked.
Read:   design/animations.json, src/render/weather.ts, src/render/draw.ts
Change: src/render/draw.ts, src/render/valley/effect-combat.ts, docs/ANIMATIONS.md
Do:     1. Compare the circle drawing with the Warning circle row. 2. Keep warnFill as the only source of the disc radius. 3. Fix any difference and tick the row.
Check:  LOOK: npm run build, stand near a shell in mission 7: the red fill reaches the ring as it bursts; then open docs/ANIMATIONS.md: the Warning circle row is ticked.
Expect: a fixed ring with a growing fill, and a ticked row
If stuck: The weather phase built most of this; change only what differs.

### P075.11  Draw the sniper line to spec   [SOL] [T5]
Goal:   The sniper shows a thin red aim line, then a thicker bright flash, and its row is ticked.
Read:   src/render/draw.ts, src/render/fx.ts, design/animations.json
Change: src/render/valley/effect-combat.ts, docs/ANIMATIONS.md
Do:     1. Check the aim line width 2.5 and opacity 0.75 in drawWorld. 2. Check the shot line is 4 px and lives 0.18 s by seconds. 3. Fix any difference and tick the row.
Check:  LOOK: npm run build, face a sniper in mission 5: a thin red line, then one bright flash; then open docs/ANIMATIONS.md: the Sniper line row is ticked.
Expect: a thin line followed by a short bright one, and a ticked row
If stuck: The 1.4 s aim time comes from the enemy table; do not retime it.

### P075.12  Fade the flare in and out   [SOL] [T5]
Goal:   A flare lifts the dark smoothly and the dark returns softly.
Read:   design/animations.json, src/render/weather.ts, src/render/draw.ts
Change: src/render/weather.ts, src/render/draw.ts, src/render/anim.ts
Do:     1. Add flareShade(flareLeft, flareFor): dark strength from the time since start and left. 2. Fade out in the first 0.3 s and back in the last 0.6 s. 3. Use it for gradient alpha and keep a 10 percent tint.
Check:  LOOK: npm run build, wait for a flare in mission 5: the dark melts away and returns softly.
Expect: a smooth fade both ways, with no flash
If stuck: Vision for aiming still changes at once; only the picture fades.

### P075.13  Move blizzard streaks by seconds   [SOL] [T5]
Goal:   The snow streaks fall at the same steady speed as before, now worked out from seconds.
Read:   design/animations.json, src/render/weather.ts, src/render/draw.ts
Change: src/render/weather.ts, src/render/draw.ts, test/app/weather.test.ts
Do:     1. Change streak to take seconds, converting each speed to pixels per second. 2. Pass tick times one thirtieth from drawWorld. 3. Update the existing streak test to use seconds.
Check:  LOOK: npm run build, start mission 8: the snow looks the same speed as before.
Expect: seventy streaks falling at a steady speed
If stuck: Multiply the old per-tick speeds by 30.

### P075.14  Pop the result stars one by one   [SOL] [T5]
Goal:   Each earned result star visibly swells past full size as it appears.
Read:   src/render/result.ts, src/web/main.ts, src/render/anim.ts
Change: src/render/anim.ts, src/render/result.ts, src/web/outcome.ts
Do:     1. Add starPop(t, index) in anim.ts: scale 0 to 1.2 to 1 over 0.3 s, starting 0.4 s apart from 0.4 s. 2. Give drawStars in result.ts the elapsed seconds and scale each filled star by starPop. 3. Pass the result screen's elapsed time to drawStars in main.ts. 4. Draw unearned stars as still outlines.
Check:  LOOK: npm run build, open out/sher-choti.html?result=won: the stars appear in turn, each swelling then settling.
Expect: stars popping in turn
If stuck: starsShown in src/app/results.ts already fills stars 0.4 s apart, so keep the same start times.

### P075.15  Shrink buttons while pressed   [SOL] [T1]
Goal:   A pressed button dips to 96 percent and is full size again within 80 ms.
Read:   src/app/screens.ts, test/app/screens.test.ts, design/animations.json
Change: src/app/screens.ts, test/app/screens.test.ts
Do:     1. Write the test "screens: press is 96 percent then full at 80 ms" in test/app/screens.test.ts. 2. Change pressScale(elapsedMs) to return 0.96 at 20 ms and 1 from 80 ms on. 3. Keep 1 for negative time, and update the older press test to the new numbers. 4. Leave drawScreen and hitTest untouched.
Check:  npm run test:one -- "screens: press is 96 percent"
Expect: 1 pass, 0 fail
If stuck: drawScreen already draws the pressed button with pressScale, so only the numbers change.

### P075.16  Animate the card pick   [SOL] [T1]
Goal:   While a pick is sent, drawCards grows the chosen card 6 percent and slides and fades the other two.
Read:   src/app/cards.ts, test/app/cards.test.ts, src/web/main.ts
Change: src/app/card-face.ts, src/web/main.ts
Do:     1. Write the test "cards: pose grows the pick and drops the others", checking cardPose and the boxes drawCards records. 2. Add cardPose(elapsedMs, index, chosen) returning scale, y offset and alpha over 120 ms. 3. Make drawCards take the chosen state from tickCards and place each card by cardPose. 4. Pass that state from main.ts to drawCards and keep the existing pick timing.
Check:  npm run test:one -- "cards: pose grows the pick"
Expect: 1 pass, 0 fail
If stuck: tickCards already times the pick and ignores further taps, so add no second timer.

### P075.17  Count coins up on the result   [SOL] [T1]
Goal:   coinsShown reaches the exact total 0.8 s after the last star, or at once after a tap.
Read:   src/app/results.ts, test/app/results.test.ts, src/web/main.ts
Change: src/web/main.ts, src/web/outcome.ts
Do:     1. Write the test "results: coin count takes 0.8 s and a tap skips it". 2. Change coinsShown from 1 s to 0.8 s and add a skipped flag that returns the total. 3. Update the older coin count test to 0.8 s. 4. In main.ts pass skipped true after a tap on the result screen.
Check:  npm run test:one -- "results: coin count takes"
Expect: 1 pass, 0 fail
If stuck: coinsShown already exists, so do not add a second counter.

### P075.18  Match the blast to its row   [SOL] [T5]
Goal:   The blast matches its animations.json row, and the Blast row is ticked.
Read:   design/animations.json, src/render/fx.ts
Change: src/render/fx.ts, test/app/fx.test.ts, docs/ANIMATIONS.md
Do:     1. Compare boomPose with the Blast row in animations.json. 2. Fix any differing number, using age in seconds. 3. Tick the row.
Check:  LOOK: npm run build, use a grenade in mission 2: an amber disc swells and fades around a shrinking core; then open docs/ANIMATIONS.md: the Blast row is ticked.
Expect: the amber disc and white core, and a ticked row
If stuck: The effects phase built this; do not rewrite it.

### P075.19  Match screen shake to its row   [SOL] [T5]
Goal:   Screen shake matches its row, and the Screen shake row is ticked.
Read:   design/animations.json, src/render/fx.ts, src/render/draw.ts
Change: src/render/fx.ts, test/app/fx.test.ts, docs/ANIMATIONS.md
Do:     1. Compare the shake constants with the Screen shake row. 2. Check decay runs once per rules tick, not once per drawn frame. 3. Tick the row.
Check:  LOOK: npm run build, take a shell hit in mission 7: the screen jolts briefly and settles; then open docs/ANIMATIONS.md: the Screen shake row is ticked.
Expect: a short jolt that fades, and a ticked row
If stuck: The shake switch in settings must be on for this look.

### P075.20  Match the hurt flash to its row   [SOL] [T5]
Goal:   A red edge glow shows briefly when the soldier is hit, and the Hurt flash row is ticked.
Read:   design/animations.json, src/render/fx.ts
Change: src/render/fx.ts, test/app/fx.test.ts, docs/ANIMATIONS.md
Do:     1. Compare hurtAlpha with the Hurt flash row. 2. Check the glow covers the screen edge only. 3. Tick the row.
Check:  LOOK: npm run build, take a hit in mission 1: the edges glow red and clear quickly; then open docs/ANIMATIONS.md: the Hurt flash row is ticked.
Expect: a red edge glow, and a ticked row
If stuck: Blood off does not remove this glow; it is a damage warning.

### P075.21  Show the level-up ring before cards   [SOL] [T5]
Goal:   The level-up sparks visibly leave the soldier before the cards cover him.
Read:   src/web/main.ts, src/render/fx.ts, design/animations.json
Change: src/web/main.ts, src/web/valley.ts, docs/ANIMATIONS.md
Do:     1. When choosing begins, keep calling fxStep with no events for 0.3 s in main.ts. 2. Draw the cards and accept card taps only after that delay. 3. Do not call the rules step during the delay. 4. Tick the Level-up row in docs/ANIMATIONS.md.
Check:  LOOK: npm run build, level up in mission 1: a ring flies out, then cards appear; docs/ANIMATIONS.md has Level-up ticked.
Expect: the ring, then the three cards, and a ticked row
If stuck: The ring burst already exists from phase 74; only delay the card overlay.

### P075.22  Match the boss shield to its row   [SOL] [T5]
Goal:   The shielded boss wears a dashed grey ring outside its body, and its row is ticked.
Read:   design/animations.json, src/render/draw.ts
Change: src/render/draw.ts, src/render/paint.ts, docs/ANIMATIONS.md
Do:     1. Compare the shielded drawing in drawEnemy with the Boss shield row. 2. Set dashed grey at the boss radius plus 12. 3. Tick the row.
Check:  LOOK: npm run build, start mission 10: the commander wears a dashed grey ring until bunkers fall; then open docs/ANIMATIONS.md: the Boss shield row is ticked.
Expect: a dashed ring clear of the body, and a ticked row
If stuck: Reset the line dash after drawing, or other outlines turn dashed.

### P075.23  Check every animation ignores frame rate   [ASTRA] [T1]
Goal:   A test proves the anim.ts helpers and effect ages give the same values at 30, 60 and 144 fps.
Read:   src/render/anim.ts, src/render/fx.ts, test/app/anim.test.ts
Change: test/app/anim.test.ts
Do:     1. Write the test "anim: same pose at 30, 60 and 144 fps" in test/app/anim.test.ts. 2. Sample every helper at matching seconds reached with each frame step. 3. Assert equal values, and that effects age only with rules ticks.
Check:  npm run test:one -- "anim: same pose at 30, 60 and 144 fps"
Expect: 1 pass, 0 fail
If stuck: Compare with a small tolerance because repeated addition drifts.

### P075.24  Measure draw time after and compare   [ASTRA] [T5]
Goal:   docs/ANIMATIONS.md shows Before and After draw times, with the After mean at most ten percent higher.
Read:   tools/draw-bench.ts, docs/ANIMATIONS.md, src/render/draw.ts
Change: docs/ANIMATIONS.md, src/render/fx.ts, src/render/draw.ts
Do:     1. Run node tools/draw-bench.ts three times and record the middle result under After. 2. If the average rose over ten percent, find the slowest new drawing and simplify it. 3. Measure again and record the final numbers and difference.
Check:  LOOK: open docs/ANIMATIONS.md: an After mean stands beside Before and is at most ten percent higher.
Expect: both times and their difference
If stuck: Use the same machine as before, with nothing else running.

### P075.25  Phase gate: small animations   [SOL] [T2]
Goal:   Every success line of this phase points at code or a test, and the phase is marked Converged.
Read:   specs/P075/spec.md, specs/P075/tasks.md
Change: specs/P075/tasks.md
Do:     1. Walk each success line in spec.md and point at the code or test that meets it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line without a pointer is missing work, so add a new pocket line for it.

## Verification

- All eighteen named motions plus coin count have individual observations in docs/ANIMATIONS.md. P075.21 uses a controlled Mission 1 Josh pickup in Chromium with and without WebGL. The mission stayed on tick four through ring expansion and card reveal. Premature taps and keys did not choose a card.
- P075.03 and .23 compare native loop timing and animation values across 30, 60 and 144 Hz. The display advances ring effects for 300 ms without advancing the world.
- P075.01–.02 and .24 record matched 300-frame tests and the initial overrun. The final median mean is within the 10% budget, with considerable run-to-run variation.
- Gameplay remains independent of drawing. The effects fingerprint test exercises fxStep and fxWatch and compares the same input stream over 90 seconds. The constitution check keeps rendering out of the simulation.
- Several cards needed scope updates because the Web report, card face and 3D view have separate renderers. See docs/REPAIRS.md. The sniper check uses the authored Mission 5 wave.

### P075.26  Bound the hit history and keep snapshots comparable   [SOL] [T1]
Goal:   A render snapshot can be cloned without retaining dead enemies.
Read:   src/render/draw.ts, src/render/fx.ts, test/app/fx.test.ts
Change: src/render/draw.ts, src/render/fx.ts, test/app/fx.test.ts
Do:     Key the hit history by enemy ID, expire unseen entries each tick and compare cloned states.
Check:  npm run test:one -- "fx: live hits can be cloned and expire"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.
