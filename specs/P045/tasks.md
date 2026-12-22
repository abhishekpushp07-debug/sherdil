Converged 2026-12-22

# P045 Enemy: Bunker Wala: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P045.01 [SOL] [T1] Check Bunker Wala numbers against the design
- [x] P045.02 [SOL] [T1] Test its health when it arrives
- [x] P045.03 [SOL] [T1] Test: it fires only inside its arc and range
- [x] P045.04 [SOL] [T1] Test: it takes one tenth damage while the soldier
- [x] P045.05 [SOL] [T1] Test its third rule
- [x] P045.06 [SOL] [T1] Test what it leaves behind
- [x] P045.07 [SOL] [T1] Test it against rocks and wire
- [x] P045.08 [SOL] [T1] Test the crowd rule
- [x] P045.09 [SOL] [T5] Make it readable without colour (repaired)
- [x] P045.10 [SOL] [T5] Check its sprite
- [x] P045.11 [SOL] [T1] Add its hit and fall rows
- [x] P045.12 [SOL] [T1] Map its sounds
- [x] P045.13 [SOL] [T1] Write its first-sight line (repaired)
- [x] P045.14 [SOL] [T1] Test its tip on the lose screen
- [x] P045.15 [SOL] [T1] Count it in the save
- [x] P045.16 [SOL] [T1] Check the medals that count it
- [x] P045.17 [SOL] [T1] Test where it appears
- [x] P045.18 [SOL] [T1] Test that the bot avoids it
- [x] P045.19 [ASTRA] [T5] Bench twelve stationary bunkers
- [x] P045.20 [SOL] [T1] Test its name is short enough
- [x] P045.21 [SOL] [T1] Check its health table
- [x] P045.22 [SOL] [T1] Run the izzat check
- [x] P045.23 [SOL] [T5] Regenerate its picture
- [x] P045.24 [SOL] [T5] Write the as-built note
- [x] P045.25 [SOL] [T2] Phase gate: Enemy: Bunker Wala

### P045.01  Check Bunker Wala numbers against the design   [SOL] [T1]
Goal:   A test proves the Bunker Wala's numbers in the code equal the design table.
Read:   src/core/data/enemies.ts
Change: test/rules/enemy-bunker.test.ts
Do:     1. Create test/rules/enemy-bunker.test.ts and write the test "bunker: numbers match design". 2. Read design/data.json in the test with JSON.parse (never open it yourself) and compare health, speed, radius, touch, josh and every attack field. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "bunker: numbers match design"
Expect: 1 pass, 0 fail
If stuck: The attack is a union: compare its kind first, then its own fields.

### P045.02  Test its health when it arrives   [SOL] [T1]
Goal:   A test proves a placed Bunker Wala uses the mission's placed-health scale.
Read:   src/core/foes.ts, src/core/data/missions.ts
Change: test/rules/enemy-bunker.test.ts
Do:     1. Write the test "bunker: health on arrival". 2. Create mission 10 and mission 20; assert its health is base x each mission's scale.hp. 3. Round the same way the code does.
Check:  npm run test:one -- "bunker: health on arrival"
Expect: 1 pass, 0 fail
If stuck: Tick 0 means "placed on the map" and uses scale.hp instead of growth.

### P045.03  Test: it fires only inside its arc and range   [SOL] [T1]
Goal:   A test proves the Bunker Wala fires only inside its arc and range.
Read:   src/core/foes.ts
Change: test/rules/enemy-bunker.test.ts
Do:     1. Write the test "bunker: brain one". 2. Soldier in front at 300 px: bullets appear. Soldier behind at 300 px: none. 3. Build the smallest world that shows it: one enemy, the soldier, no waves.
Check:  npm run test:one -- "bunker: brain one"
Expect: 1 pass, 0 fail
If stuck: Give the soldier huge health so he survives the test.

### P045.04  Test: it takes one tenth damage while the soldier   [SOL] [T1]
Goal:   A test proves the Bunker Wala takes one tenth damage while the soldier is in its arc.
Read:   src/core/foes.ts, src/core/combat.ts
Change: test/rules/enemy-bunker.test.ts
Do:     1. Write the test "bunker: brain two". 2. 100 damage from the front removes 10 health; from behind removes 100. 3. Keep the world empty of everything else.
Check:  npm run test:one -- "bunker: brain two"
Expect: 1 pass, 0 fail
If stuck: Read its case in updateEnemies before writing the numbers.

