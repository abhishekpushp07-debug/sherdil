# S062 Zinda duniya: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S062.01 [STD] [T1] Write the ambient table for every scene
- [ ] S062.02 [STD] [T1] Build three calm scenes to look at
- [ ] S062.03 [STD] [T1] Schedule far events from the seed
- [ ] S062.04 [STD] [T1] Emit far events while the world steps
- [ ] S062.05 [STD] [T1] Write the rules for how the world reacts
- [ ] S062.06 [MAX] [T5] Draw bird flocks
- [ ] S062.07 [STD] [T5] Bend trees and grass in the wind
- [ ] S062.08 [STD] [T5] Drift snow and pollen
- [ ] S062.09 [MAX] [T5] Raise smoke from chimneys and fires
- [ ] S062.10 [STD] [T5] Hang bunting and flags
- [ ] S062.11 [STD] [T5] Swing hanging lamps
- [ ] S062.12 [MAX] [T5] Send birds up at a shot
- [ ] S062.13 [STD] [T5] Bang loose doors and drop branch snow
- [ ] S062.14 [MAX] [T1] Place far things around the camera
- [ ] S062.15 [MAX] [T5] Fly a helicopter across the sky
- [ ] S062.16 [MAX] [T5] Show far flashes, convoy and patrol
- [ ] S062.17 [MAX] [T5] Voice the far events
- [ ] S062.18 [STD] [T5] Voice wings and banging doors
- [ ] S062.19 [STD] [T1] Show sentries chatting in bubbles
- [ ] S062.20 [MAX] [T5] Animate warming, smoking and yawning
- [ ] S062.21 [STD] [T1] Let the player use a chat to slip past
- [ ] S062.22 [STD] [T1] Obey the reduce-motion setting
- [ ] S062.23 [STD] [T2] Measure the ambient cost per frame
- [ ] S062.24 [MAX] [T5] Watch thirty still seconds in three places
- [ ] S062.25 [STD] [T2] Phase gate: Zinda duniya

### S062.01  Write the ambient table for every scene   [STD] [T1]
Goal:   design2/ambient.json names, for meadow, forest camp, snow slope and a default, which moving things each scene has, and every entry has at least three kinds.
Read:   design2/weather.json, docs/v2/CHECKS.md
Change: design2/ambient.json, test/app2/ambient.test.ts
Do:     1. Write the test "ambient: every scene lists moving life" in test/app2/ambient.test.ts: read design2/ambient.json; ids meadow, forest_camp, snow_slope, default; each has 3 or more kinds; counts above 0. 2. Kinds: birds, wind, snow, pollen, smoke, bunting, flag, lamp. Each row is {kind, count}; no positions in the file. 3. meadow: birds 12, wind 1, pollen 200, bunting 3, flag 1. forest_camp: birds 8, wind 1, smoke 2, lamp 4. snow_slope: birds 5, snow 600, smoke 1, flag 2. 4. default: birds 6, wind 1, smoke 1.
Check:  npm run test:one -- "ambient: every scene lists moving life"
Expect: 1 pass, 0 fail
If stuck: Bunting is plain coloured triangles with no words, marks or national colours.

### S062.02  Build three calm scenes to look at   [STD] [T1]
Goal:   Scenarios alive_meadow, alive_camp and alive_snow build from a seed and, with no input for 30 seconds, nobody enters combat.
Read:   src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenario.ts
Change: src/core2/scenarios/alive.ts, test/core2/far.test.ts
Do:     1. Write the test "far: three calm scenes build and stay quiet" in test/core2/far.test.ts. 2. Build all three at seed 1, step 900 ticks, empty input: each has at least 2 foes, all still in routine, soldier health 100. 3. Each 80 x 80 m from prefabs: meadow with two huts and a tent; camp with three tents, two fires, four lamps; snow slope with rocks and one hut. 4. Two sentries each with a chat routine, 40 m or more from the soldier's start, facing away. 5. Register alive_meadow, alive_camp and alive_snow in src/core2/scenarios/index.ts.
Check:  npm run test:one -- "far: three calm scenes build and stay quiet"
Expect: 1 pass, 0 fail
If stuck: If a sentry notices the soldier, move the post farther; do not change senses numbers.

