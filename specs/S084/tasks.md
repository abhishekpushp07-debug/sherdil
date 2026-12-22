# S084 Operation 20: Sargana: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S084.01 [STD] [T1] Write the chain of steps
- [ ] S084.02 [MAX] [T2] Build the map as data
- [ ] S084.03 [MAX] [T1] Place the enemies and their lives
- [ ] S084.04 [STD] [T1] Set the start kit and the loot
- [ ] S084.05 [MAX] [T1] Build the boss: Sargana
- [ ] S084.06 [MAX] [T1] Step 1: reach
- [ ] S084.07 [MAX] [T1] Step 2: destroy
- [ ] S084.08 [MAX] [T1] Step 3: kill
- [ ] S084.09 [MAX] [T1] Step 4: kill
- [ ] S084.10 [MAX] [T1] Step 5: plant
- [ ] S084.11 [STD] [T1] Make it possible to fail
- [ ] S084.12 [STD] [T1] Track the three optional goals
- [ ] S084.13 [MAX] [T1] Stage the big moment
- [ ] S084.14 [MAX] [T5] Watch the big moment
- [ ] S084.15 [STD] [T1] Plant what is learned
- [ ] S084.16 [STD] [T1] Introduce what is new
- [ ] S084.17 [MAX] [T1] Write its radio
- [ ] S084.18 [MAX] [T1] Prove two ways to beat him
- [ ] S084.19 [MAX] [T5] Dress the place
- [ ] S084.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S084.21 [MAX] [T4] Let the test player finish it
- [ ] S084.22 [STD] [T2] Check the ammunition
- [ ] S084.23 [YOU] [T5] Ask the owner to play it
- [ ] S084.24 [MAX] [T1] Tune it from his answers
- [ ] S084.25 [STD] [T2] Phase gate: Operation 20: Sargana

### S084.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 20's chain is reach, destroy, kill, kill, plant, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-20.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op20.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: its steps". 2. Create src/core2/scenarios/op20.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.20.step.1 and so on). Register it as "op20" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, destroy, kill, kill, plant, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op20: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S084.02  Build the map as data   [MAX] [T2]
Goal:   Operation 20 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-20.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op20.ts
Change: src/core2/scenarios/op20.ts
Do:     1. Lay out The summit of Sher Choti in src/core2/scenarios/op20.ts from prefabs and zones, about 224 by 313 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, lamps and fires that matter in the dark, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op20 and fix every problem it prints.
Check:  node tools/map-check.ts op20
Expect: Last line: map-check op20: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S084.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 20 holds its roster (12 bandookchi, 3 dhaalwala, 2 machinegun, 2 topwala, 2 golabaaz, 1 sardar) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-20.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op20.ts
Change: src/core2/scenarios/op20.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: roster matches design". 2. Place 22 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (6 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op20: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S084.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: everything you kept; and that the loot worth finding is on the map and reachable: none that matters now.
Read:   docs/v2/mission-20.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op20.ts
Change: src/core2/scenarios/op20.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op20: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S084.05  Build the boss: Sargana   [MAX] [T1]
Goal:   A test proves Sargana has 3 phases, each starting on its condition with a visible change, and health 600.
Read:   docs/v2/BOSSES.md, src/core2/boss.ts, src/core2/scenarios/op20.ts
Change: src/core2/bosses/sargana.ts, test/core2/ops/op20.test.ts, src/core2/scenarios/op20.ts
Do:     1. Write the test "sargana: phases". 2. Create src/core2/bosses/sargana.ts on the boss framework: The masked leader on the summit. A fortress, an escape, and a last circle in the storm. 3. Phases in short: Fortress / Escape / Duel. Their full text is in BOSSES.md. 4. Assert his health is 600, each phase starts on its condition and not before, and emits a phase event the renderer can show. 5. Run one scripted fight through every phase: assert each behaviour BOSSES.md names for a phase happens at least once in that phase, as an event. 6. Place him in the scenario at the step that brings him.
Check:  npm run test:one -- "sargana: phases"
Expect: 1 pass, 0 fail
If stuck: Read BOSSES.md for the complete phase text before writing code.
Criteria: F6.1

