# S012 Dincharya aur haalat: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S012.01 [STD] [T1] Give every enemy a state
- [ ] S012.02 [STD] [T1] Awareness moves him through the states
- [ ] S012.03 [STD] [T1] One think step with hooks and tells
- [ ] S012.04 [STD] [T1] Suspicion ends after a look
- [ ] S012.05 [STD] [T1] Losing sight in a fight
- [ ] S012.06 [STD] [T1] Search ends and he stays wary
- [ ] S012.07 [STD] [T1] Write the state table
- [ ] S012.08 [STD] [T1] Describe routines as scenario data
- [ ] S012.09 [STD] [T1] Walk a foe to a point
- [ ] S012.10 [STD] [T1] Sentries patrol their beat
- [ ] S012.11 [STD] [T1] Posts and warming fires
- [ ] S012.12 [STD] [T1] Sleepers see nothing and wake to noise
- [ ] S012.13 [STD] [T1] Talking pairs and working men
- [ ] S012.14 [STD] [T1] A camp that lives
- [ ] S012.15 [STD] [T1] A suspicious man goes to look
- [ ] S012.16 [STD] [T1] Choose where to search
- [ ] S012.17 [STD] [T1] Search with the weapon up
- [ ] S012.18 [STD] [T1] Searchers go in pairs
- [ ] S012.19 [STD] [T1] Come back changed
- [ ] S012.20 [STD] [T1] Make the search readable
- [ ] S012.21 [MAX] [T4] Arena for the search
- [ ] S012.22 [MAX] [T5] Watch the camp at routine
- [ ] S012.23 [MAX] [T5] Watch a thrown stone
- [ ] S012.24 [STD] [T1] Put states and routines into replays
- [ ] S012.25 [STD] [T2] Phase gate: Dincharya aur haalat

### S012.01  Give every enemy a state   [STD] [T1]
Goal:   Every living foe has exactly one state from a typed union and starts in routine.
Read:   docs/v2/SENSES.md, src/core2/types.ts
Change: src/core2/types.ts, src/core2/ai/states.ts, src/core2/world.ts, test/core2/states.test.ts
Do:     1. Write the test "states: every foe starts in routine": build a world with three foes; each has state kind routine. 2. State union: routine, suspicious {spot, until}, alert {lastKnown, points, until}, combat {lastKnown}, lost {lastKnown, since}. 3. createWorld2 sets routine on each foe. No classes; export assertNever-safe switches.
Check:  npm run test:one -- "states: every foe starts in routine"
Expect: 1 pass, 0 fail
If stuck: Phase 16 adds fleeing and surrendered; do not add them now.

### S012.02  Awareness moves him through the states   [STD] [T1]
Goal:   Awareness 35 makes a foe suspicious, 70 alert and 100 puts him in combat.
Read:   src/core2/ai/states.ts, src/core2/ai/senses.ts, src/core2/types.ts
Change: src/core2/ai/states.ts, test/core2/states.test.ts
Do:     1. Write the test "states: thresholds move him up" with these cases. 2. Cases: 34 stays routine; 35 with heard (5,5) gives suspicious spot (5,5), without heard the spot is lastSeen; 70 alert; 100 combat with lastKnown = lastSeen. 3. Write nextState(foe, tick, rng) as a pure function returning the new state and events, checked from the highest threshold down. 4. The newer of heard and lastSeen is the spot.
Check:  npm run test:one -- "states: thresholds move him up"
Expect: 1 pass, 0 fail
If stuck: A noise alone never gives 100, so it never gives combat.

