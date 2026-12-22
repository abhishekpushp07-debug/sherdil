Converged 2026-12-22

# P012 Canvas and scaling: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P012.01 [SOL] [T1] Fit the picture to a screen
- [x] P012.02 [SOL] [T1] Leave bars on long or wide screens
- [x] P012.03 [SOL] [T1] Cap the pixel ratio at two
- [x] P012.04 [SOL] [T1] Work out the canvas pixel size
- [x] P012.05 [SOL] [T1] Keep clear of notches and bars
- [x] P012.06 [SOL] [T1] Turn a touch into game coordinates
- [x] P012.07 [SOL] [T1] Check two tall phone sizes
- [x] P012.08 [SOL] [T1] Check a tablet and a small phone
- [x] P012.09 [SOL] [T1] Check a desktop window with insets
- [x] P012.10 [SOL] [T1] Read screen size and insets
- [x] P012.11 [SOL] [T1] Report resize and rotation
- [x] P012.12 [SOL] [T5] Size the canvas from the viewport (repaired)
- [x] P012.13 [SOL] [T5] Let the page use the whole screen
- [x] P012.14 [SOL] [T5] Route pointers through the viewport
- [x] P012.15 [SOL] [T5] Block scroll, zoom and long-press menu
- [x] P012.16 [SOL] [T1] Decide when the screen is landscape
- [x] P012.17 [SOL] [T1] Add the turn-your-phone words (repaired)
- [x] P012.18 [SOL] [T1] Draw the turn-your-phone card
- [x] P012.19 [SOL] [T5] Show the card and pause in landscape
- [x] P012.20 [SOL] [T5] Keep text sharp on dense screens (repaired)
- [x] P012.21 [ASTRA] [T1] Report a lost drawing surface (repaired)
- [x] P012.22 [ASTRA] [T5] Recover after the surface returns
- [x] P012.23 [SOL] [T5] Match the bar colour to the void
- [x] P012.24 [SOL] [T5] Check all five sizes by eye
- [x] P012.25 [SOL] [T2] Phase gate: check the success list

### P012.01  Fit the picture to a screen   [SOL] [T1]
Goal:   A pure function places the 720 x 1280 picture inside any screen without stretching.
Read:   src/core/data/arsenal.ts
Change: src/app/viewport.ts, test/app/viewport.test.ts
Do:     1. Write the test "viewport: fits a 360 by 640 screen": scale 0.5 and offsets 0, 0. 2. Add type View with scale, x, y in CSS pixels. 3. Add fit(width, height) using the smaller ratio against VIEW from arsenal.ts. 4. Centre the picture on both axes.
Check:  npm run test:one -- "viewport: fits a 360 by 640 screen"
Expect: 1 pass, 0 fail
If stuck: Using two different scales for the two axes stretches the soldier.

### P012.02  Leave bars on long or wide screens   [SOL] [T1]
Goal:   Extra screen space becomes equal bars on two opposite sides.
Read:   src/app/viewport.ts, test/app/viewport.test.ts
Change: src/app/viewport.ts, test/app/viewport.test.ts
Do:     1. Write the test "viewport: adds bars without stretching": 360 by 800 gives y 80, and 500 by 640 gives x 70. 2. Keep one scale for both axes. 3. Return the bar thickness through the x and y offsets only.
Check:  npm run test:one -- "viewport: adds bars without stretching"
Expect: 1 pass, 0 fail
If stuck: Offsets are in CSS pixels, not in game units.

### P012.03  Cap the pixel ratio at two   [SOL] [T1]
Goal:   Very dense phones draw at twice density and no more, which saves battery and speed.
Read:   src/app/viewport.ts, test/app/viewport.test.ts
Change: src/app/viewport.ts, test/app/viewport.test.ts
Do:     1. Write the test "viewport: ratio is capped at 2": ratios 1, 2 and 3.5 give 1, 2 and 2. 2. Add ratio(devicePixelRatio) returning at most 2. 3. Return 1 when the value is missing, zero or not a number.
Check:  npm run test:one -- "viewport: ratio is capped at 2"
Expect: 1 pass, 0 fail
If stuck: A zero ratio would make a zero-size canvas.

