# S076 Operation 12: Saaya: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S076.01 [STD] [T1] Write the chain of steps
- [ ] S076.02 [MAX] [T2] Build the map as data
- [ ] S076.03 [MAX] [T1] Place the enemies and their lives
- [ ] S076.04 [STD] [T1] Set the start kit and the loot
- [ ] S076.05 [MAX] [T1] Build the boss: Saaya
- [ ] S076.06 [MAX] [T1] Step 1: reach
- [ ] S076.07 [MAX] [T1] Step 2: collect
- [ ] S076.08 [MAX] [T1] Step 3: survive
- [ ] S076.09 [MAX] [T1] Step 4: kill
- [ ] S076.10 [MAX] [T1] Step 5: extract
- [ ] S076.11 [STD] [T1] Make it possible to fail
- [ ] S076.12 [STD] [T1] Track the three optional goals
- [ ] S076.13 [MAX] [T1] Stage the big moment
- [ ] S076.14 [MAX] [T5] Watch the big moment
- [ ] S076.15 [STD] [T1] Plant what is learned
- [ ] S076.16 [STD] [T1] Introduce what is new
- [ ] S076.17 [MAX] [T1] Write its radio
- [ ] S076.18 [MAX] [T1] Prove two ways to beat him
- [ ] S076.19 [MAX] [T5] Dress the place
- [ ] S076.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S076.21 [MAX] [T4] Let the test player finish it
- [ ] S076.22 [STD] [T2] Check the ammunition
- [ ] S076.23 [YOU] [T5] Ask the owner to play it
- [ ] S076.24 [MAX] [T1] Tune it from his answers
- [ ] S076.25 [STD] [T2] Phase gate: Operation 12: Saaya

### S076.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 12's chain is reach, collect, survive, kill, extract, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-12.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op12.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: its steps". 2. Create src/core2/scenarios/op12.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.12.step.1 and so on). Register it as "op12" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, collect, survive, kill, extract, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op12: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S076.02  Build the map as data   [MAX] [T2]
Goal:   Operation 12 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-12.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op12.ts
Change: src/core2/scenarios/op12.ts
Do:     1. Lay out A frozen lake with a crashed helicopter in src/core2/scenarios/op12.ts from prefabs and zones, about 176 by 246 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, lamps and fires that matter in the dark, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op12 and fix every problem it prints.
Check:  node tools/map-check.ts op12
Expect: Last line: map-check op12: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S076.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 12 holds its roster (4 pehredar, 4 dhaava, 1 radiowala) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-12.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op12.ts
Change: src/core2/scenarios/op12.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: roster matches design". 2. Place 9 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (3 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op12: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S076.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: shotgun or SMG, pistol, 2 claymores, 2 mashaal; and that the loot worth finding is on the map and reachable: suppressor, raat ka chashma, khaas khukri wrap.
Read:   docs/v2/mission-12.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op12.ts
Change: src/core2/scenarios/op12.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op12: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S076.05  Build the boss: Saaya   [MAX] [T1]
Goal:   A test proves Saaya has 3 phases, each starting on its condition with a visible change, and health 220.
Read:   docs/v2/BOSSES.md, src/core2/boss.ts, src/core2/scenarios/op12.ts
Change: src/core2/bosses/saaya.ts, test/core2/ops/op12.test.ts, src/core2/scenarios/op12.ts
Do:     1. Write the test "saaya: phases". 2. Create src/core2/bosses/saaya.ts on the boss framework: A knife man who hunts you in fog on a frozen lake. You hear and track him; you rarely see him. 3. Phases in short: Stalk / Mirrors / Cornered. Their full text is in BOSSES.md. 4. Assert his health is 220, each phase starts on its condition and not before, and emits a phase event the renderer can show. 5. Run one scripted fight through every phase: assert each behaviour BOSSES.md names for a phase happens at least once in that phase, as an event. 6. Place him in the scenario at the step that brings him.
Check:  npm run test:one -- "saaya: phases"
Expect: 1 pass, 0 fail
If stuck: Read BOSSES.md for the complete phase text before writing code.
Criteria: F6.1

