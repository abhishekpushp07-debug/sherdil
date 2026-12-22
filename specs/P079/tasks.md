Converged 2026-12-22

# P079 Comfort and access: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P079.01 [SOL] [T1] Define the comfort settings and defaults
- [x] P079.02 [ASTRA] [T1] Add comfort to the save as version 2 (repaired)
- [x] P079.03 [SOL] [T1] Repair bad comfort values on load
- [x] P079.04 [SOL] [T1] Give danger circles a dashed outline
- [x] P079.05 [SOL] [T1] Give sniper aim lines the same cue
- [x] P079.06 [SOL] [T1] Calm the screen shake when asked
- [x] P079.07 [SOL] [T1] Hand comfort choices to the frame drawing (repaired)
- [x] P079.08 [SOL] [T1] Scale HUD text to 115 percent (repaired)
- [x] P079.09 [SOL] [T5] Make room for the larger HUD text (repaired)
- [x] P079.10 [SOL] [T1] Mirror the pause button for left hands
- [x] P079.11 [SOL] [T1] Draw and touch the mirrored pause button (repaired)
- [x] P079.12 [SOL] [T1] Write the contrast calculation
- [x] P079.13 [SOL] [T1] List every HUD text colour pair
- [x] P079.14 [SOL] [T1] Fix the colour pairs that fail contrast (repaired)
- [x] P079.15 [SOL] [T1] Keep blinking under three per second
- [x] P079.16 [SOL] [T1] Check every other pulse and flash (repaired)
- [x] P079.17 [SOL] [T1] Choose how long hold-to-skip takes (repaired)
- [x] P079.18 [SOL] [T1] Use the chosen hold time in the story (repaired)
- [x] P079.19 [SOL] [T1] Make vibration fully optional (repaired)
- [x] P079.20 [SOL] [T1] Format numbers in the chosen style (repaired)
- [x] P079.21 [SOL] [T1] Show numbers in that style everywhere (repaired)
- [x] P079.22 [SOL] [T1] Add the comfort words in three languages (repaired)
- [x] P079.23 [SOL] [T1] Add the comfort section to settings (repaired)
- [x] P079.24 [SOL] [T1] Bind the rows and test they apply (repaired)
- [x] P079.26 [SOL] [T1] Check old slot guards and settings contracts
- [x] P079.27 [SOL] [T1] Preserve full radio text at both digit settings
- [x] P079.28 [SOL] [T1] Route both camera settings and the pause hit target
- [x] P079.29 [SOL] [T1] Keep the 3D locator clear when timers move
- [x] P079.30 [SOL] [T1] Preserve music and the pause binding on the comfort route
- [ ] P079.25 [SOL] [T2] Phase gate: prove phase 79 is done

### P079.01  Define the comfort settings and defaults   [SOL] [T1]
Goal:   Five comfort choices are one small piece of data with defaults that change nothing.
Read:   docs/SAVE_FORMAT.md
Change: src/render/comfort.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: defaults change nothing". 2. Add Comfort with lessShake, bigText, leftPause, holdSkip and numbers. 3. Make holdSkip short, normal or long, and numbers latin or hindi. 4. Export DEFAULT_COMFORT as false, false, false, normal and latin.
Check:  npm run test:one -- "comfort: defaults change"
Expect: 1 pass, 0 fail
If stuck: Vibration already has its own field in the save, so do not add it again.

### P079.02  Add comfort to the save as version 2   [ASTRA] [T1]
Goal:   An old save loads with all progress kept and default comfort choices added.
Read:   src/app/save.ts, docs/SAVE_FORMAT.md, src/render/comfort.ts
Change: docs/SAVE_FORMAT.md, src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save migrate: v1 gains default comfort". 2. Add comfort to the Save type and newSave, and set the version to 2. 3. Add the migrate step 1 to 2, treat only versions above 2 as newer, and raise old newer-version tests to 3. 4. Update the format document to match.
Check:  npm run test:one -- "save migrate: v1 gains"
Expect: 1 pass, 0 fail
If stuck: Older save tests expect version 1; update only their expected version, never their progress values.

