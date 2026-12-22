Converged 2026-12-22

# P014 The screen system: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P014.01 [SOL] [T0] Describe screens and elements as types
- [x] P014.02 [SOL] [T1] Reject unknown kinds and missing fields
- [x] P014.03 [SOL] [T1] Reject boxes outside the picture
- [x] P014.04 [SOL] [T1] Load the real screen list
- [x] P014.05 [SOL] [T1] Draw panels and text
- [x] P014.06 [SOL] [T1] Draw a button
- [x] P014.07 [SOL] [T1] Draw a bar
- [x] P014.08 [SOL] [T1] Draw a icon
- [x] P014.09 [SOL] [T1] Draw a list
- [x] P014.10 [SOL] [T1] Shrink long text to fit
- [x] P014.11 [SOL] [T1] Wrap text that still does not fit
- [x] P014.12 [SOL] [T1] Use fitted text in every element
- [x] P014.13 [SOL] [T1] Find which element was touched
- [x] P014.14 [SOL] [T1] Time the press animation
- [x] P014.15 [SOL] [T1] Show the pressed button
- [x] P014.16 [SOL] [T1] Order focus and pick the back button
- [x] P014.17 [SOL] [T1] Push screens onto a stack
- [x] P014.18 [SOL] [T1] Pop and replace screens
- [x] P014.19 [SOL] [T1] Fade between screens in 120 ms
- [x] P014.20 [SOL] [T1] Give each screen a controller
- [x] P014.21 [SOL] [T1] Route taps and ignore them mid-fade
- [x] P014.26 [ASTRA] [T1] Fit labels inside shallow boxes
- [x] P014.22 [SOL] [T5] Preview any screen in dev
- [x] P014.23 [SOL] [T1] Send the back key to the screen
- [x] P014.24 [SOL] [T5] Number elements like the book wireframes
- [x] P014.25 [SOL] [T2] Phase gate: check the success list

### P014.01  Describe screens and elements as types   [SOL] [T0]
Goal:   Every screen element has a type the compiler can check case by case.
Read:   design/screens.json
Change: src/app/screens.ts
Do:     1. Add type Box with x, y, w, h. 2. Add type Element as a union on kind: panel, button, text, bar, icon, list, each with content. 3. Add type ScreenDef with id, title, how and elements. 4. Add types only; write no functions and draw nothing in this pocket.
Check:  npm run typecheck
Expect: exit code 0
If stuck: The file holds an array of screens, not an object keyed by id.

### P014.02  Reject unknown kinds and missing fields   [SOL] [T1]
Goal:   A broken screen list fails loudly with the exact place.
Read:   src/app/screens.ts
Change: src/app/screens.ts, test/app/screens.test.ts
Do:     1. Write the test "screens: loader rejects an unknown kind": kind "slider" and a missing id each give an error naming screen and element. 2. Add loadScreens(data: unknown) returning ok with screens, or an error message. 3. Check ids, kinds and that content is text.
Check:  npm run test:one -- "screens: loader rejects an unknown kind"
Expect: 1 pass, 0 fail
If stuck: Narrow unknown values step by step; a cast hides the fault.

### P014.03  Reject boxes outside the picture   [SOL] [T1]
Goal:   No element can be placed where the player cannot see it.
Read:   src/app/screens.ts, test/app/screens.test.ts
Change: src/app/screens.ts, test/app/screens.test.ts
Do:     1. Write the test "screens: loader rejects a box off screen": x 700 with w 100, zero height and a repeated id each fail. 2. Check each box is positive and lies within 720 by 1280. 3. Reject two screens with the same id.
Check:  npm run test:one -- "screens: loader rejects a box off screen"
Expect: 1 pass, 0 fail
If stuck: An edge touching 720 or 1280 is still inside.

### P014.04  Load the real screen list   [SOL] [T1]
Goal:   The shipped screen list is validated by a test and ready to use.
Read:   src/app/screens.ts, test/app/screens.test.ts, design/screens.json
Change: src/app/screens.ts, test/app/screens.test.ts, tsconfig.json
Do:     1. Write the test "screens: the shipped list loads": all 22 screens load and title, hud and settings exist. 2. Import design/screens.json with { type: "json" } and export SCREENS. 3. Set resolveJsonModule in tsconfig.json only if typecheck asks for it.
Check:  npm run test:one -- "screens: the shipped list loads"
Expect: 1 pass, 0 fail
If stuck: Node needs the with type json clause on the import.

