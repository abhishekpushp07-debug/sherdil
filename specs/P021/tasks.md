Converged 2026-12-22

# P021 Mission list: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P021.01 [SOL] [T1] Add the two mission blocks
- [x] P021.02 [SOL] [T1] Place twenty tiles in two columns
- [x] P021.03 [SOL] [T1] Open a mission after the previous win
- [x] P021.04 [SOL] [T1] Keep Part 2 shut until mission 10
- [x] P021.05 [SOL] [T1] Describe the star row of a tile
- [x] P021.06 [SOL] [T1] Build the data for one tile
- [x] P021.07 [SOL] [T1] Draw an open tile
- [x] P021.08 [SOL] [T1] Draw a locked tile
- [x] P021.09 [SOL] [T1] Create the mission list screen controller
- [x] P021.10 [SOL] [T5] Wire the screen into the app (repaired)
- [x] P021.11 [SOL] [T1] Check the list fits without scrolling
- [x] P021.12 [SOL] [T5] Look at the list in all languages
- [x] P021.13 [SOL] [T1] Add the hit test for tiles
- [x] P021.14 [SOL] [T1] Turn a tap into an action
- [x] P021.15 [SOL] [T5] Open the brief on tap
- [x] P021.16 [SOL] [T1] Add the locked sound recipe
- [x] P021.17 [SOL] [T1] Play the locked sound on a locked tap
- [x] P021.18 [SOL] [T1] Work out the shake offset
- [x] P021.19 [SOL] [T5] Shake the tapped locked tile
- [x] P021.20 [SOL] [T1] Count the star total
- [x] P021.21 [SOL] [T5] Show the star total in the header
- [x] P021.22 [SOL] [T1] Test star display on a played save
- [x] P021.23 [SOL] [T1] Refresh tiles after returning from play
- [x] P021.24 [SOL] [T1] Run all mission list tests together
- [x] P021.25 [SOL] [T2] Phase gate: mission list

### P021.01  Add the two mission blocks   [SOL] [T1]
Goal:   A pure function returns ten Part 1 mission ids and ten Part 2 mission ids, in order, without Endless.
Read:   src/core/data/missions.ts
Change: src/app/missions.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: two blocks of ten" in the new test file. 2. Add missionBlocks() returning two readonly id arrays, built from MISSIONS by their part field. 3. Leave mission 21 (Endless) out; it has its own button on the home screen.
Check:  npm run test:one -- "missions: two blocks of ten"
Expect: 1 pass, 0 fail
If stuck: Read the part field from the table; do not type the twenty ids by hand.

### P021.02  Place twenty tiles in two columns   [SOL] [T1]
Goal:   Each mission id has a fixed tile box inside its block list from the screen design.
Read:   design/screens.json, src/app/missions.ts
Change: src/app/missions.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: tile boxes stay inside their list". 2. Add tileBox(id): two columns, 310 by 90, row step 102, filled left to right. 3. Part 1 starts at x 40, y 110; Part 2 starts at x 40, y 690. 4. Assert that no two of the twenty boxes overlap.
Check:  npm run test:one -- "missions: tile boxes stay"
Expect: 1 pass, 0 fail
If stuck: Column is (id - 1) % 2 and row is floor(((id - 1) % 10) / 2), with x at 40 plus 330 per column.

### P021.03  Open a mission after the previous win   [SOL] [T1]
Goal:   isOpen says yes for mission 1 and for any mission whose previous mission has at least one star.
Read:   src/app/missions.ts, src/app/save.ts
Change: src/app/missions.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: unlock rule previous mission won". 2. Add isOpen(stars, id) taking the stars record from the save. 3. Return true for id 1; otherwise require stars of id minus 1 to be above zero. 4. Cover a new save, a gap in wins and the last mission.
Check:  npm run test:one -- "missions: unlock rule"
Expect: 1 pass, 0 fail
If stuck: A missing entry in the stars record means zero stars, so do not treat undefined as won.

