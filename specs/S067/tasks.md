# S067 Operation 3: Rasad Ka Raasta: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S067.01 [STD] [T1] Write the chain of steps
- [ ] S067.02 [MAX] [T2] Build the map as data
- [ ] S067.03 [MAX] [T1] Place the enemies and their lives
- [ ] S067.04 [STD] [T1] Set the start kit and the loot
- [ ] S067.05 [MAX] [T1] Step 1: escort
- [ ] S067.06 [MAX] [T1] Step 2: destroy
- [ ] S067.07 [MAX] [T1] Step 3: defend
- [ ] S067.08 [MAX] [T1] Step 4: kill
- [ ] S067.09 [MAX] [T1] Step 5: reach
- [ ] S067.10 [STD] [T1] Make it possible to fail
- [ ] S067.11 [STD] [T1] Track the three optional goals
- [ ] S067.12 [MAX] [T1] Stage the big moment
- [ ] S067.13 [MAX] [T5] Watch the big moment
- [ ] S067.14 [STD] [T1] Plant what is learned
- [ ] S067.15 [STD] [T1] Introduce what is new
- [ ] S067.16 [MAX] [T1] Write its radio
- [ ] S067.17 [MAX] [T1] Shape the two main fights
- [ ] S067.18 [MAX] [T1] Prove a second way through
- [ ] S067.19 [MAX] [T5] Dress the place
- [ ] S067.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S067.21 [MAX] [T4] Let the test player finish it
- [ ] S067.22 [STD] [T2] Check the ammunition
- [ ] S067.23 [YOU] [T5] Ask the owner to play it
- [ ] S067.24 [MAX] [T1] Tune it from his answers
- [ ] S067.25 [STD] [T2] Phase gate: Operation 3: Rasad Ka Raasta

### S067.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 3's chain is escort, destroy, defend, kill, reach, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-03.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts
Do:     1. Write the test "op03: its steps". 2. Create src/core2/scenarios/op03.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.3.step.1 and so on). Register it as "op03" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are escort, destroy, defend, kill, reach, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op03: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S067.02  Build the map as data   [MAX] [T2]
Goal:   Operation 3 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-03.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op03.ts
Change: src/core2/scenarios/op03.ts
Do:     1. Lay out The river road to the upper posts in src/core2/scenarios/op03.ts from prefabs and zones, about 192 by 268 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op03 and fix every problem it prints.
Check:  node tools/map-check.ts op03
Expect: Last line: map-check op03: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S067.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 3 holds its roster (10 bandookchi, 3 golabaaz, 4 dhaava, 1 machinegun) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-03.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op03.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts
Do:     1. Write the test "op03: roster matches design". 2. Place 18 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind, that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op03: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.

### S067.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: INSAS, pistol, 2 hath-gole; and that the loot worth finding is on the map and reachable: C4 x3, AK, jacket 2 on the leader.
Read:   docs/v2/mission-03.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op03.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts
Do:     1. Write the test "op03: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op03: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S067.05  Step 1: escort   [MAX] [T1]
Goal:   Twelve mules walk their road behind the soldier; step 1 ends when every living mule has reached the first bend.
Read:   docs/v2/mission-03.md, src/core2/scenarios/op03.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts, src/core2/column.ts, src/core2/step.ts
Do:     1. Write the test "op03: step 1 escort". 2. Create src/core2/column.ts: World2 keeps a column {path points, mules: id, pos, hp 200 (knob op03.mulehp, 150 to 250), state walking|halted|down|arrived}; step.ts runs it. 3. Mules walk at 1.4 m/s, 3 m apart, only while the soldier is within 25 m of the lead mule; wait and follow inputs halt and restart them. 4. Each alert foe with a clear line to a mule within 60 m, and none to the soldier, deals it 10 damage every 2 s; at 0 it is down and skipped. 5. Script walking to bend.one: assert 12 mules placed, none moves with the soldier 30 m off, and the step ends only when the last living one is within 8 m. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op03: step 1 escort"
Expect: 1 pass, 0 fail
If stuck: A column is a fixed path, not twelve followers; no path finding is needed.

### S067.06  Step 2: destroy   [MAX] [T1]
Goal:   C4 clears the rockslide blocking the road while men throw from above; step 2 ends when it is destroyed and the column can pass.
Read:   docs/v2/mission-03.md, src/core2/scenarios/op03.ts, src/core2/column.ts, src/core2/blast.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts, src/core2/column.ts, src/core2/blast.ts
Do:     1. Write the test "op03: step 2 destroy". 2. The step's target is the hard target rockslide that this operation's moment drops past bend.one; it blocks the column. A box at bend.one holds 3 c4. 3. Put a wave of 3 golabaaz or bandookchi from the roster on the ledge above, entering when the step begins. In blast.ts let blasts damage mules in radius. 4. Script rifle fire and a frag on the slide: it stays. A C4 placed for 2 s and fired destroys it, ends the step and lets the lead mule walk on. 5. Assert the wave entered, the mules stayed halted before the blast, and a grenade among them lowers mule health. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op03: step 2 destroy"
Expect: 1 pass, 0 fail
If stuck: Use the phase 39 marked hard target; the only new part is that it blocks the column path.

