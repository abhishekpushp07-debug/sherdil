# S014 Ladne ka dhang: gherna aur dabaav: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S014.01 [STD] [T1] Know the soldier's front arc
- [ ] S014.02 [STD] [T1] Pick a place beside or behind
- [ ] S014.03 [STD] [T1] Walk a route that stays unseen
- [ ] S014.04 [STD] [T1] Rushers go round and close in
- [ ] S014.05 [STD] [T1] Hear the flanker coming
- [ ] S014.06 [STD] [T1] The wounded fall back
- [ ] S014.07 [STD] [T1] Left alone, he patches up
- [ ] S014.08 [STD] [T1] Time how long he stays ducked
- [ ] S014.09 [STD] [T1] Six seconds behind cover draws a grenade
- [ ] S014.10 [STD] [T1] The arm goes back first
- [ ] S014.11 [STD] [T1] The grenade flies and warns
- [ ] S014.12 [STD] [T1] The blast hurts by distance and cover
- [ ] S014.13 [STD] [T1] No grenade means a push
- [ ] S014.14 [STD] [T1] Notice rounds passing close
- [ ] S014.15 [STD] [T1] Suppression rises and drains
- [ ] S014.16 [STD] [T1] A suppressed man shoots worse, stays down
- [ ] S014.17 [STD] [T1] Pinned men turn slowly
- [ ] S014.18 [STD] [T1] Belt guns pin twice as hard
- [ ] S014.19 [STD] [T1] Enemy fire shakes your aim
- [ ] S014.20 [STD] [T1] Screen edge value for the HUD
- [ ] S014.21 [STD] [T1] Test player dodges and pins
- [ ] S014.22 [MAX] [T5] Watch a flank happen
- [ ] S014.23 [STD] [T4] Arena for pressure numbers
- [ ] S014.24 [STD] [T1] Put grenades and suppression into replays
- [ ] S014.25 [STD] [T2] Phase gate: Ladne ka dhang: gherna aur dabaav

### S014.01  Know the soldier's front arc   [STD] [T1]
Goal:   A pure test says whether a point is inside the soldier's front 120 degrees.
Read:   src/core2/types.ts, src/core/geom.ts, src/core2/data/index.ts
Change: src/core2/ai/flank.ts, test/core2/flank.test.ts
Do:     1. Write the test "flank: front arc and roles": soldier facing east: bearing 59 inside, 61 and 180 outside; FOES2 squad reads flank for dhaava, line for bandookchi. 2. Add inFrontArc(soldier, point) with angleDiff, half angle 60. 3. Roles are the squad field of FOES2 in src/core2/data/index.ts; add no second list.
Check:  npm run test:one -- "flank: front arc and roles"
Expect: 1 pass, 0 fail
If stuck: The soldier has facing on his type from phase 2.
Criteria: F2.2

### S014.02  Pick a place beside or behind   [STD] [T1]
Goal:   A flanker chooses a goal outside the soldier's front arc about ten metres from him.
Read:   src/core2/ai/flank.ts, src/core2/ai/nav.ts
Change: src/core2/ai/flank.ts, test/core2/flank.test.ts
Do:     1. Write the test "flank: the goal is outside the front arc" with these cases. 2. Cases: 50 seeded layouts: goal outside 120 degrees, 8 to 12 m from lastKnown, on an open cell; left or right picks the shorter way. 3. flankGoal(world, foe): sample bearings 75 to 180 both sides around lastKnown at 10 m. 4. Prefer cells near cover and not visible from there; none found returns null.
Check:  npm run test:one -- "flank: the goal is outside the front arc"
Expect: 1 pass, 0 fail
If stuck: Arc is measured against the facing he last saw.
Criteria: F2.2

