Converged 2026-12-22

# P048 Enemy: Drone: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P048.01 [SOL] [T1] Check Drone numbers against the design
- [x] P048.02 [SOL] [T1] Test its health when it arrives
- [x] P048.03 [SOL] [T1] Test: it flies over obstacles
- [x] P048.04 [SOL] [T1] Test: it stops, warns and explodes
- [x] P048.05 [SOL] [T1] Test its third rule
- [x] P048.06 [SOL] [T1] Test what it leaves behind
- [x] P048.07 [SOL] [T1] Test it against rocks and wire
- [x] P048.08 [SOL] [T1] Test the crowd rule
- [x] P048.09 [SOL] [T5] Make it readable without colour (repaired)
- [x] P048.10 [SOL] [T5] Check its sprite
- [x] P048.11 [SOL] [T1] Add its hit and fall rows
- [x] P048.12 [SOL] [T1] Map its sounds
- [x] P048.13 [SOL] [T1] Write its first-sight line (repaired)
- [x] P048.14 [SOL] [T1] Test its tip on the lose screen
- [x] P048.15 [SOL] [T1] Count it in the save
- [x] P048.16 [SOL] [T1] Check the medals that count it
- [x] P048.17 [SOL] [T1] Test where it appears
- [x] P048.18 [SOL] [T1] Test that the bot avoids it
- [x] P048.19 [ASTRA] [T5] Bench two hundred of them
- [x] P048.20 [SOL] [T1] Test its name is short enough
- [x] P048.21 [SOL] [T1] Check its health table
- [x] P048.22 [SOL] [T1] Run the izzat check
- [x] P048.23 [SOL] [T5] Regenerate its picture
- [x] P048.24 [SOL] [T5] Write the as-built note
- [x] P048.25 [SOL] [T2] Phase gate: Enemy: Drone

### P048.01  Check Drone numbers against the design   [SOL] [T1]
Goal:   A test proves the Drone's numbers in the code equal the design table.
Read:   src/core/data/enemies.ts
Change: test/rules/enemy-drone.test.ts
Do:     1. Create test/rules/enemy-drone.test.ts and write the test "drone: numbers match design". 2. Read design/data.json in the test with JSON.parse (never open it yourself) and compare health, speed, radius, touch, josh and every attack field. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "drone: numbers match design"
Expect: 1 pass, 0 fail
If stuck: The attack is a union: compare its kind first, then its own fields.

### P048.02  Test its health when it arrives   [SOL] [T1]
Goal:   A test proves a Drone has the right health for the minute it arrives.
Read:   src/core/foes.ts, src/core/data/missions.ts
Change: test/rules/enemy-drone.test.ts
Do:     1. Write the test "drone: health on arrival". 2. Spawn one at tick 1 and one at minute 2 on mission 10; assert base and base x (1 + growth x 2). 3. Round the same way the code does.
Check:  npm run test:one -- "drone: health on arrival"
Expect: 1 pass, 0 fail
If stuck: Tick 0 means "placed on the map" and uses scale.hp instead of growth.

### P048.03  Test: it flies over obstacles   [SOL] [T1]
Goal:   A test proves the Drone flies over obstacles.
Read:   src/core/foes.ts
Change: test/rules/enemy-drone.test.ts
Do:     1. Write the test "drone: brain one". 2. Put a rock between it and the soldier; it crosses the rock without sliding round. 3. Build the smallest world that shows it: one enemy, the soldier, no waves.
Check:  npm run test:one -- "drone: brain one"
Expect: 1 pass, 0 fail
If stuck: Give the soldier huge health so he survives the test.

### P048.04  Test: it stops, warns and explodes   [SOL] [T1]
Goal:   A test proves the Drone stops, warns and explodes.
Read:   src/core/foes.ts, src/core/combat.ts
Change: test/rules/enemy-drone.test.ts
Do:     1. Write the test "drone: brain two". 2. At 64 px it stops and a blast with a 0.8 s fuse appears on itself; then it is gone. 3. Keep the world empty of everything else.
Check:  npm run test:one -- "drone: brain two"
Expect: 1 pass, 0 fail
If stuck: Read its case in updateEnemies before writing the numbers.

