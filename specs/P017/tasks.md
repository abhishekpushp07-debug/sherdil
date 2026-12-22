Converged 2026-12-22

# P017 Settings: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P017.01 [SOL] [T1] Add the settings screen strings (repaired)
- [x] P017.02 [SOL] [T1] Turn design rows into settings actions
- [x] P017.03 [SOL] [T1] Show each switch state in its label
- [x] P017.26 [SOL] [T1] Style the settings heading and rows independently
- [x] P017.04 [SOL] [T5] Draw the settings screen from the design
- [x] P017.05 [SOL] [T5] Open settings from the title
- [x] P017.06 [SOL] [T1] Save the sound switch
- [x] P017.07 [SOL] [T1] Save the music switch
- [x] P017.08 [SOL] [T1] Save the vibration switch
- [x] P017.09 [SOL] [T1] Save the blood switch
- [x] P017.10 [SOL] [T1] Apply sound and vibration switches at once
- [x] P017.11 [SOL] [T1] Make the blood switch change effects live
- [x] P017.12 [SOL] [T1] Cycle the three languages
- [x] P017.13 [SOL] [T1] Redraw in the new language at once
- [x] P017.14 [SOL] [T5] Show version and player id
- [x] P017.15 [SOL] [T5] Open the privacy link safely
- [x] P017.16 [SOL] [T5] Build the credits screen
- [x] P017.17 [SOL] [T1] Link settings to the credits screen
- [x] P017.18 [SOL] [T1] Add the hidden reset button to the design
- [x] P017.19 [SOL] [T1] Time the three second hold
- [x] P017.20 [ASTRA] [T1] Reset progress but keep preferences
- [x] P017.27 [ASTRA] [T1] Keep confirmed resets separate from ordinary progress writes
- [x] P017.21 [ASTRA] [T5] Confirm before erasing
- [x] P017.22 [SOL] [T1] Handle the back key in settings
- [x] P017.23 [SOL] [T1] Prove every choice survives a restart
- [x] P017.24 [SOL] [T0] Fit all settings labels in three languages
- [x] P017.25 [SOL] [T2] Phase gate: settings

### P017.01  Add the settings screen strings   [SOL] [T1]
Goal:   Every word the settings and credits screens need exists in three languages.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, test/app/settings.test.ts, design/data.json
Do:     1. Write the test "settings strings: three languages": every key named below has three non-empty lines. 2. Add keys settings.on, settings.off, settings.credits, settings.reset, settings.reset.ask, menu.yes and menu.no. 3. Add keys settings.version, settings.player, settings.guest, settings.privacy.soon and credits.respect (Made with respect). 4. Skip any key that already exists, and leave every other row as it is.
Check:  npm run test:one -- "settings strings: three languages"
Expect: 1 pass, 0 fail
If stuck: A repeated key in the table is a type error, so search for the key before adding it. Keep Hindi in Devanagari script.

### P017.02  Turn design rows into settings actions   [SOL] [T1]
Goal:   Each row and button in the settings design maps to one typed action.
Read:   design/screens.json, src/app/screens.ts
Change: design/screens.json, src/app/settings.ts, test/app/settings.test.ts
Do:     1. Write the test "settings actions: every row": each settings row and button has an action and value:info has none. 2. Make sure the tribute and credits button content is the key settings.credits. 3. Add the SettingsAction union and actionFor(content) covering sound, music, vibrate, blood, lang, privacy, credits, back.
Check:  npm run test:one -- "settings actions: every row"
Expect: 1 pass, 0 fail
If stuck: The version text is not a button and must map to nothing.

### P017.03  Show each switch state in its label   [SOL] [T1]
Goal:   Each switch row reads its name followed by ON or OFF, and the language row names the language.
Read:   src/app/settings.ts, src/app/i18n.ts, src/core/data/strings.ts
Change: src/app/settings.ts, test/app/settings.test.ts
Do:     1. Write the test "settings label: state": each of the four switches off in English, and the language row at lang 1. 2. Add rowLabel(action, save, t) returning the name, a colon and the on or off word. 3. For the language row use the matching entry of LANG_NAMES instead of on or off.
Check:  npm run test:one -- "settings label: state"
Expect: 1 pass, 0 fail
If stuck: Pass the t function in, so the test can choose the language without global state.

