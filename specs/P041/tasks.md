Converged 2026-12-22

# P041 Powers on the field: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P041.01 [SOL] [T1] Test the Gussa power (repaired)
- [x] P041.02 [SOL] [T1] Test the Goli ammo power (repaired)
- [x] P041.03 [SOL] [T1] Test the Roshni light power (repaired)
- [x] P041.04 [SOL] [T1] Test the Tiranga power (repaired)
- [x] P041.05 [SOL] [T1] Test the Hawai air strike (repaired)
- [x] P041.06 [SOL] [T1] Test the Dawai medical box (repaired)
- [x] P041.07 [SOL] [T1] Test that timed powers run out (repaired)
- [x] P041.08 [SOL] [T1] Test where a dropped crate lands (repaired)
- [x] P041.09 [ASTRA] [T1] Keep dropped crates out of solid cover (repaired)
- [x] P041.26 [SOL] [T1] Refresh the paired ten-seed design runs after the two rule corrections
- [x] P041.10 [SOL] [T1] Test the pickup radius (repaired)
- [x] P041.11 [SOL] [T1] Move HUD timers into a pure function (repaired)
- [x] P041.12 [SOL] [T5] Show a shrinking bar on each timer (repaired)
- [x] P041.13 [SOL] [T5] Add a burst effect when a crate is taken (repaired)
- [x] P041.14 [SOL] [T5] Show the power name when picked up (repaired)
- [x] P041.15 [SOL] [T1] Choose a sound for each pick-up
- [x] P041.16 [SOL] [T1] Play the right pick-up sound in game
- [x] P041.17 [SOL] [T1] Compute the air strike plane position
- [x] P041.27 [SOL] [T1] Track the aircraft shadow from the active strike
- [x] P041.18 [SOL] [T5] Draw the plane shadow over the strike (repaired) (repaired)
- [x] P041.19 [SOL] [T1] Add a warm light tint for flares
- [x] P041.20 [SOL] [T1] Make crates bob with a moving shadow
- [x] P041.21 [SOL] [T1] Compute the edge arrow position
- [x] P041.22 [SOL] [T1] Choose which pick-ups get arrows (repaired)
- [x] P041.28 [SOL] [T1] Share supply artwork between the map and the edge of the screen
- [x] P041.23 [SOL] [T5] Draw arrows toward crates off screen (repaired)
- [x] P041.24 [SOL] [T5] Check all six powers in one played picture
- [x] P041.25 [SOL] [T2] Phase gate: powers on the field

### P041.01  Test the Gussa power   [SOL] [T1]
Goal:   A test proves gussa lasts 10 seconds and doubles both fire rate and damage.
Read:   test/core.test.ts, src/core/goals.ts, src/core/combat.ts
Change: test/rules/supplies.test.ts
Do:     1. Write the test "power gussa" that places that pick-up on the soldier and calls updatePickups. 2. Assert p.gussa equals 10 after pickup. 3. Fire weapons once and assert double damage and a cooldown that runs down twice as fast.
Check:  npm run test:one -- "power gussa"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Put one tough enemy in range so the rifle fires.

### P041.02  Test the Goli ammo power   [SOL] [T1]
Goal:   A test proves goli lasts 6 seconds and speeds firing by one and a half without more damage.
Read:   test/core.test.ts, src/core/goals.ts, src/core/combat.ts
Change: test/rules/supplies.test.ts
Do:     1. Write the test "power goli" that places that pick-up on the soldier and calls updatePickups. 2. Assert p.goli equals 6 after pickup. 3. Call fireWeapons once and assert damage unchanged and cooldown running 1.5 times faster.
Check:  npm run test:one -- "power goli"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Read the cooldown drop from p.cd after one tick.

### P041.03  Test the Roshni light power   [SOL] [T1]
Goal:   A test proves roshni gives 12 seconds of sight and slows every living enemy for 6 seconds.
Read:   test/core.test.ts, src/core/goals.ts, src/core/combat.ts
Change: test/rules/supplies.test.ts
Do:     1. Write the test "power roshni" that places that pick-up on the soldier and calls updatePickups. 2. Spawn three enemies before pickup. 3. Assert p.reveal is 12 and each enemy slow is 6. 4. Assert vision is no longer limited on a night mission copy.
Check:  npm run test:one -- "power roshni"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Copy the mission before adding night to it.

