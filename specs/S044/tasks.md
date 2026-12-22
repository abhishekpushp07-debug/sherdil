# S044 Auzaar: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S044.01 [STD] [T1] Put one gadget in the hand
- [ ] S044.02 [MAX] [T1] Binoculars tag foes within 300 m
- [ ] S044.03 [MAX] [T1] Tagged foes stay known through fog
- [ ] S044.04 [MAX] [T1] Climb rope lines
- [ ] S044.05 [STD] [T1] Hanging allows only the pistol
- [ ] S044.06 [MAX] [T1] Jammer stops radio calls for 60 s
- [ ] S044.07 [STD] [T1] Binoculars zoom the camera ten times
- [ ] S044.08 [STD] [T1] Cutter opens fences silently
- [ ] S044.09 [STD] [T1] Cutter disarms tripwires in 0.5 s
- [ ] S044.10 [MAX] [T1] Designator calls a five shell barrage
- [ ] S044.11 [MAX] [T1] Flare gun calls a supply drop
- [ ] S044.12 [MAX] [T1] The flare draws everyone within 400 m
- [ ] S044.13 [MAX] [T4] Gadget yard arena measures six tools
- [ ] S044.14 [MAX] [T5] Draw rope, fence gap and wire
- [ ] S044.15 [MAX] [T5] Climbing and cutting poses
- [ ] S044.16 [MAX] [T5] Draw lens view and tag markers
- [ ] S044.17 [MAX] [T5] Show barrage warning and flare
- [ ] S044.18 [MAX] [T5] Sounds for the six tools
- [ ] S044.19 [STD] [T1] One tool button with its states
- [ ] S044.20 [STD] [T1] Tool names and hints in three languages
- [ ] S044.21 [STD] [T1] Failed calls and tags on screen
- [ ] S044.22 [MAX] [T1] Bot takes the rope shortcut
- [ ] S044.23 [MAX] [T1] Suppressed route opens past guards
- [ ] S044.24 [STD] [T1] Designator refuses a mark beside civilians
- [ ] S044.25 [STD] [T2] Phase gate: Auzaar

### S044.01  Put one gadget in the hand   [STD] [T1]
Goal:   The soldier holds at most one of six gadgets in a tool slot, takes it by the normal pick-up, and drops the old one.
Read:   docs/v2/GEAR.md, src/core2/items.ts, src/core2/slots.ts, src/core2/inventory.ts
Change: src/core2/tools.ts, src/core2/inventory.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: taking a second gadget drops the first": binoculars held, take rope: binoculars lie at his feet, carried weight changes by +4. 2. In src/core2/tools.ts add Tool as a union of six item ids: binoculars, rope, jammer, cutter, designator, flaregun. Weights come from src/core2/items.ts. 3. Add the tool slot to the soldier and route the pick-up in src/core2/inventory.ts to it; count its weight.
Check:  npm run test:one -- "tools: taking a second gadget"
Expect: 1 pass, 0 fail
If stuck: If phase 8 already holds gear items by id, reuse those ids; do not make a second item list.

### S044.02  Binoculars tag foes within 300 m   [MAX] [T1]
Goal:   With binoculars up, up to five foes near the look point, in clear sight within 300 m times weather vision, stay tagged 30 s; no firing or moving.
Read:   src/core2/tools.ts, src/core2/los.ts, src/core2/vision.ts, docs/v2/GEAR.md
Change: src/core2/data/tools.ts, src/core2/tools.ts, src/core2/step.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: binoculars tag at most five foes for 30 s": six within 300 m, one at 310 m: five tags, never him, gone after 900 ticks; fog limit 180 m. 2. Create src/core2/data/tools.ts with every gadget number, binocular range as design2/view.json limit.binoculars. Inputs useTool {at} and stopTool. 3. Foes within 15 m of the point fill a 15 tick timer. A sixth tag replaces the oldest; a hit lowers the glasses. 4. While up, assert that fire and movement inputs do nothing.
Check:  npm run test:one -- "tools: binoculars tag"
Expect: 1 pass, 0 fail
If stuck: Range is 300 m times the weather vision factor. Tags are facts in src/core2; the lens picture is drawn elsewhere.

