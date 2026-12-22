Converged 2026-12-22

# P039 Saathi: the squad: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P039.01 [SOL] [T1] Test the saathi join order (repaired)
- [x] P039.02 [SOL] [T1] Test that locked saathi are never offered (repaired)
- [x] P039.03 [SOL] [T1] Test the four saathi slot positions (repaired)
- [x] P039.04 [SOL] [T1] Test saathi catch up when far behind (repaired)
- [x] P039.05 [ASTRA] [T1] Name the saathi walking speed and test it (repaired)
- [x] P039.06 [SOL] [T1] Test that blasts cannot harm saathi (repaired)
- [x] P039.07 [SOL] [T1] Test that bullets and rocks pass through saathi (repaired)
- [x] P039.08 [SOL] [T1] Test squad level adds a quarter each (repaired)
- [x] P039.09 [SOL] [T1] Test the squad level cap of 5 (repaired)
- [x] P039.10 [SOL] [T1] Test the card flow add then upgrade (repaired)
- [x] P039.11 [SOL] [T1] Add the saathi card description function
- [x] P039.12 [SOL] [T1] Add squad level strings in three languages
- [x] P039.13 [SOL] [T5] Show squad level on saathi cards
- [x] P039.14 [SOL] [T1] Test and export the four band colours
- [x] P039.15 [SOL] [T1] Draw the squad in depth order
- [x] P039.16 [SOL] [T5] Make the coloured bands easy to read
- [x] P039.17 [SOL] [T5] Let drawSoldier take uniform colours
- [x] P039.18 [SOL] [T1] Return the equipped uniform colours
- [x] P039.19 [SOL] [T1] Dress soldier and saathi in the uniform
- [x] P039.20 [SOL] [T1] Test the saathi unlock chain (repaired)
- [x] P039.21 [SOL] [T1] Add pure checks for the toli medals
- [x] P039.22 [SOL] [T1] Wire toli medals including Akela
- [x] P039.23 [ASTRA] [T1] Measure rule time with four saathi
- [x] P039.24 [ASTRA] [T1] Measure drawing time with four saathi
- [x] P039.25 [SOL] [T2] Phase gate: the squad

### P039.01  Test the saathi join order   [SOL] [T1]
Goal:   A test proves that four saathi cards bring rifle, marksman, gunner and medic in that order.
Read:   test/core.test.ts, src/core/levelup.ts, src/core/data/arsenal.ts
Change: test/rules/squad.test.ts
Do:     1. Write the test "squad join order" on a world whose loadout holds all four saathi. 2. Add a helper that calls rollChoices until a saathi card appears. 3. Apply that card with applyChoice and repeat until four saathi are present. 4. Assert their kinds equal SAATHI_ORDER.
Check:  npm run test:one -- "squad join order"
Expect: 1 pass, 0 fail
If stuck: A saathi card is only one of three random choices, so loop with a limit of 500 tries and fail clearly.

### P039.02  Test that locked saathi are never offered   [SOL] [T1]
Goal:   A test proves that the cards only add saathi the player has unlocked.
Read:   test/core.test.ts, src/core/levelup.ts, src/core/data/missions.ts
Change: test/rules/squad.test.ts
Do:     1. Write the test "squad offers only unlocked kinds" with a loadout holding only rifle. 2. Add the rifleman, then call rollChoices 300 times. 3. Assert no card adds a second kind. 4. Also assert an empty saathi loadout never produces a saathi card.
Check:  npm run test:one -- "squad offers only unlocked"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Build the world with createWorld and your own loadout.

### P039.03  Test the four saathi slot positions   [SOL] [T1]
Goal:   A test proves that after standing still each saathi sits at its own slot beside the soldier.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/squad.test.ts
Do:     1. Write the test "squad slots" with four saathi pushed at the soldier position. 2. Call updateSaathi 30 times with no enemies. 3. Assert saathi number i stands within 2 pixels of the soldier plus SAATHI_SLOTS[i]. 4. Assert no two saathi share a place.
Check:  npm run test:one -- "squad slots"
Expect: 1 pass, 0 fail
If stuck: A saathi stops moving once within 2 pixels, so do not assert an exact position.

