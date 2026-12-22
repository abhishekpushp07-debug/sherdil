# S085 Bada naksha: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S085.01 [STD] [T1] Place fourteen places on the ground plan
- [ ] S085.02 [STD] [T1] Fix the river, lake, ridge and peak
- [ ] S085.03 [STD] [T1] Vary each place by seed
- [ ] S085.04 [STD] [T1] Answer whether a point is legal ground
- [ ] S085.05 [STD] [T1] Build the path graph between places
- [ ] S085.06 [MAX] [T1] Prove every place reachable on 500 seeds
- [ ] S085.07 [STD] [T1] Keep squad starts away from the landing
- [ ] S085.08 [STD] [T1] Guarantee a firearm near every landing
- [ ] S085.09 [STD] [T1] Cut the map into 100 m chunks
- [ ] S085.10 [STD] [T1] Build only the chunks near the soldier
- [ ] S085.11 [STD] [T1] Roll loot on first visit
- [ ] S085.12 [STD] [T1] Remember changes in dropped chunks
- [ ] S085.13 [MAX] [T1] Find paths across active chunks
- [ ] S085.14 [STD] [T1] Walk the map in play2
- [ ] S085.15 [MAX] [T1] Keep the step budget across the map
- [ ] S085.16 [MAX] [T5] Stream chunk scenery in 3D
- [ ] S085.17 [MAX] [T5] Draw river, lake, ridge and peak
- [ ] S085.18 [MAX] [T2] Bound the scenery build per frame
- [ ] S085.19 [STD] [T1] Lay out the big map screen
- [ ] S085.20 [STD] [T1] Mark the soldier and his marks
- [ ] S085.21 [STD] [T1] Name the places in three languages
- [ ] S085.22 [STD] [T5] Open and close the big map
- [ ] S085.23 [MAX] [T5] Draw the big map
- [ ] S085.24 [MAX] [T5] Watch a run across a chunk border
- [ ] S085.25 [STD] [T2] Phase gate: Bada naksha

### S085.01  Place fourteen places on the ground plan   [STD] [T1]
Goal:   The fourteen places of design2/royale.json sit with their loot tiers at fixed positions on a 1600 x 2400 m map, typed in data/royale.ts.
Read:   design2/royale.json, docs/v2/ROYALE.md, src/core2/scenario.ts
Change: src/core2/data/royale.ts, src/core2/royale/map.ts, test/core2/royale-map.test.ts
Do:     1. Write the test "royale map: fourteen places sit on 1600 x 2400" in test/core2/royale-map.test.ts. 2. x,y metres: Base Camp 800,200; Phoolghati Gaon 450,400; Aaina Jheel 1200,450; Purana Pul 800,750; Aara Mill 300,850; Devdar Jungle 1150,900; Chowki 7 650,1150. 3. Garam Chashma 1350,1300; Radio Tower 250,1400; Helipad 1000,1450; Khandhar 500,1700; Top Morcha 1200,1800; Barf Ki Gufa 350,2000; Sher Choti 800,2200. 4. Type rows in data/royale.ts, name and tier as the pois array; footprint radius 60 m, no two overlap; test equals royale.json.
Check:  npm run test:one -- "royale map: fourteen places sit on 1600 x 2400"
Expect: 1 pass, 0 fail
If stuck: Tiers: Sher Choti 4; Mill, Tower, Helipad, Morcha 3; Jheel, Jungle, Chashma, Khandhar 1; rest 2.

### S085.02  Fix the river, lake, ridge and peak   [STD] [T1]
Goal:   Every seed has the same river crossed only at the bridge and one ford, the same lake, ridge with two passes and peak.
Read:   src/core2/royale/map.ts, src/core2/zones.ts, design2/royale.json
Change: src/core2/royale/map.ts, test/core2/royale-map.test.ts
Do:     1. Write the test "royale map: river lake ridge and peak are fixed" in test/core2/royale-map.test.ts. 2. River 24 m wide west to east at y 750, bridge at x 800, shallow ford at x 150. Lake radius 120 m at 1200,450. 3. Ridge of rock at y 1950, passes at x 600 and x 1100, 40 m wide. Snow zone above y 1850; peak around Sher Choti. 4. Sample every 4 m along y 750: deep water except x 795..805 and 140..160. Along y 1950: rock except both passes. 5. Assert lake, snow and ridge zones equal for seeds 1 and 99.
Check:  npm run test:one -- "royale map: river lake ridge and peak are fixed"
Expect: 1 pass, 0 fail
If stuck: Gufa and Choti lie beyond the ridge: passes must reach both.

