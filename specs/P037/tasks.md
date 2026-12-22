Converged 2026-12-22

# P037 Weapon: Bayonet Ghera: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P037.01 [SOL] [T1] Check Bayonet Ghera numbers against the design
- [x] P037.02 [SOL] [T1] Test the level 1 firing pattern (repaired)
- [x] P037.03 [SOL] [T1] Test the level 8 firing pattern (repaired)
- [x] P037.04 [SOL] [T1] Test that it waits when nothing is near
- [x] P037.05 [SOL] [T1] Test range and the night limit (repaired)
- [x] P037.06 [SOL] [T1] Test that a blade hurts only what it touches
- [x] P037.07 [SOL] [T1] Test Gussa, Goli and carrying (repaired)
- [x] P037.26 [SOL] [T1] Separate contact potential from gaps in the orbit
- [x] P037.08 [SOL] [T5] Measure real damage per second (repaired)
- [x] P037.09 [SOL] [T5] Draw the card icon
- [x] P037.10 [SOL] [T5] Draw the small slot icon
- [x] P037.11 [SOL] [T1] Check its cards level by level
- [x] P037.12 [SOL] [T1] Describe the firing effect as data
- [x] P037.13 [SOL] [T1] Describe the hit effect as data
- [x] P037.14 [SOL] [T1] Map the firing sound
- [x] P037.15 [SOL] [T1] Map the impact sound
- [x] P037.16 [SOL] [T1] Decide the vibration
- [x] P037.17 [SOL] [T1] Write the unlock popup row
- [x] P037.18 [SOL] [T1] Write the first-time hint (repaired)
- [x] P037.19 [SOL] [T1] Check damage is counted by weapon
- [x] P037.20 [SOL] [T1] Check seconds-to-kill
- [x] P037.21 [ASTRA] [T5] Bench it in a crowd
- [x] P037.27 [SOL] [T1] Separate pale blades from snow in overhead view
- [x] P037.22 [SOL] [T5] Look at the range pictures
- [x] P037.23 [SOL] [T5] Write the as-built note
- [x] P037.24 [SOL] [T1] Run the izzat check on new text
- [x] P037.25 [SOL] [T2] Phase gate: Weapon: Bayonet Ghera

### P037.01  Check Bayonet Ghera numbers against the design   [SOL] [T1]
Goal:   A test proves all eight levels of the Bayonet Ghera in the code equal the design table.
Read:   src/core/data/arsenal.ts
Change: test/rules/weapon-bayonet.test.ts
Do:     1. Create test/rules/weapon-bayonet.test.ts and write the test "bayonet: levels match design". 2. Compare damage, cooldown, count, area and pierce for levels 1 to 8. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "bayonet: levels match design"
Expect: 1 pass, 0 fail
If stuck: The test reads design/data.json with JSON.parse; never open that file yourself, it is one very long line. Its weapons are a list: find the id.

### P037.02  Test the level 1 firing pattern   [SOL] [T1]
Goal:   A test proves that one trigger at level 1 makes 2 blades at 58 px from the soldier.
Read:   tools/range.ts, src/core/combat.ts
Change: test/rules/weapon-bayonet.test.ts
Do:     1. Write the test "bayonet: level 1 pattern" using the firing range helper from tools/range.ts. 2. Probe the two blade positions at 58 px on the first contact. Check the gaps and count no projectile objects.
Check:  npm run test:one -- "bayonet: level 1 pattern"
Expect: 1 pass, 0 fail
If stuck: Dummies must not move or hurt the soldier, or the numbers drift.

### P037.03  Test the level 8 firing pattern   [SOL] [T1]
Goal:   A test proves that one trigger at level 8 makes 6 blades at 88 px.
Read:   tools/range.ts, src/core/combat.ts
Change: test/rules/weapon-bayonet.test.ts
Do:     1. Write the test "bayonet: level 8 pattern". 2. Probe the six blade positions at 88 px on the first contact. Check the gaps and count no projectile objects.
Check:  npm run test:one -- "bayonet: level 8 pattern"
Expect: 1 pass, 0 fail
If stuck: Level is 1-based; the table index is level minus one.

