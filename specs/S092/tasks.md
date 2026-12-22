# S092 Maharat, dukaan aur roop: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S092.01 [STD] [T1] Set five mastery levels per weapon
- [ ] S092.02 [STD] [T1] Apply handling perks in the rules
- [ ] S092.03 [STD] [T1] Earn and save mastery from every run
- [ ] S092.04 [STD] [T1] Carry perks into runs and replays
- [ ] S092.05 [MAX] [T5] Mark the weapon at mastery
- [ ] S092.06 [STD] [T1] Show mastery progress after every match
- [ ] S092.07 [STD] [T1] Write the shop table
- [ ] S092.08 [STD] [T1] Carry the 26 looks over
- [ ] S092.09 [STD] [T1] Buy with coins only
- [ ] S092.10 [STD] [T1] Pay coins from play
- [ ] S092.11 [STD] [T1] Remove every other way to get coins
- [ ] S092.12 [MAX] [T1] Choose a Kahani loadout within the start kit
- [ ] S092.13 [STD] [T1] Fit unlocked attachments to starting weapons
- [ ] S092.14 [STD] [T1] Keep Akela Sher equal for all
- [ ] S092.15 [MAX] [T5] Draw the loadout step on the brief
- [ ] S092.16 [STD] [T1] Simulate earnings and purchases
- [ ] S092.17 [STD] [T1] Tune prices to one buy per three matches
- [ ] S092.18 [MAX] [T5] Dress the soldier in uniforms
- [ ] S092.19 [MAX] [T5] Add helmet covers, wraps and flags
- [ ] S092.20 [STD] [T1] Prove looks never change the rules
- [ ] S092.21 [MAX] [T5] Show the dressed soldier at home
- [ ] S092.22 [STD] [T1] Lay out the shop screen
- [ ] S092.23 [MAX] [T5] Draw the shop and preview
- [ ] S092.24 [MAX] [T5] Sound a purchase and a mastery level
- [ ] S092.25 [STD] [T2] Phase gate: Maharat, dukaan aur roop

### S092.01  Set five mastery levels per weapon   [STD] [T1]
Goal:   design2/progress.json holds the mastery numbers, and mastery.ts turns points into five levels with perks of at most 10 percent.
Read:   design2/progress.json, design2/weapons.json, src/core2/data/weapons.ts
Change: design2/progress.json, src/app2/mastery.ts, test/app2/mastery.test.ts
Do:     1. Write the test "mastery: five levels per weapon at 20 60 140 280 500 points": 19 gives 0, 20 gives 1, 500 gives 5. 2. Add to progress.json "mastery": thresholds those five; points kill 1, step 10; perks L2 settle 0.95, L3 swap 0.9, L4 reload 0.95, L5 settle 0.9. 3. mastery.ts: levelFor, pointsFor(run) and perksFor(level), all numbers read from the table. 4. Assert points: 3 kills and 1 step with that weapon give 13; khukri takedown and rocket kill count; no perk below 0.9.
Check:  npm run test:one -- "mastery: five levels per weapon"
Expect: 1 pass, 0 fail
If stuck: Weapon ids come from design2/weapons.json: 12 of them.
Criteria: H3.1

### S092.02  Apply handling perks in the rules   [STD] [T1]
Goal:   Perk factors on the soldier shorten settle, swap and reload for that weapon only, and damage, magazine and range stay equal.
Read:   src/core2/fire.ts, src/core2/slots.ts, src/core2/reload.ts, src/core2/damage.ts
Change: src/core2/fire.ts, src/core2/slots.ts, src/core2/reload.ts, test/core2/mastery.test.ts
Do:     1. Write the test "mastery: perk factors change timing only" with factors settle 0.9, swap 0.9, reload 0.95 on the INSAS. 2. Add optional soldier.perks per weapon id in src/core2/types.ts; settle, swap and reload multiply by it. 3. Assert another weapon is unchanged. 4. Assert damage per hit, magazine size, rounds per shot, r_opt and r_max equal with and without factors.
Check:  npm run test:one -- "mastery: perk factors change timing only"
Expect: 1 pass, 0 fail
If stuck: Akela Sher uses the same factors.
Criteria: H3.2, H3.4