### P041.04  Test the Tiranga power   [SOL] [T1]
Goal:   A test proves tiranga fills health, lasts 12 seconds and speeds walking by 15 percent.
Read:   test/core.test.ts, src/core/goals.ts, src/core/sim.ts
Change: test/rules/supplies.test.ts
Do:     1. Write the test "power tiranga" that places that pick-up on the soldier and calls updatePickups. 2. Start at 10 health and assert health equals maximum after pickup. 3. Assert p.tiranga is 12, then step once and assert the soldier moved 15 percent farther.
Check:  npm run test:one -- "power tiranga"
Expect: 1 pass, 0 fail
If stuck: Compare the move with a second world without tiranga, using the same stick input and open ground.

### P041.05  Test the Hawai air strike   [SOL] [T1]
Goal:   A test proves the air strike makes nine blasts in one line through the soldier toward the nearest enemy.
Read:   test/core.test.ts, src/core/goals.ts, src/core/data/arsenal.ts
Change: test/rules/supplies.test.ts
Do:     1. Write the test "power hawai" that places that pick-up on the soldier and calls updatePickups. 2. Place one enemy straight to the east, then pick up. 3. Assert nine us blasts, 120 apart, all at the soldier height. 4. Assert radius 120 and damage 220 for each.
Check:  npm run test:one -- "power hawai"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. The middle blast sits exactly on the soldier.

### P041.06  Test the Dawai medical box   [SOL] [T1]
Goal:   A test proves dawai restores 30 health and never goes above the maximum.
Read:   test/core.test.ts, src/core/goals.ts, src/core/data/arsenal.ts
Change: test/rules/supplies.test.ts
Do:     1. Write the test "power dawai" that places that pick-up on the soldier and calls updatePickups. 2. Start at 50 health and assert 80 after pickup. 3. Start at 90 health and assert exactly 100. 4. Assert the pick-up is removed from the world.
Check:  npm run test:one -- "power dawai"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. The pick-up is removed by setting its value below zero.

### P041.07  Test that timed powers run out   [SOL] [T1]
Goal:   A test proves every timed power reaches zero on time and its effect stops.
Read:   test/core.test.ts, src/core/sim.ts, src/core/data/arsenal.ts
Change: src/core/sim.ts, test/rules/supplies.test.ts
Do:     1. Write the test "power timers expire" with all four timed powers set to their full seconds. 2. Step the world and assert goli is zero after 6 seconds, gussa after 10, the others after 12. 3. Keep the soldier health full so the run does not end. 4. Assert no timer ever goes below zero.
Check:  npm run test:one -- "power timers expire"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Answer any level-up cards during the run, or the world freezes.

### P041.08  Test where a dropped crate lands   [SOL] [T1]
Goal:   A test proves a timed crate lands 190 pixels from the soldier and at least 40 inside the map.
Read:   test/core.test.ts, src/core/goals.ts, src/core/data/missions.ts
Change: test/rules/supplies.test.ts
Do:     1. Write the test "crate drop position" on a mission copy with one drop at time zero and no obstacles. 2. Call updateScript and assert the crate is 190 from a centred soldier. 3. Move the soldier to a corner, repeat over 50 seeds, and assert 40 or more inside.
Check:  npm run test:one -- "crate drop position"
Expect: 1 pass, 0 fail
If stuck: Copy the mission object before changing drops and obstacles, and set the drop counter in timers to zero.

### P041.09  Keep dropped crates out of solid cover   [ASTRA] [T1]
Goal:   A dropped crate is pushed out of any rock, sandbag, post or truck.
Read:   src/core/goals.ts, test/core.test.ts, test/golden.test.ts
Change: src/core/goals.ts, test/rules/crate-cover.test.ts, test/golden.json
Do:     1. Write the test "crate never lands in cover", placing each of those four kinds where a drop would fall. 2. After choosing the spot, push it out of solid obstacles to radius plus 14, without new random calls. 3. Then run npm run test:golden once. 4. Only if golden fails: run npm run sim -- all 10, then node tools/export.ts, and say golden re-recorded.
Check:  npm run test:one -- "crate never lands"
Expect: 1 pass, 0 fail.
If stuck: Extra random calls would change every mission for no reason, and no mission may win under 3 of 10.

### P041.10  Test the pickup radius   [SOL] [T1]
Goal:   A test proves a crate is taken at 29.9 pixels and stays at 30.5.
Read:   test/core.test.ts, src/core/goals.ts, src/core/data/arsenal.ts
Change: test/rules/supplies.test.ts
Do:     1. Write the test "crate pickup radius" with a dawai box beside the soldier. 2. At distance 29.9 call updatePickups and assert it is collected. 3. At distance 30.5 assert it stays on the ground. 4. Assert crates are not pulled by the josh magnet.
Check:  npm run test:one -- "crate pickup radius"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. The radius is PLAYER.grab plus 8 for everything except josh.

