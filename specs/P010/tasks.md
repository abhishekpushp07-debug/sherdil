Converged 2026-12-22

# P010 Platform seams: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P010.01 [SOL] [T1] Define storage with a memory version
- [x] P010.02 [SOL] [T1] Add the browser storage version
- [x] P010.03 [SOL] [T1] Fall back to memory when storage fails
- [x] P010.04 [SOL] [T1] Make the prototype use platform storage
- [x] P010.05 [SOL] [T1] Define haptics with a silent version
- [x] P010.06 [SOL] [T1] Add the vibrate version
- [x] P010.07 [SOL] [T1] Respect the vibration switch and errors
- [x] P010.08 [SOL] [T1] Define the ad interface and fake timer
- [x] P010.09 [SOL] [T1] Make the fake rewarded ad answer
- [x] P010.10 [SOL] [T1] Make the fake interstitial finish
- [x] P010.11 [SOL] [T1] Block a second ad while one shows
- [x] P010.12 [ASTRA] [T5] Define the five server calls
- [x] P010.13 [SOL] [T1] Add the offline server fake
- [x] P010.14 [SOL] [T1] Add a scripted server fake for tests
- [x] P010.15 [SOL] [T1] Work out today in India time
- [x] P010.16 [SOL] [T1] Test the midnight and year edges
- [x] P010.17 [SOL] [T1] Add the clock with monotonic time
- [x] P010.18 [SOL] [T1] Pick implementations in one place
- [x] P010.19 [SOL] [T1] Make the platform work with nothing
- [x] P010.20 [SOL] [T1] Give tests one fake platform
- [x] P010.21 [ASTRA] [T1] Forbid phone access outside platform and render
- [x] P010.22 [SOL] [T1] Avoid false alarms in the fence rule
- [x] P010.23 [SOL] [T1] Run the house check on the whole project (repaired)
- [x] P010.24 [SOL] [T5] Try the prototype in a real browser
- [x] P010.25 [SOL] [T2] Phase gate: converge phase 10

### P010.01  Define storage with a memory version   [SOL] [T1]
Goal:   A Storage type with get, set and remove exists, with a version that keeps values in memory.
Read:   docs/ARCHITECTURE.md, docs/SAVE_FORMAT.md
Change: src/platform/storage.ts, test/app/storage.test.ts
Do:     1. Write the test "storage: memory keeps a value". 2. Add type Storage with get, set and remove on string keys. 3. Add memoryStorage that keeps values in a Map. 4. Return null for a missing key and after remove.
Check:  npm run test:one -- "storage: memory keeps a value"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Use a plain object with functions, because the house rules allow no classes.

### P010.02  Add the browser storage version   [SOL] [T1]
Goal:   browserStorage saves through a localStorage-like object handed to it.
Read:   src/platform/storage.ts
Change: src/platform/storage.ts, test/app/storage.test.ts
Do:     1. Write the test "storage: browser writes through". 2. Add browserStorage that takes the underlying store as an argument. 3. Map get, set and remove to getItem, setItem and removeItem. 4. Test with a fake object that records each call. 5. Keep every function synchronous, the same shape as the memory version.
Check:  npm run test:one -- "storage: browser writes through"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Tests run without a browser, so never read localStorage inside the test.

### P010.03  Fall back to memory when storage fails   [SOL] [T1]
Goal:   If the browser refuses to store, the game keeps the value in memory and carries on.
Read:   src/platform/storage.ts
Change: src/platform/storage.ts, test/app/storage.test.ts
Do:     1. Write the test "storage: falls back when the store throws". 2. Catch errors from getItem, setItem and removeItem. 3. Keep a memory copy of every write and read it when the store fails. 4. Report through a field whether saving is really persistent.
Check:  npm run test:one -- "storage: falls back when the store throws"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Private browsing and a full disk both throw on write, not only on read.

### P010.04  Make the prototype use platform storage   [SOL] [T1]
Goal:   The browser game loads and saves only through the storage module, under the same key as before.
Read:   src/web/main.ts, src/platform/storage.ts
Change: src/web/main.ts, src/platform/storage.ts, test/app/storage.test.ts
Do:     1. Write the test "storage: the prototype uses platform storage": a throwing window getter is safe, and main.ts has no localStorage call. 2. Add safeStorage(win) in storage.ts that builds browser storage and survives that throw. 3. Replace both direct localStorage calls in main.ts, keeping the key sher-choti-save-v1. 4. Run npm run typecheck and npm run build as well.
Check:  npm run test:one -- "storage: the prototype uses"
Expect: 1 pass, 0 fail
If stuck: In some browsers merely reading window.localStorage throws an error, so guard that first access as well as each later call.

