# S040 Jacket, helmet, jhola: level aur durlabhta: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S040.01 [STD] [T1] Give every item its tier tag
- [ ] S040.02 [STD] [T1] Set the numbers of vests, helmets, packs
- [ ] S040.03 [STD] [T1] Say which piece is better
- [ ] S040.04 [MAX] [T1] Show wear and tier in the pack
- [ ] S040.05 [MAX] [T1] Tag every pick-up card by tier
- [ ] S040.06 [MAX] [T5] Read four tiers on snow
- [ ] S040.07 [MAX] [T1] Report where a spent helmet flew
- [ ] S040.08 [MAX] [T1] Card shows wear before pick-up
- [ ] S040.09 [MAX] [T5] Draw the gear card with tier tag
- [ ] S040.10 [STD] [T1] Show the HUD vest and helmet tiers
- [ ] S040.11 [STD] [T1] Flash the HUD when armour breaks
- [ ] S040.12 [MAX] [T5] Keep gear cards off the soldier
- [ ] S040.13 [MAX] [T5] Model three vests on the ground
- [ ] S040.14 [MAX] [T5] Model three helmets on the ground
- [ ] S040.15 [MAX] [T5] Model three packs on the ground
- [ ] S040.16 [MAX] [T5] Put the worn vest and pack on
- [ ] S040.17 [MAX] [T5] Put the worn helmet on the soldier
- [ ] S040.18 [MAX] [T5] Send a helmet flying when shot off
- [ ] S040.19 [STD] [T1] Announce a rare pick-up once
- [ ] S040.20 [STD] [T1] Time the rare banner one second
- [ ] S040.21 [MAX] [T5] Highlight a rare find for one second
- [ ] S040.22 [MAX] [T5] Play a sound for rare finds
- [ ] S040.23 [STD] [T1] Name the gear in three languages
- [ ] S040.24 [STD] [T1] Test player takes better gear
- [ ] S040.25 [STD] [T2] Phase gate: Jacket, helmet, jhola: level aur durlabhta

### S040.01  Give every item its tier tag   [STD] [T1]
Goal:   Every item id in the design table resolves to its tier, one colour and one shape.
Read:   design2/items.json, design2/loot.json, src/core2/data/items.ts
Change: src/app2/tier.ts, test/app2/tier.test.ts
Do:     1. Write the test "gear: tiers have unique colour and shape": each items.json id gives its tier tag; four distinct tags. 2. Add src/app2/tier.ts: tagFor(itemId) from tier to colour and shape, exhaustive. 3. aam grey round, achha green square, durlabh blue diamond, khaas gold star. 4. Read tiers from the rows in src/core2/data/items.ts; assert vest3 durlabh, sniper khaas.
Check:  npm run test:one -- "gear: tiers have unique colour and shape"
Expect: 1 pass, 0 fail
If stuck: Assert at least 40 ids were checked.
Criteria: A3.1

### S040.02  Set the numbers of vests, helmets, packs   [STD] [T1]
Goal:   The nine wearables' numbers and weights sit in one data file that damage and inventory read.
Read:   design2/gear.json, src/core2/damage.ts, src/core2/inventory.ts, docs/v2/GEAR.md
Change: src/core2/data/gear.ts, src/core2/damage.ts, src/core2/inventory.ts, test/core2/gear.test.ts
Do:     1. Write the test "gear: nine wearables match the table": gear.ts equals design2/gear.json: shares, durability, weights, capacity. 2. Add src/core2/data/gear.ts with the nine rows. 3. Move the phase 7 vest and helmet numbers and phase 8 capacity there; delete the old copies. 4. Run the typecheck; earlier tests must import from their new home or a re-export.
Check:  npm run test:one -- "gear: nine wearables match the table"
Expect: 1 pass, 0 fail
If stuck: No pack means capacity 75. Re-export from damage.ts if old tests import it.

