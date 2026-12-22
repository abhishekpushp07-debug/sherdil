Converged 2026-12-22

# P082 Roz ka inaam (daily reward): tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P082.01 [SOL] [T1] Load the seven-day reward table
- [x] P082.02 [SOL] [T1] Pin the IST day boundary with tests
- [x] P082.03 [SOL] [T1] Describe today's claim status as a union
- [x] P082.04 [SOL] [T1] Move from day 7 back to day 1
- [x] P082.05 [SOL] [T1] Keep the row after missed days
- [x] P082.06 [SOL] [T1] Refuse claims when the clock moved back
- [x] P082.07 [SOL] [T1] Write the pure claim function
- [x] P082.08 [SOL] [T1] Block a second claim the same day
- [x] P082.09 [SOL] [T1] Write the claim to storage and award medals
- [x] P082.10 [SOL] [T1] Add the daily screen words
- [x] P082.11 [SOL] [T1] Lay out the seven boxes
- [x] P082.27 [SOL] [T1] Verify all daily status translations against the offline data export
- [x] P082.12 [SOL] [T5] Draw the screen from the design list (repaired)
- [x] P082.13 [SOL] [T5] Make today's box pulse (repaired)
- [x] P082.14 [SOL] [T1] Choose the button's state from status
- [x] P082.26 [SOL] [T1] Verify the daily wallet on disk before publishing the reward
- [x] P082.15 [SOL] [T5] Claim when the button is tapped (repaired)
- [x] P082.16 [SOL] [T1] Badge the home button when unclaimed
- [x] P082.28 [SOL] [T1] Show the live wallet over the Kashmir campaign scenery
- [x] P082.29 [SOL] [T1] Refresh the claimed screen and home badge at Indian midnight
- [x] P082.17 [ASTRA] [T1] Give the server claim a typed result (repaired)
- [x] P082.18 [ASTRA] [T1] Claim online with an offline fallback
- [x] P082.30 [SOL] [T1] Show a recoverable failure when the reward cannot be saved
- [x] P082.31 [SOL] [T1] Protect pending claims from repeated taps and show the response
- [x] P082.19 [ASTRA] [T1] Treat a slow server as offline
- [x] P082.20 [ASTRA] [T1] Reconcile when the server says already claimed
- [x] P082.21 [ASTRA] [T1] Remember an offline claim for later
- [x] P082.32 [SOL] [T1] Verify saved profiles and resets with a pending reward date
- [x] P082.22 [ASTRA] [T1] Send today's offline claim on reconnect
- [x] P082.23 [SOL] [T1] Use the online flow from the screen
- [x] P082.33 [SOL] [T1] Preserve raw legacy profiles alongside the pending-day default
- [x] P082.34 [SOL] [T1] Use the in-game kit terminology in transaction notes
- [x] P082.24 [SOL] [T5] Check the whole daily flow by hand
- [x] P082.25 [SOL] [T2] Phase gate: confirm phase 82 is complete

### P082.01  Load the seven-day reward table   [SOL] [T1]
Goal:   daily.ts exposes the seven coin amounts from the design file in day order.
Read:   design/daily.json
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily table: seven days, 100 up to 700". 2. Export DAILY_COINS typed as a readonly list read from design/daily.json. 3. Add coinsForDay(day) for days 1 to 7. 4. Treat any other day number as day 1.
Check:  npm run test:one -- "daily table: seven"
Expect: 1 pass, 0 fail
If stuck: Days are numbered from 1 but list positions start at 0, so subtract one when you read the list.

### P082.02  Pin the IST day boundary with tests   [SOL] [T1]
Goal:   The clock's day string changes exactly at midnight Indian time, whatever the phone's zone.
Read:   src/platform/clock.ts
Change: src/platform/clock.ts, test/app/daily.test.ts
Do:     1. Write the test "daily midnight: 18:29:59 and 18:30 UTC are different days". 2. Phase 10's todayIst(ms) in clock.ts already returns YYYY-MM-DD; change it only if the test fails. 3. Use todayIst everywhere the daily reward needs a date; add no second helper. 4. Add 19800000 milliseconds, then read the UTC date.
Check:  npm run test:one -- "daily midnight:"
Expect: 1 pass, 0 fail
If stuck: Do not use the local-date getters; they follow the phone's zone setting.