### P010.05  Define haptics with a silent version   [SOL] [T1]
Goal:   A Haptics type with named buzzes exists, with a version that does nothing.
Read:   docs/ARCHITECTURE.md
Change: src/platform/haptics.ts, test/app/haptics.test.ts
Do:     1. Write the test "haptics: silent version does nothing". 2. Add a Buzz union of tap, hurt and boom. 3. Add type Haptics with buzz and setEnabled. 4. Add noHaptics whose functions are safe to call. 5. Run npm run typecheck so the union and type compile cleanly.
Check:  npm run test:one -- "haptics: silent version does nothing"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Keep the names about game moments, not about milliseconds.

### P010.06  Add the vibrate version   [SOL] [T1]
Goal:   webHaptics turns each buzz into a short vibration through an injected function.
Read:   src/platform/haptics.ts
Change: src/platform/haptics.ts, test/app/haptics.test.ts
Do:     1. Write the test "haptics: vibrate sends a length". 2. Add webHaptics that takes a vibrate function as an argument. 3. Use a table: tap 10, hurt 40, boom 70 milliseconds. 4. Test each kind with a fake that records the lengths. 5. Keep the lengths in one table so later phases can tune them.
Check:  npm run test:one -- "haptics: vibrate sends a length"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Some browsers have no vibrate at all, so the argument may be missing.

### P010.07  Respect the vibration switch and errors   [SOL] [T1]
Goal:   Vibration stops when switched off and never crashes the game.
Read:   src/platform/haptics.ts
Change: src/platform/haptics.ts, test/app/haptics.test.ts
Do:     1. Write the test "haptics: off means silent": off, on again, and a vibrate function that throws. 2. Make setEnabled false stop all later buzzes. 3. Catch errors thrown by the vibrate function. 4. Use noHaptics when no vibrate function exists. 5. Test that switching it on again restores the buzz.
Check:  npm run test:one -- "haptics: off means silent"
Expect: the named test is listed as passing, with 0 fail.
If stuck: navigator.vibrate must be called on navigator, so bind it to navigator before passing the function on.

### P010.08  Define the ad interface and fake timer   [SOL] [T1]
Goal:   An Ads type with three functions exists and its fake waits one second in development.
Read:   design/screens.json, docs/ARCHITECTURE.md
Change: src/platform/ads.ts, test/app/ads.test.ts
Do:     1. Write the test "ads: fake waits before resolving". 2. Add type Ads with showRewarded, showInterstitial and isReady. 3. Add fakeAds that takes a wait function, defaulting to a 1000 ms timer. 4. Test with a wait function that records 1000 and resolves at once.
Check:  npm run test:one -- "ads: fake waits before resolving"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Never wait a real second in a test.

### P010.09  Make the fake rewarded ad answer   [SOL] [T1]
Goal:   The fake rewarded ad says whether the player earned the reward.
Read:   src/platform/ads.ts
Change: src/platform/ads.ts, test/app/ads.test.ts
Do:     1. Write the test "ads: rewarded gives a result". 2. Return a union with kind earned, closed or unavailable. 3. Let fakeAds take the outcome to return, defaulting to earned. 4. Test all three outcomes. 5. Have the outcome chosen when the fake is created, not by chance.
Check:  npm run test:one -- "ads: rewarded gives a result"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Only earned may ever pay the player, so callers must switch on the kind.

### P010.10  Make the fake interstitial finish   [SOL] [T1]
Goal:   The fake full screen ad resolves with shown or unavailable.
Read:   src/platform/ads.ts
Change: src/platform/ads.ts, test/app/ads.test.ts
Do:     1. Write the test "ads: interstitial resolves" for both shown and unavailable. 2. Return a union with kind shown or unavailable. 3. Count how many were shown, for later tests of the frequency rule. 4. Do not add timing rules such as one in three here. 5. Let the test choose unavailable, to copy a phone with no network.
Check:  npm run test:one -- "ads: interstitial resolves"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The frequency rules belong to the app layer, not the platform.

### P010.11  Block a second ad while one shows   [SOL] [T1]
Goal:   isReady is false while an ad is showing and a second request is refused.
Read:   src/platform/ads.ts
Change: src/platform/ads.ts, test/app/ads.test.ts
Do:     1. Write the test "ads: busy means not ready". 2. Mark the fake busy until its wait ends. 3. Return unavailable for a second request while busy. 4. Clear the busy mark even if the wait fails. 5. Test that a request after the first one finishes succeeds again.
Check:  npm run test:one -- "ads: busy means not ready"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Two quick taps must never earn two rewards.

