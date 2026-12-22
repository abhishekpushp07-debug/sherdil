Converged 2026-12-22

# S003 Chalna, jhukna, letna, thakaan: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [x] S003.01 [STD] [T1] Give each stance its numbers
- [x] S003.02 [MAX] [T1] Pick walk or run from the stick (repaired)
- [x] S003.03 [STD] [T1] Move slowly crouched and prone
- [x] S003.04 [STD] [T1] Sprint at six metres a second
- [x] S003.05 [MAX] [T1] Sprint by pushing full twice (repaired)
- [x] S003.06 [STD] [T1] Crouch in a quarter second (repaired)
- [x] S003.07 [STD] [T1] Go prone in 0.6 seconds (repaired)
- [x] S003.08 [STD] [T1] Block firing during a change
- [x] S003.09 [MAX] [T1] Spend and refill stamina (repaired)
- [x] S003.26 [STD] [T1] Verify stamina and cooldown on a fresh spawn
- [x] S003.10 [STD] [T1] Charge stamina for rolling and climbing (repaired)
- [x] S003.11 [STD] [T1] Lock out an empty soldier (repaired)
- [x] S003.12 [STD] [T1] Charge more for weight (repaired)
- [x] S003.13 [MAX] [T1] Stop at round cover
- [x] S003.14 [MAX] [T1] Stop at box cover and walls
- [x] S003.15 [STD] [T1] Never tunnel through thin walls (repaired)
- [x] S003.16 [STD] [T1] Stay steady in a corner (repaired)
- [x] S003.17 [STD] [T1] Make footsteps heard (repaired)
- [x] S003.27 [STD] [T2] Carry both stance endpoints in the typed event and its fixtures
- [x] S003.18 [STD] [T1] Announce stance and tiredness
- [x] S003.19 [STD] [T1] Keep replays true to movement
- [x] S003.20 [STD] [T1] Run a figure of eight
- [x] S003.21 [MAX] [T1] Pose the soldier crouched and prone
- [x] S003.22 [MAX] [T5] Watch the stance change
- [x] S003.23 [STD] [T4] Keep movement within budget
- [x] S003.24 [STD] [T3] Re-record golden runs on purpose
- [x] S003.25 [STD] [T2] Phase gate: Chalna, jhukna, letna, thakaan

### S003.01  Give each stance its numbers   [STD] [T1]
Goal:   Stand, crouch and prone each have their own speed, noise, visibility and accuracy numbers in data.
Read:   design2/player.json, design2/senses.json, docs/v2/ACCURACY.md, src/core2/data/index.ts
Change: src/core2/data/index.ts, test/core2/move.test.ts
Do:     1. Write the test "move: stances differ in four ways": assert per stance speed 4.2, 1.3, 0.6; noise 14, 2.5, 1; sight 1, 0.75, 0.5; accuracy 1, 1.15, 1.3; plus NOISE2 and SURFACE_NOISE. 2. Add STANCE2 to src/core2/data/index.ts with those and notice time x1, x2, x4. 3. Add NOISE2 {walk 6, run 14, sprint 20, crouch 2.5, prone 1} and SURFACE_NOISE {ground 1, snow 1.2, wood 1.5, grass 0.8}.
Check:  npm run test:one -- "move: stances differ in four ways"
Expect: 1 pass, 0 fail
If stuck: Stand noise in STANCE2 is the running value 14; walking uses NOISE2.walk.
Criteria: C3.1

### S003.02  Pick walk or run from the stick   [MAX] [T1]
Goal:   Standing, a light push walks at 2.2 m/s and a strong push runs at 4.2 m/s.
Read:   src/core2/step.ts, src/core2/data/index.ts, src/core2/types.ts
Change: src/core2/move.ts, src/core2/step.ts, src/core2/data/index.ts, test/core2/step.test.ts
Do:     1. Write the test "move: push picks walk or run": 30 steps: mx 0.4 covers 2.2 m, mx 1 covers 4.2 m, mx 0.1 covers 0. 2. Create src/core2/move.ts with the move system: push under 0.15 still, under 0.65 walk, else run. 3. Replace the phase 2 placeholder in step.ts; store soldier.gait still|walk|run|sprint. 4. Put the new test in test/core2/step.test.ts. In its older tests use push 0.4 wherever they expect walk speed 2.2.
Check:  npm run test:one -- "move: push picks walk or run"
Expect: 1 pass, 0 fail
If stuck: Both the 2.2 m walk test and the bad-stick test assume walking; update both.
Criteria: C3.1

