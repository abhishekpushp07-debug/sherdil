Converged 2026-12-22

# P040 Saathi: the four kinds: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P040.01 [SOL] [T1] Test rifleman damage and rounds (repaired)
- [x] P040.02 [SOL] [T1] Test rifleman delay and range (repaired)
- [x] P040.03 [SOL] [T1] Test sniper saathi damage and rounds (repaired)
- [x] P040.04 [SOL] [T1] Test sniper saathi delay and range (repaired)
- [x] P040.05 [SOL] [T1] Test LMG saathi damage and rounds (repaired)
- [x] P040.06 [SOL] [T1] Test LMG saathi delay and range (repaired)
- [x] P040.07 [SOL] [T1] Test medic damage and rounds (repaired)
- [x] P040.08 [SOL] [T1] Test medic delay and range (repaired)
- [x] P040.09 [SOL] [T1] Test the sniper saathi picks the toughest (repaired)
- [x] P040.10 [SOL] [T1] Test the gunner fires a fan of three (repaired)
- [x] P040.11 [SOL] [T1] Test medic healing and pistol together (repaired)
- [x] P040.12 [SOL] [T1] Test gussa doubles saathi damage (repaired)
- [x] P040.26 [SOL] [T1] Expire boosted squad cooldowns on their intended tick
- [x] P040.13 [SOL] [T1] Test tiranga speeds saathi by half again (repaired)
- [x] P040.14 [SOL] [T1] Test saathi obey the night sight limit (repaired)
- [x] P040.15 [SOL] [T5] Draw four saathi icons by code
- [x] P040.16 [SOL] [T5] Place saathi icons on their cards
- [x] P040.17 [SOL] [T1] Return saathi card numbers from the table
- [x] P040.18 [SOL] [T1] Add saathi number strings in three languages
- [x] P040.19 [SOL] [T5] Show saathi numbers on add cards
- [x] P040.20 [ASTRA] [T1] Emit an event when a saathi fires (repaired)
- [x] P040.21 [SOL] [T1] Map each saathi to a sound recipe
- [x] P040.22 [SOL] [T1] Play saathi sounds in the game
- [x] P040.23 [SOL] [T1] Add a saathi mode to the range tool
- [x] P040.24 [ASTRA] [T1] Compare measured damage with the table
- [x] P040.27 [SOL] [T1] Verify the gunner shot count at every squad level
- [x] P040.28 [SOL] [T1] Preserve long replay coverage when the boss falls earlier
- [x] P040.25 [SOL] [T2] Phase gate: the four saathi kinds

### P040.01  Test rifleman damage and rounds   [SOL] [T1]
Goal:   A test proves the rifleman deals 10 damage with 1 round per volley.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi rifle damage and rounds" on a mission 1 world. 2. Use one rifleman, one tough enemy 150 pixels away, and call updateSaathi once. 3. Count the new shots in w.shots and read their damage. 4. Assert damage 10 and 1 fired per volley at squad level 1.
Check:  npm run test:one -- "saathi rifle damage"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Place the soldier so his own weapons are not called.

### P040.02  Test rifleman delay and range   [SOL] [T1]
Goal:   A test proves the rifleman waits 0.45 seconds between volleys and reaches 360 pixels.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi rifle delay and range" with a single rifleman. 2. Set the saathi position to soldier plus SAATHI_SLOTS[0], so it does not walk before firing. 3. Put an enemy 355 pixels from the saathi and assert it fires, then check cd equals 0.45. 4. In a fresh world put the enemy 365 pixels away and assert nothing fires. 5. Assert the idle delay is 0.2 seconds there.
Check:  npm run test:one -- "saathi rifle delay"
Expect: 1 pass, 0 fail
If stuck: Range is measured from the saathi, not the soldier, and mission 1 must have no night or storm.

### P040.03  Test sniper saathi damage and rounds   [SOL] [T1]
Goal:   A test proves the sniper saathi deals 60 damage with 1 round per volley.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi marksman damage and rounds" on a mission 1 world. 2. Use one sniper saathi, one tough enemy 150 pixels away, and call updateSaathi once. 3. Read the enemy health lost, since this kind hits at once. 4. Assert damage 60 and 1 fired per volley at squad level 1.
Check:  npm run test:one -- "saathi marksman damage"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Give the enemy far more health than one hit.