### P037.04  Test that it waits when nothing is near   [SOL] [T1]
Goal:   A test proves the blades turn at 3.2 radians a second whether or not an enemy is near.
Read:   src/core/combat.ts
Change: test/rules/weapon-bayonet.test.ts
Do:     1. Write the test "bayonet: waits with no target". 2. Run 1 second with no dummies and assert the orbit angle grew by 3.2. 3. Assert the angle keeps growing when the bayonet is not owned.
Check:  npm run test:one -- "bayonet: waits with no target"
Expect: 1 pass, 0 fail
If stuck: With no target the cooldown is set to 0.1 s, not to the full value.

### P037.05  Test range and the night limit   [SOL] [T1]
Goal:   Verify contact distance beyond the blade centre and confirm contact is independent of visibility.
Read:   tools/range.ts, src/core/combat.ts, src/core/data/missions.ts
Change: test/rules/weapon-bayonet.test.ts
Do:     1. Write the test "bayonet: range and night limit". 2. Check 89 and 117 px inside contact and 119 px outside it with an 18 px blade radius and 12 px target radius. Include mission 5 at 300 px and test blind contact.
Check:  npm run test:one -- "bayonet: range and night limit"
Expect: 1 pass, 0 fail
If stuck: Vision comes from vision(world); set goal.flare to 0 so the night is dark.

### P037.06  Test that a blade hurts only what it touches   [SOL] [T1]
Goal:   A test proves the one behaviour that makes this weapon different from the others.
Read:   src/core/combat.ts
Change: test/rules/weapon-bayonet.test.ts
Do:     1. Write the test "bayonet: a blade hurts only what it touches". 2. A dummy 18 px from a blade is hurt; a dummy 60 px from every blade is not. 3. Use the firing range so nothing else interferes.
Check:  npm run test:one -- "bayonet: a blade hurts only what it touches"
Expect: 1 pass, 0 fail
If stuck: Read the case for this pattern in combat.fire before writing the assertion.

### P037.07  Test Gussa, Goli and carrying   [SOL] [T1]
Goal:   A test proves the three rate changes apply to the Bayonet Ghera.
Read:   src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/weapon-bayonet.test.ts
Do:     1. Write the test "bayonet: rate changes". 2. Check all four trigger counts over ten seconds against cooldowns rounded up to whole 30 Hz ticks. Also check doubled damage and report the actual counts.
Check:  npm run test:one -- "bayonet: rate changes"
Expect: 1 pass, 0 fail
If stuck: Gussa also doubles damage; assert that separately on one hit.

### P037.08  Measure real damage per second   [SOL] [T5]
Goal:   The measured output of the Bayonet Ghera on one dummy is written down for levels 1 and 8.
Read:   tools/range.ts
Change: docs/asbuilt/weapon-bayonet.md
Do:     Run node tools/range.ts bayonet 1 and node tools/range.ts bayonet 8. Record fixed-target damage and the continuous-contact measurement against 24 and 100 separately. Report the original fixed-target discrepancy for P097 without retuning.
Check:  LOOK: compare the reported fixed and following readings with the actual command output. Verify that only the continuous-contact reading is within 15 percent of the table.
Expect: Both comparison runs are retained and the fixed-target difference is explicit.
If stuck: Area weapons hit several dummies; the tool must report damage on ONE dummy.

### P037.09  Draw the card icon   [SOL] [T5]
Goal:   The Bayonet Ghera has a 96 x 96 icon drawn by code that reads clearly at a glance.
Read:   src/render/icons.ts, src/render/draw.ts
Change: src/render/icons.ts
Do:     1. Add the case "bayonet" to drawIcon in src/render/icons.ts, before the default case. 2. Use only circles, boxes and lines from draw.ts and colours from PAL, sized relative to the size argument. 3. Keep the shape different from the other six weapons even in grey.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the Bayonet Ghera icon is clear and unlike the others.
Expect: One clear icon, no image file added.
If stuck: No text inside icons: they must work in three languages.