### S003.03  Move slowly crouched and prone   [STD] [T1]
Goal:   Crouched the soldier moves 1.3 m/s and prone 0.6 m/s at any push.
Read:   src/core2/move.ts, src/core2/data/index.ts
Change: src/core2/move.ts, test/core2/move.test.ts
Do:     1. Write the test "move: crouch and prone speeds": set stance directly; 30 steps cover 1.3 m and 0.6 m. 2. Use STANCE2 speed whenever stance is not stand. 3. Gait is walk while moving crouched or prone.
Check:  npm run test:one -- "move: crouch and prone speeds"
Expect: 1 pass, 0 fail
If stuck: Speed does not scale with the push once past 0.15.
Criteria: C3.1

### S003.04  Sprint at six metres a second   [STD] [T1]
Goal:   With the sprint button held and a strong push, a standing soldier moves at 6.0 m/s.
Read:   src/core2/move.ts, src/core2/types.ts
Change: src/core2/move.ts, test/core2/move.test.ts
Do:     1. Write the test "move: sprint needs standing and a strong push": sprint true, mx 1 covers 6.0 m; crouched or mx 0.4 does not sprint. 2. Set gait sprint only when input.sprint, stance stand, no stance change and push at least 0.65. 3. Assert gait in each case.
Check:  npm run test:one -- "move: sprint needs standing and a strong push"
Expect: 1 pass, 0 fail
If stuck: Stamina limits come in a later pocket of this phase.

### S003.05  Sprint by pushing full twice   [MAX] [T1]
Goal:   Releasing a full push and pushing full again within 0.3 s sprints until the push eases.
Read:   src/core2/move.ts, src/core2/types.ts
Change: src/core2/move.ts, src/core2/types.ts, src/core2/data/index.ts, test/core2/move.test.ts
Do:     1. Write the test "move: double full push sprints": full 0.2 s, centre 0.2 s, full gives sprint; a 0.5 s gap does not; easing to 0.8 ends it. 2. Keep lastFullTick and tapArmed on the soldier; full means push 0.95 or more, released means under 0.15. 3. Sprint ends when push drops under 0.95 unless the button is held.
Check:  npm run test:one -- "move: double full push sprints"
Expect: 1 pass, 0 fail
If stuck: Count ticks: 0.3 s is 9 ticks. A held full push alone never sprints.

### S003.06  Crouch in a quarter second   [STD] [T1]
Goal:   Asking to crouch or stand takes 0.25 s, and the stance changes only when it ends.
Read:   src/core2/move.ts, src/core2/types.ts, src/core2/step.ts
Change: src/core2/move.ts, src/core2/data/index.ts, src/core2/step.ts, test/core2/move.test.ts
Do:     1. Write the test "move: crouch takes 0.25 s": input stance crouch: still stand after 7 ticks, crouch after 8; same back to stand. 2. Add soldier.change {to, ticksLeft} or null, run by the stance system. 3. Keep asking for the current stance harmless; null means no request.
Check:  npm run test:one -- "move: crouch takes 0.25 s"
Expect: 1 pass, 0 fail
If stuck: 0.25 s is 7.5 ticks: round up to 8.
Criteria: C3.3

