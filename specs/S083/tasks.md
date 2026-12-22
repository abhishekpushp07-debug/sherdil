# S083 Operation 19: Aakhri Raat: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S083.01 [STD] [T1] Write the chain of steps
- [ ] S083.02 [MAX] [T2] Build the map as data
- [ ] S083.03 [MAX] [T1] Place the enemies and their lives
- [ ] S083.04 [STD] [T1] Set the start kit and the loot
- [ ] S083.05 [MAX] [T1] Step 1: plant
- [ ] S083.06 [MAX] [T1] Step 2: defend
- [ ] S083.07 [MAX] [T1] Step 3: rescue
- [ ] S083.08 [MAX] [T1] Step 4: survive
- [ ] S083.09 [MAX] [T1] Step 5: mark
- [ ] S083.10 [STD] [T1] Make it possible to fail
- [ ] S083.11 [STD] [T1] Track the three optional goals
- [ ] S083.12 [MAX] [T1] Stage the big moment
- [ ] S083.13 [MAX] [T5] Watch the big moment
- [ ] S083.14 [STD] [T1] Plant what is learned
- [ ] S083.15 [STD] [T1] Introduce what is new
- [ ] S083.16 [MAX] [T1] Write its radio
- [ ] S083.17 [MAX] [T1] Shape the two main fights
- [ ] S083.18 [MAX] [T1] Prove a second way through
- [ ] S083.19 [MAX] [T5] Dress the place
- [ ] S083.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S083.21 [MAX] [T4] Let the test player finish it
- [ ] S083.22 [STD] [T2] Check the ammunition
- [ ] S083.23 [YOU] [T5] Ask the owner to play it
- [ ] S083.24 [MAX] [T1] Tune it from his answers
- [ ] S083.25 [STD] [T2] Phase gate: Operation 19: Aakhri Raat

### S083.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 19's chain is plant, defend, rescue, survive, mark, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-19.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op19.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: its steps". 2. Create src/core2/scenarios/op19.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.19.step.1 and so on). Register it as "op19" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are plant, defend, rescue, survive, mark, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op19: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S083.02  Build the map as data   [MAX] [T2]
Goal:   Operation 19 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-19.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op19.ts
Change: src/core2/scenarios/op19.ts
Do:     1. Lay out A captured ledge under the summit in src/core2/scenarios/op19.ts from prefabs and zones, about 208 by 291 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, lamps and fires that matter in the dark, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op19 and fix every problem it prints.
Check:  node tools/map-check.ts op19
Expect: Last line: map-check op19: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S083.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 19 holds its roster (16 bandookchi, 8 dhaava, 3 golabaaz, 2 dhaalwala, 1 dronewala, 1 bhaari, 1 machinegun) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-19.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op19.ts
Change: src/core2/scenarios/op19.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: roster matches design". 2. Place 32 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (7 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op19: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S083.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: everything on the ledge: MMG, 6 mines, 4 claymores, 2 medkits; and that the loot worth finding is on the map and reachable: whatever the dug-outs hold, by seed.
Read:   docs/v2/mission-19.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op19.ts
Change: src/core2/scenarios/op19.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op19: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S083.05  Step 1: plant   [MAX] [T1]
Goal:   In the 90 second planning time the player lays devices on six marked spots and may move the gun to one of three sites; the step ends on the sixth or at 90 seconds.
Read:   docs/v2/mission-19.md, src/core2/scenarios/op19.ts, src/core2/objectives.ts, src/core2/mounted.ts
Change: src/core2/scenarios/op19.ts, src/core2/objectives.ts, src/core2/mounted.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: step 1 plant". 2. Six spots, a mine and a claymore on each of paths a, b, c; kit 6 mines, 4 claymores, spares free. Dug-out containers roll loot by seed; lamps switchable (phase 43). 3. In objectives.ts give plant an orAfterS 90 (knob prepSeconds 90, 72 to 108). In mounted.ts add sites: 3 s still within 1.2 m of one of three moves the gun there. 4. Script six placements: ends on the sixth, open at five. A device off a spot does not count. Script nothing: ends at tick 2700, not 2699. 5. Assert the gun moves once per hold, faces its path, and a lamp left on stays on. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op19: step 1 plant"
Expect: 1 pass, 0 fail
If stuck: The gun starts at site one, so siting is never compulsory.

### S083.06  Step 2: defend   [MAX] [T1]
Goal:   Four attacks come 60 seconds apart down three paths, each warned 10 seconds ahead; the step ends at 240 seconds with at least three wounded alive.
Read:   docs/v2/mission-19.md, src/core2/scenarios/op19.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op19.ts, src/core2/people.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: step 2 defend". 2. Place wounded_1 to wounded_4 at the aid post under blankets. Waves of at least 4 on paths a, b, c, a at 0, 60, 120, 180 s (knob attackGapS 60, 48 to 72), by fair entry. 3. Event attackComing {path} 10 s before each after the first. In people.ts phase 75's strike rule applies to the wounded too. 4. Defend thing: the wounded, mayLose up to one; 240 s. Script holding: ends at tick 7200. Assert each wave entered on its own path and three warnings. 5. Script a foe left on wounded: one dies, playing; a second dies, lost. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op19: step 2 defend"
Expect: 1 pass, 0 fail
If stuck: Pick the fourth path by data, not dice, so the warning is always true.

