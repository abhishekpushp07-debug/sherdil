Converged 2026-12-22

# P081 Medals: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P081.01 [SOL] [T1] Load the medal table with typed ids
- [x] P081.02 [ASTRA] [T0] Define the facts that medals are checked against
- [x] P081.03 [ASTRA] [T1] Add star-kind counters to the save totals (repaired)
- [x] P081.04 [SOL] [T1] Record quick and healthy missions at run end
- [x] P081.05 [ASTRA] [T3] Expose which stars a run earned
- [x] P081.06 [SOL] [T1] Track carrying hits and Roshni pickups
- [x] P081.07 [SOL] [T1] Build run facts from a finished world
- [x] P081.08 [SOL] [T1] Write check() with the mission win medals
- [x] P081.09 [SOL] [T1] Add the four total-star medals
- [x] P081.10 [SOL] [T1] Add total kill and single-run kill medals
- [x] P081.11 [SOL] [T1] Add the enemy-kind total medals
- [x] P081.12 [SOL] [T1] Add the health medals
- [x] P081.13 [SOL] [T1] Add the ten-mission star medals
- [x] P081.14 [SOL] [T1] Add the weapon medals
- [x] P081.15 [SOL] [T1] Add the squad medals
- [x] P081.16 [SOL] [T1] Add the mission challenge medals
- [x] P081.17 [SOL] [T1] Add the Endless time medals
- [x] P081.18 [SOL] [T1] Add the claim and tribute medals
- [x] P081.19 [SOL] [T1] Add the three date medals by IST date
- [x] P081.20 [ASTRA] [T1] Award medals and pay coins once
- [x] P081.21 [ASTRA] [T1] Call award at run end, claim and tribute
- [x] P081.27 [SOL] [T1] Verify the mission journal uses the final tracked run
- [x] P081.22 [SOL] [T1] Compute progress for each medal bar
- [x] P081.26 [SOL] [T1] Localize all medal names and conditions
- [x] P081.28 [SOL] [T1] Keep the three medal translations in the offline design export
- [x] P081.23 [SOL] [T5] Draw the two-column medal grid (repaired)
- [x] P081.24 [SOL] [T5] Draw medal icons by code (repaired)
- [x] P081.29 [SOL] [T1] Distinguish a medal tap from a scrolling gesture
- [x] P081.30 [SOL] [T1] Explain each medal in large type with its one-time coin reward
- [x] P081.31 [SOL] [T1] Open and close medal details without losing the scroll position
- [x] P081.32 [SOL] [T1] Read carry state before the contiguous replay and simulation calls
- [x] P081.25 [SOL] [T2] Phase gate: confirm phase 81 is complete

### P081.01  Load the medal table with typed ids   [SOL] [T1]
Goal:   src/app/medals.ts exposes all 46 medals from the design file with a typed id, name, condition and coins.
Read:   design/medals.json
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write the test "medals table: 46 unique ids and positive coins". 2. Add MedalId as a string union of the ids in design/medals.json. 3. Export MEDALS typed as readonly rows with id, name, how and coins, read from the JSON file. 4. Make the test compare the union's id list against the file, in the same order.
Check:  npm run test:one -- "medals table: 46"
Expect: 1 pass, 0 fail
If stuck: JSON imports may need an import attribute with type json; follow how other design files are imported.

### P081.02  Define the facts that medals are checked against   [ASTRA] [T0]
Goal:   A discriminated union describes each moment that can earn a medal: run end, daily claim and tribute read.
Read:   src/core/types.ts, design/medals.json, src/app/medals.ts
Change: src/app/medals.ts
Do:     1. Add MedalFacts with kind 'run', 'claim' or 'tribute'. 2. For 'run' list mission, won, seconds, kills, byKind, hurtBy, damageTaken, hpLeft, stars, quick, healthy, leaks and today. 3. Also list weapon levels, saathi kinds, saathi level, carry hits and Roshni pickups. 4. Add a runFacts(overrides) helper returning a harmless lost run, for tests.
Check:  npm run typecheck
Expect: exit code 0
If stuck: Reuse the core types EnemyKind, HurtBy, WeaponId and SaathiKind; do not copy their member lists.