### S014.03  Walk a route that stays unseen   [STD] [T1]
Goal:   The flank path reaches the goal while staying out of the front arc and out of view where possible.
Read:   src/core2/ai/flank.ts, src/core2/ai/nav.ts
Change: src/core2/ai/nav.ts, src/core2/ai/flank.ts, test/core2/flank.test.ts
Do:     1. Write the test "flank: the route avoids the front" with these cases. 2. Cases: open field with one long wall: path cells inside the arc within 20 m are zero, though a straight route would cross it. 3. Let findPath take an extra per-cell cost. 4. Flank cost: x6 for cells inside the arc within 25 m, x3 for cells with line of sight from lastKnown.
Check:  npm run test:one -- "flank: the route avoids the front"
Expect: 1 pass, 0 fail
If stuck: Costs stay, budget stays 1500 nodes a tick.
Criteria: F2.2

### S014.04  Rushers go round and close in   [STD] [T1]
Goal:   In combat a dhaava takes the flank route at sprint speed and opens fire from the side.
Read:   src/core2/ai/combat.ts, src/core2/ai/flank.ts
Change: src/core2/ai/combat.ts, src/core2/ai/flank.ts, test/core2/flank.test.ts
Do:     1. Write the test "flank: a dhaava arrives from the side" with these cases. 2. Cases: soldier fires east from cover: dhaava (5.2 m/s) reaches a point outside the arc and his first shot comes from there. 3. combatStep sends role flank to flankStep; others are unchanged. 4. On arrival fight with the combat peek cycle; if the soldier turns to face him, take the nearest cover.
Check:  npm run test:one -- "flank: a dhaava arrives from the side"
Expect: 1 pass, 0 fail
If stuck: Only role flank flanks.
Criteria: F2.2

### S014.05  Hear the flanker coming   [STD] [T1]
Goal:   A flanker makes running noise on the way and yells as he breaks cover.
Read:   src/core2/ai/flank.ts, src/core2/noise.ts, src/core2/types.ts
Change: src/core2/types.ts, src/core2/ai/flank.ts, test/core2/flank.test.ts
Do:     1. Write the test "flank: running steps and one yell": during the route: noise events radius 14, marked by him, each 0.35 s; one yell event when he first gets line of sight. 2. Add event yell {id}. 3. Emit run step noise for foes moving above 4 m/s, radius from stepRadius of src/core2/noise.ts.
Check:  npm run test:one -- "flank: running steps and one yell"
Expect: 1 pass, 0 fail
If stuck: Noise marked by a foe is ignored by other foes' hearing.
Criteria: F2.2

### S014.06  The wounded fall back   [STD] [T1]
Goal:   A foe below 35 percent health retreats to cover further from the soldier.
Read:   src/core2/ai/combat.ts, docs/v2/ENEMIES.md
Change: src/core2/ai/combat.ts, src/core2/types.ts, test/core2/flank.test.ts
Do:     1. Write the test "flank: a hurt man retreats to farther cover": bandookchi at 34 of 100 picks cover at least 6 m farther and goes; at 36 he stays. 2. Add fallback to the combat sub-state. 3. Choose coverSpots farther from lastKnown by 6 m or more; none: stay ducked.
Check:  npm run test:one -- "flank: a hurt man retreats to farther cover"
Expect: 1 pass, 0 fail
If stuck: Bhaari never takes cover; exclude the push role.
Criteria: F2.3

### S014.07  Left alone, he patches up   [STD] [T1]
Goal:   A fallen-back foe left alone for 8 seconds heals slowly to 60 percent and rejoins.
Read:   src/core2/ai/combat.ts, src/core2/types.ts
Change: src/core2/ai/combat.ts, src/core2/types.ts, test/core2/flank.test.ts, src/core2/data/index.ts
Do:     1. Write the test "flank: healing needs eight quiet seconds" with these cases. 2. Cases: no hit, no sight for 8 s: heals 5 per second to 60, then rejoins; a hit at 7 s restarts the wait. 3. Add quietFor to the foe. 4. Heal 5 per second (HEAL in data/index.ts: below 35 percent, wait 8 s, rate 5, cap 60) while quietFor over 8; stop at 60 percent; emit heal event once.
Check:  npm run test:one -- "flank: healing needs eight quiet seconds"
Expect: 1 pass, 0 fail
If stuck: Rate 5 and cap 60 percent are our choices.
Criteria: F2.3

