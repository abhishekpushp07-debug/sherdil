Converged 2026-12-22

# P024 Level-up cards: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P024.01 [SOL] [T1] Prove the world freezes during cards
- [x] P024.02 [SOL] [T1] Add card name strings
- [x] P024.03 [SOL] [T1] Add labels for the changing numbers
- [x] P024.04 [SOL] [T1] Describe the frame of a card (repaired)
- [x] P024.05 [SOL] [T1] Add weapon numbers to the card (repaired)
- [x] P024.06 [SOL] [T1] Add passive numbers to the card (repaired)
- [x] P024.07 [SOL] [T1] Add saathi card numbers (repaired)
- [x] P024.08 [SOL] [T1] Add the heal card numbers (repaired)
- [x] P024.09 [SOL] [T1] Turn a number row into text (repaired)
- [x] P024.10 [SOL] [T5] Draw icons for weapons
- [x] P024.11 [SOL] [T5] Draw icons for passives and saathi
- [x] P024.12 [SOL] [T1] Keep the card boxes from the design (repaired)
- [x] P024.13 [SOL] [T1] Draw the three cards (repaired)
- [x] P024.14 [SOL] [T5] Replace the old card drawing
- [x] P024.15 [SOL] [T1] Find which card was tapped (repaired)
- [x] P024.16 [SOL] [T1] Animate the chosen card for 120 ms (repaired)
- [x] P024.17 [SOL] [T5] Wire tap, growth and pick (repaired)
- [x] P024.18 [SOL] [T1] Pick with keys 1 2 3 in dev
- [x] P024.19 [SOL] [T1] Add the card sound recipe
- [x] P024.20 [SOL] [T1] Play levelup when cards open
- [x] P024.21 [SOL] [T1] Test describe on every possible card (repaired)
- [x] P024.26 [SOL] [T1] Only offer distinct actions that can benefit the player
- [x] P024.27 [SOL] [T1] Show capped recovery and the full-health return action
- [x] P024.22 [SOL] [T5] Read the cards in all languages
- [x] P024.23 [SOL] [T1] Check many level-ups in a row (repaired)
- [x] P024.28 [SOL] [T1] Mirror names, recovery text and stat labels
- [x] P024.29 [SOL] [T1] Keep both choice tones audible under heavy fire
- [x] P024.24 [SOL] [T2] Run all card tests together
- [x] P024.25 [SOL] [T2] Phase gate: level-up cards

### P024.01  Prove the world freezes during cards   [SOL] [T1]
Goal:   A test shows that nothing moves while cards are up until a valid pick arrives.
Read:   src/core/sim.ts
Change: test/app/cards.test.ts
Do:     1. Write the test "cards: world is frozen until a pick". 2. Make a world, set status choosing with three choices and call step twenty times. 3. Check tick, soldier position and enemies are unchanged. 4. Then pass pick 0 and check the status returns to playing.
Check:  npm run test:one -- "cards: world is frozen"
Expect: 1 pass, 0 fail
If stuck: The rules already do this, so the test should pass at once; do not change core.

### P024.02  Add card name strings   [SOL] [T1]
Goal:   Every weapon, passive and saathi has a short card name in three languages.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, test/app/cards.test.ts
Do:     1. Write the test "cards: every card has a name in three languages". 2. Add keys card.name.<id> for seven weapons and three passives. 3. Add card.name.saathi.<kind> for four saathi, plus card.name.squad and card.name.heal. 4. Assert each has three non-empty entries.
Check:  npm run test:one -- "cards: every card has a name"
Expect: 1 pass, 0 fail
If stuck: Keep names under 18 letters so they fit beside the tag.

### P024.03  Add labels for the changing numbers   [SOL] [T1]
Goal:   Labels for damage, wait, shots, size, pierce, health and power exist in three languages.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, test/app/cards.test.ts
Do:     1. Write the test "cards: number labels exist". 2. Add keys card.num.damage, wait, count, area, pierce, range, guard, maxhp, regen, heal and power. 3. Use words a child understands, such as wait for the gap between shots. 4. Assert three entries for each key.
Check:  npm run test:one -- "cards: number labels"
Expect: 1 pass, 0 fail
If stuck: Short words only; several labels share one line on the card.