### P048.05  Test its third rule   [SOL] [T1]
Goal:   A test proves the Drone can be shot down first.
Read:   src/core/foes.ts
Change: test/rules/enemy-drone.test.ts
Do:     1. Write the test "drone: brain three". 2. Kill it at 200 px; no blast is ever created and 2 josh drop. 3. Use a fixed seed so the result never changes.
Check:  npm run test:one -- "drone: brain three"
Expect: 1 pass, 0 fail
If stuck: If the rule depends on the mission, create that mission, not mission 1.

### P048.06  Test what it leaves behind   [SOL] [T1]
Goal:   A test proves a fallen Drone drops 2 josh and is counted once.
Read:   src/core/combat.ts
Change: test/rules/enemy-drone.test.ts
Do:     1. Write the test "drone: falls and is counted". 2. Kill one; assert stats.kills rose by 1, stats.byKind.drone by 1, and a josh pick-up of value 2 lies there. 3. On a bridge mission assert the josh went straight to the soldier.
Check:  npm run test:one -- "drone: falls and is counted"
Expect: 1 pass, 0 fail
If stuck: Hurting an enemy already at zero health must do nothing.

### P048.07  Test it against rocks and wire   [SOL] [T1]
Goal:   A test proves how the Drone deals with obstacles.
Read:   src/core/foes.ts, src/core/data/enemies.ts
Change: test/rules/enemy-drone.test.ts
Do:     1. Write the test "drone: obstacles". 2. Fly it at a rock and through wire: its path and speed do not change. 3. Assert it never leaves the map.
Check:  npm run test:one -- "drone: obstacles"
Expect: 1 pass, 0 fail
If stuck: Push-out uses the sum of both radii.

### P048.08  Test the crowd rule   [SOL] [T1]
Goal:   A test proves Drones spread into a crowd instead of stacking.
Read:   src/core/foes.ts
Change: test/rules/enemy-drone.test.ts
Do:     1. Write the test "drone: crowd". 2. Spawn 20 on a ring of radius 6 px, never two on one point, and run 2 seconds. 3. Assert no two centres are closer than one radius and none was pushed outside the map.
Check:  npm run test:one -- "drone: crowd"
Expect: 1 pass, 0 fail
If stuck: Separation moves each of a pair by half the overlap per tick; two enemies on exactly the same point have no direction to part in, so never spawn them so.

### P048.09  Make it readable without colour   [SOL] [T5]
Goal:   A player who cannot tell red from green can still see what the Drone is and what it is about to do.
Read:   src/render/draw.ts, design/animations.json
Change: src/render/draw.ts, src/render/primitives.ts
Do:     1. Find the drone case in drawEnemy and its warning circle in drawWorld. 2. Turn its centre light on while armed and keep the circle outline 3 px wide. 3. Change only drawing code in drawEnemy or drawWorld; the rules own the timing.
Check:  LOOK: run node tools/shots.ts frames 12 11, open out/fig/frame_m11_5.jpg; an armed drone shows a lit centre inside an outlined circle
Expect: An armed drone shows a lit centre inside an outlined circle
If stuck: Shape first, colour second: the cue must survive a grey screenshot.

### P048.10  Check its sprite   [SOL] [T5]
Goal:   The Drone on screen looks like its description: A small dark X with four rotors and a shadow underneath.
Read:   src/render/draw.ts
Change: docs/asbuilt/enemy-drone.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_drone.png and compare with the description. 3. Write "matches" or the difference in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_drone.png; it shows: A small dark X with four rotors and a shadow underneath.
Expect: The sprite matches the description.
If stuck: No flag, sign or marking of any people may appear on an enemy.

