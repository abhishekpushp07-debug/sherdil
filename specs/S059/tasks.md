# S059 Naksha banane ka saamaan: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S059.01 [STD] [T1] Define the prefab shape and huts
- [ ] S059.02 [STD] [T1] Add house, school, armoury and bunker
- [ ] S059.03 [STD] [T1] Add trench, tower, bridge, cave, logs
- [ ] S059.04 [MAX] [T1] Build a map by placing prefabs
- [ ] S059.05 [STD] [T1] Add new ground kinds
- [ ] S059.06 [STD] [T1] Deep snow slows the soldier
- [ ] S059.07 [MAX] [T1] Footprints last 20 s and are followed
- [ ] S059.08 [STD] [T1] Kit walls break, bunker bags hold
- [ ] S059.09 [MAX] [T1] Doors open quietly or get kicked
- [ ] S059.10 [MAX] [T1] Foes open doors on their paths
- [ ] S059.11 [STD] [T1] Blow doors and shatter windows
- [ ] S059.12 [MAX] [T1] Map check: unreachable places and empty maps
- [ ] S059.13 [MAX] [T1] Map check: entries and open ground
- [ ] S059.14 [MAX] [T1] Map check: two routes, proven on the kit yard
- [ ] S059.15 [MAX] [T5] Draw buildings from the kit
- [ ] S059.16 [MAX] [T5] Draw trench, tower, bridge, cave, logs
- [ ] S059.17 [MAX] [T5] Fade roofs when the soldier is inside
- [ ] S059.18 [MAX] [T5] Draw ground kinds and footprints
- [ ] S059.19 [MAX] [T5] Broken looks and solid stone
- [ ] S059.20 [MAX] [T5] Watch cover break and expose a foe
- [ ] S059.21 [MAX] [T5] Sounds for wood, stone, glass, doors
- [ ] S059.22 [STD] [T1] Door button: kholo or laat maaro
- [ ] S059.23 [MAX] [T1] Bot uses doors and breaks cover
- [ ] S059.24 [MAX] [T4] Keep the kit fast to step
- [ ] S059.25 [STD] [T2] Phase gate: Naksha banane ka saamaan

### S059.01  Define the prefab shape and huts   [STD] [T1]
Goal:   design2/prefabs.json and src/core2/data/prefabs.ts hold equal hut, tent and wall pieces with cover parts, doors, windows, slots, lights and roof.
Read:   design2/cover.json, src/core2/types.ts, src/core2/cover.ts
Change: design2/prefabs.json, src/core2/data/prefabs.ts, src/core2/prefabs.ts, test/core2/build.test.ts
Do:     1. Write the test "build: hut, tent and walls parse with all lists": unknown cover id fails with its name. 2. Type the same table in src/core2/data/prefabs.ts (core never imports JSON); prefabs.ts holds types and a checker; the test compares both files. 3. Metres, origin at centre. Hut 6 x 5 with one door, two windows, one crate slot, one lamp. Tent 4 x 3. Walls 4 m.
Check:  npm run test:one -- "build: hut, tent and walls"
Expect: 1 pass, 0 fail
If stuck: Cover ids come from cover.json: hut_wall, brick_wall, sandbag_wall, stone_wall_low, stone_wall_high, fence, tin_sheet.

### S059.02  Add house, school, armoury and bunker   [STD] [T1]
Goal:   The table also holds a two-room house, a school, an armoury and a bunker, each with at least one door and one loot slot.
Read:   src/core2/data/prefabs.ts, src/core2/prefabs.ts
Change: design2/prefabs.json, src/core2/data/prefabs.ts, test/core2/build.test.ts
Do:     1. Write the test "build: four buildings have insides, doors and slots": house two rooms and an inner door; every room at least 2.5 m wide; data equals json. 2. House 10 x 6; school 16 x 9, three doors; armoury 8 x 6 with weapon_rack and ammo_box slots; bunker 6 x 4 sandbag and stone. 3. Every room must be at least 2.5 m wide.
Check:  npm run test:one -- "build: four buildings have"
Expect: 1 pass, 0 fail
If stuck: Do not give the bunker breakable walls.

