Converged 2026-12-22

# P038 The three passives: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P038.01 [SOL] [T1] Test every Jacket level against the table (repaired)
- [x] P038.02 [SOL] [T1] Test every Helmet level against the table (repaired)
- [x] P038.03 [SOL] [T1] Test every Dawai level against the table (repaired)
- [x] P038.04 [SOL] [T1] Test that passives stop at level 5 (repaired)
- [x] P038.05 [SOL] [T1] Add a pure function for passive card numbers
- [x] P038.06 [SOL] [T1] Show current and next number on passive cards
- [x] P038.07 [SOL] [T5] Draw passive card numbers on the card screen
- [x] P038.08 [SOL] [T5] Draw the jacket icon by code
- [x] P038.09 [SOL] [T5] Draw the helmet and Dawai icons by code
- [x] P038.10 [SOL] [T5] Place passive icons on their cards (repaired)
- [x] P038.11 [SOL] [T1] Prove a picked helmet heals at once (repaired)
- [x] P038.12 [SOL] [T1] Test the jacket against touch damage (repaired)
- [x] P038.13 [SOL] [T1] Test the jacket against bullet damage (repaired)
- [x] P038.14 [SOL] [T1] Test the jacket against sniper damage (repaired)
- [x] P038.15 [SOL] [T1] Test the jacket against shell damage (repaired)
- [x] P038.16 [SOL] [T1] Test the jacket against falling rock damage (repaired)
- [x] P038.17 [SOL] [T1] Test that Dawai healing stops at maximum (repaired)
- [x] P038.18 [SOL] [T1] Test Jacket unlocks at mission 8 (repaired)
- [x] P038.19 [SOL] [T1] Test Helmet and Dawai unlock by stars (repaired)
- [x] P038.20 [SOL] [T1] Give the soldier sprite a gear setting
- [x] P038.21 [SOL] [T5] Draw the jacket on the soldier
- [x] P038.22 [SOL] [T5] Draw the helmet on the soldier
- [x] P038.23 [SOL] [T1] Add passive number strings in three languages (repaired)
- [x] P038.24 [SOL] [T5] Put the translated stat lines on cards
- [x] P038.26 [SOL] [T1] Protect the updated passive wording and units
- [x] P038.25 [SOL] [T2] Phase gate: the three passives

### P038.01  Test every Jacket level against the table   [SOL] [T1]
Goal:   A test proves that jacket levels 1 to 5 cut a fixed hit by 8 percent per level.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "passive jacket levels match the table" for levels 1 to 5. 2. Set jacket to each level, call hurtPlayer with 100 damage and mission damage scale 1. 3. Assert damage taken equals 100 times one minus 0.08 times the level.
Check:  npm run test:one -- "passive jacket levels"
Expect: 1 pass, 0 fail
If stuck: Damage is also multiplied by the mission damage scale, so use mission 1 where the scale is exactly one.

### P038.02  Test every Helmet level against the table   [SOL] [T1]
Goal:   A test proves that each helmet card adds 20 maximum health, up to 100 at level 5.
Read:   test/core.test.ts, src/core/levelup.ts, src/core/data/arsenal.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "passive helmet levels match the table" starting from a fresh mission 1 world. 2. Apply the helmet choice for levels 1 to 5 with applyChoice, one after another. 3. After each, assert maximum health is 100 plus 20 times the level.
Check:  npm run test:one -- "passive helmet levels"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. The choice needs kind, id and toLevel.

### P038.03  Test every Dawai level against the table   [SOL] [T1]
Goal:   A test proves that one second of Dawai at each level restores 0.4 health per level.
Read:   test/core.test.ts, src/core/sim.ts, src/core/data/arsenal.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "passive dawai levels match the table" for levels 1 to 5. 2. For each level, make a fresh mission 1 world, set health to 50 and step 30 ticks. 3. Assert health rose by 0.4 times the level, within 0.01.
Check:  npm run test:one -- "passive dawai levels"
Expect: 1 pass, 0 fail
If stuck: Call step with a still input; no enemy can reach the soldier in the first second of mission 1.

