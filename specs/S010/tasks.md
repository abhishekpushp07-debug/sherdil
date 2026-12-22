# S010 Har screen: landscape aur khula Fold: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S010.01 [STD] [T1] Name the three screen classes
- [ ] S010.02 [STD] [T1] Size the logical view
- [ ] S010.03 [STD] [T1] Fill the screen without bars
- [ ] S010.04 [STD] [T1] Add anchor maps for two layouts
- [ ] S010.05 [STD] [T1] Keep controls apart
- [ ] S010.06 [STD] [T1] Keep the crease clear
- [ ] S010.07 [STD] [T1] Keep buttons under thumbs
- [ ] S010.08 [STD] [T1] Keep old screens drawable
- [ ] S010.09 [STD] [T1] Draw the turn-sideways card
- [ ] S010.10 [STD] [T1] Decide when to ask for a turn
- [ ] S010.11 [STD] [T1] Re-lay on every size change
- [ ] S010.12 [STD] [T1] Resume cleanly after a turn
- [ ] S010.13 [STD] [T1] Shoot the built page at any size
- [ ] S010.14 [MAX] [T5] Put the new layout into the page
- [ ] S010.15 [MAX] [T5] Show the card on an upright mission
- [ ] S010.16 [STD] [T1] Fit the camera to the class
- [ ] S010.17 [MAX] [T5] Render the field across wide and Fold screens
- [ ] S010.18 [MAX] [T5] Lay out the title for wide screens
- [ ] S010.19 [STD] [T1] Place the home screen elements
- [ ] S010.20 [MAX] [T5] Draw the wide home screen
- [ ] S010.21 [STD] [T1] Place the pause panel
- [ ] S010.22 [MAX] [T5] Draw the wide pause screen
- [ ] S010.23 [MAX] [T5] Check home on the open Fold
- [ ] S010.24 [STD] [T1] List screens still in the panel
- [ ] S010.25 [STD] [T2] Phase gate: Har screen: landscape aur khula Fold

### S010.01  Name the three screen classes   [STD] [T1]
Goal:   layoutClass returns landscape above aspect 1.35, square from 0.75 to 1.35, and upright below 0.75.
Read:   design2/screens.json, src/app/viewport.ts
Change: src/app2/layout.ts, test/app2/layout.test.ts
Do:     1. Write the test "layout: aspect picks landscape, square or upright": 2400x1080 landscape; 2176x1812 and 1812x2176 square; 1080x2400 upright; 1.35 square; 0.75 square. 2. Add layoutClass(w, h) as a pure function. 3. Zero or non-finite sizes return upright.
Check:  npm run test:one -- "layout: aspect picks landscape, square or upright"
Expect: 1 pass, 0 fail
If stuck: Aspect is width over height of the safe area.

### S010.02  Size the logical view   [STD] [T1]
Goal:   logicalView gives a view whose short side is 720 and whose long side follows the aspect, clamped to 0.75 to 2.4.
Read:   src/app/viewport.ts, src/core/data/arsenal.ts
Change: src/app2/layout.ts, test/app2/layout.test.ts
Do:     1. Write the test "layout: the short side is 720 units": 2400x1080 gives 1600x720; 2176x1812 gives about 865x720; 1812x2176 gives 720x865; 3000x1000 gives 1728x720. 2. Add logicalView(w, h). 3. Upright menus keep the old 720x1280 view.
Check:  npm run test:one -- "layout: the short side is 720 units"
Expect: 1 pass, 0 fail
If stuck: Below 1.0 the width is the short side.

### S010.03  Fill the screen without bars   [STD] [T1]
Goal:   placeView scales the logical view to cover the whole safe area for every aspect from 0.75 to 2.4.
Read:   src/app/viewport.ts, src/platform/page.ts
Change: src/app2/layout.ts, test/app2/layout.test.ts
Do:     1. Write the test "layout: every aspect from 0.75 to 2.4 fills": for aspects 0.75 to 2.4 in steps of 0.05, scaled view equals safe area within 1 px. 2. Add placeView(w, h, insets) returning scale, x, y like fit in viewport.ts. 3. Also assert toLogical from viewport.ts maps the four corners to the view's corners.
Check:  npm run test:one -- "layout: every aspect from 0.75 to 2.4 fills"
Expect: 1 pass, 0 fail
If stuck: Outside the range, centre with bars; assert that for 3.0.
Criteria: I9.1

