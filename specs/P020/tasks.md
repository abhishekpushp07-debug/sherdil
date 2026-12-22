Converged 2026-12-22

# P020 Chowki (home): tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P020.01 [SOL] [T1] Summarise coins and stars for home
- [x] P020.02 [SOL] [T1] Lock Endless until mission 10 is won
- [x] P020.03 [SOL] [T1] Badge an unclaimed daily reward
- [x] P020.04 [SOL] [T1] Badge newly earned medals
- [x] P020.05 [SOL] [T1] Clear the medal badge when opened
- [x] P020.06 [SOL] [T1] Turn home buttons into actions
- [x] P020.07 [SOL] [T5] Draw the home screen
- [x] P020.08 [SOL] [T5] Lead from play to home
- [x] P020.26 [SOL] [T1] Label the return to the chowki in all languages
- [x] P020.09 [SOL] [T1] Return from a mission to home
- [x] P020.10 [SOL] [T1] Let the soldier be drawn in colours
- [x] P020.11 [SOL] [T1] Read the worn uniform colours
- [x] P020.12 [SOL] [T1] Turn the soldier slowly
- [x] P020.13 [SOL] [T5] Draw the large soldier (repaired)
- [x] P020.14 [SOL] [T1] Fill the coin bar
- [x] P020.15 [SOL] [T1] Fill the star bar
- [x] P020.16 [SOL] [T5] Draw the two badges
- [x] P020.17 [SOL] [T5] Send missions to the mission list
- [x] P020.18 [SOL] [T5] Open the screens not yet built
- [x] P020.19 [SOL] [T1] Handle the Endless button
- [x] P020.27 [SOL] [T1] Play distinct feedback on a locked button
- [x] P020.20 [SOL] [T5] Open endless and settings
- [x] P020.21 [SOL] [T1] Ask before leaving on back
- [x] P020.22 [SOL] [T1] Leave the app on yes
- [x] P020.23 [SOL] [T1] Refresh home on every return
- [x] P020.24 [SOL] [T0] Fit home labels in three languages
- [x] P020.28 [SOL] [T1] Synchronize the locked message and leave question
- [x] P020.29 [SOL] [T5] Keep keyboard navigation through the new home route
- [x] P020.25 [SOL] [T2] Phase gate: chowki home

### P020.01  Summarise coins and stars for home   [SOL] [T1]
Goal:   A pure function gives the coin count and the total stars from the save.
Read:   src/app/save.ts, design/screens.json
Change: src/app/home.ts, test/app/home.test.ts
Do:     1. Write the test "home totals: sum": coins, stars on three missions, maximum 60, and mission 21 ignored. 2. Add homeView(save, today) returning coins, stars and a maximum of 60. 3. Count only missions 1 to 20. 4. Keep the function pure, so the same save always gives the same view.
Check:  npm run test:one -- "home totals: sum"
Expect: 1 pass, 0 fail
If stuck: Mission 21 is Endless and gives no stars toward the sixty.

### P020.02  Lock Endless until mission 10 is won   [SOL] [T1]
Goal:   The home view says Endless is locked until mission 10 has at least one star.
Read:   src/app/home.ts
Change: src/app/home.ts, test/app/home.test.ts
Do:     1. Write the test "home lock: endless": no stars, mission 9 won, mission 10 won, and only mission 20 won. 2. Add endlessOpen to the home view. 3. Base it only on the stars of mission 10. 4. Test that winning mission 20 alone leaves the lock rule unchanged.
Check:  npm run test:one -- "home lock: endless"
Expect: 1 pass, 0 fail
If stuck: A mission 10 entry with zero stars means it was played but not won.

### P020.03  Badge an unclaimed daily reward   [SOL] [T1]
Goal:   The daily badge shows when today has not been claimed.
Read:   src/app/home.ts, src/platform/clock.ts, docs/SAVE_FORMAT.md
Change: src/app/home.ts, test/app/home.test.ts
Do:     1. Write the test "home badge: daily": never claimed, yesterday, today, and a last day after today. 2. Set dailyBadge when daily.lastDay is earlier than the today argument. 3. Take today from the platform clock in the caller, never inside this file. 4. Test that the badge clears right after today is stored as claimed.
Check:  npm run test:one -- "home badge: daily"
Expect: 1 pass, 0 fail
If stuck: If the phone date was turned back, lastDay is later than today; show no badge.

