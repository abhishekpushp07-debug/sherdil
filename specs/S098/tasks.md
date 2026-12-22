# S098 Raftaar aur purana khel hatana: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S098.01 [MAX] [T1] Build the frame-rate and load measuring tool
- [ ] S098.02 [STD] [T1] Record where the four heavy scenes stand
- [ ] S098.03 [MAX] [T2] Hold 150 draw calls at every heading
- [ ] S098.04 [MAX] [T2] Cut triangles with distance detail
- [ ] S098.05 [MAX] [T1] Keep the rule step under four milliseconds
- [ ] S098.06 [MAX] [T1] Lower quality by itself when frames drop
- [ ] S098.07 [MAX] [T2] Reach thirty frames at four-times throttle
- [ ] S098.08 [MAX] [T2] Open the menu in under five seconds
- [ ] S098.09 [MAX] [T2] Start a mission in under three seconds
- [ ] S098.10 [STD] [T5] Add a one-tap speed check for phones
- [ ] S098.11 [YOU] [T5] Measure speed on the owner's phone
- [ ] S098.12 [STD] [T1] List what old code is still needed
- [ ] S098.13 [STD] [T1] Move rng, geometry and assert into core2
- [ ] S098.14 [STD] [T1] Move strings and update the rule file
- [ ] S098.15 [MAX] [T1] Migrate old saves to the new shape
- [ ] S098.16 [MAX] [T1] Write a small shell for the new game
- [ ] S098.17 [MAX] [T1] Free the reused scenery modules from old types
- [ ] S098.18 [MAX] [T1] Free the reused soldier and effect modules
- [ ] S098.19 [STD] [T1] Delete the old screens and drawing files
- [ ] S098.20 [STD] [T1] Delete the old rules and their tests
- [ ] S098.21 [STD] [T1] Point tools, scripts and gate at Plan 2
- [ ] S098.22 [STD] [T1] Prove one output file plays title to victory
- [ ] S098.23 [MAX] [T1] Build the long-run soak tool
- [ ] S098.24 [MAX] [T2] Survive sixty minutes without a crash
- [ ] S098.25 [STD] [T2] Phase gate: Raftaar aur purana khel hatana

### S098.01  Build the frame-rate and load measuring tool   [MAX] [T1]
Goal:   tools/perf.ts plays op18, final, horizon and scope12, turning look a full circle, reports speed, draws, triangles, memory and load, and exits 1 past a limit.
Read:   tools/see.ts, tools/build.ts, tools/play2.ts, src/web/play2.ts
Change: tools/perf.ts, src/web/play2.ts, src/core2/scenarios/horizon.ts, test/app2/perf.test.ts
Do:     1. Write the test "perf: summary gives fps p95 and verdict": 29 fps, 151 draws, 0 draws, 0 visible foes or a missing backdrop heading each fail. 2. Flags: --min-fps, --max-draws, --max-tris, --max-menu, --max-mission, --throttle, --load; --turn samples 8 headings and keeps the worst. 3. Scenario horizon (register it): 60 by 360 m, foes at 20, 120, 300 m. Scene horizon is zoom 1; scope12 holds Nazar with an x8 sight. 4. Launch the browser as tools/see.ts does; play2.ts exposes renderer.info, frame times and backdrop visibility only under a perf query flag.
Check:  npm run test:one -- "perf: summary gives fps p95 and verdict"
Expect: 1 pass, 0 fail
If stuck: The final circle scene is the royale scenario started at its last zone with the bot playing.

### S098.02  Record where the four heavy scenes stand   [STD] [T1]
Goal:   docs/PERFORMANCE.md holds a measured baseline for op18, final, horizon and scope12 at 1x and 4x throttle.
Read:   tools/perf.ts, docs/PERFORMANCE.md
Change: docs/PERFORMANCE.md, test/app2/perf.test.ts
Do:     1. Write the test "perf: baseline table lists four scenes": "Plan 2 baseline" has rows op18, final, horizon, scope12, each with six numbers above zero. 2. Run node tools/perf.ts for all four at --throttle 1 and 4, 60 s each. 3. Write the numbers, the machine, whether a GPU was used, and the three biggest costs.
Check:  npm run test:one -- "perf: baseline table lists four scenes"
Expect: 1 pass, 0 fail
If stuck: Without a GPU, record script time per frame separately; fps from software drawing is not the phone's.

