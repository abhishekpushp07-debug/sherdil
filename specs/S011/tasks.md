# S011 Dushman ki aankh aur kaan: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S011.01 [STD] [T1] Put the sight numbers in code
- [ ] S011.02 [STD] [T1] Time to notice by distance
- [ ] S011.03 [STD] [T1] Stance and movement change noticing time
- [ ] S011.04 [STD] [T1] One typed enemy table
- [ ] S011.05 [STD] [T1] Fill only when he can be seen
- [ ] S011.06 [STD] [T1] A moving man is noticed sooner
- [ ] S011.07 [STD] [T1] Awareness fills while in view
- [ ] S011.08 [STD] [T1] Awareness drains out of view
- [ ] S011.09 [STD] [T1] Say when a threshold is crossed
- [ ] S011.10 [STD] [T1] Nothing is noticed at once beyond 6 m
- [ ] S011.11 [STD] [T1] Lying still in grass hides him
- [ ] S011.12 [STD] [T1] Run the senses every tick
- [ ] S011.13 [STD] [T1] Footstep noise by stance, gait and ground
- [ ] S011.14 [STD] [T1] Noise radius for every other action
- [ ] S011.15 [STD] [T1] Reloading, rolling and picking up are loud
- [ ] S011.16 [STD] [T1] Foes hear the place, not the man
- [ ] S011.17 [STD] [T1] A heard noise raises attention
- [ ] S011.18 [STD] [T1] Hear after every noise is made
- [ ] S011.19 [STD] [T1] Put hearing and sight into replays
- [ ] S011.20 [MAX] [T4] Arena tool with the sight grid
- [ ] S011.21 [MAX] [T4] Arena for who hears what
- [ ] S011.22 [MAX] [T5] Draw cones, meters and noise rings
- [ ] S011.23 [MAX] [T4] Test player keeps low near the unaware
- [ ] S011.24 [MAX] [T4] Sixty watchers stay cheap
- [ ] S011.25 [STD] [T2] Phase gate: Dushman ki aankh aur kaan

### S011.01  Put the sight numbers in code   [STD] [T1]
Goal:   Notice-time points, movement factors, thresholds and the concealed limit exist as typed data.
Read:   docs/v2/SENSES.md, src/core2/data/index.ts, src/core/rng.ts, src/core/geom.ts
Change: src/core2/data/senses.ts, test/core2/senses.test.ts
Do:     1. Write the test "senses: table holds the design numbers" with these cases. 2. Cases: detect points 10 m 0.4 s, 30 m 1.2 s, range 3.0 s; walk .8, run .5, sprint .3; thresholds 35, 70, 100; concealed limit 8 m. 3. Create src/core2/data/senses.ts with these numbers, typed and readonly; no JSON import. 4. Stance factors are already STANCE2 in src/core2/data/index.ts (time x1, x2, x4). Do not copy them.
Check:  npm run test:one -- "senses: table holds the design numbers"
Expect: 1 pass, 0 fail
If stuck: src/core2 may import only itself, src/core/rng.ts and src/core/geom.ts.
Criteria: C1.3

### S011.02  Time to notice by distance   [STD] [T1]
Goal:   A pure function gives the seconds to fully notice a soldier at any distance within a foe's range.
Read:   docs/v2/SENSES.md, src/core2/data/senses.ts
Change: src/core2/ai/senses.ts, test/core2/senses.test.ts
Do:     1. Write the test "senses: detect time follows the distance curve" with these cases. 2. Cases: range 45: 0 m gives 0.2, 10 gives 0.4, 30 gives 1.2, 45 gives 3.0, 20 gives 0.8, 46 gives Infinity. 3. Add detectSeconds(metres, range) to src/core2/ai/senses.ts: straight lines between the points. 4. For range 220 the last line runs 30 m to 220 m; for range 35 it runs 30 to 35.
Check:  npm run test:one -- "senses: detect time follows the distance curve"
Expect: 1 pass, 0 fail
If stuck: The 0.2 s at 0 m is our choice so nothing is instant; keep it.
Criteria: C1.2, C1.3