### P021.04  Keep Part 2 shut until mission 10   [SOL] [T1]
Goal:   No Part 2 tile can open while mission 10 has no star, even if a later entry exists.
Read:   src/app/missions.ts
Change: src/app/missions.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: part 2 locked until mission 10". 2. Make isOpen return false for ids 11 to 20 when mission 10 has zero stars. 3. Test a damaged save with a star on mission 12 but none on mission 10. 4. Check that winning mission 10 opens mission 11 only.
Check:  npm run test:one -- "missions: part 2 locked"
Expect: 1 pass, 0 fail
If stuck: The previous-win rule alone would open mission 13 from the damaged save, so check mission 10 first.

### P021.05  Describe the star row of a tile   [SOL] [T1]
Goal:   A pure function turns a star count into a three-character row of filled and empty stars.
Read:   src/app/missions.ts
Change: src/app/missions.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: star row shows filled and empty". 2. Add starRow(n) returning three characters: filled stars first, then empty ones. 3. Clamp the count to the range 0 to 3 so a damaged save cannot crash it. 4. Test the counts 0, 1, 2, 3 and 7.
Check:  npm run test:one -- "missions: star row shows"
Expect: 1 pass, 0 fail
If stuck: String repeat throws on a negative number, so clamp before you build the row.

### P021.06  Build the data for one tile   [SOL] [T1]
Goal:   tileView returns everything a tile shows: id, name key, lock state, star row and box.
Read:   src/app/missions.ts
Change: src/app/missions.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: tile view shows stars or lock". 2. Add the type TileView as a union of kind open (with stars) and kind locked. 3. Add tileView(save, id) using isOpen, starRow and tileBox. 4. Use the name key m1.name to m20.name; never put mission names in code.
Check:  npm run test:one -- "missions: tile view shows"
Expect: 1 pass, 0 fail
If stuck: The locked kind must not carry a star row, so the drawing code cannot show stars on a locked tile.

### P021.07  Draw an open tile   [SOL] [T1]
Goal:   An open tile shows its number, its name in the current language and its three stars.
Read:   src/app/missions.ts, src/render/draw.ts, src/app/i18n.ts
Change: src/app/missions.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: open tile writes": a fake context gets number, translated name and the star row. 2. Add drawTile(ctx, view, t) using box and text from src/render/draw.ts. 3. Draw number and name on the first line and the gold star row below. 4. Shrink the name font until it fits 280 px wide.
Check:  npm run test:one -- "missions: open tile writes"
Expect: 1 pass, 0 fail
If stuck: Hindi names are wider than Hinglish ones, so measure the translated text, not the key.

### P021.08  Draw a locked tile   [SOL] [T1]
Goal:   A locked tile is grey and shows a small lock and the locked line instead of stars.
Read:   src/app/missions.ts
Change: src/app/missions.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: locked tile writes": a fake context gets the menu.locked text and no stars. 2. Extend drawTile with the locked case using a switch on the view kind. 3. Draw a small lock with one box and one arc, using no image file. 4. Write the menu.locked text under the mission name.
Check:  npm run test:one -- "missions: locked tile writes"
Expect: 1 pass, 0 fail
If stuck: Keep the grey text readable: light grey on dark grey, never dark on dark.

### P021.09  Create the mission list screen controller   [SOL] [T1]
Goal:   The missions controller builds twenty tiles on enter, draws them over the design, and back returns home.
Read:   src/app/router.ts, src/app/missions.ts, design/screens.json
Change: src/app/missions.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: controller draws twenty": enter reads the save once, draw writes twenty tiles, menu.back pops. 2. Add the missions controller using the Controller type in src/app/router.ts. 3. On enter, read the save once and build twenty tile views. 4. Draw the design elements first, then each tile over its list area.
Check:  npm run test:one -- "missions: controller draws twenty"
Expect: 1 pass, 0 fail
If stuck: Do not build the views every frame; rebuild them only on enter and after a language change.

