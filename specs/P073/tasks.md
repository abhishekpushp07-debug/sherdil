Converged 2026-12-22

# P073 The flag and the endings: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P073.01 [SOL] [T1] Time the flag scene
- [x] P073.02 [SOL] [T1] Walk the soldier to the top
- [x] P073.03 [SOL] [T5] Draw the peak scene
- [x] P073.04 [SOL] [T5] Raise the pole and unfold the flag
- [x] P073.05 [SOL] [T5] Stop the snow as the flag opens
- [x] P073.06 [SOL] [T1] Sound one long tone
- [x] P073.07 [SOL] [T1] Run the flag screen controller
- [x] P073.08 [SOL] [T1] Open the flag after winning mission 10
- [x] P073.09 [SOL] [T1] Prove the flag stays upright
- [x] P073.10 [SOL] [T1] Prove the flag never touches ground
- [x] P073.11 [SOL] [T5] Show the first ending card (repaired)
- [x] P073.12 [SOL] [T1] Show the homecoming card after mission 20
- [x] P073.13 [SOL] [T5] Check the ending cards in three languages
- [x] P073.14 [SOL] [T1] Show Part 2 cards after first mission 10 win
- [x] P073.15 [SOL] [T1] Mark the Part 2 cards as seen
- [x] P073.16 [SOL] [T1] Time the credits roll
- [x] P073.17 [SOL] [T1] Draw the credits roll
- [x] P073.18 [SOL] [T1] Roll credits after the homecoming card
- [x] P073.19 [SOL] [T5] Add replay buttons to credits (repaired)
- [x] P073.20 [SOL] [T1] Make replay change nothing
- [x] P073.21 [SOL] [T1] Block ads during the endings (repaired)
- [x] P073.22 [SOL] [T1] Allow skip only after two seconds
- [x] P073.23 [SOL] [T1] Apply the skip wait to cards and credits (repaired)
- [x] P073.24 [SOL] [T1] Test every ending trigger
- [x] P073.26 [SOL] [T5] Give the summit scene a heading and legible ending type
- [x] P073.25 [SOL] [T2] Phase gate: the flag and the endings

### P073.01  Time the flag scene   [SOL] [T1]
Goal:   Pure functions give the flag scene's stages for any time and allow skipping from 2 seconds.
Read:   design/screens.json
Change: src/app/endings.ts, test/app/endings.test.ts
Do:     1. Write the test "flag: unfold takes two seconds" in test/app/endings.test.ts. 2. Add flagPose(t): walk 0 to 3 s, pole 3 to 4.5, unfold 4.5 to 6.5. 3. Return numbers from 0 to 1 for walk, pole and cloth, plus done at 8 s. 4. Add canSkip(t), true from 2 seconds, and assert 1.9 is false and 2 is true.
Check:  npm run test:one -- "flag: unfold takes two seconds"
Expect: 1 pass, 0 fail
If stuck: Use seconds, not frames, so every phone shows the same speed.

### P073.02  Walk the soldier to the top   [SOL] [T1]
Goal:   The soldier's position moves steadily from the slope to the flag spot and stops.
Read:   src/app/endings.ts
Change: src/app/endings.ts, test/app/endings.test.ts
Do:     1. Write the test "flag: soldier walks to the top" in test/app/endings.test.ts. 2. Add soldierPoint(t) from x 320 y 860 up to x 320 y 560 by walk progress. 3. Assert he never moves after 3 seconds.
Check:  npm run test:one -- "flag: soldier walks to the top"
Expect: 1 pass, 0 fail
If stuck: Screen y grows downward, so walking up means y gets smaller.

### P073.03  Draw the peak scene   [SOL] [T5]
Goal:   A peek picture of the flag scene shows a snow peak, sunrise band, saathi and the walking soldier.
Read:   src/render/stills.ts, src/app/endings.ts, tools/peek.ts
Change: src/render/flag.ts, tools/peek.ts
Do:     1. Add drawFlagScene(c, t) inside the box 40, 160, 640, 760 in src/render/flag.ts. 2. Draw sunrise band and peak with simple shapes, matching the end1 still. 3. Draw the soldier from soldierPoint and three saathi standing behind. 4. Add a flag-scene case to tools/peek.ts taking the time in seconds.
Check:  LOOK: run node tools/peek.ts flag-scene 2 and open out/peek.png: soldier climbing a peak under orange sky.
Expect: a peak, a sunrise and a soldier walking up
If stuck: The screen is not registered yet, so look at it through the peek tool.