### S044.03  Tagged foes stay known through fog   [MAX] [T1]
Goal:   knownFoes returns a tagged foe with position, facing and cone even behind cover or fog, until the tag ends, without allowing a shot.
Read:   src/core2/tools.ts, src/core2/vision.ts
Change: src/core2/tools.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: a tagged foe stays known behind a wall": he walks behind a high wall; known position follows; after 30 s it is unknown. 2. Add knownFoes(world) in tools.ts returning id, position, facing and cone for tagged foes. 3. Knowing is not shooting: target choice and hit chance still need real line of sight. Assert no shot through the wall.
Check:  npm run test:one -- "tools: a tagged foe stays known"
Expect: 1 pass, 0 fail
If stuck: The renderer, map and later allies read knownFoes; do not copy tag data anywhere else.

### S044.04  Climb rope lines   [MAX] [T1]
Goal:   With the rope, the soldier climbs a marked cliff or truss line at 1.2 m/s for 6 stamina a second, crossing what walking cannot.
Read:   src/core2/move.ts, src/core2/stamina.ts, src/core2/scenario.ts
Change: src/core2/tools.ts, src/core2/scenario.ts, src/core2/move.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: rope climbs 12 m in 10 s for 60 stamina": also without rope the climb input does nothing and a cliff wall blocks walking. 2. Add RopeLine {id, from, to, length} to the scenario. Within 1.5 m of an end, useTool starts climbing along it. 3. Speed 1.2 m/s, stamina 6 a second, no stamina refill while hanging; stopping holds position and still costs.
Check:  npm run test:one -- "tools: rope climbs"
Expect: 1 pass, 0 fail
If stuck: Line length is its climb distance in data; do not derive it from the flat distance between ends.
Criteria: G10.3

### S044.05  Hanging allows only the pistol   [STD] [T1]
Goal:   While on a rope the soldier can fire only the pistol, cannot roll, prone or reload, and slides to the bottom if stamina ends.
Read:   src/core2/fire.ts, src/core2/tools.ts, src/core2/reload.ts, src/core2/step.ts
Change: src/core2/tools.ts, src/core2/fire.ts, src/core2/step.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: on a rope only the pistol fires": INSAS silent, pistol fires; roll, prone, reload ignored; stamina 0 puts him at the lower end. 2. Block long guns, throwables, roll and stance inputs while climbing; switch to the sidearm on start if carried. 3. At zero stamina slide down at 4 m/s to the lower end; 10 damage if the slide was more than 8 m.
Check:  npm run test:one -- "tools: on a rope only the pistol"
Expect: 1 pass, 0 fail
If stuck: The accuracy rule already forbids fire while climbing; make pistol the single named exception there.

### S044.06  Jammer stops radio calls for 60 s   [MAX] [T1]
Goal:   Using the jammer spends it, and for 60 s every radio call fails with a visible failed-call event.
Read:   src/core2/ai/squad.ts, src/core2/tools.ts, docs/v2/SENSES.md
Change: src/core2/tools.ts, src/core2/ai/squad.ts, src/core2/data/tools.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: jammer blocks the radio call for 60 s": radio man at 8 s of combat emits callFailed, no squad; after 1800 ticks a call goes through. 2. useTool with jammer sets jammedUntil = tick + 1800 and removes the item. 3. In the radio call in src/core2/ai/squad.ts emit callFailed {foe} when jammed; he retries every 8 s.
Check:  npm run test:one -- "tools: jammer blocks"
Expect: 1 pass, 0 fail
If stuck: A call already sent before jamming still arrives; only the act of calling is blocked.
Criteria: C9.3

### S044.07  Binoculars zoom the camera ten times   [STD] [T1]
Goal:   While binoculars are up the camera zooms 10 times along look and a drag turns ten times more slowly; lowering restores both.
Read:   docs/v2/VIEW.md, design2/view.json, src/app2/look.ts, src/core2/tools.ts
Change: src/app2/look.ts, test/app2/tools.test.ts
Do:     1. Write the test "tools: binoculars zoom ten times": up: zoom 10, a 100 pixel drag turns 2.5 degrees; lowered: zoom as before. 2. In src/app2/look.ts use the binocular zoom from design2/view.json while the soldier holds the glasses up. 3. Slow the drag by the zoom, as the Nazar button does; do not write a second zoom rule.
Check:  npm run test:one -- "tools: binoculars zoom"
Expect: 1 pass, 0 fail
If stuck: Zoom is view only; the 300 m tag range lives in src/core2.

