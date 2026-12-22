# S045 Peti, durlabhta aur loot ki taalika: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S045.01 [STD] [T1] Write the loot tables as data
- [ ] S045.02 [STD] [T1] Khaas only in airdrop, boss, secret
- [ ] S045.03 [MAX] [T1] Roll loot by rarity and seed
- [ ] S045.04 [STD] [T1] Place five container kinds in scenarios
- [ ] S045.05 [MAX] [T1] Open by holding 0.6 to 1.5 seconds
- [ ] S045.06 [MAX] [T1] Opening makes noise foes hear
- [ ] S045.07 [MAX] [T1] Take one or all from a container
- [ ] S045.08 [STD] [T1] Opened containers stay empty
- [ ] S045.09 [MAX] [T1] Enemies drop weapon and ammo
- [ ] S045.10 [STD] [T1] Special enemies drop their own items
- [ ] S045.11 [STD] [T1] Bodies are loot points, capped at 40
- [ ] S045.12 [STD] [T1] Kahani fixes keys, re-rolls side loot
- [ ] S045.13 [MAX] [T1] Say which item is better
- [ ] S045.14 [STD] [T1] Loot yard scenario with all containers
- [ ] S045.15 [MAX] [T1] Loot sim counts rounds needed and had
- [ ] S045.16 [STD] [T1] Judge any map by name with loot-sim
- [ ] S045.17 [MAX] [T5] Draw five containers, closed and open
- [ ] S045.18 [MAX] [T1] Lay out the loot card
- [ ] S045.19 [MAX] [T1] Draw and tap the loot card
- [ ] S045.20 [MAX] [T5] Show the better arrow and hold ring
- [ ] S045.21 [MAX] [T5] Sounds for opening and taking
- [ ] S045.22 [STD] [T1] Card words in three languages
- [ ] S045.23 [MAX] [T5] Body search looks and feels right
- [ ] S045.24 [STD] [T1] Tiers pay and 40 ids appear in play
- [ ] S045.25 [STD] [T2] Phase gate: Peti, durlabhta aur loot ki taalika

### S045.01  Write the loot tables as data   [STD] [T1]
Goal:   design2/loot.json and src/core2/data/loot.ts hold equal tables for five containers and four place tiers, naming at least 40 distinct ids known to the item table.
Read:   design2/loot.json, design2/items.json, src/core2/items.ts, docs/v2/ROYALE.md
Change: design2/loot.json, src/core2/data/loot.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: tables name 40 known ids and no khaas": data/loot.ts equals loot.json; every id is in items.json; distinct at least 40. 2. Add tables: crate (ammo, throwables, gear, attachments), locker (gear, attachments, health), ammo_box (ammo), medical_bag (bandage, firstaid, chai, painkiller, heatpack), weapon_rack (weapons). 3. Group each table by rarity with count ranges. Never list sniper, rocket, vest3, helmet3, medkit, designator, flaregun, .338 ammo, att_scope8, adrenaline.
Check:  npm run test:one -- "loot: tables name 40"
Expect: 1 pass, 0 fail
If stuck: Keep the existing keys containers, rarity_by_place, tiers and airdrop.
Criteria: A1.2

### S045.02  Khaas only in airdrop, boss, secret   [STD] [T1]
Goal:   Khaas ids appear only in the airdrop, boss and secret tables, and all eleven appear in at least one of them.
Read:   design2/loot.json, src/core2/data/loot.ts, docs/v2/ROYALE.md
Change: design2/loot.json, src/core2/data/loot.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: khaas ids appear only in three tables": scan every table; only airdrop, boss, secret hold the eleven khaas ids. 2. Add boss and secret tables; keep airdrop as one khaas weapon or gear, vest3 or helmet3, and 2 medkits. 3. Test that all eleven ids are reachable from at least one of the three.
Check:  npm run test:one -- "loot: khaas ids appear"
Expect: 1 pass, 0 fail
If stuck: medkit and vest3 have tier durlabh in items.json; they still count as khaas-only.
Criteria: A3.3

