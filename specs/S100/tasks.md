# S100 Android, Fold, store aur release: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S100.01 [STD] [T1] Add the Capacitor shell settings
- [ ] S100.02 [MAX] [T1] Create the Android project for phones and Fold
- [ ] S100.03 [STD] [T5] Give the app its icon and start screen
- [ ] S100.04 [STD] [T1] Make the back key do the right thing
- [ ] S100.05 [MAX] [T1] Keep play running through turn and unfold
- [ ] S100.06 [MAX] [T5] See the fold change in motion
- [ ] S100.07 [MAX] [T1] Pause for calls and give audio back
- [ ] S100.08 [STD] [T1] Use phone vibration and safe storage
- [ ] S100.09 [MAX] [T1] Keep the checkpoint through an Android kill
- [ ] S100.10 [STD] [T2] Build the debug app for testing
- [ ] S100.11 [YOU] [T5] Owner tests on the Fold
- [ ] S100.12 [YOU] [T5] Owner tests on an ordinary phone
- [ ] S100.13 [MAX] [T1] Fix what the two phones showed
- [ ] S100.14 [STD] [T5] Say it is fiction and keep izzat
- [ ] S100.15 [STD] [T1] Prove what leaves the phone and write privacy
- [ ] S100.16 [MAX] [T1] Write the store listing in two languages
- [ ] S100.17 [MAX] [T5] Make screenshots, icon and banner
- [ ] S100.18 [MAX] [T5] Make the trailer's thirty-second sound
- [ ] S100.19 [MAX] [T5] Cut the thirty-second trailer picture
- [ ] S100.20 [MAX] [T1] Prepare rating answers and policy review
- [ ] S100.21 [YOU] [T5] Get a lawyer to look
- [ ] S100.22 [STD] [T2] Apply advice and build the release bundle
- [ ] S100.23 [YOU] [T5] Owner makes the key and signs
- [ ] S100.24 [YOU] [T5] Owner uploads to internal testing
- [ ] S100.25 [STD] [T2] Phase gate: Android, Fold, store aur release

### S100.01  Add the Capacitor shell settings   [STD] [T1]
Goal:   package.json has Capacitor 8 and the plugins needed, and the config wraps the one built page under a neutral app id.
Read:   package.json, docs/RELEASE.md, tools/build.ts
Change: package.json, capacitor.config.json, tools/build.ts, test/app2/release.test.ts
Do:     1. Write the test "release: capacitor config wraps the built page": config has appName Sherdil, a reverse-domain appId without any person or place, webDir www; build writes www/index.html. 2. Install @capacitor/core, cli, android, app, haptics, preferences: newest major, checked with npm view (8 in December 2026). 3. These new dependencies are the only ones allowed by this pocket.
Check:  npm run test:one -- "release: capacitor config wraps the built page"
Expect: 1 pass, 0 fail
If stuck: App id can never change after upload: use app.sherdil.game unless the owner says otherwise.

### S100.02  Create the Android project for phones and Fold   [MAX] [T1]
Goal:   The Android project targets API 36, is marked a game, locks landscape on narrow screens and leaves wide ones free.
Read:   capacitor.config.json, docs/RELEASE.md
Change: android/app/src/main/AndroidManifest.xml, android/, test/app2/release.test.ts
Do:     1. Write the test "release: manifest is a game with fold rules": appCategory game, configChanges orientation, screenSize, smallestScreenSize, screenLayout, targetSdk 36, needed permissions only. 2. Run npx cap add android. In MainActivity: smallestScreenWidthDp under 600 sets sensor landscape, else unspecified; reapply in onConfigurationChanged. 3. Same test: MainActivity compares smallestScreenWidthDp with 600, uses SENSOR_LANDSCAPE below and UNSPECIFIED otherwise, in onCreate and onConfigurationChanged. 4. Keep VIBRATE; keep INTERNET only if the record board is on. 5. Ignore keystore and local.properties files in git.
Check:  npm run test:one -- "release: manifest is a game with fold rules"
Expect: 1 pass, 0 fail
If stuck: Android ignores orientation locks on wide screens except for games; the game flag must stay.

