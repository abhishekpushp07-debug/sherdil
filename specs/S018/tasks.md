# S018 Naya khel 3D me: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S018.01 [MAX] [T1] Place the soldier from World2
- [ ] S018.02 [MAX] [T1] Pose crouch and prone
- [ ] S018.03 [MAX] [T1] Pose duck and peek
- [ ] S018.04 [MAX] [T1] Animate the roll
- [ ] S018.05 [MAX] [T1] Model the weapon silhouettes
- [ ] S018.06 [MAX] [T1] Sling the other weapons
- [ ] S018.07 [MAX] [T1] Show the pack size
- [ ] S018.08 [MAX] [T1] Model the cover kinds and door
- [ ] S018.09 [STD] [T1] Build the show scenario
- [ ] S018.10 [MAX] [T1] Draw a whole world
- [ ] S018.11 [STD] [T1] Turn the look toward a bearing
- [ ] S018.12 [STD] [T1] Zoom by distance and sight
- [ ] S018.13 [MAX] [T1] Stand the camera behind the soldier
- [ ] S018.14 [MAX] [T1] Show a core2 world at ?v2=show
- [ ] S018.15 [STD] [T5] Wrap the mountains all round
- [ ] S018.16 [MAX] [T1] Pose enemies by state
- [ ] S018.17 [MAX] [T5] Check soldier poses and enemy states
- [ ] S018.18 [MAX] [T5] Model the loot on the ground
- [ ] S018.19 [MAX] [T1] Draw tracers, flashes and impacts
- [ ] S018.20 [MAX] [T5] Watch a fight in 3D
- [ ] S018.21 [MAX] [T1] Keep the draw load small
- [ ] S018.22 [MAX] [T5] Check the camp in landscape and on an open Fold
- [ ] S018.23 [MAX] [T5] Watch the view swing to a far man
- [ ] S018.24 [MAX] [T1] See the soldier behind cover
- [ ] S018.25 [STD] [T2] Phase gate: Naya khel 3D me

### S018.01  Place the soldier from World2   [MAX] [T1]
Goal:   A field2 soldier stands at the core2 soldier's position and facing, one metre to one unit, and changes nothing in the world.
Read:   src/render/valley/soldier.ts, src/render/valley/movement.ts, src/core2/types.ts, test/app/valley-cast.test.ts
Change: src/render/field2/soldier.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: soldier model follows the world soldier": world at (12, 8) facing east: root at x 12, z 8, turned by yaw; world deep-equal after update. 2. Wrap makePlayerSoldier and performer; performer expects game units, so multiply metres by METRE from camera.ts. 3. Walking and running use the existing stride from world ticks.
Check:  npm run test:one -- "field2: soldier model follows the world soldier"
Expect: 1 pass, 0 fail
If stuck: Copy the node test setup from the valley cast test if fabric textures need it.

### S018.02  Pose crouch and prone   [MAX] [T1]
Goal:   The head bone sits about 1.6 m high standing, at most 1.15 crouched and at most 0.5 prone.
Read:   src/render/field2/soldier.ts, src/render/field2/stance.ts, test/app2/field2.test.ts, src/core2/types.ts
Change: src/render/field2/soldier.ts, test/app2/field2.test.ts, src/render/field2/stance.ts
Do:     1. Write the test "field2: crouch and prone have low silhouettes": set each stance, update; head bone about 1.45 standing, under 1.15 crouched, under 0.5 prone; feet above -0.05. 2. Call applyStance from field2/stance.ts after figure.pose; do not write a second pose. 3. Drive its crouch and prone amounts from soldier.stance and soldier.change.ticksLeft, not wall time.
Check:  npm run test:one -- "field2: crouch and prone have low silhouettes"
Expect: 1 pass, 0 fail
If stuck: Do not edit the valley soldier; pose its bones from field2.

### S018.03  Pose duck and peek   [MAX] [T1]
Goal:   Ducked and peeking are clearly different shapes behind cover.
Read:   src/render/field2/soldier.ts, src/core2/takecover.ts, src/core2/types.ts
Change: src/render/field2/soldier.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: ducked and peeking read differently": same place, ducked then peek: peek head at least 0.3 higher, ducked head at most 1.0, both face the cover. 2. Ducked: deep knees, shoulders against cover, rifle held upright close to chest. 3. Peek: rise, rifle shouldered over the top.
Check:  npm run test:one -- "field2: ducked and peeking read differently"
Expect: 1 pass, 0 fail
If stuck: Use the posture facing, not the movement facing.

