Converged 2026-12-22

# P026 Result screens: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P026.01 [SOL] [T1] Define the result view type
- [x] P026.02 [SOL] [T1] Time the stars filling one by one
- [x] P026.03 [SOL] [T1] Cue a rising tone for each new star
- [x] P026.04 [SOL] [T1] Draw the three stars (repaired)
- [x] P026.05 [SOL] [T1] List the stats on a win
- [x] P026.06 [SOL] [T1] Add the stat label words (repaired)
- [x] P026.07 [SOL] [T1] Count the coins up
- [x] P026.08 [SOL] [T1] Draw the stats and coins (repaired)
- [x] P026.09 [SOL] [T1] Name the reward on the win screen
- [x] P026.10 [SOL] [T1] Choose the buttons on a win (repaired)
- [x] P026.11 [SOL] [T1] Name the win buttons in the screen list (repaired)
- [x] P026.12 [SOL] [T1] Turn a tap into a result action (repaired)
- [x] P026.13 [SOL] [T1] Add the double coins hook (repaired)
- [x] P026.26 [SOL] [T1] Give earned stars a rising three-note cue
- [x] P026.14 [SOL] [T5] Show the win screen after a mission (repaired)
- [x] P026.15 [SOL] [T1] Work out how far a lost run got (repaired)
- [x] P026.16 [SOL] [T1] Pick one tip from what hurt most (repaired)
- [x] P026.17 [SOL] [T1] Add the six tip lines (repaired)
- [x] P026.18 [SOL] [T1] Set the lost screen buttons (repaired)
- [x] P026.19 [SOL] [T1] Draw the lost screen (repaired)
- [x] P026.20 [SOL] [T5] Show the lost screen after a loss (repaired)
- [x] P026.21 [SOL] [T1] Spot a new best result
- [x] P026.22 [SOL] [T5] Show the best-ever marker (repaired)
- [x] P026.23 [SOL] [T1] Count first-time stars
- [x] P026.24 [SOL] [T5] Show the first-time star bonus (repaired)
- [x] P026.27 [SOL] [T1] Synchronize all result translations
- [x] P026.25 [SOL] [T2] Phase gate: converge phase 26

### P026.01  Define the result view type   [SOL] [T1]
Goal:   A pure function turns a run result into a won or lost view.
Read:   src/core/types.ts
Change: src/app/results.ts, test/app/results.test.ts
Do:     1. Write the test "results: a won run gives a won view": also a lost run gives a lost view. 2. Add ResultView, a union with kind "won" or "lost", holding mission, seconds, kills and damage taken. 3. Add resultView(run: RunResult): ResultView with no screen or storage access. 4. For won views also carry stars and coins, with coins passed in as a second argument.
Check:  npm run test:one -- "results: a won run"
Expect: 1 pass, 0 fail.
If stuck: If zero tests run, the test:one script does not include test/app; stop and report it.

### P026.02  Time the stars filling one by one   [SOL] [T1]
Goal:   A pure function says how many stars are filled after a given time.
Read:   src/app/results.ts
Change: src/app/results.ts, test/app/results.test.ts
Do:     1. Write the test "results: stars appear 0.4 s apart". 2. Add starsShown(stars, elapsed) that fills the first star at 0.4 s and one more every 0.4 s. 3. Never return more than the earned stars, and return 0 for negative time.
Check:  npm run test:one -- "results: stars appear"
Expect: 1 pass, 0 fail.
If stuck: Compare with a small margin, because adding frame times gives numbers like 0.7999.

### P026.03  Cue a rising tone for each new star   [SOL] [T1]
Goal:   Each newly filled star asks for one star sound with a higher pitch.
Read:   src/app/results.ts, design/sfx.json
Change: src/app/results.ts, test/app/results.test.ts
Do:     1. Write the test "results: each new star cues one rising tone". 2. Add starCues(before, after) returning one cue per newly filled star, with step 0, 1 or 2. 3. The caller plays the "star" sound and raises pitch by step; this function plays nothing.
Check:  npm run test:one -- "results: each new star"
Expect: 1 pass, 0 fail.
If stuck: A slow frame can fill two stars at once, so return both cues.