### S083.07  Step 3: rescue   [MAX] [T1]
Goal:   Each living wounded man is treated with a carried medical kit, a 2 second action beside him; kits can be carried during the attacks or between them.
Read:   docs/v2/mission-19.md, src/core2/scenarios/op19.ts, src/core2/people.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op19.ts, src/core2/people.ts, src/core2/objectives.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: step 3 rescue". 2. A box at the aid post's far end, 30 m from the wounded, gives kits (item medkit); the soldier carries them like any item. Keep the kit's 2. 3. In people.ts add input treat: 2 s within 1.5 m with a medkit spends it and marks him treated; a hit cancels. It works from step 2 on. 4. In objectives.ts a rescue with treat true ends when every living wounded is treated. 5. Script: no kit, nothing; open at three treated, ends on the fourth; treated during step 2 counts; one dead: ends at three. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op19: step 3 rescue"
Expect: 1 pass, 0 fail
If stuck: Never draw the wounded bleeding.

### S083.08  Step 4: survive   [MAX] [T1]
Goal:   The last attack brings the Bhaari and the drone man; the step ends when both are dead or surrendered, or after 150 seconds, with the soldier alive.
Read:   docs/v2/mission-19.md, src/core2/scenarios/op19.ts, src/core2/objectives.ts, src/core2/ai/kinds/dronewala.ts
Change: src/core2/scenarios/op19.ts, src/core2/objectives.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: step 4 survive". 2. At step start the bhaari, the dronewala and at least 6 of the roster enter by fair entry on two paths. 3. In objectives.ts let survive take untilDead (ids) besides its seconds: 150 (knob lastS 150, 120 to 180). 4. Script killing both at second 40: ends then. Only one killed: open until tick 4500, ends there. Dying first: lost. 5. Assert the bhaari's longburst tell and at least one drone dive tell occur. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op19: step 4 survive"
Expect: 1 pass, 0 fail
If stuck: Their behaviour is phases 55 and 57; place them, do not rewrite them.

### S083.09  Step 5: mark   [MAX] [T1]
Goal:   At first light the soldier fires the flare gun at the signal spot on the ledge; only that shot, in this step, wins the mission.
Read:   docs/v2/mission-19.md, src/core2/scenarios/op19.ts, src/core2/objectives.ts, src/core2/tools.ts
Change: src/core2/scenarios/op19.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: step 5 mark". 2. Put a flare gun (phase 44 item) in a box on the ledge and a mark target signal within 10 m with mark tool flare. 3. Put a second flare gun in a box beside signal. Script firing the first during step 4: no mark, and the second still serves. 4. Script a doorbeen mark on signal: nothing. Flare fired over signal in step 5: status won that tick; fired 20 m off: not. 5. This is the last step: on the tick it ends assert the mission status is won, and that it was not won one tick earlier.
Check:  npm run test:one -- "op19: step 5 mark"
Expect: 1 pass, 0 fail
If stuck: Phase 44 spends a flare gun on one shot, so two boxes prevent a locked mission.

### S083.10  Make it possible to fail   [STD] [T1]
Goal:   Operation 19 is lost in exactly two cases, each warned first: two wounded men die, or the soldier falls.
Read:   docs/v2/mission-19.md, src/core2/objectives.ts, src/core2/scenarios/op19.ts
Change: src/core2/scenarios/op19.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: fail conditions". 2. scenario.fails: soldierDown; personLost ids wounded_1 to wounded_4 count 2 (the Fail count used since Operation 5). Text keys in three languages (strings register). 3. Warnings: the first wounded man's death; soldier under 40 health. 4. Script each: warned, then lost once, last checkpoint offered. One wounded dead at the end of a full win: won, no fail fired.
Check:  npm run test:one -- "op19: fail conditions"
Expect: 1 pass, 0 fail
If stuck: Treating does not revive; count only deaths.

