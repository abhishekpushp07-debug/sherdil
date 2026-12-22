# S052 Dushman: Dhaal wala: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S052.01 [STD] [T1] Test its numbers against the table
- [ ] S052.02 [MAX] [T1] Build what it does: walks at you behind a shield
- [ ] S052.03 [STD] [T1] Test that it warns before it acts
- [ ] S052.04 [MAX] [T1] Test its weakness
- [ ] S052.05 [STD] [T1] Test its eyes and reaction
- [ ] S052.06 [STD] [T1] Test its place in a squad
- [ ] S052.07 [STD] [T1] Test its nerve
- [ ] S052.08 [STD] [T1] Test what it drops
- [ ] S052.09 [STD] [T1] Test it on four difficulty levels
- [ ] S052.10 [MAX] [T1] Write what it says
- [ ] S052.11 [STD] [T1] Test that its words inform
- [ ] S052.12 [MAX] [T5] Build how it looks
- [ ] S052.13 [MAX] [T5] Animate it
- [ ] S052.14 [MAX] [T5] Show its warning
- [ ] S052.15 [MAX] [T5] Give it a voice and a warning sound
- [ ] S052.16 [STD] [T1] Introduce it on first sight
- [ ] S052.17 [MAX] [T1] Teach the test player its weakness
- [ ] S052.18 [STD] [T1] Test a squad fight for broken rules
- [ ] S052.19 [STD] [T1] Give it a life when unaware
- [ ] S052.20 [MAX] [T1] Build its second trait: his feet show under the shield
- [ ] S052.21 [STD] [T1] Count its kills
- [ ] S052.22 [STD] [T1] Measure it against its design
- [ ] S052.23 [MAX] [T5] Watch a fight for fairness
- [ ] S052.24 [STD] [T1] Make it easy to place in a mission
- [ ] S052.25 [STD] [T2] Phase gate: Dushman: Dhaal wala

### S052.01  Test its numbers against the table   [STD] [T1]
Goal:   A test proves the Dhaal wala in code has the design numbers: health 120, vest 2, weapon pistol, skill 0.5, reaction 0.9 s, vision 40 m in 100 degrees, speed 2.8 m/s.
Read:   design2/enemies.json, src/core2/data/index.ts, src/core2/ai/states.ts
Change: src/core2/ai/kinds/dhaalwala.ts, test/core2/foes/dhaalwala.test.ts, src/core2/data/index.ts
Do:     1. Write the test "dhaalwala: numbers match design". 2. Make sure the typed row "dhaalwala" of FOES2 in src/core2/data/index.ts (phase 11) holds every field of the design row; add the fields it lacks. 3. Create src/core2/ai/kinds/dhaalwala.ts: it will hold this kind's own behaviour and takes its numbers from FOES2. 4. In the test read the row "dhaalwala" from design2/enemies.json and assert these fields equal the typed row: hp, vest, weapon, skill, react, vision, cone, speed, squad.
Check:  npm run test:one -- "dhaalwala: numbers match design"
Expect: 1 pass, 0 fail
If stuck: Only the test reads the JSON; src/core2 never imports it.
Criteria: F1.1

### S052.02  Build what it does: walks at you behind a shield   [MAX] [T1]
Goal:   A test proves the Dhaal wala walks at you behind a shield.
Read:   docs/v2/enemy-dhaalwala.md, src/core2/ai/combat.ts, src/core2/ai/states.ts, src/core2/ai/senses.ts
Change: src/core2/ai/kinds/dhaalwala.ts, test/core2/foes/dhaalwala.test.ts, src/core2/ai/states.ts
Do:     1. Write the test "dhaalwala: walks at you behind a shield". 2. Put him with two Bandookchi 35 m from the soldier. 3. Assert shots into his front 120 degrees do no damage to him while the shield has durability (500), that he advances at 2.8 m/s, and that the two riflemen stay within 3 m behind him. 4. Build the behaviour in src/core2/ai/kinds/dhaalwala.ts as a think function and register it as KIND_HOOKS["dhaalwala"] in src/core2/ai/states.ts; it returns "own" while it is acting and "shared" otherwise. 5. Run the test on 10 seeds inside the test itself.
Check:  npm run test:one -- "dhaalwala: walks at you behind a shield"
Expect: 1 pass, 0 fail
If stuck: A behaviour that works on one seed is luck.

