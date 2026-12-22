# S081 Operation 17: Top Ka Jawab: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S081.01 [STD] [T1] Write the chain of steps
- [ ] S081.02 [MAX] [T2] Build the map as data
- [ ] S081.03 [MAX] [T1] Place the enemies and their lives
- [ ] S081.04 [STD] [T1] Set the start kit and the loot
- [ ] S081.05 [MAX] [T1] Step 1: reach
- [ ] S081.06 [MAX] [T1] Step 2: mark
- [ ] S081.07 [MAX] [T1] Step 3: defend
- [ ] S081.08 [MAX] [T1] Step 4: destroy
- [ ] S081.09 [MAX] [T1] Step 5: reach
- [ ] S081.10 [STD] [T1] Make it possible to fail
- [ ] S081.11 [STD] [T1] Track the three optional goals
- [ ] S081.12 [MAX] [T1] Stage the big moment
- [ ] S081.13 [MAX] [T5] Watch the big moment
- [ ] S081.14 [STD] [T1] Plant what is learned
- [ ] S081.15 [STD] [T1] Introduce what is new
- [ ] S081.16 [MAX] [T1] Write its radio
- [ ] S081.17 [MAX] [T1] Shape the two main fights
- [ ] S081.18 [MAX] [T1] Prove a second way through
- [ ] S081.19 [MAX] [T5] Dress the place
- [ ] S081.20 [STD] [T1] Fill the briefing and list the operation
- [ ] S081.21 [MAX] [T4] Let the test player finish it
- [ ] S081.22 [STD] [T2] Check the ammunition
- [ ] S081.23 [YOU] [T5] Ask the owner to play it
- [ ] S081.24 [MAX] [T1] Tune it from his answers
- [ ] S081.25 [STD] [T2] Phase gate: Operation 17: Top Ka Jawab

### S081.01  Write the chain of steps   [STD] [T1]
Goal:   A test proves Operation 17's chain is reach, mark, defend, destroy, reach, in that order, each step naming a place, and differs from the chain of every earlier operation.
Read:   docs/v2/mission-17.md, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/scenarios/op17.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: its steps". 2. Create src/core2/scenarios/op17.ts: a scenario whose objectives list holds the chain: for each step its kind, a place id and a text key (op.17.step.1 and so on). Register it as "op17" in src/core2/scenarios/index.ts. 3. Add the step texts in three languages to the strings register, from the mission file, each under 70 characters. 4. Assert the kinds in order are reach, mark, defend, destroy, reach, every step names a place id, and every text key exists in three languages. 5. Assert no earlier operation in the register has the same kinds in the same order.
Check:  npm run test:one -- "op17: its steps"
Expect: 1 pass, 0 fail
If stuck: The places themselves are laid out in the next pocket; here they are only named. Step types are in src/core2/objectives.ts.
Criteria: G4.1

### S081.02  Build the map as data   [MAX] [T2]
Goal:   Operation 17 has a map built from the kit that holds every place its steps name, with no open stretch over 25 m between step places, two routes between them, and at least three ways in.
Read:   docs/v2/mission-17.md, src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenarios/op17.ts
Change: src/core2/scenarios/op17.ts
Do:     1. Lay out An observation post on a spur facing the peak in src/core2/scenarios/op17.ts from prefabs and zones, about 176 by 246 m, with a place for every place id of the chain. 2. Add cover so no stretch on the shortest path between two consecutive step places is open for more than 25 m, lamps and fires that matter in the dark, and give scenario.entries at least 3 entry points on the edges. 3. Give two routes between each pair of consecutive step places: one short and exposed, one long and covered. 4. Run node tools/map-check.ts op17 and fix every problem it prints.
Check:  node tools/map-check.ts op17
Expect: Last line: map-check op17: 0 problems
If stuck: Draw the map for the story first, then for the fight: the player should be able to guess where things are.