### P082.03  Describe today's claim status as a union   [SOL] [T1]
Goal:   statusFor returns ready, claimed or clockBack for any save and day.
Read:   src/app/daily.ts, src/app/save.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily status: never claimed is ready". 2. Add DailyStatus with kind ready (day, coins), claimed (day) or clockBack (lastDay). 3. Add statusFor(daily, today) where a null lastDay is ready on day 1. 4. Same day as lastDay is claimed.
Check:  npm run test:one -- "daily status: never"
Expect: 1 pass, 0 fail
If stuck: save.daily.streakDay holds the last day claimed, not the next one.

### P082.04  Move from day 7 back to day 1   [SOL] [T1]
Goal:   The next reward day follows the last one and wraps after seven.
Read:   src/app/daily.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily wrap: after day 7 comes day 1". 2. Add nextDay(daily) returning 1 when nothing was claimed or the last was 7. 3. Otherwise return streakDay plus one. 4. Use nextDay inside statusFor.
Check:  npm run test:one -- "daily wrap: after"
Expect: 1 pass, 0 fail
If stuck: A fresh save may hold streakDay 0 with a null lastDay; both cases must give day 1, never day 8.

### P082.05  Keep the row after missed days   [SOL] [T1]
Goal:   A player who skips days gets the very next reward in the row, never day 1.
Read:   src/app/daily.ts
Change: test/app/daily.test.ts
Do:     1. Write the test "daily missed: ten days away gives the next day". 2. Start from a save that claimed day 3. 3. Ask for status ten days later and expect ready with day 4. 4. Add a second case across a month end.
Check:  npm run test:one -- "daily missed: ten"
Expect: 1 pass, 0 fail
If stuck: If this fails, delete the gap logic; do not add a reset rule.

### P082.06  Refuse claims when the clock moved back   [SOL] [T1]
Goal:   A date earlier than the last claim pays nothing and says so.
Read:   src/app/daily.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily back: an earlier date is refused". 2. Return clockBack when today is less than lastDay. 3. Compare the YYYY-MM-DD strings directly. 4. Add a case showing the claim works again on the day after lastDay.
Check:  npm run test:one -- "daily back: an"
Expect: 1 pass, 0 fail
If stuck: Do not move lastDay backwards to forgive the player; the claim simply waits until the date catches up.

### P082.07  Write the pure claim function   [SOL] [T1]
Goal:   claim adds today's coins and updates lastDay, streakDay and claims in a new save.
Read:   src/app/daily.ts, src/app/save.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily claim: day 1 adds 100 coins". 2. Add claim(save, today) returning a union of paid with save and coins, or refused. 3. Raise claims by one and set lastDay and streakDay. 4. Leave every other save field untouched.
Check:  npm run test:one -- "daily claim: day 1"
Expect: 1 pass, 0 fail
If stuck: Return a new save object; never edit the one passed in.

### P082.08  Block a second claim the same day   [SOL] [T1]
Goal:   Claiming twice on one day pays only once.
Read:   src/app/daily.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily double: the second claim pays nothing". 2. Claim once, then claim again with the returned save and the same day. 3. Expect refused and unchanged coins. 4. Add a case showing the next day pays day 2.
Check:  npm run test:one -- "daily double: the"
Expect: 1 pass, 0 fail
If stuck: The guard belongs in claim itself, not only in the screen, because a double tap can reach it twice.

