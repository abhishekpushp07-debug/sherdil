# S007 Chot ka hisaab: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S007.01 [STD] [T1] Put armour levels in data
- [ ] S007.02 [STD] [T1] Give people armour
- [ ] S007.03 [STD] [T1] Dress the soldier from the scenario
- [ ] S007.04 [STD] [T1] Soak body hits with the vest
- [ ] S007.05 [STD] [T1] Wear armour down and break it
- [ ] S007.06 [STD] [T1] Protect the head, count it double
- [ ] S007.07 [STD] [T1] Let helmet three stop one .338
- [ ] S007.08 [STD] [T1] Roll for head hits
- [ ] S007.09 [STD] [T1] Weaken damage with distance
- [ ] S007.10 [STD] [T1] Pierce wood, tin and thin walls
- [ ] S007.11 [STD] [T1] Break the cover a round crosses
- [ ] S007.12 [MAX] [T1] Send every hit through armour
- [ ] S007.13 [STD] [T1] Scale enemy damage by difficulty
- [ ] S007.14 [STD] [T1] Record who killed whom
- [ ] S007.15 [STD] [T1] Lose when the soldier dies
- [ ] S007.16 [STD] [T1] Never aim at the surrendered or civilians
- [ ] S007.17 [STD] [T1] Never harm them either
- [ ] S007.18 [STD] [T1] Hold fire near a civilian
- [ ] S007.19 [MAX] [T2] Expect range loss and head hits
- [ ] S007.20 [MAX] [T1] Count the vest in the range check
- [ ] S007.21 [MAX] [T5] Show armour bars in the picture
- [ ] S007.22 [STD] [T1] Keep replays true to damage
- [ ] S007.23 [STD] [T1] Print what happened in play
- [ ] S007.24 [STD] [T3] Re-record golden runs on purpose
- [ ] S007.25 [STD] [T2] Phase gate: Chot ka hisaab

### S007.01  Put armour levels in data   [STD] [T1]
Goal:   Vest and helmet levels 1 to 3 have the shares and durability of design2/gear.json.
Read:   design2/gear.json, src/core2/data/index.ts
Change: src/core2/data/index.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: armour numbers match the gear table": vest 0.30/120, 0.40/170, 0.55/240; helmet 0.30/80, 0.40/150, 0.55/230. 2. Type VEST and HELMET by level in src/core2/data/index.ts. 3. Parse the numbers out of the effect text in the test only.
Check:  npm run test:one -- "damage: armour numbers match the gear table"
Expect: 1 pass, 0 fail
If stuck: The table stores numbers inside sentences; do not import JSON into src/core2.

### S007.02  Give people armour   [STD] [T1]
Goal:   Soldier and foes carry vest and helmet with level and durability, foes by kind.
Read:   design2/enemies.json, src/core2/types.ts, src/core2/data/index.ts, src/core2/world.ts
Change: src/core2/data/index.ts, src/core2/types.ts, src/core2/world.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: foes wear their table vest": all 12 kinds match enemies.json vest; bandookchi left 120, bhaari 240 and helmet 2; pehredar and soldier none. 2. Add vest and helmet {level, left} or null to Soldier and Foe. 3. createWorld2 sets foe vest from the kind (helmet level 2 for bhaari only) and gives the soldier none. 4. Type FOE_VEST for the 12 kinds in data/index.ts.
Check:  npm run test:one -- "damage: foes wear their table vest"
Expect: 1 pass, 0 fail
If stuck: Enemy table has no helmet field; that bhaari rule is the whole helmet list.

### S007.03  Dress the soldier from the scenario   [STD] [T1]
Goal:   A scenario can start the soldier with a vest and helmet of any level at full durability.
Read:   src/core2/scenario.ts, src/core2/world.ts, src/core2/data/index.ts
Change: src/core2/scenario.ts, src/core2/world.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: the scenario dresses the soldier": vest 2 and helmet 1 give left 170 and 80; none given gives null. 2. Add optional kit {vest?: 1|2|3, helmet?: 1|2|3} to Scenario2. 3. createWorld2 fills the pieces from VEST and HELMET.
Check:  npm run test:one -- "damage: the scenario dresses the soldier"
Expect: 1 pass, 0 fail
If stuck: Finding and swapping armour on the ground comes in phase 8.