### P038.04  Test that passives stop at level 5   [SOL] [T1]
Goal:   A test proves that a passive already at level 5 is never offered again.
Read:   test/core.test.ts, src/core/levelup.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "passive cards stop at level 5" with all three passives unlocked at level 5. 2. Call rollChoices 200 times on the same mission 1 world. 3. Assert no returned choice has kind passive. 4. Set one passive to level 4 and assert it can appear again, only as level 5.
Check:  npm run test:one -- "passive cards stop at level 5"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. The world random state moves on each call, which gives variety.

### P038.05  Add a pure function for passive card numbers   [SOL] [T1]
Goal:   A test proves describe gives the new totals for jacket 2, helmet 3 and dawai 5.
Read:   src/app/cards.ts, src/core/data/arsenal.ts, test/app/cards.test.ts
Change: test/app/cards.test.ts, src/app/cards.ts
Do:     1. Write the test "cards: passive totals" using describe from cards.ts. 2. Assert the new value is 16 for jacket 2 and 2 for dawai 5. 3. For helmet 3, apply two helmet choices first and assert the new value is 160. 4. Change cards.ts only if the test fails; otherwise report that the numbers were already present.
Check:  npm run test:one -- "cards: passive totals"
Expect: 1 pass, 0 fail.
If stuck: describe was built in phase 24, so do not add a second number function.

### P038.06  Show current and next number on passive cards   [SOL] [T1]
Goal:   A passive card carries the value now and the value after picking it.
Read:   src/app/cards.ts, test/app/cards.test.ts
Change: test/app/cards.test.ts, src/app/cards.ts
Do:     1. Write the test "cards: passive now and next" for jacket 3, helmet 3 and dawai 3. 2. Apply level 2 of that passive first, then describe the level 3 choice. 3. Assert jacket goes 16 to 24, helmet 140 to 160 and dawai 0.8 to 1.2. 4. Change cards.ts only if the test fails.
Check:  npm run test:one -- "cards: passive now"
Expect: 1 pass, 0 fail.
If stuck: The choice holds the level after picking, and dawai needs rounding to one decimal.

### P038.07  Draw passive card numbers on the card screen   [SOL] [T5]
Goal:   A peek picture shows three passive cards, each with an old and a new number.
Read:   src/app/cards.ts, tools/shots.ts
Change: tools/peek.ts, src/app/cards.ts
Do:     1. Add tools/peek.ts if missing; like tools/shots.ts, it writes one picture to out/peek.png. 2. Add its case passive-cards: a world with each passive at level 1, then describe level 2 choices. 3. Draw those three views with drawCards from cards.ts. 4. If a number row does not draw, fix drawCards.
Check:  LOOK: run node tools/peek.ts passive-cards and open out/peek.png; each of the three cards shows an old and a new number.
Expect: Three cards, each with an old value, an arrow and a new value.
If stuck: drawCards already draws the cards, so copy only the canvas setup from tools/shots.ts.

### P038.08  Draw the jacket icon by code   [SOL] [T5]
Goal:   The jacket icon in drawIcon is a vest with two shoulder straps.
Read:   src/render/icons.ts, src/render/draw.ts
Change: src/render/icons.ts
Do:     1. In drawIcon, add or replace the jacket case. 2. Draw a vest shape with two shoulder straps and a chest pocket, using PAL colours. 3. Size every part as a fraction of size, so it still reads at 40 px.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the jacket place shows a vest with two shoulder straps.
Expect: A clear vest at both sizes.
If stuck: Edit the existing drawIcon; do not add a second icon function.

### P038.09  Draw the helmet and Dawai icons by code   [SOL] [T5]
Goal:   Helmet and Dawai have their own icons that look different from the jacket at small size.
Read:   src/render/icons.ts, src/render/draw.ts
Change: src/render/icons.ts
Do:     1. In drawIcon, add or replace the helmet case: a dome with a rim and a strap. 2. Add or replace the dawai case: a white box with a green plus and a handle. 3. Keep both readable at size 40.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; jacket, helmet and dawai show a vest, a dome and a box.
Expect: Three clearly different shapes side by side.
If stuck: Use green for the plus sign, since a red cross on white is a protected mark.

