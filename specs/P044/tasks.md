Converged 2026-12-22

# P044 Enemy: Bhaari Wala: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P044.01 [SOL] [T1] Check Bhaari Wala numbers against the design
- [x] P044.02 [SOL] [T1] Test its health when it arrives
- [x] P044.03 [SOL] [T1] Test: it walks straight at the soldier
- [x] P044.04 [SOL] [T1] Test: it hurts by touch at most once every
- [x] P044.05 [SOL] [T1] Test its third rule
- [x] P044.06 [SOL] [T1] Test what it leaves behind
- [x] P044.07 [SOL] [T1] Test it against rocks and wire
- [x] P044.08 [SOL] [T1] Test the crowd rule
- [x] P044.09 [SOL] [T5] Make it readable without colour
- [x] P044.10 [SOL] [T5] Check its sprite
- [x] P044.11 [SOL] [T1] Add its hit and fall rows
- [x] P044.12 [SOL] [T1] Map its sounds
- [x] P044.13 [SOL] [T1] Write its first-sight line (repaired)
- [x] P044.14 [SOL] [T1] Test its tip on the lose screen
- [x] P044.15 [SOL] [T1] Count it in the save
- [x] P044.16 [SOL] [T1] Check the medals that count it
- [x] P044.17 [SOL] [T1] Test where it appears
- [x] P044.18 [SOL] [T1] Test that the bot avoids it
- [x] P044.19 [ASTRA] [T5] Bench two hundred of them
- [x] P044.20 [SOL] [T1] Test its name is short enough
- [x] P044.21 [SOL] [T1] Check its health table
- [x] P044.22 [SOL] [T1] Run the izzat check
- [x] P044.23 [SOL] [T5] Regenerate its picture
- [x] P044.24 [SOL] [T5] Write the as-built note
- [x] P044.25 [SOL] [T2] Phase gate: Enemy: Bhaari Wala

### P044.01  Check Bhaari Wala numbers against the design   [SOL] [T1]
Goal:   A test proves the Bhaari Wala's numbers in the code equal the design table.
Read:   src/core/data/enemies.ts
Change: test/rules/enemy-bhaari.test.ts
Do:     1. Create test/rules/enemy-bhaari.test.ts and write the test "bhaari: numbers match design". 2. Read design/data.json in the test with JSON.parse (never open it yourself) and compare health, speed, radius, touch, josh and every attack field. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "bhaari: numbers match design"
Expect: 1 pass, 0 fail
If stuck: The attack is a union: compare its kind first, then its own fields.

### P044.02  Test its health when it arrives   [SOL] [T1]
Goal:   A test proves a Bhaari Wala has the right health for the minute it arrives.
Read:   src/core/foes.ts, src/core/data/missions.ts
Change: test/rules/enemy-bhaari.test.ts
Do:     1. Write the test "bhaari: health on arrival". 2. Spawn one at tick 1 and one at minute 2 on mission 10; assert base and base x (1 + growth x 2). 3. Round the same way the code does.
Check:  npm run test:one -- "bhaari: health on arrival"
Expect: 1 pass, 0 fail
If stuck: Tick 0 means "placed on the map" and uses scale.hp instead of growth.

### P044.03  Test: it walks straight at the soldier   [SOL] [T1]
Goal:   A test proves the Bhaari Wala walks straight at the soldier.
Read:   src/core/foes.ts
Change: test/rules/enemy-bhaari.test.ts
Do:     1. Write the test "bhaari: brain one". 2. After 1 second its distance to the soldier is smaller by its speed. 3. Build the smallest world that shows it: one enemy, the soldier, no waves.
Check:  npm run test:one -- "bhaari: brain one"
Expect: 1 pass, 0 fail
If stuck: Give the soldier huge health so he survives the test.

### P044.04  Test: it hurts by touch at most once every   [SOL] [T1]
Goal:   A test proves the Bhaari Wala hurts by touch at most once every 0.6 seconds.
Read:   src/core/foes.ts, src/core/combat.ts
Change: test/rules/enemy-bhaari.test.ts
Do:     1. Write the test "bhaari: brain two". 2. Hold it against the soldier for 3 seconds; assert 5 hits, not 90. 3. Keep the world empty of everything else.
Check:  npm run test:one -- "bhaari: brain two"
Expect: 1 pass, 0 fail
If stuck: Read its case in updateEnemies before writing the numbers.

