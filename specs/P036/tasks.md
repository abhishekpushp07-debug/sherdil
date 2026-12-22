Converged 2026-12-22

# P036 Weapon: Bofors Top: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P036.01 [SOL] [T1] Check Bofors Top numbers against the design
- [x] P036.02 [SOL] [T1] Test the level 1 firing pattern
- [x] P036.03 [SOL] [T1] Test the level 8 firing pattern
- [x] P036.04 [SOL] [T1] Test that it waits when nothing is near
- [x] P036.05 [SOL] [T1] Test range and the night limit
- [x] P036.06 [SOL] [T1] Test that half the shells seek enemies
- [x] P036.07 [SOL] [T1] Test Gussa, Goli and carrying
- [x] P036.08 [SOL] [T5] Measure real damage per second (repaired)
- [x] P036.09 [SOL] [T5] Draw the card icon
- [x] P036.10 [SOL] [T5] Draw the small slot icon
- [x] P036.11 [SOL] [T1] Check its cards level by level
- [x] P036.12 [SOL] [T1] Describe the firing effect as data
- [x] P036.13 [SOL] [T1] Describe the hit effect as data
- [x] P036.14 [SOL] [T1] Map the firing sound
- [x] P036.15 [SOL] [T1] Map the impact sound
- [x] P036.16 [SOL] [T1] Decide the vibration
- [x] P036.17 [SOL] [T1] Write the unlock popup row
- [x] P036.18 [SOL] [T1] Write the first-time hint (repaired)
- [x] P036.19 [SOL] [T1] Check damage is counted by weapon
- [x] P036.20 [SOL] [T1] Check seconds-to-kill
- [x] P036.21 [ASTRA] [T5] Bench it in a crowd
- [x] P036.26 [SOL] [T1] Keep the full Bofors barrage in a single range image
- [x] P036.22 [SOL] [T5] Look at the range pictures
- [x] P036.23 [SOL] [T5] Write the as-built note
- [x] P036.24 [SOL] [T1] Run the izzat check on new text
- [x] P036.25 [SOL] [T2] Phase gate: Weapon: Bofors Top

### P036.01  Check Bofors Top numbers against the design   [SOL] [T1]
Goal:   A test proves all eight levels of the Bofors Top in the code equal the design table.
Read:   src/core/data/arsenal.ts
Change: test/rules/weapon-bofors.test.ts
Do:     1. Create test/rules/weapon-bofors.test.ts and write the test "bofors: levels match design". 2. Compare damage, cooldown, count, area and pierce for levels 1 to 8. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "bofors: levels match design"
Expect: 1 pass, 0 fail
If stuck: The test reads design/data.json with JSON.parse; never open that file yourself, it is one very long line. Its weapons are a list: find the id.

### P036.02  Test the level 1 firing pattern   [SOL] [T1]
Goal:   A test proves that one trigger at level 1 makes 6 blasts of radius 120 px with fuses from 1.6 s.
Read:   tools/range.ts, src/core/combat.ts
Change: test/rules/weapon-bofors.test.ts
Do:     1. Write the test "bofors: level 1 pattern" using the firing range helper from tools/range.ts. 2. Step the world until the first fire event, then count what was created. 3. Assert it is 6 blasts of radius 120 px with fuses from 1.6 s.
Check:  npm run test:one -- "bofors: level 1 pattern"
Expect: 1 pass, 0 fail
If stuck: Dummies must not move or hurt the soldier, or the numbers drift.

### P036.03  Test the level 8 firing pattern   [SOL] [T1]
Goal:   A test proves that one trigger at level 8 makes 14 blasts of radius 160 px.
Read:   tools/range.ts, src/core/combat.ts
Change: test/rules/weapon-bofors.test.ts
Do:     1. Write the test "bofors: level 8 pattern". 2. Set the weapon to level 8 on the firing range and step to the first fire event. 3. Assert it is 14 blasts of radius 160 px.
Check:  npm run test:one -- "bofors: level 8 pattern"
Expect: 1 pass, 0 fail
If stuck: Level is 1-based; the table index is level minus one.

