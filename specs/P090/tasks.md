# P090 Android: the shell: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P090.01 [YOU] [T5] Install Android Studio once
- [ ] P090.02 [ASTRA] [T1] Add the Capacitor packages
- [ ] P090.03 [SOL] [T5] Write the Capacitor config with a placeholder
- [ ] P090.04 [YOU] [T5] Confirm the app id with the owner
- [ ] P090.05 [SOL] [T1] Point Capacitor at the build folder
- [ ] P090.06 [SOL] [T5] Make the build write dist
- [ ] P090.07 [SOL] [T5] Ignore built and private files
- [ ] P090.08 [ASTRA] [T5] Add the Android project
- [ ] P090.09 [SOL] [T1] Check the Android project is in step
- [ ] P090.10 [ASTRA] [T1] Set the SDK levels Play requires
- [ ] P090.11 [SOL] [T1] Set the app name everywhere
- [ ] P090.12 [SOL] [T1] Draw the master icon by code
- [ ] P090.13 [SOL] [T1] Write launcher icons for every density
- [ ] P090.14 [SOL] [T5] Draw the adaptive icon layers
- [ ] P090.15 [SOL] [T5] Draw the splash screen
- [ ] P090.16 [SOL] [T1] Prove no picture is stored
- [ ] P090.17 [SOL] [T5] Look at the generated icons
- [ ] P090.18 [SOL] [T1] Script the debug APK build
- [ ] P090.19 [SOL] [T5] Fix Gradle setup for a clean build
- [ ] P090.20 [YOU] [T5] Play the first APK on a phone
- [ ] P090.21 [SOL] [T1] Read library alignment from an ELF header
- [ ] P090.22 [ASTRA] [T5] Fix what the first phone run showed
- [ ] P090.23 [SOL] [T1] List the native libraries inside the APK
- [ ] P090.24 [SOL] [T5] Run the 16 kB check on the APK
- [ ] P090.25 [SOL] [T2] Phase gate: the Android shell

### P090.01  Install Android Studio once   [YOU] [T5]
Goal:   The owner's computer has Android Studio with the Android SDK ready.
Read:   docs/RELEASE.md
Change: -
Do:     1. Say: "1. Browser mein developer.android.com/studio kholiye aur \"Download Android Studio\" dabaiye." 2. Say: "2. Install karke kholiye, \"Standard\" chuniye, licence padhkar \"Accept\" aur phir \"Finish\" dabaiye." 3. Say: "3. \"More Actions\", \"SDK Manager\" mein \"Android 16 (API 36)\" par tick lagakar \"Apply\" dabaiye." 4. Say: "Ho jaaye to SDK Location wali line mujhe bhej dijiye."
Check:  YOU: he pastes the "Android SDK Location" line and writes that SDK Manager shows API 36 as "Installed".
Expect: his message holds the SDK folder path and the word Installed
If stuck: The download is several GB, so ask him to use a good network and keep free space.

### P090.02  Add the Capacitor packages   [ASTRA] [T1]
Goal:   Core, command line and Android packages share the newest major, and RELEASE.md names that major.
Read:   package.json, docs/RELEASE.md
Change: package.json, tools/cap-version.ts, docs/RELEASE.md
Do:     1. Run npm view @capacitor/core version and note the newest major. 2. Install @capacitor/core, @capacitor/android, and @capacitor/cli as a dev dependency at that major. 3. Add the line "Capacitor major: N" with today's date to docs/RELEASE.md and check its Node requirement. 4. Write tools/cap-version.ts that exits 1 unless all three installed majors and that line agree.
Check:  node tools/cap-version.ts
Expect: one line showing three equal majors that match RELEASE.md
If stuck: Mixed majors build with strange Gradle errors, so never mix them.

### P090.03  Write the Capacitor config with a placeholder   [SOL] [T5]
Goal:   A config file exists with a clearly temporary app id and the game's name.
Read:   package.json, tools/cap-version.ts
Change: capacitor.config.ts
Do:     1. Run npx cap init with the name Sher Choti and the id com.example.sherchoti. 2. Keep the result as capacitor.config.ts with only appId, appName and webDir. 3. Add a comment that the id must be confirmed before any upload. 4. Set webDir to out for now; a later pocket moves it to dist. 5. Do not add any server address or other options.
Check:  LOOK: open capacitor.config.ts; the appId line reads com.example.sherchoti.
Expect: the placeholder id and the name Sher Choti are visible
If stuck: cap init refuses to run twice, so edit the file by hand afterwards.

