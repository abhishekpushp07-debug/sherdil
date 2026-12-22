# S079 Operation 15: Andheri Ghaati: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S079.01 [STD] [T1] Write the chain of steps
- [ ] S079.02 [MAX] [T2] Build the map as data
- [ ] S079.03 [MAX] [T1] Place the enemies and their lives
- [ ] S079.04 [STD] [T1] Set the start kit and the loot
- [ ] S079.05 [MAX] [T1] Step 1: reach
- [ ] S079.06 [MAX] [T1] Step 2: rescue
- [ ] S079.07 [MAX] [T1] Step 3: escort
- [ ] S079.08 [MAX] [T1] Step 4: collect
- [ ] S079.09 [MAX] [T1] Step 5: extract
- [ ] S079.10 [STD] [T1] Make it possible to fail
- [ ] S079.11 [STD] [T1] Track the three optional goals
- [ ] S079.12 [MAX] [T1] Stage the big moment
- [ ] S079.13 [MAX] [T5] Watch the big moment
- [ ] S079.14 [STD] [T1] Plant what is learned
- [ ] S079.15 [STD] [T1] Introduce what is new
- [ ] S079.16 [MAX] [T1] Write its radio
- [ ] S079.17 [MAX] [T1] Shape the two main fights
- [ ] S079.18 [MAX] [T1] Prove a second way through
- [ ] S079.19 [MAX] [T5] Dress the place
- [ ] S079.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S079.21 [MAX] [T4] Let the test player finish it
- [ ] S079.22 [STD] [T2] Check the ammunition
- [ ] S079.23 [YOU] [T5] Ask the owner to play it
- [ ] S079.24 [MAX] [T1] Tune it from his answers
- [ ] S079.25 [STD] [T2] Phase gate: Operation 15: Andheri Ghaati

### S079.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 15's chain is reach, rescue, escort, collect, extract, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-15.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op15.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: its steps". 2. Create src/core2/scenarios/op15.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.15.step.1 and so on). Register it as "op15" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, rescue, escort, collect, extract, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op15: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S079.02  Build the map as data   [MAX] [T2]
Goal:   Operation 15 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-15.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op15.ts
Change: src/core2/scenarios/op15.ts
Do:     1. Lay out A night valley of terraces and watch lamps in src/core2/scenarios/op15.ts from prefabs and zones, about 208 by 291 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, lamps and fires that matter in the dark, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op15 and fix every problem it prints.
Check:  node tools/map-check.ts op15
Expect: Last line: map-check op15: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S079.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 15 holds its roster (14 pehredar, 6 bandookchi, 1 nishanchi, 1 radiowala) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-15.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op15.ts
Change: src/core2/scenarios/op15.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: roster matches design". 2. Place 22 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (4 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op15: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S079.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: suppressed pistol, khukri, 3 patakha; and that the loot worth finding is on the map and reachable: subsonic 7.62, suppressor, barf ka kapda.
Read:   docs/v2/mission-15.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op15.ts
Change: src/core2/scenarios/op15.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op15: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S079.05  Step 1: reach   [MAX] [T1]
Goal:   The soldier gets to the shepherd's house at night along a covered terrace route without one shout; the straight lit path gets him noticed.
Read:   docs/v2/mission-15.md, src/core2/scenarios/op15.ts, src/core2/objectives.ts, src/core2/light.ts
Change: src/core2/scenarios/op15.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: step 1 reach". 2. Night. Between start and house: a terrace route along walls and grass, and a straight path under two watch lamps with four pehredar on beats. 3. Script crouching the terrace route on 5 seeds: no shout event, step ends within 3 m and is open at 6 m. 4. Script walking the lit path standing: at least one sentry turns suspicious before the house. Switching one lamp off (phase 43) lowers his sight there. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op15: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: Move beats and lamps to make the quiet route fair; do not change sentry numbers.

### S079.06  Step 2: rescue   [MAX] [T1]
Goal:   Mukhbir is freed after both guards at the house are gone; from then on any hurt, or a foe holding beside him, loses the mission.
Read:   docs/v2/mission-15.md, src/core2/scenarios/op15.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op15.ts, src/core2/objectives.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: step 2 rescue". 2. Place person mukhbir in the house, held, with two pehredar guards, no deadline. 3. In src/core2/objectives.ts add to Fail personLost: onHurt (lost when his health drops below 100) and takenM 1.5 with seconds 3 (a foe that near him that long). Both count only once he is freed. 4. Script guards alive: the 2 s action fails to free him. Guards dead: freed, following, step ends. Then a foe at 1.4 m for 3 s: lost; 2.9 s: not; one blast nick: lost. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op15: step 2 rescue"
Expect: 1 pass, 0 fail
If stuck: Takedowns are phase 25's khukri. Guards beside a held man must not count as taking him.