### P044.05  Test its third rule   [SOL] [T1]
Goal:   A test proves the Bhaari Wala marches past on a bridge mission unless within 120 px.
Read:   src/core/foes.ts
Change: test/rules/enemy-bhaari.test.ts
Do:     1. Write the test "bhaari: brain three". 2. On mission 6 an enemy 300 px away walks south; one 100 px away turns on the soldier. 3. Use a fixed seed so the result never changes.
Check:  npm run test:one -- "bhaari: brain three"
Expect: 1 pass, 0 fail
If stuck: If the rule depends on the mission, create that mission, not mission 1.

### P044.06  Test what it leaves behind   [SOL] [T1]
Goal:   A test proves a fallen Bhaari Wala drops 5 josh and is counted once.
Read:   src/core/combat.ts
Change: test/rules/enemy-bhaari.test.ts
Do:     1. Write the test "bhaari: falls and is counted". 2. Kill one; assert stats.kills rose by 1, stats.byKind.bhaari by 1, and a josh pick-up of value 5 lies there. 3. On a bridge mission assert the josh went straight to the soldier.
Check:  npm run test:one -- "bhaari: falls and is counted"
Expect: 1 pass, 0 fail
If stuck: Hurting an enemy already at zero health must do nothing.

### P044.07  Test it against rocks and wire   [SOL] [T1]
Goal:   A test proves how the Bhaari Wala deals with obstacles.
Read:   src/core/foes.ts, src/core/data/enemies.ts
Change: test/rules/enemy-bhaari.test.ts
Do:     1. Write the test "bhaari: obstacles". 2. Walk it at a rock: it ends beside the rock, not inside. In wire its speed halves. 3. Assert it never leaves the map.
Check:  npm run test:one -- "bhaari: obstacles"
Expect: 1 pass, 0 fail
If stuck: Push-out uses the sum of both radii.

### P044.08  Test the crowd rule   [SOL] [T1]
Goal:   A test proves Bhaari Walas spread into a crowd instead of stacking.
Read:   src/core/foes.ts
Change: test/rules/enemy-bhaari.test.ts
Do:     1. Write the test "bhaari: crowd". 2. Spawn 20 on a ring of radius 6 px, never two on one point, and run 2 seconds. 3. Assert no two centres are closer than one radius and none was pushed outside the map.
Check:  npm run test:one -- "bhaari: crowd"
Expect: 1 pass, 0 fail
If stuck: Separation moves each of a pair by half the overlap per tick; two enemies on exactly the same point have no direction to part in, so never spawn them so.

### P044.09  Make it readable without colour   [SOL] [T5]
Goal:   A player who cannot tell red from green can still see what the Bhaari Wala is and what it is about to do.
Read:   src/render/draw.ts, design/animations.json
Change: src/render/draw.ts
Do:     1. Compare its outline width and size with the other walking enemies in drawEnemy. 2. Make sure its silhouette differs from the others by size and by the weapon line, not only by colour. 3. Change only drawing code in drawEnemy or drawWorld; the rules own the timing.
Check:  LOOK: run node tools/shots.ts frames 28 3, open out/fig/frame_m3_21.jpg; it can be told from the other walkers by shape alone
Expect: It can be told from the other walkers by shape alone
If stuck: Shape first, colour second: the cue must survive a grey screenshot.

### P044.10  Check its sprite   [SOL] [T5]
Goal:   The Bhaari Wala on screen looks like its description: Bigger body, dark armour ring, heavy gun. Shows a health bar once hurt.
Read:   src/render/draw.ts
Change: docs/asbuilt/enemy-bhaari.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_bhaari.png and compare with the description. 3. Write "matches" or the difference in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_bhaari.png; it shows: Bigger body, dark armour ring, heavy gun. Shows a health bar once hurt.
Expect: The sprite matches the description.
If stuck: No flag, sign or marking of any people may appear on an enemy.

