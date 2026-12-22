# S071 Operation 7: Bandhak Bachao: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S071.01 [STD] [T1] Write the chain of steps
- [ ] S071.02 [MAX] [T2] Build the map as data
- [ ] S071.03 [MAX] [T1] Place the enemies and their lives
- [ ] S071.04 [STD] [T1] Set the start kit and the loot
- [ ] S071.05 [MAX] [T1] Step 1: plant
- [ ] S071.06 [MAX] [T1] Step 2: destroy
- [ ] S071.07 [MAX] [T1] Step 3: rescue
- [ ] S071.08 [MAX] [T1] Step 4: defend
- [ ] S071.09 [MAX] [T1] Step 5: extract
- [ ] S071.10 [STD] [T1] Make it possible to fail
- [ ] S071.11 [STD] [T1] Track the three optional goals
- [ ] S071.12 [MAX] [T1] Stage the big moment
- [ ] S071.13 [MAX] [T5] Watch the big moment
- [ ] S071.14 [STD] [T1] Plant what is learned
- [ ] S071.15 [STD] [T1] Introduce what is new
- [ ] S071.16 [MAX] [T1] Write its radio
- [ ] S071.17 [MAX] [T1] Shape the two main fights
- [ ] S071.18 [MAX] [T1] Prove a second way through
- [ ] S071.19 [MAX] [T5] Dress the place
- [ ] S071.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S071.21 [MAX] [T4] Let the test player finish it
- [ ] S071.22 [STD] [T2] Check the ammunition
- [ ] S071.23 [YOU] [T5] Ask the owner to play it
- [ ] S071.24 [MAX] [T1] Tune it from his answers
- [ ] S071.25 [STD] [T2] Phase gate: Operation 7: Bandhak Bachao