### S052.03  Test that it warns before it acts   [STD] [T1]
Goal:   A test proves the Dhaal wala gives his tell (a shouted order and the shield lifting 0.6 s before he starts to advance) as a tell event at least 0.6 s before each "advance" act, over at least three acts.
Read:   src/core2/ai/kinds/dhaalwala.ts, docs/v2/enemy-dhaalwala.md, src/core2/ai/states.ts
Change: src/core2/ai/kinds/dhaalwala.ts, test/core2/foes/dhaalwala.test.ts
Do:     1. Write the test "dhaalwala: tells before it acts". 2. In src/core2/ai/kinds/dhaalwala.ts start every "advance" with startTell(world, foe, "advance", 0.6) from src/core2/ai/states.ts (phase 12): it emits the tell event, then the act event, and his death cancels it. 3. To make him act, start three fights on three seeds. Record tell and act events with their ticks. 4. Assert at least 3 "advance" acts were recorded and each has a tell at least 0.6 s earlier. 5. Kill him during a fourth tell: assert no act follows it.
Check:  npm run test:one -- "dhaalwala: tells before it acts"
Expect: 1 pass, 0 fail
If stuck: The tell is an event in the rules; pictures and sounds come later from it.

### S052.04  Test its weakness   [MAX] [T1]
Goal:   A test proves the Dhaal wala's weakness matters: shooting him from the side wins faster or more cheaply than plain shooting from cover.
Read:   docs/v2/enemy-dhaalwala.md, src/core2/ai/kinds/dhaalwala.ts, src/core2/bot2.ts
Change: test/core2/foes/dhaalwala.test.ts, src/core2/ai/kinds/dhaalwala.ts
Do:     1. Write the test "dhaalwala: weakness works". 2. Script A: move to 100 degrees off his front and fire. 3. Assert the rule itself: hits from 100 degrees to the side do full damage while hits to the front do none. 4. Script B is plain play: crouch behind the nearest cover and let automatic fire work, same kit, same 10 seeds. 5. Assert script A wins in at most half the median time of script B, or ends with at least 30 more health.
Check:  npm run test:one -- "dhaalwala: weakness works"
Expect: 1 pass, 0 fail
If stuck: If the weakness does not matter in numbers, the kind is not finished: change his behaviour, not the test.
Criteria: F1.3

### S052.05  Test its eyes and reaction   [STD] [T1]
Goal:   A test proves the Dhaal wala notices a standing soldier at 35 m inside his 100 degree cone, never outside it, and waits 0.9 s before his first shot.
Read:   src/core2/ai/senses.ts, docs/v2/SENSES.md, src/core2/ai/kinds/dhaalwala.ts
Change: test/core2/foes/dhaalwala.test.ts
Do:     1. Write the test "dhaalwala: sees and reacts by its numbers". 2. Stand the soldier at 35 m dead ahead in daylight: assert awareness reaches 100 within 10 s; at 45 m assert it stays 0 for 10 s. 3. Stand him 60 degrees off the facing at 15 m, still and silent: assert awareness stays 0 for 10 s. 4. Assert the first shot leaves at least 0.9 s after awareness reached 100 on Jawan.
Check:  npm run test:one -- "dhaalwala: sees and reacts by its numbers"
Expect: 1 pass, 0 fail
If stuck: Hearing is separate: keep the soldier still and silent in this test.

### S052.06  Test its place in a squad   [STD] [T1]
Goal:   A test proves the Dhaal wala, squad role push, moves ahead of the line toward the soldier.
Read:   src/core2/ai/squad.ts, src/core2/ai/kinds/dhaalwala.ts
Change: test/core2/foes/dhaalwala.test.ts, src/core2/ai/kinds/dhaalwala.ts
Do:     1. Write the test "dhaalwala: keeps its place in a squad". 2. Put it in a squad with three Bandookchi and a Radio wala and start a 30 s fight against a dummy that does not shoot. 3. Sample positions every second after the first 5 s: assert at least 20 samples were taken and the role rule holds in at least 80% of them.
Check:  npm run test:one -- "dhaalwala: keeps its place in a squad"
Expect: 1 pass, 0 fail
If stuck: Use a dummy target so deaths do not end the test early.