### S018.04  Animate the roll   [MAX] [T1]
Goal:   During a roll the body turns one full forward turn over 15 ticks and is back upright on the last tick.
Read:   src/render/field2/soldier.ts, src/core2/roll.ts
Change: src/render/field2/soldier.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: roll tumbles and ends upright": sample roll ticks 0, 7, 15: pitch 0, about half a turn, 0; hips above ground throughout. 2. Tuck knees and head, rotate about the hips, direction from the roll state. 3. Derive the pose only from the roll tick, so pauses repeat exactly.
Check:  npm run test:one -- "field2: roll tumbles and ends upright"
Expect: 1 pass, 0 fail
If stuck: Rotating about the root sinks the head underground; pivot at hip height.

### S018.05  Model the weapon silhouettes   [MAX] [T1]
Goal:   weaponMesh gives each of the 12 weapon ids its own small model with a length between 0.3 and 1.3 m.
Read:   src/render/valley/soldier-rifle.ts, src/render/valley/object-geometry.ts, design2/weapons.json
Change: src/render/field2/weapons.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: twelve weapons have distinct silhouettes": every weapon id builds; bounding length 0.2 to 1.4 m; no two have the same size and part count. 2. Build with block and link from object-geometry.ts; cache geometry per id. 3. Mark shapes: khukri curve, shotgun thick barrel, lmg bipod and box, sniper long scope, rocket fat tube.
Check:  npm run test:one -- "field2: twelve weapons have distinct silhouettes"
Expect: 1 pass, 0 fail
If stuck: Read the id list from design2/weapons.json in the test.

### S018.06  Sling the other weapons   [MAX] [T1]
Goal:   A soldier holding one long gun and carrying a second shows one in his hands and the other on his back.
Read:   src/render/field2/soldier.ts, src/render/field2/weapons.ts, src/core2/slots.ts
Change: src/render/field2/soldier.ts, src/render/field2/weapons.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: both long weapons show on the back": soldier.gun AK, soldier.stowed INSAS: AK mesh at hands, INSAS on chest bone behind; swap reverses them. 2. With the pistol or khukri in soldier.hand, both long guns are slung, crossed and visible. 3. Hide the built-in valley rifle when the held gun differs. 4. An empty slot shows nothing.
Check:  npm run test:one -- "field2: both long weapons show on the back"
Expect: 1 pass, 0 fail
If stuck: Slung guns must sit behind the pack, not inside it.
Criteria: D9.4

### S018.07  Show the pack size   [MAX] [T1]
Goal:   Pack levels 0 to 3 give no pack and three clearly larger packs on the soldier's back.
Read:   src/render/field2/soldier.ts, src/render/valley/soldier-gear.ts, src/core2/inventory.ts
Change: src/render/field2/soldier.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: pack level shows on the soldier": bounding volume of the pack rises at each soldier.pack level by at least 30 percent; level 0 adds none. 2. Attach pack meshes to the pack or chest bone; hide the valley field pack's extra bulk if it masks size. 3. Vest and helmet levels may stay as the existing armour.
Check:  npm run test:one -- "field2: pack level shows on the soldier"
Expect: 1 pass, 0 fail
If stuck: If the built-in pack is part of the skin, scale a separate shell around it.
Criteria: A5.3

### S018.08  Model the cover kinds and door   [MAX] [T1]
Goal:   Each of the 15 cover kinds builds a model whose height matches its class: low near 1.0 m, high or wall at least 2.0 m.
Read:   design2/cover.json, src/render/valley/objects.ts, src/render/valley/object-cover.ts, src/core2/cover.ts
Change: src/render/field2/cover.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: cover pieces show low or high": all 15 COVER_KINDS build, count asserted; top 0.8 to 1.2 for low, 2.0 to 3.0 otherwise. 2. Reuse makeRock, makeSandbags, makePost, makeTruck, makeIce, makeWire where they fit. 3. Colour by material: wood brown, tin grey, stone slate, sandbag hessian, ice pale; follow the World2 footprint; broken cover disappears. 4. Add doorMesh(open) here too; assert the open leaf leaves the frame clear. World doors arrive in phase 59.
Check:  npm run test:one -- "field2: cover pieces show low or high"
Expect: 1 pass, 0 fail
If stuck: Scale a reused model in y to meet the height class.

