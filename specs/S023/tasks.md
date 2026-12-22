# S023 Film ka engine: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S023.01 [MAX] [T1] Describe a film as data
- [ ] S023.02 [STD] [T1] Reject broken and still films
- [ ] S023.03 [MAX] [T1] Turn a time into a frame
- [ ] S023.04 [STD] [T1] Move the camera with easing
- [ ] S023.05 [STD] [T1] Cut, fade and flash between shots
- [ ] S023.06 [STD] [T1] Hold everything when motion is reduced
- [ ] S023.07 [MAX] [T1] Draw picture layers on the canvas
- [ ] S023.08 [MAX] [T5] Play a film in the game page
- [ ] S023.09 [STD] [T5] Let the watch tool clip a film
- [ ] S023.10 [MAX] [T5] Make the first film pictures by prompt
- [ ] S023.11 [MAX] [T1] Animate silhouettes by code
- [ ] S023.12 [MAX] [T1] Add snow, birds, sparks and ripples
- [ ] S023.13 [STD] [T1] Show captions in three languages
- [ ] S023.14 [STD] [T1] Fit every caption in both shapes
- [ ] S023.15 [MAX] [T5] Film a 3D scene with a camera path
- [ ] S023.16 [STD] [T1] Fire each sound cue exactly once
- [ ] S023.17 [MAX] [T5] Play film sound on its own channel
- [ ] S023.18 [STD] [T1] Decide when Skip has been pressed
- [ ] S023.19 [STD] [T1] Let the player choose tap or hold
- [ ] S023.20 [MAX] [T1] Put Skip on screen and restore sound
- [ ] S023.21 [STD] [T1] Pause the film when hidden or upright
- [ ] S023.22 [STD] [T1] Report film size, motion and words
- [ ] S023.23 [MAX] [T1] Replay films from the journal
- [ ] S023.24 [MAX] [T5] Watch the whole demo
- [ ] S023.25 [STD] [T2] Phase gate: Film ka engine

### S023.01  Describe a film as data   [MAX] [T1]
Goal:   A film is typed data: shots with times, layers, camera move, caption key, sound cues and transition, with a four-shot demo film.
Read:   docs/v2/FILMS.md, docs/v2/FILM_INTRO.md
Change: src/film/timeline.ts, test/app2/film.test.ts
Do:     1. Write the test "film: demo has four shots covering 0 to 20 seconds without gaps". 2. Types: Film, Shot {id,t0,t1,layers,camera,caption?,cues,transition}; layer union picture, shapes, particles, scene3d, text. 3. Camera union: pan, push, tilt, hold; transition union: cut, fade, flash; easing linear or smooth. 4. Export demoFilm: one picture shot, one shapes shot, one particles shot, one 3D shot, 5 s each.
Check:  npm run test:one -- "film: demo has four shots"
Expect: 1 pass, 0 fail
If stuck: Data only: no canvas or DOM types in timeline.ts.

### S023.02  Reject broken and still films   [STD] [T1]
Goal:   A validator names every gap, overlap, unknown caption key and shot that has no moving layer.
Read:   src/film/timeline.ts, src/core/data/strings.ts
Change: src/film/timeline.ts, test/app2/film.test.ts
Do:     1. Write the test "film: validator rejects gap, overlap, still shot, unknown caption". 2. A layer moves if its drift, sway, animation or particle speed is not zero, or the camera is not hold. 3. Return a list of problems with shot id; demoFilm must give none.
Check:  npm run test:one -- "film: validator rejects gap"
Expect: 1 pass, 0 fail
If stuck: Demo captions may use existing keys until the caption pocket.

### S023.03  Turn a time into a frame   [MAX] [T1]
Goal:   A pure function gives, for any second of a film, the active shot, its local progress and the caption, and says when the film has ended.
Read:   src/film/timeline.ts
Change: src/film/player.ts, test/app2/film.test.ts
Do:     1. Write the test "film: frameAt picks the shot at boundaries and ends at total length". 2. frameAt(film, seconds) returns a union: playing with shot, progress 0 to 1, caption key; or done. 3. A boundary second belongs to the later shot; negative time clamps to 0; no clock inside.
Check:  npm run test:one -- "film: frameAt picks the shot"
Expect: 1 pass, 0 fail
If stuck: Same input must give the same frame: nothing random here.