### S045.03  Roll loot by rarity and seed   [MAX] [T1]
Goal:   10,000 rolls per place tier give durlabh shares near 5, 13, 22 and 32 percent, and the same seed repeats the same items.
Read:   src/core2/data/loot.ts, src/core/rng.ts, docs/v2/ROYALE.md
Change: src/core2/loot.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: 10000 rolls show rarity rising by tier": shares within 2 points of 70/25/5, 55/32/13, 40/38/22, 28/40/32. 2. In src/core2/loot.ts add rollLoot(rng, container, placeTier) over src/core2/data/loot.ts: pick rarity by tier weights, then id and count. 3. If a table lacks a rarity, use the next lower one it has. Use only src/core/rng.ts.
Check:  npm run test:one -- "loot: 10000 rolls"
Expect: 1 pass, 0 fail
If stuck: Run the share test on the crate table, which has all three rarities.
Criteria: A3.2

### S045.04  Place five container kinds in scenarios   [STD] [T1]
Goal:   A scenario places containers of five kinds with a place tier, and createWorld2 fills each with its kind's number of rolls.
Read:   src/core2/data/loot.ts, src/core2/scenario.ts, src/core2/world.ts
Change: src/core2/containers.ts, src/core2/scenario.ts, src/core2/world.ts, test/core2/containers.test.ts
Do:     1. Write the test "containers: five kinds are filled by their roll counts": crate 3, locker 3, ammo_box 2, medical_bag 2, weapon_rack 1. 2. In src/core2/containers.ts add Container {id, kind, at, tier, state closed or open, items}. 3. Fill at world creation from the world seed; a scenario may list fixed items that replace the roll.
Check:  npm run test:one -- "containers: five kinds"
Expect: 1 pass, 0 fail
If stuck: Each container needs its own rng stream from seed plus id, so adding one does not reshuffle others.
Criteria: A2.1

### S045.05  Open by holding 0.6 to 1.5 seconds   [MAX] [T1]
Goal:   Holding the open input within 1.5 m opens each container kind in exactly its hold time, and letting go earlier cancels.
Read:   src/core2/containers.ts, src/core2/step.ts, src/core2/types.ts
Change: src/core2/containers.ts, src/core2/step.ts, src/core2/types.ts, test/core2/containers.test.ts
Do:     1. Write the test "containers: each kind opens after its hold time": crate 30 ticks, locker 45, ammo_box 18, medical_bag 24, weapon_rack 18; 1.6 m away never. 2. Add openContainer input held each tick; progress resets on release, movement, roll or a hit. 3. Emit containerOpened {id, at, kind}.
Check:  npm run test:one -- "containers: each kind opens"
Expect: 1 pass, 0 fail
If stuck: The world steps 30 times a second.
Criteria: A2.1

### S045.06  Opening makes noise foes hear   [MAX] [T1]
Goal:   Opening a container emits its kind's noise radius, so a foe inside it remembers the spot and a foe outside does not.
Read:   src/core2/noise.ts, src/core2/ai/senses.ts, src/core2/containers.ts, src/core2/data/loot.ts
Change: src/core2/containers.ts, src/core2/noise.ts, test/core2/containers.test.ts
Do:     1. Write the test "containers: a locker is heard at 14 m, not 16": also radii crate 10, locker 15, ammo_box 8, medical_bag 8, weapon_rack 8. 2. Emit one noise at the container when the hold completes. 3. Foes get the heard-at point, never the soldier's position.
Check:  npm run test:one -- "containers: a locker is heard"
Expect: 1 pass, 0 fail
If stuck: Cancelled holds make no noise.
Criteria: A2.2

### S045.07  Take one or all from a container   [MAX] [T1]
Goal:   An open container offers its items as a list; taking one moves only that item, and take-all moves every item that fits.
Read:   src/core2/containers.ts, src/core2/inventory.ts, src/core2/items.ts
Change: src/core2/containers.ts, src/core2/inventory.ts, src/core2/step.ts, test/core2/containers.test.ts
Do:     1. Write the test "containers: take one, then take all that fits": pack nearly full: take all leaves the heavy item inside. 2. Add inputs takeFrom {source, index} and takeAll {source}; source is a container or body id. 3. Use the pick-up rules of phase 8 for weight, ammo limits and weapon swap.
Check:  npm run test:one -- "containers: take one"
Expect: 1 pass, 0 fail
If stuck: Source is a union from the start so bodies reuse it.
Criteria: A2.3