### P014.05  Draw panels and text   [SOL] [T1]
Goal:   A screen with panels and words is drawn from data alone.
Read:   src/app/screens.ts, src/render/draw.ts
Change: src/app/drawScreen.ts, test/app/drawScreen.test.ts
Do:     1. Write the test "drawScreen: draws panel and text": a two element screen records one box call and one text call. 2. Add drawScreen(ctx, screen, label) where label turns content into the shown words. 3. Handle panel and text with box and text; leave other kinds as empty cases.
Check:  npm run test:one -- "drawScreen: draws panel and text"
Expect: 1 pass, 0 fail
If stuck: Text is centred in its box, so pass the middle point.

### P014.06  Draw a button   [SOL] [T1]
Goal:   A button element from the list appears on the canvas in its box.
Read:   src/app/drawScreen.ts, test/app/drawScreen.test.ts, src/render/draw.ts
Change: src/app/drawScreen.ts, test/app/drawScreen.test.ts
Do:     1. Write the test "drawScreen: draws a button": a button records a box then its label at the centre. 2. Add the button case to drawScreen. 3. Draw a filled rounded box with an ink edge and the centred bold label. 4. Use the fake context that records calls; compare calls, not pixels.
Check:  npm run test:one -- "drawScreen: draws a button"
Expect: 1 pass, 0 fail
If stuck: Draw the label after the box, or it is hidden.

### P014.07  Draw a bar   [SOL] [T1]
Goal:   A bar element from the list appears on the canvas in its box.
Read:   src/app/drawScreen.ts, test/app/drawScreen.test.ts, src/render/draw.ts
Change: src/app/drawScreen.ts, test/app/drawScreen.test.ts
Do:     1. Write the test "drawScreen: draws a bar": a value of 0.5 fills half the width. 2. Add the bar case to drawScreen. 3. Accept a values lookup giving a fraction and a caption per content; clamp the fraction. 4. Use the fake context that records calls; compare calls, not pixels.
Check:  npm run test:one -- "drawScreen: draws a bar"
Expect: 1 pass, 0 fail
If stuck: A value above 1 must not spill past the box.

### P014.08  Draw a icon   [SOL] [T1]
Goal:   An icon element calls its painter, or shows a framed box when none exists.
Read:   src/app/drawScreen.ts, test/app/drawScreen.test.ts, src/render/draw.ts
Change: src/app/drawScreen.ts, test/app/drawScreen.test.ts
Do:     1. Write the test "drawScreen: draws a icon": a registered painter is called, and a missing one gives a framed box. 2. Add the icon case to drawScreen. 3. Accept a table of painters keyed by content; draw an empty framed box when none exists. 4. Use the fake context that records calls; compare calls, not pixels.
Check:  npm run test:one -- "drawScreen: draws a icon"
Expect: 1 pass, 0 fail
If stuck: Icons are drawn by code, never loaded from files.

### P014.09  Draw a list   [SOL] [T1]
Goal:   A list element from the list appears on the canvas in its box.
Read:   src/app/drawScreen.ts, test/app/drawScreen.test.ts, src/render/draw.ts
Change: src/app/drawScreen.ts, test/app/drawScreen.test.ts
Do:     1. Write the test "drawScreen: draws a list": a list of three rows draws three tiles inside its box. 2. Add the list case to drawScreen. 3. Accept rows per content with column count, and lay tiles in a grid with 20 spacing. 4. Use the fake context that records calls; compare calls, not pixels.
Check:  npm run test:one -- "drawScreen: draws a list"
Expect: 1 pass, 0 fail
If stuck: Rows that do not fit must be skipped, not drawn outside the box.

