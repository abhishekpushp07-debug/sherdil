# S063 Maqsad ka dhaancha: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S063.01 [STD] [T1] Declare fails, goals and knobs
- [ ] S063.02 [STD] [T1] Run extract and escort steps
- [ ] S063.03 [STD] [T1] Run kill, destroy and marking by tool
- [ ] S063.04 [STD] [T1] Run defuse and any planted device
- [ ] S063.05 [STD] [T1] Run any defend and survive
- [ ] S063.06 [STD] [T1] Run rescue steps
- [ ] S063.07 [MAX] [T1] Branch the chain on what happened
- [ ] S063.08 [STD] [T1] State fail conditions and warn early
- [ ] S063.09 [STD] [T1] Declare Chowki 7's fails, goals and knobs
- [ ] S063.10 [STD] [T1] Define twenty kinds of optional goal
- [ ] S063.11 [STD] [T1] Track the three optional goals live
- [ ] S063.12 [STD] [T5] Pay each optional goal its own reward
- [ ] S063.13 [STD] [T1] Give all twenty operations their goals
- [ ] S063.14 [MAX] [T1] Save a checkpoint at each step
- [ ] S063.15 [STD] [T1] Keep the gear held at the checkpoint
- [ ] S063.16 [MAX] [T5] Resume after leaving the game
- [ ] S063.17 [STD] [T1] Turn checkpoints off on Sherdil
- [ ] S063.18 [STD] [T5] Replay from the start for a better grade
- [ ] S063.19 [STD] [T5] Keep the HUD on the live step
- [ ] S063.20 [STD] [T1] Build the brief screen layout
- [ ] S063.21 [STD] [T1] Write goal words in three languages
- [ ] S063.22 [MAX] [T5] Draw the brief and open it
- [ ] S063.23 [MAX] [T5] Show goals and warnings during play
- [ ] S063.24 [STD] [T1] Print step and goal results in play2
- [ ] S063.25 [STD] [T2] Phase gate: Maqsad ka dhaancha

### S063.01  Declare fails, goals and knobs   [STD] [T1]
Goal:   A scenario declares objectives, fails, optional and knobs, and checkScenario rejects a chain outside 3 to 6 steps, an unknown branch id or a knob outside its range.
Read:   src/core2/objectives.ts, src/core2/scenario.ts, docs/v2/mission-01.md
Change: src/core2/objectives.ts, src/core2/scenario.ts, test/core2/objectives.test.ts
Do:     1. Write the test "mission: a scenario declares chain fails goals and knobs" in test/core2/objectives.test.ts. 2. Keep Step and objectives from phase 21; each Step gets id, textKey, marker, next. Add fails Fail[], optional Optional[], knobs Knob[]. 3. Fail {kind: soldierDown|personLost|objectLost|timeOut|alarm, id?, seconds?, textKey}; Optional {id, kind, n?, target?, textKey}; Knob {id, value, min, max}. 4. Add knob(scenario, id) returning value. checkScenario reports each bad case named in the goal; assert each. 5. An alarm is one thing: phase 15's event `shout`, a foe turning alert or combat from calmer. Add no alarm event.
Check:  npm run test:one -- "mission: a scenario declares chain fails goals and knobs"
Expect: 1 pass, 0 fail
If stuck: Phase 21 already has the twelve kinds: extend that union, never a second one.
Criteria: G1.1, G1.4

### S063.02  Run extract and escort steps   [STD] [T1]
Goal:   Escort ends when every named follower is within 3 m of the destination, and extract when soldier and followers reach the exit with earlier steps done.
Read:   src/core2/objectives.ts, src/core2/people.ts
Change: src/core2/objectives.ts, test/core2/objectives.test.ts
Do:     1. Write the test "goal: escort and extract bring everyone" in test/core2/objectives.test.ts. 2. Escort: follower at 3.1 m no, 3.0 m yes; a named person dead fails. 3. Extract: follower 10 m behind no; early arrival with a step left does nothing; all inside 3 m wins. 4. Read civilian states from src/core2/people.ts; do not copy them into objective state.
Check:  npm run test:one -- "goal: escort and extract bring everyone"
Expect: 1 pass, 0 fail
If stuck: Reach at 3 m and collect already run from phase 21.

