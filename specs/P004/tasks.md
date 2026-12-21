Converged 2026-12-21

# P004 Determinism guard: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P004.01 [SOL] [T5] Document the fixed order of one tick
- [x] P004.02 [SOL] [T1] Snapshot event types for sixty ticks
- [x] P004.03 [SOL] [T1] Check that a waiting card freezes time
- [x] P004.04 [ASTRA] [T1] Forbid Math.hypot under core
- [x] P004.05 [ASTRA] [T1] Forbid Date.now under core
- [x] P004.06 [ASTRA] [T1] Forbid performance.now under core
- [x] P004.07 [SOL] [T5] List the forbidden calls in the document
- [x] P004.08 [ASTRA] [T1] Write a failing fingerprint test for saathi
- [x] P004.09 [ASTRA] [T1] Add enemy count to the fingerprint
- [x] P004.10 [ASTRA] [T3] Re-record the golden file once
- [x] P004.11 [SOL] [T1] Prove filtering keeps insertion order
- [x] P004.12 [SOL] [T1] Keep enemy ids rising through a run
- [x] P004.13 [ASTRA] [T1] Check the target sort has a tie breaker
- [x] P004.14 [SOL] [T1] Throw on a card index out of range
- [x] P004.15 [SOL] [T1] Cover the other bad card picks
- [x] P004.16 [SOL] [T5] Write the number rules
- [x] P004.17 [ASTRA] [T1] Run each early mission twice and compare
- [x] P004.18 [ASTRA] [T1] Extend the repeat test to every mission
- [x] P004.19 [SOL] [T1] Add one entropy source in platform
- [x] P004.20 [SOL] [T1] Make a seed from mission and attempt
- [x] P004.21 [SOL] [T1] Prove different attempts get different seeds
- [x] P004.22 [SOL] [T1] Count attempts for each mission
- [x] P004.23 [ASTRA] [T1] Use the new seed in the app
- [x] P004.24 [ASTRA] [T1] Refuse other randomness sources in the app
- [x] P004.26 [SOL] [T1] Verify the order of two events emitted in one tick
- [x] P004.25 [SOL] [T2] Phase gate: confirm phase 4 is complete

### P004.01  Document the fixed order of one tick   [SOL] [T5]
Goal:   The determinism document lists the steps of one tick in the order the code runs them.
Read:   src/core/sim.ts, docs/ARCHITECTURE.md
Change: docs/DETERMINISM.md
Do:     1. Read only the step function in src/core/sim.ts. 2. Create docs/DETERMINISM.md with a numbered list of the calls in that exact order. 3. Note that a world in choosing state only applies the card and does nothing else. 4. Say that reordering any call changes replays and needs a re-recorded golden file.
Check:  LOOK: open docs/DETERMINISM.md; a numbered step order starting with moving the soldier is visible.
Expect: The list matches the calls in step, top to bottom.
If stuck: Include the small timer and health lines between the move and the firing.

### P004.02  Snapshot event types for sixty ticks   [SOL] [T1]
Goal:   A test fails when the order of events in the first sixty ticks of mission 1 changes.
Read:   src/core/sim.ts, test/core.test.ts
Change: test/app/order.test.ts
Do:     1. Write the test "order: mission 1 event types for sixty ticks" with seed 7 and a still input. 2. After each step, record the tick number and event types when any exist. 3. Compare with a literal list in the test, filled from one real run. 4. Assert the list is not empty, so a silent world cannot pass.
Check:  npm run test:one -- "order: mission 1 event"
Expect: 1 pass, 0 fail
If stuck: The events list is replaced every tick, so copy the types at once.

### P004.03  Check that a waiting card freezes time   [SOL] [T1]
Goal:   A test proves that while cards are shown the tick count and random state do not move.
Read:   src/core/sim.ts, test/core.test.ts
Change: test/app/order.test.ts
Do:     1. Write the test "order: choosing freezes tick and random state" on mission 3. 2. Set xp to joshNeed(1) and step once to open the cards. 3. Step thirty times with pick minus one and compare tick and rng.s. 4. Then pick card 0 and confirm the status returns to playing.
Check:  npm run test:one -- "order: choosing freezes"
Expect: 1 pass, 0 fail
If stuck: The pick step itself does not advance the tick, so compare after one more step.