### P020.04  Badge newly earned medals   [SOL] [T1]
Goal:   The medal badge counts earned medals the player has not yet looked at.
Read:   src/app/home.ts
Change: src/app/home.ts, test/app/home.test.ts
Do:     1. Write the test "home badge: medals": no medals gives 0, and two medals with one seen gives 1. 2. Count medal ids whose medal: entry is missing from seen. 3. Add the count to the home view.
Check:  npm run test:one -- "home badge: medals"
Expect: 1 pass, 0 fail
If stuck: The seen list is shared with tutorials and story, so keep the medal: prefix.

### P020.05  Clear the medal badge when opened   [SOL] [T1]
Goal:   markMedalsSeen marks every earned medal as looked at and returns the same save when nothing is new.
Read:   src/app/home.ts, src/app/save.ts
Change: src/app/home.ts, test/app/home.test.ts
Do:     1. Write the test "home badge: cleared": the first call adds the entries and the second returns the same object. 2. Add markMedalsSeen(save) appending the missing medal: entries. 3. Return the same save when nothing is new, so a caller can skip the write.
Check:  npm run test:one -- "home badge: cleared"
Expect: 1 pass, 0 fail
If stuck: Do not change the medal dates while marking.

### P020.06  Turn home buttons into actions   [SOL] [T1]
Goal:   Every home button in the design maps to one typed action.
Read:   design/screens.json, src/app/screens.ts
Change: src/app/home.ts, test/app/home.test.ts
Do:     1. Write the test "home actions: all buttons" asserting none of the home buttons is unmapped. 2. Add the HomeAction union: missions, endless, shop, medals, records, daily, settings. 3. Add actionFor(content) from the string keys used in the design. 4. Return nothing for unknown content instead of guessing the nearest action.
Check:  npm run test:one -- "home actions: all buttons"
Expect: 1 pass, 0 fail
If stuck: Panels and bars are not buttons and map to nothing.

### P020.07  Draw the home screen   [SOL] [T5]
Goal:   Home shows two top bars, the soldier panel and seven buttons.
Read:   src/app/home.ts, design/screens.json, src/web/main.ts
Change: src/app/home.ts, src/web/main.ts
Do:     1. Add the home controller with enter, leave, action and draw. 2. Build the view from the save and today when entering. 3. Register it in main.ts so ?dev=1&screen=home uses it. 4. Draw every box from the design list, not by hand.
Check:  LOOK: after npm run build open out/sher-choti.html?dev=1&screen=home; two bars, the soldier panel and seven separate buttons show.
Expect: the full home layout
If stuck: Draw from the design list only; do not place buttons by hand in code.

### P020.08  Lead from play to home   [SOL] [T5]
Goal:   After the title and any story, play arrives at home.
Read:   src/web/main.ts, src/app/title.ts, src/app/story.ts
Change: src/web/main.ts, src/app/title.ts, test/app/home.test.ts
Do:     1. Write and run the test "home route: from play": the title play destination is home. 2. Change the single play destination to home, keeping the intro story in front. 3. Keep the language and settings buttons on the title as they are. 4. Replace the title with home on the stack.
Check:  LOOK: after npm run build pass the tribute and tap Play; after any story, the home screen with seven buttons shows.
Expect: home appears after Play
If stuck: Replace the title with home, so back on home asks to leave instead of returning.

### P020.09  Return from a mission to home   [SOL] [T1]
Goal:   A result screen exit goes to home, through the ending card for first wins of missions 10 and 20.
Read:   src/web/main.ts, src/app/home.ts, src/app/story.ts
Change: src/app/home.ts, src/web/main.ts, test/app/home.test.ts
Do:     1. Write the test "home route: from result": afterResult gives home for a loss; main.ts contains "RESULT_EXIT". 2. Export RESULT_EXIT as home from home.ts and pass it to afterResult in main.ts. 3. Replace down to home, so back never reopens a finished result.
Check:  npm run test:one -- "home route: from result"
Expect: 1 pass, 0 fail
If stuck: Use replace down to home, so back on home never reopens a finished result.

### P020.10  Let the soldier be drawn in colours   [SOL] [T1]
Goal:   drawSoldier accepts optional body and dark colours and looks the same without them.
Read:   src/render/draw.ts
Change: src/render/draw.ts, test/app/draw.test.ts
Do:     1. Write the test "draw: soldier colours": a fake context sees the given colours, and olive without them. 2. Add an optional last argument look with body and dark colour strings. 3. Use it for the pack, body and helmet, defaulting to the olive colours. 4. Leave existing callers unchanged.
Check:  npm run test:one -- "draw: soldier colours"
Expect: 1 pass, 0 fail
If stuck: The full uniform, gun and helmet look belongs to a later phase; add only these two.