### S011.03  Stance and movement change noticing time   [STD] [T1]
Goal:   Stance and movement scale the notice time exactly as the design says.
Read:   src/core2/data/index.ts, src/core2/data/senses.ts, src/core2/ai/senses.ts
Change: src/core2/ai/senses.ts, test/core2/senses.test.ts
Do:     1. Write the test "senses: stance and movement scale the time": at 10 m still: stand 0.4, crouch 0.8, prone 1.6 s; standing walk 0.32, run 0.2, sprint 0.12 s. 2. Add noticeSeconds(metres, range, stance, movement): detectSeconds x the STANCE2 notice factor x the movement factor. 3. Movement is a union: still, walk, run, sprint. Switch on it with assertNever for the default.
Check:  npm run test:one -- "senses: stance and movement scale the time"
Expect: 1 pass, 0 fail
If stuck: Crouch-walking counts as walk for time; the stance factor already slows it.
Criteria: C1.3

### S011.04  One typed enemy table   [STD] [T1]
Goal:   All twelve enemy kinds have their design numbers in one typed table that sight and health read.
Read:   design2/enemies.json, src/core2/data/index.ts, src/core2/vision.ts
Change: src/core2/data/index.ts, src/core2/vision.ts, test/core2/foes.test.ts
Do:     1. Write the test "foes: one table equals the design" with these cases. 2. Cases: twelve rows match design2/enemies.json in hp, vest, weapon, skill, react, vision, cone, speed, squad; a nishanchi in clear day sees a standing soldier at 200 m. 3. In src/core2/data/index.ts export type FoeKind and FOES2: one readonly row per id with those nine fields. 4. Replace the phase 2 foe health table and the foe ranges and cones of vision.ts with FOES2 reads; delete their own numbers.
Check:  npm run test:one -- "foes: one table equals the design"
Expect: 1 pass, 0 fail
If stuck: Only bandookchi, pehredar and bhaari had ranges before; the other nine come from FOES2.

### S011.05  Fill only when he can be seen   [STD] [T1]
Goal:   A foe's notice time is finite only when cone, range, light and cover let him see the soldier.
Read:   src/core2/vision.ts, src/core2/ai/senses.ts, src/core2/data/index.ts
Change: src/core2/ai/senses.ts, test/core2/senses.test.ts
Do:     1. Write the test "senses: walls cone and night stop the fill" with these cases. 2. Cases: bandookchi facing him at 20 m: 0.8 s; infinite behind a wall, high cover, low cover while crouched, or 60 degrees off; night at 30 m infinite, 3. Cases: beside a lamp finite. 4. Add noticeTime(world, foe): Infinity unless canSee of src/core2/vision.ts is true, else noticeSeconds with FOES2 vision as range. 5. Do not write a second cone, range or cover test.
Check:  npm run test:one -- "senses: walls cone and night stop the fill"
Expect: 1 pass, 0 fail
If stuck: canSee already applies weather, lamps and stance range. Low cover is 1.0 m, high 2.2 m.
Criteria: C1.1, C1.3

### S011.06  A moving man is noticed sooner   [STD] [T1]
Goal:   The notice time uses how the soldier is moving now.
Read:   src/core2/ai/senses.ts, src/core2/move.ts, src/core2/types.ts
Change: src/core2/ai/senses.ts, test/core2/senses.test.ts
Do:     1. Write the test "senses: the soldier gait changes the notice time" with these cases. 2. Cases: bandookchi facing him at 30 m: still 1.2 s, walking 0.96, running 0.6, sprinting 0.36, from the soldier's own gait field. 3. noticeTime reads soldier.gait (still, walk, run, sprint) and passes it to noticeSeconds.
Check:  npm run test:one -- "senses: the soldier gait changes the notice time"
Expect: 1 pass, 0 fail
If stuck: gait is set by phase 3 in move.ts; do not work it out from positions.
Criteria: C1.3

### S011.07  Awareness fills while in view   [STD] [T1]
Goal:   Each foe carries an awareness number from 0 to 100 that fills by the notice time while he sees the soldier.
Read:   src/core2/types.ts, src/core2/ai/senses.ts
Change: src/core2/types.ts, src/core2/ai/senses.ts, test/core2/senses.test.ts
Do:     1. Write the test "senses: awareness fills in the table time" with these cases. 2. Cases: standing still at 30 m in day: awareness is under 100 after 1.1 s and 100 after 1.2 s of 30 Hz steps. 3. Add to the Foe type: aware (0 to 100), unseenFor (seconds), heard ({pos, tick, loud} or null, loud = noise radius in metres), lastSeen (point or null). 4. Add senseStep(world, foe, dt): when noticeTime is finite, add 100 x dt / noticeTime and set lastSeen. 5. Clamp at 100.
Check:  npm run test:one -- "senses: awareness fills in the table time"
Expect: 1 pass, 0 fail
If stuck: Keep the numbers as floats; compare with a tolerance of one tick.
Criteria: C1.2