### S063.03  Run kill, destroy and marking by tool   [STD] [T1]
Goal:   Kill ends when named foes are dead or surrendered, destroy when every named hard target is destroyed, mark when each is marked with its named tool.
Read:   src/core2/objectives.ts, src/core2/allies.ts, src/core2/tools.ts
Change: src/core2/objectives.ts, test/core2/objectives.test.ts
Do:     1. Write the test "goal: kill destroy and mark complete by their rules" in test/core2/objectives.test.ts. 2. Surrendered counts; three of four targets is not done; rifle fire leaves a target whole, a blast destroys it. 3. Mark tool union: hold, doorbeen, designator, flare, doubletap; the wrong tool does not count. Phase 21's hold mark stays. 4. Each runner exposes done and total.
Check:  npm run test:one -- "goal: kill destroy and mark complete by their rules"
Expect: 1 pass, 0 fail
If stuck: A blast from anyone destroys a hard target.

### S063.04  Run defuse and any planted device   [STD] [T1]
Goal:   Plant ends when every spot holds its named device, including C4, and defuse when each enemy device is held 4 seconds without a hit.
Read:   src/core2/objectives.ts, src/core2/placed.ts, src/core2/traps.ts
Change: src/core2/objectives.ts, test/core2/objectives.test.ts
Do:     1. Write the test "goal: plant and defuse finish after their holds" in test/core2/objectives.test.ts. 2. C4 on 3 spots, 2 s hold each: two of three not done. Claymore plant from phase 21 still passes. 3. Defuse 4 s hold; a hit at second 3 restarts it; moving 1 m cancels. 4. A device timer at zero fails the step. Use the hold pattern of src/core2/placed.ts.
Check:  npm run test:one -- "goal: plant and defuse finish after their holds"
Expect: 1 pass, 0 fail
If stuck: Moving more than 1 m away also cancels a hold.

### S063.05  Run any defend and survive   [STD] [T1]
Goal:   Any defend step ends on its timer with the named thing standing and fails when it falls, and survive ends on its timer with the soldier alive.
Read:   src/core2/objectives.ts, src/core2/ai/director.ts, src/core2/types.ts
Change: src/core2/objectives.ts, test/core2/objectives.test.ts
Do:     1. Write the test "goal: defend and survive end on their timers" in test/core2/objectives.test.ts. 2. Defend a truck, not the signal hut: 60 s done at tick 1800; health 0 at 59 s fails. 3. Survive: done at its timer; death before it fails. 4. Waves and their entry points are step data; count ticks, never wall time.
Check:  npm run test:one -- "goal: defend and survive end on their timers"
Expect: 1 pass, 0 fail
If stuck: A paused game steps no ticks, so timers hold by themselves.

### S063.06  Run rescue steps   [STD] [T1]
Goal:   Rescue ends when every named captive is freed and fails when one of them dies.
Read:   src/core2/objectives.ts, src/core2/people.ts, src/core2/types.ts
Change: src/core2/objectives.ts, test/core2/objectives.test.ts
Do:     1. Write the test "goal: rescue frees every named captive" in test/core2/objectives.test.ts. 2. Two of three freed is not done; all three is; one dead fails. 3. Read civilian states from src/core2/people.ts.
Check:  npm run test:one -- "goal: rescue frees every named captive"
Expect: 1 pass, 0 fail
If stuck: Only foes can hurt civilians; the soldier's shots never do.

### S063.07  Branch the chain on what happened   [MAX] [T1]
Goal:   A step names its next step by a condition on world facts, so a raised alarm and a quiet approach lead to different steps.
Read:   src/core2/objectives.ts, src/core2/types.ts
Change: src/core2/objectives.ts, src/core2/types.ts, test/core2/objectives.test.ts
Do:     1. Write the test "chain: next step follows a world fact" in test/core2/objectives.test.ts. 2. Same chain run twice: with an alarm raised the next step is defend, without it collect. 3. next: list of {when, to} with a default; Condition union: alarm, dead, alive, item, timeUnder. 4. Conditions are data, never functions.
Check:  npm run test:one -- "chain: next step follows a world fact"
Expect: 1 pass, 0 fail
If stuck: An unknown branch id is already rejected by checkScenario.
Criteria: G1.3

