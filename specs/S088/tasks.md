# S088 Aakhri ghera, jeet aur roz ka naksha: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S088.01 [STD] [T1] Make the last circles tiny
- [ ] S088.02 [STD] [T1] Put cover in every final circle
- [ ] S088.03 [MAX] [T1] Send the last enemies hunting
- [ ] S088.04 [STD] [T1] Make hiding forever impossible
- [ ] S088.05 [STD] [T1] Hold back one elite squad
- [ ] S088.06 [MAX] [T1] Bring the elite in last
- [ ] S088.07 [STD] [T1] Count every death down to zero
- [ ] S088.08 [STD] [T1] End the match with a rank
- [ ] S088.09 [STD] [T1] Prove wins end in a circle fight
- [ ] S088.10 [STD] [T1] Lay out the match result
- [ ] S088.11 [MAX] [T5] Draw the result and open it
- [ ] S088.12 [MAX] [T5] Raise music and storm by phase
- [ ] S088.13 [STD] [T1] Make Sherdil one life
- [ ] S088.14 [STD] [T1] Derive the daily seed from the date
- [ ] S088.15 [STD] [T1] Prove one daily seed one match
- [ ] S088.16 [STD] [T1] Score one attempt a day
- [ ] S088.17 [STD] [T1] Keep a local daily board
- [ ] S088.18 [MAX] [T5] Open the daily match and board
- [ ] S088.19 [STD] [T1] Write endgame words in three languages
- [ ] S088.20 [MAX] [T1] Teach the test player the finish
- [ ] S088.21 [STD] [T1] Print rank in the match line
- [ ] S088.22 [MAX] [T2] Measure the median match length
- [ ] S088.23 [STD] [T5] Check the daily button reaches play
- [ ] S088.24 [MAX] [T5] Watch the final circle
- [ ] S088.25 [STD] [T2] Phase gate: Aakhri ghera, jeet aur roz ka naksha

### S088.01  Make the last circles tiny   [STD] [T1]
Goal:   The fifth next circle is at most 60 m across and the sixth at most 30 m, on 500 seeds.
Read:   src/core2/royale/populate.ts, src/core2/royale/storm.ts, design2/royale.json
Change: src/core2/royale/populate.ts, test/core2/endgame.test.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "endgame: last two circles are at most 60 and 30 m" in test/core2/endgame.test.ts. 2. Radius of circle 5 = min(share result, 30), so 30 not 70; circle 6 stays 0. Earlier circles unchanged. 3. Update the radii expectation in test/core2/royale-populate.test.ts. 4. Assert nesting still holds over 500 seeds.
Check:  npm run test:one -- "endgame: last two circles are at most 60 and 30 m"
Expect: 1 pass, 0 fail
If stuck: Circle 4 is radius 155, so phase 5 shrinks 125 m in 45 s: 2.8 m/s.
Criteria: G6.1

### S088.02  Put cover in every final circle   [STD] [T1]
Goal:   On 500 seeds the fifth circle holds at least six cover pieces, two of them within 15 m of its centre.
Read:   src/core2/royale/populate.ts, src/core2/royale/map.ts, src/core2/build.ts
Change: src/core2/royale/endgame.ts, src/core2/royale/map.ts, test/core2/endgame.test.ts
Do:     1. Write the test "endgame: final circle always has cover" in test/core2/endgame.test.ts. 2. After the map is built, count cover inside circle 5. 3. If short, add seeded rocks and log piles on legal ground there, the same for the same seed. 4. Assert counts over 500 seeds.
Check:  npm run test:one -- "endgame: final circle always has cover"
Expect: 1 pass, 0 fail
If stuck: Added cover must not block the only pass or the bridge.

