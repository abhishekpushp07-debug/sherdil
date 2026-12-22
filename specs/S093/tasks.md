# S093 Medal, roz ke kaam aur record board: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S093.01 [MAX] [T1] Count what one run did
- [ ] S093.02 [STD] [T1] Score a run by one formula
- [ ] S093.03 [STD] [T1] Cap a grade by the alarm count
- [ ] S093.04 [STD] [T1] Record the path and each fight
- [ ] S093.05 [MAX] [T5] Draw the full result screen
- [ ] S093.06 [STD] [T1] Keep bests and local boards
- [ ] S093.07 [STD] [T1] Keep lifetime statistics
- [ ] S093.08 [MAX] [T5] Draw the statistics screen
- [ ] S093.09 [STD] [T1] Define sixty-six medals with counters
- [ ] S093.10 [STD] [T1] Count medals and log dates
- [ ] S093.11 [STD] [T1] Carry the old medals forward
- [ ] S093.12 [MAX] [T5] Show medals with counters and toasts
- [ ] S093.13 [STD] [T1] Write a pool of forty tasks
- [ ] S093.14 [STD] [T1] Pick tasks and reset on India time
- [ ] S093.15 [STD] [T1] Advance and pay tasks
- [ ] S093.16 [MAX] [T5] Draw the tasks screen
- [ ] S093.17 [MAX] [T5] Sound a medal and a finished task
- [ ] S093.18 [MAX] [T1] Verify a run by re-simulating it
- [ ] S093.19 [MAX] [T2] Let only the verifier write boards
- [ ] S093.20 [MAX] [T1] Write the run submit edge function
- [ ] S093.21 [MAX] [T1] Queue scores offline and sync later
- [ ] S093.22 [STD] [T1] Add the online board client
- [ ] S093.23 [MAX] [T5] Draw the record boards
- [ ] S093.24 [YOU] [T5] Owner deploys the board server
- [ ] S093.25 [STD] [T2] Phase gate: Medal, roz ke kaam aur record board

### S093.01  Count what one run did   [MAX] [T1]
Goal:   A collector gives kills by weapon, accuracy, head hits, silent, flank and height kills, alarms, damage, distance and time from one run, and lists picked-up items never used, by name and count.
Read:   src/app2/result2.ts, src/core2/types.ts, src/core2/damage.ts, src/core2/inventory.ts
Change: src/app2/stats.ts, src/core2/damage.ts, test/app2/stats.test.ts
Do:     1. Write the test "stats: a scripted fight counts every number": fixed events giving each of the ten numbers a non-zero expected value. 2. stats.ts: collect(stats, events, world) returning new RunStats; reuse the counts and silent rule already in result2.ts. 3. Flank kill: shot arrives over 60 degrees from the foe facing. Height kill: soldier zone ground 3 m or more above his. 4. Add head true to the hit event as an optional field where damage is applied if it is missing. 5. Same test: unused items are those carried and never thrown, healed with, fired, fitted or placed; ammunition only if its calibre was never fired.
Check:  npm run test:one -- "stats: a scripted fight counts"
Expect: 1 pass, 0 fail
If stuck: Zone ground height is in metres on each zone.
Criteria: A9.4, E8.4, G8.1

### S093.02  Score a run by one formula   [STD] [T1]
Goal:   A pure core2 function turns a run's events into facts and a score, with every weight typed in design2/score.json.
Read:   src/core2/types.ts, src/core2/world.ts, docs/v2/PROGRESS.md
Change: design2/score.json, src/core2/data/score.ts, src/core2/score.ts, test/core2/score.test.ts
Do:     1. Write the test "score: facts and score follow the table" with scripted events per kind, and data/score.ts equal to design2/score.json. 2. score.ts: runFacts(events, world) gives won, kills, head, silent, alarms, seconds, goals, place, waves; scoreRun(kind, facts) returns a whole number. 3. Kahani: won 1000, kill 10, head 5, silent 20, goal 200, alarm -100, second -1. Akela: kill 100, second 1, first place 1000. 4. Morcha: wave 1000, kill 10. No score goes below 0. Daily board uses the Akela row.
Check:  npm run test:one -- "score: facts and score follow the table"
Expect: 1 pass, 0 fail
If stuck: Use events and world only, so the server can recompute it.

