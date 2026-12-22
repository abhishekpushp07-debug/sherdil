Converged 2026-12-22

# P011 The game loop: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P011.01 [SOL] [T1] Start the loop file and run app tests
- [x] P011.02 [SOL] [T1] Return no ticks on the first frame
- [x] P011.03 [SOL] [T1] Turn banked time into whole ticks
- [x] P011.04 [SOL] [T1] Cap the bank at 0.1 seconds
- [x] P011.05 [SOL] [T1] Stop ticks while paused
- [x] P011.06 [SOL] [T1] Resume without a time jump
- [x] P011.07 [SOL] [T1] Let one return undo repeated pauses
- [x] P011.08 [SOL] [T1] Listen for the page going away
- [x] P011.09 [SOL] [T5] Record that render interpolation is off
- [x] P011.10 [SOL] [T1] Measure the frame rate
- [x] P011.11 [SOL] [T1] Draw the frame counter
- [x] P011.12 [SOL] [T1] Detect dev mode from the address
- [x] P011.13 [SOL] [T1] Add speed control to the loop
- [x] P011.14 [SOL] [T1] Map dev keys to speeds
- [x] P011.15 [SOL] [T1] Prove the tick count at 60 Hz
- [x] P011.16 [SOL] [T1] Prove the tick count at 144 Hz
- [x] P011.17 [SOL] [T1] Prove the tick count at 30 Hz
- [x] P011.18 [SOL] [T1] Prove a two second stall
- [x] P011.19 [SOL] [T5] Move one tick into its own function
- [x] P011.20 [SOL] [T5] Run the prototype on the new loop
- [x] P011.21 [SOL] [T5] Pause the prototype when the page hides
- [x] P011.22 [SOL] [T5] Wire the counter and dev keys
- [x] P011.23 [SOL] [T1] Lock the old timing in a test
- [x] P011.24 [SOL] [T5] Play one whole mission on the new loop
- [x] P011.25 [SOL] [T2] Phase gate: check the success list

### P011.01  Start the loop file and run app tests   [SOL] [T1]
Goal:   The loop file exists with an empty new loop, proven by a named app test.
Read:   src/core/data/arsenal.ts, package.json
Change: src/app/loop.ts, test/app/loop.test.ts
Do:     1. Write the test "loop: a new loop has an empty bank": loopNew() has bank 0, last null, paused false, speed 1. 2. Add type Loop and loopNew() in loop.ts, with no DOM and no Date. 3. Leave package.json and tools/one.ts unchanged.
Check:  npm run test:one -- "loop: a new loop has an empty bank"
Expect: 1 pass, 0 fail
If stuck: test:one already searches test/app; never replace that script.

### P011.02  Return no ticks on the first frame   [SOL] [T1]
Goal:   The first frame only records the time, however large that time is.
Read:   src/app/loop.ts, test/app/loop.test.ts
Change: src/app/loop.ts, test/app/loop.test.ts
Do:     1. Write the test "loop: first frame runs no ticks": loopFrame(loopNew(), 5000) returns 0 ticks and remembers 5000. 2. Add loopFrame(loop, nowMs) returning {loop, ticks}; never change the object passed in. 3. When last is null, add no time to the bank.
Check:  npm run test:one -- "loop: first frame runs no ticks"
Expect: 1 pass, 0 fail
If stuck: Times are in milliseconds but the bank is in seconds.

### P011.03  Turn banked time into whole ticks   [SOL] [T1]
Goal:   Each full thirtieth of a second in the bank becomes one tick and the remainder carries over.
Read:   src/app/loop.ts, src/core/data/arsenal.ts
Change: src/app/loop.ts, test/app/loop.test.ts
Do:     1. Write the test "loop: banks time and pays whole ticks": a 50 ms frame gives 1 tick and keeps the rest banked. 2. Add the elapsed seconds to the bank and take whole ticks of DT from it. 3. Import DT from arsenal.ts; allow a tolerance of 1e-9 when comparing with DT.
Check:  npm run test:one -- "loop: banks time and pays whole ticks"
Expect: 1 pass, 0 fail
If stuck: Writing 1/30 again instead of using DT lets the two drift apart.

