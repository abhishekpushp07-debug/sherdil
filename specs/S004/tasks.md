Converged 2026-12-22

# S004 Nazar ki rekha aur aad: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [x] S004.01 [STD] [T1] Put the cover kinds in data
- [x] S004.02 [STD] [T1] Say which round passes what
- [x] S004.26 [STD] [T1] Preserve cover fixture contracts before the scenario migration
- [x] S004.03 [STD] [T1] Build scenarios from cover kinds
- [x] S004.27 [STD] [T1] Use kind-only cover placements in the crowd benchmark
- [x] S004.04 [STD] [T1] Break breakable cover
- [x] S004.05 [STD] [T1] Name the eye and cover heights
- [x] S004.06 [MAX] [T1] Cross rays with cover shapes
- [x] S004.07 [MAX] [T1] Trace sight over cover by height
- [x] S004.08 [MAX] [T1] Hide a crouched man behind low cover (repaired)
- [x] S004.09 [MAX] [T1] See over cover from high ground (repaired)
- [x] S004.10 [STD] [T1] Reward shooting from above
- [x] S004.11 [MAX] [T1] Stop bullets at stone and sandbags
- [x] S004.12 [STD] [T1] Let rounds through thin cover (repaired)
- [x] S004.13 [MAX] [T1] Look up cover by grid (repaired)
- [x] S004.14 [STD] [T4] Time sight for sixty foes
- [x] S004.29 [STD] [T1] Initialize clear weather and independent lamps
- [x] S004.15 [STD] [T1] Carry weather and lamps in the world
- [x] S004.16 [STD] [T1] Give every foe kind its eyes
- [x] S004.17 [STD] [T1] Set sight range by weather
- [x] S004.18 [STD] [T1] See fully beside a lamp (repaired)
- [x] S004.19 [MAX] [T1] Answer who can see whom
- [x] S004.30 [STD] [T1] Initialize an independent sight list per world
- [x] S004.20 [STD] [T1] Keep the soldier sight list
- [x] S004.21 [STD] [T1] Make a sight test ground
- [x] S004.22 [MAX] [T5] Draw cones and blocked rays
- [x] S004.23 [STD] [T1] Let the test player hide
- [x] S004.24 [STD] [T3] Re-record golden runs on purpose
- [x] S004.28 [STD] [T4] Measure blocked and clear sight in the crowd
- [x] S004.25 [STD] [T2] Phase gate: Nazar ki rekha aur aad

### S004.01  Put the cover kinds in data   [STD] [T1]
Goal:   All 15 cover kinds exist in core2 with the height, material and health of design2/cover.json.
Read:   design2/cover.json, src/core2/types.ts
Change: src/core2/data/index.ts, src/core2/cover.ts, src/core2/types.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: 15 kinds match the table": compare id, height, material and hp of every kind with design2/cover.json. 2. Type COVER_KINDS in src/core2/data/index.ts; height is low, high or wall; materials include steel and thinwall. 3. Export makeCover(kind, shape, id) from src/core2/cover.ts returning a Cover with those values.
Check:  npm run test:one -- "cover: 15 kinds match the table"
Expect: 1 pass, 0 fail
If stuck: The table has 15 kinds; hp 0 means it never breaks.
Criteria: E1.1

### S004.02  Say which round passes what   [STD] [T1]
Goal:   penetrates(material, class) is true only when the class reaches the material number in the table.
Read:   design2/cover.json, src/core2/cover.ts, src/core2/data/index.ts
Change: src/core2/data/index.ts, src/core2/cover.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: penetration follows the material table": wood, tin, ice pass class 1; thinwall class 2; steel class 3; sandbag, stone, earth never. 2. Type MATERIAL_CLASS in data/index.ts: wood 1, tin 1, ice 1, thinwall 2, steel 3, sandbag 9, stone 9, earth 9; assert against cover.json. 3. Export penetrates(material, pen).
Check:  npm run test:one -- "cover: penetration follows the material table"
Expect: 1 pass, 0 fail
If stuck: Pen classes run 0 to 3; AP rounds later add 1, still below 9.

