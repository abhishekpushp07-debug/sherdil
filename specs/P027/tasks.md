Converged 2026-12-22

# P027 Progress and unlocks: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P027.01 [SOL] [T1] Start applyResult as a pure function
- [x] P027.02 [SOL] [T1] Store stars on a win
- [x] P027.03 [SOL] [T1] Keep the highest stars
- [x] P027.04 [SOL] [T1] Ignore stars on a loss
- [x] P027.05 [SOL] [T1] Record best time and kills
- [x] P027.06 [SOL] [T1] Record the longest Endless run
- [x] P027.07 [SOL] [T1] List won missions and total stars
- [x] P027.08 [SOL] [T1] Build the loadout from the save
- [x] P027.09 [SOL] [T1] Start missions with the saved loadout (repaired)
- [x] P027.10 [SOL] [T1] Report mission unlocks on first win
- [x] P027.11 [SOL] [T1] Unlock nothing on a replay
- [x] P027.12 [SOL] [T1] Report star unlocks
- [x] P027.13 [SOL] [T1] Add the mission and part two gates (repaired)
- [x] P027.14 [SOL] [T1] Add the Endless gate
- [x] P027.15 [SOL] [T1] Use the gates in menus
- [x] P027.26 [SOL] [T1] Exercise the Part 2 prerequisite in mission briefings
- [x] P027.27 [SOL] [T1] Protect the save flush ordering through the progression change
- [x] P027.16 [SOL] [T1] Save progress when a mission ends
- [x] P027.17 [SOL] [T1] Queue the unlock popups
- [x] P027.18 [SOL] [T1] Give each unlock its words
- [x] P027.19 [SOL] [T1] Draw the unlock popup
- [x] P027.20 [SOL] [T5] Show popups over the win screen
- [x] P027.21 [SOL] [T1] Replay the campaign at one star (repaired)
- [x] P027.22 [SOL] [T1] Replay Part 2 at one star (repaired)
- [x] P027.23 [SOL] [T1] Replay the campaign at three stars (repaired)
- [x] P027.24 [SOL] [T1] Prove stars never go down (repaired)
- [x] P027.25 [SOL] [T2] Phase gate: converge phase 27

### P027.01  Start applyResult as a pure function   [SOL] [T1]
Goal:   applyResult returns a new save and an empty unlock list without touching the old save.
Read:   src/app/save.ts, src/core/types.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: apply returns a new save and leaves the old one". 2. Assert the old save is unchanged and the unlocked list is empty. 3. Add the Unlock union with kinds weapon, passive, saathi and mode. 4. Add applyResult(save, run: RunResult) returning save and unlocked, copying every nested record it will change.
Check:  npm run test:one -- "progress: apply returns"
Expect: 1 pass, 0 fail.
If stuck: If zero tests run, the test:one script does not include test/app; stop and report it.

### P027.02  Store stars on a win   [SOL] [T1]
Goal:   A won mission stores its stars in the new save.
Read:   src/app/progress.ts, src/app/save.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: a win stores its stars". 2. When run.won is true, set stars for run.mission to run.stars. 3. Use newSave from save.ts as the starting save in every test of this file. 4. Leave coins and totals alone; phase 30 handles them.
Check:  npm run test:one -- "progress: a win stores"
Expect: 1 pass, 0 fail.
If stuck: Mission ids are numbers, so keys of the stars record are read back as numbers only if converted.

### P027.03  Keep the highest stars   [SOL] [T1]
Goal:   A weaker later win never lowers the stored stars.
Read:   src/app/progress.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: a weaker win keeps the higher stars". 2. Store the larger of the old value and run.stars, treating a missing value as 0. 3. Check both directions in the test: 3 then 1, and 1 then 3.
Check:  npm run test:one -- "progress: a weaker win"
Expect: 1 pass, 0 fail.
If stuck: A missing record is undefined, and comparing with undefined silently gives the wrong number.

