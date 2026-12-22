Converged 2026-12-22

# S005 Nishana aur apne-aap goli: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [x] S005.01 [STD] [T1] Put twelve weapons in data
- [x] S005.02 [STD] [T1] List each weapon's fire modes (repaired)
- [x] S005.03 [STD] [T1] Cut hit chance with range (repaired)
- [x] S005.04 [STD] [T1] Raise chance by lying low (repaired)
- [x] S005.05 [STD] [T1] Cut chance on hidden targets (repaired)
- [x] S005.06 [MAX] [T1] Join the terms into one chance (repaired)
- [x] S005.26 [STD] [T1] Track resolved soldier velocity for aim
- [x] S005.27 [STD] [T1] Keep optional fire mode controls in replays
- [x] S005.07 [STD] [T1] Give the soldier a gun in hand
- [x] S005.08 [MAX] [T1] Grow and recover bloom (repaired)
- [x] S005.09 [STD] [T1] Settle before the first shot
- [x] S005.10 [MAX] [T1] Fire single, burst and auto
- [x] S005.11 [STD] [T1] Change fire mode from input
- [x] S005.12 [MAX] [T1] Choose the target by threat
- [x] S005.28 [STD] [T1] Isolate the manual aim settling fixture
- [x] S005.13 [STD] [T1] Tap to set the target (repaired)
- [x] S005.14 [MAX] [T1] Fire by himself when ready
- [x] S005.15 [STD] [T1] Hold all fire on goli roko
- [x] S005.16 [MAX] [T1] Roll seeded dice for hits (repaired)
- [x] S005.17 [STD] [T1] Let cover take the shot
- [x] S005.18 [STD] [T1] Make every shot audible
- [x] S005.29 [STD] [T1] Isolate movement events from live firing
- [x] S005.19 [MAX] [T1] Measure hit rate and kill time
- [x] S005.20 [MAX] [T1] Check the range against the design
- [x] S005.21 [MAX] [T2] Pass the check for every gun
- [x] S005.22 [STD] [T1] Name fire controls in three languages
- [x] S005.23 [STD] [T1] Let the test player fight
- [x] S005.30 [STD] [T1] Fingerprint firing state in replays
- [x] S005.24 [STD] [T3] Re-record golden runs on purpose
- [x] S005.31 [STD] [T1] Keep hiding quiet and verify soldier defaults
- [x] S005.25 [STD] [T2] Phase gate: Nishana aur apne-aap goli

### S005.01  Put twelve weapons in data   [STD] [T1]
Goal:   src/core2/data/weapons.ts holds all 12 weapons with numbers equal to design2/weapons.json.
Read:   design2/weapons.json, src/core2/data/index.ts
Change: src/core2/data/weapons.ts, test/core2/weapons-data.test.ts
Do:     1. Write the test "weapons: core2 numbers equal the table": every id and every numeric field, cal, burst and slots equal design2/weapons.json. 2. Define WeaponId2 as a string union and WEAPONS2 as a typed record. 3. Leave out feel and role text.
Check:  npm run test:one -- "weapons: core2 numbers equal the table"
Expect: 1 pass, 0 fail
If stuck: Khukri cal is null; keep it in the union as null.

### S005.02  List each weapon's fire modes   [STD] [T1]
Goal:   Each weapon has a playable mode list derived from its authored selectors and default cadence.
Read:   src/core2/data/weapons.ts, docs/v2/ACCURACY.md
Change: src/core2/data/weapons.ts, docs/v2/ACCURACY.md, test/core2/weapons-data.test.ts
Do:     1. Preserve the authored modes. The SMG, AK, and LMG omit a burst selector, but multi-round cadence supplies burst as a playable mode. Write the test "weapons: modes and defaults": pistol single; smg, ak, carbine single burst auto; insas single burst; lmg burst auto; shotgun, dmr, sniper, ubgl, rocket single. 2. Default is burst when burst[0] > 1, else single. Khukri has none. 3. Add a "Fire modes" section to ACCURACY.md: single one round then burst[1] pause; burst burst[0] rounds then pause; auto continuous.
Check:  npm run test:one -- "weapons: modes and defaults"
Expect: 1 pass, 0 fail
If stuck: ak default burst is 3 rounds with 0.4 s pause.
Criteria: D10.4

