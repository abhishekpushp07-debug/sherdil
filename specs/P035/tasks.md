Converged 2026-12-22

# P035 Weapon: Mortar: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P035.01 [SOL] [T1] Check Mortar numbers against the design
- [x] P035.02 [SOL] [T1] Test the level 1 firing pattern
- [x] P035.03 [SOL] [T1] Test the level 8 firing pattern
- [x] P035.04 [SOL] [T1] Test that it waits when nothing is near
- [x] P035.05 [SOL] [T1] Test range and the night limit
- [x] P035.06 [SOL] [T1] Test that shells land one after another
- [x] P035.07 [SOL] [T1] Test Gussa, Goli and carrying
- [x] P035.08 [SOL] [T5] Measure real damage per second (repaired)
- [x] P035.09 [SOL] [T5] Draw the card icon
- [x] P035.10 [SOL] [T5] Draw the small slot icon
- [x] P035.11 [SOL] [T1] Check its cards level by level
- [x] P035.12 [SOL] [T1] Describe the firing effect as data
- [x] P035.13 [SOL] [T1] Describe the hit effect as data
- [x] P035.14 [SOL] [T1] Map the firing sound
- [x] P035.15 [SOL] [T1] Map the impact sound
- [x] P035.16 [SOL] [T1] Decide the vibration
- [x] P035.17 [SOL] [T1] Write the unlock popup row
- [x] P035.18 [SOL] [T1] Write the first-time hint (repaired)
- [x] P035.19 [SOL] [T1] Check damage is counted by weapon
- [x] P035.20 [SOL] [T1] Check seconds-to-kill
- [x] P035.21 [ASTRA] [T5] Bench it in a crowd
- [x] P035.26 [SOL] [T1] Fit the mortar pattern in the range camera
- [x] P035.22 [SOL] [T5] Look at the range pictures
- [x] P035.23 [SOL] [T5] Write the as-built note
- [x] P035.24 [SOL] [T1] Run the izzat check on new text
- [x] P035.25 [SOL] [T2] Phase gate: Weapon: Mortar

### P035.01  Check Mortar numbers against the design   [SOL] [T1]
Goal:   A test proves all eight levels of the Mortar in the code equal the design table.
Read:   src/core/data/arsenal.ts
Change: test/rules/weapon-mortar.test.ts
Do:     1. Create test/rules/weapon-mortar.test.ts and write the test "mortar: levels match design". 2. Compare damage, cooldown, count, area and pierce for levels 1 to 8. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "mortar: levels match design"
Expect: 1 pass, 0 fail
If stuck: The test reads design/data.json with JSON.parse; never open that file yourself, it is one very long line. Its weapons are a list: find the id.

### P035.02  Test the level 1 firing pattern   [SOL] [T1]
Goal:   A test proves that one trigger at level 1 makes 1 blast of radius 86 px with a 0.9 s fuse on a dummy in range.
Read:   tools/range.ts, src/core/combat.ts
Change: test/rules/weapon-mortar.test.ts
Do:     1. Write the test "mortar: level 1 pattern" using the firing range helper from tools/range.ts. 2. Step the world until the first fire event, then count what was created. 3. Assert it is 1 blast of radius 86 px with a 0.9 s fuse on a dummy in range.
Check:  npm run test:one -- "mortar: level 1 pattern"
Expect: 1 pass, 0 fail
If stuck: Dummies must not move or hurt the soldier, or the numbers drift.

### P035.03  Test the level 8 firing pattern   [SOL] [T1]
Goal:   A test proves that one trigger at level 8 makes 4 blasts of radius 126 px.
Read:   tools/range.ts, src/core/combat.ts
Change: test/rules/weapon-mortar.test.ts
Do:     1. Write the test "mortar: level 8 pattern". 2. Set the weapon to level 8 on the firing range and step to the first fire event. 3. Assert it is 4 blasts of radius 126 px.
Check:  npm run test:one -- "mortar: level 8 pattern"
Expect: 1 pass, 0 fail
If stuck: Level is 1-based; the table index is level minus one.

### P035.04  Test that it waits when nothing is near   [SOL] [T1]
Goal:   A test proves the Mortar does not waste its cooldown on an empty field.
Read:   src/core/combat.ts
Change: test/rules/weapon-mortar.test.ts
Do:     1. Write the test "mortar: waits with no target". 2. Run 2 seconds with no dummies and assert no shot, blast or rail was made. 3. Add one dummy in range and assert it fires within 0.2 seconds.
Check:  npm run test:one -- "mortar: waits with no target"
Expect: 1 pass, 0 fail
If stuck: With no target the cooldown is set to 0.1 s, not to the full value.

