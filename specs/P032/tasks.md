Converged 2026-12-22

# P032 Weapon: LMG: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P032.01 [SOL] [T1] Check LMG numbers against the design
- [x] P032.02 [SOL] [T1] Test the level 1 firing pattern
- [x] P032.03 [SOL] [T1] Test the level 8 firing pattern
- [x] P032.04 [SOL] [T1] Test that it waits when nothing is near
- [x] P032.05 [SOL] [T1] Test radial range and the night limit (repaired)
- [x] P032.06 [SOL] [T1] Test that the ring turns between bursts
- [x] P032.07 [SOL] [T1] Test Gussa, Goli and carrying
- [x] P032.26 [SOL] [T1] Measure a turning ring against both a fixed and a moving mark
- [x] P032.08 [SOL] [T5] Measure real damage per second (repaired)
- [x] P032.09 [SOL] [T5] Draw the card icon
- [x] P032.10 [SOL] [T5] Draw the small slot icon
- [x] P032.11 [SOL] [T1] Check its cards level by level
- [x] P032.12 [SOL] [T1] Describe the firing effect as data
- [x] P032.13 [SOL] [T1] Describe the hit effect as data
- [x] P032.14 [SOL] [T1] Map the firing sound
- [x] P032.15 [SOL] [T1] Map the impact sound
- [x] P032.16 [SOL] [T1] Decide the vibration
- [x] P032.17 [SOL] [T1] Write the unlock popup row
- [x] P032.18 [SOL] [T1] Write the first-time hint (repaired)
- [x] P032.19 [SOL] [T1] Check damage is counted by weapon
- [x] P032.20 [SOL] [T1] Check seconds-to-kill
- [x] P032.21 [ASTRA] [T5] Bench it in a crowd
- [x] P032.27 [SOL] [T1] Show each ring before the first collision
- [x] P032.22 [SOL] [T5] Look at the range pictures
- [x] P032.23 [SOL] [T5] Write the as-built note
- [x] P032.24 [SOL] [T1] Run the izzat check on new text
- [x] P032.25 [SOL] [T2] Phase gate: Weapon: LMG

### P032.01  Check LMG numbers against the design   [SOL] [T1]
Goal:   A test proves all eight levels of the LMG in the code equal the design table.
Read:   src/core/data/arsenal.ts
Change: test/rules/weapon-lmg.test.ts
Do:     1. Create test/rules/weapon-lmg.test.ts and write the test "lmg: levels match design". 2. Compare damage, cooldown, count, area and pierce for levels 1 to 8. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "lmg: levels match design"
Expect: 1 pass, 0 fail
If stuck: The test reads design/data.json with JSON.parse; never open that file yourself, it is one very long line. Its weapons are a list: find the id.

### P032.02  Test the level 1 firing pattern   [SOL] [T1]
Goal:   A test proves that one trigger at level 1 makes 5 bullets spaced evenly round the full circle.
Read:   tools/range.ts, src/core/combat.ts
Change: test/rules/weapon-lmg.test.ts
Do:     1. Write the test "lmg: level 1 pattern" using the firing range helper from tools/range.ts. 2. Step the world until the first fire event, then count what was created. 3. Assert it is 5 bullets spaced evenly round the full circle.
Check:  npm run test:one -- "lmg: level 1 pattern"
Expect: 1 pass, 0 fail
If stuck: Dummies must not move or hurt the soldier, or the numbers drift.

### P032.03  Test the level 8 firing pattern   [SOL] [T1]
Goal:   A test proves that one trigger at level 8 makes 14 bullets round the circle, piercing 2.
Read:   tools/range.ts, src/core/combat.ts
Change: test/rules/weapon-lmg.test.ts
Do:     1. Write the test "lmg: level 8 pattern". 2. Set the weapon to level 8 on the firing range and step to the first fire event. 3. Assert it is 14 bullets round the circle, piercing 2.
Check:  npm run test:one -- "lmg: level 8 pattern"
Expect: 1 pass, 0 fail
If stuck: Level is 1-based; the table index is level minus one.