### S012.03  One think step with hooks and tells   [STD] [T1]
Goal:   The step runs each foe's states, and a kind can take the tick, scale notice time or warn before acting.
Read:   src/core2/step.ts, src/core2/ai/states.ts, src/core2/ai/senses.ts
Change: src/core2/ai/states.ts, src/core2/ai/senses.ts, src/core2/step.ts, test/core2/states.test.ts
Do:     1. Write the test "states: kind hooks and warned acts work" with these cases. 2. Cases: in step2: aware 70 turns alert; a think returning own keeps routine; factor 1.5 makes 1.2 s 1.8; startTell 0.5 gives tell, then act at tick 15, 3. Cases: none if dead. 4. In states.ts export KIND_HOOKS, a Partial record by FoeKind of {noticeFactor?, think?(world, foe, dt): "own" or "shared"}, starting empty. 5. Add thinkStep(world, dt): living foes, hook first, else nextState; call it in the ai system of step2. noticeTime multiplies by noticeFactor. 6. Add startTell(world, foe, act, seconds); thinkStep releases it. Events {type:"tell", id, act, pos, lead} and {type:"act", id, act} go in types.ts.
Check:  npm run test:one -- "states: kind hooks and warned acts work"
Expect: 1 pass, 0 fail
If stuck: foe.pending is {act, left} or null; death clears it. Later behaviour is one branch per state in thinkStep.

### S012.04  Suspicion ends after a look   [STD] [T1]
Goal:   A suspicious foe within 1.5 m of the spot returns to routine 8 to 12 seconds later.
Read:   src/core2/ai/states.ts, docs/v2/SENSES.md, src/core/rng.ts
Change: src/core2/ai/states.ts, test/core2/states.test.ts, src/core2/data/senses.ts
Do:     1. Write the test "states: suspicion ends after the look": foe placed 1 m from the spot: still suspicious at 7.9 s, routine by 12.1 s; same seed same duration. 2. When within 1.5 m of the spot set until = tick + a seeded 8 to 12 s from the passed rng. 3. A new noise moves the spot and clears until. 4. Put 8 and 12 s and 1.5 m in STATES in data/senses.ts.
Check:  npm run test:one -- "states: suspicion ends after the look"
Expect: 1 pass, 0 fail
If stuck: Walking there comes later in this phase; the test places him. Never use Math.random.

### S012.05  Losing sight in a fight   [STD] [T1]
Goal:   A fighting foe who loses sight attacks the last-known point, then goes on alert to search it.
Read:   src/core2/ai/states.ts, src/core2/types.ts, src/core2/data/senses.ts
Change: src/core2/ai/states.ts, src/core2/data/senses.ts, test/core2/states.test.ts
Do:     1. Write the test "states: a lost foe keeps the old position": out of view 1 s: lost with lastKnown unchanged though soldier moved; seen again: combat; 6 s unseen: alert. 2. combat becomes lost after 1 s unseen. 3. lost returns to combat on canSee, and becomes alert after 6 s. 4. Only sight updates lastKnown.
Check:  npm run test:one -- "states: a lost foe keeps the old position"
Expect: 1 pass, 0 fail
If stuck: 6 s is our choice; it goes in src/core2/data/senses.ts.

### S012.06  Search ends and he stays wary   [STD] [T1]
Goal:   After 30 to 45 seconds without contact an alert foe returns to routine with a raised base awareness.
Read:   src/core2/ai/states.ts, docs/v2/SENSES.md, src/core2/types.ts, src/core2/data/senses.ts
Change: src/core2/ai/states.ts, src/core2/types.ts, src/core2/data/senses.ts, test/core2/states.test.ts
Do:     1. Write the test "states: search ends wary after thirty to forty five seconds" with these cases. 2. Cases: alert with no contact: still alert at 29 s, routine by 45.1 s, base 20; a second time base stays 30 at most. 3. Set until = tick + seeded 30 to 45 s on entering alert. 4. On expiry: routine, base = min(30, base + 20), count searched up by 1. 5. A sight or noise restarts the timer.
Check:  npm run test:one -- "states: search ends wary after thirty to forty five seconds"
Expect: 1 pass, 0 fail
If stuck: base and the decay floor come from phase 11.
Criteria: C10.3

### S012.07  Write the state table   [STD] [T1]
Goal:   The transition table in docs/v2/AI.md matches the code row for row.
Read:   src/core2/ai/states.ts, docs/v2/SENSES.md
Change: docs/v2/AI.md, src/core2/ai/states.ts, test/core2/states.test.ts
Do:     1. Write the test "states: the doc table matches the code": parse the table in docs/v2/AI.md (from, when, to) and compare with the exported TRANSITIONS list; same rows, same order. 2. Export TRANSITIONS as readonly {from, when, to} rows from states.ts. 3. Write docs/v2/AI.md: the table, and one plain line per state saying what the player sees. 4. Rows: routine-35, routine-70, any-100, suspicious-timeout, combat-unseen, lost-seen, lost-6s, alert-timeout.
Check:  npm run test:one -- "states: the doc table matches the code"
Expect: 1 pass, 0 fail
If stuck: List any-state rows once per from-state if that is simpler to compare.

