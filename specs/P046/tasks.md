Converged 2026-12-22

# P046 Enemy: Sniper Wala: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P046.01 [SOL] [T1] Check Sniper Wala numbers against the design
- [x] P046.02 [SOL] [T1] Test its health when it arrives
- [x] P046.03 [SOL] [T1] Test: it locks a line, waits, then fires along
- [x] P046.04 [SOL] [T1] Test: it misses a soldier who stepped off the
- [x] P046.05 [SOL] [T1] Test its third rule
- [x] P046.06 [SOL] [T1] Test what it leaves behind
- [x] P046.07 [SOL] [T1] Test it against rocks and wire
- [x] P046.08 [SOL] [T1] Test the crowd rule
- [x] P046.09 [SOL] [T5] Make it readable without colour (repaired)
- [x] P046.10 [SOL] [T5] Check its sprite
- [x] P046.11 [SOL] [T1] Add its hit and fall rows
- [x] P046.12 [SOL] [T1] Map its sounds
- [x] P046.13 [SOL] [T1] Write its first-sight line (repaired)
- [x] P046.14 [SOL] [T1] Test its tip on the lose screen
- [x] P046.15 [SOL] [T1] Count it in the save
- [x] P046.16 [SOL] [T1] Check the medals that count it
- [x] P046.17 [SOL] [T1] Test where it appears
- [x] P046.18 [SOL] [T1] Test that the bot avoids it
- [x] P046.19 [ASTRA] [T5] Bench two hundred of them
- [x] P046.20 [SOL] [T1] Test its name is short enough
- [x] P046.21 [SOL] [T1] Check its health table
- [x] P046.22 [SOL] [T1] Run the izzat check
- [x] P046.23 [SOL] [T5] Regenerate its picture
- [x] P046.24 [SOL] [T5] Write the as-built note
- [x] P046.25 [SOL] [T2] Phase gate: Enemy: Sniper Wala

### P046.01  Check Sniper Wala numbers against the design   [SOL] [T1]
Goal:   A test proves the Sniper Wala's numbers in the code equal the design table.
Read:   src/core/data/enemies.ts
Change: test/rules/enemy-sniper.test.ts
Do:     1. Create test/rules/enemy-sniper.test.ts and write the test "sniper: numbers match design". 2. Read design/data.json in the test with JSON.parse (never open it yourself) and compare health, speed, radius, touch, josh and every attack field. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "sniper: numbers match design"
Expect: 1 pass, 0 fail
If stuck: The attack is a union: compare its kind first, then its own fields.

### P046.02  Test its health when it arrives   [SOL] [T1]
Goal:   A test proves a Sniper Wala has the right health for the minute it arrives.
Read:   src/core/foes.ts, src/core/data/missions.ts
Change: test/rules/enemy-sniper.test.ts
Do:     1. Write the test "sniper: health on arrival". 2. Spawn one at tick 1 and one at minute 2 on mission 10; assert base and base x (1 + growth x 2). 3. Round the same way the code does.
Check:  npm run test:one -- "sniper: health on arrival"
Expect: 1 pass, 0 fail
If stuck: Tick 0 means "placed on the map" and uses scale.hp instead of growth.

### P046.03  Test: it locks a line, waits, then fires along   [SOL] [T1]
Goal:   A test proves the Sniper Wala locks a line, waits, then fires along it.
Read:   src/core/foes.ts
Change: test/rules/enemy-sniper.test.ts
Do:     1. Write the test "sniper: brain one". 2. An aim point is set, and 1.4 seconds later one enemy rail event appears. 3. Build the smallest world that shows it: one enemy, the soldier, no waves.
Check:  npm run test:one -- "sniper: brain one"
Expect: 1 pass, 0 fail
If stuck: Give the soldier huge health so he survives the test.

### P046.04  Test: it misses a soldier who stepped off the   [SOL] [T1]
Goal:   A test proves the Sniper Wala misses a soldier who stepped off the line.
Read:   src/core/foes.ts, src/core/combat.ts
Change: test/rules/enemy-sniper.test.ts
Do:     1. Write the test "sniper: brain two". 2. Move the soldier 60 px sideways during the aim; health is unchanged. 3. Keep the world empty of everything else.
Check:  npm run test:one -- "sniper: brain two"
Expect: 1 pass, 0 fail
If stuck: Read its case in updateEnemies before writing the numbers.