### S062.03  Schedule far events from the seed   [STD] [T1]
Goal:   farSchedule(seed, seconds) returns the same helicopter, ridge flash, convoy and skyline patrol events for the same seed, the first within 20 seconds.
Read:   src/core2/types.ts, src/core/rng.ts
Change: src/core2/far.ts, test/core2/far.test.ts
Do:     1. Write the test "far: same seed gives the same schedule" in test/core2/far.test.ts. 2. Two calls equal; seeds 1 and 2 differ; 600 s holds all four kinds; first event at or before 20 s. 3. In src/core2/far.ts add union FarEvent: heli, flash, convoy, patrol, each with start second, duration, bearing in radians, distance in metres. 4. Gaps 40 to 90 s. Heli 20 s at 300 to 600 m; flash 2 s at 900 to 1700 m; convoy 40 s, patrol 30 s. 5. Use a new Rng from the seed so the world's own draws do not change.
Check:  npm run test:one -- "far: same seed gives the same schedule"
Expect: 1 pass, 0 fail
If stuck: Never draw from the world's Rng: replays and golden files would change.
Criteria: I7.3

### S062.04  Emit far events while the world steps   [STD] [T1]
Goal:   step2 emits each scheduled far event once without any player input, uses a scenario's own far list when it has one, and far events never change health or positions.
Read:   src/core2/step.ts, docs/v2/ORDER.md, src/core2/far.ts, src/core2/scenario.ts
Change: src/core2/step.ts, src/core2/far.ts, docs/v2/ORDER.md, test/core2/far.test.ts
Do:     1. Write the test "far: events fire without input and hurt nobody" in test/core2/far.test.ts. 2. alive_meadow, 2700 ticks, empty input: at least one far event, none twice; health and foe positions equal a run without them. 3. A scenario's optional far list replaces the seeded one; assert a heli forced at second 2 is emitted at tick 60. 4. Add the event kind in src/core2/types.ts and a last system in step2; thunder follows a flash by distance / 340 s. 5. Write its place in docs/v2/ORDER.md; re-record golden2 only if events alone changed it.
Check:  npm run test:one -- "far: events fire without input and hurt nobody"
Expect: 1 pass, 0 fail
If stuck: A changed fingerprint from foe movement means far drew from the world Rng. Give it its own.
Criteria: I7.3

### S062.05  Write the rules for how the world reacts   [STD] [T1]
Goal:   A pure function turns a shot, blast, gust or passing body into reactions: birds rise within 60 m of a shot, lamps swing near blasts, doors bang, branches drop snow.
Read:   src/core2/far.ts, src/core2/types.ts
Change: src/core2/far.ts, test/core2/far.test.ts
Do:     1. Write the test "react: birds rise within 60 m of a shot" in test/core2/far.test.ts. 2. Shot at 59 m lifts the flock, 61 m does not; blast at 12 m swings lamps 4 s; body within 2 m drops snow. 3. Over 60 s a loose door bangs at least 3 times, each gap 8 to 20 s; risen birds stay away 30 s. 4. Add reactionsFor(events, spots, time) returning union Reaction: birds, lamp, door, snowfall. Door bangs are visual only.
Check:  npm run test:one -- "react: birds rise within 60 m of a shot"
Expect: 1 pass, 0 fail
If stuck: Reactions are read from events; they never write rules state.
Criteria: I7.4

