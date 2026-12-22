Converged 2026-12-22

# P028 Tutorial prompts: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P028.01 [SOL] [T1] Create the prompt engine shell
- [x] P028.02 [SOL] [T1] Show each prompt only once
- [x] P028.03 [SOL] [T1] Show one prompt at a time
- [x] P028.04 [SOL] [T1] Remove timed prompts after their time
- [x] P028.05 [SOL] [T1] Remove a prompt when the player acts
- [x] P028.06 [SOL] [T1] Record shown prompts as seen
- [x] P028.07 [SOL] [T1] Trigger the move line
- [x] P028.08 [SOL] [T1] Trigger the josh line
- [x] P028.09 [SOL] [T1] Trigger the cover line
- [x] P028.10 [SOL] [T1] Trigger the red warning line
- [x] P028.11 [SOL] [T1] Add the first four enemy lines (repaired)
- [x] P028.12 [SOL] [T1] Add the other four enemy lines (repaired)
- [x] P028.13 [SOL] [T1] Trigger first-sight enemy lines
- [x] P028.14 [SOL] [T1] Queue two new kinds in turn
- [x] P028.15 [SOL] [T1] Point at the first cards
- [x] P028.16 [SOL] [T1] Draw the prompt panel
- [x] P028.17 [SOL] [T1] Draw the first cards arrow
- [x] P028.18 [SOL] [T5] Run the prompts during play (repaired)
- [x] P028.19 [SOL] [T1] Keep seen prompts after a mission
- [x] P028.20 [SOL] [T1] Slow time for the first warning
- [x] P028.21 [SOL] [T1] Apply the time scale in the loop
- [x] P028.22 [SOL] [T1] Check the four lines in three languages (repaired)
- [x] P028.23 [SOL] [T2] Fit every prompt inside the panel
- [x] P028.26 [SOL] [T1] Keep the design dictionary aligned with the guidance
- [x] P028.27 [SOL] [T1] Check slow motion at the exact tick boundary
- [x] P028.24 [SOL] [T5] Play the first mission as a newcomer
- [x] P028.25 [SOL] [T2] Phase gate: converge phase 28

### P028.01  Create the prompt engine shell   [SOL] [T1]
Goal:   A pure step function takes prompt state and a world and returns the new state.
Read:   src/core/types.ts, src/app/save.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: nothing shows when no trigger is true". 2. Add PromptId and TutState with the active prompt, its age and the seen list. 3. Add tutStart(seen) and tutStep(state, world, moved, dt) with no screen or storage access. 4. Build the test world with createWorld.
Check:  npm run test:one -- "tutorial: nothing shows"
Expect: 1 pass, 0 fail.
If stuck: If zero tests run, the test:one script does not include test/app; stop and report it.

### P028.02  Show each prompt only once   [SOL] [T1]
Goal:   A prompt whose id is already seen never appears again.
Read:   src/app/tutorial.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: a seen prompt never shows again". 2. Add a triggers table of id and a when function of the world. 3. Skip any entry whose id is in seen. 4. Test with one fake trigger passed in as an argument.
Check:  npm run test:one -- "tutorial: a seen prompt"
Expect: 1 pass, 0 fail.
If stuck: Keep the table replaceable in tests, or each test depends on all real triggers.

### P028.03  Show one prompt at a time   [SOL] [T1]
Goal:   When two triggers are true, only the first in the table shows.
Read:   src/app/tutorial.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: only one prompt shows at a time". 2. While a prompt is active, do not start another. 3. After it ends, the next true trigger may start on a later step. 4. Order in the table is the priority, with red first.
Check:  npm run test:one -- "tutorial: only one"
Expect: 1 pass, 0 fail.
If stuck: Do not mark the waiting prompt as seen before it actually shows.

