# S069 Operation 5: Raat Ka Shikar: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S069.01 [STD] [T1] Write the chain of steps
- [ ] S069.02 [MAX] [T2] Build the map as data
- [ ] S069.03 [MAX] [T1] Place the enemies and their lives
- [ ] S069.04 [STD] [T1] Set the start kit and the loot
- [ ] S069.05 [MAX] [T1] Step 1: reach
- [ ] S069.06 [MAX] [T1] Step 2: destroy
- [ ] S069.07 [MAX] [T1] Step 3: kill
- [ ] S069.08 [MAX] [T1] Step 4: collect
- [ ] S069.09 [MAX] [T1] Step 5: extract
- [ ] S069.10 [STD] [T1] Make it possible to fail
- [ ] S069.11 [STD] [T1] Track the three optional goals
- [ ] S069.12 [MAX] [T1] Stage the big moment
- [ ] S069.13 [MAX] [T5] Watch the big moment
- [ ] S069.14 [STD] [T1] Plant what is learned
- [ ] S069.15 [STD] [T1] Introduce what is new
- [ ] S069.16 [MAX] [T1] Write its radio
- [ ] S069.17 [MAX] [T1] Shape the two main fights
- [ ] S069.18 [MAX] [T1] Prove a second way through
- [ ] S069.19 [MAX] [T5] Dress the place
- [ ] S069.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S069.21 [MAX] [T4] Let the test player finish it
- [ ] S069.22 [STD] [T2] Check the ammunition
- [ ] S069.23 [YOU] [T5] Ask the owner to play it
- [ ] S069.24 [MAX] [T1] Tune it from his answers
- [ ] S069.25 [STD] [T2] Phase gate: Operation 5: Raat Ka Shikar

### S069.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 5's chain is reach, destroy, kill, collect, extract, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-05.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: its steps". 2. Create src/core2/scenarios/op05.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.5.step.1 and so on). Register it as "op05" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, destroy, kill, collect, extract, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op05: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S069.02  Build the map as data   [MAX] [T2]
Goal:   Operation 5 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-05.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op05.ts
Change: src/core2/scenarios/op05.ts
Do:     1. Lay out A camp in the devdar forest in src/core2/scenarios/op05.ts from prefabs and zones, about 176 by 246 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, lamps and fires that matter in the dark, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op05 and fix every problem it prints.
Check:  node tools/map-check.ts op05
Expect: Last line: map-check op05: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S069.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 5 holds its roster (9 pehredar, 6 bandookchi, 2 radiowala, 1 sardar) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-05.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op05.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: roster matches design". 2. Place 18 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (4 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op05: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S069.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: pistol with suppressor, khukri, taar-kaat; your rifle is slung; and that the loot worth finding is on the map and reachable: raat ka chashma, subsonic 9 mm, SMG.
Read:   docs/v2/mission-05.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op05.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op05: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S069.05  Step 1: reach   [MAX] [T1]
Goal:   The soldier can reach the camp fence unseen and cut through it; step 1 ends at the marker just inside the fence.
Read:   docs/v2/mission-05.md, src/core2/scenarios/op05.ts, src/core2/objectives.ts, src/core2/tools.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: step 1 reach". 2. Ring the camp with fence cover and put the marker camp.inside 4 m beyond one dark stretch, with a bush lane leading to it. 3. Script the crouched lane, a 2 s cut with the taar-kaat (phase 44) and the walk in: assert zero shout events on seeds 1 to 5 and step done at 3 m. 4. Without the cut, assert no walking path reaches the marker and the step stays open. 5. Script a standing run under a lamp: assert at least one shout. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op05: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: The fence must close the whole camp, or cutting is never needed.

### S069.06  Step 2: destroy   [MAX] [T1]
Goal:   Stopping the generator by switch or bullet darkens the camp; step 2 ends on the tick the generator stops.
Read:   docs/v2/mission-05.md, src/core2/scenarios/op05.ts, src/core2/objectives.ts, src/core2/light.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op05: step 2 destroy". 2. Place Device camp.generator (phase 43) with every camp lamp wired to it; fires stay. Make it the destroy step's named target. 3. In src/core2/objectives.ts let destroy count a Device as destroyed when its deviceOff event fires. 4. Script a 1 s switch within 2 m: the step ends, every wired lamp is off and no noise exists. In a second run shoot it: same end, 12 m noise. 5. Assert at least 6 lamps were lit before, and that switching another device does not end the step. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op05: step 2 destroy"
Expect: 1 pass, 0 fail
If stuck: The generator must stand inside the fence and behind cover from the nearest sentry.