### P011.04  Cap the bank at 0.1 seconds   [SOL] [T1]
Goal:   A long hitch costs at most three ticks, never a burst.
Read:   src/app/loop.ts, test/app/loop.test.ts
Change: src/app/loop.ts, test/app/loop.test.ts
Do:     1. Write the test "loop: the bank never exceeds 0.1 s": a 500 ms frame returns 3 ticks and leaves the bank at 0. 2. Export MAX_BANK = 0.1 and clamp the bank after adding the elapsed time. 3. Treat a negative elapsed time as zero.
Check:  npm run test:one -- "loop: the bank never exceeds 0.1 s"
Expect: 1 pass, 0 fail
If stuck: Clamp the whole bank, not only the newest frame.

### P011.05  Stop ticks while paused   [SOL] [T1]
Goal:   A paused loop runs nothing however much time passes.
Read:   src/app/loop.ts, test/app/loop.test.ts
Change: src/app/loop.ts, test/app/loop.test.ts
Do:     1. Write the test "loop: paused loop runs no ticks": after loopPause, frames 1 s apart return 0 ticks. 2. Add loopPause(loop) that sets paused. 3. Make loopFrame return 0 ticks and add nothing to the bank while paused.
Check:  npm run test:one -- "loop: paused loop runs no ticks"
Expect: 1 pass, 0 fail
If stuck: Still record the frame time while paused, or the next frame sees a huge gap.

### P011.06  Resume without a time jump   [SOL] [T1]
Goal:   After a pause of any length the game continues from where it stopped.
Read:   src/app/loop.ts, test/app/loop.test.ts
Change: src/app/loop.ts, test/app/loop.test.ts
Do:     1. Write the test "loop: resume does not jump": pause, wait 10 s, resume, then the next frame returns 0 ticks. 2. Add loopResume(loop) that clears paused and sets last to null. 3. Calling resume on a running loop must change nothing.
Check:  npm run test:one -- "loop: resume does not jump"
Expect: 1 pass, 0 fail
If stuck: Resume can fire twice from focus and visibility together.

### P011.07  Let one return undo repeated pauses   [SOL] [T1]
Goal:   Blur and hidden arriving together never leave the game stuck frozen.
Read:   src/app/loop.ts, test/app/loop.test.ts
Change: src/app/loop.ts, test/app/loop.test.ts
Do:     1. Write the test "loop: two away signals need one return": pause twice, resume once, and the second frame ticks again. 2. Keep paused as a single flag and never count the pauses. 3. Assert that the second frame after resume returns one tick for a 34 ms gap.
Check:  npm run test:one -- "loop: two away signals need one return"
Expect: 1 pass, 0 fail
If stuck: A pause counter would need two returns and freeze the battle for good.

### P011.08  Listen for the page going away   [SOL] [T1]
Goal:   One platform function reports when the player leaves the game and when they return.
Read:   src/platform/index.ts
Change: src/platform/page.ts, test/app/page.test.ts
Do:     1. Write the test "page: blur and hidden call onAway": fake blur and visibilitychange call onAway, focus calls onBack. 2. Add watchPage(win, doc, onAway, onBack) using addEventListener on the passed targets. 3. Call onAway on blur or hidden, and onBack on focus or visible only when not hidden.
Check:  npm run test:one -- "page: blur and hidden call onAway"
Expect: 1 pass, 0 fail
If stuck: Only src/platform and src/render may touch window or document.

### P011.09  Record that render interpolation is off   [SOL] [T5]
Goal:   The decision and its reason are written where the next builder will look.
Read:   docs/ARCHITECTURE.md, src/app/loop.ts
Change: docs/ARCHITECTURE.md, src/app/loop.ts
Do:     1. Add a decision line under the frame section of docs/ARCHITECTURE.md: render interpolation is off. 2. Give the reason: simpler code, and the picture shows the latest tick. 3. Add the same note as a one-line comment above loopFrame.
Check:  LOOK: open docs/ARCHITECTURE.md and src/app/loop.ts; both say render interpolation is off.
Expect: The decision with its reason, and the comment.
If stuck: Do not build an interpolation switch; the decision is simply off.