### S014.08  Time how long he stays ducked   [STD] [T1]
Goal:   The world counts how long the soldier has stayed ducked in one place.
Read:   src/core2/takecover.ts, src/core2/types.ts, src/core2/ai/flank.ts, src/core2/step.ts
Change: src/core2/ai/flank.ts, src/core2/step.ts, test/core2/flank.test.ts
Do:     1. Write the test "flank: ducked time counts and resets": run whole step2 loops; do not call the functions directly. 2. Cases: with no foe, ducked 6.5 s reads 6.5, the same with two flank foes; peek under 0.5 s keeps counting; moving over 2 m or standing over 0.5 s resets. 3. Add optional duckedFor and duckedAt to the world in types.ts. 4. Add duckedStep(world, dt) in flank.ts, reading the duck state of takecover.ts. 5. Call it once a step inside the existing ai system of step2.
Check:  npm run test:one -- "flank: ducked time counts and resets"
Expect: 1 pass, 0 fail
If stuck: Without this grace a player could reset by flicking.
Criteria: F2.4

### S014.09  Six seconds behind cover draws a grenade   [STD] [T1]
Goal:   When the soldier stays ducked over 6 seconds, one foe with a grenade in range decides to throw.
Read:   src/core2/ai/flank.ts, docs/v2/ENEMIES.md
Change: src/core2/ai/flank.ts, src/core2/types.ts, src/core2/data/index.ts, test/core2/flank.test.ts
Do:     1. Write the test "flank: one man throws at six seconds": duck the soldier and run whole step2 loops. 2. Cases: at 5.9 s none; at 6.1 s exactly one of two grenadiers within 30 m starts; next throw no sooner than 8 s. 3. Add GRENADES to data/index.ts: golabaaz 3, bandookchi 1 for one in four by seed. 4. At the end of duckedStep, pick the nearest aware holder within 30 m and put throwing {at, until} on him.
Check:  npm run test:one -- "flank: one man throws at six seconds"
Expect: 1 pass, 0 fail
If stuck: Target is where the soldier is ducked, which they last saw.
Criteria: F2.4

### S014.10  The arm goes back first   [STD] [T1]
Goal:   A throw has a visible 1.2 second wind-up and a hit during it drops the grenade at the thrower's feet.
Read:   src/core2/ai/flank.ts, src/core2/damage.ts, src/core2/ai/states.ts
Change: src/core2/ai/flank.ts, test/core2/flank.test.ts
Do:     1. Write the test "flank: a hit in the wind up drops it": release at 1.2 s; hit at 0.6 s: grenade appears at his position with a 3.5 s fuse. 2. Start the throw with startTell(world, foe, "grenade", 1.2) from states.ts; pose throw; release on its act event. 3. Damage or death during wind-up spawns the grenade at him.
Check:  npm run test:one -- "flank: a hit in the wind up drops it"
Expect: 1 pass, 0 fail
If stuck: He is hittable as peeking during the wind-up.
Criteria: F2.4

### S014.11  The grenade flies and warns   [STD] [T1]
Goal:   A thrown grenade lands near the target, shows a danger circle and counts down its fuse.
Read:   docs/v2/GEAR.md, src/core2/types.ts, design2/throwables.json
Change: src/core2/ai/grenade.ts, src/core2/step.ts, test/core2/flank.test.ts, src/core2/data/index.ts
Do:     1. Write the test "flank: the grenade lands and warns" with these cases. 2. Cases: lands within 1.5 m of target after 0.9 s; circle event radius 6; beeps each 0.5 s; fuse 3.5 s from release. 3. Create src/core2/ai/grenade.ts: list of live grenades on the world with flight, fuse and seeded scatter. 4. Emit danger, beep and later boom events; call from the existing fire system of step2. 5. Put fuse 3.5 s, radius 6 m, damage 150 in GRENADE2 in data/index.ts, matching the frag row of design2/throwables.json.
Check:  npm run test:one -- "flank: the grenade lands and warns"
Expect: 1 pass, 0 fail
If stuck: Phase 38 will reuse this for the player's throws; keep it thrower-neutral.
Criteria: F2.4

