Converged 2026-12-22

# P030 Coins and run stats: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P030.01 [SOL] [T1] Pay coins for a win by stars
- [x] P030.02 [SOL] [T1] Pay one coin per ten kills
- [x] P030.03 [SOL] [T1] Pay a fifth for a loss
- [x] P030.04 [SOL] [T1] Combine into coinsForRun
- [x] P030.05 [SOL] [T1] Keep coins from going negative
- [x] P030.06 [SOL] [T1] Pay only new stars
- [x] P030.07 [SOL] [T1] Pay for an Endless run
- [x] P030.08 [SOL] [T1] Test the win table for twenty missions
- [x] P030.09 [SOL] [T1] Test the loss table for twenty missions
- [x] P030.10 [ASTRA] [T1] Add damage per weapon to stats (repaired)
- [x] P030.11 [ASTRA] [T1] Count rifle and LMG damage (repaired)
- [x] P030.12 [ASTRA] [T1] Count blast, rail and blade damage (repaired)
- [x] P030.13 [ASTRA] [T1] Leave helpers and air strikes out (repaired)
- [x] P030.14 [ASTRA] [T3] Prove the golden file is unchanged (repaired)
- [x] P030.15 [SOL] [T1] List the top weapons for results
- [x] P030.16 [SOL] [T5] Show weapon damage on the result (repaired)
- [x] P030.17 [SOL] [T1] Settle one run into the save
- [x] P030.18 [SOL] [T1] Pay mission bonus coins once
- [x] P030.19 [SOL] [T1] Keep lifetime totals in the save
- [x] P030.20 [SOL] [T1] Pay coins at the end of a mission (repaired)
- [x] P030.26 [SOL] [T1] Follow the paid save through teaching and objectives
- [x] P030.21 [SOL] [T1] Double coins only once
- [x] P030.22 [SOL] [T5] Connect the double coins button (repaired)
- [x] P030.23 [SOL] [T1] Format large numbers with commas
- [x] P030.27 [SOL] [T1] Use the same coin grouping in the home bar
- [x] P030.24 [SOL] [T5] Use the number format on screens (repaired)
- [x] P030.28 [SOL] [T1] Show the kill-only payout and top damage in Endless
- [x] P030.29 [SOL] [T1] Match reported earnings to credited amounts near the wallet limit
- [x] P030.30 [SOL] [T1] Show a separate first-win mission bonus
- [x] P030.25 [SOL] [T2] Phase gate: converge phase 30

### P030.01  Pay coins for a win by stars   [SOL] [T1]
Goal:   A pure function gives the win payment from mission coins and stars.
Read:   src/core/data/missions.ts, src/core/types.ts
Change: src/app/economy.ts, test/app/economy.test.ts
Do:     1. Write the test "economy: a win pays by stars". 2. Add winCoins(mission, stars) as mission.coins times 1 plus 0.25 per star, rounded. 3. Assert mission 1 gives 150, 180 and 210 for one, two and three stars. 4. Import only core data and types.
Check:  npm run test:one -- "economy: a win pays"
Expect: 1 pass, 0 fail.
If stuck: If zero tests run, the test:one script does not include test/app; stop and report it.

### P030.02  Pay one coin per ten kills   [SOL] [T1]
Goal:   Kills add one coin for every full ten.
Read:   src/app/economy.ts
Change: src/app/economy.ts, test/app/economy.test.ts
Do:     1. Write the test "economy: every ten kills pay one coin". 2. Add killCoins(kills) rounding kills divided by ten down. 3. Assert 0, 9, 10, 19 and 650 kills give 0, 0, 1, 1 and 65. 4. Treat negative input as 0.
Check:  npm run test:one -- "economy: every ten kills"
Expect: 1 pass, 0 fail.
If stuck: Rounding to nearest would pay a coin at five kills, which is wrong.

### P030.03  Pay a fifth for a loss   [SOL] [T1]
Goal:   A lost mission pays 20 percent of the mission coins.
Read:   src/app/economy.ts, src/core/data/missions.ts
Change: src/app/economy.ts, test/app/economy.test.ts
Do:     1. Write the test "economy: a loss pays a fifth of the mission coins". 2. Add lossCoins(mission) as mission.coins times 0.2, rounded. 3. Assert mission 1 gives 24 and mission 20 gives 100. 4. Ignore stars on a loss.
Check:  npm run test:one -- "economy: a loss pays"
Expect: 1 pass, 0 fail.
If stuck: Coins must be whole numbers, so round once at the end.

