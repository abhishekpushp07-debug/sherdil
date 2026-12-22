Converged 2026-12-22

# S002 Naye niyam ka dhaancha: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [x] S002.01 [MAX] [T2] Define the core2 types
- [x] S002.02 [STD] [T1] Add core2 numbers and its test script
- [x] S002.03 [STD] [T1] Check scenarios before use
- [x] S002.04 [STD] [T1] Add the range scenario
- [x] S002.05 [STD] [T1] Create a world from a scenario
- [x] S002.06 [MAX] [T1] Fix the order of systems
- [x] S002.07 [STD] [T1] Clear events and end the run
- [x] S002.08 [STD] [T1] Walk the soldier with the stick
- [x] S002.09 [STD] [T1] Ignore a bad stick value
- [x] S002.10 [STD] [T1] Keep the soldier inside the map (repaired)
- [x] S002.11 [STD] [T1] Give new things stable ids (repaired)
- [x] S002.12 [MAX] [T1] Fingerprint a world
- [x] S002.13 [STD] [T1] Record and replay a run
- [x] S002.14 [STD] [T1] Add the do-nothing test player
- [x] S002.15 [STD] [T1] Add a scripted test player
- [x] S002.16 [STD] [T1] Run a scenario to an end
- [x] S002.17 [STD] [T1] Read a seed or a seed range
- [x] S002.18 [STD] [T4] Add the play2 command
- [x] S002.19 [MAX] [T3] Record golden replays for core2
- [x] S002.20 [STD] [T1] Ask for golden2 on core2 changes
- [x] S002.21 [STD] [T1] Build a crowd for timing
- [x] S002.22 [STD] [T4] Hold the step budget
- [x] S002.23 [STD] [T1] Add a seeded random test player
- [x] S002.24 [STD] [T1] Soak the core for an hour
- [x] S002.26 [STD] [T1] Support the single-run command in the phase success criteria
- [x] S002.25 [STD] [T2] Phase gate: Naye niyam ka dhaancha

### S002.01  Define the core2 types   [MAX] [T2]
Goal:   src/core2/types.ts declares World2, Soldier, Foe, Item, Cover, Zone, Input2 and Event2, and a typed literal of each typechecks.
Read:   src/core/types.ts, src/core/geom.ts, docs/v2/FILEPLAN.md, design2/cover.json
Change: src/core2/types.ts, test/core2/types.test.ts
Do:     1. World2: tick, seed, rng (Rng from ../core/rng.ts), size {w,h} in metres, soldier, foes, civilians, items, cover, zones, events, status playing|won|lost. x east, y south. 2. Soldier and Foe: id, pos, facing, stance stand|crouch|prone, hp; Foe also kind, posture open|peek|shield, aiming, surrendered. 3. Cover: id, kind, height low|high|wall, material wood|tin|sandbag|stone|ice|earth|thinwall|steel, hp, shape circle{x,y,r} or box{x,y,w,h}. Zone: shape, surface ground|snow|wood|grass, ground metres. 4. Input2: mx, my, sprint, stance or null, holdFire, tap foe id or null. Event2: a union on "type". Item: id, itemId, pos, count. 5. Add test/core2/types.test.ts with one typed literal of each of the eight types in a test "types: the eight core shapes exist".
Check:  npm run typecheck
Expect: no errors
If stuck: No classes, no any. Declare Vec2 {x,y} here; importing src/core/types.ts breaks core2 purity.

### S002.02  Add core2 numbers and its test script   [STD] [T1]
Goal:   src/core2/data/index.ts holds the 30 Hz step and the soldier numbers, equal to design2/player.json.
Read:   design2/player.json, src/core2/types.ts, package.json, docs/COMMANDS.md
Change: src/core2/data/index.ts, test/core2/data.test.ts, package.json, docs/COMMANDS.md
Do:     1. Write the test "data: soldier numbers match the table": the test reads design2/player.json and compares every number in PLAYER2 with it: hp, speeds, stamina, costs, refill, swap. 2. Export DT2 = 1/30 and PLAYER2 with those, sprint_cost 12, roll_cost 35, refill 14, swap [0.4, 0.9]. 3. Add script "test:core2": node --test "test/core2/**/*.test.ts", and its docs/COMMANDS.md row.
Check:  npm run test:one -- "data: soldier numbers match the table"
Expect: 1 pass, 0 fail
If stuck: src/core2 may not import design2 JSON. Write the numbers in TypeScript; only the test reads the file.