### S014.12  The blast hurts by distance and cover   [STD] [T1]
Goal:   The burst does 150 damage at the centre falling to zero at 6 metres, stopped by hard cover.
Read:   src/core2/ai/grenade.ts, src/core2/damage.ts, src/core2/los.ts
Change: src/core2/ai/grenade.ts, src/core2/damage.ts, test/core2/flank.test.ts
Do:     1. Write the test "flank: blast falls off and cover stops it" with these cases. 2. Cases: raw 150 at 0 m, 75 at 3 m, 0 at 6 m; behind sandbags 0; emits noise radius 150. 3. Read GRENADE2; apply to soldier and foes through damage.ts; soldier damage also scales by difficulty. 4. Line of sight from blast point at 0.3 m height.
Check:  npm run test:one -- "flank: blast falls off and cover stops it"
Expect: 1 pass, 0 fail
If stuck: Difficulty already applies to hits by a foe, from phase 7.
Criteria: F2.4

### S014.13  No grenade means a push   [STD] [T1]
Goal:   When nobody holds a grenade, two foes advance on the ducked soldier instead.
Read:   src/core2/ai/flank.ts, src/core2/ai/combat.ts
Change: src/core2/ai/flank.ts, src/core2/ai/combat.ts, test/core2/flank.test.ts
Do:     1. Write the test "flank: empty hands push" through whole step2 loops: ducked 6.1 s, no grenades: the two nearest line foes move to spots within 8 m from different bearings. 2. Start the push from duckedStep in flank.ts when no grenade holder is in range. 3. Add push to the combat sub-state, using coverSpots nearer the soldier. 4. Bearings must differ by 40 degrees or more.
Check:  npm run test:one -- "flank: empty hands push"
Expect: 1 pass, 0 fail
If stuck: Once per ducked spell.
Criteria: F2.4

### S014.14  Notice rounds passing close   [STD] [T1]
Goal:   Every round passing within 1.5 metres of a fighter is reported to that fighter.
Read:   src/core2/fire.ts, src/core/geom.ts, src/core2/types.ts
Change: src/core2/suppress.ts, src/core2/types.ts, test/core2/suppress.test.ts
Do:     1. Write the test "suppress: near rounds are counted": shot line passing 1.4 m: counted; 1.6 m: not; a wall before the point: not; the shooter himself: not. 2. nearRounds(world): for each shot event use segDist from src/core/geom.ts between muzzle and impact. 3. Cover hit earlier on the line ends the segment there.
Check:  npm run test:one -- "suppress: near rounds are counted"
Expect: 1 pass, 0 fail
If stuck: A shot event without an impact point needs one added in fire.ts.
Criteria: E9.1, E9.2

### S014.15  Suppression rises and drains   [STD] [T1]
Goal:   Each fighter has a suppression value that rises with near rounds and empties 2 seconds after they stop.
Read:   src/core2/suppress.ts
Change: src/core2/suppress.ts, src/core2/step.ts, test/core2/suppress.test.ts, src/core2/data/index.ts
Do:     1. Write the test "suppress: drains in two seconds" through step2 with real shot events: four near rounds give 0.8; suppressed from 0.6; 1 s after the last it is half; at 2 s it is 0. 2. Add suppression (0 to 1) to foes and soldier: +0.2 per round, capped 1. 3. Linear drain from the last value over 2 s after the last round; call inside the existing damage system of step2. 4. Keep 1.5 m, 0.2 a round, 0.6 and 2 s in SUPPRESS in data/index.ts.
Check:  npm run test:one -- "suppress: drains in two seconds"
Expect: 1 pass, 0 fail
If stuck: Keep the value and time at last round; derive the drain.
Criteria: E9.3

### S014.16  A suppressed man shoots worse, stays down   [STD] [T1]
Goal:   A suppressed foe has half accuracy and does not rise from cover.
Read:   src/core2/ai/combat.ts, src/core2/suppress.ts
Change: src/core2/ai/combat.ts, src/core2/suppress.ts, test/core2/suppress.test.ts
Do:     1. Write the test "suppress: pinned foe halves accuracy and waits": chance 0.396 becomes 0.198; while 0.6 or more he stays down; he rises within 1.6 s after it falls. 2. Multiply enemy chance by 0.5 when suppressed. 3. In the peek cycle hold down while suppressed; an up man ducks at once.
Check:  npm run test:one -- "suppress: pinned foe halves accuracy and waits"
Expect: 1 pass, 0 fail
If stuck: Holding down must not block fall back or grenade flight from it.
Criteria: E9.1

