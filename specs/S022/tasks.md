# S022 Tukde ka darwaza: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S022.01 [STD] [T1] Build the file and say how to open it
- [ ] S022.02 [MAX] [T5] Check the slice on a sideways phone
- [ ] S022.03 [MAX] [T5] Check the slice on an open Fold
- [ ] S022.04 [STD] [T1] Keep the upright phone paused
- [ ] S022.05 [MAX] [T5] Film one minute of the bot playing
- [ ] S022.06 [MAX] [T5] Judge cover and fire in the clip
- [ ] S022.07 [MAX] [T5] Judge how the enemies behave
- [ ] S022.08 [MAX] [T5] Judge readability, deaths and the flare
- [ ] S022.09 [MAX] [T4] Prove the mission runs fast enough
- [ ] S022.10 [MAX] [T5] Make the fight audible
- [ ] S022.11 [YOU] [T5] Owner plays the mission three times
- [ ] S022.12 [YOU] [T5] Owner answers every question of the form
- [ ] S022.13 [MAX] [T1] Turn each answer into a change
- [ ] S022.14 [STD] [T1] Apply the enemy and ammunition knobs
- [ ] S022.15 [STD] [T1] Apply movement and button knobs
- [ ] S022.16 [MAX] [T1] Apply the camera and stick answers
- [ ] S022.17 [STD] [T1] Apply fire and cover knobs
- [ ] S022.18 [MAX] [T1] Fix wrong death reasons
- [ ] S022.19 [STD] [T1] List the problems that are not knobs
- [ ] S022.20 [STD] [T1] Apply the loot pick-up knob
- [ ] S022.21 [MAX] [T4] Prove the bot still wins
- [ ] S022.22 [MAX] [T2] Count the scorecard with evidence
- [ ] S022.23 [YOU] [T5] Owner says go or no-go
- [ ] S022.24 [MAX] [T1] Lock the next phase behind his yes
- [ ] S022.25 [STD] [T2] Phase gate: Tukde ka darwaza

### S022.01  Build the file and say how to open it   [STD] [T1]
Goal:   The build writes the offline file out/sherdil-2.html with Chowki 7, and the decisions file tells the owner in Hinglish how to open it.
Read:   tools/build.ts, src/web/main.ts, docs/v2/SCREENS.md
Change: tools/build.ts, docs/v2/DECISIONS2.md, test/app2/slice.test.ts
Do:     1. Write the test "slice: build writes sherdil-2.html and says how to open it": file has chowki7, no http script; decisions file names it, "teda", "Mission", "Faisla". 2. Make tools/build.ts write out/sherdil-2.html beside the existing outputs. 3. Add section "Kaise khelein": copy the file to the phone, open in Chrome, hold sideways, press Mission; one line for an open Fold. 4. Add an empty "Faisla" heading for later.
Check:  npm run test:one -- "slice: build writes sherdil-2.html"
Expect: 1 pass, 0 fail
If stuck: Minified code hides names; search for the string "chowki7".

### S022.02  Check the slice on a sideways phone   [MAX] [T5]
Goal:   At 2400 by 1080 the mission fills the screen with readable HUD and every button, with nothing overlapping the soldier.
Read:   src/web/play2.ts, src/app2/hud2.ts, src/app2/controls2.ts, design2/screens.json
Change: src/app2/hud2.ts, src/app2/controls2.ts, design2/screens.json, src/web/play2.ts
Do:     1. Capture see-scene v2-chowki7 (built in phase 21: game page with HUD and buttons) at --size 2400x1080. 2. Fix overlaps, clipped text and any button under 100 units, which is 9 mm and 150 pixels in this capture. 3. Capture once more after the last change and note what you counted.
Check:  SEE: npm run see -- v2-chowki7 --size 2400x1080; health, map, objective metres, weapon bar, stick and action buttons show, no overlap, every round button at least 150 pixels across
Expect: all present, 150 px or more
If stuck: Change anchors, not the logical view size.

