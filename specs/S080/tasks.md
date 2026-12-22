# S080 Operation 16: Aakhri Pul: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S080.01 [STD] [T1] Write the chain of steps
- [ ] S080.02 [MAX] [T2] Build the map as data
- [ ] S080.03 [MAX] [T1] Place the enemies and their lives
- [ ] S080.04 [STD] [T1] Set the start kit and the loot
- [ ] S080.05 [MAX] [T1] Step 1: reach
- [ ] S080.06 [MAX] [T1] Step 2: plant
- [ ] S080.07 [MAX] [T1] Step 3: defend
- [ ] S080.08 [MAX] [T1] Step 4: destroy
- [ ] S080.09 [MAX] [T1] Step 5: survive
- [ ] S080.10 [STD] [T1] Make it possible to fail
- [ ] S080.11 [STD] [T1] Track the three optional goals
- [ ] S080.12 [MAX] [T1] Stage the big moment
- [ ] S080.13 [MAX] [T5] Watch the big moment
- [ ] S080.14 [STD] [T1] Plant what is learned
- [ ] S080.15 [STD] [T1] Introduce what is new
- [ ] S080.16 [MAX] [T1] Write its radio
- [ ] S080.17 [MAX] [T1] Shape the two main fights
- [ ] S080.18 [MAX] [T1] Prove a second way through
- [ ] S080.19 [MAX] [T5] Dress the place
- [ ] S080.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S080.21 [MAX] [T4] Let the test player finish it
- [ ] S080.22 [STD] [T2] Check the ammunition
- [ ] S080.23 [YOU] [T5] Ask the owner to play it
- [ ] S080.24 [MAX] [T1] Tune it from his answers
- [ ] S080.25 [STD] [T2] Phase gate: Operation 16: Aakhri Pul

### S080.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 16's chain is reach, plant, defend, destroy, survive, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-16.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op16.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: its steps". 2. Create src/core2/scenarios/op16.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.16.step.1 and so on). Register it as "op16" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, plant, defend, destroy, survive, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op16: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S080.02  Build the map as data   [MAX] [T2]
Goal:   Operation 16 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-16.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op16.ts
Change: src/core2/scenarios/op16.ts
Do:     1. Lay out The rope bridge and the gorge road in src/core2/scenarios/op16.ts from prefabs and zones, about 160 by 224 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, lamps and fires that matter in the dark, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op16 and fix every problem it prints.
Check:  node tools/map-check.ts op16
Expect: Last line: map-check op16: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S080.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 16 holds its roster (12 bandookchi, 6 dhaava, 1 machinegun, 2 dhaalwala, 2 golabaaz) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-16.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op16.ts
Change: src/core2/scenarios/op16.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: roster matches design". 2. Place 23 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (5 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op16: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S080.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: your rifle, 3 C4, 2 dhuaan; and that the loot worth finding is on the map and reachable: MMG, jacket 2, medkit.
Read:   docs/v2/mission-16.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op16.ts
Change: src/core2/scenarios/op16.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op16: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S080.05  Step 1: reach   [MAX] [T1]
Goal:   The soldier and Mukhbir both reach the bridgehead: the step ends with the soldier within 3 m of the marker and Mukhbir within 6 m.
Read:   docs/v2/mission-16.md, src/core2/scenarios/op16.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op16.ts, src/core2/objectives.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: step 1 reach". 2. Start mukhbir following (phase 58). Marker at the near bridgehead; two pehredar watch the way down. 3. In src/core2/objectives.ts add reach param with (person ids): the step ends only when each is also within 6 m (our choice; knob withM 6, 4 to 8). 4. Script running ahead: soldier on the marker, Mukhbir 15 m back: open; he arrives: ends. Soldier at 6 m: open. ruko leaves him behind and the step stays open. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op16: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: Mukhbir is the step's point; do not let the soldier finish it alone.

### S080.06  Step 2: plant   [MAX] [T1]
Goal:   Three C4 are set on the bridge's three marked spots while the first enemy wave arrives, and they cannot be set off before Mukhbir has crossed.
Read:   docs/v2/mission-16.md, src/core2/scenarios/op16.ts, src/core2/objectives.ts, src/core2/placed.ts
Change: src/core2/scenarios/op16.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: step 2 plant". 2. Marked targets on the bridge: pier_a, pier_b, pier_c, all belonging to hard target bridge. First wave (at least 4 from the roster) enters at 10 s by fair entry. 3. Set phase 78's lockedUntilStep on the three so detonate is refused until step 4; add a crate with 2 spare C4 at the bridgehead. 4. Script 2 s each: step open at two, ends on three; a fourth spot elsewhere does not count; a hit cancels; detonate is refused. Assert the wave entered. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op16: step 2 plant"
Expect: 1 pass, 0 fail
If stuck: The spare crate means one wasted charge never locks the step.