### P030.04  Combine into coinsForRun   [SOL] [T1]
Goal:   One function gives the full run payment for a win or a loss.
Read:   src/app/economy.ts
Change: src/app/economy.ts, test/app/economy.test.ts
Do:     1. Write the test "economy: coinsForRun covers win and loss". 2. Add coinsForRun(mission, won, stars, kills). 3. For a win add winCoins and killCoins; for a loss add lossCoins and killCoins. 4. Assert mission 1 won at 3 stars with 280 kills gives 238.
Check:  npm run test:one -- "economy: coinsForRun covers"
Expect: 1 pass, 0 fail.
If stuck: The kill bonus applies to losses too.

### P030.05  Keep coins from going negative   [SOL] [T1]
Goal:   Odd input can never produce a negative or broken coin number.
Read:   src/app/economy.ts
Change: src/app/economy.ts, test/app/economy.test.ts
Do:     1. Write the test "economy: coins are never negative". 2. Clamp stars to 0 through 3 and kills to 0 or more. 3. Return 0 when a result is not a finite number. 4. Test minus values and not-a-number input.
Check:  npm run test:one -- "economy: coins are never"
Expect: 1 pass, 0 fail.
If stuck: A not-a-number value saved once stays broken in every later total.

### P030.06  Pay only new stars   [SOL] [T1]
Goal:   The first-time bonus is 50 for each star never earned before.
Read:   src/app/economy.ts
Change: src/app/economy.ts, test/app/economy.test.ts
Do:     1. Write the test "economy: only new stars pay fifty". 2. Add firstStarBonus(previousStars, stars) as 50 times the increase. 3. Return 0 when stars are equal or lower. 4. Assert 0 to 3 pays 150 and 2 to 3 pays 50.
Check:  npm run test:one -- "economy: only new stars"
Expect: 1 pass, 0 fail.
If stuck: Use the stars stored before this run, not the ones already updated.

### P030.07  Pay for an Endless run   [SOL] [T1]
Goal:   An Endless run pays by kills only.
Read:   src/app/economy.ts, src/core/data/missions.ts
Change: src/app/economy.ts, test/app/economy.test.ts
Do:     1. Write the test "economy: endless pays by kills only". 2. Add endlessCoins(kills) returning killCoins(kills). 3. Make coinsForRun use it when the mission is ENDLESS. 4. Assert there is no win or loss payment there.
Check:  npm run test:one -- "economy: endless pays"
Expect: 1 pass, 0 fail.
If stuck: Endless mission coins are 0 and it always ends as a loss.

### P030.08  Test the win table for twenty missions   [SOL] [T1]
Goal:   Every mission and star count matches a written table of coins.
Read:   src/app/economy.ts, src/core/data/missions.ts
Change: test/app/economy.test.ts
Do:     1. Write the test "economy: coin table wins for all twenty missions". 2. Type twenty literal rows of win coins at 0 to 3 stars, not a formula. 3. Mission coins are 100 plus 20 times the number; each star adds a quarter. 4. Check the first row is 120, 150, 180, 210 and the last 500, 625, 750, 875.
Check:  npm run test:one -- "economy: coin table wins"
Expect: 1 pass, 0 fail.
If stuck: A test that repeats the formula proves nothing, so the rows must be typed numbers.

### P030.09  Test the loss table for twenty missions   [SOL] [T1]
Goal:   Every mission's loss payment matches a written table.
Read:   src/app/economy.ts, src/core/data/missions.ts
Change: test/app/economy.test.ts
Do:     1. Write the test "economy: coin table losses for all twenty missions". 2. Type twenty literal values from 24 up to 100, rising by 4. 3. Compare each with coinsForRun for a loss with 0 kills. 4. Assert the table has one row per mission.
Check:  npm run test:one -- "economy: coin table losses"
Expect: 1 pass, 0 fail.
If stuck: Check mission ids run from 1 to 20 before indexing the table.

### P030.10  Add damage per weapon to stats   [ASTRA] [T1]
Goal:   Every new world starts with zero damage recorded for each weapon.
Read:   src/core/types.ts, src/core/sim.ts
Change: src/core/sim.ts, src/core/types.ts, test/app/weapon-damage.test.ts
Do:     1. Write the test "stats: a new world has zero damage per weapon". 2. Add byWeapon, a record from WeaponId to number, to Stats. 3. Set all seven weapons to 0 in createWorld. 4. Leave fingerprint unchanged.
Check:  npm run test:one -- "stats: a new world"
Expect: 1 pass, 0 fail.
If stuck: The record type makes the compiler demand all seven weapons.