### P011.10  Measure the frame rate   [SOL] [T1]
Goal:   A pure function turns frame times into one steady frames-per-second number.
Read:   src/app/loop.ts
Change: src/app/devOverlay.ts, test/app/devOverlay.test.ts
Do:     1. Write the test "devOverlay: fps meter averages one second": 60 frame times 16.67 ms apart report 60. 2. Add type Meter and meterFrame(meter, nowMs) returning a new meter with frames per second. 3. Update the shown number once per second and round it.
Check:  npm run test:one -- "devOverlay: fps meter averages one second"
Expect: 1 pass, 0 fail
If stuck: Counting from the first frame without a start time gives a wrong first value.

### P011.11  Draw the frame counter   [SOL] [T1]
Goal:   A function exists that paints the frame rate in a corner of the 720 x 1280 picture.
Read:   src/render/draw.ts, src/app/devOverlay.ts
Change: src/app/devOverlay.ts, test/app/devOverlay.test.ts
Do:     1. Write the test "devOverlay: drawMeter paints the rate" with a fake ctx that records fillText and globalAlpha. 2. Add drawMeter(ctx, meter) that draws the number and the letters fps with text and box. 3. Place it at x 8, y 1180, small and half see-through, and restore the alpha after. 4. Run npm run typecheck as well.
Check:  npm run test:one -- "devOverlay: drawMeter paints"
Expect: 1 pass, 0 fail
If stuck: Leaving globalAlpha changed would fade everything drawn afterwards.

### P011.12  Detect dev mode from the address   [SOL] [T1]
Goal:   Developer tools switch on only when the address ends with ?dev=1.
Read:   src/platform/page.ts, test/app/page.test.ts
Change: src/platform/page.ts, test/app/page.test.ts
Do:     1. Write the test "page: dev mode needs dev=1": the query "?dev=1" is true, while "" and "?dev=0" are false. 2. Add isDev(query: string): boolean using URLSearchParams. 3. Keep it pure; main.ts passes in location.search later. 4. Do not read location inside the function; take the text as input.
Check:  npm run test:one -- "page: dev mode needs dev=1"
Expect: 1 pass, 0 fail
If stuck: Any other value of dev must count as off.

### P011.13  Add speed control to the loop   [SOL] [T1]
Goal:   The loop can run slow or fast without touching the rules.
Read:   src/app/loop.ts, test/app/loop.test.ts
Change: src/app/loop.ts, test/app/loop.test.ts
Do:     1. Write the test "loop: speed scales banked time": speed 0.25 and speed 4 change ticks over one second to 7 and 120. 2. Add loopSpeed(loop, speed). 3. Multiply elapsed time by speed before the clamp; feed 60 Hz frames in the test.
Check:  npm run test:one -- "loop: speed scales banked time"
Expect: 1 pass, 0 fail
If stuck: At 0.25 the thirty ticks become seven whole ticks, with half a tick still banked.

### P011.14  Map dev keys to speeds   [SOL] [T1]
Goal:   Three keys stand for slow motion, fast forward and normal speed.
Read:   src/app/devOverlay.ts, test/app/devOverlay.test.ts
Change: src/app/devOverlay.ts, test/app/devOverlay.test.ts
Do:     1. Write the test "devOverlay: keys choose the speed": "-" gives 0.25, "=" gives 4, "0" gives 1, "x" gives null. 2. Add speedForKey(key): number | null. 3. Return null for every other key so normal controls are untouched.
Check:  npm run test:one -- "devOverlay: keys choose the speed"
Expect: 1 pass, 0 fail
If stuck: The number keys 1 to 3 already pick cards, so do not use them.

### P011.15  Prove the tick count at 60 Hz   [SOL] [T1]
Goal:   One fake second at 60 frames a second runs exactly 30 rule ticks.
Read:   src/app/loop.ts, test/app/loop.test.ts
Change: src/app/loop.ts, test/app/loop.test.ts
Do:     1. Write the test "loop: 60 Hz gives 30 ticks": feed 60 fake frame times spaced 1000/60 ms after a first frame at 0. 2. Sum the ticks returned by loopFrame and expect exactly 30. 3. Build each time as i*1000/hz rather than adding steps, so rounding does not pile up. 4. Change loop.ts only if the count is wrong.
Check:  npm run test:one -- "loop: 60 Hz gives 30 ticks"
Expect: 1 pass, 0 fail
If stuck: A sum that is one short means the small tolerance in the tick count is missing.

