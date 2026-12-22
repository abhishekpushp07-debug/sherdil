Converged 2026-12-22

# P025 Pause: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P025.01 [SOL] [T1] Define the pause states
- [x] P025.02 [SOL] [T1] Change state from pause events
- [x] P025.03 [SOL] [T1] Count down three, two, one
- [x] P025.04 [ASTRA] [T1] Stop stepping while paused (repaired)
- [x] P025.05 [SOL] [T1] Add the pause strings (repaired)
- [x] P025.06 [SOL] [T1] Point the design list at string keys (repaired)
- [x] P025.07 [SOL] [T1] Draw the pause panel (repaired)
- [x] P025.08 [SOL] [T1] Draw the countdown number (repaired)
- [x] P025.09 [SOL] [T1] Find the tapped pause button (repaired)
- [x] P025.10 [SOL] [T5] Open pause from the HUD button
- [x] P025.11 [SOL] [T5] Resume through the countdown
- [x] P025.12 [SOL] [T5] Open pause with the back key
- [x] P025.26 [SOL] [T1] Ignore repeated and modified navigation keys
- [x] P025.13 [ASTRA] [T5] Pause when the app goes away
- [x] P025.14 [SOL] [T1] Keep cards safe under pause
- [x] P025.27 [SOL] [T1] Make pause reachable by touch while choosing
- [x] P025.15 [SOL] [T1] Ask once before restart (repaired)
- [x] P025.16 [SOL] [T5] Restart the mission on yes
- [x] P025.17 [SOL] [T5] Leave the mission with no rewards
- [x] P025.18 [SOL] [T1] Toggle sound inside pause
- [x] P025.19 [SOL] [T1] Toggle music inside pause
- [x] P025.20 [SOL] [T5] Show toggle states clearly (repaired)
- [x] P025.21 [SOL] [T1] Set the music level while paused (repaired)
- [x] P025.22 [ASTRA] [T5] Freeze effects while paused
- [x] P025.23 [SOL] [T1] Test a full pause round trip
- [x] P025.28 [SOL] [T1] Mirror the restart prompt and button translations
- [x] P025.29 [SOL] [T1] Keep new attempts distinct through a restart
- [x] P025.24 [SOL] [T2] Run all pause tests together
- [x] P025.25 [SOL] [T2] Phase gate: pause

### P025.01  Define the pause states   [SOL] [T1]
Goal:   A small state type says whether the fight is running, paused, asking to restart or counting down.
Read:   src/app/loop.ts
Change: src/app/pause.ts, test/app/pause.test.ts
Do:     1. Write the test "pause: only running lets the world move". 2. Add the union running, paused, confirm restart, and countdown with seconds left. 3. Add worldRuns(state), true only for running. 4. Test all four kinds.
Check:  npm run test:one -- "pause: only running"
Expect: 1 pass, 0 fail
If stuck: Use a kind field and a switch so a new state cannot be forgotten by the compiler.

### P025.02  Change state from pause events   [SOL] [T1]
Goal:   One pure function moves between the pause states for every button and signal.
Read:   src/app/pause.ts
Change: src/app/pause.ts, test/app/pause.test.ts
Do:     1. Write the test "pause: button opens and resume counts down": also restart, yes, no, and an unknown pair. 2. Add pauseStep(state, event) with events open, resume, restart, yes and no. 3. Open works from running and countdown; resume counts 3 seconds; restart asks; yes runs; no pauses. 4. Unknown pairs return the state unchanged.
Check:  npm run test:one -- "pause: button opens"
Expect: 1 pass, 0 fail
If stuck: Opening during a countdown must return to paused, not stack a second countdown.

### P025.03  Count down three, two, one   [SOL] [T1]
Goal:   The countdown shows 3, 2 and 1 for one second each and then the fight runs.
Read:   src/app/pause.ts
Change: src/app/pause.ts, test/app/pause.test.ts
Do:     1. Write the test "pause: countdown shows 3 2 1 then runs". 2. Add tickCountdown(state, dtSeconds) reducing the time left. 3. Add countdownNumber(state) returning 3, 2, 1 or null. 4. Test uneven frame times that add to three seconds.
Check:  npm run test:one -- "pause: countdown shows"
Expect: 1 pass, 0 fail
If stuck: Round up for the shown number, so 2.01 seconds left reads 3.