### P044.11  Add its hit and fall rows   [SOL] [T1]
Goal:   The effects table says what a Bhaari Wala shows when hit and when it falls.
Read:   design/effects.json, docs/IZZAT.md
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: bhaari rows". 2. Add hit: white for 2 frames. Add fall: shrink and fade over 0.25 s. 3. Set blood to true: red spray and a stain.
Check:  npm run test:one -- "effects: bhaari rows"
Expect: 1 pass, 0 fail
If stuck: Drones and bunkers never bleed; our own soldiers never bleed.

### P044.12  Map its sounds   [SOL] [T1]
Goal:   Every sound the Bhaari Wala makes is a row in the sound map.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: bhaari". 2. Add these rows for bhaari to design/sound-map.json: fall = kill_big. 3. Assert each of those 1 rows exists with exactly that sound. 4. Assert every sound named exists in design/sfx.json.
Check:  npm run test:one -- "sound map: bhaari"
Expect: 1 pass, 0 fail
If stuck: Looping sounds need a stop condition in the row.

### P044.13  Write its first-sight line   [SOL] [T1]
Goal:   The first time a player sees a Bhaari Wala, one line tells him how to beat it.
Read:   src/core/data/strings.ts
Change: test/rules/design.test.ts
Do:     1. Write the test "strings: tut.enemy.bhaari has three languages". 2. Check the live foe.bhaari in Hinglish, Hindi and English, 70 characters at most. 3. Base it on: Sniper, grenade, or lead him away from the crowd.
Check:  npm run test:one -- "strings: tut.enemy.bhaari"
Expect: 1 pass, 0 fail
If stuck: Strings do not change the rules: no golden test.

### P044.14  Test its tip on the lose screen   [SOL] [T1]
Goal:   A test proves that when the Bhaari Wala did the most damage, the lose screen picks the tip for "touch", the way this enemy hurts.
Read:   src/app/results.ts, src/core/data/strings.ts
Change: test/app/results.test.ts
Do:     1. Write the test "results: bhaari tip". 2. Build a hurtBy record with 40 under touch and 0 under the other four sources. 3. Assert tipKey(hurtBy) from src/app/result-loss.ts is "tip.touch". 4. Assert the string tip.touch has three non-empty languages.
Check:  npm run test:one -- "results: bhaari tip"
Expect: 1 pass, 0 fail
If stuck: Tips are per damage source (touch, bullet, sniper, shell, rock), not per enemy: several enemies share one tip.

### P044.15  Count it in the save   [SOL] [T1]
Goal:   Lifetime kills of the Bhaari Wala are kept in the save for medals.
Read:   src/app/progress.ts, docs/SAVE_FORMAT.md
Change: test/app/progress.test.ts
Do:     1. Write the test "progress: bhaari kills are added to totals". 2. Apply a run result with 7 bhaari kills to a new save. 3. Assert totals.byKind.bhaari is 7 and total kills rose by 7.
Check:  npm run test:one -- "progress: bhaari kills are added"
Expect: 1 pass, 0 fail
If stuck: Totals are added at mission end, win or lose.

### P044.16  Check the medals that count it   [SOL] [T1]
Goal:   A test proves no medal in the table counts the Bhaari Wala, so nobody adds one by accident.
Read:   design/medals.json
Change: test/rules/design.test.ts
Do:     1. Write the test "medals: bhaari medals". 2. Read design/medals.json in the test. 3. Verify the authored medal bhaari_100 for 100 heavies and 200 coins. 4. Do not write medal logic here: earning medals is built and tested in phase 81.
Check:  npm run test:one -- "medals: bhaari medals"
Expect: 1 pass, 0 fail
If stuck: This pocket checks the table only; the counting code comes later.

### P044.17  Test where it appears   [SOL] [T1]
Goal:   A test proves the Bhaari Wala appears in missions 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20 and no others.
Read:   src/core/data/missions.ts
Change: test/rules/enemy-bhaari.test.ts
Do:     1. Write the test "bhaari: appears in the right missions". 2. Collect mission ids whose waves or placed lists name it. 3. Assert the list equals [3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20].
Check:  npm run test:one -- "bhaari: appears in the right missions"
Expect: 1 pass, 0 fail
If stuck: Endless Mode is mission 21 and is checked separately.