### P030.11  Count rifle and LMG damage   [ASTRA] [T1]
Goal:   Damage from a bullet is added to the weapon that fired it.
Read:   src/core/combat.ts, src/core/types.ts
Change: src/core/combat.ts, src/core/types.ts, test/app/weapon-damage.test.ts
Do:     1. Write the test "stats: bullet damage counts for its weapon". 2. Add an optional src weapon to Shot and set it in bullet from fire. 3. Give hurtEnemy an optional src and add the same damage it adds to damageDealt. 4. Enemy shots carry no src.
Check:  npm run test:one -- "stats: bullet damage"
Expect: 1 pass, 0 fail.
If stuck: Do not change the order of any random number call.

### P030.12  Count blast, rail and blade damage   [ASTRA] [T1]
Goal:   Grenade, mortar, Bofors, sniper and bayonet damage is recorded for each.
Read:   src/core/combat.ts, src/core/types.ts
Change: src/core/combat.ts, test/app/weapon-damage.test.ts
Do:     1. Write the test "stats: blast, rail and blade damage count". 2. Pass src from blast tags grenade, mortar and bofors. 3. Give rail an optional src and pass sniper from fire. 4. Pass bayonet in the orbit case.
Check:  npm run test:one -- "stats: blast, rail"
Expect: 1 pass, 0 fail.
If stuck: The marksman saathi also uses rail, so it must not be counted as the sniper.

### P030.13  Leave helpers and air strikes out   [ASTRA] [T1]
Goal:   Saathi and air strike damage add to the total but to no weapon.
Read:   src/core/combat.ts, src/core/goals.ts
Change: test/app/weapon-damage.test.ts
Do:     1. Write the test "stats: saathi and air strike add no weapon damage". 2. Make one saathi hit and one hawai blast hit a dummy enemy. 3. Assert damageDealt rises and every byWeapon value stays 0. 4. Fix a follow-up line if any weapon value moved.
Check:  npm run test:one -- "stats: saathi and air"
Expect: 1 pass, 0 fail.
If stuck: Drone and shell blasts belong to the enemy and never touch byWeapon.

### P030.14  Prove the golden file is unchanged   [ASTRA] [T3]
Goal:   All 20 missions still match their fingerprints after the damage counting.
Read:   src/core/combat.ts, src/core/types.ts
Change: src/core/types.ts
Do:     1. Add a doc comment on byWeapon saying it is for the result screen only. 2. Run the golden test without writing a new golden file. 3. If a mission differs, undo the behaviour change in combat.ts. 4. Never run the export tool here.
Check:  npm run test:golden
Expect: 1 pass, 0 fail.
If stuck: A difference usually means damage order or a random call changed.

### P030.15  List the top weapons for results   [SOL] [T1]
Goal:   A pure function returns up to three weapons by damage.
Read:   src/app/results.ts, src/core/types.ts
Change: src/app/results.ts, test/app/results.test.ts
Do:     1. Write the test "results: weapon damage lists the top three" including a label with a colon. 2. Add topWeapons(byWeapon) sorted by damage, highest first. 3. Leave out weapons with 0 and round each number. 4. Return each card string key with its value. 5. Add shortName(label) that keeps the part before the colon.
Check:  npm run test:one -- "results: weapon damage"
Expect: 1 pass, 0 fail.
If stuck: Card strings include a description, so show only the part before the colon.

### P030.16  Show weapon damage on the result   [SOL] [T5]
Goal:   Both result screens show the top weapons under the stats.
Read:   src/render/result.ts, src/web/main.ts, src/app/results.ts
Change: src/web/outcome.ts, src/render/result.ts, src/web/main.ts
Do:     1. Put topWeapons of the world stats into the won and lost views. 2. Give both sample views from ?result= an insas damage of 500. 3. Draw up to three rows with drawStatRows, labelled with shortName of the card string. 4. Use two columns with smaller text so all six rows fit the stats box.
Check:  LOOK: npm run build; ?result=won shows an INSAS row; with ?dev=1 kill enemies, press k, refuse, and the lost screen shows one.
Expect: An INSAS damage row is visible on both screens and nothing overlaps the buttons.
If stuck: The stats box is 150 px tall, so six rows need two columns.

### P030.17  Settle one run into the save   [SOL] [T1]
Goal:   A pure function adds run coins and the star bonus to the saved coins.
Read:   src/app/economy.ts, src/app/save.ts
Change: src/app/economy.ts, test/app/economy.test.ts
Do:     1. Write the test "economy: settle adds run coins and star bonus". 2. Add settle(saveBefore, mission, won, stars, kills) returning save and earned amounts. 3. Add coinsForRun and firstStarBonus to coins, never below 0. 4. Do not change the input save.
Check:  npm run test:one -- "economy: settle adds run"
Expect: 1 pass, 0 fail.
If stuck: Read previous stars from the save passed in, before progress writes new ones.

