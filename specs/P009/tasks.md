Converged 2026-12-22

# P009 Replay: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P009.01 [SOL] [T1] Define the input log type
- [x] P009.02 [SOL] [T1] Add the sixteenth-step stick function
- [x] P009.26 [ASTRA] [T1] Keep a recorded stick direction stable on playback
- [x] P009.03 [ASTRA] [T5] Make the rules read the quantised stick
- [x] P009.04 [ASTRA] [T3] Record the golden file again
- [x] P009.05 [SOL] [T1] Record stick changes only
- [x] P009.06 [SOL] [T1] Record card picks
- [x] P009.07 [SOL] [T1] Play back stick movement
- [x] P009.08 [SOL] [T1] Play back card picks
- [x] P009.09 [SOL] [T1] Play a whole log to its end
- [x] P009.10 [SOL] [T1] Prove mission 1 replays exactly
- [x] P009.11 [SOL] [T1] Prove mission 6 replays exactly
- [x] P009.12 [SOL] [T1] Prove mission 10 replays exactly
- [x] P009.13 [SOL] [T1] Replay a run the player quit early
- [x] P009.14 [SOL] [T1] Pack a log into a short string
- [x] P009.15 [SOL] [T1] Pack long gaps and picks
- [x] P009.16 [SOL] [T1] Refuse broken log text
- [x] P009.17 [SOL] [T1] Keep a five minute log under 20 kB
- [x] P009.18 [SOL] [T1] Save a bot replay to a file
- [x] P009.19 [SOL] [T1] Play a replay file
- [x] P009.20 [SOL] [T1] Explain bad replay files clearly
- [x] P009.21 [SOL] [T1] Keep the last replay in memory
- [x] P009.22 [SOL] [T1] Record real play in the prototype
- [x] P009.23 [SOL] [T5] Write the replay document
- [x] P009.27 [ASTRA] [T1] Shorten frequent gaps in long replays
- [x] P009.24 [SOL] [T5] Write measured log sizes
- [x] P009.25 [SOL] [T2] Phase gate: converge phase 9

### P009.01  Define the input log type   [SOL] [T1]
Goal:   An InputLog type holds everything needed to play a run again.
Read:   src/core/types.ts
Change: src/core/replay.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: a new log is empty". 2. Add type InputLog with v, seed, mission, loadout, end tick and a list of entries. 3. Make each entry a tuple of tick, mx, my and pick. 4. Add newLog that returns version 1, an empty list and end 0.
Check:  npm run test:one -- "replay: a new log is empty"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The loadout matters, because cards offered depend on it.

### P009.02  Add the sixteenth-step stick function   [SOL] [T1]
Goal:   One pure function in src/core/stick.ts turns any stick position into steps of one sixteenth.
Read:   src/core/sim.ts
Change: src/core/stick.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: stick steps". 2. Add stick(mx, my): first shrink a vector longer than 1, then round each axis to sixteenths. 3. Test (3, 0), (1, 1), (0.03, 0) and negative values. 4. Never return minus zero. 5. Return the result as a new mx and my pair and change nothing else.
Check:  npm run test:one -- "replay: stick steps"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Clamping each axis on its own before shrinking would bend a diagonal push.

### P009.03  Make the rules read the quantised stick   [ASTRA] [T5]
Goal:   The rules pass the stick through stick(), and the bot still wins every mission often enough.
Read:   src/core/sim.ts, src/core/stick.ts
Change: src/core/sim.ts
Do:     1. Import stick from src/core/stick.ts into the rules file. 2. In step, pass the input through stick before movePlayer. 3. Run the sim and confirm no mission drops below 3 wins of 10. 4. Do not run the golden test yet; it is expected to differ until the next pocket.
Check:  LOOK: run npm run sim -- all 10 and open src/core/sim.ts; every mission wins 3 or more and step calls stick.
Expect: No mission below 3 of 10, and the stick call is there.
If stuck: If one mission falls below 3, stop and report; do not tune mission numbers here.

