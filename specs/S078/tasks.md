# S078 Operation 14: Barood Ki Gufa: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S078.01 [STD] [T1] Write the chain of steps
- [ ] S078.02 [MAX] [T2] Build the map as data
- [ ] S078.03 [MAX] [T1] Place the enemies and their lives
- [ ] S078.04 [STD] [T1] Set the start kit and the loot
- [ ] S078.05 [MAX] [T1] Build the boss: Barood
- [ ] S078.06 [MAX] [T1] Step 1: reach
- [ ] S078.07 [MAX] [T1] Step 2: defuse
- [ ] S078.08 [MAX] [T1] Step 3: rescue
- [ ] S078.09 [MAX] [T1] Step 4: kill
- [ ] S078.10 [MAX] [T1] Step 5: plant
- [ ] S078.11 [MAX] [T1] Step 6: extract
- [ ] S078.12 [STD] [T1] Make it possible to fail
- [ ] S078.13 [STD] [T1] Track the three optional goals
- [ ] S078.14 [MAX] [T1] Stage the big moment
- [ ] S078.15 [STD] [T1] Plant what is learned
- [ ] S078.16 [STD] [T1] Introduce what is new
- [ ] S078.17 [MAX] [T1] Write its radio
- [ ] S078.18 [MAX] [T1] Prove two ways to beat him
- [ ] S078.19 [MAX] [T5] Dress the place
- [ ] S078.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S078.21 [MAX] [T4] Let the test player finish it
- [ ] S078.22 [STD] [T2] Check the ammunition
- [ ] S078.23 [YOU] [T5] Ask the owner to play it
- [ ] S078.24 [MAX] [T1] Tune it from his answers
- [ ] S078.25 [STD] [T2] Phase gate: Operation 14: Barood Ki Gufa

### S078.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 14's chain is reach, defuse, rescue, kill, plant, extract, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-14.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op14.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: its steps". 2. Create src/core2/scenarios/op14.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.14.step.1 and so on). Register it as "op14" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, defuse, rescue, kill, plant, extract, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op14: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S078.02  Build the map as data   [MAX] [T2]
Goal:   Operation 14 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-14.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op14.ts
Change: src/core2/scenarios/op14.ts
Do:     1. Lay out A cave workshop under the camps in src/core2/scenarios/op14.ts from prefabs and zones, about 192 by 268 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, lamps and fires that matter in the dark, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op14 and fix every problem it prints.
Check:  node tools/map-check.ts op14
Expect: Last line: map-check op14: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S078.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 14 holds its roster (8 bandookchi, 4 dhaava, 6 pehredar, 2 golabaaz) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-14.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op14.ts
Change: src/core2/scenarios/op14.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: roster matches design". 2. Place 20 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (4 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op14: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S078.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: SMG, pistol, taar-kaat, 2 chakachaundh; and that the loot worth finding is on the map and reachable: claymores, AP 5.56, jammer.
Read:   docs/v2/mission-14.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op14.ts
Change: src/core2/scenarios/op14.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op14: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S078.05  Build the boss: Barood   [MAX] [T1]
Goal:   A test proves Barood has 3 phases, each starting on its condition with a visible change, and health 240.
Read:   docs/v2/BOSSES.md, src/core2/boss.ts, src/core2/scenarios/op14.ts
Change: src/core2/bosses/barood.ts, test/core2/ops/op14.test.ts, src/core2/scenarios/op14.ts
Do:     1. Write the test "barood: phases". 2. Create src/core2/bosses/barood.ts on the boss framework: The bomb-maker in his cave. He runs and the cave fights for him: mines, tripwires, timed charges. 3. Phases in short: Chase / Workshop / Switch. Their full text is in BOSSES.md. 4. Assert his health is 240, each phase starts on its condition and not before, and emits a phase event the renderer can show. 5. Run one scripted fight through every phase: assert each behaviour BOSSES.md names for a phase happens at least once in that phase, as an event. 6. Place him in the scenario at the step that brings him.
Check:  npm run test:one -- "barood: phases"
Expect: 1 pass, 0 fail
If stuck: Read BOSSES.md for the complete phase text before writing code.
Criteria: F6.1