### S011.08  Awareness drains out of view   [STD] [T1]
Goal:   Awareness drains after the soldier leaves view and never falls below the foe's base level.
Read:   src/core2/types.ts, src/core2/ai/senses.ts, src/core2/data/senses.ts
Change: src/core2/types.ts, src/core2/ai/senses.ts, src/core2/data/senses.ts, test/core2/senses.test.ts
Do:     1. Write the test "senses: awareness drains after he breaks view": at 80, unseen: still 80 at 1.5 s, 50 at 3.5 s; with base 20 it stops at 20. 2. Add base (default 0) to the Foe type and decay delay 1.5 s, rate 15 per second to the senses data. 3. In senseStep, count unseenFor and drain only after the delay, down to base.
Check:  npm run test:one -- "senses: awareness drains after he breaks view"
Expect: 1 pass, 0 fail
If stuck: unseenFor resets to 0 on any tick the foe sees him.
Criteria: C1.2

### S011.09  Say when a threshold is crossed   [STD] [T1]
Goal:   Crossing 35, 70 or 100 upward emits one event naming the foe and the level.
Read:   src/core2/types.ts, src/core2/ai/senses.ts
Change: src/core2/types.ts, src/core2/ai/senses.ts, test/core2/senses.test.ts
Do:     1. Write the test "senses: each threshold speaks once": a foe watching at 30 m emits suspicious, alert, seen once each in that order; staying at 100 emits nothing more. 2. Add a notice event to Event2: foe id, level suspicious, alert or seen, and the soldier's position at that tick. 3. Emit it from senseStep only on the tick the value crosses the threshold upward.
Check:  npm run test:one -- "senses: each threshold speaks once"
Expect: 1 pass, 0 fail
If stuck: Draining and rising again may emit again; that is wanted.
Criteria: C1.2

### S011.10  Nothing is noticed at once beyond 6 m   [STD] [T1]
Goal:   No stance, movement or light lets a foe beyond 6 m reach full awareness in under 0.2 seconds.
Read:   src/core2/ai/senses.ts, src/core2/data/senses.ts
Change: src/core2/ai/senses.ts, test/core2/senses.test.ts
Do:     1. Write the test "senses: detection is never instant beyond six metres": loop distances 6.5 to 45 by 0.5, all stances, movements and lights: every noticeSeconds is at least 0.2. 2. Add a floor of 0.2 s to noticeSeconds beyond 6 m. 3. Keep table cases unchanged; sprinting at 10 m becomes 0.2 s, so update that expectation in the stance test.
Check:  npm run test:one -- "senses: detection is never instant beyond six metres"
Expect: 1 pass, 0 fail
If stuck: The stance test expects 0.12 s for sprint at 10 m; change it to 0.2.
Criteria: C1.2

### S011.11  Lying still in grass hides him   [STD] [T1]
Goal:   A prone, still, concealed soldier cannot be noticed from more than 8 metres.
Read:   docs/v2/SENSES.md, src/core2/types.ts, src/core2/ai/senses.ts
Change: src/core2/types.ts, src/core2/ai/senses.ts, test/core2/senses.test.ts
Do:     1. Write the test "senses: prone and concealed is unseen past eight metres": concealed prone still: 9 m never fills, 7 m fills; the same while crawling at 9 m fills. 2. Add a concealed flag to the Soldier type, default false; later gear and ground set it. 3. In noticeTime return Infinity when prone, still, concealed and farther than 8 m.
Check:  npm run test:one -- "senses: prone and concealed is unseen past eight metres"
Expect: 1 pass, 0 fail
If stuck: Do not invent grass or cloak here; the flag is the only input.
Criteria: C1.3