### S092.03  Earn and save mastery from every run   [STD] [T1]
Goal:   After a run in any mode, mastery points are added once per weapon, saved, and old saves start empty.
Read:   src/app2/mastery.ts, src/app/save.ts, src/app2/result2.ts
Change: src/app2/mastery.ts, src/app/save.ts, src/app2/result2.ts, test/app2/mastery.test.ts
Do:     1. Write the test "mastery: run points are saved once and old saves start empty", calling finishRun on a finished world. 2. Add save field mastery: weapon id to whole points, default {}, repaired and validated like readMarks. 3. Add payMastery(save, run) using pointsFor and kills by weapon. 4. Call payMastery inside finishRun in result2.ts, which play2 already calls.
Check:  npm run test:one -- "mastery: run points are saved once"
Expect: 1 pass, 0 fail
If stuck: Unknown weapon ids in a save are dropped, not rejected.
Criteria: H3.1

### S092.04  Carry perks into runs and replays   [STD] [T1]
Goal:   A new run gets perk factors from saved mastery, and its replay records them and repeats exactly.
Read:   src/app2/skills.ts, src/app2/mastery.ts, src/core2/scenario.ts, src/core2/replay.ts
Change: src/app2/skills.ts, src/core2/scenario.ts, src/core2/replay.ts, test/app2/mastery.test.ts
Do:     1. Write the test "mastery: a run carries saved perks and its replay repeats". 2. Scenario creation takes optional perks per weapon and puts them on the soldier. 3. Add optional perks to the replay log and rebuild from it; a run at level 0 keeps its old fingerprint2. 4. Add the perk factors from save.mastery to runOptions in skills.ts, which play2 already passes to every new run; the test goes through runOptions.
Check:  npm run test:one -- "mastery: a run carries saved perks"
Expect: 1 pass, 0 fail
If stuck: Factors are fixed at creation; points earned mid-run do not apply.
Criteria: H3.2

### S092.05  Mark the weapon at mastery   [MAX] [T5]
Goal:   A weapon model carries a visible mastery mark: a stripe from level 1 and a gold band at level 5.
Read:   src/app2/mastery.ts, src/render/field2/weapons.ts, src/web/play2.ts
Change: src/render/field2/weapons.ts, src/web/play2.ts
Do:     1. Pass the level into the weapon draw view. 2. Levels 1-4: one to four light stripes on the stock; level 5: a gold band. 3. Register the see-scene mastery-mark in src/web/scenes.ts: INSAS level 5 held, AK level 2 slung.
Check:  SEE: npm run see -- mastery-mark; one gold band on the held rifle and exactly two separate light stripes on the slung one
Expect: all criteria visible
If stuck: Stripes need to be thick enough for the follow camera.
Criteria: H3.2

### S092.06  Show mastery progress after every match   [STD] [T1]
Goal:   The result view lists up to three used weapons with level, points gained and points to the next level.
Read:   src/app2/mastery.ts, src/app2/result2.ts, src/app2/layout.ts
Change: src/app2/result2.ts, src/app2/mastery.ts, test/app2/mastery.test.ts, src/core/data/strings.ts
Do:     1. Write the test "mastery: the result view lists used weapons with progress". 2. masteryRows(before, after): name, level, gained, toNext or "poora" at 5. 3. Add the rows to the result layout for both classes; a level-up line is highlighted. 4. Strings in three languages. 5. finishRun in result2.ts adds these rows to its result lines; the test reads them from finishRun.
Check:  npm run test:one -- "mastery: the result view lists"
Expect: 1 pass, 0 fail
If stuck: Show at most three weapons, most used first.
Criteria: H3.3