### P026.04  Draw the three stars   [SOL] [T1]
Goal:   A drawing function shows three star shapes, filled or empty, inside the stars panel.
Read:   src/render/draw.ts, design/screens.json
Change: src/render/result.ts, test/app/result-paint.test.ts
Do:     1. Write the test "results: stars are drawn": a fake context shows three shapes, filled ones matching the count. 2. Add drawStars(ctx, box, filled) in src/render/result.ts, drawing three stars by code. 3. Use PAL from draw.ts; empty stars are outlines, filled stars are solid. 4. Take the box as an argument so no position is written inside.
Check:  npm run test:one -- "results: stars are drawn"
Expect: 1 pass, 0 fail
If stuck: render may import only core, so pass plain numbers and never import from src/app.

### P026.05  List the stats on a win   [SOL] [T1]
Goal:   The won view gives three stat rows: kills, time and health lost.
Read:   src/app/results.ts, src/app/format.ts
Change: src/app/results.ts, test/app/results.test.ts
Do:     1. Write the test "results: win stats show kills, time and health lost". 2. Add statRows(view) returning label key and value text for each row. 3. Format time with clockText from src/app/format.ts. 4. Use keys result.kills, result.time and result.hurt.
Check:  npm run test:one -- "results: win stats"
Expect: 1 pass, 0 fail.
If stuck: 65 seconds must read 1:05, not 1:5.

### P026.06  Add the stat label words   [SOL] [T1]
Goal:   The stat labels exist in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, test/app/result-loss.test.ts
Do:     1. Write the test "results: stat labels": result.kills, result.time and result.hurt have three lines each. 2. Add result.kills as Dher, ढेर, Kills. 3. Add result.time as Samay, समय, Time. 4. Add result.hurt as Health gayi, हेल्थ गई, Health lost.
Check:  npm run test:one -- "results: stat labels"
Expect: 1 pass, 0 fail
If stuck: The order in every row is Hinglish, Hindi, English, and a swapped order shows the wrong language without any compile error.

### P026.07  Count the coins up   [SOL] [T1]
Goal:   A pure function gives the coin number to show at any moment after the stars.
Read:   src/app/results.ts
Change: src/app/results.ts, test/app/results.test.ts
Do:     1. Write the test "results: coins count up and stop at the total". 2. Add coinsShown(total, stars, elapsed) that starts after the last star and takes 1 second. 3. Return whole numbers only, never above total and never below 0.
Check:  npm run test:one -- "results: coins count up"
Expect: 1 pass, 0 fail.
If stuck: With zero stars the count must still start, so do not wait for a star that never fills.

### P026.08  Draw the stats and coins   [SOL] [T1]
Goal:   The stats list and coin number are drawn in their design boxes.
Read:   design/screens.json, src/render/result.ts
Change: src/render/result.ts, test/app/result-paint.test.ts
Do:     1. Write the test "results: rows and coins are written": a fake context gets labels, values and the coin number. 2. Add drawStatRows(ctx, box, rows) for translated pairs, labels left, values right, 50 px apart. 3. Add drawCoins(ctx, box, label, amount) for the coin panel. 4. Use the text helper from draw.ts and positions relative to the box.
Check:  npm run test:one -- "results: rows and coins"
Expect: 1 pass, 0 fail
If stuck: Receive translated strings as arguments; render code writes no words of its own.

### P026.09  Name the reward on the win screen   [SOL] [T1]
Goal:   A first win names what opened; a replay or a coin reward shows no unlocked line.
Read:   src/core/types.ts, src/app/results.ts, src/core/data/strings.ts
Change: src/app/results.ts, test/app/results.test.ts
Do:     1. Write the test "results: reward line shows only on a first win": a weapon, two saathi, coins and a replay. 2. Add rewardLine(reward, alreadyWon) returning the string keys to show, or null. 3. Find the name keys for weapons, passives and saathi in src/core/data/strings.ts and use exactly those; use menu.endless for endless. 4. In the test, assert every key returned exists in STRINGS with three non-empty languages. 5. Return null for coins, which only add to the coin total.
Check:  npm run test:one -- "results: reward line"
Expect: 1 pass, 0 fail.
If stuck: Mission 9 gives two saathi, so the result must allow two keys.

### P026.10  Choose the buttons on a win   [SOL] [T1]
Goal:   The won screen offers again, next, home and double coins, with next hidden on mission 20.
Read:   src/app/results.ts
Change: src/app/result-buttons.ts, test/app/result-buttons.test.ts
Do:     1. Write the test "results: won buttons change with the mission". 2. Add ButtonId as the union again, next, home, double. 3. Add buttonsFor(view, hasDoubleHook) returning the ids to show in screen order. 4. Leave out next for mission 20.
Check:  npm run test:one -- "results: won buttons"
Expect: 1 pass, 0 fail.
If stuck: Mission 21 is Endless and also has no next mission.

