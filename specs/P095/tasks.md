Converged 2026-12-22

# P095 Automated playtests: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P095.01 [SOL] [T1] Summarise one mission's runs
- [x] P095.02 [SOL] [T1] Add level pace to each row
- [x] P095.03 [SOL] [T1] Run one mission over N seeds
- [x] P095.04 [SOL] [T1] Print the table in fixed columns
- [x] P095.05 [SOL] [T1] Read and write the saved table
- [x] P095.06 [SOL] [T1] Compare with the last saved table
- [x] P095.07 [SOL] [T1] Sweep all missions from one command
- [x] P095.08 [SOL] [T1] Save a new table only when asked
- [x] P095.09 [SOL] [T1] Fail a mission won under 3 of 10
- [x] P095.10 [SOL] [T1] Fail a time move over 25 percent
- [x] P095.11 [SOL] [T1] Fail a level pace move over 20 percent
- [x] P095.12 [SOL] [T1] Exit with an error on any failure
- [x] P095.13 [ASTRA] [T1] Give the bot a weapons-first taste
- [x] P095.14 [SOL] [T1] Measure the second taste in the sweep
- [x] P095.15 [SOL] [T1] Print the spread between the two tastes
- [x] P095.16 [SOL] [T1] Simulate the card offers
- [x] P095.17 [SOL] [T2] Show odds early, middle and late
- [x] P095.18 [SOL] [T1] Flag cards that are never offered
- [x] P095.19 [ASTRA] [T1] Run missions in parallel
- [x] P095.20 [SOL] [T1] Prove parallel equals one at a time
- [x] P095.21 [ASTRA] [T1] Fit the full run inside three minutes
- [x] P095.22 [SOL] [T5] Keep the sweep for gates only
- [x] P095.23 [SOL] [T5] Write how to read the balance report
- [x] P095.24 [SOL] [T5] Save the first baseline table
- [x] P095.25 [SOL] [T2] Phase gate: converge and tick the success list

### P095.01  Summarise one mission's runs   [SOL] [T1]
Goal:   A pure function turns a list of run results into wins, median seconds, median kills and median level.
Read:   tools/sim.ts, src/core/run.ts
Change: tools/sweep-lib.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep summary: three known runs give the right medians". 2. Define Row with id, wins, seeds, seconds, kills and level. 3. Add summarise(id, results). 4. Take the middle value of a sorted copy, as tools/sim.ts does.
Check:  npm run test:one -- "sweep summary"
Expect: 1 pass, 0 fail
If stuck: Sorting numbers without a compare function orders them as text.

### P095.02  Add level pace to each row   [SOL] [T1]
Goal:   Each row also says how many levels the bot gains per minute.
Read:   tools/sweep-lib.ts
Change: tools/sweep-lib.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep pace: level 7 after 180 seconds is 2 per minute". 2. Add pace as level minus one, divided by seconds, times sixty. 3. Take the median of the per-run values. 4. Return zero for a run of zero seconds.
Check:  npm run test:one -- "sweep pace"
Expect: 1 pass, 0 fail
If stuck: Lost runs are shorter, so keep wins beside the pace when reading it.

### P095.03  Run one mission over N seeds   [SOL] [T1]
Goal:   One function runs a mission with fixed seeds and a chosen pilot and returns its row.
Read:   src/core/run.ts, tools/sweep-lib.ts
Change: tools/sweep-lib.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep run: the same seeds give the same row twice". 2. Add runRow(id, seeds, pilot) using runMission with seeds starting at 1999. 3. Use one seed and mission 1 in the test. 4. Keep timing numbers out of the row.
Check:  npm run test:one -- "sweep run"
Expect: 1 pass, 0 fail
If stuck: Any clock value in the row makes every comparison differ.

### P095.04  Print the table in fixed columns   [SOL] [T1]
Goal:   Rows print as an aligned text table with mission names.
Read:   src/core/data/missions.ts, tools/sweep-lib.ts
Change: tools/sweep-lib.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep table: a row prints id, name and wins over seeds". 2. Add formatTable(rows) returning one string. 3. Add columns for seconds, kills, level and pace. 4. Round pace to two decimals.
Check:  npm run test:one -- "sweep table"
Expect: 1 pass, 0 fail
If stuck: Long mission names push the other columns out of line unless every name is padded to one shared width.

### P095.05  Read and write the saved table   [SOL] [T1]
Goal:   A table can be saved as a JSON file and read back unchanged.
Read:   tools/sweep-lib.ts
Change: tools/sweep-lib.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep file: a saved table reads back equal". 2. Add toJson(rows, seeds) and fromJson(text) with a version number. 3. Return a result union: ok with rows, or bad with a reason. 4. Keep file reading and writing out of these functions.
Check:  npm run test:one -- "sweep file"
Expect: 1 pass, 0 fail
If stuck: A missing file is a first run and must not count as a broken one.