### P021.10  Wire the screen into the app   [SOL] [T5]
Goal:   The Missions button on home opens the new list and the old prototype list is gone.
Read:   src/web/main.ts, src/app/missions.ts, src/app/router.ts
Change: src/web/main.ts, src/render/missions.ts
Do:     1. Register the missions controller with the screen stack in src/web/main.ts. 2. Delete the old mission-list drawing block and its tap areas from the prototype draw function. 3. Until tile taps are built, start an open mission when a tap lands in its tileBox.
Check:  LOOK: after npm run build tap through to Missions; two headings with ten tiles each show, and tapping tile 1 starts it.
Expect: twenty tiles in two blocks
If stuck: Leave the Endless button off this list; home has it.

### P021.11  Check the list fits without scrolling   [SOL] [T1]
Goal:   A test proves every element of the missions screen lies inside the 720 by 1280 picture.
Read:   design/screens.json, src/app/missions.ts
Change: test/app/missions.test.ts
Do:     1. Write the test "missions: everything fits without scroll". 2. Load the missions screen from design/screens.json inside the test. 3. Assert every element box and every tile box lies inside 720 by 1280. 4. Assert that no tile overlaps a heading or the back button.
Check:  npm run test:one -- "missions: everything fits"
Expect: 1 pass, 0 fail
If stuck: The design lists overlap their tiles on purpose, so compare tiles with text and buttons only.

### P021.12  Look at the list in all languages   [SOL] [T5]
Goal:   Every tile name and both headings are readable in Hinglish, Hindi and English with nothing cut off.
Read:   src/app/missions.ts, src/core/data/strings.ts
Change: src/app/missions.ts
Do:     1. Build the page and open the missions screen. 2. Switch language on the title screen and look at the list three times. 3. Where a name or the locked line spills out, lower only its font size in drawTile. 4. Do not change any string.
Check:  LOOK: out/sher-choti.html, missions screen, in all three languages: no text crosses a tile edge.
Expect: All twenty tiles keep their text inside the box, with no page scroll.
If stuck: The locked line is the longest text, especially in English, so check a locked tile first.

### P021.13  Add the hit test for tiles   [SOL] [T1]
Goal:   A touch inside a tile returns that mission id and its lock state; a touch elsewhere returns nothing.
Read:   src/app/missions.ts
Change: src/app/missions.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: tap finds the tile". 2. Add tileAt(views, x, y) returning the touched view or null. 3. Test a corner of a tile, the gap between two tiles and the back button area.
Check:  npm run test:one -- "missions: tap finds"
Expect: 1 pass, 0 fail
If stuck: Tiles are 90 tall on a 102 step, so the 12 px gap between rows must return null.

### P021.14  Turn a tap into an action   [SOL] [T1]
Goal:   Tapping an open tile produces an open-brief action and tapping a locked tile produces a locked action.
Read:   src/app/missions.ts, src/app/router.ts
Change: src/app/missions.ts, src/app/router.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: open tap opens brief, locked tap does not". 2. Add the type MissionsAction with kind brief and kind locked, each with a mission id. 3. Add tapAction(views, x, y) returning one of these or null. 4. Pass the tap x and y to Controller action in router.ts and use them.
Check:  npm run test:one -- "missions: open tap opens"
Expect: 1 pass, 0 fail
If stuck: action receives only the list content today, so the tile needs the touch point as well.

### P021.15  Open the brief on tap   [SOL] [T5]
Goal:   Tapping an open tile moves to the brief screen with that mission id remembered.
Read:   src/app/missions.ts, src/app/router.ts, src/web/main.ts
Change: src/app/missions.ts, src/web/main.ts
Do:     1. On the brief action, keep the chosen mission id and push the brief screen. 2. Until the brief exists, let its placeholder call the existing start function, so story cards still show. 3. Mark the few placeholder lines with a comment naming phase 22.
Check:  LOOK: after npm run build tap tile 1; mission 1 starts and the snow map is visible, with no console error.
Expect: tile 1 leads into mission 1
If stuck: Push the brief screen rather than replacing the list, so that back returns to the list.

