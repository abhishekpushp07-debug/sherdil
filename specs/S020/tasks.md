# S020 Control 2.0: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S020.01 [STD] [T1] Add the missing action inputs
- [ ] S020.02 [STD] [T1] Move with the left thumb
- [ ] S020.03 [STD] [T1] Hit-test the action buttons
- [ ] S020.04 [STD] [T1] Tap the weapons bar
- [ ] S020.05 [STD] [T1] Hold Aad while the other thumb moves
- [ ] S020.06 [STD] [T1] Tap Lot, Reload, Swap and Heal
- [ ] S020.07 [STD] [T1] Change stance from one button
- [ ] S020.08 [STD] [T1] Toggle hold fire
- [ ] S020.09 [STD] [T1] Offer pick-up near loot
- [ ] S020.10 [STD] [T1] Keep pack actions under thumbs
- [ ] S020.11 [STD] [T1] Offer the khukri up close
- [ ] S020.12 [MAX] [T1] Drag to aim a throw
- [ ] S020.13 [STD] [T1] Tap to choose a target
- [ ] S020.14 [STD] [T1] Double-tap to mark
- [ ] S020.15 [STD] [T1] Drag the right side to turn
- [ ] S020.16 [STD] [T1] Tap an edge marker to face him
- [ ] S020.17 [STD] [T1] Map the keyboard and the gamepad
- [ ] S020.18 [MAX] [T1] Hold Nazar to zoom
- [ ] S020.19 [STD] [T1] Release stuck inputs
- [ ] S020.20 [STD] [T1] Buzz on key moments
- [ ] S020.21 [MAX] [T5] Wire the controls into the game
- [ ] S020.22 [STD] [T5] Watch a held stick through a turn
- [ ] S020.23 [MAX] [T5] Check the buttons on an open Fold
- [ ] S020.24 [STD] [T1] Label buttons in three languages
- [ ] S020.25 [STD] [T2] Phase gate: Control 2.0

### S020.01  Add the missing action inputs   [STD] [T1]
Goal:   NEUTRAL carries every action the player can ask for, all off, and replay keeps the new ones.
Read:   src/core2/types.ts, src/core2/bot2.ts, src/core2/step.ts, src/core2/replay.ts
Change: src/core2/bot2.ts, src/core2/step.ts, src/core2/replay.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: Input2 carries every action": NEUTRAL has the new fields off; setting them changes nothing except that nazar sets soldier.looking. 2. Add to Input2 in types.ts: throw (dx, dy metres or null), heal, melee, mark (foe id or null), nazar. 3. Set them off in NEUTRAL; compare them in replay.ts. 4. Step copies nazar to soldier.looking. Camera direction never enters Input2; other rules come in phases 25, 38, 42, 58.
Check:  npm run test:one -- "ctl: Input2 carries every action"
Expect: 1 pass, 0 fail
If stuck: If a field exists under another name, reuse it.

### S020.02  Move with the left thumb   [STD] [T1]
Goal:   The stick is read relative to look, and keeps its frame while the camera turns itself.
Read:   src/app/stick.ts, src/core2/bot2.ts, src/core2/types.ts, src/app2/look.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts, src/app2/look.ts
Do:     1. Write the test "ctl: left side is a floating stick": press (150,500), drag 60 up: heading 0 north, heading 90 east; drag 4 zero; release zero. 2. Add: autoTurning true, heading 0 to 90 with the thumb held: still north; turn ends or thumb lifts and presses again: east. 3. Keep state as plain data; reuse stickDown, stickMove, stickUp, stickVector; input starts from NEUTRAL. 4. Add pointer(state, event, context) and read(state, context) returning state, input and turn degrees; context has heading and autoTurning.
Check:  npm run test:one -- "ctl: left side is a floating stick"
Expect: 1 pass, 0 fail
If stuck: Stick rules: dead zone 8, full at 60, leash 90.

### S020.03  Hit-test the action buttons   [STD] [T1]
Goal:   buttonAt returns the right button at each anchor centre and none between buttons, in landscape and square.
Read:   src/app2/controls2.ts, src/app2/layout.ts, design2/screens.json
Change: src/app2/controls2.ts, test/app2/controls2.test.ts, design2/screens.json
Do:     1. Write the test "ctl: buttons hit in both layouts": for five sizes the centre of aad, lot, stance, reload, swap, grenade, heal, hold, loot, khukri, nazar hits itself. 2. Add anchor nazar to screens.json: landscape br 225,500,104; square br 182,416,100. 3. Round hit areas from resolveAnchors; pure function. 4. A point outside every circle returns null. Rerun the layout tests.
Check:  npm run test:one -- "ctl: buttons hit in both layouts"
Expect: 1 pass, 0 fail
If stuck: Hidden buttons (loot, khukri) return null while hidden.