### P090.04  Confirm the app id with the owner   [YOU] [T5]
Goal:   The config holds the app id the owner approved.
Read:   capacitor.config.ts
Change: capacitor.config.ts
Do:     1. Say: "App ID Play Store par ek baar jaane ke baad kabhi nahi badalta." 2. Say: "Suggestion: in.<aapki company>.sherchoti. Kaunsa naam rakhna hai? Sirf chhote English akshar aur dot." 3. Write exactly the id he gives into appId.
Check:  YOU: he sends the final app id in chat and writes "haan" to the appId line you quote back.
Expect: the quoted appId line shows exactly his id
If stuck: Each part of the id must start with a letter and may not contain a hyphen.

### P090.05  Point Capacitor at the build folder   [SOL] [T1]
Goal:   Capacitor reads the web game from dist, and a small script can confirm that setting at any later time without opening Android Studio.
Read:   capacitor.config.ts, tools/build.ts
Change: capacitor.config.ts, tools/dist-check.ts
Do:     1. Set webDir to dist in capacitor.config.ts. 2. Write tools/dist-check.ts that reads the config and requires webDir to be dist. 3. Make it also report whether dist/index.html exists, without failing yet. 4. Print one line saying whether the web folder is ready. 5. Use only node:fs, with no new package.
Check:  node tools/dist-check.ts
Expect: it prints webDir dist
If stuck: Do not point webDir at out, which also holds pictures and sheets.

### P090.06  Make the build write dist   [SOL] [T5]
Goal:   One build writes both the single prototype file and dist/index.html.
Read:   tools/build.ts
Change: tools/build.ts, tools/dist-check.ts
Do:     1. Write the same HTML to dist/index.html after out/sher-choti.html. 2. Add viewport-fit=cover to the viewport line. 3. Make dist-check fail if dist/index.html is missing, differs from out/sher-choti.html, or loads anything over http. 4. Run npm run build before the check, keeping the bundle step unchanged.
Check:  node tools/dist-check.ts
Expect: dist/index.html is ready, equal to the single file, with no http links
If stuck: The page must not load any script or font from the network.

### P090.07  Ignore built and private files   [SOL] [T5]
Goal:   Build output, local settings and signing keys cannot be committed, while the source files of the Android project stay tracked in the repository.
Read:   .gitignore
Change: .gitignore
Do:     1. Create or extend .gitignore with node_modules, out, dist and android build folders. 2. Add local.properties, *.jks, *.keystore and keystore.properties. 3. Add android/app/src/main/res/**/*.png so drawn pictures are never stored. 4. Keep package-lock.json and the Gradle wrapper files tracked. 5. Run git status and confirm no build output is listed.
Check:  LOOK: run git check-ignore dist/index.html local.properties release.jks android/app/src/main/res/x.png; all four names are printed.
Expect: all four paths are printed as ignored
If stuck: Ignoring the whole android folder would lose the project; ignore only the outputs.

### P090.08  Add the Android project   [ASTRA] [T5]
Goal:   The android folder exists and holds the synced web game, created once by the Capacitor tool and filled with the latest build from dist.
Read:   capacitor.config.ts, package.json
Change: android/, .gitignore
Do:     1. Run npm run build. 2. Run npx cap add android once. 3. Run npx cap sync android. 4. Check git status shows no local.properties or build folder. 5. Keep the Gradle wrapper files that the command creates.
Check:  LOOK: open android/app/src/main/assets/public/index.html; the file contains the title Sher Choti.
Expect: the synced game page is inside the Android project
If stuck: If cap add says the platform exists, do not delete it; run sync instead.

