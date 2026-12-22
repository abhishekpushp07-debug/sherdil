# S019 HUD 2.0: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S019.01 [STD] [T1] Start the HUD view with health
- [ ] S019.02 [STD] [T1] Show armour and its wear
- [ ] S019.03 [STD] [T1] Show the ammunition
- [ ] S019.04 [STD] [T1] Warn of a low magazine
- [ ] S019.05 [STD] [T1] Show the stance
- [ ] S019.06 [STD] [T1] Show whether they see you
- [ ] S019.07 [STD] [T1] Ring your noise on the ground
- [ ] S019.08 [STD] [T1] Size the reticle by chance
- [ ] S019.09 [STD] [T1] Show the aim settling
- [ ] S019.10 [STD] [T1] Point to the objective
- [ ] S019.11 [STD] [T1] Draw the mini-map base
- [ ] S019.12 [STD] [T1] Mark known enemies and noises on the map
- [ ] S019.13 [MAX] [T1] Mark threats off screen or tiny
- [ ] S019.14 [MAX] [T1] Draw the HUD elements
- [ ] S019.15 [STD] [T1] Fade panels over the action
- [ ] S019.16 [MAX] [T1] Measure every text and icon
- [ ] S019.17 [STD] [T1] Fit the HUD on a Fold
- [ ] S019.18 [MAX] [T5] Put the HUD on the game screen
- [ ] S019.19 [MAX] [T5] Check the HUD on a tiny screen
- [ ] S019.20 [STD] [T1] Build the inventory list
- [ ] S019.21 [STD] [T1] Open the pack while playing
- [ ] S019.22 [MAX] [T1] Drop from the pack by tapping
- [ ] S019.23 [MAX] [T5] Draw the pack and check an open Fold
- [ ] S019.24 [STD] [T1] Name the HUD and pack words
- [ ] S019.25 [STD] [T2] Phase gate: HUD 2.0

### S019.01  Start the HUD view with health   [STD] [T1]
Goal:   hudView returns a health element with the soldier's share of 100 and a mark at 75, placed at the layout's health anchor.
Read:   src/app2/layout.ts, design2/screens.json, src/core2/types.ts
Change: src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: health bar shows the 75 mark": health 40 gives fill 0.4, mark 0.75, box from the anchor in landscape and square. 2. Define HudElement as a union: bar, icon, text, eye, ring, reticle, map, marker. 3. Add hudView(world, class, view, screenPoints) as a pure function that reads only.
Check:  npm run test:one -- "hud: health bar shows the 75 mark"
Expect: 1 pass, 0 fail
If stuck: Health below 25 turns the bar red.

### S019.02  Show armour and its wear   [STD] [T1]
Goal:   Worn vest and helmet appear as icons with their level and remaining durability share, and absent ones show nothing.
Read:   src/app2/hud2.ts, src/core2/damage.ts
Change: src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: vest and helmet show durability": vest2 at 85 of 170 gives level 2, share 0.5; no helmet gives no helmet element. 2. Place both beside the health bar. 3. Take maximum durability from src/core2/damage.ts.
Check:  npm run test:one -- "hud: vest and helmet show durability"
Expect: 1 pass, 0 fail
If stuck: Show level as a digit, not only colour.

### S019.03  Show the ammunition   [STD] [T1]
Goal:   The HUD shows magazine and reserve rounds, calibre and ammo type of the weapon in hand, and follows a swap.
Read:   src/app2/hud2.ts, src/core2/data/weapons.ts, src/core2/ammo.ts, src/core2/types.ts
Change: src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: magazine and reserve for the held gun": INSAS 12 in magazine, 60 reserve gives 12 / 60, 5.56, ball; pistol swap changes all four. 2. Magazine is gun.mag, reserve soldier.ammo of its calibre, type gun.ammoType or ball. 3. Place at the weapons anchor, held gun large, other two small. 4. Khukri shows no numbers.
Check:  npm run test:one -- "hud: magazine and reserve for the held gun"
Expect: 1 pass, 0 fail
If stuck: Reserve means reserve of that calibre only.
Criteria: D3.4