### S098.03  Hold 150 draw calls at every heading   [MAX] [T2]
Goal:   All four scenes draw with 150 calls or fewer at every heading, to the horizon and at 12 times zoom, with the backdrop whole.
Read:   tools/perf.ts, src/render/field2/world.ts, src/render/field2/cover.ts, src/render/field2/items.ts
Change: src/render/field2/world.ts, src/render/field2/cover.ts, src/render/field2/items.ts
Do:     1. Instance repeated cover and items by kind and material; merge static ground pieces per chunk. 2. Share materials across foes of one kind; hide anything outside the camera frustum. 3. Capture one SEE scene before and after and compare by eye. 4. Run perf on all four scenes with --turn; draw the wrapped backdrop in one call; the 120 m foe stays visible.
Check:  node tools/perf.ts op18,final,horizon,scope12 --turn --max-draws 150
Expect: 4 scenes pass, foes and backdrop present
If stuck: If the final scene still exceeds 150, run perf final and merge the next biggest group.

### S098.04  Cut triangles with distance detail   [MAX] [T2]
Goal:   All heavy scenes stay at 250 thousand triangles or fewer, and nothing in the camera's view is hidden for being far.
Read:   tools/perf.ts, src/render/field2/world.ts, src/render/field2/foes.ts, design2/view.json
Change: src/render/field2/world.ts, src/render/field2/foes.ts, src/render/field2/ambient.ts
Do:     1. Replace the old 90 m hide rule: everything in the camera's cone to the horizon is drawn; only what is outside the cone is culled. 2. Choose detail by on-screen height, so zoom brings it back: small foes get the low model, tiny ones a silhouette. 3. Halve ambient counts beyond 60 m; cull trees and rocks by chunk; shadows only within 30 m. 4. Run perf on all four with --turn; check a SEE capture at 12 times zoom for popping.
Check:  node tools/perf.ts op18,final,horizon,scope12 --turn --max-tris 250000
Expect: 4 scenes pass, foes and backdrop present
If stuck: Never drop a foe the rules say is visible; only simplify it.

### S098.05  Keep the rule step under four milliseconds   [MAX] [T1]
Goal:   A final-circle bench case with 60 foes, 400 items and the storm steps in under 4 ms at the 99th percentile.
Read:   tools/bench2.ts, src/core2/step.ts, src/core2/los.ts, src/core2/ai/lod.ts
Change: src/core2/los.ts, src/core2/ai/lod.ts, tools/bench2.ts, test/app2/perf.test.ts
Do:     1. Write the test "perf: final circle bench case is under 4 ms": the case has 60 foes, 400 items, storm; p99 is below 4. 2. Add that case to tools/bench2.ts and export it for the test. 3. Profile; cache line-of-sight per pair for 3 ticks and keep far foes at 5 Hz. 4. Run npm run golden2; re-record only if a cache changed results, and say why in evidence.md.
Check:  npm run test:one -- "perf: final circle bench case is under 4 ms"
Expect: 1 pass, 0 fail
If stuck: Caching must be keyed on positions so replays stay deterministic.

### S098.06  Lower quality by itself when frames drop   [MAX] [T1]
Goal:   If the frame rate stays under 30 for 3 s the game lowers drawing quality one step, and raises it back carefully.
Read:   tools/perf.ts, src/web/play2.ts, src/render/field2/world.ts
Change: src/web/play2.ts, src/render/field2/world.ts, src/render/field2/fx2.ts, test/app2/perf.test.ts
Do:     1. Write the test "perf: quality steps down and back with hysteresis": slow frames 3 s step down once; 10 s above 45 fps step up; 5 s apart. 2. Steps, each keeping the earlier ones: full; no shadows; particle caps half (fx2.ts); render scale 0.8; render scale 0.65. 3. Write applyQuality(level, renderer, sun, fx) and call it from the play2 frame loop with the controller's level. 4. Same test: feed the frame handler slow frames; at each level read shadow flag, fx particle cap and pixel ratio from those objects. 5. Keep the controller outside the rules; the HUD stays at full sharpness.
Check:  npm run test:one -- "perf: quality steps down and back with hysteresis"
Expect: 1 pass, 0 fail
If stuck: Do not tie quality to the replay or the rules.

