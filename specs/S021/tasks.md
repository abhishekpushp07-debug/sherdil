# S021 Tukda: Chowki 7: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S021.01 [MAX] [T1] Describe a mission as a chain of steps
- [ ] S021.02 [MAX] [T1] Run reach, collect and mark steps
- [ ] S021.03 [MAX] [T1] Plant claymores during the preparation minute
- [ ] S021.04 [MAX] [T1] Hold the signal hut against three probes
- [ ] S021.05 [MAX] [T1] Retry from the start of the last step
- [ ] S021.06 [MAX] [T1] Lay out the Chowki 7 map
- [ ] S021.07 [STD] [T1] Stock the map with 26 loot items
- [ ] S021.08 [MAX] [T1] Place fifteen enemies with routines
- [ ] S021.09 [MAX] [T1] Show the second line with a flare
- [ ] S021.10 [STD] [T1] Keep the mission repeatable by seed
- [ ] S021.11 [MAX] [T1] Teach the test player the five steps
- [ ] S021.12 [MAX] [T4] Balance Chowki 7 for the Jawan level
- [ ] S021.13 [MAX] [T5] Build the four places in 3D
- [ ] S021.14 [MAX] [T5] Play the flare moment on screen
- [ ] S021.15 [STD] [T1] Offer plant, light and defend status on screen
- [ ] S021.16 [MAX] [T1] Choose one honest cause of death
- [ ] S021.17 [MAX] [T1] Lay out the death screen
- [ ] S021.18 [STD] [T5] Draw the death screen and retry
- [ ] S021.19 [STD] [T1] Count the mission result
- [ ] S021.20 [STD] [T5] Show the result screen
- [ ] S021.21 [STD] [T1] Add mission words in three languages
- [ ] S021.22 [STD] [T1] Add the Mission route and old-game row
- [ ] S021.23 [MAX] [T5] Start Chowki 7 from Home in the page
- [ ] S021.24 [MAX] [T5] Watch the whole operation once
- [ ] S021.25 [STD] [T2] Phase gate: Tukda: Chowki 7

### S021.01  Describe a mission as a chain of steps   [MAX] [T1]
Goal:   A scenario can carry a chain of 3 to 6 steps drawn from 12 step kinds, and a wrong chain is rejected with a reason.
Read:   docs/v2/MISSIONS.md, src/core2/scenario.ts
Change: src/core2/objectives.ts, src/core2/scenario.ts, test/core2/objectives.test.ts
Do:     1. Write the test "objectives: chain takes 3 to 6 steps of 12 kinds": lengths 2 and 7 rejected, unknown kind rejected, chain of 5 accepted. 2. In src/core2/objectives.ts add a Step union (id, text key, pos, params): reach, plant, defend, collect, mark, rescue, escort, destroy, kill, extract, defuse, survive. 3. Add validateChain returning a discriminated ok or reason result; kinds without a runner yet are still valid data. 4. Scenario objectives becomes this Step list, replacing the reach-only type; every existing scenario must still load.
Check:  npm run test:one -- "objectives: chain takes 3 to 6 steps"
Expect: 1 pass, 0 fail
If stuck: Phase 2 already has an objectives field: replace its type, keep the range scenario loading.
Criteria: G1.1

### S021.02  Run reach, collect and mark steps   [MAX] [T1]
Goal:   Reach ends within 3 m, collect ends when the named item is in the pack, and mark ends 3 seconds after one press at its marker unless the soldier moves or is hit.
Read:   src/core2/objectives.ts, src/core2/step.ts, src/core2/inventory.ts
Change: src/core2/objectives.ts, src/core2/step.ts, test/core2/objectives.test.ts, src/core2/replay.ts
Do:     1. Write the test "objectives: reach 3 m, collect by id, mark 3 s": 3.1 m and a move at 2.9 s do nothing. 2. Add optional Input2 field use (boolean, a press) in src/core2/types.ts, a register addition; store and compare it in src/core2/replay.ts. 3. Keep current step index and progress in World2; add one objective system late in step2. 4. Mark: within 2 m, a use press starts 3 s; moving or damage cancels. Emit step-done events; after the last, status won.
Check:  npm run test:one -- "objectives: reach 3 m, collect by id"
Expect: 1 pass, 0 fail
If stuck: The radio must drop from the named dead scout before collect can pass.