### P036.04  Test that it waits when nothing is near   [SOL] [T1]
Goal:   A test proves the Bofors Top does not waste its cooldown on an empty field.
Read:   src/core/combat.ts
Change: test/rules/weapon-bofors.test.ts
Do:     1. Write the test "bofors: waits with no target". 2. Run 2 seconds with no dummies and assert no shot, blast or rail was made. 3. Add one dummy in range and assert it fires within 0.2 seconds.
Check:  npm run test:one -- "bofors: waits with no target"
Expect: 1 pass, 0 fail
If stuck: With no target the cooldown is set to 0.1 s, not to the full value.

### P036.05  Test range and the night limit   [SOL] [T1]
Goal:   A test proves the Bofors Top cannot aim beyond its range or beyond what the soldier can see.
Read:   tools/range.ts, src/core/combat.ts, src/core/data/missions.ts
Change: test/rules/weapon-bofors.test.ts
Do:     1. Write the test "bofors: range and night limit". 2. Place one dummy just outside 760 px and assert it is never hurt. 3. Repeat on mission 5 with the dummy at 300 px and no flare; assert it is not targeted.
Check:  npm run test:one -- "bofors: range and night limit"
Expect: 1 pass, 0 fail
If stuck: Vision comes from vision(world); set goal.flare to 0 so the night is dark.

### P036.06  Test that half the shells seek enemies   [SOL] [T1]
Goal:   A test proves the one behaviour that makes this weapon different from the others.
Read:   src/core/combat.ts
Change: test/rules/weapon-bofors.test.ts
Do:     1. Write the test "bofors: even shells land on enemies". 2. Even-numbered blasts are within 71 px of a dummy; odd ones may be anywhere on screen. 3. Use the firing range so nothing else interferes.
Check:  npm run test:one -- "bofors: even shells land on enemies"
Expect: 1 pass, 0 fail
If stuck: Read the case for this pattern in combat.fire before writing the assertion.

### P036.07  Test Gussa, Goli and carrying   [SOL] [T1]
Goal:   A test proves the three rate changes apply to the Bofors Top.
Read:   src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/weapon-bofors.test.ts
Do:     1. Write the test "bofors: rate changes". 2. Count triggers in 10 seconds: normal, with gussa, with goli, and while carrying. 3. Assert the counts are about x1, x2, x1.5 and x0.5, within one trigger.
Check:  npm run test:one -- "bofors: rate changes"
Expect: 1 pass, 0 fail
If stuck: Gussa also doubles damage; assert that separately on one hit.

### P036.08  Measure real damage per second   [SOL] [T5]
Goal:   The measured output of the Bofors Top on one dummy is written down for levels 1 and 8.
Read:   tools/range.ts
Change: docs/asbuilt/weapon-bofors.md
Do:     Run node tools/range.ts bofors 1 and node tools/range.ts bofors 8. Retain the total from all blasts on a single target and the first blast of every sequence. Record any full-sequence deviation from 5 and 20 for the balance review. Keep all weapon values untouched.
Check:  LOOK: verify both columns and the counts against the live measurements. For the single-blast reference, check the first blast per firing cycle against the table within 15 percent. Do not treat it as the entire sequence.
Expect: The actual combined result and first-blast result are recorded separately. The single-blast figure matches the reference within tolerance.
If stuck: Area weapons hit several dummies; the tool must report damage on ONE dummy.