### S002.03  Check scenarios before use   [STD] [T1]
Goal:   checkScenario reports cover, items or foes outside the map, duplicate ids and a soldier inside cover.
Read:   src/core2/types.ts
Change: src/core2/scenario.ts, test/core2/scenario.test.ts
Do:     1. Write the test "scenario: cover outside the map is refused": on a 20x20 map, one fixture each: cover, item and foe outside, duplicate foe id, soldier inside cover; each gives one problem. 2. In src/core2/scenario.ts define Scenario2: id, size, soldier start, cover, items, foes with routine {k:"stand"} or {k:"patrol",points}, objectives {k:"reach",pos,r}[]. 3. Export checkScenario(s): string[] for bounds, duplicate ids and a start inside cover.
Check:  npm run test:one -- "scenario: cover outside the map is refused"
Expect: 1 pass, 0 fail
If stuck: Keep Scenario2 plain data, so a scenario file is one constant.
Note: Circle containment uses squared distance. Map and cover dimensions must be finite and positive, and the soldier must start within the map.

### S002.04  Add the range scenario   [STD] [T1]
Goal:   The register names "range", a valid scenario with three foes at 15, 45 and 90 metres.
Read:   src/core2/scenario.ts, design2/cover.json
Change: src/core2/scenarios/range.ts, src/core2/scenarios/index.ts, test/core2/scenario.test.ts
Do:     1. Write the test "scenario: range is valid": SCENARIOS.range() has no checkScenario problem; foe distances from the start are 15, 45 and 90. 2. range.ts: map 60x120, soldier (30,110), bandookchi foes at (30,95), (30,65), (30,20); bandages at (31,110) and (29,111). 3. Cover: sandbag_wall box x27 y107 w2 h0.6 (low, sandbag, hp 0); hut_wall box x40 y60 w4 h0.3 (wall, thinwall, hp 250). 4. src/core2/scenarios/index.ts is the scenario register: SCENARIOS maps a name to () => Scenario2. Put range there; later pockets add entries.
Check:  npm run test:one -- "scenario: range is valid"
Expect: 1 pass, 0 fail
If stuck: Keep a clear line to all three foes; phase 5 measures hit rates here.

### S002.05  Create a world from a scenario   [STD] [T1]
Goal:   createWorld2 returns a world holding everything in the scenario, shares nothing with it, and gives each foe its table health.
Read:   src/core2/types.ts, src/core2/scenario.ts, src/core/rng.ts, design2/enemies.json
Change: src/core2/world.ts, src/core2/data/index.ts, test/core2/world.test.ts
Do:     1. Write the test "world: createWorld2 places the scenario": range seed 7: tick 0, playing, soldier hp 100, three foes, two cover, two items; editing world foe, cover and patrol leaves the scenario JSON unchanged. 2. src/core2/world.ts deep-copies arrays, shapes and patrol points, and uses rngNew(seed). 3. In data/index.ts add FOE_HP for all 12 kinds: pehredar 80, bandookchi 100, dhaava 90, golabaaz 100, machinegun 130, nishanchi 80. 4. Also dhaalwala 120, radiowala 90, topwala 90, dronewala 80, sardar 110, bhaari 420. Assert all 12 against design2/enemies.json.
Check:  npm run test:one -- "world: createWorld2 places the scenario"
Expect: 1 pass, 0 fail
If stuck: Vest levels arrive in phase 7; store hp only now.