### P009.04  Record the golden file again   [ASTRA] [T3]
Goal:   test/golden.json matches the new stick steps and the golden test passes.
Read:   tools/export.ts, docs/TESTING.md
Change: test/golden.json, src/core/sim.ts
Do:     1. Run node tools/export.ts once to write the new golden file. 2. Run npm run test:golden. 3. Add one comment in step saying input is quantised for replays. 4. Write golden re-recorded and the reason in the commit message. 5. Read the list of changed fingerprints in the diff and confirm only golden.json and the comment changed.
Check:  npm run test:golden
Expect: 1 pass, 0 fail.
If stuck: This is the only time this phase may rewrite the golden file; any later difference is a bug to fix, not to record.

### P009.05  Record stick changes only   [SOL] [T1]
Goal:   The recorder adds an entry only when the quantised stick differs from the last one.
Read:   src/core/replay.ts, src/core/stick.ts, src/core/types.ts
Change: src/core/replay.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: recorder stores changes only". 2. Add createRecorder and record(recorder, world, input), called before step. 3. Store tick, mx, my and pick -1 only when mx or my changed. 4. Always set the log end to the current tick.
Check:  npm run test:one -- "replay: recorder stores changes only"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The stick starts at zero, so a first zero input adds nothing.

### P009.06  Record card picks   [SOL] [T1]
Goal:   Every card choice is logged, and stick values during the card screen are ignored.
Read:   src/core/replay.ts, src/core/sim.ts
Change: src/core/replay.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: recorder stores picks". 2. When status is choosing and pick is zero or more, store the pick. 3. While choosing, never store a stick change. 4. Test a pick followed by the same stick as before.
Check:  npm run test:one -- "replay: recorder stores picks"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The tick does not advance while cards are up, so a pick and a move can share one tick.

### P009.07  Play back stick movement   [SOL] [T1]
Goal:   A player returns the logged stick for each tick of a world.
Read:   src/core/replay.ts
Change: src/core/replay.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: player holds last move". 2. Add createPlayer(log) with a cursor starting at zero. 3. Add nextInput(player, world) that applies every move entry up to world.tick. 4. Test that the stick holds between entries. 5. Return the current mx and my together with pick -1.
Check:  npm run test:one -- "replay: player holds last move"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Do not search the whole list each tick; move the cursor forward.

### P009.08  Play back card picks   [SOL] [T1]
Goal:   The player hands over the logged pick when cards are up.
Read:   src/core/replay.ts
Change: src/core/replay.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: player gives the pick". 2. When status is choosing, return the pick entry at the cursor and advance it. 3. Return pick -1 and do not advance if the log has no pick there. 4. Test two picks on two different ticks.
Check:  npm run test:one -- "replay: player gives the pick"
Expect: the named test is listed as passing, with 0 fail.
If stuck: A pick must never be consumed while the status is playing.

### P009.09  Play a whole log to its end   [SOL] [T1]
Goal:   playLog builds the world from the log and runs it until the run or the log ends.
Read:   src/core/replay.ts, src/core/run.ts, src/core/sim.ts
Change: src/core/replay.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: play runs to the end": a mission that ends, and an empty log stopping at end tick 90. 2. Add playLog that uses missionById, the seed and the loadout. 3. Step until the status is won or lost, or the end tick is reached. 4. Stop if cards are up and the log has no pick, so it cannot loop forever.
Check:  npm run test:one -- "replay: play runs to the end"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Endless is mission 21 and missionById already knows it.

### P009.10  Prove mission 1 replays exactly   [SOL] [T1]
Goal:   A recorded bot run of mission 1 and its replay have the same fingerprint.
Read:   src/core/replay.ts, src/core/run.ts, src/core/bot.ts
Change: test/app/replay.test.ts, src/core/replay.ts
Do:     1. Write the test "replay: mission 1 matches". 2. Add a test helper that runs runMission with a pilot which records botInput. 3. Play the log with playLog and compare fingerprint of both worlds. 4. Keep the helper in the test file so missions 6 and 10 can reuse it.
Check:  npm run test:one -- "replay: mission 1 matches"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The pilot must record before returning the input, using the same world.