### S023.04  Move the camera with easing   [STD] [T1]
Goal:   Pan, push, tilt and hold give each layer an offset and scale that depend on progress and layer depth.
Read:   src/film/player.ts, src/film/timeline.ts
Change: src/film/player.ts, test/app2/film.test.ts
Do:     1. Write the test "film: camera moves shift near layers more than far ones". 2. Depth 0 far to 1 near; offset = move amount x (0.2 + 0.8 x depth). 3. Push scales from 1.0 to the given value; smooth easing is t x t x (3 - 2t); hold gives zero.
Check:  npm run test:one -- "film: camera moves shift near layers"
Expect: 1 pass, 0 fail
If stuck: Keep one function for offset and scale; no per-move classes.

### S023.05  Cut, fade and flash between shots   [STD] [T1]
Goal:   The frame carries the veil colour and strength for fades of 0.4 s and white flashes of 0.2 s.
Read:   src/film/player.ts, src/film/timeline.ts
Change: src/film/player.ts, test/app2/film.test.ts
Do:     1. Write the test "film: fade veils 0.4 s and flash 0.2 s". 2. Fade goes to black over the last 0.2 s and back over the first 0.2 s of the next shot. 3. Flash is white at full strength on the first tick and gone by 0.2 s; cut has no veil.
Check:  npm run test:one -- "film: fade veils 0.4 s"
Expect: 1 pass, 0 fail
If stuck: The veil sits below the Skip button.

### S023.06  Hold everything when motion is reduced   [STD] [T1]
Goal:   With reduced motion, every shot shows its middle frame without camera moves, particles or flashes, keeping captions and timing.
Read:   src/film/player.ts, src/film/timeline.ts
Change: src/film/player.ts, test/app2/film.test.ts
Do:     1. Write the test "film: reduced motion holds progress 0.5 with no flash": two seconds in one shot give equal offsets and anim time, flash 0, same caption and boundaries. 2. frameAt takes a reduced flag and returns anim, the only time drawers may use: shot seconds normally, the shot's middle when reduced. 3. Offsets zero and progress fixed at 0.5 when reduced. 4. Flashes become cuts; fades stay.
Check:  npm run test:one -- "film: reduced motion holds"
Expect: 1 pass, 0 fail
If stuck: Film length does not change.

### S023.07  Draw picture layers on the canvas   [MAX] [T1]
Goal:   A frame draws its picture layers far to near, cropped to cover landscape and square views, with a plain painted stand-in while a picture loads.
Read:   src/film/player.ts, src/film/timeline.ts, src/render/storyPicture.ts, test/app/fake-canvas.ts
Change: src/film/draw.ts, test/app2/film.test.ts
Do:     1. Write the test "film: layers draw far to near and cover the whole view" using the fake canvas at 1600x720 and 860x720. 2. drawFrame(c, frame, assets, view) draws each picture with its offset and scale, scaled to cover. 3. Missing or unloaded picture: fill a gradient tinted by the shot id and draw the shot number, never leave the old frame. 4. Set imageSmoothingQuality high; save and restore the context.
Check:  npm run test:one -- "film: layers draw far to near"
Expect: 1 pass, 0 fail
If stuck: Overscan each layer 12 percent so pans never show an edge.

### S023.08  Play a film in the game page   [MAX] [T5]
Goal:   ?film=demo plays the demo, then the title; with reduced motion the pictures hold still.
Read:   src/web/main.ts, src/film/draw.ts, src/film/player.ts, tools/pageshot.ts
Change: src/web/film.ts, src/web/main.ts, tools/see.ts, tools/chrome.ts
Do:     1. In src/web/film.ts keep a small controller: start time, tick, draw, done callback; time from the frame clock; keep frames coming until done. 2. It passes the reduce-motion media query main.ts already uses into frameAt. 3. In main.ts add a film screen state and read the film id from the query in dev builds and captures. 4. Register see-scene v2-film-page on the built page: reduced motion at seconds 1 and 4 (emulate the media feature in tools/chrome.ts), normal at 7 and 22, joined.
Check:  SEE: npm run see -- v2-film-page --size 1280x720; frames one and two are identical and show shot 1, frame three shows shot 2, frame four is the title
Expect: four frames as named
If stuck: Put the logic in film.ts; main.ts only routes.