### P036.09  Draw the card icon   [SOL] [T5]
Goal:   The Bofors Top has a 96 x 96 icon drawn by code that reads clearly at a glance.
Read:   src/render/icons.ts, src/render/draw.ts
Change: src/render/icons.ts
Do:     1. Add the case "bofors" to drawIcon in src/render/icons.ts, before the default case. 2. Use only circles, boxes and lines from draw.ts and colours from PAL, sized relative to the size argument. 3. Keep the shape different from the other six weapons even in grey.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the Bofors Top icon is clear and unlike the others.
Expect: One clear icon, no image file added.
If stuck: No text inside icons: they must work in three languages.

### P036.10  Draw the small slot icon   [SOL] [T5]
Goal:   The Bofors Top icon stays readable at 40 x 40, the size the HUD weapon row uses.
Read:   src/render/icons.ts
Change: src/render/icons.ts
Do:     1. Check the bofors case at size 40: the sheet from tools/shots.ts shows it under the large one. 2. Make every line width at least 2 px at that size by using Math.max(2, size * k). 3. Leave room at the right for the level number, which the HUD draws beside the icon.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the small Bofors Top icon is readable at 40 px.
Expect: A readable 40 px icon.
If stuck: Do not scale the canvas; draw with size-relative numbers.

### P036.11  Check its cards level by level   [SOL] [T1]
Goal:   A test proves the Bofors Top cards: level 1 shows the first-time line card.bofors, and the level 8 card lists exactly what changes from level 7: damage 228 to 250, cooldown 13.71 to 12.5, count 13 to 14, area 154 to 160.
Read:   src/app/cards.ts, src/core/data/arsenal.ts
Change: src/app/cards.ts, test/rules/weapon-bofors.test.ts
Do:     1. Write the test "bofors: card text shows the change". 2. Call describe() from src/app/cards.ts for a first pick of bofors; assert its text key is card.bofors. 3. Call it for the step from level 7 to 8. 4. Assert its number rows are exactly: damage 228 to 250, cooldown 13.71 to 12.5, count 13 to 14, area 154 to 160. 5. If either fails, fix src/app/cards.ts, not the weapon table.
Check:  npm run test:one -- "bofors: card text shows the change"
Expect: 1 pass, 0 fail
If stuck: Numbers come from the table at run time; never type them into strings.

### P036.12  Describe the firing effect as data   [SOL] [T1]
Goal:   The look of the Bofors Top when it fires is one row of data the effects engine can read: a disc.
Read:   docs/bible/weapon-bofors.md, src/render/draw.ts
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: bofors has a fire row". 2. Add a row for bofors to the fire list in design/effects.json with kind "disc", colour, size in px and life in seconds. 3. Take colour, size and life from the Look line in docs/bible/weapon-bofors.md; the colour must be a key of PAL. 4. Assert the row has kind "disc", a colour that is a PAL key, and size and life above 0.
Check:  npm run test:one -- "effects: bofors has a fire row"
Expect: 1 pass, 0 fail
If stuck: Colours are PAL names, never hex codes, so skins can change them.

### P036.13  Describe the hit effect as data   [SOL] [T1]
Goal:   What an enemy shows when the Bofors Top hits it is one row of data: a white flash for 2 frames and a push of 2 px.
Read:   design/effects.json, design/animations.json
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: bofors has a hit row". 2. Add a row for bofors to the hit list in design/effects.json: flash "white", flashFrames 2, push 2. 3. Add blast true: the blast picture itself is described once in design/animations.json, not here. 4. Assert flashFrames is 2, push is 2 and blast is true.
Check:  npm run test:one -- "effects: bofors has a hit row"
Expect: 1 pass, 0 fail
If stuck: Blood is not part of this row; it belongs to the enemy that falls.

### P036.14  Map the firing sound   [SOL] [T1]
Goal:   The Bofors Top firing is tied to the sound "whistle" in the sound map.
Read:   design/sfx.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: bofors fire". 2. Add the row weapon bofors, event fire, sound whistle to design/sound-map.json. 3. Assert that row exists and reads "whistle", and that a sound of that name exists in design/sfx.json.
Check:  npm run test:one -- "sound map: bofors fire"
Expect: 1 pass, 0 fail
If stuck: The engine that plays it comes in phase 76; here only the row and its test.

