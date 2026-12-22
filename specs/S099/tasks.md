# S099 Poora khel bot se, phir tumse: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S099.01 [STD] [T1] Build the campaign runner
- [ ] S099.02 [MAX] [T2] Teach the bot operations 1 to 5
- [ ] S099.03 [MAX] [T2] Teach the bot operations 6 to 10
- [ ] S099.04 [MAX] [T2] Teach the bot operations 11 to 15
- [ ] S099.05 [MAX] [T2] Teach the bot operations 16 to 20
- [ ] S099.06 [MAX] [T2] Win Akela Sher with the bot
- [ ] S099.07 [MAX] [T1] Write the balance and design comparison tables
- [ ] S099.08 [MAX] [T1] Put tuning knobs in one file
- [ ] S099.09 [MAX] [T2] Tune the outlying operations by knobs
- [ ] S099.10 [MAX] [T1] Run the first thirteen odd cases
- [ ] S099.11 [MAX] [T1] Run the other twelve odd cases
- [ ] S099.12 [MAX] [T5] Prove ground guns, purpose and film
- [ ] S099.13 [MAX] [T1] Prove the hero dies, blocks and cuts
- [ ] S099.14 [MAX] [T1] Prove hiding, dodging and ammunition types
- [ ] S099.15 [MAX] [T1] Give every map life and a fault-free Fold
- [ ] S099.16 [MAX] [T5] Watch a lively open Fold
- [ ] S099.17 [YOU] [T5] Owner plays operations one to five and royale
- [ ] S099.18 [MAX] [T1] Turn his first answers into changes
- [ ] S099.19 [YOU] [T5] Owner plays operations six to twenty
- [ ] S099.20 [MAX] [T1] Apply the later answers
- [ ] S099.21 [STD] [T1] Make the scorecard demand real evidence
- [ ] S099.22 [MAX] [T1] Collect openable evidence for finished criteria
- [ ] S099.23 [YOU] [T5] Owner judges what only he can
- [ ] S099.24 [MAX] [T1] Report the count and every unmet criterion
- [ ] S099.25 [STD] [T2] Phase gate: Poora khel bot se, phir tumse

### S099.01  Build the campaign runner   [STD] [T1]
Goal:   tools/campaign.ts plays operations or royale over a seed range, reports wins, minutes and deaths, and exits 1 below a win floor or on missing runs.
Read:   tools/play2.ts, src/core2/bot2.ts, src/core2/scenario.ts
Change: tools/campaign.ts, test/app2/balance.test.ts
Do:     1. Write the test "balance: runner counts wins minutes and deaths": three fake results give wins, median minutes, death tally; zero or missing runs fail. 2. Args: --ops 1-20 or royale, --seeds 101-120, --level jawan, --min-wins N. 3. Reuse the run function of tools/play2.ts, do not copy it. 4. Print one row per operation with runs=N and write out/campaign.json.
Check:  npm run test:one -- "balance: runner counts wins minutes and deaths"
Expect: 1 pass, 0 fail
If stuck: Cap a run at 20 simulated minutes and count it as a loss.

### S099.02  Teach the bot operations 1 to 5   [MAX] [T2]
Goal:   bot2 wins each of operations 1-5 on Jawan on at least 14 of 20 unused seeds, 101 to 120, in 8 to 15 minutes.
Read:   tools/campaign.ts, src/core2/bot2.ts, docs/v2/MISSIONS.md
Change: src/core2/bot2.ts
Do:     1. Run node tools/campaign.ts --ops 1-5 --seeds 101-120 --level jawan --min-wins 14; list failures with death causes. 2. Improve the bot, not the mission: take cover before fighting, reload behind it, heal under 50 health, loot bodies for ammunition. 3. Never give the bot knowledge a player lacks: it sees only what vision and sound give. 4. Rerun until it passes; record any operation that fails from a rules bug and fix that bug.
Check:  node tools/campaign.ts --ops 1-5 --seeds 101-120 --level jawan --min-wins 14
Expect: runs=20 each, wins 14+, 8-15 min
If stuck: If only the bot fails a step, teach that objective type; do not add a cheat.