### S084.06  Step 1: reach   [MAX] [T1]
Goal:   The soldier climbs the summit trench under mortar fire: moving with the shell circles he arrives, standing in the open he is hit; the step ends within 3 m.
Read:   docs/v2/mission-20.md, src/core2/scenarios/op20.ts, src/core2/objectives.ts, src/core2/ai/kinds/topwala.ts
Change: src/core2/scenarios/op20.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: step 1 reach". 2. A zigzag trench of cover about 80 m up to the marker; the two topwala of the roster fire from beyond it, three bandookchi along it. 3. Script the test player dodging circles on 5 seeds: reaches within 3 m, step open at 6 m; at least 3 shell tells per run. 4. Script standing 20 s in the open: at least one shell hurts him. Assert each shell was warned 2.2 s before. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op20: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: Shelling is phase 54's; place the men so the trench is in their range.

### S084.07  Step 2: destroy   [MAX] [T1]
Goal:   Both bunkers shielding Sargana's post are destroyed with explosives found before them; one leaves the step open.
Read:   docs/v2/mission-20.md, src/core2/scenarios/op20.ts, src/core2/objectives.ts, src/core2/placed.ts
Change: src/core2/scenarios/op20.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: step 2 destroy". 2. Two hardTarget bunkers flanking the way to his post, each with dhaalwala or machinegun. A crate 20 m short holds 2 C4, one 84 mm with 2 rounds and 2 chakachaundh: kit may hold none. 3. Script C4 on one: open. Second by 84 mm: ends. A fresh world with 2 C4 also ends it. Rifle and frag leave both standing. 4. Assert the current step is still step 2 while either bunker stands, and step 3 begins when both are down. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op20: step 2 destroy"
Expect: 1 pass, 0 fail
If stuck: These are our choices: crate contents and 20 m; the mission says none that matters.

### S084.08  Step 3: kill   [MAX] [T1]
Goal:   The helicopter on the pad lifts 90 seconds after step 3 begins unless its engine is destroyed, by gunfire or the 84 mm; only that ends the step.
Read:   docs/v2/mission-20.md, src/core2/scenarios/op20.ts, src/core2/boss.ts, src/core2/hazards.ts
Change: src/core2/scenarios/op20.ts, src/core2/heli.ts, src/core2/objectives.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: step 3 kill". 2. Sargana himself is built by the pocket titled 'Build the boss: Sargana'. Create src/core2/heli.ts: a phase 61 explosive (kind drum) as engine, health 400; any 84 mm hit destroys it. Events heliWarmUp, heliDown. 3. objectives.ts: kill accepts a heli id; the count runs from step start: warn at 30 s left, lifted and lost at zero (knob liftS 90, 72 to 108; engineHp 400, 300 to 500). 4. Script rifle fire until 400: step ends. One 84 mm: ends. Damage 399: open. Nothing: lost at tick 2700, not 2699. 5. Assert Sargana runs toward the pad at step start, and the dead machine stays on the pad as cover until the next step. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op20: step 3 kill"
Expect: 1 pass, 0 fail
If stuck: The machine has the timer, not a guard. An engine destroyed early must already count.

### S084.09  Step 4: kill   [MAX] [T1]
Goal:   In a circle shrinking to 15 m the soldier faces Sargana and kills him or takes him alive; outside the circle costs health.
Read:   docs/v2/mission-20.md, src/core2/scenarios/op20.ts, src/core2/boss.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op20.ts, src/core2/circle.ts, src/core2/objectives.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: step 4 kill". 2. Create src/core2/circle.ts: centre the peak, radius 40 m shrinking to 15 m over 60 s (knob circleS 60, 48 to 72); outside, 5 health a second (knob circleHurt 5, 3 to 7). Sargana keeps inside. 3. Run it from this step in objectives.ts. Sargana himself is built by the pocket titled 'Build the boss: Sargana'; here he starts his duel phase. 4. Script: radius 40 then 15 at tick 1800; outside hurts. Killing him ends the step. At 14 percent with chakachaundh: captured, ends. At 16 percent: open. 5. Assert guards dying alone ends nothing. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op20: step 4 kill"
Expect: 1 pass, 0 fail
If stuck: Capture is phase 64's rule; the circle never hurts Sargana.