### S005.03  Cut hit chance with range   [STD] [T1]
Goal:   The range factor is 1 up to r_opt, 0.35 at r_max and 0 beyond 1.15 r_max.
Read:   docs/v2/ACCURACY.md, src/core2/data/weapons.ts
Change: src/core2/aim.ts, test/core2/aim.test.ts, src/core2/data/index.ts
Do:     1. Write the test "aim: range factor falls from r_opt to r_max": INSAS: 1 at 45 m, 0.675 at 77.5, 0.35 at 110, 0.35 at 126, 0 at 127. 2. Export rangeFactor(weapon, metres, boost = 1) in src/core2/aim.ts; boost scales r_opt and r_max. 3. Test that boost 1.15 gives 1 at 51 m.
Check:  npm run test:one -- "aim: range factor falls from r_opt to r_max"
Expect: 1 pass, 0 fail
If stuck: Between r_max and 1.15 r_max the factor stays 0.35.
Criteria: D7.1

### S005.04  Raise chance by lying low   [STD] [T1]
Goal:   Stance and movement factors follow the accuracy rule exactly.
Read:   src/core2/aim.ts, src/core2/data/index.ts, docs/v2/ACCURACY.md
Change: src/core2/aim.ts, test/core2/aim.test.ts, src/core2/data/index.ts
Do:     1. Write the test "aim: stance and movement factors": stance 1.00, 1.15, 1.30; INSAS still 1, walking 0.7, running 0.35; sprinting 0. 2. Export stanceFactor(stance) from STANCE2 and moveFactor(weapon, gait). 3. Crouch-walking counts as walking.
Check:  npm run test:one -- "aim: stance and movement factors"
Expect: 1 pass, 0 fail
If stuck: Read gait from the soldier, not from stick input.
Criteria: D7.2

### S005.05  Cut chance on hidden targets   [STD] [T1]
Goal:   The target factor is 1, 0.8, 0.7, 0.5 or 0 by what the target is doing.
Read:   src/core2/aim.ts, src/core2/types.ts, src/core2/los.ts, docs/v2/ACCURACY.md
Change: src/core2/aim.ts, test/core2/aim.test.ts, src/core2/data/index.ts
Do:     1. Write the test "aim: target state sets the factor": exposed 1, moving across 0.8, prone 0.7, peeking 0.5, behind hard cover or a front shield 0. 2. Export targetFactor(world, shooter, target); the lowest matching value applies. 3. Moving across: target speed over 1 m/s with more than 45 degrees to the shot line. Shield front: within 60 degrees.
Check:  npm run test:one -- "aim: target state sets the factor"
Expect: 1 pass, 0 fail
If stuck: If foes have no velocity field, add an optional vel to the type; missing means zero.
Criteria: D7.1

### S005.06  Join the terms into one chance   [MAX] [T1]
Goal:   hitChance multiplies the documented terms, clamps to 0.02 to 0.95, and adds 15% from height.
Read:   src/core2/aim.ts, src/core2/vision.ts, docs/v2/ACCURACY.md
Change: src/core2/aim.ts, src/core2/data/index.ts, test/core2/aim.test.ts
Do:     1. Write the test "aim: hit chance is the documented formula": INSAS crouched still at 45 m gives 0.851; with height 0.95; out of range or hidden gives 0. 2. hitChance = acc x range x stance x move x (1 - bloom) x target, clamped 0.02..0.95; 0 when range or target is 0. 3. heightFactor (vision.ts) multiplies acc and the range boost. 4. Assert a 77.5 m case with and without height.
Check:  npm run test:one -- "aim: hit chance is the documented formula"
Expect: 1 pass, 0 fail
If stuck: 0.74 x 1.15 = 0.851. With height 0.74 x 1.15 x 1.15 clamps to 0.95.
Criteria: D7.1, E8.1