### S099.03  Teach the bot operations 6 to 10   [MAX] [T2]
Goal:   bot2 wins each of operations 6-10 on Jawan on at least 14 of 20 unused seeds, 101 to 120, in 8 to 15 minutes.
Read:   tools/campaign.ts, src/core2/bot2.ts, docs/v2/MISSIONS.md
Change: src/core2/bot2.ts
Do:     1. Run node tools/campaign.ts --ops 6-10 --seeds 101-120 --level jawan --min-wins 14; list failures with death causes. 2. Improve the bot, not the mission: throw grenades at groups behind cover, use smoke to cross open ground, rescue without shooting near civilians. 3. Never give the bot knowledge a player lacks: it sees only what vision and sound give. 4. Rerun until it passes; record any operation that fails from a rules bug and fix that bug.
Check:  node tools/campaign.ts --ops 6-10 --seeds 101-120 --level jawan --min-wins 14
Expect: runs=20 each, wins 14+, 8-15 min
If stuck: Escort and hostage steps need the bot to wait for the follower.

### S099.04  Teach the bot operations 11 to 15   [MAX] [T2]
Goal:   bot2 wins each of operations 11-15 on Jawan on at least 14 of 20 unused seeds, 101 to 120, in 8 to 15 minutes.
Read:   tools/campaign.ts, src/core2/bot2.ts, docs/v2/MISSIONS.md
Change: src/core2/bot2.ts
Do:     1. Run node tools/campaign.ts --ops 11-15 --seeds 101-120 --level jawan --min-wins 14; list failures with death causes. 2. Improve the bot, not the mission: use stealth and the khukri at night, mind the cold, cut wires, use height. 3. Never give the bot knowledge a player lacks: it sees only what vision and sound give. 4. Rerun until it passes; record any operation that fails from a rules bug and fix that bug.
Check:  node tools/campaign.ts --ops 11-15 --seeds 101-120 --level jawan --min-wins 14
Expect: runs=20 each, wins 14+, 8-15 min
If stuck: For stealth steps, follow cover and wait for patrol backs.

### S099.05  Teach the bot operations 16 to 20   [MAX] [T2]
Goal:   bot2 wins each of operations 16-20 on Jawan on at least 14 of 20 unused seeds, 101 to 120, in 8 to 15 minutes.
Read:   tools/campaign.ts, src/core2/bot2.ts, docs/v2/MISSIONS.md
Change: src/core2/bot2.ts
Do:     1. Run node tools/campaign.ts --ops 16-20 --seeds 101-120 --level jawan --min-wins 14; list failures with death causes. 2. Improve the bot, not the mission: follow each boss's weakness, keep a launcher round for hard targets, retreat from shelling. 3. Never give the bot knowledge a player lacks: it sees only what vision and sound give. 4. Rerun until it passes; record any operation that fails from a rules bug and fix that bug.
Check:  node tools/campaign.ts --ops 16-20 --seeds 101-120 --level jawan --min-wins 14
Expect: runs=20 each, wins 14+, 8-15 min
If stuck: If a boss cannot be beaten with found ammunition, raise that loot, not bot health.

### S099.06  Win Akela Sher with the bot   [MAX] [T2]
Goal:   bot2 wins the royale on Rangroot on at least 3 of 20 unused seeds, 101 to 120, with matches of 9 to 15 minutes.
Read:   tools/campaign.ts, src/core2/bot2.ts, design2/royale.json, docs/v2/ROYALE.md
Change: src/core2/bot2.ts
Do:     1. Teach the bot to land at a medium place, loot, move ahead of the circle and fight from cover. 2. Avoid fights it cannot win: two or more squads or no armour in the open. 3. Run seeds 101 to 120; read the death causes and fix the commonest first. 4. Rerun.
Check:  node tools/campaign.ts --ops royale --seeds 101-120 --level rangroot --min-wins 3
Expect: runs=20, wins 3+, 9-15 min
If stuck: If matches end too fast, check the circle timings against design2/royale.json.

### S099.07  Write the balance and design comparison tables   [MAX] [T1]
Goal:   BALANCE.md holds wins, median minutes and top death cause for 20 operations and royale, plus measured ammunition, survival and loot beside design.
Read:   tools/campaign.ts, docs/v2/ECONOMY.md, design2/economy.json, docs/v2/BALANCE.md
Change: tools/campaign.ts, docs/v2/BALANCE.md, test/app2/balance.test.ts
Do:     1. Write the test "balance: tables are complete and flagged": rows 1 to 20 and royale with runs above 0; three measured tables, out-of-band flagged. 2. Per operation measure rounds obtainable over rounds to kill its enemies (1.6 to 3; own calibre under 1.3). 3. Time to die standing at 30 m on Jawan: 6.9 s one rifleman vest 0, 2.9 s three, 2.1 s five. Loot 0.7 finds a minute, 12 rounds each. 4. Flag any value 20% off design. Run seeds 101-120 and copy from out/campaign.json, never by hand.
Check:  npm run test:one -- "balance: tables are complete and flagged"
Expect: 1 pass, 0 fail
If stuck: Use the same seeds as the runner so the table repeats.