### S078.06  Step 1: reach   [MAX] [T1]
Goal:   The soldier crosses the approach sown with 8 mines and 3 tripwires by spotting them: a crouched clear lane reaches the marker, a careless straight walk sets one off.
Read:   docs/v2/mission-14.md, src/core2/scenarios/op14.ts, src/core2/traps.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op14.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: step 1 reach". 2. Lay 8 enemy mines and 3 charge tripwires (phase 61) in the 40 m before the workshop mouth (our choice; knob mines 8, 6 to 10), leaving one crooked lane at least 1.5 m wide. 3. Script the lane crouched: the next mine or wire is seen before 4 m is passed, no trap fires, step ends within 3 m and is open at 6 m. 4. Script the straight line standing on a fresh world: at least one trap fires and health falls. Disarm one mine (2 s) and cut one wire with taar-kaat. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op14: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: Spot distances and damage are phase 61's; do not retype them.

### S078.07  Step 2: defuse   [MAX] [T1]
Goal:   Three roof charges are each defused before 90 seconds: the soldier cuts the chalk-marked wire of three, then holds 4 seconds.
Read:   docs/v2/mission-14.md, src/core2/scenarios/op14.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op14.ts, src/core2/wires.ts, src/core2/objectives.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: step 2 defuse". 2. Create src/core2/wires.ts: each charge has wires red, blue, yellow; the safe one comes from the world seed and is named by event chalkMark when the soldier is within 2 m. Input cut {charge, wire} (types.ts register). 3. Defuse step: three charges, 90 s each from step start (knob chargeSeconds 90, 72 to 108). The 4 s hold works only after the right cut; a wrong cut takes 20 s off (knob wrongCutS 20, 15 to 30). 4. Script: holding first does nothing; right cut then 4 s defuses; a hit restarts it; wrong cut shortens that timer only. Ends on the third, not the second; a timer at zero is lost. 5. Assert two seeds can give different safe wires. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op14: step 2 defuse"
Expect: 1 pass, 0 fail
If stuck: The buttons for cutting come in the next pocket; here the test sends the input itself.

### S078.08  Step 3: rescue   [MAX] [T1]
Goal:   Five workers are freed after their guards are gone, and at a charge three wire buttons let the player cut the chalk-marked wire.
Read:   docs/v2/mission-14.md, src/core2/scenarios/op14.ts, src/app2/controls2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op14.ts, src/app2/controls2.ts, src/app2/hud2.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: step 3 rescue". 2. In src/app2/controls2.ts show red, blue and yellow buttons within 2 m of an unsafe charge; a tap sends cut {charge, wire}. hud2.ts shows the chalk colour. 3. Place worker_1 to worker_5 held with guards (pehredar), mayLose all five (phase 75); no deadlines. 4. Test through the controls2 action function: tapping the marked colour makes the charge holdable; assert the hud2 view names that colour. 5. Script freeing: guard alive nothing; step open at four, ends at five; with one worker dead it ends at four freed. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op14: step 3 rescue"
Expect: 1 pass, 0 fail
If stuck: Golabaaz grenades can hurt workers; the soldier never can.

### S078.09  Step 4: kill   [MAX] [T1]
Goal:   Barood is stopped in his cave, killed or taken alive under 15 percent health by stun or from behind; only that ends the step.
Read:   docs/v2/mission-14.md, src/core2/scenarios/op14.ts, src/core2/boss.ts, src/core2/traps.ts
Change: src/core2/scenarios/op14.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: step 4 kill". 2. Barood himself is built by the pocket titled 'Build the boss: Barood'. Place him in the workshop behind three short tunnels, each with 2 tripwires, and two guards. 3. Script shooting him dead: step ends. Fresh world: at 14 percent throw chakachaundh: he surrenders and the step ends, event bossDown how captured. 4. Script at 16 percent with a stun: still open. At 14 percent, approach within 3 m behind: captured. Killing both guards alone ends nothing. 5. Assert his three boss phases are each entered in one scripted fight. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op14: step 4 kill"
Expect: 1 pass, 0 fail
If stuck: Capture rules are phase 64's; do not add a second surrender rule.