### P081.03  Add star-kind counters to the save totals   [ASTRA] [T1]
Goal:   The save remembers which missions have ever earned the quick star and the healthy star, and old saves still load.
Read:   src/app/save.ts, docs/SAVE_FORMAT.md
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Verify an old save with missing marks yields two empty mission lists. 2. Derive quickMissions and healthyMissions in campaign order from the existing marks field documented in SAVE_FORMAT.md. 3. Preserve the current save schema and previous progress.
Check:  npm run test:one -- "medals save: an old"
Expect: 1 pass, 0 fail
If stuck: The game is unreleased, so defaults are enough; do not write a migration step.

### P081.04  Record quick and healthy missions at run end   [SOL] [T1]
Goal:   Counting a won run adds its mission id once to each star list it earned.
Read:   src/app/medals.ts, src/app/save.ts
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write the test "medals count: the same mission is recorded only once". 2. Add countRun(save, facts) returning a new save with the two lists updated. 3. Only a won run with quick or healthy true adds the mission id. 4. Leave kills and byKind totals alone; phase 16 already updates them.
Check:  npm run test:one -- "medals count: the same"
Expect: 1 pass, 0 fail
If stuck: Return a new object; the caller still holds the old save.

### P081.05  Expose which stars a run earned   [ASTRA] [T3]
Goal:   stars() works through an exported starFlags(world) with every golden result unchanged.
Read:   src/core/sim.ts, test/core.test.ts
Change: src/core/sim.ts
Do:     1. Add starFlags(world) returning quick and healthy, both false unless the world is won. 2. Rewrite stars() to use starFlags so the rule lives in one place. 3. Change nothing else in the file. 4. Run npm run typecheck, then the golden check.
Check:  npm run test:golden
Expect: golden test passes with no re-record
If stuck: Survive and hold missions judge quick by kills; all others judge it by time.

### P081.06  Track carrying hits and Roshni pickups   [SOL] [T1]
Goal:   A small pure tracker counts hits taken while carrying and Roshni Gola pickups from each tick's events.
Read:   src/core/types.ts, src/app/medals.ts
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write the test "medals tracker: a hurt counts only while carrying", also counting one roshni pickup. 2. Add newTracker() and track(tracker, events, carrying) returning a new tracker. 3. Count 'hurt' events when carrying is true. 4. Count 'pickup' events whose kind is 'roshni'.
Check:  npm run test:one -- "medals tracker: a hurt"
Expect: 1 pass, 0 fail
If stuck: Read carrying after the step and before events are cleared.

### P081.07  Build run facts from a finished world   [SOL] [T1]
Goal:   factsFromWorld turns a finished world, the tracker and today's date into the run facts.
Read:   src/app/medals.ts, src/core/sim.ts, src/core/types.ts
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write the test "medals facts: copies kills, hurt sources and weapon levels", also checking quick, healthy and today. 2. Add factsFromWorld(world, tracker, today) using starFlags and stars from the core. 3. Copy mission id, stats, hp, leaks, weapon levels, saathi kinds and saathi level. 4. Take today as a YYYY-MM-DD string argument; never read the clock here.
Check:  npm run test:one -- "medals facts: copies"
Expect: 1 pass, 0 fail
If stuck: Use createWorld in the test and set fields by hand; do not simulate a whole run.

### P081.08  Write check() with the mission win medals   [SOL] [T1]
Goal:   check(save, facts) returns unearned win medals: pehli_jeet, sher_choti, tilak and do_kandhe.
Read:   src/app/medals.ts, design/medals.json
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write eight tests "medals wins: <id>", one earning and one not-yet case for each of the four ids. 2. Add pure check(save, facts) returning MedalId values not already in save.medals. 3. Add a rule function per medal in a record keyed by MedalId, partial for now. 4. Rules: any win, mission 10, mission 20 and mission 14.
Check:  npm run test:one -- "medals wins:"
Expect: 8 pass, 0 fail
If stuck: A lost run must earn none of these.