### S004.03  Build scenarios from cover kinds   [STD] [T1]
Goal:   Scenarios place cover by kind id, and checkScenario refuses an unknown kind.
Read:   src/core2/scenario.ts, src/core2/world.ts, src/core2/cover.ts
Change: src/core2/scenario.ts, src/core2/world.ts, src/core2/scenarios/range.ts, test/core2/scenario.test.ts
Do:     1. Write the test "scenario: cover comes from known kinds": range cover has the table height and material; a kind "cloth_wall" is a problem. 2. Change Scenario2 cover entries to {kind, shape} and expand them with makeCover. 3. Update range.ts to sandbag_wall and hut_wall.
Check:  npm run test:one -- "scenario: cover comes from known kinds"
Expect: 1 pass, 0 fail
If stuck: createWorld2 must still copy shapes, not share them.
Criteria: E1.1

### S004.04  Break breakable cover   [STD] [T1]
Goal:   Damage lowers breakable cover health, removes it at zero and emits one event.
Read:   src/core2/cover.ts, src/core2/types.ts
Change: src/core2/cover.ts, src/core2/types.ts, test/core2/cover.test.ts
Do:     1. Write the test "cover: a crate breaks, a stone wall does not": crate hp 120 takes 60 twice and is gone with one cover_broken event; stone_wall_low stays. 2. Export damageCover(world, id, amount). 3. Kinds with hp 0 are untouched.
Check:  npm run test:one -- "cover: a crate breaks, a stone wall does not"
Expect: 1 pass, 0 fail
If stuck: Removing must keep the order of the other cover.

### S004.05  Name the eye and cover heights   [STD] [T1]
Goal:   Cover and eye heights are data: low 1.0, high 2.2, wall 3.0; stand 1.6, crouch 1.0, prone 0.3.
Read:   src/core2/data/index.ts, src/core2/cover.ts
Change: src/core2/data/index.ts, test/core2/los.test.ts
Do:     1. Write the test "los: heights are as designed": assert the six numbers. 2. Add COVER_HEIGHT {low, high, wall} and EYE_HEIGHT {stand, crouch, prone}. 3. Add eyeOf(soldierOrFoe) returning the height for its stance.
Check:  npm run test:one -- "los: heights are as designed"
Expect: 1 pass, 0 fail
If stuck: These are metres above the ground under the person.

### S004.06  Cross rays with cover shapes   [MAX] [T1]
Goal:   A segment reports whether and how far along it crosses a circle or a box.
Read:   src/core/geom.ts, src/core2/types.ts
Change: src/core2/los.ts, test/core2/los.test.ts
Do:     1. Write the test "los: segments cross circles and boxes": hit, miss, tangent, start inside and a corner graze for both shapes, with distances. 2. In src/core2/los.ts export crossing(from, to, shape) returning the fraction 0..1 of first contact or null. 3. No allocation beyond the result.
Check:  npm run test:one -- "los: segments cross circles and boxes"
Expect: 1 pass, 0 fail
If stuck: Use the slab method for boxes and guard zero-length directions.

### S004.07  Trace sight over cover by height   [MAX] [T1]
Goal:   lineOfSight is false when cover is taller than the ray where the ray crosses it.
Read:   src/core2/los.ts, src/core2/cover.ts, src/core2/data/index.ts
Change: src/core2/los.ts, test/core2/los.test.ts
Do:     1. Write the test "los: a high boulder hides, a low rock seen over": eye 1.6 to target 1.6: high cover midway blocks, low does not; wall blocks. 2. Export lineOfSight(world, from, eyeHeight, to, targetHeight). 3. Ray height at fraction t is eye + (target - eye) * t; blocked when it is at or below cover height.
Check:  npm run test:one -- "los: a high boulder hides, a low rock seen over"
Expect: 1 pass, 0 fail
If stuck: Ignore cover that contains the viewer: he looks out from his own rock.

### S004.08  Hide a crouched man behind low cover   [MAX] [T1]
Goal:   Cover close before a target hides him when it is as tall as his eyes, and a side view still sees him.
Read:   src/core2/los.ts, src/core2/data/index.ts
Change: src/core2/los.ts, src/core2/data/index.ts, test/core2/los.test.ts
Do:     1. Write the test "los: crouched behind low cover is unseen": target 0.8 m behind a low wall: hidden crouched and prone, seen standing; behind stone_wall_high standing: hidden in front, seen from the side. 2. Extra rule: cover within 1.5 m of the target (along the ray) hides him when his eye height is at most the cover height. 3. Without this the downward ray would see a crouched man.
Check:  npm run test:one -- "los: crouched behind low cover is unseen"
Expect: 1 pass, 0 fail
If stuck: The rule is for the target side only; cover near the viewer uses the ray height.
Criteria: C3.4

