Converged 2026-12-22

# P034 Weapon: Grenade: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P034.01 [SOL] [T1] Check Grenade numbers against the design
- [x] P034.02 [SOL] [T1] Test the level 1 firing pattern
- [x] P034.03 [SOL] [T1] Test the level 8 firing pattern
- [x] P034.04 [SOL] [T1] Test that it waits when nothing is near
- [x] P034.05 [SOL] [T1] Test range and the night limit
- [x] P034.06 [SOL] [T1] Test that the blast stays where it was thrown
- [x] P034.07 [SOL] [T1] Test Gussa, Goli and carrying
- [x] P034.26 [SOL] [T1] Distinguish one blast from all impacts on one mark
- [x] P034.08 [SOL] [T5] Measure real damage per second (repaired)
- [x] P034.09 [SOL] [T5] Draw the card icon
- [x] P034.10 [SOL] [T5] Draw the small slot icon
- [x] P034.11 [SOL] [T1] Check its cards level by level
- [x] P034.12 [SOL] [T1] Describe the firing effect as data
- [x] P034.13 [SOL] [T1] Describe the hit effect as data
- [x] P034.14 [SOL] [T1] Map the firing sound
- [x] P034.15 [SOL] [T1] Map the impact sound
- [x] P034.16 [SOL] [T1] Decide the vibration
- [x] P034.17 [SOL] [T1] Write the unlock popup row
- [x] P034.18 [SOL] [T1] Write the first-time hint (repaired)
- [x] P034.19 [SOL] [T1] Check damage is counted by weapon
- [x] P034.20 [SOL] [T1] Check seconds-to-kill
- [x] P034.21 [ASTRA] [T5] Bench it in a crowd
- [x] P034.27 [SOL] [T1] Frame every grenade warning on the range
- [x] P034.22 [SOL] [T5] Look at the range pictures
- [x] P034.23 [SOL] [T5] Write the as-built note
- [x] P034.24 [SOL] [T1] Run the izzat check on new text
- [x] P034.25 [SOL] [T2] Phase gate: Weapon: Grenade

### P034.01  Check Grenade numbers against the design   [SOL] [T1]
Goal:   A test proves all eight levels of the Grenade in the code equal the design table.
Read:   src/core/data/arsenal.ts
Change: test/rules/weapon-grenade.test.ts
Do:     1. Create test/rules/weapon-grenade.test.ts and write the test "grenade: levels match design". 2. Compare damage, cooldown, count, area and pierce for levels 1 to 8. 3. Change no number; if one differs, stop and report it.
Check:  npm run test:one -- "grenade: levels match design"
Expect: 1 pass, 0 fail
If stuck: The test reads design/data.json with JSON.parse; never open that file yourself, it is one very long line. Its weapons are a list: find the id.

### P034.02  Test the level 1 firing pattern   [SOL] [T1]
Goal:   A test proves that one trigger at level 1 makes one blast of radius 72 px with a 0.55 s fuse on the nearest dummy.
Read:   tools/range.ts, src/core/combat.ts
Change: test/rules/weapon-grenade.test.ts
Do:     1. Write the test "grenade: level 1 pattern" using the firing range helper from tools/range.ts. 2. Step the world until the first fire event, then count what was created. 3. Assert it is one blast of radius 72 px with a 0.55 s fuse on the nearest dummy.
Check:  npm run test:one -- "grenade: level 1 pattern"
Expect: 1 pass, 0 fail
If stuck: Dummies must not move or hurt the soldier, or the numbers drift.

### P034.03  Test the level 8 firing pattern   [SOL] [T1]
Goal:   A test proves that one trigger at level 8 makes 3 blasts of radius 112 px.
Read:   tools/range.ts, src/core/combat.ts
Change: test/rules/weapon-grenade.test.ts
Do:     1. Write the test "grenade: level 8 pattern". 2. Set the weapon to level 8 on the firing range and step to the first fire event. 3. Assert it is 3 blasts of radius 112 px.
Check:  npm run test:one -- "grenade: level 8 pattern"
Expect: 1 pass, 0 fail
If stuck: Level is 1-based; the table index is level minus one.