### S052.07  Test its nerve   [STD] [T1]
Goal:   A test proves how the Dhaal wala breaks: he never surrenders while the shield stands.
Read:   src/core2/ai/morale.ts, src/core2/ai/kinds/dhaalwala.ts, docs/v2/enemy-dhaalwala.md
Change: test/core2/foes/dhaalwala.test.ts, src/core2/ai/kinds/dhaalwala.ts, src/core2/ai/morale.ts
Do:     1. Write the test "dhaalwala: morale and surrender". 2. For each case force the squad's morale, place the soldier, wait 2 s and read his state. 3. Cases: morale 15 at 15 m with shield durability left: fights; morale 15 at 15 m with the shield broken: surrenders; morale 15 at 40 m with shield durability left: fights. 4. Where this differs from the shared rule of phase 16, put the difference in src/core2/ai/kinds/dhaalwala.ts as a morale hook; add the hook to src/core2/ai/morale.ts if it has none. 5. Assert a surrendered one is never chosen as a target by the soldier's automatic fire.
Check:  npm run test:one -- "dhaalwala: morale and surrender"
Expect: 1 pass, 0 fail
If stuck: Morale belongs to the squad; the reaction to it belongs to the kind.

### S052.08  Test what it drops   [STD] [T1]
Goal:   A test proves a dead Dhaal wala always leaves the 9 mm Pistol holding 4 rounds with 3 loose 9mm rounds beside it, that everything else comes from his design drop list, and that nothing khaas drops.
Read:   src/core2/loot.ts, design2/loot.json, docs/v2/enemy-dhaalwala.md
Change: test/core2/foes/dhaalwala.test.ts, src/core2/loot.ts
Do:     1. Write the test "dhaalwala: drops". 2. Kill it 20 times on different seeds and collect what lies on the ground or in the body's loot point. 3. Assert the 9 mm Pistol is there every time holding 4 rounds (35% of its magazine, rounded down), with 3 loose 9mm rounds beside it, as the drop rule of phase 45 says. 4. Assert everything else found is named in his design drop list (dhaal (worn), pistol, 9 mm), and that no item of tier khaas appears. 5. Assert its body is a loot point that opens the loot card.
Check:  npm run test:one -- "dhaalwala: drops"
Expect: 1 pass, 0 fail
If stuck: The 35% plus 3 rule lives in src/core2/loot.ts; do not copy it here.

### S052.09  Test it on four difficulty levels   [STD] [T1]
Goal:   A test proves the Dhaal wala's reaction is 1.26, 0.90, 0.72, 0.59 s and his damage factor 0.35, 0.5, 0.7, 0.9 on Rangroot, Jawan, Commando and Sherdil.
Read:   design2/difficulty.json, src/core2/data/difficulty.ts
Change: test/core2/foes/dhaalwala.test.ts
Do:     1. Write the test "dhaalwala: four difficulty levels". 2. Create the same world on each level and read his effective reaction, skill and damage factor. 3. Assert, within 0.01: reaction 1.26, 0.90, 0.72, 0.59; skill 0.40, 0.50, 0.57, 0.62; damage factor 0.35, 0.5, 0.7, 0.9.
Check:  npm run test:one -- "dhaalwala: four difficulty levels"
Expect: 1 pass, 0 fail
If stuck: Difficulty is applied in one place (src/core2/data/difficulty.ts); this test should need no code in the kind file.