### P012.04  Work out the canvas pixel size   [SOL] [T1]
Goal:   One function says how large the canvas must be and where the picture sits in it.
Read:   src/app/viewport.ts, test/app/viewport.test.ts
Change: src/app/viewport.ts, test/app/viewport.test.ts
Do:     1. Write the test "viewport: backing size follows the ratio": 360 by 800 at ratio 3 gives 720 by 1600, scale 1, offsets 0, 160. 2. Add backing(width, height, devicePixelRatio) returning whole pixel width and height. 3. Also return the transform scale and offsets in backing pixels.
Check:  npm run test:one -- "viewport: backing size follows the ratio"
Expect: 1 pass, 0 fail
If stuck: Round sizes, or the browser truncates them and the picture blurs.

### P012.05  Keep clear of notches and bars   [SOL] [T1]
Goal:   fit keeps the whole picture inside the safe rectangle left by the insets.
Read:   src/app/viewport.ts, test/app/viewport.test.ts
Change: src/app/viewport.ts, test/app/viewport.test.ts
Do:     1. Write the test "viewport: safe area insets shrink the space": top 40, bottom 20 on 360 by 800 gives scale 0.5, y 90. 2. Add type Insets with top, right, bottom, left. 3. Give fit an insets argument and fit inside the remaining rectangle. 4. Treat missing insets as zero in every caller.
Check:  npm run test:one -- "viewport: safe area insets shrink the space"
Expect: 1 pass, 0 fail
If stuck: Centre inside the safe rectangle, not inside the whole screen.

### P012.06  Turn a touch into game coordinates   [SOL] [T1]
Goal:   Any touch position converts to the same 720 x 1280 space the game is drawn in.
Read:   src/app/viewport.ts, test/app/viewport.test.ts
Change: src/app/viewport.ts, test/app/viewport.test.ts
Do:     1. Write the test "viewport: pointer maps to logical coordinates": the screen centre maps to 360, 640 and a corner maps to 0, 0. 2. Add toLogical(view, x, y): subtract the offsets and divide by the scale. 3. Do not clamp; touches in the bars may give values outside the picture.
Check:  npm run test:one -- "viewport: pointer maps to logical coordinates"
Expect: 1 pass, 0 fail
If stuck: Pointer positions are CSS pixels, so never use backing pixels here.

### P012.07  Check two tall phone sizes   [SOL] [T1]
Goal:   Common tall phones map touches back to the exact point drawn.
Read:   src/app/viewport.ts, test/app/viewport.test.ts
Change: src/app/viewport.ts, test/app/viewport.test.ts
Do:     1. Write the test "viewport: transform holds on tall phones": 360 by 780 and 412 by 915. 2. Round-trip three game points through the view and toLogical for both sizes. 3. Check scale, both offsets and that the picture stays inside the screen. 4. Change viewport.ts only if a number is wrong.
Check:  npm run test:one -- "viewport: transform holds on tall phones"
Expect: 1 pass, 0 fail
If stuck: Compare with a tolerance of 0.001, not exact equality.

### P012.08  Check a tablet and a small phone   [SOL] [T1]
Goal:   A tablet gets side bars and a small phone still shows the whole picture.
Read:   src/app/viewport.ts, test/app/viewport.test.ts
Change: src/app/viewport.ts, test/app/viewport.test.ts
Do:     1. Write the test "viewport: transform holds on tablet and small": 768 by 1024 and 320 by 568. 2. Round-trip three game points through the view and toLogical for both sizes. 3. Check scale, both offsets and that the picture stays inside the screen. 4. Change viewport.ts only if a number is wrong.
Check:  npm run test:one -- "viewport: transform holds on tablet and small"
Expect: 1 pass, 0 fail
If stuck: On the tablet the height limits the scale, not the width.

