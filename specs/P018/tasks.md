Converged 2026-12-22

# P018 Tribute and title: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P018.01 [SOL] [T1] Time the three second tribute minimum
- [x] P018.02 [SOL] [T1] Leave the tribute only on a fresh touch
- [x] P018.03 [SOL] [T1] Draw the diya lamp by code
- [x] P018.04 [SOL] [T5] Draw the tribute screen
- [x] P018.05 [SOL] [T5] Open every launch on the tribute
- [x] P018.06 [SOL] [T5] Add the lamp to the credits screen (repaired)
- [x] P018.07 [SOL] [T0] Fit the tribute and fiction lines
- [x] P018.08 [SOL] [T1] Build a title scene without enemies
- [x] P018.09 [SOL] [T1] Let world drawing hide the HUD
- [x] P018.10 [SOL] [T1] Drift the title camera slowly
- [x] P018.11 [SOL] [T1] Make falling snow from time alone
- [x] P018.12 [SOL] [T5] Draw the snowy scene behind the title (repaired)
- [x] P018.13 [SOL] [T5] Keep the title words readable
- [x] P018.14 [SOL] [T5] Wire the play button
- [x] P018.15 [SOL] [T1] Wire the title language button
- [x] P018.16 [SOL] [T1] Wire the title settings button (repaired)
- [x] P018.17 [SOL] [T1] Add a one time audio unlock
- [x] P018.18 [SOL] [T1] Unlock sound on the first touch
- [x] P018.19 [ASTRA] [T1] List the screens that never show ads
- [x] P018.20 [ASTRA] [T1] Make the ads module refuse (repaired)
- [x] P018.21 [SOL] [T1] Measure the time to first picture
- [x] P018.22 [SOL] [T5] Log the start time in dev
- [x] P018.23 [SOL] [T5] Record the cold start baseline
- [x] P018.24 [SOL] [T1] Prove the launch order
- [x] P018.26 [SOL] [T5] Keep Devanagari clusters together on the masthead
- [ ] P018.25 [SOL] [T2] Phase gate: tribute and title

### P018.01  Time the three second tribute minimum   [SOL] [T1]
Goal:   A pure rule says whether the tribute may be left, given the time since it opened.
Read:   design/screens.json, src/app/screens.ts
Change: src/app/tribute.ts, test/app/tribute.test.ts
Do:     1. Write the test "tribute: 3 s minimum": 0, 2999, 3000 and 60000 milliseconds after opening. 2. Add TRIBUTE_MS as 3000 and canLeave(openedAt, now) comparing the difference with it. 3. Take both times as arguments and read no clock inside the file.
Check:  npm run test:one -- "tribute: 3 s minimum"
Expect: 1 pass, 0 fail
If stuck: Exactly 3000 milliseconds counts as long enough, so use greater than or equal.

### P018.02  Leave the tribute only on a fresh touch   [SOL] [T1]
Goal:   A touch after three seconds goes to the title, and earlier touches are forgotten.
Read:   src/app/tribute.ts, src/app/router.ts
Change: src/app/tribute.ts, test/app/tribute.test.ts
Do:     1. Write the test "tribute: early touch ignored": a touch at 1 s stays, waiting stays, a second touch at 5 s goes to title. 2. Add touch(openedAt, now) returning a command: replace with title after the minimum, else stay. 3. Add the tribute controller; its action always stays, and main.ts calls touch for any tap. 4. Never leave on time alone.
Check:  npm run test:one -- "tribute: early touch ignored"
Expect: 1 pass, 0 fail
If stuck: The router tap only reaches buttons, and an early touch must not be queued.

### P018.03  Draw the diya lamp by code   [SOL] [T1]
Goal:   drawDiya draws a lamp inside the given box with a flame that changes with time.
Read:   src/render/draw.ts
Change: src/render/diya.ts, test/app/diya.test.ts
Do:     1. Write the test "diya: stays in box": a fake context sees points inside the box and a different flame at two times. 2. Add drawDiya(c, x, y, w, h, t) using only canvas paths and the drawing helpers. 3. Draw a brown bowl, a wick, and a two-colour flame following a slow sine of t. 4. Leave the canvas settings as found.
Check:  npm run test:one -- "diya: stays in box"
Expect: 1 pass, 0 fail
If stuck: Use no image file and no random number; the flicker comes from time only.

