Converged 2026-12-22

# P008 Crowd speed: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P008.01 [SOL] [T5] Record whether speed work runs at all
- [x] P008.02 [SOL] [T5] Record the starting numbers (skipped by P007.24)
- [x] P008.03 [ASTRA] [T5] Add a fast fingerprint guard test (skipped by P007.24)
- [x] P008.04 [ASTRA] [T5] Add a uniform grid module (skipped by P007.24)
- [x] P008.05 [ASTRA] [T5] Pin down crowd separation before changing it (skipped by P007.24)
- [x] P008.06 [ASTRA] [T5] Use the grid for enemy separation (skipped by P007.24)
- [x] P008.07 [ASTRA] [T5] Measure the separation grid (skipped by P007.24)
- [x] P008.08 [ASTRA] [T5] Use the grid for shot hits (skipped by P007.24)
- [x] P008.09 [ASTRA] [T5] Check all missions after the grid changes (skipped by P007.24)
- [x] P008.10 [ASTRA] [T5] Measure the shot hit grid (skipped by P007.24)
- [x] P008.11 [ASTRA] [T5] Add an in-place compaction helper (skipped by P007.24)
- [x] P008.12 [ASTRA] [T5] Compact shots and blasts in place (skipped by P007.24)
- [x] P008.13 [ASTRA] [T5] Measure shot and blast compaction (skipped by P007.24)
- [x] P008.14 [ASTRA] [T5] Compact the enemy list in place (skipped by P007.24)
- [x] P008.15 [ASTRA] [T5] Measure enemy list compaction (skipped by P007.24)
- [x] P008.16 [ASTRA] [T5] Reuse one list for range searches (skipped by P007.24)
- [x] P008.17 [ASTRA] [T5] Stop making throwaway points in hot loops (skipped by P007.24)
- [x] P008.18 [ASTRA] [T5] Measure the reused points and lists (skipped by P007.24)
- [x] P008.19 [ASTRA] [T5] Cache obstacle lists once per mission (skipped by P007.24)
- [x] P008.20 [ASTRA] [T5] Use the obstacle cache in hot loops (skipped by P007.24)
- [x] P008.21 [ASTRA] [T5] Measure the obstacle cache (skipped by P007.24)
- [x] P008.22 [ASTRA] [T5] Skip hit tests for shots far from everyone (skipped by P007.24)
- [x] P008.23 [ASTRA] [T5] Measure the shot early-out (skipped by P007.24)
- [x] P008.24 [ASTRA] [T5] Run the golden check and write the result (skipped by P007.24)
- [x] P008.25 [SOL] [T2] Phase gate: converge phase 8

### P008.01  Record whether speed work runs at all   [SOL] [T5]
Goal:   docs/PERFORMANCE.md has a phase 8 section saying whether the speed pockets run or are skipped.
Read:   docs/DECISIONS.md, docs/PERFORMANCE.md
Change: docs/PERFORMANCE.md
Do:     1. Read the PHASE8 line in docs/DECISIONS.md. 2. Add a Phase 8 section to docs/PERFORMANCE.md that copies that line. 3. If it says not needed, write "not needed" with the stress p99 and say later pockets only tick. 4. Change no code in this pocket.
Check:  LOOK: open docs/PERFORMANCE.md and see a Phase 8 heading with the PHASE8 line under it.
Expect: the Phase 8 section shows needed or not needed with a number.
If stuck: Do not overrule the written decision; if it looks wrong, report it and stop.

### P008.02  Record the starting numbers   [SOL] [T5]
Goal:   When phase 8 runs, docs/PERFORMANCE.md has a before row for all six bench cases.
Read:   docs/PERFORMANCE.md
Change: docs/PERFORMANCE.md
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Run node tools/bench-all.ts three times with other programs closed. 3. Write a table with mean and middle p99 for each case, labelled before. 4. Add a column for kept or reverted.
Check:  LOOK: open docs/PERFORMANCE.md; it says PHASE8: not needed, or a before row has mean and p99 for six cases.
Expect: The skip line, or a filled before row.
If stuck: Use the same machine for every later row, or the comparison is worthless.

