# S013 Ladne ka dhang: aad aur vaar: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S013.01 [STD] [T1] Build the walking grid
- [ ] S013.02 [STD] [T1] Find a path with A-star
- [ ] S013.03 [STD] [T1] Spend a fixed search budget each tick
- [ ] S013.04 [STD] [T1] Prefer the covered way round
- [ ] S013.05 [STD] [T1] Walk along found paths
- [ ] S013.06 [STD] [T1] List cover spots facing the threat
- [ ] S013.07 [STD] [T1] Score cover and pick one
- [ ] S013.08 [STD] [T1] Move from cover to cover
- [ ] S013.09 [STD] [T1] Never stand in the open
- [ ] S013.10 [STD] [T1] A foe fires real rounds
- [ ] S013.11 [STD] [T1] Peek, burst and duck
- [ ] S013.12 [STD] [T1] Reload only behind cover
- [ ] S013.13 [STD] [T1] Show the head before firing
- [ ] S013.14 [STD] [T1] One difficulty table
- [ ] S013.15 [STD] [T1] Wait a reaction time first
- [ ] S013.16 [STD] [T1] Enemies aim by the same rule
- [ ] S013.17 [STD] [T1] No hit without sight or through stone
- [ ] S013.18 [STD] [T1] Blind fire at the last place
- [ ] S013.19 [STD] [T1] One front arc rule for both sides
- [ ] S013.20 [MAX] [T4] Duel arena at thirty metres
- [ ] S013.21 [STD] [T4] Arena across four difficulties
- [ ] S013.22 [MAX] [T5] Picture paths and cover choices
- [ ] S013.23 [STD] [T1] Press the last-known position
- [ ] S013.24 [STD] [T1] Put combat into replays
- [ ] S013.25 [STD] [T2] Phase gate: Ladne ka dhang: aad aur vaar

### S013.01  Build the walking grid   [STD] [T1]
Goal:   A grid of one metre cells marks where a foe can stand, from the scenario's cover.
Read:   src/core2/cover.ts, src/core2/types.ts
Change: src/core2/ai/nav.ts, test/core2/nav.test.ts
Do:     1. Write the test "nav: cells under cover are closed" with these cases. 2. Cases: 20 x 20 m with one wall 1 x 6 m: its 6 cells closed, others open; a broken crate reopens its cell. 3. buildGrid(world): Uint8Array of 1 m cells, closed where a foe body overlaps cover. 4. Rebuild only when a cover piece breaks.
Check:  npm run test:one -- "nav: cells under cover are closed"
Expect: 1 pass, 0 fail
If stuck: A foe's radius is the one phase 3 uses for collision.
Criteria: F2.1

### S013.02  Find a path with A-star   [STD] [T1]
Goal:   A-star returns a walkable path between two points or says there is none.
Read:   src/core2/ai/nav.ts
Change: src/core2/ai/nav.ts, test/core2/nav.test.ts
Do:     1. Write the test "nav: a path goes round a wall" with these cases. 2. Cases: wall across the middle with one gap: path passes the gap, every cell open, no corner cutting; sealed target returns none. 3. Add findPath(grid, from, to): 8 neighbours, octile heuristic, deterministic tie order, result union found or none. 4. Drop middle points on straight runs.
Check:  npm run test:one -- "nav: a path goes round a wall"
Expect: 1 pass, 0 fail
If stuck: Break ties by cell index so replays match.
Criteria: F2.1

### S013.03  Spend a fixed search budget each tick   [STD] [T1]
Goal:   Path searches share a per-tick node budget and unfinished ones continue next tick.
Read:   src/core2/ai/nav.ts
Change: src/core2/ai/nav.ts, src/core2/types.ts, test/core2/nav.test.ts
Do:     1. Write the test "nav: searches stay inside the tick budget" with these cases. 2. Cases: 30 requests on 160 x 220: each tick expands at most 1500 nodes; all finish within 120 ticks; same result as unbudgeted. 3. Add a request queue on the world; each tick expands up to 1500 nodes, first come first served. 4. A foe keeps his old path until the new one arrives.
Check:  npm run test:one -- "nav: searches stay inside the tick budget"
Expect: 1 pass, 0 fail
If stuck: Store search state as plain arrays, not closures, so the world stays copyable.