### S044.08  Cutter opens fences silently   [STD] [T1]
Goal:   With the cutter the soldier opens a fence piece in 2 s without any noise event.
Read:   src/core2/tools.ts, src/core2/cover.ts, src/core2/step.ts, src/core2/data/tools.ts
Change: src/core2/tools.ts, src/core2/step.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: cutter opens a fence in 2 s with no noise": after 60 ticks the fence no longer blocks movement and no noise exists. 2. useTool within 1.5 m of cover id fence starts a 60 tick action; moving, firing or a hit cancels it. 3. Remove that fence piece from collision and emit fenceCut {id} for the renderer.
Check:  npm run test:one -- "tools: cutter opens"
Expect: 1 pass, 0 fail
If stuck: Without the cutter a fence (wood, health 80) can still be broken later by damage, noisily.

### S044.09  Cutter disarms tripwires in 0.5 s   [STD] [T1]
Goal:   A tripwire within 1.5 m is disarmed by the cutter in 15 ticks and stays in the world as harmless wire.
Read:   src/core2/tools.ts, src/core2/types.ts
Change: src/core2/tools.ts, src/core2/types.ts, src/core2/scenario.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: cutter disarms a tripwire in half a second": armed false after 15 ticks, not after 14. 2. Add Tripwire {id, a, b, armed} to types and scenario, only the data; traps that fire it come later. 3. Measure reach to the nearest point of the segment.
Check:  npm run test:one -- "tools: cutter disarms"
Expect: 1 pass, 0 fail
If stuck: Do not add triggering or damage here.

### S044.10  Designator calls a five shell barrage   [MAX] [T1]
Goal:   Marking a spot within 300 m brings five shells inside 12 m of it after 8 s, hurting foes and soldier alike.
Read:   src/core2/blast.ts, src/core2/tools.ts, docs/v2/GEAR.md
Change: src/core2/tools.ts, src/core2/step.ts, src/core2/data/tools.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: designator barrage hurts foe and soldier": mark 10 m ahead; nothing for 240 ticks; then 5 blasts; both lose health. 2. Each shell: world rng point within 12 m, 9 ticks apart, 150 damage to 0 at 6 m, noise 150, using src/core2/blast.ts. Numbers in data/tools.ts. 3. Refuse beyond 300 m with a reason event. One use per designator.
Check:  npm run test:one -- "tools: designator barrage"
Expect: 1 pass, 0 fail
If stuck: Hard cover must reduce blasts exactly as blast.ts already does; do not write a second blast rule.

### S044.11  Flare gun calls a supply drop   [MAX] [T1]
Goal:   One flare gun shot, up to 60 m, brings a stub supply crate to the landing spot 25 s later.
Read:   src/core2/tools.ts, src/core2/items.ts, docs/v2/GEAR.md
Change: src/core2/tools.ts, src/core2/step.ts, src/core2/data/tools.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: flare gun drop arrives after 25 s": aim 100 m lands at 60 m; nothing at tick 749; at 750 two medkits and 60 rounds lie there. 2. useTool fires once at the aim point; emit flareUp {at}; store the pending drop with its tick. 3. Stub contents: 2 medkits and 60 rounds of the long gun's calibre as ground items. Remove the flare gun.
Check:  npm run test:one -- "tools: flare gun drop"
Expect: 1 pass, 0 fail
If stuck: A later phase replaces the stub with the real airdrop; keep one function spawnDrop(world, at).
Criteria: A7.4

