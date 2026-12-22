Converged 2026-12-22

# S001 Naya plan, naye auzaar: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [x] S001.01 [STD] [T1] Walk specs S001 to S100 for next pocket
- [x] S001.02 [STD] [T1] Tick and report S pockets
- [x] S001.03 [STD] [T1] Point the gate at S phases
- [x] S001.04 [STD] [T1] Run tests from core2 and app2
- [x] S001.05 [STD] [T1] Teach which the new folders
- [x] S001.06 [STD] [T1] Close Plan 1 in one file
- [x] S001.07 [STD] [T1] Check ids in design tables
- [x] S001.08 [STD] [T1] Check that table references resolve
- [x] S001.09 [STD] [T1] Check number ranges in tables
- [x] S001.10 [STD] [T2] Add the validate2 command
- [x] S001.11 [STD] [T1] Count scorecard criteria from evidence
- [x] S001.12 [STD] [T2] Record the baseline and print score
- [x] S001.13 [MAX] [T1] Drive headless Chrome without a package
- [x] S001.14 [MAX] [T1] Make a capture page with a card
- [x] S001.15 [STD] [T5] Add the see command
- [x] S001.16 [MAX] [T5] Add the 3D mission scene
- [x] S001.17 [STD] [T1] Make captures repeatable
- [x] S001.18 [MAX] [T5] Watch a scenario as a clip (repaired)
- [x] S001.19 [STD] [T5] Add a contact sheet to watch
- [x] S001.20 [MAX] [T1] Render sound cues to WAV
- [x] S001.21 [STD] [T5] Add the hear command
- [x] S001.22 [STD] [T1] Index the design files
- [x] S001.23 [MAX] [T1] Bring AGENTS.md in line with the new tools
- [x] S001.24 [STD] [T1] Guard core2 in the constitution
- [x] S001.26 [MAX] [T1] Wait for Chrome to publish the capture tab
- [x] S001.27 [STD] [T1] Verify replay and medal order through both simulation paths
- [x] S001.25 [STD] [T2] Phase gate: Naya plan, naye auzaar

### S001.01  Walk specs S001 to S100 for next pocket   [STD] [T1]
Goal:   next-pocket returns the first unticked pocket from specs/S001 to specs/S100 and never one from a P folder.
Read:   tools/next-pocket.ts, test/app/next-pocket.test.ts
Change: tools/next-pocket.ts, test/app/next-pocket.test.ts
Do:     1. Write the test "plan2: next pocket comes from S phases": temp specs folder with open P052 and S002 tasks; expect the S002.01 block. 2. In tools/next-pocket.ts accept ids S###.## and only folders S001 to S100; export nextInSpecs(phase?, root = "specs") for the test. 3. Change the existing "next-pocket:" test text from P ids to S ids.
Check:  npm run test:one -- "plan2: next pocket comes from S phases"
Expect: 1 pass, 0 fail
If stuck: Keep the message "all phases done". Do not delete or edit any specs/P folder.

### S001.02  Tick and report S pockets   [STD] [T1]
Goal:   tools/tick.ts ticks S pockets in order and tools/phase-report.ts counts them.
Read:   tools/tick.ts, tools/phase-report.ts, test/app/tick.test.ts, test/app/phase-report.test.ts
Change: tools/tick.ts, tools/phase-report.ts, test/app/tick.test.ts, test/app/phase-report.test.ts
Do:     1. Write the test "plan2: tick marks an S pocket": in a temp folder tick S002.01; .02 before .01 is refused; report() counts S002.01 as done and S002.02 open. 2. In tools/tick.ts change every P\d{3} pattern and usage line to S\d{3}. 3. In tools/phase-report.ts do the same, including blocked ids. 4. Update the existing P-id cases in both test files to S ids.
Check:  npm run test:one -- "plan2: tick marks an S pocket"
Expect: 1 pass, 0 fail
If stuck: slice(0, 4) still yields the folder name, because S001.01 has the same shape as P001.01.