### P039.04  Test saathi catch up when far behind   [SOL] [T1]
Goal:   A test proves that a saathi left far away reaches its slot again while the soldier stands still.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/squad.test.ts
Do:     1. Write the test "squad catches up" with one saathi placed 400 pixels from its slot. 2. Call updateSaathi for 90 ticks with no enemies. 3. Assert it ends within 2 pixels of the slot. 4. Assert the distance never grew between ticks.
Check:  npm run test:one -- "squad catches up"
Expect: 1 pass, 0 fail
If stuck: Saathi walk through obstacles, so no obstacle handling is expected or wanted in this test.

### P039.05  Name the saathi walking speed and test it   [ASTRA] [T1]
Goal:   The walking speed of 220 pixels per second lives in one named table value with a test.
Read:   src/core/combat.ts, src/core/data/arsenal.ts, test/core.test.ts
Change: src/core/data/arsenal.ts, src/core/combat.ts, test/rules/squad-speed.test.ts
Do:     1. Write the test "squad walking speed" moving the soldier 500 pixels away and calling updateSaathi once. 2. Assert the saathi moved exactly 220 divided by 30 pixels toward its slot. 3. Add SAATHI_SPEED = 220 to arsenal.ts and use it in updateSaathi. 4. Change no number, so the golden file stays as it is.
Check:  npm run test:one -- "squad walking speed"
Expect: 1 pass, 0 fail
If stuck: Compare with a tolerance of 0.001, and do not re-record the golden file because behaviour is unchanged.

### P039.06  Test that blasts cannot harm saathi   [SOL] [T1]
Goal:   A test proves that an enemy shell landing on a saathi leaves the squad untouched.
Read:   test/core.test.ts, src/core/combat.ts, src/core/types.ts
Change: test/rules/squad.test.ts
Do:     1. Write the test "squad unhurt by blasts" with one saathi placed 300 pixels from the soldier. 2. Add a them blast on the saathi with a tiny fuse and call updateBlasts. 3. Assert the saathi list is unchanged and the soldier health is unchanged.
Check:  npm run test:one -- "squad unhurt by blasts"
Expect: 1 pass, 0 fail
If stuck: Keep the soldier far outside the blast radius, or his own damage will confuse the result.

### P039.07  Test that bullets and rocks pass through saathi   [SOL] [T1]
Goal:   A test proves that enemy bullets and boulders fly through a saathi without stopping or hurting.
Read:   test/core.test.ts, src/core/combat.ts, src/core/types.ts
Change: test/rules/squad.test.ts
Do:     1. Write the test "squad unhurt by shots" with one saathi 300 pixels from the soldier. 2. Push a them bullet and a rock shot onto the saathi and call updateShots once. 3. Assert both shots still exist and the saathi list is unchanged.
Check:  npm run test:one -- "squad unhurt by shots"
Expect: 1 pass, 0 fail
If stuck: Copy the mission with no obstacles, or a shot may break on cover before the assert.

### P039.08  Test squad level adds a quarter each   [SOL] [T1]
Goal:   A test proves that squad level 3 hits one and a half times as hard as level 1.
Read:   test/core.test.ts, src/core/combat.ts
Change: test/rules/squad.test.ts
Do:     1. Write the test "squad level scales by a quarter" with one rifleman and one strong enemy nearby. 2. Set saathiLevel to 1, then 3, then 5, each in a fresh world, and call updateSaathi once. 3. Read the fired shot damage and assert 10, 15 and 20.
Check:  npm run test:one -- "squad level scales"
Expect: 1 pass, 0 fail
If stuck: The shot is in w.shots immediately, so there is no need to wait for it to hit.

### P039.09  Test the squad level cap of 5   [SOL] [T1]
Goal:   A test proves that no card raises the squad above level 5.
Read:   test/core.test.ts, src/core/levelup.ts
Change: test/rules/squad.test.ts
Do:     1. Write the test "squad level capped at 5" with all four saathi present and saathiLevel 1. 2. Apply every upgrade card offered until none is offered in 300 rolls. 3. Assert saathiLevel equals 5. 4. Assert no later roll contains a saathi card.
Check:  npm run test:one -- "squad level capped"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Upgrade cards have add equal to null.

