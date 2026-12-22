# S065 Operation 1: Pehli Raat: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S065.01 [STD] [T1] Write the chain of steps
- [ ] S065.02 [MAX] [T2] Build the map as data
- [ ] S065.03 [MAX] [T1] Place the enemies and their lives
- [ ] S065.04 [STD] [T1] Set the start kit and the loot
- [ ] S065.05 [MAX] [T1] Step 1: reach
- [ ] S065.06 [MAX] [T1] Step 2: plant
- [ ] S065.07 [MAX] [T1] Step 3: defend
- [ ] S065.08 [MAX] [T1] Step 4: collect
- [ ] S065.09 [MAX] [T1] Step 5: mark
- [ ] S065.10 [STD] [T1] Make it possible to fail
- [ ] S065.11 [STD] [T1] Track the three optional goals
- [ ] S065.12 [MAX] [T1] Stage the big moment
- [ ] S065.13 [MAX] [T5] Watch the big moment
- [ ] S065.14 [MAX] [T1] Plant what is learned
- [ ] S065.15 [MAX] [T1] Introduce what is new
- [ ] S065.16 [MAX] [T1] Write its radio
- [ ] S065.17 [MAX] [T1] Shape the two main fights
- [ ] S065.18 [MAX] [T1] Prove a second way through
- [ ] S065.19 [MAX] [T5] Dress the place
- [ ] S065.20 [MAX] [T1] Build the Kahani list and fill the briefing
- [ ] S065.21 [MAX] [T4] Let the test player finish it
- [ ] S065.22 [STD] [T2] Check the ammunition
- [ ] S065.23 [YOU] [T5] Ask the owner to play it
- [ ] S065.24 [MAX] [T1] Tune it from his answers
- [ ] S065.25 [STD] [T2] Phase gate: Operation 1: Pehli Raat

### S065.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 1's chain is reach, plant, defend, collect, mark, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-01.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: its steps". 2. Create src/core2/scenarios/op01.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.1.step.1 and so on). Register it as "op01" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, plant, defend, collect, mark, every step names a place id, and every text key exists in three languages.
Check:  npm run test:one -- "op01: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S065.02  Build the map as data   [MAX] [T2]
Goal:   Operation 1 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-01.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op01.ts
Change: src/core2/scenarios/op01.ts
Do:     1. Lay out Chowki 7, a small post below the ridge in src/core2/scenarios/op01.ts from prefabs and zones, about 160 by 220 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, lamps and fires that matter in the dark, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op01 and fix every problem it prints.
Check:  node tools/map-check.ts op01
Expect: Last line: map-check op01: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S065.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 1 holds its roster (4 pehredar, 8 bandookchi, 3 dhaava) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-01.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op01.ts
Change: src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: roster matches design". 2. Place 15 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind, that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op01: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.

### S065.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: INSAS with 60 rounds, khukri, 2 patti; and that the loot worth finding is on the map and reachable: jacket 1, helmet 1, 2 claymores, pistol, a suppressor in the hidden crate.
Read:   docs/v2/mission-01.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op01.ts
Change: src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op01: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S065.05  Step 1: reach   [MAX] [T1]
Goal:   The soldier takes the jacket, bandages and rounds from the armoury hut, and step 1 ends when he stands within 3 m of the armoury marker.
Read:   docs/v2/mission-01.md, src/core2/scenarios/op01.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: step 1 reach". 2. Put the marker inside the armoury hut. Lay within 3 m of it: vest1, helmet1, 2 claymore, 1 pistol, 2 bandage and 60 rounds of ammo_5.56_ball. 3. Script walking there: assert no step-done at 3.1 m, step 1 done at 3.0 m, and no foe within 40 m of the hut before it ends. 4. Script taking everything: assert the pack gains the vest1, both bandages, the 60 rounds and both claymores. Walk out without them, return, and assert they are still there to take. 5. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op01: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: The claymores are needed in step 2, so nothing in the hut may ever vanish.