### P037.10  Draw the small slot icon   [SOL] [T5]
Goal:   The Bayonet Ghera icon stays readable at 40 x 40, the size the HUD weapon row uses.
Read:   src/render/icons.ts
Change: src/render/icons.ts
Do:     1. Check the bayonet case at size 40: the sheet from tools/shots.ts shows it under the large one. 2. Make every line width at least 2 px at that size by using Math.max(2, size * k). 3. Leave room at the right for the level number, which the HUD draws beside the icon.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the small Bayonet Ghera icon is readable at 40 px.
Expect: A readable 40 px icon.
If stuck: Do not scale the canvas; draw with size-relative numbers.

### P037.11  Check its cards level by level   [SOL] [T1]
Goal:   A test proves the Bayonet Ghera cards: level 1 shows the first-time line card.bayonet, and the level 8 card lists exactly what changes from level 7: damage 22 to 24, cooldown 0.25 to 0.24, count 5 to 6, area 84 to 88.
Read:   src/app/cards.ts, src/core/data/arsenal.ts
Change: src/app/cards.ts, test/rules/weapon-bayonet.test.ts
Do:     1. Write the test "bayonet: card text shows the change". 2. Call describe() from src/app/cards.ts for a first pick of bayonet; assert its text key is card.bayonet. 3. Call it for the step from level 7 to 8. 4. Assert its number rows are exactly: damage 22 to 24, cooldown 0.25 to 0.24, count 5 to 6, area 84 to 88. 5. If either fails, fix src/app/cards.ts, not the weapon table.
Check:  npm run test:one -- "bayonet: card text shows the change"
Expect: 1 pass, 0 fail
If stuck: Numbers come from the table at run time; never type them into strings.

### P037.12  Describe the firing effect as data   [SOL] [T1]
Goal:   The look of the Bayonet Ghera when it fires is one row of data the effects engine can read: a blade.
Read:   docs/bible/weapon-bayonet.md, src/render/draw.ts
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: bayonet has a fire row". 2. Add a row for bayonet to the fire list in design/effects.json with kind "blade", colour, size in px and life in seconds. 3. Take colour, size and life from the Look line in docs/bible/weapon-bayonet.md; the colour must be a key of PAL. 4. Assert the row has kind "blade", a colour that is a PAL key, and size and life above 0.
Check:  npm run test:one -- "effects: bayonet has a fire row"
Expect: 1 pass, 0 fail
If stuck: Colours are PAL names, never hex codes, so skins can change them.

### P037.13  Describe the hit effect as data   [SOL] [T1]
Goal:   What an enemy shows when the Bayonet Ghera hits it is one row of data: a white flash for 2 frames and a push of 2 px.
Read:   design/effects.json, design/animations.json
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: bayonet has a hit row". 2. Add a row for bayonet to the hit list in design/effects.json: flash "white", flashFrames 2, push 2. 3. Add blast false: this weapon makes no blast. 4. Assert flashFrames is 2, push is 2 and blast is false.
Check:  npm run test:one -- "effects: bayonet has a hit row"
Expect: 1 pass, 0 fail
If stuck: Blood is not part of this row; it belongs to the enemy that falls.

### P037.14  Map the firing sound   [SOL] [T1]
Goal:   The Bayonet Ghera firing is tied to the sound "blade" in the sound map.
Read:   design/sfx.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: bayonet fire". 2. Add the row weapon bayonet, event fire, sound blade to design/sound-map.json. 3. Assert that row exists and reads "blade", and that a sound of that name exists in design/sfx.json.
Check:  npm run test:one -- "sound map: bayonet fire"
Expect: 1 pass, 0 fail
If stuck: The engine that plays it comes in phase 76; here only the row and its test.

### P037.15  Map the impact sound   [SOL] [T1]
Goal:   The sound map says what plays when the Bayonet Ghera lands: blade.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: bayonet impact". 2. Add the row for bayonet impact with the value "blade" to design/sound-map.json. 3. Assert the row reads "blade" and that a sound of that name exists in design/sfx.json with maxPerSecond set.
Check:  npm run test:one -- "sound map: bayonet impact"
Expect: 1 pass, 0 fail
If stuck: The row must exist even when the value is "none", so that nobody adds a sound later by guesswork.

