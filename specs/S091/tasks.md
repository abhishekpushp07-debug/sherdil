# S091 Rank aur hunar: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S091.01 [STD] [T1] Write rank and skill numbers into the table
- [ ] S091.02 [MAX] [T1] Compute XP and rank from a run
- [ ] S091.03 [STD] [T1] Save XP and skills with migration
- [ ] S091.04 [STD] [T5] Pay XP after every run
- [ ] S091.05 [MAX] [T5] Draw the rank road
- [ ] S091.06 [STD] [T1] Show rank on the record screen
- [ ] S091.07 [MAX] [T5] Stitch the rank on the sleeve
- [ ] S091.08 [STD] [T1] Define skill numbers and the point rule
- [ ] S091.09 [STD] [T1] Start every run with the chosen skills
- [ ] S091.10 [STD] [T1] Apply Mazboot dil and Pakki jacket
- [ ] S091.11 [STD] [T1] Apply Tez patti and Jaldi uthna
- [ ] S091.12 [STD] [T1] Apply Lambi saans and Bojh-uthau
- [ ] S091.13 [STD] [T1] Apply Garam khoon and Dhaal-daar
- [ ] S091.14 [STD] [T1] Apply Thanda haath, Burst and Door ki nazar
- [ ] S091.15 [STD] [T1] Apply Tez reload and Sir par nishana
- [ ] S091.16 [STD] [T1] Apply Gole ka haath and Jaadugar
- [ ] S091.17 [STD] [T1] Apply Khukri-baaz and Tez vaar
- [ ] S091.18 [STD] [T1] Apply Dabang and Billi ke pair
- [ ] S091.19 [STD] [T1] Apply Parchhai and Dheemi saans
- [ ] S091.20 [STD] [T1] Apply Laash-chhupau and Raat ka sher
- [ ] S091.21 [STD] [T1] Apply Taar ki samajh
- [ ] S091.22 [STD] [T1] Prove no skill removes a core risk
- [ ] S091.23 [STD] [T1] Lay out the skills screen
- [ ] S091.24 [MAX] [T5] Draw the skills screen
- [ ] S091.25 [STD] [T2] Phase gate: Rank aur hunar

### S091.01  Write rank and skill numbers into the table   [STD] [T1]
Goal:   design2/progress.json holds XP values, twelve rank thresholds with unlock ids, and one number for each of the 24 skills.
Read:   design2/progress.json, docs/v2/PROGRESS.md, tools/validate2.ts
Change: design2/progress.json, tools/validate2.ts, test/app2/rank.test.ts
Do:     1. Write the test "rank: the progress table has xp, twelve thresholds, eleven unlocks, 24 skill numbers". 2. xp: step 100, goal 75, win 200, silent 10, kill 2, per10s 1 cap 120, accuracy 100 from 8 shots, placement 5, royaleWin 500. 3. thresholds 0,500,1500,3000,5000,7500,10500,14000,18500,24000,31000,40000. unlocks for ranks 2..12: scope-shelf, patch, loadout-shelf, kesari, flag-shelf, whitecamo, wrap-shelf, gold-wrap, gold-helmet, param-flag, veer. 4. skillMods, table order: 10, 3, 1.2, 20, 0.7, 0.8, 4, 0.85; 0.9, 0.9, 0.9, 1.08, 1.2, 0.7, 0.03, 1.25; 0.75, 1.2, 0.9, 1.5, 6, 6, 10, 15.
Check:  npm run test:one -- "rank: the progress table has xp"
Expect: 1 pass, 0 fail
If stuck: validate2 must reject thresholds that do not rise.
Criteria: H1.3

