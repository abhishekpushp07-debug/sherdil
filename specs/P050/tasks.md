Converged 2026-12-22

# P050 Cover and ground: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P050.01 [SOL] [T1] Test rock walking and speed cells
- [x] P050.02 [SOL] [T1] Test rock fire cells
- [x] P050.03 [SOL] [T1] Test sandbag walking and speed cells
- [x] P050.04 [SOL] [T1] Test sandbag fire cells
- [x] P050.05 [SOL] [T1] Test post walking and speed cells
- [x] P050.06 [SOL] [T1] Test post fire cells
- [x] P050.07 [SOL] [T1] Test truck walking and speed cells
- [x] P050.08 [SOL] [T1] Test truck fire cells
- [x] P050.09 [SOL] [T1] Test wire walking and speed cells
- [x] P050.10 [SOL] [T1] Test wire fire cells
- [x] P050.11 [SOL] [T1] Test ice walking and speed cells
- [x] P050.12 [SOL] [T1] Test ice fire cells
- [x] P050.13 [SOL] [T1] Test sandbag luck follows the seed
- [x] P050.14 [SOL] [T1] Guard the core against unseeded luck
- [x] P050.15 [ASTRA] [T1] Test no tunneling for the soldier (repaired)
- [x] P050.26 [SOL] [T1] Keep the soldier clear of rocks at the perimeter
- [x] P050.16 [ASTRA] [T1] Test no tunneling between two close obstacles (repaired)
- [x] P050.17 [ASTRA] [T1] Test no tunneling for enemies (repaired)
- [x] P050.28 [SOL] [T1] Restore clearance after the final crowd push
- [x] P050.27 [SOL] [T1] Check crowd pressure against rock cover
- [x] P050.18 [SOL] [T5] Give every solid obstacle a ground shadow
- [x] P050.19 [SOL] [T5] Match drawn size to the blocking circle
- [x] P050.20 [SOL] [T5] Polish wire and ice so they read clearly
- [x] P050.21 [SOL] [T1] Test wire slows enemies too
- [x] P050.22 [SOL] [T1] Test ice speeds only the soldier
- [x] P050.23 [SOL] [T1] Assert the 150 pixel keep-out on all maps
- [x] P050.24 [SOL] [T1] Assert the 70 pixel gap on all maps
- [x] P050.29 [SOL] [T1] Refresh replays after correcting cover contacts
- [x] P050.25 [SOL] [T2] Phase gate: cover and ground

### P050.01  Test rock walking and speed cells   [SOL] [T1]
Goal:   Two tests prove whether rock blocks walking and that the soldier moves at full speed beside it.
Read:   test/core.test.ts, src/core/sim.ts, src/core/data/enemies.ts
Change: test/core.test.ts
Do:     1. Add a helper arena(kind) giving a mission 1 copy with one obstacle and no enemies. 2. Write two tests starting "cover rock move": blocks walking and speed. 3. Walk the soldier into its centre for 60 ticks and assert he stays outside radius plus 14. 4. Walk beside it, not touching, and assert one tick moves 150 divided by 30.
Check:  npm run test:one -- "cover rock move"
Expect: 2 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that cell. The world shares mission data, so copy the mission before replacing obstacles.

### P050.02  Test rock fire cells   [SOL] [T1]
Goal:   Four tests prove what rock does to enemy bullets, sniper shots, boulders and our own fire.
Read:   test/core.test.ts, src/core/combat.ts, src/core/foes.ts
Change: test/core.test.ts
Do:     1. Write four tests starting "cover rock fire": bullets, sniper, boulders, our fire. 2. Put the obstacle between shooter and target. Assert an enemy bullet dies on it. 3. Assert an aimed sniper shot does no damage. 4. Assert a boulder breaks on it, and our own bullet always passes.
Check:  npm run test:one -- "cover rock fire"
Expect: 4 pass, 0 fail
If stuck: For the sniper, set aimAt on the soldier and aimT near zero, then call updateEnemies once.