### S085.03  Vary each place by seed   [STD] [T1]
Goal:   A seed chooses each place's 4 to 10 prefabs, rotation and offset, all inside its footprint and out of water; a seed repeats and two differ.
Read:   src/core2/royale/map.ts, src/core2/build.ts, src/core2/prefabs.ts, design2/royale.json
Change: src/core2/royale/map.ts, test/core2/royale-map.test.ts
Do:     1. Write the test "royale map: a seed repeats and another differs" in test/core2/royale-map.test.ts. 2. Per place a prefab choice list matching its description in royale.json; 4 to 10 prefabs; quarter turns; offset up to 8 m. 3. One Rng per place from seed and place index. 4. Assert over 50 seeds: count 4..10, all parts within 60 m, none in deep water; seed 1 twice equal, seeds 1 and 2 differ.
Check:  npm run test:one -- "royale map: a seed repeats and another differs"
Expect: 1 pass, 0 fail
If stuck: The lake and river places need their prefabs on the banks.

### S085.04  Answer whether a point is legal ground   [STD] [T1]
Goal:   A function says whether a point is walkable: inside the map, not deep water, rock ridge or a solid prefab part.
Read:   src/core2/royale/map.ts, src/core2/los.ts, src/core2/zones.ts
Change: src/core2/royale/map.ts, test/core2/royale-map.test.ts
Do:     1. Write the test "royale map: legal ground excludes water rock and walls" in test/core2/royale-map.test.ts. 2. Cases: lake centre no, bridge deck yes, ridge wall no, pass yes, inside a house floor yes, its wall no, x -1 no. 3. Also nearestLegal(point) searching outward in 2 m rings.
Check:  npm run test:one -- "royale map: legal ground excludes water rock and walls"
Expect: 1 pass, 0 fail
If stuck: Snow and shallow water are legal, only slower.

### S085.05  Build the path graph between places   [STD] [T1]
Goal:   A coarse road and path graph joins all fourteen places and returns a shortest route that uses the bridge, ford and passes.
Read:   src/core2/royale/map.ts, src/core2/ai/nav.ts
Change: src/core2/royale/map.ts, test/core2/royale-map.test.ts
Do:     1. Write the test "royale map: route from base camp reaches sher choti" in test/core2/royale-map.test.ts. 2. Nodes: the 14 places, ford, both passes, a few road bends; edges with length. 3. route(from, to) by Dijkstra; assert Base Camp to Sher Choti crosses bridge or ford and one pass.
Check:  npm run test:one -- "royale map: route from base camp reaches sher choti"
Expect: 1 pass, 0 fail
If stuck: No edge may cross water or the ridge except at the named crossings.

### S085.06  Prove every place reachable on 500 seeds   [MAX] [T1]
Goal:   For 500 seeds every graph edge is walkable and every place's loot spots can be reached from its graph node.
Read:   src/core2/royale/map.ts, tools/map-check.ts
Change: src/core2/royale/map.ts, test/core2/royale-map.test.ts
Do:     1. Write the test "royale map: every place is reachable on 500 seeds" in test/core2/royale-map.test.ts. 2. Per seed: flood a 2 m grid inside each footprint from the node, using the reach logic of tools/map-check.ts. 3. Sample each graph edge every 4 m for legal ground. 4. On failure remove or rotate the blocking prefab in the generator, never skip the seed.
Check:  npm run test:one -- "royale map: every place is reachable on 500 seeds"
Expect: 1 pass, 0 fail
If stuck: Keep the test under 60 s: flood footprints only, not the whole map.