### S005.07  Give the soldier a gun in hand   [STD] [T1]
Goal:   A new world puts an INSAS in burst mode with zero bloom in his hand, and busy hands cannot fire.
Read:   src/core2/move.ts, src/core2/types.ts, src/core2/world.ts, src/core2/data/weapons.ts
Change: src/core2/fire.ts, src/core2/types.ts, src/core2/world.ts, test/core2/fire.test.ts
Do:     1. Write the test "fire: busy hands cannot fire": new world gun is insas, mode burst, bloom 0; canFire false sprinting, changing stance, rolling, climbing; true standing. 2. Add soldier.gun {id, mode, bloom, cooldown} or null and soldier.aim {target, settle}; createWorld2 puts an INSAS in its default mode in his hand. 3. Add optional Input2.mode to the type. 4. Export canFire(soldier) from src/core2/fire.ts: false when handsBusy or soldier.action is not "none".
Check:  npm run test:one -- "fire: busy hands cannot fire"
Expect: 1 pass, 0 fail
If stuck: Ammunition is unlimited until phase 6.
Criteria: D7.2

### S005.08  Grow and recover bloom   [MAX] [T1]
Goal:   Sustained fire grows bloom and a pause takes it away at the weapon rate.
Read:   src/core2/fire.ts, src/core2/data/weapons.ts, docs/v2/ACCURACY.md
Change: src/core2/fire.ts, src/core2/data/index.ts, docs/v2/ACCURACY.md, test/core2/fire.test.ts
Do:     1. Write the test "fire: bloom grows while firing and recovers after": AK: ten shoot() calls 3 ticks apart give bloom 0.45; 30 idle ticks return it to 0. 2. Export shoot(gun), adding weapon.bloom capped at 0.6, and recover(gun) run once a tick. 3. Bloom shrinks by recover per second only once 1.5 shot intervals (60/rpm) pass without a shot. 4. Write that rule in ACCURACY.md.
Check:  npm run test:one -- "fire: bloom grows while firing and recovers after"
Expect: 1 pass, 0 fail
If stuck: Without the idle gap, recovery cancels all bloom during auto fire.
Criteria: D7.3

### S005.09  Settle before the first shot   [STD] [T1]
Goal:   A new target is not ready until the weapon settle time has passed.
Read:   src/core2/fire.ts, src/core2/data/weapons.ts
Change: src/core2/fire.ts, test/core2/fire.test.ts
Do:     1. Write the test "fire: settle delays the first shot": target set by hand: INSAS is first ready on tick 11, pistol on tick 6; a new target restarts it. 2. Count soldier.aim.settle down while a target is held and hands are free. 3. Busy hands reset the settle. 4. Export ready(world) so this is testable before shooting is wired.
Check:  npm run test:one -- "fire: settle delays the first shot"
Expect: 1 pass, 0 fail
If stuck: Round settle time up to whole ticks.

### S005.10  Fire single, burst and auto   [MAX] [T1]
Goal:   Each mode fires its own number of rounds and pauses, so ammunition use and bloom differ.
Read:   src/core2/fire.ts, src/core2/data/weapons.ts
Change: src/core2/fire.ts, src/core2/types.ts, test/core2/fire.test.ts
Do:     1. Write the test "fire: modes differ in rounds and bloom": AK over 3 s: single 8 rounds, burst 15, auto 30, each within 1; auto ends with most bloom. 2. Export the cadence step for a held trigger: rounds 60/rpm apart; single waits burst[1]; after burst[0] rounds burst waits burst[1]; auto never waits. 3. Carry the cooldown remainder across ticks so 650 rpm averages true; allow more than one round a tick. 4. Keep shotsFired on the gun.
Check:  npm run test:one -- "fire: modes differ in rounds and bloom"
Expect: 1 pass, 0 fail
If stuck: 800 rpm is faster than 2 rounds in 5 ticks; loop while cooldown is below zero.
Criteria: D10.4

### S005.11  Change fire mode from input   [STD] [T1]
Goal:   Input2.mode changes the gun mode only when its weapon lists it, and replays keep it.
Read:   src/core2/fire.ts, src/core2/step.ts, src/core2/replay.ts, src/core2/data/weapons.ts
Change: src/core2/fire.ts, src/core2/step.ts, src/core2/replay.ts, test/core2/fire.test.ts
Do:     1. Write the test "fire: the mode changes only to a listed one": AK: asking auto, then single, changes it; INSAS asked auto stays burst; null keeps it. 2. Run it from the fire entry of SYSTEMS in step.ts, even when nothing is fired. 3. A changed mode resets the burst count and cooldown. 4. Compare mode in the replay input log.
Check:  npm run test:one -- "fire: the mode changes only to a listed one"
Expect: 1 pass, 0 fail
If stuck: Unlisted modes change nothing and emit nothing.
Criteria: D10.4