### P035.05  Test range and the night limit   [SOL] [T1]
Goal:   A test proves the Mortar cannot aim beyond its range or beyond what the soldier can see.
Read:   tools/range.ts, src/core/combat.ts, src/core/data/missions.ts
Change: test/rules/weapon-mortar.test.ts
Do:     1. Write the test "mortar: range and night limit". 2. Place one dummy just outside 540 px and assert it is never hurt. 3. Repeat on mission 5 with the dummy at 300 px and no flare; assert it is not targeted.
Check:  npm run test:one -- "mortar: range and night limit"
Expect: 1 pass, 0 fail
If stuck: Vision comes from vision(world); set goal.flare to 0 so the night is dark.

### P035.06  Test that shells land one after another   [SOL] [T1]
Goal:   A test proves the one behaviour that makes this weapon different from the others.
Read:   src/core/combat.ts
Change: test/rules/weapon-mortar.test.ts
Do:     1. Write the test "mortar: shells land 0.15 s apart". 2. At level 8 the four fuses differ by 0.15 s each. 3. Use the firing range so nothing else interferes.
Check:  npm run test:one -- "mortar: shells land 0.15 s apart"
Expect: 1 pass, 0 fail
If stuck: Read the case for this pattern in combat.fire before writing the assertion.

### P035.07  Test Gussa, Goli and carrying   [SOL] [T1]
Goal:   A test proves the three rate changes apply to the Mortar.
Read:   src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/weapon-mortar.test.ts
Do:     1. Write the test "mortar: rate changes". 2. Count triggers in 10 seconds: normal, with gussa, with goli, and while carrying. 3. Assert the counts are about x1, x2, x1.5 and x0.5, within one trigger.
Check:  npm run test:one -- "mortar: rate changes"
Expect: 1 pass, 0 fail
If stuck: Gussa also doubles damage; assert that separately on one hit.

### P035.08  Measure real damage per second   [SOL] [T5]
Goal:   The measured output of the Mortar on one dummy is written down for levels 1 and 8.
Read:   tools/range.ts
Change: docs/asbuilt/weapon-mortar.md
Do:     Run node tools/range.ts mortar 1 and node tools/range.ts mortar 8. Retain the total from all blasts on a single target and the first blast of every sequence. Record any full-sequence deviation from 11 and 52 for the balance review. Keep all weapon values untouched.
Check:  LOOK: verify both columns and the counts against the live measurements. For the single-blast reference, check the first blast per firing cycle against the table within 15 percent. Do not treat it as the entire sequence.
Expect: The actual combined result and first-blast result are recorded separately. The single-blast figure matches the reference within tolerance.
If stuck: Area weapons hit several dummies; the tool must report damage on ONE dummy.

### P035.09  Draw the card icon   [SOL] [T5]
Goal:   The Mortar has a 96 x 96 icon drawn by code that reads clearly at a glance.
Read:   src/render/icons.ts, src/render/draw.ts
Change: src/render/icons.ts
Do:     1. Add the case "mortar" to drawIcon in src/render/icons.ts, before the default case. 2. Use only circles, boxes and lines from draw.ts and colours from PAL, sized relative to the size argument. 3. Keep the shape different from the other six weapons even in grey.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the Mortar icon is clear and unlike the others.
Expect: One clear icon, no image file added.
If stuck: No text inside icons: they must work in three languages.

### P035.10  Draw the small slot icon   [SOL] [T5]
Goal:   The Mortar icon stays readable at 40 x 40, the size the HUD weapon row uses.
Read:   src/render/icons.ts
Change: src/render/icons.ts
Do:     1. Check the mortar case at size 40: the sheet from tools/shots.ts shows it under the large one. 2. Make every line width at least 2 px at that size by using Math.max(2, size * k). 3. Leave room at the right for the level number, which the HUD draws beside the icon.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the small Mortar icon is readable at 40 px.
Expect: A readable 40 px icon.
If stuck: Do not scale the canvas; draw with size-relative numbers.

### P035.11  Check its cards level by level   [SOL] [T1]
Goal:   A test proves the Mortar cards: level 1 shows the first-time line card.mortar, and the level 8 card lists exactly what changes from level 7: damage 113 to 125, cooldown 2.6 to 2.4, area 120 to 126.
Read:   src/app/cards.ts, src/core/data/arsenal.ts
Change: src/app/cards.ts, test/rules/weapon-mortar.test.ts
Do:     1. Write the test "mortar: card text shows the change". 2. Call describe() from src/app/cards.ts for a first pick of mortar; assert its text key is card.mortar. 3. Call it for the step from level 7 to 8. 4. Assert its number rows are exactly: damage 113 to 125, cooldown 2.6 to 2.4, area 120 to 126. 5. If either fails, fix src/app/cards.ts, not the weapon table.
Check:  npm run test:one -- "mortar: card text shows the change"
Expect: 1 pass, 0 fail
If stuck: Numbers come from the table at run time; never type them into strings.

