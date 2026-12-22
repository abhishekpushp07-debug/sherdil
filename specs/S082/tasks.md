# S082 Operation 18: Bunker Dar Bunker: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S082.01 [STD] [T1] Write the chain of steps
- [ ] S082.02 [MAX] [T2] Build the map as data
- [ ] S082.03 [MAX] [T1] Place the enemies and their lives
- [ ] S082.04 [STD] [T1] Set the start kit and the loot
- [ ] S082.05 [MAX] [T1] Step 1: destroy
- [ ] S082.06 [MAX] [T1] Step 2: collect
- [ ] S082.07 [MAX] [T1] Step 3: kill
- [ ] S082.08 [MAX] [T1] Step 4: reach
- [ ] S082.09 [STD] [T1] Make it possible to fail
- [ ] S082.10 [STD] [T1] Track the three optional goals
- [ ] S082.11 [MAX] [T1] Stage the big moment
- [ ] S082.12 [MAX] [T5] Watch the big moment
- [ ] S082.13 [STD] [T1] Plant what is learned
- [ ] S082.14 [STD] [T1] Introduce what is new
- [ ] S082.15 [MAX] [T1] Write its radio
- [ ] S082.16 [MAX] [T1] Shape the two main fights
- [ ] S082.17 [MAX] [T1] Prove a second way through
- [ ] S082.18 [MAX] [T5] Dress the place
- [ ] S082.19 [STD] [T1] Fill the briefing and list the operation
- [ ] S082.20 [MAX] [T4] Let the test player finish it
- [ ] S082.21 [STD] [T2] Check the ammunition
- [ ] S082.22 [STD] [T1] Hide three things to find
- [ ] S082.23 [YOU] [T5] Ask the owner to play it
- [ ] S082.24 [MAX] [T1] Tune it from his answers
- [ ] S082.25 [STD] [T2] Phase gate: Operation 18: Bunker Dar Bunker

### S082.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 18's chain is destroy, collect, kill, reach, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-18.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: its steps". 2. Create src/core2/scenarios/op18.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.18.step.1 and so on). Register it as "op18" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are destroy, collect, kill, reach, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op18: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S082.02  Build the map as data   [MAX] [T2]
Goal:   Operation 18 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-18.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op18.ts
Change: src/core2/scenarios/op18.ts
Do:     1. Lay out The last slope in src/core2/scenarios/op18.ts from prefabs and zones, about 208 by 291 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op18 and fix every problem it prints.
Check:  node tools/map-check.ts op18
Expect: Last line: map-check op18: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S082.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 18 holds its roster (14 bandookchi, 2 machinegun, 2 dhaalwala, 1 nishanchi, 2 topwala, 3 golabaaz, 1 sardar, 1 bhaari) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-18.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op18.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: roster matches design". 2. Place 26 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (8 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op18: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S082.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: two weapons of your choice, what you carried from Act 4; and that the loot worth finding is on the map and reachable: supply drop: Sher Nazar .338 or jacket 3; 84 mm round.
Read:   docs/v2/mission-18.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op18.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op18: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S082.05  Step 1: destroy   [MAX] [T1]
Goal:   Five bunkers are destroyed up the slope, each held by a different kind of guard; four leave the step open.
Read:   docs/v2/mission-18.md, src/core2/scenarios/op18.ts, src/core2/objectives.ts, src/core2/placed.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: step 1 destroy". 2. Five hardTarget bunkers on the first and second terraces, one path up through them in turn. Guards: 1 a mounted machine-gun, 2 dhaalwala at the door, 3 topwala behind, 4 golabaaz, 5 bhaari. 3. Explosive: a crate with 1 C4 about 15 m short of each bunker, since the start kit promises none. 4. Script taking and placing C4 in order: open at four, ends on the fifth; rifle fire leaves one whole. Assert the five guard sets differ and no path reaches bunker 3 without passing 2. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op18: step 1 destroy"
Expect: 1 pass, 0 fail
If stuck: In turn comes from the terrain; add no ordering code.

### S082.06  Step 2: collect   [MAX] [T1]
Goal:   The soldier takes the supply case on the third terrace; enemies race him for it, and one who takes it drops it when killed.
Read:   docs/v2/mission-18.md, src/core2/scenarios/op18.ts, src/core2/objectives.ts, src/core2/containers.ts
Change: src/core2/scenarios/op18.ts, src/core2/containers.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: step 2 collect". 2. Spot drop.third on terrace three, between bunker 5 and the commander's men: a container drop_third holding item radio id supply_case and the key drop loot. Two bandookchi an equal distance away start toward it. 3. In src/core2/containers.ts add race {crate, foes, holdS 3}: a named foe within 1.5 m for 3 s takes the case (our choice; knob raceHoldS 3, 2 to 4) and walks upslope; death drops it. 4. Script soldier first: step ends. Foe first: case leaves the crate, step open; kill him, pick it up: ends. The carrier never leaves the map. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op18: step 2 collect"
Expect: 1 pass, 0 fail
If stuck: The case must always be recoverable, or the chain locks.