### P095.06  Compare with the last saved table   [SOL] [T1]
Goal:   Each mission shows how wins, time and pace moved since the saved table.
Read:   tools/sweep-lib.ts
Change: tools/sweep-lib.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep diff: time from 100 to 130 shows plus 30 percent". 2. Add diffRows(oldRows, newRows) matched by mission id. 3. Return change in wins, seconds percent and pace percent. 4. Mark a mission with no old row as new.
Check:  npm run test:one -- "sweep diff"
Expect: 1 pass, 0 fail
If stuck: Dividing by a zero old value gives infinity, so treat that case as new.

### P095.07  Sweep all missions from one command   [SOL] [T1]
Goal:   tools/sweep.ts runs all 20 missions and prints the table, adding change columns when a saved table exists.
Read:   tools/sweep-lib.ts, tools/sim.ts
Change: tools/sweep.ts
Do:     1. Run every mission in MISSIONS with --seeds, default 10. 2. Read tools/sweep-last.json when it exists and add the diff columns. 3. Print the table and the total seconds taken. 4. Leave Endless out, because it has no win.
Check:  node tools/sweep.ts --seeds 1
Expect: It prints 20 mission rows and a total time.
If stuck: Running 10 seeds while building wastes minutes, so check with one seed.

### P095.08  Save a new table only when asked   [SOL] [T1]
Goal:   The saved table is written only with --save or --force-save.
Read:   tools/sweep.ts, tools/sweep-lib.ts
Change: tools/sweep.ts, tools/sweep-lib.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep args: save is off unless --save is given". 2. Add parseArgs(argv) returning seeds, save and force, with force off by default. 3. Write tools/sweep-last.json only when save or force is true. 4. Print which file was written.
Check:  npm run test:one -- "sweep args"
Expect: 1 pass, 0 fail
If stuck: Saving on every run hides slow drift, because each run compares with the one before.

### P095.09  Fail a mission won under 3 of 10   [SOL] [T1]
Goal:   A mission whose win share is below three tenths is listed as a failure.
Read:   tools/sweep-lib.ts
Change: tools/sweep-lib.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep rule wins: 2 of 10 fails and 3 of 10 passes". 2. Add failures(rows, diffs) returning a list of failure records. 3. Use a union of kinds wins, time and pace. 4. Compare wins times 10 with seeds times 3.
Check:  npm run test:one -- "sweep rule wins"
Expect: 1 pass, 0 fail
If stuck: Comparing fractions as decimals can fail an exact 3 of 10.

### P095.10  Fail a time move over 25 percent   [SOL] [T1]
Goal:   A mission whose median time moved more than a quarter, up or down, is listed.
Read:   tools/sweep-lib.ts
Change: tools/sweep-lib.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep rule time: 25 percent passes and 26 percent fails". 2. Add the time kind to failures. 3. Use the absolute value of the change. 4. Skip missions marked new or compared with a different seed count.
Check:  npm run test:one -- "sweep rule time"
Expect: 1 pass, 0 fail
If stuck: A table saved with other seeds is not comparable, so say so in the output.

### P095.11  Fail a level pace move over 20 percent   [SOL] [T1]
Goal:   A mission whose level pace moved more than a fifth is listed.
Read:   tools/sweep-lib.ts
Change: tools/sweep-lib.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep rule pace: 20 percent passes and 21 percent fails". 2. Add the pace kind to failures. 3. Use the absolute value of the change. 4. Skip missions marked new or compared with a different seed count.
Check:  npm run test:one -- "sweep rule pace"
Expect: 1 pass, 0 fail
If stuck: Compute from unrounded numbers, not the printed two decimals.

### P095.12  Exit with an error on any failure   [SOL] [T1]
Goal:   The command lists each failing mission with its reason and ends with a failing exit code.
Read:   tools/sweep.ts, tools/sweep-lib.ts
Change: tools/sweep.ts
Do:     1. Print one line per failure with mission id, kind, old value and new value. 2. Set the exit code to 1 when the list is not empty, and print "sweep ok" otherwise. 3. With failures, skip the --save write unless force is true. 4. Set process.exitCode rather than calling exit, so output is not cut.
Check:  node tools/sweep.ts --seeds 1
Expect: "sweep ok" with exit code 0, or failing missions with exit code 1
If stuck: With one seed a failure can be chance, so do not change game numbers here.