### P026.11  Name the win buttons in the screen list   [SOL] [T1]
Goal:   Every win button content in the screen list maps to one ButtonId.
Read:   design/screens.json, src/app/results.ts
Change: src/app/result-buttons.ts, test/app/result-buttons.test.ts
Do:     1. Write the test "results: every win button id exists": the win screen has all four mapped contents. 2. Add a map in results.ts from result.again, result.next, result.home and result.double to ButtonId. 3. Make sure the double button content is result.double, and move nothing.
Check:  npm run test:one -- "results: every win button"
Expect: 1 pass, 0 fail.
If stuck: Screen elements have no id field; the content value is the only name.

### P026.12  Turn a tap into a result action   [SOL] [T1]
Goal:   A tap on a visible win button returns that action, and elsewhere returns nothing.
Read:   src/app/screens.ts, src/app/results.ts, design/screens.json
Change: src/app/result-buttons.ts, test/app/result-buttons.test.ts
Do:     1. Write the test "results: a tap on a shown button returns its action". 2. Add resultTap(view, hasDoubleHook, point) using the hit test from screens.ts. 3. Return null for hidden buttons and empty space. 4. Return a ButtonId so the compiler lists every case the screen controller must handle.
Check:  npm run test:one -- "results: a tap on"
Expect: 1 pass, 0 fail.
If stuck: A hidden next button must not stay tappable, so filter by buttonsFor first and only then check the touch box.

### P026.13  Add the double coins hook   [SOL] [T1]
Goal:   The double coins button shows only when a caller gives a double coins action.
Read:   src/app/results.ts, src/core/data/strings.ts
Change: src/app/result-buttons.ts, test/app/result-buttons.test.ts
Do:     1. Write the test "results: double coins hides when no hook is given": and shows when one is given. 2. Add an optional onDouble function to the screen options and pass its presence to buttonsFor. 3. Add string result.double as Sikke double, सिक्के डबल, Double coins, unless it already exists. 4. Call no ad code here; phase 92 adds the ad.
Check:  npm run test:one -- "results: double coins hides"
Expect: 1 pass, 0 fail.
If stuck: The hook is only a callback, so this file must not import src/platform/ads.ts.

### P026.14  Show the win screen after a mission   [SOL] [T5]
Goal:   The won screen shows filling stars, stats, coins and buttons, and a won mission opens it.
Read:   src/web/main.ts, src/app/results.ts, src/render/result.ts
Change: src/web/main.ts, src/web/outcome.ts
Do:     1. On world status won, build the view with coins 0 and switch to the win screen, replacing the old drawing. 2. Each frame draw stars, stats, coins and reward line from elapsed time, playing star cues. 3. Route taps: again restarts; next and home go through afterResult, so ending cards still show. 4. Add a dev address option ?result=won that shows a sample won view.
Check:  LOOK: ?result=won after npm run build: stars fill one by one, Home leads home; and main.ts opens this screen in its won branch.
Expect: filling stars, working Home, won branch present
If stuck: Phase 30 fills the real coin amount, so do not invent a coin formula here.

### P026.15  Work out how far a lost run got   [SOL] [T1]
Goal:   A pure function says how far the player got, by mission kind.
Read:   src/core/types.ts, src/app/results.ts
Change: src/app/result-loss.ts, test/app/result-loss.test.ts
Do:     1. Write the test "results: how far depends on the mission kind": one case for every kind, and both rescue cases. 2. Add howFar(world) returning percent from 0 to 100. 3. Use time for survive and hold, stops for deliver, actual objectives for destroy, shields and the commander for boss, height for climb. 4. Count each pickup and return as one leg of a rescue. Reserve 100 percent for victory.
Check:  npm run test:one -- "results: how far"
Expect: 1 pass, 0 fail.
If stuck: Climbing goes up the screen, so progress rises as y falls from start to summit.