### S088.03  Send the last enemies hunting   [MAX] [T1]
Goal:   From the fifth circle's announcement every living squad moves through the circle toward the soldier's last known area instead of holding.
Read:   src/core2/royale/endgame.ts, src/core2/ai/squad.ts, src/core2/ai/flank.ts, src/core2/step.ts
Change: src/core2/royale/endgame.ts, src/core2/ai/squad.ts, src/core2/step.ts, test/core2/endgame.test.ts
Do:     1. Write the test "endgame: living squads hunt inside the circle" in test/core2/endgame.test.ts. 2. Hunt goal: sweep cover points of the circle, starting near the last heard or seen spot. 3. No knowledge of the true position without sight or sound. 4. Add to step2; assert each live squad's goal lies inside the circle.
Check:  npm run test:one -- "endgame: living squads hunt inside the circle"
Expect: 1 pass, 0 fail
If stuck: Men in pairs search; others cover, as in search behaviour.

### S088.04  Make hiding forever impossible   [STD] [T1]
Goal:   A prone, silent soldier anywhere in the fifth circle is found or dies within 90 seconds on 20 seeds.
Read:   src/core2/royale/endgame.ts, src/core2/ai/senses.ts, src/core2/royale/storm.ts
Change: src/core2/royale/endgame.ts, test/core2/endgame.test.ts
Do:     1. Write the test "endgame: a hidden soldier is found within 90 s" in test/core2/endgame.test.ts. 2. Place him prone at a random cover spot, empty input, one live squad. 3. Assert within 2700 ticks he is seen or dead. 4. If not, tighten the sweep spacing to 8 m in endgame.ts.
Check:  npm run test:one -- "endgame: a hidden soldier is found within 90 s"
Expect: 1 pass, 0 fail
If stuck: Do not give enemies wallhacks; sweep more spots.
Criteria: G6.1

### S088.05  Hold back one elite squad   [STD] [T1]
Goal:   Every match keeps one squad of a Sardar, a Dhaal wala, a Machine-gun wala and two Bandookchi with jacket 2 in reserve.
Read:   src/core2/royale/endgame.ts, src/core2/royale/populate.ts, design2/enemies.json
Change: src/core2/royale/endgame.ts, src/core2/royale/populate.ts, test/core2/endgame.test.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "endgame: one elite reserve squad in every seed" in test/core2/endgame.test.ts. 2. Make Helipad's second squad the elite: size 5, kinds sardar, dhaalwala, machinegun, two bandookchi with vest2; total stays 60. 3. Reserve: not on the map, no storm or shelling damage, never contests drops. 4. Update tests in royale-populate if sizes shift.
Check:  npm run test:one -- "endgame: one elite reserve squad in every seed"
Expect: 1 pass, 0 fail
If stuck: They still count in Dushman bache from the start.
Criteria: G6.2

### S088.06  Bring the elite in last   [MAX] [T1]
Goal:   When the other fifteen squads are dead the elite enters by the fair-entry rule, so it is always the last squad.
Read:   src/core2/royale/endgame.ts, src/core2/ai/spawn.ts, src/core2/royale/storm.ts
Change: src/core2/royale/endgame.ts, src/core2/royale/storm.ts, src/core2/step.ts, test/core2/endgame.test.ts
Do:     1. Write the test "endgame: elite enters only after all others die" in test/core2/endgame.test.ts. 2. Kill the other 55: within 2 s the elite appears 25 m or more away with no clear line within 150 m, hunting. 3. It takes no storm damage for 30 s; every remaining storm wait is cut to 10 s. 4. One man left elsewhere keeps the elite out.
Check:  npm run test:one -- "endgame: elite enters only after all others die"
Expect: 1 pass, 0 fail
If stuck: In a tiny circle fair points lie behind cover or outside it: take the nearest to the centre.
Criteria: G6.2

### S088.07  Count every death down to zero   [STD] [T1]
Goal:   Dushman bache falls by one for every death by rifle, khukri, blast, fire, water, storm or shell, and reaches zero exactly at the last.
Read:   src/core2/royale/populate.ts, src/core2/royale/endgame.ts, src/core2/damage.ts
Change: src/core2/royale/endgame.ts, src/core2/royale/populate.ts, test/core2/endgame.test.ts
Do:     1. Write the test "endgame: enemies left reaches zero by any cause" in test/core2/endgame.test.ts. 2. Kill all 60 by a mix of those causes, live and grouped. 3. Assert 60 down to 0 with no skip or double count.
Check:  npm run test:one -- "endgame: enemies left reaches zero by any cause"
Expect: 1 pass, 0 fail
If stuck: A surrendered man stops counting once; killing him later changes nothing.
Criteria: G5.2