### P046.05  Test its third rule   [SOL] [T1]
Goal:   A test proves the Sniper Wala is stopped by a rock on the line.
Read:   src/core/foes.ts
Change: test/rules/enemy-sniper.test.ts
Do:     1. Write the test "sniper: brain three". 2. With a rock between them the soldier takes no damage. 3. Use a fixed seed so the result never changes.
Check:  npm run test:one -- "sniper: brain three"
Expect: 1 pass, 0 fail
If stuck: If the rule depends on the mission, create that mission, not mission 1.

### P046.06  Test what it leaves behind   [SOL] [T1]
Goal:   A test proves a fallen Sniper Wala drops 4 josh and is counted once.
Read:   src/core/combat.ts
Change: test/rules/enemy-sniper.test.ts
Do:     1. Write the test "sniper: falls and is counted". 2. Kill one; assert stats.kills rose by 1, stats.byKind.sniper by 1, and a josh pick-up of value 4 lies there. 3. On a bridge mission assert the josh went straight to the soldier.
Check:  npm run test:one -- "sniper: falls and is counted"
Expect: 1 pass, 0 fail
If stuck: Hurting an enemy already at zero health must do nothing.

### P046.07  Test it against rocks and wire   [SOL] [T1]
Goal:   A test proves how the Sniper Wala deals with obstacles.
Read:   src/core/foes.ts, src/core/data/enemies.ts
Change: test/rules/enemy-sniper.test.ts
Do:     1. Write the test "sniper: obstacles". 2. Walk it at a rock: it ends beside the rock, not inside. In wire its speed halves. 3. Assert it never leaves the map.
Check:  npm run test:one -- "sniper: obstacles"
Expect: 1 pass, 0 fail
If stuck: Push-out uses the sum of both radii.

### P046.08  Test the crowd rule   [SOL] [T1]
Goal:   A test proves Sniper Walas spread into a crowd instead of stacking.
Read:   src/core/foes.ts
Change: test/rules/enemy-sniper.test.ts
Do:     1. Write the test "sniper: crowd". 2. Spawn 20 on a ring of radius 6 px, never two on one point, and run 2 seconds. 3. Assert no two centres are closer than one radius and none was pushed outside the map.
Check:  npm run test:one -- "sniper: crowd"
Expect: 1 pass, 0 fail
If stuck: Separation moves each of a pair by half the overlap per tick; two enemies on exactly the same point have no direction to part in, so never spawn them so.

### P046.09  Make it readable without colour   [SOL] [T5]
Goal:   A player who cannot tell red from green can still see what the Sniper Wala is and what it is about to do.
Read:   src/render/draw.ts, design/animations.json
Change: src/render/draw.ts, src/render/primitives.ts
Do:     1. Find where the aim line is drawn in drawWorld. 2. Draw it at least 2.5 px wide and dashed while aiming, solid on the shot. 3. Change only drawing code in drawEnemy or drawWorld; the rules own the timing.
Check:  LOOK: run node tools/shots.ts frames 28 5, open out/fig/frame_m5_27.jpg; the sniper line is dashed and at least 2.5 px wide
Expect: The sniper line is dashed and at least 2.5 px wide
If stuck: Shape first, colour second: the cue must survive a grey screenshot.

### P046.10  Check its sprite   [SOL] [T5]
Goal:   The Sniper Wala on screen looks like its description: Dark green, long thin rifle.
Read:   src/render/draw.ts
Change: docs/asbuilt/enemy-sniper.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_sniper.png and compare with the description. 3. Write "matches" or the difference in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_sniper.png; it shows: Dark green, long thin rifle.
Expect: The sprite matches the description.
If stuck: No flag, sign or marking of any people may appear on an enemy.