### P020.11  Read the worn uniform colours   [SOL] [T1]
Goal:   A pure function returns the body and dark colours of a uniform by its id, read from the shop design, with the first uniform as the fallback.
Read:   src/app/home.ts, design/shop.json
Change: src/app/home.ts, test/app/home.test.ts
Do:     1. Write the test "home look: uniform" for jungle, snow and an unknown id. 2. Add uniformLook(id) reading body and dark from the shop design. 3. Fall back to the first uniform when the id is unknown. 4. Keep the colours as data; add no second colour table in code.
Check:  npm run test:one -- "home look: uniform"
Expect: 1 pass, 0 fail
If stuck: Colours in the design have no hash sign, so add it before drawing.

### P020.12  Turn the soldier slowly   [SOL] [T1]
Goal:   The facing angle grows with time and makes one full turn every eight seconds.
Read:   src/app/home.ts
Change: src/app/home.ts, test/app/home.test.ts
Do:     1. Write the test "home turn: 8 s" at 0, 2, 8 and 10 seconds. 2. Add faceAt(seconds) returning an angle from zero up to a full circle. 3. Use the time passed in only. 4. Check that the angle never reaches or passes a full circle.
Check:  npm run test:one -- "home turn: 8 s"
Expect: 1 pass, 0 fail
If stuck: Angles are in radians, matching the face value used in play.

### P020.13  Draw the large soldier   [SOL] [T5]
Goal:   The soldier stands six times normal size in the middle panel, turning.
Read:   src/app/home.ts, src/render/draw.ts
Change: src/app/home.ts, src/web/main.ts, src/web/valley.ts
Do:     1. Save the canvas, move to the panel centre and scale by six. 2. Call drawSoldier at zero, zero with faceAt, no band, not carrying and the worn colours. 3. Restore the canvas. 4. Check that he stays inside the 400 by 400 panel at every angle.
Check:  LOOK: after npm run build open ?dev=1&screen=home; a large soldier in the worn colours turns slowly inside the panel.
Expect: a big turning soldier inside the panel
If stuck: Scaling before moving puts him far off screen, so translate first.

### P020.14  Fill the coin bar   [SOL] [T1]
Goal:   homeBars gives the coin bar text with Indian comma grouping.
Read:   src/app/home.ts, src/app/format.ts
Change: src/app/home.ts, test/app/home.test.ts
Do:     1. Write the test "home bars: coins": 0 gives 0 and 1234567 gives 12,34,567. 2. Add homeBars(save) returning coinText made with numberText from format.ts. 3. Feed it into the coins bar with a small coin disc, centred in the box.
Check:  npm run test:one -- "home bars: coins"
Expect: 1 pass, 0 fail
If stuck: numberText already groups the Indian way, so write no second grouping function.

### P020.15  Fill the star bar   [SOL] [T1]
Goal:   starBar gives the stars out of sixty and a fill in proportion.
Read:   src/app/home.ts, src/app/screens.ts
Change: src/app/home.ts, test/app/home.test.ts
Do:     1. Write the test "home bars: stars": 0, 30 and 60 stars, and a fill never above 1. 2. Add starBar(stars) returning the text and a fill from 0 to 1. 3. Feed both into the stars bar element.
Check:  npm run test:one -- "home bars: stars"
Expect: 1 pass, 0 fail
If stuck: Clamp the fill, so an odd save cannot draw past the bar.

### P020.16  Draw the two badges   [SOL] [T5]
Goal:   A red dot sits on the daily button and a numbered dot on the medals button when waiting.
Read:   src/app/home.ts, src/render/draw.ts, design/screens.json
Change: src/app/home.ts
Do:     1. After drawing the buttons, add a dot at the top right corner of daily when dailyBadge is set. 2. Add a dot with the count on medals when it is above zero. 3. Show 9+ for larger counts.
Check:  LOOK: ?dev=1&screen=home, import a save with one unseen medal and no daily claim; both bars show numbers and both badge dots show.
Expect: filled bars and two badge dots
If stuck: Take the corner from the design box so a moved button keeps its badge.

### P020.17  Send missions to the mission list   [SOL] [T5]
Goal:   The missions button opens the existing mission list and back returns home.
Read:   src/app/home.ts, src/web/main.ts
Change: src/app/home.ts, test/app/home.test.ts, src/web/main.ts
Do:     1. Write and run the test "home nav: missions": the missions action pushes missions. 2. Return that command from the controller. 3. Show the prototype mission list for that screen until the mission list phase replaces it. 4. Make its back button pop to home, and change nothing else there.
Check:  LOOK: run "home nav: missions" (1 pass), build, Play to home, tap Missions then back; the list shows, then home.
Expect: list opens and back returns home
If stuck: Winning from that list must still go through the story check for missions 10 and 20.

