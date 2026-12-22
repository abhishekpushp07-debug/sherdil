Converged 2026-12-22

# P007 Performance baseline: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P007.01 [SOL] [T1] Read bench arguments
- [x] P007.02 [SOL] [T1] Work out mean and p99
- [x] P007.03 [ASTRA] [T1] Time every tick with the bot playing
- [x] P007.04 [SOL] [T1] Keep going until the seconds are done
- [x] P007.05 [SOL] [T1] Add a stay-alive option for long runs
- [x] P007.06 [SOL] [T1] Skip the warm-up ticks
- [x] P007.07 [SOL] [T5] Print one bench line and add the script
- [x] P007.08 [SOL] [T5] Record missions 1 and 8
- [x] P007.09 [SOL] [T5] Record missions 18 and 20
- [x] P007.10 [SOL] [T5] Record Endless at ten minutes
- [x] P007.11 [SOL] [T5] Note the machine used
- [x] P007.12 [SOL] [T1] Set the four millisecond budget
- [x] P007.13 [SOL] [T1] Make an over-budget run fail
- [x] P007.14 [ASTRA] [T1] Add a crowded stress case
- [x] P007.15 [SOL] [T5] Run all budget cases at once
- [x] P007.16 [ASTRA] [T1] Build a dummy practice range
- [x] P007.17 [SOL] [T1] Measure one weapon at one level
- [x] P007.18 [SOL] [T1] Print damage per second from the command line
- [x] P007.19 [SOL] [T5] Record the weapon range table
- [x] P007.20 [ASTRA] [T1] Capture one CPU profile
- [x] P007.21 [ASTRA] [T5] List the five hottest functions
- [x] P007.22 [ASTRA] [T1] Count new objects made each tick
- [x] P007.23 [SOL] [T5] Record allocations for the busy cases
- [x] P007.24 [ASTRA] [T5] Decide whether crowd speed work is needed
- [x] P007.25 [SOL] [T2] Phase gate: converge phase 7

### P007.01  Read bench arguments   [SOL] [T1]
Goal:   The bench tool turns mission and seconds words into a typed request and rejects nonsense.
Read:   tools/sim.ts, src/core/run.ts
Change: tools/bench.ts, test/app/bench.test.ts
Do:     1. Write the test "bench: args are parsed": defaults, mission 8 for 30 seconds, unknown mission and zero seconds rejected. 2. Export parseArgs that returns mission id and seconds, defaulting to mission 1 and 60. 3. Reject an unknown mission or seconds below one with a clear message. 4. Keep the command line part from running when a test imports the file.
Check:  npm run test:one -- "bench: args are parsed"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Mission 21 is Endless and missionById already knows it.

### P007.02  Work out mean and p99   [SOL] [T1]
Goal:   Two pure functions give the mean and the 99th percentile of a list of times.
Read:   tools/bench.ts
Change: tools/bench.ts, test/app/bench.test.ts
Do:     1. Write the test "bench: p99 of one to a hundred", also checking mean of 1,2,3 and an empty list. 2. Export mean and percentile functions that take a list of numbers. 3. Sort a copy before picking the percentile, and return zero for an empty list. 4. Expect 99 for the numbers one to a hundred.
Check:  npm run test:one -- "bench: p99 of one to a hundred"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The default sort compares numbers as words, so pass a compare function.

### P007.03  Time every tick with the bot playing   [ASTRA] [T1]
Goal:   The tool records how many milliseconds each rule step takes while the bot plays.
Read:   src/core/run.ts, src/core/bot.ts, tools/bench.ts
Change: tools/bench.ts, test/app/bench.test.ts
Do:     1. Write the test "bench: one time per tick". 2. Export benchRun that creates the world with expectedLoadout and seed 1999. 3. Call botInput, then time only step with performance.now. 4. Return the list of times, one for each tick where the status was playing.
Check:  npm run test:one -- "bench: one time per tick"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Card picks do not move the clock, so do not count them as ticks.

