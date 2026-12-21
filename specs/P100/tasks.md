# P100 Release: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P100.01 [SOL] [T1] Define the version code scheme
- [ ] P100.02 [SOL] [T5] Take the version from package.json
- [ ] P100.03 [ASTRA] [T2] Add the release web build
- [ ] P100.04 [ASTRA] [T5] Turn on Android code shrinking
- [ ] P100.05 [SOL] [T1] Prove dev overlays are gone
- [ ] P100.06 [YOU] [T5] Check the release candidate on a phone
- [ ] P100.07 [YOU] [T5] Create the upload key and keep it
- [ ] P100.08 [ASTRA] [T5] Wire signing without storing the key
- [ ] P100.09 [SOL] [T5] Prove the key is not in the repository
- [ ] P100.10 [SOL] [T2] Write one command to build the bundle
- [ ] P100.11 [YOU] [T5] Build the signed app bundle
- [ ] P100.12 [SOL] [T5] Run and record the automatic gates
- [ ] P100.13 [SOL] [T5] Record the manual gates
- [ ] P100.14 [YOU] [T5] Upload to internal test with five testers
- [ ] P100.15 [YOU] [T5] Collect what the internal testers saw
- [ ] P100.16 [YOU] [T5] Read the pre-launch report
- [ ] P100.17 [ASTRA] [T2] Fix the pre-launch and tester blockers
- [ ] P100.18 [YOU] [T5] Run the closed test Play requires
- [ ] P100.19 [ASTRA] [T2] Fix what the closed test showed
- [ ] P100.20 [YOU] [T5] Publish the first production release
- [ ] P100.21 [YOU] [T5] Release the first update to 10 percent
- [ ] P100.22 [YOU] [T5] Watch crashes and freezes for 48 hours
- [ ] P100.23 [SOL] [T5] Tag the release
- [ ] P100.24 [SOL] [T5] Write the first three updates
- [ ] P100.25 [SOL] [T2] Phase gate: converge phase 100

### P100.01  Define the version code scheme   [SOL] [T1]
Goal:   One pure function turns a version like 1.2.3 into a store version code that always grows.
Read:   package.json, docs/RELEASE.md
Change: tools/version.ts, test/app/version.test.ts, docs/RELEASE.md
Do:     1. Write the test "version: 1.2.3 becomes 10203" and watch it fail. 2. Code is major times 10000 plus minor times 100 plus patch; refuse minor or patch above 99. 3. Write that formula and "every upload needs a higher code" in docs/RELEASE.md. 4. In the same test assert docs/RELEASE.md contains 10000, and export the function.
Check:  npm run test:one -- "version: 1.2.3"
Expect: 1 pass, 0 fail
If stuck: A code once uploaded can never be reused, even if that build is thrown away.

### P100.02  Take the version from package.json   [SOL] [T5]
Goal:   The Android build reads version name and code from package.json.
Read:   tools/version.ts, android/app/build.gradle, package.json
Change: android/app/build.gradle, package.json
Do:     1. Set the version to 1.0.0 in package.json. 2. In build.gradle read package.json with groovy.json.JsonSlurper and compute the code with the same formula. 3. Fail the build when the version is missing or malformed, replacing the fixed numbers. 4. Run node tools/apk.ts.
Check:  LOOK: run node tools/apk.ts, then open android/app/build/outputs/apk/debug/output-metadata.json.
Expect: versionName 1.0.0 and versionCode 10000
If stuck: The phone shows the name; the store compares only the code.

### P100.03  Add the release web build   [ASTRA] [T2]
Goal:   A --release build writes a smaller, minified dist with DEV set to false.
Read:   tools/build.ts, src/platform/index.ts, src/web/main.ts
Change: tools/build.ts, src/platform/index.ts, src/web/main.ts
Do:     1. Add a --release flag that turns on minify, no source maps, and defines DEV as false. 2. Declare DEV so tests without a build treat it as true. 3. Pass DEV as the debug value of androidAds, keeping the normal build unchanged. 4. Write to the same dist folder and print the output size for both builds.
Check:  node tools/build.ts --release
Expect: dist written by the release build, smaller than the normal build
If stuck: The DEV constant must be replaced at build time so dead code is dropped.