### P024.04  Describe the frame of a card   [SOL] [T1]
Goal:   describe returns icon id, name key, NEW or level tag and the one-line text key for any choice.
Read:   src/core/types.ts, src/web/main.ts
Change: src/app/cards.ts, test/app/card-values.test.ts
Do:     1. Write the test "cards: describe gives name, tag and text". 2. Add type CardView with icon, nameKey, tag, textKey and numbers. 3. Add describe(choice, world) with a switch on the choice kind. 4. Tag is kind new for a first pick, else kind level with the number.
Check:  npm run test:one -- "cards: describe gives"
Expect: 1 pass, 0 fail
If stuck: A saathi choice with add equal to null is the squad upgrade, not a new soldier.

### P024.05  Add weapon numbers to the card   [SOL] [T1]
Goal:   A weapon card lists only the values that differ from the current level, read from the table.
Read:   src/app/cards.ts, src/core/data/arsenal.ts
Change: src/app/cards.ts, test/app/card-values.test.ts
Do:     1. Write the test "cards: weapon numbers for every level". 2. For level 1 list damage, wait and count; later list only changed values as from and to. 3. Loop over all seven weapons and levels 1 to 8. 4. Assert each value equals the table row.
Check:  npm run test:one -- "cards: weapon numbers"
Expect: 1 pass, 0 fail
If stuck: Some steps change only one value because of rounding, but none may show an empty list.

### P024.06  Add passive numbers to the card   [SOL] [T1]
Goal:   A passive card shows the total effect before and after the pick.
Read:   src/app/cards.ts, src/core/data/arsenal.ts
Change: src/app/cards.ts, test/app/card-values.test.ts
Do:     1. Write the test "cards: passive numbers for every level": jacket level 1 reads 8 percent. 2. Jacket shows damage blocked as perLevel times level times 100; helmet current maximum health plus 20; dawai health per second. 3. Round to one decimal and loop over all three passives and levels 1 to 5.
Check:  npm run test:one -- "cards: passive numbers"
Expect: 1 pass, 0 fail
If stuck: Helmet shows maximum health, so read the current maximum from the player, not a fixed 100.

### P024.07  Add saathi card numbers   [SOL] [T1]
Goal:   A new saathi card shows damage, wait and range; a squad card shows the power percentage.
Read:   src/app/cards.ts, src/core/data/arsenal.ts, src/core/combat.ts
Change: src/app/cards.ts, test/app/card-values.test.ts
Do:     1. Write the test "cards: saathi numbers". 2. For a new saathi read damage, cooldown and range from SAATHI, scaled by squad level. 3. For the medic also show health per second. 4. For the squad upgrade show 100 plus 25 per level above one, as updateSaathi does.
Check:  npm run test:one -- "cards: saathi numbers"
Expect: 1 pass, 0 fail
If stuck: Squad level multiplies damage and healing but not wait or range.

### P024.08  Add the heal card numbers   [SOL] [T1]
Goal:   The heal card shows health now and health after, never above the maximum.
Read:   src/app/cards.ts, src/core/levelup.ts
Change: src/app/cards.ts, test/app/card-values.test.ts
Do:     1. Write the test "cards: heal stops at the maximum". 2. Show from as current health and to as current plus 25, capped at maximum. 3. Round both to whole numbers. 4. Test at full health and at 10 health.
Check:  npm run test:one -- "cards: heal stops"
Expect: 1 pass, 0 fail
If stuck: Three heal cards can appear together when nothing is left to upgrade.

### P024.09  Turn a number row into text   [SOL] [T1]
Goal:   Each number row reads like a label with old value, arrow and new value.
Read:   src/app/cards.ts, src/app/i18n.ts
Change: src/app/cards.ts, test/app/card-values.test.ts
Do:     1. Write the test "cards: number line reads old arrow new". 2. Add numberLine(row, t) joining label, from, an arrow and to. 3. For a new item with no old value show label and value only. 4. Test one weapon and one passive line in English.
Check:  npm run test:one -- "cards: number line"
Expect: 1 pass, 0 fail
If stuck: Trim decimals so 0.42 stays 0.42 and 24.00 becomes 24.

### P024.10  Draw icons for weapons   [SOL] [T5]
Goal:   Each of the seven weapons has its own picture in drawIcon.
Read:   src/render/icons.ts, src/render/draw.ts
Change: src/render/icons.ts
Do:     1. Keep the existing drawIcon signature and ICON_IDS in src/render/icons.ts. 2. Add one case for each of the seven weapons, using box, line and disc. 3. Use no image files, and keep the badge for the other ids.
Check:  LOOK: run npm run typecheck and node tools/shots.ts icons, open out/fig/icons.png; the seven weapon icons are all different shapes.
Expect: seven distinct weapon pictures
If stuck: icons.ts already exists with a plain badge for every id; fill its cases.