### S065.06  Step 2: plant   [MAX] [T1]
Goal:   In a 60 second preparation the soldier places both claymores on their two marked spots and can choose between two trenches; step 2 ends when both claymores are placed.
Read:   docs/v2/mission-01.md, src/core2/scenarios/op01.ts, src/core2/objectives.ts, src/core2/placed.ts
Change: src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: step 2 plant". 2. Mark spots claymore.south and claymore.west, one facing each probe path, and two trenches, trench.south and trench.west, each with 2 or more sandbag cover pieces. 3. Set the step's preparation time to knob op01.prep: 60 s, range 48 to 72 (mission knob: step timer x0.8 to x1.2). 4. Script both placements: each takes a 2 s unmoved use press and one claymore; one placed step-done is absent, two ends the step. A claymore 3 m off a spot does not count. 5. Place nothing for 60 s: assert probe one enters at tick 1800 and not before, and the step stays open until both are placed. Assert a clear walk from both trenches to both spots. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op01: step 2 plant"
Expect: 1 pass, 0 fail
If stuck: Use the phase 21 plant rule; do not build a second preparation timer.

### S065.07  Step 3: defend   [MAX] [T1]
Goal:   The signal hut stands through three probes for 210 seconds, the third coming from the west flank, and step 3 ends on the timer.
Read:   docs/v2/mission-01.md, src/core2/scenarios/op01.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: step 3 defend". 2. Set the defended thing signal.hut with health 100; each foe within 4 m drains 4 a second (phase 21 rule). Set knob op01.hold 210 s, range 168 to 252. 3. Probe one enters south at 0 s (never sent twice if preparation ran out), probe two south-east at 70 s. Probe three, with all 3 dhaava, waits at the west entry and advances at 140 s. Each has 3 or more men. 4. Script a defence: assert each probe arrives at its own time and entry, probe three comes from west of the hut, and the step ends at tick 6300, not at 6299. 5. Hold two foes beside the hut: assert a warning below health 40 and mission lost at 0. 6. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op01: step 3 defend"
Expect: 1 pass, 0 fail
If stuck: The probe three men must already wait at the west entry, because the flare of the big moment shows them.

### S065.08  Step 4: collect   [MAX] [T1]
Goal:   The dead scout lies below the south slope with a radio that is still talking; step 4 ends only when that radio is in the soldier's pack.
Read:   docs/v2/mission-01.md, src/core2/scenarios/op01.ts, src/core2/objectives.ts, design2/items.json
Change: src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op01: step 4 collect". 2. Place a dead scout's body 35 to 45 m south of the hut, outside both trenches, with one ground item radio (design2/items.json) on it. 3. In src/core2/objectives.ts, while the collect step is live, emit event chatter {at} from the item every knob op01.chatter seconds: our choice 8, range 5 to 12. Register the event in src/core2/types.ts. 4. Script waiting 17 s: assert exactly 2 chatter events at the scout. Pick up a bandage: the step stays open. Pick up the radio: the step ends and chatter stops. 5. On the tick the step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op01: step 4 collect"
Expect: 1 pass, 0 fail
If stuck: Chatter is a voice for the player only; it must not make a noise event that foes hear.

### S065.09  Step 5: mark   [MAX] [T1]
Goal:   The soldier lights the signal fire on the hut roof with a 3 second hold; step 5 ends then and the operation is won.
Read:   docs/v2/mission-01.md, src/core2/scenarios/op01.ts, src/core2/objectives.ts, src/core2/light.ts
Change: src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts, src/core2/objectives.ts
Do:     1. Write the test "op01: step 5 mark". 2. Put mark place roof.fire at the hut's roof ladder and a fire light signal.fire there, off. The step's tool is hold (phase 63): 3 s within 2 m. 3. When the step ends switch signal.fire on. Assert it is off before and lit after, and the run's status is won. 4. Script the wrong ways: a doorbeen look at it, 2 s of holding and then moving, and a hold from 2.5 m each leave it unlit and the step open. 5. Before the win, assert restoreCheckpoint(takeCheckpoint(world)) returns to the start of step 5 with the fingerprint2 recorded on that tick.
Check:  npm run test:one -- "op01: step 5 mark"
Expect: 1 pass, 0 fail
If stuck: Lighting is one hold at the ladder; there is no climbing in this operation.