### S081.03  Place the enemies and their lives   [MAX] [T1]
Goal:   A test proves Operation 17 holds its roster (10 bandookchi, 2 nishanchi, 1 machinegun, 4 dhaava, 2 topwala) in squads of 2 to 5, each enemy with a routine at a real place or an entry step.
Read:   docs/v2/mission-17.md, src/core2/scenario.ts, src/core2/ai/routine.ts, src/core2/scenarios/op17.ts
Change: src/core2/scenarios/op17.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: roster matches design". 2. Place 19 enemies by kind as listed. At least half are on the map at the start, grouped in squads of 2 to 5 with roles; the rest are attached to the step of the chain that brings them, with an entry point. 3. Give each placed enemy a routine from the routine union at a place that makes sense for the story. 4. Assert the counts by kind (5 kinds, at least 3), that every squad has 2 to 5 members (sentries may stand alone), and that everyone has a routine at an existing place or an entry step. 5. Assert no one starts within 40 m of the soldier or in his line of sight at the start.
Check:  npm run test:one -- "op17: roster matches design"
Expect: 1 pass, 0 fail
If stuck: Reinforcement waves count toward the roster; say in data which step releases them.
Criteria: F1.4

### S081.04  Set the start kit and the loot   [STD] [T1]
Goal:   A test proves the soldier starts with: Nishanchi rifle, pistol, nishan-batti, barf ka kapda; and that the loot worth finding is on the map and reachable: 84 mm with 2 rounds, scope 8x.
Read:   docs/v2/mission-17.md, src/core2/loot.ts, design2/items.json, src/core2/scenarios/op17.ts
Change: src/core2/scenarios/op17.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: start kit and key loot". 2. Set the start kit in the scenario with item ids from design2/items.json; a starting gun has a full magazine and three more in reserve. Where the design lets the player choose, list the allowed choices. 3. Place the key loot at fixed spots that reward exploring or risk, and containers for side loot rolled from the attempt seed. 4. Assert the kit ids and rounds, that each key item exists at a reachable spot, and that two attempt seeds give different side loot.
Check:  npm run test:one -- "op17: start kit and key loot"
Expect: 1 pass, 0 fail
If stuck: Key loot is fixed; only side loot is rolled. Hinglish names map to ids in design2/items.json.

### S081.05  Step 1: reach   [MAX] [T1]
Goal:   The soldier crawls the spur to the observation post past the enemy lookouts: prone he arrives unnoticed, standing he is noticed; the step ends within 3 m.
Read:   docs/v2/mission-17.md, src/core2/scenarios/op17.ts, src/core2/objectives.ts, src/core2/ai/senses.ts
Change: src/core2/scenarios/op17.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: step 1 reach". 2. Night. A 60 m broken-rock crawl to the post, two pehredar and one nishanchi on the peak side watching it, a few rocks for cover. 3. Script crawling prone on 5 seeds: no foe reaches alert, no shout, step ends within 3 m and is open at 6 m. 4. Script walking the same line standing: at least one foe turns suspicious before the post. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op17: step 1 reach"
Expect: 1 pass, 0 fail
If stuck: Prone notice time is four times standing; tune rock spacing, not senses.

### S081.06  Step 2: mark   [MAX] [T1]
Goal:   Five targets on the peak are marked with the nishan-batti, each while no foe sees the soldier; marking fires no shells.
Read:   docs/v2/mission-17.md, src/core2/scenarios/op17.ts, src/core2/tools.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op17.ts, src/core2/tools.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: step 2 mark". 2. Five mark targets 100 to 250 m away with a clear line from the post: two gun pits, a mortar, a store, a radio tent; mark tool designator. 3. In src/core2/tools.ts: during a mark step a 2 s designator hold within 3 m of a target records the mark, with no barrage and the tool kept; refused while any foe sees the soldier. 4. Script five: open at four, ends on five. Doorbeen on the fifth does not count. A foe seeing him: refused with a reason event; out of sight again: accepted. 5. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op17: step 2 mark"
Expect: 1 pass, 0 fail
If stuck: Being seen never fails this step; it only refuses the mark.