### P045.05  Test its third rule   [SOL] [T1]
Goal:   A test proves the Bunker Wala never moves and blocks the soldier.
Read:   src/core/foes.ts
Change: test/rules/enemy-bunker.test.ts
Do:     1. Write the test "bunker: brain three". 2. After 10 seconds its position is unchanged and the soldier cannot overlap it. 3. Use a fixed seed so the result never changes.
Check:  npm run test:one -- "bunker: brain three"
Expect: 1 pass, 0 fail
If stuck: If the rule depends on the mission, create that mission, not mission 1.

### P045.06  Test what it leaves behind   [SOL] [T1]
Goal:   A test proves a fallen Bunker Wala drops 20 josh and is counted once.
Read:   src/core/combat.ts
Change: test/rules/enemy-bunker.test.ts
Do:     1. Write the test "bunker: falls and is counted". 2. Kill one; assert stats.kills rose by 1, stats.byKind.bunker by 1, and a josh pick-up of value 20 lies there. 3. Assert a kill event was emitted with its position.
Check:  npm run test:one -- "bunker: falls and is counted"
Expect: 1 pass, 0 fail
If stuck: Hurting an enemy already at zero health must do nothing.

### P045.07  Test it against rocks and wire   [SOL] [T1]
Goal:   A test proves how the Bunker Wala deals with obstacles.
Read:   src/core/foes.ts, src/core/data/enemies.ts
Change: test/rules/enemy-bunker.test.ts
Do:     1. Write the test "bunker: obstacles". 2. Assert it never moves, whatever stands near it. 3. Assert it never leaves the map.
Check:  npm run test:one -- "bunker: obstacles"
Expect: 1 pass, 0 fail
If stuck: Push-out uses the sum of both radii.

### P045.08  Test the crowd rule   [SOL] [T1]
Goal:   A test proves the Bunker Wala is never pushed by a crowd.
Read:   src/core/foes.ts
Change: test/rules/enemy-bunker.test.ts
Do:     1. Write the test "bunker: crowd". 2. Spawn 20 foot soldiers on top of it and run 2 seconds; assert its position is unchanged. 3. Assert none was pushed outside the map.
Check:  npm run test:one -- "bunker: crowd"
Expect: 1 pass, 0 fail
If stuck: Separation moves each of a pair by half the overlap per tick; two enemies on exactly the same point have no direction to part in, so never spawn them so.

### P045.09  Make it readable without colour   [SOL] [T5]
Goal:   A player who cannot tell red from green can still see what the Bunker Wala is and what it is about to do.
Read:   src/render/draw.ts, design/animations.json
Change: src/render/draw.ts, tools/shots.ts
Do:     1. Find where the bunker barrel is drawn. 2. Make the barrel at least 4 px thick and long enough to show which way the bunker faces. 3. Change only drawing code in drawEnemy or drawWorld; the rules own the timing.
Check:  LOOK: run node tools/shots.ts frames 28 3, open out/fig/frame_m3_1.jpg; the bunker barrel clearly points one way
Expect: The bunker barrel clearly points one way
If stuck: Shape first, colour second: the cue must survive a grey screenshot.

### P045.10  Check its sprite   [SOL] [T5]
Goal:   The Bunker Wala on screen looks like its description: A ring of sandbags with a dark slit and a machine-gun barrel on one side.
Read:   src/render/draw.ts
Change: docs/asbuilt/enemy-bunker.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_bunker.png and compare with the description. 3. Write "matches" or the difference in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_bunker.png; it shows: A ring of sandbags with a dark slit and a machine-gun barrel on one side.
Expect: The sprite matches the description.
If stuck: No flag, sign or marking of any people may appear on an enemy.