### P007.04  Keep going until the seconds are done   [SOL] [T1]
Goal:   A run that ends early starts again with the next seed until enough ticks are measured.
Read:   tools/bench.ts
Change: tools/bench.ts, test/app/bench.test.ts
Do:     1. Write the test "bench: restarts after a run ends". 2. Loop over seeds 1999, 2000 and onward until seconds times 30 ticks are recorded. 3. Count the runs used and return that count with the times. 4. Test by asking for more seconds than mission 1 lasts.
Check:  npm run test:one -- "bench: restarts after a run ends"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Mission 1 ends at 180 seconds, so one run can never give 600.

### P007.05  Add a stay-alive option for long runs   [SOL] [T1]
Goal:   With --alive the bench refills the soldier before each tick, so a long run does not end by death.
Read:   tools/bench.ts, src/core/types.ts
Change: tools/bench.ts, test/app/bench.test.ts
Do:     1. Write the test "bench: alive soldier never dies": a soldier at 1 hp is full again before the step. 2. Parse the --alive flag in parseArgs. 3. Before each step set the soldier hp to maxHp from the tool, not from core. 4. Also check that a 30 second Endless run with the flag uses one run.
Check:  npm run test:one -- "bench: alive soldier never dies"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Never add this switch to the rules themselves.

### P007.06  Skip the warm-up ticks   [SOL] [T1]
Goal:   The first ninety ticks are played but left out of the times, so engine start-up does not spoil the numbers.
Read:   tools/bench.ts
Change: tools/bench.ts, test/app/bench.test.ts
Do:     1. Write the test "bench: warm-up is skipped": ticks played equal ticks recorded plus 90. 2. Add a warm-up count of 90 ticks before recording starts. 3. Play those ticks normally, then record the requested number. 4. Return the played count and assert the list length is seconds times 30.
Check:  npm run test:one -- "bench: warm-up is skipped"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The warm-up must not be subtracted from the requested length, or short runs come out empty.

### P007.07  Print one bench line and add the script   [SOL] [T5]
Goal:   npm run bench prints mission, ticks, mean, p99, max, peak enemies and peak shots on one line.
Read:   tools/bench.ts, package.json
Change: tools/bench.ts, package.json, docs/COMMANDS.md
Do:     1. Track the highest enemy and shot counts outside the timed part. 2. Print mission, ticks, mean, p99, max and both peaks on one line, milliseconds with three decimals. 3. Add the script bench that runs node tools/bench.ts. 4. Add a bench row with the name in backticks to docs/COMMANDS.md.
Check:  LOOK: run npm run bench -- 1 30; one line shows mission, ticks, mean, p99, max and two peak counts.
Expect: One line with all seven values.
If stuck: Printing inside the timed loop would ruin the timing.

### P007.08  Record missions 1 and 8   [SOL] [T5]
Goal:   docs/BASELINE.md holds bench numbers for missions 1 and 8.
Read:   docs/BASELINE.md, tools/bench.ts
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 1 180 and node tools/bench.ts 8 300 three times each. 2. Add a table with mission, seconds, mean, p99, peak enemies and peak shots. 3. Write the middle of the three p99 values, not the best one. 4. Say under the table that the bench times the rules only, not drawing or sound.
Check:  LOOK: open docs/BASELINE.md; rows for missions 1 and 8 have all six columns filled, with the note below.
Expect: Two filled rows and the rules-only note.
If stuck: Close other heavy programs first or the numbers jump.

### P007.09  Record missions 18 and 20   [SOL] [T5]
Goal:   The baseline table also holds missions 18 and 20.
Read:   docs/BASELINE.md, tools/bench.ts
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 18 300 --alive three times. 2. Run node tools/bench.ts 20 420 --alive three times. 3. Add both rows with the middle p99 value and note that the soldier was kept alive. 4. Add one line under the table saying mission 18 has both night and blizzard.
Check:  LOOK: open docs/BASELINE.md; rows for missions 18 and 20 are filled and say the soldier was kept alive.
Expect: Two filled rows and both notes.
If stuck: A dead soldier ends the run early and hides the busy minutes.