### P014.10  Shrink long text to fit   [SOL] [T1]
Goal:   Text that is a little too long shrinks and returns one line.
Read:   src/render/draw.ts
Change: src/app/fitText.ts, test/app/fitText.test.ts
Do:     1. Write the test "fitText: shrinks down to 80 percent": a slightly long word gets one line, a smaller size, never below 80 percent. 2. Add fitText(measure, text, width, size) returning size and lines. 3. Lower the size one unit at a time until it fits or reaches 80 percent.
Check:  npm run test:one -- "fitText: shrinks down to 80 percent"
Expect: 1 pass, 0 fail
If stuck: Pass the measuring function in, so the test needs no canvas.

### P014.11  Wrap text that still does not fit   [SOL] [T1]
Goal:   Long sentences wrap into lines that stay inside the box width.
Read:   src/app/fitText.ts, test/app/fitText.test.ts
Change: src/app/fitText.ts, test/app/fitText.test.ts
Do:     1. Write the test "fitText: wraps after shrinking": a long sentence returns two or more lines each within the width. 2. Below 80 percent, split on spaces into lines at the 80 percent size. 3. Break a single over-long word by characters.
Check:  npm run test:one -- "fitText: wraps after shrinking"
Expect: 1 pass, 0 fail
If stuck: Use Array.from for character breaks so Hindi signs are not cut badly.

### P014.12  Use fitted text in every element   [SOL] [T1]
Goal:   Long button, text and list labels do not spill sideways out of their boxes.
Read:   src/app/drawScreen.ts, src/app/fitText.ts, test/app/drawScreen.test.ts
Change: src/app/drawScreen.ts, test/app/drawScreen.test.ts
Do:     1. Write the test "drawScreen: long labels stay inside": a long button, text and list row each record lines within their box. 2. Route button, text and list labels through fitText with ctx.measureText. 3. Centre the block of lines vertically in the box. 4. Keep the lines in top to bottom order, spaced at 1.3 times the text size.
Check:  npm run test:one -- "drawScreen: long labels stay inside"
Expect: 1 pass, 0 fail
If stuck: Set ctx.font to the trial size before measuring.

### P014.13  Find which element was touched   [SOL] [T1]
Goal:   A touch on a button names it and a touch elsewhere does nothing.
Read:   src/app/screens.ts, test/app/screens.test.ts
Change: src/app/screens.ts, test/app/screens.test.ts
Do:     1. Write the test "screens: a touch inside a button returns its id": inside hits, the later of two overlapping wins, outside and text give null. 2. Add hitTest(screen, x, y) returning the content of the topmost button or list. 3. Treat other kinds as not touchable and return null.
Check:  npm run test:one -- "screens: a touch inside a button returns its id"
Expect: 1 pass, 0 fail
If stuck: Check elements from last to first so the top one wins.

### P014.14  Time the press animation   [SOL] [T1]
Goal:   A simple formula gives a short press-and-release dip.
Read:   src/app/screens.ts, test/app/screens.test.ts
Change: src/app/screens.ts, test/app/screens.test.ts
Do:     1. Write the test "screens: press dips and recovers": scale is 1 at 0 ms, below 1 at 60 ms and 1 at 120 ms. 2. Add pressScale(elapsedMs) returning a value from 0.95 to 1. 3. Return 1 for any time past 120 ms. 4. Do not use timers; the caller passes in the elapsed time.
Check:  npm run test:one -- "screens: press dips and recovers"
Expect: 1 pass, 0 fail
If stuck: A negative elapsed time must also return 1.

### P014.15  Show the pressed button   [SOL] [T1]
Goal:   The touched button visibly dips while others stay still.
Read:   src/app/drawScreen.ts, src/app/screens.ts, test/app/drawScreen.test.ts
Change: src/app/drawScreen.ts, test/app/drawScreen.test.ts
Do:     1. Write the test "drawScreen: pressed button is scaled": the pressed box shrinks around the same centre and a second button is unchanged. 2. Give drawScreen an optional pressed pair of content and elapsed time. 3. Shrink only that box around its centre using pressScale.
Check:  npm run test:one -- "drawScreen: pressed button is scaled"
Expect: 1 pass, 0 fail
If stuck: Scale around the centre, or the button slides to a corner.