### P008.03  Add a fast fingerprint guard test   [ASTRA] [T5]
Goal:   One quick test proves missions 1 and 20 still play exactly as the golden file says.
Read:   docs/PERFORMANCE.md, test/golden.test.ts, src/core/run.ts
Change: test/app/speed.test.ts
Do:     1. Unless docs/PERFORMANCE.md says PHASE8: not needed (then change nothing), write the test "speed: missions 1 and 20 match golden". 2. Run missions 1 and 20 on seed 1999 with runMission, as the golden test does. 3. Compare each fingerprint with its entry in test/golden.json.
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, git diff shows nothing under src or test; else npm run test:one -- "speed: missions 1 and 20 match golden" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: The golden file holds missions 1 to 20 only, keyed by number as text.

### P008.04  Add a uniform grid module   [ASTRA] [T5]
Goal:   A small grid files items by position and returns nearby indexes in rising order.
Read:   docs/PERFORMANCE.md, src/core/foes.ts
Change: src/core/grid.ts, test/app/speed.test.ts
Do:     1. Unless docs/PERFORMANCE.md says PHASE8: not needed (then change nothing), write the test "speed: grid returns near items in order". 2. Add pure functions gridBuild and gridNear using a cell of 96 pixels. 3. Return indexes sorted rising, and test a point on a cell edge.
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, git diff shows nothing under src or test; else npm run test:one -- "speed: grid returns near items in order" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: Negative positions need Math.floor, not truncation.

### P008.05  Pin down crowd separation before changing it   [ASTRA] [T5]
Goal:   A test compares separate with a plain all-pairs copy on a crowd of 220 enemies.
Read:   docs/PERFORMANCE.md, src/core/foes.ts
Change: src/core/foes.ts, test/app/speed.test.ts
Do:     1. Unless docs/PERFORMANCE.md says PHASE8: not needed (then change nothing), write the test "speed: separation equals all pairs". 2. Export the separate function from foes without changing its body. 3. Keep the plain all-pairs version inside the test and require exactly equal positions.
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, git diff shows nothing under src or test; else npm run test:one -- "speed: separation equals all pairs" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: Use a seeded crowd, packed tightly enough that many pairs push each other.

### P008.06  Use the grid for enemy separation   [ASTRA] [T5]
Goal:   Enemy separation uses the grid and gives exactly the same positions as before.
Read:   docs/PERFORMANCE.md, src/core/foes.ts, src/core/grid.ts
Change: src/core/foes.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Build the grid once in separate, then visit only later indexes near each enemy, in rising order. 3. Search a margin of two cells so enemies pushed during the pass are still found. 4. Run test "speed: missions 1 and 20 match golden" too; it must pass.
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, git diff shows nothing under src or test; else npm run test:one -- "speed: separation equals all pairs" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: Positions change during the pass, so a narrow search silently gives different results.

### P008.07  Measure the separation grid   [ASTRA] [T5]
Goal:   The speed change for enemy separation is kept with its numbers, or removed because it gained under 10 percent.
Read:   docs/PERFORMANCE.md
Change: docs/PERFORMANCE.md, src/core/foes.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Run node tools/bench-all.ts three times and take the middle stress p99 and mean. 3. Keep the change if p99 or mean is 10 percent below the last kept row; write the row marked kept. 4. Otherwise restore src/core/foes.ts from the commit before the change, and mark the row reverted.
Check:  LOOK: open docs/PERFORMANCE.md; it says PHASE8: not needed, or a separation grid row has p99, mean and kept or reverted.
Expect: The skip line, or the new row; if reverted, git diff against the earlier commit is empty for the source.
If stuck: Only the stress case and Endless show a real difference here.

### P008.08  Use the grid for shot hits   [ASTRA] [T5]
Goal:   Each of our shots tests only nearby enemies and hits the same ones in the same order.
Read:   docs/PERFORMANCE.md, src/core/combat.ts, src/core/grid.ts
Change: src/core/combat.ts, test/app/speed.test.ts
Do:     1. Unless docs/PERFORMANCE.md says PHASE8: not needed (then change nothing), write test "speed: shot hits are unchanged". 2. First record in that test the result of a seeded 300 shot crowd; then build one enemy grid in updateShots. 3. Loop over rising indexes near each shot, including the largest enemy radius in the search distance.
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, git diff shows nothing under src or test; else npm run test:one -- "speed: shot hits are unchanged" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: Pierce stops at the first hits in list order, so the order of candidates matters.