### S085.07  Keep squad starts away from the landing   [STD] [T1]
Goal:   squadStarts(seed, landing) gives sixteen legal squad start points and none is within 60 m of the landing point, on 500 seeds.
Read:   src/core2/royale/map.ts, docs/v2/ROYALE.md
Change: src/core2/royale/map.ts, test/core2/royale-map.test.ts
Do:     1. Write the test "royale map: no squad within 60 m of landing on 500 seeds" in test/core2/royale-map.test.ts. 2. One squad per place, plus a second at Helipad and Sher Choti; points inside the footprint. 3. If a point is within 60 m, take another spot in that place, else move 70 to 120 m out on legal ground. 4. Per seed test 20 random landings including ones exactly on a place.
Check:  npm run test:one -- "royale map: no squad within 60 m of landing on 500 seeds"
Expect: 1 pass, 0 fail
If stuck: Starts must stay deterministic for the same seed and landing.
Criteria: F9.4

### S085.08  Guarantee a firearm near every landing   [STD] [T1]
Goal:   From every legal point there is a firearm within 60 m on legal ground, proven for 500 seeds.
Read:   src/core2/royale/map.ts, design2/loot.json
Change: src/core2/royale/map.ts, test/core2/royale-map.test.ts
Do:     1. Write the test "royale map: a firearm lies within 60 m on 500 seeds" in test/core2/royale-map.test.ts. 2. Each place gets aam gun spots from its seed: pistol, smg, insas or ak. 3. firearmFor(seed, landing): return a spot within 60 m, else add one with a magazine 10 to 40 m away. 4. Per seed test 40 random legal points; assert distance and legal ground.
Check:  npm run test:one -- "royale map: a firearm lies within 60 m on 500 seeds"
Expect: 1 pass, 0 fail
If stuck: Choose the added gun from seed and point, never from call order.
Criteria: A9.3

### S085.09  Cut the map into 100 m chunks   [STD] [T1]
Goal:   The map is 384 chunks of 100 m, each with a small summary of cover, zones, doors and loot count without building it.
Read:   src/core2/royale/map.ts, src/core2/types.ts, src/core2/scenario.ts
Change: src/core2/royale/chunks.ts, test/core2/royale-chunks.test.ts
Do:     1. Write the test "royale chunks: 384 summaries cover the map" in test/core2/royale-chunks.test.ts. 2. 16 by 24 chunks; summary {id, place, parts count, loot slots, zone kinds}. 3. chunkAt(point) and chunk bounds; a prefab belongs to the chunk of its centre.
Check:  npm run test:one -- "royale chunks: 384 summaries cover the map"
Expect: 1 pass, 0 fail
If stuck: Edge points at x 1600 or y 2400 belong to the last chunk.

### S085.10  Build only the chunks near the soldier   [STD] [T1]
Goal:   Chunks are full within R metres of the soldier, R being 250 or his longest sight plus 40 if larger, and are dropped past R plus 50.
Read:   src/core2/royale/chunks.ts, src/core2/step.ts, src/core2/aim.ts, docs/v2/ORDER.md
Change: src/core2/royale/chunks.ts, src/core2/step.ts, docs/v2/ORDER.md, test/core2/royale-chunks.test.ts
Do:     1. Write the test "royale chunks: active radius follows the longest sight" in test/core2/royale-chunks.test.ts. 2. Iron only: R 250. Carrying an 8x (320 m) or binoculars (300): R 360 or 340. Build at most 2 chunks a step. 3. Assert active sets at three positions and no churn walking back and forth across R. 4. Add the chunk system to step2, twice a second; other scenarios untouched.
Check:  npm run test:one -- "royale chunks: active radius follows the longest sight"
Expect: 1 pass, 0 fail
If stuck: The player can see 220 m or more: cover must exist wherever a foe can be shown.

### S085.11  Roll loot on first visit   [STD] [T1]
Goal:   A chunk's loot is rolled from the seed and chunk id on its first build, so visiting order never changes it.
Read:   src/core2/royale/chunks.ts, src/core2/loot.ts, design2/loot.json
Change: src/core2/royale/chunks.ts, test/core2/royale-chunks.test.ts
Do:     1. Write the test "royale chunks: loot ignores visiting order" in test/core2/royale-chunks.test.ts. 2. Seed an Rng from match seed and chunk id; roll with the loot code using the place's tier. 3. Visit a tier 1 and a tier 4 chunk in both orders: identical items, 20 or more in total. 4. Weights tier 1: 70/25/5; tier 4: 28/40/32 (aam/achha/durlabh).
Check:  npm run test:one -- "royale chunks: loot ignores visiting order"
Expect: 1 pass, 0 fail
If stuck: Outside any place use tier 1 and very few spots.