### S062.06  Draw bird flocks   [MAX] [T5]
Goal:   Each outdoor scene draws flocks of birds that circle and peck, with the counts from design2/ambient.json.
Read:   design2/ambient.json, src/render/field2/world.ts, src/render/valley/effect-pool.ts
Change: src/render/field2/ambient.ts, src/render/field2/world.ts, test/app2/ambient.test.ts
Do:     1. Write the test "ambient: flocks match the counts and move": birdState(sceneId, seconds) gives the ambient.json count per outdoor scene; positions differ after 1 s. 2. Create ambient(root, sceneId) in src/render/field2/ambient.ts returning update(world2, seconds): one instanced mesh of 0.4 m two-triangle birds, placed by birdState. 3. Flocks peck on open ground or circle 8 to 14 m up, wings flapping. 4. Call it from src/render/field2/world.ts. Register see-scenes and watch-scenarios alive_meadow, alive_camp, alive_snow, seed 1, look toward the flock. 5. Run the test.
Check:  WATCH: npm run watch -- alive_meadow 8 --size 1280x720 && npm run watch -- alive_camp 8 --size 1280x720 && npm run watch -- alive_snow 8 --size 1280x720; in each clip winged shapes are seen, some pecking on the ground, some circling, wings changing shape between frames, none covering the soldier
Expect: birds move in all three
If stuck: On the follow camera a bird needs about 0.4 m wingspan to read.
Criteria: I7.1

### S062.07  Bend trees and grass in the wind   [STD] [T5]
Goal:   Pines and grass tufts sway in gusts in every outdoor scene while the soldier stands still.
Read:   src/render/valley/breeze.ts, src/render/valley/land-pines.ts, src/render/field2/ambient.ts
Change: src/render/field2/ambient.ts, src/render/field2/world.ts
Do:     1. Reuse canopy() from src/render/valley/breeze.ts on the pine material drawn by src/render/field2/world.ts. 2. Add grass tufts as one instanced mesh with the same bend shader, 300 per scene, none under buildings. 3. Drive both from world2 time, not the wall clock, so a paused game holds still.
Check:  WATCH: npm run watch -- alive_meadow 8 --size 1280x720; tree tops and grass tufts shift between neighbouring frames; trunks and huts do not move; in at least one frame two neighbouring trees lean by different amounts
Expect: sway seen across the sheet
If stuck: Sway under 2 pixels is invisible: scale the grass bend, not the frame rate.
Criteria: I7.1

### S062.08  Drift snow and pollen   [STD] [T5]
Goal:   The snow slope has falling, drifting snow and the meadow has floating pollen, both centred on the soldier.
Read:   src/render/valley/spindrift.ts, src/render/field2/ambient.ts, design2/ambient.json
Change: src/render/field2/ambient.ts, src/render/valley/spindrift.ts
Do:     1. Export the flake field of src/render/valley/spindrift.ts so it can be centred on a point in world2 metres; keep snowfall() behaving as before. 2. In ambient.ts use it for snow_slope with 600 flakes and light wind. 3. Pollen: the same field, 200 points, warm pale colour, near-zero fall.
Check:  WATCH: npm run watch -- alive_snow 8 --size 1280x720 && npm run watch -- alive_meadow 8 --size 1280x720; snow flakes change place and drift one way between frames; small warm pollen dots hang in the meadow; neither stops at a hard line inside the picture
Expect: moving flakes, no popping
If stuck: The old valley tests must still pass: npm run test:app.
Criteria: I7.1

### S062.09  Raise smoke from chimneys and fires   [MAX] [T5]
Goal:   The two fires in the camp raise soft smoke that leans with the wind, fades out and flickers light.
Read:   src/render/field2/ambient.ts, src/render/valley/effect-combat.ts, src/core2/scenarios/alive.ts
Change: src/render/field2/ambient.ts, src/core2/scenarios/alive.ts
Do:     1. Mark chimney and fire points on the three alive scenes as ambient spots. 2. In ambient.ts draw smoke as one instanced billboard mesh: 24 puffs a source, rising 3 m over 6 s, growing and fading. 3. Fires also flicker: a light whose strength changes 10 percent from seeded noise.
Check:  WATCH: npm run watch -- alive_camp 8 --size 1280x720; two columns of smoke rise from the two fires and lean the same way; puffs are gone before 4 m; the ground light beside each fire changes brightness
Expect: two smoke columns moving
If stuck: Sort is not needed: additive off, depthWrite false.
Criteria: I7.1