### P050.03  Test sandbag walking and speed cells   [SOL] [T1]
Goal:   Two tests prove whether sandbag blocks walking and that the soldier moves at full speed beside it.
Read:   test/core.test.ts, src/core/sim.ts, src/core/data/enemies.ts
Change: test/core.test.ts
Do:     1. Write two tests starting "cover sandbag move": blocks walking and speed. 2. Walk the soldier into its centre for 60 ticks and assert he stays outside radius plus 14. 3. Walk beside it, not touching, and assert one tick moves 150 divided by 30.
Check:  npm run test:one -- "cover sandbag move"
Expect: 2 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that cell. The world shares mission data, so copy the mission before replacing obstacles.

### P050.04  Test sandbag fire cells   [SOL] [T1]
Goal:   Four tests prove what sandbag does to enemy bullets, sniper shots, boulders and our own fire.
Read:   test/core.test.ts, src/core/combat.ts, src/core/foes.ts
Change: test/core.test.ts
Do:     1. Write four tests starting "cover sandbag fire": bullets, sniper, boulders, our fire. 2. Put the obstacle between shooter and target. Fire 1000 bullets and assert 420 to 580 die. 3. Repeat 1000 sniper shots and assert 420 to 580 hit. 4. Assert a boulder rolls past it, and our own bullet always passes.
Check:  npm run test:one -- "cover sandbag fire"
Expect: 4 pass, 0 fail
If stuck: For the sniper, set aimAt on the soldier and aimT near zero, then call updateEnemies once.

### P050.05  Test post walking and speed cells   [SOL] [T1]
Goal:   Two tests prove whether post blocks walking and that the soldier moves at full speed beside it.
Read:   test/core.test.ts, src/core/sim.ts, src/core/data/enemies.ts
Change: test/core.test.ts
Do:     1. Write two tests starting "cover post move": blocks walking and speed. 2. Walk the soldier into its centre for 60 ticks and assert he stays outside radius plus 14. 3. Walk beside it, not touching, and assert one tick moves 150 divided by 30.
Check:  npm run test:one -- "cover post move"
Expect: 2 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that cell. The world shares mission data, so copy the mission before replacing obstacles.

### P050.06  Test post fire cells   [SOL] [T1]
Goal:   Four tests prove what post does to enemy bullets, sniper shots, boulders and our own fire.
Read:   test/core.test.ts, src/core/combat.ts, src/core/foes.ts
Change: test/core.test.ts
Do:     1. Write four tests starting "cover post fire": bullets, sniper, boulders, our fire. 2. Put the obstacle between shooter and target. Assert an enemy bullet dies on it. 3. Assert an aimed sniper shot does no damage. 4. Assert a boulder breaks on it, and our own bullet always passes.
Check:  npm run test:one -- "cover post fire"
Expect: 4 pass, 0 fail
If stuck: For the sniper, set aimAt on the soldier and aimT near zero, then call updateEnemies once.

### P050.07  Test truck walking and speed cells   [SOL] [T1]
Goal:   Two tests prove whether truck blocks walking and that the soldier moves at full speed beside it.
Read:   test/core.test.ts, src/core/sim.ts, src/core/data/enemies.ts
Change: test/core.test.ts
Do:     1. Write two tests starting "cover truck move": blocks walking and speed. 2. Walk the soldier into its centre for 60 ticks and assert he stays outside radius plus 14. 3. Walk beside it, not touching, and assert one tick moves 150 divided by 30.
Check:  npm run test:one -- "cover truck move"
Expect: 2 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that cell. The world shares mission data, so copy the mission before replacing obstacles.

