Converged 2026-12-22

# P022 Mission brief: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P022.01 [ASTRA] [T0] Move the map drawing into render
- [x] P022.02 [ASTRA] [T1] Make the book tool use it
- [x] P022.03 [SOL] [T1] Fit the plan into 500 by 560
- [x] P022.04 [ASTRA] [T1] Cache each plan on its own canvas
- [x] P022.05 [SOL] [T1] Name the three star goals by kind (repaired)
- [x] P022.06 [SOL] [T1] Add the brief strings in three languages
- [x] P022.07 [SOL] [T1] Turn star goals into text
- [x] P022.08 [ASTRA] [T1] Export which star goals a run met
- [x] P022.09 [ASTRA] [T1] Remember earned marks in the save
- [x] P022.10 [ASTRA] [T1] Record earned marks after a run
- [x] P022.11 [SOL] [T1] Call the recorder at mission end
- [x] P022.26 [ASTRA] [T1] Check legacy save fixtures and the optional marks record
- [x] P022.27 [SOL] [T1] Mirror the six goal and reward labels
- [x] P022.12 [SOL] [T1] Build the reward line
- [x] P022.13 [SOL] [T1] Build the best result line
- [x] P022.14 [SOL] [T1] Create the brief screen controller
- [x] P022.15 [SOL] [T1] Draw the map plan panel
- [x] P022.16 [SOL] [T1] Draw star goals with ticks
- [x] P022.17 [SOL] [T1] Draw reward and best lines
- [x] P022.18 [SOL] [T1] Connect play and back buttons
- [x] P022.19 [SOL] [T5] Wire the brief into the app
- [x] P022.20 [ASTRA] [T5] Check the plan appears in one frame
- [x] P022.21 [SOL] [T1] Test star text for every mission kind
- [x] P022.22 [SOL] [T5] Check text fit in three languages
- [x] P022.23 [SOL] [T5] Check the map plan by eye
- [x] P022.28 [SOL] [T5] Preserve access to hazards and field guide
- [x] P022.24 [SOL] [T2] Run all brief tests together
- [x] P022.25 [SOL] [T2] Phase gate: mission brief

### P022.01  Move the map drawing into render   [ASTRA] [T0]
Goal:   src/render/plan.ts exports drawPlan, holding the map drawing moved from mapPlan.
Read:   tools/shots.ts
Change: src/render/plan.ts
Do:     1. Copy the body of mapPlan from tools/shots.ts into drawPlan(ctx, mission, box, labels) in the new file. 2. Keep obstacles, boxes, placed enemies, gun arcs, goal marks and the start soldier. 3. Draw grid numbers only when labels is true. 4. Keep file writing and canvas creation out of this function.
Check:  npm run typecheck
Expect: exit code 0 with no type errors.
If stuck: Tall maps are cut into columns; keep that, reading from the bottom left to the top right.

### P022.02  Make the book tool use it   [ASTRA] [T1]
Goal:   The book tool draws its twenty map pictures through drawPlan.
Read:   tools/shots.ts, src/render/plan.ts
Change: tools/shots.ts
Do:     1. Replace the drawing inside mapPlan with a call to drawPlan with labels true. 2. Keep the canvas size maths and the output file names unchanged. 3. Remove imports that are no longer used. 4. Run the maps mode and open the plans for missions 2 and 10.
Check:  node tools/shots.ts maps
Expect: It prints maps done and writes twenty map pictures under out/fig.
If stuck: Run the type check too; unused imports fail it even though the tool itself still runs.

### P022.03  Fit the plan into 500 by 560   [SOL] [T1]
Goal:   A pure function gives the scale, columns and offset that centre any map inside the plan panel.
Read:   src/render/plan.ts
Change: src/render/plan.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: plan fits 500 by 560 for every mission". 2. Add planFit(size, boxW, boxH) returning columns, scale, column size, gap and left-top offset. 3. Use it inside drawPlan so tool and game share one calculation. 4. Assert all twenty maps stay inside the box.
Check:  npm run test:one -- "brief: plan fits"
Expect: 1 pass, 0 fail
If stuck: Very tall maps need several columns, and the gaps between columns count towards the width.