### S003.07  Go prone in 0.6 seconds   [STD] [T1]
Goal:   Any change into or out of prone takes 0.6 s, and a new request mid-way restarts from the old stance.
Read:   src/core2/move.ts
Change: src/core2/move.ts, src/core2/data/index.ts, test/core2/move.test.ts
Do:     1. Write the test "move: prone takes 0.6 s and can be reversed": 18 ticks to and from prone; asking stand after 9 ticks toward prone ends standing. 2. Duration is 18 ticks when either end is prone, else 8. 3. A request equal to the current stance cancels the change at once. 4. While changing, move at the slower of the two stance speeds.
Check:  npm run test:one -- "move: prone takes 0.6 s and can be reversed"
Expect: 1 pass, 0 fail
If stuck: Sprint cannot start during a change.
Criteria: C3.3

### S003.08  Block firing during a change   [STD] [T1]
Goal:   handsBusy is true during a stance change and while sprinting, and false otherwise.
Read:   src/core2/move.ts, src/core2/types.ts
Change: src/core2/move.ts, test/core2/move.test.ts
Do:     1. Write the test "move: hands are busy changing stance or sprinting": true mid-crouch and at sprint gait; false standing still. 2. Export handsBusy(soldier) from src/core2/move.ts. 3. Note in one comment that phase 5 fire must call it.
Check:  npm run test:one -- "move: hands are busy changing stance or sprinting"
Expect: 1 pass, 0 fail
If stuck: Walking and running do not make the hands busy.

### S003.09  Spend and refill stamina   [MAX] [T1]
Goal:   Sprinting drains 12 stamina a second and walking or standing refills 14 a second up to 100.
Read:   src/core2/types.ts, src/core2/step.ts, design2/player.json
Change: src/core2/stamina.ts, src/core2/world.ts, src/core2/step.ts, test/core2/stamina.test.ts
Do:     1. Write the test "stamina: sprint drains and rest refills": 1 s sprint leaves 88; 0.5 s walking gives 95; 0.5 s standing gives 100, never above. 2. Add soldier.stamina 100 and lockTicks 0; create src/core2/stamina.ts as the stamina system. 3. Spend per tick from gait; refill when not sprinting, rolling or climbing.
Check:  npm run test:one -- "stamina: sprint drains and rest refills"
Expect: 1 pass, 0 fail
If stuck: Compare with a 0.01 tolerance; do not round the stored value.
Criteria: B6.1

### S003.10  Charge stamina for rolling and climbing   [STD] [T1]
Goal:   A roll costs 35 stamina at once and climbing costs 6 a second.
Read:   src/core2/stamina.ts, design2/gear.json
Change: src/core2/stamina.ts, src/core2/data/index.ts, test/core2/stamina.test.ts
Do:     1. Write the test "stamina: rolling and climbing spend it": spendRoll takes 100 to 65; 30 climbing ticks take 6. 2. Add soldier.action none|roll|climb (a union); climbing drains in the stamina system. 3. Export canRoll(soldier) (stamina 35 or more, not locked) and spendRoll(soldier).
Check:  npm run test:one -- "stamina: rolling and climbing spend it"
Expect: 1 pass, 0 fail
If stuck: The roll movement itself is built in phase 9; only the cost is needed now.
Criteria: B6.1

### S003.11  Lock out an empty soldier   [STD] [T1]
Goal:   At 0 stamina sprint and roll are refused for 1.5 s, then allowed again.
Read:   src/core2/stamina.ts, src/core2/move.ts
Change: src/core2/stamina.ts, src/core2/move.ts, src/core2/data/index.ts, test/core2/stamina.test.ts
Do:     1. Write the test "stamina: empty means no sprint for 1.5 s": sprint to 0: gait is run for 45 ticks with the button held; canRoll false; after that sprint resumes. 2. At 0 set lockTicks 45 and count down. 3. move.ts refuses sprint while lockTicks > 0.
Check:  npm run test:one -- "stamina: empty means no sprint for 1.5 s"
Expect: 1 pass, 0 fail
If stuck: Refill continues during the lock, so sprint restarts with about 21 stamina.
Criteria: B6.2