### S059.03  Add trench, tower, bridge, cave, logs   [STD] [T1]
Goal:   The table holds trench, watch tower, bridge span, cave piece and log pile, so all twelve kit pieces exist.
Read:   src/core2/data/prefabs.ts, src/core2/prefabs.ts
Change: design2/prefabs.json, src/core2/data/prefabs.ts, test/core2/build.test.ts
Do:     1. Write the test "build: all twelve kit pieces exist": hut, house, school, armoury, tent, bunker, trench, tower, bridge, cave, logpile, wall; data equals json. 2. Trench: two berm lines 1.6 m apart. Tower: 3 x 3 posts, floor 4 m high. Bridge: 4 x 12 with rails. 3. Cave: boulder sides, 3 m passage. Log pile: log_pile parts, health 200.
Check:  npm run test:one -- "build: all twelve kit"
Expect: 1 pass, 0 fail
If stuck: A tower floor raises height for the high-ground rule; record it as part data.

### S059.04  Build a map by placing prefabs   [MAX] [T1]
Goal:   A scenario places prefabs by id, position and quarter-turn rotation, and their walls, doors, slots and lights appear merged in the world.
Read:   src/core2/data/prefabs.ts, src/core2/prefabs.ts, src/core2/scenario.ts, src/core2/world.ts
Change: src/core2/build.ts, src/core2/scenario.ts, test/core2/build.test.ts
Do:     1. Write the test "build: a turned hut lands its door on the right side": rotations 0, 90, 180, 270 move door and slot correctly. 2. In src/core2/build.ts add place(scenario, prefabId, at, turns) returning a new scenario with merged parts and unique ids. 3. Slots become containers, lights become lamps. Two huts must not share ids.
Check:  npm run test:one -- "build: a turned hut"
Expect: 1 pass, 0 fail
If stuck: Quarter turns only, so boxes stay axis aligned.

### S059.05  Add new ground kinds   [STD] [T1]
Goal:   Forest, road, rock, water, deep snow and ice join ground, snow, wood and grass, each with a speed and a noise factor.
Read:   docs/v2/SENSES.md, src/core2/scenario.ts, src/core2/noise.ts, src/core2/types.ts
Change: src/core2/data/zones.ts, src/core2/zones.ts, src/core2/noise.ts, test/core2/zones.test.ts
Do:     1. Write the test "zones: speed and noise follow the ground": deepsnow speed 0.6 noise 1.2; water 0.8, 1.2; snow 1.2 noise; grass 0.8; wood 1.5. 2. Extend the existing Zone surface union with forest, road, rock, water, deepsnow and ice; grass is the meadow ground. 3. Put factors in src/core2/data/zones.ts: forest, road, rock, ice speed and noise 1.0; keep the SURFACE_NOISE values already there. 4. Add zoneAt(world, at) in zones.ts; later zones in a list win.
Check:  npm run test:one -- "zones: speed and noise"
Expect: 1 pass, 0 fail
If stuck: Concealment rules of conceal.ts stay separate; do not change them.

### S059.06  Deep snow slows the soldier   [STD] [T1]
Goal:   In deep snow every movement speed of soldier and foes is multiplied by 0.6.
Read:   src/core2/move.ts, src/core2/zones.ts, src/core2/ai/nav.ts
Change: src/core2/move.ts, src/core2/ai/nav.ts, test/core2/zones.test.ts
Do:     1. Write the test "zones: deep snow makes walking 1.32 metres a second": run 2.52, sprint 3.6; a foe slows too. 2. Multiply speed by the ground factor in move.ts and in foe movement. 3. Stamina costs stay per second.
Check:  npm run test:one -- "zones: deep snow makes"
Expect: 1 pass, 0 fail
If stuck: walk 2.2, run 4.2, sprint 6.0 before the factor.
Criteria: B7.3

### S059.07  Footprints last 20 s and are followed   [MAX] [T1]
Goal:   Walking in deep snow leaves prints for 20 s, and a foe who sees one follows the trail to its newest end.
Read:   src/core2/zones.ts, src/core2/ai/states.ts, src/core2/ai/senses.ts
Change: src/core2/zones.ts, src/core2/ai/states.ts, src/core2/types.ts, test/core2/zones.test.ts
Do:     1. Write the test "zones: a foe follows fresh prints, then they fade": print every 1 m; gone after 600 ticks; foe at 8 m becomes suspicious and walks the trail. 2. Store world.prints as {at, tick, next}. A routine foe with a print inside his cone within 8 m is raised to suspicious. 3. He walks print to print toward newer ones; if the trail fades he looks there 8 to 12 s.
Check:  npm run test:one -- "zones: a foe follows"
Expect: 1 pass, 0 fail
If stuck: Cap prints at 200; drop the oldest first.
Criteria: B7.3