### S010.04  Add anchor maps for two layouts   [STD] [T1]
Goal:   design2/screens.json holds landscape and square anchors, and resolveAnchors places every box inside the view.
Read:   design2/screens.json, src/app2/layout.ts
Change: design2/screens.json, src/app2/layout.ts, test/app2/layout.test.ts
Do:     1. Write the test "layout: anchors stay inside every screen": for 972x720, 1600x720, 1728x720, 720x720, 720x865 every anchor box lies inside. 2. Add anchors [corner, dx, dy, w, h] to the JSON and import it in layout.ts. Landscape br: aad 100,110,140; lot 260,90,120; reload 90,275,104; stance 230,240,104; grenade 380,80,104; swap 90,400,104; heal 360,210,104. 3. Landscape more: br loot 225,370,120; khukri 355,340,104; hold 90,525,100; tl map 116,116,200x200; health 146,263,260x70; tr pause 66,66,100; tc objective 0,51,420x70; eye 0,130,60; bc weapons 0,56,260x80. 4. Square br: aad 68,100,120; reload 68,232; swap 68,344; hold 68,456; lot 182,80; stance 182,192; loot 182,304; grenade 284,80; heal 284,192; khukri 284,304 (all 100). 5. Square: tl map, health as landscape; tr pause 66,66,100; objective 232,51,200x70; tc eye -58,46,60; bl weapons 166,56,300x80, stick 150,300. Landscape stick bl 180,230.
Check:  npm run test:one -- "layout: anchors stay inside every screen"
Expect: 1 pass, 0 fail
If stuck: If weapons meets the button cluster, move it left to 16 units from the cluster.

### S010.05  Keep controls apart   [STD] [T1]
Goal:   No two buttons or panels overlap in either layout at any tested size.
Read:   src/app2/layout.ts, design2/screens.json
Change: src/app2/layout.ts, design2/screens.json, test/app2/layout.test.ts
Do:     1. Write the test "layout: no two controls overlap": round buttons by centre distance, panels as boxes, at the five sizes; assert every anchor in screens.json except the stick was checked. 2. Stick is a touch area, not a box; leave it out. 3. Where a pair overlaps, move the anchor in design2/screens.json and say so in the report.
Check:  npm run test:one -- "layout: no two controls overlap"
Expect: 1 pass, 0 fail
If stuck: Run npm run validate2 if the table changed.

### S010.06  Keep the crease clear   [STD] [T1]
Goal:   In the square layout no anchor box comes within 24 units of the vertical centre line.
Read:   src/app2/layout.ts, design2/screens.json
Change: src/app2/layout.ts, design2/screens.json, test/app2/layout.test.ts
Do:     1. Write the test "layout: nothing sits on the fold crease": at 720x720, 720x865, 865x720 and 972x720 every box misses the band centre minus 24 to plus 24. 2. Fix anchors, not the test. 3. Stick hint centre must also be left of the band.
Check:  npm run test:one -- "layout: nothing sits on the fold crease"
Expect: 1 pass, 0 fail
If stuck: The narrowest square view is 720 wide: 336 units each side.
Criteria: I9.2

### S010.07  Keep buttons under thumbs   [STD] [T1]
Goal:   Every button is at least 100 units wide and within 560 units of the bottom-right corner in landscape, 480 in square.
Read:   src/app2/layout.ts, design2/screens.json
Change: src/app2/layout.ts, design2/screens.json, test/app2/layout.test.ts
Do:     1. Write the test "layout: buttons are big and in thumb reach": check every button anchor's width and centre distance at all five sizes; pause is exempt from reach. 2. 100 units is 9 mm on a 6.1 inch phone. 3. Fix anchors if one fails.
Check:  npm run test:one -- "layout: buttons are big and in thumb reach"
Expect: 1 pass, 0 fail
If stuck: Pause is at the top on purpose.
Criteria: I9.2

### S010.08  Keep old screens drawable   [STD] [T1]
Goal:   oldPanel returns a centred 720x1280 area scaled to fit any landscape or square view, and maps pointers back into it.
Read:   src/app2/layout.ts, src/app/viewport.ts, src/app/controls.ts
Change: src/app2/layout.ts, test/app2/layout.test.ts
Do:     1. Write the test "layout: old screens sit in a centred panel": in 1600x720 the panel is 405x720 at x 597.5; a tap at its centre maps to 360,640. 2. Add oldPanel(view) with box and scale, and toPanel(x, y) returning null outside it. 3. Old missions and menus not yet redrawn use this until phase 97.
Check:  npm run test:one -- "layout: old screens sit in a centred panel"
Expect: 1 pass, 0 fail
If stuck: This changes no old screen code.

