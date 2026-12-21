# P097 Tuning from play: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P097.01 [SOL] [T5] List the fifteen changes with safe ranges
- [ ] P097.02 [ASTRA] [T4] Build the one-change check tool
- [ ] P097.03 [SOL] [T4] Apply agreed change 1
- [ ] P097.04 [SOL] [T4] Apply agreed change 2
- [ ] P097.05 [SOL] [T4] Apply agreed change 3
- [ ] P097.06 [SOL] [T4] Apply agreed change 4
- [ ] P097.07 [SOL] [T4] Apply agreed change 5
- [ ] P097.08 [SOL] [T4] Apply agreed change 6
- [ ] P097.09 [SOL] [T4] Apply agreed change 7
- [ ] P097.10 [SOL] [T4] Apply agreed change 8
- [ ] P097.11 [SOL] [T4] Apply agreed change 9
- [ ] P097.12 [SOL] [T4] Apply agreed change 10
- [ ] P097.13 [SOL] [T4] Apply agreed change 11
- [ ] P097.14 [SOL] [T4] Apply agreed change 12
- [ ] P097.15 [SOL] [T4] Apply agreed change 13
- [ ] P097.16 [SOL] [T4] Apply agreed change 14
- [ ] P097.17 [SOL] [T4] Apply agreed change 15
- [ ] P097.18 [SOL] [T5] Work out star targets from real wins
- [ ] P097.19 [SOL] [T5] Set the new star targets
- [ ] P097.20 [YOU] [T5] Review shop prices and ad frequency
- [ ] P097.21 [ASTRA] [T3] Re-record the golden file once
- [ ] P097.22 [ASTRA] [T4] Sweep all missions and repair losers
- [ ] P097.23 [SOL] [T5] Update the Game Bible data export
- [ ] P097.24 [YOU] [T5] Replay the five most changed missions
- [ ] P097.25 [SOL] [T2] Phase gate: converge phase 97

### P097.01  List the fifteen changes with safe ranges   [SOL] [T5]
Goal:   Each of the fifteen agreed changes is one data row with mission, field, old, new, lowest and highest value.
Read:   specs/P096/changes.md, src/core/data/missions.ts
Change: specs/P097/changes.json
Do:     1. Write one row per agreed change, numbered 1 to 15, with mission number and field in missions.ts. 2. Copy today's value from the code as old and the agreed value as new. 3. Set lowest and highest: growth 30 percent either side, other mission numbers 20 percent either side. 4. If a row names a weapon, an enemy or a value outside its range, stop and ask the owner.
Check:  LOOK: open specs/P097/changes.json and see 15 rows with every new value between lowest and highest.
Expect: fifteen complete rows
If stuck: All fifteen are mission numbers, so never clip a value to make it fit.

### P097.02  Build the one-change check tool   [ASTRA] [T4]
Goal:   One command checks that rows are in range, or that change N is live and its mission still winnable.
Read:   specs/P097/changes.json, tools/sim.ts, src/core/data/missions.ts
Change: tools/tune.ts
Do:     1. Read the changes file and each live value from the exported mission data. 2. With N equal to 0, require every new inside its range and every live value equal to old or new. 3. With N from 1 to 15, require live equals new, run 10 bot seeds on that mission and fail below 3 wins. 4. For N above 0, append the win count to specs/P097/log.md.
Check:  node tools/tune.ts 0
Expect: 15 rows in range, exit code 0
If stuck: Read the value through the exported data, not by searching the source text.