### S062.10  Hang bunting and flags   [STD] [T5]
Goal:   Plain bunting and cloth flags ripple in the meadow and snow scenes.
Read:   src/render/field2/ambient.ts, design2/ambient.json, docs/v2/IZZAT2.md
Change: src/render/field2/ambient.ts, src/core2/scenarios/alive.ts
Do:     1. Add rope spots to alive_meadow (three bunting lines) and pole spots to alive_snow (two flags). 2. Bunting: small triangles in four plain colours; flags: one plain red pennant and one plain white. A vertex wave from world2 time. 3. No national flag, no words, no religious mark anywhere.
Check:  WATCH: npm run watch -- alive_meadow 8 --size 1280x720 && npm run watch -- alive_snow 8 --size 1280x720; bunting triangles move separately along a sagging line; two plain flags ripple in the snow; no cloth carries writing or a national pattern
Expect: bunting and two flags ripple
If stuck: The Tiranga is never an ambient prop: it appears only whole and on top.
Criteria: I7.1

### S062.11  Swing hanging lamps   [STD] [T5]
Goal:   Camp lamps sway gently in wind and swing hard for four seconds after a blast within 12 m.
Read:   src/core2/far.ts, src/render/field2/ambient.ts
Change: src/render/field2/ambient.ts, src/core2/scenarios/alive.ts
Do:     1. Draw each lamp spot as a lamp on a 0.5 m cord with its light moving with it. 2. Idle swing 10 degrees; on a lamp reaction from reactionsFor swing 40 degrees, damping to idle over 4 s. 3. In alive.ts script a blast at second 3, 8 m from two lamps and 40 m from the sentries. 4. Register watch-scenario alive_blast: soldier 6 m from the two lamps, look facing them, both mid-screen.
Check:  WATCH: npm run watch -- alive_blast 10 --size 1280x720; the two lamps mid-screen sway a little before second 3, swing widely right after the blast with their light moving, and settle by second 8
Expect: wide swing, then settled
If stuck: The blast must be far from sentries, or their alert changes the scene.
Criteria: I7.1, I7.4

### S062.12  Send birds up at a shot   [MAX] [T5]
Goal:   A shot within 60 m makes the whole flock lift together and fly off.
Read:   src/render/field2/ambient.ts, src/core2/far.ts
Change: src/render/field2/ambient.ts, src/core2/scenarios/alive.ts
Do:     1. Feed step2 events through reactionsFor in ambient.ts and switch the flock to a burst: climb, scatter, leave the soldier area in 3 s. 2. Stagger take-off by up to 0.3 s a bird. 3. In alive.ts script one pistol shot at second 3 in the meadow, away from the sentries. 4. Register watch-scenario alive_shot in src/web/scenes.ts.
Check:  WATCH: npm run watch -- alive_shot 8 --size 1280x720; birds peck before second 3, all lift within half a second of the shot, scatter in different directions and are gone by second 7
Expect: flock lifts and leaves
If stuck: Judge from events, never from input, so enemy shots count too.
Criteria: I7.4