### P008.09  Check all missions after the grid changes   [ASTRA] [T5]
Goal:   All missions still match the golden file with the grid in place.
Read:   docs/PERFORMANCE.md, src/core/grid.ts
Change: src/core/grid.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Add one comment line in src/core/grid.ts stating the rising-order rule. 3. Run npm run test:golden once. 4. If any mission differs, find the change that caused it and revert that one.
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, stop there; else npm run test:golden shows 0 fail.
Expect: The skip line, or 1 pass, 0 fail.
If stuck: Never re-record the golden file in this phase; a difference is a bug.

### P008.10  Measure the shot hit grid   [ASTRA] [T5]
Goal:   The speed change for shot hits is kept with its numbers, or removed because it gained under 10 percent.
Read:   docs/PERFORMANCE.md
Change: docs/PERFORMANCE.md, src/core/combat.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Run node tools/bench-all.ts three times and take the middle stress p99 and mean. 3. Keep the change if p99 or mean is 10 percent below the last kept row; write the row marked kept. 4. Otherwise restore src/core/combat.ts from the commit before the change, and mark the row reverted.
Check:  LOOK: open docs/PERFORMANCE.md; it says PHASE8: not needed, or a shot grid row has p99, mean and kept or reverted.
Expect: The skip line, or the new row; if reverted, git diff against the earlier commit is empty for the source.
If stuck: With few enemies the grid can cost more than it saves.

### P008.11  Add an in-place compaction helper   [ASTRA] [T5]
Goal:   One function removes dead items from a list without making a new list.
Read:   docs/PERFORMANCE.md, src/core/combat.ts
Change: src/core/compact.ts, test/app/speed.test.ts
Do:     1. Unless docs/PERFORMANCE.md says PHASE8: not needed (then change nothing), write the test "speed: compact keeps order". 2. Add compact that moves kept items forward and then shortens the list length. 3. Test order, an empty list and a list where nothing is kept.
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, git diff shows nothing under src or test; else npm run test:one -- "speed: compact keeps order" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: It must keep the original order, because rules depend on it.

### P008.12  Compact shots and blasts in place   [ASTRA] [T5]
Goal:   Dead shots and blasts are removed without building new lists each tick.
Read:   docs/PERFORMANCE.md, src/core/combat.ts, src/core/compact.ts
Change: src/core/combat.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Replace the shots filter in updateShots with compact. 3. Replace the blasts filter in updateBlasts with compact. 4. Run test "speed: missions 1 and 20 match golden".
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, stop; else updateShots and updateBlasts call compact and npm run test:one -- "speed: missions 1 and 20 match golden" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: Check that nothing keeps a reference to the old list across the call.

### P008.13  Measure shot and blast compaction   [ASTRA] [T5]
Goal:   The speed change for shot and blast lists is kept with its numbers, or removed because it gained under 10 percent.
Read:   docs/PERFORMANCE.md
Change: docs/PERFORMANCE.md, src/core/combat.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Run node tools/bench-all.ts three times and take the middle stress p99 and mean. 3. Keep the change if p99 or mean is 10 percent below the last kept row; write the row marked kept. 4. Otherwise restore src/core/combat.ts from the commit before the change, and mark the row reverted.
Check:  LOOK: open docs/PERFORMANCE.md; it says PHASE8: not needed, or a compaction row has p99, mean and kept or reverted.
Expect: The skip line, or the new row; if reverted, git diff against the earlier commit is empty for the source.
If stuck: Allocation gains may show in the highest time more than in the mean, so write both.

### P008.14  Compact the enemy list in place   [ASTRA] [T5]
Goal:   Dead enemies are removed without a new list in both places that do it.
Read:   docs/PERFORMANCE.md, src/core/foes.ts, src/core/sim.ts
Change: src/core/foes.ts, src/core/sim.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Replace the enemy filter at the end of updateEnemies with compact. 3. Replace the enemy filter in step with compact. 4. Run test "speed: missions 1 and 20 match golden".
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, stop; else foes.ts and sim.ts compact w.enemies and npm run test:one -- "speed: missions 1 and 20 match golden" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: The boss summons enemies during the loop, so compact only after the loop ends.