### S013.04  Prefer the covered way round   [STD] [T1]
Goal:   A foe takes a path hidden from the soldier when it is under 1.5 times longer.
Read:   src/core2/ai/nav.ts, src/core2/los.ts
Change: src/core2/ai/nav.ts, test/core2/nav.test.ts
Do:     1. Write the test "nav: a covered path wins under half again longer": covered route 1.4x the open one is chosen; 1.6x is not. 2. Add an exposed cost per cell from the soldier's last-known position, using line of sight. 3. Run plain and covered searches; take covered when its length is under 1.5 x plain.
Check:  npm run test:one -- "nav: a covered path wins under half again longer"
Expect: 1 pass, 0 fail
If stuck: Use lastKnown, never the live soldier position.
Criteria: F2.1

### S013.05  Walk along found paths   [STD] [T1]
Goal:   Foes follow grid paths in routine, search and combat instead of straight lines.
Read:   src/core2/ai/routine.ts, src/core2/ai/nav.ts
Change: src/core2/ai/routine.ts, test/core2/nav.test.ts
Do:     1. Write the test "nav: a foe walks round a long wall": post behind a 12 m wall from the spot: walkTo arrives, path length above straight distance. 2. walkTo asks for a path when the straight line is blocked, then follows its points. 3. No path: walkTo returns stuck.
Check:  npm run test:one -- "nav: a foe walks round a long wall"
Expect: 1 pass, 0 fail
If stuck: Keep the phase 12 camp test passing.

### S013.06  List cover spots facing the threat   [STD] [T1]
Goal:   Nearby cover yields standing spots on the side away from the soldier's last-known position.
Read:   src/core2/ai/nav.ts, src/core2/cover.ts, src/core2/takecover.ts
Change: src/core2/ai/combat.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: cover spots lie behind the cover" with these cases. 2. Cases: threat north: spots are south of each piece within 15 m, on open cells; a piece 20 m away gives none. 3. Add coverSpots(world, foe, threat): one or two spots per piece within 15 m, on open grid cells. 4. Skip spots another foe has claimed.
Check:  npm run test:one -- "combat: cover spots lie behind the cover"
Expect: 1 pass, 0 fail
If stuck: Low cover needs him ducked; high cover needs a spot at its end to peek from.
Criteria: F2.1

### S013.07  Score cover and pick one   [STD] [T1]
Goal:   A foe picks the spot with the best protection, distance and line of fire.
Read:   src/core2/ai/combat.ts, src/core2/los.ts, docs/v2/enemy-bandookchi.md
Change: src/core2/ai/combat.ts, test/core2/combat.test.ts, src/core2/data/index.ts
Do:     1. Write the test "combat: the best spot protects and can shoot" with these cases. 2. Cases: of three spots it takes the one that blocks the threat, can see it when peeking and is nearer; wood loses to stone. 3. Score = 3 protected (hard 1, breakable 0.5) + 2 can fire when peeking - walk metres / 10. 4. Reject spots within 6 m of the threat. 5. Claim the chosen spot on the foe.
Check:  npm run test:one -- "combat: the best spot protects and can shoot"
Expect: 1 pass, 0 fail
If stuck: Keep the weights in COVER_SCORE in data/index.ts.
Criteria: F2.1

