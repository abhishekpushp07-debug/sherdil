# P060 Mission 9: Aakhri Chadhai: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P060.01 [SOL] [T1] Check the mission record
- [x] P060.02 [SOL] [T1] Check the map is fair
- [x] P060.03 [SOL] [T1] Test the goal rule here
- [x] P060.04 [SOL] [T1] Test the weather here
- [x] P060.05 [SOL] [T1] Test the first ten seconds of arrivals (repaired)
- [x] P060.06 [SOL] [T1] Test crates and radio times
- [x] P060.26 [SOL] [T1] Fit the first radio warning within sixty code points
- [x] P060.07 [SOL] [T1] Check the four strings
- [x] P060.08 [SOL] [T1] Test the brief for this mission
- [x] P060.09 [SOL] [T1] Test the stars here (repaired)
- [x] P060.10 [SOL] [T1] Test the reward on first win (repaired)
- [x] P060.11 [SOL] [T1] Test the coins paid (repaired)
- [x] P060.12 [SOL] [T1] Test which record board it posts to (repaired)
- [x] P060.13 [SOL] [T1] Choose its music
- [x] P060.14 [SOL] [T1] Test the lose-screen tip here (repaired)
- [x] P060.15 [SOL] [T1] Check first-time lines fire here (repaired)
- [x] P060.16 [SOL] [T1] Test the reference run (repaired)
- [x] P060.27 [SOL] [T1] Keep the summit visible through the overhead approach
- [x] P060.17 [ASTRA] [T5] Bench the whole mission (repaired)
- [x] P060.18 [SOL] [T5] Look at three pictures of the run
- [x] P060.21 [SOL] [T1] Re-set the star targets (repaired)
- [x] P060.23 [SOL] [T1] Run the izzat check (repaired)

## Pending phone playtest

The owner has not supplied three phone runs. Keep tuning, the verdict and convergence open. Check the no-data star rule and respect independently.

- [ ] P060.19 [YOU] [T5] Ask the owner to play it
- [ ] P060.20 [ASTRA] [T5] Turn his answers into changes
- [ ] P060.22 [ASTRA] [T2] Apply the agreed changes
- [ ] P060.24 [SOL] [T5] Write the as-built note
- [ ] P060.25 [SOL] [T2] Phase gate: Mission 9: Aakhri Chadhai

### P060.01  Check the mission record   [SOL] [T1]
Goal:   A test proves mission 9 in the code equals the design table.
Read:   src/core/data/missions.ts
Change: test/rules/mission-09.test.ts
Do:     1. Create test/rules/mission-09.test.ts and write the test "m9: record matches design". 2. Read design/data.json in the test with JSON.parse (never open it yourself) and compare size, start, goal, weather, waves, placed enemies, boxes, crates, scale and most-alive. 3. Change nothing; if a value differs, stop and report it.
Check:  npm run test:one -- "m9: record matches design"
Expect: 1 pass, 0 fail
If stuck: Obstacles are generated from the seed 1999 x mission id; compare the generated list.

### P060.02  Check the map is fair   [SOL] [T1]
Goal:   A test proves nothing blocks the start, the goal or a box on the Aakhri Chadhai map.
Read:   src/core/data/missions.ts
Change: test/rules/mission-09.test.ts
Do:     1. Write the test "m9: map is fair". 2. Assert no solid obstacle is within 150 px of the start, any goal point, any box or any placed enemy. 3. Assert every obstacle and box lies inside the map.
Check:  npm run test:one -- "m9: map is fair"
Expect: 1 pass, 0 fail
If stuck: Wire and ice are not solid and may be near the start.

### P060.03  Test the goal rule here   [SOL] [T1]
Goal:   A test proves that on this mission crossing the top line wins.
Read:   src/core/goals.ts, src/core/data/missions.ts
Change: test/rules/mission-09.test.ts
Do:     1. Write the test "m9: goal". 2. Place the soldier one step below the summit line and step upward; assert the status is won. 3. Use seed 7 and no waves so nothing else decides the result.
Check:  npm run test:one -- "m9: goal"
Expect: 1 pass, 0 fail
If stuck: Copy the mission and empty its waves; never change the shared record.

### P060.04  Test the weather here   [SOL] [T1]
Goal:   A test proves the rockfall of this mission use their written values.
Read:   src/core/goals.ts, src/core/combat.ts
Change: test/rules/mission-09.test.ts
Do:     1. Write the test "m9: weather". 2. Assert rockfall is every 2, damage 22, speed 200. 3. Rockfall: with waves emptied, run 10 seconds and assert at least one shot with side rock appeared.
Check:  npm run test:one -- "m9: weather"
Expect: 1 pass, 0 fail
If stuck: Values live in the mission record, not in the weather code.