### S093.03  Cap a grade by the alarm count   [STD] [T1]
Goal:   gradeCap lowers a grade to at most A after one alarm and B after two or more, on operations 2, 5 and 15 only.
Read:   src/app2/stats.ts, src/core2/izzat.ts
Change: src/app2/stats.ts, test/app2/stats.test.ts
Do:     1. Write the test "stats: alarms cap the grade on counting missions": S with 0, 1, 2 alarms gives S, A, B; C stays C; operation 1 unaffected. 2. Add gradeCap(grade, operation, alarms) in stats.ts with the list [2, 5, 15]. 3. No screen change: phase 96 composes the run grade and calls gradeCap.
Check:  npm run test:one -- "stats: alarms cap the grade"
Expect: 1 pass, 0 fail
If stuck: The cap only lowers a grade, never raises it.
Criteria: C9.4

### S093.04  Record the path and each fight   [STD] [T1]
Goal:   The run keeps a thinned path of the soldier and one point per fight, small enough to draw.
Read:   src/app2/stats.ts, src/core2/world.ts
Change: src/app2/stats.ts, test/app2/stats.test.ts
Do:     1. Write the test "stats: the path is thinned and fights are marked". 2. Add a path point when moved 5 m from the last; keep at most 400 points by halving. 3. A fight starts at the first shot after 8 quiet seconds; store its place and kill count.
Check:  npm run test:one -- "stats: the path is thinned"
Expect: 1 pass, 0 fail
If stuck: Do not store this in the save; it lives only for the result screen.
Criteria: G8.2

### S093.05  Draw the full result screen   [MAX] [T5]
Goal:   The result screen shows all run numbers, unused items and a small map with the path and numbered fights.
Read:   src/app2/stats.ts, src/app2/result2.ts, src/app2/layout.ts, src/web/play2.ts
Change: src/app2/result2.ts, src/web/play2.ts
Do:     1. Numbers in two columns, unused items row, small north-up map with path line and fight dots. 2. Labels in three languages; two pages (numbers, map) if square layout is tight. 3. Register the see-scene result-full in src/web/scenes.ts from a fixed finished-run record with 3 fights and 2 unused items.
Check:  SEE: npm run see -- result-full --size 2400x1080; kills by weapon, accuracy, flank, height and alarm numbers, two unused items, map with a path and three numbered dots
Expect: all criteria visible
If stuck: Keep XP, coins and mastery rows from phases 91 and 92.
Criteria: G8.1, G8.2, E8.4, A9.4

### S093.06  Keep bests and local boards   [STD] [T1]
Goal:   Top ten local scores are kept per mission and Akela Sher, bests are flagged, and old saves load with none.
Read:   src/app2/stats.ts, src/core2/score.ts, src/app2/result2.ts, src/app/save.ts
Change: src/app2/stats.ts, src/app/save.ts, test/app2/stats.test.ts, src/app2/result2.ts
Do:     1. Write the test "stats: local boards keep ten best per mission and akela": 11 scores keep 10, newBest true only when better. 2. Add save field boards: key "op:N" or "akela" to rows {score, seconds, grade, at}; default {}, migrate, validate. 3. addScore returns {save, newBest}. Leave the daily board where phase 88 keeps it, in daily.ts. 4. Assert a save with 21 full boards serialises under 40000 bytes. 5. Call addScore inside finishRun and add a "naya best" line; the test goes through finishRun. 6. The row's score is scoreRun(kind, runFacts(events, world)) from score.ts; compute it nowhere else.
Check:  npm run test:one -- "stats: local boards keep ten"
Expect: 1 pass, 0 fail
If stuck: save_put refuses over 60000 bytes.
Criteria: G8.3, H6.1

### S093.07  Keep lifetime statistics   [STD] [T1]
Goal:   A lifetime record adds up every run's numbers and survives old-save migration.
Read:   src/app2/stats.ts, src/app/save.ts, src/app2/result2.ts
Change: src/app2/stats.ts, src/app/save.ts, src/app2/result2.ts, test/app2/stats.test.ts
Do:     1. Write the test "stats: lifetime totals add once per run". 2. Add save field life: runs, wins, kills by weapon, shots, hits, head, silent, flank, height, alarms, metres, seconds; all 0. 3. Call addLife inside finishRun, and test through finishRun; repair field by field.
Check:  npm run test:one -- "stats: lifetime totals"
Expect: 1 pass, 0 fail
If stuck: Keep the old totals field untouched for the old records screen.
Criteria: G8.4