### P007.10  Record Endless at ten minutes   [SOL] [T5]
Goal:   The table has a row for ten minutes of Endless, including the final busy minute.
Read:   docs/BASELINE.md, tools/bench.ts
Change: docs/BASELINE.md, tools/bench.ts
Do:     1. Print a second p99 for the last 60 seconds of each run. 2. Run node tools/bench.ts 21 600 --alive three times. 3. Add the row with whole-run p99 and last-minute p99. 4. Say under the table what the last-minute number means.
Check:  LOOK: open docs/BASELINE.md; the Endless row shows a whole-run p99 and a last-minute p99, explained below.
Expect: One Endless row with two p99 numbers and the sentence.
If stuck: Average numbers over ten minutes hide the late crowd, which is why the last minute is measured separately.

### P007.11  Note the machine used   [SOL] [T5]
Goal:   The baseline says which machine and Node version produced the numbers.
Read:   docs/BASELINE.md
Change: docs/BASELINE.md, tools/bench.ts
Do:     1. Add a --machine flag that prints Node version, CPU model and core count. 2. Write that line above the table. 3. Add one sentence saying numbers from other machines cannot be compared. 4. Add the printed line to docs/BASELINE.md exactly as the tool gives it, above the results table.
Check:  LOOK: open docs/BASELINE.md; the line above the table shows Node version, CPU model and core count.
Expect: The machine line and the cannot-compare sentence.
If stuck: Use the built-in os module for CPU facts and add no package; some machines report an empty model name, so print unknown then.

### P007.12  Set the four millisecond budget   [SOL] [T1]
Goal:   The bench tool says OK or OVER against a p99 budget of 4 ms.
Read:   tools/bench.ts
Change: tools/bench.ts, test/app/bench.test.ts
Do:     1. Write the test "bench: budget verdict": 3.9 is OK, 4 is OVER, and the printed line ends with the verdict. 2. Export BUDGET_MS equal to 4 and a verdict function returning OK or OVER. 3. Treat exactly 4 as OVER, because the budget is under 4. 4. Add the verdict to the printed line. 5. Keep the constant in the bench tool so later tools can import the same number.
Check:  npm run test:one -- "bench: budget verdict"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The verdict uses p99, never the mean.

### P007.13  Make an over-budget run fail   [SOL] [T1]
Goal:   With --check, an OVER verdict maps to exit code 1, and bench.ts sets the process exit code from it.
Read:   tools/bench.ts
Change: tools/bench.ts, test/app/bench.test.ts, docs/BASELINE.md
Do:     1. Write the test "bench: check flag sets exit code": OVER gives 1, OK gives 0, and bench.ts sets process.exitCode. 2. Parse --check and export a function that returns the exit code from the verdict. 3. Set process.exitCode from it only when --check is given. 4. Write one line about the budget and the flag in docs/BASELINE.md.
Check:  npm run test:one -- "bench: check flag sets exit code"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Setting process.exit would cut off the printed line.

### P007.14  Add a crowded stress case   [ASTRA] [T1]
Goal:   With --stress the bench keeps 220 enemies and 300 shots on the map and times the rules.
Read:   src/core/foes.ts, tools/bench.ts
Change: tools/bench.ts, test/app/bench.test.ts
Do:     1. Write the test "bench: stress keeps the crowd". 2. Parse --stress and use the Endless record with the soldier kept alive. 3. Before each tick top up to 220 enemies with spawn and to 300 shots. 4. Copy an existing shot shape, half from us and half from them.
Check:  npm run test:one -- "bench: stress keeps the crowd"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The top-up itself must stay outside the timed part.

### P007.15  Run all budget cases at once   [SOL] [T5]
Goal:   One command prints all five baseline cases and the stress case with verdicts.
Read:   tools/bench.ts
Change: tools/bench-all.ts, package.json, docs/COMMANDS.md
Do:     1. Run missions 1, 8, 18, 20, Endless 600 with the soldier alive, and the stress case using benchRun. 2. Print one line for each case with its verdict, and exit 0 even when one says OVER. 3. Add the script bench:all. 4. Add a bench:all row with the name in backticks to docs/COMMANDS.md.
Check:  LOOK: run npm run bench:all; six lines appear, one per case, each ending in OK or OVER.
Expect: Six lines, each with a verdict.
If stuck: Run the cases one after another, never in parallel, or they steal processor time from each other and every number looks worse.