### S063.08  State fail conditions and warn early   [STD] [T1]
Goal:   Every chain lists its fail conditions as data, each fails the mission when true and raises a warning event before it happens.
Read:   src/core2/objectives.ts, src/core2/types.ts
Change: src/core2/objectives.ts, src/core2/types.ts, test/core2/objectives.test.ts
Do:     1. Write the test "chain: fail conditions warn and then fail" in test/core2/objectives.test.ts. 2. For each of the five Fail kinds: a warn event first, then status lost with its textKey, once each. 3. Warn: person or object under 40 percent health; 30 s left; alarm when a foe turns suspicious. 4. Alarm: warn when a foe turns suspicious; lost on the first `shout` event (the alarm). Cans and shots count only through that shout.
Check:  npm run test:one -- "chain: fail conditions warn and then fail"
Expect: 1 pass, 0 fail
If stuck: Zero alarm events, in every later card, means zero `shout` events.
Criteria: G1.4

### S063.09  Declare Chowki 7's fails, goals and knobs   [STD] [T1]
Goal:   Chowki 7 declares its five steps, two fails, three optional goals and its knobs, and the test player still wins 8 of 10 seeds.
Read:   src/core2/scenarios/chowki7.ts, src/core2/objectives.ts, src/core2/bot2.ts, docs/v2/mission-01.md
Change: src/core2/scenarios/chowki7.ts, test/core2/objectives.test.ts
Do:     1. Write the test "chain: chowki7 declares fails goals and knobs" in test/core2/objectives.test.ts. 2. Assert kinds reach, plant, defend, collect, mark; fails soldierDown and objectLost hut; 3 optional entries. 3. Knobs: every row of the knob table in docs/v2/mission-01.md, with its value, min and max. 4. Run seeds 1 to 10 in the same test: 8 or more wins.
Check:  npm run test:one -- "chain: chowki7 declares fails goals and knobs"
Expect: 1 pass, 0 fail
If stuck: Tune nothing; the scenario must read knob values where it used literals.
Criteria: G1.1

### S063.10  Define twenty kinds of optional goal   [STD] [T1]
Goal:   Twenty optional goal kinds, each with a style and coin reward in data/goals.ts equal to design2/goals.json, each pass and fail in a built world.
Read:   src/core2/objectives.ts, docs/v2/MISSIONS.md
Change: design2/goals.json, src/core2/data/goals.ts, src/core2/objectives.ts, test/core2/objectives.test.ts
Do:     1. Write the test "optional: twenty kinds each pass and fail" in test/core2/objectives.test.ts. 2. Kinds with style: no_alarm, unseen, silent_zone, khukri_kills, take_alive, no_kills (stealth); under_time (speed); no_medical, never_hit_by, health_floor, unhurt, not_downed, object_health (care). 3. Also find_item (explore); trap_kills (trap); destroy_count, cover_kills, finish_with, count_in_event, never_event (guns). 4. Coins: explore and care 60, speed 80, stealth, trap and guns 100. Type in data/goals.ts; test equals goals.json. 5. For each kind build one world that earns it and one that does not.
Check:  npm run test:one -- "optional: twenty kinds each pass and fail"
Expect: 1 pass, 0 fail
If stuck: Add missing facts as counters in World2.

### S063.11  Track the three optional goals live   [STD] [T1]
Goal:   Each of a mission's three optional goals is alive, done or failed at every tick, and changes emit an event once.
Read:   src/core2/objectives.ts, src/core2/types.ts, design2/goals.json
Change: src/core2/objectives.ts, src/core2/types.ts, test/core2/objectives.test.ts
Do:     1. Write the test "optional: three goals track alive done and failed" in test/core2/objectives.test.ts. 2. Script one run: an alarm fails no_alarm at once; six khukri kills finish khukri_kills; under_time resolves at mission end. 3. Keep the facts they need (hits taken, medical used, alarms, kill weapons) as counters in World2. 4. Emit optional events done and failed.
Check:  npm run test:one -- "optional: three goals track alive done and failed"
Expect: 1 pass, 0 fail
If stuck: A failed goal never comes back in the same attempt.
Criteria: G2.2