### P004.04  Forbid Math.hypot under core   [ASTRA] [T1]
Goal:   The constitution check reports Math.hypot in any core file.
Read:   tools/constitution-check.ts, test/app/constitution.test.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: core has no hypot" with a core path and a test path. 2. Add a core-only rule for Math.hypot. 3. Run the checker over src and confirm it still says constitution OK. 4. Leave the test files free to use hypot.
Check:  npm run test:one -- "constitution: core has no hypot"
Expect: 1 pass, 0 fail
If stuck: The geometry file names hypot in a comment, which the comment stripping must ignore.

### P004.05  Forbid Date.now under core   [ASTRA] [T1]
Goal:   The constitution check reports every clock reading through Date in a core file.
Read:   tools/constitution-check.ts, test/app/constitution.test.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: core has no Date.now" including new Date and a bare Date.now. 2. Confirm the existing Date rule catches both and name it clearly. 3. Add a case showing a variable named candidate or updateAt passes. 4. Change no other rule.
Check:  npm run test:one -- "constitution: core has no Date.now"
Expect: 1 pass, 0 fail
If stuck: Match Date as a whole word with a capital D, otherwise ordinary names are flagged.

### P004.06  Forbid performance.now under core   [ASTRA] [T1]
Goal:   The constitution check reports performance.now in any core file.
Read:   tools/constitution-check.ts, test/app/constitution.test.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: core has no performance" with a core path and a web path. 2. Add a core-only rule for any use of the performance object. 3. Run the checker over src and confirm it passes. 4. Note the three clock rules in one comment line in the script.
Check:  npm run test:one -- "constitution: core has no performance"
Expect: 1 pass, 0 fail
If stuck: The app loop uses performance.now properly, so the rule must stay limited to core.

### P004.07  List the forbidden calls in the document   [SOL] [T5]
Goal:   The determinism document names every call the core may not use and the safe replacement.
Read:   docs/DETERMINISM.md, tools/constitution-check.ts
Change: docs/DETERMINISM.md
Do:     1. Add a Forbidden in core section with Math.random, Math.hypot, Date and performance. 2. Give the replacement for each: rnd, Math.sqrt and the tick count. 3. Say that npm run check enforces the list. 4. Say that sorting must always have a tie breaker such as the id.
Check:  LOOK: open docs/DETERMINISM.md; a Forbidden in core section names four calls.
Expect: Four forbidden calls, each with a replacement.
If stuck: Do not list calls that the checker does not actually enforce.

### P004.08  Write a failing fingerprint test for saathi   [ASTRA] [T1]
Goal:   Two worlds that differ only in saathi count give different fingerprints.
Read:   src/core/run.ts, test/core.test.ts
Change: test/app/fingerprint.test.ts, src/core/run.ts
Do:     1. Write the test "fingerprint: counts saathi" using two equal worlds, one with an added saathi. 2. Run it and see it fail. 3. Add w.saathi.length to the end of the fingerprint list. 4. Do not run or re-record golden yet; the next two pockets finish the change.
Check:  npm run test:one -- "fingerprint: counts saathi"
Expect: 1 pass, 0 fail
If stuck: Build the worlds with createWorld and the same seed, so nothing else differs.

### P004.09  Add enemy count to the fingerprint   [ASTRA] [T1]
Goal:   Two worlds that differ only in the number of live enemies give different fingerprints.
Read:   src/core/run.ts, test/app/fingerprint.test.ts
Change: src/core/run.ts, test/app/fingerprint.test.ts
Do:     1. Write the test "fingerprint: counts enemies" by removing one enemy from one world. 2. Add w.enemies.length after the saathi count. 3. Keep the order of the older fields unchanged. 4. Do not re-record golden yet.
Check:  npm run test:one -- "fingerprint: counts enemies"
Expect: 1 pass, 0 fail
If stuck: Use mission 3, which has placed enemies from the start, so there is one to remove.