### S078.10  Step 5: plant   [MAX] [T1]
Goal:   Two C4 found in the workshop are placed on the two marked spots of the main stockpile, cannot be set off, and C4 elsewhere does not count.
Read:   docs/v2/mission-14.md, src/core2/scenarios/op14.ts, src/core2/objectives.ts, src/core2/placed.ts
Change: src/core2/scenarios/op14.ts, src/core2/placed.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: step 5 plant". 2. The kit has no C4: place a ground item of 3 C4 (one spare) in the workshop. Two marked spots stock_a, stock_b on the main stockpile. 3. In src/core2/placed.ts add lockedUntilStep to a marked target: detonate is refused while a charge sits on a locked one. Lock both to the end; the game blows them itself. 4. Script 2 s each: HUD 1 of 2; step open after one, ends on the second. One placed 4 m off does not count. Detonate is refused. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op14: step 5 plant"
Expect: 1 pass, 0 fail
If stuck: The charges go off when the next step begins, never by a button.

### S078.11  Step 6: extract   [MAX] [T1]
Goal:   As the stockpile goes, the soldier and every living worker have 90 seconds to reach daylight; still inside at zero, the mission is lost.
Read:   docs/v2/mission-14.md, src/core2/scenarios/op14.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op14.ts, src/core2/objectives.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: step 6 extract". 2. In src/core2/objectives.ts let extract take seconds: a count from step start, event warn at 30 s left, lost at zero. Set 90 (knob runSeconds 90, 72 to 108). 3. Place the daylight exit about 150 m from the stockpile by one long tunnel, the only way out once the collapse starts. 4. Script arriving with workers at 89 s: won. At 90 s still inside: lost. Alone with a worker 10 m behind: not won. Assert the warning came at 60 s. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op14: step 6 extract"
Expect: 1 pass, 0 fail
If stuck: Followers run 4.2 m/s; if they cannot make 150 m, shorten the path, not the rule.

### S078.12  Make it possible to fail   [STD] [T1]
Goal:   Operation 14 is lost in exactly three ways, each warned first: a charge or the 90 second run ends, all five workers die, or the soldier falls.
Read:   docs/v2/mission-14.md, src/core2/objectives.ts, src/core2/scenarios/op14.ts
Change: src/core2/scenarios/op14.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: fail conditions". 2. scenario.fails: soldierDown; personLost ids worker_1 to worker_5 count 5 (the Fail count used since Operation 5); the defuse and run timers of steps 2 and 6. Text keys in three languages (strings register). 3. Warnings: 30 s left on a charge or the run; a worker under 40 health; soldier under 40. 4. Script each: warned, then lost once, last checkpoint offered. Four workers dead: still playing. A full win: nothing fired.
Check:  npm run test:one -- "op14: fail conditions"
Expect: 1 pass, 0 fail
If stuck: A wrong wire shortens a timer; it never blasts at once.

### S078.13  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) Set off no trap. (2) Every worker out. (3) Barood taken alive.
Read:   docs/v2/mission-14.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op14.ts
Change: src/core2/scenarios/op14.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: optional goals". 2. Attach the three goals of OPTIONAL[14] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op14: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S078.14  Stage the big moment   [MAX] [T1]
Goal:   When step 6 begins the stockpile goes and the cave falls in behind the runner, tunnel by tunnel: three rubble falls at 0, 20 and 40 seconds.
Read:   docs/v2/mission-14.md, src/core2/scenarios/op14.ts, src/core2/moment.ts, src/render/field2/fx2.ts
Change: src/core2/scenarios/op14.ts, src/render/field2/fx2.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: the big moment changes the ground": the moment event fires on the tick step 6 begins and not before; assert every change below. 2. Moment atStep 6 with phase 75's after: switch off the workshop lamps; add cover rubble_1 at 0 (chamber side away from the exit), rubble_2 at 20 (30 m along), rubble_3 at 40 (60 m along). 3. Assert nothing falls during step 5; each rubble appears at its second and blocks movement and sight; no one is under it; running at once, soldier and workers keep a path out. 4. Draw the blast, dust and falling rock in src/render/field2/fx2.ts; the view turns for at most 8 s. 5. Register the watch-scenario "op14:moment" in src/web/scenes.ts, starting 3 s before the trigger, run it for 14 s, and write in evidence.md the second the moment is first on screen (within 8 s of the trigger).
Check:  npm run test:one -- "op14: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: A fall always lands behind a runner who left at once; whoever lingers is cut off.
Criteria: G3.1, G3.2, G3.4