### S002.06  Fix the order of systems   [MAX] [T1]
Goal:   step2 advances one tick and runs named systems in the order written in docs/v2/ORDER.md.
Read:   src/core2/world.ts, src/core2/types.ts
Change: src/core2/step.ts, docs/v2/ORDER.md, docs/v2/README.md, test/core2/order.test.ts
Do:     1. Write the test "order: ORDER.md lists the systems in step order": the numbered list in the file equals SYSTEMS.map(name). 2. src/core2/step.ts: SYSTEMS = input, stance, move, stamina, noise, senses, ai, aim, fire, damage, items, objectives, end; each (world, input) => void. 3. step2 does nothing when status is not playing; otherwise clears events, runs SYSTEMS, adds 1 to tick. 4. Write ORDER.md with one line per system saying what may change there; add it to the README table. 5. In the same test: one step raises tick by 1; with status won the tick stays.
Check:  npm run test:one -- "order: ORDER.md lists the systems in step order"
Expect: 1 pass, 0 fail
If stuck: Unbuilt systems are empty functions. Keep this a list, not a registry.

### S002.07  Clear events and end the run   [STD] [T1]
Goal:   Events last one tick, and a soldier at 0 health sets status lost with one event.
Read:   src/core2/step.ts, src/core2/types.ts
Change: src/core2/step.ts, src/core2/types.ts, test/core2/step.test.ts
Do:     1. Write the test "step: events last one tick and death ends the run": set soldier hp 0, step: status lost and one {type:"lost"} event; another step changes nothing. 2. Add the lost event to Event2 and fill the end system. 3. Assert that an event pushed by hand before a step is gone after it.
Check:  npm run test:one -- "step: events last one tick and death ends the run"
Expect: 1 pass, 0 fail
If stuck: Do not mark won here; objectives arrive in phase 21.

### S002.08  Walk the soldier with the stick   [STD] [T1]
Goal:   A full stick moves the soldier 2.2 metres in one second of steps.
Read:   src/core2/step.ts, src/core2/data/index.ts
Change: src/core2/step.ts, test/core2/step.test.ts
Do:     1. Write the test "step: full stick walks 2.2 m in a second": 30 steps with mx 1 move x by 2.2 within 0.001 and set facing 0. 2. In the move system add velocity mx, my times walk speed times DT2. 3. Set facing with Math.atan2 while the stick is pushed.
Check:  npm run test:one -- "step: full stick walks 2.2 m in a second"
Expect: 1 pass, 0 fail
If stuck: This is a placeholder that phase 3 replaces; keep it to a few lines.

### S002.09  Ignore a bad stick value   [STD] [T1]
Goal:   A non-finite or oversized stick never moves the soldier faster or breaks his position.
Read:   src/core2/step.ts, src/core/geom.ts
Change: src/core2/step.ts, test/core2/step.test.ts
Do:     1. Write the test "input: a bad stick value is harmless": mx NaN moves nothing; mx 5, my 5 moves at walk speed. 2. In the input system treat non-finite values as 0 and scale vectors longer than 1 to 1. 3. Do not modify the caller's input object.
Check:  npm run test:one -- "input: a bad stick value is harmless"
Expect: 1 pass, 0 fail
If stuck: Use Math.sqrt, not Math.hypot, which the constitution check forbids.

### S002.10  Keep the soldier inside the map   [STD] [T1]
Goal:   The soldier cannot leave the map on any side.
Read:   src/core2/step.ts, src/core2/data/index.ts
Change: src/core2/step.ts, src/core2/data/index.ts, test/core2/step.test.ts
Do:     1. Write the test "step: the soldier stays inside the map": walk north and west for 100 seconds; x and y stay at 0.35 or more. 2. Clamp position to the map less the soldier radius 0.35 m. 3. Assert the east and south edges too.
Check:  npm run test:one -- "step: the soldier stays inside the map"
Expect: 1 pass, 0 fail
If stuck: Export the radius from src/core2/data/index.ts if a second file needs it.

### S002.11  Give new things stable ids   [STD] [T1]
Goal:   addFoe and addItem give ids that are unique in a world and the same for the same order of calls.
Read:   src/core2/world.ts, src/core2/types.ts
Change: src/core2/world.ts, src/core2/types.ts, test/core2/world.test.ts, test/core2/types.test.ts
Do:     1. Write the test "world: new ids are unique and repeatable": two worlds, same calls, same ids; no id repeats after removing a foe. 2. Add nextId to World2, set above the largest scenario id. 3. Export addFoe(world, spec) and addItem(world, spec) returning the id.
Check:  npm run test:one -- "world: new ids are unique and repeatable"
Expect: 1 pass, 0 fail
If stuck: Never reuse a removed id; replays and tap targets depend on it.

