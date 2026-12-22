Converged 2026-12-22

# P043 Enemy: Tez Wala: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P043.01 [SOL] [T1] Check Tez Wala numbers against the design
- [x] P043.02 [SOL] [T1] Test its health when it arrives
- [x] P043.03 [SOL] [T1] Test: it walks straight at the soldier
- [x] P043.04 [SOL] [T1] Test: it hurts by touch at most once every
- [x] P043.05 [SOL] [T1] Test its third rule
- [x] P043.06 [SOL] [T1] Test what it leaves behind
- [x] P043.07 [SOL] [T1] Test it against rocks and wire
- [x] P043.08 [SOL] [T1] Test the crowd rule
- [x] P043.09 [SOL] [T5] Make it readable without colour (repaired)
- [x] P043.10 [SOL] [T5] Check its sprite
- [x] P043.11 [SOL] [T1] Add its hit and fall rows
- [x] P043.12 [SOL] [T1] Map its sounds
- [x] P043.13 [SOL] [T1] Write its first-sight line (repaired)
- [x] P043.14 [SOL] [T1] Test its tip on the lose screen
- [x] P043.15 [SOL] [T1] Count it in the save
- [x] P043.16 [SOL] [T1] Check the medals that count it
- [x] P043.17 [SOL] [T1] Test where it appears
- [x] P043.18 [SOL] [T1] Test that the bot avoids it
- [x] P043.19 [ASTRA] [T5] Bench two hundred of them
- [x] P043.20 [SOL] [T1] Test its name is short enough
- [x] P043.21 [SOL] [T1] Check its health table
- [x] P043.22 [SOL] [T1] Run the izzat check
- [x] P043.23 [SOL] [T5] Regenerate its picture
- [x] P043.24 [SOL] [T5] Write the as-built note
- [x] P043.25 [SOL] [T2] Phase gate: Enemy: Tez Wala

### P043.01  Check Tez Wala numbers against the design   [SOL] [T1]
Goal:   A test proves the Tez Wala's numbers in the code equal the design table.
Read:   src/core/data/enemies.ts
Change: test/rules/enemy-tez.test.ts
Do:     1. Create test/rules/enemy-tez.test.ts and write the test "tez: numbers match design". 2. Read design/data.json in the test with JSON.parse (never open it yourself) and compare health, speed, radius, touch, josh and every attack field. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "tez: numbers match design"
Expect: 1 pass, 0 fail
If stuck: The attack is a union: compare its kind first, then its own fields.

### P043.02  Test its health when it arrives   [SOL] [T1]
Goal:   A test proves a Tez Wala has the right health for the minute it arrives.
Read:   src/core/foes.ts, src/core/data/missions.ts
Change: test/rules/enemy-tez.test.ts
Do:     1. Write the test "tez: health on arrival". 2. Spawn one at tick 1 and one at minute 2 on mission 10; assert base and base x (1 + growth x 2). 3. Round the same way the code does.
Check:  npm run test:one -- "tez: health on arrival"
Expect: 1 pass, 0 fail
If stuck: Tick 0 means "placed on the map" and uses scale.hp instead of growth.

### P043.03  Test: it walks straight at the soldier   [SOL] [T1]
Goal:   A test proves the Tez Wala walks straight at the soldier.
Read:   src/core/foes.ts
Change: test/rules/enemy-tez.test.ts
Do:     1. Write the test "tez: brain one". 2. After 1 second its distance to the soldier is smaller by its speed. 3. Build the smallest world that shows it: one enemy, the soldier, no waves.
Check:  npm run test:one -- "tez: brain one"
Expect: 1 pass, 0 fail
If stuck: Give the soldier huge health so he survives the test.

### P043.04  Test: it hurts by touch at most once every   [SOL] [T1]
Goal:   A test proves the Tez Wala hurts by touch at most once every 0.6 seconds.
Read:   src/core/foes.ts, src/core/combat.ts
Change: test/rules/enemy-tez.test.ts
Do:     1. Write the test "tez: brain two". 2. Hold it against the soldier for 3 seconds; assert 5 hits, not 90. 3. Keep the world empty of everything else.
Check:  npm run test:one -- "tez: brain two"
Expect: 1 pass, 0 fail
If stuck: Read its case in updateEnemies before writing the numbers.