### S023.09  Let the watch tool clip a film   [STD] [T5]
Goal:   Watch records a film between two seconds and adds a sheet frame after every mark.
Read:   tools/watch.ts, src/web/film.ts
Change: tools/watch.ts, src/web/film.ts, src/film/timeline.ts
Do:     1. Register scene film:demo in src/web/scenes.ts: tick is film time at 30 a second. tools/watch.ts: two numbers mean from and to; one still means length. 2. Films get marks [{at, name}] in src/film/timeline.ts; the demo gets one named flash at 7.5. 3. For each mark in the clip, print 'mark second name' and add the frame 0.05 s later to the contact sheet, labelled. 4. Step film time by frame, never wall time; see needs no change: --tick 75 is second 2.5.
Check:  WATCH: npm run watch -- film:demo 0 20 --size 1280x720; 600 frames, quarters show shots 1 to 4 in order, a line mark 7.5 flash and its labelled frame
Expect: 600 frames, four shots, mark
If stuck: Give film.ts a seek(second) used only by capture.

### S023.10  Make the first film pictures by prompt   [MAX] [T5]
Goal:   The prompt file lists each demo picture, and the demo shows a far snow valley behind a near pine layer without seams.
Read:   docs/v2/FILM_INTRO.md, docs/v2/IZZAT2.md, src/film/draw.ts
Change: design2/film_prompts.json, art/film/demo_far.webp, art/film/demo_near.webp, src/web/film.ts
Do:     1. In design2/film_prompts.json store id, file, width 1600, height 900 and prompt per picture. 2. Generate a far snow valley and a near pine layer with transparency, using your image tool; no flags, text or people. 3. Save webp under 180 kB each in art/film and import them in src/web/film.ts.
Check:  SEE: npm run see -- film:demo --tick 75 --size 1280x720; snow peaks behind, pine trees in front covering part of them, no empty corner, no straight seam, no lettering
Expect: all criteria visible
If stuck: If transparency fails, generate on flat colour and key it out.

### S023.11  Animate silhouettes by code   [MAX] [T1]
Goal:   Shape layers draw named silhouettes whose limbs, cloth or position change with time, shown by walking figures and flapping bunting.
Read:   src/film/draw.ts, src/film/timeline.ts, src/render/paint.ts
Change: src/film/draw.ts, src/film/timeline.ts, test/app2/film.test.ts
Do:     1. Write the test "film: every shapes id has a drawer and changes between two times". 2. Shape layer {id, x, y, size, speed, seed}; drawers live in one record keyed by a union of ids. 3. Start with walker (two-leg cycle) and bunting (wave along a string); use both in the demo. 4. Animation time is the frame's anim value, never the clock.
Check:  npm run test:one -- "film: every shapes id has a drawer"
Expect: 1 pass, 0 fail
If stuck: Drawers take time in seconds and no random calls.

### S023.12  Add snow, birds, sparks and ripples   [MAX] [T1]
Goal:   Four seeded particle kinds move smoothly and repeat identically for the same film time.
Read:   src/film/draw.ts, src/film/timeline.ts, src/render/paint.ts
Change: src/film/draw.ts, src/film/timeline.ts, test/app2/film.test.ts
Do:     1. Write the test "film: particles are the same at the same second and differ later". 2. Position is a pure function of seed, index and the frame's anim time: no stored particle state. 3. Snow drifts and wraps, birds flap across, sparks rise and fade, ripples expand as rings. 4. At most 200 particles a layer.
Check:  npm run test:one -- "film: particles are the same"
Expect: 1 pass, 0 fail
If stuck: Use hash from src/render/paint.ts for per-particle numbers.

### S023.13  Show captions in three languages   [STD] [T1]
Goal:   Each caption key shows its Hinglish, Hindi or English line in a band at the bottom for as long as its shot lasts.
Read:   src/film/draw.ts, src/film/player.ts, src/core/data/strings.ts
Change: src/film/draw.ts, src/core/data/strings.ts, test/app2/film.test.ts, src/web/film.ts
Do:     1. Write the test "film: caption follows shot times in all three languages": read the drawn text from the fake canvas through the film.ts controller's draw. 2. Add three demo keys film.demo.1 to 3 with three strings each. 3. Draw a dark band with light text, fading in over 0.3 s; no band when the shot has no caption.
Check:  npm run test:one -- "film: caption follows shot times"
Expect: 1 pass, 0 fail
If stuck: Text layers use the same keys, never literal words.
Criteria: I1.3

### S023.14  Fit every caption in both shapes   [STD] [T1]
Goal:   No film caption in any language overflows its two-line band at landscape 1600x720 or square 860x720.
Read:   src/film/draw.ts, src/app/fitText.ts, src/core/data/strings.ts
Change: src/film/draw.ts, test/app2/film.test.ts
Do:     1. Write the test "film: captions fit two lines in landscape and square" over every film key. 2. Wrap to two lines, then shrink from 34 down to 24 units. 3. Keep the band 24 units above the bottom safe area.
Check:  npm run test:one -- "film: captions fit two lines"
Expect: 1 pass, 0 fail
If stuck: A line that still overflows at 24 must be shortened in strings.
Criteria: I1.3

