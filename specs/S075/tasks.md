# S075 Operation 11: Safed Andhera: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S075.01 [STD] [T1] Write the chain of steps
- [ ] S075.02 [MAX] [T2] Build the map as data
- [ ] S075.03 [MAX] [T1] Place the enemies and their lives
- [ ] S075.04 [STD] [T1] Set the start kit and the loot
- [ ] S075.05 [MAX] [T1] Step 1: reach
- [ ] S075.06 [MAX] [T1] Step 2: rescue
- [ ] S075.07 [MAX] [T1] Step 3: defend
- [ ] S075.08 [MAX] [T1] Step 4: escort
- [ ] S075.09 [MAX] [T1] Step 5: extract
- [ ] S075.10 [STD] [T1] Make it possible to fail
- [ ] S075.11 [STD] [T1] Track the three optional goals
- [ ] S075.12 [MAX] [T1] Stage the big moment
- [ ] S075.13 [MAX] [T5] Watch the big moment
- [ ] S075.14 [STD] [T1] Plant what is learned
- [ ] S075.15 [STD] [T1] Introduce what is new
- [ ] S075.16 [MAX] [T1] Write its radio
- [ ] S075.17 [MAX] [T1] Shape the two main fights
- [ ] S075.18 [MAX] [T1] Prove a second way through
- [ ] S075.19 [MAX] [T5] Dress the place
- [ ] S075.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S075.21 [MAX] [T4] Let the test player finish it
- [ ] S075.22 [STD] [T2] Check the ammunition
- [ ] S075.23 [YOU] [T5] Ask the owner to play it
- [ ] S075.24 [MAX] [T1] Tune it from his answers
- [ ] S075.25 [STD] [T2] Phase gate: Operation 11: Safed Andhera

### S075.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 11's chain is reach, rescue, defend, escort, extract, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-11.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op11.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: its steps". 2. Create src/core2/scenarios/op11.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.11.step.1 and so on). Register it as "op11" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, rescue, defend, escort, extract, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op11: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S075.02  Build the map as data   [MAX] [T2]
Goal:   Operation 11 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-11.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op11.ts
Change: src/core2/scenarios/op11.ts
Do:     1. Lay out The snowfield in a whiteout in src/core2/scenarios/op11.ts from prefabs and zones, about 192 by 268 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op11 and fix every problem it prints.
Check:  node tools/map-check.ts op11
Expect: Last line: map-check op11: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S075.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 11 holds its roster (10 dhaava, 6 bandookchi, 2 pehredar) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-11.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op11.ts
Change: src/core2/scenarios/op11.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: roster matches design". 2. Place 18 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (3 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op11: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S075.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: SMG or shotgun, 3 garmi ke packet, 2 mashaal; and that the loot worth finding is on the map and reachable: barf ka kapda, chai, shotgun slugs.
Read:   docs/v2/mission-11.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op11.ts
Change: src/core2/scenarios/op11.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op11: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S075.05  Step 1: reach   [MAX] [T1]
Goal:   Following Bhola's radio click and three flares, in 12 m sight, the soldier reaches the patrol: the step ends within 3 m of its marker.
Read:   docs/v2/mission-11.md, src/core2/scenarios/op11.ts, src/core2/objectives.ts, src/core2/vision.ts
Change: src/core2/scenarios/op11.ts, src/core2/objectives.ts, src/core2/vision.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: step 1 reach". 2. In src/core2/objectives.ts add step params: sightM, click and flares. sightM sets optional World2.sightCapM (types.ts register) at step start; vision.ts lets nobody see past it. Set sightM 12 on every Operation 11 step (knob sightM, 10 to 14). 3. click {at Bhola's cave, everyS 10, lastStep 4, tailS 30}: emit event click every 300 ticks, stopping 30 s after step 4 ends (our choice; knob clickSeconds 10, 8 to 12). 4. flares: three route points; each lights once, as phase 39's hand flare (30 m, 20 s), when the soldier is within 30 m. Assert each lights once, and clicks at ticks 300 and 600. 5. Assert a foe 13 m away is neither seen nor sees him, at 11 m both see; the step is open at 6 m, done at 3 m. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op11: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: Sight cap lives on the world, so later moments can lift it. If foes still see past 12 m, fix vision.ts.