### S099.08  Put tuning knobs in one file   [MAX] [T1]
Goal:   Per-operation knobs in src/core2/data/knobs.ts change enemy numbers, damage, reaction and loot without touching mission files.
Read:   src/core2/world.ts, design2/difficulty.json, design2/economy.json, docs/v2/BALANCE.md
Change: src/core2/data/knobs.ts, src/core2/world.ts, test/app2/balance.test.ts
Do:     1. Write the test "balance: knobs scale one operation only": a knob of 0.8 numbers on operation 3 spawns fewer foes there and leaves operation 4 identical. 2. Fields: numbers, damage, reaction, ammo, medical; default 1; applied once in createWorld2 on top of difficulty. 3. Keep at least one of each required foe.
Check:  npm run test:one -- "balance: knobs scale one operation only"
Expect: 1 pass, 0 fail
If stuck: Foe count changes must not remove an objective's target.

### S099.09  Tune the outlying operations by knobs   [MAX] [T2]
Goal:   All 20 operations pass 14 of 20 on seeds 201 to 220 within 8 to 15 minutes, using knob changes only.
Read:   src/core2/data/knobs.ts, tools/campaign.ts, docs/v2/BALANCE.md
Change: src/core2/data/knobs.ts, docs/v2/BALANCE.md, test/golden2.test.ts
Do:     1. Run node tools/campaign.ts --ops 1-20 --seeds 201-220 --level jawan --min-wins 14. 2. Change one knob at a time in steps of 0.1, only for failing or flagged operations, within 0.7 to 1.4. 3. Beyond that the mission itself is wrong: note it in BALANCE.md. 4. Re-record golden2 only for operations whose knob changed and update the table.
Check:  node tools/campaign.ts --ops 1-20 --seeds 201-220 --level jawan --min-wins 14
Expect: 20 rows, runs=20, wins 14+
If stuck: A too-short mission needs more steps of waiting foes, not tougher ones.

### S099.10  Run the first thirteen odd cases   [MAX] [T1]
Goal:   Thirteen awkward moments are scripted and each ends in a sane state.
Read:   src/core2/step.ts, src/web/play2.ts, src/core2/checkpoint.ts
Change: src/core2/step.ts, src/web/play2.ts, test/app2/bash.test.ts
Do:     1. Write the test "bash: thirteen odd cases stay sane": 2. pause mid-roll, fold during a film, die while healing, drop everything, reload then swap, throw then die, last kill and death together. 3. Also: pick up at full bag, empty magazine no reserve, app switch at countdown, skip film at first frame, restart during replay, unfold with inventory open. 4. Fix each failure in the smallest place.
Check:  npm run test:one -- "bash: thirteen odd cases stay sane"
Expect: 1 pass, 0 fail
If stuck: Fold and app switch can be faked through the page events.

### S099.11  Run the other twelve odd cases   [MAX] [T1]
Goal:   Twelve more awkward moments are scripted and each ends in a sane state.
Read:   src/core2/step.ts, src/web/play2.ts, src/core2/royale/storm.ts
Change: src/core2/step.ts, src/web/play2.ts, test/app2/bash.test.ts
Do:     1. Write the test "bash: twelve more odd cases stay sane": 2. downed inside storm, surrender then grenade, checkpoint inside smoke, boss dies out of view, ally blocks a door, rope climb shot. 3. Also: storage full on save, change language mid-mission, two fingers on one button, resize 20 times, quit on death screen, airdrop outside map. 4. Fix each failure and keep golden2 passing.
Check:  npm run test:one -- "bash: twelve more odd cases stay sane"
Expect: 1 pass, 0 fail
If stuck: If a case cannot happen by the rules, assert that and count it.