### P009.11  Prove mission 6 replays exactly   [SOL] [T1]
Goal:   The bridge mission replays to the same fingerprint.
Read:   test/app/replay.test.ts, src/core/replay.ts
Change: test/app/replay.test.ts, src/core/replay.ts
Do:     1. Write the test "replay: mission 6 matches". 2. Record mission 6 on seed 1999 with the same test helper. 3. Compare fingerprint, status and kills. 4. If they differ, print the first tick where the two worlds diverge and fix the player.
Check:  npm run test:one -- "replay: mission 6 matches"
Expect: the named test is listed as passing, with 0 fail.
If stuck: A difference usually means a pick or a move was applied one tick late, or recorded after step instead of before.

### P009.12  Prove mission 10 replays exactly   [SOL] [T1]
Goal:   The boss mission replays to the same fingerprint.
Read:   test/app/replay.test.ts, src/core/replay.ts
Change: test/app/replay.test.ts, src/core/replay.ts
Do:     1. Write the test "replay: mission 10 matches". 2. Record mission 10 on seed 1999 with the same test helper. 3. Compare fingerprint, status and kills. 4. Fix the recorder or player only, never the rules, if they differ. 5. Test that the replay reached the same boss hit points as the recording.
Check:  npm run test:one -- "replay: mission 10 matches"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Mission 10 has many level-ups, so card order is the likely fault.

### P009.13  Replay a run the player quit early   [SOL] [T1]
Goal:   A log that stops in the middle replays up to the same tick.
Read:   src/core/replay.ts, test/app/replay.test.ts
Change: src/core/replay.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: stops at the end tick". 2. Record 300 ticks of mission 1, then stop. 3. Play the log and expect status playing and tick 300. 4. Compare the fingerprint with the recorded world.
Check:  npm run test:one -- "replay: stops at the end tick"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The end tick must be updated even on ticks where the stick did not change.

### P009.14  Pack a log into a short string   [SOL] [T1]
Goal:   packLog turns a log into compact text with two characters for a normal change.
Read:   src/core/replay.ts
Change: src/core/replay.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: pack round trip". 2. Use a 64 letter alphabet and a code of (mx*16+16)*33 plus my*16+16. 3. Let that code mean one tick after the previous entry. 4. Add unpackLog; test that a short log returns unchanged and each change adds two characters.
Check:  npm run test:one -- "replay: pack round trip"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Do not use btoa or Buffer, because core cannot depend on the platform.

### P009.15  Pack long gaps and picks   [SOL] [T1]
Goal:   Entries that are far apart and card picks survive packing.
Read:   src/core/replay.ts
Change: src/core/replay.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: packs gaps and picks". 2. Add codes above 1088 for a move followed by a three letter tick gap. 3. Add three more codes for picks 0, 1 and 2, also with a gap. 4. Test gaps of 0, 1, 2 and 9000 ticks.
Check:  npm run test:one -- "replay: packs gaps and picks"
Expect: the named test is listed as passing, with 0 fail.
If stuck: A gap of zero is real: a pick and a move can share a tick.

### P009.16  Refuse broken log text   [SOL] [T1]
Goal:   unpackLog returns a clear failure instead of a wrong or endless replay.
Read:   src/core/replay.ts
Change: src/core/replay.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: broken text is refused". 2. Return a union with kind ok and the log, or kind bad and a reason. 3. Refuse a wrong version, unknown mission, odd letters or a cut-off entry. 4. Test each of those four cases.
Check:  npm run test:one -- "replay: broken text is refused"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Parsed JSON is unknown, so check every field before using it.