### P050.08  Test truck fire cells   [SOL] [T1]
Goal:   Four tests prove what truck does to enemy bullets, sniper shots, boulders and our own fire.
Read:   test/core.test.ts, src/core/combat.ts, src/core/foes.ts
Change: test/core.test.ts
Do:     1. Write four tests starting "cover truck fire": bullets, sniper, boulders, our fire. 2. Put the obstacle between shooter and target. Assert an enemy bullet dies on it. 3. Assert an aimed sniper shot does no damage. 4. Assert a boulder breaks on it, and our own bullet always passes.
Check:  npm run test:one -- "cover truck fire"
Expect: 4 pass, 0 fail
If stuck: For the sniper, set aimAt on the soldier and aimT near zero, then call updateEnemies once.

### P050.09  Test wire walking and speed cells   [SOL] [T1]
Goal:   Two tests prove whether wire blocks walking and that the soldier moves at half speed inside.
Read:   test/core.test.ts, src/core/sim.ts, src/core/data/enemies.ts
Change: test/core.test.ts
Do:     1. Write two tests starting "cover wire move": blocks walking and speed. 2. Walk the soldier across it and assert he reaches the far side. 3. Step once from its centre and assert the move is 150 times 0.5 divided by 30.
Check:  npm run test:one -- "cover wire move"
Expect: 2 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that cell. The world shares mission data, so copy the mission before replacing obstacles.

### P050.10  Test wire fire cells   [SOL] [T1]
Goal:   Four tests prove what wire does to enemy bullets, sniper shots, boulders and our own fire.
Read:   test/core.test.ts, src/core/combat.ts, src/core/foes.ts
Change: test/core.test.ts
Do:     1. Write four tests starting "cover wire fire": bullets, sniper, boulders, our fire. 2. Put the obstacle between shooter and target. Assert an enemy bullet passes through it. 3. Assert an aimed sniper shot hurts. 4. Assert a boulder rolls past it, and our own bullet always passes.
Check:  npm run test:one -- "cover wire fire"
Expect: 4 pass, 0 fail
If stuck: For the sniper, set aimAt on the soldier and aimT near zero, then call updateEnemies once.

### P050.11  Test ice walking and speed cells   [SOL] [T1]
Goal:   Two tests prove whether ice blocks walking and that the soldier moves at 1.35 times speed inside.
Read:   test/core.test.ts, src/core/sim.ts, src/core/data/enemies.ts
Change: test/core.test.ts
Do:     1. Write two tests starting "cover ice move": blocks walking and speed. 2. Walk the soldier across it and assert he reaches the far side. 3. Step once from its centre and assert the move is 150 times 1.35 divided by 30.
Check:  npm run test:one -- "cover ice move"
Expect: 2 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that cell. The world shares mission data, so copy the mission before replacing obstacles.

### P050.12  Test ice fire cells   [SOL] [T1]
Goal:   Four tests prove what ice does to enemy bullets, sniper shots, boulders and our own fire.
Read:   test/core.test.ts, src/core/combat.ts, src/core/foes.ts
Change: test/core.test.ts
Do:     1. Write four tests starting "cover ice fire": bullets, sniper, boulders, our fire. 2. Put the obstacle between shooter and target. Assert an enemy bullet passes through it. 3. Assert an aimed sniper shot hurts. 4. Assert a boulder rolls past it, and our own bullet always passes.
Check:  npm run test:one -- "cover ice fire"
Expect: 4 pass, 0 fail
If stuck: For the sniper, set aimAt on the soldier and aimT near zero, then call updateEnemies once.

### P050.13  Test sandbag luck follows the seed   [SOL] [T1]
Goal:   A test proves that two runs with one seed give identical sandbag results, shot by shot.
Read:   test/core.test.ts, src/core/combat.ts, src/core/rng.ts
Change: test/core.test.ts
Do:     1. Write the test "sandbag uses the seeded rng" firing 200 bullets through one sandbag. 2. Record which bullets stop, then repeat in a fresh world with the same seed. 3. Assert both lists match, and that another seed gives a different list. 4. Assert the world random state changed.
Check:  npm run test:one -- "sandbag uses the seeded"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that cell. Each bullet rolls only once per sandbag, because the shot remembers it.