### S012.08  Describe routines as scenario data   [STD] [T1]
Goal:   A placed foe carries one routine tied to named places, and a missing place is reported.
Read:   src/core2/scenario.ts, src/core2/types.ts
Change: src/core2/scenario.ts, src/core2/types.ts, test/core2/states.test.ts
Do:     1. Write the test "states: a routine must name real places": a patrol of two places has no problem; one naming a missing place yields a problem with foe id and place. 2. Add places {id, pos} to Scenario2; checkScenario returns the new problems. 3. Widen the phase 2 routine union on key k: stand, patrol {points, pause?}, post {place, facing}, fire, sleep, work {place}, chat {place, with}.
Check:  npm run test:one -- "states: a routine must name real places"
Expect: 1 pass, 0 fail
If stuck: Existing scenarios with stand and patrol must still load unchanged.
Criteria: F9.2

### S012.09  Walk a foe to a point   [STD] [T1]
Goal:   A foe walks to a point, slides past a crate, faces where he goes and reports being stuck.
Read:   src/core2/move.ts, src/core2/cover.ts, src/core2/ai/states.ts
Change: src/core2/ai/routine.ts, src/core2/move.ts, test/core2/states.test.ts
Do:     1. Write the test "states: a foe walks past a crate to a point": clear 10 m at 2 m/s takes 5 s within 0.1; facing matches motion. 2. Cases: a 1 m crate set 0.4 m off the line: he ends within 0.3 m of the point; square behind a 6 m wall: returns stuck. 3. Add walkTo(world, foe, point, speed, dt) returning walking, arrived (within 0.3 m) or stuck (under 0.2 m progress in 3 s). 4. Use the collision function of move.ts; export it if it is not exported.
Check:  npm run test:one -- "states: a foe walks past a crate to a point"
Expect: 1 pass, 0 fail
If stuck: No path finding here; phase 13 adds it. Never report arrived unless within 0.3 m.

### S012.10  Sentries patrol their beat   [STD] [T1]
Goal:   A patrolling foe walks his places in order, pauses at each and looks around.
Read:   src/core2/ai/routine.ts, src/core2/scenario.ts
Change: src/core2/ai/routine.ts, test/core2/states.test.ts
Do:     1. Write the test "states: a patrol walks its places in order" with these cases. 2. Cases: places A, B, C, pause 3 s: visits A B C A in order, stands 3 s at each, speed 1.4 m/s. 3. Add routineStep(world, foe, dt) switching on the routine kind. 4. patrol: walkTo next point at 1.4 m/s, pause, turn 45 degrees each way, continue.
Check:  npm run test:one -- "states: a patrol walks its places in order"
Expect: 1 pass, 0 fail
If stuck: Keep the index and pause timer on the routine state of the foe.
Criteria: F8.4, F9.2

### S012.11  Posts and warming fires   [STD] [T1]
Goal:   A post sentry watches his arc and a man at a fire sits facing it, warming his hands.
Read:   src/core2/ai/routine.ts, src/core2/scenario.ts
Change: src/core2/ai/routine.ts, src/core2/types.ts, test/core2/states.test.ts
Do:     1. Write the test "states: post looks around and fire sits facing": post facing east sweeps between -45 and +45 degrees; fire foe within 1.5 m of the fire, facing fire, pose warm. 2. Add a pose field to Foe: stand, walk, sit, warm, lie, talk, work. 3. post sweeps with a 6 s period. fire walks within 1.2 m, pose warm, faces the fire.
Check:  npm run test:one -- "states: post looks around and fire sits facing"
Expect: 1 pass, 0 fail
If stuck: Pose is data for the renderer; rules read it only for sleep.
Criteria: F8.4, F9.2