### S063.12  Pay each optional goal its own reward   [STD] [T5]
Goal:   Winning a mission pays the coins of each done optional goal, once per mission per save, shown line by line on the result.
Read:   src/core2/data/goals.ts, src/app2/result2.ts, src/app/save.ts, src/web/play2.ts
Change: src/app2/result2.ts, src/app/save.ts, src/web/play2.ts, test/app2/brief2.test.ts
Do:     1. Write the test "optional: each done goal pays once": two done gives two lines and their sum; winning again shows already paid, 0; loss pays 0. 2. Put payGoals(save, result) in result2.ts using addCoins; store paid goal ids in the save, default empty. 3. In src/web/play2.ts call payGoals when the result opens and write the save. Add options storage and world to openPlay2. 4. Register watch-scenario chowki7_paid: a prepared won world, two goals done, memory storage; corner prints coins read back from storage. 5. Run the test.
Check:  WATCH: npm run watch -- chowki7_paid 8 --size 1280x720; the result shows two coin lines and their sum, and the corner saved-coin number is higher by exactly that sum
Expect: coins shown and saved
If stuck: Old save tests must still pass after the migration: npm run test:app.
Criteria: G2.3

### S063.13  Give all twenty operations their goals   [STD] [T1]
Goal:   All twenty operations have 3 to 6 designed steps and three optional goals of at least two styles, one not guns, in data/goals.ts.
Read:   design2/missions.json, design2/goals.json, src/core2/objectives.ts, docs/v2/DECISIONS2.md
Change: design2/goals.json, src/core2/data/goals.ts, test/core2/objectives.test.ts
Do:     1. Write the test "optional: all 20 operations have three goals in two styles" in test/core2/objectives.test.ts. 2. data/goals.ts exports OPTIONAL: record 1 to 20 of three entries in the order of design2/missions.json sentences; goals.json holds the same. 3. Map each sentence to a kind with numbers, for example Finish in under 12 minutes to under_time 720. 4. Assert 20 rows, 3 each, two styles each, and 3 to 6 steps in missions.json; note loose mappings in docs/v2/DECISIONS2.md.
Check:  npm run test:one -- "optional: all 20 operations have three goals in two styles"
Expect: 1 pass, 0 fail
If stuck: Do not edit missions.json sentences; only goals.json maps them.
Criteria: G2.1, G2.4

### S063.14  Save a checkpoint at each step   [MAX] [T1]
Goal:   takeCheckpoint turns the step-start copy into plain JSON, and restoreCheckpoint rebuilds a world with the same fingerprint2.
Read:   src/core2/objectives.ts, src/core2/world.ts, src/core2/fingerprint.ts
Change: src/core2/checkpoint.ts, test/core2/checkpoint.test.ts
Do:     1. Write the test "checkpoint: restore equals the step start" in test/core2/checkpoint.test.ts. 2. Phase 21 stores a World2 copy at each step start. Checkpoint {version 1, scenarioId, difficulty, stepId, world: string}. 3. takeCheckpoint(world) serialises that copy; restoreCheckpoint(cp) parses it, status playing. 4. Assert equal fingerprint2 and equal next 300 ticks, after two different chowki7 steps.
Check:  npm run test:one -- "checkpoint: restore equals the step start"
Expect: 1 pass, 0 fail
If stuck: World2 must stay plain data: any Set, Map or function breaks this; replace it.
Criteria: G9.1

### S063.15  Keep the gear held at the checkpoint   [STD] [T1]
Goal:   A restored checkpoint returns the soldier with the same weapons, rounds, armour, medicine and health he had when the step completed.
Read:   src/core2/checkpoint.ts, src/core2/objectives.ts, src/core2/inventory.ts
Change: src/core2/checkpoint.ts, test/core2/checkpoint.test.ts
Do:     1. Write the test "checkpoint: resume has the gear held then" in test/core2/checkpoint.test.ts. 2. Loot, finish a step, fire 20 rounds, restore. 3. Assert slots, magazines, reserve, armour durability, items and health equal the values at completion. 4. Fix takeCheckpoint or restoreCheckpoint if any differ.
Check:  npm run test:one -- "checkpoint: resume has the gear held then"
Expect: 1 pass, 0 fail
If stuck: Gear comes from the replay itself; do not store a second copy.
Criteria: B10.3