### S002.12  Fingerprint a world   [MAX] [T1]
Goal:   fingerprint2 is equal for the same seed and inputs and differs when a moving input differs.
Read:   src/core/run.ts, src/core2/types.ts, src/core2/step.ts
Change: src/core2/fingerprint.ts, test/core2/fingerprint.test.ts
Do:     1. Write the test "fingerprint: same inputs give the same value": two 300-tick runs match; a run with one different stick tick does not. 2. fingerprint2(world): a short string from tick, status, rng state, soldier position, hp and stance, and a hash over foes, cover hp and items. 3. Round positions to 1 cm before hashing. Use integer hashing with Math.imul.
Check:  npm run test:one -- "fingerprint: same inputs give the same value"
Expect: 1 pass, 0 fail
If stuck: Later phases must add new state here; say so in a one-line comment.

### S002.13  Record and replay a run   [STD] [T1]
Goal:   A recorded input log replays to the same fingerprint.
Read:   src/core/replay.ts, src/core2/step.ts, src/core2/fingerprint.ts
Change: src/core2/replay.ts, test/core2/replay.test.ts
Do:     1. Write the test "replay: a log replays to the same fingerprint": record 600 ticks with changing stick and tap; playLog2 on a fresh world matches. 2. src/core2/replay.ts: log {v:1, scenario, seed, end, entries:[tick, input][]}, storing an entry only when the input changes. 3. Export record2 and playLog2(log, scenario); refuse a log whose scenario id differs.
Check:  npm run test:one -- "replay: a log replays to the same fingerprint"
Expect: 1 pass, 0 fail
If stuck: Compare inputs field by field; future Input2 fields must be included.

### S002.14  Add the do-nothing test player   [STD] [T1]
Goal:   Bot2 is a function from world to input, and the first one always returns a neutral input.
Read:   src/core2/types.ts
Change: src/core2/bot2.ts, test/core2/bot.test.ts
Do:     1. Write the test "bot: do-nothing returns a neutral input": mx 0, my 0, sprint false, stance null, holdFire false, tap null. 2. src/core2/bot2.ts: type Bot2 = (world) => Input2; export NEUTRAL and idleBot. 3. Export botByName: "idle" and "main" (idle for now), null for unknown names.
Check:  npm run test:one -- "bot: do-nothing returns a neutral input"
Expect: 1 pass, 0 fail
If stuck: Each call returns a new object so callers may edit it.

### S002.15  Add a scripted test player   [STD] [T1]
Goal:   A script of timed partial inputs holds each one until the next entry.
Read:   src/core2/bot2.ts
Change: src/core2/bot2.ts, test/core2/bot.test.ts
Do:     1. Write the test "bot: a script holds input until the next entry": mx 1 from tick 0, my 1 from tick 30: check ticks 29 and 30. 2. Export scriptBot(entries: [tick, Partial<Input2>][]) over NEUTRAL. 3. An empty script behaves as idle.
Check:  npm run test:one -- "bot: a script holds input until the next entry"
Expect: 1 pass, 0 fail
If stuck: The bot reads world.tick only; it keeps no state of its own.

### S002.16  Run a scenario to an end   [STD] [T1]
Goal:   runScenario stops at won, lost or a tick limit and returns status, ticks and fingerprint.
Read:   src/core2/step.ts, src/core2/bot2.ts, src/core2/fingerprint.ts
Change: src/core2/run.ts, test/core2/run.test.ts
Do:     1. Write the test "run: stops at the tick limit or a lost run": idle on range for 90 ticks gives playing, 90; a soldier at hp 0 gives lost, 1. 2. src/core2/run.ts: runScenario(scenario, seed, bot, maxTicks). 3. Also return the world for callers that need numbers.
Check:  npm run test:one -- "run: stops at the tick limit or a lost run"
Expect: 1 pass, 0 fail
If stuck: Keep it free of console output; tools print.