### P012.09  Check a desktop window with insets   [SOL] [T1]
Goal:   A wide window with insets still maps touches correctly, the fifth tested size.
Read:   src/app/viewport.ts, test/app/viewport.test.ts
Change: src/app/viewport.ts, test/app/viewport.test.ts
Do:     1. Write the test "viewport: transform holds with insets": 1280 by 720 with a left inset of 40. 2. Round-trip three game points and one point in the side bar. 3. Check scale, both offsets and that the picture stays inside the screen. 4. Change viewport.ts only if a number is wrong.
Check:  npm run test:one -- "viewport: transform holds with insets"
Expect: 1 pass, 0 fail
If stuck: A point in the bar must give a negative or above 720 value.

### P012.10  Read screen size and insets   [SOL] [T1]
Goal:   One platform function gathers everything the layout needs from the phone.
Read:   src/platform/page.ts, test/app/page.test.ts
Change: src/platform/page.ts, test/app/page.test.ts
Do:     1. Write the test "page: reads size, ratio and insets": a fake window and a fake style give the four inset numbers. 2. Add readScreen(win, style) returning width, height, ratio and insets. 3. Parse inset values from custom properties such as --sat as numbers, default 0.
Check:  npm run test:one -- "page: reads size, ratio and insets"
Expect: 1 pass, 0 fail
If stuck: Style values arrive as text like "24px", so parse the number.

### P012.11  Report resize and rotation   [SOL] [T1]
Goal:   The game is told whenever the visible area changes.
Read:   src/platform/page.ts, test/app/page.test.ts
Change: src/platform/page.ts, test/app/page.test.ts
Do:     1. Write the test "page: resize and rotate call back": window resize, orientationchange and visualViewport resize each call back. 2. Add watchSize(win, onChange). 3. Listen for resize and orientationchange, and for resize on visualViewport when present.
Check:  npm run test:one -- "page: resize and rotate call back"
Expect: 1 pass, 0 fail
If stuck: visualViewport is missing on some web views, so test for it.

### P012.12  Size the canvas from the viewport   [SOL] [T5]
Goal:   The picture fills the window centred and unstretched, and follows every resize.
Read:   src/web/main.ts, src/app/viewport.ts, src/platform/page.ts
Change: src/web/main.ts, src/web/valley.ts
Do:     1. Add layout(): read the screen, set canvas width, height and CSS size from backing and the window. 2. Set the context transform so drawing stays in 720 x 1280. 3. Call layout at start and from watchSize.
Check:  LOOK: open out/sher-choti.html after npm run build, resize the window and see the title undistorted
Expect: the title screen stays undistorted while the window is resized
If stuck: Setting canvas width clears the transform, so set the transform afterwards.

### P012.13  Let the page use the whole screen   [SOL] [T5]
Goal:   The canvas covers the screen and inset values are available to the layout.
Read:   tools/build.ts, src/platform/page.ts
Change: tools/build.ts
Do:     1. Add viewport-fit=cover to the viewport meta. 2. Define --sat, --sar, --sab and --sal from env(safe-area-inset-*) in the style. 3. Let the canvas cover the full window and remove the aspect-ratio rule. 4. Run npm run build.
Check:  LOOK: open out/sher-choti.html phone-size; the canvas touches all four edges and computed --sat is not empty.
Expect: Canvas at all four edges and a value such as 0px for --sat.
If stuck: Without viewport-fit=cover the insets are always zero.

### P012.14  Route pointers through the viewport   [SOL] [T5]
Goal:   Buttons answer where they are drawn, with bars or without.
Read:   src/web/main.ts, src/app/viewport.ts
Change: src/web/main.ts
Do:     1. Replace toView in main.ts with toLogical and the current view. 2. Delete the old getBoundingClientRect arithmetic. 3. Ignore presses that start outside 0 to 720 by 0 to 1280. 4. Check the picture again after turning the window from tall to wide.
Check:  LOOK: open out/sher-choti.html wide, then tall, and click Khelo each time; the first story card opens.
Expect: Khelo works in both shapes.
If stuck: The view must be the one from the latest layout call.