### S013.08  Move from cover to cover   [STD] [T1]
Goal:   A foe entering combat runs to chosen cover, and picks a new spot when his stops protecting him.
Read:   src/core2/ai/combat.ts, src/core2/ai/routine.ts, src/core2/ai/states.ts, src/core2/data/index.ts
Change: src/core2/ai/combat.ts, src/core2/ai/states.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: he runs to cover and moves when flanked" with these cases. 2. Cases: combat starts in the open: in cover within 3 s; soldier walks to his side: new spot chosen within 1 s. 3. combat state gets a sub-union: move, down, up, open. 4. combatStep: choose cover, run the path at archetype speed, then down. 5. Recheck protection once a second. Call combatStep from thinkStep in states.ts for foes in combat or lost.
Check:  npm run test:one -- "combat: he runs to cover and moves when flanked"
Expect: 1 pass, 0 fail
If stuck: Speed: bandookchi 4.0 m/s, dhaava 5.2.
Criteria: F2.1

### S013.09  Never stand in the open   [STD] [T1]
Goal:   A foe in combat with cover within 12 m never stays unprotected for more than 2 seconds.
Read:   src/core2/ai/combat.ts, src/core2/ai/nav.ts, src/core2/cover.ts
Change: src/core2/ai/combat.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: never over two seconds in the open" with these cases. 2. Cases: run 60 s of combat over 30 seeds with the soldier circling: longest open stretch, excluding running to cover, is under 2.0 s. 3. Count openFor whenever he is neither protected nor running to a claimed spot. 4. At 1.5 s force the nearest protecting spot within 12 m. 5. Running counts as open if the run exceeds 2 s; break long runs through intermediate cover. 6. The test also asserts at least 20 relocations happened, so a man who never moves cannot pass.
Check:  npm run test:one -- "combat: never over two seconds in the open"
Expect: 1 pass, 0 fail
If stuck: With no cover within 12 m he stays and fires; the test map must have cover.
Criteria: F2.1

### S013.10  A foe fires real rounds   [STD] [T1]
Goal:   A foe's shot uses the soldier's hit, damage, noise and event code.
Read:   src/core2/fire.ts, src/core2/damage.ts, src/core2/types.ts
Change: src/core2/fire.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: a foe's round is a real shot" with these cases. 2. Cases: fireShot from a bandookchi: shot event with by his id; seeded hit lowers soldier hp through applyHit; miss gives an impact; noise marked by him. 3. Split the shot resolution of src/core2/fire.ts into fireShot(world, shooter, target, chance) used by the soldier and foes. 4. Add by (shooter id) to shot and noise events, and optional blind: true to the shot event, in types.ts. 5. Soldier behaviour must not change: npm run golden2 stays green.
Check:  npm run test:one -- "combat: a foe's round is a real shot"
Expect: 1 pass, 0 fail
If stuck: Foe noise carries by, so foes do not take it for the soldier.

### S013.11  Peek, burst and duck   [STD] [T1]
Goal:   From cover a foe rises for one burst, then ducks for 0.8 to 1.6 seconds.
Read:   src/core2/ai/combat.ts, src/core2/data/weapons.ts, src/core2/fire.ts
Change: src/core2/ai/combat.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: up for one burst then down": AK: each rise fires exactly 3 shots at 600 rpm; down time between rises is 0.8 to 1.6 s, seeded. 2. down until a seeded 0.8 to 1.6 s, then up, fire the weapon's burst, down. 3. Fire through fireShot of src/core2/fire.ts.
Check:  npm run test:one -- "combat: up for one burst then down"
Expect: 1 pass, 0 fail
If stuck: Reload when the magazine empties, ducked, using the weapon reload time.
Criteria: F2.1