### P037.16  Decide the vibration   [SOL] [T1]
Goal:   The vibration table says how the Bayonet Ghera shakes the phone: none.
Read:   design/sfx.json
Change: design/haptics.json, test/rules/design.test.ts
Do:     1. Write the test "haptics: bayonet row". 2. Add the row for bayonet with the value "none" to design/haptics.json. 3. Assert the row reads "none". The rule: none for bullets and blades, light for grenade and mortar, medium for the Bofors.
Check:  npm run test:one -- "haptics: bayonet row"
Expect: 1 pass, 0 fail
If stuck: Vibration must respect the Settings switch; that is phase 91, not here.

### P037.17  Write the unlock popup row   [SOL] [T1]
Goal:   When the Bayonet Ghera opens, the popup knows its icon, title and text.
Read:   src/core/data/strings.ts, src/core/data/arsenal.ts
Change: design/unlocks.json, test/rules/design.test.ts
Do:     1. Write the test "unlocks: bayonet row". 2. Add a row to design/unlocks.json: id "bayonet", icon "bayonet", title "Bayonet Ghera", textKey "card.bayonet". 3. Assert the title equals the name in the weapon table and card.bayonet has three non-empty languages.
Check:  npm run test:one -- "unlocks: bayonet row"
Expect: 1 pass, 0 fail
If stuck: The INSAS is never unlocked; give it a row anyway so the table is complete.

### P037.18  Write the first-time hint   [SOL] [T1]
Goal:   The first time a player takes the Bayonet Ghera, one line tells him how to use it.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts
Do:     1. Write the test "strings: tut.weapon.bayonet has three languages". 2. Add the key tut.weapon.bayonet in Hinglish, Hindi and English, 60 characters at most. 3. Say what to do, not what it is: where to stand to get the most from it.
Check:  npm run test:one -- "strings: tut.weapon.bayonet"
Expect: 1 pass, 0 fail
If stuck: Adding a string does not change the rules: do not run the golden test.

### P037.19  Check damage is counted by weapon   [SOL] [T1]
Goal:   A test proves damage done by the Bayonet Ghera is counted under its own name.
Read:   tools/range.ts, src/core/combat.ts, src/core/types.ts
Change: test/rules/weapon-bayonet.test.ts
Do:     1. Write the test "bayonet: damage is counted under its name". 2. Run the firing range for 10 seconds with only the Bayonet Ghera. 3. Sum the damage of every hit yourself while stepping; assert stats.byWeapon for it is above zero and equals that sum.
Check:  npm run test:one -- "bayonet: damage is counted"
Expect: 1 pass, 0 fail
If stuck: stats.byWeapon is added in phase 30; if it is missing, stop and report.

### P037.20  Check seconds-to-kill   [SOL] [T1]
Goal:   A test proves how long the Bayonet Ghera needs for one enemy at base health: 0.5 s for an Aam Sipahi at level 1, 0.7 s for a Bhaari Wala at level 8.
Read:   docs/bible/weapon-bayonet.md, src/core/data/arsenal.ts, src/core/data/enemies.ts
Change: test/rules/weapon-bayonet.test.ts
Do:     1. Write the test "bayonet: seconds to kill match". 2. Compute base health divided by damage per second, where damage per second is damage / cooldown from the level table. 3. Assert sipahi at level 1 is 0.5 and bhaari at level 8 is 0.7, to one decimal, as in docs/bible/weapon-bayonet.md.
Check:  npm run test:one -- "bayonet: seconds to kill match"
Expect: 1 pass, 0 fail
If stuck: Use base health with no growth; growth by minute is tested in the enemy phases.

### P037.21  Bench it in a crowd   [ASTRA] [T5]
Goal:   The Bayonet Ghera at level 8 keeps the rules under the time budget with 200 enemies alive.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 8 60 --weapon bayonet --level 8 --only sipahi --count 200 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report where the time goes.
Check:  LOOK: open docs/BASELINE.md; the Bayonet Ghera row shows most alive 200 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 200 alive, under 4 ms.
If stuck: Close other programs: one noisy run proves nothing, take the best of three.