### S099.12  Prove ground guns, purpose and film   [MAX] [T5]
Goal:   In the real game the intro can be skipped, the briefing states why with three steps or more, and guns are picked off the ground with no card choice.
Read:   src/core2/inventory.ts, src/core2/scenarios/index.ts, src/app2/brief2.ts, src/film/films/intro.ts
Change: src/core2/scenarios/, src/app2/brief2.ts, src/film/films/intro.ts, test/app2/asked.test.ts
Do:     1. Write the test "asked1: a gun comes off the ground, no card choice": in all 20 operations a gun is obtainable from ground or body; no card screen routes. 2. Write the test "asked1: every operation says why and has three steps": count 20, each with a why line and 3 or more steps. 3. Write the test "asked1: the intro is ninety seconds with acts and skip": 85 to 95 s, 3 or more acts, skip at frame 0 reaches play. 4. Each test uses the registered missions and film, never a test arena; fix what fails, in the operation scenario files too. 5. Register watch scenario "asked-ground" in src/web/scenes.ts: new game op01: intro from the start, Skip at 3 s, briefing 5 s, then walk to a ground gun; play camera. 6. Run npm run test:one -- "asked1:" first; all three must pass before the watch counts.
Check:  WATCH: npm run watch -- asked-ground 25; film shows Skip in every frame before second 3; briefing shows a why line and three steps; a gun leaves the ground, no cards
Expect: 3 tests pass; film, purpose, gun
If stuck: A test that loops over zero missions must fail; assert the count first.

### S099.13  Prove the hero dies, blocks and cuts   [MAX] [T1]
Goal:   In a real mission a careless soldier dies, the dhaal stops front bullets but not rear ones, and the khukri kills an unaware sentry silently.
Read:   src/core2/damage.ts, src/core2/shield.ts, src/core2/melee.ts, src/core2/scenarios/index.ts
Change: src/core2/damage.ts, src/core2/shield.ts, src/core2/melee.ts, test/app2/asked.test.ts
Do:     1. Write the test "asked2: standing in the open gets him killed": op01, no input, placed among its main fight group, ends lost on 8 of 10 seeds within 120 s. 2. Write the test "asked2: the dhaal blocks front only": ten front shots cost 0 hp, ten rear shots cost hp; 3 or more missions offer a dhaal. 3. Write the test "asked2: the khukri takes a sentry silently": op01 takedown kills; no other foe turns alert within 5 s. 4. Place the soldier with scripted inputs or a start point; never edit hp. Fix failures in the listed files.
Check:  npm run test:one -- "asked2:"
Expect: 3 pass, 0 fail
If stuck: If under three missions offer a dhaal, add it to their scenario files; that edit is allowed here.

### S099.14  Prove hiding, dodging and ammunition types   [MAX] [T1]
Goal:   In real missions hiding behind cover keeps him unseen, rolling takes less fire than standing, and all five special rounds can be found.
Read:   src/core2/los.ts, src/core2/roll.ts, src/core2/ammo.ts, src/core2/scenarios/index.ts
Change: src/core2/los.ts, src/core2/roll.ts, src/core2/scenarios/index.ts, test/app2/asked.test.ts
Do:     1. Write the test "asked3: crouched behind cover he stays unseen": in op01, 10 s crouched unseen; standing clear he is noticed. 2. Write the test "asked3: a roll is hit less than standing": 200 seeded shots from a mission rifleman; the rolling soldier is hit under half as often. 3. Write the test "asked3: all five special rounds can be found": each of five appears in a mission container, body or royale loot. 4. Use positions from mission data; fix what fails. Adding a round to a mission scenario file is allowed here.
Check:  npm run test:one -- "asked3:"
Expect: 3 pass, 0 fail
If stuck: Do not weaken the test numbers; fix the rule or the loot.

### S099.15  Give every map life and a fault-free Fold   [MAX] [T1]
Goal:   Every operation map holds moving life, op01 moves while the player waits, and the open Fold has square play with no screen faults.
Read:   src/core2/ai/routine.ts, src/render/field2/ambient.ts, src/app2/layout.ts, src/app2/menus.ts
Change: src/core2/scenarios/, src/render/field2/ambient.ts, src/app2/menus.ts, test/app2/asked.test.ts
Do:     1. Write the test "asked4: the world moves while he waits": 60 s idle in op01, two or more routine foes move and one ambient event fires. 2. Write the test "asked4: every operation map has moving life": count 20, each lists 3 or more ambient movers. 3. Write the test "asked4: the open Fold plays without a turn card": at 2176x1812 class is square, no upright card, ticks advance, 0 layout faults. 4. Add missing movers and routines in the operation scenario files; fix layout faults in the listed files.
Check:  npm run test:one -- "asked4:"
Expect: 3 pass, 0 fail
If stuck: Ambient rows come from phase 62; add rows to a map that has none.