### P028.04  Remove timed prompts after their time   [SOL] [T1]
Goal:   Each prompt leaves on its own after its set number of seconds.
Read:   src/app/tutorial.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: a timed prompt leaves after its time". 2. Give each table entry a seconds value. 3. Add dt to the age on every step and clear the active prompt when age passes it. 4. Do not age while the world status is not playing.
Check:  npm run test:one -- "tutorial: a timed prompt"
Expect: 1 pass, 0 fail.
If stuck: A paused game or open cards must not use up the reading time.

### P028.05  Remove a prompt when the player acts   [SOL] [T1]
Goal:   A prompt leaves early once the player has done what it asks.
Read:   src/app/tutorial.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: a done action removes its prompt". 2. Give each entry an optional done function of world, start values and moved seconds. 3. Store kills, josh collected and moved seconds when the prompt starts. 4. Clear the prompt as soon as done is true.
Check:  npm run test:one -- "tutorial: a done action"
Expect: 1 pass, 0 fail.
If stuck: Compare against the values stored at the start, not against zero.

### P028.06  Record shown prompts as seen   [SOL] [T1]
Goal:   Every prompt that appears is added to the seen list exactly once.
Read:   src/app/tutorial.ts, src/app/save.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: shown ids are added to seen". 2. Append the id to state.seen when the prompt starts. 3. Add tutSeen(state, save) returning a new save with the merged seen list. 4. Assert no id appears twice.
Check:  npm run test:one -- "tutorial: shown ids"
Expect: 1 pass, 0 fail.
If stuck: This function only returns a save; it must not write to storage.

### P028.07  Trigger the move line   [SOL] [T1]
Goal:   The move line appears at the start of the first mission.
Read:   src/app/tutorial.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: move prompt starts on mission one". 2. Add tut.move for mission 1 once the tick is above 0. 3. Mark it done after 1 second of stick movement. 4. Give it 8 seconds at most.
Check:  npm run test:one -- "tutorial: move prompt"
Expect: 1 pass, 0 fail.
If stuck: Pass moved in as true or false from the caller; the engine must not read the stick itself.

### P028.08  Trigger the josh line   [SOL] [T1]
Goal:   The josh line appears when the first orange drop is near.
Read:   src/app/tutorial.ts, src/core/types.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: josh prompt waits for a near drop". 2. Add tut.josh when a pickup of kind josh is within 220 px of the soldier. 3. Mark it done when stats.joshCollected rises above its start value. 4. Give it 6 seconds at most.
Check:  npm run test:one -- "tutorial: josh prompt"
Expect: 1 pass, 0 fail.
If stuck: On march missions josh arrives at once with no drop, so the line simply waits for a later mission.

### P028.09  Trigger the cover line   [SOL] [T1]
Goal:   The cover line appears when enemies are shooting and a rock is close.
Read:   src/app/tutorial.ts, src/core/types.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: cover prompt needs fire and a rock". 2. Add tut.cover when an enemy shot or aim line exists and a rock is within 250 px. 3. Test each condition alone to show nothing happens. 4. Give it 6 seconds.
Check:  npm run test:one -- "tutorial: cover prompt"
Expect: 1 pass, 0 fail.
If stuck: Shots from our own side are also in the shots list, so check side equals them.

### P028.10  Trigger the red warning line   [SOL] [T1]
Goal:   The red line appears with the first red circle or red aim line.
Read:   src/app/tutorial.ts, src/core/types.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: red prompt starts at first warning". 2. Add tut.red when a blast with side them exists or any enemy has aimAt set. 3. Put it first in the table so it beats the other lines. 4. Let it replace an active non-red prompt.
Check:  npm run test:one -- "tutorial: red prompt"
Expect: 1 pass, 0 fail.
If stuck: A replaced prompt counts as seen, so do not add it back.

### P028.11  Add the first four enemy lines   [SOL] [T1]
Goal:   Four enemy kinds have a first-sight line in three languages.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, test/app/tutorial-words.test.ts
Do:     1. Write the test "tutorial: the first four enemy lines have three languages". 2. Add foe.sipahi saying walk away and let the gun work, foe.tez saying keep moving. 3. Add foe.bhaari saying lead him away from the crowd, foe.bunker saying attack from behind. 4. Keep each under 60 characters.
Check:  npm run test:one -- "tutorial: the first four"
Expect: 1 pass, 0 fail.
If stuck: Use the enemy names already in the enemy strings and no real names.