### S080.07  Step 3: defend   [MAX] [T1]
Goal:   Mukhbir walks the bridge for 90 seconds while the soldier holds the near end; he reaching the far bank ends the step, and his death loses it.
Read:   docs/v2/mission-16.md, src/core2/scenarios/op16.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op16.ts, src/core2/people.ts, src/core2/objectives.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: step 3 defend". 2. In src/core2/people.ts add state crossing {path, seconds}: he walks the path at an even pace; phase 75's strike rule applies to him too. 3. Defend step: thing person mukhbir, ends when he is on the far bank, 90 s (knob crossSeconds 90, 72 to 108). Two waves at 5 and 45 s, one with dhaalwala. 4. Script holding: ends at tick 2700, not 2699, Mukhbir on the far side. A dhaava left on him kills him in two strikes: lost. Assert both waves entered fairly. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op16: step 3 defend"
Expect: 1 pass, 0 fail
If stuck: Golabaaz blasts can reach him; the soldier's own shots and blasts never can.

### S080.08  Step 4: destroy   [MAX] [T1]
Goal:   Firing the three charges destroys the bridge target and ends step 4; rifle fire and frags never do.
Read:   docs/v2/mission-16.md, src/core2/scenarios/op16.ts, src/core2/objectives.ts, src/core2/placed.ts
Change: src/core2/scenarios/op16.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: step 4 destroy". 2. Destroy step target: hard marked target bridge (step 2's locks now open). The bridge's deck pieces stay in place until the big moment drops them. 3. Script six foes on the deck and detonate: the step ends on that tick. Fresh world: rifle fire and a frag leave the target whole and the step open. 4. Assert Mukhbir, on the far bank, is unhurt. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op16: step 4 destroy"
Expect: 1 pass, 0 fail
If stuck: The fall and the deaths belong to the big moment, which starts with the next step.

### S080.09  Step 5: survive   [MAX] [T1]
Goal:   The soldier drives the jeep along the gorge road with the gun-jeep behind for 45 seconds; alive at the end wins, a wrecked jeep loses.
Read:   docs/v2/mission-16.md, src/core2/scenarios/op16.ts, src/core2/objectives.ts, src/core2/vehicle.ts
Change: src/core2/scenarios/op16.ts, src/core2/objectives.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: step 5 survive". 2. Park our jeep at the near bridgehead, a winding gorge road of 500 m or more, and a gun-jeep that enters at step start (declare both as scenarios/chase.ts does). 3. In src/core2/objectives.ts let survive start at step start for 45 s (knob chaseSeconds 45, 36 to 54) and let objectLost name a vehicle id. 4. Script driving the waypoints on seed 1: won at 45 s, not before, and the gun-jeep fired. Script parked in the open: jeep health reaches 0: lost. 5. This is the last step: on the tick it ends assert the mission status is won, and that it was not won one tick earlier.
Check:  npm run test:one -- "op16: step 5 survive"
Expect: 1 pass, 0 fail
If stuck: Driving, ramming and the gun-jeep are phase 64's; add only the step timer and the vehicle fail.

### S080.10  Make it possible to fail   [STD] [T1]
Goal:   Operation 16 is lost in exactly three cases, each warned first: Mukhbir dies, the jeep is wrecked, or the soldier falls.
Read:   docs/v2/mission-16.md, src/core2/objectives.ts, src/core2/scenarios/op16.ts
Change: src/core2/scenarios/op16.ts, src/core2/objectives.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: fail conditions". 2. scenario.fails: soldierDown; personLost id mukhbir; objectLost id jeep. Text keys in three languages (strings register). 3. Warnings as phase 63 gives: Mukhbir or the jeep under 40 percent health, soldier under 40. In objectives.ts make sure a vehicle's health is read for that. 4. Script each: warned, then lost once, last checkpoint offered. Jeep at 45 percent: playing. A full win: nothing fired.
Check:  npm run test:one -- "op16: fail conditions"
Expect: 1 pass, 0 fail
If stuck: A wrecked jeep loses even before the chase step; park it out of the bridge fight.