### P097.03  Apply agreed change 1   [SOL] [T4]
Goal:   The number in row 1 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 1 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 1
Expect: change 1 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.04  Apply agreed change 2   [SOL] [T4]
Goal:   The number in row 2 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 2 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 2
Expect: change 2 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.05  Apply agreed change 3   [SOL] [T4]
Goal:   The number in row 3 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 3 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 3
Expect: change 3 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.06  Apply agreed change 4   [SOL] [T4]
Goal:   The number in row 4 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 4 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 4
Expect: change 4 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.07  Apply agreed change 5   [SOL] [T4]
Goal:   The number in row 5 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 5 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 5
Expect: change 5 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.08  Apply agreed change 6   [SOL] [T4]
Goal:   The number in row 6 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 6 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 6
Expect: change 6 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.09  Apply agreed change 7   [SOL] [T4]
Goal:   The number in row 7 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 7 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 7
Expect: change 7 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.10  Apply agreed change 8   [SOL] [T4]
Goal:   The number in row 8 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 8 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 8
Expect: change 8 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.11  Apply agreed change 9   [SOL] [T4]
Goal:   The number in row 9 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 9 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 9
Expect: change 9 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself. Growth is not a literal in the record: add the line growth: <value> to that mission; scale() gives the default.

### P097.12  Apply agreed change 10   [SOL] [T4]
Goal:   The number in row 10 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 10 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 10
Expect: change 10 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.13  Apply agreed change 11   [SOL] [T4]
Goal:   The number in row 11 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 11 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 11
Expect: change 11 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.14  Apply agreed change 12   [SOL] [T4]
Goal:   The number in row 12 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 12 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 12
Expect: change 12 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.15  Apply agreed change 13   [SOL] [T4]
Goal:   The number in row 13 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 13 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 13
Expect: change 13 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.16  Apply agreed change 14   [SOL] [T4]
Goal:   The number in row 14 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 14 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 14
Expect: change 14 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.17  Apply agreed change 15   [SOL] [T4]
Goal:   The number in row 15 of the changes file is live and its mission is still winnable.
Read:   specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts
Do:     1. Read row 15 only and find that mission's field in missions.ts. 2. Change that one number from old to new; touch nothing else. 3. If the old value does not match the code, stop and report instead of guessing. 4. Run the check; the tool itself records the win count in specs/P097/log.md.
Check:  node tools/tune.ts 15
Expect: change 15 applied, in range, 3 or more wins of 10
If stuck: Under 3 wins means undo the number and ask the owner; never widen the range yourself.

### P097.18  Work out star targets from real wins   [SOL] [T5]
Goal:   A tool prints new star targets from the real wins on record, keeping the old one below five wins.
Read:   specs/P096/forms.md, specs/P097/changes.json
Change: tools/stars.ts, specs/P097/wins.csv
Do:     1. Put each real win from forms.md that has seconds, kills or health lost into wins.csv; guess nothing. 2. Speed target: the middle value of kills on survive or hold missions, else of time. 3. Health target: the health lost that only the best third of winners stayed within. 4. Print old and new targets; keep the old one where a mission has under five wins.
Check:  node tools/stars.ts
Expect: a table of twenty missions with old and new targets
If stuck: For time and health smaller is better; for kills bigger is better.

### P097.19  Set the new star targets   [SOL] [T5]
Goal:   Mission star targets equal what the star tool printed, except fields the owner's fifteen changes already set.
Read:   tools/stars.ts, specs/P097/wins.csv, src/core/data/missions.ts
Change: src/core/data/missions.ts, specs/P097/log.md
Do:     1. Run node tools/stars.ts and copy each new target into that mission's par numbers. 2. Skip any mission field that specs/P097/changes.json already changes, and leave kept missions alone. 3. Run npm test, and change no waves, goals, rewards or Endless numbers. 4. Note in specs/P097/log.md which missions had too few real wins.
Check:  LOOK: run node tools/stars.ts again and compare the old and new columns.
Expect: old equals new in every row, except rows noted in the log as owner changes
If stuck: Par is seconds or kills depending on the goal kind; do not mix them.