### S010.09  Draw the turn-sideways card   [STD] [T1]
Goal:   drawUpright paints a full-view card with the string screen.turn, which now reads Phone teda karo in three languages.
Read:   src/app/turnCard.ts, test/app/fake-canvas.ts, test/app/strings.test.ts, src/core/data/strings.ts
Change: src/app2/upright.ts, src/core/data/strings.ts, test/app/strings.test.ts, test/app2/upright.test.ts
Do:     1. Write the test "layout: turn card says phone teda karo": draw on the fake canvas, assert full-view fill and the label; assert the three strings. 2. Set screen.turn to Phone teda karo, फ़ोन टेढ़ा करो, Turn your phone sideways. 3. Update the expected row in test/app/strings.test.ts. 4. Draw a phone turning a quarter with arrow, in the colours of src/app/turnCard.ts.
Check:  npm run test:one -- "layout: turn card says phone teda karo"
Expect: 1 pass, 0 fail
If stuck: Text at least 52 units.

### S010.10  Decide when to ask for a turn   [STD] [T1]
Goal:   Upright needs a turn only on play, paused and revive screens, never in menus or landscape.
Read:   src/web/main.ts, src/app2/layout.ts, src/app2/upright.ts, test/app2/upright.test.ts
Change: src/app2/upright.ts, test/app2/upright.test.ts
Do:     1. Write the test "layout: upright blocks only the mission": upright play, paused, revive need a turn; title, missions, brief, guide, records, result do not; landscape never. 2. Add needsTurn(at, class) in upright.ts; at is the union of the nine Screen at names in main.ts, listed above. 3. Route screens such as home, shop and settings are menus and never ask.
Check:  npm run test:one -- "layout: upright blocks only the mission"
Expect: 1 pass, 0 fail
If stuck: The test name starts with layout: even though it lives in upright.test.ts.
Criteria: I9.1

### S010.11  Re-lay on every size change   [STD] [T1]
Goal:   createRelayout applies the new layout in the same event on resize, orientationchange and visualViewport resize, and again 250 ms later.
Read:   src/platform/page.ts, src/app2/layout.ts
Change: src/app2/upright.ts, test/app2/upright.test.ts
Do:     1. Write the test "layout: a turn re-lays within 0.3 seconds": fake window with visualViewport; dispatch three events; apply runs at once, then after a fake 250 ms timer. 2. Use watchSize from src/platform/page.ts; inject size reader, apply and timer. 3. A second event cancels the pending late apply.
Check:  npm run test:one -- "layout: a turn re-lays within 0.3 seconds"
Expect: 1 pass, 0 fail
If stuck: Some phones report the old size on orientationchange; the late apply fixes it.
Criteria: I9.3

### S010.12  Resume cleanly after a turn   [STD] [T1]
Goal:   Changing between landscape and square never pauses; turning upright pauses; turning back starts the resume countdown on the same mission.
Read:   src/app2/upright.ts, src/app/pause.ts
Change: src/app2/upright.ts, test/app2/upright.test.ts
Do:     1. Write the test "layout: unfolding keeps play running": feed class changes through a reducer with a fake mission tick; assert pause states and unchanged tick. 2. Add turnStep(state, class) over PauseState and pauseStep from src/app/pause.ts. 3. A pause the player chose stays paused after turning back. 4. The reducer never restarts mission or music.
Check:  npm run test:one -- "layout: unfolding keeps play running"
Expect: 1 pass, 0 fail
If stuck: Remember who paused: player or turn.
Criteria: I9.3

### S010.13  Shoot the built page at any size   [STD] [T1]
Goal:   tools/pageshot.ts builds the game, opens it with a query at a given size and saves a PNG of exactly that size.
Read:   tools/chrome.ts, tools/see.ts, tools/build.ts, src/platform/page.ts
Change: tools/pageshot.ts, test/app2/pageshot.test.ts, tools/chrome.ts
Do:     1. Write the test "capture: pageshot saves the asked size": "?dev=1" at 2400x1080 gives a PNG 2400 by 1080. 2. Run the build, open out/sherdil.html plus the query through tools/chrome.ts, adding a navigate call there if missing; wait 3 s. 3. Arguments: query, size. Save out/see/page-<size>.png and print the path. 4. Exit 1 on a page error.
Check:  npm run test:one -- "capture: pageshot saves the asked size"
Expect: 1 pass, 0 fail
If stuck: Use a file URL with the query appended.