### S091.02  Compute XP and rank from a run   [MAX] [T1]
Goal:   Pure functions turn a Kahani or Akela Sher run into XP, objectives far above kills, and any XP into one of twelve ranks.
Read:   design2/progress.json, src/app2/rank.ts, src/app2/result2.ts, src/core2/objectives.ts
Change: src/app2/rank.ts, test/app2/rank.test.ts
Do:     1. Write the test "rank: xp pays objectives and stealth far above kills in both modes": 60 kills give 120, two steps give 200. 2. xpFor(run) and rankFor(xp), xpToNext: read every number from design2/progress.json. 3. Akela Sher: each cleared squad counts as a step, placement (61 - rank) x 5, win 500. 4. Assert rank boundaries at 499, 500 and 40000.
Check:  npm run test:one -- "rank: xp pays objectives"
Expect: 1 pass, 0 fail
If stuck: Accuracy XP counts only with 8 or more shots.
Criteria: H1.1, H1.2

### S091.03  Save XP and skills with migration   [STD] [T1]
Goal:   The save keeps xp, chosen skills and the last announced rank, and an old save loads with zero, empty and one.
Read:   src/app/save.ts, src/app2/rank.ts, test/app/save-samples.json
Change: src/app/save.ts, test/app2/rank.test.ts
Do:     1. Write the test "rank: old saves load with xp 0, no skills, rank seen 1". 2. Add xp, skills (string list) and rankSeen to Save and newSave. 3. Repair all three in the v1 reader and validate; check them in validV1. 4. Skills list is deduplicated and cut to 12 entries.
Check:  npm run test:one -- "rank: old saves load with xp 0"
Expect: 1 pass, 0 fail
If stuck: Follow the pattern of readMarks: missing fields are filled before the strict check.

### S091.04  Pay XP after every run   [STD] [T5]
Goal:   finishRun adds a finished Kahani or Akela Sher run's XP once, and the result screen shows it and any promotion.
Read:   src/app2/rank.ts, src/app2/result2.ts, src/web/play2.ts, src/app/save.ts
Change: src/app2/rank.ts, src/app2/result2.ts, src/web/play2.ts, test/app2/rank.test.ts
Do:     1. Write the test "rank: a run is paid once and a crossing reports the new rank": same run twice pays once; a checkpoint retry pays at the end, calling finishRun from result2.ts. 2. Add payXp(save, run) returning {save, gained, promotedTo or null} and call it inside finishRun. 3. Show "+N XP" and any new rank name on the result screen from finishRun's lines; run the step 1 npm test. 4. Register the watch scenario paid-run: rank 1 save with 490 XP, chowki7 at its last step, bot wins in src/web/scenes.ts; it starts through play2's own start and end-of-run code, never a fixed record.
Check:  WATCH: npm run watch -- paid-run 30; the result screen shows "+N XP" with N above 0 and the new rank name for rank 2
Expect: all criteria visible
If stuck: Morcha in phase 94 calls the same function; keep its input mode-free.
Criteria: H1.1, H1.2

### S091.05  Draw the rank road   [MAX] [T5]
Goal:   A rank road screen lists twelve ranks with XP thresholds and unlock names and highlights the current rank.
Read:   src/app2/rank.ts, design2/progress.json, src/app2/layout.ts, src/app/home.ts
Change: src/app2/rank.ts, src/web/play2.ts, src/app/home.ts
Do:     1. Add roadView(xp) and a pure scrollable layout for landscape and square. 2. Each row: rank name, XP needed, unlock name, "+1 hunar ank"; current rank highlighted. 3. Home button opens it; strings for 12 ranks and 11 unlocks in three languages. 4. Register the see-scene rank-road in src/web/scenes.ts at 5200 XP.
Check:  SEE: npm run see -- rank-road --size 2400x1080; rows show rank names and XP numbers, the fifth row highlighted, unlock text on each, no overlap
Expect: all criteria visible
If stuck: Rank names stay as written; do not translate them in Hinglish.
Criteria: H1.3

### S091.06  Show rank on the record screen   [STD] [T1]
Goal:   The record screen header data holds the rank number and name key for the saved XP and the records room draws it.
Read:   src/app2/rank.ts, src/app/records.ts, src/render/rooms.ts, test/app2/rank.test.ts
Change: src/app/records.ts, src/render/rooms.ts, test/app2/rank.test.ts
Do:     1. Write the test "rank: the record board header carries the rank". 2. Add recordHeader(save) in records.ts returning rank number and name key. 3. Draw it at the top of the existing records room.
Check:  npm run test:one -- "rank: the record board header"
Expect: 1 pass, 0 fail
If stuck: Phase 93 rebuilds boards; it must keep using recordHeader.
Criteria: H1.4

