Converged 2026-12-22

# P047 Enemy: Top Wala: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P047.01 [SOL] [T1] Check Top Wala numbers against the design
- [x] P047.02 [SOL] [T1] Test its health when it arrives
- [x] P047.03 [SOL] [T1] Test: it drops a shell on where the soldier
- [x] P047.04 [SOL] [T1] Test: it hurts only inside the circle
- [x] P047.05 [SOL] [T1] Test its third rule
- [x] P047.06 [SOL] [T1] Test what it leaves behind
- [x] P047.07 [SOL] [T1] Test it against rocks and wire
- [x] P047.08 [SOL] [T1] Test the crowd rule
- [x] P047.09 [SOL] [T5] Make it readable without colour
- [x] P047.10 [SOL] [T5] Check its sprite
- [x] P047.11 [SOL] [T1] Add its hit and fall rows
- [x] P047.12 [SOL] [T1] Map its sounds
- [x] P047.13 [SOL] [T1] Write its first-sight line (repaired)
- [x] P047.14 [SOL] [T1] Test its tip on the lose screen
- [x] P047.15 [SOL] [T1] Count it in the save
- [x] P047.16 [SOL] [T1] Check the medals that count it
- [x] P047.17 [SOL] [T1] Test where it appears
- [x] P047.18 [SOL] [T1] Test that the bot avoids it
- [x] P047.19 [ASTRA] [T5] Bench two hundred of them
- [x] P047.20 [SOL] [T1] Test its name is short enough
- [x] P047.21 [SOL] [T1] Check its health table
- [x] P047.22 [SOL] [T1] Run the izzat check
- [x] P047.23 [SOL] [T5] Regenerate its picture
- [x] P047.24 [SOL] [T5] Write the as-built note
- [x] P047.25 [SOL] [T2] Phase gate: Enemy: Top Wala

### P047.01  Check Top Wala numbers against the design   [SOL] [T1]
Goal:   A test proves the Top Wala's numbers in the code equal the design table.
Read:   src/core/data/enemies.ts
Change: test/rules/enemy-top.test.ts
Do:     1. Create test/rules/enemy-top.test.ts and write the test "top: numbers match design". 2. Read design/data.json in the test with JSON.parse (never open it yourself) and compare health, speed, radius, touch, josh and every attack field. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "top: numbers match design"
Expect: 1 pass, 0 fail
If stuck: The attack is a union: compare its kind first, then its own fields.

### P047.02  Test its health when it arrives   [SOL] [T1]
Goal:   A test proves a Top Wala has the right health for the minute it arrives.
Read:   src/core/foes.ts, src/core/data/missions.ts
Change: test/rules/enemy-top.test.ts
Do:     1. Write the test "top: health on arrival". 2. Spawn one at tick 1 and one at minute 2 on mission 10; assert base and base x (1 + growth x 2). 3. Round the same way the code does.
Check:  npm run test:one -- "top: health on arrival"
Expect: 1 pass, 0 fail
If stuck: Tick 0 means "placed on the map" and uses scale.hp instead of growth.

### P047.03  Test: it drops a shell on where the soldier   [SOL] [T1]
Goal:   A test proves the Top Wala drops a shell on where the soldier stands.
Read:   src/core/foes.ts
Change: test/rules/enemy-top.test.ts
Do:     1. Write the test "top: brain one". 2. A blast owned by the enemy appears at the soldier's position with the right fuse and radius. 3. Build the smallest world that shows it: one enemy, the soldier, no waves.
Check:  npm run test:one -- "top: brain one"
Expect: 1 pass, 0 fail
If stuck: Give the soldier huge health so he survives the test.

### P047.04  Test: it hurts only inside the circle   [SOL] [T1]
Goal:   A test proves the Top Wala hurts only inside the circle.
Read:   src/core/foes.ts, src/core/combat.ts
Change: test/rules/enemy-top.test.ts
Do:     1. Write the test "top: brain two". 2. A soldier who left the circle before the fuse ends takes no damage. 3. Keep the world empty of everything else.
Check:  npm run test:one -- "top: brain two"
Expect: 1 pass, 0 fail
If stuck: Read its case in updateEnemies before writing the numbers.

