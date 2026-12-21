# P091 Android: behaving like an app: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P091.01 [ASTRA] [T5] Add the Preferences, App and Haptics plugins
- [ ] P091.02 [SOL] [T1] Make the storage interface answer with promises
- [ ] P091.03 [SOL] [T1] Write the Preferences storage behind the interface
- [ ] P091.04 [ASTRA] [T1] Move the old localStorage save across once
- [ ] P091.05 [ASTRA] [T1] Prove the move is safe to repeat
- [ ] P091.06 [SOL] [T1] Pick Android storage at start-up
- [ ] P091.07 [SOL] [T1] Decide what Back does on each screen
- [ ] P091.08 [SOL] [T1] Block Back where leaving would break things
- [ ] P091.09 [SOL] [T1] Add the shell interface for phone events
- [ ] P091.10 [SOL] [T1] Write the Android shell with the App plugin
- [ ] P091.11 [SOL] [T1] Connect Back to the screen stack and pause
- [ ] P091.12 [SOL] [T1] Pause the mission when the app goes away
- [ ] P091.13 [SOL] [T1] Mute all sound while the app is away
- [ ] P091.14 [ASTRA] [T1] Hide the system bars for full screen
- [ ] P091.15 [SOL] [T1] Let the page draw under the notch
- [ ] P091.16 [SOL] [T1] Keep buttons clear of notch insets
- [ ] P091.17 [SOL] [T1] Decide when the screen must stay lit
- [ ] P091.18 [ASTRA] [T5] Keep the screen on with a tiny native plugin
- [ ] P091.19 [SOL] [T1] Vibrate through the haptics plugin
- [ ] P091.20 [SOL] [T1] Honour the vibration switch on Android
- [ ] P091.21 [SOL] [T1] Lock the screen upright
- [ ] P091.22 [SOL] [T1] Colour the status bar to match the game
- [ ] P091.23 [SOL] [T1] Fix web view text zoom at 100 percent
- [ ] P091.24 [YOU] [T5] Write the device check list and run it
- [ ] P091.25 [SOL] [T2] Phase gate: converge and tick the success list

### P091.01  Add the Preferences, App and Haptics plugins   [ASTRA] [T5]
Goal:   The three official Capacitor plugins are installed at the same major as the core and copied into the Android project.
Read:   package.json, docs/RELEASE.md
Change: package.json, android/capacitor.settings.gradle, android/app/capacitor.build.gradle
Do:     1. Read the installed Capacitor major from package.json before adding anything. 2. Add @capacitor/preferences, @capacitor/app and @capacitor/haptics at that same major, and no other package. 3. Run "npx cap sync android" so the two gradle files list the plugins. 4. Run npm run typecheck once and report any error.
Check:  LOOK: open android/capacitor.settings.gradle and package.json; preferences, app and haptics appear at the core's major.
Expect: all three plugins listed in both files at one major
If stuck: A plugin from a different major installs with a warning and then fails only when the Android build runs.

### P091.02  Make the storage interface answer with promises   [SOL] [T1]
Goal:   A promise form of storage exists, and a preloaded copy of it serves the existing synchronous callers unchanged.
Read:   src/platform/storage.ts
Change: src/platform/storage.ts, test/app/android.test.ts
Do:     1. Write the test "android storage: a saved value comes back after awaiting" using the in-memory store. 2. Add type AsyncStorage with promise get, set and remove, and toAsync(storage) wrapping the existing kind. 3. Add cachedStorage(asyncStore, keys): load those keys, then return a normal Storage that writes through. 4. Catch write errors, keep the existing Storage type unchanged, and test that writes reach the slow store.
Check:  npm run test:one -- "android storage: a saved value"
Expect: 1 pass, 0 fail
If stuck: Changing the existing Storage type would break every caller, so only add beside it.

### P091.03  Write the Preferences storage behind the interface   [SOL] [T1]
Goal:   A Preferences storage reads, writes, removes and lists keys through a client passed in as a value.
Read:   src/platform/storage.ts
Change: src/platform/storage-android.ts, test/app/android.test.ts
Do:     1. Write the test "android preferences: set, get and remove reach the fake client". 2. Make a small fake client that keeps a Map and records each call. 3. Add preferencesStorage(client) returning AsyncStorage and listKeys(client); a missing key gives null. 4. Catch a client error on read and return null, and assert it in the test.
Check:  npm run test:one -- "android preferences: set"
Expect: 1 pass, 0 fail
If stuck: The plugin returns an object with a value field, not the string itself.