### S098.07  Reach thirty frames at four-times throttle   [MAX] [T2]
Goal:   All four heavy scenes hold 30 frames a second on the capture machine with the processor throttled four times.
Read:   tools/perf.ts, docs/PERFORMANCE.md, src/web/play2.ts, src/render/field2/world.ts
Change: src/render/field2/world.ts, src/web/play2.ts, docs/PERFORMANCE.md
Do:     1. Run node tools/perf.ts op18,final,horizon,scope12 --turn --throttle 4 --min-fps 30. 2. Profile the slowest part and fix it: per-frame allocations first, then HUD redraw, then effects. 3. Redraw the 2D HUD only when its values change. 4. Add an "after" table to docs/PERFORMANCE.md with all four scenes.
Check:  node tools/perf.ts op18,final,horizon,scope12 --turn --throttle 4 --min-fps 30
Expect: 4 scenes pass
If stuck: Without a GPU the tool judges script time under 20 ms per frame; write that in PERFORMANCE.md.
Criteria: I10.1

### S098.08  Open the menu in under five seconds   [MAX] [T2]
Goal:   From launch the menu responds in under 5 s at four-times throttle, with pictures decoded only when needed.
Read:   tools/perf.ts, src/web/main.ts, tools/build.ts, src/film/draw.ts
Change: src/web/main.ts, src/film/draw.ts, tools/build.ts
Do:     1. Decode no art, film picture or mesh before the first screen that uses it. 2. Build three.js scenes on mission start, not at boot. 3. Keep the output one html file; print its size in the build. 4. Run perf --load at throttle 4.
Check:  node tools/perf.ts op18 --load --throttle 4 --max-menu 5
Expect: menu under 5.0 s
If stuck: If parsing dominates, defer big data tables behind functions.
Criteria: I10.2

### S098.09  Start a mission in under three seconds   [MAX] [T2]
Goal:   Pressing Play shows a controllable mission in under 3 s at four-times throttle.
Read:   tools/perf.ts, src/web/play2.ts, src/render/field2/world.ts
Change: src/web/play2.ts, src/render/field2/world.ts
Do:     1. Time from the Play press to the first frame that accepts input. 2. Build terrain and pools once and reuse them between missions; create foe models by kind, then clone. 3. Warm shaders with one compile call behind the briefing screen. 4. Run perf --load at throttle 4.
Check:  node tools/perf.ts final --load --throttle 4 --max-mission 3
Expect: mission under 3.0 s
If stuck: Compile shaders during the briefing, not after Play.
Criteria: I10.2

### S098.10  Add a one-tap speed check for phones   [STD] [T5]
Goal:   A settings row runs the heavy scene for 60 s on the phone and shows one line the player can copy.
Read:   src/web/main.ts, src/web/play2.ts, design2/menus.json, tools/perf.ts
Change: src/app2/perfcheck.ts, src/web/main.ts, design2/menus.json, test/app2/perf.test.ts
Do:     1. Write the test "perf: phone report line has fps load and device": from samples the line reads SPEED fps=.. p95=.. menu=..s mission=..s screen=WxH quality=N. Run that test too. 2. Run scene final with the bot, no saving of progress, then show the line with a Copy button. 3. Add three-language labels to the strings register. The line holds no id, name or location. 4. Register see-scene "speed-check" in src/web/scenes.ts: left panel the settings row, right panel the finished SPEED line with Copy.
Check:  SEE: npm run see -- speed-check --size 2400x1080; left shows the Raftaar jaanch row; right shows one SPEED line with fps, load times, screen and a Copy button
Expect: row, line, button
If stuck: Turn automatic quality on during the check and report the step it reached.