### S004.09  See over cover from high ground   [MAX] [T1]
Goal:   Ground height from zones raises eyes, targets and cover, so height changes who sees over a low wall.
Read:   src/core2/los.ts, src/core2/types.ts
Change: src/core2/los.ts, src/core2/types.ts, src/core2/data/index.ts, test/core2/los.test.ts
Do:     1. Write the test "los: height lets the viewer see over": viewer and prone target 20 m apart, low wall midway: hidden on flat; seen with the viewer on ground 6. 2. Same wall: target alone on ground 6 is seen; both standing on 0 with the wall on a ground 6 zone are hidden. 3. Export groundAt(world, pos) from zone.ground, else 0; add ground to cover crossings at their place. 4. The close-behind rule applies only if viewer ground minus target ground is under 3.
Check:  npm run test:one -- "los: height lets the viewer see over"
Expect: 1 pass, 0 fail
If stuck: Add eye heights to ground heights before interpolating.

### S004.10  Reward shooting from above   [STD] [T1]
Goal:   heightFactor is 1.15 when the shooter stands 3 metres or more above the target, else 1.
Read:   src/core2/los.ts, docs/v2/ACCURACY.md
Change: src/core2/data/index.ts, src/core2/vision.ts, test/core2/vision.test.ts
Do:     1. Write the test "vision: three metres up gives fifteen percent": difference 3 gives 1.15; 2.9 and -5 give 1. 2. Type HEIGHT_EDGE {metres 3, factor 1.15} in data/index.ts; create src/core2/vision.ts with heightFactor(world, from, to). 3. It will multiply accuracy and both ranges in phase 5.
Check:  npm run test:one -- "vision: three metres up gives fifteen percent"
Expect: 1 pass, 0 fail
If stuck: Use groundAt; stance height does not count.
Criteria: E8.1

### S004.11  Stop bullets at stone and sandbags   [MAX] [T1]
Goal:   Tracing any weapon of any penetration class through stone or sandbag cover ends the shot.
Read:   src/core2/los.ts, src/core2/cover.ts, design2/weapons.json
Change: src/core2/los.ts, test/core2/los.test.ts
Do:     1. Write the test "los: stone and sandbags stop every round": all 12 weapon pen values and pen 4, through sandbag_wall and brick_wall: blocked. 2. Export bulletPath(world, from, fromHeight, to, toHeight, pen) returning {blocked, scale, crossed cover ids}. 3. Use the same height rules as lineOfSight.
Check:  npm run test:one -- "los: stone and sandbags stop every round"
Expect: 1 pass, 0 fail
If stuck: A round passing over the cover is not stopped; aim the test at cover height.
Criteria: D8.3

### S004.12  Let rounds through thin cover   [STD] [T1]
Goal:   Each penetrable cover crossed halves a bullet, and too weak a class stops it.
Read:   src/core2/los.ts, src/core2/cover.ts
Change: src/core2/los.ts, src/core2/data/index.ts, test/core2/los.test.ts
Do:     1. Write the test "los: wood halves a round, thin wall needs class two": class 1 through a crate scale 0.5; through hut_wall blocked; class 2 scale 0.5; two crates 0.25. 2. Apply penetrates() per crossed cover and multiply 0.5. 3. List crossed ids in order so damage can break them.
Check:  npm run test:one -- "los: wood halves a round, thin wall needs class two"
Expect: 1 pass, 0 fail
If stuck: Order crossed cover by distance from the shooter.

### S004.13  Look up cover by grid   [MAX] [T1]
Goal:   A 10 metre grid gives the same sight answers as checking every cover piece.
Read:   src/core2/los.ts, src/core2/cover.ts
Change: src/core2/los.ts, src/core2/cover.ts, src/core2/data/index.ts, test/core2/los.test.ts
Do:     1. Write the test "los: grid and brute force agree": 2000 seeded rays over 150 random cover pieces agree; after removing ten pieces they still agree. 2. Build the grid lazily per cover array; rebuild when cover is removed. 3. Test only cover in cells the ray passes through. 4. Keep the brute-force path exported for the test.
Check:  npm run test:one -- "los: grid and brute force agree"
Expect: 1 pass, 0 fail
If stuck: Do not store the grid in the world; keep it in a WeakMap keyed by the cover array.