### P021.16  Add the locked sound recipe   [SOL] [T1]
Goal:   The sound table holds the locked and tap recipes exactly as the design lists them.
Read:   src/web/audio.ts, design/sfx.json
Change: src/web/audio.ts, test/app/audio.test.ts
Do:     1. Write the test "audio: recipes match design": locked and tap in SFX equal their rows in design/sfx.json. 2. Copy the locked row from design/sfx.json into the SFX table in src/web/audio.ts. 3. Copy the tap row too, keeping wave, pitch, length and gain.
Check:  npm run test:one -- "audio: recipes match design"
Expect: 1 pass, 0 fail
If stuck: Do not build the full sound engine here; it comes in a later phase.

### P021.17  Play the locked sound on a locked tap   [SOL] [T1]
Goal:   Tapping a locked tile plays the locked sound and does not change the screen.
Read:   src/app/missions.ts, src/web/main.ts
Change: src/app/missions.ts, test/app/missions.test.ts, src/web/main.ts
Do:     1. Write the test "missions: locked tap asks for the locked sound": fake play gets "locked" and the command is stay. 2. Give the controller a play(name) function as a plain argument. 3. Call play with locked on the locked action and nothing else. 4. Pass the real play function from main.ts.
Check:  npm run test:one -- "missions: locked tap asks"
Expect: 1 pass, 0 fail
If stuck: The app folder must not import the web folder, so the player is passed in, not imported.

### P021.18  Work out the shake offset   [SOL] [T1]
Goal:   A pure function gives a small side-to-side offset that ends at zero after 300 ms.
Read:   src/app/missions.ts
Change: src/app/missions.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: shake settles to zero". 2. Add shakeOffset(msSinceTap) using a sine that shrinks from 8 px to nothing. 3. Return exactly 0 for negative times and for 300 ms or more. 4. Test a few times inside and outside the window.
Check:  npm run test:one -- "missions: shake settles"
Expect: 1 pass, 0 fail
If stuck: Pass elapsed time in as a number; the function must not read the clock itself.

### P021.19  Shake the tapped locked tile   [SOL] [T5]
Goal:   Only the tapped locked tile shakes, then rests in its place.
Read:   src/app/missions.ts, src/web/main.ts, src/app/router.ts
Change: src/app/missions.ts, src/web/main.ts
Do:     1. Store the tapped id and tap time in the controller state. 2. Add shakeOffset to that tile x position while drawing. 3. Pass the frame time into the controller draw call from the app. 4. Build and tap a locked tile.
Check:  LOOK: after npm run build tap tile 2 on a fresh save; only that tile wobbles and then rests in place.
Expect: one tile wobbles, nineteen stay still
If stuck: Offset only the drawing, not the tap box, or a second tap may miss the tile.

### P021.20  Count the star total   [SOL] [T1]
Goal:   starTotal returns the earned stars over all twenty missions and the maximum of 60.
Read:   src/app/missions.ts, src/app/save.ts
Change: src/app/missions.ts, test/app/missions.test.ts
Do:     1. Write the test "missions: star total ignores endless". 2. Add starTotal(stars) returning earned and max. 3. Sum only ids 1 to 20, each clamped to 0 to 3. 4. Test an empty record, a full one and one with a mission 21 entry.
Check:  npm run test:one -- "missions: star total"
Expect: 1 pass, 0 fail
If stuck: The stars record may hold an Endless entry, which must not push the total past 60.