### P079.03  Repair bad comfort values on load   [SOL] [T1]
Goal:   A damaged comfort entry falls back field by field without losing the save.
Read:   src/app/save.ts, src/render/comfort.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save comfort: bad fields fall back one by one". 2. In validate, keep each comfort field only when its type and value are allowed. 3. Use the default for a missing or wrong field. 4. Check a comfort entry that is text instead of an object.
Check:  npm run test:one -- "save comfort: bad fields"
Expect: 1 pass, 0 fail
If stuck: Copy field by field so unknown extra fields are dropped.

### P079.04  Give danger circles a dashed outline   [SOL] [T1]
Goal:   An enemy blast warning is readable by shape: dashed ring and growing fill.
Read:   src/render/draw.ts
Change: src/render/draw.ts, test/app/fake-canvas.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: enemy circle is dashed and fill grows" with a fake canvas. 2. Set a dash pattern for the outline of enemy blast circles only. 3. Keep our own circles solid and reset the dash afterwards. 4. Check the inner fill radius at half and full fuse.
Check:  npm run test:one -- "comfort: enemy circle is"
Expect: 1 pass, 0 fail
If stuck: A dash left set would make every later line in the frame dashed.

### P079.05  Give sniper aim lines the same cue   [SOL] [T1]
Goal:   An enemy aim line is dashed and grows thicker as the shot nears.
Read:   src/render/draw.ts, src/core/types.ts, src/core/data/enemies.ts
Change: src/render/draw.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: aim line is dashed and thickens". 2. Draw the aim line with a dash pattern. 3. Raise its width from 2 to 5 as the aim time runs out. 4. Reset the dash after the line.
Check:  npm run test:one -- "comfort: aim line is"
Expect: 1 pass, 0 fail
If stuck: Read the full aim time from the enemy table; do not change any rule file.

### P079.06  Calm the screen shake when asked   [SOL] [T1]
Goal:   A tested function gives no shake when less shake is on, and drawWorld moves the frame through it.
Read:   src/render/fx.ts, src/render/draw.ts, src/render/comfort.ts
Change: src/render/comfort.ts, src/render/draw.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: less shake cuts movement". 2. Add shakeOffset(shake, less) returning 0 when less is on. 3. Use it where drawWorld moves the frame, passing false for now; pocket 7 passes the saved choice. 4. Keep the red hurt edge, so hits are still noticed.
Check:  npm run test:one -- "comfort: less shake cuts"
Expect: 1 pass, 0 fail
If stuck: If effects moved to their own file, the move of the frame may still sit in drawWorld.

### P079.07  Hand comfort choices to the frame drawing   [SOL] [T1]
Goal:   drawWorld takes the comfort choices, and the game loop passes the saved ones every frame.
Read:   src/render/draw.ts, src/app/loop.ts, src/render/comfort.ts
Change: src/render/draw.ts, src/web/main.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: drawWorld accepts comfort": less shake gives no movement, and loop.ts passes save.comfort. 2. Add a last parameter comfort to drawWorld with DEFAULT_COMFORT as default and give it to shakeOffset. 3. Pass the saved choices from the drawWorld call in loop.ts. 4. Read the value each frame, so a changed setting applies at once.
Check:  npm run test:one -- "comfort: drawWorld accepts"
Expect: 1 pass, 0 fail
If stuck: Read the save value each frame rather than copying it at mission start.

### P079.08  Scale HUD text to 115 percent   [SOL] [T1]
Goal:   With larger text on, every HUD word and number is 15 percent bigger.
Read:   src/render/hud.ts, src/render/draw.ts, src/render/comfort.ts
Change: src/render/comfort.ts, src/render/hud.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: big text is 1.15 times", also recording drawHud font sizes on the fake canvas. 2. Add hudSize(base, big) in hud.ts returning the rounded size. 3. Give drawHud a last comfort parameter and pass it from drawWorld. 4. Use hudSize for every text call in hud.ts and leave world labels alone.
Check:  npm run test:one -- "comfort: big text is"
Expect: 1 pass, 0 fail
If stuck: A base size of 20 must give 23; missed text calls stay small and look odd.