### P014.16  Order focus and pick the back button   [SOL] [T1]
Goal:   The back key has a clear target on every screen.
Read:   src/app/screens.ts, test/app/screens.test.ts
Change: src/app/screens.ts, test/app/screens.test.ts
Do:     1. Write the test "screens: back picks the back button": menu.back is returned, a screen without it gives null, focus runs top to bottom. 2. Add focusOrder(screen) listing touchable contents sorted by y then x. 3. Add backTarget(screen) returning menu.back, else null. 4. Leave text, panel, bar and icon elements out of the focus order.
Check:  npm run test:one -- "screens: back picks the back button"
Expect: 1 pass, 0 fail
If stuck: Not every screen has a back button, so null is normal.

### P014.17  Push screens onto a stack   [SOL] [T1]
Goal:   Screens opened on top of others are remembered in order.
Read:   src/app/screens.ts
Change: src/app/stack.ts, test/app/stack.test.ts
Do:     1. Write the test "stack: push puts a screen on top": push shop onto home, then push shop again without adding it twice. 2. Add type Stack as a non-empty list of screen ids. 3. Add push(stack, id) and top(stack) as pure functions.
Check:  npm run test:one -- "stack: push puts a screen on top"
Expect: 1 pass, 0 fail
If stuck: Pushing the screen already on top must not add it twice.

### P014.18  Pop and replace screens   [SOL] [T1]
Goal:   Going back never leaves the player with no screen.
Read:   src/app/stack.ts, test/app/stack.test.ts
Change: src/app/stack.ts, test/app/stack.test.ts
Do:     1. Write the test "stack: pop never empties": pop on one screen keeps it and replace swaps only the top. 2. Add pop(stack) and replace(stack, id). 3. Keep every function returning a new list. 4. Replacing on a one-screen stack must still leave exactly one screen.
Check:  npm run test:one -- "stack: pop never empties"
Expect: 1 pass, 0 fail
If stuck: Android back on the first screen is handled later by the app shell.

### P014.19  Fade between screens in 120 ms   [SOL] [T1]
Goal:   A pure function gives how far a screen change has faded in: 0 at the start, 0.5 at 60 ms and 1 from 120 ms on.
Read:   src/app/stack.ts, test/app/stack.test.ts
Change: src/app/stack.ts, test/app/stack.test.ts
Do:     1. Write the test "stack: fade finishes at 120 ms": alpha is 0 at 0, 0.5 at 60 and 1 at 120 and later. 2. Add fadeAlpha(elapsedMs) clamped from 0 to 1. 3. Export FADE_MS = 120. 4. Do not start any timer or animation frame inside this function.
Check:  npm run test:one -- "stack: fade finishes at 120 ms"
Expect: 1 pass, 0 fail
If stuck: Touches during the fade must be ignored by the router.

### P014.20  Give each screen a controller   [SOL] [T1]
Goal:   Each screen decides what its buttons do through one small interface.
Read:   src/app/screens.ts, src/app/stack.ts
Change: src/app/router.ts, test/app/router.test.ts
Do:     1. Write the test "router: tap calls enter, leave, action": fakes record leave on the old and enter on the new; stay calls neither. 2. Add type Controller with enter(), leave() and action(content) returning a command. 3. Make the command a union: stay, push, pop, replace. 4. Add dispatch(state, content) applying it and calling enter and leave.
Check:  npm run test:one -- "router: tap calls enter, leave, action"
Expect: 1 pass, 0 fail
If stuck: Call leave before enter, and neither on stay.

### P014.21  Route taps and ignore them mid-fade   [SOL] [T1]
Goal:   One routine operates any screen and double taps cannot skip screens.
Read:   src/app/router.ts, test/app/router.test.ts, src/app/screens.ts
Change: src/app/router.ts, test/app/router.test.ts
Do:     1. Write the test "router: taps during a fade are ignored": a tap at 50 ms does nothing and at 150 ms runs the action. 2. Add tap(state, x, y, nowMs) using hitTest and dispatch. 3. Record the change time and reject taps younger than FADE_MS.
Check:  npm run test:one -- "router: taps during a fade are ignored"
Expect: 1 pass, 0 fail
If stuck: Pass the time in; the router must not read a clock.