### S065.10  Make it possible to fail   [STD] [T1]
Goal:   A test proves Operation 1 fails in exactly these cases, each with its own message and a warning before it: You fall; the signal hut burns down.
Read:   docs/v2/mission-01.md, src/core2/objectives.ts, src/core2/scenarios/op01.ts
Change: src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: fail conditions". 2. Add each fail condition to scenario.fails with one of the Fail kinds of src/core2/objectives.ts, a text key in three languages (strings register), and a warning event when it is close (one more loss allowed, or 20 s left). 3. Script each case: assert the warning came first, the mission ends with that reason, and the last checkpoint is offered. 4. Script a full win: assert no fail reason fired.
Check:  npm run test:one -- "op01: fail conditions"
Expect: 1 pass, 0 fail
If stuck: A fail the player did not see coming is a design fault: check the warning fires first.

### S065.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) Never drop below 40 health. (2) Find the hidden crate under the water tank. (3) Make 5 kills from behind cover.
Read:   docs/v2/mission-01.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op01.ts
Change: src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: optional goals". 2. Attach the three goals of OPTIONAL[1] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op01: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S065.12  Stage the big moment   [MAX] [T1]
Goal:   When step 3 begins a parachute flare lights the post for 20 seconds, shows the waiting west line and the west fence is down; its scene lasts at most 8 s.
Read:   docs/v2/mission-01.md, src/core2/scenarios/op01.ts, src/core2/objectives.ts, src/app2/look.ts
Change: src/core2/scenarios/op01.ts, src/core2/moment.ts, src/app2/look.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: the big moment changes the ground": the moment event fires on the tick step 3 begins and not before, and every listed change is applied on that tick. 2. Create src/core2/moment.ts, the runner for every operation: a scenario declares moment {atStep, place, changes}; the runner applies the changes when the step begins and emits a moment event. 3. A change removes, adds or moves a cover piece or path, switches a light (optionally ending after N seconds), sets the weather, or reveals named enemies. 4. Declare moment {atStep 3, place west.entry}: add a 20 s flare light over the west ridge, reveal every probe three foe, remove cover fence.west. Assert all three, and the light off 20 s later. 5. In src/app2/look.ts turn look toward a moment's place for at most 8 s when its event fires, unless the player is dragging; the soldier stays controllable. Assert it. 6. Register the watch-scenario "op01:moment" in src/web/scenes.ts, starting 3 s before the trigger.
Check:  npm run test:one -- "op01: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: If the player can miss it by looking away, the camera cue is not strong enough.
Criteria: G3.1, G3.4