### S081.07  Step 3: defend   [MAX] [T1]
Goal:   The soldier holds the post for 120 seconds, calling shells in close every 30 seconds; foes inside the post for 10 seconds overrun it.
Read:   docs/v2/mission-17.md, src/core2/scenarios/op17.ts, src/core2/tools.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op17.ts, src/core2/tools.ts, src/core2/objectives.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: step 3 defend". 2. At step start every living foe turns alert toward the post; three waves of 3 or more enter at 5, 45 and 85 s by fair entry. 3. In tools.ts: in this step the designator is not spent; it reloads in 30 s (knob barrageS 30, 24 to 36). Shells hurt him too, and his ring shows. 4. In objectives.ts add defend param overrun {radiusM 6, seconds 10}. Timer 120 s (knob defendSeconds 120, 96 to 144). 5. Script: ends at tick 3600 with calls at least 900 ticks apart; a second call too soon refused; soldier in the ring hurt; foe inside 9 s: fine; 10 s: lost. Waves entered. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op17: step 3 defend"
Expect: 1 pass, 0 fail
If stuck: Barrage numbers are phase 44's; only the reuse time is new.

### S081.08  Step 4: destroy   [MAX] [T1]
Goal:   The last bunker is destroyed by the 84 mm taken from its crate; rifle, frag and shells from the designator leave it standing.
Read:   docs/v2/mission-17.md, src/core2/scenarios/op17.ts, src/core2/objectives.ts, src/core2/launcher.ts
Change: src/core2/scenarios/op17.ts, src/core2/blast.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: step 4 destroy". 2. Place the 84 mm with 2 rounds as loot at the post, plus one spare round in a crate 20 m on (our choice; knob spareRounds 1, 0 to 2). Bunker: hardTarget, within 140 m of a covered firing spot. 3. In src/core2/blast.ts make sure designator shells never destroy a hard target. 4. Script rifle, frag and a shell on it: standing, step open. Script one 84 mm hit from the firing spot: destroyed, step ends. 5. Assert two misses still leave the spare round to take. 6. On the tick this step ends, assert restoreCheckpoint(takeCheckpoint(world)) has the same fingerprint2 as the world.
Check:  npm run test:one -- "op17: step 4 destroy"
Expect: 1 pass, 0 fail
If stuck: A launch is clamped to 140 m; place the firing spot inside that.

### S081.09  Step 5: reach   [MAX] [T1]
Goal:   The mission is won when the soldier reaches the start line below, after the bunker is destroyed, within 3 m.
Read:   docs/v2/mission-17.md, src/core2/scenarios/op17.ts, src/core2/objectives.ts
Change: src/core2/scenarios/op17.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: step 5 reach". 2. Start line marker about 100 m down the far side of the spur, with trench cover and at least 3 of the roster between bunker and marker. 3. Script standing there before the bunker falls: nothing happens. After it: at 6 m open, at 3 m won. 4. Assert the route from bunker to marker exists and no foe is placed within 25 m of the marker. 5. This is the last step: on the tick it ends assert the mission status is won, and that it was not won one tick earlier.
Check:  npm run test:one -- "op17: step 5 reach"
Expect: 1 pass, 0 fail
If stuck: This reach is the fifth step; an early visit must not count.

### S081.10  Make it possible to fail   [STD] [T1]
Goal:   Operation 17 is lost in exactly two cases, each warned first: the soldier falls, or the post is overrun for 10 seconds.
Read:   docs/v2/mission-17.md, src/core2/objectives.ts, src/core2/scenarios/op17.ts
Change: src/core2/scenarios/op17.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: fail conditions". 2. scenario.fails: soldierDown; objectLost id post, which step 3's overrun sets. Text keys in three languages (strings register). 3. Warnings: soldier under 40 health; the first tick a foe stands inside the post's 6 m ring. 4. Script each: warned, then lost once, last checkpoint offered. A foe inside 9 s then killed: still playing. A full win: nothing fired.
Check:  npm run test:one -- "op17: fail conditions"
Expect: 1 pass, 0 fail
If stuck: Overrun counts continuous seconds, so clearing the ring resets it.