### P034.04  Test that it waits when nothing is near   [SOL] [T1]
Goal:   A test proves the Grenade does not waste its cooldown on an empty field.
Read:   src/core/combat.ts
Change: test/rules/weapon-grenade.test.ts
Do:     1. Write the test "grenade: waits with no target". 2. Run 2 seconds with no dummies and assert no shot, blast or rail was made. 3. Add one dummy in range and assert it fires within 0.2 seconds.
Check:  npm run test:one -- "grenade: waits with no target"
Expect: 1 pass, 0 fail
If stuck: With no target the cooldown is set to 0.1 s, not to the full value.

### P034.05  Test range and the night limit   [SOL] [T1]
Goal:   A test proves the Grenade cannot aim beyond its range or beyond what the soldier can see.
Read:   tools/range.ts, src/core/combat.ts, src/core/data/missions.ts
Change: test/rules/weapon-grenade.test.ts
Do:     1. Write the test "grenade: range and night limit". 2. Place one dummy just outside 340 px and assert it is never hurt. 3. Repeat on mission 5 with the dummy at 300 px and no flare; assert it is not targeted.
Check:  npm run test:one -- "grenade: range and night limit"
Expect: 1 pass, 0 fail
If stuck: Vision comes from vision(world); set goal.flare to 0 so the night is dark.

### P034.06  Test that the blast stays where it was thrown   [SOL] [T1]
Goal:   A test proves the one behaviour that makes this weapon different from the others.
Read:   src/core/combat.ts
Change: test/rules/weapon-grenade.test.ts
Do:     1. Write the test "grenade: the blast stays where thrown". 2. Move the target dummy 200 px after the throw; it takes no damage when the fuse ends. 3. Use the firing range so nothing else interferes.
Check:  npm run test:one -- "grenade: the blast stays where thrown"
Expect: 1 pass, 0 fail
If stuck: Read the case for this pattern in combat.fire before writing the assertion.

### P034.07  Test Gussa, Goli and carrying   [SOL] [T1]
Goal:   A test proves the three rate changes apply to the Grenade.
Read:   src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/weapon-grenade.test.ts
Do:     1. Write the test "grenade: rate changes". 2. Count triggers in 10 seconds: normal, with gussa, with goli, and while carrying. 3. Assert the counts are about x1, x2, x1.5 and x0.5, within one trigger.
Check:  npm run test:one -- "grenade: rate changes"
Expect: 1 pass, 0 fail
If stuck: Gussa also doubles damage; assert that separately on one hit.

### P034.08  Measure real damage per second   [SOL] [T5]
Goal:   The measured output of the Grenade on one dummy is written down for levels 1 and 8.
Read:   tools/range.ts
Change: docs/asbuilt/weapon-grenade.md
Do:     Run node tools/range.ts grenade 1 and node tools/range.ts grenade 8. Retain the total from all blasts on a single target and the first blast of every sequence. Record any full-sequence deviation from 10 and 56 for the balance review. Keep all weapon values untouched.
Check:  LOOK: verify both columns and the counts against the live measurements. For the single-blast reference, check the first blast per firing cycle against the table within 15 percent. Do not treat it as the entire sequence.
Expect: The actual combined result and first-blast result are recorded separately. The single-blast figure matches the reference within tolerance.
If stuck: Area weapons hit several dummies; the tool must report damage on ONE dummy.

### P034.09  Draw the card icon   [SOL] [T5]
Goal:   The Grenade has a 96 x 96 icon drawn by code that reads clearly at a glance.
Read:   src/render/icons.ts, src/render/draw.ts
Change: src/render/icons.ts
Do:     1. Add the case "grenade" to drawIcon in src/render/icons.ts, before the default case. 2. Use only circles, boxes and lines from draw.ts and colours from PAL, sized relative to the size argument. 3. Keep the shape different from the other six weapons even in grey.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the Grenade icon is clear and unlike the others.
Expect: One clear icon, no image file added.
If stuck: No text inside icons: they must work in three languages.

### P034.10  Draw the small slot icon   [SOL] [T5]
Goal:   The Grenade icon stays readable at 40 x 40, the size the HUD weapon row uses.
Read:   src/render/icons.ts
Change: src/render/icons.ts
Do:     1. Check the grenade case at size 40: the sheet from tools/shots.ts shows it under the large one. 2. Make every line width at least 2 px at that size by using Math.max(2, size * k). 3. Leave room at the right for the level number, which the HUD draws beside the icon.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the small Grenade icon is readable at 40 px.
Expect: A readable 40 px icon.
If stuck: Do not scale the canvas; draw with size-relative numbers.