### P097.20  Review shop prices and ad frequency   [YOU] [T5]
Goal:   specs/P097/shop_ads.md states each price or ad change, or no change, from numbers the owner ran.
Read:   docs/QUERIES.md, design/shop.json
Change: specs/P097/shop_ads.md, design/shop.json
Do:     1. Write three short SQL queries in shop_ads.md: shop buys, mission ends and ads shown. 2. Kaho: "Supabase ke 'SQL Editor' mein ye teen query chalao aur result yahan paste karo. Koi key mat bhejna." 3. Compare coins earned with item prices; ads may only become rarer than 1 in 3 and 90 seconds. 4. Write each change or "no change" with its number, and edit design/shop.json only if supported.
Check:  YOU: he pastes the three query results, or writes that they returned no rows.
Expect: a number or "no rows" beside every decision in shop_ads.md
If stuck: With very few players the honest answer is usually no change.

### P097.21  Re-record the golden file once   [ASTRA] [T3]
Goal:   The golden fingerprints match the tuned rules and the reason is written down.
Read:   tools/export.ts, specs/P097/log.md
Change: test/golden.json, src/core/data/missions.ts, specs/P097/log.md
Do:     1. Add one comment line at the top of the mission data: tuned from play, see specs/P097. 2. Run `node tools/export.ts` once to write new fingerprints. 3. Check that no mission in its printout is under 3 wins of 10. 4. Commit with the words golden re-recorded and why.
Check:  npm run test:golden
Expect: 1 pass, 0 fail
If stuck: Re-record only here; a golden failure earlier in this phase was expected, but a failure after this pocket is not.

### P097.22  Sweep all missions and repair losers   [ASTRA] [T4]
Goal:   All twenty missions are won by the bot at least 3 times in 10.
Read:   specs/P097/log.md, specs/P097/changes.json, src/core/data/missions.ts
Change: src/core/data/missions.ts, test/golden.json, specs/P097/log.md
Do:     1. Run the sweep and copy the win column into specs/P097/log.md. 2. For a mission under 3, step its own change halfway back toward the old value and log it. 3. If anything changed, run node tools/export.ts once more and note it. 4. Stop and tell the owner if a failing mission has no change of its own or still fails after three steps.
Check:  npm run sim -- all 10
Expect: every mission shows 3/10 or better
If stuck: Each change touches one mission, so a failure elsewhere means something else broke.

### P097.23  Update the Game Bible data export   [SOL] [T5]
Goal:   specs/P097/export.md lists the tuned values, and server/bounds.sql matches the new mission numbers.
Read:   tools/export.ts, specs/P097/log.md, tools/bounds.ts
Change: specs/P097/export.md, server/bounds.sql
Do:     1. Run node tools/export.ts and node tools/bounds.ts, and confirm both finish. 2. Search out/data.json for three changed missions and compare their numbers with the code. 3. Write in specs/P097/export.md the date, the changed missions and old and new values. 4. Run git status and report if test/golden.json changed, which it should not.
Check:  LOOK: open specs/P097/export.md beside missions.ts and check the three missions.
Expect: the three missions show the live values, with old and new
If stuck: The data file is very large, so search it and never print it whole.

### P097.24  Replay the five most changed missions   [YOU] [T5]
Goal:   The owner has replayed the five most changed missions and has the new score limits on the server.
Read:   specs/P097/log.md
Change: specs/P097/replay.md, specs/P097/tasks.md
Do:     1. Pick the five missions with the biggest percentage changes, then run node tools/apk.ts and adb install -r. 2. Kaho: "Paanch mission do-do baar khelo. Har ek par likho: 'behtar', 'same' ya 'kharab', aur kharab ho to kyon." 3. Kaho: "Supabase 'SQL Editor' mein server/bounds.sql paste karke 'Run' dabao, phir 'Success' likho." 4. Write the verdicts in replay.md, and add a task line for each kharab.
Check:  YOU: he sends five verdicts and writes that bounds.sql ran with "Success".
Expect: five verdicts and the server line in replay.md
If stuck: Install the new build first, or he will be judging the old numbers.

### P097.25  Phase gate: converge phase 97   [SOL] [T2]
Goal:   Every success line in the spec points at a real file or test, and missing work is written down as new pockets.
Read:   specs/P097/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P097/tasks.md
Do:     1. Walk each success line in specs/P097/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.
