Converged 2026-12-22

# P031 Weapon: INSAS: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P031.01 [SOL] [T1] Check INSAS numbers against the design
- [x] P031.02 [SOL] [T1] Test the level 1 firing pattern
- [x] P031.03 [SOL] [T1] Test the level 8 firing pattern
- [x] P031.04 [SOL] [T1] Test that it waits when nothing is near
- [x] P031.05 [SOL] [T1] Test range and the night limit
- [x] P031.06 [SOL] [T1] Test that a round stops after its pierce count
- [x] P031.07 [SOL] [T1] Test Gussa, Goli and carrying
- [x] P031.26 [SOL] [T1] Measure one target separately from the three-target range
- [x] P031.08 [SOL] [T5] Measure real damage per second
- [x] P031.09 [SOL] [T5] Draw the card icon
- [x] P031.10 [SOL] [T5] Draw the small slot icon
- [x] P031.11 [SOL] [T1] Check its cards level by level
- [x] P031.12 [SOL] [T1] Describe the firing effect as data
- [x] P031.13 [SOL] [T1] Describe the hit effect as data
- [x] P031.14 [SOL] [T1] Map the firing sound
- [x] P031.15 [SOL] [T1] Map the impact sound
- [x] P031.16 [SOL] [T1] Decide the vibration
- [x] P031.17 [SOL] [T1] Write the unlock popup row
- [x] P031.18 [SOL] [T1] Write the first-time hint (repaired)
- [x] P031.19 [SOL] [T1] Check damage is counted by weapon
- [x] P031.20 [SOL] [T1] Check seconds-to-kill
- [x] P031.27 [ASTRA] [T3] Avoid repeating enemy-definition lookups for every pair
- [x] P031.21 [ASTRA] [T5] Bench it in a crowd
- [x] P031.28 [SOL] [T1] Capture a single non-piercing tracer before it disappears
- [x] P031.22 [SOL] [T5] Look at the range pictures
- [x] P031.23 [SOL] [T5] Write the as-built note
- [x] P031.24 [SOL] [T1] Run the izzat check on new text
- [x] P031.25 [SOL] [T2] Phase gate: Weapon: INSAS

### P031.01  Check INSAS numbers against the design   [SOL] [T1]
Goal:   A test proves all eight levels of the INSAS in the code equal the design table.
Read:   src/core/data/arsenal.ts
Change: test/rules/weapon-insas.test.ts
Do:     1. Create test/rules/weapon-insas.test.ts and write the test "insas: levels match design". 2. Compare damage, cooldown, count, area and pierce for levels 1 to 8. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "insas: levels match design"
Expect: 1 pass, 0 fail
If stuck: The test reads design/data.json with JSON.parse; never open that file yourself, it is one very long line. Its weapons are a list: find the id.

### P031.02  Test the level 1 firing pattern   [SOL] [T1]
Goal:   A test proves that one trigger at level 1 makes 1 bullet aimed at the nearest dummy.
Read:   tools/range.ts, src/core/combat.ts
Change: test/rules/weapon-insas.test.ts
Do:     1. Write the test "insas: level 1 pattern" using the firing range helper from tools/range.ts. 2. Step the world until the first fire event, then count what was created. 3. Assert it is 1 bullet aimed at the nearest dummy.
Check:  npm run test:one -- "insas: level 1 pattern"
Expect: 1 pass, 0 fail
If stuck: Dummies must not move or hurt the soldier, or the numbers drift.

### P031.03  Test the level 8 firing pattern   [SOL] [T1]
Goal:   A test proves that one trigger at level 8 makes 3 bullets side by side, each piercing 3 enemies.
Read:   tools/range.ts, src/core/combat.ts
Change: test/rules/weapon-insas.test.ts
Do:     1. Write the test "insas: level 8 pattern". 2. Set the weapon to level 8 on the firing range and step to the first fire event. 3. Assert it is 3 bullets side by side, each piercing 3 enemies.
Check:  npm run test:one -- "insas: level 8 pattern"
Expect: 1 pass, 0 fail
If stuck: Level is 1-based; the table index is level minus one.