### S067.07  Step 3: defend   [MAX] [T1]
Goal:   The mounted gun at the ford meets a rush across the water for 60 seconds; step 3 ends on the timer with six or more mules alive.
Read:   docs/v2/mission-03.md, src/core2/scenarios/op03.ts, src/core2/column.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts, src/core2/column.ts
Do:     1. Write the test "op03: step 3 defend". 2. Halt the column at ford.near. Place a mounted gun (phase 61) there facing the water, 90 degree arc. 3. Send two waves of 3 or more from the far bank at 0 s and 30 s, running for the mules; a rusher within 4 m of a mule drains it 20 a second. 4. Set knob op03.ford 60 s, range 48 to 72. Script manning the gun: assert kills inside the arc, none at 60 degrees off, and overheating after 6 s of fire. 5. Assert the step is open at tick 1799 and done at 1800, and that doing nothing loses mule health. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op03: step 3 defend"
Expect: 1 pass, 0 fail
If stuck: The gun helps but is not required; a player with his rifle must also be able to finish.

### S067.08  Step 4: kill   [MAX] [T1]
Goal:   The man directing the ambush stands on the ledge; step 4 ends only when he is dead or has surrendered.
Read:   docs/v2/mission-03.md, src/core2/scenarios/op03.ts, src/core2/objectives.ts, src/core2/ai/morale.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts
Do:     1. Write the test "op03: step 4 kill". 2. Place foe ambush.leader, a bandookchi from the roster wearing vest2, on ledge.ambush behind low rock with a clear view of the road, with 2 guards. 3. Make him the step's named target. Keep him out of every earlier wave; a climbing path leads up behind the ledge. 4. Script killing both guards only: the step stays open. Kill him: it ends. In a second run make him surrender with the phase 16 morale rule: it ends. 5. A third run kills him before step 4: the step ends on the tick it begins. Assert his vest2 can be looted from him. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op03: step 4 kill"
Expect: 1 pass, 0 fail
If stuck: He must be reachable alive or dead, never behind the arena edge.

### S067.09  Step 5: reach   [MAX] [T1]
Goal:   The column enters the depot; step 5 ends when the soldier stands at the depot marker and every living mule, six or more, has arrived.
Read:   docs/v2/mission-03.md, src/core2/scenarios/op03.ts, src/core2/objectives.ts, src/core2/column.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op03: step 5 reach". 2. Run the column path on from ford.near to depot.yard, and set the step's marker there. 3. In src/core2/objectives.ts give the reach step an optional need: column arrived within 8 m of the marker. 4. Script the soldier at the marker alone while the mules are 30 m back: the step stays open. When the last living mule arrives it ends and the run is won. 5. Run with 6 mules alive: it can be won. Assert the arrived count in the run result equals the living mules. 6. Before the win, assert restoreCheckpoint(takeCheckpoint(world)) returns to the start of step 5 with the fingerprint2 recorded on that tick.
Check:  npm run test:one -- "op03: step 5 reach"
Expect: 1 pass, 0 fail
If stuck: A downed mule must not be waited for, or the run cannot end.

### S067.10  Make it possible to fail   [STD] [T1]
Goal:   Operation 3 is lost when fewer than six mules can still arrive or the soldier falls, each with a warning first.
Read:   docs/v2/mission-03.md, src/core2/objectives.ts, src/core2/scenarios/op03.ts, src/core2/column.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op03: fail conditions". 2. In src/core2/objectives.ts give Fail an optional min; declare objectLost {id column, min 6} and soldierDown, with text keys in three languages. 3. Down mules one by one: assert losses 1 to 5 neither warn nor fail, the sixth warns with 6 left, and the seventh loses with the column key. 4. Drop the soldier's health under 40 and then to 0: warning, then lost. Script a win with 6 mules alive: no fail fires.
Check:  npm run test:one -- "op03: fail conditions"
Expect: 1 pass, 0 fail
If stuck: Six alive is still a win; five alive is the loss.