### P025.04  Stop stepping while paused   [ASTRA] [T1]
Goal:   With a fake clock, the world tick does not move during pause, confirm or countdown.
Read:   src/app/loop.ts, src/app/pause.ts
Change: src/app/pause-time.ts, test/app/pause-time.test.ts
Do:     1. Write the test "pause: world is not stepped with a fake clock": paused, confirm and countdown all give no ticks. 2. Add gateTicks(ticks, state) returning 0 unless worldRuns is true. 3. Feed it the ticks from loopFrame so paused time is thrown away. 4. Run ten fake seconds paused, then resume, and count ticks.
Check:  npm run test:one -- "pause: world is not stepped"
Expect: 1 pass, 0 fail
If stuck: If banked time is kept, the game rushes forward after resume.

### P025.05  Add the pause strings   [SOL] [T1]
Goal:   Every word on the pause panel exists in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, test/app/pause-view.test.ts
Do:     1. Write the test "pause: strings in three languages". 2. Add any missing of pause.title, pause.resume, pause.restart, pause.leave, pause.ask, pause.yes and pause.no. 3. Write the question so it says that this run will be lost. 4. Assert three entries for each.
Check:  npm run test:one -- "pause: strings in three"
Expect: 1 pass, 0 fail
If stuck: Sound and music labels already exist under the settings keys, so reuse those and do not add new ones.

### P025.06  Point the design list at string keys   [SOL] [T1]
Goal:   The pause screen in the design file uses string keys, not plain English words.
Read:   design/screens.json, src/app/screens.ts
Change: test/app/pause-view.test.ts
Do:     1. Write the test "pause: design list uses keys". 2. Make sure the pause title and three buttons use pause.title, pause.resume, pause.restart and pause.leave. 3. Check every pause text and button content exists in the string table.
Check:  npm run test:one -- "pause: design list uses"
Expect: 1 pass, 0 fail
If stuck: The toggles row has a descriptive content string, not a key, so skip list elements in the test.

### P025.07  Draw the pause panel   [SOL] [T1]
Goal:   The pause panel shows over a dimmed, frozen battlefield with title and three buttons.
Read:   src/app/pause.ts, design/screens.json, src/app/drawScreen.ts
Change: src/app/pause-view.ts, test/app/pause-view.test.ts
Do:     1. Write the test "pause: panel writes title and buttons": four translated words when paused, nothing when running. 2. Add drawPause(ctx, state, toggles, t) using the screen drawing routine. 3. Draw the dim layer first, then the panel, title and three buttons at their design boxes. 4. Draw nothing when the state is running.
Check:  npm run test:one -- "pause: panel writes title"
Expect: 1 pass, 0 fail
If stuck: Take every word through the language function, including the title, or the Hindi player will see English on this panel.

### P025.08  Draw the countdown number   [SOL] [T1]
Goal:   A large 3, 2 or 1 shows in the middle of the screen during the countdown.
Read:   src/app/pause.ts
Change: src/app/pause-view.ts, test/app/pause-view.test.ts
Do:     1. Write the test "pause: countdown writes the number": it writes 3 then 1 and no button words. 2. In drawPause, handle the countdown kind. 3. Draw the number from countdownNumber in very large white text at the centre. 4. Keep the world visible with only a light dim.
Check:  npm run test:one -- "pause: countdown writes"
Expect: 1 pass, 0 fail
If stuck: Hide the panel buttons during countdown so they cannot look tappable.

### P025.09  Find the tapped pause button   [SOL] [T1]
Goal:   A tap returns resume, restart, leave, sound, music or nothing.
Read:   src/app/pause.ts, design/screens.json, src/app/screens.ts
Change: src/app/pause-view.ts, test/app/pause-view.test.ts
Do:     1. Write the test "pause: taps map to buttons". 2. Add pauseHit(state, x, y) returning an action or null. 3. Split the toggle row into two halves: sound left, music right. 4. In countdown return null for every tap.
Check:  npm run test:one -- "pause: taps map"
Expect: 1 pass, 0 fail
If stuck: The toggle row is only 50 px tall, so accept touches 10 px above and below.

### P025.10  Open pause from the HUD button   [SOL] [T5]
Goal:   Tapping the pause button during a mission shows the pause panel and freezes the fight.
Read:   src/web/main.ts, src/app/pause.ts, src/render/hud.ts
Change: src/web/main.ts
Do:     1. Keep one pause state beside the world in the app. 2. Send the open event when hudHit returns pause. 3. Pass loop ticks through gateTicks and draw the panel after the world. 4. Reset to running at every mission start.
Check:  LOOK: out/sher-choti.html, mission 1, tap pause; the panel shows and enemies stop moving.
Expect: A frozen fight behind the panel.
If stuck: Release the movement stick when pausing, or the soldier drifts after resume.