### S079.07  Step 3: escort   [MAX] [T1]
Goal:   Mukhbir walks with the soldier past two patrols and the tower's two sweeping searchlights, hides on ruko, and reaches the marker unhurt, cable cut or not.
Read:   docs/v2/mission-15.md, src/core2/scenarios/op15.ts, src/core2/light.ts, src/core2/world.ts
Change: src/core2/scenarios/op15.ts, src/core2/searchlight.ts, src/core2/light.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: step 3 escort". 2. Create src/core2/searchlight.ts: beamLights(light, point, tick): true within 40 m, inside 8 degrees of a facing that sweeps 90 degrees every 8 s, with no high wall between. isLit in light.ts uses it. 3. Place tower_main with lights beam_a, beam_b over the path, cover tower_cable at its foot 5 m off the route, and two patrols. Escort marker 30 m short of the split tree. 4. Script a beam on the soldier at night: a foe at 30 m notices; beam away: not. Behind a wall he stays dark. 5. Script ruko as beam and patrol pass: Mukhbir waits in cover, unseen; chalo resumes; step ends only at the marker, with the beams still on. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op15: step 3 escort"
Expect: 1 pass, 0 fail
If stuck: Mukhbir follows the soldier and hides, so use people.ts followers, not column.ts, which walks its own path.

### S079.08  Step 4: collect   [MAX] [T1]
Goal:   The soldier digs the ledger out of the cache at the split tree and it is in his pack; digging elsewhere ends nothing.
Read:   docs/v2/mission-15.md, src/core2/scenarios/op15.ts, src/core2/objectives.ts, src/core2/containers.ts
Change: src/core2/scenarios/op15.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: step 4 collect". 2. At the split tree put a container (phase 45) holding one ground item, kind radio, id ledger, with a 1.5 s hold to open. A second container stands 20 m off with other loot. 3. Script opening the second and taking all: step open. Script the tree cache: hold 1.4 s gives nothing; 1.5 s opens; taking ledger ends the step. 4. Assert the ledger cannot be seen or taken before the cache is opened. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op15: step 4 collect"
Expect: 1 pass, 0 fail
If stuck: Dig is the container hold with its own text; add no new action.

### S079.09  Step 5: extract   [MAX] [T1]
Goal:   The mission is won when soldier and Mukhbir are both across the rope bridge with the ledger taken and the earlier steps done.
Read:   docs/v2/mission-15.md, src/core2/scenarios/op15.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op15.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: step 5 extract". 2. Place a bridge prefab (phase 59) about 30 m long over the drop, exit marker on the far bank, two pehredar watching the near end. 3. Script soldier across before the ledger: nothing, and the step says what is missing. With ledger, Mukhbir 10 m behind on the bridge: not won. 4. Script both within 3 m of the exit: won. Assert Mukhbir walked the bridge and never stepped off it. 5. This is the last step: on the tick it ends assert the mission status is won, and that it was not won one tick earlier.
Check:  npm run test:one -- "op15: step 5 extract"
Expect: 1 pass, 0 fail
If stuck: If followers cut across the drop, fix the bridge walk mask in the scenario.

### S079.10  Make it possible to fail   [STD] [T1]
Goal:   Operation 15 is lost in exactly two cases, each warned first: Mukhbir is hurt or taken, or the soldier falls.
Read:   docs/v2/mission-15.md, src/core2/objectives.ts, src/core2/scenarios/op15.ts
Change: src/core2/scenarios/op15.ts, src/core2/objectives.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: fail conditions". 2. scenario.fails: soldierDown; personLost id mukhbir with onHurt, takenM 1.5, seconds 3 (step 2's fields). Text keys in three languages (strings register). 3. Warnings: a living foe within 8 m of Mukhbir with a clear line; soldier under 40 health. Add that near warning in the fail rule. 4. Script each: warned, then lost once, last checkpoint offered. Foes seeing the soldier alone lose nothing. A full win: nothing fired.
Check:  npm run test:one -- "op15: fail conditions"
Expect: 1 pass, 0 fail
If stuck: Being seen is not a fail here; the optional goal Never seen is separate.