### S075.06  Step 2: rescue   [MAX] [T1]
Goal:   Bhola and two jawans are freed in the ice cave after both guards are gone; one jawan lost does not stop the mission, both lost fails it.
Read:   docs/v2/mission-11.md, src/core2/scenarios/op11.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op11.ts, src/core2/objectives.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: step 2 rescue". 2. Place in the ice cave Bhola and jawan_a, jawan_b, each held: two pehredar guards. Give the jawans' guards a 45 s deadline started by the first shout (our choice; knob guardSeconds 45, 36 to 54); Bhola's none. 3. In src/core2/objectives.ts add Step param mayLose (ids): rescue and escort skip the dead among them. Operation 5 gave Fail an optional count: make personLost with ids and count 2 fail on the second death, warn on the first. 4. Script guards alive: the 2 s action frees nobody. Guards dead: the step ends on the third freed, not the second. One deadline expiry: no fail, step ends on two. Both expired: lost. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op11: step 2 rescue"
Expect: 1 pass, 0 fail
If stuck: Freeing is phase 58's input freePerson within 1.5 m. Only the jawans are counted by the fail.

### S075.07  Step 3: defend   [MAX] [T1]
Goal:   For 120 seconds the fire just inside the cave mouth stays alight against feeding neglect and men who get in; dark for 30 seconds in a row loses the mission.
Read:   docs/v2/mission-11.md, src/core2/scenarios/op11.ts, src/core2/objectives.ts, src/core2/cold.ts
Change: src/core2/scenarios/op11.ts, src/core2/hearth.ts, src/core2/objectives.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: step 3 defend". 2. Create src/core2/hearth.ts: fire {at, fuelS, outS}. Fuel burns 45 s; 2 s standing still within 1.5 m refills or relights it; a foe within 2 m stamps it out. Lit, it warms like phase 60's fires. 3. Defend step: thing the fire, 120 s (knobs fuelSeconds 45, 36 to 54; defendSeconds 120, 96 to 144). Two waves of 3 or more from the roster enter at 5 and 60 s. 30 s out in a row fails objectLost. 4. Script: tending it wins the step at tick 3600, not 3599; never tending leaves it out at 45 s and lost at 75 s; out 29 s then relit: no fail; a stamping foe puts it out; both waves entered. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op11: step 3 defend"
Expect: 1 pass, 0 fail
If stuck: The fire is inside the mouth: keeping men out keeps them off it. An unlit fire must not warm.

### S075.08  Step 4: escort   [MAX] [T1]
Goal:   Both jawans walk down the rope line to its foot behind the soldier while Bhola stays at the top; dhaava come to the sound of shots and can kill a follower.
Read:   docs/v2/mission-11.md, src/core2/scenarios/op11.ts, src/core2/people.ts, src/core2/ai/senses.ts
Change: src/core2/scenarios/op11.ts, src/core2/people.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: step 4 escort". 2. Rope line: a path from the cave to a marker about 60 m downhill. Followers: jawan_a and jawan_b (mayLose). On step start set Bhola waiting at the rope head; he is not escorted. 3. In src/core2/people.ts: an enemy dhaava within 1.5 m of a following person for 1 s takes 50 health (our choice; knob strikeDamage 50, 34 to 60). Nothing else new hurts them. 4. Script: a shot brings a dhaava 30 m off toward the shot point; with fire held and crouched he stays. ruko hides both jawans; chalo resumes. Step ends only when every living jawan is at the foot. 5. Script a dhaava left on a jawan: two strikes kill him, one death does not fail, the second jawan's death does. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op11: step 4 escort"
Expect: 1 pass, 0 fail
If stuck: Following, ruko and hiding come from phase 58; hearing from phase 11. Build only the strike.