### S088.08  End the match with a rank   [STD] [T1]
Goal:   A fallen soldier ranks enemies alive plus one out of 61, and rank 1 comes when none remain.
Read:   src/core2/royale/endgame.ts, src/core2/types.ts, src/core2/step.ts
Change: src/core2/royale/endgame.ts, src/core2/types.ts, src/core2/step.ts, test/core2/endgame.test.ts
Do:     1. Write the test "endgame: rank is enemies alive plus one of 61" in test/core2/endgame.test.ts. 2. Match state union: playing, won, fallen with rank, kills, time. 3. Die at once: 61. Die with 4 left: 5. Last man dies: rank 1, emit matchWon. 4. After the end no damage or events happen.
Check:  npm run test:one -- "endgame: rank is enemies alive plus one of 61"
Expect: 1 pass, 0 fail
If stuck: If soldier and last enemy die on one tick, he has fallen with rank 2.

### S088.09  Prove wins end in a circle fight   [STD] [T1]
Goal:   In a scripted won match the last enemy to die is elite and dies inside the current safe circle.
Read:   src/core2/royale/endgame.ts, src/core2/bot2.ts, src/core2/royale/storm.ts
Change: src/core2/royale/endgame.ts, test/core2/endgame.test.ts
Do:     1. Write the test "endgame: a won match ends fighting the elite" in test/core2/endgame.test.ts. 2. Test helper: remove the other fifteen squads at 600 s, keep the soldier strong, let bot2 fight. 3. Assert state won, at least 5 elite deaths, the last death elite, and its position inside the circle or within 30 s of entry.
Check:  npm run test:one -- "endgame: a won match ends fighting the elite"
Expect: 1 pass, 0 fail
If stuck: The helper lives in the test only, never in game code.
Criteria: G5.3

### S088.10  Lay out the match result   [STD] [T1]
Goal:   The result screen shows rank out of 61, kills, time and what was found and unused, fitting landscape and square.
Read:   src/app2/result2.ts, src/core2/royale/endgame.ts, src/app2/layout.ts
Change: src/app2/result2.ts, test/app2/royale-result.test.ts
Do:     1. Write the test "result: royale shows rank of 61 kills and time" in test/app2/royale-result.test.ts. 2. Pure view: big rank, won or fallen line, kills, m:ss, unused items up to six, buttons Phir se and Home. 3. Assert no overlap in both layouts.
Check:  npm run test:one -- "result: royale shows rank of 61 kills and time"
Expect: 1 pass, 0 fail
If stuck: Campaign result must not change.

### S088.11  Draw the result and open it   [MAX] [T5]
Goal:   Falling or winning opens the royale result, readable at a glance.
Read:   src/app2/result2.ts, src/web/play2.ts, src/render/paint.ts
Change: src/app2/result2.ts, src/web/play2.ts
Do:     1. Draw the view; in src/web/play2.ts open it two seconds after matchWon or death. 2. Phir se starts a new seeded match. 3. Register watch-scenario royale_fall: seed 7, 56 enemies dead, 6 kills, health set to 0 at second 2; tap Phir se at 7. 4. Register watch-scenario royale_win: the last enemy set dead at second 2. Register see-scene royale_result, same rank 5 record.
Check:  WATCH: npm run watch -- royale_fall 10 --size 1280x720 && npm run watch -- royale_win 6 --size 1280x720; first: 5 of 61 opens after the fall with kills, time, two buttons, then the flight map; second: rank 1 opens
Expect: both ends open result
If stuck: Use fitText for long Hindi lines.