### P095.13  Give the bot a weapons-first taste   [ASTRA] [T1]
Goal:   The bot has a weapons-first taste, and the default pilot still gives mission 1 the golden fingerprint.
Read:   src/core/bot.ts, test/core.test.ts, test/golden.json
Change: src/core/bot.ts, test/core.test.ts
Do:     1. Write the test "bot taste: weapons first picks a new weapon over a saathi". 2. Add a Taste union, saathi or weapons, to taste and botPick. 3. Add botWith(taste) returning a pilot; botInput keeps the saathi default. 4. In the same test compare runMission(1, 1999) fingerprint with test/golden.json, without editing that file.
Check:  npm run test:one -- "bot taste: weapons first"
Expect: 1 pass, 0 fail
If stuck: Any change to the default scores alters all twenty fingerprints.

### P095.14  Measure the second taste in the sweep   [SOL] [T1]
Goal:   The sweep also runs the weapons-first pilot on fewer seeds.
Read:   tools/sweep.ts, tools/sweep-lib.ts, src/core/bot.ts
Change: tools/sweep.ts, tools/sweep-lib.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep second: rows are tagged with their taste". 2. Add taste to Row and run botWith weapons with 4 seeds by default. 3. Add --second to set that seed count, with 0 meaning skip. 4. Apply fail rules to the default taste only.
Check:  npm run test:one -- "sweep second"
Expect: 1 pass, 0 fail
If stuck: Saving both tastes under one mission id would mix them in the diff.

### P095.15  Print the spread between the two tastes   [SOL] [T1]
Goal:   A short table shows how far the two play styles differ on each mission.
Read:   tools/sweep-lib.ts, tools/sweep.ts
Change: tools/sweep-lib.ts, tools/sweep.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep spread: the difference is weapons minus saathi". 2. Add spread(rows) with win share and seconds differences. 3. Print it after the main table. 4. Mark missions where win share differs by more than 0.3.
Check:  npm run test:one -- "sweep spread"
Expect: 1 pass, 0 fail
If stuck: Compare shares, not raw wins, because the two tastes use different seed counts.

### P095.16  Simulate the card offers   [SOL] [T1]
Goal:   A function rolls many card offers for one loadout and counts how often each card appears.
Read:   src/core/levelup.ts, src/core/sim.ts, src/core/types.ts
Change: tools/card-odds.ts, test/app/sweep.test.ts
Do:     1. Write the test "card odds: the same seed gives the same counts". 2. Make a world with createWorld and expectedLoadout, then call rollChoices many times. 3. Return the share of offers containing each card. 4. Use the world's own random state only.
Check:  npm run test:one -- "card odds"
Expect: 1 pass, 0 fail
If stuck: Rolling does not apply a card, so the starting build stays fixed unless you change it.

### P095.17  Show odds early, middle and late   [SOL] [T2]
Goal:   The command prints card odds at three build stages for a chosen mission.
Read:   tools/card-odds.ts, src/core/levelup.ts, src/core/bot.ts
Change: tools/card-odds.ts
Do:     1. Build the three stages by applying 0, 4 and 10 bot-picked cards with applyChoice. 2. Print one table per stage. 3. Take the mission id from the command line, default 10. 4. Keep the exported counting function from the last pocket unchanged.
Check:  node tools/card-odds.ts 10
Expect: three tables, and no maxed card in the last one
If stuck: Apply cards with applyChoice, so limits such as weapon slots are respected.

### P095.18  Flag cards that are never offered   [SOL] [T1]
Goal:   The odds command names any card in the loadout that never appeared at any stage.
Read:   tools/card-odds.ts
Change: tools/card-odds.ts, test/app/sweep.test.ts
Do:     1. Write the test "card never: a card with zero share is listed". 2. Add neverOffered(loadout, stageCounts). 3. Ignore cards that are maxed or blocked by full slots. 4. Print "all cards offered" when the list is empty.
Check:  npm run test:one -- "card never"
Expect: 1 pass, 0 fail
If stuck: A helper card is offered one at a time in order, so later ones are not missing.

### P095.19  Run missions in parallel   [ASTRA] [T1]
Goal:   The sweep splits missions across worker threads and prints all 20 rows sorted by mission.
Read:   tools/sweep.ts, tools/sweep-lib.ts
Change: tools/sweep.ts, tools/sweep-worker.ts
Do:     1. Use node:worker_threads and add no package. 2. Give each worker one mission, seed count and taste name, and return its row. 3. Use one fewer worker than the processor count, at least one. 4. Sort rows by mission id before printing.
Check:  node tools/sweep.ts --seeds 1
Expect: 20 rows in mission order and a total time
If stuck: A pilot function cannot be sent to a worker, so send the taste name.