### S004.14  Time sight for sixty foes   [STD] [T4]
Goal:   With sixty sight lines traced each step, the crowd p99 step stays under 4 ms.
Read:   tools/bench2.ts, src/core2/los.ts
Change: tools/bench2.ts, src/core2/los.ts
Do:     1. In tools/bench2.ts trace 60 foe-to-soldier sight lines each timed step; print "sight lines 60" and their share of time. 2. Run npm run bench2. 3. If above budget, reduce cells visited, not the number of lines.
Check:  npm run bench2
Expect: sight lines 60 a step, p99 below 4 ms
If stuck: removing cover must replace the cover array, or the WeakMap grid goes stale.

### S004.15  Carry weather and lamps in the world   [STD] [T1]
Goal:   A scenario sets the weather and lamp positions, and the world carries both.
Read:   design2/weather.json, src/core2/types.ts, src/core2/scenario.ts, src/core2/world.ts
Change: src/core2/scenario.ts, src/core2/world.ts, src/core2/types.ts, test/core2/vision.test.ts
Do:     1. Write the test "vision: a world carries weather and lamps": a scenario with fog and one lamp gives both in the world; without them clear and none. 2. Add optional weather (clear, dusk, night, fog, blizzard, storm) and lights {pos}[] to Scenario2. 3. createWorld2 copies them onto World2 with defaults clear and empty.
Check:  npm run test:one -- "vision: a world carries weather and lamps"
Expect: 1 pass, 0 fail
If stuck: Copy the lamp array, do not share it with the scenario.

### S004.16  Give every foe kind its eyes   [STD] [T1]
Goal:   All 12 foe kinds have the sight distance and cone of design2/enemies.json, and the soldier 340 and 360.
Read:   design2/enemies.json, src/core2/data/index.ts
Change: src/core2/data/index.ts, test/core2/vision.test.ts
Do:     1. Write the test "vision: every foe kind has its eyes": all 12 kinds: sight and cone equal design2/enemies.json; soldier sight 340, cone 360. 2. Type FOE_EYES {sight, cone} for the 12 kinds in data/index.ts, for example bandookchi 45 and 110, nishanchi 220 and 40. 3. Add SOLDIER_EYES {sight 340, cone 360}.
Check:  npm run test:one -- "vision: every foe kind has its eyes"
Expect: 1 pass, 0 fail
If stuck: 340 covers the longest weapon range; automatic fire gets its own shorter limit in phase 5.

### S004.17  Set sight range by weather   [STD] [T1]
Goal:   visionRange scales each viewer base sight by the table factor for clear, fog, night and blizzard.
Read:   src/core2/vision.ts, design2/weather.json, src/core2/data/index.ts
Change: src/core2/data/index.ts, src/core2/vision.ts, test/core2/vision.test.ts
Do:     1. Write the test "vision: weather sets the range": bandookchi 45 gives 45 clear, 27 fog, 22.5 night, 18 blizzard; pehredar and soldier use their own base. 2. Type WEATHER2 in data/index.ts: clear 1, dusk 0.8, night 0.5, fog 0.6, blizzard 0.4, storm 0.4; assert against design2/weather.json. 3. Export visionRange(world, viewer): FOE_EYES or SOLDIER_EYES sight times weather.
Check:  npm run test:one -- "vision: weather sets the range"
Expect: 1 pass, 0 fail
If stuck: Night gives the soldier 170.
Criteria: B7.1

### S004.18  See fully beside a lamp   [STD] [T1]
Goal:   A target within 10 metres of a lamp is seen at full range in the dark.
Read:   src/core2/vision.ts, design2/senses.json
Change: src/core2/vision.ts, src/core2/data/index.ts, test/core2/vision.test.ts
Do:     1. Write the test "vision: lamplight beats the night": at night visionRange of a bandookchi is 45 for a target within 10 m of a lamp, 22.5 otherwise; dusk likewise. 2. Let visionRange take the target position. 3. Within 10 m of a light, dusk and night count as 1.
Check:  npm run test:one -- "vision: lamplight beats the night"
Expect: 1 pass, 0 fail
If stuck: Fog and storm are not darkness; lamps lift only dusk and night.