### S075.09  Step 5: extract   [MAX] [T1]
Goal:   The mission is won only when the soldier and every living jawan are inside the yak hut exit with all four earlier steps done; Bhola is not needed.
Read:   docs/v2/mission-11.md, src/core2/scenarios/op11.ts, src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/scenarios/op11.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: step 5 extract". 2. Place the yak hut (hut prefab, roof stops the cold) about 80 m past the rope foot, with the exit marker inside and at least one of the roster's step-5 men between. 3. Script: soldier in the hut before step 4 ends: nothing. After it, jawan 10 m behind: nothing. Both inside 3 m: won. With one jawan dead, the other and the soldier win. Bhola stays waiting at the rope head. 4. This is the last step: on the tick it ends assert the mission status is won, and that it was not won one tick earlier.
Check:  npm run test:one -- "op11: step 5 extract"
Expect: 1 pass, 0 fail
If stuck: Extract already waits for followers (phase 63); Bhola is waiting, not following.

### S075.10  Make it possible to fail   [STD] [T1]
Goal:   Operation 11 is lost in exactly three cases, each warned first: the fire dark 30 seconds in a row, both jawans dead, or the soldier down.
Read:   docs/v2/mission-11.md, src/core2/objectives.ts, src/core2/scenarios/op11.ts, src/core2/hearth.ts
Change: src/core2/scenarios/op11.ts, src/core2/objectives.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: fail conditions". 2. scenario.fails: objectLost id fire with seconds 30; personLost ids jawan_a, jawan_b count 2; soldierDown. Text keys in three languages (strings register). 3. Warnings: the tick the fire goes out; the first jawan's death; soldier under 40 health. In src/core2/objectives.ts make objectLost read the fire of hearth.ts. 4. Script each case: warning first, then lost with that textKey once, last checkpoint offered. Fire out 29 s and one jawan dead: still playing. A full win: no fail fired.
Check:  npm run test:one -- "op11: fail conditions"
Expect: 1 pass, 0 fail
If stuck: Phase 63 warns under 40 percent health; the fire's warning is the moment it goes dark.

### S075.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) The fire never dies. (2) Nobody goes down. (3) Find Bhola's unsent letter.
Read:   docs/v2/mission-11.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op11.ts
Change: src/core2/scenarios/op11.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: optional goals". 2. Attach the three goals of OPTIONAL[11] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op11: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S075.12  Stage the big moment   [MAX] [T1]
Goal:   When step 3 begins the wind drops for 10 seconds: the sight cap lifts and six named men, 30 m off, are seen walking at the cave mouth; then the whiteout returns.
Read:   docs/v2/mission-11.md, src/core2/scenarios/op11.ts, src/core2/moment.ts, src/render/field2/fx2.ts
Change: src/core2/scenarios/op11.ts, src/core2/moment.ts, src/render/field2/fx2.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: the big moment changes the ground": the moment event fires on the tick step 3 begins and not before; assert every change below. 2. In src/core2/moment.ts add to every change after (seconds late) and for (seconds, then undone), and two changes: sight {capM} and advance {ids, to}. 3. Moment atStep 3: weather clear for 10; sight capM 40 for 10; reveal line_1 to line_6 (posted 30 m off the mouth from the start); advance them to the mouth. Scene at most 8 s by phase 65's look rule. 4. Assert at second 5 the soldier sees all six and each has moved toward the mouth; at second 11 weather is blizzard, cap 12, and they are still walking in. 5. Draw the snow curtain falling and closing in src/render/field2/fx2.ts; register watch-scenario "op11:moment" in src/web/scenes.ts, starting 3 s before the trigger.
Check:  npm run test:one -- "op11: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: The six are on the map from the start, so no entry rule is broken by revealing them.
Criteria: G3.1, G3.4