### P082.09  Write the claim to storage and award medals   [SOL] [T1]
Goal:   A claim is saved at once and counts toward the Saat Din and Tees Din medals.
Read:   src/app/daily.ts, src/app/save.ts, src/app/medals.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily persist: a reload shows the claim" with in-memory storage, also earning roz_7 on claim seven. 2. Add claimAndSave(storage, save, today) using the existing save write. 3. Call awardClaim from medals.ts before writing, so coins and date land together. 4. Do not write when the claim is refused.
Check:  npm run test:one -- "daily persist: a"
Expect: 1 pass, 0 fail
If stuck: The save write is debounced; flush it at once for a claim.

### P082.10  Add the daily screen words   [SOL] [T1]
Goal:   Every word on the daily screen has Hinglish, Hindi and English text.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, test/app/daily.test.ts
Do:     1. Write the test "daily words: four keys in three languages". 2. Add daily.collect, daily.done, daily.clock and daily.day, each Hinglish, Hindi, English. 3. Write daily.clock as: the phone date looks wrong, please correct it. 4. Keep each line short enough to fit one button or box.
Check:  npm run test:one -- "daily words: four keys"
Expect: 1 pass, 0 fail
If stuck: menu.daily already exists, so do not add a second title key.

### P082.11  Lay out the seven boxes   [SOL] [T1]
Goal:   dailyBoxes returns three, three and one wide box inside the list area of the screen.
Read:   design/daily.json, design/screens.json
Change: src/app/daily-screen.ts, test/app/daily.test.ts
Do:     1. Write the test "daily boxes: seven boxes stay inside the list". 2. Add dailyBoxes(rect) returning seven rectangles. 3. Use two rows of three and one full-width row. 4. Keep an even gap and no overlap.
Check:  npm run test:one -- "daily boxes: seven"
Expect: 1 pass, 0 fail
If stuck: The list box starts at x 40, y 240 and is 640 wide by 520 tall in the 720 by 1280 space.

### P082.12  Draw the screen from the design list   [SOL] [T5]
Goal:   The daily screen shows the title, seven labelled boxes, the collect button and Back.
Read:   src/app/daily-screen.ts, src/web/main.ts, design/screens.json
Change: src/app/daily-screen.ts, src/web/main.ts, test/app/daily.test.ts
Do:     1. Draw screen id daily with the existing screen routine. 2. Fill the list element with dailyBoxes, each showing day number and coins. 3. Register the screen in main.ts so the home daily button opens it and Back returns. 4. Use string keys for every word.
Check:  LOOK: run npm run build, open out/sher-choti.html, open Roz Ka Inaam from home, and see seven boxes.
Expect: seven boxes show 100 up to 700
If stuck: After day 7 is claimed all seven stay ticked until the next day.

### P082.13  Make today's box pulse   [SOL] [T5]
Goal:   The box that can be claimed now gently grows and shrinks.
Read:   src/app/daily-screen.ts
Change: src/app/daily-screen.ts, src/web/main.ts, test/app/daily.test.ts
Do:     1. Scale the ready box between 100 and 106 percent once a second. 2. Use the frame time passed to the draw call. 3. Do not pulse when status is claimed or clockBack. 4. Draw the pulsing box last so it sits on top of its neighbours.
Check:  LOOK: open out/sher-choti.html after npm run build, open the daily screen, and see only day 1 pulsing.
Expect: one box pulses and the other six stay still
If stuck: Drive the pulse from the time argument, not from a new timer, or the timer keeps running after the screen has been closed.

### P082.14  Choose the button's state from status   [SOL] [T1]
Goal:   The button reads collect, done or the clock warning to match the status.
Read:   src/app/daily.ts, src/app/daily-screen.ts
Change: src/app/daily-screen.ts, test/app/daily.test.ts
Do:     1. Write the test "daily button: claimed status disables collect". 2. Add buttonFor(status, busy) returning label key and enabled. 3. Enable it only when status is ready and not busy. 4. Cover all three status kinds with an exhaustive switch.
Check:  npm run test:one -- "daily button: claimed"
Expect: 1 pass, 0 fail
If stuck: clockBack shows the warning and stays disabled, so the player knows why nothing happens when tapped.