### S007.04  Soak body hits with the vest   [STD] [T1]
Goal:   A vest takes 30, 40 or 55 percent of body damage by level.
Read:   src/core2/data/index.ts, src/core2/types.ts
Change: src/core2/damage.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: vest levels absorb their share": a 100 damage body hit deals 70, 60, 45; no vest deals 100. 2. Create src/core2/damage.ts: applyHit(world, hit) with hit {target, part body|head, damage, by, weapon, from, distance, pen}. 3. absorbed = min(left, damage x share).
Check:  npm run test:one -- "damage: vest levels absorb their share"
Expect: 1 pass, 0 fail
If stuck: applyHit is the only function that lowers hp from now on.
Criteria: B2.1

### S007.05  Wear armour down and break it   [STD] [T1]
Goal:   Durability falls by the damage absorbed, and at zero the piece is gone with an event.
Read:   src/core2/damage.ts, src/core2/types.ts
Change: src/core2/damage.ts, src/core2/types.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: durability drops by what it absorbs": foe at 1000 hp, vest 1, 100 damage hits: left 90, 60, 30, then gone with armour_broken; the fifth deals 100. 2. Lower left by absorbed; set the piece to null at 0. 3. Emit {type:"armour_broken", who, piece}.
Check:  npm run test:one -- "damage: durability drops by what it absorbs"
Expect: 1 pass, 0 fail
If stuck: Give the target 1000 hp so he outlives the vest.
Criteria: B2.3

### S007.06  Protect the head, count it double   [STD] [T1]
Goal:   A head hit counts 2.2 times before the helmet, and helmets cut it by level and break.
Read:   src/core2/damage.ts, src/core2/data/index.ts, docs/v2/ACCURACY.md
Change: src/core2/damage.ts, src/core2/data/index.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: a head hit counts 2.2 before the helmet": 27 damage: bare 59.4, helmets 41.58, 35.64, 26.73; on 1000 hp a helmet 1 wears out and is gone. 2. Type HEAD_MULT 2.2 in data/index.ts and apply it inside applyHit for part head, then the helmet. 3. Head hits use the helmet, body hits the vest; neither covers the other part.
Check:  npm run test:one -- "damage: a head hit counts 2.2 before the helmet"
Expect: 1 pass, 0 fail
If stuck: Callers pass the unmultiplied damage.
Criteria: B2.2, D8.4

### S007.07  Let helmet three stop one .338   [STD] [T1]
Goal:   A whole level 3 helmet saves its wearer from one lethal .338 head hit.
Read:   src/core2/damage.ts, design2/gear.json
Change: src/core2/damage.ts, src/core2/types.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: helmet three survives one .338 head hit": first sniper head hit leaves 1 hp and no helmet; a second kills. 2. When a .338 head hit would kill and the helmet is level 3 at full durability, set hp 1 and remove it. 3. A damaged level 3 helmet does not save.
Check:  npm run test:one -- "damage: helmet three survives one .338 head hit"
Expect: 1 pass, 0 fail
If stuck: Full means left equals 230.

### S007.08  Roll for head hits   [STD] [T1]
Goal:   Each hit is a head hit with the weapon head chance, doubled when still and scoped.
Read:   src/core2/fire.ts, src/core2/data/weapons.ts, docs/v2/ACCURACY.md
Change: src/core2/fire.ts, src/core2/types.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: still and scoped doubles head chance": DMR over 4000 seeded hits: about 0.2 moving, 0.4 still and scoped. 2. Draw a second world.rng number after a hit and set part. 3. Add soldier.scoped, true while the held weapon is class dmr or sniper. 4. Put head on the hit event.
Check:  npm run test:one -- "damage: still and scoped doubles head chance"
Expect: 1 pass, 0 fail
If stuck: Test with a tolerance of 0.025. Shotgun and launchers have head 0.
Criteria: D8.4