### S100.03  Give the app its icon and start screen   [STD] [T5]
Goal:   The installed app shows our own launcher icon and a plain dark start screen, with no default Capacitor art.
Read:   android/app/src/main/AndroidManifest.xml, capacitor.config.json, tools/see.ts, docs/v2/IZZAT2.md
Change: tools/app-icon.ts, android/app/src/main/res/
Do:     1. tools/app-icon.ts draws the icon from code shapes at all mipmap sizes, including adaptive foreground and background layers. 2. Start screen: dark colour #0c1923 with the icon; no text, flag or emblem. 3. Write out/icon/sheet.png showing round, square and small sizes. 4. Run it.
Check:  SEE: node tools/app-icon.ts; sheet shows our icon clear in round and square masks, readable at 48 pixels, no default art or real emblem
Expect: own icon at all sizes
If stuck: Keep the drawing inside the centre two thirds for adaptive masks.

### S100.04  Make the back key do the right thing   [STD] [T1]
Goal:   Android back pauses a mission, closes a panel, goes up one menu, and asks before leaving from title.
Read:   src/web/shell.ts, src/web/main.ts, src/platform/page.ts, capacitor.config.json
Change: src/platform/native.ts, src/web/main.ts, src/web/shell.ts, test/app2/release.test.ts
Do:     1. Write the test "release: back key follows the screen stack": in mission gives pause; inventory open closes it; submenu pops; title asks; film skips nothing and pauses. 2. src/platform/native.ts wraps the Capacitor App plugin behind a small type with a no-op web version. 3. Route backButton and the existing Escape through the same shell function.
Check:  npm run test:one -- "release: back key follows the screen stack"
Expect: 1 pass, 0 fail
If stuck: Capacitor must not exit the app on its own.

### S100.05  Keep play running through turn and unfold   [MAX] [T1]
Goal:   Rotating or unfolding during a mission keeps the same world and sound and re-lays the HUD in under 0.3 s.
Read:   src/app2/layout.ts, src/platform/page.ts, src/web/main.ts, src/web/play2.ts
Change: src/web/play2.ts, src/web/main.ts, test/app2/release.test.ts
Do:     1. Write the test "release: unfold keeps world and relays fast": on a fake page resize 2316x904 to 2176x1812 mid-mission: 2. same world tick and fingerprint, new layout class, timed under 300 ms. 3. Assert the layout class really changes from landscape to square and the audio node count stays the same. 4. Recompute canvas, camera and HUD boxes only; do not rebuild terrain or audio. 5. Pause for the change and resume with a short countdown only if the view goes upright.
Check:  npm run test:one -- "release: unfold keeps world and relays fast"
Expect: 1 pass, 0 fail
If stuck: If the WebView reloads, fix configChanges in the manifest, not the page.
Criteria: I9.3

### S100.06  See the fold change in motion   [MAX] [T5]
Goal:   A clip shows a live fight going from phone shape to open Fold shape and back with no restart or broken frame.
Read:   tools/watch.ts, src/web/play2.ts, design2/screens.json
Change: tools/watch.ts
Do:     1. Register watch scenario "unfold" in src/web/scenes.ts: chowki7 fight, viewport 2316x904, at 4 s 2176x1812, at 8 s back. 2. Use the browser's viewport change, not a page reload. 3. Look at frames just before and after each change.
Check:  WATCH: npm run watch -- unfold 12; same soldier and foes before and after both changes, HUD in place within 9 frames, no control on the crease
Expect: continues, relays fast
If stuck: A black frame longer than 0.3 s fails.
Criteria: I9.3

### S100.07  Pause for calls and give audio back   [MAX] [T1]
Goal:   A call, app switch or screen lock pauses the game and silences it, and returning resumes only when the player taps.
Read:   src/platform/native.ts, src/web/main.ts, src/platform/page.ts, src/web/mixer.ts
Change: src/platform/native.ts, src/web/main.ts, test/app2/release.test.ts
Do:     1. Write the test "release: interruption pauses silences and waits": app inactive gives paused mission and suspended audio; active shows pause screen; a tap resumes sound. 2. Listen to Capacitor appStateChange as well as visibility; act once when both fire. 3. Do not request microphone or phone permissions.
Check:  npm run test:one -- "release: interruption pauses silences and waits"
Expect: 1 pass, 0 fail
If stuck: Audio focus loss reaches the WebView as inactive or hidden; handle both.

