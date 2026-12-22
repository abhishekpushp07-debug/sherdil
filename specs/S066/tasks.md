# S066 Operation 2: Gaon Ki Talaash: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S066.01 [STD] [T1] Write the chain of steps
- [ ] S066.02 [MAX] [T2] Build the map as data
- [ ] S066.03 [MAX] [T1] Place the enemies and their lives
- [ ] S066.04 [STD] [T1] Set the start kit and the loot
- [ ] S066.05 [MAX] [T1] Step 1: reach
- [ ] S066.06 [MAX] [T1] Step 2: rescue
- [ ] S066.07 [MAX] [T1] Step 3: escort
- [ ] S066.08 [MAX] [T1] Step 4: defend
- [ ] S066.09 [MAX] [T1] Step 5: extract
- [ ] S066.10 [STD] [T1] Make it possible to fail
- [ ] S066.11 [STD] [T1] Track the three optional goals
- [ ] S066.12 [MAX] [T1] Stage the big moment
- [ ] S066.13 [MAX] [T5] Watch the big moment
- [ ] S066.14 [STD] [T1] Plant what is learned
- [ ] S066.15 [STD] [T1] Introduce what is new
- [ ] S066.16 [MAX] [T1] Write its radio
- [ ] S066.17 [MAX] [T1] Shape the two main fights
- [ ] S066.18 [MAX] [T1] Prove a second way through
- [ ] S066.19 [MAX] [T5] Dress the place
- [ ] S066.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S066.21 [MAX] [T4] Let the test player finish it
- [ ] S066.22 [STD] [T2] Check the ammunition
- [ ] S066.23 [YOU] [T5] Ask the owner to play it
- [ ] S066.24 [MAX] [T1] Tune it from his answers
- [ ] S066.25 [STD] [T2] Phase gate: Operation 2: Gaon Ki Talaash

### S066.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 2's chain is reach, rescue, escort, defend, extract, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-02.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: its steps". 2. Create src/core2/scenarios/op02.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.2.step.1 and so on). Register it as "op02" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, rescue, escort, defend, extract, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op02: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S066.02  Build the map as data   [MAX] [T2]
Goal:   Operation 2 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-02.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op02.ts
Change: src/core2/scenarios/op02.ts
Do:     1. Lay out Phoolghati village and the fair ground in src/core2/scenarios/op02.ts from prefabs and zones, about 176 by 246 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op02 and fix every problem it prints.
Check:  node tools/map-check.ts op02
Expect: Last line: map-check op02: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S066.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 2 holds its roster (8 pehredar, 5 bandookchi, 1 radiowala) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-02.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op02.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: roster matches design". 2. Place 14 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind, that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op02: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.

### S066.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: INSAS, pistol, khukri; and that the loot worth finding is on the map and reachable: doorbeen, patakha, bandages, pack 1.
Read:   docs/v2/mission-02.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op02.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op02: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S066.05  Step 1: reach   [MAX] [T1]
Goal:   The soldier can cross the foggy fair ground to the first house without any foe shouting; step 1 ends within 3 m of that house's marker.
Read:   docs/v2/mission-02.md, src/core2/scenarios/op02.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: step 1 reach". 2. Put the marker at house.one. Build a covered lane of stalls, bushes and carts across the fair ground, gaps under 8 m, and an open straight line watched by two pehredar beats. 3. Script a crouched walk along the lane on seeds 1 to 5: assert zero shout events and the step ends at 3.0 m, not at 3.1 m. 4. Script a standing run across the open: assert at least one shout on every seed, the step still ends on arrival, and the held families' deadlines have started. 5. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op02: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: Fog shortens sight; move the two beats until the lane is safe and the open line is not.

### S066.06  Step 2: rescue   [MAX] [T1]
Goal:   Six held villagers in three houses are freed, each after their inside guard is gone and a 2 second action; step 2 ends only when all six are free.
Read:   docs/v2/mission-02.md, src/core2/scenarios/op02.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: step 2 rescue". 2. Place house.one, house.two and house.three, each with 2 held persons, 1 guard inside and 1 sentry within 5 m of its door: 6 foes from the roster. 3. Set each person's guard to the inside guard, and deadline knob op02.deadline 45 s, range 36 to 54, started only by the first shout (phase 58 rule). 4. Script it: with the guard alive the action does nothing; after a khukri kill from behind, 60 ticks within 1.5 m frees one. Five freed leaves the step open; the sixth ends it. 5. After a shout, leave one family: assert the warning at 10 s left and hostageLost at 45 s. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op02: step 2 rescue"
Expect: 1 pass, 0 fail
If stuck: If a sentry's door view makes a silent entry impossible, give the house a back window route.