### P030.18  Pay mission bonus coins once   [SOL] [T1]
Goal:   A first win of a mission with a coin reward also pays that reward.
Read:   src/app/economy.ts, src/core/data/missions.ts
Change: src/app/economy.ts, test/app/economy.test.ts
Do:     1. Write the test "economy: a first win pays the bonus reward once". 2. In settle add reward.amount when the reward kind is coins and the old stars were 0. 3. Assert a replay pays no bonus. 4. Return the bonus as its own field.
Check:  npm run test:one -- "economy: a first win pays"
Expect: 1 pass, 0 fail.
If stuck: Missions 11 to 20 carry coin rewards; Endless has a coin reward of 0.

### P030.19  Keep lifetime totals in the save   [SOL] [T1]
Goal:   A run passed through settle and then endMission is counted in the lifetime totals once.
Read:   src/app/economy.ts, src/app/progress.ts, src/app/save.ts
Change: test/app/economy.test.ts
Do:     1. Write the test "economy: totals count once per run". 2. Pass one win and then one loss through settle and then endMission. 3. Assert runs 2, wins 1, and kills, seconds and byKind equal to the two sums. 4. Also assert settle alone leaves totals unchanged, because finishMission already counts them.
Check:  npm run test:one -- "economy: totals count once"
Expect: 1 pass, 0 fail.
If stuck: Do not add a second totals counter; if this fails, report where the double count is.