### P007.16  Build a dummy practice range   [ASTRA] [T1]
Goal:   A world with no waves holds still dummies that never die.
Read:   src/core/sim.ts, src/core/types.ts
Change: tools/range.ts, test/app/range.test.ts
Do:     1. Write the test "range: dummies stay in place". 2. Export makeRange with a flat map and dummies at 70, 220 and 320 pixels. 3. Export tickRange that resets dummy position and hp, refills the soldier, then steps. 4. Test that after 90 ticks every dummy is alive and unmoved.
Check:  npm run test:one -- "range: dummies stay in place"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Cards can appear on level-up, so reset soldier xp each tick.

### P007.17  Measure one weapon at one level   [SOL] [T1]
Goal:   A function returns damage per second for a chosen weapon and level on the range.
Read:   tools/range.ts, src/core/data/arsenal.ts
Change: tools/range.ts, test/app/range.test.ts
Do:     1. Write the test "range: level 8 beats level 1". 2. Set every weapon to zero, then only the chosen one to the chosen level. 3. Run 60 seconds and divide stats.damageDealt by 60. 4. Test that INSAS level 8 gives more than level 1.
Check:  npm run test:one -- "range: level 8 beats level 1"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The soldier starts with INSAS, so clear it when measuring another weapon.

### P007.18  Print damage per second from the command line   [SOL] [T1]
Goal:   node tools/range.ts insas 1 prints one line with the measured damage per second.
Read:   tools/range.ts, tools/sim.ts
Change: tools/range.ts
Do:     1. Read weapon id and level from the command line. 2. Reject an unknown weapon or a level outside 1 to 8 with a clear message. 3. Accept the word all to print every weapon at levels 1, 4 and 8.
Check:  node tools/range.ts insas 1
Expect: one line with insas, level 1 and a number above zero.
If stuck: The command line part must not run when the test imports the file.

### P007.19  Record the weapon range table   [SOL] [T5]
Goal:   docs/PERFORMANCE.md lists damage per second for all seven weapons at levels 1, 4 and 8.
Read:   tools/range.ts
Change: docs/PERFORMANCE.md
Do:     1. Create docs/PERFORMANCE.md with a short heading for weapon range results. 2. Run node tools/range.ts all and paste the numbers as one table. 3. Note any weapon whose level 8 is not stronger than level 4, without changing it. 4. Write the date and the command used above the table.
Check:  LOOK: open docs/PERFORMANCE.md; a table has seven weapons at levels 1, 4 and 8, with date and command above.
Expect: Twenty-one numbers in one table.
If stuck: This records balance facts only; no weapon number may change here, even if one looks clearly too weak or too strong.

### P007.20  Capture one CPU profile   [ASTRA] [T1]
Goal:   A tool runs the ten minute Endless bench once under the Node profiler and saves the file.
Read:   tools/bench.ts
Change: tools/profile.ts, .gitignore
Do:     1. Spawn node with --cpu-prof and a --cpu-prof-dir inside out/prof. 2. Pass the bench arguments 21 600 --alive to it. 3. Make sure out/ is listed in .gitignore. 4. Print the path of the saved profile. 5. Do not open or print the profile file itself.
Check:  node tools/profile.ts
Expect: it prints the path of one cpuprofile file under out/prof.
If stuck: The profile file is large, so never read it into the chat or commit it to the repository.

### P007.21  List the five hottest functions   [ASTRA] [T5]
Goal:   docs/PERFORMANCE.md names the five functions that use the most time.
Read:   tools/profile.ts, docs/PERFORMANCE.md
Change: tools/profile.ts, docs/PERFORMANCE.md
Do:     1. Parse the saved profile JSON and add up self time by function and file. 2. Print only the top five with their share in percent. 3. Copy those five lines into docs/PERFORMANCE.md under a hot spots heading. 4. Write one plain sentence saying which of the five is our own code.
Check:  LOOK: open docs/PERFORMANCE.md; a hot spots heading has five lines with function, file and percent, then one sentence.
Expect: Five hot spots and the sentence about our own code.
If stuck: Idle and garbage collector entries are not our functions, but note the collector share separately because allocation causes it.