### P050.14  Guard the core against unseeded luck   [SOL] [T1]
Goal:   A test fails if any code line under src/core calls Math.random, Date.now or new Date.
Read:   test/core.test.ts, src/core/foes.ts, src/core/combat.ts
Change: test/core.test.ts
Do:     1. Write the test "core has no unseeded luck" that reads every .ts file under src/core. 2. Remove // and block comments from each text before looking. 3. Assert none contains Math.random, Date.now or new Date, naming the file. 4. Change no game file.
Check:  npm run test:one -- "core has no unseeded"
Expect: 1 pass, 0 fail
If stuck: The comment at the top of rng.ts names Math.random, so an unstripped search fails at once.

### P050.15  Test no tunneling for the soldier   [ASTRA] [T1]
Goal:   A test proves the soldier never ends a tick inside solid cover even at the fastest speed.
Read:   test/core.test.ts, src/core/sim.ts, src/core/data/missions.ts
Change: test/rules/tunneling.test.ts
Do:     1. Write the test "no tunneling: soldier" with tiranga on and a sandbag of radius 20. 2. Walk into it from 16 directions for 90 ticks each. 3. After every tick assert distance from centre is at least radius plus 14. 4. Assert he never crosses to the far side head-on, and fix movePlayer only if this fails.
Check:  npm run test:one -- "no tunneling: soldier"
Expect: 1 pass, 0 fail
If stuck: The fastest step is about 8 pixels a tick, so a failure points at push-out order, not speed.

### P050.16  Test no tunneling between two close obstacles   [ASTRA] [T1]
Goal:   A test proves the soldier cannot be squeezed into cover beside a post or a fixed enemy.
Read:   test/core.test.ts, src/core/sim.ts, src/core/data/missions.ts
Change: test/rules/tunneling.test.ts
Do:     1. Write the test "no tunneling: pairs" with two solid circles exactly 70 apart edge to edge. 2. Walk the soldier at and between them from 16 angles with tiranga on. 3. Repeat with a bunker 70 from a rock and at a map edge. 4. Fix movePlayer only if this fails.
Check:  npm run test:one -- "no tunneling: pairs"
Expect: 1 pass, 0 fail
If stuck: Pushing out of one circle can push into the next, so assert against every circle after each tick.

### P050.17  Test no tunneling for enemies   [ASTRA] [T1]
Goal:   A test proves that no enemy kind that walks ever ends a tick inside solid cover.
Read:   test/core.test.ts, src/core/foes.ts, src/core/data/enemies.ts
Change: test/rules/tunneling.test.ts
Do:     1. Write the test "no tunneling: enemies" with a small rock between each walking kind and the soldier. 2. Run updateEnemies for 300 ticks and check distance after every tick. 3. Assert every enemy stays at least both radii from the rock centre. 4. Fix walk only if this fails.
Check:  npm run test:one -- "no tunneling: enemies"
Expect: 1 pass, 0 fail
If stuck: Kinds with speed zero never walk, so skip them; an enemy stuck behind a rock is not a failure here.

### P050.18  Give every solid obstacle a ground shadow   [SOL] [T5]
Goal:   Sandbags, posts and trucks cast the same soft shadow that rocks already have.
Read:   src/render/draw.ts, tools/peek.ts
Change: src/render/draw.ts, tools/peek.ts
Do:     1. Add one shadow helper in draw.ts, offset 5 right and 7 down. 2. Use it for rock, sandbag, post and truck; wire and ice get none. 3. Add the peek case "cover" showing all six kinds on snow.
Check:  LOOK: run node tools/peek.ts cover and open out/peek.png; four solid obstacles have shadows, wire and ice have none.
Expect: shadows under rock, sandbag, post and truck
If stuck: Draw the shadow first so it never covers the obstacle itself.