### S078.15  Plant what is learned   [STD] [T1]
Goal:   Taken alive, Barood names Sargana's brother and the fact intel.op14 is saved; if he dies, no name is heard and no fact is set.
Read:   docs/v2/mission-14.md, src/core2/scenarios/op14.ts, src/core2/objectives.ts, src/core2/facts.ts
Change: src/core2/scenarios/op14.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: what is learned". 2. On bossDown with how captured, play Barood's line from the mission file (three languages, strings register) and set "intel.op14" through src/core2/facts.ts (phase 65). 3. Script capture: line emitted, fact set, the run result lists it, and a save merged with that result gives it to the next world. 4. Script killing him and winning: mission won, no line, fact not set.
Check:  npm run test:one -- "op14: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read this fact; never set it on a kill.

### S078.16  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 14 (mines and tripwires you must spot, a wire puzzle, a timed run) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-14.md, src/core2/scenarios/op14.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op14.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op14: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S078.17  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 14 has at least 8 radio lines from meera, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-14.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op14.ts, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op14.<n> in the strings register, with speaker and trigger in the scenario: one per step start (6 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 6 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op14: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S078.18  Prove two ways to beat him   [MAX] [T1]
Goal:   A test proves Barood can be beaten in two different ways, and not by standing in the open with a rifle.
Read:   docs/v2/BOSSES.md, src/core2/boss.ts, src/core2/bot2.ts, src/core2/scenarios/op14.ts
Change: src/core2/bosses/barood.ts, test/core2/ops/op14.test.ts, src/core2/scenarios/op14.ts
Do:     1. Write the test "barood: two ways to win". 2. Place in the scenario whatever the two ways need, as things the player himself triggers (never something that happens by itself). 3. Script the test player for the first way: Capture him alive with a stun grenade. 4. Script it for the second: Shoot the trigger hand with the DMR. 5. Assert both scripts win on at least 6 of 10 seeds, each using the thing its way names, and that plain rifle fire from the open loses on at least 8 of 10.
Check:  npm run test:one -- "barood: two ways to win"
Expect: 1 pass, 0 fail
If stuck: If standing and shooting works, he is a bag of health, not a boss.
Criteria: F6.3

### S078.19  Dress the place   [MAX] [T5]
Goal:   Operation 14 looks like its place and hour (A cave workshop under the camps; underground; lamps) and its step places can be told apart.
Read:   docs/v2/mission-14.md, src/core2/scenarios/op14.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op14.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Register the see-scene "op14:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things. 4. In src/render/field2/world.ts draw each new thing with a simple model: a roof charge with its red, blue and yellow wires, the stockpile, fallen rubble. The things view shows one of each in a row.
Check:  SEE: npm run see -- op14:views; four labelled views are present, in each the sky is dark or absent and at least one lamp or fire lights the ground, and each of the first three holds a landmark the other two do not; the things view shows a roof charge with its red, blue and yellow wires, the stockpile, fallen rubble, each its own recognisable shape, none a plain box
Expect: Four views; the hour is right; three different landmarks; no new thing is a box.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S078.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 14 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-14.md, src/app2/brief2.ts, src/core2/scenarios/op14.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op14". 2. Make sure Operation 14 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.14.name, op.14.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op14", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op14" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op14"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S078.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 14 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op14.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op14.ts
Do:     1. Run npm run play2 -- op14 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op14 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S078.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 14 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 2.06), and under 1.3 times in the starting calibre alone (model: 0.59).
Read:   tools/loot-sim.ts, src/core2/scenarios/op14.ts, design2/loot.json
Change: src/core2/scenarios/op14.ts
Do:     1. Run node tools/loot-sim.ts op14. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op14
Expect: Exit code 0; a line "loot-sim op14: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S078.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 14 three times on his phone and answered the six questions.
Read:   docs/v2/mission-14.md
Change: docs/v2/playtest/op14.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 14 (Barood Ki Gufa) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-14.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op14.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 14; docs/v2/playtest/op14.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S078.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 14 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op14.md, docs/v2/mission-14.md, src/core2/scenarios/op14.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op14.ts, docs/v2/playtest/op14.md, test/core2/ops/op14.test.ts
Do:     1. Write the test "op14: the owner's answers are applied": docs/v2/playtest/op14.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op14 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op14: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S078.25  Phase gate: Operation 14: Barood Ki Gufa   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S078/spec.md, specs/S078/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S078/tasks.md, docs/v2/SCORE.md, specs/S078/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
