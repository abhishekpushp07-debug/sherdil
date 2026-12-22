# S009 Aad lena, jhaankna, lot lagana: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S009.01 [STD] [T1] Add cover posture and inputs
- [ ] S009.02 [STD] [T1] Find cover to use
- [ ] S009.03 [MAX] [T1] Duck with the Aad button
- [ ] S009.04 [MAX] [T1] Define what cover protects
- [ ] S009.05 [MAX] [T1] Make ducking stop bullets
- [ ] S009.06 [MAX] [T1] Let flankers hit
- [ ] S009.07 [MAX] [T1] Step out to peek past high cover
- [ ] S009.08 [MAX] [T1] Rise when Aad is let go
- [ ] S009.09 [MAX] [T1] Fire only when up
- [ ] S009.10 [MAX] [T1] Make peeking safer
- [ ] S009.11 [MAX] [T1] Fire blind from behind cover
- [ ] S009.12 [MAX] [T1] Act while safe
- [ ] S009.13 [STD] [T1] Leave cover with the stick
- [ ] S009.14 [MAX] [T1] Roll along the stick
- [ ] S009.15 [STD] [T1] Charge stamina and recovery
- [ ] S009.16 [STD] [T1] Keep rolls out of walls
- [ ] S009.17 [MAX] [T1] Make rolling dodge fire
- [ ] S009.18 [MAX] [T1] Break an aimer's lock
- [ ] S009.19 [STD] [T1] Leave cover and actions on a roll
- [ ] S009.20 [MAX] [T1] Roll into cover
- [ ] S009.21 [STD] [T1] Expose him when cover breaks
- [ ] S009.22 [MAX] [T1] Add the cover scenario and script
- [ ] S009.23 [STD] [T1] Keep cover and rolls in replays
- [ ] S009.24 [STD] [T1] Name cover actions
- [ ] S009.25 [STD] [T2] Phase gate: Aad lena, jhaankna, lot lagana

### S009.01  Add cover posture and inputs   [STD] [T1]
Goal:   A new World2 has the soldier's cover posture open, and Input2 carries aad, blind and roll, false in NEUTRAL.
Read:   src/core2/types.ts, src/core2/world.ts, src/core2/bot2.ts, src/core2/replay.ts
Change: src/core2/world.ts, src/core2/bot2.ts, src/core2/replay.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: soldier has open, ducked and peeking states": new world is open; NEUTRAL has aad, blind, roll false. 2. Add soldier.cover: open, or ducked or peek with coverId and facing. 3. Add Input2 booleans aad, blind, roll; set them in NEUTRAL; compare them in replay.ts.
Check:  npm run test:one -- "cover: soldier has open, ducked and peeking states"
Expect: 1 pass, 0 fail
If stuck: Cover posture is separate from the stand, crouch, prone stance of phase 3.

### S009.02  Find cover to use   [STD] [T1]
Goal:   coverInReach returns the nearest cover whose edge is within 0.8 m of the soldier, or null.
Read:   src/core2/cover.ts, src/core2/los.ts, src/core2/types.ts
Change: src/core2/takecover.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: nearest piece within 0.8 metres": a wall edge 0.7 m away is found, 0.9 m is not; nearer wins; ties by lowest id. 2. Cover shapes are circle or box; measure to the edge; use the grid in los.ts. 3. Also return the unit direction from the soldier to the nearest point: the cover's front.
Check:  npm run test:one -- "cover: nearest piece within 0.8 metres"
Expect: 1 pass, 0 fail
If stuck: If the soldier overlaps the edge, take the direction to the cover's centre.

### S009.03  Duck with the Aad button   [MAX] [T1]
Goal:   Holding aad within 0.8 m of cover sets the posture to ducked and the stance to crouch, facing that cover.
Read:   src/core2/takecover.ts, src/core2/step.ts, src/core2/cover.ts, docs/v2/ORDER.md
Change: src/core2/takecover.ts, src/core2/step.ts, docs/v2/ORDER.md, test/core2/cover.test.ts
Do:     1. Write the test "cover: holding aad ducks the soldier": beside a sandbag wall one step gives ducked, crouch, that coverId; 2 m away stays open. 2. Add system takecover to SYSTEMS before fire and to the list in ORDER.md. 3. Emit event ducked once. 4. Stick movement while ducked is pocket 13.
Check:  npm run test:one -- "cover: holding aad ducks the soldier"
Expect: 1 pass, 0 fail
If stuck: Aad in the open does nothing; crouch stays its own input.
Criteria: E1.2