### P047.05  Test its third rule   [SOL] [T1]
Goal:   A test proves the Top Wala keeps its distance unless placed on the map.
Read:   src/core/foes.ts
Change: test/rules/enemy-top.test.ts
Do:     1. Write the test "top: brain three". 2. A wave-spawned one backs away from a soldier at 200 px; a placed one never moves. 3. Use a fixed seed so the result never changes.
Check:  npm run test:one -- "top: brain three"
Expect: 1 pass, 0 fail
If stuck: If the rule depends on the mission, create that mission, not mission 1.

### P047.06  Test what it leaves behind   [SOL] [T1]
Goal:   A test proves a fallen Top Wala drops 6 josh and is counted once.
Read:   src/core/combat.ts
Change: test/rules/enemy-top.test.ts
Do:     1. Write the test "top: falls and is counted". 2. Kill one; assert stats.kills rose by 1, stats.byKind.top by 1, and a josh pick-up of value 6 lies there. 3. On a bridge mission assert the josh went straight to the soldier.
Check:  npm run test:one -- "top: falls and is counted"
Expect: 1 pass, 0 fail
If stuck: Hurting an enemy already at zero health must do nothing.

### P047.07  Test it against rocks and wire   [SOL] [T1]
Goal:   A test proves how the Top Wala deals with obstacles.
Read:   src/core/foes.ts, src/core/data/enemies.ts
Change: test/rules/enemy-top.test.ts
Do:     1. Write the test "top: obstacles". 2. Walk it at a rock: it ends beside the rock, not inside. In wire its speed halves. 3. Assert it never leaves the map.
Check:  npm run test:one -- "top: obstacles"
Expect: 1 pass, 0 fail
If stuck: Push-out uses the sum of both radii.

### P047.08  Test the crowd rule   [SOL] [T1]
Goal:   A test proves Top Walas spread into a crowd instead of stacking.
Read:   src/core/foes.ts
Change: test/rules/enemy-top.test.ts
Do:     1. Write the test "top: crowd". 2. Spawn 20 on a ring of radius 6 px, never two on one point, and run 2 seconds. 3. Assert no two centres are closer than one radius and none was pushed outside the map.
Check:  npm run test:one -- "top: crowd"
Expect: 1 pass, 0 fail
If stuck: Separation moves each of a pair by half the overlap per tick; two enemies on exactly the same point have no direction to part in, so never spawn them so.

### P047.09  Make it readable without colour   [SOL] [T5]
Goal:   A player who cannot tell red from green can still see what the Top Wala is and what it is about to do.
Read:   src/render/draw.ts, design/animations.json
Change: src/render/draw.ts
Do:     1. Find where enemy warning circles are drawn in drawWorld. 2. Give them a solid outline 3 px wide and a fill that grows from the centre as the fuse burns. 3. Change only drawing code in drawEnemy or drawWorld; the rules own the timing.
Check:  LOOK: run node tools/shots.ts frames 28 7, open out/fig/frame_m7_19.jpg; red circles have a solid outline and a growing fill
Expect: Red circles have a solid outline and a growing fill
If stuck: Shape first, colour second: the cue must survive a grey screenshot.

### P047.10  Check its sprite   [SOL] [T5]
Goal:   The Top Wala on screen looks like its description: A short gun barrel with two crew.
Read:   src/render/draw.ts
Change: docs/asbuilt/enemy-top.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_top.png and compare with the description. 3. Write "matches" or the difference in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_top.png; it shows: A short gun barrel with two crew.
Expect: The sprite matches the description.
If stuck: No flag, sign or marking of any people may appear on an enemy.