### S018.09  Build the show scenario   [STD] [T1]
Goal:   A show scenario holds the soldier with three weapons and a pack, one camp of cover, loot and foes in each state.
Read:   src/core2/types.ts, src/core2/scenarios/index.ts, src/core2/world.ts, src/core2/cover.ts
Change: src/core2/scenarios/show.ts, src/core2/scenarios/index.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: show scenario holds one of everything": after poseShow, 8 cover kinds, 8 items, and foes routine, suspicious, alert, combat, surrendered and one dead. 2. Add src/core2/scenarios/show.ts, register it in scenarios/index.ts; camp of 20 by 20 m north of the soldier. 3. Export poseShow(world): after createWorld2 it sets each foe's state and the dead one's hp 0.
Check:  npm run test:one -- "field2: show scenario holds one of everything"
Expect: 1 pass, 0 fail
If stuck: If the scenario format cannot set a foe state, set it after createWorld2 in this file.

### S018.10  Draw a whole world   [MAX] [T1]
Goal:   drawWorld2(world2, view) places ground, sky, cover and soldier from the world, leaves the world unchanged and repeats identically.
Read:   src/render/valley/mission.ts, src/render/valley/atmosphere.ts, src/render/field2/soldier.ts, src/render/field2/cover.ts
Change: src/render/field2/world.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: drawWorld2 only reads the world": call twice on the show world; world deep-equal; node positions equal; no new nodes second time. 2. Add makeView2(image, world) holding scene, camera and pools, and drawWorld2(world2, view). 3. Ground from makeLandscape at map size; sky and light from atmosphere; fog density 0.002 so 320 m still shows. Assert it. 4. Dispose with release from release.ts.
Check:  npm run test:one -- "field2: drawWorld2 only reads the world"
Expect: 1 pass, 0 fail
If stuck: Night, fog, blizzard map to the existing light() arguments.

### S018.11  Turn the look toward a bearing   [STD] [T1]
Goal:   Look reaches a bearing 90 degrees off in 0.75 s without overshoot; calm mode takes 1.5 s.
Read:   design2/view.json, test/app2/field2.test.ts
Change: src/app2/look.ts, test/app2/field2.test.ts
Do:     1. Write the test "look: turns at most 120 degrees a second": 0 to 90: equal by tick 23, not tick 21, never above 90; calm by 45; 350 to 10 goes clockwise. 2. Look is a compass heading in degrees, 0 north, clockwise. Add src/app2/look.ts: turnToward(look, bearing, ticks, calm). 3. Add autoTurn: only when the target is outside the middle third of the screen width, and never during a drag; assert both.
Check:  npm run test:one -- "look: turns at most 120 degrees a second"
Expect: 1 pass, 0 fail
If stuck: Take the signed difference in the range minus 180 to 180.

### S018.12  Zoom by distance and sight   [STD] [T1]
Goal:   Zoom grows a far man toward 28 pixels, never past the sight's power, easing in 0.3 s.
Read:   src/app2/look.ts, design2/view.json, test/app2/field2.test.ts
Change: src/app2/look.ts, test/app2/field2.test.ts
Do:     1. Write the test "look: zoom gives these figure heights": project 1.8 m at 30, 100, 200 m, lens 46 degrees, 720 high, camera 10.1 m further back. 2. Assert within 1 px: 30 m all sights 38; 100 m iron 21, others 28; 200 m iron 11, x2 22, x4 and x8 28. 3. zoomGoal(distance, sight, nazar): 1 up to 40 m, else enough for 28 px, at most the view.json power; nazar gives full power. 4. Ease by ticks: between at tick 4, at the goal by tick 9. Numbers compared with view.json. 5. Export figurePx(camera, pos) and onScreen(camera, point); assert a point behind the camera is off screen.
Check:  npm run test:one -- "look: zoom gives these figure heights"
Expect: 1 pass, 0 fail
If stuck: three.js camera.zoom multiplies pixel height exactly.