### S019.04  Warn of a low magazine   [STD] [T1]
Goal:   The magazine number flashes when rounds are at or below 25 percent of the magazine size.
Read:   src/app2/hud2.ts, src/core2/data/weapons.ts
Change: src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: magazine flashes at a quarter": 30-round magazine: 8 steady, 7 flashes on alternate 8-tick spans; 0 flashes. 2. Take magazine size from the weapon table in src/core2/data/weapons.ts. 3. Derive flash phase from world tick.
Check:  npm run test:one -- "hud: magazine flashes at a quarter"
Expect: 1 pass, 0 fail
If stuck: 25 percent of 30 is 7.5, so 8 does not flash.

### S019.05  Show the stance   [STD] [T1]
Goal:   One stance icon shows stand, crouch, prone, ducked, peeking or rolling as the soldier is.
Read:   src/app2/hud2.ts, src/core2/types.ts, src/core2/takecover.ts
Change: src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: stance icon follows the soldier": set each of the six states; icon id matches; cover posture wins over stance, rolling wins over both. 2. Handle the union with a never check. 3. Place above the health bar.
Check:  npm run test:one -- "hud: stance icon follows the soldier"
Expect: 1 pass, 0 fail
If stuck: Six small stick figures, readable by shape alone.

### S019.06  Show whether they see you   [STD] [T1]
Goal:   The eye is hidden when all awareness is 0, noticed with a fill equal to the highest awareness below 100, and seen at 100.
Read:   src/app2/hud2.ts, src/core2/ai/senses.ts
Change: src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: eye shows hidden, noticed, seen": three foes with foe.aware 0 give hidden; one at aware 60 gives noticed 0.6; one at aware 100 gives seen. 2. Ignore dead and surrendered foes. 3. Place at the eye anchor; closed, half-open and open eye shapes.
Check:  npm run test:one -- "hud: eye shows hidden, noticed, seen"
Expect: 1 pass, 0 fail
If stuck: Awareness runs 0 to 100 per foe.
Criteria: C1.4

### S019.07  Ring your noise on the ground   [STD] [T1]
Goal:   The noise ring's radius in metres equals the loudest noise the soldier made this tick, fading over 1 s.
Read:   src/app2/hud2.ts, src/core2/noise.ts, design2/senses.json
Change: src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: noise ring matches current noise": walking 6 m, running 14, prone 1; standing still none; a shot gives the weapon noise number; gone 1 s later. 2. Read the soldier's noise events from src/core2/noise.ts; footsteps come every 0.5 s. 3. Ring fades to nothing over 1 s by world tick. 4. Return ring element with world centre and radius; drawing is later.
Check:  npm run test:one -- "hud: noise ring matches current noise"
Expect: 1 pass, 0 fail
If stuck: Surface multipliers are already inside the event radius.
Criteria: C2.4

### S019.08  Size the reticle by chance   [STD] [T1]
Goal:   The reticle on the current target has radius 44, 34, 26 or 18 for hit chance under 0.25, 0.5, 0.75 and above.
Read:   src/app2/hud2.ts, src/core2/aim.ts
Change: src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: reticle size follows hit chance band": chances 0.1, 0.3, 0.6, 0.8 give the four radii; no target gives no reticle. 2. Use the hit chance function of src/core2/aim.ts; do not recompute it. 3. Put it at the target's screen point passed in.
Check:  npm run test:one -- "hud: reticle size follows hit chance band"
Expect: 1 pass, 0 fail
If stuck: Chance 0 behind cover draws a crossed 44 ring.
Criteria: D7.4

### S019.09  Show the aim settling   [STD] [T1]
Goal:   The arc around the reticle shows settle progress from 0 to 1 and is gone on the tick the first shot leaves.
Read:   src/app2/hud2.ts, src/core2/fire.ts, src/core2/data/weapons.ts, src/core2/types.ts
Change: src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: settle arc closes before firing": INSAS on a new target: progress rises each tick; at the shot it is absent. 2. Progress is soldier.aim.settle against the weapon's settle time; add no timer. 3. Goli roko shows the reticle with a bar across it and no arc.
Check:  npm run test:one -- "hud: settle arc closes before firing"
Expect: 1 pass, 0 fail
If stuck: A weapon with settle 0 never shows the arc.