### P017.04  Draw the settings screen from the design   [SOL] [T5]
Goal:   Opening ?dev=1&screen=settings shows the real settings screen with five labelled rows.
Read:   src/app/router.ts, src/app/settings.ts, src/web/main.ts
Change: src/app/settings.ts, src/app/router.ts, src/web/main.ts
Do:     1. Add an optional draw(ctx, nowMs) to the Controller type in router.ts. 2. Add a settings controller with enter, leave, action and draw, feeding rowLabel into the list rows; menu.back returns pop. 3. In main.ts keep a table of controllers, and draw and tap the one on top of the stack. 4. Make ?dev=1&screen=settings start on the settings controller instead of the plain preview.
Check:  LOOK: after npm run build open out/sher-choti.html?dev=1&screen=settings; five rows with ON, OFF or a language, and a back button.
Expect: five labelled rows and a back button
If stuck: If the list kind draws a single row per element, do not add your own loop.

### P017.05  Open settings from the title   [SOL] [T5]
Goal:   The title has a settings button that opens settings, and back returns to the title.
Read:   src/web/main.ts, src/app/screens.ts
Change: src/web/main.ts
Do:     1. Replace the prototype blood button on the title with a settings button in the same place. 2. Make it push settings on the screen stack; draw the controller while it is on top. 3. On pop, show the prototype title again, and leave the language button as it is.
Check:  LOOK: after npm run build open the game, tap the lower right title button, then Back; the settings heading shows, then the title returns.
Expect: settings opens and back returns to the title
If stuck: Use push, not replace, or the back button will have nowhere to return to.

### P017.06  Save the sound switch   [SOL] [T1]
Goal:   Tapping the sound row flips save.sound and the new value is written through the saver.
Read:   src/app/settings.ts, src/app/save.ts
Change: src/app/settings.ts, test/app/settings.test.ts
Do:     1. Write the test "settings saves: sound": tap the row twice on the controller; a fake saver gets the flipped value each time. 2. Add the sound case to toggle(save, action), returning a new save with the value flipped. 3. Call the saver change function with the returned save from the controller action.
Check:  npm run test:one -- "settings saves: sound"
Expect: 1 pass, 0 fail
If stuck: The controller must use the returned save, not keep drawing the old one.

### P017.07  Save the music switch   [SOL] [T1]
Goal:   Tapping the music row flips save.music and the new value is written through the saver.
Read:   src/app/settings.ts, src/app/save.ts
Change: src/app/settings.ts, test/app/settings.test.ts
Do:     1. Write the test "settings saves: music": tap the row twice on the controller; a fake saver gets the flipped value each time. 2. Add the music case to toggle(save, action), returning a new save with the value flipped. 3. Call the saver change function with the returned save from the controller action.
Check:  npm run test:one -- "settings saves: music"
Expect: 1 pass, 0 fail
If stuck: Store the choice only; the music player is built in a later phase and will read it.

### P017.08  Save the vibration switch   [SOL] [T1]
Goal:   Tapping the vibration row flips save.vibrate and the new value is written through the saver.
Read:   src/app/settings.ts, src/app/save.ts
Change: src/app/settings.ts, test/app/settings.test.ts
Do:     1. Write the test "settings saves: vibrate": tap the row twice on the controller; a fake saver gets the flipped value each time. 2. Add the vibrate case to toggle(save, action), returning a new save with the value flipped. 3. Call the saver change function with the returned save from the controller action.
Check:  npm run test:one -- "settings saves: vibrate"
Expect: 1 pass, 0 fail
If stuck: The field is vibrate, not vibration, while the string key is settings.vibrate.

### P017.09  Save the blood switch   [SOL] [T1]
Goal:   Tapping the blood row flips save.blood and the new value is written through the saver.
Read:   src/app/settings.ts, src/app/save.ts
Change: src/app/settings.ts, test/app/settings.test.ts
Do:     1. Write the test "settings saves: blood": tap the row twice on the controller; a fake saver gets the flipped value each time. 2. Add the blood case to toggle(save, action), returning a new save with the value flipped. 3. Call the saver change function with the returned save from the controller action.
Check:  npm run test:one -- "settings saves: blood"
Expect: 1 pass, 0 fail
If stuck: The default is on, so the first tap must turn blood off.