### S013.12  Reload only behind cover   [STD] [T1]
Goal:   A foe with an empty magazine ducks behind his cover, reloads for the weapon time and then rises.
Read:   src/core2/ai/combat.ts, src/core2/data/weapons.ts, src/core2/noise.ts
Change: src/core2/ai/combat.ts, src/core2/types.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: an empty magazine is changed ducked": AK empties after 30 shots: he ducks, stays down at least 2.6 s, never shoots meanwhile, then has 30. 2. Add rounds and reloadUntil to the Foe combat data. 3. On empty: down, emit a noise event of radius 5 marked by him, refill after the weapon reload time.
Check:  npm run test:one -- "combat: an empty magazine is changed ducked"
Expect: 1 pass, 0 fail
If stuck: Foes have endless spare magazines; drops are phase 8 data.
Criteria: F2.1

### S013.13  Show the head before firing   [STD] [T1]
Goal:   A rising foe shows his head 0.5 seconds before the first shot and a tell event says so.
Read:   src/core2/ai/combat.ts, src/core2/ai/states.ts
Change: src/core2/ai/combat.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: the head shows half a second early": each rise gives tell act "shot" 0.5 s before its first shot, within one tick; he can be hit meanwhile. 2. On rising call startTell(world, foe, "shot", 0.5); pose aim, posture peek. 3. Fire the burst when the act event for him arrives.
Check:  npm run test:one -- "combat: the head shows half a second early"
Expect: 1 pass, 0 fail
If stuck: The soldier may shoot him in the window; test one hit.

### S013.14  One difficulty table   [STD] [T1]
Goal:   The four difficulty levels exist once, equal to the design, and damage reads them.
Read:   design2/difficulty.json, src/core2/damage.ts
Change: src/core2/data/difficulty.ts, src/core2/damage.ts, test/core2/difficulty.test.ts
Do:     1. Write the test "difficulty: one table equals the design" with these cases. 2. Cases: design2/difficulty.json: damage .35 .5 .7 .9, reaction 1.4 1 .8 .65, skill .8 1 1.15 1.25, numbers .8 1 1.15 1.25, field for field. 3. Create src/core2/data/difficulty.ts: DIFFICULTY with those four numbers and ease true for rangroot and jawan. 4. Make damage.ts read it and delete DIFFICULTY_DAMAGE; the phase 7 damage test must still pass.
Check:  npm run test:one -- "difficulty: one table equals the design"
Expect: 1 pass, 0 fail
If stuck: world.difficulty already exists from phase 6, default jawan.
Criteria: F4.3

### S013.15  Wait a reaction time first   [STD] [T1]
Goal:   An enemy's first shot waits his reaction time multiplied by the difficulty factor.
Read:   src/core2/data/index.ts, src/core2/data/difficulty.ts, src/core2/ai/combat.ts
Change: src/core2/ai/combat.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: first shot waits the reaction time": bandookchi 0.9 s: rangroot 1.26, jawan 0.9, commando 0.72, sherdil 0.585 s from seeing to shot, within one tick. 2. Wait FOES2 react x DIFFICULTY[world.difficulty].reaction. 3. The 0.5 s head show counts inside that wait; use the larger of the two.
Check:  npm run test:one -- "combat: first shot waits the reaction time"
Expect: 1 pass, 0 fail
If stuck: Reaction restarts only after 2 s without sight.
Criteria: F4.2

### S013.16  Enemies aim by the same rule   [STD] [T1]
Goal:   Enemy hit chance is the accuracy rule times his skill and the difficulty skill factor.
Read:   docs/v2/ACCURACY.md, src/core2/aim.ts, src/core2/data/difficulty.ts, src/core2/data/index.ts
Change: src/core2/ai/combat.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: enemy hit chance follows skill and difficulty": AK at 30 m still, exposed target: jawan 0.396, rangroot 0.317, commando 0.455, sherdil 0.495, within 0.002. 2. Call the hit chance function of src/core2/aim.ts, then multiply by skill 0.6 x difficulty 0.8, 1.0, 1.15, 1.25. 3. Clamp 0.02 to 0.95.
Check:  npm run test:one -- "combat: enemy hit chance follows skill and difficulty"
Expect: 1 pass, 0 fail
If stuck: Do not copy the accuracy rule.
Criteria: F4.3