### P011.16  Prove the tick count at 144 Hz   [SOL] [T1]
Goal:   One fake second at 144 frames a second runs exactly 30 rule ticks.
Read:   src/app/loop.ts, test/app/loop.test.ts
Change: src/app/loop.ts, test/app/loop.test.ts
Do:     1. Write the test "loop: 144 Hz gives 30 ticks": feed 144 fake frame times spaced 1000/144 ms after a first frame at 0. 2. Sum the ticks returned by loopFrame and expect exactly 30. 3. Build each time as i*1000/hz rather than adding steps, so rounding does not pile up. 4. Change loop.ts only if the count is wrong.
Check:  npm run test:one -- "loop: 144 Hz gives 30 ticks"
Expect: 1 pass, 0 fail
If stuck: A sum that is one short means the small tolerance in the tick count is missing.

### P011.17  Prove the tick count at 30 Hz   [SOL] [T1]
Goal:   One fake second at 30 frames a second runs exactly 30 rule ticks.
Read:   src/app/loop.ts, test/app/loop.test.ts
Change: src/app/loop.ts, test/app/loop.test.ts
Do:     1. Write the test "loop: 30 Hz gives 30 ticks": feed 30 fake frame times spaced 1000/30 ms after a first frame at 0. 2. Sum the ticks returned by loopFrame and expect exactly 30. 3. Build each time as i*1000/hz rather than adding steps, so rounding does not pile up. 4. Change loop.ts only if the count is wrong.
Check:  npm run test:one -- "loop: 30 Hz gives 30 ticks"
Expect: 1 pass, 0 fail
If stuck: A sum that is one short means the small tolerance in the tick count is missing.

### P011.18  Prove a two second stall   [SOL] [T1]
Goal:   A two second freeze produces three ticks and then normal play.
Read:   src/app/loop.ts, test/app/loop.test.ts
Change: src/app/loop.ts, test/app/loop.test.ts
Do:     1. Write the test "loop: a 2 s stall gives 3 ticks": one frame at 0, then one at 2000, then one at 2016. 2. Expect 3 ticks for the stall frame. 3. Expect 0 ticks for the frame 16 ms later. 4. Change loop.ts only if either number is wrong.
Check:  npm run test:one -- "loop: a 2 s stall gives 3 ticks"
Expect: 1 pass, 0 fail
If stuck: If the next frame still ticks, leftover time survived the clamp.

### P011.19  Move one tick into its own function   [SOL] [T5]
Goal:   main.ts has one playTick function that frame() calls for each tick, and mission 1 still plays.
Read:   src/web/main.ts
Change: src/web/main.ts
Do:     1. Move the body of the while loop in frame() into playTick(now) returning "go" or "stop". 2. Keep the order: input, step, pick reset, effects, sounds, result check. 3. Do not change any number or screen. 4. Keep drawing outside playTick, so one frame still draws once.
Check:  LOOK: open src/web/main.ts for playTick, then run npm run build, open the game and start mission 1.
Expect: frame calls playTick, and the soldier fires as before.
If stuck: The result screen used break; playTick must return "stop" there.

### P011.20  Run the prototype on the new loop   [SOL] [T5]
Goal:   The prototype takes its ticks from loop.ts and nothing else counts time.
Read:   src/web/main.ts, src/app/loop.ts
Change: src/web/main.ts
Do:     1. Replace acc and prev with a Loop value and call loopFrame each frame. 2. Call playTick once per tick and stop when it returns "stop". 3. Replace the loop with loopNew() whenever the screen is not play. 4. Run npm run build.
Check:  LOOK: open out/sher-choti.html, start mission 1 and watch the clock; src/web/main.ts has no acc or prev.
Expect: One clock second per real second, and no old timing variables.
If stuck: A new loop has last null, so the first play frame correctly runs no tick.

