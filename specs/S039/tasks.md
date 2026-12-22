# S039 Aag, C4, claymore, patakha, mashaal: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S039.01 [MAX] [T1] Break a fire bottle into a fire
- [ ] S039.02 [MAX] [T1] Drive foes out of burning cover
- [ ] S039.03 [STD] [T1] Spread fire once to wood or grass
- [ ] S039.04 [STD] [T1] Place C4 in two seconds
- [ ] S039.05 [MAX] [T1] Set C4 off from any distance
- [ ] S039.06 [STD] [T1] Let only C4 and rockets break hard targets
- [ ] S039.07 [MAX] [T1] Face a claymore and catch foes only
- [ ] S039.08 [MAX] [T1] Let calm foes spot and avoid claymores
- [ ] S039.09 [MAX] [T1] Throw stones and crackers as lures
- [ ] S039.10 [STD] [T1] Prove a thrown stone's lure ends
- [ ] S039.11 [STD] [T1] Make a repeated trick raise alarm
- [ ] S039.12 [MAX] [T1] Light thirty metres with a hand flare
- [ ] S039.13 [STD] [T1] Play each tool's own sound
- [ ] S039.14 [STD] [T1] Keep a stone always at hand
- [ ] S039.15 [MAX] [T1] Run one fight for each tool
- [ ] S039.16 [MAX] [T1] Show remote and place buttons only when useful
- [ ] S039.17 [STD] [T1] Wire the buttons and keys to tools
- [ ] S039.18 [MAX] [T5] Model the tools on the ground
- [ ] S039.19 [MAX] [T5] Draw fire and flare light
- [ ] S039.20 [MAX] [T5] Lure a sentry and use the khukri
- [ ] S039.21 [MAX] [T5] Show a claymore ambush and C4
- [ ] S039.22 [MAX] [T5] Voice fire, charge, mine and cracker
- [ ] S039.23 [STD] [T1] Name the tools in three languages
- [ ] S039.24 [MAX] [T1] Test player lures and places
- [ ] S039.25 [STD] [T2] Phase gate: Aag, C4, claymore, patakha, mashaal

### S039.01  Break a fire bottle into a fire   [MAX] [T1]
Goal:   A thrown fire bottle makes a 4 m fire for 8 seconds doing 15 damage a second.
Read:   src/core2/throw.ts, src/core2/burn.ts, src/core2/ai/grenade.ts, docs/v2/GEAR.md
Change: src/core2/placed.ts, src/core2/burn.ts, src/core2/ai/grenade.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: fire bottle burns 4 m for 8 s": radius 4 m, 15 a second, 8 s. 2. Add src/core2/placed.ts with a union of placed things, starting with fire. 3. A bottle from the phase 14 grenade list breaks at first contact into a fire patch. 4. Assert 0 damage at 4.5 m and after 8 s, and no bounce.
Check:  npm run test:one -- "placed: fire bottle burns 4 m for 8 s"
Expect: 1 pass, 0 fail
If stuck: Bottle never bounces; it breaks on first contact.
Criteria: E4.1

### S039.02  Drive foes out of burning cover   [MAX] [T1]
Goal:   A foe standing in fire moves out of it and treats fire as unwalkable.
Read:   src/core2/ai/combat.ts, src/core2/ai/nav.ts, src/core2/placed.ts
Change: src/core2/ai/combat.ts, src/core2/ai/nav.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: foe leaves cover that burns": foe ducked behind logs inside a fire leaves within 1 s and never paths through fire. 2. Mark fire patches as blocked for route finding. 3. Make a foe inside one pick the nearest cover outside.
Check:  npm run test:one -- "placed: foe leaves cover that burns"
Expect: 1 pass, 0 fail
If stuck: If surrounded, he runs through the shortest way out.

### S039.03  Spread fire once to wood or grass   [STD] [T1]
Goal:   A bottle fire spreads one step to wood or dry grass within 3 m and no further.
Read:   src/core2/placed.ts, src/core2/burn.ts, src/core2/cover.ts
Change: src/core2/placed.ts, src/core2/burn.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: fire spreads once within 3 m": wood 2 m away ignites; 2 m further not. 2. Tag each fire with a generation; only generation 0 spreads. 3. Burning wood cover loses 15 a second; assert a crate (120) breaks at 8 s. 4. Assert stone never ignites.
Check:  npm run test:one -- "placed: fire spreads once within 3 m"
Expect: 1 pass, 0 fail
If stuck: Log pile 200, crate 120, fence 80 health.