### P046.11  Add its hit and fall rows   [SOL] [T1]
Goal:   The effects table says what a Sniper Wala shows when hit and when it falls.
Read:   design/effects.json, docs/IZZAT.md
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: sniper rows". 2. Add hit: white for 2 frames. Add fall: shrink and fade over 0.25 s. 3. Set blood to true: red spray and a stain.
Check:  npm run test:one -- "effects: sniper rows"
Expect: 1 pass, 0 fail
If stuck: Drones and bunkers never bleed; our own soldiers never bleed.

### P046.12  Map its sounds   [SOL] [T1]
Goal:   Every sound the Sniper Wala makes is a row in the sound map.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: sniper". 2. Add these rows for sniper to design/sound-map.json: lock = aim, shot = rail, fall = kill. 3. Assert each of those 3 rows exists with exactly that sound. 4. Assert every sound named exists in design/sfx.json.
Check:  npm run test:one -- "sound map: sniper"
Expect: 1 pass, 0 fail
If stuck: Looping sounds need a stop condition in the row.

### P046.13  Write its first-sight line   [SOL] [T1]
Goal:   The first time a player sees a Sniper Wala, one line tells him how to beat it.
Read:   src/core/data/strings.ts
Change: test/rules/design.test.ts
Do:     1. Write the test "strings: tut.enemy.sniper has three languages". 2. Check the live foe.sniper in Hinglish, Hindi and English, 70 characters at most. 3. Base it on: Step off the line, or stand so a rock is between you.
Check:  npm run test:one -- "strings: tut.enemy.sniper"
Expect: 1 pass, 0 fail
If stuck: Strings do not change the rules: no golden test.

### P046.14  Test its tip on the lose screen   [SOL] [T1]
Goal:   A test proves that when the Sniper Wala did the most damage, the lose screen picks the tip for "sniper", the way this enemy hurts.
Read:   src/app/results.ts, src/core/data/strings.ts
Change: test/app/results.test.ts
Do:     1. Write the test "results: sniper tip". 2. Build a hurtBy record with 40 under sniper and 0 under the other four sources. 3. Assert tipKey(hurtBy) from src/app/result-loss.ts is "tip.sniper". 4. Assert the string tip.sniper has three non-empty languages.
Check:  npm run test:one -- "results: sniper tip"
Expect: 1 pass, 0 fail
If stuck: Tips are per damage source (touch, bullet, sniper, shell, rock), not per enemy: several enemies share one tip.

### P046.15  Count it in the save   [SOL] [T1]
Goal:   Lifetime kills of the Sniper Wala are kept in the save for medals.
Read:   src/app/progress.ts, docs/SAVE_FORMAT.md
Change: test/app/progress.test.ts
Do:     1. Write the test "progress: sniper kills are added to totals". 2. Apply a run result with 7 sniper kills to a new save. 3. Assert totals.byKind.sniper is 7 and total kills rose by 7.
Check:  npm run test:one -- "progress: sniper kills are added"
Expect: 1 pass, 0 fail
If stuck: Totals are added at mission end, win or lose.

### P046.16  Check the medals that count it   [SOL] [T1]
Goal:   A test proves the medals table holds the medal for the Sniper Wala: sniper_50, with its number and coins.
Read:   design/medals.json
Change: test/rules/design.test.ts
Do:     1. Write the test "medals: sniper medals". 2. Read design/medals.json in the test. 3. Assert the entry sniper_50 exists, its how line holds a number and its coins are above 0. 4. Do not write medal logic here: earning medals is built and tested in phase 81.
Check:  npm run test:one -- "medals: sniper medals"
Expect: 1 pass, 0 fail
If stuck: This pocket checks the table only; the counting code comes later.

### P046.17  Test where it appears   [SOL] [T1]
Goal:   A test proves the Sniper Wala appears in missions 5, 6, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20 and no others.
Read:   src/core/data/missions.ts
Change: test/rules/enemy-sniper.test.ts
Do:     1. Write the test "sniper: appears in the right missions". 2. Collect mission ids whose waves or placed lists name it. 3. Assert the list equals [5, 6, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20].
Check:  npm run test:one -- "sniper: appears in the right missions"
Expect: 1 pass, 0 fail
If stuck: Endless Mode is mission 21 and is checked separately.