### P031.04  Test that it waits when nothing is near   [SOL] [T1]
Goal:   A test proves the INSAS does not waste its cooldown on an empty field.
Read:   src/core/combat.ts
Change: test/rules/weapon-insas.test.ts
Do:     1. Write the test "insas: waits with no target". 2. Run 2 seconds with no dummies and assert no shot, blast or rail was made. 3. Add one dummy in range and assert it fires within 0.2 seconds.
Check:  npm run test:one -- "insas: waits with no target"
Expect: 1 pass, 0 fail
If stuck: With no target the cooldown is set to 0.1 s, not to the full value.

### P031.05  Test range and the night limit   [SOL] [T1]
Goal:   A test proves the INSAS cannot aim beyond its range or beyond what the soldier can see.
Read:   tools/range.ts, src/core/combat.ts, src/core/data/missions.ts
Change: test/rules/weapon-insas.test.ts
Do:     1. Write the test "insas: range and night limit". 2. Place one dummy just outside 400 px and assert it is never hurt. 3. Repeat on mission 5 with the dummy at 300 px and no flare; assert it is not targeted.
Check:  npm run test:one -- "insas: range and night limit"
Expect: 1 pass, 0 fail
If stuck: Vision comes from vision(world); set goal.flare to 0 so the night is dark.

### P031.06  Test that a round stops after its pierce count   [SOL] [T1]
Goal:   A test proves the one behaviour that makes this weapon different from the others.
Read:   src/core/combat.ts
Change: test/rules/weapon-insas.test.ts
Do:     1. Write the test "insas: a round stops after piercing". 2. Line up four dummies; at level 1 only the first is hurt, at level 8 the first four are. 3. Use the firing range so nothing else interferes.
Check:  npm run test:one -- "insas: a round stops after piercing"
Expect: 1 pass, 0 fail
If stuck: Read the case for this pattern in combat.fire before writing the assertion.

### P031.07  Test Gussa, Goli and carrying   [SOL] [T1]
Goal:   A test proves the three rate changes apply to the INSAS.
Read:   src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/weapon-insas.test.ts
Do:     1. Write the test "insas: rate changes". 2. Count triggers in 10 seconds: normal, with gussa, with goli, and while carrying. 3. Assert the counts are about x1, x2, x1.5 and x0.5, within one trigger.
Check:  npm run test:one -- "insas: rate changes"
Expect: 1 pass, 0 fail
If stuck: Gussa also doubles damage; assert that separately on one hit.

### P031.08  Measure real damage per second   [SOL] [T5]
Goal:   The measured output of the INSAS on one dummy is written down for levels 1 and 8.
Read:   tools/range.ts
Change: docs/asbuilt/weapon-insas.md
Do:     1. Run node tools/range.ts insas 1 and node tools/range.ts insas 8. 2. Write both numbers in docs/asbuilt/weapon-insas.md beside the table values 21 and 360. 3. If either is more than 15 percent off, stop and report; do not tune.
Check:  LOOK: run node tools/range.ts insas 8 and open docs/asbuilt/weapon-insas.md; the number printed equals the level 8 row in the file, within 15 percent of 360.
Expect: The printed number matches the file and is within 15 percent of the table.
If stuck: Area weapons hit several dummies; the tool must report damage on ONE dummy.

### P031.09  Draw the card icon   [SOL] [T5]
Goal:   The INSAS has a 96 x 96 icon drawn by code that reads clearly at a glance.
Read:   src/render/icons.ts, src/render/draw.ts
Change: src/render/icons.ts
Do:     1. Add the case "insas" to drawIcon in src/render/icons.ts, before the default case. 2. Use only circles, boxes and lines from draw.ts and colours from PAL, sized relative to the size argument. 3. Keep the shape different from the other six weapons even in grey.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the INSAS icon is clear and unlike the others.
Expect: One clear icon, no image file added.
If stuck: No text inside icons: they must work in three languages.