### S019.10  Point to the objective   [STD] [T1]
Goal:   The objective element shows the first unfinished objective's text key and the distance to it in whole metres.
Read:   src/app2/hud2.ts, src/core2/scenario.ts, src/core2/types.ts
Change: src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: objective shows step and distance": objective at 120 m east shows 120; move 20 m closer shows 100; all done shows none. 2. Take the objective list {key, pos or null, done} as hudView input; phase 21 fills it from the world. 3. Place at the objective anchor.
Check:  npm run test:one -- "hud: objective shows step and distance"
Expect: 1 pass, 0 fail
If stuck: An objective without a position shows text only.
Criteria: G1.2

### S019.11  Draw the mini-map base   [STD] [T1]
Goal:   The map element holds cover within 40 m of the soldier, north up, with the soldier at its centre.
Read:   src/app2/hud2.ts, src/core2/cover.ts
Change: src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: map shows cover north up": cover 20 m north sits halfway up the map; cover 50 m away is absent; soldier facing does not rotate it. 2. Add map points in map-box units. 3. Low cover thin, high cover thick.
Check:  npm run test:one -- "hud: map shows cover north up"
Expect: 1 pass, 0 fail
If stuck: North is negative y if the world uses screen-style axes; check the types.

### S019.12  Mark known enemies and noises on the map   [STD] [T1]
Goal:   The map shows foes seen in the last 5 s at their last seen place, a view cone only for tagged foes, heard noises as ripples for 1.5 s, and the objective marked or clamped to the edge.
Read:   src/app2/hud2.ts, src/core2/data/index.ts, src/core2/data/weapons.ts, test/app2/hud2.test.ts
Change: src/app2/hud2.ts, src/core2/types.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: map shows only what the soldier knows": unseen foe absent; seen then hidden stays 5 s at the old place; tagged foe has a cone. 2. Add: a foe's shot 30 m away ripples 45 ticks; a seen foe or objective 120 m away sits on the map edge. 3. Seen means listed in world.visible; keep last-seen memory in the HUD state passed in. Add optional tagged flag to Foe. 4. The cone is FOES2[kind].cone degrees about foe.facing, 12 m long on the map. 5. Ripple for each foe shot event when WEAPONS2[weapon].noise reaches the soldier; never his own.
Check:  npm run test:one -- "hud: map shows only what the soldier knows"
Expect: 1 pass, 0 fail
If stuck: Never draw a foe the soldier has not seen.

### S019.13  Mark threats off screen or tiny   [MAX] [T1]
Goal:   Aware or firing foes off screen get edge markers; tiny ones on screen get a ring.
Read:   src/app2/hud2.ts, src/app2/look.ts, src/core2/types.ts, test/app2/hud2.test.ts
Change: src/app2/hud2.ts, test/app2/hud2.test.ts, src/app2/look.ts
Do:     1. Write the test "hud: unseen threats get a marker or ring": heading 0, zoom 1: aware foe 120 m behind gives a marker "120 m"; 200 m ahead a ring; 30 m ahead nothing. 2. Add cases: an unaware foe gives nothing; 8 threats give 6, nearest first. 3. Build edgeMarkers(world, view, camera) with onScreen and figurePx from look.ts: threat means aware 100, aiming or just shot. 4. Edge spot follows the bearing from look: behind sits at the bottom edge. Clear of buttons and map. 5. Markers and rings carry a warning flag that pulses size; assert size differs 8 ticks apart. Phases 46 to 57 set it.
Check:  npm run test:one -- "hud: unseen threats get a marker or ring"
Expect: 1 pass, 0 fail
If stuck: This marker is what makes a far shot fair: never hide one to tidy the screen.

### S019.14  Draw the HUD elements   [MAX] [T1]
Goal:   drawHud2 draws every element kind of HudView on a canvas inside its box.
Read:   src/app2/hud2.ts, src/render/primitives.ts, test/app/fake-canvas.ts
Change: src/render/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: every element is drawn": build a view with all kinds, draw on the fake canvas, assert marks inside each element's box. 2. Add drawHud2(c, view) using box, disc, line and text. 3. Switch on the union with a never check. 4. Draw the noise ring as a ground ellipse from projected points.
Check:  npm run test:one -- "hud: every element is drawn"
Expect: 1 pass, 0 fail
If stuck: Ring points come from the view; render code does no 3D.

