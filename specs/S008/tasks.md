# S008 Loot aur jhola: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S008.01 [STD] [T1] Add the item rows
- [ ] S008.02 [STD] [T1] Refuse unknown items in scenarios
- [ ] S008.03 [STD] [T1] Give each pack level its capacity
- [ ] S008.04 [STD] [T1] Sum the carried weight
- [ ] S008.05 [STD] [T1] Add to the bag with stack limits
- [ ] S008.06 [STD] [T1] Refuse what does not fit
- [ ] S008.07 [STD] [T1] Take any item with one input
- [ ] S008.08 [STD] [T1] Name the item to offer
- [ ] S008.09 [STD] [T1] Load guns that lie in scenarios
- [ ] S008.10 [STD] [T1] Keep everything on a swapped gun
- [ ] S008.11 [MAX] [T5] Show loot in the debug picture
- [ ] S008.12 [STD] [T1] Wear vest and helmet
- [ ] S008.13 [STD] [T1] Drop overflow on a pack swap
- [ ] S008.14 [STD] [T1] Take ammo by walking over
- [ ] S008.15 [STD] [T1] Guard the walk-over rule
- [ ] S008.16 [STD] [T1] Drop and pick back up
- [ ] S008.17 [STD] [T1] Split a stack on drop
- [ ] S008.18 [STD] [T1] Set stamina load from the pack
- [ ] S008.19 [STD] [T1] Build the loot test scenario
- [ ] S008.20 [STD] [T1] Teach the test player to loot
- [ ] S008.21 [STD] [T1] Keep looting deterministic
- [ ] S008.22 [STD] [T1] Name every item
- [ ] S008.23 [STD] [T4] Check the step budget with items
- [ ] S008.24 [STD] [T1] Prove the pickup rules together
- [ ] S008.25 [STD] [T2] Phase gate: Loot aur jhola

### S008.01  Add the item rows   [STD] [T1]
Goal:   The 77 ids of design2/items.json each have a typed row with the same kind, weight, tier and stack limit.
Read:   design2/items.json, src/core2/types.ts
Change: src/core2/data/items.ts, src/core2/items.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: every design item has a row": assert 77 rows; every id's kind, weight, tier, stack equal design2/items.json (tests may import JSON; src/core2 may not). 2. Type the rows in src/core2/data/items.ts; kind is weapon, ammo, attachment, gear, throwable, health, intel or key. 3. src/core2/items.ts exports itemRow(itemId); intel and key have no table row: weight 0, stack 1. 4. Item stays {id, itemId, pos, count}; its kind comes from the row.
Check:  npm run test:one -- "loot: every design item has a row"
Expect: 1 pass, 0 fail
If stuck: Ammo ids read ammo_<calibre>_<type>, such as ammo_5.56_ball.

### S008.02  Refuse unknown items in scenarios   [STD] [T1]
Goal:   checkScenario reports one problem for an item id with no row and one for a count of 0, and none for the range scenario.
Read:   src/core2/scenario.ts, src/core2/items.ts, src/core2/scenarios/range.ts
Change: src/core2/scenario.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: a scenario with an unknown item is refused": a scenario with item 'banana' and a bandage of count 0 gives 2 problems; range gives none. 2. In checkScenario look each item up with itemRow. 3. Weapon item ids must also be ids of the weapon table.
Check:  npm run test:one -- "loot: a scenario with an unknown item is refused"
Expect: 1 pass, 0 fail
If stuck: createWorld2 already copies scenario items; do not add that again.

### S008.03  Give each pack level its capacity   [STD] [T1]
Goal:   packCapacity returns 75 with no pack and 150, 200 and 270 for levels 1, 2 and 3, and a new soldier has no pack.
Read:   src/core2/types.ts, src/core2/world.ts, design2/gear.json
Change: src/core2/inventory.ts, src/core2/data/items.ts, src/core2/world.ts, test/core2/pack.test.ts
Do:     1. Write the test "pack: capacity is 75, 150, 200, 270": assert 75, 150, 200, 270 for 0 to 3; createWorld2 gives soldier.pack 0 and an empty soldier.bag. 2. Type the four capacities in src/core2/data/items.ts; packCapacity(level) reads them. 3. soldier.pack is 0|1|2|3; soldier.bag holds {itemId, count} entries, never ammunition.
Check:  npm run test:one -- "pack: capacity is 75, 150, 200, 270"
Expect: 1 pass, 0 fail
If stuck: Pack items weigh 0.
Criteria: A5.1, A5.4