### S084.10  Step 5: plant   [MAX] [T1]
Goal:   Standing still 2 seconds at the summit mast raises the Tiranga, whole and clean, and wins the mission.
Read:   docs/v2/mission-20.md, src/core2/scenarios/op20.ts, src/core2/objectives.ts, docs/v2/IZZAT2.md
Change: src/core2/scenarios/op20.ts, src/core2/objectives.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: step 5 plant". 2. One marked spot mast on the peak. In objectives.ts add plant device tiranga: 2 s still within 1.5 m, no item spent; moving, firing or a hit restarts it. 3. Script doing it before step 4 ends: nothing. After: at 1.9 s open, at 2 s flag placed and won; 2 m off never. 4. Emit flagRaised {at}; the flag is shown only raised on the mast, whole, never lying on the ground, as IZZAT2.md says. 5. This is the last step: on the tick it ends assert the mission status is won, and that it was not won one tick earlier.
Check:  npm run test:one -- "op20: step 5 plant"
Expect: 1 pass, 0 fail
If stuck: The flag is not loot: it is never dropped, shot or picked up.

### S084.11  Make it possible to fail   [STD] [T1]
Goal:   Operation 20 is lost in exactly two cases, each warned first: the helicopter lifts 90 seconds into step 3, or the soldier falls.
Read:   docs/v2/mission-20.md, src/core2/objectives.ts, src/core2/scenarios/op20.ts
Change: src/core2/scenarios/op20.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: fail conditions". 2. scenario.fails: soldierDown; objectLost id heli, set when step 3's lift count (knob liftS) ends. Text keys in three languages (strings register). 3. Warnings: 30 s before lift-off; soldier under 40 health. 4. Script each: warned, then lost once, last checkpoint offered. Engine destroyed at 89 s: playing on. A full win: nothing fired.
Check:  npm run test:one -- "op20: fail conditions"
Expect: 1 pass, 0 fail
If stuck: The lift timer must stop for good once the engine dies.

### S084.12  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) Sargana taken alive. (2) No medkit in the last circle. (3) In under 15 minutes.
Read:   docs/v2/mission-20.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op20.ts
Change: src/core2/scenarios/op20.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: optional goals". 2. Attach the three goals of OPTIONAL[20] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op20: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S084.13  Stage the big moment   [MAX] [T1]
Goal:   When step 4 begins the stopped helicopter lurches up, turns and crashes across the summit in fire, leaving burning wreckage that closes one path.
Read:   docs/v2/mission-20.md, src/core2/scenarios/op20.ts, src/core2/moment.ts, src/render/field2/fx2.ts
Change: src/core2/scenarios/op20.ts, src/render/field2/fx2.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: the big moment changes the ground": the moment event fires on the tick step 4 begins and not before; assert every change below. 2. Moment atStep 4 with phase 75's after: remove the pad's helicopter cover at 0; at 3 add cover wreck_1, wreck_2 (kind wreck), switch on two fire lamps, remove the south path. 3. Assert nothing moves during step 3; at second 4 the wreck blocks movement and sight, the lamps are on, and soldier, Sargana and the flag mast stay connected inside 15 m of the peak. 4. Draw lift, turn, fall and flames in src/render/field2/fx2.ts; the view turns for at most 8 s. 5. Register watch-scenario "op20:moment" in src/web/scenes.ts, starting 3 s before the trigger.
Check:  npm run test:one -- "op20: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: Nobody stands where it falls; this changes ground, not health.
Criteria: G3.1, G3.4

### S084.14  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 20's big moment (The helicopter lifts, turns, and comes down across the summit in fire.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op20.ts, src/render/field2/fx2.ts, docs/v2/mission-20.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op20.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op20:moment" for 14 s; it starts 3 s before the moment (when step 4 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op20:moment 14; this is seen: The helicopter lifts, turns, and comes down across the summit in fire. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S084.15  Plant what is learned   [STD] [T1]
Goal:   The ending saves what happened: intel.op20 either way, and sargana.alive only when he was taken alive; a red kite goes up in both.
Read:   docs/v2/mission-20.md, src/core2/scenarios/op20.ts, src/core2/objectives.ts, src/core2/facts.ts
Change: src/core2/scenarios/op20.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: what is learned". 2. When step 4 ends, set "intel.op20"; set "sargana.alive" only on bossDown how captured (src/core2/facts.ts). Add both ending lines (three languages, strings register). 3. Emit event redKite when the mission is won. 4. Script a capture and a kill: the right line and facts each time, one redKite each; a save merged with the result gives the facts to the next world.
Check:  npm run test:one -- "op20: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later films read sargana.alive; never set it on a kill.