### S020.04  Tap the weapons bar   [STD] [T1]
Goal:   Tapping the weapons bar changes fire mode, opens the pack, or drops the held gun.
Read:   src/app2/controls2.ts, src/core2/types.ts, design2/screens.json
Change: src/app2/controls2.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: weapons bar toggles fire mode and pack": tap the gun name: mode is the next of context.modes; tap the ammo area: packOpen true, again false; hold the name 0.8 s: drop once. 2. context gives modes and mode of the held gun; one mode only sends nothing. 3. Split the weapons anchor: left 40 percent gun name, right 60 percent ammunition. 4. packOpen stays in the state until tapped again.
Check:  npm run test:one -- "ctl: weapons bar toggles fire mode and pack"
Expect: 1 pass, 0 fail
If stuck: Time arrives with events; keep no clock.

### S020.05  Hold Aad while the other thumb moves   [STD] [T1]
Goal:   Holding Aad keeps him ducked while the stick works; sliding up fires blind.
Read:   src/app2/controls2.ts, src/core2/takecover.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: holding Aad stays ducked": aad down: true every read; up or cancel false; slide up 60 units blind true; slide back false. 2. Add: Aad id 1 and stick id 2 both act; a third pointer taps Reload once; lifting 1 leaves movement. 3. Keep one owner per pointer id: stick, button or none. 4. Read aad and blind from the set of held pointers, not from events.
Check:  npm run test:one -- "ctl: holding Aad stays ducked"
Expect: 1 pass, 0 fail
If stuck: Release must be by the same pointer id.

### S020.06  Tap Lot, Reload, Swap and Heal   [STD] [T1]
Goal:   Lot, Reload, Swap and Heal each act once per tap.
Read:   src/app2/controls2.ts, src/core2/types.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: Lot and Reload fire once": tap each of Lot, Reload, Swap, Heal; read twice: set then clear; holding does not repeat. 2. Queue presses in state; read clears them. 3. Lot sets roll, Heal sets heal; healing rules come in phase 42. 4. Swap sends Input2.swap: the next filled slot after context.hand among long0, long1, side, khukri.
Check:  npm run test:one -- "ctl: Lot and Reload fire once"
Expect: 1 pass, 0 fail
If stuck: A tap between two ticks must not be lost.

### S020.07  Change stance from one button   [STD] [T1]
Goal:   Stance tapped under 0.35 s toggles crouch, and held 0.35 s or more goes prone once.
Read:   src/app2/controls2.ts, src/core2/move.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: Stance taps crouch, holds prone": 0.1 s tap: crouch; tap again: stand; 0.5 s hold: prone once; tap from prone: stand. 2. Time comes in with each event and read; no clock inside. 3. The current stance comes in through the read context; keep no copy in the state.
Check:  npm run test:one -- "ctl: Stance taps crouch, holds prone"
Expect: 1 pass, 0 fail
If stuck: Prone triggers while still held, not on release.

### S020.08  Toggle hold fire   [STD] [T1]
Goal:   Tapping Goli roko flips the hold-fire input, which stays until tapped again.
Read:   src/app2/controls2.ts, src/core2/fire.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: Goli roko toggles": tap: hold true across reads; tap: false; button reports its lit state. 2. holdFire lives in the state, so it lasts until tapped again. 3. Feed the same flag src/core2/fire.ts already reads.
Check:  npm run test:one -- "ctl: Goli roko toggles"
Expect: 1 pass, 0 fail
If stuck: It is a toggle, never a hold.

### S020.09  Offer pick-up near loot   [STD] [T1]
Goal:   Uthao shows only when an item is offered within 2 m, its tap takes that item, and it sits within thumb reach.
Read:   src/app2/controls2.ts, src/core2/inventory.ts, src/app2/layout.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: Uthao appears only near loot": far: hidden; near: visible; tap gives take with offeredItem's id; centre within 560 and 480 units of the corner. 2. Use offeredItem from src/core2/inventory.ts. 3. Also expose the item's name key for the label.
Check:  npm run test:one -- "ctl: Uthao appears only near loot"
Expect: 1 pass, 0 fail
If stuck: If the item vanishes before the tap is read, send nothing.
Criteria: A10.4