### P036.15  Map the impact sound   [SOL] [T1]
Goal:   The sound map says what plays when the Bofors Top lands: boom_big.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: bofors impact". 2. Add the row for bofors impact with the value "boom_big" to design/sound-map.json. 3. Assert the row reads "boom_big" and that a sound of that name exists in design/sfx.json with maxPerSecond set.
Check:  npm run test:one -- "sound map: bofors impact"
Expect: 1 pass, 0 fail
If stuck: The row must exist even when the value is "none", so that nobody adds a sound later by guesswork.

### P036.16  Decide the vibration   [SOL] [T1]
Goal:   The vibration table says how the Bofors Top shakes the phone: medium.
Read:   design/sfx.json
Change: design/haptics.json, test/rules/design.test.ts
Do:     1. Write the test "haptics: bofors row". 2. Add the row for bofors with the value "medium" to design/haptics.json. 3. Assert the row reads "medium". The rule: none for bullets and blades, light for grenade and mortar, medium for the Bofors.
Check:  npm run test:one -- "haptics: bofors row"
Expect: 1 pass, 0 fail
If stuck: Vibration must respect the Settings switch; that is phase 91, not here.

### P036.17  Write the unlock popup row   [SOL] [T1]
Goal:   When the Bofors Top opens, the popup knows its icon, title and text.
Read:   src/core/data/strings.ts, src/core/data/arsenal.ts
Change: design/unlocks.json, test/rules/design.test.ts
Do:     1. Write the test "unlocks: bofors row". 2. Add a row to design/unlocks.json: id "bofors", icon "bofors", title "Bofors Top", textKey "card.bofors". 3. Assert the title equals the name in the weapon table and card.bofors has three non-empty languages.
Check:  npm run test:one -- "unlocks: bofors row"
Expect: 1 pass, 0 fail
If stuck: The INSAS is never unlocked; give it a row anyway so the table is complete.

### P036.18  Write the first-time hint   [SOL] [T1]
Goal:   The first time a player takes the Bofors Top, one line tells him how to use it.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts
Do:     1. Write the test "strings: tut.weapon.bofors has three languages". 2. Add the key tut.weapon.bofors in Hinglish, Hindi and English, 60 characters at most. 3. Say what to do, not what it is: where to stand to get the most from it.
Check:  npm run test:one -- "strings: tut.weapon.bofors"
Expect: 1 pass, 0 fail
If stuck: Adding a string does not change the rules: do not run the golden test.

### P036.19  Check damage is counted by weapon   [SOL] [T1]
Goal:   A test proves damage done by the Bofors Top is counted under its own name.
Read:   tools/range.ts, src/core/combat.ts, src/core/types.ts
Change: test/rules/weapon-bofors.test.ts
Do:     1. Write the test "bofors: damage is counted under its name". 2. Run the firing range for 10 seconds with only the Bofors Top. 3. Sum the damage of every hit yourself while stepping; assert stats.byWeapon for it is above zero and equals that sum.
Check:  npm run test:one -- "bofors: damage is counted"
Expect: 1 pass, 0 fail
If stuck: stats.byWeapon is added in phase 30; if it is missing, stop and report.

### P036.20  Check seconds-to-kill   [SOL] [T1]
Goal:   A test proves how long the Bofors Top needs for one enemy at base health: 2.7 s for an Aam Sipahi at level 1, 3.5 s for a Bhaari Wala at level 8.
Read:   docs/bible/weapon-bofors.md, src/core/data/arsenal.ts, src/core/data/enemies.ts
Change: test/rules/weapon-bofors.test.ts
Do:     1. Write the test "bofors: seconds to kill match". 2. Compute base health divided by damage per second, where damage per second is damage / cooldown from the level table. 3. Assert sipahi at level 1 is 2.7 and bhaari at level 8 is 3.5, to one decimal, as in docs/bible/weapon-bofors.md.
Check:  npm run test:one -- "bofors: seconds to kill match"
Expect: 1 pass, 0 fail
If stuck: Use base health with no growth; growth by minute is tested in the enemy phases.