### S014.17  Pinned men turn slowly   [STD] [T1]
Goal:   Foes turn at a limited rate, halved when suppressed, so they are easier to flank.
Read:   src/core2/ai/combat.ts, docs/v2/ENEMIES.md, src/core2/data/index.ts
Change: src/core2/ai/combat.ts, src/core2/suppress.ts, src/core2/data/index.ts, test/core2/suppress.test.ts
Do:     1. Write the test "suppress: a pinned man is slow to turn": turning 180 degrees: 0.75 s normally at 240 per second, 1.5 s suppressed; machine-gun 3 s at 60. 2. Add turn rate to archetypes: 240 degrees a second, machinegun 60. 3. All combat facing goes through turnToward; he cannot fire until within 10 degrees.
Check:  npm run test:one -- "suppress: a pinned man is slow to turn"
Expect: 1 pass, 0 fail
If stuck: Senses cone uses the current facing.
Criteria: E9.4

### S014.18  Belt guns pin twice as hard   [STD] [T1]
Goal:   Near rounds from the MMG count double for foes and for the soldier.
Read:   src/core2/data/weapons.ts, src/core2/suppress.ts
Change: src/core2/suppress.ts, test/core2/suppress.test.ts, src/core2/data/index.ts
Do:     1. Write the test "suppress: the mmg counts double": two MMG near rounds give 0.8; two AK rounds give 0.4. 2. Weight by the shot's weapon id: lmg 2, others 1. 3. Apply the weight in the one place that raises suppression, so both sides get it. 4. Assert both: two MMG rounds give a foe 0.8 and give the soldier 0.8.
Check:  npm run test:one -- "suppress: the mmg counts double"
Expect: 1 pass, 0 fail
If stuck: Keep the weight in SUPPRESS in data/index.ts.
Criteria: E9.1, E9.2

### S014.19  Enemy fire shakes your aim   [STD] [T1]
Goal:   Near enemy rounds raise the soldier's bloom and send an edge-effect event with a side.
Read:   src/core2/aim.ts, src/core2/suppress.ts, src/core2/types.ts
Change: src/core2/suppress.ts, src/core2/aim.ts, test/core2/suppress.test.ts, src/core2/data/index.ts
Do:     1. Write the test "suppress: near fire blooms the soldier": each near AK round adds 0.05 bloom, MMG 0.1; event bearing is radians from facing: 0 ahead, positive right (clockwise). 2. Add event suppressed {strength, bearing}; bearing is shooter angle minus facing, wrapped to -pi..pi. 3. Feed the added bloom into the existing bloom of src/core2/aim.ts so recovery applies. 4. Add bloom 0.05 to SUPPRESS in data/index.ts.
Check:  npm run test:one -- "suppress: near fire blooms the soldier"
Expect: 1 pass, 0 fail
If stuck: Cap bloom where aim.ts caps it.
Criteria: E9.2

### S014.20  Screen edge value for the HUD   [STD] [T1]
Goal:   A pure function turns suppression events into edge darkness that fades within 2 seconds.
Read:   src/core2/suppress.ts, src/app2/layout.ts
Change: src/app2/edge.ts, test/app2/suppress.test.ts
Do:     1. Write the test "suppress: the screen edge darkens and clears": strength 1, bearing 0: top 0.6, others 0.2; bearing +pi/2: right 0.6; -pi/2: left; pi: bottom. 2. Cases: alpha is half at 1 s and 0 at 2 s; strength 0 gives all four 0. 3. Add edgeShade(strength, bearing, age) in src/app2/edge.ts returning {top, right, bottom, left}. 4. bearing is the suppressed event's: radians from facing, 0 drawn at the top, positive to the right; take the nearest of the four sides.
Check:  npm run test:one -- "suppress: the screen edge darkens and clears"
Expect: 1 pass, 0 fail
If stuck: Phase 19 draws it; no canvas here.
Criteria: E9.2