### P048.11  Add its hit and fall rows   [SOL] [T1]
Goal:   The effects table says what a Drone shows when hit and when it falls.
Read:   design/effects.json, docs/IZZAT.md
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: drone rows". 2. Add hit: white for 2 frames. Add fall: shrink and fade over 0.25 s. 3. Set blood to false: grey sparks, no stain.
Check:  npm run test:one -- "effects: drone rows"
Expect: 1 pass, 0 fail
If stuck: Drones and bunkers never bleed; our own soldiers never bleed.

### P048.12  Map its sounds   [SOL] [T1]
Goal:   Every sound the Drone makes is a row in the sound map.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: drone". 2. Add these rows for drone to design/sound-map.json: near = drone, arm = warn, burst = boom. 3. Assert each of those 3 rows exists with exactly that sound. 4. Assert every sound named exists in design/sfx.json.
Check:  npm run test:one -- "sound map: drone"
Expect: 1 pass, 0 fail
If stuck: Looping sounds need a stop condition in the row.

### P048.13  Write its first-sight line   [SOL] [T1]
Goal:   The first time a player sees a Drone, one line tells him how to beat it.
Read:   src/core/data/strings.ts
Change: test/rules/design.test.ts
Do:     1. Write the test "strings: tut.enemy.drone has three languages". 2. Check the live foe.drone in Hinglish, Hindi and English, 70 characters at most. 3. Base it on: Shoot it on the way in (9 health), or step out of its circle.
Check:  npm run test:one -- "strings: tut.enemy.drone"
Expect: 1 pass, 0 fail
If stuck: Strings do not change the rules: no golden test.

### P048.14  Test its tip on the lose screen   [SOL] [T1]
Goal:   A test proves that when the Drone did the most damage, the lose screen picks the tip for "shell", the way this enemy hurts.
Read:   src/app/results.ts, src/core/data/strings.ts
Change: test/app/results.test.ts
Do:     1. Write the test "results: drone tip". 2. Build a hurtBy record with 40 under shell and 0 under the other four sources. 3. Assert tipKey(hurtBy) from src/app/result-loss.ts is "tip.shell". 4. Assert the string tip.shell has three non-empty languages.
Check:  npm run test:one -- "results: drone tip"
Expect: 1 pass, 0 fail
If stuck: Tips are per damage source (touch, bullet, sniper, shell, rock), not per enemy: several enemies share one tip.

### P048.15  Count it in the save   [SOL] [T1]
Goal:   Lifetime kills of the Drone are kept in the save for medals.
Read:   src/app/progress.ts, docs/SAVE_FORMAT.md
Change: test/app/progress.test.ts
Do:     1. Write the test "progress: drone kills are added to totals". 2. Apply a run result with 7 drone kills to a new save. 3. Assert totals.byKind.drone is 7 and total kills rose by 7.
Check:  npm run test:one -- "progress: drone kills are added"
Expect: 1 pass, 0 fail
If stuck: Totals are added at mission end, win or lose.

### P048.16  Check the medals that count it   [SOL] [T1]
Goal:   A test proves the medals table holds the medal for the Drone: drone_100, with its number and coins.
Read:   design/medals.json
Change: test/rules/design.test.ts
Do:     1. Write the test "medals: drone medals". 2. Read design/medals.json in the test. 3. Assert the entry drone_100 exists, its how line holds a number and its coins are above 0. 4. Do not write medal logic here: earning medals is built and tested in phase 81.
Check:  npm run test:one -- "medals: drone medals"
Expect: 1 pass, 0 fail
If stuck: This pocket checks the table only; the counting code comes later.

### P048.17  Test where it appears   [SOL] [T1]
Goal:   A test proves the Drone appears in missions 11, 13, 15, 16, 17, 18, 20 and no others.
Read:   src/core/data/missions.ts
Change: test/rules/enemy-drone.test.ts
Do:     1. Write the test "drone: appears in the right missions". 2. Collect mission ids whose waves or placed lists name it. 3. Assert the list equals [11, 13, 15, 16, 17, 18, 20].
Check:  npm run test:one -- "drone: appears in the right missions"
Expect: 1 pass, 0 fail
If stuck: Endless Mode is mission 21 and is checked separately.