### S001.03  Point the gate at S phases   [STD] [T1]
Goal:   The gate reads specs/S###/tasks.md and fails while an S pocket before .25 is open.
Read:   tools/which-tests.ts, test/app/which-tests.test.ts, test/tools/which-tests.test.ts
Change: tools/which-tests.ts, test/app/which-tests.test.ts, test/tools/which-tests.test.ts
Do:     1. Write the test "plan2: gate reads the S task file": taskProblem("S003", tempRoot) names specs/S003/tasks.md while S003.02 is open, and returns nothing when only S003.25 is open. 2. In tools/which-tests.ts export taskProblem(phase, root) holding the task-file checks of gate(); gate() calls it. 3. Replace P\d{3} with S\d{3} in phaseHistory and the commit subject pattern. 4. Update P-phase fixtures in both existing which-tests test files to S ids.
Check:  npm run test:one -- "plan2: gate reads the S task file"
Expect: 1 pass, 0 fail
If stuck: gate() runs npm test for a whole phase, so test the exported function, not a temp-repo gate run.

### S001.04  Run tests from core2 and app2   [STD] [T1]
Goal:   test:one finds tests under test/core2 and test/app2, and npm test runs the app2 suites.
Read:   tools/one.ts, test/app/one.test.ts, package.json, test/app/test-scripts.test.ts
Change: tools/one.ts, test/app2/tools.test.ts, package.json
Do:     1. Write the test "plan2: test one finds new folders": filesFor(name, tempRoot) returns a temp test/core2/x.test.ts and test/app2/y.test.ts holding the name; package.json "test" holds test/app2. 2. Give filesFor an optional root (default ".") and add core2 and app2 to its glob, plus test/golden2.test.ts when it exists. 3. Add "test/app2/*.test.ts" to the package.json "test" script.
Check:  npm run test:one -- "plan2: test one finds new folders"
Expect: 1 pass, 0 fail
If stuck: globSync takes {cwd: root}. Keep returned paths relative, as test/app/one.test.ts expects.

### S001.05  Teach which the new folders   [STD] [T1]
Goal:   which asks for the core2 suite, the app2 suite, build and validate2 for changes in the new folders, and no old golden run for them.
Read:   tools/which-tests.ts, test/app/which-tests.test.ts, design2/ammo.json
Change: tools/which-tests.ts, test/app2/which.test.ts
Do:     1. Write the test "plan2: which covers new folders": core2 gives check and the core2 suite; src/render/field2 and src/film give app2 suite and build; design2/ammo.json gives validate2. 2. Add those rules to checksFor: src/app2, src/render/field2, src/film and test/app2 use "node --test test/app2/**/*.test.ts". 3. Fix the old patterns so test/core2 and test/golden2 do not trigger npm test or test:golden. 4. In the same test assert src/core2/aim.ts and test/golden2.test.ts select neither "npm test" nor "npm run test:golden".
Check:  npm run test:one -- "plan2: which covers new folders"
Expect: 1 pass, 0 fail
If stuck: The gate splits commands on spaces without a shell, so write the glob unquoted; node expands it.

### S001.06  Close Plan 1 in one file   [STD] [T1]
Goal:   docs/v2/PLAN2.md supersedes P052 to P100, lists 100 S phases and has a Takeover section, held by a test.
Read:   docs/v2/PLAN2.md, tools/next-pocket.ts
Change: docs/v2/PLAN2.md, test/app2/plan2.test.ts
Do:     1. Write the test "plan2: PLAN2 closes plan 1": superseded sentence "P052 to P100 are superseded"; rows S001 to S100; heading "Takeover" naming specs/S001, specs/S100, tools/next-pocket.ts. 2. Add the short "Takeover" section: specs/S001 to specs/S100 is the only active plan and tools/next-pocket.ts is the way in. 3. Make the test pass. Do not edit anything under specs/.
Check:  npm run test:one -- "plan2: PLAN2 closes plan 1"
Expect: 1 pass, 0 fail
If stuck: If the superseded sentence is already there, keep its wording and test for it.