### S069.07  Step 3: kill   [MAX] [T1]
Goal:   Both radio men are silenced; step 3 ends when both are dead or surrendered, and a finished call brings reinforcements.
Read:   docs/v2/mission-05.md, src/core2/scenarios/op05.ts, src/core2/objectives.ts, src/core2/ai/kinds/radiowala.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: step 3 kill". 2. Place radio.a and radio.b, the two radiowala, 30 m or more apart, each with a routine that leaves him alone for part of it. Name both as targets. 3. Set the radio man's reinforcement wave from a camp edge entry outside the view. 4. Script two quiet kills: after one the step is open, after two it ends and no wave came. 5. Let one be alarmed and live 10 s: assert one wave enters, the step still ends when both fall, and it can still be won. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op05: step 3 kill"
Expect: 1 pass, 0 fail
If stuck: A call costs the player a harder fight, never the step itself.

### S069.08  Step 4: collect   [MAX] [T1]
Goal:   The soldier takes the map from the command tent; step 4 ends only when the map is in his pack.
Read:   docs/v2/mission-05.md, src/core2/scenarios/op05.ts, src/core2/objectives.ts, src/core2/data/items.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts, design2/items.json, src/core2/data/items.ts
Do:     1. Write the test "op05: step 4 collect". 2. Add item map (intel, weight 1, tier durlabh, stack 1) to design2/items.json and src/core2/data/items.ts, with its name in three languages. 3. Lay it on the table inside tent.command, with the sardar on a routine around the tent. 4. Script taking it past the living sardar: the step ends. Taking any other item in the camp leaves it open. 5. Assert the map is not on the sardar's body or in any loot roll, on two attempt seeds. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op05: step 4 collect"
Expect: 1 pass, 0 fail
If stuck: Taking the map must not require harming the officer; an optional goal depends on it.

### S069.09  Step 5: extract   [MAX] [T1]
Goal:   The soldier leaves by the stream; step 5 ends at the stream exit only with the four earlier steps done.
Read:   docs/v2/mission-05.md, src/core2/scenarios/op05.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: step 5 extract". 2. Lay a stream bed from tent.command to exit.stream at the map edge with bank cover, and set the extract marker there, 3 m radius. 3. Script reaching the exit before the map is taken: nothing happens. 4. Script the full quiet walk out along the stream in the dark: assert step 5 ends on arrival at 3 m and not at 3.1 m, and the run is won. 5. Assert the fence does not close the stream exit and the path back needs no second cut. 6. Before the win, assert restoreCheckpoint(takeCheckpoint(world)) returns to the start of step 5 with the fingerprint2 recorded on that tick.
Check:  npm run test:one -- "op05: step 5 extract"
Expect: 1 pass, 0 fail
If stuck: Leaving must be possible with torches on; keep one dark stretch along the bank.

### S069.10  Make it possible to fail   [STD] [T1]
Goal:   Operation 5 is lost on the third separate alarm or when the soldier falls, each with a warning first.
Read:   docs/v2/mission-05.md, src/core2/objectives.ts, src/core2/scenarios/op05.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op05: fail conditions". 2. Give Fail an optional count in src/core2/objectives.ts; declare alarm {count 3} and soldierDown, with text keys in three languages. 3. An alarm is a shout with no shout in the 20 s before it (knob op05.alarmgap, range 10 to 30). 4. Force three shout groups 30 s apart: the first passes, the second warns, the third loses. Five shouts inside 5 s count as one. 5. Drop the soldier under 40 health, then to 0. Script a win with two alarms: no fail fires.
Check:  npm run test:one -- "op05: fail conditions"
Expect: 1 pass, 0 fail
If stuck: One discovery makes many shouts; count the alarm, not the men.

### S069.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) Zero alarms. (2) Six or more kills with the khukri. (3) Take the map without harming the officer.
Read:   docs/v2/mission-05.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op05.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: optional goals". 2. Attach the three goals of OPTIONAL[5] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op05: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S069.12  Stage the big moment   [MAX] [T1]
Goal:   When step 3 begins the dead generator leaves every lamp out and twelve torches switch on; the scene lasts at most 8 s.
Read:   docs/v2/mission-05.md, src/core2/scenarios/op05.ts, src/core2/moment.ts, src/core2/light.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts, src/core2/moment.ts, src/render/field2/fx2.ts
Do:     1. Write the test "op05: the big moment changes the ground": the moment event fires on the tick step 3 begins and not before. 2. Declare moment {atStep 3, place camp.generator}: switch off every lamp, then give a torch light to 12 living camp foes, nearest the generator first. 3. Add a torches change kind to src/core2/moment.ts: each light follows its foe and ends when he falls. 4. In the test assert on that tick every lamp is off and there are 12 torches on distinct foes; step 3 s and assert they moved with their bearers; kill one and its torch goes out. 5. Draw each torch as a short swinging cone in src/render/field2/fx2.ts. 6. Register the watch-scenario "op05:moment" in src/web/scenes.ts, starting 3 s before the trigger; look turns by the phase 65 rule.
Check:  npm run test:one -- "op05: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: Fewer than 12 living foes means one torch each; never invent new men.
Criteria: G3.1, G3.4