### S067.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) Lose no mule. (2) Destroy 2 enemy caches along the road. (3) Finish in under 12 minutes.
Read:   docs/v2/mission-03.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op03.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts
Do:     1. Write the test "op03: optional goals". 2. Attach the three goals of OPTIONAL[3] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op03: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S067.12  Stage the big moment   [MAX] [T1]
Goal:   When step 2 begins the cliff falls across the road ahead of the lead mule and the ambush opens from the ledge above; the scene lasts at most 8 s.
Read:   docs/v2/mission-03.md, src/core2/scenarios/op03.ts, src/core2/moment.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts, src/render/field2/fx2.ts
Do:     1. Write the test "op03: the big moment changes the ground": the moment event fires on the tick step 2 begins and not before. 2. Declare moment {atStep 2, place slide.road}: add the cover piece rockslide, flagged hard target, across the road 10 m past bend.one, and reveal every foe of this step's ledge wave, by id. 3. In the test assert on that tick the rockslide stands and each ledge foe is revealed; a tick earlier neither was so. 4. Assert the column cannot pass it, no mule or soldier is inside it, and at least one ledge foe fires within 5 s. 5. In src/render/field2/fx2.ts drop the rocks with a dust cloud. 6. Register the watch-scenario "op03:moment" in src/web/scenes.ts, starting 3 s before the trigger; look turns by the phase 65 rule.
Check:  npm run test:one -- "op03: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: The fall must land ahead of the lead mule, never on the column.
Criteria: G3.1, G3.4

### S067.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 3's big moment (The cliff comes down in front of the lead mule and the ambush opens from above.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op03.ts, src/render/field2/fx2.ts, docs/v2/mission-03.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op03.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op03:moment" for 14 s; it starts 3 s before the moment (when step 2 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op03:moment 14; this is seen: The cliff comes down in front of the lead mule and the ambush opens from above. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S067.14  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: The ambush leader carries a route card in an army clerk's handwriting.
Read:   docs/v2/mission-03.md, src/core2/items.ts, src/core2/scenarios/op03.ts, src/core2/facts.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts
Do:     1. Write the test "op03: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op03", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. If no step of the chain requires this item, script a win that never touches it: assert the mission is won and the fact is not set. If a step does require it, assert instead that the fact is set when that step ends.
Check:  npm run test:one -- "op03: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S067.15  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 3 (C4, the mounted machine-gun, fuel drums that explode; gola-baaz, machine-gun wala) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-03.md, src/core2/scenarios/op03.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts
Do:     1. Write the test "op03: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op03: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S067.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 3 has at least 8 radio lines from guru, bhola, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-03.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts
Do:     1. Write the test "op03: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op03.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op03: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S067.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 3 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-03.md, src/core2/scenarios/op03.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts
Do:     1. Write the test "op03: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op03: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S067.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 3 can be played in two styles: from cover with automatic fire, and by going round with the khukri, grenades or placed traps.
Read:   docs/v2/mission-03.md, src/core2/scenarios/op03.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op03.ts, test/core2/ops/op03.test.ts
Do:     1. Write the test "op03: two styles". 2. Script the test player to win fight A from cover: assert every kill was by gunfire and he was behind cover for at least 70% of the fight. 3. Script it again along the covered side route: assert fight A is won with at most 20 rounds fired and at least 2 kills by khukri, grenade or trap. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op03: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S067.19  Dress the place   [MAX] [T5]
Goal:   Operation 3 looks like its place and hour (The river road to the upper posts; bright day) and its step places can be told apart, and the things its steps place are recognisable.
Read:   docs/v2/mission-03.md, src/core2/scenarios/op03.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op03.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Draw the mule column and the rockslide with simple models in src/render/field2/world.ts; the things view lines up one of each. 4. Register the see-scene "op03:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things.
Check:  SEE: npm run see -- op03:views; four labelled views are present, in each place view the ground is lit by daylight, each place view holds a landmark the other two do not, and the things view shows a mule with its load and the rockslide, each its own recognisable shape, not a box
Expect: Four views; the hour is right; three different landmarks.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S067.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 3 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-03.md, src/app2/brief2.ts, src/core2/scenarios/op03.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op03". 2. Make sure Operation 3 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.3.name, op.3.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op03", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op03" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op03"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S067.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 3 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op03.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op03.ts
Do:     1. Run npm run play2 -- op03 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op03 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S067.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 3 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 2.07), and under 1.3 times in the starting calibre alone (model: 0.55).
Read:   tools/loot-sim.ts, src/core2/scenarios/op03.ts, design2/loot.json
Change: src/core2/scenarios/op03.ts
Do:     1. Run node tools/loot-sim.ts op03. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op03
Expect: Exit code 0; a line "loot-sim op03: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S067.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 3 three times on his phone and answered the six questions.
Read:   docs/v2/mission-03.md
Change: docs/v2/playtest/op03.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 3 (Rasad Ka Raasta) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-03.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op03.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 3; docs/v2/playtest/op03.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S067.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 3 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op03.md, docs/v2/mission-03.md, src/core2/scenarios/op03.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op03.ts, docs/v2/playtest/op03.md, test/core2/ops/op03.test.ts
Do:     1. Write the test "op03: the owner's answers are applied": docs/v2/playtest/op03.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op03 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op03: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S067.25  Phase gate: Operation 3: Rasad Ka Raasta   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S067/spec.md, specs/S067/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S067/tasks.md, docs/v2/SCORE.md, specs/S067/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