### S084.16  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 20 (a last circle that shrinks to 15 m; the choice) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-20.md, src/core2/scenarios/op20.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op20.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op20: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S084.17  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 20 has at least 8 radio lines from guru, meera, tashi, sargana, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-20.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op20.ts, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op20.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op20: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S084.18  Prove two ways to beat him   [MAX] [T1]
Goal:   A test proves Sargana can be beaten in two different ways, and not by standing in the open with a rifle.
Read:   docs/v2/BOSSES.md, src/core2/boss.ts, src/core2/bot2.ts, src/core2/scenarios/op20.ts
Change: src/core2/bosses/sargana.ts, test/core2/ops/op20.test.ts, src/core2/scenarios/op20.ts
Do:     1. Write the test "sargana: two ways to win". 2. Place in the scenario whatever the two ways need, as things the player himself triggers (never something that happens by itself). 3. Script the test player for the first way: Rocket the helicopter, or shoot its engine. 4. Script it for the second: Fire bottle and AP against his dhaal. 5. Assert both scripts win on at least 6 of 10 seeds, each using the thing its way names, and that plain rifle fire from the open loses on at least 8 of 10.
Check:  npm run test:one -- "sargana: two ways to win"
Expect: 1 pass, 0 fail
If stuck: If standing and shooting works, he is a bag of health, not a boss.
Criteria: F6.3

### S084.19  Dress the place   [MAX] [T5]
Goal:   Operation 20 looks like its place and hour (The summit of Sher Choti; dawn, the storm closing to a last circle) and its step places can be told apart.
Read:   docs/v2/mission-20.md, src/core2/scenarios/op20.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op20.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Register the see-scene "op20:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things. 4. In src/render/field2/world.ts draw each new thing with a simple model: the helicopter whole and wrecked, the Tiranga mast with the flag whole and clean, the summit trench. The things view shows one of each in a row.
Check:  SEE: npm run see -- op20:views; four labelled views are present, in each the sky shows dusk or dawn colour (neither midday blue nor black) and cover on the ground can still be told from the ground, and each of the first three holds a landmark the other two do not; the things view shows the helicopter whole and wrecked, the Tiranga mast with the flag whole and clean, the summit trench, each its own recognisable shape, none a plain box
Expect: Four views; the hour is right; three different landmarks; no new thing is a box.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S084.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 20 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-20.md, src/app2/brief2.ts, src/core2/scenarios/op20.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op20". 2. Make sure Operation 20 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.20.name, op.20.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op20", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op20" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op20"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S084.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 20 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op20.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op20.ts
Do:     1. Run npm run play2 -- op20 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op20 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S084.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 20 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 1.68), and under 1.3 times in the starting calibre alone (model: 0.46).
Read:   tools/loot-sim.ts, src/core2/scenarios/op20.ts, design2/loot.json
Change: src/core2/scenarios/op20.ts
Do:     1. Run node tools/loot-sim.ts op20. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op20
Expect: Exit code 0; a line "loot-sim op20: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S084.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 20 three times on his phone and answered the six questions.
Read:   docs/v2/mission-20.md
Change: docs/v2/playtest/op20.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 20 (Sargana) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-20.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op20.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 20; docs/v2/playtest/op20.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S084.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 20 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op20.md, docs/v2/mission-20.md, src/core2/scenarios/op20.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op20.ts, docs/v2/playtest/op20.md, test/core2/ops/op20.test.ts
Do:     1. Write the test "op20: the owner's answers are applied": docs/v2/playtest/op20.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op20 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op20: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S084.25  Phase gate: Operation 20: Sargana   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S084/spec.md, specs/S084/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S084/tasks.md, docs/v2/SCORE.md, specs/S084/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