### P090.09  Check the Android project is in step   [SOL] [T1]
Goal:   A script proves the Android project has the app id and the latest web files, so a stale or wrong copy is caught before anyone installs it on a phone.
Read:   capacitor.config.ts, android/app/build.gradle, tools/dist-check.ts
Change: tools/android-check.ts
Do:     1. Write android-check.ts comparing appId with applicationId in android/app/build.gradle. 2. Compare dist/index.html with the copy under android/app/src/main/assets/public. 3. Exit 1 with one plain line naming what differs. 4. Print both ids when they differ, so the fix is obvious. 5. Use only node:fs and node:path, with no new package.
Check:  node tools/android-check.ts
Expect: it prints that id and web files match
If stuck: The copy changes only after cap sync, so build first.

### P090.10  Set the SDK levels Play requires   [ASTRA] [T1]
Goal:   The app targets and compiles with the API level Play asks for new apps, and the check script fails if a later change lowers it.
Read:   docs/RELEASE.md, android/variables.gradle, tools/android-check.ts
Change: android/variables.gradle, tools/android-check.ts
Do:     1. Check the current Play target requirement on the official page and note it in your report. 2. Set compileSdkVersion and targetSdkVersion to 36 or the newer required level. 3. Keep minSdkVersion as Capacitor set it. 4. Make android-check fail when targetSdkVersion is below 36. 5. Run the script after the change.
Check:  node tools/android-check.ts
Expect: it prints target 36 or higher
If stuck: Do not raise minSdk, which would drop older phones.

### P090.11  Set the app name everywhere   [SOL] [T1]
Goal:   The Capacitor config and the Android string file both name the app Sher Choti.
Read:   capacitor.config.ts, android/app/src/main/res/values/strings.xml, tools/android-check.ts
Change: android/app/src/main/res/values/strings.xml, capacitor.config.ts, tools/android-check.ts
Do:     1. Set appName in the config to Sher Choti. 2. Set app_name and title_activity_main in strings.xml to the same. 3. Make android-check fail unless all three names equal Sher Choti. 4. Do not translate the name; it is the same in all languages.
Check:  node tools/android-check.ts
Expect: it prints that all three names are Sher Choti
If stuck: Longer names are cut off under the icon.

### P090.12  Draw the master icon by code   [SOL] [T1]
Goal:   A script draws the square game icon from the drawing functions, saved as one large picture that all smaller sizes come from.
Read:   src/render/draw.ts, src/render/stills.ts
Change: tools/icons.ts
Do:     1. Create drawAppIcon(ctx, size) in tools/icons.ts with a hill, sky and soldier from existing draw functions. 2. Render 1024 pixels with @napi-rs/canvas and write out/icon.png. 3. Use no text, flag, real place or insignia. 4. Seed any random detail with a fixed number so every run draws the same picture.
Check:  node tools/icons.ts
Expect: out/icon.png is written
If stuck: Keep the soldier inside the middle two thirds, because phones crop icons to circles.

### P090.13  Write launcher icons for every density   [SOL] [T1]
Goal:   Square and round launcher icons are generated at all five Android sizes, replacing every default picture that the Android template created.
Read:   tools/icons.ts
Change: tools/icons.ts
Do:     1. Write ic_launcher.png and ic_launcher_round.png into the five mipmap folders. 2. Use sizes 48, 72, 96, 144 and 192 from mdpi to xxxhdpi. 3. Clip the round one to a circle and create missing folders. 4. Draw from the same drawAppIcon function so all sizes match the master.
Check:  node tools/icons.ts
Expect: ten launcher files are listed
If stuck: Overwrite the template files by their exact names so no default icon remains.

### P090.14  Draw the adaptive icon layers   [SOL] [T5]
Goal:   New phones show the game icon in any shape without clipping the soldier, on top of one plain background colour taken from the game palette.
Read:   tools/icons.ts, android/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
Change: tools/icons.ts, android/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml, android/app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml
Do:     1. Write ic_launcher_foreground.png at 108, 162, 216, 324 and 432 pixels, art inside the central 66 of 108 units. 2. Make icons.ts write values/ic_launcher_background.xml with one plain colour from PAL. 3. Point both adaptive xml files at that colour and the new foreground. 4. Scale from the master drawing, never by stretching a smaller PNG.
Check:  LOOK: run node tools/icons.ts, then open both adaptive xml files; each names the background colour and foreground.
Expect: five foreground files listed and both xml files point at them
If stuck: The round icon has its own xml file, so change both.