### P095.20  Prove parallel equals one at a time   [SOL] [T1]
Goal:   A --verify option runs parallel and serial and fails on any difference in rows.
Read:   tools/sweep.ts, tools/sweep-worker.ts, tools/sweep-lib.ts
Change: tools/sweep.ts, tools/sweep-lib.ts, test/app/sweep.test.ts
Do:     1. Write the test "sweep same: identical row lists compare equal". 2. Add sameRows(a, b) comparing rows sorted by mission id and taste. 3. Add --verify, which runs both ways with the given seeds and exits 1 on any difference. 4. Print "parallel matches serial" on success.
Check:  node tools/sweep.ts --verify --seeds 1
Expect: "parallel matches serial" and exit code 0
If stuck: Workers finish in any order, so always sort both lists by mission id before comparing them.

### P095.21  Fit the full run inside three minutes   [ASTRA] [T1]
Goal:   A default run of the sweep finishes in under 180 seconds on the builder's machine.
Read:   tools/sweep.ts, tools/sweep-worker.ts
Change: tools/sweep.ts
Do:     1. Run the sweep once with default seeds and read the total time. 2. If over 180 seconds, lower the second taste seeds first, never the default 10. 3. Print a warning line when a run passes 180 seconds. 4. Report the time and processor count.
Check:  node tools/sweep.ts
Expect: It ends with a total time under 180 seconds.
If stuck: Fewer default seeds would break the 3 of 10 rule.

### P095.22  Keep the sweep for gates only   [SOL] [T5]
Goal:   There is a sweep script, and no everyday check or pocket hint runs it.
Read:   package.json, tools/which-tests.ts, AGENTS.md
Change: package.json, AGENTS.md
Do:     1. Add the script "sweep": "node tools/sweep.ts" to package.json. 2. Add one row to the commands table in AGENTS.md: phase gates and release only. 3. Leave tools/which-tests.ts and the test scripts unchanged.
Check:  LOOK: open package.json and AGENTS.md for the sweep script and row, then run npm run which.
Expect: script and row present, and which does not mention the sweep
If stuck: Adding it to the which tool would make every mission edit pay three minutes twice.

### P095.23  Write how to read the balance report   [SOL] [T5]
Goal:   docs/BALANCE.md explains the columns, the three fail rules and what to do on a failure.
Read:   tools/sweep.ts, tools/sweep-lib.ts, docs/TESTING.md
Change: docs/BALANCE.md
Do:     1. Explain each column in one line. 2. State the three fail rules with their numbers and when to run the sweep. 3. Say that --save is used only after a change the owner accepts. 4. Note that the bot shows winnability, not fun.
Check:  LOOK: open docs/BALANCE.md.
Expect: It lists the columns, three rules, when to run and when to save.
If stuck: The bot winning is not proof that a person finds the mission fair.

### P095.24  Save the first baseline table   [SOL] [T5]
Goal:   A first full table is saved and summed up in docs/BALANCE.md.
Read:   docs/BALANCE.md, tools/sweep.ts
Change: tools/sweep-last.json, docs/BALANCE.md
Do:     1. Run node tools/sweep.ts --force-save once, so a baseline is written even if a mission fails. 2. Copy the table, run time and date into docs/BALANCE.md. 3. Record any failing mission there and do not change game numbers. 4. Run node tools/sweep.ts again and check every change reads zero.
Check:  LOOK: run node tools/sweep.ts and open docs/BALANCE.md.
Expect: every change column is zero and the document holds the same table with its date
If stuck: Later runs must never use the forced save, or a broken mission becomes the new normal.

### P095.25  Phase gate: converge and tick the success list   [SOL] [T2]
Goal:   Every success line of phase 95 points at code or a test, and the phase is marked Converged.
Read:   specs/P095/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P095/tasks.md
Do:     1. Walk each success line in specs/P095/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.

## Verification

- tools/sweep.ts prints 20 recruitment rows, 20 comparison rows and the spread. The 15 checks in test/app/sweep.test.ts cover the win, time and level pace boundaries, malformed tables, the two pilot tastes, offers and row comparison. The default bot still matches the original seed 1999 fingerprint.
- The worker and serial comparison matched over 20 missions with one recruitment seed and four weapon seeds. The first full baseline had 10 recruitment seeds and 4 weapon seeds per mission. All 20 missions cleared 3 of 10, with no balance edits. tools/sweep-last.json and docs/BALANCE.md hold that first table.
- The complete first run met the 180-second target at 148.5 seconds on the four-CPU builder. The first repeat, with concurrent WebGL rendering and testing, issued the time warning at 307.9 seconds. Every saved row had zero differences. The weapons-first and spread tables were identical.
- The sweep remains a manual balance check. The default per-pocket checks never launch the full sweep.