### P004.10  Re-record the golden file once   [ASTRA] [T3]
Goal:   The golden file holds the new fingerprints and the golden replay passes.
Read:   docs/TESTING.md, tools/export.ts
Change: test/golden.json, src/core/run.ts
Do:     1. Run npm run sim -- all 10 and check no mission wins fewer than 3. 2. Run node tools/export.ts to write test/golden.json. 3. Run the golden test and compare that only the two new fields were added. 4. Commit with the words golden re-recorded: fingerprint now counts saathi and enemies.
Check:  npm run test:golden
Expect: 1 pass, 0 fail
If stuck: If any older field changed, rules changed by accident; stop and report instead of recording.

### P004.11  Prove filtering keeps insertion order   [SOL] [T1]
Goal:   A test shows that removing dead items leaves the rest in the order they were added.
Read:   src/core/sim.ts
Change: test/app/order.test.ts
Do:     1. Write the test "order: filter keeps insertion order" on a small world of five enemies. 2. Give the second and fourth zero hp, then step once. 3. Assert the ids of the three originals are still in rising order. 4. Place enemies far from the soldier so none dies in that step.
Check:  npm run test:one -- "order: filter keeps"
Expect: 1 pass, 0 fail
If stuck: Waves may add enemies during the step, so compare only the original three ids.

### P004.12  Keep enemy ids rising through a run   [SOL] [T1]
Goal:   After a long run the live enemies are still listed in the order they were created.
Read:   src/core/run.ts, test/core.test.ts
Change: test/app/order.test.ts
Do:     1. Write the test "order: live enemies keep rising ids" using missions 1 and 8. 2. Step with botInput and check the ids every thirty ticks. 3. Stop at 60 seconds or when the run ends. 4. Assert at least one check saw two or more enemies.
Check:  npm run test:one -- "order: live enemies"
Expect: 1 pass, 0 fail
If stuck: botInput lives in src/core/bot.ts and also returns the card choice.

### P004.13  Check the target sort has a tie breaker   [ASTRA] [T1]
Goal:   The only sort in the core orders equal targets by id, and a test keeps it that way.
Read:   src/core/combat.ts, docs/DETERMINISM.md
Change: test/app/order.test.ts
Do:     1. Write the test "order: every core sort has a tie breaker" reading the core source files. 2. Find each call to sort and require a second comparison joined by two bars. 3. Confirm the combat sort by hp then id passes. 4. Fail with the file and line of any sort that lacks it.
Check:  npm run test:one -- "order: every core sort"
Expect: 1 pass, 0 fail
If stuck: Include the data folder, and require at least one sort found so the test cannot pass empty.

### P004.14  Throw on a card index out of range   [SOL] [T1]
Goal:   Picking a card that does not exist stops with a clear error instead of guessing.
Read:   src/core/sim.ts, test/core.test.ts
Change: test/app/pick.test.ts
Do:     1. Write the test "pick: index out of range throws" with cards open. 2. Step with pick 9 and assert an error mentioning choice. 3. Assert the world is still in choosing state afterwards. 4. Change no core code if it already behaves so.
Check:  npm run test:one -- "pick: index out of range"
Expect: 1 pass, 0 fail
If stuck: Open the cards first by setting xp to joshNeed(1) and stepping once.

### P004.15  Cover the other bad card picks   [SOL] [T1]
Goal:   No card is applied for a negative pick, and a fractional pick throws.
Read:   src/core/sim.ts, test/app/pick.test.ts
Change: test/app/pick.test.ts
Do:     1. Write the test "pick: negative waits and fraction throws". 2. Step with pick minus one and assert the cards are unchanged. 3. Step with pick 0.5 and assert it throws. 4. Confirm the soldier level did not change in either case.
Check:  npm run test:one -- "pick: negative waits"
Expect: 1 pass, 0 fail
If stuck: Level up happens when cards open, so read the level after opening them, not before.