### S076.06  Step 1: reach   [MAX] [T1]
Goal:   The soldier walks over the frozen lake to the wreck: running over the thin patches breaks them, walking does not, and the step ends within 3 m.
Read:   docs/v2/mission-12.md, src/core2/scenarios/op12.ts, src/core2/hazards.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op12.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: step 1 reach". 2. In the scenario set weather fog and night. Lay at least four thinice patches (phase 61) across the straight line from the shore to the wreck, with one longer snow route round them; marker beside the wreck. 3. Script walking the straight line: no patch opens, step ends within 3 m, open at 6 m. 4. Script running it on a fresh world: at least one patch cracks and opens, the soldier loses 30 health and cannot move for 4 s. Script the snow route running: no patch cracks. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op12: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: Ice numbers are in src/core2/data/traps.ts; add none here.

### S076.07  Step 2: collect   [MAX] [T1]
Goal:   All three recorder parts, lying in the tail, the cockpit and out on the ice, are in the pack; two of three do not end the step.
Read:   docs/v2/mission-12.md, src/core2/scenarios/op12.ts, src/core2/objectives.ts, src/core2/inventory.ts
Change: src/core2/scenarios/op12.ts, src/core2/objectives.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: step 2 collect". 2. Place three ground items of kind radio with ids rec_tail, rec_cockpit, rec_ice: in the tail section, in the cockpit, and 15 m out beside a thinice patch. Put two pehredar within 30 m. 3. In src/core2/objectives.ts let a collect step take items (a list of ids): done counts those in the pack, total 3; dropping one lowers the count. 4. Script each pickup: HUD count 1, 2, 3; step open after two, ends on the third. Another radio elsewhere on the map does not count. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op12: step 2 collect"
Expect: 1 pass, 0 fail
If stuck: Items are named by ground id, not by kind.

### S076.08  Step 3: survive   [MAX] [T1]
Goal:   For 90 seconds Saaya stalks in fog, strikes only from behind and then draws off, leaving footprints and breath to follow; living to the end ends the step.
Read:   docs/v2/mission-12.md, src/core2/scenarios/op12.ts, src/core2/bosses/saaya.ts, src/core2/zones.ts
Change: src/core2/scenarios/op12.ts, src/core2/bosses/saaya.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: step 3 survive". 2. Release him at step start in his stalk phase. In bosses/saaya.ts set: strike within 1.5 m only when over 110 degrees off the soldier's facing, 35 health, then withdraw past 20 m. 3. While he moves a world print each 1 m (phase 59, 20 s, marked as his) and event breath {at} every 4 s within 10 m. Add either if missing. 4. Timer 90 s (knobs huntSeconds 90, 72 to 108; strikeHealth 35, 28 to 42). Script facing him: no strike. Back turned: one strike, past 20 m within 6 s. 5. Assert prints and breath events, step done at tick 2700 alive and not before; strikes until death lose the mission. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op12: step 3 survive"
Expect: 1 pass, 0 fail
If stuck: He walks; never move him by jumping. His body and phases come from the boss pocket.

### S076.09  Step 4: kill   [MAX] [T1]
Goal:   Saaya can be trapped three ways, a claymore on the soldier's own trail, a flare or thin ice, and the step ends only when he is dead.
Read:   docs/v2/mission-12.md, src/core2/scenarios/op12.ts, src/core2/bosses/saaya.ts, src/core2/placed.ts
Change: src/core2/scenarios/op12.ts, src/core2/bosses/saaya.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: step 4 kill". 2. Saaya himself is built by the pocket titled 'Build the boss: Saaya'. Here: he closes along the soldier's prints, so a claymore there catches him; a hand flare's light shows him; open ice holds him 4 s. 3. Script claymore laid on the trail: it fires on him and he loses health. Flare: target chosen at 15 m, none without it. Blast a patch under him: he cannot move 120 ticks. 4. Each script then finishes him by fire and the step ends on his death tick; at 1 health it is still open. He never surrenders (canCapture false). 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op12: step 4 kill"
Expect: 1 pass, 0 fail
If stuck: Kit mashaal is the thrown flare. Claymore and ice damage come from their tables, not from new numbers.