### S039.04  Place C4 in two seconds   [STD] [T1]
Goal:   C4 is placed by hand in 2 seconds on the ground or a marked target, up to three carried.
Read:   src/core2/placed.ts, src/core2/inventory.ts, src/core2/scenario.ts, docs/v2/GEAR.md
Change: src/core2/placed.ts, src/core2/types.ts, src/core2/scenario.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: c4 takes 2 s on ground or marked target": 2 s hold places, both cases. 2. Add an Input2 place action with a 2 s timer. 3. Add marked targets with id and position to scenario data. 4. Assert a hit at 1.9 s cancels, and a fourth C4 cannot be carried.
Check:  npm run test:one -- "placed: c4 takes 2 s on ground or marked target"
Expect: 1 pass, 0 fail
If stuck: Place reach is 1.5 m.
Criteria: E6.2

### S039.05  Set C4 off from any distance   [MAX] [T1]
Goal:   A detonate input sets off every placed C4 from any distance with 300 damage over 7 m.
Read:   src/core2/placed.ts, src/core2/blast.ts, docs/v2/GEAR.md
Change: src/core2/placed.ts, src/core2/types.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: remote fires c4 for 300 in 7 m": from 200 m: 300 at 0 m, 0 at 7. 2. Add the detonate input, valid only while a charge is placed. 3. Call src/core2/blast.ts with 300 and 7 m, noise 150 m. 4. Assert two placed charges both go, and the noise.
Check:  npm run test:one -- "placed: remote fires c4 for 300 in 7 m"
Expect: 1 pass, 0 fail
If stuck: Walls still shield, per blast rules.
Criteria: E6.2

### S039.06  Let only C4 and rockets break hard targets   [STD] [T1]
Goal:   A marked hard target survives bullets and frags and is destroyed by C4 or the 84 mm.
Read:   src/core2/placed.ts, src/core2/blast.ts, src/core2/scenario.ts
Change: src/core2/blast.ts, src/core2/placed.ts, src/core2/scenario.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: hard target falls to c4 not to frag": mast survives a frag and 30 rounds; C4 destroys. 2. Set phase 35's hardTarget flag on marked targets and its antiHard value true for C4. 3. Assert an 84 mm hit destroys a second mast. 4. Emit target-destroyed with the id.
Check:  npm run test:one -- "placed: hard target falls to c4 not to frag"
Expect: 1 pass, 0 fail
If stuck: Phase 35 made both flags; reuse them.
Criteria: E6.2

### S039.07  Face a claymore and catch foes only   [MAX] [T1]
Goal:   A claymore faces one way and fires only for foes inside its 60 degree, 12 m cone.
Read:   src/core2/placed.ts, src/core2/los.ts, docs/v2/GEAR.md
Change: src/core2/placed.ts, src/core2/types.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: claymore cone 60 degrees 12 m foes only": 11 m at 29 degrees: 200. 2. Assert nothing at 31 degrees, 13 m, behind, behind a wall, or for the soldier. 3. Place with facing from the stick, else the soldier's heading; assert carry 2. 4. Fire on foes with line of sight; damage every foe in the cone.
Check:  npm run test:one -- "placed: claymore cone 60 degrees 12 m foes only"
Expect: 1 pass, 0 fail
If stuck: Damage 200 applies to every foe in the cone.
Criteria: E6.4

### S039.08  Let calm foes spot and avoid claymores   [MAX] [T1]
Goal:   Foes in routine see a claymore within 3 m and walk round; fighting foes do not.
Read:   src/core2/ai/routine.ts, src/core2/ai/nav.ts, src/core2/placed.ts
Change: src/core2/ai/routine.ts, src/core2/ai/nav.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: routine foe sees claymore at 3 m": passing patrol stops and routes round. 2. Assert a running combat foe triggers it. 3. In routine, a claymore inside 3 m and the vision cone blocks its cone area. 4. Seeing it raises suspicion; assert.
Check:  npm run test:one -- "placed: routine foe sees claymore at 3 m"
Expect: 1 pass, 0 fail
If stuck: The 12 m cone is longer than 3 m: place behind corners.