### S088.12  Raise music and storm by phase   [MAX] [T5]
Goal:   Music layers and storm howl grow stronger at each storm phase and peak in the last circle.
Read:   src/core2/royale/endgame.ts, src/audio/music.ts, src/web/mixer.ts, src/web/play2.ts
Change: src/core2/royale/endgame.ts, src/audio/music.ts, src/web/mixer.ts, src/web/play2.ts
Do:     1. Add heat(phase) to endgame.ts: 0.2, 0.3, 0.45, 0.6, 0.8, 1.0. 2. In music.ts add a drum layer and tempo lift following heat; scale the howl gain by it. 3. Drive both from circleShown events; reset when the match ends.
Check:  HEAR: npm run hear -- royale_phases; six short sections, each with more drums and louder wind than the one before, the last clearly tense
Expect: six rising steps
If stuck: Register cue royale_phases in tools/hear.ts first if missing; keep gunshots audible.
Criteria: G6.3

### S088.13  Make Sherdil one life   [STD] [T1]
Goal:   On Sherdil difficulty an Akela Sher death is final: no adrenaline revive, no retry of that match.
Read:   src/core2/royale/endgame.ts, src/core2/downed.ts, design2/difficulty.json
Change: src/core2/royale/endgame.ts, src/core2/downed.ts, src/app2/result2.ts, test/core2/endgame.test.ts
Do:     1. Write the test "endgame: sherdil level has one life": with adrenaline carried, 0 health ends fallen at once on sherdil; jawan gets downed. 2. In the same test the result view of pocket 10 for sherdil has only Phir se and Home, and Phir se gives a new seed. 3. Decide revive in downed.ts by difficulty; result2.ts offers no retry of the same seed. 4. Run the test.
Check:  npm run test:one -- "endgame: sherdil level has one life"
Expect: 1 pass, 0 fail
If stuck: Adrenaline may still spawn; show it as unusable on Sherdil.
Criteria: F7.3

### S088.14  Derive the daily seed from the date   [STD] [T1]
Goal:   The India date string gives one seed, the same on every phone and different on the next day.
Read:   src/platform/clock.ts, src/core/rng.ts, src/core2/royale/endgame.ts
Change: src/core2/royale/daily.ts, test/core2/daily.test.ts
Do:     1. Write the test "daily: same India date same seed" in test/core2/daily.test.ts. 2. dailySeed("2026-12-22") hashes the string with 32 bit integer math. 3. Assert 365 days give 365 different seeds; the date comes from the caller, never Date in core2.
Check:  npm run test:one -- "daily: same India date same seed"
Expect: 1 pass, 0 fail
If stuck: todayIst in src/platform/clock.ts already gives the string.
Criteria: G5.4

### S088.15  Prove one daily seed one match   [STD] [T1]
Goal:   Two builds of the daily match with the same date and inputs have the same fingerprint2 after 60 seconds.
Read:   src/core2/royale/daily.ts, src/core2/scenarios/royale.ts, src/core2/fingerprint.ts, src/core2/royale/populate.ts
Change: src/core2/royale/daily.ts, src/core2/scenarios/royale.ts, test/core2/daily.test.ts
Do:     1. Write the test "daily: two players get the same match" in test/core2/daily.test.ts. 2. Daily difficulty is fixed at jawan; personal settings and save never enter the world. 3. Build twice, apply the same 1800 inputs, compare; another date differs.
Check:  npm run test:one -- "daily: two players get the same match"
Expect: 1 pass, 0 fail
If stuck: If they differ, something reads the save or wall time.
Criteria: G5.4

### S088.16  Score one attempt a day   [STD] [T1]
Goal:   The first daily attempt of a date is scored even if abandoned; later ones play freely and are not scored.
Read:   src/core2/royale/daily.ts, src/platform/storage.ts, src/web/play2.ts
Change: src/core2/royale/daily.ts, src/web/play2.ts, test/core2/daily.test.ts
Do:     1. Write the test "daily: only the first attempt is scored" in test/core2/daily.test.ts. 2. attemptKind(used dates, today) returns scored or free; mark used at landing. 3. Store with safeStorage.
Check:  npm run test:one -- "daily: only the first attempt is scored"
Expect: 1 pass, 0 fail
If stuck: Quitting after landing records the rank as if fallen then.