### S085.12  Remember changes in dropped chunks   [STD] [T1]
Goal:   Taken items, opened containers, broken cover and doors stay changed when a chunk is rebuilt.
Read:   src/core2/royale/chunks.ts, src/core2/containers.ts
Change: src/core2/royale/chunks.ts, test/core2/royale-chunks.test.ts
Do:     1. Write the test "royale chunks: changes survive unload and rebuild" in test/core2/royale-chunks.test.ts. 2. Store a delta per chunk: taken ids, opened, broken, door states, dropped items. 3. Take an item, open a crate, break a fence, open a door, drop a patti; walk 500 m and return. 4. Assert all five are as left.
Check:  npm run test:one -- "royale chunks: changes survive unload and rebuild"
Expect: 1 pass, 0 fail
If stuck: Deltas are part of the world, so replays and fingerprint2 see them.

### S085.13  Find paths across active chunks   [MAX] [T1]
Goal:   A foe can walk from one place to another, using the coarse route far away and the fine grid inside active chunks.
Read:   src/core2/royale/map.ts, src/core2/royale/chunks.ts, src/core2/ai/nav.ts
Change: src/core2/royale/chunks.ts, src/core2/ai/nav.ts, test/core2/royale-chunks.test.ts
Do:     1. Write the test "royale chunks: foe walks from mill to chowki" in test/core2/royale-chunks.test.ts. 2. Fine grid per active chunk, joined at borders; goal outside active area follows the coarse route. 3. Walk a foe Mill to Chowki 7 with the soldier halfway; assert arrival and no step inside walls or water.
Check:  npm run test:one -- "royale chunks: foe walks from mill to chowki"
Expect: 1 pass, 0 fail
If stuck: Cache each chunk grid; rebuild only when its cover breaks.

### S085.14  Walk the map in play2   [STD] [T1]
Goal:   npm run play2 -- royale <seed> builds the map, walks the test player from Base Camp to Sher Choti and prints one result line.
Read:   tools/play2.ts, src/core2/bot2.ts, src/core2/royale/chunks.ts, src/core2/royale/map.ts
Change: tools/play2.ts, src/core2/bot2.ts, src/core2/scenarios/royale.ts, test/core2/royale-chunks.test.ts
Do:     1. Write the test "royale chunks: test player walks base camp to sher choti" in test/core2/royale-chunks.test.ts. 2. Scenario royale takes a seed, no foes yet; register royale in src/core2/scenarios/index.ts; bot2 follows route(). 3. Assert reached sher_choti on seeds 1 and 7; print royale seed=7 walked=N m reached=sher_choti maxActive=N. 4. Run npm run play2 -- royale 7 and copy the line to evidence.md.
Check:  npm run test:one -- "royale chunks: test player walks base camp to sher choti"
Expect: 1 pass, 0 fail
If stuck: About 2100 m at 4.2 m/s is 500 s of ticks; headless is fast.

### S085.15  Keep the step budget across the map   [MAX] [T1]
Goal:   A test walks the map with 60 standing foes spread over the places and finds the step under 4 ms p99.
Read:   tools/bench2.ts, src/core2/royale/chunks.ts, src/core2/ai/lod.ts
Change: tools/bench2.ts, src/core2/royale/chunks.ts, test/core2/bench.test.ts
Do:     1. Write the test "bench: royale walk holds 4 ms p99" in test/core2/bench.test.ts. 2. Export royaleWalk(seed) from tools/bench2.ts: 60 foes, the route of pocket 14, returns ticks, foes and p99. 3. Assert 60 foes, 9000 or more ticks, p99 under 4 ms. 4. If over, build fewer chunk parts per step; do not raise the limit.
Check:  npm run test:one -- "bench: royale walk holds 4 ms p99"
Expect: 1 pass, 0 fail
If stuck: Spikes come from building a place at once: split by prefab.