### P024.11  Draw icons for passives and saathi   [SOL] [T5]
Goal:   Passives, saathi, squad and heal each have their own icon.
Read:   src/render/icons.ts, src/render/draw.ts
Change: src/render/icons.ts
Do:     1. Add squad and heal to ICON_IDS, and jacket, helmet and dawai cases. 2. Add a soldier icon with the band colour of each saathi. 3. Add a squad icon of three dots and a heal icon of water and bandage.
Check:  LOOK: run npm run typecheck and node tools/shots.ts icons, open out/fig/icons.png; no icon still shows two letters.
Expect: sixteen drawn icons
If stuck: Reuse drawSoldier for saathi icons, and do not put a red cross on anything on the enemy side.

### P024.12  Keep the card boxes from the design   [SOL] [T1]
Goal:   A function returns the three card boxes exactly as the screen design lists them.
Read:   design/screens.json, src/app/screens.ts
Change: src/app/card-selection.ts, test/app/card-selection.test.ts
Do:     1. Write the test "cards: boxes match the design list". 2. Add cardBoxes() returning 600 by 190 boxes at x 60, y 400, 620 and 840. 3. Compare them in the test with the cards screen in design/screens.json.
Check:  npm run test:one -- "cards: boxes match"
Expect: 1 pass, 0 fail
If stuck: The first element of that screen is the title text, so compare only the three panels.

### P024.13  Draw the three cards   [SOL] [T1]
Goal:   Each card is drawn with name, tag, text and number lines over a dim layer.
Read:   src/app/cards.ts, src/render/icons.ts, design/screens.json
Change: src/app/card-face.ts, test/app/cards.test.ts
Do:     1. Write the test "cards: three cards are written": a fake context gets card.title, three names, tags and number lines. 2. Add drawCards(ctx, views, t) with the dim layer and card.title. 3. Put the icon left, name and tag on top, text below, numbers at the bottom. 4. Colour NEW red and levels green, and shrink long text before wrapping to two lines.
Check:  npm run test:one -- "cards: three cards are written"
Expect: 1 pass, 0 fail
If stuck: Three number rows plus two text lines must fit in 190 px; use small number text.

### P024.14  Replace the old card drawing   [SOL] [T5]
Goal:   The app shows the new cards and the prototype card code is removed.
Read:   src/web/main.ts, src/app/cards.ts
Change: src/web/main.ts
Do:     1. Delete cardText and the choosing block in the draw function of src/web/main.ts. 2. Build the three views once when status becomes choosing. 3. Call drawCards while choosing. 4. Build and play until the first level.
Check:  LOOK: out/sher-choti.html, mission 1 until the first level; three cards with icons and numbers appear.
Expect: Three complete cards over a dark, still battlefield.
If stuck: Rebuild the views when a second level follows at once, or the old cards stay on screen.

### P024.15  Find which card was tapped   [SOL] [T1]
Goal:   A tap inside a card returns its index and a tap anywhere else returns nothing.
Read:   src/app/cards.ts
Change: src/app/card-selection.ts, test/app/card-selection.test.ts
Do:     1. Write the test "cards: no way out without choosing". 2. Add cardHit(x, y) returning 0, 1, 2 or null. 3. Test taps on each card, in gaps, on the pause area and in the corners.
Check:  npm run test:one -- "cards: no way out"
Expect: 1 pass, 0 fail
If stuck: There is no skip and no timer; null must leave the state exactly as it was.

### P024.16  Animate the chosen card for 120 ms   [SOL] [T1]
Goal:   A tapped card grows for 120 ms and only then is the pick sent.
Read:   src/app/cards.ts
Change: src/app/card-selection.ts, test/app/card-selection.test.ts
Do:     1. Write the test "cards: pick is sent after 120 ms". 2. Add the state union idle or chosen (index, elapsed). 3. Add tickCards(state, ms) returning the grow scale and the pick once elapsed reaches 120. 4. Ignore further taps once chosen.
Check:  npm run test:one -- "cards: pick is sent"
Expect: 1 pass, 0 fail
If stuck: Send the pick exactly once, or the next level-up would be picked by itself.