### P040.04  Test sniper saathi delay and range   [SOL] [T1]
Goal:   A test proves the sniper saathi waits 2.2 seconds between volleys and reaches 580 pixels.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi marksman delay and range" with a single sniper saathi. 2. Set the saathi position to soldier plus SAATHI_SLOTS[0], so it does not walk before firing. 3. Put an enemy 575 pixels from the saathi and assert it fires, then check cd equals 2.2. 4. In a fresh world put the enemy 585 pixels away and assert nothing fires. 5. Assert the idle delay is 0.2 seconds there.
Check:  npm run test:one -- "saathi marksman delay"
Expect: 1 pass, 0 fail
If stuck: Range is measured from the saathi, not the soldier, and mission 1 must have no night or storm.

### P040.05  Test LMG saathi damage and rounds   [SOL] [T1]
Goal:   A test proves the LMG saathi deals 7 damage with 3 rounds per volley.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi gunner damage and rounds" on a mission 1 world. 2. Use one LMG saathi, one tough enemy 150 pixels away, and call updateSaathi once. 3. Count the new shots in w.shots and read their damage. 4. Assert damage 7 and 3 fired per volley at squad level 1.
Check:  npm run test:one -- "saathi gunner damage"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Place the soldier so his own weapons are not called.

### P040.06  Test LMG saathi delay and range   [SOL] [T1]
Goal:   A test proves the LMG saathi waits 0.7 seconds between volleys and reaches 320 pixels.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi gunner delay and range" with a single LMG saathi. 2. Set the saathi position to soldier plus SAATHI_SLOTS[0], so it does not walk before firing. 3. Put an enemy 315 pixels from the saathi and assert it fires, then check cd equals 0.7. 4. In a fresh world put the enemy 325 pixels away and assert nothing fires. 5. Assert the idle delay is 0.2 seconds there.
Check:  npm run test:one -- "saathi gunner delay"
Expect: 1 pass, 0 fail
If stuck: Range is measured from the saathi, not the soldier, and mission 1 must have no night or storm.

### P040.07  Test medic damage and rounds   [SOL] [T1]
Goal:   A test proves the medic deals 6 damage with 1 round per volley.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi medic damage and rounds" on a mission 1 world. 2. Use one medic, one tough enemy 150 pixels away, and call updateSaathi once. 3. Count the new shots in w.shots and read their damage. 4. Assert damage 6 and 1 fired per volley at squad level 1.
Check:  npm run test:one -- "saathi medic damage"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Place the soldier so his own weapons are not called.

### P040.08  Test medic delay and range   [SOL] [T1]
Goal:   A test proves the medic waits 0.9 seconds between volleys and reaches 300 pixels.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi medic delay and range" with a single medic. 2. Set the saathi position to soldier plus SAATHI_SLOTS[0], so it does not walk before firing. 3. Put an enemy 295 pixels from the saathi and assert it fires, then check cd equals 0.9. 4. In a fresh world put the enemy 305 pixels away and assert nothing fires. 5. Assert the idle delay is 0.2 seconds there.
Check:  npm run test:one -- "saathi medic delay"
Expect: 1 pass, 0 fail
If stuck: Range is measured from the saathi, not the soldier, and mission 1 must have no night or storm.

### P040.09  Test the sniper saathi picks the toughest   [SOL] [T1]
Goal:   A test proves the sniper saathi shoots the enemy with the most health, not the nearest.
Read:   test/core.test.ts, src/core/combat.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi marksman targets toughest" with a weak near enemy and a strong far one. 2. Place them in different directions so one line cannot hit both. 3. Call updateSaathi once and assert only the strong enemy lost health.
Check:  npm run test:one -- "saathi marksman targets"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. The line hits everything it crosses, so keep the two well apart in angle.

### P040.10  Test the gunner fires a fan of three   [SOL] [T1]
Goal:   A test proves the three gunner bullets leave at three angles, 0.12 radians apart.
Read:   test/core.test.ts, src/core/combat.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi gunner fan of three" with one enemy straight to the right. 2. Call updateSaathi once and read the angle of each new shot from its velocity. 3. Assert angles of minus 0.12, 0 and plus 0.12, within 0.001.
Check:  npm run test:one -- "saathi gunner fan"
Expect: 1 pass, 0 fail
If stuck: Start the saathi on its slot and put the enemy level with it, or the middle angle is not zero.