### P031.10  Draw the small slot icon   [SOL] [T5]
Goal:   The INSAS icon stays readable at 40 x 40, the size the HUD weapon row uses.
Read:   src/render/icons.ts
Change: src/render/icons.ts
Do:     1. Check the insas case at size 40: the sheet from tools/shots.ts shows it under the large one. 2. Make every line width at least 2 px at that size by using Math.max(2, size * k). 3. Leave room at the right for the level number, which the HUD draws beside the icon.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the small INSAS icon is readable at 40 px.
Expect: A readable 40 px icon.
If stuck: Do not scale the canvas; draw with size-relative numbers.

### P031.11  Check its cards level by level   [SOL] [T1]
Goal:   A test proves the INSAS cards: level 1 shows the first-time line card.insas, and the level 8 card lists exactly what changes from level 7: damage 22 to 24, cooldown 0.23 to 0.2.
Read:   src/app/cards.ts, src/core/data/arsenal.ts
Change: src/app/cards.ts, test/rules/weapon-insas.test.ts
Do:     1. Write the test "insas: card text shows the change". 2. Call describe() from src/app/cards.ts for a first pick of insas; assert its text key is card.insas. 3. Call it for the step from level 7 to 8. 4. Assert its number rows are exactly: damage 22 to 24, cooldown 0.23 to 0.2. 5. If either fails, fix src/app/cards.ts, not the weapon table.
Check:  npm run test:one -- "insas: card text shows the change"
Expect: 1 pass, 0 fail
If stuck: Numbers come from the table at run time; never type them into strings.

### P031.12  Describe the firing effect as data   [SOL] [T1]
Goal:   The look of the INSAS when it fires is one row of data the effects engine can read: a streak.
Read:   docs/bible/weapon-insas.md, src/render/draw.ts
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: insas has a fire row". 2. Add a row for insas to the fire list in design/effects.json with kind "streak", colour, size in px and life in seconds. 3. Take colour, size and life from the Look line in docs/bible/weapon-insas.md; the colour must be a key of PAL. 4. Assert the row has kind "streak", a colour that is a PAL key, and size and life above 0.
Check:  npm run test:one -- "effects: insas has a fire row"
Expect: 1 pass, 0 fail
If stuck: Colours are PAL names, never hex codes, so skins can change them.

### P031.13  Describe the hit effect as data   [SOL] [T1]
Goal:   What an enemy shows when the INSAS hits it is one row of data: a white flash for 2 frames and a push of 2 px.
Read:   design/effects.json, design/animations.json
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: insas has a hit row". 2. Add a row for insas to the hit list in design/effects.json: flash "white", flashFrames 2, push 2. 3. Add blast false: this weapon makes no blast. 4. Assert flashFrames is 2, push is 2 and blast is false.
Check:  npm run test:one -- "effects: insas has a hit row"
Expect: 1 pass, 0 fail
If stuck: Blood is not part of this row; it belongs to the enemy that falls.

### P031.14  Map the firing sound   [SOL] [T1]
Goal:   The INSAS firing is tied to the sound "fire" in the sound map.
Read:   design/sfx.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: insas fire". 2. Add the row weapon insas, event fire, sound fire to design/sound-map.json. 3. Assert that row exists and reads "fire", and that a sound of that name exists in design/sfx.json.
Check:  npm run test:one -- "sound map: insas fire"
Expect: 1 pass, 0 fail
If stuck: The engine that plays it comes in phase 76; here only the row and its test.

### P031.15  Map the impact sound   [SOL] [T1]
Goal:   The sound map says what plays when the INSAS lands: none.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: insas impact". 2. Add the row for insas impact with the value "none" to design/sound-map.json. 3. Assert the row reads "none": a bullet has no landing sound because the kill sound covers it.
Check:  npm run test:one -- "sound map: insas impact"
Expect: 1 pass, 0 fail
If stuck: The row must exist even when the value is "none", so that nobody adds a sound later by guesswork.