### P043.05  Test its third rule   [SOL] [T1]
Goal:   A test proves the Tez Wala marches past on a bridge mission unless within 120 px.
Read:   src/core/foes.ts
Change: test/rules/enemy-tez.test.ts
Do:     1. Write the test "tez: brain three". 2. On mission 6 an enemy 300 px away walks south; one 100 px away turns on the soldier. 3. Use a fixed seed so the result never changes.
Check:  npm run test:one -- "tez: brain three"
Expect: 1 pass, 0 fail
If stuck: If the rule depends on the mission, create that mission, not mission 1.

### P043.06  Test what it leaves behind   [SOL] [T1]
Goal:   A test proves a fallen Tez Wala drops 1 josh and is counted once.
Read:   src/core/combat.ts
Change: test/rules/enemy-tez.test.ts
Do:     1. Write the test "tez: falls and is counted". 2. Kill one; assert stats.kills rose by 1, stats.byKind.tez by 1, and a josh pick-up of value 1 lies there. 3. On a bridge mission assert the josh went straight to the soldier.
Check:  npm run test:one -- "tez: falls and is counted"
Expect: 1 pass, 0 fail
If stuck: Hurting an enemy already at zero health must do nothing.

### P043.07  Test it against rocks and wire   [SOL] [T1]
Goal:   A test proves how the Tez Wala deals with obstacles.
Read:   src/core/foes.ts, src/core/data/enemies.ts
Change: test/rules/enemy-tez.test.ts
Do:     1. Write the test "tez: obstacles". 2. Walk it at a rock: it ends beside the rock, not inside. In wire its speed halves. 3. Assert it never leaves the map.
Check:  npm run test:one -- "tez: obstacles"
Expect: 1 pass, 0 fail
If stuck: Push-out uses the sum of both radii.

### P043.08  Test the crowd rule   [SOL] [T1]
Goal:   A test proves Tez Walas spread into a crowd instead of stacking.
Read:   src/core/foes.ts
Change: test/rules/enemy-tez.test.ts
Do:     1. Write the test "tez: crowd". 2. Spawn 20 on a ring of radius 6 px, never two on one point, and run 2 seconds. 3. Assert no two centres are closer than one radius and none was pushed outside the map.
Check:  npm run test:one -- "tez: crowd"
Expect: 1 pass, 0 fail
If stuck: Separation moves each of a pair by half the overlap per tick; two enemies on exactly the same point have no direction to part in, so never spawn them so.

### P043.09  Make it readable without colour   [SOL] [T5]
Goal:   A player who cannot tell red from green can still see what the Tez Wala is and what it is about to do.
Read:   src/render/draw.ts, design/animations.json
Change: src/render/draw.ts, src/render/primitives.ts
Do:     1. Compare its outline width and size with the other walking enemies in drawEnemy. 2. Make sure its silhouette differs from the others by size and by the weapon line, not only by colour. 3. Change only drawing code in drawEnemy or drawWorld; the rules own the timing.
Check:  LOOK: run node tools/shots.ts frames 28 2, open out/fig/frame_m2_7.jpg; it can be told from the other walkers by shape alone
Expect: It can be told from the other walkers by shape alone
If stuck: Shape first, colour second: the cue must survive a grey screenshot.

### P043.10  Check its sprite   [SOL] [T5]
Goal:   The Tez Wala on screen looks like its description: Dark red, slim, a knife held forward, a red line across the back.
Read:   src/render/draw.ts
Change: docs/asbuilt/enemy-tez.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_tez.png and compare with the description. 3. Write "matches" or the difference in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_tez.png; it shows: Dark red, slim, a knife held forward, a red line across the back.
Expect: The sprite matches the description.
If stuck: No flag, sign or marking of any people may appear on an enemy.