### S092.07  Write the shop table   [STD] [T1]
Goal:   design2/shop2.json lists 26 looks, 4 flags, 6 kit items, 4 attachment unlocks and the coin pay numbers, with coin prices only.
Read:   design/shop.json, design2/attachments.json, design2/items.json, tools/validate2.ts
Change: design2/shop2.json, tools/validate2.ts, test/app2/shop.test.ts
Do:     1. Write the test "shop: the table has 26 looks, 4 flags, 6 kit, 4 attachments and pay numbers". 2. Looks: ids and prices of design/shop.json as uniform, wrap, cover; star-locked ones price 0 with rank 10 stars=3, 20=5, 30=7, 45=9, 50=10, 60=12. 3. Flags tiranga 0, lion 400, peak 500, kite 600. Kit: smoke 300, extra patti 300, binoculars 350, AP magazine 400, claymore 450, second-slot SMG 600. 4. Attachments reddot 400, extmag 500, scope4 600, suppressor 700. pay: win 150, loss 40, step 10, akela 40, kill 3, killCap 90, first 200. 5. validate2: ids unique, price whole 0..2000, kit and attachment ids exist in items or attachments.
Check:  npm run test:one -- "shop: the table has 26 looks"
Expect: 1 pass, 0 fail
If stuck: Where a look was star-locked, give price 0 and field rank: 10 stars=3, 20=5, 30=7, 45=9, 50=10, 60=12.
Criteria: H7.2

### S092.08  Carry the 26 looks over   [STD] [T1]
Goal:   A save from the current build keeps every owned and worn look, and the 26 old look ids all exist in the new shop.
Read:   design2/shop2.json, src/app/save.ts, src/app/shop.ts, test/app/save-samples.json
Change: src/app2/shop2.ts, test/app2/shop.test.ts, src/app/save.ts
Do:     1. Write the test "shop: all 26 old looks and ownership carry over". 2. shop2.ts: load the table as a typed union look|kit|attach. 3. Add owned.flags and wearing.flag (default tiranga) with migration; keep uniforms, guns, helmets fields as they are. 4. Assert each id of design/shop.json resolves in shop2.
Check:  npm run test:one -- "shop: all 26 old looks"
Expect: 1 pass, 0 fail
If stuck: A look already owned stays owned even if it now needs a rank.
Criteria: H8.3

### S092.09  Buy with coins only   [STD] [T1]
Goal:   Buying takes coins once, refuses when short, owned or rank-locked, records kit and attachment buys, and reaching a rank grants its free looks.
Read:   src/app2/shop2.ts, src/app/save.ts, design2/shop2.json, design2/progress.json
Change: src/app2/shop2.ts, test/app2/shop.test.ts, src/app/save.ts
Do:     1. Write the test "shop: buying spends coins once and refuses with a reason". 2. Add save field kit: string list of bought kit and attach ids, default empty, with migration. 3. buy(save, id, rank) returns ok, short, owned or locked, using spendCoins. 4. Rank-locked looks use the ranks in shop2.json; price 0 ones are owned on reaching the rank. Assert rank 2 locked, rank 3 owned.
Check:  npm run test:one -- "shop: buying spends coins once"
Expect: 1 pass, 0 fail
If stuck: Price 0 rank looks are granted on reaching the rank.
Criteria: H7.1

### S092.10  Pay coins from play   [STD] [T1]
Goal:   Every finished run adds run coins by the table rule in both modes, separate from the optional-goal coins already paid.
Read:   design2/shop2.json, src/app/economy.ts, src/app2/result2.ts
Change: src/app2/shop2.ts, test/app2/shop.test.ts, src/app2/result2.ts
Do:     1. Write the test "shop: a run pays coins by the one rule": a win 150, a loss with 3 steps 70, Akela 50 kills rank 1 gives 330, each through finishRun. 2. payCoins reads the pay numbers in shop2.json: loss 40 + 10 a step; Akela 40 + 3 a kill capped 90, plus 200 first. 3. Do not add per-goal coins: phase 63 already pays them once; assert payCoins ignores goals. 4. Call payCoins and addCoins inside finishRun; its result lines show the amount.
Check:  npm run test:one -- "shop: a run pays coins"
Expect: 1 pass, 0 fail
If stuck: Do not use the old per-mission coins of src/core data.
Criteria: H7.1

