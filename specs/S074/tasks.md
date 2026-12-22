# S074 Operation 10: Top Wala Morcha: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S074.01 [STD] [T1] Write the chain of steps
- [ ] S074.02 [MAX] [T2] Build the map as data
- [ ] S074.03 [MAX] [T1] Place the enemies and their lives
- [ ] S074.04 [STD] [T1] Set the start kit and the loot
- [ ] S074.05 [MAX] [T1] Step 1: collect
- [ ] S074.06 [MAX] [T1] Step 2: destroy
- [ ] S074.07 [MAX] [T1] Step 3: kill
- [ ] S074.08 [MAX] [T1] Step 4: survive
- [ ] S074.09 [MAX] [T1] Step 5: extract
- [ ] S074.10 [STD] [T1] Make it possible to fail
- [ ] S074.11 [STD] [T1] Track the three optional goals
- [ ] S074.12 [MAX] [T1] Stage the big moment
- [ ] S074.13 [MAX] [T5] Watch the big moment
- [ ] S074.14 [STD] [T1] Plant what is learned
- [ ] S074.15 [STD] [T1] Introduce what is new
- [ ] S074.16 [MAX] [T1] Write its radio
- [ ] S074.17 [MAX] [T1] Shape the two main fights
- [ ] S074.18 [MAX] [T1] Prove a second way through
- [ ] S074.19 [MAX] [T5] Dress the place
- [ ] S074.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S074.21 [MAX] [T4] Let the test player finish it
- [ ] S074.22 [STD] [T2] Check the ammunition
- [ ] S074.23 [YOU] [T5] Ask the owner to play it
- [ ] S074.24 [MAX] [T1] Tune it from his answers
- [ ] S074.25 [STD] [T2] Phase gate: Operation 10: Top Wala Morcha