### S091.07  Stitch the rank on the sleeve   [MAX] [T5]
Goal:   The soldier at rank 4 shows three stripes on the left upper arm.
Read:   src/app2/rank.ts, src/render/field2/soldier.ts, src/web/play2.ts
Change: src/render/field2/soldier.ts, src/web/play2.ts
Do:     1. Badge on the left upper arm: ranks 1-4 show 0-3 stripes, 5-8 one to four dots, 9-12 one to four bars. 2. Pass the rank into the draw view; no real army insignia shapes. 3. Register the see-scene sleeve in src/web/scenes.ts, camera close behind the soldier at rank 4.
Check:  SEE: npm run see -- sleeve; exactly three bright stripes on the soldier's left upper arm, each separate from the others
Expect: all criteria visible
If stuck: Make the badge large enough to see from the follow camera.
Criteria: H1.4

### S091.08  Define skill numbers and the point rule   [STD] [T1]
Goal:   Twenty-four skills in three branches of eight have table numbers, one point per rank, and are picked or cleared freely outside a run.
Read:   design2/progress.json, docs/v2/PROGRESS.md, src/core2/types.ts
Change: src/core2/data/skills.ts, src/app2/skills.ts, test/app2/skills.test.ts
Do:     1. Write the test "skills: 24 in 3 branches, one point per rank, free respec": data numbers equal skillMods in design2/progress.json. 2. data/skills.ts: ids in bachav, vaar, chhaya table order; Mods record, neutral value per skill; modsFor(ids). 3. skills.ts: toggle(save, id, inRun) refuses when picks equal rank or inRun; clear(save) is free. 4. Assert each refusal and that clear returns every point.
Check:  npm run test:one -- "skills: 24 in 3 branches"
Expect: 1 pass, 0 fail
If stuck: Mods is fixed at world creation so replays repeat exactly.
Criteria: H2.1, H2.3

### S091.09  Start every run with the chosen skills   [STD] [T1]
Goal:   runOptions(save) gives the saved skills and found intel to a new run, its replay records them and repeats, and no skills changes nothing.
Read:   src/core2/data/skills.ts, src/app2/skills.ts, src/core2/scenario.ts, src/core2/replay.ts
Change: src/app2/skills.ts, src/core2/scenario.ts, src/core2/replay.ts, test/app2/skills.test.ts
Do:     1. Write the test "skills: a new run carries saved skills and its replay repeats"; a no-skill run keeps its old fingerprint2; a found logbook tags operation 9's enemy. 2. Scenario creation takes a skill id list and stores modsFor(list) on the soldier (optional field). 3. Add runOptions(save) in skills.ts returning {skills, intel flags from save.found}; scenario creation accepts it. Pocket 24 wires play2. 4. Add an optional skills list to the replay log in src/core2/replay.ts and rebuild from it.
Check:  npm run test:one -- "skills: a new run carries saved skills"
Expect: 1 pass, 0 fail
If stuck: Akela Sher daily seed also allows skills; the header keeps it honest.
Criteria: H2.2

### S091.10  Apply Mazboot dil and Pakki jacket   [STD] [T1]
Goal:   Mazboot dil gives 110 health and Pakki jacket makes armour lose 15% less durability.
Read:   src/core2/data/skills.ts, src/core2/damage.ts, src/core2/world.ts, src/core2/heal.ts
Change: src/core2/damage.ts, src/core2/world.ts, src/core2/heal.ts, test/core2/skills.test.ts
Do:     1. Write the test "skills: health +10 and armour wear -15%", with and without the skill. 2. Max health 100 becomes 110 when picked, including healing caps that read max health. 3. Durability lost per hit x0.85 for jacket and helmet; absorbed share unchanged.
Check:  npm run test:one -- "skills: health +10 and armour wear -15%"
Expect: 1 pass, 0 fail
If stuck: The bandage cap of 75 stays 75.
Criteria: H2.2