### P010.12  Define the five server calls   [ASTRA] [T5]
Goal:   A Net type lists savePut, loadSave, submitScore, topScores and claimDaily, each returning ok, offline or refused.
Read:   docs/DATABASE.md, server/schema.sql
Change: src/platform/net.ts, test/app/net.test.ts
Do:     1. Write the test "net: result kinds are covered" for a small function that names each kind. 2. Add type Net with savePut, loadSave, submitScore, topScores and claimDaily. 3. Return a union of ok with data, offline or refused with a reason. 4. Run npm run typecheck.
Check:  LOOK: run npm run typecheck, then open src/platform/net.ts; Net has five calls with the three-kind result.
Expect: Exit code 0 and five calls.
If stuck: A stale save is a normal ok answer with a negative version, not an error.

### P010.13  Add the offline server fake   [SOL] [T1]
Goal:   offlineNet answers every one of the five calls with offline and never throws.
Read:   src/platform/net.ts
Change: src/platform/net.ts, test/app/net.test.ts
Do:     1. Write the test "net: offline answers all five". 2. Add offlineNet implementing Net. 3. Make every call resolve to kind offline. 4. Test all five in one test. 5. Write each argument and return type beside its call in the file.
Check:  npm run test:one -- "net: offline answers all five"
Expect: the named test is listed as passing, with 0 fail.
If stuck: A stale save is a normal ok answer with a negative version, not an error, because the app merges and retries.

### P010.14  Add a scripted server fake for tests   [SOL] [T1]
Goal:   A second fake records each call and returns answers the test chooses.
Read:   src/platform/net.ts
Change: src/platform/net.ts, test/app/net.test.ts
Do:     1. Write the test "net: scripted fake records calls". 2. Add scriptedNet that takes optional answers for each call. 3. Record the call name and arguments in a list. 4. Answer offline for any call with no chosen answer. 5. Keep each body to one line so the file stays easy to read.
Check:  npm run test:one -- "net: scripted fake records calls"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Keep it free of network code so tests stay instant.

### P010.15  Work out today in India time   [SOL] [T1]
Goal:   todayIst turns a moment in milliseconds into the Indian calendar date.
Read:   docs/ARCHITECTURE.md
Change: src/platform/clock.ts, test/app/clock.test.ts
Do:     1. Write the test "clock: India date". 2. Add todayIst(ms) returning year, month and day as YYYY-MM-DD text. 3. Shift by five hours thirty minutes and read the UTC fields. 4. Test one moment at noon UTC.
Check:  npm run test:one -- "clock: India date"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Reading local date fields would follow the phone setting instead of India.

### P010.16  Test the midnight and year edges   [SOL] [T1]
Goal:   The India date changes at 18:30 UTC, including across months and years.
Read:   src/platform/clock.ts, test/app/clock.test.ts
Change: src/platform/clock.ts, test/app/clock.test.ts
Do:     1. Write the test "clock: India midnight". 2. Test one millisecond before and at 18:30 UTC. 3. Test the last evening of December. 4. Test 28 February in a leap year and fix any failure. 5. Run the same test with a second moment in the morning.
Check:  npm run test:one -- "clock: India midnight"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Build test moments with Date.UTC so the machine time zone cannot change the result.

### P010.17  Add the clock with monotonic time   [SOL] [T1]
Goal:   A Clock type gives today and a timer value that never goes backwards.
Read:   src/platform/clock.ts
Change: src/platform/clock.ts, test/app/clock.test.ts
Do:     1. Write the test "clock: now never goes back", also checking today from the injected wall time. 2. Add type Clock with today and now. 3. Build systemClock from injected wall and timer functions. 4. Keep the largest timer value seen and return that if a smaller one arrives.
Check:  npm run test:one -- "clock: now never goes back"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Wall time can jump when the player changes it, so now must use the timer.

### P010.18  Pick implementations in one place   [SOL] [T1]
Goal:   createPlatform returns all parts, using browser versions when the browser offers them.
Read:   src/platform/storage.ts, src/platform/haptics.ts, src/platform/ads.ts
Change: src/platform/index.ts, test/app/platform.test.ts
Do:     1. Write the test "platform: picks browser parts": a fake localStorage receives a write and a fake vibrate is called. 2. Add type Platform holding storage, haptics, ads, net and clock. 3. Add createPlatform taking an object that may hold localStorage and vibrate. 4. Use offlineNet and fakeAds for now.
Check:  npm run test:one -- "platform: picks browser parts"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Pass the environment in, so the test does not need a real window.