### S076.10  Step 5: extract   [MAX] [T1]
Goal:   The soldier wins at the shore only with all three parts; carrying them through the ice twice sinks the recorder and loses the mission.
Read:   docs/v2/mission-12.md, src/core2/scenarios/op12.ts, src/core2/objectives.ts, src/core2/hazards.ts
Change: src/core2/scenarios/op12.ts, src/core2/objectives.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: step 5 extract". 2. Place the shore exit on the lake edge, with two thinice patches on the short way back. 3. In src/core2/objectives.ts make objectLost id recorder count fellIn events while any rec_ part is in the pack: the first warns, the second loses (knob sinkFalls 2, 1 to 3). 4. Script arriving with two parts: nothing, and the step says one is missing. With three after Saaya dies: won. Script one fall: warned, still playing; second fall: lost. Falls with no part count nothing. 5. This is the last step: on the tick it ends assert the mission status is won, and that it was not won one tick earlier.
Check:  npm run test:one -- "op12: step 5 extract"
Expect: 1 pass, 0 fail
If stuck: fellIn comes from phase 61's thin ice. Extract already needs the earlier steps done.

### S076.11  Make it possible to fail   [STD] [T1]
Goal:   Operation 12 is lost in exactly two cases, each warned first: the soldier falls, or the recorder sinks on his second fall through the ice.
Read:   docs/v2/mission-12.md, src/core2/objectives.ts, src/core2/scenarios/op12.ts
Change: src/core2/scenarios/op12.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: fail conditions". 2. scenario.fails: soldierDown; objectLost id recorder. Text keys in three languages (strings register). Warnings: under 40 health; the first fall through the ice with a part in the pack. 3. Script each case: warning first, then lost with that textKey once, last checkpoint offered. One fall only: still playing. A full win: no fail fired.
Check:  npm run test:one -- "op12: fail conditions"
Expect: 1 pass, 0 fail
If stuck: The recorder can sink only once it is carried; the extract pocket counts the falls.

### S076.12  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) Never be struck from behind. (2) Finish him with a trap. (3) Find Bhola's tag.
Read:   docs/v2/mission-12.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op12.ts
Change: src/core2/scenarios/op12.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: optional goals". 2. Attach the three goals of OPTIONAL[12] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op12: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S076.13  Stage the big moment   [MAX] [T1]
Goal:   When step 3 begins a long line of ice under the wreck opens and the tail section slides under, leaving new open water the soldier must go round.
Read:   docs/v2/mission-12.md, src/core2/scenarios/op12.ts, src/core2/moment.ts, src/render/field2/fx2.ts
Change: src/core2/scenarios/op12.ts, src/core2/moment.ts, src/render/field2/fx2.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: the big moment changes the ground": the moment event fires on the tick step 3 begins and not before; assert every change below. 2. In src/core2/moment.ts add the change ice {patchIds}: those thinice patches go to open, after the wreck's own after delay. 3. Moment atStep 3: ice on crack_1 to crack_5, one each half second (after 0 to 2); remove cover tail_a and tail_b. Scene at most 8 s by phase 65's look rule. 4. Assert at second 3 all five patches are open and block walking, both tail pieces are gone, a path to the shore still exists, and the three parts are not lost. 5. Draw the running crack and the sinking tail in src/render/field2/fx2.ts; register watch-scenario "op12:moment" in src/web/scenes.ts, starting 3 s before the trigger.
Check:  npm run test:one -- "op12: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: Lay the crack so the soldier at the step 2 end is not on it, or he falls at once.
Criteria: G3.1, G3.4