### P081.09  Add the four total-star medals   [SOL] [T1]
Goal:   check() returns taare_15, taare_30, taare_45 and taare_60 exactly when the rule in the design table is met.
Read:   src/app/medals.ts, design/medals.json
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write tests named "medals taare: <id>", one earning case and one not-yet case for each of taare_15, taare_30, taare_45 and taare_60. 2. Sum the values of save.stars for missions 1 to 20. 3. Compare the sum with 15, 30, 45 and 60 on run facts.
Check:  npm run test:one -- "medals taare:"
Expect: every named test passes, 0 fail
If stuck: The save passed in already includes this run's stars.

### P081.10  Add total kill and single-run kill medals   [SOL] [T1]
Goal:   check() returns dher_100, dher_1000, dher_5000, dher_20000, dher_run_500 and dher_run_1000 exactly when the rule in the design table is met.
Read:   src/app/medals.ts, design/medals.json
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write tests named "medals dher: <id>", one earning case and one not-yet case for each of dher_100, dher_1000, dher_5000, dher_20000, dher_run_500 and dher_run_1000. 2. Use save.totals.kills for the four total medals. 3. Use facts.kills for the two single-run medals.
Check:  npm run test:one -- "medals dher:"
Expect: every named test passes, 0 fail
If stuck: save.totals already includes this run; adding facts.kills again double counts.

### P081.11  Add the enemy-kind total medals   [SOL] [T1]
Goal:   check() returns bunker_20, sniper_50, top_30, drone_100, bhaari_100, tez_300 and boss_5 exactly when the rule in the design table is met.
Read:   src/app/medals.ts, design/medals.json
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write tests named "medals kind: <id>", one earning case and one not-yet case for each of bunker_20, sniper_50, top_30, drone_100, bhaari_100, tez_300 and boss_5. 2. Read counts from save.totals.byKind for bunker, sniper, top, drone, bhaari, tez and boss. 3. Keep the seven thresholds in one small table inside medals.ts.
Check:  npm run test:one -- "medals kind:"
Expect: every named test passes, 0 fail
If stuck: Drones shot down and gun crews are the kinds drone and top.

### P081.12  Add the health medals   [SOL] [T1]
Goal:   check() returns bina_kharonch and ek_saans exactly when the rule in the design table is met.
Read:   src/app/medals.ts, design/medals.json
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write tests named "medals health: <id>", one earning case and one not-yet case for each of bina_kharonch and ek_saans. 2. bina_kharonch needs a win with damageTaken equal to zero. 3. ek_saans needs a win with hpLeft at 10 or less.
Check:  npm run test:one -- "medals health:"
Expect: every named test passes, 0 fail
If stuck: A lost run has hpLeft zero and must not earn ek_saans.

### P081.13  Add the ten-mission star medals   [SOL] [T1]
Goal:   check() returns sehatmand_10, tezi_10 and teen_taare_10 exactly when the rule in the design table is met.
Read:   src/app/medals.ts, design/medals.json, src/app/save.ts
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write tests named "medals stars: <id>", one earning case and one not-yet case for each of sehatmand_10, tezi_10 and teen_taare_10. 2. Use the lengths of totals.healthyMissions and totals.quickMissions for the first two. 3. Count missions whose save.stars value is 3 for teen_taare_10.
Check:  npm run test:one -- "medals stars:"
Expect: every named test passes, 0 fail
If stuck: Count missions, not runs; repeating one mission ten times earns nothing.