### S018.13  Stand the camera behind the soldier   [MAX] [T1]
Goal:   The camera follows along look with the horizon in view; zoomed, the soldier sits lower left.
Read:   src/render/valley/camera.ts, src/app2/look.ts, src/render/field2/world.ts, test/app2/field2.test.ts
Change: src/render/valley/camera.ts, src/render/field2/world.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: camera stands behind along look": headings 0, 90, 180, 270: camera 10.1 m behind, 4.65 high; feet 0.72 to 0.86 down; horizon 0.25 to 0.38. 2. Add chase2(camera, pos, heading) in camera.ts with pitch minus pi over 19, the old game's chase numbers. 3. Zoomed: centre the lens on the target's chest; draw the soldier in a second pass with the unzoomed lens, moved lower left. 4. Assert at zoom 6: target within the middle third, soldier's screen point left of 0.35 and below 0.7.
Check:  npm run test:one -- "field2: camera stands behind along look"
Expect: 1 pass, 0 fail
If stuck: Heading 90 is rotation y of minus 90 degrees, order YXZ.

### S018.14  Show a core2 world at ?v2=show   [MAX] [T1]
Goal:   ?v2=show opens the new game page; without the flag the old game loads.
Read:   src/app/stick.ts, src/web/main.ts, src/render/valley/camera.ts, src/platform/valleySurface.ts
Change: src/web/play2.ts, src/web/boot.ts, tools/build.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: old game loads without the v2 flag": pick('') and pick('?dev=1') give old; pick('?v2=show') new; unknown scenario falls back to show. 2. Add src/web/boot.ts exporting pick; import play2 or main accordingly; point tools/build.ts at it. 3. Export openPlay2(canvas, scenarioId, seed, options) returning frame(tick): valleySurface, placeView, step2, drawWorld2, chase2; option heading. 4. Temporary input: stick from src/app/stick.ts and keyVector. Run npm run build once.
Check:  npm run test:one -- "field2: old game loads without the v2 flag"
Expect: 1 pass, 0 fail
If stuck: pick must not import either game at module load.

### S018.15  Wrap the mountains all round   [STD] [T5]
Goal:   Every look direction shows mountains behind the field, with no seam.
Read:   src/render/valley/atmosphere.ts, src/render/field2/world.ts, src/web/play2.ts, src/web/scenes.ts
Change: src/render/field2/sky.ts, src/render/field2/world.ts, src/web/play2.ts, src/web/scenes.ts
Do:     1. Add sky.ts: a cylinder of radius 400 m that moves with the camera, showing the backdrop picture mirrored, 4 copies round. 2. Put the picture's skyline just above the horizon; no fog on the cylinder; replace scene.background in field2. 3. Register see-scene v2-look4 in src/web/scenes.ts: the show world at headings 0, 90, 180, 270 in four panels. 4. Capture, judge each panel against the check, adjust height and capture again.
Check:  SEE: npm run see -- v2-look4 --size 2400x1080; all four panels show mountain peaks over ground, soldier low in each, no vertical seam or flat blank sky
Expect: all criteria true in the picture
If stuck: MirroredRepeatWrapping with an even count closes the circle without a seam.

### S018.16  Pose enemies by state   [MAX] [T1]
Goal:   Foes look different when routine, suspicious, alert, combat, surrendered and dead, and are pooled by id.
Read:   src/render/valley/cast.ts, src/render/valley/soldier.ts, src/core2/ai/states.ts, src/core2/types.ts
Change: src/render/field2/foes.ts, src/render/field2/world.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: foe states show in posture": routine rifle low; suspicious head turned; alert rifle up; surrendered hands above head; dead body flat. 2. Reuse makeSoldier foe and heavy with performer; pool by role as cast.ts does. 3. Lost poses like alert; a combat foe in cover crouches: assert his head lower than standing. 4. Dead bodies stay; no blood added.
Check:  npm run test:one -- "field2: foe states show in posture"
Expect: 1 pass, 0 fail
If stuck: Read state names from the Foe union; handle every case with a never check.