### P018.04  Draw the tribute screen   [SOL] [T5]
Goal:   The tribute shows the lamp, the memorial line, the fiction line and, after three seconds, the tap hint.
Read:   src/app/tribute.ts, src/app/drawScreen.ts, src/web/main.ts
Change: src/app/tribute.ts, src/web/main.ts
Do:     1. Pass drawScreen a painter for the diya icon content that calls drawDiya with the element box. 2. Hide the menu.tap line until canLeave is true. 3. Register the tribute controller in main.ts, with taps going to touch and ?dev=1&screen=tribute opening it.
Check:  LOOK: after npm run build open out/sher-choti.html?dev=1&screen=tribute; lamp and both lines show, and the tap line appears after three seconds.
Expect: lamp, two lines, then the tap hint
If stuck: The design content for the icon is a sentence; match it by the word diya at the start.

### P018.05  Open every launch on the tribute   [SOL] [T5]
Goal:   The first screen after opening the app is always the tribute.
Read:   src/web/main.ts, src/app/screens.ts
Change: src/web/main.ts, src/app/tribute.ts, test/app/tribute.test.ts
Do:     1. Write and run the test "tribute: first screen": the start screen id is tribute. 2. Export START_SCREEN from the tribute module and begin the screen stack with it. 3. Remove the tribute and fiction text from the prototype title drawing.
Check:  LOOK: after npm run build open out/sher-choti.html; tribute shows first, a touch after three seconds gives the title, reload shows tribute again.
Expect: tribute first on every launch
If stuck: Do not remember that it was shown; it must appear on every launch.

### P018.06  Add the lamp to the credits screen   [SOL] [T5]
Goal:   The credits screen shows the same lamp above the tribute line.
Read:   src/app/credits.ts, src/app/tribute.ts, src/app/drawScreen.ts
Change: src/app/credits.ts, src/web/main.ts
Do:     1. Pass drawScreen the diya painter from the credits draw function. 2. Give the painter the current time so the flame moves. 3. Change nothing else on the credits screen.
Check:  LOOK: after npm run build open out/sher-choti.html?dev=1&screen=credits; a flickering lamp shows above the text.
Expect: a moving lamp at the top of credits
If stuck: The draw function receives nowMs; use it rather than reading a clock.

### P018.07  Fit the tribute and fiction lines   [SOL] [T0]
Goal:   Both lines sit inside their boxes in all three languages.
Read:   tools/text-fit.ts, design/screens.json, src/core/data/strings.ts
Change: design/screens.json
Do:     1. Run the text fit tool and read only the lines about tribute, title and credits. 2. If a line overflows, make that box taller and move the items below it down. 3. Do not shorten the tribute wording without the owner agreeing. 4. Run the tool again.
Check:  node tools/text-fit.ts
Expect: no overflow lines for tribute, title or credits
If stuck: The Hindi tribute line wraps to more rows than the English one.

### P018.08  Build a title scene without enemies   [SOL] [T1]
Goal:   A still world of mission 1 exists for the title, with obstacles and no enemy.
Read:   src/core/sim.ts, src/core/data/missions.ts
Change: src/app/title.ts, test/app/title.test.ts
Do:     1. Write the test "title scene: no enemies" checking enemies, shots and blasts are empty. 2. Add titleWorld() calling createWorld with mission 1, seed 1 and the starting loadout. 3. Never call step on this world. 4. Also check that the world holds obstacles, so the picture is not bare.
Check:  npm run test:one -- "title scene: no enemies"
Expect: 1 pass, 0 fail
If stuck: Get the starting loadout from loadoutFor with no wins and zero stars.

### P018.09  Let world drawing hide the HUD   [SOL] [T1]
Goal:   drawWorld can leave out the HUD, and by default still draws it.
Read:   src/render/draw.ts
Change: src/render/draw.ts, test/app/draw.test.ts
Do:     1. Write the test "draw: hud can be hidden": a spy language function is asked hud.level by default, not when hidden. 2. Add a last optional argument showHud to drawWorld, true by default. 3. Skip only the call to the HUD function when it is false.
Check:  npm run test:one -- "draw: hud can be hidden"
Expect: 1 pass, 0 fail
If stuck: Use a Proxy as the fake context so every canvas method exists.