### S062.13  Bang loose doors and drop branch snow   [STD] [T5]
Goal:   Loose doors bang in wind and snow puffs off a branch when a body passes within 2 m.
Read:   src/render/field2/ambient.ts, src/core2/far.ts, src/core2/scenarios/alive.ts
Change: src/render/field2/ambient.ts, src/core2/scenarios/alive.ts
Do:     1. Mark one loose door in alive_camp and six branch spots in alive_snow. 2. Door: draw a shutter that swings and slaps back; the rules door is untouched. Snow: a 20 particle puff falling 1 s. 3. Script a walk under three branches in alive.ts. 4. Register watch-scenarios alive_pass and alive_door in src/web/scenes.ts.
Check:  WATCH: npm run watch -- alive_pass 10 --size 1280x720 && npm run watch -- alive_door 24 --size 1280x720; a white puff drops at each of three branches only as the soldier passes; the camp shutter swings and slaps back at least once
Expect: three puffs, one bang
If stuck: If puffs appear without passing, the 2 m distance test uses the wrong units.
Criteria: I7.4

### S062.14  Place far things around the camera   [MAX] [T1]
Goal:   Each far event gets a 3D position on its bearing, on screen when look faces it and off screen when look faces away, drawn large enough to see.
Read:   src/core2/far.ts, src/app2/look.ts, src/render/field2/ambient.ts
Change: src/render/field2/ambient.ts, test/app2/ambient.test.ts
Do:     1. Write the test "ambient: far events sit on their bearing" in test/app2/ambient.test.ts. 2. Pure farPlace(event, soldier, seconds): distances beyond 220 m are drawn at 220 m on the same bearing; minimum height 12 px on 720. 3. Assert with onScreen of look.ts: true facing the bearing, false facing 180 degrees away, for all four kinds. 4. Assert a heli crosses at least 40 degrees of bearing in its 20 s.
Check:  npm run test:one -- "ambient: far events sit on their bearing"
Expect: 1 pass, 0 fail
If stuck: The horizon is always visible: use real 3D things on the ground or against the wrapped backdrop.
Criteria: I7.3

### S062.15  Fly a helicopter across the sky   [MAX] [T5]
Goal:   A heli event draws a small helicopter with a turning rotor crossing the sky at its bearing, with no action from the player.
Read:   src/render/field2/ambient.ts, src/core2/far.ts, src/core2/scenarios/alive.ts, src/render/valley/object-machines.ts
Change: src/render/field2/ambient.ts, src/core2/scenarios/alive.ts
Do:     1. At the farPlace position draw a dark low-poly helicopter above the ridge, flying across for 20 s. 2. Spin the rotor; blink one light at night. 3. In alive.ts add a meadow variant: far list is one heli at second 2, look set toward its bearing. 4. Register watch-scenario far_heli in src/web/scenes.ts.
Check:  WATCH: npm run watch -- far_heli 26 --size 1280x720; a helicopter with a turning rotor appears above the horizon after second 2, crosses steadily and leaves; the soldier never moves
Expect: crossing seen start to end
If stuck: If the backdrop hides it, raise it; it must stand against sky, not against rock.
Criteria: I7.3

### S062.16  Show far flashes, convoy and patrol   [MAX] [T5]
Goal:   Flash events burst orange on the far ridge, convoy events move four lamps across the ground, and patrol events walk three figures on a skyline.
Read:   src/render/field2/ambient.ts, src/core2/far.ts, src/core2/scenarios/alive.ts, src/render/valley/land-relief.ts
Change: src/render/field2/ambient.ts, src/core2/scenarios/alive.ts
Do:     1. At farPlace positions: two or three orange bursts 0.1 s long with a grey puff 3 s; no ground ring, no damage. 2. Convoy: four truck shapes with lamps moving 40 s. Patrol: three black walking figures 30 s. No marks or flags. 3. In alive.ts add a night camp variant, look toward them: flash at second 2, convoy at 6, patrol at 10. 4. Register watch-scenario far_show in src/web/scenes.ts.
Check:  WATCH: npm run watch -- far_show 20 --size 1280x720; at least two orange bursts on the distant ridge after second 2, then four lamps moving in one line, then three figures walking a skyline
Expect: bursts, lamps, figures seen
If stuck: Keep far things dim and small; nothing far may look like a target.
Criteria: I7.3