### S063.16  Resume after leaving the game   [MAX] [T5]
Goal:   A stored checkpoint survives closing the game, and starting that operation again offers to continue from it.
Read:   src/core2/checkpoint.ts, src/platform/storage.ts, src/web/play2.ts, src/app2/death.ts
Change: src/core2/checkpoint.ts, src/web/play2.ts, src/app2/death.ts, test/core2/checkpoint.test.ts
Do:     1. Write the test "checkpoint: leaving and returning resumes": save to memory storage; a new startChoice(storage, scenarioId, difficulty) returns continue with the same step and fingerprint. 2. Store one per operation under key sherdil.cp2; corrupt or other-version text makes startChoice return fresh. 3. play2 start calls startChoice and shows Continue and Start again; death.ts retry uses it after a reload. 4. Add openPlay2 option taps [{second, x, y, toX, toY}], fed through the same handler as a finger; toX makes a drag. 5. Register watch-scenario resume_chowki7: storage holds a step-three checkpoint; tap Continue at second 3. Run the test.
Check:  WATCH: npm run watch -- resume_chowki7 8 --size 1280x720; Continue and Start again buttons show first; after the second 3 tap play runs showing the step three words, not step one
Expect: offer, then step three
If stuck: Use safeStorage so a blocked store never crashes the mission.
Criteria: G9.2

### S063.17  Turn checkpoints off on Sherdil   [STD] [T1]
Goal:   On Sherdil difficulty no checkpoint is written or offered, and death restarts the operation from step one.
Read:   src/core2/checkpoint.ts, design2/difficulty.json
Change: src/core2/checkpoint.ts, test/core2/checkpoint.test.ts
Do:     1. Write the test "checkpoint: none on the sherdil level": on sherdil startChoice returns fresh even with a stored checkpoint. 2. Complete a step on sherdil: storage stays empty; on jawan it has one and startChoice offers continue. 3. Decide from the difficulty id in one function in checkpoint.ts.
Check:  npm run test:one -- "checkpoint: none on the sherdil level"
Expect: 1 pass, 0 fail
If stuck: Changing difficulty discards a stored checkpoint of that operation.

### S063.18  Replay from the start for a better grade   [STD] [T5]
Goal:   Choosing start again clears the operation's checkpoint and builds it fresh from step one with a new attempt seed.
Read:   src/core2/checkpoint.ts, src/app/seed.ts, src/web/play2.ts
Change: src/core2/checkpoint.ts, src/web/play2.ts, test/core2/checkpoint.test.ts
Do:     1. Write the test "checkpoint: start again clears it and begins step one": stored value gone, first step current, seed differs. 2. startAgain(storage, scenarioId) in checkpoint.ts uses startSeed; winning also clears the checkpoint. 3. Wire the Start again button of src/web/play2.ts to startAgain. 4. Register watch-scenario resume_again: stored step-three checkpoint, tap Start again at second 3. Run the test.
Check:  WATCH: npm run watch -- resume_again 8 --size 1280x720; two start buttons show first; after the tap play runs showing the step one words and a full health bar
Expect: step one again
If stuck: Key items stay fixed across attempts; only side loot and patrol timing change.
Criteria: G9.4

### S063.19  Keep the HUD on the live step   [STD] [T5]
Goal:   After a branch the HUD shows the new step's text, metres to its marker, its counter, and an edge arrow while the marker is off screen.
Read:   src/core2/objectives.ts, src/app2/look.ts, src/app2/hud2.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: live step text metres counter and arrow": branched step's textKey, distance to 1 m, destroy 2/3, one edge arrow only when marker fails onScreen. 2. Extend the phase 21 objective element in src/app2/hud2.ts; add no second one. 3. Draw counter and arrow in src/render/hud2.ts. 4. Register see-scene hud_step through openPlay2: a destroy step, two of three done, marker behind the camera. Run the test.
Check:  SEE: npm run see -- hud_step; step words, distance in metres and 2/3 are readable, and one arrow sits at the screen edge
Expect: words, metres, counter, arrow
If stuck: Phase 21 draws the line already; only branch, counter and arrow are new.
Criteria: G1.2

### S063.20  Build the brief screen layout   [STD] [T1]
Goal:   The brief lists the steps, three optional goals with rewards, fail conditions and start kit in landscape and square without overlap.
Read:   src/core2/objectives.ts, src/core2/data/goals.ts, src/app2/layout.ts, src/app/fitText.ts
Change: src/app2/brief2.ts, test/app2/brief2.test.ts
Do:     1. Write the test "brief: shows steps goals fail lines and kit" in test/app2/brief2.test.ts. 2. Pure briefView(chain, goals, kit, layout) returns text boxes and a start button; assert every part present, inside the screen, none overlapping. 3. Also a continue button when a checkpoint exists. 4. Old missions keep the old brief.
Check:  npm run test:one -- "brief: shows steps goals fail lines and kit"
Expect: 1 pass, 0 fail
If stuck: Long Hindi lines wrap; use the fitText helper in src/app/fitText.ts.
Criteria: G1.4, G2.2