### S081.11  Track the three optional goals   [STD] [T1]
Goal:   A test proves the three optional goals are tracked live and paid separately: (1) All five marked before you are seen. (2) No damage from our own shells. (3) A rocket hit on a moving target.
Read:   docs/v2/mission-17.md, src/core2/objectives.ts, src/core2/data/goals.ts, src/core2/scenarios/op17.ts
Change: src/core2/scenarios/op17.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: optional goals". 2. Attach the three goals of OPTIONAL[17] in src/core2/data/goals.ts to scenario.optional, with their numbers. 3. For each goal script one run that earns it and one that misses it: assert the tracker during play and the reward at the end, six cases in all. 4. Assert the three rewards are paid separately: a run that earns exactly one goal is paid for exactly one.
Check:  npm run test:one -- "op17: optional goals"
Expect: 1 pass, 0 fail
If stuck: The goals are design: never change one to make a test easier. If one cannot be earned on this map, change the map.
Criteria: G2.4

### S081.12  Stage the big moment   [MAX] [T1]
Goal:   When step 3 begins the barrage walks up the slope in four red-zone lines, two seconds apart, killing those in them and breaking their cover.
Read:   docs/v2/mission-17.md, src/core2/scenarios/op17.ts, src/core2/moment.ts, src/core2/hazards.ts
Change: src/core2/scenarios/op17.ts, src/core2/moment.ts, src/render/field2/fx2.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: the big moment changes the ground": the moment event fires on the tick step 3 begins and not before; assert every change below. 2. In src/core2/moment.ts add the change redzone {rect, warnS, lastS} that starts a red zone of src/core2/hazards.ts (35 damage a second outside a trench), with phase 75's after. 3. Moment atStep 3: line_1 to line_4 up the slope, warnS 0, lastS 3, at after 0, 2, 4, 6, all over 30 m from the post; remove each line's crates with it. 4. Put one foe and one crate on line 2. Assert nothing there before second 2, both gone by second 5, the bunker stands and the soldier is unhurt. 5. Draw flashes and snow columns climbing in src/render/field2/fx2.ts; register watch-scenario "op17:moment" in src/web/scenes.ts, starting 3 s before the trigger.
Check:  npm run test:one -- "op17: the big moment changes the ground"
Expect: 1 pass, 0 fail
If stuck: Keep the last bunker off every line; step 4 needs it.
Criteria: G3.1, G3.4

### S081.13  Watch the big moment   [MAX] [T5]
Goal:   The clip of Operation 17's big moment (The barrage walks up the slope, one line of fire after another, towards the peak.) shows it clearly and shows what changed afterwards.
Read:   src/core2/scenarios/op17.ts, src/render/field2/fx2.ts, docs/v2/mission-17.md, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/op17.ts, src/app2/look.ts
Do:     1. Run the watch-scenario "op17:moment" for 14 s; it starts 3 s before the moment (when step 3 begins). 2. On the contact sheet find the first frame where the moment is visible and the last frame of the clip. 3. If the moment is not on screen within 8 s of the trigger, or the last frame looks like the first, strengthen the camera cue or the effect and record again.
Check:  WATCH: npm run watch -- op17:moment 14; this is seen: The barrage walks up the slope, one line of fire after another, towards the peak. It is on screen in a frame no later than second 11 and fills at least a quarter of that frame, and the last frame differs from the first in a thing broken, moved, lit, darkened, blocked, cleared or newly seen
Expect: Seen in time, large enough, and the last frame differs.
If stuck: Judge the last frame against the first frame side by side.
Criteria: G3.2