### S099.16  Watch a lively open Fold   [MAX] [T5]
Goal:   On the open Fold a player who waits sees a full square screen with men and smoke or birds moving.
Read:   src/render/field2/ambient.ts, src/app2/layout.ts
Change: src/render/field2/ambient.ts, src/app2/layout.ts
Do:     1. Register watch scenario "asked-idle" in src/web/scenes.ts: op01 on the open Fold, no input for 30 s, play camera. 2. Watch it and compare the first, middle and last frames. 3. Fix what does not show, such as movers outside the camera or too small to see.
Check:  WATCH: npm run watch -- asked-idle 30 --size 2176x1812; play fills the square screen, no turn card, two or more men change place, smoke or birds move
Expect: alive, full screen
If stuck: Frames must differ in where men stand; a still picture fails.

### S099.17  Owner plays operations one to five and royale   [YOU] [T5]
Goal:   The owner has played operations 1 to 5 and three royale matches on his phone, and his answers are in BALANCE.md.
Read:   
Change: docs/v2/OWNER_FORM.md, docs/v2/BALANCE.md
Do:     1. Write docs/v2/OWNER_FORM.md first: ten numbered Hinglish questions, each with its knob (mushkil, goli, maut, wajah, mazaa, atka, button, awaaz, Akela Sher, dobara). 2. Run npm run build. Say: "Phone teda karke Operation 1 se 5 Jawan par khelo. Har mission ke baad form ke jawab yahan bhejo." 3. Say: "Fold ho to ek mission khule Fold par khelo, aur batao poori screen bhari ya nahi." 4. Say: "Phir Akela Sher ke teen match. Har match ka rank, kitni der, kaise mare, ek-ek line." 5. Paste his words unchanged under "Owner 1-5" and "Owner royale" in BALANCE.md.
Check:  YOU: the owner has pasted answers for operations 1 to 5 and three matches
Expect: 5 missions, 3 matches answered
If stuck: If he stops early, record what he finished and why he stopped.

### S099.18  Turn his first answers into changes   [MAX] [T1]
Goal:   Every complaint from operations 1 to 5 and the matches has a knob change or a fix, listed beside it.
Read:   docs/v2/BALANCE.md, docs/v2/OWNER_FORM.md, src/core2/data/knobs.ts
Change: src/core2/data/knobs.ts, docs/v2/BALANCE.md, design2/screens.json, test/app2/balance.test.ts
Do:     1. Write the test "balance: every owner complaint has an action": each row under "Owner actions" has complaint, change, file. 2. The test also fails with zero rows unless his pasted words say there was no complaint. 3. Map by the form's knob table; button complaints change design2/screens.json; bugs get a fix and a test. 4. Rerun the campaign runner for touched operations and keep them in band. 5. If he asked for something outside the plan, list it as not done with the reason.
Check:  npm run test:one -- "balance: every owner complaint has an action"
Expect: 1 pass, 0 fail
If stuck: His experience beats the bot's numbers when they disagree.

### S099.19  Owner plays operations six to twenty   [YOU] [T5]
Goal:   The owner has played operations 6 to 20, in as many sittings as he likes, and his answers are recorded.
Read:   
Change: docs/v2/BALANCE.md
Do:     1. Give him a fresh out/sherdil.html. Say: "Ab Operation 6 se 20 khelo, jitni baithak me chaho. Har mission ke baad wahi form." 2. Say: "Jo film ya scene aaye use dekho. Atak jao to mission number aur kya hua likho, screenshot ho to bhejo." 3. Paste each batch under "Owner 6-20" in BALANCE.md and fix blockers before he continues.
Check:  YOU: the owner has pasted answers for operations 6 to 20
Expect: ops 6-20 answered
If stuck: If one mission blocks him, unlock the next and record the block.