### P038.10  Place passive icons on their cards   [SOL] [T5]
Goal:   Each passive card in the peek picture shows its own icon, with no text over it.
Read:   src/app/cards.ts, src/render/icons.ts, tools/peek.ts
Change: test/app/cards.test.ts
Do:     1. Run the passive-cards peek case and look at the three icons. 2. In drawCards, draw each view's icon with drawIcon on the left side of its card. 3. Move card text right wherever it overlaps an icon.
Check:  LOOK: run node tools/peek.ts passive-cards and open out/peek.png; each card has its own icon and no text covers it.
Expect: three cards with three different icons and no overlap
If stuck: Panels are 600 by 190, so the icon centre sits about 70 px from the left edge.

### P038.11  Prove a picked helmet heals at once   [SOL] [T1]
Goal:   A test proves that picking a helmet raises current health by 20 along with the maximum.
Read:   test/core.test.ts, src/core/levelup.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "helmet heals on pick" with health set to 40 of 100. 2. Apply a helmet choice through step while the world status is choosing. 3. Assert health is 60 and maximum health is 120. 4. Pick a second helmet and assert 80 and 140.
Check:  npm run test:one -- "helmet heals on pick"
Expect: 1 pass, 0 fail
If stuck: While choosing, step only reacts to input.pick, so put the helmet choice into w.choices first.

### P038.12  Test the jacket against touch damage   [SOL] [T1]
Goal:   A test proves that jacket level 5 cuts contact damage by 40 percent.
Read:   test/core.test.ts, src/core/foes.ts, src/core/combat.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "jacket cuts touch" on a mission 1 world with no other enemies. 2. Spawn a sipahi on the soldier and call updateEnemies until health drops once. 3. Run once with jacket 0 and once with jacket 5, from the same seed. 4. Assert the second loss is 0.6 times the first.
Check:  npm run test:one -- "jacket cuts touch"
Expect: 1 pass, 0 fail
If stuck: Contact hits have their own cooldown, so read the loss after the first hit only. Change nothing in the rules unless the test fails.

### P038.13  Test the jacket against bullet damage   [SOL] [T1]
Goal:   A test proves that jacket level 5 cuts bullet damage by 40 percent.
Read:   test/core.test.ts, src/core/combat.ts, src/core/types.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "jacket cuts bullet" on a mission 1 world with no other enemies. 2. Push one them shot just beside the soldier and call updateShots once. 3. Run once with jacket 0 and once with jacket 5, from the same seed. 4. Assert the second loss is 0.6 times the first.
Check:  npm run test:one -- "jacket cuts bullet"
Expect: 1 pass, 0 fail
If stuck: The shot needs a velocity toward the soldier and an empty hit list. Change nothing in the rules unless the test fails.

### P038.14  Test the jacket against sniper damage   [SOL] [T1]
Goal:   A test proves that jacket level 5 cuts sniper damage by 40 percent.
Read:   test/core.test.ts, src/core/foes.ts, src/core/types.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "jacket cuts sniper" on a mission 1 world with no other enemies. 2. Spawn a sniper 200 away with aimAt on the soldier and aimT near zero, then call updateEnemies. 3. Run once with jacket 0 and once with jacket 5, from the same seed. 4. Assert the second loss is 0.6 times the first.
Check:  npm run test:one -- "jacket cuts sniper"
Expect: 1 pass, 0 fail
If stuck: Remove the obstacles by copying the mission object first, or cover may stop the shot. Change nothing in the rules unless the test fails.

### P038.15  Test the jacket against shell damage   [SOL] [T1]
Goal:   A test proves that jacket level 5 cuts shell damage by 40 percent.
Read:   test/core.test.ts, src/core/combat.ts, src/core/types.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "jacket cuts shell" on a mission 1 world with no other enemies. 2. Add a them blast on the soldier with fuse 0.01 and call updateBlasts. 3. Run once with jacket 0 and once with jacket 5, from the same seed. 4. Assert the second loss is 0.6 times the first.
Check:  npm run test:one -- "jacket cuts shell"
Expect: 1 pass, 0 fail
If stuck: Use addBlast with tag shell; the fuse must run out in a single tick. Change nothing in the rules unless the test fails.