### S011.12  Run the senses every tick   [STD] [T1]
Goal:   Stepping the world fills a watching foe's awareness.
Read:   src/core2/step.ts, src/core2/ai/senses.ts, docs/v2/ORDER.md
Change: src/core2/step.ts, test/core2/senses.test.ts
Do:     1. Write the test "senses: stepping the world fills a watching foe": step a small inline scenario 60 ticks: the facing foe is at 100, the one facing away at 0. 2. Call senseStep for each living foe inside the existing senses system of step2, beside the visible list. 3. Do not add or reorder systems.
Check:  npm run test:one -- "senses: stepping the world fills a watching foe"
Expect: 1 pass, 0 fail
If stuck: Dead foes are skipped. The system names in docs/v2/ORDER.md stay as they are.

### S011.13  Footstep noise by stance, gait and ground   [STD] [T1]
Goal:   One function gives the footstep radius for stance, gait and surface, and walking uses it.
Read:   src/core2/data/index.ts, src/core2/move.ts
Change: src/core2/noise.ts, src/core2/move.ts, test/core2/noise.test.ts
Do:     1. Write the test "noise: footsteps scale with stance and surface" with these cases. 2. Cases: walk 6, run 14, sprint 20, crouch 2.5, prone 1; snow x1.2, wood x1.5, grass x0.8, ground x1; still 0; crouch walking on wood emits step radius 3.75. 3. Create src/core2/noise.ts with stepRadius(stance, gait, surface) reading NOISE2 and SURFACE_NOISE from data/index.ts. 4. Make the step event in move.ts take its radius from stepRadius. Add no second noise table.
Check:  npm run test:one -- "noise: footsteps scale with stance and surface"
Expect: 1 pass, 0 fail
If stuck: Surfaces are ground, snow, wood, grass. Crouch and prone use their own NOISE2 entry whatever the gait.
Criteria: C2.1

### S011.14  Noise radius for every other action   [STD] [T1]
Goal:   Blasts, doors, containers, glass, stones, reloads, rolls and pickups each have a radius.
Read:   docs/v2/SENSES.md, src/core2/noise.ts
Change: src/core2/noise.ts, test/core2/noise.test.ts
Do:     1. Write the test "noise: every other action has a radius" with these cases. 2. Cases: blast 150; door quiet 4, kicked 25; container clamped 8 to 15; glass 20; stone 12; reload 5; roll 14; pickup 8. 3. Add a Sound union of these actions and soundRadius(sound) to src/core2/noise.ts, with assertNever.
Check:  npm run test:one -- "noise: every other action has a radius"
Expect: 1 pass, 0 fail
If stuck: Gunshots are already noise events with the weapon radius. Reload 5, roll 14, pickup 8 are our choices.
Criteria: C2.1

### S011.15  Reloading, rolling and picking up are loud   [STD] [T1]
Goal:   Reload, roll and pickup each emit one noise event at the soldier.
Read:   src/core2/reload.ts, src/core2/roll.ts, src/core2/inventory.ts, src/core2/noise.ts
Change: src/core2/reload.ts, src/core2/roll.ts, src/core2/inventory.ts, test/core2/noise.test.ts
Do:     1. Write the test "noise: reload roll and pickup are heard events" with these cases. 2. Cases: through step2: one reload start gives one noise of radius 5, one roll 14, one pickup 8, each at the soldier. 3. In each file emit the {type:"noise"} event that fire.ts already uses, with the radius from soundRadius. 4. Emit once per action, not once per tick.
Check:  npm run test:one -- "noise: reload roll and pickup are heard events"
Expect: 1 pass, 0 fail
If stuck: The noise event carries pos and radius; reuse its shape.
Criteria: C2.1

### S011.16  Foes hear the place, not the man   [STD] [T1]
Goal:   A foe inside a noise radius remembers where the noise was, even after the soldier has moved.
Read:   src/core2/types.ts, src/core2/noise.ts, src/core2/ai/senses.ts
Change: src/core2/ai/senses.ts, test/core2/noise.test.ts
Do:     1. Write the test "noise: heard memory keeps the noise spot" with these cases. 2. Cases: noise radius 80 at (10,10): foe 70 m away stores (10,10); 90 m stores nothing; soldier moves, memory stays; a noise marked by a foe is ignored. 3. loud is a number, the noise radius in metres (rifle 80, walk 6); add optional by (foe id) to noise events in types.ts. 4. Add hearStep(world): for this tick's step and noise events without by, set heard on every living foe within radius. 5. The larger radius wins within one tick.
Check:  npm run test:one -- "noise: heard memory keeps the noise spot"
Expect: 1 pass, 0 fail
If stuck: Copy the event point, never the soldier's position.
Criteria: C2.2