### P028.12  Add the other four enemy lines   [SOL] [T1]
Goal:   All eight enemy kinds have a first-sight line in three languages.
Read:   src/core/data/strings.ts, src/core/data/enemies.ts
Change: src/core/data/strings.ts, test/app/tutorial-words.test.ts
Do:     1. Write the test "tutorial: every enemy kind has a counter line". 2. Add foe.sniper saying step off the red line, foe.top saying leave the circle. 3. Add foe.drone saying shoot it early or step away, foe.boss saying bunkers first. 4. Loop over ENEMY_KINDS in the test.
Check:  npm run test:one -- "tutorial: every enemy kind"
Expect: 1 pass, 0 fail.
If stuck: Loop over the kinds so a new enemy without a line fails the test.

### P028.13  Trigger first-sight enemy lines   [SOL] [T1]
Goal:   A new enemy kind near the soldier shows its counter line.
Read:   src/app/tutorial.ts, src/core/types.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: a new enemy kind in view shows its line". 2. Add one foe entry per kind, true when that kind is within 420 px. 3. Give each 4 seconds. 4. Place foe entries after the four tut lines in the table.
Check:  npm run test:one -- "tutorial: a new enemy"
Expect: 1 pass, 0 fail.
If stuck: At night the player cannot see far, so use the smaller of 420 and vision(world).

### P028.14  Queue two new kinds in turn   [SOL] [T1]
Goal:   Two kinds arriving together show their lines one after another.
Read:   src/app/tutorial.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: two new kinds show one after another". 2. Add a 2 second gap after any prompt ends before the next starts. 3. Let tut.red ignore the gap. 4. Assert both ids end up in seen.
Check:  npm run test:one -- "tutorial: two new kinds"
Expect: 1 pass, 0 fail.
If stuck: A kind that died before its turn may wait for the next one of that kind.

### P028.15  Point at the first cards   [SOL] [T1]
Goal:   An arrow shows on the very first level-up cards only.
Read:   src/app/tutorial.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: arrow shows on the first cards only". 2. Add the id cards, true when world status is choosing. 3. Keep it while choosing and remove it after the pick. 4. This entry may start even while another prompt is active.
Check:  npm run test:one -- "tutorial: arrow shows"
Expect: 1 pass, 0 fail.
If stuck: The timed removal from pocket 4 must not age or end the arrow.

### P028.16  Draw the prompt panel   [SOL] [T1]
Goal:   drawPrompt writes the current line in a hud panel that ends above the radio line.
Read:   src/render/draw.ts, design/screens.json
Change: src/render/tutorial.ts, design/screens.json, test/app/tutorialDraw.test.ts
Do:     1. Write the test "prompt draw: writes the line" with a fake context, a Proxy that records calls. 2. Assert the text reaches fillText and the new hud panel ends above y 1090. 3. Add a panel to the hud list at x 60, y 970, width 600, height 100, content tutorial prompt. 4. Add drawPrompt(ctx, box, text) with a dark backing and wrapped text for two lines.
Check:  npm run test:one -- "prompt draw: writes"
Expect: 1 pass, 0 fail.
If stuck: The fake measureText must return a width, and the hud loader must still accept the list.

### P028.17  Draw the first cards arrow   [SOL] [T1]
Goal:   drawArrow draws a bouncing arrow left of the middle card, outside all three cards.
Read:   design/screens.json, src/render/tutorial.ts
Change: src/render/tutorial.ts, test/app/tutorialDraw.test.ts
Do:     1. Write the test "arrow draw: stays outside the cards" with a fake context that records moveTo and lineTo. 2. Assert every x is below 60, y is inside 620 to 810, and two times differ. 3. Add drawArrow(ctx, box, time) using screen coordinates, pointing right at the box from its left. 4. Bounce it up to 10 px with the time argument, never past x 60.
Check:  npm run test:one -- "arrow draw: stays"
Expect: 1 pass, 0 fail.
If stuck: Cards start at x 60, so the arrow has only the 60 px margin and must not use translate.