### S012.12  Sleepers see nothing and wake to noise   [STD] [T1]
Goal:   A sleeping foe sees nothing, hears at half radius, and stands up when a noise reaches him.
Read:   src/core2/ai/routine.ts, src/core2/ai/senses.ts, src/core2/noise.ts
Change: src/core2/ai/routine.ts, src/core2/ai/senses.ts, test/core2/states.test.ts
Do:     1. Write the test "states: a sleeper wakes only to near noise" with these cases. 2. Cases: soldier 5 m in front: awareness stays 0; step noise radius 6 at 4 m: nothing; at 2.5 m: awake, suspicious. 3. sleep gives pose lie. 4. In noticeTime return Infinity for pose lie; in hearStep halve the radius. 5. On hearing, pose stand after 1.5 s before he walks.
Check:  npm run test:one -- "states: a sleeper wakes only to near noise"
Expect: 1 pass, 0 fail
If stuck: Half radius and 1.5 s are our choices.
Criteria: F8.4

### S012.13  Talking pairs and working men   [STD] [T1]
Goal:   Two chatting foes face each other and chatter, and a working foe faces his place.
Read:   src/core2/ai/routine.ts, src/core2/types.ts
Change: src/core2/ai/routine.ts, src/core2/types.ts, test/core2/states.test.ts
Do:     1. Write the test "states: a pair faces each other and talks" with these cases. 2. Cases: pair at one place stand 1.5 m apart, facing within 10 degrees of each other, a chatter event every 6 to 10 s. 3. chat: stand 0.75 m each side of the place, pose talk; emit chatter events with a seeded gap. 4. work: stand at the place facing it, pose work. 5. A partner dead or gone turns chat into post. 6. Also assert a working foe faces his place within 10 degrees, and a chat man whose partner died takes a post.
Check:  npm run test:one -- "states: a pair faces each other and talks"
Expect: 1 pass, 0 fail
If stuck: chatter carries only ids; lines come in phase 46.
Criteria: F8.4

### S012.14  A camp that lives   [STD] [T1]
Goal:   Stepping a camp scenario for two minutes shows patrol, fire, sleep, chat and work at their places.
Read:   src/core2/ai/routine.ts, src/core2/scenario.ts, src/core2/ai/states.ts
Change: src/core2/scenarios/camp.ts, src/core2/ai/states.ts, test/core2/states.test.ts
Do:     1. Write the test "states: the camp keeps its routines for two minutes": run step2 3600 times with a hidden soldier. See it fail before the last step here. 2. Assert the patrol man reaches each end of his beat at least twice, and pose is warm (fire), lie (sleep), talk (both chat men), work (work). 3. Also assert every man but the patrol ends within 2 m of his place. 4. Create src/core2/scenarios/camp.ts: 40 x 40 m, one fire, two beds, a 20 m beat, a bench, six foes; fire, chat and work men start 4 m off their places. Register it in scenarios/index.ts. 5. In thinkStep of states.ts call routineStep for foes in routine.
Check:  npm run test:one -- "states: the camp keeps its routines for two minutes"
Expect: 1 pass, 0 fail
If stuck: chat takes two men, so six foes cover patrol, fire, sleep, chat and work.
Criteria: F8.4, F9.2

### S012.15  A suspicious man goes to look   [STD] [T1]
Goal:   A suspicious foe walks to the spot, looks both ways, and returns to his routine.
Read:   src/core2/ai/routine.ts, src/core2/ai/states.ts
Change: src/core2/ai/routine.ts, src/core2/ai/states.ts, test/core2/states.test.ts
Do:     1. Write the test "states: he walks to the noise and comes back" with these cases. 2. Cases: noise 10 m away: within 1.5 m of it in under 9 s, facing sweeps, routine again, back within 1 m of post in 30 s. 3. In routineStep a post or stand man farther than 0.5 m from his place walks back with walkTo (a stand man keeps his start point as home). 4. routineStep then walks him back to his place by itself.
Check:  npm run test:one -- "states: he walks to the noise and comes back"
Expect: 1 pass, 0 fail
If stuck: Arrival starts the 8 to 12 s look, not the noise.