### S092.11  Remove every other way to get coins   [STD] [T1]
Goal:   The Plan 2 home offers no daily coin claim or coin doubling, and the shop table has no money price.
Read:   src/app2/shop2.ts, design2/shop2.json, src/app/home.ts, src/app/economy.ts
Change: test/app2/shop.test.ts, src/app/home.ts
Do:     1. Write the test "shop: coins come only from play and nothing is sold for money". 2. Assert the Plan 2 home actions contain no daily claim and no double-coins entry; remove them. 3. Assert shop2.json has no key named inr, rupee, sku or product. 4. Scan src/app2 and src/platform sources for PaymentRequest or billing; expect none.
Check:  npm run test:one -- "shop: coins come only from play"
Expect: 1 pass, 0 fail
If stuck: Tasks in phase 93 pay coins for play; that is allowed.
Criteria: H7.4

### S092.12  Choose a Kahani loadout within the start kit   [MAX] [T1]
Goal:   A chosen bought kit item is added to a mission start kit within capacity, never removing required items, and the replay records it.
Read:   design2/shop2.json, src/core2/scenario.ts, src/core2/inventory.ts, src/core2/slots.ts
Change: src/app2/shop2.ts, src/core2/scenario.ts, src/core2/replay.ts, test/app2/shop.test.ts
Do:     1. Write the test "shop: a loadout adds one bought item inside capacity". 2. loadoutChoices(save, mission): none plus each bought kit item that fits capacity. 3. Scenario creation accepts the extra item after the start kit; record it as an optional field in the replay log. 4. Mission-required items (C4 and the like) are never replaced; the pick goes in the replay header.
Check:  npm run test:one -- "shop: a loadout adds one bought item"
Expect: 1 pass, 0 fail
If stuck: The SMG needs a free long slot; otherwise it is not offered.
Criteria: H7.2

### S092.13  Fit unlocked attachments to starting weapons   [STD] [T1]
Goal:   A bought attachment can be fitted to a starting weapon it fits, and never to one it does not.
Read:   src/app2/shop2.ts, src/core2/attach.ts, design2/attachments.json, src/core2/scenario.ts
Change: src/app2/shop2.ts, src/core2/scenario.ts, src/core2/replay.ts, test/app2/shop.test.ts
Do:     1. Write the test "shop: unlocked attachments fit only their slots". 2. fitChoices(save, weapon) lists bought attachments whose fits list holds the weapon. 3. Apply through the attach rules at scenario creation; one per slot. 4. Store the pick in the replay header.
Check:  npm run test:one -- "shop: unlocked attachments fit only"
Expect: 1 pass, 0 fail
If stuck: Do not copy attachment numbers; call the attach rules.
Criteria: H7.2

### S092.14  Keep Akela Sher equal for all   [STD] [T1]
Goal:   Akela Sher always starts with the khukri and one patti, whatever was bought or picked.
Read:   src/app2/shop2.ts, src/core2/royale/landing.ts, src/core2/scenario.ts, design2/shop2.json
Change: test/app2/shop.test.ts
Do:     1. Write the test "shop: Akela Sher starts with khukri and one patti despite purchases". 2. Use a save owning every kit item and attachment. 3. Create a royale world with those picks: exactly khukri and one patti. The same save on chowki7 does get the kit item. 4. Assert loadout picks are refused for royale.
Check:  npm run test:one -- "shop: Akela Sher starts with khukri"
Expect: 1 pass, 0 fail
If stuck: Mastery perks and skills still apply; bought gear never.
Criteria: H7.2

### S092.15  Draw the loadout step on the brief   [MAX] [T5]
Goal:   The brief shows the start kit, extra items and attachments, and a tapped bought item is in the pack when the mission starts.
Read:   src/app2/shop2.ts, src/app2/brief2.ts, src/app2/skills.ts, src/web/play2.ts
Change: src/app2/brief2.ts, src/app2/skills.ts, src/web/play2.ts
Do:     1. Add a loadout panel under the start kit: extra item row and per-weapon attachment row; layout for landscape and square. 2. Only bought items show; none bought reads "Dukaan se saamaan lo"; strings in three languages. 3. runOptions(save, picks) carries the picks; play2 passes the brief's tapped picks to it at mission start. 4. Register the watch scenario loadout-run in src/web/scenes.ts: three bought items on operation 3, tap one, start through play2.
Check:  WATCH: npm run watch -- loadout-run 20; start kit list and three extra items; the tapped one is highlighted; start button fully visible; the mission HUD pack then lists that item
Expect: all criteria visible
If stuck: Keep the start button reachable without scrolling.