### P027.04  Ignore stars on a loss   [SOL] [T1]
Goal:   A lost run changes no stars and unlocks nothing.
Read:   src/app/progress.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: a loss changes no stars and unlocks nothing". 2. Return early for stars and unlocks when run.won is false. 3. Still pass the save through as a new object so callers can treat both paths alike. 4. Use a lost result for a mission that already has stars.
Check:  npm run test:one -- "progress: a loss changes"
Expect: 1 pass, 0 fail.
If stuck: A loss on a mission already won must keep it won.

### P027.05  Record best time and kills   [SOL] [T1]
Goal:   The save applyResult returns keeps the shorter time and the higher kills of won runs.
Read:   src/app/progress.ts, src/app/save.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: best keeps the better run" with two wins and then a loss. 2. On a win only, apply recordBest from save.ts to run.mission, run.seconds and run.kills. 3. Assert the first win creates the entry and the second keeps each better number. 4. Assert the later loss leaves the entry unchanged.
Check:  npm run test:one -- "progress: best keeps"
Expect: 1 pass, 0 fail.
If stuck: recordBest already exists in save.ts, so a second rule here would disagree with it.

### P027.06  Record the longest Endless run   [SOL] [T1]
Goal:   An Endless run stores the longest time survived.
Read:   src/app/progress.ts, src/app/save.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: endless keeps the longest time". 2. For run.mission equal to ENDLESS.id, set endlessBest to the larger of old and run.seconds. 3. Do this even though Endless always ends in a loss. 4. Do not write stars for Endless.
Check:  npm run test:one -- "progress: endless keeps"
Expect: 1 pass, 0 fail.
If stuck: The loss early return from pocket 4 must not skip the Endless time.

### P027.07  List won missions and total stars   [SOL] [T1]
Goal:   Two helpers read the won missions and the star total from a save.
Read:   src/app/progress.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: won ids and total come from stars". 2. Add wonIds(save) returning mission ids with at least 1 star. 3. Add totalStars(save) summing all stored stars. 4. Test an empty save, which gives an empty list and 0.
Check:  npm run test:one -- "progress: won ids"
Expect: 1 pass, 0 fail.
If stuck: A stored 0 means not won, so filter on the value and not on the key.

### P027.08  Build the loadout from the save   [SOL] [T1]
Goal:   The save alone decides which weapons, passives and saathi the cards may offer.
Read:   src/app/progress.ts, src/core/data/missions.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: a new save offers INSAS only". 2. Add loadoutForSave(save) calling loadoutFor(wonIds(save), totalStars(save)) from the core. 3. Add a second assert: stars on mission 1 adds lmg. 4. Also assert that the new save gives no passives and no saathi at all.
Check:  npm run test:one -- "progress: a new save"
Expect: 1 pass, 0 fail.
If stuck: Do not copy the reward table into app code; the core function already holds it, and a second copy would drift from it.