### P082.15  Claim when the button is tapped   [SOL] [T5]
Goal:   Tapping collect adds coins, saves and ticks the box at once.
Read:   src/app/daily-screen.ts, src/app/daily.ts, src/web/main.ts
Change: src/app/daily-screen.ts, src/web/main.ts, test/app/daily.test.ts
Do:     1. Route the collect button to claimAndSave with today from clock.ts and the storage main.ts provides. 2. Play the coin sound when paid. 3. Redraw with the new save. 4. Read today again at tap time, not when the screen opened.
Check:  LOOK: npm run build, tap collect: the box ticks and the button reads done; Back shows home coins up by 100.
Expect: the box is ticked and the button reads done
If stuck: If the screen stays open past midnight, the status must be worked out again.

### P082.16  Badge the home button when unclaimed   [SOL] [T1]
Goal:   The home daily badge shows only while statusFor says today's reward is ready.
Read:   src/app/home.ts, src/app/daily.ts, test/app/home.test.ts
Change: src/app/home.ts, test/app/home.test.ts
Do:     1. Write the test "home badge: follows daily status" for ready, claimed and clock moved back. 2. Set dailyBadge from statusFor instead of comparing lastDay by hand. 3. Keep the existing daily badge test passing and draw nothing new.
Check:  npm run test:one -- "home badge: follows daily"
Expect: 1 pass, 0 fail
If stuck: Phase 20 already draws the dot from dailyBadge, so only its condition changes.

### P082.17  Give the server claim a typed result   [ASTRA] [T1]
Goal:   net.claimDaily returns paid with coins, already, or offline, and the fake can be set to each.
Read:   src/platform/net.ts
Change: src/platform/net.ts, test/app/daily.test.ts, test/app/platform.test.ts
Do:     1. Write the test "daily net: the offline fake answers offline". 2. Change claimDaily to return that three-member union, keeping the other calls unchanged. 3. Let the fake take the answer it should give. 4. Real server calls arrive in phase 88.
Check:  npm run test:one -- "daily net: the"
Expect: 1 pass, 0 fail
If stuck: Phase 10 fakes live in net.ts too; update offlineNet and scriptedNet so the type check stays clean.

### P082.18  Claim online with an offline fallback   [ASTRA] [T1]
Goal:   claimDaily flow uses the server's coins when online and the phone rule otherwise.
Read:   src/app/daily.ts, src/platform/net.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily online: the server amount wins", also checking an offline answer pays by the phone rule. 2. Add claimToday(save, today, net): run the phone check first, then ask the server. 3. On paid use the server coins and set streakDay to the day with that amount. 4. On offline use claim().
Check:  npm run test:one -- "daily online: the"
Expect: 1 pass, 0 fail
If stuck: The seven amounts are all different, so coins identify the day.

### P082.19  Treat a slow server as offline   [ASTRA] [T1]
Goal:   The claim falls back after three seconds and never hangs the screen.
Read:   src/app/daily.ts, src/platform/net.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily slow: falls back after the timeout" with a fake timer. 2. Pass a sleep function into claimToday. 3. Race the server call against three seconds. 4. Ignore any answer that arrives later.
Check:  npm run test:one -- "daily slow: falls"
Expect: 1 pass, 0 fail
If stuck: A late paid answer must not add coins a second time; the sync step will record the claim later.

### P082.20  Reconcile when the server says already claimed   [ASTRA] [T1]
Goal:   If the server already paid today, the phone marks today claimed and adds no coins.
Read:   src/app/daily.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily already: no coins and today is marked". 2. On already, set lastDay to today. 3. Leave coins, streakDay and claims unchanged. 4. Return refused so the screen shows done.
Check:  npm run test:one -- "daily already: no"
Expect: 1 pass, 0 fail
If stuck: This happens after a reinstall or on a second phone; paying here would pay the same day twice.