### S039.09  Throw stones and crackers as lures   [MAX] [T1]
Goal:   A thrown stone or cracker sends foes within its radius to the landing spot.
Read:   src/core2/ai/grenade.ts, src/core2/noise.ts, src/core2/ai/states.ts
Change: src/core2/ai/grenade.ts, src/core2/noise.ts, src/core2/ai/states.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: stone 12 m and cracker 40 m lure foes": stone pulls at 11, not 13 m. 2. Stone uses phase 11's radius 12; add cracker 40 to that Sound union, repeating 6 s. 3. Both land from the phase 14 grenade list; phase 12's suspicious state does the walking. 4. Mark these noises as lures for the repeat rule; assert cracker 39 not 41, combat foes ignore.
Check:  npm run test:one -- "placed: stone 12 m and cracker 40 m lure foes"
Expect: 1 pass, 0 fail
If stuck: A foe already in combat ignores lures.
Criteria: C8.1

### S039.10  Prove a thrown stone's lure ends   [STD] [T1]
Goal:   A foe lured by the soldier's stone looks for 8 to 12 seconds and returns to his post.
Read:   src/core2/ai/states.ts, src/core2/ai/routine.ts, src/core2/ai/grenade.ts, src/core2/noise.ts
Change: test/core2/placed.test.ts
Do:     1. Write the test "placed: lured foe looks 8 to 12 s and returns": thrown stone, seeded world. 2. Assert he goes within 1.5 m of the spot, stays suspicious 8 to 12 s. 3. Assert he is back within 1 m of his post, in routine. 4. Phase 12 already does this; add no timer or state. Fix only a Read file if red.
Check:  npm run test:one -- "placed: lured foe looks 8 to 12 s and returns"
Expect: 1 pass, 0 fail
If stuck: Throw through Input2, not by injecting a noise.
Criteria: C8.2

### S039.11  Make a repeated trick raise alarm   [STD] [T1]
Goal:   The same foe lured twice within 60 seconds becomes alert instead.
Read:   src/core2/ai/states.ts, src/core2/placed.ts
Change: src/core2/ai/states.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: second lure within 60 s makes him alert": lures 40 s apart: alert. 2. Assert lures 61 s apart: only suspicious; another foe: suspicious. 3. Store the last lure tick on each foe. 4. A lure inside 60 s sets alert, searching toward the soldier's side.
Check:  npm run test:one -- "placed: second lure within 60 s makes him alert"
Expect: 1 pass, 0 fail
If stuck: Count stones and crackers together.
Criteria: C8.3

### S039.12  Light thirty metres with a hand flare   [MAX] [T1]
Goal:   A hand flare lights 30 m for 20 seconds for both sides, warms within 3 m and counts as glare.
Read:   src/core2/vision.ts, src/core2/types.ts, src/core2/placed.ts, docs/v2/GEAR.md
Change: src/core2/vision.ts, src/core2/types.ts, src/core2/placed.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: flare lights 30 m for 20 s both sides": night: both see fully within 30 m. 2. Extend phase 4's lights list with radius, kind, end tick; a lamp keeps 10 m. 3. vision.ts reads each light's radius; foe senses already use it. Fires count too. 4. Add isWarm (3 m) and hasGlare (30 m) to src/core2/placed.ts; assert both, unlit false, carry 2.
Check:  npm run test:one -- "placed: flare lights 30 m for 20 s both sides"
Expect: 1 pass, 0 fail
If stuck: Do not add a second light list or a second night factor.
Criteria: C4.4

### S039.13  Play each tool's own sound   [STD] [T1]
Goal:   Tool events pick their own sound cue in the game.
Read:   src/audio/guns.ts, src/core2/placed.ts, src/core2/types.ts, src/web/play2.ts
Change: src/audio/guns.ts, src/core2/placed.ts, test/app2/gunsound.test.ts
Do:     1. Write the test "sound: placed tools pick their cues": fire, c4, claymore, cracker, flare, stone give placed:<kind>. 2. Emit a placed-sound event with the kind from src/core2/placed.ts where each acts. 3. Extend cueFor in src/audio/guns.ts to return placed:<kind>. 4. Assert all six.
Check:  npm run test:one -- "sound: placed tools pick their cues"
Expect: 1 pass, 0 fail
If stuck: src/web/play2.ts already plays whatever cueFor returns.