### P007.22  Count new objects made each tick   [ASTRA] [T1]
Goal:   A debug function counts objects it has not seen before, such as a new shot, without touching core.
Read:   src/core/types.ts, tools/bench.ts
Change: tools/allocs.ts, test/app/allocs.test.ts
Do:     1. Write the test "allocs: a new shot is counted". 2. Export countNew that remembers seen objects in a WeakSet. 3. After each step count unseen enemies, shots, blasts, pick-ups, events, their vectors and replaced arrays. 4. Test with a hand-made world where one shot is added.
Check:  npm run test:one -- "allocs: a new shot is counted"
Expect: the named test is listed as passing, with 0 fail.
If stuck: A replaced list after filter is a new array even when nothing was removed.

### P007.23  Record allocations for the busy cases   [SOL] [T5]
Goal:   docs/PERFORMANCE.md shows mean and highest new objects per tick for five cases.
Read:   tools/allocs.ts, docs/PERFORMANCE.md
Change: tools/allocs.ts, docs/PERFORMANCE.md
Do:     1. Add a command line part that takes mission and seconds and prints mean and highest count. 2. Run it for missions 1, 8, 18, 20 and Endless 600. 3. Add the five rows and say this count misses short-lived temporary objects. 4. Write one sentence under the rows naming the busiest case.
Check:  LOOK: open docs/PERFORMANCE.md; five allocation rows show mean and highest count, with the two sentences.
Expect: Five rows, the missed-temporaries note and the busiest case.
If stuck: This is a rough debug count, so do not present it as memory use.

### P007.24  Decide whether crowd speed work is needed   [ASTRA] [T5]
Goal:   docs/DECISIONS.md states in one fixed line whether phase 8 is needed, with the numbers behind it.
Read:   docs/PERFORMANCE.md, docs/BASELINE.md, docs/DECISIONS.md
Change: docs/DECISIONS.md
Do:     1. Run node tools/bench-all.ts once and read the six verdicts. 2. Write PHASE8: needed if any case is OVER, otherwise PHASE8: not needed. 3. Under the line add each p99 and the stress result. 4. Say that a slow phone may be several times slower, and that this is a guess.
Check:  LOOK: open docs/DECISIONS.md; one line reads PHASE8: needed or not needed, with each p99 and stress under it.
Expect: The fixed line matches the verdicts and the numbers are listed.
If stuck: Decide from the measured numbers only, even if a speed-up looks easy.

### P007.25  Phase gate: converge phase 7   [SOL] [T2]
Goal:   Every success line of this phase points at real code or a test, and the phase file is marked Converged.
Read:   specs/P007/spec.md, specs/P007/tasks.md, docs/TESTING.md
Change: specs/P007/tasks.md
Do:     1. Walk the success list in spec.md and point at the code or test for each line. 2. Append any missing work as new lines at the end of tasks.md without editing old lines. 3. Mark the phase Converged with the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not mark it Converged while any success line still has nothing to point at.

## Phase evidence

- The three-run table in `docs/BASELINE.md` covers missions 1, 8, 18, 20 and Endless. Their median-run p99 values were 0.188, 0.570, 0.666, 0.455 and 0.452 ms. Each meets the strict 4 ms rule budget.
- The first six-case run in P007.15 passed all five regular cases and exceeded the budget at 5.576 ms under stress. The repeat in P007.24 is recorded with its decision and all six verdicts in `docs/DECISIONS.md`.
- `docs/PERFORMANCE.md` reports all 21 weapon and level combinations, five sampled CPU hot spots and the five allocation samples. The profile stays out of source control.
- The game rules and the rendering code have separate costs. These Node measurements do not establish a frame rate on a phone.