### P012.15  Block scroll, zoom and long-press menu   [SOL] [T5]
Goal:   Holding, pinching or dragging never scrolls the page or opens a menu.
Read:   tools/build.ts, src/platform/page.ts, src/web/main.ts
Change: tools/build.ts, src/platform/page.ts, src/web/main.ts
Do:     1. Add overscroll-behavior none, user-select none and -webkit-touch-callout none in build.ts. 2. Add blockGestures(target) in page.ts that prevents contextmenu, gesturestart and double-click defaults. 3. Call it once from main.ts.
Check:  LOOK: open out/sher-choti.html with touch emulation; long-press, pinch and drag the title; nothing scrolls, zooms or opens.
Expect: No menu, no zoom and no scroll.
If stuck: Listeners that call preventDefault must be registered as not passive.

### P012.16  Decide when the screen is landscape   [SOL] [T1]
Goal:   A sideways phone is recognised while a desktop window is left alone.
Read:   src/app/viewport.ts, test/app/viewport.test.ts
Change: src/app/viewport.ts, test/app/viewport.test.ts
Do:     1. Write the test "viewport: wider than tall is landscape": touch 800x360 true; touch 360x800, 500x500 and desktop 800x360 false. 2. Add isLandscape(width, height, touch). 3. Return true only for touch devices whose width exceeds their height.
Check:  npm run test:one -- "viewport: wider than tall is landscape"
Expect: 1 pass, 0 fail
If stuck: A desktop window is wide too, so the touch flag matters.

### P012.17  Add the turn-your-phone words   [SOL] [T1]
Goal:   The turn message exists in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, test/app/strings.test.ts, design/data.json
Do:     1. Write the test "strings: screen.turn has three languages" expecting the three texts below. 2. Add the key screen.turn: "Phone seedha karo", "फ़ोन सीधा करो" and "Turn your phone upright". 3. Change no other row of the table. 4. Run npm run typecheck as well.
Check:  npm run test:one -- "strings: screen.turn"
Expect: 1 pass, 0 fail
If stuck: Each row needs all three texts in the order Hinglish, Hindi, English.

### P012.18  Draw the turn-your-phone card   [SOL] [T1]
Goal:   A card drawn by code can tell the player to turn the phone.
Read:   src/render/draw.ts, src/app/viewport.ts
Change: src/app/turnCard.ts, test/app/turnCard.test.ts
Do:     1. Write the test "turnCard: paints the label" with a fake ctx that records fillText. 2. Add drawTurnCard(ctx, label) that fills the picture with the void colour. 3. Draw a simple phone shape from boxes, with the label centred and large under it. 4. Run npm run typecheck as well.
Check:  npm run test:one -- "turnCard: paints"
Expect: 1 pass, 0 fail
If stuck: No image files are allowed, so draw the phone with box calls.

### P012.19  Show the card and pause in landscape   [SOL] [T5]
Goal:   A sideways phone shows the card and the battle waits.
Read:   src/web/main.ts, src/app/turnCard.ts, src/app/viewport.ts
Change: src/web/main.ts
Do:     1. In layout(), set a landscape flag from isLandscape with matchMedia pointer coarse. 2. While it is set, pause the loop and draw only the turn card. 3. Resume when the phone is upright again.
Check:  LOOK: open out/sher-choti.html with phone emulation, rotate mid-mission, wait, rotate back; card shown, clock unchanged.
Expect: The turn card appears and the battle waited.
If stuck: Resume must not undo a pause caused by the page being hidden.

### P012.20  Keep text sharp on dense screens   [SOL] [T5]
Goal:   Words and lines look crisp at device pixel ratio 2 and 3.
Read:   src/render/draw.ts, src/web/main.ts
Change: src/web/main.ts, src/render/draw.ts, src/render/primitives.ts
Do:     1. Confirm every frame draws with the backing transform and no extra canvas scaling. 2. Set imageSmoothingQuality to high after each layout. 3. Round text positions in text() in draw.ts to whole game units.
Check:  LOOK: open out/sher-choti.html at pixel ratio 2, then 3; the small fiction line on the title is sharp.
Expect: the small fiction line on the title is sharp, not fuzzy
If stuck: Do not change the logical font sizes to fix blur; fix the backing size.