### P044.18  Test that the bot avoids it   [SOL] [T1]
Goal:   The test player reacts to the Bhaari Wala the way a careful person would.
Read:   src/core/bot.ts
Change: test/rules/enemy-bhaari.test.ts
Do:     1. Write the test "bhaari: the bot reacts". 2. With one 60 px to the east and nothing else, botMove points west. 3. Assert only the direction, not the exact numbers.
Check:  npm run test:one -- "bhaari: the bot reacts"
Expect: 1 pass, 0 fail
If stuck: The bot is a test tool; do not make it smarter here.

### P044.19  Bench two hundred of them   [ASTRA] [T5]
Goal:   Two hundred Bhaari Walas at once keep the rules under the time budget.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 1 60 --only bhaari --count 200 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report.
Check:  LOOK: open docs/BASELINE.md; the Bhaari Wala row shows most alive 200 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 200 alive, under 4 ms.
If stuck: The tool prints "most alive": if it is lower than asked, the run was too short to fill the map.

### P044.20  Test its name is short enough   [SOL] [T1]
Goal:   The name of the Bhaari Wala is short enough for the first-sight panel in all three languages.
Read:   src/core/data/strings.ts
Change: test/rules/enemy-bhaari.test.ts
Do:     1. Write the test "bhaari: name is short". 2. Read STRINGS for the key enemy.bhaari. 3. Assert each of the three entries is 16 characters or fewer; shorten the string if one is not.
Check:  npm run test:one -- "bhaari: name is short"
Expect: 1 pass, 0 fail
If stuck: Count characters with the spread operator so Hindi marks are counted properly.

### P044.21  Check its health table   [SOL] [T1]
Goal:   A test proves the health of the Bhaari Wala by minute equals the hpTable in design/data.json.
Read:   src/core/foes.ts
Change: test/rules/enemy-bhaari.test.ts
Do:     1. Write the test "bhaari: health table". 2. For missions 3 and 20, minutes 0 to 6, compute the health the code would give. 3. Assert each equals the hpTable in design/data.json.
Check:  npm run test:one -- "bhaari: health table"
Expect: 1 pass, 0 fail
If stuck: Use Math.round exactly as spawn() does.

### P044.22  Run the izzat check   [SOL] [T1]
Goal:   Nothing about the Bhaari Wala breaks the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: bhaari is clean". 2. Check every string with bhaari in its key against docs/DENY_WORDS.txt. 3. Assert its colours in draw.ts come only from the enemy colours in PAL.
Check:  npm run test:one -- "izzat: bhaari is clean"
Expect: 1 pass, 0 fail
If stuck: The enemy is "dushman": no country, faith or community.

### P044.23  Regenerate its picture   [SOL] [T5]
Goal:   The rebuilt sprite of the Bhaari Wala is sharp and centred, and the as-built note says so with a date.
Read:   tools/shots.ts
Change: docs/asbuilt/enemy-bhaari.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_bhaari.png at full size. 3. Note the date and "unchanged" or what changed in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_bhaari.png; the picture is sharp and centred.
Expect: A sharp, centred sprite.
If stuck: Pictures are rebuilt, never stored in the repository.

### P044.24  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the Bhaari Wala and what, if anything, differs from its design in docs/bible/enemy-bhaari.md.
Read:   docs/asbuilt/enemy-bhaari.md, test/rules/enemy-bhaari.test.ts
Change: docs/asbuilt/enemy-bhaari.md
Do:     1. Use five headings: Numbers, Brain, Look and sound, Performance, Differences. 2. Under Numbers and Brain write one or two lines each and copy the name of a test from test/rules/enemy-bhaari.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/enemy-bhaari.md beside test/rules/enemy-bhaari.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Under 25 lines.

### P044.25  Phase gate: Enemy: Bhaari Wala   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P044/spec.md, specs/P044/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P044/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

## Phase evidence

The design numbers, three brain checks and mission list pass in test/rules/enemy-bhaari.test.ts. Heavy shoulder plates and equipment stand out in the 3D comparison. The second sprite export matched the first. A damaged heavy has a health bar both overhead and in the two 3D views, covered by test/app/valley-enemy-health.test.ts. The three simulation timings and published medal exception are recorded in docs/asbuilt/enemy-bhaari.md.