### P043.11  Add its hit and fall rows   [SOL] [T1]
Goal:   The effects table says what a Tez Wala shows when hit and when it falls.
Read:   design/effects.json, docs/IZZAT.md
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: tez rows". 2. Add hit: white for 2 frames. Add fall: shrink and fade over 0.25 s. 3. Set blood to true: red spray and a stain.
Check:  npm run test:one -- "effects: tez rows"
Expect: 1 pass, 0 fail
If stuck: Drones and bunkers never bleed; our own soldiers never bleed.

### P043.12  Map its sounds   [SOL] [T1]
Goal:   Every sound the Tez Wala makes is a row in the sound map.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: tez". 2. Add these rows for tez to design/sound-map.json: fall = kill. 3. Assert each of those 1 rows exists with exactly that sound. 4. Assert every sound named exists in design/sfx.json.
Check:  npm run test:one -- "sound map: tez"
Expect: 1 pass, 0 fail
If stuck: Looping sounds need a stop condition in the row.

### P043.13  Write its first-sight line   [SOL] [T1]
Goal:   The first time a player sees a Tez Wala, one line tells him how to beat it.
Read:   src/core/data/strings.ts
Change: test/rules/design.test.ts
Do:     1. Write the test "strings: tut.enemy.tez has three languages". 2. Check the live foe.tez in Hinglish, Hindi and English, 70 characters at most. 3. Base it on: Bayonet Ghera, LMG, or keep moving so he arrives one at a time.
Check:  npm run test:one -- "strings: tut.enemy.tez"
Expect: 1 pass, 0 fail
If stuck: Strings do not change the rules: no golden test.

### P043.14  Test its tip on the lose screen   [SOL] [T1]
Goal:   A test proves that when the Tez Wala did the most damage, the lose screen picks the tip for "touch", the way this enemy hurts.
Read:   src/app/results.ts, src/core/data/strings.ts
Change: test/app/results.test.ts
Do:     1. Write the test "results: tez tip". 2. Build a hurtBy record with 40 under touch and 0 under the other four sources. 3. Assert tipKey(hurtBy) from src/app/result-loss.ts is "tip.touch". 4. Assert the string tip.touch has three non-empty languages.
Check:  npm run test:one -- "results: tez tip"
Expect: 1 pass, 0 fail
If stuck: Tips are per damage source (touch, bullet, sniper, shell, rock), not per enemy: several enemies share one tip.

### P043.15  Count it in the save   [SOL] [T1]
Goal:   Lifetime kills of the Tez Wala are kept in the save for medals.
Read:   src/app/progress.ts, docs/SAVE_FORMAT.md
Change: test/app/progress.test.ts
Do:     1. Write the test "progress: tez kills are added to totals". 2. Apply a run result with 7 tez kills to a new save. 3. Assert totals.byKind.tez is 7 and total kills rose by 7.
Check:  npm run test:one -- "progress: tez kills are added"
Expect: 1 pass, 0 fail
If stuck: Totals are added at mission end, win or lose.

### P043.16  Check the medals that count it   [SOL] [T1]
Goal:   A test proves the medals table holds the medal for the Tez Wala: tez_300, with its number and coins.
Read:   design/medals.json
Change: test/rules/design.test.ts
Do:     1. Write the test "medals: tez medals". 2. Read design/medals.json in the test. 3. Assert the entry tez_300 exists, its how line holds a number and its coins are above 0. 4. Do not write medal logic here: earning medals is built and tested in phase 81.
Check:  npm run test:one -- "medals: tez medals"
Expect: 1 pass, 0 fail
If stuck: This pocket checks the table only; the counting code comes later.

### P043.17  Test where it appears   [SOL] [T1]
Goal:   A test proves the Tez Wala appears in missions 2, 3, 4, 5, 6, 7, 8, 10, 11, 12, 13, 14, 15, 16, 17, 18, 20 and no others.
Read:   src/core/data/missions.ts
Change: test/rules/enemy-tez.test.ts
Do:     1. Write the test "tez: appears in the right missions". 2. Collect mission ids whose waves or placed lists name it. 3. Assert the list equals [2, 3, 4, 5, 6, 7, 8, 10, 11, 12, 13, 14, 15, 16, 17, 18, 20].
Check:  npm run test:one -- "tez: appears in the right missions"
Expect: 1 pass, 0 fail
If stuck: Endless Mode is mission 21 and is checked separately.