### P017.10  Apply sound and vibration switches at once   [SOL] [T1]
Goal:   Tapping the sound or vibration row takes effect at once through the given sound and buzz hooks.
Read:   src/app/settings.ts, src/web/audio.ts, src/platform/haptics.ts
Change: src/app/settings.ts, src/web/main.ts, test/app/settings.test.ts
Do:     1. Write the test "settings live: sound": controller taps call fake setSound with the new value; buzz runs only when vibration turns on. 2. Add applySettings(before, save, hooks) calling setSound and, only for newly enabled vibration, one short buzz. 3. Call it after every toggle, and once at app start in main.ts with the real hooks.
Check:  npm run test:one -- "settings live: sound"
Expect: 1 pass, 0 fail
If stuck: Without the call at start, a saved sound off is ignored until the player visits settings.

### P017.11  Make the blood switch change effects live   [SOL] [T1]
Goal:   Turning blood off clears blood sparks and stains from an effects object and stops new ones.
Read:   src/app/settings.ts, src/render/draw.ts
Change: src/app/settings.ts, test/app/settings.test.ts, src/web/main.ts
Do:     1. Write the test "settings blood: live": one stain and red spark are removed, and a later kill in fxStep adds none. 2. Add applyBlood(fx, on) setting fx.blood and, when off, emptying decals and removing sparks coloured as blood. 3. Call it for the running mission effects after a blood toggle.
Check:  npm run test:one -- "settings blood: live"
Expect: 1 pass, 0 fail
If stuck: Keep non-blood sparks; drones and bunkers use the same spark list.

### P017.12  Cycle the three languages   [SOL] [T1]
Goal:   Each tap on the language row moves Hinglish to Hindi to English and back, and saves it.
Read:   src/app/settings.ts, src/core/data/strings.ts
Change: src/app/settings.ts, test/app/settings.test.ts
Do:     1. Write the test "settings saves: language" tapping three times and expecting 1, 2, then 0. 2. Add the lang case to toggle using the number of entries in LANG_NAMES. 3. Call the saver with the new save. 4. Check in the test that the saver receives the new value after each tap.
Check:  npm run test:one -- "settings saves: language"
Expect: 1 pass, 0 fail
If stuck: Cast the result to the Lang type only after the remainder, never a raw sum.

### P017.13  Redraw in the new language at once   [SOL] [T1]
Goal:   After a language tap the settings labels come out in the new language without leaving the screen.
Read:   src/app/settings.ts, src/app/i18n.ts
Change: src/app/settings.ts, src/web/main.ts, test/app/settings.test.ts
Do:     1. Write the test "settings live: language": after one tap the controller row labels are Hindi. 2. Set the current language in i18n from applySettings, at start and after each toggle. 3. Remove any label cached when the settings screen was entered.
Check:  npm run test:one -- "settings live: language"
Expect: 1 pass, 0 fail
If stuck: Labels built once in enter will stay in the old language until the screen reopens.

### P017.14  Show version and player id   [SOL] [T5]
Goal:   The bottom line shows the app version and either the short player id or the guest word.
Read:   src/app/settings.ts, package.json, design/screens.json
Change: src/app/settings.ts, test/app/settings.test.ts, src/web/main.ts
Do:     1. Write the test "settings info: line": a null id gives the guest word and a long id its first 8 characters. 2. Add infoLine(version, playerId, t) and draw it in the value:info box. 3. Pass the version from package.json into the screen from main.ts.
Check:  LOOK: run the test "settings info: line" (1 pass), build, open ?dev=1&screen=settings; the bottom line shows the package.json version and guest.
Expect: version and guest word on the bottom line
If stuck: Do not copy the version number into code as text; it would go stale.

### P017.15  Open the privacy link safely   [SOL] [T5]
Goal:   The privacy button opens the policy address when one is set and otherwise says it is coming.
Read:   src/app/settings.ts, src/platform/index.ts
Change: design/links.json, src/platform/link.ts, src/app/settings.ts
Do:     1. Create design/links.json with privacy set to empty text. 2. Add openLink(url) in the platform folder, using the browser window with no opener, returning false for empty. 3. On the privacy action show settings.privacy.soon when openLink returns false.
Check:  LOOK: after npm run build open out/sher-choti.html?dev=1&screen=settings and tap Privacy; the coming soon line shows and no tab opens.
Expect: the coming soon line appears, no new tab
If stuck: Never make up a web address; the owner supplies it before release.