### S091.11  Apply Tez patti and Jaldi uthna   [STD] [T1]
Goal:   Bandaging takes 3 s instead of 4, and self-revive takes 4 s instead of 6.
Read:   src/core2/data/skills.ts, src/core2/heal.ts, src/core2/downed.ts
Change: src/core2/heal.ts, src/core2/downed.ts, test/core2/skills.test.ts
Do:     1. Write the test "skills: bandage 3 s and self-revive 4 s", with and without the skill. 2. In heal.ts use the mods bandage seconds for the patti only. 3. In downed.ts use the mods revive seconds; adrenaline is still needed and still once per mission.
Check:  npm run test:one -- "skills: bandage 3 s and self-revive 4 s"
Expect: 1 pass, 0 fail
If stuck: Do not speed up medkits or painkillers.
Criteria: H2.2

### S091.12  Apply Lambi saans and Bojh-uthau   [STD] [T1]
Goal:   Stamina refills 20% faster and pack capacity grows by 20.
Read:   src/core2/data/skills.ts, src/core2/stamina.ts, src/core2/inventory.ts
Change: src/core2/stamina.ts, src/core2/inventory.ts, test/core2/skills.test.ts
Do:     1. Write the test "skills: refill 16.8 and capacity +20", with and without the skill. 2. Refill 14 a second becomes 16.8; roll and sprint costs stay. 3. Capacity 75, 150, 200, 270 each gain 20.
Check:  npm run test:one -- "skills: refill 16.8 and capacity +20"
Expect: 1 pass, 0 fail
If stuck: Thin air penalties still multiply on top.
Criteria: H2.2

### S091.13  Apply Garam khoon and Dhaal-daar   [STD] [T1]
Goal:   Cold damage falls by 30% and the shield wears 20% less, lasting as long as 500 durability.
Read:   src/core2/data/skills.ts, src/core2/cold.ts, src/core2/shield.ts
Change: src/core2/cold.ts, src/core2/shield.ts, test/core2/skills.test.ts
Do:     1. Write the test "skills: cold -30% and shield 500", with and without the skill. 2. Multiply cold damage by 0.7; cold still builds at the same speed. 3. Shield wear from stopped damage x0.8, so 400 durability stops 500 damage.
Check:  npm run test:one -- "skills: cold -30% and shield 500"
Expect: 1 pass, 0 fail
If stuck: A half-used dropped shield keeps its share, not its number.
Criteria: H2.2

### S091.14  Apply Thanda haath, Burst and Door ki nazar   [STD] [T1]
Goal:   Settle time and bloom per shot fall 10%, and effective range r_opt rises 8%.
Read:   src/core2/data/skills.ts, src/core2/aim.ts, src/core2/fire.ts
Change: src/core2/aim.ts, src/core2/fire.ts, test/core2/skills.test.ts
Do:     1. Write the test "skills: settle -10%, bloom -10%, r_opt +8%", with and without the skill. 2. Settle x0.9, bloom per shot x0.9, r_opt x1.08 for the soldier only. 3. Enemies and allies keep table values; never change the weapon table.
Check:  npm run test:one -- "skills: settle -10%, bloom -10%, r_opt +8%"
Expect: 1 pass, 0 fail
If stuck: r_max stays; only the flat part of the range curve grows.
Criteria: H2.2

### S091.15  Apply Tez reload and Sir par nishana   [STD] [T1]
Goal:   Reloads are 10% faster and head hit chance rises by 3 points.
Read:   src/core2/data/skills.ts, src/core2/reload.ts, src/core2/fire.ts
Change: src/core2/reload.ts, src/core2/fire.ts, test/core2/skills.test.ts
Do:     1. Write the test "skills: reload -10% and head chance +0.03", with and without the skill. 2. Reload time x0.9 for the soldier. 3. In src/core2/fire.ts add 0.03 to the weapon head chance before the still-and-scoped doubling.
Check:  npm run test:one -- "skills: reload -10% and head chance +0.03"
Expect: 1 pass, 0 fail
If stuck: Weapons with head 0 (khukri, blasts) stay 0.
Criteria: H2.2