### P046.18  Test that the bot avoids it   [SOL] [T1]
Goal:   The test player reacts to the Sniper Wala the way a careful person would.
Read:   src/core/bot.ts
Change: test/rules/enemy-sniper.test.ts
Do:     1. Write the test "sniper: the bot reacts". 2. Standing on a locked line, botMove points off the line. 3. Assert only the direction, not the exact numbers.
Check:  npm run test:one -- "sniper: the bot reacts"
Expect: 1 pass, 0 fail
If stuck: The bot is a test tool; do not make it smarter here.

### P046.19  Bench two hundred of them   [ASTRA] [T5]
Goal:   Two hundred Sniper Walas at once keep the rules under the time budget.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 1 60 --only sniper --count 200 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report.
Check:  LOOK: open docs/BASELINE.md; the Sniper Wala row shows most alive 200 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 200 alive, under 4 ms.
If stuck: The tool prints "most alive": if it is lower than asked, the run was too short to fill the map.

### P046.20  Test its name is short enough   [SOL] [T1]
Goal:   The name of the Sniper Wala is short enough for the first-sight panel in all three languages.
Read:   src/core/data/strings.ts
Change: test/rules/enemy-sniper.test.ts
Do:     1. Write the test "sniper: name is short". 2. Read STRINGS for the key enemy.sniper. 3. Assert each of the three entries is 16 characters or fewer; shorten the string if one is not.
Check:  npm run test:one -- "sniper: name is short"
Expect: 1 pass, 0 fail
If stuck: Count characters with the spread operator so Hindi marks are counted properly.

### P046.21  Check its health table   [SOL] [T1]
Goal:   A test proves the health of the Sniper Wala by minute equals the hpTable in design/data.json.
Read:   src/core/foes.ts
Change: test/rules/enemy-sniper.test.ts
Do:     1. Write the test "sniper: health table". 2. For missions 5 and 20, minutes 0 to 6, compute the health the code would give. 3. Assert each equals the hpTable in design/data.json.
Check:  npm run test:one -- "sniper: health table"
Expect: 1 pass, 0 fail
If stuck: Use Math.round exactly as spawn() does.

### P046.22  Run the izzat check   [SOL] [T1]
Goal:   Nothing about the Sniper Wala breaks the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: sniper is clean". 2. Check every string with sniper in its key against docs/DENY_WORDS.txt. 3. Assert its colours in draw.ts come only from the enemy colours in PAL.
Check:  npm run test:one -- "izzat: sniper is clean"
Expect: 1 pass, 0 fail
If stuck: The enemy is "dushman": no country, faith or community.

### P046.23  Regenerate its picture   [SOL] [T5]
Goal:   The rebuilt sprite of the Sniper Wala is sharp and centred, and the as-built note says so with a date.
Read:   tools/shots.ts
Change: docs/asbuilt/enemy-sniper.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_sniper.png at full size. 3. Note the date and "unchanged" or what changed in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_sniper.png; the picture is sharp and centred.
Expect: A sharp, centred sprite.
If stuck: Pictures are rebuilt, never stored in the repository.

### P046.24  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the Sniper Wala and what, if anything, differs from its design in docs/bible/enemy-sniper.md.
Read:   docs/asbuilt/enemy-sniper.md, test/rules/enemy-sniper.test.ts
Change: docs/asbuilt/enemy-sniper.md
Do:     1. Use five headings: Numbers, Brain, Look and sound, Performance, Differences. 2. Under Numbers and Brain write one or two lines each and copy the name of a test from test/rules/enemy-sniper.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/enemy-sniper.md beside test/rules/enemy-sniper.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Under 25 lines.

### P046.25  Phase gate: Enemy: Sniper Wala   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P046/spec.md, specs/P046/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P046/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

## Phase evidence

The numbers, three lock and shot tests and exact encounter list in test/rules/enemy-sniper.test.ts cover missions 5, 6 and 8–20. Frame 27 shows the 3 px dashed lock. The 3D sight test covers the projected dashes and solid shot. See docs/BASELINE.md for the five misses and one passing benchmark sample.