### S062.17  Voice the far events   [MAX] [T5]
Goal:   The helicopter thumps, ridge thunder arrives late and a convoy rumbles, all quiet and distant.
Read:   src/web/mixer.ts, src/core2/far.ts
Change: src/web/mixer.ts, src/web/play2.ts
Do:     1. Add cues far_heli, far_thunder and far_convoy to src/web/mixer.ts, synthesised, low-passed, at most a third of rifle volume. 2. Register them and far_all, which plays the three in turn, in src/web/cues.ts. 3. In src/web/play2.ts play them from step2 events; thunder plays on the delayed thunder event.
Check:  HEAR: npm run hear -- far_all; a slow rotor thump, then a dull late boom with a tail, then a low engine rumble; all sound far away and soft
Expect: three distinct distant sounds
If stuck: Far sounds must not be mistaken for enemy shots: no sharp attack.
Criteria: I7.3

### S062.18  Voice wings and banging doors   [STD] [T5]
Goal:   Birds taking off and a loose door slapping are each heard when they happen.
Read:   src/web/mixer.ts, src/render/field2/ambient.ts
Change: src/web/mixer.ts, src/web/play2.ts
Do:     1. Add cues birds_up (a burst of soft flaps) and door_bang (one wooden slap) to src/web/mixer.ts. 2. Register them and react_all, which plays flutter then a bang panned right, in src/web/cues.ts. 3. Play them in src/web/play2.ts from reactionsFor results, panned by side of the soldier.
Check:  HEAR: npm run hear -- react_all; a quick flutter of many wings, then one hollow wooden bang from the right side; neither sounds like gunfire or footsteps
Expect: flutter then bang
If stuck: Play each cue once per event, not every frame it lasts.
Criteria: I7.4

### S062.19  Show sentries chatting in bubbles   [STD] [T1]
Goal:   Two unaware sentries on a chat routine take turns showing short text bubbles in the player's language, and stop the moment either is alerted.
Read:   src/app2/barks.ts, src/core2/ai/routine.ts, src/core/data/strings.ts
Change: src/app2/barks.ts, test/app2/ambient.test.ts
Do:     1. Write the test "routine: chat pair takes turns in bubbles" in test/app2/ambient.test.ts. 2. Over 20 s: at least 4 bubbles, speakers alternate, one at a time, none past 25 m, none once either leaves routine. 3. Assert 8 idle lines each exist in Hinglish, Hindi and English; add them to src/core/data/strings.ts: food, cold, sleep, home. 4. In src/app2/barks.ts show one for 2.5 s, the next 1.5 s later.
Check:  npm run test:one -- "routine: chat pair takes turns in bubbles"
Expect: 1 pass, 0 fail
If stuck: If barks.ts already queues combat lines, idle bubbles always yield to them.
Criteria: I7.2

### S062.20  Animate warming, smoking and yawning   [MAX] [T5]
Goal:   Unaware sentries visibly warm hands at a fire, smoke, yawn and face each other when chatting.
Read:   src/render/field2/foes.ts, src/core2/ai/routine.ts, src/core2/scenarios/alive.ts
Change: src/render/field2/foes.ts, src/core2/scenarios/alive.ts
Do:     1. Add poses in src/render/field2/foes.ts: hands out to fire, hand to mouth with a smoke puff, stretch and yawn, head nod in chat. 2. Pick idle gestures from foe id and world time so rules state does not change. 3. In alive.ts add a variant: four sentries within 20 m, one fire pair, one chat pair. 4. Register watch-scenario alive_routine in src/web/scenes.ts.
Check:  WATCH: npm run watch -- alive_routine 20 --size 1280x720; one man warms his hands, one smokes with a puff, one stretches in a yawn, two face each other and nod; all weapons are low, and a text bubble appears over one chatting man
Expect: four gestures seen
If stuck: Any alert state drops the gesture at once.
Criteria: I7.2