### P060.05  Test the first ten seconds of arrivals   [SOL] [T1]
Goal:   A test proves the first enemies arrive as in the reference run.
Read:   src/core/foes.ts, src/core/bot.ts
Change: test/rules/mission-09.test.ts
Do:     1. Write the test "m9: first arrivals". 2. Create the world with expectedLoadout and seed 1999, note the highest enemy id at tick 0, then step 300 ticks with botInput. 3. Count by kind every enemy with a higher id; assert the counts equal runs[9].buckets[0] in design/data.json (today {"sipahi": 6}).
Check:  npm run test:one -- "m9: first arrivals"
Expect: 1 pass, 0 fail
If stuck: Warm-up makes the first 40 seconds slower than the written rate.

### P060.06  Test crates and radio times   [SOL] [T1]
Goal:   A test proves crates land and radio lines play at their written seconds.
Read:   src/core/goals.ts
Change: test/rules/mission-09.test.ts
Do:     1. Write the test "m9: crates and radio". 2. Run with huge health and an empty input; note the second each new non-josh pick-up appears in world.pickups and each radio event fires. 3. Assert crates at 60, 150 s and radio at 1, 120 s, within one tick.
Check:  npm run test:one -- "m9: crates and radio"
Expect: 1 pass, 0 fail
If stuck: A crate lands 190 px from the soldier, clamped to the map.

### P060.07  Check the four strings   [SOL] [T1]
Goal:   A test proves name, brief and both radio lines of mission 9 exist in three languages and each radio line is 60 characters or fewer.
Read:   src/core/data/strings.ts
Change: test/rules/mission-09.test.ts
Do:     1. Write the test "m9: strings". 2. Assert m9.name, m9.brief, m9.start and m9.mid each have three non-empty entries. 3. Assert each radio line is 60 characters or fewer in every language.
Check:  npm run test:one -- "m9: strings"
Expect: 1 pass, 0 fail
If stuck: Shorten the words, never the box.

### P060.08  Test the brief for this mission   [SOL] [T1]
Goal:   A test proves the brief of Aakhri Chadhai asks for the right three stars: win; finish in 360 s; lose at most 55 health.
Read:   src/app/brief.ts, src/core/data/missions.ts
Change: test/app/brief.test.ts
Do:     1. Write the test "m9: brief star goals". 2. Call starGoals(missionById(9)) from src/app/brief.ts, the function made in phase 22. 3. Assert the second goal is time with target 360 and the third is health with target 55.
Check:  npm run test:one -- "m9: brief star goals"
Expect: 1 pass, 0 fail
If stuck: If a number differs, the mission record is the truth: fix the brief code, never the record.

### P060.09  Test the stars here   [SOL] [T1]
Goal:   A test proves the three stars of mission 9 follow its targets.
Read:   src/core/sim.ts
Change: test/rules/mission-09-results.test.ts
Do:     1. Write the test "m9: stars". 2. Build three finished worlds: a bare win, a win meeting the time target, a win meeting both targets. 3. Assert stars() returns 1, 2 and 3; a lost world returns 0.
Check:  npm run test:one -- "m9: stars"
Expect: 1 pass, 0 fail
If stuck: On fixed-clock missions the second star is kills, not time.

### P060.10  Test the reward on first win   [SOL] [T1]
Goal:   A test proves the first win of mission 9 opens its reward once.
Read:   src/app/progress.ts, src/core/data/missions.ts
Change: test/rules/mission-09-results.test.ts
Do:     1. Write the test "progress: m9 reward". 2. Apply a winning result to a save that has won missions 1 to 8. 3. Assert the unlocked list holds this reward; apply again and assert the list is empty.
Check:  npm run test:one -- "progress: m9 reward"
Expect: 1 pass, 0 fail
If stuck: A reward is paid on the first win only, whatever the star count.

### P060.11  Test the coins paid   [SOL] [T1]
Goal:   A test proves mission 9 pays the coins in the Game Bible table.
Read:   src/app/economy.ts
Change: test/rules/mission-09-results.test.ts
Do:     1. Write the test "economy: m9 coins". 2. Assert a win with 0, 1, 2 and 3 stars pays 280, 350, 420 and 490. 3. Assert a loss pays 56 and 120 kills add 12.
Check:  npm run test:one -- "economy: m9 coins"
Expect: 1 pass, 0 fail
If stuck: First-time star bonuses are a separate function.

### P060.12  Test which record board it posts to   [SOL] [T1]
Goal:   A test proves the record board of mission 9 is the time board.
Read:   design/boards.json, src/core/data/missions.ts
Change: test/app/boards.test.ts
Do:     1. Write the test "boards: m9 board". 2. If src/app/boards.ts has no boardFor yet, add the pure function boardFor(m): 'kills' when the goal kind is survive or hold, otherwise 'time'. 3. Assert boardFor(missionById(9)) is 'time'.
Check:  npm run test:one -- "boards: m9 board"
Expect: 1 pass, 0 fail
If stuck: Fixed-clock missions cannot have a time board: everyone has the same time. Posting scores comes in phase 87.