### P028.18  Run the prompts during play   [SOL] [T5]
Goal:   Mission 1 on a new save shows the move line, which leaves once the soldier has moved.
Read:   src/web/main.ts, src/app/tutorial.ts, src/render/tutorial.ts
Change: src/web/main.ts, test/app/tutorial.test.ts
Do:     1. Create the tutorial state from save.seen when a mission starts. 2. Call tutStep once per tick with whether the stick moved. 3. Draw the panel or arrow after the HUD, using the string for the prompt id.
Check:  LOOK: npm run build, open in a private window, start mission 1; the thumb line shows, leaves after moving, and an arrow marks the first cards.
Expect: The line appears and leaves, and the arrow shows while the first cards are up.
If stuck: The cards pause the world, so call tutStep on the frame even when no tick runs, or the arrow never appears over the cards.

### P028.19  Keep seen prompts after a mission   [SOL] [T1]
Goal:   main.ts merges seen lines into the save at mission end, on restart and on leave.
Read:   src/web/main.ts, src/app/tutorial.ts, src/app/save.ts
Change: src/web/main.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: main keeps seen lines" reading src/web/main.ts and counting tutSeen( at least three times. 2. At mission end apply tutSeen to the save returned by endMission, before the write. 3. Call tutSeen and write on restart and on leave mission from pause. 4. Never write during play, because saving in a fight can stutter.
Check:  npm run test:one -- "tutorial: main keeps"
Expect: 1 pass, 0 fail.
If stuck: Merge into the save that endMission returns, or one write erases the other.

### P028.20  Slow time for the first warning   [SOL] [T1]
Goal:   A pure function gives half speed for one second at the first red warning.
Read:   src/app/tutorial.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: first red warning halves time for one second". 2. Add timeScale(state) returning 0.5 while tut.red is under 1 second old, else 1. 3. Use real seconds for the age, not slowed seconds. 4. Assert a seen tut.red gives 1.
Check:  npm run test:one -- "tutorial: first red warning"
Expect: 1 pass, 0 fail.
If stuck: If age counts slowed ticks, the slow part lasts two seconds instead of one.