### S005.12  Choose the target by threat   [MAX] [T1]
Goal:   The default target is one aiming at you, else the nearest visible in range, else most exposed.
Read:   src/core2/aim.ts, src/core2/vision.ts, docs/v2/ACCURACY.md, design2/view.json
Change: src/core2/aim.ts, docs/v2/ACCURACY.md, src/core2/data/index.ts, test/core2/aim.test.ts
Do:     1. Write the test "aim: threat rule picks the target": aiming 60 m beats idle 15 m; same 5 m band picks higher target factor; current target stays; 85 m is never picked with iron. 2. Export pickTarget(world) over world.visible with hitChance above 0 and inside sightLimit(gun): aiming, distance in 5 m bands, exposure, id. 3. Type SIGHT_LIMIT in data/index.ts (iron 80, x2 140, x4 220; DMR x2, sniper x4 built in), asserted against design2/view.json. It never limits hitChance. 4. Keep the current target while valid unless another starts aiming at you. 5. Write the rule in ACCURACY.md under "Target rule"; the test asserts that heading exists.
Check:  npm run test:one -- "aim: threat rule picks the target"
Expect: 1 pass, 0 fail
If stuck: Without stickiness, settle restarts whenever two foes swap distance.
Criteria: E10.1

### S005.13  Tap to set the target   [STD] [T1]
Goal:   A tapped foe stays the target until dead or hidden for 2 seconds.
Read:   src/core2/aim.ts, src/core2/types.ts, src/core2/step.ts
Change: src/core2/aim.ts, src/core2/data/index.ts, src/core2/step.ts, test/core2/aim.test.ts
Do:     1. Write the test "aim: a tapped target holds until dead or hidden": far foe tapped over a near one holds; hidden 1 s it stays; hidden 2 s or hp 0, the rule takes over. 2. Store soldier.tapped {id, hiddenTicks} or null from Input2.tap. 3. Run pickTarget in the aim system and write soldier.aim.target.
Check:  npm run test:one -- "aim: a tapped target holds until dead or hidden"
Expect: 1 pass, 0 fail
If stuck: While the tapped foe is hidden, fire at nobody else: keep him for 2 s.
Criteria: D10.3

### S005.14  Fire by himself when ready   [MAX] [T1]
Goal:   The soldier fires once ready, only when the chance reaches the weapon fire_at number.
Read:   src/core2/fire.ts, src/core2/aim.ts, src/core2/step.ts
Change: src/core2/fire.ts, src/core2/types.ts, src/core2/step.ts, test/core2/fire.test.ts
Do:     1. Write the test "fire: auto fire waits for the threshold": INSAS at 75 m: walking sideways (chance 0.36) never fires; standing (0.52) emits shots; an 84 mm launcher never does. 2. Export runGun(world, input, threshold) doing canFire, target, ready, hitChance >= threshold, cadence; the fire system passes weapon.fire_at. 3. Event {type:"shot", weapon, from, to, target}. 4. Launchers (fire_at 1) never fire by themselves.
Check:  npm run test:one -- "fire: auto fire waits for the threshold"
Expect: 1 pass, 0 fail
If stuck: Compare the chance including current bloom, so auto fire pauses itself when bloom grows.
Criteria: D10.1

### S005.15  Hold all fire on goli roko   [STD] [T1]
Goal:   With holdFire on no shot is fired, settle keeps running, and release fires on that tick.
Read:   src/core2/fire.ts
Change: src/core2/fire.ts, test/core2/fire.test.ts
Do:     1. Write the test "fire: goli roko stops all fire": 120 held ticks with a perfect target give no shot; the tick holdFire turns off emits one. 2. In runGun, after target and settle are updated and just before cadence, return when input.holdFire. 3. Keep the target, so the reticle stays useful.
Check:  npm run test:one -- "fire: goli roko stops all fire"
Expect: 1 pass, 0 fail
If stuck: A tapped target does not override holdFire.
Criteria: D10.2