### S065.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 1's big moment (A parachute flare pops over the ridge and shows a second line of men nobody had seen.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op01.ts, src/render/field2/fx2.ts, docs/v2/mission-01.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op01.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op01:moment" for 14 s; it starts 3 s before the moment (when step 3 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op01:moment 14; this is seen: A parachute flare pops over the ridge and shows a second line of men nobody had seen. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S065.14  Plant what is learned   [MAX] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: The captured radio carries Sargana's voice reading out your post's own duty roster. Someone gave it to him.
Read:   docs/v2/mission-01.md, src/core2/items.ts, src/core2/scenarios/op01.ts, src/app/save.ts
Change: src/core2/facts.ts, src/app/save.ts, src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: what is learned". 2. Create src/core2/facts.ts: the world holds a set of fact ids; setFact(world, id) and hasFact(world, id); the result of a run lists its facts. 3. In src/app/save.ts keep a facts list, merge a result into it, and give it to the next world. 4. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 5. Assert picking it up or hearing it sets the fact "intel.op01", that the result of the run lists it, and that a save merged with that result gives it to the next world. 6. Step 4 requires the radio: assert the fact "intel.op01" is set on the tick step 4 ends, and not before the radio is picked up.
Check:  npm run test:one -- "op01: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S065.15  Introduce what is new   [MAX] [T1]
Goal:   A test proves each new thing in Operation 1 (moving, looting, cover, firing by itself, healing; pehredar, bandookchi, dhaava) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-01.md, src/core2/scenarios/op01.ts, src/app2/hud2.ts, src/core2/facts.ts
Change: src/core2/scenarios/op01.ts, src/app2/hints2.ts, src/app2/hud2.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: first-time hints". 2. Create src/app2/hints2.ts: a scenario lists hints {id, textKey, when}; hintFor(world) returns the hint whose moment has come, unless the fact "hint.<id>" is set or the soldier is under fire; showing it sets that fact. The HUD view in src/app2/hud2.ts carries the line for 4 s. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op01: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S065.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 1 has at least 8 radio lines from guru, bhola, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-01.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/hud2.ts
Change: src/core2/scenarios/op01.ts, src/app2/radio2.ts, src/app2/hud2.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: radio lines". 2. Create src/app2/radio2.ts, used by every operation: a scenario lists radio lines {key, speaker, trigger}; radioStep(world, state) queues a line when its trigger fires, plays one at a time for 3 s each, never during a tell; the HUD view in src/app2/hud2.ts carries the current line. 3. Write the lines as radio.op01.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op01: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S065.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 1 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-01.md, src/core2/scenarios/op01.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op01: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S065.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 1 can be played in two styles: from cover with automatic fire, and by going round with the khukri, grenades or placed traps.
Read:   docs/v2/mission-01.md, src/core2/scenarios/op01.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op01.ts, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: two styles". 2. Script the test player to win fight A from cover: assert every kill was by gunfire and he was behind cover for at least 70% of the fight. 3. Script it again along the covered side route: assert fight A is won with at most 20 rounds fired and at least 2 kills by khukri, grenade or trap. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op01: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S065.19  Dress the place   [MAX] [T5]
Goal:   Operation 1 looks like its place and hour (Chowki 7, a small post below the ridge; dusk into night, clear) and its step places can be told apart, and the things its steps place are recognisable.
Read:   docs/v2/mission-01.md, src/core2/scenarios/op01.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op01.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Draw the dead scout with the radio and the signal fire stack, unlit with simple models in src/render/field2/world.ts; the things view lines up one of each. 4. Register the see-scene "op01:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things.
Check:  SEE: npm run see -- op01:views; four labelled views are present, in each place view the sky is dark or absent and at least one lamp or fire lights the ground, each place view holds a landmark the other two do not, and the things view shows the scout with radio and the signal fire stack, each its own recognisable shape, not a box
Expect: Four views; the hour is right; three different landmarks.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S065.20  Build the Kahani list and fill the briefing   [MAX] [T1]
Goal:   A test proves Operation 1 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-01.md, src/app2/brief2.ts, src/core2/scenarios/op01.ts, src/web/play2.ts
Change: src/app2/campaign.ts, src/web/play2.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op01". 2. Create src/app2/campaign.ts: the Kahani list holds every operation in the scenario register in order; Home's Mission button opens it; choosing one opens its brief; Start plays it. Wire it in play2. 3. Add op.1.name, op.1.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op01", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op01" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op01"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S065.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 1 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op01.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op01.ts
Do:     1. Run npm run play2 -- op01 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op01 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S065.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 1 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 2.17), and under 1.3 times in the starting calibre alone (model: 0.69).
Read:   tools/loot-sim.ts, src/core2/scenarios/op01.ts, design2/loot.json
Change: src/core2/scenarios/op01.ts
Do:     1. Run node tools/loot-sim.ts op01. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op01
Expect: Exit code 0; a line "loot-sim op01: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S065.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 1 three times on his phone and answered the six questions.
Read:   docs/v2/mission-01.md
Change: docs/v2/playtest/op01.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 1 (Pehli Raat) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-01.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op01.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 1; docs/v2/playtest/op01.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S065.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 1 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op01.md, docs/v2/mission-01.md, src/core2/scenarios/op01.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op01.ts, docs/v2/playtest/op01.md, test/core2/ops/op01.test.ts
Do:     1. Write the test "op01: the owner's answers are applied": docs/v2/playtest/op01.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op01 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op01: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S065.25  Phase gate: Operation 1: Pehli Raat   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S065/spec.md, specs/S065/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S065/tasks.md, docs/v2/SCORE.md, specs/S065/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