### S045.08  Opened containers stay empty   [STD] [T1]
Goal:   An opened container remains open, keeps only what was not taken, and never refills during the match.
Read:   src/core2/containers.ts, src/core2/fingerprint.ts
Change: src/core2/containers.ts, src/core2/fingerprint.ts, test/core2/containers.test.ts
Do:     1. Write the test "containers: an emptied crate stays open and empty": take all, walk 100 m away, run 10 minutes, return; still open, no items. 2. Never re-roll an open container; include state and items in fingerprint2. 3. Reopening is instant and silent.
Check:  npm run test:one -- "containers: an emptied crate"
Expect: 1 pass, 0 fail
If stuck: Items put back by a swap stay in that container.
Criteria: A2.4

### S045.09  Enemies drop weapon and ammo   [MAX] [T1]
Goal:   A dead foe leaves his gun holding 35 percent of a magazine, rounded down, and 3 loose rounds of its calibre beside it: 13 in all for an AK.
Read:   design2/economy.json, src/core2/bodies.ts, src/core2/data/weapons.ts, src/core2/data/loot.ts
Change: src/core2/loot.ts, src/core2/bodies.ts, src/core2/data/loot.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: a dead AK man drops 10 rounds plus 3": AK holding 10 and 3 loose 7.62; pistol 4 plus 3; SMG 11 plus 3; a pehredar also a bandage. 2. Put share 0.35, reserve 3 (design2/economy.json) and the pehredar bandage in src/core2/data/loot.ts. 3. Fill the body contents on death: the gun with floor(share x magazine) rounds, then the loose rounds beside it.
Check:  npm run test:one -- "loot: a dead AK man"
Expect: 1 pass, 0 fail
If stuck: Worn and carried items (dhaal, radio, scope, jacket) come in the next pocket, on top of this.
Criteria: A8.1

### S045.10  Special enemies drop their own items   [STD] [T1]
Goal:   Worn and carried items drop on top of the gun and rounds: a Dhaal wala leaves pistol with 4, 3 loose 9 mm and his dhaal.
Read:   design2/enemies.json, design2/items.json, src/core2/data/items.ts, src/core2/loot.ts
Change: src/core2/loot.ts, src/core2/data/items.ts, src/core2/data/loot.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: radio man, nishanchi, shield man, bhaari drop by the enemy table": dhaalwala pistol 4, 3 loose, dhaal; radio; dmr plus att_scope4; lmg plus vest2. 2. List each kind's extra items in src/core2/data/loot.ts as design2/enemies.json names them: radio, scope, dhaal, jacket 2. 3. Assert the radio row in src/core2/data/items.ts matches design2/items.json (intel, weight 2, durlabh, stack 1); add the row if missing. 4. The Nishanchi never leaves a .338 rifle and the Bhaari never jacket 3. Do not edit design2/items.json.
Check:  npm run test:one -- "loot: radio man, nishanchi"
Expect: 1 pass, 0 fail
If stuck: Khaas comes only from airdrop, boss and secret tables, never from a fallen foe.
Criteria: A8.2

### S045.11  Bodies are loot points, capped at 40   [STD] [T1]
Goal:   A body is looted with the same open and take inputs as a container, and at most 40 bodies hold loot at once.
Read:   src/core2/bodies.ts, src/core2/containers.ts
Change: src/core2/bodies.ts, src/core2/containers.ts, test/core2/containers.test.ts
Do:     1. Write the test "containers: a body loots like a crate, 40 at most": open in 0.6 s, take one; kill 41 foes; the oldest loses its loot. 2. Accept a body id as source: hold 0.6 s, noise 8, same take inputs. 3. Over the cap, clear the oldest body's contents; the body itself stays for sight and dragging.
Check:  npm run test:one -- "containers: a body loots"
Expect: 1 pass, 0 fail
If stuck: A carried body cannot be searched.
Criteria: A8.3, A8.4

### S045.12  Kahani fixes keys, re-rolls side loot   [STD] [T1]
Goal:   Two attempts with different seeds keep every key item in the same place while side containers differ.
Read:   src/core2/scenario.ts, src/core2/containers.ts, src/core2/loot.ts
Change: src/core2/containers.ts, src/core2/scenario.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: key items stay, side loot changes per attempt": ten seeds; fixed locker identical; at least 8 side results differ. 2. Allow fixed items and a key flag on a scenario container; fixed contents ignore the seed. 3. Same seed must give identical contents.
Check:  npm run test:one -- "loot: key items stay"
Expect: 1 pass, 0 fail
If stuck: The caller passes the attempt seed as the world seed; do not add a second seed.
Criteria: A9.2

