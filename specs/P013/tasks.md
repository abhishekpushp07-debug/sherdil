Converged 2026-12-22

# P013 The touch stick: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P013.01 [SOL] [T1] Start the stick where the thumb lands
- [x] P013.02 [SOL] [T1] Give full speed at 60 units
- [x] P013.03 [SOL] [T1] Limit the vector to length one
- [x] P013.04 [SOL] [T1] Ignore tiny movements
- [x] P013.05 [SOL] [T1] Drag the centre along past 90
- [x] P013.06 [SOL] [T1] Ignore a second finger
- [x] P013.07 [SOL] [T1] Release when the thumb lifts
- [x] P013.08 [SOL] [T1] Release on a cancelled touch
- [x] P013.09 [SOL] [T1] Release everything when focus is lost
- [x] P013.10 [SOL] [T1] Accept a fresh touch after release
- [x] P013.11 [SOL] [T1] Treat both hands the same
- [x] P013.12 [SOL] [T1] Replay a whole synthetic gesture
- [x] P013.13 [SOL] [T1] Deliver pointer events in game units
- [x] P013.14 [SOL] [T1] Keep HUD buttons out of the stick
- [x] P013.15 [SOL] [T1] Disable the stick under cards and pause
- [x] P013.16 [SOL] [T5] Steer the prototype with the new stick
- [x] P013.17 [SOL] [T5] Wire blur and card release
- [x] P013.18 [SOL] [T1] Map keyboard keys to movement
- [x] P013.19 [SOL] [T1] Cancel opposite keys
- [x] P013.20 [SOL] [T1] Map a gamepad to movement
- [x] P013.21 [SOL] [T1] Read the gamepad in dev
- [x] P013.22 [SOL] [T1] Choose one input source each tick
- [x] P013.23 [SOL] [T5] Wire keys and gamepad in dev
- [x] P013.24 [SOL] [T5] Draw the stick half see-through
- [x] P013.25 [SOL] [T2] Phase gate: check the success list

### P013.01  Start the stick where the thumb lands   [SOL] [T1]
Goal:   The first touch becomes the centre of the stick, anywhere on the screen.
Read:   src/core/types.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: origin is the first touch": down at 200, 900 gives origin and point there. 2. Add type Stick as off, or on with id, ox, oy, x, y. 3. Add stickDown(stick, id, x, y) as a pure function.
Check:  npm run test:one -- "stick: origin is the first touch"
Expect: 1 pass, 0 fail
If stuck: Positions are in 720 x 1280 game units, not screen pixels.

### P013.02  Give full speed at 60 units   [SOL] [T1]
Goal:   Sixty units of thumb travel means full speed.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: 60 px is full deflection": moving 60 right gives x 1 and 30 gives 0.5. 2. Add stickMove(stick, id, x, y). 3. Add stickVector(stick) returning mx and my as distance over 60. 4. Keep the full distance in one exported constant named FULL.
Check:  npm run test:one -- "stick: 60 px is full deflection"
Expect: 1 pass, 0 fail
If stuck: An off stick must return zero for both values.

### P013.03  Limit the vector to length one   [SOL] [T1]
Goal:   Diagonal movement is never faster than straight movement.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: vector never exceeds 1": a diagonal drag of 80, 80 gives length 1. 2. Scale both parts by the same factor when the length is above 1. 3. Keep the direction unchanged. 4. Use the same function for every later input check.
Check:  npm run test:one -- "stick: vector never exceeds 1"
Expect: 1 pass, 0 fail
If stuck: Clamping each axis alone gives a length of 1.41.

### P013.04  Ignore tiny movements   [SOL] [T1]
Goal:   A resting thumb does not make the soldier creep.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: 8 px dead zone": a drag of 7 gives zero and 9 gives a non-zero value. 2. Export DEAD = 8 and return zero below it. 3. Measure the straight-line distance, not each axis separately. 4. Past the edge of the dead zone, keep the plain distance over 60.
Check:  npm run test:one -- "stick: 8 px dead zone"
Expect: 1 pass, 0 fail
If stuck: A square dead zone feels sticky along the diagonals.

### P013.05  Drag the centre along past 90   [SOL] [T1]
Goal:   Reversing direction responds quickly even after a long drag.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: re-centres past 90 px": a drag to 150 right moves the origin 60 right. 2. Export LEASH = 90. 3. In stickMove, when distance exceeds it, pull the origin so the distance is exactly 90.
Check:  npm run test:one -- "stick: re-centres past 90 px"
Expect: 1 pass, 0 fail
If stuck: Move the origin along the drag line, not straight to the thumb.