### P018.10  Drift the title camera slowly   [SOL] [T1]
Goal:   The title view point moves slowly in a smooth loop within 300 pixels of the mission start.
Read:   src/app/title.ts, src/render/draw.ts
Change: src/app/title.ts, test/app/title.test.ts
Do:     1. Write the test "title drift: slow": at most 20 pixels per second, within 300 of start, back to start after a loop. 2. Add driftPos(seconds, start) moving at most 20 pixels per second in a smooth loop. 3. Keep the point within 300 pixels of the mission start. 4. Make the path return to its starting point, so there is no visible jump.
Check:  npm run test:one -- "title drift: slow"
Expect: 1 pass, 0 fail
If stuck: The camera follows the soldier position, so move a copy of the world soldier.

### P018.11  Make falling snow from time alone   [SOL] [T1]
Goal:   Snowflake positions are computed from the time, stay on screen and repeat smoothly.
Read:   src/app/title.ts
Change: src/app/title.ts, test/app/title.test.ts
Do:     1. Write the test "title snow: on screen": 120 flakes stay on screen and fall 30 to 60 pixels per second. 2. Add flakes(seconds) giving x, y and size from each flake index, with no random numbers. 3. Let each flake fall at 30 to 60 pixels per second and wrap to the top.
Check:  npm run test:one -- "title snow: on screen"
Expect: 1 pass, 0 fail
If stuck: The remainder of a negative number is negative in JavaScript, so keep inputs positive.

### P018.12  Draw the snowy scene behind the title   [SOL] [T5]
Goal:   The title shows the drifting map with falling snow behind its words and buttons.
Read:   src/app/title.ts, src/render/draw.ts, src/app/screens.ts
Change: src/app/title.ts, src/web/main.ts, src/web/valley.ts
Do:     1. Add the title controller and a background draw using drawWorld with showHud false. 2. Draw the flakes over the map as small white discs, then the design elements on top. 3. Register it in main.ts in place of the prototype title drawing.
Check:  LOOK: after npm run build open out/sher-choti.html and pass the tribute; snow falls over the map behind the title words and buttons.
Expect: moving snow, no enemies, title on top
If stuck: drawWorld also draws the soldier; that is fine, he stands alone in the snow.

### P018.13  Keep the title words readable   [SOL] [T5]
Goal:   The game name and operation line stand out clearly against the bright snow.
Read:   src/app/title.ts, design/screens.json
Change: src/app/title.ts
Do:     1. Lay a dark see-through layer over the scene before drawing the title elements. 2. Use an alpha of 0.45 and the existing ink colour. 3. Check the name in the current language; the language button is wired later.
Check:  LOOK: after npm run build pass the tribute; the game name and operation line are easy to read over the snow.
Expect: clear title text
If stuck: Draw the layer before the words and buttons, or it dims them too.

### P018.14  Wire the play button   [SOL] [T5]
Goal:   Tapping play on the title leads to the prototype story.
Read:   src/app/title.ts, src/web/main.ts
Change: src/app/title.ts, test/app/title.test.ts, src/web/main.ts
Do:     1. Write and run the test "title buttons: play": the play action returns a play result. 2. Map menu.play to that result in the title controller. 3. Let main.ts send it to the existing prototype story screen. 4. Do not start a mission or change the save inside the title controller.
Check:  LOOK: run the test "title buttons: play" (1 pass), build, pass the tribute and tap Play; the first story picture shows.
Expect: story picture after Play
If stuck: The story and home phases change the destination later, so keep it in one place.

### P018.15  Wire the title language button   [SOL] [T1]
Goal:   Tapping the language button changes the language at once and saves it.
Read:   src/app/title.ts, src/app/settings.ts
Change: src/app/title.ts, test/app/title.test.ts, src/web/main.ts
Do:     1. Write the test "title buttons: language" tapping three times and reading lang from the save. 2. Reuse the settings toggle for lang rather than writing a second copy. 3. Show the current language name on the button using LANG_NAMES, so the player sees what is chosen.
Check:  npm run test:one -- "title buttons: language"
Expect: 1 pass, 0 fail
If stuck: Apply the language to i18n after the toggle, as settings does, or words stay old.