### S008.04  Sum the carried weight   [STD] [T1]
Goal:   carriedWeight counts reserve rounds and bag entries, and never slotted weapons, their magazines, or worn gear.
Read:   src/core2/items.ts, src/core2/ammo.ts, src/core2/slots.ts, src/core2/inventory.ts
Change: src/core2/inventory.ts, test/core2/pack.test.ts
Do:     1. Write the test "pack: only packed things weigh": INSAS in hand, vest 2 worn, reserve set to 100 of 5.56 and 0 of 9mm, bag 2 bandage, 1 frag: 59. 2. Reserve weight comes from ammoWeight in src/core2/ammo.ts; keep no second ammo count. 3. Add carriedWeight(soldier): ammoWeight plus bag entries times unit weight. 4. Slotted weapons, khukri, vest, helmet and pack add 0.
Check:  npm run test:one -- "pack: only packed things weigh"
Expect: 1 pass, 0 fail
If stuck: A new soldier starts with 90 of 5.56 and 26 of 9mm; set both.
Criteria: A4.1

### S008.05  Add to the bag with stack limits   [STD] [T1]
Goal:   addToBag fills stacks up to the row's limit and sends ammunition to the reserve up to the carry limit, returning the leftover.
Read:   src/core2/items.ts, src/core2/ammo.ts, src/core2/inventory.ts
Change: src/core2/inventory.ts, test/core2/pack.test.ts
Do:     1. Write the test "pack: stacks and carry limits hold": 7 bandage give stacks 5 and 2; 200 rounds 5.56 into an empty reserve take 150 and leave 50. 2. Add addToBag(soldier, itemId, count) returning the new soldier and the leftover. 3. Ammunition goes through addAmmo of src/core2/ammo.ts, which already holds the limits.
Check:  npm run test:one -- "pack: stacks and carry limits hold"
Expect: 1 pass, 0 fail
If stuck: The limit is per calibre; do not check it a second time.
Criteria: A4.3

### S008.06  Refuse what does not fit   [STD] [T1]
Goal:   A take moves only the units that fit under capacity and emits pack_refused with reason heavy when none fit.
Read:   src/core2/inventory.ts, src/core2/items.ts, src/core2/types.ts
Change: src/core2/inventory.ts, test/core2/pack.test.ts
Do:     1. Write the test "pack: an item over capacity is refused": carried 70 of 75: one medkit (12) is refused, reason heavy; 20 rounds 5.56 takes 10. 2. Cap the count at floor of free weight over unit weight; the leftover stays on the ground. 3. Add event pack_refused {itemId, reason: heavy or limit}; limit means the carry limit is full.
Check:  npm run test:one -- "pack: an item over capacity is refused"
Expect: 1 pass, 0 fail
If stuck: Compare in tenths so 0.3-weight rounds fill exactly.
Criteria: A4.1

### S008.07  Take any item with one input   [STD] [T1]
Goal:   The existing Input2 take moves any non-weapon item within 2.0 m into the bag or reserve in one tick, and farther items stay.
Read:   src/core2/slots.ts, src/core2/step.ts, src/core2/inventory.ts
Change: src/core2/inventory.ts, src/core2/step.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: a take reaches 2 metres": a bandage at 1.9 m is in the bag after one step with one picked event; one at 2.1 m stays. 2. Input2.take and the gun case already exist from phase 6; add the other kinds in the items system. 3. Emit event picked {itemId, count}.
Check:  npm run test:one -- "loot: a take reaches 2 metres"
Expect: 1 pass, 0 fail
If stuck: An unknown id does nothing and does not throw.
Criteria: A1.1

### S008.08  Name the item to offer   [STD] [T1]
Goal:   offeredItem returns the closest ground item within 2.0 m that walking over would not take, ties by lowest id, or null.
Read:   src/core2/inventory.ts, src/core2/types.ts
Change: src/core2/inventory.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: nearest item in reach is offered": bandages at 1.5, 0.8, 2.5 m offer the 0.8 one; none within 2 m gives null. 2. Also: INSAS carried, 5.56 at 0.5 m below the reserve limit is skipped; at the limit it is offered. 3. Add offeredItem(world) as a pure function; the loot button and test player use it.
Check:  npm run test:one -- "loot: nearest item in reach is offered"
Expect: 1 pass, 0 fail
If stuck: Carried ammo means its calibre fits a gun in any slot.
Criteria: A1.1

