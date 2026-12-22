Converged 2026-12-22

# P049 Enemy: Boss Commander: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P049.01 [SOL] [T1] Check Boss Commander numbers against the design
- [x] P049.02 [SOL] [T1] Test its health when it arrives
- [x] P049.03 [SOL] [T1] Test: it cannot be hurt while a bunker stands
- [x] P049.04 [SOL] [T1] Test: it changes at two thirds and one third
- [x] P049.05 [SOL] [T1] Test its third rule
- [x] P049.06 [SOL] [T1] Test what it leaves behind
- [x] P049.07 [SOL] [T1] Test it against rocks and wire (repaired)
- [x] P049.26 [SOL] [T1] Anchor the shielded Commander during separation
- [x] P049.08 [SOL] [T1] Test the crowd rule (repaired)
- [x] P049.09 [SOL] [T5] Make it readable without colour (repaired)
- [x] P049.10 [SOL] [T5] Check its sprite
- [x] P049.11 [SOL] [T1] Add its hit and fall rows
- [x] P049.12 [SOL] [T1] Map its sounds
- [x] P049.13 [SOL] [T1] Write its first-sight line (repaired)
- [x] P049.14 [SOL] [T1] Test its tip on the lose screen
- [x] P049.15 [SOL] [T1] Count it in the save
- [x] P049.16 [SOL] [T1] Check the medals that count it
- [x] P049.17 [SOL] [T1] Test where it appears
- [x] P049.18 [SOL] [T1] Test that the bot avoids it
- [x] P049.28 [SOL] [T1] Bound the Commander benchmark
- [x] P049.19 [ASTRA] [T5] Bench two hundred of them
- [x] P049.20 [SOL] [T1] Test its name is short enough
- [x] P049.21 [SOL] [T1] Check its health table
- [x] P049.22 [SOL] [T1] Run the izzat check
- [x] P049.23 [SOL] [T5] Regenerate its picture
- [x] P049.27 [SOL] [T1] Refresh the two shield mission records
- [x] P049.24 [SOL] [T5] Write the as-built note
- [x] P049.25 [SOL] [T2] Phase gate: Enemy: Boss Commander

### P049.01  Check Boss Commander numbers against the design   [SOL] [T1]
Goal:   A test proves the Boss Commander's numbers in the code equal the design table.
Read:   src/core/data/enemies.ts
Change: test/rules/enemy-boss.test.ts
Do:     1. Create test/rules/enemy-boss.test.ts and write the test "boss: numbers match design". 2. Read design/data.json in the test with JSON.parse (never open it yourself) and compare health, speed, radius, touch, josh and every attack field. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "boss: numbers match design"
Expect: 1 pass, 0 fail
If stuck: The attack is a union: compare its kind first, then its own fields.

### P049.02  Test its health when it arrives   [SOL] [T1]
Goal:   A test proves a placed Boss Commander uses the mission's placed-health scale.
Read:   src/core/foes.ts, src/core/data/missions.ts
Change: test/rules/enemy-boss.test.ts
Do:     1. Write the test "boss: health on arrival". 2. Create mission 10 and mission 20; assert its health is base x each mission's scale.hp. 3. Round the same way the code does.
Check:  npm run test:one -- "boss: health on arrival"
Expect: 1 pass, 0 fail
If stuck: Tick 0 means "placed on the map" and uses scale.hp instead of growth.

### P049.03  Test: it cannot be hurt while a bunker stands   [SOL] [T1]
Goal:   A test proves the Boss Commander cannot be hurt while a bunker stands.
Read:   src/core/foes.ts
Change: test/rules/enemy-boss.test.ts
Do:     1. Write the test "boss: brain one". 2. 500 damage with a bunker alive removes nothing; with none alive it removes 500. 3. Build the smallest world that shows it: one enemy, the soldier, no waves.
Check:  npm run test:one -- "boss: brain one"
Expect: 1 pass, 0 fail
If stuck: Give the soldier huge health so he survives the test.

### P049.04  Test: it changes at two thirds and one third   [SOL] [T1]
Goal:   A test proves the Boss Commander changes at two thirds and one third health.
Read:   src/core/foes.ts, src/core/combat.ts
Change: test/rules/enemy-boss.test.ts
Do:     1. Write the test "boss: brain two". 2. Bullet count per fan is 3, 4, 5 in the three phases; shells start in phase 2. 3. Keep the world empty of everything else.
Check:  npm run test:one -- "boss: brain two"
Expect: 1 pass, 0 fail
If stuck: Read its case in updateEnemies before writing the numbers.