### S022.03  Check the slice on an open Fold   [MAX] [T5]
Goal:   At 2176 by 1812 the mission uses the square layout with nothing on the centre crease and the ground ahead visible.
Read:   src/web/play2.ts, src/app2/layout.ts, design2/screens.json
Change: src/app2/layout.ts, design2/screens.json, src/web/play2.ts
Do:     1. Capture see-scene v2-chowki7 at --size 2176x1812. 2. Move anything within 24 logical units of the vertical centre line. 3. Capture once more after the last change and count the four criteria.
Check:  SEE: npm run see -- v2-chowki7 --size 2176x1812; stick in the left quarter, action buttons in the right quarter, no element within 24 units of the centre line, soldier in the lower half
Expect: all four true
If stuck: Objective text top-centre must split or shift off the crease.

### S022.04  Keep the upright phone paused   [STD] [T1]
Goal:   Held upright at 1080 by 2400, the mission shows the turn card and the world does not advance.
Read:   src/web/play2.ts, src/app2/upright.ts
Change: src/web/play2.ts, test/app2/slice.test.ts
Do:     1. Export playFrame(state, dtMs, width, height) from src/web/play2.ts, the one function the animation loop calls, returning screen name and world tick. 2. Write the test "slice: upright pauses chowki7 and resumes on turn": 90 frames at 1080x2400 give screen turn and an unchanged tick; turned back, ticks resume after 1 s. 3. Make the loop stop stepping while the layout class is upright; the 1 s grace stops shots while turning. 4. Keep playFrame free of window calls so the test can import it.
Check:  npm run test:one -- "slice: upright pauses chowki7"
Expect: 1 pass, 0 fail
If stuck: Sound ambience may continue; step2 must not be called.

### S022.05  Film one minute of the bot playing   [MAX] [T5]
Goal:   A 60 second clip shows the bot fighting the defend step with HUD, and watch prints its event list.
Read:   tools/watch.ts, src/web/play2.ts, src/core2/bot2.ts, src/core2/scenarios/chowki7.ts
Change: src/web/play2.ts, tools/watch.ts
Do:     1. Register watch scenario v2-chowki7-feel in src/web/scenes.ts: seed 1999, from the defend step snapshot, one game tick per film tick, bot input. 2. Draw through play2 itself so HUD and buttons show. 3. tools/watch.ts prints the scenario's events as 'second kind man': seen, foe shot, own shot, cover change, chip, flank (more than 70 degrees off look). 4. Record it and keep the list for the next two pockets.
Check:  WATCH: npm run watch -- v2-chowki7-feel 60 --size 1280x720; HUD and buttons in first and last frame; printed list has three own shot lines and seen lines for two men
Expect: clip and event list
If stuck: Start from the step snapshot, not by skipping checks.

### S022.06  Judge cover and fire in the clip   [MAX] [T5]
Goal:   Bullets chip the cover they hit, ducked and peeking differ, and enemy shots leave a tracer.
Read:   src/render/field2/soldier.ts, src/render/field2/fx2.ts, src/render/field2/cover.ts, src/web/play2.ts
Change: src/render/field2/soldier.ts, src/render/field2/fx2.ts, src/render/field2/cover.ts
Do:     1. Register see-scene v2-chowki7-cover: from the v2-chowki7-feel run take the ticks of the first chip, a ducked man, his peek and a foe shot plus one. 2. Join those four frames, camera behind the soldier looking at that man or cover. 3. Fix each no in the model, pose or effect: taller lean on peek, impact chips on cover, tracer from shooter. 4. Capture again after the last change.
Check:  SEE: npm run see -- v2-chowki7-cover --size 1280x720; chips show on a cover piece, peeking head stands clearly higher than ducked head, a line runs from the shooter
Expect: chips, heights, tracer
If stuck: Presentation only; do not change hit rules here.