### P031.16  Decide the vibration   [SOL] [T1]
Goal:   The vibration table says how the INSAS shakes the phone: none.
Read:   design/sfx.json
Change: design/haptics.json, test/rules/design.test.ts
Do:     1. Write the test "haptics: insas row". 2. Add the row for insas with the value "none" to design/haptics.json. 3. Assert the row reads "none". The rule: none for bullets and blades, light for grenade and mortar, medium for the Bofors.
Check:  npm run test:one -- "haptics: insas row"
Expect: 1 pass, 0 fail
If stuck: Vibration must respect the Settings switch; that is phase 91, not here.

### P031.17  Write the unlock popup row   [SOL] [T1]
Goal:   When the INSAS opens, the popup knows its icon, title and text.
Read:   src/core/data/strings.ts, src/core/data/arsenal.ts
Change: design/unlocks.json, test/rules/design.test.ts
Do:     1. Write the test "unlocks: insas row". 2. Add a row to design/unlocks.json: id "insas", icon "insas", title "INSAS", textKey "card.insas". 3. Assert the title equals the name in the weapon table and card.insas has three non-empty languages.
Check:  npm run test:one -- "unlocks: insas row"
Expect: 1 pass, 0 fail
If stuck: The INSAS is never unlocked; give it a row anyway so the table is complete.

### P031.18  Write the first-time hint   [SOL] [T1]
Goal:   The first time a player takes the INSAS, one line tells him how to use it.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts
Do:     1. Write the test "strings: tut.weapon.insas has three languages". 2. Add the key tut.weapon.insas in Hinglish, Hindi and English, 60 characters at most. 3. Say what to do, not what it is: where to stand to get the most from it.
Check:  npm run test:one -- "strings: tut.weapon.insas"
Expect: 1 pass, 0 fail
If stuck: Adding a string does not change the rules: do not run the golden test.

### P031.19  Check damage is counted by weapon   [SOL] [T1]
Goal:   A test proves damage done by the INSAS is counted under its own name.
Read:   tools/range.ts, src/core/combat.ts, src/core/types.ts
Change: test/rules/weapon-insas.test.ts
Do:     1. Write the test "insas: damage is counted under its name". 2. Run the firing range for 10 seconds with only the INSAS. 3. Sum the damage of every hit yourself while stepping; assert stats.byWeapon for it is above zero and equals that sum.
Check:  npm run test:one -- "insas: damage is counted"
Expect: 1 pass, 0 fail
If stuck: stats.byWeapon is added in phase 30; if it is missing, stop and report.

### P031.20  Check seconds-to-kill   [SOL] [T1]
Goal:   A test proves how long the INSAS needs for one enemy at base health: 0.6 s for an Aam Sipahi at level 1, 0.2 s for a Bhaari Wala at level 8.
Read:   docs/bible/weapon-insas.md, src/core/data/arsenal.ts, src/core/data/enemies.ts
Change: test/rules/weapon-insas.test.ts
Do:     1. Write the test "insas: seconds to kill match". 2. Compute base health divided by damage per second, where damage per second is damage x count / cooldown from the level table. 3. Assert sipahi at level 1 is 0.6 and bhaari at level 8 is 0.2, to one decimal, as in docs/bible/weapon-insas.md.
Check:  npm run test:one -- "insas: seconds to kill match"
Expect: 1 pass, 0 fail
If stuck: Use base health with no growth; growth by minute is tested in the enemy phases.

### P031.21  Bench it in a crowd   [ASTRA] [T5]
Goal:   The INSAS at level 8 keeps the rules under the time budget with 200 enemies alive.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 8 60 --weapon insas --level 8 --only sipahi --count 200 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report where the time goes.
Check:  LOOK: open docs/BASELINE.md; the INSAS row shows most alive 200 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 200 alive, under 4 ms.
If stuck: Close other programs: one noisy run proves nothing, take the best of three.