### S010.14  Put the new layout into the page   [MAX] [T5]
Goal:   The built page covers a 2400x1080 screen and shows the title inside the centred panel.
Read:   src/web/main.ts, src/app2/layout.ts, src/app2/upright.ts, src/platform/page.ts
Change: src/web/main.ts
Do:     1. In layout() of main.ts use layoutClass, placeView and createRelayout; upright keeps today's fit. 2. Draw old screens inside oldPanel and map pointers with toPanel; the valley surface takes the panel rectangle. 3. Replace the old landscape flag with needsTurn. 4. Add dev query open=title, home, mission or pause to main.ts, jumping straight there.
Check:  SEE: node tools/pageshot.ts "?dev=1&open=title" 2400x1080; title name and buttons inside a centred upright panel, flat colour either side to the edges, no turn card
Expect: all criteria true in the picture
If stuck: The valley surface must use the panel rectangle for old screens.

### S010.15  Show the card on an upright mission   [MAX] [T5]
Goal:   Held upright, a running mission is hidden behind the full-screen phone teda karo card.
Read:   src/web/main.ts, src/app2/upright.ts, src/app/pause.ts
Change: src/web/main.ts, src/app2/upright.ts
Do:     1. Draw drawUpright over the whole canvas when needsTurn is true. 2. Pause the mission through turnStep. 3. Mute footsteps and wind as the existing pause does.
Check:  SEE: node tools/pageshot.ts "?dev=1&open=mission" 1080x2400; the card covers all 1080 by 2400, reads Phone teda karo, no mission art, HUD or buttons show
Expect: all criteria true in the picture
If stuck: Check the card is drawn in canvas pixels, not inside the panel clip.
Criteria: I9.1

### S010.16  Fit the camera to the class   [STD] [T1]
Goal:   cameraView gives fov 46 in landscape, 54 in square and 58 upright, with the view's aspect, without moving the camera.
Read:   src/app2/layout.ts, src/render/valley/camera.ts
Change: src/app2/layout.ts, src/render/valley/camera.ts, test/app2/layout.test.ts
Do:     1. Write the test "layout: camera view follows the screen class": apply to valleyCamera, follow the same point: position identical across classes, aspect and fov differ. 2. Add cameraView(class, aspect) in layout.ts and applyView(camera, view) in camera.ts. 3. Call updateProjectionMatrix.
Check:  npm run test:one -- "layout: camera view follows the screen class"
Expect: 1 pass, 0 fail
If stuck: Default valleyCamera stays as it is for the old game.

### S010.17  Render the field across wide and Fold screens   [MAX] [T5]
Goal:   The wide=1 dev view renders the mission field across 2400x1080 and 2176x1812 with nothing stretched.
Read:   src/web/valley.ts, src/render/valley/camera.ts, src/app2/layout.ts, src/web/main.ts
Change: src/web/valley.ts, src/web/main.ts
Do:     1. Size the valley renderer from the surface's own aspect, not fixed 9 by 16; call applyView when wider than tall. 2. Add dev query wide=1 to main.ts: open mission 1 with the field full screen and no 2D overlay. 3. Shoot 2400x1080: field to all four edges, soldier whole in the lower half. 4. Shoot 2176x1812 and judge the check. Upright must still give the 9 by 16 picture.
Check:  SEE: node tools/pageshot.ts "?dev=1&wide=1" 2176x1812; 3D field touches all four edges with no flat bars, soldier whole in the lower half, figure not stretched
Expect: all criteria true in the picture
If stuck: Renderer size cap must keep the aspect exact.

### S010.18  Lay out the title for wide screens   [MAX] [T5]
Goal:   In landscape the title fills the screen with name on the left and its buttons on the right.
Read:   src/web/main.ts, src/app/title.ts, src/app2/layout.ts, src/render/valley/masthead.ts
Change: src/web/main.ts, src/app2/layout.ts, src/app/title.ts
Do:     1. Add titleBoxes(view) to layout.ts: name in the left half, play and settings in a right column. 2. Draw and hit-test the title from those boxes when not upright; upright keeps old coordinates. 3. Let title.ts and the masthead take the view size so the background covers it.
Check:  SEE: node tools/pageshot.ts "?dev=1&open=title" 2400x1080; background art reaches all four edges, game name in the left half, play and settings buttons in the right half, no text overlapping
Expect: all criteria true in the picture
If stuck: Use the same boxes for drawing and taps.

### S010.19  Place the home screen elements   [STD] [T1]
Goal:   homeBoxes places every button and bar of the home screen inside the view with no overlap, none on the square crease.
Read:   design/screens.json, src/app/home.ts, src/app2/layout.ts
Change: src/app2/layout.ts, test/app2/layout.test.ts
Do:     1. Write the test "layout: home elements fit wide and square": for 1600x720, 720x865 and 865x720, every home element from design/screens.json has one box; no overlaps. 2. Add homeBoxes(view): soldier area left, buttons in a right grid, coins and stars top. 3. Keep the element content ids, so home actions still match.
Check:  npm run test:one -- "layout: home elements fit wide and square"
Expect: 1 pass, 0 fail
If stuck: In square the buttons go right of the centre band.