### S022.07  Judge how the enemies behave   [MAX] [T5]
Goal:   In the clip, enemies fire only after a delay, change cover, one ends beside or behind the soldier, and shooting pauses.
Read:   src/core2/ai/combat.ts, src/core2/ai/flank.ts, src/core2/ai/director.ts, src/core2/scenarios/chowki7.ts
Change: src/core2/ai/combat.ts, src/core2/ai/flank.ts, src/core2/scenarios/chowki7.ts
Do:     1. Run the v2-chowki7-feel clip and read its printed event list; write each of the four statements yes or no with the second. 2. Fix a no in the smallest place: routine data in chowki7, cover choice, or flank trigger. 3. Record again after the last change.
Check:  WATCH: npm run watch -- v2-chowki7-feel 60 --size 1280x720; in the list each man's first shot is 1 s after his seen line, two men change cover, one flank line, one 3 s without shots
Expect: four yes, with seconds
If stuck: If probe one never flanks, start the clip at probe three.

### S022.08  Judge readability, deaths and the flare   [MAX] [T5]
Goal:   Loot glows, the objective shows metres, the flare brings three men and death gives a cause.
Read:   src/render/field2/items.ts, src/app2/hud2.ts, src/app2/death.ts, src/web/play2.ts
Change: src/render/field2/items.ts, src/app2/hud2.ts, src/web/play2.ts
Do:     1. Register see-scene v2-chowki7-judge joining three frames: armoury items, the flare 10 s after launch looking west at the entry, the death screen. 2. Judge each criterion yes or no. 3. Fix each no in glow, marker or screen text, and capture again.
Check:  SEE: npm run see -- v2-chowki7-judge --size 1280x720; armoury items each show a coloured glow and a metres marker, three men stand in the flare view, death screen has one cause sentence
Expect: four yes
If stuck: Use existing tier colours before adding any new effect.

### S022.09  Prove the mission runs fast enough   [MAX] [T4]
Goal:   With all 15 enemies fighting, Chowki 7 steps in under 4 ms at p99 on the bench machine.
Read:   tools/bench2.ts, src/core2/scenarios/chowki7.ts
Change: tools/bench2.ts, src/core2/step.ts
Do:     1. Add scenario chowki7 to tools/bench2.ts: all 15 enemies awake and fighting. 2. Print "scenario chowki7 foes 15", p50 and p99 over 1800 ticks; an unknown scenario name exits 1. 3. If p99 is 4 ms or more, fix the costliest system, usually sight checks.
Check:  npm run bench2 -- chowki7
Expect: foes 15, p99 under 4 ms
If stuck: Cache sight results for unmoved pairs for a few ticks.

### S022.10  Make the fight audible   [MAX] [T5]
Goal:   Own shot, enemy shot, hit taken, empty magazine and flare launch are five different sounds.
Read:   src/web/mixer.ts, src/web/play2.ts
Change: src/web/mixer.ts, src/web/play2.ts
Do:     1. Register hear-cue slice:fight in src/web/cues.ts playing the five sounds one second apart. 2. Map Chowki 7 events to sounds; enemy shots lower and duller than own shots. 3. Render and listen after the last change.
Check:  HEAR: npm run hear -- slice:fight; five separate sounds in order, the enemy shot clearly unlike own shot, none clipped or silent
Expect: five distinct sounds
If stuck: Reuse field buffers; real weapon sounds come in a later phase.