### S009.04  Define what cover protects   [MAX] [T1]
Goal:   A shooter within 60 degrees either side of the cover's facing is inside the arc, and others are outside.
Read:   src/core2/takecover.ts, src/core/geom.ts
Change: src/core2/takecover.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: front arc is 120 degrees": shooters at 0, 59, 61 and 180 degrees from facing give inside, inside, outside, outside. 2. Add inArc(cover posture, soldierPos, shooterPos) using angleDiff from src/core/geom.ts. 3. Facing is fixed at the moment of ducking.
Check:  npm run test:one -- "cover: front arc is 120 degrees"
Expect: 1 pass, 0 fail
If stuck: Check the wrap at plus and minus 180 degrees.
Criteria: E1.2

### S009.05  Make ducking stop bullets   [MAX] [T1]
Goal:   A ducked soldier has hit chance exactly 0 from inside the arc of stone, sandbag, earth or steel cover, even where the ray misses its shape.
Read:   src/core2/aim.ts, src/core2/takecover.ts, design2/cover.json, src/core/rng.ts
Change: src/core2/aim.ts, src/core2/takecover.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: hard cover from the front gives zero": sandbag_wall, stone_wall_low, berm, wreck: soldier at the piece's end, foe 20 m inside the arc: chance 0; standing open above 0. 2. Roll 100 shots with rnd against hitChance: 0 hits. 3. In targetFactor ask takecover whether the soldier is protected. 4. Return 0 before the 0.02 minimum clamp.
Check:  npm run test:one -- "cover: hard cover from the front gives zero"
Expect: 1 pass, 0 fail
If stuck: Place the soldier so line of sight alone would not give 0.
Criteria: E1.3

### S009.06  Let flankers hit   [MAX] [T1]
Goal:   A shooter outside the arc has the same hit chance against a ducked soldier as against a crouched one in the open.
Read:   src/core2/aim.ts, src/core2/takecover.ts
Change: src/core2/takecover.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: outside the arc hits normally": foe at 90 and 180 degrees: chance equals the crouched open case, above 0. 2. Make protection depend on inArc only, not on where the soldier now looks. 3. Cover between a flanking shooter and the soldier still counts through line of sight.
Check:  npm run test:one -- "cover: outside the arc hits normally"
Expect: 1 pass, 0 fail
If stuck: A second piece of cover may still block that shooter; keep the test map to one piece.
Criteria: E1.4

### S009.07  Step out to peek past high cover   [MAX] [T1]
Goal:   Peeking at high or wall cover moves the eye 0.6 m to the side that sees the target, and ducking moves it back.
Read:   src/core2/takecover.ts, src/core2/los.ts, src/core2/vision.ts
Change: src/core2/takecover.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: peeking past high cover clears the side": behind a stone_wall_high end, foe ahead: ducked sees nothing; peek has line of sight from 0.6 m aside. 2. Try both sides; take the clear one; neither clear means no shot. 3. The soldier's position shifts; return it on ducking.
Check:  npm run test:one -- "cover: peeking past high cover clears the side"
Expect: 1 pass, 0 fail
If stuck: Low cover needs no side step: standing height clears it.

### S009.08  Rise when Aad is let go   [MAX] [T1]
Goal:   Releasing aad turns ducked into peek after 6 ticks, and pressing it again ducks after 5 ticks.
Read:   src/core2/takecover.ts, src/core2/step.ts
Change: src/core2/takecover.ts, src/core2/types.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: releasing aad peeks": release at tick 0: still protected at tick 5, peek at tick 6; press: ducked at tick 5 after. 2. Peek takes 0.2 s (6 ticks) to rise; ducking takes 0.15 s (5 ticks). 3. While rising he stays ducked and protected; while ducking he stays peek until tick 5. 4. Emit events peeked and ducked.
Check:  npm run test:one -- "cover: releasing aad peeks"
Expect: 1 pass, 0 fail
If stuck: Tapping quickly must restart the timer, never stack it.
Criteria: E2.1