### S021.03  Plant claymores during the preparation minute   [MAX] [T1]
Goal:   A plant step gives 60 seconds, needs both claymores set on marked spots, and a set claymore fires once at an enemy in its cone.
Read:   src/core2/objectives.ts, design2/throwables.json, src/core2/step.ts
Change: src/core2/objectives.ts, src/core2/types.ts, src/core2/step.ts, test/core2/objectives.test.ts
Do:     1. Write the test "objectives: plant needs both spots, claymore fires once": a use press at a spot, 2 s unmoved, consumes one claymore. 2. Claymore: faces one way, 60 degree cone, 12 m, 200 damage, triggered by enemies only; hard cover blocks it. 3. The step completes when both spots are filled; enemies do not spawn before it completes. 4. Show remaining preparation seconds in the step progress; at zero the step stays open but probe one starts.
Check:  npm run test:one -- "objectives: plant needs both spots"
Expect: 1 pass, 0 fail
If stuck: Keep the claymore rule tiny; a later phase moves it into placed tools.

### S021.04  Hold the signal hut against three probes   [MAX] [T1]
Goal:   A defend step runs three timed probes, the third from the flank, and ends won at 210 s or lost when the signal hut burns down.
Read:   src/core2/objectives.ts, docs/v2/mission-01.md, src/core2/ai/spawn.ts
Change: src/core2/objectives.ts, src/core2/types.ts, src/core2/step.ts, test/core2/objectives.test.ts
Do:     1. Write the test "objectives: hut burns, three probes then won" with a fake foe held beside the hut. 2. Signal hut has 100 health; each foe within 4 m drains 4 a second; at 0 the status is lost, cause "hut burnt". 3. Probe one and two enter at 0 s and 70 s. Probe three enters at 0 s by the far west entry, waits, and advances at 140 s; won at 210 s. 4. Probes enter through the spawn function of src/core2/ai/spawn.ts, which keeps them outside the view.
Check:  npm run test:one -- "objectives: hut burns, three probes"
Expect: 1 pass, 0 fail
If stuck: The spawn rule forbids points within 25 m or in view: delay, never cheat.

### S021.05  Retry from the start of the last step   [MAX] [T1]
Goal:   After a loss the mission restarts at the current step with the soldier, foes, loot and step timer exactly as when that step began.
Read:   src/core2/objectives.ts, src/core2/world.ts, src/core2/types.ts, src/core2/fingerprint.ts
Change: src/core2/objectives.ts, src/core2/world.ts, test/core2/objectives.test.ts
Do:     1. Write the test "objectives: retry restores the step start fingerprint": reach step 3, die, retry, compare fingerprints. 2. Store a plain copy of World2 when each step begins, including the random generator state. 3. Add retry(world) returning that copy with status playing; step index and earlier stats stay. 4. Jawan and below may retry; the Sherdil level restarts from step one.
Check:  npm run test:one -- "objectives: retry restores"
Expect: 1 pass, 0 fail
If stuck: Copy data only; a shared array between snapshot and live world breaks the fingerprint.

### S021.06  Lay out the Chowki 7 map   [MAX] [T1]
Goal:   Scenario chowki7 holds a 160 by 220 metre map with armoury hut, trench, water tank, signal hut, 30 cover pieces and three entry points.
Read:   src/core2/scenario.ts, design2/cover.json, src/core2/scenarios/loot.ts, docs/v2/mission-01.md
Change: src/core2/scenarios/chowki7.ts, test/core2/chowki7.test.ts
Do:     1. Write the test "chowki7: map 160 x 220, 4 places, 30 cover, 3 entries, all reachable by walking". 2. Place the signal hut high in the middle, armoury hut 30 m west, trench south facing the slope, water tank east. 3. Use 30 cover pieces of the kinds in design2/cover.json; no open gap longer than 18 m between entries and the hut. 4. Three entries {id, x, y, kind edge} within 2 m of the border: south, south-east, west. Register chowki7 in src/core2/scenarios/index.ts.
Check:  npm run test:one -- "chowki7: map 160 x 220"
Expect: 1 pass, 0 fail
If stuck: Reachability: flood-fill a 1 m grid with cover shapes as blocked cells.