### S022.11  Owner plays the mission three times   [YOU] [T5]
Goal:   The owner has played Operation 1 three times sideways, and once on the open Fold if owned, and noted each run.
Read:   docs/v2/DECISIONS2.md, docs/v2/mission-01.md
Change: docs/v2/DECISIONS2.md
Do:     1. Tell him: "out/sherdil-2.html phone me bhejo, Chrome me kholo, phone teda pakdo, Mission dabao. Teen baar poora khelo." 2. Tell him: "Fold hai to ek baar khol kar bhi khelo. Kuch atke ya toote to screenshot bhejo." 3. Tell him: "Teeno baar result screen par jo samay, dher aur bachi jaan dikhi, wo likh do. Mar gaye to wajah likho." 4. Write his pasted notes under "Run 1, 2, 3" in docs/v2/DECISIONS2.md.
Check:  YOU: the owner has played three runs and pasted time, kills, health or death cause for each
Expect: three runs written down
If stuck: If the file will not open, fix that first and ask again.

### S022.12  Owner answers every question of the form   [YOU] [T5]
Goal:   The owner has answered every question of the slice form, camera and stick included, and the answers are saved word for word.
Read:   docs/v2/SLICE_FORM.md, docs/v2/DECISIONS2.md
Change: docs/v2/DECISIONS2.md
Do:     1. Read docs/v2/SLICE_FORM.md and tell him: "Ab har sawaal ka jawab ek line me do." Paste every numbered question, word for word. 2. If the form has no camera question, add: "Camera ka ghoomna aur door ka nazara theek laga? Kahin chakkar aaya?" 3. If the form has no stick question, add: "View ghoomte waqt stick wahi karta tha jo angootha chahta tha?" 4. Save the questions asked and his exact words, numbered, under "Jawab" in docs/v2/DECISIONS2.md.
Check:  YOU: the owner has pasted a numbered answer for every question asked, camera and stick included
Expect: one answer per question
If stuck: Ask only for the missing numbers, never guess an answer.

### S022.13  Turn each answer into a change   [MAX] [T1]
Goal:   Every answer has a written line naming the knob, its old value, its new value, or why nothing changes.
Read:   docs/v2/DECISIONS2.md, docs/v2/SLICE_FORM.md, docs/v2/mission-01.md, design2/view.json
Change: docs/v2/DECISIONS2.md, test/app2/slice.test.ts
Do:     1. Write the test "slice: every form question has an action line": one "Kaam N" line per numbered question in SLICE_FORM.md, plus camera and stick lines. 2. Use the form's knob table; camera answers tune design2/view.json turn and zoom; a stick fault is a bug in src/app2/look.ts. 3. Stay inside the safe ranges of the mission file; weapon or enemy-kind complaints go to phase 99.
Check:  npm run test:one -- "slice: every form question has an action line"
Expect: 1 pass, 0 fail
If stuck: A contradiction between two runs: trust the later answer and say so.

### S022.14  Apply the enemy and ammunition knobs   [STD] [T1]
Goal:   Enemy count, reaction, skill, timers and loot amounts match the new values written for answers 4 and 7.
Read:   docs/v2/DECISIONS2.md, src/core2/scenarios/chowki7.ts, design2/difficulty.json, src/core2/data/difficulty.ts
Change: src/core2/scenarios/chowki7.ts, design2/difficulty.json, src/core2/data/difficulty.ts, test/core2/slice.test.ts
Do:     1. Write the test "slice: chowki7 matches the enemy and ammo decisions" with the decided numbers. 2. Change only rows named in the action lines; difficulty changes go to the table and src/core2/data together. 3. Ammunition amounts are the loot stacks in chowki7. Keep Jawan enemy damage near 0.5 unless the line says otherwise.
Check:  npm run test:one -- "slice: chowki7 matches the enemy and ammo decisions"
Expect: 1 pass, 0 fail
If stuck: No change decided: assert today's numbers and change nothing else.

### S022.15  Apply movement and button knobs   [STD] [T1]
Goal:   Soldier speeds, stance times and button sizes match the values written for answers 1 and 8.
Read:   docs/v2/DECISIONS2.md, design2/player.json, src/core2/data/index.ts, design2/screens.json
Change: design2/player.json, src/core2/data/index.ts, design2/screens.json, test/app2/slice.test.ts
Do:     1. Write the test "slice: speeds and buttons match the decisions" reading src/core2/data and design2 rows. 2. Change walk 2.2, run 4.2, sprint 6.0 or button rows only as written. 3. Change each number in the table and in src/core2/data together.
Check:  npm run test:one -- "slice: speeds and buttons match the decisions"
Expect: 1 pass, 0 fail
If stuck: No button below 9 mm on a 6.1 inch phone.