### S018.17  Check soldier poses and enemy states   [MAX] [T5]
Goal:   Five soldier poses and six enemy states each look different in pictures.
Read:   src/render/field2/soldier.ts, src/render/field2/foes.ts, src/web/play2.ts, src/web/scenes.ts
Change: src/render/field2/soldier.ts, src/render/field2/foes.ts, src/web/play2.ts, src/web/scenes.ts
Do:     1. Give openPlay2 a pose option: posture and roll tick for the show soldier. 2. Register v2-poses (five poses side by side) and v2-foes (the six foes in a row 8 m ahead, camera heading 0) in src/web/scenes.ts. 3. Capture v2-poses: standing, knees bent, flat, tucked behind wall, tumbling; rifle and pack visible. Fix any look-alike pair. 4. Capture v2-foes and judge the check.
Check:  SEE: npm run see -- v2-foes --size 2400x1080; six figures: rifle below hip, head turned sideways, rifle level at shoulder, crouched aiming, both hands above head, lying flat
Expect: all criteria true in the picture
If stuck: Judge at real size, not zoomed.

### S018.18  Model the loot on the ground   [MAX] [T5]
Goal:   Loot shows tier by glow and kind by shape, checked in a picture.
Read:   src/render/field2/weapons.ts, src/core2/data/items.ts, design2/loot.json, test/app2/field2.test.ts
Change: src/render/field2/items.ts, src/render/field2/world.ts, test/app2/field2.test.ts, src/core2/data/items.ts
Do:     1. Write the test "field2: loot shows kind and tier": all 77 item ids build a model; glow aam grey round, achha green square, durlabh blue diamond, khaas gold star. 2. Shapes: weapon uses weaponMesh; ammo box; attachment small dark tube; plate vest; dome helmet; bag; red-cross white box; round grenade; radio box with antenna. 3. Other gear is a satchel. Share geometry per id; remove a model when its item is taken. 4. Register see-scene v2-loot in src/web/scenes.ts: insas, ammo_5.56_ball, att_scope4, vest2, helmet2, pack2, medkit, frag, radio in a row, camera 6 m south. 5. Run the test, then judge the picture.
Check:  SEE: npm run see -- v2-loot --size 2400x1080; nine models in a row: rifle, box, tube, vest, dome, bag, red cross, ball, antenna box; each with a glow
Expect: 1 pass, 0 fail
If stuck: Item models 0.4 to 0.9 m so they read from the follow camera.
Criteria: A1.1

### S018.19  Draw tracers, flashes and impacts   [MAX] [T1]
Goal:   Each shot event gives a muzzle flash and tracer and each hit or miss an impact, all gone within 6 ticks.
Read:   src/render/valley/soldier-rifle.ts, src/render/valley/effect-pool.ts, src/render/field2/world.ts, src/core2/types.ts
Change: src/render/field2/fx2.ts, src/render/field2/world.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: shots and hits draw from events": feed shot, hit, miss events; count active instances; after 6 ticks all zero. 2. Use muzzleFlash and instances; fixed pools of 64. 3. A hit on a foe shows a short dark puff. 4. Effects keep their own age by world tick.
Check:  npm run test:one -- "field2: shots and hits draw from events"
Expect: 1 pass, 0 fail
If stuck: drawWorld2 owns no game state; effect ages live in the view.

### S018.20  Watch a fight in 3D   [MAX] [T5]
Goal:   In the scripted cover fight the soldier visibly ducks, peeks, fires with flashes, rolls and reaches cover.
Read:   src/web/play2.ts, src/render/field2/soldier.ts, src/render/field2/fx2.ts, src/web/scenes.ts
Change: src/web/play2.ts, src/render/field2/soldier.ts, src/render/field2/fx2.ts, src/web/scenes.ts
Do:     1. Let openPlay2 drive the takecover scenario of phase 9 with its bot when asked (query bot=1). 2. Register watch scenario v2-takecover in src/web/scenes.ts: camera heading 0, one world tick every second frame, so each posture lasts. 3. Fix jumps between poses with 0.1 s blends.
Check:  WATCH: npm run watch -- v2-takecover 12 --size 1280x720; in order: crouched behind sandbags, rifle over the top, crouched, mid tumble, crouched behind the crate
Expect: each action seen, with its second noted
If stuck: Step the world by fixed ticks while recording.