### S009.09  Fire only when up   [MAX] [T1]
Goal:   Auto-fire never shoots while ducked without blind, and does shoot from a peek over low cover.
Read:   src/core2/fire.ts, src/core2/takecover.ts
Change: src/core2/fire.ts, src/core2/takecover.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: ducked holds fire, peek shoots": sandbag wall, foe 30 m: 60 ticks ducked give 0 shots; released, shots appear. 2. In canFire treat ducked like the other no-fire states. 3. Peek over low cover sets stance stand; ducked sets crouch. 4. Ducking resets settle.
Check:  npm run test:one -- "cover: ducked holds fire, peek shoots"
Expect: 1 pass, 0 fail
If stuck: If line of sight from high cover is blocked, shift the eye 0.6 m to the clear side.
Criteria: E2.1

### S009.10  Make peeking safer   [MAX] [T1]
Goal:   Against a peeking soldier inside the arc, enemy hit chance is exactly half the chance against him standing in the open.
Read:   src/core2/aim.ts, src/core2/takecover.ts, src/core2/data/index.ts, docs/v2/ACCURACY.md
Change: src/core2/aim.ts, src/core2/takecover.ts, src/core2/data/index.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: peeking halves enemy hit chance": same foe, weapon and distance: peek chance equals 0.5 times the open standing chance. 2. Type PEEK_TARGET 0.50 in data/index.ts, the ACCURACY.md value; aim.ts reads it; do not also apply a crouch factor. 3. Outside the arc a peeking soldier gets factor 1.0.
Check:  npm run test:one -- "cover: peeking halves enemy hit chance"
Expect: 1 pass, 0 fail
If stuck: Compare unclamped values at a distance where chance is well above 0.04.
Criteria: E2.3

### S009.11  Fire blind from behind cover   [MAX] [T1]
Goal:   With blind set while ducked, shot events leave at 0.30 of the standing hit chance and the soldier stays protected.
Read:   src/core2/fire.ts, src/core2/aim.ts, src/core2/data/index.ts, src/core2/takecover.ts
Change: src/core2/fire.ts, src/core2/aim.ts, src/core2/data/index.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: blind fire shoots at 30 percent": ducked, blind: shots leave, chance 0.30 of standing, enemy chance stays 0. 2. Blind fire shoots at soldier.aim.target kept from before ducking, inside sightLimit, else the nearest foe. 3. Type BLIND_CHANCE 0.30 in data/index.ts and read it; no settle; rate, bloom and ammo as usual; normal shot events. 4. holdFire still stops it.
Check:  npm run test:one -- "cover: blind fire shoots at 30 percent"
Expect: 1 pass, 0 fail
If stuck: Target choice for blind fire uses the last target seen before ducking, else the nearest known.
Criteria: E2.4

### S009.12  Act while safe   [MAX] [T1]
Goal:   While ducked, reload and weapon swap complete without leaving cover, and heal is on the allowed list.
Read:   src/core2/reload.ts, src/core2/slots.ts, src/core2/takecover.ts
Change: src/core2/takecover.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: reload and swap work ducked": ducked, reload an INSAS and swap to pistol; both finish while ducked; allowedDucked gives true for reload, swap, heal and false for throw. 2. Add allowedDucked(action) over the action union: reload, swap, heal true; throw false. 3. Heal rules arrive in phase 42; only the permission exists now.
Check:  npm run test:one -- "cover: reload and swap work ducked"
Expect: 1 pass, 0 fail
If stuck: Rolling is allowed too; it leaves cover by itself.
Criteria: E2.2

### S009.13  Leave cover with the stick   [STD] [T1]
Goal:   Pushing the stick so the soldier is more than 0.8 m from the cover's edge returns him to open.
Read:   src/core2/takecover.ts, src/core2/step.ts, src/core2/move.ts
Change: src/core2/takecover.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: walking away leaves cover": peeking, walk back 1.2 m: open; slide along a long wall staying within reach: same coverId. 2. While ducked the stick moves him at crouch speed 1.3 m/s along the cover. 3. Emit event left_cover once.
Check:  npm run test:one -- "cover: walking away leaves cover"
Expect: 1 pass, 0 fail
If stuck: A push straight into the wall collides and keeps him in cover.

### S009.14  Roll along the stick   [MAX] [T1]
Goal:   A roll moves the soldier 3.5 m in 15 ticks in the stick direction, or his facing with no stick.
Read:   src/core2/move.ts, src/core2/stamina.ts, src/core2/step.ts, design2/player.json
Change: src/core2/roll.ts, src/core2/move.ts, test/core2/roll.test.ts
Do:     1. Write the test "roll: 3.5 metres in half a second": stick east, roll once: after 15 ticks he is 3.5 m east, within 0.01; no stick uses facing. 2. Extend soldier.action roll with ticksLeft and dir; 7 m/s, run from the move system. 3. Stick input during the roll does not steer it. 4. A held roll flag starts only one roll.
Check:  npm run test:one -- "roll: 3.5 metres in half a second"
Expect: 1 pass, 0 fail
If stuck: Roll from prone first counts as standing up; allow it.
Criteria: E3.1