### S093.08  Draw the statistics screen   [MAX] [T5]
Goal:   A lifetime statistics screen opens from records and shows totals, accuracy and favourite weapon.
Read:   src/app2/stats.ts, src/app2/layout.ts, src/web/play2.ts
Change: src/app2/stats.ts, src/web/play2.ts
Do:     1. Pure lifeView(save) and layout for landscape and square. 2. Rows: runs, wins, win percent, kills, accuracy, head share, silent kills, km walked, hours, favourite weapon. 3. Labels in three languages; register the see-scene lifetime in src/web/scenes.ts with a filled save.
Check:  SEE: npm run see -- lifetime; at least ten labelled totals including accuracy and favourite weapon, no overlap
Expect: all criteria visible
If stuck: Zero runs shows dashes, not NaN.
Criteria: G8.4

### S093.09  Define sixty-six medals with counters   [STD] [T1]
Goal:   A table holds 60 open medals, twelve in each of five groups with a counter and target, plus 6 hidden secret medals.
Read:   design/medals.json, docs/v2/PROGRESS.md, tools/validate2.ts
Change: design2/medals2.json, tools/validate2.ts, test/app2/medals.test.ts
Do:     1. Write the test "medals: 60 in five groups and 6 hidden". 2. Survival: wins never under 40 health 1/5/12, akela minutes 30/120/300, self-revives 1/5/15, bandages 10/50/150. Combat: kills 50/250/1000, head 25/100/400, long 5/25/75, flank 10/50/150. 3. Stealth: silent 10/50/200, no-alarm wins 1/5/12, takedowns 5/25/100, bodies 5/20/60. Story: operations 1/10/20, finds 10/30/60, goals 10/30/60, surrenders 1/10/30. 4. Akela: matches 1/10/50, top ten 1/5/20, wins 1/3/10, squads 5/25/100. Hidden: op1 crate, nyay at izzat 100, all letters, kite spool, khukri-only win, no-shot win.
Check:  npm run test:one -- "medals: 60 in five groups"
Expect: 1 pass, 0 fail
If stuck: Keep each step under the limit by writing the table, not code, for names.
Criteria: H4.1, H4.4

### S093.10  Count medals and log dates   [STD] [T1]
Goal:   Reached counters give a medal today's date once, and counters survive old saves.
Read:   design2/medals2.json, src/app2/stats.ts, src/app/save.ts, src/app2/result2.ts
Change: src/app2/medals2.ts, src/app/save.ts, test/app2/medals.test.ts, src/app2/result2.ts
Do:     1. Write the test "medals: counters advance and dates log once". 2. medals2.ts: progress(save, medal) reads targets from medals2.json, values from life stats, found list and a new save field counters. 3. settle(save, run, isoDate) uses awardMedal and returns new ids; finishRun calls it, and the test goes through finishRun. 4. Migrate counters default {}. 5. Assert each of the 66 medals has a progress rule that can reach its target in a fixture.
Check:  npm run test:one -- "medals: counters advance"
Expect: 1 pass, 0 fail
If stuck: awardMedal already refuses a second date.
Criteria: H4.2, H4.3

### S093.11  Carry the old medals forward   [STD] [T1]
Goal:   An old save keeps every old medal date; matching ones map to new ids and the rest are kept as retired.
Read:   design/medals.json, design2/medals2.json, src/app/save.ts, test/app/save-samples.json
Change: src/app2/medals2.ts, src/app/save.ts, test/app2/medals.test.ts
Do:     1. Write the test "medals: old medals map or retire without loss". 2. Map pehli_jeet to the first operation win and dher_100 to kills 50; map others only when the meaning matches. 3. Unmapped ids stay in medals and count as "Purane medal". 4. Run the migration twice in the test; result must not change.
Check:  npm run test:one -- "medals: old medals map or retire"
Expect: 1 pass, 0 fail
If stuck: Never delete a date from the save.

