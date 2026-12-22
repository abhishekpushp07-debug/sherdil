# S070 Operation 6: Pul Par Kabza: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S070.01 [STD] [T1] Write the chain of steps
- [ ] S070.02 [MAX] [T2] Build the map as data
- [ ] S070.03 [MAX] [T1] Place the enemies and their lives
- [ ] S070.04 [STD] [T1] Set the start kit and the loot
- [ ] S070.05 [MAX] [T1] Step 1: reach
- [ ] S070.06 [MAX] [T1] Step 2: defuse
- [ ] S070.07 [MAX] [T1] Step 3: kill
- [ ] S070.08 [MAX] [T1] Step 4: defend
- [ ] S070.09 [MAX] [T1] Step 5: mark
- [ ] S070.10 [STD] [T1] Make it possible to fail
- [ ] S070.11 [STD] [T1] Track the three optional goals
- [ ] S070.12 [MAX] [T1] Stage the big moment
- [ ] S070.13 [MAX] [T5] Watch the big moment
- [ ] S070.14 [STD] [T1] Plant what is learned
- [ ] S070.15 [STD] [T1] Introduce what is new
- [ ] S070.16 [MAX] [T1] Write its radio
- [ ] S070.17 [MAX] [T1] Shape the two main fights
- [ ] S070.18 [MAX] [T1] Prove a second way through
- [ ] S070.19 [MAX] [T5] Dress the place
- [ ] S070.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S070.21 [MAX] [T4] Let the test player finish it
- [ ] S070.22 [STD] [T2] Check the ammunition
- [ ] S070.23 [YOU] [T5] Ask the owner to play it
- [ ] S070.24 [MAX] [T1] Tune it from his answers
- [ ] S070.25 [STD] [T2] Phase gate: Operation 6: Pul Par Kabza