### S014.21  Test player dodges and pins   [STD] [T1]
Goal:   The test player leaves a grenade circle and keeps cover while suppressed.
Read:   src/core2/bot2.ts, src/core2/ai/grenade.ts, src/core2/suppress.ts
Change: src/core2/bot2.ts, test/core2/flank.test.ts
Do:     1. Write the test "flank: the bot leaves the circle": danger 6 m around the bot: within 2 s he is over 6 m away; suppressed: he stays ducked. 2. bot2 reads danger events and runs directly away, sprinting. 3. While his suppression is 0.6 or more he does not peek.
Check:  npm run test:one -- "flank: the bot leaves the circle"
Expect: 1 pass, 0 fail
If stuck: Use the roll if he has 35 stamina and less than 1.5 s.

### S014.22  Watch a flank happen   [MAX] [T5]
Goal:   An arena and frame sheet show a rusher leaving the front arc and arriving from the side.
Read:   tools/arena-draw.ts, tools/arena.ts, src/core2/ai/flank.ts
Change: tools/arenas/flank.ts, tools/arena.ts, tools/arena-draw.ts
Do:     1. Arena "flank": soldier in cover facing north, one bandookchi ahead, one dhaava 25 m ahead, 40 seeds. 2. Print each seed's arrival bearing; fail if inside 60 degrees of the soldier's facing in more than 2 seeds. 3. With --sheet draw the arc and path in 12 frames. 4. End with "arena None: OK checked N", N counting seeds with an arrival; print FAIL if N is under 40.
Check:  WATCH: node tools/arena.ts flank --sheet; the dhaava swings wide of the drawn front arc, never crosses it, and fires from the side.
Expect: arena None: OK checked 40 or more
If stuck: If he cuts the arc, raise the arc cost.
Criteria: F2.2

### S014.23  Arena for pressure numbers   [STD] [T4]
Goal:   One arena proves grenade timing, retreat and suppression numbers in full fights.
Read:   tools/arena.ts, src/core2/suppress.ts, src/core2/ai/flank.ts
Change: tools/arenas/pressure.ts, tools/arena.ts
Do:     1. Arena "pressure", 40 seeds: ducked soldier, golabaaz at 20 m. Fail unless first wind-up starts at 6.0 to 6.2 s. 2. Shoot the man to 30 health: fail unless he ends farther off. 3. Fire past him then stop: fail unless suppression is 0 after 2.0 to 2.1 s. 4. End with "arena pressure: OK checked N", N counting seed cases; print FAIL if N is under 120.
Check:  npm run arena -- pressure
Expect: arena pressure: OK checked 120 or more
If stuck: Run whole step2 loops; do not call the functions directly.
Criteria: F2.3, F2.4, E9.3

### S014.24  Put grenades and suppression into replays   [STD] [T1]
Goal:   Changing suppression, grenades carried, live grenades or ducked time changes the world fingerprint, so replays notice it.
Read:   src/core2/fingerprint.ts, test/core2/fingerprint.test.ts
Change: src/core2/fingerprint.ts, test/core2/fingerprint.test.ts, test/golden2.json
Do:     1. Write the test "fingerprint: suppression and grenades count": two equal worlds differ only in suppression, grenades carried, live grenades or ducked time, one field at a time; each gives another fingerprint. 2. Add those fields to src/core2/fingerprint.ts, iterating in id order, numbers rounded to 0.01. 3. Run npm run golden2, note which runs moved and why, then rewrite test/golden2.json with UPDATE_GOLDEN=1. 4. Run npm run golden2 twice without the variable.
Check:  npm run test:one -- "fingerprint: suppression and grenades count"
Expect: 1 pass, 0 fail
If stuck: Two runs of one seed that differ mean state outside the world. Fix that before recording.

### S014.25  Phase gate: Ladne ka dhang: gherna aur dabaav   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S014/spec.md, specs/S014/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S014/tasks.md, docs/v2/SCORE.md, specs/S014/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