### P031.22  Look at the range pictures   [SOL] [T5]
Goal:   Pictures of the INSAS on the firing range show what the design says at level 8: 3 bullets side by side, each piercing 3 enemies.
Read:   tools/shots.ts, docs/bible/weapon-insas.md
Change: docs/asbuilt/weapon-insas.md
Do:     1. Run node tools/shots.ts weapons. 2. Open out/fig/wpn_insas_1.jpg, wpn_insas_4.jpg and wpn_insas_8.jpg and compare them with the Look line in docs/bible/weapon-insas.md. 3. Write "as designed" or the exact difference under Look and sound in the as-built file.
Check:  LOOK: open out/fig/wpn_insas_8.jpg; it shows 3 bullets side by side, each piercing 3 enemies.
Expect: The level 8 picture shows the level 8 pattern.
If stuck: The pictures are not stored in the repository; they are rebuilt each time.

### P031.23  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the INSAS and what, if anything, differs from its design in docs/bible/weapon-insas.md.
Read:   docs/asbuilt/weapon-insas.md, test/rules/weapon-insas.test.ts
Change: docs/asbuilt/weapon-insas.md
Do:     1. Use five headings: Numbers, Behaviour, Look and sound, Performance, Differences. 2. Under Numbers and Behaviour write one or two lines each and copy the name of a test from test/rules/weapon-insas.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/weapon-insas.md beside test/rules/weapon-insas.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Keep it under 25 lines: it is a receipt, not a manual.

### P031.24  Run the izzat check on new text   [SOL] [T1]
Goal:   Every word added for the INSAS obeys the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: insas strings are clean". 2. Collect every string key containing insas and check each against docs/DENY_WORDS.txt. 3. Assert no real name of a place, person, unit or operation appears.
Check:  npm run test:one -- "izzat: insas strings are clean"
Expect: 1 pass, 0 fail
If stuck: INSAS, LMG and Bofors are equipment names the owner chose; they are on the allow list.

### P031.25  Phase gate: Weapon: INSAS   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P031/spec.md, specs/P031/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P031/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

### P031.26  Measure one target separately from the three-target range   [SOL] [T1]
Goal:   Make the CLI report the one-dummy figure used by the weapon cards.
Read:   tools/range.ts, test/app/range.test.ts
Change: tools/range.ts, test/app/range.test.ts
Do:     Retain the aggregate programmatic measurement, isolate the nearest dummy in the command line and compare against actual HP deltas.
Check:  npm run test:one -- "range: one target"
Expect: Level eight excludes damage to the two additional targets.
If stuck: Keep the same indicators in both game views.

### P031.27  Avoid repeating enemy-definition lookups for every pair   [ASTRA] [T3]
Goal:   Meet the 200-enemy step budget without changing the order of any separation.
Read:   src/core/foes.ts
Change: src/core/foes.ts
Do:     Retain active positions by reference and cache only radii for this step. Compare positions with the prior revision on crowded maps.
Check:  npm run test:golden
Expect: Same mission outcomes, crowd position traces and pair order.
If stuck: Keep the same indicators in both game views.

### P031.28  Capture a single non-piercing tracer before it disappears   [SOL] [T1]
Goal:   Make the level-one range picture a useful check of the simulated effect.
Read:   tools/shots.ts
Change: tools/shots.ts
Do:     Sample aimed fire before the first impact. Keep other weapon patterns unchanged.
Check:  LOOK: run node tools/shots.ts weapons and inspect the first, fourth and eighth INSAS frames.
Expect: All three ranks show their current bursts.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- All eight rows, trigger events, pierce capacity, range, upgrades and damage totals are checked in test/rules/weapon-insas.test.ts.
- The one-target measurements in docs/asbuilt/weapon-insas.md fall within tolerance. test/app/range.test.ts independently sums the closest dummy's health changes.
- The two icon sizes were inspected. The design suite verifies the effects, sound, silent impacts, haptics, unlock and three hint translations. The Izzat test also screens the existing strings.
- The best 200-enemy simulation p99 was 2.658 ms after the pair-loop improvement. All three timings and the comparison method are in docs/BASELINE.md.
