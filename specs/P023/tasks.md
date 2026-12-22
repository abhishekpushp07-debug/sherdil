Converged 2026-12-22

# P023 The HUD: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P023.01 [SOL] [T5] Move the HUD into its own file
- [x] P023.02 [SOL] [T1] Draw the health bar with low colour (repaired)
- [x] P023.03 [SOL] [T1] Pulse the bar when health is low (repaired)
- [x] P023.04 [SOL] [T1] Draw josh bar and level (repaired)
- [x] P023.05 [SOL] [T1] Show the clock the right way (repaired)
- [x] P023.06 [SOL] [T1] Draw the kill counter (repaired)
- [x] P023.07 [SOL] [T1] Write goal text for survive and deliver (repaired)
- [x] P023.08 [SOL] [T1] Write goal text for destroy and rescue (repaired)
- [x] P023.09 [SOL] [T1] Write goal text for hold, climb, boss (repaired)
- [x] P023.26 [SOL] [T1] Keep the pause and gameplay clocks in sync
- [x] P023.10 [SOL] [T5] Draw the goal line (repaired)
- [x] P023.11 [SOL] [T1] Test clock and goal text on every mission (repaired)
- [x] P023.12 [SOL] [T1] Show power timers (repaired)
- [x] P023.13 [SOL] [T1] Show the radio panel for four seconds (repaired)
- [x] P023.14 [SOL] [T1] Draw weapon slots with levels (repaired)
- [x] P023.15 [SOL] [T5] Draw the pause button (repaired)
- [x] P023.16 [SOL] [T1] Keep pause taps from moving the soldier
- [x] P023.17 [SOL] [T1] Point to off-screen goals (repaired)
- [x] P023.18 [SOL] [T1] Place arrows on the screen edge (repaired)
- [x] P023.19 [SOL] [T1] Draw arrows for goal and boxes (repaired)
- [x] P023.27 [SOL] [T1] Paint common supply and target markers in both views
- [x] P023.20 [SOL] [T1] Show the boss health bar (repaired)
- [x] P023.21 [SOL] [T1] Beat a heart at low health (repaired)
- [x] P023.22 [SOL] [T1] Send every HUD word through i18n
- [x] P023.23 [SOL] [T5] Check nothing sits under the thumb
- [x] P023.28 [SOL] [T1] Separate rescue progress from casualty order
- [x] P023.29 [SOL] [T1] Guide the player toward the remaining shield bunkers
- [x] P023.30 [SOL] [T1] Mirror the new HUD translations
- [x] P023.24 [SOL] [T1] Run all HUD tests together
- [x] P023.25 [SOL] [T2] Phase gate: HUD

### P023.01  Move the HUD into its own file   [SOL] [T5]
Goal:   The HUD is drawn by src/render/hud.ts and the game looks exactly as before.
Read:   src/render/draw.ts
Change: src/render/draw.ts, src/render/hud.ts
Do:     1. Move the hud function from src/render/draw.ts into the new file as drawHud. 2. Keep the same arguments: canvas, world, effects and language function. 3. Call drawHud from drawWorld and import box, text and PAL from draw.ts. 4. Run the type check and build once.
Check:  LOOK: after npm run typecheck and npm run build, start mission 1; health, josh, level, kills, clock, goal and weapons sit where they did.
Expect: the same HUD as before
If stuck: Pure move only; change no number, colour or position in this pocket.

### P023.02  Draw the health bar with low colour   [SOL] [T1]
Goal:   healthView gives the fill, the numbers and a low flag under 30 percent, and the bar uses it.
Read:   src/render/hud.ts
Change: src/render/field-header.ts, src/render/hud.ts, test/app/hud.test.ts
Do:     1. Write the test "hud: health colour changes under 30 percent": 100, 30, 29 and 0 of 100, with their number text. 2. Add healthView(hp, maxHp) returning the fill fraction and a low flag. 3. Use it in drawHud for the bar colour and the numbers. 4. Test 100, 30, 29 and 0 of 100.
Check:  npm run test:one -- "hud: health colour"
Expect: 1 pass, 0 fail
If stuck: Exactly 30 percent is not low, and the fraction must never go below zero.