### S021.07  Stock the map with 26 loot items   [STD] [T1]
Goal:   The scenario holds exactly 26 loot items including jacket, helmet, two claymores, a pistol and a suppressor hidden under the water tank.
Read:   src/core2/scenarios/chowki7.ts, docs/v2/mission-01.md, design2/items.json, design2/economy.json
Change: src/core2/scenarios/chowki7.ts, test/core2/chowki7.test.ts
Do:     1. Write the test "chowki7: 26 loot items and the start kit". 2. Start kit: INSAS with 60 rounds, khukri, 2 bandages (id bandage). 3. Armoury hut: vest1, helmet1, 2 claymore, pistol, bandages, 5.56 rounds. Hidden crate: att_suppressor. 4. Spread the rest: 9 mm, 7.62 and 5.56 rounds, chai, frag; total ammunition stays 1.6 to 3 times enemy cost of about 157 rounds.
Check:  npm run test:one -- "chowki7: 26 loot items"
Expect: 1 pass, 0 fail
If stuck: Count items as ground stacks, not as rounds.

### S021.08  Place fifteen enemies with routines   [MAX] [T1]
Goal:   The scenario holds 4 pehredar, 8 bandookchi and 3 dhaava, each with a routine or probe number, their numbers equal to the enemy table.
Read:   src/core2/scenarios/chowki7.ts, design2/enemies.json, src/core2/data/index.ts, src/core2/ai/routine.ts
Change: src/core2/scenarios/chowki7.ts, src/core2/data/index.ts, test/core2/chowki7.test.ts
Do:     1. Write the test "chowki7: 4 pehredar 8 bandookchi 3 dhaava, probes 1 to 3", also comparing hp, weapon, skill, react, vision, cone, speed with design2/enemies.json. 2. Type the three kinds once in src/core2/data/index.ts (skip any already there); the scenario names only the kind. 3. Give each probe a squad id so the men load as squads. 4. Two pehredar walk beats near the armoury; the rest belong to probes one, two, three; dhaava flank in three.
Check:  npm run test:one -- "chowki7: 4 pehredar"
Expect: 1 pass, 0 fail
If stuck: Keep the numbers in one record per archetype; later phases replace them with tables.

### S021.09  Show the second line with a flare   [MAX] [T1]
Goal:   When the defend step begins a flare lights both sides for 20 seconds, puts the waiting probe-three men on the map, and afterwards a west fence gap opens.
Read:   src/core2/scenarios/chowki7.ts, src/core2/objectives.ts, src/core2/vision.ts
Change: src/core2/objectives.ts, src/core2/scenarios/chowki7.ts, src/core2/types.ts, test/core2/chowki7.test.ts
Do:     1. Write the test "chowki7: flare at defend start reveals the flank group for 20 s": event, light, map tags, and the fence gone at 20 s. 2. Emit a flare event at the first tick of defend; light counts as full for both sides for 20 s. 3. Tag the probe-three men waiting at the west entry as known while the flare burns. 4. Remove one west fence cover piece when the flare ends.
Check:  npm run test:one -- "chowki7: flare at defend start"
Expect: 1 pass, 0 fail
If stuck: The flare scene never pauses the rules and lasts at most 8 s of camera.

### S021.10  Keep the mission repeatable by seed   [STD] [T1]
Goal:   Chowki 7 gives the same fingerprint for the same seed and inputs, equal to a recorded value.
Read:   src/core2/scenarios/chowki7.ts, test/golden2.test.ts, src/core2/fingerprint.ts
Change: test/core2/chowki7.test.ts, test/golden2.json, src/core2/fingerprint.ts
Do:     1. Write the test "chowki7: seed 1999 repeats and matches the record": 1800 scripted ticks twice, equal to the chowki7 entry in test/golden2.json. 2. Add that entry to test/golden2.json. 3. Fail also when a retry and a fresh run of the same inputs differ.
Check:  npm run test:one -- "chowki7: seed 1999 repeats"
Expect: 1 pass, 0 fail
If stuck: Differences usually come from iterating a Set or from an unseeded draw.

### S021.11  Teach the test player the five steps   [MAX] [T1]
Goal:   The test player walks to each objective, loots ammunition and armour, plants, takes cover to defend, collects the radio and lights the fire.
Read:   src/core2/bot2.ts, src/core2/objectives.ts, src/core2/scenarios/chowki7.ts, src/core2/ai/nav.ts
Change: src/core2/bot2.ts, test/core2/chowki7.test.ts
Do:     1. Write the test "chowki7: bot completes all five steps on seed 1999". 2. Choose goals by the current step; path with the navigation of src/core2/ai/nav.ts. 3. In a fight move to cover, duck to reload, bandage below 50 health, roll from grenades. 4. Use only Input2: no reading of hidden foes, no teleport.
Check:  npm run test:one -- "chowki7: bot completes all five steps"
Expect: 1 pass, 0 fail
If stuck: If the bot stalls, log its goal and position every second before changing rules.