### S059.08  Kit walls break, bunker bags hold   [STD] [T1]
Goal:   On a placed map a shot-out hut wall exposes the foe behind it, while bunker sandbags stay after 500 damage.
Read:   src/core2/cover.ts, src/core2/build.ts, design2/cover.json, src/core2/los.ts
Change: src/core2/build.ts, src/core2/cover.ts, test/core2/build.test.ts
Do:     1. Write the test "build: a hut wall breaks, bunker bags hold": place hut and bunker; 250 damage on a hut wall: one cover_broken, line of sight to the foe opens. 2. In the same test give a bunker sandbag part 500 damage: it is unchanged and the bunker has at least six such parts. 3. Make placed parts use damageCover from cover.ts with their cover id health; do not write a second break system. 4. Drop a broken part from any cached sight or cover list on cover_broken.
Check:  npm run test:one -- "build: a hut wall breaks"
Expect: 1 pass, 0 fail
If stuck: Health 0 in cover.json means the part never breaks.
Criteria: E7.1, E7.2, E7.4

### S059.09  Doors open quietly or get kicked   [MAX] [T1]
Goal:   A door opens quietly with 4 m noise after a 0.8 s hold, or is kicked open at once with 25 m noise and a stun.
Read:   src/core2/prefabs.ts, src/core2/step.ts, src/core2/noise.ts, src/core2/build.ts
Change: src/core2/build.ts, src/core2/step.ts, src/core2/types.ts, test/core2/build.test.ts
Do:     1. Write the test "build: quiet door 4 m, kicked door 25 m": closed blocks sight and movement, open does not; a foe 1 m behind a kick is stunned 1 s. 2. Add Door state closed, open, broken and inputs openDoor (24 ticks, within 1.5 m) and kickDoor. 3. A kick stuns any foe within 1 m behind the door for 30 ticks.
Check:  npm run test:one -- "build: quiet door"
Expect: 1 pass, 0 fail
If stuck: nav.ts must treat closed doors as passable for foes with an opening delay.
Criteria: E7.3

### S059.10  Foes open doors on their paths   [MAX] [T1]
Goal:   A foe whose path crosses a closed door opens it after 24 ticks and walks through; a broken door needs no wait.
Read:   src/core2/build.ts, src/core2/ai/nav.ts, src/core2/ai/states.ts, src/core2/world.ts
Change: src/core2/ai/nav.ts, src/core2/ai/states.ts, src/core2/build.ts, test/core2/build.test.ts
Do:     1. Write the test "build: a foe opens a door to pass": foe sent to a room: door stays closed 23 ticks, then opens; he ends inside. 2. nav.ts treats a closed door as passable with extra cost; an open or broken one as free. 3. The walking foe stops at the door, opens it through build.ts, and emits the same quiet door event.
Check:  npm run test:one -- "build: a foe opens a door"
Expect: 1 pass, 0 fail
If stuck: Do not let a foe walk through a closed door on any path.
Criteria: E7.3

### S059.11  Blow doors and shatter windows   [STD] [T1]
Goal:   A blast breaks doors and windows, a single shot shatters a window with 20 m noise, and doors break after 100 damage.
Read:   src/core2/build.ts, src/core2/blast.ts, docs/v2/SENSES.md
Change: src/core2/build.ts, src/core2/blast.ts, src/core2/fire.ts, test/core2/build.test.ts
Do:     1. Write the test "build: blast blows the door, a shot breaks glass": C4 next to a door breaks it; one pistol round breaks a window. 2. Window is low cover until and after glass breaks: keep the sill, remove only glass, which lets grenades and sight through. 3. Door health 100. Emit doorBroke and glassBroke. 4. Export canUseDoor(world), used by both door inputs; assert false from 1.6 m and for an open or broken door.
Check:  npm run test:one -- "build: blast blows"
Expect: 1 pass, 0 fail
If stuck: Unbroken glass does not stop bullets; it shatters and the round continues.
Criteria: E7.1, E7.3