### S005.16  Roll seeded dice for hits   [MAX] [T1]
Goal:   Each shot is a seeded hit or miss; hits lower health, and at zero health the foe is dropped with one kill.
Read:   src/core2/fire.ts, src/core/rng.ts, src/core2/types.ts
Change: src/core2/fire.ts, src/core2/data/index.ts, src/core2/aim.ts, test/core2/fire.test.ts
Do:     1. Write the test "fire: seeded dice hit, miss and kill": same seed, same results; a miss carries a point near the target; hp 0 emits one kill and aim drops the foe. 2. rnd(world.rng) < chance gives {type:"hit"} and hp minus dmg; else {type:"miss", at} 0.5 to 2 m off. 3. A foe with hp 0 or less is dead: aim ignores him. No extra flag. 4. Phase 7 replaces the plain subtraction.
Check:  npm run test:one -- "fire: seeded dice hit, miss and kill"
Expect: 1 pass, 0 fail
If stuck: Draw from world.rng in a fixed order so replays hold.

### S005.17  Let cover take the shot   [STD] [T1]
Goal:   Bullets follow bulletPath, so blocked shots never hit and thin cover halves damage.
Read:   src/core2/fire.ts, src/core2/los.ts
Change: src/core2/fire.ts, test/core2/fire.test.ts
Do:     1. Write the test "fire: cover blocks and weakens a round": a shot through stone_wall_high gives a miss at the cover; through a crate with class 1 half damage. 2. Before applying a hit call bulletPath; blocked becomes a miss at the cover. 3. Multiply damage by its scale.
Check:  npm run test:one -- "fire: cover blocks and weakens a round"
Expect: 1 pass, 0 fail
If stuck: Set the target by hand in the test: sight may already hide him.

### S005.18  Make every shot audible   [STD] [T1]
Goal:   Each shot emits a noise event with the weapon noise radius.
Read:   src/core2/fire.ts, src/core2/types.ts, src/core2/data/weapons.ts
Change: src/core2/fire.ts, src/core2/types.ts, test/core2/fire.test.ts
Do:     1. Write the test "fire: a shot makes noise": an AK shot emits noise radius 85 at the soldier; a miss also emits an impact event near the target. 2. Add the noise event next to each shot and an impact event {pos, material or ground} for misses. 3. Phase 11 ears will read them.
Check:  npm run test:one -- "fire: a shot makes noise"
Expect: 1 pass, 0 fail
If stuck: One noise event per round is fine; do not merge them.

### S005.19  Measure hit rate and kill time   [MAX] [T1]
Goal:   range2 measures the hit rate and mean time to kill of a weapon at three distances.
Read:   tools/play2.ts, src/core2/fire.ts, src/core2/data/weapons.ts, src/core2/scenarios/range.ts
Change: tools/range2.ts, src/core2/fire.ts, test/core2/range2.test.ts
Do:     1. Write the test "range2: measured rate is near the rule": insas 45 m, 4000 shots: hit rate 0.66 to 0.78; shotgun 3 m: mean kill time 0.25 to 0.5 s over 2000 trials. 2. Export measure(weapon, metres, trials): still soldier, one still 100 hp foe, no cover. Distances r_opt/2, r_opt, halfway to r_max. 3. The tool sets soldier.aim.target itself and calls runGun with threshold 0, so sight limit and fire_at never hide a far distance. 4. Print "weapon metres hit% ttk_s"; "all" covers nine guns, not khukri, ubgl, rocket. Cap a trial at 60 s.
Check:  npm run test:one -- "range2: measured rate is near the rule"
Expect: 1 pass, 0 fail
If stuck: Give each trial a fresh foe so settle restarts.