### S023.15  Film a 3D scene with a camera path   [MAX] [T5]
Goal:   A scene3d layer shows the existing valley from a camera moving along given points, with the caption drawn on top.
Read:   src/web/valley.ts, src/render/valley/camera.ts, src/render/valley/portrait.ts, src/film/player.ts
Change: src/web/valley.ts, src/web/film.ts, src/film/player.ts, test/app2/film.test.ts
Do:     1. Write the test "film: camera path interpolates position and target" for start, middle and end. 2. Path is two to four points with position and look-at; interpolate smoothly by shot progress. 3. Add one function in src/web/valley.ts that renders the valley with a given camera; run the test. 4. Give demo shot 4 a path and a caption; restore the game camera when the film ends.
Check:  WATCH: npm run watch -- film:demo 15 20 --size 1280x720; the valley ground is visible, a named tree or rock shifts across the frame between first and last frame, caption on top
Expect: camera moves, caption shown
If stuck: The 2D canvas must clear to transparent over a 3D shot.

### S023.16  Fire each sound cue exactly once   [STD] [T1]
Goal:   Playing through a film yields every cue once at its second, even when a frame is skipped.
Read:   src/film/player.ts, src/film/timeline.ts
Change: src/film/player.ts, test/app2/film.test.ts, src/web/film.ts
Do:     1. Write the test "film: cues fire once across long frames and after seek": tick the film.ts controller and count calls to its sound callback. 2. cuesBetween(film, from, to) returns cues with from < at <= to; the cue at 0 fires on start. 3. Seeking does not replay passed cues; the controller sends each to the mixer callback.
Check:  npm run test:one -- "film: cues fire once"
Expect: 1 pass, 0 fail
If stuck: Keep the last played second in the controller.
Criteria: I1.3

### S023.17  Play film sound on its own channel   [MAX] [T5]
Goal:   Film cues play through one channel that can fade out alone, using the existing synthesiser.
Read:   src/web/mixer.ts, src/audio/sfx.ts, src/web/film.ts, src/film/timeline.ts
Change: src/web/mixer.ts, src/web/film.ts, src/film/timeline.ts
Do:     1. Add a film gain node in src/web/mixer.ts feeding the master volume, with play and fade functions that accept an offline context. 2. Cue union: wind, drum, flute note, water, birds; synthesise each from waves and noise. 3. Demo cue seconds: wind 0, flute 2, birds 6, water 11, drum 16. 4. Register hear-cue film:demo in src/web/cues.ts rendering that 20 s track.
Check:  HEAR: npm run hear -- film:demo; wind from 0, a flute note near 2, chirps near 6, water near 11, a low drum near 16, no clicks
Expect: five sounds in order
If stuck: Honour the sound setting: off means silent.
Criteria: I1.3

### S023.18  Decide when Skip has been pressed   [STD] [T1]
Goal:   Skip is available from second zero and completes on a tap, or after a 600 ms hold when hold is chosen.
Read:   src/film/player.ts, src/app/story.ts
Change: src/film/player.ts, test/app2/film.test.ts, src/core/data/strings.ts, src/web/film.ts
Do:     1. Write the test "film: skip works at second 0 by tap and by 600 ms hold": send pointer events to the film.ts controller; done fires once. 2. Pure state: idle, pressed at time, skipped; release early under hold mode cancels. 3. Button box top-right, 200 x 90 units inside safe insets; presses outside do nothing. 4. Add three strings for settings.skipHold and film.skip for the button.
Check:  npm run test:one -- "film: skip works at second 0"
Expect: 1 pass, 0 fail
If stuck: No start-up delay before the button accepts presses.
Criteria: I1.2

### S023.19  Let the player choose tap or hold   [STD] [T1]
Goal:   A settings row chooses tap or hold for film Skip, saved and defaulting to tap, with old saves loading unchanged.
Read:   src/app/save.ts, src/app/settings.ts, design/screens.json
Change: src/app/save.ts, src/app/settings.ts, design/screens.json, test/app2/film.test.ts
Do:     1. Write the test "film: skipHold defaults false, old saves load, settings row toggles it". 2. Add save field skipHold in newSave, migrate and validate. 3. Add settings action skipHold with its row, toggled like shake, without overlap. 4. The row label uses the string settings.skipHold added earlier.
Check:  npm run test:one -- "film: skipHold defaults false"
Expect: 1 pass, 0 fail
If stuck: Existing screen and save tests show what else must list the field.
Criteria: I1.2