### S002.17  Read a seed or a seed range   [STD] [T1]
Goal:   parseSeeds turns "3" into seed 3 and "1-10" into seeds 1 to 10, refusing anything else.
Read:   src/core2/run.ts
Change: tools/play2.ts, test/core2/play2.test.ts
Do:     1. Write the test "play2: a seed or a range is read": "3" gives [3]; "1-10" gives ten seeds in order; "", "0x", "5-1" give null. 2. Create tools/play2.ts exporting parseSeeds(text): number[] or null. 3. Run nothing on import; the command line arrives in the next pocket.
Check:  npm run test:one -- "play2: a seed or a range is read"
Expect: 1 pass, 0 fail
If stuck: A single number is one seed, never a count of runs.

### S002.18  Add the play2 command   [STD] [T4]
Goal:   npm run play2 runs a registered scenario for one seed or a range and prints one line per seed.
Read:   src/core2/run.ts, src/core2/bot2.ts, src/core2/scenarios/index.ts, docs/COMMANDS.md
Change: tools/play2.ts, package.json, docs/COMMANDS.md
Do:     1. Add main to tools/play2.ts: <scenario> <seed or range>, --ticks (36000), --bot (main). Scenario names come from SCENARIOS in the register, no private map. 2. Per seed print "<scenario> seed S ticks T status X fp F"; for a range add a last line "wins W/N". 3. Unknown scenario or bot, or a bad seed text, exits 1 with the known names. 4. Add script "play2" and its docs/COMMANDS.md row.
Check:  npm run play2 -- range 1-3 --ticks 300
Expect: three lines "range seed N ticks 300 status playing", then wins 0/3
If stuck: Arguments follow "--". Later phases call exactly this form, such as chowki7 1-10.

### S002.19  Record golden replays for core2   [MAX] [T3]
Goal:   npm run golden2 passes on recorded core2 runs and its compare reports a changed fingerprint.
Read:   test/golden.test.ts, src/core2/replay.ts, src/core2/scenarios/range.ts, tools/one.ts
Change: test/golden2.test.ts, test/golden2.json, package.json, docs/COMMANDS.md
Do:     1. Write the test "golden2: recorded runs keep their fingerprints": three scripted runs on range, seeds 1, 2, 3, 900 ticks, compared with test/golden2.json. 2. With env UPDATE_GOLDEN=1 the test rewrites test/golden2.json instead of comparing. 3. Add script "golden2": node --test test/golden2.test.ts, and its docs/COMMANDS.md row. 4. Generate the file once, then run without the variable. 5. Export the compare function and add test "golden2: a changed fingerprint is reported" feeding it one altered value.
Check:  npm run golden2
Expect: pass 2, fail 0
If stuck: Every later rule change that moves these values must re-record them on purpose in its last pocket.

### S002.20  Ask for golden2 on core2 changes   [STD] [T1]
Goal:   which lists npm run golden2 for any change under src/core2 or to the golden2 files.
Read:   tools/which-tests.ts, test/app2/which.test.ts, test/golden2.json
Change: tools/which-tests.ts, test/app2/which.test.ts
Do:     1. Write the test "plan2: core2 change asks for golden2": src/core2/aim.ts and test/golden2.json both select "npm run golden2" once. 2. Add the rule to checksFor. 3. Keep the old golden rule for src/core only.
Check:  npm run test:one -- "plan2: core2 change asks for golden2"
Expect: 1 pass, 0 fail
If stuck: test/golden2.json is not a .ts file; match it explicitly.

### S002.21  Build a crowd for timing   [STD] [T1]
Goal:   A crowd scenario holds 200 foes and 400 items and passes checkScenario.
Read:   src/core2/scenario.ts, tools/bench.ts, src/core/rng.ts
Change: tools/bench2.ts, test/core2/bench.test.ts
Do:     1. Write the test "bench: the crowd has 200 foes and 400 items": crowdScenario() counts and no problems. 2. In tools/bench2.ts export crowdScenario(): map 400 x 600, foes and items on a seeded scatter using src/core/rng.ts, 150 cover pieces. 3. Run nothing on import; guard main.
Check:  npm run test:one -- "bench: the crowd has 200 foes and 400 items"
Expect: 1 pass, 0 fail
If stuck: Keep foes and items away from the soldier start so the scenario is valid.