### S070.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 6's chain is reach, defuse, kill, defend, mark, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-06.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts
Do:     1. Write the test "op06: its steps". 2. Create src/core2/scenarios/op06.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.6.step.1 and so on). Register it as "op06" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, defuse, kill, defend, mark, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op06: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S070.02  Build the map as data   [MAX] [T2]
Goal:   Operation 6 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-06.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op06.ts
Change: src/core2/scenarios/op06.ts
Do:     1. Lay out The old iron bridge over the gorge in src/core2/scenarios/op06.ts from prefabs and zones, about 192 by 268 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, lamps and fires that matter in the dark, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op06 and fix every problem it prints.
Check:  node tools/map-check.ts op06
Expect: Last line: map-check op06: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S070.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 6 holds its roster (10 bandookchi, 4 dhaava, 2 golabaaz, 1 sardar, 4 pehredar) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-06.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op06.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts
Do:     1. Write the test "op06: roster matches design". 2. Place 21 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (5 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op06: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S070.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: INSAS, pistol, rassi; and that the loot worth finding is on the map and reachable: carbine on the officer, compensator, jacket 2.
Read:   docs/v2/mission-06.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op06.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts
Do:     1. Write the test "op06: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op06: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S070.05  Step 1: reach   [MAX] [T1]
Goal:   The soldier gets under the bridge by the goat path without the deck watchers shouting; step 1 ends at the marker below the first truss.
Read:   docs/v2/mission-06.md, src/core2/scenarios/op06.ts, src/core2/objectives.ts, src/core2/tools.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts
Do:     1. Write the test "op06: step 1 reach". 2. Cut a goat path down the gorge side to marker under.bridge, hidden from the deck by rock, with the bridge road above watched by 2 pehredar beats. 3. Script the path crouched in fog on seeds 1 to 5: assert no shout and step done at 3.0 m, open at 3.1 m. 4. Script walking onto the deck instead: assert at least one shout, and that the step stays open until the marker is reached. 5. Assert the trusses cannot be reached by walking, only by the four ropes. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op06: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: Keep the path walkable without the rope; the rope is for the trusses.

### S070.06  Step 2: defuse   [MAX] [T1]
Goal:   All four charges on the trusses are defused by rope before the 300 second timer ends; step 2 ends on the fourth.
Read:   docs/v2/mission-06.md, src/core2/scenarios/op06.ts, src/core2/tools.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts, src/core2/tools.ts
Do:     1. Write the test "op06: step 2 defuse". 2. Place charge.1 to charge.4 at the top ends of four phase 44 ropes; step timer knob op06.timer 300 s, range 240 to 360. 3. In src/core2/tools.ts a hit of 30 or more on a hanging soldier drops him to the rope foot, costs 25 health and emits fell (our choice). 4. Script three 4 s defuses then wait to tick 9000: lost by the timer. Four defuses before it: step done. A hit at second 3 restarts a defuse. 5. Assert each charge needs its climb, one hit of 30 drops him, and one of 29 does not. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op06: step 2 defuse"
Expect: 1 pass, 0 fail
If stuck: The timer is shown from the step's first tick; defusing must work while hanging on the rope.

### S070.07  Step 3: kill   [MAX] [T1]
Goal:   The demolition officer is dead or has raised his hands; step 3 ends on either.
Read:   docs/v2/mission-06.md, src/core2/scenarios/op06.ts, src/core2/objectives.ts, src/core2/ai/morale.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts, src/core2/ai/morale.ts
Do:     1. Write the test "op06: step 3 kill". 2. Make the sardar officer.plunger the named target at bridge.farend with the plunger and 2 guards from the roster. 3. In src/core2/ai/morale.ts, for this named man only: with both guards down and the soldier within 8 m in clear sight, he surrenders. 4. Script shooting him dead: the step ends. Second run, guards shot and soldier walking in: assert he surrenders and the step ends. 5. With one guard alive at 8 m assert he does not surrender. Assert the carbine lies where he fell or gave up. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op06: step 3 kill"
Expect: 1 pass, 0 fail
If stuck: Both endings must be open on every seed; he must not flee off the map.

### S070.08  Step 4: defend   [MAX] [T1]
Goal:   The bridge holds for 180 seconds against three counter-attack waves, with barricades the soldier can build; step 4 ends on the timer.
Read:   docs/v2/mission-06.md, src/core2/scenarios/op06.ts, src/core2/objectives.ts, src/core2/placed.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts, src/core2/placed.ts
Do:     1. Write the test "op06: step 4 defend". 2. Defend bridge.post: health 300, each foe within 4 m drains 4 a second; knob op06.hold 180 s, range 144 to 216. Waves of 4 or more at 0, 60, 120 s. 3. In src/core2/placed.ts add building: a 3 s hold at one of 3 marked spots adds a sandbag_wall cover piece; moving cancels. 4. Script a defence behind two built walls: assert 3 waves entered, step open at tick 5399 and done at 5400. 5. Assert a wall appears only after 90 ticks and stops a rifle round, and foes left at the post lose the mission. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op06: step 4 defend"
Expect: 1 pass, 0 fail
If stuck: Build spots are fixed; free placing of walls is not wanted.

### S070.09  Step 5: mark   [MAX] [T1]
Goal:   The soldier fires the green flare at the signal spot for the convoy; step 5 ends then and the operation is won.
Read:   docs/v2/mission-06.md, src/core2/scenarios/op06.ts, src/core2/objectives.ts, src/core2/placed.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op06: step 5 mark". 2. Put a box with 2 hand flares at bridge.post and mark place flare.spot at the near end, tool flare (phase 63). 3. In src/core2/objectives.ts the step counts a hand flare that lands within 3 m of flare.spot and emits signal {colour green}; register the event. 4. Script a flare thrown 10 m away, then binoculars and a shot at the spot: the step stays open. A flare on the spot ends it, status won. 5. Assert both flares wasted can be replaced from the box, so the run cannot be stuck. 6. Before the win, assert restoreCheckpoint(takeCheckpoint(world)) returns to the start of step 5 with the fingerprint2 recorded on that tick.
Check:  npm run test:one -- "op06: step 5 mark"
Expect: 1 pass, 0 fail
If stuck: The box must refill to 2 flares while this step is live.

### S070.10  Make it possible to fail   [STD] [T1]
Goal:   Operation 6 is lost when the defuse timer ends, the bridge is lost or the soldier falls, each warned first.
Read:   docs/v2/mission-06.md, src/core2/objectives.ts, src/core2/scenarios/op06.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts
Do:     1. Write the test "op06: fail conditions". 2. Declare timeOut {id charges, seconds knob op06.timer}, objectLost {id bridge.post} and soldierDown, each with a text key in three languages. 3. Leave one charge: assert the warning with 30 s left, lost at 300 s. With all four defused the timer never fires. 4. Hold foes at bridge.post: warning under 40 percent of 300 health, lost at 0. 5. Drop the soldier under 40 health, then to 0. Script a full win: no fail fires.
Check:  npm run test:one -- "op06: fail conditions"
Expect: 1 pass, 0 fail
If stuck: The defuse timer must stop for good on the fourth charge.

### S070.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) All four charges safe with 90 s to spare. (2) Take the officer alive. (3) Never fall from the trusses.
Read:   docs/v2/mission-06.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op06.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts
Do:     1. Write the test "op06: optional goals". 2. Attach the three goals of OPTIONAL[6] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op06: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S070.12  Stage the big moment   [MAX] [T1]
Goal:   When step 3 begins one more charge blows, a side span drops into the fog and the bridge groans; the scene lasts at most 8 s.
Read:   docs/v2/mission-06.md, src/core2/scenarios/op06.ts, src/core2/moment.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts, src/render/field2/fx2.ts
Do:     1. Write the test "op06: the big moment changes the ground": the moment event fires on the tick step 3 begins and not before. 2. Declare moment {atStep 3, place span.side}: remove the path span.side and its cover pieces; this blast is from a hidden charge, not one of the four defused. 3. In the test assert on that tick no walking path crosses the span and each named cover piece is gone; a tick earlier they stood. Weather stays fog. 4. Assert bridge.farend, bridge.post and flare.spot are still reachable by the main deck, and no one is left standing in the gap. 5. Draw the blast and the falling span in src/render/field2/fx2.ts and add cue bridge.groan in src/web/cues.ts. 6. Register the watch-scenario "op06:moment" in src/web/scenes.ts, starting 3 s before the trigger; look turns by the phase 65 rule.
Check:  npm run test:one -- "op06: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: Take only the side span; the main deck carries steps 3 to 5.
Criteria: G3.1, G3.4

### S070.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 6's big moment (One charge goes: a side span drops into the fog and the bridge groans.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op06.ts, src/render/field2/fx2.ts, docs/v2/mission-06.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op06.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op06:moment" for 14 s; it starts 3 s before the moment (when step 3 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op06:moment 14; this is seen: One charge goes: a side span drops into the fog and the bridge groans. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S070.14  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: The officer, tied, says one thing: "You are late. He is already above the snow."
Read:   docs/v2/mission-06.md, src/core2/items.ts, src/core2/scenarios/op06.ts, src/core2/facts.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts
Do:     1. Write the test "op06: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op06", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. If no step of the chain requires this item, script a win that never touches it: assert the mission is won and the fact is not set. If a step does require it, assert instead that the fact is set when that step ends.
Check:  npm run test:one -- "op06: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S070.15  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 6 (the rope, defusing, the Sardar and morale, surrender, building a barricade) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-06.md, src/core2/scenarios/op06.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts
Do:     1. Write the test "op06: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op06: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S070.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 6 has at least 8 radio lines from guru, meera, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-06.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts
Do:     1. Write the test "op06: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op06.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op06: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S070.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 6 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-06.md, src/core2/scenarios/op06.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts
Do:     1. Write the test "op06: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op06: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S070.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 6 can be played in two styles: from cover with automatic fire, and by going round with the khukri, grenades or placed traps.
Read:   docs/v2/mission-06.md, src/core2/scenarios/op06.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op06.ts, test/core2/ops/op06.test.ts
Do:     1. Write the test "op06: two styles". 2. Script the test player to win fight A from cover: assert every kill was by gunfire and he was behind cover for at least 70% of the fight. 3. Script it again along the covered side route: assert fight A is won with at most 20 rounds fired and at least 2 kills by khukri, grenade or trap. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op06: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S070.19  Dress the place   [MAX] [T5]
Goal:   Operation 6 looks like its place and hour (The old iron bridge over the gorge; dawn fog) and its step places can be told apart, and the things its steps place are recognisable.
Read:   docs/v2/mission-06.md, src/core2/scenarios/op06.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op06.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Draw the four charges, the plunger, a barricade spot, a built barricade and the flare box with simple models in src/render/field2/world.ts; the things view lines up one of each. 4. Register the see-scene "op06:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things.
Check:  SEE: npm run see -- op06:views; four labelled views are present, in each place view the sky shows dusk or dawn colour (neither midday blue nor black) and cover on the ground can still be told from the ground, fog hides what is far, each place view holds a landmark the other two do not, and the things view shows a charge, the plunger, a build spot, a barricade and the flare box, each its own recognisable shape, not a box
Expect: Four views; the hour is right; three different landmarks.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S070.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 6 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-06.md, src/app2/brief2.ts, src/core2/scenarios/op06.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op06". 2. Make sure Operation 6 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.6.name, op.6.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op06", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op06" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op06"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S070.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 6 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op06.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op06.ts
Do:     1. Run npm run play2 -- op06 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op06 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S070.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 6 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 1.92), and under 1.3 times in the starting calibre alone (model: 0.57).
Read:   tools/loot-sim.ts, src/core2/scenarios/op06.ts, design2/loot.json
Change: src/core2/scenarios/op06.ts
Do:     1. Run node tools/loot-sim.ts op06. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op06
Expect: Exit code 0; a line "loot-sim op06: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S070.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 6 three times on his phone and answered the six questions.
Read:   docs/v2/mission-06.md
Change: docs/v2/playtest/op06.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 6 (Pul Par Kabza) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-06.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op06.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 6; docs/v2/playtest/op06.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S070.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 6 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op06.md, docs/v2/mission-06.md, src/core2/scenarios/op06.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op06.ts, docs/v2/playtest/op06.md, test/core2/ops/op06.test.ts
Do:     1. Write the test "op06: the owner's answers are applied": docs/v2/playtest/op06.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op06 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op06: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S070.25  Phase gate: Operation 6: Pul Par Kabza   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S070/spec.md, specs/S070/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S070/tasks.md, docs/v2/SCORE.md, specs/S070/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