### S023.20  Put Skip on screen and restore sound   [MAX] [T1]
Goal:   The Skip button is drawn from the first frame; skipping fades film sound in 0.2 s and ends the film within 0.7 s with music as before.
Read:   src/web/film.ts, src/web/mixer.ts, src/web/main.ts, src/film/player.ts
Change: src/web/film.ts, src/film/draw.ts, src/web/main.ts, test/app2/film.test.ts
Do:     1. Write the test "film: skip ends within 700 ms, fades 200 ms, restores music": through the controller with a fake mixer; Skip drawn on frame one; Escape and back also skip. 2. Draw Skip top-right above veils and captions, with a filling ring in hold mode. 3. Stop game music on start; restore the previous track on end or skip. 4. Keyboard Escape and the back button also skip. 5. main.ts hands the saved skipHold value to the film controller.
Check:  npm run test:one -- "film: skip ends within 700 ms"
Expect: 1 pass, 0 fail
If stuck: syncScore in main.ts decides the track: make film a silent place.
Criteria: I1.2

### S023.21  Pause the film when hidden or upright   [STD] [T1]
Goal:   The film clock and sound stop while the page is hidden or held upright, and resume from the same second.
Read:   src/web/film.ts, src/platform/page.ts, src/app2/upright.ts
Change: src/web/film.ts, src/web/main.ts, test/app2/film.test.ts
Do:     1. Write the test "film: hidden or upright freezes the film second": drive the controller with visibility and size changes; second and sound stop, turn card drawn. 2. Count only active time; drop gaps longer than 0.25 s. 3. Show the turn card over the film when upright.
Check:  npm run test:one -- "film: hidden or upright freezes"
Expect: 1 pass, 0 fail
If stuck: Sound cues must not burst out on resume.

### S023.22  Report film size, motion and words   [STD] [T1]
Goal:   The film-check tool prints each film with length, shots, picture kilobytes, still shots and missing strings, and fails on any problem.
Read:   src/film/timeline.ts, design2/film_prompts.json, src/core/data/strings.ts
Change: tools/film-check.ts, test/app2/film.test.ts
Do:     1. Write the test "film: check tool flags an oversize picture and a missing string". 2. Limits: 180 kB a picture, 2.2 MB a film, no still shot, three strings per key. 3. Also flag a picture file with no prompt row; exit 1 on any problem.
Check:  npm run test:one -- "film: check tool flags"
Expect: 1 pass, 0 fail
If stuck: Export a pure report function; the command only prints it.

### S023.23  Replay films from the journal   [MAX] [T1]
Goal:   The journal has a Films page where each seen film plays again with Skip and unseen ones show locked.
Read:   src/web/journal.ts, src/app/story.ts, src/web/main.ts, src/film/player.ts
Change: src/web/journal.ts, src/web/main.ts, src/film/player.ts, test/app2/film.test.ts
Do:     1. Write the test "film: journal lists seen films as playable and others locked": tap rows through the journal's action function; seen starts the film. 2. Keep a film registry in src/film/player.ts: id, title key, seen mark; the demo stays unlisted. 3. Add page films to the journal tabs; playing returns to that page and marks nothing new. 4. Add title strings in three languages for the Films tab and the locked row.
Check:  npm run test:one -- "film: journal lists seen films"
Expect: 1 pass, 0 fail
If stuck: With no film registered yet, test with a fixture list.
Criteria: I2.3

### S023.24  Watch the whole demo   [MAX] [T5]
Goal:   The demo plays through in the built page with motion in every shot, captions, and Skip on screen in every frame.
Read:   src/web/film.ts, src/film/draw.ts, src/film/timeline.ts, tools/film-check.ts
Change: src/web/film.ts, src/film/draw.ts, src/film/timeline.ts
Do:     1. Run node tools/film-check.ts demo and fix any problem. 2. Record the full demo. 3. Fix any jump, seam or flicker seen, and record again.
Check:  WATCH: npm run watch -- film:demo 0 20 --size 1280x720; something moves within each of four shots, captions readable, Skip top-right in every frame, no blank frame
Expect: all four happen
If stuck: Cache gradients and band text between frames.

### S023.25  Phase gate: Film ka engine   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S023/spec.md, specs/S023/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S023/tasks.md, docs/v2/SCORE.md, specs/S023/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