### P047.11  Add its hit and fall rows   [SOL] [T1]
Goal:   The effects table says what a Top Wala shows when hit and when it falls.
Read:   design/effects.json, docs/IZZAT.md
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: top rows". 2. Add hit: white for 2 frames. Add fall: shrink and fade over 0.25 s. 3. Set blood to true: red spray and a stain.
Check:  npm run test:one -- "effects: top rows"
Expect: 1 pass, 0 fail
If stuck: Drones and bunkers never bleed; our own soldiers never bleed.

### P047.12  Map its sounds   [SOL] [T1]
Goal:   Every sound the Top Wala makes is a row in the sound map.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: top". 2. Add these rows for top to design/sound-map.json: fire = whistle, land = boom, fall = kill_big. 3. Assert each of those 3 rows exists with exactly that sound. 4. Assert every sound named exists in design/sfx.json.
Check:  npm run test:one -- "sound map: top"
Expect: 1 pass, 0 fail
If stuck: Looping sounds need a stop condition in the row.

### P047.13  Write its first-sight line   [SOL] [T1]
Goal:   The first time a player sees a Top Wala, one line tells him how to beat it.
Read:   src/core/data/strings.ts
Change: test/rules/design.test.ts
Do:     1. Write the test "strings: tut.enemy.top has three languages". 2. Check the live foe.top in Hinglish, Hindi and English, 70 characters at most. 3. Base it on: Leave the circle.
Check:  npm run test:one -- "strings: tut.enemy.top"
Expect: 1 pass, 0 fail
If stuck: Strings do not change the rules: no golden test.

### P047.14  Test its tip on the lose screen   [SOL] [T1]
Goal:   A test proves that when the Top Wala did the most damage, the lose screen picks the tip for "shell", the way this enemy hurts.
Read:   src/app/results.ts, src/core/data/strings.ts
Change: test/app/results.test.ts
Do:     1. Write the test "results: top tip". 2. Build a hurtBy record with 40 under shell and 0 under the other four sources. 3. Assert tipKey(hurtBy) from src/app/result-loss.ts is "tip.shell". 4. Assert the string tip.shell has three non-empty languages.
Check:  npm run test:one -- "results: top tip"
Expect: 1 pass, 0 fail
If stuck: Tips are per damage source (touch, bullet, sniper, shell, rock), not per enemy: several enemies share one tip.

### P047.15  Count it in the save   [SOL] [T1]
Goal:   Lifetime kills of the Top Wala are kept in the save for medals.
Read:   src/app/progress.ts, docs/SAVE_FORMAT.md
Change: test/app/progress.test.ts
Do:     1. Write the test "progress: top kills are added to totals". 2. Apply a run result with 7 top kills to a new save. 3. Assert totals.byKind.top is 7 and total kills rose by 7.
Check:  npm run test:one -- "progress: top kills are added"
Expect: 1 pass, 0 fail
If stuck: Totals are added at mission end, win or lose.

### P047.16  Check the medals that count it   [SOL] [T1]
Goal:   A test proves no medal in the table counts the Top Wala, so nobody adds one by accident.
Read:   design/medals.json
Change: test/rules/design.test.ts
Do:     1. Write the test "medals: top medals". 2. Read design/medals.json in the test. 3. Verify the authored medal top_30 for 30 gun crews and 200 coins. 4. Do not write medal logic here: earning medals is built and tested in phase 81.
Check:  npm run test:one -- "medals: top medals"
Expect: 1 pass, 0 fail
If stuck: This pocket checks the table only; the counting code comes later.

### P047.17  Test where it appears   [SOL] [T1]
Goal:   A test proves the Top Wala appears in missions 7, 10, 11, 13, 17, 18, 20 and no others.
Read:   src/core/data/missions.ts
Change: test/rules/enemy-top.test.ts
Do:     1. Write the test "top: appears in the right missions". 2. Collect mission ids whose waves or placed lists name it. 3. Assert the list equals [7, 10, 11, 13, 17, 18, 20].
Check:  npm run test:one -- "top: appears in the right missions"
Expect: 1 pass, 0 fail
If stuck: Endless Mode is mission 21 and is checked separately.