### S076.14  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 12's big moment (The ice under the wreck cracks in a long line and the tail section slides under.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op12.ts, src/render/field2/fx2.ts, docs/v2/mission-12.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op12.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op12:moment" for 14 s; it starts 3 s before the moment (when step 3 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op12:moment 14; this is seen: The ice under the wreck cracks in a long line and the tail section slides under. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S076.15  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: Saaya's last words: "He knew you would come this way. He was told."
Read:   docs/v2/mission-12.md, src/core2/items.ts, src/core2/scenarios/op12.ts, src/core2/facts.ts
Change: src/core2/scenarios/op12.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op12", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. If no step of the chain requires this item, script a win that never touches it: assert the mission is won and the fact is not set. If a step does require it, assert instead that the fact is set when that step ends.
Check:  npm run test:one -- "op12: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S076.16  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 12 (a hunter boss, thin ice, flares, laying traps for someone who is tracking you) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-12.md, src/core2/scenarios/op12.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op12.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op12: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S076.17  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 12 has at least 8 radio lines from meera, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-12.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op12.ts, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op12.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op12: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S076.18  Prove two ways to beat him   [MAX] [T1]
Goal:   A test proves Saaya can be beaten in two different ways, and not by standing in the open with a rifle.
Read:   docs/v2/BOSSES.md, src/core2/bosses/saaya.ts, src/core2/bot2.ts, src/core2/scenarios/op12.ts
Change: src/core2/bosses/saaya.ts, test/core2/ops/op12.test.ts, src/core2/scenarios/op12.ts
Do:     1. Write the test "saaya: two ways to win". 2. Place in the scenario whatever the two ways need, as things the player himself triggers (never something that happens by itself). 3. Script the test player for the first way: Lay a claymore on your own trail. 4. Script it for the second: A flare shows him for 20 s. 5. Assert both scripts win on at least 6 of 10 seeds, each using the thing its way names, and that plain rifle fire from the open loses on at least 8 of 10.
Check:  npm run test:one -- "saaya: two ways to win"
Expect: 1 pass, 0 fail
If stuck: If standing and shooting works, he is a bag of health, not a boss.
Criteria: F6.3

### S076.19  Dress the place   [MAX] [T5]
Goal:   Operation 12 looks like its place and hour (A frozen lake with a crashed helicopter; night, ice fog) and its step places can be told apart.
Read:   docs/v2/mission-12.md, src/core2/scenarios/op12.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op12.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Register the see-scene "op12:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things. 4. In src/render/field2/world.ts draw each new thing with a simple model: the three recorder parts, the helicopter wreck and its tail, open water in the ice. The things view shows one of each in a row.
Check:  SEE: npm run see -- op12:views; four labelled views are present, in each the sky is dark or absent and at least one lamp or fire lights the ground, fog hides what is far, and each of the first three holds a landmark the other two do not; the things view shows the three recorder parts, the helicopter wreck and its tail, open water in the ice, each its own recognisable shape, none a plain box
Expect: Four views; the hour is right; three different landmarks; no new thing is a box.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S076.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 12 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-12.md, src/app2/brief2.ts, src/core2/scenarios/op12.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op12". 2. Make sure Operation 12 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.12.name, op.12.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op12", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op12" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op12"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S076.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 12 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op12.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op12.ts
Do:     1. Run npm run play2 -- op12 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op12 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S076.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 12 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 3.82), and under 1.3 times in the starting calibre alone (model: 1.58).
Read:   tools/loot-sim.ts, src/core2/scenarios/op12.ts, design2/loot.json
Change: src/core2/scenarios/op12.ts
Do:     1. Run node tools/loot-sim.ts op12. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op12
Expect: Exit code 0; a line "loot-sim op12: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S076.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 12 three times on his phone and answered the six questions.
Read:   docs/v2/mission-12.md
Change: docs/v2/playtest/op12.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 12 (Saaya) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-12.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op12.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 12; docs/v2/playtest/op12.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S076.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 12 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op12.md, docs/v2/mission-12.md, src/core2/scenarios/op12.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op12.ts, docs/v2/playtest/op12.md, test/core2/ops/op12.test.ts
Do:     1. Write the test "op12: the owner's answers are applied": docs/v2/playtest/op12.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op12 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op12: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S076.25  Phase gate: Operation 12: Saaya   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S076/spec.md, specs/S076/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S076/tasks.md, docs/v2/SCORE.md, specs/S076/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