### P039.10  Test the card flow add then upgrade   [SOL] [T1]
Goal:   A test proves that a picked saathi card adds a soldier first and raises the level only after all are present.
Read:   test/core.test.ts, src/core/levelup.ts
Change: test/rules/squad.test.ts
Do:     1. Write the test "squad card flow" with rifle and marksman unlocked. 2. Pick saathi cards through step while status is choosing. 3. Assert the first two picks add one saathi each at level 1. 4. Assert the third pick keeps two saathi and sets level 2.
Check:  npm run test:one -- "squad card flow"
Expect: 1 pass, 0 fail
If stuck: Put the chosen card into w.choices, set status to choosing, then call step with pick 0.

### P039.11  Add the saathi card description function   [SOL] [T1]
Goal:   describe gives the new-man card and the squad card with its power percent.
Read:   src/app/cards.ts, src/core/types.ts, test/app/cards.test.ts
Change: test/app/cards.test.ts, src/app/cards.ts
Do:     1. Write the test "cards: saathi add and squad" for one add card and one upgrade to level 3. 2. Assert the add card uses card.name.saathi plus the kind and has the new tag. 3. Assert the upgrade card uses card.name.squad and a power value of 150. 4. Change cards.ts only if the test fails.
Check:  npm run test:one -- "cards: saathi add and"
Expect: 1 pass, 0 fail.
If stuck: describe already exists from phase 24, so do not add a second card function.

### P039.12  Add squad level strings in three languages   [SOL] [T1]
Goal:   The squad card name and power label exist in all three languages, each under 30 characters.
Read:   src/core/data/strings.ts, test/app/cards.test.ts
Change: src/core/data/strings.ts, test/app/cards.test.ts
Do:     1. Write the test "strings: squad level line" for card.name.squad and card.num.power. 2. Assert three non-empty entries under 30 characters for each. 3. Fix only entries that fail, using words a child can read.
Check:  npm run test:one -- "strings: squad level line"
Expect: 1 pass, 0 fail
If stuck: Both keys were added in phase 24, so never add a second set.

### P039.13  Show squad level on saathi cards   [SOL] [T5]
Goal:   The peek picture shows a new saathi card and a squad card with level and percent.
Read:   src/app/cards.ts, tools/peek.ts
Change: tools/peek.ts, src/app/cards.ts
Do:     1. Add the peek case squad-cards: describe one add card and one upgrade to level 3. 2. Draw both with drawCards from cards.ts. 3. If the NEW tag, level tag or power percent is missing, fix drawCards.
Check:  LOOK: run node tools/peek.ts squad-cards and open out/peek.png; one card says new, the other shows level 3 and 150.
Expect: two cards, one marked new and one with a level line
If stuck: Both views need a world, so build one with createWorld first.

### P039.14  Test and export the four band colours   [SOL] [T1]
Goal:   The band colour table is exported and each saathi kind has its own colour.
Read:   src/render/draw.ts
Change: src/render/draw.ts, test/app/formation.test.ts
Do:     1. Write the test "formation: four band colours differ" reading BAND. 2. Export BAND from src/render/draw.ts without changing its values. 3. Assert the set of colours has four entries. 4. Assert there is one entry for every kind in SAATHI_ORDER. 5. Change no drawing in this pocket.
Check:  npm run test:one -- "formation: four band colours"
Expect: 1 pass, 0 fail
If stuck: Importing draw.ts in a test is safe only while it touches no browser object at load time.