### P008.15  Measure enemy list compaction   [ASTRA] [T5]
Goal:   The speed change for the enemy list is kept with its numbers, or removed because it gained under 10 percent.
Read:   docs/PERFORMANCE.md
Change: docs/PERFORMANCE.md, src/core/foes.ts, src/core/sim.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Run node tools/bench-all.ts three times and take the middle stress p99 and mean. 3. Keep the change if p99 or mean is 10 percent below the last kept row; write the row marked kept. 4. Otherwise restore src/core/foes.ts and src/core/sim.ts from the commit before the change, and mark the row reverted.
Check:  LOOK: open docs/PERFORMANCE.md; it says PHASE8: not needed, or a enemy compaction row has p99, mean and kept or reverted.
Expect: The skip line, or the new row; if reverted, git diff against the earlier commit is empty for the source.
If stuck: Revert both files together so the two removals never disagree.

### P008.16  Reuse one list for range searches   [ASTRA] [T5]
Goal:   Weapon range searches fill one reused list instead of filtering a new one.
Read:   docs/PERFORMANCE.md, src/core/combat.ts
Change: src/core/combat.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Give inRange one scratch list that it clears and refills. 3. Confirm no caller keeps that list after calling inRange again. 4. Run test "speed: missions 1 and 20 match golden".
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, stop; else inRange refills one list and npm run test:one -- "speed: missions 1 and 20 match golden" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: toughest must copy before sorting, or the scratch list gets reordered under its caller.

### P008.17  Stop making throwaway points in hot loops   [ASTRA] [T5]
Goal:   Walking, diving, saathi following and blade checks no longer create a new point each time.
Read:   docs/PERFORMANCE.md, src/core/foes.ts, src/core/combat.ts
Change: src/core/foes.ts, src/core/combat.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Replace norm calls in walk and updateEnemies with the same arithmetic on two numbers. 3. Replace blade and saathi target points with plain numbers; never share a point stored in events or shots. 4. Run test "speed: missions 1 and 20 match golden".
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, stop; else those paths build no new point and npm run test:one -- "speed: missions 1 and 20 match golden" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: norm returns zero below length 1e-9; copy that and the order of maths exactly.

### P008.18  Measure the reused points and lists   [ASTRA] [T5]
Goal:   The speed change for temporary points and lists is kept with its numbers, or removed because it gained under 10 percent.
Read:   docs/PERFORMANCE.md
Change: docs/PERFORMANCE.md, src/core/foes.ts, src/core/combat.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Run node tools/bench-all.ts three times and take the middle stress p99 and mean. 3. Keep the change if p99 or mean is 10 percent below the last kept row; write the row marked kept. 4. Otherwise restore src/core/foes.ts and src/core/combat.ts from the commit before the change, and mark the row reverted.
Check:  LOOK: open docs/PERFORMANCE.md; it says PHASE8: not needed, or a points and lists row has p99, mean and kept or reverted.
Expect: The skip line, or the new row; if reverted, git diff against the earlier commit is empty for the source.
If stuck: Revert both files to the last kept version, not to the start of the phase.

### P008.19  Cache obstacle lists once per mission   [ASTRA] [T5]
Goal:   A helper returns cover, solid and wire obstacles for a mission, worked out only once.
Read:   docs/PERFORMANCE.md, src/core/foes.ts, src/core/data/enemies.ts
Change: src/core/obstacles.ts, test/app/speed.test.ts
Do:     1. Unless docs/PERFORMANCE.md says PHASE8: not needed (then change nothing), write the test "speed: obstacle cache keeps indexes". 2. Cache cover, solid and wire lists in a WeakMap keyed by the mission record. 3. Store each obstacle with its original index and test that the order is unchanged.
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, git diff shows nothing under src or test; else npm run test:one -- "speed: obstacle cache keeps indexes" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: Shot cover uses the original obstacle index as its memory key.

### P008.20  Use the obstacle cache in hot loops   [ASTRA] [T5]
Goal:   Shot cover, walking and line-of-sight loops read only the obstacles they need.
Read:   docs/PERFORMANCE.md, src/core/obstacles.ts, src/core/combat.ts
Change: src/core/combat.ts, src/core/foes.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Use the cover list in updateShots and covered in foes.ts, keeping the original index for the key. 3. Use the solid and wire lists in walk in their original order. 4. Run test "speed: missions 1 and 20 match golden".
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, stop; else the three loops read the cached lists and npm run test:one -- "speed: missions 1 and 20 match golden" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: Random numbers are drawn during cover checks, so one skipped or reordered obstacle changes everything.