### S081.14  Plant what is learned   [STD] [T1]
Goal:   A test proves the player can find what this operation reveals and that finding it is saved for later missions: In the last bunker: the missing flag from the post, folded, kept.
Read:   docs/v2/mission-17.md, src/core2/items.ts, src/core2/scenarios/op17.ts, src/core2/facts.ts
Change: src/core2/scenarios/op17.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: what is learned". 2. World facts were built in phase 65 (src/core2/facts.ts). 3. Place what is learned as an intel item or a line from a person at the point the story names, with its text in three languages (strings register). 4. Assert picking it up or hearing it sets the fact "intel.op17", that the result of the run lists it, and that a save merged with that result gives it to the next world. 5. If no step of the chain requires this item, script a win that never touches it: assert the mission is won and the fact is not set. If a step does require it, assert instead that the fact is set when that step ends.
Check:  npm run test:one -- "op17: what is learned"
Expect: 1 pass, 0 fail
If stuck: Later phases read these facts to change films, radio lines and one boss fight.

### S081.15  Introduce what is new   [STD] [T1]
Goal:   A test proves each new thing in Operation 17 (the nishan-batti (calling our guns), the 84 mm launcher, danger close) gets one short hint on the HUD the first time it matters, in three languages, and that the mission really contains it.
Read:   docs/v2/mission-17.md, src/core2/scenarios/op17.ts, src/app2/hints2.ts, src/app2/hud2.ts
Change: src/core2/scenarios/op17.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: first-time hints". 2. Hints are shown by src/app2/hints2.ts (phase 65): add this operation's hints to the scenario's hints list. 3. For each new thing write one hint (hint.<thing>, 70 characters or fewer, three languages, strings register) tied to the first moment it can be used here. 4. Play the scripted win through the HUD view: assert each hint's line appears at its moment with no facts set, does not appear again once its fact is set, and never appears while the soldier is under fire. 5. Assert the scenario holds the item, enemy or object each hint speaks of.
Check:  npm run test:one -- "op17: first-time hints"
Expect: 1 pass, 0 fail
If stuck: A hint says what to do with a thumb, not what a thing is.
Criteria: G4.2

### S081.16  Write its radio   [MAX] [T1]
Goal:   A test proves Operation 17 has at least 8 radio lines from meera, tashi, one for each step start and the rest tied to what the player does, in three languages.
Read:   docs/v2/mission-17.md, docs/v2/PEOPLE.md, docs/DENY_WORDS.txt, src/app2/radio2.ts
Change: src/core2/scenarios/op17.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: radio lines". 2. Radio lines are played by src/app2/radio2.ts (phase 65). 3. Write the lines as radio.op17.<n> in the strings register, with speaker and trigger in the scenario: one per step start (5 of them), plus reactions (first silent kill, alarm, health under 30, the big moment). 4. Keep each under 80 characters and in the speaker's voice as PEOPLE.md describes it. 5. Assert 8 or more lines, a line triggered by each of the 5 step starts, only the speakers named above, three languages each, and no word from docs/DENY_WORDS.txt. 6. Play the scripted win through radioStep: assert each step-start line was the current line once and no two lines overlapped.
Check:  npm run test:one -- "op17: radio lines"
Expect: 1 pass, 0 fail
If stuck: One line at a time, never over a tell; humour only from Bhola and Tashi.

### S081.17  Shape the two main fights   [MAX] [T1]
Goal:   A test proves the two largest fights of Operation 17 each have a squad with a line and a flank or push element, on ground with at least 6 cover pieces, a covered side route for the player and a place for the enemy to fall back to.
Read:   docs/v2/mission-17.md, src/core2/scenarios/op17.ts, src/core2/ai/squad.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op17.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: main fights". 2. Name the two fights in the scenario as fight A and fight B, each with an area, the squads in it, and a fall-back place for those squads. 3. Assert each area has at least 6 cover pieces. 4. Assert that besides the straight path from its near edge to its far edge a second path exists that shares under 70% of its cells with the first and stays within 3 m of cover for at least 60% of its length. 5. Assert each fight's squads hold a line role and a flank or push role, and that the fall-back place is behind hard cover from the area's near edge. 6. Run each on 5 seeds with the test player: a fight lasts from the first shout event in its area until all its squads are dead, fled or surrendered; assert 20 to 90 s.
Check:  npm run test:one -- "op17: main fights"
Expect: 1 pass, 0 fail
If stuck: A fight under 20 s was a slaughter; over 90 s, a stalemate: move cover, not health.

