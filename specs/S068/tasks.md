# S068 Operation 4: Baaz Ki Nazar: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S068.01 [STD] [T1] Write the chain of steps
- [ ] S068.02 [MAX] [T2] Build the map as data
- [ ] S068.03 [MAX] [T1] Place the enemies and their lives
- [ ] S068.04 [STD] [T1] Set the start kit and the loot
- [ ] S068.05 [MAX] [T1] Build the boss: Baaz
- [ ] S068.06 [MAX] [T1] Step 1: reach
- [ ] S068.07 [MAX] [T1] Step 2: collect
- [ ] S068.08 [MAX] [T1] Step 3: mark
- [ ] S068.09 [MAX] [T1] Step 4: kill
- [ ] S068.10 [MAX] [T1] Step 5: extract
- [ ] S068.11 [STD] [T1] Make it possible to fail
- [ ] S068.12 [STD] [T1] Track the three optional goals
- [ ] S068.13 [MAX] [T1] Stage the big moment
- [ ] S068.14 [MAX] [T5] Watch the big moment
- [ ] S068.15 [STD] [T1] Plant what is learned
- [ ] S068.16 [STD] [T1] Introduce what is new
- [ ] S068.17 [MAX] [T1] Write its radio
- [ ] S068.18 [MAX] [T1] Prove two ways to beat him
- [ ] S068.19 [MAX] [T5] Dress the place
- [ ] S068.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S068.21 [MAX] [T4] Let the test player finish it
- [ ] S068.22 [STD] [T2] Check the ammunition
- [ ] S068.23 [YOU] [T5] Ask the owner to play it
- [ ] S068.24 [MAX] [T1] Tune it from his answers
- [ ] S068.25 [STD] [T2] Phase gate: Operation 4: Baaz Ki Nazar

### S068.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 4's chain is reach, collect, mark, kill, extract, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-04.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts
Do:     1. Write the test "op04: its steps". 2. Create src/core2/scenarios/op04.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.4.step.1 and so on). Register it as "op04" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, collect, mark, kill, extract, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op04: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S068.02  Build the map as data   [MAX] [T2]
Goal:   Operation 4 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-04.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op04.ts
Change: src/core2/scenarios/op04.ts
Do:     1. Lay out The first ridge above the valley in src/core2/scenarios/op04.ts from prefabs and zones, about 192 by 268 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, lamps and fires that matter in the dark, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op04 and fix every problem it prints.
Check:  node tools/map-check.ts op04
Expect: Last line: map-check op04: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S068.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 4 holds its roster (1 nishanchi, 6 bandookchi, 3 pehredar) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-04.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op04.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts
Do:     1. Write the test "op04: roster matches design". 2. Place 10 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind, that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op04: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.

### S068.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: INSAS, pistol, 2 dhuaan; and that the loot worth finding is on the map and reachable: Nishanchi rifle, scope 4x, helmet 2.
Read:   docs/v2/mission-04.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op04.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts
Do:     1. Write the test "op04: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op04: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S068.05  Build the boss: Baaz   [MAX] [T1]
Goal:   A test proves Baaz has 3 phases, each starting on its condition with a visible change, and health 260.
Read:   docs/v2/BOSSES.md, src/core2/boss.ts, src/core2/scenarios/op04.ts
Change: src/core2/bosses/baaz.ts, test/core2/ops/op04.test.ts, src/core2/scenarios/op04.ts
Do:     1. Write the test "baaz: phases". 2. Create src/core2/bosses/baaz.ts on the boss framework: A sniper who owns a ridge. Three nests; he moves between them after two shots; he shoots lamps, ropes and your cover. 3. Phases in short: Pin / Hunt / Duel. Their full text is in BOSSES.md. 4. Assert his health is 260, each phase starts on its condition and not before, and emits a phase event the renderer can show. 5. Run one scripted fight through every phase: assert each behaviour BOSSES.md names for a phase happens at least once in that phase, as an event. 6. Place him in the scenario at the step that brings him.
Check:  npm run test:one -- "baaz: phases"
Expect: 1 pass, 0 fail
If stuck: Read BOSSES.md for the complete phase text before writing code.
Criteria: F6.1