### S039.14  Keep a stone always at hand   [STD] [T1]
Goal:   The stone is always available, weighs nothing and never runs out.
Read:   src/core2/throw.ts, src/core2/inventory.ts, docs/v2/GEAR.md
Change: src/core2/inventory.ts, src/core2/throw.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: stone never runs out": throw 120 stones, still selectable; no weight; uses no throwable kind slot. 2. Treat stone as infinite in the spend rule. 3. Offer it as the default selection when other counts are zero.
Check:  npm run test:one -- "placed: stone never runs out"
Expect: 1 pass, 0 fail
If stuck: Carry number 99 is display only.
Criteria: C8.1

### S039.15  Run one fight for each tool   [MAX] [T1]
Goal:   A yard scenario shows each of the six tools doing its job in one seeded run.
Read:   src/core2/placed.ts, src/core2/melee.ts, src/core2/ai/states.ts
Change: src/core2/scenarios/toolyard.ts, test/core2/placed.test.ts
Do:     1. Write the test "placed: tool yard kills and lures as designed": stone lure and takedown, claymore, C4. 2. Add src/core2/scenarios/toolyard.ts: sentry, patrol, mast, covered pair; register "toolyard" in src/core2/scenarios/index.ts. 3. Also assert a fire flushes the pair, a cracker lures one, a flare lights. 4. Script inputs in the test and assert events.
Check:  npm run test:one -- "placed: tool yard kills and lures as designed"
Expect: 1 pass, 0 fail
If stuck: Assert events, not exact ticks.
Criteria: E6.4

### S039.16  Show remote and place buttons only when useful   [MAX] [T1]
Goal:   Place and detonate buttons appear only when the action is possible, in both layouts.
Read:   src/app2/layout.ts, src/app2/controls2.ts, src/core2/placed.ts
Change: src/app2/gadgetbutton.ts, test/app2/gadgetbutton.test.ts
Do:     1. Write the test "gadget button: detonate appears only with charge placed": no charge: no button; after placing: button in right arc; places never overlap other buttons, both layouts. 2. Add src/app2/gadgetbutton.ts: pure visibility and box for place and detonate. 3. Keep 24 px clear of the centre in square layout.
Check:  npm run test:one -- "gadget button: detonate appears only with charge placed"
Expect: 1 pass, 0 fail
If stuck: Buttons at least 9 mm.
Criteria: E6.2

### S039.17  Wire the buttons and keys to tools   [STD] [T1]
Goal:   Taps and keys on the tool buttons send the matching game inputs.
Read:   src/app2/controls2.ts, src/app2/gadgetbutton.ts
Change: src/app2/controls2.ts, src/app2/hud2.ts, src/render/hud2.ts, test/app2/gadgetbutton.test.ts
Do:     1. Write the test "gadget button: tap emits place or detonate input": place true while held; detonate once. 2. Route the new boxes through src/app2/controls2.ts. 3. Key N places, key B detonates; assert both. 4. Show the hold ring in src/app2/hud2.ts. 5. Draw the place and detonate buttons and the hold ring in src/render/hud2.ts.
Check:  npm run test:one -- "gadget button: tap emits place or detonate input"
Expect: 1 pass, 0 fail
If stuck: Claymore aims with the move stick while placing.
Criteria: E6.2

### S039.18  Model the tools on the ground   [MAX] [T5]
Goal:   C4, claymore with facing, cracker, flare and stone are recognisable in 3D.
Read:   src/render/field2/items.ts, src/core2/placed.ts, src/render/field2/world.ts
Change: src/render/field2/items.ts
Do:     1. Model each tool; give the claymore a coloured front face. 2. Draw a faint cone for own claymores. 3. Register see-scene "tool-models" in src/web/scenes.ts. 4. Open the picture and judge each shape.
Check:  SEE: npm run see -- tool-models; five separate objects; claymore cone starts on its coloured face; C4 sits on the mast
Expect: All five distinct.
If stuck: Own cone fades after 2 s if it clutters.

### S039.19  Draw fire and flare light   [MAX] [T5]
Goal:   Fire and flare visibly light the night ground around them.
Read:   src/render/field2/fx2.ts, src/render/field2/world.ts, src/core2/placed.ts
Change: src/render/field2/fx2.ts, src/render/field2/world.ts
Do:     1. Draw flames for fire patches and a red glowing flare with smoke. 2. Light the ground to the rule radius. 3. Register see-scene "night-fire" in src/web/scenes.ts: flare, posts 25 and 35 m from it, a bottle fire.
Check:  SEE: npm run see -- night-fire --size 2400x1080; the post at 25 m is lit, the post at 35 m is dark; flames cover about 8 m across
Expect: Lit and dark posts.
If stuck: Cap real lights at two; fake the rest.
Criteria: C4.4