### S063.21  Write goal words in three languages   [STD] [T1]
Goal:   Every step kind, optional goal kind, fail condition and warning has a Hinglish, Hindi and English string that fits its box.
Read:   src/core/data/strings.ts, src/core2/data/goals.ts, src/app2/brief2.ts
Change: test/app2/brief2.test.ts, src/app2/brief2.ts
Do:     1. Write the test "brief: every goal word exists in three languages" in test/app2/brief2.test.ts. 2. Loop over all step, goal, fail and warning kinds and all three languages; assert non-empty and placeholders match. 3. Add the strings to src/core/data/strings.ts. 4. Run npm run validate.
Check:  npm run test:one -- "brief: every goal word exists in three languages"
Expect: 1 pass, 0 fail
If stuck: No real place, unit or faith names.

### S063.22  Draw the brief and open it   [MAX] [T5]
Goal:   Pressing Mission opens the new brief for Chowki 7, and it reads clearly on a landscape phone.
Read:   src/app2/brief2.ts, src/web/play2.ts, src/app/fitText.ts, src/render/paint.ts
Change: src/app2/brief2.ts, src/web/play2.ts
Do:     1. Add a draw function in src/app2/brief2.ts using the paint helpers of src/render/paint.ts. 2. Open it from the Mission route; Start and Continue begin the scenario. 3. Register see-scene and watch-scenario brief_chowki7 in src/web/scenes.ts, opening on the home screen. 4. In the scene, tap Mission at second 2 and Start at second 6 through openPlay2 option taps.
Check:  WATCH: npm run watch -- brief_chowki7 9 --size 1280x720; home shows first; after the tap the brief has five numbered steps, three goals with coins, fail lines, kit and Start, unclipped; the second tap starts play
Expect: all parts readable
If stuck: If it does not fit at 720 units, two columns, not smaller than 24 units text.
Criteria: G2.2

### S063.23  Show goals and warnings during play   [MAX] [T5]
Goal:   During the mission a fail warning flashes under the step text, and the pause view lists the three goals with their live state.
Read:   src/app2/hud2.ts, src/core2/objectives.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, src/web/play2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: fail warning and goal states appear": a warn event shows its line 3 s; pause rows show alive, done tick or failed cross. 2. Draw both, states by shape and colour; play2 passes warn events and goal states to the HUD. 3. Register see-scene chowki7_warn through openPlay2, hut at 30 percent. 4. Register see-scene chowki7_pause: one goal done, one failed; tap pause through option taps. Run the test.
Check:  SEE: npm run see -- chowki7_warn && npm run see -- chowki7_pause; first: a signal hut warning under the step text, soldier uncovered; second: three goal rows with a tick, a cross and a plain one
Expect: warning readable and clear
If stuck: The warning never covers the reticle.
Criteria: G1.4, G2.2

### S063.24  Print step and goal results in play2   [STD] [T1]
Goal:   The play2 result line for a mission shows steps done, each optional goal's state and checkpoints recorded.
Read:   tools/play2.ts, src/core2/objectives.ts, src/core2/checkpoint.ts
Change: tools/play2.ts, test/core2/objectives.test.ts
Do:     1. Write the test "chain: play2 line reports steps goals and checkpoints": run chowki7 seed 3, format its final world; steps, goal states and saves equal that world's. 2. In the same test assert a made world gives steps=5/5 goals=done,failed,done saves=4. 3. Export the pure formatter from tools/play2.ts and append its fields to the mission result line. 4. Run npm run play2 -- chowki7 3 and copy the line to evidence.md.
Check:  npm run test:one -- "chain: play2 line reports steps goals and checkpoints"
Expect: 1 pass, 0 fail
If stuck: The last step needs no checkpoint: four saves for five steps.
Criteria: G1.1

### S063.25  Phase gate: Maqsad ka dhaancha   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S063/spec.md, specs/S063/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S063/tasks.md, docs/v2/SCORE.md, specs/S063/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