### S088.17  Keep a local daily board   [STD] [T1]
Goal:   Scored daily results are kept on the phone, ordered by rank, then kills, then time, apart from all other boards.
Read:   src/core2/royale/daily.ts, src/platform/storage.ts, src/app/boards.ts
Change: src/core2/royale/daily.ts, test/core2/daily.test.ts
Do:     1. Write the test "daily: board orders rank kills and time" in test/core2/daily.test.ts. 2. Row {date, rank, kills, seconds}; keep 30; pure addRow and sort. 3. Own storage key sherdil.daily; corrupt data gives an empty board.
Check:  npm run test:one -- "daily: board orders rank kills and time"
Expect: 1 pass, 0 fail
If stuck: The server board is phase 93; no network here.
Criteria: H6.2

### S088.18  Open the daily match and board   [MAX] [T5]
Goal:   An Aaj ka Sher button starts the daily match and shows the daily board with today's status.
Read:   src/app/home.ts, src/core2/royale/daily.ts, src/web/play2.ts, src/app2/result2.ts
Change: src/web/play2.ts, src/app2/result2.ts, src/app/home.ts, test/app2/royale-result.test.ts
Do:     1. Write the test "result: daily board shows rows and today status": rows with date, rank of 61, kills, time, and a scored or free line. 2. Add Aaj ka Sher beside Akela Sher in home.ts; play2 opens the board with a Start button. 3. Start on the board builds the daily match and shows the flight map. 4. Register see-scene daily_board and watch-scenario daily_open: five stored rows; tap Aaj ka Sher at 2, Start at 6. Run the test.
Check:  WATCH: npm run watch -- daily_open 10 --size 1280x720; home, then five dated rows in rank order with today status and Start, then the flight map after the second tap
Expect: button, board, match
If stuck: Empty board shows one friendly line, not a blank.
Criteria: H6.2

### S088.19  Write endgame words in three languages   [STD] [T1]
Goal:   Every endgame and daily board word exists in Hinglish, Hindi and English and fits its box.
Read:   src/core/data/strings.ts, src/app2/result2.ts, src/core2/royale/daily.ts
Change: src/core/data/strings.ts, src/app2/result2.ts, test/app2/royale-result.test.ts
Do:     1. Write the test "result: endgame words exist in three languages" in test/app2/royale-result.test.ts. 2. Keys: jeet, giraa, rank, aakhri ghera, aakhri toli, scored, free, daily board. 3. Run npm run validate.
Check:  npm run test:one -- "result: endgame words exist in three languages"
Expect: 1 pass, 0 fail
If stuck: No real unit or place names.

### S088.20  Teach the test player the finish   [MAX] [T1]
Goal:   bot2 stays inside the circle, fights from cover and deals with the elite's shield with flanking and throws.
Read:   src/core2/bot2.ts, src/core2/royale/endgame.ts, src/core2/shield.ts, src/core2/throw.ts
Change: src/core2/bot2.ts, test/core2/endgame.test.ts
Do:     1. Write the test "endgame: test player beats the elite on 4 of 10" in test/core2/endgame.test.ts. 2. Start at elite entry with a normal mid-match kit on seeds 1 to 10. 3. bot2: flank the dhaal or throw frag behind it; heal behind cover.
Check:  npm run test:one -- "endgame: test player beats the elite on 4 of 10"
Expect: 1 pass, 0 fail
If stuck: Change bot2 only; elite numbers come from the design.