### S098.11  Measure speed on the owner's phone   [YOU] [T5]
Goal:   The owner's own phone has a pasted speed line showing its real frame rate and load times.
Read:   docs/PERFORMANCE.md
Change: docs/PERFORMANCE.md
Do:     1. Run npm run build and send out/sherdil.html. Say: "Ye file apne saade phone me Chrome me kholiye, phone teda rakhiye, battery saver band." 2. Say: "Settings me 'Raftaar jaanch' dabaiye. 60 second kuch mat chhuiye. Aakhir me jo line aaye use Copy karke yahan paste kijiye, aur phone ka naam likhiye." 3. Record the line under "Phone" in docs/PERFORMANCE.md. If fps is under 30 or mission over 3 s, fix and ask once more.
Check:  YOU: the owner pasted the SPEED line and phone name, with fps 30 or more
Expect: SPEED line, fps 30+
If stuck: If he cannot open the file, ask him which app opened it and what he saw.
Criteria: I10.1, I10.2

### S098.12  List what old code is still needed   [STD] [T1]
Goal:   tools/reach.ts lists every source file reachable from the game's entry and every live file still importing src/core.
Read:   tools/unused-exports.ts, src/web/main.ts, src/web/play2.ts, src/web/boot.ts
Change: tools/reach.ts, test/app2/retire.test.ts
Do:     1. Write the test "retire: reach lists dead files and core importers": a fixture tree with one dead file and one core import is reported correctly. 2. Follow static imports from src/web/boot.ts; print three lists to out/reach.txt: alive, dead, core importers. 3. Treat tools and tests as separate roots and report them apart.
Check:  npm run test:one -- "retire: reach lists dead files and core importers"
Expect: 1 pass, 0 fail
If stuck: Asset imports of webp and json count as alive when their importer is.

### S098.13  Move rng, geometry and assert into core2   [STD] [T1]
Goal:   src/core2 imports nothing from src/core, and golden2 results are unchanged.
Read:   src/core/rng.ts, src/core/geom.ts, src/core/assert.ts, tools/reach.ts
Change: src/core2/rng.ts, src/core2/geom.ts, tools/constitution-check.ts, test/app2/retire.test.ts
Do:     1. Write the test "retire: core2 imports nothing old and golden2 holds": no import into ../core, and running test/golden2.test.ts exits 0. 2. Move rng.ts and geom.ts into src/core2, putting Vec, Rect and assertNever into geom.ts. 3. Rewrite importers with a one-off node script; editing importers outside Change is allowed here. Write the touched count in evidence.md. 4. Point the purity rule in tools/constitution-check.ts at src/core2. Never re-record golden2.
Check:  npm run test:one -- "retire: core2 imports nothing old and golden2 holds"
Expect: 1 pass, 0 fail
If stuck: Vec comes from the old types.ts; define it in geom.ts too.

### S098.14  Move strings and update the rule file   [STD] [T1]
Goal:   All strings live in src/app2/strings.ts, and AGENTS.md and the constitution check name the new strings, rng and geom paths.
Read:   src/core/data/strings.ts, AGENTS.md, tools/constitution-check.ts, tools/reach.ts
Change: src/app2/strings.ts, AGENTS.md, tools/constitution-check.ts, test/app2/retire.test.ts
Do:     1. Write the test "retire: every used key exists in new strings": keys of alive files exist in src/app2/strings.ts; nothing imports the old file. 2. Same test: AGENTS.md lists src/app2/strings.ts as register and no longer names src/core/rng.ts or src/core/geom.ts. 3. Move Lang, STRINGS and tr; rewrite importers with a one-off script, edits outside Change allowed. Keep template-built key prefixes. 4. Update AGENTS.md (register row, core2 import sentence) and point tools/constitution-check.ts at the new strings file.
Check:  npm run test:one -- "retire: every used key exists in new strings"
Expect: 1 pass, 0 fail
If stuck: Keys built by template are alive: keep every key with that prefix.

### S098.15  Migrate old saves to the new shape   [MAX] [T1]
Goal:   Three old save shapes load as version 2 with coins, looks, mapped medals and settings kept, and stars turned into a medal.
Read:   src/app/save.ts, test/app/save-samples.json, design/shop.json, src/app2/medals2.ts
Change: src/app/save.ts, test/app2/save2-samples.json, test/app2/save2.test.ts
Do:     1. Write the test "save2: three old saves migrate without loss": load a full v1, an unversioned prototype and a partial v1; coins, lang, blood, sound, shake, owned and wearing match. 2. Version 2 drops core imports; any stars above 0 add medal purana_khel dated updatedAt; old medals use the phase 93 mapping. 3. Keep every field later phases added by spreading unknown keys; keep the backup slot and refuse version 3.
Check:  npm run test:one -- "save2: three old saves migrate without loss"
Expect: 1 pass, 0 fail
If stuck: Copy the v1 string to a third key before first writing v2.