### P100.04  Turn on Android code shrinking   [ASTRA] [T5]
Goal:   The release build shrinks Java code and resources without breaking plugins.
Read:   android/app/build.gradle
Change: android/app/build.gradle, android/app/proguard-rules.pro
Do:     1. Set minify and resource shrinking on for release only. 2. Add keep rules that Capacitor and the ads plugin document, never silencing all warnings. 3. Add a -PlocalCheck option that signs release with Android's standard debug key, for phone tests only. 4. Run gradlew assembleRelease, read warnings and note the size before and after.
Check:  LOOK: run gradlew assembleRelease in android and see BUILD SUCCESSFUL with no missing class warning.
Expect: BUILD SUCCESSFUL
If stuck: A shrunk plugin fails only at run time, so ads and haptics need the phone check.

### P100.05  Prove dev overlays are gone   [SOL] [T1]
Goal:   Frame counter, timing overlay and element numbers cannot appear in a release.
Read:   tools/build.ts
Change: test/app/release.test.ts, src/web/main.ts, src/platform/ad-ids.ts
Do:     1. Write the test "release: built bundle has no overlay markers" using the speed overlay and frame counter texts. 2. Build in release mode and assert those texts and the sample ad ids are absent. 3. Guard every overlay in main.ts and the sample ids in ad-ids.ts with DEV. 4. Run the normal build once and confirm the overlays still work there.
Check:  npm run test:one -- "release: built bundle"
Expect: 1 pass, 0 fail
If stuck: If an overlay lives in another file, stop and name it.

### P100.06  Check the release candidate on a phone   [YOU] [T5]
Goal:   The shrunk build runs a mission with sound, vibration and saving on the owner's phone.
Read:   specs/P100/spec.md
Change: specs/P100/release_log.md
Do:     1. Run node tools/build.ts --release, cap sync, then gradlew assembleRelease -PlocalCheck, and adb install -r. 2. Kaho: "Mission 1 jeeto, ek cheez khareedo, game band karke dobara kholo." 3. Kaho: "Sound, vibration aur reward wala ad check karo. Test ad ke alawa koi ad mat dabao. Screenshot bhejo." 4. Record each result in the release log.
Check:  YOU: he sends a screenshot with no debug numbers and writes pass or fail for sound, vibration, ad and save.
Expect: four passes and a clean screenshot, recorded in the log
If stuck: A release build uses real ad ids, so he must not tap any ad.

### P100.07  Create the upload key and keep it   [YOU] [T5]
Goal:   The owner has an upload key outside the project, with two safe copies.
Read:   docs/RELEASE.md
Change: -
Do:     1. Kaho: "Android Studio me 'Build' > 'Generate Signed App Bundle' > 'Create new' dabao. Key project folder ke bahar rakho." 2. Kaho: "Password khud banao. Mujhe, chat me ya kisi file me mat likhna." 3. Kaho: "Key file ki do copy alag jagah rakho, password password manager me." 4. Kaho: "Play Console me 'Play App Signing' on rehne do. Ho jaye to sirf 'ho gaya' likho."
Check:  YOU: he writes "ho gaya, do copy hain", without sending the key or password.
Expect: that line in chat, and no key or password anywhere
If stuck: If the owner pastes a password, tell them to change it and do not repeat it.

### P100.08  Wire signing without storing the key   [ASTRA] [T5]
Goal:   The build signs using values from outside the project, and builds unsigned without them.
Read:   android/app/build.gradle, .gitignore
Change: android/app/build.gradle, docs/RELEASE.md
Do:     1. Read SC_KEY_PATH, SC_KEY_ALIAS, SC_STORE_PASSWORD and SC_KEY_PASSWORD from the environment or the user's gradle properties. 2. Skip signing with a clear message when any value is missing. 3. Write those four names in docs/RELEASE.md, with no example password. 4. Tell the owner the four names in plain Hinglish in your report.
Check:  LOOK: run gradlew bundleRelease with nothing set, then open docs/RELEASE.md.
Expect: an unsigned message, no password, and four variable names listed
If stuck: Never print the values in build output.