### P025.11  Resume through the countdown   [SOL] [T5]
Goal:   Resume shows 3, 2, 1 and only then does the fight move again.
Read:   src/web/main.ts, src/app/pause.ts
Change: src/web/main.ts
Do:     1. Send the resume event on the resume button. 2. Call tickCountdown with the frame time in the app loop. 3. Ignore the stick until the state is running. 4. Build and try it.
Check:  LOOK: out/sher-choti.html, tap resume; numbers 3, 2, 1 appear, then enemies move with no sudden jump.
Expect: Three seconds of countdown followed by smooth play.
If stuck: Tick the countdown with real frame time, not with rules ticks, which are stopped.

### P025.12  Open pause with the back key   [SOL] [T5]
Goal:   The back key or Escape pauses a running fight and resumes a paused one.
Read:   src/platform/page.ts, src/app/pause.ts, src/web/main.ts
Change: src/app/pause.ts, src/web/main.ts, test/app/pause.test.ts
Do:     1. Write and run the test "pause: back key opens then resumes": running to paused to countdown, and confirm to paused. 2. Add the back event to pauseStep with that mapping. 3. During a mission, send the watchBack handler from src/platform/page.ts to pauseStep.
Check:  LOOK: after npm run build start mission 1, press Escape: panel shows; press Escape again: countdown, then play.
Expect: Escape pauses and resumes
If stuck: Back during the countdown should pause again rather than leave the mission.

### P025.13  Pause when the app goes away   [ASTRA] [T5]
Goal:   Hiding the app or losing focus during a mission opens the pause panel.
Read:   src/app/loop.ts, src/web/main.ts, src/app/pause.ts
Change: src/app/pause.ts, src/web/main.ts, test/app/pause.test.ts
Do:     1. Write and run the test "pause: hidden app opens the panel": a second open changes nothing. 2. In the watchPage away callback, also send the open event during a mission. 3. Do not resume by itself when the app returns.
Check:  LOOK: after npm run build start mission 1, switch to another tab and back; the pause panel is open and the clock has not moved.
Expect: paused after returning
If stuck: Blur and hidden often both fire, so a second open must change nothing.

### P025.14  Keep cards safe under pause   [SOL] [T1]
Goal:   Pausing while cards are up hides them and resuming brings the same cards back.
Read:   src/app/pause.ts, src/app/cards.ts, src/web/main.ts
Change: src/app/pause.ts, src/web/main.ts, test/app/pause.test.ts
Do:     1. Write the test "pause: same cards after resume": cards hidden while paused, then same choices and tick. 2. Add cardsShown(status, state): true only when choosing and the pause state is running. 3. Use it in main.ts for drawing cards, taps and number keys. 4. Allow the pause open event while choosing.
Check:  npm run test:one -- "pause: same cards after"
Expect: 1 pass, 0 fail
If stuck: The rules keep the choices in the world, so never roll new ones on resume.

### P025.15  Ask once before restart   [SOL] [T1]
Goal:   Restart moves to a yes or no question, and No returns to paused.
Read:   src/app/pause.ts, design/screens.json
Change: src/app/pause-view.ts, test/app/pause-view.test.ts
Do:     1. Write the test "pause: restart asks once": No sits at the resume box, and taps give yes or no only in confirm. 2. Restart moves to confirm; no returns to paused. 3. Draw the question pause.ask with yes and no buttons inside the same panel as before. 4. Have pauseHit return yes or no only in confirm.
Check:  npm run test:one -- "pause: restart asks once"
Expect: 1 pass, 0 fail
If stuck: Place the no button where resume was, so that a quick double tap cannot confirm a restart by accident.

### P025.16  Restart the mission on yes   [SOL] [T5]
Goal:   Yes starts the same mission again from the beginning with a fresh world and effects.
Read:   src/web/main.ts, src/app/pause.ts
Change: src/web/main.ts
Do:     1. On yes, call the existing start function with the same mission id. 2. Clear effects, cards, stick and pause state. 3. Write nothing to the save. 4. Build and restart a mission.
Check:  LOOK: out/sher-choti.html, play 30 seconds, restart and say yes; clock, kills and level start fresh.
Expect: A clean new run of the same mission.
If stuck: Old blood stains or radio lines mean the effects object was not replaced.