### P049.05  Test its third rule   [SOL] [T1]
Goal:   A test proves the Boss Commander calls foot soldiers every 6 seconds.
Read:   src/core/foes.ts
Change: test/rules/enemy-boss.test.ts
Do:     1. Write the test "boss: brain three". 2. After 13 seconds with a bunker alive, 8 extra enemies exist near him. 3. Use a fixed seed so the result never changes.
Check:  npm run test:one -- "boss: brain three"
Expect: 1 pass, 0 fail
If stuck: If the rule depends on the mission, create that mission, not mission 1.

### P049.06  Test what it leaves behind   [SOL] [T1]
Goal:   A test proves a fallen Boss Commander drops 0 josh and is counted once.
Read:   src/core/combat.ts
Change: test/rules/enemy-boss.test.ts
Do:     1. Write the test "boss: falls and is counted". 2. Kill one; assert stats.kills rose by 1, stats.byKind.boss by 1, and no josh was dropped. 3. Assert a kill event was emitted with its position.
Check:  npm run test:one -- "boss: falls and is counted"
Expect: 1 pass, 0 fail
If stuck: Hurting an enemy already at zero health must do nothing.

### P049.07  Test it against rocks and wire   [SOL] [T1]
Goal:   A test proves how the Boss Commander deals with obstacles.
Read:   src/core/foes.ts, src/core/data/enemies.ts
Change: test/rules/enemy-boss.test.ts
Do:     1. Write the test "boss: obstacles". 2. Check that it holds while a bunker stands, then walks against rocks and wire after release. 3. Assert it never leaves the map.
Check:  npm run test:one -- "boss: obstacles"
Expect: 1 pass, 0 fail
If stuck: Push-out uses the sum of both radii.

### P049.08  Test the crowd rule   [SOL] [T1]
Goal:   A test proves the Boss Commander is never pushed by a crowd while shielded.
Read:   src/core/foes.ts
Change: test/rules/enemy-boss.test.ts
Do:     1. Write the test "boss: crowd". 2. With a living bunker, spawn 20 foot soldiers around it in contact and run 2 seconds; assert its position is unchanged. 3. Assert none was pushed outside the map.
Check:  npm run test:one -- "boss: crowd"
Expect: 1 pass, 0 fail
If stuck: Separation moves each of a pair by half the overlap per tick; two enemies on exactly the same point have no direction to part in, so never spawn them so.

### P049.09  Make it readable without colour   [SOL] [T5]
Goal:   A player who cannot tell red from green can still see what the Boss Commander is and what it is about to do.
Read:   src/render/draw.ts, design/animations.json
Change: src/render/draw.ts, src/render/primitives.ts
Do:     1. Find where the boss shield ring is drawn. 2. Draw the shield as a dashed ring 12 px outside him, 3 px wide, gone the tick the last bunker falls. 3. Change only drawing code in drawEnemy or drawWorld; the rules own the timing.
Check:  LOOK: run node tools/shots.ts frames 28 10, open out/fig/frame_m10_12.jpg; the shielded boss has a dashed ring round him
Expect: The shielded boss has a dashed ring round him
If stuck: Shape first, colour second: the cue must survive a grey screenshot.

### P049.10  Check its sprite   [SOL] [T5]
Goal:   The Boss Commander on screen looks like its description: Large, red-brown cap, gold shoulder bars. A dashed grey ring while shielded.
Read:   src/render/draw.ts
Change: docs/asbuilt/enemy-boss.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_boss.png and compare with the description. 3. Write "matches" or the difference in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_boss.png; it shows: Large, red-brown cap, gold shoulder bars. A dashed grey ring while shielded.
Expect: The sprite matches the description.
If stuck: No flag, sign or marking of any people may appear on an enemy.

### P049.11  Add its hit and fall rows   [SOL] [T1]
Goal:   The effects table says what a Boss Commander shows when hit and when it falls.
Read:   design/effects.json, docs/IZZAT.md
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: boss rows". 2. Add hit: white for 2 frames. Add fall: shrink and fade over 0.25 s. 3. Set blood to true: red spray and a stain.
Check:  npm run test:one -- "effects: boss rows"
Expect: 1 pass, 0 fail
If stuck: Drones and bunkers never bleed; our own soldiers never bleed.

### P049.12  Map its sounds   [SOL] [T1]
Goal:   Every sound the Boss Commander makes is a row in the sound map.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: boss". 2. Add these rows for boss to design/sound-map.json: fan = mg, call = radio, shieldDrop = shield, fall = boom_big. 3. Assert each of those 4 rows exists with exactly that sound. 4. Assert every sound named exists in design/sfx.json.
Check:  npm run test:one -- "sound map: boss"
Expect: 1 pass, 0 fail
If stuck: Looping sounds need a stop condition in the row.