### S044.12  The flare draws everyone within 400 m   [MAX] [T1]
Goal:   Every foe within 400 m of the flare goes to search the drop spot, while foes farther away ignore it.
Read:   src/core2/tools.ts, src/core2/ai/states.ts, src/core2/noise.ts
Change: src/core2/tools.ts, src/core2/ai/states.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: flare draws foes within 400 m": foe at 390 m turns suspicious and walks toward it; foe at 410 m stays routine. 2. On flareUp give each living free foe in 400 m the spot as heard-at memory, raised to suspicious. 3. Foes already in combat keep their target. It gives the drop spot, never the soldier's position.
Check:  npm run test:one -- "tools: flare draws"
Expect: 1 pass, 0 fail
If stuck: Suspicious normally ends after 8 to 12 s; here end it only after he arrives and looks.
Criteria: A7.4

### S044.13  Gadget yard arena measures six tools   [MAX] [T4]
Goal:   A gadget yard holds a rope cliff, fence, tripwire, radio man and all six gadgets, and its arena run prints six measured numbers.
Read:   tools/arena.ts, src/core2/scenario.ts, src/core2/tools.ts, src/core2/data/tools.ts
Change: tools/arenas/gadgets.ts, tools/arena.ts, src/core2/scenarios/gadgetyard.ts
Do:     1. Add src/core2/scenarios/gadgetyard.ts, 120 x 160 m: cliff with one rope line, walk around of 90 m, fence, tripwire, radio man, three guards; register gadgets in src/core2/scenarios/index.ts. 2. Add tools/arenas/gadgets.ts, list it in tools/arena.ts: drive each tool by script and print tool, measured, expected, OK. 3. Expected: tags 5, climb 1.2 m/s, jam 60 s, cut 2.0 s, barrage 8.0 s, drop 25 s.
Check:  npm run arena -- gadgets
Expect: six rows, all OK
If stuck: toolyard is taken by phase 39; this yard is gadgetyard.

### S044.14  Draw rope, fence gap and wire   [MAX] [T5]
Goal:   Rope lines are visible as hanging ropes with marked ends, a cut fence shows a gap, and a tripwire is a thin glint.
Read:   src/render/field2/world.ts, src/render/field2/cover.ts, src/render/valley/object-surfaces.ts
Change: src/render/field2/world.ts, src/render/field2/cover.ts, src/core2/scenarios/gadgetyard.ts
Do:     1. Draw a rope with knots and two yellow rag markers along each RopeLine; draw the cliff with existing rock builders. 2. Swap a cut fence for two bent halves. Draw tripwire as a thin bright line 0.3 m above ground. 3. Register the see-scene gadgets in src/web/scenes.ts. Soldier faces the cliff rope, with the cut fence and tripwire ahead of him.
Check:  SEE: npm run see -- gadgets --size 2400x1080; one rope with two yellow markers on the cliff face; one fence with a gap between two bent halves; one thin bright line across the path at shin height
Expect: rope, gap, wire seen
If stuck: Use one merged mesh per piece; no textures from files.
Criteria: G10.3

### S044.15  Climbing and cutting poses   [MAX] [T5]
Goal:   The soldier is seen climbing hand over hand with the pistol free, and crouched cutting the fence.
Read:   src/render/field2/soldier.ts, src/render/valley/soldier-motion.ts
Change: src/render/field2/soldier.ts, src/core2/scenarios/gadgetyard.ts
Do:     1. Add a climb pose with alternating arms tied to distance climbed, body against the line. 2. Add a crouched two-hand cutting pose for the 2 s fence action. 3. Register the watch-scenario gadget-climb in src/web/scenes.ts. Cut the fence, climb the rope, pause halfway for 2 s.
Check:  WATCH: npm run watch -- gadget-climb 20; fence opens as the cutting pose ends, hands alternate while climbing and stop during the pause, hands stay on the rope
Expect: cut, climb, pause seen
If stuck: Hands stop moving when the climb stops.