### P050.19  Match drawn size to the blocking circle   [SOL] [T5]
Goal:   What the player sees lines up with where the soldier is stopped.
Read:   src/render/draw.ts, tools/peek.ts
Change: src/render/draw.ts, tools/peek.ts
Do:     1. Add the peek case "cover-circles" drawing each kind with its radius circle over it. 2. Adjust sandbag and truck shapes so they stay within about a tenth of the circle. 3. Keep every radius and rule unchanged. 4. Keep the circle only in the peek case.
Check:  LOOK: run node tools/peek.ts cover-circles and open out/peek.png; every shape fills its circle without sticking far outside.
Expect: shapes and circles nearly coincide
If stuck: The truck is long and narrow by design, so it may fill the circle in width only.

### P050.20  Polish wire and ice so they read clearly   [SOL] [T5]
Goal:   Wire looks like something that snags and ice looks slippery, on every ground.
Read:   src/render/draw.ts, tools/peek.ts
Change: src/render/draw.ts, tools/peek.ts
Do:     1. Draw wire with a darker outline and two coils across its whole circle. 2. Give ice two more highlight strokes placed with the hash helper. 3. Add a night background row to the peek case "cover".
Check:  LOOK: run node tools/peek.ts cover and open out/peek.png; wire and ice are clear on both snow and dark ground.
Expect: all six kinds readable on two backgrounds
If stuck: Use hash for any variety so the picture is the same every frame and does not flicker.

### P050.21  Test wire slows enemies too   [SOL] [T1]
Goal:   A test proves an enemy inside wire walks at half speed.
Read:   test/core.test.ts, src/core/foes.ts, src/core/data/enemies.ts
Change: test/core.test.ts
Do:     1. Write the test "wire slows enemies" with one sipahi inside a wire circle and one outside. 2. Call updateEnemies once with the soldier far away in line. 3. Assert the wired enemy moved half as far. 4. Assert two overlapping wires still give half, not a quarter.
Check:  npm run test:one -- "wire slows enemies"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that cell. Mission 1 has no blizzard, and the enemy must not be slowed by roshni.

### P050.22  Test ice speeds only the soldier   [SOL] [T1]
Goal:   A test proves ice makes the soldier faster while enemies keep their normal speed.
Read:   test/core.test.ts, src/core/foes.ts, src/core/sim.ts
Change: test/core.test.ts
Do:     1. Write the test "ice is for the soldier only" with one ice patch. 2. Measure one tick of a sipahi on ice and off ice and assert equal moves. 3. Measure the soldier the same way and assert 1.35 times. 4. Change no rule if this passes.
Check:  npm run test:one -- "ice is for the soldier"
Expect: 1 pass, 0 fail
If stuck: It should pass at once; if it fails, fix only that cell. Drones and fast enemies follow the same walk function, so one kind is enough.

### P050.23  Assert the 150 pixel keep-out on all maps   [SOL] [T1]
Goal:   A test proves no obstacle centre is within 150 pixels of a key point on any of the 20 maps.
Read:   test/core.test.ts, src/core/data/missions.ts, src/core/types.ts
Change: test/core.test.ts
Do:     1. Write the test "layout: keep-out 150" looping over MISSIONS. 2. Key points are start, placed enemies, boxes, delivery stops, rescue base and casualties. 3. Assert every obstacle is at least 150 from each, naming mission and kind. 4. Leave missions.ts unchanged if it passes.
Check:  npm run test:one -- "layout: keep-out 150"
Expect: 1 pass, 0 fail
If stuck: Objective fields differ by kind, so switch on the objective kind to collect its points.

### P050.24  Assert the 70 pixel gap on all maps   [SOL] [T1]
Goal:   A test proves every two obstacles on every map leave at least 70 pixels of free ground.
Read:   test/core.test.ts, src/core/data/missions.ts
Change: test/core.test.ts
Do:     1. Write the test "layout: gap 70" comparing every pair on every mission. 2. Assert centre distance is at least both radii plus 70. 3. Name the mission and both obstacles in the failure message. 4. Also assert the loop really visited 20 missions, so an empty list cannot pass.
Check:  npm run test:one -- "layout: gap 70"
Expect: 1 pass, 0 fail
If stuck: If a hand-placed pair fails, stop and report it; moving obstacles changes the golden file.