### P041.11  Move HUD timers into a pure function   [SOL] [T1]
Goal:   powerRows gives every running power its seconds left and share of full time.
Read:   src/render/hud.ts, src/core/data/arsenal.ts, test/app/hud.test.ts
Change: src/render/field-panels.ts, test/app/hud.test.ts
Do:     1. Write the test "hud: buff list" with gussa at 5 and tiranga at 12. 2. Assert powerRows from hud.ts gives shares of 0.5 and 1 and skips the others. 3. Add share to each row, using POWERS for the full durations.
Check:  npm run test:one -- "hud: buff list"
Expect: 1 pass, 0 fail
If stuck: powerRows was built in phase 23; roshni uses the reveal field and lasts 12 seconds, not 6.

### P041.12  Show a shrinking bar on each timer   [SOL] [T5]
Goal:   Each power label has a bar that empties as its time runs out.
Read:   src/render/hud.ts, tools/peek.ts
Change: src/render/field-panels.ts, tools/peek.ts
Do:     1. In drawHud, draw a thin white bar under each power row, width times share. 2. Blink the row during its last two seconds. 3. Add the peek case timers: a world with all four timed powers at different times, drawn with drawWorld.
Check:  LOOK: run node tools/peek.ts timers and open out/peek.png; four labels show seconds and four bars of different lengths.
Expect: four stacked timers with unequal bars
If stuck: Keep each bar inside its own row of the design list box.

### P041.13  Add a burst effect when a crate is taken   [SOL] [T5]
Goal:   Taking a crate throws a short ring of sparks in that power colour.
Read:   src/render/draw.ts, src/core/types.ts
Change: src/render/draw.ts, src/web/main.ts, tools/peek.ts
Do:     1. In fxStep, on a pickup event, add 16 sparks around the soldier in the power colour. 2. Add one colour per pick-up kind in a table. 3. Skip josh, which emits no event. 4. Add the peek case "burst" drawn a few ticks after a pickup.
Check:  LOOK: run node tools/peek.ts burst and open out/peek.png; a ring of coloured sparks surrounds the soldier.
Expect: a visible spark ring around the soldier
If stuck: Effects may use the hash helper for spread, but must never touch the world or its random state.

### P041.14  Show the power name when picked up   [SOL] [T5]
Goal:   The name of the power floats above the soldier for one second.
Read:   src/render/draw.ts, src/core/data/strings.ts
Change: src/render/draw.ts, src/render/valley/overlay.ts
Do:     1. Keep a floating label in Fx with a text key and an age. 2. Set it from the pickup event to power. plus the kind. 3. Draw it rising above the soldier and fading over one second. 4. Extend the peek case "burst" to show the label.
Check:  LOOK: run node tools/peek.ts burst and open out/peek.png; the power name is readable above the soldier.
Expect: a named label above the spark ring
If stuck: The power strings already exist for all six kinds, so add no new text.

### P041.15  Choose a sound for each pick-up   [SOL] [T1]
Goal:   A function names the sound for every pick-up kind from the existing recipes.
Read:   design/sfx.json, src/core/types.ts, src/audio/sfx.ts
Change: src/audio/sfx.ts, test/app/powersound.test.ts
Do:     1. Write the test "sound: pickup kinds" for all pick-up kinds. 2. Add pickupSound(kind): gussa gussa, tiranga tiranga, hawai plane, roshni flare. 3. Use pickup for dawai and goli, and josh for josh. 4. Assert each returned name exists as a row in design/sfx.json. 5. Add no new recipe.
Check:  npm run test:one -- "sound: pickup kinds"
Expect: 1 pass, 0 fail
If stuck: Use a switch over PickupKind with no default, so a new kind fails the typecheck.

### P041.16  Play the right pick-up sound in game   [SOL] [T1]
Goal:   playEvents plays the gussa, tiranga and air strike pick-ups with their own recipes, one sound each.
Read:   src/web/audio.ts, src/audio/sfx.ts, design/sfx.json
Change: src/web/audio.ts, test/app/powersound.test.ts
Do:     1. Write the test "sound: pickup plays its own" with a fake globalThis.AudioContext recording setValueAtTime values. 2. For gussa, tiranga and hawai events assert one gain each, equal to the design row. 3. Copy any missing gussa, tiranga and plane rows from design/sfx.json into SFX. 4. Play pickupSound of the event kind, replacing the fixed pickup sound.
Check:  npm run test:one -- "sound: pickup plays"
Expect: 1 pass, 0 fail.
If stuck: The fake also needs buffer and filter methods, because play swallows errors and stays silent.