### S059.12  Map check: unreachable places and empty maps   [MAX] [T1]
Goal:   node tools/map-check.ts with a scenario name reports unreachable places, no cover or no places, and exits 1.
Read:   src/core2/build.ts, src/core2/scenario.ts, src/core2/ai/nav.ts, src/core2/objectives.ts
Change: tools/map-check.ts, src/core2/scenarios/index.ts, test/core2/mapcheck.test.ts
Do:     1. Write the test "mapcheck: sealed room and empty map are reported": a slot in a doorless box, a map with nothing, and an unknown name each give code 1. 2. Export checkMap(scenario): string[] and main(name): number; main calls SCENARIOS[name]() and prints problems, then `map-check <name>: N problems`. 3. Check loot slots, containers, items and objective positions: flood from the start on 0.5 m cells; doors and ropes pass; reach 1.5 m. 4. Report "no cover" for an empty cover list and "no places" for no objectives, slots or items. Run main only from the command line.
Check:  npm run test:one -- "mapcheck: sealed room"
Expect: 1 pass, 0 fail
If stuck: Zero problems must never come from zero things checked.

### S059.13  Map check: entries and open ground   [MAX] [T1]
Goal:   The map check also reports fewer than 3 edge entry points and open stretches over 25 m between consecutive step places.
Read:   tools/map-check.ts, src/core2/scenario.ts, src/core2/ai/nav.ts, src/core2/objectives.ts
Change: tools/map-check.ts, test/core2/mapcheck.test.ts
Do:     1. Write the test "mapcheck: two entries and a bare field": two edge entries reports entries; two step places 40 m apart with no cover between reports open stretch. 2. Count reachable scenario entries of kind edge; fewer than 3 is a problem. 3. On the shortest path between consecutive objective positions, a point is open when no cover lies within 3 m. 4. A run of open points longer than 25 m is one problem, printed with both step ids and its length.
Check:  npm run test:one -- "mapcheck: two entries"
Expect: 1 pass, 0 fail
If stuck: The fixtures need other cover elsewhere, so only the intended problem appears.

### S059.14  Map check: two routes, proven on the kit yard   [MAX] [T1]
Goal:   The map check reports a missing second route, and a kit yard with all twelve pieces passes all five checks.
Read:   tools/map-check.ts, src/core2/data/prefabs.ts, src/core2/build.ts, src/core2/scenarios/index.ts
Change: tools/map-check.ts, src/core2/scenarios/kityard.ts, src/core2/scenarios/index.ts, test/core2/mapcheck.test.ts
Do:     1. Write the test "mapcheck: one corridor fails, kit yard passes": corridor fixture reports routes; kityard holds all twelve piece ids and main returns 0. 2. Second route: block cells within 2 m of the first path, except 6 m around both ends, and search again. 3. Report when none exists or 70% or more of its cells lie within 1 m of the first path. 4. Add kityard, 120 x 120 m, every ground kind, 3 edge entries, two routes, a slot inside each building; register kityard in src/core2/scenarios/index.ts.
Check:  npm run test:one -- "mapcheck: one corridor fails"
Expect: 1 pass, 0 fail
If stuck: If a room is unreachable, fix the prefab data, not the checker.

### S059.15  Draw buildings from the kit   [MAX] [T5]
Goal:   Hut, house, school, armoury, tent and bunker stand in 3D with walls, doors and windows matching their rule shapes.
Read:   src/core2/data/prefabs.ts, src/render/field2/cover.ts, src/render/valley/outpost.ts, src/render/valley/object-geometry.ts
Change: src/render/field2/cover.ts, src/render/field2/world.ts, src/core2/scenarios/kityard.ts
Do:     1. Build walls from each part's box with block and part; reuse the timber, stone and snow-cap look of makePost in outpost.ts. 2. Sandbags use makeSandbags; tent is canvas slopes; bunker is bags and stone with a slit. 3. Register the see-scene kit-buildings in src/web/scenes.ts. Hut, house, school, armoury, tent and bunker in an arc 20 to 40 m ahead of the soldier, roofs on.
Check:  SEE: npm run see -- kit-buildings --size 2400x1080; six buildings visible; hut, house, school and armoury each show a door and a window gap; tent sloped, bunker has a slit
Expect: six distinct buildings
If stuck: Merge geometry per building; one draw call each plus doors.