### P038.16  Test the jacket against falling rock damage   [SOL] [T1]
Goal:   A test proves that jacket level 5 cuts rock damage by 40 percent.
Read:   test/core.test.ts, src/core/combat.ts, src/core/types.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "jacket cuts rock" on a mission 1 world with no other enemies. 2. Push one rock shot just above the soldier and call updateShots once. 3. Run once with jacket 0 and once with jacket 5, from the same seed. 4. Assert the second loss is 0.6 times the first.
Check:  npm run test:one -- "jacket cuts rock"
Expect: 1 pass, 0 fail
If stuck: A rock shot hits once only, so do not keep stepping after the first hit. Change nothing in the rules unless the test fails.

### P038.17  Test that Dawai healing stops at maximum   [SOL] [T1]
Goal:   A test proves that health never goes above the maximum while Dawai heals.
Read:   test/core.test.ts, src/core/sim.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "dawai regen is capped" with Dawai 5 and health 0.5 below maximum. 2. Step 90 ticks on mission 1 and assert health equals maximum exactly. 3. Also assert it never exceeded maximum on any tick.
Check:  npm run test:one -- "dawai regen is capped"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Check after every step, not only at the end.

### P038.18  Test Jacket unlocks at mission 8   [SOL] [T1]
Goal:   A test proves that the jacket is offered only after mission 8 has been won.
Read:   test/core.test.ts, src/core/data/missions.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "unlock: jacket after mission 8" using loadoutFor. 2. With missions 1 to 7 won and 0 stars, assert passives has no jacket. 3. With missions 1 to 8 won, assert passives contains jacket. 4. Do not edit missions.ts if the test already passes.
Check:  npm run test:one -- "unlock: jacket"
Expect: 1 pass, 0 fail
If stuck: loadoutFor takes won mission ids and a star count, so pass zero stars to keep star unlocks out.

### P038.19  Test Helmet and Dawai unlock by stars   [SOL] [T1]
Goal:   A test proves that the helmet appears at 10 stars and Dawai at 14 stars.
Read:   test/core.test.ts, src/core/data/missions.ts
Change: test/rules/passives.test.ts
Do:     1. Write the test "unlock: helmet 10 stars, dawai 14" using loadoutFor with no missions won. 2. Assert 9 stars gives neither and 10 stars gives only the helmet. 3. Assert 13 stars lacks Dawai and 14 stars includes it. 4. Do not change STAR_UNLOCKS if the test already passes.
Check:  npm run test:one -- "unlock: helmet 10"
Expect: 1 pass, 0 fail
If stuck: Test both sides of each edge, because an off-by-one star mistake hides in the middle values.