### S001.07  Check ids in design tables   [STD] [T1]
Goal:   A pure function reports duplicate or missing ids in every design2 table that lists things.
Read:   docs/v2/README.md, design2/items.json, design2/gear.json, tools/validate-data.ts
Change: tools/validate2.ts, test/app2/validate2.test.ts
Do:     1. Write the test "validate2: duplicate id is reported": two "bandage" rows give one problem naming file and id; a row without id gives one; the real tables give none. 2. In tools/validate2.ts load all design2/*.json and export checkIds(tables) returning {file, id, message}[]. 3. Cover lists and nested lists: ammo.types, cover.kinds, gear.gear, gear.health, loot.tiers, loot.containers.
Check:  npm run test:one -- "validate2: duplicate id is reported"
Expect: 1 pass, 0 fail
If stuck: missions ids are numbers and films, weather and screens differ in shape; read each file before assuming a field.

### S001.08  Check that table references resolve   [STD] [T1]
Goal:   validate2 reports a reference to a weapon, calibre, item, material, enemy, boss or person that no table holds.
Read:   tools/validate2.ts, design2/attachments.json, design2/loot.json, design2/missions.json
Change: tools/validate2.ts, test/app2/validate2.test.ts
Do:     1. Write the test "validate2: broken reference is reported": one fixture each for weapon, calibre, item, material, enemy, boss and person gives one problem; real tables give none. 2. Export checkRefs: attachments.fits and enemies.weapon in weapons; weapons.cal in ammo.calibres or null; cover material in cover.materials. 3. Also loot.airdrop in items; mission enemies keys in enemies; boss in bosses or null; radio in people.
Check:  npm run test:one -- "validate2: broken reference is reported"
Expect: 1 pass, 0 fail
If stuck: All these resolve today. If one fails, the rule is reading the wrong field; do not edit the table.

### S001.09  Check number ranges in tables   [STD] [T1]
Goal:   validate2 reports numbers outside their allowed range in weapons, items, enemies, difficulty and weather.
Read:   tools/validate2.ts, design2/weapons.json, design2/enemies.json, design2/weather.json
Change: tools/validate2.ts, test/app2/validate2.test.ts
Do:     1. Write the test "validate2: bad number is reported": one bad fixture each for weapons, items, enemies, difficulty and weather gives one problem; real tables give none. 2. Export checkRanges: weapons acc and head in 0..1, r_opt <= r_max, weight >= 0; items weight >= 0 and stack >= 1. 3. Enemies hp > 0, vest 0..3; difficulty values > 0; weather vision, sound, stamina in 0..1.
Check:  npm run test:one -- "validate2: bad number is reported"
Expect: 1 pass, 0 fail
If stuck: Khukri has mag 0, rpm 0 and cal null; launchers have rpm 0. Allow them.

### S001.10  Add the validate2 command   [STD] [T2]
Goal:   npm run validate2 checks all 23 design tables and prints how many it checked.
Read:   tools/validate2.ts, package.json, docs/COMMANDS.md
Change: tools/validate2.ts, package.json, docs/COMMANDS.md
Do:     1. Add a main guard to tools/validate2.ts that runs checkIds, checkRefs and checkRanges and prints each problem as file id: message. 2. On success print "validate2: N tables OK" where N counts the loaded files. 3. Add script "validate2" to package.json and its table row in docs/COMMANDS.md.
Check:  npm run validate2
Expect: validate2: 23 tables OK
If stuck: A test requires every package.json script to have a row in docs/COMMANDS.md.

### S001.11  Count scorecard criteria from evidence   [STD] [T1]
Goal:   A pure function turns the scorecard and SCORE.md text into met counts overall and per group, refusing unknown ids.
Read:   design2/scorecard.json, docs/v2/SCORECARD.md
Change: tools/score.ts, test/app2/score.test.ts
Do:     1. Write the test "score: counts met criteria per group": A1.1 and B2.1 give total 2, A 1, B 1; Z9.9, an empty evidence and a repeated A1.1 are problems. 2. In tools/score.ts export scoreOf(scorecard, text) returning {met, total, groups, problems}. 3. Criterion ids are factor id plus 1-based index, for example A1.3. Empty evidence and duplicates are problems.
Check:  npm run test:one -- "score: counts met criteria per group"
Expect: 1 pass, 0 fail
If stuck: 90 factors with 4 criteria each give total 360. Group is the first letter of the factor id.

### S001.12  Record the baseline and print score   [STD] [T2]
Goal:   npm run score prints 19 of 360 from a SCORE.md holding exactly the baseline criteria.
Read:   design2/scorecard.json, tools/score.ts, package.json, docs/COMMANDS.md
Change: docs/v2/SCORE.md, tools/score.ts, package.json, docs/COMMANDS.md
Do:     1. Create docs/v2/SCORE.md: a two-line header, then one line "- ID | baseline (inferred, 22 Dec 2026)" for every index listed in each factor's "base" array. 2. Add a main to tools/score.ts printing "met M / 360", then one line per group; exit 1 on problems. 3. Add script "score" to package.json and its row in docs/COMMANDS.md.
Check:  npm run score
Expect: met 19 / 360
If stuck: The base arrays hold 19 indices in total. Generate the lines from the table; do not add others.

### S001.13  Drive headless Chrome without a package   [MAX] [T1]
Goal:   A tool module starts headless Chrome with software WebGL, loads a local page, evaluates script in it and takes a PNG.
Read:   docs/VALLEY.md, tools/build.ts
Change: tools/chrome.ts, test/app2/capture.test.ts
Do:     1. Write the test "capture: chrome reads a page value": temp page with a 200x100 canvas: evaluate gives its width and a non-null webgl2 context; screenshot has the PNG signature. 2. In tools/chrome.ts spawn Chrome (env CHROME, else google-chrome, chromium, chromium-browser) with --headless=new --use-angle=swiftshader --enable-unsafe-swiftshader --remote-debugging-port=0. 3. Speak the DevTools protocol over Node's built-in WebSocket: navigate, Runtime.evaluate with awaitPromise, Page.captureScreenshot, viewport size. 4. Always kill Chrome and remove its temp profile, also on error.
Check:  npm run test:one -- "capture: chrome reads a page value"
Expect: 1 pass, 0 fail
If stuck: The port is printed on stderr as "DevTools listening on ws://". No new dependency. If no Chrome exists, stop and report it.

### S001.14  Make a capture page with a card   [MAX] [T1]
Goal:   A bundled capture page opens a named scene at a seed and draws any asked tick.
Read:   tools/chrome.ts, tools/build.ts, tools/constitution-check.ts
Change: src/web/scenes.ts, src/web/capture.ts, src/platform/capture.ts, test/app2/capture.test.ts
Do:     1. Write the test "capture: page draws the card scene": bundle src/web/capture.ts, open("card", 1999), frame(90) returns {seed 1999, tick 90}; read each square's centre pixel. 2. src/web/scenes.ts is the see and watch register: name to open(canvas, seed), which returns a promise of frame(tick). Later pockets add entries. 3. Add entry "card": text "seed S tick T" and 100 px squares, #ff0000, #00ff00, #0000ff, centred at (200,300), (400,300), (600,300). 4. src/web/capture.ts awaits open and exposes frame(tick) through src/platform/capture.ts; DOM globals live only there. 5. Unknown scene names reject with the list of registered names.
Check:  npm run test:one -- "capture: page draws the card scene"
Expect: 1 pass, 0 fail
If stuck: tools/constitution-check.ts forbids window and document in src/web. Let frame return a small state object for tests.

### S001.15  Add the see command   [STD] [T5]
Goal:   npm run see saves a PNG of a named scene at a chosen seed, tick and size.
Read:   tools/chrome.ts, src/web/capture.ts, package.json, docs/COMMANDS.md
Change: tools/see.ts, package.json, docs/COMMANDS.md
Do:     1. tools/see.ts bundles src/web/capture.ts into out/capture.html (.webp as dataurl), opens it and saves out/see/<name>.png. 2. Arguments: name, --seed (1999), --tick (90), --size (1280x720). Unknown name exits 1. 3. Add script "see" to package.json and its row in docs/COMMANDS.md.
Check:  SEE: npm run see -- card; the picture is 1280 by 720, shows one red, one green and one blue square and the text "seed 1999 tick 90"
Expect: picture meets every criterion
If stuck: If the squares are cut off, set the viewport through the DevTools protocol, not the window-size flag.

### S001.16  Add the 3D mission scene   [MAX] [T5]
Goal:   The see command pictures the current 3D field of Mission 1 with the test player moving.
Read:   src/web/valley.ts, src/web/scenes.ts, src/web/main.ts
Change: src/web/scenes.ts, tools/see.ts
Do:     1. Register scene "mission1" in src/web/scenes.ts: createWorld(missionById(1), seed, expectedLoadout(1)), stepped with botInput to the asked tick, feeding fxStep. 2. Draw it with prepareValley from src/web/valley.ts as main.ts does (search "valley.play"), with tr(0) strings and uniformLook("jungle"). 3. open() already returns a promise: resolve it only after valley.play first returns true, since art loads late. 4. Lay the field out at 720x1280. If the art needs another esbuild loader, add it in tools/see.ts.
Check:  SEE: npm run see -- mission1 --size 720x1280 --tick 150; a 3D ground seen at a slant, one soldier figure, at least three trees or rocks, and the health bar and clock at the top
Expect: picture meets every criterion
If stuck: src/web/main.ts is large: read only around valley.play and fxStep. A blank WebGL layer means the software GL flags are missing.

### S001.17  Make captures repeatable   [STD] [T1]
Goal:   Two captures of the card scene with one seed and tick are byte-identical, and another tick differs.
Read:   tools/see.ts, tools/chrome.ts
Change: tools/see.ts, test/app2/capture.test.ts
Do:     1. Write the test "capture: same seed and tick give same picture": capture card at tick 30 twice and tick 31 once; compare the buffers. 2. Export capture(name, {seed, tick, size}) from tools/see.ts returning the PNG buffer. 3. Remove any time-based drawing from the capture page.
Check:  npm run test:one -- "capture: same seed and tick give same picture"
Expect: 1 pass, 0 fail
If stuck: Fix device scale factor at 1 and hide the cursor and scrollbars.

### S001.18  Watch a scenario as a clip   [MAX] [T5]
Goal:   npm run watch records N seconds of a named scene to an MP4 at 30 frames a second.
Read:   tools/see.ts, tools/chrome.ts, package.json, docs/COMMANDS.md
Change: tools/watch.ts, package.json, docs/COMMANDS.md, tools/chrome.ts
Do:     1. tools/watch.ts: arguments name (from the src/web/scenes.ts register, as for see), seconds, --seed, --size WxH (default 720x1280). 2. Call frame(i) and screenshot for each of seconds x 30 frames; unknown name exits 1 with the list. 3. Pipe the PNG frames to ffmpeg (libx264, yuv420p) writing out/watch/<name>.mp4; exit 1 with the ffmpeg message on failure. 4. Add script "watch" and its docs/COMMANDS.md row. Print the file path and frame count.
Check:  WATCH: npm run watch -- mission1 4; 120 frames lasting 4 seconds, rocks or trees sit at different places at 0 s and 4 s, no frame is all black
Expect: clip meets every criterion
If stuck: Screenshots are slow in software GL; 120 frames may take minutes. Do not skip frames to speed up.

### S001.19  Add a contact sheet to watch   [STD] [T5]
Goal:   Each watch run also saves a 12-frame contact sheet PNG in time order.
Read:   tools/watch.ts, tools/shots.ts, tools/peek.ts
Change: tools/watch.ts
Do:     1. Pick 12 frames evenly from first to last. 2. Draw them 4 across and 3 down with @napi-rs/canvas, each labelled with its time in seconds. 3. Save out/watch/<name>-sheet.png and print its path.
Check:  WATCH: npm run watch -- card 3; the sheet holds 12 frames with time labels rising from 0.0 s to 3.0 s, card text reading tick 0 first and tick 89 last
Expect: clip and sheet meet the criteria
If stuck: loadImage from @napi-rs/canvas reads the PNG buffers; tools/peek.ts already imports it.

### S001.20  Render sound cues to WAV   [MAX] [T1]
Goal:   npm run hear renders a named effect or music track offline to a WAV file with audible signal.
Read:   src/audio/sfx.ts, src/audio/music.ts, tools/see.ts, src/web/capture.ts
Change: tools/hear.ts, src/web/cues.ts, src/web/capture.ts, test/app2/hear.test.ts
Do:     1. Write the test "hear: a cue renders non-silent audio": the first sfx cue and "music:chowki" each give a RIFF header, 48000 Hz and peak above 500 of 32767. 2. src/web/cues.ts is the hear register; later pockets add entries. "sfx:<name>" plays RECIPES with playRecipe; "music:<track>" schedules 8 s with makeLoop, notesDue, playNote. 3. capture.ts renders the cue in an OfflineAudioContext and returns 16-bit mono samples. 4. tools/hear.ts exports render(cue) and writes out/hear/<cue with : replaced by ->.wav.
Check:  npm run test:one -- "hear: a cue renders non-silent audio"
Expect: 1 pass, 0 fail
If stuck: playRecipe and playNote accept BaseAudioContext, so an OfflineAudioContext works. Noise recipes need no sample files.

### S001.21  Add the hear command   [STD] [T5]
Goal:   npm run hear is a listed command and a music track renders to a file that plays.
Read:   tools/hear.ts, package.json, docs/COMMANDS.md
Change: tools/hear.ts, package.json, docs/COMMANDS.md
Do:     1. Add a main to tools/hear.ts: one cue argument; unknown cue prints the cue list and exits 1. 2. Add script "hear" to package.json and its docs/COMMANDS.md row. 3. Print file path, seconds and peak level.
Check:  HEAR: npm run hear -- music:chowki; a file of about 8 seconds, at least three different pitches, no silent gap over one second, no click
Expect: every criterion is audible
If stuck: If you cannot listen, report that; a peak number alone does not pass a HEAR check.

### S001.22  Index the design files   [STD] [T1]
Goal:   docs/v2/README.md names every file in docs/v2 and the design2 tables, held by a test.
Read:   docs/v2/README.md, docs/v2/FILEPLAN.md
Change: docs/v2/README.md, test/app2/plan2.test.ts
Do:     1. Write the test "plan2: README indexes every design file": each docs/v2/*.md matches a name or * or NN pattern in the README table; README mentions design2/. 2. Add rows for SCORE.md and any file the test reports, including a line for the design2 tables. 3. Keep the table format.
Check:  npm run test:one -- "plan2: README indexes every design file"
Expect: 1 pass, 0 fail
If stuck: Patterns such as weapon-*.md and mission-NN.md stand for many files.

### S001.23  Bring AGENTS.md in line with the new tools   [MAX] [T1]
Goal:   AGENTS.md names the modes and checks, and every command of this phase that it names is a script in package.json.
Read:   AGENTS.md, package.json, docs/COMMANDS.md
Change: AGENTS.md, test/app2/plan2.test.ts
Do:     1. Write the test "plan2: AGENTS names modes and checks": the file holds MAX, STD, YOU, SEE:, WATCH:, HEAR:, specs/S001 and src/core2; typecheck, test:one, build, gate, validate2, score, see, watch, hear are named and scripted. 2. Read AGENTS.md against the tools this phase made. Correct only a command, flag or path that differs. 3. Do not require golden2, play2, bench2 or arena yet: later phases add them. 4. Keep its rules and registers as they are.
Check:  npm run test:one -- "plan2: AGENTS names modes and checks"
Expect: 1 pass, 0 fail
If stuck: Do not copy whole design files into it. If a rule there seems wrong, write it in specs/S001/evidence.md instead of changing the rule.

### S001.24  Guard core2 in the constitution   [STD] [T1]
Goal:   The constitution check rejects impure or outside imports in src/core2 and applies app rules to src/app2.
Read:   tools/constitution-check.ts, test/app/constitution.test.ts
Change: tools/constitution-check.ts, test/app2/constitution.test.ts
Do:     1. Write the test "constitution: core2 is pure": in src/core2, ../core/sim.ts, Math.random and Date are violations; rng.ts, geom.ts and ./types.ts pass; Date.now in src/app2 is flagged. 2. In checkSource treat src/core2/ as core with that import list; src/core keeps its own rule. 3. Treat src/app2/ like src/app/ for words and clock.
Check:  npm run test:one -- "constitution: core2 is pure"
Expect: 1 pass, 0 fail
If stuck: Imports from src/core2/ai/ use ../ and ../../core/rng.ts; resolve the path before comparing.

### S001.25  Phase gate: Naya plan, naye auzaar   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S001/spec.md, specs/S001/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S001/tasks.md, docs/v2/SCORE.md, specs/S001/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.

## Convergence work from the first phase gate

The two checks below precede the final gate in the checklist. They repair failures in the original work and do not count as additional guide pockets.

### S001.26  Wait for Chrome to publish the capture tab   [MAX] [T1]
Goal:   The capture and sound commands can connect if Chrome publishes its debugging endpoint before the first page.
Read:   tools/chrome.ts, test/app2/capture.test.ts
Change: tools/chrome.ts, test/app2/capture.test.ts
Do:     1. Write a deterministic test "capture: waits for a page within the startup deadline" with an empty target list, a non-page target, and eventually a valid page. Prove there is a finite failure path for a missing page. 2. Bound the whole discovery wait, avoid busy polling, and preserve errors on failed discovery. 3. Do not change checks, real render timings, profile isolation, or accepted pixels.
Check:  npm run test:one -- "capture: waits for a page within the startup deadline"
Expect: 1 pass, 0 fail. The subsequent full gate must also pass the capture and audio tests.
If stuck: Chrome can be listening while /json/list still lacks a page. Use deterministic responses and a bounded timeout.

### S001.27  Verify replay and medal order through both simulation paths   [STD] [T1]
Goal:   The two inherited wiring tests verify the order and branch conditions of real playTick and finishRun.
Read:   src/web/main.ts, test/app/medals.test.ts, test/app/replay.test.ts
Change: test/app/medals.test.ts, test/app/replay.test.ts
Do:     1. Scope the checks to the relevant functions. Verify carrying is read before recording and recording precedes both normal and measured simulation steps. 2. Check that stress uses stressTick while medal progress uses the events after stepping. 3. Verify that the final tick is saved before the packed replay is kept. Keep existing assertions about progression and persistence. No runtime edits, skipped checks or loose wildcards.
Check:  node --test --test-name-pattern="^(medals wiring: run end counts then awards|replay: the prototype records its runs)$" test/app/medals.test.ts test/app/replay.test.ts
Expect: 2 pass, 0 fail. Removing either simulation step or moving the record call past a step must fail.
If stuck: Match compacted whitespace and the actual short statement sequence, including the measured branch.