### S098.16  Write a small shell for the new game   [MAX] [T1]
Goal:   A new src/web/shell.ts routes only the live screens, and boot.ts starts it with no old mode or v2 flag left.
Read:   src/web/boot.ts, src/web/main.ts, src/web/play2.ts, design2/menus.json
Change: src/web/shell.ts, src/web/main.ts, src/web/boot.ts, test/app2/retire.test.ts
Do:     1. Write the test "retire: shell routes every live screen and back": from title every live screen is reachable and back returns; no route leads to cards, revive or endless. 2. Routing is a pure function in shell.ts; boot.ts always starts it. Delete the phase 18 old-game-without-flag test in test/app2/field2.test.ts. 3. Remove the purana khel row from home.
Check:  npm run test:one -- "retire: shell routes every live screen and back"
Expect: 1 pass, 0 fail
If stuck: Keep pause, visibility and resize wiring exactly as it behaves today.

### S098.17  Free the reused scenery modules from old types   [MAX] [T1]
Goal:   The valley terrain, object, bridge and summit modules that field2 reuses import nothing from src/core.
Read:   tools/reach.ts, src/render/valley/landscape.ts, src/render/valley/bridge.ts, src/render/field2/world.ts
Change: src/render/valley/, src/render/field2/world.ts, test/app2/retire.test.ts
Do:     1. Write the test "retire: valley scenery has no old core import": run reach and expect no alive scenery module in the core importers list. 2. Replace World and data types with the few fields each function needs, passed in by field2. 3. Capture one SEE scene with a bridge and the summit; compare with before.
Check:  npm run test:one -- "retire: valley scenery has no old core import"
Expect: 1 pass, 0 fail
If stuck: If a module only served old missions, leave it dead for deletion.

### S098.18  Free the reused soldier and effect modules   [MAX] [T1]
Goal:   No alive file anywhere imports src/core.
Read:   tools/reach.ts, src/render/valley/soldier.ts, src/render/valley/effect-pool.ts, src/render/field2/soldier.ts
Change: src/render/valley/, src/render/field2/, src/audio/, test/app2/retire.test.ts
Do:     1. Write the test "retire: no alive file imports old core": run reach and expect an empty core importers list for alive files. 2. Give soldier, tracks, camera, effect-pool and audio modules small local types; use core2 geom. 3. Capture the anim-move and fx-guns watch scenarios again and compare.
Check:  npm run test:one -- "retire: no alive file imports old core"
Expect: 1 pass, 0 fail
If stuck: Change types and imports only; no behaviour edits here.

### S098.19  Delete the old screens and drawing files   [STD] [T1]
Goal:   Files of the old missions, cards, saathi and their screens, with their tests, are gone and the game still builds.
Read:   tools/reach.ts, src/web/shell.ts
Change: src/, test/app/, test/app2/retire.test.ts
Do:     1. Write the test "retire: no dead files under app render web": run reach and expect the dead list to be empty for src/app, src/render and src/web. 2. Assert reach also reports 50 or more alive files, so an empty scan fails. 3. Delete exactly the dead files with git rm, then delete tests that import them. 4. Keep tests of files still alive; run npm run build and npm run typecheck once.
Check:  npm run test:one -- "retire: no dead files under app render web"
Expect: 1 pass, 0 fail
If stuck: Read the dead list before deleting; art still referenced by films or field2 stays.

### S098.20  Delete the old rules and their tests   [STD] [T1]
Goal:   src/core, the old design tables and the old rules tests no longer exist.
Read:   tools/reach.ts, test/golden2.test.ts
Change: src/core/, test/, design/, test/app2/retire.test.ts
Do:     1. Write the test "retire: old core folder is gone": assert src/core and test/rules do not exist and no file in the repo imports them. 2. git rm the folder, the old golden and core tests, and design json files no alive file reads. 3. Leave docs and specs history in place. 4. AGENTS.md lines about old src/core are removed by the next pocket.
Check:  npm run test:one -- "retire: old core folder is gone"
Expect: 1 pass, 0 fail
If stuck: src/core2 must not be touched by this removal.