### S040.03  Say which piece is better   [STD] [T1]
Goal:   A piece is better if its level is higher, or level equal and durability higher.
Read:   src/core2/data/gear.ts, src/core2/inventory.ts
Change: src/core2/data/gear.ts, test/core2/gear.test.ts
Do:     1. Write the test "gear: behtar compares level before durability": vest2 at 10 beats vest1 at 120; vest2 at 100 beats vest2 at 61; equal is not better. 2. Add a pure betterGear(found, worn) to src/core2/data/gear.ts. 3. Anything beats an empty slot.
Check:  npm run test:one -- "gear: behtar compares level before durability"
Expect: 1 pass, 0 fail
If stuck: Packs have no durability; compare level only.
Criteria: B2.4

### S040.04  Show wear and tier in the pack   [MAX] [T1]
Goal:   The inventory lists worn vest and helmet with tier tag and remaining durability.
Read:   src/app2/inventory.ts, src/app2/tier.ts, src/core2/data/gear.ts
Change: src/app2/inventory.ts, test/app2/inventory-slots.test.ts
Do:     1. Write the test "inventory: worn armour shows tier and wear": vest2 at 61/170: green square, share 0.36. 2. Add rows for worn vest, helmet, pack to the pure inventory view. 3. Assert helmet3 shows blue diamond, pack1 shows capacity 150 and no bar.
Check:  npm run test:one -- "inventory: worn armour shows tier and wear"
Expect: 1 pass, 0 fail
If stuck: Pack panel exists since phase 19.
Criteria: A3.1, B2.4

### S040.05  Tag every pick-up card by tier   [MAX] [T1]
Goal:   The pick-up card of any item carries its tier colour and shape.
Read:   src/app2/pickcard.ts, src/app2/tier.ts, src/core2/data/index.ts
Change: src/app2/pickcard.ts, test/app2/gearcard.test.ts
Do:     1. Write the test "gearcard: every item card carries its tag": a card for each items.json id has tagFor's tag. 2. Add the tag to the card model in src/app2/pickcard.ts for all item kinds. 3. Count the cards checked and assert the count equals the table's ids.
Check:  npm run test:one -- "gearcard: every item card carries its tag"
Expect: 1 pass, 0 fail
If stuck: Do not build a second tier map.
Criteria: A3.1

### S040.06  Read four tiers on snow   [MAX] [T5]
Goal:   Ground items of the four tiers are told apart by shape at game camera height.
Read:   src/render/field2/items.ts, src/app2/tier.ts
Change: src/render/field2/items.ts
Do:     1. Register see-scene "tier-ground" in src/web/scenes.ts: vest1, vest2, vest3, sniper side by side on snow. 2. Enlarge or lift the phase 18 glow shapes until each reads. 3. Open the picture and name each shape.
Check:  SEE: npm run see -- tier-ground --size 1280x576; circle, square, diamond and star are each visible under its item on white snow
Expect: Four shapes named.
If stuck: Phase 18 drew the glows; this only makes them readable.
Criteria: A3.1

### S040.07  Report where a spent helmet flew   [MAX] [T1]
Goal:   A helmet's break event carries where it was and which way the shot went.
Read:   src/core2/damage.ts, src/core2/types.ts, src/core2/data/gear.ts
Change: src/core2/damage.ts, src/core2/types.ts, test/core2/gear.test.ts
Do:     1. Write the test "gear: helmet at zero durability flies off": helmet1 past 80: one armour_broken with at and dir. 2. Add at and dir to phase 7's armour_broken event for helmets. 3. Assert the slot is empty and the next head hit is unreduced.
Check:  npm run test:one -- "gear: helmet at zero durability flies off"
Expect: 1 pass, 0 fail
If stuck: Phase 7 already breaks the piece and emits armour_broken; add only the two fields.

### S040.08  Card shows wear before pick-up   [MAX] [T1]
Goal:   The card of a ground vest or helmet shows its remaining durability before pick-up.
Read:   src/app2/pickcard.ts, src/core2/data/gear.ts, src/app2/tier.ts, docs/v2/SCREENS.md
Change: src/app2/pickcard.ts, test/app2/gearcard.test.ts
Do:     1. Write the test "gearcard: ground vest shows durability bar and behtar": vest2 61/170: share 0.36, number 61. 2. Extend src/app2/pickcard.ts with gear rows: level, durability share, comparison mark. 3. Assert vest1 worn at 120 shows behtar hai via betterGear. 4. Assert a pack card shows capacity instead of a bar.
Check:  npm run test:one -- "gearcard: ground vest shows durability bar and behtar"
Expect: 1 pass, 0 fail
If stuck: Appears within 2 m, before any tap.
Criteria: B2.4