### P079.09  Make room for the larger HUD text   [SOL] [T5]
Goal:   With larger text on, no HUD word overlaps another in any of the three languages.
Read:   tools/peek.ts, src/render/hud.ts, design/screens.json
Change: src/render/field-panels.ts, tools/peek.ts
Do:     1. Add a tools/peek.ts case "bighud": one delivery mission HUD with bigText on, drawn once per language side by side. 2. Where words collide, widen the box or move the line a few pixels. 3. Shrink only the radio line if it cannot fit. 4. Keep the layout unchanged when the setting is off.
Check:  LOOK: run node tools/peek.ts bighud and open out/peek.png: in all three languages no HUD word overlaps another.
Expect: three HUDs with every word inside its box
If stuck: Hindi text is taller, so check the radio panel and the top bar first.

### P079.10  Mirror the pause button for left hands   [SOL] [T1]
Goal:   A pure function gives the pause and timer boxes for either hand.
Read:   src/render/hud.ts, src/render/comfort.ts
Change: src/render/comfort.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: left pause mirrors the box". 2. Add mirrorX(x, width, on) returning 720 minus x minus width when on. 3. Add pauseBoxes(left) giving the pause box and timer list position with sides swapped. 4. Check that mirroring twice gives the start value; drawing changes in pocket 11.
Check:  npm run test:one -- "comfort: left pause mirrors"
Expect: 1 pass, 0 fail
If stuck: The timer list sits on the left today, so it must move right or they overlap.

### P079.11  Draw and touch the mirrored pause button   [SOL] [T1]
Goal:   With left pause on, the button appears on the left and works there.
Read:   src/render/hud.ts, src/web/main.ts, src/render/comfort.ts
Change: src/render/hud-edge.ts, src/render/navigation.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: a left touch pauses when mirrored". 2. Draw the pause button and timer list in drawHud from pauseBoxes(comfort.leftPause). 3. Give hudHit a leftPause argument using the same boxes, and pass the saved value from main.ts. 4. Check the old place no longer pauses when mirrored, and keep the health bar clear.
Check:  npm run test:one -- "comfort: a left touch"
Expect: 1 pass, 0 fail
If stuck: Drawing and touch must use the same function, or the button moves only on screen.

### P079.12  Write the contrast calculation   [SOL] [T1]
Goal:   A function gives the contrast between two colours, including see-through panels.
Read:   src/render/draw.ts
Change: src/render/comfort.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: contrast black on white is 21". 2. Add contrast(front, back) using the standard relative brightness formula. 3. Add blend(colour, alpha, under) for a see-through panel. 4. Check white on white gives 1. 5. Check that the order of the two colours does not change the answer.
Check:  npm run test:one -- "comfort: contrast black on"
Expect: 1 pass, 0 fail
If stuck: Convert each colour channel to linear light before weighting it.

### P079.13  List every HUD text colour pair   [SOL] [T1]
Goal:   One table holds each HUD text colour with its background, and a test computes every ratio.
Read:   src/render/hud.ts, src/render/comfort.ts
Change: src/render/comfort.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: every HUD pair has a ratio". 2. Export HUD_PAIRS listing text colour and real background for every HUD text. 3. Blend see-through panels over white snow, the hardest case. 4. Assert each pair gives a number from 1 to 21 and do not require 4.5 yet.
Check:  npm run test:one -- "comfort: every HUD pair"
Expect: 1 pass, 0 fail
If stuck: White on saffron and light green will be low; the next pocket fixes them.

### P079.14  Fix the colour pairs that fail contrast   [SOL] [T1]
Goal:   All HUD text reaches 4.5 to 1 against its own background.
Read:   src/render/hud.ts, src/render/comfort.ts
Change: src/render/comfort.ts, src/render/field-header.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: HUD pairs reach 4.5", over HUD_PAIRS, and require every drawHud text colour to be listed. 2. Darken each failing background, or use dark text on it. 3. Keep red for danger and green for safe. 4. Make the drawing use the same colours as HUD_PAIRS.
Check:  npm run test:one -- "comfort: HUD pairs reach"
Expect: 1 pass, 0 fail
If stuck: Change the HUD uses only; the shared palette also colours the world.