### S093.12  Show medals with counters and toasts   [MAX] [T5]
Goal:   The medals screen shows five group tabs, cards with counters, a hidden "???" card and a toast.
Read:   src/app2/medals2.ts, design2/medals2.json, src/app2/layout.ts, src/web/play2.ts
Change: src/app2/medals2.ts, src/web/play2.ts
Do:     1. Cards with name, how, "34 / 50" bar and date when earned; hidden show "???". 2. play2 calls settle after each run and queues a 3 s toast per new medal on the result screen. 3. Names and how-lines in three languages; register the see-scene medals2 in src/web/scenes.ts with a toast.
Check:  SEE: npm run see -- medals2 --size 2400x1080; five group tabs, cards with "n / target" numbers, one dated card, one "???" card, one toast
Expect: all criteria visible
If stuck: Old medal screen stays reachable only from the purana khel row.
Criteria: H4.2, H4.3, H4.4

### S093.13  Write a pool of forty tasks   [STD] [T1]
Goal:   The pool holds 24 daily and 16 weekly tasks, each doable in Kahani or Akela Sher and paying only coins and XP.
Read:   design2/medals2.json, src/app2/stats.ts, tools/validate2.ts
Change: design2/tasks.json, tools/validate2.ts, test/app2/tasks.test.ts
Do:     1. Write the test "tasks: 40 rows, both modes, coins and XP only". 2. Daily: kills 15/25, head 5/10, silent 3/6, wins 1/2, flank 3/6, loot 10/20, heals 2/4, grenade-kills 2/4, minutes 10/20, goals 2/3, crouch-metres 100/200, no-alarm-runs 1/2. 3. Weekly (two each): kills 150/250, head 50/80, silent 30/50, wins 8/12, runs 10/15, goals 10/15, minutes 90/150, flank 30/50. 4. Reward daily 60 coins 150 XP; weekly 250 coins 600 XP; no other reward field.
Check:  npm run test:one -- "tasks: 40 rows"
Expect: 1 pass, 0 fail
If stuck: Goals in Akela Sher count squads cleared.
Criteria: H5.1, H5.3, H5.4

### S093.14  Pick tasks and reset on India time   [STD] [T1]
Goal:   Three daily and three weekly tasks are chosen by date, changing at India midnight and on Monday.
Read:   design2/tasks.json, src/core/rng.ts
Change: src/app2/tasks.ts, test/app2/tasks.test.ts
Do:     1. Write the test "tasks: three each reset at India midnight and Monday". 2. day = floor((ms + 19800000) / 86400000); week = floor((day + 3) / 7). 3. Pick 3 daily by seeded draw from day, 3 weekly from week; no two of one kind. 4. Test 23:59 and 00:00 India, and Sunday to Monday.
Check:  npm run test:one -- "tasks: three each reset"
Expect: 1 pass, 0 fail
If stuck: The function takes now in ms; it never reads the clock itself.
Criteria: H5.1, H5.2

### S093.15  Advance and pay tasks   [STD] [T1]
Goal:   Runs in either main mode advance tasks, a finished task pays its coins and XP once, and progress survives restart.
Read:   src/app2/tasks.ts, src/app2/rank.ts, src/app2/stats.ts, src/app2/result2.ts
Change: src/app2/tasks.ts, src/app/save.ts, src/app2/result2.ts, test/app2/tasks.test.ts
Do:     1. Write the test "tasks: both modes advance and pay once". 2. Add save field tasks: {day, week, progress by id, paid ids}; default empty; migrate. 3. applyRun(save, run, now) resets stale sets, adds counts, pays with addCoins and XP. 4. Call applyRun inside finishRun; the test finishes runs of both modes through finishRun.
Check:  npm run test:one -- "tasks: both modes advance"
Expect: 1 pass, 0 fail
If stuck: Turning the phone clock back must not repay an already paid day.
Criteria: H5.3, H5.4