### P081.14  Add the weapon medals   [SOL] [T1]
Goal:   check() returns insas_8, teen_ustaad and sirf_insas exactly when the rule in the design table is met.
Read:   src/app/medals.ts, design/medals.json, src/core/data/arsenal.ts
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write tests named "medals weapon: <id>", one earning case and one not-yet case for each of insas_8, teen_ustaad and sirf_insas. 2. insas_8 needs INSAS level 8; teen_ustaad needs any three weapons at level 8. 3. sirf_insas needs a win with every other weapon level at zero.
Check:  npm run test:one -- "medals weapon:"
Expect: every named test passes, 0 fail
If stuck: The first two count even when the run is lost.

### P081.15  Add the squad medals   [SOL] [T1]
Goal:   check() returns poori_toli, toli_5 and akela exactly when the rule in the design table is met.
Read:   src/app/medals.ts, src/app/toli.ts, design/medals.json
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write tests "medals toli: <id>", one earning and one not-yet case for each of poori_toli, toli_5 and akela. 2. Use toliNow and toliOnWin from toli.ts; add no second rule for these three ids. 3. Put them behind the three medal rules so phase 39's direct calls are not paid twice.
Check:  npm run test:one -- "medals toli:"
Expect: every named test passes, 0 fail
If stuck: Phase 39 already decided toli_5 needs squad level 5 and at least one saathi.

### P081.16  Add the mission challenge medals   [SOL] [T1]
Goal:   check() returns kandha, pul_band, patthar_se_bache, andhere_ka_raja and ghere_se_bahar exactly when the rule in the design table is met.
Read:   src/app/medals.ts, design/medals.json, src/core/data/missions.ts
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write tests named "medals challenge: <id>", one earning case and one not-yet case for each of kandha, pul_band, patthar_se_bache, andhere_ka_raja and ghere_se_bahar. 2. All need a win: kandha mission 4 with no carry hits, andhere_ka_raja mission 5 with no Roshni. 3. ghere_se_bahar is mission 7 with no shell damage; patthar_se_bache is a climb mission with no rock damage. 4. pul_band is a hold mission with zero leaks; read objective kinds from the mission table.
Check:  npm run test:one -- "medals challenge:"
Expect: every named test passes, 0 fail
If stuck: Endless is mission 21; it must earn none of these.

### P081.17  Add the Endless time medals   [SOL] [T1]
Goal:   check() returns endless_5, endless_10 and endless_20 exactly when the rule in the design table is met.
Read:   src/app/medals.ts, design/medals.json
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write tests named "medals endless: <id>", one earning case and one not-yet case for each of endless_5, endless_10 and endless_20. 2. Require mission 21 from the run facts. 3. Require seconds of at least 300, 600 and 1200.
Check:  npm run test:one -- "medals endless:"
Expect: every named test passes, 0 fail
If stuck: Endless ends in a loss, so do not require won.

### P081.18  Add the claim and tribute medals   [SOL] [T1]
Goal:   check() returns roz_7, roz_30 and shraddhanjali exactly when the rule in the design table is met.
Read:   src/app/medals.ts, design/medals.json
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write tests named "medals other: <id>", one earning case and one not-yet case for each of roz_7, roz_30 and shraddhanjali. 2. On claim facts, compare save.daily.claims with 7 and 30. 3. shraddhanjali is earned by tribute facts only.
Check:  npm run test:one -- "medals other:"
Expect: every named test passes, 0 fail
If stuck: The claim facts arrive after save.daily.claims has been raised.

### P081.19  Add the three date medals by IST date   [SOL] [T1]
Goal:   A run finished on 15 August, 26 January or 26 July by Indian date earns that medal, and all 46 ids have rules.
Read:   src/app/medals.ts, src/platform/clock.ts, design/medals.json
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write tests "medals date: <id>" with an earning and a not-yet case for azaadi, gantantra and vijay_diwas. 2. Compare the month and day part of facts.today. 3. Write the test "medals date: every id has a rule". 4. Make the rules record complete, so the compiler lists any missing id.
Check:  npm run test:one -- "medals date:"
Expect: 7 pass, 0 fail
If stuck: facts.today must come from the IST helper in clock.ts, not from the phone's local date.