### S021.12  Balance Chowki 7 for the Jawan level   [MAX] [T4]
Goal:   The test player wins Chowki 7 on at least 8 of the seeds 1 to 10 on Jawan, in 6 to 12 minutes of game time.
Read:   src/core2/scenarios/chowki7.ts, tools/play2.ts, design2/difficulty.json, src/core2/bot2.ts
Change: tools/play2.ts, src/core2/scenarios/chowki7.ts, src/core2/bot2.ts
Do:     1. Run play2 on chowki7 for seeds 1 to 10 on Jawan (enemy damage 0.5); print wins, median time and death causes. 2. Tune only inside: pehredar 3 to 5, bandookchi 6 to 10, dhaava 2 to 4, timers x0.8 to x1.2, loot rounds x0.7 to x1.3. 3. Add a summary line "wins N/10" to tools/play2.ts when given a seed range. 4. With a seed range and no --bot, play2 uses the full test player, not the idle one.
Check:  npm run play2 -- chowki7 1-10
Expect: wins 8/10 or more
If stuck: Change one knob per run; a bot mistake is fixed in the bot, not the map.

### S021.13  Build the four places in 3D   [MAX] [T5]
Goal:   The armoury hut, trench, water tank and signal hut are recognisable 3D structures standing on their rule positions, with cover silhouettes matching their height class.
Read:   src/render/field2/world.ts, src/render/field2/cover.ts, src/core2/scenarios/chowki7.ts, src/render/valley/outpost.ts
Change: src/render/field2/world.ts, src/render/field2/cover.ts, src/web/play2.ts
Do:     1. Register see-scene v2-chowki7 in src/web/scenes.ts: the game page at ?v2=chowki7 drawn by play2 itself, so HUD and buttons show. 2. Register v2-chowki7-post too: seed 1999, soldier beside the trench, all four places within the view. 3. Build hut walls with open door, sandbag trench, tank on legs, signal hut with roof brazier, from valley geometry helpers. 4. No model may hide the soldier without fading.
Check:  SEE: npm run see -- v2-chowki7-post --size 1280x720; four structures countable (door hut, sandbag trench, tank on legs, hut with roof brazier), soldier next to the trench, no gap under any base, HUD shown
Expect: all five visible
If stuck: Compare each model footprint with its cover boxes; rules win over art.

### S021.14  Play the flare moment on screen   [MAX] [T5]
Goal:   A flare climbs, lights the ridge, shows the waiting men, and look turns toward them and is back within 8 seconds.
Read:   src/render/field2/fx2.ts, src/web/play2.ts, src/core2/objectives.ts, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/web/play2.ts, src/app2/look.ts
Do:     1. Register watch scenario v2-chowki7-flare in src/web/scenes.ts, starting 2 s before the defend step. 2. Flare climbs 1 s, hangs under a small canopy and drifts down; warm light spreads over the ridge. 3. Add a scripted turn to src/app2/look.ts: look eases to the ridge by 3 s and back by 8 s; a drag or tap takes over. 4. Controls stay live and the rules never pause.
Check:  WATCH: npm run watch -- v2-chowki7-flare 10 --size 1280x720; flare rises by second 2, ridge brightens, at least 3 men move there, soldier visible in every frame, view back to its starting direction by second 8
Expect: all five happen
If stuck: Keep the flare as one light and one sprite; no new shadow pass.

### S021.15  Offer plant, light and defend status on screen   [STD] [T1]
Goal:   At a plant or mark spot the Uthao button shows and sends use, and during defend the HUD shows seconds left and signal hut health.
Read:   src/app2/controls2.ts, src/app2/hud2.ts, src/render/hud2.ts, src/core2/objectives.ts
Change: src/app2/controls2.ts, src/app2/hud2.ts, src/render/hud2.ts, test/app2/objective-hud.test.ts
Do:     1. Write the test "hud: spot shows Uthao sending use, defend shows seconds and hut health". 2. Show Uthao within 2 m of a plant or mark spot; its tap sets use, not take. 3. Add defend seconds and hut health to the existing objective element; metres for other steps already exist. 4. Draw both in the existing top-centre slot.
Check:  npm run test:one -- "hud: spot shows Uthao sending use"
Expect: 1 pass, 0 fail
If stuck: Near both loot and a spot, the nearer one wins the button.