### P008.21  Measure the obstacle cache   [ASTRA] [T5]
Goal:   The speed change for obstacle lists is kept with its numbers, or removed because it gained under 10 percent.
Read:   docs/PERFORMANCE.md
Change: docs/PERFORMANCE.md, src/core/combat.ts, src/core/foes.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Run node tools/bench-all.ts three times and take the middle stress p99 and mean. 3. Keep the change if p99 or mean is 10 percent below the last kept row; write the row marked kept. 4. Otherwise restore src/core/combat.ts and src/core/foes.ts from the commit before the change, and mark the row reverted.
Check:  LOOK: open docs/PERFORMANCE.md; it says PHASE8: not needed, or a obstacle cache row has p99, mean and kept or reverted.
Expect: The skip line, or the new row; if reverted, git diff against the earlier commit is empty for the source.
If stuck: Small maps have few obstacles, so judge by the stress case.

### P008.22  Skip hit tests for shots far from everyone   [ASTRA] [T5]
Goal:   Our shots outside the box around living enemies skip the hit loop.
Read:   docs/PERFORMANCE.md, src/core/combat.ts, test/app/speed.test.ts
Change: src/core/combat.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Work out the bounding box of living enemies once per tick, widened by radius. 3. Skip the enemy loop for our shots outside that box, keep moving them, and run "speed: shot hits are unchanged". 4. Run test "speed: missions 1 and 20 match golden".
Check:  LOOK: open docs/PERFORMANCE.md; if it says PHASE8: not needed, stop; else updateShots has the box test and npm run test:one -- "speed: missions 1 and 20 match golden" passes.
Expect: Nothing changed because the phase is skipped, or 1 pass, 0 fail.
If stuck: Cutting by the screen view would change hits, so the box follows the enemies instead.

### P008.23  Measure the shot early-out   [ASTRA] [T5]
Goal:   The speed change for the shot early-out is kept with its numbers, or removed because it gained under 10 percent.
Read:   docs/PERFORMANCE.md
Change: docs/PERFORMANCE.md, src/core/combat.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Run node tools/bench-all.ts three times and take the middle stress p99 and mean. 3. Keep the change if p99 or mean is 10 percent below the last kept row; write the row marked kept. 4. Otherwise restore src/core/combat.ts from the commit before the change, and mark the row reverted.
Check:  LOOK: open docs/PERFORMANCE.md; it says PHASE8: not needed, or a shot early-out row has p99, mean and kept or reverted.
Expect: The skip line, or the new row; if reverted, git diff against the earlier commit is empty for the source.
If stuck: In a ring of enemies around the soldier the box covers everything and gains nothing.

### P008.24  Run the golden check and write the result   [ASTRA] [T5]
Goal:   All missions match the golden file and the final numbers are written beside the starting ones.
Read:   docs/PERFORMANCE.md, src/core/sim.ts
Change: docs/PERFORMANCE.md, src/core/sim.ts
Do:     1. If docs/PERFORMANCE.md says PHASE8: not needed, change nothing and report that. 2. Run node tools/bench-all.ts and add an after row for every case. 3. List each change as kept or reverted, and name any case still OVER. 4. Add one comment above step in src/core/sim.ts pointing to docs/PERFORMANCE.md, then run npm run test:golden.
Check:  LOOK: open docs/PERFORMANCE.md; it says PHASE8: not needed, or has six after rows and npm run test:golden shows 0 fail.
Expect: The skip line, or after rows for all six cases and 1 pass, 0 fail.
If stuck: If a case is still OVER, report it and do not invent new speed changes.

### P008.25  Phase gate: converge phase 8   [SOL] [T2]
Goal:   Every success line of this phase points at real code or a test, and the phase file is marked Converged.
Read:   specs/P008/spec.md, specs/P008/tasks.md, docs/TESTING.md
Change: specs/P008/tasks.md
Do:     1. Walk the success list in spec.md and point at the code or test for each line. 2. Append any missing work as new lines at the end of tasks.md without editing old lines. 3. Mark the phase Converged with the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not mark it Converged while any success line still has nothing to point at.

## Phase evidence

- The measured decision and the difference between the two runs are recorded in `docs/PERFORMANCE.md`. Stress p99 was 3.848 ms on the decision run and 5.576 ms in the preceding six-case check.
- Each conditional card from P008.02 through P008.24 directed a skip. All 23 are excluded from delivered work. No performance improvement is claimed.
- The source and tests were unchanged from the P007 gate, including the golden record. There are no candidate changes to compare or retain.