### S052.10  Write what it says   [MAX] [T1]
Goal:   The Dhaal wala has at least two short lines in three languages for each of seven state changes (heard, saw, lost, reloading, grenade, fleeing, surrendering) and for his own moments, in neutral words.
Read:   docs/v2/IZZAT2.md, docs/DENY_WORDS.txt, docs/v2/enemy-dhaalwala.md, src/core2/ai/barks.ts
Change: src/core2/ai/barks.ts, test/core2/foes/dhaalwala.test.ts
Do:     1. Write the test "dhaalwala: has a line for every state change". 2. Add the rows for "dhaalwala" to the table in src/core2/ai/barks.ts. 3. Write the lines as bark.dhaalwala.<moment>.<n> in the strings register: soldier talk, at most 5 words, fitting this kind. 4. Include his own moments with these Hinglish lines: advance "Mere peeche!". 5. Assert every key exists in three languages, each moment has 2 or more lines (his own moments 1 or more), and no line holds a word from docs/DENY_WORDS.txt.
Check:  npm run test:one -- "dhaalwala: has a line for every state change"
Expect: 1 pass, 0 fail
If stuck: A frightened or tired man is more real than a snarling one. No slurs, no slogans, no religion, no country.
Criteria: F8.1, F8.2

### S052.11  Test that its words inform   [STD] [T1]
Goal:   A test proves the Dhaal wala says "Mere peeche!" exactly when he starts to advance, so that a listening player learns something he can use.
Read:   src/core2/ai/barks.ts, src/core2/ai/kinds/dhaalwala.ts, docs/v2/enemy-dhaalwala.md
Change: test/core2/foes/dhaalwala.test.ts, src/core2/ai/kinds/dhaalwala.ts, src/core2/ai/barks.ts
Do:     1. Write the test "dhaalwala: barks carry information". 2. Run his signature behaviour and record bark events with their ticks beside the moments they announce. 3. Assert at least one bark event was recorded for each of: bark.dhaalwala.advance. 4. Assert each fires on the same tick as its moment, never earlier, and carries the speaker's position.
Check:  npm run test:one -- "dhaalwala: barks carry information"
Expect: 1 pass, 0 fail
If stuck: A bark is an event with a key and a position; drawing the bubble was done once in phase 46.
Criteria: F8.3

### S052.12  Build how it looks   [MAX] [T5]
Goal:   The Dhaal wala is recognisable at play distance by shape alone: tall shield with a slit, pistol round the edge.
Read:   docs/v2/enemy-dhaalwala.md, src/render/field2/foes.ts
Change: src/render/field2/foes.ts
Do:     1. Add the look "dhaalwala" to src/render/field2/foes.ts: build on the shared enemy body and add what sets it apart: tall shield with a slit, pistol round the edge. 2. Keep it under 900 triangles; reuse materials. 3. Register the see-scene "foe:dhaalwala" in src/web/scenes.ts: two rows at 25 m from the camera. Top row lit: Dhaal wala, Bandookchi, Pehredar. Bottom row: the same three as black shapes on white.
Check:  SEE: npm run see -- foe:dhaalwala; the picture has two rows of three figures, in the black row the left figure's outline differs from the other two by a part that sticks out or a different height, and in the lit row that part is its special gear
Expect: Two rows; the left outline differs by a visible part.
If stuck: If it needs colour to be recognised, change the shape.
Criteria: F1.2

### S052.13  Animate it   [MAX] [T5]
Goal:   The Dhaal wala moves like himself: at ease in his routine, in his tell, when hit and when he falls.
Read:   src/render/field2/foes.ts, src/render/valley/movement.ts, docs/v2/enemy-dhaalwala.md
Change: src/render/field2/foes.ts
Do:     1. Add his routine pose (stands guard at a door with the shield grounded), his tell animation, a hit reaction from the direction of the shot, and two falls. 2. Drive all of them from state and events in the rules; nothing is timed in the renderer alone. 3. Register the watch-scenario "foe:dhaalwala:life" in src/web/scenes.ts: he faces the camera from 12 m; 4 s of routine, then his tell and act, then a shot from screen right hits him and he falls. 4. Make the scenario print the second of the tell, the act, the hit and the fall.
Check:  WATCH: npm run watch -- foe:dhaalwala:life 10; using the printed seconds: the frame at the tell shows a pose that differs from the routine frames, the frame after the hit shows his upper body displaced toward screen left, and the last frame shows him lying on the ground
Expect: Routine, tell, hit and fall each seen in a frame.
If stuck: Watch at play distance; small motions vanish there, so make the tell large.