### S039.20  Lure a sentry and use the khukri   [MAX] [T5]
Goal:   A stone draws a sentry away and the soldier takes him from behind.
Read:   src/core2/scenarios/toolyard.ts, src/core2/melee.ts, src/core2/ai/states.ts
Change: src/core2/scenarios/toolyard.ts
Do:     1. Add script "lure": crouch, throw stone, wait, approach behind, takedown. 2. Register it as a watch-scenario in src/web/scenes.ts. 3. Note the seconds of each step.
Check:  WATCH: npm run watch -- lure 30; sentry turns, walks to the stone, shows his back; takedown completes; no other foe raises a weapon
Expect: No alarm in clip.
If stuck: Stay within the rear 120 degrees and 1.5 m.
Criteria: C8.2

### S039.21  Show a claymore ambush and C4   [MAX] [T5]
Goal:   A patrol walks into a claymore and a mast blows by remote.
Read:   src/core2/scenarios/toolyard.ts, src/render/field2/fx2.ts, src/render/field2/cover.ts
Change: src/core2/scenarios/toolyard.ts, src/render/field2/fx2.ts, src/render/field2/cover.ts
Do:     1. Add script "ambush": claymore behind a corner, lure the patrol, then detonate C4 from distance. 2. Draw the directional claymore blast; in src/render/field2/cover.ts draw the mast standing, then toppled after C4. 3. Register it in src/web/scenes.ts and note both blast seconds.
Check:  WATCH: npm run watch -- ambush 30; claymore dust stays on its front side and the patrol falls; the mast topples while soldier is over 7 m away
Expect: Both blasts seen.
If stuck: Blast direction must match the facing.
Criteria: E6.4

### S039.22  Voice fire, charge, mine and cracker   [MAX] [T5]
Goal:   The cue file plays six distinct tool sounds.
Read:   src/audio/guns.ts, src/core2/placed.ts
Change: src/audio/guns.ts
Do:     1. Synthesise bottle smash and roar, C4 beep and boom, claymore click-blast, cracker crackle, flare hiss, stone tick. 2. Register hear-cue "placed" in src/web/cues.ts, in that order. 3. Render and listen.
Check:  HEAR: npm run hear -- placed; six different sounds in order; the cracker gives eight or more sharp cracks over six seconds
Expect: Six distinct sounds.
If stuck: Cracker must resemble real shots in game.

### S039.23  Name the tools in three languages   [STD] [T1]
Goal:   Each tool has a name and hint in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts, docs/v2/GEAR.md
Change: src/app2/gadgetbutton.ts, test/app2/placed-strings.test.ts
Do:     1. Write the test "strings: placed tools have names and hints in three languages": C4, Claymore, Patakha, Mashaal, Patthar, Aag ki botal, each with one hint line. 2. Add keys to src/core/data/strings.ts. 3. Label the buttons through tr.
Check:  npm run test:one -- "strings: placed tools have names and hints in three languages"
Expect: 1 pass, 0 fail
If stuck: One short row each.

### S039.24  Test player lures and places   [MAX] [T1]
Goal:   The test player uses stones, C4 and detonation to finish the yard.
Read:   src/core2/bot2.ts, src/core2/scenarios/toolyard.ts, src/core2/placed.ts
Change: src/core2/bot2.ts, test/core2/placed.test.ts
Do:     1. Write the test "bot2: stones a sentry and blows marked targets": in tool yard bot throws stone, takes sentry down, places C4 on mast, detonates from over 10 m. 2. Lure a sentry whose back cannot be reached. 3. Place on marked targets, retreat 10 m, detonate.
Check:  npm run test:one -- "bot2: stones a sentry and blows marked targets"
Expect: 1 pass, 0 fail
If stuck: Bot must never stand within 7 m at detonation.
Criteria: C8.1

### S039.25  Phase gate: Aag, C4, claymore, patakha, mashaal   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S039/spec.md, specs/S039/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S039/tasks.md, docs/v2/SCORE.md, specs/S039/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