### P037.22  Look at the range pictures   [SOL] [T5]
Goal:   Pictures of the Bayonet Ghera on the firing range show what the design says at level 8: 6 blades at 88 px.
Read:   tools/shots.ts, docs/bible/weapon-bayonet.md
Change: docs/asbuilt/weapon-bayonet.md
Do:     1. Run node tools/shots.ts weapons. 2. Open out/fig/wpn_bayonet_1.jpg, wpn_bayonet_4.jpg and wpn_bayonet_8.jpg and compare them with the Look line in docs/bible/weapon-bayonet.md. 3. Write "as designed" or the exact difference under Look and sound in the as-built file.
Check:  LOOK: open out/fig/wpn_bayonet_8.jpg; it shows 6 blades at 88 px.
Expect: The level 8 picture shows the level 8 pattern.
If stuck: The pictures are not stored in the repository; they are rebuilt each time.

### P037.23  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the Bayonet Ghera and what, if anything, differs from its design in docs/bible/weapon-bayonet.md.
Read:   docs/asbuilt/weapon-bayonet.md, test/rules/weapon-bayonet.test.ts
Change: docs/asbuilt/weapon-bayonet.md
Do:     1. Use five headings: Numbers, Behaviour, Look and sound, Performance, Differences. 2. Under Numbers and Behaviour write one or two lines each and copy the name of a test from test/rules/weapon-bayonet.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/weapon-bayonet.md beside test/rules/weapon-bayonet.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Keep it under 25 lines: it is a receipt, not a manual.

### P037.24  Run the izzat check on new text   [SOL] [T1]
Goal:   Every word added for the Bayonet Ghera obeys the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: bayonet strings are clean". 2. Collect every string key containing bayonet and check each against docs/DENY_WORDS.txt. 3. Assert no real name of a place, person, unit or operation appears.
Check:  npm run test:one -- "izzat: bayonet strings are clean"
Expect: 1 pass, 0 fail
If stuck: INSAS, LMG and Bofors are equipment names the owner chose; they are on the allow list.

### P037.25  Phase gate: Weapon: Bayonet Ghera   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P037/spec.md, specs/P037/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P037/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

### P037.26  Separate contact potential from gaps in the orbit   [SOL] [T1]
Goal:   Measure one stationary dummy and another that follows a blade.
Read:   tools/range.ts, test/app/range.test.ts
Change: tools/range.ts, test/app/range.test.ts
Do:     Extend the rotating range with the blade path and read damage from real simulation contacts. Preserve radial measurements.
Check:  npm run test:one -- "range: orbit damage"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

### P037.27  Separate pale blades from snow in overhead view   [SOL] [T1]
Goal:   Show the actual reach and grip at a glance against all three snow tones.
Read:   src/render/draw.ts
Change: src/render/draw.ts
Do:     Draw a dark contour behind the existing 36 px blade. Keep angle, reach, timing and grip unchanged.
Check:  LOOK: node tools/shots.ts weapons then inspect bayonet levels 1, 4 and 8.
Expect: Each grip leads into visible steel on snow, with no change to the rules.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- test/rules/weapon-bayonet.test.ts checks all eight levels, contact arcs, cooldowns, visibility, upgrades and actual damage. Six repairs were needed because the original cards assumed a projectile weapon and continuous time. The alternate checks exercise real collisions and the 30 Hz clock.
- docs/asbuilt/weapon-bayonet.md records stationary damage of 6.13 and 51.60 outside tolerance. Following a blade yields 21.87 and 90.00 against references of 24 and 100. Keep the fixed-target exception for P097.
- The range shows two, four and six outlined blades. The design tests check effects, sounds, haptics, unlock, hint and Izzat.
- docs/BASELINE.md retains all three 200-opponent percentiles. All three pass the tail budget despite an individual 100.713 ms outlier.