### S011.17  A heard noise raises attention   [STD] [T1]
Goal:   Hearing lifts a foe to suspicious, and a shot or blast lifts him to alert, without ever to seen.
Read:   src/core2/ai/senses.ts, src/core2/data/senses.ts
Change: src/core2/ai/senses.ts, src/core2/data/senses.ts, test/core2/noise.test.ts
Do:     1. Write the test "noise: hearing raises awareness to the right floor" with these cases. 2. Cases: a step noise sets aware to at least 35; a shot or blast at least 70; from 90 it stays 90; no noise gives 100. 3. Add the two floors to the senses data. 4. In hearStep raise aware to the floor, reset unseenFor, and emit the notice event for a crossed threshold.
Check:  npm run test:one -- "noise: hearing raises awareness to the right floor"
Expect: 1 pass, 0 fail
If stuck: heard.loud is the noise radius in metres: 40 or more gives floor 70, less gives floor 35.
Criteria: C2.2

### S011.18  Hear after every noise is made   [STD] [T1]
Goal:   Noises from this tick's steps and shots are heard in the same tick.
Read:   src/core2/step.ts, src/core2/ai/senses.ts, docs/v2/ORDER.md
Change: src/core2/step.ts, docs/v2/ORDER.md, test/core2/noise.test.ts
Do:     1. Write the test "noise: a real shot is heard the same tick" with these cases. 2. Cases: through step2: soldier auto-fires at one foe; a second facing away 70 m off has heard at the shooter's spot that tick. 3. Add a system named hear just before end in SYSTEMS, calling hearStep. 4. Add the same line to docs/v2/ORDER.md; the phase 2 order test compares the two.
Check:  npm run test:one -- "noise: a real shot is heard the same tick"
Expect: 1 pass, 0 fail
If stuck: Events are cleared at the start of a tick, so hearing must run after fire.
Criteria: C2.2

### S011.19  Put hearing and sight into replays   [STD] [T1]
Goal:   Changing aware, heard or lastSeen of a foe changes the world fingerprint, so replays notice it.
Read:   src/core2/fingerprint.ts, test/core2/fingerprint.test.ts
Change: src/core2/fingerprint.ts, test/core2/fingerprint.test.ts, test/golden2.json
Do:     1. Write the test "fingerprint: awareness and heard count": two equal worlds differ only in aware, heard or lastSeen of a foe, one field at a time; each gives another fingerprint. 2. Add those fields to src/core2/fingerprint.ts, iterating in id order, numbers rounded to 0.01. 3. Run npm run golden2, note which runs moved and why, then rewrite test/golden2.json with UPDATE_GOLDEN=1. 4. Run npm run golden2 twice without the variable.
Check:  npm run test:one -- "fingerprint: awareness and heard count"
Expect: 1 pass, 0 fail
If stuck: Two runs of one seed that differ mean state outside the world. Fix that before recording.

### S011.20  Arena tool with the sight grid   [MAX] [T4]
Goal:   A command places a foe and the soldier at set distances and prints the measured notice time beside the design time.
Read:   docs/v2/SENSES.md, src/core2/ai/senses.ts, src/core2/world.ts, src/core2/step.ts
Change: tools/arena.ts, tools/arenas/senses.ts, package.json
Do:     1. Create tools/arena.ts: a registry of arenas returning lines, failures and a checked count; zero checked is failure; add script "arena" to package.json. 2. Arena "senses": distances 10, 20, 30, 45; stances; day, night. Place one bandookchi facing him; step until aware 100. 3. Print distance, stance, light, measured s, design s; fail if they differ over 0.07 s. 4. Design day standing: 0.4, 0.8, 1.2, 3.0; crouched x2 inside 33.75 m; night range 22.5, beyond it never. 5. Last line "arena senses: OK checked N", N counting measured rows; a run with N under 12 is FAIL.
Check:  npm run arena -- senses
Expect: arena senses: OK checked 12 or more
If stuck: Measure with step2, not by calling noticeSeconds, or the arena proves nothing.
Criteria: C1.2, C1.3