### S020.10  Keep pack actions under thumbs   [STD] [T1]
Goal:   Drop, half-drop, page and close targets of the open pack are in thumb reach.
Read:   src/app2/inventory.ts, src/app2/layout.ts, test/app2/controls2.test.ts
Change: src/app2/inventory.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: pack loot actions are in reach": 12 entries at five sizes: every target centre within 620 units of a bottom corner, 100 units or more. 2. Show 5 rows a page, stacked upward; drop and half targets within 250 units of the side edge. 3. Page and close buttons take the bottom row.
Check:  npm run test:one -- "ctl: pack loot actions are in reach"
Expect: 1 pass, 0 fail
If stuck: Top-anchored lists fail this; anchor at the bottom.
Criteria: A10.4

### S020.11  Offer the khukri up close   [STD] [T1]
Goal:   Khukri shows only when a living foe is within 2 m, and its tap sets melee once.
Read:   src/app2/controls2.ts, src/core2/types.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: Khukri appears near an enemy": foe at 3 m hidden; 1.5 m shown; dead foe, surrendered foe or civilian hidden. 2. Set Input2 melee; the strike arrives in phase 25. 3. Show the button only from world data passed in context.
Check:  npm run test:one -- "ctl: Khukri appears near an enemy"
Expect: 1 pass, 0 fail
If stuck: Never offer it on a surrendered man or a civilian.

### S020.12  Drag to aim a throw   [MAX] [T1]
Goal:   Dragging the grenade button aims along look up to 28 m and releasing throws.
Read:   src/app2/controls2.ts, src/core2/types.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: grenade drags to aim, releases to throw": drag 120 units up, heading 90: aim 28 m east; 60 units 14 m; 200 units stays 28. 2. Release sets throw once; dragging back onto the button cancels; a tap with no drag throws nothing. 3. Expose the current aim for drawing.
Check:  npm run test:one -- "ctl: grenade drags to aim, releases to throw"
Expect: 1 pass, 0 fail
If stuck: 120 units is full range.

### S020.13  Tap to choose a target   [STD] [T1]
Goal:   A tap on a visible enemy targets him; a tap on empty ground does nothing.
Read:   src/app2/controls2.ts, src/core2/aim.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: tap an enemy to target him": tap near one of two foes gives his id; unseen or dead gives none; nearest wins. 2. Add: tap on empty ground: read equals NEUTRAL; no walk-to order or destination field exists. 3. Screen points of visible foes come in the context. 4. Buttons are tested before foes.
Check:  npm run test:one -- "ctl: tap an enemy to target him"
Expect: 1 pass, 0 fail
If stuck: A tap in the left zone near a foe targets him only if it never drags.
Criteria: E10.2

### S020.14  Double-tap to mark   [STD] [T1]
Goal:   A second tap on the same foe within 0.35 s sets mark, and the world remembers the marked foe.
Read:   src/app2/controls2.ts, src/core2/types.ts, src/core2/step.ts
Change: src/app2/controls2.ts, src/core2/types.ts, src/core2/step.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: double tap marks for allies": two taps 0.2 s apart mark; 0.5 s apart only target; after step, world.markedFoe equals the id; null after he dies. 2. Add markedFoe to World2 and set it from Input2 mark. 3. Clear it when that foe dies. 4. Allies read it from phase 58.
Check:  npm run test:one -- "ctl: double tap marks for allies"
Expect: 1 pass, 0 fail
If stuck: Different foes never make a double tap.
Criteria: E10.2

### S020.15  Drag the right side to turn   [STD] [T1]
Goal:   A right-half drag outside the buttons turns look 0.25 degrees a pixel.
Read:   src/app2/controls2.ts, src/app2/look.ts, design2/view.json, test/app2/controls2.test.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts, src/app2/look.ts
Do:     1. Write the test "ctl: a right drag turns the look": 200 px right gives turn 50; left gives minus 50; a drag starting on a button or left half gives 0. 2. A drag owns its pointer; read returns its turn since the last read, then clears it. 3. While a drag is under way set dragging true, so autoTurn holds off; assert it. 4. A drag under 10 px stays a tap, so tapping a foe still works.
Check:  npm run test:one -- "ctl: a right drag turns the look"
Expect: 1 pass, 0 fail
If stuck: Claim buttons first, then foes on tap, then drag.