### S074.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 10's chain is collect, destroy, kill, survive, extract, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-10.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts
Do:     1. Write the test "op10: its steps". 2. Create src/core2/scenarios/op10.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.10.step.1 and so on). Register it as "op10" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are collect, destroy, kill, survive, extract, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op10: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S074.02  Build the map as data   [MAX] [T2]
Goal:   Operation 10 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-10.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op10.ts
Change: src/core2/scenarios/op10.ts
Do:     1. Lay out Three mortar pits on a windy shoulder in src/core2/scenarios/op10.ts from prefabs and zones, about 192 by 268 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op10 and fix every problem it prints.
Check:  node tools/map-check.ts op10
Expect: Last line: map-check op10: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S074.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 10 holds its roster (6 topwala, 1 dronewala, 8 bandookchi, 1 sardar, 3 pehredar) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-10.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op10.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts
Do:     1. Write the test "op10: roster matches design". 2. Place 19 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (5 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op10: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S074.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: your rifle, pistol, 1 dhuaan; and that the loot worth finding is on the map and reachable: C4 x4, helmet 3, extended magazine.
Read:   docs/v2/mission-10.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op10.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts
Do:     1. Write the test "op10: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op10: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S074.05  Step 1: collect   [MAX] [T1]
Goal:   The soldier reaches the supply drop before the enemy party spoils it and takes the C4; step 1 ends when C4 is in his pack.
Read:   docs/v2/mission-10.md, src/core2/scenarios/op10.ts, src/core2/objectives.ts, src/core2/placed.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op10: step 1 collect". 2. Put crate drop.supply with 3 c4, health 100. A party of 3 from the roster walks to it, arriving at knob op10.drop 60 s (48 to 72). 3. In src/core2/objectives.ts a contested crate: each foe within 2 m drains 7 a second; at 0 it is lost. 4. Script arriving at 40 s: take the c4, step done. Script waiting: assert the party arrives and the crate is lost. 5. Assert taking a helmet or magazine leaves the step open, and foes cannot drain the crate once the C4 is taken. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op10: step 1 collect"
Expect: 1 pass, 0 fail
If stuck: C4 carries at 3, one for each pit; put any spare elsewhere.

### S074.06  Step 2: destroy   [MAX] [T1]
Goal:   All three mortar pits are destroyed with C4 in any order, each blast warning the rest; step 2 ends on the third.
Read:   docs/v2/mission-10.md, src/core2/scenarios/op10.ts, src/core2/objectives.ts, src/core2/ai/states.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op10: step 2 destroy". 2. Make pit.one, pit.two and pit.three marked hard targets (phase 39), 40 to 80 m apart, each with a topwala crew of 2. 3. In src/core2/objectives.ts, on each destroyed pit, set the surviving crews and pit guards to alert and emit pitWarned; register it. 4. Script destroying them in two different orders: each ends on the third, not the second. 5. After the first blast assert every surviving crew is alert, and a frag or 30 rounds leave a pit standing. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op10: step 2 destroy"
Expect: 1 pass, 0 fail
If stuck: A warned crew turns to its approaches; it does not leave its pit.

### S074.07  Step 3: kill   [MAX] [T1]
Goal:   The officer directing the mortars is dead or has surrendered; step 3 ends on either.
Read:   docs/v2/mission-10.md, src/core2/scenarios/op10.ts, src/core2/objectives.ts, src/core2/ai/morale.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op10: step 3 kill". 2. Put sardar officer.fire in a post behind the pits with 2 guards; he is the step's named target. 3. While he lives during step 3, every 20 s he calls one shell with a 2.2 s warning circle on the soldier's last seen place (our choice). 4. Script killing him: step done and no shell is called again. A surrender also ends it. 5. Kill him during step 2 in another run: assert step 3 ends the tick it begins. Assert at least one shell fell while he lived. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op10: step 3 kill"
Expect: 1 pass, 0 fail
If stuck: His shells use the topwala warning circle, so the player knows where not to stand.

### S074.08  Step 4: survive   [MAX] [T1]
Goal:   The enemy shells their own position and the soldier survives in the far trench; step 4 ends after the barrage.
Read:   docs/v2/mission-10.md, src/core2/scenarios/op10.ts, src/core2/hazards.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts, src/core2/hazards.ts
Do:     1. Write the test "op10: step 4 survive". 2. In src/core2/hazards.ts add a red zone over the pits and posts: 10 s warning, then 15 s; every 1 s 35 damage to anyone there outside a trench. 3. Set trench.far inside the zone's edge, a walk of under 8 s from any pit; step time knob op10.shelling 25 s, 20 to 30. 4. Script entering the trench: alive, step done at tick 750 of the step, open at 749. Stay outside: dead. 5. Assert the zone is drawn-ready data from second 0 and foes outside trenches are hurt too. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op10: step 4 survive"
Expect: 1 pass, 0 fail
If stuck: The warning must be long enough to walk, not only sprint, to the trench.

### S074.09  Step 5: extract   [MAX] [T1]
Goal:   The soldier walks out along the wire; step 5 ends at its far end and the operation is won.
Read:   docs/v2/mission-10.md, src/core2/scenarios/op10.ts, src/core2/objectives.ts, src/core2/hazards.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts
Do:     1. Write the test "op10: step 5 extract". 2. Lay a wire line of 80 m or more from trench.far to exit.wire, with 3 rock cover pieces, and put the extract marker at its end. 3. Script the walk after the barrage: assert step done at 3.0 m, open at 3.1 m, status won. 4. Script standing at exit.wire during step 4: nothing happens. 5. Assert the red zone is over before this step and the path out is clear of pit debris. 6. Before the win, assert restoreCheckpoint(takeCheckpoint(world)) returns to the start of step 5 with the fingerprint2 recorded on that tick.
Check:  npm run test:one -- "op10: step 5 extract"
Expect: 1 pass, 0 fail
If stuck: Keep any surviving guards able to be fought or slipped past.

### S074.10  Make it possible to fail   [STD] [T1]
Goal:   Operation 10 is lost when the soldier falls or the supply drop is lost before he takes the C4, each warned first.
Read:   docs/v2/mission-10.md, src/core2/objectives.ts, src/core2/scenarios/op10.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts
Do:     1. Write the test "op10: fail conditions". 2. Declare soldierDown and objectLost {id drop.supply}, with text keys in three languages; the crate fail ends once the C4 is in the pack. 3. Let foes reach the crate: assert a warning under 40 health and lost at 0. 4. Take the C4, then destroy the empty crate: assert no fail fires. 5. Drop the soldier under 40 health, then to 0. Script a full win: no fail fires.
Check:  npm run test:one -- "op10: fail conditions"
Expect: 1 pass, 0 fail
If stuck: Warn by radio as soon as the party nears the crate, not only when it is damaged.

### S074.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) All three pits within 4 minutes of the first. (2) Take no shell damage. (3) Shoot down 2 drones.
Read:   docs/v2/mission-10.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op10.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts
Do:     1. Write the test "op10: optional goals". 2. Attach the three goals of OPTIONAL[10] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op10: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S074.12  Stage the big moment   [MAX] [T1]
Goal:   When step 3 begins the shell store goes up and the blast runs along the trench line pit by pit; the scene lasts at most 8 s.
Read:   docs/v2/mission-10.md, src/core2/scenarios/op10.ts, src/core2/moment.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts, src/core2/moment.ts, src/render/field2/fx2.ts
Do:     1. Write the test "op10: the big moment changes the ground": the moment event fires on the tick step 3 begins and not before. 2. Add an optional delay in ticks to each change in src/core2/moment.ts. Declare moment {atStep 3, place shell.store}: remove trench.pit1, pit2, pit3 pieces at 0, 30, 60 ticks. 3. In the test assert on tick 0 only the first is gone, at 30 the second, at 60 the third; none before the step. 4. Assert trench.far stands, the officer's post is reachable, and a soldier within 4 m of a removed piece at its tick loses 30 health. 5. Draw the three blasts in src/render/field2/fx2.ts. 6. Register the watch-scenario "op10:moment" in src/web/scenes.ts, starting 3 s before the trigger; look turns by the phase 65 rule.
Check:  npm run test:one -- "op10: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: The far trench must survive; step 4 needs it.
Criteria: G3.1, G3.4

### S074.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 10's big moment (The shell store goes up and the blast runs along the trench line pit by pit.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op10.ts, src/render/field2/fx2.ts, docs/v2/mission-10.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op10.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op10:moment" for 14 s; it starts 3 s before the moment (when step 3 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op10:moment 14; this is seen: The shell store goes up and the blast runs along the trench line pit by pit. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S074.14  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: Their firing table is printed on our own stationery.
Read:   docs/v2/mission-10.md, src/core2/items.ts, src/core2/scenarios/op10.ts, src/core2/facts.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts
Do:     1. Write the test "op10: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op10", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. If no step of the chain requires this item, script a win that never touches it: assert the mission is won and the fact is not set. If a step does require it, assert instead that the fact is set when that step ends.
Check:  npm run test:one -- "op10: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S074.15  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 10 (the supply drop, the red zone, drones; top wale, drone wala) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-10.md, src/core2/scenarios/op10.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts
Do:     1. Write the test "op10: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op10: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S074.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 10 has at least 8 radio lines from meera, bhola, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-10.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts
Do:     1. Write the test "op10: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op10.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op10: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S074.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 10 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-10.md, src/core2/scenarios/op10.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts
Do:     1. Write the test "op10: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op10: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S074.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 10 can be played in two styles: from cover with automatic fire, and by going round with the khukri, grenades or placed traps.
Read:   docs/v2/mission-10.md, src/core2/scenarios/op10.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op10.ts, test/core2/ops/op10.test.ts
Do:     1. Write the test "op10: two styles". 2. Script the test player to win fight A from cover: assert every kill was by gunfire and he was behind cover for at least 70% of the fight. 3. Script it again along the covered side route: assert fight A is won with at most 20 rounds fired and at least 2 kills by khukri, grenade or trap. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op10: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S074.19  Dress the place   [MAX] [T5]
Goal:   Operation 10 looks like its place and hour (Three mortar pits on a windy shoulder; day, wind and snow dust) and its step places can be told apart, and the things its steps place are recognisable.
Read:   docs/v2/mission-10.md, src/core2/scenarios/op10.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op10.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Draw the supply crate, the three mortar pits, the shell store, the trenches and the wire line with simple models in src/render/field2/world.ts; the things view lines up one of each. 4. Register the see-scene "op10:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things.
Check:  SEE: npm run see -- op10:views; four labelled views are present, in each place view the ground is lit by daylight, blowing snow is visible, each place view holds a landmark the other two do not, and the things view shows the supply crate, a mortar pit, the shell store, a trench and the wire, each its own recognisable shape, not a box
Expect: Four views; the hour is right; three different landmarks.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S074.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 10 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-10.md, src/app2/brief2.ts, src/core2/scenarios/op10.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op10". 2. Make sure Operation 10 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.10.name, op.10.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op10", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op10" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op10"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S074.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 10 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op10.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op10.ts
Do:     1. Run npm run play2 -- op10 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op10 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S074.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 10 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 1.92), and under 1.3 times in the starting calibre alone (model: 0.68).
Read:   tools/loot-sim.ts, src/core2/scenarios/op10.ts, design2/loot.json
Change: src/core2/scenarios/op10.ts
Do:     1. Run node tools/loot-sim.ts op10. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op10
Expect: Exit code 0; a line "loot-sim op10: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S074.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 10 three times on his phone and answered the six questions.
Read:   docs/v2/mission-10.md
Change: docs/v2/playtest/op10.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 10 (Top Wala Morcha) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-10.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op10.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 10; docs/v2/playtest/op10.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S074.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 10 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op10.md, docs/v2/mission-10.md, src/core2/scenarios/op10.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op10.ts, docs/v2/playtest/op10.md, test/core2/ops/op10.test.ts
Do:     1. Write the test "op10: the owner's answers are applied": docs/v2/playtest/op10.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op10 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op10: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S074.25  Phase gate: Operation 10: Top Wala Morcha   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S074/spec.md, specs/S074/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S074/tasks.md, docs/v2/SCORE.md, specs/S074/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