### S004.19  Answer who can see whom   [MAX] [T1]
Goal:   canSee combines range, stance, view cone and line of sight for soldier and foe.
Read:   src/core2/vision.ts, src/core2/los.ts, design2/senses.json, src/core2/data/index.ts
Change: src/core2/vision.ts, test/core2/vision.test.ts
Do:     1. Write the test "vision: cone, range, stance and cover all count": cone 110 misses a man behind; prone halves range; wall blocks; at night lamplight restores range. 2. Export canSee(world, viewer, target), with cones from FOE_EYES and SOLDIER_EYES. 3. Range is visionRange, given the target position for lamps, times the target stance sight factor.
Check:  npm run test:one -- "vision: cone, range, stance and cover all count"
Expect: 1 pass, 0 fail
If stuck: Use angleDiff from src/core/geom.ts for the cone.

### S004.20  Keep the soldier sight list   [STD] [T1]
Goal:   Each tick world.visible holds the ids of exactly the foes the soldier can see.
Read:   src/core2/vision.ts, src/core2/step.ts, src/core2/types.ts
Change: src/core2/vision.ts, src/core2/step.ts, src/core2/types.ts, test/core2/vision.test.ts
Do:     1. Write the test "vision: the visible list follows cover": a foe steps behind a high wall and leaves the list next tick, then returns. 2. Add visible: number[] to World2 and fill it in the senses system. 3. Order by foe id and add it to nothing else yet.
Check:  npm run test:one -- "vision: the visible list follows cover"
Expect: 1 pass, 0 fail
If stuck: Fingerprint need not hash it; it is derived each tick.

### S004.21  Make a sight test ground   [STD] [T1]
Goal:   The "sight" scenario holds low, high and wall cover with foes hidden and seen as intended.
Read:   src/core2/scenario.ts, src/core2/cover.ts
Change: src/core2/scenarios/sight.ts, test/core2/vision.test.ts
Do:     1. Write the test "vision: the sight ground hides two of four foes": after one step visible holds exactly the two foes placed in the open. 2. sight.ts: one boulder, one wall, one low rock, four foes, soldier in the middle. Register "sight" in src/core2/scenarios/index.ts. 3. Put two hidden behind boulder and wall, two open.
Check:  npm run test:one -- "vision: the sight ground hides two of four foes"
Expect: 1 pass, 0 fail
If stuck: Check the hidden foes are in range, so cover is the only reason.

### S004.22  Draw cones and blocked rays   [MAX] [T5]
Goal:   A debug picture shows cover, every foe cone and each sight ray as clear or blocked.
Read:   src/web/scenes.ts, src/core2/scenarios/sight.ts, src/core2/vision.ts
Change: src/render/debug2.ts, src/web/scenes.ts
Do:     1. src/render/debug2.ts: top-down 2D drawing of a world2 (cover shaded by height, people, cones). 2. Draw soldier-to-foe rays green if canSee, red dashed if not. 3. Register see-scene "sight" in src/web/scenes.ts running that scenario.
Check:  SEE: npm run see -- sight; four foes with cones, two green rays to open foes, two red dashed rays ending behind the boulder and wall, labels readable
Expect: picture meets every criterion
If stuck: Scale the map to fit; label each cover low, high or wall.

### S004.23  Let the test player hide   [STD] [T1]
Goal:   A bot moves to a cover spot where no foe can see it.
Read:   src/core2/bot2.ts, src/core2/vision.ts
Change: src/core2/bot2.ts, test/core2/bot.test.ts
Do:     1. Write the test "bot: hides where no foe can see": in a one-boulder two-foe world, within 10 s no foe canSee the soldier. 2. hideBot: sample points 1 m behind each cover, keep those no foe sees, walk to the nearest. 3. Crouch behind low cover. Register as "hide".
Check:  npm run test:one -- "bot: hides where no foe can see"
Expect: 1 pass, 0 fail
If stuck: Walk around the cover, not through it: aim at a side point first.

### S004.24  Re-record golden runs on purpose   [STD] [T3]
Goal:   test/golden2.json holds the new core2 fingerprints after sight and weather, and golden2 passes.
Read:   test/golden2.test.ts, test/golden2.json
Change: test/golden2.json
Do:     1. Run npm run golden2 first and note which runs moved; each must be explained by this phase. 2. Run it once with UPDATE_GOLDEN=1 to rewrite test/golden2.json. 3. Run npm run golden2 again without the variable, twice.
Check:  npm run golden2
Expect: pass 2, fail 0
If stuck: If a run moves for an unexplained reason, stop and report it instead of recording.