### P100.09  Prove the key is not in the repository   [SOL] [T5]
Goal:   No key, password or signing file is tracked or in history.
Read:   tools/scan-secrets.ts, .gitignore
Change: .gitignore, specs/P100/release_log.md
Do:     1. Run the secret scan over the tree and history. 2. Run `git ls-files` and look for key or signing property files. 3. Add any missing ignore pattern. 4. Record the date and result in the release log. 5. Stop and tell the owner at once if a key file is tracked.
Check:  LOOK: run node tools/scan-secrets.ts --history and git ls-files, then open specs/P100/release_log.md.
Expect: no new hit, no tracked key file, and a dated result in the log
If stuck: Old hits already replaced are listed in the security page; compare before worrying.

### P100.10  Write one command to build the bundle   [SOL] [T2]
Goal:   One command builds the web files, syncs Android and produces the release bundle.
Read:   tools/build.ts, tools/version.ts, package.json
Change: tools/release.ts, package.json
Do:     1. Run version, release web build, Capacitor sync and gradle bundleRelease in order. 2. Stop at the first failure. 3. Print version, code, bundle path, size and whether it is signed. 4. Read no key or password anywhere in the script, and print none of the environment values.
Check:  node tools/release.ts
Expect: a bundle path ending .aab, marked signed or unsigned
If stuck: Gradle needs the right Java version; Android Studio ships one.

### P100.11  Build the signed app bundle   [YOU] [T5]
Goal:   A signed bundle of version 1.0.0 exists on the owner's computer.
Read:   docs/RELEASE.md, tools/release.ts
Change: specs/P100/release_log.md
Do:     1. Run git status and git rev-parse HEAD on a clean tree, and note the commit. 2. Kaho: "Apne terminal mein docs/RELEASE.md wale chaar values set karo. Mujhe ya chat mein kabhi mat bhejo." 3. Kaho: "Phir 'node tools/release.ts' chalao aur sirf version, code, size aur 'signed' wali line bhejo." 4. Record that line and the commit in the release log.
Check:  YOU: he pastes the output line showing version 1.0.0, code 10000, size and "signed".
Expect: the pasted line and commit are in the release log
If stuck: Build from a clean commit so the log points at exactly what was built.

### P100.12  Run and record the automatic gates   [SOL] [T5]
Goal:   All tests, server tests and the full bot sweep pass and are written down.
Read:   docs/RELEASE.md
Change: tools/gates.ts, specs/P100/release_log.md
Do:     1. Write tools/gates.ts to run npm run test:all, npm run test:server and the sweep at 10 seeds. 2. Fail on any test failure or mission under 3 wins. 3. Run it on the commit that was built. 4. Copy the summary and commit id into the release log.
Check:  LOOK: run node tools/gates.ts, then open specs/P100/release_log.md.
Expect: all gates pass, and the log holds the summary and commit id
If stuck: If code changes after this, the gates and the bundle must be redone.

### P100.13  Record the manual gates   [SOL] [T5]
Goal:   Each remaining release gate has its evidence or is marked open.
Read:   docs/RELEASE.md, docs/SECURITY.md, docs/store/approval.md
Change: specs/P100/release_log.md
Do:     1. Add rows for safety (docs/SECURITY.md), speed (docs/DEVICE.md), owner forms (specs/P096/forms.md) and lawyer (docs/store/lawyer.md). 2. Add rows for listing (docs/store/approval.md) and age rating (docs/store/forms.md). 3. Mark any without evidence as open and stop to tell the owner. 4. Change no gate wording and add no new gate.
Check:  LOOK: open specs/P100/release_log.md and see every gate in docs/RELEASE.md marked passed with evidence.
Expect: no open gate
If stuck: Speed evidence is in phase 94's notes; find it, do not re-measure.