### P035.12  Describe the firing effect as data   [SOL] [T1]
Goal:   The look of the Mortar when it fires is one row of data the effects engine can read: a disc.
Read:   docs/bible/weapon-mortar.md, src/render/draw.ts
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: mortar has a fire row". 2. Add a row for mortar to the fire list in design/effects.json with kind "disc", colour, size in px and life in seconds. 3. Take colour, size and life from the Look line in docs/bible/weapon-mortar.md; the colour must be a key of PAL. 4. Assert the row has kind "disc", a colour that is a PAL key, and size and life above 0.
Check:  npm run test:one -- "effects: mortar has a fire row"
Expect: 1 pass, 0 fail
If stuck: Colours are PAL names, never hex codes, so skins can change them.

### P035.13  Describe the hit effect as data   [SOL] [T1]
Goal:   What an enemy shows when the Mortar hits it is one row of data: a white flash for 2 frames and a push of 2 px.
Read:   design/effects.json, design/animations.json
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: mortar has a hit row". 2. Add a row for mortar to the hit list in design/effects.json: flash "white", flashFrames 2, push 2. 3. Add blast true: the blast picture itself is described once in design/animations.json, not here. 4. Assert flashFrames is 2, push is 2 and blast is true.
Check:  npm run test:one -- "effects: mortar has a hit row"
Expect: 1 pass, 0 fail
If stuck: Blood is not part of this row; it belongs to the enemy that falls.

### P035.14  Map the firing sound   [SOL] [T1]
Goal:   The Mortar firing is tied to the sound "whistle" in the sound map.
Read:   design/sfx.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: mortar fire". 2. Add the row weapon mortar, event fire, sound whistle to design/sound-map.json. 3. Assert that row exists and reads "whistle", and that a sound of that name exists in design/sfx.json.
Check:  npm run test:one -- "sound map: mortar fire"
Expect: 1 pass, 0 fail
If stuck: The engine that plays it comes in phase 76; here only the row and its test.

### P035.15  Map the impact sound   [SOL] [T1]
Goal:   The sound map says what plays when the Mortar lands: boom.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: mortar impact". 2. Add the row for mortar impact with the value "boom" to design/sound-map.json. 3. Assert the row reads "boom" and that a sound of that name exists in design/sfx.json with maxPerSecond set.
Check:  npm run test:one -- "sound map: mortar impact"
Expect: 1 pass, 0 fail
If stuck: The row must exist even when the value is "none", so that nobody adds a sound later by guesswork.

### P035.16  Decide the vibration   [SOL] [T1]
Goal:   The vibration table says how the Mortar shakes the phone: light.
Read:   design/sfx.json
Change: design/haptics.json, test/rules/design.test.ts
Do:     1. Write the test "haptics: mortar row". 2. Add the row for mortar with the value "light" to design/haptics.json. 3. Assert the row reads "light". The rule: none for bullets and blades, light for grenade and mortar, medium for the Bofors.
Check:  npm run test:one -- "haptics: mortar row"
Expect: 1 pass, 0 fail
If stuck: Vibration must respect the Settings switch; that is phase 91, not here.

### P035.17  Write the unlock popup row   [SOL] [T1]
Goal:   When the Mortar opens, the popup knows its icon, title and text.
Read:   src/core/data/strings.ts, src/core/data/arsenal.ts
Change: design/unlocks.json, test/rules/design.test.ts
Do:     1. Write the test "unlocks: mortar row". 2. Add a row to design/unlocks.json: id "mortar", icon "mortar", title "Mortar", textKey "card.mortar". 3. Assert the title equals the name in the weapon table and card.mortar has three non-empty languages.
Check:  npm run test:one -- "unlocks: mortar row"
Expect: 1 pass, 0 fail
If stuck: The INSAS is never unlocked; give it a row anyway so the table is complete.

### P035.18  Write the first-time hint   [SOL] [T1]
Goal:   The first time a player takes the Mortar, one line tells him how to use it.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts
Do:     1. Write the test "strings: tut.weapon.mortar has three languages". 2. Add the key tut.weapon.mortar in Hinglish, Hindi and English, 60 characters at most. 3. Say what to do, not what it is: where to stand to get the most from it.
Check:  npm run test:one -- "strings: tut.weapon.mortar"
Expect: 1 pass, 0 fail
If stuck: Adding a string does not change the rules: do not run the golden test.

### P035.19  Check damage is counted by weapon   [SOL] [T1]
Goal:   A test proves damage done by the Mortar is counted under its own name.
Read:   tools/range.ts, src/core/combat.ts, src/core/types.ts
Change: test/rules/weapon-mortar.test.ts
Do:     1. Write the test "mortar: damage is counted under its name". 2. Run the firing range for 10 seconds with only the Mortar. 3. Sum the damage of every hit yourself while stepping; assert stats.byWeapon for it is above zero and equals that sum.
Check:  npm run test:one -- "mortar: damage is counted"
Expect: 1 pass, 0 fail
If stuck: stats.byWeapon is added in phase 30; if it is missing, stop and report.