### P023.03  Pulse the bar when health is low   [SOL] [T1]
Goal:   pulseAlpha is a steady 1 when healthy and swings every 15 ticks when health is low.
Read:   src/render/hud.ts
Change: src/render/field-header.ts, src/render/hud.ts, test/app/hud.test.ts
Do:     1. Write the test "hud: pulse only when low": steady when not low, 0.55 to 1 over 15 ticks when low. 2. Add pulseAlpha(low, tick) returning 1 when not low. 3. When low, swing between 0.55 and 1 with a 15 tick period. 4. Draw a light outline around the bar using that value.
Check:  npm run test:one -- "hud: pulse only"
Expect: 1 pass, 0 fail
If stuck: Drive the pulse from the world tick so it stops when the game is paused.

### P023.04  Draw josh bar and level   [SOL] [T1]
Goal:   joshFraction gives the progress to the next level, capped between 0 and 1.
Read:   src/render/hud.ts, design/screens.json
Change: src/render/field-header.ts, src/render/hud.ts, test/app/hud.test.ts
Do:     1. Write the test "hud: josh bar fraction is capped". 2. Add joshFraction(xp, level) using joshNeed, capped between 0 and 1. 3. Draw bar and level text at the boxes given for hud in design/screens.json. 4. Keep the level word from key hud.level.
Check:  npm run test:one -- "hud: josh bar"
Expect: 1 pass, 0 fail
If stuck: Josh can exceed the need for one tick before the level rises, hence the cap.

### P023.05  Show the clock the right way   [SOL] [T1]
Goal:   hudClock counts down for fixed-clock missions and up for all others, as m:ss.
Read:   src/render/hud.ts
Change: src/render/field-header.ts, src/render/hud.ts, test/app/hud.test.ts
Do:     1. Write the test "hud: clock counts down or up by kind". 2. Add hudClock(objective, seconds) returning m:ss. 3. Count down for survive and hold, never below 0:00; count up otherwise. 4. Test 0, 59.9, 61 and past the limit.
Check:  npm run test:one -- "hud: clock counts"
Expect: 1 pass, 0 fail
If stuck: A countdown should round up, so 0.4 seconds left still reads 0:01.

### P023.06  Draw the kill counter   [SOL] [T1]
Goal:   killsText joins the translated kills word and the number.
Read:   src/render/hud.ts, design/screens.json
Change: src/render/field-header.ts, src/render/hud.ts, test/app/hud.test.ts
Do:     1. Write the test "hud: kills text uses the language". 2. Add killsText(n, t) joining the hud.kills word and the number. 3. Draw it right aligned in the design box given for hud.kills. 4. Test a count of 0 and 1234 in Hinglish and in English.
Check:  npm run test:one -- "hud: kills text"
Expect: 1 pass, 0 fail
If stuck: Right alignment must use the box right edge at x 700, not the left edge of the box.

### P023.07  Write goal text for survive and deliver   [SOL] [T1]
Goal:   The goal line shows time left for survive and stop number with unloading percent for deliver.
Read:   src/render/hud.ts, src/core/types.ts
Change: src/render/field-goals.ts, test/app/hud-goals.test.ts, src/render/hud.ts
Do:     1. Write the test "hud: goal text shows live numbers". 2. Add goalText(world, t) switching on the objective kind. 3. Survive: goal.survive plus seconds left as m:ss. 4. Deliver: goal.deliver, stop number of total, and hold percent when above zero.
Check:  npm run test:one -- "hud: goal text shows"
Expect: 1 pass, 0 fail
If stuck: After the last stop the step equals the count, so cap the shown number.