### P045.11  Add its hit and fall rows   [SOL] [T1]
Goal:   The effects table says what a Bunker Wala shows when hit and when it falls.
Read:   design/effects.json, docs/IZZAT.md
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: bunker rows". 2. Add hit: white for 2 frames. Add fall: shrink and fade over 0.25 s. 3. Set blood to false: grey sparks, no stain.
Check:  npm run test:one -- "effects: bunker rows"
Expect: 1 pass, 0 fail
If stuck: Drones and bunkers never bleed; our own soldiers never bleed.

### P045.12  Map its sounds   [SOL] [T1]
Goal:   Every sound the Bunker Wala makes is a row in the sound map.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: bunker". 2. Add these rows for bunker to design/sound-map.json: burst = mg, fall = kill_big. 3. Assert each of those 2 rows exists with exactly that sound. 4. Assert every sound named exists in design/sfx.json.
Check:  npm run test:one -- "sound map: bunker"
Expect: 1 pass, 0 fail
If stuck: Looping sounds need a stop condition in the row.

### P045.13  Write its first-sight line   [SOL] [T1]
Goal:   The first time a player sees a Bunker Wala, one line tells him how to beat it.
Read:   src/core/data/strings.ts
Change: test/rules/design.test.ts
Do:     1. Write the test "strings: tut.enemy.bunker has three languages". 2. Check the live foe.bunker in Hinglish, Hindi and English, 70 characters at most. 3. Base it on: Walk round it.
Check:  npm run test:one -- "strings: tut.enemy.bunker"
Expect: 1 pass, 0 fail
If stuck: Strings do not change the rules: no golden test.

### P045.14  Test its tip on the lose screen   [SOL] [T1]
Goal:   A test proves that when the Bunker Wala did the most damage, the lose screen picks the tip for "bullet", the way this enemy hurts.
Read:   src/app/results.ts, src/core/data/strings.ts
Change: test/app/results.test.ts
Do:     1. Write the test "results: bunker tip". 2. Build a hurtBy record with 40 under bullet and 0 under the other four sources. 3. Assert tipKey(hurtBy) from src/app/result-loss.ts is "tip.bullet". 4. Assert the string tip.bullet has three non-empty languages.
Check:  npm run test:one -- "results: bunker tip"
Expect: 1 pass, 0 fail
If stuck: Tips are per damage source (touch, bullet, sniper, shell, rock), not per enemy: several enemies share one tip.

### P045.15  Count it in the save   [SOL] [T1]
Goal:   Lifetime kills of the Bunker Wala are kept in the save for medals.
Read:   src/app/progress.ts, docs/SAVE_FORMAT.md
Change: test/app/progress.test.ts
Do:     1. Write the test "progress: bunker kills are added to totals". 2. Apply a run result with 7 bunker kills to a new save. 3. Assert totals.byKind.bunker is 7 and total kills rose by 7.
Check:  npm run test:one -- "progress: bunker kills are added"
Expect: 1 pass, 0 fail
If stuck: Totals are added at mission end, win or lose.

### P045.16  Check the medals that count it   [SOL] [T1]
Goal:   A test proves the medals table holds the medal for the Bunker Wala: bunker_20, with its number and coins.
Read:   design/medals.json
Change: test/rules/design.test.ts
Do:     1. Write the test "medals: bunker medals". 2. Read design/medals.json in the test. 3. Assert the entry bunker_20 exists, its how line holds a number and its coins are above 0. 4. Do not write medal logic here: earning medals is built and tested in phase 81.
Check:  npm run test:one -- "medals: bunker medals"
Expect: 1 pass, 0 fail
If stuck: This pocket checks the table only; the counting code comes later.

### P045.17  Test where it appears   [SOL] [T1]
Goal:   A test proves the Bunker Wala appears in missions 3, 9, 10, 13, 17, 19, 20 and no others.
Read:   src/core/data/missions.ts
Change: test/rules/enemy-bunker.test.ts
Do:     1. Write the test "bunker: appears in the right missions". 2. Collect mission ids whose waves or placed lists name it. 3. Assert the list equals [3, 9, 10, 13, 17, 19, 20].
Check:  npm run test:one -- "bunker: appears in the right missions"
Expect: 1 pass, 0 fail
If stuck: Endless Mode is mission 21 and is checked separately.