### S068.06  Step 1: reach   [MAX] [T1]
Goal:   The soldier can cross 200 m of slope under Baaz's scope by cover hops and smoke; step 1 ends at the observation rock.
Read:   docs/v2/mission-04.md, src/core2/scenarios/op04.ts, src/core2/objectives.ts, src/core2/boss.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts
Do:     1. Write the test "op04: step 1 reach". 2. Set the marker rock.watch 200 m along the slope from the start, with a low rock every 15 to 25 m, and Baaz at nest.one with a clear line to the open parts. 3. Script a straight run ignoring cover: assert Baaz locks and hits the soldier at least once. 4. Script hops between rocks, moving after each shot, with both smoke on the two widest gaps: assert he reaches the rock alive on seeds 1 to 5. 5. Assert the step is open at 3.1 m and done at 3.0 m, and at least 2 Baaz shots were fired. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op04: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: Move rocks or his nest, never his aim numbers, if the crossing is impossible.

### S068.07  Step 2: collect   [MAX] [T1]
Goal:   The dead spotter's hide holds the Nishanchi rifle and binoculars; step 2 ends only when the rifle, id dmr, is in the soldier's pack.
Read:   docs/v2/mission-04.md, src/core2/scenarios/op04.ts, src/core2/objectives.ts, src/core2/data/items.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts
Do:     1. Write the test "op04: step 2 collect". 2. At hide.one near rock.watch place the dead spotter's body with a dmr, ammo_7.62_ball for two magazines beyond the loaded one, an att_scope4 and binoculars (our choice: step 3 needs them). 3. Script taking the binoculars and scope only: the step stays open. Take the dmr: it ends. 4. Assert INSAS stays carried beside the dmr in the two long slots, the dmr has a full magazine, and Baaz cannot see into the hide. 5. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op04: step 2 collect"
Expect: 1 pass, 0 fail
If stuck: Without the binoculars step 3 cannot be done, so they must lie in the same hide.

### S068.08  Step 3: mark   [MAX] [T1]
Goal:   The soldier finds Baaz's three nests with the binoculars; step 3 ends when all three are marked.
Read:   docs/v2/mission-04.md, src/core2/scenarios/op04.ts, src/core2/objectives.ts, src/core2/tools.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts
Do:     1. Write the test "op04: step 3 mark". 2. Place nest.one, nest.two and nest.three 100 to 220 m from hide.one (within binocular range, design2/view.json), each visible from a different spot. 3. Set the step's tool to doorbeen with those three marks. The phase 44 binoculars must be held and raised on a nest. 4. Script each mark: after two the step is open, after three it ends. A plain look, a double tap, or the glasses on bare rock marks nothing. 5. Assert each nest is marked once only and the counter reads 1, 2 and 3 of 3. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op04: step 3 mark"
Expect: 1 pass, 0 fail
If stuck: Check each nest has a clear line from a covered viewing spot.

### S068.09  Step 4: kill   [MAX] [T1]
Goal:   Baaz is beaten: he moves nest after two shots and leaves a false glint behind; step 4 ends only when he is dead.
Read:   docs/v2/mission-04.md, src/core2/scenarios/op04.ts, src/core2/boss.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts, src/core2/boss.ts
Do:     1. Write the test "op04: step 4 kill". 2. Baaz himself (health 260, three phases, nest moves, false glint) is built by the pocket titled "Build the boss: Baaz". Make him, id baaz, the step's named target. 3. Script drawing two shots: assert he leaves that nest, at least one false glint shows at a nest he is not in, and a shot at it does not harm him. 4. Kill him: the step ends, and not while he lives. Assert no surrender and no capture is possible. 5. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op04: step 4 kill"
Expect: 1 pass, 0 fail
If stuck: Do not build a second Baaz here; use the boss as that pocket made him.