### S085.16  Stream chunk scenery in 3D   [MAX] [T5]
Goal:   The 3D field builds and frees scenery per chunk, so any place shows its buildings and cover when the soldier is there.
Read:   src/render/field2/world.ts, src/core2/royale/chunks.ts, src/render/field2/cover.ts, src/web/play2.ts
Change: src/render/field2/world.ts, src/render/field2/cover.ts, src/web/play2.ts
Do:     1. Draw each active chunk into its own group; dispose geometry on drop; share materials. 2. Active chunks use real parts, so foes stand on real cover; farther places are low blocks on the horizon. 3. Open ?v2=royale with seed and start point. 4. Register see-scenes royale_mill and royale_base in src/web/scenes.ts.
Check:  SEE: npm run see -- royale_mill; sawmill sheds, log piles and a crane stand around the soldier with trees beyond; no gaps in the ground, no floating parts
Expect: mill looks built
If stuck: Use instancing for repeated parts or draw calls explode.

### S085.17  Draw river, lake, ridge and peak   [MAX] [T5]
Goal:   The river with its bridge, the lake, the snow ridge and the peak are visible as landmarks from the play camera.
Read:   src/render/field2/world.ts, src/core2/royale/map.ts, src/render/valley/landscape.ts, src/render/valley/bridge.ts
Change: src/render/field2/world.ts
Do:     1. Water planes with banks; bridge from the bridge module; ridge rocks and passes; snow ground above y 1850. 2. Register see-scenes royale_pul, royale_pass, royale_jheel and royale_choti in src/web/scenes.ts. 3. Run all four captures.
Check:  SEE: npm run see -- royale_pul && npm run see -- royale_jheel && npm run see -- royale_pass && npm run see -- royale_choti; a bridge spans blue water; the lake has a bank; the rock ridge has one visible gap; snow ground and bunkers at the summit
Expect: bridge, lake, gap, summit seen
If stuck: Water needs a lighter bank edge or it reads as a road.

### S085.18  Bound the scenery build per frame   [MAX] [T2]
Goal:   While the soldier moves 600 m, at least 20 chunks are built and no frame spends more than 8 ms building them.
Read:   src/render/field2/world.ts, tools/see.ts, src/web/play2.ts
Change: tools/walk-bench.ts, src/render/field2/world.ts, src/web/play2.ts
Do:     1. Queue chunk meshes and build within 8 ms a frame; record the worst and the number built. 2. Write tools/walk-bench.ts with the headless browser of tools/see.ts: move 600 m in steps looking ahead. 3. Print "walk-bench built=N worst=X ms OK|OVER"; exit 1 on OVER or N under 20.
Check:  node tools/walk-bench.ts
Expect: built 20 or more, worst 8 ms, OK
If stuck: Prebuild shared geometry once at load.

### S085.19  Lay out the big map screen   [STD] [T1]
Goal:   The big map fits the screen, pans and zooms from 1x to 4x, and never scrolls past the map edge.
Read:   src/app2/layout.ts, src/core2/royale/map.ts
Change: src/app2/bigmap.ts, test/app2/bigmap.test.ts
Do:     1. Write the test "bigmap: pan and zoom stay inside the map" in test/app2/bigmap.test.ts. 2. Pure bigmapView(layout, zoom, centre) with world to screen and back. 3. Pinch or plus/minus zoom; drag pans; assert round trip within 1 m in landscape and square.
Check:  npm run test:one -- "bigmap: pan and zoom stay inside the map"
Expect: 1 pass, 0 fail
If stuck: Map is tall on a wide screen: fit height, side space holds buttons.

### S085.20  Mark the soldier and his marks   [STD] [T1]
Goal:   The map shows the soldier with heading, and a tap drops or removes a mark, at most three.
Read:   src/app2/bigmap.ts, src/app2/hud2.ts, src/core2/types.ts
Change: src/app2/bigmap.ts, test/app2/bigmap.test.ts
Do:     1. Write the test "bigmap: tap adds and removes marks" in test/app2/bigmap.test.ts. 2. View gives the soldier arrow's map position and heading; assert both for two poses, such as north at Base Camp and east at the mill. 3. A tap within 16 units of a mark removes it; a fourth mark replaces the oldest; assert each. 4. Marks are screen state given to the HUD arrow, not rules.
Check:  npm run test:one -- "bigmap: tap adds and removes marks"
Expect: 1 pass, 0 fail
If stuck: A drag of more than 8 units is a pan, not a tap.