### P022.04  Cache each plan on its own canvas   [ASTRA] [T1]
Goal:   Asking for the same mission plan twice draws it only once.
Read:   src/render/plan.ts
Change: src/render/plan.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: plan cache draws once" with a fake canvas maker. 2. Add planCache(makeCanvas) returning get(mission), remembering one canvas per mission id. 3. Give it a real maker that creates a 500 by 560 offscreen canvas. 4. Call drawPlan with labels false inside get.
Check:  npm run test:one -- "brief: plan cache draws"
Expect: 1 pass, 0 fail
If stuck: Take the maker as an argument so the test runs in node, where there is no document.

### P022.05  Name the three star goals by kind   [SOL] [T1]
Goal:   A pure function returns the three star goals of any mission with their kind and target number.
Read:   src/core/sim.ts, src/core/data/missions.ts
Change: src/app/brief.ts, test/app/brief.test.ts, src/app/briefing.ts
Do:     1. Write the test "brief: star goals by mission kind". 2. Add starGoals(m) returning win, then kills or time, then health. 3. Use par kills for survive and hold missions, otherwise par seconds; health uses par hpLoss. 4. Test mission 1, mission 3 and one hold mission.
Check:  npm run test:one -- "brief: star goals by"
Expect: 1 pass, 0 fail
If stuck: Copy the rule from stars in src/core/sim.ts exactly; hold counts as a fixed clock too.

### P022.06  Add the brief strings in three languages   [SOL] [T1]
Goal:   The three star goal lines and the best result labels exist in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: strings exist in three languages". 2. Add keys brief.star.kills, brief.star.time, brief.star.hp, brief.best.time, brief.best.kills and brief.earned. 3. Write short lines that read well with a number placed after them. 4. Assert every key has three non-empty entries.
Check:  npm run test:one -- "brief: strings exist"
Expect: 1 pass, 0 fail
If stuck: No word order that needs the number in the middle; the number is always added at the end.

### P022.07  Turn star goals into text   [SOL] [T1]
Goal:   Each of the three star goals becomes one readable line with its number.
Read:   src/app/brief.ts, src/app/format.ts
Change: src/app/brief.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: star goal text for kills and time": also check the health line with its number. 2. Add goalText(goal, t) using star.win and the brief.star keys. 3. Show time as m:ss with clockText from src/app/format.ts. 4. Check a survive mission and a deliver mission in English.
Check:  npm run test:one -- "brief: star goal text"
Expect: 1 pass, 0 fail
If stuck: A par of 180 seconds must read 3:00, not 180 or 3:0.

### P022.08  Export which star goals a run met   [ASTRA] [T1]
Goal:   The rules expose which star marks a run met, and the star count equals the number of marks.
Read:   src/core/sim.ts
Change: src/core/sim.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: star marks match the star count": every mix of quick and healthy, plus a lost world. 2. Export starMarks(w) returning win, quick and healthy as booleans. 3. Make stars return the number of true marks, with no other change.
Check:  npm run test:one -- "brief: star marks match"
Expect: 1 pass, 0 fail
If stuck: All three marks must be false for a run that is not won; the phase gate replays the golden file.

### P022.09  Remember earned marks in the save   [ASTRA] [T1]
Goal:   The save keeps which star goals were ever earned per mission, and old saves still load.
Read:   src/app/save.ts, docs/SAVE_FORMAT.md
Change: src/app/save.ts, docs/SAVE_FORMAT.md, test/app/brief.test.ts
Do:     1. Write the test "brief: old save loads with empty marks": good marks survive, broken ones drop, SAVE_FORMAT.md mentions marks. 2. Add marks: per mission id, a record of quick and healthy booleans. 3. Make newSave and validate give an empty record when it is missing or broken. 4. Document the field in docs/SAVE_FORMAT.md.
Check:  npm run test:one -- "brief: old save loads"
Expect: 1 pass, 0 fail
If stuck: Adding a field is not a new save version; repair it in validate and keep v at 1.

### P022.10  Record earned marks after a run   [ASTRA] [T1]
Goal:   A pure function returns a new save with earned marks added for a won mission.
Read:   src/app/save.ts, src/core/types.ts
Change: src/app/save.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: marks are never forgotten". 2. Add recordMarks(save, mission, marks) beside recordStars in the save module. 3. Only a won mark set counts, and a mark once true stays true. 4. Return the same save when nothing changes.
Check:  npm run test:one -- "brief: marks are never"
Expect: 1 pass, 0 fail
If stuck: Best time and kills are already recorded by finishMission, so do not record them again.