### S011.21  Arena for who hears what   [MAX] [T4]
Goal:   An arena shows that each action is heard exactly inside its radius and foes remember the noise point.
Read:   src/core2/noise.ts, tools/arena.ts, docs/v2/SENSES.md
Change: tools/arenas/noise.ts, tools/arena.ts
Do:     1. Arena "noise": foes facing away at 1, 5, 10, 18, 40, 75, 100 m from the soldier. 2. Run one action each: crouch-walk, walk, run, sprint, reload, INSAS shot. Print which foes heard. 3. Fail unless hearers are exactly those within 2.5, 6, 14, 20, 5 and 80 m. 4. Then move him 30 m and fail if any remembered point moved. 5. End with "arena noise: OK checked N", N counting actions tried; print FAIL if N is under 6.
Check:  npm run arena -- noise
Expect: arena noise: OK checked 6 or more
If stuck: Footsteps move him during the action; measure distance from each noise event point.
Criteria: C2.1, C2.2

### S011.22  Draw cones, meters and noise rings   [MAX] [T5]
Goal:   A debug picture shows every foe's cone cut by cover, his meter, and the last noise ring.
Read:   tools/arena.ts, src/core2/ai/senses.ts, src/core2/vision.ts, src/core2/los.ts
Change: tools/arena-draw.ts, tools/arena.ts, tools/arenas/senses.ts
Do:     1. Create tools/arena-draw.ts using @napi-rs/canvas: top-down, 8 px per metre, cover by height shade, soldier, foes. 2. Cast 60 rays per cone and stop each at cover; colour by level: grey, yellow 35, orange 70, red 100. 3. Draw the aware number over each foe and noise events as rings. 4. Add flag --picture: arena "senses" writes out/arena/senses.png with three foes, one wall, one noise.
Check:  SEE: npm run arena -- senses --picture; three cones are drawn, one stops at the wall leaving a bare patch behind it, each foe has a number above, exactly one noise ring.
Expect: png with cones, shadow, numbers, ring
If stuck: Canvas y grows downward like the world; do not flip.
Criteria: C1.1

### S011.23  Test player keeps low near the unaware   [MAX] [T4]
Goal:   The test player crouches when an unaware foe is near, and is noticed later for it.
Read:   src/core2/bot2.ts, tools/arena.ts, src/core2/ai/senses.ts
Change: src/core2/bot2.ts, tools/arenas/sneak.ts, tools/arena.ts
Do:     1. In bot2 crouch while some living foe is within 40 m and every foe has aware under 100. 2. Arena "sneak": soldier walks past a sentry 25 m away, once by bot2 and once upright. 3. Print peak awareness and seconds to 35 for both. 4. Fail unless the upright run reaches 35, and the bot run reaches it 1.5 times later or never. 5. End with "arena sneak: OK checked N", N counting runs; print FAIL if N is under 2.
Check:  npm run arena -- sneak
Expect: arena sneak: OK checked 2 or more
If stuck: Do not let the bot read lastSeen or heard; only aware and positions.

### S011.24  Sixty watchers stay cheap   [MAX] [T4]
Goal:   Sensing for 60 foes among 200 cover pieces costs under 1.5 ms a step.
Read:   src/core2/ai/senses.ts, src/core2/vision.ts, tools/bench2.ts
Change: tools/arenas/load.ts, tools/arena.ts, src/core2/ai/senses.ts
Do:     1. Arena "sense-load": 60 foes facing the soldier within range, 200 cover pieces, 900 steps, seed 1. 2. Time only sense and hearing calls; print mean, p99 ms and foes whose aware rose. 3. Fail if mean exceeds 1.5 ms; if slow, test sight every third tick, adding three ticks' fill. 4. End with "arena sense-load: OK checked N", N counting foes whose aware rose; print FAIL if N is under 20.
Check:  npm run arena -- sense-load
Expect: arena sense-load: OK checked 20 or more
If stuck: Staggering must keep arena senses within 0.1 s; rerun it after.

### S011.25  Phase gate: Dushman ki aankh aur kaan   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S011/spec.md, specs/S011/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S011/tasks.md, docs/v2/SCORE.md, specs/S011/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