### S044.16  Draw lens view and tag markers   [MAX] [T5]
Goal:   The binocular view shows a two-lens mask, red diamonds with metres over tagged foes, and their cones on the mini-map.
Read:   src/app2/hud2.ts, src/render/hud2.ts, src/web/play2.ts, src/app2/look.ts
Change: src/render/hud2.ts, src/web/play2.ts, src/app2/hud2.ts, src/core2/scenarios/gadgetyard.ts
Do:     1. look.ts already zooms while the glasses are up; draw a two-lens mask over that picture and add no zoom. 2. Draw a diamond with distance over each knownFoes entry, placed by onScreen from src/app2/look.ts, and show their cones on the mini-map. 3. Register the see-scene gadget-binoculars in src/web/scenes.ts. Look along two tagged foes 80 m ahead, close together, one behind fog.
Check:  SEE: npm run see -- gadget-binoculars --size 2400x1080; two round lens openings; two red diamonds each with a metre number; two matching marks with cones on the mini-map
Expect: lenses, two diamonds, two cones
If stuck: Diamond shape as well as colour, for colour-blind players.

### S044.17  Show barrage warning and flare   [MAX] [T5]
Goal:   A designated spot shows a red ring with a countdown, and the flare rises red and marks where the crate will fall.
Read:   src/render/field2/fx2.ts, src/core2/tools.ts
Change: src/render/field2/fx2.ts, src/render/field2/items.ts, src/core2/scenarios/gadgetyard.ts
Do:     1. Draw a 12 m ground ring with an 8 s closing inner ring for the barrage, then shell flashes with the existing blast effect. 2. Draw the flare trail and red smoke; at 25 s a crate with parachute lands in the last 3 s. 3. Register the watch-scenario gadget-drop in src/web/scenes.ts. Mark a spot, run clear, then fire the flare.
Check:  WATCH: npm run watch -- gadget-drop 45; ring shrinks over 8 s, five flashes inside it, red trail climbs, a crate lands on the red smoke 25 s after launch
Expect: ring, five flashes, crate
If stuck: The ring must be visible at night and on snow.
Criteria: A7.4

### S044.18  Sounds for the six tools   [MAX] [T5]
Goal:   Tag, rope, jammer, wire snip, shell whistle and flare exist as six distinct synthesised cues.
Read:   src/web/mixer.ts, src/web/play2.ts, src/audio/sfx.ts, tools/hear.ts
Change: src/audio/tools.ts, src/web/play2.ts, src/web/cues.ts
Do:     1. In src/audio/tools.ts add recipes: tag blip, rope creak, jammer hum, wire snip, shell whistle, flare hiss. No audio files. 2. Play each from its event; the whistle starts 2 s before the first shell lands. 3. Register the hear-cue gadgets in src/web/cues.ts playing all six, 1 s apart. Phase 39 already owns the cue tools. 4. Export one function from src/audio/tools.ts mapping game events to cue names; play2 and the hear-cue gadgets both go through it. 5. The hear-cue gadgets feeds it scripted events in the order heard, never calling a recipe directly.
Check:  HEAR: npm run hear -- gadgets; six clearly different sounds in order: blip, creak, hum, snip, falling whistle, rising hiss
Expect: six distinct sounds
If stuck: The whistle must warn the player; keep it louder than the others.

### S044.19  One tool button with its states   [STD] [T1]
Goal:   One thumb button shows the held gadget, uses it by tap or hold, and shows remaining use or time.
Read:   src/app2/controls2.ts, src/app2/hud2.ts, src/core2/tools.ts, src/app2/look.ts
Change: src/app2/controls2.ts, src/app2/hud2.ts, src/core2/tools.ts, test/app2/tools.test.ts
Do:     1. Write the test "tools: button maps hold and tap per gadget": binoculars hold; jammer, flare tap; designator drag-release; spent jammer disabled with seconds left. 2. Add a pure toolButton(view) giving label, icon id, enabled and seconds left. 3. Export canUseTool(world) from tools.ts with a reason; assert rope disabled 1.6 m from an end, enabled at 1.4 m. 4. While binoculars are held, send useTool with the ground point along look, updated as the drag turns it. 5. In the same test, tapping the shown button through controls2 puts useTool in the next Input2.
Check:  npm run test:one -- "tools: button maps"
Expect: 1 pass, 0 fail
If stuck: It must not overlap the fire or stance buttons at 640 x 320.