### S045.13  Say which item is better   [MAX] [T1]
Goal:   A pure rule says a ground item is better when it is higher armour, a faster-killing weapon at its band, or a fitting attachment.
Read:   src/core2/data/weapons.ts, src/core2/aim.ts, src/core2/items.ts, src/core2/data/loot.ts
Change: src/core2/loot.ts, src/core2/data/loot.ts, test/core2/loot.test.ts
Do:     1. Write the test "loot: better means armour, kill time or fitting part": vest2 over vest1; AK over pistol; reddot on bare INSAS; not on pistol. 2. Add isBetter(world, item): armour level above worn; attachment fits a carried weapon with that slot empty. 3. Weapon better if settle + (ceil(100/dmg)/hit chance - 1)/(burst n/((n-1)x60/rpm + pause)) beats both carried. Hit chance from aim.ts at the band.
Check:  npm run test:one -- "loot: better means"
Expect: 1 pass, 0 fail
If stuck: Bands in data/loot.ts: pistol 10, smg 15, shotgun 6, ak 35, insas 45, carbine 35, lmg 50, dmr 90, sniper 160 m.
Criteria: A10.3

### S045.14  Loot yard scenario with all containers   [STD] [T1]
Goal:   A scenario with all five containers, two tiers and three guards runs under the test player and opens every container.
Read:   src/core2/containers.ts, src/core2/bot2.ts, src/core2/scenario.ts
Change: src/core2/scenarios/lootyard.ts, src/core2/bot2.ts, test/core2/containers.test.ts
Do:     1. Write the test "containers: the bot opens all five in the loot yard": within 90 s all five open, vest1 is replaced by the vest2 inside. 2. Add lootyard: crate, locker, ammo_box, medical_bag, weapon_rack, tiers 1 and 3, a fixed vest2 in the locker, three guards; register lootyard in src/core2/scenarios/index.ts. 3. Teach bot2 to walk to the nearest closed container, hold open and take what isBetter says, plus ammo and patti.
Check:  npm run test:one -- "containers: the bot opens"
Expect: 1 pass, 0 fail
If stuck: If guards kill the bot, move their posts farther than 15 m from containers.

### S045.15  Loot sim counts rounds needed and had   [MAX] [T1]
Goal:   lootSim returns for any scenario the rounds its foes cost, the rounds obtainable and the starting-calibre rounds.
Read:   docs/v2/ECONOMY.md, src/core2/scenario.ts, src/core2/data/weapons.ts, src/core2/scenarios/chowki7.ts
Change: tools/loot-sim.ts, test/core2/lootsim.test.ts
Do:     1. Write the test "lootsim: the Pehli Raat roster needs 157 rounds": 4 pehredar, 8 bandookchi, 3 dhaava, 60 INSAS start, no containers: need 157, have 234, own 60. 2. need = per foe 0.75 x 1.25 x effective hp / (27 x 0.383); effective hp = hp + min(durability, hp x a/(1-a)); vests 0.3/120, 0.4/170. 3. have = start kit + ground and fixed ammo + mean container ammo over 100 seeds + per foe floor(0.35 x magazine)+3; a Nishanchi counts as DMR. 4. own = all obtainable rounds of the starting long gun calibre. Count reinforcement squads too. Export lootSim(scenario); read the start kit as chowki7.ts sets it.
Check:  npm run test:one -- "lootsim: the Pehli Raat"
Expect: 1 pass, 0 fail
If stuck: Drops per foe: pistol 7, AK 13, SMG 14 rounds.