### P079.15  Keep blinking under three per second   [SOL] [T1]
Goal:   The hold zone outline blinks through blinkOn, which flashes only twice a second.
Read:   src/render/draw.ts, src/render/comfort.ts
Change: src/render/comfort.ts, src/render/draw.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: blink stays under 3 per second", also checking draw.ts calls blinkOn for the hold zone. 2. Add blinkOn(seconds) that turns on twice per second. 3. Use it for the hold zone outline, which now blinks too fast. 4. Count the changes over ten seconds in the test.
Check:  npm run test:one -- "comfort: blink stays under"
Expect: 1 pass, 0 fail
If stuck: One flash is one on plus one off, so two per second means four changes.

### P079.16  Check every other pulse and flash   [SOL] [T1]
Goal:   The red hurt edge restarts at most once in 0.34 seconds, and the heartbeat pulses once a second.
Read:   src/render/fx.ts, src/render/hud.ts, test/app/comfort.test.ts
Change: src/render/fx.ts, test/app/comfort-options.test.ts, test/app/fx.test.ts
Do:     1. Write the test "comfort: hurt edge does not strobe", feeding rapid hurt events and counting heartbeat over 90 ticks. 2. In fx.ts do not restart the hurt glow within 0.34 seconds of its last start. 3. Keep the glow strength and length unchanged.
Check:  npm run test:one -- "comfort: hurt edge does"
Expect: 1 pass, 0 fail
If stuck: Rapid hits can restart the red edge many times a second.

### P079.17  Choose how long hold-to-skip takes   [SOL] [T1]
Goal:   Three choices set the hold time: half a second, one second or two.
Read:   src/render/comfort.ts
Change: src/render/comfort.ts, test/app/comfort-options.test.ts
Do:     1. Write the test "comfort: skip times are 0.5, 1 and 2 seconds". 2. Add skipSeconds(choice) with a switch over short, normal and long. 3. Add skipProgress(held, choice) from 0 to 1. 4. Check progress never goes above 1.
Check:  npm run test:one -- "comfort: skip times are"
Expect: 1 pass, 0 fail
If stuck: Normal must stay one second, the time the story cards use today.

### P079.18  Use the chosen hold time in the story   [SOL] [T1]
Goal:   Story cards skip only after the hold time chosen in the save.
Read:   src/app/story.ts, src/web/main.ts, src/render/comfort.ts
Change: src/app/story.ts, src/web/main.ts, test/app/comfort-options.test.ts
Do:     1. Write the test "comfort: a long choice needs two seconds to skip". 2. Let tick and release in story.ts take the hold milliseconds instead of the fixed 1000. 3. In main.ts pass skipSeconds of the saved choice and draw a bar from skipProgress while held. 4. A release before the hold time still goes to the next card.
Check:  npm run test:one -- "comfort: a long choice"
Expect: 1 pass, 0 fail
If stuck: Older story tests use 1000 ms, so keep that as the default argument.

### P079.19  Make vibration fully optional   [SOL] [T1]
Goal:   Every vibration in main.ts goes through one buzz function that does nothing when switched off.
Read:   src/platform/haptics.ts, src/web/main.ts, src/app/save.ts
Change: src/platform/haptics.ts, src/web/main.ts, test/app/comfort-options.test.ts
Do:     1. Write the test "comfort: vibration off never buzzes", also checking main.ts calls haptics only through buzz. 2. Add buzz(haptics, on, milliseconds) in haptics.ts that does nothing when off. 3. Send every vibration in main.ts through it with the saved switch. 4. Check that one buzz happens with the switch on.
Check:  npm run test:one -- "comfort: vibration off never"
Expect: 1 pass, 0 fail
If stuck: Some phones have no vibration, so the call must never throw.