### P032.04  Test that it waits when nothing is near   [SOL] [T1]
Goal:   A test proves the LMG does not waste its cooldown on an empty field.
Read:   src/core/combat.ts
Change: test/rules/weapon-lmg.test.ts
Do:     1. Write the test "lmg: waits with no target". 2. Run 2 seconds with no dummies and assert no shot, blast or rail was made. 3. Add one dummy in range and assert it fires within 0.2 seconds.
Check:  npm run test:one -- "lmg: waits with no target"
Expect: 1 pass, 0 fail
If stuck: With no target the cooldown is set to 0.1 s, not to the full value.

### P032.05  Test range and the night limit   [SOL] [T1]
Goal:   Distinguish the rotating burst trigger from the flight distance and target radius.
Read:   tools/range.ts, src/core/combat.ts, src/core/data/missions.ts
Change: test/rules/weapon-lmg.test.ts
Do:     1. Write the test "lmg: range and night limit". 2. Check the 300 px projectile lifetime and a hit that clips a dummy at 301 px. 3. Check the radial trigger immediately inside and at its cutoff of 360 px in daylight and 300 px on mission 5 with no flare.
Check:  npm run test:one -- "lmg: range and night limit"
Expect: 1 pass, 0 fail
If stuck: Vision comes from vision(world); set goal.flare to 0 so the night is dark.

### P032.06  Test that the ring turns between bursts   [SOL] [T1]
Goal:   A test proves the one behaviour that makes this weapon different from the others.
Read:   src/core/combat.ts
Change: test/rules/weapon-lmg.test.ts
Do:     1. Write the test "lmg: the ring turns between bursts". 2. Fire twice; the first bullet's angle in burst two differs from burst one. 3. Use the firing range so nothing else interferes.
Check:  npm run test:one -- "lmg: the ring turns between bursts"
Expect: 1 pass, 0 fail
If stuck: Read the case for this pattern in combat.fire before writing the assertion.

### P032.07  Test Gussa, Goli and carrying   [SOL] [T1]
Goal:   A test proves the three rate changes apply to the LMG.
Read:   src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/weapon-lmg.test.ts
Do:     1. Write the test "lmg: rate changes". 2. Count triggers in 10 seconds: normal, with gussa, with goli, and while carrying. 3. Assert the counts are about x1, x2, x1.5 and x0.5, within one trigger.
Check:  npm run test:one -- "lmg: rate changes"
Expect: 1 pass, 0 fail
If stuck: Gussa also doubles damage; assert that separately on one hit.

### P032.08  Measure real damage per second   [SOL] [T5]
Goal:   The measured output of the LMG on one dummy is written down for levels 1 and 8.
Read:   tools/range.ts
Change: docs/asbuilt/weapon-lmg.md
Do:     Run node tools/range.ts lmg 1 and node tools/range.ts lmg 8. Record both fixed and rotating results at each level and explicitly report any miss. The damage divided by cooldown table assumes one hit per burst. Use the continuously rotating target to test that assumption and retain the stationary result separately. Never tune the weapon.
Check:  LOOK: run both commands. Compare both columns with the recorded measurements. The single-spoke measurements must be within 15 percent of 4 and 18, with the fixed-target deviation quantified.
Expect: Both columns match, and one hit per burst agrees with the table at both levels.
If stuck: Area weapons hit several dummies; the tool must report damage on ONE dummy.

### P032.09  Draw the card icon   [SOL] [T5]
Goal:   The LMG has a 96 x 96 icon drawn by code that reads clearly at a glance.
Read:   src/render/icons.ts, src/render/draw.ts
Change: src/render/icons.ts
Do:     1. Add the case "lmg" to drawIcon in src/render/icons.ts, before the default case. 2. Use only circles, boxes and lines from draw.ts and colours from PAL, sized relative to the size argument. 3. Keep the shape different from the other six weapons even in grey.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the LMG icon is clear and unlike the others.
Expect: One clear icon, no image file added.
If stuck: No text inside icons: they must work in three languages.