### P022.11  Call the recorder at mission end   [SOL] [T1]
Goal:   main.ts records the earned star marks where a mission ends, before the save is flushed.
Read:   src/web/main.ts, src/app/save.ts, test/app/brief.test.ts
Change: src/web/main.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: app records marks": main.ts calls starMarks and recordMarks before the end-of-mission flush. 2. Find where src/web/main.ts calls finishMission for an ended world. 3. Call starMarks and recordMarks there, before the save is flushed. 4. Leave finishMission and its arguments as they are.
Check:  npm run test:one -- "brief: app records marks"
Expect: 1 pass, 0 fail
If stuck: Writing during play is forbidden; write only at the single place where the run ends.

### P022.12  Build the reward line   [SOL] [T1]
Goal:   A pure function returns the reward text, or the already earned line once the mission has been won.
Read:   src/app/brief.ts, src/core/data/missions.ts, src/core/data/strings.ts
Change: src/app/brief.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: reward or already earned": each reward kind, mission 9 with two saathi, and a mission with a star. 2. Add rewardLine(m, stars, t) switching on the reward kind. 3. Use card keys for weapon, passive and saathi, menu.endless for mode, reward.coins for coins. 4. Return brief.earned when the mission has a star.
Check:  npm run test:one -- "brief: reward or already"
Expect: 1 pass, 0 fail
If stuck: A saathi reward can hold two kinds, as in mission 9, so join both names.

### P022.13  Build the best result line   [SOL] [T1]
Goal:   A pure function shows best kills for fixed-clock missions, best time otherwise, and nothing before a win.
Read:   src/app/brief.ts
Change: src/app/brief.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: best time or kills by kind": both kinds, and no best entry gives null. 2. Add bestLine(m, save, t) returning a string or null. 3. Use the same fixed-clock rule as starGoals, not a second list of kinds. 4. Format time as m:ss.
Check:  npm run test:one -- "brief: best time or"
Expect: 1 pass, 0 fail
If stuck: Return null when there is no best entry, and draw nothing rather than a zero.

### P022.14  Create the brief screen controller   [SOL] [T1]
Goal:   Entering the brief with a mission id shows that mission name and brief text.
Read:   src/app/router.ts, src/app/brief.ts, design/screens.json
Change: src/app/brief.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: controller fills name and text": entering mission 2 gives the m2.name and m2.brief lines. 2. Add the brief controller using the Controller type in src/app/router.ts. 3. On enter, get the chosen mission id from a passed-in function and read the save once. 4. Fill the name and brief elements from keys mN.name and mN.brief.
Check:  npm run test:one -- "brief: controller fills name"
Expect: 1 pass, 0 fail
If stuck: Keys use the mission number, so build them from the id and never from the English name.

### P022.15  Draw the map plan panel   [SOL] [T1]
Goal:   The brief shows the cached map plan inside its 500 by 560 panel.
Read:   src/app/brief.ts, src/render/plan.ts, design/screens.json
Change: src/app/brief.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: plan drawn in panel": a fake context gets drawImage at 110, 130 from a fake cache. 2. Make one plan cache for the whole app, not one per visit. 3. On draw, copy the cached canvas to x 110, y 130. 4. Draw a thin dark border around the panel.
Check:  npm run test:one -- "brief: plan drawn in panel"
Expect: 1 pass, 0 fail
If stuck: Call get on every frame if you like, but never call drawPlan from the screen code.

### P022.16  Draw star goals with ticks   [SOL] [T1]
Goal:   Three goal lines are drawn, each ticked only when that goal was earned before.
Read:   src/app/brief.ts, design/screens.json
Change: src/app/brief.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: ticks follow stars and marks". 2. Add ticks(save, id): win from stars above zero, quick and healthy from marks. 3. Draw three rows inside the star panel with a drawn tick or empty box. 4. Test one, two and three earned.
Check:  npm run test:one -- "brief: ticks follow"
Expect: 1 pass, 0 fail
If stuck: Do not guess ticks from the star count; two stars do not say which goal was missed.