### P040.11  Test medic healing and pistol together   [SOL] [T1]
Goal:   A test proves the medic restores 1.2 health per second, stops at maximum and still shoots.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi medic heals and shoots" with soldier health at 50. 2. Call updateSaathi for 30 ticks with one enemy in range and assert health 51.2. 3. Assert at least one pistol shot was fired. 4. Set health just under maximum and assert it never passes maximum.
Check:  npm run test:one -- "saathi medic heals"
Expect: 1 pass, 0 fail
If stuck: Healing also grows with squad level, so keep the level at 1 and allow a tolerance of 0.01.

### P040.12  Test gussa doubles saathi damage   [SOL] [T1]
Goal:   A test proves that during gussa every saathi hit is twice as strong.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi gussa doubles damage" using rifle and gunner. 2. Set p.gussa to 5 and call updateSaathi once for each kind. 3. Assert shot damage 20 and 14. 4. Assert the next delay is unchanged, because gussa does not speed up saathi.
Check:  npm run test:one -- "saathi gussa doubles"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that rule. Gussa speeds only the soldier weapons, not the squad.

### P040.13  Test tiranga speeds saathi by half again   [SOL] [T1]
Goal:   A test proves that during tiranga the saathi fire one and a half times as often.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi tiranga rate" with one rifleman and an enemy that cannot die. 2. Count shots over 300 ticks with tiranga at zero, then with it held at 20. 3. Assert the second count is between 1.4 and 1.6 times the first.
Check:  npm run test:one -- "saathi tiranga rate"
Expect: 1 pass, 0 fail
If stuck: Delays round up to whole ticks, so compare counts over many shots rather than exact times.

### P040.14  Test saathi obey the night sight limit   [SOL] [T1]
Goal:   A test proves saathi cannot shoot into the dark and can again while a flare is up.
Read:   test/core.test.ts, src/core/combat.ts, src/core/data/missions.ts
Change: test/rules/saathi.test.ts
Do:     1. Write the test "saathi night sight limit" on a copy of mission 1 with night added. 2. Use vision 200, a sniper saathi and an enemy 400 pixels away. 3. Assert no hit in the dark, then set goal.flare to 5 and assert a hit.
Check:  npm run test:one -- "saathi night sight"
Expect: 1 pass, 0 fail
If stuck: Copy the mission and modifiers objects before editing, or other tests will run at night too.

### P040.15  Draw four saathi icons by code   [SOL] [T5]
Goal:   Each saathi kind has its own icon that reads at small size.
Read:   src/render/icons.ts, src/render/draw.ts
Change: src/render/icons.ts
Do:     1. In drawIcon, add or replace the cases rifle, marksman, gunner and medic. 2. Draw a rifle, a scoped rifle, a gun on two legs and a medicine bag. 3. Ring each icon in that saathi's band colour.
Check:  LOOK: run node tools/shots.ts icons and open out/fig/icons.png; the last four icons have different shapes and ring colours.
Expect: Four distinct saathi icons.
If stuck: Mark the medicine bag with a green plus sign, never a red cross on white.

### P040.16  Place saathi icons on their cards   [SOL] [T5]
Goal:   Every saathi add card in the peek picture shows the icon of its kind.
Read:   src/app/cards.ts, src/render/icons.ts, tools/peek.ts
Change: tools/peek.ts, src/app/cards.ts
Do:     1. Change the peek case squad-cards to draw three add cards, with a second run argument for the fourth. 2. Make describe give each add card the icon id of its kind. 3. Keep the squad icon on the upgrade card.
Check:  LOOK: run node tools/peek.ts squad-cards and open out/peek.png; each add card shows its own icon with no text over it.
Expect: Saathi cards with matching icons and clear text.
If stuck: drawCards already draws view.icon, so set the id rather than drawing twice.

### P040.17  Return saathi card numbers from the table   [SOL] [T1]
Goal:   describe gives a saathi add card damage, rounds and heal scaled by squad level.
Read:   src/app/cards.ts, src/core/data/arsenal.ts, test/app/cards.test.ts
Change: test/app/cards.test.ts, src/app/cards.ts
Do:     1. Write the test "cards: saathi rounds and heal" for gunner at level 1 and medic at level 3. 2. Assert the gunner shows damage 7 and rounds 3, and the medic damage 9 and heal 1.8. 3. Add the rounds row with label card.num.count when shots is above 1. 4. Scale damage and heal, not rounds, by 1 plus 0.25 per level above 1.
Check:  npm run test:one -- "cards: saathi rounds"
Expect: 1 pass, 0 fail.
If stuck: describe already scales these numbers from phase 24, so add only what the test misses.