### P048.18  Test that the bot avoids it   [SOL] [T1]
Goal:   The test player reacts to the Drone the way a careful person would.
Read:   src/core/bot.ts
Change: test/rules/enemy-drone.test.ts
Do:     1. Write the test "drone: the bot reacts". 2. With a drone 100 px east, botMove points west. 3. Assert only the direction, not the exact numbers.
Check:  npm run test:one -- "drone: the bot reacts"
Expect: 1 pass, 0 fail
If stuck: The bot is a test tool; do not make it smarter here.

### P048.19  Bench two hundred of them   [ASTRA] [T5]
Goal:   Two hundred Drones at once keep the rules under the time budget.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 1 60 --only drone --count 200 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report.
Check:  LOOK: open docs/BASELINE.md; the Drone row shows most alive 200 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 200 alive, under 4 ms.
If stuck: The tool prints "most alive": if it is lower than asked, the run was too short to fill the map.

### P048.20  Test its name is short enough   [SOL] [T1]
Goal:   The name of the Drone is short enough for the first-sight panel in all three languages.
Read:   src/core/data/strings.ts
Change: test/rules/enemy-drone.test.ts
Do:     1. Write the test "drone: name is short". 2. Read STRINGS for the key enemy.drone. 3. Assert each of the three entries is 16 characters or fewer; shorten the string if one is not.
Check:  npm run test:one -- "drone: name is short"
Expect: 1 pass, 0 fail
If stuck: Count characters with the spread operator so Hindi marks are counted properly.

### P048.21  Check its health table   [SOL] [T1]
Goal:   A test proves the health of the Drone by minute equals the hpTable in design/data.json.
Read:   src/core/foes.ts
Change: test/rules/enemy-drone.test.ts
Do:     1. Write the test "drone: health table". 2. For missions 11 and 20, minutes 0 to 6, compute the health the code would give. 3. Assert each equals the hpTable in design/data.json.
Check:  npm run test:one -- "drone: health table"
Expect: 1 pass, 0 fail
If stuck: Use Math.round exactly as spawn() does.

### P048.22  Run the izzat check   [SOL] [T1]
Goal:   Nothing about the Drone breaks the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: drone is clean". 2. Check every string with drone in its key against docs/DENY_WORDS.txt. 3. Assert its colours in draw.ts come only from the enemy colours in PAL.
Check:  npm run test:one -- "izzat: drone is clean"
Expect: 1 pass, 0 fail
If stuck: The enemy is "dushman": no country, faith or community.

### P048.23  Regenerate its picture   [SOL] [T5]
Goal:   The rebuilt sprite of the Drone is sharp and centred, and the as-built note says so with a date.
Read:   tools/shots.ts
Change: docs/asbuilt/enemy-drone.md
Do:     1. Run node tools/shots.ts sprites. 2. Open out/fig/spr_enemy_drone.png at full size. 3. Note the date and "unchanged" or what changed in the as-built file.
Check:  LOOK: open out/fig/spr_enemy_drone.png; the picture is sharp and centred.
Expect: A sharp, centred sprite.
If stuck: Pictures are rebuilt, never stored in the repository.

### P048.24  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the Drone and what, if anything, differs from its design in docs/bible/enemy-drone.md.
Read:   docs/asbuilt/enemy-drone.md, test/rules/enemy-drone.test.ts
Change: docs/asbuilt/enemy-drone.md
Do:     1. Use five headings: Numbers, Brain, Look and sound, Performance, Differences. 2. Under Numbers and Brain write one or two lines each and copy the name of a test from test/rules/enemy-drone.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/enemy-drone.md beside test/rules/enemy-drone.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Under 25 lines.

### P048.25  Phase gate: Enemy: Drone   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P048/spec.md, specs/P048/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P048/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

## Phase evidence

The numbers, three flight and arming tests and appearance list in test/rules/enemy-drone.test.ts cover missions 11, 13, 15–18 and 20. The overhead frame at tick 2703, a WebGL snow fixture and the 3D lamp test verify the centre light and ring. The two crouching gun crew now share one carriage mesh, covered by test/app/objects.test.ts.