### S066.07  Step 3: escort   [MAX] [T1]
Goal:   The six freed villagers follow the soldier by the back lanes to the school; step 3 ends only when every one of them has arrived.
Read:   docs/v2/mission-02.md, src/core2/scenarios/op02.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: step 3 escort". 2. Lay a back lane from the three houses to school.yard, walled and at most 3 m wide in two places, and a shorter main street watched by 3 or more foes. 3. Script the back lane crouched with all six following (phase 58): assert no shout on seeds 1 to 5. The same walk by the main street raises a shout. 4. Stand at the school marker while one follower is 10 m behind: assert the step stays open. It ends on the tick the last is within 3 m. 5. Use ruko at a corner and walk on: assert they hide and the step cannot end until chalo brings them. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op02: step 3 escort"
Expect: 1 pass, 0 fail
If stuck: Followers walk the soldier's own path, so test with a route a file of six can follow.

### S066.08  Step 4: defend   [MAX] [T1]
Goal:   The school gate stands until the truck drives in after 90 seconds; step 4 ends when the truck has arrived with the gate still standing.
Read:   docs/v2/mission-02.md, src/core2/scenarios/op02.ts, src/core2/vehicle.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts, src/core2/vehicle.ts
Do:     1. Write the test "op02: step 4 defend". 2. Defend school.gate: health 100, each foe within 4 m drains 4 a second. Both roster waves stand at their entries from the first tick, so the bell shows them; one advances at 0 s, one at 40 s. The six villagers wait inside. 3. In src/core2/vehicle.ts add a scripted route {points, seconds}: a truck drives the points and stops at the last. Keep it in World2 as plain data. 4. Start the truck at the road edge so it stops at truck.stop after knob op02.truck: 90 s, range 72 to 108. 5. Assert both waves advanced at their times, the step is open at tick 2699 and done at 2700, the truck is within 1 m of truck.stop, and a second run with foes at the gate is lost. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op02: step 4 defend"
Expect: 1 pass, 0 fail
If stuck: The route is only points and a time; no steering, traffic or damage is needed here.

### S066.09  Step 5: extract   [MAX] [T1]
Goal:   All six villagers and the soldier reach the back of the truck; only then does step 5 end and the operation is won.
Read:   docs/v2/mission-02.md, src/core2/scenarios/op02.ts, src/core2/objectives.ts, src/core2/vehicle.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op02: step 5 extract". 2. Put the exit at the truck's tail, 3 m radius. When step 5 begins the waiting villagers follow again without a new command. 3. Script the walk: assert the soldier alone at the exit does not end it, five of six inside does not, and all six with him ends it with status won. 4. Assert the truck is still at truck.stop, and that reaching the exit during step 4, before the truck stops, does nothing. 5. Before the win, assert restoreCheckpoint(takeCheckpoint(world)) returns to the start of step 5 with the fingerprint2 recorded on that tick.
Check:  npm run test:one -- "op02: step 5 extract"
Expect: 1 pass, 0 fail
If stuck: Use the phase 63 extract rule; the only new part is waking the waiting villagers.

### S066.10  Make it possible to fail   [STD] [T1]
Goal:   Operation 2 is lost when any one villager is lost or the soldier falls, each with its own message and a warning first.
Read:   docs/v2/mission-02.md, src/core2/objectives.ts, src/core2/scenarios/op02.ts, src/core2/people.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: fail conditions". 2. Add one personLost fail for each of the six villager ids and soldierDown, each with a text key in three languages. No loss of a villager is allowed. 3. Let a foe blast hit one villager: assert a warning when health falls under 40, then lost on their downing with that key. 4. Start a deadline by a shout and wait: assert the warning at 10 s left, then lost with the same key. 5. Drop the soldier's health under 40 and then to 0: warning, then lost. Script a full win: assert no fail fired.
Check:  npm run test:one -- "op02: fail conditions"
Expect: 1 pass, 0 fail
If stuck: A lost family means any one of the six; do not wait for both people of a house.