### P079.20  Format numbers in the chosen style   [SOL] [T1]
Goal:   Numbers show Indian grouping with either English or Hindi digits.
Read:   src/render/comfort.ts
Change: src/render/comfort.ts, test/app/comfort-options.test.ts
Do:     1. Write the test "comfort: 125000 shows as 1,25,000". 2. Add formatNumber(value, style) with Indian comma grouping. 3. For hindi style replace each digit with its Devanagari digit. 4. Check zero, a clock time and a five digit number.
Check:  npm run test:one -- "comfort: 125000 shows as"
Expect: 1 pass, 0 fail
If stuck: Write the grouping yourself; phone language settings give different results on different phones.

### P079.21  Show numbers in that style everywhere   [SOL] [T1]
Goal:   Kills, clock and health on the HUD follow the chosen number style.
Read:   src/render/hud.ts, src/render/comfort.ts, test/app/comfort.test.ts
Change: src/render/field-header.ts, src/render/hud.ts, test/app/comfort.test.ts
Do:     1. Write the test "comfort: HUD kills use hindi digits", also checking the clock and health. 2. Send every number drawn in drawHud through formatNumber with comfort.numbers. 3. Keep the clock colon and leave saved values as plain numbers.
Check:  npm run test:one -- "comfort: HUD kills use"
Expect: 1 pass, 0 fail
If stuck: Mission ids used by the code must never be turned into text with Hindi digits.

### P079.22  Add the comfort words in three languages   [SOL] [T1]
Goal:   Every comfort label and choice has Hinglish, Hindi and English text.
Read:   src/core/data/strings.ts
Change: design/data.json, src/core/data/strings.ts, test/app/comfort-options.test.ts
Do:     1. Write the test "comfort: words in three languages" for every new key, with labels under 24 characters. 2. Add settings.comfort and keys for less shake, larger text, left pause, skip hold and numbers. 3. Add keys for short, normal, long, English digits and Hindi digits. 4. Write each as Hinglish, Hindi, English.
Check:  npm run test:one -- "comfort: words in three"
Expect: 1 pass, 0 fail
If stuck: Only add rows; changing an existing string can break other screens.

### P079.23  Add the comfort section to settings   [SOL] [T1]
Goal:   The design has a five row comfort screen, and the settings comfort button maps to opening it.
Read:   design/screens.json, src/app/settings.ts, test/app/settings.test.ts
Change: design/screens.json, src/app/settings.ts, test/app/comfort-options.test.ts
Do:     1. Write the test "comfort: screen list has five rows", also asserting actionFor(settings.comfort) pushes the comfort screen. 2. Add a comfort screen with title, five rows and a back button. 3. Add the settings.comfort button in free space above the version line. 4. Add its action in settings.ts so every settings button still has one.
Check:  npm run test:one -- "comfort: screen list has"
Expect: 1 pass, 0 fail
If stuck: The older test fails if any settings button lacks an action.

### P079.24  Bind the rows and test they apply   [SOL] [T1]
Goal:   The game opens the comfort screen, and each row changes, saves and reloads.
Read:   src/app/settings.ts, src/web/main.ts, src/app/save.ts
Change: src/app/settings.ts, src/web/main.ts, test/app/comfort-options.test.ts
Do:     1. Write the test "comfort: each row writes the save", with a reload, also checking main.ts registers the comfort screen. 2. Add toggleComfort(save, row) returning a new save with the next value. 3. Register the comfort controller in main.ts, showing each row with its value. 4. Save through the saver after each change.
Check:  npm run test:one -- "comfort: each row writes"
Expect: 1 pass, 0 fail
If stuck: Return a new object, so the old save kept as backup is not changed.

### P079.25  Phase gate: prove phase 79 is done   [SOL] [T2]
Goal:   Every success line of the spec points at code or a test, and the phase is marked Converged.
Read:   specs/P079/spec.md, specs/P079/tasks.md
Change: specs/P079/tasks.md
Do:     1. Walk the success list of the spec and point at the code or test for each line. 2. Append any missing work as new lines at the end of the tasks file. 3. Mark the phase Converged with today's date. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier pocket lines; add new ones after the last.