### S010.20  Draw the wide home screen   [MAX] [T5]
Goal:   The home screen in landscape uses homeBoxes for drawing and taps.
Read:   src/app/home.ts, src/web/main.ts, src/app2/layout.ts, src/web/valley.ts
Change: src/app/home.ts, src/web/main.ts, src/web/valley.ts
Do:     1. Let the home controller take its boxes as input; default stays design/screens.json. 2. Pass homeBoxes(view) when not upright. 3. Draw the 3D soldier in the left area instead of the fixed top 600 rows.
Check:  SEE: node tools/pageshot.ts "?dev=1&open=home" 2400x1080; soldier whole in the left half, every home button in the right half, coins and stars at the top, no two boxes overlap
Expect: all criteria true in the picture
If stuck: Run npm run test:app; home tests use the default boxes.

### S010.21  Place the pause panel   [STD] [T1]
Goal:   pauseAreas gives resume, restart, leave and both toggles, each at least 100 units both ways, inside 1600x720 and 720x865, off the crease.
Read:   src/app/pause-view.ts, src/app2/layout.ts
Change: src/app/pause-view.ts, test/app2/layout.test.ts
Do:     1. Write the test "layout: pause buttons fit wide screens": five actions at both sizes, width and height at least 100, no overlap, none across the centre band at 720. 2. Give pauseAreas and pauseHit an optional view; without it the result is unchanged. 3. Landscape: two columns; square: buttons right of centre, toggles left.
Check:  npm run test:one -- "layout: pause buttons fit wide screens"
Expect: 1 pass, 0 fail
If stuck: Old pause tests must still pass unchanged.

### S010.22  Draw the wide pause screen   [MAX] [T5]
Goal:   Pausing in landscape shows the pause panel across the screen with every button readable.
Read:   src/app/pause-view.ts, src/web/main.ts, src/app2/layout.ts
Change: src/web/main.ts, src/app/pause-view.ts
Do:     1. Pass the view to drawPause and pauseHit when not upright. 2. Draw pause over the whole view, not inside the panel. 3. Place the blood and shake toggles, which main.ts draws, from the same layout.
Check:  SEE: node tools/pageshot.ts "?dev=1&open=pause" 2400x1080; field dimmed to all edges; resume, restart, leave, sound, music, blood and shake controls all inside the screen, none touching another
Expect: all criteria true in the picture
If stuck: Blood and shake toggles are drawn in main.ts; place them too.

### S010.23  Check home on the open Fold   [MAX] [T5]
Goal:   The home screen fills a 2176x1812 screen with no button on the centre line.
Read:   src/app2/layout.ts, src/web/main.ts, src/app/home.ts, src/app/pause-view.ts
Change: src/app2/layout.ts, src/web/main.ts
Do:     1. Shoot home at 2176x1812. 2. Judge edges and the centre line; fix boxes in layout.ts and shoot again. 3. Shoot home at 1080x2400: it must still look as before this phase.
Check:  SEE: node tools/pageshot.ts "?dev=1&open=home" 2176x1812; background to all four edges, no button crosses the vertical centre line, soldier and buttons whole
Expect: all criteria true in the picture
If stuck: Look at all four pictures after the last change.
Criteria: I9.1

### S010.24  List screens still in the panel   [STD] [T1]
Goal:   docs/v2/SCREENS_QUEUE.md names every screen id of design/screens.json as wide or queued, with only title, home and pause wide.
Read:   design/screens.json, src/app/screens.ts
Change: tools/screens-fit.ts, docs/v2/SCREENS_QUEUE.md, test/app2/layout.test.ts
Do:     1. Write the test "layout: every old screen is listed for redraw": read the doc; each id of design/screens.json appears once, at least 10 rows; title, home, pause say wide, others queued for phase 97. 2. Write tools/screens-fit.ts that writes the doc from design/screens.json. 3. Run it once.
Check:  npm run test:one -- "layout: every old screen is listed for redraw"
Expect: 1 pass, 0 fail
If stuck: A screen that overlaps in the panel is noted on its line.

### S010.25  Phase gate: Har screen: landscape aur khula Fold   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S010/spec.md, specs/S010/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S010/tasks.md, docs/v2/SCORE.md, specs/S010/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