### P082.21  Remember an offline claim for later   [ASTRA] [T1]
Goal:   The save holds daily.unsentDay, null by default, and the format document lists it.
Read:   src/app/save.ts, docs/SAVE_FORMAT.md, test/app/daily.test.ts
Change: src/app/save.ts, docs/SAVE_FORMAT.md, test/app/daily.test.ts
Do:     1. Write the test "daily unsent: old saves load with null", also reading SAVE_FORMAT.md for unsentDay. 2. Add daily.unsentDay as text or null, null in newSave. 3. In validate keep only a YYYY-MM-DD text, else null; keep the save version unchanged. 4. Add the field to the daily row in docs/SAVE_FORMAT.md.
Check:  npm run test:one -- "daily unsent: old saves"
Expect: 1 pass, 0 fail
If stuck: validate fills the field for old saves, so no migration step is needed.

### P082.22  Send today's offline claim on reconnect   [ASTRA] [T1]
Goal:   An offline claim is remembered and sent the same day, without paying the phone again.
Read:   src/app/daily.ts, src/platform/net.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily sync: reconnect adds no coins", also checking an offline claim sets unsentDay. 2. Set unsentDay on an offline claim in claimToday and clear it on any server answer. 3. Add syncDaily(save, today, net) calling the server only when unsentDay equals today. 4. Clear unsentDay on paid or already, and drop one older than today without calling.
Check:  npm run test:one -- "daily sync: reconnect"
Expect: 1 pass, 0 fail
If stuck: Never add the returned coins here, because the phone already paid them when the claim was made offline earlier that day.

### P082.23  Use the online flow from the screen   [SOL] [T1]
Goal:   The collect button uses claimToday while busy, and sync runs at start and on reconnect.
Read:   src/app/daily-screen.ts, src/web/main.ts, src/app/daily.ts
Change: src/app/daily-screen.ts, src/web/main.ts, test/app/daily.test.ts
Do:     1. Write the test "daily wiring: screen claims online", reading both files for claimToday, awardClaim and syncDaily. 2. Call claimToday from the button with busy true, ignoring taps until it returns. 3. Run the medal hook and write the returned save at once, without blocking drawing. 4. In main.ts run syncDaily at start and on the window online event.
Check:  npm run test:one -- "daily wiring: screen claims"
Expect: 1 pass, 0 fail
If stuck: Only src/web may touch window, so put the online listener in main.ts.

### P082.24  Check the whole daily flow by hand   [SOL] [T5]
Goal:   In the built page a claim survives reload, and a future claim date shows the clock warning.
Read:   src/app/daily.ts, src/app/daily-screen.ts
Change: src/app/daily-screen.ts
Do:     1. Build, open the page with the network off, and claim. 2. Reload and confirm the box stays ticked. 3. In browser storage set daily.lastDay to next year and reload. 4. Fix only layout or text faults, then clear the test save.
Check:  LOOK: npm run build, claim, reload: still ticked; set lastDay to next year, reload: warning shows, collect disabled.
Expect: a ticked box after reload, then the clock warning
If stuck: Clear the edited save afterwards so later checks start clean.

### P082.25  Phase gate: confirm phase 82 is complete   [SOL] [T2]
Goal:   Every success line of phase 82 points at code or a test, and tasks.md says Converged.
Read:   specs/P082/spec.md, specs/P082/tasks.md
Change: specs/P082/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, mark the phase Converged with today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