### P017.16  Build the credits screen   [SOL] [T5]
Goal:   The credits screen shows the tribute, the fiction note, the respect line and a back button.
Read:   design/screens.json, src/app/settings.ts, src/web/main.ts
Change: design/screens.json, src/app/credits.ts, src/web/main.ts
Do:     1. Make sure the credits text content in the design is the key credits.respect. 2. Add a credits controller with draw, whose only action is back, popping the stack. 3. Register it in main.ts so ?dev=1&screen=credits uses it; the tribute phase draws the lamp.
Check:  LOOK: after npm run build open out/sher-choti.html?dev=1&screen=credits; tribute, fiction note, Made with respect and Back show.
Expect: all three texts and the back button
If stuck: The lamp icon may show as an empty framed box until the tribute phase.

### P017.17  Link settings to the credits screen   [SOL] [T1]
Goal:   The credits button opens credits, and back returns to settings.
Read:   src/app/settings.ts, src/app/credits.ts
Change: src/app/settings.ts, src/web/main.ts, test/app/settings.test.ts
Do:     1. Write the test "settings nav: credits": the credits action pushes credits, and back returns to settings with the save unchanged. 2. Return a push command with the screen id from the controller action. 3. Let main.ts carry it out on the screen stack.
Check:  npm run test:one -- "settings nav: credits"
Expect: 1 pass, 0 fail
If stuck: Keep the controller free of direct stack changes so it can be tested alone.

### P017.18  Add the hidden reset button to the design   [SOL] [T1]
Goal:   A small reset button sits low on the settings screen and does nothing on a plain tap.
Read:   design/screens.json, src/app/screens.ts
Change: design/screens.json, src/app/settings.ts, test/app/settings.test.ts
Do:     1. Write the test "settings reset button: tap" proving a plain tap changes nothing. 2. Add a button at x 440, y 1200, w 260, h 60 with content settings.reset. 3. Add the reset action and make the normal tap path ignore it.
Check:  npm run test:one -- "settings reset button: tap"
Expect: 1 pass, 0 fail
If stuck: Check it does not overlap the back button or the version text.

### P017.19  Time the three second hold   [SOL] [T1]
Goal:   Holding the reset button for three seconds is detected once, and letting go early cancels.
Read:   src/app/settings.ts
Change: src/app/settings.ts, test/app/settings.test.ts
Do:     1. Write the test "settings hold: 3 s": 0, 2999, 3000, one later tick, early release and a finger leaving the button. 2. Add pure hold functions start, tick and release taking the time in milliseconds. 3. Return a filled fraction from tick so the button can show progress. 4. Cancel when the finger leaves the button.
Check:  npm run test:one -- "settings hold: 3 s"
Expect: 1 pass, 0 fail
If stuck: Fire only once per press, even though tick keeps running after three seconds.

### P017.20  Reset progress but keep preferences   [ASTRA] [T1]
Goal:   A reset clears stars, coins, items, medals and totals but keeps switches, language and identity.
Read:   src/app/settings.ts, src/app/save.ts
Change: src/app/settings.ts, test/app/settings.test.ts
Do:     1. Write the test "settings reset: keeps prefs" on a full save. 2. Add resetProgress(save, nowIso) starting from newSave, so every progress field returns to its first value. 3. Copy over lang, blood, sound, music, vibrate, playerId, birthYear, adsPersonal and cloudVersion. 4. Assert cleared stars, coins, items, medals and totals, and unchanged language, switches and player id.
Check:  npm run test:one -- "settings reset: keeps prefs"
Expect: 1 pass, 0 fail
If stuck: Losing birthYear would ask the age question again, and losing cloudVersion confuses later sync.

### P017.21  Confirm before erasing   [ASTRA] [T5]
Goal:   After the hold a question appears; No keeps the progress and only Yes erases it.
Read:   src/app/settings.ts, src/app/screens.ts
Change: src/app/settings.ts, src/web/main.ts, test/app/settings.test.ts
Do:     1. Write and run the test "settings confirm: no keeps save": hold opens the question, No keeps, Yes resets, the lift is no tap. 2. After a finished hold show settings.reset.ask with yes and no, blocking the rows behind it. 3. On yes write resetProgress through the saver and flush; on no close the question. 4. In main.ts forward pointer down, move, up and frame time to the hold, and draw its progress.
Check:  LOOK: ?dev=1&screen=settings, import coins 77 with I; hold reset, tap No, E shows 77; hold, tap Yes, E shows 0.
Expect: No keeps 77 coins, Yes leaves 0
If stuck: Lifting the finger after the hold must not count as a tap on Yes.