### P041.17  Compute the air strike plane position   [SOL] [T1]
Goal:   A pure function gives where the plane shadow is at any moment of a strike.
Read:   src/core/data/arsenal.ts, test/app/hud.test.ts
Change: src/render/hudmath.ts, test/app/hud.test.ts
Do:     1. Write the test "hud: plane path" for start, middle and end of a strike. 2. In the new file src/render/hudmath.ts add planePos(center, angle, age), flying 1200 pixels in 1 second. 3. At middle age it is over the centre. 4. Return null after the flight ends.
Check:  npm run test:one -- "hud: plane path"
Expect: 1 pass, 0 fail
If stuck: Angle zero points east and y grows downward, the same as everywhere in the game.

### P041.18  Draw the plane shadow over the strike   [SOL] [T5]
Goal:   A dark plane shape sweeps along the line of blasts when the air strike is taken.
Read:   src/render/draw.ts, src/render/hudmath.ts, tools/peek.ts
Change: src/render/draw.ts, src/render/valley/effect-combat.ts, tools/peek.ts
Do:     1. On a hawai pickup event, store centre and angle from the hawai blasts in Fx. 2. Age it in fxStep and draw a see-through plane shadow at planePos. 3. Add the peek case "plane" at half the flight.
Check:  LOOK: run node tools/peek.ts plane and open out/peek.png; a plane shaped shadow lies along the line of warning circles.
Expect: a plane shadow aligned with nine circles
If stuck: The blasts already exist on the same tick as the event, so take the angle from the first and last.