### S100.08  Use phone vibration and safe storage   [STD] [T1]
Goal:   In the app, haptics use the native plugin and the save survives a WebView data clear through Preferences.
Read:   src/platform/haptics.ts, src/platform/storage.ts, src/platform/native.ts, docs/SAVE_FORMAT.md
Change: src/platform/native.ts, src/web/main.ts, test/app2/release.test.ts
Do:     1. Write the test "release: native haptics and save round trip": with fake plugins, vibrate off sends nothing, on sends tap, hurt, boom; 2. a save written is restored when local storage is empty. 3. Load from Preferences before the game reads storage; write through to both, same key and backup. 4. Web build behaviour stays unchanged.
Check:  npm run test:one -- "release: native haptics and save round trip"
Expect: 1 pass, 0 fail
If stuck: Preferences is async: finish the load before first screen.

### S100.09  Keep the checkpoint through an Android kill   [MAX] [T1]
Goal:   The phase 63 checkpoint is also written to native storage on inactive, so continue still works after a kill with web storage cleared.
Read:   src/core2/checkpoint.ts, src/web/play2.ts, src/platform/native.ts, src/platform/storage.ts
Change: src/platform/native.ts, src/web/main.ts, test/app2/release.test.ts
Do:     1. Write the test "release: checkpoint survives an app kill": save, go inactive, clear web storage, relaunch: continue is offered with coins and settings. 2. Mirror key sherdil.cp2 and the comfort key into Preferences on each checkpoint and on inactive; restore before boot reads storage. 3. Keep the continue screen and retry from phase 63; a corrupt checkpoint is dropped and home opens. 4. Akela Sher offers none. Never write every frame.
Check:  npm run test:one -- "release: checkpoint survives an app kill"
Expect: 1 pass, 0 fail
If stuck: Do not make a second checkpoint format.

### S100.10  Build the debug app for testing   [STD] [T2]
Goal:   A debug Android package builds from a clean checkout with one command.
Read:   capacitor.config.json, android/app/src/main/AndroidManifest.xml, docs/RELEASE.md
Change: tools/android-build.ts, docs/RELEASE.md, package.json
Do:     1. tools/android-build.ts runs npm run build, npx cap sync android, then gradlew assembleDebug; print the output path and size. 2. If the Android SDK is missing, print exactly what to install; write the steps in docs/RELEASE.md. 3. Add script "android" for it. 4. Run it.
Check:  node tools/android-build.ts
Expect: BUILD SUCCESSFUL and apk path
If stuck: With no SDK here, give the owner the Android Studio steps and stop.

### S100.11  Owner tests on the Fold   [YOU] [T5]
Goal:   The owner has played on his Fold, unfolding and rotating mid-fight, and reported each result.
Read:   docs/v2/store/test-log.md
Change: docs/v2/store/test-log.md
Do:     1. Give him the debug apk or the steps. Say: "Ye test app apne Fold me install kijiye. Ye sirf testing ke liye hai." 2. Say: "Band phone me Operation 1 shuru karo. Ladai ke beech Fold kholo, phir band karo. Game chalta raha ya ruka? Kitni der me screen theek hui?" 3. Say: "Khule me beech ki line par koi button to nahi? Back button dabao. Har jawab haan/nahi me likho." 4. Record under "Fold" and fix any nahi, then ask again.
Check:  YOU: the owner has pasted Fold results for unfold, fold, crease and back
Expect: 4 answers, all good
If stuck: If install is blocked, he allows it for this one file in phone settings himself.
Criteria: I9.3