### S093.16  Draw the tasks screen   [MAX] [T5]
Goal:   A tasks screen shows three daily and three weekly tasks with progress, reward and time left.
Read:   src/app2/tasks.ts, src/app2/layout.ts, src/web/play2.ts
Change: src/app2/tasks.ts, src/web/play2.ts
Do:     1. Two blocks with bar, coins, XP and "naye kal" timer. 2. Home button with a dot when a task finished since last visit. 3. Strings for the task kinds in three languages; register the see-scene tasks in src/web/scenes.ts.
Check:  SEE: npm run see -- tasks --size 2400x1080; three daily and three weekly rows, each with a bar, coin and XP numbers, two countdowns
Expect: all criteria visible
If stuck: Timer text updates once a second, not every frame.
Criteria: H5.1

### S093.17  Sound a medal and a finished task   [MAX] [T5]
Goal:   A new medal and a finished task each play their own short sound when their toast appears.
Read:   src/app2/medals2.ts, src/app2/tasks.ts, src/audio/sfx.ts, src/web/play2.ts
Change: src/audio/sfx.ts, src/web/play2.ts
Do:     1. Add two synth cues: medal (brass two notes, 0.9 s) and task (two soft ticks). 2. Play each with its toast on the result screen, one at a time; respect the sound setting. 3. Register the hear-cue awards in src/web/cues.ts: medal then task, 0.5 s apart.
Check:  HEAR: npm run hear -- awards; one two-note brass sound, a gap, then exactly two soft ticks; no clipping
Expect: both cues distinct
If stuck: Queue sounds with the toasts so they never stack.
Criteria: H4.3

### S093.18  Verify a run by re-simulating it   [MAX] [T1]
Goal:   A pure verify function re-simulates a submitted replay with core2 and accepts only when score and fingerprint match.
Read:   src/core2/fingerprint.ts, src/core2/scenario.ts, src/core2/step.ts, src/core2/score.ts
Change: server/verify.ts, test/core2/verify.test.ts, src/core2/replay.ts, docs/v2/DECISIONS2.md
Do:     1. Write the test "verify: a true replay passes, an edited score or input fails": a real 600 tick run passes; edited score, edited input, 13 skills all fail. 2. verify(submission): rebuild from scenario and replay header (skills, perks, loadout), step all inputs, compare fingerprint2 and scoreRun(kind, runFacts(events, world)). 3. Also refuse unknown scenario, more than 60000 ticks and another game version. 4. Record the decision in DECISIONS2.md: a Supabase Edge Function shares src/core2.
Check:  npm run test:one -- "verify: a true replay passes"
Expect: 1 pass, 0 fail
If stuck: If the replay lacks a needed start value, add it to the replay header first.
Criteria: H6.3

### S093.19  Let only the verifier write boards   [MAX] [T2]
Goal:   The schema has boards op_time, akela and akela_day that signed-in players cannot write, only the service role.
Read:   server/schema.sql, server/local-stub.sql, server/test.ts, docs/v2/DECISIONS2.md
Change: server/schema.sql, server/local-stub.sql, server/test.ts
Do:     1. Add to server/test.ts: a player calling submit_verified is refused; service_role succeeds and best is kept. 2. Add the three boards to the check constraint; function submit_verified(player, board, mission, day, value). 3. Grant it to service_role only; add that role to local-stub.sql. 4. Keep old boards and tests working.
Check:  npm run test:server
Expect: all server tests pass
If stuck: submit_score must reject the three new board names.
Criteria: H6.3

### S093.20  Write the run submit edge function   [MAX] [T1]
Goal:   The submit handler writes a score only for a signed-in, verified replay, and the build emits it as one file.
Read:   server/verify.ts, server/schema.sql, docs/v2/DECISIONS2.md, tools/build.ts
Change: server/submit-run.ts, test/core2/verify.test.ts, tools/build.ts
Do:     1. Write the test "verify: the handler writes only verified runs" with a fake writer: no user 401, bad replay 422, good replay 200 and one write. 2. handle(request, deps): deps give player id and write; body limit 200 kB; server computes the score. 3. Thin Deno serve wrapper behind a runtime check; keys come only from the server environment. 4. tools/build.ts also bundles it to out/edge/submit-run.js.
Check:  npm run test:one -- "verify: the handler writes only"
Expect: 1 pass, 0 fail
If stuck: Keep Deno globals typed narrowly; typecheck must still pass.
Criteria: H6.3