### S019.15  Fade panels over the action   [STD] [T1]
Goal:   Any panel, map or text that would overlap the soldier's or target's screen rectangle is drawn at 0.15 opacity.
Read:   src/app2/hud2.ts, src/app2/layout.ts
Change: src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: nothing covers soldier or target": rectangles placed under map, objective, health and weapons: each overlapped element gets alpha 0.15, others 1. 2. Take the two screen rectangles as hudView input. 3. Reticle and arc are exempt: they ring the target without filling it. 4. Also assert the reticle's inner radius leaves the target's centre clear.
Check:  npm run test:one -- "hud: nothing covers soldier or target"
Expect: 1 pass, 0 fail
If stuck: Fade, do not move; moving HUD confuses thumbs.
Criteria: I8.2

### S019.16  Measure every text and icon   [MAX] [T1]
Goal:   At 640x320 every HUD text is at least 24 units and every icon at least 41.
Read:   src/app2/hud2.ts, src/render/hud2.ts, src/app2/layout.ts, src/app/fitText.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: readable on a 640 by 320 screen": place the view at 640x320; measure texts with the canvas in all three languages; assert sizes and boxes. 2. Text at least 24 units, icons 41 units, which is over 18 px at this size. 3. Fit long strings with fitText. 4. Include health, armour, ammo, stance, noise, eye, objective, mini-map and edge markers.
Check:  npm run test:one -- "hud: readable on a 640 by 320 screen"
Expect: 1 pass, 0 fail
If stuck: Scale there is about 0.444 per unit.
Criteria: I8.1

### S019.17  Fit the HUD on a Fold   [STD] [T1]
Goal:   In square layout no HUD element overlaps another, a button anchor, or the 24-unit band either side of centre.
Read:   src/app2/hud2.ts, src/app2/layout.ts, design2/screens.json
Change: src/app2/hud2.ts, design2/screens.json, test/app2/hud2.test.ts
Do:     1. Write the test "hud: square layout keeps the crease clear": at 720x720, 720x865 and 865x720 check all elements against each other, buttons and band. 2. Reticle, ring and arc are on the world and exempt from the band. 3. Move anchors in screens.json if needed.
Check:  npm run test:one -- "hud: square layout keeps the crease clear"
Expect: 1 pass, 0 fail
If stuck: Keep the layout tests of phase 10 passing.

### S019.18  Put the HUD on the game screen   [MAX] [T5]
Goal:   The v2 page draws the HUD over the 3D field with the noise ring on the ground.
Read:   src/web/play2.ts, src/app2/hud2.ts, src/render/hud2.ts, src/web/scenes.ts
Change: src/web/play2.ts, src/web/scenes.ts
Do:     1. In play2 project soldier, target, ring and foe points with the field2 camera into logical units. 2. Each frame call hudView with the scenario objectives and edgeMarkers with the camera, then drawHud2. 3. Register see-scene v2-hud in src/web/scenes.ts: show world, one target, soldier walking.
Check:  SEE: npm run see -- v2-hud --size 2400x1080; health, armour, ammo, stance, eye, map, objective visible; ring round the feet; soldier and target uncovered
Expect: all criteria true in the picture
If stuck: Add a third step only if projection needs camera.ts screenPoint changes: then project inside play2.

### S019.19  Check the HUD on a tiny screen   [MAX] [T5]
Goal:   The HUD at 640 by 320 is readable without zooming.
Read:   src/app2/hud2.ts, src/render/hud2.ts, src/web/scenes.ts
Change: src/app2/hud2.ts, src/render/hud2.ts
Do:     1. Capture v2-hud at 640x320. 2. Read every number in the picture; enlarge any that is unclear. 3. Capture again after changes.
Check:  SEE: npm run see -- v2-hud --size 640x320; magazine, reserve, health, stance and eye readable at actual size; nothing over the soldier
Expect: all criteria true in the picture
If stuck: Keep the 640 by 320 test passing.