### P023.08  Write goal text for destroy and rescue   [SOL] [T1]
Goal:   Destroy shows targets left and rescue shows how many wounded are back.
Read:   src/render/hud.ts
Change: src/render/field-goals.ts, test/app/hud-goals.test.ts
Do:     1. Write the test "hud: goal text for destroy and rescue": targets left, wounded brought back, and lift percent. 2. Destroy: goal.destroy plus the count of living target enemies. 3. Rescue: goal.rescue plus brought back of total, from the goal step. 4. Show lift percent while standing near a wounded soldier.
Check:  npm run test:one -- "hud: goal text for destroy"
Expect: 1 pass, 0 fail
If stuck: Each rescue takes two steps, so the number brought back is step divided by two, rounded down.

### P023.09  Write goal text for hold, climb, boss   [SOL] [T1]
Goal:   Hold shows leaks and the return warning, climb shows metres, boss shows bunkers left.
Read:   src/render/hud.ts, src/core/data/strings.ts
Change: src/core/data/strings.ts, src/render/field-goals.ts, test/app/hud-goals.test.ts
Do:     1. Write the test "hud: goal text for hold, climb and boss": also hud.return and hud.boss have three languages. 2. Hold: leaks of maximum, plus key hud.return with seconds left while outside. 3. Climb: goal.climb plus metres left. 4. Boss: goal.boss while bunkers stand, then hud.boss with health percent.
Check:  npm run test:one -- "hud: goal text for hold"
Expect: 1 pass, 0 fail
If stuck: Add hud.return and hud.boss in all three languages, or the key names will show on screen.

### P023.10  Draw the goal line   [SOL] [T5]
Goal:   The goal line is drawn from goalText, right aligned in its box at the top right.
Read:   src/render/hud.ts, design/screens.json
Change: src/render/field-objective.ts, src/render/field-goals.ts
Do:     1. Replace the old goal code in drawHud with goalText. 2. Right align it in the goal line box. 3. Reduce the font until the text is at most 320 px wide. 4. Build and check a survive mission.
Check:  LOOK: out/sher-choti.html, mission 1; the top right shows the hold out words with time falling.
Expect: The number changes every second and stays inside the screen.
If stuck: Measure with the canvas after setting the font, or the width will be wrong.

### P023.11  Test clock and goal text on every mission   [SOL] [T1]
Goal:   One test builds every mission world and checks its clock and goal line in all three languages.
Read:   src/render/hud.ts, src/core/data/missions.ts
Change: test/app/hud-goals.test.ts
Do:     1. Write the test "hud: every mission has clock and goal text". 2. Create a world for each of the twenty missions and call hudClock and goalText. 3. Check all three languages for undefined, NaN or a raw key. 4. Check the clock matches m:ss.
Check:  npm run test:one -- "hud: every mission has"
Expect: 1 pass, 0 fail
If stuck: A raw key on screen starts with goal. or hud., so search for those two prefixes.

### P023.12  Show power timers   [SOL] [T1]
Goal:   powerRows lists each active power with whole seconds left.
Read:   src/render/hud.ts, design/screens.json
Change: src/render/field-panels.ts, test/app/hud-panels.test.ts, src/render/hud.ts
Do:     1. Write the test "hud: power timers list active ones". 2. Add powerRows(player) returning key, seconds and colour for gussa, goli, roshni and tiranga. 3. Skip powers at zero and round seconds up. 4. Draw the rows inside the design list box.
Check:  npm run test:one -- "hud: power timers"
Expect: 1 pass, 0 fail
If stuck: The player field for the flare power is called reveal, while its string key is roshni.

### P023.13  Show the radio panel for four seconds   [SOL] [T1]
Goal:   A radio line stays for four seconds and then clears.
Read:   src/render/hud.ts, src/render/draw.ts
Change: src/render/draw.ts, src/render/field-panels.ts, test/app/hud-panels.test.ts
Do:     1. Write the test "hud: radio lasts four seconds". 2. Feed a radio event into fxStep, then step empty events and watch the age. 3. Make the radio clear at 4 seconds in fxStep. 4. Wrap long lines to two inside the 600 by 76 panel.
Check:  npm run test:one -- "hud: radio lasts"
Expect: 1 pass, 0 fail
If stuck: Read how fxStep already ages the radio before changing it; one tick is one thirtieth of a second.

