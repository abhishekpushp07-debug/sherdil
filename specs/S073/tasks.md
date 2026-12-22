# S073 Operation 9: Chadhai: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S073.01 [STD] [T1] Write the chain of steps
- [ ] S073.02 [MAX] [T2] Build the map as data
- [ ] S073.03 [MAX] [T1] Place the enemies and their lives
- [ ] S073.04 [STD] [T1] Set the start kit and the loot
- [ ] S073.05 [MAX] [T1] Step 1: reach
- [ ] S073.06 [MAX] [T1] Step 2: mark
- [ ] S073.07 [MAX] [T1] Step 3: destroy
- [ ] S073.08 [MAX] [T1] Step 4: survive
- [ ] S073.09 [MAX] [T1] Step 5: reach
- [ ] S073.10 [STD] [T1] Make it possible to fail
- [ ] S073.11 [STD] [T1] Track the three optional goals
- [ ] S073.12 [MAX] [T1] Stage the big moment
- [ ] S073.13 [MAX] [T5] Watch the big moment
- [ ] S073.14 [STD] [T1] Plant what is learned
- [ ] S073.15 [STD] [T1] Introduce what is new
- [ ] S073.16 [MAX] [T1] Write its radio
- [ ] S073.17 [MAX] [T1] Shape the two main fights
- [ ] S073.18 [MAX] [T1] Prove a second way through
- [ ] S073.19 [MAX] [T5] Dress the place
- [ ] S073.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S073.21 [MAX] [T4] Let the test player finish it
- [ ] S073.22 [STD] [T2] Check the ammunition
- [ ] S073.23 [YOU] [T5] Ask the owner to play it
- [ ] S073.24 [MAX] [T1] Tune it from his answers
- [ ] S073.25 [STD] [T2] Phase gate: Operation 9: Chadhai