### P073.04  Raise the pole and unfold the flag   [SOL] [T5]
Goal:   The peek picture at 7 seconds shows an upright flag, saffron on top, above the peak.
Read:   src/render/stills.ts, src/app/endings.ts, src/render/flag.ts
Change: src/render/flag.ts
Do:     1. Draw the pole height from the pole progress. 2. Draw saffron, white and green bands with the navy wheel, scaled by cloth progress. 3. Keep the cloth's lower edge well above the peak while it climbs.
Check:  LOOK: run node tools/peek.ts flag-scene 7 and open out/peek.png: upright flag, saffron on top, wheel in white.
Expect: a clean upright flag with the wheel in the white band
If stuck: Scale all three bands together, never one colour alone.

### P073.05  Stop the snow as the flag opens   [SOL] [T5]
Goal:   Peek pictures show snow early in the scene and none once the flag is open.
Read:   src/render/flag.ts, src/app/endings.ts, tools/peek.ts
Change: src/render/flag.ts
Do:     1. Draw falling streaks in the scene from the time value. 2. Fade their opacity to zero during the unfold. 3. Draw none after 6.5 seconds.
Check:  LOOK: run node tools/peek.ts flag-scene 2, then flag-scene 7: out/peek.png has snow first, none second.
Expect: snow at the start and a still sky at the end
If stuck: No snow may be drawn over the flag cloth.

### P073.06  Sound one long tone   [SOL] [T1]
Goal:   toneDue is true once as the unfold starts, and the game can play the tiranga tone.
Read:   design/sfx.json, src/web/audio.ts, src/app/endings.ts
Change: src/app/endings.ts, test/app/endings.test.ts, src/web/audio.ts
Do:     1. Write the test "flag: one long tone": step 0 to 8 s and expect toneDue true once. 2. With a fake globalThis.AudioContext, assert play("tiranga") creates a sound source. 3. Add toneDue(prevT, t), true only when the step crosses 4.5 seconds. 4. If SFX lacks tiranga, copy that row from design/sfx.json; add no new row.
Check:  npm run test:one -- "flag: one long tone"
Expect: 1 pass, 0 fail.
If stuck: The sound table is fixed at forty rows, so reuse the tiranga tone.

### P073.07  Run the flag screen controller   [SOL] [T1]
Goal:   The flag controller plays its tone once, ignores early taps and finishes on a tap when done.
Read:   src/web/main.ts, src/app/endings.ts, src/render/flag.ts
Change: src/app/flag.ts, test/app/flag.test.ts, src/web/main.ts
Do:     1. Write the test "flag: controller plays the tone once" with a recording play function and small time steps. 2. Add createFlag(play) with enter, update, draw using drawFlagScene, and tap. 3. Assert a tap at 1 s does nothing and a tap after 8 s reports done; use canSkip. 4. Register it in main.ts under screen id flag, passing the real play.
Check:  npm run test:one -- "flag: controller plays"
Expect: 1 pass, 0 fail.
If stuck: Reset elapsed time on enter, or a replay starts at the end.