### P017.22  Handle the back key in settings   [SOL] [T1]
Goal:   The settings back action closes the reset question first, and otherwise asks to pop.
Read:   src/app/settings.ts, src/app/screens.ts
Change: src/app/settings.ts, test/app/settings.test.ts, src/web/main.ts
Do:     1. Write the test "settings back: order": question open, question closed, and a running hold that is only cancelled. 2. Add a back action that closes the question if open, otherwise asks to pop. 3. Send the Escape key in the desktop browser to the same action, so it can be tried without a phone. 4. Ignore the key while the hold is still running, and cancel that hold.
Check:  npm run test:one -- "settings back: order"
Expect: 1 pass, 0 fail
If stuck: Back on the confirm question means No, never Yes.

### P017.23  Prove every choice survives a restart   [SOL] [T1]
Goal:   All five settings are read back the same after saving to storage and loading again.
Read:   src/app/settings.ts, src/app/save.ts
Change: test/app/settings.test.ts
Do:     1. Write the test "settings persist: reload" using an in-memory storage and the real saver. 2. Tap each of the five rows once, then flush. 3. Load with loadSave and compare sound, music, vibrate, blood and lang. 4. Assert each value differs from the fresh default before comparing.
Check:  npm run test:one -- "settings persist: reload"
Expect: 1 pass, 0 fail
If stuck: Flush before loading, or the debounced write has not happened yet.

### P017.24  Fit all settings labels in three languages   [SOL] [T0]
Goal:   The text fit tool reports no overflow for any settings or credits string key.
Read:   tools/text-fit.ts, design/screens.json, src/core/data/strings.ts
Change: design/screens.json, src/core/data/strings.ts
Do:     1. Run the text fit tool and note each settings or credits line it reports. 2. Shorten the string first; widen a box only if the meaning would be lost. 3. Run it again until those two screens are clean.
Check:  node tools/text-fit.ts
Expect: no overflow lines for settings or credits
If stuck: Hindi is usually the longest; the tool does not measure the added ON or OFF word, so keep labels short.

### P017.25  Phase gate: settings   [SOL] [T2]
Goal:   Every success line of this phase points at real code or a real test, and the phase is marked Converged.
Read:   specs/P017/spec.md, specs/P017/tasks.md
Change: specs/P017/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new numbered lines at the end of the phase tasks file. 3. Write Converged and today's date at the top of that tasks file. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier pocket lines; new work goes only at the end of the list.

### P017.26  Style the settings heading and rows independently   [SOL] [T1]
Goal:   The settings page can match the field palette without recoloring other screens or resizing their headings.
Read:   src/app/drawScreen.ts, test/app/drawScreen.test.ts
Change: src/app/drawScreen.ts, test/app/drawScreen.test.ts
Do:     Add optional theme colors and heading selector. Test with and without them on the same context.
Check:  npm run test:one -- "drawScreen: palette stays local"
Expect: 1 pass, 0 fail
If stuck: Pass the options into the renderer at draw time.

### P017.27  Keep confirmed resets separate from ordinary progress writes   [ASTRA] [T1]
Goal:   A deliberate reset can clear historical stars and medal dates. A normal save cannot.
Read:   src/platform/storage.ts, test/app/storage.test.ts
Change: src/platform/storage.ts, test/app/storage.test.ts
Do:     Provide a distinct confirmed-reset intent while retaining stale-tab checks, newer-version protection and backup rotation.
Check:  npm run test:one -- "profiles reset: explicit intent"
Expect: 1 pass, 0 fail
If stuck: The last good save should still be in the backup slot.

## Phase evidence
- Each settings action uses applySettings and the profile saver. The browser changed sound, music preference, vibration, blood and language, reloaded, and checked all five. The controller test covers the same path with memoryStorage. Music playback is scheduled for its own phase.
- The sound and vibration test covers immediate hooks. A browser mock received one 10 ms request on enabling vibration. The live effects test removes blood spray and stains while retaining other effects.
- The hold and confirmation tests cover early release, leaving the button, a second finger, the exact three-second threshold, cancel, Escape and affirmative confirmation. The browser imported 77 test coins plus a medal and stars. No kept the balance. Yes cleared progress with language and sound retained on reload. The profile guard still refuses stale and newer data.
- Settings and credits were checked through the real title and developer routes. The privacy notice stays local until a URL is configured. The text fit tool reported zero overflows in 369 labels. Browser checks used emulated phone sizes, with no physical haptic claim.