### S019.20  Build the inventory list   [STD] [T1]
Goal:   inventoryView lists each pack entry and reserve with count and weight, a capacity bar, and an overloaded warning above 80 percent.
Read:   src/core2/inventory.ts, src/core2/items.ts, src/core2/stamina.ts
Change: src/app2/inventory.ts, test/app2/inventory2.test.ts
Do:     1. Write the test "pack panel: lists weights and capacity bar": 61 of 75 weight shows bar 0.81 and warning; 60 of 75 shows none; rows sum to the total. 2. Add inventoryView(world, class, view) with one row per entry. 3. Use carriedWeight, packCapacity and overloaded from src/core2/inventory.ts. 4. Panel sits on one side; soldier stays visible.
Check:  npm run test:one -- "pack panel: lists weights and capacity bar"
Expect: 1 pass, 0 fail
If stuck: In square keep the panel right of the crease.
Criteria: A4.4

### S019.21  Open the pack while playing   [STD] [T1]
Goal:   With the pack open the panel is fully shown within 0.15 s, the world keeps ticking, and the soldier cannot exceed walk speed.
Read:   src/app2/inventory.ts, src/core2/types.ts, src/core2/move.ts, src/core2/step.ts
Change: src/app2/inventory.ts, src/core2/types.ts, src/core2/move.ts, test/app2/inventory2.test.ts
Do:     1. Write the test "pack panel: opens fast, never pauses, walks only": open, full stick for 30 ticks: speed 2.2 m/s, tick advanced 30, no roll or sprint. 2. Add Input2 flag packOpen. 3. In move.ts cap speed and block sprint and roll while it is set. 4. Panel slide progress reaches 1 by 0.15 s.
Check:  npm run test:one -- "pack panel: opens fast, never pauses, walks only"
Expect: 1 pass, 0 fail
If stuck: Royale arrives later; no mode may pause for this panel.
Criteria: A4.2

### S019.22  Drop from the pack by tapping   [MAX] [T1]
Goal:   Tapping a row's drop target drops that stack into the world.
Read:   src/app2/inventory.ts, src/core2/inventory.ts, src/core2/types.ts, test/app2/inventory2.test.ts
Change: src/app2/inventory.ts, test/app2/inventory2.test.ts
Do:     1. Write the test "pack panel: a row tap drops that stack": tap the second row's drop box, step the world with the returned dropPack; that stack lies on the ground. 2. Add packHit(view, point): drop, half drop, close or nothing. 3. Half drop splits the stack; rows are at least 100 units tall.
Check:  npm run test:one -- "pack panel: a row tap drops that stack"
Expect: 1 pass, 0 fail
If stuck: Use the dropPack shape from phase 8.

### S019.23  Draw the pack and check an open Fold   [MAX] [T5]
Goal:   On an open Fold the HUD and the open pack sit clear of the soldier and the centre line.
Read:   src/app2/inventory.ts, src/web/play2.ts, src/render/hud2.ts, design2/screens.json
Change: src/render/hud2.ts, src/web/play2.ts, src/web/scenes.ts, design2/screens.json
Do:     1. Draw the panel rows, names, counts, weights, drop boxes and capacity bar. 2. Register see-scene v2-pack in src/web/scenes.ts: loaded soldier, HUD on, pack open. 3. Capture at the Fold size, move anchors in screens.json if anything overlaps, capture again.
Check:  SEE: npm run see -- v2-pack --size 2176x1812; rows with name, count, weight and drop box; warning on capacity bar; map, health and soldier uncovered; nothing across the middle line
Expect: all criteria true in the picture
If stuck: Keep the square layout test passing.

### S019.24  Name the HUD and pack words   [STD] [T1]
Goal:   Every text key the HUD and pack panel use has Hinglish, Hindi and English strings.
Read:   src/app2/hud2.ts, src/app2/inventory.ts, src/core/data/strings.ts
Change: src/core/data/strings.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: every label has three languages": collect keys from hudView and inventoryView over the show world; each has three non-empty entries. 2. Add rows such as Jhola, Bhaari, Phenko, Aadha, Band karo, Maqsad, m. 3. Return keys, not words, from both view functions.
Check:  npm run test:one -- "hud: every label has three languages"
Expect: 1 pass, 0 fail
If stuck: Hindi column in Devanagari.

### S019.25  Phase gate: HUD 2.0   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S019/spec.md, specs/S019/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S019/tasks.md, docs/v2/SCORE.md, specs/S019/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