### P030.20  Pay coins at the end of a mission   [SOL] [T1]
Goal:   main.ts settles each finished mission on the old save, then passes that save to endMission.
Read:   src/web/main.ts, src/app/economy.ts, src/app/progress.ts
Change: src/web/main.ts, src/web/outcome.ts, test/app/economy.test.ts
Do:     1. Write the test "economy: main settles before progress" reading src/web/main.ts as text. 2. Assert it contains settle( and that this comes before endMission( in the file. 3. Inside the existing once-only guard call settle, then endMission with settle's save. 4. Put the earned total into the result view instead of zero; leaving from pause pays nothing.
Check:  npm run test:one -- "economy: main settles"
Expect: 1 pass, 0 fail.
If stuck: If endMission runs first the stars are already stored, so the star bonus is always 0.

### P030.21  Double coins only once   [SOL] [T1]
Goal:   A pure function adds the run payment a second time, once.
Read:   src/app/economy.ts
Change: src/app/economy.ts, test/app/economy.test.ts
Do:     1. Write the test "economy: doubling works once per run". 2. Add doubleCoins(save, earned, alreadyDoubled) returning save and doubled flag. 3. Add earned once, and change nothing when alreadyDoubled is true. 4. Call no ad code.
Check:  npm run test:one -- "economy: doubling works"
Expect: 1 pass, 0 fail.
If stuck: Double only this run's earnings, never the whole coin balance.

### P030.22  Connect the double coins button   [SOL] [T5]
Goal:   The win screen button adds the run coins once more, only after an earned ad.
Read:   src/web/main.ts, src/app/economy.ts, src/platform/ads.ts
Change: src/web/main.ts, src/web/outcome.ts
Do:     1. Pass onDouble into the win screen options and hide the button while the ad is pending. 2. In it call showRewarded and apply doubleCoins only when the result kind is earned. 3. Save the new coins and keep the button hidden. 4. In dev only, make key v set the world status to won.
Check:  LOOK: npm run build, open ?dev=1, start mission 1, press v, press double coins; the number doubles once and the button goes.
Expect: The coin number doubles once and no second press is possible.
If stuck: Guard the button while the ad promise is pending, or two taps pay twice.

### P030.23  Format large numbers with commas   [SOL] [T1]
Goal:   Coin numbers are shown with commas.
Read:   src/app/economy.ts
Change: src/app/economy.ts, test/app/economy.test.ts
Do:     1. Write the test "economy: large numbers get commas". 2. Add formatCoins(n) giving groups of three digits. 3. Assert 0, 999, 1000 and 1234567 give 0, 999, 1,000 and 1,234,567. 4. Show negative input as 0.
Check:  npm run test:one -- "economy: large numbers"
Expect: 1 pass, 0 fail.
If stuck: Do not rely on the phone locale, because it differs between devices.

### P030.24  Use the number format on screens   [SOL] [T5]
Goal:   Result and home screens show coins with commas.
Read:   src/web/main.ts, src/render/result.ts, src/app/economy.ts
Change: src/web/main.ts, src/render/result.ts, src/web/outcome.ts
Do:     1. Pass formatCoins output to drawCoins and the home coin bar. 2. Format the bonus lines the same way, keeping the count-up in plain numbers until drawing. 3. Set the coins of the ?result=won sample view to 1250. 4. Build and import, with dev key i, a save holding 1250 coins.
Check:  LOOK: npm run build; ?result=won shows 1,250, and the home bar shows 1,250 after importing that save with key i.
Expect: Both screens show 1,250 with a comma.
If stuck: Formatting before the count-up turns the number into text and breaks the animation.

### P030.25  Phase gate: converge phase 30   [SOL] [T2]
Goal:   Every success line of phase 30 points at code or a test, and the phase is marked Converged.
Read:   specs/P030/spec.md, specs/P030/tasks.md
Change: specs/P030/tasks.md
Do:     1. Walk the spec success list and point at the code or test for each line. 2. Append any missing work as new numbered lines at the end of tasks.md. 3. When nothing is missing, write Converged and the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no code or test behind it is missing work, so add a line instead of arguing it passes.

### P030.26  Follow the paid save through teaching and objectives   [SOL] [T1]
Goal:   Keep the existing save-order checks specific to the settlement path.
Read:   test/app/brief.test.ts, test/app/tutorial.test.ts
Change: test/app/brief.test.ts, test/app/tutorial.test.ts
Do:     Require the paid save to reach progress, tutorial flags and star marks before persistence.
Check:  node --test test/app/brief.test.ts test/app/tutorial.test.ts
Expect: Save-order assertions pass for the paid path.
If stuck: Keep the same indicators in both game views.

### P030.27  Use the same coin grouping in the home bar   [SOL] [T1]
Goal:   Keep every coin amount in groups of three while preserving other local counters.
Read:   src/app/home.ts, test/app/home.test.ts
Change: src/app/home.ts, test/app/home.test.ts
Do:     Format only the coin bar with the wallet formatter and assert the million boundary.
Check:  npm run test:one -- "home bars: coins"
Expect: Coin values show 1,234,567 on the home screen.
If stuck: Keep the same indicators in both game views.

### P030.28  Show the kill-only payout and top damage in Endless   [SOL] [T1]
Goal:   Put earned coins and the damage breakdown on the separate Endless report.
Read:   src/web/main.ts, src/web/report.ts
Change: src/web/main.ts, src/web/report.ts
Do:     Use the existing payment and ranked weapon totals without campaign stars or a double button.
Check:  LOOK: npm run build and finish an Endless run with at least ten kills.
Expect: Earn one coin per ten kills and show damage with no win or star bonus.
If stuck: Keep the same indicators in both game views.

### P030.29  Match reported earnings to credited amounts near the wallet limit   [SOL] [T1]
Goal:   Keep the report honest when a large imported balance cannot accept a payment.
Read:   src/app/economy.ts, test/app/economy.test.ts, src/web/main.ts
Change: src/app/economy.ts, test/app/economy.test.ts, src/web/main.ts
Do:     Give no credit on unsafe addition and hide a double that cannot be credited.
Check:  npm run test:one -- "economy: full wallets"
Expect: Intact balances, no phantom coins, no false double.
If stuck: Keep the same indicators in both game views.

### P030.30  Show a separate first-win mission bonus   [SOL] [T1]
Goal:   Explain the larger payments on later missions without duplicating wallet logic.
Read:   src/web/main.ts, src/web/outcome.ts
Change: src/web/main.ts, src/web/outcome.ts
Do:     Pass the actual credited bonuses to the report and remove the mission bonus on a replay.
Check:  LOOK: complete Mission 11 twice with a developer profile.
Expect: Only the first result displays the 400-coin mission bonus.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- The economy suite compares first wins, replays, losses, star bonuses and kill rewards against the data for every mission. It checks wallet limits, zero balances and the one-time double.
- The weapon-damage suite covers all seven weapons, armour, helpers and air strikes. Actual hits feed a separate table of the top three sources. The recorded campaign results stay unchanged.
- A full Mission 1 run in Chromium received 399 coins at three stars and 397 kills. The offline double paid 798 in all with one run still recorded. The next mission started normally. A simulated win paid 280, then 560 after a double, and stayed at 280 on leaving during the wait.
- Mission 11 displayed its 400-coin mission reward only on the first win. The second win paid only the base run amount. A ten-kill Endless run paid one coin. Leaving from pause retained newly seen lessons, changing no coins, stars, records or lifetime totals.
- The development result and a save exported, edited to 1,250 coins, then imported through the game both showed 1,250. The sample result cannot pay out.