### S021.16  Choose one honest cause of death   [MAX] [T1]
Goal:   Every death yields one cause, chosen in fixed priority from grenade, storm, flanked, reloading in the open or open ground.
Read:   src/core2/damage.ts, src/core2/types.ts, docs/v2/SCORECARD.md
Change: src/app2/death.ts, test/app2/death.test.ts, src/core2/types.ts, src/core2/step.ts
Do:     1. Write the test "death: cause priority" with one case for each cause and one plain case. 2. Record in World2 the seconds spent without cover nearby, the reload state and the last hit angle. 3. Rules in order: grenade kill; storm; hit from outside the cover arc while ducked; reloading in the open; over 3 s in the open. 4. When none applies the cause is "out-shot"; all causes are one union type.
Check:  npm run test:one -- "death: cause priority"
Expect: 1 pass, 0 fail
If stuck: A claymore or blast counts as grenade; do not invent a sixth wording.
Criteria: B10.2

### S021.17  Lay out the death screen   [MAX] [T1]
Goal:   The death screen view names the killer, weapon, distance in metres and direction on a small map, plus the cause and a retry button.
Read:   src/app2/death.ts, src/app2/layout.ts, design2/screens.json
Change: src/app2/death.ts, test/app2/death.test.ts
Do:     1. Write the test "death: screen shows killer, weapon, metres and map arrow" for both layouts; a shooter straight along look sits above the soldier dot. 2. Build deathView from the death event and the look direction: archetype name, weapon id, rounded distance, bearing from soldier to shooter. 3. Small map 240 units square, turned so look at death is up: soldier dot, shooter dot, a line between them. 4. Buttons "Phir koshish" and "Bahar"; nothing crosses the centre line in square.
Check:  npm run test:one -- "death: screen shows killer"
Expect: 1 pass, 0 fail
If stuck: A blast with no living shooter points at the blast centre.
Criteria: B10.1

### S021.18  Draw the death screen and retry   [STD] [T5]
Goal:   On dying in the 3D game the death screen appears with its map and cause, and the retry button restarts the last step.
Read:   src/app2/death.ts, src/web/play2.ts, src/core2/objectives.ts
Change: src/web/play2.ts, src/app2/death.ts, tools/see.ts
Do:     1. Show the screen 1.5 s after the soldier falls; no blood. 2. Wire retry to the retry function of src/core2/objectives.ts and reset input. 3. Register see-scene v2-chowki7-death: scripted death in the open, capture, tap retry by a real pointer event, capture, join side by side.
Check:  SEE: npm run see -- v2-chowki7-death --size 1280x720; left: killer, weapon, metres, map line, cause sentence, two buttons; right: after retry, soldier standing at step start, no death screen
Expect: screen left, restart right
If stuck: Test the retry by rule test; SEE judges only the picture.
Criteria: B10.1, B10.2

### S021.19  Count the mission result   [STD] [T1]
Goal:   Ending a mission, won or lost, gives the run's counts and grade, and saves each harm or tie deed once.
Read:   src/app2/result2.ts, src/core2/types.ts, src/core2/izzat.ts, src/app/save.ts
Change: src/app2/result2.ts, test/app2/result2.test.ts
Do:     1. Write the test "result: mission end counts, grades and saves deeds": fixed events; one harm deed shows A and saves izzat 75; no deed shows S, keeps 100. 2. Export endMission(world, save, store, applied) for won or lost: counts plus grade runGrade('S', world.deeds); S is the base until a later phase grades. 3. It calls applyDeeds(save, deeds not in applied), adds them by kind and man id, then store(save); calling again or after retry adds nothing twice. 4. Accuracy is hits over shots, 0 with none; a silent kill is by khukri or unheard by every living enemy. 5. Keep totals across retries of a step and count the retries.
Check:  npm run test:one -- "result: mission end counts, grades and saves deeds"
Expect: 1 pass, 0 fail
If stuck: Count from events only; never read foe lists after the fight.