### S052.14  Show its warning   [MAX] [T5]
Goal:   A player sees the Dhaal wala's tell in time, by day and by night: a shouted order and the shield lifting 0.6 s before he starts to advance.
Read:   src/render/field2/fx2.ts, src/core2/ai/kinds/dhaalwala.ts, src/app2/hud2.ts
Change: src/render/field2/fx2.ts, src/audio/sfx.ts
Do:     1. Draw the tell from its tell event: a shape cue that works without colour, at the place he stands. 2. His edge marker or ring shows the warning by the rule built in phase 46; change nothing there. 3. Add the tell's sound recipe to src/audio/sfx.ts, played at his position; the next pocket judges it by ear. 4. Register the watch-scenario "foe:dhaalwala:tell" in src/web/scenes.ts: tell and act twice, in clear day and at night, HUD on; the world steps once every four frames, so a tell of 0.6 s fills 2.4 s of the clip.
Check:  WATCH: npm run watch -- foe:dhaalwala:tell 16; the warning cue is on screen in at least 2 sheet frames before each act, it is drawn where he stands, and it is visible in both the day half and the night half
Expect: Cue seen before both acts, day and night.
If stuck: The warning's length comes from the rules; the effect must not shorten it.

### S052.15  Give it a voice and a warning sound   [MAX] [T5]
Goal:   The Dhaal wala has a voice tone for his lines, his own gear sounds, and a tell sound that lasts as long as the tell (0.6 s).
Read:   src/audio/sfx.ts, src/core2/ai/barks.ts
Change: src/audio/sfx.ts
Do:     1. Add a voice tone for "dhaalwala": a short pitched murmur shaped by line length, different from the kinds made before. 2. Add his gear sound and make sure his tell sound lasts 0.6 s. 3. Register the hear-cue "foe:dhaalwala" in src/web/cues.ts: three barks, a one-second gap, the gear sound, a one-second gap, the tell sound.
Check:  HEAR: npm run hear -- foe:dhaalwala; three short murmurs with no real words, then after a gap one gear sound, then after a gap a warning sound about 0.6 s long that is not a gunshot
Expect: Three murmurs, a gear sound, a warning sound of the right length.
If stuck: No speech synthesis and no recorded words: tone only, text carries the meaning.

### S052.16  Introduce it on first sight   [STD] [T1]
Goal:   The first time the soldier sees a Dhaal wala, a small card names it and its weakness in three languages, once per save; the map shows its own icon.
Read:   src/app2/hud2.ts, src/render/hud2.ts, src/app/save.ts, docs/v2/enemy-dhaalwala.md
Change: src/render/hud2.ts, src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud2: first sight of dhaalwala". 2. The first-sight card and the seenKinds list were built in phase 46. 3. Add foe.dhaalwala.name, foe.dhaalwala.does and foe.dhaalwala.weak in three languages to the strings register, each 60 characters or fewer, and draw a map icon for "dhaalwala". 4. Assert: seeing a Dhaal wala with an empty save gives a card with those three texts and adds "dhaalwala" to seenKinds; seeing another gives no card; the icon table has a drawing for "dhaalwala".
Check:  npm run test:one -- "hud2: first sight of dhaalwala"
Expect: 1 pass, 0 fail
If stuck: The weakness line is advice, not a spoiler: say what to try.

### S052.17  Teach the test player its weakness   [MAX] [T1]
Goal:   The test player recognises a Dhaal wala and goes to his side or throws at his feet, winning a duel on at least 8 of 10 seeds on Jawan.
Read:   src/core2/bot2.ts, src/core2/ai/kinds/dhaalwala.ts, docs/v2/enemy-dhaalwala.md
Change: src/core2/bot2.ts, test/core2/bot2.test.ts
Do:     1. Write the test "bot2: beats a dhaalwala". 2. Add a rule to bot2 for this kind: it goes to his side or throws at his feet. 3. Run duels on 10 seeds with a rifle, a shotgun, a pistol, three stones, two frags and one smoke. 4. Assert at least 8 wins and a median health left above 40. 5. From the world's events, not from the bot's own notes, assert that in at least 8 of the 10 duels this happened: the hits that killed him coming from over 60 degrees off his front, or a grenade landing within 2 m of him.
Check:  npm run test:one -- "bot2: beats a dhaalwala"
Expect: 1 pass, 0 fail
If stuck: If the bot cannot use the weakness, a player will not find it either: make the tell clearer.