### P013.06  Ignore a second finger   [SOL] [T1]
Goal:   A stray second touch never jerks the soldier.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: second finger is ignored": a second down and move with another id changes nothing. 2. Return the stick unchanged when stickDown arrives while on. 3. Return it unchanged when stickMove carries a different id. 4. Test both the ignored down and the ignored move.
Check:  npm run test:one -- "stick: second finger is ignored"
Expect: 1 pass, 0 fail
If stuck: Compare the pointer id, not the position.

### P013.07  Release when the thumb lifts   [SOL] [T1]
Goal:   Lifting the steering thumb stops the soldier at once.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: lifting releases": up with the same id turns it off and another id does not. 2. Add stickUp(stick, id). 3. Return off only when the id matches. 4. Return the same off value used at the start. 5. Check the off value with a deep equality assertion.
Check:  npm run test:one -- "stick: lifting releases"
Expect: 1 pass, 0 fail
If stuck: Lifting the ignored second finger must not release the stick.

### P013.08  Release on a cancelled touch   [SOL] [T1]
Goal:   A touch taken away by the phone never leaves the soldier running.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: cancel releases": down, move, cancel with the same id leaves it off with zero vector. 2. Add a pointer event type: down, move, up, cancel, each with id, x, y. 3. Add stickEvent(stick, event) with one case per kind; cancel acts like up.
Check:  npm run test:one -- "stick: cancel releases"
Expect: 1 pass, 0 fail
If stuck: The compiler must force a case for every event kind.

### P013.09  Release everything when focus is lost   [SOL] [T1]
Goal:   Leaving the app cannot leave a stuck direction behind.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: blur releases any finger": releaseAll on an on stick returns off. 2. Add releaseAll() returning the off stick. 3. Then a move with the old id must stay off; assert that in the test.
Check:  npm run test:one -- "stick: blur releases any finger"
Expect: 1 pass, 0 fail
If stuck: A late move after blur must not switch the stick back on.

### P013.10  Accept a fresh touch after release   [SOL] [T1]
Goal:   After any release the next thumb starts a clean stick.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: a new touch works after release": down, up, then a new id elsewhere turns it on. 2. Make sure the off stick keeps nothing from the previous touch. 3. Assert the new origin and a zero vector.
Check:  npm run test:one -- "stick: a new touch works after release"
Expect: 1 pass, 0 fail
If stuck: Reusing the old origin makes the soldier lurch on the next touch.

### P013.11  Treat both hands the same   [SOL] [T1]
Goal:   Left-handed and right-handed players get identical control.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: left and right sides behave alike": mirrored drags starting at x 100 and x 620 give mirrored vectors. 2. Check the mirrored pair and a matching vertical pair. 3. Remove any rule that depends on which half was touched, if one exists.
Check:  npm run test:one -- "stick: left and right sides behave alike"
Expect: 1 pass, 0 fail
If stuck: Only the sign of mx should differ between the mirrored drags.

### P013.12  Replay a whole synthetic gesture   [SOL] [T1]
Goal:   A realistic sequence of pointer events behaves as each rule promises.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: synthetic gesture ends clean": down, three moves, second finger, up produces the expected vectors and ends off. 2. Write the events as a plain list and fold them with stickEvent. 3. Assert the vector after each step.
Check:  npm run test:one -- "stick: synthetic gesture ends clean"
Expect: 1 pass, 0 fail
If stuck: Re-centring changes the origin, so later vectors are relative to the new one.

### P013.13  Deliver pointer events in game units   [SOL] [T1]
Goal:   One platform function turns browser touches into the stick event type.
Read:   src/platform/page.ts, test/app/page.test.ts, src/app/viewport.ts
Change: src/platform/page.ts, test/app/page.test.ts
Do:     1. Write the test "page: pointers arrive as stick events": a fake canvas fires the four pointer events and they arrive converted. 2. Add watchPointers(canvas, toGame, onEvent). 3. Map pointerdown, pointermove, pointerup and pointercancel to the four kinds. 4. Call setPointerCapture on down when the canvas has it.
Check:  npm run test:one -- "page: pointers arrive as stick events"
Expect: 1 pass, 0 fail
If stuck: Without capture, a finger leaving the canvas never sends up.