### S009.15  Charge stamina and recovery   [STD] [T1]
Goal:   A roll takes 35 stamina, is refused below 35 with a tired event, and blocks roll and fire for 9 ticks after it.
Read:   src/core2/roll.ts, src/core2/stamina.ts, src/core2/fire.ts
Change: src/core2/roll.ts, src/core2/fire.ts, test/core2/roll.test.ts
Do:     1. Write the test "roll: costs 35 stamina and recovers": 100 reads 65 after one roll; 34.9 gives no roll and one tired event. 2. Use canRoll and spendRoll from phase 3; no refill during the roll. 3. Add action recover for 9 ticks: walking allowed, roll and fire blocked.
Check:  npm run test:one -- "roll: costs 35 stamina and recovers"
Expect: 1 pass, 0 fail
If stuck: Stamina refills in recovery, so do not count rolls in a row.
Criteria: E3.3

### S009.16  Keep rolls out of walls   [STD] [T1]
Goal:   A roll into an obstacle slides or stops at it and never passes through a 0.2 m wall.
Read:   src/core2/roll.ts, src/core2/move.ts
Change: src/core2/roll.ts, test/core2/roll.test.ts
Do:     1. Write the test "roll: walls stop the roll": roll straight and at 45 degrees into a thin wall from 1 m; he ends on the near side. 2. Move by the collision function of src/core2/move.ts each tick. 3. The roll still lasts 15 ticks when blocked.
Check:  npm run test:one -- "roll: walls stop the roll"
Expect: 1 pass, 0 fail
If stuck: 7 m/s is 0.23 m a tick; sub-step if the wall is thinner.

### S009.17  Make rolling dodge fire   [MAX] [T1]
Goal:   Enemy hit chance against a rolling soldier is 0.30 of the chance against him standing.
Read:   src/core2/aim.ts, src/core2/roll.ts, src/core2/data/index.ts, design2/player.json
Change: src/core2/aim.ts, src/core2/data/index.ts, test/core2/roll.test.ts
Do:     1. Write the test "roll: 70 percent of bullets miss": compare chances at 20 m; then 2000 seeded shots land within 3 points of 0.30 times standing. 2. Add ROLL_TARGET 0.30 to data/index.ts; assert it equals 1 minus the third roll number in design2/player.json. 3. aim.ts reads it in the target factor while the action is roll. 4. Recovery after the roll gets factor 1.0.
Check:  npm run test:one -- "roll: 70 percent of bullets miss"
Expect: 1 pass, 0 fail
If stuck: Do not also apply the moving-across 0.80 during a roll.
Criteria: E3.2

### S009.18  Break an aimer's lock   [MAX] [T1]
Goal:   Starting a roll sets aiming false on every foe and emits one lock_broken event when any foe was aiming.
Read:   src/core2/roll.ts, src/core2/types.ts
Change: src/core2/roll.ts, test/core2/roll.test.ts
Do:     1. Write the test "roll: a roll breaks a lock": two foes aiming: roll; both aiming false and one lock_broken; none aiming: no event. 2. Foe.aiming already exists. 3. Add the event kind in src/core2/types.ts. 4. Snipers in phase 51 read the event.
Check:  npm run test:one -- "roll: a roll breaks a lock"
Expect: 1 pass, 0 fail
If stuck: Emit at the first roll tick only.
Criteria: E3.2

### S009.19  Leave cover and actions on a roll   [STD] [T1]
Goal:   A roll leaves cover, drops a reload without firing, and is refused during a belt reload past half.
Read:   src/core2/reload.ts, src/core2/roll.ts, src/core2/takecover.ts
Change: src/core2/roll.ts, src/core2/takecover.ts, test/core2/roll.test.ts
Do:     1. Write the test "roll: no fire or reload while rolling": ducked, reload at 3 rounds, roll mid-way: posture open, still 3, reload gone, 0 shots. 2. Add: MMG 4 s into its 6 s reload: roll input does nothing, reload completes with 100 rounds. 3. roll.ts calls cancelReload(world) from reload.ts before starting; false refuses the roll, spending no stamina. 4. On start, set posture open and emit left_cover.
Check:  npm run test:one -- "roll: no fire or reload while rolling"
Expect: 1 pass, 0 fail
If stuck: Check the belt rule of phase 6 before adding a second one.