### P090.15  Draw the splash screen   [SOL] [T5]
Goal:   The opening screen shows the soldier on the dark game colour.
Read:   tools/icons.ts, android/app/src/main/res/values/styles.xml
Change: tools/icons.ts, android/app/src/main/res/values/styles.xml
Do:     1. List the splash.png files that the Android template made and draw each at its own size. 2. Centre the icon art on the colour #0d141c. 3. Set the splash background colour in styles.xml to the same. 4. Keep the art inside the middle third so no screen shape cuts it. 5. Use no text on the splash, so no language is needed.
Check:  LOOK: run node tools/icons.ts, open one splash.png and styles.xml; both use colour #0d141c.
Expect: the soldier is centred on the dark colour and styles.xml names it
If stuck: Newer Android shows the launcher icon on a colour first, so match that colour too.

### P090.16  Prove no picture is stored   [SOL] [T1]
Goal:   A check fails if any PNG is tracked by git.
Read:   .gitignore, tools/icons.ts
Change: tools/png-check.ts, .gitignore, android/
Do:     1. Untrack any tracked template PNG under android with git rm --cached. 2. Delete template splash or foreground xml that the new pictures replace. 3. Write png-check.ts listing tracked png files, saying how to fix, and exiting 1 if any exist. 4. Run node tools/icons.ts afterwards and confirm the pictures still appear on disk.
Check:  node tools/png-check.ts
Expect: 0 PNG files tracked
If stuck: A fresh copy has no icons until icons.ts runs, so the APK script must run it.

### P090.17  Look at the generated icons   [SOL] [T5]
Goal:   The icon reads clearly at small size and survives a circle crop.
Read:   tools/icons.ts
Change: tools/icons.ts
Do:     1. Make icons.ts also write out/icon-sheet.png with square, circle and 48 pixel versions. 2. Run it and open the sheet. 3. Adjust size or contrast until the soldier is clear. 4. Keep the sheet in out, which git already ignores. 5. Note in your report what you changed after looking.
Check:  LOOK: open out/icon-sheet.png; the soldier is fully visible inside the circle and clear at 48 pixels.
Expect: three views of the same clear soldier
If stuck: Thin lines vanish at 48 pixels, so use thick shapes.

### P090.18  Script the debug APK build   [SOL] [T1]
Goal:   One command builds the web game, draws pictures, syncs and makes a debug APK.
Read:   package.json, tools/icons.ts, capacitor.config.ts
Change: tools/apk.ts, package.json
Do:     1. Write tools/apk.ts running build, icons, cap sync android and Gradle assembleDebug in order. 2. Use gradlew.bat on Windows and gradlew elsewhere, and stop at the first failure. 3. Add the script apk to package.json and print the APK path. 4. Run it once on this computer and report the time it took.
Check:  node tools/apk.ts
Expect: the path to app-debug.apk is printed
If stuck: If Gradle cannot find the SDK, put sdk.dir in local.properties and never commit it.

### P090.19  Fix Gradle setup for a clean build   [SOL] [T5]
Goal:   A clean Gradle build succeeds, and RELEASE.md names the Java, Node and SDK versions it needs.
Read:   tools/apk.ts, docs/RELEASE.md
Change: tools/apk.ts, docs/RELEASE.md
Do:     1. Make apk.ts check Java and the SDK path first and print one plain fix line. 2. Add a --clean option that runs Gradle clean before building. 3. Write the needed Java, Node and SDK versions in RELEASE.md. 4. Run node tools/apk.ts --clean twice and confirm the second run also succeeds.
Check:  LOOK: run node tools/apk.ts --clean, then open docs/RELEASE.md; the APK path printed and three versions are listed.
Expect: app-debug.apk is built and RELEASE.md lists three versions
If stuck: Android Studio ships its own Java; point JAVA_HOME at it.