### P013.14  Keep HUD buttons out of the stick   [SOL] [T1]
Goal:   Tapping pause never starts the soldier moving.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: a tap on a HUD button does nothing": down at 670, 130 stays off. 2. Add stickDownUnless(stick, event, blocked), where blocked lists rectangles. 3. Pass the pause button box 640, 100, 60, 60 in the test.
Check:  npm run test:one -- "stick: a tap on a HUD button does nothing"
Expect: 1 pass, 0 fail
If stuck: Block by where the touch starts; a drag passing over a button is fine.

### P013.15  Disable the stick under cards and pause   [SOL] [T1]
Goal:   The soldier cannot be steered while the world is frozen.
Read:   src/app/stick.ts, test/app/stick.test.ts
Change: src/app/stick.ts, test/app/stick.test.ts
Do:     1. Write the test "stick: off while cards or pause are up": gateStick gives off for choosing or paused, else unchanged. 2. Add stickAllowed(status, paused) using Status from core types. 3. Add gateStick(stick, status, paused) that releases a disallowed stick.
Check:  npm run test:one -- "stick: off while cards or pause are up"
Expect: 1 pass, 0 fail
If stuck: After the cards close, require a fresh touch before moving.

### P013.16  Steer the prototype with the new stick   [SOL] [T5]
Goal:   The prototype is steered by stick.ts alone.
Read:   src/web/main.ts, src/app/stick.ts, src/platform/page.ts
Change: src/web/main.ts
Do:     1. Replace the old stick object and pointer listeners with Stick and watchPointers. 2. Run button hit tests before stick events on a down. 3. Take mx and my from stickVector in playTick, and draw the boxes from the new Stick. 4. Until P013.23, make syncKeys set a Stick at origin 0,0 pointing 60 units.
Check:  LOOK: open out/sher-choti.html after npm run build, drag in mission 1 and see the soldier follow
Expect: the soldier follows a mouse drag and stops on release
If stuck: A press that hit a button must not also reach the stick.

### P013.17  Wire blur and card release   [SOL] [T5]
Goal:   Card screens and tab switches leave the stick released.
Read:   src/web/main.ts, src/app/stick.ts, src/platform/page.ts
Change: src/web/main.ts
Do:     1. In the away callback of watchPage, call releaseAll. 2. Each frame, pass the stick through gateStick. 3. Draw nothing for a released stick. 4. Change nothing about how cards or pause look.
Check:  LOOK: open out/sher-choti.html; drag into a card screen and pick, then drag, switch tabs and return.
Expect: Both times the soldier stands still until a new touch.
If stuck: The browser often sends no pointerup when a tab loses focus.

### P013.18  Map keyboard keys to movement   [SOL] [T1]
Goal:   A desktop developer can move the soldier with keys.
Read:   src/web/main.ts
Change: src/app/keys.ts, test/app/keys.test.ts
Do:     1. Write the test "keys: arrows and WASD give a vector": right gives 1,0, capital D too, up with right has length 1. 2. Add keyVector(held: ReadonlySet<string>) for arrows and W, A, S, D. 3. Normalise diagonals and accept capital letters. 4. Do not add any DOM listener in this file.
Check:  npm run test:one -- "keys: arrows and WASD give a vector"
Expect: 1 pass, 0 fail
If stuck: Keys held with Shift report capital letters.

### P013.19  Cancel opposite keys   [SOL] [T1]
Goal:   Conflicting keys stop the soldier and nothing stays held after a blur.
Read:   src/app/keys.ts, test/app/keys.test.ts
Change: src/app/keys.ts, test/app/keys.test.ts
Do:     1. Write the test "keys: opposite keys cancel": left with right gives 0, releasing left gives 1, clearKeys is empty. 2. Make opposite keys sum to zero. 3. Add clearKeys() returning an empty set for use on blur. 4. Keep the input set unchanged; return new sets only.
Check:  npm run test:one -- "keys: opposite keys cancel"
Expect: 1 pass, 0 fail
If stuck: A keyup lost to a tab switch is the usual stuck-key cause.

### P013.20  Map a gamepad to movement   [SOL] [T1]
Goal:   A gamepad stick maps to the same kind of vector as the thumb.
Read:   src/app/keys.ts, test/app/keys.test.ts
Change: src/app/keys.ts, test/app/keys.test.ts
Do:     1. Write the test "keys: gamepad stick has a dead zone": axes 0.1, 0 give zero and 1, 1 give length 1. 2. Add padVector(axes: readonly number[]). 3. Use a dead zone of 0.2 and limit length to 1. 4. Do not read navigator in this file.
Check:  npm run test:one -- "keys: gamepad stick has a dead zone"
Expect: 1 pass, 0 fail
If stuck: Cheap pads rest slightly off centre.