### S013.17  No hit without sight or through stone   [STD] [T1]
Goal:   No foe shot without blind: true lacks line of sight, and no enemy round damages the soldier through stone or sandbag.
Read:   src/core2/ai/combat.ts, src/core2/fire.ts, src/core2/los.ts, src/core2/takecover.ts
Change: src/core2/ai/combat.ts, src/core2/fire.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: no sight and no stone, no hit" with these cases. 2. Cases: 2000 ticks, walls, moving soldier: 50 or more foe shot events without blind: true, each with sight at its tick; ducked behind sandbags hp never drops; open standing it does. 3. Check line of sight from the foe's eye height before every shot; lost mid-burst, stop and duck. 4. Rounds stopped by cover emit impact on the cover.
Check:  npm run test:one -- "combat: no sight and no stone, no hit"
Expect: 1 pass, 0 fail
If stuck: Eye heights: stand 1.6, crouch 1.0, prone 0.3. Wood and tin pass class 1, thin wall class 2.
Criteria: F4.4

### S013.18  Blind fire at the last place   [STD] [T1]
Goal:   A foe with no sight may spray the last-known point at 15 percent accuracy, and only there.
Read:   src/core2/ai/combat.ts, src/core2/ai/states.ts, docs/v2/SENSES.md
Change: src/core2/ai/combat.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: blind fire goes only to the old spot" with these cases. 2. Cases: in lost state: shots aim at lastKnown, chance factor 0.15, at least 3 shots, all with blind: true; soldier 5 m away is never hit; no blind fire in other states. 3. In lost state allow up to two bursts at lastKnown whose shot events carry blind: true. 4. A blind round damages the soldier only if he is within 1 m of lastKnown, at chance x 0.15.
Check:  npm run test:one -- "combat: blind fire goes only to the old spot"
Expect: 1 pass, 0 fail
If stuck: Hard cover still stops it.
Criteria: F4.4

### S013.19  One front arc rule for both sides   [STD] [T1]
Goal:   Cover protects a foe only inside its 120 degree front arc, by the same function as for the soldier.
Read:   src/core2/takecover.ts, src/core2/damage.ts, src/core2/aim.ts
Change: src/core2/takecover.ts, src/core2/aim.ts, src/core2/damage.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: side and rear shots do full damage" with these cases. 2. Cases: foe ducked behind rock: shot from front blocked; from 90 degrees and from behind full damage 27 with INSAS, no vest. 3. Make the arc test of src/core2/takecover.ts take any body and attacker point. 4. Use it for foes in aim target factor and in damage. 5. Ducked and inside arc: hard cover 0; up: peeking 0.5; outside arc: 1.
Check:  npm run test:one -- "combat: side and rear shots do full damage"
Expect: 1 pass, 0 fail
If stuck: Two arc functions is a fail; delete any copy.
Criteria: E8.2

### S013.20  Duel arena at thirty metres   [MAX] [T4]
Goal:   One rifleman fights the test player at 30 metres and the numbers stay inside bounds.
Read:   tools/arena.ts, src/core2/bot2.ts, docs/v2/ACCURACY.md
Change: src/core2/bot2.ts, tools/arenas/duel.ts, tools/arena.ts
Do:     1. bot2: run to nearest cover when shot at, peek when the foe is showing. 2. Arena "duel": low cover each side, 30 m apart, 40 seeds, Jawan. 3. Print foe shots fired, longest open seconds, his hit rate on exposed and peeking soldier, winner counts. 4. Fail if open over 2.0 s, exposed hit rate outside 0.33..0.43, or bot wins under 60 percent. 5. End with "arena duel: OK checked N", N counting foe shots; print FAIL if N is under 200.
Check:  npm run arena -- duel
Expect: arena duel: OK checked 200 or more
If stuck: Phase 9 halves chance on a peeking soldier; report that rate separately.
Criteria: F2.1, F4.3