### P024.17  Wire tap, growth and pick   [SOL] [T5]
Goal:   Tapping a card grows it and the fight continues with that power.
Read:   src/web/main.ts, src/app/cards.ts
Change: src/web/main.ts, src/app/card-face.ts
Do:     1. Send taps to cardHit while choosing, before the stick. 2. Scale the chosen card around its centre using tickCards. 3. Put the returned index into the next rules input. 4. Build and pick several cards.
Check:  LOOK: out/sher-choti.html, tap a card; it swells briefly, then the fight resumes with the new weapon level.
Expect: The pick applies once and the stick is not left stuck.
If stuck: Release the stick when cards open, or the soldier walks off after the pick.

### P024.18  Pick with keys 1 2 3 in dev   [SOL] [T1]
Goal:   In a dev build the keys 1, 2 and 3 choose the matching card with the same animation.
Read:   src/web/main.ts, src/app/cards.ts
Change: src/app/cards.ts, src/web/main.ts, test/app/cards.test.ts
Do:     1. Write the test "cards: keys one two three": also main.ts contains "keyCard(". 2. Add keyCard(key, dev) returning card index 0, 1 or 2, or null for anything else. 3. Route the key through the same chosen state as a tap. 4. Remove the old direct key pick.
Check:  npm run test:one -- "cards: keys one two"
Expect: 1 pass, 0 fail
If stuck: Other keys and non-dev builds must return null, so a phone with a keyboard cannot pick a card by accident.

### P024.19  Add the card sound recipe   [SOL] [T1]
Goal:   The sound table holds the card and levelup recipes exactly as the design lists them.
Read:   src/web/audio.ts, design/sfx.json
Change: src/web/audio.ts, test/app/audio.test.ts
Do:     1. Write the test "audio: card sounds match design": card and levelup in SFX equal their rows in design/sfx.json. 2. Copy the card row from design/sfx.json into the SFX table. 3. Correct the levelup values if they differ, and add no other sounds.
Check:  npm run test:one -- "audio: card sounds match"
Expect: 1 pass, 0 fail
If stuck: The full sound engine comes in a later phase and replaces this table, so keep this change to two rows.

### P024.20  Play levelup when cards open   [SOL] [T1]
Goal:   The level-up sound plays as the cards appear and the card sound plays on the pick.
Read:   src/web/main.ts, src/app/cards.ts, src/web/audio.ts
Change: src/web/main.ts, src/app/cards.ts, test/app/cards.test.ts
Do:     1. Write the test "cards: sounds once on open and once on pick": also main.ts contains "cardSounds(". 2. Add cardSounds(before, after) returning levelup, card or nothing. 3. Play levelup when choosing begins and remove that event so it cannot replay. 4. Play card when the tap is accepted.
Check:  npm run test:one -- "cards: sounds once"
Expect: 1 pass, 0 fail
If stuck: The current loop handles events only when not choosing, so the level-up sound arrives late today.

### P024.21  Test describe on every possible card   [SOL] [T1]
Goal:   One test builds every card the game can offer and finds no missing name, text or number.
Read:   src/app/cards.ts
Change: test/app/card-values.test.ts
Do:     1. Write the test "cards: every possible card is complete". 2. Build choices for all weapon levels, passive levels, saathi adds, squad levels and heal. 3. Check all keys exist in three languages. 4. Check no number is undefined or NaN.
Check:  npm run test:one -- "cards: every possible card"
Expect: 1 pass, 0 fail
If stuck: Squad levels stop at 5 and passives at 5, while weapons go to 8.

### P024.22  Read the cards in all languages   [SOL] [T5]
Goal:   Cards are readable in Hinglish, Hindi and English with nothing outside a card.
Read:   src/app/cards.ts, design/screens.json
Change: src/app/cards.ts
Do:     1. With ?dev=1 import stars on missions 1 to 9, then play until several cards appear in each language. 2. Check a Bofors card and a saathi card, the longest ones. 3. Reduce font sizes only where text leaves a card. 4. Build after each change.
Check:  LOOK: out/sher-choti.html in three languages; every card line stays inside its card.
Expect: No overlap between text, tag and icon.
If stuck: Hindi needs more height than English, so leave extra space between lines.