### S071.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 7's chain is plant, destroy, rescue, defend, extract, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-07.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts
Do:     1. Write the test "op07: its steps". 2. Create src/core2/scenarios/op07.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.7.step.1 and so on). Register it as "op07" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are plant, destroy, rescue, defend, extract, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op07: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S071.02  Build the map as data   [MAX] [T2]
Goal:   Operation 7 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-07.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op07.ts
Change: src/core2/scenarios/op07.ts
Do:     1. Lay out A forest road in the rain in src/core2/scenarios/op07.ts from prefabs and zones, about 192 by 268 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, lamps and fires that matter in the dark, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op07 and fix every problem it prints.
Check:  node tools/map-check.ts op07
Expect: Last line: map-check op07: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S071.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 7 holds its roster (9 bandookchi, 2 dhaalwala, 4 dhaava, 2 golabaaz, 1 radiowala) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-07.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op07.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts
Do:     1. Write the test "op07: roster matches design". 2. Place 18 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (5 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op07: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S071.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: AK or INSAS, 3 claymores, 4 mines; and that the loot worth finding is on the map and reachable: MMG in the rear truck, medkit, AP 7.62.
Read:   docs/v2/mission-07.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op07.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts
Do:     1. Write the test "op07: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op07: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S071.05  Step 1: plant   [MAX] [T1]
Goal:   Four mines and three claymores lie on their seven marked spots on the bend; step 1 ends when the seventh is placed.
Read:   docs/v2/mission-07.md, src/core2/scenarios/op07.ts, src/core2/objectives.ts, src/core2/traps.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op07: step 1 plant". 2. Mark 4 mine spots on the road of the bend and 3 claymore spots on its bank, facing the road. 3. In src/core2/objectives.ts let the plant step count mines (phase 61 laying, 60 ticks) as well as claymores. Put the third claymore in a box at the bend. 4. Script placing six: the step stays open. The seventh ends it. A mine laid 3 m off a spot does not count. 5. Assert the start kit and box give exactly the devices needed, and a disarmed misplaced mine can be laid again. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op07: step 1 plant"
Expect: 1 pass, 0 fail
If stuck: Claymores carry at 2, so the third must be picked up after laying one.

### S071.06  Step 2: destroy   [MAX] [T1]
Goal:   The convoy drives onto the bend and the lead truck is stopped; step 2 ends when it can no longer drive.
Read:   docs/v2/mission-07.md, src/core2/scenarios/op07.ts, src/core2/vehicle.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts, src/core2/vehicle.ts, src/core2/objectives.ts
Do:     1. Write the test "op07: step 2 destroy". 2. When step 2 begins, start three trucks on a phase 66 route, 5 m/s, slowing to 2 at the bend: truck.lead, truck.middle, truck.rear. 3. In src/core2/vehicle.ts a truck over a laid mine fires it and stops; a dead driver also stops it. Trucks behind halt 8 m back. 4. Let destroy count a stopped truck in src/core2/objectives.ts. An unharmed lead truck waits at the route's end, so the driver can still be shot. 5. Script a mine stop and a driver shot: each ends the step. With neither, it stays open. Assert all three trucks moved first. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op07: step 2 destroy"
Expect: 1 pass, 0 fail
If stuck: Never let a truck leave the map; the step would become impossible.

### S071.07  Step 3: rescue   [MAX] [T1]
Goal:   The soldier frees the jawans in the middle truck before the guard's order runs on; step 3 ends when every living one, at least three, is free.
Read:   docs/v2/mission-07.md, src/core2/scenarios/op07.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts, src/core2/allies.ts, src/core2/objectives.ts
Do:     1. Write the test "op07: step 3 rescue". 2. Place 5 held jawans at truck.middle with one guard; deadlines knob op07.order 45 s (36 to 54) after the stop, then 55, 65, 75, 85 s. 3. In src/core2/allies.ts a freed jawan becomes an ally (phase 58). Let rescue need every living captive, minimum 3. 4. Script reaching them at 40 s: all 5 freed, step done, 5 allies. At 58 s: 3 freed, step done. Past 65 s: lost. 5. Assert killing the guard ends further losses, the order shows as a countdown, and nothing violent is shown. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op07: step 3 rescue"
Expect: 1 pass, 0 fail
If stuck: Use phase 58 deadlines as data; the only new parts are joining and counting the living.

### S071.08  Step 4: defend   [MAX] [T1]
Goal:   The freed jawans fight beside the soldier for 90 seconds until the road is clear; step 4 ends with three or more jawans alive.
Read:   docs/v2/mission-07.md, src/core2/scenarios/op07.ts, src/core2/objectives.ts, src/core2/allies.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op07: step 4 defend". 2. Arm each jawan from the rear truck's rifles; knob op07.road 90 s, range 72 to 108. Remaining roster foes come in waves at 0 s and 40 s. 3. A downed jawan can be revived with a bandage for 30 s (phase 58); after that he counts as lost. 4. Script the fight: assert both waves entered, the allies fired at least 10 shots, the step is open at tick 2699 and done at 2700. 5. Leave three jawans downed untreated when only five live: assert the mission is lost when the third is out. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op07: step 4 defend"
Expect: 1 pass, 0 fail
If stuck: The road timer must not run before both waves are declared.

### S071.09  Step 5: extract   [MAX] [T1]
Goal:   The soldier drives the rear truck out with every living jawan aboard; step 5 ends when that truck reaches the road exit.
Read:   docs/v2/mission-07.md, src/core2/scenarios/op07.ts, src/core2/vehicle.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts, src/core2/vehicle.ts, src/core2/objectives.ts
Do:     1. Write the test "op07: step 5 extract". 2. In src/core2/vehicle.ts make truck.rear drivable (phase 64 controls) with seats for the driver and 6; jawans within 4 m board by themselves. 3. Give extract an optional vehicle in src/core2/objectives.ts: that truck at exit.road with the soldier driving and all living jawans aboard. 4. Script driving out with one jawan left behind: the step stays open. With all aboard it ends and the run is won. 5. Assert walking to the exit does nothing, and the burnt lead truck leaves room to pass. 6. Before the win, assert restoreCheckpoint(takeCheckpoint(world)) returns to the start of step 5 with the fingerprint2 recorded on that tick.
Check:  npm run test:one -- "op07: step 5 extract"
Expect: 1 pass, 0 fail
If stuck: The truck must not be destroyable in this step, or the run has no way out.

### S071.10  Make it possible to fail   [STD] [T1]
Goal:   Operation 7 is lost when fewer than three jawans live or the soldier falls, each with a warning first.
Read:   docs/v2/mission-07.md, src/core2/objectives.ts, src/core2/scenarios/op07.ts, src/core2/people.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op07: fail conditions". 2. Declare personLost over the 5 jawan ids with min 3 (the field phase 67 added) and soldierDown, with text keys in three languages. 3. Lose jawans one by one: the first does not warn or fail, the second warns with 3 left, the third loses. 4. Count a jawan lost by deadline, by death and by 30 s downed: assert each counts once. 5. Drop the soldier under 40 health, then to 0. Script a win with 3 jawans: no fail fires.
Check:  npm run test:one -- "op07: fail conditions"
Expect: 1 pass, 0 fail
If stuck: One or two losses are allowed; only the third ends the mission.

### S071.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) All five alive. (2) Six or more kills with traps. (3) No freed jawan goes down.
Read:   docs/v2/mission-07.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op07.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts
Do:     1. Write the test "op07: optional goals". 2. Attach the three goals of OPTIONAL[7] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op07: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S071.12  Stage the big moment   [MAX] [T1]
Goal:   When step 3 begins the stopped lead truck slides off the bend and burns in the trees below; the scene lasts at most 8 s.
Read:   docs/v2/mission-07.md, src/core2/scenarios/op07.ts, src/core2/moment.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts, src/core2/moment.ts, src/render/field2/fx2.ts
Do:     1. Write the test "op07: the big moment changes the ground": the moment event fires on the tick step 3 begins and not before. 2. Declare moment {atStep 3, place bend.edge}: move truck.lead off the road to gorge.trees as a wreck, and add a fire light there. 3. Add a vehicle change kind {id, to, wreck} to src/core2/moment.ts. In the test assert on that tick the truck's new place, its wreck state and the lit fire; none before. 4. Assert the road where it stood is now walkable and drivable, and that nobody aboard or near is counted as a jawan. 5. Draw the slide and flames in src/render/field2/fx2.ts. 6. Register the watch-scenario "op07:moment" in src/web/scenes.ts, starting 3 s before the trigger; look turns by the phase 65 rule.
Check:  npm run test:one -- "op07: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: The freed road is the change the player fights on; check a truck width stays open.
Criteria: G3.1, G3.4

### S071.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 7's big moment (The lead truck slides off the bend and burns in the trees below.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op07.ts, src/render/field2/fx2.ts, docs/v2/mission-07.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op07.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op07:moment" for 14 s; it starts 3 s before the moment (when step 3 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op07:moment 14; this is seen: The lead truck slides off the bend and burns in the trees below. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S071.14  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: One of the five whispers: the roster was sold by the canteen contractor.
Read:   docs/v2/mission-07.md, src/core2/items.ts, src/core2/scenarios/op07.ts, src/core2/facts.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts
Do:     1. Write the test "op07: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op07", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. If no step of the chain requires this item, script a win that never touches it: assert the mission is won and the fact is not set. If a step does require it, assert instead that the fact is set when that step ends.
Check:  npm run test:one -- "op07: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S071.15  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 7 (mines and claymores, allies who fight, driving; dhaal wala) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-07.md, src/core2/scenarios/op07.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts
Do:     1. Write the test "op07: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op07: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S071.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 7 has at least 8 radio lines from bhola, guru, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-07.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts
Do:     1. Write the test "op07: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op07.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op07: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S071.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 7 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-07.md, src/core2/scenarios/op07.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts
Do:     1. Write the test "op07: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op07: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S071.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 7 can be played in two styles: from cover with automatic fire, and by going round with the khukri, grenades or placed traps.
Read:   docs/v2/mission-07.md, src/core2/scenarios/op07.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op07.ts, test/core2/ops/op07.test.ts
Do:     1. Write the test "op07: two styles". 2. Script the test player to win fight A from cover: assert every kill was by gunfire and he was behind cover for at least 70% of the fight. 3. Script it again along the covered side route: assert fight A is won with at most 20 rounds fired and at least 2 kills by khukri, grenade or trap. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op07: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S071.19  Dress the place   [MAX] [T5]
Goal:   Operation 7 looks like its place and hour (A forest road in the rain; rainy dusk) and its step places can be told apart, and the things its steps place are recognisable.
Read:   docs/v2/mission-07.md, src/core2/scenarios/op07.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op07.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Draw the three trucks, whole and burning with simple models in src/render/field2/world.ts; the things view lines up one of each. 4. Register the see-scene "op07:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things.
Check:  SEE: npm run see -- op07:views; four labelled views are present, in each place view the sky shows dusk or dawn colour (neither midday blue nor black) and cover on the ground can still be told from the ground, rain is visible, each place view holds a landmark the other two do not, and the things view shows a whole truck and a burning truck, each its own recognisable shape, not a box
Expect: Four views; the hour is right; three different landmarks.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S071.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 7 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-07.md, src/app2/brief2.ts, src/core2/scenarios/op07.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op07". 2. Make sure Operation 7 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.7.name, op.7.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op07", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op07" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op07"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S071.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 7 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op07.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op07.ts
Do:     1. Run npm run play2 -- op07 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op07 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S071.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 7 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 1.89), and under 1.3 times in the starting calibre alone (model: 0.54).
Read:   tools/loot-sim.ts, src/core2/scenarios/op07.ts, design2/loot.json
Change: src/core2/scenarios/op07.ts
Do:     1. Run node tools/loot-sim.ts op07. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op07
Expect: Exit code 0; a line "loot-sim op07: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S071.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 7 three times on his phone and answered the six questions.
Read:   docs/v2/mission-07.md
Change: docs/v2/playtest/op07.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 7 (Bandhak Bachao) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-07.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op07.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 7; docs/v2/playtest/op07.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S071.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 7 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op07.md, docs/v2/mission-07.md, src/core2/scenarios/op07.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op07.ts, docs/v2/playtest/op07.md, test/core2/ops/op07.test.ts
Do:     1. Write the test "op07: the owner's answers are applied": docs/v2/playtest/op07.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op07 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op07: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S071.25  Phase gate: Operation 7: Bandhak Bachao   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S071/spec.md, specs/S071/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S071/tasks.md, docs/v2/SCORE.md, specs/S071/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