### S045.16  Judge any map by name with loot-sim   [STD] [T1]
Goal:   node tools/loot-sim.ts with scenario names prints `loot-sim name: ratio X own Y` each and exits 1 outside the band.
Read:   tools/loot-sim.ts, src/core2/scenario.ts, src/core2/scenarios/chowki7.ts
Change: tools/loot-sim.ts, src/core2/scenarios/index.ts, src/core2/scenario.ts, test/core2/lootsim.test.ts
Do:     1. Write the test "lootsim: starved and flooded maps fail": through main: no-ammo fixture exits 1, 2000-round fixture exits 1, fair fixture 0, unknown name 1. 2. main(names) calls SCENARIOS[name]() from src/core2/scenarios/index.ts and prints one line, ratio = have/need and own = own/need, two decimals. 3. Pass: ratio 1.6 to 3.0 and own under 1.3. Add optional supply to Scenario2; when true the floor is 1.4. 4. Run node tools/loot-sim.ts chowki7 and write its line into evidence.md; change no band.
Check:  npm run test:one -- "lootsim: starved and flooded"
Expect: 1 pass, 0 fail
If stuck: Zero foes must exit 1 as "no foes", never pass.

### S045.17  Draw five containers, closed and open   [MAX] [T5]
Goal:   Crate, locker, ammo box, medical bag and weapon rack are each recognisable closed, and visibly open and empty afterwards.
Read:   src/render/field2/items.ts, src/render/valley/object-geometry.ts, src/render/field2/world.ts
Change: src/render/field2/items.ts, src/render/field2/world.ts, src/core2/scenarios/lootyard.ts
Do:     1. Build five low-poly models with part and block from src/render/valley/object-geometry.ts, one merged mesh each. 2. Open state: lid back, door ajar, flap folded, rack bare; the inside dark and empty once taken. 3. Register the see-scene lootyard in src/web/scenes.ts. A closed and an open one of each kind, ten in all.
Check:  SEE: npm run see -- lootyard --size 2400x1080; ten containers; each of five kinds appears once closed and once with lid or door visibly open and nothing inside
Expect: ten containers, five open
If stuck: The medical bag needs a plain green cross-free marking: use a white patch.
Criteria: A2.4

### S045.18  Lay out the loot card   [MAX] [T1]
Goal:   A pure layout turns an open container into cards with name, count, tier shape and better mark, plus one Sab lo button.
Read:   src/app2/layout.ts, design2/screens.json, docs/v2/SCREENS.md
Change: src/app2/lootcard.ts, test/app2/lootcard.test.ts
Do:     1. Write the test "lootcard: one card per item and one take-all": 5 items give 5 cards of at least 64 px, no overlap at 640x320 and open Fold. 2. In src/app2/lootcard.ts add lootCards(view, layout) returning boxes, texts, shapes: round, square, diamond, star. 3. Place cards in the thumb side; keep the screen centre free.
Check:  npm run test:one -- "lootcard: one card per item"
Expect: 1 pass, 0 fail
If stuck: More than 6 items: two columns, never scrolling.
Criteria: A2.3

### S045.19  Draw and tap the loot card   [MAX] [T1]
Goal:   Tapping a card sends takeFrom for that item, Sab lo sends takeAll, and containers and bodies show the same card.
Read:   src/app2/lootcard.ts, src/app2/controls2.ts, src/render/hud2.ts
Change: src/app2/controls2.ts, src/render/hud2.ts, src/app2/lootcard.ts, test/app2/lootcard.test.ts
Do:     1. Write the test "lootcard: taps send take inputs for crate and body": tap card 2 gives takeFrom index 1; Sab lo gives takeAll. 2. Show the card while an opened source is within 1.5 m; hide on walking away. 3. Draw cards in src/render/hud2.ts using lootCards.
Check:  npm run test:one -- "lootcard: taps send"
Expect: 1 pass, 0 fail
If stuck: The card must not swallow the movement stick.
Criteria: A2.3, A8.3

### S045.20  Show the better arrow and hold ring   [MAX] [T5]
Goal:   Better ground items carry an upward arrow, and holding to open shows a ring that fills in the hold time.
Read:   src/render/field2/items.ts, src/render/hud2.ts, src/core2/loot.ts
Change: src/render/field2/items.ts, src/render/hud2.ts, src/core2/scenarios/lootyard.ts
Do:     1. Draw a small bobbing arrow above items where isBetter is true. 2. Draw a ring round the open button filling over the container's hold time. 3. Register the watch-scenario loot-locker in src/web/scenes.ts. Soldier in jacket 1 opens a locker, takes all, walks past a jacket 2 and a bandage on the ground.
Check:  WATCH: npm run watch -- loot-locker 20; ring fills in about 1.5 s, locker door opens, cards appear, one arrow floats over jacket 2 and none over the bandage
Expect: ring, cards, arrow
If stuck: Arrow must vanish once the item is taken or bettered.
Criteria: A10.3, A2.1