### S093.21  Queue scores offline and sync later   [MAX] [T1]
Goal:   A finished run is queued in device storage, sent when online, kept when offline and dropped when refused.
Read:   src/platform/net.ts, src/platform/storage.ts, src/app2/result2.ts, src/web/play2.ts
Change: src/platform/net.ts, src/app2/result2.ts, test/app2/boards.test.ts, src/web/play2.ts
Do:     1. Write the test "boards: offline runs stay queued and sync once": take finishRun's submission and pass it to the queue function play2 uses. 2. Add submitRun(submission) to Net, offlineNet and scriptedNet, with queueRun and flushQueue in net.ts. 3. Queue under storage key sherdil-run-queue-v1, at most 10, best per board. finishRun returns submission; play2 queues it and flushes at start and after runs. 4. Use scriptedNet answers ok, offline and refused.
Check:  npm run test:one -- "boards: offline runs stay queued"
Expect: 1 pass, 0 fail
If stuck: The queue is not part of the save; it can be large.
Criteria: H6.4

### S093.22  Add the online board client   [STD] [T1]
Goal:   A fetch-based Net client submits runs and reads boards when the owner config file exists, and answers offline without it.
Read:   src/platform/net.ts, server/submit-run.ts, server/schema.sql, tools/build.ts
Change: src/platform/httpNet.ts, test/app2/boards.test.ts, src/web/play2.ts, tools/build.ts
Do:     1. Write the test "boards: the client answers offline without config or network", using a fake fetch and made-up url and key strings. 2. httpNet({url, key, fetch}): submitRun to the function, topScores to rpc board; anonymous sign-in kept on the device; no library. 3. Network error gives offline; 4xx gives refused with the reason; missing config uses offlineNet. 4. tools/build.ts injects url and public key from board.config.json if present. Never open or create that file; add it to no commit.
Check:  npm run test:one -- "boards: the client answers offline"
Expect: 1 pass, 0 fail
If stuck: Only the owner writes board.config.json, with his public values.
Criteria: H6.4

### S093.23  Draw the record boards   [MAX] [T5]
Goal:   The boards screen shows local lists with rank name and, without a network, an offline note.
Read:   src/app2/stats.ts, src/platform/httpNet.ts, src/app2/layout.ts, src/app/records.ts
Change: src/app2/stats.ts, src/web/play2.ts
Do:     1. Tabs: missions, Akela, daily (daily rows from daily.ts); local list first, online below. 2. Show rank name from phase 91 and "Offline: baad me bhejenge" when queued. 3. Register the see-scene boards2 in src/web/scenes.ts with five local scores and no network.
Check:  SEE: npm run see -- boards2 --size 2400x1080; three tabs, five score rows, the rank name, one offline note, no error box
Expect: all criteria visible
If stuck: Call the rank header function in src/app/records.ts.
Criteria: H6.1, H6.4

### S093.24  Owner deploys the board server   [YOU] [T5]
Goal:   The owner has put the board server online himself or has chosen to stay offline.
Read:   server/schema.sql, docs/v2/DECISIONS2.md
Change: docs/v2/DECISIONS2.md
Do:     1. Tell him: "Bhai, online board chahiye to Supabase project aap khud banao. Password, key ya login mujhe kabhi mat bhejna. Nahi chahiye to likho: offline." 2. His steps, in Hinglish: SQL editor me server/schema.sql chalao; Edge Functions me submit-run banakar out/edge/submit-run.js paste karo; anonymous sign-in chalu karo. 3. Then: "Project folder me board.config.json khud banao, url aur anon key daalo, npm run build chalao, ek mission khelo." 4. Ask only: "Board par tumhara score dikha? Likho: dikha, nahi dikha, ya offline." Write that answer in DECISIONS2.md; never open his config file.
Check:  YOU: the owner has answered "dikha", "nahi dikha" with what he saw, or "offline"
Expect: one of the three answers
If stuck: Never ask for any key or URL in chat. Offline is a full answer; the game works without it.
Criteria: H6.3

### S093.25  Phase gate: Medal, roz ke kaam aur record board   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S093/spec.md, specs/S093/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S093/tasks.md, docs/v2/SCORE.md, specs/S093/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