### S079.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) Never seen. (2) The ledger found. (3) No kills at all.
Read:   docs/v2/mission-15.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op15.ts
Change: src/core2/scenarios/op15.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: optional goals". 2. Attach the three goals of OPTIONAL[15] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op15: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S079.12  Stage the big moment   [MAX] [T1]
Goal:   Standing still 2 seconds at the tower cable during step 3 cuts it: both searchlights and every watch lamp go dark and the whole valley is black.
Read:   docs/v2/mission-15.md, src/core2/scenarios/op15.ts, src/core2/moment.ts, src/render/field2/fx2.ts
Change: src/core2/scenarios/op15.ts, src/core2/moment.ts, src/render/field2/fx2.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: the big moment changes the ground": the moment event fires on the tick the cable is cut in step 3, not before, and never if it is not cut. 2. In src/core2/moment.ts let a moment's trigger be atStep or act {id, coverId, atStep}: 2 s still within 1.5 m of that cover during that step (our choice; knob cutS 2, 1.5 to 3). 3. Moment act cut_cable, atStep 3: switch off beam_a, beam_b and lamp_1 to lamp_6; remove cover tower_cable. The view turns for at most 8 s. 4. Assert 1.9 s does nothing, and nothing at step 1; on the cut all eight lights are off and a foe's night sight under lamp_1 falls from full to half. 5. Draw the sparking cable and the black valley in src/render/field2/fx2.ts; register watch-scenario "op15:moment" in src/web/scenes.ts, cutting the cable 3 s in.
Check:  npm run test:one -- "op15: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: Cutting is the player's choice; the escort must be winnable with or without it.
Criteria: G3.1, G3.4

### S079.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 15's big moment (You cut the searchlight tower's cable and the whole valley drops into black.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op15.ts, src/render/field2/fx2.ts, docs/v2/mission-15.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op15.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op15:moment" for 14 s; it starts 3 s before the moment (when the player cuts the cable of the searchlight tower during step 3). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op15:moment 14; this is seen: You cut the searchlight tower's cable and the whole valley drops into black. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S079.14  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: He asks one thing in return: that his brother be taken alive.
Read:   docs/v2/mission-15.md, src/core2/items.ts, src/core2/scenarios/op15.ts, src/core2/facts.ts
Change: src/core2/scenarios/op15.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op15", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. If no step of the chain requires this item, script a win that never touches it: assert the mission is won and the fact is not set. If a step does require it, assert instead that the fact is set when that step ends.
Check:  npm run test:one -- "op15: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S079.15  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 15 (leading someone quietly, searchlights, moonlight that changes what can be seen) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-15.md, src/core2/scenarios/op15.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op15.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op15: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S079.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 15 has at least 8 radio lines from meera, guru, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-15.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op15.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op15.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op15: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S079.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 15 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-15.md, src/core2/scenarios/op15.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op15.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op15: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S079.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 15 can be played in two styles: quietly, with no alarm through the first two steps, and openly.
Read:   docs/v2/mission-15.md, src/core2/scenarios/op15.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op15.ts, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: two styles". 2. Script the test player to finish steps 1 and 2: assert zero shout events (phase 15: a foe shouts when he turns alert or combat from a calmer state; this is what the alarm goals count). 3. Script it again loudly: assert at least one shout event, that reinforcements arrive, and that steps 1 and 2 still end. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op15: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S079.19  Dress the place   [MAX] [T5]
Goal:   Operation 15 looks like its place and hour (A night valley of terraces and watch lamps; night; the moon comes and goes) and its step places can be told apart.
Read:   docs/v2/mission-15.md, src/core2/scenarios/op15.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op15.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Register the see-scene "op15:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things. 4. In src/render/field2/world.ts draw each new thing with a simple model: the searchlight tower with its cable and beams, the ledger cache at the split tree. The things view shows one of each in a row.
Check:  SEE: npm run see -- op15:views; four labelled views are present, in each the sky is dark or absent and at least one lamp or fire lights the ground, and each of the first three holds a landmark the other two do not; the things view shows the searchlight tower with its cable and beams, the ledger cache at the split tree, each its own recognisable shape, none a plain box
Expect: Four views; the hour is right; three different landmarks; no new thing is a box.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S079.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 15 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-15.md, src/app2/brief2.ts, src/core2/scenarios/op15.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op15". 2. Make sure Operation 15 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.15.name, op.15.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op15", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op15" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op15"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S079.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 15 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op15.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op15.ts
Do:     1. Run npm run play2 -- op15 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op15 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S079.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 15 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 2.01), and under 1.3 times in the starting calibre alone (model: 0.63).
Read:   tools/loot-sim.ts, src/core2/scenarios/op15.ts, design2/loot.json
Change: src/core2/scenarios/op15.ts
Do:     1. Run node tools/loot-sim.ts op15. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op15
Expect: Exit code 0; a line "loot-sim op15: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S079.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 15 three times on his phone and answered the six questions.
Read:   docs/v2/mission-15.md
Change: docs/v2/playtest/op15.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 15 (Andheri Ghaati) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-15.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op15.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 15; docs/v2/playtest/op15.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S079.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 15 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op15.md, docs/v2/mission-15.md, src/core2/scenarios/op15.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op15.ts, docs/v2/playtest/op15.md, test/core2/ops/op15.test.ts
Do:     1. Write the test "op15: the owner's answers are applied": docs/v2/playtest/op15.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op15 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op15: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S079.25  Phase gate: Operation 15: Andheri Ghaati   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S079/spec.md, specs/S079/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S079/tasks.md, docs/v2/SCORE.md, specs/S079/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