### P090.20  Play the first APK on a phone   [YOU] [T5]
Goal:   The owner has installed the debug APK and played one mission on a real phone.
Read:   tools/apk.ts
Change: -
Do:     1. Say: "Phone mein Settings, About phone, \"Build number\" par 7 baar tap karke \"USB debugging\" on kijiye." 2. Say: "Cable lagaiye aur phone par \"Allow USB debugging?\" mein \"Allow\" dabaiye." 3. Run node tools/apk.ts and adb install -r, then say: "\"Sher Choti\" kholkar mission 1 kheliye." 4. Say: "Mission 1 ka ek screenshot bhejiye, aur jo kata hua ya slow laga wo likhiye."
Check:  YOU: he sends one screenshot of mission 1 running on his phone and writes whether it played.
Expect: a screenshot of the mission and his line about it
If stuck: If adb shows no device, try another cable; many cables only charge.

### P090.21  Read library alignment from an ELF header   [SOL] [T1]
Goal:   A function says whether a native library is aligned for 16 kB pages.
Read:   docs/RELEASE.md
Change: tools/pagesize.ts, test/app/pagesize.test.ts
Do:     1. Write the test "pagesize: a 4 kB library fails" using a small made-up ELF header. 2. Add loadAlignment(bytes) returning the smallest alignment of the loadable segments. 3. Require 16384 or more, and test one passing header too. 4. Build the made-up header in the test with a DataView, without any stored binary file. 5. Read little-endian values only, which all Android phones use.
Check:  npm run test:one -- "pagesize: a 4 kB"
Expect: 1 pass, 0 fail
If stuck: Alignment sits at different offsets in 32 and 64 bit files; check the class byte.

### P090.22  Fix what the first phone run showed   [ASTRA] [T5]
Goal:   Each problem from the first run is marked fixed or later in specs/P090/tasks.md, and blockers are fixed.
Read:   tools/android-check.ts, capacitor.config.ts, specs/P090/tasks.md
Change: specs/P090/tasks.md, android/, capacitor.config.ts
Do:     1. Add one line in tasks.md for each reported problem, with what he did and saw. 2. Fix only those that stop the app opening or mission 1 playing; mark back, full screen and vibration for phase 91. 3. If a blocker needs a file under src or tools, write it as a new pocket line and stop. 4. After a fix, run node tools/apk.ts and node tools/android-check.ts, then mark the line fixed.
Check:  LOOK: open specs/P090/tasks.md; every reported problem has a line marked fixed or later.
Expect: no reported problem is missing or unmarked
If stuck: A blank white screen usually means the web files were not synced; build and sync before debugging anything else.

### P090.23  List the native libraries inside the APK   [SOL] [T1]
Goal:   The script reads every native library out of the APK file without a new package, ready to be passed to the alignment reader from the previous pocket.
Read:   tools/pagesize.ts, test/app/pagesize.test.ts
Change: tools/pagesize.ts, test/app/pagesize.test.ts
Do:     1. Write the test "pagesize: finds libraries in a zip" with a tiny made-up archive. 2. Read the zip central directory and return entries under lib/. 3. Unpack compressed entries with node:zlib. 4. Return each entry's name and bytes, and nothing outside lib/.
Check:  npm run test:one -- "pagesize: finds libraries"
Expect: 1 pass, 0 fail
If stuck: Find the end record by searching backwards from the end of the file.

### P090.24  Run the 16 kB check on the APK   [SOL] [T5]
Goal:   The page size script reports every 64 bit library in the debug APK as aligned, and RELEASE.md records it.
Read:   tools/pagesize.ts, tools/apk.ts
Change: tools/pagesize.ts, tools/apk.ts, docs/RELEASE.md
Do:     1. Make pagesize.ts check arm64-v8a and x86_64 entries of the debug APK. 2. Print zero libraries as a pass with that count shown. 3. Call it at the end of apk.ts, then run node tools/apk.ts. 4. Write the library count, result and date in docs/RELEASE.md.
Check:  LOOK: run node tools/pagesize.ts, then open docs/RELEASE.md; the recorded count and result match the output.
Expect: every library aligned, or 0 found, with the same line in RELEASE.md
If stuck: Only 64 bit libraries need 16 kB; do not fail on 32 bit ones.

### P090.25  Phase gate: the Android shell   [SOL] [T2]
Goal:   Every success line of phase 90 points at code or a test, and the phase is marked Converged.
Read:   specs/P090/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P090/tasks.md
Do:     1. Walk each success line in specs/P090/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.