### S012.16  Choose where to search   [STD] [T1]
Goal:   Search points start at the last-known position and spread outward to nearby cover.
Read:   src/core2/ai/states.ts, src/core2/cover.ts, src/core2/types.ts
Change: src/core2/ai/states.ts, test/core2/states.test.ts
Do:     1. Write the test "states: search points spread from the last place" with these cases. 2. Cases: first point is lastKnown; next are spots behind cover within 20 m, nearest first; with five cover pieces near, 3 to 6 points; none inside cover. 3. Add searchPoints(world, lastKnown): the point, then for each cover within 20 m the side away from the foe. 4. Sort by distance from lastKnown; keep at most 6.
Check:  npm run test:one -- "states: search points spread from the last place"
Expect: 1 pass, 0 fail
If stuck: It takes no soldier position at all. There are no bushes yet; phase 43 adds hiding plants.
Criteria: C10.2

### S012.17  Search with the weapon up   [STD] [T1]
Goal:   An alert foe walks the search points with weapon raised, looking behind each.
Read:   src/core2/ai/routine.ts, src/core2/ai/states.ts
Change: src/core2/ai/routine.ts, src/core2/ai/states.ts, test/core2/states.test.ts
Do:     1. Write the test "states: an alert foe checks each point": alert with 4 points: visits them in order, pose aim, speed 1.8 m/s, glances 1.5 s at each. 2. Add pose aim. 3. alertStep: walk points, at each turn to the cover for 1.5 s; after the last, circle back to lastKnown. 4. Call alertStep from thinkStep for alert foes.
Check:  npm run test:one -- "states: an alert foe checks each point"
Expect: 1 pass, 0 fail
If stuck: The 30 to 45 s timer in states ends the search, not the list.
Criteria: C10.2, C10.4

### S012.18  Searchers go in pairs   [STD] [T1]
Goal:   Two alerted foes within 20 m share one search, one leading and one covering three metres behind.
Read:   src/core2/ai/routine.ts, src/core2/ai/states.ts, src/core2/types.ts
Change: src/core2/ai/routine.ts, src/core2/ai/states.ts, src/core2/types.ts, test/core2/states.test.ts
Do:     1. Write the test "states: two searchers move as a pair" with these cases. 2. Cases: two alert foes 8 m apart: after 4 s the second stays 2 to 5 m behind, facing 90 degrees or more away. 3. alert gets partner (id or null) and role lead or cover. 4. Pair the nearest unpaired alert foe within 20 m. 5. Cover follows 3 m behind and faces away from the leader's direction; a dead partner frees him.
Check:  npm run test:one -- "states: two searchers move as a pair"
Expect: 1 pass, 0 fail
If stuck: Alone, a foe searches by himself.
Criteria: C10.2

### S012.19  Come back changed   [STD] [T1]
Goal:   After a search the foe patrols past the last-known position and notices the soldier sooner.
Read:   src/core2/ai/routine.ts, src/core2/ai/states.ts, src/core2/scenario.ts
Change: src/core2/ai/routine.ts, src/core2/ai/states.ts, test/core2/states.test.ts
Do:     1. Write the test "states: a searched man changes his routine" with these cases. 2. Cases: post sentry after one search: patrol of post and searched spot; base 20; sleeper and fire men no longer sleep or sit. 3. On alert expiry replace the routine: post, fire, sleep, work, chat become patrol between old place and lastKnown. 4. A patrol gains lastKnown as one more waypoint. 5. Also assert a man with base 20 reaches 100 in fewer ticks than a fresh one at the same spot.
Check:  npm run test:one -- "states: a searched man changes his routine"
Expect: 1 pass, 0 fail
If stuck: Add the point as a place on the foe, not in the shared scenario.
Criteria: C10.3

### S012.20  Make the search readable   [STD] [T1]
Goal:   A search emits torch, start call, pointing and end call events.
Read:   src/core2/ai/states.ts, src/core2/ai/routine.ts, src/core2/types.ts
Change: src/core2/types.ts, src/core2/ai/states.ts, src/core2/ai/routine.ts, test/core2/states.test.ts
Do:     1. Write the test "states: a search shows torch call and point" with these cases. 2. Cases: at night: torch on for each searcher, one call searching, leader points at lastKnown 1 s, one call clear; by day no torch. 3. Add events torch {id, on}, call {id, line searching or clear}, point {id, x, y}. 4. Emit them on entering and leaving alert; pose point for 1 s before walking.
Check:  npm run test:one -- "states: a search shows torch call and point"
Expect: 1 pass, 0 fail
If stuck: One call per pair, not one per man.
Criteria: C10.4