### P018.16  Wire the title settings button   [SOL] [T1]
Goal:   Settings opens from the title and back returns to the title, not the tribute.
Read:   src/app/title.ts, src/app/screens.ts
Change: src/app/title.ts, test/app/title.test.ts, src/web/main.ts
Do:     1. Write the test "title buttons: settings" doing push settings and then pop. 2. Map menu.settings to a push of settings. 3. Assert the screen after pop is title, and that a second pop does not remove it. 4. Check that the save is written through the saver only once per tap.
Check:  npm run test:one -- "title buttons: settings"
Expect: 1 pass, 0 fail
If stuck: The tribute must have been replaced, not pushed over, or back could reach it.

### P018.17  Add a one time audio unlock   [SOL] [T1]
Goal:   One function creates and resumes the audio context, and calling it again does nothing.
Read:   src/web/audio.ts
Change: src/web/audio.ts, test/app/audio-unlock.test.ts
Do:     1. Write the test "audio unlock: once" with a fake context maker counting calls and resumes. 2. Add unlockAudio(make) storing the context that play already uses, then calling resume. 3. Catch errors so a phone without audio stays silent. 4. Make unlockAudio safe to call from both the touch and key handlers.
Check:  npm run test:one -- "audio unlock: once"
Expect: 1 pass, 0 fail
If stuck: Browsers keep a context suspended unless it is resumed during a real touch.

### P018.18  Unlock sound on the first touch   [SOL] [T1]
Goal:   main.ts unlocks audio in both the touch and key handlers, before any screen sees the touch.
Read:   src/web/main.ts, src/web/audio.ts
Change: src/web/main.ts, test/app/audio-unlock.test.ts
Do:     1. Write the test "audio unlock: handlers call it": the pointerdown and keydown handlers in main.ts begin with unlockAudio. 2. Call unlockAudio from both handlers, before the touch is passed on, also during the first three seconds. 3. Play the existing pickup sound on button presses.
Check:  npm run test:one -- "audio unlock: handlers call it"
Expect: 1 pass, 0 fail
If stuck: Unlocking on pointer up is too late on some phones, so use pointer down.

### P018.19  List the screens that never show ads   [ASTRA] [T1]
Goal:   A pure function answers no for the tribute, title, story and flag screens.
Read:   src/platform/ads.ts, design/screens.json
Change: src/platform/ads.ts, test/app/ads.test.ts
Do:     1. Write the test "ads: banned screens" for all four ids and for win. 2. Add NO_AD_SCREENS as a read-only list of those four ids. 3. Add canShowAd(screenId) returning false for any id on the list. 4. Keep the file free of window and document, so it runs under node.
Check:  npm run test:one -- "ads: banned screens"
Expect: 1 pass, 0 fail
If stuck: Use the exact screen ids from the design file, in lower case.

### P018.20  Make the ads module refuse   [ASTRA] [T1]
Goal:   Both ad calls on a banned screen return refused and never reach the ad implementation.
Read:   src/platform/ads.ts, src/platform/index.ts
Change: src/platform/ads.ts, test/app/ads.test.ts, test/app/platform.test.ts
Do:     1. Write the test "ads: refuses to show" with a fake that counts calls on tribute and title. 2. Wrap the chosen implementation so showRewarded and showInterstitial first check canShowAd. 3. Require the current screen id as an argument so no caller can skip the check. 4. Also check that a normal screen still passes through to the fake ad.
Check:  npm run test:one -- "ads: refuses to show"
Expect: 1 pass, 0 fail
If stuck: A refused rewarded ad must never grant the reward.

### P018.21  Measure the time to first picture   [SOL] [T1]
Goal:   A small record holds the start mark and the first frame time and formats the difference.
Read:   src/platform/clock.ts
Change: src/app/startup.ts, test/app/startup.test.ts
Do:     1. Write the test "startup: cold time" with marks 100 and 850. 2. Add startupMs(start, firstFrame) returning the rounded difference, never below zero. 3. Add the line text "cold start: N ms" for the dev log. 4. Keep the number out of the screen; it belongs only in the developer log.
Check:  npm run test:one -- "startup: cold time"
Expect: 1 pass, 0 fail
If stuck: Use the monotonic clock values passed in, not the calendar time.