### S100.12  Owner tests on an ordinary phone   [YOU] [T5]
Goal:   An ordinary phone has passed rotate, incoming call, app switch, low battery and a 20-minute session.
Read:   docs/v2/store/test-log.md
Change: docs/v2/store/test-log.md
Do:     1. Say: "Saade phone me install karke ek mission khelo. Beech me phone ulta-seedha ghumao." 2. Say: "Khelte waqt kisi se call karwao, phir WhatsApp pe jao aur wapas aao. Awaaz aur game theek lauta?" 3. Say: "Battery saver on karke 20 minute khelo. Garam hua? Atka? Har baat ek line me bhejo, phone ka naam bhi." 4. Record under "Phone" in the test log.
Check:  YOU: the owner has pasted results for rotate, call, switch and 20 minutes
Expect: 5 answers and phone name
If stuck: No second person to call: an alarm or timer interrupts the same way.

### S100.13  Fix what the two phones showed   [MAX] [T1]
Goal:   Every fault in the test log has a fix with a test, or a written reason.
Read:   docs/v2/store/test-log.md, src/platform/native.ts, src/web/shell.ts, src/web/main.ts
Change: src/platform/native.ts, src/web/main.ts, src/web/shell.ts, test/app2/release.test.ts
Do:     1. Write the test "release: every logged phone fault is resolved": the log has all Fold and phone answers; each nahi or fault has a fix test or agreed reason. 2. Reproduce each on the fake page first. 3. Rebuild the debug app and ask him to recheck only the fixed items.
Check:  npm run test:one -- "release: every logged phone fault is resolved"
Expect: 1 pass, 0 fail
If stuck: Heat or stutter: lower the default quality step, then remeasure.

### S100.14  Say it is fiction and keep izzat   [STD] [T5]
Goal:   The first screen says the story is fiction, and no real name appears in any string, film caption or store text.
Read:   docs/v2/IZZAT2.md, src/app2/strings.ts, docs/DENY_WORDS.txt, src/web/shell.ts
Change: docs/DENY_WORDS.txt, src/app2/strings.ts, src/web/shell.ts, test/app2/release.test.ts
Do:     1. Write the test "release: fiction line first and no denied words": first route is the fiction screen in three languages; scan strings and docs/v2/store for every deny word. 2. Line: "Ye kahani kalpanik hai. Kisi asli vyakti, jagah ya ghatna se iska sambandh nahi." with Hindi and English. Run the named test too. 3. Extend the deny list with places, units, religions and countries a military story tends to slip in. 4. The test also plants one denied word in a fixture and requires it to be caught. 5. Register see-scene "first-screen" in src/web/scenes.ts: the first screen of a fresh install in Hinglish, Hindi and English, three panels.
Check:  SEE: npm run see -- first-screen --size 2400x1080; each panel shows the whole fiction sentence in its language before any other button, nothing cut
Expect: 3 languages
If stuck: Do not copy denied words into test names or store files.

### S100.15  Prove what leaves the phone and write privacy   [STD] [T1]
Goal:   Every network call is listed in privacy.md, which holds a policy in English and Hindi and data safety answers matching the code.
Read:   src/platform/net.ts, src/platform/ads.ts, src/web/shell.ts, android/app/src/main/AndroidManifest.xml
Change: docs/v2/store/privacy.md, android/app/src/main/AndroidManifest.xml, test/app2/release.test.ts
Do:     1. Write the test "release: network and ads match privacy file": every fetch, XMLHttpRequest, WebSocket or ad plugin in alive source is listed with fields sent. 2. Same test: policy in two languages; rows collected, shared, encrypted, deletion, children. Ads stay fake and hidden. 3. Record board off: remove INTERNET from the manifest and say no data is collected. On: list score, replay, random id, deletion route. 4. Say what stays on the phone. Leave contact as a marked blank; never invent an email or company. 5. Note that the owner must host the policy at a public web address.
Check:  npm run test:one -- "release: network and ads match privacy file"
Expect: 1 pass, 0 fail
If stuck: A WebView needs no INTERNET permission for bundled files.