### S083.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) No wounded man lost. (2) Ten or more kills with traps. (3) The gun never overheats.
Read:   docs/v2/mission-19.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op19.ts
Change: src/core2/scenarios/op19.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: optional goals". 2. Attach the three goals of OPTIONAL[19] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op19: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S083.12  Stage the big moment   [MAX] [T1]
Goal:   When step 5 begins first light comes: the storm tears open, night turns to dusk, lamps go out, living foes show, and helicopters rise from the valley.
Read:   docs/v2/mission-19.md, src/core2/scenarios/op19.ts, src/core2/moment.ts, src/render/field2/fx2.ts
Change: src/core2/scenarios/op19.ts, src/render/field2/fx2.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: the big moment changes the ground": the moment event fires on the tick step 5 begins and not before; assert every change below. 2. Moment atStep 5: weather dusk; switch off every lamp id of the ledge; reveal with radiusM 150 (phase 77) for 10 seconds. 3. With two foes left alive, assert nothing changes during step 3; on step 5's first tick weather is dusk, lamps are off and both foes are known. 4. Draw clouds parting and three helicopters rising far below in src/render/field2/fx2.ts; they are picture only. The view turns for at most 8 s. 5. Register watch-scenario "op19:moment" in src/web/scenes.ts, starting 3 s before the trigger.
Check:  npm run test:one -- "op19: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: The same tick opens the flare step: the player should see why he can signal now.
Criteria: G3.1, G3.4

### S083.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 19's big moment (First light: the storm tears open and helicopters rise out of the valley.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op19.ts, src/render/field2/fx2.ts, docs/v2/mission-19.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op19.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op19:moment" for 14 s; it starts 3 s before the moment (when step 5 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op19:moment 14; this is seen: First light: the storm tears open and helicopters rise out of the valley. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S083.14  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: Chhotu's voice on the relay, from the valley: he can see your flare.
Read:   docs/v2/mission-19.md, src/core2/items.ts, src/core2/scenarios/op19.ts, src/core2/facts.ts
Change: src/core2/scenarios/op19.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op19", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. If no step of the chain requires this item, script a win that never touches it: assert the mission is won and the fact is not set. If a step does require it, assert instead that the fact is set when that step ends.
Check:  npm run test:one -- "op19: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S083.15  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 19 (a planning minute that decides the fight) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-19.md, src/core2/scenarios/op19.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op19.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op19: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S083.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 19 has at least 8 radio lines from guru, meera, chhotu, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-19.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op19.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op19.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op19: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S083.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 19 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-19.md, src/core2/scenarios/op19.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op19.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op19: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S083.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 19 can be played in two styles: from cover with automatic fire, and by going round with the khukri, grenades or placed traps.
Read:   docs/v2/mission-19.md, src/core2/scenarios/op19.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op19.ts, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: two styles". 2. Script the test player to win fight A from cover: assert every kill was by gunfire and he was behind cover for at least 70% of the fight. 3. Script it again along the covered side route: assert fight A is won with at most 20 rounds fired and at least 2 kills by khukri, grenade or trap. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op19: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S083.19  Dress the place   [MAX] [T5]
Goal:   Operation 19 looks like its place and hour (A captured ledge under the summit; night) and its step places can be told apart.
Read:   docs/v2/mission-19.md, src/core2/scenarios/op19.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op19.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Register the see-scene "op19:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things. 4. In src/render/field2/world.ts draw each new thing with a simple model: a wounded man under a blanket, the medical box, a gun site, the flare gun box. The things view shows one of each in a row.
Check:  SEE: npm run see -- op19:views; four labelled views are present, in each the sky is dark or absent and at least one lamp or fire lights the ground, and each of the first three holds a landmark the other two do not; the things view shows a wounded man under a blanket, the medical box, a gun site, the flare gun box, each its own recognisable shape, none a plain box
Expect: Four views; the hour is right; three different landmarks; no new thing is a box.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S083.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 19 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-19.md, src/app2/brief2.ts, src/core2/scenarios/op19.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op19". 2. Make sure Operation 19 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.19.name, op.19.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op19", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op19" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op19"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S083.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 19 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op19.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op19.ts
Do:     1. Run npm run play2 -- op19 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op19 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S083.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 19 gives 1.4 to 3.0 times the rounds its enemies cost (design model: 1.53), and under 1.3 times in the starting calibre alone (model: 0.29).
Read:   tools/loot-sim.ts, src/core2/scenarios/op19.ts, design2/loot.json
Change: src/core2/scenarios/op19.ts
Do:     1. Run node tools/loot-sim.ts op19. 2. The story gives a supply here, so set supply: true in the scenario: the floor becomes 1.4. 3. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 4. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op19
Expect: Exit code 0; a line "loot-sim op19: ratio X own Y" with X from 1.4 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S083.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 19 three times on his phone and answered the six questions.
Read:   docs/v2/mission-19.md
Change: docs/v2/playtest/op19.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 19 (Aakhri Raat) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-19.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op19.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 19; docs/v2/playtest/op19.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S083.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 19 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op19.md, docs/v2/mission-19.md, src/core2/scenarios/op19.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op19.ts, docs/v2/playtest/op19.md, test/core2/ops/op19.test.ts
Do:     1. Write the test "op19: the owner's answers are applied": docs/v2/playtest/op19.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op19 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op19: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S083.25  Phase gate: Operation 19: Aakhri Raat   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S083/spec.md, specs/S083/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S083/tasks.md, docs/v2/SCORE.md, specs/S083/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