### S040.09  Draw the gear card with tier tag   [MAX] [T5]
Goal:   The card draws the tier shape and colour and the wear bar.
Read:   src/app2/pickcard.ts, src/app2/tier.ts, src/render/hud2.ts
Change: src/render/hud2.ts
Do:     1. Draw the tag shape, border colour and durability bar on the card. 2. Register see-scene "gear-cards" in src/web/scenes.ts with four cards, one a half-worn vest. 3. Open the picture and check each shape.
Check:  SEE: npm run see -- gear-cards; grey circle, green square, blue diamond, gold star; used vest bar about one third; cards do not overlap
Expect: All four shapes distinct.
If stuck: Readable at 640 x 320.
Criteria: A3.1, B2.4

### S040.10  Show the HUD vest and helmet tiers   [STD] [T1]
Goal:   The HUD vest and helmet icons show their tier and remaining durability.
Read:   src/app2/hud2.ts, src/app2/tier.ts, src/core2/data/gear.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/gearcard.test.ts
Do:     1. Write the test "gearcard: HUD icons carry tier shape and durability": vest3 at 120/240 gives blue diamond and half bar; no helmet gives no icon. 2. Add tier to the pure HUD view. 3. Draw the small shape beside each icon.
Check:  npm run test:one -- "gearcard: HUD icons carry tier shape and durability"
Expect: 1 pass, 0 fail
If stuck: Keep clear of the health 75 mark.

### S040.11  Flash the HUD when armour breaks   [STD] [T1]
Goal:   A broken vest or helmet flashes its HUD icon for one second, then it goes.
Read:   src/app2/hud2.ts, src/core2/types.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/gearcard.test.ts
Do:     1. Write the test "gearcard: broken piece flashes one second": armour_broken: flashing at 0.9 s, gone at 1.1. 2. Drive the flash from the armour_broken event in the pure HUD view. 3. Assert vest and helmet separately. 4. Draw the flashing icon in src/render/hud2.ts.
Check:  npm run test:one -- "gearcard: broken piece flashes one second"
Expect: 1 pass, 0 fail
If stuck: Time comes from ticks.

### S040.12  Keep gear cards off the soldier   [MAX] [T5]
Goal:   On small and square screens the gear card covers neither soldier nor buttons.
Read:   src/app2/pickcard.ts, src/app2/layout.ts, src/render/hud2.ts, docs/v2/SCREENS.md
Change: src/app2/pickcard.ts, src/render/hud2.ts, test/app2/gearcard-fit.test.ts
Do:     1. Write the test "gearcard: card fits both layouts": 640x320 and 1000x900: no overlap with buttons or the soldier box. 2. Soldier box: 160 wide, 200 high, centred on the soldier's screen point. Add a pure card box in src/app2/pickcard.ts avoiding it. 3. On square also keep the box inside the screen and 24 px clear of centre. 4. Make src/render/hud2.ts draw the card at that box. 5. Register see-scene "gear-fit" in src/web/scenes.ts: soldier beside a ground vest, card open.
Check:  SEE: npm run see -- gear-fit --size 640x320 && npm run see -- gear-fit --size 1000x900; in both pictures the card covers no soldier and no button
Expect: Card clear in both.
If stuck: Shrink rows before moving the card far from the item.

### S040.13  Model three vests on the ground   [MAX] [T5]
Goal:   Ground vests of level 1, 2 and 3 differ in shape and carry their tier tag.
Read:   src/render/field2/items.ts, src/core2/data/gear.ts, src/app2/tier.ts
Change: src/render/field2/items.ts
Do:     1. Model soft vest, plated vest, heavy vest with collar. 2. Register see-scene "vests" in src/web/scenes.ts. 3. Open the picture and judge each level.
Check:  SEE: npm run see -- vests; three vests side by side: second has a front plate, third a collar
Expect: Three levels told apart.
If stuck: Differ by silhouette.