### S044.20  Tool names and hints in three languages   [STD] [T1]
Goal:   Every gadget has a name, a one-line hint and its refusal reasons in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts, docs/v2/GEAR.md
Change: test/app2/tools.test.ts
Do:     1. Write the test "tools: every gadget has three language rows": six names, six hints, reasons too far, nothing to cut, radio jammed. 2. Add the rows to src/core/data/strings.ts. Names: Doorbeen, Rassi, Jammer, Taar-kaat, Nishan-batti, Flare gun, with Hindi and English. 3. Hints under 40 characters each.
Check:  npm run test:one -- "tools: every gadget has"
Expect: 1 pass, 0 fail
If stuck: No real weapon brands or unit names.

### S044.21  Failed calls and tags on screen   [STD] [T1]
Goal:   After a failed call the HUD view holds a crossed-radio mark over that radio man for 2 s and counts the jammer seconds down from 60.
Read:   src/app2/hud2.ts, src/render/field2/foes.ts
Change: src/app2/hud2.ts, src/render/field2/foes.ts, test/app2/tools.test.ts
Do:     1. Write the test "tools: a failed call yields a mark and a timer": view holds a mark for 2 s after callFailed and 60 down to 0. 2. Add the pure view fields and draw the crossed radio above the foe. 3. Give the radio man the existing alert pose with hand to ear while trying.
Check:  npm run test:one -- "tools: a failed call yields"
Expect: 1 pass, 0 fail
If stuck: The mark disappears if he dies.
Criteria: C9.3

### S044.22  Bot takes the rope shortcut   [MAX] [T1]
Goal:   In the tool yard the bot reaches the far post at least 15 s sooner with the rope than without it.
Read:   src/core2/bot2.ts, src/core2/scenarios/gadgetyard.ts, src/core2/tools.ts
Change: src/core2/bot2.ts, src/core2/scenarios/gadgetyard.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: rope gives the bot a faster second approach": two runs, same seed, kit with and without rope; both arrive; difference 15 s or more. 2. Teach bot2 to use a rope line when it has rope and enough stamina for the whole length. 3. Without rope it walks around.
Check:  npm run test:one -- "tools: rope gives"
Expect: 1 pass, 0 fail
If stuck: Rest before climbing if stamina is below length divided by 1.2 times 6.
Criteria: G10.3

### S044.23  Suppressed route opens past guards   [MAX] [T1]
Goal:   A suppressed pistol lets the bot pass the gate guard without alarm, where the unsuppressed pistol brings the other guards.
Read:   src/core2/bot2.ts, src/core2/attach.ts, src/core2/scenarios/gadgetyard.ts
Change: src/core2/bot2.ts, src/core2/scenarios/gadgetyard.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: suppressor opens a quiet gate route": same seed twice; suppressed gives zero alerts; unsuppressed gives at least one. 2. Place the gate guard so his partners stand 20 to 40 m away, behind walls. 3. Bot shoots him from 10 m and walks on.
Check:  npm run test:one -- "tools: suppressor opens"
Expect: 1 pass, 0 fail
If stuck: Pistol noise is 45 m, suppressed 11.25 m; place partners between those.
Criteria: G10.3

### S044.24  Designator refuses a mark beside civilians   [STD] [T1]
Goal:   A designator mark with a civilian within 18 m is refused with a reason, and the designator is kept.
Read:   src/core2/tools.ts, src/core2/launcher.ts, docs/v2/IZZAT2.md, src/core2/blast.ts
Change: src/core2/tools.ts, test/core2/tools.test.ts
Do:     1. Write the test "tools: designator refuses a civilian circle": civilian 17 m from the mark: refused, still held; 19 m: barrage accepted. 2. Before spending it, check every civilian against 12 m spread plus 6 m blast; emit refused with reason civilian. 3. Follow the refusal the phase 35 launcher already uses.
Check:  npm run test:one -- "tools: designator refuses"
Expect: 1 pass, 0 fail
If stuck: Also the soldier never fires anything that can hurt a civilian; do not rely on damage rules alone.

### S044.25  Phase gate: Auzaar   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S044/spec.md, specs/S044/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S044/tasks.md, docs/v2/SCORE.md, specs/S044/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