### P073.08  Open the flag after winning mission 10   [SOL] [T1]
Goal:   Winning mission 10 marks its ending seen, and main.ts opens the flag screen before the result.
Read:   src/web/main.ts, src/app/endings.ts, src/app/story.ts
Change: src/app/endings.ts, test/app/endings.test.ts, src/web/main.ts
Do:     1. Write the test "endings: flag comes before the result"; also assert main.ts contains afterWin(. 2. Add endingFor(missionId, won) returning none, flag or homecoming. 3. Add afterWin(missionId, won, save) returning show and save, using markStory(save, "end10") for flag. 4. In main.ts write that save, then push the flag screen over the result.
Check:  npm run test:one -- "endings: flag comes before"
Expect: 1 pass, 0 fail
If stuck: Marking end10 keeps the older card rule from showing it again.

### P073.09  Prove the flag stays upright   [SOL] [T1]
Goal:   A test proves the three bands keep their order, saffron highest, at every moment.
Read:   src/app/endings.ts, src/render/flag.ts, test/app/endings.test.ts
Change: src/app/endings.ts, test/app/endings.test.ts, src/render/flag.ts
Do:     1. Write the test "flag: saffron on top and upright" in test/app/endings.test.ts. 2. Add flagBands(t) returning three rectangles with colour names, and use it in flag.ts. 3. Assert saffron y is less than white y, which is less than green y. 4. Assert each left edge is the pole, and flag.ts contains flagBands( and no rotate(.
Check:  npm run test:one -- "flag: saffron on top and upright"
Expect: 1 pass, 0 fail
If stuck: This is Izzat rule 7; never tilt the cloth for a waving effect.

### P073.10  Prove the flag never touches ground   [SOL] [T1]
Goal:   A test proves the lowest edge of the cloth is always above the peak surface.
Read:   src/app/endings.ts, src/render/flag.ts, test/app/endings.test.ts
Change: src/app/endings.ts, test/app/endings.test.ts, src/render/flag.ts
Do:     1. Write the test "flag: cloth never touches the ground" in test/app/endings.test.ts. 2. Add GROUND_Y for the peak top and use it when flag.ts draws the peak. 3. Sample flagBands every tenth second; each green band ends above GROUND_Y or has no height. 4. Assert no band reaches the text box at y 960, and flag.ts contains GROUND_Y.
Check:  npm run test:one -- "flag: cloth never touches the ground"
Expect: 1 pass, 0 fail
If stuck: While the pole is still short the cloth must be absent, not lying down.

### P073.11  Show the first ending card   [SOL] [T5]
Goal:   After the flag, one card shows the morning line under the finished picture.
Read:   src/app/flag.ts, design/screens.json, src/web/main.ts
Change: src/app/flag.ts, src/web/main.ts
Do:     1. Show story.end1 in the text box listed for screen flag. 2. Keep the scene visible above the text and do not cover the flag. 3. Let a tap move on once skipping is allowed.
Check:  LOOK: ?dev=1, import missions 1 to 9 won, start mission 10, press v: line sits below flag.
Expect: the card text under the flag, not over it
If stuck: The v key wins a mission in dev mode only.

### P073.12  Show the homecoming card after mission 20   [SOL] [T1]
Goal:   Winning mission 20 marks its card seen, and main.ts shows it before the result.
Read:   src/web/main.ts, src/app/endings.ts, src/app/story.ts
Change: src/app/endings.ts, test/app/endings.test.ts, src/web/main.ts
Do:     1. Write the test "endings: homecoming comes before the result". 2. Make afterWin show end20 for a mission 20 win and mark it with markStory. 3. Assert setFor then returns nothing for that win, so leaving the result shows no card. 4. In main.ts push the story controller with set end20 over the result.
Check:  npm run test:one -- "endings: homecoming comes before"
Expect: 1 pass, 0 fail
If stuck: The story phase already owns this card; only its moment changes.

### P073.13  Check the ending cards in three languages   [SOL] [T5]
Goal:   Both ending lines fit their boxes in Hinglish, Hindi and English.
Read:   design/screens.json, src/core/data/strings.ts, src/app/story.ts
Change: design/screens.json, src/core/data/strings.ts
Do:     1. Run npm run build and open ?dev=1 with a finished save imported. 2. Replay the story from credits, and win mission 10 with key v, in each language. 3. Enlarge only the text box if a line is cut. 4. Shorten a line only if the larger box still overflows.
Check:  LOOK: in Hindi, replay the story from credits and press v on mission 10: nothing is cut off.
Expect: whole sentences inside their boxes
If stuck: Devanagari needs taller lines than Latin text.

### P073.14  Show Part 2 cards after first mission 10 win   [SOL] [T1]
Goal:   The first mission 10 win shows the Part 2 cards after the flag.
Read:   src/app/endings.ts, src/app/story.ts, src/web/main.ts
Change: src/app/endings.ts, test/app/endings.test.ts, src/web/main.ts
Do:     1. Write the test "endings: part two cards after first win"; also assert main.ts contains part2Due(. 2. Add part2Due(save): true when setFor for a mission 11 play returns part2. 3. Assert true for a new finished-mission-10 save and false once story.part2 is seen. 4. In main.ts, when the flag reports done and part2Due, show the part2 story set.
Check:  npm run test:one -- "endings: part two cards after first win"
Expect: 1 pass, 0 fail
If stuck: The story file already uses the marker story.part2; add no new marker.

### P073.15  Mark the Part 2 cards as seen   [SOL] [T1]
Goal:   Once the Part 2 cards close, they are marked seen and never offered again.
Read:   src/app/endings.ts, src/app/story.ts, src/web/main.ts
Change: src/app/endings.ts, test/app/endings.test.ts, src/web/main.ts
Do:     1. Write the test "endings: part two cards show once"; also assert main.ts contains markPart2(. 2. Add markPart2(save) returning markStory(save, "part2"). 3. Assert part2Due is then false and the marker appears once after two calls. 4. In main.ts call it when the last card closes or is skipped, then write the save.
Check:  npm run test:one -- "endings: part two cards show once"
Expect: 1 pass, 0 fail
If stuck: Skipping counts as seen.

### P073.16  Time the credits roll   [SOL] [T1]
Goal:   One function gives the roll's position and says when it has finished.
Read:   src/app/endings.ts
Change: src/app/endings.ts, test/app/endings.test.ts
Do:     1. Write the test "credits: roll moves up and ends" in test/app/endings.test.ts. 2. Add creditsRoll(t, height) moving up 60 px a second from the screen bottom. 3. Set done when the last line has left the top. 4. Assert the start is off screen, the middle is visible and the end is done.
Check:  npm run test:one -- "credits: roll moves up and ends"
Expect: 1 pass, 0 fail
If stuck: Keep it a pure function; the screen only draws what it returns.

### P073.17  Draw the credits roll   [SOL] [T1]
Goal:   The credits screen rolls the tribute, the fiction note and Made with respect.
Read:   src/app/credits.ts, src/app/endings.ts, src/web/main.ts
Change: src/app/credits.ts, test/app/credits.test.ts, src/web/main.ts
Do:     1. Write the test "credits: roll draws three lines" with a fake context at two times. 2. Assert app.tribute, app.fiction and credits.respect are written, higher at the later time. 3. Draw those three at creditsRoll positions, keeping the back button still. 4. Pass the frame time from main.ts to the credits controller.
Check:  npm run test:one -- "credits: roll draws"
Expect: 1 pass, 0 fail.
If stuck: No real name may appear anywhere in the credits.

### P073.18  Roll credits after the homecoming card   [SOL] [T1]
Goal:   endingNext leads homecoming to credits and credits back to result, and main.ts uses it.
Read:   src/app/endings.ts, src/web/main.ts, src/app/stack.ts
Change: src/app/endings.ts, test/app/endings.test.ts, src/web/main.ts
Do:     1. Write the test "endings: homecoming leads to credits then result"; also assert main.ts contains endingNext(. 2. Add endingNext(step): homecoming gives credits, credits gives result. 3. Assert with stack.ts that replace then pop leaves the result screen on top. 4. In main.ts replace the card with credits, and pop when the roll ends or back is pressed.
Check:  npm run test:one -- "endings: homecoming leads"
Expect: 1 pass, 0 fail
If stuck: Use replace, so back never returns to the card.

### P073.19  Add replay buttons to credits   [SOL] [T5]
Goal:   Credits show a flag button after mission 10 and a homecoming button after 20.
Read:   design/screens.json, src/app/credits.ts, src/core/data/strings.ts
Change: design/screens.json, src/app/credits.ts, test/app/credits.test.ts
Do:     1. Add two buttons on screen credits with string keys in three languages. 2. Show the flag button only when save.stars has 10, homecoming only with 20. 3. Return a navigation result for each button; the next pocket opens them.
Check:  LOOK: ?dev=1&screen=credits: no replay buttons on a new save, two after importing a finished one.
Expect: two replay buttons under the text
If stuck: A new save must show neither button.

### P073.20  Make replay change nothing   [SOL] [T1]
Goal:   replayPlan sends each replay button to its ending and back to credits, and main.ts uses it.
Read:   src/app/endings.ts, src/web/main.ts, src/app/credits.ts
Change: src/app/endings.ts, test/app/endings.test.ts, src/web/main.ts
Do:     1. Write the test "endings: replay returns to credits"; also assert main.ts contains replayPlan(. 2. Add replayPlan(button): flag or story card end2, each returning to credits. 3. In main.ts push that screen and pop when done, calling no save write or markStory. 4. Skip the Part 2 cards on this path.
Check:  npm run test:one -- "endings: replay returns"
Expect: 1 pass, 0 fail.
If stuck: The story controller already has a replay mode that marks nothing.

### P073.21  Block ads during the endings   [SOL] [T1]
Goal:   canShowAd answers no for flag, story and credits.
Read:   src/platform/ads.ts, test/app/endings.test.ts
Change: src/platform/ads.ts, test/app/ads.test.ts, test/app/endings.test.ts
Do:     1. Write the test "ads: never on flag, story or credits" in test/app/endings.test.ts. 2. Assert canShowAd is false for those three ids and for tribute and title. 3. Add credits to NO_AD_SCREENS; add no second rule.
Check:  npm run test:one -- "ads: never on flag, story or credits"
Expect: 1 pass, 0 fail
If stuck: The refusal list already exists beside canShowAd.

### P073.22  Allow skip only after two seconds   [SOL] [T1]
Goal:   Credits opened by an ending ignore taps and back for the first two seconds.
Read:   src/app/credits.ts, src/app/endings.ts, src/web/main.ts
Change: src/app/credits.ts, test/app/credits.test.ts, src/web/main.ts
Do:     1. Write the test "credits: ending roll waits two seconds"; also assert main.ts contains fromEnding. 2. Give the credits controller a fromEnding option that uses canSkip before any action. 3. Assert back does nothing at 1.9 s and works at 2 s; without the option it works at once. 4. Set fromEnding in main.ts when an ending opens credits.
Check:  npm run test:one -- "credits: ending roll waits"
Expect: 1 pass, 0 fail.
If stuck: Credits opened from settings must still close at once.

### P073.23  Apply the skip wait to cards and credits   [SOL] [T1]
Goal:   Ending and Part 2 cards shown after a win ignore taps and holds for two seconds.
Read:   src/app/story.ts, src/app/endings.ts, src/web/main.ts
Change: src/app/story.ts, src/web/main.ts, test/app/story.test.ts
Do:     1. Write the test "endings: cards wait two seconds"; also assert main.ts contains waitMs. 2. Give the story controller an option waitMs, default 0, restarted on each new card. 3. Assert with 2000 that a tap and a hold do nothing before two seconds. 4. In main.ts pass 2000 for cards shown after a win only.
Check:  npm run test:one -- "endings: cards wait"
Expect: 1 pass, 0 fail.
If stuck: Intro cards and replays keep waitMs at 0, so their older tests still pass.

### P073.24  Test every ending trigger   [SOL] [T1]
Goal:   A test proves only a won mission 10 or 20 starts an ending.
Read:   src/app/endings.ts, test/app/endings.test.ts
Change: test/app/endings.test.ts, src/app/endings.ts
Do:     1. Write the test "endings: only wins of 10 and 20 trigger" in test/app/endings.test.ts. 2. Loop over missions 1 to 21, won and lost, and assert endingFor's kind. 3. Expect flag only for a won 10 and homecoming only for a won 20. 4. Change endingFor only if the test fails.
Check:  npm run test:one -- "endings: only wins of 10 and 20 trigger"
Expect: 1 pass, 0 fail
If stuck: Endless is id 21 and must always return none.

### P073.25  Phase gate: the flag and the endings   [SOL] [T2]
Goal:   Every success line of this phase points at code or a test, and the phase is marked Converged.
Read:   specs/P073/spec.md, specs/P073/tasks.md
Change: specs/P073/tasks.md
Do:     1. Walk each success line in spec.md and point at the code or test that meets it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line without a pointer is missing work, so add a new pocket line for it.

### P073.26  Give the summit scene a heading and legible ending type   [SOL] [T5]
Goal:   Match the story heading, with room for the full line in all three languages.
Read:   src/app/flag.ts
Change: src/app/flag.ts
Do:     Use the mission title and the existing story caption box, leaving its top well below the flag.
Check:  LOOK: From Credits replay the summit in English, Hindi and Hinglish.
Expect: No letters cross the picture, the button or the screen edge.
If stuck: Keep the same indicators in both game views.

## Verification

- The summit geometry in `src/app/endings.ts` drives `src/render/flag.ts` and `src/render/valley/summit-mast.ts`. The lower edge stays at least 166 logical pixels above the crest. The reveal preserves the saffron, white and green order. No snow crosses the cloth.
- `part2Due` and `markPart2` use the existing story key. The browser win check led to Part 2, stored the marker, and returned to the unlock queue. Credit replays left the entire stored profile unchanged.
- `test/app/endings.test.ts` covers the ad exclusions, all win and loss triggers and replay plans. The result is recorded once before either ending. The Menu and Credits paths stay offline.
- `test/app/flag.test.ts`, `test/app/credits.test.ts` and `test/app/story.test.ts` cover the first two seconds, held input and the next card. The post-win skip checks also passed in Chromium with a controlled clock. The sequence was started by the development win key.
- Inspected the live WebGL ascent, grip, unfold and full flag. Compared the fallback at two and seven seconds. Both final texts and replay controls fit English, Hindi and Hinglish in the browser at 450 × 800.