### P012.21  Report a lost drawing surface   [ASTRA] [T1]
Goal:   The game learns when the phone takes its drawing surface away and gives it back.
Read:   src/platform/page.ts, test/app/page.test.ts
Change: src/platform/page.ts, test/app/page.test.ts
Do:     1. Write the test "page: context lost and restored are reported": both callbacks run in order, and the 2D contextlost event remains uncanceled. 2. Add watchContext(canvas, onLost, onRestored). 3. Leave the default 2D restoration behavior enabled.
Check:  npm run test:one -- "page: context lost and restored are reported"
Expect: 1 pass, 0 fail
If stuck: The 2D contextlost event allows automatic restoration by default. The separate WebGL layer uses its own webglcontextlost handler.

### P012.22  Recover after the surface returns   [ASTRA] [T5]
Goal:   After the surface returns the same battle continues and is drawn correctly.
Read:   src/web/main.ts, src/platform/page.ts
Change: src/web/main.ts
Do:     1. On lost, pause the loop and skip drawing. 2. On restored, run layout() again and resume. 3. Keep the World untouched in both callbacks. 4. Run npm run typecheck.
Check:  LOOK: in mission 1, dispatch Event contextlost on the canvas from the console, then contextrestored.
Expect: The clock stops after lost, then runs again with a correct picture.
If stuck: A restored context has lost its transform and settings.

### P012.23  Match the bar colour to the void   [SOL] [T5]
Goal:   The bars and the empty map area are one colour, so no frame shows.
Read:   src/render/draw.ts, tools/build.ts, src/web/main.ts
Change: src/web/main.ts, tools/build.ts
Do:     1. Fill the whole backing canvas with PAL.voidBlue before each picture. 2. Clip the game drawing to the 720 x 1280 rectangle. 3. Use the same colour for the page background in build.ts.
Check:  LOOK: open out/sher-choti.html in a wide window during mission 1 and see bars the same colour as the map void
Expect: bars and map void are the same blue
If stuck: Fill before applying the game transform, or the bars stay black.

### P012.24  Check all five sizes by eye   [SOL] [T5]
Goal:   The picture fills each tested size without stretching and buttons answer.
Read:   src/web/main.ts, src/app/viewport.ts
Change: src/web/main.ts
Do:     1. Open the game at 360x640, 360x800, 412x915, 768x1024 and 320x568. 2. On each, tap one button and confirm it answers. 3. Fix only layout faults found, in main.ts.
Check:  LOOK: open out/sher-choti.html at the five listed sizes; each shows the whole title and one button answers.
Expect: Five unstretched title screens, each with a working button.
If stuck: Reload after changing the emulated size so the ratio is read again.

### P012.25  Phase gate: check the success list   [SOL] [T2]
Goal:   Every success line of phase 12 is met by named code or a named test, and the phase is marked Converged.
Read:   specs/P012/spec.md, specs/P012/tasks.md, docs/TESTING.md
Change: specs/P012/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new lines at the end of the phase's tasks.md. 3. When nothing is missing, mark the phase Converged with the date. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If a success line has no code or test behind it, add a new line instead of ticking it.

## Phase evidence

- Chromium rendered the full WebGL title at 320 × 568, 360 × 640, 360 × 800, 412 × 915 and 768 × 1024. At each size Play opened the first story page and Back returned to the title. The two layers shared the same aspect ratio and aligned to within one pixel.
- A custom 100 px top and 21 px left inset kept the game inside the safe area. Pixel ratios 2 and 3 both used the capped 720 × 1280 backing at 360 × 640. The 3× image shows some softening when magnified.
- The 800 × 360 touch test showed the turn prompt. Ten seconds of simulated time passed without advancing the mission. Rotation preserved manual pauses and respected a separate blur. At 1070 × 600 on desktop both bars and the background matched RGB 51, 71, 91.
- Chromium emulated an 810 ms press, a drag and a two-point pinch. Scroll stayed zero, scale stayed one and selection was empty. The context menu, gesture and double-click events were canceled.
- Synthetic UI canvas loss, context reset, resize and restoration held the mission clock and restored the transform and smoothing. Real device resource exhaustion has not been tested.
- Four card repairs in `docs/REPAIRS.md` account for the WebGL surface, the exported translation table, the factored text helper and Canvas 2D automatic restoration.