### S100.16  Write the store listing in two languages   [MAX] [T1]
Goal:   listing.md has title, short and full description in English and Hindi within store limits, promising only what the game does.
Read:   docs/v2/README.md, docs/v2/SCORE.md, docs/v2/IZZAT2.md, docs/DENY_WORDS.txt
Change: docs/v2/store/listing.md, test/app2/release.test.ts
Do:     1. Write the test "release: listing lengths and words are valid": title up to 30 characters, short up to 80, full up to 4000 in both; no deny word; 2. fiction line present. 3. Describe cover, stealth, 20 operations, the royale against bots; say single player and offline. 4. No other game's name, no "best", no real-event hint, no claim without a met score line. 5. No real place, person, unit or event anywhere in the text; the test runs the phase deny list over it.
Check:  npm run test:one -- "release: listing lengths and words are valid"
Expect: 1 pass, 0 fail
If stuck: Do not use a famous battle-royale title even as comparison.

### S100.17  Make screenshots, icon and banner   [MAX] [T5]
Goal:   Eight real game screenshots, a 512 icon and a 1024 x 500 banner exist for the listing.
Read:   tools/see.ts, docs/v2/store/listing.md, docs/v2/IZZAT2.md
Change: tools/store-assets.ts
Do:     1. tools/store-assets.ts renders 8 see scenes at 1920x1080 to out/store/: stealth, cover fight, loot, mortar, night, storm, flag, Fold view. 2. Register any missing scene in src/web/scenes.ts. Draw icon 512x512 and banner 1024x500 from our own art. 3. No text beyond the game name; no real place, person, unit, event or badge; no blood close-up. 4. Print each file's size and make out/store/sheet.png of all ten.
Check:  SEE: node tools/store-assets.ts; ten sizes as listed, no debug text, no blood close-up, no words but Sherdil, flag only whole and topmost
Expect: 10 images, clean
If stuck: The flag appears only whole and above everything.

### S100.18  Make the trailer's thirty-second sound   [MAX] [T5]
Goal:   A 30 s soundtrack rendered by the game's own sound code follows seven beats from quiet approach to flag.
Read:   tools/hear.ts, docs/v2/store/listing.md, src/audio/music2.ts, src/audio/positional.ts
Change: src/web/cues.ts
Do:     1. Register cue "trailer" in src/web/cues.ts: 30 s through the real event-to-cue and music functions. 2. Beats at seconds 0 approach, 5 spotted, 9 cover fight, 14 grenade, 18 mortar, 22 final circle, 26 flag. 3. No speech, no real anthem or existing tune. 4. Render it and listen; fix levels in the cue, not the game.
Check:  HEAR: npm run hear -- trailer; quiet until second 5, gunfire at 9, one blast near 14, warning whistle at 18, victory music at 26, peak below 1.0
Expect: five beats heard, peak below 1.0
If stuck: If a beat is missing, check the event is in the cue script.

### S100.19  Cut the thirty-second trailer picture   [MAX] [T5]
Goal:   A 30 s trailer of real play with captions, carrying the rendered soundtrack, is in the store output folder.
Read:   tools/watch.ts, docs/v2/store/listing.md, src/web/play2.ts
Change: tools/trailer.ts
Do:     1. Register watch scenarios for the seven beats in src/web/scenes.ts and record them. 2. tools/trailer.ts joins chosen seconds to out/store/trailer.mp4 at 1920x1080 and muxes out/hear/trailer.wav; exit 1 without an audio stream. 3. Three or four captions from the listing; end on the name and fiction line. 4. Print duration and streams.
Check:  WATCH: node tools/trailer.ts; printed 29 to 31 s with video and audio, seven beats in order, only game footage, ends on name and fiction line
Expect: 30 s, both streams
If stuck: Clips are silent in review; the sound was judged in the previous pocket.

### S100.20  Prepare rating answers and policy review   [MAX] [T1]
Goal:   rating.md and policy.md answer the rating questionnaire truthfully and check violence and sensitive-event rules item by item.
Read:   docs/v2/store/listing.md, docs/v2/IZZAT2.md, docs/v2/FILM_INTRO.md, docs/RELEASE.md
Change: docs/v2/store/rating.md, docs/v2/store/policy.md, test/app2/release.test.ts
Do:     1. Write the test "release: rating and policy files are complete": require rows violence, blood, realism, fear, language, online, purchases, ads, and each policy check with evidence. 2. Rating: realistic armed combat yes, mild blood that can be hidden yes, civilians attacked off-screen in story yes, others no. 3. Policy: no profiting from a real tragedy, no real group or symbol, no terrorism praise, no civilian as target, no gratuitous gore.
Check:  npm run test:one -- "release: rating and policy files are complete"
Expect: 1 pass, 0 fail
If stuck: If a check fails, change the game or listing; do not soften the answer.