### S045.21  Sounds for opening and taking   [MAX] [T5]
Goal:   Crate, locker, ammo box, medical bag, weapon rack and item take exist as six distinct synthesised cues.
Read:   src/web/mixer.ts, src/web/play2.ts, src/audio/sfx.ts, tools/hear.ts
Change: src/audio/loot.ts, src/web/play2.ts, src/web/cues.ts
Do:     1. In src/audio/loot.ts add synthesised cues: wood crate, metal locker, ammo tin, bag zip, rack clack, take tick. 2. Play them from containerOpened and take events. 3. Register the hear-cue loot in src/web/cues.ts playing all six, 1 s apart. 4. Export one function from src/audio/loot.ts mapping game events to cue names; play2 and the hear-cue loot both go through it. 5. The hear-cue loot feeds it scripted events in the order heard, never calling a recipe directly.
Check:  HEAR: npm run hear -- loot; six distinct sounds in order: wood creak, metal clang, tin lid, zip, rifle clack, short tick
Expect: six distinct sounds
If stuck: No audio files.
Criteria: A2.2

### S045.22  Card words in three languages   [STD] [T1]
Goal:   Container names, Kholo, Sab lo, Behtar hai and the pack-full reason exist in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts, src/app2/lootcard.ts
Change: src/app2/lootcard.ts, test/app2/lootcard.test.ts
Do:     1. Write the test "lootcard: every label has three language rows": five container names, Kholo, Sab lo, Behtar hai, Jhola bhara hai, Khaali. 2. Add the rows to src/core/data/strings.ts and use their ids in lootcard.ts. 3. Test English text also fits the card width.
Check:  npm run test:one -- "lootcard: every label"
Expect: 1 pass, 0 fail
If stuck: Item names added by phase 8 are reused, not duplicated.

### S045.23  Body search looks and feels right   [MAX] [T5]
Goal:   Searching a body shows the soldier kneeling over it and then the same loot card with the foe's weapon and ammo.
Read:   src/render/field2/soldier.ts, src/render/field2/foes.ts, src/app2/lootcard.ts
Change: src/render/field2/soldier.ts, src/render/field2/foes.ts, src/core2/scenarios/lootyard.ts
Do:     1. Add a kneel-and-search pose for the 0.6 s hold. 2. Mark unsearched bodies with a faint glint; remove it when searched. 3. Register the watch-scenario loot-body in src/web/scenes.ts. Shoot an AK guard, walk up, search, take all.
Check:  WATCH: npm run watch -- loot-body 15; soldier kneels at the body, cards show AK and 7.62, the glint on the body is gone after taking
Expect: kneel, cards, glint
If stuck: Glint only within 15 m to avoid screen noise.
Criteria: A8.3

### S045.24  Tiers pay and 40 ids appear in play   [STD] [T1]
Goal:   Over 500 seeds tier 3 crates give at least twice the durlabh of tier 1, and at least 40 distinct ids are produced.
Read:   src/core2/scenarios/lootyard.ts, src/core2/loot.ts, src/core2/data/loot.ts, design2/loot.json
Change: src/core2/data/loot.ts, design2/loot.json, test/core2/loot.test.ts
Do:     1. Write the test "loot: tier 3 pays double and 40 ids appear": crates at tiers 1 to 4 and all five kinds in a test world, plus the drops of all foe kinds. 2. Assert durlabh from tier 3 crates is at least twice tier 1, and distinct produced ids at least 40. 3. If short, widen tables with existing ids, never khaas, keeping data/loot.ts and loot.json equal.
Check:  npm run test:one -- "loot: tier 3 pays double"
Expect: 1 pass, 0 fail
If stuck: Expected durlabh shares are 22 and 5 percent.
Criteria: A3.2, A1.2

### S045.25  Phase gate: Peti, durlabhta aur loot ki taalika   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S045/spec.md, specs/S045/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S045/tasks.md, docs/v2/SCORE.md, specs/S045/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