### S003.12  Charge more for weight   [STD] [T1]
Goal:   Load above 80 percent and a heavy weapon each raise stamina cost by a quarter.
Read:   src/core2/stamina.ts, design2/weapons.json
Change: src/core2/stamina.ts, src/core2/data/index.ts, test/core2/stamina.test.ts
Do:     1. Write the test "stamina: heavy weapon and overload cost more": 1 s sprint costs 12, 15 with load 0.81, 15 with heavy, 18.75 with both; load 0.8 costs 12. 2. Add soldier.load (share of capacity, 0) and soldier.heavy (false). 3. Apply the multiplier to sprint, roll and climb.
Check:  npm run test:one -- "stamina: heavy weapon and overload cost more"
Expect: 1 pass, 0 fail
If stuck: Heavy means a carried weapon of weight 34 or more; phase 6 sets the flag.
Criteria: B6.3

### S003.13  Stop at round cover   [MAX] [T1]
Goal:   The soldier cannot enter a circular cover piece and slides around it.
Read:   src/core2/move.ts, src/core2/types.ts, src/core/geom.ts
Change: src/core2/move.ts, test/core2/move.test.ts
Do:     1. Write the test "move: circles stop and slide": running into a 1 m circle off-centre ends outside radius 1.35 and past it sideways. 2. After moving, push the soldier out of each circle to circle radius plus 0.35. 3. Only push; never teleport across.
Check:  npm run test:one -- "move: circles stop and slide"
Expect: 1 pass, 0 fail
If stuck: Head-on contact may stop him; test with a small sideways offset.

### S003.14  Stop at box cover and walls   [MAX] [T1]
Goal:   The soldier cannot enter a box and slides along its side.
Read:   src/core2/move.ts, src/core2/types.ts
Change: src/core2/move.ts, test/core2/move.test.ts
Do:     1. Write the test "move: boxes stop and slide": running diagonally into a wall keeps x sliding while y stays 0.35 m outside. 2. Resolve circle against box: clamp the centre to the box, push out along that direction by 0.35. 3. Handle the centre already inside by leaving through the nearest side.
Check:  npm run test:one -- "move: boxes stop and slide"
Expect: 1 pass, 0 fail
If stuck: Corners must push diagonally, not snap to one axis.

### S003.15  Never tunnel through thin walls   [STD] [T1]
Goal:   A sprinting soldier never passes a 0.1 metre wall from any angle.
Read:   src/core2/move.ts
Change: src/core2/move.ts, src/core2/data/index.ts, test/core2/move.test.ts
Do:     1. Write the test "move: sprint never passes a thin wall": for 72 headings, 2 s of sprint inside a square of 0.1 m walls stays inside. 2. Split each tick movement into substeps of at most 0.1 m. 3. Resolve collisions after every substep.
Check:  npm run test:one -- "move: sprint never passes a thin wall"
Expect: 1 pass, 0 fail
If stuck: Include the diagonal corners of the square; that is where it leaks.

### S003.16  Stay steady in a corner   [STD] [T1]
Goal:   Pushing into a corner of two covers leaves the soldier still and outside both.
Read:   src/core2/move.ts
Change: src/core2/move.ts, src/core2/data/index.ts, test/core2/move.test.ts
Do:     1. Write the test "move: a corner holds without jitter": push into two touching boxes for 90 ticks: outside both, and moving under 1 cm in the last 30. 2. Run the push-out twice per substep. 3. Report gait still when he moved less than 1 mm.
Check:  npm run test:one -- "move: a corner holds without jitter"
Expect: 1 pass, 0 fail
If stuck: Gait still matters: noise and accuracy read it.