### S008.09  Load guns that lie in scenarios   [STD] [T1]
Goal:   A ground weapon placed by a scenario without a gun state is taken with a full magazine and default fire mode.
Read:   src/core2/slots.ts, src/core2/world.ts, src/core2/data/weapons.ts
Change: src/core2/world.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: a scenario gun comes loaded": place an AK item with no gun state, take it: magazine equals the weapon table's mag, bloom 0. 2. createWorld2 gives each weapon item a gun state {id, mode, mag, bloom 0, cooldown 0}. 3. Use the gun state shape phase 6 puts on a dropped gun.
Check:  npm run test:one -- "loot: a scenario gun comes loaded"
Expect: 1 pass, 0 fail
If stuck: Mode is the first mode the weapon allows.

### S008.10  Keep everything on a swapped gun   [STD] [T1]
Goal:   One take with both long slots full drops the held gun at the soldier's position with its magazine, ammo type and attachments, emitting dropped and picked.
Read:   src/core2/slots.ts, src/core2/inventory.ts
Change: src/core2/slots.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: a swap keeps the dropped gun whole": INSAS with 12 rounds, type ap, attachments ['att_reddot']; take an AK: the ground INSAS shows all three. 2. Add optional ammoType and attachments to the gun state; absent means ball and none. 3. Phase 6 already swaps in one tick; add only what the test finds missing, and the two events.
Check:  npm run test:one -- "loot: a swap keeps the dropped gun whole"
Expect: 1 pass, 0 fail
If stuck: A second tap must take the INSAS back unchanged.
Criteria: A10.2

### S008.11  Show loot in the debug picture   [MAX] [T5]
Goal:   The debug picture draws ground items as tier shapes and prints carried weight over capacity.
Read:   src/render/debug2.ts, src/core2/inventory.ts, design2/loot.json
Change: src/render/debug2.ts
Do:     1. In debug2 draw each ground item: grey circle, green square, blue diamond, gold star by tier. 2. Print Jhola: carried / capacity in the bottom left. 3. Register see-scene lootground in src/web/scenes.ts: items of all four tiers, carried 61 of 75.
Check:  SEE: npm run see -- lootground --tick 1; at least one grey circle, green square, blue diamond and gold star, and the text Jhola: 61 / 75
Expect: all criteria true in the picture
If stuck: This is the flat debug view; 3D models come in phase 18.

### S008.12  Wear vest and helmet   [STD] [T1]
Goal:   Taking a vest or helmet wears it and drops the old one at the soldier's feet with its remaining durability.
Read:   src/core2/damage.ts, src/core2/inventory.ts, src/core2/items.ts
Change: src/core2/inventory.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: worn gear swaps and keeps durability": vest 1 with 40 left swapped for vest3: worn left 240, ground vest1 left 40. 2. Vest 120, 170, 240 and helmet 80, 150, 230 durability come from src/core2/damage.ts. 3. A ground gear item carries an optional left number; absent means full.
Check:  npm run test:one -- "loot: worn gear swaps and keeps durability"
Expect: 1 pass, 0 fail
If stuck: Do not copy the durability table; import it.

### S008.13  Drop overflow on a pack swap   [STD] [T1]
Goal:   After swapping to a smaller pack the overflow lies on the ground, taken from the heaviest unit weight first, and carried weight fits.
Read:   src/core2/inventory.ts, src/core2/items.ts
Change: src/core2/inventory.ts, test/core2/pack.test.ts
Do:     1. Write the test "pack: a smaller pack drops the heaviest first": 150 5.56, 2 medkit, 4 frag, 2 firstaid, dhaal (161): pack1 drops only dhaal. 2. Second case adds a spare vest3 (22), 183: dhaal then vest3 drop, leaving 131. 3. Taking a pack wears it and drops the old pack at the feet. 4. While over capacity drop one unit of the heaviest unit weight; ties by bag order, reserve rounds last.
Check:  npm run test:one -- "pack: a smaller pack drops the heaviest first"
Expect: 1 pass, 0 fail
If stuck: Weights: medkit 12, frag 5, firstaid 6, dhaal 30, vest3 22, 5.56 round 0.5.
Criteria: A5.2

### S008.14  Take ammo by walking over   [STD] [T1]
Goal:   Ammo for a carried gun within 1.0 m goes to the reserve with no input, up to capacity and the carry limit, within 9 ticks.
Read:   src/core2/inventory.ts, src/core2/step.ts, src/core2/ammo.ts
Change: src/core2/inventory.ts, src/core2/step.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: walking over carried ammo takes it": soldier with INSAS walks over 30 rounds 5.56; reserve rises within 9 ticks of coming within 1.0 m; with free weight 5, only 10 go in. 2. Run the walk-over check each step after movement. 3. Carried gun means any slot, not only the one in hand. 4. What does not fit stays on the ground; emit no refusal event for walk-over.
Check:  npm run test:one -- "loot: walking over carried ammo takes it"
Expect: 1 pass, 0 fail
If stuck: At 30 ticks a second, 0.3 s is 9 ticks.
Criteria: A1.3, A10.1