### S073.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 9's chain is reach, mark, destroy, survive, reach, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-09.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts
Do:     1. Write the test "op09: its steps". 2. Create src/core2/scenarios/op09.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.9.step.1 and so on). Register it as "op09" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, mark, destroy, survive, reach, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op09: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S073.02  Build the map as data   [MAX] [T2]
Goal:   Operation 9 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-09.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op09.ts
Change: src/core2/scenarios/op09.ts
Do:     1. Lay out The rock wall below the snowline in src/core2/scenarios/op09.ts from prefabs and zones, about 176 by 246 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op09 and fix every problem it prints.
Check:  node tools/map-check.ts op09
Expect: Last line: map-check op09: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S073.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 9 holds its roster (9 bandookchi, 1 machinegun, 1 nishanchi, 2 golabaaz) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-09.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op09.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts
Do:     1. Write the test "op09: roster matches design". 2. Place 13 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (4 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op09: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S073.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: INSAS with UBGL and 4 rounds, rassi; and that the loot worth finding is on the map and reachable: scope 2x, garmi ka packet, carbine.
Read:   docs/v2/mission-09.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op09.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts
Do:     1. Write the test "op09: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op09: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S073.05  Step 1: reach   [MAX] [T1]
Goal:   The soldier climbs two rope pitches, resting on the ledge between them; step 1 ends at the second ledge.
Read:   docs/v2/mission-09.md, src/core2/scenarios/op09.ts, src/core2/tools.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts, src/core2/tools.ts
Do:     1. Write the test "op09: step 1 reach". 2. Place two 12 m ropes (phase 44) with a ledge between and marker ledge.two at the top of the second; a climb costs 60 stamina. 3. In src/core2/tools.ts, at 0 stamina on a rope he drops to that rope's foot and loses 40 health (our choice; emit fell). 4. Script both climbs with no rest: assert the fall on pitch two. Rest on the ledge until stamina is full: assert he arrives. 5. Assert no walking path reaches either ledge and the step is done within 3 m of ledge.two only. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op09: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: Thin air slows refilling, so the rest takes longer; that is intended.

### S073.06  Step 2: mark   [MAX] [T1]
Goal:   The soldier points out six targets for Tashi, who fires at them while a sniper hunts Tashi; step 2 ends on the sixth mark.
Read:   docs/v2/mission-09.md, src/core2/scenarios/op09.ts, src/core2/allies.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts, src/core2/allies.ts, src/core2/objectives.ts
Do:     1. Write the test "op09: step 2 mark". 2. Put Tashi on the far spur (phase 58 marksman). Give the mark step a count of 6 different foes, tool doubletap. 3. In src/core2/allies.ts an exposed marksman: after Tashi fires, the living nishanchi fires at his post 8 s later with a 3 s tell; count hits. 4. Script marking one man twice and five others: open. Mark a sixth: done. Assert Tashi fired 2 to 4 s after a mark. 5. Mark the nishanchi first: assert Tashi takes no hit after he dies. Leave him: assert one hit lands. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op09: step 2 mark"
Expect: 1 pass, 0 fail
If stuck: Exposed is opt-in; the phase 58 marksman stays untouchable elsewhere.

### S073.07  Step 3: destroy   [MAX] [T1]
Goal:   The UBGL breaks the ice bunker; step 3 ends only when the bunker is destroyed.
Read:   docs/v2/mission-09.md, src/core2/scenarios/op09.ts, src/core2/blast.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts, src/core2/blast.ts
Do:     1. Write the test "op09: step 3 destroy". 2. Place ice.bunker as the named target with 2 blast health (knob op09.bunker, 1 to 3), not a hard target, with a crew from the roster behind it. 3. In src/core2/blast.ts a 40 mm blast within 2 m takes 1 health; rifle fire takes none. A box below holds 4 more 40 mm rounds. 4. Script 30 rifle rounds: it stands. One UBGL hit: it stands. The second: it breaks, its cover goes and the step ends. 5. Spend all 4 carried rounds wide: assert the box still lets the step be finished. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op09: step 3 destroy"
Expect: 1 pass, 0 fail
If stuck: The 84 mm hard target rule must not apply, or the UBGL can never break it.

### S073.08  Step 4: survive   [MAX] [T1]
Goal:   The soldier reaches the rock shelter before the avalanche arrives 25 seconds after the step starts; step 4 ends with him alive.
Read:   docs/v2/mission-09.md, src/core2/scenarios/op09.ts, src/core2/hazards.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts, src/core2/hazards.ts
Do:     1. Write the test "op09: step 4 survive". 2. Put shelter.rock 60 to 80 m off with a boulder on its uphill side. In src/core2/hazards.ts give a lane a delay: knob op09.slide 25 s, 20 to 30. 3. The step's first tick is the mortar burst of the moment and the roar; the lane strikes at the delay with 150 damage except within 1.5 m of hard cover on the uphill side. 4. Script running there: alive, step done at tick 750 of the step, open at 749. Stay in the open: lost. 5. Assert foes in the lane in the open are hurt too and Tashi is not. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op09: step 4 survive"
Expect: 1 pass, 0 fail
If stuck: The shelter must be reachable at walking speed from the whole bunker area in thin air.

### S073.09  Step 5: reach   [MAX] [T1]
Goal:   The soldier climbs on to the upper camp; step 5 ends at its marker and the operation is won.
Read:   docs/v2/mission-09.md, src/core2/scenarios/op09.ts, src/core2/objectives.ts, src/core2/tools.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts
Do:     1. Write the test "op09: step 5 reach". 2. Set marker camp.upper with a last 12 m rope from shelter.rock and a ledge below it; 3 or more of the roster hold the camp. 3. Script the climb after resting and clearing the camp: assert step done at 3.0 m, open at 3.1 m, status won. 4. Assert the avalanche debris does not block the rope, and that the rope is the only way up. 5. Assert the run time is in the result, for the under 10 minutes goal. 6. Before the win, assert restoreCheckpoint(takeCheckpoint(world)) returns to the start of step 5 with the fingerprint2 recorded on that tick.
Check:  npm run test:one -- "op09: step 5 reach"
Expect: 1 pass, 0 fail
If stuck: The camp guards must not be able to shoot the soldier off the rope from out of sight.

### S073.10  Make it possible to fail   [STD] [T1]
Goal:   Operation 9 is lost when Tashi is hit twice or the soldier falls, each with a warning first.
Read:   docs/v2/mission-09.md, src/core2/objectives.ts, src/core2/scenarios/op09.ts, src/core2/allies.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op09: fail conditions". 2. Declare personLost {id tashi} with count 2 (the field phase 69 added) read from his hits, and soldierDown, with text keys in three languages. 3. Let the nishanchi hit once: assert a warning and no loss. A second hit loses. 4. Kill the nishanchi after one hit: assert no second hit ever comes. 5. Drop the soldier under 40 health, then to 0, once by a fall from the rope. Script a full win: no fail fires.
Check:  npm run test:one -- "op09: fail conditions"
Expect: 1 pass, 0 fail
If stuck: The first hit on Tashi is the warning; make his radio say it.

### S073.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) Tashi is never pinned. (2) No fall. (3) Top out in under 10 minutes.
Read:   docs/v2/mission-09.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op09.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts
Do:     1. Write the test "op09: optional goals". 2. Attach the three goals of OPTIONAL[9] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op09: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S073.12  Stage the big moment   [MAX] [T1]
Goal:   When step 4 begins a mortar bomb lands high above and the whole slope starts to move; the scene lasts at most 8 s.
Read:   docs/v2/mission-09.md, src/core2/scenarios/op09.ts, src/core2/moment.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts, src/render/field2/fx2.ts
Do:     1. Write the test "op09: the big moment changes the ground": the moment event fires on the tick step 4 begins and not before. 2. Declare moment {atStep 4, place slope.high}: remove the two boulders slope.one and slope.two between the bunker and shelter.rock, and add 3 low rock debris pieces on the slope. 3. In the test assert on that tick the two boulders are gone and the debris stands; a tick earlier neither was so. 4. Assert shelter.rock can still be walked to before the lane strikes, and the soldier takes no damage from the bomb. 5. Draw the burst and sliding snow in src/render/field2/fx2.ts and add cue slope.rumble in src/web/cues.ts. 6. Register the watch-scenario "op09:moment" in src/web/scenes.ts, starting 3 s before the trigger; look turns by the phase 65 rule.
Check:  npm run test:one -- "op09: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: The bomb only starts the slope; the strike comes at the lane's delay.
Criteria: G3.1, G3.4

### S073.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 9's big moment (A mortar bomb lands high above; the whole slope starts to move.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op09.ts, src/render/field2/fx2.ts, docs/v2/mission-09.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op09.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op09:moment" for 14 s; it starts 3 s before the moment (when step 4 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op09:moment 14; this is seen: A mortar bomb lands high above; the whole slope starts to move. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S073.14  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: From the top you see the road, the valley and, for the first time, the peak with its flag missing.
Read:   docs/v2/mission-09.md, src/core2/items.ts, src/core2/scenarios/op09.ts, src/core2/facts.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts
Do:     1. Write the test "op09: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op09", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. If no step of the chain requires this item, script a win that never touches it: assert the mission is won and the fact is not set. If a step does require it, assert instead that the fact is set when that step ends.
Check:  npm run test:one -- "op09: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S073.15  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 9 (marking targets for an ally, the UBGL, thin air (slower stamina), avalanche) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-09.md, src/core2/scenarios/op09.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts
Do:     1. Write the test "op09: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op09: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S073.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 9 has at least 8 radio lines from tashi, guru, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-09.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts
Do:     1. Write the test "op09: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op09.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op09: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S073.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 9 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-09.md, src/core2/scenarios/op09.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts
Do:     1. Write the test "op09: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op09: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S073.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 9 can be played in two styles: from cover with automatic fire, and by going round with the khukri, grenades or placed traps.
Read:   docs/v2/mission-09.md, src/core2/scenarios/op09.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op09.ts, test/core2/ops/op09.test.ts
Do:     1. Write the test "op09: two styles". 2. Script the test player to win fight A from cover: assert every kill was by gunfire and he was behind cover for at least 70% of the fight. 3. Script it again along the covered side route: assert fight A is won with at most 20 rounds fired and at least 2 kills by khukri, grenade or trap. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op09: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S073.19  Dress the place   [MAX] [T5]
Goal:   Operation 9 looks like its place and hour (The rock wall below the snowline; cold clear morning) and its step places can be told apart, and the things its steps place are recognisable.
Read:   docs/v2/mission-09.md, src/core2/scenarios/op09.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op09.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Draw the ice bunker, whole and broken, and the rock shelter with simple models in src/render/field2/world.ts; the things view lines up one of each. 4. Register the see-scene "op09:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things.
Check:  SEE: npm run see -- op09:views; four labelled views are present, in each place view the ground is lit by daylight, each place view holds a landmark the other two do not, and the things view shows the whole and broken ice bunker and the rock shelter, each its own recognisable shape, not a box
Expect: Four views; the hour is right; three different landmarks.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S073.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 9 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-09.md, src/app2/brief2.ts, src/core2/scenarios/op09.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op09". 2. Make sure Operation 9 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.9.name, op.9.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op09", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op09" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op09"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S073.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 9 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op09.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op09.ts
Do:     1. Run npm run play2 -- op09 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op09 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S073.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 9 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 2.16), and under 1.3 times in the starting calibre alone (model: 0.69).
Read:   tools/loot-sim.ts, src/core2/scenarios/op09.ts, design2/loot.json
Change: src/core2/scenarios/op09.ts
Do:     1. Run node tools/loot-sim.ts op09. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op09
Expect: Exit code 0; a line "loot-sim op09: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S073.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 9 three times on his phone and answered the six questions.
Read:   docs/v2/mission-09.md
Change: docs/v2/playtest/op09.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 9 (Chadhai) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-09.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op09.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 9; docs/v2/playtest/op09.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S073.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 9 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op09.md, docs/v2/mission-09.md, src/core2/scenarios/op09.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op09.ts, docs/v2/playtest/op09.md, test/core2/ops/op09.test.ts
Do:     1. Write the test "op09: the owner's answers are applied": docs/v2/playtest/op09.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op09 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op09: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S073.25  Phase gate: Operation 9: Chadhai   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S073/spec.md, specs/S073/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S073/tasks.md, docs/v2/SCORE.md, specs/S073/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