### S040.14  Model three helmets on the ground   [MAX] [T5]
Goal:   Ground helmets of level 1, 2 and 3 differ in shape and carry their tier tag.
Read:   src/render/field2/items.ts, src/core2/data/gear.ts
Change: src/render/field2/items.ts
Do:     1. Model cap helmet, ear-covered helmet, visored helmet. 2. Register see-scene "helmets" in src/web/scenes.ts. 3. Open the picture and judge each level.
Check:  SEE: npm run see -- helmets; three helmets: second has ear covers, third a visor
Expect: Three levels told apart.
If stuck: Original shapes, no real insignia.

### S040.15  Model three packs on the ground   [MAX] [T5]
Goal:   Ground packs of level 1, 2 and 3 differ in size and carry their tier tag.
Read:   src/render/field2/items.ts, src/core2/data/gear.ts
Change: src/render/field2/items.ts
Do:     1. Model small, medium and tall framed pack. 2. Register see-scene "packs" in src/web/scenes.ts. 3. Open the picture and judge each level.
Check:  SEE: npm run see -- packs; three packs rising in height; third has a frame at its top
Expect: Three levels told apart.
If stuck: Height reads best from above.

### S040.16  Put the worn vest and pack on   [MAX] [T5]
Goal:   The soldier model shows which vest level he wears, with the phase 18 pack still fitting.
Read:   src/render/field2/soldier.ts, src/core2/data/gear.ts, src/render/field2/items.ts
Change: src/render/field2/soldier.ts
Do:     1. Attach the matching vest mesh to the torso; none shows plain jacket. 2. Keep the phase 18 pack sizes clear of the new vests. 3. Register see-scene "worn-vests" in src/web/scenes.ts: four soldiers with rising vest and pack. 4. Open the picture and judge.
Check:  SEE: npm run see -- worn-vests; torsos grow none, soft, plated, collared; no pack pokes through a vest; every rifle stays visible
Expect: Three levels told apart.
If stuck: Reuse ground meshes.

### S040.17  Put the worn helmet on the soldier   [MAX] [T5]
Goal:   The soldier model shows which helmet level he wears.
Read:   src/render/field2/soldier.ts, src/core2/data/gear.ts, src/render/field2/items.ts
Change: src/render/field2/soldier.ts
Do:     1. Attach the helmet mesh to the head; none shows the cap. 2. Register see-scene "worn-helmets" in src/web/scenes.ts, one of the four prone. 3. Open the picture and judge.
Check:  SEE: npm run see -- worn-helmets; four heads: cap and three helmet shapes; no face pokes through a helmet; prone helmet sits on the head
Expect: Three levels told apart.
If stuck: Follow the head in prone pose.

### S040.18  Send a helmet flying when shot off   [MAX] [T5]
Goal:   A shot-off helmet leaves the head, tumbles and lands.
Read:   src/render/field2/fx2.ts, src/render/field2/soldier.ts, src/core2/damage.ts
Change: src/render/field2/fx2.ts, src/render/field2/soldier.ts, src/core2/scenarios/gearyard.ts
Do:     1. On a helmet's armour_broken hide the worn mesh and fling a copy along dir. 2. Add src/core2/scenarios/gearyard.ts, listed in src/core2/scenarios/index.ts. 3. Register watch-scenario "helmet-off" in src/web/scenes.ts and watch it.
Check:  WATCH: npm run watch -- helmet-off 8; helmet leaves the head on the hit, spins, lands on the ground, head stays bare
Expect: Flight and landing seen.
If stuck: It is a visual only; no new item.