## Verification

- P079.04–.05 check dashed enemy warnings and a widening aim line against a solid friendly outline. V007.13–.14 exercise the actual 3D materials, twelve gaps cut through all three rim layers, the range endpoint and three lock times in valley-effects.test.ts. The colour is redundant.
- P079.06–.11 and .20–.21 cover gesture placement, large labels, number formatting and camera motion. The large HUD was inspected in all three languages. Repeated screen captures before and after the scrim adjustment matched their respective reference sheets. The optional digit choice leaves time separators and numeric world state intact.
- P079.12–.14 audit sixteen HUD pairs over white snow, including urgent, shielded and power states. The minimum computed ratio was 5.86 to 1. P079.15–.16 check two warning cycles per second and stop rapid repeat hits resetting the hurt pulse. These are component checks. Composite flashes across all devices have not had a clinical safety assessment.
- P079.17–.19 and .22–.24 cover the hold options, silent haptics, words and controls. The Settings to Comfort flow at 360 × 640 wrote all five options to storage and restored them after a browser reload. P079.01–.03 cover versions 0, 1, 2 and protected newer data, including exact old backup bytes, field repair, import and cold restart with progress.

### P079.26  Check old slot guards and settings contracts   [SOL] [T1]
Goal:   Protect newer data and all original controls when adding the settings destination.
Read:   test/app/storage.test.ts, test/app/screens.test.ts, test/app/settings.test.ts
Change: test/app/storage.test.ts, test/app/screens.test.ts, test/app/settings.test.ts
Do:     Exercise both slots, reset handling, repeat damage and screen order.
Check:  node --test test/app/storage.test.ts test/app/screens.test.ts test/app/settings.test.ts
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P079.27  Preserve full radio text at both digit settings   [SOL] [T1]
Goal:   Keep the complete radio call in large text across all locales.
Read:   src/render/field-objective.ts, src/render/field-panels.ts, test/app/comfort-radio.test.ts
Change: src/render/field-objective.ts, src/render/field-panels.ts, test/app/comfort-radio.test.ts
Do:     Draw every campaign and endless radio key in both digit styles and compare recombined words.
Check:  npm run test:one -- "comfort radio: every caption"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

### P079.28  Route both camera settings and the pause hit target   [SOL] [T1]
Goal:   Read fresh choices for the HUD in every camera.
Read:   src/render/draw.ts, src/web/main.ts, src/web/valley.ts
Change: src/render/draw.ts, src/web/main.ts, src/web/valley.ts
Do:     Follow both render branches from the browser to the overlay. Check the saved pause side is used when drawing and hit testing.
Check:  LOOK: inspect valley.play, drawWorld, overlay, drawPauseButton and hudHit at dispatch.
Expect: The same saved options reach both renderers and both pause paths
If stuck: Keep the same indicators in both game views.

### P079.29  Keep the 3D locator clear when timers move   [SOL] [T1]
Goal:   Moving timers must leave bearings readable in both cameras.
Read:   src/render/valley/overlay.ts, test/app/comfort.test.ts
Change: src/render/valley/overlay.ts, test/app/comfort.test.ts
Do:     Mirror the frame and arrow exclusion area. Check the relative position of an eastern contact on each side.
Check:  npm run test:one -- "comfort: the 3D locator"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

### P079.30  Preserve music and the pause binding on the comfort route   [SOL] [T1]
Goal:   Changing comfort should keep the settings score playing and move the pause touch target.
Read:   src/app/music-choice.ts, test/app/music-choice.test.ts, test/app/hud.test.ts
Change: src/app/music-choice.ts, test/app/music-choice.test.ts, test/app/hud.test.ts
Do:     Bind Comfort to Chowki and verify that the pause handler reads the current saved side before joystick input.
Check:  node --test test/app/hud.test.ts test/app/music-choice.test.ts
Expect: All checks pass
If stuck: Keep the same indicators in both game views.