### S092.16  Simulate earnings and purchases   [STD] [T1]
Goal:   A pure simulation buys the cheapest unowned item of 300 or more over 30 matches, and the tool prints purchases from bot results.
Read:   src/app2/shop2.ts, design2/shop2.json, tools/play2.ts
Change: tools/econ-sim.ts, test/app2/shop.test.ts
Do:     1. Write the test "shop: the simulator buys cheapest items of 300 or more" with fixed results: 30 wins buy more than 30 losses. 2. econ-sim.ts exports simulate(results, table) using payCoins plus goal coins of 80 once per mission. 3. Its command takes 10 chowki7 runs of play2 for win rate and goals. 4. Print coins earned, purchases, matches per purchase.
Check:  npm run test:one -- "shop: the simulator buys cheapest"
Expect: 1 pass, 0 fail
If stuck: Export the pure simulate function so the test needs no bot run.
Criteria: H7.3

### S092.17  Tune prices to one buy per three matches   [STD] [T1]
Goal:   At the measured earning rate 30 matches buy between 9 and 13 meaningful items.
Read:   tools/econ-sim.ts, design2/shop2.json, src/app2/shop2.ts
Change: design2/shop2.json, test/app2/shop.test.ts
Do:     1. Write the test "shop: thirty matches buy 9 to 13 items". 2. Use the measured win rate and goals as fixed inputs in the test, noted in a comment with the command. 3. Run node tools/econ-sim.ts; change prices only, not pay rule, until in band. 4. shop2.json prices are tunable in this pocket only; where the S092.7 test in test/app2/shop.test.ts states a price, update it with the table.
Check:  npm run test:one -- "shop: thirty matches buy 9 to 13"
Expect: 1 pass, 0 fail
If stuck: Change new item prices only; the 26 old looks keep their prices.
Criteria: H7.3

### S092.18  Dress the soldier in uniforms   [MAX] [T5]
Goal:   All 12 uniforms show on the 3D soldier with their two colours.
Read:   design2/shop2.json, design/shop.json, src/render/field2/soldier.ts, src/web/play2.ts
Change: src/render/field2/soldier.ts, src/web/play2.ts
Do:     1. Draw view takes the worn uniform body and dark colours. 2. Apply to jacket, trousers and pack straps; skin and boots unchanged. 3. Register the see-scene uniforms in src/web/scenes.ts: twelve soldiers in a row, in shop list order.
Check:  SEE: npm run see -- uniforms --size 2400x1080; twelve soldiers in a row, no two with the same pair of colours, order as the shop table
Expect: all criteria visible
If stuck: Enemies must stay distinguishable: keep their silhouettes and colours.
Criteria: H8.1

### S092.19  Add helmet covers, wraps and flags   [MAX] [T5]
Goal:   Eight soldiers together show all six helmet covers, all eight weapon wraps and all four flags.
Read:   design2/shop2.json, src/render/field2/soldier.ts, src/render/field2/weapons.ts, docs/v2/IZZAT2.md
Change: src/render/field2/soldier.ts, src/render/field2/weapons.ts, src/web/play2.ts
Do:     1. Helmet covers: plain, net, snow, goggles, stripe, gold. 2. Wraps colour the gun body; flags are a small shoulder patch: Tiranga whole and upright, lion, peak, kite. 3. Register the see-scene looks in src/web/scenes.ts: eight soldiers, wraps one each, covers and flags cycling.
Check:  SEE: npm run see -- looks --size 2400x1080; eight soldiers: eight gun colours, six different helmets, four different shoulder patches, Tiranga upright
Expect: all criteria visible
If stuck: The Tiranga patch is above any other patch and never on legs.
Criteria: H8.1