### S081.18  Prove a second way through   [MAX] [T1]
Goal:   A test proves Operation 17 can be played in two styles: from cover with automatic fire, and by going round with the khukri, grenades or placed traps.
Read:   docs/v2/mission-17.md, src/core2/scenarios/op17.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op17.ts, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: two styles". 2. Script the test player to win fight A from cover: assert every kill was by gunfire and he was behind cover for at least 70% of the fight. 3. Script it again along the covered side route: assert fight A is won with at most 20 rounds fired and at least 2 kills by khukri, grenade or trap. 4. If one style cannot win, change the map or the roster until both do.
Check:  npm run test:one -- "op17: two styles"
Expect: 1 pass, 0 fail
If stuck: Two styles is what makes a player replay a mission.

### S081.19  Dress the place   [MAX] [T5]
Goal:   Operation 17 looks like its place and hour (An observation post on a spur facing the peak; before dawn) and its step places can be told apart.
Read:   docs/v2/mission-17.md, src/core2/scenarios/op17.ts, src/render/field2/world.ts
Change: src/core2/scenarios/op17.ts, src/render/field2/world.ts
Do:     1. Set light, sky, weather and fog for the hour in the scenario; place story objects from the mission file where the player will pass them. 2. Give each step's place one landmark that no other place has. 3. Register the see-scene "op17:views" in src/web/scenes.ts: four views side by side, labelled: the start, the place of the big moment, the last step's place, and things. 4. In src/render/field2/world.ts draw each new thing with a simple model: the five mark targets, the observation post, the launcher crate, the last bunker. The things view shows one of each in a row.
Check:  SEE: npm run see -- op17:views; four labelled views are present, in each the sky is dark or absent and at least one lamp or fire lights the ground, and each of the first three holds a landmark the other two do not; the things view shows the five mark targets, the observation post, the launcher crate, the last bunker, each its own recognisable shape, none a plain box
Expect: Four views; the hour is right; three different landmarks; no new thing is a box.
If stuck: Night is dark blue with pools of lamp light, never black: the player must still read cover.

### S081.20  Fill the briefing and list the operation   [STD] [T1]
Goal:   A test proves Operation 17 can be chosen from the Kahani list, and that its brief shows its story line, steps, optional goals, fail conditions and start kit in three languages.
Read:   docs/v2/mission-17.md, src/app2/brief2.ts, src/core2/scenarios/op17.ts, src/app2/campaign.ts
Change: src/app2/campaign.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief2: op17". 2. Make sure Operation 17 appears in the Kahani list of src/app2/campaign.ts. 3. Add op.17.name, op.17.story (two sentences from the mission file) and the goal and fail texts in three languages to the strings register. 4. Assert the list holds "op17", choosing it gives a brief view that lists every step, the three optional goals, each fail condition and the start kit, and Start creates a world from the "op17" scenario. 5. Assert every text fits its box in the landscape and square layouts.
Check:  npm run test:one -- "brief2: op17"
Expect: 1 pass, 0 fail
If stuck: The brief tells what must be done, never how.