### P043.18  Test that the bot avoids it   [SOL] [T1]
Goal:   The test player reacts to the Tez Wala the way a careful person would.
Read:   src/core/bot.ts
Change: test/rules/enemy-tez.test.ts
Do:     1. Write the test "tez: the bot reacts". 2. With one 60 px to the east and nothing else, botMove points west. 3. Assert only the direction, not the exact numbers.
Check:  npm run test:one -- "tez: the bot reacts"
Expect: 1 pass, 0 fail
If stuck: The bot is a test tool; do not make it smarter here.

### P043.19  Bench two hundred of them   [ASTRA] [T5]
Goal:   Two hundred Tez Walas at once keep the rules under the time budget.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 1 60 --only tez --count 200 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report.
Check:  LOOK: open docs/BASELINE.md; the Tez Wala row shows most alive 200 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 200 alive, under 4 ms.
If stuck: The tool prints "most alive": if it is lower than asked, the run was too short to fill the map.

### P043.20  Test its name is short enough   [SOL] [T1]
Goal:   The name of the Tez Wala is short enough for the first-sight panel in all three languages.
Read:   src/core/data/strings.ts
Change: test/rules/enemy-tez.test.ts
Do:     1. Write the test "tez: name is short". 2. Read STRINGS for the key enemy.tez. 3. Assert each of the three entries is 16 characters or fewer; shorten the string if one is not.
Check:  npm run test:one -- "tez: name is short"
Expect: 1 pass, 0 fail
If stuck: Count characters with the spread operator so Hindi marks are counted properly.

### P043.21  Check its health table   [SOL] [T1]
Goal:   A test proves the health of the Tez Wala by minute equals the hpTable in design/data.json.
Read:   src/core/foes.ts
Change: test/rules/enemy-tez.test.ts
Do:     1. Write the test "tez: health table". 2. For missions 2 and 20, minutes 0 to 6, compute the health the code would give. 3. Assert each equals the hpTable in design/data.json.
Check:  npm run test:one -- "tez: health table"
Expect: 1 pass, 0 fail
If stuck: Use Math.round exactly as spawn() does.

### P043.22  Run the izzat check   [SOL] [T1]
Goal:   Nothing about the Tez Wala breaks the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: tez is clean". 2. Check every string with tez in its key against docs/DENY_WORDS.txt. 3. Assert its colours in draw.ts come only from the enemy colours in PAL.
Check:  npm run test:one -- "izzat: tez is clean"
Expect: 1 pass, 0 fail
If stuck: The enemy is "dushman": no country, faith or community.

### P043.23  Regenerate its picture   [SOL] [T5]
Goal:   The rebuilt sprite of the Tez Wala is sharp and centred, and the as-built note says so with a date.
Read:   tools/shots.ts
Change: docs/asbuilt/enemy-tez.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_tez.png at full size. 3. Note the date and "unchanged" or what changed in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_tez.png; the picture is sharp and centred.
Expect: A sharp, centred sprite.
If stuck: Pictures are rebuilt, never stored in the repository.

### P043.24  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the Tez Wala and what, if anything, differs from its design in docs/bible/enemy-tez.md.
Read:   docs/asbuilt/enemy-tez.md, test/rules/enemy-tez.test.ts
Change: docs/asbuilt/enemy-tez.md
Do:     1. Use five headings: Numbers, Brain, Look and sound, Performance, Differences. 2. Under Numbers and Brain write one or two lines each and copy the name of a test from test/rules/enemy-tez.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/enemy-tez.md beside test/rules/enemy-tez.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Under 25 lines.

### P043.25  Phase gate: Enemy: Tez Wala   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P043/spec.md, specs/P043/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P043/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

## Phase evidence

The numbers, three behaviours and appearances match test/rules/enemy-tez.test.ts. Mission 2 shows the distinctive blade and stripe. The runner kit in soldier-runner.ts is tested through rig reuse and 130 live ticks in valley-foes.test.ts. The first encounter and touch tip have three languages. The actual benchmark spread and sprite checks are in docs/asbuilt/enemy-tez.md.