### S022.16  Apply the camera and stick answers   [MAX] [T1]
Goal:   Turn speed, drag rate and zoom match the decided values, and up on the stick stays forward through an automatic turn.
Read:   docs/v2/VIEW.md, design2/view.json, src/app2/look.ts, src/app2/controls2.ts
Change: design2/view.json, src/app2/look.ts, test/app2/slice.test.ts
Do:     1. Write the test "slice: camera and stick match the decisions" with the decided turn, drag and zoom numbers. 2. Also feed real pointer events through controls2 and step2: stick up during an automatic turn keeps the soldier's heading. 3. Starting values: auto turn 120 and 60 calm, drag 0.25 degrees a pixel, zoom 1.5, 3, 6, 12. 4. Change only what the action lines name, in the table and in the code together.
Check:  npm run test:one -- "slice: camera and stick match the decisions"
Expect: 1 pass, 0 fail
If stuck: No change decided: assert today's numbers and the stick rule.

### S022.17  Apply fire and cover knobs   [STD] [T1]
Goal:   Auto-fire thresholds and cover arc and peek match the values written for answers 2 and 3.
Read:   docs/v2/DECISIONS2.md, design2/weapons.json, src/core2/data/weapons.ts, src/core2/takecover.ts
Change: design2/weapons.json, src/core2/data/weapons.ts, src/core2/takecover.ts, test/core2/slice.test.ts
Do:     1. Write the test "slice: fire and cover match the decisions". 2. Starting values: INSAS fire_at 0.4, cover front arc 120 degrees. 3. Change only what the action lines name, table and data together.
Check:  npm run test:one -- "slice: fire and cover match the decisions"
Expect: 1 pass, 0 fail
If stuck: A new control wanted is not a knob: list it for later.

### S022.18  Fix wrong death reasons   [MAX] [T1]
Goal:   Every death the owner called wrong is reproduced as a test case and now names the right cause.
Read:   docs/v2/DECISIONS2.md, src/app2/death.ts
Change: src/app2/death.ts, test/app2/death.test.ts
Do:     1. Write the test "death: owner reported cases name the right cause" from answer 5 and run notes: build each as a world and read the cause from deathView, as the screen does. 2. Adjust thresholds or priority in src/app2/death.ts only. 3. If he reported none, the cases are one per existing cause.
Check:  npm run test:one -- "death: owner reported cases"
Expect: 1 pass, 0 fail
If stuck: His words are vague: ask nothing, pick the nearest cause and note it.

### S022.19  List the problems that are not knobs   [STD] [T1]
Goal:   Complaints that are not a number are listed with the phase that will answer each, and none is lost.
Read:   docs/v2/DECISIONS2.md, docs/v2/PLAN2.md
Change: docs/v2/DECISIONS2.md, test/app2/slice.test.ts
Do:     1. Write the test "slice: open complaints each name a phase" matching S followed by three digits. 2. Add section "Baaki shikayatein" with one line per complaint and its phase. 3. A crash or blocker is fixed now, not listed.
Check:  npm run test:one -- "slice: open complaints each name a phase"
Expect: 1 pass, 0 fail
If stuck: No complaints: write the single line "koi nahi, S099".