### P027.09  Start missions with the saved loadout   [SOL] [T1]
Goal:   main.ts starts every mission with loadoutForSave of the current save.
Read:   src/web/main.ts, src/app/progress.ts
Change: src/web/main.ts, test/app/progress.test.ts, src/app/unlocks.ts
Do:     1. Write the test "progress: main starts with the saved loadout" that reads src/web/main.ts as text. 2. Assert the text contains loadoutForSave( and contains neither loadoutFor( nor expectedLoadout(. 3. Find the createWorld call in main.ts and pass loadoutForSave(save). 4. Leave tools/ unchanged, because the sim uses expectedLoadout on purpose.
Check:  npm run test:one -- "progress: main starts with"
Expect: 1 pass, 0 fail.
If stuck: If main.ts has no loaded save, stop and report which file loads it instead of adding a second loader.

### P027.10  Report mission unlocks on first win   [SOL] [T1]
Goal:   The first win of a mission returns its item, both saathi or the mode, and never coins.
Read:   src/app/progress.ts, src/core/data/missions.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: first win of mission 1 unlocks lmg". 2. In it also win mission 9 for two saathi, mission 10 for the mode, mission 11 for nothing. 3. Find the mission with missionById and turn its reward into Unlock items, one per saathi kind. 4. Skip coin rewards, which phase 30 pays.
Check:  npm run test:one -- "progress: first win"
Expect: 1 pass, 0 fail.
If stuck: The endless reward has kind mode, not weapon, so handle every kind of Reward in one switch.

### P027.11  Unlock nothing on a replay   [SOL] [T1]
Goal:   Winning a mission again returns no mission reward.
Read:   src/app/progress.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: replaying a won mission unlocks nothing". 2. Check whether the old save already had stars for this mission before adding the reward. 3. Test mission 9 too, so both saathi stay absent on replay. 4. Cover a replay with more stars than before, which still returns no mission reward.
Check:  npm run test:one -- "progress: replaying"
Expect: 1 pass, 0 fail.
If stuck: Read the old stars before the new value is written, or every win looks like a replay.

### P027.12  Report star unlocks   [SOL] [T1]
Goal:   Crossing a star total returns the matching item once.
Read:   src/app/progress.ts, src/core/data/missions.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: crossing six stars unlocks sniper once". 2. Compare totalStars before and after against STAR_UNLOCKS. 3. Add every item whose threshold was crossed in this result, after the mission reward. 4. Never add an item whose threshold was already passed.
Check:  npm run test:one -- "progress: crossing six"
Expect: 1 pass, 0 fail.
If stuck: One result can improve stars on a replay, so star unlocks must work without a mission reward.

### P027.13  Add the mission and part two gates   [SOL] [T1]
Goal:   missionOpen and partTwoOpen answer from the save using the existing isOpen rule.
Read:   src/app/progress.ts, src/app/missions.ts
Change: src/app/progress.ts, src/app/missions.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: part two opens after mission 10". 2. Add missionOpen(save, id) sharing the rule with isOpen(save.stars, id) in missions.ts. 3. Add partTwoOpen(save) returning missionOpen(save, 11). 4. Assert mission 1 is open, mission 3 closed after one win, and 11 closed after nine.
Check:  npm run test:one -- "progress: part two opens"
Expect: 1 pass, 0 fail.
If stuck: Do not write a second lock rule; missions.ts already owns it.

### P027.14  Add the Endless gate   [SOL] [T1]
Goal:   One helper says whether Endless Mode is open.
Read:   src/app/progress.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: endless opens only after mission 10". 2. Add endlessOpen(save), true only when mission 10 has at least 1 star. 3. Assert it stays closed with all of missions 1 to 9 at 3 stars. 4. Return a plain boolean, with no message or screen logic inside the function.
Check:  npm run test:one -- "progress: endless opens"
Expect: 1 pass, 0 fail.
If stuck: It does not depend on Part 2 missions or on the star total, only on the mission 10 win.

### P027.15  Use the gates in menus   [SOL] [T1]
Goal:   The home screen takes its Endless lock from endlessOpen in progress.ts.
Read:   src/app/home.ts, src/app/progress.ts
Change: src/app/home.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: home uses the endless gate" comparing homeView's endlessOpen with endlessOpen(save). 2. Use a new save, a nine win save and a ten win save. 3. Also assert that the text of src/app/home.ts imports progress.ts. 4. Replace the rule inside homeView with endlessOpen(save); mission tiles already share isOpen.
Check:  npm run test:one -- "progress: home uses"
Expect: 1 pass, 0 fail.
If stuck: If progress.ts and home.ts import each other, stop and report the cycle.

### P027.16  Save progress when a mission ends   [SOL] [T1]
Goal:   The end of a mission calls endMission once, which saves progress and totals and keeps the unlocks.
Read:   src/web/main.ts, src/app/progress.ts, src/app/save.ts
Change: src/app/progress.ts, test/app/progress.test.ts, src/web/main.ts
Do:     1. Write the test "progress: end of mission unlocks once": first mission 1 win gives lmg and one run. 2. Add endMission(save, result, byKind): applyResult on the old save, then finishMission; return save and unlocked. 3. Also assert main.ts text contains endMission( and no finishMission(. 4. In main.ts replace finishMission with endMission inside the same once-only guard, flush, and keep unlocked.
Check:  npm run test:one -- "progress: end of mission unlocks"
Expect: 1 pass, 0 fail.
If stuck: Calling finishMission first stores the stars, so applyResult then sees a replay and unlocks nothing.

### P027.17  Queue the unlock popups   [SOL] [T1]
Goal:   A small queue shows unlocked items one at a time in order.
Read:   src/app/progress.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: popups leave the queue one at a time in order". 2. Add popupNext(queue) returning the first item and the rest, or null when empty. 3. Keep the queue a plain readonly array. 4. Test with two saathi items.
Check:  npm run test:one -- "progress: popups leave"
Expect: 1 pass, 0 fail.
If stuck: Do not mutate the array passed in; return a new one.

### P027.18  Give each unlock its words   [SOL] [T1]
Goal:   Every unlock has a name and line from the string table.
Read:   src/app/progress.ts, src/core/data/strings.ts
Change: src/app/progress.ts, test/app/progress.test.ts
Do:     1. Write the test "progress: every unlock has words in three languages". 2. Add unlockKey(item): card keys for weapons, passives and saathi, menu.endless for the mode. 3. Loop over all mission and star rewards in the test. 4. Check each key has three non-empty entries in STRINGS.
Check:  npm run test:one -- "progress: every unlock"
Expect: 1 pass, 0 fail.
If stuck: Saathi keys are card.saathi plus the kind, for example card.saathi.medic.

### P027.19  Draw the unlock popup   [SOL] [T1]
Goal:   drawUnlock writes the title and text and runs without error for all four unlock kinds.
Read:   design/screens.json, src/render/draw.ts
Change: src/render/unlock.ts, test/app/unlock.test.ts
Do:     1. Write the test "unlock draw: writes title and text" using a fake context, a Proxy that records calls. 2. Call drawUnlock for weapon, passive, saathi and mode, and assert fillText got the title and text. 3. Add drawUnlock(ctx, boxes, title, text, picture) using the unlock screen boxes and wrapping text. 4. Draw rays as filled triangles and a code-drawn icon per kind at six times size.
Check:  npm run test:one -- "unlock draw: writes title"
Expect: 1 pass, 0 fail.
If stuck: Give the fake measureText a width of 10, or the wrapping code breaks in the test.

### P027.20  Show popups over the win screen   [SOL] [T5]
Goal:   Items in the unlocked list appear over the win screen one at a time until tapped away.
Read:   src/web/main.ts, src/app/progress.ts, src/render/unlock.ts
Change: src/web/main.ts, src/web/audio.ts
Do:     1. For the dev address ?dev=1&result=won&unlock=1, set the unlocked list to lmg then grenade. 2. When the win screen opens, fill the popup queue from unlocked. 3. While the queue has items, draw the popup and pass taps only to ok, which calls popupNext. 4. Copy the medal row from design/sfx.json into SFX and play it on ok.
Check:  LOOK: npm run build, open out/sher-choti.html?dev=1&result=won&unlock=1; an LMG popup, then ok shows Grenade, then ok shows the win screen.
Expect: Two popups appear in that order and the plain win screen follows.
If stuck: The win screen buttons behind the popup must not receive the same tap.

### P027.21  Replay the campaign at one star   [SOL] [T1]
Goal:   A test wins all first ten missions and matches the owner's unlock list step by step.
Read:   src/app/progress.ts, test/app/progress.test.ts
Change: test/app/progress-sweep.test.ts
Do:     1. Write the test "progress: campaign at one star follows the owner list". 2. Expect lmg, grenade, mortar, rifle, marksman, then bayonet and sniper, bofors, jacket. 3. Then expect gunner and medic, then endless and helmet. 4. Feed each new save into the next call and compare each step exactly.
Check:  npm run test:one -- "progress: campaign at one"
Expect: 1 pass, 0 fail.
If stuck: Sniper arrives at mission 6 because six stars are reached there, so do not move it.

### P027.22  Replay Part 2 at one star   [SOL] [T1]
Goal:   A test continues through mission 20 and finds only the Dawai unlock.
Read:   test/app/progress.test.ts
Change: test/app/progress-sweep.test.ts
Do:     1. Write the test "progress: campaign part two adds only dawai". 2. Start from a save with missions 1 to 10 at one star. 3. Win missions 11 to 20 at one star each. 4. Expect dawai at mission 14, when the total reaches 14, and empty lists elsewhere.
Check:  npm run test:one -- "progress: campaign part two"
Expect: 1 pass, 0 fail.
If stuck: If any other item appears, report it instead of editing the mission data.

### P027.23  Replay the campaign at three stars   [SOL] [T1]
Goal:   A test proves strong play opens the star items early and only once.
Read:   test/app/progress.test.ts
Change: test/app/progress-sweep.test.ts
Do:     1. Write the test "progress: campaign at three stars unlocks each item once". 2. Win missions 1 to 20 at three stars. 3. Expect sniper at mission 2, helmet at mission 4 and dawai at mission 5. 4. Assert no item appears twice across all twenty results.
Check:  npm run test:one -- "progress: campaign at three"
Expect: 1 pass, 0 fail.
If stuck: Totals after missions 2, 4 and 5 are 6, 12 and 15 stars.

### P027.24  Prove stars never go down   [SOL] [T1]
Goal:   A test replays the whole campaign badly and every star and unlock stays.
Read:   src/app/progress.ts, test/app/progress.test.ts
Change: test/app/progress-sweep.test.ts
Do:     1. Write the test "progress: a worse replay lowers no stars". 2. Start from the three star save, then lose every mission and win every mission at one star. 3. Assert every mission still has 3 stars. 4. Assert loadoutForSave gives the same loadout as before.
Check:  npm run test:one -- "progress: a worse replay"
Expect: 1 pass, 0 fail.
If stuck: If this fails, fix progress.ts in a follow-up line rather than weakening the test.

### P027.25  Phase gate: converge phase 27   [SOL] [T2]
Goal:   Every success line of phase 27 points at code or a test, and the phase is marked Converged.
Read:   specs/P027/spec.md, specs/P027/tasks.md
Change: specs/P027/tasks.md
Do:     1. Walk the spec success list and point at the code or test for each line. 2. Append any missing work as new numbered lines at the end of tasks.md. 3. When nothing is missing, write Converged and the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no code or test behind it is missing work, so add a line instead of arguing it passes.

### P027.26  Exercise the Part 2 prerequisite in mission briefings   [SOL] [T1]
Goal:   Require the summit victory on both the map and a direct briefing request.
Read:   test/app/briefing.test.ts
Change: test/app/briefing.test.ts
Do:     Add a negative assertion for an incomplete imported save and include Mission 10 in the two late-game briefing fixtures.
Check:  node --test test/app/briefing.test.ts test/app/missions.test.ts test/app/progress.test.ts
Expect: The old hazards and rescue expectations still hold, and a save missing Mission 10 cannot enter Part 2.
If stuck: Keep the same indicators in both game views.

### P027.27  Protect the save flush ordering through the progression change   [SOL] [T1]
Goal:   Check that mission marks are still recorded between settlement and flush.
Read:   test/app/brief.test.ts
Change: test/app/brief.test.ts
Do:     Follow the mission settlement call through both legal function names while P027.16 replaces its entry point.
Check:  npm run test:one -- "brief: app records marks"
Expect: One check still enforces the mark write between settlement and persistence.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- The one-star and three-star campaign sweeps check ordered first wins and milestone unlocks across every mission. Mission 9 gives two saathi. At one star per win the only new item in the second part is Dawai at mission 14. Losing every mission and then winning every mission at one star preserved the three-star save and its loadout.
- The game and replay share the saved loadout, starting with INSAS alone. Campaign and Endless availability derive from progress. A direct briefing and an incomplete import both respect Mission 10. Existing briefing objectives and hazards still pass with the required star.
- endMission derives unlocks against the previous save, records totals once, and withholds popups on a rejected result. Marks and the save flush remain together. An actual Chromium run through Mission 1 saved one run with 397 kills and three stars. Its one LMG popup blocked taps on Next. After OK, three tones accompanied three stars. Next then opened the supplies briefing and Mission 2 started with an empty XP bar.
- The developer sample cycled LMG then Grenade in all three languages. Touch and Enter each advanced exactly one item. Empty space left the popup active. The medal sweep ended at 1319 Hz and all underlying buttons stayed idle until the queue emptied. The multilingual and rendering tests cover all reward kinds.
- The pre-gate suite reported 687 passes with no skips or failures, including the integrated soldier and stance tests. No change to campaign award data or coin settlement.