### S069.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 5's big moment (The generator dies, every lamp goes out, and a dozen torches switch on.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op05.ts, src/render/field2/fx2.ts, docs/v2/mission-05.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op05.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op05:moment" for 14 s; it starts 3 s before the moment (when step 3 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op05:moment 14; this is seen: The generator dies, every lamp goes out, and a dozen torches switch on. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S069.14  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: The map shows a second camp nobody knew of, across the ridge.
Read:   docs/v2/mission-05.md, src/core2/items.ts, src/core2/scenarios/op05.ts, src/core2/facts.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op05", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. Step 4 requires the map: assert the fact "intel.op05" is set on the tick step 4 ends, and not before the map is taken.
Check:  npm run test:one -- "op05: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S069.15  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 5 (night, lamps you can put out, night goggles, suppressor and subsonic rounds, alarms and reinforcements, hiding bodies, the wire cutter) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-05.md, src/core2/scenarios/op05.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op05: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S069.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 5 has at least 8 radio lines from meera, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-05.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op05.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op05: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S069.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 5 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-05.md, src/core2/scenarios/op05.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op05: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S069.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 5 can be played in two styles: quietly, with no alarm through the first two steps, and openly.
Read:   docs/v2/mission-05.md, src/core2/scenarios/op05.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op05.ts, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: two styles". 2. Script the test player to finish steps 1 and 2: assert zero shout events (phase 15: a foe shouts when he turns alert or combat from a calmer state; this is what the alarm goals count). 3. Script it again loudly: assert at least one shout event, that reinforcements arrive, and that steps 1 and 2 still end. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op05: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S069.19  Dress the place   [MAX] [T5]
Goal:   Operation 5 looks like its place and hour (A camp in the devdar forest; night, no moon) and its step places can be told apart, and the things its steps place are recognisable.
Read:   docs/v2/mission-05.md, src/core2/scenarios/op05.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op05.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Draw the generator, running and dead, and the map on its table with simple models in src/render/field2/world.ts; the things view lines up one of each. 4. Register the see-scene "op05:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things.
Check:  SEE: npm run see -- op05:views; four labelled views are present, in each place view the sky is dark or absent and at least one lamp or fire lights the ground, each place view holds a landmark the other two do not, and the things view shows the running and dead generator and the map, each its own recognisable shape, not a box
Expect: Four views; the hour is right; three different landmarks.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S069.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 5 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-05.md, src/app2/brief2.ts, src/core2/scenarios/op05.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op05". 2. Make sure Operation 5 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.5.name, op.5.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op05", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op05" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op05"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S069.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 5 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op05.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op05.ts
Do:     1. Run npm run play2 -- op05 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op05 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S069.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 5 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 2.01), and under 1.3 times in the starting calibre alone (model: 0.71).
Read:   tools/loot-sim.ts, src/core2/scenarios/op05.ts, design2/loot.json
Change: src/core2/scenarios/op05.ts
Do:     1. Run node tools/loot-sim.ts op05. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op05
Expect: Exit code 0; a line "loot-sim op05: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S069.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 5 three times on his phone and answered the six questions.
Read:   docs/v2/mission-05.md
Change: docs/v2/playtest/op05.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 5 (Raat Ka Shikar) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-05.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op05.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 5; docs/v2/playtest/op05.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S069.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 5 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op05.md, docs/v2/mission-05.md, src/core2/scenarios/op05.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op05.ts, docs/v2/playtest/op05.md, test/core2/ops/op05.test.ts
Do:     1. Write the test "op05: the owner's answers are applied": docs/v2/playtest/op05.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op05 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op05: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S069.25  Phase gate: Operation 5: Raat Ka Shikar   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S069/spec.md, specs/S069/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S069/tasks.md, docs/v2/SCORE.md, specs/S069/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