### P039.15  Draw the squad in depth order   [SOL] [T1]
Goal:   A saathi standing lower on the screen is drawn over one standing higher.
Read:   src/render/draw.ts, test/app/formation.test.ts
Change: src/render/draw.ts, test/app/formation.test.ts
Do:     1. Write the test "formation: draw order" with four saathi at different heights. 2. In it also assert the text of src/render/draw.ts contains squadOrder( at least twice. 3. Add squadOrder(saathi) returning a sorted copy by y, leaving the input unchanged. 4. Use it in drawWorld for drawing only, keeping each band tied to its kind.
Check:  npm run test:one -- "formation: draw order"
Expect: 1 pass, 0 fail
If stuck: Sorting the world array in place would move saathi between slots, so always copy first.

### P039.16  Make the coloured bands easy to read   [SOL] [T5]
Goal:   Each saathi band is large enough to tell the four apart on a phone.
Read:   src/render/draw.ts, tools/peek.ts
Change: src/render/draw.ts, tools/peek.ts
Do:     1. Enlarge the band dot in drawSoldier from radius 3.5 to 4.5 with a dark outline. 2. Add the peek case "squad" with the soldier and four saathi in their slots. 3. Draw the squad case on the snow ground colour.
Check:  LOOK: run node tools/peek.ts squad and open out/peek.png; four saathi show four clearly different band colours around the soldier.
Expect: white, yellow, orange and red bands visible
If stuck: The rifle band is white, so the dark outline is what keeps it visible on snow.

### P039.17  Let drawSoldier take uniform colours   [SOL] [T5]
Goal:   The soldier body and helmet colours can be passed in, with today colours as default.
Read:   src/render/draw.ts, design/shop.json
Change: src/render/draw.ts, tools/peek.ts
Do:     1. Add an optional uniform argument to drawSoldier with body and dark colour strings. 2. Use it for body, pack and helmet; default to PAL.olive and PAL.oliveDark. 3. Add the peek case "uniforms" showing the jungle, snow and desert colours.
Check:  LOOK: run node tools/peek.ts uniforms and open out/peek.png; three soldiers in three different uniform colours are visible.
Expect: green, white and khaki soldiers in a row
If stuck: The colours in shop.json have no leading hash sign, so add it when passing them to the canvas.

### P039.18  Return the equipped uniform colours   [SOL] [T1]
Goal:   A pure function turns the saved shop choice into body and dark colours.
Read:   src/app/save.ts, design/shop.json
Change: src/app/shop.ts, test/app/uniform.test.ts
Do:     1. Write the test "uniform: equipped colours" for the default and the snow uniform. 2. In the new file src/app/shop.ts add uniformColors(save) returning body and dark with a leading hash. 3. Read save.wearing.uniform and fall back to jungle when the id is unknown.
Check:  npm run test:one -- "uniform: equipped colours"
Expect: 1 pass, 0 fail
If stuck: The field is save.wearing.uniform, and the shop.json colours have no leading hash.

### P039.19  Dress soldier and saathi in the uniform   [SOL] [T1]
Goal:   The game draws the soldier and all saathi in the worn uniform.
Read:   src/render/draw.ts, src/web/main.ts, src/app/shop.ts
Change: src/render/draw.ts, src/web/main.ts, test/app/uniform.test.ts
Do:     1. Write the test "uniform: drawn on squad": call drawWorld with a fake context recording every fillStyle. 2. Use mission 1 with four saathi and snow colours; assert the snow body colour is set five times or more. 3. Also assert the text of src/web/main.ts contains uniformColors(. 4. Add an optional uniform argument to drawWorld for soldier and saathi, and pass uniformColors(save) from main.ts.
Check:  npm run test:one -- "uniform: drawn on squad"
Expect: 1 pass, 0 fail.
If stuck: render must not import src/app, and the fake context's gradient calls must return an object with addColorStop.

### P039.20  Test the saathi unlock chain   [SOL] [T1]
Goal:   A test proves that missions 4, 5 and 9 unlock rifle, marksman, then gunner and medic.
Read:   test/core.test.ts, src/core/data/missions.ts
Change: test/rules/squad.test.ts
Do:     1. Write the test "unlock: saathi after missions 4, 5, 9" using loadoutFor. 2. Assert no saathi after missions 1 to 3 and only rifle after mission 4. 3. Assert marksman arrives after 5 and both gunner and medic after 9.
Check:  npm run test:one -- "unlock: saathi"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Mission 9 rewards two kinds in one reward.

### P039.21  Add pure checks for the toli medals   [SOL] [T1]
Goal:   A function tells whether a world has all four saathi or a level 5 squad.
Read:   src/core/types.ts, src/core/data/arsenal.ts, design/medals.json
Change: src/app/toli.ts, test/app/toli.test.ts
Do:     1. Write the test "toli: poori toli and mazboot toli" with three small squads. 2. In src/app/toli.ts add toliNow(world) returning poori_toli and toli_5 when true. 3. poori_toli needs all four kinds; toli_5 needs squad level 5 and at least one saathi.
Check:  npm run test:one -- "toli: poori toli"
Expect: 1 pass, 0 fail
If stuck: Only return ids that exist in design/medals.json, spelled exactly as written there.

### P039.22  Wire toli medals including Akela   [SOL] [T1]
Goal:   toliOnWin returns akela for a won mission 5 to 20 with no saathi.
Read:   src/app/toli.ts, src/core/types.ts
Change: src/app/toli.ts, test/app/toli.test.ts
Do:     1. Write the test "toli: akela needs" for won mission 5, won mission 4, a lost run and one with saathi. 2. Add toliOnWin(world) returning akela only for a won mission numbered 5 to 20 with no saathi. 3. Do not award or pay anything here; phase 81 builds the medal module.
Check:  npm run test:one -- "toli: akela needs"
Expect: 1 pass, 0 fail
If stuck: No medal module exists yet, so do not create src/app/medals.ts.

### P039.23  Measure rule time with four saathi   [ASTRA] [T1]
Goal:   A tool prints the average rule time per tick with four saathi and 120 enemies.
Read:   src/core/combat.ts, tools/sim.ts
Change: tools/bench-squad.ts
Do:     1. Create tools/bench-squad.ts building a mission 20 world with four saathi and 120 enemies. 2. Keep the soldier health topped up and step 900 ticks. 3. Print the average milliseconds per tick with and without saathi. 4. Exit with code 1 if the squad run averages above 2 milliseconds.
Check:  node tools/bench-squad.ts
Expect: two times are printed, the squad time under 2 ms, exit code 0
If stuck: Step only advances while status is playing, so clear any level-up choice by passing pick 0.

### P039.24  Measure drawing time with four saathi   [ASTRA] [T1]
Goal:   The same tool also shows that drawing four saathi adds little time per frame.
Read:   tools/bench-squad.ts, src/render/draw.ts, tools/shots.ts
Change: tools/bench-squad.ts
Do:     1. Draw 300 frames with drawWorld on a canvas, as tools/shots.ts sets one up. 2. Time them once with four saathi and once with none. 3. Print both averages and their difference. 4. Exit with code 1 if the four saathi add more than 2 milliseconds.
Check:  node tools/bench-squad.ts
Expect: rule times and draw times are printed, exit code 0
If stuck: Warm up with 30 untimed frames, and if the limit fails report the numbers instead of loosening it.

### P039.25  Phase gate: the squad   [SOL] [T2]
Goal:   Every success line of phase 39 points at code or a passing test, and the phase is marked Converged.
Read:   specs/P039/spec.md, specs/P039/tasks.md, tools/which-tests.ts
Change: specs/P039/tasks.md
Do:     1. Walk the success list in the spec and point at the code or test for each line. 2. Append any missing work as new lines P039.26 onward, without editing earlier lines. 3. When nothing is missing, write Converged and the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test or code to point at is missing work, so append it rather than ticking it.

## Phase evidence

- test/rules/squad.test.ts covers unlock order, formation, catch-up, all three sources of enemy damage, quarter steps and the level cap. Repeated scope repairs point to this focused suite. test/rules/squad-speed.test.ts checks the existing 220 px/s movement on a diagonal.
- The card tests and squad-cards preview show new members and the 125 to 150 percent step. test/app/formation.test.ts and test/app/uniform.test.ts protect draw order, role colours and the equipped overhead uniform. V003.29 shows the bands in 3D. test/app/toli.test.ts checks eligibility only.
- In the integrated build, tools/bench-squad.ts on Mission 20 with 120 enemies measured 0.136 and 0.155 ms per tick over 900 solo and squad ticks respectively. Across 300 matched 720 by 1280 overhead frame pairs, mean draw time rose from 31.979 to 32.206 ms. The increase of 0.227 ms meets the 2 ms allowance. A separate tool-development trial ran at 50.334 and 51.788 ms. These local Node canvas measurements vary with load and do not establish mobile WebGL performance.