### P040.18  Add saathi number strings in three languages   [SOL] [T1]
Goal:   The damage, rounds and heal labels exist in all three languages, each under 32 characters.
Read:   src/core/data/strings.ts, test/app/cards.test.ts
Change: src/core/data/strings.ts, test/app/cards.test.ts
Do:     1. Write the test "strings: saathi numbers" for card.num.damage, card.num.count and card.num.heal. 2. Assert three non-empty entries under 32 characters for each. 3. Fix only entries that fail.
Check:  npm run test:one -- "strings: saathi numbers"
Expect: 1 pass, 0 fail
If stuck: These keys were added in phase 24, so never add a second set.

### P040.19  Show saathi numbers on add cards   [SOL] [T5]
Goal:   Hindi saathi add cards show the name and number lines inside each card.
Read:   src/app/cards.ts, tools/peek.ts
Change: tools/peek.ts, src/app/cards.ts
Do:     1. Let the peek case squad-cards take a language number 0, 1 or 2 first. 2. Include the medic card, which has one line more. 3. Shrink or wrap any line that leaves its card.
Check:  LOOK: run node tools/peek.ts squad-cards 1 and open out/peek.png; Hindi name and number lines sit inside every card.
Expect: Hindi numbers on each card with nothing cut off.
If stuck: Lay out the medic card first and fit the others to the same spacing.

### P040.20  Emit an event when a saathi fires   [ASTRA] [T1]
Goal:   Each saathi volley adds one event naming the kind, so the speakers can react.
Read:   src/core/types.ts, src/core/combat.ts, test/core.test.ts
Change: src/core/types.ts, src/core/combat.ts, test/app/saathi-event.test.ts
Do:     1. Write the test "saathi fire event" expecting one event per volley of rifle and gunner. 2. Add the union member with type saathi and a kind field to GameEvent. 3. Push it in updateSaathi after a volley, including the sniper saathi. 4. Change no damage, timing or random call.
Check:  npm run test:one -- "saathi fire event"
Expect: 1 pass, 0 fail
If stuck: Events never feed back into the rules, so the golden file must still match at the gate without re-recording.

### P040.21  Map each saathi to a sound recipe   [SOL] [T1]
Goal:   A function gives the sound name for every saathi kind, using recipes that already exist.
Read:   design/sfx.json, src/core/types.ts
Change: src/audio/sfx.ts, test/app/saathisound.test.ts
Do:     1. Write the test "sound: saathi mapping" for all four kinds. 2. In the new file src/audio/sfx.ts add saathiSound(kind): rifle fire, gunner fire_lmg, medic fire. 3. Return none for the sniper saathi, because its line event already sounds rail. 4. Assert every returned name exists in design/sfx.json.
Check:  npm run test:one -- "sound: saathi mapping"
Expect: 1 pass, 0 fail
If stuck: Use a switch with no default, so a new kind fails the typecheck until it gets a sound.

### P040.22  Play saathi sounds in the game   [SOL] [T1]
Goal:   playEvents plays a saathi volley at 60 percent of its recipe loudness.
Read:   src/web/audio.ts, src/audio/sfx.ts, design/sfx.json
Change: src/web/audio.ts, test/app/saathisound.test.ts
Do:     1. Write the test "sound: saathi volley is soft" with a fake globalThis.AudioContext recording gain values. 2. Call playEvents with a rifle saathi event and assert one gain of 0.03. 3. Copy the fire_lmg row from design/sfx.json into SFX. 4. Give play an optional volume and handle the saathi event with saathiSound at 0.6, keeping the time limits.
Check:  npm run test:one -- "sound: saathi volley"
Expect: 1 pass, 0 fail.
If stuck: play swallows errors, so a fake missing one method gives silence and no recorded gain.