### S007.09  Weaken damage with distance   [STD] [T1]
Goal:   Damage follows the same range curve as accuracy, weapon by weapon.
Read:   src/core2/damage.ts, src/core2/aim.ts
Change: src/core2/damage.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: distance weakens damage like accuracy": INSAS 27 at 45 m, 9.45 at 110, 0 at 127; AK 34 gives 30.3 at 45; hitChance falls too. 2. Export damageAt(weapon, metres, boost) = dmg x rangeFactor. 3. Use heightFactor for the boost.
Check:  npm run test:one -- "damage: distance weakens damage like accuracy"
Expect: 1 pass, 0 fail
If stuck: Import rangeFactor from aim.ts; do not copy the curve.
Criteria: D8.1

### S007.10  Pierce wood, tin and thin walls   [STD] [T1]
Goal:   Through wood, tin or a thin wall a capable round does half damage, by calibre class.
Read:   src/core2/damage.ts, src/core2/los.ts, design2/cover.json
Change: src/core2/damage.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: thin cover halves damage by class": 27 damage: through a crate class 1 gives 13.5; hut_wall class 1 nothing, class 2 13.5. 2. Add scale to the hit; applyHit multiplies by it. The test takes scale from bulletPath. 3. Assert stone gives nothing for class 3.
Check:  npm run test:one -- "damage: thin cover halves damage by class"
Expect: 1 pass, 0 fail
If stuck: Pen class follows the weapon: pistol and smg 0 cannot pass wood.
Criteria: D8.2

### S007.11  Break the cover a round crosses   [STD] [T1]
Goal:   Rounds crossing breakable cover damage it, so it can be shot away.
Read:   src/core2/fire.ts, src/core2/cover.ts
Change: src/core2/fire.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: a crate is shot to pieces": INSAS rounds remove a crate, then full damage arrives; a blocked pistol round still lowers its hp. 2. For each crossed cover id call damageCover with the weapon dmg before range loss. 3. Also damage cover that blocked the round.
Check:  npm run test:one -- "damage: a crate is shot to pieces"
Expect: 1 pass, 0 fail
If stuck: Stone has hp 0 and never changes.

### S007.12  Send every hit through armour   [MAX] [T1]
Goal:   The soldier shots reach foes only through applyHit, with head, distance and cover applied.
Read:   src/core2/fire.ts, src/core2/damage.ts
Change: src/core2/fire.ts, src/core2/damage.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: fire uses armour, range and cover": seed with a body hit first: INSAS on bandookchi at 45 m leaves 81.1 hp and 111.9 vest. 2. Replace the hp subtraction in fire.ts with applyHit. 3. Damage = damageAt, then cover scale, then head, then armour.
Check:  npm run test:one -- "damage: fire uses armour, range and cover"
Expect: 1 pass, 0 fail
If stuck: 27 x 0.30 = 8.1 absorbed, 18.9 to health.

### S007.13  Scale enemy damage by difficulty   [STD] [T1]
Goal:   Damage a foe does to the soldier is multiplied by the difficulty table.
Read:   design2/difficulty.json, src/core2/damage.ts, src/core2/data/index.ts
Change: src/core2/data/index.ts, src/core2/damage.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: difficulty scales enemy hits": 34 damage gives 11.9, 17, 23.8, 30.6 for rangroot, jawan, commando, sherdil. 2. Type DIFFICULTY_DAMAGE {0.35, 0.5, 0.7, 0.9} in data/index.ts, asserted against the file. 3. Apply when by is a foe and target the soldier, before armour. 4. The soldier own shots are never scaled.
Check:  npm run test:one -- "damage: difficulty scales enemy hits"
Expect: 1 pass, 0 fail
If stuck: world.difficulty exists from phase 6.

### S007.14  Record who killed whom   [STD] [T1]
Goal:   A death emits one kill event with killer, victim, weapon, origin and distance.
Read:   src/core2/damage.ts, src/core2/types.ts, src/core2/fire.ts
Change: src/core2/damage.ts, src/core2/fire.ts, src/core2/types.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: a kill says who, with what, from where": fields by, who, weapon, from, distance, head; one event per death. 2. Emit kill from applyHit only and remove the one in fire.ts. 3. At hp 0 further hits do nothing.
Check:  npm run test:one -- "damage: a kill says who, with what, from where"
Expect: 1 pass, 0 fail
If stuck: Death screen and statistics read this later, so keep from as a copy.