### P009.17  Keep a five minute log under 20 kB   [SOL] [T1]
Goal:   The packed log of a five minute bot run is smaller than 20480 bytes.
Read:   src/core/replay.ts, test/app/replay.test.ts
Change: test/app/replay.test.ts, src/core/replay.ts
Do:     1. Write the test "replay: five minutes under 20 kB". 2. Record mission 8 on seed 1999, assert the end tick is at least 9000, and pack it. 3. Assert the byte length is under 20480. 4. Also check the unpacked log replays to the same fingerprint.
Check:  npm run test:one -- "replay: five minutes under 20 kB"
Expect: the named test is listed as passing, with 0 fail.
If stuck: If the bot dies early on 1999, use the next seed that reaches 9000 ticks.

### P009.18  Save a bot replay to a file   [SOL] [T1]
Goal:   node tools/replay.ts record 1 1999 out/m1.replay writes a packed log file.
Read:   src/core/replay.ts, src/core/run.ts
Change: tools/replay.ts
Do:     1. Read the words record, mission, seed and file path. 2. Run the bot while recording, then write packLog to the path, creating the folder. 3. Print mission, result, fingerprint and file size. 4. Reject a mission number outside 1 to 21 with a clear message and exit code 1. 5. Print nothing else, so the line is easy to compare.
Check:  node tools/replay.ts record 1 1999 out/m1.replay
Expect: one line with the result, fingerprint and size in bytes.
If stuck: Keep replay files under out/, which is not committed.

### P009.19  Play a replay file   [SOL] [T1]
Goal:   node tools/replay.ts play out/m1.replay prints the same result and fingerprint as recording did.
Read:   tools/replay.ts, src/core/replay.ts
Change: tools/replay.ts
Do:     1. Add the play word that reads the file and calls unpackLog and playLog. 2. Print mission, result, seconds, kills and fingerprint. 3. Run the record command first, then play, and compare the two fingerprints. 4. Exit with code 0 when the replay finishes, whether the run was won or lost.
Check:  node tools/replay.ts play out/m1.replay
Expect: a line whose fingerprint equals the one printed while recording.
If stuck: If the file is missing, record it again with the previous command.

### P009.20  Explain bad replay files clearly   [SOL] [T1]
Goal:   The tool prints one plain reason and exits with an error for a missing or broken file.
Read:   tools/replay.ts, src/core/replay.ts
Change: tools/replay.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: tool rejects a bad file" that runs the tool on nonsense text and on a missing file. 2. Print the reason from unpackLog and set exit code 1. 3. Handle an unknown command word the same way.
Check:  npm run test:one -- "replay: tool rejects a bad file"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Show no stack trace, because the owner may run this himself.

### P009.21  Keep the last replay in memory   [SOL] [T1]
Goal:   The app can store the latest packed log and hand it back for a lose-screen tip.
Read:   src/core/replay.ts
Change: src/app/lastReplay.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: last replay kept in memory". 2. Add keepLastReplay and lastReplay in a small app module. 3. Return a union with kind none or kind some and the packed text. 4. Test that a second run replaces the first.
Check:  npm run test:one -- "replay: last replay kept in memory"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Memory only: write nothing to storage here.