### P021.21  Show the star total in the header   [SOL] [T5]
Goal:   The top of the list shows a gold star with earned and maximum stars.
Read:   design/screens.json, src/app/missions.ts
Change: design/screens.json, src/app/missions.ts
Do:     1. Add a bar element with content stars at x 520, y 4, w 180, h 32 to the missions list. 2. Draw a gold star, then earned, a slash and 60 inside it. 3. Refresh the number each time the screen is entered. 4. Build and look.
Check:  LOOK: out/sher-choti.html, missions screen; the top right shows a star with 0/60 on a fresh browser.
Expect: A small star total at the top right that does not touch the Part 1 heading.
If stuck: The Part 1 heading is centred and wide, so keep the bar above its top edge at y 40.

### P021.22  Test star display on a played save   [SOL] [T1]
Goal:   One test proves that a save with some wins gives the right tiles, stars and total together.
Read:   src/app/missions.ts
Change: test/app/missions.test.ts
Do:     1. Write the test "missions: a played save shows stars and locks". 2. Build a save with stars on missions 1, 2 and 3 of 3, 1 and 2. 3. Check the three star rows, that mission 4 is open and 5 is locked. 4. Check that the total reads 6 of 60.
Check:  npm run test:one -- "missions: a played save"
Expect: 1 pass, 0 fail
If stuck: Start from newSave in src/app/save.ts so the test keeps working when the save grows.

### P021.23  Refresh tiles after returning from play   [SOL] [T1]
Goal:   After a win the list shows the new stars and the next tile is open without reloading the page.
Read:   src/app/missions.ts, src/app/router.ts, src/web/main.ts
Change: src/app/missions.ts, test/app/missions.test.ts, src/web/main.ts
Do:     1. Write the test "missions: entering again rebuilds the tiles". 2. Make enter read the current save each time, not a copy taken at start. 3. Enter, change the stars in the save, enter again and compare the tiles. 4. Clear any old shake state on enter.
Check:  npm run test:one -- "missions: entering again"
Expect: 1 pass, 0 fail
If stuck: Pass a getSave function to the controller; a save object captured once will go stale.

### P021.24  Run all mission list tests together   [SOL] [T1]
Goal:   Every test whose name starts with missions: passes.
Read:   test/app/missions.test.ts
Change: test/app/missions.test.ts
Do:     1. Read the missions test file and remove duplicate assertions. 2. Keep every test name that starts with missions:. 3. Run the check and report the real output.
Check:  npm run test:one -- "missions:"
Expect: Every test whose name starts with missions: passes with 0 fail.
If stuck: If no test is found, check that test:one includes the test/app folder, and report it rather than editing package.json.

### P021.25  Phase gate: mission list   [SOL] [T2]
Goal:   Every success line of the mission list spec points at real code or a real test, and the phase is marked Converged.
Read:   specs/P021/spec.md, specs/P021/tasks.md
Change: specs/P021/tasks.md
Do:     1. Walk the success list in the spec and point at the code or test that meets each line. 2. Append every missing piece as a new numbered line at the end of the tasks file. 3. When nothing is missing, write Converged and the date at the top of the tasks file. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier lines in the tasks file; only append new ones below the last pocket.

## Phase evidence

- The tile-box tests checked all twenty positions against headings, bar, buttons and one another. The English, Hindi and Hinglish renders fit without scrolling and use the existing landscape atlas.
- A fresh save had one open tile. The part-two test blocks all ten later missions without a Mission 10 win. The played-save test checks filled and empty stars, locks and the 6 / 60 total. Re-entering reads the current profile and clears any shake.
- Chromium entered the first briefing, then the Mission 1 snow map. Locked tile feedback stayed on the board and used the design sound. During the motion check only the selected tile changed, the frame at 300 ms matched its starting state, and the reduced-motion trial stayed still.
- The grouped mission tests reported 17 passes and 0 failures. P021.10 also removed the legacy tile geometry from the renderer so drawing and touch checks use the same boxes.