### P049.13  Write its first-sight line   [SOL] [T1]
Goal:   The first time a player sees a Boss Commander, one line tells him how to beat it.
Read:   src/core/data/strings.ts
Change: test/rules/design.test.ts
Do:     1. Write the test "strings: tut.enemy.boss has three languages". 2. Check the live foe.boss in Hinglish, Hindi and English, 70 characters at most. 3. Base it on: Bunkers first.
Check:  npm run test:one -- "strings: tut.enemy.boss"
Expect: 1 pass, 0 fail
If stuck: Strings do not change the rules: no golden test.

### P049.14  Test its tip on the lose screen   [SOL] [T1]
Goal:   A test proves that when the Boss Commander did the most damage, the lose screen picks the tip for "bullet", the way this enemy hurts.
Read:   src/app/results.ts, src/core/data/strings.ts
Change: test/app/results.test.ts
Do:     1. Write the test "results: boss tip". 2. Build a hurtBy record with 40 under bullet and 0 under the other four sources. 3. Assert tipKey(hurtBy) from src/app/result-loss.ts is "tip.bullet". 4. Assert the string tip.bullet has three non-empty languages.
Check:  npm run test:one -- "results: boss tip"
Expect: 1 pass, 0 fail
If stuck: Tips are per damage source (touch, bullet, sniper, shell, rock), not per enemy: several enemies share one tip.

### P049.15  Count it in the save   [SOL] [T1]
Goal:   Lifetime kills of the Boss Commander are kept in the save for medals.
Read:   src/app/progress.ts, docs/SAVE_FORMAT.md
Change: test/app/progress.test.ts
Do:     1. Write the test "progress: boss kills are added to totals". 2. Apply a run result with 7 boss kills to a new save. 3. Assert totals.byKind.boss is 7 and total kills rose by 7.
Check:  npm run test:one -- "progress: boss kills are added"
Expect: 1 pass, 0 fail
If stuck: Totals are added at mission end, win or lose.

### P049.16  Check the medals that count it   [SOL] [T1]
Goal:   A test proves the medals table holds the medal for the Boss Commander: boss_5, with its number and coins.
Read:   design/medals.json
Change: test/rules/design.test.ts
Do:     1. Write the test "medals: boss medals". 2. Read design/medals.json in the test. 3. Assert the entry boss_5 exists, its how line holds a number and its coins are above 0. 4. Do not write medal logic here: earning medals is built and tested in phase 81.
Check:  npm run test:one -- "medals: boss medals"
Expect: 1 pass, 0 fail
If stuck: This pocket checks the table only; the counting code comes later.

### P049.17  Test where it appears   [SOL] [T1]
Goal:   A test proves the Boss Commander appears in missions 10, 20 and no others.
Read:   src/core/data/missions.ts
Change: test/rules/enemy-boss.test.ts
Do:     1. Write the test "boss: appears in the right missions". 2. Collect mission ids whose waves or placed lists name it. 3. Assert the list equals [10, 20].
Check:  npm run test:one -- "boss: appears in the right missions"
Expect: 1 pass, 0 fail
If stuck: Endless Mode is mission 21 and is checked separately.

### P049.18  Test that the bot avoids it   [SOL] [T1]
Goal:   The test player reacts to the Boss Commander the way a careful person would.
Read:   src/core/bot.ts
Change: test/rules/enemy-boss.test.ts
Do:     1. Write the test "boss: the bot reacts". 2. With the boss 150 px away and no bunker, botMove points away from him. 3. Assert only the direction, not the exact numbers.
Check:  npm run test:one -- "boss: the bot reacts"
Expect: 1 pass, 0 fail
If stuck: The bot is a test tool; do not make it smarter here.

### P049.19  Bench two hundred of them   [ASTRA] [T5]
Goal:   A map with twelve Boss Commanders keeps the rules under the time budget.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 1 60 --only boss --count 12 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report.
Check:  LOOK: open docs/BASELINE.md; the Boss Commander row shows most alive 12 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 12 alive, under 4 ms.
If stuck: The tool prints "most alive": if it is lower than asked, the run was too short to fill the map.