### P011.21  Pause the prototype when the page hides   [SOL] [T5]
Goal:   Switching tabs freezes the battle and returning continues it.
Read:   src/web/main.ts, src/platform/page.ts
Change: src/web/main.ts
Do:     1. Call watchPage(window, document, pause, resume) once in main.ts. 2. Make the two callbacks use loopPause and loopResume. 3. Keep the paused flag when frame() replaces the loop outside play.
Check:  LOOK: open out/sher-choti.html, start mission 1, switch tabs for ten seconds and see the clock unchanged
Expect: the clock shows the same time after ten seconds in another tab
If stuck: Resetting with loopNew() every frame would forget the pause.

### P011.22  Wire the counter and dev keys   [SOL] [T5]
Goal:   With ?dev=1 the counter shows and three keys change the game speed.
Read:   src/web/main.ts, src/app/devOverlay.ts, src/platform/page.ts
Change: src/web/main.ts
Do:     1. Read isDev(location.search) once. 2. In dev only, call meterFrame and drawMeter after draw(). 3. In dev only, pass keydown keys to speedForKey and apply loopSpeed. 4. Keep the chosen speed when a new loop is made.
Check:  LOOK: open out/sher-choti.html?dev=1, press -, = and 0 in mission 1; then open without dev=1 and press them.
Expect: With dev the fps shows and speed changes; without it nothing happens.
If stuck: Without dev=1 nothing new may appear or react.

### P011.23  Lock the old timing in a test   [SOL] [T1]
Goal:   A test shows the new loop counts ticks like the prototype did for ordinary frames.
Read:   src/app/loop.ts, test/app/loop.test.ts, src/web/main.ts
Change: test/app/loop.test.ts
Do:     1. Write the test "loop: matches the prototype tick count": over 600 uneven frames the total is within one tick of elapsed seconds times 30. 2. Use a fixed list of frame gaps from 4 to 40 ms repeated; no random numbers. 3. Compare with the old rule written in the test: add min(0.1, gap) and take whole DT.
Check:  npm run test:one -- "loop: matches the prototype tick count"
Expect: 1 pass, 0 fail
If stuck: Rounding can differ by one tick at the end, so allow that and no more.

### P011.24  Play one whole mission on the new loop   [SOL] [T5]
Goal:   A whole mission plays to the result screen on the new loop, with cards, sounds, stars and retry working.
Read:   src/web/main.ts
Change: src/web/main.ts
Do:     1. Build and play mission 1 to the result screen with cards chosen by tapping. 2. Check cards, sounds, stars and the retry button behave as before. 3. Fix only differences caused by this phase.
Check:  LOOK: open out/sher-choti.html, finish mission 1 by tapping cards; hear sounds, see stars, press Ek Baar Aur.
Expect: Cards work, sounds play, stars show and a fresh run starts.
If stuck: Retry must start with an empty bank and speed unchanged.

### P011.25  Phase gate: check the success list   [SOL] [T2]
Goal:   Every success line of phase 11 is met by named code or a named test, and the phase is marked Converged.
Read:   specs/P011/spec.md, specs/P011/tasks.md, docs/TESTING.md
Change: specs/P011/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new lines at the end of the phase's tasks.md. 3. When nothing is missing, mark the phase Converged with the date. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If a success line has no code or test behind it, add a new line instead of ticking it.

## Phase evidence

- `test/app/loop.test.ts` checks exactly 30 ticks per second at all three refresh rates and compares 600 uneven frames with the earlier loop. A two-second gap advances three ticks, then the next 16 ms advances none.
- Pausing twice and resuming once preserves the clock. In Chromium a ten-second tab switch generated blur and focus. The display held at 2:58 on return and advanced to 2:57 over the next simulated second. A manually paused game stayed paused across loss of focus.
- In developer mode only, the meter read 60 fps with scripted 60 Hz frames. Slow, fast and normal seconds showed 3:00, 2:56 and 2:55. The same keys without developer mode produced the normal 2:59, 2:58 and 2:57.
- In the tactical view the full seeded Mission 1 run with 11 card taps reproduced the previous three stars, 397 kills and LMG. Chromium scheduled 28 oscillator and 114 buffer starts. Retry reset time and XP. Speaker output and handset speed were not measured.