### P023.14  Draw weapon slots with levels   [SOL] [T1]
Goal:   weaponSlots lists at most four owned weapons with a translated short name and level.
Read:   src/render/hud.ts, src/core/data/strings.ts
Change: src/core/data/strings.ts, src/render/field-panels.ts, test/app/hud-panels.test.ts
Do:     1. Write the test "hud: weapon slots show owned weapons": levels, at most four, short keys in three languages. 2. Add weaponSlots(player, t) listing owned weapons with name and level. 3. Add short keys hud.weapon.insas to hud.weapon.bayonet in three languages. 4. Draw at most four slots from x 20, y 1196.
Check:  npm run test:one -- "hud: weapon slots"
Expect: 1 pass, 0 fail
If stuck: Four slots of 92 with gaps of 8 fit the 400 px row; do not widen them.

### P023.15  Draw the pause button   [SOL] [T5]
Goal:   A pause button with two bars shows at the top right below the top strip.
Read:   src/render/hud.ts, design/screens.json
Change: src/render/hud.ts, design/screens.json
Do:     1. Draw a 60 by 60 rounded dark button at x 640, y 100. 2. Draw two white bars inside it, using no text or image. 3. Export the box as PAUSE_BOX for the input code. 4. Build and look.
Check:  LOOK: out/sher-choti.html, start mission 1; a pause button with two bars is visible at top right.
Expect: The button is clear against snow and covers no text.
If stuck: Pausing itself arrives in phase 25; this pocket only draws the button.

### P023.16  Keep pause taps from moving the soldier   [SOL] [T1]
Goal:   hudHit names the pause box, and main.ts checks it before the movement stick.
Read:   src/render/hud.ts, src/web/main.ts, src/app/stick.ts
Change: src/web/main.ts, src/render/hud.ts, test/app/hud.test.ts
Do:     1. Write the test "hud: pause box is a button": hudHit hits and misses, and main.ts contains "hudHit(". 2. Add hudHit(x, y) returning pause or null, using PAUSE_BOX. 3. In the pointer handler, stop before the stick when hudHit matches. 4. Leave the pause action empty until phase 25.
Check:  npm run test:one -- "hud: pause box"
Expect: 1 pass, 0 fail
If stuck: Check the hit before the stick sees the finger, not after.

### P023.17  Point to off-screen goals   [SOL] [T1]
Goal:   A pure function lists the goal positions of the current mission step.
Read:   src/render/hud.ts, src/core/types.ts
Change: src/render/hud-edge.ts, test/app/hud-edge.test.ts, src/render/hud.ts
Do:     1. Write the test "hud: goal targets by kind". 2. Add goalTargets(world): next stop, casualty or base, zone centre, or summit above the soldier. 3. For destroy and boss give the three nearest target enemies. 4. Survive gives an empty list.
Check:  npm run test:one -- "hud: goal targets"
Expect: 1 pass, 0 fail
If stuck: Rescue alternates between the wounded soldier and the base, depending on whether the step is odd.

### P023.18  Place arrows on the screen edge   [SOL] [T1]
Goal:   A pure function gives an edge position and angle for any point outside the view, and nothing inside it.
Read:   src/render/hud.ts
Change: src/render/hud-edge.ts, src/render/navigation.ts, test/app/hud-edge.test.ts
Do:     1. Write the test "hud: arrow only for off-screen points". 2. Add edgeArrow(screenPoint) returning x, y and angle, or null. 3. Clamp arrows to x 30 to 690 and y 180 to 1070. 4. Test all four sides and one corner.
Check:  npm run test:one -- "hud: arrow only"
Expect: 1 pass, 0 fail
If stuck: The y limits keep arrows clear of the top strip, the radio panel and the weapon row.