### S100.21  Get a lawyer to look   [YOU] [T5]
Goal:   A lawyer has read the story, film and listing, and the answer is recorded.
Read:   docs/v2/store/listing.md, docs/v2/store/policy.md
Change: docs/v2/store/lawyer.md
Do:     1. Put story lines, film captions, the opening clip, listing and policy.md into out/lawyer/ for him. 2. Say: "Ye folder kisi vakeel ko dikhaiye. Teen sawaal: kahani kisi asli ghatna ya vyakti se itni milti hai ki dikkat ho? Flag aur fauj ka chitran theek hai?" 3. Say: "Teesra: naam Sherdil aur store ka text istemal karna theek hai? Unka jawab jaisa hai waisa yahan likhiye." 4. Paste into lawyer.md with date; change what the lawyer flags, then show him the change.
Check:  YOU: the owner has pasted the lawyer's answer to the three questions
Expect: 3 answers with date
If stuck: Without a lawyer's answer, the release stays in internal testing.

### S100.22  Apply advice and build the release bundle   [STD] [T2]
Goal:   An unsigned release bundle builds after all checks, and the repository history holds no key or password.
Read:   docs/v2/store/lawyer.md, docs/RELEASE.md, tools/android-build.ts
Change: tools/android-build.ts, docs/RELEASE.md
Do:     1. Apply the lawyer's changes first. Add --release to the tool: bundleRelease, versionCode 1, versionName 1.0.0. 2. Run npm run test:all, npm audit and a history scan for keystore files and passwords; print each result. 3. Do not add signing settings that read a key. 4. Run it.
Check:  node tools/android-build.ts --release
Expect: BUILD SUCCESSFUL, unsigned aab
If stuck: If any test fails or a secret is found, stop; do not build.

### S100.23  Owner makes the key and signs   [YOU] [T5]
Goal:   The owner has made his own upload key and signed bundle, and nobody else has seen the key or password.
Read:   docs/RELEASE.md
Change: docs/RELEASE.md
Do:     1. Say: "Android Studio me android folder kholiye: Build, Generate Signed App Bundle, Create new key. Password aap khud rakhiye." 2. Say: "Key file aur password mujhe kabhi mat bhejiye, chat ya folder me bhi nahi. Do jagah backup rakhiye." 3. Say: "Bas itna likhiye: signed file ban gayi ya nahi, uska size, aur error aaya to sirf error ki line." 4. If he pastes a secret anyway, tell him to make a new key; do not repeat it.
Check:  YOU: the owner has confirmed a signed bundle and its size
Expect: signed, size in MB
If stuck: Never offer to type or store the password.

### S100.24  Owner uploads to internal testing   [YOU] [T5]
Goal:   The first release is on the Play internal test track and installs from the store link.
Read:   docs/v2/store/listing.md, docs/v2/store/privacy.md, docs/v2/store/rating.md, docs/RELEASE.md
Change: docs/RELEASE.md
Do:     1. Say: "Play Console me account aap khud banaiye aur fees khud bhariye. Privacy policy kisi apni website par daal kar uska link lagaiye." 2. Say: "listing.md, screenshots, rating aur data safety ke jawab bharkar, Testing > Internal testing me signed file upload kijiye. Submit aap dabaiye." 3. Say: "Test link se install karke likhiye: chala ya nahi, aur Console ne koi warning di to uski line." 4. Note in RELEASE.md: a new personal account needs a closed test with 12 testers for 14 days before production.
Check:  YOU: the owner has pasted that the store install works
Expect: installed from store link
If stuck: Fix Console warnings and give him a new bundle with a higher version code.

### S100.25  Phase gate: Android, Fold, store aur release   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S100/spec.md, specs/S100/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S100/tasks.md, docs/v2/SCORE.md, specs/S100/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