### S004.25  Phase gate: Nazar ki rekha aur aad   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S004/spec.md, specs/S004/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S004/tasks.md, docs/v2/SCORE.md, specs/S004/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.

## Additional integration checks

The following checks add no guide credit.

### S004.26  Preserve cover fixture contracts before the scenario migration   [STD] [T1]
Goal:   Existing tests verify materialized cover independently of the authored metadata format.
Read:   test/core2/world.test.ts, test/core2/move.test.ts, test/core2/bench.test.ts
Change: test/core2/world.test.ts, test/core2/move.test.ts, test/core2/bench.test.ts
Do:     1. Check expanded range and crowd cover against placements and the cover table, including unique instantiated IDs and rejected malformed IDs. 2. Keep the world and crowd assertions while checking the materialized records. 3. Use makeCover for the inline wall in the movement fixture.
Check:  npm run test:one -- "world: cover fixtures expand and keep their ids"
Expect: 1 pass, 0 fail
If stuck: This check prepares the fixture contracts without changing scenario or world behavior.

### S004.27  Use kind-only cover placements in the crowd benchmark   [STD] [T1]
Goal:   The crowd fixture uses cover kind placements and preserves its seeded geometry, entity count and explicit IDs.
Read:   tools/bench2.ts, test/core2/bench.test.ts, src/core2/scenario.ts
Change: tools/bench2.ts, test/core2/bench.test.ts
Do:     1. Check that all 150 crowd cover placements contain only their existing id, kind and shape. 2. Remove redundant height, material and health from the benchmark fixture. 3. Keep the seeded layout and id sequence unchanged and require the crowd to expand to the same known cover kind.
Check:  npm run test:one -- "bench: crowd placements use cover kinds"
Expect: 1 pass, 0 fail
If stuck: The benchmark workload should keep the same geometry and number of entities.

### S004.28  Measure blocked and clear sight in the crowd   [STD] [T4]
Goal:   The sixty sight calls per timed crowd tick include real obstructed and visible traces.
Read:   tools/bench2.ts, src/core2/los.ts
Change: tools/bench2.ts
Do:     1. Mix the stances of timed foe observers so some sight lines pass over the low sandbags and others meet them. 2. Preserve the seeded crowd layout, live movement and collision checks, 300 warm-up ticks, 3000 timed ticks, 60 sight lines per timed tick and the 4 ms budget. 3. Print visible and blocked line counts and require both to be nonzero.
Check:  npm run bench2
Expect: sight lines 60 a step, visible and blocked counts above 0, bumps above 0 and p99 below 4 ms
If stuck: Keep cover geometry and actor counts unchanged. Change only the observer stance mix in the benchmark.

### S004.29  Initialize clear weather and independent lamps   [STD] [T1]
Goal:   Every new world has required weather and a fresh light array before scenario overrides are introduced.
Read:   design2/weather.json, src/core2/types.ts, src/core2/world.ts, test/core2/types.test.ts
Change: src/core2/types.ts, src/core2/world.ts, test/core2/types.test.ts, test/core2/vision.test.ts
Do:     1. Write the test "vision: new worlds have independent environment defaults" for clear weather and independent empty light arrays. 2. Give World2 required weather using the six design IDs, and required lights with positions. 3. Set the defaults in createWorld2 and update the existing typed world fixture without weakening its assertions.
Check:  npm run test:one -- "vision: new worlds have independent environment defaults"
Expect: 1 pass, 0 fail
If stuck: Scenario overrides and copies arrive in S004.15.

### S004.30  Initialize an independent sight list per world   [STD] [T1]
Goal:   Every World2 has a required, initially empty visibility list that belongs to that world.
Read:   src/core2/types.ts, src/core2/world.ts, test/core2/types.test.ts
Change: src/core2/types.ts, src/core2/world.ts, test/core2/types.test.ts, test/core2/vision.test.ts
Do:     1. Write the test "vision: new worlds have independent sight lists" to check empty lists and independence after a mutation. 2. Initialize the required visible array in createWorld2 and the existing typed world fixture without weakening its assertions.
Check:  npm run test:one -- "vision: new worlds have independent sight lists"
Expect: 1 pass, 0 fail
If stuck: The senses system fills the list in S004.20.