### P038.20  Give the soldier sprite a gear setting   [SOL] [T1]
Goal:   drawWorld passes the soldier a gear setting taken from his passive levels.
Read:   src/render/draw.ts
Change: src/render/draw.ts, test/app/gear.test.ts
Do:     1. Write the test "gear: follows passive levels" for gearOf with no passives, jacket, helmet and both. 2. In it also assert the text of src/render/draw.ts contains gearOf( at least twice. 3. Export gearOf(player) returning jacket and helmet, true when that level is above zero. 4. Add an optional gear argument to drawSoldier and pass gearOf(w.p) from drawWorld.
Check:  npm run test:one -- "gear: follows passive"
Expect: 1 pass, 0 fail.
If stuck: The argument must be optional, because the tools already call drawSoldier without it.

### P038.21  Draw the jacket on the soldier   [SOL] [T5]
Goal:   A soldier with a jacket shows a darker chest plate that rotates with him.
Read:   src/render/draw.ts, tools/peek.ts
Change: src/render/draw.ts, tools/peek.ts
Do:     1. Inside the rotated part of drawSoldier, add a small dark plate over the body when jacket is true. 2. Draw it below the helmet so the helmet stays on top. 3. Add the peek case "gear" showing the soldier with none, jacket, helmet and both, enlarged.
Check:  LOOK: run node tools/peek.ts gear and open out/peek.png; the second soldier has a visible chest plate the first lacks.
Expect: a plate visible on the jacket soldier only
If stuck: The body radius is only 14, so use strong contrast rather than fine detail.

### P038.22  Draw the helmet on the soldier   [SOL] [T5]
Goal:   A soldier with a helmet shows a bigger rimmed helmet with a highlight.
Read:   src/render/draw.ts, tools/peek.ts
Change: src/render/draw.ts
Do:     1. When helmet is true, draw the helmet disc slightly larger with a dark rim. 2. Add a short light arc on top so it reads against every ground colour. 3. Keep the coloured saathi band drawing unchanged.
Check:  LOOK: run node tools/peek.ts gear and open out/peek.png; the third and fourth soldiers have a clearly larger rimmed helmet.
Expect: helmet visibly different from the plain soldier
If stuck: The sprite is drawn facing right and then rotated, so place the highlight relative to the sprite centre.

### P038.23  Add passive number strings in three languages   [SOL] [T1]
Goal:   The three passive number labels exist in all three languages, each under 30 characters.
Read:   src/core/data/strings.ts, test/app/cards.test.ts
Change: src/core/data/strings.ts, test/app/cards.test.ts, design/data.json
Do:     1. Write the test "strings: passive stats" for card.num.guard, card.num.maxhp and card.num.regen. 2. Assert three non-empty entries under 30 characters for each. 3. Word them as damage blocked percent, total health and health per second. 4. Fix only entries that fail or say something else.
Check:  npm run test:one -- "strings: passive stats"
Expect: 1 pass, 0 fail
If stuck: These keys were added in phase 24, so never add a second set.

### P038.24  Put the translated stat lines on cards   [SOL] [T5]
Goal:   Hindi passive cards show labelled number lines inside their panels.
Read:   src/app/cards.ts, tools/peek.ts
Change: tools/peek.ts, src/app/cards.ts
Do:     1. Let the peek case passive-cards take a language number 0, 1 or 2. 2. Pass tr of that number to drawCards. 3. Run it for Hindi and shrink or wrap any line that leaves its panel.
Check:  LOOK: run node tools/peek.ts passive-cards 1 and open out/peek.png; all three cards read in Hindi inside their panels.
Expect: Hindi number lines inside the panels, no cut words.
If stuck: Hindi text runs wider and taller than English, so wrap or shrink the line rather than letting it leave the panel.

### P038.25  Phase gate: the three passives   [SOL] [T2]
Goal:   Every success line of phase 38 points at code or a passing test, and the phase is marked Converged.
Read:   specs/P038/spec.md, specs/P038/tasks.md, tools/which-tests.ts
Change: specs/P038/tasks.md
Do:     1. Walk the success list in the spec and point at the code or test for each line. 2. Append any missing work as new lines P038.26 onward, without editing earlier lines. 3. When nothing is missing, write Converged and the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test or code to point at is missing work, so append it rather than ticking it.

## Phase evidence

- test/rules/passives.test.ts covers all three tables, five damage paths, immediate health on helmet pickup, healing caps and unlocks. The repeated scope corrections keep each check in one focused file. The original card set repeatedly points to the much larger core suite.
- test/app/cards.test.ts and the passive-cards preview check icons, old and new values and all three languages. The existing layout already left the icons clear of the text.
- test/app/gear.test.ts and the gear preview show the overhead plate and helmet. V003.26–28 add the visible kit to the 3D rig. test/app/soldier-armour.test.ts verifies pickup without advancing time, stable materials and release.

### P038.26  Protect the updated passive wording and units   [SOL] [T1]
Goal:   Verify both defensive stat strings as displayed in English, Hindi and Hinglish.
Read:   test/app/card-values.test.ts
Change: test/app/card-values.test.ts
Do:     Check the actual values, arrows, percent and per-second units in the whole label.
Check:  npm run test:one -- "cards: number line reads old arrow new"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.