### P034.11  Check its cards level by level   [SOL] [T1]
Goal:   A test proves the Grenade cards: level 1 shows the first-time line card.grenade, and the level 8 card lists exactly what changes from level 7: damage 76 to 84, cooldown 1.64 to 1.5, area 106 to 112.
Read:   src/app/cards.ts, src/core/data/arsenal.ts
Change: src/app/cards.ts, test/rules/weapon-grenade.test.ts
Do:     1. Write the test "grenade: card text shows the change". 2. Call describe() from src/app/cards.ts for a first pick of grenade; assert its text key is card.grenade. 3. Call it for the step from level 7 to 8. 4. Assert its number rows are exactly: damage 76 to 84, cooldown 1.64 to 1.5, area 106 to 112. 5. If either fails, fix src/app/cards.ts, not the weapon table.
Check:  npm run test:one -- "grenade: card text shows the change"
Expect: 1 pass, 0 fail
If stuck: Numbers come from the table at run time; never type them into strings.

### P034.12  Describe the firing effect as data   [SOL] [T1]
Goal:   The look of the Grenade when it fires is one row of data the effects engine can read: a disc.
Read:   docs/bible/weapon-grenade.md, src/render/draw.ts
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: grenade has a fire row". 2. Add a row for grenade to the fire list in design/effects.json with kind "disc", colour, size in px and life in seconds. 3. Take colour, size and life from the Look line in docs/bible/weapon-grenade.md; the colour must be a key of PAL. 4. Assert the row has kind "disc", a colour that is a PAL key, and size and life above 0.
Check:  npm run test:one -- "effects: grenade has a fire row"
Expect: 1 pass, 0 fail
If stuck: Colours are PAL names, never hex codes, so skins can change them.

### P034.13  Describe the hit effect as data   [SOL] [T1]
Goal:   What an enemy shows when the Grenade hits it is one row of data: a white flash for 2 frames and a push of 2 px.
Read:   design/effects.json, design/animations.json
Change: design/effects.json, test/rules/design.test.ts
Do:     1. Write the test "effects: grenade has a hit row". 2. Add a row for grenade to the hit list in design/effects.json: flash "white", flashFrames 2, push 2. 3. Add blast true: the blast picture itself is described once in design/animations.json, not here. 4. Assert flashFrames is 2, push is 2 and blast is true.
Check:  npm run test:one -- "effects: grenade has a hit row"
Expect: 1 pass, 0 fail
If stuck: Blood is not part of this row; it belongs to the enemy that falls.

### P034.14  Map the firing sound   [SOL] [T1]
Goal:   The Grenade firing is tied to the sound "lob" in the sound map.
Read:   design/sfx.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: grenade fire". 2. Add the row weapon grenade, event fire, sound lob to design/sound-map.json. 3. Assert that row exists and reads "lob", and that a sound of that name exists in design/sfx.json.
Check:  npm run test:one -- "sound map: grenade fire"
Expect: 1 pass, 0 fail
If stuck: The engine that plays it comes in phase 76; here only the row and its test.

### P034.15  Map the impact sound   [SOL] [T1]
Goal:   The sound map says what plays when the Grenade lands: boom.
Read:   design/sfx.json, design/sound-map.json
Change: design/sound-map.json, test/rules/design.test.ts
Do:     1. Write the test "sound map: grenade impact". 2. Add the row for grenade impact with the value "boom" to design/sound-map.json. 3. Assert the row reads "boom" and that a sound of that name exists in design/sfx.json with maxPerSecond set.
Check:  npm run test:one -- "sound map: grenade impact"
Expect: 1 pass, 0 fail
If stuck: The row must exist even when the value is "none", so that nobody adds a sound later by guesswork.

### P034.16  Decide the vibration   [SOL] [T1]
Goal:   The vibration table says how the Grenade shakes the phone: light.
Read:   design/sfx.json
Change: design/haptics.json, test/rules/design.test.ts
Do:     1. Write the test "haptics: grenade row". 2. Add the row for grenade with the value "light" to design/haptics.json. 3. Assert the row reads "light". The rule: none for bullets and blades, light for grenade and mortar, medium for the Bofors.
Check:  npm run test:one -- "haptics: grenade row"
Expect: 1 pass, 0 fail
If stuck: Vibration must respect the Settings switch; that is phase 91, not here.