### P025.17  Leave the mission with no rewards   [SOL] [T5]
Goal:   Leaving returns to the mission list and changes no stars or coins.
Read:   src/web/main.ts, src/app/pause.ts, src/app/save.ts
Change: src/app/pause.ts, src/web/main.ts, test/app/pause.test.ts
Do:     1. Write and run the test "pause: leaving changes no save": it returns the list screen and the same save. 2. Add leaveMission returning the list screen and the untouched save. 3. On the leave button drop the world and go to the mission list. 4. Do not call the run recorder or star update.
Check:  LOOK: ?dev=1: note E output, start mission 1, pause, leave; the mission list shows and E gives the same stars, coins and totals.
Expect: mission list, save unchanged
If stuck: The end of run code must not fire just because the world is thrown away.

### P025.18  Toggle sound inside pause   [SOL] [T1]
Goal:   The sound toggle mutes effects at once and the choice is saved.
Read:   src/app/pause.ts, src/app/settings.ts, src/web/main.ts
Change: src/app/pause.ts, src/web/main.ts, test/app/pause.test.ts
Do:     1. Write the test "pause: sound toggle flips the save": one tap flips sound and calls a fake setSound. 2. Reuse toggle and applySettings from src/app/settings.ts. 3. On tap, write the save through the saver and apply it at once.
Check:  npm run test:one -- "pause: sound toggle"
Expect: 1 pass, 0 fail
If stuck: This is a settings change, so writing the save now is allowed even mid-run.

### P025.19  Toggle music inside pause   [SOL] [T1]
Goal:   The music toggle flips and saves the music choice without changing sound effects.
Read:   src/app/pause.ts, src/app/save.ts
Change: src/app/pause.ts, test/app/pause.test.ts
Do:     1. Write the test "pause: music toggle leaves sound alone". 2. Route a tap on the right half of the toggle row to the settings toggle with music. 3. Write the new save once and check that the sound field is unchanged.
Check:  npm run test:one -- "pause: music toggle leaves"
Expect: 1 pass, 0 fail
If stuck: The music player arrives in a later phase; for now only the saved choice changes.

### P025.20  Show toggle states clearly   [SOL] [T5]
Goal:   Each toggle reads its name with on or off and looks different in each state.
Read:   src/app/pause.ts, src/core/data/strings.ts, src/app/i18n.ts
Change: src/app/pause-view.ts
Do:     1. Draw settings.sound on the left half and settings.music on the right. 2. Add a filled dot beside the word for on and an empty ring for off. 3. Use green for on and grey for off. 4. Build and tap both.
Check:  LOOK: after npm run build pause a mission and tap both toggles; word, dot and colour flip each time.
Expect: both states are obvious at a glance
If stuck: Do not rely on colour alone, because some players cannot tell green from grey; the dot carries the meaning too.

### P025.21  Set the music level while paused   [SOL] [T1]
Goal:   A pure function gives the music volume: full in play, ducked when paused, zero when off.
Read:   src/app/pause.ts
Change: src/app/pause-time.ts, test/app/pause-time.test.ts
Do:     1. Write the test "pause: music ducks". 2. Add musicLevel(state, musicOn) returning 1 when running. 3. Return 0.4 for paused, confirm and countdown, and 0 when off. 4. Note that the music player of phase 77 reads this.
Check:  npm run test:one -- "pause: music ducks"
Expect: 1 pass, 0 fail
If stuck: A switched off setting always wins over ducking, so the paused volume must also be zero when music is off.

### P025.22  Freeze effects while paused   [ASTRA] [T5]
Goal:   Sparks, blasts, shake and the radio line hold still during pause and countdown.
Read:   src/web/main.ts, src/app/loop.ts, src/app/pause.ts
Change: src/web/main.ts, src/app/loop.ts
Do:     1. Find every timer that moves outside the rules step, including effects and card growth. 2. Advance them only while worldRuns is true. 3. Keep the countdown as the only moving thing. 4. Pause during an explosion to check.
Check:  LOOK: pause mission 1 in a fight and take two screenshots one second apart; they are identical until you press resume.
Expect: nothing moves while paused
If stuck: Screen shake comes from the world tick, so it freezes by itself; radio age does not.