### S003.17  Make footsteps heard   [STD] [T1]
Goal:   Moving emits a step event with surface and loudness radius at each stride.
Read:   src/core2/move.ts, src/core2/types.ts, src/core2/data/index.ts, src/core2/scenario.ts
Change: src/core2/move.ts, src/core2/data/index.ts, src/core2/scenario.ts, test/core2/move.test.ts
Do:     1. Write the test "move: steps carry surface and loudness": walking on snow gives events of radius 7.2; running on wood 21; standing none. 2. Event {type:"step", pos, surface, radius}: radius is NOISE2 value times SURFACE_NOISE. 3. Stride: walk 0.75, run 1.2, sprint 1.6, crouch 0.6, prone 0.4 m. Surface comes from the zone holding the soldier, else ground.
Check:  npm run test:one -- "move: steps carry surface and loudness"
Expect: 1 pass, 0 fail
If stuck: Count distance actually moved, so pushing a wall is silent.

### S003.18  Announce stance and tiredness   [STD] [T1]
Goal:   A finished stance change and an emptied stamina bar each emit one event.
Read:   src/core2/move.ts, src/core2/stamina.ts, src/core2/types.ts
Change: src/core2/move.ts, src/core2/stamina.ts, src/core2/types.ts, test/core2/move.test.ts
Do:     1. Write the test "move: stance and tired events fire once": one stance event {from,to} per change and one tired event per emptying. 2. Add both events to Event2. 3. Emit stance when the change ends and tired when stamina first hits 0.
Check:  npm run test:one -- "move: stance and tired events fire once"
Expect: 1 pass, 0 fail
If stuck: Staying at 0 must not repeat the event.

### S003.19  Keep replays true to movement   [STD] [T1]
Goal:   Fingerprint and replay include the new soldier state and Input2 fields.
Read:   src/core2/fingerprint.ts, src/core2/replay.ts, src/core2/types.ts
Change: src/core2/fingerprint.ts, src/core2/replay.ts, test/core2/replay.test.ts
Do:     1. Write the test "replay: sprint and stance replay the same": a log with sprint, stance changes and pushes matches; changing stamina changes the fingerprint. 2. Hash stamina, lockTicks, gait, stance and change. 3. Make sure every Input2 field is stored and compared.
Check:  npm run test:one -- "replay: sprint and stance replay the same"
Expect: 1 pass, 0 fail
If stuck: A field left out of the input comparison replays wrong only sometimes.

### S003.20  Run a figure of eight   [STD] [T1]
Goal:   A bot runs a figure of eight on open ground and returns to its start.
Read:   src/core2/bot2.ts, src/core2/types.ts
Change: src/core2/bot2.ts, test/core2/bot.test.ts
Do:     1. Write the test "bot: figure of eight comes back to the start": two loops of 8 m radius end within 1 m of the start and visit both sides. 2. Add figureEightBot steering by waypoints from the first position seen. 3. Register it in botByName as "figure8".
Check:  npm run test:one -- "bot: figure of eight comes back to the start"
Expect: 1 pass, 0 fail
If stuck: Steer to the next waypoint when within 0.5 m of the current one.

### S003.21  Pose the soldier crouched and prone   [MAX] [T1]
Goal:   The existing soldier model has crouch and prone poses that blend smoothly from standing.
Read:   src/render/valley/soldier.ts, src/render/valley/soldier-motion.ts
Change: src/render/field2/stance.ts, test/app2/stance.test.ts
Do:     1. Write the test "stance: the model lowers for crouch and prone": head 1.35 to 1.6 m standing, under 1.15 crouched, under 0.5 prone; falls steadily; feet above ground. 2. In the same test, at 20 blend steps, each hand (forearm local 0,-0.308,0) is within 0.03 m of its limb grip bone in world space. 3. applyStance(figure.root, crouch 0..1, prone 0..1) after figure.pose, moving bones by name (hips, chest, left.thigh and so on). 4. Keep hands on the rifle and ease with a smooth curve.
Check:  npm run test:one -- "stance: the model lowers for crouch and prone"
Expect: 1 pass, 0 fail
If stuck: pose() resets bones each call, so apply stance after it every frame.
Criteria: C3.3