### P060.13  Choose its music   [SOL] [T1]
Goal:   The music table names the track for mission 9.
Read:   design/music.json
Change: design/music-map.json, test/rules/design.test.ts
Do:     1. Write the test "music map: m9". 2. Add the row: mission 9, track ladai. 3. Assert the track exists in design/music.json.
Check:  npm run test:one -- "music map: m9"
Expect: 1 pass, 0 fail
If stuck: Boss missions start on the battle track and switch when the shield drops.

### P060.14  Test the lose-screen tip here   [SOL] [T1]
Goal:   A test proves the lose screen would show "tip.bullet" after the reference run of mission 9, because that is what hurt the test player most.
Read:   src/app/result-loss.ts, src/core/run.ts
Change: test/rules/mission-09-results.test.ts
Do:     1. Write the test "results: m9 tip". 2. Call runMission(9, 1999) and read world.stats.hurtBy. 3. Assert tipKey of that record from src/app/result-loss.ts is "tip.bullet". 4. Assert that key has three non-empty languages in STRINGS.
Check:  npm run test:one -- "results: m9 tip"
Expect: 1 pass, 0 fail
If stuck: Tips are per damage source; tip.bullet is right when the test player was never hurt.

### P060.15  Check first-time lines fire here   [SOL] [T1]
Goal:   Enemy kinds first met in this mission introduce themselves once.
Read:   src/app/tutorial.ts
Change: test/rules/mission-09-results.test.ts
Do:     1. Write the test "tutorial: m9 introductions". 2. With a save that has seen nothing, run 60 seconds and collect prompts. 3. Assert each enemy kind on screen was introduced once and never twice.
Check:  npm run test:one -- "tutorial: m9 introductions"
Expect: 1 pass, 0 fail
If stuck: Seen keys are saved at mission end, also after a loss.

### P060.16  Test the reference run   [SOL] [T1]
Goal:   A test proves the test player's run on seed 1999 still ends as recorded in design/data.json (current export: won, 483 kills, level 12).
Read:   src/core/run.ts
Change: test/rules/mission-09-results.test.ts
Do:     1. Write the test "m9: reference run". 2. Call runMission(9, 1999) once and read its result. 3. Read runs[9].results[0] from design/data.json in the test; assert won, kills and level are equal to it.
Check:  npm run test:one -- "m9: reference run"
Expect: 1 pass, 0 fail
If stuck: If this fails, a rule changed: stop and find which pocket did it before going on.

### P060.17  Bench the whole mission   [ASTRA] [T5]
Goal:   Mission 9 keeps the rules under the time budget from its first second to its last.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 9 1200 three times: the benchmark restarts the mission until 36,000 measured steps are complete. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms with up to 150 alive, stop and report.
Check:  LOOK: open docs/BASELINE.md; the mission 9 row shows a slowest-1-percent tick under 4 ms.
Expect: A new row under 4 ms.
If stuck: Best of three runs.

### P060.18  Look at three pictures of the run   [SOL] [T5]
Goal:   Three pictures from the test player's run of mission 9 show a readable screen: the soldier, the enemies, the HUD and the goal marks, with nothing covering the HUD.
Read:   tools/shots.ts
Change: docs/asbuilt/mission-09.md
Do:     1. Run node tools/shots.ts frames 28 9: it photographs only this mission. 2. Open out/fig/frame_m9_1.jpg, frame_m9_14.jpg and frame_m9_28.jpg. 3. Write "readable" or exactly what is wrong under Screens and words in the as-built file.
Check:  LOOK: open out/fig/frame_m9_14.jpg; soldier, enemies, HUD and goal marks are all visible and nothing covers the HUD.
Expect: Three readable frames, noted in the as-built file.
If stuck: Same seed, same frames: if a frame differs from the last time, a rule or a drawing changed.

### P060.19  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played mission 9 three times on his phone and answered the six questions.
Read:   docs/bible/mission-09.md
Change: specs/P060/playtest.md
Do:     1. Run npm run build and send him out/sher-choti.html (before phase 90 he opens it in the phone browser; after it, he uses the app). 2. Tell him: "Mission 9 (Aakhri Chadhai) teen baar khelo, phir in chhe sawaalon ke jawab yahan likh do." 3. Paste the six questions and the result-screen line from the Playtest form in docs/bible/mission-09.md under it. 4. Save his answers word for word in playtest.md.
Check:  YOU: the owner has pasted six answers for mission 9; playtest.md holds them.
Expect: Six answers saved.
If stuck: Do not tune before he has played.