### P041.19  Add a warm light tint for flares   [SOL] [T1]
Goal:   A warm tint whose strength follows flare or roshni time is used by drawWorld.
Read:   src/render/draw.ts, src/render/hudmath.ts
Change: src/render/hudmath.ts, src/render/draw.ts, test/app/hud.test.ts
Do:     1. Write the test "hud: flare tint" for zero, one and ten seconds left. 2. In it also assert the text of src/render/draw.ts contains tintAlpha(. 3. Add tintAlpha(secondsLeft): zero at none, 0.12 from two seconds, fading between. 4. Use it in drawWorld with the larger of flare and reveal time, replacing the fixed night flare box.
Check:  npm run test:one -- "hud: flare tint"
Expect: 1 pass, 0 fail
If stuck: The tint must also show in daylight missions after a roshni pickup, without darkening anything.

### P041.20  Make crates bob with a moving shadow   [SOL] [T1]
Goal:   drawPickup lifts every crate and shrinks its shadow by crateBob, which stays within 4 pixels.
Read:   src/render/draw.ts, src/render/hudmath.ts
Change: src/render/hudmath.ts, src/render/draw.ts, test/app/hud.test.ts
Do:     1. Write the test "hud: crate bob" asserting height stays within 4 pixels and changes over time. 2. In it also assert the text of src/render/draw.ts contains crateBob(. 3. Add crateBob(t, x) returning lift and shadow radius, larger when the crate is low. 4. Use it in drawPickup for every kind except josh.
Check:  npm run test:one -- "hud: crate bob"
Expect: 1 pass, 0 fail
If stuck: Offset the phase by x so neighbouring crates do not move together.

### P041.21  Compute the edge arrow position   [SOL] [T1]
Goal:   edgeArrow gives an inside-screen point and angle for a hidden crate, and null on screen.
Read:   src/render/hud.ts, test/app/hud.test.ts
Change: test/app/hud.test.ts, src/render/hud.ts
Do:     1. Write the test "hud: edge arrow for a crate" with crates right, below and on screen. 2. Call edgeArrow from hud.ts with crate position minus camera position. 3. Assert hidden ones stay within x 30 to 690 and y 180 to 1070. 4. Change hud.ts only if the test fails.
Check:  npm run test:one -- "hud: edge arrow"
Expect: 1 pass, 0 fail
If stuck: edgeArrow was built in phase 23, so do not add a second one.

### P041.22  Choose which pick-ups get arrows   [SOL] [T1]
Goal:   crateTargets returns at most four crates, nearest first, and never josh.
Read:   src/render/hud.ts, src/core/types.ts, test/app/hud.test.ts
Change: src/render/hud-edge.ts, src/render/hud.ts, test/app/hud.test.ts
Do:     1. Write the test "hud: arrow targets" with josh, dawai, goli and three gussa crates. 2. Add crateTargets(pickups, soldier) in hud.ts, leaving the input unchanged. 3. Skip josh, sort by distance to the soldier and keep four. 4. Make drawHud use it for the crate arrows.
Check:  npm run test:one -- "hud: arrow targets"
Expect: 1 pass, 0 fail
If stuck: drawHud already draws crate arrows from phase 23, so replace that filter rather than adding one.

### P041.23  Draw arrows toward crates off screen   [SOL] [T5]
Goal:   Each edge arrow for a hidden crate carries a small picture of that crate.
Read:   src/render/hud.ts, src/render/draw.ts, tools/peek.ts
Change: src/render/field-cue.ts, src/render/hud-edge.ts, tools/peek.ts
Do:     1. In drawHud, draw a small drawPickup icon just inside each crate arrow. 2. Keep the arrows after night and storm darkness. 3. Add the peek case arrows with three crates far outside the view, drawn with drawWorld.
Check:  LOOK: run node tools/peek.ts arrows and open out/peek.png; three arrows with small crate pictures sit on the edges.
Expect: three edge arrows pointing outward
If stuck: Draw arrows after the night and storm darkness, or they vanish exactly when they matter.

### P041.24  Check all six powers in one played picture   [SOL] [T5]
Goal:   One picture shows every crate kind on the ground, clearly told apart.
Read:   src/render/draw.ts, tools/peek.ts
Change: tools/peek.ts
Do:     1. Add the peek case "crates" with all six crate kinds in two rows on snow. 2. Add the same six again on a dark night background. 3. Label each with its power name from the strings. 4. Change no game drawing in this pocket, only the peek tool.
Check:  LOOK: run node tools/peek.ts crates and open out/peek.png; all six kinds are different on both backgrounds.
Expect: twelve crates, six distinct shapes, all labelled
If stuck: If two look alike or one vanishes on a background, append a new line to tasks.md rather than fixing here.

### P041.25  Phase gate: powers on the field   [SOL] [T2]
Goal:   Every success line of phase 41 points at code or a passing test, and the phase is marked Converged.
Read:   specs/P041/spec.md, specs/P041/tasks.md, tools/which-tests.ts
Change: specs/P041/tasks.md
Do:     1. Walk the success list in the spec and point at the code or test for each line. 2. Append any missing work as new lines P041.26 onward, without editing earlier lines. 3. When nothing is missing, write Converged and the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test or code to point at is missing work, so append it rather than ticking it.

### P041.26  Refresh the paired ten-seed design runs after the two rule corrections   [SOL] [T1]
Goal:   Keep the exported outcomes aligned with golden checks.
Read:   design/data.json
Change: design/data.json
Do:     Copy the paired design export after verifying all other sections are unchanged.
Check:  npm run test:golden
Expect: All twenty outcomes agree.
If stuck: Keep the same indicators in both game views.

### P041.27  Track the aircraft shadow from the active strike   [SOL] [T1]
Goal:   Use only the freshest nine warning marks.
Read:   src/render/hudmath.ts, src/render/draw.ts, src/web/main.ts
Change: src/render/hudmath.ts, src/render/draw.ts, src/web/main.ts
Do:     Share one outline and age the flight in the effects layer.
Check:  npm run test:one -- "hud: plane path"
Expect: The aircraft crosses the target center on time.
If stuck: Keep the same indicators in both game views.

### P041.28  Share supply artwork between the map and the edge of the screen   [SOL] [T1]
Goal:   Keep each supply recognizable at both sizes.
Read:   src/render/draw.ts, src/render/pickup-icon.ts
Change: src/render/draw.ts, src/render/pickup-icon.ts
Do:     Separate the crate outline from its height and shadow.
Check:  node tools/peek.ts plane
Expect: A pixel comparison of the original and extracted artwork is identical.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- The supplies suite covers all six pickups, collection radius and 180/300/360 tick expiries. Replacing each of four powers on its last tick also yielded the full duration and one tick less after the following update.
- Drop placement keeps a 14 px clearance from solid cover and preserves the seeded random sequence. The crate-cover suite checks all four obstacle shapes and constrained edges. The map sweep covered 742 solid objects.
- Timers show seconds plus remaining bars in field-panels. The timer and pickup previews cover translated names and effects. The 3D pass projects the label, burst and shared strike path. A same-frame comparison shows the shadow over the line of warning marks.
- Pickup sound recipes are covered by powersound. The field arrows keep objective priority, visibility limits and a cap of four markers. The arrows and crates previews verify distinct supply symbols against snow and darkness.
- Golden re-recorded after the timer and placement changes. Missions 7, 8, 9, 10, 14, 15, 19 and 20 changed deterministic fingerprints. The design export differs only in runs. Ten seeds per mission produced 188 campaign wins and 481 stars, previously 185 and 473. Mission 19 rose from 9 to 10 wins and mission 20 from 3 to 5. Prior recorded inputs may diverge. Recheck difficulty at P097.