### P009.22  Record real play in the prototype   [SOL] [T1]
Goal:   main.ts creates a recorder at start, records before each step and keeps the packed log when a run ends.
Read:   src/web/main.ts, src/app/lastReplay.ts, src/core/replay.ts
Change: src/web/main.ts, test/app/replay.test.ts
Do:     1. Write the test "replay: the prototype records its runs": main.ts has createRecorder, record( before step( and keepLastReplay. 2. Create a recorder in start with the same seed and loadout as the world. 3. Call record just before step in the frame loop, and keep the packed log on won or lost. 4. Run npm run typecheck as well; it must exit 0.
Check:  npm run test:one -- "replay: the prototype records"
Expect: 1 pass, 0 fail
If stuck: Read the seed into a variable first, or the log gets a different seed from the world.

### P009.23  Write the replay document   [SOL] [T5]
Goal:   docs/REPLAY.md explains what is recorded, the packed format and how to use the tool.
Read:   src/core/replay.ts, tools/replay.ts
Change: docs/REPLAY.md
Do:     1. Describe the log fields and the sixteenth step rule in plain words. 2. Show the two tool commands with one example each. 3. List the packing codes in a small table. 4. Say a replay works only with the same rules version.
Check:  LOOK: open docs/REPLAY.md; log fields, stick rule, two tool commands, code table and version warning are there.
Expect: All five parts are visible.
If stuck: A rules change makes old replays play differently, so say it plainly.

### P009.24  Write measured log sizes   [SOL] [T5]
Goal:   docs/REPLAY.md shows the real packed size for missions 1, 6, 8 and 10.
Read:   tools/replay.ts, docs/REPLAY.md
Change: docs/REPLAY.md
Do:     1. Record missions 1, 6, 8 and 10 with seed 1999 using the tool. 2. Add a table with seconds, size in bytes and fingerprint match yes or no. 3. Flag any five minute run near the 20 kB limit. 4. Say which run is the largest and how far it is from the limit.
Check:  LOOK: open docs/REPLAY.md; rows for missions 1, 6, 8 and 10 show seconds, size under 20480 and match.
Expect: Four filled rows and the largest run named.
If stuck: Write the measured numbers, not estimates.

### P009.25  Phase gate: converge phase 9   [SOL] [T2]
Goal:   Every success line of this phase points at real code or a test, and the phase file is marked Converged.
Read:   specs/P009/spec.md, specs/P009/tasks.md, docs/TESTING.md
Change: specs/P009/tasks.md
Do:     1. Walk the success list in spec.md and point at the code or test for each line. 2. Append any missing work as new lines at the end of tasks.md without editing old lines. 3. Mark the phase Converged with the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not mark it Converged while any success line still has nothing to point at.

### P009.26  Keep a recorded stick direction stable on playback   [ASTRA] [T1]
Goal:   Sending a recorded pair through the rule input filter again never changes either axis.
Read:   src/core/stick.ts, test/app/replay.test.ts
Change: src/core/stick.ts, test/app/replay.test.ts
Do:     Check all integer pairs in the sixteenth-step square and headings all around its circular boundary. Correct the rounded edge cases that otherwise move a second time when read back. Preserve the existing stick examples.
Check:  npm run test:one -- "replay: stick"
Expect: Both stick tests pass without changing mission definitions.
If stuck: The rounded pair 15/16 and 7/16 can cross a rounding boundary on the second pass.

### P009.27  Shorten frequent gaps in long replays   [ASTRA] [T1]
Goal:   The full 450-second boss fight fits under the P009.24 file limit with every input intact.
Read:   src/core/replay.ts, test/app/replay.test.ts, docs/REPLAY.md
Change: src/core/replay.ts, test/app/replay.test.ts, docs/REPLAY.md
Do:     Reserve extension codes for two-tick and short gaps. Preserve decoding of existing replays. Verify all boundary gaps and the complete seed 1999 Mission 10 log against the decoded input and fingerprint. Document the new codes.
Check:  npm run test:one -- "replay: short gaps"
Expect: No loss of precision or ticks. The Mission 10 replay stays under 20480 bytes.
If stuck: Keep zero gaps, card picks and long gaps in their original representation.

## Phase evidence

- The replay tests in `test/app/replay.test.ts` compare end fingerprints on missions 1, 6 and 10. The boss case also checks health during battle. P009.26 covers repeated quantisation, and P009.04 updated the reference outcomes once for these rules.
- The five-minute mission 8 run took 10,750 bytes. Mission 10 first exceeded the file check. P009.27 saved space by using shorter gap codes and compared every unpacked input to the original.
- Both `tools/replay.ts` commands and four measured results appear in `docs/REPLAY.md`. All four runs matched. The broken file cases include an absent file and malformed JSON with a single plain error.
- `src/web/main.ts` records play before each step. A browser run ended at tick 2373 with 60 kills, and the saved test capture reproduced that outcome in the CLI. Only the latest packed log stays in app memory.