### S099.20  Apply the later answers   [MAX] [T1]
Goal:   Every complaint from operations 6 to 20 has an action row with a change or a stated reason, and the bot still passes all twenty.
Read:   docs/v2/BALANCE.md, src/core2/data/knobs.ts, tools/campaign.ts
Change: src/core2/data/knobs.ts, docs/v2/BALANCE.md, test/golden2.test.ts, test/app2/balance.test.ts
Do:     1. Write the test "balance: operations 6 to 20 each have action rows": every operation 6 to 20 has answers, and each complaint a row with change or reason. 2. Add the rows under "Owner actions"; "no complaint" is a row only if his words say so. 3. Fix blockers and unclear objectives first, then difficulty, then taste; re-record golden2 where rules data changed. 4. Run node tools/campaign.ts --ops 1-20 --seeds 201-220 --level jawan --min-wins 14.
Check:  npm run test:one -- "balance: operations 6 to 20 each have action rows"
Expect: 1 pass, 0 fail
If stuck: If his difficulty wish breaks the bot floor, keep his wish and note it.

### S099.21  Make the scorecard demand real evidence   [STD] [T1]
Goal:   tools/score.ts counts a criterion only with an existing test, a committed capture or a dated owner quote, never baseline or partial.
Read:   tools/score.ts, docs/v2/SCORE.md, design2/scorecard.json
Change: tools/score.ts, docs/v2/SCORE.md, test/app2/score.test.ts
Do:     1. Write the test "score: a line without real evidence does not count": missing test, missing file, out/ path, baseline, partial and empty quote are rejected. 2. Accept: test "name" found under test/, a committed file such as docs/evidence/ID.png, or owner "words" with a date. 3. The same test counts three good lines. Print each rejected id with its reason. 4. Run npm run score; old baseline lines must now show as unmet.
Check:  npm run test:one -- "score: a line without real evidence does not count"
Expect: 1 pass, 0 fail
If stuck: Captures under out/ may be absent later: accept a path recorded in a phase evidence.md.

### S099.22  Collect openable evidence for finished criteria   [MAX] [T1]
Goal:   Every counted line in SCORE.md opens in a clean checkout, including new proof for the 19 baseline criteria.
Read:   docs/v2/SCORECARD.md, docs/v2/SCORE.md, tools/score.ts, test/app2/score.test.ts
Change: docs/v2/SCORE.md, docs/evidence/, test/app2/score.test.ts
Do:     1. Write the test "score: every counted line opens in a clean checkout": each path is committed, each test name exists, counted is above 0. 2. Go through all 90 factors and the 19 baseline lines; run npm run test:all once for test names that prove whole sentences. 3. For looks, motion and sound capture again on this build, check it, and copy the sheet or clip to docs/evidence/. 4. Leave unproven and owner-only criteria unwritten.
Check:  npm run test:one -- "score: every counted line opens in a clean checkout"
Expect: 1 pass, 0 fail
If stuck: A test that proves half a sentence does not count.

### S099.23  Owner judges what only he can   [YOU] [T5]
Goal:   The criteria that need a human's feel are answered yes or no by the owner.
Read:   
Change: docs/v2/SCORE.md
Do:     1. List up to 25 unmet feel criteria as short Hinglish yes/no questions, numbered with their ids. 2. Say: "Ye sawaal sirf aap bata sakte ho. Har number ke aage haan ya nahi likhiye. Shak ho to nahi likhiye." 3. Write an owner: evidence line only for each haan, quoting his reply and the date.
Check:  YOU: the owner has answered each listed question haan or nahi
Expect: each question answered
If stuck: A nahi stays unmet; do not argue it into a yes.

### S099.24  Report the count and every unmet criterion   [MAX] [T1]
Goal:   npm run score prints met / 360 and lists every unmet criterion with what it needs, against the target of 288.
Read:   tools/score.ts, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: tools/score.ts, docs/v2/SCORE.md, test/app2/score.test.ts
Do:     1. Write the test "score: the report names every unmet criterion": met plus unmet ids equal 360, no overlap, each unmet printed with a need. 2. Add a "Gaps" section to SCORE.md: id, what is missing, size (chhota, medium, bada). tools/score.ts prints it. 3. Close any chhota gap you can prove now, then run npm run score and copy its output to evidence.md. 4. Tell the owner the true total in two Hinglish lines, even if under 288.
Check:  npm run test:one -- "score: the report names every unmet criterion"
Expect: 1 pass, 0 fail
If stuck: Under 288 is a fact to report, never a reason to add unproven lines.

### S099.25  Phase gate: Poora khel bot se, phir tumse   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S099/spec.md, specs/S099/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S099/tasks.md, docs/v2/SCORE.md, specs/S099/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