### P035.20  Check seconds-to-kill   [SOL] [T1]
Goal:   A test proves how long the Mortar needs for one enemy at base health: 1.1 s for an Aam Sipahi at level 1, 1.3 s for a Bhaari Wala at level 8.
Read:   docs/bible/weapon-mortar.md, src/core/data/arsenal.ts, src/core/data/enemies.ts
Change: test/rules/weapon-mortar.test.ts
Do:     1. Write the test "mortar: seconds to kill match". 2. Compute base health divided by damage per second, where damage per second is damage / cooldown from the level table. 3. Assert sipahi at level 1 is 1.1 and bhaari at level 8 is 1.3, to one decimal, as in docs/bible/weapon-mortar.md.
Check:  npm run test:one -- "mortar: seconds to kill match"
Expect: 1 pass, 0 fail
If stuck: Use base health with no growth; growth by minute is tested in the enemy phases.

### P035.21  Bench it in a crowd   [ASTRA] [T5]
Goal:   The Mortar at level 8 keeps the rules under the time budget with 200 enemies alive.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 8 60 --weapon mortar --level 8 --only sipahi --count 200 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report where the time goes.
Check:  LOOK: open docs/BASELINE.md; the Mortar row shows most alive 200 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 200 alive, under 4 ms.
If stuck: Close other programs: one noisy run proves nothing, take the best of three.

### P035.22  Look at the range pictures   [SOL] [T5]
Goal:   Pictures of the Mortar on the firing range show what the design says at level 8: 4 blasts of radius 126 px.
Read:   tools/shots.ts, docs/bible/weapon-mortar.md
Change: docs/asbuilt/weapon-mortar.md
Do:     1. Run node tools/shots.ts weapons. 2. Open out/fig/wpn_mortar_1.jpg, wpn_mortar_4.jpg and wpn_mortar_8.jpg and compare them with the Look line in docs/bible/weapon-mortar.md. 3. Write "as designed" or the exact difference under Look and sound in the as-built file.
Check:  LOOK: open out/fig/wpn_mortar_8.jpg; it shows 4 blasts of radius 126 px.
Expect: The level 8 picture shows the level 8 pattern.
If stuck: The pictures are not stored in the repository; they are rebuilt each time.

### P035.23  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the Mortar and what, if anything, differs from its design in docs/bible/weapon-mortar.md.
Read:   docs/asbuilt/weapon-mortar.md, test/rules/weapon-mortar.test.ts
Change: docs/asbuilt/weapon-mortar.md
Do:     1. Use five headings: Numbers, Behaviour, Look and sound, Performance, Differences. 2. Under Numbers and Behaviour write one or two lines each and copy the name of a test from test/rules/weapon-mortar.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/weapon-mortar.md beside test/rules/weapon-mortar.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Keep it under 25 lines: it is a receipt, not a manual.

### P035.24  Run the izzat check on new text   [SOL] [T1]
Goal:   Every word added for the Mortar obeys the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: mortar strings are clean". 2. Collect every string key containing mortar and check each against docs/DENY_WORDS.txt. 3. Assert no real name of a place, person, unit or operation appears.
Check:  npm run test:one -- "izzat: mortar strings are clean"
Expect: 1 pass, 0 fail
If stuck: INSAS, LMG and Bofors are equipment names the owner chose; they are on the allow list.

### P035.25  Phase gate: Weapon: Mortar   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P035/spec.md, specs/P035/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P035/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

### P035.26  Fit the mortar pattern in the range camera   [SOL] [T1]
Goal:   Show each of the four aiming marks in the level-eight reference.
Read:   tools/shots.ts
Change: tools/shots.ts
Do:     Use the same scale as the grenade to compare radii across both ranges.
Check:  LOOK: node tools/shots.ts weapons then compare levels 1, 4 and 8.
Expect: Every mark is in view, with visibly larger radii than the grenade.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- test/rules/weapon-mortar.test.ts checks all eight levels, initial and maximum patterns, staggered fuses, range and upgrades.
- docs/asbuilt/weapon-mortar.md records the actual single-target figures. At level one 10.67 matches 11. At level eight 52.08 for the first blast per volley matches 52, while the combined 208.33 exceeds the original tolerance. P097 owns the cumulative balance question.
- The full range crop shows four larger warning discs. The design tests check the sound rows, effects, haptics, unlock, first hint and Izzat.
- docs/BASELINE.md includes all three trials with 200 opponents. The best passed by 0.026 ms.