### P050.25  Phase gate: cover and ground   [SOL] [T2]
Goal:   Every success line of phase 50 points at code or a passing test, and the phase is marked Converged.
Read:   specs/P050/spec.md, specs/P050/tasks.md, tools/which-tests.ts
Change: specs/P050/tasks.md
Do:     1. Walk the success list in the spec and point at the code or test for each line. 2. Append any missing work as new lines P050.26 onward, without editing earlier lines. 3. When nothing is missing, write Converged and the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test or code to point at is missing work, so append it rather than ticking it.

### P050.26  Keep the soldier clear of rocks at the perimeter   [SOL] [T1]
Goal:   A wall must not push a running soldier back into solid cover.
Read:   src/core/sim.ts
Change: src/core/sim.ts
Do:     Exercise the closest legal margin and keep the last valid step on a squeezed edge.
Check:  npm run test:one -- "no tunneling: pairs"
Expect: Stops outside the rock
If stuck: Keep the same indicators in both game views.

### P050.27  Check crowd pressure against rock cover   [SOL] [T1]
Goal:   A second walker cannot push the first into a rock.
Read:   test/rules/crowd-cover.test.ts
Change: test/rules/crowd-cover.test.ts
Do:     Test the critical contact tick and subsequent movement.
Check:  npm run test:one -- "no tunneling: crowd"
Expect: All ticks remain clear
If stuck: Keep the same indicators in both game views.

### P050.28  Restore clearance after the final crowd push   [SOL] [T1]
Goal:   Correct solid contact once per displaced walker.
Read:   src/core/foes.ts
Change: src/core/foes.ts
Do:     Exclude airborne drones and preserve the shield anchor.
Check:  npm run test:one -- "no tunneling: crowd"
Expect: No overlap
If stuck: Keep the same indicators in both game views.

### P050.29  Refresh replays after correcting cover contacts   [SOL] [T1]
Goal:   Prove both outcomes fit the existing playback cap with the corrected rules.
Read:   design/data.json, test/golden.json, test/app/replay.test.ts
Change: design/data.json, test/golden.json, test/app/replay.test.ts
Do:     Export production simulations. Compare all 200 campaign outcomes. Keep old seed checks, include both wins and losses and assert a full 13500 tick victory.
Check:  npm run test:one -- "replay: short gaps"
Expect: Four paired runs fit 20 KiB
If stuck: Keep the same indicators in both game views.

## Phase evidence

- The six movement and projectile groups in test/core.test.ts check solid, wire, ice, shot, sniper, boulder and friendly-fire rules. The sandbag tests exercise probability and one seeded roll per projectile. The source scan catches unseeded time and chance.
- test/rules/tunneling.test.ts checks 16 quantised directions and boosted movement, paired solids, narrow perimeter gaps and six ground walkers. test/rules/crowd-cover.test.ts checks the second walker's push into a rock. The existing boss anchor check still passes.
- The all-map clearance tests found at least 151.34 px to key points and 70.01 px between obstacles. The cover and cover-circles previews compare soft shadows, edges, coils and highlights on dark ground and snow.
- Two fixes affect replays. The wall clamp precedes solid push-out and rejects a squeezed step. Walking enemies check cover after their last crowd displacement. No authored map, loadout or combat value changed.
- The independent 200-run check agreed with the export. Wins went from 181 to 180 and stars from 468 to 469. Every mission won at least 5 of 10. Mission 10 and 20 now win 7 and 5 respectively. Mission 12 mean simulated duration dropped from 355.8 s to 275.1 s. Review difficulty again at P097.
- Eighteen campaign fingerprints changed, excluding missions 6 and 16. All ten Endless summaries changed. The long input check keeps the original missions and seeds and adds a 15,839-tick win on 19. Both outcomes on 10 and 19 stay within 20 KiB. Old inputs can now end differently.