### S020.16  Tap an edge marker to face him   [STD] [T1]
Goal:   Tapping a marker turns look to that enemy, targeting him if within the sight limit.
Read:   src/app2/controls2.ts, src/app2/hud2.ts, src/core2/aim.ts, src/app2/look.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts, src/app2/look.ts
Do:     1. Write the test "ctl: tapping a marker targets and turns": iron, foe 60 m behind: tap id set, look reaches 180 within 1.5 s; foe 100 m: turns, no tap. 2. Markers come from context with id, screen point and bearing. 3. Use sightLimit(gun) from aim.ts; marker taps are tested after buttons and before foes. 4. read returns faceBearing; look.ts turns toward it and counts that as an automatic turn.
Check:  npm run test:one -- "ctl: tapping a marker targets and turns"
Expect: 1 pass, 0 fail
If stuck: A marker's touch area is at least 100 units.

### S020.17  Map the keyboard and the gamepad   [STD] [T1]
Goal:   Keyboard and pad drive every action except tap and mark, and turn look.
Read:   src/app/keys.ts, src/platform/page.ts, src/app2/controls2.ts, src/core2/types.ts
Change: src/platform/page.ts, src/app2/controls2.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: keyboard and gamepad drive every action": each key and pad button sets its field; held Q, U, E release; arrows and right stick turn 4 degrees a tick. 2. Keys, repeat ignored: WASD relative to look, arrows turn, Space roll, C crouch, Z prone, Q aad, U blind, E Nazar. 3. More keys: R reload, 123 weapons, G throw 15 m along look, H heal, F take, V hold, X khukri, B mode, I pack, J drop. 4. Add padButtons(nav) beside padAxes: 0 roll, 1 crouch, 2 reload, 3 swap, 4 aad, 5 grenade, 6 hold, 7 take. 5. Pad: 8 pack, 9 Nazar, 10 blind, 11 khukri, 12 heal, 13 prone, 14 mode, 15 drop; left stick moves, right stick turns. 6. Blocked gamepad access returns an empty list.
Check:  npm run test:one -- "ctl: keyboard and gamepad drive every action"
Expect: 1 pass, 0 fail
If stuck: Keys are case-insensitive; a held key or button acts once.
Criteria: I9.4

### S020.18  Hold Nazar to zoom   [MAX] [T1]
Goal:   Nazar gives full sight zoom along look, slows the drag by it, and limits him to walking.
Read:   src/app2/controls2.ts, src/app2/look.ts, src/core2/move.ts, test/app2/controls2.test.ts
Change: src/app2/controls2.ts, src/app2/look.ts, src/core2/move.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: holding Nazar zooms and walks": held: nazar true, zoom goal 1.5 iron, 12 x8, no target; a 120 px drag at x8 turns 2.5 degrees. 2. Nazar is a hold button; the other thumb still moves the stick. 3. Divide the drag turn by the current zoom. In move.ts cap gait at walk while soldier.looking. 4. Assert a sprinting soldier who presses Nazar walks that same tick, and release restores zoom goal 1.
Check:  npm run test:one -- "ctl: holding Nazar zooms and walks"
Expect: 1 pass, 0 fail
If stuck: The rules see only the nazar flag, never the heading.

### S020.19  Release stuck inputs   [STD] [T1]
Goal:   Cancel, blur and a layout change clear stick, held buttons and keys, keeping only the hold-fire toggle.
Read:   src/app2/controls2.ts, src/platform/page.ts, test/app2/controls2.test.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: losing focus releases everything": hold stick, aad, W; releaseAll; next read is empty except hold fire. 2. Add releaseAll(state) in controls2.ts. 3. Clear every pointer, key and pad button; keep holdFire and packOpen.
Check:  npm run test:one -- "ctl: losing focus releases everything"
Expect: 1 pass, 0 fail
If stuck: A stuck stick after rotation walks the soldier into fire.