### S018.21  Keep the draw load small   [MAX] [T1]
Goal:   With 60 foes and 200 items the scene holds at most one geometry per item id and reuses foe skins.
Read:   src/render/field2/foes.ts, src/render/field2/items.ts, src/render/field2/cover.ts, src/render/field2/world.ts
Change: src/render/field2/foes.ts, src/render/field2/items.ts, src/render/field2/cover.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: scene stays light with many things": build the big world; count unique geometries and materials; assert under 150 geometries. 2. Instance repeated cover and glows; share materials. 3. Hide items beyond 90 m and foes beyond 340 m; assert a foe at 200 m visible and an item at 100 m hidden.
Check:  npm run test:one -- "field2: scene stays light with many things"
Expect: 1 pass, 0 fail
If stuck: Foes share skins already in soldier.ts; suspect items and cover.

### S018.22  Check the camp in landscape and on an open Fold   [MAX] [T5]
Goal:   The camp picture reads clearly at 2400 by 1080 and at 2176 by 1812: low and high cover, tier glows, doors, foes and the soldier, with more ground ahead on the Fold.
Read:   src/web/scenes.ts, src/web/play2.ts, src/core2/scenarios/show.ts, src/render/field2/cover.ts
Change: src/render/field2/cover.ts, src/render/field2/items.ts, src/web/play2.ts, src/web/scenes.ts
Do:     1. Register see-scene v2-camp in src/web/scenes.ts: the show world at tick 30 with one open and one closed door. 2. Capture it at 2400x1080 and judge at full size; tune model colours and heights and capture again. 3. Capture it at 2176x1812 and judge the statements of the check.
Check:  SEE: npm run see -- v2-camp --size 2176x1812; glows in grey, green, blue and gold; one door open, one shut; knee-high and head-high cover; soldier not hidden
Expect: All statements true in both pictures.
If stuck: If cover hides the soldier, fade it as missionCover does. Keep the framing test passing.

### S018.23  Watch the view swing to a far man   [MAX] [T5]
Goal:   A clip shows the view swinging round and zooming to a man 120 m behind.
Read:   src/web/play2.ts, src/web/scenes.ts, src/core2/scenarios/index.ts, src/render/field2/world.ts
Change: src/core2/scenarios/farview.ts, src/core2/scenarios/index.ts, src/web/play2.ts, src/web/scenes.ts
Do:     1. Create farview, registered in scenarios/index.ts: flat 60 by 260 m; prone soldier facing north, sniper rifle through an exported setup. 2. One dummy 120 m south, facing away, hp 1. Script: hold fire until second 2, then tap him. 3. In openPlay2 run autoTurn and zoomGoal from look.ts each tick. 4. Register watch scenario v2-farview in src/web/scenes.ts and watch it.
Check:  WATCH: npm run watch -- v2-farview 10 --size 1280x720; a frame shows the view part way round; dummy mid screen by second 4; soldier lower left; dummy falls; normal view by second 9
Expect: all criteria true in the clip
If stuck: Zoom returns to 1 when there is no target.

### S018.24  See the soldier behind cover   [MAX] [T1]
Goal:   Tall cover between camera and soldier turns see-through, and turns solid again when he steps clear.
Read:   src/render/valley/cover.ts, src/render/field2/cover.ts, src/render/field2/world.ts
Change: src/render/field2/cover.ts, src/render/field2/world.ts, test/app2/field2.test.ts
Do:     1. Write the test "field2: cover fades only when it hides him": soldier north of a high wall: its opacity drops to 0.2; move aside: back to 1; same at heading 180 with the wall north. 2. Copy the sightline test of missionCover for high and wall kinds. 3. Instanced pieces need their own mesh when faded.
Check:  npm run test:one -- "field2: cover fades only when it hides him"
Expect: 1 pass, 0 fail
If stuck: Low cover never needs fading.

### S018.25  Phase gate: Naya khel 3D me   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S018/spec.md, specs/S018/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S018/tasks.md, docs/v2/SCORE.md, specs/S018/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