### S005.20  Check the range against the design   [MAX] [T1]
Goal:   range2 --check exits non-zero when a measured number differs over 10% from the number computed from design2/weapons.json.
Read:   tools/range2.ts, design2/weapons.json, docs/v2/ACCURACY.md
Change: tools/range2.ts, test/core2/range2.test.ts
Do:     1. Write the test "range2: a wrong damage fails the check": compare() with table dmg halved reports insas as failed; the true table passes. 2. In the tool compute expected numbers from the JSON alone: per shot index time (in ticks) and bloom, then exact chance of kill at each shot. 3. --check compares hit rate and time to kill; time tolerance is 10% or 1/30 s, whichever is larger. 4. Exit 1 and name each failing weapon, metre, expected, measured.
Check:  npm run test:one -- "range2: a wrong damage fails the check"
Expect: 1 pass, 0 fail
If stuck: Do not import aim.ts or fire.ts for expectations, or the check proves nothing.

### S005.21  Pass the check for every gun   [MAX] [T2]
Goal:   All nine guns pass range2 --check in their default modes.
Read:   tools/range2.ts, src/core2/fire.ts, src/core2/aim.ts
Change: src/core2/fire.ts, src/core2/aim.ts, tools/range2.ts
Do:     1. Run node tools/range2.ts all --check. 2. For each failure find whether engine or expectation breaks the rule in ACCURACY.md, and fix that one. 3. Never loosen the 10% or edit design2. 4. Run again until clean.
Check:  node tools/range2.ts all --check
Expect: 27 rows, 9 weapons, all OK, exit 0
If stuck: Likely causes: cooldown remainder lost, settle off by one tick, bloom recovering between burst rounds.

### S005.22  Name fire controls in three languages   [STD] [T1]
Goal:   Goli roko and the three fire modes have strings in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts, src/core2/data/weapons.ts
Change: src/core/data/strings.ts, test/app2/strings.test.ts
Do:     1. Write the test "strings: fire controls exist in three languages": keys fire.hold, fire.free, fire.single, fire.burst, fire.auto have three non-empty entries. 2. Add the rows: "Goli roko", "गोली रोको", "Hold fire" and so on. 3. Run nothing else.
Check:  npm run test:one -- "strings: fire controls exist in three languages"
Expect: 1 pass, 0 fail
If stuck: A test elsewhere checks string fit and denied words; keep labels short.

### S005.23  Let the test player fight   [STD] [T1]
Goal:   A test bot taps threats, closes in when needed, and kills all three foes on the range.
Read:   src/core2/bot2.ts, src/core2/aim.ts
Change: src/core2/bot2.ts, test/core2/bot.test.ts
Do:     1. Write the test "bot: clears the range": within 60 s all range foes are dead and no run errors. 2. fightBot: tap a foe that is aiming or nearest; walk closer while its chance is under fire_at. 3. Register it as "fight" and point "main" at it.
Check:  npm run test:one -- "bot: clears the range"
Expect: 1 pass, 0 fail
If stuck: Foes do not shoot back yet.

### S005.24  Re-record golden runs on purpose   [STD] [T3]
Goal:   test/golden2.json holds the new core2 fingerprints after aiming and fire, and golden2 passes.
Read:   test/golden2.test.ts, test/golden2.json
Change: test/golden2.json
Do:     1. Run npm run golden2 first and note which runs moved; each must be explained by this phase. 2. Run it once with UPDATE_GOLDEN=1 to rewrite test/golden2.json. 3. Run npm run golden2 again without the variable, twice.
Check:  npm run golden2
Expect: pass 2, fail 0
If stuck: If a run moves for an unexplained reason, stop and report it instead of recording.

### S005.25  Phase gate: Nishana aur apne-aap goli   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S005/spec.md, specs/S005/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S005/tasks.md, docs/v2/SCORE.md, specs/S005/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.

### S005.26  Track resolved soldier velocity for aim   [STD] [T1]
Goal:   A foe aiming at the moving soldier uses his actual velocity in metres per second.
Read:   src/core2/move.ts, src/core2/aim.ts, src/core2/types.ts
Change: src/core2/move.ts, test/core2/aim.test.ts
Do:     1. Write the test "aim: moving target uses resolved velocity". Step a soldier across a foe's view, stop, then push into a wall. Check soldier.vel and the live targetFactor(world, foe, soldier) after each step, keeping the sight ray clear. 2. Set soldier.vel from the final displacement divided by DT2 on every movement tick, including stops and blocked input. 3. A crossing run must reduce the factor to 0.8, and a stop or fully blocked push must restore 1.
Check:  npm run test:one -- "aim: moving target uses resolved velocity"
Expect: 1 pass, 0 fail
If stuck: Copy the starting coordinates before movement mutates pos and include every substep in the displacement.