### P023.19  Draw arrows for goal and boxes   [SOL] [T1]
Goal:   arrowList gives off-screen goals, crates and medical boxes each their own arrow kind, never josh.
Read:   src/render/hud.ts, src/render/draw.ts
Change: src/render/hud-edge.ts, src/render/navigation.ts, test/app/hud-edge.test.ts
Do:     1. Write the test "hud: arrows by target kind": goal, crate and medical entries off screen, none for josh or visible points. 2. Add arrowList(world) using goalTargets, edgeArrow and camera; dawai is medical, other powers are crates. 3. Draw goal arrows green, crate arrows gold, medical arrows with a small plus mark.
Check:  npm run test:one -- "hud: arrows by target"
Expect: 1 pass, 0 fail
If stuck: Subtract the camera position before testing, since goals are stored in map coordinates.

### P023.20  Show the boss health bar   [SOL] [T1]
Goal:   bossView gives the boss health fraction only while a boss is alive, and the bar uses it.
Read:   src/render/hud.ts, design/screens.json
Change: src/render/hud.ts, test/app/hud.test.ts, src/render/navigation.ts
Do:     1. Write the test "hud: boss bar only with a boss". 2. Add bossView(world) returning a fraction or null. 3. Draw a 480 wide bar centred at y 190 with the hud.boss word. 4. Show a shield tint while bunkers still stand.
Check:  npm run test:one -- "hud: boss bar"
Expect: 1 pass, 0 fail
If stuck: Keep it clear of the power rows on the left and the pause button on the right.

### P023.21  Beat a heart at low health   [SOL] [T1]
Goal:   A heartbeat rule is true once a second under low health, and main.ts plays the low sound with it.
Read:   src/web/audio.ts, src/web/main.ts, design/sfx.json
Change: src/web/audio.ts, src/web/main.ts, test/app/hud-heart.test.ts
Do:     1. Write the test "hud: heartbeat only when low": true every 30th tick when low; SFX.low exists; main.ts contains "heartbeat(". 2. Add the low row from design/sfx.json into the sound table. 3. Add heartbeat(low, tick) in audio.ts. 4. In the main loop, call play low when it is true after a rules step.
Check:  npm run test:one -- "hud: heartbeat only when"
Expect: 1 pass, 0 fail
If stuck: Call it once per rules tick, not once per drawn frame, or fast screens beat faster.

### P023.22  Send every HUD word through i18n   [SOL] [T1]
Goal:   No player-facing word is written inside the HUD file.
Read:   src/render/hud.ts, src/app/i18n.ts
Change: src/render/hud.ts, test/app/hud.test.ts, src/core/data/strings.ts
Do:     1. Write the test "hud: no written words in the HUD file". 2. Read the file as text and collect quoted strings passed to text calls. 3. Allow only string keys, numbers and symbols. 4. Replace any remaining word with a key.
Check:  npm run test:one -- "hud: no written words"
Expect: 1 pass, 0 fail
If stuck: Render code receives the language function as an argument and must not import from src/app.

### P023.23  Check nothing sits under the thumb   [SOL] [T5]
Goal:   On screen no HUD items overlap, and the lower middle holds only radio, arrows and weapons.
Read:   src/render/hud.ts, design/screens.json
Change: src/render/hud.ts
Do:     1. Build and play missions 1 and 6 for one minute each; import stars for mission 6. 2. Compare positions with the hud list in design/screens.json. 3. Move only HUD items that overlap each other or leave the screen. 4. Try Hindi once.
Check:  LOOK: missions 1 and 6 in Hindi: health, josh, level, clock, kills, goal, pause and weapons show without overlap; lower middle clear.
Expect: all items readable, none overlapping
If stuck: Hindi goal lines are longest, so judge the top right in that language.

### P023.24  Run all HUD tests together   [SOL] [T1]
Goal:   Every test whose name starts with hud: passes.
Read:   test/app/hud.test.ts
Change: test/app/hud.test.ts
Do:     1. Read the HUD test file and remove duplicated checks. 2. Keep every test name that starts with hud:. 3. Run the check and report the real output.
Check:  npm run test:one -- "hud:"
Expect: Every test whose name starts with hud: passes with 0 fail.
If stuck: Strings in src/core changed, so the gate will also ask for the rule tests.