### S091.16  Apply Gole ka haath and Jaadugar   [STD] [T1]
Goal:   Throw range rises 20% and a decoy crackles for 10 s instead of 6.
Read:   src/core2/data/skills.ts, src/core2/throw.ts, src/core2/placed.ts
Change: src/core2/throw.ts, src/core2/placed.ts, test/core2/skills.test.ts
Do:     1. Write the test "skills: throw +20% and decoy 10 s", with and without the skill. 2. Maximum throw distance x1.2; arc preview uses the same number. 3. In src/core2/placed.ts the patakha lasts 6 s, or 10 with the skill.
Check:  npm run test:one -- "skills: throw +20% and decoy 10 s"
Expect: 1 pass, 0 fail
If stuck: Blast radius and damage stay.
Criteria: H2.2

### S091.17  Apply Khukri-baaz and Tez vaar   [STD] [T1]
Goal:   Melee recovery is 30% shorter and a takedown takes 0.9 s instead of 1.2.
Read:   src/core2/data/skills.ts, src/core2/melee.ts
Change: src/core2/melee.ts, test/core2/skills.test.ts
Do:     1. Write the test "skills: recovery 0.35 and takedown 0.9 s", with and without the skill. 2. Front swing recovery 0.5 s x0.7. 3. Takedown seconds from mods; arc and reach unchanged.
Check:  npm run test:one -- "skills: recovery 0.35 and takedown 0.9 s"
Expect: 1 pass, 0 fail
If stuck: The soldier still cannot act during a takedown.
Criteria: H2.2

### S091.18  Apply Dabang and Billi ke pair   [STD] [T1]
Goal:   The soldier's fire suppresses 25% more and his steps are 25% quieter.
Read:   src/core2/data/skills.ts, src/core2/suppress.ts, src/core2/noise.ts
Change: src/core2/suppress.ts, src/core2/noise.ts, test/core2/skills.test.ts
Do:     1. Write the test "skills: suppression x1.25 and step noise x0.75", with and without the skill. 2. Suppression added by soldier shots x1.25. 3. Step noise radius x0.75 for every stance; doors, containers and guns unchanged.
Check:  npm run test:one -- "skills: suppression x1.25 and step noise x0.75"
Expect: 1 pass, 0 fail
If stuck: Show the smaller noise ring on the HUD automatically.
Criteria: H2.2

### S091.19  Apply Parchhai and Dheemi saans   [STD] [T1]
Goal:   Enemies take 20% longer to notice him, and prone and still in grass or snow he is unseen beyond 6 m instead of 8.
Read:   src/core2/data/skills.ts, src/core2/ai/senses.ts, src/core2/conceal.ts
Change: src/core2/ai/senses.ts, src/core2/conceal.ts, test/core2/skills.test.ts
Do:     1. Write the test "skills: detection time x1.2 and prone unseen at 6 m", with and without the skill. 2. Time to detect x1.2 for the soldier only. 3. Prone-still distance in grass or on snow with cloak: 8 m becomes 6 m; other conditions unchanged.
Check:  npm run test:one -- "skills: detection time x1.2 and prone unseen at 6 m"
Expect: 1 pass, 0 fail
If stuck: An alerted foe looking straight from under 6 m still sees him.
Criteria: H2.2

### S091.20  Apply Laash-chhupau and Raat ka sher   [STD] [T1]
Goal:   A body is dragged at 1.2 m/s instead of 0.8, and without goggles the soldier sees 15 m further at night.
Read:   src/core2/data/skills.ts, src/core2/bodies.ts, src/core2/move.ts, src/core2/vision.ts
Change: src/core2/bodies.ts, src/core2/move.ts, src/core2/vision.ts, test/core2/skills.test.ts
Do:     1. Write the test "skills: drag x1.5 and night sight +15 m", with and without the skill. 2. Drag speed 0.8 m/s becomes 1.2. 3. Add 15 m to the soldier's own night vision range only, when goggles are off and the target is unlit. 4. Assert enemy ranges and the 60 m goggle range are unchanged.
Check:  npm run test:one -- "skills: drag x1.5 and night sight +15 m"
Expect: 1 pass, 0 fail
If stuck: With goggles on, the 60 m goggle range is unchanged.
Criteria: H2.2