### P025.23  Test a full pause round trip   [SOL] [T1]
Goal:   A run paused many times ends in exactly the same world as a run never paused.
Read:   src/app/loop.ts, src/app/pause.ts
Change: test/app/pause.test.ts
Do:     1. Write the test "pause: paused run equals unpaused run". 2. Run two worlds with the same seed and inputs for 600 ticks. 3. Pause one several times with fake clock gaps. 4. Compare positions, health, kills and tick.
Check:  npm run test:one -- "pause: paused run equals"
Expect: 1 pass, 0 fail
If stuck: Count inputs by rules tick, not by frame, or the two runs receive different inputs.

### P025.24  Run all pause tests together   [SOL] [T2]
Goal:   All pause tests and rule tests pass.
Read:   test/app/pause.test.ts
Change: test/app/pause.test.ts
Do:     1. Read the pause tests and remove duplicated checks. 2. Keep every test name that starts with pause:. 3. Run the check and report the real output.
Check:  npm test
Expect: 0 fail, with the pause tests among those run
If stuck: npm test already includes test/app, so one run covers the pause tests.

### P025.25  Phase gate: pause   [SOL] [T2]
Goal:   Every success line of the pause spec points at real code or a real test, and the phase is marked Converged.
Read:   specs/P025/spec.md, specs/P025/tasks.md
Change: specs/P025/tasks.md
Do:     1. Walk the success list in the spec and point at the code or test that meets each line. 2. Append every missing piece as a new numbered line at the end of the tasks file. 3. When nothing is missing, write Converged and the date at the top of the tasks file. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier lines in the tasks file; only append new ones below the last pocket.

### P025.26  Ignore repeated and modified navigation keys   [SOL] [T1]
Goal:   Holding Escape cannot change the pause state more than once.
Read:   src/platform/page.ts, test/app/pause.test.ts
Change: src/platform/page.ts, test/app/pause.test.ts
Do:     Ignore auto-repeat and modified Escape including while the confirmation panel is open.
Check:  npm run test:one -- "pause: auto-repeat"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

### P025.27  Make pause reachable by touch while choosing   [SOL] [T1]
Goal:   Players can open pause from an upgrade offer without spending the upgrade.
Read:   src/render/field-header.ts, src/web/main.ts
Change: src/render/field-header.ts, src/web/main.ts
Do:     Share the field pause button above the upgrade dimmer and test it before a card tap.
Check:  LOOK: interrupt an offer by touch in Chromium and compare the offer after the countdown.
Expect: The same cards return without spending an upgrade.
If stuck: Keep the same indicators in both game views.

### P025.28  Mirror the restart prompt and button translations   [SOL] [T1]
Goal:   The design and production keys match in all three languages.
Read:   design/data.json
Change: design/data.json
Do:     Include the newly translated pause labels.
Check:  node --test test/app/strings.test.ts
Expect: All translation checks pass.
If stuck: Keep the same indicators in both game views.

### P025.29  Keep new attempts distinct through a restart   [SOL] [T1]
Goal:   The start path keeps its seed check intact when resetting the pause state.
Read:   src/web/main.ts
Change: src/web/main.ts
Do:     Derive the attempt immediately after the pre-mission story check, before constructing UI state objects.
Check:  npm run test:one -- "seed: the app starts"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

## Phase evidence

- test/app/pause.test.ts compares 600 uninterrupted game ticks with the same inputs and three interruptions. The complete worlds matched. A ten-second clock test discarded all paused frames. Chromium 3D and overhead screen captures were identical across a 2.5-second pause. A second pair during combat matched after another second.
- The HUD, Escape and Back routes enter the same pause state. Resume was checked at the boundaries of each displayed number. A stopped upgrade retained its selection after a 30-second break and finished once. Injected page lifecycle and focus events returned to the panel and interrupted an active countdown. The headless tab switch itself did not emit a hide event, so real mobile lifecycle verification remains open.
- The restart prompt keeps its positive control away from the original tap. Restarting after 30 seconds cleared clock, kills and upgrades. An existing 614-byte timestamped save exported before and after leaving matched byte for byte. Completing the optional guide may save that preference independently.
- Both preferences survived page reloads in all three languages. The music volume function provides the level for the future player. Only sound effects and weather currently play. The state, timing and panel code have separate files and more than three corresponding file-list repairs.
- After ordering the attempt seed before pause state initialisation, all 639 tests including the existing seed check passed.