### P028.21  Apply the time scale in the loop   [SOL] [T1]
Goal:   The loop runs half as many ticks at scale 0.5, and main.ts passes timeScale to it.
Read:   src/app/loop.ts, src/web/main.ts, src/app/tutorial.ts
Change: src/app/loop.ts, src/web/main.ts, test/app/tutorial.test.ts
Do:     1. Write the test "tutorial: half scale gives half the ticks" counting one second of frames. 2. In it also assert the text of src/web/main.ts contains timeScale(. 3. Give loopFrame an optional scale, default 1, that multiplies elapsed time before the bank. 4. Pass timeScale(state) from main.ts, and pass tutStep the unscaled frame time.
Check:  npm run test:one -- "tutorial: half scale"
Expect: 1 pass, 0 fail.
If stuck: The prompt age must use unscaled frame time, so pass dt before scaling to tutStep.

### P028.22  Check the four lines in three languages   [SOL] [T1]
Goal:   A test proves the four tutorial lines exist in all three languages.
Read:   src/core/data/strings.ts, src/app/tutorial.ts
Change: test/app/tutorial-words.test.ts
Do:     1. Write the test "tutorial: the four lines have three languages". 2. Check tut.move, tut.josh, tut.cover and tut.red in STRINGS. 3. Also check every PromptId except cards maps to a key that exists. 4. Assert no entry is empty.
Check:  npm run test:one -- "tutorial: the four lines"
Expect: 1 pass, 0 fail.
If stuck: Missing keys show as the key itself, so test the table and not the tr function.

### P028.23  Fit every prompt inside the panel   [SOL] [T2]
Goal:   The text fit tool reports no prompt line overflowing the panel.
Read:   tools/text-fit.ts, design/screens.json, src/core/data/strings.ts
Change: tools/text-fit.ts, src/core/data/strings.ts
Do:     1. Add all tut and foe keys as contents of the new prompt panel in the fit tool. 2. Run the tool in all three languages. 3. Shorten any line it reports, keeping the meaning. 4. Keep the panel size unchanged.
Check:  node tools/text-fit.ts
Expect: It reports no overflow for any tut or foe key.
If stuck: The panel allows two lines, so the tool must measure wrapped text and not one long line.

### P028.24  Play the first mission as a newcomer   [SOL] [T5]
Goal:   The address option ?dev=1&fresh=1 starts from a new save, and shown lines stay away after a restart.
Read:   src/web/main.ts
Change: src/web/main.ts
Do:     1. Add a dev address option ?dev=1&fresh=1 that starts from a new save. 2. Play mission 1 until the cards appear and note which lines showed. 3. Restart and confirm the same lines do not return. 4. Report any line that covered the soldier.
Check:  LOOK: build and open out/sher-choti.html?dev=1&fresh=1; after a restart the move and josh lines do not show again.
Expect: Lines show once on the first run and are absent on the restart.
If stuck: Without ?dev=1&fresh=1 the old save already holds the ids, which looks like the prompts are broken.

### P028.25  Phase gate: converge phase 28   [SOL] [T2]
Goal:   Every success line of phase 28 points at code or a test, and the phase is marked Converged.
Read:   specs/P028/spec.md, specs/P028/tasks.md
Change: specs/P028/tasks.md
Do:     1. Walk the spec success list and point at the code or test for each line. 2. Append any missing work as new numbered lines at the end of tasks.md. 3. When nothing is missing, write Converged and the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no code or test behind it is missing work, so add a line instead of arguing it passes.

### P028.26  Keep the design dictionary aligned with the guidance   [SOL] [T1]
Goal:   Mirror the updated movement and cover help plus eight new enemy lines.
Read:   design/data.json
Change: design/data.json
Do:     Update only the affected language arrays and compare all runtime keys.
Check:  npm run validate
Expect: The shipped dictionary matches.
If stuck: Keep the same indicators in both game views.

### P028.27  Check slow motion at the exact tick boundary   [SOL] [T1]
Goal:   End the reaction window after fifteen slowed simulation steps.
Read:   src/app/tutorial.ts, test/app/tutorial.test.ts
Change: src/app/tutorial.ts, test/app/tutorial.test.ts
Do:     Advance by consecutive one-fifteenth second intervals with a live warning. Compare with the shared time tolerance.
Check:  npm run test:one -- "tutorial: fifteen slow"
Expect: Ordinary speed resumes on the next step.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- The state tests cover all four instructions, danger preemption and a two-second reading gap. A sighting must be alive and within both 420 pixels and current vision. First encounters appear in type order while the enemies remain visible. Reading time stops at card choice.
- A fresh Chromium profile in Hinglish saw movement, the first Sipahi, orange Josh and the card arrow. The run reached its first upgrade at 2:30 remaining. A restart reached the cards again without replaying those hints. The existing English profile with 245 coins stayed unchanged in both real slots. A separate run checked that no tutorial save changed during combat.
- In WebGL the design box at 970 overlapped the supply arrows. The field now places guidance below the locator and above the helmet. On the overhead camera, it moves above a low player. Neither view covered the soldier in the checked poses. The first hand had only the starting rifle. Its arrow now points to that card when the centre row is empty.
- Tests at 10, 30, 60 and 120 frames per second gave fifteen ticks during the first second of warning and thirty the next. A separate fifteen-step check guards against accumulated rounding extending the slowdown.
- The text fit tool checked 420 captions including 36 tutorial translations with zero overflows. All 709 pre-gate tests passed.