### P045.18  Test that the bot avoids it   [SOL] [T1]
Goal:   The test player reacts to the Bunker Wala the way a careful person would.
Read:   src/core/bot.ts
Change: test/rules/enemy-bunker.test.ts
Do:     1. Write the test "bunker: the bot reacts". 2. Standing in the arc at 200 px, botMove points across the arc, not at the bunker. 3. Assert only the direction, not the exact numbers.
Check:  npm run test:one -- "bunker: the bot reacts"
Expect: 1 pass, 0 fail
If stuck: The bot is a test tool; do not make it smarter here.

### P045.19  Bench twelve stationary bunkers   [ASTRA] [T5]
Goal:   A map with twelve Bunker Walas keeps the rules under the time budget.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 1 60 --only bunker --count 12 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report.
Check:  LOOK: open docs/BASELINE.md; the Bunker Wala row shows most alive 12 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 12 alive, under 4 ms.
If stuck: The tool prints "most alive": if it is lower than asked, the run was too short to fill the map.

### P045.20  Test its name is short enough   [SOL] [T1]
Goal:   The name of the Bunker Wala is short enough for the first-sight panel in all three languages.
Read:   src/core/data/strings.ts
Change: test/rules/enemy-bunker.test.ts
Do:     1. Write the test "bunker: name is short". 2. Read STRINGS for the key enemy.bunker. 3. Assert each of the three entries is 16 characters or fewer; shorten the string if one is not.
Check:  npm run test:one -- "bunker: name is short"
Expect: 1 pass, 0 fail
If stuck: Count characters with the spread operator so Hindi marks are counted properly.

### P045.21  Check its health table   [SOL] [T1]
Goal:   Check the published base health and the placed mission scale for every minute.
Read:   src/core/foes.ts
Change: test/rules/enemy-bunker.test.ts
Do:     1. Write the test "bunker: health table". 2. For missions 3 and 20, minutes 0 to 6, compute the health the code would give. 3. Assert each equals base x scale.hp for placed ones.
Check:  npm run test:one -- "bunker: health table"
Expect: 1 pass, 0 fail
If stuck: Use Math.round exactly as spawn() does.

### P045.22  Run the izzat check   [SOL] [T1]
Goal:   Nothing about the Bunker Wala breaks the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: bunker is clean". 2. Check every string with bunker in its key against docs/DENY_WORDS.txt. 3. Assert its colours in draw.ts come only from the enemy colours in PAL.
Check:  npm run test:one -- "izzat: bunker is clean"
Expect: 1 pass, 0 fail
If stuck: The enemy is "dushman": no country, faith or community.

### P045.23  Regenerate its picture   [SOL] [T5]
Goal:   The rebuilt sprite of the Bunker Wala is sharp and centred, and the as-built note says so with a date.
Read:   tools/shots.ts
Change: docs/asbuilt/enemy-bunker.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_bunker.png at full size. 3. Note the date and "unchanged" or what changed in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_bunker.png; the picture is sharp and centred.
Expect: A sharp, centred sprite.
If stuck: Pictures are rebuilt, never stored in the repository.

### P045.24  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the Bunker Wala and what, if anything, differs from its design in docs/bible/enemy-bunker.md.
Read:   docs/asbuilt/enemy-bunker.md, test/rules/enemy-bunker.test.ts
Change: docs/asbuilt/enemy-bunker.md
Do:     1. Use five headings: Numbers, Brain, Look and sound, Performance, Differences. 2. Under Numbers and Brain write one or two lines each and copy the name of a test from test/rules/enemy-bunker.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/enemy-bunker.md beside test/rules/enemy-bunker.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Under 25 lines.

### P045.25  Phase gate: Enemy: Bunker Wala   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P045/spec.md, specs/P045/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P045/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

## Phase evidence

`test/rules/enemy-bunker.test.ts` checks numbers, firing arc, damage reduction, immobility and campaign placement. The mission 3 capture and sprite show the extended direction cue. The 3D geometry suite checks both sandbag courses and the forward tip. Both 720 × 1280 camera fixtures showed the correct three health bars with 16 scene calls after removing obstacles for inspection. See docs/asbuilt/enemy-bunker.md for the idle timing limit.