### S080.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) Six or more enemies on the bridge when it goes. (2) The jeep takes less than half damage. (3) Mukhbir unhurt.
Read:   docs/v2/mission-16.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op16.ts
Change: src/core2/scenarios/op16.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: optional goals". 2. Attach the three goals of OPTIONAL[16] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op16: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S080.12  Stage the big moment   [MAX] [T1]
Goal:   When step 5 begins the blown bridge twists, hangs one second and falls: every foe on it dies and the way across is closed.
Read:   docs/v2/mission-16.md, src/core2/scenarios/op16.ts, src/core2/moment.ts, src/render/field2/fx2.ts
Change: src/core2/scenarios/op16.ts, src/core2/moment.ts, src/render/field2/fx2.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: the big moment changes the ground": the moment event fires on the tick step 5 begins and not before; assert every change below. 2. In src/core2/moment.ts add the change fall {zone, coverIds}: with phase 75's after, foes in the zone die, the pieces go, the zone blocks movement, event bridgeFell {foes}. 3. Moment atStep 5, fall of the deck at after 1. The view turns for at most 8 s while the soldier keeps control. 4. With six foes on the deck, assert nothing at step 3; at step 5 they live 29 ticks, die at tick 30, bridgeFell says 6, no path across, Mukhbir unhurt. 5. Draw twist, hang and fall in src/render/field2/fx2.ts; register watch-scenario "op16:moment" in src/web/scenes.ts, starting 3 s before the trigger.
Check:  npm run test:one -- "op16: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: The optional goal of six on the bridge reads bridgeFell's count.
Criteria: G3.1, G3.4

### S080.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 16's big moment (The bridge twists, hangs for a second, and falls with them on it.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op16.ts, src/render/field2/fx2.ts, docs/v2/mission-16.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op16.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op16:moment" for 14 s; it starts 3 s before the moment (when step 5 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op16:moment 14; this is seen: The bridge twists, hangs for a second, and falls with them on it. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S080.14  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: From the far side Sargana's voice, on your own radio: "Bring my brother to the top, Sherdil. Come and tell me yourself."
Read:   docs/v2/mission-16.md, src/core2/items.ts, src/core2/scenarios/op16.ts, src/core2/facts.ts
Change: src/core2/scenarios/op16.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op16", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. If no step of the chain requires this item, script a win that never touches it: assert the mission is won and the fact is not set. If a step does require it, assert instead that the fact is set when that step ends.
Check:  npm run test:one -- "op16: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S080.15  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 16 (a chase by jeep; the gun-jeep) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-16.md, src/core2/scenarios/op16.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op16.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op16: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S080.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 16 has at least 8 radio lines from guru, meera, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-16.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op16.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op16.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op16: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S080.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 16 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-16.md, src/core2/scenarios/op16.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op16.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op16: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S080.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 16 can be played in two styles: from cover with automatic fire, and by going round with the khukri, grenades or placed traps.
Read:   docs/v2/mission-16.md, src/core2/scenarios/op16.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op16.ts, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: two styles". 2. Script the test player to win fight A from cover: assert every kill was by gunfire and he was behind cover for at least 70% of the fight. 3. Script it again along the covered side route: assert fight A is won with at most 20 rounds fired and at least 2 kills by khukri, grenade or trap. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op16: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S080.19  Dress the place   [MAX] [T5]
Goal:   Operation 16 looks like its place and hour (The rope bridge and the gorge road; stormy dusk) and its step places can be told apart.
Read:   docs/v2/mission-16.md, src/core2/scenarios/op16.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op16.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Register the see-scene "op16:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things. 4. In src/render/field2/world.ts draw each new thing with a simple model: the bridge deck with its three charge spots, the broken bridge. The things view shows one of each in a row.
Check:  SEE: npm run see -- op16:views; four labelled views are present, in each the sky shows dusk or dawn colour (neither midday blue nor black) and cover on the ground can still be told from the ground, and each of the first three holds a landmark the other two do not; the things view shows the bridge deck with its three charge spots, the broken bridge, each its own recognisable shape, none a plain box
Expect: Four views; the hour is right; three different landmarks; no new thing is a box.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S080.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 16 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-16.md, src/app2/brief2.ts, src/core2/scenarios/op16.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op16". 2. Make sure Operation 16 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.16.name, op.16.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op16", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op16" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op16"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S080.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 16 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op16.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op16.ts
Do:     1. Run npm run play2 -- op16 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op16 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S080.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 16 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 1.74), and under 1.3 times in the starting calibre alone (model: 0.39).
Read:   tools/loot-sim.ts, src/core2/scenarios/op16.ts, design2/loot.json
Change: src/core2/scenarios/op16.ts
Do:     1. Run node tools/loot-sim.ts op16. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op16
Expect: Exit code 0; a line "loot-sim op16: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S080.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 16 three times on his phone and answered the six questions.
Read:   docs/v2/mission-16.md
Change: docs/v2/playtest/op16.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 16 (Aakhri Pul) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-16.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op16.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 16; docs/v2/playtest/op16.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S080.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 16 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op16.md, docs/v2/mission-16.md, src/core2/scenarios/op16.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op16.ts, docs/v2/playtest/op16.md, test/core2/ops/op16.test.ts
Do:     1. Write the test "op16: the owner's answers are applied": docs/v2/playtest/op16.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op16 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op16: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S080.25  Phase gate: Operation 16: Aakhri Pul   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S080/spec.md, specs/S080/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S080/tasks.md, docs/v2/SCORE.md, specs/S080/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