### P020.18  Open the screens not yet built   [SOL] [T5]
Goal:   Shop, medals, records and daily each open a heading with a back button.
Read:   src/app/home.ts, src/app/screens.ts, design/screens.json
Change: src/app/home.ts, test/app/home.test.ts, src/web/main.ts
Do:     1. Write and run the test "home nav: four screens": each button pushes its id and medals runs markMedalsSeen. 2. Return those commands, writing the save only if markMedalsSeen changed it. 3. Register one shared placeholder controller that draws the title and back only.
Check:  LOOK: run "home nav: four screens" (1 pass), build, from home open shop, medals, records and daily; each shows a heading, and back returns home.
Expect: four headings, each returns home
If stuck: Draw only heading and back, not design parts that need data not built yet.

### P020.19  Handle the Endless button   [SOL] [T1]
Goal:   homePress returns a locked line and sound while Endless is locked, and a push of endless when open.
Read:   src/app/home.ts, src/core/data/strings.ts
Change: src/app/home.ts, test/app/home.test.ts, src/core/data/strings.ts
Do:     1. Write the test "home press: endless": both lock states, and home.endless.locked has three languages. 2. Add string home.endless.locked, saying to win mission 10 first. 3. Add homePress returning the line and sound name "locked", or a push of endless. 4. Draw the button grey while locked.
Check:  npm run test:one -- "home press: endless"
Expect: 1 pass, 0 fail
If stuck: Name the sound only; main.ts plays it in the next pocket.

### P020.20  Open endless and settings   [SOL] [T5]
Goal:   Open Endless starts mission 21, locked Endless says why, and settings opens and returns home.
Read:   src/app/home.ts, src/web/main.ts
Change: src/app/home.ts, test/app/home.test.ts, src/web/main.ts
Do:     1. Write and run the test "home nav: settings and endless": both destinations. 2. Return a push of settings for the settings button. 3. In main.ts start mission 21 for endless, and show the line and play the sound when locked.
Check:  LOOK: tap Endless on a new save: the locked line shows; import stars on mission 10, tap Endless: a mission starts; then settings and back: home.
Expect: locked line, Endless run, settings returns home
If stuck: Endless takes its loadout from the save the same way the other missions do.

### P020.21  Ask before leaving on back   [SOL] [T1]
Goal:   The home back action opens the leave question, and a second back or no closes it.
Read:   src/app/home.ts, src/app/screens.ts, src/core/data/strings.ts
Change: src/app/home.ts, test/app/home.test.ts, src/core/data/strings.ts
Do:     1. Write the test "home leave: asks": back opens, back again closes, no closes, buttons behind are blocked. 2. Add string home.leave.ask in three languages. 3. Add homeBack(state) with those rules and draw the question with menu.yes and menu.no.
Check:  npm run test:one -- "home leave: asks"
Expect: 1 pass, 0 fail
If stuck: A second back means no, or a double press closes the app by accident.

### P020.22  Leave the app on yes   [SOL] [T1]
Goal:   Yes flushes any waiting change and then calls the exit hook, and back on home reaches the question.
Read:   src/app/home.ts, src/web/main.ts
Change: src/app/home.ts, test/app/home.test.ts, src/web/main.ts
Do:     1. Write the test "home leave: yes": fake flush then exit in order, none on no; main.ts contains "homeBack(". 2. On yes call the flush hook, then the exit hook, then close the question. 3. In main.ts send watchBack to homeBack on home; make exit do nothing in the browser.
Check:  npm run test:one -- "home leave: yes"
Expect: 1 pass, 0 fail
If stuck: A browser tab cannot close itself; the Android phase fills the exit hook.

### P020.23  Refresh home on every return   [SOL] [T1]
Goal:   Coming back from another screen shows the new coins, stars, uniform and badges.
Read:   src/app/home.ts, src/app/router.ts
Change: src/app/home.ts, test/app/home.test.ts
Do:     1. Write the test "home refresh: return" changing the save between leave and enter. 2. Rebuild the view whenever home becomes the top screen again. 3. Keep no copy of the save inside the controller. 4. Test that a new daily claim removes the badge on return.
Check:  npm run test:one -- "home refresh: return"
Expect: 1 pass, 0 fail
If stuck: dispatch calls enter again after a pop, so rebuild the view there.