### P014.22  Preview any screen in dev   [SOL] [T5]
Goal:   Any listed screen can be opened by name in the browser, its buttons dip when pressed, and it fades in over 120 ms.
Read:   src/web/main.ts, src/app/router.ts, src/app/stack.ts
Change: src/web/main.ts
Do:     1. With ?dev=1&screen=shop, draw that screen from SCREENS with content text as labels. 2. Send pointer downs to the preview router, with stay for every action. 3. Pass the pressed content and elapsed time to drawScreen, so the touched button dips. 4. Set the canvas globalAlpha to fadeAlpha(ms since the screen opened) before drawing it, and back to 1 after. 5. Leave the prototype unchanged otherwise.
Check:  LOOK: after npm run build open out/sher-choti.html?dev=1&screen=home, then screen=shop; each layout fades in, shows fully, and a pressed button dips.
Expect: Both layouts fade in and appear; pressed buttons dip.
If stuck: Unknown screen names should fall back to the normal game.

### P014.23  Send the back key to the screen   [SOL] [T1]
Goal:   Escape and GoBack key events each call one back handler.
Read:   src/platform/page.ts, test/app/page.test.ts
Change: src/platform/page.ts, test/app/page.test.ts
Do:     1. Write the test "page: escape and back call onBack": a fake window key "Escape" and "GoBack" call the handler once each. 2. Add watchBack(win, onBack). 3. Do not wire it into the app here; the settings and pause phases do that.
Check:  npm run test:one -- "page: escape and back call onBack"
Expect: 1 pass, 0 fail
If stuck: watchPage already has an onBack argument meaning the page returned; watchBack is a separate function.

### P014.24  Number elements like the book wireframes   [SOL] [T5]
Goal:   The builder and owner can name any element by its number.
Read:   src/app/drawScreen.ts, src/web/main.ts
Change: src/app/drawScreen.ts, src/web/main.ts
Do:     1. Add drawNumbers(ctx, screen) with a small numbered circle at each box top-left, starting at 1. 2. Toggle it with the key n in the dev preview. 3. Number in list order. 4. Draw the numbers last so no element covers them.
Check:  LOOK: after npm run build open out/sher-choti.html?dev=1&screen=title and press n; circles numbered 1 to 5 appear.
Expect: numbered circles on all five title elements
If stuck: Keep circles inside the picture for boxes at the edge.

### P014.25  Phase gate: check the success list   [SOL] [T2]
Goal:   Every success line of phase 14 is met by named code or a named test, and the phase is marked Converged.
Read:   specs/P014/spec.md, specs/P014/tasks.md
Change: specs/P014/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new lines at the end of the phase's tasks.md. 3. When nothing is missing, mark the phase Converged with the date. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If a success line has no code or test behind it, add a new line instead of ticking it.

### P014.26  Fit labels inside shallow boxes   [ASTRA] [T1]
Goal:   Every shipped label fits its vertical space, including the 22-unit HUD strip and short list previews.
Read:   src/app/drawScreen.ts, src/app/screens.ts, test/app/drawScreen.test.ts
Change: src/app/drawScreen.ts, test/app/drawScreen.test.ts
Do:     Check the height of the rendered lines as well as width. Provide a fitted fallback caption in the screen inspector for lists and decorative elements without content.
Check:  npm run test:one -- "drawScreen:"
Expect: Every inspected box holds its own caption and previous draw checks pass.
If stuck: Choose the nominal size from the line height before measuring the width.

## Phase evidence
- loadScreens validates the design definitions with indexed errors. The Chromium developer preview rendered all 22 definitions directly and numbered every element in file order, including 1 through 5 on the title.
- hitTest covers button and list hits, edges, overlap order and misses. Press feedback in the home preview shrank the selected button to 95% and restored it on release.
- The stack tests keep a root through back navigation and the keyboard input test covers Escape and GoBack.
- drawScreen and fitText check fitted line widths, shrinking to 80%, and grapheme wrapping. P014.26 covers vertical limits for shallow label areas and list captions.
- The transition tests and the home to shop preview cover the 120 ms fade, intermediate opacity, and early press rejection. Unknown or disabled preview routes keep the live game. The inspector uses temporary content pending P015.