### S059.16  Draw trench, tower, bridge, cave, logs   [MAX] [T5]
Goal:   Trench, tower, bridge span, cave piece, log pile and walls are recognisable and read as low or high cover.
Read:   src/core2/data/prefabs.ts, src/render/field2/cover.ts, src/render/valley/bridge-deck.ts, src/render/valley/object-cover.ts
Change: src/render/field2/cover.ts, src/core2/scenarios/kityard.ts
Do:     1. Bridge planks reuse timberDeck; cave sides reuse makeRock; ice uses makeIce; fence and wire reuse makeWire. 2. Low cover reaches the soldier's waist, high cover above his head. 3. Register the see-scene kit-pieces in src/web/scenes.ts. Trench, tower, bridge span, cave piece, log pile and wall, in an arc ahead of the soldier, a figure beside each.
Check:  SEE: npm run see -- kit-pieces --size 2400x1080; six pieces each beside a figure; trench two banks, tower platform overhead, bridge two rails, cave walls flank passage, logs waist high, wall overhead
Expect: six readable pieces
If stuck: Keep the tower open so the soldier on it stays visible.

### S059.17  Fade roofs when the soldier is inside   [MAX] [T5]
Goal:   Inside a building its roof and near wall fade so the soldier and foes are visible; outside they are solid.
Read:   src/render/field2/cover.ts, src/render/field2/world.ts, src/core2/data/prefabs.ts, src/core2/scenarios/kityard.ts
Change: src/render/field2/cover.ts, src/render/field2/world.ts, src/core2/scenarios/kityard.ts
Do:     1. Fade the roof over 0.25 s when the soldier is within the prefab roof area. 2. Cut whichever wall stands between camera and soldier to waist height, updating as look turns. 3. Register the see-scene kit-inside in src/web/scenes.ts. Soldier inside the school, another school-sized building beside it; also kit-outside, same view, soldier outside.
Check:  SEE: npm run see -- kit-inside --size 2400x1080; soldier, inner door and loot crate visible inside, near wall cut to waist height, neighbouring building still has its roof
Expect: inside fully readable
If stuck: Foes inside the same building become visible only by line of sight rules, not by the fade.

### S059.18  Draw ground kinds and footprints   [MAX] [T5]
Goal:   Grass, forest, road, rock, water, snow, deep snow and ice each look different, and prints from world.prints show, fainter in their last 4 s.
Read:   src/render/field2/world.ts, src/render/valley/land-floor.ts, src/core2/zones.ts, src/core2/scenarios/kityard.ts
Change: src/render/field2/world.ts, src/render/field2/fx2.ts, src/core2/scenarios/kityard.ts
Do:     1. Tint each zone with a floor material: water flat and dark, ice glossy, deep snow with drifts, the others plainly different colours. 2. Draw boot marks in fx2.ts from world.prints, opacity falling over their last 4 s. Do not use the old footTracks code. 3. Register the see-scene kit-zones in src/web/scenes.ts. Eight 2 m strips, listed order left to right, 10 m ahead of the soldier. 4. In the scene seed two print trails on the deep snow strip, aged 2 s and 18 s.
Check:  SEE: npm run see -- kit-zones --size 2400x1080; eight ground strips side by side, each unlike its neighbours; two print trails on deep snow, one clearly fainter than the other
Expect: eight grounds, two trails
If stuck: Removal after 20 s is already tested with the print rules; draw only what the list holds.
Criteria: B7.3

### S059.19  Broken looks and solid stone   [MAX] [T5]
Goal:   Broken crate, fence, logs, lamp, window and door show wreckage, while sandbags and stone look heavy and only puff dust.
Read:   src/render/field2/cover.ts, src/render/field2/fx2.ts, src/render/valley/object-cover.ts, src/core2/scenarios/kityard.ts
Change: src/render/field2/cover.ts, src/render/field2/fx2.ts, src/core2/scenarios/kityard.ts
Do:     1. Swap broken pieces for low splinters; glass leaves a jagged frame; broken door hangs off. 2. Wood hits throw chips, stone and bags throw dust, never a crack. 3. Register the see-scene kit-broken in src/web/scenes.ts. Intact and broken crate, fence, log pile, lamp, window and door side by side, plus sandbags and stone, each with a dust puff.
Check:  SEE: npm run see -- kit-broken --size 2400x1080; six intact and broken pairs; each broken one has a gap or lies below knee height; sandbags and stone whole, each with dust
Expect: broken versus solid obvious
If stuck: Wreckage must not look like cover that still works.
Criteria: E7.1, E7.4