### P010.19  Make the platform work with nothing   [SOL] [T1]
Goal:   With no browser features at all, createPlatform still returns working parts.
Read:   src/platform/index.ts, test/app/platform.test.ts
Change: src/platform/index.ts, test/app/platform.test.ts
Do:     1. Write the test "platform: works headless". 2. Pass an empty environment. 3. Expect memory storage, silent haptics and a working clock. 4. Add browserPlatform, which reads the real globals safely, for the app to call. 5. Test with fake browser objects and check that saving reaches them.
Check:  npm run test:one -- "platform: works headless"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Check typeof before touching a global that may not exist.

### P010.20  Give tests one fake platform   [SOL] [T1]
Goal:   A test helper builds a full platform of fakes that later app tests can share.
Read:   src/platform/index.ts, src/platform/net.ts, src/platform/ads.ts
Change: test/app/fakes.ts, test/app/platform.test.ts
Do:     1. Write the test "platform: fake parts are usable". 2. Add fakePlatform with memory storage, silent haptics, instant ads, scripted net and a settable clock. 3. Round trip a value, show an ad and call the server once.
Check:  npm run test:one -- "platform: fake parts are usable"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Name the file without test in it, so it is not run as a test.

### P010.21  Forbid phone access outside platform and render   [ASTRA] [T1]
Goal:   The house check fails when other source files touch window, document, localStorage or navigator.
Read:   tools/constitution-check.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: phone access is fenced". 2. Add a rule for those four words in src, except src/platform and src/render. 3. List src/web/main.ts as the one temporary exception, with a comment. 4. Export the check for one file if it is not already exported.
Check:  npm run test:one -- "constitution: phone access is fenced"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The prototype still needs document until phases 11 to 30 replace it.

### P010.22  Avoid false alarms in the fence rule   [SOL] [T1]
Goal:   Words inside comments or quoted text do not trigger the rule, and real use still does.
Read:   tools/constitution-check.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: comments are ignored". 2. Strip comments and quoted text before matching whole words. 3. Test a comment, a string and a property named windowSize. 4. Test that window.innerWidth is still reported. 5. Print file, line and word for each hit, like the other rules.
Check:  npm run test:one -- "constitution: comments are ignored"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Code inside a template placeholder is real code, so do not strip it.

### P010.23  Run the house check on the whole project   [SOL] [T1]
Goal:   npm run check passes on the project with the new fence rule.
Read:   tools/constitution-check.ts, package.json
Change: tools/constitution-check.ts, src/web/valley.ts, src/platform/valleySurface.ts
Do:     1. Run npm run check. 2. Move any phone access it finds behind the platform modules, stopping if that needs other files. 3. Name the file and line for anything left. 4. Change no other rule in this file.
Check:  npm run check
Expect: it ends with no violations and exit code 0.
If stuck: Do not add more exceptions to make it pass.

### P010.24  Try the prototype in a real browser   [SOL] [T5]
Goal:   The built game still plays, saves stars and survives a reload.
Read:   docs/ARCHITECTURE.md
Change: docs/ARCHITECTURE.md
Do:     1. Run npm run build and open out/sher-choti.html. 2. Win or lose one mission, reload, and confirm earlier stars remain. 3. Add a short table of the five platform parts to docs/ARCHITECTURE.md. 4. State that ads and server are fakes for now.
Check:  LOOK: open out/sher-choti.html, win mission 1 and reload for the same stars; open docs/ARCHITECTURE.md for the parts table.
Expect: Stars remain after reload and the table lists five parts.
If stuck: Stars are saved only on a win with a new best, so win mission 1 to test.

### P010.25  Phase gate: converge phase 10   [SOL] [T2]
Goal:   Every success line of this phase points at real code or a test, and the phase file is marked Converged.
Read:   specs/P010/spec.md, specs/P010/tasks.md, docs/TESTING.md
Change: specs/P010/tasks.md
Do:     1. Walk the success list in spec.md and point at the code or test for each line. 2. Append any missing work as new lines at the end of tasks.md without editing old lines. 3. Mark the phase Converged with the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not mark it Converged while any success line still has nothing to point at.

## Phase evidence

- Five replaceable parts are composed in `src/platform/index.ts`. The headless and fake-platform cases in `test/app/platform.test.ts` exercise them with and without browser support.
- The Mission 1 win and reload in `docs/ARCHITECTURE.md` kept the new three-star result. Storage tests cover denied access, quota failure, backup recovery and stale writes.
- `test/app/constitution.test.ts` covers real code, quoted text and nested template expressions. The new rule identified three calls in the valley shell. They now reside in `src/platform/valleySurface.ts`. Only the planned main entry point exception remains.
- India midnight, year rollover and leap day are exercised in `test/app/clock.test.ts`. The separate timer never moves backwards.