### S009.20  Roll into cover   [MAX] [T1]
Goal:   A roll that ends within 0.8 m of cover leaves the soldier ducked behind it.
Read:   src/core2/roll.ts, src/core2/takecover.ts
Change: src/core2/roll.ts, src/core2/takecover.ts, test/core2/roll.test.ts
Do:     1. Write the test "roll: ending at cover ducks": roll 3.5 m toward a crate starting 4 m away: ends ducked with its id; in open ground ends open. 2. On the last roll tick call the cover search; duck without needing aad. 3. Stay ducked until aad is pressed then released, or he walks away.
Check:  npm run test:one -- "roll: ending at cover ducks"
Expect: 1 pass, 0 fail
If stuck: Without the last rule, the released aad would peek him at once.
Criteria: E3.4

### S009.21  Expose him when cover breaks   [STD] [T1]
Goal:   When the cover he is ducked behind is destroyed, the soldier is open that tick and an enemy's chance is above 0.
Read:   src/core2/cover.ts, src/core2/takecover.ts, src/core2/aim.ts
Change: src/core2/takecover.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: broken cover exposes him": ducked behind a crate (120): damageCover 119 keeps him ducked; 1 more gives open and chance above 0. 2. Shots already damage and remove cover; only react to the piece being gone. 3. Emit left_cover once.
Check:  npm run test:one -- "cover: broken cover exposes him"
Expect: 1 pass, 0 fail
If stuck: A stone wall has hp 0 and never breaks.

### S009.22  Add the cover scenario and script   [MAX] [T1]
Goal:   A scripted soldier in the takecover scenario ducks, peeks, fires, ducks, rolls to the crate and ends ducked.
Read:   src/core2/scenarios/range.ts, src/core2/bot2.ts, src/core2/takecover.ts
Change: src/core2/scenarios/takecover.ts, src/core2/bot2.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: the scripted fight runs end to end": states in order ducked, peek, ducked, rolling, ducked; at least one shot. 2. Scenario takecover: 40 by 40 m, soldier (20,30), sandbag wall north of him, crate 4 m west, foes at (19,5), (21,5), (35,30). 3. Register it in src/core2/scenarios/index.ts. 4. Add bot takecover: hold aad 1 s, release 2 s, hold 1 s, roll west.
Check:  npm run test:one -- "cover: the scripted fight runs end to end"
Expect: 1 pass, 0 fail
If stuck: Keep foes static; AI arrives in phase 11.
Criteria: E2.1, E3.4

### S009.23  Keep cover and rolls in replays   [STD] [T1]
Goal:   A replayed takecover run gives the same fingerprint2, which differs when the posture or the roll ticks differ.
Read:   src/core2/fingerprint.ts, src/core2/replay.ts, src/core2/scenarios/takecover.ts
Change: src/core2/fingerprint.ts, test/core2/roll.test.ts
Do:     1. Write the test "roll: cover fights replay the same": replay the bot log: same value; then change cover posture, then roll ticks: each differs. 2. Add cover posture, its ticks, and roll or recover ticks and direction to fingerprint2. 3. Run npm run golden2 and re-record only if the new fields caused it.
Check:  npm run test:one -- "roll: cover fights replay the same"
Expect: 1 pass, 0 fail
If stuck: replay.ts already compares aad, blind and roll from pocket 1.

### S009.24  Name cover actions   [STD] [T1]
Goal:   Aad, roll, peek and blind fire have Hinglish, Hindi and English strings.
Read:   src/core/data/strings.ts, test/app/strings.test.ts
Change: test/core2/cover.test.ts
Do:     1. Write the test "cover: new buttons have words": STRINGS has ctl.aad, ctl.roll, ctl.blind and cover.broken with three non-empty entries. 2. Add: Aad, Lot, Andhadhundh goli, Aad toot gayi, with Devanagari and English. 3. No other strings change.
Check:  npm run test:one -- "cover: new buttons have words"
Expect: 1 pass, 0 fail
If stuck: Keep labels 10 characters or fewer where they sit on buttons.

### S009.25  Phase gate: Aad lena, jhaankna, lot lagana   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S009/spec.md, specs/S009/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S009/tasks.md, docs/v2/SCORE.md, specs/S009/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