### P036.21  Bench it in a crowd   [ASTRA] [T5]
Goal:   The Bofors Top at level 8 keeps the rules under the time budget with 200 enemies alive.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 8 60 --weapon bofors --level 8 --only sipahi --count 200 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report where the time goes.
Check:  LOOK: open docs/BASELINE.md; the Bofors Top row shows most alive 200 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 200 alive, under 4 ms.
If stuck: Close other programs: one noisy run proves nothing, take the best of three.

### P036.22  Look at the range pictures   [SOL] [T5]
Goal:   Pictures of the Bofors Top on the firing range show what the design says at level 8: 14 blasts of radius 160 px.
Read:   tools/shots.ts, docs/bible/weapon-bofors.md
Change: docs/asbuilt/weapon-bofors.md
Do:     1. Run node tools/shots.ts weapons. 2. Open out/fig/wpn_bofors_1.jpg, wpn_bofors_4.jpg and wpn_bofors_8.jpg and compare them with the Look line in docs/bible/weapon-bofors.md. 3. Write "as designed" or the exact difference under Look and sound in the as-built file.
Check:  LOOK: open out/fig/wpn_bofors_8.jpg; it shows 14 blasts of radius 160 px.
Expect: The level 8 picture shows the level 8 pattern.
If stuck: The pictures are not stored in the repository; they are rebuilt each time.

### P036.23  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the Bofors Top and what, if anything, differs from its design in docs/bible/weapon-bofors.md.
Read:   docs/asbuilt/weapon-bofors.md, test/rules/weapon-bofors.test.ts
Change: docs/asbuilt/weapon-bofors.md
Do:     1. Use five headings: Numbers, Behaviour, Look and sound, Performance, Differences. 2. Under Numbers and Behaviour write one or two lines each and copy the name of a test from test/rules/weapon-bofors.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/weapon-bofors.md beside test/rules/weapon-bofors.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Keep it under 25 lines: it is a receipt, not a manual.

### P036.24  Run the izzat check on new text   [SOL] [T1]
Goal:   Every word added for the Bofors Top obeys the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: bofors strings are clean". 2. Collect every string key containing bofors and check each against docs/DENY_WORDS.txt. 3. Assert no real name of a place, person, unit or operation appears.
Check:  npm run test:one -- "izzat: bofors strings are clean"
Expect: 1 pass, 0 fail
If stuck: INSAS, LMG and Bofors are equipment names the owner chose; they are on the allow list.

### P036.25  Phase gate: Weapon: Bofors Top   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P036/spec.md, specs/P036/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P036/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

### P036.26  Keep the full Bofors barrage in a single range image   [SOL] [T1]
Goal:   Show warnings scattered beyond the phone viewport.
Read:   tools/shots.ts
Change: tools/shots.ts
Do:     Measure all active shell bounds and show the playable viewport inside a larger inspection image.
Check:  LOOK: node tools/shots.ts weapons and open Bofors levels 1, 4 and 8.
Expect: Complete circles including scattered warnings, with the player viewport identified.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- test/rules/weapon-bofors.test.ts checks every level, six and fourteen shells, alternation, scatter, visibility and upgrades.
- docs/asbuilt/weapon-bofors.md separates combined damage of 14.25 and 150.00 from the first blast per salvo at 4.75 and 20.83. Both combined results exceed the book tolerance and are flagged for P097.
- tools/shots.ts checks each warning radius and all four bounds before writing the range picture. The design tests check sounds, effects, haptics, unlock, first hint and Izzat.
- docs/BASELINE.md records three 200-opponent trials below the 4 ms 99th-percentile target.