### S082.07  Step 3: kill   [MAX] [T1]
Goal:   The sardar commanding the slope is killed or surrenders, and only that ends the step.
Read:   docs/v2/mission-18.md, src/core2/scenarios/op18.ts, src/core2/objectives.ts, src/core2/ai/morale.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: step 3 kill". 2. Place sardar slope_cmdr behind sandbags above terrace four with a squad of 4, a second way round his flank. 3. Script killing the whole squad but him: step open. Script killing him: ends that tick. Fresh world: break his squad's morale so he surrenders: ends. 4. Assert his push tell (phase 56) happens at least once in a fight with him. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op18: step 3 kill"
Expect: 1 pass, 0 fail
If stuck: Surrender comes from phase 16 morale; do not add a capture rule.

### S082.08  Step 4: reach   [MAX] [T1]
Goal:   The soldier reaches the last ledge before the 900 second storm timer ends; before phase 87 the storm is only that timer.
Read:   docs/v2/mission-18.md, src/core2/scenarios/op18.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: step 4 reach". 2. Ledge marker above terrace five. Comment in the scenario and say in the step text: storm is a timeOut now; the pocket titled 'Put missions 13 and 18 under storm' turns it into the wall. 3. Fail timeOut 900 s from mission start (our choice; knob stormSeconds 900, 720 to 1080). 4. Script with steps 1 to 3 done: at 6 m open, at 3 m before tick 27000 won. Still short at tick 27000: lost. Assert one warning at tick 26100. 5. This is the last step: on the tick it ends assert the mission status is won, and that it was not won one tick earlier.
Check:  npm run test:one -- "op18: step 4 reach"
Expect: 1 pass, 0 fail
If stuck: No storm wall here; phase 87 builds it.

### S082.09  Make it possible to fail   [STD] [T1]
Goal:   Operation 18 is lost in exactly two cases, each warned first: the 900 second storm timer ends, or the soldier falls.
Read:   docs/v2/mission-18.md, src/core2/objectives.ts, src/core2/scenarios/op18.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: fail conditions". 2. scenario.fails: soldierDown; timeOut seconds 900 (knob stormSeconds). Text keys in three languages (strings register). 3. The storm is a timer until phase 87; the pocket titled 'Put missions 13 and 18 under storm' turns it into the moving wall. Warnings as phase 63 gives: 30 s left; soldier under 40 health. 4. Script each: warned, then lost once, last checkpoint offered. A full win inside the time: nothing fired.
Check:  npm run test:one -- "op18: fail conditions"
Expect: 1 pass, 0 fail
If stuck: Do not build the wall in this phase.

### S082.10  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) Never more than 10 s in the storm. (2) Each bunker taken a different way. (3) Up in under 13 minutes.
Read:   docs/v2/mission-18.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op18.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: optional goals". 2. Attach the three goals of OPTIONAL[18] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. The storm goal is declared here and can only be earned once phase 87 adds the storm: assert it is declared, and test the other two fully. 5. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op18: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S082.11  Stage the big moment   [MAX] [T1]
Goal:   When step 2 begins the supply crate falls onto the third terrace, halfway between the soldier and two enemies, and both sides go for it.
Read:   docs/v2/mission-18.md, src/core2/scenarios/op18.ts, src/core2/moment.ts, src/core2/containers.ts
Change: src/core2/scenarios/op18.ts, src/core2/moment.ts, src/render/field2/fx2.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: the big moment changes the ground": the moment event fires on the tick step 2 begins and not before; assert every change below. 2. In src/core2/moment.ts add the change drop {container}: with phase 75's after it adds that container to the world. Move drop_third out of the scenario's containers into the change. 3. Moment atStep 2: drop drop_third at after 2; reveal the two racers; step 2's race starts when the crate is down. The view turns for at most 8 s. 4. Assert no crate during step 1 or at second 1, one at second 2, distances from soldier and racers within 5 m of each other, both sides able to reach it. 5. Draw the parachute in src/render/field2/fx2.ts; register watch-scenario "op18:moment" in src/web/scenes.ts, starting 3 s before the trigger.
Check:  npm run test:one -- "op18: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: Keep the step 2 and start-kit tests green: the crate now arrives two seconds into the step.
Criteria: G3.1, G3.4