### S066.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) Raise no alarm. (2) All three families unhurt. (3) Find Chhotu's kite spool at the fair.
Read:   docs/v2/mission-02.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op02.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: optional goals". 2. Attach the three goals of OPTIONAL[2] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op02: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S066.12  Stage the big moment   [MAX] [T1]
Goal:   When step 4 begins the school bell rings, the morning fog lifts and both attack waves and the street watchers are shown; the scene lasts at most 8 s.
Read:   docs/v2/mission-02.md, src/core2/scenarios/op02.ts, src/core2/moment.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts, src/render/field2/fx2.ts
Do:     1. Write the test "op02: the big moment changes the ground": the moment event fires on the tick step 4 begins and not before. 2. Declare moment {atStep 4, place school.bell}: set weather clear and reveal every foe of this step's two waves and every living street watcher, by id. 3. In the test assert on that tick the weather is clear, sight range is longer than a tick before, and each named foe is revealed. 4. Register a hear-cue bell.school in src/web/cues.ts, three strikes, played on the moment event. The bell raises no alarm and counts as no shout. 5. In src/render/field2/fx2.ts swing the bell and clear the fog over 2 s. 6. Register the watch-scenario "op02:moment" in src/web/scenes.ts, starting 3 s before the trigger; look turns by the phase 65 rule.
Check:  npm run test:one -- "op02: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: The wave men must be placed outside the start view, or the reveal shows nothing new.
Criteria: G3.1, G3.4

### S066.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 2's big moment (The school bell is rung as an alarm; the fog lifts and you see how many are coming.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op02.ts, src/render/field2/fx2.ts, docs/v2/mission-02.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op02.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op02:moment" for 14 s; it starts 3 s before the moment (when step 4 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op02:moment 14; this is seen: The school bell is rung as an alarm; the fog lifts and you see how many are coming. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S066.14  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: An old woman tells you the gunmen knew which houses had phones. The list came from outside.
Read:   docs/v2/mission-02.md, src/core2/items.ts, src/core2/scenarios/op02.ts, src/core2/facts.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op02", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. If no step of the chain requires this item, script a win that never touches it: assert the mission is won and the fact is not set. If a step does require it, assert instead that the fact is set when that step ends.
Check:  npm run test:one -- "op02: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S066.15  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 2 (awareness, crouching, the khukri from behind, doors, people to protect; radio wala) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-02.md, src/core2/scenarios/op02.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op02: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S066.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 2 has at least 8 radio lines from guru, meera, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-02.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op02.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op02: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S066.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 2 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-02.md, src/core2/scenarios/op02.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op02: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S066.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 2 can be played in two styles: quietly, with no alarm through the first two steps, and openly.
Read:   docs/v2/mission-02.md, src/core2/scenarios/op02.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op02.ts, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: two styles". 2. Script the test player to finish steps 1 and 2: assert zero shout events (phase 15: a foe shouts when he turns alert or combat from a calmer state; this is what the alarm goals count). 3. Script it again loudly: assert at least one shout event, that reinforcements arrive, and that steps 1 and 2 still end. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op02: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S066.19  Dress the place   [MAX] [T5]
Goal:   Operation 2 looks like its place and hour (Phoolghati village and the fair ground; morning fog) and its step places can be told apart, and the things its steps place are recognisable.
Read:   docs/v2/mission-02.md, src/core2/scenarios/op02.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op02.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Draw the truck, the school gate and the school bell with simple models in src/render/field2/world.ts; the things view lines up one of each. 4. Register the see-scene "op02:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things.
Check:  SEE: npm run see -- op02:views; four labelled views are present, in each place view the ground is lit by daylight, fog hides what is far, each place view holds a landmark the other two do not, and the things view shows the truck, the school gate and the bell, each its own recognisable shape, not a box
Expect: Four views; the hour is right; three different landmarks.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S066.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 2 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-02.md, src/app2/brief2.ts, src/core2/scenarios/op02.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op02". 2. Make sure Operation 2 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.2.name, op.2.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op02", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op02" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op02"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S066.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 2 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op02.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op02.ts
Do:     1. Run npm run play2 -- op02 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op02 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S066.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 2 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 2.37), and under 1.3 times in the starting calibre alone (model: 0.86).
Read:   tools/loot-sim.ts, src/core2/scenarios/op02.ts, design2/loot.json
Change: src/core2/scenarios/op02.ts
Do:     1. Run node tools/loot-sim.ts op02. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op02
Expect: Exit code 0; a line "loot-sim op02: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S066.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 2 three times on his phone and answered the six questions.
Read:   docs/v2/mission-02.md
Change: docs/v2/playtest/op02.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 2 (Gaon Ki Talaash) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-02.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op02.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 2; docs/v2/playtest/op02.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S066.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 2 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op02.md, docs/v2/mission-02.md, src/core2/scenarios/op02.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op02.ts, docs/v2/playtest/op02.md, test/core2/ops/op02.test.ts
Do:     1. Write the test "op02: the owner's answers are applied": docs/v2/playtest/op02.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op02 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op02: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S066.25  Phase gate: Operation 2: Gaon Ki Talaash   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S066/spec.md, specs/S066/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S066/tasks.md, docs/v2/SCORE.md, specs/S066/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