### P100.14  Upload to internal test with five testers   [YOU] [T5]
Goal:   Five testers have installed the build from the internal testing track.
Read:   specs/P100/release_log.md
Change: specs/P100/release_log.md
Do:     1. Kaho: "Play Console me 'Testing' > 'Internal testing' > 'Create new release', .aab upload karo, forms docs/store se bharo." 2. Kaho: "'Testers' me paanch email jodo, link bhejo. Email mujhe mat bhejna." 3. Kaho: "Paancho se install karwao, phir batao kitne phone par chala." 4. Record the date and the count only.
Check:  YOU: he writes the release date and that 5 testers installed it, with no emails.
Expect: the date and the count 5 in the release log
If stuck: Testers must accept the link with the same account their phone uses.

### P100.15  Collect what the internal testers saw   [YOU] [T5]
Goal:   Every problem the five testers reported is listed with its severity.
Read:   specs/P100/release_log.md
Change: specs/P100/issues.md
Do:     1. Kaho: "Paanchon tester se poochho: install hua, game khula, crash hua, sound aayi, kuch ajeeb laga?" 2. Kaho: "Tester 1 se 5 likho, phone model ke saath, naam nahi. Update ke baad save bacha ya nahi, ye bhi." 3. Record his answers per tester and mark each issue blocker, soon or later. 4. Add a task line for each blocker.
Check:  YOU: he sends answers for Tester 1 to 5 with phone models and no names.
Expect: five entries, each issue marked
If stuck: A crash or lost save is always a blocker.

### P100.16  Read the pre-launch report   [YOU] [T5]
Goal:   Every item in the store's automatic device report is listed with an action.
Read:   specs/P100/release_log.md
Change: specs/P100/prelaunch.md
Do:     1. Kaho: "Play Console mein 'Pre-launch report' kholo aur har issue ka screenshot ya text yahan bhejo." 2. List crashes, freezes, security, accessibility and policy warnings separately, with devices tested. 3. Give each an action: fix now, later, or not ours, with why. 4. If it is empty, write that with the date and version.
Check:  YOU: he sends the report's screenshots or text, or writes that it shows no issues.
Expect: an action beside every item he sent, or a dated empty note
If stuck: The report may take some hours after upload to appear.

### P100.17  Fix the pre-launch and tester blockers   [ASTRA] [T2]
Goal:   Every blocker so far has a ticked task line, and the current version passes the gates.
Read:   specs/P100/prelaunch.md, specs/P100/issues.md
Change: specs/P100/tasks.md, package.json, specs/P100/release_log.md
Do:     1. Add one task line per blocker, naming its files and its own check. 2. Do those new lines now, one at a time, before ticking this pocket. 3. If any code changed, raise the patch version in package.json and ask the owner to build, sign and upload. 4. Run node tools/gates.ts and record the result and version in the release log.
Check:  node tools/gates.ts
Expect: all gates pass on the version recorded in the log
If stuck: If there is nothing to fix, record that and change no version.

### P100.18  Run the closed test Play requires   [YOU] [T5]
Goal:   The required testers have stayed opted in for the required days and production access is granted.
Read:   docs/RELEASE.md
Change: specs/P100/release_log.md
Do:     1. Kaho: "Naya personal account ho to kam se kam 12 testers, 14 din lagataar. Console me jo number likha ho wahi mano." 2. Kaho: "'Closed testing' me release banao, testers jodo, unse 14 din tak opt-in rehne aur khelne ko kaho." 3. Kaho: "Din poore hone par 'Apply for production' dabao aur sach-sach jawab bharo." 4. Record start date, tester count, feedback and the store's reply.
Check:  YOU: he sends a screenshot showing production access granted.
Expect: access granted, with dates in the release log
If stuck: Ask for a few spare testers; one who leaves can break the count.

### P100.19  Fix what the closed test showed   [ASTRA] [T2]
Goal:   Every blocker from the closed test is fixed and the new version has passed the gates again.
Read:   specs/P100/release_log.md, specs/P100/issues.md
Change: specs/P100/issues.md, specs/P100/tasks.md, package.json
Do:     1. Ask the owner for closed test feedback and crashes, and mark each in issues.md blocker, soon or later. 2. Add one task line per blocker, naming its files and its own check. 3. Do those new lines now, one at a time, before ticking this pocket. 4. If code changed, raise the patch version, run node tools/gates.ts and ask the owner to upload.
Check:  node tools/gates.ts
Expect: all gates pass on the version that will go to production
If stuck: With no blocker, change nothing; a late extra change needs testing again.