### P026.16  Pick one tip from what hurt most   [SOL] [T1]
Goal:   The lost view carries the tip for the largest damage source.
Read:   src/core/types.ts, src/app/results.ts
Change: src/app/result-loss.ts, test/app/result-loss.test.ts
Do:     1. Write the test "results: the tip follows the biggest hurt source". 2. Add tipKey(hurtBy) returning tip.touch, tip.bullet, tip.sniper, tip.shell or tip.rock. 3. Return tip.none when all sources are 0. 4. On a tie take the first in that order.
Check:  npm run test:one -- "results: the tip follows"
Expect: 1 pass, 0 fail.
If stuck: The source names are the HurtBy type in types.ts; the compiler should check all five.

### P026.17  Add the six tip lines   [SOL] [T1]
Goal:   Every tip key has a short line in three languages.
Read:   src/core/data/strings.ts, src/app/results.ts
Change: src/core/data/strings.ts, test/app/result-loss.test.ts
Do:     1. Write the test "results: every tip has three languages": each line under 60 characters. 2. Add tip.touch about keeping distance, tip.bullet about rocks, tip.sniper about leaving the red line. 3. Add tip.shell about leaving the red circle, tip.rock about standing behind big cover, tip.none about trying again. 4. Keep each line under 60 characters in each language.
Check:  npm run test:one -- "results: every tip"
Expect: 1 pass, 0 fail.
If stuck: Do not name any real place, unit or person in a tip.

### P026.18  Set the lost screen buttons   [SOL] [T1]
Goal:   The lost view offers only a big again button and home.
Read:   src/app/results.ts, design/screens.json
Change: src/app/result-buttons.ts, test/app/result-buttons.test.ts
Do:     1. Write the test "results: lost offers again and home only". 2. Make buttonsFor return again and home for a lost view, ignoring the double hook. 3. Make sure the lose buttons read result.again and result.home. 4. Keep again 500 by 130, the biggest button on the screen. 5. In the same test, assert that the again box in the screen list is larger than home.
Check:  npm run test:one -- "results: lost offers"
Expect: 1 pass, 0 fail.
If stuck: A lost view never shows next, even when the mission was won on an earlier run of the same mission.

### P026.19  Draw the lost screen   [SOL] [T1]
Goal:   The lost screen draws stats, how far and the tip in their boxes.
Read:   src/render/result.ts, design/screens.json
Change: src/render/result.ts, test/app/result-paint.test.ts
Do:     1. Write the test "results: lost screen is written": a fake context gets the rows, a percent row and the tip. 2. Add drawLost(ctx, boxes, rows, tipText) reusing drawStatRows. 3. Wrap the tip to two lines inside its 500 by 80 box. 4. Show how far as one more stat row ending in a percent sign.
Check:  npm run test:one -- "results: lost screen is"
Expect: 1 pass, 0 fail
If stuck: Hindi lines are taller, so leave space between the two tip lines and check that neither crosses the box edge.

### P026.20  Show the lost screen after a loss   [SOL] [T5]
Goal:   The lost screen shows a tip and a large Ek Baar Aur button, and a lost mission opens it.
Read:   src/web/main.ts, src/app/results.ts, src/render/result.ts
Change: src/web/main.ts, src/web/outcome.ts, src/core/data/strings.ts
Do:     1. On world status lost, build the lost view and switch to the lose screen. 2. Add string result.far in three languages and add the howFar row with it. 3. Route again to a restart and home through afterResult. 4. Extend the dev address option with ?result=lost.
Check:  LOOK: ?result=lost after npm run build: tip and largest Ek Baar Aur button, Home leads home; main.ts opens it in its lost branch.
Expect: tip, big button, working Home
If stuck: Keep the old Endless time heading if a mission 21 run ends here.

### P026.21  Spot a new best result   [SOL] [T1]
Goal:   The view knows whether this run beat the saved best for the mission.
Read:   src/app/save.ts, src/app/results.ts
Change: src/app/results.ts, test/app/results.test.ts
Do:     1. Write the test "results: a new best beats the saved time or kills": a first win, a better and a worse run. 2. Add newBest(previous, run) returning seconds, kills or null. 3. For survive and hold missions compare kills; otherwise compare time on a win only. 4. A first ever win counts as a new best.
Check:  npm run test:one -- "results: a new best"
Expect: 1 pass, 0 fail.
If stuck: Read the previous best before anything writes the new one.