### P081.20  Award medals and pay coins once   [ASTRA] [T1]
Goal:   award() stores each new medal with its date, adds its coins once, and returns the list for display.
Read:   src/app/medals.ts, src/app/save.ts
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write the test "medals pay: the same medal is never paid twice". 2. Add award(save, facts, today) returning save and earned ids. 3. Set save.medals[id] to today and add the table's coins to save.coins. 4. Never overwrite an existing medal date.
Check:  npm run test:one -- "medals pay: the same"
Expect: 1 pass, 0 fail
If stuck: Apply coins and date in the same new object so a crash cannot split them.

### P081.21  Call award at run end, claim and tribute   [ASTRA] [T1]
Goal:   At run end medals are counted and awarded once, and main.ts also covers tracking, tribute and claim.
Read:   src/app/medals.ts, src/web/main.ts, test/app/medals.test.ts
Change: src/app/medals.ts, src/web/main.ts, test/app/medals.test.ts
Do:     1. Write the test "medals wiring: run end counts then awards", also reading main.ts for track, settleMedals and awardClaim. 2. Add settleMedals (countRun then award) and awardClaim (award with claim facts, for phase 82) in medals.ts. 3. In main.ts track each tick, reset per run, call settleMedals after applyResult, then write the save once. 4. Call award with tribute facts when the tribute ends, and play the medal sound when earned.
Check:  npm run test:one -- "medals wiring: run end"
Expect: 1 pass, 0 fail
If stuck: If run end lives outside src/web/main.ts, stop and report that file.

### P081.22  Compute progress for each medal bar   [SOL] [T1]
Goal:   medalProgress(save, id) returns have and need for counting medals, and null for one-run feats.
Read:   src/app/medals.ts, design/medals.json
Change: src/app/medals.ts, test/app/medals.test.ts
Do:     1. Write the test "medals progress: kills and stars are capped at need", also expecting null for a one-run feat. 2. Add medalProgress returning have and need, or null. 3. Cover star totals, kill totals, kind totals, mission counts and daily claims. 4. Cap have at need; an earned medal shows full.
Check:  npm run test:one -- "medals progress: kills"
Expect: 1 pass, 0 fail
If stuck: Reuse the thresholds the rules use; do not type the numbers twice.

### P081.23  Draw the two-column medal grid   [SOL] [T5]
Goal:   The medals screen lists all medals in two columns with name, condition or date, and a progress bar, and scrolls.
Read:   src/app/medals.ts, src/app/screens.ts, design/screens.json
Change: src/app/medals-screen.ts, src/web/main.ts, test/app/medals-screen.test.ts
Do:     1. Draw cells of 310 by 120 in the list box of screen id medals. 2. Earned cells are coloured and show the date; others are grey with the condition and bar. 3. Scroll by dragging, clamped at both ends. 4. In main.ts register this screen so the home Medal button opens it and Back returns home.
Check:  LOOK: run npm run build, open out/sher-choti.html, tap Medal, and see two columns of grey cells with bars.
Expect: the grid shows two columns and scrolls to the last medal
If stuck: Clip drawing to the list box so cells do not cover the title or Back button.

### P081.24  Draw medal icons by code   [SOL] [T5]
Goal:   Each cell shows a small drawn badge whose shape tells the medal's family.
Read:   src/render/draw.ts, src/app/medals-screen.ts
Change: src/app/medals-screen.ts, src/render/medal-icon.ts, test/app/medals-screen.test.ts
Do:     1. Add drawMedalIcon(ctx, x, y, family, earned) using disc, box and line only. 2. Use a star, target, shield, weapon, squad, clock and calendar shape, chosen by id prefix. 3. Use gold colours when earned and grey when not. 4. Call it at the left of every grid cell.
Check:  LOOK: open out/sher-choti.html after npm run build, tap Medal, and see a drawn badge in every cell.
Expect: every cell has an icon and none overlaps its text
If stuck: No image files; the project draws everything by code.