### P013.21  Read the gamepad in dev   [SOL] [T1]
Goal:   The platform layer can hand gamepad axes to the game.
Read:   src/platform/page.ts, test/app/page.test.ts
Change: src/platform/page.ts, test/app/page.test.ts
Do:     1. Write the test "page: reads the first gamepad axes": a fake navigator with one null and one pad returns its axes. 2. Add padAxes(nav) returning the first connected pad axes or an empty list. 3. Return an empty list when getGamepads is missing.
Check:  npm run test:one -- "page: reads the first gamepad axes"
Expect: 1 pass, 0 fail
If stuck: getGamepads returns a list that may hold null entries.

### P013.22  Choose one input source each tick   [SOL] [T1]
Goal:   Exactly one source drives the soldier and they never add up.
Read:   src/app/keys.ts, src/app/stick.ts, test/app/keys.test.ts
Change: src/app/keys.ts, test/app/keys.test.ts
Do:     1. Write the test "keys: touch beats keys beats gamepad": with all three active the touch vector wins, then keys, then pad. 2. Add moveFrom(touch, keys, pad): a touch that is not null wins, else non-zero keys, else pad. 3. Treat touch as null only when the stick is off, so a resting thumb still wins.
Check:  npm run test:one -- "keys: touch beats keys beats gamepad"
Expect: 1 pass, 0 fail
If stuck: An active but resting thumb must still override a drifting pad.

### P013.23  Wire keys and gamepad in dev   [SOL] [T5]
Goal:   Keys move the soldier through moveFrom, and main.ts reads the gamepad only in dev.
Read:   src/web/main.ts, src/app/keys.ts, src/platform/page.ts
Change: src/web/main.ts
Do:     1. Replace syncKeys with keyVector and moveFrom. 2. Read padAxes only when isDev is true. 3. Keep keys 1 to 3 picking cards, and clear keys on blur. 4. Touch behaviour on a phone must stay exactly as before.
Check:  LOOK: open out/sher-choti.html?dev=1, move with arrows and press 1 on cards; main.ts calls padAxes only under isDev.
Expect: Arrows move, 1 picks the first card, and the pad read is dev only.
If stuck: Keys must obey stickAllowed too.

### P013.24  Draw the stick half see-through   [SOL] [T5]
Goal:   The stick appears under the thumb at half strength and vanishes on release.
Read:   src/app/stick.ts, src/render/draw.ts, src/web/main.ts
Change: src/app/drawStick.ts, src/web/main.ts
Do:     1. Add drawStick(ctx, stick) with a ring at the origin and a knob within 60 units. 2. Set alpha 0.5 and restore it afterwards. 3. Call it from draw() in place of the old two boxes.
Check:  LOOK: open out/sher-choti.html, drag in mission 1, then release; a faint ring and knob appear, then vanish.
Expect: Ring and knob at half strength while held, gone after release.
If stuck: Clamp the knob to the ring even when the thumb is further out.

### P013.25  Phase gate: check the success list   [SOL] [T2]
Goal:   Every success line of phase 13 is met by named code or a named test, and the phase is marked Converged.
Read:   specs/P013/spec.md, specs/P013/tasks.md, docs/TESTING.md
Change: specs/P013/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new lines at the end of the phase's tasks.md. 3. When nothing is missing, mark the phase Converged with the date. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If a success line has no code or test behind it, add a new line instead of ticking it.

## Phase evidence

- `test/app/stick.test.ts` verifies the eight-unit dead zone, 60-unit full travel, 90-unit recentering, mirrored sides, single pointer ownership, lift, cancellation and a new touch after release. The diagonal test allows 1e-12 rounding in the direction comparison after recentering. The magnitude remains bounded by one.
- The pointer tests in `test/app/page.test.ts` include capture loss and release with unavailable coordinates. The gamepad test covers the first connected device. A Chromium check measured zero pad reads during 18 ordinary ticks and 18 reads during the same developer-mode ticks.
- A held drag was released on blur and again when a real card choice appeared. Pressing 1 selected a card and left the soldier waiting for fresh input. A full keyboard run and 11 card taps again earned three stars, 397 kills and a successful retry.
- In the 3D view the displayed thumb stayed inside the 44-unit ring. Both drew at 0.5 alpha. The canvas returned to 1 and the indicator disappeared on release. The keyboard and touch priority tests include a resting thumb.