### S013.21  Arena across four difficulties   [STD] [T4]
Goal:   An arena measures first-shot delay and damage per minute on each of the four levels.
Read:   tools/arena.ts, src/core2/data/difficulty.ts, src/core2/ai/combat.ts
Change: tools/arenas/levels.ts, tools/arena.ts
Do:     1. Arena "levels": soldier stands exposed and immortal at 30 m from one bandookchi, 60 s, 40 seeds per level. 2. Print first-shot delay, hit rate, damage per minute. 3. Fail unless delay is within 0.1 s of 1.26, 0.9, 0.72, 0.6, and damage rises each level. 4. End with "arena levels: OK checked N", N counting seeds run over four levels; print FAIL if N is under 160.
Check:  npm run arena -- levels
Expect: arena levels: OK checked 160 or more
If stuck: Sherdil 0.585 s is above the 0.5 s head show; both must hold.
Criteria: F4.2, F4.3

### S013.22  Picture paths and cover choices   [MAX] [T5]
Goal:   A picture shows each fighter's claimed cover, his path and the cover's front arc.
Read:   tools/arena-draw.ts, tools/arena.ts, src/core2/ai/combat.ts, src/core2/ai/nav.ts
Change: tools/arena-draw.ts, tools/arenas/cover.ts, tools/arena.ts
Do:     1. Arena "cover": four bandookchi, ten cover pieces, soldier at the south edge, 6 s. 2. Draw paths as lines, claimed spots as squares, 120 degree arcs of radius 2 m. 3. Tint exposed cells, those the soldier has line of sight to. 4. With --picture write out/arena/cover.png.
Check:  SEE: npm run arena -- cover --picture; four squares, each on the far side of its cover from the soldier; no path line crosses cover; no two squares overlap.
Expect: png with four covered foes
If stuck: An exposed cell is one lineOfSight reaches from the soldier at crouch height.

### S013.23  Press the last-known position   [STD] [T1]
Goal:   A foe in lost state advances cover to cover toward the last-known point, never toward the hidden soldier.
Read:   src/core2/ai/combat.ts, src/core2/ai/states.ts
Change: src/core2/ai/combat.ts, test/core2/combat.test.ts
Do:     1. Write the test "combat: the lost push toward the old spot": soldier slips 20 m east unseen: foes' next spots are nearer lastKnown, none chosen using the new position. 2. In lost, coverSpots uses lastKnown as threat and prefers spots closer to it. 3. Stop 8 m short and wait for the alert search.
Check:  npm run test:one -- "combat: the lost push toward the old spot"
Expect: 1 pass, 0 fail
If stuck: Move the hidden soldier in the test and assert identical choices.

### S013.24  Put combat into replays   [STD] [T1]
Goal:   Changing combat sub-state, claimed spot, rounds or path changes the world fingerprint, so replays notice it.
Read:   src/core2/fingerprint.ts, test/core2/fingerprint.test.ts
Change: src/core2/fingerprint.ts, test/core2/fingerprint.test.ts, test/golden2.json
Do:     1. Write the test "fingerprint: combat sub-state and claim count": two equal worlds differ only in combat sub-state, claimed spot, rounds or path, one field at a time; each gives another fingerprint. 2. Add those fields to src/core2/fingerprint.ts, iterating in id order, numbers rounded to 0.01. 3. Run npm run golden2, note which runs moved and why, then rewrite test/golden2.json with UPDATE_GOLDEN=1. 4. Run npm run golden2 twice without the variable.
Check:  npm run test:one -- "fingerprint: combat sub-state and claim count"
Expect: 1 pass, 0 fail
If stuck: Two runs of one seed that differ mean state outside the world. Fix that before recording.

### S013.25  Phase gate: Ladne ka dhang: aad aur vaar   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S013/spec.md, specs/S013/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S013/tasks.md, docs/v2/SCORE.md, specs/S013/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