### S002.22  Hold the step budget   [STD] [T4]
Goal:   npm run bench2 shows p99 step time under 4 ms on the crowd and fails otherwise.
Read:   tools/bench2.ts, tools/bench.ts, package.json, docs/COMMANDS.md
Change: tools/bench2.ts, package.json, docs/COMMANDS.md
Do:     1. Add main: warm up 300 steps, time 3000 steps with a moving stick, use percentile from tools/bench.ts. 2. Print "bench2 foes 200 items 400 p99 X ms budget 4" and exit 1 above 4 ms. 3. Add script "bench2" and its docs/COMMANDS.md row.
Check:  npm run bench2
Expect: p99 below 4 ms, exit 0
If stuck: tools may use performance.now; src/core2 may not.

### S002.23  Add a seeded random test player   [STD] [T1]
Goal:   A random bot drives every Input2 field from its own seed and the world stays valid.
Read:   src/core2/bot2.ts, src/core/rng.ts, src/core2/types.ts
Change: src/core2/bot2.ts, src/core2/run.ts, test/core2/bot.test.ts
Do:     1. Write the test "bot: random bot is seeded and keeps the world valid": same seed gives the same inputs; after 900 ticks worldProblem(world) is null. 2. randomBot(seed): change stick, sprint, stance, holdFire and tap about once a second. 3. In src/core2/run.ts export worldProblem(world): non-finite numbers, anything outside the map, negative hp counts. 4. In the same test assert that over 900 ticks mx, my, sprint, stance, holdFire and tap each take at least two values.
Check:  npm run test:one -- "bot: random bot is seeded and keeps the world valid"
Expect: 1 pass, 0 fail
If stuck: The bot has its own Rng; never draw from world.rng.

### S002.24  Soak the core for an hour   [STD] [T1]
Goal:   Sixty simulated minutes of random input on range never throw or break the world.
Read:   src/core2/run.ts, src/core2/bot2.ts, docs/v2/SCORE.md
Change: test/core2/soak.test.ts, docs/v2/SCORE.md
Do:     1. Write the test "soak: an hour of random input never breaks the world": 108000 ticks over several seeds, checking worldProblem every 30 ticks. 2. Restart with the next seed when a run ends. 3. Add to docs/v2/SCORE.md: - I10.4 | test "soak: an hour of random input never breaks the world".
Check:  npm run test:one -- "soak: an hour of random input never breaks the world"
Expect: 1 pass, 0 fail
If stuck: If it takes over a minute, find the slow system; do not shorten the hour.
Criteria: I10.4

### S002.25  Phase gate: Naye niyam ka dhaancha   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S002/spec.md, specs/S002/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S002/tasks.md, docs/v2/SCORE.md, specs/S002/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.

## Convergence check for the phase success criteria

This check precedes the gate in the checklist and adds no guide credit.

### S002.26  Support the single-run command in the phase success criteria   [STD] [T1]
Goal:   The documented shorthand npm run play2 -- range runs one reproducible scenario. Explicit seeds and ranges keep their meaning.
Read:   tools/play2.ts, test/core2/play2.test.ts, docs/COMMANDS.md, specs/S002/spec.md
Change: tools/play2.ts, test/core2/play2.test.ts, docs/COMMANDS.md
Do:     1. Write the test "play2: no seed runs one reproducible scenario" invoking the real entry point on range without a seed. 2. Default only an absent seed to 1. Retain the tick limit and main bot defaults. 3. Require one scenario result, including a fingerprint, identical to explicit seed 1. Verify malformed supplied seeds still fail. 4. Document the shorthand and seed default.
Check:  npm run test:one -- "play2: no seed runs one reproducible scenario"
Expect: 1 pass, 0 fail. The final audit must also run npm run play2 -- range.
If stuck: Pass an argument array directly to the Node entry point to inspect its output without the npm banner.