### P023.25  Phase gate: HUD   [SOL] [T2]
Goal:   Every success line of the HUD spec points at real code or a real test, and the phase is marked Converged.
Read:   specs/P023/spec.md, specs/P023/tasks.md
Change: specs/P023/tasks.md
Do:     1. Walk the success list in the spec and point at the code or test that meets each line. 2. Append every missing piece as a new numbered line at the end of the tasks file. 3. When nothing is missing, write Converged and the date at the top of the tasks file. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier lines in the tasks file; only append new ones below the last pocket.

### P023.26  Keep the pause and gameplay clocks in sync   [SOL] [T1]
Goal:   Both clocks show the same second at campaign and Endless boundaries.
Read:   src/render/status.ts, test/app/hud.test.ts
Change: src/render/status.ts, test/app/hud.test.ts
Do:     Check the shared rounding logic extracted during P023.05 against the pause clock.
Check:  npm run test:one -- "hud: pause and gameplay"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

### P023.27  Paint common supply and target markers in both views   [SOL] [T1]
Goal:   Use shared geometry for medical, supply and objective markers.
Read:   src/render/field-cue.ts, src/render/draw.ts, src/render/valley/overlay.ts
Change: src/render/field-cue.ts, src/render/draw.ts, src/render/valley/overlay.ts
Do:     Use the camera projection in the valley and the shared overhead camera elsewhere.
Check:  node --test test/app/hud-edge.test.ts test/app/navigation.test.ts test/app/valley-camera.test.ts test/app/hud.test.ts
Expect: No rendering or navigation regressions.
If stuck: Keep the same indicators in both game views.

### P023.28  Separate rescue progress from casualty order   [SOL] [T1]
Goal:   A first casualty in reach must not be mistaken for a teammate already home.
Read:   src/render/field-goals.ts, src/render/field-objective.ts, test/app/hud-goals.test.ts
Change: src/render/field-goals.ts, src/render/field-objective.ts, test/app/hud-goals.test.ts
Do:     Keep the action on the left, number returned on the right and lift progress while lifting.
Check:  npm run test:one -- "hud: compact rescue"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

### P023.29  Guide the player toward the remaining shield bunkers   [SOL] [T1]
Goal:   Goal markers point to the active objective during the Commander fight.
Read:   src/render/hud-edge.ts, test/app/hud-edge.test.ts
Change: src/render/hud-edge.ts, test/app/hud-edge.test.ts
Do:     Check the unmarked shield bunkers on each mountain, leaving sight limits intact.
Check:  npm run test:one -- "hud: shield directs"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

### P023.30  Mirror the new HUD translations   [SOL] [T1]
Goal:   The design and application text tables agree.
Read:   design/data.json
Change: design/data.json
Do:     Export labels for the Commander, return warning and seven weapon slots.
Check:  node --test test/app/strings.test.ts
Expect: All HUD strings are present in the design export.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- src/render/hud.ts draws the same readouts in the perspective and overhead cameras. The initial frame after the extraction matched the previous mission 1 capture byte for byte. The header retains its larger live pause control and two shaded rows. The design coordinate file follows that choice.
- test/app/hud-goals.test.ts covers each campaign clock and objective in Hindi, Hinglish and English. The compact rescue line now distinguishes team members returned from the active casualty. test/app/hud-edge.test.ts checks both shielded encounters before and after each bunker falls.
- test/app/hud.test.ts checks the critical threshold, the 15-tick outline, countdown rounding, pause, and Commander health. test/app/hud-heart.test.ts checks the muted-aware heartbeat cadence. The combined hud: run passed 22 tests.
- Chromium on a 360 by 640 viewport showed the Hindi HUD with no overlap at 60 seconds in mission 1 and 63 seconds in mission 6, after three picks. Those runs used overhead mode with controlled time. Touch pause and keyboard resume worked in both. A separate WebGL view of mission 10 showed the shield, locator, medical arrows and full Commander bar. The lower middle stayed clear.
- This phase exceeded three file-list repairs because the original book assumed one HUD file. The project already separated the header, objective, panels, navigation, and the perspective overlay. The repairs in docs/REPAIRS.md preserve those boundaries.