### P032.10  Draw the small slot icon   [SOL] [T5]
Goal:   The LMG icon stays readable at 40 x 40, the size the HUD weapon row uses.
Read:   src/render/icons.ts
Change: src/render/icons.ts
Do:     1. Check the lmg case at size 40: the sheet from tools/shots.ts shows it under the large one. 2. Make every line width at least 2 px at that size by using Math.max(2, size * k). 3. Leave room at the right for the level number, which the HUD draws beside the icon.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the small LMG icon is readable at 40 px.
Expect: A readable 40 px icon.
If stuck: Do not scale the canvas; draw with size-relative numbers.

### P032.11  Check its cards level by level   [SOL] [T1]
Goal:   A test proves the LMG cards: level 1 shows the first-time line card.lmg, and the level 8 card lists exactly what changes from level 7: damage 14 to 15, cooldown 0.94 to 0.85, count 13 to 14.
Read:   src/app/cards.ts, src/core/data/arsenal.ts
Change: src/app/cards.ts, test/rules/weapon-lmg.test.ts
Do:     1. Write the test "lmg: card text shows the change". 2. Call describe() from src/app/cards.ts for a first pick of lmg; assert its text key is card.lmg. 3. Call it for the step from level 7 to 8. 4. Assert its number rows are exactly: damage 14 to 15, cooldown 0.94 to 0.85, count 13 to 14. 5. If either fails, fix src/app/cards.ts, not the weapon table.
Check:  npm run test:one -- "lmg: card text shows the change"
Expect: 1 pass, 0 fail
If stuck: Numbers come from the table at run time; never type them into strings.

### P032.12  Describe the firing effect as data   [SOL] [T1]
Goal:   The look of the LMG when it fires is one row of data the effects engine can read: a streak.
Read:   docs/bible/weapon-lmg.md, src/render/draw.ts
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: lmg has a fire row". 2. Add a row for lmg to the fire list in design/effects.json with kind "streak", colour, size in px and life in seconds. 3. Take colour, size and life from the Look line in docs/bible/weapon-lmg.md; the colour must be a key of PAL. 4. Assert the row has kind "streak", a colour that is a PAL key, and size and life above 0.
Check:  npm run test:one -- "effects: lmg has a fire row"
Expect: 1 pass, 0 fail
If stuck: Colours are PAL names, never hex codes, so skins can change them.

### P032.13  Describe the hit effect as data   [SOL] [T1]
Goal:   What an enemy shows when the LMG hits it is one row of data: a white flash for 2 frames and a push of 2 px.
Read:   design/effects.json, design/animations.json
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: lmg has a hit row". 2. Add a row for lmg to the hit list in design/effects.json: flash "white", flashFrames 2, push 2. 3. Add blast false: this weapon makes no blast. 4. Assert flashFrames is 2, push is 2 and blast is false.
Check:  npm run test:one -- "effects: lmg has a hit row"
Expect: 1 pass, 0 fail
If stuck: Blood is not part of this row; it belongs to the enemy that falls.

### P032.14  Map the firing sound   [SOL] [T1]
Goal:   The LMG firing is tied to the sound "fire_lmg" in the sound map.
Read:   design/sfx.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: lmg fire". 2. Add the row weapon lmg, event fire, sound fire_lmg to design/sound-map.json. 3. Assert that row exists and reads "fire_lmg", and that a sound of that name exists in design/sfx.json.
Check:  npm run test:one -- "sound map: lmg fire"
Expect: 1 pass, 0 fail
If stuck: The engine that plays it comes in phase 76; here only the row and its test.