### P022.17  Draw reward and best lines   [SOL] [T1]
Goal:   The reward panel shows the reward line and, after a win, the best result beside it.
Read:   src/app/brief.ts, design/screens.json
Change: src/app/brief.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: reward panel lines": one line before a win, two after, inside the 640 by 70 box. 2. Draw rewardLine centred in the reward panel. 3. When bestLine is not null, draw it on a second smaller line in the same panel.
Check:  npm run test:one -- "brief: reward panel lines"
Expect: 1 pass, 0 fail
If stuck: The panel is only 70 tall, so use two small lines rather than one very long one.

### P022.18  Connect play and back buttons   [SOL] [T1]
Goal:   The play button gives a start action for this mission, and back button and key give back.
Read:   src/app/brief.ts, src/app/router.ts
Change: src/app/brief.ts, test/app/brief.test.ts
Do:     1. Write the test "brief: play and back give actions". 2. Add the action kinds start (mission id) and back. 3. Map the two buttons and the back key to them. 4. Keep the function pure so the test needs no canvas.
Check:  npm run test:one -- "brief: play and back"
Expect: 1 pass, 0 fail
If stuck: The back key must do exactly what the back button does.

### P022.19  Wire the brief into the app   [SOL] [T5]
Goal:   Tapping a tile shows the real brief, and the temporary direct start is gone.
Read:   src/web/main.ts, src/app/brief.ts
Change: src/web/main.ts
Do:     1. Register the brief controller with the screen stack. 2. Remove the placeholder from phase 21 that started the mission at once. 3. On start, create the world exactly as the app already does. 4. On back, pop to the mission list.
Check:  LOOK: after npm run build tap tile 1: name, map, three goals, reward, Play and back show; back returns to the list; Play starts mission 1.
Expect: all parts show and both buttons work
If stuck: Pop the brief before starting, or back from the result screen may return to an old brief.

### P022.20  Check the plan appears in one frame   [ASTRA] [T5]
Goal:   Opening any brief draws its plan without a visible pause, and the second visit does no drawing work.
Read:   src/render/plan.ts, src/app/brief.ts
Change: src/app/brief.ts
Do:     1. Time the first get call with performance.now in dev only and log the milliseconds. 2. With ?dev=1 import a save with stars on missions 1 to 8, then open briefs 2 and 9. 3. If a first draw takes over 33 ms, warm the cache on enter before the fade ends. 4. Keep the log behind the dev flag.
Check:  LOOK: browser console while opening briefs 2 and 9 twice; first time under 33 ms, second time under 1 ms.
Expect: Logged times below those limits on a desktop browser.
If stuck: Missions 2 and 9 have the tallest maps, so they are the slowest.

### P022.21  Test star text for every mission kind   [SOL] [T1]
Goal:   One test walks all twenty missions and checks each star line has the right label and a number.
Read:   src/app/brief.ts
Change: test/app/brief.test.ts
Do:     1. Write the test "brief: every mission has three clear goals". 2. Loop over MISSIONS and call starGoals and goalText in all three languages. 3. Assert kills wording for survive and hold, time wording for the rest. 4. Assert no line contains undefined or a raw key.
Check:  npm run test:one -- "brief: every mission has"
Expect: 1 pass, 0 fail
If stuck: A missing string shows the key itself, so check that no line starts with brief.

### P022.22  Check text fit in three languages   [SOL] [T5]
Goal:   Name, brief text and all panels stay inside their boxes in all three languages.
Read:   src/app/brief.ts, design/screens.json
Change: src/app/brief.ts
Do:     1. With ?dev=1 import a save with stars on missions 1 to 15. 2. Open the briefs for missions 1, 6 and 16 in each language. 3. Lower a font size in the brief drawing only where text crosses its box. 4. Do not edit the strings or move the design boxes.
Check:  LOOK: out/sher-choti.html, briefs 1, 6 and 16 in all three languages; no text leaves its box.
Expect: Every line readable and inside its panel.
If stuck: Change the language on the title screen, then return to the brief.