### S003.22  Watch the stance change   [MAX] [T5]
Goal:   A clip shows the soldier going stand, crouch, prone and back with the rules timings.
Read:   src/render/field2/stance.ts, src/web/scenes.ts, src/core2/move.ts
Change: src/render/field2/stance.ts, src/web/scenes.ts
Do:     1. In src/render/field2/stance.ts add stanceScene: a WebGL side view of makePlayerSoldier on a ground line. 2. Drive the blend amounts from a core2 world stepped with requests: crouch at 0.5 s, prone at 1.5 s, stand at 3.0 s. 3. Show the current stance word in a corner. Register see-scene "stance" in src/web/scenes.ts.
Check:  WATCH: npm run watch -- stance 5; standing at 0.4 s, crouched by 0.8 s, lying by 2.2 s, standing again by 3.7 s, no boot or knee below the ground line in any frame
Expect: clip meets every criterion
If stuck: Judge from the sheet and the clip; a pose that pops between two frames fails.
Criteria: C3.3

### S003.23  Keep movement within budget   [STD] [T4]
Goal:   The timed crowd run bumps into cover, and its p99 step stays under 4 ms.
Read:   tools/bench2.ts, src/core2/move.ts
Change: src/core2/move.ts, tools/bench2.ts
Do:     1. Make the bench stick run and sprint in changing directions so the soldier meets cover. 2. Count ticks where collision pushed him and print "bumps N" in the bench2 line; exit 1 if N is 0. 3. If over budget, test only cover within 3 m by a cheap bounds check first.
Check:  npm run bench2
Expect: bumps above 0 and p99 below 4 ms, exit 0
If stuck: Do not raise the budget.

### S003.24  Re-record golden runs on purpose   [STD] [T3]
Goal:   test/golden2.json holds the new core2 fingerprints after movement, and golden2 passes.
Read:   test/golden2.test.ts, test/golden2.json
Change: test/golden2.json
Do:     1. Run npm run golden2 first and note which runs moved; each must be explained by this phase. 2. Run it once with UPDATE_GOLDEN=1 to rewrite test/golden2.json. 3. Run npm run golden2 again without the variable, twice.
Check:  npm run golden2
Expect: pass 2, fail 0
If stuck: If a run moves for an unexplained reason, stop and report it instead of recording.

### S003.25  Phase gate: Chalna, jhukna, letna, thakaan   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S003/spec.md, specs/S003/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S003/tasks.md, docs/v2/SCORE.md, specs/S003/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.

## Additional integration checks

The following follow-up checks add no guide credit.

### S003.26  Verify stamina and cooldown on a fresh spawn   [STD] [T1]
Goal:   The original world placement test guards the new stamina and lock fields at creation as well as the prior soldier fields.
Read:   src/core2/world.ts, test/core2/world.test.ts
Change: test/core2/world.test.ts
Do:     1. Run the named test to observe the stale initial soldier literal after S003.09. 2. Keep the full deep comparison with its existing spawn values and include the 100 stamina and zero lockTicks now required. 3. Check that changing these fields in one run cannot affect a repeat.
Check:  npm run test:one -- "world: createWorld2 places the scenario"
Expect: 1 pass, 0 fail. All earlier spawn, independent copy and health checks still run.
If stuck: Test a new world before any ticks.

### S003.27  Carry both stance endpoints in the typed event and its fixtures   [STD] [T2]
Goal:   Use one unambiguous stance event with a required source and destination before wiring its emission in S003.18.
Read:   src/core2/types.ts, test/core2/types.test.ts, test/core2/order.test.ts, test/core2/step.test.ts
Change: src/core2/types.ts, test/core2/types.test.ts, test/core2/order.test.ts, test/core2/step.test.ts
Do:     1. Change the three existing event fixtures to the new shape {type: 'stance', from, to} with distinct stances and preserve their existing order and event-clearing assertions. 2. Check the source and destination in the typed sample. 3. Replace the old stance-only variant in Event2 with a single variant requiring both endpoints. Do not emit anything in this check.
Check:  npm run typecheck
Expect: tsc exits 0 and the old malformed event can no longer satisfy Event2.
If stuck: Do not make either endpoint optional or add a second version of the same event.