### S052.18  Test a squad fight for broken rules   [STD] [T1]
Goal:   A test proves that in 10 squad fights with a Dhaal wala nobody takes an aimed shot without line of sight or before his reaction time, no aimed shot hits through hard cover, and nobody enters where the soldier could see him arrive.
Read:   src/core2/ai/combat.ts, src/core2/los.ts, src/core2/ai/spawn.ts, src/core2/bot2.ts
Change: test/core2/foes/dhaalwala.test.ts
Do:     1. Write the test "dhaalwala: squad fights break no rule". 2. Run 60 s fights on 10 seeds against the test player: the Dhaal wala with three Bandookchi and a Radio wala, and one more squad set to enter after 20 s. 3. Assert the runs together hold at least 50 enemy shot events and at least 5 entry events, so the checks below have something to check. 4. On every enemy shot that is not a blind shot (phase 13 marks shots fired at a last-known place with blind: true) assert line of sight existed and the shooter had been aware of the soldier for his reaction time. 5. On every hit that is not from a blind shot or a blast assert the soldier was not protected from that shooter by hard cover at that tick (the cover test of phase 9). 6. On every entry assert the place was 25 m or more from the soldier and he had no clear line to it within 150 m.
Check:  npm run test:one -- "dhaalwala: squad fights break no rule"
Expect: 1 pass, 0 fail
If stuck: These are invariants: one failure in 10 runs is a failure.

### S052.19  Give it a life when unaware   [STD] [T1]
Goal:   A test proves an unaware Dhaal wala placed with no routine gets his default (post: stands guard at a door with the shield grounded) and looks around every 20 to 40 s for 2 s, warning 1 s before.
Read:   src/core2/ai/kinds/dhaalwala.ts, src/core2/ai/routine.ts, docs/v2/enemy-dhaalwala.md, src/core2/scenario.ts
Change: src/core2/ai/kinds/dhaalwala.ts, test/core2/foes/dhaalwala.test.ts
Do:     1. Write the test "dhaalwala: default routine". 2. The look-around was built in phase 46; this test proves this kind uses it with its own numbers. 3. Place him with no routine: assert his routine is "post" at his own position (a place made from it). 4. Run 120 s unaware on 5 seeds: assert between 3 and 6 look-arounds each, every one announced 1 s before, and that between them his facing stays within 30 degrees of his routine facing.
Check:  npm run test:one -- "dhaalwala: default routine"
Expect: 1 pass, 0 fail
If stuck: The time between look-arounds is what stealth play is made of.

### S052.20  Build its second trait: his feet show under the shield   [MAX] [T1]
Goal:   A test proves the Dhaal wala's second trait: his feet show under the shield.
Read:   src/core2/ai/kinds/dhaalwala.ts, docs/v2/enemy-dhaalwala.md, src/core2/shield.ts
Change: src/core2/ai/kinds/dhaalwala.ts, test/core2/foes/dhaalwala.test.ts, src/core2/shield.ts
Do:     1. Write the test "dhaalwala: his feet show under the shield". 2. With the soldier prone in front of him inside 25 m assert shots can hit his legs at 60% damage even with the shield up, and that a standing soldier's shots do none. 3. Build it in src/core2/ai/kinds/dhaalwala.ts; if src/core2/shield.ts lacks what is needed, add the smallest hook there.
Check:  npm run test:one -- "dhaalwala: his feet show under the shield"
Expect: 1 pass, 0 fail
If stuck: One trait, one test; do not grow it into a new system.