### P022.23  Check the map plan by eye   [SOL] [T5]
Goal:   The in-game plan matches the book picture for a climb, a hold and a boss mission.
Read:   src/render/plan.ts
Change: src/render/plan.ts
Do:     1. Run node tools/shots.ts maps and open out/fig plans for missions 9, 6 and 10. 2. With ?dev=1 import stars on missions 1 to 9, then open the same briefs. 3. Fix only missing or clipped marks in drawPlan. 4. Run the maps tool again if you changed it.
Check:  LOOK: briefs 9, 6 and 10 beside out/fig/map_m9, map_m6 and map_m10; same marks in the same places.
Expect: Summit line, bridge zone and bunkers all appear in both.
If stuck: The game plan is much smaller, so thin lines may vanish; widen them in screen pixels.

### P022.24  Run all brief tests together   [SOL] [T2]
Goal:   All brief tests and rule tests pass.
Read:   test/app/brief.test.ts
Change: test/app/brief.test.ts
Do:     1. Read the brief tests and remove duplicate assertions. 2. Keep every test name that starts with brief:. 3. Run the check and report the real output.
Check:  npm test
Expect: 0 fail, with the brief tests among those run
If stuck: npm test already includes test/app, so one run covers the brief tests.

### P022.25  Phase gate: mission brief   [SOL] [T2]
Goal:   Every success line of the mission brief spec points at real code or a real test, and the phase is marked Converged.
Read:   specs/P022/spec.md, specs/P022/tasks.md
Change: specs/P022/tasks.md
Do:     1. Walk the success list in the spec and point at the code or test that meets each line. 2. Append every missing piece as a new numbered line at the end of the tasks file. 3. When nothing is missing, write Converged and the date at the top of the tasks file. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier lines in the tasks file; only append new ones below the last pocket.

### P022.26  Check legacy save fixtures and the optional marks record   [ASTRA] [T1]
Goal:   Existing v1 fixtures still represent saves from before goal tracking.
Read:   test/app/save.test.ts, src/app/save.ts
Change: test/app/save.test.ts
Do:     Require an empty marks object on new and upgraded profiles while keeping old on-disk records valid. Leave the old fixtures unchanged.
Check:  node --test test/app/save.test.ts test/app/storage.test.ts test/app/brief.test.ts
Expect: zero failures
If stuck: Missing marks must not fabricate achievements or invalidate older stars.

### P022.27  Mirror the six goal and reward labels   [SOL] [T1]
Goal:   The exported game design includes each translated briefing label.
Read:   src/core/data/strings.ts, design/data.json
Change: design/data.json
Do:     Export the new goals, bests and earned-reward keys.
Check:  node --input-type=module -e "import {STRINGS} from './src/core/data/strings.ts';import assert from 'node:assert/strict';import data from './design/data.json' with {type:'json'};assert.deepEqual(STRINGS,data.strings);"
Expect: all labels match
If stuck: Keep the original keys and punctuation.

### P022.28  Preserve access to hazards and field guide   [SOL] [T5]
Goal:   The campaign briefing preserves access to the hazard sheet and illustrated lessons.
Read:   design/screens.json, src/app/brief.ts, src/web/main.ts
Change: design/screens.json, src/app/brief.ts, src/web/main.ts
Do:     Place the hazard shortcut between Back and Play and accept the i key for it.
Check:  LOOK: in Chromium open the details for mission 6, open the guide and return to the list, then use the keyboard and play.
Expect: The selected bridge, its hazards and the guide are accessible. Play still starts mission 6.
If stuck: Keep one shared source of lesson and hazard text.

## Phase evidence

- The 17 tests in test/app/brief.test.ts include every map, every goal type, localized strings, tick history, rewards, best results and actions. The complete suite passed 576 tests. The title and story text fit in phone views for missions 1, 6 and 16 in all three languages.
- All 20 printed map outputs were identical before and after extraction. The summit in 9, bridge boundary in 6 and bunker positions and firing arcs in 10 matched in Chromium.
- Cold plan lookups in a desktop Chromium build took 3.7 ms for 2 and 9.2 ms for 9. Cached lookups read 0 ms at browser timer resolution. This measures the plan lookup, not device frame time.
- src/app/save.ts records marks per goal across wins, independently of the best star count. Old saves show a win where known and leave unrecorded bonuses blank.
- Chromium returned from 1 to the list and started 1 from Play. Both touch and the i key reached mission 6 hazards. The guide returned to the same mission and Start launched the bridge defence.