### S068.10  Step 5: extract   [MAX] [T1]
Goal:   The soldier climbs to Baaz's nest and takes the logbook; step 5 ends at the exit only with the logbook taken and every earlier step done.
Read:   docs/v2/mission-04.md, src/core2/scenarios/op04.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op04: step 5 extract". 2. Put the logbook at nest.three with exit.nest 3 m beside it, reached by a climbing path that does not use the footbridge. 3. The logbook is taken by a 2 s hold within 1.5 m and sets fact intel.op04. In src/core2/objectives.ts give extract an optional need fact. 4. Script reaching the exit without the logbook: the step stays open. Take it and stand at the exit: it ends and the run is won. 5. Assert a path to the nest exists with the footbridge removed, and reaching the exit during step 4 does nothing. 6. Before the win, assert restoreCheckpoint(takeCheckpoint(world)) returns to the start of step 5 with the fingerprint2 recorded on that tick.
Check:  npm run test:one -- "op04: step 5 extract"
Expect: 1 pass, 0 fail
If stuck: The logbook is a fact, not a pack item, so a full pack cannot block the end.

### S068.11  Make it possible to fail   [STD] [T1]
Goal:   A test proves Operation 4 fails in exactly these cases, each with its own message and a warning before it: You fall.
Read:   docs/v2/mission-04.md, src/core2/objectives.ts, src/core2/scenarios/op04.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts
Do:     1. Write the test "op04: fail conditions". 2. Add each fail condition to scenario.fails with one of the Fail kinds of src/core2/objectives.ts, a text key in three languages (strings register), and a warning event when it is close (one more loss allowed, or 20 s left). 3. Script each case: assert the warning came first, the mission ends with that reason, and the last checkpoint is offered. 4. Script a full win: assert no fail reason fired.
Check:  npm run test:one -- "op04: fail conditions"
Expect: 1 pass, 0 fail
If stuck: A fail the player did not see coming is a design fault: check the warning fires first.

### S068.12  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) Never be hit by Baaz. (2) Finish him with a shot from over 100 m. (3) Find the second hide.
Read:   docs/v2/mission-04.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op04.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts
Do:     1. Write the test "op04: optional goals". 2. Attach the three goals of OPTIONAL[4] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op04: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S068.13  Stage the big moment   [MAX] [T1]
Goal:   When step 4 begins Baaz shoots out the lamp above the soldier and then the footbridge rope, dropping the bridge; the scene lasts at most 8 s.
Read:   docs/v2/mission-04.md, src/core2/scenarios/op04.ts, src/core2/moment.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts, src/render/field2/fx2.ts
Do:     1. Write the test "op04: the big moment changes the ground": the moment event fires on the tick step 4 begins and not before. 2. Declare moment {atStep 4, place bridge.foot}: switch off the light lamp.hide, remove the path bridge.foot, and reveal baaz at the nest he holds. 3. In the test assert on that tick the lamp is off, no walking path crosses the bridge span and baaz is revealed; a tick earlier all three were otherwise. 4. Assert every step 4 and 5 place can still be walked to by the long way, and that the soldier standing on the bridge is moved to its near end, unhurt. 5. Draw two muzzle flashes far off, lamp glass and the falling bridge in src/render/field2/fx2.ts. 6. Register the watch-scenario "op04:moment" in src/web/scenes.ts, starting 3 s before the trigger; look turns by the phase 65 rule.
Check:  npm run test:one -- "op04: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: Never drop the player into the gorge; the shot takes the route, not his life.
Criteria: G3.1, G3.4