### P040.23  Add a saathi mode to the range tool   [SOL] [T1]
Goal:   The range tool prints the measured damage per second of one saathi kind.
Read:   tools/range.ts, src/core/combat.ts, src/core/data/arsenal.ts
Change: tools/range.ts
Do:     1. Add tools/range.ts if missing, and add the argument "saathi" followed by a kind. 2. Put one unmoving enemy with huge health 100 pixels from that saathi. 3. Step updateSaathi and updateShots for 60 seconds of ticks. 4. Print damage dealt divided by 60.
Check:  node tools/range.ts saathi rifle
Expect: one line with the kind and a number near 21, exit code 0
If stuck: Set the enemy fixed and never call updateEnemies; close range keeps all three gunner bullets on target.

### P040.24  Compare measured damage with the table   [ASTRA] [T1]
Goal:   One run prints table and measured damage per second for all four kinds and fails on a large gap.
Read:   tools/range.ts, src/core/data/arsenal.ts, src/core/combat.ts
Change: tools/range.ts
Do:     1. Add the argument "saathi all" that measures every kind in SAATHI_ORDER. 2. Compute the table value as damage times shots divided by cooldown. 3. Print both values and the gap in percent. 4. Exit with code 1 when any gap is above 10 percent.
Check:  node tools/range.ts saathi all
Expect: four rows near 22.2, 27.3, 30 and 6.7, every gap under 10 percent
If stuck: Delays round up to whole ticks, so a few percent low is normal; do not change game numbers to hide it.

### P040.25  Phase gate: the four saathi kinds   [SOL] [T2]
Goal:   Every success line of phase 40 points at code or a passing test, and the phase is marked Converged.
Read:   specs/P040/spec.md, specs/P040/tasks.md, tools/which-tests.ts
Change: specs/P040/tasks.md
Do:     1. Walk the success list in the spec and point at the code or test for each line. 2. Append any missing work as new lines P040.26 onward, without editing earlier lines. 3. When nothing is missing, write Converged and the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test or code to point at is missing work, so append it rather than ticking it.

### P040.26  Expire boosted squad cooldowns on their intended tick   [SOL] [T1]
Goal:   Make a 0.45 second cooldown at 1.5 times normal speed expire after nine ticks.
Read:   src/core/combat.ts, design/data.json, test/golden.json
Change: src/core/combat.ts, design/data.json, test/golden.json
Do:     Clear only accelerated fractional residue. Compare all twenty campaign missions on ten seeds against the old results before recording the intentional replay change.
Check:  npm run test:golden
Expect: 20 recorded outcomes agree at seed 1999 and ordinary cooldown behavior remains unchanged.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- test/rules/saathi.test.ts checks all four roles, the marksman's target, three gunner angles, medic healing, night visibility and Gussa. The scope changes move these checks out of the shared core file.
- A positive floating-point remainder delayed boosted volleys. P040.26 corrects expiry only during Tiranga. Over 300 ticks the rifle fires 34 times with the boost and 22 without. The broad tolerance experiment also changed ordinary retries and was discarded.
- Running tools/export.ts on ten seeds per mission changed the reference fingerprints of missions 7, 8, 10, 15 and 19. Only the runs section of design/data.json changed. Campaign bot results went from 178 to 185 wins and 464 to 473 stars in 200 attempts. Review mission 10 in P097, where the ten-seed wins rose from six to ten. No authored stat, enemy, mission or starting loadout changed.
- The saathi card previews in tools/peek.ts cover all four icons, Hindi lines, gunner rounds and the next squad level. test/app/saathi-event.test.ts and test/app/saathisound.test.ts check one event per volley, gain, mute, separate rate limits and no duplicate marksman sound.
- node tools/range.ts saathi all measures rifle 21.50, marksman 28.00, gunner 28.70 and medic 6.50 damage per second. The largest difference is 4.33% against the allowed 10%.

### P040.27  Verify the gunner shot count at every squad level   [SOL] [T1]
Goal:   Make the complete squad card test cover every round count.
Read:   test/app/card-values.test.ts
Change: test/app/card-values.test.ts
Do:     Include the expected count for multi-round volleys after damage. Preserve exact single-round, wait, range, healing and squad level expectations.
Check:  npm run test:one -- "cards: saathi numbers"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

### P040.28  Preserve long replay coverage when the boss falls earlier   [SOL] [T1]
Goal:   Exercise a complete boss win and another run that exceeds 13500 ticks.
Read:   test/app/replay.test.ts
Change: test/app/replay.test.ts
Do:     Verify both runs round trip under 20 KiB with exact fingerprints and keep the legacy format checks.
Check:  npm run test:one -- "replay: short gaps preserve"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.