### S088.21  Print rank in the match line   [STD] [T1]
Goal:   npm run play2 -- royale <seed> runs to the end and prints rank, left, kills, time and storm phase.
Read:   tools/play2.ts, src/core2/bot2.ts, src/core2/scenarios/royale.ts
Change: tools/play2.ts, src/core2/bot2.ts, test/core2/endgame.test.ts
Do:     1. Write the test "endgame: play2 line ends with rank" in test/core2/endgame.test.ts. 2. Line: royale seed=7 rank=R/61 left=L kills=K time=Ts storm=P. 3. Run npm run play2 -- royale 7 and copy the line to evidence.md.
Check:  npm run test:one -- "endgame: play2 line ends with rank"
Expect: 1 pass, 0 fail
If stuck: A run that never ends is a bug: stop and report after 1200 s.

### S088.22  Measure the median match length   [MAX] [T2]
Goal:   Over seeds 1 to 20 the test player's median match lasts between 540 and 900 seconds.
Read:   tools/play2.ts, src/core2/bot2.ts, src/core2/scenarios/royale.ts, docs/v2/ROYALE.md
Change: tools/royale-median.ts, src/core2/bot2.ts, src/core2/scenarios/royale.ts
Do:     1. Write tools/royale-median.ts: run seeds 1 to 20, print each line, then finished=N median=N s OK or OUT. 2. Exit 1 on OUT or when fewer than 20 runs end won or fallen. 3. If short, bot2 keeps to cover and avoids needless fights; if long, it hunts more. 4. Never change storm seconds; record the numbers in docs/v2/BALANCE.md.
Check:  node tools/royale-median.ts
Expect: finished 20, median 540 to 900, OK
If stuck: Dying at 100 s is a bot survival problem: check landing and healing first.
Criteria: G6.4

### S088.23  Check the daily button reaches play   [STD] [T5]
Goal:   Choosing Aaj ka Sher builds a match with today's daily seed at jawan and records its result on the board.
Read:   src/web/play2.ts, src/core2/royale/daily.ts, src/core2/royale/endgame.ts
Change: src/web/play2.ts, src/core2/royale/daily.ts, test/core2/daily.test.ts
Do:     1. Write the test "daily: chosen match uses todays seed and records": dailyStart(today, used) returns seed, jawan, scored; dailyFinish adds one row once. 2. play2 builds the match from dailyStart and calls dailyFinish when the result opens; add openPlay2 option today. 3. Register watch-scenario daily_record: empty storage, fixed today; corner prints match seed, level and dailySeed(today). 4. Its taps: Aaj ka Sher, Start; health set to 0; Home; Aaj ka Sher again. Run the test.
Check:  WATCH: npm run watch -- daily_record 20 --size 1280x720; during play the two corner seeds are equal and level reads jawan; the reopened board holds one row dated today and says free
Expect: seed matches, row recorded
If stuck: A match crossing midnight counts for the date it started.

### S088.24  Watch the final circle   [MAX] [T5]
Goal:   A clip starting in the fifth circle shows the tight wall and the elite advancing while the soldier fights from cover.
Read:   src/core2/royale/endgame.ts, src/core2/scenarios/royale.ts, src/web/play2.ts
Change: src/core2/scenarios/royale.ts, src/web/play2.ts
Do:     1. In royale.ts add a variant on seed 3: 55 others dead, clock 640 s, soldier at circle 5's centre, elite entering at once. 2. Kit: INSAS with 90 rounds, jacket 2, helmet 2, 2 patti, 1 medkit, 2 frag; bot2 plays. 3. Register watch-scenario royale_final in src/web/scenes.ts. 4. Inspect; fix camera, wall visibility or men stuck on cover; note seconds in evidence.md.
Check:  WATCH: npm run watch -- royale_final 45 --size 1280x720; the white wall is visible, the shield man and at least one other elite come closer between frames, the soldier fires from behind cover, Dushman bache goes down at least once
Expect: wall, advance, fire, count drop
If stuck: The match need not end inside 45 s; pick the seed with the clearest fight.

### S088.25  Phase gate: Aakhri ghera, jeet aur roz ka naksha   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S088/spec.md, specs/S088/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S088/tasks.md, docs/v2/SCORE.md, specs/S088/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