### S075.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 11's big moment (For ten seconds the wind drops and you see the whole line of them, thirty metres off, walking straight at you.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op11.ts, src/render/field2/fx2.ts, docs/v2/mission-11.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op11.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op11:moment" for 14 s; it starts 3 s before the moment (when step 3 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op11:moment 14; this is seen: For ten seconds the wind drops and you see the whole line of them, thirty metres off, walking straight at you. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S075.14  Plant what is learned   [STD] [T1]
Goal:   Bhola stays at the rope head, his radio clicks on for 30 seconds after the others are down and then stops, and the fact intel.op11 is saved.
Read:   docs/v2/mission-11.md, src/core2/scenarios/op11.ts, src/core2/objectives.ts, src/core2/facts.ts
Change: src/core2/scenarios/op11.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: what is learned". 2. Add Bhola's line at the rope head when step 4 begins (three languages, strings register), from the mission file. Hearing it sets "intel.op11" through src/core2/facts.ts (phase 65). 3. Assert he is waiting at the rope head, not following; click events continue for 900 ticks after step 4 ends and none come later. 4. Assert the fact is set by the time step 4 ends, the run result lists it, and a save merged with that result gives it to the next world.
Check:  npm run test:one -- "op11: what is learned"
Expect: 1 pass, 0 fail
If stuck: The click stop is the tailS of step 1; do not add a second timer.

### S075.15  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 11 (cold, heat packs and fires, 12 m sight, footprints, fighting by sound) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-11.md, src/core2/scenarios/op11.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op11.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op11: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S075.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 11 has at least 8 radio lines from bhola, guru, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-11.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op11.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op11.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op11: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S075.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 11 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-11.md, src/core2/scenarios/op11.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op11.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op11: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S075.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 11 can be played in two styles: from cover with automatic fire, and by going round with the khukri, grenades or placed traps.
Read:   docs/v2/mission-11.md, src/core2/scenarios/op11.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op11.ts, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: two styles". 2. Script the test player to win fight A from cover: assert every kill was by gunfire and he was behind cover for at least 70% of the fight. 3. Script it again along the covered side route: assert fight A is won with at most 20 rounds fired and at least 2 kills by khukri, grenade or trap. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op11: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S075.19  Dress the place   [MAX] [T5]
Goal:   Operation 11 looks like its place and hour (The snowfield in a whiteout; afternoon blizzard) and its step places can be told apart.
Read:   docs/v2/mission-11.md, src/core2/scenarios/op11.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op11.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Register the see-scene "op11:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things. 4. In src/render/field2/world.ts draw each new thing with a simple model: the cave fire, the rope line, Bhola's radio. The things view shows one of each in a row.
Check:  SEE: npm run see -- op11:views; four labelled views are present, in each the ground is lit by daylight, blowing snow is visible, and each of the first three holds a landmark the other two do not; the things view shows the cave fire, the rope line, Bhola's radio, each its own recognisable shape, none a plain box
Expect: Four views; the hour is right; three different landmarks; no new thing is a box.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S075.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 11 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-11.md, src/app2/brief2.ts, src/core2/scenarios/op11.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op11". 2. Make sure Operation 11 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.11.name, op.11.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op11", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op11" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op11"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S075.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 11 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op11.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op11.ts
Do:     1. Run npm run play2 -- op11 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op11 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S075.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 11 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 2.47), and under 1.3 times in the starting calibre alone (model: 0.69).
Read:   tools/loot-sim.ts, src/core2/scenarios/op11.ts, design2/loot.json
Change: src/core2/scenarios/op11.ts
Do:     1. Run node tools/loot-sim.ts op11. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op11
Expect: Exit code 0; a line "loot-sim op11: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S075.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 11 three times on his phone and answered the six questions.
Read:   docs/v2/mission-11.md
Change: docs/v2/playtest/op11.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 11 (Safed Andhera) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-11.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op11.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 11; docs/v2/playtest/op11.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S075.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 11 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op11.md, docs/v2/mission-11.md, src/core2/scenarios/op11.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op11.ts, docs/v2/playtest/op11.md, test/core2/ops/op11.test.ts
Do:     1. Write the test "op11: the owner's answers are applied": docs/v2/playtest/op11.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op11 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op11: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S075.25  Phase gate: Operation 11: Safed Andhera   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S075/spec.md, specs/S075/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S075/tasks.md, docs/v2/SCORE.md, specs/S075/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