### P091.04  Move the old localStorage save across once   [ASTRA] [T1]
Goal:   The first launch of the app copies the old save and its backup into Preferences without losing either.
Read:   src/platform/storage-android.ts, src/platform/storage.ts, docs/SAVE_FORMAT.md
Change: src/platform/migrate-storage.ts, test/app/android.test.ts
Do:     1. Write the test "android migration: old keys are copied when the new store is empty". 2. Add migrateStorage(oldStore, newStore) for sher-choti-save-v1 and sher-choti-save-v1-bak. 3. Copy a key only when the new store has no value for it. 4. Leave the old keys in place so a failed move can run again.
Check:  npm run test:one -- "android migration: old keys"
Expect: 1 pass, 0 fail
If stuck: Deleting the old keys early turns one failed write into a lost save.

### P091.05  Prove the move is safe to repeat   [ASTRA] [T1]
Goal:   Running the move twice, or with a failing write, never replaces newer progress with older data.
Read:   src/platform/migrate-storage.ts
Change: src/platform/migrate-storage.ts, test/app/android.test.ts
Do:     1. Write the test "android migration repeat: a newer save is never overwritten". 2. Add a case where the fake write throws and assert that the old value is still there. 3. Return a result union: moved, nothing, or failed. 4. On failed, keep using the old store for this launch.
Check:  npm run test:one -- "android migration repeat"
Expect: 1 pass, 0 fail
If stuck: A fallback that writes to both stores makes it unclear which one is newer.

### P091.06  Pick Android storage at start-up   [SOL] [T1]
Goal:   One function gives browser storage outside the app, and inside it migrates before preloading Preferences.
Read:   src/platform/index.ts, src/platform/migrate-storage.ts, src/web/main.ts
Change: src/platform/index.ts, src/web/main.ts, test/app/android.test.ts
Do:     1. Write the test "android start: the move finishes before the first load" with fake stores. 2. Add openStore(native, browser, prefs, keys): migrate, then cachedStorage of prefs; browser store when not native or failed. 3. In main.ts await openStore before the first save load and pass it to every store user. 4. Keep all plugin imports inside src/platform.
Check:  npm run test:one -- "android start: the move finishes before the first load"
Expect: 1 pass, 0 fail
If stuck: Loading the save before the move finishes creates a fresh empty save that then wins.

### P091.07  Decide what Back does on each screen   [SOL] [T1]
Goal:   One pure function says whether Back pauses, goes back, leaves the app or does nothing.
Read:   src/app/screens.ts
Change: src/app/back.ts, test/app/android.test.ts
Do:     1. Write the test "android back: hud pauses, pause resumes, home leaves the app". 2. Add backAction(screenId) returning a union with kinds pause, resume, pop, exit and ignore. 3. Map hud to pause, pause to resume, home and title to exit. 4. Map every other ordinary screen to pop.
Check:  npm run test:one -- "android back: hud pauses"
Expect: 1 pass, 0 fail
If stuck: Screen ids must match design/screens.json exactly, or a screen silently falls into pop.

### P091.08  Block Back where leaving would break things   [SOL] [T1]
Goal:   Back never skips the tribute, consent, level-up cards or an open revive offer.
Read:   src/app/back.ts
Change: src/app/back.ts, test/app/android.test.ts
Do:     1. Write the test "android back blocked: tribute, consent and cards ignore the key". 2. Return ignore for tribute, consent and cards, and a new kind refuse for revive. 3. Switch over every screen id: tribute, title, story, home, missions, brief, hud, cards, pause, revive, win, lose. 4. Continue with unlock, shop, medals, records, daily, settings, consent, endless, flag and credits.
Check:  npm run test:one -- "android back blocked"
Expect: 1 pass, 0 fail
If stuck: A default branch hides new screens from the compiler, so list each id instead.