### S008.15  Guard the walk-over rule   [STD] [T1]
Goal:   Walking over every item row except ammo for a carried gun leaves all of them on the ground.
Read:   src/core2/items.ts, src/core2/inventory.ts
Change: src/core2/inventory.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: nothing else is ever auto taken": place each id from the rows, plus 9mm ammo, under a soldier without pistol; after 30 ticks all remain and a 5.56 control pile is gone. 2. Loop over the rows so a new item is covered without editing the test. 3. Fix any path that takes something else.
Check:  npm run test:one -- "loot: nothing else is ever auto taken"
Expect: 1 pass, 0 fail
If stuck: 5.56 rows are the only ones that may vanish in this test.
Criteria: A1.3

### S008.16  Drop and pick back up   [STD] [T1]
Goal:   An item dropped from the bag or reserve stays put, is not auto-taken until the soldier has been 1.5 m away, and can be taken again.
Read:   src/core2/inventory.ts, src/core2/step.ts, src/core2/slots.ts
Change: src/core2/inventory.ts, src/core2/step.ts, src/core2/replay.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: a dropped item can be taken again": drop 30 rounds, stand 60 ticks, they stay; walk 2 m away and back, taken. 2. Add Input2.dropPack {itemId, count} or null; Input2.drop already drops the held gun. Compare dropPack in replay.ts. 3. Set optional held true on the dropped item until the soldier is over 1.5 m away. 4. A take by id works on a held item at once.
Check:  npm run test:one -- "loot: a dropped item can be taken again"
Expect: 1 pass, 0 fail
If stuck: Without the hold-back, dropped ammo jumps back into the reserve in the same tick.
Criteria: A1.4

### S008.17  Split a stack on drop   [STD] [T1]
Goal:   Dropping part of a stack leaves the rest in the pack and puts one ground item with exactly the dropped count.
Read:   src/core2/inventory.ts, src/core2/items.ts
Change: src/core2/inventory.ts, test/core2/pack.test.ts
Do:     1. Write the test "pack: part of a stack can be dropped": from reserve 90 drop 30: 60 and 30; from 5 bandage drop 2: 3 and 2. 2. Use Input2.dropPack; a count above what is held drops all; 0 does nothing. 3. Apply the same path to throwables.
Check:  npm run test:one -- "pack: part of a stack can be dropped"
Expect: 1 pass, 0 fail
If stuck: Total units before and after must be equal.
Criteria: A4.3

### S008.18  Set stamina load from the pack   [STD] [T1]
Goal:   soldier.load is carried weight over pack capacity, so sprint costs 25 percent more only above 80 percent.
Read:   src/core2/stamina.ts, src/core2/ammo.ts, src/core2/inventory.ts
Change: src/core2/ammo.ts, src/core2/inventory.ts, src/core2/step.ts, test/core2/pack.test.ts
Do:     1. Write the test "pack: over 80 percent drains stamina faster": pack1: 1 s sprint costs 12 at 120 of 150 and 15 at 121; no pack: 61 of 75 costs 15. 2. Phase 6 sets load to ammunition weight over 75; replace that with carriedWeight over packCapacity, each tick. 3. Export overloaded(soldier): load above 0.8. The 25 percent already exists in stamina.ts.
Check:  npm run test:one -- "pack: over 80 percent drains stamina faster"
Expect: 1 pass, 0 fail
If stuck: Exactly 80 percent is not overloaded.
Criteria: A4.4

### S008.19  Build the loot test scenario   [STD] [T1]
Goal:   A loot scenario holds 30 ground items, covering weapon, ammo, attachment, gear, throwable, health, intel and key.
Read:   src/core2/scenarios/range.ts, src/core2/scenario.ts, src/core2/data/items.ts
Change: src/core2/scenarios/loot.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: the loot range holds 30 items": 30 items, at least one of each of the eight kinds; checkScenario gives none. 2. Write src/core2/scenarios/loot.ts and register it in src/core2/scenarios/index.ts. 3. Include AK, SMG, a pistol, pack1, pack3, vest2, 5.56 and 9mm ammo, itemIds intel and key. 4. Space items 2.5 m apart on an east-west line, soldier at the west end.
Check:  npm run test:one -- "loot: the loot range holds 30 items"
Expect: 1 pass, 0 fail
If stuck: No foes.