### P034.17  Write the unlock popup row   [SOL] [T1]
Goal:   When the Grenade opens, the popup knows its icon, title and text.
Read:   src/core/data/strings.ts, src/core/data/arsenal.ts
Change: design/unlocks.json, test/rules/design.test.ts
Do:     1. Write the test "unlocks: grenade row". 2. Add a row to design/unlocks.json: id "grenade", icon "grenade", title "Grenade", textKey "card.grenade". 3. Assert the title equals the name in the weapon table and card.grenade has three non-empty languages.
Check:  npm run test:one -- "unlocks: grenade row"
Expect: 1 pass, 0 fail
If stuck: The INSAS is never unlocked; give it a row anyway so the table is complete.

### P034.18  Write the first-time hint   [SOL] [T1]
Goal:   The first time a player takes the Grenade, one line tells him how to use it.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts
Do:     1. Write the test "strings: tut.weapon.grenade has three languages". 2. Add the key tut.weapon.grenade in Hinglish, Hindi and English, 60 characters at most. 3. Say what to do, not what it is: where to stand to get the most from it.
Check:  npm run test:one -- "strings: tut.weapon.grenade"
Expect: 1 pass, 0 fail
If stuck: Adding a string does not change the rules: do not run the golden test.

### P034.19  Check damage is counted by weapon   [SOL] [T1]
Goal:   A test proves damage done by the Grenade is counted under its own name.
Read:   tools/range.ts, src/core/combat.ts, src/core/types.ts
Change: test/rules/weapon-grenade.test.ts
Do:     1. Write the test "grenade: damage is counted under its name". 2. Run the firing range for 10 seconds with only the Grenade. 3. Sum the damage of every hit yourself while stepping; assert stats.byWeapon for it is above zero and equals that sum.
Check:  npm run test:one -- "grenade: damage is counted"
Expect: 1 pass, 0 fail
If stuck: stats.byWeapon is added in phase 30; if it is missing, stop and report.

### P034.20  Check seconds-to-kill   [SOL] [T1]
Goal:   A test proves how long the Grenade needs for one enemy at base health: 1.2 s for an Aam Sipahi at level 1, 1.2 s for a Bhaari Wala at level 8.
Read:   docs/bible/weapon-grenade.md, src/core/data/arsenal.ts, src/core/data/enemies.ts
Change: test/rules/weapon-grenade.test.ts
Do:     1. Write the test "grenade: seconds to kill match". 2. Compute base health divided by damage per second, where damage per second is damage / cooldown from the level table. 3. Assert sipahi at level 1 is 1.2 and bhaari at level 8 is 1.2, to one decimal, as in docs/bible/weapon-grenade.md.
Check:  npm run test:one -- "grenade: seconds to kill match"
Expect: 1 pass, 0 fail
If stuck: Use base health with no growth; growth by minute is tested in the enemy phases.

### P034.21  Bench it in a crowd   [ASTRA] [T5]
Goal:   The Grenade at level 8 keeps the rules under the time budget with 200 enemies alive.
Read:   tools/bench.ts, docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run node tools/bench.ts 8 60 --weapon grenade --level 8 --only sipahi --count 200 three times. 2. Write the best run into docs/BASELINE.md: most alive, mean and slowest 1 percent tick time. 3. If the slowest 1 percent is over 4 ms, stop and report where the time goes.
Check:  LOOK: open docs/BASELINE.md; the Grenade row shows most alive 200 and a slowest-1-percent tick under 4 ms.
Expect: A new row: 200 alive, under 4 ms.
If stuck: Close other programs: one noisy run proves nothing, take the best of three.