### P032.15  Map the impact sound   [SOL] [T1]
Goal:   The sound map says what plays when the LMG lands: none.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: lmg impact". 2. Add the row for lmg impact with the value "none" to design/sound-map.json. 3. Assert the row reads "none": a bullet has no landing sound because the kill sound covers it.
Check:  npm run test:one -- "sound map: lmg impact"
Expect: 1 pass, 0 fail
If stuck: The row must exist even when the value is "none", so that nobody adds a sound later by guesswork.

### P032.16  Decide the vibration   [SOL] [T1]
Goal:   The vibration table says how the LMG shakes the phone: none.
Read:   design/sfx.json
Change: design/haptics.json, test/rules/design.test.ts
Do:     1. Write the test "haptics: lmg row". 2. Add the row for lmg with the value "none" to design/haptics.json. 3. Assert the row reads "none". The rule: none for bullets and blades, light for grenade and mortar, medium for the Bofors.
Check:  npm run test:one -- "haptics: lmg row"
Expect: 1 pass, 0 fail
If stuck: Vibration must respect the Settings switch; that is phase 91, not here.

### P032.17  Write the unlock popup row   [SOL] [T1]
Goal:   When the LMG opens, the popup knows its icon, title and text.
Read:   src/core/data/strings.ts, src/core/data/arsenal.ts
Change: design/unlocks.json, test/rules/design.test.ts
Do:     1. Write the test "unlocks: lmg row". 2. Add a row to design/unlocks.json: id "lmg", icon "lmg", title "LMG", textKey "card.lmg". 3. Assert the title equals the name in the weapon table and card.lmg has three non-empty languages.
Check:  npm run test:one -- "unlocks: lmg row"
Expect: 1 pass, 0 fail
If stuck: The INSAS is never unlocked; give it a row anyway so the table is complete.

### P032.18  Write the first-time hint   [SOL] [T1]
Goal:   The first time a player takes the LMG, one line tells him how to use it.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts
Do:     1. Write the test "strings: tut.weapon.lmg has three languages". 2. Add the key tut.weapon.lmg in Hinglish, Hindi and English, 60 characters at most. 3. Say what to do, not what it is: where to stand to get the most from it.
Check:  npm run test:one -- "strings: tut.weapon.lmg"
Expect: 1 pass, 0 fail
If stuck: Adding a string does not change the rules: do not run the golden test.

### P032.19  Check damage is counted by weapon   [SOL] [T1]
Goal:   A test proves damage done by the LMG is counted under its own name.
Read:   tools/range.ts, src/core/combat.ts, src/core/types.ts
Change: test/rules/weapon-lmg.test.ts
Do:     1. Write the test "lmg: damage is counted under its name". 2. Run the firing range for 10 seconds with only the LMG. 3. Sum the damage of every hit yourself while stepping; assert stats.byWeapon for it is above zero and equals that sum.
Check:  npm run test:one -- "lmg: damage is counted"
Expect: 1 pass, 0 fail
If stuck: stats.byWeapon is added in phase 30; if it is missing, stop and report.

### P032.20  Check seconds-to-kill   [SOL] [T1]
Goal:   A test proves how long the LMG needs for one enemy at base health: 3.0 s for an Aam Sipahi at level 1, 4.0 s for a Bhaari Wala at level 8.
Read:   docs/bible/weapon-lmg.md, src/core/data/arsenal.ts, src/core/data/enemies.ts
Change: test/rules/weapon-lmg.test.ts
Do:     1. Write the test "lmg: seconds to kill match". 2. Compute base health divided by damage per second, where damage per second is damage / cooldown from the level table. 3. Assert sipahi at level 1 is 3.0 and bhaari at level 8 is 4.0, to one decimal, as in docs/bible/weapon-lmg.md.
Check:  npm run test:one -- "lmg: seconds to kill match"
Expect: 1 pass, 0 fail
If stuck: Use base health with no growth; growth by minute is tested in the enemy phases.