### S005.27  Keep optional fire mode controls in replays   [STD] [T1]
Supplement to S005.07. No separate scorecard credit.
Goal:   Record and replay optional mode-only changes while preserving neutral input and existing sparse log shapes.
Read:   src/core2/types.ts, src/core2/bot2.ts, src/core2/replay.ts, src/core2/data/weapons.ts
Change: src/core2/types.ts, src/core2/replay.ts, test/core2/replay.test.ts
Do:     1. Write "replay: mode-only changes keep sparse snapshots" and verify requests, release, caller independence, and repeat-last playback. 2. Add optional Input2.mode using the existing mode type. Treat null and omission as neutral and omit neutral mode in recorded snapshots. 3. Verify the existing replay tests still pass.
Check:  node --test test/core2/replay.test.ts
Expect: 3 pass, 0 fail
If stuck: Keep the existing NEUTRAL object and handle mode separately in recording.

### S005.28  Isolate the manual aim settling fixture   [STD] [T1]
Supplement before S005.13. No separate scorecard credit.
Goal:   The manual-target settle test owns its clock independently of the automatic aim stage.
Read:   src/core2/fire.ts, src/core2/step.ts
Change: test/core2/fire.test.ts
Do:     1. Confirm that running automatic target selection through the aim stage replaces the fixture's manual target. 2. Advance the fixture's world clock directly and assert elapsed ticks, keeping all settle, target reset and repeated-read checks.
Check:  npm run test:one -- "fire: settle delays the first shot"
Expect: 1 pass, 0 fail
If stuck: Keep the test focused on the settle updater; a live firing pocket will verify automatic targeting and settle together.

### S005.29  Isolate movement events from live firing   [STD] [T1]
Supplement after S005.18. No separate scorecard credit.
Goal:   The stance and exhaustion fixture checks exact movement events independently of combat audio and hits.
Read:   test/core2/move.test.ts
Change: test/core2/move.test.ts
Do:     Run the named test first. Where live opponents introduce shots, use holdFire in the fixture's inputs. Keep its exact stance, exhaustion, and no-event assertions.
Check:  npm run test:one -- "move: stance and tired events fire once"
Expect: 1 pass, 0 fail
If stuck: Confirm that the fixture uses the normal step path and only suppresses outgoing fire.

### S005.30  Fingerprint firing state in replays   [STD] [T1]
Supplement before S005.24. No separate scorecard credit.
Goal:   A replay fingerprint detects changes in the firing state that can change subsequent ticks.
Read:   src/core2/fingerprint.ts, src/core2/types.ts, src/core2/replay.ts
Change: src/core2/fingerprint.ts, test/core2/replay.test.ts
Do:     1. Write "replay: firing state survives a recorded run". Exercise actual fire, mode changes and aim in a JSON replay, then change each stored field independently. 2. Include gun, aim, manual lock and actor velocity in a fixed field order, with sparse state supported. Derived visibility remains outside the fingerprint. 3. Leave the golden file for S005.24.
Check:  npm run test:one -- "replay: firing state survives a recorded run"
Expect: 1 pass, 0 fail

### S005.31  Keep hiding quiet and verify soldier defaults   [STD] [T1]
Supplement before S005.25. No separate scorecard credit.
Goal:   The hide bot never fires while evading live foes, and the world fixture verifies initialized gun and aim state.
Read:   src/core2/bot2.ts, test/core2/bot.test.ts, test/core2/world.test.ts
Change: src/core2/bot2.ts, test/core2/bot.test.ts, test/core2/world.test.ts
Do:     1. Verify that the hide bot holds fire while moving, at shelter and without a route. 2. Keep the existing hide checks and verify no shot events and untouched living foes. 3. Update the world fixture's exact default soldier expectation for gun and aim.
Check:  node --test --test-name-pattern '^(bot: hides where no foe can see|world: createWorld2 places the scenario)$' test/core2/bot.test.ts test/core2/world.test.ts
Expect: 2 pass, 0 fail