### P004.16  Write the number rules   [SOL] [T5]
Goal:   The determinism document explains which arithmetic is exact and which is only trusted on one engine.
Read:   docs/DETERMINISM.md, src/core/geom.ts, src/core/rng.ts
Change: docs/DETERMINISM.md
Do:     1. Add a Numbers section: add, subtract, multiply, divide and square root are exact. 2. Say that sin, cos and atan2 may differ between engines, though golden uses one. 3. Say that time advances by whole ticks and the random state is a 32 bit integer. 4. Advise comparing replays only on the same engine version.
Check:  LOOK: open docs/DETERMINISM.md; a Numbers section names sin, cos and atan2 as risks.
Expect: The section separates exact operations from engine-dependent ones.
If stuck: Do not promise identical results on every device for the angle functions.

### P004.17  Run each early mission twice and compare   [ASTRA] [T1]
Goal:   Missions 1 to 10 give equal fingerprints on two runs in one process.
Read:   test/golden.test.ts, src/core/run.ts
Change: test/slow/repeat.test.ts
Do:     1. Write the test "repeat: every mission repeats itself" in test/slow/repeat.test.ts over missions 1 to 10. 2. Run each twice with seed 2024 and compare fingerprints. 3. Name the mission id in the failure message. 4. Leave test/golden.test.ts unchanged.
Check:  npm run test:one -- "repeat: every mission repeats"
Expect: 1 pass, 0 fail
If stuck: A difference means some state lives outside the world; find it rather than loosening the test.

### P004.18  Extend the repeat test to every mission   [ASTRA] [T1]
Goal:   All twenty missions and Endless repeat exactly within one process.
Read:   test/slow/repeat.test.ts, src/core/data/missions.ts, docs/DETERMINISM.md
Change: test/slow/repeat.test.ts, docs/DETERMINISM.md
Do:     1. Extend the test "repeat: every mission repeats itself" to MISSIONS and ENDLESS. 2. Run them in one order, then repeat in reverse order. 3. Compare each pair by mission id. 4. Add one line in the document saying this test proves repeatability.
Check:  npm run test:one -- "repeat: every mission repeats"
Expect: 1 pass, 0 fail
If stuck: Endless may run to the time limit, so this check can take a minute; that is expected.

### P004.19  Add one entropy source in platform   [SOL] [T1]
Goal:   A platform function returns an unsigned 32 bit salt from a fill function that defaults to the device generator.
Read:   docs/ARCHITECTURE.md
Change: src/platform/entropy.ts, test/app/entropy.test.ts
Do:     1. Write the test "entropy: returns a 32 bit number" with a fake fill, and one call with no argument. 2. Export installSalt(fill) returning one unsigned 32 bit integer. 3. Default fill to crypto.getRandomValues. 4. Do not use Date or Math.random anywhere in the file.
Check:  npm run test:one -- "entropy: returns"
Expect: 1 pass, 0 fail
If stuck: Call getRandomValues on crypto itself; passing it around unbound throws in browsers.

### P004.20  Make a seed from mission and attempt   [SOL] [T1]
Goal:   A pure function turns mission id, attempt number and salt into a seed.
Read:   src/core/rng.ts
Change: src/app/seed.ts, test/app/seed.test.ts
Do:     1. Write the test "seed: same inputs give the same seed". 2. Export seedFor(mission, attempt, salt) returning an unsigned 32 bit integer. 3. Mix the three numbers with Math.imul and shifts. 4. Read no clock and no device value.
Check:  npm run test:one -- "seed: same inputs"
Expect: 1 pass, 0 fail
If stuck: Finish with an unsigned shift by zero, or the result can be negative.

### P004.21  Prove different attempts get different seeds   [SOL] [T1]
Goal:   Retries and missions never share a seed within ordinary play.
Read:   src/app/seed.ts, test/app/seed.test.ts
Change: test/app/seed.test.ts, src/app/seed.ts
Do:     1. Write the test "seed: attempts and missions differ" over missions 0 to 20 and 500 attempts. 2. Collect every seed in a set and assert no two are equal. 3. Check that changing only the salt changes the seed. 4. Strengthen the mixing only if the test finds a repeat.
Check:  npm run test:one -- "seed: attempts and missions"
Expect: 1 pass, 0 fail
If stuck: Simple addition of the inputs collides quickly, so multiply each by a different odd constant.