### S007.15  Lose when the soldier dies   [STD] [T1]
Goal:   A lethal enemy hit ends the run as lost with its cause attached.
Read:   src/core2/damage.ts, src/core2/step.ts, src/core2/types.ts
Change: src/core2/damage.ts, src/core2/step.ts, src/core2/types.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: the soldier death ends the run with a cause": a foe applyHit at 1 hp: after a step status lost, lost event holds the kill fields. 2. applyHit stores the soldier kill record on the world; the end system copies it into the lost event. 3. Keep it on world so later screens can read it.
Check:  npm run test:one -- "damage: the soldier death ends the run with a cause"
Expect: 1 pass, 0 fail
If stuck: Events clear each step; store the record on world, not only in events.

### S007.16  Never aim at the surrendered or civilians   [STD] [T1]
Goal:   Automatic and tapped fire never target a surrendered foe or a civilian.
Read:   src/core2/aim.ts, src/core2/types.ts, src/core2/scenario.ts
Change: src/core2/aim.ts, src/core2/scenario.ts, src/core2/world.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: aim skips surrendered and civilians": a surrendered foe and a civilian in the open draw no shot, even when tapped. 2. Add civilians {pos}[] to Scenario2 and copy them in createWorld2. 3. pickTarget drops surrendered foes and refuses such taps.
Check:  npm run test:one -- "damage: aim skips surrendered and civilians"
Expect: 1 pass, 0 fail
If stuck: Civilians are a separate list; keep them out of targeting entirely.
Criteria: E10.4

### S007.17  Never harm them either   [STD] [T1]
Goal:   The soldier's bullets and blade never hurt a surrendered foe, and nothing of his ever hurts a civilian.
Read:   src/core2/damage.ts, src/core2/types.ts, docs/v2/IZZAT2.md
Change: src/core2/damage.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: soldier hits never hurt the protected": soldier bullet and blade on a surrendered foe or civilian change nothing and emit nothing; a blast on a civilian too. 2. In applyHit return early when by is the soldier and the target is a civilian, or is surrendered and the hit is not a blast. 3. A blast can hurt a surrendered foe: docs/v2/IZZAT2.md rule 8 makes that possible and costly, and phase 16 records it. Explosions later must go through applyHit; say so in a comment. 4. Make hit.target a union (soldier, foe, civilian) and mark explosions with blast: true.
Check:  npm run test:one -- "damage: soldier hits never hurt the protected"
Expect: 1 pass, 0 fail
If stuck: Harming surrendered men by choice arrives in phase 16; this is gunfire only.
Criteria: E10.4

### S007.18  Hold fire near a civilian   [STD] [T1]
Goal:   The soldier does not fire while a civilian is within 1 metre of the line.
Read:   src/core2/fire.ts, src/core/geom.ts
Change: src/core2/fire.ts, test/core2/damage.test.ts
Do:     1. Write the test "damage: a civilian in the line holds fire": civilian 0.5 m off the line, or 2 m beyond the target: no shot; 2 m aside: shots. 2. Test the segment from the soldier to 3 m past the target with segDist from src/core/geom.ts; a civilian within 1 m holds fire. 3. Add soldier.holding "civilian" or null for the HUD. 4. Extend types only if needed.
Check:  npm run test:one -- "damage: a civilian in the line holds fire"
Expect: 1 pass, 0 fail
If stuck: Extend the end point along the soldier to target direction before calling segDist.

### S007.19  Expect range loss and head hits   [MAX] [T2]
Goal:   range2 --check includes distance loss and head hits and passes for all nine guns.
Read:   tools/range2.ts, docs/v2/ACCURACY.md, design2/weapons.json
Change: tools/range2.ts, test/core2/range2.test.ts
Do:     1. Write the test "range2: head hits shorten the kill": expected DMR kill time still and scoped is below the same with head chance 0. 2. Expected time: simulate the written rules in the tool with its own dice over 20000 trials, from design2 numbers alone. 3. Add damage falloff and head hits x2.2 to it. Never import damage.ts or fire.ts for expectations. 4. Run node tools/range2.ts all --check until clean.
Check:  node tools/range2.ts all --check
Expect: 27 rows, 9 weapons, all OK, exit 0
If stuck: Fix the side that breaks the written rule; keep the 10 percent.