### S082.12  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 18's big moment (The supply drop lands exactly between you and them and both sides go for it.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op18.ts, src/render/field2/fx2.ts, docs/v2/mission-18.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op18.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op18:moment" for 14 s; it starts 3 s before the moment (when step 2 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op18:moment 14; this is seen: The supply drop lands exactly between you and them and both sides go for it. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S082.13  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: On the commander's radio: orders to hold "until the helicopter comes for him".
Read:   docs/v2/mission-18.md, src/core2/items.ts, src/core2/scenarios/op18.ts, src/core2/facts.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op18", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. If no step of the chain requires this item, script a win that never touches it: assert the mission is won and the fact is not set. If a step does require it, assert instead that the fact is set when that step ends.
Check:  npm run test:one -- "op18: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S082.14  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 18 (the storm as a wall pushing you upward; every enemy kind together) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-18.md, src/core2/scenarios/op18.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op18: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S082.15  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 18 has at least 8 radio lines from guru, tashi, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-18.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op18.<n> in the strings register, with speaker and trigger in the scenario: one per step start (4 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 4 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op18: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S082.16  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 18 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-18.md, src/core2/scenarios/op18.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op18: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S082.17  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 18 can be played in two styles: from cover with automatic fire, and by going round with the khukri, grenades or placed traps.
Read:   docs/v2/mission-18.md, src/core2/scenarios/op18.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: two styles". 2. Script the test player to win fight A from cover: assert every kill was by gunfire and he was behind cover for at least 70% of the fight. 3. Script it again along the covered side route: assert fight A is won with at most 20 rounds fired and at least 2 kills by khukri, grenade or trap. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op18: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S082.18  Dress the place   [MAX] [T5]
Goal:   Operation 18 looks like its place and hour (The last slope; day; the storm climbing behind you) and its step places can be told apart.
Read:   docs/v2/mission-18.md, src/core2/scenarios/op18.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op18.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Register the see-scene "op18:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things. 4. In src/render/field2/world.ts draw each new thing with a simple model: the parachute supply crate, the supply case, a C4 crate. The things view shows one of each in a row.
Check:  SEE: npm run see -- op18:views; four labelled views are present, in each the ground is lit by daylight, and each of the first three holds a landmark the other two do not; the things view shows the parachute supply crate, the supply case, a C4 crate, each its own recognisable shape, none a plain box
Expect: Four views; the hour is right; three different landmarks; no new thing is a box.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S082.19  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 18 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-18.md, src/app2/brief2.ts, src/core2/scenarios/op18.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op18". 2. Make sure Operation 18 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.18.name, op.18.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op18", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op18" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op18"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S082.20  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 18 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op18.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op18.ts
Do:     1. Run npm run play2 -- op18 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op18 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S082.21  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 18 gives 1.4 to 3.0 times the rounds its enemies cost (design model: 1.48), and under 1.3 times in the starting calibre alone (model: 0.35).
Read:   tools/loot-sim.ts, src/core2/scenarios/op18.ts, design2/loot.json
Change: src/core2/scenarios/op18.ts
Do:     1. Run node tools/loot-sim.ts op18. 2. The story gives a supply here, so set supply: true in the scenario: the floor becomes 1.4. 3. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 4. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op18
Expect: Exit code 0; a line "loot-sim op18: ratio X own Y" with X from 1.4 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S082.22  Hide three things to find   [STD] [T1]
Goal:   A test proves Operation 18 hides three things to find (a letter, a tag, a map or a tape), each reachable, each with a short page in three languages, and one of them marking a cache on the map.
Read:   docs/v2/mission-18.md, docs/v2/PEOPLE.md, src/core2/items.ts, src/core2/scenarios/op18.ts
Change: src/core2/scenarios/op18.ts, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: three things to find". 2. Place three intel items off the main path where a curious player looks; write each page (under 300 characters, strings register) so it adds to a character or to the place. 3. Assert all three can be reached from the start, each has text in three languages, and picking up one of them adds a cache marker to the map.
Check:  npm run test:one -- "op18: three things to find"
Expect: 1 pass, 0 fail
If stuck: These feed the journal built in phase 90.

### S082.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 18 three times on his phone and answered the six questions.
Read:   docs/v2/mission-18.md
Change: docs/v2/playtest/op18.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 18 (Bunker Dar Bunker) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-18.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op18.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 18; docs/v2/playtest/op18.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S082.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 18 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op18.md, docs/v2/mission-18.md, src/core2/scenarios/op18.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op18.ts, docs/v2/playtest/op18.md, test/core2/ops/op18.test.ts
Do:     1. Write the test "op18: the owner's answers are applied": docs/v2/playtest/op18.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op18 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op18: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S082.25  Phase gate: Operation 18: Bunker Dar Bunker   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S082/spec.md, specs/S082/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S082/tasks.md, docs/v2/SCORE.md, specs/S082/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