### P034.22  Look at the range pictures   [SOL] [T5]
Goal:   Pictures of the Grenade on the firing range show what the design says at level 8: 3 blasts of radius 112 px.
Read:   tools/shots.ts, docs/bible/weapon-grenade.md
Change: docs/asbuilt/weapon-grenade.md
Do:     1. Run node tools/shots.ts weapons. 2. Open out/fig/wpn_grenade_1.jpg, wpn_grenade_4.jpg and wpn_grenade_8.jpg and compare them with the Look line in docs/bible/weapon-grenade.md. 3. Write "as designed" or the exact difference under Look and sound in the as-built file.
Check:  LOOK: open out/fig/wpn_grenade_8.jpg; it shows 3 blasts of radius 112 px.
Expect: The level 8 picture shows the level 8 pattern.
If stuck: The pictures are not stored in the repository; they are rebuilt each time.

### P034.23  Write the as-built note   [SOL] [T5]
Goal:   One short file says what was checked for the Grenade and what, if anything, differs from its design in docs/bible/weapon-grenade.md.
Read:   docs/asbuilt/weapon-grenade.md, test/rules/weapon-grenade.test.ts
Change: docs/asbuilt/weapon-grenade.md
Do:     1. Use five headings: Numbers, Behaviour, Look and sound, Performance, Differences. 2. Under Numbers and Behaviour write one or two lines each and copy the name of a test from test/rules/weapon-grenade.test.ts that proves the line. 3. Under the other headings write what was looked at; under Differences write "none" or the exact difference.
Check:  LOOK: open docs/asbuilt/weapon-grenade.md beside test/rules/weapon-grenade.test.ts; five headings, none empty, and every test name in the note is found in the test file.
Expect: Five filled headings; every named test exists.
If stuck: Keep it under 25 lines: it is a receipt, not a manual.

### P034.24  Run the izzat check on new text   [SOL] [T1]
Goal:   Every word added for the Grenade obeys the ten rules of respect.
Read:   docs/IZZAT.md, docs/DENY_WORDS.txt
Change: test/rules/design.test.ts
Do:     1. Write the test "izzat: grenade strings are clean". 2. Collect every string key containing grenade and check each against docs/DENY_WORDS.txt. 3. Assert no real name of a place, person, unit or operation appears.
Check:  npm run test:one -- "izzat: grenade strings are clean"
Expect: 1 pass, 0 fail
If stuck: INSAS, LMG and Bofors are equipment names the owner chose; they are on the allow list.

### P034.25  Phase gate: Weapon: Grenade   [SOL] [T2]
Goal:   Every check that the changed files call for passes, each success line of the spec is met by code or a test that can be pointed at, and the phase is marked Converged.
Read:   specs/P034/spec.md, specs/P034/tasks.md, docs/POCKET_PROTOCOL.md
Change: specs/P034/tasks.md
Do:     1. Open this phase's spec.md and, for each success line, name the test or file that meets it. 2. Add any missing work as new lines at the end of tasks.md and do it; do not edit earlier lines. 3. When nothing is missing, write Converged and today's date on the first line of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

### P034.26  Distinguish one blast from all impacts on one mark   [SOL] [T1]
Goal:   Preserve delivered damage and measure the first blast of every sequence independently.
Read:   tools/range.ts, test/app/range.test.ts
Change: tools/range.ts, test/app/range.test.ts
Do:     Count real events and health changes on a single fixed target at both ranks. Keep every subsequent hit in the full damage total.
Check:  npm run test:one -- "range: stacked blasts"
Expect: The timed first blast matches a single hit and the full figure accounts for all three hits.
If stuck: Keep the same indicators in both game views.

### P034.27  Frame every grenade warning on the range   [SOL] [T1]
Goal:   Show all three warning circles inside the review picture.
Read:   tools/shots.ts
Change: tools/shots.ts
Do:     Use the full field width in the grenade range camera and preserve the other crops.
Check:  LOOK: node tools/shots.ts weapons then review grenade levels 1, 4 and 8.
Expect: The three complete level-eight rings fit the image.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- test/rules/weapon-grenade.test.ts checks the table, fixed positions, blasts at both ends, night range, modifiers, descriptions and recorded damage.
- tools/range.ts and test/app/range.test.ts separate the opening blast from every impact. docs/asbuilt/weapon-grenade.md records 10.40 at level one, 56.00 for the first blast per volley and 168.00 combined at level eight. The original level-eight total is outside tolerance. P097 owns balance.
- The range pictures now contain the entire pattern. The design tests check both sound rows, effects, haptics, unlock, first hint and Izzat.
- docs/BASELINE.md includes all three 200-opponent measurements. One passed the 4 ms threshold.