### P049.20  Test its name is short enough   [SOL] [T1]
Goal:   The name of the Boss Commander is short enough for the first-sight panel in all three languages.
Read:   src/core/data/strings.ts
Change: test/rules/enemy-boss.test.ts
Do:     1. Write the test "boss: name is short". 2. Read STRINGS for the key enemy.boss. 3. Assert each of the three entries is 16 characters or fewer; shorten the string if one is not.
Check:  npm run test:one -- "boss: name is short"
Expect: 1 pass, 0 fail
If stuck: Count characters with the spread operator so Hindi marks are counted properly.

### P049.21  Check its health table   [SOL] [T1]
Goal:   Check the published base health and the placed mission scale for every minute.
Read:   src/core/foes.ts
Change: test/rules/enemy-boss.test.ts
Do:     1. Write the test "boss: health table". 2. For missions 10 and 20, minutes 0 to 6, compute the health the code would give. 3. Assert each equals base x scale.hp for placed ones.
Check:  npm run test:one -- "boss: health table"
Expect: 1 pass, 0 fail
If stuck: Use Math.round exactly as spawn() does.

### P049.22  Run the izzat check   [SOL] [T1]
Goal:   Nothing about the Boss Commander breaks the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: boss is clean". 2. Check every string with boss in its key against docs/DENY_WORDS.txt. 3. Assert its colours in draw.ts come only from the enemy colours in PAL.
Check:  npm run test:one -- "izzat: boss is clean"
Expect: 1 pass, 0 fail
If stuck: The enemy is "dushman": no country, faith or community.

### P049.23  Regenerate its picture   [SOL] [T5]
Goal:   The rebuilt sprite of the Boss Commander is sharp and centred, and the as-built note says so with a date.
Read:   tools/shots.ts
Change: docs/asbuilt/enemy-boss.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_boss.png at full size. 3. Note the date and "unchanged" or what changed in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_boss.png; the picture is sharp and centred.
Expect: A sharp, centred sprite.
If stuck: Pictures are rebuilt, never stored in the repository.

### P049.24  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the Boss Commander and what, if anything, differs from its design in docs/bible/enemy-boss.md.
Read:   docs/asbuilt/enemy-boss.md, test/rules/enemy-boss.test.ts
Change: docs/asbuilt/enemy-boss.md
Do:     1. Use five headings: Numbers, Brain, Look and sound, Performance, Differences. 2. Under Numbers and Brain write one or two lines each and copy the name of a test from test/rules/enemy-boss.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/enemy-boss.md beside test/rules/enemy-boss.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Under 25 lines.

### P049.25  Phase gate: Enemy: Boss Commander   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P049/spec.md, specs/P049/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P049/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

### P049.26  Anchor the shielded Commander during separation   [SOL] [T1]
Goal:   Walkers take the full displacement against a shielded boss.
Read:   src/core/foes.ts, test/rules/shield-anchor.test.ts
Change: src/core/foes.ts, test/rules/shield-anchor.test.ts
Do:     Test both pair orders, equal pushes elsewhere and release after the last bunker.
Check:  npm run test:one -- "boss: shield anchors"
Expect: One pass and zero failures
If stuck: Keep the same indicators in both game views.

### P049.28  Bound the Commander benchmark   [SOL] [T1]
Goal:   Measure the requested count even though campaign bosses ignore wave limits.
Read:   tools/bench.ts, test/app/bench.test.ts
Change: tools/bench.ts, test/app/bench.test.ts
Do:     Drive the isolated Commander load directly, leaving campaign waves intact. Exercise the cap below and above one batch.
Check:  npm run test:one -- "bench: only boss"
Expect: Both isolated loads reach exactly their requested counts.
If stuck: Keep the same indicators in both game views.

### P049.27  Refresh the two shield mission records   [SOL] [T1]
Goal:   Review the exact outcome changes and retain boss loss and win input checks.
Read:   design/data.json, test/golden.json, test/app/replay.test.ts
Change: design/data.json, test/golden.json, test/app/replay.test.ts
Do:     Compare all 20 mission rows before copying the verified export. Check the original replay and a full win.
Check:  npm run test:one -- "replay: short gaps preserve old logs"
Expect: Both missions fit the existing replay budget and unchanged configs match the export.
If stuck: Keep the same indicators in both game views.

## Phase evidence

The numbers, three brain tests and campaign test in test/rules/enemy-boss.test.ts check both boss missions. The phase transitions use the configured 66 and 33 percent. The crowd and shield-anchor checks cover both actor orders and the last-bunker release. Mission 10 frames 12 and 16 show the ring. The 3D Commander, shield and pooling tests cover the cap, shoulder bars and same-tick disappearance. The benchmark now caps the artificial boss load. The intentional fingerprint updates affect only missions 10 and 20.