### S091.21  Apply Taar ki samajh   [STD] [T1]
Goal:   With Taar ki samajh the soldier has trapSense, so tripwires and mines are seen from 6 m.
Read:   src/core2/data/skills.ts, src/core2/world.ts, src/core2/traps.ts
Change: src/core2/world.ts, test/core2/skills.test.ts
Do:     1. Write the test "skills: traps seen from 6 m": crouched at 5 m unseen without, seen with. 2. Set the soldier trapSense boolean (added in phase 61) from Mods at world creation. 3. Change no distance in src/core2/traps.ts.
Check:  npm run test:one -- "skills: traps seen from 6 m"
Expect: 1 pass, 0 fail
If stuck: Seeing is not disarming; the cutter is still needed.
Criteria: H2.2

### S091.22  Prove no skill removes a core risk   [STD] [T1]
Goal:   With every skill of any 12-pick set, the soldier can still be hurt, heard, seen, run out of rounds and die.
Read:   src/core2/data/skills.ts, src/core2/damage.ts, src/core2/noise.ts, src/core2/ai/senses.ts
Change: test/core2/skills.test.ts
Do:     1. Write the test "skills: no 12-pick set removes hurt, noise, sight, ammo or death" around a pure checker of one Mods record. 2. Feed the checker a fixture with zero damage taken and one with zero noise; both must fail. 3. Run it on the strongest 12-pick set per risk: damage, noise, detection time above zero; reload above 0 s; ammo used per shot. 4. Assert bandage cap 75 and adrenaline once.
Check:  npm run test:one -- "skills: no 12-pick set"
Expect: 1 pass, 0 fail
If stuck: This is a guard test; fix the skill number if it fails, not the test.
Criteria: H2.4

### S091.23  Lay out the skills screen   [STD] [T1]
Goal:   The skills view has three columns of eight and points left, picks and clears outside a run, and fits both layouts.
Read:   src/app2/skills.ts, src/core2/data/skills.ts, src/app2/layout.ts, src/app/save.ts
Change: src/app2/skills.ts, test/app2/skills.test.ts, src/core/data/strings.ts
Do:     1. Write the test "skills: the screen view fits both layouts and counts points". 2. skillsView(save): branch columns, picked flags, points left = rank - picks. skillsTap(save, id or clear) picks or clears; the test goes through it. 3. Pure layout: 3 columns x 8 rows; square layout keeps the centre crease band empty by scrolling one branch per tab. 4. Names and one-line effects for 24 skills in three languages.
Check:  npm run test:one -- "skills: the screen view fits"
Expect: 1 pass, 0 fail
If stuck: Each effect line states the number, such as "Reload 10% tez".
Criteria: H2.1, H2.3

### S091.24  Draw the skills screen   [MAX] [T5]
Goal:   Tapping a skill picks it on a three-branch screen with points left and clear-all, and the next run has its effect.
Read:   src/app2/skills.ts, src/web/play2.ts, src/app2/layout.ts, src/app/home.ts
Change: src/app2/skills.ts, src/web/play2.ts, src/app/home.ts
Do:     1. Draw columns with branch colour and shape, picked rows ticked, points left at top; a tap calls skillsTap and clear-all calls it with clear. 2. Home button opens it. Every run start in play2 passes runOptions(save) to scenario creation. 3. Register the watch scenario skill-run in src/web/scenes.ts: rank 5 save, tap Mazboot dil, then start chowki7 through play2.
Check:  WATCH: npm run watch -- skill-run 20; three columns of eight; after the tap one row is ticked and points left drops by 1; the mission HUD health reads 110
Expect: all criteria visible
If stuck: Colour is not the only signal: picked rows also carry a tick shape.
Criteria: H2.3

### S091.25  Phase gate: Rank aur hunar   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S091/spec.md, specs/S091/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S091/tasks.md, docs/v2/SCORE.md, specs/S091/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