### S008.20  Teach the test player to loot   [STD] [T1]
Goal:   A scripted bot walks the loot scenario and ends holding its AK, wearing pack3, with more reserve than it started, never over capacity.
Read:   src/core2/bot2.ts, src/core2/scenarios/loot.ts, src/core2/inventory.ts
Change: src/core2/bot2.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: the test player clears the loot range": run 900 ticks; assert AK held, pack 3, reserve up, weight within capacity each tick. 2. Add a loot behaviour to bot2: walk to the next item, send take for offeredItem. 3. For each 5.56 or 9mm pile count ticks from 1.0 m to reserve change; assert at most 9, over 0 piles.
Check:  npm run test:one -- "loot: the test player clears the loot range"
Expect: 1 pass, 0 fail
If stuck: The bot may skip items the pack refuses; it must not stall on them.
Criteria: A10.1

### S008.21  Keep looting deterministic   [STD] [T1]
Goal:   A replayed loot run gives the same fingerprint2, which changes with any ground item, bag entry or worn pack.
Read:   src/core2/fingerprint.ts, src/core2/bot2.ts, src/core2/types.ts
Change: src/core2/fingerprint.ts, src/core2/replay.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: pickups replay to the same fingerprint": replay the bot log; then remove one ground item, one bag entry: each differs. 2. Add item positions, counts, bag entries and pack level to fingerprint2. 3. Make sure replay.ts compares take, drop and dropPack.
Check:  npm run test:one -- "loot: pickups replay to the same fingerprint"
Expect: 1 pass, 0 fail
If stuck: Run npm run golden2 after; if a golden changed only by the new fields, update it.

### S008.22  Name every item   [STD] [T1]
Goal:   All 77 design ids, intel, key and both refusal reasons have Hinglish, Hindi and English strings.
Read:   docs/v2/GEAR.md, design2/weapons.json, design2/items.json, src/core/data/strings.ts
Change: test/core2/loot.test.ts
Do:     1. Write the test "loot: every item has a name in three languages": assert item.<itemId> for 79 ids and pack.heavy, pack.limit: three non-empty entries each. 2. Add them in src/core/data/strings.ts: weapon names from weapons.json; throwable, gear and medicine names from GEAR.md; mine Zameeni bomb, radio Radio. 3. Attachments: Red dot, 2x scope, 4x scope, 8x scope, Silencer, Compensator, Choke, Badi magazine, Tez magazine, Aage ki grip, Bipod, Sangeen, UBGL launcher. 4. That list is att_reddot to att_ubgl in items.json order. Ammo ids are named by calibre and type, such as 5.56 Saadi goli.
Check:  npm run test:one -- "loot: every item has a name in three languages"
Expect: 1 pass, 0 fail
If stuck: Hindi column in Devanagari.

### S008.23  Check the step budget with items   [STD] [T4]
Goal:   The bench world has real walk-over pickups and still steps 200 foes and 400 items under 4 ms p99.
Read:   tools/bench2.ts, src/core2/inventory.ts, src/core2/scenario.ts, src/core2/los.ts
Change: tools/bench2.ts, src/core2/inventory.ts
Do:     1. In bench2 give the soldier an INSAS and walk him over 5.56 piles among the 400 items. 2. Print Walkovers: N and exit 1 when N is 0. 3. If p99 is over 4 ms, look items up with the grid of src/core2/los.ts.
Check:  npm run bench2
Expect: p99 under 4 ms and Walkovers above 0
If stuck: Reserve starts at 90; 150 is the limit, so place enough piles.

### S008.24  Prove the pickup rules together   [STD] [T1]
Goal:   One scripted run takes, walks over ammo, swaps a gun, drops it and takes it back, with every item unit accounted for.
Read:   src/core2/bot2.ts, src/core2/scenarios/loot.ts, src/core2/inventory.ts
Change: test/core2/loot.test.ts
Do:     1. Write the test "loot: full loot story in one run": script take, walk-over, swap, drop, retake on the loot scenario; count units before and after; assert at least 3 picked, 1 dropped and 1 walk-over. 2. Assert units on ground plus held equals the starting total. 3. Fix nothing here unless the count fails; then fix in src/core2/inventory.ts.
Check:  npm run test:one -- "loot: full loot story in one run"
Expect: 1 pass, 0 fail
If stuck: Magazine rounds count as units too.
Criteria: A1.1, A1.3, A1.4, A10.2

### S008.25  Phase gate: Loot aur jhola   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S008/spec.md, specs/S008/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S008/tasks.md, docs/v2/SCORE.md, specs/S008/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