### P100.20  Publish the first production release   [YOU] [T5]
Goal:   Version one is live in production, offered first in India only.
Read:   specs/P100/release_log.md
Change: specs/P100/release_log.md
Do:     1. Kaho: "Pehli release par 10 percent wala rollout nahi hota, Play sirf update par deta hai." 2. Kaho: "Isliye 'Production' > 'Countries' me pehle sirf India chuno, phir 'Start rollout' dabao." 3. Kaho: "Ye button dabane ke baad app public hai. Ready ho tabhi dabao, phir mujhe batao." 4. Record date, version and countries.
Check:  YOU: he pastes the store page link and writes that it opened on a phone.
Expect: the link, date, version and countries in the release log
If stuck: Review can take several days; do not upload again while waiting.

### P100.21  Release the first update to 10 percent   [YOU] [T5]
Goal:   A small next version is rolling out to ten percent of players.
Read:   specs/P100/release_log.md, docs/RELEASE.md
Change: specs/P100/release_log.md, package.json
Do:     1. Raise the patch version and run the gates tool before asking the owner anything. 2. Kaho: "Naya .aab banao, 'Production' > 'Create new release', rollout percentage me 10 likho." 3. Kaho: "Kuch bigde to 'Halt rollout' dabao." 4. Record version, percentage and start time.
Check:  YOU: he sends a screenshot showing the new version rolling out at 10 percent.
Expect: version, 10 percent and start time in the release log
If stuck: Use a real small fix; if none exists, wait for the first one.

### P100.22  Watch crashes and freezes for 48 hours   [YOU] [T5]
Goal:   Crash and freeze rates are written at 24 and 48 hours with a go or halt call.
Read:   specs/P100/release_log.md, specs/P098/crash.md
Change: specs/P100/release_log.md
Do:     1. Kaho: "24 aur 48 ghante par 'Android vitals' se crash rate aur ANR rate ka screenshot bhejo, save gayab hua ho to batao." 2. Say halt if crashes pass 1.09 percent, ANRs pass 0.47 percent, or saves are lost. 3. With very few users, judge each crash report by itself. 4. Write go to 100 percent, or halt with the reason.
Check:  YOU: he sends the 24 hour and 48 hour vitals screenshots and says whether any save was lost.
Expect: two readings and a go or halt line in the log
If stuck: ANR means the app stopped answering; an empty chart may just mean too few users.

### P100.23  Tag the release   [SOL] [T5]
Goal:   The exact commit that players have is marked with a version tag.
Read:   specs/P100/release_log.md
Change: specs/P100/release_log.md
Do:     1. Find the commit recorded for the live bundle. 2. Create an annotated tag named v plus the version on that commit. 3. Ask the owner before pushing the tag to the remote. 4. Write the tag and commit in the release log. 5. Check the tag name does not already exist before creating it.
Check:  LOOK: run git tag -n, then open specs/P100/release_log.md.
Expect: the version tag is listed and the log names the same tag and commit
If stuck: Tag the built commit, not whatever is newest today.

### P100.24  Write the first three updates   [SOL] [T5]
Goal:   A short plan names three updates, each from real evidence.
Read:   specs/P096/findings.md, specs/P100/issues.md, specs/P100/release_log.md
Change: docs/AFTER_LAUNCH.md
Do:     1. Update one: crashes and blockers. Update two: top unfixed play findings. Update three: most asked small item. 2. Give each a goal, what evidence backs it and how success is seen. 3. Add a weekly ten-minute routine: vitals, reviews, event queries, security. 4. Promise no dates the owner has not agreed.
Check:  LOOK: open docs/AFTER_LAUNCH.md and see three updates, each with evidence, and the weekly routine.
Expect: one page with three updates
If stuck: Do not fill it with new features nobody asked for.

### P100.25  Phase gate: converge phase 100   [SOL] [T2]
Goal:   Every success line in the spec points at a real file or test, and missing work is written down as new pockets.
Read:   specs/P100/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P100/tasks.md
Do:     1. Walk each success line in specs/P100/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.