### S085.21  Name the places in three languages   [STD] [T1]
Goal:   All fourteen places have Hinglish, Hindi and English names that do not overlap on the map at 1x.
Read:   src/core/data/strings.ts, src/app2/bigmap.ts, design2/royale.json
Change: src/core/data/strings.ts, src/app2/bigmap.ts, test/app2/bigmap.test.ts
Do:     1. Write the test "bigmap: fourteen names fit without overlap" in test/app2/bigmap.test.ts. 2. Add names to src/core/data/strings.ts in all three languages. 3. Place labels below dots, shift up when they collide; assert for each language.
Check:  npm run test:one -- "bigmap: fourteen names fit without overlap"
Expect: 1 pass, 0 fail
If stuck: Fictional names only, exactly as in the table.

### S085.22  Open and close the big map   [STD] [T5]
Goal:   A tap on the corner map opens the big map state and pauses the match, and Back closes it and resumes.
Read:   src/app2/bigmap.ts, src/web/play2.ts, src/app2/layout.ts
Change: src/app2/bigmap.ts, src/web/play2.ts, test/app2/bigmap.test.ts
Do:     1. Write the test "bigmap: corner tap opens and back returns": screenStep(state, tap, layout) opens and pauses on the map box, Back resumes, other taps change nothing. 2. src/web/play2.ts calls screenStep for taps and pauses its loop from that state. 3. While open, play2 sends drags to the pan of pocket 19 and taps to the marks of pocket 20. 4. Register watch-scenario bigmap_tap: tap the corner map at 2, drag at 4, tap a mark at 6, Back at 8. Run the test.
Check:  WATCH: npm run watch -- bigmap_tap 11 --size 1280x720; the map opens after the first tap, moves with the drag, gains one mark, then Back returns to play and the soldier moves again
Expect: open, pan, mark, back
If stuck: Test both layouts; the map box is top left.

### S085.23  Draw the big map   [MAX] [T5]
Goal:   The open big map shows water, ridge, snow, roads, fourteen named places, the soldier and a Back button.
Read:   src/app2/bigmap.ts, src/core2/royale/map.ts, src/web/play2.ts
Change: src/app2/bigmap.ts, src/web/play2.ts
Do:     1. Paint terrain, roads, places and labels once to an offscreen canvas, then soldier and marks on top. 2. Draw it when the state of pocket 22 is open. 3. Register see-scene bigmap_open in src/web/scenes.ts.
Check:  SEE: npm run see -- bigmap_open; river, lake, ridge with two gaps, roads, fourteen readable names, one soldier arrow and a Back button are each visible
Expect: all listed parts visible
If stuck: Repaint the base canvas only on resize.

### S085.24  Watch a run across a chunk border   [MAX] [T5]
Goal:   Running 200 m between places shows far places on the horizon and scenery arriving without pop-in near the soldier.
Read:   src/render/field2/world.ts, src/core2/royale/chunks.ts, src/app2/look.ts
Change: src/render/field2/world.ts
Do:     1. Register watch-scenario royale_run in src/web/scenes.ts: seed 1, sprint from Chowki 7 toward Helipad. 2. At second 15 hold Nazar with a 4x for 8 s: zoom 6 times along look. 3. Inspect the sheet; raise the build radius or queue rate if anything pops. 4. Note the command and clip in evidence.md.
Check:  WATCH: npm run watch -- royale_run 30 --size 1280x720; ground stays continuous, far places stand as blocks on the horizon; no tree or building appears on empty ground on screen, also while zoomed; the soldier advances between all frames
Expect: no pop-in seen
If stuck: The horizon is always visible: keep far blocks until real parts replace them.

### S085.25  Phase gate: Bada naksha   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S085/spec.md, specs/S085/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S085/tasks.md, docs/v2/SCORE.md, specs/S085/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