### P020.24  Fit home labels in three languages   [SOL] [T0]
Goal:   The text fit tool reports no overflow for home strings, the locked line or the leave question.
Read:   tools/text-fit.ts, design/screens.json, src/core/data/strings.ts
Change: tools/text-fit.ts, design/screens.json, src/core/data/strings.ts
Do:     1. Make the tool also measure home.endless.locked and home.leave.ask at width 600. 2. Run the tool and read only the home lines. 3. Shorten a long label before changing any box, then run again.
Check:  node tools/text-fit.ts
Expect: no overflow lines for home
If stuck: Two buttons share a row, so widening one will overlap its neighbour.

### P020.25  Phase gate: chowki home   [SOL] [T2]
Goal:   Every success line of this phase points at real code or a real test, and the phase is marked Converged.
Read:   specs/P020/spec.md, specs/P020/tasks.md
Change: specs/P020/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new numbered lines at the end of the phase tasks file. 3. Write Converged and today's date at the top of that tasks file. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier pocket lines; new work goes only at the end of the list.

### P020.26  Label the return to the chowki in all languages   [SOL] [T1]
Goal:   The result exit button names its new destination.
Read:   src/core/data/strings.ts, design/data.json
Change: src/core/data/strings.ts, design/data.json
Do:     Add menu.home to the game and the exported translation table.
Check:  node --input-type=module -e "import {STRINGS} from './src/core/data/strings.ts';import assert from 'node:assert/strict';import data from './design/data.json' with {type:'json'};assert.deepEqual(STRINGS,data.strings);assert.equal(STRINGS['menu.home'].length,3);"
Expect: zero exit, three translations
If stuck: Keep menu.missions separate from the chowki key.

### P020.27  Play distinct feedback on a locked button   [SOL] [T1]
Goal:   The existing audio mixer can play the locked cue.
Read:   src/web/audio.ts, test/app/audio-unlock.test.ts
Change: src/web/audio.ts, test/app/audio-unlock.test.ts
Do:     Add a short falling tone and prove it schedules a voice through the unlocked mixer.
Check:  node --test test/app/audio-unlock.test.ts
Expect: no failures, exactly one additional scheduled voice
If stuck: The locked feedback is a tone rather than a sampled field sound.

### P020.28  Synchronize the locked message and leave question   [SOL] [T1]
Goal:   The exported game table contains the same home labels as the live game.
Read:   design/data.json, src/core/data/strings.ts
Change: design/data.json
Do:     Mirror both new home rows.
Check:  node --input-type=module -e "import {STRINGS} from './src/core/data/strings.ts';import assert from 'node:assert/strict';import data from './design/data.json' with {type:'json'};assert.deepEqual(STRINGS,data.strings);"
Expect: exact match
If stuck: Only add the two missing prompt rows.

### P020.29  Keep keyboard navigation through the new home route   [SOL] [T5]
Goal:   Keyboard players can pass from title to story, home, mission list and briefing.
Read:   src/web/main.ts, src/app/screens.ts
Change: src/web/main.ts
Do:     Use the same button bounds and navigation path as a tap. Give Tab and arrows visible focus. Pause the portrait when motion is reduced or when a still is being used.
Check:  LOOK: press Enter through the story to the home controls, move focus and return to Missions. Open a briefing with Enter.
Expect: visible focus, no second input, mission 1 reachable with the keyboard
If stuck: Keep story and tribute ahead of generic menu handling.

## Phase evidence

- The home refresh test re-entered after changing the balance, stars, medal marks and daily state. Chromium rendered 12,34,567 and a 9+ badge. Medals were marked only once.
- The live chowki scene uses the shared WebGL renderer, the equipped uniform palette and an eight-second turn. The standalone turn check covered 73 poses and three draw calls. Reduced motion holds the pose. The static WebP on devices without WebGL uses the default uniform.
- Browser navigation covered the mission list, settings, all four local summary rooms, Back, and the confirmed leave prompt. The rooms are read-only. Shop transactions, daily claims, online scoring and new medals are future features.
- An eligible profile started Endless. A locked profile stayed at the chowki with the requirement and one tone. Back, No and the browser Yes closed the dialog. Touches behind it were blocked. The hook test proved the save flush precedes exit.
- All 381 measured translations fit, including the six prompt translations. Tab and arrow focus and keyboard-only passage to Mission 1 were checked.
- P020.13 added the two live renderer integration files. Extra pockets cover the home label, sound cue, translation mirror and keyboard path.