### S020.20  Buzz on key moments   [STD] [T1]
Goal:   A hit on the soldier buzzes hurt, an empty magazine buzzes tap, and a kill buzzes boom, once each.
Read:   src/platform/haptics.ts, src/core2/types.ts, src/core2/fire.ts, src/core2/damage.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts
Do:     1. Write the test "ctl: haptics buzz hit, empty, kill": feed events to a fake Haptics and assert the three calls; other events none. 2. Add buzzFor(event, world) returning Buzz or null. 3. Hit: a hit on the soldier. Empty: the soldier's shot leaving gun.mag 0. Kill: a kill event by the soldier.
Check:  npm run test:one -- "ctl: haptics buzz hit, empty, kill"
Expect: 1 pass, 0 fail
If stuck: Auto fire can kill twice in a tick; buzz once.

### S020.21  Wire the controls into the game   [MAX] [T5]
Goal:   The v2 page plays with touch, keyboard and gamepad, and draws every button where it can be tapped.
Read:   src/web/play2.ts, src/app2/controls2.ts, src/render/hud2.ts, src/app2/look.ts
Change: src/web/play2.ts, src/render/hud2.ts, src/web/scenes.ts
Do:     1. Replace the temporary input in play2 with controls2; feed watchPointers, keys, padButtons and haptics; call releaseAll on away and relayout. 2. Keep look in play2: add read's turn and faceBearing, pass heading, autoTurning and marker points back; pass pack taps to packHit. 3. Draw the eleven buttons from the anchors used for hits, with labels and lit state. 4. Register see-scene v2-play in src/web/scenes.ts with loot in reach and a foe at 1.5 m.
Check:  SEE: npm run see -- v2-play --tick 1 --size 2400x1080; stick bottom left, eleven buttons on the right including Uthao, Khukri and Nazar, none covering the soldier
Expect: all criteria true in the picture
If stuck: Draw a drag aim line and ring for grenade.

### S020.22  Watch a held stick through a turn   [STD] [T5]
Goal:   While the view swings to a man behind, a held stick keeps him walking north.
Read:   src/web/play2.ts, src/web/scenes.ts, src/core2/scenarios/farview.ts, src/app2/controls2.ts
Change: src/web/play2.ts, src/web/scenes.ts
Do:     1. Register watch scenario v2-turnstick in src/web/scenes.ts, using farview with a row of posts running north. 2. Script real pointer events: stick held up from second 0 to 8; hold fire until second 2, then tap the dummy behind. 3. Feed them through controls2, not straight into step2. 4. Watch the clip and fix play2 wiring if he veers.
Check:  WATCH: npm run watch -- v2-turnstick 8 --size 1280x720; view swings half round to the dummy; soldier keeps passing posts northward, now toward the camera, never veering sideways
Expect: all criteria true in the clip
If stuck: The frame stays latched until the thumb lifts or the turn ends.

### S020.23  Check the buttons on an open Fold   [MAX] [T5]
Goal:   On a 2176 by 1812 screen every button is at an edge, readable and clear of the centre line.
Read:   src/render/hud2.ts, design2/screens.json, src/web/scenes.ts
Change: src/render/hud2.ts, design2/screens.json
Do:     1. Capture v2-play at the Fold size. 2. Judge reach, overlap and centre line. 3. Adjust anchors or drawing and capture again.
Check:  SEE: npm run see -- v2-play --tick 1 --size 2176x1812; stick on left edge, buttons including Nazar on right edge, none across the centre line, labels readable
Expect: all criteria true in the picture
If stuck: Keep the layout tests of phase 10 passing.

### S020.24  Label buttons in three languages   [STD] [T1]
Goal:   Every button id has a Hinglish, Hindi and English label that fits inside its circle.
Read:   src/core/data/strings.ts, test/app2/controls2.test.ts, src/app2/controls2.ts
Change: test/app2/controls2.test.ts, src/core/data/strings.ts
Do:     1. Write the test "ctl: every button has a label": for each of eleven button ids, three strings; fitted width under the diameter at 20 units or larger. 2. Use: Aad, Lot, Jhuko, Reload, Badlo, Gola, Dawai, Goli roko, Uthao, Khukri, Nazar. 3. Add keys in strings.ts; reuse ctl.aad and ctl.roll from phase 9.
Check:  npm run test:one -- "ctl: every button has a label"
Expect: 1 pass, 0 fail
If stuck: Two lines are allowed for Goli roko.

### S020.25  Phase gate: Control 2.0   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S020/spec.md, specs/S020/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S020/tasks.md, docs/v2/SCORE.md, specs/S020/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