### P091.09  Add the shell interface for phone events   [SOL] [T1]
Goal:   The app can listen for Back and for going away, and can ask to exit, through one small interface.
Read:   src/platform/index.ts
Change: src/platform/shell.ts, test/app/android.test.ts
Do:     1. Write the test "android shell: the browser shell maps Escape to Back". 2. Define Shell with onBack, onActive, exit and keepAwake(on). 3. Add webShell(target) that uses the Escape key and page visibility from a passed target. 4. Make exit and keepAwake do nothing in the browser.
Check:  npm run test:one -- "android shell: the browser"
Expect: 1 pass, 0 fail
If stuck: Tests have no window, so the event target must be passed in, not read globally.

### P091.10  Write the Android shell with the App plugin   [SOL] [T1]
Goal:   Hardware Back, app state and exit reach the same shell interface on Android.
Read:   src/platform/shell.ts, src/platform/index.ts
Change: src/platform/shell-android.ts, src/platform/index.ts, test/app/android.test.ts
Do:     1. Write the test "android plugin shell: a fake back button event calls onBack once". 2. Add androidShell(app) using the backButton and appStateChange listeners of a passed client. 3. Call the client exitApp from exit, and leave keepAwake empty for now. 4. Pick it in index.ts on a native platform.
Check:  npm run test:one -- "android plugin shell"
Expect: 1 pass, 0 fail
If stuck: Adding a backButton listener turns off the default behaviour, so every case must be handled.