### P026.22  Show the best-ever marker   [SOL] [T5]
Goal:   A marker sits beside the stat row that set a new best.
Read:   src/render/result.ts, src/web/main.ts, src/core/data/strings.ts
Change: src/render/result.ts, src/web/outcome.ts
Do:     1. Reuse result.improved for Naya record, नया रिकॉर्ड, New best. 2. Pass newBest from the saved data into the view before the save is updated. 3. Draw the marker beside the matching row only.
Check:  LOOK: ?result=won after npm run build: Naya record beside exactly one row; main.ts snapshots outcome with newBest before settlement.
Expect: one marker, and the call comes before the save
If stuck: Make the sample view in the dev option a new best so the marker can be seen.

### P026.23  Count first-time stars   [SOL] [T1]
Goal:   The won view knows how many stars are new and their bonus at 50 each.
Read:   src/app/save.ts, src/app/results.ts
Change: src/app/results.ts, test/app/results.test.ts
Do:     1. Write the test "results: only new stars show a bonus of 50 each". 2. Add newStarBonus(previousStars, stars) returning count and coins. 3. Return 0 when the run earns no more stars than before. 4. Only report the number; phase 30 pays it.
Check:  npm run test:one -- "results: only new stars"
Expect: 1 pass, 0 fail.
If stuck: Going from 1 star to 3 is two new stars, so 100 coins.

### P026.24  Show the first-time star bonus   [SOL] [T5]
Goal:   A bonus line appears under the coins when new stars were earned.
Read:   src/render/result.ts, src/web/main.ts, src/core/data/strings.ts
Change: src/web/outcome.ts, src/core/data/strings.ts
Do:     1. Add string result.newstars as Naye taare, नए तारे, New stars. 2. Pass the bonus into the won view before the save is updated. 3. Draw the line with count and coins only when the count is above 0.
Check:  LOOK: ?result=won after npm run build: a Naye taare line shows in the coin panel; main.ts snapshots outcome with newStarBonus before settlement.
Expect: bonus line, and the call comes before the save
If stuck: Keep the line inside the 500 by 110 coin panel next to the reward line.

### P026.25  Phase gate: converge phase 26   [SOL] [T2]
Goal:   Every success line of phase 26 points at code or a test, and the phase is marked Converged.
Read:   specs/P026/spec.md, specs/P026/tasks.md
Change: specs/P026/tasks.md
Do:     1. Walk the spec success list and point at the code or test for each line. 2. Append any missing work as new numbered lines at the end of tasks.md. 3. When nothing is missing, write Converged and the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no code or test behind it is missing work, so add a line instead of arguing it passes.

### P026.26  Give earned stars a rising three-note cue   [SOL] [T1]
Goal:   Play each star through the shared mute-aware mixer.
Read:   src/web/audio.ts, test/app/audio.test.ts
Change: src/web/audio.ts, test/app/audio.test.ts
Do:     Use the star recipe and raise both endpoints by a major third and fifth.
Check:  npm run test:one -- "audio: earned star"
Expect: One matching recipe and three rising sweeps.
If stuck: Keep the same indicators in both game views.

### P026.27  Synchronize all result translations   [SOL] [T1]
Goal:   Keep the shipped language data in step with the new captions and tips.
Read:   design/data.json
Change: design/data.json
Do:     Mirror new entries in the original order and compare all entries with the runtime dictionary.
Check:  npm run validate
Expect: The checked-in data matches and validates.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- Mission results take a snapshot before the save changes. The separate Endless report continues to compare survival time. The cards use zero coins until P030. New stars show their value without changing the wallet.
- A Chromium run from the title in English played Mission 1 through 11 upgrade choices and reached 397 kills and three stars at 3:00. One run was saved. The three star sweeps ended at 1320, 1650 and 1980 Hz. Restart reset the clock and XP. Captures of the developer sample at 399, 400, 800 and 1200 ms showed zero, one, two and three filled stars. Frame requests stopped at the last star.
- A second actual run fell at 1:19 with 60 kills and 44 percent completion. The one tip advised keeping distance. No star was saved and keyboard retry restored full health. All three languages showed the damage-specific tip, the large retry and the return to base in the loss sample.
- The best marker and first-win unlock appeared on a first victory. Neither appeared on a weaker repeat with three stars already saved. The bonus read 3 and +150 on first completion and disappeared on the repeat. The saved best caption remains distinct. All 11 new strings matched the language data.
- The result button tests cover both mission boundaries, the optional hook and hidden tap areas. No ad runs here. The campaign controls use the filtered design boxes. No hook is supplied by the game. The journal remains available on wins.
- The pure result, drawing, sound and progress checks passed. The pre-gate suite reported 660 passes, zero failures.