### S052.21  Count its kills   [STD] [T1]
Goal:   A test proves kills of a Dhaal wala are counted by kind and by how they were made, for the result screen and medals.
Read:   src/core2/damage.ts, src/core2/types.ts
Change: test/core2/foes/dhaalwala.test.ts, src/core2/damage.ts
Do:     1. Write the test "dhaalwala: kills are counted by kind". 2. Kill one with a rifle, one with the khukri from behind while unaware, and one with a blast. 3. Assert the statistics show 3 under "dhaalwala", with 1 silent kill and 1 blast kill. 4. If kills by kind are not counted yet, add a record keyed by kind id beside the per-weapon one.
Check:  npm run test:one -- "dhaalwala: kills are counted by kind"
Expect: 1 pass, 0 fail
If stuck: A surrendered and tied one counts as captured, not killed.

### S052.22  Measure it against its design   [STD] [T1]
Goal:   A test proves the Dhaal wala's hit rate on a standing soldier at 30 m is within 0.06 of 0.12 and his first shot comes 0.9 s after he is fully aware.
Read:   src/core2/aim.ts, src/core2/ai/kinds/dhaalwala.ts, src/core2/ai/combat.ts
Change: test/core2/foes/dhaalwala.test.ts, docs/asbuilt/foe-dhaalwala.md
Do:     1. Write the test "dhaalwala: measured against design". 2. Let it fire 400 rounds at a standing soldier dummy at 30 m in daylight on Jawan; measure hit rate and time to first shot. 3. Assert the hit rate is within 0.06 of 0.12 and time to first shot within one tick of 0.9 s after awareness reached 100. 4. Write the two measured numbers into docs/asbuilt/foe-dhaalwala.md.
Check:  npm run test:one -- "dhaalwala: measured against design"
Expect: 1 pass, 0 fail
If stuck: Standing, exposed, no cover: this is the base case every other number builds on.

### S052.23  Watch a fight for fairness   [MAX] [T5]
Goal:   In a 40 s fight against a Dhaal wala and three riflemen the player is hurt at least three times, and each time the cause was on screen beforehand.
Read:   src/core2/scenarios/fair.ts, src/core2/ai/kinds/dhaalwala.ts, src/web/play2.ts
Change: docs/asbuilt/foe-dhaalwala.md, src/core2/ai/kinds/dhaalwala.ts
Do:     1. The fairness harness fair(kind) and the printed list of health losses were built in phase 46. 2. Register the watch-scenario "arena:dhaalwala" in src/web/scenes.ts as fair("dhaalwala") with the HUD on. 3. If the printed list has fewer than 3 losses, register it with fewer cover pieces (the second argument of fair) until it has. 4. For each loss find the frame half a second earlier and note what warned of it (the enemy visible and aiming, a tell, an edge marker or ring). 5. Write the list under Fairness in docs/asbuilt/foe-dhaalwala.md. Fix any unwarned loss in the kind file and record again.
Check:  WATCH: npm run watch -- arena:dhaalwala 40; the printed list has 3 or more losses of health, and for each one the frame half a second earlier shows the shooter on screen, a tell cue, or an edge marker pointing at him
Expect: 3 or more losses, each with a visible warning.
If stuck: A rifle round in an open fight is warned by the enemy being visible and aiming; that counts.

### S052.24  Make it easy to place in a mission   [STD] [T1]
Goal:   A test proves a mission can place a Dhaal wala with one line of data (kind, position, facing, and optionally a routine) and get his numbers, default routine and squad role.
Read:   src/core2/scenario.ts, src/core2/ai/kinds/dhaalwala.ts, src/core2/world.ts
Change: src/core2/scenario.ts, src/core2/world.ts, test/core2/foes/dhaalwala.test.ts
Do:     1. Write the test "dhaalwala: placed from scenario data". 2. Make the scenario format accept {kind: "dhaalwala", at, facing, routine?} and place his two riflemen with him when the line says squad: true. 3. Assert a tiny scenario with two such lines creates two foes with health 120, routine "post" and squad role "push". 4. Assert a line naming a routine from the routine union (phase 12) keeps that routine instead.
Check:  npm run test:one -- "dhaalwala: placed from scenario data"
Expect: 1 pass, 0 fail
If stuck: The routine union and its place check come from phase 12; reuse them.

### S052.25  Phase gate: Dushman: Dhaal wala   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S052/spec.md, specs/S052/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S052/tasks.md, docs/v2/SCORE.md, specs/S052/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