### P047.18  Test that the bot avoids it   [SOL] [T1]
Goal:   The test player reacts to the Top Wala the way a careful person would.
Read:   src/core/bot.ts
Change: test/rules/enemy-top.test.ts
Do:     1. Write the test "top: the bot reacts". 2. Standing in its warning circle, botMove points out of the circle. 3. Assert only the direction, not the exact numbers.
Check:  npm run test:one -- "top: the bot reacts"
Expect: 1 pass, 0 fail
If stuck: The bot is a test tool; do not make it smarter here.

### P047.19  Bench two hundred of them   [ASTRA] [T5]
Goal:   Two hundred Top Walas at once keep the rules under the time budget.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 1 60 --only top --count 200 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report.
Check:  LOOK: open docs/BASELINE.md; the Top Wala row shows most alive 200 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 200 alive, under 4 ms.
If stuck: The tool prints "most alive": if it is lower than asked, the run was too short to fill the map.

### P047.20  Test its name is short enough   [SOL] [T1]
Goal:   The name of the Top Wala is short enough for the first-sight panel in all three languages.
Read:   src/core/data/strings.ts
Change: test/rules/enemy-top.test.ts
Do:     1. Write the test "top: name is short". 2. Read STRINGS for the key enemy.top. 3. Assert each of the three entries is 16 characters or fewer; shorten the string if one is not.
Check:  npm run test:one -- "top: name is short"
Expect: 1 pass, 0 fail
If stuck: Count characters with the spread operator so Hindi marks are counted properly.

### P047.21  Check its health table   [SOL] [T1]
Goal:   A test proves the health of the Top Wala by minute equals the hpTable in design/data.json.
Read:   src/core/foes.ts
Change: test/rules/enemy-top.test.ts
Do:     1. Write the test "top: health table". 2. For missions 7 and 20, minutes 0 to 6, compute the health the code would give. 3. Assert each equals the hpTable in design/data.json.
Check:  npm run test:one -- "top: health table"
Expect: 1 pass, 0 fail
If stuck: Use Math.round exactly as spawn() does.

### P047.22  Run the izzat check   [SOL] [T1]
Goal:   Nothing about the Top Wala breaks the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: top is clean". 2. Check every string with top in its key against docs/DENY_WORDS.txt. 3. Assert its colours in draw.ts come only from the enemy colours in PAL.
Check:  npm run test:one -- "izzat: top is clean"
Expect: 1 pass, 0 fail
If stuck: The enemy is "dushman": no country, faith or community.

### P047.23  Regenerate its picture   [SOL] [T5]
Goal:   The rebuilt sprite of the Top Wala is sharp and centred, and the as-built note says so with a date.
Read:   tools/shots.ts
Change: docs/asbuilt/enemy-top.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_top.png at full size. 3. Note the date and "unchanged" or what changed in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_top.png; the picture is sharp and centred.
Expect: A sharp, centred sprite.
If stuck: Pictures are rebuilt, never stored in the repository.

### P047.24  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the Top Wala and what, if anything, differs from its design in docs/bible/enemy-top.md.
Read:   docs/asbuilt/enemy-top.md, test/rules/enemy-top.test.ts
Change: docs/asbuilt/enemy-top.md
Do:     1. Use five headings: Numbers, Brain, Look and sound, Performance, Differences. 2. Under Numbers and Brain write one or two lines each and copy the name of a test from test/rules/enemy-top.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/enemy-top.md beside test/rules/enemy-top.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Under 25 lines.

### P047.25  Phase gate: Enemy: Top Wala   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P047/spec.md, specs/P047/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P047/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

## Phase evidence

The numbers, three firing and movement tests and appearance list in test/rules/enemy-top.test.ts cover missions 7, 10, 11, 13, 17, 18 and 20. The overhead frames 19 and 24 and the 3D fuse growth test verify the outline and changing area. See docs/BASELINE.md for the timing spread.