### S098.21  Point tools, scripts and gate at Plan 2   [STD] [T1]
Goal:   Every script in package.json runs against existing files, and old sim, bench, validate and range scripts are removed.
Read:   package.json, tools/which-tests.ts, tools/one.ts, AGENTS.md
Change: package.json, tools/, AGENTS.md, test/app2/retire.test.ts
Do:     1. Write the test "retire: every package script points at real files": parse package.json; each tools or test path named by a script exists; sim, bench, validate, test:golden are absent. 2. Same test: AGENTS.md no longer mentions src/core/ as existing. 3. Delete tools that import removed code; test and test:all run test/core2 and test/app2 plus kept tests. 4. Update which-tests rules and the command table in AGENTS.md.
Check:  npm run test:one -- "retire: every package script points at real files"
Expect: 1 pass, 0 fail
If stuck: gate must still check the phase tasks file.

### S098.22  Prove one output file plays title to victory   [STD] [T1]
Goal:   The build writes only out/sherdil.html, the new game, no sherdil-2.html or sher-choti.html; it plays title to a won mission.
Read:   package.json, tools/build.ts, src/web/shell.ts, tools/play2.ts
Change: tools/build.ts, test/app2/retire.test.ts
Do:     1. Write the test "retire: one build plays title to a won mission": out/sherdil.html is the only html written; shell goes title, mission, bot win, result. 2. Same test asserts sherdil-2.html and sher-choti.html are not written, starting from an empty out folder. 3. Remove those outputs from tools/build.ts; delete their old tests, such as the slice test, and repoint tools; those edits are allowed. 4. Run npm run typecheck, npm run test:all and npm run golden2; never re-record. Open the title once with npm run see.
Check:  npm run test:one -- "retire: one build plays title to a won mission"
Expect: 1 pass, 0 fail
If stuck: A golden2 change here is a bug in the removal; find it, do not re-record.

### S098.23  Build the long-run soak tool   [MAX] [T1]
Goal:   tools/soak.ts plays missions and matches in a loop in the browser and fails on any crash, leak over 20 MB or replay drift.
Read:   tools/perf.ts, tools/play2.ts, src/core2/fingerprint.ts, src/web/play2.ts
Change: tools/soak.ts, src/web/play2.ts, test/app2/perf.test.ts
Do:     1. Write the test "perf: soak verdict fails on crash leak or drift": 2. Verdict passes a clean report and fails: an error, 21 MB growth, a fingerprint mismatch, or fewer than 10 finished runs. 3. Loop: bot plays each operation then a royale match, restarting on end; collect page errors. 4. Compare heap after forced collection at minute 5 and at the end; every tenth run re-simulates its replay.
Check:  npm run test:one -- "perf: soak verdict fails on crash leak or drift"
Expect: 1 pass, 0 fail
If stuck: Run the page's own loop at normal speed; do not skip drawing.

### S098.24  Survive sixty minutes without a crash   [MAX] [T2]
Goal:   A 60-minute automated run finishes with no crash, under 20 MB heap growth and no replay drift.
Read:   tools/soak.ts, src/web/play2.ts, src/render/field2/world.ts
Change: tools/soak.ts, src/web/play2.ts, src/render/field2/world.ts, docs/PERFORMANCE.md
Do:     1. Run node tools/soak.ts --minutes 60 in the background and wait for it. 2. Fix the first failure: usually geometry, textures or listeners not disposed between missions. 3. Run a 10-minute check after each fix, then the full 60 again. 4. Write the final report line into docs/PERFORMANCE.md.
Check:  node tools/soak.ts --minutes 60
Expect: crashes 0, growth under 20MB, drift 0
If stuck: A run over the shell's time limit: start it detached and poll its log.
Criteria: I10.4

### S098.25  Phase gate: Raftaar aur purana khel hatana   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S098/spec.md, specs/S098/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S098/tasks.md, docs/v2/SCORE.md, specs/S098/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