### S062.21  Let the player use a chat to slip past   [STD] [T1]
Goal:   A crouched soldier can walk 3 m behind a chatting pair without being noticed, because they face each other.
Read:   src/core2/ai/routine.ts, src/core2/ai/senses.ts, src/core2/noise.ts
Change: src/core2/ai/routine.ts, test/core2/far.test.ts
Do:     1. Write the test "routine: crouched soldier passes behind a chatting pair" in test/core2/far.test.ts. 2. Pair 1.5 m apart; each heads within 10 degrees of the other; soldier crouch-walks 3 m behind one; both stay routine 20 s. 3. Make the chat routine turn each man to his partner while chatting. 4. Also assert a standing runner on the same line is noticed, so the test can fail.
Check:  npm run test:one -- "routine: crouched soldier passes behind a chatting pair"
Expect: 1 pass, 0 fail
If stuck: Crouch-walk noise is 2.5 m; do not change it to pass.
Criteria: I7.2

### S062.22  Obey the reduce-motion setting   [STD] [T1]
Goal:   With reduce motion on, only smoke and snow move in the ambient layer and no far thing is drawn.
Read:   src/render/field2/ambient.ts, src/app/settings.ts
Change: src/render/field2/ambient.ts, src/web/play2.ts, test/app2/ambient.test.ts
Do:     1. Write the test "ambient: reduce motion keeps only smoke and snow" in test/app2/ambient.test.ts. 2. movingKinds(rows, reduced) returns every kind when false, only smoke and snow when true; far kinds are excluded when reduced. 3. Use both in the draw code. 4. Pass the saved reduce-motion setting from src/web/play2.ts.
Check:  npm run test:one -- "ambient: reduce motion keeps only smoke and snow"
Expect: 1 pass, 0 fail
If stuck: Far events still happen in rules; only their drawing stops.

### S062.23  Measure the ambient cost per frame   [STD] [T2]
Goal:   node tools/ambient-cost.ts prints for each calm scene the ambient object count, above zero, and the frame time it adds, at most 1 ms.
Read:   tools/see.ts, tools/bench.ts, src/render/field2/ambient.ts
Change: tools/ambient-cost.ts, src/render/field2/ambient.ts, src/web/play2.ts
Do:     1. Add query switch noambient=1 to src/web/play2.ts and expose the live ambient object count. 2. Write tools/ambient-cost.ts with the headless browser of tools/see.ts: 600 frames a scene with and without, median of five runs. 3. Print "scene objects=N ms=X OK|OVER"; exit 1 on OVER, on N 0 or when a scene fails to open. 4. If over, cut counts in ambient.ts first.
Check:  node tools/ambient-cost.ts
Expect: three lines, objects above 0, all OK
If stuck: Headless timing is noisy: take the median of five runs.

### S062.24  Watch thirty still seconds in three places   [MAX] [T5]
Goal:   In the meadow, forest camp and snow slope, something visibly moves during the whole of 30 seconds with the soldier standing still.
Read:   src/render/field2/ambient.ts, design2/ambient.json
Change: src/render/field2/ambient.ts
Do:     1. Record all three scenes for 30 s with no input and look at every contact sheet. 2. At three points per scene, compare consecutive frames; if nothing changed, raise that kind's drawn size or speed in ambient.ts, never ambient.json numbers. 3. Note each command, file, the three points and what moved in this phase's evidence.md.
Check:  WATCH: npm run watch -- alive_meadow 30 --size 1280x720 && npm run watch -- alive_camp 30 --size 1280x720 && npm run watch -- alive_snow 30 --size 1280x720; at three named points per scene, birds, smoke, snow or cloth differ between every pair of consecutive frames; the soldier stays put
Expect: movement in all 36 frames
If stuck: Do not add new kinds; tune drawn sizes and speeds.
Criteria: I7.1

### S062.25  Phase gate: Zinda duniya   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S062/spec.md, specs/S062/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S062/tasks.md, docs/v2/SCORE.md, specs/S062/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