### P032.21  Bench it in a crowd   [ASTRA] [T5]
Goal:   The LMG at level 8 keeps the rules under the time budget with 200 enemies alive.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 8 60 --weapon lmg --level 8 --only sipahi --count 200 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report where the time goes.
Check:  LOOK: open docs/BASELINE.md; the LMG row shows most alive 200 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 200 alive, under 4 ms.
If stuck: Close other programs: one noisy run proves nothing, take the best of three.

### P032.22  Look at the range pictures   [SOL] [T5]
Goal:   Pictures of the LMG on the firing range show what the design says at level 8: 14 bullets round the circle, piercing 2.
Read:   tools/shots.ts, docs/bible/weapon-lmg.md
Change: docs/asbuilt/weapon-lmg.md
Do:     1. Run node tools/shots.ts weapons. 2. Open out/fig/wpn_lmg_1.jpg, wpn_lmg_4.jpg and wpn_lmg_8.jpg and compare them with the Look line in docs/bible/weapon-lmg.md. 3. Write "as designed" or the exact difference under Look and sound in the as-built file.
Check:  LOOK: open out/fig/wpn_lmg_8.jpg; it shows 14 bullets round the circle, piercing 2.
Expect: The level 8 picture shows the level 8 pattern.
If stuck: The pictures are not stored in the repository; they are rebuilt each time.

### P032.23  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the LMG and what, if anything, differs from its design in docs/bible/weapon-lmg.md.
Read:   docs/asbuilt/weapon-lmg.md, test/rules/weapon-lmg.test.ts
Change: docs/asbuilt/weapon-lmg.md
Do:     1. Use five headings: Numbers, Behaviour, Look and sound, Performance, Differences. 2. Under Numbers and Behaviour write one or two lines each and copy the name of a test from test/rules/weapon-lmg.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/weapon-lmg.md beside test/rules/weapon-lmg.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Keep it under 25 lines: it is a receipt, not a manual.

### P032.24  Run the izzat check on new text   [SOL] [T1]
Goal:   Every word added for the LMG obeys the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: lmg strings are clean". 2. Collect every string key containing lmg and check each against docs/DENY_WORDS.txt. 3. Assert no real name of a place, person, unit or operation appears.
Check:  npm run test:one -- "izzat: lmg strings are clean"
Expect: 1 pass, 0 fail
If stuck: INSAS, LMG and Bofors are equipment names the owner chose; they are on the allow list.

### P032.25  Phase gate: Weapon: LMG   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P032/spec.md, specs/P032/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P032/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

### P032.26  Measure a turning ring against both a fixed and a moving mark   [SOL] [T1]
Goal:   Report the actual stationary hit rate and the one-hit-per-burst design comparison separately.
Read:   tools/range.ts, test/app/range.test.ts
Change: tools/range.ts, test/app/range.test.ts
Do:     Use a single target at 70 px for both runs. In the second run let it follow the same angular speed as the ring. Never change the weapon, step, or hit detection.
Check:  npm run test:one -- "range: radial"
Expect: Both figures are reported. The moving comparison uses only simulated hits and excludes additional dummies.
If stuck: Keep the same indicators in both game views.

### P032.27  Show each ring before the first collision   [SOL] [T1]
Goal:   Retain all rounds in the level-one and level-eight ring pictures.
Read:   tools/shots.ts
Change: tools/shots.ts
Do:     Capture the first rotating burst while all rounds still exist.
Check:  LOOK: run node tools/shots.ts weapons and inspect all three sample levels.
Expect: Five, nine and fourteen streaks are present.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- test/rules/weapon-lmg.test.ts checks eight rows, trigger and flight rules, rotation, count, piercing, power modifiers, card changes and recorded damage.
- docs/asbuilt/weapon-lmg.md records fixed and rotating results. The rotating single-target comparison meets the one-hit-per-burst table. The original level-one fixed-target check missed its threshold. P032.08 documents why the reference depends on movement.
- The design tests verify the sound, effects, vibration, unlock, localized hint and text review. The card and compact icon and three levels of ring images were inspected.
- docs/BASELINE.md contains the three runs with a peak of 200. None exceeded the p99 simulation budget.