### P082.27  Verify all daily status translations against the offline data export   [SOL] [T1]
Goal:   Ship all daily translations in the exported design.
Read:   design/data.json
Change: design/data.json
Do:     Verify the daily day, collect and error rows in all languages against the data export.
Check:  npm run validate
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P082.26  Verify the daily wallet on disk before publishing the reward   [SOL] [T1]
Goal:   Prevent a late claim from replacing an updated wallet.
Read:   src/platform/storage.ts, test/app/storage.test.ts
Change: src/platform/storage.ts, test/app/storage.test.ts
Do:     Verify both save slots, old balances and current player before publishing the claim.
Check:  npm run test:one -- "storage: daily wallet"
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P082.28  Show the live wallet over the Kashmir campaign scenery   [SOL] [T1]
Goal:   See the credited balance without leaving the screen.
Read:   src/app/daily-screen.ts, src/web/main.ts, test/app/daily-wallet.test.ts
Change: src/app/daily-screen.ts, src/web/main.ts, test/app/daily-wallet.test.ts
Do:     Use the campaign backdrop and match the home wallet formatting.
Check:  npm run test:one -- "daily wallet: show"
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P082.29  Refresh the claimed screen and home badge at Indian midnight   [SOL] [T1]
Goal:   Refresh the day boundary while the page is open or after returning to the game.
Read:   src/platform/clock.ts, src/web/main.ts, test/app/daily-wallet.test.ts
Change: src/platform/clock.ts, src/web/main.ts, test/app/daily-wallet.test.ts
Do:     Recalculate the exact next IST midnight when returning, and pause the timer while hidden.
Check:  npm run test:one -- "daily midnight: update once"
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P082.30  Show a recoverable failure when the reward cannot be saved   [SOL] [T1]
Goal:   Keep a failed write available to retry without an award sound.
Read:   src/app/daily-screen.ts, test/app/daily-wallet.test.ts
Change: src/app/daily-screen.ts, test/app/daily-wallet.test.ts
Do:     Simulate a failed write, check the translated notice and retry.
Check:  npm run test:one -- "daily wallet: refused"
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P082.31  Protect pending claims from repeated taps and show the response   [SOL] [T1]
Goal:   Accept one response when the player taps multiple times.
Read:   src/app/daily-screen.ts, test/app/daily-wallet.test.ts
Change: src/app/daily-screen.ts, test/app/daily-wallet.test.ts
Do:     Display pending state until one request completes.
Check:  npm run test:one -- "daily request: one"
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P082.32  Verify saved profiles and resets with a pending reward date   [SOL] [T1]
Goal:   Preserve profile compatibility and clear a pending day only on reset or invalid input.
Read:   test/app/save.test.ts, test/app/settings.test.ts
Change: test/app/save.test.ts, test/app/settings.test.ts
Do:     Load the old format, repair invalid dates and check fresh and reset profiles.
Check:  node --test --test-name-pattern="fresh v2|save validate: medals|decode preserves populated|settings reset: keeps" test/app/save.test.ts test/app/settings.test.ts
Expect: All four cases pass
If stuck: Keep the same indicators in both game views.

### P082.33  Preserve raw legacy profiles alongside the pending-day default   [SOL] [T1]
Goal:   Prove the date appears only on the loaded profile.
Read:   test/app/save.test.ts
Change: test/app/save.test.ts
Do:     Check the old samples against the expected profile and original disk text.
Check:  npm run test:one -- "save samples: all"
Expect: One group passes
If stuck: Keep the same indicators in both game views.

### P082.34  Use the in-game kit terminology in transaction notes   [SOL] [T1]
Goal:   Describe shop and daily state updates in the allowed gameplay vocabulary.
Read:   src/platform/storage.ts, src/web/main.ts
Change: src/platform/storage.ts, src/web/main.ts
Do:     Clarify the stale response comments, then recheck the source rules.
Check:  node tools/constitution-check.ts
Expect: Constitution checks pass
If stuck: Keep the same indicators in both game views.

## Verification

- test/app/daily.test.ts covers the IST boundary, all seven amounts, missed days, wraparound, rollback, duplicate taps, reconciliation and the three-second timeout. test/app/daily-wallet.test.ts covers suspension at midnight, retrying a failed write, and multiple taps on one pending claim.
- Checked the built HTML with Chromium at 360 × 640, with the single page supplied locally and the network disabled. The first reward took 950 to 1,050 and stayed claimed on reload. Crossing 18:30 UTC enabled 150. Moving the saved date ahead left the balance at 1,200.
- Resuming a six-claim profile after a gap paid 700 plus the 200-coin medal once. Reload and reconnect left 2,100. The next day paid 100. All seven boxes were ticked after day seven.
- The running adapter is offline. Tests inject the server replies. Live server setup is outside this phase.