### S081.21  Let the test player finish it   [MAX] [T4]
Goal:   The test player finishes Operation 17 on Jawan on at least 7 of the seeds 1 to 10, with a median time of 8 to 15 minutes.
Read:   src/core2/bot2.ts, src/core2/scenarios/op17.ts, tools/play2.ts
Change: src/core2/bot2.ts, src/core2/scenarios/op17.ts
Do:     1. Run npm run play2 -- op17 1-10. 2. Where the bot fails, decide whether the bot or the mission is wrong; fix the bot's general skill, or a number in scenario.knobs inside its min and max. 3. Never give the bot knowledge a player would not have. 4. Paste the summary line into the phase's evidence.md.
Check:  npm run play2 -- op17 1-10
Expect: wins 7/10 or more; median time 8 to 15 minutes.
If stuck: Three losses in the same place point at the map, not at the bot.
Criteria: G4.3

### S081.22  Check the ammunition   [STD] [T2]
Goal:   The loot simulation shows Operation 17 gives 1.6 to 3.0 times the rounds its enemies cost (design model: 2.03), and under 1.3 times in the starting calibre alone (model: 0.55).
Read:   tools/loot-sim.ts, src/core2/scenarios/op17.ts, design2/loot.json
Change: src/core2/scenarios/op17.ts
Do:     1. Run node tools/loot-sim.ts op17. 2. If it exits 1, change the start kit, the side-loot containers or their tier in the scenario, never the weapons table. 3. Run it again and paste its line into the phase's evidence.md.
Check:  node tools/loot-sim.ts op17
Expect: Exit code 0; a line "loot-sim op17: ratio X own Y" with X from 1.6 to 3.0 and Y under 1.3.
If stuck: Too much ammunition makes the enemy's rifle and the khukri pointless.

### S081.23  Ask the owner to play it   [YOU] [T5]
Goal:   The owner has played Operation 17 three times on his phone and answered the six questions.
Read:   docs/v2/mission-17.md
Change: docs/v2/playtest/op17.md
Do:     1. Run npm run build and send him out/sherdil-2.html. 2. Tell him: "Game kholo, Mission dabao, Kahani ki list me Operation 17 (Top Ka Jawab) chuno. Teen baar khelo, phone teda karke. Phir in sawaalon ke jawab likh do." 3. Paste the six questions from the Playtest form in docs/v2/mission-17.md and ask him to copy the line the result screen shows after each try. 4. Save his answers word for word in docs/v2/playtest/op17.md under the headings Jawab and Nateeja.
Check:  YOU: the owner has pasted his answers for Operation 17; docs/v2/playtest/op17.md holds six answers and three result lines
Expect: Six answers and three result lines saved.
If stuck: Do not tune before he has played.

### S081.24  Tune it from his answers   [MAX] [T1]
Goal:   Each problem the owner named in Operation 17 is answered in writing by one knob change inside its safe range, a note for phase 99, or a reason for no change; and the test player still finishes it.
Read:   docs/v2/playtest/op17.md, docs/v2/mission-17.md, src/core2/scenarios/op17.ts, src/core2/bot2.ts
Change: src/core2/scenarios/op17.ts, docs/v2/playtest/op17.md, test/core2/ops/op17.test.ts
Do:     1. Write the test "op17: the owner's answers are applied": docs/v2/playtest/op17.md has six answers and three result lines, and a section "Kya badla" with one line per problem he named (or the single line "koi shikayat nahi"). 2. Each line reads: his words -> knob id old to new, or -> note for S099, or -> no change: reason. 3. Assert every knob id named exists in scenario.knobs, that its value in the scenario equals the "new" number written, and that it is inside its min and max. 4. Write the "Kya badla" lines and make the knob changes; a complaint about a weapon or an enemy kind becomes a note, not a change. 5. Run npm run play2 -- op17 1-10 again: it must still show wins 7/10 or more. If you changed a knob, run npm run golden2 and re-record on purpose, saying so in the commit.
Check:  npm run test:one -- "op17: the owner's answers are applied"
Expect: 1 pass, 0 fail
If stuck: One knob per complaint; two knobs hide which one worked.

### S081.25  Phase gate: Operation 17: Top Ka Jawab   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S081/spec.md, specs/S081/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S081/tasks.md, docs/v2/SCORE.md, specs/S081/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