### S022.20  Apply the loot pick-up knob   [STD] [T1]
Goal:   The pick-up radius matches the value written for answer 6, starting from 2 metres.
Read:   docs/v2/DECISIONS2.md, src/core2/inventory.ts, src/core2/step.ts
Change: src/core2/inventory.ts, test/core2/slice.test.ts
Do:     1. Write the test "slice: pick-up radius matches the decision" sending a take input through step2 with an item just inside and just outside. 2. Change the one radius constant only if the action line says so. 3. If answer 6 was "theek", assert 2 m and change nothing.
Check:  npm run test:one -- "slice: pick-up radius matches"
Expect: 1 pass, 0 fail
If stuck: A wish for auto-pickup is not a knob: list it.

### S022.21  Prove the bot still wins   [MAX] [T4]
Goal:   After tuning, the bot still wins Chowki 7 on at least 8 of seeds 1 to 10 on Jawan.
Read:   src/core2/scenarios/chowki7.ts, src/core2/bot2.ts, docs/v2/DECISIONS2.md, test/golden2.test.ts
Change: src/core2/bot2.ts, src/core2/scenarios/chowki7.ts, test/golden2.json
Do:     1. Run golden2; re-record with UPDATE_GOLDEN=1 only runs whose numbers were changed on purpose. 2. Run play2 on chowki7 for seeds 1 to 10. 3. Fix a bot weakness in the bot; never reverse an owner decision to help it. 4. Write the result line in specs/S022/evidence.md.
Check:  npm run play2 -- chowki7 1-10
Expect: wins 8/10 or more
If stuck: If his knobs make it unwinnable, report it in the next owner pocket.

### S022.22  Count the scorecard with evidence   [MAX] [T2]
Goal:   The score tool counts at least 60 met criteria, each with a test, picture, clip or owner answer as evidence.
Read:   docs/v2/SCORE.md, docs/v2/SCORECARD.md, tools/score.ts
Change: docs/v2/SCORE.md
Do:     1. Go through criteria of phases 1 to 21 and add one line each only where the evidence exists. 2. Name the test, or the capture file, for every line. 3. Run the named tests once; remove any line that fails. 4. If under 60, say the number honestly and list what is missing.
Check:  npm run score
Expect: met 60 or more
If stuck: Never add a criterion on a promise; fix the gap or leave it.

### S022.23  Owner says go or no-go   [YOU] [T5]
Goal:   The owner has played the tuned build once and written haan or nahi, saved under Faisla.
Read:   docs/v2/DECISIONS2.md
Change: docs/v2/DECISIONS2.md
Do:     1. Run npm run build, then say: "Nayi out/sherdil-2.html ek baar khelo. Tumhare jawab se jo badla hai, wo DECISIONS2 me likha hai." 2. Say: "Ab sirf ek shabd likho: haan, ya nahi. Haan matlab isi disha me aage banega." 3. Say: "Nahi ho to sabse pehle jo teen cheezein badalni hain, ek-ek line me likho." 4. Write "Faisla: haan" or "Faisla: nahi" with his lines in docs/v2/DECISIONS2.md.
Check:  YOU: the owner has written haan or nahi, with his fix lines if nahi
Expect: Faisla line written
If stuck: Silence is not haan; wait.

### S022.24  Lock the next phase behind his yes   [MAX] [T1]
Goal:   The next-pocket tool offers no pocket of S023 or later unless the decisions file says Faisla: haan.
Read:   tools/next-pocket.ts, docs/v2/DECISIONS2.md
Change: tools/next-pocket.ts, test/app/next-pocket.test.ts, docs/v2/DECISIONS2.md
Do:     1. Write the test "next-pocket: S023 waits for Faisla haan" with haan, nahi and missing cases. 2. On nahi, add section "Fix list" from his lines, each with its check; these are done before anything else. 3. Make tools/next-pocket.ts read the Faisla line and print why it stops.
Check:  npm run test:one -- "next-pocket: S023 waits for Faisla haan"
Expect: 1 pass, 0 fail
If stuck: S001 to S022 must still be offered as before.

### S022.25  Phase gate: Tukde ka darwaza   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S022/spec.md, specs/S022/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S022/tasks.md, docs/v2/SCORE.md, specs/S022/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