### S092.20  Prove looks never change the rules   [STD] [T1]
Goal:   Wearing any look leaves hit size, detection and damage identical, and the snow cloak counts as gear, not a look.
Read:   src/app2/shop2.ts, src/core2/ai/senses.ts, src/core2/scenario.ts, design2/shop2.json
Change: test/app2/shop.test.ts
Do:     1. Write the test "shop: looks change no hit box or detection". 2. Assert world creation takes no look input: two saves with different looks give equal fingerprint2. 3. Assert shop2 has no id "cloak"; prove the check works: carrying the cloak on snow does change detection range.
Check:  npm run test:one -- "shop: looks change no hit box"
Expect: 1 pass, 0 fail
If stuck: Looks must stay outside src/core2 entirely.
Criteria: H8.2

### S092.21  Show the dressed soldier at home   [MAX] [T5]
Goal:   The home screen soldier wears the chosen uniform, helmet cover, wrap and flag.
Read:   src/app/home.ts, src/render/field2/soldier.ts, src/app2/shop2.ts, src/web/play2.ts
Change: src/app/home.ts, src/web/play2.ts
Do:     1. Feed the worn set to the home portrait, using the same soldier model as play. 2. Refresh the portrait when a look changes. 3. Register the see-scene home-dressed in src/web/scenes.ts: snow uniform, gold wrap, kite flag.
Check:  SEE: npm run see -- home-dressed; white uniform, gold gun and kite patch on the home soldier
Expect: all criteria visible
If stuck: If the home portrait is drawn by the old 2D code, replace it with the model.
Criteria: H8.4

### S092.22  Lay out the shop screen   [STD] [T1]
Goal:   The shop has tabs for uniforms, covers, wraps, flags and Kahani gear, each item showing price, lock or worn.
Read:   src/app2/shop2.ts, src/app2/layout.ts, design2/shop2.json
Change: src/app2/shop2.ts, test/app2/shop.test.ts, src/core/data/strings.ts
Do:     1. Write the test "shop: every item has a card state in both layouts". 2. shopView(save, tab): cards with state buy, short, locked(rank), owned, worn. shopTap(save, id) previews, then buys or wears; the test taps through it. 3. Pure layout for landscape and square with the soldier preview on the left. 4. Names and tab labels in three languages; gear tab says "Sirf Kahani".
Check:  npm run test:one -- "shop: every item has a card state"
Expect: 1 pass, 0 fail
If stuck: Square layout keeps the crease band free.
Criteria: H8.1

### S092.23  Draw the shop and preview   [MAX] [T5]
Goal:   On the shop screen two taps on an affordable card take its coins once and mark it worn, beside locked cards and a soldier preview.
Read:   src/app2/shop2.ts, src/web/play2.ts, src/app/home.ts
Change: src/app2/shop2.ts, src/web/play2.ts, src/app/home.ts
Do:     1. Draw tabs and cards; each tap calls shopTap, which previews first and buys or wears on the second. 2. Point the Plan 2 home shop button here. 3. Register the watch scenario shop-buy in src/web/scenes.ts: 900 coins, rank 2, two taps on one 300 uniform through the screen.
Check:  WATCH: npm run watch -- shop-buy 12; a preview soldier and four priced cards; after two taps coins read 600 and that card shows worn; one locked card shows a rank number
Expect: all criteria visible
If stuck: Buying needs a confirm tap so coins are not lost by mistake.
Criteria: H8.1

### S092.24  Sound a purchase and a mastery level   [MAX] [T5]
Goal:   Buying, wearing and reaching a mastery level each have their own short sound.
Read:   src/app2/shop2.ts, src/app2/mastery.ts, src/audio/sfx.ts, src/web/play2.ts
Change: src/audio/sfx.ts, src/web/play2.ts
Do:     1. Add three synth cues: buy (two coins), wear (cloth), mastery (rising three notes). 2. Play them from shop actions and the result screen; respect the sound setting. 3. Register the hear-cue shop-set in src/web/cues.ts: buy, wear, mastery with 0.5 s gaps.
Check:  HEAR: npm run hear -- shop-set; three separate sounds in order: two metal clinks, one soft rustle, three rising notes; no clipping
Expect: three distinct sounds
If stuck: Keep each under 0.8 s.
Criteria: H3.3

### S092.25  Phase gate: Maharat, dukaan aur roop   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S092/spec.md, specs/S092/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S092/tasks.md, docs/v2/SCORE.md, specs/S092/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