### P018.22  Log the start time in dev   [SOL] [T5]
Goal:   Opening a dev build prints one line with the milliseconds until the tribute first appeared.
Read:   src/web/main.ts, src/app/startup.ts, src/platform/clock.ts
Change: src/web/main.ts
Do:     1. Count from page navigation start, which is zero for the monotonic clock. 2. After the first frame is drawn, print the startup line once. 3. Print nothing in release builds.
Check:  LOOK: run npm run build, open out/sher-choti.html with the browser console; one cold start line must show.
Expect: one line such as cold start: 420 ms
If stuck: Printing inside the frame loop without a flag repeats it thirty times a second.

### P018.23  Record the cold start baseline   [SOL] [T5]
Goal:   The baseline file holds the median of five cold starts and a two second budget.
Read:   docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Open the built page five times in fresh private windows and note each start line. 2. Write the median, the machine and the date under a heading Cold start. 3. State the budget of 2000 ms and that phone numbers are measured after the Android phase.
Check:  LOOK: open docs/BASELINE.md; the Cold start heading with five numbers and a median must be visible.
Expect: five measured numbers and their median
If stuck: Write only numbers you actually saw; never estimate a missing one.

### P018.24  Prove the launch order   [SOL] [T1]
Goal:   From launch, early touches stay on the tribute and a later touch reaches the title.
Read:   src/app/tribute.ts, src/app/title.ts, src/app/screens.ts
Change: test/app/tribute.test.ts
Do:     1. Write the test "launch: order" driving the screen stack from the start screen. 2. Touch at 500 ms and 2900 ms and expect tribute both times. 3. Touch at 3100 ms and expect title with nothing beneath it on the stack. 4. Also touch twice more on title and check nothing leaves it unasked.
Check:  npm run test:one -- "launch: order"
Expect: 1 pass, 0 fail
If stuck: Feed times by hand; do not wait with a real timer.

### P018.25  Phase gate: tribute and title   [SOL] [T2]
Goal:   Every success line of this phase points at real code or a real test, and the phase is marked Converged.
Read:   specs/P018/spec.md, specs/P018/tasks.md
Change: specs/P018/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new numbered lines at the end of the phase tasks file. 3. Write Converged and today's date at the top of that tasks file. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier pocket lines; new work goes only at the end of the list.

## Phase evidence

- `launch: order` and a timed Chromium run verified a fresh launch and a reload. The lamp, dedication and fiction notice precede the 3000 ms tap prompt. A touch before it cannot dismiss them. Credits use the same lamp.
- `title scene: no enemies` and the camera and flake tests cover the quiet first map. The 3D sentry and mountains settle beneath the snow. In Chromium, settled snow changed pixels with no extra WebGL draws. With WebGL disabled the same rendered portrait carries the snow, with the overhead map available if the still fails.
- Play reached the meadow. Three language taps spaced beyond the save delay made three profile writes and scheduled three Web Audio tones. Settings and Back returned to the title. The language, settings and screen checks in `test/app/title.test.ts` cover the actions independently.
- The unlock tests cover pointer and keyboard input on the shared mixer. The ad tests refuse protected screens, including the tribute and title, before the offline fake can act. There is no real ad provider.
- The cold-start run is in `docs/BASELINE.md`. The release window printed no timing line.
- Four cards required file-list repairs, logged in `docs/REPAIRS.md`. They account for the live scene, frame scheduler and controller wiring, and the existing platform test.

### P018.26  Keep Devanagari clusters together on the masthead   [SOL] [T5]
Goal:   The widened soldier portrait keeps the name, operation and footer legible in three languages.
Read:   src/render/valley/masthead.ts
Change: src/render/valley/masthead.ts
Do:     Keep the new lower ornament clear of the Play row and preserve natural spacing for Hindi combining forms while maintaining Latin title tracking.
Check:  LOOK: inspect the Hindi and Latin mastheads after the camera settles in Chromium.
Expect: clear clusters, inset letters, centered ornament and no collision with actions
If stuck: Apply letter spacing separately to the two title lines.