### S007.20  Count the vest in the range check   [MAX] [T1]
Goal:   range2 --vest adds armour to trial and expectation, and all guns pass against vest 2.
Read:   tools/range2.ts, design2/gear.json, src/core2/damage.ts
Change: tools/range2.ts, test/core2/range2.test.ts
Do:     1. Write the test "range2: a vest lengthens the kill": insas at 45 m takes longer against vest 2 than none, and compare() for all guns at vest 2 has no failure. 2. Add --vest 0..3: dress the trial foe and add the vest to the expected simulation, numbers read from design2/gear.json. 3. Print the vest level in each row. 4. Run node tools/range2.ts all --check --vest 2.
Check:  npm run test:one -- "range2: a vest lengthens the kill"
Expect: 1 pass, 0 fail
If stuck: The expectation must not import damage.ts or fire.ts.

### S007.21  Show armour bars in the picture   [MAX] [T5]
Goal:   The debug picture shows health, vest and helmet bars with durability that fall when hit.
Read:   src/render/debug2.ts, src/web/scenes.ts, src/core2/damage.ts
Change: src/render/debug2.ts, src/web/scenes.ts, src/core/data/strings.ts
Do:     1. Add strings hud2.health, hud2.vest, hud2.helmet in three languages. 2. debug2 draws three bars with numbers; a broken piece shows an empty crossed bar. 3. Register see-scene "armour" in src/web/scenes.ts: soldier with vest 2 and helmet 1, hit by scripted applyHit at ticks 30 and 60.
Check:  SEE: npm run see -- armour --tick 90; three labelled bars, vest number below 170, helmet below 80, health below 100
Expect: picture meets every criterion
If stuck: Choose scripted damage small enough that nothing breaks by tick 90.
Criteria: B2.3

### S007.22  Keep replays true to damage   [STD] [T1]
Goal:   Fingerprint covers armour, deaths and civilians, and armed runs replay alike.
Read:   src/core2/fingerprint.ts, src/core2/types.ts
Change: src/core2/fingerprint.ts, test/core2/replay.test.ts
Do:     1. Write the test "replay: an armoured fight replays the same": fight bot on range with vest 2 replays equal; one durability point changes the value. 2. Hash vest, helmet, dead and civilians. 3. No new inputs were added in this phase.
Check:  npm run test:one -- "replay: an armoured fight replays the same"
Expect: 1 pass, 0 fail
If stuck: Round durability to 0.01 before hashing.

### S007.23  Print what happened in play   [STD] [T1]
Goal:   play2 prints kills and health left in its result line.
Read:   tools/play2.ts, src/core2/run.ts
Change: tools/play2.ts, src/core2/run.ts, test/core2/run.test.ts
Do:     1. Write the test "run: the result counts kills and health": fight bot on range gives kills 3 and hp 100. 2. Count kill events by the soldier inside runScenario. 3. Append "kills K hp H" to the play2 line.
Check:  npm run test:one -- "run: the result counts kills and health"
Expect: 1 pass, 0 fail
If stuck: Events last one tick, so count inside the loop.

### S007.24  Re-record golden runs on purpose   [STD] [T3]
Goal:   test/golden2.json holds the new core2 fingerprints after armour and damage, and golden2 passes.
Read:   test/golden2.test.ts, test/golden2.json
Change: test/golden2.json
Do:     1. Run npm run golden2 first and note which runs moved; each must be explained by this phase. 2. Run it once with UPDATE_GOLDEN=1 to rewrite test/golden2.json. 3. Run npm run golden2 again without the variable, twice.
Check:  npm run golden2
Expect: pass 2, fail 0
If stuck: If a run moves for an unexplained reason, stop and report it instead of recording.

### S007.25  Phase gate: Chot ka hisaab   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S007/spec.md, specs/S007/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S007/tasks.md, docs/v2/SCORE.md, specs/S007/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