### S040.19  Announce a rare pick-up once   [STD] [T1]
Goal:   A first durlabh or khaas pick-up emits one rare event that picks its own sound cue.
Read:   src/core2/inventory.ts, src/core2/data/index.ts, src/audio/guns.ts, src/web/play2.ts
Change: src/core2/inventory.ts, src/audio/guns.ts, test/core2/gear.test.ts
Do:     1. Write the test "gear: rare pick-up emits one rare event": vest3 and sniper emit; vest2 none; repeat none. 2. Flag item instances already announced; emit rare-pickup with id and tier. 3. Make cueFor in src/audio/guns.ts return rare:durlabh or rare:khaas; assert both. 4. Assert gear held at the start is already announced.
Check:  npm run test:one -- "gear: rare pick-up emits one rare event"
Expect: 1 pass, 0 fail
If stuck: src/web/play2.ts already plays whatever cueFor returns.
Criteria: A3.4

### S040.20  Time the rare banner one second   [STD] [T1]
Goal:   The rare highlight lasts exactly one second and a second find waits its turn.
Read:   src/app2/hud2.ts, src/core2/types.ts
Change: src/app2/hud2.ts, test/app2/gearcard.test.ts
Do:     1. Write the test "gearcard: rare banner lasts one second": shown at 29 ticks, gone at 30; second queues. 2. Drive the banner from rare-pickup in the pure HUD view. 3. Assert the second find shows from tick 30 to 59.
Check:  npm run test:one -- "gearcard: rare banner lasts one second"
Expect: 1 pass, 0 fail
If stuck: 30 ticks a second.
Criteria: A3.4

### S040.21  Highlight a rare find for one second   [MAX] [T5]
Goal:   A rare pick-up shows a one-second highlight with tier colour and shape.
Read:   src/app2/hud2.ts, src/app2/tier.ts, src/render/hud2.ts
Change: src/app2/hud2.ts, src/render/hud2.ts
Do:     1. Add a banner to the HUD view: name, tier shape, colour glow. 2. Register see-scene "rare-find" in src/web/scenes.ts at 0.3 s after pick-up. 3. Open the picture.
Check:  SEE: npm run see -- rare-find; gold star and item name in the top third; banner overlaps neither soldier nor any button
Expect: Banner clear of soldier.
If stuck: One second exactly; queue a second find.
Criteria: A3.4

### S040.22  Play a sound for rare finds   [MAX] [T5]
Goal:   The cue file plays two rare chimes unlike the ordinary pick-up.
Read:   src/audio/guns.ts
Change: src/audio/guns.ts
Do:     1. Synthesise a short rising chime for durlabh and a fuller one for khaas. 2. Register hear-cue "rare" in src/web/cues.ts: ordinary, durlabh, khaas. 3. Render and listen.
Check:  HEAR: npm run hear -- rare; an ordinary click, then two rising notes, then three rising notes, each sound under one second
Expect: Three clearly different.
If stuck: Must cut through gunfire without being harsh.
Criteria: A3.4

### S040.23  Name the gear in three languages   [STD] [T1]
Goal:   Gear and tier words exist in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts, docs/v2/GEAR.md
Change: src/app2/pickcard.ts, test/app2/gear-strings.test.ts
Do:     1. Write the test "strings: gear names and behtar in three languages": nine wearables, four tier words aam, achha, durlabh, khaas, and behtar hai. 2. Add the keys to src/core/data/strings.ts. 3. Use tr in src/app2/pickcard.ts.
Check:  npm run test:one -- "strings: gear names and behtar in three languages"
Expect: 1 pass, 0 fail
If stuck: Jacket, Helmet, Jhola plus level number.

### S040.24  Test player takes better gear   [STD] [T1]
Goal:   The test player takes gear only when it is better than what it wears.
Read:   src/core2/bot2.ts, src/core2/data/gear.ts, src/core2/inventory.ts
Change: src/core2/bot2.ts, test/core2/gear.test.ts
Do:     1. Write the test "bot2: wears better armour and skips worse": bot2 passes vest1 at 20 while wearing vest2; takes vest3; takes pack2. 2. Use betterGear for wear decisions in src/core2/bot2.ts. 3. Skip while under fire.
Check:  npm run test:one -- "bot2: wears better armour and skips worse"
Expect: 1 pass, 0 fail
If stuck: Do not drop loot needed for weight.

### S040.25  Phase gate: Jacket, helmet, jhola: level aur durlabhta   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S040/spec.md, specs/S040/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S040/tasks.md, docs/v2/SCORE.md, specs/S040/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