### S068.14  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 4's big moment (He shoots out the lamp above you, then the rope of the footbridge you meant to use.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op04.ts, src/render/field2/fx2.ts, docs/v2/mission-04.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op04.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op04:moment" for 14 s; it starts 3 s before the moment (when step 4 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op04:moment 14; this is seen: He shoots out the lamp above you, then the rope of the footbridge you meant to use. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S068.15  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: His logbook lists our patrol times for a month. The last pages are in a different hand.
Read:   docs/v2/mission-04.md, src/core2/items.ts, src/core2/scenarios/op04.ts, src/core2/facts.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts
Do:     1. Write the test "op04: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op04", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. Step 5 requires the logbook: assert the fact "intel.op04" is set by taking it, and that the run cannot be won before.
Check:  npm run test:one -- "op04: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S068.16  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 4 (smoke, the roll, doorbeen, the DMR, scopes; nishanchi) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-04.md, src/core2/scenarios/op04.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts
Do:     1. Write the test "op04: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op04: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S068.17  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 4 has at least 8 radio lines from tashi, guru, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-04.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op04.ts, test/core2/ops/op04.test.ts
Do:     1. Write the test "op04: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op04.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op04: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S068.18  Prove two ways to beat him   [MAX] [T1]
Goal:   A test proves Baaz can be beaten in two different ways, and not by standing in the open with a rifle.
Read:   docs/v2/BOSSES.md, src/core2/bosses/baaz.ts, src/core2/bot2.ts, src/core2/scenarios/op04.ts
Change: src/core2/bosses/baaz.ts, test/core2/ops/op04.test.ts, src/core2/scenarios/op04.ts
Do:     1. Write the test "baaz: two ways to win". 2. Place in the scenario whatever the two ways need, as things the player himself triggers (never something that happens by itself). 3. Script the test player for the first way: Counter-snipe with the DMR while he works the bolt. 4. Script it for the second: Close in under smoke and finish him at his nest. 5. Assert both scripts win on at least 6 of 10 seeds, each using the thing its way names, and that plain rifle fire from the open loses on at least 8 of 10.
Check:  npm run test:one -- "baaz: two ways to win"
Expect: 1 pass, 0 fail
If stuck: If standing and shooting works, he is a bag of health, not a boss.
Criteria: F6.3

### S068.19  Dress the place   [MAX] [T5]
Goal:   Operation 4 looks like its place and hour (The first ridge above the valley; evening, long shadows) and its step places can be told apart, and the things its steps place are recognisable.
Read:   docs/v2/mission-04.md, src/core2/scenarios/op04.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op04.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Draw the dead spotter, the logbook and the footbridge, standing and fallen with simple models in src/render/field2/world.ts; the things view lines up one of each. 4. Register the see-scene "op04:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things.
Check:  SEE: npm run see -- op04:views; four labelled views are present, in each place view the sky shows dusk or dawn colour (neither midday blue nor black) and cover on the ground can still be told from the ground, each place view holds a landmark the other two do not, and the things view shows the dead spotter, the logbook and the standing and fallen footbridge, each its own recognisable shape, not a box
Expect: Four views; the hour is right; three different landmarks.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S068.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 4 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-04.md, src/app2/brief2.ts, src/core2/scenarios/op04.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op04". 2. Make sure Operation 4 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.4.name, op.4.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op04", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op04" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op04"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S068.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 4 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op04.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op04.ts
Do:     1. Run npm run play2 -- op04 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op04 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S068.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 4 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 2.74), and under 1.3 times in the starting calibre alone (model: 1.13).
Read:   tools/loot-sim.ts, src/core2/scenarios/op04.ts, design2/loot.json
Change: src/core2/scenarios/op04.ts
Do:     1. Run node tools/loot-sim.ts op04. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op04
Expect: Exit code 0; a line "loot-sim op04: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S068.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 4 three times on his phone and answered the six questions.
Read:   docs/v2/mission-04.md
Change: docs/v2/playtest/op04.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 4 (Baaz Ki Nazar) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-04.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op04.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 4; docs/v2/playtest/op04.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S068.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 4 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op04.md, docs/v2/mission-04.md, src/core2/scenarios/op04.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op04.ts, docs/v2/playtest/op04.md, test/core2/ops/op04.test.ts
Do:     1. Write the test "op04: the owner's answers are applied": docs/v2/playtest/op04.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op04 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op04: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S068.25  Phase gate: Operation 4: Baaz Ki Nazar   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S068/spec.md, specs/S068/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S068/tasks.md, docs/v2/SCORE.md, specs/S068/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