### P060.20  Turn his answers into changes   [ASTRA] [T5]
Goal:   Each complaint in his answers is matched to one knob of this mission and a new value inside its safe range.
Read:   specs/P060/playtest.md, docs/bible/mission-09.md
Change: specs/P060/tuning.md
Do:     1. List each problem he named in one line. 2. For each, pick one knob with the "If he says" table in docs/bible/mission-09.md. 3. Write its path, its old value and a new value inside the safe range from the Tuning knobs table. 4. A complaint about a weapon or an enemy is not a mission knob: write it down and change nothing. 5. Write "no change" if the mission felt right.
Check:  LOOK: open specs/P060/tuning.md; every problem has one knob and one value, or the file says no change.
Expect: A short list of changes or "no change".
If stuck: One knob per problem. Never invent a new mechanic.

### P060.21  Re-set the star targets   [SOL] [T1]
Goal:   The star targets are re-set from the numbers of his three runs when he gave them, and the tests quote the same targets as the mission record.
Read:   src/core/data/missions.ts, specs/P060/playtest.md
Change: specs/P060/playtest.md
Do:     1. If playtest.md lacks kills, time and health for his three runs, or he earned 2 stars on average, change nothing. 2. Otherwise set par so his middle run just earns the second star and his best run the third. 3. Put the new numbers into the tests "m9: stars" and "m9: brief star goals". 4. Write the old and new targets, or "unchanged" and why, in playtest.md.
Check:  npm run test:one -- "m9: "
Expect: Every test whose name starts with this mission passes, 0 fail.
If stuck: Star targets are not part of the fingerprint: no golden run is needed for them.

### P060.22  Apply the agreed changes   [ASTRA] [T2]
Goal:   The knob changes agreed in tuning.md are in the mission record, and the design table, the golden file and this mission's tests are re-recorded to match.
Read:   specs/P060/tuning.md, src/core/data/missions.ts, docs/TESTING.md
Change: src/core/data/missions.ts, design/data.json, test/golden.json
Do:     1. If tuning.md says no change, change nothing and go to the check. 2. Change only the paths listed in tuning.md. 3. Run npm run sim -- 9 10; if wins fall below 3, halve the change and run it again. 4. Run node tools/export.ts (about two minutes): it re-records design/data.json and test/golden.json. 5. Write "golden re-recorded on purpose" in the commit message.
Check:  npm test
Expect: All pass, 0 fail.
If stuck: npm test includes "record matches design" and "reference run" for this mission: both fail until node tools/export.ts has re-recorded the design table.

### P060.23  Run the izzat check   [SOL] [T1]
Goal:   Nothing in mission 9 breaks the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/mission-09-results.test.ts
Do:     1. Write the test "izzat: m9 is clean". 2. Check the four strings and the tips of mission 9 against docs/DENY_WORDS.txt. 3. Assert no placed thing on the map is a civilian or a real landmark.
Check:  npm run test:one -- "izzat: m9 is clean"
Expect: 1 pass, 0 fail
If stuck: Sher Choti, Phoolghati and Operation Tilak are invented names and are allowed.

### P060.24  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for mission 9, what the owner said and which knobs changed.
Read:   specs/P060/tuning.md, test/rules/mission-09.test.ts
Change: docs/asbuilt/mission-09.md
Do:     1. Use five headings: Record, Goal and weather, Screens and words, Playtest, Changes. 2. Under Record and Goal and weather write one or two lines each and copy the name of a test from test/rules/mission-09.test.ts that proves the line. 3. Under Playtest copy the owner's verdict; under Changes list each knob with old and new value, or "none".
Check:  LOOK: open docs/asbuilt/mission-09.md beside test/rules/mission-09.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Under 25 lines.

### P060.25  Phase gate: Mission 9: Aakhri Chadhai   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P060/spec.md, specs/P060/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P060/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

### P060.26  Fit the first radio warning within sixty code points   [SOL] [T1]
Goal:   Retain the boulder warning and cover directions in Hinglish.
Read:   src/core/data/strings.ts, design/data.json
Change: src/core/data/strings.ts, design/data.json
Do:     Shorten the radio line. Compare the runtime and published strings.
Check:  node ../scratch/check-title.mjs
Expect: Complete parity
If stuck: Keep the same indicators in both game views.

### P060.27  Keep the summit visible through the overhead approach   [SOL] [T1]
Goal:   Prevent a false flag pickup and a hidden goal behind the header on both climbs.
Read:   src/render/draw.ts, src/render/hud-edge.ts, test/app/summit-line.test.ts
Change: src/render/draw.ts, src/render/hud-edge.ts, test/app/summit-line.test.ts
Do:     Show the approach badge until the boundary clears the HUD. Mark it with peaks. Verify both climbs.
Check:  npm run test:one -- "summit: keep the approach visible"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.