### P081.25  Phase gate: confirm phase 81 is complete   [SOL] [T2]
Goal:   Every success line of phase 81 points at code or a test, and tasks.md says Converged.
Read:   specs/P081/spec.md, specs/P081/tasks.md
Change: specs/P081/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, mark the phase Converged with today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

### P081.27  Verify the mission journal uses the final tracked run   [SOL] [T1]
Goal:   Keep the mission journal linked to the tracker.
Read:   test/app/brief.test.ts
Change: test/app/brief.test.ts
Do:     Verify the browser sends the final world into medal settlement before saving the journal.
Check:  npm run test:one -- "brief: app records"
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P081.26  Localize all medal names and conditions   [SOL] [T1]
Goal:   Show every medal title and condition in all three languages.
Read:   src/core/data/medal-strings.ts, src/core/data/strings.ts, test/app/medals-screen.test.ts
Change: src/core/data/medal-strings.ts, src/core/data/strings.ts, test/app/medals-screen.test.ts
Do:     Add one name and one condition for each medal and verify the text table.
Check:  npm run test:one -- "medals screen: all medal words"
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P081.28  Keep the three medal translations in the offline design export   [SOL] [T1]
Goal:   Keep localized medals available in exported data.
Read:   design/data.json
Change: design/data.json
Do:     Check that each translation matches its authored row.
Check:  npm run validate
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P081.29  Distinguish a medal tap from a scrolling gesture   [SOL] [T1]
Goal:   Separate touch and scrolling inside the clipped list.
Read:   src/app/medals-screen.ts, test/app/medals-screen.test.ts
Change: src/app/medals-screen.ts, test/app/medals-screen.test.ts
Do:     Distinguish a medal tap from a scrolling gesture.
Check:  npm run test:one -- "medals inspect: taps follow"
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P081.30  Explain each medal in large type with its one-time coin reward   [SOL] [T1]
Goal:   Allow the player to read the full condition on a small screen.
Read:   src/app/medals-screen.ts, test/app/medals-screen.test.ts
Change: src/app/medals-screen.ts, test/app/medals-screen.test.ts
Do:     Explain each medal in large type with its one-time coin reward.
Check:  npm run test:one -- "medals detail: show"
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P081.31  Open and close medal details without losing the scroll position   [SOL] [T1]
Goal:   Keep the viewed row in place while opening and closing a detail.
Read:   src/web/main.ts
Change: src/web/main.ts
Do:     Open and close medal details without losing the scroll position.
Check:  LOOK: Check the last award on a narrow screen and return to the list.
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

## Verification

- test/app/medals.test.ts exercises an earning case and a near miss for every id, with Indian midnight boundaries. The golden mission checks still match all 20 missions.
- The payout test covers first dates, repeat settlement and a refused wallet change. A browser run started with 950 coins, tapped early, then read the tribute and received 50 once. Reopening the game, viewing the award and returning home all left 1,000.
- medalProgress uses the same counters as the award rules. test/app/medals-screen.test.ts checks clipping, earned dates, bar widths, seven badge silhouettes and enlarged conditions. Inspected 46 cards in three languages. At 360 × 640 the last row was reachable by touch drag, wheel and keyboard.
- Legacy saves already carry optional per-mission bonus marks. The older-save test verifies empty lists when missing and preserves existing progress. The claim hook is exercised through awardClaim. The daily button and browser integration follow in P082.

### P081.32  Read carry state before the contiguous replay and simulation calls   [SOL] [T1]
Goal:   Record the input and use it directly in the simulation while keeping the pre-step carrying flag.
Read:   src/web/main.ts, test/app/medals.test.ts
Change: src/web/main.ts, test/app/medals.test.ts
Do:     Read carrying before recording and check both observers.
Check:  node --test --test-name-pattern="replay: the prototype|medals wiring:" test/app/replay.test.ts test/app/medals.test.ts
Expect: Both observers pass
If stuck: Keep the same indicators in both game views.