### S012.21  Arena for the search   [MAX] [T4]
Goal:   An arena measures how long searches last and where they look, over 50 seeds.
Read:   tools/arena.ts, src/core2/ai/states.ts, src/core2/ai/routine.ts
Change: tools/arenas/search.ts, tools/arena.ts
Do:     1. Arena "search": two sentries, five cover pieces; show the soldier, then hide him far behind a wall. 2. Over 50 seeds print search seconds, points visited, final base. 3. Fail unless every search lasts 30 to 45 s, visits at least 3 points and base is 20. 4. Fail if any visit is within 3 m of the hidden soldier. 5. End with "arena search: OK checked N", N counting searches; print FAIL if N is under 50.
Check:  npm run arena -- search
Expect: arena search: OK checked 50 or more
If stuck: If searchers walk into him, searchPoints or walkTo is reading the soldier.
Criteria: C10.2, C10.3

### S012.22  Watch the camp at routine   [MAX] [T5]
Goal:   A twelve-frame sheet shows men patrolling, warming hands, sleeping, chatting and working.
Read:   tools/arena-draw.ts, tools/arena.ts, src/core2/scenarios/camp.ts
Change: tools/arena-draw.ts, tools/arenas/camp.ts, tools/arena.ts
Do:     1. Add drawSheet: 12 frames on one png, evenly spaced in time, ids beside dots, each labelled with seconds. 2. Draw pose and state as a letter and colour beside each foe. 3. Arena "camp" with --sheet writes out/arena/camp.png over 40 s.
Check:  WATCH: node tools/arena.ts camp --sheet; the patroller moves along his beat, one man sits at the fire, one lies, two face each other, one stays at the bench.
Expect: sheet showing five routines
If stuck: Use frames large enough to read the letters.
Criteria: F8.4

### S012.23  Watch a thrown stone   [MAX] [T5]
Goal:   A twelve-frame sheet shows a stone noise, the look, the walk and the return.
Read:   tools/arena-draw.ts, src/core2/noise.ts, src/core2/scenarios/camp.ts
Change: tools/arenas/stone.ts, tools/arena.ts, tools/arena-draw.ts
Do:     1. Arena "stone": at 2 s add a 12 m noise 10 m from the patroller; run 20 s. 2. Draw the noise ring, the spot, the foe's path. 3. Print state changes with their second; fail unless suspicious, then routine, in that order.
Check:  WATCH: node tools/arena.ts stone --sheet; a ring appears, one man turns and walks to it, looks around there, then walks back to his beat.
Expect: ring, walk, look, return
If stuck: The real stone throw comes in phase 38; the arena places the noise itself.
Criteria: C10.4

### S012.24  Put states and routines into replays   [STD] [T1]
Goal:   Changing state kind, pose or facing of a foe changes the world fingerprint, so replays notice it.
Read:   src/core2/fingerprint.ts, test/core2/fingerprint.test.ts
Change: src/core2/fingerprint.ts, test/core2/fingerprint.test.ts, test/golden2.json
Do:     1. Write the test "fingerprint: state pose and facing count": two equal worlds differ only in state kind, pose or facing of a foe, one field at a time; each gives another fingerprint. 2. Add those fields to src/core2/fingerprint.ts, iterating in id order, numbers rounded to 0.01. 3. Run npm run golden2, note which runs moved and why, then rewrite test/golden2.json with UPDATE_GOLDEN=1. 4. Run npm run golden2 twice without the variable.
Check:  npm run test:one -- "fingerprint: state pose and facing count"
Expect: 1 pass, 0 fail
If stuck: Two runs of one seed that differ mean state outside the world. Fix that before recording.

### S012.25  Phase gate: Dincharya aur haalat   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S012/spec.md, specs/S012/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S012/tasks.md, docs/v2/SCORE.md, specs/S012/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