### P024.23  Check many level-ups in a row   [SOL] [T1]
Goal:   Ten level-ups in a row give ten single picks, and a double tap picks only once.
Read:   src/web/main.ts, src/app/cards.ts
Change: src/app/card-selection.ts, src/web/main.ts, test/app/cards.test.ts
Do:     1. Write the test "cards: ten picks in a row": ten choosing states, each tapped twice, give exactly ten upgrades. 2. Ignore taps for the first 200 ms of new cards. 3. Reset the chosen state whenever new cards appear.
Check:  npm run test:one -- "cards: ten picks in a row"
Expect: 1 pass, 0 fail
If stuck: A double tap can land on the next set of cards, which the 200 ms wait stops.

### P024.24  Run all card tests together   [SOL] [T2]
Goal:   All card tests and rule tests pass.
Read:   test/app/cards.test.ts
Change: test/app/cards.test.ts
Do:     1. Read the card tests and remove duplicated checks. 2. Keep every test name that starts with cards:. 3. Run the check and report the real output.
Check:  npm test
Expect: 0 fail, with the card tests among those run
If stuck: npm test already includes test/app, so one run covers the card tests.

### P024.25  Phase gate: level-up cards   [SOL] [T2]
Goal:   Every success line of the level-up cards spec points at real code or a real test, and the phase is marked Converged.
Read:   specs/P024/spec.md, specs/P024/tasks.md
Change: specs/P024/tasks.md
Do:     1. Walk the success list in the spec and point at the code or test that meets each line. 2. Append every missing piece as a new numbered line at the end of the tasks file. 3. When nothing is missing, write Converged and the date at the top of the tasks file. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier lines in the tasks file; only append new ones below the last pocket.

### P024.26  Only offer distinct actions that can benefit the player   [SOL] [T1]
Goal:   A full-health player cannot lose an available upgrade to a redundant heal.
Read:   src/app/cards.ts, src/web/main.ts, test/app/cards.test.ts
Change: src/app/cards.ts, src/web/main.ts, test/app/cards.test.ts
Do:     Hide trailing duplicate heals and zero-benefit healing. Keep one way back when nothing else remains. Preserve all simulation indices.
Check:  npm run test:one -- "cards: padding"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

### P024.27  Show capped recovery and the full-health return action   [SOL] [T1]
Goal:   Show true healing at the cap, a clear resume action if every item has reached its limit, and an unlock hint on the first offer.
Read:   src/core/data/strings.ts, src/app/card-face.ts, test/app/cards.test.ts
Change: src/core/data/strings.ts, src/app/card-face.ts, test/app/cards.test.ts
Do:     Localise the card explanation and display the health gain instead of the uncapped amount.
Check:  npm run test:one -- "cards: three cards are written"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

### P024.28  Mirror names, recovery text and stat labels   [SOL] [T1]
Goal:   The design export matches all 30 new translations.
Read:   design/data.json
Change: design/data.json
Do:     Update only the strings object.
Check:  node --test test/app/strings.test.ts
Expect: All three languages are available.
If stuck: Keep the same indicators in both game views.

### P024.29  Keep both choice tones audible under heavy fire   [SOL] [T1]
Goal:   Effect bursts cannot displace the level-up or pick cue.
Read:   src/web/audio.ts
Change: src/web/audio.ts
Do:     Reserve two of the existing twelve voices for the choice transition.
Check:  LOOK: use an accelerated mission with Web Audio instrumentation. Accept one pick at 200 ms and attempt a repeat.
Expect: One 1320 Hz endpoint and one 880 Hz endpoint, with the same twelve-voice cap.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- test/app/cards.test.ts holds the world still for 20 steps then applies one pick. Ten consecutive levels with repeated taps granted exactly ten upgrades. The input guard waits 200 ms after opening, and the animated confirmation takes 120 ms. Reduced motion keeps the outline and omits growth.
- test/app/card-values.test.ts compares all 80 upgrade variants to the current loadout and game tables. Measured renders in three languages placed 240 sets of labels in their cards. Chromium displayed three live offers on the bridge in all languages. Bofors, Medic and Marksman were also visually inspected.
- Mission 1 originally displayed a full-health heal twice. The world still has its three replay indices. The UI omits trailing redundant heals, retaining one return action if the equipment pool is exhausted. The first rifle upgrade remains at index 0.
- In an accelerated Chromium replay a burst of sound effects initially prevented the opening tone. Reserving two mixer slots kept the twelve-voice limit. Touch and development keyboard trials each registered the level tone once and the pick tone once, and both applied rifle level two. A tap at 199 ms was ignored. Input at 200 ms was accepted.
- The 619-test suite passed. File-list repairs separate the existing renderer, stat computation and selection input. The design export includes all new translated keys.