### S059.20  Watch cover break and expose a foe   [MAX] [T5]
Goal:   In motion a foe ducks behind a crate, the crate splinters under fire and he is then hit.
Read:   src/core2/scenarios/kityard.ts, src/render/field2/cover.ts, src/core2/build.ts
Change: src/core2/scenarios/kityard.ts, src/render/field2/cover.ts
Do:     1. Register the watch-scenario kit-break in src/web/scenes.ts. Foe behind a crate, AK fires until it breaks, then hits him; then kick one door, blow another. 2. Show splinters for 0.6 s and remove the piece the same frame it stops blocking. 3. Also kick one door and blow another.
Check:  WATCH: npm run watch -- kit-break 20; crate splinters and vanishes, the foe behind is then hit, one door swings open, a second door bursts
Expect: burst, hit, two doors
If stuck: If the foe moves away first, make him a post foe in this script.
Criteria: E7.2

### S059.21  Sounds for wood, stone, glass, doors   [MAX] [T5]
Goal:   Wood break, stone hit, glass, quiet door, kicked door and snow step exist as six distinct synthesised cues.
Read:   src/web/mixer.ts, src/web/play2.ts, src/audio/sfx.ts, tools/hear.ts
Change: src/audio/world.ts, src/web/play2.ts, src/web/cues.ts
Do:     1. In src/audio/world.ts add synthesised cues for the six sounds. 2. Play them from cover_broken, coverHit, glassBroke, door events and footsteps in deepsnow. 3. Register the hear-cue kit in src/web/cues.ts playing the six in that order, 1 s apart. 4. Export one function from src/audio/world.ts mapping game events to cue names; play2 and the hear-cue kit both go through it. 5. The hear-cue kit feeds it scripted events in the order heard, never calling a recipe directly.
Check:  HEAR: npm run hear -- kit; six distinct sounds: splinter crack, dull stone tick, glass, soft creak, hard bang, snow crunch
Expect: six distinct sounds
If stuck: Quiet door must be clearly softer than the kick.
Criteria: E7.1, E7.3

### S059.22  Door button: kholo or laat maaro   [STD] [T1]
Goal:   Near a closed door a tap kicks it and a hold opens it quietly, labelled in three languages.
Read:   src/app2/controls2.ts, src/app2/hud2.ts, src/core/data/strings.ts, src/core2/build.ts
Change: src/app2/controls2.ts, src/app2/hud2.ts, test/app2/build.test.ts
Do:     1. Write the test "build: tap kicks, hold opens the door": from 1.6 m no button; under 8 ticks sends kickDoor, a full hold openDoor; STRINGS has both labels in three languages. 2. Label the buttons Kholo / खोलो / Open and Laat / लात / Kick, with rows in src/core/data/strings.ts. 3. Show a ring while holding; show the button only when canUseDoor from build.ts is true.
Check:  npm run test:one -- "build: tap kicks, hold"
Expect: 1 pass, 0 fail
If stuck: A released half-finished hold must not count as a kick.
Criteria: E7.3

### S059.23  Bot uses doors and breaks cover   [MAX] [T1]
Goal:   The test player enters every kit building, opens doors quietly near foes and shoots a crate to reach a hidden foe.
Read:   src/core2/bot2.ts, src/core2/build.ts, src/core2/scenarios/kityard.ts
Change: src/core2/bot2.ts, test/core2/build.test.ts
Do:     1. Write the test "build: bot loots buildings and breaks a crate": within 180 s all slots visited, the hidden foe dead, a door near a foe opened quietly. 2. Bot opens quietly if a foe is within 25 m, else kicks. 3. If a foe stays behind breakable cover 5 s, fire at the cover.
Check:  npm run test:one -- "build: bot loots buildings"
Expect: 1 pass, 0 fail
If stuck: Give the bot an AK and 90 rounds in the yard.
Criteria: E7.2, E7.3

### S059.24  Keep the kit fast to step   [MAX] [T4]
Goal:   bench2 prints a kit line with core step p99 under 4 ms, and exits 1 above it.
Read:   tools/bench2.ts, src/core2/build.ts, src/core2/scenarios/kityard.ts, src/core2/zones.ts
Change: tools/bench2.ts, src/core2/build.ts, src/core2/zones.ts
Do:     1. Add bench2 case kit: build kityard with 60 foes and 200 footprints and step it 900 ticks. 2. Print one line `kit: p99 N ms`; exit 1 at 4 ms or more. 3. If over, remove per-tick rebuilding or allocation in build.ts lookups or the footprint list in zones.ts.
Check:  npm run bench2
Expect: kit: p99 under 4 ms
If stuck: Time only the core step; drawing is judged by the capture pockets.

### S059.25  Phase gate: Naksha banane ka saamaan   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S059/spec.md, specs/S059/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S059/tasks.md, docs/v2/SCORE.md, specs/S059/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