### P004.22  Count attempts for each mission   [SOL] [T1]
Goal:   A pure function raises the attempt number of one mission and leaves the others alone.
Read:   src/app/seed.ts, test/app/seed.test.ts
Change: src/app/seed.ts, test/app/seed.test.ts
Do:     1. Write the test "seed: attempt count rises per mission" starting from an empty record. 2. Export nextAttempt(counts, mission) returning the new record and the attempt number. 3. Return a new record and never change the one passed in. 4. Start every mission at attempt 1.
Check:  npm run test:one -- "seed: attempt count"
Expect: 1 pass, 0 fail
If stuck: Spread the old record into a new object, or the test on the original will fail.

### P004.23  Use the new seed in the app   [ASTRA] [T1]
Goal:   Starting a mission in the app builds its seed from mission, attempt and salt, with no clock.
Read:   src/web/main.ts, src/app/seed.ts, src/platform/entropy.ts
Change: src/web/main.ts, src/app/seed.ts, test/app/seed.test.ts
Do:     1. Write the test "seed: the app starts with a new seed": startSeed differs per attempt, and main.ts has startSeed and no Date.now. 2. Add startSeed(counts, mission, salt) to seed.ts, returning the new counts and seed. 3. In main.ts take installSalt once, and use startSeed in start in place of Date.now. 4. Run npm run typecheck as well; it must exit 0.
Check:  npm run test:one -- "seed: the app starts"
Expect: 1 pass, 0 fail
If stuck: Leave the frame timer that uses performance.now alone; it does not feed the seed.

### P004.24  Refuse other randomness sources in the app   [ASTRA] [T1]
Goal:   The check reports device randomness or clock seeds outside the one entropy file.
Read:   tools/constitution-check.ts, test/app/constitution.test.ts, src/web/main.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts, docs/DETERMINISM.md
Do:     1. Write the test "constitution: one entropy source" with an app path and the platform path. 2. Report crypto.getRandomValues anywhere under src except src/platform/entropy.ts. 3. Report Date.now in src/app and src/web. 4. Add a Seeds paragraph to the document saying how a seed is made.
Check:  npm run test:one -- "constitution: one entropy"
Expect: 1 pass, 0 fail
If stuck: The sound file uses Math.random for noise, which is allowed because it never reaches the rules.

### P004.25  Phase gate: confirm phase 4 is complete   [SOL] [T2]
Goal:   Every success line in the phase 4 spec points at code or a test, and tasks.md says Converged.
Read:   specs/P004/spec.md, specs/P004/tasks.md, docs/TESTING.md
Change: specs/P004/tasks.md
Do:     1. Walk the success list in spec.md and point at the code or test that meets each line. 2. Append each piece of missing work as a new line at the end of tasks.md, never editing earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Which may print nothing after commits, so also pass it the files this phase changed, taken from the git log.

### P004.26  Verify the order of two events emitted in one tick   [SOL] [T1]
Goal:   Catch a swap between script and level-up notifications, which the single event in P004.02 cannot detect.
Read:   src/core/sim.ts, test/app/order.test.ts
Change: test/app/order.test.ts
Do:     Step mission 1 with the existing seed and still input. Reach the first level threshold just before the radio call at tick 30. Check both events in their observed order without sorting.
Check:  npm run test:one -- "order: same tick"
Expect: 1 pass, 0 fail
If stuck: Check that the level-up condition was set after the 29th step, before the 30th.

## Phase evidence

- `test/slow/repeat.test.ts` matched all 20 story missions and Endless with seed 2024 when rerun in reverse order. The reference run now also records companion and enemy counts. All eight previous fields per mission match the prior fixture exactly.
- The ten-seed pilot check repeated the existing 178 wins across 200 campaign runs. Mission 20 had the lowest win count at three. The export ran in an isolated checkout. Only the two appended counts in each story replay entered the repository.
- `test/app/order.test.ts` covers the original event snapshot and the added same-tick pair, freeze on choice, stable filtering, increasing live IDs and the explicit target tie breaker. A fixture without the secondary comparison failed at the combat sort.
- `npm run check` and `test/app/constitution.test.ts` guard the simulation against clocks and device randomness. `test/app/seed.test.ts` checks 10,500 distinct mission and attempt combinations. `src/web/main.ts` uses one salt per page session. Counts remain in memory.