### P091.11  Connect Back to the screen stack and pause   [SOL] [T1]
Goal:   The back key reaches the game through one handler registered on the shell, which acts on backAction; the older Escape handler is gone.
Read:   src/app/back.ts, src/platform/shell.ts, src/web/main.ts
Change: src/web/main.ts, test/app/android.test.ts
Do:     1. Write the test "back: main uses one shell handler": read src/web/main.ts as text. 2. Assert it calls shell.onBack( exactly once and holds no "Escape" key listener of its own. 3. Register shell.onBack once at start-up; switch over the backAction kind and call the existing pause, resume, pop or refuse function. 4. Call shell.exit only for the exit kind, and remove the older Escape handler.
Check:  npm run test:one -- "back: main uses one shell handler"
Expect: 1 pass, 0 fail
If stuck: Two listeners make pause open and close in the same press. In the browser, the web shell turns Escape into onBack, so main.ts needs no key listener.

### P091.12  Pause the mission when the app goes away   [SOL] [T1]
Goal:   Going inactive on the hud asks for pause, and main.ts applies that answer from the shell.
Read:   src/app/loop.ts, src/platform/shell.ts, src/web/main.ts
Change: src/app/lifecycle.ts, src/web/main.ts, test/app/android.test.ts
Do:     1. Write the test "android away: going inactive on the hud asks for pause". 2. Add onAway(screenId) returning pause or none. 3. In main.ts call it from shell.onActive when active is false, and never resume on return. 4. In the same test assert main.ts text calls onAway.
Check:  npm run test:one -- "android away: going inactive"
Expect: 1 pass, 0 fail
If stuck: The phase 11 visibility pause may also fire, so pausing twice must be harmless.

### P091.13  Mute all sound while the app is away   [SOL] [T1]
Goal:   Inactive means no sound and active restores only the saved switches, and main.ts applies it.
Read:   src/app/lifecycle.ts, src/audio/music.ts, src/audio/sfx.ts
Change: src/app/lifecycle.ts, src/web/main.ts, test/app/android.test.ts
Do:     1. Write the test "android mute: inactive silences and active restores the saved switches". 2. Add audibleWhen(active, sound, music) returning two booleans. 3. In main.ts apply it to the sound and music switches on each state change, never changing the save. 4. In the same test assert main.ts text calls audibleWhen.
Check:  npm run test:one -- "android mute: inactive"
Expect: 1 pass, 0 fail
If stuck: Restoring both to on ignores a player who had music switched off.

### P091.14  Hide the system bars for full screen   [ASTRA] [T1]
Goal:   MainActivity hides both system bars at start and on focus return, and the check script fails without that.
Read:   android/app/src/main/AndroidManifest.xml, tools/android-check.ts
Change: android/app/src/main/java, tools/android-check.ts
Do:     1. Edit MainActivity.java in this folder to hide system bars with WindowInsetsControllerCompat. 2. Use the behaviour that shows bars briefly on swipe, and hide again in onWindowFocusChanged. 3. Extend tools/android-check.ts to exit 1 if MainActivity.java lacks either call.
Check:  node tools/android-check.ts
Expect: It prints "immersive ok" and exits with code 0.
If stuck: Hiding only in onCreate lets the bars stay after any dialog.

### P091.15  Let the page draw under the notch   [SOL] [T1]
Goal:   The page viewport and the app theme both let the background reach into the camera cut-out.
Read:   tools/build.ts, android/app/src/main/res/values/styles.xml, tools/android-check.ts
Change: tools/build.ts, android/app/src/main/res/values/styles.xml, tools/android-check.ts
Do:     1. Keep viewport-fit=cover in the viewport tag written by the build, adding it if missing. 2. Set windowLayoutInDisplayCutoutMode to shortEdges in the app theme, marked tools:targetApi 28. 3. Add both lines to tools/android-check.ts. 4. Keep the dark background colour behind the canvas.
Check:  node tools/android-check.ts
Expect: It prints "immersive ok" and "cutout ok" and exits with code 0.
If stuck: The cut-out attribute needs the tools namespace in styles.xml, or the build fails.

### P091.16  Keep buttons clear of notch insets   [SOL] [T1]
Goal:   The viewport fit keeps the whole 720 x 1280 picture below a top inset of 80.
Read:   src/app/viewport.ts
Change: src/app/viewport.ts, test/app/android.test.ts, specs/P091/tasks.md
Do:     1. Write the test "android notch: a top inset of 80 moves the whole logical screen below it". 2. Fit 720 x 1280 inside the screen size minus the four insets, only if the test fails. 3. Search src/web/main.ts for the inset argument without editing that file. 4. If main.ts passes no safe-area insets, add one new task line in specs/P091/tasks.md and say so.
Check:  npm run test:one -- "android notch: a top inset"
Expect: 1 pass, 0 fail
If stuck: Insets arrive in CSS pixels, so subtract them before applying the device pixel ratio.

### P091.17  Decide when the screen must stay lit   [SOL] [T1]
Goal:   One pure rule says the screen stays on only while a mission is being played.
Read:   design/screens.json, src/app/lifecycle.ts
Change: src/app/lifecycle.ts, test/app/android.test.ts
Do:     1. Write the test "android awake: only hud and cards keep the screen on". 2. Add keepsScreenOn(screenId, active). 3. Return true for hud and cards while the app is active. 4. Return false for pause, menus, results and every inactive state.
Check:  npm run test:one -- "android awake: only hud"
Expect: 1 pass, 0 fail
If stuck: Leaving pause lit drains a phone that was put down in the middle of a mission.

### P091.18  Keep the screen on with a tiny native plugin   [ASTRA] [T5]
Goal:   A local KeepAwake plugin is registered, and main.ts switches it from keepsScreenOn at every screen change.
Read:   src/platform/shell.ts, src/platform/shell-android.ts, src/app/lifecycle.ts
Change: android/app/src/main/java, src/platform/shell-android.ts, src/web/main.ts
Do:     1. Add a local plugin KeepAwake that sets or clears FLAG_KEEP_SCREEN_ON on the UI thread. 2. Register it in MainActivity before the bridge starts, with no new package. 3. Make the Android shell keepAwake(on) call it, using registerPlugin from @capacitor/core. 4. In main.ts call shell.keepAwake(keepsScreenOn(...)) when the screen or active state changes.
Check:  LOOK: run node tools/apk.ts and search main.ts for keepAwake; the APK builds and one call passes keepsScreenOn.
Expect: app-debug.apk is printed and the call is present
If stuck: Window flags changed off the UI thread crash the app.

### P091.19  Vibrate through the haptics plugin   [SOL] [T1]
Goal:   Android vibration uses the official plugin behind the existing haptics interface.
Read:   src/platform/haptics.ts, src/platform/index.ts
Change: src/platform/haptics-android.ts, src/platform/index.ts, test/app/android.test.ts
Do:     1. Write the test "android haptics: each pulse kind calls the fake plugin once". 2. Add androidHaptics(client) using the @capacitor/haptics client installed earlier in this phase. 3. Map each existing pulse kind to a light, medium or heavy impact. 4. Pick this version in index.ts on a native platform.
Check:  npm run test:one -- "android haptics: each pulse"
Expect: 1 pass, 0 fail
If stuck: The plugin call is asynchronous, so never make the game loop wait for a pulse to finish.

### P091.20  Honour the vibration switch on Android   [SOL] [T1]
Goal:   With vibration switched off the phone never buzzes, and a plugin error never stops the game.
Read:   src/platform/haptics-android.ts, src/platform/index.ts
Change: src/platform/haptics-android.ts, src/platform/index.ts, test/app/android.test.ts
Do:     1. Write the test "android buzz off: a switched-off setting sends nothing to the plugin". 2. Pass an enabled function into the Android haptics and check it on every pulse. 3. Catch a rejected plugin call and ignore it. 4. Add a second assertion for the rejected call.
Check:  npm run test:one -- "android buzz off"
Expect: 1 pass, 0 fail
If stuck: Reading the setting once at start-up ignores a change made in Settings.

### P091.21  Lock the screen upright   [SOL] [T1]
Goal:   The manifest locks the main activity to portrait, and the check script fails without that line.
Read:   android/app/src/main/AndroidManifest.xml, tools/android-check.ts
Change: android/app/src/main/AndroidManifest.xml, tools/android-check.ts
Do:     1. Set android:screenOrientation to portrait on the main activity. 2. Keep the existing configChanges list so the activity does not restart. 3. Add a check that fails when the portrait line is missing. 4. Do not add an orientation plugin.
Check:  node tools/android-check.ts
Expect: It prints "portrait ok" among the other lines and exits with code 0.
If stuck: Large screens may ignore the lock, so the letterbox must still look right there.

### P091.22  Colour the status bar to match the game   [SOL] [T1]
Goal:   The app theme colours the bars dark with light icons, and the check script confirms both lines.
Read:   android/app/src/main/res/values/styles.xml, tools/android-check.ts
Change: android/app/src/main/res/values/styles.xml, tools/android-check.ts
Do:     1. Set the window background and status bar colour to the dark ground colour of the game. 2. Set windowLightStatusBar to false so the icons stay light. 3. Check both theme lines in tools/android-check.ts. 4. Add no plugin; newer phones show the window background behind the bar.
Check:  node tools/android-check.ts
Expect: It prints "status bar ok" among the other lines and exits with code 0.
If stuck: A white launch theme flashes before the web view paints, so set the launch theme too.

### P091.23  Fix web view text zoom at 100 percent   [SOL] [T1]
Goal:   MainActivity sets the web view text zoom to 100, and the check script confirms that call.
Read:   tools/android-check.ts
Change: android/app/src/main/java, tools/android-check.ts
Do:     1. In MainActivity, after the bridge is ready, call setTextZoom(100) on the web view settings. 2. Add a check for that exact call in tools/android-check.ts. 3. Keep the immersive and keep-awake code unchanged.
Check:  node tools/android-check.ts
Expect: It prints "text zoom ok" among the other lines and exits with code 0.
If stuck: Calling it before the bridge exists throws a null error at launch.

### P091.24  Write the device check list and run it   [YOU] [T5]
Goal:   docs/ANDROID_CHECKS.md lists every behaviour of this phase with the owner's pass or fail.
Read:   docs/RELEASE.md
Change: docs/ANDROID_CHECKS.md, specs/P091/tasks.md
Do:     1. Write docs/ANDROID_CHECKS.md: save after update, Back on five screens, call, full screen, notch, lit screen, vibration, rotation, bars, large font. 2. Run node tools/apk.ts and adb install -r, without uninstalling the old app. 3. Kaho: "Har line phone par ek baar try karo aur number ke saath 'pass' ya 'fail' likh kar bhejo." 4. Write his words beside each line and add a fix line in specs/P091/tasks.md for every fail.
Check:  YOU: he sends a numbered list with pass or fail for every line of the check list.
Expect: every line has his pass or fail written beside it
If stuck: If no phone is connected, stop and say so; never fill a result yourself.

### P091.25  Phase gate: converge and tick the success list   [SOL] [T2]
Goal:   Every success line of phase 91 points at code or a test, and the phase is marked Converged.
Read:   specs/P091/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P091/tasks.md
Do:     1. Walk each success line in specs/P091/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.