### S021.20  Show the result screen   [STD] [T5]
Goal:   Winning opens a result screen with grade, five counts and home button, without overlap wide or square; losing shows the grade too.
Read:   src/app2/result2.ts, src/web/play2.ts, src/app2/layout.ts
Change: src/app2/result2.ts, src/app2/death.ts, src/web/play2.ts, tools/see.ts
Do:     1. play2 calls endMission once when status turns won or lost, passing the real save store; result and death screens draw its grade. 2. Draw grade, time, kills per weapon, accuracy, silent kills, damage taken and the home button; keep every box off the square centre line. 3. Register see-scene v2-chowki7-result: win through the real mission-complete path, capture 1600x720 and 860x720, join side by side.
Check:  SEE: npm run see -- v2-chowki7-result --size 1280x720; both halves show grade, time, kills by weapon, accuracy, silent kills, damage and home button, nothing overlapping or on the square's centre line
Expect: all seven, both halves
If stuck: Long weapon lists scroll is not needed: show the top four.

### S021.21  Add mission words in three languages   [STD] [T1]
Goal:   Every step, cause, death and result label of Chowki 7 has Hinglish, Hindi and English text.
Read:   src/app2/death.ts, src/app2/result2.ts, src/core2/objectives.ts
Change: src/core/data/strings.ts, test/app2/death.test.ts, src/app2/death.ts, src/app2/result2.ts
Do:     1. Write the test "death: every step and cause key has three strings". 2. Add five step lines from the mission file, six cause lines and the screen labels to the strings table. 3. Cause lines are one plain sentence, for example "Khule maidan me 3 second se zyada rahe". 4. Replace literal words in the screens with the keys.
Check:  npm run test:one -- "death: every step and cause key"
Expect: 1 pass, 0 fail
If stuck: Names stay fictional; radio voices are Guru and Bhola only.

### S021.22  Add the Mission route and old-game row   [STD] [T1]
Goal:   The home actions give Chowki 7 for Mission and the old mission list for a new purana khel row.
Read:   src/app/home.ts, design/screens.json, test/app/home.test.ts
Change: src/app/home.ts, design/screens.json, test/app2/home-v2.test.ts, test/app/home.test.ts
Do:     1. Write the test "home: missions gives chowki7, purana khel gives the old list". 2. Make the action for menu.missions say start chowki7; add action for menu.old that opens missions. 3. Add the small "purana khel" row to the home screen table and its string key. 4. Update only home tests that the change makes wrong; test/app/home.test.ts may be edited as a red test.
Check:  npm run test:one -- "home: missions gives chowki7"
Expect: 1 pass, 0 fail
If stuck: Keep the other home buttons where they are.

### S021.23  Start Chowki 7 from Home in the page   [MAX] [T5]
Goal:   In the built page tapping Mission opens Chowki 7, and tapping purana khel opens the old mission list.
Read:   src/web/main.ts, src/web/play2.ts, tools/see.ts
Change: src/web/main.ts, src/web/play2.ts, tools/see.ts
Do:     1. Export startMission(scenario, done) from src/web/play2.ts; play2 must not start by itself when only imported. 2. main.ts calls it for Mission, stops its own frames meanwhile; done returns to Home and restarts menu music. 3. Add see-scene v2-from-home: load the built page, tap Mission, capture; reload, tap purana khel, capture; join both side by side. 4. Run npm run build before the capture.
Check:  SEE: npm run see -- v2-from-home --size 1280x720; left half shows the 3D field with HUD and the reach objective with metres, right half shows the old numbered mission tiles
Expect: both halves correct
If stuck: If tapping is unreliable, compute the button centre from design/screens.json.

### S021.24  Watch the whole operation once   [MAX] [T5]
Goal:   A bot run in the built page passes through all five steps on screen and ends on the result screen.
Read:   src/web/play2.ts, src/core2/bot2.ts, src/core2/scenarios/chowki7.ts
Change: src/web/play2.ts, src/core2/scenarios/chowki7.ts, src/core2/bot2.ts
Do:     1. Register watch scenario v2-chowki7-full in src/web/scenes.ts: bot drives, seed 1999, 8 game ticks per film tick. 2. Show the step number on the HUD; end on the result screen. 3. Fix any stuck pose, missing model or unreadable marker seen in the contact sheet.
Check:  WATCH: npm run watch -- v2-chowki7-full 90 --size 1280x720; the HUD step number goes 1, 2, 3, 4, 5 in order and the last frame is the result screen
Expect: five steps then result
If stuck: If 90 s is too short, raise speed, not the capture length.

### S021.25  Phase gate: Tukda: Chowki 7   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S021/spec.md, specs/S021/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S021/tasks.md, docs/v2/SCORE.md, specs/S021/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
